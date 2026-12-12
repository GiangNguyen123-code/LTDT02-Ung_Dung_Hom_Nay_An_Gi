package vn.homnayangi.app.ui

import android.content.DialogInterface
import android.text.InputType
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import androidx.core.view.doOnDetach
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.homnayangi.app.ManHinhChinh
import vn.homnayangi.app.R
import vn.homnayangi.app.databinding.DialogChonMonGuiBinding
import vn.homnayangi.app.model.*
import java.util.Locale

class TrangBanBe(private val manHinh: ManHinhChinh) {
    private val giaoDien get() = manHinh.giaoDien
    private val moHinh get() = manHinh.moHinh
    private val moHinhBanBe get() = manHinh.moHinhBanBe
    private var tabBanBe
        get() = moHinh.tabBanBe
        set(giaTri) { moHinh.tabBanBe = giaTri }
    private var tuKhoaBan
        get() = moHinh.tuKhoaBan
        set(giaTri) { moHinh.tuKhoaBan = giaTri }

    private var capNhatTrangHienTai: (() -> Unit)? = null

    /** Đếm số món được gửi đến chưa xem trong hộp thư của tài khoản hiện tại. */
    fun soHopThuChuaDoc(): Int {
        val daXem = manHinh.getSharedPreferences(TEP_THONG_BAO, android.content.Context.MODE_PRIVATE)
            .getLong(khoaDaXemHopThu(), 0L)
        return moHinh.hopThuDen().count { it.thoiDiem > daXem }
    }

    private fun danhDauDaXemHopThu() {
        val mocMoi = moHinh.hopThuDen().maxOfOrNull { it.thoiDiem } ?: return
        val prefs = manHinh.getSharedPreferences(TEP_THONG_BAO, android.content.Context.MODE_PRIVATE)
        val khoa = khoaDaXemHopThu()
        if (mocMoi > prefs.getLong(khoa, 0L)) {
            prefs.edit().putLong(khoa, mocMoi).apply()
            manHinh.capNhatThongBaoBanBe()
        }
    }

    private fun khoaDaXemHopThu() = "thoi_diem_xem_hop_thu_${moHinh.idThanhVien}"

    /** Làm mới danh sách bạn bè/lời mời tại chỗ khi Firestore đẩy thay đổi realtime về. */
    fun capNhatRealtime() {
        capNhatTrangHienTai?.invoke()
    }

