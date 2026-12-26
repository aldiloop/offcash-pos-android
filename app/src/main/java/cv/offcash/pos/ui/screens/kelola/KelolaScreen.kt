package cv.offcash.pos.ui.screens.kelola

import cv.offcash.pos.ui.screens.KartuVc9
import cv.offcash.pos.ui.screens.KepalaTokoVc9
import cv.offcash.pos.ui.screens.LabelSeksiVc9
import cv.offcash.pos.ui.screens.PilStatusVc9

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import cv.offcash.pos.R
import cv.offcash.pos.data.ModeUsaha
import cv.offcash.pos.data.Peran
import cv.offcash.pos.ui.theme.LocalWarnaPos

private fun ikon(m: MenuKelola): ImageVector = when (m) {
    MenuKelola.CEK_MUTASI -> Icons.Filled.Verified
    MenuKelola.PIUTANG -> Icons.Filled.AccountBalanceWallet
    MenuKelola.BILL_MEJA -> Icons.Filled.TableRestaurant
    MenuKelola.KELOLA_MEJA -> Icons.Filled.Edit
    MenuKelola.LAPORAN -> Icons.Filled.Assessment
    MenuKelola.LAPORAN_PAJAK -> Icons.Filled.RequestQuote
    MenuKelola.SHIFT -> Icons.Filled.People
    MenuKelola.PEMBELIAN -> Icons.Filled.ShoppingBag
    MenuKelola.OUTLET -> Icons.Filled.Store
    MenuKelola.PELANGGAN -> Icons.Filled.Group
    MenuKelola.PROMO -> Icons.Filled.LocalOffer
    MenuKelola.SINKRONISASI -> Icons.Filled.Sync
    MenuKelola.BACKUP -> Icons.Filled.Backup
}

@Composable
private fun judul(m: MenuKelola): String = stringResource(
    when (m) {
        MenuKelola.CEK_MUTASI -> R.string.menu_cek_mutasi_tinjau
        MenuKelola.PIUTANG -> R.string.piutang_judul
        MenuKelola.BILL_MEJA -> R.string.meja_judul
        MenuKelola.KELOLA_MEJA -> R.string.meja_kelola_judul
        MenuKelola.LAPORAN -> R.string.menu_laporan
        MenuKelola.LAPORAN_PAJAK -> R.string.pajak_judul
        MenuKelola.SHIFT -> R.string.menu_shift
        MenuKelola.PEMBELIAN -> R.string.menu_pembelian
        MenuKelola.OUTLET -> R.string.menu_outlet
        MenuKelola.PELANGGAN -> R.string.menu_pelanggan
        MenuKelola.PROMO -> R.string.menu_promo
        MenuKelola.SINKRONISASI -> R.string.sync_judul
        MenuKelola.BACKUP -> R.string.paket_judul
    }
)

@Composable
private fun keterangan(m: MenuKelola): String = stringResource(
    when (m) {
        MenuKelola.CEK_MUTASI -> R.string.kelola_ket_cek_mutasi
        MenuKelola.PIUTANG -> R.string.kelola_ket_piutang
        MenuKelola.BILL_MEJA -> R.string.kelola_ket_bill_meja
        MenuKelola.KELOLA_MEJA -> R.string.kelola_ket_kelola_meja
        MenuKelola.LAPORAN -> R.string.kelola_ket_laporan
        MenuKelola.LAPORAN_PAJAK -> R.string.kelola_ket_laporan_pajak
        MenuKelola.SHIFT -> R.string.kelola_ket_shift
        MenuKelola.PEMBELIAN -> R.string.kelola_ket_pembelian
        MenuKelola.OUTLET -> R.string.kelola_ket_outlet
        MenuKelola.PELANGGAN -> R.string.kelola_ket_pelanggan
        MenuKelola.PROMO -> R.string.kelola_ket_promo
        MenuKelola.SINKRONISASI -> R.string.kelola_ket_sinkronisasi
        MenuKelola.BACKUP -> R.string.kelola_ket_backup
    }
)

@Composable
private fun judulSeksi(seksi: SeksiKelola): String = stringResource(
    when (seksi) {
        SeksiKelola.PENJUALAN -> R.string.kelola_seksi_penjualan
        SeksiKelola.LAPORAN -> R.string.kelola_seksi_laporan
        SeksiKelola.OPERASIONAL -> R.string.kelola_seksi_operasional
        SeksiKelola.PELANGGAN -> R.string.kelola_seksi_pelanggan
        SeksiKelola.DATA -> R.string.kelola_seksi_data
    }
)

