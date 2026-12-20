package cv.offcash.pos.ui.screenshot

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import cv.offcash.pos.data.ModeUsaha
import cv.offcash.pos.data.Peran
import cv.offcash.pos.ui.navigation.Rute
import cv.offcash.pos.ui.navigation.Sesi
import cv.offcash.pos.ui.screens.auth.AkunIsi
import cv.offcash.pos.ui.screens.kelola.KelolaIsi
import cv.offcash.pos.ui.screens.kelola.menuKelola
import cv.offcash.pos.ui.screens.outlet.PengaturanStrukIsi
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Acuan: design-fresh-stitch/kelola.png (design fresh ML AI Code, bukan design 104 layar). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = QUALIFIER_HP, application = Application::class)
class KelolaScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun kelola() {
        compose.setContent {
            BingkaiTab(Rute.KELOLA) {
                KelolaIsi(
                    seksiMenu = menuKelola(ModeUsaha.FNB, Peran.OWNER),
                    namaOutlet = "aldi store",
                    onMenu = {},
                )
            }
        }
        compose.rekam("kelola")
    }
}

/** Acuan: design-fresh-stitch/akun.png + akun-tema-gelap.png. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = QUALIFIER_HP, application = Application::class)
class AkunScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val sesi = Sesi(userId = "demo-owner", nama = "Pemilik", peran = Peran.OWNER, outletId = "outlet-demo")

    @Test
    fun akun() {
        compose.setContent {
            BingkaiTab(Rute.AKUN) {
                AkunIsi(
                    sesi = sesi,
                    peran = Peran.OWNER,
                    namaOutlet = "aldi store",
                    modeGelap = false,
                    onModeGelap = {},
                    onGantiPin = {},
                    onBantuan = {},
                    onPengaturan = {},
                    onKunciLayar = {},
                    onKeluar = {},
                    onKodeAktivasi = {},
                )
            }
        }
        compose.rekam("akun")
    }

    @Test
    fun akunTemaGelap() {
        compose.setContent {
            BingkaiTab(Rute.AKUN, gelap = true) {
                AkunIsi(
                    sesi = sesi,
                    peran = Peran.OWNER,
                    namaOutlet = "aldi store",
                    modeGelap = true,
                    onModeGelap = {},
                    onGantiPin = {},
                    onBantuan = {},
                    onPengaturan = {},
                    onKunciLayar = {},
                    onKeluar = {},
                    onKodeAktivasi = {},
                )
            }
        }
        compose.rekam("akun-tema-gelap")
    }
}

/** Acuan: design-terapan-2026-12-16/06-pengaturan-struk.png. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = QUALIFIER_HP, application = Application::class)
class PengaturanStrukScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun pengaturanStruk() {
        compose.setContent {
            BingkaiTab(Rute.KELOLA) {
                PengaturanStrukIsi(
                    namaToko = "aldi store",
                    ubahNamaToko = {},
                    alamat = "",
                    ubahAlamat = {},
                    namaKasir = "Aldi",
                    ubahNamaKasir = {},
                    pesanBawah = "Terima kasih sudah berbelanja.",
                    ubahPesanBawah = {},
                    onKembali = {},
                    onSimpan = {},
                )
            }
        }
        compose.rekam("pengaturan-struk")
    }
}
