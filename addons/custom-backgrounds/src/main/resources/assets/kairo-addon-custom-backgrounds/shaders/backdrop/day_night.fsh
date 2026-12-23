#version 330
#extension GL_ARB_separate_shader_objects : require

#include <kairo:backdrop.glsl>
#include <kairo-addon-custom-backgrounds:land.glsl>

// A valley through the day. Options: x the hour 0..24.

vec3 sky(float y, float day, float dusk) {
    vec3 night = mix(vec3(0.01, 0.018, 0.055), vec3(0.045, 0.07, 0.15), y);
    vec3 noon = mix(vec3(0.12, 0.36, 0.72), vec3(0.55, 0.77, 0.92), y);
    vec3 red = mix(vec3(0.17, 0.15, 0.38), vec3(0.98, 0.5, 0.26), y * y);
    return mix(mix(night, noon, day), red, dusk);
}

void main() {
    vec2 p = scene();
    float a = aspect();
    float hour = Options.x;
    vec2 look = (Mouse.xy - vec2(a * 0.5, 0.5)) * 0.018 * Info.w;
    float turnBy = (hour - 12.0) / 24.0 * 2.0 * PI;
    float high = cos(turnBy);              // the sun's height: 1 at noon, -1 at midnight
    float day = ramp(-0.12, 0.32, high);
    float dusk = exp(-pow((high - 0.02) * 5.2, 2.0)) * 0.85;
    float dark = 1.0 - day;
    const float horizon = 0.62;
    vec3 color = sky(clamp(p.y / horizon, 0.0, 1.0), day, dusk);
    color += stars(p - look * 0.2, 44.0, 0.2, Info.x) * dark * (1.0 - dusk * 0.8) * ramp(0.62, 0.2, p.y);

    vec2 middle = vec2(a * 0.5, horizon + 0.02);
    vec2 sun = middle + vec2(sin(turnBy) * a * 0.42, -high * 0.5) - look * 0.3;
    vec2 moon = middle - vec2(sin(turnBy) * a * 0.42, -high * 0.5) - look * 0.3;
    float sd = length(p - sun);
    vec3 warm = mix(vec3(1.0, 0.95, 0.8), vec3(1.0, 0.55, 0.25), dusk);
    color += warm * (ramp(0.042, 0.039, sd) * 0.9 + exp(-sd * 8.0) * 0.42 + exp(-sd * 2.4) * 0.2 * (day + dusk));
    float moonAt = length(p - moon);
    float bite = ramp(0.036, 0.034, length(p - moon - vec2(0.016, -0.008)));
    color += vec3(0.85, 0.9, 1.0) * (ramp(0.036, 0.034, moonAt) * (1.0 - bite * 0.92) * 0.85 + exp(-moonAt * 11.0) * 0.13) * dark;

    float cloud = fbm(vec2(p.x * 1.7 - Info.x * 0.008, p.y * 5.2) + 2.0);
    float cover = ramp(0.5, 0.78, cloud) * ramp(0.6, 0.35, p.y);
    vec3 white = mix(mix(vec3(0.08, 0.1, 0.18), vec3(0.97, 0.98, 1.0), day), vec3(1.0, 0.6, 0.48), dusk);
    color = mix(color, white, cover * 0.6);

    vec3 light = mix(mix(vec3(0.075, 0.1, 0.19), vec3(1.0, 1.0, 0.96), day), vec3(0.85, 0.5, 0.4), dusk * 0.7);
    vec3 haze = sky(1.0, day, dusk);
    for (int i = 0; i < 5; i++) {
        float f = float(i);
        vec2 q = p + look * (0.4 + f * 0.7);
        float line = ridge(q.x, 0.55 + f * 0.085, 0.2 - f * 0.025, f * 7.0 + 1.0);
        float land = hill(q, line);
        if (f >= 2.0) {
            land = max(land, firs(q, line + 0.01, 0.045 + (f - 2.0) * 0.05, f * 3.0));
        }
        vec3 green = mix(vec3(0.34, 0.52, 0.44), vec3(0.09, 0.2, 0.1), f / 4.0);
        green *= 0.85 + 0.3 * noise(q * vec2(6.0, 26.0) + f * 9.0);
        color = mix(color, mix(green * light, haze, 0.62 - f * 0.15), land);
        if (i == 3) {
            // A cottage: its windows light up in the evening, smoke from the chimney.
            vec2 h = q - vec2(a * 0.27, ridge(a * 0.27, 0.805, 0.125, 22.0) - 0.004);
            float wall = step(abs(h.x), 0.03) * step(-0.033, h.y) * step(h.y, 0.02);
            float roof = step(abs(h.x), 0.038 * (h.y + 0.064) / 0.031) * step(-0.064, h.y) * step(h.y, -0.033);
            float chimney = step(abs(h.x - 0.018), 0.004) * step(-0.07, h.y) * step(h.y, -0.04);
            color = mix(color, vec3(0.62, 0.5, 0.38) * light, wall);
            color = mix(color, vec3(0.42, 0.17, 0.13) * light, max(roof, chimney));
            vec2 w = vec2(abs(h.x) - 0.014, h.y + 0.012);
            float pane = step(abs(w.x), 0.006) * step(abs(w.y), 0.007);
            float lamp = ramp(0.45, 0.1, day);
            color = mix(color, mix(vec3(0.2, 0.26, 0.32) * light, vec3(1.0, 0.78, 0.38), lamp), pane);
            color += vec3(1.0, 0.6, 0.25) * exp(-length(h) * 26.0) * lamp * 0.3;
            float rise = -h.y - 0.07;
            float sway = sin(rise * 30.0 - Info.x * 0.6) * rise * 0.16 + rise * 0.3;
            float smoke = ramp(0.004 + rise * 0.12, 0.0, abs(h.x - 0.018 - sway)) * step(0.0, rise) * ramp(0.17, 0.0, rise);
            color = mix(color, vec3(0.8) * light, smoke * 0.32 * (0.5 + noise(vec2(h.x * 60.0, rise * 40.0 - Info.x))));
        }
    }
    finish(color);
}
