package cv.offcash.pos.data

/** Nilai warna RGB 24-bit, disimpan terpisah dari database transaksi. */
enum class PaletTema(val label: String, val utama: Int, val pendukung: Int) {
    ASLI("Monochrome", 0x20221E, 0x4A463E),
    CANDY("Olive", 0x62652C, 0x62652C),
    OCEAN("Ocean Blue", 0x125BC3, 0x007AAA),
    EMERALD("Matcha", 0x436821, 0x436821),
    LAVENDER("Lavender", 0x665087, 0x665087),
    STRAWBERRY("Berry", 0x922F57, 0x922F57),
    SUNSET("Terracotta", 0xA1412B, 0xA1412B),
    COFFEE("Latte", 0x815437, 0x815437),
    MIDNIGHT("Dark", 0xE1E8D8, 0xE1E8D8),
    CUSTOM("Custom", 0x3660B9, 0xA33991),
}

// Selalu simpan nama enum. OCEAN lama tetap terbaca jika sudah dipilih.
val paletC2 = listOf(
    PaletTema.ASLI, PaletTema.COFFEE, PaletTema.EMERALD, PaletTema.SUNSET,
    PaletTema.STRAWBERRY, PaletTema.LAVENDER, PaletTema.CANDY, PaletTema.MIDNIGHT,
)

enum class Bingkai { TANPA, NATAL, SALJU, API }

data class PilihanTema(
    val palet: PaletTema = PaletTema.ASLI,
    val customUtama: Int = PaletTema.CUSTOM.utama,
    val customPendukung: Int = PaletTema.CUSTOM.pendukung,
    val bingkai: Bingkai = Bingkai.TANPA,
) {
    val utama: Int get() = if (palet == PaletTema.CUSTOM) customUtama else palet.utama
    val pendukung: Int get() = if (palet == PaletTema.CUSTOM) customPendukung else palet.pendukung
    companion object {
        fun dariSimpanan(nama: String?, utama: Int?, pendukung: Int?, bingkai: String? = null) = PilihanTema(
            PaletTema.entries.firstOrNull { it.name == nama } ?: PaletTema.ASLI,
            utama?.takeIf { it in 0..0xFFFFFF } ?: PaletTema.CUSTOM.utama,
            pendukung?.takeIf { it in 0..0xFFFFFF } ?: PaletTema.CUSTOM.pendukung,
            Bingkai.entries.firstOrNull { it.name == bingkai } ?: Bingkai.TANPA,
        )
        fun parseHex(teks: String): Int? = teks.trim().removePrefix("#")
            .takeIf { it.length == 6 && it.all { c -> c in "0123456789abcdefABCDEF" } }
            ?.toIntOrNull(16)
    }
}
