#version 150

in vec3 Position;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 skyPosition;

in vec2 UV0;
out vec2 uv;

void main() {
    vec4 view = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * view;
    skyPosition = Position;
    uv = UV0;
}
