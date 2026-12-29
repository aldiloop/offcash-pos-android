package cv.offcash.pos.backup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KonfigurasiDriveTest {
    @Test fun hanyaKlienWebLengkapDiLuarDemo() {
        val contoh = "12345-contoh.apps.googleusercontent.com"
        assertFalse(DriveBackup.tersedia(contoh, demo = true))
        for (salah in listOf("", " ", "placeholder", "https://$contoh", "$contoh.invalid")) {
            assertFalse(DriveBackup.tersedia(salah, demo = false))
        }
        assertTrue(DriveBackup.tersedia(contoh, demo = false))
    }
}
