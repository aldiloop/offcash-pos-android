package cv.offcash.pos.ui.screens.kasir

import androidx.activity.compose.BackHandler
import cv.offcash.pos.ui.screens.ChipPilihan
import cv.offcash.pos.ui.screens.KartuPos
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import cv.offcash.pos.ui.theme.GayaUang
import cv.offcash.pos.ui.theme.LocalWarnaPos
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cv.offcash.pos.R
import cv.offcash.pos.ui.adaptif.AdaptiveSheetOrDialog
import cv.offcash.pos.ui.adaptif.batasLebarKonten
import cv.offcash.pos.data.MetodeBayar
import cv.offcash.pos.ui.screens.auth.DialogPersetujuanManager
import cv.offcash.pos.ui.screens.auth.teksPesan
import cv.offcash.pos.ui.viewmodel.CheckoutViewModel
import cv.offcash.pos.ui.viewmodel.saranNominalCepat
import cv.offcash.pos.util.RupiahFormatter

/**
 * Checkout (T9.1, R9-AC1, R15-AC2; T13.1–T13.2, T13A.6): ringkasan, uang diterima dengan tombol
 * nominal cepat (uang pas, Rp20.000, Rp50.000, Rp100.000), kembalian otomatis, tombol bayar
 * aktif hanya bila uang diterima ≥ total. Metode Kartu/E-Wallet/QRIS: QRIS menampilkan layar
 * QR (gateway → statis → demo), Kartu/E-Wallet memakai form konfirmasi manual (T13A.6).
 * Pembayaran campuran (split tender): bayar tunai sebagian, sisa ditampilkan sampai lunas.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CheckoutScreen(
    onKembali: () -> Unit,
    onSelesai: (orderId: String) -> Unit,
    orderId: String? = null,
    onQris: (orderId: String) -> Unit = {},
    vm: CheckoutViewModel = viewModel(factory = CheckoutViewModel.factory(orderId)),
) {
    val order by vm.keranjang.collectAsStateWithLifecycle()
    val item by vm.item.collectAsStateWithLifecycle()
    val s by vm.state.collectAsStateWithLifecycle()
    // F3: tombol Back sistem diblokir selama pembayaran diproses (sama dengan tombol kembali di toolbar).
    BackHandler(enabled = s.sedangProses) {}
    val metode by vm.metode.collectAsStateWithLifecycle()
    val metodeAktif by vm.metodeAktif.collectAsStateWithLifecycle()
    val batasManual by vm.batasManual.collectAsStateWithLifecycle()
    var tampilManual by remember { mutableStateOf(false) }
    val kasbon by vm.kasbon.collectAsStateWithLifecycle()
    val pelanggan by vm.pelanggan.collectAsStateWithLifecycle()
    var sheetPelanggan by remember { mutableStateOf(false) }
    var hariTempo by remember { mutableStateOf<Int?>(7) }
    val batasKasbon by vm.batasKasbon.collectAsStateWithLifecycle()
    val kasbonAktif by vm.kasbonAktifPelanggan.collectAsStateWithLifecycle()
    val kasbonPerluPin by vm.kasbonPerluPin.collectAsStateWithLifecycle()
    var tampilPinKasbon by remember { mutableStateOf(false) }
    var sheetSplit by remember { mutableStateOf(false) }
    val lanjutNonTunai by vm.lanjutNonTunai.collectAsStateWithLifecycle()
    // Split bayar (R48-AC3): setelah bagian tunai tercatat, lanjut ke QRIS / konfirmasi manual untuk sisa.
    LaunchedEffect(lanjutNonTunai) {
        val m = lanjutNonTunai ?: return@LaunchedEffect
        vm.lanjutNonTunaiDitangani()
        if (m == MetodeBayar.QRIS) order?.let { onQris(it.id) } else tampilManual = true
    }
    // A1 (review #2): kembalian berbeda dari pratinjau → kasir konfirmasi dulu, baru ke struk.
    LaunchedEffect(s.selesaiOrderId, s.kembalianBerubah) {
        if (s.kembalianBerubah != null) return@LaunchedEffect
        s.selesaiOrderId?.let {
            vm.selesaiDitangani()
            onSelesai(it)
        }
    }
    s.kembalianBerubah?.let { k ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.checkout_kembalian_berubah_judul)) },
            text = { Text(stringResource(R.string.checkout_kembalian_berubah, RupiahFormatter.format(k))) },
            confirmButton = {
                TextButton(onClick = vm::kembalianBerubahDitangani) { Text(stringResource(R.string.ok)) }
            },
        )
    }
    val total = order?.total ?: 0L
    val sisa = if (s.sisa > 0) s.sisa else total
    // Keputusan Owner 3: total kasbon aktif + kasbon baru di atas batas butuh PIN Manager/Owner.
    val kasbonMelebihiBatas = pelanggan != null && kasbonAktif + sisa > batasKasbon

    PembayaranIsi(
        order, item, s, metode, metodeAktif, kasbon, sisa, onKembali, onQris,
        vm::pilihMetode, vm::pilihKasbon, vm::ubahDiterima, vm::nominalCepat, vm::bayar,
        bukaSplit = { sheetSplit = true }, bukaManual = { tampilManual = true },
        panelKasbon = {
            PanelKasbon(
                namaPelanggan = pelanggan?.nama,
                teleponPelanggan = pelanggan?.telepon,
                hariTempo = hariTempo,
                onHariTempo = { hariTempo = it },
                onPilihPelanggan = { sheetPelanggan = true },
                kasbonAktif = kasbonAktif,
                batasKasbon = batasKasbon,
                melebihiBatas = kasbonMelebihiBatas,
                perluPin = kasbonPerluPin,
            )
        },
        tombolKasbon = {
            Button(
                onClick = {
                    if (kasbonMelebihiBatas && kasbonPerluPin) tampilPinKasbon = true else vm.catatKasbon(hariTempo)
                },
                enabled = pelanggan != null && !s.sedangProses && item.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                if (s.sedangProses) CircularProgressIndicator(Modifier.padding(4.dp))
                else Text(stringResource(R.string.kasbon_catat, RupiahFormatter.format(sisa)))
            }
        },
    )

    if (sheetSplit) {
        SheetSplitBayar(
            sisa = sisa,
            metodeNonTunai = metodeAktif.filter { it != MetodeBayar.CASH },
            onBayar = { nonTunai, m, diterima -> sheetSplit = false; vm.splitBayar(nonTunai, m, diterima) },
            onTutup = { sheetSplit = false },
        )
    }

    if (sheetPelanggan) {
        SheetPelanggan(
            cari = vm::cariPelanggan,
            onPilih = { vm.pilihPelanggan(it); sheetPelanggan = false },
            onTambah = { nama, telp -> vm.tambahPelanggan(nama, telp); sheetPelanggan = false },
            onTutup = { sheetPelanggan = false },
        )
    }

    // Keputusan Owner 3: PIN Manager/Owner untuk kasbon di atas batas. Dibuka dari tombol (cek di
    // layar) atau dari hasil ViewModel (total dihitung ulang saat pencatatan melewati batas).
    val infoBatas = s.kasbonButuhPersetujuan
    if (tampilPinKasbon || infoBatas != null) {
        DialogPersetujuanManager(
            alasan = stringResource(
                R.string.kasbon_butuh_manager,
                RupiahFormatter.format(infoBatas?.totalAktif ?: kasbonAktif),
                RupiahFormatter.format(infoBatas?.kasbonBaru ?: sisa),
                RupiahFormatter.format(infoBatas?.batas ?: batasKasbon),
            ),
            onDisetujui = { penyetuju ->
                val tempo = if (infoBatas != null) infoBatas.hariTempo else hariTempo
                tampilPinKasbon = false
                vm.persetujuanKasbonDitangani()
                vm.catatKasbon(tempo, penyetuju.id)
            },
            onBatal = {
                tampilPinKasbon = false
                vm.persetujuanKasbonDitangani()
            },
        )
    }

    if (tampilManual && order != null) {
        DialogKonfirmasiManual(
            metode = metode,
            jumlah = sisa,
            batasManual = batasManual,
            totalManualSudahAda = s.totalManual,
            onKonfirmasi = { input, label, penyetujuId ->
                tampilManual = false
                vm.konfirmasiManual(metode, label, sisa, input, penyetujuId)
            },
            onBatal = { tampilManual = false },
        )
    }
}

/** Panel kasbon: pelanggan wajib + jatuh tempo (R47-AC1). */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun PanelKasbon(
    namaPelanggan: String?,
    teleponPelanggan: String?,
    hariTempo: Int?,
    onHariTempo: (Int?) -> Unit,
    onPilihPelanggan: () -> Unit,
    kasbonAktif: Long,
    batasKasbon: Long,
    melebihiBatas: Boolean,
    perluPin: Boolean,
) {
    Text(stringResource(R.string.kasbon_penjelasan), style = MaterialTheme.typography.bodyMedium)
    if (namaPelanggan == null) {
        Text(stringResource(R.string.kasbon_wajib_pelanggan), color = MaterialTheme.colorScheme.error)
    } else {
        Text(
            stringResource(R.string.kasbon_pelanggan, namaPelanggan + (teleponPelanggan?.let { " • $it" } ?: "")),
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            stringResource(R.string.kasbon_aktif_batas, RupiahFormatter.format(kasbonAktif), RupiahFormatter.format(batasKasbon)),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (melebihiBatas) {
            if (perluPin) {
                Text(stringResource(R.string.kasbon_melebihi_batas_kasir), color = MaterialTheme.colorScheme.error)
            } else {
                Text(stringResource(R.string.kasbon_melebihi_batas_info), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    OutlinedButton(shape = MaterialTheme.shapes.small, onClick = onPilihPelanggan, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(stringResource(if (namaPelanggan == null) R.string.kasbon_pilih_pelanggan else R.string.kasbon_ganti_pelanggan))
    }
    Text(stringResource(R.string.kasbon_jatuh_tempo), style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(7, 14, 30).forEach { h ->
            ChipPilihan(selected = hariTempo == h, onClick = { onHariTempo(h) }, label = { Text(stringResource(R.string.kasbon_hari, h)) })
        }
        ChipPilihan(selected = hariTempo == null, onClick = { onHariTempo(null) }, label = { Text(stringResource(R.string.kasbon_tanpa_tempo)) })
    }
}

/**
 * Bottom sheet "Split Bayar" (R48-AC3): bagian non-tunai (QRIS/Kartu/E-Wallet-Transfer) +
 * sisanya tunai. Kembalian dihitung dari uang tunai yang diterima terhadap bagian tunai saja.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SheetSplitBayar(
    sisa: Long,
    metodeNonTunai: List<MetodeBayar>,
    onBayar: (nonTunai: Long, metode: MetodeBayar, diterimaTunai: Long) -> Unit,
    onTutup: () -> Unit,
) {
    var metode by remember { mutableStateOf(metodeNonTunai.firstOrNull { it == MetodeBayar.QRIS } ?: metodeNonTunai.first()) }
    var nonTunaiTeks by remember { mutableStateOf("") }
    var diterimaTeks by remember { mutableStateOf("") }
    val nonTunai = nonTunaiTeks.toLongOrNull() ?: 0L
    val porsiTunai = sisa - nonTunai
    val diterima = diterimaTeks.toLongOrNull() ?: 0L
    val valid = nonTunai in 1 until sisa && diterima >= porsiTunai
    // HP: bottom sheet; tablet: dialog maks 480 dp (R50-AC4).
    AdaptiveSheetOrDialog(onTutup = onTutup, judul = stringResource(R.string.split_bayar)) {
        BarisRingkas(stringResource(R.string.checkout_sisa), RupiahFormatter.format(sisa), tebal = true)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            metodeNonTunai.forEach { m ->
                ChipPilihan(selected = metode == m, onClick = { metode = m }, label = { Text(stringResource(metodeLabel(m))) })
            }
        }
        OutlinedTextField(
            value = nonTunaiTeks,
            onValueChange = { v -> nonTunaiTeks = v.filter { it.isDigit() }.take(12) },
            label = { Text(stringResource(R.string.split_non_tunai, stringResource(metodeLabel(metode)))) },
            prefix = { Text(stringResource(R.string.rp)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        BarisRingkas(stringResource(R.string.split_bagian_tunai), RupiahFormatter.format(porsiTunai.coerceAtLeast(0)), tebal = true)
        OutlinedTextField(
            value = diterimaTeks,
            onValueChange = { v -> diterimaTeks = v.filter { it.isDigit() }.take(12) },
            label = { Text(stringResource(R.string.checkout_uang_diterima)) },
            prefix = { Text(stringResource(R.string.rp)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        if (nonTunai in 1 until sisa) {
            OutlinedButton(onClick = { diterimaTeks = porsiTunai.toString() }) { Text(stringResource(R.string.checkout_uang_pas)) }
        }
        when {
            nonTunai >= sisa -> Text(stringResource(R.string.split_non_tunai_terlalu_besar), color = MaterialTheme.colorScheme.error)
            nonTunai > 0 && diterimaTeks.isNotEmpty() && diterima < porsiTunai ->
                Text(stringResource(R.string.checkout_kurang, RupiahFormatter.format(porsiTunai - diterima)), color = MaterialTheme.colorScheme.error)
            valid -> BarisRingkas(stringResource(R.string.checkout_kembalian), RupiahFormatter.format(diterima - porsiTunai), tebal = true)
        }
        Text(stringResource(R.string.split_keterangan), style = MaterialTheme.typography.bodySmall)
        Button(
            onClick = { onBayar(nonTunai, metode, diterima) },
            enabled = valid,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text(stringResource(R.string.split_lanjut, RupiahFormatter.format(porsiTunai.coerceAtLeast(0)), stringResource(metodeLabel(metode)))) }
    }
}


@Composable
internal fun InputTunai(diterima: Long?, sisa: Long, aktif: Boolean, ubahDiterima: (String) -> Unit, nominalCepat: (Long) -> Unit) {
    OutlinedTextField(
        value = diterima?.let { RupiahFormatter.angka(it) } ?: "",
        onValueChange = ubahDiterima,
        label = { Text(stringResource(R.string.checkout_uang_diterima)) },
        prefix = { Text(stringResource(R.string.rp)) },
        singleLine = true, enabled = aktif,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
    val saran = remember(sisa) {
        val pecahan = CheckoutViewModel.NOMINAL_CEPAT.firstOrNull { it > sisa }
        saranNominalCepat(sisa).sortedBy { when {
            it == pecahan -> 0L
            it >= sisa -> it
            else -> Long.MAX_VALUE
        } }
    }
    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            OutlinedButton(enabled = aktif, shape = MaterialTheme.shapes.small, onClick = { nominalCepat(sisa) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.checkout_uang_pas))
            }
        }
        items(saran.size) { i ->
            OutlinedButton(enabled = aktif, shape = MaterialTheme.shapes.small, onClick = { nominalCepat(saran[i]) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(RupiahFormatter.format(saran[i]))
            }
        }
    }
    PapanNominal(
        onTekan = { t -> ubahDiterima(ketikNominal(diterima, t)) },
        aktif = aktif,
    )
}

@Composable
internal fun SelisihTunai(diterima: Long, sisa: Long) {
    if (diterima >= sisa) {
        Surface(color = LocalWarnaPos.current.suksesWadah, contentColor = LocalWarnaPos.current.padaSuksesWadah, shape = MaterialTheme.shapes.small) {
            Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.checkout_kembalian),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    RupiahFormatter.format(diterima - sisa),
                    style = GayaUang.totalSedang,
                    color = LocalWarnaPos.current.padaSuksesWadah,
                )
            }
        }
    } else {
        Text(
            stringResource(R.string.checkout_kurang, RupiahFormatter.format(sisa - diterima)),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun PembayaranIsi(
    order: cv.offcash.pos.data.Order?,
    item: List<cv.offcash.pos.data.OrderItem>,
    s: cv.offcash.pos.ui.viewmodel.CheckoutState,
    metode: MetodeBayar,
    metodeAktif: Set<MetodeBayar>,
    kasbon: Boolean,
    sisa: Long,
    onKembali: () -> Unit,
    onQris: (String) -> Unit,
    pilihMetode: (MetodeBayar) -> Unit,
    pilihKasbon: () -> Unit,
    ubahDiterima: (String) -> Unit,
    nominalCepat: (Long) -> Unit,
    bayar: () -> Unit,
    bukaSplit: () -> Unit,
    bukaManual: () -> Unit,
    panelKasbon: @Composable () -> Unit,
    tombolKasbon: @Composable () -> Unit,
) {
    val total = order?.total ?: 0L
    val diterima = s.diterima
    var rincianTerbuka by remember { mutableStateOf(false) }
    var opsiLain by androidx.compose.runtime.saveable.rememberSaveable(metode, kasbon) { mutableStateOf(kasbon || metode !in listOf(MetodeBayar.CASH, MetodeBayar.QRIS)) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.checkout_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali, enabled = !s.sedangProses) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().batasLebarKonten()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KartuPos(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.kasir_jumlah_item, item.sumOf { it.qty }), style = MaterialTheme.typography.bodySmall)
                            Text(RupiahFormatter.format(total), style = GayaUang.totalBesar, color = MaterialTheme.colorScheme.primary)
                        }
                        TextButton(onClick = { rincianTerbuka = !rincianTerbuka }) { Text(stringResource(if (rincianTerbuka) R.string.checkout_tutup_rincian else R.string.checkout_lihat_rincian)) }
                    }
                    if (rincianTerbuka) {
                        BarisRingkas(stringResource(R.string.keranjang_subtotal), RupiahFormatter.format(order?.subtotal ?: 0))
                        BarisRingkas(stringResource(R.string.keranjang_total_diskon), RupiahFormatter.format(order?.diskon ?: 0))
                        order?.let { BarisBiaya(it) }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            val tambahan = kasbon || metode !in listOf(MetodeBayar.CASH, MetodeBayar.QRIS)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (m in MetodeBayar.entries) {
                    if (m !in metodeAktif || m !in listOf(MetodeBayar.CASH, MetodeBayar.QRIS)) continue
                    ChipPilihan(
                        selected = !kasbon && metode == m,
                        onClick = { pilihMetode(m) }, enabled = !s.sedangProses,
                        label = { Text(stringResource(metodeLabel(m))) },
                    )
                }
                ChipPilihan(selected = tambahan || opsiLain, onClick = { opsiLain = !opsiLain }, enabled = !s.sedangProses,
                    label = { Text(stringResource(when {
                        kasbon -> R.string.kasbon_opsi
                        tambahan -> metodeLabel(metode)
                        else -> R.string.checkout_opsi_lain
                    })) })
            }
            if (opsiLain) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (m in MetodeBayar.entries) {
                        if (m !in metodeAktif || m in listOf(MetodeBayar.CASH, MetodeBayar.QRIS)) continue
                        ChipPilihan(selected = !kasbon && metode == m, onClick = { pilihMetode(m) }, enabled = !s.sedangProses,
                            label = { Text(stringResource(metodeLabel(m))) })
                    }
                    ChipPilihan(
                        selected = kasbon,
                        onClick = pilihKasbon, enabled = !s.sedangProses,
                        label = { Text(stringResource(R.string.kasbon_opsi)) },
                    )
                }
                if (!kasbon && item.isNotEmpty() && sisa > 1 && metodeAktif.any { it != MetodeBayar.CASH } && MetodeBayar.CASH in metodeAktif) {
                    OutlinedButton(shape = MaterialTheme.shapes.small, onClick = bukaSplit, enabled = !s.sedangProses, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.split_bayar))
                    }
                }
            }
            if (s.pembayaran.isNotEmpty()) {
                Text(
                    stringResource(R.string.checkout_sudah_dibayar, RupiahFormatter.format(total - sisa)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                BarisRingkas(stringResource(R.string.checkout_sisa), RupiahFormatter.format(sisa), tebal = true)
            }

            if (kasbon) {
                panelKasbon()
            } else when (metode) {
                MetodeBayar.CASH -> {
                    InputTunai(diterima, sisa, !s.sedangProses, ubahDiterima, nominalCepat)
                }
                MetodeBayar.QRIS -> {
                    Text(stringResource(R.string.checkout_qris_jelasan), style = MaterialTheme.typography.bodyMedium)
                }
                MetodeBayar.CARD, MetodeBayar.EWALLET -> {
                    Text(stringResource(R.string.checkout_manual_jelasan), style = MaterialTheme.typography.bodyMedium)
                    // R15-AC3: E-Wallet diarahkan ke QRIS gateway bila tersedia; manual hanya fallback.
                    if (metode == MetodeBayar.EWALLET) {
                        OutlinedButton(
                            onClick = { order?.let { onQris(it.id) } },
                            enabled = order != null && !s.sedangProses,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.checkout_ewallet_qris)) }
                    }
                }
            }
        }
        // Bilah bawah tetap terlihat: pesan, kembalian, dan tombol bayar tidak ikut tergulir.
        Surface(color = LocalWarnaPos.current.kartu, shadowElevation = 0.dp) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                s.pesan?.let { KartuInfo(teksPesan(it), galat = it.galat) }
                if (!kasbon && metode == MetodeBayar.CASH && diterima != null) {
                    SelisihTunai(diterima, sisa)
                }
            // T9.7: pintasan "Buka Shift" ditambahkan di T17 bersama layar shift.
            if (kasbon) {
                tombolKasbon()
            } else when (metode) {
                MetodeBayar.CASH -> Button(
                    onClick = bayar, shape = MaterialTheme.shapes.small,
                    enabled = diterima != null && diterima > 0 && !s.sedangProses && item.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) {
                    if (s.sedangProses) CircularProgressIndicator(Modifier.padding(4.dp))
                    else Text(
                        if (diterima != null && diterima < sisa) stringResource(R.string.checkout_bayar_sebagian, RupiahFormatter.format(diterima))
                        else stringResource(R.string.checkout_bayar, RupiahFormatter.format(sisa)),
                    )
                }
                MetodeBayar.QRIS -> Button(
                    onClick = { order?.let { onQris(it.id) } },
                    enabled = order != null && !s.sedangProses,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.checkout_tampilkan_qris, RupiahFormatter.format(sisa))) }
                MetodeBayar.CARD, MetodeBayar.EWALLET -> Button(
                    onClick = bukaManual,
                    enabled = order != null && !s.sedangProses,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.checkout_konfirmasi_manual, RupiahFormatter.format(sisa))) }
            }
            }
        }
        }
    }
}
