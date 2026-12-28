/**
 * Las notificaciones de las specs 033 y 035: a quién, cuándo y qué dicen. Funciones puras: sin emulador.
 */
import { readFileSync } from "node:fs";
import { describe, expect, it } from "vitest";
import {
    addDays,
    datesToQuery,
    dueLogKey,
    dueNoticeFor,
    hasMuted,
    isDeadToken,
    languageOf,
    parkingNotice,
    recipients,
    REGULATED_LEAD_MS,
    regulatedLogKey,
    regulatedMinutesLeft,
    regulatedNoticeAt,
    SAME_PARKER_WINDOW_MS,
    todayIn,
    wantsNotice,
} from "../../functions/src/notificationPlan";
import {
    dayText,
    dueText,
    INCIDENT_LABELS,
    incidentLabel,
    incidentOpenedText,
    parkingText,
    regulatedText,
    REMINDER_LABELS,
    reminderLabel,
} from "../../functions/src/notificationText";

const at = (timestamp: number, uid = "edu") => ({ latitude: 1, longitude: 2, timestamp, user: { uid, name: "Edu" } });

describe("parkingNotice", () => {
    it("un aparcamiento nuevo avisa, con quien aparcó como autor", () => {
        expect(parkingNotice(at(1_000, "ana"), at(2_000, "edu"))).toBe("edu");
    });

    it("el primer aparcamiento de un vehículo también", () => {
        expect(parkingNotice(undefined, at(2_000))).toBe("edu");
        expect(parkingNotice(null, at(2_000))).toBe("edu");
    });

    it("«Deshacer», que devuelve la ubicación anterior con su hora, NO avisa", () => {
        expect(parkingNotice(at(2_000, "edu"), at(1_000, "ana"))).toBeNull();
    });

    it("cambiar solo la hora de fin del regulado NO avisa", () => {
        expect(parkingNotice(at(2_000), { ...at(2_000), regulatedUntil: 9_999 })).toBeNull();
    });

    it("la misma persona recolocando el pin al momento NO avisa", () => {
        expect(parkingNotice(at(1_000), at(1_000 + SAME_PARKER_WINDOW_MS - 1))).toBeNull();
    });

    it("la misma persona pasado el margen, sí", () => {
        expect(parkingNotice(at(1_000), at(1_000 + SAME_PARKER_WINDOW_MS))).toBe("edu");
    });

    it("otra persona dentro del margen, sí", () => {
        expect(parkingNotice(at(1_000, "ana"), at(1_001, "edu"))).toBe("edu");
    });

    it("sin autor, o sin ubicación, no", () => {
        expect(parkingNotice(at(1_000), { timestamp: 2_000 })).toBeNull();
        expect(parkingNotice(at(1_000), null)).toBeNull();
    });
});

