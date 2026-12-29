// El trazado de rayos de los avatares (spec 036): ver `main.swift`.
#include <metal_stdlib>
using namespace metal;
struct P {
  float4 cam;    // azimut, elevación, distancia, fov
  float4 target; // x,y,z, exposición
  float4 body;   // semiancho, k esquina, curva frontal, abombado
  float4 cabin;  // semiancho en la cintura, en el techo, y cintura, y techo
  float4 cabin2; // curva parabrisas, x fin parabrisas, x inicio luneta, margen montante
  float4 wheels; // x delantera, x trasera, radio, semiancho rueda
  float4 lampF;  // y0,y1, x máx, z mín
  float4 lampR;  // y0,y1, x mín, z mín
  float4 grille; // y0,y1, z máx, bajo de plástico y
  float4 extra;  // plástico en pasos de rueda, barras de techo y, x0, x1
  float4 mirror; // x,y, tamaño, hay
  float4 grid;   // x0,y0,paso, _
  uint4 res;     // w,h,frame,spp
  uint4 g2; // gw,gh, es moto, frontal (1 utilitario, 2 berlina, 3 familiar, 4 SUV; 0 el de las furgonetas)
};
struct Rng {
  uint s;
  float next() {
    s = s * 747796405u + 2891336453u;
    uint w = ((s >> ((s >> 28) + 4)) ^ s) * 277803737u;
    return float((w >> 22) ^ w) / 4294967296.0;
  }
};

static float tex(device const float *g, constant P &p, int layer, float x, float y) {
  float fx = clamp((x - p.grid.x) / p.grid.z, 0.0, float(p.g2.x) - 1.001),
        fy = clamp((y - p.grid.y) / p.grid.z, 0.0, float(p.g2.y) - 1.001);
  uint ix = uint(fx), iy = uint(fy);
  float a = fx - ix, b = fy - iy;
  uint o = layer * p.g2.x * p.g2.y + iy * p.g2.x + ix;
  return mix(mix(g[o], g[o + 1], a), mix(g[o + p.g2.x], g[o + p.g2.x + 1], a), b);
}
static float smax(float a, float b, float k) {
  float h = max(k - abs(a - b), 0.0) / k;
  return max(a, b) + h * h * k * 0.25;
}
static float smin(float a, float b, float k) { return -smax(-a, -b, k); }
static float sq(float x) { return x * x; }

