#version 330
#extension GL_ARB_separate_shader_objects : require

#include <kairo:backdrop.glsl>
#include <kairo-addon-custom-backgrounds:land.glsl>

// Your own pictures. Options: x depth, y weather (0 none, 1 rain, 2 snow, 3 fireflies, 4 petals, 5 dust), z how much,
// w slow pan. Data: fireflies.

vec3 cover(sampler2D picture, float wide, vec2 p) {
    float a = aspect();
    vec2 size = vec2(min(1.0, a / wide), min(1.0, wide / a));
    // Zoomed in just enough that no edge ever shows.
    float room = 1.0 + Options.x * 0.07 + Options.w * 0.06;
    size /= room;
    vec2 at = vec2(p.x / a, p.y) - 0.5;
    vec2 look = (Mouse.xy / vec2(a, 1.0) - 0.5) * Info.w;
    // The bottom of a picture is usually nearer than its top, so it moves more.
    float near = 0.35 + 0.65 * ramp(0.25, 1.0, p.y);
    at += look * Options.x * 0.06 * near;
    at += vec2(sin(Info.x * 0.05), sin(Info.x * 0.037 + 1.3)) * 0.024 * Options.w;
    return texture(picture, clamp(0.5 + at * size, 0.0, 1.0)).rgb;
}

void main() {
    vec2 p = scene();
    // No pictures yet: a quiet sky in the player's colour.
    vec3 color = mix(vec3(0.02, 0.022, 0.04), Accent.rgb * 0.22, ramp(0.1, 1.1, p.y + 0.12 * fbm(p * 2.0 + Info.x * 0.02)));
    if (Pictures.x > 0.0) {
        color = cover(PictureA, Pictures.x, p);
    }
    if (Pictures.y > 0.0 && Pictures.z < 1.0) {
        color = mix(cover(PictureB, Pictures.y, p), color, Pictures.z);
    }
    float id;
    float much = Options.z;
    if (Options.y > 0.5 && Options.y < 1.5) {
        color *= 0.86;
        for (int i = 0; i < 4; i++) {
            float f = float(i);
            vec2 q = p + vec2(p.y * 0.12, 0.0);
            float scale = 46.0 - f * 9.0;
            float column = floor(q.x * scale);
            float h = hash(column + f * 71.0);
            float fall = fract(q.y * (0.9 - f * 0.12) - Info.x * (1.25 + f * 0.22 + h * 0.5) + h * 11.0);
            float streak = ramp(0.86, 1.0, fall) * ramp(0.09 + f * 0.01, 0.0, abs(fract(q.x * scale) - 0.5));
            color += vec3(0.7, 0.8, 0.95) * streak * step(h, 0.25 + much * 0.55) * (0.16 + f * 0.05);
        }
    } else if (Options.y > 1.5 && Options.y < 2.5) {
        for (int i = 0; i < 4; i++) {
            float f = float(i);
            float s = falling(breeze(p, 0.03 + f * 0.025), 20.0 - f * 4.6, 0.045 + f * 0.022, 0.6, 0.13, 0.25 + much * 0.5, vec2(1.0), f * 3.0 + 1.0, id);
            color = mix(color, vec3(0.96, 0.98, 1.0), s * (0.45 + f * 0.13));
        }
    } else if (Options.y > 2.5 && Options.y < 3.5) {
        for (int i = 0; i < int(8.0 + much * 32.0); i++) {
            vec4 fly = Data[i];
            float d = length(p - fly.xy);
            color += vec3(0.85, 1.0, 0.4) * fly.z * (exp(-d * d / (fly.w * fly.w * 0.000009)) + exp(-d / (fly.w * 0.011)) * 0.32);
        }
    } else if (Options.y > 3.5 && Options.y < 4.5) {
        for (int i = 0; i < 3; i++) {
            float f = float(i);
            vec2 q = breeze(p, 0.05 + f * 0.03) + vec2(Info.x * 0.025, 0.0);
            float s = falling(q, 17.0 - f * 5.0, 0.05 + f * 0.015, 1.0, 0.13, 0.12 + much * 0.38, vec2(1.0, 1.9), f * 4.0 + 2.0, id);
            color = mix(color, mix(vec3(1.0, 0.7, 0.8), vec3(1.0, 0.92, 0.95), fract(id * 91.0)), s * 0.9);
        }
    } else if (Options.y > 4.5) {
        for (int i = 0; i < 3; i++) {
            float f = float(i);
            vec2 q = breeze(p, 0.06);
            q.y = 1.0 - q.y;
            float s = falling(q, 15.0 - f * 4.0, 0.012 + f * 0.006, 1.0, 0.05, 0.2 + much * 0.5, vec2(1.0), f * 6.0 + 4.0, id);
            color += vec3(1.0, 0.93, 0.75) * s * 0.42;
        }
    }
    finish(color);
}
