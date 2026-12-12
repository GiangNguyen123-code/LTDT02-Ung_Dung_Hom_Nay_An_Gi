package vn.homnayangi.app.model

/** Bản chụp chỉ đọc dành cho giao diện; không đưa danh sách lưu trữ ra UI. */
data class ThanhVienHienThi(
    val yeuThich: Map<String, Long>, val lichSu: List<LuotQuay>,
    val tuyChon: TuyChon, val lichAn: LichAnTuan?
)
data class DuLieuHienThi(
    val daChaoMung: Boolean, val cacMon: List<MonAn>, val cacQuan: List<QuanAn>,
    val cacTaiKhoan: List<TaiKhoan>, val cacLoai: List<String>, val cacNhan: List<String>,
    val cacThanhVien: Map<String, ThanhVienHienThi>, val danhGia: List<DanhGia>,
    val cacBaiChiaSe: List<BaiChiaSe>
)
data class TrangThaiUngDung(val duLieu: DuLieuHienThi, val thanhVien: ThanhVienHienThi, val taiKhoan: TaiKhoan?)
fun DuLieuThanhVien.taoBanChup() = ThanhVienHienThi(yeuThich.toMap(), lichSu.toList(), tuyChon, lichAn)
