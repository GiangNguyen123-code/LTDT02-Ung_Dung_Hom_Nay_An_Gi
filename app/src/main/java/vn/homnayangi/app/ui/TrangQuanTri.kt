package vn.homnayangi.app.ui

import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import vn.homnayangi.app.ManHinhChinh
import vn.homnayangi.app.R
import vn.homnayangi.app.model.ThongTinMau
import vn.homnayangi.app.model.TrangThaiMon
import vn.homnayangi.app.model.QuanAn
import vn.homnayangi.app.model.TrangThaiDanhGia
import vn.homnayangi.app.model.LuotQuay
import vn.homnayangi.app.model.dinhDangNgay
import vn.homnayangi.app.model.tenCacNgay
import vn.homnayangi.app.model.chuCaiDau
import vn.homnayangi.app.model.dinhDangTien
import vn.homnayangi.app.model.boDau
import vn.homnayangi.app.databinding.ScreenPageBinding
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

class TrangQuanTri(private val manHinh: ManHinhChinh) {
    private val giaoDien get() = manHinh.giaoDien
    private val moHinh get() = manHinh.moHinh
    private var tuKhoaMon
        get() = moHinh.tuKhoaMonQuanTri
        set(giaTri) { moHinh.tuKhoaMonQuanTri = giaTri }
    private var loaiMonDangLoc
        get() = moHinh.loaiMonQuanTri
        set(giaTri) { moHinh.loaiMonQuanTri = giaTri }
    private var trangThaiMonDangLoc
        get() = moHinh.trangThaiMonQuanTri
        set(giaTri) { moHinh.trangThaiMonQuanTri = giaTri }
    private var tuKhoaTaiKhoan
        get() = moHinh.tuKhoaTaiKhoanQuanTri
        set(giaTri) { moHinh.tuKhoaTaiKhoanQuanTri = giaTri }
    private var tabTaiKhoan
        get() = moHinh.tabTaiKhoanQuanTri
        set(giaTri) { moHinh.tabTaiKhoanQuanTri = giaTri }
    private var trangThaiDanhGiaDangLoc
        get() = moHinh.trangThaiDanhGiaQuanTri
        set(giaTri) { moHinh.trangThaiDanhGiaQuanTri = giaTri }
    private var tuKhoaQuan
        get() = moHinh.tuKhoaQuanQuanTri
        set(giaTri) { moHinh.tuKhoaQuanQuanTri = giaTri }
    private var cacNgay
        get() = moHinh.soNgayThongKeQuanTri
        set(giaTri) { moHinh.soNgayThongKeQuanTri = giaTri }

    /** Tạo khung và tiêu đề dùng chung cho trang quản trị. */
    private fun khungQuanTri(tieuDe: String, tieuDePhu: String, quayLai: Boolean = false): ScreenPageBinding =
        manHinh.trang(tieuDe, tieuDePhu, hienNutQuayLai = quayLai).also {
            it.headerActions.addView(giaoDien.nhanBoGoc("ADMIN", R.color.ink, R.color.rose), LinearLayout.LayoutParams(-2, -2).apply {
                marginStart = giaoDien.doiDpSangPx(6)
            })
        }

    /** Hiện số liệu tổng quan và lối tắt của quản trị viên. */
    fun tongQuan() {
        val monCongKhai = moHinh.duLieu.cacMon.filter { it.trangThai != TrangThaiMon.RIENG_TU }
        val soDangCho = moHinh.duLieu.danhGia.count { it.trangThai == TrangThaiDanhGia.CHO_DUYET }
        val monChoDuyet = monCongKhai.count { it.trangThai == TrangThaiMon.CHO_DUYET }
        val trang = manHinh.trang("Tổng quan", hienNutQuayLai = false, nhanDauTrang = "Xin chào, Admin")
        trang.headerActions.addView(giaoDien.nutBieuTuong(R.drawable.ic_logout, "Đăng xuất quản trị") {
            giaoDien.xacNhan("Thoát khu vực quản trị?", "Bạn sẽ trở về màn hình Cá nhân.", "Đăng xuất") {
                moHinh.thoatQuanTri()
                manHinh.chuyenTab(Trang.CA_NHAN)
            }
        })
        val cacLuotQuay = moHinh.duLieu.cacThanhVien.values.flatMap { it.lichSu }
        val homNay = cacLuotQuay.count { ngayDiaPhuong(it.thoiDiem) == LocalDate.now() }
        giaoDien.capNut(trang.body, oThongKe("Người dùng", moHinh.duLieu.cacTaiKhoan.size, "Tài khoản trên máy") { manHinh.moTrang(Trang.QUAN_TRI_TAI_KHOAN) },
            oThongKe("Lượt quay hôm nay", homNay, "Dữ liệu từ nhật ký") { manHinh.moTrang(Trang.QUAN_TRI_THONG_KE) }, leTren = 0)
        giaoDien.capNut(trang.body, oThongKe("Món ăn", monCongKhai.size, "$monChoDuyet món chờ duyệt") {
            trangThaiMonDangLoc = null
            manHinh.moTrang(Trang.QUAN_TRI_MON)
        }, oThongKe("Đánh giá chờ duyệt", soDangCho, "Cần xử lý") {
            trangThaiDanhGiaDangLoc = TrangThaiDanhGia.CHO_DUYET
            manHinh.moTrang(Trang.QUAN_TRI_DANH_GIA)
        })
        val bieuDo = giaoDien.khungNoiDung(trang.body, "Lượt quay 7 ngày qua")
        veBieuDoCot(bieuDo, cacLuotQuay, 7)
        giaoDien.capNut(trang.body, giaoDien.nut("+ Thêm món", KieuNut.NEN_HONG) { manHinh.moNhapMon(quanTri = true) },
            giaoDien.nut("Quản lý quán", KieuNut.NEN_HONG) { manHinh.moTrang(Trang.QUAN_TRI_QUAN) })
        giaoDien.xepDoc(trang.body, giaoDien.nut("Danh mục & nhãn", KieuNut.CO_VIEN) { manHinh.moTrang(Trang.QUAN_TRI_DANH_MUC) }, 8)
        giaoDien.mucNoiDung(trang.body, "Món được quay nhiều nhất", "Xem thống kê") { manHinh.moTrang(Trang.QUAN_TRI_THONG_KE) }
        val hangDau = cacLuotQuay.groupingBy { it.ten }.eachCount().entries.sortedByDescending { it.value }.take(3)
        if (hangDau.isEmpty()) giaoDien.xepDoc(trang.body, giaoDien.chuPhu("Chưa có lượt quay."), 5)
        hangDau.forEachIndexed { thuTu, (ten, tongSo) ->
            giaoDien.khungNoiDung(trang.body, (thuTu + 1).toString() + ". " + ten, "$tongSo lượt quay", leTren = 8)
        }
    }

