/**
 * Tests de las reglas de `vehicles/{id}/maintenance` (spec 027).
 *
 * Como los de los vencimientos: importa tanto lo que se permite como lo que se deniega. Las horas van
 * con `serverTimestamp()`, que es lo que manda la app, porque las reglas exigen la del servidor.
 */
import { readFileSync } from "node:fs";
import {
    assertFails,
    assertSucceeds,
    initializeTestEnvironment,
    type RulesTestEnvironment,
} from "@firebase/rules-unit-testing";
import { afterAll, beforeAll, beforeEach, describe, it } from "vitest";
import {
    collection,
    deleteDoc,
    deleteField,
    doc,
    getDoc,
    getDocs,
    serverTimestamp,
    setDoc,
    Timestamp,
    updateDoc,
} from "firebase/firestore";

const OWNER = "uid_owner";
const MEMBER = "uid_member";
const STRANGER = "uid_stranger";
const FORMER = "uid_former";
const VEHICLE = "vehicle_1";
const RECORD = "record_1";

let env: RulesTestEnvironment;

beforeAll(async () => {
    env = await initializeTestEnvironment({
        // Un proyecto propio, para que el `clearFirestore` de otro fichero no borre estos datos.
        projectId: "apark-rules-maintenance-test",
        firestore: { rules: readFileSync("../firestore.rules", "utf8") },
    });
});

afterAll(async () => env?.cleanup());

beforeEach(async () => {
    await env.clearFirestore();
    await env.withSecurityRulesDisabled(async (context) => {
        const db = context.firestore();
        await setDoc(doc(db, "vehicles", VEHICLE), {
            name: "Coche",
            ownerId: OWNER,
            memberIds: [OWNER, MEMBER],
            lastLocation: null,
        });
        // Una revisión ya apuntada por el dueño.
        await setDoc(doc(db, "vehicles", VEHICLE, "maintenance", RECORD), {
            type: "service",
            title: "",
            date: "2026-03-12",
            km: 85000,
            costCents: 12000,
            workshop: "Taller Pepe",
            note: "",
            createdBy: OWNER,
            createdAt: Timestamp.now(),
            updatedAt: Timestamp.now(),
        });
    });
});

const db = (uid: string) => env.authenticatedContext(uid, { email_verified: true }).firestore();
const record = (uid: string, id: string = RECORD) => doc(db(uid), "vehicles", VEHICLE, "maintenance", id);
const newRecord = (uid: string) => doc(collection(db(uid), "vehicles", VEHICLE, "maintenance"));

const fields = (type: string, createdBy: string, extra: Record<string, unknown> = {}) => ({
    type,
    title: type === "custom" ? "Escobillas" : "",
    date: "2026-11-02",
    workshop: "",
    note: "",
    createdBy,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...extra,
});

describe("leer", () => {
    it("un miembro, sí", async () => {
        await assertSucceeds(getDoc(record(MEMBER)));
        await assertSucceeds(getDocs(collection(db(MEMBER), "vehicles", VEHICLE, "maintenance")));
    });

    it("quien no es miembro, NO", async () => {
        await assertFails(getDoc(record(STRANGER)));
    });
});

