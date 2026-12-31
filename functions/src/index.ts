import { initializeApp } from "firebase-admin/app";
import { FieldValue, getFirestore } from "firebase-admin/firestore";
import {
    onDocumentCreated,
    onDocumentDeleted,
    onDocumentUpdated,
    onDocumentWritten,
    FirestoreEvent,
    QueryDocumentSnapshot,
} from "firebase-functions/v2/firestore";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { onTaskDispatched } from "firebase-functions/v2/tasks";
// Imported from its own entry point rather than the `firebase-functions/v2` barrel: that barrel
// pulls in every provider, including Realtime Database, whose transitive @firebase/app peer
// dependency npm does not install — which breaks the deploy-time analysis of this codebase.
import * as logger from "firebase-functions/logger";
import { onCall } from "firebase-functions/v2/https";
import { onUserDeleted } from "firebase-functions/v2/identity";
import { createInviteHandler, joinWithCodeHandler, revokeInvitesOnLeaveHandler } from "./invites";
import { propagateUserProfileHandler } from "./profile";
import { cleanupDeletedAccountHandler, deleteAccountHandler } from "./account";
import { getVehicleMembersHandler } from "./members";
import { reportMemberHandler } from "./report";
import {
    claimDeviceTokenHandler,
    DUE_TIME_ZONE,
    notifyDueDatesHandler,
    notifyIncidentOpenedHandler,
    notifyIncidentResolvedHandler,
    notifyParkingHandler,
    notifyRegulatedEndHandler,
    scheduleRegulatedNoticeHandler,
    type RegulatedTask,
} from "./notifications";

initializeApp();

/**
 * Firestore lives in `eur3` in both projects, and a v2 Firestore trigger has to be deployed in a
 * region matching its database's location — the default `us-central1` would be rejected.
 */
const REGION = "europe-west4";

/**
 * Cloud Tasks does not exist in `europe-west4`: creating its queue there fails with «not a valid
 * location». The function that runs the tasks lives next to its queue, in the other region that holds
 * a full copy of an `eur3` database.
 */
const TASKS_REGION = "europe-west1";

/**
 * What every callable shares. In production they turn away whoever does not come from the real app: App
 * Check answers 401 before our code runs. The value comes from `.env.apark-617fd`, which only a deploy to
 * that project loads, so `apark-dev` and the emulators keep taking calls without a token.
 */
const CALLABLE = { region: REGION, enforceAppCheck: process.env.ENFORCE_APP_CHECK === "true" };

const USERS_COLLECTION = "users";
const USER_VEHICLES_FIELD = "userVehicles";
const INVITES_COLLECTION = "invites";
const VEHICLE_ID_FIELD = "vehicleId";
const VEHICLES_COLLECTION = "vehicles";
const INCIDENTS_COLLECTION = "incidents";
const REMINDERS_COLLECTION = "reminders";
const MAINTENANCE_COLLECTION = "maintenance";

/**
 * Drops a deleted vehicle's id from the `userVehicles` array of every member.
 *
 * The client can only clean its own document — security rules forbid writing to anybody else's —
 * so without this the id lingers in the other members' lists. The app already tolerates those
 * dangling ids, but each one costs retries on their next start.
 *
 * Safe to run more than once: `arrayRemove` on an id that is already gone does nothing, so a
 * retried invocation is harmless.
 */
async function removeVehicleFromMembers(
    event: FirestoreEvent<QueryDocumentSnapshot | undefined, { vehicleId: string }>
): Promise<void> {
    const vehicleId = event.params.vehicleId;
    const vehicle = event.data?.data();

    if (!vehicle) {
        logger.warn("Deleted vehicle carried no data; nothing to clean up", { vehicleId });
        return;
    }

    // `memberIds` holds every member, owner included. Spec 008 migrated every vehicle in both
    // projects, and the old `sharedUsers` field it used to fall back on was dropped from all of them.
    const stored: string[] = vehicle.memberIds ?? [];
    const memberIds = [...new Set(stored)].filter((id) => id.length > 0);

    if (memberIds.length === 0) {
        logger.info("Vehicle had no members", { vehicleId });
        return;
    }

    const firestore = getFirestore();
    const userRefs = memberIds.map((id) => firestore.collection(USERS_COLLECTION).doc(id));

    // A batched update against a missing document rejects the *whole* batch, and a member may
    // well have deleted their account, so only touch the documents that are actually there.
    const snapshots = await firestore.getAll(...userRefs);
    const existing = snapshots.filter((snapshot) => snapshot.exists);

    if (existing.length === 0) {
        logger.info("No member documents left to clean", { vehicleId });
        return;
    }

    const batch = firestore.batch();
    for (const snapshot of existing) {
        batch.update(snapshot.ref, { [USER_VEHICLES_FIELD]: FieldValue.arrayRemove(vehicleId) });
    }
    await batch.commit();

    logger.info("Cleaned up vehicle references", {
        vehicleId,
        members: memberIds.length,
        cleaned: existing.length,
    });
}

/**
 * Deletes the invitations pointing at a vehicle that no longer exists.
 *
 * The TTL policy on `expiresAt` would sweep them up eventually, but until then they are live codes
 * for something that is gone. This needs nothing but the id from the event parameters, which is why
 * it does not read the deleted document.
 *
 * Safe to run more than once: deleting an already-deleted document is a no-op.
 */