    /** Mở danh sách món để tìm, lọc và chỉnh sửa. */
    fun quanLyMon() {
        val tapMuc = moHinh.duLieu.cacMon.filter { it.trangThai != TrangThaiMon.RIENG_TU }
        val soDangCho = tapMuc.count { it.trangThai == TrangThaiMon.CHO_DUYET }
        val trang = khungQuanTri("Quản lý món ăn", tapMuc.size.toString() + " món · " + soDangCho + " chờ duyệt")
        val timKiem = giaoDien.oNhap(trang.body, "Tìm món ăn", tuKhoaMon, leTren = 0, gioiHan = 75)
        val cacNhan = listOf("Tất cả", "Chờ duyệt", "Hiển thị", "Đang ẩn")
        val cacTrangThai = listOf(null, TrangThaiMon.CHO_DUYET, TrangThaiMon.DANG_HIEN, TrangThaiMon.DANG_AN)
        val danhSach = giaoDien.cot()
        val cacLoai = moHinh.duLieu.cacLoai
        if (loaiMonDangLoc !in cacLoai) loaiMonDangLoc = "Tất cả"
        /** Nạp lại các món theo từ khóa, loại và trạng thái. */
        fun hienDanhSach() {
            danhSach.removeAllViews()
            val tuKhoa = boDau(tuKhoaMon)
            val timTrung = tapMuc.filter { mon ->
                (trangThaiMonDangLoc == null || mon.trangThai == trangThaiMonDangLoc) &&
                    (loaiMonDangLoc == "Tất cả" || mon.loaiMon == loaiMonDangLoc) &&
                    (tuKhoa.isEmpty() || tuKhoa in boDau(mon.ten + " " + mon.loaiMon))
            }
            if (timTrung.isEmpty()) giaoDien.hienTrangTrong(danhSach, "Không có món phù hợp", "Đổi trạng thái, danh mục hoặc từ khóa tìm kiếm.")
            for (mon in timTrung) {
                val hang = giaoDien.dong().also { giaoDien.datLeTrong(it, 10, 9) }
                val anh = android.widget.ImageView(manHinh)
                giaoDien.ganAnhMon(anh, mon)
                hang.addView(anh, LinearLayout.LayoutParams(giaoDien.doiDpSangPx(60), giaoDien.doiDpSangPx(61)))
                val noiDung = giaoDien.cot()
                giaoDien.xepDoc(noiDung, giaoDien.taoChu(mon.ten, 14, DoDamChu.DAM))
                giaoDien.xepDoc(noiDung, giaoDien.chuPhu(mon.loaiMon + " · " + dinhDangTien(mon.gia), 11), 3)
                giaoDien.xepDoc(noiDung, giaoDien.taoChu(mon.trangThai.nhan, 11, DoDamChu.DAM_VUA,
                    if (mon.trangThai == TrangThaiMon.DANG_HIEN) R.color.green else R.color.accent), 3)
                giaoDien.chiaNgang(hang, noiDung, 9)
                hang.addView(giaoDien.nut(if (mon.trangThai == TrangThaiMon.CHO_DUYET) "Xem & duyệt" else "Sửa", KieuNut.CHU) {
                    manHinh.moNhapMon(mon, quanTri = true)
                })
                giaoDien.xepDoc(danhSach, giaoDien.the(hang, banKinh = 15).apply {
                    setOnClickListener { manHinh.moNhapMon(mon, quanTri = true) }
                }, 8)
            }
        }
        giaoDien.xepDoc(trang.body, giaoDien.cacTheChon(cacNhan, setOf(cacNhan[cacTrangThai.indexOf(trangThaiMonDangLoc).coerceAtLeast(0)]), true, true) {
            trangThaiMonDangLoc = cacTrangThai.getOrNull(cacNhan.indexOf(it.firstOrNull()))
            hienDanhSach()
        }, 8)
        giaoDien.capNut(trang.body, giaoDien.nut(loaiMonDangLoc + " ▾", KieuNut.CO_VIEN) {
            val tuyChon = listOf("Tất cả") + cacLoai
            giaoDien.chon("Lọc theo danh mục", tuyChon) {
                loaiMonDangLoc = tuyChon[it]
                manHinh.veLai()
            }
        }, giaoDien.nut("+ Thêm món") { manHinh.moNhapMon(quanTri = true) }, leTren = 4)
        giaoDien.xepDoc(trang.body, danhSach)
        timKiem.input.doAfterTextChanged { tuKhoaMon = it.toString(); hienDanhSach() }
        hienDanhSach()
    }

