package vn.homnayangi.app.network

import org.json.JSONArray
import org.json.JSONObject
import vn.homnayangi.app.model.MonAn
import vn.homnayangi.app.model.ThoiTiet
import vn.homnayangi.app.model.TuyChon
import vn.homnayangi.app.model.dinhDangTien
import vn.homnayangi.app.model.tiengViet

data class TinLichSuChat(val noiDung: String, val laNguoiDung: Boolean)

data class KetQuaChatAI(val noiDung: String, val idMon: String? = null)

/** Kết nối Gemini API để tư vấn món ăn tự nhiên dựa trên danh mục và hồ sơ người dùng. */
object NguonChatAI {
    val daCauHinh: Boolean get() = KetNoiGemini.daCauHinh

    fun traLoi(
        yeuCau: String,
        danhSachMon: List<MonAn>,
        diemSaoTheoId: Map<String, Double>,
        thoiTiet: ThoiTiet,
        tuyChon: TuyChon,
        khauVi: Set<String>,
        idMonCu: String?,
        lichSu: List<TinLichSuChat>
    ): KetQuaChatAI? {
        if (!daCauHinh || yeuCau.isBlank()) return null

        val tapMon = danhSachMon.take(40)
        val tapIdHopLe = tapMon.map { it.id }.toSet()
        val prompt = taoPrompt(yeuCau, tapMon, diemSaoTheoId, thoiTiet, tuyChon, khauVi, idMonCu, lichSu)

        val body = JSONObject().apply {
            put("contents", JSONArray().put(
                JSONObject().put("parts", JSONArray().put(
                    JSONObject().put("text", prompt)
                ))
            ))
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("temperature", 0.6)
                put("maxOutputTokens", 360)
            })
        }.toString()

        val phanHoi = KetNoiGemini.goiTaoNoiDung(
            bodyJson = body,
            connectTimeoutMs = 5_000,
            readTimeoutMs = 12_000,
            soModelToiDa = 3
        ) ?: return null

        return docPhanHoi(phanHoi, tapIdHopLe)
    }

    internal fun taoPrompt(
        yeuCau: String,
        danhSachMon: List<MonAn>,
        diemSaoTheoId: Map<String, Double>,
        thoiTiet: ThoiTiet,
        tuyChon: TuyChon,
        khauVi: Set<String>,
        idMonCu: String?,
        lichSu: List<TinLichSuChat>
    ): String {
        val phongCach = when (tuyChon.kieuTraLoi) {
            "Ngắn gọn" -> "Ngắn gọn, súc tích (1–2 câu), đi thẳng vào món và giá."
            "Hài hước" -> "Vui vẻ, hóm hỉnh, dí dỏm nhưng vẫn rõ món và giá (2–3 câu)."
            else -> "Thân thiện, gần gũi, tự nhiên bằng tiếng Việt (2–3 câu)."
        }
        val nganSach = if (tuyChon.giaCaoNhat == Int.MAX_VALUE) {
            "Từ ${dinhDangTien(tuyChon.giaThapNhat)} trở lên"
        } else {
            "${dinhDangTien(tuyChon.giaThapNhat)} – ${dinhDangTien(tuyChon.giaCaoNhat)}"
        }
        val nguCanhThoiTiet = if (tuyChon.theoThoiTiet && thoiTiet != ThoiTiet.BAT_KY) {
            thoiTiet.nhan
        } else {
            "Chưa giới hạn theo thời tiết"
        }
        val monTruoc = danhSachMon.firstOrNull { it.id == idMonCu }?.let { "${it.id} (${it.ten})" } ?: "Chưa có"

        val bangMon = if (danhSachMon.isEmpty()) {
            "(Danh sách món hiện đang trống)"
        } else {
            danhSachMon.joinToString("\n") { mon ->
                val sao = diemSaoTheoId[mon.id] ?: mon.diemSao
                val saoStr = if (sao > 0) String.format(tiengViet, "%.1f★", sao) else "mới"
                val tt = mon.thoiTiet.joinToString("/") { it.nhan }
                val bua = mon.cacBua.joinToString("/")
                val diUng = mon.chatGayDiUng.joinToString("/").ifBlank { "không" }
                val nguyenLieu = mon.nguyenLieu.joinToString(", ").ifBlank { "chưa cập nhật" }
                val calo = mon.nangLuong?.let { "$it kcal" } ?: ""
                listOf(
                    "id=${mon.id}",
                    mon.ten,
                    mon.loaiMon,
                    dinhDangTien(mon.gia),
                    saoStr,
                    "thời tiết:$tt",
                    "bữa:$bua",
                    "lưu ý:$diUng",
                    "nguyên liệu:$nguyenLieu",
                    calo,
                    mon.moTa.take(90)
                ).filter { it.isNotBlank() }.joinToString(" | ")
            }
        }

        val hoiThoai = lichSu.takeLast(6).joinToString("\n") {
            val vaiTro = if (it.laNguoiDung) "Người dùng" else "Măm Măm"
            "$vaiTro: ${it.noiDung.take(200)}"
        }.ifBlank { "(Bắt đầu hội thoại mới)" }

        return """
            Bạn là Măm Măm — trợ lý chọn món ăn trong ứng dụng Android "Hôm Nay Ăn Gì?".
            Phong cách trả lời: $phongCach

            Thông tin người dùng:
            - Thời tiết hiện tại: $nguCanhThoiTiet
            - Ngân sách mặc định mỗi bữa: $nganSach
            - Điểm sao tối thiểu ưa thích: ${tuyChon.saoToiThieu}
            - Mục kiêng cữ / dị ứng: ${tuyChon.monCanTranh.joinToString(", ").ifBlank { "Không có" }}
            - Khẩu vị yêu thích: ${khauVi.joinToString(", ").ifBlank { "Chưa chọn" }}
            - Món vừa gợi ý trước đó: $monTruoc

            Danh sách món có sẵn trong ứng dụng:
            $bangMon

            Hội thoại gần đây:
            $hoiThoai

            Tin nhắn mới của người dùng:
            "$yeuCau"

            Quy tắc bắt buộc:
            1. Trả lời hoàn toàn bằng tiếng Việt, tự nhiên, hữu ích, tối đa 3 câu.
            2. Khi gợi ý món, ưu tiên chọn 1 món phù hợp nhất từ "Danh sách món có sẵn" và ghi đúng "idMon" của món đó để ứng dụng hiển thị nút "Xem món gợi ý".
            3. Tuyệt đối KHÔNG gợi ý món vi phạm mục kiêng cữ/dị ứng của người dùng; nếu người dùng muốn đổi món khác, tránh chọn lại món vừa gợi ý trước đó.
            4. Nếu người dùng chỉ chào hỏi, hỏi chung hoặc không có món nào khớp trong danh sách, vẫn trả lời lịch sự và đặt "idMon": "".
            5. Không bịa ra ID món không nằm trong danh sách. Nếu người dùng hỏi quán gần đây, nhắc họ bấm "Xem món gợi ý" rồi chọn "Tìm quán gần đây".

            Chỉ trả về JSON hợp lệ theo đúng mẫu sau, không thêm giải thích ngoài JSON:
            {"noiDung": "câu trả lời cho người dùng", "idMon": "id_mon_hoac_rong"}
        """.trimIndent()
    }

    internal fun docPhanHoi(responseText: String, tapIdHopLe: Set<String>): KetQuaChatAI? {
        val vanBan = KetNoiGemini.trichVanBanPhanHoi(responseText) ?: return null
        val json = runCatching { JSONObject(vanBan) }.getOrNull()
        if (json != null) {
            val noiDung = json.optString("noiDung").trim()
            if (noiDung.isBlank()) return null
            val idMonRaw = json.optString("idMon").trim()
            val idMon = idMonRaw.takeIf { it.isNotEmpty() && it in tapIdHopLe }
            return KetQuaChatAI(noiDung, idMon)
        }
        // Fallback an toàn nếu model trả văn bản thuần thay vì JSON
        if (vanBan.startsWith("{") || vanBan.startsWith("[")) return null
        return KetQuaChatAI(vanBan.take(600), null)
    }
}
