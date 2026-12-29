package com.albertomedina.apark.presentation.licenses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.account_licenses
import apark.composeapp.generated.resources.back
import apark.composeapp.generated.resources.licenses_intro
import apark.composeapp.generated.resources.licenses_open_terms
import com.albertomedina.apark.presentation.components.AparkLink
import com.albertomedina.apark.presentation.components.AparkRow
import com.albertomedina.apark.presentation.components.AparkTopBar
import com.albertomedina.apark.presentation.navigation.TabShellDefaults
import com.albertomedina.apark.ui.theme.AparKTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Lo que la app usa de otros y con qué licencia (spec 034). Los datos van dentro de la app, así que se
 * abre sin conexión.
 */
@Composable
fun LicensesScreen(onOpen: (projectName: String) -> Unit, onBack: () -> Unit) {
    val licenses by produceState<Licenses?>(null) { value = loadLicenses() }

    LicensesScaffold(title = stringResource(Res.string.account_licenses), onBack = onBack) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
        ) {
            item {
                Text(
                    stringResource(Res.string.licenses_intro),
                    style = AparKTheme.type.bodyS,
                    color = AparKTheme.colors.textSecondary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            val loaded = licenses ?: return@LazyColumn
            items(loaded.projects, key = { it.name }) { project ->
                AparkRow(
                    title = project.name,
                    subtitle = loaded.licenseOf(project)?.name,
                    divider = true,
                    onClick = { onOpen(project.name) },
                    trailing = {
                        Icon(
                            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = AparKTheme.colors.textTertiary
                        )
                    }
                )
            }
        }
    }
}

private data class LicenseContent(val license: License, val copyright: String, val text: String?)

/** El texto completo de una licencia, con el aviso de copyright del proyecto encima, como piden MIT y BSD. */
@Composable
fun LicenseTextScreen(projectName: String, onBack: () -> Unit) {
    val content by produceState<LicenseContent?>(null, projectName) {
        val licenses = loadLicenses()
        val project = licenses.projects.firstOrNull { it.name == projectName } ?: return@produceState
        val license = licenses.licenseOf(project) ?: return@produceState
        val text = if (project.license == GOOGLE_MAPS_IOS_LICENSE) googleMapsNotices() else license.file?.let { loadLicenseText(it) }
        value = LicenseContent(license, project.copyright, text)
    }
    val uriHandler = LocalUriHandler.current

    LicensesScaffold(title = projectName, onBack = onBack) { padding ->
        val shown = content ?: return@LicensesScaffold
        val c = AparKTheme.colors
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(shown.license.name, style = AparKTheme.type.heading, color = c.textPrimary)
            if (shown.copyright.isNotBlank()) {
                Text(shown.copyright, style = AparKTheme.type.bodyS, color = c.textSecondary)
            }
            shown.license.url?.let { url ->
                AparkLink(
                    stringResource(Res.string.licenses_open_terms),
                    onClick = { runCatching { uriHandler.openUri(url) } },
                    // Lo que el enlace deja a cada lado del texto, para que quede alineado con el resto.
                    modifier = Modifier.offset(x = (-8).dp)
                )
            }
            shown.text?.let { text ->
                SelectionContainer { Text(text, style = AparKTheme.type.bodyS, color = c.textPrimary) }
            }
        }
    }
}

@Composable
private fun LicensesScaffold(title: String, onBack: () -> Unit, content: @Composable (PaddingValues) -> Unit) {
    Scaffold(
        contentWindowInsets = TabShellDefaults.contentWindowInsets,
        topBar = {
            AparkTopBar(
                title = title,
                navigationIcon = Icons.AutoMirrored.Outlined.ArrowBack,
                navigationDescription = stringResource(Res.string.back),
                onNavigate = onBack
            )
        },
        content = content
    )
}