    /** Mở danh sách để tìm và quản lý tài khoản. */
    fun quanLyTaiKhoan() {
        val nguoiDung = moHinh.duLieu.cacTaiKhoan
        val trang = khungQuanTri("Quản lý người dùng", nguoiDung.size.toString() + " tài khoản")
        val timKiem = giaoDien.oNhap(trang.body, "Tìm theo tên, ID hoặc email", tuKhoaTaiKhoan, leTren = 0, gioiHan = 80)
        val cacTab = listOf("Tất cả", "Hoạt động", "Bị khóa (" + nguoiDung.count { it.daKhoa } + ")", "Mới")
        val danhSach = giaoDien.cot()
        /** Lọc tài khoản theo từ khóa và trạng thái đang chọn. */
        fun hienDanhSach() {
            danhSach.removeAllViews()
            val tuKhoa = boDau(tuKhoaTaiKhoan)
            val timTrung = nguoiDung.filter { taiKhoan ->
                (tuKhoa.isEmpty() || tuKhoa in boDau(taiKhoan.ten + " " + taiKhoan.id + " " + taiKhoan.email)) && when (tabTaiKhoan) {
                    1 -> !taiKhoan.daKhoa
                    2 -> taiKhoan.daKhoa
                    3 -> ngayDiaPhuong(taiKhoan.ngayThamGia) >= LocalDate.now().minusDays(6)
                    else -> true
                }
            }
            if (timTrung.isEmpty()) giaoDien.hienTrangTrong(danhSach, "Không có tài khoản phù hợp", "Kiểm tra bộ lọc và từ khóa.")
            for (taiKhoan in timTrung) {
                val dong = giaoDien.dong().also { giaoDien.datLeTrong(it, 11, 9) }
                dong.addView(giaoDien.anhDaiDien(chuCaiDau(taiKhoan.ten), 44))
                val nguoi = giaoDien.cot()
                giaoDien.xepDoc(nguoi, giaoDien.taoChu(taiKhoan.ten, 16, DoDamChu.DAM))
                giaoDien.xepDoc(nguoi, giaoDien.chuPhu(taiKhoan.email, 13), 3)
                giaoDien.xepDoc(nguoi, giaoDien.chuPhu("ID: " + taiKhoan.id, 12), 3)
                giaoDien.xepDoc(nguoi, giaoDien.taoChu(if (taiKhoan.daKhoa) "Bị khóa" else "Hoạt động", 11, DoDamChu.DAM_VUA,
                    if (taiKhoan.daKhoa) R.color.accent else R.color.green), 3)
                giaoDien.chiaNgang(dong, nguoi, 10)
                dong.addView(giaoDien.taoAnh(R.drawable.ic_chevron, R.color.accent), LinearLayout.LayoutParams(giaoDien.doiDpSangPx(18), giaoDien.doiDpSangPx(18)))
                giaoDien.xepDoc(danhSach, giaoDien.the(dong, banKinh = 16).apply { setOnClickListener { manHinh.moTrang(Trang.QUAN_TRI_HO_SO, taiKhoan.id) } }, 9)
            }
        }
        giaoDien.xepDoc(trang.body, giaoDien.cacTheChon(cacTab, setOf(cacTab[tabTaiKhoan]), true, true) {
            tabTaiKhoan = cacTab.indexOf(it.firstOrNull()).coerceAtLeast(0)
            hienDanhSach()
        }, 8)
        giaoDien.xepDoc(trang.body, danhSach, 2)
        timKiem.input.doAfterTextChanged { tuKhoaTaiKhoan = it.toString(); hienDanhSach() }
        hienDanhSach()
    }

