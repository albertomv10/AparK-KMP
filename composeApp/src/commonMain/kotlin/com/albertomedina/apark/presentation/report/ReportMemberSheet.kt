package com.albertomedina.apark.presentation.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.close
import apark.composeapp.generated.resources.remove_vehicle_action
import apark.composeapp.generated.resources.report_comment_hint
import apark.composeapp.generated.resources.report_comment_optional
import apark.composeapp.generated.resources.report_comment_required
import apark.composeapp.generated.resources.report_error
import apark.composeapp.generated.resources.report_error_not_member
import apark.composeapp.generated.resources.report_intro
import apark.composeapp.generated.resources.report_reason
import apark.composeapp.generated.resources.report_reason_harassment
import apark.composeapp.generated.resources.report_reason_hate
import apark.composeapp.generated.resources.report_reason_impersonation
import apark.composeapp.generated.resources.report_reason_other
import apark.composeapp.generated.resources.report_reason_private_data
import apark.composeapp.generated.resources.report_reason_sexual
import apark.composeapp.generated.resources.report_reason_surveillance
import apark.composeapp.generated.resources.report_remove_member
import apark.composeapp.generated.resources.report_send
import apark.composeapp.generated.resources.report_sending
import apark.composeapp.generated.resources.report_sent_body
import apark.composeapp.generated.resources.report_sent_leave
import apark.composeapp.generated.resources.report_sent_remove
import apark.composeapp.generated.resources.report_sent_title
import apark.composeapp.generated.resources.report_title
import apark.composeapp.generated.resources.report_who_reads
import com.albertomedina.apark.domain.model.REPORT_COMMENT_MAX
import com.albertomedina.apark.domain.model.ReportReason
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkButtonVariant
import com.albertomedina.apark.presentation.components.AparkChoiceChip
import com.albertomedina.apark.presentation.components.AparkFormSheet
import com.albertomedina.apark.presentation.components.DraftTextField
import com.albertomedina.apark.presentation.components.FieldCounter
import com.albertomedina.apark.presentation.components.FormSheetScope
import com.albertomedina.apark.ui.theme.AparKTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Denunciar a otro miembro (spec 037): por qué, un comentario y quién lo va a leer. Enviada, la misma hoja
 * dice que ha llegado y ofrece dejar de compartir con esa persona, que es un paso aparte: [onStopSharing]
 * abre el diálogo que ya había, quitarla si el vehículo es mío o salir yo si no.
 */
@Composable
fun ReportMemberSheet(
    vehicleId: String,
    vehicleName: String,
    memberId: String,
    memberName: String,
    isOwner: Boolean,
    onDismiss: () -> Unit,
    onStopSharing: () -> Unit,
    viewModel: ReportMemberViewModel = koinViewModel(key = "report-$vehicleId-$memberId")
) {
    val state by viewModel.uiState.collectAsState()
    AparkFormSheet(
        onDismissRequest = { viewModel.onEvent(ReportEvent.Dismissed); onDismiss() },
        title = if (state.sent) stringResource(Res.string.report_sent_title) else stringResource(Res.string.report_title, memberName),
        subtitle = vehicleName
    ) { sheet ->
        if (state.sent) {
            Sent(memberName, vehicleName, isOwner, onClose = sheet::dismiss) {
                viewModel.onEvent(ReportEvent.Dismissed)
                onStopSharing()
            }
        } else {
            Form(state, memberName, sheet, viewModel::onEvent) {
                viewModel.onEvent(ReportEvent.SendClicked(vehicleId, memberId))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Form(
    state: ReportUiState,
    memberName: String,
    sheet: FormSheetScope,
    onEvent: (ReportEvent) -> Unit,
    onSend: () -> Unit
) {
    val c = AparKTheme.colors
    Text(stringResource(Res.string.report_intro), style = AparKTheme.type.body, color = c.textSecondary)
    Column {
        Text(stringResource(Res.string.report_reason), style = AparKTheme.type.label, color = c.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReportReason.entries.forEach { reason ->
                AparkChoiceChip(
                    text = stringResource(reason.label),
                    selected = state.reason == reason,
                    onClick = { sheet.clearFocus(); onEvent(ReportEvent.ReasonSelected(reason)) },
                    enabled = !state.isSending
                )
            }
        }
    }
    val required = state.reason == ReportReason.OTHER
    DraftTextField(
        initial = state.comment,
        onValueChange = { onEvent(ReportEvent.CommentChanged(it)) },
        maxLength = REPORT_COMMENT_MAX,
        enabled = !state.isSending,
        label = {
            Text(stringResource(if (required) Res.string.report_comment_required else Res.string.report_comment_optional))
        },
        supportingText = { text ->
            Column {
                Text(stringResource(Res.string.report_comment_hint))
                FieldCounter(text.length, REPORT_COMMENT_MAX)
            }
        },
        minLines = 2,
        maxLines = 5,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = sheet.closeKeyboard,
        modifier = Modifier.fillMaxWidth()
    )
    Text(stringResource(Res.string.report_who_reads, memberName), style = AparKTheme.type.bodyS, color = c.textSecondary)
    state.error?.let { error ->
        Text(
            stringResource(if (error == ReportError.NOT_MEMBER) Res.string.report_error_not_member else Res.string.report_error),
            style = AparKTheme.type.bodyS,
            color = c.danger,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
    AparkButton(
        text = stringResource(if (state.isSending) Res.string.report_sending else Res.string.report_send),
        onClick = { sheet.clearFocus(); onSend() },
        variant = AparkButtonVariant.Brand,
        enabled = state.canSend,
        fullWidth = true
    )
}

@Composable
private fun Sent(
    memberName: String,
    vehicleName: String,
    isOwner: Boolean,
    onClose: () -> Unit,
    onStopSharing: () -> Unit
) {
    val c = AparKTheme.colors
    Text(
        stringResource(Res.string.report_sent_body),
        style = AparKTheme.type.body,
        color = c.textPrimary,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
    Text(
        if (isOwner) stringResource(Res.string.report_sent_remove, memberName, vehicleName)
        else stringResource(Res.string.report_sent_leave, vehicleName),
        style = AparKTheme.type.body,
        color = c.textSecondary
    )
    AparkButton(
        text = if (isOwner) stringResource(Res.string.report_remove_member, memberName) else stringResource(Res.string.remove_vehicle_action),
        onClick = onStopSharing,
        variant = AparkButtonVariant.Danger,
        fullWidth = true
    )
    AparkButton(
        text = stringResource(Res.string.close),
        onClick = onClose,
        variant = AparkButtonVariant.Ghost,
        fullWidth = true
    )
}

private val ReportReason.label: StringResource
    get() = when (this) {
        ReportReason.HARASSMENT -> Res.string.report_reason_harassment
        ReportReason.HATE -> Res.string.report_reason_hate
        ReportReason.SEXUAL -> Res.string.report_reason_sexual
        ReportReason.PRIVATE_DATA -> Res.string.report_reason_private_data
        ReportReason.SURVEILLANCE -> Res.string.report_reason_surveillance
        ReportReason.IMPERSONATION -> Res.string.report_reason_impersonation
        ReportReason.OTHER -> Res.string.report_reason_other
    }
