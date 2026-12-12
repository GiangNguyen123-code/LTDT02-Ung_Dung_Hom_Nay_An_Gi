package vn.homnayangi.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.fragment.app.commitNow
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.homnayangi.app.viewmodel.*
import androidx.activity.viewModels
import vn.homnayangi.app.data.KhoAnhMon
import vn.homnayangi.app.ui.ViTriThietBi
import vn.homnayangi.app.model.MonAn
import vn.homnayangi.app.model.BoLocMon
import vn.homnayangi.app.model.TrangThaiMon
import vn.homnayangi.app.model.DuBaoDiaPhuong
import vn.homnayangi.app.model.CachSapXep
import vn.homnayangi.app.model.CheDoQuay
import vn.homnayangi.app.databinding.ActivityMainBinding
import vn.homnayangi.app.databinding.ItemNavigationBinding
import vn.homnayangi.app.databinding.ScreenPageBinding
import vn.homnayangi.app.ui.TrangCaNhan
import vn.homnayangi.app.ui.TrangQuanTri
import vn.homnayangi.app.ui.TroChuyen
import vn.homnayangi.app.ui.DanhMucFragment
import vn.homnayangi.app.model.MonNhap
import vn.homnayangi.app.ui.SuaMon
import vn.homnayangi.app.ui.TrangDaMo
import vn.homnayangi.app.ui.TrangMonAn
import vn.homnayangi.app.ui.DaiQuayMon
import vn.homnayangi.app.ui.Trang
import vn.homnayangi.app.ui.TrangBanBe
import vn.homnayangi.app.ui.GiaoDien
import vn.homnayangi.app.ui.DoDamChu

class ManHinhChinh : AppCompatActivity() {
    private lateinit var lienKet: ActivityMainBinding
    lateinit var giaoDien: GiaoDien
        private set
    val moHinh: ChinhViewModel by viewModels { (application as UngDungAnGi).nhaMayMoHinh }
    val moHinhThoiTiet: ThoiTietViewModel by viewModels { (application as UngDungAnGi).nhaMayMoHinh }
    val moHinhTimQuan: TimQuanViewModel by viewModels { (application as UngDungAnGi).nhaMayMoHinh }
    val moHinhChat: ChatViewModel by viewModels { (application as UngDungAnGi).nhaMayMoHinh }
    val moHinhBanBe: BanBeViewModel by viewModels { (application as UngDungAnGi).nhaMayMoHinh }
    private var phienBanBeDaVe = 0L
    lateinit var anhMon: KhoAnhMon
        private set

    private lateinit var trangMon: TrangMonAn
    private lateinit var suaMon: SuaMon
    private lateinit var trangBanBe: TrangBanBe
    private lateinit var trangCaNhan: TrangCaNhan
    private lateinit var quanTri: TrangQuanTri
    private lateinit var troChuyen: TroChuyen
    private var trang: ScreenPageBinding? = null
    private var choVeTrang = false

    private val cacTrangTruoc = mutableListOf<TrangDaMo>()
    private val boJson = Gson()
    private var hienTai = TrangDaMo(Trang.CHAO_MUNG)
    private var dangMoBanPhim = false
    private var hienThanhDieuHuong = false
    private val rongNoiDung get() = lienKet.root.width.minus(lienKet.root.paddingLeft + lienKet.root.paddingRight)
        .takeIf { it > 0 }?.coerceAtMost(giaoDien.doiDpSangPx(640)) ?: giaoDien.doiDpSangPx(resources.configuration.screenWidthDp.coerceAtMost(640))
    val trangHienTai get() = hienTai.trangHienTai
    val thamSoTrang get() = hienTai.thamSoTrang
    internal val anhChiTiet get() = hienTai.anh

    var tuKhoa: String
        get() = moHinh.tuKhoa
        set(giaTri) { moHinh.tuKhoa = giaTri }
    var loaiChonNhanh: String?
        get() = moHinh.loaiChonNhanh
        set(giaTri) { moHinh.loaiChonNhanh = giaTri }
    var loaiYeuThich: String?
        get() = moHinh.loaiYeuThich
        set(giaTri) { moHinh.loaiYeuThich = giaTri }
    var cachSapXep: CachSapXep
        get() = moHinh.cachSapXep
        set(giaTri) { moHinh.cachSapXep = giaTri }
    var boLocMon: BoLocMon
        get() = moHinh.boLocMon
        set(giaTri) { moHinh.boLocMon = giaTri }
    var cheDoQuay: CheDoQuay
        get() = moHinh.cheDoQuay
        set(giaTri) { moHinh.cheDoQuay = giaTri }
    var banNhapMon: MonNhap
        get() = moHinh.banNhapMon
        set(giaTri) { moHinh.banNhapMon = giaTri }
    val viTriThietBi = ViTriThietBi(this)
    var duBao: DuBaoDiaPhuong?
        get() = moHinhThoiTiet.trangThai.value?.duBao
        set(giaTri) { moHinhThoiTiet.khoiPhucDuBao(giaTri) }
    var ngayDuBao: String?
        get() = moHinhThoiTiet.ngayDuBao
        set(giaTri) { moHinhThoiTiet.ngayDuBao = giaTri }
    private var hopQuay: androidx.appcompat.app.AlertDialog? = null