    /** Hiện bạn bè, lời mời (đến & đã gửi) và hộp thư chia sẻ. */
    fun trangBanBe() {
        val trang = manHinh.trang("Bạn bè", "Cùng nhau chọn món ngon", hienNutQuayLai = false)
        val khungTrangThai = giaoDien.cot()
        giaoDien.xepDoc(trang.body, khungTrangThai, 0)

        moHinh.taiKhoan?.let { taiKhoan ->
            giaoDien.xepDoc(
                trang.body,
                giaoDien.theHanhDong(
                    "ID của bạn: " + taiKhoan.id,
                    "Nhấn để sao chép và gửi cho bạn bè",
                    R.drawable.ic_person
                ) { manHinh.saoChep(taiKhoan.id, "ID tài khoản") },
                8
            )
        }
        val timKiem = giaoDien.oNhap(trang.body, "Tìm bạn bè", tuKhoaBan, gioiHan = 70, leTren = 8)
        timKiem.root.startIconDrawable = androidx.core.content.ContextCompat.getDrawable(manHinh, R.drawable.ic_search)
        timKiem.root.setStartIconTintList(giaoDien.taoMau(R.color.muted))

        val khungTab = giaoDien.cot()
        val noiDungKhung = giaoDien.cot()
        trang.headerActions.addView(giaoDien.nutBieuTuong(R.drawable.ic_plus, "Thêm bạn") { moiKetBan() })

        fun veTrangThaiCloud() {
            khungTrangThai.removeAllViews()
            val tt = moHinhBanBe.trangThai.value
            val (noiDung, mauChu, mauNen) = when {
                tt == null || !tt.coFirebase -> Triple(
                    "Chế độ trên thiết bị · Thêm google-services.json để đồng bộ nhiều máy",
                    R.color.muted,
                    R.color.surface
                )
                tt.loiDongBo != null -> Triple(tt.loiDongBo, R.color.accent, R.color.rose)
                tt.daDongBo -> Triple(
                    "● Đã đồng bộ Firebase · Kết nối đa thiết bị trực tuyến",
                    R.color.green,
                    R.color.green_soft
                )
                else -> Triple("Đang kết nối Firebase…", R.color.blue, R.color.blue_soft)
            }
            val the = giaoDien.cot().also { giaoDien.datLeTrong(it, 12, 9) }
            giaoDien.xepDoc(the, giaoDien.taoChu(noiDung, 12, DoDamChu.DAM_VUA, mauChu))
            if (tt?.coFirebase == true && tt.loiDongBo != null) {
                giaoDien.xepDoc(
                    the,
                    giaoDien.nut("Thử kết nối lại", KieuNut.CHU) { manHinh.dongBoBanBeCloud() },
                    2
                )
            }
            giaoDien.xepDoc(khungTrangThai, giaoDien.the(the, mauNen, mauNen, 14), 0)
        }

        /** Lọc và nạp dữ liệu của mục bạn bè đang chọn. */
        fun hienDanhSach() {
            noiDungKhung.removeAllViews()
            val tuKhoa = boDau(tuKhoaBan)
            if (tabBanBe == 2) {
                hopThuDen(noiDungKhung, tuKhoa)
                return
            }
            if (tabBanBe == 1) {
                hienLoiMoi(noiDungKhung, tuKhoa)
                return
            }
            val daKetBan = moHinh.banDaKetNoi()
                .filter { tuKhoa.isBlank() || tuKhoa in boDau(it.ten + " " + it.id) }

            if (tuKhoa.isBlank()) {
                giaoDien.xepDoc(
                    noiDungKhung,
                    giaoDien.theHanhDong("Nhóm ăn trưa", "Mời bạn, đề xuất món và bình chọn", R.drawable.ic_friends) {
                        manHinh.moTrang(Trang.BINH_CHON)
                    },
                    8
                )
            }
            if (daKetBan.isEmpty()) {
                giaoDien.hienTrangTrong(noiDungKhung, "Không có bạn phù hợp", "Thêm bạn bằng ID hoặc thử đổi từ khóa.")
            }
            for (nguoiBan in daKetBan) {
                val dong = giaoDien.dong().also { giaoDien.datLeTrong(it, 10, 8) }
                dong.addView(giaoDien.anhDaiDien(chuCaiDau(nguoiBan.ten), 41))
                val noiDung = giaoDien.cot()
                giaoDien.xepDoc(noiDung, giaoDien.taoChu(nguoiBan.ten, 14, DoDamChu.DAM))
                giaoDien.xepDoc(noiDung, giaoDien.chuPhu("ID: " + nguoiBan.id + " · Xem lịch sử chia sẻ", 11), 2)
                giaoDien.chiaNgang(dong, noiDung, 9)
                dong.addView(giaoDien.nut("Gửi món", KieuNut.CHU) { chonMonGui(nguoiBan) })
                val theBan = giaoDien.the(dong, banKinh = 16)
                theBan.contentDescription = "Xem lịch sử chia sẻ với " + nguoiBan.ten
                theBan.setOnClickListener { manHinh.moTrang(Trang.LICH_SU_BAN_BE, nguoiBan.id) }
                giaoDien.xepDoc(noiDungKhung, theBan, 8)
            }
            if (tuKhoa.isBlank()) {
                val moTaThem = if (moHinhBanBe.trangThai.value?.coFirebase == true) {
                    "Tìm và kết nối bạn bè trên mọi thiết bị bằng ID"
                } else {
                    "Tìm tài khoản đã đăng ký trên thiết bị này"
                }
                giaoDien.xepDoc(
                    noiDungKhung,
                    giaoDien.theHanhDong("Thêm bạn bằng ID", moTaThem, R.drawable.ic_plus) { moiKetBan() },
                    11
                )
            }
        }

        fun veCacTab() {
            khungTab.removeAllViews()
            val soLoiMoi = moHinh.loiMoi().size
            val soHopThuMoi = soHopThuChuaDoc()
            val nhanHopThu = if (soHopThuMoi > 0) "Hộp thư ($soHopThuMoi)" else "Hộp thư"
            val cacTab = listOf("Tất cả", "Lời mời ($soLoiMoi)", nhanHopThu)
            giaoDien.xepDoc(
                khungTab,
                giaoDien.cacTheChon(cacTab, setOf(cacTab[tabBanBe.coerceIn(0, 2)]), true, true) {
                    tabBanBe = cacTab.indexOf(it.firstOrNull()).coerceAtLeast(0)
                    if (tabBanBe == 2) {
                        danhDauDaXemHopThu()
                        veCacTab()
                    }
                    hienDanhSach()
                },
                9
            )
        }

        giaoDien.xepDoc(trang.body, khungTab, 0)
        giaoDien.xepDoc(trang.body, noiDungKhung, 3)
        timKiem.input.doAfterTextChanged { tuKhoaBan = it.toString(); hienDanhSach() }

        val lamMoiTaiCho = {
            if (noiDungKhung.isAttachedToWindow) {
                veTrangThaiCloud()
                veCacTab()
                hienDanhSach()
            }
        }
        capNhatTrangHienTai = lamMoiTaiCho
        noiDungKhung.doOnDetach {
            if (capNhatTrangHienTai === lamMoiTaiCho) capNhatTrangHienTai = null
        }

        veTrangThaiCloud()
        veCacTab()
        hienDanhSach()
    }

    /** Hiển thị lời mời kết bạn đến và lời mời bạn đã gửi đi. */
    private fun hienLoiMoi(khungCha: LinearLayout, tuKhoa: String) {
        val loiMoiDen = moHinh.loiMoi()
            .filter { tuKhoa.isBlank() || tuKhoa in boDau(it.ten + " " + it.id) }
        val loiMoiDi = moHinh.loiMoiDaGui()
            .filter { tuKhoa.isBlank() || tuKhoa in boDau(it.ten + " " + it.id) }

        giaoDien.mucNoiDung(khungCha, "Lời mời đến (${loiMoiDen.size})", leTren = 8)
        if (loiMoiDen.isEmpty()) {
            giaoDien.xepDoc(khungCha, giaoDien.chuPhu("Chưa có lời mời kết bạn đang chờ."), 6)
        }
        for (nguoiBan in loiMoiDen) {
            val the = giaoDien.khungNoiDung(khungCha, nguoiBan.ten, "ID: " + nguoiBan.id, leTren = 8)
            giaoDien.capNut(
                the,
                giaoDien.nut("Chấp nhận") {
                    moHinhBanBe.traLoiLoiMoi(nguoiBan.id, dongY = true) { loi ->
                        if (loi != null) manHinh.baoNgan(loi)
                        else manHinh.baoNgan("Đã kết bạn với ${nguoiBan.ten}.")
                        manHinh.veLai()
                    }
                },
                giaoDien.nut("Bỏ qua", KieuNut.CO_VIEN) {
                    moHinhBanBe.traLoiLoiMoi(nguoiBan.id, dongY = false) { loi ->
                        if (loi != null) manHinh.baoNgan(loi)
                        manHinh.veLai()
                    }
                }
            )
        }

        giaoDien.mucNoiDung(khungCha, "Lời mời đã gửi (${loiMoiDi.size})")
        if (loiMoiDi.isEmpty()) {
            giaoDien.xepDoc(khungCha, giaoDien.chuPhu("Chưa có lời mời nào đang chờ đối phương chấp nhận."), 6)
        }
        for (nguoiNhan in loiMoiDi) {
            val the = giaoDien.khungNoiDung(khungCha, nguoiNhan.ten, "ID: " + nguoiNhan.id + " · Đang chờ chấp nhận", leTren = 8)
            giaoDien.xepDoc(
                the,
                giaoDien.nut("Hủy lời mời", KieuNut.CO_VIEN) {
                    moHinhBanBe.huyLoiMoiDaGui(nguoiNhan.id) { loi ->
                        if (loi != null) manHinh.baoNgan(loi)
                        else manHinh.baoNgan("Đã thu hồi lời mời.")
                        manHinh.veLai()
                    }
                },
                8
            )
        }
    }

