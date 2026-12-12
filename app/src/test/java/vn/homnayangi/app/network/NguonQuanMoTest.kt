package vn.homnayangi.app.network

import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class NguonQuanMoTest {
    @Test fun docNodeVaTamWayGiuTenDiaChiGioMo() {
        val ketQua = NguonQuanMo.docJson("""{"elements":[
            {"type":"node","id":1,"lat":16.1,"lon":108.1,"tags":{"name":"Phở A","addr:housenumber":"12","addr:street":"Lê Duẩn","opening_hours":"06:00-20:00"}},
            {"type":"way","id":2,"center":{"lat":16.2,"lon":108.2},"tags":{"name":"Bún B"}},
            {"type":"node","id":3,"lat":16.1,"lon":108.1,"tags":{}},
            {"type":"way","id":4,"tags":{"name":"Thiếu tọa độ"}}
        ]}""")
        assertEquals(2, ketQua.size)
        assertEquals("Phở A", ketQua[0].ten)
        assertEquals("12 Lê Duẩn", ketQua[0].diaChi)
        assertEquals("06:00-20:00", ketQua[0].gioMo)
        assertEquals("osm:way:2", ketQua[1].id)
        assertEquals(16.2, ketQua[1].viDo, .00001)
    }
    @Test(expected = IOException::class) fun nguonQuaTaiKhongDuocBaoLaKhongCoQuan() {
        NguonQuanMo.docJson("""{"remark":"runtime error: timeout","elements":[]}""")
    }
}
