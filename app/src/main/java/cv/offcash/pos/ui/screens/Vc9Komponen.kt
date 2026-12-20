package cv.offcash.pos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cv.offcash.pos.R
import cv.offcash.pos.ui.theme.LocalWarnaPos
import cv.offcash.pos.ui.theme.RadiusPos

/**
 * Komponen visual vc9 (acuan design-terapan-2026-12-16): kepala layar kotak hitam, pil putih
 * bergaris, kartu putih radius 16, tombol hitam, kotak inisial, dan badge stok habis kuning.
 * Semua memakai token tema (MaterialTheme.colorScheme + LocalWarnaPos + RadiusPos).
 */

@Composable
internal fun KotakIkonToko(modifier: Modifier = Modifier, ukuran: Dp = 40.dp) {
    Box(
        modifier.size(ukuran).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Filled.Storefront,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(ukuran * 0.55f),
        )
    }
}

@Composable
internal fun KepalaTokoVc9(
    judul: String,
    subjudul: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        KotakIkonToko()
        Column(Modifier.weight(1f)) {
            Text(
                judul,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subjudul.isNullOrBlank()) {
                Text(
                    subjudul,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

@Composable
internal fun KepalaKembaliVc9(
    judul: String,
    onKembali: () -> Unit,
    subjudul: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp).heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onKembali) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.kembali),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Column(Modifier.weight(1f).padding(start = 4.dp)) {
            Text(
                judul,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subjudul.isNullOrBlank()) {
                Text(
                    subjudul,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

/** Pil putih bergaris dengan titik hijau (outlet / shift terbuka). */
@Composable
internal fun PilStatusVc9(
    teks: String,
    modifier: Modifier = Modifier,
    hijau: Boolean = true,
    panah: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val skema = MaterialTheme.colorScheme
    val titik = if (hijau) LocalWarnaPos.current.sukses else skema.onSurfaceVariant
    Row(
        modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .background(LocalWarnaPos.current.kartu)
            .border(1.dp, skema.outlineVariant, CircleShape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(titik))
        Text(
            teks,
            style = MaterialTheme.typography.labelLarge,
            color = skema.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 150.dp),
        )
        if (panah) {
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = skema.onSurfaceVariant,
            )
        }
    }
}

/** Chip kategori vc9: hitam saat terpilih, putih bergaris saat tidak. */
@Composable
internal fun PilKategoriVc9(
    label: String,
    terpilih: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skema = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(RadiusPos.chip),
        color = if (terpilih) skema.primary else LocalWarnaPos.current.kartu,
        contentColor = if (terpilih) skema.onPrimary else skema.onSurface,
        border = if (terpilih) null else BorderStroke(1.dp, skema.outlineVariant),
        modifier = modifier.heightIn(min = 40.dp),
    ) {
        Box(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

/** Kartu putih radius 16 bergaris tipis. */
@Composable
internal fun KartuVc9(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    konten: @Composable ColumnScope.() -> Unit,
) {
    val bentuk = RoundedCornerShape(RadiusPos.kartu)
    val warna = LocalWarnaPos.current.kartu
    val garis = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    if (onClick != null) {
        Surface(onClick = onClick, shape = bentuk, color = warna, border = garis, modifier = modifier) {
            Column(content = konten)
        }
    } else {
        Surface(shape = bentuk, color = warna, border = garis, modifier = modifier) {
            Column(content = konten)
        }
    }
}

/** Kotak inisial krem (atau hitam) untuk produk/bahan tanpa foto. */
@Composable
internal fun KotakInisialVc9(
    teks: String,
    modifier: Modifier = Modifier,
    ukuran: Dp = 40.dp,
    gelap: Boolean = false,
) {
    val skema = MaterialTheme.colorScheme
    Box(
        modifier.size(ukuran).clip(RoundedCornerShape(10.dp))
            .background(if (gelap) skema.primary else skema.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            teks,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (gelap) skema.onPrimary else skema.onPrimaryContainer,
            maxLines = 1,
        )
    }
}

/** Tombol utama hitam radius 14, tinggi 52 dp. */
@Composable
internal fun TombolHitamVc9(
    teks: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    ikon: ImageVector? = null,
) {
    val skema = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(RadiusPos.tombol),
        colors = ButtonDefaults.buttonColors(
            containerColor = skema.primary,
            contentColor = skema.onPrimary,
            disabledContainerColor = skema.onSurface.copy(alpha = 0.12f),
            disabledContentColor = skema.onSurface.copy(alpha = 0.38f),
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = 52.dp),
    ) {
        if (ikon != null) {
            Icon(ikon, contentDescription = null, modifier = Modifier.size(20.dp))
        }
        Text(
            teks,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = if (ikon != null) 8.dp else 0.dp),
        )
    }
}

/** Label seksi huruf kapital abu (PENJUALAN, LAPORAN, PREFERENSI, ...). */
@Composable
internal fun LabelSeksiVc9(teks: String, modifier: Modifier = Modifier) {
    Text(
        teks.uppercase(),
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
}

/** Tombol kotak 48 dp untuk ikon (QR hitam, urutkan putih). */
@Composable
internal fun TombolKotakVc9(
    ikon: ImageVector,
    deskripsi: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    gelap: Boolean = false,
) {
    val skema = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (gelap) skema.primary else LocalWarnaPos.current.kartu,
        contentColor = if (gelap) skema.onPrimary else skema.onSurface,
        border = if (gelap) null else BorderStroke(1.dp, skema.outlineVariant),
        modifier = modifier.size(48.dp).semantics { contentDescription = deskripsi },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(ikon, contentDescription = null, modifier = Modifier.size(22.dp))
        }
    }
}

/** Badge kuning "Stok habis" dengan ikon peringatan. */
@Composable
internal fun BadgeStokHabisVc9(modifier: Modifier = Modifier) {
    val wp = LocalWarnaPos.current
    Row(
        modifier.clip(RoundedCornerShape(8.dp)).background(wp.peringatanWadah).padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            Icons.Filled.Warning,
            contentDescription = null,
            tint = wp.padaPeringatanWadah,
            modifier = Modifier.size(12.dp),
        )
        Text(
            stringResource(R.string.kasir_stok_habis),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = wp.padaPeringatanWadah,
            maxLines = 1,
        )
    }
}
