package com.lyricstage.background.scenes

/**
 * What the cricket and football scenes share: a stadium at night - floodlight towers
 * flaring in the top corners, tiered stands packed with a crowd whose flags and scarves
 * wave and whose phones flash where ripples land - and fireworks over the roof when a new
 * line starts.
 */
internal const val STADIUM_COMMON = """
half3 crowdColour(float h) {
    if (h < 0.25) return hex(255.0, 153.0, 51.0);
    if (h < 0.45) return hex(240.0, 240.0, 240.0);
    if (h < 0.65) return hex(30.0, 140.0, 60.0);
    if (h < 0.8) return hex(40.0, 90.0, 220.0);
    return hex(230.0, 40.0, 60.0);
}

// sky, stands, crowd and floodlights down to [rim]; returns the colour above the field
half3 stadium(float2 p, float HW, float aa, float rim, float aspect) {
    half3 col = mix(hex(6.0, 8.0, 24.0), hex(26.0, 30.0, 64.0), half(smoothstep(-0.5, rim, p.y)));
    // the roof line and three tiers of stands
    float top = rim - 0.17 - 0.03 * (p.x / HW) * (p.x / HW);
    if (p.y > top) {
        float tier = clamp((p.y - top) / (rim - top), 0.0, 1.0);
        half3 stand = mix(hex(22.0, 24.0, 44.0), hex(36.0, 36.0, 60.0), half(tier));
        // the crowd: a speckle of shirts and flags, bobbing
        float2 cg = float2(p.x * 160.0, (p.y + 0.002 * sin(p.x * 80.0 + uTime * 4.0)) * 140.0);
        float h = hash(floor(cg));
        float person = smoothstep(0.45, 0.2, length(fract(cg) - 0.5));
        stand = mix(stand, crowdColour(h) * half(0.35 + 0.4 * tier), half(person * 0.9));
        // a wave running round the ground
        float wv = fract(p.x / (2.0 * HW) * 0.5 - uTime * 0.12) - 0.5;
        float wave = exp(-wv * wv * 60.0);
        stand += crowdColour(h) * half(wave * person * 0.35);
        // tier lines
        stand *= half(0.8 + 0.2 * step(0.08, fract(tier * 3.0)));
        // phones flashing, more where ripples land
        float2 q = float2(p.x / aspect + 0.5, p.y + 0.5);
        float flash = step(0.996 - ripples(q, aspect, 1.0) * 0.03, hash(floor(cg) + floor(uTime * 8.0)));
        stand += hex(255.0, 255.0, 255.0) * half(flash);
        col = stand;
        col = paint(col, hex(70.0, 72.0, 96.0), fill(abs(p.y - top) - 0.003, aa));
    }
    // floodlight towers with a bank of lamps and a wide flare
    for (int i = 0; i < 2; i++) {
        float sx = i == 0 ? -1.0 : 1.0;
        float2 head = float2(sx * HW * 0.78, rim - 0.32);
        col = paint(col, hex(30.0, 32.0, 50.0), fill(sdSeg(p, head, float2(sx * HW * 0.86, rim - 0.17)) - 0.004, aa));
        float2 lp = p - head;
        float bank = sdRBox(lp, float2(0.045, 0.02), 0.004);
        col = paint(col, hex(40.0, 42.0, 60.0), fill(bank, aa));
        float2 lg = fract(lp * float2(1.0 / 0.015, 1.0 / 0.013)) - 0.5;
        col = paint(col, hex(255.0, 255.0, 240.0), smoothstep(0.32, 0.22, length(lg)) * fill(bank + 0.003, aa));
        col += hex(220.0, 230.0, 255.0) * half(glow(bank, 22.0) * 0.6);
        col += hex(200.0, 210.0, 255.0) * half(exp(-abs(lp.y) * 70.0) * exp(-abs(lp.x) * 4.0) * 0.4);
    }
    // fireworks over the roof as each line starts
    if (uLine < 1.6) {
        for (int k = 0; k < 2; k++) {
            float fk = float(k);
            float2 c = float2((fk * 2.0 - 1.0) * HW * 0.4, rim - 0.36 - fk * 0.04);
            float t = uLine / 1.6;
            float burst = 0.0;
            for (int j = 0; j < 12; j++) {
                float fj = float(j);
                float a = fj * 0.5236 + fk;
                float2 o = float2(cos(a), sin(a)) * easeOut(t) * 0.09 + float2(0.0, t * t * 0.04);
                burst += smoothstep(0.006, 0.0, length(p - c - o)) * (1.0 - t);
            }
            col += crowdColour(fract(fk * 0.37 + 0.1)) * half(burst * 1.4);
        }
    }
    return col;
}
"""

