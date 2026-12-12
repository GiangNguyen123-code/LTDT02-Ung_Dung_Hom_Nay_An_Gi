package vn.homnayangi.app.network

import android.net.Uri
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import vn.homnayangi.app.model.*

object NguonDuBao {
    /** Lấy dự báo địa phương từ Open-Meteo. */
    fun tai(viDo: Double, kinhDo: Double): DuBaoDiaPhuong {
        // Làm tròn tọa độ đến hai chữ số thập phân trước khi gửi yêu cầu dự báo.
        val viDoLamTron = String.format(java.util.Locale.US, "%.2f", viDo)
        val kinhDoLamTron = String.format(java.util.Locale.US, "%.2f", kinhDo)
        val diaChiDuBao = Uri.parse("https://api.open-meteo.com/v1/forecast").buildUpon()
            .appendQueryParameter("latitude", viDoLamTron)
            .appendQueryParameter("longitude", kinhDoLamTron)
            .appendQueryParameter("current", "temperature_2m,weather_code")
            .appendQueryParameter("daily", "weather_code,temperature_2m_max,temperature_2m_min")
            .appendQueryParameter("forecast_days", "4")
            .appendQueryParameter("timezone", "auto")
            .build()
        val ketNoi = URL(diaChiDuBao.toString()).openConnection() as HttpURLConnection
        ketNoi.connectTimeout = 10_000
        ketNoi.readTimeout = 10_000
        try {
            return docJson(ketNoi.inputStream.bufferedReader().use { it.readText() })
        } finally {
            ketNoi.disconnect()
        }
    }

    /** Chuyển JSON dự báo thành thời tiết hiện tại và các ngày tiếp theo. */
    internal fun docJson(vanBanJson: String): DuBaoDiaPhuong {
        val nguon = JSONObject(vanBanJson)
        val hienTai = nguon.getJSONObject("current")
        val theoNgay = nguon.getJSONObject("daily")
        val cacNgayDuBao = theoNgay.getJSONArray("time")
        val cacMa = theoNgay.getJSONArray("weather_code")
        val caoNhat = theoNgay.getJSONArray("temperature_2m_max")
        val thapNhat = theoNgay.getJSONArray("temperature_2m_min")
        val cacNgay = (0 until cacNgayDuBao.length()).mapNotNull { viTriMuc ->
            val nhietDoCao = caoNhat.optDouble(viTriMuc)
            val nhietDoThap = thapNhat.optDouble(viTriMuc)
            val ma = cacMa.optInt(viTriMuc, -1)
            if (!nhietDoCao.isFinite() || !nhietDoThap.isFinite() || ma < 0) null
            else MocThoiTiet(cacNgayDuBao.getString(viTriMuc), ma, nhietDoCao, nhietDoThap)
        }
        return DuBaoDiaPhuong(
            MocThoiTiet(hienTai.getString("time").substringBefore('T'),
                hienTai.getInt("weather_code"), hienTai.getDouble("temperature_2m")),
            cacNgay
        )
    }
}
