package com.lyricstage.background.scenes

/**
 * The 80s, Memphis style: flat shapes with ink outlines and hard drop shadows - a teal
 * squiggle, a yellow triangle, a pink dotted disc, a cyan zigzag, confetti - bouncing on
 * the beat over a dusk gradient, a cassette tape turning its reels above a neon floor
 * grid, all framed as a tape playing. Ripples pop confetti where they land.
 */
internal const val RETRO80S_AGSL = """
// a flat Memphis shape: a hard shadow, the colour, an ink outline
half3 memphis(half3 col, float d, float ds, half3 c, float aa) {
    col = paint(col, hex(30.0, 16.0, 50.0), fill(ds, aa) * 0.85);
    col = paint(col, c, fill(d, aa));
    col = paint(col, hex(20.0, 12.0, 30.0), fill(abs(d) - 0.0025, aa));
    return col;
}

float squiggle(float2 p, float len, float amp, float t) {
    float x = clamp(p.x, -len, len);
    float y = amp * sin(x / len * 9.42 + t);
    return length(float2(p.x - x, p.y - y)) * 0.8 - 0.009;
}

float zigzag(float2 p, float len, float amp) {
    float x = clamp(p.x, -len, len);
    float y = amp * (abs(fract(x / (len * 0.4)) - 0.5) * 4.0 - 1.0);
    return length(float2(p.x - x, p.y - y)) * 0.75 - 0.008;
}

half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    float pop = easeBack(clamp(uBeat / 0.25, 0.0, 1.0));       // shapes spring back after each beat
    float sc = 1.0 + 0.12 * (1.0 - pop);
    float2 sh = float2(0.008, 0.008);

    // dusk gradient: indigo to hot pink
    half3 col = mix(hex(40.0, 20.0, 90.0), hex(255.0, 90.0, 150.0), half(smoothstep(-0.5, 0.2, p.y)));
    // a fine dot grid
    float2 dg = fract(p * 40.0) - 0.5;
    col = paint(col, hex(255.0, 255.0, 255.0), smoothstep(0.12, 0.06, length(dg)) * 0.12);

    // the shapes, kept to the edges so the middle stays clear for the words
    float2 a = (p - float2(-HW * 0.55, -0.36)) / sc;
    col = memphis(col, squiggle(a, 0.08, 0.018, uTime * 1.5), squiggle(a - sh, 0.08, 0.018, uTime * 1.5), hex(40.0, 220.0, 200.0), aa);
    float2 b = rot(uTime * 0.3) * (p - float2(HW * 0.55, -0.32)) / sc;
    float tri = sdTri(b, float2(-0.05, 0.035), float2(0.05, 0.035), float2(0.0, -0.05));
    float trs = sdTri(b - sh, float2(-0.05, 0.035), float2(0.05, 0.035), float2(0.0, -0.05));
    col = memphis(col, tri, trs, hex(255.0, 214.0, 50.0), aa);
    float2 c = (p - float2(HW * 0.6, -0.12)) / sc;
    float disc = sdCircle(c, 0.04);
    col = memphis(col, disc, sdCircle(c - sh, 0.04), hex(255.0, 120.0, 190.0), aa);
    float2 dd = fract(c * 70.0) - 0.5;
    col = paint(col, hex(30.0, 16.0, 50.0), smoothstep(0.2, 0.12, length(dd)) * fill(disc + 0.006, aa));
    float2 z = (p - float2(-HW * 0.55, 0.12)) / sc;
    col = memphis(col, zigzag(z, 0.07, 0.014), zigzag(z - sh, 0.07, 0.014), hex(60.0, 200.0, 255.0), aa);
    // a half ring and a little grid square
    float2 r = (p - float2(-HW * 0.62, -0.13)) / sc;
    float ring = max(abs(sdCircle(r, 0.032)) - 0.008, r.y);
    col = memphis(col, ring, max(abs(sdCircle(r - sh, 0.032)) - 0.008, r.y - sh.y), hex(170.0, 110.0, 255.0), aa);

    // confetti popping where ripples land
    float2 q = float2(p.x / aspect + 0.5, p.y + 0.5);
    for (int i = 0; i < 4; i++) {
        float4 rr = i == 0 ? uR0 : (i == 1 ? uR1 : (i == 2 ? uR2 : uR3));
        if (rr.w > 0.0 && rr.z < 0.9) {
            for (int j = 0; j < 6; j++) {
                float fj = float(j);
                float ang = fj * 1.047 + rr.x * 10.0;
                float2 o = float2(cos(ang), sin(ang)) * easeOut(rr.z / 0.9) * 0.07 + float2(0.0, rr.z * rr.z * 0.08);
                float2 cp = p - (float2((rr.x - 0.5) * aspect, rr.y - 0.5) + o);
                float d = sdBox(rot(ang + rr.z * 6.0) * cp, float2(0.007, 0.003));
                half3 cc = mod(fj, 3.0) < 1.0 ? hex(255.0, 214.0, 50.0) : (mod(fj, 3.0) < 2.0 ? hex(40.0, 220.0, 200.0) : hex(255.0, 255.0, 255.0));
                col = paint(col, cc, fill(d, aa) * (1.0 - rr.z / 0.9));
            }
        }
    }

    // the neon floor
    float hz = 0.24;
    if (p.y > hz) {
        float y = p.y - hz;
        float zz = 0.08 / y;
        float x = p.x / y;
        float lineX = smoothstep(0.06, 0.0, abs(fract(x * 2.0) - 0.5) * y * 4.0);
        float lineZ = smoothstep(0.06, 0.0, abs(fract(zz * 2.0 + uTime * 0.8) - 0.5) * y * 2.5 / max(zz, 0.1));
        half3 fl = mix(hex(30.0, 6.0, 40.0), hex(10.0, 2.0, 20.0), half(smoothstep(0.0, 0.2, y)));
        fl += hex(255.0, 60.0, 200.0) * half(max(lineX, lineZ) * (0.7 + 0.3 * pulse(4.0)));
        fl += hex(255.0, 80.0, 200.0) * half(exp(-y * 30.0) * 0.6);
        col = fl;
    }

    // the cassette, its reels turning
    float2 k = (p - float2(0.0, 0.3)) / (min(1.0, HW / 0.2) * sc);
    float body = sdRBox(k, float2(0.15, 0.095), 0.012);
    col = paint(col, hex(30.0, 16.0, 50.0), fill(sdRBox(k - sh, float2(0.15, 0.095), 0.012), aa) * 0.85);
    col = paint(col, hex(36.0, 36.0, 44.0), fill(body, aa));
    col = paint(col, hex(255.0, 214.0, 50.0), fill(sdRBox(k - float2(0.0, -0.035), float2(0.13, 0.045), 0.006), aa));
    col = paint(col, hex(255.0, 90.0, 150.0), fill(sdBox(k - float2(0.0, -0.06), float2(0.13, 0.008)), aa));
    float win = sdRBox(k - float2(0.0, -0.025), float2(0.085, 0.024), 0.02);
    col = paint(col, hex(20.0, 20.0, 26.0), fill(win, aa));
    for (int i = 0; i < 2; i++) {
        float2 rc = k - float2(i == 0 ? -0.055 : 0.055, -0.025);
        float hub = sdCircle(rc, 0.016);
        float teeth = abs(fract(atan(rc.y, rc.x) / 6.2832 * 6.0 + uTime * 0.8) - 0.5);
        col = paint(col, hex(240.0, 240.0, 240.0), fill(hub, aa));
        col = paint(col, hex(20.0, 20.0, 26.0), fill(sdCircle(rc, 0.007), aa));
        col = paint(col, hex(20.0, 20.0, 26.0), fill(hub + 0.004, aa) * smoothstep(0.12, 0.06, teeth) * step(0.009, length(rc)));
    }
    col = paint(col, hex(20.0, 12.0, 30.0), fill(abs(body) - 0.002, aa));
    float2 bt = k - float2(0.0, 0.07);
    col = paint(col, hex(70.0, 70.0, 82.0), fill(sdRBox(bt, float2(0.09, 0.02), 0.006), aa));

    // the tape: PLAY in the corner, corner marks, a colour slip on new lines
    float2 pl = p - float2(-HW + 0.06, -0.5 + 0.06);
    col = paint(col, hex(255.0, 255.0, 255.0), fill(sdTri(pl, float2(-0.01, -0.012), float2(-0.01, 0.012), float2(0.012, 0.0)), aa) * 0.9);
    float2 e = abs(p) - float2(HW - 0.03, 0.5 - 0.03);
    float corner = max(abs(max(e.x, e.y)) - 0.0015, 0.0);
    float arm = step(max(abs(p.x) - (HW - 0.09), abs(p.y) - (0.5 - 0.09)), 0.0);
    col = paint(col, hex(255.0, 255.0, 255.0), fill(corner, aa) * (1.0 - arm) * 0.8);
    float slip = 1.0 - smoothstep(0.0, 0.2, uLine);
    col.r = mix(col.r, col.g, half(slip * 0.25));
    return half4(grain(col, fc, 0.04), 1.0);
}
"""
