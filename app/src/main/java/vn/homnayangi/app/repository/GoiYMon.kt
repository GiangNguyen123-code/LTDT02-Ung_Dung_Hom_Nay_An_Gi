package vn.homnayangi.app.repository

import vn.homnayangi.app.model.*

data class TraLoiChat(val noiDung: String, val mon: MonAn? = null)

object GoiYMon {
    /** Kiểm tra món phù hợp với điều kiện thời tiết được chọn. */
    fun hopThoiTiet(mon: MonAn, thoiTiet: ThoiTiet) = thoiTiet == ThoiTiet.BAT_KY || ThoiTiet.BAT_KY in mon.thoiTiet || thoiTiet in mon.thoiTiet

    /** Bỏ các món có thành phần thuộc nhóm người dùng cần tránh. */
    fun hopKhauVi(cacMon: List<MonAn>, tuyChon: TuyChon): List<MonAn> {
        val monCanTranh = tuyChon.monCanTranh.map { if (it == "Không cay") "mon cay" else boDau(it) }.toSet()
        return cacMon.filter { mon -> mon.chatGayDiUng.none { boDau(it) in monCanTranh } }
    }

    /** Lọc món theo từ khóa, loại, giá và sao rồi sắp xếp kết quả. */
    fun locDanhMuc(
        kho: KhoUngDung,
        tuKhoa: String,
        loaiMon: String?,
        thoiTiet: ThoiTiet?,
        boLocMon: BoLocMon,
        cachSapXep: CachSapXep
    ): List<MonAn> {
        val noiDung = boDau(tuKhoa)
        val khop = kho.monDuocXem().filter { mon ->
            val dungLoai = loaiMon == null || mon.loaiMon == loaiMon ||
                (loaiMon == "Ăn vặt" && mon.loaiMon == "Bánh mì")
            dungLoai &&
                (thoiTiet == null || hopThoiTiet(mon, thoiTiet)) &&
                (noiDung.isEmpty() || listOf(mon.ten, mon.loaiMon, mon.moTa)
                    .any { noiDung in boDau(it) }) &&
                mon.gia in boLocMon.giaThapNhat..boLocMon.giaCaoNhat &&
                (boLocMon.cacLoai.isEmpty() || mon.loaiMon in boLocMon.cacLoai) &&
                kho.tinhSao(mon) >= boLocMon.diemToiThieu
        }
        return when (cachSapXep) {
            CachSapXep.PHO_BIEN -> khop.sortedWith(
                compareByDescending<MonAn> { mon -> if (thoiTiet == null) 0 else if (thoiTiet in mon.thoiTiet) 1 else 0 }
                    .thenByDescending { kho.tinhSao(it) }
            )
            CachSapXep.GIA_THAP -> khop.sortedBy { it.gia }
            CachSapXep.SAO_CAO -> khop.sortedByDescending { kho.tinhSao(it) }
        }
    }

    /** Tạo danh sách có thể quay theo chế độ và tùy chọn cá nhân. */
    fun tapMonQuay(kho: KhoUngDung, cheDo: CheDoQuay): List<MonAn> {
        val tuyChon = kho.thanhVien.tuyChon
        return hopKhauVi(kho.monDuocXem(), tuyChon).filter { mon ->
            kho.tinhSao(mon) >= tuyChon.saoToiThieu && when (cheDo) {
                CheDoQuay.NGAU_NHIEN -> true
                CheDoQuay.NGAN_SACH -> mon.gia in tuyChon.giaThapNhat..tuyChon.giaCaoNhat
                CheDoQuay.THOI_TIET -> hopThoiTiet(mon, kho.thoiTiet)
            }
        }
    }

