package com.lyricstage.background.scenes

/**
 * Synthwave: a striped sun sinking behind wireframe mountains, a neon grid rolling toward
 * you, palms either side, stars overhead. The grid flashes on the beat; ripples run along
 * the grid lines.
 */
internal const val SYNTHWAVE_AGSL = """
float palmS(float2 p, float2 base, float lean, float s) {
    float d = 1e3;
    float2 prev = base;
    for (int i = 1; i <= 5; i++) {
        float k = float(i) / 5.0;
        float2 pt = base + float2(lean * k * k * s, -k * s);
        d = min(d, sdSeg(p, prev, pt) - s * mix(0.03, 0.018, k));
        prev = pt;
    }
    for (int j = 0; j < 7; j++) {
        float fj = float(j);
        float a = -3.0 + fj * 0.5;
        float2 dir = float2(cos(a), sin(a));
        float L = s * 0.36;
        float2 m = prev + dir * L * 0.55 + float2(0.0, L * 0.1);
        float2 tip = prev + dir * L + float2(0.0, L * (0.25 + 0.3 * abs(dir.x)));
        d = min(d, min(sdTaper(p, prev, m, s * 0.012, s * 0.03), sdTaper(p, m, tip, s * 0.03, s * 0.002)));
    }
    return d;
}

half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    float hz = 0.14;
    half3 col = mix(hex(12.0, 6.0, 40.0), hex(150.0, 30.0, 120.0), half(smoothstep(-0.5, hz, p.y)));
    col = mix(col, hex(255.0, 110.0, 120.0), half(smoothstep(hz - 0.1, hz, p.y) * 0.6));
    float2 sg = floor(p * 110.0);
    col += hex(255.0, 220.0, 255.0) * half(step(0.985, hash(sg)) * smoothstep(0.3, 0.0, length(fract(p * 110.0) - 0.5)) * smoothstep(0.0, -0.3, p.y));
    // the sun, banded and fading through gold to pink
    float R = min(0.16, HW * 0.7);
    float2 sc = p - float2(0.0, hz - R * 0.75);
    float sd = sdCircle(sc, R);
    float yy = sc.y / R;
    float gap = step(0.0, yy) * step(fract(yy * 6.0 - uTime * 0.3), yy * 0.55 + 0.08);
    half3 sunC = mix(hex(255.0, 230.0, 90.0), hex(255.0, 50.0, 140.0), half(clamp(yy * 0.5 + 0.5, 0.0, 1.0)));
    col += hex(255.0, 90.0, 160.0) * half(glow(sd, 9.0) * 0.4);
    col = paint(col, sunC, fill(sd, aa) * (1.0 - gap));
    // mountains: two ranges, the near one with neon ridges
    float m1 = hz - 0.07 - 0.05 * abs(sin(p.x * 7.0 + 1.0)) - 0.03 * noise(float2(p.x * 12.0, 0.0));
    float m2 = hz - 0.02 - 0.04 * abs(sin(p.x * 11.0 + 3.0)) * smoothstep(0.02, 0.2, abs(p.x));
    col = paint(col, hex(40.0, 14.0, 70.0), smoothstep(m1, m1 + aa, p.y) * step(p.y, hz));
    col = paint(col, hex(20.0, 6.0, 40.0), smoothstep(m2, m2 + aa, p.y) * step(p.y, hz));
    col += hex(60.0, 220.0, 255.0) * half(smoothstep(0.003, 0.0, abs(p.y - m2)) * step(p.y, hz) * 0.8);
    // the grid
    if (p.y > hz) {
        float y = p.y - hz;
        float z = 0.1 / y;
        float x = p.x / y;
        float lx = smoothstep(0.05, 0.0, abs(fract(x * 1.5) - 0.5) * y * 4.0);
        float lz = smoothstep(0.06, 0.0, abs(fract(z * 1.2 + uTime * 0.9) - 0.5) * y * 6.0 / max(z, 0.2));
        float2 q = float2(p.x / aspect + 0.5, p.y + 0.5);
        float rp = ripples(q, aspect, 1.0);
        half3 g = mix(hex(30.0, 4.0, 50.0), hex(8.0, 0.0, 20.0), half(smoothstep(0.0, 0.3, y)));
        g += hex(255.0, 60.0, 200.0) * half(max(lx, lz) * (0.6 + 0.4 * pulse(4.0) + rp * 1.5));
        g += hex(255.0, 80.0, 200.0) * half(exp(-y * 25.0) * 0.7);
        col = g;
    }
    float pl = min(palmS(p, float2(-HW + 0.01, 0.5), 0.25, 0.42), palmS(p, float2(HW - 0.0, 0.52), -0.28, 0.36));
    col = paint(col, hex(8.0, 0.0, 18.0), fill(pl, aa));
    return half4(grain(col, fc, 0.03), 1.0);
}
"""