/**
 * Layar Kelola (design fresh Stitch "Kelola"): header storefront + judul + chip outlet,
 * grid 2 kolom dikelompokkan header seksi (label huruf besar 12sp), kartu kompak sama tinggi
 * dengan lingkaran ikon; lingkaran warna aksen (primaryContainer) hanya Cek Mutasi & Piutang,
 * sisanya netral. Guard peran & mode di [menuKelola].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KelolaScreen(
    mode: ModeUsaha?,
    peran: Peran?,
    onLaporan: () -> Unit,
    onPembelian: () -> Unit,
    onShift: () -> Unit,
    onPiutang: () -> Unit,
    onOutlet: () -> Unit,
    onSinkronisasi: () -> Unit,
    onCrm: () -> Unit,
    onPromo: () -> Unit,
    onMeja: () -> Unit,
    onKelolaMeja: () -> Unit,
    onLaporanPajak: () -> Unit,
    onPaketBackup: () -> Unit,
    onCekMutasi: () -> Unit,
    namaOutlet: String? = null,
) {
    val aksi: (MenuKelola) -> Unit = { m ->
        when (m) {
            MenuKelola.CEK_MUTASI -> onCekMutasi()
            MenuKelola.PIUTANG -> onPiutang()
            MenuKelola.BILL_MEJA -> onMeja()
            MenuKelola.KELOLA_MEJA -> onKelolaMeja()
            MenuKelola.LAPORAN -> onLaporan()
            MenuKelola.LAPORAN_PAJAK -> onLaporanPajak()
            MenuKelola.SHIFT -> onShift()
            MenuKelola.PEMBELIAN -> onPembelian()
            MenuKelola.OUTLET -> onOutlet()
            MenuKelola.PELANGGAN -> onCrm()
            MenuKelola.PROMO -> onPromo()
            MenuKelola.SINKRONISASI -> onSinkronisasi()
            MenuKelola.BACKUP -> onPaketBackup()
        }
    }
    val menu = menuKelola(mode, peran)
    KelolaIsi(
        seksiMenu = menu,
        namaOutlet = namaOutlet,
        onMenu = aksi,
    )
}

/** Isi layar Kelola tanpa state (param biasa) agar bisa dirender headless di screenshot test. */
@Composable
internal fun KelolaIsi(
    seksiMenu: List<Pair<SeksiKelola, List<MenuKelola>>>,
    namaOutlet: String?,
    onMenu: (MenuKelola) -> Unit,
    modifier: Modifier = Modifier,
) {
    val skema = MaterialTheme.colorScheme
    Scaffold(
        modifier = modifier,
        topBar = {
            KepalaTokoVc9(
                judul = stringResource(R.string.nav_lainnya),
                trailing = {
                    if (!namaOutlet.isNullOrBlank()) {
                        PilStatusVc9(teks = namaOutlet, panah = true)
                    }
                },
            )
        },
        containerColor = skema.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).testTag("kelola-list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            seksiMenu.forEach { (seksi, isi) ->
                item(key = "seksi-$seksi") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LabelSeksiVc9(teks = judulSeksi(seksi), modifier = Modifier.padding(top = 8.dp))
                        Surface(shape = RoundedCornerShape(14.dp), color = LocalWarnaPos.current.kartu,
                            border = BorderStroke(1.dp, skema.outlineVariant)) {
                            Column {
                                isi.forEachIndexed { index, m ->
                                    if (index > 0) HorizontalDivider(color = skema.outlineVariant)
                                    KartuItemKelola(
                                        ikon = ikon(m),
                                        judul = if (m == MenuKelola.CEK_MUTASI) stringResource(R.string.kelola_cek_mutasi) else judul(m),
                                        keterangan = keterangan(m),
                                    ) { onMenu(m) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KartuItemKelola(
    ikon: ImageVector,
    judul: String,
    keterangan: String,
    onClick: () -> Unit,
) {
    val skema = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(skema.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ikon, contentDescription = null, tint = skema.onPrimaryContainer, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(judul, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = skema.onSurface)
            Text(keterangan, style = MaterialTheme.typography.bodySmall, color = skema.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = skema.onSurfaceVariant)
    }
}
