package cv.offcash.pos.ui.screens.kelola

import cv.offcash.pos.data.ModeUsaha
import cv.offcash.pos.data.Peran
import cv.offcash.pos.data.Permission
import cv.offcash.pos.data.RoleGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kelompok J Stitch terbaru: grid Kelola per seksi tanpa menghapus/menambah item. */
class MenuKelolaTest {

    private fun rata(mode: ModeUsaha?, peran: Peran?) = menuKelola(mode, peran).flatMap { it.second }

    @Test fun ownerFnbMelihatSemuaItemLama() {
        // 13 item = seluruh item Kelola sebelum desain baru (Pelanggan & Promo dua kartu).
        assertEquals(MenuKelola.entries.toList(), rata(ModeUsaha.FNB, Peran.OWNER))
    }

    @Test fun modeRitelTanpaMeja() {
        val isi = rata(ModeUsaha.RETAIL, Peran.OWNER)
        assertFalse(MenuKelola.BILL_MEJA in isi)
        assertFalse(MenuKelola.KELOLA_MEJA in isi)
        assertEquals(MenuKelola.entries.size - 2, isi.size)
    }

    @Test fun urutanSeksiSesuaiDesain() {
        assertEquals(
            listOf(SeksiKelola.PENJUALAN, SeksiKelola.OPERASIONAL, SeksiKelola.LAPORAN, SeksiKelola.PELANGGAN, SeksiKelola.DATA),
            menuKelola(ModeUsaha.FNB, Peran.OWNER).map { it.first },
        )
    }

    @Test fun guardPeranSamaDenganRoleGuard() {
        for (peran in Peran.entries) {
            val isi = rata(ModeUsaha.FNB, peran)
            assertEquals(RoleGuard.boleh(peran, Permission.LAPORAN_OUTLET_SENDIRI), MenuKelola.LAPORAN in isi)
            assertEquals(RoleGuard.boleh(peran, Permission.TANDAI_CEK_MUTASI), MenuKelola.CEK_MUTASI in isi)
            assertEquals(RoleGuard.boleh(peran, Permission.LAPORAN_SEMUA_OUTLET), MenuKelola.LAPORAN_PAJAK in isi)
            assertEquals(RoleGuard.boleh(peran, Permission.KELOLA_INVENTORI), MenuKelola.PEMBELIAN in isi)
            assertEquals(RoleGuard.boleh(peran, Permission.PENGATURAN_OUTLET), MenuKelola.OUTLET in isi)
            assertEquals(RoleGuard.boleh(peran, Permission.KELOLA_PROMO_PELANGGAN), MenuKelola.PROMO in isi)
            assertEquals(RoleGuard.boleh(peran, Permission.KELOLA_MEJA), MenuKelola.KELOLA_MEJA in isi)
            assertEquals(RoleGuard.boleh(peran, Permission.BACKUP_RESTORE), MenuKelola.BACKUP in isi)
            assertEquals(RoleGuard.boleh(peran, Permission.PENGATURAN_SINKRONISASI), MenuKelola.SINKRONISASI in isi)
            assertTrue(MenuKelola.SHIFT in isi && MenuKelola.PIUTANG in isi)
        }
    }

    @Test fun tidakAdaSeksiKosong() {
        for (peran in Peran.entries + listOf(null)) {
            for (mode in ModeUsaha.entries + listOf(null)) {
                assertTrue(menuKelola(mode, peran).all { it.second.isNotEmpty() })
            }
        }
    }
}
