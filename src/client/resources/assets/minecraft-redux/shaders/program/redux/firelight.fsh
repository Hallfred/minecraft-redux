#version 150

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    ivec2 size = textureSize(DiffuseSampler, 0);
    ivec2 center = ivec2(texCoord * vec2(size));
    vec3 sum = vec3(0.0);
    for (int y = -1; y <= 1; y += 2) {
        for (int x = -1; x <= 1; x += 2) {
            ivec2 pixel = clamp(center + ivec2(x, y), ivec2(0), size - 1);
            if (texelFetch(DepthSampler, pixel, 0).r >= 1.0) continue;
            vec3 light = texelFetch(DiffuseSampler, pixel, 0).rgb;
            float warm = smoothstep(0.18, 0.42, light.r - light.b);
            float bright = smoothstep(0.82, 0.98, light.r) * smoothstep(0.30, 0.58, light.g);
            sum += light * warm * bright;
        }
    }
    fragColor = vec4(sum * 0.25, 1.0);
}
