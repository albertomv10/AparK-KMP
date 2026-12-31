/**
 * Qué códigos de invitación dejan de valer cuando alguien deja un vehículo (spec 037). Sin imports a
 * propósito, como `reportPlan.ts`.
 */

const ids = (value: unknown): string[] =>
    Array.isArray(value) ? value.filter((id): id is string => typeof id === "string") : [];

/** Si alguien que era miembro ya no lo es: lo han quitado, ha salido o ha eliminado su cuenta. */
export function someoneLeft(before: unknown, after: unknown): boolean {
    const now = new Set(ids(after));
    return ids(before).some((id) => !now.has(id));
}

/**
 * Los códigos sin usar que ya existían en ese momento. **Los creados después no**: quien quita a alguien y
 * crea enseguida un código para otra persona lo perdería, porque la función tarda unos segundos en
 * ejecutarse. Uno sin fecha es de antes de que se guardara: se anula.
 */
export function invitesToRevoke<T extends { usedBy?: unknown; createdAtMs: number | null }>(
    invites: T[],
    leftAtMs: number
): T[] {
    return invites.filter((invite) => !invite.usedBy && (invite.createdAtMs === null || invite.createdAtMs <= leftAtMs));
}
