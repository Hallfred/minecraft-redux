#version 150

uniform vec4 ColorModulator;
uniform vec4 FogColor;
uniform vec4 SunAndWeather;
uniform vec4 CloudOrigin;
uniform float PaintedSky;
uniform int CloudPass;
in vec3 skyDirection;
out vec4 fragColor;

float cloudCell(vec2 cell) {
    // A 256-cell period keeps the cloud field continuous across the coordinate wrap.
    vec2 p = mod(cell, 256.0);
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float cloudNoise(vec2 position) {
    vec2 cell = floor(position);
    vec2 f = fract(position);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(cloudCell(cell), cloudCell(cell + vec2(1, 0)), f.x),
               mix(cloudCell(cell + vec2(0, 1)), cloudCell(cell + 1.0), f.x), f.y);
}

vec4 cloudLayer(vec3 direction, float height, float scale, float seed, vec2 drift) {
    float rise = height - CloudOrigin.z;
    if (rise <= 0.0 || direction.y <= 0.06) return vec4(0.0);
    vec2 point = (CloudOrigin.xy + direction.xz * rise / direction.y + drift) / scale;
    vec2 stretched = vec2(point.x, point.y * 2.0) + seed;
    float broad = cloudNoise(stretched);
    vec2 sweep = stretched + vec2(0.30, -0.45) * (broad - 0.5);
    float brush = cloudNoise(sweep * 2.0 + 19.0);
    float flecks = cloudNoise(sweep * 4.0 + 41.0);
    float shape = 0.58 * broad + 0.27 * brush + 0.15 * flecks;
    float rain = SunAndWeather.w;
    float coverage = smoothstep(0.51 - rain * 0.17, 0.68 - rain * 0.19, shape);
    float nearHorizon = smoothstep(0.06, 0.28, direction.y);
    coverage *= nearHorizon * smoothstep(0.0, 14.0, rise);
    float day = SunAndWeather.z;
    vec3 cool = mix(vec3(0.028, 0.040, 0.063), vec3(0.54, 0.62, 0.72), day);
    vec3 cream = mix(vec3(0.064, 0.076, 0.11), vec3(0.94, 0.93, 0.88), day);
    cream = mix(cream, vec3(0.89, 0.62, 0.49), max(PaintedSky, 0.0) * 0.5);
    vec3 color = mix(cool, cream, smoothstep(0.35, 0.72, 0.66 * shape + 0.34 * brush));
    color *= 1.0 - rain * 0.42;
    return vec4(color, coverage);
}

void main() {
    vec3 direction = normalize(skyDirection);
    if (CloudPass != 0) {
        float drift = CloudOrigin.w;
        vec4 upper = cloudLayer(direction, 256.0, 384.0, 37.0, vec2(drift, -drift));
        vec4 lower = cloudLayer(direction, 184.0, 192.0, 9.0, vec2(drift * 2.0, drift));
        float lowerOpacity = lower.a * 0.86;
        float upperOpacity = upper.a * 0.56 * (1.0 - lowerOpacity);
        float opacity = lowerOpacity + upperOpacity;
        fragColor = vec4((lower.rgb * lowerOpacity + upper.rgb * upperOpacity) / max(opacity, 0.0001), opacity);
        return;
    }
    float elevation = direction.y;
    float skyBlend = smoothstep(0.055, 0.38, elevation);
    vec3 color = mix(FogColor.rgb, ColorModulator.rgb, skyBlend);
    if (PaintedSky >= 0.0) {
        float zenith = smoothstep(0.17, 0.94, elevation);
        vec3 upper = color * mix(vec3(0.91, 0.98, 1.12), vec3(0.76, 0.86, 1.04), SunAndWeather.z);
        color = mix(color, upper, zenith * (0.7 - 0.35 * SunAndWeather.w));
        vec3 sun = vec3(SunAndWeather.xy, 0.0);
        float glow = pow(max(dot(direction, sun), 0.0), 4.0);
        float band = smoothstep(0.065, 0.19, elevation) * (1.0 - smoothstep(0.18, 0.57, elevation));
        color = mix(color, vec3(0.92, 0.58, 0.37), PaintedSky * glow * band * 0.33);
    }
    fragColor = vec4(color, ColorModulator.a);
}
