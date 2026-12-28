#version 150

// Versi 10: mengganti "chrome" panel vanilla (isi abu-abu, garis putih/gelap, kotak slot)
// dengan kaca melengkung. Piksel fungsional (panah furnace, api, model player, dll.) dibiarkan.
//
// Taruh di: src/main/resources/assets/<modid>/shaders/core/liquid_panel.fsh  (timpa yang lama)

#define SAMPLES 24
#define TAU 6.28318530718

uniform sampler2D Sampler0;   // dunia bersih (diambil SEBELUM panel digambar)
uniform sampler2D Sampler1;   // frame yang SUDAH berisi panel vanilla

uniform vec2  ScreenSize;     // px framebuffer
uniform vec4  PanelRect;      // bentuk kaca: x, y, w, h (px framebuffer, origin kiri-BAWAH seperti gl_FragCoord)
uniform vec4  BandRect;       // kotak tempat "pita tepi" dihitung (widget); untuk panel = PanelRect
uniform vec4  CellRect;       // kotak bentuk sel widget (persegi membulat, atau persegi + radius penuh = lingkaran)
uniform vec4  ExcludeRect;    // area yang dilewati (discard); lebar 0 = tidak ada
uniform float CornerRadius;   // px
uniform float BlurRadius;     // px
uniform float Bevel;          // px
uniform float Refraction;     // px
uniform float Dispersion;
uniform float Saturation;
uniform vec4  Tint;           // rgb + kekuatan
uniform float RimStrength;
uniform float RimWidth;       // px
uniform float SpecPower;
uniform vec2  LightDir;       // koordinat GUI (y ke bawah)
uniform float Mode;           // 0 = panel, 1 = kotak slot, 2 = kotak slot bersyarat (Probe harus hitam), 3 = recipe book
uniform vec2  Probe;          // piksel (px framebuffer, origin kiri-bawah) yang dicek untuk Mode 2
uniform vec2  FillProbe;      // widget generik: piksel isi latar tombol (0 = tidak dipakai). Warna isi dibaca dari sini
uniform vec2  TileProbe;      // petak resep: piksel isi petak (0 = bukan petak). Abu-abu 106 = belum bisa dibuat
uniform float BorderBand;     // px: lebar pita tepi panel tempat garis vanilla dihapus
uniform vec4  CellTint;       // overlay sel widget: rgb + kekuatan
uniform vec3  CellStyle;      // x = radius sel (px; 0 = tanpa sel), y = kekuatan rim, z = lebar rim (px)

out vec4 fragColor;

const vec3  FILL_GRAY = vec3(198.0 / 255.0);   // isi panel  #C6C6C6
const float TOL = 2.5 / 255.0;

bool isColor(vec3 a, vec3 b) {
    return all(lessThan(abs(a - b), vec3(TOL)));
}

bool isNeutral(vec3 c) {
    return max(abs(c.r - c.g), abs(c.g - c.b)) < TOL;
}

// abu-abu netral yang dipakai garis/isi panel & slot vanilla: 0, 55, 85, 139, 198, 255
bool isChromeGray(vec3 c) {
    if (!isNeutral(c)) return false;
    float v = c.g;
    return v < TOL
        || abs(v - 55.0 / 255.0) < TOL
        || abs(v - 85.0 / 255.0) < TOL
        || abs(v - 139.0 / 255.0) < TOL
        || abs(v - 198.0 / 255.0) < TOL
        || v > 1.0 - TOL;
}

// tepi merah petak resep yang belum bisa dibuat (dua warna hasil ukur dari screenshot)
bool isRedBorder(vec3 c) {
    return isColor(c, vec3(138.0 / 255.0, 34.0 / 255.0, 34.0 / 255.0))
        || isColor(c, vec3(194.0 / 255.0, 79.0 / 255.0, 79.0 / 255.0));
}

// abu-abu tengah (tanpa hitam/putih): isi gelap, bayangan, dan petak recipe book
bool isMidGray(vec3 c) {
    if (!isNeutral(c)) return false;
    float v = c.g;
    return abs(v - 55.0 / 255.0) < TOL
        || abs(v - 85.0 / 255.0) < TOL
        || abs(v - 139.0 / 255.0) < TOL
        || abs(v - 106.0 / 255.0) < TOL    // petak recipe book (belum bisa dibuat)
        || abs(v - 204.0 / 255.0) < TOL;   // petak recipe book (bisa dibuat)
}

