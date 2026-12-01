package com.lyricstage.background.scenes

/**
 * "Take On Me", stylised: a pencil drawing on toned paper that redraws itself eight times
 * a second, the way the video's rotoscoped frames boil - a sketched frame, and a hand
 * reaching in from the corner that stretches toward the words on the beat, shaded with
 * hatching and lifted with white chalk. Ripples leave quick pencil flicks.
 */
internal const val SKETCH_AGSL = """
float hand(float2 p) {
    float d = sdRBox(p, float2(0.07, 0.06), 0.03);                       // palm
    d = min(d, sdTaper(p, float2(0.05, 0.03), float2(0.22, 0.12), 0.05, 0.045)); // forearm
    for (int i = 0; i < 4; i++) {
        float fi = float(i);
        float2 b = float2(-0.06, -0.045 + fi * 0.03);
        float2 t = b + float2(-0.09 + abs(fi - 1.5) * 0.015, -0.03 + fi * 0.012);
        d = min(d, sdCapsule(p, b, t, 0.013));
    }
    d = min(d, sdCapsule(p, float2(-0.02, 0.05), float2(-0.08, 0.06), 0.015)); // thumb
    return d;
}

half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float aa = 1.5 / uRes.y;
    float boil = floor(uTime * 8.0);
    float2 p0 = (fc - 0.5 * uRes) / uRes.y;
    // every redraw shifts the lines a hair, like a new frame of pencil
    float2 p = p0 + (float2(noise(p0 * 9.0 + boil), noise(p0 * 9.0 + boil + 7.0)) - 0.5) * 0.004;
    // toned paper: warm grey with fibres
    half3 col = mix(hex(92.0, 88.0, 84.0), hex(70.0, 66.0, 64.0), half(smoothstep(0.2, 0.7, length(p0))));
    col += half((fbm(p0 * float2(60.0, 6.0)) - 0.5) * 0.06);
    half3 graphite = hex(30.0, 30.0, 34.0);
    half3 chalk = hex(240.0, 236.0, 226.0);
    // a sketched frame, drawn twice so the lines don't quite meet
    for (int k = 0; k < 2; k++) {
        float fk = float(k);
        float2 e = abs(p + float2(0.002 * fk, -0.002 * fk)) - float2(HW - 0.05 - 0.004 * fk, 0.44 + 0.003 * fk);
        float frame = abs(max(e.x, e.y)) - 0.0012;
        col = paint(col, graphite, fill(frame, aa) * 0.7);
    }
    // the hand reaching in from the lower right, stretching on the beat
    float reach = 0.025 * (1.0 - easeOut(clamp(uBeat / 0.35, 0.0, 1.0)));
    float s = min(1.0, HW / 0.2) * 0.95;
    float2 hq = rot(-0.35) * (p - float2(HW * 0.38 - reach, 0.26 - reach * 0.6)) / s;
    float hd = hand(hq) * s;
    // hatching inside the hand's shadow side, cross-hatching deeper in
    float h1 = smoothstep(0.18, 0.05, abs(fract((p.x + p.y) * 140.0 + noise(p * 30.0 + boil) * 0.8) - 0.5));
    float h2 = smoothstep(0.18, 0.05, abs(fract((p.x - p.y) * 140.0 + noise(p * 30.0 + boil + 3.0) * 0.8) - 0.5));
    float inside = fill(hd, aa);
    float shadow = smoothstep(-0.02, 0.01, hq.y * 0.3 + hq.x * 0.2 + 0.01) * inside;
    col = paint(col, graphite, h1 * shadow * 0.55 + h2 * shadow * smoothstep(0.02, 0.06, hq.y) * 0.45);
    col = paint(col, chalk, inside * smoothstep(0.0, -0.05, hq.y * 0.4 + hq.x * 0.3) * 0.18);
    // the outline: doubled, slightly offset strokes
    col = paint(col, graphite, fill(abs(hd) - 0.0016, aa) * 0.95);
    col = paint(col, graphite, fill(abs(hd + 0.003 * noise(p * 50.0 + boil)) - 0.001, aa) * 0.5);
    // sketched speed strokes toward the middle while the hand reaches
    for (int i = 0; i < 5; i++) {
        float fi = float(i);
        float2 a = float2(HW * 0.1 + fi * 0.02, 0.12 + fi * 0.025);
        float d = sdSeg(p, a, a + float2(-0.06 - 0.02 * hash1(fi + boil), -0.02));
        col = paint(col, graphite, fill(d - 0.0012, aa) * 0.5 * (1.0 - easeOut(clamp(uBeat / 0.4, 0.0, 1.0))));
    }
    // pencil flicks where ripples land
    float2 q = float2(p0.x / aspect + 0.5, p0.y + 0.5);
    for (int i = 0; i < 4; i++) {
        float4 r = i == 0 ? uR0 : (i == 1 ? uR1 : (i == 2 ? uR2 : uR3));
        if (r.w > 0.0 && r.z < 0.6) {
            float2 c = float2((r.x - 0.5) * aspect, r.y - 0.5);
            float ang = hash1(r.x * 31.0) * 6.28;
            float d = sdSeg(p, c, c + float2(cos(ang), sin(ang)) * 0.04 * easeOut(r.z / 0.3));
            col = paint(col, graphite, fill(d - 0.001, aa) * (1.0 - r.z / 0.6));
        }
    }
    col = vignette(col, p0, aspect, 0.8);
    return half4(grain(col, fc, 0.04), 1.0);
}
"""

