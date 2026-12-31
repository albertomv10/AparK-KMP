package com.albertomedina.apark.presentation.vehicledetail

import androidx.compose.ui.graphics.Color
import com.albertomedina.apark.presentation.report.ReportMemberSheet
import com.albertomedina.apark.presentation.components.StandardAparKTextButton
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.heading
import com.albertomedina.apark.domain.model.Incident
import com.albertomedina.apark.domain.model.RegulatedStatus
import com.albertomedina.apark.domain.model.Reminder
import com.albertomedina.apark.domain.model.daysLeft
import com.albertomedina.apark.domain.model.initialOf
import com.albertomedina.apark.domain.model.parkerInitial
import com.albertomedina.apark.domain.model.parkerSlot
import com.albertomedina.apark.domain.model.personSlot
import com.albertomedina.apark.domain.model.regulatedStatus
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkChip
import com.albertomedina.apark.presentation.components.AparkRow
import com.albertomedina.apark.presentation.components.AvatarSize
import com.albertomedina.apark.presentation.components.CenteredVehiclePin
import com.albertomedina.apark.presentation.components.ChipTone
import com.albertomedina.apark.presentation.components.MiniMap
import com.albertomedina.apark.presentation.components.rememberOpenInMaps
import com.albertomedina.apark.ui.theme.isLargeFont
import com.albertomedina.apark.presentation.components.PersonAvatar
import com.albertomedina.apark.presentation.components.VehicleAvatarImage
import com.albertomedina.apark.presentation.components.Plate
import com.albertomedina.apark.presentation.components.RoundIconButton
import com.albertomedina.apark.presentation.components.RowGroup
import com.albertomedina.apark.presentation.components.SegmentedControl
import com.albertomedina.apark.presentation.components.Tile
import com.albertomedina.apark.presentation.components.TileRow
import com.albertomedina.apark.presentation.components.TileTone
import com.albertomedina.apark.presentation.components.VehiclePinSpec
import com.albertomedina.apark.presentation.components.mapLocation
import com.albertomedina.apark.presentation.incidents.IncidentsEvent
import com.albertomedina.apark.presentation.incidents.IncidentsViewModel
import com.albertomedina.apark.presentation.maintenance.MaintenanceHistory
import com.albertomedina.apark.presentation.maintenance.MaintenanceMessages
import com.albertomedina.apark.presentation.maintenance.MaintenanceSheets
import com.albertomedina.apark.presentation.regulated.clockText
import com.albertomedina.apark.presentation.regulated.rememberNow
import com.albertomedina.apark.presentation.reminders.RemindersEvent
import com.albertomedina.apark.presentation.reminders.RemindersViewModel
import com.albertomedina.apark.presentation.reminders.displayName
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.presentation.components.textName
import com.albertomedina.apark.presentation.components.AparkButtonVariant
import com.albertomedina.apark.presentation.components.AparkFormSheet
import com.albertomedina.apark.presentation.components.AparkSnackbar
import com.albertomedina.apark.presentation.components.FieldLabel
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Share
import com.albertomedina.apark.ui.theme.AparkRadius
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.pluralStringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import com.albertomedina.apark.presentation.regulated.RegulatedParkingSheet
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.model.EmissionsLabel
import com.albertomedina.apark.domain.model.Fuel
import com.albertomedina.apark.domain.model.Powertrain
import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.domain.model.VehicleColor
import com.albertomedina.apark.domain.model.VehicleType
import com.albertomedina.apark.domain.model.hasDetails
import com.albertomedina.apark.domain.model.avatarFor
import com.albertomedina.apark.domain.model.parkedAtPlace
import com.albertomedina.apark.presentation.navigation.TabShellDefaults
import com.albertomedina.apark.presentation.vehicleform.badgeColor
import com.albertomedina.apark.presentation.vehicleform.label
import com.albertomedina.apark.presentation.vehicleform.swatch
import com.albertomedina.apark.presentation.components.SectionTitle
import com.albertomedina.apark.presentation.components.AparKConfirmDialog
import com.albertomedina.apark.presentation.components.ParkedText
import com.albertomedina.apark.presentation.incidents.IncidentsSection
import com.albertomedina.apark.presentation.reminders.RemindersSection
import com.albertomedina.apark.presentation.maintenance.MaintenanceEvent
import com.albertomedina.apark.presentation.maintenance.MaintenanceViewModel
import com.albertomedina.apark.domain.model.KnownKm
import com.albertomedina.apark.presentation.components.groupedNumber
import com.albertomedina.apark.presentation.components.dayText
import com.albertomedina.apark.domain.model.parseDay
import com.albertomedina.apark.utils.ShareTextHandler
import com.albertomedina.apark.utils.SnackbarMessage
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import com.albertomedina.apark.presentation.notifications.NotificationSettingsViewModel
import kotlinx.coroutines.launch
import apark.composeapp.generated.resources.vehicle_notifications_mute
import apark.composeapp.generated.resources.vehicle_notifications_unmute
import apark.composeapp.generated.resources.vehicle_notifications_muted
import apark.composeapp.generated.resources.vehicle_notifications_unmuted
import apark.composeapp.generated.resources.undo

