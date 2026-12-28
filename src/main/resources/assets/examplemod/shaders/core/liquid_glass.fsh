#version 150

// Liquid glass: blur + refraksi di tepi (lensing) + dispersi warna + highlight rim.
// Taruh di: src/main/resources/assets/<modid>/shaders/core/liquid_glass.fsh

#define SAMPLES 24
#define TAU 6.28318530718

uniform sampler2D Sampler0;      // hasil capture framebuffer (dunia di belakang GUI)

uniform vec2  ScreenSize;        // ukuran framebuffer (px)
uniform vec2  PanelSize;         // ukuran panel (px framebuffer)
uniform float CornerRadius;      // radius sudut (px)
uniform float BlurRadius;        // radius blur (px)
uniform float Bevel;             // lebar zona lengkung di tepi (px)
uniform float Refraction;        // kuat pembelokan di tepi (px). >0 cembung, <0 cekung
uniform float Dispersion;        // pemisahan RGB di tepi (0..1)
uniform float Saturation;        // 1.0 = normal
uniform vec4  Tint;              // rgb + kekuatan
uniform float RimStrength;
uniform float RimWidth;          // px
uniform float SpecPower;
uniform vec2  LightDir;          // arah cahaya (koordinat panel, y ke bawah)

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

float sdRoundBox(vec2 p, vec2 halfSize, float r) {
    vec2 q = abs(p) - halfSize + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float shape(vec2 p) {
    return sdRoundBox(p, PanelSize * 0.5, CornerRadius);
}

// noise untuk memutar pola sampling per-pixel (menyamarkan banding)
float ign(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

// Blur pola Vogel-disk. Tiap kanal (R/G/B) diambil dari posisi sedikit berbeda -> dispersi.
vec3 sampleGlass(vec2 pR, vec2 pG, vec2 pB, float radius, float rot) {
    vec3 acc = vec3(0.0);
    vec2 texel = 0.5 / ScreenSize;
    for (int i = 0; i < SAMPLES; i++) {
        float fi = float(i) + 0.5;
        float r = sqrt(fi / float(SAMPLES)) * radius;
        float a = fi * 2.39996323 + rot;
        vec2 o = vec2(cos(a), sin(a)) * r;
        acc.r += texture(Sampler0, clamp((pR + o) / ScreenSize, texel, 1.0 - texel)).r;
        acc.g += texture(Sampler0, clamp((pG + o) / ScreenSize, texel, 1.0 - texel)).g;
        acc.b += texture(Sampler0, clamp((pB + o) / ScreenSize, texel, 1.0 - texel)).b;
    }
    return acc / float(SAMPLES);
}

void main() {
    // posisi lokal dalam panel (px, origin tengah, y ke bawah)
    vec2 local = texCoord0 * PanelSize;
    vec2 p = local - PanelSize * 0.5;

    float sd = shape(p);
    float alpha = clamp(0.5 - sd, 0.0, 1.0);   // anti-alias 1px
    if (alpha <= 0.0) discard;

    float depth = max(-sd, 0.0);               // jarak ke tepi, ke arah dalam

    // normal tepi (arah keluar) dari gradien SDF
    vec2 e = vec2(1.0, 0.0);
    vec2 g = vec2(shape(p + e.xy) - shape(p - e.xy),
                  shape(p + e.yx) - shape(p - e.yx));
    vec2 n = g / max(length(g), 1e-4);

    // profil lensa: kuat di tepi, hilang di bagian dalam
    float t = clamp(depth / max(Bevel, 1.0), 0.0, 1.0);
    float lens = (1.0 - t) * (1.0 - t);
    // y panel ke bawah, y gl_FragCoord ke atas -> balik y
    vec2 offset = vec2(n.x, -n.y) * Refraction * lens;

    vec2 frag = gl_FragCoord.xy;
    float rot = ign(frag) * TAU;
    vec3 col = sampleGlass(frag + offset * (1.0 + Dispersion),
                           frag + offset,
                           frag + offset * (1.0 - Dispersion),
                           BlurRadius, rot);

    // saturasi + tint "frost"
    float luma = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(vec3(luma), col, Saturation);
    col = mix(col, Tint.rgb, Tint.a);

    // highlight tepi: terang di sisi yang menghadap cahaya, redup di sisi seberangnya
    vec2 L = normalize(LightDir);
    float facing = dot(n, L);
    float spec = pow(max(facing, 0.0), SpecPower) + 0.55 * pow(max(-facing, 0.0), SpecPower);
    float rimMask = 1.0 - smoothstep(0.0, max(RimWidth, 0.5), depth);
    col += vec3(spec * rimMask * RimStrength);

    // garis tipis di pinggir
    col += vec3(0.16 * (1.0 - smoothstep(0.0, 1.5, depth)) * RimStrength);

    fragColor = vec4(clamp(col, 0.0, 1.0), alpha * vertexColor.a);
}
