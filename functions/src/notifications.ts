/**
 * Las notificaciones push (spec 033): quién aparca, las incidencias y los vencimientos, a los demás
 * miembros de un vehículo; y el fin del aparcamiento regulado (spec 035).
 *
 * Las decisiones viven en `notificationPlan.ts` y los textos en `notificationText.ts`, los dos sin
 * imports y probados desde `tools/`. Aquí solo se lee, se envía y se limpia.
 */
import { getFirestore, Timestamp } from "firebase-admin/firestore";
import { getFunctions } from "firebase-admin/functions";
import { getMessaging, type Message } from "firebase-admin/messaging";
import * as logger from "firebase-functions/logger";
import type { Change, FirestoreEvent, QueryDocumentSnapshot } from "firebase-functions/v2/firestore";
import type { Request } from "firebase-functions/v2/tasks";
import { displayNameOf } from "./membersPlan";
import {
    datesToQuery,
    dueLogKey,
    dueNoticeFor,
    isDeadToken,
    languageOf,
    NOTICE_TARGET,
    parkingNotice,
    recipients,
    regulatedLogKey,
    regulatedMinutesLeft,
    regulatedNoticeAt,
    todayIn,
    type Language,
    type NoticeType,
} from "./notificationPlan";
import {
    dueText,
    incidentLabel,
    incidentOpenedText,
    incidentResolvedText,
    parkingText,
    regulatedText,
    reminderLabel,
    type NoticeText,
} from "./notificationText";

const USERS = "users";
const DEVICES = "devices";
const VEHICLES = "vehicles";
const REMINDERS = "reminders";
const NOTIFICATION_LOG = "notificationLog";

/** Lo que dura una entrada de `notificationLog` antes de que la borre su política TTL. */
const LOG_TTL_MS = 30 * 24 * 60 * 60 * 1000;

/** La zona horaria de los avisos de vencimientos: las 9 de la mañana, hora peninsular. */
export const DUE_TIME_ZONE = "Europe/Madrid";

/** Los canales de Android, uno por grupo, que la app crea al arrancar con su nombre traducido. */
const ANDROID_CHANNEL: Record<NoticeType, string> = {
    parking: "parking",
    // El de aparcar y no uno propio: ya existe, con banner, en los móviles que siguen en la 2.1.0.
    regulated: "parking",
    incidentOpened: "incidents",
    incidentResolved: "incidents",
    dueDates: "due_dates",
};

/** `sendEach` admite como mucho 500 mensajes por llamada. */
const SEND_BATCH = 500;

interface Notice {
    /** La clave en `notificationLog`: el mismo aviso nunca sale dos veces. */
    logKey: string;
    type: NoticeType;
    vehicleId: string;
    memberIds: unknown;
    /** Quien lo provocó, que no lo recibe; `null` para los vencimientos, que no tienen autor. */
    actorUid: string | null;
    /** Sustituye, en el móvil, a la notificación anterior con la misma etiqueta. */
    tag: string;
    /** El texto para el móvil de [uid], en su idioma. */
    text: (language: Language, uid: string) => NoticeText;
    /** Cuándo deja de ser verdad, en milisegundos: FCM y APNs no lo entregan después. */
    expiresAt?: number;
}

interface Device {
    uid: string;
    ref: FirebaseFirestore.DocumentReference;
    token: string;
    language: Language;
}

/**
 * Apunta el aviso en `notificationLog`, y dice si es la primera vez. `create` falla si ya existe: un
 * trigger repetido, o la función programada lanzada dos veces el mismo día, no vuelve a avisar.
 * Mejor perder un aviso en un fallo que mandarlo dos veces.
 */
async function claim(logKey: string): Promise<boolean> {
    try {
        await getFirestore()
            .collection(NOTIFICATION_LOG)
            .doc(logKey)
            .create({ expiresAt: Timestamp.fromMillis(Date.now() + LOG_TTL_MS) });
        return true;
    } catch (error) {
        // 6 es ALREADY_EXISTS.
        if ((error as { code?: unknown }).code === 6) return false;
        throw error;
    }
}

async function profilesOf(uids: string[]): Promise<Record<string, unknown>> {
    if (uids.length === 0) return {};
    const firestore = getFirestore();
    const snapshots = await firestore.getAll(...uids.map((uid) => firestore.collection(USERS).doc(uid)));
    return Object.fromEntries(snapshots.map((snapshot) => [snapshot.id, snapshot.data()]));
}

