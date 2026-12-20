package com.albertomedina.apark.presentation.account

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.apple_link_done_text
import apark.composeapp.generated.resources.apple_link_done_title
import apark.composeapp.generated.resources.apple_link_failed
import apark.composeapp.generated.resources.apple_link_in_use
import apark.composeapp.generated.resources.done
import com.albertomedina.apark.domain.auth.AppleAuthException
import com.albertomedina.apark.domain.auth.AuthFailure
import com.albertomedina.apark.domain.auth.AuthFailureReason
import com.albertomedina.apark.domain.logging.CrashReporter
import com.albertomedina.apark.presentation.components.AparkDialog
import org.jetbrains.compose.resources.stringResource

/** Cómo acabó añadir Apple a una cuenta (spec 032). */
enum class AppleLinkResult { LINKED, IN_USE, FAILED }

/** `null` si la persona cerró la hoja de Apple: no es un fallo y no se dice nada. */
internal fun Result<Unit>.toAppleLinkResult(crashReporter: CrashReporter, context: String): AppleLinkResult? =
    fold(
        onSuccess = { AppleLinkResult.LINKED },
        onFailure = { error ->
            when {
                (error as? AppleAuthException)?.cancelled == true -> null
                (error as? AuthFailure)?.reason == AuthFailureReason.CREDENTIAL_IN_USE -> AppleLinkResult.IN_USE
                else -> {
                    crashReporter.recordFailure(context, error.message)
                    AppleLinkResult.FAILED
                }
            }
        }
    )

@Composable
fun AppleLinkResultDialog(result: AppleLinkResult, onDismiss: () -> Unit) {
    AparkDialog(
        onDismissRequest = onDismiss,
        title = stringResource(
            when (result) {
                AppleLinkResult.LINKED -> Res.string.apple_link_done_title
                AppleLinkResult.IN_USE -> Res.string.apple_link_in_use
                AppleLinkResult.FAILED -> Res.string.apple_link_failed
            }
        ),
        confirmLabel = stringResource(Res.string.done),
        onConfirm = onDismiss,
        text = if (result == AppleLinkResult.LINKED) {
            { Text(stringResource(Res.string.apple_link_done_text)) }
        } else null
    )
}
