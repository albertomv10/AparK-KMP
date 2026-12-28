/**
 * Tests de las reglas de la hora de fin del aparcamiento regulado (spec 030):
 * `vehicles/{id}.lastLocation.regulatedUntil`.
 *
 * Cualquier miembro la pone o la quita sobre el aparcamiento actual, lo haya aparcado quien lo haya
 * aparcado, y sin tocar nada más. Aparcar otra vez reescribe la ubicación entera y la deja en `null`.
 */
import { readFileSync } from "node:fs";
import {
    assertFails,
    assertSucceeds,
    initializeTestEnvironment,
    type RulesTestEnvironment,
} from "@firebase/rules-unit-testing";
import { afterAll, beforeAll, beforeEach, describe, it } from "vitest";
import { deleteField, doc, setDoc, updateDoc } from "firebase/firestore";

const OWNER = "uid_owner";
const MEMBER = "uid_member";
const STRANGER = "uid_stranger";
const OWNER_EMAIL = "owner@apark.test";
const MEMBER_EMAIL = "member@apark.test";
const VEHICLE = "vehicle_1";
const PARKED_VEHICLE = "vehicle_parked";

const HOUR = 60 * 60 * 1000;
const DAY = 24 * HOUR;

let env: RulesTestEnvironment;

beforeAll(async () => {
    env = await initializeTestEnvironment({
        projectId: "apark-rules-regulated-test",
        firestore: { rules: readFileSync("../firestore.rules", "utf8") },
    });
});

afterAll(async () => env?.cleanup());

/** El dueño aparcó el coche; el miembro es quien pone la hora. */
const parkedByOwner = {
    latitude: 40.41,
    longitude: -3.7,
    timestamp: 1_700_000_000_000,
    user: { uid: OWNER, name: "Dueño", email: OWNER_EMAIL },
    atDefaultPlace: false,
};

beforeEach(async () => {
    await env.clearFirestore();
    await env.withSecurityRulesDisabled(async (context) => {
        const db = context.firestore();
        await setDoc(doc(db, "vehicles", PARKED_VEHICLE), {
            name: "Coche",
            ownerId: OWNER,
            memberIds: [OWNER, MEMBER],
            lastLocation: parkedByOwner,
        });
        await setDoc(doc(db, "vehicles", VEHICLE), {
            name: "Sin aparcar",
            ownerId: OWNER,
            memberIds: [OWNER, MEMBER],
            lastLocation: null,
        });
    });
});

const as = (uid: string, email: string) =>
    env.authenticatedContext(uid, { email, email_verified: true }).firestore();
const update = (uid: string, email: string, data: Record<string, unknown>, id: string = PARKED_VEHICLE) =>
    updateDoc(doc(as(uid, email), "vehicles", id), data);

describe("poner la hora de fin", () => {
    it("un miembro la pone en el aparcamiento de otro", async () => {
        await assertSucceeds(
            update(MEMBER, MEMBER_EMAIL, {
                "lastLocation.regulatedUntil": Date.now() + 2 * HOUR,
                updatedAt: Date.now(),
            })
        );
    });

    it("la cambia y la quita", async () => {
        await assertSucceeds(update(MEMBER, MEMBER_EMAIL, { "lastLocation.regulatedUntil": Date.now() + HOUR }));
        await assertSucceeds(update(MEMBER, MEMBER_EMAIL, { "lastLocation.regulatedUntil": Date.now() + 3 * HOUR }));
        await assertSucceeds(update(MEMBER, MEMBER_EMAIL, { "lastLocation.regulatedUntil": deleteField() }));
    });

    it("puede ponerla a null", async () => {
        await assertSucceeds(update(MEMBER, MEMBER_EMAIL, { "lastLocation.regulatedUntil": null }));
    });

    it("hasta 8 días por delante", async () => {
        await assertSucceeds(update(MEMBER, MEMBER_EMAIL, { "lastLocation.regulatedUntil": Date.now() + 7 * DAY }));
    });

    it("NO quien no es miembro", async () => {
        await assertFails(
            update(STRANGER, "x@apark.test", { "lastLocation.regulatedUntil": Date.now() + HOUR })
        );
    });

    it("NO en un vehículo sin aparcar", async () => {
        await assertFails(
            update(MEMBER, MEMBER_EMAIL, { "lastLocation.regulatedUntil": Date.now() + HOUR }, VEHICLE)
        );
    });

    it("NO cambiando a la vez otra cosa de la ubicación", async () => {
        await assertFails(
            update(MEMBER, MEMBER_EMAIL, {
                "lastLocation.regulatedUntil": Date.now() + HOUR,
                "lastLocation.latitude": 41,
            })
        );
    });

    it("NO cambiando a la vez otro campo del vehículo", async () => {
        await assertFails(
            update(MEMBER, MEMBER_EMAIL, {
                "lastLocation.regulatedUntil": Date.now() + HOUR,
                name: "Otro nombre",
            })
        );
    });

    it("NO un valor negativo, decimal, de texto o a más de 8 días", async () => {
        for (const bad of [-5, 1.5, "mañana", Date.now() + 9 * DAY]) {
            await assertFails(update(MEMBER, MEMBER_EMAIL, { "lastLocation.regulatedUntil": bad }));
        }
    });
});

