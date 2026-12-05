#version 150

uniform vec4 ColorModulator;
uniform float SkyTransmission;
uniform vec4 HorizonPlane;
uniform float HorizonDip;
in vec3 skyPosition;
out vec4 fragColor;

uniform sampler2D Sampler0;
in vec2 uv;

void main() {
    float elevation = dot(HorizonPlane, vec4(skyPosition, 1.0)) / length(skyPosition);
    float aboveHorizon = elevation + HorizonDip;
    if (aboveHorizon <= 0.0) discard;
    vec4 disc = texture(Sampler0, uv) * ColorModulator;
    if (disc.a <= 0.0) discard;
    fragColor = vec4(disc.rgb, disc.a * SkyTransmission * smoothstep(0.0, 0.04, aboveHorizon));
}
