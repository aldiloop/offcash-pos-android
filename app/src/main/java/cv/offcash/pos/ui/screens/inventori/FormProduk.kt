package cv.offcash.pos.ui.screens.inventori

import androidx.compose.foundation.clickable
import cv.offcash.pos.ui.screens.ChipPilihan
import cv.offcash.pos.ui.screens.KartuPos
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import cv.offcash.pos.R
import cv.offcash.pos.data.Category
import cv.offcash.pos.data.Product
import cv.offcash.pos.data.TipeProduk
import cv.offcash.pos.util.RupiahFormatter
import cv.offcash.pos.util.formatPersen
import cv.offcash.pos.util.hargaDariTargetUntung
import cv.offcash.pos.util.marginBersihDariHarga

/** Isi form produk yang dikirim ke ViewModel. */
internal data class IsianProduk(
    val nama: String,
    val hargaJual: Long,
    val hpp: Long,
    val stok: Int,
    val stokMinimum: Int,
    val barcode: String?,
    val sku: String?,
    val categoryId: String?,
    val tipe: TipeProduk,
    val lacakStok: Boolean,
    val biayaLain: Long,
)

private val UNTUNG_CEPAT = listOf(10, 20, 30, 40, 50)

/** Baris "Perkiraan margin" Stitch: selisih harga jual − modal dan margin (% dari harga jual). */
internal data class PerkiraanMargin(val selisih: Long, val persen: Double)

/** Null bila modal atau harga jual belum diisi (baris tidak ditampilkan). Selisih negatif = rugi. */
internal fun perkiraanMarginProduk(modal: Long, hargaJual: Long): PerkiraanMargin? {
    if (modal <= 0 || hargaJual <= 0) return null
    return PerkiraanMargin(hargaJual - modal, marginBersihDariHarga(modal, hargaJual) ?: 0.0)
}

/**
 * Form tambah/ubah produk layar penuh (pengganti dialog padat). Urutan: jenis
 * (Ritel / Menu, ketuk) → nama → kategori (chip) → modal & harga jual (chip
 * "hitung harga dari untung") → stok → Barcode & SKU (terlipat).
 * Resep & HPP menu TIDAK diedit di sini lagi: satu tempat saja, layar HPP
 * ("Atur resep & HPP"), supaya rumus dan angka tidak dobel.
 *
 * [modalResep] = modal per porsi dari resep + tenaga kerja + overhead bila menu
 * sudah punya resep (field modal jadi hanya-baca).
 */
@Composable
internal fun FormProduk(
    ada: Product?,
    kategori: List<Category>,
    barcodeAwal: String?,
    modalResep: Long?,
    onSimpan: (IsianProduk, Boolean) -> Unit,
    onBatal: () -> Unit,
    /** F5: true selama simpan sebelumnya masih berjalan; tombol simpan dinonaktifkan. */
    sedangMenyimpan: Boolean = false,
    pesanGalat: String? = null,
) {
    Dialog(
        onDismissRequest = onBatal,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        IsiFormProduk(ada, kategori, barcodeAwal, modalResep, onSimpan, onBatal, sedangMenyimpan, pesanGalat)
    }
}

