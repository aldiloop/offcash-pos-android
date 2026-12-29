package cv.offcash.pos.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import cv.offcash.pos.data.PaletTema
import cv.offcash.pos.data.PilihanTema
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val LocalPremium = androidx.compose.runtime.compositionLocalOf { false }

private val SkemaTerang = lightColorScheme(
    primary = TintaUtama,
    onPrimary = PadaTintaUtama,
    primaryContainer = WadahGreige,
    onPrimaryContainer = PadaWadahGreige,
    inversePrimary = PrimerTerbalikTerang,
    secondary = GreigeTua,
    onSecondary = PadaGreigeTua,
    secondaryContainer = WadahGreigeTua,
    onSecondaryContainer = PadaWadahGreigeTua,
    tertiary = BiruFokus,
    onTertiary = PadaBiruFokus,
    tertiaryContainer = WadahBiruFokus,
    onTertiaryContainer = PadaWadahBiruFokus,
    error = MerahGalat,
    onError = PadaMerahGalat,
    errorContainer = WadahMerah,
    onErrorContainer = PadaWadahMerah,
    background = LatarTerang,
    onBackground = PadaLatarTerang,
    // surface sengaja sama dengan latar agar app bar menyatu dengan latar. Warna putih kartu
    // ada di WarnaPos.kartu.
    surface = LatarTerang,
    onSurface = PadaLatarTerang,
    surfaceVariant = PermukaanVarianTerang,
    onSurfaceVariant = PadaPermukaanVarianTerang,
    surfaceTint = LatarTerang,
    inverseSurface = PermukaanTerbalikTerang,
    inverseOnSurface = PadaPermukaanTerbalikTerang,
    outline = GarisTerang,
    outlineVariant = GarisVarianTerang,
    surfaceBright = LatarTerang,
    surfaceDim = WadahPermukaanTertinggiTerang,
    surfaceContainerLowest = WadahPermukaanTerendahTerang,
    surfaceContainerLow = WadahPermukaanRendahTerang,
    surfaceContainer = WadahPermukaanTerang,
    surfaceContainerHigh = WadahPermukaanTinggiTerang,
    surfaceContainerHighest = WadahPermukaanTertinggiTerang,
)

private val SkemaGelap = darkColorScheme(
    primary = HijauUtamaGelap,
    onPrimary = PadaHijauUtamaGelap,
    primaryContainer = WadahHijauGelap,
    onPrimaryContainer = PadaWadahHijauGelap,
    inversePrimary = PrimerTerbalikGelap,
    secondary = OranyeSekunderGelap,
    onSecondary = PadaOranyeSekunderGelap,
    secondaryContainer = WadahOranyeGelap,
    onSecondaryContainer = PadaWadahOranyeGelap,
    tertiary = BiruTersierGelap,
    onTertiary = PadaBiruTersierGelap,
    tertiaryContainer = WadahBiruGelap,
    onTertiaryContainer = PadaWadahBiruGelap,
    error = MerahGalatGelap,
    onError = PadaMerahGalatGelap,
    errorContainer = WadahMerahGelap,
    onErrorContainer = PadaWadahMerahGelap,
    background = LatarGelap,
    onBackground = PadaLatarGelap,
    surface = LatarGelap,
    onSurface = PadaLatarGelap,
    surfaceVariant = PermukaanVarianGelap,
    onSurfaceVariant = PadaPermukaanVarianGelap,
    surfaceTint = LatarGelap,
    inverseSurface = PermukaanTerbalikGelap,
    inverseOnSurface = PadaPermukaanTerbalikGelap,
    outline = GarisGelap,
    outlineVariant = GarisVarianGelap,
    surfaceBright = WadahPermukaanTertinggiGelap,
    surfaceDim = LatarGelap,
    surfaceContainerLowest = WadahPermukaanTerendahGelap,
    surfaceContainerLow = WadahPermukaanRendahGelap,
    surfaceContainer = WadahPermukaanGelap,
    surfaceContainerHigh = WadahPermukaanTinggiGelap,
    surfaceContainerHighest = WadahPermukaanTertinggiGelap,
)

/**
 * Warna di luar peran Material 3: kartu dan warna fungsional. Hijau hanya untuk sukses/lunas/
 * shift terbuka, kuning hanya untuk hal yang perlu tindakan (stok habis/menipis, selisih kas,
 * belum terverifikasi, refund manual), biru hanya untuk terpilih/fokus, merah untuk galat/hapus.
 */
@Immutable
data class WarnaPos(
    val kartu: Color,
    val garisKartu: Color,
    val sukses: Color,
    val suksesWadah: Color,
    val padaSuksesWadah: Color,
    val peringatan: Color,
    val peringatanWadah: Color,
    val padaPeringatanWadah: Color,
    val fokus: Color,
    val fokusWadah: Color,
    val padaFokusWadah: Color,
)

