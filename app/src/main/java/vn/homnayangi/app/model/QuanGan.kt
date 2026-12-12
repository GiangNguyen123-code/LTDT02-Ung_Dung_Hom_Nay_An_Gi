package vn.homnayangi.app.model

import android.net.Uri
import com.google.android.gms.maps.model.LatLng

enum class NguonQuan { GOOGLE, OPENSTREETMAP, AI }

/** Thông tin quán thật từ nguồn địa điểm, kèm nguồn và khoảng cách. */
data class QuanGan(
    val id: String,
    val ten: String,
    val diaChi: String?,
    val viTri: LatLng,
    val met: Float,
    val gioMo: String,
    val sao: Double?,
    val ghiNguon: List<String>,
    val nguon: NguonQuan = NguonQuan.GOOGLE
) {
    /** Tạo URL chỉ đường để mở đúng quán trên Google Maps. */
    fun lienKetChiDuong(): String =
        Uri.parse("https://www.google.com/maps/dir/").buildUpon()
            .appendQueryParameter("api", "1")
            .appendQueryParameter(
                "destination",
                if (nguon == NguonQuan.AI) "$ten, ${diaChi.orEmpty()}"
                else "${viTri.latitude},${viTri.longitude}"
            )
            .apply { if (nguon == NguonQuan.GOOGLE) appendQueryParameter("destination_place_id", id) }
            .build().toString()
}