#version 330
#extension GL_ARB_separate_shader_objects : require

#include <kairo:backdrop.glsl>

// Waves and bars that move with the song. Data 0-7: 32 levels, smoothed; Data 8: x bass, y middle, z treble, w time of
// its own. Options: x rainbow.

float level(float at) {
    float i = clamp(at, 0.0, 1.0) * 31.0;
    int low = int(floor(i));
    int high = min(low + 1, 31);
    float f = fract(i);
    f = f * f * (3.0 - 2.0 * f);
    return mix(Data[low / 4][low % 4], Data[high / 4][high % 4], f);
}

vec3 tone(float t) {
    return mix(mix(Accent.rgb, mix(Accent.gbr, Accent.brg, 0.3), 0.55 * t), rainbow(0.55 + t * 0.6), Options.x);
}

void main() {
    vec2 p = scene();
    float a = aspect();
    float x = p.x / a;
    float t = Data[8].w;
    vec3 color = mix(vec3(0.012, 0.012, 0.026), tone(0.3) * 0.075, ramp(0.1, 0.9, p.y));
    vec2 v = p - vec2(a * 0.5, 0.5);
    color += tone(x) * exp(-dot(v, v) * (5.0 - Data[8].x * 2.4)) * (0.06 + 0.16 * Data[8].x);

    // Bars along the bottom, low notes in the middle.
    float bars = 72.0;
    float at = floor(x * bars);
    float inBar = abs(fract(x * bars) - 0.5);
    float note = abs((at + 0.5) / bars - 0.5) * 2.0;
    float tall = 0.012 + level(note * 0.92) * 0.3;
    float up = 1.0 - p.y;
    float bar = ramp(0.36, 0.3, inBar) * ramp(tall + 0.002, tall, up);
    color = mix(color, tone(note) * (0.35 + 0.65 * up / tall), bar * 0.62);
    color += tone(note) * exp(-max(up - tall, 0.0) * 26.0) * 0.05;

    float ends = sin(x * PI);
    for (int i = 0; i < 6; i++) {
        float f = float(i);
        float loud = i < 2 ? Data[8].x : i < 4 ? Data[8].y : Data[8].z;
        float wave = sin(x * (4.0 + f * 1.7) + t * (0.6 + f * 0.13) + f * 1.3) * 0.6 + sin(x * (9.0 + f * 2.3) - t * (0.8 + f * 0.1)) * 0.4;
        float detail = (level(abs(fract(x * 1.5 + f * 0.17) - 0.5) * 2.0) - 0.25) * 0.11 * sin(x * 60.0 + t * 2.0 + f);
        float y = 0.46 + (wave * (0.035 + 0.16 * loud) + detail * loud) * ends + (f - 2.5) * 0.012;
        float d = abs(p.y - y);
        vec3 c = tone(f / 5.0);
        color += c * (ramp(0.0028, 0.0006, d) * 0.62 + exp(-d * 48.0) * (0.09 + 0.2 * loud));
    }
    // Your clicks send a ring through it.
    for (int i = 0; i < 12; i++) {
        float age = Clicks[i].z;
        if (age >= 0.0 && age < 2.5) {
            float off = length(p - Clicks[i].xy) - age * 0.55;
            color += tone(Clicks[i].w) * exp(-off * off * 5200.0) * exp(-age * 2.0) * 0.55;
        }
    }
    finish(color);
}