async function devicesOf(uids: string[]): Promise<Device[]> {
    const firestore = getFirestore();
    const lists = await Promise.all(
        uids.map((uid) => firestore.collection(USERS).doc(uid).collection(DEVICES).get())
    );
    return lists.flatMap((list, index) =>
        list.docs.flatMap((doc) => {
            const token = doc.get("token");
            return typeof token === "string" && token.length > 0
                ? [{ uid: uids[index], ref: doc.ref, token, language: languageOf(doc.get("language")) }]
                : [];
        })
    );
}

function messageFor(notice: Notice, device: Device): Message {
    const { title, body } = notice.text(device.language, device.uid);
    const { expiresAt } = notice;
    return {
        token: device.token,
        notification: { title, body },
        data: { vehicleId: notice.vehicleId, target: NOTICE_TARGET[notice.type] },
        android: {
            priority: "high",
            ...(expiresAt === undefined ? {} : { ttl: Math.max(0, expiresAt - Date.now()) }),
            notification: { channelId: ANDROID_CHANNEL[notice.type], tag: notice.tag },
        },
        apns: {
            headers: {
                "apns-collapse-id": notice.tag,
                ...(expiresAt === undefined ? {} : { "apns-expiration": String(Math.floor(expiresAt / 1000)) }),
            },
            payload: { aps: { sound: "default" } },
        },
    };
}

/** A quién le toca, a qué móviles, y se manda. Borra los móviles que FCM dice que ya no existen. */
async function deliver(notice: Notice): Promise<void> {
    const members = Array.isArray(notice.memberIds)
        ? notice.memberIds.filter((id): id is string => typeof id === "string")
        : [];
    const profiles = await profilesOf([...new Set(members)]);
    const to = recipients(notice.memberIds, notice.actorUid, profiles, notice.type, notice.vehicleId);
    if (to.length === 0) return;

    const devices = await devicesOf(to);
    if (devices.length === 0) return;
    if (!(await claim(notice.logKey))) {
        logger.info("Notice already sent", { logKey: notice.logKey });
        return;
    }

    const messages = devices.map((device) => messageFor(notice, device));

    // En el emulador no hay FCM al que mandar: se dice a quién y qué, y nada más (criterio 24).
    if (process.env.FUNCTIONS_EMULATOR === "true") {
        logger.info("Would notify", {
            type: notice.type,
            vehicleId: notice.vehicleId,
            recipients: to,
            messages: messages.map((m) => ({ ...m, token: `${(m as { token: string }).token.slice(0, 8)}…` })),
        });
        return;
    }

    let sent = 0;
    const dead: Device[] = [];
    for (let start = 0; start < messages.length; start += SEND_BATCH) {
        const batch = messages.slice(start, start + SEND_BATCH);
        const result = await getMessaging().sendEach(batch);
        sent += result.successCount;
        result.responses.forEach((response, index) => {
            if (!response.success && isDeadToken(response.error?.code)) dead.push(devices[start + index]);
        });
    }
    await Promise.all(dead.map((device) => device.ref.delete()));

    logger.info("Notified", {
        type: notice.type,
        vehicleId: notice.vehicleId,
        recipients: to.length,
        devices: devices.length,
        sent,
        removed: dead.length,
    });
}

/** El nombre con el que los demás miembros conocen a [uid]: su nombre, o su email. */
async function nameOf(uid: unknown): Promise<string> {
    if (typeof uid !== "string" || uid.length === 0) return "";
    const snapshot = await getFirestore().collection(USERS).doc(uid).get();
    return displayNameOf(snapshot.data());
}

function vehicleName(vehicle: FirebaseFirestore.DocumentData | undefined): string {
    const name = vehicle?.name;
    return typeof name === "string" && name.trim().length > 0 ? name.trim() : "AparK";
}

