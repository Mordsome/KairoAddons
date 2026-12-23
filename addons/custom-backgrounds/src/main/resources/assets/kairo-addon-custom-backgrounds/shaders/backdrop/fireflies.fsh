#version 330
#extension GL_ARB_separate_shader_objects : require

#include <kairo:backdrop.glsl>
#include <kairo-addon-custom-backgrounds:land.glsl>

// A clearing at night. Data: x, y, glow, size of each firefly. Options: x your colour, y how many.

void main() {
    vec2 p = scene();
    float a = aspect();
    vec2 look = (Mouse.xy - vec2(a * 0.5, 0.5)) * 0.02 * Info.w;
    vec3 color = mix(vec3(0.012, 0.03, 0.06), vec3(0.03, 0.12, 0.13), ramp(0.0, 0.8, p.y));
    color += stars(p, 34.0, 0.14, Info.x) * ramp(0.6, 0.1, p.y) * 0.8;
    vec2 moon = vec2(a * 0.76, 0.2) - look * 0.3;
    float md = length(p - moon);
    vec3 moonlight = vec3(0.86, 0.93, 0.88);
    float face = ramp(0.056, 0.053, md);
    color = mix(color, moonlight * (0.72 + 0.28 * fbm((p - moon) * 22.0 + 3.0)), face);
    color += moonlight * (exp(-md * 7.0) * 0.16 + exp(-md * 2.2) * 0.07) * (1.0 - face);

    float mist = fbm(vec2(p.x * 1.6 + Info.x * 0.012, p.y * 5.0));
    for (int i = 0; i < 4; i++) {
        float f = float(i);
        vec2 q = p + look * (0.6 + f * 0.9);
        float line = ridge(q.x, 0.56 + f * 0.095, 0.1, f * 11.0 + 2.0);
        float land = max(hill(q, line), firs(q, line + 0.012, 0.13 + f * 0.075, f * 5.0 + 1.0));
        vec3 tone = mix(vec3(0.028, 0.105, 0.11), vec3(0.004, 0.014, 0.018), f / 3.0);
        color = mix(color, tone, land);
        color += vec3(0.05, 0.13, 0.13) * mist * exp(-abs(p.y - 0.62 - f * 0.09) * 13.0) * (0.42 - f * 0.1);
    }

    // Grass along the bottom, bending a little from the mouse.
    vec2 g = p + look * 4.0;
    g.x += (g.y - 1.0) * (0.12 * sin(Info.x * 0.7 + g.x * 3.0) + 0.6 * exp(-pow(length(p - Mouse.xy) * 5.0, 2.0)) * sign(p.x - Mouse.x) * Info.w);
    float blade = floor(g.x * 130.0);
    float tip = 0.9 + 0.075 * hash(blade) + 0.03 * noise(vec2(g.x * 3.0, 1.0));
    float within = abs(fract(g.x * 130.0) - 0.5);
    color = mix(color, vec3(0.002, 0.012, 0.012), ramp(0.0, 0.01, p.y - tip - within * 0.05));

    vec3 glow = mix(vec3(0.82, 1.0, 0.32), mix(Accent.rgb, vec3(1.0), 0.15), Options.x);
    int many = int(Options.y);
    for (int i = 0; i < many; i++) {
        vec4 fly = Data[i];
        float d = length(p - fly.xy);
        color += glow * fly.z * (exp(-d * d / (fly.w * fly.w * 0.000009)) * 1.1 + exp(-d / (fly.w * 0.011)) * 0.36);
    }
    finish(color);
}