    /** Quay có trọng số theo thời tiết, khẩu vị và lịch sử ăn. */
    fun chonMonQuay(kho: KhoUngDung, cheDo: CheDoQuay, truocDo: String?): MonAn? {
        val tuyChon = kho.thanhVien.tuyChon
        val tapMon = tapMonQuay(kho, cheDo)
        if (tapMon.isEmpty()) return null
        val khacMonTruoc = tapMon.filter { it.id != truocDo }.ifEmpty { tapMon }
        val khauVi = kho.taiKhoan?.khauVi.orEmpty()
        val ganDay = if (tuyChon.hocTuLichSu) kho.thanhVien.lichSu.take(12).groupingBy { it.loaiMon }.eachCount() else emptyMap()
        val monCoTrongSo = khacMonTruoc.flatMap { mon ->
            val diemCong = (if (tuyChon.theoThoiTiet && kho.thoiTiet != ThoiTiet.BAT_KY && hopThoiTiet(mon, kho.thoiTiet)) 2 else 0) +
                (if (mon.loaiMon in khauVi) 1 else 0) +
                minOf(2, ganDay[mon.loaiMon] ?: 0)
            List(1 + diemCong) { mon }
        }
        return monCoTrongSo.random()
    }

    /** Gợi ý tối đa ba món gần với món vừa quay. */
    fun monThayThe(kho: KhoUngDung, monVuaQuay: MonAn, cheDo: CheDoQuay): List<MonAn> =
        tapMonQuay(kho, cheDo)
            .filter { it.id != monVuaQuay.id }
            .sortedWith(compareByDescending<MonAn> { it.loaiMon == monVuaQuay.loaiMon }
                .thenByDescending { hopThoiTiet(it, kho.thoiTiet) }
                .thenBy { kotlin.math.abs(it.gia - monVuaQuay.gia) }
                .thenByDescending { kho.tinhSao(it) })
            .take(3)

