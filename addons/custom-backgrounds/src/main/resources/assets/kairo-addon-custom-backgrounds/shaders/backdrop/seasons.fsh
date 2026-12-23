#version 330
#extension GL_ARB_separate_shader_objects : require

#include <kairo:backdrop.glsl>
#include <kairo-addon-custom-backgrounds:land.glsl>

// One tree through the year. Options: x season 0 spring, 1 summer, 2 autumn, 3 winter; y how much is in the air.

vec3 pick(vec3 a, vec3 b, vec3 c, vec3 d) {
    return Options.x < 0.5 ? a : Options.x < 1.5 ? b : Options.x < 2.5 ? c : d;
}

float limb(vec2 p, vec2 a, vec2 b, float from, float to) {
    vec2 ab = b - a;
    float h = clamp(dot(p - a, ab) / dot(ab, ab), 0.0, 1.0);
    return ramp(0.0015, -0.0015, length(p - a - ab * h) - mix(from, to, h));
}

vec2 up(float angle) {
    return vec2(sin(angle), -cos(angle));
}

// The trunk and three rounds of branches, from its foot.
float tree(vec2 p) {
    if (abs(p.x) > 0.3 || p.y < -0.62 || p.y > 0.03) {
        return 0.0;
    }
    vec2 fork = vec2(0.008, -0.2);
    float wood = limb(p, vec2(0.0, 0.01), fork, 0.023, 0.014);
    for (int i = 0; i < 3; i++) {
        float a = (float(i) - 1.0) * 0.62 + 0.08;
        vec2 one = fork + up(a) * (0.13 + 0.03 * hash(float(i) + 2.0));
        wood = max(wood, limb(p, fork, one, 0.0125, 0.0075));
        for (int j = 0; j < 3; j++) {
            float n = float(i * 3 + j);
            float b = a + (float(j) - 1.0) * 0.55 + (hash(n + 9.0) - 0.5) * 0.3;
            vec2 from = mix(fork, one, j == 1 ? 1.0 : 0.72);
            vec2 two = from + up(b) * (0.09 + 0.045 * hash(n + 4.0));
            wood = max(wood, limb(p, from, two, 0.0068, 0.0034));
            for (int k = 0; k < 3; k++) {
                float c = b + (float(k) - 1.0) * 0.5 + (hash(n * 3.0 + float(k)) - 0.5) * 0.35;
                vec2 at = mix(from, two, k == 1 ? 1.0 : 0.6);
                wood = max(wood, limb(p, at, at + up(c) * (0.045 + 0.03 * hash(n + float(k) * 7.0)), 0.0032, 0.0011));
            }
        }
    }
    return wood;
}

vec3 air(vec2 p, vec3 color, float size, float seed) {
    float id;
    vec2 q = breeze(p, 0.09);
    if (Options.x > 2.5) {
        float s = falling(q, 9.0 * size, 0.075, 0.5, 0.1, 0.5 * Options.y, vec2(1.0), seed, id);
        return mix(color, vec3(0.95, 0.98, 1.0), s * 0.72);
    }
    if (Options.x > 0.5 && Options.x < 1.5) {
        // Dandelion seeds and dust in the sun.
        q.y = 1.0 - q.y;
        float s = falling(q, 8.0 * size, 0.018, 1.0, 0.055, 0.32 * Options.y, vec2(1.0), seed, id);
        return color + vec3(1.0, 0.95, 0.7) * s * 0.55;
    }
    float s = falling(q + vec2(Info.x * 0.02, 0.0), 8.0 * size, 0.055, 1.0, 0.13, 0.34 * Options.y, vec2(1.0, 1.9), seed, id);
    vec3 petal = Options.x < 0.5 ? mix(vec3(1.0, 0.72, 0.82), vec3(1.0, 0.9, 0.94), fract(id * 91.0))
        : mix(vec3(0.86, 0.3, 0.1), vec3(0.98, 0.72, 0.2), fract(id * 91.0));
    return mix(color, petal, s * 0.92);
}