describe("el fin del aparcamiento regulado (spec 035)", () => {
    const MINUTE = 60_000;
    const NOW = 1_800_000_000_000;
    const until = NOW + 60 * MINUTE;
    const parked = (regulatedUntil?: unknown) => ({ ...at(1_000), regulatedUntil });

    it("poner una hora programa el aviso 5 minutos antes", () => {
        expect(REGULATED_LEAD_MS).toBe(5 * MINUTE);
        expect(regulatedNoticeAt(parked(), parked(until), NOW)).toEqual({ until, at: until - 5 * MINUTE });
        expect(regulatedNoticeAt(parked(null), parked(until), NOW)?.until).toBe(until);
    });

    it("cambiarla programa otro", () => {
        const later = until + 60 * MINUTE;
        expect(regulatedNoticeAt(parked(until), parked(later), NOW)).toEqual({ until: later, at: later - 5 * MINUTE });
    });

    it("«Deshacer» devuelve la ubicación con su hora, y vuelve a programarse", () => {
        expect(regulatedNoticeAt(at(2_000), parked(until), NOW)?.until).toBe(until);
    });

    it("no si no cambia, si se quita o si no se puede leer", () => {
        expect(regulatedNoticeAt(parked(until), parked(until), NOW)).toBeNull();
        expect(regulatedNoticeAt(parked(until), parked(null), NOW)).toBeNull();
        expect(regulatedNoticeAt(parked(until), at(2_000), NOW)).toBeNull();
        expect(regulatedNoticeAt(parked(until), null, NOW)).toBeNull();
        expect(regulatedNoticeAt(parked(), parked("10:00"), NOW)).toBeNull();
    });

    it("no si quedan 5 minutos o menos", () => {
        expect(regulatedNoticeAt(parked(), parked(NOW + 5 * MINUTE), NOW)).toBeNull();
        expect(regulatedNoticeAt(parked(), parked(NOW - MINUTE), NOW)).toBeNull();
        expect(regulatedNoticeAt(parked(), parked(NOW + 5 * MINUTE + 1), NOW)).not.toBeNull();
    });

    it("al ejecutarse, los minutos que quedan de verdad, hacia arriba", () => {
        expect(regulatedMinutesLeft(parked(until), until, until - 5 * MINUTE + 3_000)).toBe(5);
        expect(regulatedMinutesLeft(parked(until), until, until - 2 * MINUTE)).toBe(2);
        expect(regulatedMinutesLeft(parked(until), until, until - 1)).toBe(1);
    });

    it("al ejecutarse, nada si la hora ya no es esa o ya ha pasado", () => {
        const now = until - 5 * MINUTE;
        expect(regulatedMinutesLeft(parked(until + 1), until, now)).toBeNull();
        expect(regulatedMinutesLeft(parked(null), until, now)).toBeNull();
        expect(regulatedMinutesLeft(at(2_000), until, now)).toBeNull();
        expect(regulatedMinutesLeft(undefined, until, now)).toBeNull();
        expect(regulatedMinutesLeft(parked(until), until, until)).toBeNull();
    });

    it("la clave lleva el vehículo y la hora", () => {
        expect(regulatedLogKey("v1", until)).toBe(`regulated_v1_${until}`);
    });

    it("lo recibe quien no lo ha apagado ni silenciado, y no quien puso la hora", () => {
        const profiles = {
            ana: { notifications: { regulated: false } },
            luz: { mutedVehicles: ["v1"] },
            eva: { notifications: { parking: false } },
        };
        expect(recipients(["edu", "ana", "luz", "eva", "leo"], "edu", profiles, "regulated", "v1")).toEqual(["eva", "leo"]);
    });

    it("dice los minutos y quién lo aparcó, en los tres idiomas", () => {
        expect(regulatedText("Tiguan", "Edu", 5, "es")).toEqual({
            title: "Tiguan",
            body: "Quedan 5 minutos de zona regulada. Lo aparcó Edu.",
        });
        expect(regulatedText("Tiguan", "Edu", 5, "en").body).toBe("5 minutes of paid parking left. Edu parked it.");
        expect(regulatedText("Tiguan", "Edu", 5, "fr").body).toBe(
            "Il reste 5 minutes de stationnement payant. Edu l'a garé."
        );
    });

    it("sin quién lo aparcó, y en singular", () => {
        expect(regulatedText("Tiguan", null, 1, "es").body).toBe("Queda 1 minuto de zona regulada.");
        expect(regulatedText("Tiguan", " ", 1, "en").body).toBe("1 minute of paid parking left.");
        expect(regulatedText("Tiguan", null, 1, "fr").body).toBe("Il reste 1 minute de stationnement payant.");
    });
});

describe("recipients", () => {
    const members = ["ana", "edu", "luz"];

    it("todos menos quien lo hizo", () => {
        expect(recipients(members, "edu", {}, "parking", "v1")).toEqual(["ana", "luz"]);
    });

    it("sin autor (vencimientos), todos", () => {
        expect(recipients(members, null, {}, "dueDates", "v1")).toEqual(members);
    });

    it("quien ha apagado ese tipo no, pero sí los demás tipos", () => {
        const profiles = { ana: { notifications: { parking: false } } };
        expect(recipients(members, "edu", profiles, "parking", "v1")).toEqual(["luz"]);
        expect(recipients(members, "edu", profiles, "incidentOpened", "v1")).toEqual(["ana", "luz"]);
    });

    it("quien ha silenciado el vehículo no recibe nada de él, pero sí de otros", () => {
        const profiles = { luz: { mutedVehicles: ["v1"] } };
        expect(recipients(members, null, profiles, "dueDates", "v1")).toEqual(["ana", "edu"]);
        expect(recipients(members, null, profiles, "dueDates", "v2")).toEqual(members);
    });

    it("ignora duplicados, ids vacíos y lo que no es texto", () => {
        expect(recipients(["ana", "ana", "", 7, "luz"], null, {}, "parking", "v1")).toEqual(["ana", "luz"]);
    });

    it("sin memberIds legible, nadie", () => {
        expect(recipients(undefined, null, {}, "parking", "v1")).toEqual([]);
    });
});

