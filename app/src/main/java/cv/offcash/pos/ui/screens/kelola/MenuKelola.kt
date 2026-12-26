package cv.offcash.pos.ui.screens.kelola

import cv.offcash.pos.data.ModeUsaha
import cv.offcash.pos.data.Peran
import cv.offcash.pos.data.Permission
import cv.offcash.pos.data.RoleGuard

/** Seksi grid Kelola (desain Stitch terbaru kelompok J), urut tampil. */
enum class SeksiKelola { PENJUALAN, OPERASIONAL, LAPORAN, PELANGGAN, DATA }

/** Keep every real feature and put frequent tasks first (approved handset list). */
enum class MenuKelola(val seksi: SeksiKelola) {
    LAPORAN(SeksiKelola.PENJUALAN),
    CEK_MUTASI(SeksiKelola.PENJUALAN),
    PIUTANG(SeksiKelola.PENJUALAN),
    SHIFT(SeksiKelola.OPERASIONAL),
    BILL_MEJA(SeksiKelola.OPERASIONAL),
    KELOLA_MEJA(SeksiKelola.OPERASIONAL),
    PEMBELIAN(SeksiKelola.OPERASIONAL),
    OUTLET(SeksiKelola.LAPORAN),
    LAPORAN_PAJAK(SeksiKelola.LAPORAN),
    PELANGGAN(SeksiKelola.PELANGGAN),
    PROMO(SeksiKelola.PELANGGAN),
    SINKRONISASI(SeksiKelola.DATA),
    BACKUP(SeksiKelola.DATA),
}

/** Guard peran & mode usaha per item (sama dengan aturan Kelola sebelumnya). */
fun bolehTampil(menu: MenuKelola, mode: ModeUsaha?, peran: Peran?): Boolean = when (menu) {
    MenuKelola.CEK_MUTASI -> RoleGuard.boleh(peran, Permission.TANDAI_CEK_MUTASI)
    MenuKelola.PIUTANG -> true
    MenuKelola.BILL_MEJA -> mode == ModeUsaha.FNB
    MenuKelola.KELOLA_MEJA -> mode == ModeUsaha.FNB && RoleGuard.boleh(peran, Permission.KELOLA_MEJA)
    MenuKelola.LAPORAN -> RoleGuard.boleh(peran, Permission.LAPORAN_OUTLET_SENDIRI)
    MenuKelola.LAPORAN_PAJAK -> RoleGuard.boleh(peran, Permission.LAPORAN_SEMUA_OUTLET)
    MenuKelola.SHIFT -> true
    MenuKelola.PEMBELIAN -> RoleGuard.boleh(peran, Permission.KELOLA_INVENTORI)
    MenuKelola.OUTLET -> RoleGuard.boleh(peran, Permission.PENGATURAN_OUTLET)
    MenuKelola.PELANGGAN, MenuKelola.PROMO -> RoleGuard.boleh(peran, Permission.KELOLA_PROMO_PELANGGAN)
    MenuKelola.SINKRONISASI -> RoleGuard.boleh(peran, Permission.PENGATURAN_SINKRONISASI)
    MenuKelola.BACKUP -> RoleGuard.boleh(peran, Permission.BACKUP_RESTORE)
}

/** Menu Kelola per seksi; seksi tanpa item yang boleh tampil tidak ikut. */
fun menuKelola(mode: ModeUsaha?, peran: Peran?): List<Pair<SeksiKelola, List<MenuKelola>>> =
    SeksiKelola.entries.mapNotNull { seksi ->
        val isi = MenuKelola.entries.filter { it.seksi == seksi && bolehTampil(it, mode, peran) }
        if (isi.isEmpty()) null else seksi to isi
    }
