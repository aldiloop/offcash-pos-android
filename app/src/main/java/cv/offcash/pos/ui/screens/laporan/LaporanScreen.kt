package cv.offcash.pos.ui.screens.laporan

import android.content.Intent
import cv.offcash.pos.ui.screens.KartuPos
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.clickable
import cv.offcash.pos.data.repository.RingkasanLaporan
import cv.offcash.pos.data.repository.ArusKas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cv.offcash.pos.R
import cv.offcash.pos.ui.screens.ChipPilihan
import cv.offcash.pos.ui.adaptif.LocalUkuranLayar
import cv.offcash.pos.ui.adaptif.batasLebarKonten
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.VerticalDivider
import cv.offcash.pos.data.Expense
import cv.offcash.pos.ui.screens.auth.teksPesan
import cv.offcash.pos.ui.screens.kasir.metodeLabel
import cv.offcash.pos.ui.viewmodel.LaporanViewModel
import cv.offcash.pos.ui.viewmodel.PeriodeLaporan
import cv.offcash.pos.util.RupiahFormatter
import cv.offcash.pos.util.StatusFoodCost
import cv.offcash.pos.util.TanggalFormatter
import cv.offcash.pos.util.formatPersen
import cv.offcash.pos.ui.theme.GayaUang
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import cv.offcash.pos.util.statusFoodCost

