package cv.offcash.pos.ui.screens.meja

import androidx.compose.foundation.layout.Arrangement
import cv.offcash.pos.ui.screens.KartuPosDefaults
import cv.offcash.pos.ui.screens.KartuPos
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cv.offcash.pos.R
import cv.offcash.pos.ui.theme.GayaUang
import cv.offcash.pos.data.StatusMeja
import cv.offcash.pos.data.dao.RingkasanMeja
import cv.offcash.pos.ui.viewmodel.MejaDaftarViewModel
import cv.offcash.pos.util.RupiahFormatter
import kotlinx.coroutines.delay

/**
 * Daftar meja F&B (pengganti grid meja di Beranda yang dihapus). Dibuka dari lembar
 * Lainnya → Meja saat mode F&B. Mengetuk meja membuka bill-nya.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MejaDaftarScreen(
    onKembali: () -> Unit,
    onMeja: (String) -> Unit,
    vm: MejaDaftarViewModel = viewModel(factory = MejaDaftarViewModel.Factory),
) {
    val ringkasan by vm.ringkasanMeja.collectAsStateWithLifecycle()
    var sekarang by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            sekarang = System.currentTimeMillis()
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                // Stitch terbaru: judul saja, tanpa subjudul di bawah judul top bar.
                title = { Text(stringResource(R.string.meja_daftar_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
    ) { padding ->
        val premium = cv.offcash.pos.ui.theme.LocalPremium.current
        if (!premium && ringkasan.none { it.status == StatusMeja.OCCUPIED }) {
            Text(stringResource(R.string.butuh_premium), modifier = Modifier.padding(padding).padding(16.dp))
        } else GridMeja(if (premium) ringkasan else ringkasan.filter { it.status == StatusMeja.OCCUPIED }, Modifier.padding(padding), sekarang, onMeja)
    }
}

@Composable
internal fun GridMeja(
    ringkasan: List<RingkasanMeja>,
    modifier: Modifier,
    sekarang: Long,
    onMeja: (String) -> Unit,
) {
    val filter = androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf<StatusMeja?>(null) }
    val aktif = if (cv.offcash.pos.ui.theme.LocalPremium.current) filter.value else null
    val terlihat = ringkasan.filter { aktif == null || it.status == aktif }
    Column(modifier.fillMaxSize()) {
        if (cv.offcash.pos.ui.theme.LocalPremium.current) {
            androidx.compose.foundation.lazy.LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val pilihan = listOf(null to R.string.kasir_kategori_semua, StatusMeja.EMPTY to R.string.meja_kosong,
                    StatusMeja.OCCUPIED to R.string.meja_terisi_label)
                pilihan.forEach { (status, label) ->
                    item {
                        cv.offcash.pos.ui.screens.ChipPilihan(
                            selected = aktif == status, onClick = { filter.value = status },
                            label = { Text(stringResource(label)) },
                        )
                    }
                }
            }
        }
        if (terlihat.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(if (ringkasan.isEmpty()) R.string.beranda_meja_kosong else R.string.c2_meja_hasil),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(terlihat, key = { it.mejaId }) { m ->
                    val terisi = m.status == StatusMeja.OCCUPIED
                    KartuPos(
                        onClick = { onMeja(m.mejaId) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 132.dp),
                        colors = if (terisi) {
                            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        } else {
                            KartuPosDefaults.warna()
                        },
                    ) {
                        Column(
                            Modifier.fillMaxSize().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    m.nama,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (terisi) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Text(
                                        stringResource(if (terisi) R.string.meja_terisi_label else R.string.meja_kosong),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (terisi) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (terisi) {
                                Text(
                                    RupiahFormatter.format(m.total),
                                    style = GayaUang.nominal,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                m.dibukaPada?.let { dibuka ->
                                    Text(
                                        durasi(sekarang - dibuka),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
