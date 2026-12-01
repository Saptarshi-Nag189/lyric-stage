package com.lyricstage.background.scenes

/**
 * A murmuration: thousands of starlings as one shape, folding and swirling across a
 * sunset over the marsh, reeds in silhouette in front. The flock tightens on the beat;
 * ripples send a shiver through it.
 */
internal const val BIRDS_AGSL = """
half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    half3 col = mix(hex(40.0, 40.0, 90.0), hex(250.0, 150.0, 110.0), half(smoothstep(-0.5, 0.25, p.y)));
    col = mix(col, hex(255.0, 210.0, 150.0), half(smoothstep(0.1, 0.25, p.y)));
    col += hex(255.0, 200.0, 140.0) * half(glow(sdCircle(p - float2(-HW * 0.3, 0.22), 0.04), 8.0) * 0.6);
    // the flock: an ellipse of birds that twists and folds over time
    float2 c = float2(HW * 0.25 * sin(uTime * 0.11), -0.24 + 0.04 * cos(uTime * 0.17));
    float rx = 0.14 + 0.06 * sin(uTime * 0.23);
    float ry = 0.06 + 0.03 * cos(uTime * 0.31);
    float tw = uTime * 0.2;
    float tight = 1.0 - 0.15 * pulse(3.0);
    float4 r = newest();
    float shiver = r.w > 0.0 ? (1.0 - clamp(r.z, 0.0, 1.0)) * 0.02 : 0.0;
    float dens = 0.0;
    for (int i = 0; i < 90; i++) {
        float fi = float(i);
        float a = hash1(fi) * 6.2832 + uTime * (0.2 + 0.3 * hash1(fi * 2.0));
        float rr = sqrt(hash1(fi * 3.0));
        float2 o = float2(cos(a) * rx, sin(a) * ry) * rr * tight;
        o = rot(sin(tw + o.x * 8.0) * 0.6) * o;
        o += (float2(noise(float2(fi, uTime * 0.5)), noise(float2(fi + 9.0, uTime * 0.5))) - 0.5) * (0.02 + shiver);
        float d = length(p - c - o);
        dens += smoothstep(0.0035, 0.001, d);
    }
    col = paint(col, hex(30.0, 20.0, 40.0), clamp(dens, 0.0, 1.0));
    // marsh water and reeds
    float wl = 0.3;
    if (p.y > wl) {
        half3 water = mix(hex(250.0, 170.0, 130.0), hex(60.0, 50.0, 90.0), half(smoothstep(wl, 0.5, p.y)));
        water += hex(255.0, 220.0, 170.0) * half(exp(-abs(p.x + HW * 0.3) * 20.0) * (0.3 + 0.3 * noise(float2(p.x * 40.0, p.y * 200.0 - uTime))) * smoothstep(0.5, wl, p.y));
        col = water;
    }
    float reeds = 1e3;
    for (int i = 0; i < 18; i++) {
        float fi = float(i);
        float x = (hash1(fi * 5.0) - 0.5) * 2.0 * HW;
        float h = 0.08 + 0.1 * hash1(fi * 7.0);
        float2 b = float2(x, 0.52);
        float2 t = b + float2(0.01 * sin(uTime + fi) + 0.02 * (hash1(fi) - 0.5), -h);
        reeds = min(reeds, sdTaper(p, b, t, 0.004, 0.001));
        if (hash1(fi * 9.0) > 0.5) reeds = min(reeds, sdCapsule(p, t + float2(0.0, 0.01), t + float2(0.0, 0.03), 0.004));
    }
    col = paint(col, hex(20.0, 14.0, 26.0), fill(reeds, aa));
    return half4(grain(col, fc, 0.03), 1.0);
}
"""

/**
 * Sunrise over the hills: ridge behind ridge fading into the morning haze, the sun lifting
 * behind the furthest one and throwing rays across the sky, mist lying in the valleys,
 * and a pair of birds crossing. Ripples brighten the rays.
 */