/**
 * El detalle de un vehículo (spec 014, reordenado en la 031): arriba, un resumen —dónde está, quién lo
 * aparcó y lo que hay que saber de un vistazo—, y debajo cuatro secciones: **Estado** (vencimientos e
 * incidencias), **Historial** (el mantenimiento), **Datos** (la ficha y la ubicación predeterminada) y
 * **Miembros** (quién lo comparte, y lo que saca de él).
 *
 * Las escuchas de incidencias, vencimientos y mantenimiento las arranca la pantalla, no su sección: el
 * resumen las necesita se vea la sección que se vea. Por eso también los avisos y las hojas del
 * mantenimiento están aquí: «Hecho» en un vencimiento abre su formulario desde «Estado».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleDetailScreen(
    vehicleId: String,
    viewModel: VehicleDetailViewModel = koinViewModel(),
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    /** Abrir la ubicación predeterminada del vehículo, para ponerla, cambiarla o quitarla (spec 024). */
    onEditDefaultPlace: (String) -> Unit,
    /** Lo crea el detalle y no la sección: «Hecho» en un vencimiento también le abre el formulario. */
    maintenanceViewModel: MaintenanceViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    // La hoja del aparcamiento regulado (spec 030).
    var editingRegulated by remember { mutableStateOf(false) }
    val maintenance by maintenanceViewModel.uiState.collectAsState()
    // Los de las secciones: los mismos que piden ellas, porque son de la misma entrada de navegación.
    val incidentsViewModel: IncidentsViewModel = koinViewModel()
    val remindersViewModel: RemindersViewModel = koinViewModel()
    val incidents by incidentsViewModel.uiState.collectAsState()
    val reminders by remindersViewModel.uiState.collectAsState()
    var section by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    // Si este vehículo está silenciado para mí (spec 033).
    val notificationsViewModel: NotificationSettingsViewModel = koinViewModel()
    val notificationSettings by notificationsViewModel.settings.collectAsState()
    var activeSnackbarMessage by remember { mutableStateOf<SnackbarMessage?>(null) }

    val inviteError = stringResource(Res.string.share_vehicle_error)
    val actionError = stringResource(Res.string.delete_vehicle_error)
    val memberRemoved = stringResource(Res.string.vehicle_detail_member_removed)
    val ownerTransferred = stringResource(Res.string.vehicle_detail_owner_transferred)

    LaunchedEffect(vehicleId) {
        viewModel.onEvent(VehicleDetailEvent.Load(vehicleId))
        incidentsViewModel.onEvent(IncidentsEvent.Started(vehicleId))
        remindersViewModel.onEvent(RemindersEvent.Started(vehicleId))
        maintenanceViewModel.onEvent(MaintenanceEvent.Started(vehicleId))
    }

    // Las incidencias (spec 019) sacan sus avisos por el mismo hueco, y el de resolver lleva «Deshacer».
    val showSnackbar: suspend (SnackbarMessage) -> SnackbarResult = { message ->
        activeSnackbarMessage = message
        snackbarHostState.showSnackbar(
            message.message,
            actionLabel = message.actionLabel,
            withDismissAction = true,
            duration = SnackbarDuration.Long
        )
    }
    // El nombre de quien reportó o resolvió sale de aquí: si ya no es miembro, no está (spec 019).
    val memberNames = (state.members as? MembersState.Loaded)?.members.orEmpty().associate { it.uid to it.displayName }
    MaintenanceMessages(maintenance, maintenanceViewModel::onEvent, state.vehicle?.memberIds.orEmpty().toSet(), showSnackbar)
    MaintenanceSheets(maintenance, maintenanceViewModel::onEvent, state.vehicleName, memberNames, state.currentUserId)

    LaunchedEffect(state.closeRequested) {
        if (state.closeRequested) onBack()
    }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            activeSnackbarMessage = msg
            val text = when (msg.message) {
                VehicleDetailViewModel.ERROR_INVITE_KEY -> inviteError
                VehicleDetailViewModel.ACTION_ERROR_KEY -> actionError
                VehicleDetailViewModel.MEMBER_REMOVED_KEY -> memberRemoved
                VehicleDetailViewModel.OWNER_TRANSFERRED_KEY -> ownerTransferred
                else -> msg.message
            }
            snackbarHostState.showSnackbar(text, withDismissAction = true, duration = SnackbarDuration.Long)
            viewModel.onEvent(VehicleDetailEvent.SnackBarDismissed)
        }
    }

    Scaffold(
        contentWindowInsets = TabShellDefaults.contentWindowInsets,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data -> AparkSnackbar(data, activeSnackbarMessage) }
        },
        // Solo los dos botones redondos (spec 031): el nombre va grande en el resumen.
        topBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(TopAppBarDefaults.windowInsets)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundIconButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(Res.string.back), onBack)
                Spacer(Modifier.weight(1f))
                // Solo el dueño invita y edita (specs 014 y 015); al resto ni se le ofrece. Invitar está
                // también aquí arriba, y no solo en «Miembros», para que se vea sin buscarlo.
                val vehicle = state.vehicle
                // La campana es de cada miembro (spec 033): silencia este vehículo solo para quien la toca.
                if (vehicle != null) {
                    val muted = notificationSettings.isMuted(vehicle.id)
                    val mutedText = stringResource(Res.string.vehicle_notifications_muted)
                    val unmutedText = stringResource(Res.string.vehicle_notifications_unmuted)
                    val undoText = stringResource(Res.string.undo)
                    RoundIconButton(
                        if (muted) Icons.Outlined.NotificationsOff else Icons.Outlined.Notifications,
                        stringResource(if (muted) Res.string.vehicle_notifications_unmute else Res.string.vehicle_notifications_mute),
                        onClick = {
                            notificationsViewModel.setMuted(vehicle.id, !muted)
                            snackbarScope.launch {
                                val result = showSnackbar(
                                    SnackbarMessage.Success(if (muted) unmutedText else mutedText, actionLabel = undoText)
                                )
                                if (result == SnackbarResult.ActionPerformed) notificationsViewModel.setMuted(vehicle.id, muted)
                            }
                        }
                    )
                }
                if (state.isOwner && vehicle != null) {
                    RoundIconButton(
                        Icons.Outlined.IosShare,
                        stringResource(Res.string.share_vehicle_action),
                        onClick = { viewModel.onEvent(VehicleDetailEvent.ShareClicked) },
                        enabled = !state.isWorking && !state.isCreatingInvite
                    )
                    RoundIconButton(
                        Icons.Outlined.Edit,
                        stringResource(Res.string.edit_vehicle_title),
                        onClick = { onEdit(vehicle.id) },
                        enabled = !state.isWorking
                    )
                }
            }
        }
    ) { padding ->
        // Consumir `padding` le cuenta a lo de dentro el alto de la barra superior. El indicador de
        // inicio no entra: es del shell, y este Scaffold ni lo pide (`TabShellDefaults`, spec 023).
        val contentModifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
        val vehicle = state.vehicle
        when {
            state.isGone -> Message(
                title = stringResource(Res.string.vehicle_detail_gone),
                body = stringResource(Res.string.vehicle_detail_gone_hint),
                onBack = onBack,
                modifier = contentModifier
            )
            state.loadFailed -> Message(
                title = stringResource(Res.string.vehicle_detail_load_error),
                body = null,
                onBack = onBack,
                modifier = contentModifier
            )
            state.isLoading || vehicle == null -> Box(contentModifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            else -> Column(contentModifier.verticalScroll(rememberScrollState())) {
                if (state.isWorking) LinearProgressIndicator(Modifier.fillMaxWidth())
                Summary(
                    vehicle = vehicle,
                    currentUserId = state.currentUserId,
                    openIncidents = incidents.incidents.count { it.status == Incident.STATUS_OPEN },
                    nextDue = reminders.today?.let { today -> nextDueOf(reminders.reminders, today) },
                    onRegulated = { editingRegulated = true }
                )
                SegmentedControl(
                    options = listOf(
                        stringResource(Res.string.vehicle_detail_section_status),
                        stringResource(Res.string.vehicle_detail_section_history),
                        stringResource(Res.string.vehicle_detail_section_data),
                        stringResource(Res.string.vehicle_detail_section_members)
                    ),
                    selected = section,
                    onSelect = { section = it },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                )
                when (section) {
                    SECTION_STATUS -> {
                        RemindersSection(
                            vehicle = vehicle,
                            showSnackbar = showSnackbar,
                            onAddToHistory = { type, date -> maintenanceViewModel.onEvent(MaintenanceEvent.AddOpened(type, date)) },
                            viewModel = remindersViewModel
                        )
                        IncidentsSection(
                            vehicle = vehicle,
                            isOwner = state.isOwner,
                            names = memberNames,
                            showSnackbar = showSnackbar,
                            viewModel = incidentsViewModel
                        )
                    }
                    SECTION_HISTORY -> MaintenanceHistory(maintenance, maintenanceViewModel::onEvent)
                    SECTION_DATA -> {
                        DefaultPlaceRow(vehicle.defaultPlace, onClick = { onEditDefaultPlace(vehicle.id) })
                        DataSection(vehicle, isOwner = state.isOwner, knownKm = maintenance.knownKm, onEdit = { onEdit(vehicle.id) })
                    }
                    else -> {
                        MembersSection(state, viewModel::onEvent)
                        if (state.isOwner) {
                            DestructiveRow(Icons.Outlined.DeleteForever, stringResource(Res.string.delete_vehicle_action), enabled = !state.isWorking) {
                                viewModel.onEvent(VehicleDetailEvent.ActionRequested(DetailAction.DeleteVehicle))
                            }
                        } else {
                            DestructiveRow(Icons.AutoMirrored.Filled.Logout, stringResource(Res.string.remove_vehicle_action), enabled = !state.isWorking) {
                                viewModel.onEvent(VehicleDetailEvent.ActionRequested(DetailAction.Leave))
                            }
                        }
                    }
                }
                if (editingRegulated) {
                    RegulatedParkingSheet(vehicle, onDismiss = { editingRegulated = false })
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    state.pendingAction?.let { action -> ConfirmAction(action, state.vehicleName, viewModel::onEvent) }
    val reporting = state.reporting
    val reportedVehicle = state.vehicle
    if (reporting != null && reportedVehicle != null) {
        ReportMemberSheet(
            vehicleId = reportedVehicle.id,
            vehicleName = reportedVehicle.name,
            memberId = reporting.uid,
            memberName = reporting.displayName.ifBlank { stringResource(Res.string.vehicle_detail_member_unnamed) },
            isOwner = state.isOwner,
            onDismiss = { viewModel.onEvent(VehicleDetailEvent.ReportDismissed) },
            onStopSharing = {
                viewModel.onEvent(VehicleDetailEvent.ReportDismissed)
                viewModel.onEvent(
                    VehicleDetailEvent.ActionRequested(
                        if (state.isOwner) DetailAction.RemoveMember(reporting) else DetailAction.Leave
                    )
                )
            }
        )
    }
    state.invite?.let { invite -> InviteSheet(invite.code, state.vehicleName, viewModel::onEvent) }
}

private const val SECTION_STATUS = 0
private const val SECTION_HISTORY = 1
private const val SECTION_DATA = 2

/** El vencimiento más próximo, el que ya venció primero; `null` si no hay ninguno con fecha. */
internal fun nextDueOf(reminders: List<Reminder>, today: LocalDate): Pair<Reminder, Int>? =
    reminders.mapNotNull { reminder -> reminder.daysLeft(today)?.let { reminder to it } }.minByOrNull { it.second }

/**
 * El resumen del detalle (spec 031): el mini mapa —tocarlo abre la app de mapas del teléfono con un
 * marcador, para saber volver andando—, el nombre y la matrícula,
 * quién lo aparcó, y tres mosaicos con lo que hay que saber de un vistazo: hasta cuándo puede estar
 * ahí, cuántas incidencias tiene abiertas y cuánto falta para el próximo vencimiento.
 */
@Composable
private fun Summary(
    vehicle: Vehicle,
    currentUserId: String?,
    openIncidents: Int,
    nextDue: Pair<Reminder, Int>?,
    onRegulated: () -> Unit
) {
    val colors = AparKTheme.colors
    val parked = (vehicle.lastLocation?.timestamp ?: 0L) != 0L
    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        vehicle.mapLocation?.let { point ->
            val openInMapsLabel = stringResource(Res.string.vehicle_detail_open_in_maps)
            val openInMaps = rememberOpenInMaps()
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(AparkRadius.media))
            ) {
                MiniMap(point, Modifier.fillMaxSize())
                CenteredVehiclePin(
                    VehiclePinSpec(
                        selected = true,
                        atPlace = vehicle.parkedAtPlace != null,
                        type = VehicleType.fromCode(vehicle.type),
                        label = null,
                        initial = vehicle.parkerInitial,
                        personSlot = vehicle.parkerSlot
                    ),
                    Modifier.align(Alignment.Center)
                )
                AparkChip(
                    text = openInMapsLabel,
                    tone = ChipTone.Neutral,
                    icon = Icons.Outlined.Map,
                    // A la derecha: abajo a la izquierda va el logo de Google, que tiene que verse.
                    modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
                )
                // El toque lo recoge una capa encima de todo, no el Box: el mapa lite de Android se lo
                // quedaba y abría Google Maps a su manera, sin marcador.
                Box(
                    Modifier
                        .matchParentSize()
                        .clickable(onClickLabel = openInMapsLabel, role = Role.Button) {
                            openInMaps(point, vehicle.name)
                        }
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // El avatar, a la altura del nombre y la matrícula (spec 036). Con la letra grande, encima: a su
            // lado, el nombre se partía en muchas líneas.
            if (isLargeFont()) {
                DetailAvatar(vehicle)
                NameAndPlate(vehicle)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NameAndPlate(vehicle, Modifier.weight(1f))
                    DetailAvatar(vehicle)
                }
            }
            val details = vehicleDetailsLine(vehicle)
            if (details.isNotEmpty()) Text(details, style = AparKTheme.type.bodyS, color = colors.textSecondary)
        }

        // La misma frase que la lista (spec 016), con el sitio si está en su ubicación predeterminada
        // (spec 024); aquí puede ocupar dos líneas.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            vehicle.parkerInitial?.let { initial ->
                PersonAvatar(initial, colors.person(vehicle.parkerSlot), size = AvatarSize.M)
            }
            ParkedText(
                vehicle.lastLocation,
                currentUserId,
                placeName = vehicle.parkedAtPlace?.textName(),
                style = AparKTheme.type.bodyStrong,
                maxLines = 2
            )
        }

        TileRow {
            if (parked) {
                val now by rememberNow()
                val status = regulatedStatus(vehicle.lastLocation?.regulatedUntil, now, TimeZone.currentSystemDefault())
                Tile(
                    value = status?.let { clockText(it.time) } ?: "—",
                    label = stringResource(Res.string.vehicle_detail_tile_regulated),
                    tone = if (status is RegulatedStatus.Ended) TileTone.Danger else TileTone.Neutral,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(AparkRadius.card))
                        .clickable(role = Role.Button, onClick = onRegulated)
                )
            }
            Tile(
                value = openIncidents.toString(),
                label = stringResource(Res.string.incidents_title),
                tone = if (openIncidents > 0) TileTone.Warn else TileTone.Neutral,
                modifier = Modifier.weight(1f)
            )
            nextDue?.let { (reminder, daysLeft) ->
                Tile(
                    value = when {
                        daysLeft < 0 -> stringResource(Res.string.vehicle_detail_tile_overdue)
                        daysLeft == 0 -> stringResource(Res.string.vehicle_detail_tile_today)
                        else -> pluralStringResource(Res.plurals.vehicle_detail_tile_days, daysLeft, daysLeft)
                    },
                    label = reminder.displayName(),
                    tone = when {
                        daysLeft < 0 -> TileTone.Danger
                        daysLeft <= Reminder.WARNING_DAYS -> TileTone.Warn
                        else -> TileTone.Neutral
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun NameAndPlate(vehicle: Vehicle, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(vehicle.name, style = AparKTheme.type.titleL, modifier = Modifier.semantics { heading() })
        if (vehicle.licensePlate.isNotBlank()) Plate(vehicle.licensePlate)
    }
}

@Composable
private fun DetailAvatar(vehicle: Vehicle) {
    VehicleAvatarImage(avatarFor(vehicle.avatar, vehicle.type), vehicle.color, Modifier.width(112.dp))
}

/** «Seat Ibiza · Rojo · Híbrido»: lo que hay de la marca, el modelo, el color y el motor. */
@Composable
private fun vehicleDetailsLine(vehicle: Vehicle): String = listOfNotNull(
    listOf(vehicle.make, vehicle.model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { null },
    VehicleColor.fromCode(vehicle.color)?.let { stringResource(it.label) },
    Powertrain.fromCode(vehicle.powertrain)?.let { stringResource(it.label) }
).joinToString(" · ")

/**
 * Los datos del vehículo (spec 015), como una ficha en un grupo (spec 031): solo las filas que tienen
 * algo (criterio 9). Sin ninguno, el dueño ve cómo añadirlos; los demás, nada, y la sección ni aparece.
 */
@Composable
private fun DataSection(vehicle: Vehicle, isOwner: Boolean, knownKm: KnownKm?, onEdit: () -> Unit) {
    SectionTitle(stringResource(Res.string.vehicle_detail_data_title), start = 20.dp)
    // Los kilómetros no son un dato del vehículo: salen del historial (spec 027), así que se ven
    // aunque no haya ningún otro, y no cuentan para «añadir los datos».
    val rows = buildList<@Composable () -> Unit> {
        VehicleType.fromCode(vehicle.type)?.let { add { DataRow(stringResource(Res.string.vehicle_form_type), stringResource(it.label)) } }
        vehicle.make.takeIf { it.isNotBlank() }?.let { add { DataRow(stringResource(Res.string.vehicle_form_make), it) } }
        vehicle.model.takeIf { it.isNotBlank() }?.let { add { DataRow(stringResource(Res.string.vehicle_form_model), it) } }
        if (vehicle.licensePlate.isNotBlank()) {
            add { DataRow(stringResource(Res.string.vehicle_detail_plate)) { Plate(vehicle.licensePlate) } }
        }
        VehicleColor.fromCode(vehicle.color)?.let { color ->
            add {
                DataRow(stringResource(Res.string.vehicle_form_color), stringResource(color.label)) {
                    Box(
                        Modifier
                            .size(14.dp)
                            .background(color.swatch, CircleShape)
                            .border(1.dp, AparKTheme.colors.borderStrong, CircleShape)
                    )
                }
            }
        }
        Powertrain.fromCode(vehicle.powertrain)?.let { add { DataRow(stringResource(Res.string.vehicle_form_powertrain), stringResource(it.label)) } }
        Fuel.fromCode(vehicle.fuel)?.let { add { DataRow(stringResource(Res.string.vehicle_form_fuel), stringResource(it.label)) } }
        EmissionsLabel.fromCode(vehicle.emissionsLabel)?.let { label ->
            add {
                DataRow(stringResource(Res.string.vehicle_form_emissions), stringResource(label.label)) {
                    label.badgeColor?.let { Box(Modifier.size(14.dp).background(it, CircleShape)) }
                }
            }
        }
        parseDay(vehicle.registrationDate)?.let { add { DataRow(stringResource(Res.string.vehicle_form_registration), dayText(it)) } }
        knownKm?.let {
            add {
                DataRow(
                    stringResource(Res.string.vehicle_detail_km),
                    stringResource(Res.string.vehicle_detail_km_value, groupedNumber(it.km), dayText(it.date))
                )
            }
        }
    }
    if (rows.isNotEmpty()) {
        RowGroup(Modifier.padding(horizontal = 16.dp)) {
            rows.forEachIndexed { index, row ->
                row()
                if (index < rows.lastIndex) HorizontalDivider(color = AparKTheme.colors.borderSubtle)
            }
        }
    }
    if (!vehicle.hasDetails && isOwner) {
        RowGroup(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            AparkRow(
                title = stringResource(Res.string.vehicle_detail_add_data),
                subtitle = stringResource(Res.string.vehicle_detail_add_data_hint),
                icon = Icons.Outlined.Edit,
                onClick = onEdit
            )
        }
    }
}

/** Una fila de la ficha: qué es a la izquierda, su valor a la derecha, con su muestra si la tiene. */
@Composable
private fun DataRow(label: String, value: String? = null, marker: (@Composable () -> Unit)? = null) {
    val labelText = @Composable { modifier: Modifier ->
        Text(label, style = AparKTheme.type.bodyS, color = AparKTheme.colors.textSecondary, modifier = modifier)
    }
    // Con la letra grande, la etiqueta encima del valor: en el 45 % del ancho se partía «Combustibl / e».
    if (isLargeFont()) {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            labelText(Modifier)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                marker?.invoke()
                if (value != null) Text(value, style = AparKTheme.type.body)
            }
        }
        return
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        // Un hueco entre las dos columnas: una etiqueta que ocupa justo su ancho quedaba pegada al valor
        // («Fecha de matriculación21 dic 2020»).
        labelText(Modifier.weight(0.45f).padding(end = 12.dp))
        Row(
            Modifier.weight(0.55f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
            marker?.invoke()
            if (value != null) Text(value, style = AparKTheme.type.body, textAlign = TextAlign.End)
        }
    }
}

/**
 * La ubicación predeterminada (spec 024): su nombre, o para qué sirve si aún no la hay. La puede poner,
 * cambiar o quitar cualquier miembro, así que se enseña a todos. Va en «Datos»; para que se descubra,
 * la tarjeta del mapa invita a ponerla y se ofrece al crear el vehículo (spec 031).
 */
@Composable
private fun DefaultPlaceRow(place: Vehicle.DefaultPlace?, onClick: () -> Unit) {
    RowGroup(Modifier.padding(horizontal = 16.dp)) {
        AparkRow(
            title = stringResource(Res.string.default_place_title),
            // Sin ella, para qué sirve: que dé ganas de ponerla.
            subtitle = when {
                place == null -> stringResource(Res.string.default_place_pitch)
                place.name.isBlank() -> stringResource(Res.string.default_place_no_name)
                else -> place.name
            },
            icon = Icons.Outlined.Home,
            onClick = onClick,
            trailing = {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = AparKTheme.colors.textTertiary
                )
            }
        )
    }
}

@Composable
private fun ColumnScope.MembersSection(state: VehicleDetailUiState, onEvent: (VehicleDetailEvent) -> Unit) {
    when (val members = state.members) {
        MembersState.Loading -> CircularProgressIndicator(Modifier.padding(16.dp).align(Alignment.CenterHorizontally))
        MembersState.Error -> Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(Res.string.vehicle_detail_members_error),
                style = AparKTheme.type.bodyS,
                color = AparKTheme.colors.danger,
                modifier = Modifier.weight(1f)
            )
            StandardAparKTextButton(text = stringResource(Res.string.retry), onClick = { onEvent(VehicleDetailEvent.RetryMembers) })
        }
        is MembersState.Loaded -> {
            val ownerId = state.vehicle?.ownerId.orEmpty()
            val memberIds = state.vehicle?.memberIds.orEmpty()
            val rows = memberRows(members.members, ownerId, state.currentUserId)
            RowGroup(Modifier.padding(horizontal = 16.dp)) {
                rows.forEachIndexed { index, row ->
                    MemberItem(
                        row,
                        slot = personSlot(row.member.uid, memberIds),
                        actions = if (state.isWorking) emptyList() else memberActions(row, state.isOwner),
                        divider = index < rows.lastIndex,
                        onEvent = onEvent
                    )
                }
            }
        }
    }

    if (state.isOwner) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), contentAlignment = Alignment.Center) {
            if (state.isCreatingInvite) {
                CircularProgressIndicator()
            } else {
                AparkButton(
                    text = stringResource(Res.string.share_vehicle_action),
                    onClick = { onEvent(VehicleDetailEvent.ShareClicked) },
                    icon = Icons.Outlined.PersonAdd,
                    fullWidth = true
                )
            }
        }
    }
}

