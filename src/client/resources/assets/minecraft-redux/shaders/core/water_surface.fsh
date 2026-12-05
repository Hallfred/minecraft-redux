#version 150

uniform vec3 WaterOrigin;
uniform vec4 WaterSun;
in vec3 relativePosition;
in vec4 tint;
flat in vec2 water;
out vec4 fragColor;

void main() {
    vec2 world = relativePosition.xz + WaterOrigin.xy;
    float clock = WaterOrigin.z;
    const float PI = 3.14159265;
    float wave = sin(dot(world, vec2(0.25, 0.125)) * PI + 96.0 * clock);
    float crossWave = sin(dot(world, vec2(-0.50, 0.25)) * PI - 137.0 * clock);
    float ripple = wave * 0.65 + crossWave * 0.35;
    vec3 ray = normalize(relativePosition);
    vec3 normal = normalize(vec3(wave * 0.045, 1.0, crossWave * 0.05));
    float reflectedSky = pow(1.0 - abs(ray.y), 3.0);
    vec3 sun = vec3(WaterSun.xy, 0.0);
    float glint = pow(max(dot(reflect(ray, normal), sun), 0.0), 16.0);
    glint *= smoothstep(0.0, 0.25, sun.y) * (1.0 - WaterSun.w);
    float distance = length(relativePosition);
    float detail = 1.0 - smoothstep(24.0, 48.0, distance);
    vec3 color = tint.rgb * (1.0 + ripple * detail * 0.12);
    color = mix(color, color * vec3(0.83, 1.03, 1.09), water.x * (1.0 - reflectedSky) * 0.55);
    color += vec3(0.12, 0.085, 0.044) * glint * detail * WaterSun.z;
    float opacity = tint.a * (0.92 + 0.08 * reflectedSky + 0.04 * ripple * detail);

    int shore = int(water.y);
    if (shore != 0) {
        vec2 tile = fract(world);
        float edge = 1.0;
        if ((shore & 1) != 0) edge = min(edge, tile.x);
        if ((shore & 2) != 0) edge = min(edge, 1.0 - tile.x);
        if ((shore & 4) != 0) edge = min(edge, tile.y);
        if ((shore & 8) != 0) edge = min(edge, 1.0 - tile.y);
        float foam = (1.0 - smoothstep(0.045, 0.18, edge + ripple * 0.045));
        foam *= smoothstep(-0.30, 0.45, crossWave) * (1.0 - smoothstep(17.0, 32.0, distance));
        color = mix(color, vec3(0.71, 0.77, 0.74) * WaterSun.z, foam * 0.32);
        opacity += foam * WaterSun.z * 0.11;
    }
    fragColor = vec4(clamp(color, 0.0, 1.0), clamp(opacity, 0.0, 1.0));
}
