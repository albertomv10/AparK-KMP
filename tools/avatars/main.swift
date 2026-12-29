// Genera los avatares de los vehículos (spec 036). Se ejecuta con `./render.sh`, que está al lado.
//
// Cada vehículo es un modelo en 3D descrito con unos pocos perfiles —la carrocería, la cabina, los
// cristales, las juntas y los tiradores, en metros y vistos de lado— y unos parámetros. `shader.metal` los
// junta y los pinta en la GPU siguiendo la luz. De cada uno salen dos imágenes: `_paint`, la carrocería
// en gris con su sombra, que la app tiñe; y `_detail`, lo que no cambia de color, y el brillo.
//
// Argumentos: ancho, pasadas (más es menos ruido), nombres separados por comas ("" para todos) y cuántos
// colores enseñar en `sheet.png`, la hoja para revisarlos.

import CoreGraphics
import Foundation
import ImageIO
import Metal
import simd

struct P {
  var cam = SIMD4<Float>(), target = SIMD4<Float>(), body = SIMD4<Float>(), cabin = SIMD4<Float>(),
    cabin2 = SIMD4<Float>(), wheels = SIMD4<Float>(), lampF = SIMD4<Float>(),
    lampR = SIMD4<Float>(), grille = SIMD4<Float>(), extra = SIMD4<Float>(),
    mirror = SIMD4<Float>(), grid = SIMD4<Float>()
  var res = SIMD4<UInt32>(), g2 = SIMD4<UInt32>()
}
typealias V = SIMD2<Float>
func flat(_ s: String) -> [[V]] {  // M L Q C Z absolutos, en metros
  let t = s.replacingOccurrences(of: "([MLQCZ])", with: " $1 ", options: .regularExpression).split(
    whereSeparator: { " ,\n".contains($0) }).map(String.init)
  var i = 0
  var out: [[V]] = []
  var cur: [V] = []
  var c = "M"
  func n() -> V {
    let v = V(Float(t[i])!, Float(t[i + 1])!)
    i += 2
    return v
  }
  while i < t.count {
    if Float(t[i]) == nil {
      c = t[i]
      i += 1
    }
    switch c {
    case "M":
      if !cur.isEmpty { out.append(cur) }
      cur = [n()]
      c = "L"
    case "L": cur.append(n())
    case "Q":
      let a = cur.last!
      let b = n()
      let d = n()
      for k in 1...14 {
        let u = Float(k) / 14
        cur.append((1 - u) * (1 - u) * a + 2 * u * (1 - u) * b + u * u * d)
      }
    case "C":
      let a = cur.last!
      let b = n()
      let e = n()
      let d = n()
      for k in 1...24 {
        let u = Float(k) / 24
        let v = 1 - u
        cur.append(v * v * v * a + 3 * u * v * v * b + 3 * u * u * v * e + u * u * u * d)
      }
    default: cur.append(cur[0])
    }
  }
  if !cur.isEmpty { out.append(cur) }
  return out
}
let gx0: Float = -2.8
let gy0: Float = -0.3
let st: Float = 0.008
let gw = 700
let gh = 400
func field(_ s: String, signed: Bool) -> [Float] {
  let ps = flat(s)
  var o = [Float](repeating: 9, count: gw * gh)
  o.withUnsafeMutableBufferPointer { b in
    let bp = b.baseAddress!
    nonisolated(unsafe) let q = bp
    DispatchQueue.concurrentPerform(iterations: gh) { j in
      for i in 0..<gw {
        let p = V(gx0 + Float(i) * st, gy0 + Float(j) * st)
        var d: Float = 81
        var ins = false
        for l in ps where l.count > 1 {
          for k in 1..<l.count {
            let a = l[k - 1]
            let e = l[k] - a
            let w = p - a
            let den = max(simd_dot(e, e), 1e-9)
            let r = w - e * min(max(simd_dot(w, e) / den, 0), 1)
            d = min(d, simd_dot(r, r))
            if signed, (a.y > p.y) != (l[k].y > p.y), p.x < e.x * (p.y - a.y) / e.y + a.x {
              ins.toggle()
            }
          }
        }
        q[j * gw + i] = signed ? (ins ? -d.squareRoot() : d.squareRoot()) : d.squareRoot()
      }
    }
  }
  return o
}
struct Car {
  var name: String, low: String, cabin: String, glass: String, seams: String, handles: String, p: P
}
func car(
  _ n: String, _ l: String, _ c: String, _ g: String, _ s: String, _ h: String,
  _ f: (inout P) -> Void
) -> Car {
  var p = P()
  f(&p)
  return Car(name: n, low: l, cabin: c, glass: g, seams: s, handles: h, p: p)
}
func common(_ p: inout P) {
  p.body = [0.90, 0.17, 0.17, 0.13]
  p.cabin2 = [0.14, 0, 0, 0.075]
  p.extra = [0, 0, 0, 0]
  p.mirror = [-0.80, 1.06, 1, 1]
}
var cars: [Car] = []

