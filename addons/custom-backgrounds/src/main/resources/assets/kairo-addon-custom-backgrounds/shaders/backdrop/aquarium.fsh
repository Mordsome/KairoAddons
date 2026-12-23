#version 330
#extension GL_ARB_separate_shader_objects : require

#include <kairo:backdrop.glsl>

// Fish that swim to where you click. Data 0-13: x, y, heading, size (its number is its colour); 14-25: food x, y, alive.
// Options: x fish, y food, z your colour.

vec4 fish(vec2 p, vec4 f, float n) {
    float facing = cos(f.z) < 0.0 ? -1.0 : 1.0;
    vec2 q = turn(p - f.xy, -f.z);
    q.y *= facing;
    q /= f.w;
    if (abs(q.x) > 1.7 || abs(q.y) > 1.1) {
        return vec4(0.0);
    }
    float beat = Info.x * (5.0 + 3.0 * hash(n)) + n;
    q.y += sin(beat + q.x * 2.4) * 0.09 * ramp(0.7, -1.3, q.x);
    float tall = 0.42 + 0.22 * hash(n + 3.0);
    float shape = length(q / vec2(1.0, tall)) - 1.0;
    float body = ramp(0.03, -0.03, shape);
    float tailAt = -q.x - 0.82;
    float tail = ramp(0.03, -0.03, abs(q.y) - tailAt * 0.95) * step(0.0, tailAt) * ramp(0.66, 0.6, tailAt + 0.25 * (1.0 - abs(q.y)));
    float fin = ramp(0.03, -0.03, abs(q.x + 0.12 + (q.y + tall) * 0.5) - 0.32) * step(q.y, -tall * 0.75) * ramp(-tall - 0.24, -tall - 0.18, q.y - q.x * 0.1);
    float cover = max(body, max(tail, fin) * 0.92);
    vec3 main_ = mix(rainbow(hash(n + 9.0) * 0.32 + (hash(n) < 0.4 ? 0.52 : 0.92)), mix(Accent.rgb, Accent.gbr, hash(n) * 0.5), Options.z);
    vec3 color = mix(main_, vec3(1.0, 0.97, 0.9), ramp(-0.05, 0.4, q.y / tall) * 0.6);
    float stripes = ramp(0.3, 0.42, abs(fract(q.x * (1.1 + hash(n + 5.0)) + 0.35) - 0.5));
    color = mix(color, hash(n + 6.0) < 0.55 ? vec3(1.0) : main_ * 0.28, stripes * body * 0.72);
    color *= mix(1.0, 0.75 + 0.25 * sin(q.y * 30.0 + q.x * 8.0), max(tail, fin) * (1.0 - body));
    color *= 1.05 - 0.35 * ramp(-0.2, 1.0, q.y / tall);
    vec2 eye = q - vec2(0.6, -0.1);
    color = mix(color, vec3(1.0), ramp(0.13, 0.1, length(eye)));
    color = mix(color, vec3(0.02), ramp(0.08, 0.055, length(eye - vec2(0.02, 0.0))));
    return vec4(color, cover);
}

void main() {
    vec2 p = scene();
    float a = aspect();
    float t = Info.x;
    vec3 water = mix(vec3(0.06, 0.42, 0.56), vec3(0.005, 0.075, 0.17), ramp(-0.1, 0.95, p.y));
    water = mix(water, mix(Accent.rgb * 0.45, Accent.rgb * 0.08, ramp(-0.1, 0.95, p.y)), Options.z * 0.65);
    vec3 color = water;
    float slant = p.x + p.y * 0.35;
    float rays = noise(vec2(slant * 6.0 + t * 0.1, t * 0.16)) * noise(vec2(slant * 15.0 - t * 0.08, 4.0 + t * 0.1));
    color += vec3(0.5, 0.9, 0.95) * rays * rays * exp(-p.y * 2.3) * 0.95;

    // Far plants, then the sand with stones.
    for (int k = 0; k < 2; k++) {
        float f = float(k);
        float floor_ = 0.87 + f * 0.05 + 0.02 * sin(p.x * (3.0 + f) + f * 2.0);
        float many = 15.0 - f * 5.0;
        float at = floor(p.x * many);
        for (float i = -1.0; i <= 1.0; i++) {
            float n = at + i + f * 40.0;
            if (hash(n) < 0.42) {
                continue;
            }
            float tall = 0.14 + 0.24 * hash(n + 2.0);
            float up = (floor_ - p.y) / tall;
            if (up < 0.0 || up > 1.0) {
                continue;
            }
            float x = (at + i + 0.5 + (hash(n + 4.0) - 0.5) * 0.6) / many;
            float push = exp(-pow(length(p - Mouse.xy) * 6.0, 2.0)) * sign(x - Mouse.x) * 0.05 * Mouse.z * Info.w;
            x += sin(t * 0.8 + up * 4.0 + n) * 0.022 * up + push * up;
            float wide = (0.0085 + 0.004 * sin(up * 38.0)) * (1.0 - up * up);
            float leaf = ramp(wide, wide * 0.6, abs(p.x - x));
            vec3 green = mix(vec3(0.04, 0.3, 0.24), vec3(0.1, 0.46, 0.2), hash(n + 7.0)) * (0.55 + 0.6 * up);
            color = mix(color, mix(green, water, 0.55 - f * 0.4), leaf);
        }
        if (p.y > floor_) {
            vec3 sand = mix(vec3(0.62, 0.55, 0.4), water, 0.58 - f * 0.18);
            float light = noise(vec2(p.x * 13.0 + t * 0.2, p.y * 40.0)) * noise(vec2(p.x * 9.0 - t * 0.17, p.y * 26.0 + 3.0));
            color = sand * (0.78 + 0.2 * noise(p * 210.0) + light * 0.9);
        }
    }
    for (int i = 0; i < int(Options.x); i++) {
        vec4 f = fish(p, Data[i], float(i) + 1.0);
        float far = 1.0 - ramp(0.018, 0.05, Data[i].w);
        color = mix(color, mix(f.rgb, water * 1.3, 0.12 + far * 0.45), f.a);
    }
    for (int i = 0; i < int(Options.y); i++) {
        vec4 f = Data[14 + i];
        color = mix(color, vec3(0.75, 0.4, 0.16), ramp(0.0055, 0.004, length(p - f.xy)) * f.z);
    }
    // Bubbles: a few on their own, more where you click.
    for (int i = 0; i < 26; i++) {
        float n = float(i);
        vec2 at;
        float r;
        if (i < 12) {
            float life = fract(t * (0.05 + 0.04 * hash(n)) + hash(n + 3.0));
            at = vec2(hash(n + floor(n / 4.0) * 0.0) * a, 1.0 - life * 1.1);
            r = 0.003 + 0.006 * hash(n + 8.0);
        } else {
            vec4 c = Clicks[(i - 12) / 5];
            if (c.z < 0.0 || c.z > 4.0) {
                continue;
            }
            at = c.xy + vec2((hash(n) - 0.5) * 0.06, -c.z * (0.12 + 0.1 * hash(n + 2.0)));
            r = (0.003 + 0.007 * hash(n + 8.0)) * ramp(4.0, 2.5, c.z);
        }
        at.x += sin(t * 2.0 + n * 3.0) * 0.006;
        float d = length(p - at);
        color += vec3(0.75, 0.95, 1.0) * (ramp(r, r * 0.85, d) * ramp(r * 0.55, r, d) * 0.5
            + ramp(r * 0.3, 0.0, length(p - at + r * 0.35)) * 0.6);
    }
    finish(color);
}