    /** Nhập ID tài khoản để gửi lời mời kết bạn (hỗ trợ cả Firebase đa thiết bị và cục bộ). */
    private fun moiKetBan() {
        val noiDungHop = giaoDien.cot().also { giaoDien.datLeTrong(it, 21, 5) }
        val oNhap = giaoDien.oNhap(noiDungHop, "ID tài khoản của bạn", gioiHan = 60)
        oNhap.input.doAfterTextChanged { oNhap.root.error = null }
        val hopThoai = MaterialAlertDialogBuilder(manHinh)
            .setTitle("Thêm bạn bằng ID")
            .setView(noiDungHop)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Gửi lời mời", null)
            .create()
        hopThoai.show()
        val nutGui = hopThoai.getButton(DialogInterface.BUTTON_POSITIVE)
        nutGui.setOnClickListener {
            val idTaiKhoan = oNhap.input.text.toString().trim()
            if (idTaiKhoan.isEmpty()) {
                oNhap.root.error = "Hãy nhập ID tài khoản."
                return@setOnClickListener
            }
            nutGui.isEnabled = false
            nutGui.setText(R.string.dang_gui)
            moHinhBanBe.guiLoiMoiKetBan(idTaiKhoan) { loi ->
                if (!hopThoai.isShowing) return@guiLoiMoiKetBan
                if (loi == null) {
                    hopThoai.dismiss()
                    val thongBao = if (moHinhBanBe.trangThai.value?.coFirebase == true) {
                        "Đã gửi lời mời kết bạn qua Firebase."
                    } else {
                        "Đã gửi lời mời trong ứng dụng."
                    }
                    manHinh.baoNgan(thongBao)
                    manHinh.veLai()
                } else {
                    nutGui.isEnabled = true
                    nutGui.setText(R.string.gui_loi_moi)
                    oNhap.root.error = loi
                }
            }
        }
    }

    /** Hiện cuộc trao đổi món giữa hai tài khoản, mới nhất trước, kèm tùy chọn hủy kết bạn. */
    fun lichSuChiaSe(idBan: String) {
        val nguoiBan = moHinh.banDaKetNoi().firstOrNull { it.id == idBan }
        val trang = manHinh.trang(nguoiBan?.ten ?: "Lịch sử chia sẻ", "ID: " + idBan)
        if (nguoiBan == null) {
            giaoDien.hienTrangTrong(trang.body, "Không tìm thấy người bạn", "Kiểm tra lại danh sách đã kết bạn.")
            return
        }
        giaoDien.xepDoc(trang.body, giaoDien.nut("Gửi món cho " + nguoiBan.ten) { chonMonGui(nguoiBan) })
        val lichSu = moHinh.lichSuChiaSeVoiBan(idBan)
        giaoDien.mucNoiDung(trang.body, "Lịch sử chia sẻ món (" + lichSu.size + ")")
        if (lichSu.isEmpty()) {
            giaoDien.hienTrangTrong(
                trang.body,
                "Chưa chia sẻ món với nhau",
                "Sau khi quay món, nhấn Chia sẻ và chọn người bạn này. Món đã gửi sẽ xuất hiện tại đây."
            )
        }
        lichSu.forEach { bai ->
            val huong = if (bai.idNguoiViet == moHinh.idThanhVien) "Bạn đã gửi" else nguoiBan.ten + " đã gửi"
            val nguon = if (bai.idLuotQuay != null) " · Sau khi quay" else ""
            theChiaSe(trang.body, bai, huong + nguon)
        }
        giaoDien.xepDoc(
            trang.body,
            giaoDien.nut("Hủy kết bạn", KieuNut.CO_VIEN) {
                giaoDien.xacNhan(
                    "Hủy kết bạn với ${nguoiBan.ten}?",
                    "Hai bạn sẽ không còn thấy nhau trong danh sách bạn bè và không thể chia sẻ món trong ứng dụng.",
                    "Hủy kết bạn"
                ) {
                    moHinhBanBe.huyKetBan(nguoiBan.id) { loi ->
                        if (loi != null) {
                            manHinh.baoNgan(loi)
                        } else {
                            manHinh.baoNgan("Đã hủy kết bạn với ${nguoiBan.ten}.")
                            manHinh.quayLai()
                        }
                    }
                }
            },
            18
        )
    }

