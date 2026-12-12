package vn.homnayangi.app.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.homnayangi.app.data.NguonLuuDuLieu
import vn.homnayangi.app.model.*
import vn.homnayangi.app.network.NguonBanBeFirebase

class BanBeCloudTest {
    private class BoNhoGia(val duLieu: DuLieuUngDung) : NguonLuuDuLieu {
        override fun docDuLieu() = duLieu
        override fun luuDuLieu(duLieu: DuLieuUngDung) = Unit
        override fun docHanQuanTri() = 0L
        override fun luuHanQuanTri(thoiDiem: Long) = Unit
    }

    private fun khoMau(): KhoUngDung = KhoUngDung(
        BoNhoGia(
            DuLieuUngDung(
                idTaiKhoanDangDung = "u_an",
                cacTaiKhoan = mutableListOf(
                    TaiKhoan("u_an", "An", "an@test.vn", 0),
                    TaiKhoan("u_binh", "Bình", "binh@test.vn", 0)
                ),
                cacMon = mutableListOf(
                    MonAn(id = "pho", ten = "Phở bò", gia = 40_000, trangThai = TrangThaiMon.DANG_HIEN),
                    MonAn(id = "com", ten = "Cơm tấm", gia = 45_000, trangThai = TrangThaiMon.DANG_HIEN)
                ),
                phienBanDuLieu = 2
            )
        )
    )

    @Test
    fun maCapBanKhongPhuThuocThuTu() {
        assertEquals("u_a__u_b", NguonBanBeFirebase.maCapBan("u_b", "u_a"))
        assertEquals("u_a__u_b", NguonBanBeFirebase.maCapBan("u_a", "u_b"))
    }

    @Test
    fun docDocumentFirestoreHoSoQuanHeChiaSeBinhChon() {
        val hoSo = NguonBanBeFirebase.docHoSo("u_x", mapOf("id" to "u_x", "ten" to "Hoàng", "email" to "h@test.vn", "daKhoa" to false))
        assertEquals(HoSoCloud("u_x", "Hoàng", "h@test.vn", false), hoSo)

        val qh = NguonBanBeFirebase.docQuanHe(
            mapOf("senderId" to "u_a", "recipientId" to "u_b", "status" to "ACCEPTED", "updatedAt" to 123L)
        )
        assertNotNull(qh)
        assertTrue(qh!!.daChapNhan)
        assertEquals("u_b", qh.idNguoiKia("u_a"))
        assertEquals("u_a", qh.idNguoiKia("u_b"))

        val bai = NguonBanBeFirebase.docBaiChiaSe(
            "cs1",
            mapOf(
                "idMon" to "pho",
                "tenMon" to "Phở bò",
                "idNguoiViet" to "u_a",
                "tenNguoiViet" to "An",
                "nguoiNhan" to listOf("u_b"),
                "tinNhan" to "Đi ăn phở nhé",
                "thoiDiem" to 555L,
                "idLuotQuay" to "l1"
            )
        )
        assertEquals("cs1", bai?.id)
        assertEquals(listOf("u_b"), bai?.nguoiNhan)

        val bc = NguonBanBeFirebase.docCuocBinhChon(
            "bc1",
            mapOf(
                "tieuDe" to "Trưa nay ăn gì",
                "idNguoiTao" to "u_a",
                "nguoiThamGia" to listOf("u_a", "u_b"),
                "cacMon" to listOf(
                    mapOf("id" to "pho", "ten" to "Phở", "gia" to 40_000L, "khauPhan" to 1L),
                    mapOf("id" to "com", "ten" to "Cơm", "gia" to 45_000L, "khauPhan" to 1L)
                ),
                "choChonNhieu" to true,
                "lucHetHan" to 999_999L,
                "phieuChon" to mapOf("u_a" to listOf("pho", "com")),
                "idMonThang" to "pho"
            )
        )
        assertNotNull(bc)
        assertEquals(2, bc!!.cacMon.size)
        assertEquals(setOf("pho", "com"), bc.phieuChon["u_a"])
        assertEquals("pho", bc.idMonThang)
    }