describe("wantsNotice y hasMuted", () => {
    it("lo que no está apagado expresamente, está encendido", () => {
        expect(wantsNotice(undefined, "parking")).toBe(true);
        expect(wantsNotice({}, "parking")).toBe(true);
        expect(wantsNotice({ notifications: {} }, "parking")).toBe(true);
        expect(wantsNotice({ notifications: { parking: true } }, "parking")).toBe(true);
        expect(wantsNotice({ notifications: { parking: false } }, "parking")).toBe(false);
    });

    it("silenciado solo si el vehículo está en la lista", () => {
        expect(hasMuted({ mutedVehicles: ["v1"] }, "v1")).toBe(true);
        expect(hasMuted({ mutedVehicles: ["v1"] }, "v2")).toBe(false);
        expect(hasMuted({ mutedVehicles: "v1" }, "v1")).toBe(false);
        expect(hasMuted(undefined, "v1")).toBe(false);
    });
});

describe("fechas de los vencimientos", () => {
    it("addDays cruza meses y años", () => {
        expect(addDays("2026-12-28", 7)).toBe("2027-01-04");
        expect(addDays("2027-03-01", -1)).toBe("2027-02-28");
        expect(addDays("2028-03-01", -1)).toBe("2028-02-29");
    });

    it("hoy en Madrid, no en UTC", () => {
        // 23:30 UTC del 31 es ya el 1 en Madrid (UTC+1 en invierno).
        expect(todayIn("Europe/Madrid", new Date("2026-12-31T23:30:00Z"))).toBe("2027-01-01");
        expect(todayIn("Europe/Madrid", new Date("2026-12-31T08:00:00Z"))).toBe("2026-12-31");
    });

    it("se consultan dentro de una semana, mañana y ayer", () => {
        expect(datesToQuery("2026-12-20")).toEqual(["2026-12-27", "2026-12-21", "2026-12-19"]);
    });

    it("cada fecha da su aviso, y las demás ninguno", () => {
        expect(dueNoticeFor("2026-12-20", "2026-12-27")).toBe("week");
        expect(dueNoticeFor("2026-12-20", "2026-12-21")).toBe("day");
        expect(dueNoticeFor("2026-12-20", "2026-12-19")).toBe("expired");
        expect(dueNoticeFor("2026-12-20", "2026-12-20")).toBeNull();
        expect(dueNoticeFor("2026-12-20", "2026-12-26")).toBeNull();
        expect(dueNoticeFor("2026-12-20", "2026-12-18")).toBeNull();
        expect(dueNoticeFor("2026-12-20", "")).toBeNull();
        expect(dueNoticeFor("2026-12-20", undefined)).toBeNull();
    });

    it("la clave del registro lleva la fecha, para que una fecha nueva sea otro aviso", () => {
        expect(dueLogKey("v1", "itv", "week", "2026-12-27")).toBe("due_v1_itv_week_2026-12-27");
        expect(dueLogKey("v1", "itv", "week", "2027-01-03")).not.toBe(dueLogKey("v1", "itv", "week", "2026-12-27"));
    });
});

describe("idioma y tokens", () => {
    it("lo que no es inglés ni francés, español", () => {
        expect(languageOf("en")).toBe("en");
        expect(languageOf("fr")).toBe("fr");
        expect(languageOf("de")).toBe("es");
        expect(languageOf(undefined)).toBe("es");
    });

    it("solo se borra un móvil cuando FCM dice que ese token no existe", () => {
        expect(isDeadToken("messaging/registration-token-not-registered")).toBe(true);
        expect(isDeadToken("messaging/invalid-registration-token")).toBe(true);
        expect(isDeadToken("messaging/invalid-argument")).toBe(false);
        expect(isDeadToken("messaging/internal-error")).toBe(false);
    });
});

