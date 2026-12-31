/**
 * Denunciar a un miembro (spec 037): qué se acepta y qué se guarda. Sin imports a propósito: lo prueba
 * `tools/test/`, y ese job de la CI instala solo `tools/`. Ver la nota de `AGENTS.md`.
 */

/**
 * Los motivos. **Son los mismos códigos que `ReportReason` en la app**: `tools/test/report.test.ts` los
 * compara. Uno nuevo se despliega antes en el servidor, que rechaza los que no conoce.
 */
export const REPORT_REASONS = [
    "harassment",
    "hate",
    "sexual",
    "private_data",
    "surveillance",
    "impersonation",
    "other",
] as const;

export type ReportReason = (typeof REPORT_REASONS)[number];

export const REPORT_COMMENT_MAX = 280;

/** Lo que se conserva una denuncia, aunque una de las dos personas elimine su cuenta. */
export const REPORT_TTL_MS = 90 * 24 * 60 * 60 * 1000;

export type ReportInput = { vehicleId: string; memberId: string; reason: ReportReason; comment: string };

const isText = (value: unknown): value is string => typeof value === "string" && value.length > 0;

/**
 * Lo que mandó la app, o `null` si no vale. «Otra cosa» obliga a contarlo: sin comentario no dice nada.
 * Los ids no pueden llevar `/`, que cambiaría de documento.
 */
export function parseReport(data: unknown): ReportInput | null {
    if (typeof data !== "object" || data === null) return null;
    const { vehicleId, memberId, reason, comment } = data as Record<string, unknown>;

    if (!isText(vehicleId) || vehicleId.includes("/")) return null;
    if (!isText(memberId) || memberId.includes("/")) return null;
    if (!REPORT_REASONS.includes(reason as ReportReason)) return null;
    if (comment !== undefined && typeof comment !== "string") return null;

    const text = (comment ?? "").trim();
    if (text.length > REPORT_COMMENT_MAX) return null;
    if (reason === "other" && text.length === 0) return null;

    return { vehicleId, memberId, reason: reason as ReportReason, comment: text };
}

/** Quien denuncia y a quien denuncia tienen que compartir el vehículo, y no ser la misma persona. */
export function canReport(memberIds: unknown, reporterId: string, reportedId: string): boolean {
    return (
        Array.isArray(memberIds) &&
        reporterId !== reportedId &&
        memberIds.includes(reporterId) &&
        memberIds.includes(reportedId)
    );
}

export type ReportDocument = {
    reason: ReportReason;
    comment: string;
    reporterId: string;
    reporterEmail: string;
    reportedId: string;
    reportedName: string;
    vehicleId: string;
    vehicleName: string;
    placeName: string;
};

/**
 * El documento, sin las fechas, que las pone quien lo guarda. Los nombres se copian porque pueden ser
 * justo lo denunciado, y cambian. **Nada más del vehículo**: ni las notas, ni dónde está, ni la matrícula.
 */
export function reportDocument(
    input: ReportInput,
    reporter: { uid: string; email: unknown },
    reportedName: string,
    vehicle: { name?: unknown; defaultPlace?: unknown }
): ReportDocument {
    const place = vehicle.defaultPlace as { name?: unknown } | null | undefined;
    return {
        reason: input.reason,
        comment: input.comment,
        reporterId: reporter.uid,
        reporterEmail: isText(reporter.email) ? reporter.email : "",
        reportedId: input.memberId,
        reportedName,
        vehicleId: input.vehicleId,
        vehicleName: isText(vehicle.name) ? vehicle.name : "",
        placeName: isText(place?.name) ? place.name : "",
    };
}