    /** Cho chọn món để gửi cho một người bạn. */
    @Suppress("DEPRECATION")
    private fun chonMonGui(nguoiBan: BanBe) {
        val cacGoiY = moHinh.duLieu.cacMon.filter { it.trangThai == TrangThaiMon.DANG_HIEN }
        if (cacGoiY.isEmpty()) {
            manHinh.baoNgan("Chưa có món công khai để gửi.")
            return
        }
        val idMonVuaQuay = moHinh.thanhVien.lichSu.firstOrNull()?.idMon
        val danhSach = cacGoiY.sortedByDescending { it.id == idMonVuaQuay }.map { mon ->
            val ghiChu = if (mon.id == idMonVuaQuay) manHinh.getString(R.string.mon_vua_quay_gui) else null
            DongMon(mon, moHinh.tinhSao(mon), daLuu = false, ghiChu = ghiChu)
        }
        val khung = DialogChonMonGuiBinding.inflate(manHinh.layoutInflater)
        val hop = BottomSheetDialog(manHinh)
        hop.setContentView(khung.root)
        hop.behavior.maxWidth = giaoDien.doiDpSangPx(540)
        val caoToiDa = (manHinh.resources.configuration.screenHeightDp * .8f).toInt().coerceIn(180, 620)
        hop.behavior.maxHeight = giaoDien.doiDpSangPx(caoToiDa)
        hop.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        hop.behavior.skipCollapsed = true
        hop.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        val boGan = DanhSachMonAdapter(giaoDien, xemMon = { mon ->
            if (hop.isShowing) {
                hop.dismiss()
                manHinh.moTrang(Trang.CHIA_SE, mon.id + "|" + nguoiBan.id)
            }
        })
        khung.nguoiNhan.text = manHinh.getString(R.string.nguoi_nhan_mon_gui, nguoiBan.ten)
        khung.danhSach.adapter = boGan
        khung.danhSach.itemAnimator = null
        khung.dong.setOnClickListener { hop.dismiss() }
        khung.tuKhoa.doAfterTextChanged { noiDung ->
            val tuKhoa = boDau(noiDung.toString())
            val ketQua = danhSach.filter { dong ->
                tuKhoa in boDau(dong.mon.ten + " " + dong.mon.loaiMon)
            }
            khung.trangTrong.isVisible = ketQua.isEmpty()
            khung.danhSach.isVisible = ketQua.isNotEmpty()
            boGan.submitList(ketQua) { khung.danhSach.scrollToPosition(0) }
        }
        hop.setOnDismissListener { khung.danhSach.adapter = null }
        khung.root.requestFocus()
        boGan.submitList(danhSach)
        hop.show()
    }

    /** Hiện các nhóm món đã nhận và đã gửi. */
    private fun hopThuDen(khungCha: LinearLayout, tuKhoa: String) {
        danhDauDaXemHopThu()
        /** Giữ các mục chia sẻ khớp tên món hoặc tên người gửi. */
        fun locTheoTuKhoa(cacGiaTri: List<BaiChiaSe>) = cacGiaTri.filter {
            tuKhoa.isEmpty() || tuKhoa in boDau(it.tenMon + " " + it.tenNguoiViet)
        }
        val daNhan = locTheoTuKhoa(moHinh.hopThuDen())
        val daGui = locTheoTuKhoa(moHinh.hopThuGui())
        giaoDien.mucNoiDung(khungCha, "Món được gửi tới bạn", leTren = 8)
        if (moHinh.taiKhoan == null) {
            giaoDien.xepDoc(
                khungCha,
                giaoDien.theHanhDong("Đăng nhập để mở hộp thư", "Xem món gửi đến ID tài khoản của bạn", R.drawable.ic_lock) {
                    manHinh.moTrang(Trang.DANG_NHAP)
                },
                8
            )
        } else if (daNhan.isEmpty()) {
            giaoDien.xepDoc(khungCha, giaoDien.chuPhu("Chưa có món được gửi đến."), 6)
        }
        daNhan.forEach { theChiaSe(khungCha, it, "Từ " + it.tenNguoiViet) }
        giaoDien.mucNoiDung(khungCha, "Món bạn đã gửi")
        if (daGui.isEmpty()) giaoDien.xepDoc(khungCha, giaoDien.chuPhu("Chưa có món đã gửi."), 6)
        daGui.forEach { theChiaSe(khungCha, it, "Đến " + it.nguoiNhan.joinToString(", ") { idTaiKhoan -> tenTheoId(idTaiKhoan) }) }
    }

    /** Thêm thẻ hiển thị món đã chia sẻ vào danh sách. */
    private fun theChiaSe(khungCha: LinearLayout, dongDuLieu: BaiChiaSe, noiLuu: String) {
        val muc = giaoDien.khungNoiDung(khungCha, dongDuLieu.tenMon, noiLuu + " · " + dinhDangNgay(dongDuLieu.thoiDiem), leTren = 8)
        if (dongDuLieu.tinNhan.isNotBlank()) giaoDien.xepDoc(muc, giaoDien.chuPhu(dongDuLieu.tinNhan), 5)
        if (moHinh.timMon(dongDuLieu.idMon)?.trangThai == TrangThaiMon.DANG_HIEN) {
            giaoDien.xepDoc(muc, giaoDien.nut("Xem món", KieuNut.NEN_HONG) { manHinh.moTrang(Trang.CHI_TIET, dongDuLieu.idMon) }, 7)
        }
    }