void main() {
    vec2 p = scene();
    float a = aspect();
    vec2 look = (Mouse.xy - vec2(a * 0.5, 0.5)) * 0.016 * Info.w;
    vec3 top = pick(vec3(0.38, 0.6, 0.86), vec3(0.14, 0.46, 0.82), vec3(0.42, 0.44, 0.62), vec3(0.36, 0.46, 0.6));
    vec3 low = pick(vec3(0.93, 0.83, 0.88), vec3(0.72, 0.89, 0.95), vec3(0.98, 0.76, 0.5), vec3(0.8, 0.85, 0.91));
    vec3 color = mix(top, low, ramp(0.0, 0.62, p.y)) * 0.92;
    vec2 sun = vec2(a * 0.24, 0.2) - look * 0.3;
    float sd = length(p - sun);
    vec3 warm = pick(vec3(1.0, 0.95, 0.88), vec3(1.0, 0.95, 0.75), vec3(1.0, 0.82, 0.55), vec3(0.96, 0.97, 1.0));
    color = mix(color, warm, ramp(0.05, 0.045, sd) * (Options.x > 2.5 ? 0.55 : 0.95));
    color += warm * exp(-sd * 5.0) * 0.2;
    float cloud = fbm(vec2(p.x * 1.6 - Info.x * 0.006, p.y * 5.0) + Options.x * 7.0);
    color = mix(color, vec3(1.0), ramp(pick(vec3(0.52), vec3(0.6), vec3(0.5), vec3(0.36)).x, 0.85, cloud) * ramp(0.6, 0.3, p.y) * 0.65);

    vec3 far = pick(vec3(0.6, 0.74, 0.66), vec3(0.42, 0.66, 0.5), vec3(0.76, 0.54, 0.36), vec3(0.78, 0.84, 0.91));
    vec3 near = pick(vec3(0.4, 0.62, 0.3), vec3(0.25, 0.52, 0.2), vec3(0.62, 0.42, 0.18), vec3(0.9, 0.94, 0.98));
    for (int i = 0; i < 4; i++) {
        float f = float(i);
        vec2 q = p + look * (0.4 + f * 0.8);
        float line = ridge(q.x, 0.58 + f * 0.075, 0.15 - f * 0.025, f * 8.0 + 3.0);
        vec3 ground = mix(mix(far, low, 0.45), near, f / 3.0) * (0.88 + 0.2 * noise(q * vec2(7.0, 40.0) + f));
        float firsHere = i == 1 || i == 2 ? firs(q, line + 0.01, 0.05 + f * 0.02, f * 4.0) : 0.0;
        vec3 fir = mix(pick(vec3(0.2, 0.42, 0.3), vec3(0.12, 0.36, 0.22), vec3(0.45, 0.3, 0.16), vec3(0.42, 0.53, 0.6)), low, 0.35 - f * 0.1);
        color = mix(color, fir, firsHere);
        color = mix(color, ground, hill(q, line));
    }
    color = air(p + 0.3, color, 2.2, 1.0);

    // The tree on the right.
    vec2 q = p + look * 3.0;
    vec2 foot = vec2(a * 0.73, 0.88);
    vec2 w = q;
    w.x += sin(Info.x * 0.5) * 0.004 * ramp(0.88, 0.3, q.y);
    vec3 bark = pick(vec3(0.32, 0.22, 0.19), vec3(0.3, 0.21, 0.14), vec3(0.28, 0.18, 0.12), vec3(0.25, 0.21, 0.2));
    float wood = tree(w - foot);
    float shade = exp(-pow((q.x - foot.x) * 6.5, 2.0) - pow((q.y - foot.y - 0.005) * 32.0, 2.0));
    color *= 1.0 - shade * 0.32;
    color = mix(color, bark * (0.75 + 0.5 * noise(w * vec2(160.0, 30.0))), wood);
    if (Options.x > 2.5) {
        // Snow along the top of every branch.
        float cap = max(tree(w - foot + vec2(0.0, 0.0045)) - wood, 0.0) * ramp(0.02, -0.12, w.y - foot.y);
        color = mix(color, vec3(0.97, 0.985, 1.0), cap);
    } else {
        // The crown: many round tufts, lit from the sun's side.
        vec2 c = w - foot - vec2(0.005, -0.42);
        float cover = 0.0;
        float light = 0.0;
        for (int i = 0; i < 20; i++) {
            float n = float(i) + 1.0;
            float ang = n * 2.399;
            float r = sqrt(n / 20.0);
            vec2 at = vec2(cos(ang) * 0.19, sin(ang) * 0.125) * r;
            vec2 v = c - at;
            float size = 0.062 + 0.026 * hash(n);
            float d = length(v) + (noise(w * 75.0 + n) - 0.5) * 0.03;
            float s = ramp(size, size - 0.004, d);
            if (s > 0.0) {
                float l = 0.5 - dot(v / size, vec2(0.42, 0.58)) * 0.55 - at.y * 1.6;
                light = mix(light, l, s);
                cover = max(cover, s);
            }
        }
        float leaf = noise(w * 120.0);
        vec3 dark = pick(vec3(0.8, 0.42, 0.56), vec3(0.09, 0.3, 0.1), vec3(0.62, 0.2, 0.07), vec3(1.0));
        vec3 bright = pick(vec3(1.0, 0.83, 0.89), vec3(0.45, 0.72, 0.25), vec3(0.98, 0.66, 0.2), vec3(1.0));
        color = mix(color, mix(dark, bright, clamp(light + (leaf - 0.5) * 0.45, 0.0, 1.0)), cover);
    }
    // What has fallen lies in the grass.
    float lying = noise(q * vec2(150.0, 260.0));
    float round_ = exp(-pow((q.x - foot.x) * 3.0, 2.0)) * ramp(0.86, 0.91, q.y);
    vec3 fallen = pick(vec3(1.0, 0.8, 0.88), near, mix(vec3(0.85, 0.32, 0.1), vec3(0.98, 0.72, 0.2), noise(q * 90.0)), vec3(1.0));
    color = mix(color, fallen, ramp(0.62, 0.72, lying) * round_ * 0.8);
    color = air(p, color, 1.35, 5.0);
    color = air(p + 0.7, color, 0.8, 9.0);
    // Never brighter than white text can stand.
    finish(color * 0.74);
}
