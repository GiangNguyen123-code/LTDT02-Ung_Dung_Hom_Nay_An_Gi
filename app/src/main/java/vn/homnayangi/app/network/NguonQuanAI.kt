package vn.homnayangi.app.network

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class QuanGoiYAI(
    val tenQuan: String,
    val diaChi: String,
    val gioMoCua: String,
    val dangMoCua: Boolean,
    val viDo: Double = 0.0,
    val kinhDo: Double = 0.0
)

object NguonQuanAI {
    fun timQuanTheoMon(
        tenMon: String,
        viDo: Double,
        kinhDo: Double,
        khuVuc: String = ""
    ): List<QuanGoiYAI> {
        if (!KetNoiGemini.daCauHinh) return emptyList()

        val gioHienTai = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val moTaViTri = if (khuVuc.isNotBlank()) "$khuVuc (tọa độ $viDo, $kinhDo)" else "tọa độ $viDo, $kinhDo"
        val prompt = """
            Người dùng đang ở $moTaViTri, lúc $gioHienTai.
            Gợi ý tối đa 3 quán ăn có thật bán "$tenMon" nằm trong bán kính 5 km quanh vị trí trên.
            Nếu không chắc chắn có quán thật trong bán kính 5 km, trả về mảng rỗng [].
            Chỉ trả về mảng JSON đúng định dạng: [{"tenQuan":"","diaChi":"","gioMoCua":"06:30 - 21:00","dangMoCua":true,"viDo":16.0678,"kinhDo":108.2208}]
        """.trimIndent()

        val body = JSONObject().apply {
            put("contents", JSONArray().put(
                JSONObject().put("parts", JSONArray().put(
                    JSONObject().put("text", prompt)
                ))
            ))
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("maxOutputTokens", 512)
            })
        }.toString()

        val responseText = KetNoiGemini.goiTaoNoiDung(
            bodyJson = body,
            connectTimeoutMs = 5_000,
            readTimeoutMs = 9_000,
            soModelToiDa = 3
        ) ?: return emptyList()

        return runCatching { docDanhSachQuan(responseText) }.getOrDefault(emptyList())
    }

    internal fun docDanhSachQuan(responseText: String): List<QuanGoiYAI> {
        val jsonText = KetNoiGemini.trichVanBanPhanHoi(responseText) ?: return emptyList()
        val mangQuan = JSONArray(jsonText)
        val ketQua = mutableListOf<QuanGoiYAI>()
        for (i in 0 until mangQuan.length()) {
            val item = mangQuan.optJSONObject(i) ?: continue
            val ten = item.optString("tenQuan").trim()
            if (ten.isBlank()) continue
            ketQua.add(
                QuanGoiYAI(
                    tenQuan = ten,
                    diaChi = item.optString("diaChi").trim(),
                    gioMoCua = item.optString("gioMoCua").trim(),
                    dangMoCua = item.optBoolean("dangMoCua", true),
                    viDo = item.optDouble("viDo", 0.0),
                    kinhDo = item.optDouble("kinhDo", 0.0)
                )
            )
        }
        return ketQua
    }
}
