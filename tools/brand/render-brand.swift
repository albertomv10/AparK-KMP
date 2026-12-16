// Genera las imágenes de la marca de AparK (spec 031) desde una sola geometría: la de `drawAparkMark`
// en `AparkIdentity.kt`. Sin dependencias: CoreGraphics y AppKit, que vienen con macOS.
//
//   swift tools/brand/render-brand.swift
//
// desde la raíz del repositorio. Escribe:
// - Android, para la API 24 y 25 (las que no tienen icono adaptable): `mipmap-*/ic_launcher.png` y
//   `ic_launcher_round.png`. El adaptable es vectorial y no sale de aquí.
// - iOS: el icono de la App Store (a sangre: iOS recorta las esquinas) y el `AdaptiveLogo` de la
//   pantalla de arranque.
// - `tools/brand/apark-mark.svg`, el isotipo como referencia.
//
// Los vectores de Android (`splash_logo.xml`, `ic_launcher_foreground.xml`) llevan los mismos números;
// si cambia la geometría de aquí, hay que cambiarlos también.

import CoreGraphics
import Foundation
import ImageIO
import UniformTypeIdentifiers

// En sRGB explícito: con el espacio del dispositivo, en una pantalla de gama amplia, el azul salía más
// claro que #1D5BFF.
let srgb = CGColorSpace(name: CGColorSpace.sRGB)!
let blue = CGColor(srgbRed: 0x1D / 255.0, green: 0x5B / 255.0, blue: 0xFF / 255.0, alpha: 1)
let white = CGColor(srgbRed: 1, green: 1, blue: 1, alpha: 1)

/// El fondo del isotipo: el cuadrado redondeado, un cuadrado a sangre o un círculo.
enum Background { case rounded, square, circle, none }

/// El filete y la K de un isotipo de lado `s` con su esquina en (`x`, `y`). `fileteRadius` es la
/// fracción de la caja interior con la que se redondea el filete: 0,25 en el isotipo; menos en el
/// icono de iOS, para que siga la curva de la máscara del sistema.
func drawMark(_ ctx: CGContext, x: CGFloat, y: CGFloat, s: CGFloat, background: Background, fileteRadius: CGFloat = 0.25) {
    switch background {
    case .rounded:
        ctx.addPath(CGPath(roundedRect: CGRect(x: x, y: y, width: s, height: s),
                           cornerWidth: s * 0.2875, cornerHeight: s * 0.2875, transform: nil))
        ctx.setFillColor(blue); ctx.fillPath()
    case .square:
        ctx.setFillColor(blue); ctx.fill(CGRect(x: x, y: y, width: s, height: s))
    case .circle:
        ctx.setFillColor(blue); ctx.fillEllipse(in: CGRect(x: x, y: y, width: s, height: s))
    case .none:
        break
    }
    let inset = s * 0.065, stroke = s * 0.034, inner = s - 2 * inset
    let radius = inner * fileteRadius - stroke / 2
    ctx.addPath(CGPath(roundedRect: CGRect(x: x + inset + stroke / 2, y: y + inset + stroke / 2,
                                           width: inner - stroke, height: inner - stroke),
                       cornerWidth: radius, cornerHeight: radius, transform: nil))
    ctx.setStrokeColor(white); ctx.setLineWidth(stroke); ctx.strokePath()

    let kw = s * 0.348, kh = kw * 62 / 44, kx = x + (s - kw) / 2, ky = y + (s - kh) / 2, unit = kw / 44
    func p(_ px: CGFloat, _ py: CGFloat) -> CGPoint { CGPoint(x: kx + px * unit, y: ky + py * unit) }
    ctx.setLineWidth(14 * unit); ctx.setLineCap(.round)
    for (a, b) in [(p(7, 7), p(7, 55)), (p(7, 38), p(37, 7)), (p(19, 27), p(37, 55))] {
        ctx.move(to: a); ctx.addLine(to: b)
    }
    ctx.strokePath()
}

