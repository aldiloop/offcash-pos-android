package cv.offcash.pos.ui.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import cv.offcash.pos.data.Category
import cv.offcash.pos.data.ModeUsaha
import cv.offcash.pos.data.Product
import cv.offcash.pos.ui.navigation.Rute
import cv.offcash.pos.ui.screens.inventori.ProdukBilahAtas
import cv.offcash.pos.ui.screens.inventori.ProdukDaftarIsi
import cv.offcash.pos.ui.screens.inventori.SegmenTabProduk
import cv.offcash.pos.ui.screens.kasir.KasirIsi
import cv.offcash.pos.ui.theme.OffCashPosTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private const val KONFIG_HP = "w390dp-h844dp-port-mdpi"
private const val KONFIG_360 = "w360dp-h640dp-port-mdpi"

private fun produkEkstrem(
    id: String,
    nama: String,
    harga: Long,
    kategori: String = "makanan",
    favorit: Boolean = false,
    stok: Int = 20,
    stokMinimum: Int = 5,
) = Product(
    id = id,
    outletId = DataContohScreenshot.OUTLET_ID,
    categoryId = kategori,
    nama = nama,
    hargaJual = harga,
    isFavorit = favorit,
    stok = stok,
    stokMinimum = stokMinimum,
    lacakStok = true,
    createdAt = 1L,
    updatedAt = 1L,
)

private object DataEkstrem {
    const val NAMA_OUTLET = "Warung Makan Sederhana Khas Nusantara Bu Aldi Sekeluarga"

    val kategori = listOf(
        Category(id = "makanan", outletId = DataContohScreenshot.OUTLET_ID, nama = "Makanan", urutan = 1, createdAt = 1L, updatedAt = 1L),
        Category(id = "panjang", outletId = DataContohScreenshot.OUTLET_ID, nama = "Kategori Nama Sangat Panjang Sekali", urutan = 2, createdAt = 1L, updatedAt = 1L),
    )

    val produk = listOf(
        produkEkstrem("x1", "Nasi Goreng Spesial Komplit dengan Ayam Bakar Madu dan Telur Mata Sapi", 999_999_999L, favorit = true, stok = 0),
        produkEkstrem("x2", "A", 500L, favorit = true, stok = 1_000),
        produkEkstrem("x3", "Es", 15_000L, "panjang", favorit = true, stok = 0, stokMinimum = 5),
        produkEkstrem("x4", "B", 999_999_999L, stok = 12_345),
    )
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = KONFIG_HP, application = Application::class)
class BreakUiScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun rekam(nama: String) {
        val folder = System.getProperty("offcashPos.folderScreenshot") ?: "build/screenshot"
        val file = File(folder, "break-ui/$nama.png")
        file.parentFile?.mkdirs()
        compose.onRoot().captureRoboImage(file.path)
    }

    @Test
    fun kasirEkstrem() {
        compose.setContent {
            BingkaiTab(Rute.KASIR) {
                KasirIsi(
                    namaOutlet = DataEkstrem.NAMA_OUTLET,
                    shiftTerbuka = true,
                    kata = "",
                    ubahKata = {},
                    kategori = DataEkstrem.kategori,
                    kategoriTerpilih = null,
                    pilihKategori = {},
                    favorit = DataEkstrem.produk.take(3),
                    produk = DataEkstrem.produk,
                    b1g1 = setOf("x2"),
                    qtyDiKeranjang = mapOf("x1" to 12),
                    ditahanJumlah = 2,
                    deskripsiDitahan = "",
                    jumlahItem = 12,
                    total = 999_999_999L,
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
        rekam("kasir-ekstrem")
    }

    @Test
    fun produkEkstrem() {
        compose.setContent {
            BingkaiTab(Rute.PRODUK) {
                Column {
                    ProdukBilahAtas(onKembali = {})
                    SegmenTabProduk(0, pilih = {})
                    ProdukDaftarIsi(
                        kata = "",
                        ubahKata = {},
                        kategori = DataEkstrem.kategori,
                        terpilihKategori = null,
                        pilihKategori = {},
                        produkDitampilkan = DataEkstrem.produk,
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
        }
        rekam("produk-ekstrem")
    }

    @Test
    fun pinNamaPanjang() {
        compose.setContent {
            OffCashPosTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        Modifier.fillMaxSize().padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(Modifier.height(40.dp))
                        Box(
                            Modifier.size(56.dp).clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            DataEkstrem.NAMA_OUTLET,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            "Masukkan PIN 6 digit",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            repeat(6) { i ->
                                Box(
                                    Modifier.size(16.dp).clip(CircleShape)
                                        .background(if (i < 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "PIN salah. Sisa 4 percobaan.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(16.dp))
                        PapanAngkaLokal()
                    }
                }
            }
        }
        rekam("pin-nama-panjang")
    }
}

@Composable
private fun PapanAngkaLokal() {
    val tombol = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "⌫")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tombol.chunked(3).forEach { baris ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (baris.size < 3) Spacer(Modifier.weight(1f))
                baris.forEach { t ->
                    Surface(
                        onClick = {},
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) {
                        Box(Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
                            Text(t, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = KONFIG_360, application = Application::class)
class BreakUi360ScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun kasirEkstrem360() {
        compose.setContent {
            BingkaiTab(Rute.KASIR) {
                KasirIsi(
                    namaOutlet = DataEkstrem.NAMA_OUTLET,
                    shiftTerbuka = true,
                    kata = "",
                    ubahKata = {},
                    kategori = DataEkstrem.kategori,
                    kategoriTerpilih = null,
                    pilihKategori = {},
                    favorit = DataEkstrem.produk.take(3),
                    produk = DataEkstrem.produk,
                    b1g1 = setOf("x2"),
                    qtyDiKeranjang = mapOf("x1" to 12),
                    ditahanJumlah = 2,
                    deskripsiDitahan = "",
                    jumlahItem = 12,
                    total = 999_999_999L,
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
        val folder = System.getProperty("offcashPos.folderScreenshot") ?: "build/screenshot"
        val file = File(folder, "break-ui/kasir-ekstrem-360.png")
        file.parentFile?.mkdirs()
        compose.onRoot().captureRoboImage(file.path)
    }
}