    /** Hiện hồ sơ cùng thao tác khóa hoặc xóa tài khoản. */
    fun hoSoTaiKhoan(id: String) {
        val trang = khungQuanTri("Chi tiết người dùng", "Thông tin và trạng thái tài khoản", quayLai = true)
        val nguoiDung = moHinh.duLieu.cacTaiKhoan.firstOrNull { it.id == id }
        if (nguoiDung == null) {
            giaoDien.hienTrangTrong(trang.body, "Không tìm thấy tài khoản", "Tài khoản có thể đã được xóa.", "Về danh sách") { manHinh.quayLai() }
            return
        }
        val dauTrang = giaoDien.cot().apply { gravity = Gravity.CENTER_HORIZONTAL }
        giaoDien.datLeTrong(dauTrang, 14, 16)
        dauTrang.addView(giaoDien.anhDaiDien(chuCaiDau(nguoiDung.ten), 68, R.color.surface, R.color.accent))
        giaoDien.xepDoc(dauTrang, giaoDien.taoChu(nguoiDung.ten, 22, DoDamChu.RAT_DAM).apply { gravity = Gravity.CENTER }, 8)
        giaoDien.xepDoc(dauTrang, giaoDien.chuPhu(nguoiDung.email).apply { gravity = Gravity.CENTER }, 4)
        dauTrang.addView(giaoDien.nhanBoGoc(if (nguoiDung.daKhoa) "Bị khóa" else "Hoạt động",
            if (nguoiDung.daKhoa) R.color.accent else R.color.green, if (nguoiDung.daKhoa) R.color.rose else R.color.green_soft),
            LinearLayout.LayoutParams(-2, -2).apply { topMargin = giaoDien.doiDpSangPx(8) })
        giaoDien.xepDoc(trang.body, giaoDien.the(dauTrang, R.color.surface))
        giaoDien.xepDoc(trang.body, giaoDien.theHanhDong("ID tài khoản", nguoiDung.id, R.drawable.ic_person) {
            manHinh.saoChep(nguoiDung.id, "ID tài khoản")
        }, 8)
        val thanhVien = moHinh.duLieu.cacThanhVien[id]
        val hang = giaoDien.dong().apply { gravity = Gravity.TOP }
        giaoDien.chiaNgang(hang, oThongKe("Lượt quay", thanhVien?.lichSu?.size ?: 0))
        giaoDien.chiaNgang(hang, oThongKe("Yêu thích", thanhVien?.yeuThich?.size ?: 0), 6)
        giaoDien.chiaNgang(hang, oThongKe("Lượt chia sẻ", moHinh.duLieu.cacBaiChiaSe.count { it.idNguoiViet == id }), 6)
        giaoDien.xepDoc(trang.body, hang, 10)
        val thongTin = giaoDien.khungNoiDung(trang.body, "Thông tin tài khoản")
        dongThongTin(thongTin, "Ngày tham gia", dinhDangNgay(nguoiDung.ngayThamGia))
        dongThongTin(thongTin, "Đăng nhập bằng", "Email")
        dongThongTin(thongTin, "Hoạt động gần nhất", if (nguoiDung.lanDangNhap == 0L) "Chưa đăng nhập" else dinhDangNgay(nguoiDung.lanDangNhap))
        dongThongTin(thongTin, "Vai trò", "Người dùng")
        val hanhDong = if (nguoiDung.daKhoa) "Mở khóa" else "Khóa tài khoản"
        giaoDien.xepDoc(trang.body, giaoDien.nut(hanhDong) {
            val ghiChu = if (nguoiDung.daKhoa) nguoiDung.ten + " sẽ đăng nhập được sau khi mở khóa."
            else nguoiDung.ten + " sẽ không thể đăng nhập cho đến khi bạn mở khóa lại."
            giaoDien.xacNhan(if (nguoiDung.daKhoa) "Mở khóa tài khoản này?" else "Khóa tài khoản này?", ghiChu, hanhDong) {
                val dangDangNhap = moHinh.taiKhoan?.id == nguoiDung.id
                val daCapNhat = nguoiDung.copy(daKhoa = !nguoiDung.daKhoa)
                moHinh.capNhatTaiKhoan(daCapNhat)
                manHinh.moHinhBanBe.dayHoSo(daCapNhat)
                if (dangDangNhap) {
                    manHinh.moHinhBanBe.dungDongBo()
                    manHinh.dongBoNhacBua()
                }
                manHinh.veLai()
            }
        }, 15)
        giaoDien.xepDoc(trang.body, giaoDien.nut("Xóa tài khoản", KieuNut.CO_VIEN) {
            giaoDien.xacNhan("Xóa tài khoản của " + nguoiDung.ten + "?", "Thao tác sẽ xóa hồ sơ, món riêng tư và nhật ký trên thiết bị này.", "Xóa tài khoản") {
                val dangDangNhap = moHinh.taiKhoan?.id == nguoiDung.id
                moHinh.duLieu.cacMon.filter { it.chuSoHuu == nguoiDung.id && it.trangThai != TrangThaiMon.DANG_HIEN }.forEach { manHinh.anhMon.xoaAnh(it.anh) }
                moHinh.xoaTaiKhoan(nguoiDung.id)
                if (dangDangNhap) {
                    manHinh.moHinhBanBe.dungDongBo()
                    manHinh.dongBoNhacBua()
                }
                manHinh.quayLai()
            }
        }, 8)
    }

    /** Thêm một dòng nhãn và giá trị vào phần thông tin. */
    private fun dongThongTin(khungCha: LinearLayout, nhan: String, giaTri: String) {
        val dong = giaoDien.dong().apply { gravity = Gravity.TOP }
        giaoDien.chiaNgang(dong, giaoDien.chuPhu(nhan, 12))
        giaoDien.chiaNgang(dong, giaoDien.taoChu(giaTri, 13, DoDamChu.DAM_VUA), 6)
        giaoDien.xepDoc(khungCha, dong, 8)
    }

