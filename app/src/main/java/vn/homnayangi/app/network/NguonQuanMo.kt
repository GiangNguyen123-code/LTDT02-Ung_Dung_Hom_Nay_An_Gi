package vn.homnayangi.app.network

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONException
import org.json.JSONObject
import vn.homnayangi.app.model.DiaDiemQuan
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.round

/** Đọc địa điểm OpenStreetMap qua Overpass. */
internal object NguonQuanMo {
    private val cacMayChu = listOf(
        "https://overpass.private.coffee/api/interpreter",
        "https://maps.mail.ru/osm/tools/overpass/api/interpreter",
        "https://overpass-api.de/api/interpreter"
    )

    suspend fun tai(viDo: Double, kinhDo: Double, choToiDa: Long): List<DiaDiemQuan> {
        val batDau = System.nanoTime()
        val vung = vungTim(viDo, kinhDo)
        val truyVan = """[out:json][timeout:7];nwr["amenity"~"^(restaurant|fast_food|food_court|cafe|ice_cream)$"]["name"]($vung);out tags center qt;"""
        val thamSo = URLEncoder.encode(truyVan, "UTF-8")
        return docTuCacNguon(cacMayChu) { mayChu ->
            val conLai = choToiDa - (System.nanoTime() - batDau) / 1_000_000
            if (conLai < 1_000L) throw IOException("Đã hết thời gian tải quán.")
            val ketNoi = URL("$mayChu?data=$thamSo").openConnection() as HttpURLConnection
            try {
                ketNoi.connectTimeout = (conLai / 3).coerceIn(350L, 3_500L).toInt()
                ketNoi.readTimeout = (conLai - ketNoi.connectTimeout).coerceIn(500L, 9_000L).toInt()
                ketNoi.setRequestProperty("Accept", "application/json")
                ketNoi.setRequestProperty("User-Agent", "HomNayAnGi-Android/2.2")
                val maPhanHoi = ketNoi.responseCode
                if (maPhanHoi !in 200..299) throw IOException("Overpass HTTP $maPhanHoi")
                ketNoi.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally {
                ketNoi.disconnect()
            }
        }
    }

    /** Làm tròn tâm gửi đi và tải dư để bước lọc địa phương vẫn đủ bán kính 5 km. */
    private fun vungTim(viDo: Double, kinhDo: Double): String {
        val tamVi = round(viDo * 1_000) / 1_000
        val tamKinh = round(kinhDo * 1_000) / 1_000
        val leVi = 5_300.0 / 110_500.0
        val leKinh = (leVi / cos(Math.toRadians(tamVi)).coerceAtLeast(.001)).coerceAtMost(180.0)
        val nam = floor((tamVi - leVi) * 1_000).div(1_000).coerceAtLeast(-90.0)
        val bac = ceil((tamVi + leVi) * 1_000).div(1_000).coerceAtMost(90.0)
        val tay = floor((tamKinh - leKinh) * 1_000).div(1_000)
        val dong = ceil((tamKinh + leKinh) * 1_000).div(1_000)
        fun kinhDoHopLe(giaTri: Double) = (giaTri + 540) % 360 - 180
        return String.format(
            Locale.US, "%.3f,%.3f,%.3f,%.3f",
            nam, if (leKinh == 180.0) -180.0 else kinhDoHopLe(tay),
            bac, if (leKinh == 180.0) 180.0 else kinhDoHopLe(dong)
        )
    }

    /** Phân biệt lỗi tải với danh sách rỗng và thử nguồn tiếp theo trong cả hai trường hợp. */
    internal suspend fun docTuCacNguon(
        cacNguon: List<String>,
        taiVanBan: suspend (String) -> String
    ): List<DiaDiemQuan> {
        var daNhanPhanHoiHopLe = false
        var loiCuoi: Exception? = null
        for (nguon in cacNguon) {
            currentCoroutineContext().ensureActive()
            try {
                val vanBan = taiVanBan(nguon)
                currentCoroutineContext().ensureActive()
                val cacQuan = docJson(vanBan)
                if (cacQuan.isNotEmpty()) return cacQuan
                daNhanPhanHoiHopLe = true
            } catch (loi: IOException) {
                loiCuoi = loi
            } catch (loi: JSONException) {
                loiCuoi = loi
            }
        }
        if (daNhanPhanHoiHopLe) return emptyList()
        throw IOException("Chưa tải được dữ liệu quán gần bạn.", loiCuoi)
    }

    internal fun docJson(vanBan: String): List<DiaDiemQuan> {
        val goc = JSONObject(vanBan)
        if (!goc.isNull("remark") && goc.optString("remark").isNotBlank()) {
            throw IOException("Nguồn địa điểm đang bận. Vui lòng thử lại.")
        }
        val phanTu = goc.getJSONArray("elements")
        return (0 until phanTu.length()).mapNotNull { thuTu ->
            val dong = phanTu.optJSONObject(thuTu) ?: return@mapNotNull null
            val nhan = dong.optJSONObject("tags") ?: return@mapNotNull null
            val ten = nhan.optString("name:vi").trim().ifBlank { nhan.optString("name").trim() }
            val id = dong.optLong("id", -1L)
            if (ten.isBlank() || id < 0) return@mapNotNull null
            val tam = dong.optJSONObject("center") ?: dong
            val viDo = tam.optDouble("lat", Double.NaN)
            val kinhDo = tam.optDouble("lon", Double.NaN)
            if (viDo !in -90.0..90.0 || kinhDo !in -180.0..180.0) return@mapNotNull null
            val duong = listOf(nhan.optString("addr:housenumber"), nhan.optString("addr:street"))
                .filter { it.isNotBlank() }.joinToString(" ")
            val diaChi = nhan.optString("addr:full").trim().ifBlank {
                listOf(duong, nhan.optString("addr:suburb"), nhan.optString("addr:city"))
                    .filter { it.isNotBlank() }.joinToString(", ")
            }.ifBlank { null }
            DiaDiemQuan(
                "osm:" + dong.optString("type") + ":" + id,
                ten, viDo, kinhDo, diaChi,
                nhan.optString("opening_hours").takeIf { it.isNotBlank() },
                listOf("name", "name:en", "alt_name", "cuisine").mapNotNull { khoa ->
                    nhan.optString(khoa).trim().takeIf { it.isNotBlank() }
                },
                nhan.optString("amenity")
            )
        }
    }
}
