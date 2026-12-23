#ifndef BACKGROUNDS_LAND_GLSL
#define BACKGROUNDS_LAND_GLSL

// Hills, trees and things in the air that several scenes share (after kairo:backdrop.glsl).

// The height (y) of a hill line at x.
float ridge(float x, float base, float rough, float seed) {
    return base - (noise(vec2(x * 1.3 + seed, seed)) - 0.5) * rough - (noise(vec2(x * 4.1 + seed, seed + 7.0)) - 0.5) * rough * 0.35;
}

float hill(vec2 p, float line) {
    return ramp(-0.0015, 0.0015, p.y - line);
}

// A row of fir trees standing on a line. size: height of a tree.
float firs(vec2 p, float base, float size, float seed) {
    float cover = 0.0;
    float step_ = size * 0.42;
    float at = floor(p.x / step_);
    for (float i = -1.0; i <= 1.0; i++) {
        float n = at + i;
        float h = hash(n * 1.7 + seed);
        if (h < 0.28) {
            continue;
        }
        float x = (n + 0.5 + (hash(n + seed * 3.0) - 0.5) * 0.7) * step_;
        float tall = size * (0.55 + 0.45 * h);
        float up = (base - p.y) / tall;
        if (up < -0.2 || up > 1.0) {
            continue;
        }
        float saw = fract(up * 5.0);
        float half_ = tall * 0.2 * (1.0 - up) * (1.15 - 0.45 * saw);
        cover = max(cover, ramp(0.0015, -0.0015, abs(p.x - x) - half_));
    }
    return cover;
}

// Bits falling through the air in cells: petals, leaves, snow. Returns cover; id gets a number per bit.
float falling(vec2 p, float scale, float speed, float sway, float size, float amount, vec2 stretch, float seed, out float id) {
    p.x += seed * 3.7;
    p.y -= Info.x * speed;
    p *= scale;
    float row = floor(p.y);
    p.x += hash(row + seed) * 10.0;
    vec2 cell = vec2(floor(p.x), row);
    id = hash(cell + seed * 13.0);
    if (id > amount) {
        return 0.0;
    }
    float phase = id * 90.0 + Info.x * (0.7 + id * 3.0);
    vec2 at = vec2(0.5 + 0.28 * sway * sin(phase), 0.5 + 0.2 * (fract(id * 57.0) - 0.5));
    vec2 q = turn(fract(p) - at, sin(phase * 0.8) * sway * 1.6) * stretch;
    float r = size * (0.6 + 0.8 * fract(id * 31.0));
    return ramp(r, r * 0.35, length(q));
}

// The mouse pushes what floats in the air aside.
vec2 breeze(vec2 p, float strength) {
    vec2 away = p - Mouse.xy;
    float d = length(away);
    return p - away / max(d, 0.001) * exp(-d * d * 30.0) * strength * (0.35 + Mouse.z) * Info.w;
}

#endif