/**
 * Rain on a window at night: behind the glass a city's lights swim out of focus; on it,
 * beads of water cling and trickle down, each one showing the city upside down inside it.
 * Now and then on a strong beat, lightning whitens the sky. Ripples start fresh trickles.
 */
internal const val RAIN_AGSL = """
half3 city(float2 p, float HW) {
    half3 c = mix(hex(14.0, 20.0, 44.0), hex(44.0, 34.0, 70.0), half(smoothstep(-0.5, 0.5, p.y)));
    // out-of-focus lights: soft discs in warm and neon colours
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float sc = 9.0 + fi * 5.0;
        float2 g = p * sc + float2(fi * 3.1, 0.0);
        float2 id = floor(g);
        float h = hash(id + fi * 17.0);
        float2 f = fract(g) - 0.5 - (float2(hash(id + 3.0), hash(id + 5.0)) - 0.5) * 0.5;
        float on = step(0.55, h) * smoothstep(-0.7, 0.1, p.y);
        half3 lc = h < 0.6 ? hex(255.0, 180.0, 90.0) : (h < 0.75 ? hex(255.0, 70.0, 140.0) : (h < 0.9 ? hex(80.0, 200.0, 255.0) : hex(255.0, 240.0, 200.0)));
        c += lc * half(on * smoothstep(0.42, 0.22, length(f)) * (0.34 - fi * 0.08));
    }
    return c;
}

half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    float2 off = float2(0.0);
    float drop = 0.0;
    // trickles: a column of cells, each with a bead sliding down and a trail above it
    for (int L = 0; L < 2; L++) {
        float fl = float(L);
        float cols = 14.0 + fl * 8.0;
        float2 g = float2(p.x * cols / (2.0 * HW) * aspect, p.y * 3.0 + fl * 0.5);
        float id = floor(g.x);
        float h = hash1(id + fl * 31.0);
        float speed = 0.15 + 0.25 * h;
        float yy = fract(g.y * 0.5 + uTime * speed + h * 7.0);
        float2 f = float2(fract(g.x) - 0.5 + 0.15 * sin(g.y * 9.0 + h * 20.0), yy - 0.5);
        float2 bead = f / float2(0.18, 0.09);
        float b = smoothstep(1.0, 0.6, length(bead)) * step(0.35, h);
        float trail = smoothstep(0.06, 0.0, abs(f.x)) * smoothstep(0.0, -0.4, f.y) * step(0.35, h) * 0.5;
        off += bead * b * 0.012;
        drop = max(drop, max(b, trail * 0.6));
    }
    // still droplets
    float2 sg = p * 60.0;
    float2 si = floor(sg);
    float2 sf = fract(sg) - 0.5 - (float2(hash(si), hash(si + 9.0)) - 0.5) * 0.4;
    float sd = smoothstep(0.22, 0.12, length(sf)) * step(0.7, hash(si + 3.0));
    off += sf * sd * 0.02;
    drop = max(drop, sd);
    half3 col = city(p * 0.95 + off * (drop > 0.0 ? -4.0 : 0.0), HW);
    // the glass slightly fogged, beads brighter at their lower rim
    col = mix(col, col * half(0.75) + hex(40.0, 50.0, 70.0) * half(0.1), half(1.0 - drop));
    col += hex(255.0, 255.0, 255.0) * half(drop * 0.12);
    col *= half(1.0 + drop * 0.35);
    // lightning on every eighth beat
    float bolt = mod(uBeatN, 8.0) < 0.5 ? pulse(7.0) : 0.0;
    col += hex(200.0, 210.0, 255.0) * half(bolt * 0.35 * smoothstep(0.4, -0.5, p.y));
    col = vignette(col, p, aspect, 1.0);
    return half4(grain(col, fc, 0.03), 1.0);
}
"""

