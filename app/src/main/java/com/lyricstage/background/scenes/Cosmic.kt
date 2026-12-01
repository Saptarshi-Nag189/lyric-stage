package com.lyricstage.background.scenes

/**
 * One great cut gem turning slowly on dark velvet: crown and pavilion facets catch the
 * light in turn, coloured by the song, and on the beat star-glints flash off its edges and
 * caustic light dances on the velvet. Ripples throw a glint where they land.
 */
internal const val GEMS_AGSL = """
half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    half3 tint = mix(hex(40.0, 110.0, 255.0), uC1, 0.35);
    half3 col = mix(hex(8.0, 8.0, 20.0), hex(24.0, 18.0, 44.0), half(smoothstep(0.6, -0.2, length(p))));
    // caustics on the velvet
    float ca = fbm(p * 7.0 + float2(uTime * 0.15, -uTime * 0.1));
    float cb = fbm(p * 11.0 - float2(uTime * 0.12, 0.0) + 5.0);
    col += tint * half(pow(smoothstep(0.55, 0.9, ca * cb * 1.8), 2.0) * 0.5 * (0.7 + 0.3 * pulse(3.0)));
    // the gem, lower on the screen: a crown above the girdle and a pavilion to the point
    float s = min(0.15, HW * 0.62);
    float2 g = (p - float2(0.0, 0.26)) / s;
    float turn = uTime * 0.35;
    float crown = max(abs(g.x) - mix(0.62, 1.0, clamp((g.y + 0.35) / 0.35, 0.0, 1.0)), max(-0.35 - g.y, g.y));
    float pav = max(abs(g.x) - (1.0 - g.y) * 1.0, max(-g.y, g.y - 1.0));
    float gem = min(crown, pav);
    if (gem < 0.02) {
        // facets: slices by angle that brighten as they turn toward the light
        float fa = g.y < 0.0 ? g.x / mix(0.62, 1.0, clamp((g.y + 0.35) / 0.35, 0.0, 1.0)) : g.x / max(1.0 - g.y, 0.01);
        float slices = g.y < 0.0 ? 4.0 : 6.0;
        float sid = floor((fa * 0.5 + 0.5) * slices + (g.y < -0.33 ? 0.5 : 0.0));
        float lit = 0.5 + 0.5 * sin(turn * 3.0 + sid * 1.9 + (g.y < 0.0 ? 1.0 : 0.0));
        float edgeV = abs(fract((fa * 0.5 + 0.5) * slices) - 0.5);
        half3 fcol = mix(tint * half(0.25), mix(tint, hex(255.0, 255.0, 255.0), 0.6), half(lit * lit));
        fcol *= half(g.y < 0.0 ? 1.1 : 0.85 - g.y * 0.3);
        fcol += hex(255.0, 255.0, 255.0) * half(smoothstep(0.03, 0.0, edgeV) * 0.15 + smoothstep(0.02, 0.0, abs(g.y)) * 0.4);
        col = paint(col, fcol, fill(gem * s, aa));
    }
    col += tint * half(glow(gem * s, 25.0) * 0.4);
    // star glints off the edges on the beat, and where ripples land
    float4 r = newest();
    for (int i = 0; i < 4; i++) {
        float fi = float(i);
        float2 sp = float2(0.0, 0.26) + s * float2(cos(fi * 1.7 + uBeatN), -0.2 + 0.6 * sin(fi * 2.3 + uBeatN));
        float k = pulse(3.0) * step(0.4, hash1(fi + uBeatN));
        if (i == 3 && r.w > 0.0) { sp = float2((r.x - 0.5) * aspect, r.y - 0.5); k = max(k, 1.0 - r.z); }
        float2 d = abs(p - sp);
        float star = exp(-d.x * 400.0) * exp(-d.y * 30.0) + exp(-d.y * 400.0) * exp(-d.x * 30.0);
        col += hex(255.0, 255.0, 255.0) * half(star * k * 1.2);
    }
    col = vignette(col, p, aspect, 1.0);
    return half4(grain(col, fc, 0.02), 1.0);
}
"""

/**
 * Deep space: a nebula of the song's colours drifting behind star fields at three depths,
 * a ringed planet low on one side with its small moon, and a shooting star when a new
 * line begins. Ripples twinkle the stars around them.
 */
