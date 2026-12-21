package com.albertomedina.apark.notifications

import com.albertomedina.apark.domain.notifications.PushMessaging
import com.albertomedina.apark.domain.notifications.appLanguageOf
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages
import kotlin.coroutines.resume

/**
 * Pide a Swift el token de FCM (`Messaging.messaging().token`). Lo pone `iOSApp.swift`: gitlive no
 * tiene Firebase Messaging en iOS. Responde `null` si aún no lo hay, que es lo normal hasta que llega
 * el token de APNs.
 */
var iosPushTokenProvider: ((onDone: (String?) -> Unit) -> Unit)? = null

private val tokens = MutableSharedFlow<String>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

/** Lo llama Swift, desde el `MessagingDelegate`, con cada token nuevo. */
fun iosOnPushTokenChanged(token: String) {
    tokens.tryEmit(token)
}

/** Las notificaciones push en iOS (spec 033). El permiso y los avisos con la app abierta, en Swift. */
class IosPushMessaging : PushMessaging {

    override val platform: String = "ios"

    override suspend fun token(): String? {
        val provider = iosPushTokenProvider ?: return null
        return withTimeoutOrNull(TOKEN_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                provider { token -> if (continuation.isActive) continuation.resume(token) }
            }
        }
    }

    override val tokenChanges: Flow<String> = tokens.asSharedFlow()

    override fun language(): String = appLanguageOf(NSLocale.preferredLanguages.firstOrNull() as? String)

    private companion object {
        const val TOKEN_TIMEOUT_MS = 10_000L
    }
}