/**
 * A snowy village at night: lit windows in a row of gabled houses under snow, pines along
 * the ridge, a sky full of stars, and snow falling in three depths. Ripples make the snow
 * on the ground glint.
 */
internal const val SNOW_AGSL = """
float house(float2 p, float2 base, float w, float h) {
    float body = sdBox(p - base - float2(0.0, -h * 0.5), float2(w, h * 0.5));
    float roof = sdTri(p, base + float2(-w * 1.15, -h), base + float2(w * 1.15, -h), base + float2(0.0, -h - w * 0.9));
    return min(body, roof);
}
float pine(float2 p, float2 base, float s) {
    float d = sdTri(p, base + float2(-0.45, 0.0) * s, base + float2(0.45, 0.0) * s, base + float2(0.0, -0.7) * s);
    d = min(d, sdTri(p, base + float2(-0.35, -0.35) * s, base + float2(0.35, -0.35) * s, base + float2(0.0, -1.0) * s));
    return min(d, sdBox(p - base - float2(0.0, 0.05 * s), float2(0.05 * s, 0.06 * s)));
}

half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    half3 col = mix(hex(8.0, 14.0, 40.0), hex(40.0, 60.0, 110.0), half(smoothstep(-0.5, 0.3, p.y)));
    float2 sg = floor(p * 100.0);
    col += hex(230.0, 240.0, 255.0) * half(step(0.98, hash(sg)) * smoothstep(0.3, 0.0, length(fract(p * 100.0) - 0.5)) * (0.6 + 0.4 * sin(uTime * 2.0 + hash(sg) * 30.0)));
    // far hills under snow, and a ridge of pines
    float far = 0.16 - 0.03 * sin(p.x * 6.0 + 2.0);
    col = paint(col, hex(130.0, 150.0, 190.0), smoothstep(far, far + aa, p.y));
    for (int i = 0; i < 9; i++) {
        float fi = float(i);
        float x = (fi / 8.0 - 0.5) * 2.0 * HW * 1.1;
        float s = 0.08 + 0.05 * hash1(fi);
        float d = pine(p, float2(x, far + 0.01), s);
        col = paint(col, hex(30.0, 50.0, 70.0), fill(d, aa));
    }
    // the village: houses with snow on the roofs and warm windows
    float base = 0.33;
    for (int i = 0; i < 4; i++) {
        float fi = float(i);
        float x = (fi / 3.0 - 0.5) * 2.0 * HW * 0.85;
        float w = 0.04 + 0.012 * hash1(fi * 3.0);
        float h = 0.05 + 0.02 * hash1(fi * 5.0);
        float2 b = float2(x, base + 0.01 * hash1(fi));
        float hd = house(p, b, w, h);
        col = paint(col, hex(40.0, 34.0, 52.0), fill(hd, aa));
        float roofSnow = sdTri(p, b + float2(-w * 1.2, -h + 0.006), b + float2(w * 1.2, -h + 0.006), b + float2(0.0, -h - w * 0.95));
        col = paint(col, hex(235.0, 240.0, 250.0), fill(roofSnow, aa) * smoothstep(-h - 0.004, -h - 0.012, p.y - b.y));
        float2 wq = p - b - float2(0.0, -h * 0.45);
        float win = min(sdBox(wq - float2(-w * 0.45, 0.0), float2(w * 0.22, h * 0.18)), sdBox(wq - float2(w * 0.45, 0.0), float2(w * 0.22, h * 0.18)));
        float flick = 0.85 + 0.15 * noise(float2(uTime * 3.0, fi));
        col = paint(col, hex(255.0, 190.0, 100.0) * half(flick), fill(win, aa));
        col += hex(255.0, 170.0, 80.0) * half(glow(win, 60.0) * 0.4 * flick);
    }
    // the snowy ground, glinting where ripples land
    float gy = base + 0.012;
    if (p.y > gy) {
        half3 snow = mix(hex(200.0, 210.0, 235.0), hex(150.0, 165.0, 200.0), half(smoothstep(gy, 0.5, p.y)));
        float2 q = float2(p.x / aspect + 0.5, p.y + 0.5);
        float glint = step(0.97, hash(floor(fc * 0.5))) * (0.3 + ripples(q, aspect, 1.2) * 3.0);
        snow += hex(255.0, 255.0, 255.0) * half(glint);
        col = snow;
    }
    // snow falling in three depths
    for (int L = 0; L < 3; L++) {
        float fl = float(L);
        float sc = 10.0 + fl * 7.0;
        float2 g = p * sc + float2(sin(uTime * 0.4 + fl) * 0.6, -uTime * (0.6 + fl * 0.25));
        float2 id = floor(g);
        float2 f = fract(g) - 0.5 - (float2(hash(id + fl), hash(id + fl + 7.0)) - 0.5) * 0.6;
        float r = (0.09 - fl * 0.02) * (0.6 + 0.4 * hash(id + 3.0));
        col = paint(col, hex(255.0, 255.0, 255.0), smoothstep(r, r * 0.4, length(f)) * step(0.35, hash(id + 11.0)) * (0.9 - fl * 0.2));
    }
    return half4(grain(col, fc, 0.03), 1.0);
}
"""