internal const val SPACE_AGSL = """
half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    half3 col = hex(4.0, 4.0, 14.0);
    float n = fbm(p * 2.5 + float2(uTime * 0.01, 0.0));
    float n2 = fbm(p * 4.0 - float2(0.0, uTime * 0.008) + 9.0);
    col += mix(uC0, hex(120.0, 60.0, 200.0), 0.5) * half(smoothstep(0.45, 0.85, n) * 0.45);
    col += mix(uC1, hex(40.0, 120.0, 220.0), 0.5) * half(smoothstep(0.5, 0.9, n2) * 0.35);
    float2 q = float2(p.x / aspect + 0.5, p.y + 0.5);
    float tw = ripples(q, aspect, 1.5);
    for (int L = 0; L < 3; L++) {
        float fl = float(L);
        float sc = 40.0 + fl * 35.0;
        float2 g = p * sc + float2(uTime * (0.2 + fl * 0.25), 0.0);
        float2 id = floor(g);
        float h = hash(id + fl * 7.0);
        float2 f = fract(g) - 0.5 - (float2(hash(id + 1.0), hash(id + 2.0)) - 0.5) * 0.6;
        float st = step(0.9, h) * smoothstep(0.12 - fl * 0.03, 0.0, length(f)) * (0.6 + 0.4 * sin(uTime * (1.0 + h * 3.0) + h * 40.0) + tw);
        col += hex(230.0, 235.0, 255.0) * half(st);
    }
    // the planet, half off the lower left, banded, lit from the upper right, with a ring
    float R = 0.2;
    float2 pc = p - float2(-HW * 0.55, 0.36);
    float2 rq = rot(-0.35) * pc;
    float ringE = length(rq * float2(1.0, 4.2));
    float ring = smoothstep(0.012, 0.0, abs(ringE - R * 1.55) - 0.035) * (0.6 + 0.4 * sin(ringE * 120.0));
    float behind = step(0.0, -rq.y);
    float pd = sdCircle(pc, R);
    col = paint(col, hex(220.0, 190.0, 160.0) * half(0.7), ring * behind * 0.8);
    if (pd < aa * 2.0) {
        float bands = fbm(float2(rq.y * 18.0, rq.x * 2.0 + uTime * 0.02));
        half3 pcol = mix(hex(200.0, 140.0, 100.0), hex(240.0, 210.0, 170.0), half(bands));
        float light = clamp(dot(normalize(float3(pc / R, sqrt(max(0.0, 1.0 - dot(pc, pc) / (R * R))))), normalize(float3(0.6, -0.6, 0.5))), 0.0, 1.0);
        pcol *= half(0.08 + 0.92 * light);
        col = paint(col, pcol, fill(pd, aa));
    }
    col = paint(col, hex(230.0, 200.0, 170.0) * half(0.85), ring * (1.0 - behind) * 0.9);
    col += hex(255.0, 200.0, 160.0) * half(glow(pd, 30.0) * 0.25);
    // its moon
    float2 mc = p - float2(HW * 0.55, -0.32);
    float md = sdCircle(mc, 0.025);
    col = paint(col, hex(190.0, 190.0, 200.0) * half(0.3 + 0.7 * smoothstep(-0.02, 0.02, mc.x - mc.y)), fill(md, aa));
    // a shooting star as each line starts
    if (uLine < 0.8) {
        float t = uLine / 0.8;
        float2 a = float2(HW * 0.8, -0.42) + float2(-0.5, 0.25) * easeOut(t);
        float d = sdSeg(p, a, a - float2(-0.5, 0.25) * 0.15);
        col += hex(255.0, 255.0, 255.0) * half(smoothstep(0.003, 0.0, d) * (1.0 - t) + glow(sdCircle(p - a, 0.003), 200.0) * (1.0 - t));
    }
    return half4(grain(col, fc, 0.02), 1.0);
}
"""

/**
 * A bonfire in the woods at night: logs crossed at the bottom, flames licking up out of
 * them, the glow warming the ground and the nearest trunks, sparks rising and drifting
 * away on the air, smoke above. On the beat the fire flares. Ripples throw up sparks.
 */
