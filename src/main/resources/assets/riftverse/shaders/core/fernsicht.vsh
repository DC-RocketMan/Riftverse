#version 150

in vec3 Position;
in vec4 Color;
in vec3 Normal;

uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 Versatz;
uniform vec2 Kachel;
uniform vec4 Sonne;
uniform float Nah;

out vec3 farbe;
out float fels;
out float weit;
out vec3 ort;

void main() {
    vec3 p = Position + Versatz;
    weit = length(p.xz);
    // Unter den echten Chunks liegt das Netz tiefer und schaut nirgends heraus
    p.y -= 11.0 * (1.0 - smoothstep(Nah * 0.78, Nah * 1.02, weit));
    gl_Position = ProjMat * ModelViewMat * vec4(p, 1.0);

    vec3 n = normalize(Normal);
    // Nah: so hell wie die Flächen von Blöcken im Mittel. Fern: weiches Licht aus der Richtung der Sonne, damit Berge Form haben
    vec3 a = abs(n);
    float block = (a.y + 0.6 * a.x + 0.8 * a.z) / (a.x + a.y + a.z);
    float schein = 0.60 + 0.52 * max(dot(n, Sonne.xyz), 0.0);
    float hell = mix(block, mix(block, schein, Sonne.w), smoothstep(Nah, Nah + 420.0, weit));
    vec3 licht = texelFetch(Sampler2, ivec2(0, 15), 0).rgb;
    farbe = Color.rgb * hell * licht;
    fels = Color.a;
    ort = vec3(Kachel.x + Position.x, Position.y, Kachel.y + Position.z);
}