float sdBox(vec2 p, vec2 halfSize) {
    vec2 q = abs(p) - halfSize;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0);
}

float sdRoundBox(vec2 p, vec2 halfSize, float r) {
    vec2 q = abs(p) - halfSize + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float shape(vec2 p) {
    return sdRoundBox(p, PanelRect.zw * 0.5, CornerRadius);
}

// bentuk sel widget (tab, petak, tombol): kotak membulat di dalam BandRect
float cellShape(vec2 p) {
    return sdRoundBox(p, CellRect.zw * 0.5, CellStyle.x);
}

float ign(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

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
    ivec2 ip = ivec2(gl_FragCoord.xy);
    vec3 vanilla = texelFetch(Sampler1, ip, 0).rgb;

    vec2 p = gl_FragCoord.xy - (PanelRect.xy + PanelRect.zw * 0.5);   // origin tengah panel, y ke atas

    vec2 pb = gl_FragCoord.xy - (BandRect.xy + BandRect.zw * 0.5);
    float rectDepth = -sdBox(pb, BandRect.zw * 0.5);   // jarak ke tepi persegi BandRect
    bool inBand = rectDepth < BorderBand;

    // petak resep: isi abu-abu 106 = belum bisa dibuat (tepinya merah), 204 = bisa dibuat
    bool tileMode = TileProbe.x > 0.0;
    bool uncraftable = false;
    if (tileMode) {
        vec3 pf = texelFetch(Sampler1, ivec2(TileProbe), 0).rgb;
        uncraftable = isColor(pf, vec3(106.0 / 255.0));
    }

    bool chrome;
    if (Mode < 0.5) {
        // panel container: isi abu-abu + garis di pita tepi
        chrome = isColor(vanilla, FILL_GRAY) || (inBand && isChromeGray(vanilla));
    } else if (Mode < 1.5) {
        // kotak slot: semua abu-abu netral
        chrome = isChromeGray(vanilla);
    } else if (Mode < 2.5) {
        // kotak bersyarat: hanya jika piksel Probe hitam pekat (mis. kotak player creative)
        vec3 pc = texelFetch(Sampler1, ivec2(Probe), 0).rgb;
        bool probeBlack = (pc.r + pc.g + pc.b) < 3.0 * TOL;
        chrome = probeBlack && isChromeGray(vanilla);
    } else if (Mode < 3.5) {
        // recipe book / widget: isi gelap #373737, bayangan, petak, plus bingkai di pita tepi
        chrome = isColor(vanilla, FILL_GRAY) || (inBand && isChromeGray(vanilla)) || isMidGray(vanilla)
              || (tileMode && inBand && isRedBorder(vanilla));
    } else if (Mode < 4.5) {
        // kolom teks (EditBox): isi hitam pekat dan tepi abu-abu/putih. Warna teks (#E0E0E0, #808080,
        // #707070) tidak termasuk, jadi teks tetap utuh.
        chrome = isColor(vanilla, vec3(0.0))
              || isColor(vanilla, vec3(160.0 / 255.0))
              || isColor(vanilla, vec3(1.0));
    } else if (Mode < 5.5) {
        // tab bulat: di luar lingkaran atau dalam cincin tepinya, semua abu-abu netral (garis vanilla)
        // dihapus; lebih ke dalam hanya isi abu-abu, supaya ikon tidak rusak
        float tsd = cellShape(gl_FragCoord.xy - (CellRect.xy + CellRect.zw * 0.5));
        bool nearEdge = tsd > -BorderBand;
        // piksel di dalam lingkaran yang tidak digambar vanilla (sama persis dengan dunia) juga diisi kaca,
        // supaya lingkaran utuh walau gambar tab vanilla lebih kecil dari lingkaran
        vec3 worldPx = texelFetch(Sampler0, ip, 0).rgb;
        bool undrawn = all(lessThan(abs(vanilla - worldPx), vec3(0.5 / 255.0)));
        chrome = (nearEdge && isChromeGray(vanilla)) || isColor(vanilla, FILL_GRAY) || isMidGray(vanilla)
              || (tsd < 0.0 && undrawn);
    } else if (Mode > 6.5) {
        chrome = true;   // pil kolom teks: ganti semua piksel di dalam kotaknya
    } else {
        // widget generik (mis. tombol ikon di menu utama): piksel yang warnanya sama dengan isi latar tombol
        // (dibaca dari FillProbe) dan garis netral di pita tepi diganti kaca; ikon berwarna dibiarkan
        vec3 fillCol = texelFetch(Sampler1, ivec2(FillProbe), 0).rgb;
        chrome = (FillProbe.x > 0.0 && isColor(vanilla, fillCol)) || (inBand && isNeutral(vanilla));
    }
    if (!chrome) discard;   // piksel fungsional: biarkan

    // area yang sudah ditangani pass lain (mis. bagian tab yang menumpuk panel)
    if (ExcludeRect.z > 0.0) {
        vec2 dx = gl_FragCoord.xy - ExcludeRect.xy;
        if (dx.x >= 0.0 && dx.y >= 0.0 && dx.x < ExcludeRect.z && dx.y < ExcludeRect.w) discard;
    }

    // bentuk panel melengkung
    float sd = shape(p);
    float cover = clamp(0.5 - sd, 0.0, 1.0);
    float depth = max(-sd, 0.0);

    vec2 e = vec2(1.0, 0.0);
    vec2 g = vec2(shape(p + e.xy) - shape(p - e.xy),
                  shape(p + e.yx) - shape(p - e.yx));
    vec2 n = g / max(length(g), 1e-4);   // arah keluar (koordinat GL)

    float t = clamp(depth / max(Bevel, 1.0), 0.0, 1.0);
    float lens = (1.0 - t) * (1.0 - t);
    vec2 offset = n * Refraction * lens;

    vec2 frag = gl_FragCoord.xy;
    float rot = ign(frag) * TAU;
    vec3 glass = sampleGlass(frag + offset * (1.0 + Dispersion),
                             frag + offset,
                             frag + offset * (1.0 - Dispersion),
                             BlurRadius, rot);

    float luma = dot(glass, vec3(0.2126, 0.7152, 0.0722));
    glass = mix(vec3(luma), glass, Saturation);
    glass = mix(glass, Tint.rgb, Tint.a);

    // highlight tepi
    vec2 L = normalize(vec2(LightDir.x, -LightDir.y));   // balik y: GUI ke bawah, GL ke atas
    float facing = dot(n, L);
    float spec = pow(max(facing, 0.0), SpecPower) + 0.55 * pow(max(-facing, 0.0), SpecPower);
    float rimMask = 1.0 - smoothstep(0.0, max(RimWidth, 0.5), depth);
    glass += vec3(spec * rimMask * RimStrength);
    glass += vec3(0.12 * (1.0 - smoothstep(0.0, 1.5, depth)) * RimStrength);

    // piksel di luar bentuk melengkung (sudut) dikembalikan jadi dunia; tepi di-anti-alias
    vec3 world = texelFetch(Sampler0, ip, 0).rgb;
    vec3 result = mix(world, clamp(glass, 0.0, 1.0), cover);

    // sel widget (tab, petak, tombol): kaca bulat DI BAWAH ikon. Hanya piksel "chrome" yang diubah,
    // jadi ikon item yang sudah tergambar tetap tajam.
    if (CellStyle.x > 0.0) {
        vec2 pc = gl_FragCoord.xy - (CellRect.xy + CellRect.zw * 0.5);
        float csd = cellShape(pc);
        float cc = clamp(0.5 - csd, 0.0, 1.0);
        float cdepth = max(-csd, 0.0);
        vec2 cg = vec2(cellShape(pc + e.xy) - cellShape(pc - e.xy),
                       cellShape(pc + e.yx) - cellShape(pc - e.yx));
        vec2 cn = cg / max(length(cg), 1e-4);
        vec3 cellTint = uncraftable ? vec3(0.80, 0.18, 0.18) : CellTint.rgb;
        float cellTintA = uncraftable ? 0.30 : CellTint.a;
        vec3 rimCol = uncraftable ? vec3(1.0, 0.40, 0.40) : vec3(1.0);
        vec3 cell = mix(result, cellTint, cellTintA);
        float cfacing = dot(cn, L);
        float cspec = pow(max(cfacing, 0.0), SpecPower) + 0.55 * pow(max(-cfacing, 0.0), SpecPower);
        float crim = 1.0 - smoothstep(0.0, max(CellStyle.z, 0.5), cdepth);
        cell += rimCol * (cspec * crim * CellStyle.y);
        cell += rimCol * (0.10 * (1.0 - smoothstep(0.0, 1.5, cdepth)) * CellStyle.y);
        result = mix(result, clamp(cell, 0.0, 1.0), cc);
    }

    fragColor = vec4(result, 1.0);
}
