package vn.homnayangi.app.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import vn.homnayangi.app.model.MonAn
import vn.homnayangi.app.network.NguonChatAI
import vn.homnayangi.app.network.TinLichSuChat

data class PhanHoiChat(
    val noiDung: String,
    val mon: MonAn? = null,
    val dungAI: Boolean = false
)

/** Kết nối trợ lý chat với Gemini AI và tự động dự phòng sang bộ gợi ý cục bộ khi ngoại tuyến. */
class KhoChatAI(private val khoUngDung: KhoUngDung) {
    val coGemini: Boolean get() = NguonChatAI.daCauHinh

    suspend fun traLoi(
        yeuCau: String,
        idMonCu: String?,
        lichSu: List<TinLichSuChat>
    ): PhanHoiChat {
        val tuyChon = khoUngDung.thanhVien.tuyChon
        val tatCaMon = khoUngDung.monDuocXem()
        val monHopKhauVi = GoiYMon.hopKhauVi(tatCaMon, tuyChon)
        // Đảm bảo vẫn giữ món vừa gợi ý trong ngữ cảnh nếu người dùng hỏi thêm về nó
        val monCu = tatCaMon.firstOrNull { it.id == idMonCu }
        val danhSachGuiAI = if (monCu != null && monHopKhauVi.none { it.id == monCu.id }) {
            listOf(monCu) + monHopKhauVi
        } else {
            monHopKhauVi
        }

        if (NguonChatAI.daCauHinh) {
            try {
                val diemSao = danhSachGuiAI.associate { it.id to khoUngDung.tinhSao(it) }
                val khauVi = khoUngDung.taiKhoan?.khauVi.orEmpty()
                val thoiTiet = khoUngDung.thoiTiet
                val ketQuaAI = withTimeoutOrNull(14_000L) {
                    withContext(Dispatchers.IO) {
                        NguonChatAI.traLoi(
                            yeuCau = yeuCau,
                            danhSachMon = danhSachGuiAI,
                            diemSaoTheoId = diemSao,
                            thoiTiet = thoiTiet,
                            tuyChon = tuyChon,
                            khauVi = khauVi,
                            idMonCu = idMonCu,
                            lichSu = lichSu
                        )
                    }
                }
                if (ketQuaAI != null && ketQuaAI.noiDung.isNotBlank()) {
                    val monChon = ketQuaAI.idMon?.let { id -> danhSachGuiAI.firstOrNull { it.id == id } }
                    return PhanHoiChat(ketQuaAI.noiDung, monChon, dungAI = true)
                }
            } catch (loi: CancellationException) {
                throw loi
            } catch (_: Exception) {
                /* Rơi về trợ lý cục bộ khi Gemini không khả dụng. */
            }
        }

        val duPhong = GoiYMon.traLoiChat(khoUngDung, yeuCau, idMonCu)
        return PhanHoiChat(duPhong.noiDung, duPhong.mon, dungAI = false)
    }
}
