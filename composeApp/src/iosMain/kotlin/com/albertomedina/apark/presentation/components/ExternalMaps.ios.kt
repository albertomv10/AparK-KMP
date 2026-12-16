package com.albertomedina.apark.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.cancel
import apark.composeapp.generated.resources.maps_apple
import apark.composeapp.generated.resources.maps_open_with
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import org.jetbrains.compose.resources.stringResource
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSURL
import platform.UIKit.UIAlertAction
import platform.UIKit.UIAlertActionStyleCancel
import platform.UIKit.UIAlertActionStyleDefault
import platform.UIKit.UIAlertController
import platform.UIKit.UIAlertControllerStyleActionSheet
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

/** Una app de mapas que se puede ofrecer: su nombre y el enlace que la abre en el vehículo. */
private class MapApp(val name: String, val url: String)

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberOpenInMaps(): (location: GeoPoint, label: String) -> Unit {
    val title = stringResource(Res.string.maps_open_with)
    val appleMaps = stringResource(Res.string.maps_apple)
    val cancel = stringResource(Res.string.cancel)
    return remember(title, appleMaps, cancel) {
        { location, label ->
            // `canOpenURL` solo responde por los esquemas declarados en `LSApplicationQueriesSchemes`
            // (Info.plist); para cualquier otro dice que no, esté la app o no.
            val apps = buildList {
                add(MapApp(appleMaps, appleMapsUrl(location, label)))
                if (canOpen("comgooglemaps://")) add(MapApp("Google Maps", googleMapsAppUrl(location)))
                if (canOpen("waze://")) add(MapApp("Waze", wazeUrl(location)))
            }
            if (apps.size == 1) open(apps.single().url) else presentChooser(title, cancel, apps)
        }
    }
}

private fun canOpen(url: String): Boolean =
    NSURL.URLWithString(url)?.let { UIApplication.sharedApplication.canOpenURL(it) } ?: false

private fun open(url: String) {
    val nsUrl = NSURL.URLWithString(url) ?: return
    UIApplication.sharedApplication.openURL(nsUrl, options = emptyMap<Any?, Any?>(), completionHandler = null)
}

@OptIn(ExperimentalForeignApi::class)
private fun presentChooser(title: String, cancel: String, apps: List<MapApp>) {
    val top = topViewController() ?: return open(apps.first().url)
    val sheet = UIAlertController.alertControllerWithTitle(title, message = null, preferredStyle = UIAlertControllerStyleActionSheet)
    apps.forEach { app ->
        sheet.addAction(UIAlertAction.actionWithTitle(app.name, style = UIAlertActionStyleDefault) { _ -> open(app.url) })
    }
    sheet.addAction(UIAlertAction.actionWithTitle(cancel, style = UIAlertActionStyleCancel, handler = null))
    // En iPad una hoja de acciones es un popover y necesita de dónde salir, o la app se cierra: del
    // centro de la pantalla, sin flecha.
    sheet.popoverPresentationController?.let { popover ->
        val view = top.view
        popover.sourceView = view
        view.bounds.useContents { popover.sourceRect = CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0) }
        popover.permittedArrowDirections = 0u
    }
    top.presentViewController(sheet, animated = true, completion = null)
}

/** El que está delante: la raíz de la ventana, o lo último que se presentó sobre ella. */
private fun topViewController(): UIViewController? {
    var controller = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (controller?.presentedViewController != null) controller = controller.presentedViewController
    return controller
}
