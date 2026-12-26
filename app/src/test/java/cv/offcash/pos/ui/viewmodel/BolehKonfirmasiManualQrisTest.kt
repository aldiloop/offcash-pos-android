package cv.offcash.pos.ui.viewmodel

import cv.offcash.pos.payment.StatusGateway
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A2: tombol konfirmasi manual di layar QRIS hanya untuk QR statis / Mode Demo yang tampil. */
class BolehKonfirmasiManualQrisTest {

    @Test
    fun gagalBuatQrGatewayTidakBolehManual() {
        assertFalse(bolehKonfirmasiManualQris(SumberQris.GATEWAY, gagalBuat = true, adaQr = false, status = StatusGateway.FAILED))
        // Walau status entah bagaimana masih PENDING, gagalBuat tetap menutup jalur manual.
        assertFalse(bolehKonfirmasiManualQris(SumberQris.GATEWAY, gagalBuat = true, adaQr = false, status = StatusGateway.PENDING))
        assertFalse(bolehKonfirmasiManualQris(null, gagalBuat = true, adaQr = false, status = StatusGateway.FAILED))
    }

    @Test
    fun qrGatewayYangTampilTidakBolehManual() {
        assertFalse(bolehKonfirmasiManualQris(SumberQris.GATEWAY, gagalBuat = false, adaQr = true, status = StatusGateway.PENDING))
    }

    @Test
    fun qrDemoDanStatisYangTampilBolehManual() {
        assertTrue(bolehKonfirmasiManualQris(SumberQris.DEMO, gagalBuat = false, adaQr = true, status = StatusGateway.PENDING, modeDemo = true))
        assertTrue(bolehKonfirmasiManualQris(SumberQris.STATIS, gagalBuat = false, adaQr = true, status = StatusGateway.PENDING))
    }

    @Test
    fun prodTidakBolehKonfirmasiDemoWalaupunQrTampil() {
        assertFalse(bolehKonfirmasiManualQris(SumberQris.DEMO, gagalBuat = false, adaQr = true, status = StatusGateway.PENDING, modeDemo = false))
        assertTrue(bolehKonfirmasiManualQris(SumberQris.STATIS, gagalBuat = false, adaQr = true, status = StatusGateway.PENDING, modeDemo = false))
    }

    @Test
    fun belumAdaQrTidakBolehManual() {
        assertFalse(bolehKonfirmasiManualQris(null, gagalBuat = false, adaQr = false, status = StatusGateway.PENDING))
        assertFalse(bolehKonfirmasiManualQris(SumberQris.DEMO, gagalBuat = false, adaQr = false, status = StatusGateway.PENDING))
    }

    @Test
    fun qrKedaluwarsaTidakBolehManual() {
        assertFalse(bolehKonfirmasiManualQris(SumberQris.STATIS, gagalBuat = false, adaQr = true, status = StatusGateway.EXPIRED))
    }
}
