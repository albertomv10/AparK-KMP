// Genera las imágenes de la ficha de Google Play (spec 034). Sin dependencias: CoreGraphics y CoreText,
// que vienen con macOS.
//
//   swift tools/store/render-listing.swift CARPETA
//
// desde la raíz del repositorio. CARPETA tiene las capturas del emulador, `es-1.png` … `fr-5.png`, de
// 1080×2400 (cómo se hacen, en docs/GOOGLE-PLAY.md). Escribe en `store/google-play/`:
// - `icono.png`, 512×512, sin transparencia: Google Play recorta las esquinas;
// - `cabecera.png`, 1024×500, sin texto que traducir;
// - `es|en|fr/1.png` … `5.png`, 1080×1920: la captura con su frase encima.

import CoreGraphics
import CoreText
import Foundation
import ImageIO
import UniformTypeIdentifiers

let srgb = CGColorSpace(name: CGColorSpace.sRGB)!
let blue = CGColor(srgbRed: 0x1D / 255.0, green: 0x5B / 255.0, blue: 1, alpha: 1)
let white = CGColor(srgbRed: 1, green: 1, blue: 1, alpha: 1)
let street = CGColor(srgbRed: 1, green: 1, blue: 1, alpha: 0.09)
let out = "store/google-play"

let captions: [String: [String]] = [
    "es": ["Aparca con un toque", "Sin olvidar\nla zona regulada", "Compártelo\ncon quien lo usa", "Todos, y lo que\ntienen pendiente", "Su mantenimiento,\na mano"],
    "en": ["Park with one tap", "Never miss the paid parking time", "Share it with\nwhoever uses it", "All of them,\nand what they need", "Its maintenance,\nat hand"],
    "fr": ["Garez-vous\nen un geste", "Ne dépassez pas l'heure payée", "Partagez avec ceux qui l'utilisent", "Tous, et ce\nqui est à faire", "Son entretien,\nsous la main"],
]

func font(_ name: String, _ size: CGFloat) -> CTFont {
    let url = URL(fileURLWithPath: "composeApp/src/commonMain/composeResources/font/\(name).ttf")
    let descriptor = (CTFontManagerCreateFontDescriptorsFromURL(url as CFURL) as! [CTFontDescriptor])[0]
    return CTFontCreateWithFontDescriptor(descriptor, size, nil)
}

/// Un PNG sin canal alfa, con el origen abajo a la izquierda, que es el de CoreGraphics.
func png(_ path: String, _ w: Int, _ h: Int, _ draw: (CGContext) -> Void) {
    let ctx = CGContext(data: nil, width: w, height: h, bitsPerComponent: 8, bytesPerRow: 0, space: srgb,
                        bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue)!
    ctx.interpolationQuality = .high
    ctx.setFillColor(blue); ctx.fill(CGRect(x: 0, y: 0, width: w, height: h))
    draw(ctx)
    let url = URL(fileURLWithPath: path)
    try! FileManager.default.createDirectory(at: url.deletingLastPathComponent(), withIntermediateDirectories: true)
    let dest = CGImageDestinationCreateWithURL(url as CFURL, UTType.png.identifier as CFString, 1, nil)!
    CGImageDestinationAddImage(dest, ctx.makeImage()!, nil)
    precondition(CGImageDestinationFinalize(dest), "No se pudo escribir \(path)")
    print("  \(path)")
}

/// El isotipo, con los números de tools/brand/render-brand.swift, de lado `s` y centrado en (`cx`, `cy`).
func mark(_ ctx: CGContext, cx: CGFloat, cy: CGFloat, s: CGFloat, radius: CGFloat = 0.25) {
    let x = cx - s / 2, y = cy - s / 2
    let inset = s * 0.065, stroke = s * 0.034, inner = s - 2 * inset, r = inner * radius - stroke / 2
    ctx.setStrokeColor(white); ctx.setLineWidth(stroke)
    ctx.addPath(CGPath(roundedRect: CGRect(x: x + inset + stroke / 2, y: y + inset + stroke / 2, width: inner - stroke, height: inner - stroke),
                       cornerWidth: r, cornerHeight: r, transform: nil))
    ctx.strokePath()
    let kw = s * 0.348, kh = kw * 62 / 44, u = kw / 44, kx = cx - kw / 2, ky = cy + kh / 2
    ctx.setLineWidth(14 * u); ctx.setLineCap(.round)
    for (a, b) in [((7, 7), (7, 55)), ((7, 38), (37, 7)), ((19, 27), (37, 55))] as [((CGFloat, CGFloat), (CGFloat, CGFloat))] {
        ctx.move(to: CGPoint(x: kx + a.0 * u, y: ky - a.1 * u)); ctx.addLine(to: CGPoint(x: kx + b.0 * u, y: ky - b.1 * u))
    }
    ctx.strokePath()
}

/// Las calles del fondo de la entrada de la app.
func streets(_ ctx: CGContext, _ w: CGFloat, _ h: CGFloat) {
    ctx.setStrokeColor(street); ctx.setLineCap(.butt); ctx.setLineWidth(min(w, h) * 0.035)
    for (a, b) in [((0.14, 1), (0.10, 0)), ((0.39, 1), (0.42, 0)), ((0.64, 1), (0.71, 0)), ((0.88, 1), (0.82, 0)),
                   ((0, 0.86), (1, 0.93)), ((0, 0.60), (1, 0.55)), ((0, 0.26), (1, 0.32))] as [((CGFloat, CGFloat), (CGFloat, CGFloat))] {
        ctx.move(to: CGPoint(x: a.0 * w, y: a.1 * h)); ctx.addLine(to: CGPoint(x: b.0 * w, y: b.1 * h))
    }
    ctx.strokePath()
}

