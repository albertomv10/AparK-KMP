import { randomInt } from "crypto";
import { FieldValue, getFirestore, Timestamp } from "firebase-admin/firestore";
import * as logger from "firebase-functions/logger";
import type { Change, FirestoreEvent, QueryDocumentSnapshot } from "firebase-functions/v2/firestore";
import { CallableRequest, HttpsError } from "firebase-functions/v2/https";
import { invitesToRevoke, someoneLeft } from "./invitePlan";
import { requireUid } from "./requireUid";

const INVITES_COLLECTION = "invites";
const VEHICLES_COLLECTION = "vehicles";
const USERS_COLLECTION = "users";
const USER_VEHICLES_FIELD = "userVehicles";
const MEMBER_IDS_FIELD = "memberIds";

/** No I, L, O, 0 or 1: the code is typed by hand and those are read wrong. */
const CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
const CODE_LENGTH = 8;
const CODE_ATTEMPTS = 5;
const INVITE_TTL_MS = 24 * 60 * 60 * 1000;

function generateCode(): string {
    let code = "";
    for (let i = 0; i < CODE_LENGTH; i++) {
        code += CODE_ALPHABET[randomInt(CODE_ALPHABET.length)];
    }
    return code;
}

/** Codes are shared as text and retyped, so accept lowercase, spaces and dashes. */
function normalizeCode(raw: unknown): string {
    if (typeof raw !== "string") return "";
    return raw.toUpperCase().replace(/[^A-Z0-9]/g, "");
}

/**
 * Creates a single-use invitation for a vehicle the caller owns.
 *
 * Invitations are created here rather than on the client for two reasons: the client cannot read
 * the `invites` collection at all (rules deny it, which is what stops codes being enumerated),
 * and a tampered client could otherwise mint itself an invitation that never expires.
 */
export async function createInviteHandler(request: CallableRequest<{ vehicleId?: string }>) {
    const uid = requireUid(request);
    const vehicleId = request.data?.vehicleId;

    if (typeof vehicleId !== "string" || vehicleId.length === 0) {
        throw new HttpsError("invalid-argument", "A vehicleId is required.");
    }

    const firestore = getFirestore();
    const vehicleSnapshot = await firestore.collection(VEHICLES_COLLECTION).doc(vehicleId).get();

    if (!vehicleSnapshot.exists) {
        throw new HttpsError("not-found", "That vehicle no longer exists.");
    }
    if (vehicleSnapshot.data()?.ownerId !== uid) {
        throw new HttpsError("permission-denied", "Only the owner can share a vehicle.");
    }

    // At most one live code per vehicle: sharing again revokes whatever was handed out
    // before, which is what gives the owner a way to take an invitation back.
    // Filtered in memory rather than with a second `where`, to avoid needing a composite index.
    const existing = await firestore
        .collection(INVITES_COLLECTION)
        .where("vehicleId", "==", vehicleId)
        .get();

    const superseded = existing.docs.filter((doc) => !doc.data().usedBy);
    if (superseded.length > 0) {
        const batch = firestore.batch();
        superseded.forEach((doc) => batch.delete(doc.ref));
        await batch.commit();
    }

    const expiresAt = Timestamp.fromMillis(Date.now() + INVITE_TTL_MS);

    for (let attempt = 0; attempt < CODE_ATTEMPTS; attempt++) {
        const code = generateCode();
        try {
            // `create` fails if the id is taken, so a collision cannot overwrite a live invite.
            await firestore.collection(INVITES_COLLECTION).doc(code).create({
                vehicleId,
                createdBy: uid,
                createdAt: FieldValue.serverTimestamp(),
                expiresAt,
                usedBy: null,
            });
            return { code, expiresAt: expiresAt.toMillis() };
        } catch (error) {
            // ALREADY_EXISTS: try another code. Anything else is a real failure.
            if ((error as { code?: number }).code !== 6) throw error;
        }
    }

    throw new HttpsError("internal", "Could not generate an invitation code.");
}

/**
 * Joins the caller to the vehicle an invitation points at.
 *
 * This has to run server-side: rules stop a client from finding a vehicle it is not a member of,
 * and equally from adding itself to that vehicle's `memberIds`.
 */
