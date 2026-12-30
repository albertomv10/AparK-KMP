import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult

// Las credenciales de firma se leen de fuera del repositorio: primero de `local.properties`, que
// esta gitignorado, y si no de variables de entorno, que es como las recibe CI. Nunca se commitean.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun signingSecret(name: String): String? =
    (localProperties.getProperty(name) ?: System.getenv(name))?.takeIf { it.isNotBlank() }

val releaseStoreFile = signingSecret("RELEASE_STORE_FILE")?.let(::file)?.takeIf { it.exists() }
val releaseStorePassword = signingSecret("RELEASE_STORE_PASSWORD")
val releaseKeyAlias = signingSecret("RELEASE_KEY_ALIAS")
val releaseKeyPassword = signingSecret("RELEASE_KEY_PASSWORD")

// Si no hay credenciales, la build de release no se firma en lugar de fallar: compilar el proyecto
// tiene que seguir funcionando en cualquier maquina, incluida la de alguien que solo quiere ver si
// arranca. Pero una configuracion *a medias* casi siempre es un descuido, y ahi si conviene gritar.
val releaseSigningReady = releaseStoreFile != null && releaseStorePassword != null &&
        releaseKeyAlias != null && releaseKeyPassword != null

if (!releaseSigningReady && signingSecret("RELEASE_STORE_FILE") != null) {
    logger.warn(
        "AVISO: hay credenciales de firma a medias, asi que la build de release saldra SIN FIRMAR. " +
            "Revisa RELEASE_STORE_FILE (y que el fichero exista), RELEASE_STORE_PASSWORD, " +
            "RELEASE_KEY_ALIAS y RELEASE_KEY_PASSWORD."
    )
}

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.gms.google.services)
    alias(libs.plugins.firebaseCrashlytics)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.secretsGradlePlugin)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
    
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true

            linkerOpts.add("-lsqlite3")
            binaryOption("bundleId", "com.albertomedina.apark.shared")
        }
    }
    
    sourceSets {
        androidMain.dependencies {
            implementation(compose.preview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.splash.screen)
            implementation(libs.play.services.location)
            implementation(libs.kotlinx.coroutines.play.services)

            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.appcheck.playintegrity)
            implementation(libs.firebase.messaging)

            implementation(libs.koin.android)
            implementation(libs.androidx.credentials)
            implementation(libs.androidx.credentials.play.services.auth)
            implementation(libs.googleid)

            implementation(libs.maps.compose)
            implementation(libs.maps.compose.utils)

        }
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            // Common BackHandler (androidx.compose.ui.backhandler); not pulled in by compose.ui
            implementation("org.jetbrains.compose.ui:ui-backhandler:${libs.versions.composeMultiplatform.get()}")
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            
            implementation(compose.materialIconsExtended)

            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)

            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            // Navigation 3 (KMP)
            implementation(libs.jetbrains.navigation3.ui)
            implementation(libs.androidx.lifecycle.viewmodelNavigation3)

            implementation(libs.firebase.auth)
            implementation(libs.firebase.firestore)
            implementation(libs.firebase.functions)
            implementation(libs.firebase.crashlytics)

            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)
            implementation(libs.androidx.datastore.preferences.core)

            implementation(libs.reorderable)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

