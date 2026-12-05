#version 150

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;
uniform mat4 InverseProjection;
uniform vec2 OutSize;
uniform float HorizonEnd;
uniform vec3 HorizonUp;
uniform vec3 HorizonSky;
uniform vec3 HorizonFog;
uniform float AirDensity;
uniform float GroundFogScale;
uniform float EyeHeightAboveSea;
uniform float DistantDesaturation;
uniform float Shoulder;
uniform float Saturation;
uniform float Contrast;
uniform float BlackLift;
uniform float SplitTone;
uniform float GrainStrength;
uniform float GrainSize;
uniform float GrainFrame;

in vec2 texCoord;
out vec4 fragColor;

const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

vec3 toLinear(vec3 rgb) {
    return mix(pow((rgb + 0.055) / 1.055, vec3(2.4)), rgb / 12.92, lessThanEqual(rgb, vec3(0.04045)));
}

vec3 toDisplay(vec3 rgb) {
    return mix(1.055 * pow(rgb, vec3(1.0 / 2.4)) - 0.055, 12.92 * rgb, lessThanEqual(rgb, vec3(0.0031308)));
}

vec3 viewPosition(float depth) {
    vec4 view = InverseProjection * vec4(texCoord * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return view.xyz / view.w;
}

vec3 atmosphere(vec3 scene, vec3 position) {
    float distance = length(position);
    float vertical = dot(position, HorizonUp);
    float horizontal = sqrt(max(0.0, distance * distance - vertical * vertical));
    float fogDistance = max(horizontal, abs(vertical));
    float fadeStart = HorizonEnd - min(20.0, HorizonEnd * 0.18);
    float edge = smoothstep(fadeStart, HorizonEnd, fogDistance);
    vec3 background = mix(HorizonFog, HorizonSky, smoothstep(0.055, 0.38, vertical / max(distance, 0.001)));
    // Preserve the original cutoff and match the backdrop at full fog.
    if (AirDensity == 0.0 || distance <= 12.0 || edge >= 1.0) {
        return toLinear(mix(scene, background, edge));
    }

    // Simpson integration of the near-ground density along the ray.
    vec3 heights = EyeHeightAboveSea + vertical * vec3(0.0, 0.5, 1.0);
    vec3 ground = exp(-max(heights, vec3(0.0)) / GroundFogScale);
    float groundMean = dot(ground, vec3(1.0, 4.0, 1.0)) / 6.0;
    float path = (distance - 12.0) * smoothstep(12.0, 32.0, distance);
    float scatter = 1.0 - exp(-AirDensity * path * (1.0 + 1.6 * groundMean));
    vec3 linear = toLinear(scene);
    linear = mix(linear, vec3(dot(linear, LUMA)), scatter * DistantDesaturation);
    return mix(linear, toLinear(background), mix(scatter, 1.0, edge));
}

vec3 toneMap(vec3 linear) {
    // Scale RGB together so the smooth shoulder compresses highlights without changing their hue.
    float peak = max(linear.r, max(linear.g, linear.b));
    float highlight = max(0.0, (peak - 0.30) / 0.70);
    return linear / (1.0 + Shoulder * highlight * highlight);
}

vec3 grade(vec3 rgb) {
    float luminance = dot(rgb, LUMA);
    float lit = smoothstep(0.015, 0.15, luminance);
    rgb = mix(vec3(luminance), rgb, Saturation);
    // Anchor zero and white, and protect the dark lightmap from the lifted toe.
    rgb += (Contrast - 1.0) * 4.0 * rgb * (1.0 - rgb) * (rgb - 0.5) * lit;
    rgb += BlackLift * lit * (1.0 - smoothstep(0.12, 0.45, luminance));
    float shadows = lit * (1.0 - smoothstep(0.15, 0.48, luminance));
    float highlights = smoothstep(0.52, 0.88, luminance);
    rgb += SplitTone * (shadows * vec3(-0.30, 0.0, 0.55)
                      + highlights * vec3(0.40, 0.12, -0.55));
    return clamp(rgb, 0.0, 1.0);
}

float triangularNoise(ivec2 cell, uint frame) {
    uint seed = uint(cell.x) * 1597334677u ^ uint(cell.y) * 3812015801u ^ frame * 2798796415u;
    seed ^= seed >> 16u;
    seed *= 2246822519u;
    seed ^= seed >> 13u;
    seed *= 3266489917u;
    seed ^= seed >> 16u;
    return float((seed & 65535u) + (seed >> 16u)) / 65535.0 - 1.0;
}

float grainSample(vec2 position, uint frame) {
    ivec2 cell = ivec2(floor(position));
    vec2 f = fract(position);
    return mix(mix(triangularNoise(cell, frame), triangularNoise(cell + ivec2(1, 0), frame), f.x),
               mix(triangularNoise(cell + ivec2(0, 1), frame), triangularNoise(cell + ivec2(1, 1), frame), f.x), f.y);
}

vec3 filmGrain(vec3 rgb) {
    float luma = dot(rgb, LUMA);
    float weight = 0.25 + 0.75 * pow(max(sin(luma * 3.14159265), 0.0), 0.8);
    weight *= smoothstep(0.006, 0.06, luma);
    vec2 position = gl_FragCoord.xy / GrainSize;
    uint frame = uint(floor(GrainFrame));
    float noise = mix(grainSample(position, frame), grainSample(position, (frame + 1u) % 256u), fract(GrainFrame));
    // Limit the shared RGB offset before applying it to avoid channel clipping.
    float low = min(rgb.r, min(rgb.g, rgb.b));
    float high = max(rgb.r, max(rgb.g, rgb.b));
    return rgb + clamp(noise * GrainStrength * weight, -low, 1.0 - high);
}

void main() {
    vec4 scene = texelFetch(DiffuseSampler, ivec2(gl_FragCoord.xy), 0);
    vec3 rgb = scene.rgb;
    float depth = HorizonEnd > 0.0 ? texelFetch(DepthSampler, ivec2(gl_FragCoord.xy), 0).r : 1.0;
    if (depth < 1.0) {
        vec3 linear = atmosphere(rgb, viewPosition(depth));
        rgb = toDisplay(Shoulder > 0.0 ? toneMap(linear) : linear);
    } else if (Shoulder > 0.0) {
        rgb = toDisplay(toneMap(toLinear(rgb)));
    }
    if (Saturation != 1.0 || Contrast != 1.0 || BlackLift > 0.0 || SplitTone > 0.0) rgb = grade(rgb);
    if (GrainStrength > 0.0) rgb = filmGrain(rgb);
    fragColor = vec4(rgb, scene.a);
}
