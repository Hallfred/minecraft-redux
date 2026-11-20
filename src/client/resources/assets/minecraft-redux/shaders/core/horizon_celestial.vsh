#version 150

in vec3 Position;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

uniform vec4 HorizonPlane;
out float elevation;

in vec2 UV0;
out vec2 uv;

void main() {
    vec4 view = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * view;
    elevation = dot(HorizonPlane, vec4(Position, 1.0));
    uv = UV0;
}