describe("quién puso la hora (spec 035)", () => {
    const until = "lastLocation.regulatedUntil";
    const by = "lastLocation.regulatedBy";

    it("un miembro la pone firmada con su uid", async () => {
        await assertSucceeds(update(MEMBER, MEMBER_EMAIL, { [until]: Date.now() + HOUR, [by]: MEMBER }));
    });

    it("otro la cambia y firma él, o la quita entera", async () => {
        const id = "vehicle_shared";
        await env.withSecurityRulesDisabled(async (context) => {
            await setDoc(doc(context.firestore(), "vehicles", id), {
                name: "Coche",
                ownerId: OWNER,
                memberIds: [OWNER, MEMBER, "uid_third"],
                lastLocation: { ...parkedByOwner, regulatedUntil: Date.now() + HOUR, regulatedBy: "uid_third" },
            });
        });
        await assertSucceeds(update(MEMBER, MEMBER_EMAIL, { [until]: Date.now() + 2 * HOUR, [by]: MEMBER }, id));
        await assertSucceeds(update("uid_third", "t@apark.test", { [until]: deleteField(), [by]: deleteField() }, id));
    });

    it("una 2.1.0 cambia solo la hora, aunque la firmara otro", async () => {
        await assertSucceeds(update(OWNER, OWNER_EMAIL, { [until]: Date.now() + HOUR, [by]: OWNER }));
        await assertSucceeds(update(MEMBER, MEMBER_EMAIL, { [until]: Date.now() + 2 * HOUR }));
    });

    it("NO firmada con el uid de otro, ni con algo que no es un uid", async () => {
        await assertFails(update(MEMBER, MEMBER_EMAIL, { [until]: Date.now() + HOUR, [by]: OWNER }));
        await assertFails(update(MEMBER, MEMBER_EMAIL, { [until]: Date.now() + HOUR, [by]: 7 }));
    });
});

describe("aparcar otra vez", () => {
    it("reescribe la ubicación y deja la hora en null", async () => {
        await assertSucceeds(update(MEMBER, MEMBER_EMAIL, { "lastLocation.regulatedUntil": Date.now() + HOUR }));
        await assertSucceeds(
            update(MEMBER, MEMBER_EMAIL, {
                lastLocation: {
                    latitude: 40.5,
                    longitude: -3.6,
                    timestamp: Date.now(),
                    user: { uid: MEMBER, name: "Miembro", email: MEMBER_EMAIL },
                    atDefaultPlace: false,
                    regulatedUntil: null,
                    regulatedBy: null,
                },
            })
        );
    });

    it("NO aparca con una hora fuera de rango", async () => {
        await assertFails(
            update(MEMBER, MEMBER_EMAIL, {
                lastLocation: {
                    latitude: 40.5,
                    longitude: -3.6,
                    timestamp: Date.now(),
                    user: { uid: MEMBER, name: "Miembro", email: MEMBER_EMAIL },
                    regulatedUntil: -1,
                },
            })
        );
    });
});
