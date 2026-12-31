/**
 * Denunciar a un miembro (spec 037): qué acepta la callable y qué guarda. Funciones puras: sin emulador.
 */
import { readFileSync } from "node:fs";
import { describe, expect, it } from "vitest";
import {
    canReport,
    parseReport,
    REPORT_COMMENT_MAX,
    REPORT_REASONS,
    reportDocument,
} from "../../functions/src/reportPlan";

const valid = { vehicleId: "v1", memberId: "edu", reason: "offensive", comment: "  La nota de ayer  " };

describe("parseReport", () => {
    it("recorta el comentario, y sin él vale", () => {
        expect(parseReport(valid)).toEqual({ ...valid, comment: "La nota de ayer" });
        expect(parseReport({ ...valid, comment: "" })?.comment).toBe("");
        expect(parseReport({ ...valid, comment: undefined })?.comment).toBe("");
    });

    it("«Otra cosa» obliga a contarlo", () => {
        expect(parseReport({ ...valid, reason: "other", comment: "   " })).toBeNull();
        expect(parseReport({ ...valid, reason: "other" })?.reason).toBe("other");
    });

    it("NO un motivo que no existe, ni un comentario largo o que no es texto", () => {
        expect(parseReport({ ...valid, reason: "spam" })).toBeNull();
        expect(parseReport({ ...valid, reason: undefined })).toBeNull();
        expect(parseReport({ ...valid, comment: "x".repeat(REPORT_COMMENT_MAX) })).not.toBeNull();
        expect(parseReport({ ...valid, comment: "x".repeat(REPORT_COMMENT_MAX + 1) })).toBeNull();
        expect(parseReport({ ...valid, comment: 42 })).toBeNull();
    });

    it("NO sin vehículo o persona, ni con un id que apunte a otro documento", () => {
        expect(parseReport({ ...valid, vehicleId: "" })).toBeNull();
        expect(parseReport({ ...valid, memberId: 7 })).toBeNull();
        expect(parseReport({ ...valid, vehicleId: "v1/incidents/i1" })).toBeNull();
        expect(parseReport({ ...valid, memberId: "a/b" })).toBeNull();
        expect(parseReport(null)).toBeNull();
        expect(parseReport("offensive")).toBeNull();
    });
});

describe("canReport", () => {
    it("los dos tienen que estar en el vehículo", () => {
        expect(canReport(["ana", "edu"], "ana", "edu")).toBe(true);
        expect(canReport(["ana"], "ana", "edu")).toBe(false);
        expect(canReport(["edu"], "ana", "edu")).toBe(false);
        expect(canReport(undefined, "ana", "edu")).toBe(false);
    });

    it("NO a uno mismo", () => {
        expect(canReport(["ana", "edu"], "ana", "ana")).toBe(false);
    });
});

describe("reportDocument", () => {
    const input = parseReport(valid)!;
    const vehicle = {
        name: "Tiguan",
        licensePlate: "1234 BCD",
        lastLocation: { latitude: 1, longitude: 2 },
        defaultPlace: { name: "Garaje", latitude: 1, longitude: 2 },
    };

    it("copia los nombres, y ni la matrícula ni dónde está", () => {
        expect(reportDocument(input, { uid: "ana", email: "ana@test" }, "Edu", vehicle)).toEqual({
            reason: "offensive",
            comment: "La nota de ayer",
            reporterId: "ana",
            reporterEmail: "ana@test",
            reportedId: "edu",
            reportedName: "Edu",
            vehicleId: "v1",
            vehicleName: "Tiguan",
            placeName: "Garaje",
        });
    });

    it("sin plaza, sin nombre o sin email, vacío", () => {
        const report = reportDocument(input, { uid: "ana", email: undefined }, "", { defaultPlace: null });
        expect([report.reporterEmail, report.vehicleName, report.placeName]).toEqual(["", "", ""]);
    });
});

describe("los motivos", () => {
    it("son los mismos en la app y en el servidor", () => {
        const kotlin = readFileSync(
            new URL(
                "../../composeApp/src/commonMain/kotlin/com/albertomedina/apark/domain/model/ReportReason.kt",
                import.meta.url
            ),
            "utf8"
        );
        const codes = [...kotlin.matchAll(/^\s+[A-Z_]+\("([a-z_]+)"\)/gm)].map((match) => match[1]);
        expect(codes).toEqual([...REPORT_REASONS]);
    });
});