let suvLow =
  "M -2.05 0.42 Q -2.08 0.24 -1.90 0.23 L 1.92 0.25 Q 2.05 0.26 2.06 0.45 L 2.05 0.86 Q 2.03 1.05 1.86 1.09 L -0.90 1.06 C -1.35 1.04 -1.75 1.00 -1.95 0.90 Q -2.05 0.84 -2.05 0.70 Z"
cars.append(
  car(
    "suv", suvLow,
    "M -1.15 0.80 L -1.10 0.98 C -0.85 1.18 -0.58 1.44 -0.38 1.57 Q -0.26 1.65 -0.02 1.67 C 0.50 1.71 1.10 1.70 1.52 1.64 Q 1.68 1.61 1.76 1.48 L 1.98 1.05 L 1.98 0.80 Z",
    "M -0.76 1.115 L -0.38 1.44 Q -0.27 1.53 -0.10 1.545 L 0.34 1.56 L 0.34 1.125 Z M 0.41 1.127 L 0.41 1.56 Q 0.80 1.565 1.06 1.55 L 1.13 1.135 Z M 1.21 1.14 L 1.15 1.545 L 1.38 1.525 Q 1.48 1.51 1.53 1.43 L 1.66 1.17 Z",
    "M -0.84 1.09 L -0.88 0.80 Q -0.88 0.60 -0.80 0.36 L 0.86 0.36 M 0.375 1.60 L 0.375 0.36 M 1.17 1.10 Q 1.16 0.95 1.02 0.86 Q 0.90 0.74 0.87 0.55",
    "M 0.12 0.93 L 0.26 0.935 M 0.90 0.945 L 1.04 0.95"
  ) { p in
    common(&p)
    p.cabin = [0.80, 0.66, 1.09, 1.69]
    p.cabin2 = [0.14, -0.36, 1.60, 0.075]
    p.grid.w = 1.60
    p.wheels = [-1.28, 1.24, 0.385, 0.125]
    p.lampF = [0.77, 0.89, -1.58, 0.44]
    p.lampR = [0.82, 1.00, 1.80, 0.45]
    p.grille = [0.62, 0.88, 0.40, 0.33]
    p.extra = [0.045, 1.725, -0.10, 1.45]
    p.mirror = [-0.70, 1.13, 1.12, 1]
    p.g2.w = 4
  })
cars.append(
  car(
    "hatchback",
    "M -1.86 0.40 Q -1.88 0.22 -1.72 0.21 L 1.70 0.22 Q 1.82 0.23 1.83 0.42 L 1.82 0.74 Q 1.80 0.93 1.64 0.97 L -0.78 0.94 C -1.20 0.92 -1.55 0.86 -1.74 0.76 Q -1.86 0.70 -1.86 0.58 Z",
    "M -1.05 0.70 L -1.00 0.87 C -0.75 1.05 -0.48 1.25 -0.28 1.36 Q -0.15 1.43 0.08 1.45 C 0.50 1.48 0.90 1.46 1.18 1.41 Q 1.33 1.38 1.42 1.28 L 1.74 0.93 L 1.74 0.70 Z",
    "M -0.66 0.985 L -0.28 1.24 Q -0.17 1.32 0.00 1.335 L 0.42 1.345 L 0.42 1.00 Z M 0.49 1.003 L 0.49 1.345 Q 0.80 1.345 1.02 1.32 Q 1.13 1.30 1.20 1.23 L 1.36 1.04 Q 1.36 1.02 1.32 1.018 Z",
    "M -0.72 0.97 L -0.76 0.70 Q -0.76 0.50 -0.70 0.33 L 0.74 0.33 M 0.455 1.38 L 0.455 0.33 M 1.24 0.98 Q 1.14 0.84 0.98 0.76 Q 0.82 0.66 0.78 0.48",
    "M 0.20 0.82 L 0.34 0.825 M 1.00 0.845 L 1.13 0.852"
  ) { p in
    common(&p)
    p.body.x = 0.86
    p.cabin = [0.76, 0.62, 0.97, 1.46]
    p.cabin2 = [0.14, -0.27, 1.30, 0.07]
    p.grid.w = 1.375
    p.wheels = [-1.16, 1.12, 0.345, 0.115]
    p.lampF = [0.64, 0.765, -1.38, 0.42]
    p.lampR = [0.70, 0.88, 1.58, 0.42]
    p.grille = [0.33, 0.47, 0.44, 0.27]
    p.mirror = [-0.62, 1.00, 1.05, 1]
    p.body.z = 0.22
    p.g2.w = 1
  })
