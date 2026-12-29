package cv.offcash.pos.ui.screens.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.platform.testTag
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.asImageBitmap
import cv.offcash.pos.payment.QrRenderer
import cv.offcash.pos.sync.KodePairing
import cv.offcash.pos.sync.HasilPairing
import cv.offcash.pos.ui.screens.scan.BarcodeScanner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cv.offcash.pos.R
import cv.offcash.pos.sync.RestSyncApi
import cv.offcash.pos.ui.viewmodel.SinkronisasiViewModel
import cv.offcash.pos.util.TanggalFormatter

/**
 * Pengaturan → Sinkronisasi antar perangkat (T10A.10–T10A.11, R44). Hanya Owner.
 *
 * Alur: isi URL https + token + kode perangkat 2 karakter → "Tes Koneksi" → bila terhubung,
 * "Aktifkan Sinkronisasi" (semua data didaftarkan ke antrean, lalu SyncWorker jalan).
 * Token tidak pernah ditampilkan utuh (hanya 4 karakter terakhir) dan tidak pernah masuk
 * pesan/log. Bila belum dikonfigurasi, layar jujur menyatakan data hanya ada di HP ini
 * (R44-AC4) dengan tombol "Buat Backup".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SinkronisasiScreen(
    onKembali: () -> Unit,
    onBackup: () -> Unit,
    vm: SinkronisasiViewModel = viewModel(factory = SinkronisasiViewModel.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var lanjutan by rememberSaveable { mutableStateOf(false) }
    var kodeCabut by remember { mutableStateOf("") }
    var cabut by remember { mutableStateOf(false) }
    if (cabut) cv.offcash.pos.ui.screens.auth.PinUlang("Cabut akses HP $kodeCabut", { cabut = false }) {
        cabut = false
        vm.cabut(kodeCabut)
        kodeCabut = ""
    }
    var dialogPairing by remember { mutableStateOf(false) }
    var dialogSiapkan by rememberSaveable { mutableStateOf(false) }
    val undangan by vm.undangan.collectAsStateWithLifecycle()

    LaunchedEffect(state.aktif) {
        if (state.aktif) {
            dialogPairing = false
            dialogSiapkan = false
            lanjutan = false
        }
    }
    LaunchedEffect(state.pesan, dialogPairing) {
        if (dialogPairing) return@LaunchedEffect
        state.pesan?.let {
            snackbar.showSnackbar(context.getString(it))
            vm.pesanDitampilkan()
        }
    }

    if (dialogPairing) {
        PairingMasukScreen(
            urlAwal = state.url,
            sibuk = state.sedangPairing,
            pesan = state.pesan,
            onTutup = { if (!state.sedangPairing) { dialogPairing = false; vm.pesanDitampilkan() } },
            onSambung = vm::sambungPairing,
        )
        return
    }
    if (dialogSiapkan) {
        AkunSyncPusatScreen(
            sibuk = state.sedangMasukPusat,
            pesan = state.pesanMasukPusat,
            onTutup = { if (!state.sedangMasukPusat) { dialogSiapkan = false; vm.hapusPesanPusat() } },
            onMasuk = vm::hubungkanPusat,
        )
        return
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.sync_layar_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        // Stitch terbaru Sinkronisasi: satu tombol utama sticky di bawah (Aktifkan / Sinkronkan Sekarang).
        bottomBar = {
            if (state.aktif || lanjutan) Surface(tonalElevation = 2.dp) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    when (aksiUtamaSync(state.aktif)) {
                        AksiUtamaSync.AKTIFKAN -> Button(
                            onClick = vm::aktifkan,
                            enabled = state.tesOk && !state.sedangAktifkan && !state.sedangPairing,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        ) {
                            if (state.sedangAktifkan) CircularProgressIndicator() else Text(stringResource(R.string.sync_aktifkan))
                        }
                        AksiUtamaSync.SINKRONKAN -> Button(
                            onClick = vm::sinkronkanSekarang,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        ) { Text(stringResource(R.string.sync_sinkronkan)) }
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!state.aktif) {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.sync_pair_belum), style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.sync_pair_belum_info), style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = {
                            vm.pesanDitampilkan()
                            dialogPairing = true
                        }, enabled = !state.sedangPairing && !state.sedangTes && !state.sedangAktifkan && state.tokenTersimpan == null,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("pair-scan-qr")) {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.sync_pair_scan))
                        }
                        OutlinedButton(onClick = { dialogSiapkan = true },
                            enabled = !state.sedangPairing && !state.sedangTes && !state.sedangAktifkan,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("pair-buat-qr")) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.sync_pair_buat_qr))
                        }
                        Text(stringResource(R.string.sync_pair_pilih_perangkat), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { lanjutan = !lanjutan }, enabled = !state.sedangPairing && !state.sedangTes && !state.sedangAktifkan,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pair-lanjutan")) {
                            Text(stringResource(if (lanjutan) R.string.sync_pair_tutup_lanjutan else R.string.sync_pair_lanjutan))
                        }
                        TextButton(onClick = onBackup, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.sync_buat_backup))
                        }
                    }
                }
                if (state.tokenTersimpan != null && !lanjutan) {
                    TextButton(onClick = { vm.tampilHapus(true) }) { Text(stringResource(R.string.sync_nonaktifkan)) }
                }
            }

            if (state.aktif) {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.sync_pair_perangkat), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.sync_pair_kode_perangkat, state.kode), style = MaterialTheme.typography.bodyMedium)
                        if (!state.perangkatTambahan) Button(onClick = vm::buatUndangan, enabled = !state.sedangPairing,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                            if (state.sedangPairing) CircularProgressIndicator(Modifier.size(24.dp))
                            else {
                                Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.sync_pair_buat_qr))
                            }
                        }
                        if (!state.perangkatTambahan) {
                            OutlinedTextField(kodeCabut, { kodeCabut = it.uppercase().take(2) },
                                singleLine = true, label = { Text(androidx.compose.ui.res.stringResource(cv.offcash.pos.R.string.sync_kode_cabut)) })
                            TextButton(onClick = { cabut = true }, enabled = !state.sedangPairing &&
                                kodeCabut != state.kode && kodeCabut.matches(Regex("[A-Z0-9]{2}"))) {
                                Text(androidx.compose.ui.res.stringResource(cv.offcash.pos.R.string.sync_cabut))
                            }
                        }
                        Text(stringResource(if (state.perangkatTambahan) R.string.sync_pair_hp_tambahan else R.string.sync_pair_undang_info), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (state.aktif || status.jumlahDitolak > 0) Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.sync_status_judul), style = MaterialTheme.typography.titleLarge)
                    Text(
                        status.statusTerakhir ?: stringResource(R.string.sync_belum_pernah_label),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    // Stitch terbaru: baris label kiri, nilai kanan tabular.
                    BarisStatus(stringResource(R.string.sync_label_menunggu), status.jumlahPending.toString())
                    BarisStatus(
                        stringResource(R.string.sync_label_terakhir),
                        status.syncTerakhir?.let { TanggalFormatter.tanggalJam(it) } ?: stringResource(R.string.sync_belum_pernah_label),
                    )
                    if (status.jumlahDitolak > 0) {
                        BarisStatus(
                            stringResource(R.string.sync_ditolak_label),
                            stringResource(R.string.sync_ditolak_jumlah, status.jumlahDitolak),
                            galat = true,
                        )
                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.errorContainer) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                status.alasanDitolak?.let { alasan ->
                                    Text(stringResource(R.string.sync_ditolak_alasan, alasan), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                                }
                                Text(stringResource(R.string.sync_ditolak_petunjuk), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                                OutlinedButton(
                                    onClick = vm::kirimUlangDitolak,
                                    enabled = !state.sedangKirimUlang && status.jumlahDitolak > 0,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                ) {
                                    if (state.sedangKirimUlang) CircularProgressIndicator() else Text(stringResource(R.string.sync_kirim_ulang_ditolak))
                                }
                            }
                        }
                    }
                }
            }

            if (!state.aktif && lanjutan) Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.sync_konfigurasi_judul), style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = state.url,
                        enabled = !state.sedangTes && !state.sedangAktifkan && !state.sedangPairing,
                        onValueChange = vm::ubahUrl,
                        label = { Text(stringResource(R.string.sync_url_label)) },
                        supportingText = { Text(stringResource(R.string.sync_url_petunjuk)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    state.tokenTersimpan?.let {
                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(stringResource(R.string.sync_token_tersimpan, it), modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    OutlinedTextField(
                        value = state.tokenInput,
                        enabled = !state.sedangTes && !state.sedangAktifkan && !state.sedangPairing,
                        onValueChange = vm::ubahToken,
                        label = { Text(stringResource(R.string.sync_token_label)) },
                        supportingText = { Text(stringResource(R.string.sync_token_petunjuk)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = state.kode,
                        enabled = !state.sedangTes && !state.sedangAktifkan && !state.sedangPairing,
                        onValueChange = vm::ubahKode,
                        label = { Text(stringResource(R.string.sync_kode_label)) },
                        supportingText = { Text(stringResource(R.string.sync_kode_petunjuk)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (!state.aktif && lanjutan) OutlinedButton(
                onClick = vm::tesKoneksi,
                enabled = !state.sedangTes && !state.sedangAktifkan,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) {
                if (state.sedangTes) CircularProgressIndicator() else Text(stringResource(R.string.sync_tes_koneksi))
            }

            state.selisihJamMs?.let { selisih ->
                if (kotlin.math.abs(selisih) > RestSyncApi.BATAS_SELISIH_JAM_MS) {
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.errorContainer) {
                        Text(
                            stringResource(R.string.sync_jam_tidak_tepat),
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }

            if (!state.aktif) {
                // T10A.10: indikator progres push awal — proses berjalan dalam satu transaksi,
                // jadi tampilkan progres tak tentu + jumlah entri yang didaftarkan setelah selesai.
                if (state.sedangAktifkan) {
                    Text(
                        stringResource(R.string.sync_push_awal_berjalan),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                state.jumlahDidaftarkan?.let { jumlah ->
                    Text(
                        stringResource(R.string.sync_push_awal_selesai, jumlah),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                OutlinedButton(
                    onClick = { vm.tampilHapus(true) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.sync_nonaktifkan)) }
            }
        }
    }

    undangan?.let { undang -> PairingKeluarDialog(undang, vm::tutupUndangan) }

    if (state.tampilHapus) {
        AlertDialog(
            onDismissRequest = { vm.tampilHapus(false) },
            title = { Text(stringResource(R.string.sync_hapus_judul)) },
            text = { Text(stringResource(R.string.sync_hapus_pesan)) },
            confirmButton = {
                TextButton(onClick = vm::hapusKonfigurasi) { Text(stringResource(R.string.sync_nonaktifkan)) }
            },
            dismissButton = {
                TextButton(onClick = { vm.tampilHapus(false) }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
}

/** Tombol utama sticky Sinkronisasi: Aktifkan saat belum aktif, Sinkronkan Sekarang saat aktif. */
internal enum class AksiUtamaSync { AKTIFKAN, SINKRONKAN }