/** Han aparcado un vehículo: avisa a los demás miembros. */
export async function notifyParkingHandler(
    event: FirestoreEvent<Change<QueryDocumentSnapshot> | undefined, { vehicleId: string }>
): Promise<void> {
    const before = event.data?.before.data();
    const after = event.data?.after.data();
    if (!after) return;
    const parker = parkingNotice(before?.lastLocation, after.lastLocation);
    if (!parker) return;

    const location = after.lastLocation as Record<string, unknown>;
    const atPlace = location.atDefaultPlace === true && after.defaultPlace != null;
    const place = atPlace ? String((after.defaultPlace as { name?: unknown }).name ?? "") : null;
    const parkerName = displayNameOf(location.user as { name?: unknown; email?: unknown } | undefined);
    const name = vehicleName(after);

    await deliver({
        logKey: event.id,
        type: "parking",
        vehicleId: event.params.vehicleId,
        memberIds: after.memberIds,
        actorUid: parker,
        tag: `park-${event.params.vehicleId}`,
        text: (language) => parkingText(name, parkerName, place, language),
    });
}

/** Lo que lleva cada tarea: con qué hora de fin se programó, para saber si sigue valiendo. */
export interface RegulatedTask {
    vehicleId: string;
    until: number;
}

/**
 * Han puesto o cambiado la hora de fin del regulado (spec 035): programa el aviso a los demás para 5
 * minutos antes, como una tarea de [queue].
 */
export async function scheduleRegulatedNoticeHandler(
    event: FirestoreEvent<Change<QueryDocumentSnapshot> | undefined, { vehicleId: string }>,
    queue: string
): Promise<void> {
    const before = event.data?.before.data();
    const after = event.data?.after.data();
    if (!after) return;
    const notice = regulatedNoticeAt(before?.lastLocation, after.lastLocation, Date.now());
    if (!notice) return;
    const task: RegulatedTask = { vehicleId: event.params.vehicleId, until: notice.until };
    const scheduleTime = new Date(notice.at);

    // En el emulador no se encola: sin el de Cloud Tasks, el SDK crearía la tarea en Google.
    if (process.env.FUNCTIONS_EMULATOR === "true") {
        logger.info("Would schedule", { ...task, at: scheduleTime.toISOString() });
        return;
    }
    await getFunctions().taskQueue<RegulatedTask>(queue).enqueue(task, { scheduleTime });
    logger.info("Scheduled a regulated parking notice", { ...task, at: scheduleTime.toISOString() });
}

/**
 * Faltan 5 minutos para la hora con la que se programó: avisa a todos menos a quien la puso, que ya
 * tiene el aviso de su propio móvil. Si esa hora ya no es la del vehículo, no hace nada.
 */
export async function notifyRegulatedEndHandler(request: Pick<Request<RegulatedTask>, "data">): Promise<void> {
    const { vehicleId, until } = request.data;
    const vehicle = await vehicleData(vehicleId);
    const location = vehicle?.lastLocation as Record<string, unknown> | null | undefined;
    const minutes = regulatedMinutesLeft(location, until, Date.now());
    if (!vehicle || !location || minutes === null) {
        logger.info("Regulated parking notice no longer applies", { vehicleId, until });
        return;
    }
    const parker = location.user as { uid?: unknown; name?: unknown; email?: unknown } | null | undefined;
    const parkerName = displayNameOf(parker ?? undefined);
    const name = vehicleName(vehicle);

    await deliver({
        logKey: regulatedLogKey(vehicleId, until),
        type: "regulated",
        vehicleId,
        memberIds: vehicle.memberIds,
        // Las versiones anteriores a la 2.2.0 no dicen quién la puso: entonces va a todos.
        actorUid: typeof location.regulatedBy === "string" ? location.regulatedBy : null,
        tag: `regulated-${vehicleId}`,
        expiresAt: until,
        text: (language, uid) => regulatedText(name, uid === parker?.uid ? null : parkerName, minutes, language),
    });
}

async function vehicleData(vehicleId: string): Promise<FirebaseFirestore.DocumentData | undefined> {
    return (await getFirestore().collection(VEHICLES).doc(vehicleId).get()).data();
}

/** Se ha abierto una incidencia. */
export async function notifyIncidentOpenedHandler(
    event: FirestoreEvent<QueryDocumentSnapshot | undefined, { vehicleId: string; incidentId: string }>
): Promise<void> {
    const incident = event.data?.data();
    if (!incident || incident.status !== "open") return;
    const vehicle = await vehicleData(event.params.vehicleId);
    if (!vehicle) return;
    const reporter = await nameOf(incident.reportedBy);
    const name = vehicleName(vehicle);

    await deliver({
        logKey: event.id,
        type: "incidentOpened",
        vehicleId: event.params.vehicleId,
        memberIds: vehicle.memberIds,
        actorUid: typeof incident.reportedBy === "string" ? incident.reportedBy : null,
        tag: `incident-${event.params.incidentId}`,
        text: (language) =>
            incidentOpenedText(name, reporter, incidentLabel(incident.type, incident.title, language), language),
    });
}