let threeLow =
  "M -2.18 0.40 Q -2.20 0.22 -2.04 0.21 L 2.04 0.22 Q 2.16 0.23 2.17 0.42 L 2.16 0.78 Q 2.14 0.94 1.98 0.96 L -0.85 0.94 C -1.35 0.92 -1.80 0.85 -2.04 0.74 Q -2.18 0.68 -2.18 0.56 Z"
cars.append(
  car(
    "sedan",
    "M -2.18 0.40 Q -2.20 0.22 -2.04 0.21 L 2.10 0.22 Q 2.22 0.23 2.23 0.42 L 2.22 0.88 Q 2.21 1.03 2.06 1.045 L 1.30 1.03 C 0.60 0.98 -0.20 0.95 -0.85 0.94 C -1.35 0.92 -1.80 0.85 -2.04 0.74 Q -2.18 0.68 -2.18 0.56 Z",
    "M -1.12 0.70 L -1.06 0.87 C -0.80 1.04 -0.50 1.24 -0.26 1.33 Q -0.10 1.39 0.10 1.40 C 0.40 1.42 0.62 1.40 0.80 1.34 Q 0.98 1.27 1.36 0.98 L 1.40 0.70 Z",
    "M -0.70 0.985 L -0.28 1.21 Q -0.15 1.285 0.02 1.295 L 0.34 1.30 L 0.34 0.995 Z M 0.41 0.997 L 0.41 1.30 Q 0.62 1.295 0.76 1.24 Q 0.90 1.17 1.04 1.04 L 1.02 1.015 Z",
    "M -0.76 0.97 L -0.82 0.70 Q -0.82 0.50 -0.74 0.33 L 0.86 0.33 M 0.375 1.34 L 0.375 0.33 M 1.08 1.00 Q 1.08 0.84 1.01 0.76 Q 0.92 0.66 0.90 0.48",
    "M 0.12 0.82 L 0.26 0.825 M 0.92 0.835 L 1.05 0.84"
  ) { p in
    common(&p)
    p.body.x = 0.88
    p.cabin = [0.78, 0.62, 0.97, 1.41]
    p.cabin2 = [0.14, -0.26, 0.86, 0.07]
    p.grid.w = 1.325
    p.wheels = [-1.36, 1.30, 0.35, 0.115]
    p.lampF = [0.625, 0.735, -1.66, 0.44]
    p.lampR = [0.76, 0.90, 1.84, 0.42]
    p.grille = [0.38, 0.56, 0.46, 0.27]
    p.mirror = [-0.66, 1.00, 1.05, 1]
    p.g2.w = 2
  })
cars.append(
  car(
    "wagon", threeLow,
    "M -1.12 0.70 L -1.06 0.87 C -0.80 1.04 -0.50 1.24 -0.26 1.35 Q -0.10 1.42 0.12 1.44 C 0.70 1.47 1.40 1.47 1.78 1.42 Q 1.92 1.39 1.97 1.26 L 2.13 0.92 L 2.13 0.70 Z",
    "M -0.70 0.985 L -0.28 1.23 Q -0.15 1.31 0.02 1.325 L 0.34 1.335 L 0.34 0.995 Z M 0.41 0.997 L 0.41 1.335 Q 0.80 1.34 1.08 1.325 L 1.18 1.005 Z M 1.26 1.007 L 1.16 1.32 L 1.62 1.30 Q 1.74 1.285 1.79 1.20 L 1.88 1.04 Z",
    "M -0.76 0.97 L -0.82 0.70 Q -0.82 0.50 -0.74 0.33 L 0.86 0.33 M 0.375 1.38 L 0.375 0.33 M 1.21 0.98 Q 1.18 0.84 1.06 0.76 Q 0.92 0.66 0.90 0.48",
    "M 0.12 0.82 L 0.26 0.825 M 0.94 0.835 L 1.07 0.84"
  ) { p in
    common(&p)
    p.body.x = 0.88
    p.cabin = [0.78, 0.63, 0.97, 1.45]
    p.cabin2 = [0.14, -0.26, 1.84, 0.07]
    p.grid.w = 1.365
    p.wheels = [-1.36, 1.30, 0.35, 0.115]
    p.lampF = [0.625, 0.735, -1.66, 0.44]
    p.lampR = [0.68, 0.94, 1.92, 0.42]
    p.grille = [0.33, 0.45, 0.60, 0.27]
    p.mirror = [-0.66, 1.00, 1.05, 1]
    p.g2.w = 3
  })
