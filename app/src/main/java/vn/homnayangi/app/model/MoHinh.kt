package vn.homnayangi.app.model

import com.google.gson.annotations.SerializedName
import java.text.Normalizer
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Các tên trong SerializedName khớp với JSON đã lưu ở các bản cũ.

enum class ThoiTiet(@field:SerializedName("label") val nhan: String, @field:SerializedName("icon") val bieuTuong: String, @field:SerializedName("hint") val goiY: String) {
    @SerializedName("RAIN") MUA("Trời mưa", "🌧️", "Các món nóng, có nước giúp bữa ăn ấm bụng hơn."),
    @SerializedName("SUN") NANG("Trời nắng", "☀️", "Ưu tiên món thanh mát, nhẹ bụng và dễ mang đi."),
    @SerializedName("COOL") SE_LANH("Se lạnh", "❄️", "Chọn món cháo, cơm nóng hoặc lẩu đậm vị."),
    @SerializedName("ANY") BAT_KY("Mọi thời tiết", "⛅", "Gợi ý món có thể thưởng thức trong mọi thời tiết.")
}

enum class HinhMon {
    PHO,
    @SerializedName("RICE") COM,
    BUN_CHA,
    BANH_MI,
    @SerializedName("SALAD") RAU_TRON
}
enum class TrangThaiMon(@field:SerializedName("label") val nhan: String) {
    @SerializedName("VISIBLE") DANG_HIEN("Đang hiển thị"),
    @SerializedName("HIDDEN") DANG_AN("Đang ẩn"),
    @SerializedName("PENDING") CHO_DUYET("Chờ duyệt"),
    @SerializedName("PRIVATE") RIENG_TU("Chỉ mình tôi")
}
enum class TrangThaiDanhGia(@field:SerializedName("label") val nhan: String) {
    @SerializedName("PENDING") CHO_DUYET("Chờ duyệt"),
    @SerializedName("APPROVED") DA_DANG("Đã đăng"),
    @SerializedName("REPORTED") BI_BAO_CAO("Bị báo cáo")
}

val tenCacNgay = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
val tenCacBua = listOf("Sáng", "Trưa", "Tối", "Khuya")
val cacKieuTraLoi = listOf("Thân thiện", "Ngắn gọn", "Hài hước")

data class MonAn(
    val id: String = "",
    @field:SerializedName("name") val ten: String = "",
    @field:SerializedName("category") val loaiMon: String = "Món nước",
    @field:SerializedName("price") val gia: Int = 0,
    @field:SerializedName("rating") val diemSao: Double = 0.0,
    @field:SerializedName("restaurantId") val idQuan: String = "",
    @field:SerializedName("minutes") val soPhut: String = "15–20",
    @field:SerializedName("country") val xuatXu: String = "Việt Nam",
    @field:SerializedName("portions") val khauPhan: Int = 1,
    @field:SerializedName("description") val moTa: String = "",
    @field:SerializedName("ingredients") val nguyenLieu: List<String> = emptyList(),
    @field:SerializedName("allergens") val chatGayDiUng: Set<String> = emptySet(),
    @field:SerializedName("weather") val thoiTiet: Set<ThoiTiet> = setOf(ThoiTiet.BAT_KY),
    @field:SerializedName("meals") val cacBua: Set<String> = setOf("Trưa", "Tối"),
    @field:SerializedName("tags") val cacNhan: Set<String> = emptySet(),
    @field:SerializedName("art") val hinhMinhHoa: HinhMon = HinhMon.PHO,
    @field:SerializedName("photo") val anh: String? = null,
    @field:SerializedName("calories") val nangLuong: Int? = null,
    @field:SerializedName("owner") val chuSoHuu: String? = null,
    @field:SerializedName("status") val trangThai: TrangThaiMon = TrangThaiMon.DANG_HIEN
)

data class QuanAn(
    val id: String,
    @field:SerializedName("name") val ten: String,
    @field:SerializedName("address") val diaChi: String,
    @field:SerializedName("hours") val gioMo: String,
    @field:SerializedName("distance") val khoangCach: Double? = null,
    @field:SerializedName("rating") val diemSao: Double = 0.0
)

data class TaiKhoan(
    val id: String,
    @field:SerializedName("name") val ten: String,
    val email: String,
    @field:SerializedName("joinedAt") val ngayThamGia: Long,
    @field:SerializedName("password") val matKhau: String? = null,
    @field:SerializedName("recovery") val maKhoiPhuc: String? = null,
    @field:SerializedName("locked") val daKhoa: Boolean = false,
    @field:SerializedName("tastes") val khauVi: Set<String> = emptySet(),
    @field:SerializedName("lastLogin") val lanDangNhap: Long = 0
)

