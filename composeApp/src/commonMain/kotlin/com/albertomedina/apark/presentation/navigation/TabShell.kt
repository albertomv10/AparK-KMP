package com.albertomedina.apark.presentation.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import com.albertomedina.apark.presentation.notifications.NotificationPrompt
import com.albertomedina.apark.presentation.regulated.ParkingRemindersViewModel
import com.albertomedina.apark.presentation.terms.TermsChecking
import com.albertomedina.apark.presentation.terms.TermsGate
import com.albertomedina.apark.presentation.terms.TermsScreen
import com.albertomedina.apark.presentation.terms.TermsViewModel
import com.albertomedina.apark.utils.PendingVehicleOpen
import com.albertomedina.apark.utils.VehicleOpenTarget
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import androidx.navigation3.ui.defaultPopTransitionSpec
import androidx.navigation3.ui.defaultTransitionSpec
import com.albertomedina.apark.presentation.account.AccountScreen
import com.albertomedina.apark.presentation.account.ChangeEmailScreen
import com.albertomedina.apark.presentation.account.ChangePasswordScreen
import com.albertomedina.apark.presentation.account.DeleteAccountScreen
import com.albertomedina.apark.presentation.licenses.LicenseTextScreen
import com.albertomedina.apark.presentation.licenses.LicensesScreen
import com.albertomedina.apark.presentation.addvehicle.AddVehicleScreen
import com.albertomedina.apark.presentation.components.AparkBottomNavigationBar
import com.albertomedina.apark.presentation.defaultplace.DefaultPlaceScreen
import com.albertomedina.apark.presentation.editvehicle.EditVehicleScreen
import com.albertomedina.apark.presentation.home.HomeScreen
import com.albertomedina.apark.presentation.home.MapSelection
import com.albertomedina.apark.presentation.vehicledetail.VehicleDetailScreen
import com.albertomedina.apark.presentation.vehicles.VehiclesScreen
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * La app con pestañas: **una pila de navegación por pestaña**, y al `NavDisplay` se le pasa la de la
 * pestaña activa.
 *
 * Esto funciona porque en Navigation 3 la pila es tuya — `NavBackStack` es una `MutableList` sobre
 * un `SnapshotStateList`—, así que tres pestañas son tres listas y no hace falta soporte especial.
 *
 * **Consecuencia aceptada a sabiendas**: el *pop* se detecta comparando contra la lista que se está
 * mostrando, así que al cambiar de pestaña las entradas de la anterior parecen popeadas y sus
 * ViewModels se limpian. Se vuelve igualmente a la pantalla correcta —la lista se conserva— y el
 * estado se reconstruye solo, porque todo deriva de flujos de Firestore que se resuscriben desde la
 * caché local. Silenciarlo con `removeViewModelStoreOnPop = { false }` reintroduciría el bug de la
 * spec 006, así que no se hace. Ver `docs/specs/009-tab-navigation/design.md`.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TabShell(
    onSignedOut: () -> Unit,
    session: SessionViewModel = koinViewModel(),
    terms: TermsViewModel = koinViewModel(),
    pendingCount: PendingCountViewModel = koinViewModel(),
    mapSelection: MapSelection = koinInject(),
    /** Cancela los avisos del aparcamiento regulado que ya no valen (spec 030). Solo hace falta crearlo. */
    @Suppress("UNUSED_PARAMETER") parkingReminders: ParkingRemindersViewModel = koinViewModel()
) {
    // La única salida: el botón de cerrar sesión, una sesión revocada o una cuenta deshabilitada
    // pasan todos por aquí. Ver `SessionViewModel`.
    val signedOut by session.signedOut.collectAsState()
    LaunchedEffect(signedOut) {
        if (signedOut) onSignedOut()
    }

    // Cuánto lleva la app en segundo plano: tras un buen rato, el mapa vuelve al último vehículo aparcado
    // (spec 036). Va aquí, y no en el mapa, porque cuenta también si se estaba en otra pestaña.
    LifecycleStartEffect(mapSelection) {
        mapSelection.onAppShown()
        terms.onAppShown()
        onStopOrDispose { mapSelection.onAppHidden() }
    }

    // Tres llamadas separadas y no un bucle: `rememberNavBackStack` no acepta clave y se apoya en la
    // posición en la composición, de modo que en un bucle las tres compartirían posición y
    // colisionarían al restaurar.
    val mapStack = rememberNavBackStack(navigationConfig, Home)
    val vehiclesStack = rememberNavBackStack(navigationConfig, Vehicles)
    val accountStack = rememberNavBackStack(navigationConfig, Account)

    var currentTab by rememberSaveable { mutableStateOf(Tab.Default) }

    // Entrar en una pantalla es avanzar, y el deslizamiento lateral lo cuenta bien. Cambiar de
    // pestaña no es avanzar: son tres sitios al mismo nivel, y deslizar uno sobre otro sugiere una
    // profundidad que no existe. Hay que distinguir por **qué** ha cambiado el contenido, no por
    // cuál es, así que se marca en el momento de cambiarlo.
    var isTabSwitch by remember { mutableStateOf(false) }

    fun goToTab(tab: Tab) {
        isTabSwitch = true
        currentTab = tab
    }

    // Llevar al mapa un vehículo concreto: hoy, al abrir la app desde un aviso del aparcamiento regulado.
    // (El mini mapa del detalle llevaba aquí hasta que pasó a abrir la app de mapas del teléfono.)
    // **Todas las pestañas vuelven a su raíz**, no solo el mapa, donde está el carrusel. Lo que hay
    // encima de una raíz no lleva barra —el detalle, los formularios—, así que no se sale de ahí con
    // las pestañas, solo con atrás: si el aviso lo dejara abierto, al volver a esa pestaña aparecería
    // el detalle donde se esperaba la lista. Lo que se pierde es un formulario a medias, y para eso
    // hace falta tocar el aviso justo mientras se edita.
    var mapFocusVehicleId by remember { mutableStateOf<String?>(null) }

    fun showOnMap(vehicleId: String) {
        mapFocusVehicleId = vehicleId
        isTabSwitch = false
        for (tabStack in listOf(mapStack, vehiclesStack, accountStack)) {
            while (tabStack.size > 1) tabStack.removeLastOrNull()
        }
        if (currentTab != Tab.MAP) goToTab(Tab.MAP)
    }

    // El detalle de un vehículo, desde un aviso de incidencia o de vencimiento (spec 033). Como en
    // [showOnMap], todas las pestañas vuelven antes a su raíz; luego el detalle se abre en *Vehículos*,
    // donde atrás lleva a la lista. Si ya no eres miembro, el detalle lo dice.
    fun showDetail(vehicleId: String) {
        isTabSwitch = false
        for (tabStack in listOf(mapStack, vehiclesStack, accountStack)) {
            while (tabStack.size > 1) tabStack.removeLastOrNull()
        }
        if (currentTab != Tab.VEHICLES) goToTab(Tab.VEHICLES)
        vehiclesStack.add(VehicleDetail(vehicleId))
    }

    // Abrir la app desde un aviso: el del aparcamiento regulado (spec 030) y el de que han aparcado
    // llevan al mapa; los de incidencias y vencimientos, al detalle (spec 033).
    val openRequest by PendingVehicleOpen.request.collectAsState()
    LaunchedEffect(openRequest) {
        openRequest?.let {
            when (it.target) {
                VehicleOpenTarget.MAP -> showOnMap(it.vehicleId)
                VehicleOpenTarget.DETAIL -> showDetail(it.vehicleId)
            }
            PendingVehicleOpen.handled()
        }
    }

    // Las normas de uso (spec 037), antes que nada de lo que se ve. Van aquí y no como un destino porque por
    // `TabShell` pasan todas las formas de entrar, y **después** de las pilas y del aviso de arriba: si se
    // venía de tocar uno, su vehículo ya está puesto y sale al aceptar.
    val termsState by terms.uiState.collectAsState()
    when (termsState.gate) {
        TermsGate.CHECKING -> return TermsChecking()
        TermsGate.REQUIRED -> return TermsScreen(termsState, onAccept = terms::accept, onSignOut = terms::signOut)
        TermsGate.OPEN -> Unit
    }

    val stack = when (currentTab) {
        Tab.MAP -> mapStack
        Tab.VEHICLES -> vehiclesStack
        Tab.ACCOUNT -> accountStack
    }

    // Desde cualquier pestaña que no sea la primera, atrás vuelve a ella en vez de cerrar la app.
    // Solo en su raíz: dentro de una pestaña, atrás es navegación normal y lo maneja el NavDisplay.
    BackHandler(enabled = currentTab != Tab.Default && stack.size == 1) {
        goToTab(Tab.Default)
    }

    val showsTabBar = (stack.lastOrNull() as? Destiny)?.showsTabBar ?: true

    // La chapita de *Vehículos*: las incidencias abiertas y los vencimientos que avisan (specs 020 y 025).
    val pending by pendingCount.pendingCount.collectAsState()

    // Ofrecer las notificaciones, una vez, en cuanto hay algún vehículo (spec 033).
    val hasVehicles by pendingCount.hasVehicles.collectAsState()
    NotificationPrompt(hasVehicles)

    Scaffold(
        bottomBar = {
            if (showsTabBar) {
                AparkBottomNavigationBar(
                    current = currentTab,
                    badges = mapOf(Tab.VEHICLES to pending),
                    onSelect = { tab ->
                        // Tocar la pestaña en la que ya estás te devuelve a su raíz, que es lo que
                        // espera todo el mundo y la salida de emergencia si te has perdido dentro.
                        if (tab == currentTab) {
                            isTabSwitch = false
                            while (stack.size > 1) stack.removeLastOrNull()
                        } else {
                            goToTab(tab)
                        }
                    }
                )
            }
        }
    ) { padding ->
        // Lo de abajo —la barra de pestañas, o el indicador de inicio cuando no hay barra— lo deja
        // libre este Scaffold, y es suyo: los de las pantallas no lo piden
        // (`TabShellDefaults.contentWindowInsets`, spec 023). Consumirlo aquí sigue haciendo falta
        // para el teclado: los `imePadding()` de los formularios descuentan lo consumido, y sin
        // esto sumarían otra vez la barra o el indicador.
        val tabBarPadding = PaddingValues(bottom = padding.calculateBottomPadding())
        fun push(key: Destiny) {
            isTabSwitch = false
            stack.add(key)
        }

        fun pop() {
            isTabSwitch = false
            stack.removeLastOrNull()
        }

        NavDisplay(
            modifier = Modifier.padding(tabBarPadding).consumeWindowInsets(tabBarPadding),
            backStack = stack,
            onBack = { pop() },
            // Se delega en el de la plataforma —en iOS es el deslizamiento con la curva de UIKit—
            // y solo se sustituye cuando el cambio viene de la barra de pestañas.
            transitionSpec = { if (isTabSwitch) TabSwitchTransition else defaultTransitionSpec<NavKey>()() },
            popTransitionSpec = { if (isTabSwitch) TabSwitchTransition else defaultPopTransitionSpec<NavKey>()() },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            entryProvider = { key ->
                when (key) {
                    is Home -> NavEntry(key) {
                        HomeScreen(
                            onNavigateToDetails = { push(VehicleDetail(it)) },
                            onNavigateToAddVehicle = { push(AddVehicle) },
                            onAddDefaultPlace = { push(DefaultPlaceEditor(it)) },
                            focusVehicleId = mapFocusVehicleId,
                            onFocusHandled = { mapFocusVehicleId = null }
                        )
                    }
                    is Vehicles -> NavEntry(key) {
                        VehiclesScreen(
                            onNavigateToDetails = { push(VehicleDetail(it)) },
                            onNavigateToAddVehicle = { push(AddVehicle) }
                        )
                    }
                    is Account -> NavEntry(key) {
                        AccountScreen(
                            onNavigateToChangeEmail = { push(ChangeEmail) },
                            onNavigateToChangePassword = { push(ChangePassword) },
                            onNavigateToDeleteAccount = { push(DeleteAccount) },
                            onNavigateToLicenses = { push(Licenses) }
                        )
                    }
                    is ChangeEmail -> NavEntry(key) {
                        ChangeEmailScreen(onBack = { pop() })
                    }
                    is ChangePassword -> NavEntry(key) {
                        ChangePasswordScreen(onBack = { pop() })
                    }
                    is DeleteAccount -> NavEntry(key) {
                        DeleteAccountScreen(onBack = { pop() })
                    }
                    is Licenses -> NavEntry(key) {
                        LicensesScreen(onOpen = { push(LicenseText(it)) }, onBack = { pop() })
                    }
                    is LicenseText -> NavEntry(key) {
                        LicenseTextScreen(projectName = key.projectName, onBack = { pop() })
                    }
                    is VehicleDetail -> NavEntry(key) {
                        VehicleDetailScreen(
                            vehicleId = key.vehicleId,
                            onBack = { pop() },
                            onEdit = { push(EditVehicle(it)) },
                            onEditDefaultPlace = { push(DefaultPlaceEditor(it)) }
                        )
                    }
                    is DefaultPlaceEditor -> NavEntry(key) {
                        DefaultPlaceScreen(vehicleId = key.vehicleId, onBack = { pop() })
                    }
                    is EditVehicle -> NavEntry(key) {
                        EditVehicleScreen(vehicleId = key.vehicleId, onBack = { pop() })
                    }
                    is AddVehicle -> NavEntry(key) {
                        AddVehicleScreen(
                            onBack = { pop() },
                            // En su lugar, no encima: atrás desde la plaza vuelve adonde se empezó.
                            onPickDefaultPlace = { pop(); push(DefaultPlaceEditor(it)) }
                        )
                    }
                    else -> error("Destino inesperado dentro de las pestañas: $key")
                }
            }
        )
    }
}

