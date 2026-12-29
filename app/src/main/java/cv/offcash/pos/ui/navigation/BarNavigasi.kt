package cv.offcash.pos.ui.navigation

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import cv.offcash.pos.ui.adaptif.AdaptiveSheetOrDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cv.offcash.pos.R
import cv.offcash.pos.data.ModeUsaha
import cv.offcash.pos.data.Peran
import cv.offcash.pos.data.Permission
import cv.offcash.pos.data.RoleGuard

/**
 * Bottom nav utama (5 item, kiri ke kanan): Kasir, Produk, HPP & Bahan Baku, Lainnya, Akun.
 * Tampil di layar tab (Kasir, Produk, HPP & Bahan Baku); warna mengikuti tema. Item aktif
 * memakai warna primer; label selalu tampil agar jelas.
 */
@Composable
fun BarNavigasiUtama(
    ruteAktif: Rute,
    onKasir: () -> Unit,
    onProduk: () -> Unit,
    onHpp: () -> Unit,
    onLainnya: () -> Unit,
    onAkun: () -> Unit,
    tampilInventori: Boolean = true,
    paketBisnis: Boolean = true,
) {
    if (ruteAktif == Rute.HITUNG_HPP) {
        cv.offcash.pos.ui.theme.RincianAsli {
            BarHpp(ruteAktif, onKasir, onProduk, onHpp, onLainnya, onAkun, tampilInventori, paketBisnis)
        }
        return
    }
    Column(Modifier.background(MaterialTheme.colorScheme.surface).navigationBarsPadding()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            @Composable
            fun tab(rute: Rute, label: Int, aksi: () -> Unit) {
                val aktif = ruteAktif == rute
                val tinta = if (aktif) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    Modifier.weight(1f).selectable(aktif, role = androidx.compose.ui.semantics.Role.Tab, onClick = aksi)
                        .heightIn(min = 56.dp).padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(Modifier.size(20.dp, 3.dp).background(if (aktif) tinta else androidx.compose.ui.graphics.Color.Transparent))
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (rute == Rute.HITUNG_HPP && !paketBisnis) {
                            Icon(Icons.Filled.Lock, stringResource(R.string.butuh_premium), Modifier.size(14.dp))
                        }
                        Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = tinta,
                            fontWeight = if (aktif) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal)
                    }
                }
            }
            tab(Rute.KASIR, R.string.nav_kasir, onKasir)
            if (tampilInventori) {
                tab(Rute.PRODUK, R.string.nav_produk, onProduk)
                tab(Rute.HITUNG_HPP, R.string.hpp_tab_nav, onHpp)
            }
            tab(Rute.KELOLA, R.string.nav_lainnya, onLainnya)
            tab(Rute.AKUN, R.string.nav_akun, onAkun)
        }
    }
}

@Composable
private fun BarHpp(
    ruteAktif: Rute,
    onKasir: () -> Unit,
    onProduk: () -> Unit,
    onHpp: () -> Unit,
    onLainnya: () -> Unit,
    onAkun: () -> Unit,
    tampilInventori: Boolean = true,
    paketBisnis: Boolean = true,
) {
    // Terapan 2026-12-16: bar menyatu dengan latar + garis tipis di atas; item aktif memakai
    // wadah greige dan label tebal.
    Column {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    NavigationBar(containerColor = MaterialTheme.colorScheme.background, tonalElevation = 0.dp) {
        NavigationBarItem(
            selected = ruteAktif == Rute.KASIR,
            onClick = onKasir,
            icon = { Icon(if (ruteAktif == Rute.KASIR) Icons.Filled.PointOfSale else Icons.Outlined.PointOfSale, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_kasir)) },
            colors = warnaItemBar(),
        )
        if (tampilInventori) NavigationBarItem(
            selected = ruteAktif == Rute.PRODUK,
            onClick = onProduk,
            icon = { Icon(if (ruteAktif == Rute.PRODUK) Icons.Filled.Inventory2 else Icons.Outlined.Inventory2, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_produk)) },
            colors = warnaItemBar(),
        )
        if (tampilInventori) NavigationBarItem(
            selected = ruteAktif == Rute.HITUNG_HPP,
            onClick = onHpp,
            icon = { Icon(if (!paketBisnis) Icons.Filled.Lock else if (ruteAktif == Rute.HITUNG_HPP) Icons.Filled.Calculate else Icons.Outlined.Calculate, contentDescription = if (paketBisnis) null else stringResource(R.string.butuh_premium)) },
            label = { Text(stringResource(R.string.hpp_tab_nav)) },
            colors = warnaItemBar(),
        )
        NavigationBarItem(
            selected = ruteAktif == Rute.KELOLA,
            onClick = onLainnya,
            icon = { Icon(if (ruteAktif == Rute.KELOLA) Icons.Filled.Storefront else Icons.Outlined.Storefront, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_lainnya)) },
            colors = warnaItemBar(),
        )
        NavigationBarItem(
            selected = ruteAktif == Rute.AKUN,
            onClick = onAkun,
            icon = { Icon(if (ruteAktif == Rute.AKUN) Icons.Filled.Person else Icons.Outlined.Person, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_akun)) },
            colors = warnaItemBar(),
        )
    }
    }
}

