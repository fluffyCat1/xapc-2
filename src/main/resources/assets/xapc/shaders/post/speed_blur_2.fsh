#version 150

uniform sampler2D InSampler;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec2 center = vec2(0.5);
    vec2 toCenter = texCoord - center;
    float dist = length(toCenter);

    // radial blur strength grows toward screen edges, level 2/8
    float strength = smoothstep(0.25, 0.7, dist) * 0.012;

    vec4 color = vec4(0.0);
    const int SAMPLES = 8;
    for (int s = 0; s < SAMPLES; s++) {
        float t = float(s) / float(SAMPLES - 1);
        vec2 offset = toCenter * strength * t;
        color += texture(InSampler, texCoord - offset);
    }
    color /= float(SAMPLES);

    fragColor = color;
}