    /** Chuẩn bị nội dung và danh sách người nhận cho món được chọn. */
    fun trangChiaSe(thamSoTrang: String) {
        val trang = manHinh.trang("Chia sẻ với bạn bè", "Chọn người nhận và viết lời nhắn")
        val mon = moHinh.timMon(thamSoTrang.substringBefore('|'))?.takeIf { it.trangThai == TrangThaiMon.DANG_HIEN }
        if (mon == null) {
            giaoDien.hienTrangTrong(trang.body, "Món này chưa thể chia sẻ", "Chọn món công khai trong Khám phá.", "Khám phá") { manHinh.chuyenTab(Trang.KHAM_PHA) }
            return
        }
        giaoDien.theMon(trang.body, mon)
        val tinNhan = giaoDien.oNhap(trang.body, "Lời nhắn", "Hôm nay mình ăn món này nhé? 😋", gioiHan = 240, nhieuDong = true)
        val banBe = moHinh.banDaKetNoi()
        val nhanTheoId = banBe.associate { nguoiBan ->
            nguoiBan.id to if (banBe.count { it.ten == nguoiBan.ten } > 1) nguoiBan.ten + " · " + nguoiBan.id else nguoiBan.ten
        }
        val giaTriDienSan = banBe.firstOrNull { it.id == thamSoTrang.split('|').getOrNull(1).orEmpty() }
        var daChon = setOfNotNull(giaTriDienSan?.let { nhanTheoId[it.id] })
        val nhanSoLuong = giaoDien.chuPhu("", 12)
        lateinit var gui: com.google.android.material.button.MaterialButton
        gui = giaoDien.nut("") {
            val moiNguoi = banBe.filter { nhanTheoId[it.id] in daChon }
            if (moiNguoi.isNotEmpty()) {
                gui.isEnabled = false
                gui.setText(R.string.dang_gui)
                moHinhBanBe.chiaSe(
                    mon,
                    moiNguoi,
                    tinNhan.input.text.toString(),
                    thamSoTrang.split('|').getOrNull(2)?.takeIf { it.isNotBlank() }
                ) { banGhi, loi ->
                    if (loi != null) manHinh.baoNgan(loi)
                    if (banGhi != null) {
                        manHinh.thayTrang(Trang.DA_CHIA_SE, banGhi.id)
                    } else {
                        gui.isEnabled = daChon.isNotEmpty()
                        gui.text = if (daChon.isEmpty()) "Gửi món" else "Gửi cho " + daChon.size + " bạn"
                    }
                }
            }
        }
        /** Cập nhật số người nhận và trạng thái nút gửi. */
        fun capNhat() {
            nhanSoLuong.text = if (daChon.isEmpty()) "Chọn ít nhất một bạn để gửi trong app." else "Đã chọn " + daChon.size + " bạn"
            gui.text = if (daChon.isEmpty()) "Gửi món" else "Gửi cho " + daChon.size + " bạn"
            gui.isEnabled = daChon.isNotEmpty()
        }
        giaoDien.mucNoiDung(trang.body, "Chọn bạn bè")
        giaoDien.xepDoc(trang.body, nhanSoLuong, 4)
        giaoDien.xepDoc(trang.body, giaoDien.cacTheChon(nhanTheoId.values.toList(), daChon) { daChon = it; capNhat() }, 4)
        if (banBe.isEmpty()) giaoDien.xepDoc(trang.body, giaoDien.chuPhu("Hãy chấp nhận lời mời trong tab Bạn bè.", 12), 5)
        giaoDien.xepDoc(trang.body, gui, 10)
        capNhat()
        giaoDien.mucNoiDung(trang.body, "Hoặc chia sẻ qua")
        val lienKet = manHinh.lienKetBanDo(mon.ten)
        /** Tạo nội dung chia sẻ gồm tên món, giá, lời nhắn và liên kết. */
        fun noiDungChiaSe() = listOf(mon.ten + " · " + dinhDangTien(mon.gia), tinNhan.input.text.toString().trim(), lienKet)
            .filter { it.isNotBlank() }.joinToString("\n")
        giaoDien.capNut(
            trang.body,
            giaoDien.nut("Zalo", KieuNut.CO_VIEN) { manHinh.chiaSeQuaUngDung(noiDungChiaSe(), "com.zing.zalo") },
            giaoDien.nut("Messenger", KieuNut.CO_VIEN) { manHinh.chiaSeQuaUngDung(noiDungChiaSe(), "com.facebook.orca") },
            7
        )
        giaoDien.xepDoc(trang.body, giaoDien.nut("Sao chép liên kết tìm món", KieuNut.CHU) { manHinh.saoChep(lienKet) }, 5)
    }

    /** Mở chi tiết một mục chia sẻ đã lưu. */
    fun daChiaSe(id: String) {
        val trang = manHinh.trang("Đã chia sẻ")
        val dongDuLieu = moHinh.hopThuGui().firstOrNull { it.id == id }
        if (dongDuLieu == null) {
            giaoDien.hienTrangTrong(trang.body, "Không tìm thấy món đã gửi", "Bạn có thể kiểm tra hộp thư.", "Bạn bè") { manHinh.chuyenTab(Trang.BAN_BE) }
            return
        }
        val theNoiDung = giaoDien.cot().apply { gravity = Gravity.CENTER_HORIZONTAL }
        giaoDien.datLeTrong(theNoiDung, 16, 24)
        theNoiDung.addView(giaoDien.anhDaiDien("✓", 73, R.color.surface, R.color.green))
        val tieuDeGui = if (moHinhBanBe.trangThai.value?.coFirebase == true) "Đã gửi qua Firebase" else "Đã gửi trong ứng dụng"
        giaoDien.xepDoc(theNoiDung, giaoDien.taoChu(tieuDeGui, 23, DoDamChu.RAT_DAM).apply { gravity = Gravity.CENTER }, 12)
        giaoDien.xepDoc(theNoiDung, giaoDien.chuPhu(dongDuLieu.tenMon).apply { gravity = Gravity.CENTER }, 4)
        giaoDien.xepDoc(theNoiDung, giaoDien.taoChu(dongDuLieu.nguoiNhan.joinToString(", ") { tenTheoId(it) }, 14, DoDamChu.DAM).apply { gravity = Gravity.CENTER }, 6)
        giaoDien.xepDoc(trang.body, giaoDien.the(theNoiDung, R.color.green_soft, R.color.green_soft, 22), 8)
        giaoDien.xepDoc(
            trang.body,
            giaoDien.nut(if (manHinh.coLuotQuayDeVe()) "Về kết quả gacha" else "Quay lại") { manHinh.veKetQuaQuay() },
            16
        )
        giaoDien.xepDoc(trang.body, giaoDien.nut("Xem danh sách bạn bè", KieuNut.CO_VIEN) { manHinh.chuyenTab(Trang.BAN_BE) }, 8)
    }

