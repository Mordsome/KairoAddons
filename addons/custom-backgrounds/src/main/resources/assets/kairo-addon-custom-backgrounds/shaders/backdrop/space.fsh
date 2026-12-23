#version 330
#extension GL_ARB_separate_shader_objects : require

#include <kairo:backdrop.glsl>

// Flying past stars and planets. Data 0-2: planet x, y, size, colour. Options: x how far we've flown, y how stretched
// the stars are, z your colour.

vec3 planet(vec2 p, vec4 body, float n, vec3 behind) {
    float r = body.z;
    vec2 q = (p - body.xy) / r;
    float d = length(q);
    if (d > 2.6) {
        return behind;
    }
    vec3 base = mix(rainbow(body.w), mix(Accent.rgb, Accent.gbr, fract(body.w * 5.0) * 0.5), Options.z);
    base = mix(base, vec3(0.75), 0.25);
    vec2 l = normalize(vec2(-0.75, -0.55));
    vec3 color = behind;
    vec2 k = turn(q, -0.42) * vec2(1.0, 4.2);
    float ringAt = length(k);
    bool ringed = fract(body.w * 11.0) > 0.42;
    float ring = ringed ? ramp(1.32, 1.36, ringAt) * ramp(2.25, 2.15, ringAt) * (0.35 + 0.55 * noise(vec2(ringAt * 17.0, n))) : 0.0;
    vec3 ringColor = mix(base, vec3(1.0, 0.94, 0.85), 0.5) * 0.7;
    if (k.y < 0.0) {
        color = mix(color, ringColor, ring);
    }
    if (d < 1.0) {
        float z = sqrt(1.0 - d * d);
        vec3 at = vec3(q, z);
        vec2 s = turn(q, -0.42);
        float bands = fbm(vec2(s.x * 1.1 / (0.6 + z * 0.5) + Info.x * 0.01, s.y * (fract(body.w * 3.0) > 0.5 ? 6.5 : 2.4)) + n * 9.0);
        float sun = max(dot(at, normalize(vec3(l, 0.55))), 0.0);
        vec3 ground = mix(base * 0.45, mix(base, vec3(1.0), 0.35), ramp(0.25, 0.75, bands));
        color = mix(color, ground * (sun * 1.05 + 0.02), ramp(1.0, 0.985, d));
        color += base * pow(1.0 - z, 3.0) * sun * 0.7;
    } else {
        color += base * exp(-(d - 1.0) * 11.0) * max(dot(q / d, l) * 0.6 + 0.35, 0.0) * 0.38;
    }
    if (k.y >= 0.0) {
        color = mix(color, ringColor, ring);
    }
    return color;
}

void main() {
    vec2 p = scene();
    float a = aspect();
    vec2 middle = vec2(a * 0.5, 0.5) + (Mouse.xy - vec2(a * 0.5, 0.5)) * 0.22 * Info.w;
    vec2 v = p - middle;
    vec3 tint = mix(vec3(0.35, 0.3, 0.95), Accent.rgb, Options.z);
    vec3 other = mix(vec3(0.85, 0.2, 0.55), Accent.gbr, Options.z);
    vec2 c = v / (1.0 + Options.x * 0.0) + vec2(3.0, 7.0);
    float cloud = fbm(c * 1.9 + vec2(Info.x * 0.006, 0.0));
    float cloud2 = fbm(c * 3.1 - vec2(Info.x * 0.004, 4.0));
    vec3 color = vec3(0.008, 0.008, 0.022) + tint * pow(cloud, 3.0) * 0.5 + other * pow(cloud2, 4.0) * 0.55;
    color *= 0.6 + 0.8 * cloud2;
    color += stars(p, 70.0, 0.14, Info.x) * 0.3;

    for (int i = 0; i < 7; i++) {
        float depth = fract(float(i) / 7.0 + Options.x);
        float round_ = floor(float(i) / 7.0 + Options.x);
        float scale = mix(17.0, 1.4, depth);
        vec2 g = turn(v, float(i) * 1.1) * scale + float(i) * 21.0 + round_ * 7.0;
        vec2 cell = floor(g);
        if (hash(cell) > 0.3) {
            continue;
        }
        vec2 at = 0.5 + (vec2(hash(cell + 2.0), hash(cell + 5.0)) - 0.5) * 0.6;
        vec2 q = fract(g) - at;
        vec2 out_ = normalize(turn(v, float(i) * 1.1) + 1e-5);
        float along = dot(q, out_);
        float across = dot(q, vec2(-out_.y, out_.x));
        along /= 1.0 + Options.y * 9.0 * length(v);
        float size = 0.012 + 0.03 * hash(cell + 8.0);
        float star = exp(-(along * along + across * across) / (size * size));
        color += mix(vec3(0.75, 0.86, 1.0), mix(tint, vec3(1.0), 0.6), hash(cell + 3.0)) * star * ramp(0.0, 0.35, depth) * ramp(1.0, 0.85, depth) * 1.4;
    }
    for (int i = 0; i < 3; i++) {
        if (Data[i].z > 0.0) {
            vec4 body = Data[i];
            body.xy += (middle - vec2(a * 0.5, 0.5)) * (0.4 + body.z);
            color = planet(p, body, float(i), color);
        }
    }
    finish(color);
}