/**
 * Cricket under lights: the pitch runs away from the bowler's end to the stumps, the
 * outfield is mown in rings, and every few beats a ball streaks down the pitch and the
 * bails fly. A faceless batter waits at the crease.
 */
internal const val CRICKET_AGSL = STADIUM_COMMON + """
half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    float rim = -0.12;
    half3 col = stadium(p, HW, aa, rim, aspect);
    if (p.y > rim) {
        float y = p.y - rim;
        float z = 0.06 / y;
        float x = p.x / y;
        // outfield: mown rings round the square
        float rings = step(0.5, fract(length(float2(x * 0.5, z * 0.6)) * 1.5));
        half3 grass = mix(hex(24.0, 92.0, 44.0), hex(32.0, 110.0, 52.0), half(rings));
        grass *= half(0.6 + 0.6 * smoothstep(0.0, 0.3, y));
        // the boundary rope, near the stands
        grass = paint(grass, hex(240.0, 240.0, 240.0), smoothstep(0.004, 0.0, abs(y - 0.012)) * 0.7);
        col = grass;
        // the pitch: a pale strip with creases at both ends
        float pw = 0.16;
        if (abs(x) < pw) {
            half3 pitch = mix(hex(196.0, 170.0, 120.0), hex(176.0, 150.0, 104.0), half(noise(float2(x * 30.0, z * 8.0))));
            float crease = smoothstep(0.02, 0.0, abs(z - 0.9)) + smoothstep(0.006, 0.0, abs(z - 0.2));
            pitch = paint(pitch, hex(250.0, 250.0, 250.0), crease);
            col = paint(col, pitch, smoothstep(pw, pw - 0.01, abs(x)));
        }
    }
    // the far stumps, a faceless batter, and the ball every fourth beat
    float2 st = float2(0.0, rim + 0.06 / 0.95);
    float s = 0.065;
    float bats = mod(uBeatN, 4.0);
    float t = uBeat / 0.35;                                   // the ball's flight
    float hit = bats < 0.5 ? clamp(t - 1.0, 0.0, 1.5) : 0.0;  // time since it hit the stumps
    for (int i = 0; i < 3; i++) {
        float fi = float(i) - 1.0;
        float2 sb = st + float2(fi * s * 0.12, 0.0);
        float lean = hit > 0.0 ? fi * 0.25 * easeOut(hit) : 0.0;
        float2 topS = sb + float2(sin(lean), -cos(lean)) * s * 0.8;
        col = paint(col, hex(240.0, 225.0, 190.0), fill(sdSeg(p, sb, topS) - s * 0.03, aa));
    }
    // the bails, flying off
    for (int i = 0; i < 2; i++) {
        float fi = float(i) * 2.0 - 1.0;
        float2 b0 = st + float2(fi * s * 0.06, -s * 0.82);
        float2 b = b0 + float2(fi * hit * 0.09, -hit * 0.12 + hit * hit * 0.08);
        float2 bq = rot(hit * fi * 8.0) * (p - b);
        col = paint(col, hex(250.0, 200.0, 60.0), fill(sdBox(bq, float2(s * 0.07, s * 0.02)), aa));
    }
    // the batter, in silhouette, side-on at the crease with the bat raised
    float2 bp = (p - (st + float2(-s * 0.5, 0.0))) / (s * 1.5);
    float bd = sdCircle(bp - float2(0.0, -0.9), 0.08);
    bd = min(bd, sdRBox(bp - float2(0.0, -0.6), float2(0.1, 0.2), 0.06));
    bd = min(bd, sdTaper(bp, float2(-0.03, -0.42), float2(-0.08, 0.0), 0.06, 0.045));
    bd = min(bd, sdTaper(bp, float2(0.04, -0.42), float2(0.1, 0.0), 0.06, 0.045));
    bd = min(bd, sdCapsule(bp, float2(0.05, -0.68), float2(0.18, -0.85), 0.035));
    bd = min(bd, sdRBox(rot(-0.6) * (bp - float2(0.26, -1.0)), float2(0.03, 0.17), 0.02));
    col = paint(col, hex(240.0, 240.0, 245.0), fill(bd * s * 1.5, aa));
    col = paint(col, hex(200.0, 204.0, 214.0), fill(bd * s * 1.5, aa) * smoothstep(-0.9, -0.5, bp.y) * 0.5);
    // the ball: from near the bottom of the screen down the pitch to the stumps
    if (bats < 0.5 && t < 1.0) {
        float e = easeInOut(t);
        float2 from = float2(0.02, 0.42);
        float2 bpos = mix(from, st + float2(0.0, -s * 0.4), e) + float2(0.0, -0.06 * sin(e * 3.1416) * (1.0 - e));
        float r = mix(0.012, 0.004, e);
        float trail = sdSeg(p, bpos, mix(from, bpos, 0.85));
        col += hex(255.0, 180.0, 160.0) * half(smoothstep(r, 0.0, trail) * 0.5);
        col = paint(col, hex(200.0, 20.0, 30.0), fill(sdCircle(p - bpos, r), aa));
    }
    col = vignette(col, p, aspect, 1.0);
    return half4(grain(col, fc, 0.03), 1.0);
}
"""

