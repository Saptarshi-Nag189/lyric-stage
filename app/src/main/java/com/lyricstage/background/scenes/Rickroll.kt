package com.lyricstage.background.scenes

/**
 * "Never Gonna Give You Up", stylised: a night alley set in an 80s grade - brick wall under
 * a street lamp, a chain-link fence, wet asphalt - with a faceless trench-coat dancer and
 * two backing dancers doing the hook's moves on the beat: the side step with pumping arms,
 * then the point. Framed as a VHS tape: a blinking REC dot, corner marks, and a tracking
 * wobble when a new line starts. Ripples land as splashes on the wet ground.
 */
internal const val RICKROLL_AGSL = """
// one key pose of the 4-beat loop: x = hip shift, y = right arm upper angle, z = right
// forearm angle, w = left arm upper; the left forearm and legs follow in poseB
float4 poseA(float k) {
    if (k < 0.5) return float4(-0.05, 0.35, 3.55, 0.12);
    if (k < 1.5) return float4(0.0, 0.12, 0.45, 0.35);
    if (k < 2.5) return float4(0.05, 0.35, 3.55, 0.12);
    return float4(0.0, 2.25, 2.35, 0.75);
}
// x = left forearm, y = left thigh, z = right thigh, w = body lean
float4 poseB(float k) {
    if (k < 0.5) return float4(0.4, 0.18, -0.02, -0.05);
    if (k < 1.5) return float4(3.55, 0.05, 0.05, 0.0);
    if (k < 2.5) return float4(0.4, 0.02, -0.18, 0.05);
    return float4(-0.75, 0.1, -0.1, 0.06);
}

float2 dirOf(float a) { return float2(sin(a), cos(a)); }

// the dancer, height 1, feet at the origin, y down
float dancer(float2 p, float4 A, float4 B, float bob) {
    p.x -= A.x;
    p.y -= bob;
    p = rot(B.w) * p;
    float d = sdCircle(p - float2(0.0, -0.925), 0.058);
    d = min(d, sdCircle(p - float2(0.018, -0.975), 0.05));          // the quiff
    d = min(d, sdCapsule(p, float2(0.0, -0.9), float2(0.0, -0.8), 0.03));
    // the trench coat: wide at the shoulders, flaring to the knees
    float w = mix(0.125, 0.165, clamp((p.y + 0.8) / 0.5, 0.0, 1.0));
    float coat = max(abs(p.x) - w, max(-0.81 - p.y, p.y + 0.3));
    coat = smin(coat, sdCircle(p - float2(0.0, -0.78), 0.11), 0.03);
    d = min(d, coat);
    // legs below the coat
    float2 hl = float2(-0.06, -0.46);
    float2 hr = float2(0.06, -0.46);
    float2 kl = hl + dirOf(-B.y) * 0.24;
    float2 kr = hr + dirOf(-B.z) * 0.24;
    d = min(d, sdTaper(p, hl, kl, 0.045, 0.038));
    d = min(d, sdTaper(p, hr, kr, 0.045, 0.038));
    float2 fl = kl + dirOf(-B.y * 0.4) * 0.22;
    float2 fr = kr + dirOf(-B.z * 0.4) * 0.22;
    d = min(d, sdTaper(p, kl, fl, 0.036, 0.03));
    d = min(d, sdTaper(p, kr, fr, 0.036, 0.03));
    d = min(d, sdRBox(p - fl - float2(-0.03, -0.005), float2(0.05, 0.018), 0.015));
    d = min(d, sdRBox(p - fr - float2(0.03, -0.005), float2(0.05, 0.018), 0.015));
    // arms: right arm outward is +x, left arm outward is -x
    float2 sr = float2(0.12, -0.78);
    float2 sl = float2(-0.12, -0.78);
    float2 er = sr + dirOf(A.y) * 0.18;
    float2 el = sl + dirOf(-A.w) * 0.18;
    float2 wr = er + dirOf(A.z) * 0.17;
    float2 wl = el + dirOf(-B.x) * 0.17;
    d = min(d, sdTaper(p, sr, er, 0.042, 0.036));
    d = min(d, sdTaper(p, sl, el, 0.042, 0.036));
    d = min(d, sdTaper(p, er, wr, 0.034, 0.03));
    d = min(d, sdTaper(p, el, wl, 0.034, 0.03));
    d = min(d, sdCircle(p - wr, 0.034));
    d = min(d, sdCircle(p - wl, 0.034));
    return d;
}

// a dancer drawn at [base] (feet), [s] tall, running [lag] beats behind the lead
half3 drawDancer(half3 col, float2 p, float2 base, float s, float lag, float aa, half3 body, float shade) {
    float n = uBeatN - lag;
    float k1 = mod(n, 4.0);
    float k0 = mod(n + 3.0, 4.0);
    float m = easeInOut(clamp(uBeat / 0.22, 0.0, 1.0));
    float4 A = mix(poseA(k0), poseA(k1), m);
    float4 B = mix(poseB(k0), poseB(k1), m);
    float bob = 0.025 * (1.0 - easeOut(clamp(uBeat / 0.3, 0.0, 1.0)));
    float2 q = (p - base) / s;
    float d = dancer(q, A, B, bob) * s;
    if (d > 0.03) return col;
    float a = fill(d, aa);
    // warm lamp rim from the upper left, cool neon rim from the right
    float dl = dancer((p - base + float2(0.006, 0.004)) / s, A, B, bob) * s;
    float dr = dancer((p - base - float2(0.006, 0.0)) / s, A, B, bob) * s;
    half3 c = body;
    c = paint(c, hex(255.0, 190.0, 120.0) * half(shade), a * (1.0 - fill(dl, aa)));
    c = paint(c, hex(90.0, 200.0, 255.0) * half(shade * 0.8), a * (1.0 - fill(dr, aa)) * 0.8);
    return paint(col, c, a);
}

half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    // the tape wobbles sideways for a moment as a new line starts
    float wob = (1.0 - smoothstep(0.0, 0.25, uLine)) * 0.004 * sin(fc.y * 0.35 + uTime * 40.0);
    float2 p = (fc - 0.5 * uRes) / uRes.y + float2(wob, 0.0);
    float aa = 1.5 / uRes.y;
    float ground = 0.4;
    float2 lamp = float2(-HW * 0.62, -0.3);

    // the wall: bricks in rows, mortar between, lit by the lamp and a magenta haze
    float2 b = float2(p.x / 0.07, p.y / 0.03);
    b.x += mod(floor(b.y), 2.0) * 0.5;
    float2 bf = fract(b);
    float2 bi = floor(b);
    float mortar = max(smoothstep(0.05, 0.0, min(bf.x, 1.0 - bf.x) * 0.07 / 0.03 * 0.5), smoothstep(0.09, 0.0, min(bf.y, 1.0 - bf.y)));
    half3 brick = mix(hex(92.0, 40.0, 44.0), hex(120.0, 56.0, 50.0), half(hash(bi)));
    half3 col = mix(brick, hex(34.0, 22.0, 30.0), half(mortar));
    float lit = exp(-length((p - lamp) * float2(1.0, 0.8)) * 3.2);
    col *= half(0.22 + 1.5 * lit);
    col += hex(120.0, 30.0, 110.0) * half(0.18 * smoothstep(-0.5, 0.4, p.y));
    col += hex(30.0, 120.0, 170.0) * half(0.12 * smoothstep(0.0, HW, p.x));

    // the lamp: bracket, bulb, and a soft cone down the wall
    col = paint(col, hex(20.0, 18.0, 24.0), fill(sdCapsule(p, lamp + float2(-0.06, -0.02), lamp + float2(0.0, -0.02), 0.006), aa));
    col = paint(col, hex(255.0, 220.0, 160.0), fill(sdCircle(p - lamp, 0.016), aa));
    col += hex(255.0, 170.0, 90.0) * half(glow(sdCircle(p - lamp, 0.016), 22.0) * 0.6);

    // a neon heart on the right of the wall, buzzing on the beat
    float2 hp = (p - float2(HW * 0.55, -0.22)) / 0.06;
    hp.y = -hp.y + 0.25;
    float heart = length(float2(hp.x, hp.y - sqrt(abs(hp.x)) * 0.6)) - 0.6;
    float tube = abs(heart) - 0.04;
    float buzz = 0.7 + 0.3 * pulse(6.0);
    col += hex(255.0, 60.0, 150.0) * half(fill(tube * 0.06, aa) * buzz + glow(tube * 0.06, 60.0) * 0.5 * buzz);

    // the chain-link fence across the lower wall, on posts
    float fy = smoothstep(0.08, 0.1, p.y) * step(p.y, ground);
    float dx = abs(fract((p.x + p.y) * 30.0) - 0.5);
    float dy = abs(fract((p.x - p.y) * 30.0) - 0.5);
    float wire = smoothstep(0.09, 0.03, min(dx, dy));
    col = paint(col, hex(150.0, 150.0, 170.0) * half(0.3 + lit), wire * fy * 0.55);
    float posts = smoothstep(0.006, 0.003, abs(fract(p.x / 0.3 + 0.5) - 0.5) * 0.3) * fy;
    col = paint(col, hex(60.0, 60.0, 72.0), posts);
    col = paint(col, hex(90.0, 90.0, 104.0), fill(abs(p.y - 0.1) - 0.003, aa) * step(-HW, p.x));

    // wet asphalt with the lamp and the neon mirrored in it
    if (p.y > ground) {
        float g = p.y - ground;
        half3 asphalt = mix(hex(24.0, 20.0, 30.0), hex(12.0, 10.0, 16.0), half(smoothstep(0.0, 0.1, g)));
        float streak = exp(-abs(p.x - lamp.x) * 30.0) * exp(-g * 8.0) * (0.6 + 0.4 * noise(float2(p.x * 40.0, g * 90.0 - uTime)));
        asphalt += hex(255.0, 170.0, 90.0) * half(streak * 0.5);
        asphalt += hex(255.0, 60.0, 150.0) * half(exp(-abs(p.x - HW * 0.55) * 25.0) * exp(-g * 10.0) * 0.25);
        // ripples splash on the puddles, squashed by the perspective
        float2 q = float2(p.x / aspect + 0.5, 0.0);
        float rp = 0.0;
        for (int i = 0; i < 4; i++) {
            float4 r = i == 0 ? uR0 : (i == 1 ? uR1 : (i == 2 ? uR2 : uR3));
            if (r.w > 0.0 && r.z < 1.2) {
                float2 c = float2((r.x - 0.5) * aspect, ground + 0.03 + r.y * 0.06);
                float2 e = (p - c) * float2(1.0, 3.5);
                float ring = abs(length(e) - r.z * 0.12) - 0.002;
                rp += smoothstep(0.004, 0.0, ring) * (1.0 - r.z / 1.2) * r.w;
            }
        }
        asphalt += hex(255.0, 200.0, 170.0) * half(rp * 0.6);
        col = asphalt;
    }

    // the dancers: two behind, one leading in front
    half3 body = hex(16.0, 14.0, 26.0);
    col = drawDancer(col, p, float2(-HW * 0.62, ground - 0.015), 0.2, 1.0, aa, body * 1.4, 0.55);
    col = drawDancer(col, p, float2(HW * 0.62, ground - 0.015), 0.2, 1.0, aa, body * 1.4, 0.55);
    col = drawDancer(col, p, float2(0.0, ground + 0.02), 0.29, 0.0, aa, body, 1.0);

    // the tape: a soft colour fringe, rounded dark corners, corner marks and REC
    col = vignette(col, p, aspect, 1.4);
    float2 e = abs(p) - float2(HW - 0.03, 0.5 - 0.03);
    float corner = max(abs(max(e.x, e.y)) - 0.0015, 0.0);
    float arm = step(max(abs(p.x) - (HW - 0.09), abs(p.y) - (0.5 - 0.09)), 0.0);
    col = paint(col, hex(240.0, 240.0, 240.0), fill(corner, aa) * (1.0 - arm) * 0.7);
    float rec = step(0.5, fract(uTime * 0.8));
    col = paint(col, hex(255.0, 40.0, 40.0), fill(sdCircle(p - float2(-HW + 0.06, -0.5 + 0.06), 0.011), aa) * rec);
    col = grain(col, fc, 0.05);
    return half4(col, 1.0);
}
"""