    @Test
    fun dongBoTuCloudThemBanMoiTuThietBiKhacVaCapNhatQuanHe() {
        val kho = khoMau()
        val cloud = DuLieuBanBeCloud(
            hoSoBan = listOf(
                HoSoCloud("u_may_khac", "Khánh Linh", "linh@test.vn"),
                HoSoCloud("u_cho", "Tuấn Anh", "tuan@test.vn")
            ),
            quanHe = listOf(
                QuanHeBanCloud("u_may_khac", "u_an", daChapNhan = true, capNhatLuc = 10L),
                QuanHeBanCloud("u_cho", "u_an", daChapNhan = false, capNhatLuc = 20L)
            ),
            baiChiaSe = listOf(
                BaiChiaSe("cs_cloud", "pho", "Phở bò", "u_may_khac", "Khánh Linh", listOf("u_an"), "Ngon lắm", 30L)
            ),
            cuocBinhChon = listOf(
                CuocBinhChon(
                    id = "bc_cloud",
                    tieuDe = "Ăn trưa nhóm",
                    idNguoiTao = "u_may_khac",
                    nguoiThamGia = setOf("u_may_khac", "u_an"),
                    cacMon = listOf(MonBinhChon("pho", "Phở bò", 40_000, 1), MonBinhChon("com", "Cơm tấm", 45_000, 1)),
                    choChonNhieu = false,
                    lucHetHan = System.currentTimeMillis() + 60_000L
                )
            )
        )

        kho.dongBoTuCloud("u_an", cloud)
        assertEquals(listOf("u_may_khac"), kho.banDaKetNoi().map { it.id })
        assertEquals("Khánh Linh", kho.banDaKetNoi().single().ten)
        assertEquals(listOf("u_cho"), kho.loiMoi().map { it.id })
        assertEquals(listOf("cs_cloud"), kho.lichSuChiaSeVoiBan("u_may_khac").map { it.id })
        assertEquals(listOf("bc_cloud"), kho.cuocBinhChonCuaToi().map { it.id })
        assertEquals(2, kho.duLieu.cacMon.size)
    }

    @Test
    fun huyLoiMoiDaGuiHuyKetBanVaXoaBinhChonHoatDongDung() {
        val kho = khoMau()
        // Gửi lời mời và kiểm tra danh sách lời mời đã gửi + hủy lời mời
        assertNull(kho.ketBanBangId("u_binh"))
        assertEquals(listOf("u_binh"), kho.loiMoiDaGui().map { it.id })
        assertTrue(kho.huyLoiMoiDaGui("u_binh"))
        assertTrue(kho.loiMoiDaGui().isEmpty())

        // Kết bạn hai chiều rồi tạo bình chọn -> xóa bình chọn -> hủy kết bạn
        assertNull(kho.ketBanBangId("u_binh"))
        kho.duLieu.idTaiKhoanDangDung = "u_binh"
        kho.traLoiLoiMoi("u_an", true)
        kho.duLieu.idTaiKhoanDangDung = "u_an"
        assertEquals(listOf("u_binh"), kho.banDaKetNoi().map { it.id })

        val bc = kho.taoBinhChon("Trưa nay", setOf("u_binh"), setOf("pho", "com"), true)
        assertNotNull(bc)
        // Người khác không xóa được cuộc bình chọn của An
        kho.duLieu.idTaiKhoanDangDung = "u_binh"
        assertFalse(kho.xoaBinhChon(bc!!.id))
        kho.duLieu.idTaiKhoanDangDung = "u_an"
        assertTrue(kho.xoaBinhChon(bc.id))
        assertTrue(kho.cuocBinhChonCuaToi().isEmpty())

        // Hủy kết bạn hai chiều
        assertTrue(kho.huyKetBan("u_binh"))
        assertTrue(kho.banDaKetNoi().isEmpty())
        kho.duLieu.idTaiKhoanDangDung = "u_binh"
        assertTrue(kho.banDaKetNoi().isEmpty())

        // Đăng ký tài khoản mới tạo ID ngắn dễ chia sẻ
        assertNotNull(kho.dangKy("Mai Hoa", "mai.hoa@test.vn", "Hoa123456"))
        assertTrue(kho.taiKhoan!!.id.startsWith("u_"))
        assertEquals(10, kho.taiKhoan!!.id.length)
    }
}
