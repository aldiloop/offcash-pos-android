package cv.offcash.pos.ui.screens.kasir

import cv.offcash.pos.util.PenyanggaHid
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import cv.offcash.pos.data.PaletTema
import cv.offcash.pos.ui.theme.LocalPilihanTema
import cv.offcash.pos.ui.theme.warnaAksen
import cv.offcash.pos.ui.theme.TombolTema
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import cv.offcash.pos.ui.theme.GayaUang
import cv.offcash.pos.ui.theme.LocalWarnaPos
import cv.offcash.pos.ui.screens.BadgeStokHabisVc9
import cv.offcash.pos.ui.screens.ChipPilihan
import cv.offcash.pos.ui.screens.KartuVc9
import cv.offcash.pos.ui.screens.KepalaTokoVc9
import cv.offcash.pos.ui.screens.KotakInisialVc9
import cv.offcash.pos.ui.screens.PilKategoriVc9
import cv.offcash.pos.ui.screens.PilStatusVc9
import cv.offcash.pos.ui.screens.TombolKotakVc9
import cv.offcash.pos.ui.screens.KartuPos
import cv.offcash.pos.ui.screens.KartuPosDefaults
import cv.offcash.pos.ui.adaptif.LocalUkuranLayar
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import cv.offcash.pos.data.Category
import cv.offcash.pos.data.ModeUsaha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.width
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cv.offcash.pos.R
import cv.offcash.pos.data.Product
import cv.offcash.pos.ui.screens.auth.teksPesan
import cv.offcash.pos.ui.viewmodel.CartViewModel
import cv.offcash.pos.ui.viewmodel.KatalogViewModel
import cv.offcash.pos.util.RupiahFormatter