/** Item aktif: wadah greige + ikon gelap; label aktif tebal. */
@Composable
private fun warnaItemBar() = NavigationBarItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedTextColor = MaterialTheme.colorScheme.onSurface,
    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun warnaItemRail() = NavigationRailItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedTextColor = MaterialTheme.colorScheme.onSurface,
    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

/**
 * NavigationRail kiri untuk lebar ≥ 600 dp (R50-AC2): item dan aksi sama dengan
 * [BarNavigasiUtama]; Kelola + Akun di bawah agar tab utama mudah dijangkau ibu jari kiri.
 */
@Composable
fun RailNavigasiUtama(
    ruteAktif: Rute,
    onKasir: () -> Unit,
    onProduk: () -> Unit,
    onHpp: () -> Unit,
    onLainnya: () -> Unit,
    onAkun: () -> Unit,
    tampilInventori: Boolean = true,
    paketBisnis: Boolean = true,
) {
    Row(Modifier.fillMaxHeight()) {
    NavigationRail(containerColor = MaterialTheme.colorScheme.background) {
        NavigationRailItem(
            selected = ruteAktif == Rute.KASIR,
            onClick = onKasir,
            icon = { Icon(Icons.Filled.PointOfSale, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_kasir)) },
            colors = warnaItemRail(),
        )
        if (tampilInventori) NavigationRailItem(
            selected = ruteAktif == Rute.PRODUK,
            onClick = onProduk,
            icon = { Icon(Icons.Filled.Inventory2, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_produk)) },
            colors = warnaItemRail(),
        )
        if (tampilInventori) NavigationRailItem(
            selected = ruteAktif == Rute.HITUNG_HPP,
            onClick = onHpp,
            icon = { Icon(if (paketBisnis) Icons.Filled.Calculate else Icons.Filled.Lock, contentDescription = if (paketBisnis) null else stringResource(R.string.butuh_premium)) },
            label = { Text(stringResource(R.string.hpp_tab_nav)) },
            colors = warnaItemRail(),
        )
        Spacer(Modifier.weight(1f))
        NavigationRailItem(
            selected = ruteAktif == Rute.KELOLA,
            onClick = onLainnya,
            icon = { Icon(Icons.Filled.Storefront, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_lainnya)) },
            colors = warnaItemRail(),
        )
        NavigationRailItem(
            selected = ruteAktif == Rute.AKUN,
            onClick = onAkun,
            icon = { Icon(Icons.Filled.AccountCircle, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_akun)) },
            colors = warnaItemRail(),
        )
    }
    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** Satu baris menu di lembar bawah: ikon + teks, target tap min 48 dp. */
@Composable
private fun BarisLembar(
    ikon: ImageVector,
    teks: String,
    onKlik: () -> Unit,
    warnaTeks: Color = Color.Unspecified,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
            .clickable(role = Role.Button, onClick = onKlik),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val warnaIkon = if (warnaTeks == Color.Unspecified) MaterialTheme.colorScheme.primary else warnaTeks
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(13.dp),
                color = if (warnaTeks == Color.Unspecified) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(ikon, contentDescription = null, tint = warnaIkon)
                }
            }
            Text(
                teks,
                modifier = Modifier.weight(1f),
                color = if (warnaTeks == Color.Unspecified) MaterialTheme.colorScheme.onSurface else warnaTeks,
                style = MaterialTheme.typography.titleSmall,
            )
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = if (warnaTeks == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else warnaTeks,
            )
        }
    }
}

