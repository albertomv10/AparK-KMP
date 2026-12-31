/**
 * Tests de las reglas de `users` tras la spec 011.
 *
 * El nombre pasa a ser texto libre que ven los demás miembros, así que se valida; pero solo cuando
 * cambia, para no dejar bloqueados los documentos que ya traían un nombre largo de Google.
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
    arrayRemove,
    arrayUnion,
    deleteDoc,
    doc,
    getDoc,
    serverTimestamp,
    setDoc,
    Timestamp,
    updateDoc,
} from "firebase/firestore";

const ME = "uid_me";
const OTHER = "uid_other";

/** 41 caracteres: uno más de lo que se acepta. */
const TOO_LONG = "x".repeat(41);

let env: RulesTestEnvironment;

beforeAll(async () => {
    env = await initializeTestEnvironment({
        // Distinto del de `vehicles.rules.test.ts`: vitest corre los ficheros en paralelo, y los
        // dos limpian la base antes de cada test.
        projectId: "apark-rules-users-test",
        firestore: { rules: readFileSync("../firestore.rules", "utf8") },
    });
});

afterAll(async () => env?.cleanup());

beforeEach(async () => {
    await env.clearFirestore();
    await env.withSecurityRulesDisabled(async (context) => {
        await setDoc(doc(context.firestore(), "users", ME), {
            email: "me@apark.test",
            name: "Yo",
            userVehicles: ["a", "b"],
        });
        // Un documento de antes de esta regla, sembrado con un displayName de Google largo.
        await setDoc(doc(context.firestore(), "users", OTHER), {
            email: "other@apark.test",
            name: TOO_LONG,
            userVehicles: ["c", "d"],
        });
    });
});

const as = (uid: string) => env.authenticatedContext(uid).firestore();

describe("leer y crear", () => {
    it("cada uno lee el suyo", async () => {
        await assertSucceeds(getDoc(doc(as(ME), "users", ME)));
    });

    it("NO se lee el de otro", async () => {
        await assertFails(getDoc(doc(as(ME), "users", OTHER)));
    });

    it("se crea el propio, aunque traiga el nombre largo de un proveedor", async () => {
        await assertSucceeds(setDoc(doc(as("uid_new"), "users", "uid_new"), { email: "n@apark.test", name: TOO_LONG }));
    });
});

describe("cambiar el nombre", () => {
    it("uno cambia el suyo", async () => {
        await assertSucceeds(updateDoc(doc(as(ME), "users", ME), { name: "Eduardo", updatedAt: 1 }));
    });

    it("con 40 caracteres vale", async () => {
        await assertSucceeds(updateDoc(doc(as(ME), "users", ME), { name: "x".repeat(40) }));
    });

    it("NO con 41 caracteres", async () => {
        await assertFails(updateDoc(doc(as(ME), "users", ME), { name: TOO_LONG }));
    });

    it("NO vacío", async () => {
        await assertFails(updateDoc(doc(as(ME), "users", ME), { name: "" }));
    });

    it("NO algo que no sea texto", async () => {
        await assertFails(updateDoc(doc(as(ME), "users", ME), { name: 42 }));
    });

    it("NO el de otro", async () => {
        await assertFails(updateDoc(doc(as(ME), "users", OTHER), { name: "Secuestrado" }));
    });
});

describe("lo que no toca el nombre", () => {
    it("un documento con nombre antiguo largo puede seguir reordenando", async () => {
        await assertSucceeds(updateDoc(doc(as(OTHER), "users", OTHER), { userVehicles: ["d", "c"] }));
    });

    it("sincronizar el email no se ve afectado", async () => {
        await assertSucceeds(updateDoc(doc(as(ME), "users", ME), { email: "nuevo@apark.test", updatedAt: 2 }));
    });
});

describe("las notificaciones (spec 033)", () => {
    it("se apaga o enciende un tipo, con su ruta", async () => {
        await assertSucceeds(updateDoc(doc(as(ME), "users", ME), { "notifications.parking": false }));
        await assertSucceeds(updateDoc(doc(as(ME), "users", ME), { "notifications.dueDates": true }));
        await assertSucceeds(updateDoc(doc(as(ME), "users", ME), { "notifications.regulated": false }));
    });

    it("NO un tipo que no existe", async () => {
        await assertFails(updateDoc(doc(as(ME), "users", ME), { "notifications.spam": false }));
    });

    it("NO algo que no sea un booleano", async () => {
        await assertFails(updateDoc(doc(as(ME), "users", ME), { "notifications.parking": "no" }));
        await assertFails(updateDoc(doc(as(ME), "users", ME), { "notifications.regulated": "no" }));
        await assertFails(updateDoc(doc(as(ME), "users", ME), { notifications: "todo" }));
    });

    it("se silencia y se deja de silenciar un vehículo", async () => {
        await assertSucceeds(updateDoc(doc(as(ME), "users", ME), { mutedVehicles: arrayUnion("v1") }));
        await assertSucceeds(updateDoc(doc(as(ME), "users", ME), { mutedVehicles: arrayRemove("v1") }));
    });

    it("NO una lista de más de 100, ni algo que no sea lista", async () => {
        const many = Array.from({ length: 101 }, (_, i) => `v${i}`);
        await assertFails(updateDoc(doc(as(ME), "users", ME), { mutedVehicles: many }));
        await assertFails(updateDoc(doc(as(ME), "users", ME), { mutedVehicles: "v1" }));
    });

    it("NO en el documento de otro", async () => {
        await assertFails(updateDoc(doc(as(ME), "users", OTHER), { "notifications.parking": false }));
        await assertFails(updateDoc(doc(as(ME), "users", OTHER), { mutedVehicles: arrayUnion("v1") }));
    });
});

