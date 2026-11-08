#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 InSize;
uniform vec2 Direction;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 step = Direction / InSize;
    vec3 glow = texture(DiffuseSampler, texCoord).rgb * 0.227027;
    glow += texture(DiffuseSampler, texCoord + step * 1.384615).rgb * 0.316216;
    glow += texture(DiffuseSampler, texCoord - step * 1.384615).rgb * 0.316216;
    glow += texture(DiffuseSampler, texCoord + step * 3.230769).rgb * 0.070270;
    glow += texture(DiffuseSampler, texCoord - step * 3.230769).rgb * 0.070270;
    fragColor = vec4(glow, 0.0);
}