private val WarnaPosTerang = WarnaPos(
    kartu = KartuTerang,
    garisKartu = GarisVarianTerang,
    sukses = HijauSukses,
    suksesWadah = WadahHijauSukses,
    padaSuksesWadah = PadaWadahHijauSukses,
    peringatan = KuningPeringatan,
    peringatanWadah = WadahKuningPeringatan,
    padaPeringatanWadah = PadaWadahKuningPeringatan,
    fokus = BiruFokus,
    fokusWadah = WadahBiruFokus,
    padaFokusWadah = PadaWadahBiruFokus,
)

private val WarnaPosGelap = WarnaPos(
    kartu = KartuGelap,
    garisKartu = GarisVarianGelap,
    sukses = HijauSuksesGelap,
    suksesWadah = WadahHijauSuksesGelap,
    padaSuksesWadah = PadaWadahHijauSuksesGelap,
    peringatan = KuningPeringatanGelap,
    peringatanWadah = WadahKuningPeringatanGelap,
    padaPeringatanWadah = PadaWadahKuningPeringatanGelap,
    fokus = BiruFokusGelap,
    fokusWadah = WadahBiruFokusGelap,
    padaFokusWadah = PadaWadahBiruFokusGelap,
)

val LocalWarnaPos = staticCompositionLocalOf { WarnaPosTerang }

/**
 * Tipografi: font sistem Roboto, tanpa file font tambahan demi ukuran APK. Ukuran memakai `sp`
 * agar mengikuti font besar sistem (R37-AC5). Semua gaya memakai angka tabular ("tnum") supaya
 * kolom nominal Rupiah rata dan tidak bergeser saat berubah.
 */
private const val ANGKA_TABULAR = "tnum"
private val Dasar = Typography()
private fun TextStyle.tabular() = copy(fontFeatureSettings = ANGKA_TABULAR)

val TipografiOffCashPos = Typography(
    displayLarge = Dasar.displayLarge.tabular(),
    displayMedium = Dasar.displayMedium.tabular(),
    displaySmall = Dasar.displaySmall.copy(fontWeight = FontWeight.SemiBold).tabular(),
    headlineLarge = Dasar.headlineLarge.copy(fontWeight = FontWeight.SemiBold).tabular(),
    headlineMedium = Dasar.headlineMedium.copy(fontWeight = FontWeight.SemiBold).tabular(),
    headlineSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.3).sp).tabular(),
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp).tabular(),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.15.sp).tabular(),
    titleSmall = Dasar.titleSmall.copy(fontWeight = FontWeight.SemiBold).tabular(),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.15.sp).tabular(),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp).tabular(),
    bodySmall = Dasar.bodySmall.tabular(),
    labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp).tabular(),
    labelMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp).tabular(),
    labelSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp).tabular(),
)

/**
 * Gaya nominal uang: tebal + angka tabular. Dipakai untuk total checkout/keranjang dan harga.
 */
object GayaUang {
    val totalBesar = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = (-0.5).sp, fontFeatureSettings = ANGKA_TABULAR)
    val totalSedang = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = (-0.25).sp, fontFeatureSettings = ANGKA_TABULAR)
    val nominal = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 24.sp, fontFeatureSettings = ANGKA_TABULAR)
}

/**
 * Bentuk (terapan 2026-12-16): elemen kecil 8, chip/tombol 12–14, kartu 16, lembar/dialog 20.
 * Bukan pill (999) kecuali switch dan badge kecil.
 */
val BentukOffCashPos = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

/** Radius kartu & tombol bersama agar layar tidak memakai angka satu-off. */
object RadiusPos {
    val chip = 24.dp
    val tombol = 10.dp
    val kartu = 10.dp
    val lembar = 20.dp
}

/**
 * Tema Material 3 OffCash POS: default TERANG, tema gelap hanya aktif bila pengguna
 * mengaktifkannya di Pengaturan — tidak mengikuti pengaturan sistem HP. Warna dinamis
 * (Material You) sengaja tidak dipakai agar identitas warna konsisten di semua HP.
 */
