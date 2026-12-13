package vn.homnayangi.app.ui

import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.ImageView
import androidx.core.view.doOnAttach
import androidx.core.view.doOnDetach
import androidx.core.view.isVisible
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.homnayangi.app.ManHinhChinh
import vn.homnayangi.app.R
import vn.homnayangi.app.model.MonAn
import vn.homnayangi.app.model.BoLocMon
import vn.homnayangi.app.model.TrangThaiMon
import vn.homnayangi.app.model.TrangThaiDanhGia
import vn.homnayangi.app.model.CheDoQuay
import vn.homnayangi.app.model.dinhDangTien
import vn.homnayangi.app.databinding.ContentBoLocBinding
import vn.homnayangi.app.databinding.ContentChiTietBinding
import vn.homnayangi.app.databinding.ContentGrabBinding
import vn.homnayangi.app.databinding.ContentHomeBinding
import vn.homnayangi.app.databinding.ContentKetQuaBinding
import vn.homnayangi.app.databinding.ContentWelcomeBinding

class TrangMonAn(private val manHinh: ManHinhChinh) {
    private val giaoDien get() = manHinh.giaoDien
    private val moHinh get() = manHinh.moHinh
    private var boAnh: ViewPager2? = null

    /** Mở trang chào mừng từ XML và lưu trạng thái sau khi bấm Bắt đầu. */
    fun chaoMung() {
        val trang = manHinh.trang("")
        val khung = ContentWelcomeBinding.inflate(manHinh.layoutInflater, trang.body, false)
        khung.batDau.setOnClickListener {
            moHinh.hoanTatChaoMung()
            manHinh.chuyenTab(Trang.TRANG_CHU)
        }
        trang.body.addView(khung.root)
    }

    /** Gán lời chào, sự kiện, ảnh và thời tiết vào Trang chủ đã khai báo trong XML. */
    fun trangChu() {
        val trang = manHinh.trang("")
        val khung = ContentHomeBinding.inflate(manHinh.layoutInflater, trang.body, false)
        khung.loiChao.text = moHinh.taiKhoan?.ten?.let { manHinh.getString(R.string.chao_ten, it) }
            ?: manHinh.getString(R.string.chao_khach)
        androidx.core.view.ViewCompat.setAccessibilityHeading(khung.tuaTrangChu, true)
        khung.hoSo.setOnClickListener { manHinh.moTrang(Trang.HO_SO) }
        khung.quayMon.setOnClickListener { manHinh.quayMon() }
        khung.xemTatCa.setOnClickListener { manHinh.moKhamPha() }
        ganCheDoQuay(khung)

        ganLoaiMon(khung.theMonNuoc, khung.anhMonNuoc, R.string.loai_mon_nuoc, "pho")
        ganLoaiMon(khung.theComMi, khung.anhComMi, R.string.loai_com_mi, "com_tam")
        ganLoaiMon(khung.theHealthy, khung.anhHealthy, R.string.loai_healthy, "salad")
        ganLoaiMon(khung.theAnVat, khung.anhAnVat, R.string.loai_an_vat, "goi_cuon")

        trang.body.addView(khung.root)
        ganThoiTiet(manHinh, khung.thoiTiet, trangChu = true, conMo = { khung.root.isAttachedToWindow }, doiDuLieu = {})
        val monBanner = listOf("pho", "com_tam", "bun_cha", "banh_mi", "goi_cuon", "salad")
            .mapNotNull(::timMon)
        chayBanner(manHinh, khung, monBanner)

        // Nút nổi trên vùng cuộn. Padding cuối ở content_home.xml để cuộn thẻ cuối lên khỏi nút.
        trang.chatButton.isVisible = true
        trang.chatButton.setOnClickListener { manHinh.moChat() }
    }

    /** Đồng bộ ba nút chọn chế độ quay với lựa chọn đang lưu trong Activity. */
    private fun ganCheDoQuay(khung: ContentHomeBinding) {
        val cacNut = mapOf(CheDoQuay.NGAU_NHIEN to khung.ngauNhien, CheDoQuay.NGAN_SACH to khung.nganSach,
            CheDoQuay.THOI_TIET to khung.theoThoiTiet)
        /** Đánh dấu nút của chế độ quay đang chọn. */
        fun hienLuaChon() {
            for ((cheDo, nut) in cacNut) {
                val chon = manHinh.cheDoQuay == cheDo
                nut.isSelected = chon
                androidx.core.view.ViewCompat.setStateDescription(nut, if (chon) manHinh.getString(R.string.da_chon) else null)
            }
        }
        cacNut.forEach { (cheDo, nut) ->
            nut.setOnClickListener {
                manHinh.cheDoQuay = cheDo
                hienLuaChon()
            }
        }
        hienLuaChon()
    }