/// Un PNG de `px` × `px` en `path`, con `draw` sobre un contexto con el origen arriba a la izquierda.
/// Con `opaque`, sin canal alfa: el icono de la App Store no puede llevarlo, aunque no tenga
/// transparencias (App Store Connect lo rechaza, ITMS-90717).
func png(_ path: String, _ px: Int, opaque: Bool = false, _ draw: (CGContext, CGFloat) -> Void) {
    let alpha = opaque ? CGImageAlphaInfo.noneSkipLast : CGImageAlphaInfo.premultipliedLast
    let ctx = CGContext(data: nil, width: px, height: px, bitsPerComponent: 8, bytesPerRow: 0, space: srgb,
                        bitmapInfo: alpha.rawValue)!
    ctx.translateBy(x: 0, y: CGFloat(px)); ctx.scaleBy(x: 1, y: -1)
    draw(ctx, CGFloat(px))
    let url = URL(fileURLWithPath: path)
    try! FileManager.default.createDirectory(at: url.deletingLastPathComponent(), withIntermediateDirectories: true)
    let dest = CGImageDestinationCreateWithURL(url as CFURL, UTType.png.identifier as CFString, 1, nil)!
    CGImageDestinationAddImage(dest, ctx.makeImage()!, nil)
    precondition(CGImageDestinationFinalize(dest), "No se pudo escribir \(path)")
    print("  \(path)")
}

let android = "composeApp/src/androidMain/res"
let ios = "iosApp/iosApp/Assets.xcassets"

print("Android, iconos de la API 24 y 25:")
for (density, px) in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)] {
    // Con el margen de 2 de cada 48 que dejan los iconos de sistema.
    png("\(android)/mipmap-\(density)/ic_launcher.png", px) { ctx, size in
        let m = size * 2 / 48
        drawMark(ctx, x: m, y: m, s: size - 2 * m, background: .rounded)
    }
    // El redondo es el adaptable visto por la máscara circular: la capa de 108 dp de la que se ven 72.
    png("\(android)/mipmap-\(density)/ic_launcher_round.png", px) { ctx, size in
        let m = size * 2 / 48, d = size - 2 * m, scale = d / 72
        ctx.setFillColor(blue); ctx.fillEllipse(in: CGRect(x: m, y: m, width: d, height: d))
        let s = 54 / 0.87 * scale, o = m + (d - s) / 2
        drawMark(ctx, x: o, y: o, s: s, background: .none)
    }
}

print("iOS:")
png("\(ios)/AppIcon.appiconset/appstore.png", 1024, opaque: true) { ctx, size in
    drawMark(ctx, x: 0, y: 0, s: size, background: .square, fileteRadius: 0.18)
}
for name in ["appstore.png", "appstore 1.png", "appstore 2.png"] {
    png("\(ios)/AdaptiveLogo.imageset/\(name)", 1024) { ctx, size in
        drawMark(ctx, x: 0, y: 0, s: size, background: .rounded)
    }
}

// La referencia en SVG, en una caja de 1024.
let s: CGFloat = 1024, inset = s * 0.065, stroke = s * 0.034, inner = s - 2 * inset
let kw = s * 0.348, kh = kw * 62 / 44, kx = (s - kw) / 2, ky = (s - kh) / 2, u = kw / 44
func f(_ v: CGFloat) -> String { String(format: "%.1f", v) }
func kp(_ px: CGFloat, _ py: CGFloat) -> String { "\(f(kx + px * u)) \(f(ky + py * u))" }
let svg = """
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024">
  <!-- El isotipo de AparK. Generado por tools/brand/render-brand.swift; no se edita a mano. -->
  <rect width="1024" height="1024" rx="\(f(s * 0.2875))" fill="#1D5BFF"/>
  <rect x="\(f(inset + stroke / 2))" y="\(f(inset + stroke / 2))" width="\(f(inner - stroke))" height="\(f(inner - stroke))" rx="\(f(inner * 0.25 - stroke / 2))" fill="none" stroke="#FFFFFF" stroke-width="\(f(stroke))"/>
  <path d="M\(kp(7, 7)) L\(kp(7, 55)) M\(kp(7, 38)) L\(kp(37, 7)) M\(kp(19, 27)) L\(kp(37, 55))" fill="none" stroke="#FFFFFF" stroke-width="\(f(14 * u))" stroke-linecap="round"/>
</svg>

"""
try! svg.write(toFile: "tools/brand/apark-mark.svg", atomically: true, encoding: .utf8)
print("  tools/brand/apark-mark.svg")