/**
 * Katalog kasir mode Ritel (T6, R5, R4-AC2): kotak cari, chip kategori, grid produk adaptif,
 * tombol scan, dan bilah keranjang di bawah. Mengetuk produk menambah 1 unit (R5-AC5).
 * Desain fresh (design-fresh-stitch/kasir.html): header 56 dp ikon + nama outlet dengan pill
 * shift di kanan, baris aksi pill (Scan utama, Ditahan & Riwayat outline), Favorit 3 kolom
 * sama tinggi, kartu produk tanpa foto, bilah keranjang putih menetap.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KatalogKasir(
    onKeranjang: () -> Unit,
    onScan: () -> Unit,
    onDitahan: () -> Unit,
    onRiwayat: () -> Unit,
    /** false di split-pane tablet: keranjang sudah selalu terlihat di panel kanan (R50-AC3). */
    tampilBilahKeranjang: Boolean = true,
    modifier: Modifier = Modifier,
    tambahDariKode: ((String) -> Unit)? = null,
    katalog: KatalogViewModel = viewModel(factory = KatalogViewModel.Factory),
    cart: CartViewModel = viewModel(factory = CartViewModel.Factory),
) {
    val peran by cart.peran.collectAsStateWithLifecycle()
    val kata by katalog.kata.collectAsStateWithLifecycle()
    val kategori by katalog.kategori.collectAsStateWithLifecycle()
    val terpilih by katalog.kategoriTerpilih.collectAsStateWithLifecycle()
    val produk by katalog.produk.collectAsStateWithLifecycle()
    val b1g1 by katalog.produkB1g1.collectAsStateWithLifecycle()
    val keranjang by cart.keranjang.collectAsStateWithLifecycle()
    val item by cart.item.collectAsStateWithLifecycle()
    val pesan by cart.pesan.collectAsStateWithLifecycle()
    val favorit by katalog.favorit.collectAsStateWithLifecycle()
    val ditahan by cart.ditahan.collectAsStateWithLifecycle()
    val mode by katalog.mode.collectAsStateWithLifecycle()
    val namaOutlet by katalog.namaOutlet.collectAsStateWithLifecycle()
    val shiftTerbuka by katalog.shiftTerbuka.collectAsStateWithLifecycle()
    // Jumlah tiap produk di keranjang, untuk lencana di kartu (hanya tampilan).
    val qtyDiKeranjang = remember(item) { item.groupBy { it.productId }.mapValues { (_, v) -> v.sumOf { it.qty } } }
    val bermodifier by cart.produkBermodifier.collectAsStateWithLifecycle()
    var sheetModifier by remember { mutableStateOf<Product?>(null) }
    // Barcode gun HID (R48-AC4): root fokus agar ketikan pemindai tertangkap walau kolom cari tidak aktif.
    val fokusRoot = remember { FocusRequester() }
    val hid = remember { PenyanggaHid() }
    LaunchedEffect(Unit) { runCatching { fokusRoot.requestFocus() } }
    // Mode F&B: produk bermodifier membuka bottom sheet; mode lain langsung tambah (R48-AC1).
    val ketukProduk: (Product) -> Unit = { p ->
        if (mode == ModeUsaha.FNB && p.id in bermodifier) sheetModifier = p else cart.tambah(p)
    }
    var dialogItemCepat by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier.fillMaxSize()
            .focusRequester(fokusRoot)
            .focusable()
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val waktu = e.nativeKeyEvent.eventTime
                if (e.key == Key.Enter || e.key == Key.NumPadEnter) {
                    val kode = hid.enter(waktu) ?: return@onPreviewKeyEvent false
                    // Pemindai mungkin mengetik ke kolom cari: buang kodenya dari kolom itu.
                    if (kata.endsWith(kode)) katalog.ubahKata(kata.removeSuffix(kode))
                    if (sheetModifier == null) cart.tambahBarcodeHid(kode) { sheetModifier = it }
                    true
                } else {
                    val c = e.nativeKeyEvent.unicodeChar
                    if (c > 0) hid.karakter(c.toChar(), waktu)
                    false
                }
            },
    ) {
        KasirIsi(
            namaOutlet = namaOutlet ?: stringResource(R.string.app_name),
            shiftTerbuka = shiftTerbuka,
            kata = kata,
            ubahKata = katalog::ubahKata,
            kategori = kategori,
            kategoriTerpilih = terpilih,
            pilihKategori = katalog::pilihKategori,
            favorit = favorit,
            produk = produk,
            b1g1 = b1g1,
            qtyDiKeranjang = qtyDiKeranjang,
            ditahanJumlah = ditahan.size,
            deskripsiDitahan = if (ditahan.isEmpty()) stringResource(R.string.ditahan_judul)
            else stringResource(R.string.kasir_ditahan_desc, ditahan.size),
            jumlahItem = item.sumOf { it.qty },
            total = keranjang?.total ?: 0,
            tampilBilahKeranjang = tampilBilahKeranjang,
            pesanTeks = pesan?.let { teksPesan(it) },
            pesanGalat = pesan?.galat == true,
            onPesanTutup = cart::pesanDitampilkan,
            onScan = onScan,
            onDitahan = onDitahan,
            onRiwayat = onRiwayat,
            onKeranjang = onKeranjang,
            onItemCepat = { dialogItemCepat = true },
            onTambah = ketukProduk,
            tambahBesarAktif = { p -> mode == ModeUsaha.RETAIL && p.isiSatuanBesar > 1 },
            onTambahBesar = { p -> cart.tambah(p, satuanBesar = true) },
            modeUsaha = mode,
            onBaru = if (tambahDariKode != null && cv.offcash.pos.data.RoleGuard.boleh(peran,
                    cv.offcash.pos.data.Permission.KELOLA_INVENTORI)) {
                { kode -> cart.cekBarcode(kode, tambahDariKode) }
            } else null,
        )
    }

    sheetModifier?.let { p ->
        SheetModifier(
            p = p,
            muat = { cart.modifierProduk(p.id) },
            onTambah = { hasil, qty -> cart.tambahDenganModifier(p, hasil, qty); sheetModifier = null },
            onTutup = { sheetModifier = null },
        )
    }

    if (dialogItemCepat) {
        DialogItemCepat(
            onSimpan = { nama, harga, qty -> cart.tambahItemCepat(nama, harga, qty); dialogItemCepat = false },
            onBatal = { dialogItemCepat = false },
        )
    }
}

