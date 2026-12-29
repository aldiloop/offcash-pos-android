package cv.offcash.pos.ui.screens.kelola

import cv.offcash.pos.ui.theme.BingkaiC2
import cv.offcash.pos.ui.theme.AreaBingkai
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.platform.testTag
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import cv.offcash.pos.R
import cv.offcash.pos.data.ModeUsaha
import cv.offcash.pos.data.Peran
import cv.offcash.pos.ui.theme.LocalWarnaPos

@Composable
private fun judul(m: MenuKelola): String = stringResource(
    when (m) {
        MenuKelola.CEK_MUTASI -> R.string.menu_cek_mutasi_tinjau
        MenuKelola.PIUTANG -> R.string.piutang_judul
        MenuKelola.BILL_MEJA -> R.string.meja_judul
        MenuKelola.KELOLA_MEJA -> R.string.meja_kelola_judul
        MenuKelola.LAPORAN -> R.string.menu_laporan
        MenuKelola.LAPORAN_PAJAK -> R.string.pajak_judul
        MenuKelola.SHIFT -> R.string.menu_shift
        MenuKelola.PEMBELIAN -> R.string.menu_pembelian
        MenuKelola.OUTLET -> R.string.menu_outlet
        MenuKelola.PELANGGAN -> R.string.menu_pelanggan
        MenuKelola.PROMO -> R.string.menu_promo
        MenuKelola.SINKRONISASI -> R.string.sync_judul
        MenuKelola.BACKUP -> R.string.paket_judul
    }
)

@Composable
private fun keterangan(m: MenuKelola): String = stringResource(
    when (m) {
        MenuKelola.CEK_MUTASI -> R.string.kelola_ket_cek_mutasi
        MenuKelola.PIUTANG -> R.string.kelola_ket_piutang
        MenuKelola.BILL_MEJA -> R.string.kelola_ket_bill_meja
        MenuKelola.KELOLA_MEJA -> R.string.kelola_ket_kelola_meja
        MenuKelola.LAPORAN -> R.string.kelola_ket_laporan
        MenuKelola.LAPORAN_PAJAK -> R.string.kelola_ket_laporan_pajak
        MenuKelola.SHIFT -> R.string.kelola_ket_shift
        MenuKelola.PEMBELIAN -> R.string.kelola_ket_pembelian
        MenuKelola.OUTLET -> R.string.kelola_ket_outlet
        MenuKelola.PELANGGAN -> R.string.kelola_ket_pelanggan
        MenuKelola.PROMO -> R.string.kelola_ket_promo
        MenuKelola.SINKRONISASI -> R.string.kelola_ket_sinkronisasi
        MenuKelola.BACKUP -> R.string.kelola_ket_backup
    }
)

@Composable
private fun judulSeksi(seksi: SeksiKelola): String = stringResource(
    when (seksi) {
        SeksiKelola.PENJUALAN -> R.string.kelola_seksi_penjualan
        SeksiKelola.LAPORAN -> R.string.kelola_seksi_laporan
        SeksiKelola.OPERASIONAL -> R.string.kelola_seksi_operasional
        SeksiKelola.PELANGGAN -> R.string.kelola_seksi_pelanggan
        SeksiKelola.DATA -> R.string.kelola_seksi_data
    }
)

