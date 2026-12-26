import UIKit
import FirebaseMessaging
import ComposeApp

/// Las notificaciones push (spec 033). SwiftUI no tiene un `AppDelegate` propio, y APNs entrega su token
/// por ahí: se engancha con `@UIApplicationDelegateAdaptor` en `iOSApp`.
///
/// El orden importa: `iOSApp.init()` configura Firebase antes de que se llame a este delegado, así que
/// aquí `Messaging` ya existe. Tocar una notificación y enseñarla con la app abierta lo hace el
/// delegado de `ParkingAlarms.swift`, el mismo de los avisos del aparcamiento regulado.
final class AppDelegate: NSObject, UIApplicationDelegate, MessagingDelegate {

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        Messaging.messaging().delegate = self
        // Pedir el token de APNs no pide permiso: eso lo hace la app cuando toca (el diálogo de
        // `TabShell`). Sin permiso, el token existe igual, y los avisos simplemente no se enseñan.
        application.registerForRemoteNotifications()

        // Kotlin pide el token de FCM al entrar con una cuenta (`IosPushMessaging.token()`).
        IosPushMessagingKt.iosPushTokenProvider = { onDone in
            Messaging.messaging().token { token, _ in
                _ = onDone(token)
            }
        }
        return true
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        Messaging.messaging().apnsToken = deviceToken
    }

    func application(_ application: UIApplication, didFailToRegisterForRemoteNotificationsWithError error: Error) {
        // En el simulador antiguo, o sin el entitlement `aps-environment`: no hay avisos, y nada más.
        print("AparK: APNs no ha dado token: \(error.localizedDescription)")
    }

    /// Cada token nuevo de FCM —el primero llega cuando ya hay token de APNs— va a Kotlin, que lo apunta
    /// en la cuenta si hay sesión.
    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        guard let token = fcmToken else { return }
        IosPushMessagingKt.iosOnPushTokenChanged(token: token)
    }
}
