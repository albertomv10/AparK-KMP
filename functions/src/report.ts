import { FieldValue, getFirestore, Timestamp } from "firebase-admin/firestore";
import * as logger from "firebase-functions/logger";
import { CallableRequest, HttpsError } from "firebase-functions/v2/https";
import { displayNameOf } from "./membersPlan";
import { canReport, parseReport, REPORT_TTL_MS, reportDocument } from "./reportPlan";
import { requireUid } from "./requireUid";

const REPORTS_COLLECTION = "reports";
const VEHICLES_COLLECTION = "vehicles";
const USERS_COLLECTION = "users";

export type ReportMemberResult = { status: "ok" } | { status: "not-member" };

/**
 * Denuncia a otro miembro de un vehículo (spec 037).
 *
 * Va en el servidor porque nadie puede leer las denuncias, ni la suya quien la puso, y porque los nombres
 * que lleva los copia de los documentos: la app no puede inventarlos.
 *
 * A la persona denunciada no se le avisa. A Alberto sí: la línea del registro de abajo dispara la alerta de
 * Google Cloud que le manda un correo (ver `docs/FIREBASE.md`). **Su texto es parte del filtro**: si cambia,
 * hay que cambiarlo también en la alerta de los dos proyectos. Lleva el motivo y el id, y nada que diga
 * quién es quién: los registros los conserva Google 30 días y el correo sale de aquí.
 */
export async function reportMemberHandler(request: CallableRequest<unknown>): Promise<ReportMemberResult> {
    const uid = requireUid(request);
    const input = parseReport(request.data);
    if (!input) {
        throw new HttpsError("invalid-argument", "A vehicle, a member and a valid reason are required.");
    }

    const firestore = getFirestore();
    const vehicle = (await firestore.collection(VEHICLES_COLLECTION).doc(input.vehicleId).get()).data();
    if (!vehicle || !canReport(vehicle.memberIds, uid, input.memberId)) {
        return { status: "not-member" };
    }

    const reported = await firestore.collection(USERS_COLLECTION).doc(input.memberId).get();
    const report = await firestore.collection(REPORTS_COLLECTION).add({
        ...reportDocument(
            input,
            { uid, email: request.auth?.token.email },
            displayNameOf(reported.data()),
            vehicle
        ),
        createdAt: FieldValue.serverTimestamp(),
        expiresAt: Timestamp.fromMillis(Date.now() + REPORT_TTL_MS),
    });

    logger.warn("Member reported", { reason: input.reason, reportId: report.id });
    return { status: "ok" };
}