data class BanBe(
    val id: String,
    @field:SerializedName("name") val ten: String,
    val email: String,
    @field:SerializedName("activity") val hoatDong: String,
    @field:SerializedName("invited") val daMoi: Boolean = false
)

data class BaiChiaSe(
    val id: String,
    @field:SerializedName("dishId") val idMon: String,
    @field:SerializedName("dishName") val tenMon: String,
    @field:SerializedName("author") val idNguoiViet: String,
    @field:SerializedName("authorName") val tenNguoiViet: String,
    @field:SerializedName("recipients") val nguoiNhan: List<String>,
    @field:SerializedName("message") val tinNhan: String,
    @field:SerializedName("at") val thoiDiem: Long,
    @field:SerializedName("spinId") val idLuotQuay: String? = null
)

data class LuotQuay(
    val id: String,
    @field:SerializedName("dishId") val idMon: String,
    @field:SerializedName("name") val ten: String,
    @field:SerializedName("category") val loaiMon: String,
    @field:SerializedName("price") val gia: Int,
    @field:SerializedName("at") val thoiDiem: Long,
    @field:SerializedName("restaurantId") val idQuan: String,
    @field:SerializedName("eatenAt") val lucDaAn: Long? = null,
    @field:SerializedName("rolledDishId") val idMonQuay: String? = null,
    @field:SerializedName("mode") val cheDo: CheDoQuay? = null
)

data class DanhGia(
    val id: String,
    @field:SerializedName("dishId") val idMon: String,
    @field:SerializedName("author") val idNguoiViet: String,
    @field:SerializedName("authorName") val tenNguoiViet: String,
    @field:SerializedName("stars") val soSao: Int,
    @field:SerializedName("text") val noiDung: String,
    @field:SerializedName("status") val trangThai: TrangThaiDanhGia = TrangThaiDanhGia.CHO_DUYET
)

data class TuyChon(
    @field:SerializedName("minPrice") val giaThapNhat: Int = 30_000,
    @field:SerializedName("maxPrice") val giaCaoNhat: Int = 100_000,
    @field:SerializedName("minStars") val saoToiThieu: Double = 0.0,
    @field:SerializedName("exclusions") val monCanTranh: Set<String> = emptySet(),
    @field:SerializedName("answerStyle") val kieuTraLoi: String = cacKieuTraLoi.first(),
    @field:SerializedName("weatherAware") val theoThoiTiet: Boolean = true,
    @field:SerializedName("learnHistory") val hocTuLichSu: Boolean = true,
    @field:SerializedName("smartReminder") val nhacThongMinh: Boolean = false,
    @field:SerializedName("lunchReminder") val nhacBuaTrua: Boolean = false,
    @field:SerializedName("voice") val giongNoi: Boolean = false
)

data class LoiMoiKetBan(
    @field:SerializedName("senderId") val idNguoiGui: String,
    @field:SerializedName("recipientId") val idNguoiNhan: String
)

data class MonBinhChon(
    val id: String,
    @field:SerializedName("name") val ten: String,
    @field:SerializedName("price") val gia: Int,
    @field:SerializedName("portions") val khauPhan: Int
)

data class CuocBinhChon(
    val id: String,
    @field:SerializedName("title") val tieuDe: String,
    @field:SerializedName("creatorId") val idNguoiTao: String,
    @field:SerializedName("participants") val nguoiThamGia: Set<String>,
    @field:SerializedName("dishes") val cacMon: List<MonBinhChon>,
    @field:SerializedName("allowMultiple") val choChonNhieu: Boolean,
    @field:SerializedName("expiresAt") val lucHetHan: Long,
    @field:SerializedName("votes") val phieuChon: Map<String, Set<String>> = emptyMap(),
    @field:SerializedName("winnerId") val idMonThang: String? = null
) {
    /** Kiểm tra cuộc bình chọn chưa chốt và còn thời gian. */
    fun dangMo(lucNay: Long = System.currentTimeMillis()) = idMonThang == null && lucNay < lucHetHan
    /** Đếm số người bỏ phiếu cho món được truyền vào. */
    fun dem(idMon: String) = phieuChon.values.count { idMon in it }
    /** Lấy tất cả món có số phiếu cao nhất. */
    fun cacMonDanDau(): List<MonBinhChon> {
        val caoNhat = cacMon.maxOfOrNull { dem(it.id) } ?: return emptyList()
        return cacMon.filter { dem(it.id) == caoNhat }
    }
}

data class LichAnTuan(
    @field:SerializedName("weekOf") val ngayDauTuan: String,
    @field:SerializedName("dishIds") val cacIdMon: List<String>
)

