package com.example.examplemod.client.glass;

/**
 * Parameter tampilan liquid glass.
 * Semua ukuran dalam "GUI pixel" (otomatis dikali GUI scale saat digambar).
 */
public class GlassStyle {

    /** Radius sudut. */
    public float cornerRadius = 22f;
    /** Radius blur background. */
    public float blurRadius = 9f;
    /** Lebar zona lengkung di tepi tempat refraksi terjadi. */
    public float bevel = 12f;
    /** Kuat pembelokan di tepi. Positif = cembung (seperti tetesan), negatif = cekung. */
    public float refraction = 10f;
    /** Pemisahan warna RGB di tepi (0..1). */
    public float dispersion = 0.22f;
    /** 1.0 = normal, >1 lebih pekat warnanya. */
    public float saturation = 1.35f;

    /** Tint frost: warna + kekuatan. */
    public float tintR = 1f, tintG = 1f, tintB = 1f, tintStrength = 0.10f;

    /** Kecerahan highlight di tepi. */
    public float rimStrength = 0.85f;
    /** Lebar highlight tepi. */
    public float rimWidth = 3f;
    /** Makin besar = highlight makin sempit/tajam. */
    public float specPower = 3f;
    /** Arah cahaya (radian, y ke bawah). -135° = dari kiri-atas. */
    public float lightAngle = (float) Math.toRadians(-135);

    /** Opasitas keseluruhan (0..1), berguna untuk animasi fade in. */
    public float opacity = 1f;
}