    /** Mở danh sách đánh giá để quản trị viên duyệt hoặc xóa. */
    fun quanLyDanhGia() {
        val dangCho = moHinh.duLieu.danhGia.count { it.trangThai == TrangThaiDanhGia.CHO_DUYET }
        val biBaoCao = moHinh.duLieu.danhGia.count { it.trangThai == TrangThaiDanhGia.BI_BAO_CAO }
        val trang = khungQuanTri("Kiểm duyệt đánh giá", "$dangCho chờ duyệt · $biBaoCao bị báo cáo")
        val cacCheDo = listOf(TrangThaiDanhGia.CHO_DUYET, TrangThaiDanhGia.DA_DANG, TrangThaiDanhGia.BI_BAO_CAO)
        val cacTieuDe = listOf("Chờ duyệt ($dangCho)", "Đã đăng", "Bị báo cáo ($biBaoCao)")
        val danhSach = giaoDien.cot()
        /** Nạp các đánh giá thuộc trạng thái đang chọn. */
        fun hienDanhSach() {
            danhSach.removeAllViews()
            val cacBanGhi = moHinh.duLieu.danhGia.filter { it.trangThai == trangThaiDanhGiaDangLoc }
            if (cacBanGhi.isEmpty()) giaoDien.hienTrangTrong(danhSach, "Chưa có đánh giá ở mục này", "Các đánh giá sẽ xuất hiện theo trạng thái duyệt.")
            for (baiDanhGia in cacBanGhi) {
                val theNoiDung = giaoDien.khungNoiDung(danhSach, baiDanhGia.tenNguoiViet, "Về " + (moHinh.timMon(baiDanhGia.idMon)?.ten ?: "món đã xóa"), leTren = 8)
                val sao = baiDanhGia.soSao.coerceIn(1, 5)
                giaoDien.xepDoc(theNoiDung, giaoDien.taoChu("★".repeat(sao) + "☆".repeat(5 - sao), 15, DoDamChu.DAM, R.color.gold), 4)
                giaoDien.xepDoc(theNoiDung, giaoDien.chuPhu(baiDanhGia.noiDung), 5)
                val xoa = giaoDien.nut("Xóa", KieuNut.CO_VIEN) {
                    giaoDien.xacNhan("Xóa đánh giá?", "Nội dung đánh giá sẽ được gỡ khỏi ứng dụng.", "Xóa") {
                        moHinh.xoaDanhGia(baiDanhGia.id)
                        manHinh.veLai()
                    }
                }
                if (baiDanhGia.trangThai == TrangThaiDanhGia.DA_DANG) {
                    giaoDien.xepDoc(theNoiDung, giaoDien.chuPhu("Hiển thị công khai trong chi tiết món."), 7)
                    giaoDien.xepDoc(theNoiDung, xoa, 7)
                } else {
                    giaoDien.capNut(theNoiDung, giaoDien.nut("Duyệt") {
                        moHinh.duyetDanhGia(baiDanhGia.id)
                        manHinh.veLai()
                    }, xoa, 9)
                }
            }
        }
        giaoDien.xepDoc(trang.body, giaoDien.cacTheChon(cacTieuDe, setOf(cacTieuDe[cacCheDo.indexOf(trangThaiDanhGiaDangLoc)]), true, true) {
            trangThaiDanhGiaDangLoc = cacCheDo[cacTieuDe.indexOf(it.firstOrNull()).coerceAtLeast(0)]
            hienDanhSach()
        })
        giaoDien.xepDoc(trang.body, danhSach, 4)
        hienDanhSach()
    }

    /** Hiện danh sách quán và thao tác thêm, sửa hoặc xóa. */
    fun quanLyQuan() {
        val trang = khungQuanTri("Quản lý quán ăn", moHinh.duLieu.cacQuan.size.toString() + " quán trong danh sách", quayLai = true)
        trang.headerActions.addView(giaoDien.nutBieuTuong(R.drawable.ic_plus, "Thêm quán") { moSuaQuan(null) })
        val tuKhoa = giaoDien.oNhap(trang.body, "Tìm quán ăn", tuKhoaQuan, leTren = 0, gioiHan = 80)
        val danhSach = giaoDien.cot()
        /** Nạp lại danh sách quán theo từ khóa tìm kiếm. */
        fun hienDanhSach() {
            danhSach.removeAllViews()
            val timKiem = boDau(tuKhoaQuan)
            val cacQuanGan = moHinh.duLieu.cacQuan.filter { timKiem in boDau(it.ten + " " + it.diaChi) }
            if (cacQuanGan.isEmpty()) {
                giaoDien.hienTrangTrong(danhSach, "Không có quán phù hợp", "Đổi từ khóa hoặc thêm quán mới.", "Thêm quán") { moSuaQuan(null) }
            }
            for (quan in cacQuanGan) {
                val dem = moHinh.duLieu.cacMon.count { it.idQuan == quan.id && it.trangThai != TrangThaiMon.RIENG_TU }
                giaoDien.xepDoc(danhSach, giaoDien.theHanhDong(quan.ten, quan.diaChi + "\n" + quan.gioMo + " · " + dem + " món",
                    R.drawable.ic_shop) { moSuaQuan(quan) }, 9)
            }
        }
        giaoDien.xepDoc(trang.body, danhSach)
        tuKhoa.input.doAfterTextChanged { tuKhoaQuan = it.toString(); hienDanhSach() }
        hienDanhSach()
    }

