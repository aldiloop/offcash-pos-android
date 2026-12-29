package cv.offcash.pos.ui.screenshot

import android.Manifest
import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import cv.offcash.pos.sync.KodePairing
import cv.offcash.pos.ui.screens.settings.PairingMasukScreen
import cv.offcash.pos.ui.theme.OffCashPosTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-port-mdpi", application = Application::class)
class PairingQrUxTest {
    @get:Rule val compose = createComposeRule()

    @Test fun langsungKameraDanKonfirmasiSebelumKoneksi() {
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.CAMERA)
        val panggilan = mutableListOf<Pair<String, String>>()
        val url = "https://sync.example.test"
        val kode = "23456789AB"
        compose.setContent {
            OffCashPosTheme {
                PairingMasukScreen("", false, null, {}, { u, k -> panggilan.add(u to k) },
                    pemindai = { _, _, baca ->
                        Column {
                            Button(onClick = { baca("bukan QR undangan") }) { Text("QR tidak sah") }
                            Button(onClick = { baca(KodePairing.qr(url, kode)!!) }) { Text("QR sah") }
                        }
                    })
            }
        }
        compose.onNodeWithTag("pair-camera").assertExists()
        compose.onNodeWithText("Alamat server HTTPS").assertDoesNotExist()
        compose.onNodeWithText("QR tidak sah").performClick()
        compose.onNodeWithText("Hubungkan", substring = false).assertIsNotEnabled()
        compose.runOnIdle { assertTrue(panggilan.isEmpty()) }
        compose.onNodeWithText("QR sah").performClick()
        compose.onNodeWithText("QR terbaca").assertIsDisplayed()
        compose.onNodeWithText(url).assertIsDisplayed()
        compose.onNodeWithText("Alamat server HTTPS").assertDoesNotExist()
        compose.runOnIdle { assertTrue(panggilan.isEmpty()) }
        compose.rekam("vc14-pair-qr-confirm")
        compose.onNodeWithText("Hubungkan", substring = false).performClick()
        compose.runOnIdle { assertEquals(listOf(url to kode), panggilan) }
    }

    @Test fun kodeManualHanyaOpsiLanjutan() {
        compose.setContent {
            OffCashPosTheme {
                PairingMasukScreen("", false, null, {}, { _, _ -> fail("Tidak boleh terkoneksi") }, mulaiKamera = false)
            }
        }
        compose.onNodeWithText("Alamat server HTTPS").assertDoesNotExist()
        compose.onNodeWithText("Hubungkan", substring = false).assertIsNotEnabled()
        compose.onNodeWithTag("pair-manual").performClick()
        compose.onNodeWithText("Alamat server HTTPS").assertExists()
        compose.onNodeWithText("Hubungkan", substring = false).assertIsNotEnabled()
    }
}
