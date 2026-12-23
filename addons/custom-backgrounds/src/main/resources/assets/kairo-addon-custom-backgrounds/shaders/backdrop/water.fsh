#version 330
#extension GL_ARB_separate_shader_objects : require

#include <kairo:backdrop.glsl>

// A shallow pool from above: ripples run from the mouse and splash where you click. Options: x your colour, y strength.

float height(vec2 p) {
    float t = Info.x;
    float h = (noise(p * 5.0 + vec2(t * 0.25, t * 0.18)) + noise(p * 8.0 - vec2(t * 0.2, t * 0.31)) * 0.5) * 0.0065;
    for (int i = 0; i < 12; i++) {
        float age = Clicks[i].z;
        if (age < 0.0 || age > 6.0) {
            continue;
        }
        float d = length(p - Clicks[i].xy);
        float off = d - age * 0.3;
        h += sin(off * 75.0) * exp(-off * off * 130.0) * exp(-age * 0.75) * 0.013 * Options.y;
        h -= exp(-d * d * 500.0) * exp(-age * 7.0) * 0.03 * Options.y;
    }
    for (int i = 0; i < 24; i++) {
        float age = Trail[i].z;
        if (age < 0.0 || age > 2.5) {
            continue;
        }
        float off = length(p - Trail[i].xy) - age * 0.16;
        h += sin(off * 110.0) * exp(-off * off * 480.0) * exp(-age * 1.9) * 0.0032 * Options.y;
    }
    return h;
}

float caustic(vec2 p) {
    // The net of light on the floor: the edges between slowly wandering cells.
    float t = Info.x * 0.45;
    p = p * 6.5 + (vec2(noise(p * 4.0 + t * 0.3), noise(p * 4.0 - t * 0.25 + 9.0)) - 0.5) * 1.1;
    float light = 0.0;
    for (int k = 0; k < 2; k++) {
        vec2 cell = floor(p);
        vec2 f = fract(p);
        float first = 9.0;
        float second = 9.0;
        for (int y = -1; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                vec2 o = vec2(float(x), float(y));
                vec2 h = vec2(hash(cell + o + float(k) * 17.0), hash(cell + o + 31.0 + float(k) * 17.0));
                float d = length(o + 0.5 + 0.42 * sin(t * (0.7 + 0.6 * h.x) + 6.28 * h) - f);
                if (d < first) {
                    second = first;
                    first = d;
                } else {
                    second = min(second, d);
                }
            }
        }
        light += pow(1.0 - clamp((second - first) * 1.15, 0.0, 1.0), 7.0) * (k == 0 ? 0.75 : 0.4);
        p = turn(p, 0.7) * 1.63 + 5.0;
    }
    return light;
}

void main() {
    vec2 p = scene();
    float e = 0.0025;
    float h = height(p);
    vec2 slope = vec2(height(p + vec2(e, 0.0)) - h, height(p + vec2(0.0, e)) - h) / e;
    vec2 q = p + slope * 0.07;

    vec3 deep = mix(vec3(0.0, 0.13, 0.24), Accent.rgb * 0.16, Options.x);
    vec3 shallow = mix(vec3(0.02, 0.42, 0.52), Accent.rgb * 0.5, Options.x);
    vec3 light = mix(vec3(0.62, 0.95, 0.95), mix(Accent.rgb, vec3(1.0), 0.45), Options.x);
    float depth = fbm(q * 1.6 + 4.0);
    vec3 color = mix(shallow, deep, ramp(0.25, 0.75, depth + (p.y - 0.5) * 0.25));
    color *= 0.9 + 0.2 * fbm(q * 24.0) * (1.0 - depth);
    color += light * caustic(q) * (0.5 - depth * 0.35);

    vec3 normal = normalize(vec3(-slope * 1.6, 1.0));
    vec3 sun = normalize(vec3(-0.45, -0.6, 0.75));
    color += light * pow(max(dot(normal, sun), 0.0), 40.0) * 0.45 * ramp(0.02, 0.2, length(slope));
    color += light * dot(slope, vec2(-0.5, -0.8)) * 0.22;
    vec2 c = (p - vec2(aspect() * 0.5, 0.5)) / vec2(aspect(), 1.0);
    finish(color * (1.0 - dot(c, c) * 0.7));
}
