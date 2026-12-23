#version 330
#extension GL_ARB_separate_shader_objects : require

#include <kairo:backdrop.glsl>

// Stars that join up near the mouse. Data 0-63: x, y, brightness, 1 = yours; 64-95: lines from xy to zw.
// Options: x your colour, y stars, z lines, w how far from the mouse lines show.

void main() {
    vec2 p = scene();
    float a = aspect();
    vec3 color = mix(vec3(0.012, 0.016, 0.05), vec3(0.035, 0.03, 0.085), p.y);
    vec3 tint = mix(vec3(0.45, 0.6, 1.0), Accent.rgb, Options.x);
    vec2 look = (Mouse.xy - vec2(a * 0.5, 0.5)) * Info.w;
    // The Milky Way, slanting across.
    vec2 m = turn(p - vec2(a * 0.5, 0.45), -0.5) - look * 0.01;
    float band = exp(-m.y * m.y * 14.0);
    float dust = fbm(m * vec2(2.6, 5.0) + 3.0);
    color += band * mix(tint, vec3(0.95, 0.75, 0.85), noise(m * 3.0)) * dust * dust * 0.42;
    color *= 1.0 - band * ramp(0.5, 0.8, fbm(m * 4.5 + 11.0)) * 0.55;
    color += stars(p - look * 0.008, 60.0, 0.16 + band * 0.25, Info.x) * 0.45;
    color += stars(p - look * 0.016 + 5.0, 28.0, 0.1, Info.x) * 0.6;

    float near = exp(-pow(length(p - Mouse.xy) / max(Options.w, 0.01), 2.0) * 1.6) * Info.w;
    color += tint * near * 0.045;
    for (int i = 0; i < int(Options.z); i++) {
        vec4 l = Data[64 + i];
        float d = segment(p, l.xy, l.zw);
        float fade = exp(-pow(length(p - Mouse.xy) / Options.w, 2.0) * 1.4);
        fade = Info.w > 0.5 ? fade : 0.5;
        color += mix(tint, vec3(1.0), 0.35) * (ramp(0.0016, 0.0003, d) * 0.75 + exp(-d * 260.0) * 0.22) * fade;
    }
    for (int i = 0; i < int(Options.y); i++) {
        vec4 s = Data[i];
        vec2 q = p - s.xy;
        float d = length(q);
        float twinkle = 0.82 + 0.18 * sin(Info.x * 1.7 + float(i) * 2.4);
        float cross_ = exp(-abs(q.x) * 900.0 - abs(q.y) * 90.0) + exp(-abs(q.y) * 900.0 - abs(q.x) * 90.0);
        vec3 own = mix(vec3(0.85, 0.92, 1.0), mix(tint, vec3(1.0), 0.3), max(s.w, Options.x * 0.5));
        color += own * s.z * twinkle * (exp(-d * d * 160000.0) * 1.5 + exp(-d * 95.0) * 0.32 + cross_ * 0.3);
    }
    finish(color);
}
