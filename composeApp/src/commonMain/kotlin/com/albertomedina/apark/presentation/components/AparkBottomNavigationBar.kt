package com.albertomedina.apark.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.albertomedina.apark.ui.theme.AparKTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.tab_badge_pending
import com.albertomedina.apark.presentation.navigation.Tab
import org.jetbrains.compose.resources.stringResource

/**
 * La barra no guarda estado: la pestaña activa vive en el shell, que es quien tiene las pilas.
 *
 * El aspecto es el del lienzo (spec 031): la superficie con una línea fina encima, sin la píldora de
 * Material bajo el icono, la pestaña activa en el color del texto y las demás en el terciario.
 *
 * @param badges la chapita de cada pestaña que la lleva (spec 020): hoy, las incidencias abiertas en
 *   *Vehículos*. Con `0`, o sin entrada, no hay chapita.
 */
@Composable
fun AparkBottomNavigationBar(
    current: Tab,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
    badges: Map<Tab, Int> = emptyMap()
) {
    val c = AparKTheme.colors
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = c.textPrimary,
        selectedTextColor = c.textPrimary,
        unselectedIconColor = c.textTertiary,
        unselectedTextColor = c.textTertiary,
        indicatorColor = Color.Transparent
    )
    Column(modifier) {
    HorizontalDivider(color = c.borderSubtle)
    NavigationBar(containerColor = c.bgSurface, tonalElevation = 0.dp) {
        Tab.entries.forEach { tab ->
            val label = stringResource(tab.label)
            val count = badges[tab] ?: 0
            val badgeDescription = if (count > 0) stringResource(Res.string.tab_badge_pending, count) else null
            NavigationBarItem(
                icon = {
                    BadgedBox(
                        badge = {
                            if (count > 0) {
                                Badge(containerColor = c.warn, contentColor = c.onWarn) {
                                    Text(if (count > 99) "99+" else count.toString())
                                }
                            }
                        }
                    ) {
                        Icon(tab.icon, contentDescription = label)
                    }
                },
                // Lo que se anuncia va en la etiqueta: con etiqueta, `NavigationBarItem` borra la
                // semántica del icono —para no leer dos veces el nombre—, y con ella la de la chapita.
                // Así se oye «Vehículos, Incidencias abiertas: 3».
                label = {
                    Text(
                        label,
                        style = if (current == tab) AparKTheme.type.micro.copy(fontWeight = AparKTheme.type.label.fontWeight)
                        else AparKTheme.type.micro,
                        modifier = if (badgeDescription == null) Modifier
                        else Modifier.semantics { contentDescription = "$label, $badgeDescription" }
                    )
                },
                selected = current == tab,
                onClick = { onSelect(tab) },
                colors = itemColors
            )
        }
    }
    }
}
