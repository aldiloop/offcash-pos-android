package cv.offcash.pos.ui.screens.inventori

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cv.offcash.pos.R
import cv.offcash.pos.data.TipeProduk
import cv.offcash.pos.ui.screens.auth.teksPesan
import cv.offcash.pos.ui.viewmodel.ProdukViewModel
import cv.offcash.pos.util.DekoderBarcode

/** Route already has the KELOLA_INVENTORI permission guard. Save is explicit and uses the
 * normal inventory use case; the button explicitly indicates whether one item will be added. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProdukCepatScreen(
    barcodeAwal: String,
    onKembali: () -> Unit,
    vm: ProdukViewModel = viewModel(factory = ProdukViewModel.Factory),
) {
    val sedang by vm.sedangMenyimpan.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val konteks = LocalContext.current
    FormProdukCepat(barcodeAwal, sedang, pesan, onKembali) { nama, harga, modal, stok, barcode ->
        vm.simpanProduk(
            ada = null, nama = nama, hargaJual = harga,
            hpp = modal, stok = stok,
            stokMinimum = 0, barcode = barcode.trim(), sku = null, categoryId = null,
            tipe = TipeProduk.RETAIL, lacakStok = true, biayaLain = 0L,
            simpanCepat = { masuk ->
                android.widget.Toast.makeText(konteks, if (masuk) R.string.cepat_masuk else R.string.scan_produk_cepat_tersimpan,
                    android.widget.Toast.LENGTH_SHORT).show()
                onKembali()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FormProdukCepat(
    barcodeAwal: String,
    sedang: Boolean,
    pesan: cv.offcash.pos.ui.screens.auth.Pesan?,
    onKembali: () -> Unit,
    simpan: (String, Long, Long, Int, String) -> Unit,
) {
    var nama by rememberSaveable { mutableStateOf("") }
    var harga by rememberSaveable { mutableStateOf("") }
    var stok by rememberSaveable { mutableStateOf("0") }
    var modal by rememberSaveable { mutableStateOf("") }
    var barcode by rememberSaveable(barcodeAwal) { mutableStateOf(barcodeAwal) }
    val valid = nama.trim().length in 1..60 && harga.toLongOrNull()?.let { it > 0 && it <= 10_000_000_000L } == true &&
        stok.toIntOrNull()?.let { it in 0..1_000_000_000 } == true &&
        (modal.isBlank() || modal.toLongOrNull()?.let { it in 0L..10_000_000_000L } == true) &&
        DekoderBarcode.barcodeValid(barcode) && barcode.length <= 64
    BackHandler(enabled = sedang) {}
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.scan_produk_cepat)) },
                navigationIcon = {
                    IconButton(onClick = onKembali, enabled = !sedang) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        bottomBar = {
            Surface {
                Button(
                    enabled = valid && !sedang, shape = MaterialTheme.shapes.small,
                    onClick = {
                        simpan(nama.trim(), harga.toLong(), modal.toLongOrNull() ?: 0L, stok.toInt(), barcode.trim())
                    },
                    modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 52.dp),
                ) { Text(stringResource(if ((stok.toIntOrNull() ?: 0) > 0) R.string.cepat_tambah else R.string.simpan)) }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(barcode, { barcode = it }, modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = cv.offcash.pos.ui.theme.LocalWarnaPos.current.suksesWadah,
                    unfocusedTextColor = cv.offcash.pos.ui.theme.LocalWarnaPos.current.padaSuksesWadah,
                ),
                label = { Text(stringResource(R.string.cepat_barcode)) }, singleLine = true, enabled = !sedang)
            OutlinedTextField(nama, { nama = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.produk_nama)) }, singleLine = true, enabled = !sedang)
            OutlinedTextField(harga, { harga = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.produk_harga_jual)) }, singleLine = true, enabled = !sedang,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(stok, { stok = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.scan_produk_cepat_stock)) }, singleLine = true, enabled = !sedang,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            if (!valid && nama.isNotBlank() && harga.isNotBlank() && stok.isNotBlank()) {
                Text(stringResource(R.string.scan_produk_cepat_validasi), color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            } else {
                Text(stringResource(R.string.scan_produk_cepat_info), style = MaterialTheme.typography.bodySmall)
            }
            OutlinedTextField(modal, { modal = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.scan_produk_cepat_hpp)) }, singleLine = true, enabled = !sedang,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            pesan?.let { Text(teksPesan(it), color = if (it.galat) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface) }
        }
    }
}
