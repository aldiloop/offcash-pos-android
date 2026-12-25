package cv.offcash.pos.util

/** Kebijakan lokal untuk kode yang telah diverifikasi. Hak peran tetap diperiksa terpisah. */
internal enum class Fitur {
    KASIR, BARCODE, PRODUK_STOK, STRUK, LAPORAN_DASAR, BACKUP_LOKAL,
    HPP_RESEP, LAPORAN_LANJUT, MEJA, MULTI_OUTLET, SYNC, TEMA_CUSTOM,
    RIWAYAT, EKSPOR, REKONSILIASI
}

internal fun Aktivasi.IsiKode.boleh(
    fitur: Fitur, hari: Long, sekarangMs: Long, tertinggiMs: Long?
): Boolean {
    when (fitur) {
        Fitur.RIWAYAT, Fitur.EKSPOR, Fitur.BACKUP_LOKAL, Fitur.STRUK, Fitur.REKONSILIASI -> return true
        else -> Unit
    }
    val status = Aktivasi.statusMasa(false, berlakuSampaiHari, terbitHari, hari, sekarangMs, tertinggiMs)
    if (!Aktivasi.bolehPenjualan(status) || hari < terbitHari - 1) return false
    return when (fitur) {
        Fitur.KASIR, Fitur.BARCODE, Fitur.PRODUK_STOK, Fitur.LAPORAN_DASAR -> true
        Fitur.HPP_RESEP, Fitur.LAPORAN_LANJUT, Fitur.MEJA, Fitur.MULTI_OUTLET, Fitur.SYNC, Fitur.TEMA_CUSTOM ->
            paket == Aktivasi.Paket.PREMIUM || paket == Aktivasi.Paket.WARISAN_V2
        else -> false
    }
}