/**
 * "Billie Jean", stylised: a city pavement at night, slabs running away from you under a
 * street lamp, and an unseen dancer's steps lighting the slabs one by one on the beat -
 * each glows white-gold and fades. Ripples light the slab they land on.
 */
internal const val FLOOR_AGSL = """
half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    float hz = -0.02;
    // night street: buildings in silhouette with a few lit windows
    half3 col = mix(hex(8.0, 10.0, 22.0), hex(30.0, 24.0, 50.0), half(smoothstep(-0.5, hz, p.y)));
    float bx = floor(p.x / 0.05);
    float bh = hz - 0.12 - 0.15 * hash1(bx);
    if (p.y > bh && p.y < hz) {
        col = hex(16.0, 16.0, 28.0);
        float2 wg = fract(float2(p.x / 0.0125, (p.y - bh) / 0.018));
        float lit = step(0.75, hash(floor(float2(p.x / 0.0125, (p.y - bh) / 0.018)) + 3.0));
        col += hex(255.0, 200.0, 120.0) * half(lit * step(0.3, wg.x) * step(wg.x, 0.7) * step(0.3, wg.y) * step(wg.y, 0.7) * 0.6);
    }
    // the street lamp and its pool of light
    float2 lamp = float2(-HW * 0.6, -0.2);
    col = paint(col, hex(20.0, 20.0, 30.0), fill(sdSeg(p, lamp + float2(-0.01, 0.0), float2(lamp.x - 0.01, 0.5)) - 0.004, aa));
    col = paint(col, hex(255.0, 230.0, 180.0), fill(sdRBox(p - lamp, float2(0.02, 0.006), 0.004), aa));
    col += hex(255.0, 200.0, 130.0) * half(glow(sdRBox(p - lamp, float2(0.02, 0.006), 0.004), 25.0) * 0.5);
    // the pavement in perspective
    if (p.y > hz) {
        float y = p.y - hz;
        float z = 0.1 / y;
        float x = p.x / y;
        float2 g = float2(x * 2.4, z * 3.0);
        float2 gi = floor(g);
        float2 gf = fract(g);
        float joint = smoothstep(0.0, 0.05, min(min(gf.x, 1.0 - gf.x), min(gf.y, 1.0 - gf.y)));
        half3 slab = mix(hex(50.0, 48.0, 60.0), hex(64.0, 62.0, 74.0), half(hash(gi)));
        slab *= half(0.45 + 0.4 * exp(-length(float2(p.x - lamp.x, y * 2.0)) * 3.0));
        // the steps: a path of slabs walking away, the newest lit brightest
        float lit = 0.0;
        for (int k = 0; k < 5; k++) {
            float fk = float(k);
            float n = uBeatN - fk;
            float2 stepAt = float2(mod(n, 2.0) < 1.0 ? -1.0 : 0.0, 3.0 - floor(mod(n, 8.0) * 0.5));
            float age = fk + clamp(uBeat / 0.5, 0.0, 1.0);
            if (gi.x == stepAt.x && gi.y == stepAt.y) lit = max(lit, exp(-age * 0.9));
        }
        // a ripple lights the slab it lands on
        for (int k = 0; k < 4; k++) {
            float4 r = k == 0 ? uR0 : (k == 1 ? uR1 : (k == 2 ? uR2 : uR3));
            float2 rp = float2((r.x - 0.5) * aspect, max(r.y - 0.5, hz + 0.02) - hz);
            float2 rg = floor(float2(rp.x / rp.y * 2.4, 0.1 / rp.y * 3.0));
            if (r.w > 0.0 && r.z < 1.0 && rg.x == gi.x && rg.y == gi.y) lit = max(lit, (1.0 - r.z) * 0.8);
        }
        half3 glowC = mix(hex(255.0, 250.0, 230.0), hex(255.0, 200.0, 110.0), half(1.0 - lit));
        slab = mix(slab, glowC, half(lit * joint));
        slab *= half(mix(0.3, 1.0, joint));
        slab *= half(smoothstep(0.0, 0.04, y));
        col = slab;
        col += hex(255.0, 230.0, 180.0) * half(lit * 0.2 * exp(-y * 3.0));
    }
    col = vignette(col, p, aspect, 1.1);
    return half4(grain(col, fc, 0.03), 1.0);
}
"""

