#version 330
#extension GL_ARB_separate_shader_objects : require

#include <kairo:backdrop.glsl>

// A wall of Minecraft's own blocks (read from the game). Data: column, row, seconds since it broke, its number.
// Options: x common blocks in the picture, y ores after them, z rows, w seconds until a block is back. Data[95].x: which
// row of the picture has these blocks.

ivec2 pixelOf(vec2 inBlock) {
    return ivec2(clamp(inBlock, 0.0, 0.9999) * 16.0);
}

float kind(vec2 cell) {
    float ore = hash(cell * 1.31 + 7.0);
    float vein = noise(cell * 0.45 + 40.0);
    if (Options.y > 0.5 && ore < 0.05 + 0.3 * ramp(0.62, 0.85, vein)) {
        return Options.x + floor(noise(cell * 0.3 + 90.0) * 0.999 * Options.y * 1.6 + hash(cell) * 0.6 - 0.2);
    }
    return floor(clamp(noise(cell * 0.33 + 12.0) * 1.5 - 0.25, 0.0, 0.999) * Options.x);
}

vec3 block(vec2 cell, vec2 inBlock) {
    float k = clamp(kind(cell), 0.0, Options.x + Options.y - 1.0);
    return texelFetch(PictureA, ivec2(int(k) * 16, int(Data[95].x) * 16) + pixelOf(inBlock), 0).rgb;
}

void main() {
    vec2 p = scene();
    float rows = Options.z;
    vec2 drift = vec2(Info.x * 0.004, 0.0);
    vec2 grid = (p + drift) * rows;
    vec2 cell = floor(grid);
    vec2 f = fract(grid);
    if (Pictures.x == 0.0) {
        finish(vec3(0.02));
        return;
    }
    float gone = -1.0;
    for (int i = 0; i < 64; i++) {
        vec4 b = Data[i];
        if (b.w == 0.0) {
            break;
        }
        vec2 d = b.xy - cell;
        if (d == vec2(0.0)) {
            gone = b.z;
        }
    }
    vec3 color = block(cell, f);
    // Stones of different heights: light from the top left, a dark seam round each.
    float edge = min(min(f.x, 1.0 - f.x), min(f.y, 1.0 - f.y));
    float lift = hash(cell + 3.0);
    vec3 face = color * (0.62 + 0.16 * lift);
    face *= 0.72 + 0.28 * ramp(0.0, 0.07, edge);
    face += color * (ramp(0.09, 0.0, f.y) + ramp(0.09, 0.0, f.x)) * 0.12;

    vec2 middle = (cell + 0.5) / rows - drift;
    float light = exp(-pow(length(middle - Mouse.xy) * 5.0, 2.0)) * Info.w;
    float soft = exp(-pow(length(p - Mouse.xy) * 3.2, 2.0)) * Info.w;
    vec3 warm = mix(vec3(1.0, 0.86, 0.62), Accent.rgb, 0.35);
    vec3 lit = face * (0.36 + warm * (light * 1.15 + soft * 0.55));
    float shimmer = kind(cell) >= Options.x ? 0.5 + 0.5 * sin(Info.x * 1.3 + lift * 40.0) : 0.0;
    lit += color * color * shimmer * 0.22;

    if (gone >= 0.0) {
        // The hole: the wall behind, in shadow; then the block grows back.
        vec3 back = block(cell + 53.0, f) * 0.13;
        back *= 0.35 + 0.65 * ramp(0.0, 0.3, f.y) * ramp(0.0, 0.2, f.x);
        back += warm * soft * 0.05;
        float grow = clamp((gone - Options.w) / 0.35, 0.0, 1.0);
        grow = grow * grow * (3.0 - 2.0 * grow);
        vec2 q = (f - 0.5) / max(grow, 0.001) + 0.5;
        bool inside = grow > 0.0 && all(greaterThan(q, vec2(0.0))) && all(lessThan(q, vec2(1.0)));
        lit = inside ? block(cell, q) * (0.3 + 0.36 * light + 0.2) : back;
    }
    // Bits of the broken block flying off.
    for (int i = 0; i < 6; i++) {
        vec4 b = Data[80 + i];
        if (b.w == 0.0 || b.z > 1.1) {
            continue;
        }
        vec2 from = (b.xy + 0.5) / rows - drift;
        if (length(p - from) > 0.75) {
            continue;
        }
        for (int j = 0; j < 14; j++) {
            float n = float(j) + b.w * 17.0;
            vec2 start = vec2(hash(n), hash(n + 40.0)) - 0.5;
            vec2 at = from + start / rows + (start * 0.5 + vec2(0.0, -0.22 * hash(n + 9.0))) * b.z + vec2(0.0, 0.75) * b.z * b.z;
            float size = (0.045 + 0.05 * hash(n + 5.0)) / rows * (1.0 - b.z * 0.6);
            vec2 q = abs(p - at);
            if (max(q.x, q.y) < size) {
                lit = block(b.xy, start + 0.5) * 0.85;
            }
        }
    }
    vec2 c = (p - vec2(aspect() * 0.5, 0.5)) / vec2(aspect(), 1.0);
    finish(lit * (1.0 - dot(c, c) * 0.9));
}
