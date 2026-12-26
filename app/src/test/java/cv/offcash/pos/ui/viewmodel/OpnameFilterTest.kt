package cv.offcash.pos.ui.viewmodel
import cv.offcash.pos.data.Product
import org.junit.Assert.*
import org.junit.Test

class OpnameFilterTest {
 @Test fun ringkasanTermasukPerubahanYangTidakTampakPadaPencarian() {
    fun p(id:String,nama:String)=Product(id=id,outletId="out",categoryId="cat",nama=nama,hargaJual=1000,stok=10,lacakStok=true,createdAt=1L,updatedAt=1L)
    val all=listOf(p("a","Kopi"),p("b","Teh"))
    val isian=mapOf("a" to IsianOpname(7), "b" to IsianOpname(12,AlasanOpname.SALAH_CATAT))
    assertEquals(1,perubahanOpname(all.filter{it.nama=="Teh"},isian).size)
    val semua=perubahanOpname(all,isian)
    assertEquals(2,semua.size)
    assertTrue(semua.any{it.second.alasan==null})
 }
}