/** Isi layar kasir tanpa ViewModel: dipakai [KatalogKasir] dan test render Roborazzi. */
@Composable
internal fun KasirIsi(
    namaOutlet: String,
    shiftTerbuka: Boolean,
    kata: String,
    ubahKata: (String) -> Unit,
    kategori: List<Category>,
    kategoriTerpilih: String?,
    pilihKategori: (String?) -> Unit,
    favorit: List<Product>,
    produk: List<Product>,
    b1g1: Set<String>,
    qtyDiKeranjang: Map<String, Int>,
    ditahanJumlah: Int,
    deskripsiDitahan: String,
    jumlahItem: Int,
    total: Long,
    tampilBilahKeranjang: Boolean,
    pesanTeks: String?,
    pesanGalat: Boolean,
    onPesanTutup: () -> Unit,
    onScan: () -> Unit,
    onDitahan: () -> Unit,
    onRiwayat: () -> Unit,
    onKeranjang: () -> Unit,
    onItemCepat: () -> Unit,
    onTambah: (Product) -> Unit,
    tambahBesarAktif: (Product) -> Boolean,
    onTambahBesar: (Product) -> Unit,
    modifier: Modifier = Modifier,
    modeUsaha: ModeUsaha = ModeUsaha.RETAIL,
    onBaru: ((String) -> Unit)? = null,
) {
    var urutan by rememberSaveable { mutableStateOf(0) }
    var menuUrut by remember { mutableStateOf(false) }
    var hanyaFavorit by rememberSaveable { mutableStateOf(false) }
    val produkTampil = remember(produk, favorit, urutan, hanyaFavorit) {
        val daftar = if (hanyaFavorit) produk.filter { p -> favorit.any { it.id == p.id } } else produk
        when (urutan) {
            1 -> daftar.sortedBy { it.nama.lowercase() }
            2 -> daftar.sortedBy { it.hargaJual }
            3 -> daftar.sortedByDescending { it.hargaJual }
            else -> daftar
        }
    }

    Column(modifier.fillMaxSize()) {
        // Kepala vc9: kotak toko hitam + nama outlet + subjudul, pil shift di kanan.
        val tema = LocalPilihanTema.current
        if (tema.palet == PaletTema.ASLI) {
            KepalaTokoVc9(
                judul = namaOutlet,
                subjudul = stringResource(R.string.kasir_subjudul),
                trailing = { ChipShift(shiftTerbuka); TombolTema(ikonSaja = true) },
            )
        } else {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                    .background(Brush.horizontalGradient(listOf(warnaAksen(tema.utama, false), warnaAksen(tema.pendukung, false))))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(namaOutlet, color = Color.White, style = MaterialTheme.typography.titleLarge,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.kasir_subjudul), color = Color.White,
                        style = MaterialTheme.typography.bodySmall)
                }
                ChipShift(shiftTerbuka)
                TombolTema(ikonSaja = true, tint = Color.White)
            }
        }

        // Baris cari: kolom putih + tombol QR hitam + tombol urutkan putih.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = kata,
                onValueChange = ubahKata,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = LocalWarnaPos.current.kartu,
                    unfocusedContainerColor = LocalWarnaPos.current.kartu,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (kata.isNotEmpty()) {
                            IconButton(onClick = { ubahKata("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.kasir_hapus_cari))
                            }
                        }
                        val deskripsiScan = stringResource(R.string.scan_judul)
                        IconButton(onClick = onScan, modifier = Modifier.semantics { contentDescription = deskripsiScan }) {
                            val tinta = MaterialTheme.colorScheme.primary
                            Canvas(Modifier.size(24.dp)) {
                                val x = size.width
                                val y = size.height
                                listOf(.16f, .28f, .43f, .53f, .69f, .84f).forEachIndexed { i, posisi ->
                                    drawLine(tinta, Offset(x * posisi, y * .18f), Offset(x * posisi, y * .82f),
                                        strokeWidth = if (i % 3 == 1) x * .075f else x * .04f)
                                }
                            }
                        }
                    }
                },
                placeholder = {
                    Text(
                        stringResource(R.string.kasir_cari_ringkas),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            )
            Box {
                TombolKotakVc9(
                    ikon = Icons.Filled.Tune,
                    deskripsi = stringResource(R.string.kasir_filter),
                    onClick = { menuUrut = true },
                )
                DropdownMenu(expanded = menuUrut, onDismissRequest = { menuUrut = false }) {
                    listOf(
                        R.string.kasir_urut_bawaan to 0,
                        R.string.kasir_urut_nama to 1,
                        R.string.kasir_urut_termurah to 2,
                        R.string.kasir_urut_termahal to 3,
                    ).forEach { (teks, nilai) ->
                        DropdownMenuItem(
                            text = { Text(stringResource(teks)) },
                            onClick = { urutan = nilai; menuUrut = false },
                        )
                    }
                }
            }
        }

        // Baris aksi putih bergaris: Item Cepat, Ditahan, Riwayat.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TombolPill(
                ikon = Icons.Filled.Add,
                label = stringResource(R.string.item_cepat_chip),
                deskripsi = stringResource(R.string.item_cepat_judul),
                onClick = onItemCepat,
                modifier = Modifier.weight(1f),
            )
            TombolPill(
                ikon = Icons.Filled.Pause,
                label = stringResource(R.string.kasir_aksi_ditahan),
                deskripsi = deskripsiDitahan,
                onClick = onDitahan,
                lencana = ditahanJumlah,
                modifier = Modifier.weight(1f),
            )
            TombolPill(
                ikon = Icons.Filled.History,
                label = stringResource(R.string.kasir_aksi_riwayat),
                deskripsi = stringResource(R.string.riwayat_judul),
                onClick = onRiwayat,
                modifier = Modifier.weight(1f),
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "semua") {
                PilKategoriVc9(
                    label = stringResource(R.string.kasir_kategori_semua),
                    terpilih = kategoriTerpilih == null && !hanyaFavorit,
                    onClick = { hanyaFavorit = false; pilihKategori(null) },
                )
            }
            if (favorit.isNotEmpty() || hanyaFavorit) item(key = "favorit") {
                PilKategoriVc9(
                    label = stringResource(R.string.kasir_favorit),
                    terpilih = hanyaFavorit,
                    onClick = { hanyaFavorit = true; pilihKategori(null) },
                )
            }
            items(kategori, key = { it.id }) { k ->
                PilKategoriVc9(
                    label = k.nama,
                    terpilih = kategoriTerpilih == k.id && !hanyaFavorit,
                    onClick = { hanyaFavorit = false; pilihKategori(k.id) },
                )
            }
        }

        pesanTeks?.let {
            Text(
                it,
                color = if (pesanGalat) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).clickable(onClick = onPesanTutup),
            )
        }

        Box(Modifier.weight(1f)) {
            if (produkTampil.isEmpty()) {
                KeadaanKosongKasir(kata, onBaru, onHapusCari = { hanyaFavorit = false; pilihKategori(null); ubahKata("") })
            } else {
                Column(Modifier.fillMaxSize()) {
                    Text(
                        stringResource(R.string.kasir_semua_produk),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp),
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(if (modeUsaha == ModeUsaha.FNB) 148.dp else 138.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(produkTampil, key = { it.id }) { p ->
                            KartuProduk(
                                p,
                                b1g1 = p.id in b1g1,
                                qtyDiKeranjang = qtyDiKeranjang[p.id] ?: 0,
                                onTambah = { onTambah(p) },
                                // Satuan besar (dus) hanya mode Ritel (R47-AC2).
                                tampilTambahBesar = tambahBesarAktif(p),
                                onTambahBesar = { onTambahBesar(p) },
                                tampilFoto = modeUsaha == ModeUsaha.FNB,
                            )
                        }
                    }
                }
            }
        }

        if (jumlahItem > 0 && tampilBilahKeranjang) {
            BilahKeranjang(jumlahItem, total, onKeranjang)
        }
    }
}

