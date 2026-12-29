package cv.offcash.pos.ui.screens.hpp

import cv.offcash.pos.ui.screens.KartuVc9
import cv.offcash.pos.ui.screens.KepalaKembaliVc9
import cv.offcash.pos.ui.screens.KotakInisialVc9
import cv.offcash.pos.ui.screens.kasir.inisialProduk
import cv.offcash.pos.ui.theme.HijauTerang

import androidx.compose.foundation.clickable
import cv.offcash.pos.ui.theme.GayaUang
import cv.offcash.pos.ui.theme.LocalWarnaPos
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import cv.offcash.pos.ui.screens.KartuPos
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cv.offcash.pos.R
import cv.offcash.pos.data.BahanBaku
import cv.offcash.pos.data.CaraHitungHpp
import cv.offcash.pos.data.PembelianBahan
import cv.offcash.pos.data.Product
import cv.offcash.pos.data.faktorKonversiEfektif
import cv.offcash.pos.data.satuanBeliEfektif
import cv.offcash.pos.ui.screens.auth.teksPesan
import cv.offcash.pos.ui.viewmodel.BarisBiaya
import cv.offcash.pos.ui.viewmodel.DraftBaris
import cv.offcash.pos.ui.viewmodel.HitungHppViewModel
import cv.offcash.pos.util.BahanBelanjaInput
import cv.offcash.pos.util.BarisResep
import cv.offcash.pos.util.RupiahFormatter
import cv.offcash.pos.util.TanggalFormatter
import cv.offcash.pos.util.formatJumlah
import cv.offcash.pos.util.formatPersen
import cv.offcash.pos.util.hargaDariTargetUntung
import cv.offcash.pos.util.hargaSetelahDiskon
import cv.offcash.pos.util.hitungHargaRataRata
import cv.offcash.pos.util.hitungHppMenu
import cv.offcash.pos.util.hitungRincianHppPorsi
import cv.offcash.pos.util.kebutuhanBelanja
import cv.offcash.pos.util.labaSetelahDiskon
import cv.offcash.pos.util.marginBersihDariHarga
import cv.offcash.pos.util.markupDariHarga
import cv.offcash.pos.util.parseJumlahDesimal
import cv.offcash.pos.util.porsiUntukTargetLabaDenganBiayaTetap
import cv.offcash.pos.util.totalBiayaBelanja
import kotlin.math.roundToLong

/** Pilihan cepat jumlah produksi, target untung (%), dan kelipatan pembulatan harga. */
private val PERSEN_CEPAT = listOf(10, 20, 30, 40, 50, 60)
private val KELIPATAN = listOf(100L, 500L, 1000L)

