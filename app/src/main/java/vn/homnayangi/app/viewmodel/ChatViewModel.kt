package vn.homnayangi.app.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import vn.homnayangi.app.network.TinLichSuChat
import vn.homnayangi.app.repository.KhoChatAI

data class TinChat(
    val so: Long,
    val chu: String,
    val gui: Boolean,
    val mon: String? = null,
    val tuGemini: Boolean = false
)

data class TrangThaiChat(
    val cacTin: List<TinChat> = emptyList(),
    val dangTraLoi: Boolean = false,
    val coGemini: Boolean = false,
    val lanCuoiDungAI: Boolean = false
)

/** Quản lý phiên hội thoại Măm Măm và gọi Gemini AI trong viewModelScope. */
class ChatViewModel(private val khoChat: KhoChatAI) : ViewModel() {
    private val trangThaiNoiBo = MutableLiveData(TrangThaiChat(coGemini = khoChat.coGemini))
    val trangThai: LiveData<TrangThaiChat> = trangThaiNoiBo

    var taiKhoan: String? = null
        private set
    var monCuoi: String? = null
        private set
    var banNhap: String = ""
    var soTiep: Long = 0L
        private set

    private var tacVu: Job? = null

    fun damBaoPhien(idThanhVien: String, loiChao: String) {
        val hienTai = trangThaiNoiBo.value ?: TrangThaiChat(coGemini = khoChat.coGemini)
        if (taiKhoan != idThanhVien || hienTai.cacTin.isEmpty()) {
            tacVu?.cancel()
            taiKhoan = idThanhVien
            monCuoi = null
            banNhap = ""
            soTiep = 0L
            val tinChao = TinChat(soTiep++, loiChao, gui = false)
            trangThaiNoiBo.value = TrangThaiChat(
                cacTin = listOf(tinChao),
                dangTraLoi = false,
                coGemini = khoChat.coGemini,
                lanCuoiDungAI = false
            )
        }
    }

    fun khoiPhuc(
        idThanhVien: String,
        idMonCu: String?,
        noiDungNhap: String,
        soTiepTheo: Long,
        cacTin: List<TinChat>
    ) {
        if (cacTin.isEmpty()) return
        tacVu?.cancel()
        taiKhoan = idThanhVien
        monCuoi = idMonCu
        banNhap = noiDungNhap
        soTiep = soTiepTheo.coerceAtLeast((cacTin.maxOfOrNull { it.so } ?: -1L) + 1L)
        trangThaiNoiBo.value = TrangThaiChat(
            cacTin = cacTin,
            dangTraLoi = false,
            coGemini = khoChat.coGemini,
            lanCuoiDungAI = cacTin.lastOrNull { !it.gui }?.tuGemini == true
        )
    }

    fun gui(noiDung: String) {
        val chuTin = noiDung.trim().take(240)
        val hienTai = trangThaiNoiBo.value ?: return
        if (chuTin.isEmpty() || hienTai.dangTraLoi) return

        val lichSuTruoc = hienTai.cacTin.drop(1).map { TinLichSuChat(it.chu, it.gui) }
        val tinNguoiDung = TinChat(soTiep++, chuTin, gui = true)
        val dsDangCho = catGon(hienTai.cacTin + tinNguoiDung)
        banNhap = ""
        trangThaiNoiBo.value = hienTai.copy(cacTin = dsDangCho, dangTraLoi = true)

        val phienHienTai = taiKhoan
        val idMonTruoc = monCuoi
        tacVu?.cancel()
        tacVu = viewModelScope.launch {
            try {
                val phanHoi = khoChat.traLoi(chuTin, idMonTruoc, lichSuTruoc)
                if (taiKhoan != phienHienTai) return@launch
                phanHoi.mon?.let { monCuoi = it.id }
                val tinDap = TinChat(soTiep++, phanHoi.noiDung, gui = false, mon = phanHoi.mon?.id, tuGemini = phanHoi.dungAI)
                val trangThaiMoi = trangThaiNoiBo.value ?: return@launch
                trangThaiNoiBo.value = trangThaiMoi.copy(
                    cacTin = catGon(trangThaiMoi.cacTin + tinDap),
                    dangTraLoi = false,
                    lanCuoiDungAI = phanHoi.dungAI
                )
            } catch (loi: CancellationException) {
                throw loi
            } catch (_: Exception) {
                if (taiKhoan != phienHienTai) return@launch
                val trangThaiMoi = trangThaiNoiBo.value ?: return@launch
                val tinLoi = TinChat(
                    soTiep++,
                    "Măm Măm chưa phản hồi được lúc này. Bạn thử gửi lại nhé.",
                    gui = false
                )
                trangThaiNoiBo.value = trangThaiMoi.copy(
                    cacTin = catGon(trangThaiMoi.cacTin + tinLoi),
                    dangTraLoi = false,
                    lanCuoiDungAI = false
                )
            }
        }
    }

    private fun catGon(danhSach: List<TinChat>): List<TinChat> {
        if (danhSach.size <= 41) return danhSach
        return listOf(danhSach.first()) + danhSach.takeLast(40)
    }
}
