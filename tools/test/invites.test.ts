/**
 * Los códigos que dejan de valer cuando alguien deja un vehículo (spec 037). Funciones puras: sin emulador.
 */
import { describe, expect, it } from "vitest";
import { invitesToRevoke, someoneLeft } from "../../functions/src/invitePlan";

describe("someoneLeft", () => {
    it("quitar a alguien, o que salga", () => {
        expect(someoneLeft(["ana", "edu"], ["ana"])).toBe(true);
    });

    it("que uno salga y otro entre a la vez también cuenta", () => {
        expect(someoneLeft(["ana", "edu"], ["ana", "leo"])).toBe(true);
    });

    it("NO al entrar alguien, al cambiar el orden o al aparcar", () => {
        expect(someoneLeft(["ana"], ["ana", "edu"])).toBe(false);
        expect(someoneLeft(["ana", "edu"], ["edu", "ana"])).toBe(false);
        expect(someoneLeft(["ana"], ["ana"])).toBe(false);
        expect(someoneLeft(undefined, ["ana"])).toBe(false);
    });
});

describe("invitesToRevoke", () => {
    const LEFT_AT = 1_000;
    const invite = (id: string, createdAtMs: number | null, usedBy: string | null = null) => ({ id, createdAtMs, usedBy });
    const revoked = (...invites: ReturnType<typeof invite>[]) => invitesToRevoke(invites, LEFT_AT).map((i) => i.id);

    it("los que ya existían y nadie ha usado", () => {
        expect(revoked(invite("antes", 999), invite("a la vez", 1_000), invite("sin fecha", null))).toEqual([
            "antes",
            "a la vez",
            "sin fecha",
        ]);
    });

    it("NO el que se crea justo después: es para otra persona", () => {
        expect(revoked(invite("después", 1_001))).toEqual([]);
    });

    it("NO los usados, que ya no sirven y los borra su caducidad", () => {
        expect(revoked(invite("usado", 1, "edu"))).toEqual([]);
    });
});
