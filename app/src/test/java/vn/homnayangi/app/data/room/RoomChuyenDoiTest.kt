package vn.homnayangi.app.data.room

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.homnayangi.app.model.*

class RoomChuyenDoiTest {
    @Test
    fun chuyenDoiDayDu12BangGiuNguyenDuLieuVaThuTu() {
        val goc = DuLieuUngDung(
            daChaoMung = true,
            idTaiKhoanDangDung = "user_a",
            cacMon = mutableListOf(
                MonAn(
                    id = "pho",
                    ten = "Phở bò tái",
                    loaiMon = "Món nước",
                    gia = 35_000,
                    diemSao = 4.9,
                    idQuan = "q1",
                    soPhut = "15–20",
                    xuatXu = "Việt Nam",
                    khauPhan = 1,
                    moTa = "Nước dùng đậm đà",
                    nguyenLieu = listOf("Bánh phở", "Thịt bò"),
                    chatGayDiUng = setOf("Món cay"),
                    thoiTiet = setOf(ThoiTiet.MUA, ThoiTiet.SE_LANH),
                    cacBua = setOf("Sáng", "Trưa"),
                    cacNhan = setOf("Món nóng"),
                    hinhMinhHoa = HinhMon.PHO,
                    anh = "abc.jpg",
                    nangLuong = 450,
                    chuSoHuu = "user_a",
                    trangThai = TrangThaiMon.RIENG_TU
                )
            ),
            cacQuan = mutableListOf(QuanAn("q1", "Phở Minh", "Hải Châu", "06:00 – 21:00", 0.8, 4.9)),
            cacTaiKhoan = mutableListOf(
                TaiKhoan("user_a", "Nguyễn An", "an@test.vn", 1_000L, "salt.hash", "rec.hash", false, setOf("Món nước"), 2_000L),
                TaiKhoan("user_b", "Minh Anh", "ma@test.vn", 1_500L, daKhoa = true)
            ),
            cacLoai = mutableListOf("Món nước", "Cơm & mì"),
            cacNhan = mutableListOf("Món nóng", "Ăn nhanh"),
            cacThanhVien = mutableMapOf(
                "user_a" to DuLieuThanhVien(
                    yeuThich = linkedMapOf("pho" to 100L, "com_tam" to 200L),
                    lichSu = mutableListOf(
                        LuotQuay("l1", "pho", "Phở bò tái", "Món nước", 35_000, 3_000L, "q1", 3_500L, "pho", CheDoQuay.THOI_TIET)
                    ),
                    banDaDongY = mutableSetOf("user_b"),
                    banDaTuChoi = mutableSetOf("user_c"),
                    tuyChon = TuyChon(25_000, 80_000, 4.0, setOf("Hải sản"), "Hài hước", true, false, true, true, true),
                    lichAn = LichAnTuan("2026-11-30", listOf("pho", "com_tam"))
                )
            ),
            danhGia = mutableListOf(DanhGia("dg1", "pho", "user_a", "Nguyễn An", 5, "Ngon", TrangThaiDanhGia.DA_DANG)),
            cacBaiChiaSe = mutableListOf(BaiChiaSe("cs1", "pho", "Phở bò tái", "user_a", "Nguyễn An", listOf("user_b"), "Đi ăn nhé", 4_000L, "l1")),
            cacCuocBinhChon = mutableListOf(
                CuocBinhChon(
                    id = "bc1",
                    tieuDe = "Trưa nay ăn gì",
                    idNguoiTao = "user_a",
                    nguoiThamGia = setOf("user_a", "user_b"),
                    cacMon = listOf(MonBinhChon("pho", "Phở", 35_000, 1)),
                    choChonNhieu = true,
                    lucHetHan = 9_000L,
                    phieuChon = mapOf("user_a" to setOf("pho")),
                    idMonThang = "pho"
                )
            ),
            cacLoiMoi = mutableListOf(LoiMoiKetBan("user_b", "user_a")),
            phienBanDuLieu = 2
        )

        val banChup = taoBanChupRoom(goc, hanQuanTri = 99_999L)
        assertEquals(99_999L, banChup.trangThai.hanQuanTri)

        val khoiPhuc = banChup.chuyenThanhDuLieu()
        assertEquals(goc, khoiPhuc)
        assertEquals(listOf("pho", "com_tam"), khoiPhuc.cacThanhVien["user_a"]!!.yeuThich.keys.toList())
    }

    @Test
    fun banChupRoomDocLapKhiDuLieuGocBiThayDoi() {
        val goc = DuLieuUngDung(
            cacMon = mutableListOf(MonAn(id = "pho", ten = "Phở", nguyenLieu = mutableListOf("Bánh phở"))),
            cacThanhVien = mutableMapOf("guest" to DuLieuThanhVien(yeuThich = linkedMapOf("pho" to 10L)))
        )
        val banChup = taoBanChupRoom(goc, 0L)

        goc.cacMon.clear()
        goc.cacThanhVien["guest"]!!.yeuThich.clear()

        val khoiPhuc = banChup.chuyenThanhDuLieu()
        assertEquals(1, khoiPhuc.cacMon.size)
        assertEquals(1, khoiPhuc.cacThanhVien["guest"]!!.yeuThich.size)
    }

    @Test
    fun boChuyenDoiRoomXuLyHopLeVaDuLieuLoi() {
        val boDoi = BoChuyenDoiRoom()

        val tt = setOf(ThoiTiet.MUA, ThoiTiet.NANG)
        assertEquals(tt, boDoi.sangSetThoiTiet(boDoi.tuSetThoiTiet(tt)))
        assertTrue(boDoi.sangSetThoiTiet("json_hong").isEmpty())

        assertEquals(HinhMon.BUN_CHA, boDoi.sangHinhMon(boDoi.tuHinhMon(HinhMon.BUN_CHA)))
        assertEquals(HinhMon.PHO, boDoi.sangHinhMon("KHONG_TON_TAI"))

        assertEquals(CheDoQuay.NGAN_SACH, boDoi.sangCheDoQuay(boDoi.tuCheDoQuay(CheDoQuay.NGAN_SACH)))
        assertNull(boDoi.sangCheDoQuay(null))
        assertNull(boDoi.sangCheDoQuay("KHONG_TON_TAI"))

        val tuyChon = TuyChon(giaThapNhat = 20_000, giaCaoNhat = 60_000, monCanTranh = setOf("Đậu phộng"))
        assertEquals(tuyChon, boDoi.sangTuyChon(boDoi.tuTuyChon(tuyChon)))
        assertEquals(TuyChon(), boDoi.sangTuyChon("{hong"))

        val lich = LichAnTuan("2026-12-01", listOf("pho", "com_tam"))
        assertEquals(lich, boDoi.sangLichAn(boDoi.tuLichAn(lich)))
        assertNull(boDoi.sangLichAn(null))

        val phieu = mapOf("u1" to setOf("pho", "bun_cha"))
        assertEquals(phieu, boDoi.sangMapPhieu(boDoi.tuMapPhieu(phieu)))
        assertTrue(boDoi.sangMapPhieu("").isEmpty())
    }
}