/** Una incidencia ha pasado de abierta a resuelta. Volver a abrirla («Deshacer») no avisa. */
export async function notifyIncidentResolvedHandler(
    event: FirestoreEvent<Change<QueryDocumentSnapshot> | undefined, { vehicleId: string; incidentId: string }>
): Promise<void> {
    const before = event.data?.before.data();
    const after = event.data?.after.data();
    if (!after || before?.status !== "open" || after.status !== "resolved") return;
    const vehicle = await vehicleData(event.params.vehicleId);
    if (!vehicle) return;
    const resolver = await nameOf(after.resolvedBy);
    const name = vehicleName(vehicle);

    await deliver({
        logKey: event.id,
        type: "incidentResolved",
        vehicleId: event.params.vehicleId,
        memberIds: vehicle.memberIds,
        actorUid: typeof after.resolvedBy === "string" ? after.resolvedBy : null,
        tag: `incident-${event.params.incidentId}`,
        text: (language) =>
            incidentResolvedText(name, resolver, incidentLabel(after.type, after.title, language), language),
    });
}

/**
 * Cada mañana a las 9: los vencimientos que caen dentro de una semana, mañana, o cayeron ayer.
 *
 * No se guarda nada programado: un vencimiento hecho, o con la fecha cambiada, simplemente ya no
 * coincide con la consulta (criterios 7 y 8). Uno a la vez, porque son pocos y así un vehículo roto no
 * impide avisar de los demás.
 */
export async function notifyDueDatesHandler(): Promise<void> {
    const today = todayIn(DUE_TIME_ZONE, new Date());
    const reminders = await getFirestore()
        .collectionGroup(REMINDERS)
        .where("dueDate", "in", datesToQuery(today))
        .get();

    let failed = 0;
    for (const reminder of reminders.docs) {
        try {
            const data = reminder.data();
            const notice = dueNoticeFor(today, data.dueDate);
            const vehicleRef = reminder.ref.parent.parent;
            if (!notice || !vehicleRef) continue;
            const vehicle = (await vehicleRef.get()).data();
            if (!vehicle) continue;
            const name = vehicleName(vehicle);
            const dueDate = data.dueDate as string;

            await deliver({
                logKey: dueLogKey(vehicleRef.id, reminder.id, notice, dueDate),
                type: "dueDates",
                vehicleId: vehicleRef.id,
                memberIds: vehicle.memberIds,
                actorUid: null,
                tag: `due-${reminder.id}`,
                text: (language) => dueText(name, reminderLabel(data.kind, data.title, language), notice, dueDate, language),
            });
        } catch (error) {
            failed++;
            logger.error("Could not notify a due date", { path: reminder.ref.path, error: String(error) });
        }
    }
    logger.info("Due dates checked", { today, found: reminders.size, failed });
}

/**
 * Un móvil se ha registrado: si ese token figuraba en otra cuenta, o en otra instalación, se borra de
 * allí. Es lo que hace que un móvil en el que se cambia de cuenta —o cuya sesión se revocó sin cerrarla—
 * deje de recibir los avisos de la anterior.
 */
export async function claimDeviceTokenHandler(
    event: FirestoreEvent<Change<FirebaseFirestore.DocumentSnapshot> | undefined, { uid: string; deviceId: string }>
): Promise<void> {
    const after = event.data?.after;
    const token = after?.exists ? after.get("token") : undefined;
    if (typeof token !== "string" || token.length === 0 || !after) return;
    const same = await getFirestore().collectionGroup(DEVICES).where("token", "==", token).get();
    const others = same.docs.filter((doc) => doc.ref.path !== after.ref.path);
    await Promise.all(others.map((doc) => doc.ref.delete()));
    if (others.length > 0) logger.info("Moved a device token to its new owner", { removed: others.length });
}

/** Para `deleteAccount`: los móviles de una cuenta se van con ella. */
export async function deleteDevicesOf(uid: string): Promise<void> {
    const firestore = getFirestore();
    await firestore.recursiveDelete(firestore.collection(USERS).doc(uid).collection(DEVICES));
}
