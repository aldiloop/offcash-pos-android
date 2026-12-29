package cv.offcash.pos.ui.screens.scan

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import cv.offcash.pos.R
import cv.offcash.pos.data.Permission
import cv.offcash.pos.data.RoleGuard
import cv.offcash.pos.data.StatusOrder
import cv.offcash.pos.ui.screens.auth.Pesan
import cv.offcash.pos.ui.screens.auth.cariActivity
import cv.offcash.pos.ui.screens.auth.teksPesan
import cv.offcash.pos.ui.screens.KartuPos
import cv.offcash.pos.ui.screens.kasir.KartuInfo
import cv.offcash.pos.ui.screens.kasir.SheetKeranjang
import cv.offcash.pos.ui.viewmodel.CartViewModel
import cv.offcash.pos.ui.viewmodel.HasilScan
import cv.offcash.pos.util.DekoderBarcode
import cv.offcash.pos.util.Jam
import cv.offcash.pos.util.PenyaringScan
import cv.offcash.pos.util.RupiahFormatter
import kotlinx.coroutines.launch

private enum class StatusIzin { BELUM_DICEK, DIBERIKAN, PERLU_RASIONAL, DITOLAK }

/**
 * Layar scan kasir (T7.2–T7.4; R6, R32-AC2/AC3): izin CAMERA diminta saat layar ini dibuka
 * (tidak saat onboarding), rasional ditampilkan bila pernah ditolak, dan input barcode manual
 * selalu tersedia sebagai cadangan. Mode scan beruntun: kamera tetap terbuka, kode yang sama
 * diabaikan selama 1,5 detik, bunyi + getar singkat saat produk masuk keranjang.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
    onKembali: () -> Unit,
    onTambahProduk: (barcode: String) -> Unit,
    vm: CartViewModel = viewModel(factory = CartViewModel.Factory),
    onBayar: (() -> Unit)? = null,
    onDitahan: () -> Unit = {},
    pemindai: @Composable (Boolean, Modifier, (String) -> Unit, () -> Unit) -> Unit =
        { menerima, modifier, kode, galat ->
            BarcodeScanner(onKode = kode, terimaFrame = menerima, modifier = modifier, onGalat = galat)
        },
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val peran by vm.peran.collectAsStateWithLifecycle()
    val order by vm.keranjang.collectAsStateWithLifecycle()
    val item by vm.item.collectAsStateWithLifecycle()
    // Observasi cart dari Room, bukan hitungan hasil scan lokal; jangan campur item order sebelumnya.
    val itemAktif = item.filter { it.orderId == order?.id }
    val penyaring = remember { PenyaringScan(Jam { SystemClock.elapsedRealtime() }) }
    var status by remember { mutableStateOf(StatusIzin.BELUM_DICEK) }
    var hasil by remember { mutableStateOf<Pesan?>(null) }
    var tidakDikenal by rememberSaveable { mutableStateOf<String?>(null) }
    var jeda by rememberSaveable { mutableStateOf(false) }
    var manual by rememberSaveable { mutableStateOf("") }
    var sedangProses by remember { mutableStateOf(false) }
    var keranjangBuka by rememberSaveable { mutableStateOf(false) }
    var meninggalkanScan by remember { mutableStateOf(false) }
    val nada = remember { runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70) }.getOrNull() }
    DisposableEffect(Unit) { onDispose { nada?.release() } }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        status = when {
            ok -> StatusIzin.DIBERIKAN
            context.cariActivity()?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true -> StatusIzin.PERLU_RASIONAL
            else -> StatusIzin.DITOLAK
        }
    }

    LaunchedEffect(Unit) {
        val sudah = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        status = when {
            sudah -> StatusIzin.DIBERIKAN
            !adaKamera(context) -> StatusIzin.DITOLAK
            // R32-AC3: rasional sebelum dialog sistem bila pengguna pernah menolak.
            context.cariActivity()?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true -> StatusIzin.PERLU_RASIONAL
            else -> {
                launcher.launch(Manifest.permission.CAMERA)
                StatusIzin.BELUM_DICEK
            }
        }
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (meninggalkanScan) {
                    meninggalkanScan = false
                    jeda = true
                }
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                if (granted) status = StatusIzin.DIBERIKAN
                else if (status != StatusIzin.BELUM_DICEK) {
                    status = if (context.cariActivity()?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true) StatusIzin.PERLU_RASIONAL else StatusIzin.DITOLAK
                }
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    var opsi by remember { mutableStateOf<Pair<String, cv.offcash.pos.data.Product>?>(null) }
    fun proses(kode: String, dariManual: Boolean = false,
        pilihan: Pair<cv.offcash.pos.data.Product, cv.offcash.pos.util.PilihModifier.Hasil?>? = null, jumlah: Int = 1) {
        val bersih = kode.trim()
        if (!dariManual && (jeda || manual.isNotEmpty())) return
        // Frame yang sudah antre saat pengguna membuka keranjang/checkout juga ditolak.
        if (sedangProses || tidakDikenal != null || opsi != null || keranjangBuka || meninggalkanScan) return
        if (!DekoderBarcode.barcodeValid(bersih)) {
            if (dariManual) hasil = Pesan(R.string.scan_invalid)
            return
        }
        if (!dariManual && !penyaring.bolehCoba(bersih)) return
        sedangProses = true
        scope.launch {
            try {
                when (val h = vm.tambahBarcode(bersih, pilihan, jumlah)) {
                    is HasilScan.Pilih -> opsi = bersih to h.produk
                    is HasilScan.Ditambahkan -> {
                        penyaring.catatSukses(bersih)
                        runCatching { nada?.startTone(ToneGenerator.TONE_PROP_BEEP, 120) }
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        hasil = Pesan(R.string.scan_ditambahkan, h.nama, galat = false)
                        if (dariManual) manual = ""
                    }
                    is HasilScan.TidakDikenal -> {
                        // Kamera sudah mengonfirmasi dua frame yang cocok sebelum callback.
                        // Jangan menunggu callback kedua, karena KunciBidikan menahan barcode yang sama.
                        tidakDikenal = h.kode
                    }
                    is HasilScan.Ditolak -> {
                        hasil = h.pesan
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                hasil = Pesan(R.string.galat_umum)
            } finally {
                sedangProses = false
            }
        }
    }

    fun prosesManual() {
        if (sedangProses || !DekoderBarcode.barcodeValid(manual)) {
            if (!sedangProses) hasil = Pesan(R.string.scan_invalid)
            return
        }
        proses(manual, dariManual = true)
    }

    fun scanSiap() = !sedangProses && tidakDikenal == null && opsi == null && !meninggalkanScan
    val aksiSiap = scanSiap()
    val bisaBayar = aksiSiap && order?.status == StatusOrder.OPEN && itemAktif.isNotEmpty() &&
        onBayar != null && RoleGuard.boleh(peran, Permission.TRANSAKSI)
    fun bukaKeranjang() {
        if (!scanSiap() || keranjangBuka) return
        keranjangBuka = true
    }
    fun tutupKeranjang() {
        // Lanjutkan secara eksplisit agar barcode lama di depan kamera tidak masuk lagi.
        jeda = true
        keranjangBuka = false
    }
    fun bayarDariScan() {
        if (!scanSiap() || onBayar == null || !RoleGuard.boleh(vm.peran.value, Permission.TRANSAKSI)) return
        // Periksa snapshot terbaru sebelum meneruskan jalur checkout yang sudah ada.
        val o = vm.keranjang.value ?: return
        if (o.id != order?.id || o.status != StatusOrder.OPEN ||
            vm.item.value.none { it.orderId == o.id }) return
        meninggalkanScan = true
        tutupKeranjang()
        onBayar.invoke()
    }

    // Stitch terbaru: top bar terang, kamera di kartu gelap mengisi sisa tinggi, input manual sebaris di bawahnya.
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.scan_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().imePadding().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (status) {
                StatusIzin.DIBERIKAN -> Box(
                    modifier = Modifier.weight(1f).fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    if (jeda || manual.isNotEmpty()) {
                        Button(onClick = { jeda = false; manual = "" }) { Text(stringResource(R.string.barcode_lanjut)) }
                    } else pemindai(
                        aksiSiap && !keranjangBuka,
                        Modifier.fillMaxSize(),
                        { proses(it) },
                        { hasil = Pesan(R.string.scan_camera_error) },
                    )
                    Surface(
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp),
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            stringResource(if (manual.isNotEmpty()) R.string.scan_manual_dijeda else if (jeda || keranjangBuka || meninggalkanScan) R.string.scan_dijeda else R.string.scan_aktif),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    if (!jeda && manual.isEmpty() && !keranjangBuka && !meninggalkanScan) Surface(
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 66.dp, start = 12.dp, end = 12.dp),
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(stringResource(R.string.scan_bidik_fokus),
                            modifier = Modifier.padding(10.dp), color = Color.White,
                            style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                    }
                }
                StatusIzin.PERLU_RASIONAL -> KartuIzin(
                    judul = stringResource(R.string.scan_izin_diperlukan),
                    pesan = stringResource(R.string.scan_rasional),
                    tombol = stringResource(R.string.scan_izinkan_kamera),
                    onTombol = { launcher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.weight(1f),
                )
                StatusIzin.DITOLAK -> KartuIzin(
                    judul = stringResource(R.string.scan_akses_ditolak),
                    pesan = stringResource(R.string.scan_izin_ditolak),
                    tombol = stringResource(R.string.scan_buka_pengaturan),
                    onTombol = {
                        val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                        runCatching { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    },
                    modifier = Modifier.weight(1f),
                )
                StatusIzin.BELUM_DICEK -> Box(Modifier.weight(1f).fillMaxWidth())
            }

            hasil?.let { KartuInfo(teksPesan(it), galat = it.galat) }

            // Input barcode manual selalu tersedia sebagai cadangan (R32-AC2), sebaris dengan tombol cari.
            KartuPos(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = manual,
                            onValueChange = { v -> manual = kodeManualBersih(v) },
                            singleLine = true,
                            label = { Text(stringResource(R.string.scan_manual_judul)) },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { if (manual.isNotBlank() && !sedangProses) prosesManual() }),
                            modifier = Modifier.weight(1f),
                        )
                        FilledTonalButton(
                            onClick = ::prosesManual,
                            enabled = manual.isNotBlank() && aksiSiap && !keranjangBuka,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.scan_cari_produk)) }
                    }
                }
            }

            BilahKeranjangScan(
                jumlah = itemAktif.sumOf { it.qty },
                total = order?.total ?: 0L,
                bisaBuka = aksiSiap && !keranjangBuka,
                bisaBayar = bisaBayar && !keranjangBuka,
                onKeranjang = ::bukaKeranjang,
                onBayar = ::bayarDariScan,
            )
        }
    }

    if (keranjangBuka) {
        SheetKeranjang(
            onTutup = ::tutupKeranjang,
            onBayar = ::bayarDariScan,
            onDitahan = {
                meninggalkanScan = true
                tutupKeranjang()
                onDitahan()
            },
            vm = vm,
            tampilPesan = true,
        )
    }

    opsi?.let { (kode, p) ->
        cv.offcash.pos.ui.screens.kasir.SheetModifier(
            p, { vm.modifierProduk(p.id) },
            onTambah = { hasilOpsi, qty -> opsi = null; proses(kode, true, p to hasilOpsi, qty) },
            onTutup = { opsi = null; penyaring.catatSukses(kode) },
        )
    }
    tidakDikenal?.let { kode ->
        // R6-AC4: "Tambah sebagai produk baru" hanya untuk Owner/Manager.
        val bolehTambah = RoleGuard.boleh(peran, Permission.KELOLA_INVENTORI)
        AlertDialog(
            onDismissRequest = { tidakDikenal = null },
            title = { Text(stringResource(R.string.scan_tidak_dikenal_judul)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.scan_tidak_dikenal_pesan, kode))
                    if (!bolehTambah) Text(stringResource(R.string.scan_tambah_minta_owner), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                if (bolehTambah) {
                    Button(onClick = { jeda = true; tidakDikenal = null; manual = ""; onTambahProduk(kode) }) {
                        Text(stringResource(R.string.scan_tambah_produk_baru))
                    }
                }
            },
            dismissButton = { TextButton(onClick = { tidakDikenal = null }) { Text(stringResource(R.string.tutup)) } },
        )
    }
}

/** Ringkasan nyata keranjang tetap di bawah scanner; klik kiri untuk rincian, kanan untuk bayar. */
@Composable
internal fun BilahKeranjangScan(
    jumlah: Int,
    total: Long,
    bisaBuka: Boolean,
    bisaBayar: Boolean,
    onKeranjang: () -> Unit,
    onBayar: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.weight(1.25f)
                .testTag("scan-cart-open")
                .clickable(
                    enabled = bisaBuka, role = Role.Button,
                    onClickLabel = stringResource(R.string.kasir_lihat_keranjang), onClick = onKeranjang,
                ),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                Modifier.heightIn(min = 56.dp).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(22.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.kasir_jumlah_item, jumlah),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        RupiahFormatter.format(total),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Button(
            onClick = onBayar, enabled = bisaBayar && jumlah > 0,
            modifier = Modifier.weight(1f).heightIn(min = 56.dp).testTag("scan-cart-checkout"),
            shape = MaterialTheme.shapes.medium,
        ) { Text(stringResource(R.string.keranjang_bayar)) }
    }
}

/** Kartu status izin kamera (Stitch terbaru): kartu netral di tengah sisa tinggi, satu tombol utama. */
@Composable
private fun KartuIzin(judul: String, pesan: String, tombol: String, onTombol: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        KartuPos(Modifier.widthIn(max = 440.dp).fillMaxWidth()) {
            Column(
                Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(judul, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Text(pesan, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                Button(shape = MaterialTheme.shapes.small, onClick = onTombol, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(tombol, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Isian barcode manual: tanpa spasi, maksimal 64 karakter. */
internal fun kodeManualBersih(teks: String): String = teks
