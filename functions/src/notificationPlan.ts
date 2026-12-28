/**
 * Las decisiones de las notificaciones (spec 033), sin Firebase: a quién, cuándo y si toca.
 *
 * Vive aparte de `notifications.ts` y no importa nada por la misma razón que `accountPlan.ts`: el job
 * de reglas del CI instala `tools/` solo, y ahí `firebase-functions` no resuelve.
 */

/** Los cinco interruptores de *Cuenta*. Los tres avisos de vencimientos comparten `dueDates`. */
export type NoticeType = "parking" | "regulated" | "incidentOpened" | "incidentResolved" | "dueDates";

/** Los tres avisos de un vencimiento: a una semana, el día anterior y el día siguiente a vencer. */
export type DueNotice = "week" | "day" | "expired";

/** A dónde lleva tocar la notificación: el mapa con el vehículo, o su detalle. */
export type NoticeTarget = "map" | "detail";

export const NOTICE_TARGET: Record<NoticeType, NoticeTarget> = {
    parking: "map",
    regulated: "map",
    incidentOpened: "detail",
    incidentResolved: "detail",
    dueDates: "detail",
};

/**
 * Recolocar el pin, o volver a pulsar «Aparcar» al momento, reescribe la ubicación entera: dentro de
 * este margen, la misma persona no vuelve a avisar.
 */
export const SAME_PARKER_WINDOW_MS = 5 * 60 * 1000;

function record(value: unknown): Record<string, unknown> | undefined {
    return value !== null && typeof value === "object" ? (value as Record<string, unknown>) : undefined;
}

function timestampOf(location: Record<string, unknown> | undefined): number {
    const value = location?.timestamp;
    return typeof value === "number" && Number.isFinite(value) ? value : 0;
}

function parkerOf(location: Record<string, unknown> | undefined): string {
    const uid = record(location?.user)?.uid;
    return typeof uid === "string" ? uid : "";
}

/**
 * El uid de quien acaba de aparcar, si este cambio de `lastLocation` es un aparcamiento que avisar,
 * o `null` si no lo es.
 *
 * - Solo cuenta una ubicación **más nueva** que la anterior: «Deshacer» devuelve la de antes con su
 *   hora, y cambiar solo la hora de fin del regulado (spec 030) no toca `timestamp`.
 * - Sin autor no hay a quién excluir, y no se avisa: es un dato roto o de una versión muy antigua.
 * - La misma persona dentro de [SAME_PARKER_WINDOW_MS] está recolocando, no aparcando otra vez.
 */
export function parkingNotice(before: unknown, after: unknown): string | null {
    const old = record(before);
    const now = record(after);
    if (!now) return null;
    const newTime = timestampOf(now);
    const oldTime = timestampOf(old);
    if (newTime <= oldTime) return null;
    const parker = parkerOf(now);
    if (parker === "") return null;
    if (parker === parkerOf(old) && newTime - oldTime < SAME_PARKER_WINDOW_MS) return null;
    return parker;
}

/** Con cuánta antelación se avisa a los demás de que termina el aparcamiento regulado (spec 035). */
export const REGULATED_LEAD_MS = 5 * 60 * 1000;

/** La hora de fin del regulado de una ubicación, en milisegundos, o `null` si no tiene. */
function regulatedUntilOf(location: unknown): number | null {
    const value = record(location)?.regulatedUntil;
    return typeof value === "number" && Number.isFinite(value) && value > 0 ? value : null;
}

/**
 * La hora de fin que hay que programar tras este cambio de `lastLocation`, y cuándo avisar de ella; o
 * `null` si no toca: no hay hora, no ha cambiado, o quedan 5 minutos o menos.
 *
 * Las tareas ya programadas no se cancelan nunca: cada una comprueba al ejecutarse, con
 * [regulatedMinutesLeft], que su hora sigue siendo la del vehículo.
 */
export function regulatedNoticeAt(
    before: unknown,
    after: unknown,
    now: number
): { until: number; at: number } | null {
    const until = regulatedUntilOf(after);
    if (until === null || until === regulatedUntilOf(before)) return null;
    const at = until - REGULATED_LEAD_MS;
    return at > now ? { until, at } : null;
}

/**
 * Los minutos que quedan hasta [until], hacia arriba, o `null` si ya no hay que avisar: la ubicación
 * tiene otra hora o ninguna —han vuelto a aparcar, o la han cambiado o quitado—, o ya ha pasado.
 */
