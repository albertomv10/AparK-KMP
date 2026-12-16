package com.albertomedina.apark.presentation.maintenance

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CarRepair
import androidx.compose.material.icons.outlined.DiscFull
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.OilBarrel
import androidx.compose.material.icons.outlined.TireRepair
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.model.MaintenanceRecord
import com.albertomedina.apark.domain.model.MaintenanceType
import com.albertomedina.apark.presentation.components.dayText
import com.albertomedina.apark.presentation.components.euroText
import com.albertomedina.apark.presentation.components.groupedNumber
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** El nombre de cada tipo de intervención (spec 027). La ITV y la revisión, como en los vencimientos. */
val MaintenanceType.label: StringResource
    get() = when (this) {
        MaintenanceType.SERVICE -> Res.string.reminder_kind_service
        MaintenanceType.OIL -> Res.string.maintenance_type_oil
        MaintenanceType.TYRES -> Res.string.maintenance_type_tyres
        MaintenanceType.BRAKES -> Res.string.maintenance_type_brakes
        MaintenanceType.BATTERY -> Res.string.maintenance_type_battery
        MaintenanceType.ITV -> Res.string.reminder_kind_itv
        MaintenanceType.REPAIR -> Res.string.maintenance_type_repair
        MaintenanceType.CUSTOM -> Res.string.maintenance_type_custom
    }

/** El icono de cada tipo, de línea como los del lienzo (spec 031). */
val MaintenanceType.icon: ImageVector
    get() = when (this) {
        MaintenanceType.SERVICE -> Icons.Outlined.Build
        MaintenanceType.OIL -> Icons.Outlined.OilBarrel
        MaintenanceType.TYRES -> Icons.Outlined.TireRepair
        MaintenanceType.BRAKES -> Icons.Outlined.DiscFull
        MaintenanceType.BATTERY -> Icons.Outlined.BatteryChargingFull
        MaintenanceType.ITV -> Icons.AutoMirrored.Outlined.FactCheck
        MaintenanceType.REPAIR -> Icons.Outlined.CarRepair
        MaintenanceType.CUSTOM -> Icons.Outlined.Handyman
    }

/**
 * Lo que se enseña como nombre: el del tipo, o el suyo si es «Otro». Una «Otro» sin nombre —un tipo
 * que solo conoce una versión más nueva— sale como «Intervención».
 */
@Composable
fun MaintenanceRecord.displayName(): String = when (val type = maintenanceType) {
    MaintenanceType.CUSTOM -> title.ifBlank { stringResource(Res.string.maintenance_default_name) }
    else -> stringResource(type.label)
}

/** «12 mar 2026 · 85.000 km · 120,00 €», con solo lo que tenga. */
@Composable
fun MaintenanceRecord.summary(): String = listOfNotNull(
    day?.let { dayText(it) },
    km?.let { stringResource(Res.string.maintenance_km, groupedNumber(it)) },
    costCents?.let { euroText(it) }
).joinToString(" · ")