struct Hit {
  float d;
  int id;
};
static float cap(float3 q, float3 a, float3 b, float r) {
  float3 w = q - a, e = b - a;
  return length(w - e * clamp(dot(w, e) / dot(e, e), 0.0, 1.0)) - r;
}
static float rbox(float3 q, float3 h, float r) {
  float3 e = abs(q) - h + r;
  return length(max(e, 0.0)) + min(max(e.x, max(e.y, e.z)), 0.0) - r;
}
static float ell(float3 q, float3 r) {
  float k0 = length(q / r), k1 = length(q / (r * r));
  return k0 * (k0 - 1.0) / max(k1, 1e-4);
}
static float cabinW(float x, float y, constant P &p) {
  float t = (y - p.cabin.z) / (p.cabin.w - p.cabin.z);
  float w = mix(p.cabin.x, p.cabin.y, clamp(t, -0.5, 1.2));
  return w - 0.05 * sq(max(0.0, abs(x) - 0.6));
}
static float bodyW(float x, float y, constant P &p) {
  float w = p.body.x - 0.045 * sq(max(0.0, abs(x) - 0.7)) - p.body.w * sq(max(0.0, y - 0.70) / 0.4) -
            0.10 * sq(max(0.0, 0.62 - y) / 0.4);
  for (int i = 0; i < 2; i++) {
    float r = length(float2(x - (i == 0 ? p.wheels.x : p.wheels.y), y - p.wheels.z));
    w += 0.030 * exp(-sq((r - p.wheels.z - 0.10) / 0.11));
  }
  w -= 0.012 * exp(-sq((y - 0.60) / 0.05)) * smoothstep(1.5, 1.0, abs(x)); // línea de la puerta
  return w;
}
static float lowF(float3 q, device const float *g, constant P &p) {
  float s = clamp(-q.x / 1.0, -1.0, 1.0);
  float x = q.x - p.body.z * q.z * q.z * s;
  return smax(tex(g, p, 0, x, q.y), q.z - bodyW(q.x, q.y, p), p.body.y);
}
static float cabF(float3 q, device const float *g, constant P &p) {
  float s = clamp(-q.x / 0.6, -1.0, 1.0);
  float x = q.x - p.cabin2.x * q.z * q.z * s;
  return smax(tex(g, p, 1, x, q.y), q.z - cabinW(q.x, q.y, p), 0.16);
}
static float archR(float3 q, constant P &p) {
  return min(length(float2(q.x - p.wheels.x, q.y - p.wheels.z)),
             length(float2(q.x - p.wheels.y, q.y - p.wheels.z))) -
         p.wheels.z;
}
// >0 dentro del cristal
static float glassMask(float3 q, float low, float cab, device const float *g, constant P &p) {
  if (cab > low + 0.02)
    return 0;
  float w = cabinW(q.x, q.y, p);
  float side = smoothstep(0.004, -0.004, tex(g, p, 2, q.x, q.y)) * smoothstep(0.10, 0.07, w - q.z);
  float inset = w - q.z - p.cabin2.w;
  float y = smoothstep(p.cabin.z + 0.02, p.cabin.z + 0.035, q.y) *
            smoothstep(p.grid.w + 0.007, p.grid.w - 0.007, q.y);
  float ends = max(smoothstep(p.cabin2.y + 0.005, p.cabin2.y - 0.005, q.x),
                   smoothstep(p.cabin2.z - 0.005, p.cabin2.z + 0.005, q.x));
  return max(side, y * ends * smoothstep(0.0, 0.012, inset));
}
static float seam(float3 q, device const float *g, constant P &p) {
  if (q.z < 0.45)
    return 0;
  return smoothstep(0.013, 0.006, abs(tex(g, p, 3, q.x, q.y)));
}
static float bodyF(float3 q, device const float *g, constant P &p) {
  float low = lowF(q, g, p), cab = cabF(q, g, p);
  float b = smin(low, cab, 0.05);
  if (b < 0.06) {
    b += 0.011 * glassMask(q, low, cab, g, p) + 0.012 * seam(q, g, p);
    // faro y parrilla, un poco hundidos
    if (q.x < p.lampF.z && q.z < p.grille.z)
      b += 0.03 * smoothstep(p.grille.x - 0.01, p.grille.x + 0.01, q.y) *
           smoothstep(p.grille.y + 0.01, p.grille.y - 0.01, q.y) *
           smoothstep(p.grille.z, p.grille.z - 0.03, q.z);
  }
  float arch = max(archR(q, p) - 0.045, 0.50 - q.z);
  return smax(b, -arch, 0.025);
}
static float wheelF(float3 q, constant P &p) {
  float d = 1e3;
  for (int i = 0; i < 2; i++) {
    float2 c = float2(q.x - (i == 0 ? p.wheels.x : p.wheels.y), q.y - p.wheels.z);
    float r = length(c);
    float zc = p.body.x - 0.035 - p.wheels.w;
    float2 e = float2(r - p.wheels.z, abs(q.z - zc) - p.wheels.w) + 0.05;
    float t = min(max(e.x, e.y), 0.0) + length(max(e, 0.0)) - 0.05;
    float R = p.wheels.z * 0.70;
    // hueco de la llanta, con cinco radios dobles
    float a = atan2(c.y, c.x) + 0.3;
    float k = 6.2831853 / 5;
    float m = abs(fract(a / k + 0.5) - 0.5) * k * r;
    float spoke = smoothstep(0.052, 0.036, m) * step(0.02, r);
    float depth = mix(0.075, 0.022 + 0.02 * (1 - r / R), max(spoke, smoothstep(0.075, 0.055, r)));
    float dish = smoothstep(R, R - 0.02, r) * depth;
    if (q.z > zc)
      t += dish * 0.75;
    d = min(d, t);
  }
  return d;
}
static void add(thread Hit &h, float d, int id) {
  if (d < h.d)
    h = {d, id};
}
static Hit moto(float3 pt) {
  float3 q = float3(pt.xy, abs(pt.z));
  Hit h = {1e3, 1};
  float R = 0.40;
  float2 F = float2(-0.98, R), B = float2(0.92, R);
  for (int i = 0; i < 2; i++) {
    float2 c = pt.xy - (i == 0 ? F : B);
    float r = length(c);
    float w = i == 0 ? 0.075 : 0.095;
    add(h, length(float2(r - (R - w), pt.z)) - w, 10);
    add(h, max(abs(r - (R - 0.155)) - 0.022, q.z - 0.05), 11);
    float a = atan2(c.y, c.x), k = 6.2831853 / 7, m = abs(fract(a / k) - 0.5) * k * r;
    add(h, max(max(m - 0.022, q.z - 0.022), r - (R - 0.13)) * 0.8, 11);
    add(h, max(r - 0.07, q.z - 0.09), 11);
    add(h, max(abs(r - 0.12) - 0.045, abs(q.z - 0.085) - 0.006), 12);
  }
  add(h, cap(q, float3(F, 0.115), float3(-0.60, 1.12, 0.115), 0.036), 11); // horquilla
  add(h, cap(q, float3(-0.60, 1.12, 0.0), float3(-0.56, 1.20, 0.20), 0.024), 13);
  add(h, cap(q, float3(-0.56, 1.20, 0.20), float3(-0.42, 1.21, 0.40), 0.024), 13);
  add(h, cap(q, float3(-0.47, 1.212, 0.32), float3(-0.42, 1.21, 0.42), 0.036), 13);
  float2 ff = pt.xy - F;
  float fr = length(ff);
  float an = atan2(ff.y, ff.x);
  add(h, max(max(abs(fr - 0.455) - 0.014, q.z - 0.095), max(-(an - 0.35), an - 2.35) * 0.4),
      1); // guardabarros
  float tank = ell(q - float3(-0.18, 1.02, 0), float3(0.40, 0.20, 0.215));
  tank = smax(tank, -(q.y - 0.90), 0.08);
  add(h, tank, 1);
  float tail = ell(q - float3(0.80, 0.99, 0), float3(0.40, 0.095, 0.13));
  add(h, tail, 1);
  float seat = rbox(q - float3(0.42, 0.985 + 0.10 * sq(pt.x - 0.38), 0), float3(0.40, 0.065, 0.155), 0.06);
  add(h, seat, 14);
  add(h, rbox(q - float3(-0.06, 0.56, 0), float3(0.27, 0.20, 0.17), 0.07), 15);
  float cyl = rbox(q - float3(-0.16, 0.76, 0), float3(0.13, 0.13, 0.13), 0.03);
  cyl += 0.012 * smoothstep(-0.3, 0.3, sin(pt.y * 110));
  add(h, cyl, 11);
  add(h, max(length(pt.xy - float2(0.06, 0.54)) - 0.13, q.z - 0.215), 12);
  add(h, cap(q, float3(0.10, 0.52, 0.13), float3(B, 0.13), 0.035), 13);
  add(h, cap(q, float3(0.55, 0.92, 0.13), float3(0.80, 0.48, 0.14), 0.028), 13);
  add(h, cap(q, float3(-0.52, 0.98, 0.05), float3(0.10, 0.45, 0.10), 0.032), 13);
  add(h, cap(q, float3(-0.45, 0.95, 0.06), float3(0.75, 0.93, 0.09), 0.030), 13);
  add(h, cap(pt, float3(-0.34, 0.70, 0.13), float3(-0.30, 0.34, 0.17), 0.030), 12);
  add(h, cap(pt, float3(-0.30, 0.34, 0.17), float3(0.35, 0.31, 0.20), 0.032), 12);
  add(h, cap(pt, float3(0.35, 0.31, 0.20), float3(1.02, 0.47, 0.24), 0.062), 12);
  float3 hl = pt - float3(-0.72, 1.03, 0);
  float he = ell(hl, float3(0.13, 0.125, 0.125));
  add(h, he, hl.x < -0.045 ? 16 : 13);
  add(h, ell(q - float3(1.18, 1.0, 0), float3(0.035, 0.035, 0.08)), 17);
  add(h, cap(q, float3(-0.50, 1.20, 0.27), float3(-0.50, 1.36, 0.34), 0.010), 13);
  add(h, ell(q - float3(-0.49, 1.40, 0.36), float3(0.03, 0.055, 0.085)), 13);
  return h;
}
static Hit map(float3 pt, device const float *g, constant P &p) {
  if (p.g2.z == 1)
    return moto(pt);
  float3 q = float3(pt.xy, abs(pt.z));
  Hit h = {bodyF(q, g, p), 1};
  float w = wheelF(q, p);
  if (w < h.d)
    h = {w, 2};
  if (p.mirror.w > 0) {
    float3 m = q - float3(p.mirror.x, p.mirror.y, cabinW(p.mirror.x, p.mirror.y, p) + 0.11);
    float e = ell(m, float3(0.055, 0.075, 0.105) * p.mirror.z);
    if (e < h.d)
      h = {e, 3};
  }
  if (p.extra.y > 0) {
    float3 a = float3(clamp(q.x, p.extra.z, p.extra.w), 0, 0);
    float t = (q.x - p.extra.z) / (p.extra.w - p.extra.z);
    float y = p.extra.y - 0.05 * sq(2 * clamp(t, 0.0, 1.0) - 1);
    float e = length(float3(q.x - a.x, q.y - y, q.z - p.cabin.y + 0.10)) - 0.018;
    if (e < h.d)
      h = {e, 4};
  }
  return h;
}
static float3 nrm(float3 x, device const float *g, constant P &p) {
  float e = 0.0045;
  float2 k = float2(1, -1);
  return normalize(k.xyy * map(x + k.xyy * e, g, p).d + k.yyx * map(x + k.yyx * e, g, p).d +
                   k.yxy * map(x + k.yxy * e, g, p).d + k.xxx * map(x + k.xxx * e, g, p).d);
}
static float soft(float3 d, float3 c, float w, float h, float e) { // ventana de luz rectangular
  float3 n = normalize(c);
  float dn = dot(d, n);
  if (dn <= 0.05)
    return 0;
  float3 a = normalize(cross(float3(0, 1, 0), n)), b = cross(n, a);
  float u = abs(dot(d, a) / dn), v = abs(dot(d, b) / dn);
  return smoothstep(w, w - e, u) * smoothstep(h, h - e, v);
}
static float3 env(float3 d) {
  float t = clamp(d.y, 0.0, 1.0);
  float3 c = mix(float3(0.42, 0.44, 0.48), float3(0.70, 0.71, 0.73), smoothstep(0.0, 0.7, t));
  c += float3(3.3, 3.25, 3.15) * soft(d, float3(-0.45, 1.0, 0.30), 0.62, 0.40, 0.10);
  c += float3(1.15, 1.18, 1.25) * soft(d, float3(-0.75, 0.42, 0.75), 0.55, 0.32, 0.15);
  c += float3(1.2, 1.25, 1.35) * soft(d, float3(0.9, 0.5, -0.4), 0.5, 0.4, 0.15);
  c += float3(3.4, 3.5, 3.7) *
       soft(d, float3(-0.30, 0.62, -0.76), 0.34, 0.20, 0.05); // el destello del parabrisas
  c += float3(2.6, 2.65, 2.75) * soft(d, float3(0.62, 0.30, 0.75), 0.42, 0.17, 0.10); // el de las ventanillas
  return c;
}
static float3 cosDir(float3 n, thread Rng &r) {
  float z = 1 - 2 * r.next(), a = 6.2831853 * r.next();
  float s = sqrt(max(0.0, 1 - z * z));
  return normalize(n + 0.999 * float3(s * cos(a), s * sin(a), z));
}
static bool box(float3 o, float3 d, thread float &t0, thread float &t1) {
  float3 a = (float3(-2.7, -0.01, -1.25) - o) / d, b = (float3(2.7, 2.75, 1.25) - o) / d;
  float3 l = min(a, b), h = max(a, b);
  t0 = max(max(l.x, l.y), max(l.z, 0.0));
  t1 = min(h.x, min(h.y, h.z));
  return t1 > t0;
}
static float march(float3 o, float3 d, device const float *g, constant P &p, thread int &id) {
  float t0, t1;
  if (!box(o, d, t0, t1))
    return -1;
  float t = t0;
  for (int i = 0; i < 160 && t < t1; i++) {
    Hit h = map(o + d * t, g, p);
    if (h.d < 0.0006 + 0.00008 * t * 0.0) {
      id = h.id;
      return t;
    }
    t += max(h.d * 0.72, 0.0006);
  }
  return -1;
}
struct Mat {
  float3 alb;
  float rough;
  float f0;
  float coat;
  bool paint;
  float3 emit;
  float shade = 1;
};
// El frontal de cada turismo, dibujado sobre el morro en (z, y): lo que más distingue a uno de otro.
static bool front(float3 q, constant P &p, thread Mat &m) {
  uint st = p.g2.w;
  if (st == 0 || p.g2.z == 1 || q.x > p.lampF.z)
    return false;
  Mat led = {float3(0.9), 0.1, 0.05, 1, false, float3(0.85, 0.88, 0.92)},
      lens = {float3(0.03, 0.032, 0.036), 0.06, 0.05, 1, false, float3(0)};
  Mat clear = {float3(0.55, 0.57, 0.60), 0.12, 0.12, 1, false, float3(0.10)},
      dark = {float3(0.022), 0.5, 0.04, 0.6, false, float3(0)},
      chrome = {float3(0.72), 0.16, 0.45, 1, false, float3(0.03)};
  float z = q.z, y = q.y;
  if (st == 1) {
    float r = length(float2((z - 0.575) * 0.94, y - 0.705));
    if (r < 0.122) {
      m = r > 0.108 ? chrome : r > 0.074 ? led : r > 0.060 ? lens : clear;
      return true;
    }
    if (y > 0.665 && y < 0.715 && z < 0.30) {
      m = y > 0.700 ? chrome : dark;
      return true;
    }
  }
  if (st == 2) {
    float c = 0.660 + 0.13 * (z - 0.40);
    if (z > 0.40 && abs(y - c) < 0.050) {
      m = abs(y - c - 0.012) < 0.020 && z > 0.43 ? led : lens;
      return true;
    }
    float hw = 0.52 - 0.55 * abs(y - 0.47);
    if (y > 0.365 && y < 0.575 && z < hw) {
      m = abs(y - 0.47) < 0.011 ? chrome : dark;
      return true;
    }
    if (y > 0.640 && y < 0.668 && z < 0.40) {
      m = chrome;
      return true;
    }
  }
  if (st == 3) {
    if (z > 0.40 && y > 0.585 && y < 0.735) {
      m = (y < 0.625 && z > 0.42) || (z < 0.455 && y < 0.715)
              ? led
              : (z > 0.52 && z < 0.66 && y > 0.645 && y < 0.72 ? clear : lens);
      return true;
    }
    if (y > 0.610 && y < 0.710 && z < 0.40) {
      m = y < 0.632 ? chrome : dark;
      return true;
    }
    if (y > 0.32 && y < 0.45 && z < 0.62) {
      m = abs(y - 0.385) < 0.010 ? chrome : dark;
      return true;
    }
  }
  if (st == 4) {
    if (z > 0.40 && y > 0.835 && y < 0.880) {
      m = led;
      return true;
    }
    float2 e = abs(float2(z - 0.600, y - 0.700)) - float2(0.120, 0.066) + 0.03;
    float r = length(max(e, 0.0)) + min(max(e.x, e.y), 0.0) - 0.03;
    if (r < 0) {
      m = r > -0.018 ? lens : clear;
      return true;
    }
    if (y > 0.620 && y < 0.880 && z < 0.40) {
      m = (abs(y - 0.712) < 0.013 || abs(y - 0.792) < 0.013) ? chrome : dark;
      return true;
    }
    if (y < 0.44 && z < 0.50) {
      m = y < 0.36 ? chrome : dark;
      m.rough = 0.4;
      return true;
    }
  }
  return false;
}
static Mat material(float3 x, int id, device const float *g, constant P &p) {
  float3 q = float3(x.xy, abs(x.z));
  Mat m = {float3(0.6), 0.12, 0.055, 1, true, float3(0)};
  Mat plastic = {float3(0.035), 0.5, 0.04, 0.6, false, float3(0)};
  if (p.g2.z == 1) {
    if (id == 1)
      return m;
    if (id == 10)
      return {float3(0.022), 0.6, 0.035, 0.5, false, float3(0)};
    if (id == 11)
      return {float3(0.50), 0.35, 0.25, 1, false, float3(0)};
    if (id == 12)
      return {float3(0.60), 0.15, 0.45, 1, false, float3(0)};
    if (id == 14)
      return {float3(0.03), 0.6, 0.04, 0.7, false, float3(0)};
    if (id == 15)
      return {float3(0.13), 0.35, 0.12, 1, false, float3(0)};
    if (id == 16)
      return {float3(0.9), 0.1, 0.05, 1, false, float3(0.6, 0.62, 0.66)};
    if (id == 17)
      return {float3(0.65, 0.02, 0.02), 0.1, 0.05, 1, false, float3(0.1, 0, 0)};
    return {float3(0.04), 0.35, 0.06, 1, false, float3(0)};
  }
  if (id == 3)
    return m;
  if (id == 4)
    return {float3(0.45), 0.3, 0.3, 1, false, float3(0)};
  if (id == 2) {
    for (int i = 0; i < 2; i++) {
      float2 c = float2(q.x - (i == 0 ? p.wheels.x : p.wheels.y), q.y - p.wheels.z);
      float r = length(c);
      if (r > p.wheels.z + 0.03)
        continue;
      float R = p.wheels.z * 0.70;
      if (r > R)
        return {float3(0.022), 0.6, 0.035, 0.5, false, float3(0)};
      float a = atan2(c.y, c.x) + 0.3;
      float k = 6.2831853 / 5;
      float mm = abs(fract(a / k + 0.5) - 0.5) * k * r;
      bool spoke = mm < 0.046 || r < 0.066 || r > R - 0.022;
      if (spoke)
        return {float3(0.62), 0.3, 0.25, 1, false, float3(0)};
      return {float3(0.05), 0.5, 0.04, 0.5, false, float3(0)};
    }
    return plastic;
  }
  if (archR(q, p) < 0.052 + 0 * q.z)
    return {float3(0.012), 0.9, 0.02, 0.2, false, float3(0)};
  float low = lowF(q, g, p), cab = cabF(q, g, p);
  if (glassMask(q, low, cab, g, p) > 0.5)
    return {float3(0.010, 0.012, 0.016), 0.03, 0.06, 1, false, float3(0)};
  {
    Mat f = m;
    if (front(q, p, f))
      return f;
  }
  if (q.y < p.grille.w + (p.extra.x > 0 ? 0.05 : 0.0))
    return plastic;
  if (p.extra.x > 0 && archR(q, p) < 0.045 + p.extra.x)
    return plastic;
  if (p.g2.w == 0 && q.x < p.lampF.z && q.y > p.lampF.x && q.y < p.lampF.y) {
    float v = (q.y - p.lampF.x) / (p.lampF.y - p.lampF.x);
    if (q.z > p.lampF.w) {
      bool led = v > 0.45 && v < 0.88 && q.x < p.lampF.z - 0.03;
      if (led)
        return {float3(0.9), 0.1, 0.05, 1, false, float3(0.75, 0.78, 0.82)};
      return {float3(0.03, 0.032, 0.036), 0.08, 0.05, 1, false, float3(0)};
    }
    if (p.lampR.w < 0.9 && v > 0.30 && v < 0.80 && q.z < p.lampF.w)
      return {float3(0.03), 0.2, 0.05, 1, false, float3(0)};
  }
  if ((p.g2.w == 0 || p.g2.w == 1) && q.x < p.lampF.z && q.y > p.grille.x && q.y < p.grille.y &&
      q.z < p.grille.z)
    return plastic;
  if (q.x > p.lampR.z && q.y > p.lampR.x && q.y < p.lampR.y && q.z > p.lampR.w)
    return {float3(0.65, 0.02, 0.02), 0.08, 0.05, 1, false, float3(0.10, 0.0, 0.0)};
  if (q.z > 0.5 && tex(g, p, 4, q.x, q.y) < 0.018)
    return {float3(0.04), 0.3, 0.05, 1, false, float3(0)};
  if (q.z > 0.45)
    m.shade = 1 - 0.75 * smoothstep(0.016, 0.007, abs(tex(g, p, 3, q.x, q.y)));
  return m;
}
static float3 ground(float3 x, device const float *g, constant P &p) {
  float d = map(float3(x.x, 0.02, x.z), g, p).d;
  return float3(0.50) * mix(0.10, 1.0, smoothstep(-0.05, 0.55, d));
}

