package com.albertomedina.apark.presentation.components

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIImage
import kotlin.math.ceil

/** La imagen de un pin para el `GMSMarker`, y su ancla vertical (la punta). */
class PinImage(val image: UIImage, val anchorY: Double)

/**
 * El pin del rediseño como imagen para el SDK de iOS (spec 031): se dibuja con el mismo
 * `drawVehiclePin` que el marcador de Android, sobre un `ImageBitmap`, y se convierte a PNG. Así los
 * dos son el mismo dibujo, no dos que se parecen. [scale] es la de la pantalla: el `UIImage` la lleva
 * dentro y el SDK lo pinta a su tamaño en puntos.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun VehiclePinPainter.renderImage(spec: VehiclePinSpec, scale: Float): PinImage {
    val density = Density(scale)
    val geometry = geometry(spec, density)
    val width = ceil(geometry.size.width).toInt()
    val height = ceil(geometry.size.height).toInt()
    val bitmap = ImageBitmap(width, height)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap), Size(width.toFloat(), height.toFloat())) {
        with(this@renderImage) { draw(spec, geometry) }
    }
    val png = Image.makeFromBitmap(bitmap.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes
    val data = png.usePinned { NSData.create(bytes = it.addressOf(0), length = png.size.toULong()) }
    return PinImage(UIImage.imageWithData(data, scale.toDouble())!!, anchorY = geometry.anchor.y.toDouble())
}
