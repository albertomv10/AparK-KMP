/**
 * Los datos de las capturas de la ficha de Google Play (spec 034), en los emuladores.
 *
 *   npm --prefix tools run seed && npm --prefix tools run store-demo -- es
 *
 * Parte de la semilla y le cambia los nombres, los colores y las horas, en el idioma que se le pida: una
 * captura en inglés con «Coche de Alberto» no vale. Solo funciona contra los emuladores, como la semilla.
 */
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore } from "firebase-admin/firestore";
import { ALBERTO, EDU, TERMS_VERSION } from "./seed-emulators";

const TEXTS = {
    es: { car: "Coche familiar", van: "Furgoneta", bike: "Moto", garage: "Garaje", workshop: "Taller Centro", notes: ["Queda para unos 50 km", "Rayón en la puerta"], extra: "Escobillas" },
    en: { car: "Family car", van: "Van", bike: "Motorbike", garage: "Garage", workshop: "City Garage", notes: ["Enough for about 50 km", "Scratch on the door"], extra: "Wiper blades" },
    fr: { car: "Voiture familiale", van: "Fourgon", bike: "Moto", garage: "Garage", workshop: "Garage du Centre", notes: ["Reste environ 50 km", "Rayure sur la portière"], extra: "Essuie-glaces" },
} as const;

const CAR = "seed-vehicle-compartido";
const VAN = "seed-vehicle-sin-aparcar";
const BIKE = "seed-vehicle-aparcado";
const MINUTE = 60 * 1000;

async function main(): Promise<void> {
    if (!process.env.FIRESTORE_EMULATOR_HOST || !process.env.FIREBASE_AUTH_EMULATOR_HOST) {
        throw new Error("Solo contra los emuladores: faltan FIRESTORE_EMULATOR_HOST y FIREBASE_AUTH_EMULATOR_HOST");
    }
    const language = process.argv[2] as keyof typeof TEXTS;
    const t = TEXTS[language];
    if (!t) throw new Error(`Idioma: ${Object.keys(TEXTS).join(", ")}`);

    initializeApp({ projectId: "apark-dev" });
    const db = getFirestore();
    const people = [{ ...ALBERTO, name: "Laura" }, { ...EDU, name: "Dani" }];
    for (const p of people) {
        await getAuth().updateUser(p.uid, { displayName: p.name });
        // Con las normas aceptadas: en las capturas no sale su pantalla (spec 037).
        await db.doc(`users/${p.uid}`).update({ name: p.name, terms: { version: TERMS_VERSION, acceptedAt: new Date() } });
    }
    const [laura, dani] = people.map(({ uid, name, email }) => ({ uid, name, email }));
    const now = Date.now();

    await db.doc(`vehicles/${CAR}`).update({
        name: t.car, licensePlate: "1234 BCD", make: "", model: "", color: "blue",
        lastLocation: { latitude: 40.4155, longitude: -3.7074, timestamp: now - 25 * MINUTE, user: dani, atDefaultPlace: false, regulatedUntil: now + 95 * MINUTE },
        defaultPlace: { name: t.garage, latitude: 40.4149, longitude: -3.7065 },
    });
    await db.doc(`vehicles/${VAN}`).update({
        name: t.van, licensePlate: "5678 FGH", make: "", model: "", color: "white", avatar: "van", memberIds: [laura.uid, dani.uid],
        lastLocation: { latitude: 40.4193, longitude: -3.7010, timestamp: now - 26 * 60 * MINUTE, user: laura, atDefaultPlace: false },
    });
    await db.doc(`vehicles/${BIKE}`).update({
        name: t.bike, licensePlate: "9012 JKL", type: "motorcycle", color: "red", powertrain: "combustion", fuel: "petrol", avatar: "",
        lastLocation: { latitude: 40.4168, longitude: -3.7038, timestamp: now - 3 * 60 * MINUTE, user: laura, atDefaultPlace: true },
        defaultPlace: { name: t.garage, latitude: 40.4168, longitude: -3.7038 },
    });
    await db.doc(`users/${laura.uid}`).update({ userVehicles: [CAR, BIKE, VAN] });

    // De las incidencias, las dos que se explican solas; las demás traen notas en español.
    const incidents = db.collection(`vehicles/${CAR}/incidents`);
    for (const doc of (await incidents.get()).docs) {
        const note = { "seed-incident-gasolina": t.notes[0], "seed-incident-golpe": t.notes[1] }[doc.id];
        await (note ? doc.ref.update({ note }) : doc.ref.delete());
    }
    await db.recursiveDelete(db.collection(`vehicles/${VAN}/incidents`));

    const reminders = db.collection(`vehicles/${CAR}/reminders`);
    await reminders.doc("itv").update({ note: "" });
    await reminders.doc("insurance").update({ dueDate: new Date(now + 24 * 24 * 60 * MINUTE).toISOString().slice(0, 10) });
    await reminders.doc("seed-reminder-zona-azul").delete();

    for (const doc of (await db.collection(`vehicles/${CAR}/maintenance`).get()).docs) {
        await doc.ref.update({ note: "", workshop: doc.data().workshop ? t.workshop : "", ...(doc.data().type === "custom" ? { title: t.extra } : {}) });
    }
    console.log(`Datos de la ficha en ${language}`);
}

main().catch((error) => {
    console.error(error);
    process.exit(1);
});