/**
 * Spring: a cherry branch reaches in from the top corner, heavy with blossom, against a
 * soft sky; petals come loose and tumble down, turning as they fall. Ripples shake a
 * flurry of petals loose.
 */
internal const val PETALS_AGSL = """
float blossom(float2 p, float r) {
    float a = atan(p.y, p.x);
    float k = 0.55 + 0.45 * abs(cos(a * 2.5));
    return length(p) - r * k;
}

half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    half3 col = mix(hex(60.0, 64.0, 130.0), hex(214.0, 130.0, 170.0), half(smoothstep(-0.5, 0.35, p.y)));
    col += hex(255.0, 200.0, 200.0) * half(glow(sdCircle(p - float2(HW * 0.4, 0.28), 0.05), 6.0) * 0.35);
    // distant hills
    float h1 = 0.3 - 0.04 * sin(p.x * 5.0 + 1.0);
    col = paint(col, hex(150.0, 110.0, 160.0), smoothstep(h1, h1 + aa, p.y));
    float h2 = 0.38 - 0.03 * sin(p.x * 7.0 + 4.0);
    col = paint(col, hex(100.0, 80.0, 130.0), smoothstep(h2, h2 + aa, p.y));
    // the branch from the top left
    float sway = 0.006 * sin(uTime * 0.8);
    float2 b0 = float2(-HW - 0.02, -0.42);
    float2 b1 = float2(-HW * 0.2, -0.33 + sway);
    float2 b2 = float2(HW * 0.35, -0.38 + sway * 1.5);
    float br = min(sdTaper(p, b0, b1, 0.016, 0.009), sdTaper(p, b1, b2, 0.009, 0.003));
    br = min(br, sdTaper(p, b1, b1 + float2(0.06, 0.08), 0.007, 0.002));
    br = min(br, sdTaper(p, mix(b0, b1, 0.5), mix(b0, b1, 0.5) + float2(0.03, -0.07), 0.007, 0.002));
    col = paint(col, hex(70.0, 44.0, 50.0), fill(br, aa));
    // blossom clusters along it
    for (int i = 0; i < 14; i++) {
        float fi = float(i);
        float t = hash1(fi * 3.0);
        float2 c = i < 7 ? mix(b0, b1, 0.3 + 0.7 * t) : mix(b1, b2, t);
        c += (float2(hash1(fi * 5.0), hash1(fi * 7.0)) - 0.5) * 0.04;
        float r = 0.014 + 0.008 * hash1(fi * 9.0);
        float2 q = rot(fi + uTime * 0.05) * (p - c);
        float d = blossom(q, r);
        col = paint(col, mix(hex(255.0, 190.0, 210.0), hex(255.0, 230.0, 240.0), half(hash1(fi))), fill(d, aa));
        col = paint(col, hex(220.0, 90.0, 130.0), fill(sdCircle(q, r * 0.22), aa));
    }
    // petals tumbling down; ripples shake more loose
    float extra = ripples(float2(p.x / aspect + 0.5, p.y + 0.5), aspect, 1.0);
    for (int L = 0; L < 2; L++) {
        float fl = float(L);
        float sc = 7.0 + fl * 5.0;
        float2 g = p * sc + float2(-uTime * 0.25 + sin(uTime * 0.5 + fl) * 0.5, -uTime * (0.35 + fl * 0.15));
        float2 id = floor(g);
        float h = hash(id + fl * 13.0);
        if (h > 0.55 - extra * 0.3) {
            float2 f = fract(g) - 0.5 - (float2(hash(id + 2.0), hash(id + 4.0)) - 0.5) * 0.5;
            float turn = uTime * (1.0 + h * 2.0) + h * 20.0;
            float2 q = rot(turn) * f;
            q.x /= 0.3 + 0.7 * abs(cos(turn * 0.7));
            float d = length(q * float2(1.0, 1.8)) - (0.14 - fl * 0.03);
            col = paint(col, mix(hex(255.0, 170.0, 200.0), hex(255.0, 220.0, 232.0), half(h)), fill(d, 0.04) * 0.95);
        }
    }
    return half4(grain(col, fc, 0.025), 1.0);
}
"""

