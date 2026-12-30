package com.albertomedina.apark.presentation.licenses

import apark.composeapp.generated.resources.Res
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.ExperimentalResourceApi

/** Una licencia: su texto va dentro de la app ([file]) o, si son unas condiciones de Google, en su web ([url]). */
@Serializable
data class License(val name: String, val file: String? = null, val url: String? = null)

/** Un proyecto que la app usa, con la licencia que le toca y a quién hay que nombrar. */
@Serializable
data class LicensedProject(val name: String, val license: String, val copyright: String = "")

/**
 * Lo que hay en `files/licenses/licenses.json` (spec 034). Se escribe a mano, agrupado por proyecto: una
 * entrada por librería serían casi 400 filas iguales. `./gradlew checkLicenses` falla si entra una que
 * ningún proyecto cubre, por su grupo de Maven o por su paquete de Swift.
 */
@Serializable
data class Licenses(val licenses: Map<String, License>, val projects: List<LicensedProject>) {
    fun licenseOf(project: LicensedProject): License? = licenses[project.license]
}

private val licensesJson = Json { ignoreUnknownKeys = true }

fun parseLicenses(json: String): Licenses = licensesJson.decodeFromString(json)

@OptIn(ExperimentalResourceApi::class)
suspend fun loadLicenses(): Licenses {
    val all = parseLicenses(Res.readBytes("files/licenses/licenses.json").decodeToString())
    // Android no lleva el SDK de mapas de iOS, y su texto solo lo tiene ese SDK.
    if (googleMapsNotices() != null) return all
    return all.copy(projects = all.projects.filterNot { it.license == GOOGLE_MAPS_IOS_LICENSE })
}

@OptIn(ExperimentalResourceApi::class)
suspend fun loadLicenseText(file: String): String = Res.readBytes("files/licenses/$file").decodeToString()

/** El código de la licencia de Google Maps para iOS, cuyo texto lo da su SDK y no un fichero nuestro. */
const val GOOGLE_MAPS_IOS_LICENSE = "google-maps-ios"

/**
 * Los avisos que el SDK de Google Maps obliga a enseñar en iOS (`GMSServices.openSourceLicenseInfo`).
 * `null` en Android, que no lleva ese SDK.
 */
expect fun googleMapsNotices(): String?
