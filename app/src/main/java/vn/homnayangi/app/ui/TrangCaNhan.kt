package vn.homnayangi.app.ui

import android.text.InputType
import android.util.Patterns
import android.view.Gravity
import android.widget.LinearLayout
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import vn.homnayangi.app.ManHinhChinh
import vn.homnayangi.app.R
import vn.homnayangi.app.model.ThongTinMau
import vn.homnayangi.app.model.LuotQuay
import vn.homnayangi.app.model.cacKieuTraLoi
import vn.homnayangi.app.model.dinhDangNgay
import vn.homnayangi.app.model.tenCacNgay
import vn.homnayangi.app.model.chuCaiDau
import vn.homnayangi.app.model.dinhDangTien
import vn.homnayangi.app.model.boDau
import vn.homnayangi.app.model.tiengViet
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

class TrangCaNhan(private val manHinh: ManHinhChinh) {
    private val giaoDien get() = manHinh.giaoDien
    private val moHinh get() = manHinh.moHinh
    private var ngayDaChon
        get() = moHinh.ngayThucDon
        set(giaTri) { moHinh.ngayThucDon = giaTri }

    /** Mở các lối tắt tài khoản và thiết lập cá nhân. */
    fun caiDat() {
        val trang = manHinh.trang("Cá nhân", hienNutQuayLai = false)
        val bia = giaoDien.dong().also {
            it.background = giaoDien.nenChuyenMau(0xFFDA4149.toInt(), 0xFFAD2530.toInt(), 22)
            giaoDien.datLeTrong(it, 14, 15)
        }
        val anhDaiDien = giaoDien.anhDaiDien(moHinh.taiKhoan?.let { chuCaiDau(it.ten) } ?: "🍜", 57, R.color.accent, R.color.rose)
        bia.addView(anhDaiDien)
        val cacDongChu = giaoDien.cot()
        giaoDien.xepDoc(cacDongChu, giaoDien.taoChu(moHinh.taiKhoan?.ten ?: "Bạn mê món gì?", 19, DoDamChu.DAM, R.color.surface))
        moHinh.taiKhoan?.let { giaoDien.xepDoc(cacDongChu, giaoDien.taoChu("ID: " + it.id, 12, DoDamChu.THUONG, R.color.surface), 4) }
        giaoDien.xepDoc(cacDongChu, giaoDien.taoChu("Cá nhân hóa gợi ý dành riêng cho bạn", 12, DoDamChu.THUONG, R.color.surface), 3)
        giaoDien.xepDoc(cacDongChu, giaoDien.nut("Mở hồ sơ", KieuNut.NEN_TRANG) { manHinh.moTrang(Trang.HO_SO) }, 9)
        giaoDien.chiaNgang(bia, cacDongChu, 12)
        giaoDien.xepDoc(trang.body, bia)

        val tuyChon = moHinh.thanhVien.tuyChon
        giaoDien.mucNoiDung(trang.body, "Tùy chọn của bạn")
        /** Thêm một dòng điều hướng vào trang Cá nhân. */
        fun dongChucNang(nhan: String, thongTin: String, bieuTuong: Int, dich: Trang, tacVu: String = "") {
            giaoDien.xepDoc(trang.body, giaoDien.theHanhDong(nhan, thongTin, bieuTuong) { manHinh.moTrang(dich, tacVu) }, 8)
        }
        dongChucNang("Ngân sách & đánh giá", TrangMonAn.khoangGia(tuyChon.giaThapNhat, tuyChon.giaCaoNhat) +
            if (tuyChon.saoToiThieu > 0) " · Từ " + giaoDien.dinhDangSao(tuyChon.saoToiThieu) + " ★" else "", R.drawable.ic_wallet, Trang.BO_LOC, "budget")
        dongChucNang("Thiết lập trợ lý AI", "Khẩu vị, giọng trả lời và nhắc giờ ăn", R.drawable.ic_chat, Trang.CAI_DAT_TRO_LY)
        dongChucNang("Thực đơn tuần", "Lên lịch bữa trưa và bữa tối", R.drawable.ic_calendar, Trang.THUC_DON)
        dongChucNang("Thống kê ăn uống", "Xem số lượt quay và chi tiêu đã ghi", R.drawable.ic_chart, Trang.THONG_KE)
        dongChucNang("Lịch sử quay gacha", "Xem lại những món vừa quay", R.drawable.ic_dice, Trang.LICH_SU)
        val thongTinYeuThich = if (moHinh.taiKhoan == null) "Đăng nhập để xem món đã lưu"
        else moHinh.monDuocXem().count { it.id in moHinh.thanhVien.yeuThich }.toString() + " món đã lưu"
        dongChucNang("Món ăn đã thích", thongTinYeuThich, R.drawable.ic_heart, Trang.YEU_THICH)
        dongChucNang("Món của tôi", "Thêm món và lưu riêng trên thiết bị", R.drawable.ic_plus, Trang.MON_CUA_TOI)
        giaoDien.mucNoiDung(trang.body, "Quản trị")
        giaoDien.xepDoc(trang.body, giaoDien.theHanhDong("Khu vực quản trị", "Món ăn, tài khoản và đánh giá", R.drawable.ic_lock) {
            manHinh.moTrang(if (moHinh.laQuanTri()) Trang.QUAN_TRI_TONG_QUAN else Trang.QUAN_TRI_DANG_NHAP)
        }, 8)
    }

