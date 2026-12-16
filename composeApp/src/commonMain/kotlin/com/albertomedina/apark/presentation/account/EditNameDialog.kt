package com.albertomedina.apark.presentation.account

import com.albertomedina.apark.presentation.components.DraftTextField
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.account_name_dialog_hint
import apark.composeapp.generated.resources.account_name_dialog_title
import apark.composeapp.generated.resources.account_name_label
import apark.composeapp.generated.resources.cancel
import apark.composeapp.generated.resources.save
import com.albertomedina.apark.domain.usecase.USER_NAME_MAX_LENGTH
import com.albertomedina.apark.presentation.components.AparkDialog
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.utils.getErrorMessage
import org.jetbrains.compose.resources.stringResource

/**
 * Cambiar el nombre: un diálogo y no una pantalla, porque es un solo campo y no pide contraseña.
 *
 * «Guardar» se apaga mientras no haya nada que guardar, y el contador avisa del tope antes de
 * llegar a él, en lugar de un error después.
 */
@Composable
fun EditNameDialog(
    state: NameDialogState,
    currentName: String,
    onNameChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val canSave = !state.isSaving && state.draft.isNotBlank() && state.draft.trim() != currentName

    AparkDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.account_name_dialog_title),
        confirmLabel = stringResource(Res.string.save),
        onConfirm = onSave,
        dismissLabel = stringResource(Res.string.cancel),
        confirmEnabled = canSave,
        working = state.isSaving,
        text = {
            Column {
                Text(
                    text = stringResource(Res.string.account_name_dialog_hint),
                    style = AparKTheme.type.body
                )
                Spacer(Modifier.height(16.dp))
                DraftTextField(
                    initial = state.draft,
                    onValueChange = onNameChange,
                    maxLength = USER_NAME_MAX_LENGTH,
                    label = { Text(stringResource(Res.string.account_name_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !state.isSaving,
                    isError = state.errorKey != null,
                    supportingText = { text ->
                        Text(state.errorKey?.let { getErrorMessage(it) } ?: "${text.length}/$USER_NAME_MAX_LENGTH")
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { if (canSave) onSave() })
                )
            }
        }
    )
}
