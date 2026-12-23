#version 330
#extension GL_ARB_separate_shader_objects : require

#include <kairo:backdrop.glsl>
#include <kairo-addon-custom-backgrounds:land.glsl>

// Northern lights over snowy mountains and a still lake. Options: x your colour, y strength.

vec3 lights(vec2 p) {
    float t = Info.x * 0.05;
    float a = aspect();
    vec3 low = mix(vec3(0.12, 0.95, 0.5), Accent.rgb, Options.x);
    vec3 high = mix(vec3(0.5, 0.2, 0.9), mix(Accent.brg, Accent.rgb, 0.4), Options.x);
    vec3 sum = vec3(0.0);
    for (int i = 0; i < 4; i++) {
        float f = float(i);
        float pull = exp(-pow((p.x - Mouse.x) * 2.6, 2.0)) * (Mouse.y - 0.35) * 0.16 * Info.w;
        float x = p.x * (0.8 + f * 0.13) + f * 3.1;
        float fold = noise(vec2(x * 1.7 + t * (1.0 + f * 0.3), t * 1.3 + f * 5.0));
        float line = 0.4 - f * 0.05 + (fold - 0.5) * 0.3 + sin(x * 3.0 + t * 2.0) * 0.03 + pull;
        float up = line - p.y;
        float rays = 0.45 + 0.55 * noise(vec2(x * 34.0 + fold * 16.0, t * 5.0 + f)) * (0.6 + 0.4 * noise(vec2(x * 90.0 + fold * 30.0, t * 7.0)));
        float curtain = ramp(-0.012, 0.022, up) * exp(-max(up, 0.0) * (5.2 + f));
        float where = ramp(0.22, 0.66, noise(vec2(x * 1.1 - t * 0.8, f * 9.0 + t * 0.4)));
        sum += mix(low, high, ramp(0.02, 0.34, up)) * curtain * rays * where * (0.85 - f * 0.12);
        sum += low * exp(-abs(up) * 60.0) * where * rays * 0.2;
    }
    return sum * Options.y;
}

vec3 sky(vec2 p) {
    vec3 color = mix(vec3(0.008, 0.02, 0.06), vec3(0.03, 0.09, 0.15), ramp(0.0, 0.68, p.y));
    color += stars(p, 46.0, 0.2, Info.x) * 0.75 + stars(p + 9.0, 22.0, 0.08, Info.x);
    return color + lights(p);
}

vec3 land(vec2 p) {
    vec3 color = sky(p);
    vec3 glow = mix(vec3(0.12, 0.95, 0.5), Accent.rgb, Options.x) * 0.055 * Options.y;
    for (int i = 0; i < 3; i++) {
        float f = float(i);
        float seed = f * 9.0 + 4.0;
        float line = 0.56 + f * 0.055 - (fbm(vec2(p.x * (1.7 + f * 0.6) + seed, seed)) - 0.42) * (0.5 - f * 0.13);
        if (p.y > line) {
            float down = p.y - line;
            float slope = fbm(vec2(p.x * 9.0 + down * 7.0 + seed, p.y * 9.0 - p.x * 4.0));
            float snow = ramp(0.16, 0.0, down - (slope - 0.45) * 0.32);
            vec3 rock = mix(vec3(0.03, 0.05, 0.085), vec3(0.014, 0.024, 0.044), f / 2.0);
            color = mix(rock, vec3(0.3, 0.42, 0.55) * (0.32 + 0.6 * slope) * (1.0 - f * 0.22), snow * (0.85 - f * 0.12));
            color += glow * (0.4 + snow);
        }
    }
    float shore = ridge(p.x, 0.735, 0.03, 3.0);
    float trees = max(hill(p, shore), firs(p, shore + 0.01, 0.085, 6.0));
    return mix(color, vec3(0.006, 0.013, 0.022), trees);
}

void main() {
    vec2 p = scene();
    const float water = 0.755;
    if (p.y < water) {
        finish(land(p));
        return;
    }
    float down = p.y - water;
    p.x += (noise(vec2(p.x * 7.0, p.y * 90.0 - Info.x * 0.7)) - 0.5) * (0.004 + down * 0.07);
    for (int i = 0; i < 12; i++) {
        float age = Clicks[i].z;
        if (age >= 0.0 && age < 4.0 && Clicks[i].y > water) {
            vec2 v = (p - Clicks[i].xy) * vec2(1.0, 3.2);
            float off = length(v) - age * 0.16;
            p.x += sin(off * 90.0) * exp(-off * off * 260.0) * exp(-age) * 0.016;
        }
    }
    vec3 color = land(vec2(p.x, water - down * 1.75 - 0.001)) * vec3(0.52, 0.62, 0.72) * (1.0 - down * 1.4);
    finish(color + vec3(0.004, 0.012, 0.02));
}
