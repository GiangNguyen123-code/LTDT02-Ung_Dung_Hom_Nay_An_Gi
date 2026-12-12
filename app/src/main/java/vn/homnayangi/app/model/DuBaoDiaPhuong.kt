package vn.homnayangi.app.model

import com.google.gson.annotations.SerializedName
import kotlin.math.roundToInt

data class MocThoiTiet(@field:SerializedName("date") val ngay: String, @field:SerializedName("code") val ma: Int, @field:SerializedName("high") val caoNhat: Double, @field:SerializedName("low") val thapNhat: Double? = null) {
    val thoiTietMon: ThoiTiet get() = when {
        ma in 51..67 || ma in 80..82 || ma in 95..99 -> ThoiTiet.MUA
        caoNhat < 22 || ma in 71..77 || ma in 85..86 -> ThoiTiet.SE_LANH
        ma in 0..1 || caoNhat >= 30 -> ThoiTiet.NANG
        else -> ThoiTiet.BAT_KY
    }

    val tinhTrang: String get() = when (ma) {
        0 -> "Trời quang"
        1, 2 -> "Ít mây"
        3 -> "Nhiều mây"
        45, 48 -> "Sương mù"
        in 51..57 -> "Mưa phùn"
        in 61..67 -> "Có mưa"
        in 71..77 -> "Có tuyết"
        in 80..82 -> "Mưa rào"
        85, 86 -> "Mưa tuyết"
        in 95..99 -> "Có dông"
        else -> "Thời tiết địa phương"
    }

    val nhietDo: String
        get() = thapNhat?.let { "${it.roundToInt()}–${caoNhat.roundToInt()}°C" } ?: "${caoNhat.roundToInt()}°C"
}

data class DuBaoDiaPhuong(
    @field:SerializedName("current") val hienTai: MocThoiTiet,
    @field:SerializedName("days") val cacNgay: List<MocThoiTiet>
)

