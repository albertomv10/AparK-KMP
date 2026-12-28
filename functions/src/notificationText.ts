/**
 * Lo que dicen las notificaciones (spec 033), en los tres idiomas de la app.
 *
 * Las escribe el servidor, así que los nombres de los tipos de incidencia y de vencimiento están aquí
 * otra vez. `tools/test/notifications.test.ts` los compara con los `strings.xml` de la app, para que
 * una traducción cambiada allí no se quede vieja aquí.
 *
 * Nunca llevan la ubicación ni la nota de una incidencia: se leen con el móvil bloqueado (criterio 23).
 */
import type { DueNotice, Language } from "./notificationPlan";

export interface NoticeText {
    title: string;
    body: string;
}

/** Los nombres de los tipos de incidencia, por código, como `incident_type_*` en la app. */
export const INCIDENT_LABELS: Record<Language, Record<string, string>> = {
    es: {
        low_fuel: "Poco combustible",
        low_charge: "Poca carga",
        oil: "Aceite",
        washer_fluid: "Limpiaparabrisas",
        adblue: "AdBlue",
        warning_light: "Testigo encendido",
        wont_start: "No arranca",
        breakdown: "Avería",
        strange_noise: "Ruido extraño",
        bulb_out: "Luz fundida",
        puncture: "Pinchazo",
        low_pressure: "Presión baja",
        tyre_wear: "Desgaste",
        damage: "Golpe o arañazo",
        cleaning: "Limpieza",
        items_inside: "Objetos dentro",
    },
    en: {
        low_fuel: "Low fuel",
        low_charge: "Low charge",
        oil: "Oil",
        washer_fluid: "Washer fluid",
        adblue: "AdBlue",
        warning_light: "Warning light on",
        wont_start: "Won't start",
        breakdown: "Breakdown",
        strange_noise: "Strange noise",
        bulb_out: "Bulb out",
        puncture: "Flat tire",
        low_pressure: "Low pressure",
        tyre_wear: "Worn tread",
        damage: "Dent or scratch",
        cleaning: "Needs cleaning",
        items_inside: "Items left inside",
    },
    fr: {
        low_fuel: "Peu de carburant",
        low_charge: "Batterie faible",
        oil: "Huile",
        washer_fluid: "Lave-glace",
        adblue: "AdBlue",
        warning_light: "Voyant allumé",
        wont_start: "Ne démarre pas",
        breakdown: "Panne",
        strange_noise: "Bruit étrange",
        bulb_out: "Ampoule grillée",
        puncture: "Crevaison",
        low_pressure: "Pression basse",
        tyre_wear: "Usure",
        damage: "Choc ou rayure",
        cleaning: "Nettoyage",
        items_inside: "Objets à l'intérieur",
    },
};

/** Los nombres de los vencimientos fijos, como `reminder_kind_*` en la app. */
export const REMINDER_LABELS: Record<Language, Record<string, string>> = {
    es: { itv: "ITV", service: "Revisión", insurance: "Seguro", tax: "Impuesto de circulación", custom: "Otro" },
    en: { itv: "Inspection (ITV)", service: "Service", insurance: "Insurance", tax: "Road tax", custom: "Other" },
    fr: {
        itv: "Contrôle technique (ITV)",
        service: "Révision",
        insurance: "Assurance",
        tax: "Taxe de circulation",
        custom: "Autre",
    },
};

/** Lo que la app enseña para una incidencia de tipo desconocido, como `incident_untitled`. */
const INCIDENT_FALLBACK: Record<Language, string> = { es: "Incidencia", en: "Incident", fr: "Incident" };

/** Lo que la app enseña de una plaza sin nombre, como `place_unnamed`. */
const PLACE_UNNAMED: Record<Language, string> = { es: "su plaza", en: "its spot", fr: "sa place" };

/** Quien no tiene ni nombre ni email que enseñar. */
const SOMEONE: Record<Language, string> = { es: "Alguien", en: "Someone", fr: "Quelqu'un" };

const MONTHS: Record<Language, string[]> = {
    es: ["enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"],
    en: ["January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"],
    fr: ["janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août", "septembre", "octobre", "novembre", "décembre"],
};

function clean(value: unknown): string {
    return typeof value === "string" ? value.trim() : "";
}

function who(name: unknown, language: Language): string {
    return clean(name) || SOMEONE[language];
}

/** «27 de diciembre», «December 27», «27 décembre». Sin año: los avisos llegan como mucho una semana antes. */
export function dayText(date: string, language: Language): string {
    const [, month, day] = date.split("-").map(Number);
    const monthName = MONTHS[language][month - 1] ?? "";
    const dayNumber = String(day);
    switch (language) {
        case "en":
            return `${monthName} ${dayNumber}`;
        case "fr":
            return `${dayNumber === "1" ? "1er" : dayNumber} ${monthName}`;
        default:
            return `${dayNumber} de ${monthName}`;
    }
}

