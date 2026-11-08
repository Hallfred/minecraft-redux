#version 150

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;
uniform vec2 InSize;
uniform float Threshold;
uniform mat4 InverseProjection;
uniform vec2 BloomRange;
in vec2 texCoord;
out vec4 fragColor;

vec3 highlight(vec2 uv) {
    float depth = texture(DepthSampler, uv).r;
    if (depth >= 1.0) return vec3(0.0);
    vec4 view = InverseProjection * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    float distance = length(view.xyz / view.w);
    float visibility = 1.0 - smoothstep(BloomRange.x, BloomRange.y, distance);
    // Fogged terrain is bright too. Do not turn that distant fog into a glowing horizon.
    if (visibility <= 0.0) return vec3(0.0);
    vec3 color = texture(DiffuseSampler, uv).rgb;
    float peak = max(color.r, max(color.g, color.b));
    return color * smoothstep(Threshold - 0.08, Threshold + 0.12, peak) * visibility;
}

void main() {
    vec2 offset = 1.0 / InSize;
    vec3 bright = highlight(texCoord + offset * vec2(-1.0, -1.0));
    bright += highlight(texCoord + offset * vec2(1.0, -1.0));
    bright += highlight(texCoord + offset * vec2(-1.0, 1.0));
    bright += highlight(texCoord + offset * vec2(1.0, 1.0));
    fragColor = vec4(bright * 0.25, 0.0);
}
