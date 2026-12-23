#version 330
#extension GL_ARB_separate_shader_objects : require

#include <kairo:backdrop.glsl>

// Soft blobs of wax. Data: x, y, size of each, w how warm. Options: x blobs, y your colour, z second look (dark).

void main() {
    vec2 p = scene();
    float field = 0.0;
    float heat = 0.0;
    vec2 slope = vec2(0.0);
    for (int i = 0; i < int(Options.x); i++) {
        vec2 v = p - Data[i].xy;
        float d = dot(v, v) + 0.0004;
        float w = Data[i].z * Data[i].z / d;
        field += w;
        heat += w * Data[i].w;
        slope -= 2.0 * w * v / d;
    }
    // The wax lying at the bottom and the top.
    float pool = 0.03 + 0.012 * sin(p.x * 5.0 + Info.x * 0.3);
    float low = pow(pool / max(1.02 - p.y, 0.012), 2.0);
    float top = pow(pool * 0.7 / max(p.y + 0.02, 0.012), 2.0);
    field += low + top;
    heat = (heat + low) / max(field, 0.001);

    vec3 one = mix(vec3(1.0, 0.36, 0.16), Accent.rgb, Options.y);
    vec3 two = mix(vec3(0.85, 0.1, 0.42), mix(Accent.rgb * 0.5, Accent.gbr * 0.45, 0.2), Options.y);
    vec3 back = mix(two * 0.1, one * 0.3, ramp(0.1, 1.1, p.y)) + 0.012;
    vec3 color = back + one * ramp(0.25, 1.0, field) * 0.16;
    float body = ramp(0.97, 1.03, field);
    vec2 n = normalize(slope + 1e-5) * exp(-max(field - 1.0, 0.0) * 0.75);
    vec3 wax = mix(two, one, clamp(heat * 0.9 + (p.y - 0.4) * 0.5, 0.0, 1.0));
    wax *= 0.74 + 0.28 * (1.0 - exp(-(field - 1.0) * 0.5));
    wax += mix(one, vec3(1.0), 0.55) * pow(max(dot(n, normalize(vec2(-0.5, -0.85))), 0.0), 3.0) * 0.4;
    wax += one * max(dot(n, vec2(0.0, 1.0)), 0.0) * 0.24;
    finish(mix(color, wax, body));
}