@Composable
fun OffCashPosTheme(
    gelap: Boolean = false,
    pilihan: PilihanTema = PilihanTema(),
    content: @Composable () -> Unit,
) {
    val malam = gelap || pilihan.palet == PaletTema.MIDNIGHT
    val dasar = if (malam) SkemaGelap else SkemaTerang
    val warnaDasar = if (malam) WarnaPosGelap else WarnaPosTerang
    val kustom = pilihan.palet != PaletTema.ASLI || malam
    val utama = warnaAksen(pilihan.utama, malam)
    val pendukung = warnaAksen(pilihan.pendukung, malam)
    val bahan = if (malam) paletPermukaan[PaletTema.MIDNIGHT] else paletPermukaan[pilihan.palet]
    val latar = bahan?.latar ?: lerp(Color.White, utama, .06f)
    val kartu = bahan?.kartu ?: Color.White
    val garis = bahan?.garis ?: lerp(Color.White, utama, .15f)
    val skema = if (!kustom) dasar else dasar.copy(
        primary = utama, onPrimary = if (malam) Color.Black else Color.White,
        secondary = pendukung, onSecondary = if (malam) Color.Black else Color.White,
        primaryContainer = lerp(kartu, utama, .16f),
        onPrimaryContainer = dasar.onSurface,
        secondaryContainer = lerp(kartu, pendukung, .14f),
        onSecondaryContainer = dasar.onSurface,
        background = latar, surface = latar, surfaceTint = utama,
        onSurface = bahan?.tinta ?: dasar.onSurface,
        onBackground = bahan?.tinta ?: dasar.onBackground,
        surfaceContainer = kartu, surfaceContainerLow = kartu,
        surfaceContainerLowest = kartu,
        surfaceContainerHigh = lerp(kartu, utama, .06f),
        surfaceContainerHighest = lerp(kartu, utama, .10f),
        surfaceVariant = lerp(kartu, utama, .10f),
        outlineVariant = garis,
    )
    CompositionLocalProvider(
        LocalWarnaPos provides if (kustom) warnaDasar.copy(kartu = kartu, garisKartu = garis) else warnaDasar,
        LocalPilihanTema provides pilihan,
    ) {
        MaterialTheme(
            colorScheme = skema,
            typography = TipografiOffCashPos,
            shapes = BentukOffCashPos,
            content = content,
        )
    }
}


/** Pastikan teks tombol minimal WCAG AA, termasuk warna Custom yang sangat terang/gelap. */
internal fun warnaAksen(rgb: Int, malam: Boolean): Color {
    var warna = Color(0xFF000000L or rgb.toLong())
    if (malam) {
        while ((warna.luminance() + .05f) / (Color(0xFF23283C).luminance() + .05f) < 4.5f) warna = lerp(warna, Color.White, .12f)
    } else {
        while (1.05f / (warna.luminance() + .05f) < 4.5f) warna = lerp(warna, Color.Black, .12f)
    }
    return warna
}

val LocalPilihanTema = staticCompositionLocalOf { PilihanTema() }
val LocalSimpanTema = staticCompositionLocalOf<((PilihanTema) -> Unit)?> { null }

private data class Permukaan(val latar: Color, val kartu: Color, val garis: Color, val tinta: Color)
private val paletPermukaan = mapOf(
    PaletTema.ASLI to Permukaan(Color(0xFFF4F3EF), Color(0xFFFFFDF9), Color(0xFFDADBD3), Color(0xFF20221E)),
    PaletTema.COFFEE to Permukaan(Color(0xFFF2E7D8), Color(0xFFFFFAF1), Color(0xFFD8C7B5), Color(0xFF33251D)),
    PaletTema.EMERALD to Permukaan(Color(0xFFEDF2DF), Color(0xFFFBFCF5), Color(0xFFCDD9B9), Color(0xFF252E20)),
    PaletTema.SUNSET to Permukaan(Color(0xFFF6E8E1), Color(0xFFFFF9F5), Color(0xFFE2C8BC), Color(0xFF382721)),
    PaletTema.STRAWBERRY to Permukaan(Color(0xFFF5E6EC), Color(0xFFFFF8FA), Color(0xFFDFC6D2), Color(0xFF39252C)),
    PaletTema.LAVENDER to Permukaan(Color(0xFFEFEBF6), Color(0xFFFCFAFF), Color(0xFFD5CEE4), Color(0xFF2E283B)),
    PaletTema.CANDY to Permukaan(Color(0xFFEEEDD9), Color(0xFFFFFDF2), Color(0xFFD4D0B1), Color(0xFF30301D)),
    PaletTema.MIDNIGHT to Permukaan(Color(0xFF20211F), Color(0xFF2B2D29), Color(0xFF4D5149), Color(0xFFF1F1EA)),
)

// Laporan dan HPP menggunakan permukaan versi asli pada palet bawaan.
internal val LocalRincianAsli = staticCompositionLocalOf { false }

@Composable
internal fun RincianAsli(isi: @Composable () -> Unit) {
    val skema = MaterialTheme.colorScheme
    val asli = LocalPilihanTema.current.palet == PaletTema.ASLI && skema.background.luminance() > .5f
    val tinta = Color(0xFF1C1B18)
    val latar = Color(0xFFF4F2ED)
    val garis = Color(0xFFE5E1D7)
    val warna = LocalWarnaPos.current
    CompositionLocalProvider(
        LocalRincianAsli provides true,
        LocalWarnaPos provides if (asli) warna.copy(kartu = Color.White, garisKartu = garis) else warna,
    ) {
        MaterialTheme(colorScheme = if (!asli) skema else skema.copy(
            primary = tinta, onPrimaryContainer = tinta, onSecondaryContainer = tinta,
            surface = latar, background = latar, surfaceTint = latar, onSurface = tinta, onBackground = tinta,
            onSurfaceVariant = Color(0xFF6D6960), outlineVariant = garis, outline = Color(0xFFDAD5CA),
        ), content = isi)
    }
}