cars.append(
  car(
    "van",
    "M -2.10 0.44 Q -2.12 0.24 -1.96 0.23 L 2.06 0.24 Q 2.18 0.25 2.18 0.42 L 2.18 1.10 L 2.10 1.22 L -1.25 1.20 C -1.60 1.16 -1.90 1.08 -2.03 0.96 Q -2.10 0.88 -2.10 0.74 Z",
    "M -1.55 0.90 L -1.52 1.10 C -1.28 1.36 -1.05 1.68 -0.90 1.86 Q -0.76 2.02 -0.50 2.04 L 1.98 2.04 Q 2.13 2.03 2.14 1.88 L 2.18 1.10 L 2.18 0.80 Z",
    "M -1.13 1.27 L -0.85 1.62 Q -0.74 1.74 -0.58 1.75 L -0.22 1.75 L -0.22 1.27 Z",
    "M -1.18 1.20 L -1.00 0.98 L -0.94 0.36 M -0.16 1.92 L -0.16 0.36 M 0.86 1.92 L 0.86 0.36 M -0.16 1.06 L 2.10 1.06 M -1.18 0.36 L 0.86 0.36",
    "M -0.42 1.06 L -0.28 1.06 M -0.04 0.98 L 0.10 0.98"
  ) { p in
    common(&p)
    p.body = [0.92, 0.16, 0.17, 0.03]
    p.cabin = [0.88, 0.82, 1.2, 2.06]
    p.cabin2 = [0.14, -0.86, 9, 0.09]
    p.grid.w = 1.86
    p.wheels = [-1.36, 1.38, 0.36, 0.12]
    p.lampF = [0.80, 0.96, -1.68, 0.46]
    p.lampR = [0.70, 1.05, 2.08, 0.6]
    p.grille = [0.40, 0.62, 0.56, 0.34]
    p.mirror = [-1.06, 1.32, 1.45, 1]
    p.target = [0.0, 0.91, 0, 0.80]
    p.cam.w = 0.405
  })
cars.append(
  car(
    "motorhome",
    "M -2.18 0.44 Q -2.20 0.24 -2.04 0.23 L 2.14 0.24 Q 2.24 0.25 2.24 0.42 L 2.24 1.10 L 2.18 1.22 L -1.40 1.16 C -1.72 1.12 -2.00 1.04 -2.11 0.94 Q -2.18 0.88 -2.18 0.74 Z",
    "M -1.62 0.90 L -1.60 1.06 C -1.42 1.26 -1.26 1.42 -1.14 1.54 L -1.62 1.62 Q -1.82 1.68 -1.80 1.90 Q -1.78 2.26 -1.52 2.30 L 2.06 2.30 Q 2.22 2.29 2.22 2.12 L 2.24 0.80 Z",
    "M -1.26 1.24 L -1.05 1.46 L -0.72 1.46 L -0.72 1.24 Z M -1.46 1.84 L -1.46 2.04 L -1.00 2.04 L -1.00 1.84 Z M 0.42 1.40 L 0.42 1.90 L 1.02 1.90 L 1.02 1.40 Z M 1.36 1.52 L 1.36 1.88 L 1.86 1.88 L 1.86 1.52 Z",
    "M -1.28 1.18 L -1.12 0.98 L -1.06 0.36 L -0.60 0.36 L -0.60 1.52 M -0.36 0.40 L -0.36 1.98 L 0.18 1.98 L 0.18 0.40 Z",
    "M -0.80 1.06 L -0.67 1.06 M -0.02 1.10 L 0.10 1.10"
  ) { p in
    common(&p)
    p.body = [0.92, 0.12, 0.17, 0.02]
    p.cabin = [0.93, 0.92, 1.2, 2.30]
    p.cabin2 = [0.06, -1.16, 9, 0.10]
    p.grid.w = 1.47
    p.wheels = [-1.46, 1.24, 0.36, 0.12]
    p.lampF = [0.78, 0.94, -1.76, 0.46]
    p.lampR = [0.70, 1.05, 2.14, 0.6]
    p.grille = [0.40, 0.60, 0.56, 0.34]
    p.mirror = [-1.20, 1.26, 1.35, 1]
    p.target = [0.0, 1.04, 0, 0.80]
    p.cam.w = 0.45
  })
