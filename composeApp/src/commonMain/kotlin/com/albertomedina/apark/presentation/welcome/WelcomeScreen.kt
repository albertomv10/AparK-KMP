package com.albertomedina.apark.presentation.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.home_parked_title
import apark.composeapp.generated.resources.incident_type_low_fuel
import apark.composeapp.generated.resources.reminder_kind_itv
import apark.composeapp.generated.resources.welcome_1_body
import apark.composeapp.generated.resources.welcome_1_title
import apark.composeapp.generated.resources.welcome_2_body
import apark.composeapp.generated.resources.welcome_2_title
import apark.composeapp.generated.resources.welcome_3_body
import apark.composeapp.generated.resources.welcome_3_title
import apark.composeapp.generated.resources.welcome_next
import apark.composeapp.generated.resources.welcome_scene_five_min
import apark.composeapp.generated.resources.welcome_scene_fuel_detail
import apark.composeapp.generated.resources.welcome_scene_itv_detail
import apark.composeapp.generated.resources.welcome_scene_now
import apark.composeapp.generated.resources.welcome_scene_parked_by
import apark.composeapp.generated.resources.welcome_scene_regulated
import apark.composeapp.generated.resources.welcome_scene_regulated_detail
import apark.composeapp.generated.resources.welcome_skip
import apark.composeapp.generated.resources.welcome_start
import apark.composeapp.generated.resources.welcome_step
import com.albertomedina.apark.domain.model.IncidentType
import com.albertomedina.apark.domain.model.ReminderKind
import com.albertomedina.apark.domain.model.VehicleType
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AvatarSize
import com.albertomedina.apark.presentation.components.CenteredVehiclePin
import com.albertomedina.apark.presentation.components.MapSketch
import com.albertomedina.apark.presentation.components.PersonAvatar
import com.albertomedina.apark.presentation.components.VehiclePinSpec
import com.albertomedina.apark.presentation.incidents.icon
import com.albertomedina.apark.presentation.reminders.icon
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.AparkRadius
import com.albertomedina.apark.ui.theme.LightStatusBarIcons
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val PAGES = 3

/**
 * El carrusel de bienvenida (spec 031): tres pasos, solo la primera vez en cada móvil. Arriba, sobre
 * el azul, una escena hecha con las mismas piezas que la app —el pin, las tarjetas, las filas—, no una
 * imagen; abajo, qué es y para qué sirve. «Saltar» y «Empezar» llevan a la entrada y apuntan que ya se
 * vio.
 *
 * Las escenas son decorativas para el lector de pantalla: lo que cuentan ya lo dicen el título y el
 * texto de cada paso.
 */
@Composable
fun WelcomeScreen(onFinished: () -> Unit, viewModel: WelcomeViewModel = koinViewModel()) {
    LightStatusBarIcons()
    val c = AparKTheme.colors
    val pager = rememberPagerState { PAGES }
    val scope = rememberCoroutineScope()
    var finishing by remember { mutableStateOf(false) }
    // Se espera a que quede apuntado antes de navegar: ver `WelcomeViewModel.markSeen`.
    val finish: () -> Unit = {
        if (!finishing) {
            finishing = true
            scope.launch {
                viewModel.markSeen()
                onFinished()
            }
        }
    }
    val last = pager.currentPage == PAGES - 1

    Box(Modifier.fillMaxSize().background(c.bgBase)) {
        HorizontalPager(pager, Modifier.fillMaxSize()) { page -> WelcomePage(page) }

        if (!last) {
            TextButton(
                onClick = finish,
                colors = ButtonDefaults.textButtonColors(contentColor = c.onBrand),
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(end = 12.dp, top = 4.dp)
            ) {
                Text(stringResource(Res.string.welcome_skip), style = AparKTheme.type.bodyStrong)
            }
        }

        AparkButton(
            text = stringResource(if (last) Res.string.welcome_start else Res.string.welcome_next),
            onClick = { if (last) finish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
            fullWidth = true,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
        )
    }
}

/** Un paso: la escena sobre el azul, y debajo los puntos, el título y el texto. */
@Composable
private fun WelcomePage(page: Int) {
    val c = AparKTheme.colors
    val (title, body) = when (page) {
        0 -> Res.string.welcome_1_title to Res.string.welcome_1_body
        1 -> Res.string.welcome_2_title to Res.string.welcome_2_body
        else -> Res.string.welcome_3_title to Res.string.welcome_3_body
    }
    // El texto mide lo que necesite, y como poco el 44 % de abajo; la escena, lo que quede, recortada.
    // Con un reparto fijo, la letra grande metía el texto debajo del botón.
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val bottomMin = maxHeight * 0.44f
    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds()
                .background(c.brandFill)
                .clearAndSetSemantics { }
                .statusBarsPadding()
                // Lo que ocupa «Saltar» arriba; la escena, centrada en lo que queda.
                .padding(top = 48.dp, bottom = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            when (page) {
                0 -> ParkedScene()
                1 -> SharedScene()
                else -> PendingScene()
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = bottomMin)
                .navigationBarsPadding()
                // Debajo va el botón, que está por encima del carrusel: 52 de alto y 16 de margen, y otros
                // 16 de aire.
                .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Dots(page)
            Text(stringResource(title), style = AparKTheme.type.display, color = c.textPrimary, modifier = Modifier.semantics { heading() })
            Text(stringResource(body), style = AparKTheme.type.bodyL, color = c.textSecondary)
        }
    }
    }
}