/**
 * Layar Kelola (design fresh Stitch "Kelola"): header storefront + judul + chip outlet,
 * grid 2 kolom dikelompokkan header seksi (label huruf besar 12sp), kartu kompak sama tinggi
 * dengan lingkaran ikon; lingkaran warna aksen (primaryContainer) hanya Cek Mutasi & Piutang,
 * sisanya netral. Guard peran & mode di [menuKelola].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KelolaScreen(
    mode: ModeUsaha?,
    peran: Peran?,
    onLaporan: () -> Unit,
    onPembelian: () -> Unit,
    onShift: () -> Unit,
    onPiutang: () -> Unit,
    onOutlet: () -> Unit,
    onSinkronisasi: () -> Unit,
    onCrm: () -> Unit,
    onPromo: () -> Unit,
    onMeja: () -> Unit,
    onKelolaMeja: () -> Unit,
    onLaporanPajak: () -> Unit,
    onPaketBackup: () -> Unit,
    onCekMutasi: () -> Unit,
    namaOutlet: String? = null,
) {
    val aksi: (MenuKelola) -> Unit = { m ->
        when (m) {
            MenuKelola.CEK_MUTASI -> onCekMutasi()
            MenuKelola.PIUTANG -> onPiutang()
            MenuKelola.BILL_MEJA -> onMeja()
            MenuKelola.KELOLA_MEJA -> onKelolaMeja()
            MenuKelola.LAPORAN -> onLaporan()
            MenuKelola.LAPORAN_PAJAK -> onLaporanPajak()
            MenuKelola.SHIFT -> onShift()
            MenuKelola.PEMBELIAN -> onPembelian()
            MenuKelola.OUTLET -> onOutlet()
            MenuKelola.PELANGGAN -> onCrm()
            MenuKelola.PROMO -> onPromo()
            MenuKelola.SINKRONISASI -> onSinkronisasi()
            MenuKelola.BACKUP -> onPaketBackup()
        }
    }
    val menu = menuKelola(mode, peran)
    KelolaIsi(
        seksiMenu = menu,
        namaOutlet = namaOutlet,
        onMenu = aksi,
    )
}

/** Isi layar Kelola tanpa state (param biasa) agar bisa dirender headless di screenshot test. */
@Composable
internal fun KelolaIsi(
    seksiMenu: List<Pair<SeksiKelola, List<MenuKelola>>>,
    namaOutlet: String?,
    onMenu: (MenuKelola) -> Unit,
    modifier: Modifier = Modifier,
) {
    val skema = MaterialTheme.colorScheme
    val cari = rememberSaveable { mutableStateOf("") }
    // Hanya cari di menu yang sudah lolos pemeriksaan peran, mode dan paket.
    val grup = seksiMenu.mapNotNull { (seksi, menu) ->
        val label = judulSeksi(seksi)
        val entri = menu.mapNotNull { m ->
            val nama = if (m == MenuKelola.CEK_MUTASI) stringResource(R.string.kelola_cek_mutasi) else judul(m)
            val cocok = "$label $nama ${keterangan(m)}".contains(cari.value.trim(), ignoreCase = true)
            if (cocok) m to nama else null
        }
        if (entri.isEmpty()) null else label to entri
    }
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    androidx.compose.runtime.LaunchedEffect(cari.value) { if (cari.value.isNotBlank()) list.scrollToItem(0) }
    LazyColumn(
        state = list,
        modifier = modifier.fillMaxSize().testTag("kelola-list"),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "cari") {
            Box {
                val hias = cv.offcash.pos.ui.theme.LocalPilihanTema.current.bingkai != cv.offcash.pos.data.Bingkai.TANPA
                BingkaiC2(AreaBingkai.KEPALA)
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.fillMaxWidth(if (hias) .66f else 1f)) {
                        Text(stringResource(R.string.nav_lainnya), style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold, color = if (hias) androidx.compose.ui.graphics.Color.White else skema.onSurface)
                        if (!namaOutlet.isNullOrBlank()) Text(namaOutlet, style = MaterialTheme.typography.bodySmall,
                            color = if (hias) androidx.compose.ui.graphics.Color.White else skema.onSurfaceVariant)
                    }
                    androidx.compose.material3.OutlinedTextField(
                        value = cari.value, onValueChange = { cari.value = it }, singleLine = true,
                        placeholder = { Text(stringResource(R.string.c2_cari)) }, modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = LocalWarnaPos.current.kartu,
                            unfocusedContainerColor = LocalWarnaPos.current.kartu,
                        ),
                    )
                }
            }
        }
        if (grup.isEmpty()) item { Text(stringResource(R.string.c2_tidak_ada), Modifier.padding(16.dp)) }
        grup.forEach { (label, menu) ->
            item(key = label) {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(label, style = MaterialTheme.typography.labelLarge, color = skema.onSurfaceVariant)
                    menu.chunked(2).forEach { pasangan ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pasangan.forEach { (m, nama) ->
                                Surface(onClick = { onMenu(m) }, modifier = Modifier.weight(1f),
                                    color = LocalWarnaPos.current.kartu, shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, skema.outlineVariant)) {
                                    Box {
                                        BingkaiC2(AreaBingkai.FITUR)
                                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            Text(nama, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                            if (pasangan.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