/** Isi form produk (tanpa pembungkus Dialog). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun IsiFormProduk(
    ada: Product?,
    kategori: List<Category>,
    barcodeAwal: String?,
    modalResep: Long?,
    onSimpan: (IsianProduk, Boolean) -> Unit,
    onBatal: () -> Unit,
    /** F5: true selama simpan sebelumnya masih berjalan; tombol simpan dinonaktifkan. */
    sedangMenyimpan: Boolean = false,
    pesanGalat: String? = null,
) {
    var tipe by remember { mutableStateOf(ada?.tipe ?: TipeProduk.RETAIL) }
    var nama by remember { mutableStateOf(ada?.nama ?: "") }
    var hargaJual by remember { mutableStateOf(ada?.hargaJual?.takeIf { it > 0 }?.toString() ?: "") }
    var modal by remember { mutableStateOf(ada?.hpp?.takeIf { it > 0 }?.toString() ?: "") }
    var stok by remember { mutableStateOf(ada?.stok?.toString() ?: "0") }
    var stokMin by remember { mutableStateOf(ada?.stokMinimum?.toString() ?: "0") }
    var barcode by remember { mutableStateOf(ada?.barcode ?: barcodeAwal ?: "") }
    var sku by remember { mutableStateOf(ada?.sku ?: "") }
    var katId by remember { mutableStateOf(ada?.categoryId) }
    var lacak by remember { mutableStateOf(ada?.lacakStok ?: true) }
    var lainnyaBuka by remember { mutableStateOf(false) }
    var scanBarcode by remember { mutableStateOf(false) }

    val menu = tipe == TipeProduk.MENU
    val pakaiResep = menu && modalResep != null
    val modalVal = if (pakaiResep) modalResep ?: 0 else modal.toLongOrNull() ?: 0
    val hargaVal = hargaJual.toLongOrNull() ?: 0
    val margin = perkiraanMarginProduk(modalVal, hargaVal)
    val isianValid = nama.isNotBlank() &&
        hargaJual.toLongOrNull()?.let { it in 0..10_000_000_000L } == true &&
        (pakaiResep || modal.isBlank() || modal.toLongOrNull()?.let { it in 0..10_000_000_000L } == true) &&
        (!lacak || (stok.toIntOrNull()?.let { it in 0..1_000_000_000 } == true &&
            stokMin.toIntOrNull()?.let { it in 0..1_000_000_000 } == true))

    fun isian() = IsianProduk(
        nama = nama,
        hargaJual = hargaJual.toLongOrNull() ?: -1,
        hpp = if (pakaiResep) ada?.hpp ?: 0 else modal.toLongOrNull() ?: 0,
        stok = if (lacak) stok.toIntOrNull() ?: -1 else ada?.stok ?: 0,
        stokMinimum = if (lacak) stokMin.toIntOrNull() ?: -1 else ada?.stokMinimum ?: 0,
        barcode = barcode,
        sku = sku,
        categoryId = katId,
        tipe = tipe,
        lacakStok = lacak,
        biayaLain = ada?.biayaLain ?: 0,
    )

    run {
        Surface(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(stringResource(if (ada == null) R.string.produk_tambah else R.string.produk_edit_judul)) },
                        navigationIcon = {
                            IconButton(onClick = onBatal) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.tutup))
                            }
                        },
                    )
                },
                bottomBar = {
                    Surface(color = MaterialTheme.colorScheme.surface) {
                        Column {
                            HorizontalDivider()
                            if (pesanGalat != null) {
                                Text(pesanGalat, color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = { onSimpan(isian(), false) },
                                enabled = isianValid && !sedangMenyimpan,
                                modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 52.dp),
                            ) { Text(stringResource(R.string.simpan)) }
                        }
                    }
                },
            ) { padding ->
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KartuPos(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(stringResource(R.string.produk_informasi_umum), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.produk_jenis), style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ChipPilihan(
                                    selected = !menu,
                                    onClick = { tipe = TipeProduk.RETAIL; if (ada == null) lacak = true },
                                    label = { Text(stringResource(R.string.produk_tipe_retail)) },
                                )
                                ChipPilihan(
                                    selected = menu,
                                    onClick = { tipe = TipeProduk.MENU; if (ada == null) lacak = false },
                                    label = { Text(stringResource(R.string.produk_tipe_menu)) },
                                )
                            }
                            OutlinedTextField(
                                value = nama,
                                onValueChange = { nama = it },
                                label = { Text(stringResource(R.string.produk_nama)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = barcode, onValueChange = { barcode = it.take(64) },
                                label = { Text(stringResource(R.string.produk_barcode)) }, singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                trailingIcon = {
                                    TextButton(onClick = { scanBarcode = true }) {
                                        Text(stringResource(R.string.produk_scan_ringkas))
                                    }
                                },
                            )
                            if (kategori.isNotEmpty()) {
                                Text(stringResource(R.string.produk_kategori), style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    kategori.forEach { k ->
                                        ChipPilihan(
                                            selected = katId == k.id,
                                            onClick = { katId = if (katId == k.id) null else k.id },
                                            label = { Text(k.nama) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    KartuPos(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(stringResource(R.string.produk_harga_dan_modal), style = MaterialTheme.typography.titleMedium)
                            if (pakaiResep) {
                                Text(
                                    stringResource(R.string.produk_modal_resep, RupiahFormatter.format(modalVal)),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                            PasanganAngka(
                                pertama = { m ->
                                    KolomAngka(
                                        label = stringResource(R.string.produk_harga_ringkas),
                                        value = hargaJual, onValueChange = { hargaJual = it.take(11) },
                                        modifier = m, warnaTeks = MaterialTheme.colorScheme.primary,
                                    )
                                },
                                kedua = if (!pakaiResep) {
                                    { m ->
                                        KolomAngka(
                                            label = stringResource(if (menu) R.string.produk_modal_porsi_ringkas else R.string.produk_modal_ringkas),
                                            value = modal, onValueChange = { modal = it.take(11) }, modifier = m,
                                        )
                                    }
                                } else null,
                            )
                            if (margin != null) {
                                BarisPerkiraanMargin(margin, menu)
                            }
                            if (menu && cv.offcash.pos.ui.theme.LocalPremium.current) {
                                Text(stringResource(R.string.produk_resep_info), style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(
                                    onClick = { onSimpan(isian(), true) },
                                    enabled = isianValid && !sedangMenyimpan,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) {
                                    Text(stringResource(if (ada == null) R.string.produk_simpan_atur_resep else R.string.produk_atur_resep))
                                }
                            }
                            if (modalVal > 0) {
                                Text(stringResource(R.string.produk_harga_dari_untung), style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    UNTUNG_CEPAT.forEach { p ->
                                        val harga = hargaDariTargetUntung(modalVal, p.toDouble(), dariHargaJual = true, kelipatan = if (menu) 500 else 100)
                                        ChipPilihan(
                                            selected = harga > 0 && harga == hargaVal,
                                            onClick = { if (harga > 0) hargaJual = harga.toString() },
                                            label = { Text(formatPersen(p.toDouble()) + " → " + RupiahFormatter.format(harga)) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    KartuPos(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Stitch 069: judul kartu = sakelar Lacak stok (tanpa judul ganda).
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { lacak = !lacak }.heightIn(min = 48.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.produk_lacak_stok),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(checked = lacak, onCheckedChange = { lacak = it })
                            }
                            if (lacak) {
                                PasanganAngka(
                                    pertama = { m ->
                                        KolomAngka(label = stringResource(R.string.produk_stok_awal), value = stok,
                                            onValueChange = { stok = it.take(10) }, modifier = m)
                                    },
                                    kedua = { m ->
                                        KolomAngka(label = stringResource(R.string.produk_stok_min_ringkas), value = stokMin,
                                            onValueChange = { stokMin = it.take(10) }, modifier = m)
                                    },
                                )
                                Text(stringResource(R.string.produk_stok_min_info), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { lainnyaBuka = !lainnyaBuka }.heightIn(min = 40.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(stringResource(R.string.produk_informasi_tambahan), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                Icon(if (lainnyaBuka) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = null)
                            }
                            if (lainnyaBuka) {
                                OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text(stringResource(R.string.produk_sku)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
    }
    if (scanBarcode) {
        TangkapBarcodeProdukDialog(
            onKode = { barcode = it; scanBarcode = false },
            onTutup = { scanBarcode = false },
        )
    }
}

/** Dua field sejajar; pada perangkat kecil/font besar gunakan satu kolom, bukan label terpotong. */
@Composable
private fun PasanganAngka(
    pertama: @Composable (Modifier) -> Unit,
    kedua: (@Composable (Modifier) -> Unit)? = null,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (kedua == null) pertama(Modifier.fillMaxWidth())
        else if (maxWidth < 280.dp || LocalDensity.current.fontScale > 1.15f) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pertama(Modifier.fillMaxWidth()); kedua(Modifier.fillMaxWidth())
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pertama(Modifier.weight(1f)); kedua(Modifier.weight(1f))
            }
        }
    }
}

/** Label berada di field sehingga seluruh baris memiliki tinggi yang sama. */
@Composable
private fun KolomAngka(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    warnaTeks: Color = Color.Unspecified,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter(Char::isDigit)) },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        textStyle = MaterialTheme.typography.titleMedium.copy(color = if (warnaTeks == Color.Unspecified) MaterialTheme.colorScheme.onSurface else warnaTeks),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Baris label-nilai "Perkiraan margin" (nominal tabular rata kanan) di bawah kolom harga. */
@Composable
private fun BarisPerkiraanMargin(margin: PerkiraanMargin, menu: Boolean) {
    val rugi = margin.selisih < 0
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(
                when {
                    rugi && menu -> R.string.produk_perkiraan_rugi_porsi
                    rugi -> R.string.produk_perkiraan_rugi_pcs
                    menu -> R.string.produk_perkiraan_margin_porsi
                    else -> R.string.produk_perkiraan_margin_pcs
                },
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            if (rugi) {
                RupiahFormatter.format(-margin.selisih)
            } else {
                stringResource(R.string.produk_margin_nilai, RupiahFormatter.format(margin.selisih), formatPersen(margin.persen))
            },
            style = MaterialTheme.typography.titleSmall,
            color = if (rugi) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.End,
        )
    }
}
