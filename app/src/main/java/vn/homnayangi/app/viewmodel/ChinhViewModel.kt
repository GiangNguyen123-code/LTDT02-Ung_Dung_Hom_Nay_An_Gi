package vn.homnayangi.app.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import vn.homnayangi.app.model.*
import vn.homnayangi.app.repository.GoiYMon
import vn.homnayangi.app.repository.KhoUngDung
import java.time.LocalDate

/** Giữ trạng thái và nhận thao tác UI; không giữ Activity, View hay Context. */
class ChinhViewModel(private val khoDuLieu: KhoUngDung) : ViewModel() {
    private val trangThaiNoiBo = MutableLiveData(taoTrangThai())
    val trangThai: LiveData<TrangThaiUngDung> = trangThaiNoiBo
    val duLieu get() = trangThaiNoiBo.value!!.duLieu
    val thanhVien get() = trangThaiNoiBo.value!!.thanhVien
    val taiKhoan get() = trangThaiNoiBo.value!!.taiKhoan
    val idThanhVien get() = khoDuLieu.idThanhVien
    var thoiTiet: ThoiTiet
        get() = khoDuLieu.thoiTiet
        set(giaTri) { khoDuLieu.thoiTiet = giaTri }

    var daMoUngDung = false
        private set
    var idMonChoViTri: String? = null
    var tuKhoa = ""
    var loaiChonNhanh: String? = null
    var loaiYeuThich: String? = null
    var cachSapXep = CachSapXep.PHO_BIEN
    var boLocMon = BoLocMon()
    var cheDoQuay = CheDoQuay.NGAU_NHIEN
    var banNhapMon = MonNhap()

    // Giữ trạng thái bộ lọc và tab các màn hình qua xoay máy.
    var tabBanBe = 0
    var tuKhoaBan = ""
    var ngayThucDon = LocalDate.now().dayOfWeek.value - 1
    var tuKhoaMonQuanTri = ""
    var loaiMonQuanTri = "Tất cả"
    var trangThaiMonQuanTri: TrangThaiMon? = null
    var tuKhoaTaiKhoanQuanTri = ""
    var tabTaiKhoanQuanTri = 0
    var trangThaiDanhGiaQuanTri = TrangThaiDanhGia.BI_BAO_CAO
    var tuKhoaQuanQuanTri = ""
    var soNgayThongKeQuanTri = 7