cars.append(
  car("motorcycle", "M 0 0 L 1 0 Z", "M 0 0 L 1 0 Z", "M 0 0 L 1 0 Z", "M 0 0 L 1 0", "M 0 0 L 1 0")
  { p in
    p.g2.z = 1
    p.wheels = [-0.98, 0.92, 0.4, 0.1]
    p.target = [0.08, 0.63, 0, 0.80]
    p.cam = [0.72, 0.22, 14, 0.275]
  })
let args = CommandLine.arguments
let W = Int(args[1])!
let frames = Int(args[2])!
let only = args.count > 3 ? args[3].split(separator: ",").map(String.init) : []
let H = W / 2
let dev = MTLCreateSystemDefaultDevice()!
let q = dev.makeCommandQueue()!
let src = try! String(contentsOfFile: "shader.metal", encoding: .utf8)
let lib: MTLLibrary
do { lib = try dev.makeLibrary(source: src, options: nil) } catch {
  print(error)
  exit(1)
}
let pipe = try! dev.makeComputePipelineState(function: lib.makeFunction(name: "trace")!)
func enc(_ x: Float) -> Float {
  let v = min(max(x, 0), 1)
  return v <= 0.0031308 ? v * 12.92 : 1.055 * pow(v, 1 / 2.4) - 0.055
}
func png(_ px: [UInt8], _ w: Int, _ h: Int, _ path: String) {
  let pr = CGDataProvider(data: Data(px) as CFData)!
  let im = CGImage(
    width: w, height: h, bitsPerComponent: 8, bitsPerPixel: 32, bytesPerRow: w * 4,
    space: CGColorSpace(name: CGColorSpace.sRGB)!,
    bitmapInfo: CGBitmapInfo(rawValue: CGImageAlphaInfo.last.rawValue), provider: pr, decode: nil,
    shouldInterpolate: false, intent: .defaultIntent)!
  let d = CGImageDestinationCreateWithURL(
    URL(fileURLWithPath: path) as CFURL, "public.png" as CFString, 1, nil)!
  CGImageDestinationAddImage(d, im, nil)
  CGImageDestinationFinalize(d)
}
let swatches: [(String, [Float])] = [
  ("blue", [0x1f, 0x5a, 0xa6]), ("red", [0xc6, 0x28, 0x28]), ("white", [255, 255, 255]),
  ("black", [0x3e, 0x3f, 0x44]), ("silver", [0xc7, 0xc7, 0xcc]), ("yellow", [0xf6, 0xc7, 0]),
].map { ($0.0, $0.1.map { $0 / 255 }) }
var sheet: [([UInt8], [UInt8])] = []
for c in cars where only.isEmpty || only.contains(c.name) {
  let t0 = Date()
  var p = c.p
  let fov = p.cam.w
  if p.cam.z == 0 { p.cam = [0.66, 0.25, 14, fov == 0 ? 0.345 : fov] }
  if p.target == .zero { p.target = [0.0, 0.72, 0, 0.80] }
  p.grid = [gx0, gy0, st, p.grid.w]
  p.g2 = [UInt32(gw), UInt32(gh), p.g2.z, p.g2.w]
  let g =
    field(c.low, signed: true) + field(c.cabin, signed: true) + field(c.glass, signed: true)
    + field(c.seams, signed: false) + field(c.handles, signed: false)
  let gb = dev.makeBuffer(bytes: g, length: g.count * 4)!
  let A = dev.makeBuffer(length: W * H * 16)!
  let B = dev.makeBuffer(length: W * H * 16)!
  let spp = 8
  for f in 0..<frames {
    p.res = [UInt32(W), UInt32(H), UInt32(f * 7919 + 1), UInt32(spp)]
    let cb = q.makeCommandBuffer()!
    let e = cb.makeComputeCommandEncoder()!
    e.setComputePipelineState(pipe)
    e.setBuffer(A, offset: 0, index: 0)
    e.setBuffer(B, offset: 0, index: 1)
    e.setBuffer(gb, offset: 0, index: 2)
    e.setBytes(&p, length: MemoryLayout<P>.stride, index: 3)
    e.dispatchThreads(
      MTLSize(width: W, height: H, depth: 1),
      threadsPerThreadgroup: MTLSize(width: 8, height: 8, depth: 1))
    e.endEncoding()
    cb.commit()
    cb.waitUntilCompleted()
    if let er = cb.error {
      print(er)
      exit(1)
    }
  }
  let N = Float(frames * spp)
  let a = A.contents().bindMemory(to: SIMD4<Float>.self, capacity: W * H)
  let b = B.contents().bindMemory(to: SIMD4<Float>.self, capacity: W * H)
  var pl = [UInt8](repeating: 0, count: W * H * 4)
  var ov = pl
  let ex = p.target.w
  for i in 0..<W * H {
    let s = a[i] / N
    let o = b[i] / N
    let x = Float(i % W) / Float(W)
    let y = Float(i / W) / Float(H)
    let ease = { (t: Float) -> Float in
      let u = min(1, max(0, t))
      return u * u * (3 - 2 * u)
    }
    let fade = ease(min(x, 1 - x) * 7) * ease((1 - y) * 9)
    let sh = max(0, min(1, s.w * 0.80) - 0.12) * fade * (1 - s.z - o.w)
    // pintura: gris con su cobertura, y la sombra en negro debajo
    let cov = s.z > 0.02 ? min(1, s.z + o.w) : s.z
    let pa = min(1, cov + max(0, sh))
    let pv = s.z > 0.001 ? enc(s.x / s.z * ex) : 0
    let g8 = pa > 0 ? pv * cov / pa : 0
    for k in 0..<3 { pl[i * 4 + k] = UInt8(g8 * 255 + 0.5) }
    pl[i * 4 + 3] = UInt8(pa * 255 + 0.5)
    // encima: lo que no es pintura, y el brillo de la pintura en blanco
    let sp = s.z > 0.001 ? min(1, s.y / s.z * ex * 0.62) : 0
    let sa = sp * s.z
    let oa = min(1, o.w + sa)
    for k in 0..<3 {
      let v = o.w > 0.001 ? enc(o[k] / o.w * ex) : 0
      ov[i * 4 + k] = UInt8(min(1, oa > 0 ? (v * o.w + sa) / oa : 0) * 255 + 0.5)
    }
    ov[i * 4 + 3] = UInt8(oa * 255 + 0.5)
  }
  png(pl, W, H, "\(c.name)_paint.png")
  png(ov, W, H, "\(c.name)_detail.png")
  sheet.append((pl, ov))
  print(c.name, String(format: "%.1fs", Date().timeIntervalSince(t0)))
}
// Hoja de contacto: cada coche en cada color, compuesto como lo hará la app.
let cols = 3
let vis = args.count > 4 ? Int(args[4])! : 6
let rows = (sheet.count * vis + cols - 1) / cols
var out = [UInt8](repeating: 255, count: cols * W * rows * H * 4)
var n = 0
for (pl, ov) in sheet {
  for v in 0..<vis {
    let k = swatches[(v + (vis < 6 ? n / vis : 0)) % 6].1
    let dark = vis == 6 ? v >= 3 : false
    let ox = (n % cols) * W
    let oy = (n / cols) * H
    n += 1
    let bg: [Float] = dark ? [0x1a, 0x1b, 0x1f].map { $0 / 255 } : [1, 1, 1]
    for y in 0..<H {
      for x in 0..<W {
        let i = (y * W + x) * 4
        let j = ((oy + y) * cols * W + ox + x) * 4
        let pa = Float(pl[i + 3]) / 255
        let oa = Float(ov[i + 3]) / 255
        for c in 0..<3 {
          var z = bg[c]
          z = z * (1 - pa) + Float(pl[i + c]) / 255 * k[c] * pa
          z = z * (1 - oa) + Float(ov[i + c]) / 255 * oa
          out[j + c] = UInt8(min(1, z) * 255 + 0.5)
        }
      }
    }
  }
}
png(out, cols * W, rows * H, "sheet.png")
