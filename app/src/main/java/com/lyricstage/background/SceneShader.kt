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
uniform float uFlag;
uniform float uBands;
uniform float uEmblem;
uniform float uEmblemX;
uniform half3 uF0;
uniform half3 uF1;
uniform half3 uF2;
uniform half3 uEC;

// an even spread from 0 to 1, integer lattice points included
float hash(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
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
    float band = exp(-((uv.y - y0) * 28.0) * ((uv.y - y0) * 28.0)) * (0.5 + 0.5 * hash(float2(floor(uv.y * 240.0), floor(uTime * 24.0))));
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
    // the sun, sitting on the horizon, its lower half cut by stripes that widen downward
    float R = min(0.2, 0.36 * aspect);
    float2 sc = (uv - float2(0.5, horizon - R * 0.55)) * float2(aspect, 1.0);
    float sd = length(sc);
    if (uv.y < horizon && sd < R) {
        float y = sc.y / R;
        float gap = step(0.0, y) * step(fract(y * 7.0), y * 0.75);
        float k = (1.0 - gap) * smoothstep(R, R * 0.97, sd);
        half3 sun = mix(half3(1.0, 0.82, 0.35), mix(half3(1.0, 0.25, 0.55), light(uC0, 0.2), 0.3), half(clamp(y * 0.5 + 0.5, 0.0, 1.0)));
        col += sun * half(k * 0.6);
        alpha += k * 0.6;
    }
    // the neon grid rolling toward you below the horizon
    if (uv.y > horizon) {
        float z = 0.14 / (uv.y - horizon + 0.002);
        float x = (uv.x - 0.5) * z * aspect;
        float gx = abs(fract(x * 6.0) - 0.5);
        float gz = abs(fract(z * 3.0 + uTime * 1.2) - 0.5);
        float w = clamp(0.03 + 0.02 * z, 0.03, 0.35);
        float line = max(smoothstep(w, 0.0, gx), smoothstep(w, 0.0, gz));
        float fade = smoothstep(0.0, 0.12, uv.y - horizon);
        float k = line * fade * 0.6 + exp(-(uv.y - horizon) * 40.0) * 0.3;
        col += light(uC1, 0.45) * half(k);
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
        float k = exp(-((uv.y - y) * 140.0) * ((uv.y - y) * 140.0)) * (0.45 - fi * 0.05);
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

half4 over(half4 top, half4 bot) { return top + bot * (1.0 - top.a); }

float seg(float2 p, float2 a, float2 b) {
    float2 pa = p - a;
    float2 ba = b - a;
    float h = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
    return length(pa - ba * h);
}

// pencil hatching in shaded patches that redraws itself eight times a second, the way a
// rotoscoped video boils; a sketched frame wobbles round the edge
half4 sketch(float2 uv, float aspect) {
    float boil = floor(uTime * 8.0);
    float2 j = float2(hash(float2(boil, 1.0)), hash(float2(boil, 2.0))) * 0.004;
    float2 q = (uv + j) * float2(aspect, 1.0);
    float shadeN = noise(q * 2.2 + float2(uTime * 0.04, 0.0));
    float wob = noise(q * 9.0 + boil) * 1.6;
    float v1 = (q.x * 0.8 + q.y * 0.6) * 70.0 + wob;
    float v2 = (q.x * 0.8 - q.y * 0.6) * 70.0 + wob;
    float h1 = smoothstep(0.16, 0.04, abs(fract(v1) - 0.5)) * smoothstep(0.56, 0.66, shadeN);
    float h2 = smoothstep(0.16, 0.04, abs(fract(v2) - 0.5)) * smoothstep(0.7, 0.8, shadeN);
    float e = min(min(uv.x, 1.0 - uv.x) * aspect, min(uv.y, 1.0 - uv.y));
    float frame = smoothstep(0.006, 0.0, abs(e - 0.035 - noise(q * 6.0 + boil) * 0.01));
    float a = max(max(h1, h2) * 0.38, frame * 0.35);
    return half4(half3(1.0) * half(a), half(a));
}

// a floor of square tiles in perspective, lighting up in turn and brighter on the beat
half4 tiles(float2 uv, float aspect) {
    float horizon = 0.56;
    if (uv.y <= horizon) return half4(0.0);
    float z = 0.12 / (uv.y - horizon);
    float x = (uv.x - 0.5) * z * aspect;
    float2 g = float2(x * 18.0, z * 7.0);
    float2 id = floor(g);
    float2 f = fract(g);
    float inside = smoothstep(0.0, 0.05, f.x) * smoothstep(1.0, 0.95, f.x) * smoothstep(0.0, 0.05, f.y) * smoothstep(1.0, 0.95, f.y);
    float step2 = floor(uTime * 2.0);
    float lit = step(0.55, hash(id + step2));
    float pulse = 0.45 + 0.55 * exp(-uBeat * 3.0);
    float fade = smoothstep(0.0, 0.1, uv.y - horizon);
    float k = (lit * pulse * 0.5 + 0.06) * inside * fade;
    float m = mod(id.x + id.y, 3.0);
    half3 c = m < 0.5 ? uC0 : (m < 1.5 ? uC1 : uC2);
    half3 col = light(c, 0.55);
    return half4(col * half(k), half(k));
}

// big soft panels slowly running through the song's colours
half4 lightbox(float2 uv, float aspect) {
    float2 g = uv * float2(3.0, 4.0);
    float2 id = floor(g);
    float2 f = fract(g) - 0.5;
    float2 sz = float2(0.42, 0.42);
    float2 d = abs(f) - sz;
    float box = length(max(d, 0.0)) + min(max(d.x, d.y), 0.0);
    float body = smoothstep(0.02, -0.02, box);
    float glow = exp(-max(box, 0.0) * 18.0) * 0.5;
    float k1 = 0.5 + 0.5 * sin(uTime * 0.4 + id.x * 1.7 + id.y * 2.3);
    float k2 = 0.5 + 0.5 * sin(uTime * 0.27 + id.x * 2.9 + id.y * 0.7);
    half3 col = light(mix(mix(uC0, uC1, half(k1)), uC2, half(k2 * 0.6)), 0.35);
    float a = body * 0.26 + glow * 0.12;
    return half4(col * half(a), half(a));
}

// stage beams from the rig above, swinging through haze, flaring on the beat
half4 spotlights(float2 uv, float aspect) {
    float2 p = uv * float2(aspect, 1.0);
    float haze = 0.6 + 0.4 * noise(p * 4.0 + float2(uTime * 0.2, 0.0));
    float pulse = 0.75 + 0.5 * exp(-uBeat * 3.0);
    half3 col = half3(0.0);
    float alpha = 0.0;
    for (int i = 0; i < 4; i++) {
        float fi = float(i);
        float2 o = float2((0.15 + fi * 0.233) * aspect, -0.05);
        float ang = 0.38 * sin(uTime * (0.45 + fi * 0.07) + fi * 1.3);
        float2 dir = float2(sin(ang), cos(ang));
        float2 d = p - o;
        float along = dot(d, dir);
        float perp = abs(dot(d, float2(dir.y, -dir.x)));
        float w = 0.03 + max(along, 0.0) * 0.2;
        float k = smoothstep(w, w * 0.25, perp) * step(0.0, along) * exp(-along * 0.8) * haze * pulse * 0.3;
        half3 c = fi < 1.0 ? uC0 : (fi < 2.0 ? uC1 : (fi < 3.0 ? uC2 : uC0));
        col += light(c, 0.6) * half(k);
        alpha += k;
    }
    return half4(col, half(min(alpha, 0.7)));
}

// a flock gliding across, wings beating; [tint] is their colour
half4 birds(float2 uv, float aspect, half3 tint) {
    float alpha = 0.0;
    for (int i = 0; i < 9; i++) {
        float fi = float(i);
        float h = hash(float2(fi, 9.0));
        float2 pos = float2(fract(hash(float2(fi, 3.0)) + uTime * 0.025 * (1.0 + 0.4 * h)) * 1.3 - 0.15,
                            0.1 + 0.32 * h + 0.02 * sin(uTime * 0.5 + fi));
        float s = 0.016 + 0.012 * hash(float2(fi, 5.0));
        float2 q = (uv - pos) * float2(aspect, 1.0) / s;
        if (dot(q, q) < 4.0) {
            float fl = sin(uTime * 5.0 + fi * 1.7);
            float2 l1 = float2(-0.5, -0.25 - 0.3 * fl);
            float2 l2 = float2(-1.0, -0.05 - 0.6 * fl);
            float2 r1 = float2(0.5, l1.y);
            float2 r2 = float2(1.0, l2.y);
            float d = min(min(seg(q, float2(0.0), l1), seg(q, l1, l2)), min(seg(q, float2(0.0), r1), seg(q, r1, r2)));
            alpha = max(alpha, smoothstep(0.16, 0.05, d) * 0.7);
        }
    }
    return half4(tint * half(alpha), half(alpha));
}

// warm rays turning slowly from a sun just off the top right corner
half4 sunrays(float2 uv, float aspect) {
    float2 d = (uv - float2(1.02, -0.04)) * float2(aspect, 1.0);
    float a = atan(d.y, d.x);
    float r = length(d);
    float r1 = 0.5 + 0.5 * sin(a * 13.0 + uTime * 0.2);
    float r2 = 0.5 + 0.5 * sin(a * 21.0 - uTime * 0.13);
    float rays = (r1 * r2) * (r1 * r2) * exp(-r * 1.2) * 0.4;
    float glow = exp(-r * 4.0) * 0.55;
    half3 col = mix(half3(1.0, 0.85, 0.55), light(uC0, 0.45), 0.3);
    float k = min(rays + glow, 0.8);
    return half4(col * half(k), half(k));
}

// the cloth: a wave travelling from the hoist to the fly, the bands bent with it and lit
// on the crests. Returns the flag coordinate and the light on it.
float3 cloth(float2 uv) {
    float ph = uv.x * 5.0 + uv.y * 1.5 - uTime * 1.6;
    float amp = 0.01 + 0.02 * uv.x;
    return float3(uv.x, uv.y + sin(ph) * amp, 0.8 + 0.2 * cos(ph));
}

half3 band(float i) { return i < 0.5 ? uF0 : (i < 1.5 ? uF1 : uF2); }

// a five-point star of radius r
float star(float2 c, float r) {
    float a = atan(c.x, -c.y);
    float k = 0.5 + 0.5 * cos(a * 5.0);
    return step(length(c), r * mix(0.42, 1.0, k * k * k));
}

// the Ashoka Chakra: a rim and 24 spokes, turning; returns coverage
float chakra(float2 c, float R) {
    float r = length(c);
    float rim = smoothstep(R * 0.07, R * 0.03, abs(r - R * 0.93));
    float hub = smoothstep(R * 0.17, R * 0.13, r);
    float a = atan(c.y, c.x) + uTime * 0.35;
    float sp = abs(fract(a / 6.2832 * 24.0) - 0.5) * 6.2832 / 24.0 * r;
    float spoke = smoothstep(R * 0.035, R * 0.01, sp) * step(r, R * 0.9);
    float dots = smoothstep(R * 0.035, R * 0.02, length(float2(r - R * 0.84, sp)));
    return clamp(max(max(rim, hub), max(spoke, dots)), 0.0, 1.0);
}

half3 flagColour(float2 p, float aspect) {
    int lay = int(uFlag + 0.5);
    float2 q = (p - 0.5) * float2(aspect, 1.0);
    if (lay == 0) return band(min(floor(p.y * uBands), uBands - 1.0));
    if (lay == 1) return band(min(floor(p.x * uBands), uBands - 1.0));
    if (lay == 2) {
        // stripes and a canton of stars
        if (p.x < 0.42 && p.y < 7.0 / 13.0) {
            float2 g = float2(p.x / 0.42 * 6.0, p.y / (7.0 / 13.0) * 5.0);
            float2 f = (fract(g) - 0.5) * float2(0.42 / 6.0 * aspect, 7.0 / 13.0 / 5.0);
            return star(f, 0.32 * min(0.42 / 6.0 * aspect, 7.0 / 65.0)) > 0.5 ? uF1 : uF2;
        }
        return mod(floor(p.y * 13.0), 2.0) < 0.5 ? uF0 : uF1;
    }
    if (lay == 3) {
        // the union: white and red saltires, white and red crosses, on blue
        float2 a = abs(q);
        float diag = abs(abs(p.x - 0.5) - abs(p.y - 0.5));
        half3 c = uF0;
        if (diag < 0.05) c = uF1;
        if (diag < 0.018) c = uF2;
        if (a.x < 0.1 || a.y < 0.1) c = uF1;
        if (a.x < 0.06 || a.y < 0.06) c = uF2;
        return c;
    }
    // a band at the hoist
    return p.x < 0.25 ? uF1 : uF0;
}

half3 emblem(float2 p, float aspect, half3 under) {
    int em = int(uEmblem + 0.5);
    if (em == 0) return under;
    float2 c = (p - float2(uEmblemX, 0.5)) * float2(aspect, 1.0);
    float R = 0.19 * min(aspect, 1.6);
    if (em == 1) return length(c) < R ? uEC : under;
    if (em == 2) {
        float Rc = min(0.125, 0.2 * aspect);
        return mix(under, uEC, half(chakra(c, Rc)));
    }
    if (em == 3) {
        // a leaf of eleven points on a short stem
        float a = atan(c.x, -c.y);
        float edge = R * 0.8 * (0.62 + 0.38 * pow(abs(cos(a * 5.5)), 3.0));
        float stem = step(abs(c.x), R * 0.04) * step(0.0, c.y) * step(c.y, R * 0.95);
        return (length(c) < edge || stem > 0.5) ? uEC : under;
    }
    // crescent and star
    float cres = step(length(c), R * 0.8) * step(R * 0.68, length(c - float2(R * 0.22, -R * 0.16)));
    float st = star(c - float2(R * 0.35, -R * 0.3), R * 0.22);
    return max(cres, st) > 0.5 ? uEC : under;
}

half4 flagScene(float2 uv, float aspect) {
    float3 w = cloth(uv);
    half3 col = emblem(w.xy, aspect, flagColour(w.xy, aspect)) * half(w.z);
    float a = 0.36;
    half4 f = half4(col * half(a), half(a));
    return over(birds(uv, aspect, half3(1.0)), f);
}

// a peacock feather rising from [base], leaning [lean] radians, [len] long
half4 feather(float2 p, float2 base, float lean, float len) {
    float2 dir = float2(sin(lean), -cos(lean));
    float2 d = p - base;
    float s = dot(d, dir);
    float n = dot(d, float2(-dir.y, dir.x));
    if (s < 0.0 || s > len * 1.05) return half4(0.0);
    float t = s / len;
    half4 outc = half4(0.0);
    // the shaft
    float shaft = smoothstep(0.004, 0.0015, abs(n)) * 0.7;
    outc = half4(half3(0.85, 0.8, 0.6) * half(shaft), half(shaft));
    // the barbs: fine strands swept toward the tip, widest near the eye
    float w = 0.075 * sin(3.1416 * clamp(t * 1.05, 0.0, 1.0)) * smoothstep(0.1, 0.35, t);
    if (abs(n) < w) {
        float strand = smoothstep(0.25, 0.0, abs(fract((s * 0.55 - abs(n)) * 140.0) - 0.5) - 0.2);
        float k = strand * 0.45 * smoothstep(w, w * 0.6, abs(n));
        half3 c = mix(half3(0.2, 0.55, 0.3), half3(0.75, 0.62, 0.3), half(t));
        outc = over(half4(c * half(k), half(k)), outc);
    }
    // the eye: navy heart, royal blue, teal, bronze, green
    float2 e = float2((s - len * 0.84) / 0.07, n / 0.05);
    float r = length(e);
    if (r < 1.2) {
        half3 c = r < 0.35 ? half3(0.04, 0.12, 0.36) : (r < 0.55 ? half3(0.12, 0.35, 0.88)
                : (r < 0.75 ? half3(0.12, 0.7, 0.65) : (r < 0.95 ? half3(0.8, 0.62, 0.25) : half3(0.24, 0.55, 0.24))));
        float k = smoothstep(1.2, 1.05, r) * 0.85;
        outc = over(half4(c * half(k), half(k)), outc);
    }
    return outc;
}

// India: the tricolour waving, the Ashoka Chakra turning in navy (brighter on the beat),
// marigold petals falling, and two peacock feathers swaying up from the bottom corners
half4 india(float2 uv, float aspect) {
    float3 w = cloth(uv);
    float2 p = w.xy;
    half3 col = p.y < 1.0 / 3.0 ? half3(1.0, 0.6, 0.2) : (p.y < 2.0 / 3.0 ? half3(1.0) : half3(0.075, 0.53, 0.03));
    float Rc = min(0.125, 0.2 * aspect);
    float2 c = (p - 0.5) * float2(aspect, 1.0);
    float ch = chakra(c, Rc);
    half3 navy = mix(half3(0.0, 0.0, 0.5), half3(0.25, 0.35, 1.0), half(exp(-uBeat * 4.0) * 0.6));
    col = mix(col, navy, half(ch)) * half(w.z);
    float a = 0.46;
    half4 outc = half4(col * half(a), half(a));

    // marigolds
    float pet = 0.0;
    float2 q = uv * float2(aspect, 1.0) * 6.0 + float2(sin(uTime * 0.3) * 0.5, -uTime * 0.3);
    float2 id = floor(q);
    float rr = hash(id + 31.0);
    half3 pc = half3(1.0, 0.6, 0.12);
    if (rr > 0.6) {
        float2 f = fract(q) - 0.5 - float2(hash(id + 3.0) - 0.5, hash(id + 8.0) - 0.5) * 0.5;
        float ang = uTime * (0.8 + rr) + rr * 6.28;
        float2 rf = float2(f.x * cos(ang) - f.y * sin(ang), f.x * sin(ang) + f.y * cos(ang));
        pet = smoothstep(0.13, 0.08, length(rf * float2(1.0, 1.8))) * 0.8;
        pc = rr > 0.8 ? half3(1.0, 0.78, 0.1) : half3(1.0, 0.5, 0.08);
    }
    outc = over(half4(pc * half(pet), half(pet)), outc);

    // feathers, in screen space with the height as the unit
    float2 sp = uv * float2(aspect, 1.0);
    float len = 0.4;
    half4 f1 = feather(sp, float2(0.0, 1.08), 0.42 + 0.06 * sin(uTime * 0.7), len);
    half4 f2 = feather(sp, float2(aspect, 1.08), -0.42 + 0.06 * sin(uTime * 0.7 + 1.9), len);
    return over(f2, over(f1, outc));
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
    if (s == 13) return albumEcho(uv, aspect);
    if (s == 14) return sketch(uv, aspect);
    if (s == 15) return tiles(uv, aspect);
    if (s == 16) return lightbox(uv, aspect);
    if (s == 17) return spotlights(uv, aspect);
    if (s == 18) return birds(uv, aspect, light(uC0, 0.75));
    if (s == 19) return sunrays(uv, aspect);
    if (s == 20) return flagScene(uv, aspect);
    return india(uv, aspect);
}
"""