/**
 * "Hotline Bling", stylised: an empty room of stepped light boxes, each face washed in a
 * slow gradient that drifts from violet through tangerine to sky blue, the steps rising
 * across the floor in silhouette. Colours advance a step on every beat; ripples brighten
 * the face they land on.
 */
internal const val LIGHTBOX_AGSL = """
half3 wash(float t) {
    t = fract(t);
    half3 a = hex(150.0, 70.0, 255.0);
    half3 b = hex(255.0, 140.0, 80.0);
    half3 c = hex(80.0, 190.0, 255.0);
    return t < 0.333 ? mix(a, b, half(t * 3.0)) : (t < 0.667 ? mix(b, c, half(t * 3.0 - 1.0)) : mix(c, a, half(t * 3.0 - 2.0)));
}

half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    float shift = uTime * 0.03 + uBeatN * 0.02;
    // the back wall: one big lit face, graded top to bottom
    half3 col = mix(wash(shift), wash(shift + 0.25), half(smoothstep(-0.5, 0.5, p.y))) * half(0.55);
    // framed panels stepping across the wall
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float2 c = float2((fi - 1.0) * HW * 0.62, -0.18 + fi * 0.05);
        float2 b = float2(HW * 0.26, 0.12 - fi * 0.015);
        float d = sdBox(p - c, b);
        half3 face = mix(wash(shift + 0.12 * fi), wash(shift + 0.12 * fi + 0.3), half(smoothstep(-b.y, b.y, p.y - c.y)));
        float2 q = float2(p.x / aspect + 0.5, p.y + 0.5);
        face *= half(0.8 + ripples(q, aspect, 1.2) * 0.6);
        col = paint(col, face, fill(d, aa));
        col = paint(col, hex(255.0, 255.0, 255.0), fill(abs(d) - 0.002, aa) * 0.35);
        col *= half(1.0 - 0.25 * smoothstep(0.0, 0.03, d) * exp(-d * 30.0));
    }
    // stepped platforms rising left to right across the floor
    float fl = 0.22;
    for (int i = 0; i < 4; i++) {
        float fi = float(i);
        float x0 = -HW + fi * (2.0 * HW / 4.0);
        float top = fl + 0.12 - fi * 0.035;
        float2 c = float2(x0 + HW / 4.0, (top + 0.5) * 0.5);
        float d = sdBox(p - c, float2(HW / 4.0, (0.5 - top) * 0.5));
        half3 side = wash(shift + 0.5 + fi * 0.08) * half(0.35);
        side = mix(side * half(1.6), side, half(smoothstep(top, top + 0.02, p.y)));
        col = paint(col, side, fill(d, aa));
        col = paint(col, hex(255.0, 255.0, 255.0), fill(abs(p.y - top) - 0.0015, aa) * fill(d - 0.002, aa) * 0.5);
    }
    col = vignette(col, p, aspect, 0.9);
    return half4(grain(col, fc, 0.025), 1.0);
}
"""

/**
 * A rock stage: a lighting truss across the top, moving heads hung from it sweeping beams
 * through the haze, a wash of colour behind, and the crowd in front with hands up,
 * jumping on the beat. Ripples are camera flashes in the crowd.
 */
