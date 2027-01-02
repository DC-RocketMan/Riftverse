#version 150

uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in vec3 farbe;
in float fels;
in float weit;
in vec3 ort;

out vec4 fragColor;

float streu(vec2 p) {
    return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

float rauschen(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(streu(i), streu(i + vec2(1.0, 0.0)), f.x), mix(streu(i + vec2(0.0, 1.0)), streu(i + vec2(1.0, 1.0)), f.x), f.y);
}

void main() {
    vec3 c = farbe;
    // feine Flecken, damit Wiesen und Hänge nicht wie lackiert aussehen; in der Ferne verschwinden sie
    float nah = 1.0 - smoothstep(300.0, 1500.0, weit);
    c *= 1.0 + (0.16 * nah + 0.05) * (rauschen(ort.xz / 5.0) - 0.5) + 0.10 * (rauschen(ort.xz / 27.0) - 0.5);
    // Gesteinslagen
    float lage = streu(vec2(floor((ort.y + 4.0 * rauschen(ort.xz / 70.0)) / 3.0), 3.0));
    // Bunter Wüstenfels liegt in klaren Bändern, grauer Bergfels nur angedeutet
    float bunt = smoothstep(0.06, 0.2, max(c.r, max(c.g, c.b)) - min(c.r, min(c.g, c.b)));
    c *= 1.0 + fels * mix(0.13, 0.34, bunt) * (lage - 0.5);
    // Rinnen, die den Hang hinunterlaufen: An steilen Wänden zieht das Muster von oben senkrechte Streifen
    float rinne = 0.55 * rauschen(ort.xz / 13.0 + 7.0) + 0.3 * rauschen(ort.xz / 5.0) + 0.15 * rauschen(ort.xz / 2.3);
    c *= 1.0 + fels * (0.25 + 0.75 * (1.0 - smoothstep(900.0, 2600.0, weit))) * mix(0.75, 0.4, bunt) * (rinne - 0.5);
    float d = length(vec2(weit, 0.0));
    float nebel = d <= FogStart ? 0.0 : d < FogEnd ? smoothstep(FogStart, FogEnd, d) : 1.0;
    fragColor = vec4(mix(c, FogColor.rgb, nebel * FogColor.a), 1.0);
}