android {
    namespace = "com.albertomedina.apark"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.albertomedina.apark"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = libs.versions.app.version.code.get().toInt()
        versionName = libs.versions.app.version.name.get()
    }
    signingConfigs {
        if (releaseSigningReady) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        release {
            manifestPlaceholders["usesCleartextTraffic"] = "false"
            // Nulo cuando no hay credenciales: AGP marca la salida como `-unsigned`, que es una
            // senal mucho mas clara que un artefacto firmado con la clave de depuracion.
            signingConfig = if (releaseSigningReady) signingConfigs.getByName("release") else null
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"

            // La dirección de los emuladores de Firebase, de `local.properties` o del entorno.
            // Se declara SOLO aquí: en release el campo ni se genera, así que el código que lo
            // lee no compila para esa variante y no hay despiste posible. Vacío = sin emuladores,
            // que es lo normal. Ver `di/EmulatorConfig.kt` y `docs/FIREBASE.md`.
            val emulatorHost = signingSecret("APARK_EMULATOR_HOST")
            buildConfigField("String", "EMULATOR_HOST", "\"${emulatorHost ?: ""}\"")

            // Los emuladores hablan HTTP, y Android lo bloquea desde la 9: sin esto, el de Auth
            // fallaba con «Cleartext HTTP traffic to 10.0.2.2 not permitted». Se permite solo en
            // esta variante y solo si apunta a los emuladores; la debug de siempre, contra
            // `apark-dev`, sigue sin HTTP, igual que la release.
            manifestPlaceholders["usesCleartextTraffic"] = (emulatorHost != null).toString()
        }
    }
    buildFeatures {
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// El plugin de secrets copia **todas** las claves de `local.properties` a `BuildConfig`, de todas
// las variantes. Eso metía la contraseña del almacén de firma, su contraseña de clave y su ruta en
// el APK: en release las borraba R8 por no leerlas nadie —protección prestada, a un `keep` de
// distancia—, pero **el APK de debug las llevaba en claro**.
//
// Aquí solo tiene que viajar `MAPS_API_KEY`, que el manifiesto necesita como marcador. Lo demás se
// lee desde Gradle con `signingSecret()`, que no pasa por `BuildConfig`, o se declara a mano para
// una sola variante, como `EMULATOR_HOST`.
secrets {
    ignoreList.add("RELEASE_.*")
    ignoreList.add("APARK_.*")
    ignoreList.add("sdk\\.dir")
}

dependencies {

    debugImplementation(compose.uiTooling)

    // El proveedor de depuración de App Check solo entra en las builds de debug: acepta un token
    // que se registra a mano, así que en release no debe existir ni como dependencia. Va aquí y no
    // en el source set de KMP porque `debugImplementation` es una configuración de AGP.
    debugImplementation(project.dependencies.platform(libs.firebase.bom))
    debugImplementation(libs.firebase.appcheck.debug)
}

/**
 * Falla si la app lleva una librería que la pantalla de licencias no nombra (spec 034). Compara los grupos de
 * Maven de la release de Android y del framework de iOS, y los paquetes de Swift, con
 * `files/licenses/licenses.json`; un grupo que acaba en `.*` cubre también los que cuelgan de él.
 */
abstract class CheckLicensesTask : DefaultTask() {
    @get:Input
    abstract val mavenGroups: SetProperty<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val licenses: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val swiftPackages: RegularFileProperty

    @TaskAction
    fun check() {
        val json = groovy.json.JsonSlurper().parse(licenses.get().asFile) as Map<*, *>
        val projects = (json["projects"] as List<*>).map { it as Map<*, *> }
        fun all(field: String) = projects.flatMap { (it[field] as? List<*>).orEmpty().map(Any?::toString) }

        val patterns = all("groups")
        val missingGroups = mavenGroups.get().filterNot { group ->
            patterns.any { if (it.endsWith(".*")) group == it.dropLast(2) || group.startsWith(it.dropLast(1)) else group == it }
        }
        val pins = (groovy.json.JsonSlurper().parse(swiftPackages.get().asFile) as Map<*, *>)["pins"] as List<*>
        val knownSwift = all("swift") + (json["swiftNotShipped"] as List<*>).map(Any?::toString)
        val missingSwift = pins.map { (it as Map<*, *>)["identity"].toString() } - knownSwift.toSet()

        val folder = licenses.get().asFile.parentFile
        val declared = json["licenses"] as Map<*, *>
        val broken = projects.map { it["license"] }.toSet() - declared.keys
        val noFile = declared.values.mapNotNull { (it as Map<*, *>)["file"] as String? }.filterNot { folder.resolve(it).exists() }

        val problems = missingGroups.sorted().map { "grupo de Maven sin licencia: $it" } +
            missingSwift.sorted().map { "paquete de Swift sin licencia: $it" } +
            broken.map { "licencia que no existe: $it" } + noFile.map { "falta el texto: $it" }
        if (problems.isNotEmpty()) {
            throw GradleException("Revisa ${licenses.get().asFile.name}:\n" + problems.joinToString("\n") { "  - $it" })
        }
    }
}

tasks.register<CheckLicensesTask>("checkLicenses") {
    group = "verification"
    description = "Comprueba que la pantalla de licencias nombra todas las librerías de la app."
    listOf("releaseRuntimeClasspath", "iosArm64CompileKlibraries").forEach { name ->
        val root = configurations.named(name).flatMap { it.incoming.resolutionResult.rootComponent }
        mavenGroups.addAll(root.map { component ->
            val seen = mutableSetOf<ResolvedComponentResult>()
            val pending = ArrayDeque(listOf(component))
            while (pending.isNotEmpty()) {
                val next = pending.removeFirst()
                if (seen.add(next)) next.dependencies.filterIsInstance<ResolvedDependencyResult>().forEach { pending += it.selected }
            }
            seen.mapNotNull { (it.id as? ModuleComponentIdentifier)?.group }
        })
    }
    licenses = layout.projectDirectory.file("src/commonMain/composeResources/files/licenses/licenses.json")
    swiftPackages = rootProject.layout.projectDirectory
        .file("iosApp/iosApp.xcodeproj/project.xcworkspace/xcshareddata/swiftpm/Package.resolved")
}
