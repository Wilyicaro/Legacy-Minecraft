#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:oit.glsl>

layout(location = 0) in float vertexDistance;
layout(location = 1) in vec4 vertexColor;
layout(location = 2) in vec4 outerBandColor;

const float CLOUD_WARM_TINT_STRENGTH = 0.78f;
const float CLOUD_WARM_INNER_TINT_STRENGTH = 0.22f;
const float CLOUD_FOG_BAND = 128.0f;
const float CLOUD_ALPHA_FADE_STRENGTH = 0.28f;

#ifndef OIT_ALPHA_ONLY
layout(location = 0) out vec4 fragColor;
#endif

vec4 calculateFinalColor(vec4 color) {
    #ifdef OIT_ACCUMULATE
    color = sampleColorForAccumulation(color);
    #endif
    return color;
}

void main() {
    if (FogCloudsEnd <= 0.0) {
        #ifdef OIT_ALPHA_ONLY
        executeAlphaOnlyPhase(gl_FragCoord.z, vertexColor.a);
        #else
        fragColor = calculateFinalColor(vertexColor);
        #endif
        return;
    }

    float fogStart = max(0.0f, FogCloudsEnd - CLOUD_FOG_BAND);
    float distanceFade = linear_fog_value(vertexDistance, fogStart, FogCloudsEnd);
    vec3 color = vertexColor.rgb;

    #ifndef OIT_DEPTH_BOUNDS
    color = mix(vertexColor.rgb, FogColor.rgb, distanceFade * FogColor.a);

    color = mix(color, outerBandColor.rgb, distanceFade);
    float warmTint = smoothstep(0.06f, 0.22f, FogColor.r - FogColor.b);
    float innerBlend = (1.0f - distanceFade) * warmTint * CLOUD_WARM_INNER_TINT_STRENGTH;
    color = mix(color, FogColor.rgb, innerBlend);
    float sunsetBlend = distanceFade * distanceFade * warmTint * CLOUD_WARM_TINT_STRENGTH;
    color = mix(color, FogColor.rgb, sunsetBlend);
    #endif

    float alpha = mix(vertexColor.a, outerBandColor.a, distanceFade) *(1.0f - distanceFade * CLOUD_ALPHA_FADE_STRENGTH);
    vec4 finalColor = vec4(color, alpha);

    #ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(gl_FragCoord.z, finalColor.a);
    #else
    fragColor = calculateFinalColor(finalColor);
    #endif
}
