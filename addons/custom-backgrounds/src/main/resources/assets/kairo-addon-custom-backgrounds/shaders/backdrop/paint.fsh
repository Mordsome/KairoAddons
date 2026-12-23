#version 330
#extension GL_ARB_separate_shader_objects : require

#include <kairo:backdrop.glsl>

// Glowing paint behind the mouse. Data: x, y, how fresh 0..1, colour (negative: a new stroke starts here).
// Options: x rainbow, y points, z width.

vec3 ink(float t) {
    vec3 own = mix(Accent.rgb, Accent.gbr, 0.35 + 0.35 * sin(t * 6.0));
    return mix(mix(Accent.rgb, own, 0.45), rainbow(t), Options.x);
}

void main() {
    vec2 p = scene();
    float t = Info.x;
    vec2 q = p + (vec2(fbm(p * 4.0 + t * 0.07), fbm(p * 4.0 - t * 0.06 + 9.0)) - 0.5) * 0.07;
    vec3 color = mix(vec3(0.018, 0.018, 0.034), vec3(0.055, 0.046, 0.085), fbm(p * 2.0 + t * 0.02));
    vec3 sum = vec3(0.0);
    float weight = 0.0;
    float body = 0.0;
    int many = int(Options.y);
    for (int i = 0; i < many - 1; i++) {
        vec4 a = Data[i];
        vec4 b = Data[i + 1];
        float fresh = a.z;
        float d = a.w < 0.0 ? length(q - a.xy) : segment(q, a.xy, b.xy);
        float wide = Options.z * (0.4 + 1.5 * (1.0 - fresh)) * (0.75 + 0.5 * hash(float(i) * 0.7));
        float w = exp(-d * d / (wide * wide)) * fresh * fresh;
        sum += ink(abs(a.w)) * w;
        weight += w;
        body = max(body, w);
    }
    for (int i = 0; i < 12; i++) {
        float age = Clicks[i].z;
        if (age < 0.0 || age > 5.0) {
            continue;
        }
        vec2 v = q - Clicks[i].xy;
        float angle = atan(v.y, v.x);
        float r = 0.085 * (1.0 - exp(-age * 7.0)) * (0.65 + 0.7 * noise(vec2(angle * 2.2 + 20.0, Clicks[i].w * 50.0)));
        float w = ramp(r, r * 0.35, length(v)) * exp(-age * 0.75);
        sum += ink(Clicks[i].w) * w * 1.3;
        weight += w;
        body = max(body, w);
    }
    vec3 paint = sum / max(weight, 0.001);
    float thick = 1.0 - exp(-weight * 1.5);
    float shine = fbm(q * 14.0 + t * 0.05);
    color = mix(color, paint * (0.55 + 0.6 * shine), thick * 0.92);
    color += paint * body * body * 0.3;
    finish(color);
}