internal const val SUNRISE_AGSL = """
half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    float rise = 0.03 * easeOut(uIntro / 20.0);
    float2 sun = float2(HW * 0.1, 0.13 - rise);
    half3 col = mix(hex(34.0, 44.0, 96.0), hex(220.0, 130.0, 110.0), half(smoothstep(-0.5, 0.15, p.y)));
    float2 sp = p - sun;
    float ang = atan(sp.y, sp.x);
    float4 r = newest();
    float boost = 1.0 + (r.w > 0.0 ? (1.0 - clamp(r.z, 0.0, 1.0)) * 0.6 : 0.0);
    float rays = pow(0.5 + 0.5 * sin(ang * 14.0 + uTime * 0.1), 3.0) * (0.6 + 0.4 * noise(float2(ang * 6.0, uTime * 0.2)));
    col += hex(255.0, 210.0, 150.0) * half(rays * exp(-length(sp) * 3.5) * 0.3 * boost * step(sp.y, 0.02));
    col += hex(255.0, 220.0, 150.0) * half(glow(sdCircle(sp, 0.05), 7.0) * 0.7);
    col = paint(col, hex(255.0, 250.0, 220.0), fill(sdCircle(sp, 0.05), aa));
    // ridges, far to near, each darker and bluer-green, with mist between
    for (int i = 0; i < 4; i++) {
        float fi = float(i);
        float y0 = 0.1 + fi * 0.08;
        float ridge = y0 - 0.04 * (1.0 - fi * 0.15) * sin(p.x * (5.0 + fi * 2.0) + fi * 1.7) - 0.02 * fbm(float2(p.x * (6.0 + fi * 3.0), fi));
        half3 rc = mix(hex(130.0, 100.0, 140.0), hex(24.0, 34.0, 44.0), half(fi / 3.0));
        col = paint(col, rc, smoothstep(ridge, ridge + aa, p.y));
        float mist = smoothstep(ridge + 0.06, ridge, p.y) * smoothstep(ridge - 0.01, ridge + 0.02, p.y) * fbm(float2(p.x * 4.0 + uTime * 0.03 * (fi + 1.0), fi * 3.0));
        col = mix(col, hex(255.0, 230.0, 210.0), half(mist * 0.4 * (1.0 - fi * 0.2)));
    }
    for (int i = 0; i < 2; i++) {
        float fi = float(i);
        float x = mod(uTime * 0.03 + fi * 0.4, 1.0) * (2.0 * HW + 0.2) - HW - 0.1;
        float2 g = p - float2(x, -0.2 + fi * 0.04);
        float flap = 0.005 * sin(uTime * 6.0 + fi * 2.0);
        float d = min(sdSeg(g, float2(0.0), float2(-0.014, -0.005 - flap)), sdSeg(g, float2(0.0), float2(0.014, -0.005 - flap)));
        col = paint(col, hex(40.0, 40.0, 60.0), smoothstep(0.002, 0.001, d));
    }
    return half4(grain(col, fc, 0.025), 1.0);
}
"""

/**
 * A national flag on a pole against a bright sky, cloth rippling in the wind with real
 * folds of light and shade, birds wheeling past. Ripples send a gust through the cloth.
 */