describe("los textos", () => {
    it("aparcar: quién, y la plaza si es la habitual; sin coordenadas", () => {
        expect(parkingText("Golf", "Edu", null, "es")).toEqual({ title: "Golf", body: "Edu lo ha aparcado" });
        expect(parkingText("Golf", "Edu", "Garaje", "es").body).toBe("Edu lo ha aparcado en Garaje");
        expect(parkingText("Golf", "Edu", "", "es").body).toBe("Edu lo ha aparcado en su plaza");
        expect(parkingText("Golf", "", null, "en").body).toBe("Someone parked it");
    });

    it("incidencias: el tipo traducido, o el nombre de una personalizada, sin la nota", () => {
        expect(incidentLabel("puncture", "", "es")).toBe("Pinchazo");
        expect(incidentLabel("puncture", "", "en")).toBe("Flat tire");
        expect(incidentLabel("custom", "  Retrovisor  ", "fr")).toBe("Retrovisor");
        expect(incidentLabel("custom", "", "es")).toBe("Incidencia");
        expect(incidentLabel("futuro", "", "es")).toBe("Incidencia");
        expect(incidentOpenedText("Golf", "Ana", "Pinchazo", "es")).toEqual({
            title: "Golf: nueva incidencia",
            body: "Pinchazo, avisada por Ana",
        });
    });

    it("vencimientos: el tipo o su nombre, y la fecha sin año", () => {
        expect(reminderLabel("itv", "", "es")).toBe("ITV");
        expect(reminderLabel("custom", "Zona azul", "es")).toBe("Zona azul");
        expect(dayText("2027-01-01", "es")).toBe("1 de enero");
        expect(dayText("2027-01-01", "en")).toBe("January 1");
        expect(dayText("2027-01-01", "fr")).toBe("1er janvier");
        expect(dueText("Golf", "ITV", "week", "2026-12-27", "es")).toEqual({
            title: "Golf: ITV",
            body: "Vence en una semana, el 27 de diciembre.",
        });
        expect(dueText("Golf", "ITV", "day", "2026-12-21", "es").body).toBe("Vence mañana, 21 de diciembre.");
        expect(dueText("Golf", "ITV", "expired", "2026-12-19", "es").body).toContain("Venció ayer");
    });
});

describe("los nombres coinciden con los de la app", () => {
    const resources = "../composeApp/src/commonMain/composeResources";
    const folders = { es: "values", en: "values-en", fr: "values-fr" } as const;

    /** Las cadenas de un `strings.xml`, sin escapes: el plugin de Compose no escapa apóstrofos. */
    function strings(folder: string): Record<string, string> {
        const xml = readFileSync(`${resources}/${folder}/strings.xml`, "utf8");
        const entries = [...xml.matchAll(/<string name="([^"]+)">([^<]*)<\/string>/g)];
        return Object.fromEntries(entries.map(([, name, value]) => [name, value.replace(/&amp;/g, "&")]));
    }

    for (const [language, folder] of Object.entries(folders) as [keyof typeof folders, string][]) {
        it(`incidencias y vencimientos en ${language}`, () => {
            const app = strings(folder);
            for (const [code, label] of Object.entries(INCIDENT_LABELS[language])) {
                expect(label, `incident_type_${code}`).toBe(app[`incident_type_${code}`]);
            }
            // Y no falta ninguno: un tipo nuevo en la app tiene que llegar también aquí.
            const appIncidents = Object.keys(app)
                .filter((name) => name.startsWith("incident_type_") && name !== "incident_type_custom")
                .map((name) => name.slice("incident_type_".length));
            expect(Object.keys(INCIDENT_LABELS[language]).sort()).toEqual(appIncidents.sort());
            for (const [code, label] of Object.entries(REMINDER_LABELS[language])) {
                expect(label, `reminder_kind_${code}`).toBe(app[`reminder_kind_${code}`]);
            }
        });
    }
});
