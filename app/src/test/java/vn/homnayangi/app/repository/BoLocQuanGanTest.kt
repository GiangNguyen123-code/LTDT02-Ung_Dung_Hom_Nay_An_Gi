package vn.homnayangi.app.repository

import org.junit.Assert.*
import org.junit.Test
import vn.homnayangi.app.model.DiaDiemQuan

class BoLocQuanGanTest {
    @Test fun chiLayBaQuanGanNhatTrongNamKm() {
        val cacQuan = listOf(DiaDiemQuan("xa", "Quán xa", .06, 0.0),
            DiaDiemQuan("ba", "Quán ba", .03, 0.0), DiaDiemQuan("mot", "Quán một", .01, 0.0),
            DiaDiemQuan("bon", "Quán bốn", .04, 0.0), DiaDiemQuan("hai", "Quán hai", .02, 0.0))
        val ketQua = BoLocQuanGan.loc(cacQuan, 0.0, 0.0, "")
        assertEquals(listOf("mot", "hai", "ba"), ketQua.cacQuan.map { it.quan.id })
        assertTrue(ketQua.cacQuan.all { it.met <= 5_000 })
    }
    @Test fun khongChenQuanNgoaiNamKmDeDuBaQuan() {
        val ketQua = BoLocQuanGan.loc(listOf(DiaDiemQuan("trong", "Trong", .0449, 0.0),
            DiaDiemQuan("ngoai", "Ngoài", .0451, 0.0)), 0.0, 0.0, "")
        assertEquals(listOf("trong"), ketQua.cacQuan.map { it.quan.id })
    }
    @Test fun tuKhoaHoTroTiengVietKhongDau() {
        val cacQuan = listOf(DiaDiemQuan("pho", "Phở Bò Hà Nội", .02, 0.0),
            DiaDiemQuan("bun", "Bún chả", .01, 0.0))
        val ketQua = BoLocQuanGan.loc(cacQuan, 0.0, 0.0, "pho bo")
        assertTrue(ketQua.khopTuKhoa)
        assertEquals("pho", ketQua.cacQuan.single().quan.id)
    }
    @Test fun khongKhopTenMonThiTraQuanGanVaDanhDauRo() {
        val ketQua = BoLocQuanGan.loc(listOf(DiaDiemQuan("quan", "Quán thật", .01, 0.0)), 0.0, 0.0, "Món chưa có")
        assertFalse(ketQua.khopTuKhoa)
        assertEquals("quan", ketQua.cacQuan.single().quan.id)
    }
    @Test fun boToaDoSaiVaDiaDiemTrung() {
        val ketQua = BoLocQuanGan.loc(listOf(DiaDiemQuan("quan", "Quán", 0.0, 0.0),
            DiaDiemQuan("quan", "Trùng", 0.0, 0.0), DiaDiemQuan("sai", "Sai", Double.NaN, 0.0),
            DiaDiemQuan("sai2", "Sai", 91.0, 0.0)), 0.0, 0.0, "")
        assertEquals(1, ketQua.cacQuan.size)
        assertEquals(0.0, ketQua.cacQuan.single().met, .001)
    }
    @Test fun nguonKhongCoQuanThiTraDanhSachRong() {
        assertTrue(BoLocQuanGan.loc(emptyList(), 16.0, 108.0, "").cacQuan.isEmpty())
    }
}
