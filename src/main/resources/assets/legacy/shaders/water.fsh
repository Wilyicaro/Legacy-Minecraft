#version 120

uniform sampler2D Sampler0;
uniform sampler2D Sampler2;
uniform float fadeDistance;
uniform int fogMode;

varying vec4 vertexColor;
varying vec2 texCoord0;
varying vec2 texCoord2;
varying float vertexDistance;

void main() {
    vec4 color = texture2D(Sampler0, texCoord0);
    if (vertexColor.a > 0.64 && vertexColor.a < 0.66) {
        color.rgb *= vertexColor.rgb;
        color.a = color.a + (1.0 - color.a) * clamp(vertexDistance / max(fadeDistance, 1.0), 0.0, 1.0);
    } else {
        color *= vertexColor;
    }
    color.rgb *= texture2D(Sampler2, texCoord2).rgb;
    float fog = fogMode == 9729 ? (gl_Fog.end - vertexDistance) * gl_Fog.scale : fogMode == 2049 ? exp(-pow(gl_Fog.density * vertexDistance, 2.0)) : exp(-gl_Fog.density * vertexDistance);
    color.rgb = mix(gl_Fog.color.rgb, color.rgb, clamp(fog, 0.0, 1.0));
    gl_FragColor = color;
}
