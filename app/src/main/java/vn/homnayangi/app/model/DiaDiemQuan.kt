package vn.homnayangi.app.model

/** Địa điểm từ dữ liệu mở; tách khỏi Android để kiểm thử tọa độ và bộ lọc. */
data class DiaDiemQuan(val id: String, val ten: String, val viDo: Double, val kinhDo: Double,
    val diaChi: String? = null, val gioMo: String? = null,
    val tenVaLoaiKhac: List<String> = emptyList(), val loai: String = "")
data class QuanTheoKhoangCach(val quan: DiaDiemQuan, val met: Double)
data class KetQuaQuanMo(val cacQuan: List<QuanTheoKhoangCach>, val khopTuKhoa: Boolean)