export function regulatedMinutesLeft(location: unknown, until: number, now: number): number | null {
    if (regulatedUntilOf(location) !== until || until <= now) return null;
    return Math.ceil((until - now) / 60_000);
}

/** La clave en `notificationLog`: poner una hora, cambiarla y volver a la primera avisa una sola vez. */
export function regulatedLogKey(vehicleId: string, until: number): string {
    return `regulated_${vehicleId}_${until}`;
}

/** Si esta persona quiere este tipo de aviso: lo que no ha apagado expresamente, sí. */
export function wantsNotice(profile: unknown, type: NoticeType): boolean {
    return record(record(profile)?.notifications)?.[type] !== false;
}

/** Si esta persona ha silenciado este vehículo (spec 033, criterio 17). */
export function hasMuted(profile: unknown, vehicleId: string): boolean {
    const muted = record(profile)?.mutedVehicles;
    return Array.isArray(muted) && muted.includes(vehicleId);
}

/**
 * Quién recibe el aviso: los miembros, sin repetir, menos quien lo provocó, quien ha apagado ese tipo
 * y quien ha silenciado el vehículo. Un miembro sin documento en `users` cuenta como «todo encendido»:
 * sin documento tampoco tiene móviles, así que no recibe nada igualmente.
 */
export function recipients(
    memberIds: unknown,
    actorUid: string | null,
    profiles: Record<string, unknown>,
    type: NoticeType,
    vehicleId: string
): string[] {
    if (!Array.isArray(memberIds)) return [];
    const unique = [...new Set(memberIds)].filter(
        (id): id is string => typeof id === "string" && id.length > 0
    );
    return unique.filter(
        (uid) =>
            uid !== actorUid &&
            wantsNotice(profiles[uid], type) &&
            !hasMuted(profiles[uid], vehicleId)
    );
}

const DATE = /^(\d{4})-(\d{2})-(\d{2})$/;

/** `AAAA-MM-DD` más [days] días, en calendario, sin zonas horarias de por medio. */
export function addDays(date: string, days: number): string {
    const match = DATE.exec(date);
    if (!match) throw new Error(`Not a date: ${date}`);
    const utc = new Date(Date.UTC(Number(match[1]), Number(match[2]) - 1, Number(match[3]) + days));
    return utc.toISOString().slice(0, 10);
}

/** El día de hoy en [timeZone], como `AAAA-MM-DD`. */
export function todayIn(timeZone: string, now: Date): string {
    // `en-CA` escribe las fechas como AAAA-MM-DD.
    return new Intl.DateTimeFormat("en-CA", {
        timeZone,
        year: "numeric",
        month: "2-digit",
        day: "2-digit",
    }).format(now);
}

/** Las tres fechas de vencimiento que avisan hoy: dentro de una semana, mañana y ayer. */
export function datesToQuery(today: string): string[] {
    return [addDays(today, 7), addDays(today, 1), addDays(today, -1)];
}

/**
 * Qué aviso toca hoy para un vencimiento con esa fecha, o `null`. Una fecha es un día: vence al
 * acabar ese día, así que «ha vencido» se avisa al siguiente.
 */
export function dueNoticeFor(today: string, dueDate: unknown): DueNotice | null {
    if (typeof dueDate !== "string" || !DATE.test(dueDate)) return null;
    if (dueDate === addDays(today, 7)) return "week";
    if (dueDate === addDays(today, 1)) return "day";
    if (dueDate === addDays(today, -1)) return "expired";
    return null;
}

/**
 * La clave en `notificationLog` de un aviso de vencimiento. Lleva la fecha: si alguien la cambia y
 * vuelve a caer a una semana, es otro aviso.
 */
export function dueLogKey(vehicleId: string, reminderId: string, notice: DueNotice, dueDate: string): string {
    return `due_${vehicleId}_${reminderId}_${notice}_${dueDate}`;
}

/** Los idiomas que hablan las notificaciones; cualquier otro recibe español, como la app. */
export type Language = "es" | "en" | "fr";

export function languageOf(value: unknown): Language {
    return value === "en" || value === "fr" ? value : "es";
}

/**
 * Los códigos de error de FCM que significan que ese móvil ya no existe: se borra. No incluye
 * `messaging/invalid-argument`, aunque a veces sea un token malo: también es lo que responde a un
 * mensaje mal formado, y entonces se borrarían los móviles de todos.
 */
export function isDeadToken(code: unknown): boolean {
    return (
        code === "messaging/registration-token-not-registered" ||
        code === "messaging/invalid-registration-token"
    );
}
