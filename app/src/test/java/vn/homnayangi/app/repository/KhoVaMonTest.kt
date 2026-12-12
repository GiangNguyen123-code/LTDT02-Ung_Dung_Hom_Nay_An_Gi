package vn.homnayangi.app.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.homnayangi.app.data.NguonLuuDuLieu
import vn.homnayangi.app.model.DanhGia
import vn.homnayangi.app.model.DuLieuUngDung
import vn.homnayangi.app.model.MonAn
import vn.homnayangi.app.model.MonNhap
import vn.homnayangi.app.model.TaiKhoan
import vn.homnayangi.app.model.ThongTinMau
import vn.homnayangi.app.model.TrangThaiDanhGia
import vn.homnayangi.app.model.TrangThaiMon
import vn.homnayangi.app.model.TuyChon

class KhoVaMonTest {
    private class BoNhoGia(val duLieu: DuLieuUngDung) : NguonLuuDuLieu {
        var hanQuanTriLuu = 0L
        override fun docDuLieu() = duLieu
        override fun luuDuLieu(duLieu: DuLieuUngDung) = Unit
        override fun docHanQuanTri() = hanQuanTriLuu
        override fun luuHanQuanTri(thoiDiem: Long) { hanQuanTriLuu = thoiDiem }
    }

    private fun khoMau(): Pair<KhoUngDung, BoNhoGia> {
        val boNho = BoNhoGia(
            DuLieuUngDung(
                idTaiKhoanDangDung = "user_a",
                cacTaiKhoan = mutableListOf(
                    TaiKhoan("user_a", "Người A", "a@test.vn", 0, khauVi = setOf("Món nước", "Cơm & mì")),
                    TaiKhoan("user_b", "Người B", "b@test.vn", 0)
                ),
                cacLoai = mutableListOf("Món nước", "Cơm & mì"),
                cacNhan = mutableListOf("Món nóng", "Ăn nhanh"),
                cacMon = mutableListOf(
                    MonAn(id = "cong_khai", ten = "Phở bò", loaiMon = "Món nước", gia = 40_000, cacNhan = setOf("Món nóng"), trangThai = TrangThaiMon.DANG_HIEN),
                    MonAn(id = "rieng_a", ten = "Món riêng A", loaiMon = "Món nước", gia = 35_000, chuSoHuu = "user_a", trangThai = TrangThaiMon.RIENG_TU),
                    MonAn(id = "rieng_b", ten = "Món riêng B", loaiMon = "Món nước", gia = 45_000, chuSoHuu = "user_b", trangThai = TrangThaiMon.RIENG_TU),
                    MonAn(id = "mon_cay", ten = "Mì cay", loaiMon = "Món nước", gia = 50_000, chatGayDiUng = setOf("Món cay", "Hải sản"))
                ),
                danhGia = mutableListOf(
                    DanhGia("dg1", "cong_khai", "user_b", "Người B", 5, "Rất ngon", TrangThaiDanhGia.DA_DANG),
                    DanhGia("dg2", "cong_khai", "user_a", "Người A", 2, "Hơi mặn", TrangThaiDanhGia.BI_BAO_CAO)
                ),
                phienBanDuLieu = 2
            )
        )
        return KhoUngDung(boNho) to boNho
    }

    @Test
    fun xoaMonRiengChiChoPhepChuSoHuuVaMonRiengTu() {
        val (kho, _) = khoMau()
        assertFalse(kho.xoaMonRieng("cong_khai"))
        assertFalse(kho.xoaMonRieng("rieng_b"))
        assertTrue(kho.xoaMonRieng("rieng_a"))
        assertNull(kho.timMon("rieng_a"))
        assertNotNull(kho.timMon("cong_khai"))
        assertNotNull(kho.timMon("rieng_b"))

        kho.dangXuat()
        assertFalse(kho.xoaMonRieng("rieng_b"))
    }

    @Test
    fun doiTenLoaiVaNhanKhongCrashKhiKhongTonTai() {
        val (kho, _) = khoMau()
        kho.doiTenLoai("Khong ton tai", "Moi")
        kho.doiTenNhan("Khong ton tai", "Moi")
        assertEquals(listOf("Món nước", "Cơm & mì"), kho.duLieu.cacLoai)
        assertEquals(listOf("Món nóng", "Ăn nhanh"), kho.duLieu.cacNhan)
    }