/**
 * HPP: hasil batch → bahan dari master stok → biaya tambahan → harga/laba.
 * Bagian tambahan terlipat dan satu ringkasan HPP + simpan tetap terlihat.
 * Master bahan tetap pada tab terpisah. Draft seluruh produksi, data resep tersimpan per porsi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HitungHppScreen(
    onKembali: () -> Unit,
    produkIdAwal: String? = null,
    vm: HitungHppViewModel = viewModel(factory = HitungHppViewModel.Factory),
) {
    val menu by vm.menu.collectAsStateWithLifecycle()
    val bahan by vm.bahan.collectAsStateWithLifecycle()
    val bahanAktif by vm.bahanAktif.collectAsStateWithLifecycle()
    val riwayat by vm.riwayatPembelian.collectAsStateWithLifecycle()
    val menuTerpilihId by vm.menuTerpilihId.collectAsStateWithLifecycle()
    val produkTerpilih by vm.produkTerpilih.collectAsStateWithLifecycle()
    val draftBaris by vm.draftBaris.collectAsStateWithLifecycle()
    val sedangMenyimpan by vm.sedangMenyimpan.collectAsStateWithLifecycle()
    val draftHasilBatch by vm.draftHasilBatch.collectAsStateWithLifecycle()
    val biayaTenaga by vm.biayaTenaga.collectAsStateWithLifecycle()
    val biayaOverhead by vm.biayaOverhead.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()

    LaunchedEffect(produkIdAwal) { produkIdAwal?.let { vm.pilihMenuAwal(it) } }

    // teksPesan adalah @Composable: hitung di scope composable, bukan di LaunchedEffect.
    val teksPesanSnackbar = pesan?.let { teksPesan(it) }
    HitungHppIsi(
        menu = menu,
        bahan = bahan,
        bahanAktif = bahanAktif,
        riwayat = riwayat,
        menuTerpilihId = menuTerpilihId,
        produkTerpilih = produkTerpilih,
        draftBaris = draftBaris,
        draftHasilBatch = draftHasilBatch,
        biayaTenaga = biayaTenaga,
        biayaOverhead = biayaOverhead,
        sedangMenyimpan = sedangMenyimpan,
        pesan = teksPesanSnackbar,
        onKembali = onKembali,
        onPilihMenu = vm::pilihMenu,
        onSetJumlahProduksi = vm::setJumlahProduksi,
        onUbahDraftQty = vm::ubahDraftQty,
        onHapusDraftBaris = vm::hapusDraftBaris,
        onTambahDraftBaris = vm::tambahDraftBaris,
        onTambahBiaya = vm::tambahBiaya,
        onUbahBiaya = vm::ubahBiaya,
        onHapusBiaya = vm::hapusBiaya,
        onSimpan = vm::simpanKeProduk,
        onSimpanBahan = vm::simpanBahan,
        onBeliBahan = vm::beliBahan,
        onNonaktifkanBahan = vm::nonaktifkanBahan,
        onPesanDitampilkan = vm::pesanDitampilkan,
    )
}

/**
 * Isi layar HPP tanpa ViewModel (param biasa) agar bisa dirender headless di screenshot
 * test (Robolectric tidak memuat .so SQLCipher, jadi VM sungguhan tidak bisa dibuat).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HitungHppIsi(
    menu: List<Product>,
    bahan: List<BahanBaku>,
    bahanAktif: List<BahanBaku>,
    riwayat: List<PembelianBahan>,
    menuTerpilihId: String?,
    produkTerpilih: Product?,
    draftBaris: List<DraftBaris>,
    draftHasilBatch: Int,
    biayaTenaga: List<BarisBiaya>,
    biayaOverhead: List<BarisBiaya>,
    sedangMenyimpan: Boolean,
    pesan: String?,
    onKembali: () -> Unit,
    onPilihMenu: (String?) -> Unit,
    onSetJumlahProduksi: (Int) -> Unit,
    onUbahDraftQty: (String, Double) -> Unit,
    onHapusDraftBaris: (String) -> Unit,
    onTambahDraftBaris: (String, Double) -> Unit,
    onTambahBiaya: (Boolean, String) -> Unit,
    onUbahBiaya: (Boolean, Long, String, Long) -> Unit,
    onHapusBiaya: (Boolean, Long) -> Unit,
    onSimpan: (String, Long, Long, Long, String) -> Unit,
    onSimpanBahan: (BahanBaku?, String, String, String, Double, Long, Double, Double) -> Unit,    onBeliBahan: (BahanBaku, Double, Long) -> Unit,
    onNonaktifkanBahan: (BahanBaku) -> Unit,
    onPesanDitampilkan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(pesan) {
        pesan?.let {
            snackbar.showSnackbar(it)
            onPesanDitampilkan()
        }
    }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var hargaJual by remember { mutableStateOf("") }
    var jumlahTeks by remember { mutableStateOf(draftHasilBatch.coerceAtLeast(1).toString()) }
    var targetPersen by remember { mutableStateOf("") }
    var dariHargaJual by remember { mutableStateOf(true) }
    var kelipatan by remember { mutableLongStateOf(500L) }
    // Isi ulang dari produk tujuan simpan setiap ganti produk (null = menu baru → kosong).
    LaunchedEffect(produkTerpilih) {
        val pilih = produkTerpilih
        hargaJual = pilih?.hargaJual?.takeIf { it > 0 }?.toString() ?: ""
        jumlahTeks = draftHasilBatch.coerceAtLeast(1).toString()
        targetPersen = ""
    }
    // Draft ViewModel adalah sumber hitungan; saat draft eksternal berubah, sinkronkan field.
    // Input kosong/nol tetap invalid sampai pengguna memperbaikinya; jangan simpan nilai lama.
    LaunchedEffect(draftHasilBatch) {
        jumlahTeks = draftHasilBatch.coerceAtLeast(1).toString()
    }

    var namaMenuBaru by remember { mutableStateOf("") }
    var pilihMenuBuka by remember { mutableStateOf(false) }
    var cariBahan by remember { mutableStateOf("") }
    var bahanUntukQty by remember { mutableStateOf<BahanBaku?>(null) }
    var pilihBahanBuka by remember { mutableStateOf(false) }
    var biayaBuka by rememberSaveable { mutableStateOf(false) }
    var hargaSaranBuka by rememberSaveable { mutableStateOf(false) }
    var tambahBaru by remember { mutableStateOf(false) }
    var editBahan by remember { mutableStateOf<BahanBaku?>(null) }
    var beliBahan by remember { mutableStateOf<BahanBaku?>(null) }
    var nonaktifBahan by remember { mutableStateOf<BahanBaku?>(null) }
    var lainnyaBuka by rememberSaveable { mutableStateOf(false) }
    var targetLaba by remember { mutableStateOf("") }
    var porsiBelanja by remember { mutableStateOf("") }
    var diskon by remember { mutableStateOf("") }

    // --- Hitungan (semua total untuk seluruh produksi; per porsi = total ÷ jumlah) ---
    val jumlahProduksi = draftHasilBatch.coerceAtLeast(1)
    val petaBahan = bahan.associateBy { it.id }
    val barisTampil = draftBaris.mapNotNull { d -> petaBahan[d.bahanId]?.let { b -> d to b } }
    val totalBahan = hitungHppMenu(barisTampil.map { (d, b) -> BarisResep(d.qtyTampil, b.hargaPerSatuan) })
    val totalTenaga = biayaTenaga.sumOf { it.nilai }
    val totalOverhead = biayaOverhead.sumOf { it.nilai }
    val totalProduksi = totalBahan + totalTenaga + totalOverhead
    // Rumus yang sama dipakai BahanBakuRepository untuk Product.hpp (Keputusan Owner 1).
    val rincianPorsi = hitungRincianHppPorsi(
        barisTampil.map { (d, b) -> BarisResep(d.qtyTampil, b.hargaPerSatuan) },
        jumlahProduksi, totalTenaga, totalOverhead,
    )
    val bahanPorsi = rincianPorsi.bahan
    val tenagaPorsi = rincianPorsi.tenagaKerja
    val overheadPorsi = rincianPorsi.overhead
    val hppPorsi = rincianPorsi.total
    val targetVal = targetPersen.trim().replace(',', '.').toDoubleOrNull()
    val hargaTarget = targetVal?.let { hargaDariTargetUntung(hppPorsi, it, dariHargaJual, kelipatan) } ?: 0L
    val ikutTarget = hargaTarget > 0
    val hargaFinal = if (ikutTarget) hargaTarget else hargaJual.toLongOrNull() ?: 0L
    val untungPorsi = hargaFinal - hppPorsi
    val biayaLainPorsi = tenagaPorsi + overheadPorsi

    val menuBaru = menuTerpilihId == null
    val jumlahValid = cv.offcash.pos.util.jumlahProduksiValid(jumlahTeks) == draftHasilBatch
    val bisaSimpan = !pilihBahanBuka && bahanUntukQty == null && jumlahValid && draftBaris.isNotEmpty() && barisTampil.size == draftBaris.size && (if (menuBaru) namaMenuBaru.isNotBlank() else produkTerpilih?.id == menuTerpilihId) && (if (targetPersen.isNotBlank()) ikutTarget else hargaJual.isBlank() || hargaJual.toLongOrNull() != null)
    val inputSiap = jumlahValid && barisTampil.isNotEmpty() && barisTampil.size == draftBaris.size

    Scaffold(
        modifier = modifier.imePadding(),
        topBar = {
            KepalaKembaliVc9(
                judul = stringResource(R.string.hpp_tab_nav),
                onKembali = onKembali,
            )
        },
        bottomBar = {
            if (tab == 0) {
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
                    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                        val sempit = maxWidth < 300.dp || LocalDensity.current.fontScale > 1.25f
                        val hasil: @Composable () -> Unit = {
                            Column {
                                Text(stringResource(R.string.hpp_per_porsi_label), style = MaterialTheme.typography.labelMedium)
                                Text(
                                    if (inputSiap) RupiahFormatter.format(hppPorsi) else "—",
                                    style = GayaUang.nominal.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                if (!jumlahValid) Text(stringResource(R.string.hpp_porsi_invalid), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                else if (inputSiap && hargaFinal > 0) Text(
                                    stringResource(R.string.hpp_laba_ringkas, RupiahFormatter.format(untungPorsi)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (untungPorsi < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        val simpan: @Composable (Modifier) -> Unit = { m ->
                            Button(
                                onClick = { onSimpan(namaMenuBaru, tenagaPorsi, overheadPorsi, hargaFinal, jumlahTeks) },
                                enabled = bisaSimpan && !sedangMenyimpan,
                                shape = RoundedCornerShape(12.dp),
                                modifier = m.heightIn(min = 48.dp),
                            ) { Text(stringResource(R.string.hpp_simpan_ringkas)) }
                        }
                        if (sempit) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            hasil(); simpan(Modifier.fillMaxWidth())
                        } else Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) { hasil() }
                            simpan(Modifier.weight(1f))
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            SegmenTabHpp(tab, pilih = { tab = it })
            if (tab == 1) {
                TabBahan(
                    bahan = bahan,
                    riwayat = riwayat,
                    onTambah = { tambahBaru = true },
                    onUbah = { editBahan = it },
                    onBeli = { beliBahan = it },
                    onNonaktif = { nonaktifBahan = it },
                )
            } else LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp).testTag("hpp-list"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { Box(Modifier.padding(top = 2.dp)) }
                // Identitas menu dan hasil produksi, tanpa deretan chip yang memenuhi layar.
                item {
                    KartuBagian(stringResource(R.string.hpp_data_produksi_ringkas)) {
                        Box {
                            Surface(onClick = { pilihMenuBuka = true }, shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp).heightIn(min = 40.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Text(produkTerpilih?.nama ?: stringResource(R.string.hpp_simpan_menu_baru),
                                        style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.hpp_ganti))
                                }
                            }
                            DropdownMenu(expanded = pilihMenuBuka, onDismissRequest = { pilihMenuBuka = false }) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.hpp_menu_baru_opsi)) },
                                    onClick = { namaMenuBaru = ""; onPilihMenu(null); pilihMenuBuka = false })
                                menu.forEach { m ->
                                    DropdownMenuItem(text = { Text(m.nama) },
                                        onClick = { onPilihMenu(m.id); pilihMenuBuka = false })
                                }
                            }
                        }
                        if (menuBaru) OutlinedTextField(
                            value = namaMenuBaru, onValueChange = { namaMenuBaru = it },
                            label = { Text(stringResource(R.string.hpp_simpan_nama_menu)) },
                            singleLine = true, modifier = Modifier.fillMaxWidth(),
                        )
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val jumlahInput: @Composable (Modifier) -> Unit = { m ->
                                OutlinedTextField(
                                    value = jumlahTeks, isError = !jumlahValid,
                                    onValueChange = {
                                        jumlahTeks = it
                                        cv.offcash.pos.util.jumlahProduksiValid(it)?.let(onSetJumlahProduksi)
                                    },
                                    label = { Text(stringResource(R.string.hpp_porsi_ringkas)) },
                                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = m,
                                )
                            }
                            val hargaInput: @Composable (Modifier) -> Unit = { m ->
                                OutlinedTextField(
                                    value = if (ikutTarget) hargaTarget.toString() else hargaJual,
                                    onValueChange = { targetPersen = ""; hargaJual = it.filter(Char::isDigit).take(12) },
                                    label = { Text(stringResource(R.string.hpp_harga_jual)) },
                                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = m,
                                )
                            }
                            if (maxWidth < 260.dp || LocalDensity.current.fontScale > 1.25f) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                jumlahInput(Modifier.fillMaxWidth()); hargaInput(Modifier.fillMaxWidth())
                            } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                jumlahInput(Modifier.weight(.8f)); hargaInput(Modifier.weight(1.2f))
                            }
                        }
                        Text(stringResource(R.string.hpp_batch_hint), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                // Semua bahan tetap diambil dari master stok; ketuk jumlah untuk edit.
                item {
                    KartuBagian(stringResource(R.string.hpp_bahan_ringkas)) {
                        if (barisTampil.isEmpty()) Text(stringResource(R.string.resep_kosong), style = MaterialTheme.typography.bodySmall)
                        barisTampil.forEach { (d, b) ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).heightIn(min = 48.dp).clickable(role = androidx.compose.ui.semantics.Role.Button) { pilihBahanBuka = false; bahanUntukQty = b }.padding(vertical = 6.dp)) {
                                    Text(b.nama, style = MaterialTheme.typography.titleSmall)
                                    Text(formatJumlah(d.qtyTampil) + " " + b.satuan + "  ×  " + RupiahFormatter.format(b.hargaPerSatuan),
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(RupiahFormatter.format(hitungHppMenu(listOf(BarisResep(d.qtyTampil, b.hargaPerSatuan)))),
                                    style = MaterialTheme.typography.labelLarge)
                                IconButton(onClick = { onHapusDraftBaris(b.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.hapus))
                                }
                            }
                            HorizontalDivider()
                        }
                        if (draftBaris.size != barisTampil.size) Text(stringResource(R.string.hpp_bahan_tidak_tersedia), color = MaterialTheme.colorScheme.error)
                        BarisAngka(stringResource(R.string.hpp_bahan_total), RupiahFormatter.format(totalBahan))
                        OutlinedButton(onClick = { cariBahan = ""; bahanUntukQty = null; pilihBahanBuka = !pilihBahanBuka }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Icon(Icons.Filled.Add, null); Text(stringResource(R.string.hpp_tambah_bahan_ringkas))
                        }
                        if (pilihBahanBuka) {
                            val sudah = draftBaris.map { it.bahanId }.toSet()
                            val pilihan = bahanAktif.filter { it.id !in sudah && it.nama.contains(cariBahan.trim(), ignoreCase = true) }
                            OutlinedTextField(value = cariBahan, onValueChange = { cariBahan = it },
                                label = { Text(stringResource(R.string.hpp_cari_bahan)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                                pilihan.forEach { b ->
                                    TextButton(onClick = { pilihBahanBuka = false; bahanUntukQty = b }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                        Column(Modifier.fillMaxWidth()) {
                                            Text(b.nama); Text(RupiahFormatter.format(b.hargaPerSatuan) + "/" + b.satuan, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                            if (pilihan.isEmpty()) Text(stringResource(R.string.hpp_bahan_pilihan_kosong), style = MaterialTheme.typography.bodySmall)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                TextButton(onClick = { pilihBahanBuka = false }) { Text(stringResource(R.string.batal)) }
                                TextButton(onClick = { pilihBahanBuka = false; tambahBaru = true }) { Text(stringResource(R.string.hpp_bahan_baru_chip)) }
                            }
                        }
                        bahanUntukQty?.let { b ->
                            val awal = draftBaris.firstOrNull { it.bahanId == b.id }?.qtyTampil
                            var qty by remember(b.id, awal) { mutableStateOf(awal?.let(::formatJumlah) ?: "") }
                            val qtyVal = parseJumlahDesimal(qty)
                            HorizontalDivider()
                            Text(stringResource(R.string.hpp_jumlah_bahan_judul, b.nama), style = MaterialTheme.typography.titleSmall)
                            OutlinedTextField(value = qty, onValueChange = { qty = saringDesimal(it) },
                                label = { Text(stringResource(R.string.hpp_jumlah_bahan_label, b.satuan)) },
                                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                            qtyVal?.let { BarisAngka(stringResource(R.string.hpp_subtotal_label), RupiahFormatter.format(hitungHppMenu(listOf(BarisResep(it, b.hargaPerSatuan))))) }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { bahanUntukQty = null }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.batal)) }
                                Button(onClick = {
                                    qtyVal?.let {
                                        if (awal != null) onUbahDraftQty(b.id, it) else onTambahDraftBaris(b.id, it)
                                        bahanUntukQty = null; cariBahan = ""
                                    }
                                }, enabled = qtyVal != null, modifier = Modifier.weight(1f)) {
                                    Text(stringResource(if (awal != null) R.string.simpan else R.string.hpp_tambah))
                                }
                            }
                        }
                    }
                }
                // Biaya tambahan selalu ikut HPP; buka hanya untuk pengisian atau koreksi.
                item {
                    KartuBagian(stringResource(R.string.hpp_biaya_tambahan_ringkas)) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = androidx.compose.ui.semantics.Role.Button) { biayaBuka = !biayaBuka },
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(RupiahFormatter.format(totalTenaga + totalOverhead), style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(R.string.hpp_biaya_tambahan_hint), style = MaterialTheme.typography.bodySmall)
                            }
                            Icon(if (biayaBuka) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.hpp_buka_biaya))
                        }
                        if (biayaBuka) {
                            KartuBiaya(
                                judul = stringResource(R.string.hpp_tenaga_kerja_judul),
                                baris = biayaTenaga, opsi = stringArrayResource(R.array.hpp_opsi_tenaga).toList(),
                                labelDefault = stringResource(R.string.hpp_tenaga_kerja_judul), labelTotal = stringResource(R.string.hpp_total_tenaga),
                                total = totalTenaga, onTambah = { onTambahBiaya(true, it) },
                                onUbah = { id, u, n -> onUbahBiaya(true, id, u, n) }, onHapus = { onHapusBiaya(true, it) },
                            )
                            KartuBiaya(
                                judul = stringResource(R.string.hpp_overhead_judul),
                                baris = biayaOverhead, opsi = stringArrayResource(R.array.hpp_opsi_overhead).toList(),
                                labelDefault = stringResource(R.string.hpp_overhead_judul), labelTotal = stringResource(R.string.hpp_total_overhead),
                                total = totalOverhead, onTambah = { onTambahBiaya(false, it) },
                                onUbah = { id, u, n -> onUbahBiaya(false, id, u, n) }, onHapus = { onHapusBiaya(false, it) },
                            )
                        }
                    }
                }
                // Harga jual manual dahulu; saran margin/markup hanya saat dibutuhkan.
                item {
                    KartuBagian(stringResource(R.string.hpp_harga_ringkas)) {
                        if (inputSiap) {
                            BarisAngka(stringResource(R.string.hpp_total_produksi, jumlahProduksi), RupiahFormatter.format(totalProduksi))
                            Text(stringResource(R.string.hpp_ringkas_batch, RupiahFormatter.format(totalProduksi), jumlahProduksi),
                                style = MaterialTheme.typography.bodySmall)
                        }
                        if (hargaFinal > 0 && inputSiap) {
                            marginBersihDariHarga(hppPorsi, hargaFinal)?.let { BarisAngka(stringResource(R.string.harga_margin_bersih), formatPersen(it)) }
                            if (untungPorsi < 0) Text(stringResource(R.string.hpp_rugi), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        } else Text(stringResource(R.string.hpp_isi_harga_dulu), style = MaterialTheme.typography.bodySmall)
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = androidx.compose.ui.semantics.Role.Button) { hargaSaranBuka = !hargaSaranBuka },
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.hpp_saran_harga_ringkas), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                            Icon(if (hargaSaranBuka) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null)
                        }
                        if (hargaSaranBuka) {
                            Text(stringResource(R.string.hpp_untung_dari), style = MaterialTheme.typography.labelLarge)
                            BarisChip(listOf(true, false), dariHargaJual,
                                label = { stringResource(if (it) R.string.hpp_dari_harga else R.string.hpp_dari_modal) }, onPilih = { dariHargaJual = it })
                            BarisChip(PERSEN_CEPAT, PERSEN_CEPAT.firstOrNull { targetVal == it.toDouble() },
                                label = { formatPersen(it.toDouble()) }, onPilih = { targetPersen = it.toString() })
                            OutlinedTextField(value = targetPersen, onValueChange = { targetPersen = saringDesimal(it) },
                                label = { Text(stringResource(R.string.hpp_persen_lain)) }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                            Text(stringResource(R.string.hpp_dibulatkan), style = MaterialTheme.typography.labelLarge)
                            BarisChip(KELIPATAN, kelipatan, label = { RupiahFormatter.format(it) }, onPilih = { kelipatan = it })
                            if (targetPersen.isNotBlank() && !ikutTarget) Text(stringResource(R.string.hpp_target_invalid), color = MaterialTheme.colorScheme.error)
                            if (ikutTarget) BarisAngka(stringResource(R.string.hpp_ringkasan_harga_jual), RupiahFormatter.format(hargaTarget))
                        }
                    }
                }
                // Catatan bahan (design fresh HPP): pengingat perbarui harga di tab Bahan.
                item {
                    Text(
                        stringResource(R.string.hpp_catatan_bahan),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                // Hitung lainnya (terlipat): target penjualan, kebutuhan belanja, simulasi promo.
                item {
                    KartuPos(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { lainnyaBuka = !lainnyaBuka }.heightIn(min = 40.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(stringResource(R.string.hpp_lainnya), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Icon(if (lainnyaBuka) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = null)
                            }
                            if (lainnyaBuka && !inputSiap) {
                                Text(stringResource(R.string.hpp_isi_harga_dulu), style = MaterialTheme.typography.bodySmall)
                            }
                            if (lainnyaBuka && inputSiap) {
                                if (inputSiap && hargaFinal > 0 && hppPorsi > 0) {
                                    DonatMargin(hppPorsi, hargaFinal)
                                    GrafikHppVsHarga(hppPorsi, hargaFinal)
                                    HorizontalDivider()
                                }
                                HitungLainnya(
                                    targetLaba = targetLaba,
                                    onTargetLaba = { targetLaba = it },
                                    hppPorsi = hppPorsi,
                                    valid = inputSiap,
                                    porsiBelanja = porsiBelanja,
                                    onPorsiBelanja = { porsiBelanja = it },
                                    barisBelanja = kebutuhanBelanja(
                                        barisTampil.map { (d, b) ->
                                            BahanBelanjaInput(
                                                nama = b.nama,
                                                qtyPerPorsi = d.qtyTampil / jumlahProduksi,
                                                faktorKonversi = b.faktorKonversiEfektif,
                                                satuanBeli = b.satuanBeliEfektif,
                                                hargaPerSatuanPakai = b.hargaPerSatuan,
                                            )
                                        },
                                        (porsiBelanja.toLongOrNull() ?: 0L).toDouble(),
                                    ),
                                    diskon = diskon,
                                    onDiskon = { diskon = it },
                                    hargaFinal = hargaFinal,
                                    bahanPorsi = bahanPorsi,
                                    biayaLainPorsi = biayaLainPorsi,
                                )
                            }
                        }
                    }
                }
                item { Box(Modifier.padding(bottom = 8.dp)) }
            }
        }
    }

    if (tambahBaru || editBahan != null) {
        DialogBahan(
            ada = editBahan,
            onSimpan = { nama, satuan, satuanBeli, faktor, harga, stok, stokMin ->
                onSimpanBahan(editBahan, nama, satuan, satuanBeli, faktor, harga, stok, stokMin)
                tambahBaru = false
                editBahan = null
            },
            onBatal = { tambahBaru = false; editBahan = null },
        )
    }
    beliBahan?.let { b ->
        DialogBeliBahan(
            bahan = b,
            onSimpan = { qty, harga ->
                onBeliBahan(b, qty, harga)
                beliBahan = null
            },
            onBatal = { beliBahan = null },
        )
    }
    nonaktifBahan?.let { b ->
        AlertDialog(
            onDismissRequest = { nonaktifBahan = null },
            title = { Text(stringResource(R.string.bahan_nonaktif_judul)) },
            text = { Text(stringResource(R.string.bahan_nonaktif_pesan, b.nama)) },
            confirmButton = {
                TextButton(onClick = { onNonaktifkanBahan(b); nonaktifBahan = null }) {
                    Text(stringResource(R.string.ya))
                }
            },
            dismissButton = {
                TextButton(onClick = { nonaktifBahan = null }) {
                    Text(stringResource(R.string.batal))
                }
            },
        )
    }
}

/** Tab Bahan Baku: tambah bahan, daftar bahan, riwayat beli. */
@Composable
private fun TabBahan(
    bahan: List<BahanBaku>,
    riwayat: List<PembelianBahan>,
    onTambah: () -> Unit,
    onUbah: (BahanBaku) -> Unit,
    onBeli: (BahanBaku) -> Unit,
    onNonaktif: (BahanBaku) -> Unit,
) {
    val petaBahan = bahan.associateBy { it.id }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Button(
                onClick = onTambah,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.bahan_tambah)) }
        }
        if (bahan.isEmpty()) {
            item { Text(stringResource(R.string.bahan_kosong), style = MaterialTheme.typography.bodyMedium) }
        } else {
            bahan.forEach { b ->
                item(key = b.id) {
                    KartuBahan(bahan = b, onUbah = { onUbah(b) }, onBeli = { onBeli(b) }, onNonaktif = { onNonaktif(b) })
                }
            }
        }
        item { Text(stringResource(R.string.bahan_riwayat_judul), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
        if (riwayat.isEmpty()) {
            item { Text(stringResource(R.string.bahan_riwayat_kosong), style = MaterialTheme.typography.bodyMedium) }
        } else {
            riwayat.forEach { p -> item(key = "beli-" + p.id) { KartuRiwayatBeli(p, petaBahan) } }
        }
        item { Box(Modifier.padding(bottom = 8.dp)) }
    }
}

