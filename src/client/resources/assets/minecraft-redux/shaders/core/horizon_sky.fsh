#version 150

uniform vec4 ColorModulator;
uniform vec4 FogColor;
in vec3 skyDirection;
out vec4 fragColor;

void main() {
    float elevation = normalize(skyDirection).y;
    float skyBlend = smoothstep(0.055, 0.38, elevation);
    fragColor = vec4(mix(FogColor.rgb, ColorModulator.rgb, skyBlend), ColorModulator.a);
}
