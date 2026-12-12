package vn.homnayangi.app.model

import com.google.gson.annotations.SerializedName

data class MonNhap(
    @field:SerializedName("original") var banGoc: MonAn = MonAn(),
    @field:SerializedName("name") var ten: String = banGoc.ten,
    @field:SerializedName("category") var loaiMon: String = banGoc.loaiMon,
    @field:SerializedName("price") var gia: String = banGoc.gia.takeIf { it > 0 }?.toString().orEmpty(),
    @field:SerializedName("country") var xuatXu: String = banGoc.xuatXu,
    @field:SerializedName("minutes") var soPhut: String = banGoc.soPhut,
    @field:SerializedName("portions") var khauPhan: String = banGoc.khauPhan.toString(),
    @field:SerializedName("description") var moTa: String = banGoc.moTa,
    @field:SerializedName("ingredients") var nguyenLieu: String = banGoc.nguyenLieu.joinToString(", "),
    @field:SerializedName("calories") var nangLuong: String = banGoc.nangLuong?.toString().orEmpty(),
    @field:SerializedName("weather") var thoiTiet: ThoiTiet = banGoc.thoiTiet.firstOrNull() ?: ThoiTiet.BAT_KY,
    @field:SerializedName("weatherChanged") var daDoiThoiTiet: Boolean = false,
    @field:SerializedName("meals") var cacBua: Set<String> = banGoc.cacBua,
    @field:SerializedName("tags") var cacNhan: Set<String> = banGoc.cacNhan,
    @field:SerializedName("allergens") var chatGayDiUng: Set<String> = banGoc.chatGayDiUng,
    @field:SerializedName("photo") var anh: String? = banGoc.anh,
    @field:SerializedName("restaurantId") var idQuan: String = banGoc.idQuan,
    @field:SerializedName("publish") var congKhai: Boolean = banGoc.trangThai != TrangThaiMon.RIENG_TU && banGoc.trangThai != TrangThaiMon.DANG_AN
) {
    /** Tạo món từ các trường của bản nhập và chọn trạng thái lưu an toàn. */
    fun tao(chuSoHuu: String, quanTri: Boolean): MonAn {
        val trangThai = when {
            quanTri && congKhai -> TrangThaiMon.DANG_HIEN
            quanTri && banGoc.trangThai == TrangThaiMon.CHO_DUYET -> TrangThaiMon.CHO_DUYET
            quanTri -> TrangThaiMon.DANG_AN
            else -> TrangThaiMon.RIENG_TU
        }
        val danhSachNguyenLieu = nguyenLieu
            .split(',', ';', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        return banGoc.copy(
            ten = ten.trim(),
            loaiMon = loaiMon,
            gia = gia.trim().toIntOrNull() ?: banGoc.gia,
            xuatXu = xuatXu.trim(),
            soPhut = soPhut.trim().replace(Regex("\\s*[-–]\\s*"), "–"),
            khauPhan = khauPhan.trim().toIntOrNull()?.coerceIn(1, 100) ?: banGoc.khauPhan,
            moTa = moTa.trim(),
            nguyenLieu = danhSachNguyenLieu,
            nangLuong = nangLuong.trim().toIntOrNull()?.takeIf { it in 1..5_000 },
            thoiTiet = if (!daDoiThoiTiet && banGoc.id.isNotEmpty()) banGoc.thoiTiet else setOf(thoiTiet),
            cacBua = cacBua,
            cacNhan = cacNhan,
            chatGayDiUng = chatGayDiUng,
            anh = anh,
            idQuan = idQuan,
            hinhMinhHoa = if (banGoc.id.isNotEmpty() && banGoc.loaiMon == loaiMon) banGoc.hinhMinhHoa else hinhTheoLoai(loaiMon),
            trangThai = trangThai,
            chuSoHuu = if (quanTri) banGoc.chuSoHuu else chuSoHuu
        )
    }
}