    /** Hiện hồ sơ và các thao tác lưu thông tin hoặc đăng xuất. */
    fun hoSo() {
        val trang = manHinh.trang("Hồ sơ")
        val taiKhoan = moHinh.taiKhoan
        val tomTat = giaoDien.cot().apply { gravity = Gravity.CENTER_HORIZONTAL }
        giaoDien.datLeTrong(tomTat, 14, 15)
        tomTat.addView(giaoDien.anhDaiDien(taiKhoan?.let { chuCaiDau(it.ten) } ?: "🍜", 72))
        giaoDien.xepDoc(tomTat, giaoDien.taoChu(taiKhoan?.ten ?: "Bạn chưa đăng nhập", 22, DoDamChu.RAT_DAM).apply { gravity = Gravity.CENTER }, 10)
        giaoDien.xepDoc(tomTat, giaoDien.chuPhu(taiKhoan?.email ?: "Tạo tài khoản để lưu sở thích và xem món bạn bè chia sẻ.")
            .apply { gravity = Gravity.CENTER }, 4)
        if (taiKhoan != null) tomTat.addView(giaoDien.nhanBoGoc("Thành viên từ " + dinhDangNgay(taiKhoan.ngayThamGia)),
            LinearLayout.LayoutParams(-2, -2).apply { topMargin = giaoDien.doiDpSangPx(9) })
        giaoDien.xepDoc(trang.body, giaoDien.the(tomTat, R.color.rose, R.color.rose_border))

        if (taiKhoan == null) {
            giaoDien.xepDoc(trang.body, giaoDien.nut("Đăng nhập") { manHinh.moTrang(Trang.DANG_NHAP) }, 14)
            giaoDien.xepDoc(trang.body, giaoDien.nut("Tạo tài khoản mới", KieuNut.CO_VIEN) { manHinh.moTrang(Trang.DANG_KY) }, 8)
            return
        }

        val tongQuan = giaoDien.dong().apply { gravity = Gravity.TOP }
        val soMonYeuThich = moHinh.monDuocXem().count { it.id in moHinh.thanhVien.yeuThich }
        giaoDien.chiaNgang(tongQuan, oThongKe(soMonYeuThich.toString(), "Món đã lưu") { manHinh.moTrang(Trang.YEU_THICH) })
        giaoDien.chiaNgang(tongQuan, oThongKe(moHinh.thanhVien.lichSu.size.toString(), "Lần quay") { manHinh.moTrang(Trang.LICH_SU) }, 7)
        giaoDien.chiaNgang(tongQuan, oThongKe(moHinh.banDaKetNoi().size.toString(), "Bạn bè") { manHinh.moTrang(Trang.BAN_BE) }, 7)
        giaoDien.xepDoc(trang.body, tongQuan, 11)
        giaoDien.mucNoiDung(trang.body, "Thông tin cá nhân")
        giaoDien.xepDoc(trang.body, giaoDien.theHanhDong("ID tài khoản", taiKhoan.id + " · Nhấn để sao chép", R.drawable.ic_person) {
            manHinh.saoChep(taiKhoan.id, "ID tài khoản")
        }, 8)
        giaoDien.xepDoc(trang.body, giaoDien.theHanhDong("Họ và tên", taiKhoan.ten, R.drawable.ic_person) {
            giaoDien.nhapLieu("Đổi họ và tên", "Họ và tên", taiKhoan.ten) { giaTri ->
                if (giaTri.length < 3) "Nhập ít nhất 3 ký tự." else {
                    val daCapNhat = taiKhoan.copy(ten = giaTri)
                    moHinh.capNhatTaiKhoan(daCapNhat)
                    manHinh.moHinhBanBe.dayHoSo(daCapNhat)
                    manHinh.veLai()
                    null
                }
            }
        }, 7)
        giaoDien.xepDoc(trang.body, giaoDien.theHanhDong("Khẩu vị", taiKhoan.khauVi.joinToString(", ").ifBlank { "Chọn loại món bạn thích" }, R.drawable.ic_meal) {
            val noiDungKhung = giaoDien.cot().also { giaoDien.datLeTrong(it, 16, 5) }
            var luaChon = taiKhoan.khauVi
            giaoDien.xepDoc(noiDungKhung, giaoDien.cacTheChon(moHinh.duLieu.cacLoai, luaChon) { luaChon = it })
            MaterialAlertDialogBuilder(manHinh).setTitle("Chọn khẩu vị").setView(noiDungKhung).setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu") { _, _ ->
                    moHinh.capNhatTaiKhoan(taiKhoan.copy(khauVi = luaChon))
                    manHinh.veLai()
                }.show()
        }, 7)
        giaoDien.xepDoc(trang.body, giaoDien.theHanhDong("Đổi mật khẩu", "Cập nhật mật khẩu tài khoản", R.drawable.ic_lock) {
            moDoiMatKhau()
        }, 7)
        giaoDien.xepDoc(trang.body, giaoDien.theHanhDong("Món của tôi", "Quản lý món ăn đã lưu riêng", R.drawable.ic_plus) { manHinh.moTrang(Trang.MON_CUA_TOI) }, 7)
        if (moHinh.coDuLieuKhach()) giaoDien.xepDoc(trang.body, giaoDien.theHanhDong("Nhập dữ liệu khách từ bản cũ",
            "Chuyển món riêng và yêu thích từng lưu trên thiết bị", R.drawable.ic_plus) {
            giaoDien.xacNhan("Nhập dữ liệu cũ?", "Món riêng và yêu thích của khách sẽ được chuyển vào tài khoản đang đăng nhập.", "Nhập dữ liệu") {
                moHinh.nhapDuLieuKhach()
                manHinh.veLai()
            }
        }, 7)
        giaoDien.xepDoc(trang.body, giaoDien.nut("Đăng xuất", KieuNut.CO_VIEN) {
            giaoDien.xacNhan("Đăng xuất?", "Tài khoản, ID và lịch sử của bạn trên thiết bị vẫn được giữ lại.", "Đăng xuất") {
                moHinh.dangXuat()
                manHinh.moHinhBanBe.dungDongBo()
                manHinh.dongBoNhacBua()
                manHinh.chuyenTab(Trang.CHAO_MUNG)
            }
        }, 15)
        giaoDien.xepDoc(trang.body, giaoDien.chuPhu("Phiên bản " + vn.homnayangi.app.BuildConfig.VERSION_NAME + " · Android", 11).apply { gravity = Gravity.CENTER }, 10)
    }

    /** Mở hộp thoại đổi mật khẩu cho tài khoản đang đăng nhập. */
    private fun moDoiMatKhau() {
        val noiDung = giaoDien.cot().also { giaoDien.datLeTrong(it, 18, 6) }
        val cuon = android.widget.ScrollView(manHinh).apply { addView(noiDung) }
        val matKhauCu = giaoDien.oNhap(noiDung, "Mật khẩu hiện tại", gioiHan = 72, matKhau = true)
        val matKhauMoi = giaoDien.oNhap(noiDung, "Mật khẩu mới", gioiHan = 72, matKhau = true)
        val xacNhan = giaoDien.oNhap(noiDung, "Nhập lại mật khẩu mới", gioiHan = 72, matKhau = true)
        listOf(matKhauCu, matKhauMoi, xacNhan).forEach { o ->
            o.input.doAfterTextChanged { o.root.error = null }
        }
        val hopThoai = MaterialAlertDialogBuilder(manHinh)
            .setTitle("Đổi mật khẩu")
            .setView(cuon)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Lưu", null)
            .create()
        hopThoai.show()
        hopThoai.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val cu = matKhauCu.input.text.toString()
            val moi = matKhauMoi.input.text.toString()
            val lapLai = xacNhan.input.text.toString()
            when {
                cu.isEmpty() -> {
                    matKhauCu.root.error = "Nhập mật khẩu hiện tại."
                    matKhauCu.input.requestFocus()
                }
                moi.length < 6 -> {
                    matKhauMoi.root.error = "Nhập mật khẩu mới ít nhất 6 ký tự."
                    matKhauMoi.input.requestFocus()
                }
                moi != lapLai -> {
                    xacNhan.root.error = "Mật khẩu xác nhận chưa khớp."
                    xacNhan.input.requestFocus()
                }
                else -> {
                    val loi = moHinh.doiMatKhau(cu, moi)
                    if (loi == null) {
                        hopThoai.dismiss()
                        manHinh.baoNgan("Đã cập nhật mật khẩu.")
                    } else if (loi.contains("hiện tại")) {
                        matKhauCu.root.error = loi
                        matKhauCu.input.requestFocus()
                    } else {
                        matKhauMoi.root.error = loi
                        matKhauMoi.input.requestFocus()
                    }
                }
            }
        }
    }

    /** Gắn các trường và xử lý đăng nhập, đăng ký hoặc khôi phục mật khẩu. */
    fun xacThuc(cheDo: Trang) {
        val laQuanTri = cheDo == Trang.QUAN_TRI_DANG_NHAP
        val dangKy = cheDo == Trang.DANG_KY
        val khoiPhuc = cheDo == Trang.KHOI_PHUC
        val nhan = when (cheDo) {
            Trang.QUAN_TRI_DANG_NHAP -> "Đăng nhập quản trị"
            Trang.DANG_KY -> "Tạo tài khoản"
            Trang.KHOI_PHUC -> "Đặt lại mật khẩu"
            else -> "Đăng nhập"
        }
        val trang = manHinh.trang(nhan)
        val gioiThieu = giaoDien.cot().apply { gravity = Gravity.CENTER_HORIZONTAL }
        giaoDien.datLeTrong(gioiThieu, 13, 13)
        gioiThieu.addView(giaoDien.anhDaiDien(if (laQuanTri) "AD" else "🍜", 62, if (laQuanTri) R.color.surface else R.color.accent,
            if (laQuanTri) R.color.ink else R.color.rose))
        val tieuDe = when (cheDo) {
            Trang.QUAN_TRI_DANG_NHAP -> "Khu vực quản trị"
            Trang.DANG_KY -> "Tạo hồ sơ của bạn"
            Trang.KHOI_PHUC -> "Khôi phục bằng mã dự phòng"
            else -> "Chào mừng quay lại"
        }
        val moTa = when (cheDo) {
            Trang.QUAN_TRI_DANG_NHAP -> "Đăng nhập để quản lý danh mục món và đánh giá."
            Trang.KHOI_PHUC -> "Dùng mã bạn đã nhận khi tạo tài khoản trên thiết bị này."
            else -> "Tài khoản và dữ liệu được lưu trên thiết bị."
        }
        giaoDien.xepDoc(gioiThieu, giaoDien.taoTieuDe(tieuDe).apply { gravity = Gravity.CENTER }, 8)
        giaoDien.xepDoc(gioiThieu, giaoDien.chuPhu(moTa).apply { gravity = Gravity.CENTER }, 4)
        giaoDien.xepDoc(trang.body, giaoDien.the(gioiThieu, R.color.surface))

        val ten = if (dangKy) giaoDien.oNhap(trang.body, "Họ và tên", gioiHan = 55) else null
        val email = giaoDien.oNhap(trang.body, if (laQuanTri) "Email quản trị" else "Email",
            kieuNhap = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, gioiHan = 120)
        val maKhoiPhuc = if (khoiPhuc) giaoDien.oNhap(trang.body, "Mã dự phòng", gioiHan = 12) else null
        val matKhau = giaoDien.oNhap(trang.body, if (khoiPhuc) "Mật khẩu mới" else "Mật khẩu", gioiHan = 72, matKhau = true)
        listOfNotNull(ten, email, maKhoiPhuc, matKhau).forEach { oNhap ->
            oNhap.input.doAfterTextChanged { oNhap.root.error = null }
        }

        val oXacNhan = if (dangKy) MaterialCheckBox(manHinh).apply {
            setText(R.string.dong_y_tao_tai_khoan)
            setTextColor(giaoDien.layMau(R.color.ink))
            typeface = giaoDien.phongChu(DoDamChu.THUONG)
            minHeight = giaoDien.doiDpSangPx(48)
            setOnCheckedChangeListener { _, _ -> error = null }
            giaoDien.xepDoc(trang.body, this, 6)
        } else null

        val oGhiNhoQuanTri = if (laQuanTri) MaterialCheckBox(manHinh).apply {
            setText(R.string.ghi_nho_phien_quan_tri)
            setTextColor(giaoDien.layMau(R.color.ink))
            typeface = giaoDien.phongChu(DoDamChu.THUONG)
            minHeight = giaoDien.doiDpSangPx(48)
            giaoDien.xepDoc(trang.body, this, 6)
        } else null

        if (cheDo == Trang.DANG_NHAP) {
            giaoDien.xepDoc(trang.body, giaoDien.nut("Quên mật khẩu?", KieuNut.CHU) { manHinh.moTrang(Trang.KHOI_PHUC) }, 2)
        }
        giaoDien.xepDoc(trang.body, giaoDien.nut(if (dangKy) "Đăng ký" else if (khoiPhuc) "Lưu mật khẩu mới" else nhan) {
            val tenDangNhap = email.input.text.toString().trim()
            val biMat = matKhau.input.text.toString()
            val hoTen = ten?.input?.text?.toString()?.trim().orEmpty()
            if (dangKy && hoTen.length < 3) {
                ten?.root?.error = "Nhập họ và tên từ 3 ký tự."
                ten?.input?.requestFocus()
                return@nut
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(tenDangNhap).matches()) {
                email.root.error = "Email chưa đúng định dạng."
                email.input.requestFocus()
                return@nut
            }
            if (biMat.length < 6) {
                matKhau.root.error = "Nhập mật khẩu ít nhất 6 ký tự."
                matKhau.input.requestFocus()
                return@nut
            }

            when (cheDo) {
                Trang.QUAN_TRI_DANG_NHAP -> {
                    if (moHinh.dangNhapQuanTri(tenDangNhap, biMat, oGhiNhoQuanTri?.isChecked == true)) manHinh.chuyenTab(Trang.QUAN_TRI_TONG_QUAN)
                    else matKhau.root.error = "Tài khoản quản trị hoặc mật khẩu chưa đúng."
                }
                Trang.DANG_KY -> {
                    if (oXacNhan?.isChecked != true) {
                        oXacNhan?.error = "Xác nhận để tiếp tục."
                        return@nut
                    }
                    val ma = moHinh.dangKy(hoTen, tenDangNhap, biMat)
                    if (ma == null) email.root.error = "Email đã được sử dụng."
                    else {
                        manHinh.xongDangNhap()
                        MaterialAlertDialogBuilder(manHinh).setTitle("Mã khôi phục tài khoản")
                            .setMessage("Giữ mã này để đặt lại mật khẩu trên thiết bị này.\n\n" + ma)
                            .setPositiveButton("Xong", null)
                            .setNeutralButton("Sao chép mã") { _, _ -> manHinh.saoChep(ma, "Mã khôi phục") }.show()
                    }
                }
                Trang.KHOI_PHUC -> {
                    val ma = maKhoiPhuc?.input?.text?.toString().orEmpty()
                    if (moHinh.datLaiMatKhau(tenDangNhap, ma, biMat)) {
                        manHinh.baoNgan("Đã đổi mật khẩu. Hãy đăng nhập lại.")
                        manHinh.quayLai()
                    } else maKhoiPhuc?.root?.error = "Email hoặc mã khôi phục chưa đúng, hoặc tài khoản đang bị khóa."
                }
                else -> {
                    val loi = moHinh.dangNhap(tenDangNhap, biMat)
                    if (loi != null) matKhau.root.error = loi
                    else {
                        manHinh.xongDangNhap()
                    }
                }
            }
        }, 9)
        if (vn.homnayangi.app.BuildConfig.DEBUG && (cheDo == Trang.DANG_NHAP || cheDo == Trang.QUAN_TRI_DANG_NHAP)) {
            giaoDien.xepDoc(trang.body, giaoDien.nut("Điền tài khoản mẫu", KieuNut.CO_VIEN) {
                email.input.setText(if (laQuanTri) ThongTinMau.EMAIL_QUAN_TRI else ThongTinMau.EMAIL_MAU)
                matKhau.input.setText(if (laQuanTri) ThongTinMau.MAT_KHAU_QUAN_TRI else ThongTinMau.MAT_KHAU_MAU)
                manHinh.anBanPhim()
            }, 9)
        }
        if (laQuanTri) giaoDien.xepDoc(trang.body, giaoDien.chuPhu("Phiên quản trị hết hạn sau 30 phút không hoạt động.", 11).apply {
            gravity = Gravity.CENTER
        }, 10)
        if (cheDo == Trang.DANG_NHAP || cheDo == Trang.DANG_KY) {
            giaoDien.xepDoc(trang.body, giaoDien.nut(if (dangKy) "Đã có tài khoản? Đăng nhập" else "Chưa có tài khoản? Đăng ký", KieuNut.CHU) {
                manHinh.thayTrang(if (dangKy) Trang.DANG_NHAP else Trang.DANG_KY)
            }, 5)
        }
    }

    /** Mở tùy chọn trợ lý và nhắc giờ ăn. */
    fun caiDatTroLy() {
        val trang = manHinh.trang("Thiết lập trợ lý AI", "Cá nhân hóa cách Măm Măm gợi ý")
        var banNhapMon = moHinh.thanhVien.tuyChon
        val diUng = giaoDien.khungNoiDung(trang.body, "Dị ứng & kiêng cữ", "Dựa trên nhãn nguyên liệu đã nhập cho từng món.", leTren = 0)
        val cacNhan = giaoDien.cot()
        val tuyChon = (listOf("Hải sản", "Đậu phộng", "Không cay", "Trứng", "Sữa") + banNhapMon.monCanTranh).distinct().toMutableList()
        /** Vẽ lại các tùy chọn theo giá trị đã lưu của tài khoản. */
        fun hienTuyChon() {
            cacNhan.removeAllViews()
            giaoDien.xepDoc(cacNhan, giaoDien.cacTheChon(tuyChon, banNhapMon.monCanTranh) { banNhapMon = banNhapMon.copy(monCanTranh = it) })
        }
        giaoDien.xepDoc(diUng, cacNhan, 4)
        hienTuyChon()
        giaoDien.xepDoc(diUng, giaoDien.nut("+ Thêm mục kiêng", KieuNut.CHU) {
            giaoDien.nhapLieu("Thêm mục kiêng", "Tên nguyên liệu") { giaTri ->
                when {
                    giaTri.length < 2 -> "Nhập ít nhất 2 ký tự."
                    tuyChon.any { boDau(it) == boDau(giaTri) } -> "Mục này đã có."
                    else -> {
                        tuyChon.add(giaTri)
                        banNhapMon = banNhapMon.copy(monCanTranh = banNhapMon.monCanTranh + giaTri)
                        hienTuyChon()
                        null
                    }
                }
            }
        })
        val kieu = giaoDien.khungNoiDung(trang.body, "Phong cách trả lời")
        giaoDien.xepDoc(kieu, giaoDien.cacTheChon(cacKieuTraLoi, setOf(banNhapMon.kieuTraLoi), true, true) {
            banNhapMon = banNhapMon.copy(kieuTraLoi = it.firstOrNull() ?: cacKieuTraLoi.first())
        }, 4)

        giaoDien.congTac(trang.body, "Gợi ý theo thời tiết", "Ưu tiên điều kiện thời tiết đã cập nhật.", banNhapMon.theoThoiTiet) { banNhapMon = banNhapMon.copy(theoThoiTiet = it) }
        giaoDien.congTac(trang.body, "Học từ lịch sử quay", "Ưu tiên danh mục bạn thường chọn.", banNhapMon.hocTuLichSu) { banNhapMon = banNhapMon.copy(hocTuLichSu = it) }
        giaoDien.congTac(trang.body, "Nhắc giờ ăn", "Thông báo khoảng 11:00 và 18:00.", banNhapMon.nhacThongMinh) { banNhapMon = banNhapMon.copy(nhacThongMinh = it) }
        giaoDien.congTac(trang.body, "Nhập bằng giọng nói", "Dùng nhận dạng giọng nói của thiết bị trong khung chat.", banNhapMon.giongNoi) { banNhapMon = banNhapMon.copy(giongNoi = it) }
        giaoDien.xepDoc(trang.body, giaoDien.nut("Lưu thiết lập") {
            moHinh.capNhatTuyChon(banNhapMon)
            manHinh.dongBoNhacBua(xinQuyen = true)
            manHinh.quayLai()
            manHinh.baoNgan("Đã lưu thiết lập.")
        }, 14)
    }

    /** Hiển thị các lượt quay gần đây của người dùng. */
    fun lichSu() {
        val trang = manHinh.trang("Lịch sử quay gacha", "Nhật ký trên thiết bị này")
        if (moHinh.thanhVien.lichSu.isEmpty()) {
            giaoDien.hienTrangTrong(trang.body, "Chưa có lượt quay", "Quay món đầu tiên để bắt đầu nhật ký.", "Quay món ngay") { manHinh.quayMon() }
            return
        }
        for (luotQuay in moHinh.thanhVien.lichSu) {
            val theNoiDung = giaoDien.khungNoiDung(trang.body, luotQuay.ten, dinhDangNgay(luotQuay.thoiDiem) + "  ·  " + dinhDangTien(luotQuay.gia), leTren = 8)
            val dangDung = moHinh.monDuocXem().any { it.id == luotQuay.idMon }
            val ghiChu = if (luotQuay.lucDaAn == null) "Đã quay" else "✓ Đã ghi vào nhật ký ăn"
            giaoDien.xepDoc(theNoiDung, giaoDien.taoChu(ghiChu, 12, DoDamChu.DAM_VUA, if (luotQuay.lucDaAn == null) R.color.muted else R.color.green), 4)
            if (dangDung) giaoDien.xepDoc(theNoiDung, giaoDien.nut("Mở kết quả", KieuNut.NEN_HONG) { manHinh.moTrang(Trang.KET_QUA, luotQuay.id) }, 7)
        }
    }

    /** Tổng hợp các món đã ăn và ngân sách theo kỳ đang chọn. */
    fun thongKe() {
        val lucNay = LocalDate.now()
        val kyThongKe = YearMonth.from(lucNay)
        val tatCa = moHinh.thanhVien.lichSu
        val ganDay = tatCa.filter { YearMonth.from(ngayDiaPhuong(it.thoiDiem)) == kyThongKe }
        val daAn = tatCa.filter { it.lucDaAn?.let { ngay -> YearMonth.from(ngayDiaPhuong(ngay)) == kyThongKe } == true }
        val tong = daAn.sumOf { it.gia.toLong() }
        val trang = manHinh.trang("Thống kê ăn uống", "Tháng " + lucNay.monthValue + "/" + lucNay.year + " · " + ganDay.size + " lượt quay")
        trang.headerActions.addView(giaoDien.nutBieuTuong(R.drawable.ic_clock, "Lịch sử quay") { manHinh.moTrang(Trang.LICH_SU) })
        giaoDien.capNut(trang.body, oThongKe(dinhDangTien(tong), "Chi tiêu tham khảo"),
            oThongKe(if (daAn.isEmpty()) "—" else dinhDangTien(tong / daAn.size), "Trung bình mỗi bữa"), leTren = 0)
        if (ganDay.isNotEmpty() && daAn.isEmpty()) {
            giaoDien.xepDoc(trang.body, giaoDien.chuPhu("Mẹo: bấm \"Ghi món này vào nhật ký ăn\" sau khi quay để tính chi tiêu.", 12), 6)
        }

        val cacNhom = ganDay.groupingBy(LuotQuay::loaiMon).eachCount().entries.sortedByDescending { it.value }
        val bieuDo = giaoDien.khungNoiDung(trang.body, "Danh mục thường quay")
        if (cacNhom.isEmpty()) {
            giaoDien.xepDoc(bieuDo, giaoDien.chuPhu("Dữ liệu sẽ xuất hiện sau khi bạn quay món."), 7)
        } else {
            cacNhom.forEach { (loaiMon, soTien) ->
                val phanTram = (soTien * 100.0 / ganDay.size).toInt()
                val hang = giaoDien.dong()
                giaoDien.chiaNgang(hang, giaoDien.taoChu(loaiMon, 13, DoDamChu.DAM_VUA))
                hang.addView(giaoDien.taoChu("$phanTram%", 12, DoDamChu.DAM, R.color.accent))
                giaoDien.xepDoc(bieuDo, hang, 9)
                giaoDien.xepDoc(bieuDo, hienTienDo(phanTram), 4)
            }
        }
        val ngayHoatDong = tatCa.map { ngayDiaPhuong(it.thoiDiem) }.filter { it in lucNay.minusDays(6)..lucNay }.distinct().size
        giaoDien.khungNoiDung(trang.body, "Thử món trong 7 ngày", "$ngayHoatDong/7 ngày có lượt quay")
        giaoDien.khungNoiDung(trang.body, "Nhận xét của Măm Măm", if (cacNhom.isEmpty()) "Hãy thử quay theo thời tiết hoặc ngân sách để tìm món mới."
            else "Bạn quay nhóm " + cacNhom.first().key.lowercase(tiengViet) + " nhiều nhất trong tháng.")
    }

    /** Hiện thực đơn tuần và cho phép tạo gợi ý mới. */
    fun thucDonTuan() {
        val homNay = LocalDate.now()
        val ngayDau = homNay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val tuyChon = moHinh.thanhVien.tuyChon
        val trang = manHinh.trang("Thực đơn tuần này", TrangMonAn.khoangGia(tuyChon.giaThapNhat, tuyChon.giaCaoNhat) + " mỗi bữa")
        val lichAn = moHinh.thanhVien.lichAn?.takeIf { it.ngayDauTuan == ngayDau.toString() } ?: moHinh.taoLichAn(ngayDau)
        if (lichAn == null) {
            giaoDien.hienTrangTrong(trang.body, "Chưa đủ món phù hợp", "Điều chỉnh ngân sách hoặc lựa chọn kiêng cữ để tạo thực đơn.", "Đổi ngân sách") {
                manHinh.moTrang(Trang.BO_LOC, "budget")
            }
            return
        }
        val cacBua = giaoDien.cot()
        /** Điền gợi ý bữa trưa và tối của từng ngày. */
        fun hienDanhSach() {
            cacBua.removeAllViews()
            val ngay = ngayDau.plusDays(ngayDaChon.toLong())
            giaoDien.mucNoiDung(cacBua, tenCacNgay[ngayDaChon] + " · " + ngay.dayOfMonth + "/" + ngay.monthValue, leTren = 7)
            listOf("Trưa", "Tối").forEachIndexed { thuTu, buaAn ->
                val mon = moHinh.monDuocXem().firstOrNull { it.id == lichAn.cacIdMon.getOrNull(ngayDaChon * 2 + thuTu) }
                if (mon == null) giaoDien.khungNoiDung(cacBua, buaAn + " · Chưa có món", "Tạo lại thực đơn hoặc điều chỉnh ngân sách và mục kiêng cữ.")
                else {
                    val chiTiet = listOfNotNull(dinhDangTien(mon.gia),
                        mon.nangLuong?.let { "$it kcal" }).joinToString(" · ")
                    giaoDien.xepDoc(cacBua, giaoDien.theHanhDong(buaAn + " · " + mon.ten, chiTiet, R.drawable.ic_meal) {
                        manHinh.moTrang(Trang.CHI_TIET, mon.id)
                    }, 8)
                }
            }
        }
        giaoDien.xepDoc(trang.body, giaoDien.cacTheChon(tenCacNgay, setOf(tenCacNgay[ngayDaChon]), true, true) {
            ngayDaChon = tenCacNgay.indexOf(it.firstOrNull()).coerceAtLeast(0)
            hienDanhSach()
        })
        giaoDien.xepDoc(trang.body, cacBua)
        hienDanhSach()
        val traCuu = moHinh.monDuocXem().associateBy { it.id }
        val tongSo = lichAn.cacIdMon.sumOf { traCuu[it]?.gia?.toLong() ?: 0L }
        val tomTat = giaoDien.khungNoiDung(trang.body, "Tổng chi phí tham khảo", dinhDangTien(tongSo))
        if (tuyChon.giaCaoNhat < Int.MAX_VALUE) {
            val gioiHan = tuyChon.giaCaoNhat.toLong() * lichAn.cacIdMon.size
            val tiLe = if (gioiHan == 0L) 0 else (tongSo * 100 / gioiHan).toInt()
            giaoDien.xepDoc(tomTat, hienTienDo(tiLe), 9)
            giaoDien.xepDoc(tomTat, giaoDien.chuPhu("Ngân sách tối đa cho thực đơn · " + dinhDangTien(gioiHan), 11), 5)
        }
        giaoDien.xepDoc(trang.body, giaoDien.nut("Tạo lại thực đơn", KieuNut.CO_VIEN) {
            if (moHinh.taoLichAn(ngayDau) == null) manHinh.baoNgan("Chưa có món trong khoảng ngân sách.")
            else manHinh.veLai()
        }, 14)
        val moTaNhacTrua = if (tuyChon.nhacThongMinh) "Đã bật nhắc 11:00 & 18:00 trong Thiết lập trợ lý."
        else "Dùng thông báo trên thiết bị."
        giaoDien.congTac(trang.body, "Nhắc tôi mỗi ngày khoảng 11:00", moTaNhacTrua, tuyChon.nhacBuaTrua) {
            moHinh.capNhatTuyChon(moHinh.thanhVien.tuyChon.copy(nhacBuaTrua = it))
            manHinh.dongBoNhacBua(xinQuyen = it)
        }
    }

    /** Tạo ô thống kê có nhãn, số liệu và thao tác nếu được cung cấp. */
    private fun oThongKe(giaTri: String, nhan: String, khiBam: (() -> Unit)? = null): android.view.View {
        val cacDongChu = giaoDien.cot().apply { minimumHeight = giaoDien.doiDpSangPx(64) }
        giaoDien.datLeTrong(cacDongChu, 4, 8)
        giaoDien.xepDoc(cacDongChu, giaoDien.taoChu(giaTri, 18, DoDamChu.DAM, R.color.accent).apply { gravity = Gravity.CENTER })
        giaoDien.xepDoc(cacDongChu, giaoDien.chuPhu(nhan, 11).apply { gravity = Gravity.CENTER }, 4)
        return giaoDien.the(cacDongChu, banKinh = 14).apply { if (khiBam != null) setOnClickListener { khiBam() } }
    }

    /** Tạo thanh tiến độ biểu diễn tỉ lệ phần trăm. */
    private fun hienTienDo(giaTri: Int) = LinearProgressIndicator(manHinh).apply {
        setIndicatorColor(giaoDien.layMau(R.color.coral))
        trackColor = giaoDien.layMau(R.color.rose)
        trackThickness = giaoDien.doiDpSangPx(6)
        trackCornerRadius = giaoDien.doiDpSangPx(6)
        progress = giaTri.coerceIn(0, 100)
    }

    /** Đổi thời điểm lưu thành ngày theo múi giờ thiết bị. */
    private fun ngayDiaPhuong(thoiGian: Long) = Instant.ofEpochMilli(thoiGian).atZone(ZoneId.systemDefault()).toLocalDate()
}
