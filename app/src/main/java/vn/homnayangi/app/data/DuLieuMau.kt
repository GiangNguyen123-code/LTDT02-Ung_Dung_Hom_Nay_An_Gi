package vn.homnayangi.app.data

import vn.homnayangi.app.model.*

import java.time.LocalDate
import java.time.ZoneId

internal object DuLieuMau {
    val banBe = listOf(
        BanBe("minh_anh", "Minh Anh", "minh.anh@email.com", "Vừa quay được Phở bò tái"),
        BanBe("thu_ha", "Thu Hà", "thu.ha@email.com", "Đã lưu Bún chả Hà Nội"),
        BanBe("quoc_bao", "Quốc Bảo", "quoc.bao@email.com", "Thích khám phá món mới"),
        BanBe("lan_phuong", "Lan Phương", "lan.phuong@email.com", "Vừa quay được Cơm tấm sườn"),
        BanBe("doan_dan", "Doãn Đàn", "doan.dan@email.com", "Thích món nước và món nướng"),
        BanBe("truong_giang", "Trường Giang", "truong.giang@email.com", "Muốn cùng bạn chọn món", daMoi = true),
        BanBe("huu_giang", "Hữu Giang", "huu.giang@email.com", "Muốn cùng bạn chọn món", daMoi = true),
        BanBe("nguyen_an", "Nguyễn An", "an.nguyen@email.com", "Thích các món Việt")
    )

