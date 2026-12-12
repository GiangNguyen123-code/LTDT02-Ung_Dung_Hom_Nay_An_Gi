package vn.homnayangi.app.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import vn.homnayangi.app.model.*
import vn.homnayangi.app.repository.KhoBanBeCloud

data class TrangThaiBanBeCloud(
    val coFirebase: Boolean = false,
    val dangKetNoi: Boolean = false,
    val daDongBo: Boolean = false,
    val dangXuLy: Boolean = false,
    val loiDongBo: String? = null,
    val phienCapNhat: Long = 0L
)

/** Quản lý đồng bộ Firebase realtime và các thao tác mạng cho cụm Bạn bè. */
class BanBeViewModel(private val khoBanBe: KhoBanBeCloud) : ViewModel() {
    private val trangThaiNoiBo = MutableLiveData(TrangThaiBanBeCloud(coFirebase = khoBanBe.coFirebase))
    val trangThai: LiveData<TrangThaiBanBeCloud> = trangThaiNoiBo

    private var idTaiKhoanDangDongBo: String? = null
    private var capNhatTrangThaiChinh: (() -> Unit)? = null

    /** Bắt đầu đồng bộ Firebase khi tài khoản đăng nhập, hoặc dừng nếu đăng xuất. */
    fun dongBoTaiKhoan(taiKhoan: TaiKhoan?, khiCoThayDoi: () -> Unit) {
        capNhatTrangThaiChinh = khiCoThayDoi
        if (taiKhoan == null) {
            dungDongBo()
            return
        }
        if (!khoBanBe.coFirebase) {
            idTaiKhoanDangDongBo = taiKhoan.id
            trangThaiNoiBo.value = TrangThaiBanBeCloud(coFirebase = false)
            return
        }
        if (idTaiKhoanDangDongBo == taiKhoan.id && trangThaiNoiBo.value?.daDongBo == true) {
            dayHoSo(taiKhoan)
            return
        }
        idTaiKhoanDangDongBo = taiKhoan.id
        trangThaiNoiBo.value = TrangThaiBanBeCloud(coFirebase = true, dangKetNoi = true)
        viewModelScope.launch {
            val ketQuaHoSo = khoBanBe.dayHoSo(taiKhoan)
            if (idTaiKhoanDangDongBo != taiKhoan.id) return@launch
            ketQuaHoSo.onFailure { loi ->
                trangThaiNoiBo.value = trangThaiNoiBo.value?.copy(
                    dangKetNoi = false,
                    loiDongBo = loi.message
                )
            }
            khoBanBe.batDauLangNghe(
                idToi = taiKhoan.id,
                khiCoDuLieu = { duLieuCloud ->
                    if (idTaiKhoanDangDongBo != taiKhoan.id) return@batDauLangNghe
                    viewModelScope.launch {
                        if (idTaiKhoanDangDongBo != taiKhoan.id) return@launch
                        khoBanBe.khoUngDung.dongBoTuCloud(taiKhoan.id, duLieuCloud)
                        capNhatTrangThaiChinh?.invoke()
                        val cu = trangThaiNoiBo.value ?: TrangThaiBanBeCloud(coFirebase = true)
                        trangThaiNoiBo.value = cu.copy(
                            dangKetNoi = false,
                            daDongBo = true,
                            loiDongBo = null,
                            phienCapNhat = cu.phienCapNhat + 1
                        )
                    }
                },
                khiLoi = { thongDiep ->
                    if (idTaiKhoanDangDongBo != taiKhoan.id) return@batDauLangNghe
                    viewModelScope.launch {
                        val cu = trangThaiNoiBo.value ?: TrangThaiBanBeCloud(coFirebase = true)
                        trangThaiNoiBo.value = cu.copy(dangKetNoi = false, loiDongBo = thongDiep)
                    }
                }
            )
        }
    }

    /** Cập nhật lại hồ sơ công khai khi người dùng đổi tên hoặc Admin khóa/mở khóa tài khoản. */
    fun dayHoSo(taiKhoan: TaiKhoan) {
        if (!khoBanBe.coFirebase) return
        viewModelScope.launch { khoBanBe.dayHoSo(taiKhoan) }
    }

