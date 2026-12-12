package vn.homnayangi.app.model

/** Hồ sơ công khai của tài khoản dùng để tìm kiếm theo ID và đồng bộ qua Firebase. */
data class HoSoCloud(
    val id: String,
    val ten: String,
    val email: String = "",
    val daKhoa: Boolean = false
)

/** Quan hệ bạn bè hoặc lời mời kết bạn đồng bộ từ Firestore. */
data class QuanHeBanCloud(
    val idNguoiGui: String,
    val idNguoiNhan: String,
    val daChapNhan: Boolean,
    val capNhatLuc: Long = 0L
) {
    /** Trả ID của người còn lại trong cặp quan hệ so với tài khoản hiện tại. */
    fun idNguoiKia(idToi: String): String? = when (idToi) {
        idNguoiGui -> idNguoiNhan
        idNguoiNhan -> idNguoiGui
        else -> null
    }
}

/** Bản chụp toàn bộ dữ liệu cụm Bạn bè nhận từ Firebase cho tài khoản đang đăng nhập. */
data class DuLieuBanBeCloud(
    val hoSoBan: List<HoSoCloud> = emptyList(),
    val quanHe: List<QuanHeBanCloud> = emptyList(),
    val baiChiaSe: List<BaiChiaSe> = emptyList(),
    val cuocBinhChon: List<CuocBinhChon> = emptyList()
)
