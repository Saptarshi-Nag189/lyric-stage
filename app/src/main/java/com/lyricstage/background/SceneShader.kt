package com.lyricstage.background

/**
 * Song scenes: one shader, the scene chosen by [uScene] (the [com.lyricstage.core.stage.Scene]
 * ordinal). Each is drawn over the liquid background in the song's own colours and returns
 * premultiplied colour, so it only ever adds light or a soft shade. Every loop is capped,
 * and the layer renders at half resolution: a scene costs a fraction of the field itself.
 *
 * [uBeat] is seconds since the last word or beat ripple, for the pulses; [uLine] seconds
 * since the last new line, for the sweeps.
 */
internal const val SCENE_AGSL = """
uniform float2 uRes;
uniform float uTime;
uniform float uScene;
uniform float uBeat;
uniform float uLine;
uniform half3 uC0;
uniform half3 uC1;
uniform half3 uC2;
uniform half3 uBase;
uniform shader uArt;
uniform float2 uArtSize;

float hash(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + float2(1.0, 0.0)), u.x),
               mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), u.x), u.y);
}

half3 light(half3 c, float k) { return mix(c, half3(1.0), half(k)); }

// a field of soft round particles in cells, drifting by vel; the workhorse of snow,
// embers, fireflies and stars
float particles(float2 uv, float cells, float2 vel, float size, float seed, float sway) {
    float2 q = uv * cells + vel * uTime;
    float2 id = floor(q);
    float2 f = fract(q) - 0.5;
    float r = hash(id + seed);
    if (r < 0.55) return 0.0;
    float2 c = float2(hash(id + seed + 3.1) - 0.5, hash(id + seed + 7.7) - 0.5) * 0.6;
    c.x += sway * sin(uTime * (0.6 + r) + r * 6.28) * 0.2;
    float d = length(f - c);
    return smoothstep(size, 0.0, d) * (0.5 + 0.5 * r);
}

half4 racing(float2 uv, float aspect) {
    float2 v = float2(0.5, 0.42);
    float2 d = (uv - v) * float2(aspect, 1.0);
    float a = atan(d.y, d.x);
    float rr = length(d);
    float bins = 48.0;
    float cell = floor((a + 3.1416) / 6.2832 * bins);
    float r = hash(float2(cell, 2.0));
    float across = abs(fract((a + 3.1416) / 6.2832 * bins) - 0.5);
    float s = fract(rr * 1.4 - uTime * (0.9 + r * 1.3) + r * 7.0);
    float streak = smoothstep(0.0, 0.03, s) * smoothstep(0.3, 0.03, s) * step(0.5, r)
                 * smoothstep(0.12, 0.6, rr) * smoothstep(0.09, 0.0, across);
    half3 col = light(uC0, 0.45);
    float alpha = streak * 0.45;
    // a checkered band sweeps across as each line begins
    if (uLine < 1.4) {
        float pos = uLine / 1.4 * 1.5 - 0.25;
        float inBand = smoothstep(0.07, 0.05, abs(uv.x - pos));
        float check = mod(floor(uv.y * 26.0) + floor((uv.x - pos) * 26.0), 2.0);
        float k = inBand * (1.0 - uLine / 1.4) * 0.22;
        col = mix(col, half3(check), half(k / max(alpha + k, 0.001)));
        alpha = alpha + k;
    }
    // the rev: the edges flare on a beat
    float rev = exp(-uBeat * 5.0) * smoothstep(0.35, 0.8, rr) * 0.18;
    col = mix(col, light(uC1, 0.3), half(rev / max(alpha + rev, 0.001)));
    alpha += rev;
    return half4(col * half(alpha), half(alpha));
}

half4 vhs(float2 uv, float2 fc) {
    // fine scanlines shade, a tracking band drifts, the bottom warms to an 80s sunset
    float scan = 0.10 * (0.5 + 0.5 * sin(fc.y * 3.1416 / 1.5));
    float y0 = fract(uTime * 0.06);
    float band = exp(-pow((uv.y - y0) * 28.0, 2.0)) * (0.5 + 0.5 * hash(float2(floor(uv.y * 240.0), floor(uTime * 24.0))));
    float sunset = smoothstep(0.5, 1.0, uv.y) * 0.16;
    half3 warm = mix(light(uC0, 0.2), half3(1.0, 0.35, 0.6), 0.5);
    half3 col = half3(0.0) * half(scan) + half3(1.0) * half(band * 0.12) + warm * half(sunset);
    float alpha = scan + band * 0.12 + sunset;
    return half4(col, half(min(alpha, 0.6)));
}

half4 synthwave(float2 uv, float aspect) {
    float horizon = 0.64;
    half3 col = half3(0.0);
    float alpha = 0.0;
    // the sun, striped across its lower half
    float2 sc = (uv - float2(0.5, horizon - 0.02)) * float2(aspect, 1.0);
    float sd = length(sc);
    if (uv.y < horizon && sd < 0.24) {
        float stripe = step(0.0, sc.y) * step(fract(sc.y * 34.0), (sc.y / 0.24) * 0.9);
        float k = (1.0 - stripe) * smoothstep(0.24, 0.235, sd);
        half3 sun = mix(light(uC0, 0.35), half3(1.0, 0.3, 0.55), half(clamp(sc.y / 0.24 + 0.5, 0.0, 1.0)));
        col += sun * half(k * 0.55);
        alpha += k * 0.55;
    }
    // the neon grid rolling toward you below the horizon
    if (uv.y > horizon) {
        float z = 0.14 / (uv.y - horizon + 0.002);
        float x = (uv.x - 0.5) * z * aspect;
        float gx = abs(fract(x * 1.6) - 0.5);
        float gz = abs(fract(z * 0.9 + uTime * 0.55) - 0.5);
        float w = clamp(0.02 * z, 0.01, 0.25);
        float line = max(smoothstep(w, 0.0, gx), smoothstep(w * 1.4, 0.0, gz));
        float fade = smoothstep(0.0, 0.25, uv.y - horizon);
        float k = line * fade * 0.5;
        col += light(uC1, 0.4) * half(k);
        alpha += k;
    }
    return half4(col, half(min(alpha, 0.85)));
}

half4 rain(float2 uv, float aspect) {
    float alpha = 0.0;
    for (int l = 0; l < 3; l++) {
        float n = 26.0 + float(l) * 18.0;
        float colx = floor(uv.x * n);
        float r = hash(float2(colx, float(l) + 1.0));
        float y = fract(uv.y * (0.35 + 0.15 * float(l)) - uTime * (1.1 + r) + r * 10.0);
        float across = abs(fract(uv.x * n) - 0.5);
        float streak = step(0.6, r) * smoothstep(0.06, 0.0, across) * smoothstep(0.0, 0.05, y) * smoothstep(0.3, 0.05, y);
        alpha += streak * (0.22 - 0.05 * float(l));
    }
    // drops resting on the glass
    float drops = particles(uv * float2(aspect, 1.0), 9.0, float2(0.0, -0.03), 0.07, 5.0, 0.0);
    alpha += drops * 0.25;
    half3 col = light(uC0, 0.65);
    return half4(col * half(alpha), half(alpha));
}

half4 snow(float2 uv, float aspect) {
    float alpha = 0.0;
    for (int l = 0; l < 3; l++) {
        float cells = 7.0 + float(l) * 5.0;
        alpha += particles(uv * float2(aspect, 1.0), cells, float2(0.0, -(0.25 + 0.15 * float(l))), 0.10 - 0.02 * float(l), float(l) * 11.0, 1.0) * (0.75 - 0.18 * float(l));
    }
    return half4(half3(1.0) * half(alpha), half(alpha));
}

half4 petals(float2 uv, float aspect) {
    float alpha = 0.0;
    for (int l = 0; l < 2; l++) {
        float2 q = uv * float2(aspect, 1.0) * (5.0 + float(l) * 3.0) + float2(sin(uTime * 0.3 + float(l)) * 0.6, -uTime * (0.25 + 0.1 * float(l)));
        float2 id = floor(q);
        float r = hash(id + float(l) * 9.0);
        if (r > 0.5) {
            float2 f = fract(q) - 0.5 - float2(hash(id + 3.0) - 0.5, hash(id + 8.0) - 0.5) * 0.5;
            float ang = uTime * (0.8 + r) + r * 6.28;
            float2 rf = float2(f.x * cos(ang) - f.y * sin(ang), f.x * sin(ang) + f.y * cos(ang));
            float d = length(rf * float2(1.0, 2.2));
            alpha += smoothstep(0.16, 0.10, d) * 0.6;
        }
    }
    half3 col = mix(light(uC0, 0.5), half3(1.0, 0.75, 0.82), 0.6);
    return half4(col * half(alpha), half(alpha));
}

half4 fireflies(float2 uv, float aspect) {
    float glow = 0.0;
    for (int i = 0; i < 18; i++) {
        float fi = float(i);
        float2 base = float2(hash(float2(fi, 1.0)), hash(float2(fi, 2.0)));
        float2 pos = base + 0.06 * float2(sin(uTime * (0.3 + base.x) + fi), cos(uTime * (0.25 + base.y) + fi * 1.3));
        float2 d = (uv - pos) * float2(aspect, 1.0);
        float pulse = 0.4 + 0.6 * pow(0.5 + 0.5 * sin(uTime * (1.2 + base.y) + fi * 2.1), 3.0);
        glow += exp(-dot(d, d) * 900.0) * pulse;
    }
    half3 col = mix(half3(1.0, 0.85, 0.35), light(uC0, 0.4), 0.3);
    float a = min(glow, 1.0) * 0.8;
    return half4(col * half(a), half(a));
}

half4 gems(float2 uv, float aspect) {
    float2 q = uv * float2(aspect, 1.0) * 7.0;
    float2 id = floor(q);
    float r = hash(id);
    if (r < 0.62) return half4(0.0);
    float2 f = fract(q) - 0.5 - float2(hash(id + 2.0) - 0.5, hash(id + 5.0) - 0.5) * 0.6;
    float tw = pow(max(0.0, sin(uTime * (1.5 + r * 2.0) + r * 40.0)), 10.0) + exp(-uBeat * 4.0) * step(0.85, r);
    float star = exp(-abs(f.x) * 60.0) * exp(-abs(f.y) * 9.0) + exp(-abs(f.y) * 60.0) * exp(-abs(f.x) * 9.0);
    float a = min(star * tw, 1.0) * 0.85;
    half3 col = light(uC0, 0.7);
    return half4(col * half(a), half(a));
}

half4 starfield(float2 uv, float aspect) {
    float alpha = 0.0;
    for (int l = 0; l < 3; l++) {
        float cells = 14.0 + float(l) * 10.0;
        float s = particles(uv * float2(aspect, 1.0), cells, float2(0.03 + 0.02 * float(l), 0.01), 0.05, float(l) * 17.0, 0.0);
        alpha += s * (0.9 - 0.25 * float(l));
    }
    alpha *= 0.75 + 0.5 * exp(-uBeat * 4.0);
    return half4(light(uC1, 0.75) * half(alpha), half(min(alpha, 1.0)));
}

half4 embers(float2 uv, float aspect) {
    float alpha = 0.0;
    for (int l = 0; l < 2; l++) {
        float cells = 10.0 + float(l) * 7.0;
        float e = particles(uv * float2(aspect, 1.0), cells, float2(0.0, 0.35 + 0.2 * float(l)), 0.06, float(l) * 23.0, 1.2);
        alpha += e * (0.8 - 0.3 * float(l)) * (0.6 + 0.4 * sin(uTime * 9.0 + uv.x * 40.0));
    }
    alpha *= smoothstep(0.0, 0.6, uv.y);
    half3 col = mix(half3(1.0, 0.5, 0.15), light(uC0, 0.3), 0.25);
    return half4(col * half(alpha), half(clamp(alpha, 0.0, 1.0)));
}

half4 disco(float2 uv, float aspect) {
    float alpha = 0.0;
    half3 col = half3(0.0);
    for (int i = 0; i < 14; i++) {
        float fi = float(i);
        float a = fi * 2.399 + uTime * 0.35;
        float h = hash(float2(fi, 4.0));
        float2 pos = float2(0.5 + 0.55 * cos(a) * (0.4 + 0.6 * h), 0.45 + 0.5 * sin(a * 0.8 + h) * (0.5 + 0.5 * h));
        float2 d = (uv - pos) * float2(aspect, 1.0);
        float k = smoothstep(0.06, 0.035, length(d)) * 0.35;
        float m = mod(fi, 3.0);
        half3 c = m < 0.5 ? uC0 : (m < 1.5 ? uC1 : uC2);
        col += light(c, 0.5) * half(k);
        alpha += k;
    }
    return half4(col, half(min(alpha, 0.7)));
}

half4 waves(float2 uv) {
    float alpha = 0.0;
    half3 col = half3(0.0);
    for (int i = 0; i < 5; i++) {
        float fi = float(i);
        float y = 0.72 + fi * 0.055 + 0.022 * sin(uv.x * (6.0 + fi) + uTime * (0.7 + fi * 0.2) + fi);
        float k = exp(-pow((uv.y - y) * 140.0, 2.0)) * (0.45 - fi * 0.05);
        col += light(fi < 2.0 ? uC1 : uC2, 0.45) * half(k);
        alpha += k;
    }
    return half4(col, half(min(alpha, 0.8)));
}

half4 fog(float2 uv, float aspect) {
    float2 m = (uv - float2(0.78, 0.16)) * float2(aspect, 1.0);
    float moon = smoothstep(0.075, 0.07, length(m)) * 0.55 + exp(-dot(m, m) * 25.0) * 0.25;
    float2 q = uv * float2(aspect, 1.0) * 2.6 + float2(uTime * 0.05, 0.0);
    float n = noise(q) * 0.6 + noise(q * 2.1 + 3.0) * 0.4;
    float mist = smoothstep(0.3, 1.0, uv.y) * smoothstep(0.35, 0.8, n) * 0.4;
    half3 col = half3(1.0) * half(moon) + light(mix(uBase, uC0, 0.3), 0.55) * half(mist);
    float alpha = min(moon + mist, 0.85);
    return half4(col, half(alpha));
}

half4 albumEcho(float2 uv, float aspect) {
    if (uArtSize.x < 2.0) return half4(0.0);
    float2 p = (uv - 0.5) * float2(aspect, 1.0);
    float ang = uTime * 0.025;
    float2 q = float2(p.x * cos(ang) - p.y * sin(ang), p.x * sin(ang) + p.y * cos(ang));
    float breathe = 1.15 - 0.06 * exp(-uBeat * 3.0);
    float2 a = (q / breathe + 0.5) * uArtSize;
    half3 col = uArt.eval(clamp(a, float2(0.5), uArtSize - 0.5)).rgb;
    float k = smoothstep(0.75, 0.2, length(p)) * 0.38;
    return half4(col * half(k), half(k));
}

half4 main(float2 fc) {
    float2 uv = fc / uRes;
    float aspect = uRes.x / uRes.y;
    int s = int(uScene + 0.5);
    if (s == 0) return racing(uv, aspect);
    if (s == 1) return vhs(uv, fc);
    if (s == 2) return synthwave(uv, aspect);
    if (s == 3) return rain(uv, aspect);
    if (s == 4) return snow(uv, aspect);
    if (s == 5) return petals(uv, aspect);
    if (s == 6) return fireflies(uv, aspect);
    if (s == 7) return gems(uv, aspect);
    if (s == 8) return starfield(uv, aspect);
    if (s == 9) return embers(uv, aspect);
    if (s == 10) return disco(uv, aspect);
    if (s == 11) return waves(uv);
    if (s == 12) return fog(uv, aspect);
    return albumEcho(uv, aspect);
}
"""
