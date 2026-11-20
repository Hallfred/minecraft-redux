#version 150

uniform vec4 ColorModulator;
uniform float SkyTransmission;
in float elevation;
out vec4 fragColor;

uniform sampler2D Sampler0;
in vec2 uv;

void main() {
    if (elevation <= 0.0) discard;
    vec4 disc = texture(Sampler0, uv) * ColorModulator;
    if (disc.a <= 0.0) discard;
    fragColor = vec4(disc.rgb, disc.a * SkyTransmission * smoothstep(0.0, 4.0, elevation));
}
