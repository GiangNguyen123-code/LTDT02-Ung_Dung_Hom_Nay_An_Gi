package vn.homnayangi.app.network

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.homnayangi.app.repository.BoLocQuanGan
import java.io.File
import java.io.IOException

class ThuNguonQuanGanTest {
    @Test fun tiepTucKhiNguonRongLoiHttpHoacLoiJson() = runBlocking {
        val ketQua = NguonQuanMo.docTuCacNguon(listOf("rong", "loi", "sai", "duoc")) { nguon ->
            when (nguon) {
                "rong" -> """{"elements":[]}"""
                "loi" -> throw IOException("HTTP 504")
                "sai" -> "<html>Lỗi máy chủ</html>"
                else -> """{"elements":[{"type":"node","id":1,"lat":16,"lon":108,"tags":{"name":"Quán phở"}}]}"""
            }
        }
        assertEquals("Quán phở", ketQua.single().ten)
    }

    @Test fun docQuanDuPhongTaiDaNangVaKhongHienQuanNgoaiVung() {
        val duLieu = File("src/main/assets/quan_da_nang_osm.json").readText()
        val cacQuan = NguonQuanMo.docJson(duLieu)
        val ketQua = BoLocQuanGan.loc(cacQuan, 16.0678, 108.2208, "Phở bò tái")
        assertTrue(cacQuan.size > 500)
        assertTrue(ketQua.cacQuan.size in 1..3)
        assertTrue(ketQua.cacQuan.all { it.met <= 5_000 })
        assertTrue(BoLocQuanGan.loc(cacQuan, 21.0278, 105.8342, "").cacQuan.isEmpty())
    }

    @Test fun timGanDungBangTenRutGonHoacLoaiMon() {
        val cacQuan = NguonQuanMo.docJson("""{"elements":[
          {"type":"node","id":1,"lat":16.001,"lon":108,"tags":{"name":"Quán cơm"}},
          {"type":"node","id":2,"lat":16.002,"lon":108,"tags":{"name":"Quán B","cuisine":"pho_bo"}}
        ]}""")
        val ketQua = BoLocQuanGan.loc(cacQuan, 16.0, 108.0, "Phở bò tái")
        assertEquals("Quán B", ketQua.cacQuan.single().quan.ten)
        assertTrue(!ketQua.khopTuKhoa)
    }
}
