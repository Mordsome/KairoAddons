#version 330
#extension GL_ARB_separate_shader_objects : require

#include <kairo:backdrop.glsl>

// Fireworks over a town by the water. Data 0-9: x, y of the burst, seconds since it (negative: still rising), colour.
// Options: x your colour.

vec3 burst(vec2 p, vec4 b, float n) {
    vec3 tint = mix(rainbow(b.w), mix(Accent.rgb, vec3(1.0), 0.25 * hash(n)), Options.x);
    if (b.z < 0.0) {
        // Climbing from the ground.
        float up = 1.0 + b.z / 0.75;
        vec2 at = vec2(b.x + sin(up * 9.0) * 0.003, mix(0.8, b.y, 1.0 - (1.0 - up) * (1.0 - up)));
        vec2 q = p - at;
        return vec3(1.0, 0.8, 0.5) * (exp(-dot(q, q) * 90000.0) + exp(-abs(q.x) * 700.0) * ramp(0.0, 0.004, q.y) * exp(-q.y * 32.0) * 0.45);
    }
    float age = b.z;
    vec2 q = p - b.xy - vec2(0.0, 0.035 * age * age);
    float d = length(q);
    float reach = 0.27 * (1.0 - exp(-age * 2.3)) * (0.75 + 0.5 * fract(b.w * 7.0));
    float life = exp(-age * 1.25) * ramp(3.2, 1.8, age);
    vec3 sum = tint * exp(-d * 9.0) * exp(-age * 5.0) * (Pictures.w > 0.5 ? 0.12 : 0.55);
    if (d > reach * 1.3 + 0.02) {
        return sum;
    }
    for (int k = 0; k < 3; k++) {
        float ring = float(k);
        float count = 30.0 - ring * 7.0;
        float turned = (atan(q.y, q.x) / (2.0 * PI) + 0.5 + ring * 0.013) * count;
        float cell = floor(turned);
        float h = hash(cell + ring * 60.0 + b.w * 300.0);
        float r = reach * (1.0 - ring * 0.27) * (0.86 + 0.2 * h);
        float across = (fract(turned) - 0.5 - (h - 0.5) * 0.35) * 2.0 * PI / count * d;
        float along = d - r;
        float head = exp(-(across * across + along * along) * 52000.0);
        float tail = exp(-across * across * 120000.0) * ramp(-0.075 * exp(-age * 0.7), 0.0, along) * step(along, 0.0);
        float twinkle = age > 1.0 ? 0.55 + 0.45 * sin(age * 38.0 + h * 60.0) : 1.0;
        sum += (mix(tint, vec3(1.0), 0.55 * exp(-age * 2.0)) * head * 2.4 + tint * tail * 1.1) * life * twinkle;
    }
    return sum;
}

vec3 sky(vec2 p) {
    vec3 color = mix(vec3(0.01, 0.014, 0.045), vec3(0.085, 0.05, 0.12), ramp(0.1, 0.8, p.y));
    color += stars(p, 42.0, 0.13, Info.x) * ramp(0.7, 0.2, p.y) * 0.55;
    for (int i = 0; i < 10; i++) {
        if (Data[i].x != 0.0) {
            color += burst(p, Data[i], float(i));
        }
    }
    // The town.
    for (int k = 0; k < 2; k++) {
        float f = float(k);
        float wide = 24.0 - f * 7.0;
        float at = floor(p.x * wide + f * 0.4);
        float roof = 0.8 - (0.035 + 0.1 * hash(at + f * 31.0)) * (1.0 - f * 0.35);
        if (p.y > roof) {
            color = mix(vec3(0.03, 0.028, 0.06), vec3(0.012, 0.012, 0.028), f);
            vec2 w = vec2(p.x * wide + f * 0.4, p.y * 95.0);
            vec2 id = floor(vec2(w.x * 5.0, w.y));
            vec2 in_ = fract(vec2(w.x * 5.0, w.y));
            float on = step(0.72, hash(id + f * 9.0)) * step(0.25, in_.x) * step(in_.x, 0.75) * step(0.3, in_.y) * step(in_.y, 0.8);
            color += vec3(1.0, 0.76, 0.42) * on * (0.3 + 0.3 * hash(id + 5.0));
        }
    }
    return color;
}

void main() {
    vec2 p = scene();
    const float shore = 0.8;
    if (p.y < shore) {
        finish(sky(p));
        return;
    }
    float down = p.y - shore;
    float wave = (noise(vec2(p.x * 9.0, p.y * 120.0 - Info.x * 1.1)) - 0.5) * (0.006 + down * 0.09);
    vec3 color = sky(vec2(p.x + wave, shore - down * 1.7 - 0.001)) * vec3(0.5, 0.55, 0.68) * (0.9 - down * 1.5);
    finish(color + vec3(0.006, 0.01, 0.025));
}
