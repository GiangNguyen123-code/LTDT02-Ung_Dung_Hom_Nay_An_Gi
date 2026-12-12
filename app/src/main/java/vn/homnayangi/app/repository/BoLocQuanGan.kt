package vn.homnayangi.app.repository

import vn.homnayangi.app.model.*
import kotlin.math.*

object BoLocQuanGan {
    const val BAN_KINH_MET = 5_000.0
    /** Khoảng cách đường thẳng theo công thức Haversine, không phải chiều dài đường đi. */
    fun khoangCachMet(viDo: Double, kinhDo: Double, viDoDich: Double, kinhDoDich: Double): Double {
        val leViDo = Math.toRadians(viDoDich - viDo)
        val leKinhDo = Math.toRadians(kinhDoDich - kinhDo)
        val heSo = sin(leViDo / 2).pow(2) + cos(Math.toRadians(viDo)) *
            cos(Math.toRadians(viDoDich)) * sin(leKinhDo / 2).pow(2)
        return 6_371_008.8 * 2 * atan2(sqrt(heSo.coerceIn(0.0, 1.0)), sqrt((1 - heSo).coerceIn(0.0, 1.0)))
    }
    /** Lấy tối đa ba quán thật gần nhất trong 5 km, không bổ sung quán minh họa. */
    fun loc(cacQuan: List<DiaDiemQuan>, viDo: Double, kinhDo: Double, tuKhoa: String): KetQuaQuanMo {
        val ganDay = cacQuan.filter { it.ten.isNotBlank() && it.viDo.isFinite() && it.kinhDo.isFinite() &&
            it.viDo in -90.0..90.0 && it.kinhDo in -180.0..180.0 }.distinctBy { it.id }
            .map { QuanTheoKhoangCach(it, khoangCachMet(viDo, kinhDo, it.viDo, it.kinhDo)) }
            .filter { it.met <= BAN_KINH_MET }.sortedBy { it.met }
        val tuKhoaChuan = chuanHoa(tuKhoa)
        val cacTu = tuKhoaChuan.split(' ').filter { it.isNotBlank() }
        val khop = if (cacTu.isEmpty()) ganDay else ganDay.filter { muc ->
            val thongTin = (listOf(muc.quan.ten) + muc.quan.tenVaLoaiKhac).map(::chuanHoa)
            thongTin.any { " $tuKhoaChuan " in " $it " }
        }
        if (khop.isNotEmpty()) return KetQuaQuanMo(khop.take(3), true)

        // Tên món trong ứng dụng có thể dài hơn tên trên biển hiệu, ví dụ Phở bò tái.
        val cumMon = cacTu.take(2).takeIf { cacTu.size > 2 }?.joinToString(" ")
        val ganKhop = if (cumMon == null) emptyList() else ganDay.filter { muc ->
            (listOf(muc.quan.ten) + muc.quan.tenVaLoaiKhac).any { " $cumMon " in " " + chuanHoa(it) + " " }
        }
        if (ganKhop.isNotEmpty()) return KetQuaQuanMo(ganKhop.take(3), false)

        val quanAn = ganDay.filterNot { it.quan.loai in setOf("cafe", "ice_cream") }
        return KetQuaQuanMo(quanAn.ifEmpty { ganDay }.take(3), false)
    }

    private fun chuanHoa(noiDung: String) = boDau(noiDung)
        .replace(kyTuPhanCach, " ").trim()

    private val kyTuPhanCach = Regex("[^a-z0-9]+")
}