    /** Điền ảnh đại diện hiện hành và mở Khám phá theo loại của thẻ. */
    private fun ganLoaiMon(the: View, anh: ImageView, @androidx.annotation.StringRes loai: Int, idMon: String) {
        val ten = manHinh.getString(loai)
        val mon = moHinh.timMon(idMon)?.takeIf { it.trangThai == TrangThaiMon.DANG_HIEN && it.loaiMon == ten }
            ?: moHinh.monDuocXem().firstOrNull { it.loaiMon == ten }
        if (mon != null) giaoDien.ganAnhMon(anh, mon, banKinh = 12)
        else anh.setImageResource(R.drawable.ic_meal)
        the.setOnClickListener { manHinh.moKhamPha(ten) }
    }

    /** Hiển thị bộ lọc món hoặc tùy chọn ngân sách của người dùng. */
    fun boLoc(nguon: String) {
        val caNhan = nguon == "budget"
        val tuyChon = moHinh.thanhVien.tuyChon
        var loc = if (caNhan) BoLocMon(tuyChon.giaThapNhat, tuyChon.giaCaoNhat, diemToiThieu = tuyChon.saoToiThieu) else manHinh.boLocMon
        val trang = manHinh.trang(if (caNhan) "Ngân sách mỗi bữa" else "Bộ lọc món ăn")
        val khung = ContentBoLocBinding.inflate(manHinh.layoutInflater, trang.body, false)

        /** Cập nhật khoảng giá và số món khớp bộ lọc. */
        fun hienSoMon() {
            khung.khoangGia.text = khoangGia(loc.giaThapNhat, loc.giaCaoNhat)
            if (caNhan) {
                khung.trangThai.setText(R.string.ap_dung_ngan_sach)
                khung.apDung.setText(R.string.luu_tuy_chon)
            } else {
                val thoiTiet = moHinh.thoiTiet.takeIf { nguon == "weather" && manHinh.duBao != null }
                val soMon = moHinh.locDanhMuc(manHinh.tuKhoa, null, thoiTiet, loc, manHinh.cachSapXep).size
                khung.trangThai.text = loc.cacLoai.joinToString(" · ").ifBlank { "Tất cả loại món" }
                khung.apDung.text = manHinh.getString(R.string.hien_so_mon, soMon)
            }
        }

        khung.apDung.setOnClickListener {
            if (caNhan) {
                moHinh.capNhatTuyChon(tuyChon.copy(giaThapNhat = loc.giaThapNhat, giaCaoNhat = loc.giaCaoNhat, saoToiThieu = loc.diemToiThieu))
            } else {
                manHinh.boLocMon = loc
                manHinh.loaiChonNhanh = null
            }
            manHinh.quayLai(cuonLenDau = true)
        }
        khung.mucGia.setLabelFormatter { if (it >= 250f) "Không giới hạn" else dinhDangTien(it.toInt() * 1_000) }
        val tren = (loc.giaCaoNhat.coerceIn(0, 250_000) / 1_000).toFloat()
        val duoi = (loc.giaThapNhat.coerceIn(0, 249_000) / 1_000).toFloat().coerceAtMost(tren)
        khung.mucGia.setValues(duoi, tren)
        khung.mucGia.addOnChangeListener { thanh, _, _ ->
            val (tu, den) = thanh.values
            loc = loc.copy(giaThapNhat = (tu * 1_000).toInt(), giaCaoNhat = if (den >= 250f) Int.MAX_VALUE else (den * 1_000).toInt())
            hienSoMon()
        }
        khung.giaThap.setOnClickListener { khung.mucGia.setValues(0f, 30f) }
        khung.giaVua.setOnClickListener { khung.mucGia.setValues(30f, 50f) }
        khung.giaCao.setOnClickListener { khung.mucGia.setValues(50f, 100f) }
        khung.giaRatCao.setOnClickListener { khung.mucGia.setValues(100f, 250f) }
        khung.khungLoai.isVisible = !caNhan
        if (!caNhan) {
            khung.chonLoai.addView(giaoDien.cacTheChon(moHinh.duLieu.cacLoai, loc.cacLoai) {
                loc = loc.copy(cacLoai = it)
                hienSoMon()
            })
        }
        val theoSao = linkedMapOf("Tất cả" to 0.0, "3,0 ★" to 3.0, "4,0 ★" to 4.0, "4,5 ★" to 4.5, "4,8 ★" to 4.8)
        val dangChon = theoSao.entries.firstOrNull { it.value == loc.diemToiThieu }?.key ?: "Tất cả"
        khung.chonSao.addView(giaoDien.cacTheChon(theoSao.keys.toList(), setOf(dangChon), chonMot = true, batBuoc = true) {
            loc = loc.copy(diemToiThieu = theoSao[it.firstOrNull()] ?: 0.0)
            hienSoMon()
        })
        trang.headerActions.addView(giaoDien.nut("Đặt lại", KieuNut.CHU) {
            if (caNhan) {
                moHinh.capNhatTuyChon(tuyChon.copy(giaThapNhat = 30_000, giaCaoNhat = 100_000, saoToiThieu = 0.0))
            } else manHinh.boLocMon = BoLocMon()
            manHinh.veLai()
        })
        hienSoMon()
        trang.body.addView(khung.root)
    }