    /** Hiện phiên bình chọn, lựa chọn của tài khoản và kết quả. */
    fun trangBinhChon(id: String) {
        if (id.isBlank()) {
            val tieuDePhu = if (moHinhBanBe.trangThai.value?.coFirebase == true) {
                "Bình chọn thời gian thực cùng bạn bè qua Firebase"
            } else {
                "Bình chọn giữa các tài khoản trên thiết bị"
            }
            val trang = manHinh.trang("Nhóm ăn trưa", tieuDePhu)
            val cacCuocBinhChon = moHinh.cuocBinhChonCuaToi()
            giaoDien.xepDoc(trang.body, giaoDien.nut("Tạo cuộc bình chọn") { manHinh.moTrang(Trang.TAO_BINH_CHON) })
            if (cacCuocBinhChon.isEmpty()) {
                giaoDien.hienTrangTrong(trang.body, "Chưa có cuộc bình chọn", "Chọn bạn tham gia và ít nhất hai món để bắt đầu.")
            }
            for (binhChon in cacCuocBinhChon) {
                val trangThai = when {
                    binhChon.idMonThang != null -> "Đã chốt"
                    binhChon.dangMo() -> "Đang bình chọn"
                    else -> "Đã hết giờ"
                }
                giaoDien.xepDoc(
                    trang.body,
                    giaoDien.theHanhDong(
                        binhChon.tieuDe,
                        trangThai + " · " + binhChon.nguoiThamGia.size + " người",
                        R.drawable.ic_friends
                    ) { manHinh.moTrang(Trang.BINH_CHON, binhChon.id) },
                    9
                )
            }
            return
        }
        val binhChon = moHinh.cuocBinhChonCuaToi().firstOrNull { it.id == id }
        if (binhChon == null) {
            val trang = manHinh.trang("Nhóm ăn trưa")
            giaoDien.hienTrangTrong(trang.body, "Bạn chưa tham gia nhóm này", "Kiểm tra các cuộc bình chọn được mời.", "Về danh sách") { manHinh.quayLai() }
            return
        }

        val trang = manHinh.trang(binhChon.tieuDe, "Tạo bởi " + tenTaiKhoan(binhChon.idNguoiTao))
        val cacTen = binhChon.nguoiThamGia.joinToString(", ", transform = ::tenTaiKhoan)
        giaoDien.khungNoiDung(trang.body, "Thành viên (" + binhChon.nguoiThamGia.size + ")", cacTen, leTren = 0)
        val dongHo = giaoDien.nhanBoGoc("")
        giaoDien.xepDoc(trang.body, dongHo, 10)
        val dangMo = binhChon.dangMo()
        /** Cập nhật thời gian còn lại của cuộc bình chọn và dọn callback khi thoát trang. */
        val capNhatDongHo = object : Runnable {
            override fun run() {
                if (!dongHo.isAttachedToWindow) return
                val conLai = ((binhChon.lucHetHan - System.currentTimeMillis() + 999) / 1000L).coerceAtLeast(0)
                dongHo.text = when {
                    binhChon.idMonThang != null -> "Đã chốt món"
                    conLai == 0L -> "Đã hết thời gian bỏ phiếu"
                    else -> String.format(Locale.US, "Còn %02d:%02d", conLai / 60, conLai % 60)
                }
                if (binhChon.dangMo()) dongHo.postDelayed(this, 1000L)
                else if (dangMo && manHinh.trangHienTai == Trang.BINH_CHON && manHinh.thamSoTrang == id) manHinh.veLai()
            }
        }
        dongHo.doOnDetach { dongHo.removeCallbacks(capNhatDongHo) }
        dongHo.post(capNhatDongHo)
        giaoDien.mucNoiDung(trang.body, "Món đề xuất")
        giaoDien.xepDoc(trang.body, giaoDien.chuPhu(if (binhChon.choChonNhieu) "Bạn có thể chọn nhiều món." else "Mỗi người chọn một món."), 4)
        val phieuCuaToi = binhChon.phieuChon[moHinh.idThanhVien].orEmpty()
        for (mon in binhChon.cacMon) {
            val daChon = mon.id in phieuCuaToi
            val noiDungKhung = giaoDien.cot().also { giaoDien.datLeTrong(it, 13, 11) }
            val hang = giaoDien.dong()
            giaoDien.chiaNgang(hang, giaoDien.taoChu(mon.ten, 17, DoDamChu.DAM))
            hang.addView(giaoDien.nhanBoGoc(binhChon.dem(mon.id).toString() + " phiếu"))
            giaoDien.xepDoc(noiDungKhung, hang)
            giaoDien.xepDoc(noiDungKhung, giaoDien.chuPhu(dinhDangTien(mon.gia) + if (daChon) " · Bạn đã chọn" else ""), 4)
            val the = giaoDien.the(
                noiDungKhung,
                if (daChon) R.color.rose else R.color.surface,
                if (daChon) R.color.rose_border else R.color.line
            )
            the.isSelected = daChon
            if (dangMo) {
                the.setOnClickListener {
                    val tiepTheo = when {
                        daChon -> phieuCuaToi - mon.id
                        binhChon.choChonNhieu -> phieuCuaToi + mon.id
                        else -> setOf(mon.id)
                    }
                    moHinhBanBe.boPhieu(id, tiepTheo) { thanhCong, loi ->
                        if (!thanhCong || loi != null) manHinh.baoNgan(loi ?: "Cuộc bình chọn đã đóng.")
                        manHinh.veLai()
                    }
                }
            }
            giaoDien.xepDoc(trang.body, the, 9)
        }
        val monThang = binhChon.cacMon.firstOrNull { it.id == binhChon.idMonThang }
        if (monThang != null) {
            val tomTat = giaoDien.khungNoiDung(trang.body, "Đã chốt · " + monThang.ten, dinhDangTien(monThang.gia) + " / suất")
            giaoDien.xepDoc(tomTat, giaoDien.nut("Chia tiền", KieuNut.CO_VIEN) { chiaTien(monThang, binhChon.nguoiThamGia.size) }, 8)
        } else if (binhChon.idNguoiTao == moHinh.idThanhVien) {
            giaoDien.xepDoc(
                trang.body,
                giaoDien.nut("Chốt món & chia tiền") {
                    val cacMonDanDau = binhChon.cacMonDanDau()
                    /** Lưu món thắng được người tạo chọn trong nhóm dẫn đầu. */
                    fun chotMon(mon: MonBinhChon) {
                        moHinhBanBe.chotBinhChon(id, mon.id) { thanhCong, loi ->
                            if (loi != null) manHinh.baoNgan(loi)
                            if (thanhCong) {
                                manHinh.veLai()
                                chiaTien(mon, binhChon.nguoiThamGia.size)
                            } else {
                                manHinh.veLai()
                            }
                        }
                    }
                    if (cacMonDanDau.size > 1) {
                        val nhan = if (binhChon.phieuChon.isEmpty()) "Chọn món để chốt khi chưa có phiếu"
                        else "Chọn món trong các kết quả bằng phiếu"
                        giaoDien.chon(nhan, cacMonDanDau.map { it.ten }) { chotMon(cacMonDanDau[it]) }
                    } else {
                        cacMonDanDau.firstOrNull()?.let { mon ->
                            giaoDien.xacNhan("Chốt " + mon.ten + "?", "Sau khi chốt, cuộc bình chọn sẽ đóng.", "Chốt món") {
                                chotMon(mon)
                            }
                        }
                    }
                },
                14
            )
        }
        if (binhChon.idNguoiTao == moHinh.idThanhVien) {
            giaoDien.xepDoc(
                trang.body,
                giaoDien.nut("Xóa cuộc bình chọn", KieuNut.CHU) {
                    giaoDien.xacNhan(
                        "Xóa cuộc bình chọn này?",
                        "Cuộc bình chọn sẽ bị gỡ khỏi danh sách của các thành viên.",
                        "Xóa"
                    ) {
                        moHinhBanBe.xoaBinhChon(id) { loi ->
                            if (loi != null) manHinh.baoNgan(loi)
                            else manHinh.baoNgan("Đã xóa cuộc bình chọn.")
                            manHinh.quayLai()
                        }
                    }
                },
                8
            )
        }
    }