/** Chip "ketuk untuk menambah" + chip "baru" di akhir. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChipTambah(
    pilihan: List<String>,
    onPilih: (Int) -> Unit,
    teksBaru: String?,
    onBaru: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        pilihan.forEachIndexed { i, nama ->
            AssistChip(
                onClick = { onPilih(i) },
                label = { Text(nama) },
                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.width(18.dp)) },
            )
        }
        if (teksBaru != null) {
            AssistChip(
                onClick = onBaru,
                label = { Text(teksBaru) },
                colors = AssistChipDefaults.assistChipColors(
                    labelColor = MaterialTheme.colorScheme.primary,
                ),
            )
        }
    }
}

/** Kartu rincian biaya (tenaga kerja / overhead) dengan chip uraian umum. */
@Composable
internal fun KartuBiaya(
    judul: String,
    baris: List<BarisBiaya>,
    opsi: List<String>,
    labelDefault: String,
    labelTotal: String,
    total: Long,
    onTambah: (String) -> Unit,
    onUbah: (Long, String, Long) -> Unit,
    onHapus: (Long) -> Unit,
) {
    KartuBagian(judul) {
        if (baris.isEmpty()) {
            Text(stringResource(R.string.hpp_biaya_kosong), style = MaterialTheme.typography.bodyMedium)
        } else {
            baris.forEach { b ->
                BarisBiayaEdit(b, labelDefault, onUbah = { u, n -> onUbah(b.id, u, n) }, onHapus = { onHapus(b.id) })
            }
        }
        Text(stringResource(R.string.hpp_ketuk_tambah_biaya), style = MaterialTheme.typography.labelLarge)
        ChipTambah(pilihan = opsi, onPilih = { onTambah(opsi[it]) }, teksBaru = null, onBaru = {})
        if (baris.isNotEmpty()) {
            HorizontalDivider()
            BarisAngka(labelTotal, RupiahFormatter.format(total))
        }
    }
}