    private val chonTepAnh = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val banSua = banNhapMon
            val khoAnh = anhMon
            lifecycleScope.launch {
                val anhNhap = withContext(Dispatchers.IO) {
                    runCatching { khoAnh.nhapAnh(uri) }.getOrNull()
                }
                if (isDestroyed || banSua !== banNhapMon || trangHienTai !in cacTrangSua) {
                    khoAnh.xoaAnh(anhNhap)
                } else if (anhNhap == null) {
                    baoNgan("Không thể đọc ảnh này.")
                } else {
                    if (banNhapMon.anh != banNhapMon.banGoc.anh) khoAnh.xoaAnh(banNhapMon.anh)
                    banNhapMon.anh = anhNhap
                    veLai()
                }
            }
        }
    }

    private val nhanGiongNoi = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { phanHoi ->
        if (phanHoi.resultCode == RESULT_OK) {
            val noiDung = phanHoi.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!noiDung.isNullOrBlank()) troChuyen.nhanGiongNoi(noiDung)
        }
    }

    private val xinQuyenThongBao = registerForActivityResult(ActivityResultContracts.RequestPermission()) { duocCapQuyen ->
        dongBoNhacBua()
        if (!duocCapQuyen) baoNgan("Bạn có thể cấp quyền thông báo trong Cài đặt Android.")
    }

    /** Khởi tạo ViewBinding, dữ liệu và khôi phục trang hiện hành. */
    override fun onCreate(trangThaiDaLuu: Bundle?) {
        super.onCreate(trangThaiDaLuu)
        val phienMoi = !moHinh.daMoUngDung
        if (phienMoi) moHinh.batDauPhienMoi()
        anhMon = KhoAnhMon(this)
        giaoDien = GiaoDien(this)
        trangMon = TrangMonAn(this)
        suaMon = SuaMon(this)
        trangCaNhan = TrangCaNhan(this)
        trangBanBe = TrangBanBe(this)
        quanTri = TrangQuanTri(this)
        troChuyen = TroChuyen(this)
        lienKet = ActivityMainBinding.inflate(layoutInflater)
        setContentView(lienKet.root)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        WindowInsetsControllerCompat(window, lienKet.root).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        ViewCompat.setOnApplyWindowInsetsListener(lienKet.root) { khungHien, leHeThong ->
            val leAnToan = leHeThong.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val banPhim = leHeThong.getInsets(WindowInsetsCompat.Type.ime()).bottom
            dangMoBanPhim = leHeThong.isVisible(WindowInsetsCompat.Type.ime())
            khungHien.setPadding(leAnToan.left, leAnToan.top, leAnToan.right, maxOf(leAnToan.bottom, banPhim))
            lienKet.navigationSurface.isVisible = hienThanhDieuHuong && !dangMoBanPhim
            leHeThong
        }
        lienKet.root.isFocusableInTouchMode = true
        lienKet.pageHost.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val chieuRong = rongNoiDung
            val khung = trang?.root
            if (khung != null && khung.layoutParams.width != chieuRong) {
                khung.layoutParams = khung.layoutParams.apply { this.width = chieuRong }
            }
            if (hienThanhDieuHuong && lienKet.navigationItems.layoutParams.width != chieuRong) {
                lienKet.navigationItems.layoutParams = lienKet.navigationItems.layoutParams.apply { this.width = chieuRong }
            }
        }

        if (trangThaiDaLuu == null || phienMoi) {
            hienTai = TrangDaMo(Trang.CHAO_MUNG)
        } else {
            khoiPhuc(trangThaiDaLuu)
            troChuyen.khoiPhuc(trangThaiDaLuu.getBundle("chat"))
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { quayLai() }
        })
        hienTrang()
        NhacBuaAn.taoKenh(this)
        if (moHinh.taiKhoan != null) dongBoNhacBua() else NhacBuaAn.henGioTuLuu(this)
        phienBanBeDaVe = moHinhBanBe.trangThai.value?.phienCapNhat ?: 0L
        moHinhBanBe.trangThai.observe(this) { trangThai ->
            if (trangThai.phienCapNhat != phienBanBeDaVe) {
                phienBanBeDaVe = trangThai.phienCapNhat
                hienDieuHuong()
                if (trangHienTai == Trang.BAN_BE) {
                    trangBanBe.capNhatRealtime()
                } else if (trangHienTai in setOf(Trang.LICH_SU_BAN_BE, Trang.BINH_CHON)) {
                    veLai()
                }
            }
        }
        dongBoBanBeCloud()
    }

    /** Kích hoạt hoặc dừng đồng bộ Firebase realtime theo tài khoản hiện tại. */
    fun dongBoBanBeCloud() {
        moHinhBanBe.dongBoTaiKhoan(moHinh.taiKhoan) { moHinh.lamMoiTrangThai() }
    }

    /** Kiểm tra lại phiên quản trị khi màn hình được mở lại. */
    override fun onResume() {
        super.onResume()
        if (::lienKet.isInitialized && viTriThietBi.coQuyen() && moHinh.idMonChoViTri != null) moTrangTimQuanDangCho()
        if (::lienKet.isInitialized && trangHienTai.canQuanTri && !moHinh.laQuanTri()) {
            cacTrangTruoc.clear()
            hienTai = TrangDaMo(Trang.QUAN_TRI_DANG_NHAP)
            hienTrang()
        }
    }

    /** Thực hiện những cập nhật trang chờ sau khi FragmentManager nhận lại sự kiện. */
    override fun onPostResume() {
        super.onPostResume()
        if (choVeTrang) hienTrang()
        if (moHinhThoiTiet.dangChoViTri && viTriThietBi.coQuyen() &&
            trangHienTai in setOf(Trang.TRANG_CHU, Trang.THOI_TIET)) {
            moHinhThoiTiet.dangChoViTri = false
            findViewById<android.view.View>(R.id.lay_vi_tri)?.performClick()
        }
        troChuyen.moNeuDangDo()
    }

    /** Chặn thao tác quản trị đầu tiên nếu phiên đã hết hạn. */
    override fun dispatchTouchEvent(suKien: MotionEvent): Boolean {
        if (suKien.action == MotionEvent.ACTION_DOWN && ::lienKet.isInitialized && trangHienTai.canQuanTri && !moHinh.laQuanTri()) {
            chuyenTab(Trang.QUAN_TRI_DANG_NHAP)
            return true
        }
        return super.dispatchTouchEvent(suKien)
    }

    /** Gia hạn phiên quản trị khi người dùng còn thao tác. */
    override fun onUserInteraction() {
        super.onUserInteraction()
        if (::lienKet.isInitialized && trangHienTai.canQuanTri) moHinh.giaHanQuanTri()
    }

    /** Lưu điều hướng, vị trí cuộn, ảnh chi tiết và chat khi Activity được tạo lại. */
    override fun onSaveInstanceState(trangThaiSeLuu: Bundle) {
        trangThaiSeLuu.putString("idMonChoViTri", moHinh.idMonChoViTri)
        trangThaiSeLuu.putString("entry", boJson.toJson(ghiTrang()))
        trangThaiSeLuu.putBundle("chat", troChuyen.luuTrangThai())
        trangThaiSeLuu.putStringArrayList("stack", ArrayList(cacTrangTruoc.map { boJson.toJson(it) }))
        trangThaiSeLuu.putString("query", tuKhoa)
        trangThaiSeLuu.putString("quick", loaiChonNhanh)
        trangThaiSeLuu.putString("favoritesCategory", loaiYeuThich)
        trangThaiSeLuu.putString("order", boJson.toJson(cachSapXep).trim('"'))
        trangThaiSeLuu.putString("spin", boJson.toJson(cheDoQuay).trim('"'))
        trangThaiSeLuu.putString("filter", boJson.toJson(boLocMon))
        trangThaiSeLuu.putString("draft", boJson.toJson(banNhapMon))
        trangThaiSeLuu.putString("forecast", duBao?.let { boJson.toJson(it) })
        trangThaiSeLuu.putString("forecastDay", ngayDuBao)
        super.onSaveInstanceState(trangThaiSeLuu)
    }

    /** Nạp lại lựa chọn giao diện từ trạng thái do Android lưu. */
    private fun khoiPhuc(trangThai: Bundle) {
        moHinh.idMonChoViTri = trangThai.getString("idMonChoViTri")
        hienTai = trangThai.getString("entry")?.let { boJson.fromJson(it, TrangDaMo::class.java) } ?: TrangDaMo(Trang.TRANG_CHU)
        trangThai.getStringArrayList("stack")?.mapTo(cacTrangTruoc) { boJson.fromJson(it, TrangDaMo::class.java) }
        tuKhoa = trangThai.getString("query").orEmpty()
        loaiChonNhanh = trangThai.getString("quick")
        loaiYeuThich = trangThai.getString("favoritesCategory")
        cachSapXep = boJson.fromJson(boJson.toJson(trangThai.getString("order")), CachSapXep::class.java) ?: CachSapXep.PHO_BIEN
        cheDoQuay = boJson.fromJson(boJson.toJson(trangThai.getString("spin")), CheDoQuay::class.java) ?: CheDoQuay.NGAU_NHIEN
        boLocMon = trangThai.getString("filter")?.let { boJson.fromJson(it, BoLocMon::class.java) } ?: BoLocMon()
        banNhapMon = trangThai.getString("draft")?.let { boJson.fromJson(it, MonNhap::class.java) } ?: MonNhap()
        duBao = trangThai.getString("forecast")?.let { boJson.fromJson(it, DuBaoDiaPhuong::class.java) }
        ngayDuBao = trangThai.getString("forecastDay")
        val luaChon = duBao?.cacNgay?.firstOrNull { it.ngay == ngayDuBao } ?: duBao?.hienTai
        moHinh.thoiTiet = luaChon?.thoiTietMon ?: vn.homnayangi.app.model.ThoiTiet.BAT_KY
    }

    /** Hủy hộp quay, yêu cầu vị trí và các tài nguyên gắn với màn hình. */
    override fun onDestroy() {
        if (::troChuyen.isInitialized) troChuyen.dong()
        hopQuay?.dismiss()
        viTriThietBi.dong()
        super.onDestroy()
    }

    /** Lưu trang đang xem rồi mở trang tiếp theo. */
    fun moTrang(tiepTheo: Trang, giaTri: String = "") {
        if (tiepTheo == trangHienTai && thamSoTrang == giaTri) return
        cacTrangTruoc.add(ghiTrang())
        thayTrang(tiepTheo, giaTri)
    }

    /** Thay trang hiện tại trong cùng vị trí điều hướng. */
    fun thayTrang(tiepTheo: Trang, giaTri: String = "") {
        anBanPhim()
        hienTai = TrangDaMo(tiepTheo, giaTri)
        hienTrang()
    }

    /** Chuyển tab chính và xóa lịch sử của tab cũ. */
    fun chuyenTab(tiepTheo: Trang) {
        boAnhChuaLuu()
        cacTrangTruoc.clear()
        thayTrang(tiepTheo)
    }

    /** Quay về trang trước và khôi phục vị trí cuộn đã lưu. */
    fun quayLai(cuonLenDau: Boolean = false) {
        val truocDo = cacTrangTruoc.removeLastOrNull()
        if (truocDo != null) {
            if (trangHienTai in cacTrangSua && truocDo.trangHienTai !in cacTrangSua) boAnhChuaLuu()
            anBanPhim()
            hienTai = if (cuonLenDau) truocDo.copy(cuon = 0, dong = 0, leDong = 0) else truocDo
            hienTrang()
            return
        }
        when {
            trangHienTai.canQuanTri && trangHienTai != Trang.QUAN_TRI_TONG_QUAN -> chuyenTab(Trang.QUAN_TRI_TONG_QUAN)
            trangHienTai == Trang.QUAN_TRI_DANG_NHAP || trangHienTai == Trang.QUAN_TRI_TONG_QUAN -> chuyenTab(Trang.CA_NHAN)
            trangHienTai != Trang.TRANG_CHU && trangHienTai != Trang.CHAO_MUNG -> chuyenTab(Trang.TRANG_CHU)
            else -> finish()
        }
    }

    /** Cập nhật trang hiện tại sau khi lưu dữ liệu, giữ vị trí đọc. */
    fun veLai() {
        hienTai = ghiTrang()
        hienTrang()
    }

    /** Chụp lại vị trí của màn cuộn thường, RecyclerView hoặc bộ ảnh. */
    private fun ghiTrang(): TrangDaMo {
        val cuon = (supportFragmentManager.findFragmentByTag(THE_DANH_MUC) as? DanhMucFragment)?.viTriCuon()
        return hienTai.copy(
            cuon = trang?.scrollArea?.scrollY ?: 0,
            dong = cuon?.first ?: 0,
            leDong = cuon?.second ?: 0,
            anh = if (trangHienTai == Trang.CHI_TIET) trangMon.soAnhDangXem() else 0
        )
    }

    /** Gắn nội dung theo route và tháo fragment trước khi bỏ khung chứa cũ. */
    private fun hienTrang() {
        if (supportFragmentManager.isStateSaved) {
            choVeTrang = true
            return
        }
        choVeTrang = false
        supportFragmentManager.findFragmentByTag(THE_DANH_MUC)?.let { cu ->
            supportFragmentManager.commitNow { remove(cu) }
        }
        if (trangHienTai.canQuanTri && !moHinh.laQuanTri()) hienTai = TrangDaMo(Trang.QUAN_TRI_DANG_NHAP)
        lienKet.pageHost.removeAllViews()
        hienDieuHuong()
        trang = null
        val mucCanDangNhap = trangHienTai.tinhNangThanhVien ?: "Ngân sách mỗi bữa".takeIf {
            trangHienTai == Trang.BO_LOC && thamSoTrang == "budget"
        }
        if (moHinh.taiKhoan == null && mucCanDangNhap != null) {
            val dich = trang(mucCanDangNhap, hienNutQuayLai = trangHienTai != Trang.YEU_THICH && trangHienTai != Trang.BAN_BE)
            giaoDien.hienTrangTrong(dich.body, "Bạn chưa đăng nhập", "Đăng nhập để dùng tính năng này.", "Đăng nhập") {
                moTrang(Trang.DANG_NHAP)
            }
            return
        }
        when (trangHienTai) {
            Trang.CHAO_MUNG -> trangMon.chaoMung()
            Trang.TRANG_CHU -> trangMon.trangChu()
            Trang.KHAM_PHA, Trang.THOI_TIET, Trang.YEU_THICH -> moDanhMuc()
            Trang.BO_LOC -> trangMon.boLoc(thamSoTrang)
            Trang.CHI_TIET -> trangMon.chiTiet(thamSoTrang)
            Trang.BAN_DO -> trangMon.banDo(thamSoTrang)
            Trang.KET_QUA -> trangMon.ketQua(thamSoTrang)
            Trang.DAT_QUA_GRAB -> trangMon.datQuaGrab(thamSoTrang)
            Trang.THEM_MON -> suaMon.nhapThongTin()
            Trang.THEM_THOI_TIET -> suaMon.nhapThoiTiet()
            Trang.THEM_XONG -> suaMon.daLuuMon(thamSoTrang)
            Trang.MON_CUA_TOI -> suaMon.monCuaToi()
            Trang.CA_NHAN -> trangCaNhan.caiDat()
            Trang.HO_SO -> trangCaNhan.hoSo()
            Trang.DANG_NHAP, Trang.DANG_KY, Trang.KHOI_PHUC, Trang.QUAN_TRI_DANG_NHAP -> trangCaNhan.xacThuc(trangHienTai)
            Trang.CAI_DAT_TRO_LY -> trangCaNhan.caiDatTroLy()
            Trang.LICH_SU -> trangCaNhan.lichSu()
            Trang.THONG_KE -> trangCaNhan.thongKe()
            Trang.THUC_DON -> trangCaNhan.thucDonTuan()
            Trang.BAN_BE -> trangBanBe.trangBanBe()
            Trang.LICH_SU_BAN_BE -> trangBanBe.lichSuChiaSe(thamSoTrang)
            Trang.CHIA_SE -> trangBanBe.trangChiaSe(thamSoTrang)
            Trang.DA_CHIA_SE -> trangBanBe.daChiaSe(thamSoTrang)
            Trang.BINH_CHON -> trangBanBe.trangBinhChon(thamSoTrang)
            Trang.TAO_BINH_CHON -> trangBanBe.taoBinhChon()
            Trang.QUAN_TRI_TONG_QUAN -> quanTri.tongQuan()
            Trang.QUAN_TRI_MON -> quanTri.quanLyMon()
            Trang.QUAN_TRI_SUA_MON -> suaMon.nhapThongTin(quanTri = true)
            Trang.QUAN_TRI_TAI_KHOAN -> quanTri.quanLyTaiKhoan()
            Trang.QUAN_TRI_HO_SO -> quanTri.hoSoTaiKhoan(thamSoTrang)
            Trang.QUAN_TRI_DANH_GIA -> quanTri.quanLyDanhGia()
            Trang.QUAN_TRI_QUAN -> quanTri.quanLyQuan()
            Trang.QUAN_TRI_DANH_MUC -> quanTri.quanLyDanhMuc()
            Trang.QUAN_TRI_THONG_KE -> quanTri.thongKe()
        }
        val viTri = hienTai.cuon
        trang?.scrollArea?.let { vung -> if (viTri > 0) vung.post { vung.scrollTo(0, viTri) } }
    }

    /** Đặt danh sách vào FragmentContainerView có chiều cao giới hạn để tái sử dụng row. */
    private fun moDanhMuc() {
        val trang = when (trangHienTai) {
            Trang.THOI_TIET -> trang("Món hợp thời tiết", "Gợi ý theo dự báo tại vị trí của bạn").also {
                it.headerActions.addView(giaoDien.nutBieuTuong(R.drawable.ic_home, "Về trang chủ") { chuyenTab(Trang.TRANG_CHU) })
            }
            Trang.YEU_THICH -> trang("Món yêu thích", "Những lựa chọn để dành cho lúc đói", hienNutQuayLai = false)
            else -> trang("Khám phá", "Tìm món hợp vị, vừa túi tiền", hienNutQuayLai = false).also {
                it.headerActions.addView(giaoDien.nutBieuTuong(R.drawable.ic_plus, getString(R.string.them_mon_an)) { moNhapMon() })
            }
        }
        trang.scrollArea.isVisible = false
        trang.khungDanhMuc.isVisible = true
        supportFragmentManager.commitNow {
            setReorderingAllowed(true)
            add(R.id.khung_danh_muc, DanhMucFragment.tao(trangHienTai, hienTai.dong, hienTai.leDong), THE_DANH_MUC)
        }
    }

    /** Gắn khung XML, tiêu đề và nút quay lại cho trang đang mở. */
    fun trang(tieuDe: String, tieuDePhu: String? = null, hienNutQuayLai: Boolean = true, nhanDauTrang: String? = null): ScreenPageBinding {
        val ketQua = ScreenPageBinding.inflate(layoutInflater, lienKet.pageHost, false)
        ketQua.header.isVisible = tieuDe.isNotEmpty()
        ketQua.pageTitle.text = tieuDe
        ketQua.pageTitle.typeface = giaoDien.phongChu(DoDamChu.RAT_DAM)
        ViewCompat.setAccessibilityHeading(ketQua.pageTitle, true)
        ketQua.eyebrow.text = nhanDauTrang
        ketQua.eyebrow.isVisible = !nhanDauTrang.isNullOrBlank()
        ketQua.pageSubtitle.text = tieuDePhu
        ketQua.pageSubtitle.isVisible = !tieuDePhu.isNullOrBlank()
        ketQua.backButton.isVisible = hienNutQuayLai
        ketQua.backButton.background = giaoDien.nenCoPhanHoi(R.color.surface, 14, R.color.line)
        ketQua.backButton.setOnClickListener { quayLai() }
        lienKet.pageHost.addView(ketQua.root, FrameLayout.LayoutParams(rongNoiDung, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER_HORIZONTAL))
        trang = ketQua
        return ketQua
    }

    /** Mở cửa sổ trò chuyện với trợ lý Măm Măm. */
    fun moChat() = troChuyen.mo()

    /** Cập nhật chấm thông báo trên tab Bạn bè ở thanh điều hướng. */
    fun capNhatThongBaoBanBe() = hienDieuHuong()

    private fun soThongBaoBanBe(): Int = moHinh.loiMoi().size + trangBanBe.soHopThuChuaDoc()

    /** Gắn các tab phù hợp với trang người dùng hoặc quản trị. */
    private fun hienDieuHuong() {
        val cacTab = when (trangHienTai) {
            Trang.TRANG_CHU, Trang.KHAM_PHA, Trang.THOI_TIET, Trang.YEU_THICH, Trang.BAN_BE, Trang.CA_NHAN -> tabNguoiDung
            Trang.QUAN_TRI_TONG_QUAN, Trang.QUAN_TRI_MON, Trang.QUAN_TRI_TAI_KHOAN, Trang.QUAN_TRI_DANH_GIA, Trang.QUAN_TRI_THONG_KE -> tabQuanTri
            else -> emptyList()
        }
        hienThanhDieuHuong = cacTab.isNotEmpty()
        lienKet.navigationSurface.isVisible = hienThanhDieuHuong && !dangMoBanPhim
        lienKet.navigationItems.removeAllViews()
        if (!hienThanhDieuHuong) return
        lienKet.navigationItems.layoutParams = (lienKet.navigationItems.layoutParams as FrameLayout.LayoutParams).apply {
            width = rongNoiDung
        }
        for ((noiLuu, nhan, hinhMinhHoa) in cacTab) {
            val daChon = trangHienTai == noiLuu || (trangHienTai == Trang.THOI_TIET && noiLuu == Trang.KHAM_PHA)
            val muc = ItemNavigationBinding.inflate(layoutInflater, lienKet.navigationItems, false)
            muc.navLabel.text = nhan
            muc.navLabel.typeface = giaoDien.phongChu(if (daChon) DoDamChu.DAM else DoDamChu.DAM_VUA)
            muc.navLabel.setTextColor(giaoDien.layMau(if (daChon) R.color.accent else R.color.muted))
            muc.navIcon.setImageResource(hinhMinhHoa)
            muc.navIcon.imageTintList = giaoDien.taoMau(if (daChon) R.color.accent else R.color.muted)
            muc.navPill.background = if (daChon) giaoDien.nenBoGoc(R.color.rose, 40) else null
            val soThongBao = if (noiLuu == Trang.BAN_BE) soThongBaoBanBe() else 0
            muc.navBadge.isVisible = soThongBao > 0
            if (soThongBao > 0) muc.navBadge.background = giaoDien.nenBoGoc(R.color.accent, 20)
            muc.root.background = giaoDien.nenTrongCoPhanHoi()
            muc.root.isSelected = daChon
            muc.root.contentDescription = if (soThongBao > 0) "$nhan ($soThongBao thông báo mới)" else nhan
            muc.root.setOnClickListener {
                if (trangHienTai != noiLuu || cacTrangTruoc.isNotEmpty()) chuyenTab(noiLuu)
            }
            lienKet.navigationItems.addView(muc.root, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
    }

    /** Mở Khám phá với loại món được chọn từ trang trước. */
    fun moKhamPha(loaiMon: String? = null) {
        tuKhoa = ""
        loaiChonNhanh = loaiMon
        boLocMon = BoLocMon()
        moTrang(Trang.KHAM_PHA)
    }

    /** Hỏi đăng nhập nếu thao tác cần tài khoản. */
    fun canDangNhap(hanhDong: String): Boolean {
        if (moHinh.taiKhoan != null) return true
        MaterialAlertDialogBuilder(this).setTitle("Bạn chưa đăng nhập")
            .setMessage("Đăng nhập để $hanhDong.")
            .setNegativeButton("Để sau", null)
            .setPositiveButton("Đăng nhập") { _, _ -> moTrang(Trang.DANG_NHAP) }.show()
        return false
    }

    /** Đồng bộ dữ liệu sau đăng nhập và mở lại trang phù hợp. */
    fun xongDangNhap() {
        moHinh.nhapLuotQuayKhach(cacTrangTruoc.filter { it.trangHienTai == Trang.KET_QUA }.map { it.thamSoTrang }.toSet())
        dongBoNhacBua()
        dongBoBanBeCloud()
        quayLai()
    }

    /** Kiểm tra lịch sử điều hướng còn trang kết quả quay. */
    fun coLuotQuayDeVe() = cacTrangTruoc.any { it.trangHienTai == Trang.KET_QUA }

    /** Quay về trang kết quả quay gần nhất đã mở. */
    fun veKetQuaQuay() {
        val viTriMuc = cacTrangTruoc.indexOfLast { it.trangHienTai == Trang.KET_QUA }
        if (viTriMuc < 0) {
            quayLai()
            return
        }
        while (cacTrangTruoc.lastIndex > viTriMuc) cacTrangTruoc.removeAt(cacTrangTruoc.lastIndex)
        quayLai()
    }

    /** Chọn món, chạy dải gacha và mở kết quả tương ứng sau khi quay. */
    fun quayMon() {
        if (hopQuay?.isShowing == true) return
        if (cheDoQuay == CheDoQuay.THOI_TIET && duBao == null) {
            baoNgan("Cập nhật thời tiết để quay theo dự báo.")
            moTrang(Trang.THOI_TIET)
            return
        }
        val cheDo = cheDoQuay
        val luotTruoc = moHinh.thanhVien.lichSu.firstOrNull()
        val tiepTheo = moHinh.chonMonQuay(cheDo, luotTruoc?.idMonQuay ?: luotTruoc?.idMon)
        if (tiepTheo == null) {
            MaterialAlertDialogBuilder(this).setTitle("Chưa tìm thấy món phù hợp")
                .setMessage("Bạn có thể đổi cách quay món hoặc điều chỉnh ngân sách và tùy chọn cá nhân.")
                .setNegativeButton("Đóng", null)
                .setPositiveButton("Tùy chọn") { _, _ -> moTrang(Trang.CA_NHAN) }.show()
            return
        }
        hopQuay = DaiQuayMon(this).mo(tiepTheo, moHinh.tapMonQuay(cheDo)) {
            val luotQuay = moHinh.luuLuotQuay(tiepTheo, cheDo)
            if (trangHienTai == Trang.KET_QUA) thayTrang(Trang.KET_QUA, luotQuay.id) else moTrang(Trang.KET_QUA, luotQuay.id)
        }
    }

    /** Chuẩn bị bản nhập rồi mở màn hình thêm hoặc sửa món. */
    fun moNhapMon(dangCo: MonAn? = null, quanTri: Boolean = false) {
        boAnhChuaLuu()
        banNhapMon = MonNhap(dangCo ?: MonAn(loaiMon = moHinh.duLieu.cacLoai.firstOrNull() ?: "Khác"))
        if (quanTri && dangCo?.trangThai == TrangThaiMon.CHO_DUYET) banNhapMon.congKhai = false
        moTrang(if (quanTri) Trang.QUAN_TRI_SUA_MON else Trang.THEM_MON)
    }

    /** Mở trình chọn tài liệu Android với bộ lọc tệp ảnh. */
    fun chonAnh() = chonTepAnh.launch(arrayOf("image/*"))

    /** Lưu bản nhập và dọn ảnh cũ sau khi thay thành công. */
    fun luuMon(quanTri: Boolean) {
        if (quanTri && !moHinh.laQuanTri() || !quanTri && !canDangNhap("lưu món riêng")) return
        val anhCu = banNhapMon.banGoc.anh
        val daLuu = moHinh.capNhatMon(banNhapMon.tao(moHinh.idThanhVien, quanTri))
        if (anhCu != null && anhCu != daLuu.anh) anhMon.xoaAnh(anhCu)
        banNhapMon = MonNhap()
        if (quanTri) {
            quayLai()
        } else {
            while (cacTrangTruoc.lastOrNull()?.trangHienTai in cacTrangSua) cacTrangTruoc.removeAt(cacTrangTruoc.lastIndex)
            thayTrang(Trang.THEM_XONG, daLuu.id)
        }
    }

    /** Dọn bản nhập và tệp ảnh chưa được dùng trong món đã lưu. */
    private fun boAnhChuaLuu() {
        if (banNhapMon.anh != banNhapMon.banGoc.anh) anhMon.xoaAnh(banNhapMon.anh)
        banNhapMon = MonNhap()
    }

    /** Ẩn bàn phím và bỏ chọn ô nhập hiện tại. */
    fun anBanPhim() {
        val oDangNhap = currentFocus ?: return
        getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(oDangNhap.windowToken, 0)
        oDangNhap.clearFocus()
    }

    /** Chép nội dung vào bộ nhớ tạm của Android. */
    fun saoChep(noiDung: String, nhan: String = "Hôm Nay Ăn Gì?") {
        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(nhan, noiDung))
        if (Build.VERSION.SDK_INT < 33) baoNgan("Đã sao chép.")
    }

    /** Gửi nội dung đến ứng dụng chia sẻ hoặc mở hộp chọn ứng dụng. */
    fun chiaSeQuaUngDung(noiDung: String, goiUngDungDich: String? = null) {
        val lenhMo = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, noiDung)
        if (goiUngDungDich != null) {
            try {
                startActivity(Intent(lenhMo).setPackage(goiUngDungDich))
                return
            } catch (_: ActivityNotFoundException) {
                // Hộp chọn liệt kê các ứng dụng đã cài có thể nhận nội dung chia sẻ.
            }
        }
        startActivity(Intent.createChooser(lenhMo, "Chia sẻ món ngon"))
    }

    /** Xin quyền trước khi mở trang tìm quán, dùng chung ở chi tiết và kết quả quay. */
    fun timQuanGanDay(idMon: String) {
        moHinh.idMonChoViTri = idMon
        viTriThietBi.yeuCauQuyenViTri("tìm quán ăn gần bạn") { duocCap ->
            if (duocCap) moTrangTimQuanDangCho()
            else { moHinh.idMonChoViTri = null; baoNgan("Cần quyền vị trí để tìm quán gần đây.") }
        }
    }
    private fun moTrangTimQuanDangCho() {
        val idMon = moHinh.idMonChoViTri ?: return
        moHinh.idMonChoViTri = null
        moTrang(Trang.BAN_DO, idMon)
    }

    /** Tạo liên kết tìm kiếm Google Maps từ từ khóa. */
    fun lienKetBanDo(tuKhoa: String) = "https://www.google.com/maps/search/?api=1&query=" + Uri.encode(tuKhoa)

    /** Mở GrabFood bằng ứng dụng đã cài hoặc liên kết web. */
    fun moGrabFood() {
        try {
            val lenhMo = Intent(Intent.ACTION_VIEW, Uri.parse("grab://open?screenType=GRABFOOD"))
                .setPackage("com.grabtaxi.passenger")
            startActivity(lenhMo)
        } catch (_: ActivityNotFoundException) {
            moLienKet("https://food.grab.com/vn/")
        }
    }

    /** Mở liên kết với ứng dụng thích hợp trên thiết bị. */
    fun moLienKet(diaChiLienKet: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(diaChiLienKet)))
        } catch (_: ActivityNotFoundException) {
            baoNgan("Thiết bị chưa có ứng dụng để mở liên kết.")
        }
    }

    /** Bắt đầu nhận giọng nói để gửi nội dung đã nhận vào chat. */
    fun nhapGiongNoi() {
        val lenhMo = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "Bạn muốn ăn món gì?")
        try {
            nhanGiongNoi.launch(lenhMo)
        } catch (_: ActivityNotFoundException) {
            baoNgan("Thiết bị chưa hỗ trợ nhận dạng giọng nói. Bạn có thể nhập tin nhắn.")
        }
    }

    /** Đồng bộ lịch nhắc theo tùy chọn và xin quyền thông báo khi được yêu cầu. */
    fun dongBoNhacBua(xinQuyen: Boolean = false) {
        val caiDat = moHinh.thanhVien.tuyChon
        if (xinQuyen && Build.VERSION.SDK_INT >= 33 && (caiDat.nhacThongMinh || caiDat.nhacBuaTrua) &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            xinQuyenThongBao.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        NhacBuaAn.henGio(this, caiDat)
    }

    /** Hiện thông báo ngắn bằng Toast. */
    fun baoNgan(tinNhan: String) = Toast.makeText(this, tinNhan, Toast.LENGTH_SHORT).show()

    companion object {
        private const val THE_DANH_MUC = "danhMuc"
        private val cacTrangSua = setOf(Trang.THEM_MON, Trang.THEM_THOI_TIET, Trang.QUAN_TRI_SUA_MON)
        private val tabNguoiDung = listOf(
            Triple(Trang.TRANG_CHU, "Trang chủ", R.drawable.ic_home),
            Triple(Trang.KHAM_PHA, "Khám phá", R.drawable.ic_search),
            Triple(Trang.YEU_THICH, "Yêu thích", R.drawable.ic_heart),
            Triple(Trang.BAN_BE, "Bạn bè", R.drawable.ic_friends),
            Triple(Trang.CA_NHAN, "Cá nhân", R.drawable.ic_person)
        )
        private val tabQuanTri = listOf(
            Triple(Trang.QUAN_TRI_TONG_QUAN, "Tổng quan", R.drawable.ic_home),
            Triple(Trang.QUAN_TRI_MON, "Món ăn", R.drawable.ic_meal),
            Triple(Trang.QUAN_TRI_TAI_KHOAN, "Người dùng", R.drawable.ic_friends),
            Triple(Trang.QUAN_TRI_DANH_GIA, "Đánh giá", R.drawable.ic_star),
            Triple(Trang.QUAN_TRI_THONG_KE, "Thống kê", R.drawable.ic_chart)
        )
    }
}