/** Lo que necesitan las pantallas que viven dentro de [TabShell]. */
object TabShellDefaults {
    /**
     * Los márgenes que pide el `Scaffold` de una pantalla de dentro de las pestañas: arriba y a los
     * lados, **nunca abajo**. Lo de abajo lo deja libre el shell —la barra de pestañas, o el
     * indicador de inicio cuando no hay barra—, así que es suyo. Toda pantalla de dentro, lleve
     * barra o no, lo pasa como `contentWindowInsets`.
     *
     * Por defecto el `Scaffold` pide los márgenes enteros y descuenta lo que el shell ya consumió.
     * En iOS ese descuento se pierde en cuanto se recompone toda la app, que es lo que pasa al
     * cambiar el tema: allí `WindowInsets.systemBars` es un objeto nuevo en cada lectura, el
     * `Scaffold` rehace sus márgenes sin descontar nada, y la pantalla volvía a reservar los 34 pt
     * del indicador de inicio (spec 023). Pidiendo solo arriba y los lados, que nadie consume por
     * encima, no queda nada que descontar. Compose Multiplatform 1.12 lo arregla en la librería; esto
     * sigue siendo correcto después.
     */
    val contentWindowInsets: WindowInsets
        @Composable get() = ScaffoldDefaults.contentWindowInsets
            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
}

/**
 * Un fundido corto entre pestañas: sin dirección, porque entre pestañas no hay ni adelante ni
 * atrás. Para que el cambio sea instantáneo basta con `EnterTransition.None togetherWith
 * ExitTransition.None`, pero sobre el mapa un corte seco parpadea.
 */
private val TabSwitchTransition = ContentTransform(
    targetContentEnter = fadeIn(tween(tabSwitchFadeMillis)),
    initialContentExit = fadeOut(tween(tabSwitchFadeMillis))
)
