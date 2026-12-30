package com.albertomedina.apark.data.settings

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

/**
 * Una carpeta propia dentro de *Application Support*, que se conserva entre actualizaciones y **queda
 * fuera de las copias de iCloud y del Mac** (spec 034): aquí va el identificador de la instalación, y dos
 * iPhone con el mismo comparten su documento en `devices`, así que uno deja de recibir avisos.
 *
 * Se excluye la carpeta y no el fichero porque DataStore escribe en uno temporal y lo renombra: la marca,
 * puesta en el fichero, se perdería con cada cambio.
 */
@OptIn(ExperimentalForeignApi::class)
actual fun settingsDirectory(): String {
    val files = NSFileManager.defaultManager
    val url = requireNotNull(directory(NSApplicationSupportDirectory).URLByAppendingPathComponent("settings", isDirectory = true))
    val path = requireNotNull(url.path) { "La carpeta de los ajustes no tiene ruta" }
    files.createDirectoryAtURL(url, withIntermediateDirectories = true, attributes = null, error = null)
    url.setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)

    // Hasta la 2.2.0 el fichero estaba en Documentos: se trae una vez, para no perder el tema ni volver a
    // enseñar la bienvenida.
    val current = "$path/$SETTINGS_FILE"
    val previous = "${directory(NSDocumentDirectory).path}/$SETTINGS_FILE"
    if (!files.fileExistsAtPath(current) && files.fileExistsAtPath(previous)) {
        files.moveItemAtPath(previous, toPath = current, error = null)
    }
    return path
}

@OptIn(ExperimentalForeignApi::class)
private fun directory(kind: NSSearchPathDirectory): NSURL =
    NSFileManager.defaultManager.URLForDirectory(
        directory = kind,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null
    ) ?: error("iOS no devolvió la carpeta $kind")