/**
 * A summer meadow at dusk: the last orange light along a tree line, the first stars, tall
 * grass swaying in silhouette, and fireflies drifting and blinking. Ripples wake a cluster
 * of fireflies where they land.
 */
internal const val FIREFLIES_AGSL = """
half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    float hz = 0.18;
    half3 col = mix(hex(12.0, 20.0, 46.0), hex(40.0, 60.0, 90.0), half(smoothstep(-0.5, 0.0, p.y)));
    col = mix(col, hex(240.0, 140.0, 70.0), half(smoothstep(0.0, hz, p.y) * 0.8));
    float2 sg = floor(p * 100.0);
    col += hex(255.0, 255.0, 230.0) * half(step(0.985, hash(sg)) * smoothstep(0.3, 0.0, length(fract(p * 100.0) - 0.5)) * smoothstep(0.0, -0.3, p.y));
    // a tree line: rounded crowns in silhouette
    float tl = hz - 0.03 - 0.03 * fbm(float2(p.x * 9.0, 0.0)) - 0.02 * abs(sin(p.x * 14.0));
    col = paint(col, hex(14.0, 18.0, 26.0), smoothstep(tl, tl + aa, p.y));
    // the meadow, and grass blades swaying in the foreground
    half3 meadow = mix(hex(18.0, 24.0, 26.0), hex(6.0, 10.0, 12.0), half(smoothstep(hz, 0.5, p.y)));
    col = mix(col, meadow, half(smoothstep(hz - 0.005, hz + 0.005, p.y)));
    float grass = 1e3;
    for (int i = 0; i < 26; i++) {
        float fi = float(i);
        float x = (hash1(fi * 3.0) - 0.5) * 2.0 * HW * 1.05;
        float hgt = 0.12 + 0.12 * hash1(fi * 5.0);
        float sway = 0.02 * sin(uTime * 1.2 + fi * 0.7) + 0.01 * sin(uTime * 2.3 + fi);
        float2 b = float2(x, 0.52);
        float2 tip = b + float2(sway + (hash1(fi * 7.0) - 0.5) * 0.05, -hgt);
        grass = min(grass, sdTaper(p, b, tip, 0.006, 0.0005));
    }
    col = paint(col, hex(4.0, 6.0, 8.0), fill(grass, aa));
    // fireflies: drifting, blinking yellow-green
    float2 q = float2(p.x / aspect + 0.5, p.y + 0.5);
    for (int i = 0; i < 22; i++) {
        float fi = float(i);
        float2 base = float2((hash1(fi) - 0.5) * 2.0 * HW, 0.05 + 0.4 * hash1(fi * 2.0));
        float2 pos = base + 0.03 * float2(sin(uTime * (0.3 + hash1(fi * 3.0) * 0.4) + fi), cos(uTime * (0.25 + hash1(fi * 4.0) * 0.3) + fi * 2.0));
        float blink = smoothstep(0.6, 1.0, sin(uTime * (1.0 + hash1(fi * 5.0)) + fi * 9.0));
        blink = max(blink, ripples(float2(pos.x / aspect + 0.5, pos.y + 0.5), aspect, 1.5) * 2.0);
        float d = length(p - pos);
        col += hex(220.0, 255.0, 120.0) * half(blink * (smoothstep(0.004, 0.0, d) + exp(-d * 80.0) * 0.5));
    }
    return half4(grain(col, fc, 0.03), 1.0);
}
"""