internal const val FLAG_AGSL = """
uniform float uFlag;
uniform float uBands;
uniform float uEmblem;
uniform float uEmblemX;
uniform half3 uF0;
uniform half3 uF1;
uniform half3 uF2;
uniform half3 uEC;

half3 band(float i) { return i < 0.5 ? uF0 : (i < 1.5 ? uF1 : uF2); }
float starMask(float2 c, float r) { return step(sdStar(c, r, 0.42), 0.0); }
float chakra(float2 c, float R) {
    float r = length(c);
    float rim = smoothstep(R * 0.07, R * 0.03, abs(r - R * 0.93));
    float hub = smoothstep(R * 0.17, R * 0.13, r);
    float a = atan(c.y, c.x) + uTime * 0.35;
    float sp = abs(fract(a / 6.2832 * 24.0) - 0.5) * 6.2832 / 24.0 * r;
    float spoke = smoothstep(R * 0.035, R * 0.01, sp) * step(r, R * 0.9);
    return clamp(max(max(rim, hub), spoke), 0.0, 1.0);
}
half3 flagColour(float2 p, float aspect) {
    int lay = int(uFlag + 0.5);
    float2 q = (p - 0.5) * float2(aspect, 1.0);
    if (lay == 0) return band(min(floor(p.y * uBands), uBands - 1.0));
    if (lay == 1) return band(min(floor(p.x * uBands), uBands - 1.0));
    if (lay == 2) {
        if (p.x < 0.42 && p.y < 7.0 / 13.0) {
            float2 g = float2(p.x / 0.42 * 6.0, p.y / (7.0 / 13.0) * 5.0);
            float2 f = (fract(g) - 0.5) * float2(0.42 / 6.0 * aspect, 7.0 / 13.0 / 5.0);
            return starMask(f, 0.32 * min(0.42 / 6.0 * aspect, 7.0 / 65.0)) > 0.5 ? uF1 : uF2;
        }
        return mod(floor(p.y * 13.0), 2.0) < 0.5 ? uF0 : uF1;
    }
    float2 a = abs(q);
    float diag = abs(abs(p.x - 0.5) - abs(p.y - 0.5));
    half3 c = uF0;
    if (diag < 0.05) c = uF1;
    if (diag < 0.018) c = uF2;
    if (a.x < 0.1 || a.y < 0.1) c = uF1;
    if (a.x < 0.06 || a.y < 0.06) c = uF2;
    return c;
}
half3 emblem(float2 p, float aspect, half3 under) {
    int em = int(uEmblem + 0.5);
    if (em == 0) return under;
    float2 c = (p - float2(uEmblemX, 0.5)) * float2(aspect, 1.0);
    float R = 0.3;
    if (em == 1) return length(c) < R ? uEC : under;
    if (em == 2) return mix(under, uEC, half(chakra(c, 0.14)));
    float a = atan(c.x, -c.y);
    float edge = R * 0.8 * (0.62 + 0.38 * pow(abs(cos(a * 5.5)), 3.0));
    float stem = step(abs(c.x), R * 0.04) * step(0.0, c.y) * step(c.y, R * 0.95);
    return (length(c) < edge || stem > 0.5) ? uEC : under;
}

half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    half3 col = mix(hex(24.0, 60.0, 130.0), hex(90.0, 130.0, 190.0), half(smoothstep(-0.5, 0.5, p.y)));
    float cl = fbm(float2(p.x * 3.0 + uTime * 0.02, p.y * 6.0));
    col = mix(col, hex(200.0, 210.0, 235.0), half(smoothstep(0.55, 0.8, cl) * 0.35));
    // the pole and its finial
    float2 pole = float2(-HW + 0.05, -0.42);
    col = paint(col, hex(200.0, 200.0, 210.0), fill(sdSeg(p, pole, float2(pole.x, 0.5)) - 0.004, aa));
    col = paint(col, hex(230.0, 190.0, 80.0), fill(sdCircle(p - pole + float2(0.0, 0.01), 0.009), aa));
    // the flag: wind runs along it, stronger toward the fly; a gust when a ripple lands
    float4 r = newest();
    float gust = r.w > 0.0 ? (1.0 - clamp(r.z, 0.0, 1.0)) * 0.4 : 0.0;
    float fw = min(2.0 * HW - 0.1, 0.46);
    float fh = fw * 0.6;
    float2 f = (p - float2(pole.x + 0.004, pole.y + 0.01)) / float2(fw, fh);
    float ph = f.x * 9.0 - uTime * 4.0;
    float amp = (0.06 + gust * 0.05) * f.x;
    float2 uv = float2(f.x, f.y - amp * sin(ph) - 0.03 * f.x * f.x);
    if (uv.x > 0.0 && uv.x < 1.0 - 0.02 * sin(ph) && uv.y > 0.0 && uv.y < 1.0) {
        half3 fcol = emblem(uv, fw / fh, flagColour(uv, fw / fh));
        float shade = 0.75 + 0.25 * cos(ph) * (0.4 + f.x);
        col = fcol * half(shade);
        col *= half(1.0 - 0.15 * smoothstep(0.9, 1.0, uv.x));
    }
    col = vignette(col, p, aspect, 0.6);
    return half4(grain(col, fc, 0.02), 1.0);
}
"""

/**
 * India: a saffron aurora high up and an emerald one low down, flowing like silk over a
 * navy night, a fine white thread of light between them, stars in the dark middle where
 * the lyrics sit. Both curtains lift on the beat; ripples send a shimmer along the thread.
 */