/// Una frase centrada en `cx`, en una o dos líneas, con su centro en `cy`. Encoge si no cabe en dos.
func caption(_ ctx: CGContext, _ text: String, cx: CGFloat, cy: CGFloat, width: CGFloat, size: CGFloat) {
    var size = size, frame: CTFrame! = nil, lines: [CTLine] = []
    while true {
        var alignment = CTTextAlignment.center, spacing: CGFloat = size * 1.08
        let paragraph = withUnsafePointer(to: &alignment) { a in
            withUnsafePointer(to: &spacing) { s in
                CTParagraphStyleCreate([
                    CTParagraphStyleSetting(spec: .alignment, valueSize: MemoryLayout<CTTextAlignment>.size, value: a),
                    CTParagraphStyleSetting(spec: .minimumLineHeight, valueSize: MemoryLayout<CGFloat>.size, value: s),
                    CTParagraphStyleSetting(spec: .maximumLineHeight, valueSize: MemoryLayout<CGFloat>.size, value: s),
                ], 3)
            }
        }
        let string = NSAttributedString(string: text, attributes: [
            NSAttributedString.Key(kCTFontAttributeName as String): font("archivo_extrabold", size),
            NSAttributedString.Key(kCTForegroundColorAttributeName as String): white,
            NSAttributedString.Key(kCTParagraphStyleAttributeName as String): paragraph,
        ])
        let setter = CTFramesetterCreateWithAttributedString(string)
        let box = CTFramesetterSuggestFrameSizeWithConstraints(setter, CFRange(), nil, CGSize(width: width, height: 2000), nil)
        frame = CTFramesetterCreateFrame(setter, CFRange(), CGPath(rect: CGRect(x: cx - width / 2, y: cy - box.height / 2, width: width, height: box.height + 2), transform: nil), nil)
        lines = CTFrameGetLines(frame) as! [CTLine]
        if lines.count <= 2 { break }
        size -= 2
    }
    CTFrameDraw(frame, ctx)
}

func image(_ path: String) -> CGImage {
    guard let source = CGImageSourceCreateWithURL(URL(fileURLWithPath: path) as CFURL, nil),
          let image = CGImageSourceCreateImageAtIndex(source, 0, nil) else { fatalError("No se puede leer \(path)") }
    return image
}

guard CommandLine.arguments.count == 2 else { fatalError("Falta la carpeta de las capturas") }
let shots = CommandLine.arguments[1]

png("\(out)/icono.png", 512, 512) { mark($0, cx: 256, cy: 256, s: 512, radius: 0.18) }

png("\(out)/cabecera.png", 1024, 500) { ctx in
    streets(ctx, 1024, 500)
    let line = CTLineCreateWithAttributedString(NSAttributedString(string: "AparK", attributes: [
        NSAttributedString.Key(kCTFontAttributeName as String): font("archivo_extrabold", 150),
        NSAttributedString.Key(kCTForegroundColorAttributeName as String): white,
    ]))
    let text = CTLineGetBoundsWithOptions(line, .useGlyphPathBounds), side: CGFloat = 200, gap: CGFloat = 44
    let x = (1024 - side - gap - text.width) / 2
    ctx.setFillColor(blue)
    ctx.addPath(CGPath(roundedRect: CGRect(x: x, y: 150, width: side, height: side), cornerWidth: side * 0.2875, cornerHeight: side * 0.2875, transform: nil)); ctx.fillPath()
    mark(ctx, cx: x + side / 2, cy: 250, s: side)
    ctx.textPosition = CGPoint(x: x + side + gap - text.minX, y: 250 - CTFontGetCapHeight(font("archivo_extrabold", 150)) / 2)
    CTLineDraw(line, ctx)
}

for (language, texts) in captions.sorted(by: { $0.key < $1.key }) {
    for (i, text) in texts.enumerated() {
        let shot = image("\(shots)/\(language)-\(i + 1).png")
        png("\(out)/\(language)/\(i + 1).png", 1080, 1920) { ctx in
            streets(ctx, 1080, 1920)
            caption(ctx, text, cx: 540, cy: 1742, width: 940, size: 84)
            let w: CGFloat = 684, h = w * CGFloat(shot.height) / CGFloat(shot.width), frame = CGRect(x: 540 - w / 2, y: 44, width: w, height: h)
            let phone = CGPath(roundedRect: frame.insetBy(dx: -12, dy: -12), cornerWidth: 58, cornerHeight: 58, transform: nil)
            ctx.saveGState()
            ctx.setShadow(offset: CGSize(width: 0, height: -10), blur: 40, color: CGColor(srgbRed: 0, green: 0.05, blue: 0.25, alpha: 0.45))
            ctx.setFillColor(CGColor(srgbRed: 0.04, green: 0.04, blue: 0.05, alpha: 1)); ctx.addPath(phone); ctx.fillPath()
            ctx.restoreGState()
            ctx.saveGState()
            ctx.addPath(CGPath(roundedRect: frame, cornerWidth: 46, cornerHeight: 46, transform: nil)); ctx.clip()
            ctx.draw(shot, in: frame)
            ctx.restoreGState()
        }
    }
}