    /** Tạo món, quán và tài khoản minh họa cho lần chạy đầu. */
    fun tao(): DuLieuUngDung {
        val lucNay = System.currentTimeMillis()
        val lucThamGia = LocalDate.now().minusDays(35).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val cacQuanGan = mutableListOf(
            QuanAn("pho_minh", "Phở Minh", "Hải Châu, Đà Nẵng", "06:00 – 21:00", .8, 4.9),
            QuanAn("ba_ghien", "Cơm Tấm Ba Ghiền", "Thanh Khê, Đà Nẵng", "08:00 – 21:30", 1.2, 4.8),
            QuanAn("co_lan", "Bún Chả Cô Lan", "Hải Châu, Đà Nẵng", "07:00 – 20:30", 1.5, 4.7),
            QuanAn("banh_mi_36", "Bánh Mì 36", "Hải Châu, Đà Nẵng", "06:00 – 19:00", .4, 4.8),
            QuanAn("healthy_bowl", "Healthy Bowl", "Sơn Trà, Đà Nẵng", "09:00 – 21:00", 1.0, 4.7),
            QuanAn("nha_go", "Phở Nhà Gỗ", "Hải Châu, Đà Nẵng", "06:00 – 20:00", 1.2, 4.7),
            QuanAn("pho_24", "Phở 24", "Hải Châu, Đà Nẵng", "06:00 – 21:30", 1.7, 4.6),
            QuanAn("bep_chay", "Bếp Chay An", "Ngũ Hành Sơn, Đà Nẵng", "08:00 – 20:00", 2.4, 4.6),
            QuanAn("bep_nho", "Bếp Nhỏ", "Thanh Khê, Đà Nẵng", "07:00 – 22:00", 2.8, 4.5)
        )
        val cacMonAn = mutableListOf(
            MonAn("pho", "Phở bò tái", "Món nước", 35_000, 4.9, "pho_minh",
                moTa = "Nước dùng đậm đà ninh từ xương, thịt bò mềm thơm, ăn cùng bánh phở và rau thơm tươi.",
                nguyenLieu = listOf("Bánh phở", "Thịt bò", "Hành lá", "Rau thơm"),
                thoiTiet = setOf(ThoiTiet.MUA, ThoiTiet.SE_LANH), cacBua = setOf("Sáng", "Trưa", "Tối"),
                cacNhan = setOf("Món nóng", "No vừa đủ", "Được yêu thích"), nangLuong = 450),
            MonAn("com_tam", "Cơm tấm sườn", "Cơm & mì", 42_000, 4.8, "ba_ghien", "20–25",
                moTa = "Cơm tấm mềm, sườn nướng thơm, ăn kèm đồ chua và nước mắm chua ngọt.",
                nguyenLieu = listOf("Cơm tấm", "Sườn nướng", "Đồ chua"),
                thoiTiet = setOf(ThoiTiet.MUA, ThoiTiet.SE_LANH), hinhMinhHoa = HinhMon.COM, nangLuong = 620),
            MonAn("bun_cha", "Bún chả Hà Nội", "Đồ nướng", 45_000, 4.7, "co_lan", "20–30",
                moTa = "Chả nướng than ăn cùng bún tươi, rau sống và nước chấm pha vừa vị.",
                nguyenLieu = listOf("Bún tươi", "Thịt nướng", "Rau sống"), hinhMinhHoa = HinhMon.BUN_CHA, nangLuong = 510),
            MonAn("banh_mi", "Bánh mì đặc biệt", "Bánh mì", 25_000, 4.8, "banh_mi_36", "5–10",
                moTa = "Bánh mì giòn với thịt, pa tê, dưa leo và đồ chua.",
                nguyenLieu = listOf("Bánh mì", "Thịt", "Pa tê", "Dưa leo"),
                thoiTiet = setOf(ThoiTiet.BAT_KY), cacBua = setOf("Sáng", "Trưa", "Khuya"),
                cacNhan = setOf("Ăn nhanh"), hinhMinhHoa = HinhMon.BANH_MI, nangLuong = 390),
            MonAn("salad", "Salad gà áp chảo", "Healthy", 59_000, 4.7, "healthy_bowl", "10–15",
                moTa = "Gà áp chảo, xà lách giòn và cà chua bi trộn cùng sốt chanh nhẹ.",
                nguyenLieu = listOf("Gà", "Xà lách", "Cà chua bi"),
                thoiTiet = setOf(ThoiTiet.NANG), cacNhan = setOf("Healthy", "Thanh mát"), hinhMinhHoa = HinhMon.RAU_TRON, nangLuong = 380),
            MonAn("bun_rieu", "Bún riêu cua", "Món nước", 40_000, 4.6, "bep_nho", "15–20",
                moTa = "Nước dùng ngọt thanh từ cua đồng, ăn kèm đậu phụ và rau sống.",
                nguyenLieu = listOf("Bún", "Cua đồng", "Đậu phụ", "Cà chua"),
                chatGayDiUng = setOf("Hải sản"), thoiTiet = setOf(ThoiTiet.MUA, ThoiTiet.SE_LANH), nangLuong = 430),
            MonAn("goi_cuon", "Gỏi cuốn tôm", "Ăn vặt", 28_000, 4.5, "healthy_bowl", "5–10",
                moTa = "Gỏi cuốn nhiều rau, tôm tươi và bún, ăn cùng nước chấm đậu phộng.",
                nguyenLieu = listOf("Bánh tráng", "Tôm", "Rau sống", "Đậu phộng"),
                chatGayDiUng = setOf("Hải sản", "Đậu phộng"), thoiTiet = setOf(ThoiTiet.NANG), hinhMinhHoa = HinhMon.RAU_TRON, nangLuong = 280),
            MonAn("com_ga", "Cơm gà Hội An", "Cơm & mì", 48_000, 4.8, "bep_nho", "15–25",
                moTa = "Cơm vàng nấu nước luộc gà, ăn với gà xé và rau răm.",
                nguyenLieu = listOf("Gạo", "Thịt gà", "Rau răm"), hinhMinhHoa = HinhMon.COM, nangLuong = 570),
            MonAn("mi_quang", "Mì Quảng gà", "Món nước", 38_000, 4.8, "bep_nho", "15–20",
                moTa = "Mì Quảng với gà ta, rau tươi, bánh tráng nướng và đậu phộng rang.",
                nguyenLieu = listOf("Sợi mì", "Gà", "Đậu phộng", "Bánh tráng"),
                chatGayDiUng = setOf("Đậu phộng"), hinhMinhHoa = HinhMon.BUN_CHA, nangLuong = 460),
            MonAn("chao", "Cháo sườn hành phi", "Món nước", 30_000, 4.5, "nha_go", "15–20",
                moTa = "Cháo sườn sánh mịn, rắc hành phi thơm và tiêu xay.",
                thoiTiet = setOf(ThoiTiet.SE_LANH, ThoiTiet.MUA), cacBua = setOf("Sáng", "Tối", "Khuya"), nangLuong = 340),
            MonAn("bun_chay", "Bún trộn chay", "Đồ chay", 34_000, 4.6, "bep_chay", "10–15",
                moTa = "Bún trộn rau tươi, đậu phụ chiên và sốt tương dịu.",
                nguyenLieu = listOf("Bún", "Đậu phụ", "Rau củ"),
                thoiTiet = setOf(ThoiTiet.NANG), hinhMinhHoa = HinhMon.RAU_TRON, nangLuong = 365),
            MonAn("com_chay", "Cơm nấm kho tiêu", "Đồ chay", 39_000, 4.7, "bep_chay", "20–25",
                moTa = "Cơm nóng với nấm kho tiêu, rau theo mùa và canh.",
                thoiTiet = setOf(ThoiTiet.SE_LANH, ThoiTiet.MUA), hinhMinhHoa = HinhMon.COM, nangLuong = 445),
            MonAn("lau", "Lẩu bò sa tế", "Món nước", 145_000, 4.7, "bep_nho", "25–35",
                moTa = "Lẩu bò đậm vị sa tế, hợp khi trời lạnh.",
                chatGayDiUng = setOf("Món cay"), thoiTiet = setOf(ThoiTiet.MUA, ThoiTiet.SE_LANH),
                cacBua = setOf("Tối"), khauPhan = 2, cacNhan = setOf("Món nóng"), nangLuong = 530),
            MonAn("xoi", "Xôi gà xé", "Ăn vặt", 22_000, 4.4, "banh_mi_36", "5–10",
                moTa = "Xôi nếp mềm, gà xé và hành phi, thích hợp cho bữa sáng.",
                cacBua = setOf("Sáng"), hinhMinhHoa = HinhMon.COM, nangLuong = 415),
            MonAn("banh_canh_duyet", "Bánh canh cá lóc", "Món nước", 39_000, idQuan = "bep_nho",
                moTa = "Bánh canh bột gạo với cá lóc, rau thơm và nước dùng thanh.",
                thoiTiet = setOf(ThoiTiet.MUA, ThoiTiet.SE_LANH), chuSoHuu = "nguyen_an", trangThai = TrangThaiMon.CHO_DUYET),
            MonAn("mi_cay_mau", "Mì cay hải sản", "Món nước", 65_000, idQuan = "bep_nho",
                moTa = "Mì cay với tôm, mực và rau cải.",
                chatGayDiUng = setOf("Món cay", "Hải sản"), thoiTiet = setOf(ThoiTiet.SE_LANH), trangThai = TrangThaiMon.DANG_AN)
        )
        val cacTaiKhoan = banBe.map {
            TaiKhoan(it.id, it.ten, it.email, if (it.daMoi) lucNay else lucThamGia,
                daKhoa = it.id == "quoc_bao", khauVi = if (it.id == "nguyen_an") setOf("Món nước", "Cơm & mì") else emptySet())
        }.toMutableList()
        val daLuu = linkedMapOf("pho" to lucNay, "com_tam" to lucNay - 86_400_000, "banh_mi" to lucNay - 172_800_000, "salad" to lucNay - 259_200_000)
        val danhGia = mutableListOf(
            DanhGia("rv1", "pho", "minh_anh", "Minh Anh", 5, "Nước dùng đậm đà, bánh phở mềm. Sẽ quay lại!"),
            DanhGia("rv2", "bun_cha", "quoc_bao", "Quốc Bảo", 2, "Chả hơi khô, quán đông nên phải chờ lâu.", TrangThaiDanhGia.BI_BAO_CAO),
            DanhGia("rv3", "com_tam", "thu_ha", "Thu Hà", 4, "Sườn nướng thơm, phần cơm vừa đủ."),
            DanhGia("rv4", "pho", "lan_phuong", "Lan Phương", 5, "Một bát phở nóng rất hợp khi trời mưa.", TrangThaiDanhGia.DA_DANG)
        )
        val luotQuayMau = listOf(
            "pho", "com_tam", "pho", "banh_mi", "salad", "pho",
            "bun_cha", "com_ga", "bun_cha", "mi_quang", "pho", "com_tam"
        ).mapIndexed { viTriMuc, idMon ->
            val mon = cacMonAn.first { it.id == idMon }
            val thoiDiem = lucNay - (viTriMuc / 2) * 86_400_000L - viTriMuc * 600_000L
            LuotQuay("sample_" + viTriMuc, mon.id, mon.ten, mon.loaiMon, mon.gia, thoiDiem, mon.idQuan,
                lucDaAn = if (viTriMuc % 3 == 0) thoiDiem else null)
        }.toMutableList()
        return DuLieuUngDung(
            cacMon = cacMonAn, cacQuan = cacQuanGan, cacTaiKhoan = cacTaiKhoan, danhGia = danhGia,
            cacLoai = mutableListOf("Món nước", "Cơm & mì", "Bánh mì", "Ăn vặt", "Healthy", "Đồ chay", "Đồ nướng", "Khác"),
            cacNhan = mutableListOf("No vừa đủ", "Dưới 50.000đ", "Được yêu thích", "Món nóng", "Healthy", "Ăn nhanh", "Thanh mát"),
            cacThanhVien = mutableMapOf(
                "guest" to DuLieuThanhVien(),
                "nguyen_an" to DuLieuThanhVien(yeuThich = LinkedHashMap(daLuu), lichSu = luotQuayMau)
            )
        )
    }
}
