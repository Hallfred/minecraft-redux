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
uniform vec2 OutSize;
uniform float HeatStrength;
uniform float HeatPhase;
uniform float HorizonEnd;
uniform vec3 HorizonUp;
uniform vec3 HorizonSky;
uniform vec3 HorizonFog;
in vec2 texCoord;
out vec4 fragColor;

vec3 scenePosition(vec2 uv, float depth) {
    vec4 view = InverseProjection * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return view.xyz / view.w;
}

void main() {
    bool grade = Contrast != 1.0 || Vibrance != 0.0;
    bool heat = InPlace == 0 && HeatStrength > 0.0;
    bool horizon = HorizonEnd > 0.0;
    float depth = grade || heat || horizon ? texture(DepthSampler, texCoord).r : 1.0;
    vec3 position = depth < 1.0 ? scenePosition(texCoord, depth) : vec3(0.0);
    float distance = length(position);
    vec2 uv = texCoord;
    if (heat && depth < 1.0) {
        float band = smoothstep(8.0, 22.0, distance)
            * (1.0 - smoothstep(45.0, min(104.0, max(FogRange.y, 46.0)), distance));
        if (band > 0.0) {
            vec2 ripple = vec2(sin(texCoord.y * 120.0 + texCoord.x * 17.0 - HeatPhase * 19.0),
                               sin(texCoord.x * 87.0 + texCoord.y * 42.0 + HeatPhase * 13.0));
            vec2 offset = ripple * vec2(1.35, 0.60) * (HeatStrength * band / 1080.0)
                * vec2(OutSize.y / OutSize.x, 1.0);
            vec2 shifted = clamp(texCoord + offset, vec2(0.0), vec2(1.0));
            float shiftedDepth = texture(DepthSampler, shifted).r;
            // Avoid pulling clear sky or nearby foreground edges into distant terrain.
            if (shiftedDepth < 1.0 && abs(length(scenePosition(shifted, shiftedDepth)) - distance) < 2.0 + distance * 0.08) {
                uv = shifted;
            }
        }
    }
    vec4 scene = InPlace != 0
        ? texelFetch(DiffuseSampler, ivec2(gl_FragCoord.xy), 0)
        : texture(DiffuseSampler, uv);
    vec3 color = scene.rgb;
    if (grade && depth < 1.0) {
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
    if (horizon && depth < 1.0 && distance > 0.0) {
        float vertical = dot(position, HorizonUp);
        float horizontal = sqrt(max(0.0, distance * distance - vertical * vertical));
        float fogDistance = max(horizontal, abs(vertical));
        float fadeStart = HorizonEnd - min(20.0, HorizonEnd * 0.18);
        float fade = smoothstep(fadeStart, HorizonEnd, fogDistance);
        // Match the same elevation gradient as horizon_sky.fsh at full fog.
        vec3 background = mix(HorizonFog, HorizonSky, smoothstep(0.055, 0.38, vertical / distance));
        color = mix(color, background, fade);
    }
    fragColor = vec4(clamp(color, 0.0, 1.0), scene.a);
}
