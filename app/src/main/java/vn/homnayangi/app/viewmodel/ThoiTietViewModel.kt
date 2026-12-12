package vn.homnayangi.app.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import vn.homnayangi.app.model.DuBaoDiaPhuong
import vn.homnayangi.app.repository.KhoDiaDiem

data class TrangThaiThoiTiet(val duBao: DuBaoDiaPhuong? = null, val dangTai: Boolean = false, val loi: String? = null)
class ThoiTietViewModel(private val khoDiaDiem: KhoDiaDiem) : ViewModel() {
    private val trangThaiNoiBo = MutableLiveData(TrangThaiThoiTiet())
    val trangThai: LiveData<TrangThaiThoiTiet> = trangThaiNoiBo
    var daYeuCauViTri = false
    var dangChoViTri = false
    var ngayDuBao: String? = null
    private var tacVu: Job? = null
    fun khoiPhucDuBao(duBao: DuBaoDiaPhuong?) {
        if (trangThaiNoiBo.value?.duBao == null && duBao != null) trangThaiNoiBo.value = TrangThaiThoiTiet(duBao)
    }
    fun taiDuBao(viDo: Double, kinhDo: Double) {
        tacVu?.cancel()
        trangThaiNoiBo.value = TrangThaiThoiTiet(trangThaiNoiBo.value?.duBao, dangTai = true)
        tacVu = viewModelScope.launch {
            try {
                val duBao = khoDiaDiem.taiDuBao(viDo, kinhDo)
                ngayDuBao = ngayDuBao?.takeIf { ngay -> duBao.cacNgay.any { it.ngay == ngay } }
                trangThaiNoiBo.value = TrangThaiThoiTiet(duBao)
            } catch (loi: CancellationException) { throw loi }
            catch (_: Exception) {
                trangThaiNoiBo.value = TrangThaiThoiTiet(trangThaiNoiBo.value?.duBao,
                    loi = "Chưa lấy được dự báo. Hãy kiểm tra mạng rồi thử lại.")
            }
        }
    }
}