internal fun aksiUtamaSync(aktif: Boolean): AksiUtamaSync =
    if (aktif) AksiUtamaSync.SINKRONKAN else AksiUtamaSync.AKTIFKAN

@Composable
private fun BarisStatus(label: String, nilai: String, galat: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            nilai,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = if (galat) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
        )
    }
}

/** Local POS remains usable offline. Only linking HP utama needs a cloud account, once. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AkunSyncPusatScreen(
    sibuk: Boolean, pesan: Int?, onTutup: () -> Unit,
    onMasuk: (String, String, Boolean) -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var daftar by remember { mutableStateOf(false) }
    BackHandler { if (!sibuk) onTutup() }
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.sync_pusat_judul)) }, navigationIcon = {
                IconButton(onClick = onTutup, enabled = !sibuk) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                }
            })
        },
        bottomBar = {
            Surface(tonalElevation = 2.dp) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                    Button(onClick = {
                        val rahasia = password
                        password = ""
                        onMasuk(email.trim(), rahasia, daftar)
                    }, enabled = !sibuk && email.contains('@') && password.length in 8..128,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("sync-pusat-login")) {
                        if (sibuk) CircularProgressIndicator(Modifier.size(24.dp)) else Text(
                            stringResource(if (daftar) R.string.sync_pusat_daftar else R.string.sync_pusat_masuk))
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.sync_pusat_info), style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(email, { email = it.take(254) }, singleLine = true, enabled = !sibuk,
                label = { Text(stringResource(R.string.sync_pusat_email)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(password, { password = it.take(128) }, singleLine = true, enabled = !sibuk,
                label = { Text(stringResource(R.string.sync_pusat_password)) }, visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
            TextButton(onClick = { daftar = !daftar; password = "" }, enabled = !sibuk) {
                Text(stringResource(if (daftar) R.string.sync_pusat_punya_akun else R.string.sync_pusat_belum_akun))
            }
            if (daftar) Text(stringResource(R.string.sync_pusat_daftar_info), style = MaterialTheme.typography.bodySmall)
            pesan?.let {
                Text(stringResource(it), color = if (it == R.string.sync_pusat_verifikasi_email) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** QR opens camera first; owner explicitly confirms the destination before any request. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PairingMasukScreen(
    urlAwal: String, sibuk: Boolean, pesan: Int?, onTutup: () -> Unit, onSambung: (String, String) -> Unit,
    mulaiKamera: Boolean = true,
    pemindai: @Composable (Modifier, () -> Unit, (String) -> Unit) -> Unit = { m, gagal, kode ->
        BarcodeScanner(qr = true, modifier = m, onGalat = gagal, onKode = kode)
    },
) {
    val context = LocalContext.current
    var url by remember { mutableStateOf(urlAwal) }
    var kode by remember { mutableStateOf("") }
    var kamera by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf(false) }
    var hasilQr by remember { mutableStateOf(false) }
    var galat by remember { mutableStateOf<Int?>(null) }
    val izin = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { diberi ->
        kamera = diberi
        galat = if (diberi) null else R.string.sync_pair_izin_kamera
    }
    fun bukaKamera() {
        manual = false
        hasilQr = false
        galat = null
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            kamera = true
        } else izin.launch(Manifest.permission.CAMERA)
    }
    LaunchedEffect(Unit) { if (mulaiKamera && !sibuk) bukaKamera() }
    BackHandler { if (!sibuk) onTutup() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.sync_pair_hubungkan)) },
                navigationIcon = {
                    IconButton(onClick = onTutup, enabled = !sibuk) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 2.dp) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                    Button(onClick = { onSambung(url, kode) }, enabled = !kamera && !sibuk && (hasilQr || manual) &&
                        KodePairing.valid(kode) && KodePairing.server(url) != null, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        if (sibuk) CircularProgressIndicator(Modifier.size(24.dp)) else Text(stringResource(R.string.sync_pair_sambung))
                    }
                }
            }
        },
    ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.sync_pair_masuk_info), style = MaterialTheme.typography.bodyMedium)
                if (kamera) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).testTag("pair-camera")) {
                        pemindai(Modifier.fillMaxSize(), { kamera = false; galat = R.string.sync_pair_izin_kamera }) { q ->
                            val alamat = KodePairing.baca(q)
                            if (!kamera) return@pemindai
                            if (alamat != null) {
                                url = alamat.url; kode = alamat.kode; kamera = false; galat = null; hasilQr = true
                            } else galat = R.string.sync_pair_qr_gagal
                        }
                    }
                    TextButton(onClick = { kamera = false }) { Text(stringResource(R.string.aktivasi_tutup_kamera)) }
                } else if (hasilQr) {
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(stringResource(R.string.sync_pair_qr_terbaca), style = MaterialTheme.typography.titleMedium)
                            Text(if (url == cv.offcash.pos.sync.SyncPusat.URL) stringResource(R.string.sync_pusat_terpercaya) else url,
                                style = MaterialTheme.typography.bodySmall)
                            Text(stringResource(R.string.sync_pair_verifikasi), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    TextButton(onClick = { kode = ""; bukaKamera() }, enabled = !sibuk) {
                        Text(stringResource(R.string.sync_pair_scan_lagi))
                    }
                } else {
                    OutlinedButton(onClick = { bukaKamera() }, enabled = !sibuk,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.sync_pair_scan))
                    }
                    TextButton(onClick = { manual = !manual }, enabled = !sibuk,
                        modifier = Modifier.fillMaxWidth().testTag("pair-manual")) {
                        Text(stringResource(if (manual) R.string.sync_pair_tutup_manual else R.string.sync_pair_manual))
                    }
                    if (manual) {
                        OutlinedTextField(value = kode, onValueChange = { kode = KodePairing.normal(it).take(10) },
                            label = { Text(stringResource(R.string.sync_pair_kode)) }, singleLine = true,
                            enabled = !sibuk, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = url, onValueChange = { url = it.take(241) },
                            label = { Text(stringResource(R.string.sync_pair_alamat)) },
                            singleLine = true, enabled = !sibuk, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.fillMaxWidth())
                        Text(stringResource(R.string.sync_pair_verifikasi), style = MaterialTheme.typography.bodySmall)
                    }
                }
                (galat ?: pesan)?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
    }
}

@Composable
private fun PairingKeluarDialog(undangan: HasilPairing.Undangan, onTutup: () -> Unit) {
    val payload = remember(undangan) { KodePairing.qr(undangan.url, undangan.kode) }
    val gambar = remember(payload) { payload?.let { runCatching { QrRenderer.render(it, 384).asImageBitmap() }.getOrNull() } }
    fun hitungSisa() = undangan.sisaDetik(android.os.SystemClock.elapsedRealtime(), System.currentTimeMillis())
    var sisa by remember(undangan) { mutableIntStateOf(hitungSisa()) }
    LaunchedEffect(undangan) {
        while (sisa > 0) {
            kotlinx.coroutines.delay(1000)
            sisa = minOf(sisa, hitungSisa())
        }
    }
    AlertDialog(
        onDismissRequest = onTutup,
        title = { Text(stringResource(R.string.sync_pair_undang)) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (sisa > 0) {
                    gambar?.let { Image(it, contentDescription = stringResource(R.string.sync_pair_qr), modifier = Modifier.size(182.dp)) }
                    Text(undangan.kode.chunked(5).joinToString(" "), style = MaterialTheme.typography.headlineSmall)
                    Text(if (undangan.url == cv.offcash.pos.sync.SyncPusat.URL) stringResource(R.string.sync_pusat_terpercaya) else undangan.url,
                        style = MaterialTheme.typography.bodySmall)
                    Text(stringResource(R.string.sync_pair_sisa, sisa / 60, sisa % 60), style = MaterialTheme.typography.labelMedium)
                    Text(stringResource(R.string.sync_pair_rahasia), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                } else Text(stringResource(R.string.sync_pair_kedaluwarsa))
            }
        },
        confirmButton = { TextButton(onClick = onTutup) { Text(stringResource(R.string.sync_pair_tutup)) } },
    )
}
