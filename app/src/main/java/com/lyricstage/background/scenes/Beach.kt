package com.lyricstage.background.scenes

/**
 * A beach at sunset: the sky runs from violet down to gold, the sun sinks into the sea
 * with a glittering path across the water, swells roll in and break as a lace of foam that
 * washes up the wet sand and slides back. Palms lean in from both sides, their fronds
 * stirring, and a pair of gulls glides past. Ripples flash as spray on the water.
 */
internal const val BEACH_AGSL = """
// one palm: a curved trunk from [base] and a crown of drooping fronds that sway
float palm(float2 p, float2 base, float lean, float s, float t) {
    float d = 1e3;
    float2 prev = base;
    for (int i = 1; i <= 6; i++) {
        float k = float(i) / 6.0;
        float2 pt = base + float2(lean * k * k * s, -k * s);
        d = min(d, sdTaper(p, prev, pt, mix(0.022, 0.012, k - 0.16) * s * 2.2, mix(0.022, 0.012, k) * s * 2.2));
        prev = pt;
    }
    float2 crown = prev;
    for (int j = 0; j < 8; j++) {
        float fj = float(j);
        // fronds fan out over the top and droop under their own weight
        float a = -3.0 + fj * 0.43 + 0.06 * sin(t * 1.3 + fj * 1.7);
        float2 dir = float2(cos(a), sin(a));
        float L = s * (0.34 + 0.08 * hash1(fj));
        float droop = L * (0.25 + 0.35 * abs(dir.x));
        float2 m1 = crown + dir * L * 0.35 + float2(0.0, droop * 0.08);
        float2 m2 = crown + dir * L * 0.7 + float2(0.0, droop * 0.4);
        float2 tip = crown + dir * L + float2(0.0, droop);
        // a ragged edge for the leaflets
        float rag = 0.5 + 0.5 * sin(length(p - crown) * 260.0);
        float w = s * 0.028 * (0.7 + 0.6 * rag);
        float f = min(sdTaper(p, crown, m1, w * 0.5, w), min(sdTaper(p, m1, m2, w, w * 0.8), sdTaper(p, m2, tip, w * 0.8, s * 0.002)));
        d = min(d, f);
    }
    d = min(d, sdCircle(p - crown, s * 0.035));
    return d;
}

half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    float hz = 0.12;                       // the horizon
    float2 sun = float2(HW * 0.15, hz + 0.01);
    float sunR = 0.085;

    // the sky, with thin clouds lit pink from below
    float sy = smoothstep(-0.5, hz, p.y);
    half3 col = mix(hex(44.0, 26.0, 86.0), hex(232.0, 104.0, 98.0), half(sy * sy));
    col = mix(col, hex(255.0, 190.0, 110.0), half(smoothstep(hz - 0.12, hz, p.y)));
    float cl = fbm(float2(p.x * 3.0 + uTime * 0.01, p.y * 18.0));
    float band = smoothstep(0.55, 0.75, cl) * smoothstep(-0.4, -0.05, p.y) * smoothstep(hz, -0.1, p.y);
    col = mix(col, hex(255.0, 150.0, 160.0), half(band * 0.55));
    // the sun, setting
    float sd = sdCircle(p - sun, sunR);
    col += hex(255.0, 170.0, 90.0) * half(glow(sd, 7.0) * 0.45);
    col = paint(col, mix(hex(255.0, 240.0, 190.0), hex(255.0, 140.0, 70.0), half(smoothstep(-sunR, sunR * 0.8, p.y - sun.y))), fill(sd, aa) * step(p.y, hz));

    // the sea
    float shore = 0.3;
    if (p.y > hz) {
        float y = p.y - hz;
        float z = 0.05 / (y + 0.003);
        half3 sea = mix(hex(96.0, 60.0, 110.0), hex(24.0, 30.0, 70.0), half(smoothstep(0.0, 0.18, y)));
        // swells: brighter crests travelling toward the beach
        float sw = sin(z * 6.0 + uTime * 1.4 + noise(float2(p.x * 8.0 / (y + 0.05), z)) * 2.0);
        sea += hex(255.0, 170.0, 140.0) * half(smoothstep(0.85, 1.0, sw) * 0.15 * exp(-y * 6.0));
        // the sun's glitter path
        float path = exp(-abs(p.x - sun.x) / (0.02 + y * 0.6));
        float glit = step(0.86, noise(float2(p.x * 300.0 / (y * 6.0 + 0.4), z * 40.0 - uTime * 3.0)));
        sea += hex(255.0, 210.0, 140.0) * half(path * (0.2 + glit * 0.6) * exp(-y * 3.0));
        // spray where ripples land
        float2 q = float2(p.x / aspect + 0.5, hz + 0.5 + y * 0.6);
        sea += hex(255.0, 240.0, 230.0) * half(ripples(float2(p.x / aspect + 0.5, 0.5 + (p.y - 0.18) * 2.5), aspect, 1.0) * 0.35 * step(p.y, shore));
        col = sea;
    }

    // the beach: wet sand mirrors the sky; a wave washes up and slides back
    float wash = 0.025 * easeInOut(0.5 + 0.5 * sin(uTime * 0.8));
    float edge = shore + wash + 0.006 * sin(p.x * 40.0 + uTime) + 0.004 * noise(float2(p.x * 60.0, uTime));
    if (p.y > shore - 0.02) {
        float wet = smoothstep(edge + 0.06, edge, p.y);
        half3 sand = mix(hex(214.0, 150.0, 120.0), hex(150.0, 90.0, 96.0), half(smoothstep(edge, 0.5, p.y) * 0.4));
        sand = mix(sand, mix(hex(160.0, 96.0, 120.0), hex(255.0, 180.0, 130.0), half(exp(-abs(p.x - sun.x) * 8.0))), half(wet * 0.8));
        sand += half((noise(fc * 0.7) - 0.5) * 0.04);
        float onBeach = smoothstep(edge - 0.004, edge + 0.004, p.y);
        col = mix(col, sand, half(onBeach));
        // the foam: a lace along the water's edge
        float lace = smoothstep(0.012, 0.0, abs(p.y - edge)) * (0.5 + 0.5 * noise(float2(p.x * 90.0, uTime * 2.0)));
        float lace2 = smoothstep(0.006, 0.0, abs(p.y - edge + 0.03 + wash * 0.5)) * noise(float2(p.x * 70.0 + 5.0, uTime * 1.5));
        col = paint(col, hex(255.0, 245.0, 240.0), lace * 0.85 + lace2 * 0.5);
    }

    // gulls gliding across
    for (int i = 0; i < 2; i++) {
        float fi = float(i);
        float x = mod(uTime * 0.02 * (1.0 + fi * 0.3) + fi * 0.5, 1.0) * (2.0 * HW + 0.2) - HW - 0.1;
        float2 g = p - float2(x, -0.22 + fi * 0.06 + 0.01 * sin(uTime + fi));
        float flap = 0.004 * sin(uTime * 5.0 + fi * 2.0);
        float d = min(sdSeg(g, float2(0.0), float2(-0.016, -0.006 - flap)), sdSeg(g, float2(0.0), float2(0.016, -0.006 - flap)));
        col = paint(col, hex(40.0, 24.0, 50.0), smoothstep(0.0022, 0.001, d));
    }

    // two palms leaning in from the edges
    float s = 0.46;
    float pl = min(palm(p, float2(-HW + 0.02, 0.55), 0.22, s, uTime), palm(p, float2(HW + 0.0, 0.56), -0.25, s * 0.8, uTime + 2.0));
    col = paint(col, hex(30.0, 14.0, 34.0), fill(pl, aa));
    col = vignette(col, p, aspect, 0.8);
    return half4(grain(col, fc, 0.03), 1.0);
}
"""
