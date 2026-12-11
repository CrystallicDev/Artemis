#version 120

uniform sampler2D DiffuseSampler;

varying vec2 texCoord;
varying vec2 oneTexel;

// Contour net sans frange sombre : la couleur vient UNIQUEMENT des pixels de
// silhouette voisins, jamais du fond noir du buffer comme dans entity_sobel
// vanilla (dont les blurs melangent la couleur avec le noir).
#define ARTEMIS_SAMPLE(dx, dy) { vec4 s = texture2D(DiffuseSampler, texCoord + oneTexel * vec2(dx, dy)); if (s.a > best.a) { best = s; } }

void main() {
    vec4 center = texture2D(DiffuseSampler, texCoord);
    if (center.a > 0.5) {
        gl_FragColor = vec4(0.0, 0.0, 0.0, 0.0);
        return;
    }

    vec4 best = vec4(0.0, 0.0, 0.0, 0.0);
    ARTEMIS_SAMPLE( 1.0,  0.0)
    ARTEMIS_SAMPLE(-1.0,  0.0)
    ARTEMIS_SAMPLE( 0.0,  1.0)
    ARTEMIS_SAMPLE( 0.0, -1.0)
    ARTEMIS_SAMPLE( 1.0,  1.0)
    ARTEMIS_SAMPLE( 1.0, -1.0)
    ARTEMIS_SAMPLE(-1.0,  1.0)
    ARTEMIS_SAMPLE(-1.0, -1.0)
    ARTEMIS_SAMPLE( 2.0,  0.0)
    ARTEMIS_SAMPLE(-2.0,  0.0)
    ARTEMIS_SAMPLE( 0.0,  2.0)
    ARTEMIS_SAMPLE( 0.0, -2.0)

    gl_FragColor = vec4(best.rgb, best.a > 0.5 ? 1.0 : 0.0);
}
