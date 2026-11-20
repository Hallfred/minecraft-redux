#version 150

uniform sampler2D DiffuseSampler;
uniform sampler2D BloomSampler;
uniform sampler2D DepthSampler;
uniform mat4 InverseProjection;
uniform vec2 FogRange;
uniform float BloomStrength;
uniform float Contrast;
uniform float Vibrance;
uniform int InPlace;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec4 scene = InPlace != 0
        ? texelFetch(DiffuseSampler, ivec2(gl_FragCoord.xy), 0)
        : texture(DiffuseSampler, texCoord);
    vec3 color = scene.rgb;
    float depth = (Contrast != 1.0 || Vibrance != 0.0) ? texture(DepthSampler, texCoord).r : 1.0;
    if (depth < 1.0) {
        vec4 view = InverseProjection * vec4(texCoord * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
        float distance = length(view.xyz / view.w);
        float visibility = 1.0 - smoothstep(FogRange.x, FogRange.y, distance);
        // A gentle S-curve retains black, white and middle gray; shadows keep their detail.
        vec3 graded = color + (Contrast - 1.0) * 4.0 * color * (1.0 - color) * (color - 0.5);
        float luminance = dot(graded, vec3(0.2126, 0.7152, 0.0722));
        float peak = max(graded.r, max(graded.g, graded.b));
        float low = min(graded.r, min(graded.g, graded.b));
        float saturation = (peak - low) / max(peak, 0.0001);
        // Lift muted greens and flowers more than already saturated colors.
        float boost = Vibrance * (1.0 - saturation) * smoothstep(0.03, 0.2, luminance);
        graded = mix(vec3(luminance), graded, 1.0 + boost);
        color = mix(color, clamp(graded, 0.0, 1.0), visibility);
    }
    if (BloomStrength > 0.0) {
        color += texture(BloomSampler, texCoord).rgb * BloomStrength;
    }
    fragColor = vec4(clamp(color, 0.0, 1.0), scene.a);
}