    /** Mở các bước chọn người và món để tạo cuộc bình chọn. */
    fun taoBinhChon() {
        val trang = manHinh.trang("Tạo cuộc bình chọn")
        val banBe = moHinh.banDaKetNoi()
        if (banBe.isEmpty()) {
            giaoDien.hienTrangTrong(trang.body, "Cần ít nhất một người bạn", "Thêm bạn bằng ID rồi chờ người đó chấp nhận.", "Thêm bạn") { moiKetBan() }
            return
        }
        val cacGoiY = moHinh.duLieu.cacMon.filter { it.trangThai == TrangThaiMon.DANG_HIEN }
        val nguoiDaChon = mutableSetOf<String>()
        val monDaChon = mutableSetOf<String>()
        val tieuDe = giaoDien.oNhap(trang.body, "Tên cuộc bình chọn", "Bữa trưa hôm nay", gioiHan = 70, leTren = 0)
        tieuDe.input.doAfterTextChanged { tieuDe.root.error = null }
        val khungSoan = giaoDien.cot()
        giaoDien.xepDoc(trang.body, khungSoan, 12)
        var nhieuLuaChon = true

        /** Gắn lựa chọn và cập nhật tập các mục đã chọn khi bấm. */
        fun ganLuaChon(theNoiDung: LinearLayout, nhan: String, id: String, luaChon: MutableSet<String>) {
            val hop = com.google.android.material.checkbox.MaterialCheckBox(manHinh).apply {
                text = nhan
                textSize = 15f
                typeface = giaoDien.phongChu(DoDamChu.DAM_VUA)
                setTextColor(giaoDien.layMau(R.color.ink))
                minHeight = giaoDien.doiDpSangPx(48)
                isChecked = id in luaChon
                setOnCheckedChangeListener { _, daDanhDau ->
                    if (daDanhDau) luaChon.add(id) else luaChon.remove(id)
                }
            }
            giaoDien.xepDoc(theNoiDung, hop, 2)
        }

        /** Hiện danh sách món có thể đưa vào cuộc bình chọn. */
        fun chonMon(veDanhSachBan: () -> Unit) {
            khungSoan.removeAllViews()
            val cacMuc = giaoDien.khungNoiDung(khungSoan, "2. Chọn món đề xuất", "Chọn ít nhất hai món công khai.", leTren = 0)
            for (mon in cacGoiY) ganLuaChon(cacMuc, mon.ten + " · " + dinhDangTien(mon.gia), mon.id, monDaChon)
            giaoDien.congTac(khungSoan, "Cho phép chọn nhiều món", "Mỗi người có thể bỏ phiếu cho nhiều lựa chọn.", nhieuLuaChon) {
                nhieuLuaChon = it
            }
            lateinit var nutMo: com.google.android.material.button.MaterialButton
            nutMo = giaoDien.nut("Mở bình chọn") {
                val ten = tieuDe.input.text.toString().trim()
                if (ten.isEmpty()) {
                    tieuDe.root.error = "Hãy đặt tên cho cuộc bình chọn."
                    trang.scrollArea.smoothScrollTo(0, 0)
                } else if (monDaChon.size < 2) {
                    manHinh.baoNgan("Chọn ít nhất hai món đề xuất.")
                } else {
                    nutMo.isEnabled = false
                    nutMo.setText(R.string.dang_tao)
                    moHinhBanBe.taoBinhChon(ten, nguoiDaChon.toSet(), monDaChon.toSet(), nhieuLuaChon) { daTao, loi ->
                        if (loi != null) manHinh.baoNgan(loi)
                        if (daTao != null) {
                            manHinh.thayTrang(Trang.BINH_CHON, daTao.id)
                        } else {
                            nutMo.isEnabled = true
                            nutMo.setText(R.string.mo_binh_chon)
                        }
                    }
                }
            }
            giaoDien.xepDoc(khungSoan, nutMo, 13)
            giaoDien.xepDoc(khungSoan, giaoDien.nut("Đổi người tham gia", KieuNut.CHU, veDanhSachBan), 5)
            trang.scrollArea.post { trang.scrollArea.scrollTo(0, 0) }
        }

        /** Hiện danh sách bạn bè để chọn người tham gia. */
        fun chonNguoi() {
            khungSoan.removeAllViews()
            val moiNguoi = giaoDien.khungNoiDung(khungSoan, "1. Thêm người tham gia", "Bạn được tự động thêm vào nhóm.", leTren = 0)
            for (nguoiBan in banBe) ganLuaChon(moiNguoi, nguoiBan.ten + " · ID: " + nguoiBan.id, nguoiBan.id, nguoiDaChon)
            giaoDien.xepDoc(
                khungSoan,
                giaoDien.nut("Tiếp tục chọn món") {
                    if (nguoiDaChon.isEmpty()) manHinh.baoNgan("Chọn ít nhất một người bạn.")
                    else chonMon(::chonNguoi)
                },
                12
            )
            trang.scrollArea.post { trang.scrollArea.scrollTo(0, 0) }
        }

        chonNguoi()
    }

