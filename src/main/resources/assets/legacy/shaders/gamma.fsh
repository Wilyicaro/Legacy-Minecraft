#version 120

uniform sampler2D InSampler;
uniform float gamma;

varying vec2 texCoord;

void main() {
    vec4 diffuseColor = texture2D(InSampler, texCoord);
    gl_FragColor = vec4(pow(diffuseColor.rgb, vec3(1.0 / gamma)), 1.0);
}