    private fun taoTrangThai(): TrangThaiUngDung {
        val duLieu = khoDuLieu.duLieu
        val thanhVien = khoDuLieu.thanhVien.taoBanChup()
        return TrangThaiUngDung(DuLieuHienThi(duLieu.daChaoMung, duLieu.cacMon.toList(),
            duLieu.cacQuan.toList(), duLieu.cacTaiKhoan.toList(), duLieu.cacLoai.toList(),
            duLieu.cacNhan.toList(), duLieu.cacThanhVien.mapValues { it.value.taoBanChup() },
            duLieu.danhGia.toList(), duLieu.cacBaiChiaSe.toList()), thanhVien, khoDuLieu.taiKhoan)
    }
    private fun <Kieu> thayDoi(thaoTac: () -> Kieu): Kieu {
        val ketQua = thaoTac()
        trangThaiNoiBo.value = taoTrangThai()
        return ketQua
    }
    fun lamMoiTrangThai() { trangThaiNoiBo.value = taoTrangThai() }
    fun timMon(id: String?) = khoDuLieu.timMon(id)
    fun timQuan(id: String?) = khoDuLieu.timQuan(id)
    fun monDuocXem() = khoDuLieu.monDuocXem()
    fun tinhSao(mon: MonAn) = khoDuLieu.tinhSao(mon)
    fun doiYeuThich(id: String) = thayDoi { khoDuLieu.doiYeuThich(id) }
    fun luuLuotQuay(mon: MonAn, cheDo: CheDoQuay) = thayDoi { khoDuLieu.luuLuotQuay(mon, cheDo) }
    fun nhapLuotQuayKhach(cacId: Set<String>) = thayDoi { khoDuLieu.nhapLuotQuayKhach(cacId) }
    fun chonMonThayThe(idLuot: String, mon: MonAn) = thayDoi { khoDuLieu.chonMonThayThe(idLuot, mon) }
    fun danhDauDaAn(idLuot: String) = thayDoi { khoDuLieu.danhDauDaAn(idLuot) }
    fun capNhatMon(mon: MonAn) = thayDoi { khoDuLieu.capNhatMon(mon) }
    fun xoaMon(idMon: String) = thayDoi { khoDuLieu.xoaMon(idMon) }
    fun xoaMonRieng(idMon: String) = thayDoi { khoDuLieu.xoaMonRieng(idMon) }
    fun luuQuan(quan: QuanAn) = thayDoi { khoDuLieu.luuQuan(quan) }
    fun xoaQuan(idQuan: String) = thayDoi { khoDuLieu.xoaQuan(idQuan) }
    fun doiTenLoai(cu: String, ten: String) = thayDoi { khoDuLieu.doiTenLoai(cu, ten) }
    fun doiTenNhan(cu: String, ten: String) = thayDoi { khoDuLieu.doiTenNhan(cu, ten) }
    fun xoaLoai(loai: String) = thayDoi { khoDuLieu.xoaLoai(loai) }
    fun xoaNhan(nhan: String) = thayDoi { khoDuLieu.xoaNhan(nhan) }
    fun banDaKetNoi() = khoDuLieu.banDaKetNoi()
    fun loiMoi() = khoDuLieu.loiMoi()
    fun loiMoiDaGui() = khoDuLieu.loiMoiDaGui()
    fun huyLoiMoiDaGui(idNguoiNhan: String) = thayDoi { khoDuLieu.huyLoiMoiDaGui(idNguoiNhan) }
    fun huyKetBan(idBan: String) = thayDoi { khoDuLieu.huyKetBan(idBan) }
    fun ketBanBangId(idTaiKhoan: String) = thayDoi { khoDuLieu.ketBanBangId(idTaiKhoan) }
    fun traLoiLoiMoi(id: String, dongY: Boolean) = thayDoi { khoDuLieu.traLoiLoiMoi(id, dongY) }
    fun cuocBinhChonCuaToi() = khoDuLieu.cuocBinhChonCuaToi()
    fun taoBinhChon(tieuDe: String, cacIdBan: Set<String>, cacIdMon: Set<String>, nhieuLuaChon: Boolean) = thayDoi { khoDuLieu.taoBinhChon(tieuDe, cacIdBan, cacIdMon, nhieuLuaChon) }
    fun boPhieu(idBinhChon: String, daChon: Set<String>) = thayDoi { khoDuLieu.boPhieu(idBinhChon, daChon) }
    fun chotBinhChon(idBinhChon: String, idMonThang: String) = thayDoi { khoDuLieu.chotBinhChon(idBinhChon, idMonThang) }
    fun xoaBinhChon(idBinhChon: String) = thayDoi { khoDuLieu.xoaBinhChon(idBinhChon) }
    fun dongBoTuCloud(idToi: String, duLieuCloud: DuLieuBanBeCloud) = thayDoi { khoDuLieu.dongBoTuCloud(idToi, duLieuCloud) }
    fun chiaSe(mon: MonAn, banBe: List<BanBe>, tinNhan: String, idLuotQuay: String? = null) = thayDoi { khoDuLieu.chiaSe(mon, banBe, tinNhan, idLuotQuay) }
    fun hopThuDen() = khoDuLieu.hopThuDen()
    fun hopThuGui() = khoDuLieu.hopThuGui()
    fun lichSuChiaSeVoiBan(idBan: String) = khoDuLieu.lichSuChiaSeVoiBan(idBan)
    fun capNhatTuyChon(tuyChon: TuyChon) = thayDoi { khoDuLieu.capNhatTuyChon(tuyChon) }
    fun hoanTatChaoMung() = thayDoi { khoDuLieu.hoanTatChaoMung() }
    fun themDanhMuc(laNhan: Boolean, ten: String) = thayDoi { khoDuLieu.themDanhMuc(laNhan, ten) }
    fun luuDanhGia(mon: MonAn, soSao: Int, noiDung: String) = thayDoi { khoDuLieu.luuDanhGia(mon, soSao, noiDung) }
    fun baoCaoDanhGia(id: String) = thayDoi { khoDuLieu.baoCaoDanhGia(id) }
    fun duyetDanhGia(id: String) = thayDoi { khoDuLieu.duyetDanhGia(id) }
    fun xoaDanhGia(id: String) = thayDoi { khoDuLieu.xoaDanhGia(id) }
    fun dangNhap(email: String, matKhau: String) = thayDoi { khoDuLieu.dangNhap(email, matKhau) }
    fun dangKy(ten: String, email: String, matKhau: String) = thayDoi { khoDuLieu.dangKy(ten, email, matKhau) }
    fun datLaiMatKhau(email: String, maKhoiPhuc: String, matKhauMoi: String) = thayDoi { khoDuLieu.datLaiMatKhau(email, maKhoiPhuc, matKhauMoi) }
    fun doiMatKhau(matKhauCu: String, matKhauMoi: String) = thayDoi { khoDuLieu.doiMatKhau(matKhauCu, matKhauMoi) }
    fun capNhatTaiKhoan(taiKhoan: TaiKhoan) = thayDoi { khoDuLieu.capNhatTaiKhoan(taiKhoan) }
    fun xoaTaiKhoan(id: String) = thayDoi { khoDuLieu.xoaTaiKhoan(id) }
    fun coDuLieuKhach() = khoDuLieu.coDuLieuKhach()
    fun nhapDuLieuKhach() = thayDoi { khoDuLieu.nhapDuLieuKhach() }
    fun batDauPhienMoi() = thayDoi { khoDuLieu.batDauPhienMoi(); daMoUngDung = true }
    fun dangXuat() = thayDoi { khoDuLieu.dangXuat() }
    fun dangNhapQuanTri(email: String, matKhau: String, ghiNho: Boolean) = thayDoi { khoDuLieu.dangNhapQuanTri(email, matKhau, ghiNho) }
    fun laQuanTri() = khoDuLieu.laQuanTri()
    fun giaHanQuanTri() = thayDoi { khoDuLieu.giaHanQuanTri() }
    fun thoatQuanTri() = thayDoi { khoDuLieu.thoatQuanTri() }
    fun taoLichAn(ngayDauTuan: LocalDate) = thayDoi { khoDuLieu.taoLichAn(ngayDauTuan) }

    fun locDanhMuc(tuKhoa: String, loaiMon: String?, thoiTiet: ThoiTiet?, boLocMon: BoLocMon, cachSapXep: CachSapXep) =
        GoiYMon.locDanhMuc(khoDuLieu, tuKhoa, loaiMon, thoiTiet, boLocMon, cachSapXep)
    fun tapMonQuay(cheDo: CheDoQuay) = GoiYMon.tapMonQuay(khoDuLieu, cheDo)
    fun chonMonQuay(cheDo: CheDoQuay, truocDo: String?) = GoiYMon.chonMonQuay(khoDuLieu, cheDo, truocDo)
    fun monThayThe(mon: MonAn, cheDo: CheDoQuay) = GoiYMon.monThayThe(khoDuLieu, mon, cheDo)
    fun traLoiChat(nhapLieu: String, idMonCu: String?) = GoiYMon.traLoiChat(khoDuLieu, nhapLieu, idMonCu)
}