/** Satu baris biaya: uraian + nominal (untuk seluruh produksi) + hapus. */
@Composable
private fun BarisBiayaEdit(
    baris: BarisBiaya,
    labelDefault: String,
    onUbah: (String, Long) -> Unit,
    onHapus: () -> Unit,
) {
    var uraian by remember(baris.id) { mutableStateOf(baris.uraian) }
    var nilai by remember(baris.id) { mutableStateOf(baris.nilai.takeIf { it > 0 }?.toString() ?: "") }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = uraian,
            onValueChange = { uraian = it; onUbah(it, nilai.toLongOrNull() ?: 0) },
            label = { Text(stringResource(R.string.hpp_uraian)) },
            placeholder = { Text(labelDefault) },
            singleLine = true,
            modifier = Modifier.weight(1.2f),
        )
        OutlinedTextField(
            value = nilai,
            onValueChange = { nilai = it.filter(Char::isDigit).take(12); onUbah(uraian, nilai.toLongOrNull() ?: 0) },
            label = { Text(stringResource(R.string.hpp_biaya_rp)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onHapus) {
            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.hapus))
        }
    }
}

/** Isi bagian "Hitung lainnya": target penjualan, kebutuhan belanja, simulasi promo. */
@Composable
private fun HitungLainnya(
    targetLaba: String,
    onTargetLaba: (String) -> Unit,
    hppPorsi: Long,
    valid: Boolean,
    porsiBelanja: String,
    onPorsiBelanja: (String) -> Unit,
    barisBelanja: List<cv.offcash.pos.util.BarisBelanja>,
    diskon: String,
    onDiskon: (String) -> Unit,
    hargaFinal: Long,
    bahanPorsi: Long,
    biayaLainPorsi: Long,
) {
    var bulanan by rememberSaveable { mutableStateOf(false) }
    var biayaTetap by rememberSaveable { mutableStateOf("") }
    var alokasiTetap by rememberSaveable { mutableStateOf("") }
    val targetLabaVal = targetLaba.toLongOrNull() ?: 0L
    Text(stringResource(R.string.hpp_target_laba_judul), style = MaterialTheme.typography.labelLarge)
    BarisChip(listOf(false, true), bulanan,
        label = { stringResource(if (it) R.string.hpp_target_bulanan else R.string.hpp_target_harian) }, onPilih = { bulanan = it; biayaTetap = "" })
    OutlinedTextField(value = targetLaba, onValueChange = { onTargetLaba(it.filter(Char::isDigit).take(12)) },
        label = { Text(stringResource(R.string.hpp_target_laba_periode)) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = biayaTetap, onValueChange = { biayaTetap = it.filter(Char::isDigit).take(12) },
        label = { Text(stringResource(R.string.hpp_biaya_tetap_periode)) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = alokasiTetap, onValueChange = { alokasiTetap = it.filter(Char::isDigit).take(12) },
        label = { Text(stringResource(R.string.hpp_biaya_tetap_teralokasi)) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
    Text(stringResource(R.string.hpp_target_tetap_hint), style = MaterialTheme.typography.bodySmall)
    if (targetLabaVal > 0 && valid) {
        val tetap = biayaTetap.toLongOrNull() ?: 0L
        val alokasi = alokasiTetap.toLongOrNull() ?: 0L
        val porsi = if (alokasi <= biayaLainPorsi) porsiUntukTargetLabaDenganBiayaTetap(targetLabaVal, hargaFinal, hppPorsi, alokasi, tetap) else null
        if (porsi == null) Text(stringResource(R.string.hpp_target_tidak_tercapai), color = MaterialTheme.colorScheme.error)
        else BarisAngka(stringResource(if (bulanan) R.string.hpp_porsi_per_bulan else R.string.hpp_porsi_per_hari), porsi.toString())
    }
    HorizontalDivider()
    Text(stringResource(R.string.hpp_belanja_judul), style = MaterialTheme.typography.labelLarge)
    OutlinedTextField(
        value = porsiBelanja,
        onValueChange = { onPorsiBelanja(it.filter(Char::isDigit)) },
        label = { Text(stringResource(R.string.hpp_belanja_porsi)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
    if ((porsiBelanja.toLongOrNull() ?: 0L) > 0 && barisBelanja.isNotEmpty()) {
        barisBelanja.forEach { b ->
            BarisAngka(b.nama + " — " + formatJumlah(b.jumlahBeli) + " " + b.satuanBeli, RupiahFormatter.format(b.biaya))
        }
        BarisAngka(stringResource(R.string.hpp_belanja_total), RupiahFormatter.format(totalBiayaBelanja(barisBelanja)))
    }
    HorizontalDivider()
    Text(stringResource(R.string.hpp_promo_judul), style = MaterialTheme.typography.labelLarge)
    OutlinedTextField(
        value = diskon,
        onValueChange = { onDiskon(saringDesimal(it)) },
        label = { Text(stringResource(R.string.hpp_promo_diskon)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
    val diskonVal = diskon.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
    val hargaDiskon = hargaSetelahDiskon(hargaFinal, diskonVal)
    val labaDiskon = labaSetelahDiskon(hargaDiskon, bahanPorsi, biayaLainPorsi)
    BarisAngka(stringResource(R.string.hpp_promo_harga), RupiahFormatter.format(hargaDiskon))
    BarisAngka(stringResource(R.string.hpp_promo_laba), RupiahFormatter.format(labaDiskon), merah = labaDiskon < 0)
    if (labaDiskon < 0) {
        Text(stringResource(R.string.hpp_rugi), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
    }
}

/** Segmented control 2 tab (design hpp.png): Hitung / Bahan, 40 dp, track radius penuh. */
@Composable
private fun SegmenTabHpp(tab: Int, pilih: (Int) -> Unit) {
    val label = listOf(stringResource(R.string.hpp_tab_hitung), stringResource(R.string.hpp_tab_bahan))
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(4.dp)) {
            label.forEachIndexed { i, teks ->
                val aktif = tab == i
                Surface(
                    onClick = { pilih(i) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (aktif) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                    contentColor = if (aktif) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            teks,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (aktif) FontWeight.Bold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** Satu kartu bagian layar (design hpp.png): badge nomor + judul + isi, kartu putih radius 12 dp. */
@Composable
internal fun KartuBagian(
    judul: String,
    nomor: Int = 0,
    isi: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = LocalWarnaPos.current.kartu,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (nomor > 0) {
                    Box(
                        modifier = Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            nomor.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Text(if (nomor > 0) judul.removePrefix("$nomor. ") else judul, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
            }
            isi()
        }
    }
}

/** Satu kartu bahan di daftar master: harga, stok, tombol Ubah/Beli/Nonaktifkan. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun KartuBahan(
    bahan: BahanBaku,
    onUbah: () -> Unit,
    onBeli: () -> Unit,
    onNonaktif: () -> Unit,
) {
    val faktor = bahan.faktorKonversiEfektif
    KartuPos(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(bahan.nama, style = MaterialTheme.typography.titleMedium)
            // Harga tampil per satuan beli dulu (seperti nota belanja), lalu per satuan pakai.
            Text(
                if (bahan.satuanBeliEfektif != bahan.satuan) {
                    RupiahFormatter.format((bahan.hargaPerSatuan * faktor).roundToLong()) + " / " + bahan.satuanBeliEfektif +
                        "  •  " + RupiahFormatter.format(bahan.hargaPerSatuan) + " / " + bahan.satuan
                } else {
                    RupiahFormatter.format(bahan.hargaPerSatuan) + " / " + bahan.satuan
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(R.string.bahan_stok) + ": " + formatJumlah(bahan.stok / faktor) + " " + bahan.satuanBeliEfektif +
                    if (bahan.stok <= bahan.stokMinimum) " — " + stringResource(R.string.produk_stok_menipis) else "",
                style = MaterialTheme.typography.bodySmall,
                color = if (bahan.stok <= bahan.stokMinimum) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OutlinedButton(onClick = onUbah) { Text(stringResource(R.string.edit)) }
                OutlinedButton(onClick = onBeli) { Text(stringResource(R.string.bahan_beli)) }
                OutlinedButton(onClick = onNonaktif) { Text(stringResource(R.string.bahan_nonaktif)) }
            }
        }
    }
}

/** Satu kartu riwayat pembelian bahan. */
@Composable
private fun KartuRiwayatBeli(
    pembelian: PembelianBahan,
    petaBahan: Map<String, BahanBaku>,
) {
    val namaBahan = petaBahan[pembelian.bahanId]?.nama ?: stringResource(R.string.bahan_judul)
    val satuanPakai = petaBahan[pembelian.bahanId]?.satuan ?: ""
    KartuPos(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                namaBahan + " — " + formatJumlah(pembelian.qtyBeli) + " " + pembelian.satuanBeli,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(R.string.bahan_riwayat_total) + ": " +
                    RupiahFormatter.format(pembelian.totalHarga),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(R.string.bahan_riwayat_harga_baru) + ": " +
                    RupiahFormatter.format(pembelian.hargaRataBaru) + " / " + satuanPakai,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                TanggalFormatter.tanggal(pembelian.createdAt),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/**
 * Satu baris tabel bahan: nama + total di atas, lalu jumlah (bisa diubah) ×
 * harga satuan. Teks jumlah diingat per (bahan, menu) supaya mengetik tidak reset.
 */
@Composable
internal fun BarisResepEdit(
    bahan: BahanBaku,
    qtyTampil: Double,
    kunci: String?,
    onQty: (Double) -> Unit,
    onHapus: () -> Unit,
) {
    var qtyTeks by remember(bahan.id, kunci) { mutableStateOf(formatJumlah(qtyTampil)) }
    val subtotal = hitungHppMenu(listOf(BarisResep(qtyTampil, bahan.hargaPerSatuan)))
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(bahan.nama, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(RupiahFormatter.format(subtotal), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = onHapus) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.hapus))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = qtyTeks,
                onValueChange = {
                    qtyTeks = saringDesimal(it)
                    parseJumlahDesimal(qtyTeks)?.let { qty -> onQty(qty) }
                },
                label = { Text(stringResource(R.string.hpp_tabel_jumlah)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.width(120.dp),
            )
            Text(
                bahan.satuan + " × " + RupiahFormatter.format(bahan.hargaPerSatuan),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Satu baris label + angka rata kanan; [merah] untuk angka rugi. */
@Composable
internal fun BarisAngka(label: String, nilai: String, merah: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            nilai,
            style = MaterialTheme.typography.titleMedium,
            color = if (merah) MaterialTheme.colorScheme.error else Color.Unspecified,
        )
    }
}

/**
 * Dialog beli bahan dari supplier: jumlah dalam satuan beli + harga per satuan beli.
 * Menampilkan total bayar dan harga rata-rata baru per satuan pakai sebelum disimpan.
 */
@Composable
private fun DialogBeliBahan(
    bahan: BahanBaku,
    onSimpan: (Double, Long) -> Unit,
    onBatal: () -> Unit,
) {
    var qty by remember { mutableStateOf("") }
    var harga by remember { mutableStateOf("") }
    val qtyVal = parseJumlahDesimal(qty) ?: 0.0
    val hargaVal = harga.toLongOrNull() ?: -1L
    val total = (qtyVal * hargaVal.coerceAtLeast(0)).roundToLong()
    val hargaRataBaru = if (qtyVal > 0 && hargaVal >= 0) {
        hitungHargaRataRata(
            bahan.stok, bahan.hargaPerSatuan,
            qtyVal * bahan.faktorKonversiEfektif,
            hargaVal.toDouble() / bahan.faktorKonversiEfektif,
        )
    } else {
        bahan.hargaPerSatuan
    }

    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(R.string.bahan_beli_judul) + " — " + bahan.nama) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.bahan_stok) + ": " + formatJumlah(bahan.stok) + " " + bahan.satuan +
                        " • " + RupiahFormatter.format(bahan.hargaPerSatuan) + " / " + bahan.satuan,
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(value = qty, onValueChange = { qty = saringDesimal(it) }, label = { Text(stringResource(R.string.bahan_beli_qty, bahan.satuanBeliEfektif)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = harga, onValueChange = { harga = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.bahan_beli_harga, bahan.satuanBeliEfektif)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Text(
                    stringResource(R.string.bahan_beli_total) + ": " + RupiahFormatter.format(total),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    stringResource(R.string.bahan_beli_harga_baru) + ": " +
                        RupiahFormatter.format(hargaRataBaru) + " / " + bahan.satuan,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSimpan(qtyVal, hargaVal) },
                enabled = qtyVal > 0 && hargaVal >= 0,
            ) { Text(stringResource(R.string.simpan)) }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) }
        },
    )
}

/** Baris laba kotor di bilah bawah (Stitch: "Rp8.500 (47%)"); null bila harga jual belum diisi. */
internal fun teksLabaKotorHpp(hppPorsi: Long, hargaJual: Long): String? {
    val margin = marginBersihDariHarga(hppPorsi, hargaJual) ?: return null
    return RupiahFormatter.format(hargaJual - hppPorsi) + " (" + formatPersen(margin) + ")"
}
