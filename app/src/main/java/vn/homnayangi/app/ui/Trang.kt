package vn.homnayangi.app.ui

import com.google.gson.annotations.SerializedName

enum class Trang {
    @SerializedName("WELCOME") CHAO_MUNG,
    @SerializedName("HOME") TRANG_CHU,
    @SerializedName("EXPLORE") KHAM_PHA,
    @SerializedName("WEATHER") THOI_TIET,
    @SerializedName("FILTER") BO_LOC,
    @SerializedName("DETAIL") CHI_TIET,
    @SerializedName("MAP") BAN_DO,
    @SerializedName("RESULT") KET_QUA,
    @SerializedName("GRAB") DAT_QUA_GRAB,
    @SerializedName("FAVORITES") YEU_THICH,
    @SerializedName("SETTINGS") CA_NHAN,
    @SerializedName("PROFILE") HO_SO,
    @SerializedName("LOGIN") DANG_NHAP,
    @SerializedName("SIGNUP") DANG_KY,
    @SerializedName("RESET") KHOI_PHUC,
    @SerializedName("ADD_BASIC") THEM_MON,
    @SerializedName("ADD_WEATHER") THEM_THOI_TIET,
    @SerializedName("ADD_DONE") THEM_XONG,
    @SerializedName("CONTRIBUTIONS") MON_CUA_TOI,
    @SerializedName("FRIENDS") BAN_BE,
    @SerializedName("FRIEND_HISTORY") LICH_SU_BAN_BE,
    @SerializedName("SHARE") CHIA_SE,
    @SerializedName("SHARED") DA_CHIA_SE,
    @SerializedName("POLL") BINH_CHON,
    @SerializedName("POLL_CREATE") TAO_BINH_CHON,
    @SerializedName("PLAN") THUC_DON,
    @SerializedName("STATS") THONG_KE,
    @SerializedName("HISTORY") LICH_SU,
    @SerializedName("AI_SETTINGS") CAI_DAT_TRO_LY,
    @SerializedName("ADMIN_LOGIN") QUAN_TRI_DANG_NHAP,
    @SerializedName("ADMIN_HOME") QUAN_TRI_TONG_QUAN,
    @SerializedName("ADMIN_DISHES") QUAN_TRI_MON,
    @SerializedName("ADMIN_EDIT") QUAN_TRI_SUA_MON,
    @SerializedName("ADMIN_USERS") QUAN_TRI_TAI_KHOAN,
    @SerializedName("ADMIN_USER") QUAN_TRI_HO_SO,
    @SerializedName("ADMIN_REVIEWS") QUAN_TRI_DANH_GIA,
    @SerializedName("ADMIN_RESTAURANTS") QUAN_TRI_QUAN,
    @SerializedName("ADMIN_CATALOG") QUAN_TRI_DANH_MUC,
    @SerializedName("ADMIN_STATS") QUAN_TRI_THONG_KE;

    val canQuanTri get() = this >= QUAN_TRI_TONG_QUAN

    val tinhNangThanhVien: String? get() = when (this) {
        YEU_THICH -> "Yêu thích"
        THEM_MON, THEM_THOI_TIET, THEM_XONG, MON_CUA_TOI -> "Món của tôi"
        BAN_BE, LICH_SU_BAN_BE -> "Bạn bè"
        CHIA_SE, DA_CHIA_SE -> "Chia sẻ món"
        BINH_CHON, TAO_BINH_CHON -> "Nhóm ăn trưa"
        THUC_DON -> "Thực đơn tuần"
        CAI_DAT_TRO_LY -> "Thiết lập trợ lý"
        LICH_SU -> "Lịch sử quay gacha"
        THONG_KE -> "Thống kê ăn uống"
        else -> null
    }
}

/** Trạng thái từng trang để quay lại hoặc khôi phục sau khi xoay thiết bị. */
data class TrangDaMo(
    @field:SerializedName("route") val trangHienTai: Trang,
    @field:SerializedName("argument") val thamSoTrang: String = "",
    @field:SerializedName("scroll") val cuon: Int = 0,
    val dong: Int = 0,
    val leDong: Int = 0,
    val anh: Int = 0
)
