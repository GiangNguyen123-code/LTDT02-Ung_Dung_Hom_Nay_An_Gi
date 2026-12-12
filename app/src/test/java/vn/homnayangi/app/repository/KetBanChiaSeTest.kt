package vn.homnayangi.app.repository

import org.junit.Assert.*
import org.junit.Test
import vn.homnayangi.app.data.NguonLuuDuLieu
import vn.homnayangi.app.model.*

class KetBanChiaSeTest {
    private class BoNhoTam(val duLieu: DuLieuUngDung) : NguonLuuDuLieu {
        var soLanLuu = 0
        override fun docDuLieu() = duLieu
        override fun luuDuLieu(duLieu: DuLieuUngDung) { soLanLuu++ }
        override fun docHanQuanTri() = 0L
        override fun luuHanQuanTri(thoiDiem: Long) = Unit
    }
    private fun nguonMau() = BoNhoTam(DuLieuUngDung(
        idTaiKhoanDangDung = "ban_a", cacTaiKhoan = mutableListOf(
            TaiKhoan("ban_a", "Bạn A", "a@test.vn", 0),
            TaiKhoan("ban_b", "Bạn B", "b@test.vn", 0),
            TaiKhoan("ban_c", "Bạn C", "c@test.vn", 0)),
        cacMon = mutableListOf(MonAn(id = "pho", ten = "Phở")), phienBanDuLieu = 2))
    private fun ketNoiHaiBan(kho: KhoUngDung) {
        assertNull(kho.ketBanBangId("ban_b"))
        kho.duLieu.idTaiKhoanDangDung = "ban_b"
        kho.traLoiLoiMoi("ban_a", true)
        kho.duLieu.idTaiKhoanDangDung = "ban_a"
    }
    @Test fun ketBanTheoIdVaChapNhanHaiChieu() {
        val kho = KhoUngDung(nguonMau())
        ketNoiHaiBan(kho)
        assertEquals(listOf("ban_b"), kho.banDaKetNoi().map { it.id })
        kho.duLieu.idTaiKhoanDangDung = "ban_b"
        assertEquals(listOf("ban_a"), kho.banDaKetNoi().map { it.id })
        assertTrue(kho.loiMoi().isEmpty())
    }
    @Test fun chanGmailVaIdKhongTonTai() {
        val kho = KhoUngDung(nguonMau())
        assertNotNull(kho.ketBanBangId("b@test.vn"))
        assertNotNull(kho.ketBanBangId("khong_co"))
        assertTrue(kho.duLieu.cacLoiMoi.isEmpty())
    }
    @Test fun chanTuKetBanVaLoiMoiTrung() {
        val kho = KhoUngDung(nguonMau())
        assertNotNull(kho.ketBanBangId("ban_a"))
        assertNull(kho.ketBanBangId("  BAN_B  "))
        assertNotNull(kho.ketBanBangId("ban_b"))
        assertEquals(1, kho.duLieu.cacLoiMoi.size)
    }
    @Test fun chanLoiMoiNguocChieuDangCho() {
        val kho = KhoUngDung(nguonMau())
        assertNull(kho.ketBanBangId("ban_b"))
        kho.duLieu.idTaiKhoanDangDung = "ban_b"
        assertNotNull(kho.ketBanBangId("ban_a"))
    }
    @Test fun chiaSeSauQuayLuuIdNguoiNhanVaLuotQuay() {
        val kho = KhoUngDung(nguonMau()); ketNoiHaiBan(kho)
        val mon = kho.timMon("pho")!!
        val luot = kho.luuLuotQuay(mon, CheDoQuay.NGAU_NHIEN)
        val bai = kho.chiaSe(mon, kho.banDaKetNoi(), " Ăn cùng nhé ", luot.id)!!
        assertEquals(listOf("ban_b"), bai.nguoiNhan)
        assertEquals(luot.id, bai.idLuotQuay)
        assertEquals("Ăn cùng nhé", bai.tinNhan)
        assertEquals(listOf(bai), kho.lichSuChiaSeVoiBan("ban_b"))
        kho.duLieu.idTaiKhoanDangDung = "ban_b"
        assertEquals(listOf(bai), kho.hopThuDen())
        assertEquals(listOf(bai), kho.lichSuChiaSeVoiBan("ban_a"))
    }
    @Test fun khongLoLichSuChoTaiKhoanThuBa() {
        val kho = KhoUngDung(nguonMau()); ketNoiHaiBan(kho)
        kho.chiaSe(kho.timMon("pho")!!, kho.banDaKetNoi(), "")
        kho.duLieu.idTaiKhoanDangDung = "ban_c"
        assertTrue(kho.hopThuDen().isEmpty())
        assertTrue(kho.hopThuGui().isEmpty())
        assertTrue(kho.lichSuChiaSeVoiBan("ban_a").isEmpty())
    }
    @Test fun lichSuHaiChieuSapXepMoiNhatTruoc() {
        val kho = KhoUngDung(nguonMau()); ketNoiHaiBan(kho)
        kho.duLieu.cacBaiChiaSe.addAll(listOf(
            BaiChiaSe("cu", "pho", "Phở", "ban_a", "A", listOf("ban_b"), "", 10),
            BaiChiaSe("moi", "pho", "Phở", "ban_b", "B", listOf("ban_a"), "", 20)))
        assertEquals(listOf("moi", "cu"), kho.lichSuChiaSeVoiBan("ban_b").map { it.id })
    }
    @Test fun nangCapNguoiNhanEmailSangIdGiuNguyenLichSu() {
        val nguon = nguonMau(); nguon.duLieu.phienBanDuLieu = 1
        nguon.duLieu.cacBaiChiaSe.add(BaiChiaSe("cu", "pho", "Phở", "ban_b", "B", listOf("a@test.vn"), "cũ", 8))
        val kho = KhoUngDung(nguon)
        assertEquals(2, kho.duLieu.phienBanDuLieu)
        assertEquals(listOf("ban_a"), kho.hopThuDen().single().nguoiNhan)
        assertEquals("cu", kho.hopThuDen().single().id)
        assertEquals(1, nguon.soLanLuu)
        KhoUngDung(nguon)
        assertEquals(1, nguon.soLanLuu)
    }
    @Test fun khongChiaSeMonRiengVaLuotQuayKhongHopLe() {
        val kho = KhoUngDung(nguonMau()); ketNoiHaiBan(kho)
        val mon = kho.timMon("pho")!!
        assertNull(kho.chiaSe(mon.copy(trangThai = TrangThaiMon.RIENG_TU), kho.banDaKetNoi(), ""))
        assertNull(kho.chiaSe(mon, kho.banDaKetNoi(), "", "luot_khong_co"))
        assertTrue(kho.hopThuGui().isEmpty())
    }
    @Test fun khachKhongDuocKetBanHayDocHopThu() {
        val kho = KhoUngDung(nguonMau()); kho.dangXuat()
        assertNotNull(kho.ketBanBangId("ban_b"))
        assertTrue(kho.hopThuDen().isEmpty())
        assertTrue(kho.lichSuChiaSeVoiBan("ban_a").isEmpty())
    }
    @Test fun phienMoiDangXuatNhungGiuTaiKhoanVaLichSu() {
        val nguon = nguonMau()
        val kho = KhoUngDung(nguon); ketNoiHaiBan(kho)
        val luot = kho.luuLuotQuay(kho.timMon("pho")!!, CheDoQuay.NGAU_NHIEN)
        kho.chiaSe(kho.timMon("pho")!!, kho.banDaKetNoi(), "Món vừa quay", luot.id)
        kho.batDauPhienMoi()
        assertNull(kho.taiKhoan)
        assertEquals("guest", kho.idThanhVien)
        assertEquals(3, kho.duLieu.cacTaiKhoan.size)
        assertEquals(1, kho.duLieu.cacThanhVien["ban_a"]!!.lichSu.size)
        assertEquals(1, kho.duLieu.cacBaiChiaSe.size)
        assertTrue("ban_b" in kho.duLieu.cacThanhVien["ban_a"]!!.banDaDongY)
    }
    @Test fun phienMoiXoaCaPhienQuanTriDaGhiNho() {
        val nguon = nguonMau()
        var han = Long.MAX_VALUE
        val boLuu = object : NguonLuuDuLieu {
            override fun docDuLieu() = nguon.duLieu
            override fun luuDuLieu(duLieu: DuLieuUngDung) = Unit
            override fun docHanQuanTri() = han
            override fun luuHanQuanTri(thoiDiem: Long) { han = thoiDiem }
        }
        val kho = KhoUngDung(boLuu)
        assertTrue(kho.laQuanTri())
        kho.batDauPhienMoi()
        assertFalse(kho.laQuanTri())
        assertEquals(0L, han)
    }
}
