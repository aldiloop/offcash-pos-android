package cv.offcash.pos.ui.screenshot

import android.app.Application
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import cv.offcash.pos.data.ModeUsaha
import cv.offcash.pos.ui.navigation.Rute
import cv.offcash.pos.ui.screens.hpp.HitungHppIsi
import cv.offcash.pos.ui.screens.inventori.ProdukBilahAtas
import cv.offcash.pos.ui.screens.inventori.ProdukDaftarIsi
import cv.offcash.pos.ui.screens.inventori.SegmenTabProduk
import cv.offcash.pos.ui.screens.kasir.KasirIsi
import cv.offcash.pos.ui.viewmodel.BarisBiaya
import cv.offcash.pos.ui.viewmodel.DraftBaris
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render headless layar utama memakai composable stateless (KasirIsi / ProdukDaftarIsi /
 * HitungHppIsi) + data contoh berlabel (DataContohScreenshot). Acuan visual:
 * design-fresh-stitch PNG sebagai acuan visual.
 */
private const val CONFIG_HP = "w390dp-h844dp-port-mdpi"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = CONFIG_HP, application = Application::class)
class KasirScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun kasir() {
        compose.setContent {
            BingkaiTab(Rute.KASIR) {
                KasirIsi(
                    namaOutlet = "aldi store",
                    shiftTerbuka = true,
                    kata = "",
                    ubahKata = {},
                    kategori = DataContohScreenshot.kategori,
                    kategoriTerpilih = null,
                    pilihKategori = {},
                    favorit = DataContohScreenshot.favorit,
                    produk = DataContohScreenshot.daftarKasir,
                    b1g1 = emptySet(),
                    qtyDiKeranjang = mapOf("f1" to 1),
                    ditahanJumlah = 1,
                    deskripsiDitahan = "",
                    jumlahItem = 1,
                    total = 4_000,
                    tampilBilahKeranjang = true,
                    pesanTeks = null,
                    pesanGalat = false,
                    onPesanTutup = {},
                    onScan = {},
                    onDitahan = {},
                    onRiwayat = {},
                    onKeranjang = {},
                    onItemCepat = {},
                    onTambah = {},
                    tambahBesarAktif = { false },
                    onTambahBesar = {},
                )
            }
        }
        compose.rekam("kasir")
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-port-mdpi")
    fun fotoDanTema() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val folder = java.io.File(context.filesDir, "foto_produk").apply { mkdirs() }
        val tema = androidx.compose.runtime.mutableStateOf(cv.offcash.pos.data.PilihanTema())
        val daftar = listOf("Ayam geprek", "Es teh manis", "Air mineral", "Kopi susu").mapIndexed { i, nama ->
            val berkas = java.io.File(folder, "contoh$i.png")
            requireNotNull(javaClass.getResourceAsStream("/c2/contoh$i.png")).use { sumber ->
                berkas.outputStream().use { sumber.copyTo(it) }
            }
            kotlinx.coroutines.runBlocking {
                requireNotNull(cv.offcash.pos.ui.screens.kasir.PenyimpanFoto.muat(context, berkas.name))
            }
            DataContohScreenshot.daftar.first().copy(id = "p$i", nama = nama, fotoPath = berkas.name,
                hargaJual = listOf(15_000L, 5_000L, 4_000L, 10_000L)[i], lacakStok = false)
        }
        compose.setContent {
            BingkaiTab(Rute.KASIR, pilihan = tema.value) {
                KasirIsi(
                    namaOutlet = "Kedai Uji",
                    shiftTerbuka = true,
                    kata = "",
                    ubahKata = {},
                    kategori = DataContohScreenshot.kategori,
                    kategoriTerpilih = null,
                    pilihKategori = {},
                    favorit = emptyList(),
                    produk = daftar,
                    b1g1 = emptySet(),
                    qtyDiKeranjang = mapOf("p0" to 2, "p1" to 1, "p2" to 1),
                    ditahanJumlah = 0,
                    deskripsiDitahan = "",
                    jumlahItem = 4,
                    total = 39_000,
                    modeUsaha = ModeUsaha.FNB,
                    tampilBilahKeranjang = true,
                    pesanTeks = null,
                    pesanGalat = false,
                    onPesanTutup = {},
                    onScan = {},
                    onDitahan = {},
                    onRiwayat = {},
                    onKeranjang = {},
                    onItemCepat = {},
                    onTambah = {},
                    tambahBesarAktif = { false },
                    onTambahBesar = {},
                )
            }
        }
        for (p in cv.offcash.pos.data.paletC2) {
            compose.runOnIdle { tema.value = cv.offcash.pos.data.PilihanTema(p) }
            compose.waitForIdle()
            compose.rekam("foto-" + p.label)
        }
        for (b in cv.offcash.pos.data.Bingkai.entries.drop(1)) {
            compose.runOnIdle { tema.value = cv.offcash.pos.data.PilihanTema(bingkai = b) }
            compose.waitForIdle()
            compose.rekam("foto-" + b.name.lowercase())
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-port-mdpi")
    fun kasirPendekFnb() {
        var bayar = 0
        var keranjang = 0
        compose.setContent {
            BingkaiTab(Rute.KASIR) {
                KasirIsi(
                    namaOutlet = "aldi store",
                    shiftTerbuka = true,
                    kata = "",
                    ubahKata = {},
                    kategori = DataContohScreenshot.kategori,
                    kategoriTerpilih = null,
                    pilihKategori = {},
                    favorit = DataContohScreenshot.favorit,
                    produk = DataContohScreenshot.daftarKasir,
                    b1g1 = emptySet(),
                    qtyDiKeranjang = mapOf("f1" to 1),
                    ditahanJumlah = 1,
                    deskripsiDitahan = "",
                    jumlahItem = 1,
                    total = 39_000,
                    modeUsaha = ModeUsaha.FNB,
                    tampilBilahKeranjang = true,
                    pesanTeks = null,
                    pesanGalat = false,
                    onPesanTutup = {},
                    onScan = {},
                    onDitahan = {},
                    onRiwayat = {},
                    onKeranjang = { keranjang++ },
                    onBayar = { bayar++ },
                    onItemCepat = {},
                    onTambah = {},
                    tambahBesarAktif = { false },
                    onTambahBesar = {},
                )
            }
        }
        compose.rekam("kasir-fnb-360-pendek")
        compose.onNodeWithText("Rp39.000").assertIsDisplayed().performClick()
        compose.onNodeWithText("Bayar").assertIsDisplayed().performClick()
        compose.runOnIdle {
            org.junit.Assert.assertEquals(1, keranjang)
            org.junit.Assert.assertEquals(1, bayar)
        }
    }

    @Test
    fun kasirPencarianKosong() {
        compose.setContent {
            BingkaiTab(Rute.KASIR) {
                KasirIsi(
                    namaOutlet = "aldi store",
                    shiftTerbuka = true,
                    kata = "matcha",
                    ubahKata = {},
                    kategori = DataContohScreenshot.kategori,
                    kategoriTerpilih = null,
                    pilihKategori = {},
                    favorit = DataContohScreenshot.favorit,
                    produk = emptyList(),
                    b1g1 = emptySet(),
                    qtyDiKeranjang = emptyMap(),
                    ditahanJumlah = 0,
                    deskripsiDitahan = "",
                    jumlahItem = 0,
                    total = 0,
                    tampilBilahKeranjang = false,
                    pesanTeks = null,
                    pesanGalat = false,
                    onPesanTutup = {},
                    onScan = {},
                    onDitahan = {},
                    onRiwayat = {},
                    onKeranjang = {},
                    onItemCepat = {},
                    onTambah = {},
                    tambahBesarAktif = { false },
                    onTambahBesar = {},
                )
            }
        }
        compose.rekam("kasir-pencarian-kosong")
    }
}

@Composable
private fun BingkaiProduk(isi: @Composable () -> Unit) {
    BingkaiTab(Rute.PRODUK) {
        Column {
            ProdukBilahAtas(onKembali = {})
            SegmenTabProduk(0, pilih = {})
            isi()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = CONFIG_HP, application = Application::class)
class ProdukScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun produk() {
        compose.setContent {
            BingkaiProduk {
                ProdukDaftarIsi(
                    kata = "",
                    ubahKata = {},
                    kategori = DataContohScreenshot.kategori,
                    terpilihKategori = null,
                    pilihKategori = {},
                    produkDitampilkan = DataContohScreenshot.daftar,
                    mode = ModeUsaha.FNB,
                    duaPanel = false,
                    terpilihId = null,
                    onBuka = {},
                    onFavorit = {},
                    onGrosir = null,
                    onKonsinyasi = {},
                    onModifier = null,
                    onFoto = {},
                    onFotoHapus = {},
                    onSesuaikan = {},
                    onRiwayat = {},
                    onArsip = {},
                    onHapus = {},
                    onTambahBaru = {},
                )
            }
        }
        compose.rekam("produk")
    }

    @Test
    fun produkKosong() {
        compose.setContent {
            BingkaiProduk {
                ProdukDaftarIsi(
                    kata = "",
                    ubahKata = {},
                    kategori = DataContohScreenshot.kategori,
                    terpilihKategori = null,
                    pilihKategori = {},
                    produkDitampilkan = emptyList(),
                    mode = ModeUsaha.FNB,
                    duaPanel = false,
                    terpilihId = null,
                    onBuka = {},
                    onFavorit = {},
                    onGrosir = null,
                    onKonsinyasi = {},
                    onModifier = null,
                    onFoto = {},
                    onFotoHapus = {},
                    onSesuaikan = {},
                    onRiwayat = {},
                    onArsip = {},
                    onHapus = {},
                    onTambahBaru = {},
                )
            }
        }
        compose.rekam("produk-kosong")
    }

    @Test
    fun produkLoadingSkeleton() {
        compose.setContent {
            BingkaiProduk {
                ProdukDaftarIsi(
                    kata = "",
                    ubahKata = {},
                    kategori = DataContohScreenshot.kategori,
                    terpilihKategori = null,
                    pilihKategori = {},
                    produkDitampilkan = emptyList(),
                    memuat = true,
                    mode = ModeUsaha.FNB,
                    duaPanel = false,
                    terpilihId = null,
                    onBuka = {},
                    onFavorit = {},
                    onGrosir = null,
                    onKonsinyasi = {},
                    onModifier = null,
                    onFoto = {},
                    onFotoHapus = {},
                    onSesuaikan = {},
                    onRiwayat = {},
                    onArsip = {},
                    onHapus = {},
                    onTambahBaru = {},
                )
            }
        }
        compose.rekam("produk-loading-skeleton")
    }

    @Test
    fun produkGalat() {
        compose.setContent {
            BingkaiProduk {
                ProdukDaftarIsi(
                    kata = "",
                    ubahKata = {},
                    kategori = DataContohScreenshot.kategori,
                    terpilihKategori = null,
                    pilihKategori = {},
                    produkDitampilkan = emptyList(),
                    galat = true,
                    mode = ModeUsaha.FNB,
                    duaPanel = false,
                    terpilihId = null,
                    onBuka = {},
                    onFavorit = {},
                    onGrosir = null,
                    onKonsinyasi = {},
                    onModifier = null,
                    onFoto = {},
                    onFotoHapus = {},
                    onSesuaikan = {},
                    onRiwayat = {},
                    onArsip = {},
                    onHapus = {},
                    onTambahBaru = {},
                )
            }
        }
        compose.rekam("produk-error")
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = CONFIG_HP, application = Application::class)
class HppScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun hpp() {
        compose.setContent {
            BingkaiTab(Rute.HITUNG_HPP) {
                HitungHppIsi(
                    menu = DataContohScreenshot.daftar,
                    bahan = DataContohScreenshot.bahan,
                    bahanAktif = DataContohScreenshot.bahan,
                    riwayat = emptyList(),
                    menuTerpilihId = "f2",
                    produkTerpilih = DataContohScreenshot.favorit[1],
                    draftBaris = listOf(
                        DraftBaris("b1", 1000.0),
                        DraftBaris("b2", 1000.0),
                        DraftBaris("b3", 1.0),
                        DraftBaris("b4", 1.0),
                        DraftBaris("b5", 500.0),
                    ),
                    draftHasilBatch = 10,
                    biayaTenaga = emptyList<BarisBiaya>(),
                    biayaOverhead = emptyList<BarisBiaya>(),
                    sedangMenyimpan = false,
                    pesan = null,
                    onKembali = {},
                    onPilihMenu = {},
                    onSetJumlahProduksi = {},
                    onUbahDraftQty = { _, _ -> },
                    onHapusDraftBaris = {},
                    onTambahDraftBaris = { _, _ -> },
                    onTambahBiaya = { _, _ -> },
                    onUbahBiaya = { _, _, _, _ -> },
                    onHapusBiaya = { _, _ -> },
                    onSimpan = { _, _, _, _, _ -> },
                    onSimpanBahan = { _, _, _, _, _, _, _, _ -> },
                    onBeliBahan = { _, _, _ -> },
                    onNonaktifkanBahan = {},
                    onPesanDitampilkan = {},
                )
            }
        }
        compose.rekam("hpp")
    }
}

/** Favorit Kasir harus rata di 360 dp (design fresh: kartu sama tinggi, harga sejajar). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-port-mdpi", application = Application::class)
class Kasir360ScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun kasirFavoritRata360() {
        // Sama seperti kasir() tetapi pada lebar 360 dp: tiga kartu Favorit harus tetap
        // sama tinggi, harga sejajar, kartu ketiga tidak terpotong (design fresh).
        compose.setContent {
            BingkaiTab(Rute.KASIR) {
                KasirIsi(
                    namaOutlet = "aldi store",
                    shiftTerbuka = true,
                    kata = "",
                    ubahKata = {},
                    kategori = DataContohScreenshot.kategori,
                    kategoriTerpilih = null,
                    pilihKategori = {},
                    favorit = DataContohScreenshot.favorit,
                    produk = DataContohScreenshot.daftarKasir,
                    b1g1 = emptySet(),
                    qtyDiKeranjang = emptyMap(),
                    ditahanJumlah = 0,
                    deskripsiDitahan = "",
                    jumlahItem = 0,
                    total = 0,
                    tampilBilahKeranjang = false,
                    pesanTeks = null,
                    pesanGalat = false,
                    onPesanTutup = {},
                    onScan = {},
                    onDitahan = {},
                    onRiwayat = {},
                    onKeranjang = {},
                    onItemCepat = {},
                    onTambah = {},
                    tambahBesarAktif = { false },
                    onTambahBesar = {},
                )
            }
        }
        compose.rekam("kasir-360")
    }

}