async function deleteVehicleInvites(vehicleId: string): Promise<void> {
    const firestore = getFirestore();
    const invites = await firestore
        .collection(INVITES_COLLECTION)
        .where(VEHICLE_ID_FIELD, "==", vehicleId)
        .get();

    if (invites.empty) {
        return;
    }

    // One batch is enough: a vehicle holds at most one live invitation plus whatever used ones the
    // TTL policy has not swept yet, which is nowhere near the 500-write limit.
    const batch = firestore.batch();
    invites.docs.forEach((doc) => batch.delete(doc.ref));
    await batch.commit();

    logger.info("Deleted invitations for a removed vehicle", {
        vehicleId,
        deleted: invites.size,
    });
}

/**
 * Deletes one of a removed vehicle's subcollections: its incidents (spec 019), its reminders
 * (spec 025) or its maintenance history (spec 027).
 *
 * Firestore does not delete subcollections with their parent: without this, they would outlive the
 * vehicle as documents nobody can read — the rules check membership through the parent, which is
 * gone — but that still count as storage. `recursiveDelete` batches the deletes itself and does
 * nothing on an empty collection, so a retried invocation is harmless.
 */
async function deleteVehicleSubcollection(vehicleId: string, name: string): Promise<void> {
    const firestore = getFirestore();
    const subcollection = firestore
        .collection(VEHICLES_COLLECTION)
        .doc(vehicleId)
        .collection(name);
    await firestore.recursiveDelete(subcollection);
    logger.info("Deleted a subcollection of a removed vehicle", { vehicleId, subcollection: name });
}

/**
 * The five cleanups are attempted even if one fails, and none depends on another: the member
 * cleanup needs the deleted document's data, while the invitation and subcollection cleanups only
 * need its id.
 */
export const cleanupVehicleReferences = onDocumentDeleted(
    { document: "vehicles/{vehicleId}", region: REGION },
    async (event) => {
        await Promise.all([
            removeVehicleFromMembers(event),
            deleteVehicleInvites(event.params.vehicleId),
            deleteVehicleSubcollection(event.params.vehicleId, INCIDENTS_COLLECTION),
            deleteVehicleSubcollection(event.params.vehicleId, REMINDERS_COLLECTION),
            deleteVehicleSubcollection(event.params.vehicleId, MAINTENANCE_COLLECTION),
        ]);
    }
);

export const createVehicleInvite = onCall(CALLABLE, createInviteHandler);
export const joinVehicleWithCode = onCall(CALLABLE, joinWithCodeHandler);

export const propagateUserProfile = onDocumentUpdated(
    { document: "users/{uid}", region: REGION },
    propagateUserProfileHandler
);

export const deleteAccount = onCall(CALLABLE, deleteAccountHandler);

/**
 * Whatever way an account disappears, its data goes with it (spec 034). Retried, because once the
 * account is gone nobody can ask for it again. The trigger is global — Auth has no region — but the
 * function runs with the rest.
 */
export const cleanupDeletedAccount = onUserDeleted({ region: REGION, retry: true }, (event) =>
    cleanupDeletedAccountHandler(event.data.uid)
);

export const getVehicleMembers = onCall(CALLABLE, getVehicleMembersHandler);

// ---- Denunciar y dejar de compartir (spec 037) ----

export const reportMember = onCall(CALLABLE, reportMemberHandler);

export const revokeInvitesOnLeave = onDocumentUpdated(
    { document: "vehicles/{vehicleId}", region: REGION },
    revokeInvitesOnLeaveHandler
);

// ---- Notificaciones (spec 033) ----

export const notifyParking = onDocumentUpdated(
    { document: "vehicles/{vehicleId}", region: REGION },
    notifyParkingHandler
);

export const notifyIncidentOpened = onDocumentCreated(
    { document: "vehicles/{vehicleId}/incidents/{incidentId}", region: REGION },
    notifyIncidentOpenedHandler
);

export const notifyIncidentResolved = onDocumentUpdated(
    { document: "vehicles/{vehicleId}/incidents/{incidentId}", region: REGION },
    notifyIncidentResolvedHandler
);

/** Cada mañana a las 9, hora peninsular: los vencimientos a una semana, a un día y vencidos. */
export const notifyDueDates = onSchedule(
    { schedule: "0 9 * * *", timeZone: DUE_TIME_ZONE, region: REGION },
    notifyDueDatesHandler
);

export const claimDeviceToken = onDocumentWritten(
    { document: "users/{uid}/devices/{deviceId}", region: REGION },
    claimDeviceTokenHandler
);

// ---- El fin del aparcamiento regulado (spec 035) ----

/** La cola se llama como la función que ejecuta sus tareas, `notifyRegulatedEnd`. */
export const scheduleRegulatedNotice = onDocumentUpdated(
    { document: "vehicles/{vehicleId}", region: REGION },
    (event) => scheduleRegulatedNoticeHandler(event, `locations/${TASKS_REGION}/functions/notifyRegulatedEnd`)
);

/**
 * Una tarea por hora de fin, a 5 minutos de ella. Los reintentos son cortos: pasada la hora, el aviso ya
 * no se manda.
 */
export const notifyRegulatedEnd = onTaskDispatched<RegulatedTask>(
    { region: TASKS_REGION, retryConfig: { maxAttempts: 3, minBackoffSeconds: 10, maxBackoffSeconds: 60 } },
    notifyRegulatedEndHandler
);
