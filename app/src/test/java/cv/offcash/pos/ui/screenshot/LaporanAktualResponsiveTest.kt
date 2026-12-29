package cv.offcash.pos.ui.screenshot

import android.app.Application
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import cv.offcash.pos.data.repository.ArusKas
import cv.offcash.pos.data.repository.RingkasanLaporan
import cv.offcash.pos.ui.screens.laporan.*
import cv.offcash.pos.ui.theme.OffCashPosTheme
import cv.offcash.pos.ui.viewmodel.PeriodeLaporan
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[34],qualifiers="w360dp-h800dp-port-mdpi",application=Application::class)
class LaporanAktualResponsiveTest {
    @get:Rule val compose=createComposeRule()
    @OptIn(ExperimentalMaterial3Api::class)
    private fun layar(scale:Float, sample:Boolean=false) {
        compose.setContent {
            OffCashPosTheme { cv.offcash.pos.ui.theme.RincianAsli {
                val d=LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(d.density,scale)) {
                    var periode by remember { mutableStateOf(PeriodeLaporan.TUJUH_HARI) }
                    var rincian by remember { mutableStateOf(false) }
                    Scaffold(topBar={TopAppBar(title={Text("Laporan")})}) { padding ->
                        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            FilterPeriodeLaporan(periode){periode=it}
                            val r=if(sample) RingkasanLaporan(2450000,1075000,820000,84,1375000) else RingkasanLaporan(0,0,0,0)
                            RingkasanLaporanKartu(r)
                            TrenOmzetKartu(if(sample) listOf(240000L,320000L,0L,510000L,420000L,375000L,585000L).mapIndexed { i,n -> cv.offcash.pos.data.dao.OmzetHarian("2026-12-${20+i}",n) } else emptyList(),periode)
                            RincianLaporanMenu(rincian,false,false,{rincian=!rincian},{},{})
                            if(rincian) {
                                RasioHppKartu(r,if(sample) 56.1 else null)
                                ArusKasKartu(if(sample) ArusKas(emptyList(),2450000,255000,2195000) else ArusKas(emptyList(),0,0,0))
                            }
                        }
                    }
                }
            } }
        }
    }
    @Test fun ringkasanDanKasTerlihatTanpaGulirDiHp() {
        layar(1f)
        val hari=compose.onNodeWithText("Hari ini",useUnmergedTree=true)
        val kustom=compose.onNodeWithText("Bulan ini",useUnmergedTree=true)
        hari.assertIsDisplayed();kustom.assertIsDisplayed()
        assertEquals(hari.fetchSemanticsNode().boundsInRoot.top,kustom.fetchSemanticsNode().boundsInRoot.top,1f)
        compose.onNodeWithText("Laba kotor").assertIsDisplayed()
        compose.onNodeWithText("Rata-rata transaksi").assertIsDisplayed()
        compose.onNodeWithText("Kas bersih").assertDoesNotExist()
        compose.onNodeWithText("Laba bersih = ",substring=true).assertDoesNotExist()
        compose.rekam("laporan-aktual-kosong-360")
        compose.onNodeWithContentDescription("Cara hitung laba").performClick()
        compose.onNodeWithText("Laba bersih = ",substring=true).assertIsDisplayed()
        compose.onNodeWithText("Tutup").performClick()
        compose.onNodeWithText("Laba bersih = ",substring=true).assertDoesNotExist()
    }
    @Test fun angkaDanInfoDenganPenjualan() {
        layar(1f,true)
        compose.onNodeWithText("Rata-rata transaksi").assertIsDisplayed()
        compose.rekam("laporan-aktual-isi-360")
        compose.onNodeWithText("Laporan penjualan").performScrollTo().performClick()
        compose.onNodeWithText("56,1%").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Tentang rasio HPP").performScrollTo().performClick()
        compose.onNodeWithText("HPP tercatat dibagi omzet",substring=true).assertIsDisplayed()
        compose.onNodeWithText("Tutup").performClick()
    }
    @Test fun fontBesarTetapDapatDiakses() {
        layar(1.5f)
        val hari=compose.onNodeWithText("Hari ini",useUnmergedTree=true)
        val kustom=compose.onNodeWithText("Bulan ini",useUnmergedTree=true)
        assertTrue(kustom.fetchSemanticsNode().boundsInRoot.top>hari.fetchSemanticsNode().boundsInRoot.top)
        compose.onNodeWithText("Laporan penjualan").performScrollTo().performClick()
        compose.onNodeWithText("Kas bersih").performScrollTo().assertIsDisplayed()
        compose.rekam("laporan-aktual-font-besar")
    }
}
