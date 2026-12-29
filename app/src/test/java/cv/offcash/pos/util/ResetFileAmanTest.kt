package cv.offcash.pos.util

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ResetFileAmanTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun commitGagalTidakMenghapusKunci() {
        val file = tmp.newFile().apply { writeText("uji") }
        val arsip = tmp.root.resolve("arsip")
        var hapus = false
        assertThrows(IllegalStateException::class.java) {
            resetFileAman(file, arsip, { false }) { hapus = true }
        }
        assertFalse(hapus)
        assertEquals("uji", arsip.readText())
    }

    @Test fun arsipLamaTidakDitimpaDanResetDibatalkan() {
        val file = tmp.newFile().apply { writeText("uji") }
        val arsip = tmp.newFile().apply { writeText("lama") }
        assertThrows(IllegalStateException::class.java) {
            resetFileAman(file, arsip, { errorJikaDipanggil() }) { fail() }
        }
        assertEquals("lama", arsip.readText())
        assertEquals("uji", file.readText())
    }

    @Test fun urutanSalinSimpanHapus() {
        val file = tmp.newFile().apply { writeText("uji") }
        val arsip = tmp.root.resolve("arsip")
        val jejak = mutableListOf<String>()
        resetFileAman(file, arsip, {
            assertEquals("uji", arsip.readText())
            jejak.add("commit")
        }) { jejak.add("hapus") }
        assertEquals(listOf("commit", "hapus"), jejak)
    }

    private fun errorJikaDipanggil(): Boolean { fail(); return false }
}