/** Los puntos del carrusel, con el de este paso alargado. Se anuncian como «Paso 1 de 3». */
@Composable
private fun Dots(page: Int) {
    val c = AparKTheme.colors
    val description = stringResource(Res.string.welcome_step, page + 1, PAGES)
    Row(Modifier.clearAndSetSemantics { contentDescription = description }, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(PAGES) { index ->
            Box(
                Modifier
                    .size(width = if (index == page) 18.dp else 6.dp, height = 6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (index == page) c.textPrimary else c.borderStrong)
            )
        }
    }
}

/** Paso 1: el pin recién puesto, con su onda, y «Aparcado aquí». */
@Composable
private fun ParkedScene() {
    val c = AparKTheme.colors
    val shape = RoundedCornerShape(AparkRadius.sheet)
    Column(Modifier.width(300.dp).shadow(24.dp, shape).clip(shape).background(c.bgSurface)) {
        Box(Modifier.fillMaxWidth().height(196.dp).background(c.mapGround)) {
            MapSketch(c.mapStreet, c.mapAvenue, Modifier.fillMaxSize(), park = c.mapPark)
            At(150.dp, 136.dp) { Box(Modifier.size(120.dp).background(c.brandFill.copy(alpha = 0.12f), CircleShape)) }
            At(150.dp, 136.dp) { CenteredVehiclePin(pin(initial = "A", slot = 0)) }
        }
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.size(40.dp).background(c.brandFill, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Check, contentDescription = null, tint = c.onBrand, modifier = Modifier.size(22.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(Res.string.home_parked_title), style = AparKTheme.type.heading, color = c.textPrimary)
                Text(stringResource(Res.string.welcome_scene_now), style = AparKTheme.type.bodyS, color = c.textSecondary)
            }
        }
    }
}

/** Paso 2: dos pines de dos personas, cada una en su color, y quién aparcó el último. */
@Composable
private fun SharedScene() {
    val c = AparKTheme.colors
    val shape = RoundedCornerShape(AparkRadius.sheet)
    Box(Modifier.width(300.dp).height(270.dp)) {
        Box(Modifier.fillMaxWidth().height(230.dp).shadow(24.dp, shape).clip(shape).background(c.mapGround)) {
            MapSketch(c.mapStreet, c.mapAvenue, Modifier.fillMaxSize(), park = c.mapPark)
            At(92.dp, 150.dp) { CenteredVehiclePin(pin(initial = "E", slot = 1)) }
            At(220.dp, 112.dp) { CenteredVehiclePin(pin(initial = "A", slot = 0)) }
        }
        val chip = RoundedCornerShape(22.dp)
        Row(
            Modifier
                .offset(x = 25.dp, y = 200.dp)
                .shadow(12.dp, chip)
                .clip(chip)
                .background(c.bgSurface)
                .padding(start = 10.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PersonAvatar("E", c.person(1), size = AvatarSize.M)
            Column {
                Text(stringResource(Res.string.welcome_scene_parked_by), style = AparKTheme.type.bodyStrong, color = c.textPrimary)
                Text(stringResource(Res.string.welcome_scene_five_min), style = AparKTheme.type.bodyS, color = c.textSecondary)
            }
        }
    }
}

/** Paso 3: lo pendiente, como filas: el regulado, la ITV y una incidencia. */
@Composable
private fun PendingScene() {
    val c = AparKTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SceneRow(Icons.Outlined.Timer, Res.string.welcome_scene_regulated, Res.string.welcome_scene_regulated_detail)
        SceneRow(
            ReminderKind.ITV.icon, Res.string.reminder_kind_itv, Res.string.welcome_scene_itv_detail,
            detailColor = c.warnText, modifier = Modifier.offset(x = 18.dp)
        )
        SceneRow(IncidentType.LOW_FUEL.icon, Res.string.incident_type_low_fuel, Res.string.welcome_scene_fuel_detail) {
            PersonAvatar("E", c.person(1), size = AvatarSize.M)
        }
    }
}

@Composable
private fun SceneRow(
    icon: ImageVector,
    title: StringResource,
    detail: StringResource,
    modifier: Modifier = Modifier,
    detailColor: Color = AparKTheme.colors.textSecondary,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = AparKTheme.colors
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier
            .fillMaxWidth()
            .shadow(12.dp, shape)
            .clip(shape)
            .background(c.bgSurface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(AparkRadius.sm)).background(c.bgSubtle), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = c.textPrimary, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(title), style = AparKTheme.type.bodyStrong, color = c.textPrimary)
            Text(stringResource(detail), style = AparKTheme.type.rowSub, color = detailColor)
        }
        trailing?.invoke()
    }
}

/** Lo que va dentro, centrado en el punto ([x], [y]) de la escena, mida lo que mida. */
@Composable
private fun BoxScope.At(x: Dp, y: Dp, content: @Composable () -> Unit) {
    Box(Modifier.offset(x, y).size(0.dp).wrapContentSize(unbounded = true)) { content() }
}

private fun pin(initial: String, slot: Int) =
    VehiclePinSpec(selected = true, atPlace = false, type = VehicleType.CAR, label = null, initial = initial, personSlot = slot)
