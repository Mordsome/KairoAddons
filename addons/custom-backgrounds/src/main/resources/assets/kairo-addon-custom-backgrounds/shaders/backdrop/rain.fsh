#version 330
#extension GL_ARB_separate_shader_objects : require

#include <kairo:backdrop.glsl>

// A rainy window over a town at night. Data: x, y, how wiped 0..1 of each place the mouse went over.
// Options: x how much rain, y wiped places, z your colour.

vec3 town(vec2 p, float blur) {
    vec3 color = mix(vec3(0.02, 0.03, 0.06), vec3(0.075, 0.06, 0.09), ramp(0.0, 1.0, p.y));
    float a = aspect();
    // Through clear glass: the houses and their windows.
    float sharp = ramp(0.75, 0.2, blur);
    for (int k = 0; k < 3 && sharp > 0.0; k++) {
        float f = float(k);
        float wide = 13.0 - f * 2.5;
        float x = p.x * wide + f * 0.37;
        float house = floor(x);
        float roof = 0.36 + f * 0.13 + 0.17 * hash(house + f * 40.0);
        if (p.y > roof) {
            vec3 wall = mix(vec3(0.05, 0.055, 0.095), vec3(0.02, 0.02, 0.036), f / 2.0);
            vec2 g = vec2(x * 5.0, p.y * (34.0 - f * 5.0));
            vec2 pane = fract(g);
            float lit = step(0.52, hash(floor(g) + f * 9.0)) * step(0.22, pane.x) * step(pane.x, 0.78) * step(0.25, pane.y) * step(pane.y, 0.75);
            vec3 lamp = mix(mix(vec3(1.0, 0.72, 0.36), vec3(0.55, 0.78, 1.0), step(0.8, hash(floor(g) + 3.0))), Accent.rgb, Options.z * 0.6);
            color = mix(color, wall + lamp * lit * (0.4 + 0.35 * hash(floor(g) + 6.0)), sharp);
        }
    }
    for (int i = 0; i < 34; i++) {
        float n = float(i);
        float far = hash(n + 80.0);
        vec2 at = vec2(hash(n) * (a + 0.2) - 0.1, 0.36 + 0.55 * hash(n + 20.0) * hash(n + 33.0) + far * 0.1);
        at.x += (n < 10.0 ? sin(n * 3.0) * Info.x * 0.008 : 0.0);
        at.x = mod(at.x + 0.1, a + 0.2) - 0.1;
        float r = mix(0.007, 0.042, blur) * (0.6 + 0.8 * far);
        float d = length(p - at);
        float disc = ramp(r, r * mix(0.3, 0.82, blur), d) * mix(1.1, 0.23, blur) + exp(-d / (r * 2.2)) * 0.055;
        vec3 tint = hash(n + 7.0) < 0.55 ? vec3(1.0, 0.68, 0.32) : hash(n + 8.0) < 0.4 ? vec3(1.0, 0.25, 0.22) : vec3(0.42, 0.72, 1.0);
        color += mix(tint, Accent.rgb, Options.z * (0.45 + 0.55 * step(0.3, hash(n + 5.0)))) * disc;
    }
    return color;
}

// Drops: xy how they bend the light, z cover.
vec3 resting(vec2 p, float scale, float seed) {
    vec2 g = p * scale;
    vec2 cell = floor(g);
    float h = hash(cell + seed);
    float life = fract(h * 7.0 + Info.x * 0.045 * (0.5 + h));
    vec2 v = fract(g) - 0.5 - (vec2(hash(cell + seed + 2.0), hash(cell + seed + 4.0)) - 0.5) * 0.55;
    float r = 0.24 * hash(cell + seed + 6.0) * ramp(0.0, 0.12, life) * ramp(1.0, 0.75, life) * step(h, 0.3 + 0.6 * Options.x);
    if (r < 0.02) {
        return vec3(0.0);
    }
    float cover = ramp(r, r * 0.7, length(v));
    return vec3(v * cover, cover);
}

vec3 sliding(vec2 p, float columns, float seed) {
    float x = p.x * columns;
    float column = floor(x);
    float h = hash(column + seed);
    if (h > 0.25 + 0.65 * Options.x) {
        return vec3(0.0);
    }
    float speed = 0.05 + 0.09 * hash(column + seed + 3.0);
    float t = Info.x * speed + h * 9.0;
    // Stops and runs, like a real one.
    float run = floor(t) + ramp(0.0, 1.0, fract(t)) * 0.5 + fract(t) * 0.5;
    float y = fract(run) * 1.5 - 0.2;
    float wander = 0.5 + 0.24 * sin(p.y * 17.0 + h * 40.0) + 0.1 * sin(p.y * 41.0 + h * 9.0);
    vec2 v = vec2((fract(x) - wander) / columns, p.y - y);
    float r = 0.0085 + 0.005 * hash(column + seed + 5.0);
    vec2 q = v * vec2(1.0, v.y < 0.0 ? 0.62 : 1.0);
    float cover = ramp(r, r * 0.72, length(q));
    vec3 drop = vec3(q / r * 0.5 * cover, cover);
    float behind = ramp(0.0, -0.01, v.y) * ramp(-0.42, 0.0, v.y);
    float path = ramp(r * 0.75, r * 0.3, abs(v.x)) * behind;
    float beads = path * ramp(0.35, 0.1, abs(fract(p.y * 55.0 + h * 5.0) - 0.5)) * 0.8;
    drop.xy += vec2(v.x / r, 0.0) * 0.3 * path * (1.0 - cover);
    drop.z = max(drop.z, max(beads, path * 0.55));
    return drop;
}

void main() {
    vec2 p = scene();
    float wiped = 0.0;
    for (int i = 0; i < int(Options.y); i++) {
        float d = length(p - Data[i].xy);
        wiped = max(wiped, ramp(0.062, 0.035, d + (noise(p * 60.0) - 0.5) * 0.008) * Data[i].z);
    }
    vec3 drops = resting(p, 26.0, 1.0);
    drops += resting(p + 3.0, 44.0, 20.0) * 0.8;
    drops *= 1.0 - wiped;
    drops += sliding(p, 13.0, 0.0) + sliding(p + 0.37, 21.0, 50.0);
    float clear = clamp(max(wiped, drops.z), 0.0, 1.0);
    vec3 color = town(p - drops.xy * 0.32, 1.0 - clear * 0.88);
    // Mist on the glass.
    float mist = (0.1 + 0.07 * fbm(p * 3.0)) * (1.0 - clear);
    color = mix(color, mix(vec3(0.4, 0.47, 0.58), Accent.rgb, Options.z * 0.4), mist);
    color += vec3(0.75, 0.85, 1.0) * pow(max(dot(drops.xy, vec2(-0.7, -0.8)), 0.0), 2.0) * 1.3;
    color *= 1.0 - drops.z * 0.12;
    finish(color);
}
