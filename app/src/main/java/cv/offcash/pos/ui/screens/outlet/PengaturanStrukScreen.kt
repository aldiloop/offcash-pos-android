package cv.offcash.pos.ui.screens.outlet

import cv.offcash.pos.ui.screens.KartuVc9
import cv.offcash.pos.ui.screens.KepalaKembaliVc9
import cv.offcash.pos.ui.screens.TombolHitamVc9
import cv.offcash.pos.ui.theme.LocalWarnaPos

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import cv.offcash.pos.AppContainer
import cv.offcash.pos.R
import cv.offcash.pos.data.Outlet
import cv.offcash.pos.data.PengaturanStruk
import cv.offcash.pos.ui.screens.KartuPos
import cv.offcash.pos.ui.screens.TombolUtama
import cv.offcash.pos.ui.theme.RadiusPos
import cv.offcash.pos.ui.viewmodel.pabrikVm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Pengaturan Struk (terapan 2026-12-16, acuan 06-pengaturan-struk.png): nama toko, alamat,
 * nama kasir, pesan bawah, dan pratinjau struk yang ikut berubah saat mengetik. Nama/alamat
 * tersimpan di entitas Outlet; nama kasir & pesan bawah di DataStore.
 */
class PengaturanStrukViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore

    val outlet: StateFlow<Outlet?> = combine(
        repo.outlet.observeSemua(),
        settings.outletAktifId,
    ) { daftar, id -> daftar.firstOrNull { it.id == id } ?: daftar.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val struk: StateFlow<PengaturanStruk> = settings.struk
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PengaturanStruk())

    private val _tersimpan = MutableStateFlow(false)
    val tersimpan = _tersimpan.asStateFlow()

    fun tersimpanDitampilkan() { _tersimpan.value = false }

    fun simpan(namaToko: String, alamat: String, namaKasir: String, pesanBawah: String) {
        viewModelScope.launch {
            val userId = container.sessionManager.sesi.value?.userId ?: return@launch
            val o = outlet.value ?: return@launch
            if (namaToko.isBlank()) return@launch
            runCatching {
                repo.outlet.ubahOutlet(o.id, namaToko.trim(), alamat.trim().ifEmpty { null }, o.kodeStruk, o.mode, userId)
                settings.setStruk(namaKasir, pesanBawah)
            }.onSuccess { _tersimpan.value = true }
        }
    }

    companion object {
        val Factory = pabrikVm { PengaturanStrukViewModel(it) }
    }
}

@Composable
fun PengaturanStrukScreen(
    onKembali: () -> Unit,
    vm: PengaturanStrukViewModel = viewModel(factory = PengaturanStrukViewModel.Factory),
) {
    val outlet by vm.outlet.collectAsStateWithLifecycle()
    val struk by vm.struk.collectAsStateWithLifecycle()
    val tersimpan by vm.tersimpan.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val teksTersimpan = stringResource(R.string.struk_pengaturan_tersimpan)

    var namaToko by rememberSaveable { mutableStateOf("") }
    var alamat by rememberSaveable { mutableStateOf("") }
    var namaKasir by rememberSaveable { mutableStateOf("") }
    var pesanBawah by rememberSaveable { mutableStateOf(PengaturanStruk.PESAN_DEFAULT) }

    // Isi sekali per outlet yang dimuat; pengguna tetap bisa mengedit setelahnya.
    LaunchedEffect(outlet?.id, struk.namaKasir) {
        val o = outlet ?: return@LaunchedEffect
        if (namaToko.isEmpty()) namaToko = o.nama
        if (alamat.isEmpty()) alamat = o.alamat.orEmpty()
        namaKasir = struk.namaKasir
        pesanBawah = struk.pesanBawah
    }
    LaunchedEffect(tersimpan) {
        if (tersimpan) {
            snackbar.showSnackbar(teksTersimpan)
            vm.tersimpanDitampilkan()
        }
    }

    PengaturanStrukIsi(
        namaToko = namaToko,
        ubahNamaToko = { namaToko = it },
        alamat = alamat,
        ubahAlamat = { alamat = it },
        namaKasir = namaKasir,
        ubahNamaKasir = { namaKasir = it },
        pesanBawah = pesanBawah,
        ubahPesanBawah = { pesanBawah = it },
        onKembali = onKembali,
        onSimpan = { vm.simpan(namaToko, alamat, namaKasir, pesanBawah) },
        snackbar = snackbar,
    )
}