data class DuLieuThanhVien(
    @field:SerializedName("favorites") val yeuThich: MutableMap<String, Long> = linkedMapOf(),
    @field:SerializedName("history") val lichSu: MutableList<LuotQuay> = mutableListOf(),
    @field:SerializedName("acceptedFriends") val banDaDongY: MutableSet<String> = mutableSetOf(),
    @field:SerializedName("rejectedFriends") val banDaTuChoi: MutableSet<String> = mutableSetOf(),
    @field:SerializedName("preferences") var tuyChon: TuyChon = TuyChon(),
    @field:SerializedName("plan") var lichAn: LichAnTuan? = null
)

data class DuLieuUngDung(
    @field:SerializedName("onboarded") var daChaoMung: Boolean = false,
    @field:SerializedName("activeAccount") var idTaiKhoanDangDung: String? = null,
    @field:SerializedName("dishes") val cacMon: MutableList<MonAn> = mutableListOf(),
    @field:SerializedName("restaurants") val cacQuan: MutableList<QuanAn> = mutableListOf(),
    @field:SerializedName("accounts") val cacTaiKhoan: MutableList<TaiKhoan> = mutableListOf(),
    @field:SerializedName("categories") val cacLoai: MutableList<String> = mutableListOf(),
    @field:SerializedName("tags") val cacNhan: MutableList<String> = mutableListOf(),
    @field:SerializedName("members") val cacThanhVien: MutableMap<String, DuLieuThanhVien> = mutableMapOf(),
    @field:SerializedName("reviews") val danhGia: MutableList<DanhGia> = mutableListOf(),
    @field:SerializedName("shares") val cacBaiChiaSe: MutableList<BaiChiaSe> = mutableListOf(),
    @field:SerializedName("groupPolls") val cacCuocBinhChon: MutableList<CuocBinhChon> = mutableListOf(),
    @field:SerializedName("friendRequests") val cacLoiMoi: MutableList<LoiMoiKetBan> = mutableListOf(),
    @field:SerializedName("schemaVersion") var phienBanDuLieu: Int = 0
)

enum class CheDoQuay(@field:SerializedName("label") val nhan: String) {
    @SerializedName("RANDOM") NGAU_NHIEN("Ngẫu nhiên"),
    @SerializedName("BUDGET") NGAN_SACH("Theo ngân sách"),
    @SerializedName("WEATHER") THOI_TIET("Theo thời tiết")
}

enum class CachSapXep(@field:SerializedName("label") val nhan: String) {
    @SerializedName("POPULAR") PHO_BIEN("Phổ biến"),
    @SerializedName("PRICE") GIA_THAP("Giá thấp trước"),
    @SerializedName("RATING") SAO_CAO("Đánh giá cao")
}

data class BoLocMon(
    @field:SerializedName("minPrice") val giaThapNhat: Int = 0,
    @field:SerializedName("maxPrice") val giaCaoNhat: Int = Int.MAX_VALUE,
    @field:SerializedName("categories") val cacLoai: Set<String> = emptySet(),
    @field:SerializedName("minRating") val diemToiThieu: Double = 0.0
) {
    /** Kiểm tra có tiêu chí nào khác bộ lọc mặc định. */
    fun daLoc() = this != BoLocMon()
}

val tiengViet = Locale.forLanguageTag("vi-VN")
private val mauNgay = DateTimeFormatter.ofPattern("dd/MM/yyyy", tiengViet)
/** Định dạng số tiền Việt Nam đến đơn vị đồng. */
fun dinhDangTien(giaTri: Long): String = NumberFormat.getIntegerInstance(tiengViet).format(giaTri) + "đ"
/** Định dạng số tiền Việt Nam đến đơn vị đồng. */
fun dinhDangTien(giaTri: Int) = dinhDangTien(giaTri.toLong())
/** Đổi thời điểm lưu thành ngày theo múi giờ thiết bị. */
fun dinhDangNgay(thoiDiem: Long): String =
    Instant.ofEpochMilli(thoiDiem).atZone(ZoneId.systemDefault()).format(mauNgay)

/** Chuẩn hóa chữ thường và bỏ dấu để so khớp khi tìm kiếm. */
fun boDau(giaTri: String): String = Normalizer
    .normalize(giaTri.lowercase(tiengViet).replace('đ', 'd'), Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "").trim()

/** Lấy chữ đầu của tối đa hai từ cuối trong tên hiển thị. */
fun chuCaiDau(ten: String): String = ten.trim().split(Regex("\\s+"))
    .filter { it.isNotEmpty() }.takeLast(2).joinToString("") { it.first().uppercase(tiengViet) }

/** Chọn ảnh minh họa mặc định theo loại món. */
fun hinhTheoLoai(loaiMon: String): HinhMon = when (boDau(loaiMon)) {
    "com & mi", "com" -> HinhMon.COM
    "banh mi", "an vat" -> HinhMon.BANH_MI
    "healthy", "do chay", "mon nhe" -> HinhMon.RAU_TRON
    "do nuong" -> HinhMon.BUN_CHA
    else -> HinhMon.PHO
}
