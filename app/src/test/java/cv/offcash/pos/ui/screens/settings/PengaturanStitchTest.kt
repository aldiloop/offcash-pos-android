package cv.offcash.pos.ui.screens.settings

import cv.offcash.pos.R
import cv.offcash.pos.printer.OpsiCetak
import cv.offcash.pos.ui.viewmodel.StatusCetak
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kelompok M Stitch terbaru: Printer (uji cetak sticky, lebar kertas) dan Sinkronisasi (tombol utama sticky). */
class PengaturanStitchTest {

    @Test fun tesCetakButuhPrinterTerpilih() {
        assertFalse(bolehTesCetak(dipilih = false, status = StatusCetak.Diam))
        assertTrue(bolehTesCetak(dipilih = true, status = StatusCetak.Diam))
        assertTrue(bolehTesCetak(dipilih = true, status = StatusCetak.Berhasil))
    }

    @Test fun tesCetakNonaktifSaatMencetak() {
        assertFalse(bolehTesCetak(dipilih = true, status = StatusCetak.Mencetak))
    }

    @Test fun keteranganProfilIkutLebarKertas() {
        assertEquals(R.string.printer_profil_58, keteranganProfil(OpsiCetak.KOLOM_58MM))
        assertEquals(R.string.printer_profil_80, keteranganProfil(OpsiCetak.KOLOM_80MM))
        assertNull(keteranganProfil(40))
    }

    @Test fun tombolUtamaSinkronisasi() {
        assertEquals(AksiUtamaSync.AKTIFKAN, aksiUtamaSync(aktif = false))
        assertEquals(AksiUtamaSync.SINKRONKAN, aksiUtamaSync(aktif = true))
    }
}
