#version 120

varying vec4 vertexColor;
varying vec2 texCoord0;
varying vec2 texCoord2;
varying float vertexDistance;

void main() {
    vec4 pos = gl_ModelViewMatrix * gl_Vertex;
    gl_Position = gl_ProjectionMatrix * pos;
    vertexDistance = length(pos.xyz);
    vertexColor = gl_Color;
    texCoord0 = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    texCoord2 = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
}
