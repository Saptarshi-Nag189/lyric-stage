package com.lyricstage.background.scenes

/**
 * A night race seen from just behind the car: the circuit runs to a vanishing point under
 * floodlit grandstands, red and white kerbs streak past, the rain light blinks and heat
 * shimmers off the engine. When the scene starts, five start lights come on one by one and
 * go out together, and the car pulls away. A chequered flag waves from a marshal's pole by
 * the track. Ripples throw sparks from under the car.
 */
internal const val RACING_AGSL = """
half4 main(float2 fc) {
    float aspect = uRes.x / uRes.y;
    float HW = 0.5 * aspect;
    float2 p = (fc - 0.5 * uRes) / uRes.y;
    float aa = 1.5 / uRes.y;
    float h = -0.1;                                   // the horizon
    float go = smoothstep(3.6, 5.5, uIntro);          // lights out, then up to speed
    float dist = uTime * 9.0 * go;                    // how far the car has come

    // sky: navy to violet, and the glow of the circuit's lights on the haze
    half3 col = mix(hex(10.0, 12.0, 34.0), hex(48.0, 20.0, 70.0), half(smoothstep(-0.5, h, p.y)));
    col += hex(255.0, 140.0, 80.0) * half(exp(-abs(p.y - h) * 22.0) * 0.35);
    // grandstands: two banks of lights by the horizon
    float stand = step(p.y, h) * step(h - 0.05 - 0.04 * abs(p.x) / HW, p.y);
    float2 sp = float2(p.x * 120.0, p.y * 160.0);
    float bulbs = step(0.9, hash(floor(sp))) * (0.6 + 0.4 * sin(uTime * 3.0 + hash(floor(sp)) * 20.0));
    col = paint(col, hex(22.0, 18.0, 40.0), stand);
    col += hex(255.0, 230.0, 190.0) * half(stand * bulbs * 0.7);
    // floodlight towers on either side, flaring
    for (int i = 0; i < 2; i++) {
        float sx = i == 0 ? -1.0 : 1.0;
        float2 top = float2(sx * HW * 0.8, h - 0.22);
        col = paint(col, hex(30.0, 26.0, 46.0), fill(sdSeg(p, top, float2(sx * HW * 0.85, h)) - 0.003, aa));
        float2 lp = p - top;
        col += hex(255.0, 250.0, 230.0) * half(glow(sdBox(lp, float2(0.025, 0.008)), 60.0) * 0.9);
        col += hex(200.0, 220.0, 255.0) * half(exp(-abs(lp.y) * 140.0) * exp(-abs(lp.x) * 6.0) * 0.35);
    }

    // the circuit below the horizon
    if (p.y > h) {
        float y = p.y - h;
        float z = 0.08 / y;                            // distance down the track
        float bend = 0.08 * sin(z * 0.35 + uTime * 0.2) * smoothstep(0.0, 1.0, z * 0.1);
        float x = (p.x - bend * y * 6.0) / y;           // across the track, in track units
        float road = 0.42;
        half3 g = mix(hex(10.0, 30.0, 24.0), hex(18.0, 50.0, 36.0), half(noise(float2(x * 3.0, z * 4.0 + dist))));
        half3 c = g;
        if (abs(x) < road) {
            half3 tarmac = mix(hex(34.0, 34.0, 42.0), hex(46.0, 46.0, 56.0), half(noise(float2(x * 20.0, (z + dist) * 6.0))));
            // the floodlights shine on the surface in long bands
            tarmac += hex(120.0, 120.0, 140.0) * half(0.25 * exp(-y * 6.0));
            float dash = step(0.6, fract((z + dist) * 1.6)) * smoothstep(0.012, 0.006, abs(x));
            c = paint(tarmac, hex(220.0, 220.0, 220.0), dash * 0.8);
        }
        // kerbs: red and white blocks along both edges
        float kx = abs(x) - road;
        if (kx > 0.0 && kx < 0.07) {
            float stripe = step(0.5, fract((z + dist) * 3.0));
            half3 kerb = stripe > 0.5 ? hex(210.0, 30.0, 36.0) : hex(235.0, 235.0, 235.0);
            kerb *= half(0.75 + 0.25 * pulse(5.0));
            c = kerb;
        }
        // fog toward the horizon, and lights on posts along the run-off
        float postZ = fract((z + dist) * 0.5);
        float post = smoothstep(0.02, 0.0, abs(abs(x) - 0.75) - 0.015) * step(postZ, 0.08);
        c += hex(255.0, 200.0, 140.0) * half(post * 0.8);
        c = mix(c, hex(60.0, 30.0, 70.0), half(exp(-y * 14.0) * 0.9));
        col = c;
    }

    // start lights: a gantry of five that fill red, then go out together
    float gantry = 1.0 - smoothstep(4.2, 5.0, uIntro);
    if (gantry > 0.0) {
        float2 gp = p - float2(0.0, -0.33);
        col = paint(col, hex(16.0, 16.0, 20.0), fill(sdRBox(gp, float2(min(HW * 0.85, 0.2), 0.03), 0.01), aa) * gantry);
        for (int i = 0; i < 5; i++) {
            float fi = float(i);
            float2 c = float2((fi - 2.0) * min(HW * 0.85, 0.2) / 2.6, 0.0);
            float on = step(0.4 + fi * 0.6, uIntro) * step(uIntro, 3.6);
            float d = sdCircle(gp - c, 0.014);
            col = paint(col, on > 0.5 ? hex(255.0, 30.0, 30.0) : hex(50.0, 14.0, 16.0), fill(d, aa) * gantry);
            col += hex(255.0, 40.0, 30.0) * half(glow(d, 45.0) * on * 0.7 * gantry);
        }
    }

    // a chequered flag waving from a marshal's pole on the left
    float2 pole = float2(-HW * 0.78, -0.27);
    col = paint(col, hex(200.0, 200.0, 210.0), fill(sdSeg(p, pole, pole + float2(0.0, 0.17)) - 0.0025, aa));
    float2 fp = p - pole;
    if (fp.x > 0.0 && fp.x < 0.11) {
        float wave = 0.012 * sin(fp.x * 50.0 - uTime * 9.0) * (fp.x / 0.11);
        float fy = fp.y - wave;
        if (fy > 0.0 && fy < 0.07) {
            float ch = mod(floor(fp.x / 0.0183) + floor(fy / 0.0175), 2.0);
            float shade = 0.75 + 0.25 * cos(fp.x * 50.0 - uTime * 9.0);
            col = paint(col, (ch > 0.5 ? hex(240.0, 240.0, 240.0) : hex(20.0, 20.0, 24.0)) * half(shade), 1.0);
        }
    }

    // the car from behind
    float sway = 0.012 * sin(uTime * 0.7) * go;
    float2 cp = (p - float2(sway, 0.36)) / min(1.0, HW / 0.2);
    // heat haze over the engine
    float haze = smoothstep(0.0, -0.12, cp.y) * smoothstep(-0.25, -0.08, cp.y) * exp(-abs(cp.x) * 12.0);
    cp.x += haze * 0.004 * sin(cp.y * 120.0 + uTime * 12.0);
    float2 wl = cp - float2(-0.135, 0.02);
    float2 wr = cp - float2(0.135, 0.02);
    float wheels = min(sdRBox(wl, float2(0.045, 0.06), 0.02), sdRBox(wr, float2(0.045, 0.06), 0.02));
    float body = sdTri(cp, float2(-0.1, 0.07), float2(0.1, 0.07), float2(0.0, -0.11));
    body = smin(body, sdRBox(cp - float2(0.0, 0.04), float2(0.1, 0.035), 0.015), 0.02);
    float airbox = sdRBox(cp - float2(0.0, -0.11), float2(0.018, 0.03), 0.012);
    float wing = min(sdBox(cp - float2(0.0, -0.075), float2(0.13, 0.012)),
                 min(sdBox(cp - float2(-0.125, -0.045), float2(0.007, 0.042)), sdBox(cp - float2(0.125, -0.045), float2(0.007, 0.042))));
    float diffuser = sdBox(cp - float2(0.0, 0.085), float2(0.08, 0.012));
    float car = min(min(min(body, airbox), wing), diffuser);
    // tyres in shadow, the bodywork in the team colour with a floodlit sheen on top
    col = paint(col, hex(8.0, 8.0, 10.0), fill(sdBox(cp - float2(0.0, 0.1), float2(0.2, 0.01)) - 0.01, aa * 3.0) * 0.6);
    col = paint(col, hex(14.0, 14.0, 16.0), fill(wheels, aa));
    float tread = step(0.5, fract((cp.y + dist * 0.3) * 60.0)) * 0.08;
    col += hex(255.0, 255.0, 255.0) * half(fill(wheels + 0.006, aa) * tread);
    half3 livery = hex(196.0, 18.0, 40.0);
    half3 shade = mix(livery, livery * 0.35, half(smoothstep(-0.12, 0.1, cp.y)));
    shade += hex(255.0, 220.0, 220.0) * half(0.35 * smoothstep(0.03, -0.12, cp.y) * exp(-abs(cp.x) * 18.0));
    col = paint(col, shade, fill(car, aa));
    col = paint(col, hex(18.0, 18.0, 22.0), fill(wing, aa));
    col = paint(col, hex(196.0, 18.0, 40.0), fill(sdBox(cp - float2(0.0, -0.083), float2(0.13, 0.003)), aa));
    col = paint(col, hex(235.0, 235.0, 235.0), fill(sdBox(cp - float2(0.0, -0.02), float2(0.006, 0.075)), aa) * fill(body, aa));
    // the rain light, blinking, brighter on the beat
    float blink = step(0.5, fract(uTime * 2.2)) * 0.6 + 0.4 * pulse(6.0);
    float rl = sdBox(cp - float2(0.0, 0.065), float2(0.012, 0.006));
    col = paint(col, hex(255.0, 30.0, 40.0), fill(rl, aa) * (0.4 + blink));
    col += hex(255.0, 30.0, 40.0) * half(glow(rl, 50.0) * blink * 0.8);

    // sparks off the skid plate when a ripple lands
    float4 r = newest();
    if (r.w > 0.0 && r.z < 0.5) {
        for (int i = 0; i < 10; i++) {
            float fi = float(i);
            float a = 3.1416 * (0.15 + 0.7 * hash1(fi + floor(r.y * 50.0)));
            float sp2 = 0.25 + 0.35 * hash1(fi * 3.1);
            float2 o = float2(cos(a) * sp2 * r.z, 0.25 * r.z + 0.6 * r.z * r.z);
            float2 s0 = float2(sway, 0.36 + 0.095) + float2(o.x, o.y * 0.6);
            float d = sdSeg(p, s0, s0 - normalize(o + 0.001) * 0.02);
            col += hex(255.0, 190.0, 90.0) * half(smoothstep(0.003, 0.0, d) * (1.0 - r.z / 0.5));
        }
    }
    col = vignette(col, p, aspect, 1.1);
    return half4(grain(col, fc, 0.035), 1.0);
}
"""
