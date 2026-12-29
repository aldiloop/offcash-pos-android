package cv.offcash.pos.ui.screens.auth

import cv.offcash.pos.ui.screens.KepalaTokoVc9
import cv.offcash.pos.ui.screens.LabelSeksiVc9

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cv.offcash.pos.R
import cv.offcash.pos.data.Peran
import cv.offcash.pos.ui.navigation.Sesi
import cv.offcash.pos.ui.adaptif.batasLebarKonten
import cv.offcash.pos.ui.screens.KartuPos
import cv.offcash.pos.ui.theme.LocalWarnaPos

/**
 * Layar Akun utama (design fresh Stitch "Akun"): header storefront + judul, kartu profil
 * (avatar inisial, nama, pil peran, nama outlet), seksi Preferensi / Keamanan / Bantuan,
 * tombol Keluar stadium bingkai merah. Warna hanya dari token tema sehingga mode gelap ikut.
 */
@Composable
fun AkunScreen(
    sesi: Sesi?,
    peran: Peran?,
    onGantiPin: () -> Unit,
    onBantuan: () -> Unit,
    modifier: Modifier = Modifier,
    onPengaturan: () -> Unit = {},
    onKunciLayar: () -> Unit,
    onKeluar: () -> Unit,
    /** Status + perpanjang kode aktivasi (hanya prod; null di demo). */
    onKodeAktivasi: (() -> Unit)? = null,
    namaOutlet: String? = null,
) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as? cv.offcash.pos.OffCashPosApp
    val store = app?.container?.settingsStore
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val modeGelap by (store?.temaGelap ?: kotlinx.coroutines.flow.flowOf(false)).collectAsState(initial = false)
    AkunIsi(
        sesi = sesi,
        peran = peran,
        namaOutlet = namaOutlet,
        modeGelap = modeGelap,
        onModeGelap = { aktif -> scope.launch { store?.setTemaGelap(aktif) } },
        onGantiPin = onGantiPin,
        onBantuan = onBantuan,
        onPengaturan = onPengaturan,
        onKunciLayar = onKunciLayar,
        onKeluar = onKeluar,
        onKodeAktivasi = onKodeAktivasi,
        modifier = modifier,
    )
}

/** Isi layar Akun tanpa state (param biasa) agar bisa dirender headless di screenshot test. */
@Composable
internal fun AkunIsi(
    sesi: Sesi?,
    peran: Peran?,
    namaOutlet: String?,
    modeGelap: Boolean,
    onModeGelap: (Boolean) -> Unit,
    onGantiPin: () -> Unit,
    onBantuan: () -> Unit,
    modifier: Modifier = Modifier,
    onPengaturan: () -> Unit = {},
    onKunciLayar: () -> Unit,
    onKeluar: () -> Unit,
    onKodeAktivasi: (() -> Unit)? = null,
) {
    val skema = MaterialTheme.colorScheme
    Scaffold(
        modifier = modifier,
        topBar = {
            KepalaTokoVc9(judul = stringResource(R.string.nav_akun), subjudul = stringResource(R.string.c2_profil))
        },
        containerColor = skema.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .batasLebarKonten()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Kartu profil
            KartuPos(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(46.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = skema.primary,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = (sesi?.nama ?: stringResource(R.string.akun_pengguna)).take(1).uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                color = skema.onPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = sesi?.nama ?: stringResource(R.string.akun_pengguna),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = skema.primaryContainer,
                            ) {
                                Text(
                                    text = stringResource(
                                        when (peran) {
                                            Peran.OWNER -> R.string.peran_owner
                                            Peran.MANAGER -> R.string.peran_manager
                                            Peran.CASHIER -> R.string.peran_kasir
                                            null -> R.string.peran_kasir
                                        }
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = skema.onPrimaryContainer,
                                )
                            }
                        }
                        Text(
                            text = when {
                                !namaOutlet.isNullOrBlank() -> namaOutlet
                                sesi?.outletId != null -> stringResource(R.string.akun_outlet, sesi.outletId)
                                else -> stringResource(R.string.app_name)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = skema.onSurfaceVariant,
                        )
                    }
                }
            }

            // Seksi Preferensi
            SeksiAkun(stringResource(R.string.akun_preferensi)) {
                cv.offcash.pos.ui.theme.TombolTema(Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(stringResource(R.string.akun_mode_gelap), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                    }
                    Switch(
                        checked = modeGelap,
                        onCheckedChange = onModeGelap,
                    )
                }
                HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(stringResource(R.string.akun_bahasa), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(stringResource(R.string.akun_bahasa_indonesia), style = MaterialTheme.typography.labelMedium, color = skema.onSurfaceVariant)
                        // Bahasa saat ini hanya informasi: tidak ada tombol palsu.
                    }
                }
            }

            // Seksi Keamanan
            SeksiAkun(stringResource(R.string.akun_keamanan)) {
                if (cv.offcash.pos.data.RoleGuard.boleh(peran, cv.offcash.pos.data.Permission.BUKA_PENGATURAN)) {
                    BarisMenuAkun(
                        judul = stringResource(R.string.pengaturan_judul),
                        onKlik = onPengaturan,
                    )
                    HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.5f))
                }
                BarisMenuAkun(
                    judul = stringResource(R.string.ganti_pin_judul),
                    onKlik = onGantiPin,
                )
                HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.5f))
                BarisMenuAkun(
                    judul = stringResource(R.string.kunci_layar),
                    onKlik = onKunciLayar,
                )
                if (onKodeAktivasi != null) {
                    HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.5f))
                    BarisMenuAkun(
                        judul = stringResource(R.string.aktivasi_kode),
                        onKlik = onKodeAktivasi,
                    )
                }
            }

            // Seksi Bantuan
            SeksiAkun(stringResource(R.string.akun_bantuan_dukungan)) {
                BarisMenuAkun(
                    judul = stringResource(R.string.bantuan_judul),
                    onKlik = onBantuan,
                )
            }

            Spacer(Modifier.height(8.dp))

            // Tombol Keluar: stadium, bingkai error, teks merah
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onKeluar),
                shape = RoundedCornerShape(100),
                color = LocalWarnaPos.current.kartu,
                border = BorderStroke(1.dp, skema.error),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.keluar),
                        style = MaterialTheme.typography.labelLarge,
                        color = skema.error,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SeksiAkun(
    judul: String,
    isi: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LabelSeksiVc9(teks = judul, modifier = Modifier.padding(horizontal = 4.dp))
        KartuPos(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
        ) {
            Column { isi() }
        }
    }
}

@Composable
private fun BarisMenuAkun(
    judul: String,
    onKlik: () -> Unit,
) {
    val skema = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onKlik)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(judul, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = skema.onSurfaceVariant)
    }
}