/** Isi layar Pengaturan Struk tanpa ViewModel agar bisa dirender di screenshot test. */
@Composable
internal fun PengaturanStrukIsi(
    namaToko: String,
    ubahNamaToko: (String) -> Unit,
    alamat: String,
    ubahAlamat: (String) -> Unit,
    namaKasir: String,
    ubahNamaKasir: (String) -> Unit,
    pesanBawah: String,
    ubahPesanBawah: (String) -> Unit,
    onKembali: () -> Unit,
    onSimpan: () -> Unit,
    snackbar: SnackbarHostState? = null,
) {
    val kartu = LocalWarnaPos.current.kartu
    val warnaKolom = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        unfocusedContainerColor = kartu,
        focusedContainerColor = kartu,
        unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Scaffold(
        topBar = {
            KepalaKembaliVc9(
                judul = stringResource(R.string.struk_pengaturan_judul),
                subjudul = stringResource(R.string.struk_pengaturan_sub),
                onKembali = onKembali,
            )
        },
        snackbarHost = { if (snackbar != null) SnackbarHost(snackbar) },
        bottomBar = {
            TombolHitamVc9(
                teks = stringResource(R.string.simpan),
                onClick = onSimpan,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            KolomStruk(stringResource(R.string.struk_nama_toko)) {
                OutlinedTextField(
                    value = namaToko,
                    onValueChange = ubahNamaToko,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = warnaKolom,
                )
            }
            KolomStruk(stringResource(R.string.struk_alamat_toko)) {
                OutlinedTextField(
                    value = alamat,
                    onValueChange = ubahAlamat,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    placeholder = { Text(stringResource(R.string.struk_alamat_placeholder)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = warnaKolom,
                )
            }
            KolomStruk(stringResource(R.string.struk_nama_kasir)) {
                OutlinedTextField(
                    value = namaKasir,
                    onValueChange = ubahNamaKasir,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = warnaKolom,
                )
            }
            KolomStruk(stringResource(R.string.struk_pesan_bawah)) {
                OutlinedTextField(
                    value = pesanBawah,
                    onValueChange = ubahPesanBawah,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = warnaKolom,
                )
            }

            Text(
                stringResource(R.string.struk_pratinjau),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(top = 6.dp),
            )
            PratinjauStruk(namaToko, alamat, namaKasir, pesanBawah)
            androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun KolomStruk(label: String, isi: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        isi()
    }
}

/** Pratinjau struk: isi contoh tetap (bukan data nyata) agar tata letak terlihat langsung. */
@Composable
private fun PratinjauStruk(namaToko: String, alamat: String, namaKasir: String, pesanBawah: String) {
    KartuVc9(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                namaToko.ifEmpty { stringResource(R.string.struk_nama_toko_placeholder) },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Text(
                alamat.ifEmpty { stringResource(R.string.struk_alamat_placeholder_preview) },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            BarisPratinjau(stringResource(R.string.struk_no), "AS-20261216-0001")
            BarisPratinjau(stringResource(R.string.struk_tanggal), "16 Des 2026, 14.25")
            BarisPratinjau(stringResource(R.string.struk_kasir), namaKasir.ifEmpty { "-" })
            GarisPutus()
            BarisPratinjau(stringResource(R.string.struk_contoh_item), "Rp4.000")
            Text(
                stringResource(R.string.struk_contoh_qty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            GarisPutus()
            Row(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.struk_total), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text(
                    "Rp4.000",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Right,
                )
            }
            BarisPratinjau(stringResource(R.string.struk_tunai), "Rp4.000")
            BarisPratinjau(stringResource(R.string.struk_kembalian), "Rp0")
            if (pesanBawah.isNotBlank()) {
                Text(
                    pesanBawah,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun BarisPratinjau(kiri: String, kanan: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(kiri, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(kanan, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Right)
    }
}

@Composable
private fun GarisPutus() {
    Canvas(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp)) {
        val garis = 4.dp.toPx()
        val lebar = size.width
        var x = 0f
        while (x < lebar) {
            drawLine(
                color = androidx.compose.ui.graphics.Color.LightGray,
                start = androidx.compose.ui.geometry.Offset(x, 0f),
                end = androidx.compose.ui.geometry.Offset(x + garis, 0f),
                strokeWidth = size.height,
            )
            x += garis * 2
        }
    }
}
