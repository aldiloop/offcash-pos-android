package cv.offcash.pos.ui.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import cv.offcash.pos.ui.navigation.BarNavigasiUtama
import cv.offcash.pos.ui.navigation.Rute
import cv.offcash.pos.ui.theme.OffCashPosTheme
import java.io.File

/**
 * Ukuran layar screenshot = ukuran frame acuan vc9 design-terapan-2026-12-16 (390 x 844 dp) pada
 * mdpi, sehingga PNG hasil render berukuran piksel sama dengan PNG acuan dan bisa dibandingkan
 * berdampingan.
 */
const val QUALIFIER_HP = "w390dp-h844dp-port-mdpi"

/** Bingkai layar tab: isi layar + bottom nav utama, seperti di PosNavHost. */
@Composable
fun BingkaiTab(
    ruteAktif: Rute,
    gelap: Boolean = false,
    pilihan: cv.offcash.pos.data.PilihanTema = cv.offcash.pos.data.PilihanTema(),
    isi: @Composable () -> Unit,
) {
    OffCashPosTheme(gelap = gelap, pilihan = pilihan) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (ruteAktif == Rute.HITUNG_HPP) cv.offcash.pos.ui.theme.RincianAsli(isi) else isi()
                }
                BarNavigasiUtama(
                    ruteAktif = ruteAktif,
                    onKasir = {},
                    onProduk = {},
                    onHpp = {},
                    onLainnya = {},
                    onAkun = {},
                )
            }
        }
    }
}

/** Simpan PNG ke docs/screenshot/app/<nama>.png (hanya saat -PrekamScreenshot=true). */
fun ComposeContentTestRule.rekam(nama: String) {
    val folder = System.getProperty("offcashPos.folderScreenshot") ?: "build/screenshot"
    val file = File(folder, "$nama.png")
    file.parentFile?.mkdirs()
    onRoot().captureRoboImage(file.path)
}