/** El nombre de una incidencia: el suyo si es personalizada, si no el de su tipo. */
export function incidentLabel(type: unknown, title: unknown, language: Language): string {
    if (type === "custom") return clean(title) || INCIDENT_FALLBACK[language];
    return (typeof type === "string" ? INCIDENT_LABELS[language][type] : undefined) ?? INCIDENT_FALLBACK[language];
}

/** El nombre de un vencimiento: el suyo si es personalizado, si no el de su tipo. */
export function reminderLabel(kind: unknown, title: unknown, language: Language): string {
    if (kind === "custom") return clean(title) || REMINDER_LABELS[language].custom;
    return (typeof kind === "string" ? REMINDER_LABELS[language][kind] : undefined) ?? REMINDER_LABELS[language].custom;
}

/**
 * Han aparcado. [place] es `null` si no es en su ubicación predeterminada, y `""` si lo es pero no
 * tiene nombre (spec 031).
 */
export function parkingText(vehicle: string, parker: unknown, place: string | null, language: Language): NoticeText {
    const name = who(parker, language);
    const spot = place === null ? null : clean(place) || PLACE_UNNAMED[language];
    switch (language) {
        case "en":
            return { title: vehicle, body: spot ? `${name} parked it at ${spot}` : `${name} parked it` };
        case "fr":
            return { title: vehicle, body: spot ? `${name} l'a garé à ${spot}` : `${name} l'a garé` };
        default:
            return { title: vehicle, body: spot ? `${name} lo ha aparcado en ${spot}` : `${name} lo ha aparcado` };
    }
}

/**
 * Quedan [minutes] minutos de zona regulada (spec 035), y a quién preguntar. [parker] es `null` para
 * quien lo aparcó, y si no hay nombre tampoco se dice nada. Dice los minutos y no la hora: el servidor
 * no sabe en qué zona horaria está cada móvil.
 */
export function regulatedText(vehicle: string, parker: string | null, minutes: number, language: Language): NoticeText {
    const name = clean(parker);
    const one = minutes === 1;
    switch (language) {
        case "en":
            return {
                title: vehicle,
                body: `${minutes} ${one ? "minute" : "minutes"} of paid parking left.` + (name ? ` ${name} parked it.` : ""),
            };
        case "fr":
            return {
                title: vehicle,
                body:
                    `Il reste ${minutes} ${one ? "minute" : "minutes"} de stationnement payant.` +
                    (name ? ` ${name} l'a garé.` : ""),
            };
        default:
            return {
                title: vehicle,
                body:
                    `${one ? "Queda 1 minuto" : `Quedan ${minutes} minutos`} de zona regulada.` +
                    (name ? ` Lo aparcó ${name}.` : ""),
            };
    }
}

export function incidentOpenedText(vehicle: string, reporter: unknown, label: string, language: Language): NoticeText {
    const name = who(reporter, language);
    switch (language) {
        case "en":
            return { title: `${vehicle}: new incident`, body: `${label}, reported by ${name}` };
        case "fr":
            return { title: `${vehicle} : nouvel incident`, body: `${label}, signalé par ${name}` };
        default:
            return { title: `${vehicle}: nueva incidencia`, body: `${label}, avisada por ${name}` };
    }
}

export function incidentResolvedText(vehicle: string, resolver: unknown, label: string, language: Language): NoticeText {
    const name = who(resolver, language);
    switch (language) {
        case "en":
            return { title: `${vehicle}: incident resolved`, body: `${label}, resolved by ${name}` };
        case "fr":
            return { title: `${vehicle} : incident résolu`, body: `${label}, résolu par ${name}` };
        default:
            return { title: `${vehicle}: incidencia resuelta`, body: `${label}, resuelta por ${name}` };
    }
}

export function dueText(vehicle: string, label: string, notice: DueNotice, dueDate: string, language: Language): NoticeText {
    const day = dayText(dueDate, language);
    const title = language === "fr" ? `${vehicle} : ${label}` : `${vehicle}: ${label}`;
    switch (language) {
        case "en":
            return {
                title,
                body:
                    notice === "week" ? `Due in a week, on ${day}.`
                    : notice === "day" ? `Due tomorrow, ${day}.`
                    : `It expired yesterday, ${day}. Mark it as done once it's sorted.`,
            };
        case "fr":
            return {
                title,
                body:
                    notice === "week" ? `Échéance dans une semaine, le ${day}.`
                    : notice === "day" ? `Échéance demain, le ${day}.`
                    : `Échu hier, le ${day}. Marque-le comme fait une fois réglé.`,
            };
        default:
            return {
                title,
                body:
                    notice === "week" ? `Vence en una semana, el ${day}.`
                    : notice === "day" ? `Vence mañana, ${day}.`
                    : `Venció ayer, ${day}. Márcalo como hecho cuando esté al día.`,
            };
    }
}