kernel void trace(device float4 *A [[buffer(0)]], device float4 *B [[buffer(1)]],
                  device const float *g [[buffer(2)]], constant P &p [[buffer(3)]],
                  uint2 id [[thread_position_in_grid]]) {
  uint w = p.res.x;
  uint i = id.y * w + id.x;
  Rng r = {(id.x * 1973u + id.y * 9277u + p.res.z * 26699u) | 1u};
  for (int k = 0; k < 3; k++)
    r.next();
  float az = p.cam.x, el = p.cam.y;
  float3 f = -float3(-sin(az) * cos(el), sin(el), cos(az) * cos(el));
  float3 T = p.target.xyz;
  float3 O = T - f * p.cam.z;
  float3 R = normalize(cross(f, float3(0, 1, 0))), U = cross(R, f);
  float s = tan(p.cam.w * 0.5);
  float4 a = 0, b = 0;
  for (uint n = 0; n < p.res.w; n++) {
    float2 uv = (float2(id) + float2(r.next(), r.next()) + 0.5 * (float2(r.next(), r.next()) - 0.5)) /
                    float2(p.res.xy) * 2 -
                1;
    uv.y = -uv.y;
    uv.y *= float(p.res.y) / p.res.x;
    float3 d = normalize(f + (R * uv.x + U * uv.y) * s), o = O;
    int hid = 0;
    float t = march(o, d, g, p, hid);
    if (t < 0) { // suelo: solo la sombra
      if (d.y < 0) {
        float tg = -o.y / d.y;
        float3 x = o + d * tg + float3(0, 0.002, 0);
        float3 dd = cosDir(float3(0, 1, 0), r);
        int q;
        float v = march(x, dd, g, p, q) < 0 ? 0 : 1;
        a.w += v * dot(env(dd), float3(0.333)) / 1.45;
      }
      continue;
    }
    float3 thr = 1, L = 0;
    int ch = -1;
    bool first = true;
    for (int bnc = 0; bnc < 5; bnc++) {
      float3 x = o + d * t;
      float3 N = nrm(x, g, p);
      if (dot(N, d) > 0)
        N = normalize(N - 1.02 * dot(N, d) * d);
      Mat m = material(x, hid, g, p);
      L += thr * m.emit;
      float F = (m.f0 + (1 - m.f0) * pow(1 - max(0.0, dot(N, -d)), 5.0) * (1 - m.rough)) * m.coat;
      float ps = clamp(F, 0.25, 0.9);
      bool spec = r.next() < ps;
      if (first) {
        if (m.paint) {
          ch = spec ? 1 : 0;
          a.z += 1;
        } else {
          ch = 2;
          b.w += 1;
        }
      }
      if (spec) {
        float3 h = reflect(d, N);
        d = normalize(h + m.rough * m.rough * 3.0 * (cosDir(N, r) - h * 0.0) * 0.33);
        if (dot(d, N) < 0)
          d = reflect(d, N);
        thr *= F / ps;
      } else {
        d = cosDir(N, r);
        thr *= (1 - F) / (1 - ps) * ((first && m.paint) ? float3(m.shade) : m.alb * m.shade);
      }
      first = false;
      o = x + N * 0.004;
      t = march(o, d, g, p, hid);
      if (t < 0) {
        L += thr * (d.y < 0 && o.y > 0 ? ground(o + d * (-o.y / d.y), g, p) : env(d));
        break;
      }
    }
    L = min(L, 12.0);
    if (ch == 0)
      a.x += dot(L, float3(0.333));
    else if (ch == 1)
      a.y += dot(L, float3(0.333));
    else
      b.xyz += L;
  }
  A[i] += a;
  B[i] += b;
}
