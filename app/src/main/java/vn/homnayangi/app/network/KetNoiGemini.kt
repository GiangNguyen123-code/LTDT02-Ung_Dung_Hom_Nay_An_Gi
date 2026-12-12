package vn.homnayangi.app.network

import android.util.Log
import org.json.JSONObject
import vn.homnayangi.app.BuildConfig
import java.net.HttpURLConnection
import java.net.URL

/** Lớp gọi Gemini API dùng chung cho tìm quán và trợ lý chat Măm Măm. */
internal object KetNoiGemini {
    private const val THE_LOG = "KetNoiGemini"
    private const val MAY_CHU = "generativelanguage.googleapis.com"
    private val modelMacDinh = listOf(
        "models/gemini-2.5-flash-lite",
        "models/gemini-2.5-flash",
        "models/gemini-2.0-flash"
    )

    @Volatile
    private var modelDaLuu: String? = null

    val daCauHinh: Boolean get() = BuildConfig.GEMINI_API_KEY.isNotBlank()

    /** Gửi payload JSON tới Gemini API, tự thử các model ứng viên và luôn đóng kết nối. */
    fun goiTaoNoiDung(
        bodyJson: String,
        connectTimeoutMs: Int = 5_000,
        readTimeoutMs: Int = 10_000,
        soModelToiDa: Int = 3
    ): String? {
        val apiKey = BuildConfig.GEMINI_API_KEY.trim()
        if (apiKey.isBlank()) return null

        val bodyBytes = bodyJson.toByteArray(Charsets.UTF_8)
        val danhSachModel = try {
            val luu = modelDaLuu
            val ungVien = layDanhSachModelUngVien(apiKey, connectTimeoutMs, soModelToiDa)
                .ifEmpty { modelMacDinh }
            (listOfNotNull(luu) + ungVien).distinct().take(soModelToiDa)
        } catch (loi: Exception) {
            ghiLoi("Không lấy được danh sách model: ${loi.message}")
            (listOfNotNull(modelDaLuu) + modelMacDinh).distinct().take(soModelToiDa)
        }

        for (tenModel in danhSachModel) {
            var ketNoi: HttpURLConnection? = null
            try {
                ghiNhatKy("Thử model: $tenModel")
                val url = URL("https://$MAY_CHU/v1beta/$tenModel:generateContent?key=$apiKey")
                ketNoi = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = connectTimeoutMs
                    readTimeout = readTimeoutMs
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                ketNoi.outputStream.use { it.write(bodyBytes) }
                val maPhanHoi = ketNoi.responseCode
                ghiNhatKy("Model $tenModel -> HTTP $maPhanHoi")

                if (maPhanHoi == HttpURLConnection.HTTP_OK) {
                    modelDaLuu = tenModel
                    return ketNoi.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                }

                val loiMayChu = ketNoi.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ghiLoi("Bỏ qua $tenModel (HTTP $maPhanHoi): ${loiMayChu?.take(200)}")
                if (modelDaLuu == tenModel) modelDaLuu = null
                if (maPhanHoi == 401 || maPhanHoi == 403) break
            } catch (loi: Exception) {
                ghiLoi("Model $tenModel lỗi/quá hạn: ${loi.message}")
                if (modelDaLuu == tenModel) modelDaLuu = null
            } finally {
                ketNoi?.disconnect()
            }
        }
        return null
    }

    /** Trích nội dung văn bản từ JSON phản hồi của Gemini, loại bỏ khung markdown nếu có. */
    internal fun trichVanBanPhanHoi(responseText: String): String? {
        val goc = runCatching { JSONObject(responseText) }.getOrNull() ?: return null
        val cacUngVien = goc.optJSONArray("candidates") ?: return null
        if (cacUngVien.length() == 0) return null
        val noiDung = cacUngVien.optJSONObject(0)?.optJSONObject("content") ?: return null
        val cacPhan = noiDung.optJSONArray("parts") ?: return null
        val vanBan = buildString {
            for (i in 0 until cacPhan.length()) {
                val phan = cacPhan.optJSONObject(i)?.optString("text").orEmpty()
                if (phan.isNotEmpty()) append(phan)
            }
        }.trim()
        if (vanBan.isEmpty()) return null
        return boKhungMarkdown(vanBan)
    }

    internal fun boKhungMarkdown(vanBan: String): String {
        val sach = vanBan.trim()
        if (!sach.startsWith("```")) return sach
        val boDau = sach.substringAfter('\n', sach.removePrefix("```json").removePrefix("```"))
        return boDau.removeSuffix("```").trim()
    }

    private fun layDanhSachModelUngVien(apiKey: String, timeoutMs: Int, toiDa: Int): List<String> {
        var ketNoi: HttpURLConnection? = null
        try {
            val url = URL("https://$MAY_CHU/v1beta/models?key=$apiKey")
            ketNoi = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
            }
            if (ketNoi.responseCode != HttpURLConnection.HTTP_OK) return emptyList()
            val vanBan = ketNoi.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val danhSach = JSONObject(vanBan).optJSONArray("models") ?: return emptyList()

            val nhomLite = mutableListOf<String>()
            val nhomFlashOnDinh = mutableListOf<String>()
            val nhomConLai = mutableListOf<String>()

            for (i in 0 until danhSach.length()) {
                val muc = danhSach.optJSONObject(i) ?: continue
                val ten = muc.optString("name")
                val hoTro = muc.optJSONArray("supportedGenerationMethods")?.toString().orEmpty()
                if (!hoTro.contains("generateContent")) continue
                if (ten.contains("tts", true) || ten.contains("image", true) ||
                    ten.contains("audio", true) || ten.contains("embedding", true) ||
                    ten.contains("thinking", true)
                ) continue

                when {
                    ten.contains("flash-lite", true) -> nhomLite.add(ten)
                    ten.contains("flash", true) && !ten.contains("preview", true) && !ten.contains("exp", true) ->
                        nhomFlashOnDinh.add(ten)
                    ten.contains("gemini", true) -> nhomConLai.add(ten)
                }
            }
            return (nhomLite.reversed() + nhomFlashOnDinh.reversed() + nhomConLai.reversed()).take(toiDa)
        } finally {
            ketNoi?.disconnect()
        }
    }

    private fun ghiNhatKy(thongDiep: String) {
        if (BuildConfig.DEBUG) Log.d(THE_LOG, thongDiep)
    }

    private fun ghiLoi(thongDiep: String) {
        if (BuildConfig.DEBUG) Log.e(THE_LOG, thongDiep)
    }
}