/**
 * Lembar "Lainnya": semua menu lain, dengan guard peran di tiap baris.
 * Guard rute tetap berlaku saat dibuka. HPP & Bahan Baku tidak ada di sini lagi —
 * sudah jadi tab sendiri di bottom nav. Baris Meja + Kelola Meja hanya tampil
 * saat mode F&B (pengganti grid meja di Beranda yang dihapus, supaya alur
 * dine-in tidak hilang).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LembarLainnya(
    mode: ModeUsaha?,
    peran: Peran?,
    onTutup: () -> Unit,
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
    onPengaturan: () -> Unit,
    onLaporanPajak: () -> Unit,
    onPaketBackup: () -> Unit,
    /** Cek mutasi + tinjauan pembayaran QRIS (H-03, M-08); Owner/Manager. */
    onCekMutasi: () -> Unit,
) {
    // HP: bottom sheet; tablet: dialog (R50-AC4). Isi sudah dapat digulir.
    AdaptiveSheetOrDialog(onTutup = onTutup, judul = stringResource(R.string.nav_lainnya)) {
        if (RoleGuard.boleh(peran, Permission.LAPORAN_OUTLET_SENDIRI)) {
            BarisLembar(Icons.Filled.Assessment, stringResource(R.string.menu_laporan), onLaporan)
        }
        if (RoleGuard.boleh(peran, Permission.TANDAI_CEK_MUTASI)) {
            BarisLembar(Icons.Filled.Verified, stringResource(R.string.menu_cek_mutasi_tinjau), onCekMutasi)
        }
        // Simulasi PPh Final 0,5% memakai omzet semua outlet (R49-AC1) → Owner.
        if (RoleGuard.boleh(peran, Permission.LAPORAN_SEMUA_OUTLET)) {
            BarisLembar(Icons.Filled.RequestQuote, stringResource(R.string.pajak_judul), onLaporanPajak)
        }
        if (RoleGuard.boleh(peran, Permission.KELOLA_INVENTORI)) {
            BarisLembar(Icons.Filled.ShoppingBag, stringResource(R.string.menu_pembelian), onPembelian)
        }
        BarisLembar(Icons.Filled.People, stringResource(R.string.menu_shift), onShift)
        BarisLembar(Icons.Filled.AccountBalanceWallet, stringResource(R.string.piutang_judul), onPiutang)
        if (RoleGuard.boleh(peran, Permission.PENGATURAN_OUTLET)) {
            BarisLembar(Icons.Filled.Store, stringResource(R.string.menu_outlet), onOutlet)
        }
        if (RoleGuard.boleh(peran, Permission.PENGATURAN_SINKRONISASI)) BarisLembar(Icons.Filled.Sync, stringResource(R.string.sync_judul), onSinkronisasi)
        if (RoleGuard.boleh(peran, Permission.KELOLA_PROMO_PELANGGAN)) {
            BarisLembar(Icons.Filled.Group, stringResource(R.string.menu_pelanggan), onCrm)
            BarisLembar(Icons.Filled.LocalOffer, stringResource(R.string.menu_promo), onPromo)
        }
        // Daftar meja hanya relevan di mode F&B.
        if (mode == ModeUsaha.FNB) {
            BarisLembar(Icons.Filled.TableRestaurant, stringResource(R.string.meja_judul), onMeja)
            if (RoleGuard.boleh(peran, Permission.KELOLA_MEJA)) {
                BarisLembar(Icons.Filled.Edit, stringResource(R.string.meja_kelola_judul), onKelolaMeja)
            }
        }
        if (RoleGuard.boleh(peran, Permission.BACKUP_RESTORE)) {
            BarisLembar(Icons.Filled.Backup, stringResource(R.string.paket_judul), onPaketBackup)
        }
        if (RoleGuard.boleh(peran, Permission.BUKA_PENGATURAN)) {
        BarisLembar(Icons.Filled.Settings, stringResource(R.string.pengaturan_judul), onPengaturan)
    }
    }
}

/**
 * Lembar "Akun": info pengguna yang login, Ganti PIN, Kunci Layar, Keluar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LembarAkun(
    sesi: Sesi?,
    peran: Peran?,
    onTutup: () -> Unit,
    onGantiPin: () -> Unit,
    onBantuan: () -> Unit,
    onKunciLayar: () -> Unit,
    onKeluar: () -> Unit,
    /** Status + perpanjang kode aktivasi; null = tidak ditampilkan (flavor demo). */
    onAktivasi: (() -> Unit)? = null,
) {
    AdaptiveSheetOrDialog(onTutup = onTutup, judul = stringResource(R.string.nav_akun)) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(modifier = Modifier.size(56.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            sesi?.nama?.firstOrNull()?.uppercase() ?: "?",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(sesi?.nama ?: "", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surface) {
                        Text(
                            stringResource(
                                when (peran) {
                                    Peran.OWNER -> R.string.peran_owner
                                    Peran.MANAGER -> R.string.peran_manager
                                    Peran.CASHIER -> R.string.peran_kasir
                                    null -> R.string.peran_kasir
                                }
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        BarisLembar(Icons.Filled.Key, stringResource(R.string.ganti_pin_judul), onGantiPin)
        // Bantuan untuk semua peran (kasir tidak bisa membuka Pengaturan).
        BarisLembar(Icons.AutoMirrored.Filled.HelpOutline, stringResource(R.string.bantuan_judul), onBantuan)
        if (onAktivasi != null) {
            BarisLembar(Icons.Filled.Verified, stringResource(R.string.perpanjang_aktivasi_menu), onAktivasi)
        }
        BarisLembar(Icons.Filled.Lock, stringResource(R.string.kunci_layar), onKunciLayar)
        BarisLembar(
            Icons.AutoMirrored.Filled.Logout,
            stringResource(R.string.keluar),
            onKeluar,
            warnaTeks = MaterialTheme.colorScheme.error,
        )
    }
}