/**
 * Laporan & analitik (T16, R22–R24): ringkasan (omzet − retur, laba kotor/bersih),
 * arus kas per metode, 10 produk terlaris, grafik omzet harian, pengeluaran,
 * ekspor CSV (dengan peringatan "File CSV tidak terenkripsi").
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LaporanScreen(
    onKembali: () -> Unit,
    vm: LaporanViewModel = viewModel(factory = LaporanViewModel.Factory),
) {
    val premium = cv.offcash.pos.ui.theme.LocalPremium.current
    val state by vm.state.collectAsStateWithLifecycle()
    val syncAktif by vm.syncAktif.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var tambahPengeluaran by remember { mutableStateOf(false) }
    var editPengeluaran by remember { mutableStateOf<Expense?>(null) }
    var hapusPengeluaran by remember { mutableStateOf<Expense?>(null) }
    var konfirmasiCsv by remember { mutableStateOf(false) }
    var analitikTerbuka by remember { mutableStateOf(false) }
    var pengeluaranTerbuka by remember { mutableStateOf(false) }
    var eksporTerbuka by remember { mutableStateOf(false) }
    var kalenderTerbuka by remember { mutableStateOf(false) }
    var kustomDari by remember { mutableStateOf("") }
    var kustomSampai by remember { mutableStateOf("") }

    val simpanCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val isi = state.csvSiap ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(isi.toByteArray(Charsets.UTF_8))
            }
            vm.csvDitulis()
        } catch (e: Exception) {
            // Gagal tulis: pengguna bisa mencoba lagi dari layar yang sama.
        }
    }

    // teksPesan adalah @Composable: hitung di scope composable, bukan di LaunchedEffect.
    val teksPesanSnackbar = state.pesan?.let { teksPesan(it) }

    LaunchedEffect(state.pesan) {
        teksPesanSnackbar?.let {
            snackbar.showSnackbar(it)
            vm.pesanDitampilkan()
        }
    }

    LaunchedEffect(state.csvSiap) {
        state.csvSiap?.let {
            simpanCsv.launch("laporan-offcash-pos-" + TanggalFormatter.yyyymmdd(java.time.LocalDate.now()) + ".csv")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.laporan_judul)) },
                actions = { IconButton(onClick = { kalenderTerbuka = !kalenderTerbuka }) { Icon(Icons.Filled.DateRange, contentDescription = stringResource(R.string.laporan_periode_kustom)) } },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        // Bagian kiri: periode + angka ringkasan; kanan: grafik, terlaris, pengeluaran, ekspor.
        // HP/tablet potret: satu kolom berurutan. Tablet landscape: dua kolom (R50-AC4).
        val bagianKiri: @Composable ColumnScope.() -> Unit = {
            FilterPeriodeLaporan(state.periode) { kalenderTerbuka = false; vm.ubahPeriode(it) }
            // Rentang kustom (T16.4): tanggal yyyy-MM-dd; tombol tampil hanya saat periode KUSTOM.
            if (kalenderTerbuka || state.periode == PeriodeLaporan.KUSTOM) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kustomDari,
                        onValueChange = { kustomDari = it },
                        label = { Text(stringResource(R.string.laporan_kustom_dari)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = kustomSampai,
                        onValueChange = { kustomSampai = it },
                        label = { Text(stringResource(R.string.laporan_kustom_sampai)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                // Tombol di baris sendiri agar dua kolom tanggal cukup lebar di HP.
                Button(onClick = { vm.ubahKustom(kustomDari, kustomSampai) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.laporan_periode_kustom))
                }
            }

            if (premium && vm.bolehSemuaOutlet && state.jumlahOutlet > 1) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.semuaOutlet, onCheckedChange = vm::ubahSemuaOutlet)
                    Text(stringResource(R.string.laporan_semua_outlet))
                }
                if (state.semuaOutlet && !syncAktif) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer) {
                        Text(
                            stringResource(R.string.laporan_sync_belum_aktif),
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }

            state.ringkasan?.let { r ->
                RingkasanLaporanKartu(r)
                if (premium) TrenOmzetKartu(state.omzetHarian, state.periode, state.omzetPerJam)
            }

        }
        val bagianKanan: @Composable ColumnScope.() -> Unit = {
            RincianLaporanMenu(
                analitikTerbuka = analitikTerbuka,
                pengeluaranTerbuka = pengeluaranTerbuka,
                eksporTerbuka = eksporTerbuka,
                onPenjualan = { analitikTerbuka = !analitikTerbuka; pengeluaranTerbuka = false; eksporTerbuka = false },
                onPengeluaran = { pengeluaranTerbuka = !pengeluaranTerbuka; analitikTerbuka = false; eksporTerbuka = false },
                onEkspor = { eksporTerbuka = !eksporTerbuka; analitikTerbuka = false; pengeluaranTerbuka = false },
            )
            if (analitikTerbuka) {
                state.ringkasan?.let { r ->
                    KartuPos(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            BarisLaporan(stringResource(R.string.laporan_laba_bersih), RupiahFormatter.format(r.labaBersih), tebal = true)
                        }
                    }
                    if (premium) RasioHppKartu(r, state.foodCostPersen)
                }
            // Setoran konsinyasi per penitip (R47-AC3): hanya tampil bila ada barang titipan terjual.
            if (state.konsinyasi.isNotEmpty()) {
                KartuPos(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.konsinyasi_laporan_judul), style = MaterialTheme.typography.titleMedium)
                        state.konsinyasi.forEach { k ->
                            Text(
                                stringResource(R.string.konsinyasi_laporan_baris, k.namaPenitip, k.qtyTerjual, RupiahFormatter.format(k.totalSetor)),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Text(
                            stringResource(R.string.konsinyasi_laporan_total, RupiahFormatter.format(state.konsinyasi.sumOf { it.totalSetor })),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }
            }
            state.arusKas?.let { ArusKasKartu(it) }
            }
            if (premium && analitikTerbuka) {
            KartuPos(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.laporan_top_produk), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { vm.ubahUrutQty(!state.urutQty) }) {
                            Text(
                                stringResource(
                                    if (state.urutQty) R.string.laporan_top_omzet else R.string.laporan_top_qty
                                )
                            )
                        }
                    }
                    if (state.topProduk.isEmpty()) {
                        Text(stringResource(R.string.produk_kosong))
                    } else {
                        state.topProduk.forEachIndexed { i, p ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        labelPeringkat(i, p.nama),
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        stringResource(R.string.laporan_terjual, p.qty),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(RupiahFormatter.format(p.omzet), style = GayaUang.nominal, modifier = Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                }
            }

            }
            if (pengeluaranTerbuka) {
            Button(
                onClick = { tambahPengeluaran = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.laporan_pengeluaran_tambah)) }
            if (state.pengeluaran.isNotEmpty()) {
                // Edit/hapus pengeluaran (T16.2).
                state.pengeluaran.forEach { e ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(e.kategori, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(RupiahFormatter.format(e.jumlah), style = GayaUang.nominal)
                        Row {
                            TextButton(onClick = { editPengeluaran = e }) { Text(stringResource(R.string.edit)) }
                            TextButton(onClick = { hapusPengeluaran = e }) { Text(stringResource(R.string.hapus)) }
                        }
                    }
                }
            }

            }
            if (eksporTerbuka) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { konfirmasiCsv = true },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.laporan_ekspor_csv)) }
                // Bagikan ringkasan sebagai teks (T16.7, R23-AC4); bukan file, tanpa peringatan CSV.
                OutlinedButton(
                    onClick = {
                        val teks = vm.teksLaporan()
                        if (teks.isNotEmpty()) {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, teks)
                            }
                            context.startActivity(Intent.createChooser(intent, context.getString(R.string.laporan_bagikan)))
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.laporan_bagikan)) }
            }
        }
        if (LocalUkuranLayar.current.duaPanel) {
            Row(Modifier.fillMaxSize().padding(padding)) {
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = bagianKiri,
                )
                VerticalDivider()
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = bagianKanan,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .batasLebarKonten()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                bagianKiri()
                bagianKanan()
            }
        }
    }

    if (konfirmasiCsv) {
        AlertDialog(
            onDismissRequest = { konfirmasiCsv = false },
            title = { Text(stringResource(R.string.laporan_ekspor_csv)) },
            text = { Text(stringResource(R.string.laporan_csv_peringatan)) },
            confirmButton = { TextButton(onClick = { konfirmasiCsv = false; vm.siapkanCsv() }) { Text(stringResource(R.string.laporan_ekspor_csv)) } },
            dismissButton = { TextButton(onClick = { konfirmasiCsv = false }) { Text(stringResource(R.string.batal)) } },
        )
    }
    if (tambahPengeluaran) {
        var kategori by remember { mutableStateOf("") }
        var jumlah by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { tambahPengeluaran = false },
            title = { Text(stringResource(R.string.laporan_pengeluaran_tambah)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = kategori, onValueChange = { kategori = it }, label = { Text(stringResource(R.string.laporan_pengeluaran_kategori)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = jumlah, onValueChange = { jumlah = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.laporan_pengeluaran_jumlah)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.catatPengeluaran(kategori, jumlah.toLongOrNull() ?: 0)
                        tambahPengeluaran = false
                    },
                    enabled = kategori.isNotBlank(),
                ) { Text(stringResource(R.string.simpan)) }
            },
            dismissButton = {
                TextButton(onClick = { tambahPengeluaran = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }

    // Ubah pengeluaran (T16.2).
    editPengeluaran?.let { lama ->
        var kategori by remember(lama.id) { mutableStateOf(lama.kategori) }
        var jumlah by remember(lama.id) { mutableStateOf(lama.jumlah.toString()) }
        AlertDialog(
            onDismissRequest = { editPengeluaran = null },
            title = { Text(stringResource(R.string.pengeluaran_edit)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = kategori, onValueChange = { kategori = it }, label = { Text(stringResource(R.string.laporan_pengeluaran_kategori)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = jumlah, onValueChange = { jumlah = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.laporan_pengeluaran_jumlah)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.ubahPengeluaran(lama.id, kategori, jumlah.toLongOrNull() ?: 0)
                        editPengeluaran = null
                    },
                    enabled = kategori.isNotBlank(),
                ) { Text(stringResource(R.string.simpan)) }
            },
            dismissButton = {
                TextButton(onClick = { editPengeluaran = null }) { Text(stringResource(R.string.batal)) }
            },
        )
    }

    // Hapus pengeluaran (T16.2).
    hapusPengeluaran?.let { target ->
        AlertDialog(
            onDismissRequest = { hapusPengeluaran = null },
            title = { Text(stringResource(R.string.pengeluaran_hapus)) },
            text = { Text(target.kategori + ": " + RupiahFormatter.format(target.jumlah)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.hapusPengeluaran(target.id)
                        hapusPengeluaran = null
                    },
                ) { Text(stringResource(R.string.hapus)) }
            },
            dismissButton = {
                TextButton(onClick = { hapusPengeluaran = null }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
}

/** A single row at normal handset font sizes; two rows only when accessibility needs it. */
@Composable
internal fun FilterPeriodeLaporan(periode: PeriodeLaporan, onPilih: (PeriodeLaporan) -> Unit) {
    val labels = listOf(
        PeriodeLaporan.HARI_INI to R.string.laporan_periode_hari_ini,
        PeriodeLaporan.TUJUH_HARI to R.string.laporan_periode_tujuh_hari,
        PeriodeLaporan.BULAN_INI to R.string.laporan_periode_bulan_ini,
    )
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth().selectableGroup()) {
        val duaBaris = LocalDensity.current.fontScale > 1.45f
        Column(Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (baris in labels.chunked(if (duaBaris) 1 else 3)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    baris.forEach { (p, label) ->
                        val dipilih = p == periode
                        Surface(
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                .selectable(selected = dipilih, role = Role.Tab, onClick = { onPilih(p) }),
                            shape = RoundedCornerShape(10.dp),
                            color = if (dipilih) MaterialTheme.colorScheme.primary else Color.Transparent,
                        ) {
                            Box(Modifier.padding(horizontal = 6.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(stringResource(label), color = if (dipilih) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun RingkasanLaporanKartu(r: RingkasanLaporan) {
    var info by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.laporan_ringkasan_penjualan), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = { info = true }) { Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.laporan_info_laba)) }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val satuKolom = maxWidth < 270.dp || LocalDensity.current.fontScale > 1.35f
            val metrics = listOf(
                Triple(stringResource(R.string.laporan_omzet), RupiahFormatter.format(r.omzet), false),
                Triple(stringResource(R.string.laporan_jumlah_transaksi), r.jumlahTransaksi.toString(), false),
                Triple(stringResource(R.string.laporan_laba_kotor), RupiahFormatter.format(r.labaKotor), true),
                Triple(stringResource(R.string.laporan_rata_transaksi_label), RupiahFormatter.format(if (r.jumlahTransaksi > 0) r.omzet / r.jumlahTransaksi else 0L), false),
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (items in metrics.chunked(if (satuKolom) 1 else 2)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for ((label, nilai, laba) in items) {
                            KartuPos(modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(nilai, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (laba && nilai.startsWith("-")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (r.service != 0L || r.pajak != 0L) {
            if (r.service != 0L) BarisLaporan(stringResource(R.string.laporan_service), RupiahFormatter.format(r.service))
            if (r.pajak != 0L) BarisLaporan(stringResource(R.string.laporan_pajak), RupiahFormatter.format(r.pajak))
        }
    }
    if (info) AlertDialog(
        onDismissRequest = { info = false },
        title = { Text(stringResource(R.string.laporan_info_laba)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.laporan_laba_bersih_catatan))
                Text(stringResource(R.string.laporan_laba_bersih) + ": " + RupiahFormatter.format(r.labaBersih))
                if (r.jumlahTransaksi > 0) Text(stringResource(R.string.laporan_rata_transaksi, RupiahFormatter.format(r.omzet / r.jumlahTransaksi)))
                if (r.pajak != 0L) Text(stringResource(R.string.laporan_pajak_keterangan))
            }
        },
        confirmButton = { TextButton(onClick = { info = false }) { Text(stringResource(R.string.laporan_tutup_info)) } },
    )
}

@Composable
internal fun TrenOmzetKartu(data: List<cv.offcash.pos.data.dao.OmzetHarian>, periode: PeriodeLaporan = PeriodeLaporan.TUJUH_HARI, perJam: List<cv.offcash.pos.data.dao.OmzetPerJam> = emptyList()) {
    KartuPos(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.laporan_tren_omzet), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(stringResource(if (periode == PeriodeLaporan.HARI_INI) R.string.laporan_periode_hari_ini else if (periode == PeriodeLaporan.TUJUH_HARI) R.string.laporan_periode_tujuh_hari else if (periode == PeriodeLaporan.BULAN_INI) R.string.laporan_periode_bulan_ini else R.string.laporan_periode_kustom), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (periode == PeriodeLaporan.HARI_INI && perJam.any { it.omzet != 0L }) GrafikBatangPerJam(data = perJam, modifier = Modifier.fillMaxWidth())
            else if (data.isEmpty() || data.all { it.omzet == 0L }) {
                Text(stringResource(R.string.laporan_food_cost_kosong), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else GrafikBatangOmzet(data = data, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun RincianLaporanMenu(analitikTerbuka: Boolean, pengeluaranTerbuka: Boolean, eksporTerbuka: Boolean,
    onPenjualan: () -> Unit, onPengeluaran: () -> Unit, onEkspor: () -> Unit) {
    KartuPos(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column {
            BarisMenuLaporan(Icons.Filled.Assessment, R.string.laporan_menu_penjualan, R.string.laporan_menu_penjualan_info, analitikTerbuka, onPenjualan)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            BarisMenuLaporan(Icons.Filled.ReceiptLong, R.string.laporan_menu_pengeluaran, R.string.laporan_menu_pengeluaran_info, pengeluaranTerbuka, onPengeluaran)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            BarisMenuLaporan(Icons.Filled.Share, R.string.laporan_menu_ekspor, R.string.laporan_menu_ekspor_info, eksporTerbuka, onEkspor)
        }
    }
}
@Composable
private fun BarisMenuLaporan(ikon: androidx.compose.ui.graphics.vector.ImageVector, judul: Int, keterangan: Int, aktif: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Box(Modifier.padding(9.dp), contentAlignment = Alignment.Center) { Icon(ikon, contentDescription = null) }
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(judul), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(stringResource(keterangan), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(if (aktif) Icons.Filled.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun RasioHppKartu(r: RingkasanLaporan, persen: Double?) {
    var info by remember { mutableStateOf(false) }
    KartuPos(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.laporan_food_cost_judul), style = MaterialTheme.typography.titleSmall)
                    if (persen == null) {
                        Text(stringResource(R.string.laporan_food_cost_kosong), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        val status = statusFoodCost(persen)
                        Text(formatPersen(persen), style = MaterialTheme.typography.titleLarge, color = when (status) {
                            StatusFoodCost.AMAN -> MaterialTheme.colorScheme.primary
                            StatusFoodCost.WASPADA -> MaterialTheme.colorScheme.tertiary
                            StatusFoodCost.TERLALU_TINGGI -> MaterialTheme.colorScheme.error
                        })
                        Text(stringResource(when (status) {
                            StatusFoodCost.AMAN -> R.string.laporan_food_cost_aman
                            StatusFoodCost.WASPADA -> R.string.laporan_food_cost_waspada
                            StatusFoodCost.TERLALU_TINGGI -> R.string.laporan_food_cost_tinggi
                        }), style = MaterialTheme.typography.bodySmall)
                    }
                }
                IconButton(onClick = { info = true }) {
                    Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.laporan_info_hpp))
                }
            }
            if (persen != null) BarisLaporan(stringResource(R.string.laporan_food_cost_hpp), RupiahFormatter.format(r.hpp))
        }
    }
    if (info) AlertDialog(
        onDismissRequest = { info = false },
        title = { Text(stringResource(R.string.laporan_info_hpp)) },
        text = { Text(stringResource(R.string.laporan_food_cost_catatan), modifier = Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = { info = false }) { Text(stringResource(R.string.laporan_tutup_info)) } },
    )
}

@Composable
internal fun ArusKasKartu(a: ArusKas) {
    var detail by remember { mutableStateOf(false) }
    KartuPos(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.laporan_arus_kas), style = MaterialTheme.typography.titleSmall)
            BarisLaporan(stringResource(R.string.laporan_kas_masuk), RupiahFormatter.format(a.totalMasuk))
            BarisLaporan(stringResource(R.string.laporan_kas_keluar), RupiahFormatter.format(a.totalKeluar))
            HorizontalDivider()
            BarisLaporan(stringResource(R.string.laporan_kas_bersih), RupiahFormatter.format(a.bersih), tebal = true)
            if (a.perMetode.isNotEmpty()) {
                TextButton(onClick = { detail = !detail }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(if (detail) R.string.laporan_tutup_metode else R.string.laporan_rincian_metode))
                }
                if (detail) a.perMetode.forEach { baris ->
                    BarisLaporan(stringResource(metodeLabel(baris.metode)), RupiahFormatter.format(baris.total))
                }
            }
        }
    }
}

/** Label peringkat produk terlaris: "1. Es Kopi Susu" (indeks mulai 0). */
internal fun labelPeringkat(indeks: Int, nama: String): String = "${indeks + 1}. $nama"

/** Baris angka laporan (Stitch terbaru): label kiri, nilai kanan tabular. */
@Composable
private fun BarisLaporan(
    label: String,
    nilai: String,
    warna: Color = MaterialTheme.colorScheme.onSurface,
    tebal: Boolean = false,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = warna,
            fontWeight = if (tebal) FontWeight.SemiBold else null,
            modifier = Modifier.weight(1f),
        )
        Text(
            nilai,
            style = if (tebal) GayaUang.nominal else MaterialTheme.typography.bodyMedium,
            color = warna,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}