    fun dungDongBo() {
        idTaiKhoanDangDongBo = null
        khoBanBe.dungLangNghe()
        trangThaiNoiBo.value = TrangThaiBanBeCloud(coFirebase = khoBanBe.coFirebase)
    }

    fun guiLoiMoiKetBan(idDich: String, khiXong: (String?) -> Unit) = chayThaoTac {
        val loi = khoBanBe.guiLoiMoiKetBan(idDich)
        capNhatTrangThaiChinh?.invoke()
        khiXong(loi)
    }

    fun traLoiLoiMoi(idNguoiGui: String, dongY: Boolean, khiXong: (String?) -> Unit) = chayThaoTac {
        val loi = khoBanBe.traLoiLoiMoi(idNguoiGui, dongY)
        capNhatTrangThaiChinh?.invoke()
        khiXong(loi)
    }

    fun huyLoiMoiDaGui(idNguoiNhan: String, khiXong: (String?) -> Unit) = chayThaoTac {
        val loi = khoBanBe.huyLoiMoiDaGui(idNguoiNhan)
        capNhatTrangThaiChinh?.invoke()
        khiXong(loi)
    }

    fun huyKetBan(idBan: String, khiXong: (String?) -> Unit) = chayThaoTac {
        val loi = khoBanBe.huyKetBan(idBan)
        capNhatTrangThaiChinh?.invoke()
        khiXong(loi)
    }

    fun chiaSe(
        mon: MonAn,
        banBe: List<BanBe>,
        tinNhan: String,
        idLuotQuay: String?,
        khiXong: (BaiChiaSe?, String?) -> Unit
    ) = chayThaoTac {
        val (bai, loi) = khoBanBe.chiaSe(mon, banBe, tinNhan, idLuotQuay)
        capNhatTrangThaiChinh?.invoke()
        khiXong(bai, loi)
    }

    fun taoBinhChon(
        tieuDe: String,
        cacIdBan: Set<String>,
        cacIdMon: Set<String>,
        nhieuLuaChon: Boolean,
        khiXong: (CuocBinhChon?, String?) -> Unit
    ) = chayThaoTac {
        val (binhChon, loi) = khoBanBe.taoBinhChon(tieuDe, cacIdBan, cacIdMon, nhieuLuaChon)
        capNhatTrangThaiChinh?.invoke()
        khiXong(binhChon, loi)
    }

    fun boPhieu(idBinhChon: String, daChon: Set<String>, khiXong: (Boolean, String?) -> Unit) = chayThaoTac {
        val (thanhCong, loi) = khoBanBe.boPhieu(idBinhChon, daChon)
        capNhatTrangThaiChinh?.invoke()
        khiXong(thanhCong, loi)
    }

    fun chotBinhChon(idBinhChon: String, idMonThang: String, khiXong: (Boolean, String?) -> Unit) = chayThaoTac {
        val (thanhCong, loi) = khoBanBe.chotBinhChon(idBinhChon, idMonThang)
        capNhatTrangThaiChinh?.invoke()
        khiXong(thanhCong, loi)
    }

    fun xoaBinhChon(idBinhChon: String, khiXong: (String?) -> Unit) = chayThaoTac {
        val loi = khoBanBe.xoaBinhChon(idBinhChon)
        capNhatTrangThaiChinh?.invoke()
        khiXong(loi)
    }

    private fun chayThaoTac(tacVu: suspend () -> Unit) {
        val hienTai = trangThaiNoiBo.value ?: TrangThaiBanBeCloud(coFirebase = khoBanBe.coFirebase)
        if (hienTai.dangXuLy) return
        trangThaiNoiBo.value = hienTai.copy(dangXuLy = true)
        viewModelScope.launch {
            try {
                tacVu()
            } catch (loi: CancellationException) {
                throw loi
            } finally {
                val moiNhat = trangThaiNoiBo.value ?: TrangThaiBanBeCloud(coFirebase = khoBanBe.coFirebase)
                trangThaiNoiBo.value = moiNhat.copy(dangXuLy = false)
            }
        }
    }

    override fun onCleared() {
        khoBanBe.dungLangNghe()
        super.onCleared()
    }
}
