package vn.homnayangi.app.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import vn.homnayangi.app.model.QuanGan
import vn.homnayangi.app.repository.KhoDiaDiem

data class TrangThaiTimQuan(val tuKhoa: String = "", val tam: LatLng? = null,
    val cacQuan: List<QuanGan> = emptyList(), val dangTai: Boolean = false, val loi: String? = null,
    val ghiChu: String? = null)
class TimQuanViewModel(private val khoDiaDiem: KhoDiaDiem) : ViewModel() {
    private val trangThaiNoiBo = MutableLiveData(TrangThaiTimQuan())
    val trangThai: LiveData<TrangThaiTimQuan> = trangThaiNoiBo
    private var tacVu: Job? = null
    fun timQuan(tuKhoa: String, tam: LatLng) {
        tacVu?.cancel()
        trangThaiNoiBo.value = TrangThaiTimQuan(tuKhoa, tam, dangTai = true)
        tacVu = viewModelScope.launch {
            try {
                val ketQua = khoDiaDiem.timQuan(tuKhoa, tam)
                trangThaiNoiBo.value = TrangThaiTimQuan(tuKhoa, tam, ketQua.cacQuan, ghiChu = ketQua.ghiChu)
            } catch (loi: CancellationException) { throw loi }
            catch (_: Exception) { trangThaiNoiBo.value = TrangThaiTimQuan(tuKhoa, tam,
                loi = "Chưa tải được quán gần bạn. Hãy kiểm tra mạng rồi nhấn Tìm lại.") }
        }
    }
}