    /** Gán món, bộ ảnh, dị ứng và danh sách đánh giá vào bố cục chi tiết. */
    fun chiTiet(id: String) {
        val mon = timMon(id) ?: return baoThieuMon()
        val trang = manHinh.trang("Chi tiết món")
        val congKhai = mon.trangThai == TrangThaiMon.DANG_HIEN
        if (congKhai) {
            trang.headerActions.addView(giaoDien.nutBieuTuong(R.drawable.ic_share, "Chia sẻ món") { manHinh.moTrang(Trang.CHIA_SE, mon.id) })
        }
        val nutTim = giaoDien.nutBieuTuong(R.drawable.ic_heart, manHinh.getString(R.string.luu_mon_yeu_thich)) {}
        giaoDien.ganNutTim(nutTim, mon.id)
        trang.headerActions.addView(nutTim)

        val khung = ContentChiTietBinding.inflate(manHinh.layoutInflater, trang.body, false)
        khung.nhanLoai.text = if (congKhai) mon.loaiMon else mon.trangThai.nhan
        khung.tenMon.text = mon.ten
        khung.giaMon.text = dinhDangTien(mon.gia)
        khung.saoMon.text = nhanSao(mon)
        ganBoAnh(manHinh, khung.thuVienAnh, mon, manHinh.anhChiTiet)
        val anh = khung.thuVienAnh.boAnh
        boAnh = anh
        anh.doOnAttach { it.doOnDetach { if (boAnh === anh) boAnh = null } }

        khung.diUng.isVisible = mon.chatGayDiUng.isNotEmpty()
        khung.noiDungDiUng.text = mon.chatGayDiUng.joinToString(" · ")
        khung.timQuan.setOnClickListener { manHinh.timQuanGanDay(mon.id) }
        khung.moTaMon.text = mon.moTa.ifBlank { manHinh.getString(R.string.chua_co_mo_ta) }
        khung.xuatXuPhut.text = manHinh.getString(R.string.dinh_dang_xuat_xu_phut, mon.xuatXu, mon.soPhut)
        khung.nguyenLieu.isVisible = mon.nguyenLieu.isNotEmpty()
        khung.noiDungNguyenLieu.text = mon.nguyenLieu.joinToString(" · ")
        khung.khungDanhGia.isVisible = congKhai
        if (congKhai) hienDanhGia(khung, mon)
        trang.body.addView(khung.root)
    }

    /** Trả ảnh đang chọn để khôi phục đúng vị trí khi quay lại hoặc xoay máy. */
    internal fun soAnhDangXem(): Int = boAnh?.currentItem ?: 0