/** Keadaan kosong kasir (design kasir-pencarian-kosong.png): ikon + pesan + aksi hapus cari. */
@Composable
private fun KeadaanKosongKasir(kata: String, onBaru: ((String) -> Unit)?, onHapusCari: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Filled.Search,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            stringResource(if (kata.isBlank()) R.string.beranda_produk_kosong else R.string.kasir_cari_kosong),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 12.dp),
        )
        if (kata.isNotBlank()) {
            if (onBaru != null && kata.trim().length <= 64 && cv.offcash.pos.util.DekoderBarcode.barcodeValid(kata)) {
                androidx.compose.material3.Button(onClick = { onBaru(kata.trim()) }) { Text(androidx.compose.ui.res.stringResource(cv.offcash.pos.R.string.barcode_baru_aksi)) }
            }
            OutlinedButton(onClick = onHapusCari, shape = CircleShape, modifier = Modifier.heightIn(min = 44.dp)) {
                Text(stringResource(R.string.kasir_hapus_cari))
            }
        }
    }
}

@Composable
private fun KartuProduk(
    p: Product,
    b1g1: Boolean,
    qtyDiKeranjang: Int,
    onTambah: () -> Unit,
    tampilTambahBesar: Boolean = false,
    onTambahBesar: () -> Unit = {},
    tampilFoto: Boolean = false,
) {
    // R5-AC4: stok 0 (lacakStok) tampil dengan badge "Stok habis"; tetap dapat diketuk agar
    // pesan sisa stok (R7-AC4) atau "Izinkan stok minus" berlaku.
    val habis = p.lacakStok && p.stok <= 0
    val deskripsi = stringResource(R.string.kasir_tambah_produk, p.nama)
    val skema = MaterialTheme.colorScheme
    val wp = LocalWarnaPos.current
    KartuVc9(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onTambah)
            .semantics { contentDescription = deskripsi },
    ) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            if (tampilFoto) {
                Box(Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(10.dp))
                    .background(skema.primaryContainer), contentAlignment = Alignment.Center) {
                    Text(inisialProduk(p.nama), style = MaterialTheme.typography.titleLarge, color = skema.onPrimaryContainer)
                    FotoProduk(p.fotoPath, Modifier.fillMaxSize())
                }
                Spacer(Modifier.height(6.dp))
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    p.nama,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (b1g1) {
                    Text(
                        stringResource(R.string.kasir_badge_b1g1),
                        style = MaterialTheme.typography.labelSmall,
                        color = skema.onSecondary,
                        modifier = Modifier
                            .clip(CircleShape).background(skema.secondary)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                if (qtyDiKeranjang > 0) {
                    val tulisanQty = stringResource(R.string.kasir_qty_di_keranjang, qtyDiKeranjang)
                    Box(
                        Modifier
                            .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                            .clip(CircleShape).background(skema.primary)
                            .semantics { contentDescription = tulisanQty },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(qtyDiKeranjang.toString(), style = MaterialTheme.typography.labelSmall, color = skema.onPrimary)
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                RupiahFormatter.format(p.hargaJual),
                style = GayaUang.nominal.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                color = skema.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    when {
                        habis -> BadgeStokHabisVc9()
                        p.lacakStok -> Text(
                            stringResource(R.string.beranda_stok, p.stok),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (stokPerluPerhatian(p.lacakStok, p.stok, p.stokMinimum)) wp.peringatan else skema.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    if (tampilTambahBesar) {
                        Text(
                            stringResource(R.string.kasir_tambah_besar, p.satuanBesar ?: "", p.isiSatuanBesar),
                            style = MaterialTheme.typography.labelMedium,
                            color = skema.primary,
                            modifier = Modifier.clickable(role = Role.Button, onClick = onTambahBesar).heightIn(min = 48.dp).padding(vertical = 8.dp),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = skema.primary,
                    contentColor = skema.onPrimary,
                    modifier = Modifier.size(28.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

/** Teks stok merah: habis, atau di bawah/sama dengan stok minimum (hanya bila stok dilacak). */
internal fun stokPerluPerhatian(lacakStok: Boolean, stok: Int, stokMinimum: Int): Boolean =
    lacakStok && (stok <= 0 || (stokMinimum > 0 && stok <= stokMinimum))

/** Dua huruf awal nama produk, untuk kotak gambar tanpa foto. */
internal fun inisialProduk(nama: String): String {
    val kata = nama.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when (kata.size) {
        0 -> "?"
        1 -> kata[0].take(2)
        else -> "" + kata[0].first() + kata[1].first()
    }.uppercase()
}

/** Pill aksi kasir 48 dp: putih bergaris (atau hitam bila utama), lencana opsional. */
@Composable
private fun TombolPill(
    ikon: ImageVector,
    label: String,
    deskripsi: String,
    onClick: () -> Unit,
    utama: Boolean = false,
    lencana: Int = 0,
    modifier: Modifier = Modifier,
) {
    val skema = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (utama) skema.primary else LocalWarnaPos.current.kartu,
        contentColor = if (utama) skema.onPrimary else skema.onSurface,
        border = if (utama) null else androidx.compose.foundation.BorderStroke(1.dp, skema.outlineVariant),
        modifier = modifier.heightIn(min = 48.dp).semantics { contentDescription = deskripsi },
    ) {
        Row(
            Modifier.padding(horizontal = 6.dp).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(ikon, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 4.dp),
            )
            if (lencana > 0) {
                Box(
                    Modifier
                        .padding(start = 4.dp)
                        .clip(CircleShape)
                        .background(if (utama) skema.onPrimary else skema.primary)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                ) {
                    Text(
                        lencana.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (utama) skema.primary else skema.onPrimary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Chip status shift kasir yang login (hanya info; tidak memblokir transaksi). */
@Composable
private fun ChipShift(terbuka: Boolean) {
    PilStatusVc9(
        teks = stringResource(if (terbuka) R.string.kasir_shift_terbuka else R.string.kasir_shift_belum),
        hijau = terbuka,
    )
}

/** Bilah keranjang vc9: kartu hitam melayang, total + jumlah item di kiri, "Bayar >" di kanan. */
@Composable
private fun BilahKeranjang(jumlah: Int, total: Long, onKeranjang: () -> Unit) {
    val skema = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Surface(
            onClick = onKeranjang,
            shape = RoundedCornerShape(20.dp),
            color = skema.primary,
            contentColor = skema.onPrimary,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier.padding(horizontal = 18.dp, vertical = 8.dp).heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        RupiahFormatter.format(total),
                        style = GayaUang.nominal.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        color = skema.onPrimary,
                        maxLines = 1,
                    )
                    Text(
                        stringResource(R.string.kasir_item_di_keranjang, jumlah),
                        style = MaterialTheme.typography.bodySmall,
                        color = skema.onPrimary.copy(alpha = 0.78f),
                        maxLines = 1,
                    )
                }
                Text(
                    stringResource(R.string.keranjang_judul),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = skema.onPrimary,
                    maxLines = 1,
                )
                Icon(
                    Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = skema.onPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/** Kartu warna peringatan kecil, dipakai beberapa layar kasir. */
@Composable
internal fun KartuInfo(teks: String, galat: Boolean = false, modifier: Modifier = Modifier) {
    KartuPos(
        colors = CardDefaults.cardColors(
            containerColor = if (galat) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(teks, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * Kartu baris Favorit vc9: badge inisial krem, nama 2 baris, harga di bawah; ketuk = tambah 1.
 */
@Composable
private fun KartuFavorit(p: Product, modifier: Modifier = Modifier, onTambah: () -> Unit) {
    KartuVc9(modifier = modifier.height(132.dp), onClick = onTambah) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            KotakInisialVc9(inisialProduk(p.nama), ukuran = 30.dp)
            Spacer(Modifier.height(8.dp))
            Text(
                p.nama,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp,
            )
            Spacer(Modifier.weight(1f))
            val harga = RupiahFormatter.format(p.hargaJual)
            Text(
                harga,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (harga.length > 10) 12.sp else 14.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