describe("los móviles (spec 033)", () => {
    const device = () => ({
        token: "fcm-token",
        platform: "android",
        language: "es",
        updatedAt: 1,
        expiresAt: Timestamp.fromMillis(Date.now() + 60 * 24 * 60 * 60 * 1000),
    });
    const mine = (uid = ME) => doc(as(uid), "users", ME, "devices", "install-1");

    it("cada uno registra, lee, cambia y borra los suyos", async () => {
        await assertSucceeds(setDoc(mine(), device()));
        await assertSucceeds(getDoc(mine()));
        await assertSucceeds(setDoc(mine(), { ...device(), language: "en", updatedAt: 2 }));
        await assertSucceeds(deleteDoc(mine()));
    });

    it("NO los de otro: ni leer, ni escribir, ni borrar", async () => {
        await env.withSecurityRulesDisabled(async (context) => {
            await setDoc(doc(context.firestore(), "users", ME, "devices", "install-1"), device());
        });
        await assertFails(getDoc(mine(OTHER)));
        await assertFails(setDoc(mine(OTHER), device()));
        await assertFails(deleteDoc(mine(OTHER)));
    });

    it("NO con campos de más o de menos", async () => {
        await assertFails(setDoc(mine(), { ...device(), extra: 1 }));
        const { language: _language, ...missing } = device();
        await assertFails(setDoc(mine(), missing));
    });

    it("NO con valores fuera de lo previsto", async () => {
        await assertFails(setDoc(mine(), { ...device(), platform: "web" }));
        await assertFails(setDoc(mine(), { ...device(), language: "de" }));
        await assertFails(setDoc(mine(), { ...device(), token: "" }));
        await assertFails(setDoc(mine(), { ...device(), token: "x".repeat(4097) }));
        await assertFails(setDoc(mine(), { ...device(), expiresAt: 5 }));
    });
});

describe("el registro de avisos enviados (spec 033)", () => {
    it("NO lo lee ni lo escribe ningún cliente", async () => {
        await assertFails(getDoc(doc(as(ME), "notificationLog", "x")));
        await assertFails(setDoc(doc(as(ME), "notificationLog", "x"), { expiresAt: 1 }));
    });
});

describe("las normas de uso (spec 037)", () => {
    const accept = (terms: unknown, uid = ME) => setDoc(doc(as(ME), "users", uid), { terms }, { merge: true });

    it("se aceptan, y se vuelven a aceptar cuando cambian", async () => {
        await assertSucceeds(accept({ version: 1, acceptedAt: serverTimestamp() }));
        await assertSucceeds(accept({ version: 2, acceptedAt: serverTimestamp() }));
    });

    it("aunque falte el documento", async () => {
        const db = as("uid_new");
        await assertSucceeds(
            setDoc(doc(db, "users", "uid_new"), { terms: { version: 1, acceptedAt: serverTimestamp() } }, { merge: true })
        );
    });

    it("NO con una versión que no lo es, ni con una hora puesta a mano", async () => {
        await assertFails(accept({ version: 0, acceptedAt: serverTimestamp() }));
        await assertFails(accept({ version: "1", acceptedAt: serverTimestamp() }));
        await assertFails(accept({ version: 1, acceptedAt: Timestamp.fromMillis(1) }));
        await assertFails(accept({ version: 1 }));
        await assertFails(accept({ version: 1, acceptedAt: serverTimestamp(), extra: true }));
        await assertFails(accept(true));
    });

    it("NO por otro", async () => {
        await assertFails(accept({ version: 1, acceptedAt: serverTimestamp() }, OTHER));
    });

    it("sin aceptarlas se sigue pudiendo todo lo demás: la 2.3.0 no las conoce", async () => {
        await assertSucceeds(updateDoc(doc(as(ME), "users", ME), { name: "Edu", userVehicles: ["b", "a"] }));
    });

    it("y aceptadas no estorban al resto", async () => {
        await assertSucceeds(accept({ version: 1, acceptedAt: serverTimestamp() }));
        await assertSucceeds(updateDoc(doc(as(ME), "users", ME), { name: "Edu" }));
    });
});

describe("las denuncias (spec 037)", () => {
    it("NO las lee ni las escribe ningún cliente, tampoco quien la puso", async () => {
        await env.withSecurityRulesDisabled(async (context) => {
            await setDoc(doc(context.firestore(), "reports", "r1"), { reporterId: ME, reportedId: OTHER });
        });
        await assertFails(getDoc(doc(as(ME), "reports", "r1")));
        await assertFails(getDoc(doc(as(OTHER), "reports", "r1")));
        await assertFails(setDoc(doc(as(ME), "reports", "r2"), { reporterId: ME, reportedId: OTHER }));
        await assertFails(deleteDoc(doc(as(ME), "reports", "r1")));
    });
});