    /** Thêm các đánh giá theo dữ liệu, gồm quyền viết và báo cáo. */
    private fun hienDanhGia(khung: ContentChiTietBinding, mon: MonAn) {
        val danhGia = moHinh.duLieu.danhGia.filter {
            it.idMon == mon.id && (it.trangThai != TrangThaiDanhGia.CHO_DUYET || it.idNguoiViet == moHinh.idThanhVien)
        }
        val cuaToi = danhGia.firstOrNull { it.idNguoiViet == moHinh.idThanhVien }
        khung.tieuDeDanhGia.text = manHinh.getString(R.string.danh_gia_mon_count,
            danhGia.count { it.trangThai != TrangThaiDanhGia.CHO_DUYET })
        khung.vietDanhGia.setText(if (cuaToi == null) R.string.viet_danh_gia else R.string.sua_danh_gia)
        khung.vietDanhGia.setOnClickListener {
            if (manHinh.canDangNhap("viết đánh giá")) moDanhGia(mon)
        }
        khung.danhGiaTrong.isVisible = danhGia.isEmpty()
        danhGia.forEach { muc ->
            val the = giaoDien.khungNoiDung(khung.danhSachDanhGia, muc.tenNguoiViet, leTren = 8)
            giaoDien.xepDoc(the, giaoDien.taoChu("★".repeat(muc.soSao.coerceIn(1, 5)), 19, DoDamChu.DAM, R.color.gold), 3)
            if (muc.trangThai == TrangThaiDanhGia.CHO_DUYET) giaoDien.xepDoc(the, giaoDien.chuPhu("Đánh giá đang được phê duyệt."), 3)
            if (muc.noiDung.isNotBlank()) giaoDien.xepDoc(the, giaoDien.taoChu(muc.noiDung, 15), 3)
            if (muc.idNguoiViet != moHinh.idThanhVien && muc.trangThai == TrangThaiDanhGia.DA_DANG) {
                giaoDien.xepDoc(the, giaoDien.nut("Báo cáo nội dung", KieuNut.CHU) {
                    if (manHinh.canDangNhap("báo cáo nội dung")) {
                        giaoDien.xacNhan("Báo cáo đánh giá", "Gửi đánh giá này cho quản trị viên xem xét?", "Báo cáo") {
                            moHinh.baoCaoDanhGia(muc.id)
                            manHinh.baoNgan("Đã gửi báo cáo.")
                            manHinh.veLai()
                        }
                    }
                }, chieuRong = ViewGroup.LayoutParams.WRAP_CONTENT)
            }
        }
    }

    /** Cho chọn số sao và lưu nội dung đánh giá của người đang đăng nhập. */
    private fun moDanhGia(mon: MonAn) {
        val noiDungKhung = giaoDien.cot().also { giaoDien.datLeTrong(it, 18, 5) }
        val truocDo = moHinh.duLieu.danhGia.firstOrNull { it.idMon == mon.id && it.idNguoiViet == moHinh.idThanhVien }
        var soSao = truocDo?.soSao ?: 5
        giaoDien.xepDoc(noiDungKhung, giaoDien.cacTheChon((1..5).map { "$it ★" }, setOf("$soSao ★"), true, true) {
            soSao = it.firstOrNull()?.firstOrNull()?.digitToIntOrNull() ?: 5
        })
        val camNhan = giaoDien.oNhap(noiDungKhung, "Cảm nhận (không bắt buộc)", truocDo?.noiDung.orEmpty(), gioiHan = null, nhieuDong = true)
        val cuon = ScrollView(manHinh).apply { addView(noiDungKhung) }
        MaterialAlertDialogBuilder(manHinh).setTitle("Đánh giá " + mon.ten)
            .setView(cuon).setNegativeButton("Hủy", null)
            .setPositiveButton("Đăng đánh giá") { _, _ ->
                moHinh.luuDanhGia(mon, soSao, camNhan.input.text.toString().trim())
                manHinh.baoNgan("Đã đăng đánh giá.")
                manHinh.veLai()
            }.show()
    }