describe("crear", () => {
    it("un miembro apunta uno de cada tipo", async () => {
        for (const type of ["service", "oil", "tyres", "brakes", "battery", "itv", "repair", "custom"]) {
            await assertSucceeds(setDoc(newRecord(MEMBER), fields(type, MEMBER)));
        }
    });

    it("con kilómetros, coste, taller y nota", async () => {
        await assertSucceeds(
            setDoc(
                newRecord(MEMBER),
                fields("tyres", MEMBER, { km: 2000000, costCents: 9999999, workshop: "x".repeat(60), note: "x".repeat(280) }),
            ),
        );
    });

    it("quien no es miembro, NO", async () => {
        await assertFails(setDoc(newRecord(STRANGER), fields("oil", STRANGER)));
    });

    it("NO con un tipo desconocido", async () => {
        await assertFails(setDoc(newRecord(MEMBER), fields("wash", MEMBER)));
    });

    it("NO un «Otro» sin nombre o con uno de 41, ni un tipo fijo con nombre", async () => {
        await assertFails(setDoc(newRecord(MEMBER), fields("custom", MEMBER, { title: "   " })));
        await assertFails(setDoc(newRecord(MEMBER), fields("custom", MEMBER, { title: "x".repeat(41) })));
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", MEMBER, { title: "Aceite" })));
    });

    it("NO sin fecha, ni con una mal escrita", async () => {
        const { date: _omit, ...withoutDate } = fields("oil", MEMBER);
        await assertFails(setDoc(newRecord(MEMBER), withoutDate));
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", MEMBER, { date: "2/11/2026" })));
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", MEMBER, { date: Timestamp.now() })));
    });

    it("NO con kilómetros negativos, de más o con decimales", async () => {
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", MEMBER, { km: -1 })));
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", MEMBER, { km: 2000001 })));
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", MEMBER, { km: 1000.5 })));
    });

    it("NO con un coste negativo, de más o con decimales", async () => {
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", MEMBER, { costCents: -1 })));
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", MEMBER, { costCents: 10000000 })));
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", MEMBER, { costCents: 12.5 })));
    });

    it("NO con kilómetros o coste nulos: si no se ponen, no van", async () => {
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", MEMBER, { km: null })));
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", MEMBER, { costCents: null })));
    });

    it("NO con un taller de 61 ni una nota de 281", async () => {
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", MEMBER, { workshop: "x".repeat(61) })));
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", MEMBER, { note: "x".repeat(281) })));
    });

    it("NO con un campo de más", async () => {
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", MEMBER, { currency: "EUR" })));
    });

    it("NO con una hora que no sea la del servidor", async () => {
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", MEMBER, { createdAt: Timestamp.now() })));
    });

    it("el autor puede ser quien escribe, otro miembro o nadie, pero NO un extraño", async () => {
        await assertSucceeds(setDoc(newRecord(MEMBER), fields("oil", MEMBER)));
        await assertSucceeds(setDoc(newRecord(MEMBER), fields("oil", OWNER)));
        await assertSucceeds(setDoc(newRecord(MEMBER), fields("oil", "")));
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", STRANGER)));
        await assertFails(setDoc(newRecord(MEMBER), fields("oil", FORMER)));
    });
});

describe("editar", () => {
    it("cualquier miembro, no solo quien la apuntó", async () => {
        await assertSucceeds(
            updateDoc(record(MEMBER), { type: "repair", km: 86000, workshop: "Otro taller", updatedAt: serverTimestamp() }),
        );
    });

    it("quitar los kilómetros y el coste", async () => {
        await assertSucceeds(
            updateDoc(record(MEMBER), { km: deleteField(), costCents: deleteField(), updatedAt: serverTimestamp() }),
        );
    });

    it("quien no es miembro, NO", async () => {
        await assertFails(updateDoc(record(STRANGER), { km: 1, updatedAt: serverTimestamp() }));
    });

    it("NO cambiar quién la apuntó ni cuándo", async () => {
        await assertFails(updateDoc(record(MEMBER), { createdBy: MEMBER, updatedAt: serverTimestamp() }));
        await assertFails(updateDoc(record(MEMBER), { createdAt: serverTimestamp(), updatedAt: serverTimestamp() }));
    });

    it("NO sin poner la hora del servidor", async () => {
        await assertFails(updateDoc(record(MEMBER), { km: 1 }));
    });

    it("NO dejarla con datos inválidos", async () => {
        await assertFails(updateDoc(record(MEMBER), { type: "custom", updatedAt: serverTimestamp() }));
        await assertFails(updateDoc(record(MEMBER), { costCents: -5, updatedAt: serverTimestamp() }));
    });
});

describe("borrar", () => {
    it("cualquier miembro", async () => {
        await assertSucceeds(deleteDoc(record(MEMBER)));
    });

    it("quien no es miembro, NO", async () => {
        await assertFails(deleteDoc(record(STRANGER)));
    });

    it("«Deshacer» la recrea con su id y su autor original", async () => {
        await assertSucceeds(deleteDoc(record(MEMBER)));
        await assertSucceeds(
            setDoc(record(MEMBER), fields("service", OWNER, { date: "2026-03-12", km: 85000, costCents: 12000 })),
        );
    });
});
