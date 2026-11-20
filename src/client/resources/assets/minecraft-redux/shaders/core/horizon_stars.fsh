#version 150

uniform vec4 ColorModulator;
uniform float SkyTransmission;
in float elevation;
out vec4 fragColor;

void main() {
    if (elevation <= 0.0) discard;
    fragColor = vec4(ColorModulator.rgb, ColorModulator.a * SkyTransmission * smoothstep(0.0, 12.0, elevation));
}