    /** Hiện món vừa quay, quán mở gần đó và các lựa chọn thay thế ngay trên cùng trang. */
    fun ketQua(idLuot: String) {
        val luot = moHinh.thanhVien.lichSu.firstOrNull { it.id == idLuot } ?: return baoThieuMon()
        val mon = timMon(luot.idMon) ?: return baoThieuMon()
        val trang = manHinh.trang("Kết quả gacha")
        if (mon.trangThai == TrangThaiMon.DANG_HIEN) {
            trang.headerActions.addView(giaoDien.nutBieuTuong(R.drawable.ic_share, "Chia sẻ món vừa chọn") { manHinh.moTrang(Trang.CHIA_SE, mon.id + "||" + luot.id) })
        }
        val khung = ContentKetQuaBinding.inflate(manHinh.layoutInflater, trang.body, false)
        khung.nhanMon.setText(if (luot.idMonQuay != null && luot.idMonQuay != mon.id)
            R.string.mon_ban_chon else R.string.mon_trung_gacha)
        khung.tenMon.text = mon.ten
        giaoDien.ganAnhMon(khung.anhMon, mon, bia = true, banKinh = 16)
        khung.giaMon.text = dinhDangTien(mon.gia)
        khung.saoMon.text = nhanSao(mon)
        khung.nhomVaPhut.text = manHinh.getString(R.string.dinh_dang_xuat_xu_phut, mon.loaiMon, mon.soPhut)

        khung.quayLai.setOnClickListener { manHinh.quayMon() }
        khung.xemChiTiet.setOnClickListener { manHinh.moTrang(Trang.CHI_TIET, mon.id) }
        khung.datGrab.setOnClickListener { manHinh.moTrang(Trang.DAT_QUA_GRAB, mon.id) }
        val nutNhatKy = khung.ghiNhatKy
        /** Hiện trạng thái đã ghi nhật ký và ẩn lựa chọn món thay thế. */
        fun daGhiNhatKy() {
            nutNhatKy.setText(R.string.da_ghi_nhat_ky_an)
            nutNhatKy.isEnabled = false
            khung.monThayThe.isVisible = false
        }
        if (luot.lucDaAn != null) daGhiNhatKy()
        nutNhatKy.setOnClickListener {
            if (manHinh.canDangNhap("lưu nhật ký ăn")) {
                moHinh.danhDauDaAn(luot.id)
                daGhiNhatKy()
            }
        }
        if (luot.lucDaAn == null) {
            val cacMon = moHinh.monThayThe(mon, luot.cheDo ?: manHinh.cheDoQuay)
            khung.monThayThe.isVisible = cacMon.isNotEmpty()
            cacMon.forEach { chon ->
                giaoDien.theMon(khung.danhSachMonThayThe, chon, "Chạm để chọn món này", ganLuaChon = {
                    moHinh.chonMonThayThe(luot.id, chon)
                    manHinh.thayTrang(Trang.KET_QUA, luot.id)
                })
            }
        }
        trang.body.addView(khung.root)
        khung.timQuanGanDay.setOnClickListener { manHinh.timQuanGanDay(mon.id) }
    }

    /** Chuyển sang trang bản đồ để tìm lại quán hoặc mở Google Maps. */
    fun banDo(id: String) {
        val mon = timMon(id) ?: return baoThieuMon()
        TrangTimQuan(manHinh).mo(mon)
    }

    /** Hiện điểm đánh giá món đã tính từ moHinh dữ liệu cục bộ. */
    private fun nhanSao(mon: MonAn): String {
        val sao = moHinh.tinhSao(mon)
        return if (sao > 0) manHinh.getString(R.string.dinh_dang_sao, giaoDien.dinhDangSao(sao))
            else manHinh.getString(R.string.mon_moi)
    }

    /** Gắn tên món và mở GrabFood từ bố cục hướng dẫn trong XML. */
    fun datQuaGrab(id: String) {
        val mon = timMon(id) ?: return baoThieuMon()
        val trang = manHinh.trang("Đặt món qua Grab", "Chuyển sang GrabFood")
        val khung = ContentGrabBinding.inflate(manHinh.layoutInflater, trang.body, false)
        khung.tenVaGia.text = manHinh.getString(R.string.dinh_dang_ten_va_gia, mon.ten, dinhDangTien(mon.gia))
        khung.tiepTuc.setOnClickListener {
            manHinh.saoChep(mon.ten, "Tên món tìm trên Grab")
            manHinh.moGrabFood()
        }
        trang.body.addView(khung.root)
    }

    /** Tìm món công khai hoặc món riêng thuộc tài khoản đang xem. */
    private fun timMon(id: String?) = moHinh.timMon(id)?.takeIf { it.trangThai == TrangThaiMon.DANG_HIEN || moHinh.taiKhoan != null && it.chuSoHuu == moHinh.idThanhVien }

    /** Cho quay về Khám phá nếu món đã bị ẩn hoặc xóa. */
    private fun baoThieuMon() {
        val trang = manHinh.trang("Món ăn")
        giaoDien.hienTrangTrong(trang.body, "Món này không còn hiển thị", "Hãy mở Khám phá để chọn món khác.", "Khám phá") { manHinh.chuyenTab(Trang.KHAM_PHA) }
    }

    companion object {
        /** Định dạng khoảng ngân sách tiếng Việt. */
        fun khoangGia(tu: Int, to: Int): String = when {
            tu == 0 && to == Int.MAX_VALUE -> "Không giới hạn"
            to == Int.MAX_VALUE -> "Từ " + dinhDangTien(tu)
            tu == 0 -> "Tới " + dinhDangTien(to)
            else -> dinhDangTien(tu) + " – " + dinhDangTien(to)
        }
    }
}