/**
 * Football under lights: a striped pitch runs to the goal, the crowd waves scarves, and
 * every fourth beat the ball curls into the top corner and the net bulges. Confetti and
 * fireworks greet each new line.
 */
internal const val FOOTBALL_AGSL = STADIUM_COMMON + """
half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    float rim = -0.12;
    half3 col = stadium(p, HW, aa, rim, aspect);
    if (p.y > rim) {
        float y = p.y - rim;
        float z = 0.07 / y;
        float x = p.x / y;
        float stripe = step(0.5, fract(z * 1.4));
        half3 grass = mix(hex(30.0, 120.0, 50.0), hex(40.0, 140.0, 60.0), half(stripe));
        grass *= half(0.55 + 0.6 * smoothstep(0.0, 0.3, y));
        // the markings, drawn straight in screen space: goal line, six-yard box,
        // penalty box, spot and the arc
        float gs0 = min(1.0, HW / 0.2);
        float gy = rim + 0.07;
        float lw = 0.0025;
        float d = abs(p.y - gy) + max(abs(p.x) - 0.5, 0.0);
        d = min(d, sdSeg(p, float2(-0.2 * gs0, gy + 0.04), float2(0.2 * gs0, gy + 0.04)));
        d = min(d, sdSeg(p, float2(-0.17 * gs0, gy), float2(-0.2 * gs0, gy + 0.04)));
        d = min(d, sdSeg(p, float2(0.17 * gs0, gy), float2(0.2 * gs0, gy + 0.04)));
        d = min(d, sdSeg(p, float2(-0.42 * gs0, gy + 0.13), float2(0.42 * gs0, gy + 0.13)));
        d = min(d, sdSeg(p, float2(-0.32 * gs0, gy), float2(-0.42 * gs0, gy + 0.13)));
        d = min(d, sdSeg(p, float2(0.32 * gs0, gy), float2(0.42 * gs0, gy + 0.13)));
        float2 ac = (p - float2(0.0, gy + 0.13)) * float2(1.0, 3.0);
        d = min(d, max(abs(length(ac) - 0.12 * gs0) , gy + 0.13 - p.y));
        d = min(d, length((p - float2(0.0, gy + 0.09)) * float2(1.0, 2.0)) - 0.003);
        col = paint(grass, hex(240.0, 240.0, 240.0), smoothstep(lw, lw * 0.3, d) * 0.85);
    }
    // the goal: posts, crossbar, and the net bulging when the ball hits it
    float gs = min(1.0, HW / 0.2);
    float2 gc = float2(0.0, rim + 0.07);
    float gw = 0.16 * gs;
    float gh = 0.07 * gs;
    float shot = mod(uBeatN, 4.0);
    float t = uBeat / 0.4;
    float bulge = shot < 0.5 ? smoothstep(0.85, 1.0, t) * exp(-max(t - 1.0, 0.0) * 3.0) : 0.0;
    float2 gp = p - gc;
    if (abs(gp.x) < gw && gp.y > -gh && gp.y < 0.0) {
        float2 hitAt = float2(gw * 0.6, -gh * 0.75);
        float push = bulge * exp(-dot(gp - hitAt, gp - hitAt) * 900.0);
        float2 nq = gp + (gp - hitAt) * push * 0.6;
        float mesh = max(smoothstep(0.12, 0.0, abs(fract(nq.x * 180.0) - 0.5) - 0.38), smoothstep(0.12, 0.0, abs(fract(nq.y * 180.0) - 0.5) - 0.38));
        col = mix(col * half(0.7), col, half(0.3));
        col = paint(col, hex(230.0, 230.0, 240.0), mesh * 0.5);
    }
    float posts = min(sdBox(gp - float2(-gw, -gh * 0.5), float2(0.003, gh * 0.5)), sdBox(gp - float2(gw, -gh * 0.5), float2(0.003, gh * 0.5)));
    posts = min(posts, sdBox(gp - float2(0.0, -gh), float2(gw + 0.003, 0.003)));
    col = paint(col, hex(250.0, 250.0, 250.0), fill(posts, aa));
    // the ball curling into the top corner
    if (shot < 0.5 && t < 1.15) {
        float e = easeInOut(min(t, 1.0));
        float2 from = float2(-0.05, 0.44);
        float2 to = gc + float2(gw * 0.6, -gh * 0.75);
        float2 bpos = mix(from, to, e) + float2(-0.08 * sin(e * 3.1416), -0.1 * sin(e * 3.1416));
        float r = mix(0.022, 0.006, e);
        float2 bq = rot(uTime * 10.0) * (p - bpos);
        float ball = sdCircle(bq, r);
        half3 bc = hex(250.0, 250.0, 250.0);
        float panel = step(0.5, fract(atan(bq.y, bq.x) / 6.2832 * 5.0)) * step(r * 0.45, length(bq));
        bc = mix(bc, hex(20.0, 20.0, 30.0), half(panel * 0.8 + fill(sdStar(bq, r * 0.5, 0.6), aa)));
        col = paint(col, hex(0.0, 0.0, 0.0), fill(sdCircle(p - float2(bpos.x, mix(from.y, to.y + 0.05, e) + 0.01), r * 0.9), aa * 3.0) * 0.3);
        col = paint(col, bc, fill(ball, aa));
    }
    // confetti falling as a line starts
    if (uLine < 1.2) {
        float2 cq = p * 26.0 + float2(0.0, -uLine * 6.0);
        float2 ci = floor(cq);
        float ch = hash(ci);
        float2 cf = fract(cq) - 0.5 + float2(0.2 * sin(uTime * 3.0 + ch * 10.0), 0.0);
        float conf = step(0.9, ch) * fill(sdBox(rot(ch * 9.0 + uTime * 4.0) * cf, float2(0.16, 0.06)), 0.04) * (1.0 - uLine / 1.2);
        col = paint(col, crowdColour(fract(ch * 7.0)), conf);
    }
    col = vignette(col, p, aspect, 1.0);
    return half4(grain(col, fc, 0.03), 1.0);
}
"""
