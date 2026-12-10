/**
 * Tests de las reglas de `vehicles/{id}/reminders` (spec 025).
 *
 * Como los de las incidencias: importa tanto lo que se permite como lo que se deniega. Las horas van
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
const VEHICLE = "vehicle_1";

let env: RulesTestEnvironment;

beforeAll(async () => {
    env = await initializeTestEnvironment({
        // Un proyecto propio, para que el `clearFirestore` de otro fichero no borre estos datos.
        projectId: "apark-rules-reminders-test",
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
        // Una ITV ya apuntada.
        await setDoc(doc(db, "vehicles", VEHICLE, "reminders", "itv"), {
            kind: "itv",
            title: "",
            dueDate: "2027-03-03",
            note: "",
            lastDoneDate: "",
            createdAt: Timestamp.now(),
            updatedAt: Timestamp.now(),
        });
    });
});

const db = (uid: string) => env.authenticatedContext(uid, { email_verified: true }).firestore();
const reminder = (uid: string, id: string) => doc(db(uid), "vehicles", VEHICLE, "reminders", id);
const newCustom = (uid: string) => doc(collection(db(uid), "vehicles", VEHICLE, "reminders"));

const fields = (kind: string, extra: Record<string, unknown> = {}) => ({
    kind,
    title: kind === "custom" ? "Tarjeta de la zona azul" : "",
    dueDate: "2027-06-01",
    note: "",
    lastDoneDate: "",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...extra,
});

describe("leer", () => {
    it("un miembro, sí", async () => {
        await assertSucceeds(getDoc(reminder(MEMBER, "itv")));
        await assertSucceeds(getDocs(collection(db(MEMBER), "vehicles", VEHICLE, "reminders")));
    });

    it("quien no es miembro, NO", async () => {
        await assertFails(getDoc(reminder(STRANGER, "itv")));
    });
});

describe("crear", () => {
    it("un miembro crea uno de cada tipo fijo, con el id igual al tipo", async () => {
        for (const kind of ["service", "insurance", "tax"]) {
            await assertSucceeds(setDoc(reminder(MEMBER, kind), fields(kind)));
        }
    });

    it("el dueño, también", async () => {
        await assertSucceeds(setDoc(reminder(OWNER, "tax"), fields("tax")));
    });

    it("uno personalizado, con su nombre y un id automático", async () => {
        await assertSucceeds(setDoc(newCustom(MEMBER), fields("custom")));
    });

    it("la revisión con kilómetros", async () => {
        await assertSucceeds(setDoc(reminder(MEMBER, "service"), fields("service", { dueKm: 120000 })));
    });

    it("quien no es miembro, NO", async () => {
        await assertFails(setDoc(reminder(STRANGER, "tax"), fields("tax")));
    });

    it("NO con un tipo desconocido", async () => {
        await assertFails(setDoc(reminder(MEMBER, "oil"), fields("oil")));
    });

    it("NO si el id no es el tipo", async () => {
        await assertFails(setDoc(reminder(MEMBER, "itv2"), fields("itv")));
        await assertFails(setDoc(reminder(MEMBER, "tax"), fields("insurance")));
    });

    it("NO un personalizado con el id de un tipo fijo", async () => {
        await assertFails(setDoc(reminder(MEMBER, "tax"), fields("custom")));
    });

    it("NO sin fecha, ni con una mal escrita", async () => {
        const { dueDate: _omit, ...withoutDate } = fields("tax");
        await assertFails(setDoc(reminder(MEMBER, "tax"), withoutDate));
        await assertFails(setDoc(reminder(MEMBER, "tax"), fields("tax", { dueDate: "1/6/2027" })));
        await assertFails(setDoc(reminder(MEMBER, "tax"), fields("tax", { dueDate: Timestamp.now() })));
    });

    it("NO un personalizado sin nombre o con uno de 41, ni un fijo con nombre", async () => {
        await assertFails(setDoc(newCustom(MEMBER), fields("custom", { title: "   " })));
        await assertFails(setDoc(newCustom(MEMBER), fields("custom", { title: "x".repeat(41) })));
        await assertFails(setDoc(reminder(MEMBER, "tax"), fields("tax", { title: "Impuesto" })));
    });

    it("NO con una nota de 281", async () => {
        await assertSucceeds(setDoc(reminder(MEMBER, "tax"), fields("tax", { note: "x".repeat(280) })));
        await assertFails(setDoc(reminder(MEMBER, "insurance"), fields("insurance", { note: "x".repeat(281) })));
    });

    it("NO con kilómetros fuera de la revisión, negativos o con decimales", async () => {
        await assertFails(setDoc(reminder(MEMBER, "tax"), fields("tax", { dueKm: 1000 })));
        await assertFails(setDoc(reminder(MEMBER, "service"), fields("service", { dueKm: -1 })));
        await assertFails(setDoc(reminder(MEMBER, "service"), fields("service", { dueKm: 1000.5 })));
    });

    it("NO con una última vez mal escrita", async () => {
        await assertFails(setDoc(reminder(MEMBER, "tax"), fields("tax", { lastDoneDate: "ayer" })));
    });

    it("NO con un campo de más", async () => {
        await assertFails(setDoc(reminder(MEMBER, "tax"), fields("tax", { createdBy: MEMBER })));
    });

    it("NO con una hora que no es la del servidor", async () => {
        await assertFails(setDoc(reminder(MEMBER, "tax"), fields("tax", { createdAt: Timestamp.now() })));
    });
});

describe("editar y marcar como hecho", () => {
    it("un miembro la marca como hecha: fecha nueva y última vez", async () => {
        await assertSucceeds(
            updateDoc(reminder(MEMBER, "itv"), {
                dueDate: "2029-03-03",
                lastDoneDate: "2027-02-20",
                updatedAt: serverTimestamp(),
            }),
        );
    });

    it("y lo deshace", async () => {
        await updateDoc(reminder(MEMBER, "itv"), {
            dueDate: "2029-03-03",
            lastDoneDate: "2027-02-20",
            updatedAt: serverTimestamp(),
        });
        await assertSucceeds(
            updateDoc(reminder(OWNER, "itv"), { dueDate: "2027-03-03", lastDoneDate: "", updatedAt: serverTimestamp() }),
        );
    });

    it("edita la nota", async () => {
        await assertSucceeds(updateDoc(reminder(MEMBER, "itv"), { note: "Estación de Coslada", updatedAt: serverTimestamp() }));
    });

    it("quita los kilómetros de una revisión", async () => {
        await setDoc(reminder(MEMBER, "service"), fields("service", { dueKm: 120000 }));
        await assertSucceeds(updateDoc(reminder(MEMBER, "service"), { dueKm: deleteField(), updatedAt: serverTimestamp() }));
    });

    it("quien no es miembro, NO", async () => {
        await assertFails(updateDoc(reminder(STRANGER, "itv"), { dueDate: "2029-03-03", updatedAt: serverTimestamp() }));
    });

    it("NO cambia el tipo", async () => {
        await assertFails(updateDoc(reminder(MEMBER, "itv"), { kind: "tax", updatedAt: serverTimestamp() }));
    });

    it("NO sin la hora del servidor, ni tocando la de creación", async () => {
        await assertFails(updateDoc(reminder(MEMBER, "itv"), { dueDate: "2029-03-03" }));
        await assertFails(updateDoc(reminder(MEMBER, "itv"), { createdAt: serverTimestamp(), updatedAt: serverTimestamp() }));
    });

    it("NO con una fecha mal escrita", async () => {
        await assertFails(updateDoc(reminder(MEMBER, "itv"), { dueDate: "2029-3-3", updatedAt: serverTimestamp() }));
    });
});

describe("borrar", () => {
    it("un miembro, sí; y deshacerlo es crearlo otra vez", async () => {
        await assertSucceeds(deleteDoc(reminder(MEMBER, "itv")));
        await assertSucceeds(setDoc(reminder(OWNER, "itv"), fields("itv", { dueDate: "2027-03-03" })));
    });

    it("quien no es miembro, NO", async () => {
        await assertFails(deleteDoc(reminder(STRANGER, "itv")));
    });
});