internal const val EMBERS_AGSL = """
half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    float2 fire = float2(0.0, 0.4);
    float flare = 1.0 + 0.3 * pulse(4.0);
    half3 col = mix(hex(6.0, 6.0, 14.0), hex(30.0, 14.0, 20.0), half(smoothstep(-0.5, 0.5, p.y)));
    float warm = exp(-length((p - fire) * float2(0.8, 1.0)) * 3.0) * flare;
    col += hex(255.0, 110.0, 40.0) * half(warm * 0.5);
    // trunks of the woods behind, lit from below
    for (int i = 0; i < 6; i++) {
        float fi = float(i);
        float x = (fi / 5.0 - 0.5) * 2.0 * HW * 1.1 + 0.03 * hash1(fi);
        float w = 0.012 + 0.01 * hash1(fi * 3.0);
        float d = abs(p.x - x) - w;
        float lit = exp(-length(float2(x, 0.3) - fire) * 4.0) * flare;
        col = paint(col, hex(16.0, 10.0, 12.0) + hex(255.0, 120.0, 50.0) * half(lit * 0.25 * smoothstep(-0.2, 0.4, p.y)), fill(d, aa) * smoothstep(-0.5, -0.4, p.y));
    }
    // the ground
    float gy = 0.38;
    col = paint(col, hex(20.0, 12.0, 10.0) + hex(255.0, 100.0, 40.0) * half(exp(-length((p - fire) * float2(0.6, 2.0)) * 5.0) * 0.6 * flare), smoothstep(gy, gy + 0.01, p.y));
    // smoke drifting up
    float sm = fbm(float2(p.x * 4.0, p.y * 3.0 + uTime * 0.3));
    col = mix(col, hex(60.0, 50.0, 56.0), half(smoothstep(0.5, 0.8, sm) * smoothstep(0.35, -0.2, p.y) * exp(-abs(p.x) * 6.0) * 0.4));
    // flames: a teardrop body whose edge licks upward
    float2 fq = p - fire;
    float hgt = 0.18 * flare;
    float yy = clamp(-fq.y / hgt, 0.0, 1.0);
    float width = 0.09 * (1.0 - yy) * sqrt(max(yy, 0.0) + 0.15);
    float n = fbm(float2(fq.x * 14.0, fq.y * 9.0 + uTime * 3.0));
    float flame = smoothstep(width * (0.6 + 0.8 * n), width * 0.2, abs(fq.x)) * step(fq.y, 0.02) * step(-hgt * 1.3, fq.y);
    flame *= smoothstep(1.2, 0.5, yy + n * 0.5);
    half3 fcol = mix(hex(255.0, 240.0, 180.0), hex(255.0, 90.0, 20.0), half(smoothstep(0.0, 0.8, yy + (1.0 - flame) * 0.5)));
    col = mix(col, fcol, half(clamp(flame * 1.4, 0.0, 1.0)));
    col += hex(255.0, 140.0, 50.0) * half(glow(length(fq * float2(1.0, 0.7)) - 0.05, 12.0) * 0.4 * flare);
    // logs crossed under it
    float logs = min(sdCapsule(p, fire + float2(-0.1, 0.03), fire + float2(0.08, -0.005), 0.014), sdCapsule(p, fire + float2(0.1, 0.03), fire + float2(-0.08, -0.005), 0.014));
    col = paint(col, hex(40.0, 22.0, 16.0), fill(logs, aa));
    col += hex(255.0, 90.0, 30.0) * half(fill(logs, aa) * smoothstep(0.02, -0.01, p.y - fire.y) * 0.4);
    // sparks rising, more when ripples land
    float extra = 0.0;
    float4 r = newest();
    if (r.w > 0.0) extra = (1.0 - clamp(r.z, 0.0, 1.0)) * r.w;
    for (int i = 0; i < 18; i++) {
        float fi = float(i);
        float life = fract(uTime * (0.25 + 0.15 * hash1(fi)) + hash1(fi * 3.0));
        if (i > 11 && extra < 0.2) continue;
        float2 sp = fire + float2((hash1(fi * 5.0) - 0.5) * 0.06 + 0.05 * sin(life * 6.0 + fi) * life, -life * 0.6);
        float d = length(p - sp);
        col += hex(255.0, 170.0, 60.0) * half((smoothstep(0.003, 0.0, d) + exp(-d * 200.0) * 0.4) * (1.0 - life));
    }
    col = vignette(col, p, aspect, 1.2);
    return half4(grain(col, fc, 0.03), 1.0);
}
"""