/**
 * Un miembro: su inicial en su color —el mismo que en el pin—, su nombre, y si es el dueño o tú. El
 * dueño puede pasarle la propiedad o quitarlo, desde el menú.
 */
@Composable
private fun MemberItem(
    row: MemberRow,
    slot: Int?,
    actions: List<MemberAction>,
    divider: Boolean,
    onEvent: (VehicleDetailEvent) -> Unit
) {
    val colors = AparKTheme.colors
    val name = row.member.displayName.ifBlank { stringResource(Res.string.vehicle_detail_member_unnamed) }
    val badges = listOfNotNull(
        stringResource(Res.string.vehicle_detail_member_you).takeIf { row.isMe },
        stringResource(Res.string.vehicle_detail_member_owner).takeIf { row.isOwner }
    )
    var menuOpen by remember { mutableStateOf(false) }

    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PersonAvatar(initialOf(row.member.displayName, ""), colors.person(slot), size = AvatarSize.L)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(name, style = AparKTheme.type.bodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (badges.isNotEmpty()) {
                    Text(badges.joinToString(" · "), style = AparKTheme.type.rowSub, color = colors.textSecondary)
                }
            }
            if (actions.isNotEmpty()) {
                Box {
                    RoundIconButton(
                        Icons.Outlined.MoreHoriz,
                        stringResource(Res.string.vehicle_detail_member_options, name),
                        onClick = { menuOpen = true }
                    )
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        actions.forEach { action ->
                            val (label, event) = when (action) {
                                MemberAction.MAKE_OWNER -> Res.string.vehicle_detail_make_owner to
                                    VehicleDetailEvent.ActionRequested(DetailAction.TransferTo(row.member))
                                MemberAction.REMOVE -> Res.string.vehicle_detail_remove_member to
                                    VehicleDetailEvent.ActionRequested(DetailAction.RemoveMember(row.member))
                                MemberAction.REPORT -> Res.string.report_member_action to
                                    VehicleDetailEvent.ReportRequested(row.member)
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(label),
                                        color = if (action == MemberAction.MAKE_OWNER) Color.Unspecified else colors.danger
                                    )
                                },
                                onClick = {
                                    menuOpen = false
                                    onEvent(event)
                                }
                            )
                        }
                    }
                }
            }
        }
        if (divider) HorizontalDivider(color = colors.borderSubtle)
    }
}