    /** Tính và hiển thị số tiền mỗi người cần trả. */
    private fun chiaTien(mon: MonBinhChon, soNguoi: Int) {
        val theNoiDung = giaoDien.cot().also { giaoDien.datLeTrong(it, 20, 8) }
        val soSuat = (soNguoi + mon.khauPhan - 1) / mon.khauPhan
        val tongSo = giaoDien.oNhap(
            theNoiDung,
            "Tổng tiền (đ)",
            (mon.gia.toLong() * soSuat).toString(),
            InputType.TYPE_CLASS_NUMBER,
            gioiHan = 9
        )
        val moiNguoi = giaoDien.oNhap(theNoiDung, "Số người", soNguoi.toString(), InputType.TYPE_CLASS_NUMBER, gioiHan = 3)
        val ketQua = giaoDien.taoChu("", 17, DoDamChu.DAM, R.color.accent)
        /** Tính lại chi phí theo số phần và số người đang nhập. */
        fun capNhat() {
            val giaTri = tongSo.input.text.toString().toLongOrNull() ?: 0L
            val kichCo = moiNguoi.input.text.toString().toIntOrNull() ?: 0
            ketQua.text = if (giaTri <= 0 || kichCo <= 0) "Nhập tổng tiền và số người."
            else dinhDangTien(giaTri / kichCo) + " mỗi người" + if (giaTri % kichCo > 0) " · Dư " + dinhDangTien(giaTri % kichCo) else ""
        }
        tongSo.input.doAfterTextChanged { capNhat() }
        moiNguoi.input.doAfterTextChanged { capNhat() }
        giaoDien.xepDoc(theNoiDung, ketQua, 12)
        capNhat()
        MaterialAlertDialogBuilder(manHinh).setTitle("Chia tiền · " + mon.ten).setView(theNoiDung)
            .setPositiveButton("Xong", null).show()
    }

    /** Tìm tên hiển thị theo mã tài khoản. */
    private fun tenTaiKhoan(id: String) = moHinh.duLieu.cacTaiKhoan.firstOrNull { it.id == id }?.ten ?: "Thành viên"

    /** Tìm tên hiển thị theo ID tài khoản. */
    private fun tenTheoId(idTaiKhoan: String) = moHinh.duLieu.cacTaiKhoan.firstOrNull { it.id == idTaiKhoan }?.ten ?: idTaiKhoan

    companion object {
        private const val TEP_THONG_BAO = "thong_bao_ban_be"
    }
}