export async function joinWithCodeHandler(request: CallableRequest<{ code?: string }>) {
    const uid = requireUid(request);
    const code = normalizeCode(request.data?.code);

    if (code.length === 0) {
        throw new HttpsError("invalid-argument", "A code is required.");
    }

    const firestore = getFirestore();
    const inviteRef = firestore.collection(INVITES_COLLECTION).doc(code);
    const inviteSnapshot = await inviteRef.get();

    if (!inviteSnapshot.exists) {
        return { status: "invalid" as const };
    }

    const invite = inviteSnapshot.data()!;

    // Expected outcomes are returned as a status rather than thrown: an HttpsError arrives
    // at the client as a platform-specific exception whose code is awkward to inspect from
    // shared Kotlin, and the wording would end up untranslated in front of the user.
    if (invite.usedBy) {
        return { status: "used" as const };
    }
    if ((invite.expiresAt as Timestamp).toMillis() <= Date.now()) {
        return { status: "expired" as const };
    }

    const vehicleRef = firestore.collection(VEHICLES_COLLECTION).doc(invite.vehicleId);
    const vehicleSnapshot = await vehicleRef.get();

    if (!vehicleSnapshot.exists) {
        return { status: "invalid" as const };
    }

    const vehicle = vehicleSnapshot.data()!;
    const alreadyMember = (vehicle.memberIds ?? []).includes(uid);

    // Deliberately does not consume the invitation: telling someone they already have the
    // vehicle should not burn the code they may still need to pass on.
    if (alreadyMember) {
        return { status: "already_member" as const };
    }

    const userRef = firestore.collection(USERS_COLLECTION).doc(uid);

    await firestore.runTransaction(async (transaction) => {
        const freshInvite = await transaction.get(inviteRef);
        // Re-checked inside the transaction: two people racing on the same code must not
        // both get in.
        if (freshInvite.data()?.usedBy) {
            throw new HttpsError("aborted", "used");
        }

        transaction.update(vehicleRef, { [MEMBER_IDS_FIELD]: FieldValue.arrayUnion(uid) });
        // `set` with merge rather than `update`: the user document is created on sign-up, but
        // this must not fail if it is somehow missing.
        transaction.set(
            userRef,
            { [USER_VEHICLES_FIELD]: FieldValue.arrayUnion(invite.vehicleId) },
            { merge: true }
        );
        transaction.update(inviteRef, { usedBy: uid, usedAt: FieldValue.serverTimestamp() });
    });

    return { status: "ok" as const, vehicleName: vehicle.name ?? "" };
}

/**
 * Revokes a vehicle's unused codes when someone stops being a member (spec 037). Without this, whoever
 * was removed could walk back in with a code handed out earlier, for up to 24 hours — while the app
 * tells the owner that they would need a new one.
 *
 * A trigger and not part of removing someone: that is a client write, clients cannot touch `invites`,
 * and this way it also covers older versions of the app and `deleteAccount`.
 *
 * `leftAtMs` is the moment of that write, not of this run, which comes seconds later: a code created
 * in between is for somebody else. Safe to run more than once.
 */
export async function revokeInvitesOnLeaveHandler(
    event: FirestoreEvent<Change<QueryDocumentSnapshot> | undefined, { vehicleId: string }>
): Promise<void> {
    const change = event.data;
    if (!change || !someoneLeft(change.before.data().memberIds, change.after.data().memberIds)) return;

    const vehicleId = event.params.vehicleId;
    const leftAtMs = change.after.updateTime.toMillis();
    const firestore = getFirestore();
    const invites = await firestore.collection(INVITES_COLLECTION).where("vehicleId", "==", vehicleId).get();
    const revoked = invitesToRevoke(
        invites.docs.map((doc) => ({
            ref: doc.ref,
            usedBy: doc.data().usedBy,
            createdAtMs: (doc.data().createdAt as Timestamp | undefined)?.toMillis() ?? null,
        })),
        leftAtMs
    );
    if (revoked.length === 0) return;

    const batch = firestore.batch();
    revoked.forEach((invite) => batch.delete(invite.ref));
    await batch.commit();
    logger.info("Revoked unused invitations after a member left", { vehicleId, revoked: revoked.length });
}