@Composable
private fun ConfirmAction(action: DetailAction, vehicleName: String, onEvent: (VehicleDetailEvent) -> Unit) {
    val unnamed = stringResource(Res.string.vehicle_detail_member_unnamed)
    val (title, text, confirm) = when (action) {
        is DetailAction.TransferTo -> {
            val name = action.member.displayName.ifBlank { unnamed }
            Triple(
                stringResource(Res.string.vehicle_detail_transfer_title, name),
                stringResource(Res.string.vehicle_detail_transfer_message, name, vehicleName),
                stringResource(Res.string.vehicle_detail_transfer_confirm)
            )
        }
        is DetailAction.RemoveMember -> {
            val name = action.member.displayName.ifBlank { unnamed }
            Triple(
                stringResource(Res.string.vehicle_detail_remove_title, name),
                stringResource(Res.string.vehicle_detail_remove_message, name, vehicleName),
                stringResource(Res.string.vehicle_detail_remove_confirm)
            )
        }
        DetailAction.DeleteVehicle -> Triple(
            stringResource(Res.string.delete_vehicle_confirm_title, vehicleName),
            stringResource(Res.string.delete_vehicle_confirm_message),
            stringResource(Res.string.delete_vehicle_confirm_action)
        )
        DetailAction.Leave -> Triple(
            stringResource(Res.string.remove_vehicle_confirm_title, vehicleName),
            stringResource(Res.string.remove_vehicle_confirm_message),
            stringResource(Res.string.remove_vehicle_confirm_action)
        )
    }
    AparKConfirmDialog(
        title = title,
        text = text,
        confirmLabel = confirm,
        dismissLabel = stringResource(Res.string.cancel),
        onConfirm = { onEvent(VehicleDetailEvent.ActionConfirmed) },
        onDismiss = { onEvent(VehicleDetailEvent.ActionDismissed) },
        // Pasar la propiedad no destruye nada, pero no se puede deshacer desde este lado.
        isDestructive = action !is DetailAction.TransferTo
    )
}