    /** Phân tích câu hỏi và chọn lời đáp hoặc món phù hợp trong danh mục. */
    fun traLoiChat(kho: KhoUngDung, nhapLieu: String, idMonCu: String?): TraLoiChat {
        val yeuCau = boDau(nhapLieu)
        val caiDat = kho.thanhVien.tuyChon
        val truocDo = kho.monDuocXem().firstOrNull { it.id == idMonCu }
        if (yeuCau in setOf("hi", "hello", "chao", "xin chao")) {
            return TraLoiChat("Chào bạn! Hãy thử “dưới 50k”, “món trời mưa” hoặc nhập tên món bạn đang thèm.")
        }
        if (truocDo != null && listOf("thanh phan", "nguyen lieu", "gom gi").any(yeuCau::contains)) {
            val nguyenLieu = truocDo.nguyenLieu.joinToString(", ").ifEmpty { "Chưa có danh sách thành phần." }
            return TraLoiChat(truocDo.ten + " · " + nguyenLieu, truocDo)
        }

        val nganSachDaNhap = docNganSach(yeuCau)
        val nganSach = nganSachDaNhap ?: caiDat.giaCaoNhat
        val gioiHanGia = nganSachDaNhap != null && Regex("\\bduoi\\b").containsMatchIn(yeuCau)
        val thoiTietYeuCau = when {
            yeuCau == "mua" || listOf("troi mua", "ngay mua", "khi mua").any(yeuCau::contains) -> ThoiTiet.MUA
            yeuCau == "nang" || listOf("troi nang", "ngay nang", "troi nong").any(yeuCau::contains) -> ThoiTiet.NANG
            Regex("\\blanh\\b").containsMatchIn(yeuCau) -> ThoiTiet.SE_LANH
            else -> null
        }
        val thoiTiet = thoiTietYeuCau ?: kho.thoiTiet.takeIf { caiDat.theoThoiTiet && it != ThoiTiet.BAT_KY }
        val ganDay = Regex("\\bgan\\b").containsMatchIn(yeuCau)
        val cacLoai = kho.duLieu.cacLoai.filter { boDau(it) in yeuCau }.toMutableSet()
        if (listOf("healthy", "nhe bung", "it calo").any(yeuCau::contains)) cacLoai.add("Healthy")
        if ("an chay" in yeuCau || "mon chay" in yeuCau) cacLoai.add("Đồ chay")
        if ("mon nuoc" in yeuCau) cacLoai.add("Món nước")

        val coTheChon = hopKhauVi(kho.monDuocXem(), caiDat).filter { mon ->
            (if (gioiHanGia) mon.gia < nganSach else mon.gia <= nganSach) && (cacLoai.isEmpty() || mon.loaiMon in cacLoai) &&
                kho.tinhSao(mon) >= caiDat.saoToiThieu &&
                ("khong cay" !in yeuCau || mon.chatGayDiUng.none { boDau(it) == "mon cay" }) &&
                ("khong hai san" !in yeuCau || mon.chatGayDiUng.none { boDau(it) == "hai san" }) &&
                ("khong dau phong" !in yeuCau || mon.chatGayDiUng.none { boDau(it) == "dau phong" })
        }
        val daXepHang = if (thoiTietYeuCau != null) coTheChon.filter { hopThoiTiet(it, thoiTietYeuCau) } else coTheChon
        val monTimThay = daXepHang.firstOrNull { boDau(it.ten) in yeuCau }
        if (monTimThay == null && daXepHang.isEmpty()) {
            return TraLoiChat("Chưa có món khớp yêu cầu trong danh sách hiện tại. Bạn thử đổi loại món hoặc tăng mức giá nhé.")
        }
        val monThayThe = listOf("khac", "doi mon", "mon nua").any(yeuCau::contains)
        val tapMon = if (monThayThe) daXepHang.filter { it.id != idMonCu }.ifEmpty { daXepHang } else daXepHang
        val lichSu = if (caiDat.hocTuLichSu) kho.thanhVien.lichSu.take(12).groupingBy { it.loaiMon }.eachCount() else emptyMap()
        val mon = monTimThay ?: when {
            "re nhat" in yeuCau || "tiet kiem" in yeuCau -> tapMon.minBy { it.gia }
            else -> tapMon.maxBy {
                kho.tinhSao(it) +
                    (if (thoiTiet != null && hopThoiTiet(it, thoiTiet)) 1.0 else 0.0) +
                    (if (it.loaiMon in kho.taiKhoan?.khauVi.orEmpty()) .35 else 0.0) +
                    (lichSu[it.loaiMon] ?: 0) * .04
            }
        }
        val lyDo = when {
            thoiTiet != null && hopThoiTiet(mon, thoiTiet) && thoiTiet != ThoiTiet.BAT_KY -> "Hợp " + thoiTiet.nhan.lowercase(tiengViet) + "."
            mon.moTa.isNotBlank() -> mon.moTa
            else -> "Món này phù hợp với yêu cầu của bạn."
        }
        val gia = dinhDangTien(mon.gia)
        val cauTraLoi = when (caiDat.kieuTraLoi) {
            "Ngắn gọn" -> mon.ten + " · " + gia + "\n" + lyDo
            "Hài hước" -> "Chiếc bụng bỏ phiếu cho " + mon.ten + "! " + gia + " một phần. " + lyDo
            else -> "Mình gợi ý " + mon.ten + ", giá tham khảo " + gia + ". " + lyDo
        }
        val chiDuong = if (ganDay) " Mở chi tiết món rồi chọn Tìm quán gần bạn để xem quán theo vị trí." else ""
        return TraLoiChat(cauTraLoi + chiDuong, mon)
    }

    /** Đọc mức ngân sách trong câu nhập bằng số tiền hoặc cách viết tắt k. */
    private fun docNganSach(noiDung: String): Int? {
        val nganGon = Regex("""(\d{1,3})\s*(?:k\b|nghin\b|ngan\b)""").find(noiDung)
        if (nganGon != null) return nganGon.groupValues[1].toInt() * 1000
        val binhThuong = Regex("""\b(\d{1,3}(?:[.,]\d{3})+|\d{4,7})\s*d?\b""").find(noiDung) ?: return null
        return binhThuong.groupValues[1].filter(Char::isDigit).toIntOrNull()
    }
}
