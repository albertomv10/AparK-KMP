package com.albertomedina.apark.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.albertomedina.apark.presentation.auth.login.LoginScreen
import com.albertomedina.apark.presentation.auth.register.RegisterScreen
import com.albertomedina.apark.presentation.auth.resetPassword.ResetPasswordScreen
import com.albertomedina.apark.presentation.auth.verification.EmailVerificationScreen
import com.albertomedina.apark.presentation.entry.EntryScreen
import com.albertomedina.apark.presentation.splash.SplashScreen
import com.albertomedina.apark.presentation.welcome.WelcomeScreen

/**
 * La capa de fuera: autenticación, y el shell de pestañas como un destino más.
 *
 * Partirlo así resuelve media spec por construcción — la barra pertenece al shell, y estas
 * pantallas están fuera de él, así que no pueden mostrarla aunque se quiera. Y entrar o salir de la
 * sesión mueve **esta** pila, sin tocar las de las pestañas.
 */
@Composable
fun RootNavigation() {
    val backStack = rememberNavBackStack(navigationConfig, Splash)

    fun enterApp() {
        backStack.clear()
        backStack.add(Tabs)
    }

    /** La entrada, sin nada debajo: al terminar el carrusel y al cerrar sesión (spec 031). */
    fun goToEntry() {
        backStack.clear()
        backStack.add(Entry)
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        // NavDisplay solo trae el decorador de SaveableStateHolder por defecto. Sin el de
        // ViewModelStore, ningún ViewModel se destruiría y cada pantalla arrastraría el estado de su
        // visita anterior; y el segundo depende del primero para repartir SavedStateHandles, así que
        // los dos tienen que ir (spec 006).
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = { key ->
            when (key) {
                is Splash -> NavEntry(key) {
                    SplashScreen(
                        onNavigateToHome = ::enterApp,
                        onNavigateToWelcome = {
                            backStack.clear()
                            backStack.add(Welcome)
                        },
                        onNavigateToEntry = ::goToEntry
                    )
                }
                is Welcome -> NavEntry(key) {
                    WelcomeScreen(onFinished = ::goToEntry)
                }
                is Entry -> NavEntry(key) {
                    EntryScreen(
                        onCreateAccount = { backStack.add(Register) },
                        onSignIn = { backStack.add(Login) }
                    )
                }
                is Login -> NavEntry(key) {
                    LoginScreen(
                        onNavigateToHome = { enterApp() },
                        onNavigateToVerify = { backStack.add(VerifyEmail) },
                        onNavigateToResetPassword = { backStack.add(ResetPassword) },
                        // Desde la entrada se llega a uno u otro; cambiar de uno a otro no apila.
                        onNavigateToRegister = { backStack.removeLastOrNull(); backStack.add(Register) },
                        onBack = { backStack.removeLastOrNull() }
                    )
                }
                is Register -> NavEntry(key) {
                    RegisterScreen(
                        onNavigateToVerify = { backStack.add(VerifyEmail) },
                        onNavigateToHome = ::enterApp,
                        onNavigateToLogin = { backStack.removeLastOrNull(); backStack.add(Login) },
                        onBack = { backStack.removeLastOrNull() }
                    )
                }
                is VerifyEmail -> NavEntry(key) {
                    EmailVerificationScreen(
                        // «Usar otro email» cierra la sesión: se vuelve a empezar desde la entrada, y
                        // atrás desde iniciar sesión no regresa a esta pantalla.
                        onNavigateToLogin = {
                            goToEntry()
                            backStack.add(Login)
                        },
                        onNavigateToHome = ::enterApp
                    )
                }
                is ResetPassword -> NavEntry(key) {
                    ResetPasswordScreen { backStack.removeLastOrNull() }
                }
                is Tabs -> NavEntry(key) {
                    // Al cerrar sesión se vuelve aquí fuera: las pilas de las pestañas se van con el
                    // shell, así que no queda nada de la sesión anterior.
                    TabShell(onSignedOut = ::goToEntry)
                }
                else -> error("Destino inesperado en la raíz: $key")
            }
        }
    )
}
