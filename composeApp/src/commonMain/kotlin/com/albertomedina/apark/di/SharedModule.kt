package com.albertomedina.apark.di

import com.albertomedina.apark.data.repository.FirestoreIncidentRepository
import com.albertomedina.apark.data.repository.FirestoreReminderRepository
import com.albertomedina.apark.data.repository.FirestoreMaintenanceRepository
import com.albertomedina.apark.domain.repository.MaintenanceRepository
import com.albertomedina.apark.domain.usecase.DeleteMaintenanceUseCase
import com.albertomedina.apark.domain.usecase.ObserveMaintenanceUseCase
import com.albertomedina.apark.domain.usecase.RestoreMaintenanceUseCase
import com.albertomedina.apark.domain.usecase.SaveMaintenanceUseCase
import com.albertomedina.apark.domain.repository.ReminderRepository
import com.albertomedina.apark.domain.usecase.CompleteReminderUseCase
import com.albertomedina.apark.domain.usecase.DeleteReminderUseCase
import com.albertomedina.apark.domain.usecase.ObserveRemindersUseCase
import com.albertomedina.apark.domain.usecase.ObserveVehicleRemindersUseCase
import com.albertomedina.apark.domain.usecase.SaveReminderUseCase
import com.albertomedina.apark.domain.repository.IncidentRepository
import com.albertomedina.apark.domain.usecase.DeleteIncidentUseCase
import com.albertomedina.apark.domain.usecase.ObserveIncidentsUseCase
import com.albertomedina.apark.domain.usecase.ObserveOpenIncidentsUseCase
import com.albertomedina.apark.domain.usecase.ReopenIncidentUseCase
import com.albertomedina.apark.domain.usecase.ReportIncidentUseCase
import com.albertomedina.apark.domain.usecase.ResolveIncidentUseCase
import com.albertomedina.apark.data.catalog.ResourceCatalogRepository
import com.albertomedina.apark.domain.repository.AccountRepository
import com.albertomedina.apark.data.repository.FirebaseAccountRepository
import com.albertomedina.apark.domain.usecase.GetAccountDeletionImpactUseCase
import com.albertomedina.apark.domain.usecase.DeleteAccountUseCase
import com.albertomedina.apark.data.logging.FirebaseCrashReporter
import com.albertomedina.apark.data.settings.DataStoreParkingReminderStore
import com.albertomedina.apark.data.settings.DataStoreSettingsRepository
import com.albertomedina.apark.data.settings.createSettingsDataStore
import com.albertomedina.apark.data.repository.FirebaseAuthRepository
import com.albertomedina.apark.data.repository.FirebaseInviteRepository
import com.albertomedina.apark.data.repository.FirebaseMemberRepository
import com.albertomedina.apark.data.repository.FirestoreUserRepository
import com.albertomedina.apark.data.repository.FirestoreVehicleRepository
import com.albertomedina.apark.data.repository.LocationRepositoryImpl
import com.albertomedina.apark.domain.logging.CrashReporter
import com.albertomedina.apark.domain.settings.SettingsRepository
import com.albertomedina.apark.domain.repository.AuthRepository
import com.albertomedina.apark.domain.repository.InviteRepository
import com.albertomedina.apark.domain.repository.LocationRepository
import com.albertomedina.apark.domain.repository.MemberRepository
import com.albertomedina.apark.domain.repository.CatalogRepository
import com.albertomedina.apark.domain.repository.UserRepository
import com.albertomedina.apark.domain.repository.VehicleRepository
import com.albertomedina.apark.domain.usecase.ChangeEmailUseCase
import com.albertomedina.apark.domain.usecase.ChangePasswordUseCase
import com.albertomedina.apark.domain.usecase.CreateVehicleInviteUseCase
import com.albertomedina.apark.domain.usecase.CreateVehicleUseCase
import com.albertomedina.apark.domain.usecase.DeleteVehicleUseCase
import com.albertomedina.apark.domain.usecase.GetCurrentLocationUseCase
import com.albertomedina.apark.domain.usecase.GetLastVehicleLocationUseCase
import com.albertomedina.apark.domain.usecase.GetUserUseCase
import com.albertomedina.apark.domain.usecase.GetVehicleListUseCase
import com.albertomedina.apark.domain.usecase.RemoveDefaultPlaceUseCase
import com.albertomedina.apark.domain.usecase.SetDefaultPlaceUseCase
import com.albertomedina.apark.domain.usecase.SetRegulatedUntilUseCase
import com.albertomedina.apark.domain.repository.ParkingReminderStore
import com.albertomedina.apark.domain.usecase.JoinVehicleWithCodeUseCase
import com.albertomedina.apark.domain.usecase.LocateUserUseCase
import com.albertomedina.apark.domain.usecase.LoginAppleUseCase
import com.albertomedina.apark.domain.usecase.LinkAppleUseCase
import com.albertomedina.apark.domain.usecase.LoginGoogleUseCase
import com.albertomedina.apark.domain.usecase.LoginUseCase
import com.albertomedina.apark.domain.usecase.RegisterUseCase
import com.albertomedina.apark.domain.usecase.SetVehicleOrderUseCase
import com.albertomedina.apark.domain.usecase.RemoveUserFromVehicleUseCase
import com.albertomedina.apark.domain.usecase.GetVehicleMembersUseCase
import com.albertomedina.apark.presentation.report.ReportMemberViewModel
import com.albertomedina.apark.presentation.terms.TermsViewModel
import com.albertomedina.apark.domain.usecase.AcceptTermsUseCase
import com.albertomedina.apark.domain.usecase.CheckTermsUseCase
import com.albertomedina.apark.domain.usecase.ReportMemberUseCase
import com.albertomedina.apark.domain.usecase.RemoveVehicleMemberUseCase
import com.albertomedina.apark.domain.usecase.TransferVehicleOwnershipUseCase
import com.albertomedina.apark.domain.usecase.SignOutUseCase
import com.albertomedina.apark.data.repository.FirestoreNotificationRepository
import com.albertomedina.apark.domain.notifications.NotificationRepository
import com.albertomedina.apark.domain.usecase.ObserveNotificationSettingsUseCase
import com.albertomedina.apark.domain.usecase.RegisterDeviceUseCase
import com.albertomedina.apark.domain.usecase.SetNotificationEnabledUseCase
import com.albertomedina.apark.domain.usecase.SetVehicleMutedUseCase
import com.albertomedina.apark.domain.usecase.UnregisterDeviceUseCase
import com.albertomedina.apark.domain.usecase.SyncUserProfileUseCase
import com.albertomedina.apark.domain.usecase.UpdateUserNameUseCase
import com.albertomedina.apark.domain.usecase.UpdateVehicleLocationUseCase
import com.albertomedina.apark.domain.usecase.UpdateVehicleUseCase
import com.albertomedina.apark.domain.usecase.GetVehicleCatalogUseCase
import com.albertomedina.apark.presentation.auth.login.LoginViewModel
import com.albertomedina.apark.presentation.auth.register.RegisterViewModel
import com.albertomedina.apark.presentation.auth.social.SocialLoginViewModel
import com.albertomedina.apark.presentation.auth.resetPassword.ResetPassWordViewmodel
import com.albertomedina.apark.presentation.auth.verification.EmailVerificationViewModel
import com.albertomedina.apark.presentation.addvehicle.AddVehicleViewModel
import com.albertomedina.apark.presentation.home.HomeViewModel
import com.albertomedina.apark.presentation.home.MapSelection
import com.albertomedina.apark.presentation.account.AccountViewModel
import com.albertomedina.apark.presentation.account.ChangeEmailViewModel
import com.albertomedina.apark.presentation.account.ChangePasswordViewModel
import com.albertomedina.apark.presentation.account.DeleteAccountViewModel
import com.albertomedina.apark.presentation.navigation.SessionViewModel
import com.albertomedina.apark.presentation.notifications.NotificationSettingsViewModel
import com.albertomedina.apark.presentation.navigation.PendingCountViewModel
import com.albertomedina.apark.presentation.regulated.ParkingRemindersViewModel
import com.albertomedina.apark.presentation.regulated.RegulatedParkingViewModel
import com.albertomedina.apark.presentation.defaultplace.DefaultPlaceViewModel
import com.albertomedina.apark.presentation.splash.SplashViewModel
import com.albertomedina.apark.presentation.welcome.WelcomeViewModel
import com.albertomedina.apark.presentation.vehicles.VehiclesViewModel
import com.albertomedina.apark.presentation.vehicledetail.VehicleDetailViewModel
import com.albertomedina.apark.presentation.incidents.IncidentsViewModel
import com.albertomedina.apark.presentation.reminders.RemindersViewModel
import com.albertomedina.apark.presentation.maintenance.MaintenanceViewModel
import com.albertomedina.apark.presentation.editvehicle.EditVehicleViewModel
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.app
import dev.gitlive.firebase.auth.FirebaseAuth
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.firestore
import dev.gitlive.firebase.functions.FirebaseFunctions
import dev.gitlive.firebase.functions.functions
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

