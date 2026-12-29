package cv.offcash.pos.printer

import cv.offcash.pos.ui.viewmodel.StatusCetak
import cv.offcash.pos.ui.viewmodel.ujiAman
import kotlinx.coroutines.runBlocking
import org.junit.Test

class UjiCetakTest {
    @Test fun gagalDanCobaLagi() = runBlocking {
        check(ujiAman { throw java.io.IOException() } is StatusCetak.Gagal)
        for (alasan in AlasanGagalCetak.entries) {
            check(ujiAman { HasilCetak.Gagal(alasan) } is StatusCetak.Gagal)
        }
        check(ujiAman { HasilCetak.Berhasil } == StatusCetak.Berhasil)
    }
}