    @Test
    fun xoaLoaiVaNhanChiHoatDongKhiCoQuyenQuanTriVaHopLe() {
        val (kho, _) = khoMau()
        kho.thoatQuanTri()
        assertNotNull(kho.xoaLoai("Cơm & mì"))
        assertFalse(kho.xoaNhan("Món nóng"))

        assertTrue(kho.dangNhapQuanTri(ThongTinMau.EMAIL_QUAN_TRI, ThongTinMau.MAT_KHAU_QUAN_TRI, ghiNho = false))
        // Không xóa được danh mục đang có món
        assertNotNull(kho.xoaLoai("Món nước"))
        // Xóa được danh mục trống và gỡ khỏi khẩu vị
        assertNull(kho.xoaLoai("Cơm & mì"))
        assertEquals(listOf("Món nước"), kho.duLieu.cacLoai)
        assertEquals(setOf("Món nước"), kho.duLieu.cacTaiKhoan.first().khauVi)
        // Không xóa được danh mục cuối cùng
        assertNotNull(kho.xoaLoai("Món nước"))

        // Xóa nhãn và gỡ khỏi món ăn
        assertTrue(kho.xoaNhan("Món nóng"))
        assertFalse("Món nóng" in kho.duLieu.cacNhan)
        assertTrue(kho.timMon("cong_khai")!!.cacNhan.isEmpty())
        kho.thoatQuanTri()
    }

    @Test
    fun quanTriXoaDuocCaDanhGiaDaDang() {
        val (kho, _) = khoMau()
        kho.thoatQuanTri()
        kho.xoaDanhGia("dg1")
        assertEquals(2, kho.duLieu.danhGia.size)

        assertTrue(kho.dangNhapQuanTri(ThongTinMau.EMAIL_QUAN_TRI, ThongTinMau.MAT_KHAU_QUAN_TRI, ghiNho = false))
        kho.xoaDanhGia("dg1")
        assertEquals(listOf("dg2"), kho.duLieu.danhGia.map { it.id })
        kho.thoatQuanTri()
    }

    @Test
    fun doiMatKhauKiemTraMatKhauCuVaCapNhatThanhCong() {
        val (kho, _) = khoMau()
        val ma = kho.dangKy("Lan Anh", "lan.anh@test.vn", "MatKhau123")
        assertNotNull(ma)
        assertNotNull(kho.doiMatKhau("SaiMatKhau", "MatKhauMoi9"))
        assertNotNull(kho.doiMatKhau("MatKhau123", "123"))
        assertNotNull(kho.doiMatKhau("MatKhau123", "MatKhau123"))
        assertNull(kho.doiMatKhau("MatKhau123", "MatKhauMoi9"))

        kho.dangXuat()
        assertNotNull(kho.dangNhap("lan.anh@test.vn", "MatKhau123"))
        assertNull(kho.dangNhap("lan.anh@test.vn", "MatKhauMoi9"))
    }

    @Test
    fun dangNhapQuanTriLuuHanKhiChonGhiNho() {
        val (kho, boNho) = khoMau()
        assertTrue(kho.dangNhapQuanTri(ThongTinMau.EMAIL_QUAN_TRI, ThongTinMau.MAT_KHAU_QUAN_TRI, ghiNho = true))
        assertTrue(boNho.hanQuanTriLuu > System.currentTimeMillis())

        assertTrue(kho.dangNhapQuanTri(ThongTinMau.EMAIL_QUAN_TRI, ThongTinMau.MAT_KHAU_QUAN_TRI, ghiNho = false))
        assertEquals(0L, boNho.hanQuanTriLuu)
        kho.thoatQuanTri()
    }

    @Test
    fun monNhapChuyenNguyenLieuCaloVaBaoVeGiaTriLoi() {
        val mon = MonNhap(
            banGoc = MonAn(gia = 30_000, khauPhan = 2),
            ten = "  Bún bò  ",
            gia = "khong_hop_le",
            khauPhan = "",
            nguyenLieu = "Bún, Thịt bò , Bún ; Hành lá",
            nangLuong = "480",
            chatGayDiUng = setOf("Món cay")
        ).tao(chuSoHuu = "user_a", quanTri = false)

        assertEquals("Bún bò", mon.ten)
        assertEquals(30_000, mon.gia)
        assertEquals(2, mon.khauPhan)
        assertEquals(listOf("Bún", "Thịt bò", "Hành lá"), mon.nguyenLieu)
        assertEquals(480, mon.nangLuong)
        assertEquals(setOf("Món cay"), mon.chatGayDiUng)
        assertEquals(TrangThaiMon.RIENG_TU, mon.trangThai)
    }

    @Test
    fun goiYMonLocDiUngVaChatDuPhongHoatDong() {
        val (kho, _) = khoMau()
        val loc = GoiYMon.hopKhauVi(kho.monDuocXem(), TuyChon(monCanTranh = setOf("Không cay")))
        assertTrue(loc.none { it.id == "mon_cay" })

        val chao = GoiYMon.traLoiChat(kho, "xin chào", null)
        assertTrue(chao.noiDung.contains("Chào bạn"))
        assertNull(chao.mon)

        val goiY = GoiYMon.traLoiChat(kho, "món dưới 45k", null)
        assertNotNull(goiY.mon)
        assertTrue(goiY.mon!!.gia < 45_000)
    }
}
