#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform GammaInfo {
    float gamma;
} gammaInfo;

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

void main() {
    vec4 diffuseColor = texture(InSampler, texCoord);
   
    vec3 washedOutColor = pow(diffuseColor.rgb, vec3(1.0 / gammaInfo.gamma));
    
    fragColor = vec4(washedOutColor, 1.0);
}