internal const val STAGE_AGSL = """
half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    float haze = 0.55 + 0.45 * fbm(p * 3.0 + float2(uTime * 0.05, -uTime * 0.03));
    half3 col = mix(hex(6.0, 4.0, 14.0), hex(30.0, 10.0, 40.0), half(smoothstep(-0.5, 0.4, p.y)));
    col += mix(uC0, hex(200.0, 40.0, 120.0), 0.5) * half(0.12 * haze * smoothstep(-0.2, 0.3, p.y));
    // the truss: two chords and a zigzag of struts
    float ty = -0.4;
    float chords = min(abs(p.y - ty) - 0.003, abs(p.y - ty - 0.03) - 0.003);
    float zz = abs(fract(p.x / 0.03) - 0.5) * 0.03;
    float strut = abs((p.y - ty) - zz * 2.0) - 0.0025;
    strut = max(strut, max(ty - p.y, p.y - ty - 0.03));
    col = paint(col, hex(90.0, 90.0, 104.0), fill(min(chords, strut), aa));
    // moving heads: beams sweeping down through the haze
    for (int i = 0; i < 5; i++) {
        float fi = float(i);
        float2 o = float2((fi / 4.0 - 0.5) * 2.0 * HW * 0.85, ty + 0.04);
        float a = 0.5 * sin(uTime * (0.5 + fi * 0.13) + fi * 1.7) + (mod(uBeatN, 8.0) < 4.0 ? 0.0 : 0.25 * (mod(fi, 2.0) - 0.5));
        float2 dir = float2(sin(a), cos(a));
        float2 d = p - o;
        float along = dot(d, dir);
        float perp = abs(dot(d, float2(dir.y, -dir.x)));
        float w = 0.006 + max(along, 0.0) * 0.16;
        float beam = smoothstep(w, w * 0.3, perp) * step(0.0, along) * exp(-along * 1.2) * haze * (0.7 + 0.5 * pulse(3.0));
        half3 bc = mod(fi, 3.0) < 1.0 ? hex(255.0, 60.0, 160.0) : (mod(fi, 3.0) < 2.0 ? hex(80.0, 180.0, 255.0) : hex(255.0, 230.0, 200.0));
        col += bc * half(beam * 0.55);
        col = paint(col, hex(30.0, 30.0, 40.0), fill(sdRBox(d, float2(0.012, 0.01), 0.004), aa));
        col += bc * half(glow(sdCircle(d - dir * 0.01, 0.004), 120.0));
    }
    // the crowd: rows of heads, arms up, jumping on the beat
    float jump = 0.012 * (1.0 - easeOut(clamp(uBeat / 0.3, 0.0, 1.0)));
    for (int row = 0; row < 2; row++) {
        float fr = float(row);
        float base = 0.36 + fr * 0.08;
        float sc = 1.0 + fr * 0.35;
        float spacing = 0.05 * sc;
        float x = p.x / spacing;
        float id = floor(x + 0.5 * fr);
        float lx = (fract(x + 0.5 * fr) - 0.5) * spacing;
        float h = hash1(id + fr * 9.0);
        float jy = jump * (mod(id, 2.0) < 1.0 ? 1.0 : 0.6) * sc;
        float2 c = float2(lx, p.y - base + jy + h * 0.01);
        float d = sdCircle(c - float2(0.0, -0.035 * sc), 0.014 * sc);
        d = min(d, sdRBox(c - float2(0.0, 0.02 * sc), float2(0.02 * sc, 0.04 * sc), 0.012 * sc));
        if (h > 0.45) d = min(d, sdCapsule(c, float2(0.012 * sc, -0.01 * sc), float2((0.02 + 0.01 * h) * sc, (-0.09 - 0.02 * h) * sc), 0.004 * sc));
        if (h > 0.75) d = min(d, sdCapsule(c, float2(-0.012 * sc, -0.01 * sc), float2(-0.02 * sc, -0.09 * sc), 0.004 * sc));
        col = paint(col, hex(4.0, 2.0, 8.0), fill(d, aa));
    }
    // camera flashes where ripples land
    float2 q = float2(p.x / aspect + 0.5, p.y + 0.5);
    float fl = step(0.994, hash(floor(p * 120.0) + floor(uTime * 10.0))) * smoothstep(0.25, 0.4, p.y);
    col += hex(255.0, 255.0, 255.0) * half(fl * (0.3 + ripples(q, aspect, 0.8) * 3.0));
    return half4(grain(col, fc, 0.03), 1.0);
}
"""