internal const val INDIA_AGSL = """
float curtain(float2 uv, float aspect, float y0, float up, float seed) {
    float x = uv.x * aspect;
    float c = y0 + 0.05 * sin(x * 2.3 + uTime * 0.25 + seed) + 0.03 * sin(x * 5.1 - uTime * 0.4 + seed * 2.0);
    float d = uv.y - c;
    float wide = d * up > 0.0 ? 0.2 : 0.055;
    float band = exp(-(d / wide) * (d / wide));
    float rays = 0.45 + 0.35 * noise(float2(x * 38.0 + seed * 7.0, uTime * 0.2)) + 0.2 * noise(float2(x * 90.0 - seed, uTime * 0.35));
    float drift = 0.75 + 0.25 * sin(x * 1.3 - uTime * 0.2 + seed);
    return band * rays * drift;
}

half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float2 uv = fc / uRes;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float lift = 1.0 + 0.15 * pulse(3.0);
    half3 col = mix(hex(3.0, 5.0, 20.0), hex(8.0, 15.0, 46.0), half(uv.y));
    float2 sg = floor(p * 90.0);
    col += hex(230.0, 235.0, 255.0) * half(step(0.98, hash(sg)) * smoothstep(0.3, 0.0, length(fract(p * 90.0) - 0.5)) * 0.6 * smoothstep(0.35, 0.05, abs(uv.y - 0.5)));
    float s1 = curtain(uv, aspect, 0.22, -1.0, 1.0) * 0.75 * lift;
    col = mix(col, mix(hex(255.0, 140.0, 30.0), hex(255.0, 210.0, 120.0), half(clamp(s1 * 1.2, 0.0, 1.0))), half(clamp(s1, 0.0, 1.0)));
    float s2 = curtain(uv, aspect, 0.8, 1.0, 4.0) * 0.75 * lift;
    col = mix(col, mix(hex(12.0, 150.0, 60.0), hex(80.0, 240.0, 160.0), half(clamp(s2 * 1.2, 0.0, 1.0))), half(clamp(s2, 0.0, 1.0)));
    float x = uv.x * aspect;
    float ty = 0.5 + 0.012 * sin(x * 2.3 + uTime * 0.25) + 0.006 * sin(x * 5.1 - uTime * 0.4);
    float dt = abs(uv.y - ty);
    float4 r = newest();
    float shimmer = r.w > 0.0 ? exp(-abs(x - (r.x * aspect) - r.z * 0.3 * sign(x - r.x * aspect)) * 20.0) * (1.0 - clamp(r.z, 0.0, 1.0)) : 0.0;
    float thread = (smoothstep(0.0025, 0.0, dt) * 0.2 + exp(-dt * 120.0) * 0.07) * (0.7 + 0.3 * sin(x * 0.9 + uTime * 0.3) + shimmer * 2.0);
    col += hex(255.0, 255.0, 255.0) * half(thread);
    return half4(grain(col, fc, 0.025), 1.0);
}
"""

/**
 * Album art, derived: the cover's colours are read as a small grid and become a slow,
 * flowing field laid out the way the cover is - its top colours on top, its corners in
 * the corners - broken into faceted shards whose edges glint with the cover's energy.
 * The cover itself is never shown.
 */
internal const val ALBUM_ART_AGSL = """
uniform shader uGrid;
uniform float uEdge;

float2 vor(float2 x) {
    float2 n = floor(x);
    float2 f = fract(x);
    float md = 8.0;
    float md2 = 8.0;
    float2 id = float2(0.0);
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            float2 g = float2(float(i), float(j));
            float2 o = float2(hash(n + g), hash(n + g + 7.0));
            o = 0.5 + 0.4 * sin(uTime * 0.2 + 6.2831 * o);
            float d = length(g + o - f);
            if (d < md) { md2 = md; md = d; id = n + g; } else if (d < md2) { md2 = d; }
        }
    }
    return float2(md2 - md, hash(id));
}

half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float2 uv = fc / uRes;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float2 w = uv + (float2(fbm(uv * 2.0 + uTime * 0.04), fbm(uv * 2.0 + 5.0 - uTime * 0.035)) - 0.5) * 0.25;
    half3 col = uGrid.eval(clamp(w, 0.02, 0.98) * 4.0).rgb;
    // deepen and enrich so the field glows rather than washes out
    half lum = dot(col, half3(0.299, 0.587, 0.114));
    col = mix(half3(lum), col, 1.35) * half(0.8);
    float2 v = vor(p * float2(5.0, 5.0) + float2(0.0, uTime * 0.02));
    col *= half(0.9 + 0.2 * v.y);
    col += half3(1.0) * half(smoothstep(0.03, 0.0, v.x) * (0.08 + 0.25 * uEdge) * (0.7 + 0.3 * pulse(3.0)));
    // a calm, darker band through the middle for the words
    col *= half(1.0 - 0.3 * exp(-p.y * p.y * 30.0));
    float2 q = float2(p.x / aspect + 0.5, p.y + 0.5);
    col += half3(1.0) * half(ripples(q, aspect, 1.0) * 0.15);
    col = vignette(col, p, aspect, 0.8);
    return half4(grain(col, fc, 0.03), 1.0);
}
"""
