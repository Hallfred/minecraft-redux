#version 150

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;
uniform sampler2D SunDepth;
uniform sampler2D GlowSampler;
uniform mat4 InverseProjection;
uniform vec2 OutSize;
uniform mat4 ViewToSun;
uniform vec3 SunDirection;
uniform float DirectStrength;
uniform float ShadowStrength;
uniform float GlowStrength;
uniform float HorizonEnd;
uniform vec3 HorizonUp;
uniform vec3 HorizonSky;
uniform vec3 HorizonFog;
uniform float AirDensity;
uniform float HazeStart;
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

float sunOcclusion(vec3 position, vec3 dx, vec3 dy) {
    vec3 samplePos = (ViewToSun * vec4(position, 1.0)).xyz * 0.5 + 0.5;
    if (any(lessThan(samplePos, vec3(0.01))) || any(greaterThan(samplePos, vec3(0.99)))) return 0.0;

    // Compare each tap against the receiver plane at that texel, not the
    // center depth. The interpolated tent avoids jumps at texel boundaries.
    vec3 plane = cross(mat3(ViewToSun) * dx, mat3(ViewToSun) * dy);
    if (abs(plane.z) < 0.00000001 * length(plane) || length(plane) == 0.0) return 0.0;
    vec2 slope = clamp(-plane.xy / plane.z, vec2(-6.0), vec2(6.0));
    vec2 size = vec2(textureSize(SunDepth, 0));
    vec2 pixel = samplePos.xy * size - 0.5;
    ivec2 base = ivec2(floor(pixel));
    vec2 phase = fract(pixel);
    float occlusion = 0.0;
    for (int y = -1; y <= 2; ++y) {
        for (int x = -1; x <= 2; ++x) {
            ivec2 tap = ivec2(x, y);
            vec2 offset = vec2(tap) - phase;
            vec2 weight = max(vec2(0.0), 2.0 - abs(offset));
            float depth = texelFetch(SunDepth, base + tap, 0).r;
            float receiver = samplePos.z + dot(slope, offset / size);
            occlusion += weight.x * weight.y * smoothstep(depth + 0.0009, depth + 0.0016, receiver);
        }
    }
    return occlusion / 16.0;
}

vec3 directLighting(vec3 rgb, vec3 position, vec3 normal, vec3 dx, vec3 dy) {
    float facing = max(dot(normal, SunDirection), 0.0);
    float exposed = smoothstep(0.07, 0.32, dot(rgb, LUMA));
    float distanceFade = 1.0 - smoothstep(32.0, 50.0, length(position));
    float amount = facing * exposed * distanceFade;
    if (amount <= 0.0) return rgb;
    float occlusion = ShadowStrength > 0.0 ? sunOcclusion(position, dx, dy) : 0.0;
    vec3 linear = toLinear(rgb);
    linear *= 1.0 + vec3(0.65, 0.19, -0.37) * DirectStrength * amount * (1.0 - occlusion);
    linear *= 1.0 - vec3(1.07, 1.0, 0.84) * ShadowStrength * amount * occlusion;
    return toDisplay(clamp(linear, 0.0, 1.0));
}

vec3 firelightBloom() {
    vec2 d = 1.0 / vec2(textureSize(GlowSampler, 0));
    return (texture(GlowSampler, texCoord).rgb * 2.0
          + texture(GlowSampler, texCoord + vec2(d.x, 0.0)).rgb
          + texture(GlowSampler, texCoord - vec2(d.x, 0.0)).rgb
          + texture(GlowSampler, texCoord + vec2(0.0, d.y)).rgb
          + texture(GlowSampler, texCoord - vec2(0.0, d.y)).rgb) / 6.0;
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
    float hazeStart = min(HazeStart, HorizonEnd * 0.42);
    if (AirDensity == 0.0 || distance <= hazeStart || edge >= 1.0) {
        return toLinear(mix(scene, background, edge));
    }

    // Simpson integration of the near-ground density along the ray.
    vec3 heights = EyeHeightAboveSea + vertical * vec3(0.0, 0.5, 1.0);
    vec3 ground = exp(-max(heights, vec3(0.0)) / GroundFogScale);
    float groundMean = dot(ground, vec3(1.0, 4.0, 1.0)) / 6.0;
    float path = (distance - hazeStart) * smoothstep(hazeStart, hazeStart + 26.0, distance);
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
    float noise = grainSample(position, frame);
    float frameBlend = fract(GrainFrame);
    if (frameBlend > 0.0) {
        noise = mix(noise, grainSample(position, (frame + 1u) % 256u), frameBlend);
    }
    // Limit the shared RGB offset before applying it to avoid channel clipping.
    float low = min(rgb.r, min(rgb.g, rgb.b));
    float high = max(rgb.r, max(rgb.g, rgb.b));
    return rgb + clamp(noise * GrainStrength * weight, -low, 1.0 - high);
}

void main() {
    vec4 scene = texelFetch(DiffuseSampler, ivec2(gl_FragCoord.xy), 0);
    vec3 rgb = scene.rgb;
    bool lit = DirectStrength > 0.0 || ShadowStrength > 0.0;
    bool depthNeeded = HorizonEnd > 0.0 || lit;
    float depth = depthNeeded ? texelFetch(DepthSampler, ivec2(gl_FragCoord.xy), 0).r : 1.0;
    vec3 position = depthNeeded ? viewPosition(min(depth, 0.999999)) : vec3(0.0);
    if (lit) {
        vec3 dx = dFdx(position);
        vec3 dy = dFdy(position);
        vec3 normal = cross(dx, dy);
        float area = length(normal);
        if (depth < 1.0 && area > 0.0 && max(length(dx), length(dy)) < 0.8) {
            rgb = directLighting(rgb, position, normal / area, dx, dy);
        }
    }
    if (GlowStrength > 0.0) rgb = clamp(rgb + firelightBloom() * GlowStrength, 0.0, 1.0);
    if (depth < 1.0 && HorizonEnd > 0.0) {
        vec3 linear = atmosphere(rgb, position);
        rgb = toDisplay(Shoulder > 0.0 ? toneMap(linear) : linear);
    } else if (Shoulder > 0.0) {
        rgb = toDisplay(toneMap(toLinear(rgb)));
    }
    if (Saturation != 1.0 || Contrast != 1.0 || BlackLift > 0.0 || SplitTone > 0.0) rgb = grade(rgb);
    if (GrainStrength > 0.0) rgb = filmGrain(rgb);
    fragColor = vec4(rgb, scene.a);
}
