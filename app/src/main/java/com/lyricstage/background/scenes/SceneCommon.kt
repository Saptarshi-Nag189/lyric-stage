package com.lyricstage.background.scenes

/**
 * What every scene shader starts with: the uniforms the stage sets each frame and a small
 * drawing kit. Coordinates: `p` is centred, y down, in units of the screen height, so the
 * screen spans y -0.5..0.5 and x -aspect/2..aspect/2; `HW` is that half width.
 *
 * uBeat and uLine are seconds since the last beat and the last sung word, uBeatN counts
 * beats, uIntro is seconds since the scene came on. uR0..uR3 are the four newest ripples:
 * x, y (0..1 of the screen), age in seconds, strength (0 for none). Scenes draw their own
 * answer to them, so a ripple belongs to the scene rather than sitting on top of it.
 */
internal const val SCENE_COMMON = """
uniform float2 uRes;
uniform float uTime;
uniform float uBeat;
uniform float uLine;
uniform float uBeatN;
uniform float uIntro;
uniform half3 uC0;
uniform half3 uC1;
uniform half3 uC2;
uniform half3 uBase;
uniform float4 uR0;
uniform float4 uR1;
uniform float4 uR2;
uniform float4 uR3;

float hash(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}
float hash1(float n) { return hash(float2(n, n * 0.37 + 1.7)); }
float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + float2(1.0, 0.0)), u.x),
               mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), u.x), u.y);
}
float fbm(float2 p) {
    float v = 0.5 * noise(p);
    v += 0.25 * noise(p * 2.03 + 17.0);
    v += 0.125 * noise(p * 4.01 + 41.0);
    return v / 0.875;
}
float2x2 rot(float a) { float c = cos(a); float s = sin(a); return float2x2(c, s, -s, c); }

float sdCircle(float2 p, float r) { return length(p) - r; }
float sdBox(float2 p, float2 b) {
    float2 d = abs(p) - b;
    return length(max(d, 0.0)) + min(max(d.x, d.y), 0.0);
}
float sdRBox(float2 p, float2 b, float r) { return sdBox(p, b - r) - r; }
float sdSeg(float2 p, float2 a, float2 b) {
    float2 pa = p - a;
    float2 ba = b - a;
    float h = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
    return length(pa - ba * h);
}
float sdCapsule(float2 p, float2 a, float2 b, float r) { return sdSeg(p, a, b) - r; }
// a capsule that tapers from ra at a to rb at b
float sdTaper(float2 p, float2 a, float2 b, float ra, float rb) {
    float2 pa = p - a;
    float2 ba = b - a;
    float h = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
    return length(pa - ba * h) - mix(ra, rb, h);
}
float sdTri(float2 p, float2 a, float2 b, float2 c) {
    float2 e0 = b - a; float2 e1 = c - b; float2 e2 = a - c;
    float2 v0 = p - a; float2 v1 = p - b; float2 v2 = p - c;
    float2 pq0 = v0 - e0 * clamp(dot(v0, e0) / dot(e0, e0), 0.0, 1.0);
    float2 pq1 = v1 - e1 * clamp(dot(v1, e1) / dot(e1, e1), 0.0, 1.0);
    float2 pq2 = v2 - e2 * clamp(dot(v2, e2) / dot(e2, e2), 0.0, 1.0);
    float s = sign(e0.x * e2.y - e0.y * e2.x);
    float2 d = min(min(float2(dot(pq0, pq0), s * (v0.x * e0.y - v0.y * e0.x)),
                       float2(dot(pq1, pq1), s * (v1.x * e1.y - v1.y * e1.x))),
                       float2(dot(pq2, pq2), s * (v2.x * e2.y - v2.y * e2.x)));
    return -sqrt(d.x) * sign(d.y);
}
float sdStar(float2 p, float r, float inner) {
    float a = atan(p.x, -p.y);
    float k = 0.5 + 0.5 * cos(a * 5.0);
    return length(p) - r * mix(inner, 1.0, k * k * k);
}
float smin(float a, float b, float k) {
    float h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0);
    return mix(b, a, h) - k * h * (1.0 - h);
}

// coverage of a distance field, anti-aliased over about a pixel
float fill(float d, float aa) { return smoothstep(aa, -aa, d); }
float glow(float d, float k) { return exp(-max(d, 0.0) * k); }
float easeOut(float t) { t = clamp(t, 0.0, 1.0); return 1.0 - (1.0 - t) * (1.0 - t) * (1.0 - t); }
float easeInOut(float t) { t = clamp(t, 0.0, 1.0); return t * t * (3.0 - 2.0 * t); }
float easeBack(float t) {
    t = clamp(t, 0.0, 1.0);
    float c = 1.70158;
    float u = t - 1.0;
    return 1.0 + (c + 1.0) * u * u * u + c * u * u;
}
// 1 on the beat, falling away over about [k]^-1 seconds
float pulse(float k) { return exp(-uBeat * k); }

half3 paint(half3 under, half3 col, float a) { return mix(under, col, half(clamp(a, 0.0, 1.0))); }
half3 hex(float r, float g, float b) { return half3(r, g, b) / 255.0; }

// how much a ripple is lighting the spot q (screen 0..1 coordinates): a ring
// spreading from where it started, fading over [life] seconds
float rippleAt(float4 r, float2 q, float aspect, float life) {
    if (r.w <= 0.0 || r.z > life) return 0.0;
    float d = length((q - r.xy) * float2(aspect, 1.0));
    float rad = r.z * 0.35;
    float e = (d - rad) * 28.0;
    float ring = exp(-e * e);
    return ring * (1.0 - r.z / life) * r.w;
}
float ripples(float2 q, float aspect, float life) {
    return rippleAt(uR0, q, aspect, life) + rippleAt(uR1, q, aspect, life)
         + rippleAt(uR2, q, aspect, life) + rippleAt(uR3, q, aspect, life);
}
// age of the newest ripple, and where it started
float4 newest() {
    float4 r = uR0;
    if (uR1.w > 0.0 && uR1.z < r.z) r = uR1;
    if (uR2.w > 0.0 && uR2.z < r.z) r = uR2;
    if (uR3.w > 0.0 && uR3.z < r.z) r = uR3;
    return r;
}

half3 grain(half3 c, float2 fc, float k) {
    return c + half((hash(fc + fract(uTime) * 91.0) - 0.5) * k);
}
half3 vignette(half3 c, float2 p, float aspect, float k) {
    float v = 1.0 - k * dot(p * float2(1.0 / max(aspect, 0.3), 1.0), p * float2(1.0 / max(aspect, 0.3), 1.0));
    return c * half(clamp(v, 0.0, 1.0));
}
"""