/** Estaba y ya no está, o no ha podido cargarse: lo dice, y ofrece volver. */
@Composable
private fun Message(title: String, body: String?, onBack: () -> Unit, modifier: Modifier) {
    Column(
        modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(title, style = AparKTheme.type.heading, color = AparKTheme.colors.textPrimary, textAlign = TextAlign.Center)
        if (body != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                body,
                style = AparKTheme.type.bodyL,
                color = AparKTheme.colors.textSecondary,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(24.dp))
        AparkButton(text = stringResource(Res.string.back), onClick = onBack)
    }
}

/** Lo que saca de algo: en rojo, con su icono, en su propio grupo, como en el lienzo. */
@Composable
private fun DestructiveRow(icon: ImageVector, text: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = AparKTheme.colors
    RowGroup(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .selectable(selected = false, enabled = enabled, onClick = onClick, role = Role.Button)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = colors.danger)
            Text(text, style = AparKTheme.type.bodyStrong, color = colors.danger)
        }
    }
}

/**
 * Invitar (spec 031: una hoja, como en el lienzo, donde antes había un diálogo): el código en grande,
 * compartirlo o copiarlo, y cómo se une la otra persona.
 */
@Composable
private fun InviteSheet(code: String, vehicleName: String, onEvent: (VehicleDetailEvent) -> Unit) {
    val c = AparKTheme.colors
    val clipboard = LocalClipboardManager.current
    val copiedMessage = stringResource(Res.string.share_vehicle_copied)
    val shareMessage = stringResource(Res.string.share_vehicle_message, vehicleName, code)
    var shareTrigger by remember { mutableIntStateOf(0) }
    // El aviso vive en el propio botón: un snackbar quedaría detrás del velo de la hoja, y copiar
    // parecería no hacer nada.
    var justCopied by remember(code) { mutableStateOf(false) }

    ShareTextHandler(trigger = shareTrigger, text = shareMessage, onShared = {})

    LaunchedEffect(justCopied) {
        if (justCopied) {
            delay(2000)
            justCopied = false
        }
    }

    AparkFormSheet(
        onDismissRequest = { onEvent(VehicleDetailEvent.InviteDismissed) },
        title = stringResource(Res.string.invite_title),
        subtitle = vehicleName
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AparkRadius.card))
                .background(c.brandSoft)
                .padding(horizontal = 16.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(Res.string.share_vehicle_dialog_title), style = AparKTheme.type.label, color = c.brand)
            // En dos bloques de cuatro, que se leen y se dictan mejor. Se copia y se comparte entero.
            Text(
                code.chunked(4).joinToString(" "),
                style = AparKTheme.type.plate.copy(fontSize = 38.sp, lineHeight = 44.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp),
                color = c.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(stringResource(Res.string.share_vehicle_expiry), style = AparKTheme.type.bodyS, color = c.textSecondary, textAlign = TextAlign.Center)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AparkButton(
                text = stringResource(Res.string.share_vehicle_send),
                onClick = { shareTrigger++ },
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Share
            )
            AparkButton(
                text = if (justCopied) copiedMessage else stringResource(Res.string.share_vehicle_copy),
                onClick = {
                    clipboard.setText(AnnotatedString(code))
                    justCopied = true
                },
                variant = AparkButtonVariant.Tonal,
                icon = Icons.Outlined.ContentCopy
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FieldLabel(stringResource(Res.string.invite_how_title))
            listOf(Res.string.invite_step_1, Res.string.invite_step_2, Res.string.invite_step_3).forEachIndexed { index, step ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(c.bgSubtle), contentAlignment = Alignment.Center) {
                        Text("${index + 1}", style = AparKTheme.type.label.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                    }
                    Text(stringResource(step), style = AparKTheme.type.bodyS, color = c.textPrimary)
                }
            }
        }
    }
}
