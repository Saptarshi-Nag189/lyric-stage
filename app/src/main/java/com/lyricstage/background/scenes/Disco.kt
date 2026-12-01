package com.lyricstage.background.scenes

/**
 * A disco: a mirror ball turning high in a dark room, its tiles catching the light, beams
 * sweeping out from it and flecks of reflected light drifting across the walls. Below, a
 * lit dance floor changes pattern on every beat and a crowd bobs in silhouette. Ripples
 * light up the floor tiles under them.
 */
internal const val DISCO_AGSL = """
half3 tileColour(float k) {
    float m = mod(k, 4.0);
    if (m < 1.0) return hex(255.0, 60.0, 170.0);
    if (m < 2.0) return hex(60.0, 200.0, 255.0);
    if (m < 3.0) return hex(255.0, 200.0, 60.0);
    return hex(150.0, 90.0, 255.0);
}

half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    float2 ballC = float2(0.0, -0.3);
    float R = min(0.1, HW * 0.45);
    float spin = uTime * 0.6;

    // the room: deep violet, darker at the top
    half3 col = mix(hex(14.0, 6.0, 26.0), hex(40.0, 14.0, 60.0), half(smoothstep(-0.5, 0.3, p.y)));

    // beams from the ball, slowly turning, in the room's colours
    float2 bp = p - ballC;
    float ang = atan(bp.y, bp.x);
    float rad = length(bp);
    half3 beams = half3(0.0);
    for (int i = 0; i < 6; i++) {
        float fi = float(i);
        float a = fi * 1.047 + uTime * 0.35 * (mod(fi, 2.0) < 0.5 ? 1.0 : -0.7);
        float da = abs(atan(sin(ang - a), cos(ang - a)));
        float cone = smoothstep(0.09, 0.0, da) * smoothstep(R, R * 1.6, rad) * exp(-rad * 1.6);
        beams += tileColour(fi) * half(cone * 0.5);
    }
    col += beams * half(0.7 + 0.5 * pulse(4.0));

    // flecks of reflected light drifting across the walls as the ball turns
    float2 fp = float2((ang + spin) * 6.0, rad * 26.0);
    float2 fi2 = floor(fp);
    float2 ff = fract(fp) - 0.5;
    float fh = hash(float2(mod(fi2.x, 38.0), fi2.y));
    float fleck = step(0.6, fh) * smoothstep(0.18, 0.05, length(ff * float2(1.0, 1.4))) * smoothstep(R * 1.2, R * 2.0, rad);
    col += mix(hex(255.0, 255.0, 255.0), tileColour(fh * 8.0), 0.4) * half(fleck * (0.5 + 0.5 * sin(uTime * 4.0 + fh * 30.0)));

    // the chain, and the ball itself: a sphere of small mirror tiles
    col = paint(col, hex(120.0, 120.0, 130.0), fill(sdSeg(p, float2(0.0, -0.5), ballC - float2(0.0, R)) - 0.002, aa));
    if (rad < R + aa * 2.0) {
        float2 q = bp / R;
        float zz = sqrt(max(0.0, 1.0 - dot(q, q)));
        float lon = atan(q.x, zz) + spin;
        float lat = asin(clamp(q.y, -1.0, 1.0));
        float2 t = float2(lon / 0.22, lat / 0.16);
        float2 tid = floor(t);
        float2 tf = fract(t);
        float gap = smoothstep(0.0, 0.1, min(min(tf.x, 1.0 - tf.x), min(tf.y, 1.0 - tf.y)));
        float facing = zz * (0.5 + 0.5 * hash(tid + float2(floor(uTime * 3.0), 0.0)));
        half3 mirror = mix(hex(60.0, 60.0, 80.0), hex(230.0, 230.0, 245.0), half(facing));
        // a few tiles flash as they face the light
        mirror += hex(255.0, 255.0, 255.0) * half(step(0.93, hash(tid + floor(uTime * 6.0))) * zz);
        mirror *= half(mix(0.15, 1.0, gap));
        mirror *= half(0.35 + 0.65 * smoothstep(-0.2, 1.0, zz - q.x * 0.3));
        col = paint(col, mirror, fill(rad - R, aa));
        col += hex(255.0, 255.0, 255.0) * half(glow(length(q - float2(-0.35, -0.4)) - 0.05, 10.0) * 0.5 * fill(rad - R, aa));
    }
    col += hex(255.0, 220.0, 255.0) * half(glow(rad - R, 18.0) * 0.25);

    // the dance floor in perspective: tiles that change pattern on every beat
    float hz = 0.2;
    if (p.y > hz) {
        float y = p.y - hz;
        float z = 0.12 / y;
        float x = p.x / y * 0.6;
        float2 g = float2(x * 2.2, z * 3.2);
        float2 gi = floor(g);
        float2 gf = fract(g);
        float edge = smoothstep(0.0, 0.08, min(min(gf.x, 1.0 - gf.x), min(gf.y, 1.0 - gf.y)));
        float pat = mod(uBeatN, 4.0);
        float on = pat < 1.0 ? mod(gi.x + gi.y, 2.0)
                 : (pat < 2.0 ? step(0.5, hash(gi + uBeatN))
                 : (pat < 3.0 ? mod(gi.x, 2.0) : mod(gi.y, 2.0)));
        float2 q = float2(p.x / aspect + 0.5, p.y + 0.5);
        float rp = ripples(q, aspect, 0.9);
        half3 lit = tileColour(gi.x + gi.y * 3.0 + uBeatN);
        float glowT = (on * (0.55 + 0.45 * pulse(3.0)) + rp * 1.2) * edge;
        half3 floorC = mix(hex(20.0, 12.0, 30.0), lit, half(clamp(glowT, 0.0, 1.0)));
        floorC *= half(smoothstep(0.0, 0.06, y));
        col = floorC + lit * half(0.25 * glowT * exp(-y * 4.0));
    }

    // the crowd: heads and shoulders bobbing on the beat
    float cy = 0.43;
    for (int i = 0; i < 7; i++) {
        float fi = float(i);
        float x0 = (fi / 6.0 - 0.5) * (HW * 2.2);
        float hb = hash1(fi * 7.3);
        float bob = 0.012 * pulse(5.0) * (mod(fi, 2.0) < 0.5 ? 1.0 : 0.6) + 0.004 * sin(uTime * 3.0 + fi);
        float2 c = float2(x0, cy - bob + hb * 0.02);
        float d = sdCircle(p - c - float2(0.0, -0.045), 0.024 + hb * 0.004);
        d = min(d, sdRBox(p - c - float2(0.0, 0.02), float2(0.05, 0.05), 0.03));
        // one in three throws an arm up on the beat
        if (mod(fi, 3.0) < 0.5) {
            float up = pulse(4.0);
            d = min(d, sdCapsule(p, c + float2(0.03, -0.02), c + float2(0.05, -0.02 - 0.08 * up), 0.009));
        }
        col = paint(col, hex(8.0, 4.0, 14.0), fill(d, aa));
    }
    col = vignette(col, p, aspect, 1.0);
    return half4(grain(col, fc, 0.03), 1.0);
}
"""