    /** Mở hộp nhập thông tin quán và lưu khi các trường hợp lệ. */
    private fun moSuaQuan(quan: QuanAn?) {
        val noiDungKhung = giaoDien.cot().also { giaoDien.datLeTrong(it, 18, 5) }
        val cuon = android.widget.ScrollView(manHinh).apply { addView(noiDungKhung) }
        val ten = giaoDien.oNhap(noiDungKhung, "Tên quán", quan?.ten.orEmpty(), gioiHan = 75)
        val diaChi = giaoDien.oNhap(noiDungKhung, "Địa chỉ", quan?.diaChi.orEmpty(), gioiHan = 145)
        val gioMo = giaoDien.oNhap(noiDungKhung, "Giờ mở cửa", quan?.gioMo.orEmpty(), gioiHan = 55)
        val khoangCach = giaoDien.oNhap(noiDungKhung, "Khoảng cách mẫu (km)", quan?.khoangCach?.toString().orEmpty(),
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL, gioiHan = 7)
        listOf(ten, diaChi, gioMo, khoangCach).forEach { o ->
            o.input.doAfterTextChanged { o.root.error = null }
        }
        val boTao = MaterialAlertDialogBuilder(manHinh).setTitle(if (quan == null) "Thêm quán ăn" else "Sửa quán ăn")
            .setView(cuon).setNegativeButton("Hủy", null).setPositiveButton("Lưu", null)
        if (quan != null) boTao.setNeutralButton("Xóa") { _, _ ->
            giaoDien.xacNhan("Xóa " + quan.ten + "?", "Các món của quán sẽ được giữ lại và bỏ liên kết với quán.", "Xóa quán") {
                moHinh.xoaQuan(quan.id)
                manHinh.veLai()
            }
        }
        val hopThoai = boTao.create()
        hopThoai.show()
        hopThoai.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val tieuDe = ten.input.text.toString().trim()
            val diaDiem = diaChi.input.text.toString().trim()
            val henGio = gioMo.input.text.toString().trim()
            val oKhoangCach = khoangCach.input.text.toString().trim()
            val km = oKhoangCach.replace(',', '.').toDoubleOrNull()
            when {
                tieuDe.length < 2 -> ten.root.error = "Nhập tên quán."
                diaDiem.isEmpty() -> diaChi.root.error = "Nhập địa chỉ."
                henGio.isEmpty() -> gioMo.root.error = "Nhập giờ mở cửa."
                oKhoangCach.isNotEmpty() && (km == null || km <= 0 || km > 999) -> khoangCach.root.error = "Nhập khoảng cách hợp lệ."
                else -> {
                    moHinh.luuQuan(QuanAn(quan?.id ?: ThongTinMau.taoId(), tieuDe, diaDiem, henGio, km, quan?.diemSao ?: 0.0))
                    hopThoai.dismiss()
                    manHinh.veLai()
                }
            }
        }
    }

    /** Hiện các loại món và nhãn có thể quản lý. */
    fun quanLyDanhMuc() {
        val trang = khungQuanTri("Danh mục & nhãn", "Sắp xếp món ăn trên ứng dụng", quayLai = true)
        /** Kiểm tra tên rồi thêm mới hoặc đổi tên một loại hay nhãn. */
        fun themTen(laNhan: Boolean, cu: String?, giaTri: String): String? {
            val tapMuc = if (laNhan) moHinh.duLieu.cacNhan else moHinh.duLieu.cacLoai
            return when {
                giaTri.length < 2 -> "Nhập tên từ 2 ký tự."
                boDau(giaTri) == "tat ca" -> "Tên này dành cho bộ lọc."
                tapMuc.any { it != cu && boDau(it) == boDau(giaTri) } -> "Tên này đã có."
                cu == null -> {
                    moHinh.themDanhMuc(laNhan, giaTri)
                    null
                }
                laNhan -> { moHinh.doiTenNhan(cu, giaTri); null }
                else -> {
                    moHinh.doiTenLoai(cu, giaTri)
                    if (manHinh.loaiChonNhanh == cu) manHinh.loaiChonNhanh = giaTri
                    if (manHinh.loaiYeuThich == cu) manHinh.loaiYeuThich = giaTri
                    if (cu in manHinh.boLocMon.cacLoai) manHinh.boLocMon = manHinh.boLocMon.copy(cacLoai = manHinh.boLocMon.cacLoai - cu + giaTri)
                    if (loaiMonDangLoc == cu) loaiMonDangLoc = giaTri
                    null
                }
            }
        }
        /** Mở hộp thoại cho phép đổi tên hoặc xóa một danh mục/nhãn hiện có. */
        fun moSuaHoacXoa(laNhan: Boolean, giaTriCu: String) {
            val tieuDe = if (laNhan) "Chỉnh sửa nhãn" else "Chỉnh sửa danh mục"
            val nhanO = if (laNhan) "Tên nhãn" else "Tên danh mục"
            val noiDungHop = giaoDien.cot().also { giaoDien.datLeTrong(it, 21, 5) }
            val oNhap = giaoDien.oNhap(noiDungHop, nhanO, giaTriCu, gioiHan = 60)
            oNhap.input.doAfterTextChanged { oNhap.root.error = null }
            val hopThoai = MaterialAlertDialogBuilder(manHinh)
                .setTitle(tieuDe)
                .setView(noiDungHop)
                .setNegativeButton("Hủy", null)
                .setNeutralButton("Xóa") { _, _ ->
                    val noiDungXacNhan = if (laNhan) {
                        "Nhãn \"$giaTriCu\" sẽ được gỡ khỏi các món đang gắn."
                    } else {
                        "Chỉ xóa được danh mục khi không còn món nào thuộc danh mục này."
                    }
                    giaoDien.xacNhan("Xóa \"$giaTriCu\"?", noiDungXacNhan, "Xóa") {
                        if (laNhan) {
                            if (moHinh.xoaNhan(giaTriCu)) {
                                manHinh.baoNgan("Đã xóa nhãn.")
                                manHinh.veLai()
                            }
                        } else {
                            val loi = moHinh.xoaLoai(giaTriCu)
                            if (loi != null) {
                                manHinh.baoNgan(loi)
                            } else {
                                if (manHinh.loaiChonNhanh == giaTriCu) manHinh.loaiChonNhanh = null
                                if (manHinh.loaiYeuThich == giaTriCu) manHinh.loaiYeuThich = null
                                if (giaTriCu in manHinh.boLocMon.cacLoai) {
                                    manHinh.boLocMon = manHinh.boLocMon.copy(cacLoai = manHinh.boLocMon.cacLoai - giaTriCu)
                                }
                                if (loaiMonDangLoc == giaTriCu) loaiMonDangLoc = "Tất cả"
                                manHinh.baoNgan("Đã xóa danh mục.")
                                manHinh.veLai()
                            }
                        }
                    }
                }
                .setPositiveButton("Lưu", null)
                .create()
            hopThoai.show()
            hopThoai.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val loiNhap = themTen(laNhan, giaTriCu, oNhap.input.text.toString().trim())
                if (loiNhap == null) {
                    hopThoai.dismiss()
                    manHinh.veLai()
                } else {
                    oNhap.root.error = loiNhap
                }
            }
        }
        val mucNoiDung = giaoDien.khungNoiDung(trang.body, "Danh mục", moHinh.duLieu.cacLoai.size.toString() + " danh mục", leTren = 0)
        moHinh.duLieu.cacLoai.forEach { loaiMon ->
            val dem = moHinh.duLieu.cacMon.count { it.loaiMon == loaiMon && it.trangThai != TrangThaiMon.RIENG_TU }
            giaoDien.xepDoc(mucNoiDung, giaoDien.theHanhDong(loaiMon, "$dem món", R.drawable.ic_meal) {
                moSuaHoacXoa(laNhan = false, giaTriCu = loaiMon)
            }, 7)
        }
        giaoDien.xepDoc(mucNoiDung, giaoDien.nut("+ Thêm danh mục", KieuNut.NEN_HONG) {
            giaoDien.nhapLieu("Thêm danh mục", "Tên danh mục") {
                themTen(false, null, it).also { loiNhap -> if (loiNhap == null) manHinh.veLai() }
            }
        }, 9)
        val cacNhan = giaoDien.khungNoiDung(trang.body, "Nhãn món ăn")
        val nhanTuyChon = moHinh.duLieu.cacNhan.map { "$it  ✎" }
        lateinit var luaChon: ChipGroup
        luaChon = giaoDien.cacTheChon(nhanTuyChon, emptySet()) { daChon ->
            val dauTien = daChon.firstOrNull() ?: return@cacTheChon
            val viTriMuc = nhanTuyChon.indexOf(dauTien)
            val nhan = moHinh.duLieu.cacNhan.getOrNull(viTriMuc) ?: return@cacTheChon
            moSuaHoacXoa(laNhan = true, giaTriCu = nhan)
            luaChon.post { luaChon.clearCheck() }
        }
        giaoDien.xepDoc(cacNhan, luaChon, 4)
        giaoDien.xepDoc(cacNhan, giaoDien.nut("+ Thêm nhãn", KieuNut.NEN_HONG) {
            giaoDien.nhapLieu("Thêm nhãn", "Tên nhãn") {
                themTen(true, null, it).also { loiNhap -> if (loiNhap == null) manHinh.veLai() }
            }
        }, 8)
    }

    /** Tổng hợp số liệu sử dụng và mức độ quan tâm đến các món. */
    fun thongKe() {
        val trang = khungQuanTri("Thống kê", "Hoạt động trên thiết bị")
        val lucNay = LocalDate.now()
        val batDau = lucNay.minusDays(cacNgay.toLong() - 1)
        val tatCa = moHinh.duLieu.cacThanhVien.values
        val cacLuotQuay = tatCa.flatMap { it.lichSu }.filter { ngayDiaPhuong(it.thoiDiem) in batDau..lucNay }
        val luotThich = tatCa.flatMap { it.yeuThich.entries }.filter { ngayDiaPhuong(it.value) in batDau..lucNay }
        val cacBaiChiaSe = moHinh.duLieu.cacBaiChiaSe.count { ngayDiaPhuong(it.thoiDiem) in batDau..lucNay }
        val tuyChon = listOf(7, 30, 90)
        giaoDien.xepDoc(trang.body, giaoDien.cacTheChon(tuyChon.map { "$it ngày" }, setOf("$cacNgay ngày"), true, true) {
            cacNgay = it.firstOrNull()?.substringBefore(' ')?.toIntOrNull() ?: 7
            manHinh.veLai()
        })
        val bieuDo = giaoDien.khungNoiDung(trang.body, if (cacNgay == 7) "Lượt quay theo ngày" else "Lượt quay theo khoảng thời gian")
        veBieuDoCot(bieuDo, cacLuotQuay, cacNgay)
        val cacChiSo = giaoDien.dong().apply { gravity = Gravity.TOP }
        giaoDien.chiaNgang(cacChiSo, oThongKe("Lượt quay", cacLuotQuay.size))
        giaoDien.chiaNgang(cacChiSo, oThongKe("Lượt thích", luotThich.size), 6)
        giaoDien.chiaNgang(cacChiSo, oThongKe("Lượt chia sẻ", cacBaiChiaSe), 6)
        giaoDien.xepDoc(trang.body, cacChiSo, 10)

        val yeuThich = luotThich.mapNotNull { moHinh.timMon(it.key)?.takeIf { mon -> mon.trangThai != TrangThaiMon.RIENG_TU }?.loaiMon }
            .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }
        val cacLoai = giaoDien.khungNoiDung(trang.body, "Tỉ lệ yêu thích theo danh mục")
        if (yeuThich.isEmpty()) giaoDien.xepDoc(cacLoai, giaoDien.chuPhu("Chưa có lượt lưu món trong khoảng này."), 5)
        yeuThich.forEach { (loaiMon, dem) ->
            val phanTram = (dem * 100.0 / yeuThich.sumOf { it.value }).roundToInt()
            dongThongTin(cacLoai, loaiMon, "$phanTram%")
            val cot = LinearProgressIndicator(manHinh).apply {
                setIndicatorColor(giaoDien.layMau(R.color.coral))
                trackColor = giaoDien.layMau(R.color.rose)
                trackThickness = giaoDien.doiDpSangPx(5)
                trackCornerRadius = giaoDien.doiDpSangPx(2)
                progress = phanTram
            }
            giaoDien.xepDoc(cacLoai, cot, 4)
        }
        val cacDiaDiem = cacLuotQuay.mapNotNull { moHinh.timQuan(it.idQuan)?.ten }.groupingBy { it }.eachCount()
        val hangDau = giaoDien.khungNoiDung(trang.body, "Quán được chọn nhiều nhất")
        if (cacDiaDiem.isEmpty()) giaoDien.xepDoc(hangDau, giaoDien.chuPhu("Chưa có lượt quay gắn với quán ăn."), 5)
        else cacDiaDiem.entries.sortedByDescending { it.value }.take(5).forEach { (ten, tongSo) ->
            dongThongTin(hangDau, ten, "$tongSo lượt")
        }
    }

    /** Thêm biểu đồ lượt quay theo từng ngày. */
    private fun veBieuDoCot(khungCha: LinearLayout, cacLuotQuay: List<LuotQuay>, kyThongKe: Int) {
        val homNay = LocalDate.now()
        val tu = homNay.minusDays(kyThongKe.toLong() - 1)
        val buoc = when (kyThongKe) { 7 -> 1; 30 -> 5; else -> 15 }
        val cacNgay = (0 until kyThongKe step buoc).map { doLech -> tu.plusDays(doLech.toLong()) }
        val soLuong = cacNgay.map { batDau -> cacLuotQuay.count { ngayDiaPhuong(it.thoiDiem) >= batDau && ngayDiaPhuong(it.thoiDiem) < batDau.plusDays(buoc.toLong()) } }
        val hangDau = soLuong.maxOrNull()?.coerceAtLeast(1) ?: 1
        val vungBieuDo = giaoDien.dong().apply { gravity = Gravity.BOTTOM }
        for ((viTriMuc, ngay) in cacNgay.withIndex()) {
            val nhom = giaoDien.cot().apply { gravity = Gravity.CENTER_HORIZONTAL }
            val dem = soLuong[viTriMuc]
            giaoDien.xepDoc(nhom, giaoDien.taoChu(dem.toString(), 10, DoDamChu.DAM_VUA, R.color.accent).apply { gravity = Gravity.CENTER })
            val cot = View(manHinh).apply {
                background = giaoDien.nenBoGoc(if (dem == 0) R.color.line else R.color.coral, 6)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            nhom.addView(cot, LinearLayout.LayoutParams(giaoDien.doiDpSangPx(18), giaoDien.doiDpSangPx((dem * 66 / hangDau).coerceAtLeast(3))).apply { topMargin = giaoDien.doiDpSangPx(3) })
            val nhan = if (buoc == 1) tenCacNgay[ngay.dayOfWeek.value - 1] else ngay.dayOfMonth.toString() + "/" + ngay.monthValue
            giaoDien.xepDoc(nhom, giaoDien.chuPhu(nhan, 10).apply { gravity = Gravity.CENTER }, 4)
            giaoDien.chiaNgang(vungBieuDo, nhom, if (viTriMuc == 0) 0 else 4)
        }
        giaoDien.xepDoc(khungCha, vungBieuDo, 12)
    }

    /** Tạo ô số liệu có thể mở chi tiết khi được gắn thao tác. */
    private fun oThongKe(nhan: String, giaTri: Int, ghiChu: String? = null, hanhDong: (() -> Unit)? = null): View {
        val o = giaoDien.cot().apply { minimumHeight = giaoDien.doiDpSangPx(if (ghiChu == null) 68 else 91) }
        giaoDien.datLeTrong(o, if (ghiChu == null) 6 else 10, 8)
        val canLe = if (ghiChu == null) Gravity.CENTER else Gravity.START
        giaoDien.xepDoc(o, giaoDien.chuPhu(nhan, 13).apply { gravity = canLe })
        giaoDien.xepDoc(o, giaoDien.taoChu(giaTri.toString(), 23, DoDamChu.RAT_DAM, R.color.accent).apply { gravity = canLe }, 4)
        if (ghiChu != null) giaoDien.xepDoc(o, giaoDien.chuPhu(ghiChu, 10), 3)
        return giaoDien.the(o, banKinh = 15).apply { if (hanhDong != null) setOnClickListener { hanhDong() } }
    }

    /** Đổi thời điểm sang ngày theo múi giờ thiết bị. */
    private fun ngayDiaPhuong(thoiGian: Long) = Instant.ofEpochMilli(thoiGian).atZone(ZoneId.systemDefault()).toLocalDate()
}
