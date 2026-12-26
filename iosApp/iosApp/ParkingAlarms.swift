import Foundation
import SwiftUI
import UserNotifications
import AlarmKit
import ComposeApp

/// Los avisos del aparcamiento regulado del lado de Swift (spec 030).
///
/// - **La alarma**: AlarmKit, desde iOS 26, que suena aunque el móvil esté en silencio o con un modo
///   de concentración. Es una API de Swift con genéricos, así que Kotlin no la puede llamar: Kotlin
///   deja tres variables (`iosAlarmAvailable`, `iosAlarmSchedule`, `iosAlarmCancel`) y esto las llena.
///   No pide entitlement, solo `NSAlarmKitUsageDescription` y el permiso del usuario.
/// - **Tocar la notificación**: el delegado pasa el vehículo a Kotlin, que abre el mapa en él.
enum ParkingAlarms {
    static func install() {
        UNUserNotificationCenter.current().delegate = ParkingNotificationDelegate.shared

        IosParkingRemindersKt.iosAlarmAvailable = {
            if #available(iOS 26.0, *) {
                return KotlinBoolean(bool: AlarmManager.shared.authorizationState != .denied)
            }
            return KotlinBoolean(bool: false)
        }
        IosParkingRemindersKt.iosAlarmSchedule = { vehicleId, title, at, done in
            guard #available(iOS 26.0, *) else {
                _ = done(KotlinBoolean(bool: false))
                return
            }
            let date = Date(timeIntervalSince1970: at.doubleValue)
            Task {
                let ok = await schedule(vehicleId: vehicleId, title: title, at: date)
                _ = done(KotlinBoolean(bool: ok))
            }
        }
        IosParkingRemindersKt.iosAlarmCancel = { vehicleId in
            if #available(iOS 26.0, *) { cancel(vehicleId: vehicleId) }
        }
    }

    /// El id de la alarma de cada vehículo: AlarmKit pide un UUID, y para cancelarla hay que saberlo.
    private static func key(_ vehicleId: String) -> String { "parkingAlarm.\(vehicleId)" }

    @available(iOS 26.0, *)
    private static func schedule(vehicleId: String, title: String, at date: Date) async -> Bool {
        do {
            var state = AlarmManager.shared.authorizationState
            if state == .notDetermined {
                state = try await AlarmManager.shared.requestAuthorization()
            }
            guard state == .authorized else { return false }

            cancel(vehicleId: vehicleId)
            let id = UUID()
            UserDefaults.standard.set(id.uuidString, forKey: key(vehicleId))

            let alert: AlarmPresentation.Alert
            if #available(iOS 26.1, *) {
                alert = AlarmPresentation.Alert(title: LocalizedStringResource(stringLiteral: title))
            } else {
                alert = AlarmPresentation.Alert(
                    title: LocalizedStringResource(stringLiteral: title),
                    stopButton: AlarmButton(text: "OK", textColor: .white, systemImageName: "stop.circle")
                )
            }
            let attributes = AlarmAttributes<ParkingAlarmMetadata>(
                presentation: AlarmPresentation(alert: alert),
                tintColor: .blue
            )
            _ = try await AlarmManager.shared.schedule(
                id: id,
                configuration: .alarm(schedule: .fixed(date), attributes: attributes)
            )
            return true
        } catch {
            return false
        }
    }

    @available(iOS 26.0, *)
    private static func cancel(vehicleId: String) {
        guard let stored = UserDefaults.standard.string(forKey: key(vehicleId)),
              let id = UUID(uuidString: stored) else { return }
        try? AlarmManager.shared.cancel(id: id)
        UserDefaults.standard.removeObject(forKey: key(vehicleId))
    }
}

/// AlarmKit pide un tipo de metadatos aunque no se use ninguno.
@available(iOS 26.0, *)
struct ParkingAlarmMetadata: AlarmMetadata {}

/// Enseña el aviso también con la app abierta, y al tocarlo lleva al vehículo.
final class ParkingNotificationDelegate: NSObject, UNUserNotificationCenterDelegate {
    static let shared = ParkingNotificationDelegate()

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .list, .sound])
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        if let vehicleId = response.notification.request.content.userInfo["vehicleId"] as? String {
            // Un aviso push (spec 033) trae además adónde llevar: `target`, «map» o «detail».
            PendingVehicleOpen.shared.open(
                vehicleId: vehicleId,
                target: response.notification.request.content.userInfo["target"] as? String
            )
        }
        completionHandler()
    }
}
