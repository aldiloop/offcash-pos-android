package cv.offcash.pos.data

/** Nilai warna RGB 24-bit, disimpan terpisah dari database transaksi. */
enum class PaletTema(val label: String, val utama: Int, val pendukung: Int) {
    ASLI("OffCash Original", 0x1C1B18, 0x4A463E),
    CANDY("Candy Pop", 0x733ED4, 0xCB287C),
    OCEAN("Ocean Blue", 0x125BC3, 0x007AAA),
    EMERALD("Emerald", 0x007356, 0x07836D),
    LAVENDER("Lavender", 0x7143BB, 0x9051BE),
    STRAWBERRY("Strawberry", 0xC72B64, 0xCE456B),
    SUNSET("Sunset", 0xB63E13, 0xC35400),
    COFFEE("Coffee", 0x714534, 0x97613F),
    MIDNIGHT("Midnight", 0x514595, 0x30345B),
    CUSTOM("Custom", 0x3660B9, 0xA33991),
}

data class PilihanTema(
    val palet: PaletTema = PaletTema.ASLI,
    val customUtama: Int = PaletTema.CUSTOM.utama,
    val customPendukung: Int = PaletTema.CUSTOM.pendukung,
) {
    val utama: Int get() = if (palet == PaletTema.CUSTOM) customUtama else palet.utama
    val pendukung: Int get() = if (palet == PaletTema.CUSTOM) customPendukung else palet.pendukung
    companion object {
        fun dariSimpanan(nama: String?, utama: Int?, pendukung: Int?) = PilihanTema(
            PaletTema.entries.firstOrNull { it.name == nama } ?: PaletTema.ASLI,
            utama?.takeIf { it in 0..0xFFFFFF } ?: PaletTema.CUSTOM.utama,
            pendukung?.takeIf { it in 0..0xFFFFFF } ?: PaletTema.CUSTOM.pendukung,
        )
        fun parseHex(teks: String): Int? = teks.trim().removePrefix("#")
            .takeIf { it.length == 6 && it.all { c -> c in "0123456789abcdefABCDEF" } }
            ?.toIntOrNull(16)
    }
}
