package com.lyricstage.background.scenes

/**
 * A moonlit graveyard for the spooky songs: a big full moon behind drifting cloud, framed
 * by two bare trees; a hill of leaning headstones and a cross, an iron fence along the
 * front, and mist pooling low and glowing in the moonlight. Bats cross the moon on the
 * beat. Ripples stir the mist.
 */
internal const val GRAVEYARD_AGSL = """
// a bare tree: a trunk and a few forked branches from [base], [s] tall, leaning by [dir]
float tree(float2 p, float2 base, float s, float dir) {
    float2 top = base + float2(dir * 0.08, -1.0) * s;
    float d = sdTaper(p, base, top, 0.05 * s, 0.012 * s);
    for (int i = 0; i < 5; i++) {
        float fi = float(i);
        float k = 0.35 + fi * 0.13;
        float2 o = mix(base, top, k);
        float side = mod(fi, 2.0) < 0.5 ? -1.0 : 1.0;
        float2 e = o + float2(side * (0.32 - fi * 0.04) + dir * 0.1, -0.18 - fi * 0.02) * s;
        d = min(d, sdTaper(p, o, e, 0.022 * s * (1.0 - fi * 0.12), 0.003 * s));
        float2 e2 = mix(o, e, 0.6) + float2(side * 0.06, -0.12) * s;
        d = min(d, sdTaper(p, mix(o, e, 0.6), e2, 0.01 * s, 0.002 * s));
    }
    return d;
}

half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    float2 moon = float2(0.0, -0.24);
    float MR = min(0.12, HW * 0.55);

    // the night sky, lifting to a cold glow around the moon
    half3 col = mix(hex(6.0, 10.0, 22.0), hex(20.0, 34.0, 52.0), half(smoothstep(-0.5, 0.3, p.y)));
    float md = sdCircle(p - moon, MR);
    col += hex(150.0, 180.0, 210.0) * half(glow(md, 6.0) * 0.4);
    // stars away from the moon
    float2 sg = floor(p * 90.0);
    float sdot = smoothstep(0.25, 0.0, length(fract(p * 90.0) - 0.5));
    col += hex(220.0, 230.0, 255.0) * half(sdot * step(0.97, hash(sg)) * smoothstep(MR * 1.5, MR * 3.0, length(p - moon)) * step(p.y, 0.1) * (0.5 + 0.5 * sin(uTime * 2.0 + hash(sg) * 40.0)));
    // the moon: pale, with soft maria
    float2 mq = (p - moon) / MR;
    float maria = fbm(mq * 2.2 + 3.0);
    half3 mc = mix(hex(250.0, 246.0, 230.0), hex(196.0, 196.0, 190.0), half(smoothstep(0.45, 0.7, maria)));
    mc *= half(0.85 + 0.15 * sqrt(max(0.0, 1.0 - dot(mq, mq))));
    col = paint(col, mc, fill(md, aa));
    // cloud drifting across it
    float cloud = fbm(float2(p.x * 4.0 - uTime * 0.05, p.y * 10.0));
    float cb = smoothstep(0.5, 0.75, cloud) * smoothstep(-0.42, -0.3, p.y) * smoothstep(-0.08, -0.2, p.y);
    col = mix(col, hex(40.0, 50.0, 70.0) + hex(120.0, 130.0, 150.0) * half(glow(md, 10.0)), half(cb * 0.85));

    // bats crossing the moon after each beat
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float t = uBeat * 0.6 + fi * 0.15;
        float2 bp = p - (moon + float2(-0.25 + t * 0.9 * (1.0 + fi * 0.2), -0.05 + fi * 0.04 - 0.05 * t));
        float flap = sin(uTime * 18.0 + fi * 2.0);
        float d = sdCircle(bp, 0.005);
        d = min(d, sdTaper(bp, float2(0.0), float2(-0.024, -0.008 * flap), 0.005, 0.001));
        d = min(d, sdTaper(bp, float2(0.0), float2(0.024, -0.008 * flap), 0.005, 0.001));
        col = paint(col, hex(6.0, 8.0, 14.0), fill(d, aa) * step(t, 0.6));
    }

    // the hill and its headstones
    float hill = 0.25 + 0.03 * sin(p.x * 9.0 + 1.0) - 0.02 * cos(p.x * 4.0);
    for (int i = 0; i < 7; i++) {
        float fi = float(i);
        float x = (fi / 6.0 - 0.5) * 2.0 * HW * 0.9 + 0.02 * hash1(fi);
        float hy = 0.25 + 0.03 * sin(x * 9.0 + 1.0) - 0.02 * cos(x * 4.0);
        float2 q = rot(0.12 * (hash1(fi * 3.0) - 0.5)) * (p - float2(x, hy));
        float w = 0.022 + 0.01 * hash1(fi * 5.0);
        float hh = 0.05 + 0.03 * hash1(fi * 7.0);
        float stone = hash1(fi * 11.0) < 0.25
            ? min(sdBox(q - float2(0.0, -hh * 0.6), float2(0.006, hh * 0.6)), sdBox(q - float2(0.0, -hh * 0.85), float2(0.024, 0.006)))
            : min(sdBox(q - float2(0.0, -hh * 0.5), float2(w, hh * 0.5)), sdCircle(q - float2(0.0, -hh), w));
        col = paint(col, hex(22.0, 28.0, 40.0), fill(stone, aa));
        // moonlight catching the top edge
        col = paint(col, hex(80.0, 96.0, 120.0), fill(stone, aa) * (1.0 - fill(sdBox(q - float2(0.0, -hh * 0.5 + 0.004), float2(w, hh * 0.5)) , aa)) * 0.5);
    }
    col = paint(col, hex(10.0, 14.0, 22.0), smoothstep(hill - aa, hill + aa, p.y));

    // the trees framing the moon
    float tr = min(tree(p, float2(-HW * 0.9, 0.3), 0.6, 0.3), tree(p, float2(HW * 0.95, 0.32), 0.5, -0.4));
    col = paint(col, hex(6.0, 8.0, 14.0), fill(tr, aa));

    // mist: two drifting layers glowing low, stirred where a ripple lands
    float2 q = float2(p.x / aspect + 0.5, p.y + 0.5);
    float stir = ripples(q, aspect, 1.4);
    float m1 = fbm(float2(p.x * 3.0 + uTime * 0.04, p.y * 6.0) + stir * 0.5);
    float m2 = fbm(float2(p.x * 5.0 - uTime * 0.06, p.y * 9.0 + 4.0));
    float mist = smoothstep(0.1, 0.4, p.y) * (smoothstep(0.35, 0.8, m1) * 0.55 + smoothstep(0.45, 0.85, m2) * 0.35);
    col = mix(col, hex(140.0, 160.0, 190.0), half(clamp(mist + stir * 0.15, 0.0, 0.85)));

    // the iron fence along the front
    float fy = 0.43;
    float fx = fract(p.x / 0.028) - 0.5;
    float bar = max(abs(fx) * 0.028 - 0.002, max(fy - 0.07 - p.y, p.y - 0.5));
    float spike = sdTri(float2(fx * 0.028, p.y), float2(-0.006, fy - 0.068), float2(0.006, fy - 0.068), float2(0.0, fy - 0.085));
    float rails = min(abs(p.y - (fy - 0.05)), abs(p.y - (fy + 0.02))) - 0.003;
    col = paint(col, hex(4.0, 6.0, 10.0), fill(min(min(bar, spike), rails), aa));
    col = vignette(col, p, aspect, 1.2);
    return half4(grain(col, fc, 0.04), 1.0);
}
"""
