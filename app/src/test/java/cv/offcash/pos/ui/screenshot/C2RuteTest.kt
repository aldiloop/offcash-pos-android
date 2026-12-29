package cv.offcash.pos.ui.screenshot

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.unit.dp
import cv.offcash.pos.ui.screens.kasir.InputTunai
import cv.offcash.pos.ui.screens.kasir.SelisihTunai
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import cv.offcash.pos.data.*
import cv.offcash.pos.ui.screens.kelola.KelolaIsi
import cv.offcash.pos.ui.screens.kelola.menuKelola
import cv.offcash.pos.ui.navigation.Rute
import cv.offcash.pos.ui.screens.auth.LoginIsi
import cv.offcash.pos.ui.screens.bantuan.BantuanScreen
import cv.offcash.pos.ui.screens.bantuan.ChangelogScreen
import cv.offcash.pos.ui.screens.onboarding.OnboardingIsi
import cv.offcash.pos.ui.theme.OffCashPosTheme
import cv.offcash.pos.ui.viewmodel.LoginState
import cv.offcash.pos.ui.viewmodel.OnboardingState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-port-mdpi", application = Application::class)
class C2RuteTest {
    @get:Rule val compose = createComposeRule()

    @Test fun awal() {
        var pulih = false
        var lanjut = false
        compose.setContent {
            OffCashPosTheme {
                OnboardingIsi(OnboardingState(mode = ModeUsaha.FNB), { pulih = true }, {},
                    { lanjut = true }, {}, {}, {}, {})
            }
        }
        compose.rekam("onboarding-360")
        compose.onNodeWithText("Lanjut").assertIsDisplayed().performClick()
        compose.onNodeWithText("Pindah HP", substring = true).assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(true, lanjut && pulih) }
    }

    @Test @Config(qualifiers = "w360dp-h640dp-port-mdpi")
    fun masukPendek() {
        val u = User("uji", null, "Kedai Uji", Peran.OWNER, createdAt = 0, updatedAt = 0)
        var angka = ' '
        compose.setContent {
            OffCashPosTheme {
                LoginIsi(LoginState(listOf(u), u), {}, {}, { angka = it }, {}, {}, {})
            }
        }
        compose.onNodeWithText("9").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals('9', angka) }
        compose.rekam("masuk-pendek")
    }

    @Test fun bantuan() {
        compose.setContent { OffCashPosTheme { BantuanScreen({}, {}) } }
        compose.rekam("bantuan-360")
    }

    @Test fun perubahan() {
        compose.setContent { OffCashPosTheme { ChangelogScreen({}) } }
        compose.rekam("perubahan-360")
    }

    @Test fun inputTunai() {
        val uang = androidx.compose.runtime.mutableStateOf<Long?>(null)
        compose.setContent {
            OffCashPosTheme {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InputTunai(uang.value, 39_000, true, { uang.value = it.toLongOrNull() }, { uang.value = it })
                    uang.value?.let { SelisihTunai(it, 39_000) }
                }
            }
        }
        compose.onNodeWithText("5").performClick()
        compose.onNodeWithText("00").performClick()
        compose.onNodeWithText("00").performClick()
        compose.onNodeWithText("Rp11.000").assertIsDisplayed()
        compose.rekam("tunai-input-360")
        compose.onNodeWithText("Uang pas").performClick()
        compose.runOnIdle { assertEquals(39_000L, uang.value) }
    }

    @Test fun bingkaiKelola() {
        val pilihan = androidx.compose.runtime.mutableStateOf(PilihanTema())
        compose.setContent {
            OffCashPosTheme(pilihan = pilihan.value) {
                KelolaIsi(menuKelola(ModeUsaha.FNB, Peran.OWNER), "Kedai Uji", {})
            }
        }
        for (b in Bingkai.entries) {
            compose.runOnIdle { pilihan.value = PilihanTema(bingkai = b) }
            compose.waitForIdle()
            compose.rekam("kelola-" + b.name.lowercase())
        }
    }

    @Test fun aksesKasir() {
        assertEquals(46, Rute.entries.map { it.path }.distinct().size)
        for (r in listOf(Rute.PRODUK_BARU, Rute.HITUNG_HPP, Rute.PEMBAYARAN, Rute.SINKRONISASI)) {
            assertEquals(false, r.boleh(Peran.CASHIER))
            assertEquals(false, r.boleh(null))
        }
    }

    @Test fun meja() {
        val daftar = listOf(
            cv.offcash.pos.data.dao.RingkasanMeja("a", 1, "Teras", StatusMeja.EMPTY, null, 0, null),
            cv.offcash.pos.data.dao.RingkasanMeja("b", 2, "Dalam", StatusMeja.OCCUPIED, "uji", 39_000, 0),
        )
        var buka = ""
        compose.setContent {
            OffCashPosTheme {
                androidx.compose.runtime.CompositionLocalProvider(cv.offcash.pos.ui.theme.LocalPremium provides true) {
                    cv.offcash.pos.ui.screens.meja.GridMeja(daftar, androidx.compose.ui.Modifier, 600_000) { buka = it }
                }
            }
        }
        compose.rekam("meja-filter")
        compose.onAllNodesWithText("Terisi")[0].performClick()
        compose.onNodeWithText("Teras").assertDoesNotExist()
        compose.onNodeWithText("Dalam").performClick()
        compose.runOnIdle { assertEquals("b", buka) }
    }

    @Test fun bukaStrukTerpilih() {
        val waktu = 1797811200000L
        val data = listOf("123", "456").map { id ->
            Order(id = id, outletId = "uji", nomorStruk = "POS$id", status = StatusOrder.PAID, total = 39_000,
                createdAt = waktu, updatedAt = waktu, dibayarPada = waktu)
        }
        var buka = ""
        compose.setContent {
            OffCashPosTheme {
                cv.offcash.pos.ui.screens.kasir.RiwayatIsi(data, {}, { buka = it }, {}, {})
            }
        }
        compose.onNodeWithText("Cari nomor struk").performTextReplacement("456")
        compose.onNodeWithText("POS123").assertDoesNotExist()
        compose.rekam("riwayat-360")
        compose.onNodeWithText("POS456").performClick()
        compose.runOnIdle { assertEquals("456", buka) }
    }

    @Test fun batasHariStruk() {
        val zona = java.time.ZoneId.of("Asia/Jakarta")
        val hari = java.time.LocalDate.of(2026, 12, 20)
        val struk = (0L..7L).map { i ->
            val waktu = hari.minusDays(i).atStartOfDay(zona).toInstant().toEpochMilli()
            Order(id = "uji$i", outletId = "outlet", nomorStruk = "POS$i", status = StatusOrder.PAID,
                createdAt = waktu, updatedAt = waktu, dibayarPada = waktu)
        }
        fun filter(kata: String, mode: Int) =
            cv.offcash.pos.ui.screens.kasir.saringStruk(struk, kata, mode, hari.minusDays(2).toEpochDay(), hari, zona)
        assertEquals(8, filter("", 0).size)
        assertEquals(1, filter("", 1).size)
        assertEquals(7, filter("", 2).size)
        assertEquals("POS2", filter("#pos2", 3).single().nomorStruk)
        assertEquals(0, filter("POS3", 3).size)
    }
}