val sharedModule = module {

    // Development and production are separate Firebase projects, each with a single `(default)`
    // database, so which one the app talks to is decided by the `google-services.json` /
    // `GoogleService-Info.plist` of the build variant — not by anything at runtime.
    // `useEmulator` hay que llamarlo ANTES del primer uso del SDK —cambiarle los ajustes en
    // caliente lanza—, y este es el único sitio donde se construyen: Koin los crea perezosamente,
    // justo antes de que alguien los pida. Con `emulatorHost` a null, que es lo normal, esto es
    // exactamente lo que había.
    single<FirebaseFirestore> {
        Firebase.firestore.apply {
            emulatorHost?.let { useEmulator(it, EmulatorPorts.FIRESTORE) }
        }
    }
    single<FirebaseAuth> {
        Firebase.auth.apply {
            emulatorHost?.let { useEmulator(it, EmulatorPorts.AUTH) }
        }
    }

    // The region is not optional: the callables are deployed in europe-west4, and without this
    // the SDK would call us-central1 and fail.
    single<FirebaseFunctions> {
        Firebase.functions(region = "europe-west4").apply {
            emulatorHost?.let { useEmulator(it, EmulatorPorts.FUNCTIONS) }
        }
    }

    single<CrashReporter> { FirebaseCrashReporter() }

    // Un único DataStore por proceso: abrir dos sobre el mismo fichero lanza en tiempo de ejecución.
    single { createSettingsDataStore() }
    single<SettingsRepository> { DataStoreSettingsRepository(dataStore = get()) }
    single<ParkingReminderStore> { DataStoreParkingReminderStore(dataStore = get()) }
    // Uno para toda la app: guarda el vehículo que se ve en el mapa entre pestaña y pestaña (spec 036).
    single { MapSelection() }

    single<VehicleRepository> { FirestoreVehicleRepository(firestore = get()) }
    single<UserRepository> { FirestoreUserRepository(firestore = get()) }
    single<IncidentRepository> { FirestoreIncidentRepository(firestore = get()) }
    single<ReminderRepository> { FirestoreReminderRepository(firestore = get()) }
    single<MaintenanceRepository> { FirestoreMaintenanceRepository(firestore = get()) }

    single<AuthRepository> { FirebaseAuthRepository(firebaseAuth = get()) }
    single<InviteRepository> { FirebaseInviteRepository(functions = get()) }
    single<AccountRepository> { FirebaseAccountRepository(functions = get()) }
    single<MemberRepository> { FirebaseMemberRepository(functions = get()) }
    single<CatalogRepository> { ResourceCatalogRepository() }

    single<LocationRepository> {
        LocationRepositoryImpl(
        locationSource = get()
    ) }

    // =============================
    // USE CASES (Factories)
    // =============================

    factory { GetVehicleListUseCase(repository = get()) }
    factory { CreateVehicleUseCase(repository = get()) }
    factory { DeleteVehicleUseCase(repository = get()) }
    factory { SetVehicleOrderUseCase(repository = get()) }
    factory { CreateVehicleInviteUseCase(repository = get()) }
    factory { JoinVehicleWithCodeUseCase(repository = get()) }
    factory { UpdateVehicleUseCase(repository = get()) }
    factory { GetVehicleCatalogUseCase(repository = get()) }
    factory { RemoveUserFromVehicleUseCase(repository = get()) }
    factory { RemoveVehicleMemberUseCase(vehicleRepository = get()) }
    factory { TransferVehicleOwnershipUseCase(vehicleRepository = get()) }
    factory { SetDefaultPlaceUseCase(repository = get()) }
    factory { SetRegulatedUntilUseCase(authRepository = get(), repository = get()) }
    factory { RemoveDefaultPlaceUseCase(repository = get()) }
    factory { GetVehicleMembersUseCase(memberRepository = get()) }
    factory { ReportMemberUseCase(memberRepository = get()) }
    factory { GetLastVehicleLocationUseCase(repository = get()) }
    factory { UpdateVehicleLocationUseCase(
        vehicleRepository = get(),
        locationRepository = get(),
        authRepository = get(),
        userRepository = get()
        )
    }

    // Auth
    factory { LoginUseCase(authRepository = get()) }
    factory { RegisterUseCase(authRepository = get()) }
    factory { LoginGoogleUseCase(authRepository = get()) }
    factory { LoginAppleUseCase(authRepository = get()) }
    factory { SignOutUseCase(authRepository = get(), unregisterDevice = get()) }

    // Notificaciones (spec 033)
    single<NotificationRepository> { FirestoreNotificationRepository(firestore = get()) }
    factory { ObserveNotificationSettingsUseCase(authRepository = get(), repository = get()) }
    factory { SetNotificationEnabledUseCase(authRepository = get(), repository = get()) }
    factory { SetVehicleMutedUseCase(authRepository = get(), repository = get()) }
    factory { RegisterDeviceUseCase(repository = get(), push = get(), settings = get()) }
    factory { UnregisterDeviceUseCase(repository = get(), settings = get()) }

    // User
    factory { GetUserUseCase(repository = get()) }
    factory { UpdateUserNameUseCase(authRepository = get(), userRepository = get()) }
    factory { CheckTermsUseCase(userRepository = get(), settingsRepository = get()) }
    factory { AcceptTermsUseCase(userRepository = get(), settingsRepository = get()) }
    factory { SyncUserProfileUseCase(authRepository = get(), userRepository = get()) }
    factory { ChangeEmailUseCase(authRepository = get()) }
    factory { ChangePasswordUseCase(authRepository = get()) }
    factory { GetAccountDeletionImpactUseCase(authRepository = get(), getVehicleListUseCase = get()) }
    factory { DeleteAccountUseCase(authRepository = get(), accountRepository = get(), appleAuth = get()) }
    factory { LinkAppleUseCase(appleAuth = get(), authRepository = get()) }

    // Location
    factory { GetCurrentLocationUseCase(repository = get()) }
    factory { LocateUserUseCase(repository = get()) }
    factory { ObserveIncidentsUseCase(repository = get()) }
    factory { ObserveOpenIncidentsUseCase(repository = get()) }
    factory { ReportIncidentUseCase(repository = get()) }
    factory { ResolveIncidentUseCase(repository = get()) }
    factory { ReopenIncidentUseCase(repository = get()) }
    factory { DeleteIncidentUseCase(repository = get()) }
    // Vencimientos (spec 025)
    factory { ObserveRemindersUseCase(repository = get()) }
    factory { ObserveVehicleRemindersUseCase(repository = get()) }
    factory { SaveReminderUseCase(repository = get()) }
    factory { CompleteReminderUseCase(repository = get()) }
    factory { DeleteReminderUseCase(repository = get()) }
    factory { ObserveMaintenanceUseCase(repository = get()) }
    factory { SaveMaintenanceUseCase(repository = get()) }
    factory { DeleteMaintenanceUseCase(repository = get()) }
    factory { RestoreMaintenanceUseCase(repository = get()) }

    viewModel { SplashViewModel(authRepository = get(), settingsRepository = get()) }
    viewModel { WelcomeViewModel(settingsRepository = get()) }

    viewModel {
        VehiclesViewModel(
            authRepository = get(),
            getVehicleListUseCase = get(),
            setVehicleOrderUseCase = get(),
            observeOpenIncidents = get(),
            observeVehicleReminders = get(),
            crashReporter = get()
        )
    }

    viewModel {
        AccountViewModel(
            authRepository = get(),
            getUserUseCase = get(),
            updateUserNameUseCase = get(),
            syncUserProfileUseCase = get(),
            signOutUseCase = get(),
            settingsRepository = get(),
            appleAuth = get(),
            linkAppleUseCase = get(),
            crashReporter = get()
        )
    }

    viewModel {
        ChangeEmailViewModel(
            authRepository = get(),
            changeEmailUseCase = get(),
            crashReporter = get()
        )
    }

    viewModel {
        ChangePasswordViewModel(
            changePasswordUseCase = get(),
            crashReporter = get()
        )
    }

    viewModel {
        DeleteAccountViewModel(
            authRepository = get(),
            getAccountDeletionImpactUseCase = get(),
            deleteAccountUseCase = get(),
            signOutUseCase = get(),
            appleAuth = get(),
            crashReporter = get()
        )
    }

    viewModel {
        NotificationSettingsViewModel(
            observeSettings = get(),
            setEnabled = get(),
            setMuted = get(),
            settingsRepository = get(),
            push = get()
        )
    }

    viewModel {
        SessionViewModel(
            authRepository = get(),
            syncUserProfileUseCase = get(),
            registerDeviceUseCase = get(),
            push = get()
        )
    }

    viewModel {
        DefaultPlaceViewModel(
            authRepository = get(),
            getVehicleListUseCase = get(),
            locateUserUseCase = get(),
            setDefaultPlaceUseCase = get(),
            removeDefaultPlaceUseCase = get(),
            crashReporter = get()
        )
    }

    viewModel {
        TermsViewModel(
            authRepository = get(),
            checkTerms = get(),
            acceptTerms = get(),
            signOutUseCase = get(),
            crashReporter = get()
        )
    }

    viewModel { ReportMemberViewModel(reportMember = get(), crashReporter = get()) }

    viewModel {
        RegulatedParkingViewModel(setRegulatedUntil = get(), store = get(), reminders = get())
    }

    viewModel {
        ParkingRemindersViewModel(
            authRepository = get(),
            getVehicleListUseCase = get(),
            store = get(),
            reminders = get(),
            crashReporter = get()
        )
    }

    viewModel {
        PendingCountViewModel(
            authRepository = get(),
            getVehicleListUseCase = get(),
            observeOpenIncidents = get(),
            observeVehicleReminders = get(),
            crashReporter = get()
        )
    }

    viewModel {
        LoginViewModel(
            loginUseCase = get(),
            crashReporter = get()
        )
    }

    viewModel {
        SocialLoginViewModel(
            loginGoogleUseCase = get(),
            loginAppleUseCase = get(),
            userRepository = get(),
            appleAuth = get(),
            crashReporter = get()
        )
    }

    viewModel {
        RegisterViewModel(
            registerUseCase = get(),
            crashReporter = get()
        )
    }

    viewModel {
        EmailVerificationViewModel(
            authRepository = get(),
            userRepository = get()
        )
    }

    viewModel {
        ResetPassWordViewmodel(
            authRepository = get()
        )
    }

    viewModel {
        HomeViewModel(
            authRepository = get(),
            updateVehicleLocationUseCase = get(),
            getVehicleListUseCase = get(),
            locateUserUseCase = get(),
            observeOpenIncidents = get(),
            observeVehicleReminders = get(),
            settings = get(),
            mapSelection = get(),
            crashReporter = get()
        )
    }

    viewModel {
        AddVehicleViewModel(
            createVehicleUseCase = get(),
            joinVehicleWithCodeUseCase = get(),
            getVehicleCatalogUseCase = get(),
            authRepository = get()
        )
    }

    viewModel {
        EditVehicleViewModel(
            authRepository = get(),
            getVehicleListUseCase = get(),
            updateVehicleUseCase = get(),
            getVehicleCatalogUseCase = get(),
            crashReporter = get()
        )
    }

    viewModel {
        VehicleDetailViewModel(
            authRepository = get(),
            getVehicleListUseCase = get(),
            getVehicleMembersUseCase = get(),
            createVehicleInviteUseCase = get(),
            removeVehicleMemberUseCase = get(),
            transferVehicleOwnershipUseCase = get(),
            deleteVehicleUseCase = get(),
            removeUserFromVehicleUseCase = get(),
            crashReporter = get()
        )
    }

    viewModel {
        IncidentsViewModel(
            authRepository = get(),
            observeIncidents = get(),
            reportIncident = get(),
            resolveIncident = get(),
            reopenIncident = get(),
            deleteIncident = get(),
            crashReporter = get()
        )
    }

    viewModel {
        MaintenanceViewModel(
            authRepository = get(),
            observeMaintenance = get(),
            saveMaintenance = get(),
            deleteMaintenance = get(),
            restoreMaintenance = get(),
            crashReporter = get()
        )
    }

    viewModel {
        RemindersViewModel(
            authRepository = get(),
            observeReminders = get(),
            saveReminder = get(),
            completeReminder = get(),
            deleteReminder = get(),
            crashReporter = get()
        )
    }
}

fun initKoin(appDeclaration: KoinAppDeclaration = {}) = startKoin {
    appDeclaration()
    modules(sharedModule)
}
