package vn.homnayangi.app.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.AppCompatImageButton
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputLayout
import vn.homnayangi.app.ManHinhChinh
import vn.homnayangi.app.R
import vn.homnayangi.app.model.HinhMon
import vn.homnayangi.app.model.MonAn
import vn.homnayangi.app.model.dinhDangNgay
import vn.homnayangi.app.model.dinhDangTien
import vn.homnayangi.app.model.tiengViet
import vn.homnayangi.app.databinding.ItemCongTacBinding
import vn.homnayangi.app.databinding.ItemDishBinding
import vn.homnayangi.app.databinding.ItemHanhDongBinding
import vn.homnayangi.app.databinding.ItemKhungNoiDungBinding
import vn.homnayangi.app.databinding.ItemTrangTrongBinding
import vn.homnayangi.app.databinding.ItemFieldBinding
import kotlin.math.roundToInt

enum class DoDamChu { THUONG, DAM_VUA, DAM, RAT_DAM }
enum class KieuNut { NEN_DAM, CO_VIEN, NEN_HONG, NEN_TRANG, NEN_XANH, CHU }

class GiaoDien(private val manHinh: ManHinhChinh) {
    private val cacPhong = mapOf(
        DoDamChu.THUONG to R.font.work_sans_regular,
        DoDamChu.DAM_VUA to R.font.work_sans_semibold,
        DoDamChu.DAM to R.font.work_sans_bold,
        DoDamChu.RAT_DAM to R.font.bricolage_bold
    )

    /** Đổi kích thước dp thành pixel theo mật độ màn hình. */
    fun doiDpSangPx(giaTri: Int): Int = (giaTri * manHinh.resources.displayMetrics.density).roundToInt()
    /** Đọc màu từ tài nguyên Android. */
    fun layMau(@ColorRes mau: Int): Int = ContextCompat.getColor(manHinh, mau)
    /** Tạo danh sách màu một trạng thái cho biểu tượng hoặc nút. */
    fun taoMau(@ColorRes mau: Int) = ColorStateList.valueOf(layMau(mau))
    /** Chọn phông chữ theo độ đậm yêu cầu. */
    fun phongChu(doDam: DoDamChu): Typeface? = ResourcesCompat.getFont(manHinh, cacPhong.getValue(doDam))

    /** Tạo nhãn chữ với kích thước, độ đậm và màu của ứng dụng. */
    fun taoChu(giaTri: String, kichCo: Int = 14, doDam: DoDamChu = DoDamChu.THUONG, @ColorRes mau: Int = R.color.ink) =
        TextView(manHinh).apply {
            text = giaTri
            textSize = (if (kichCo < 16) kichCo + 1 else kichCo).toFloat()
            setTextColor(layMau(mau))
            typeface = phongChu(doDam)
            if (kichCo >= 20) letterSpacing = -.03f
            setLineSpacing(doiDpSangPx(1).toFloat(), 1.02f)
        }

    /** Tạo nhãn tiêu đề và đánh dấu để trình đọc màn hình nhận diện. */
    fun taoTieuDe(giaTri: String) = taoChu(giaTri, 19, DoDamChu.DAM).apply {
        letterSpacing = -.025f
        androidx.core.view.ViewCompat.setAccessibilityHeading(this, true)
    }

    /** Tạo nhãn phụ với màu chữ dịu hơn. */
    fun chuPhu(giaTri: String, kichCo: Int = 13) = taoChu(giaTri, kichCo, DoDamChu.THUONG, R.color.muted)

    /** Tạo khung xếp các thành phần theo chiều dọc. */
    fun cot() = LinearLayout(manHinh).apply { orientation = LinearLayout.VERTICAL }
    /** Tạo khung xếp theo chiều ngang và căn giữa theo chiều dọc. */
    fun dong() = LinearLayout(manHinh).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        isBaselineAligned = false
    }

    /** Gắn thành phần vào cột và đặt khoảng cách phía trên. */
    fun xepDoc(
        khungCha: LinearLayout, thanhPhan: View, leTren: Int = 0,
        chieuRong: Int = ViewGroup.LayoutParams.MATCH_PARENT, chieuCao: Int = ViewGroup.LayoutParams.WRAP_CONTENT
    ) {
        khungCha.addView(thanhPhan, LinearLayout.LayoutParams(
            if (chieuRong < 0) chieuRong else doiDpSangPx(chieuRong), if (chieuCao < 0) chieuCao else doiDpSangPx(chieuCao)
        ).apply { topMargin = doiDpSangPx(leTren) })
    }

    /** Thêm thành phần có chiều rộng phân bổ theo tỉ lệ. */
    fun chiaNgang(khungCha: LinearLayout, thanhPhan: View, leDau: Int = 0, tiLe: Float = 1f) {
        khungCha.addView(thanhPhan, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, tiLe).apply {
            marginStart = doiDpSangPx(leDau)
        })
    }

    /** Đặt khoảng đệm bên trong theo hai trục. */
    fun datLeTrong(khung: View, ngang: Int, doc: Int = ngang) {
        khung.setPadding(doiDpSangPx(ngang), doiDpSangPx(doc), doiDpSangPx(ngang), doiDpSangPx(doc))
    }

    /** Tạo nền bo góc, có thể kèm đường viền. */
    fun nenBoGoc(@ColorRes mauNen: Int, banKinh: Int, @ColorRes mauVien: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(layMau(mauNen))
            cornerRadius = doiDpSangPx(banKinh).toFloat()
            if (mauVien != null) setStroke(doiDpSangPx(1), layMau(mauVien))
        }

    /** Tạo nền bo góc chuyển giữa hai màu. */
    fun nenChuyenMau(mauDau: Int, mauCuoi: Int, banKinh: Int) =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(mauDau, mauCuoi)).apply {
            cornerRadius = doiDpSangPx(banKinh).toFloat()
        }

    /** Tạo nền bo góc có phản hồi khi chạm. */
    fun nenCoPhanHoi(@ColorRes mauNen: Int, banKinh: Int = 14, @ColorRes mauVien: Int? = null): RippleDrawable =
        RippleDrawable(ColorStateList.valueOf(0x20C92F37), nenBoGoc(mauNen, banKinh, mauVien), nenBoGoc(R.color.surface, banKinh))

    /** Tạo phản hồi khi chạm cho thành phần nền trong suốt. */
    fun nenTrongCoPhanHoi(banKinh: Int = 14) =
        RippleDrawable(ColorStateList.valueOf(0x20C92F37), null, nenBoGoc(R.color.surface, banKinh))

    /** Tạo khung ảnh từ tài nguyên và áp màu khi được yêu cầu. */
    fun taoAnh(@DrawableRes muc: Int, @ColorRes mau: Int? = null) = AppCompatImageView(manHinh).apply {
        setImageResource(muc)
        scaleType = ImageView.ScaleType.FIT_CENTER
        if (mau != null) imageTintList = taoMau(mau)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    /** Tạo nút biểu tượng kèm nhãn hỗ trợ và thao tác chạm. */
    fun nutBieuTuong(
        @DrawableRes muc: Int,
        nhan: String,
        @ColorRes mau: Int = R.color.accent,
        @ColorRes mauNen: Int = R.color.rose,
        hanhDong: () -> Unit
    ) = AppCompatImageButton(manHinh).apply {
        setImageResource(muc)
        imageTintList = taoMau(mau)
        scaleType = ImageView.ScaleType.CENTER
        background = nenCoPhanHoi(mauNen)
        contentDescription = nhan
        tooltipText = nhan
        layoutParams = LinearLayout.LayoutParams(doiDpSangPx(46), doiDpSangPx(46)).apply { marginStart = doiDpSangPx(6) }
        setOnClickListener { hanhDong() }
    }

    /** Tạo nút Material theo kiểu và hành động chỉ định. */
    fun nut(nhan: String, kieuNut: KieuNut = KieuNut.NEN_DAM, khiBam: () -> Unit): MaterialButton {
        val coNen = kieuNut == KieuNut.NEN_DAM || kieuNut == KieuNut.NEN_XANH
        val nen = when (kieuNut) {
            KieuNut.NEN_DAM -> R.color.accent
            KieuNut.NEN_XANH -> R.color.green
            KieuNut.NEN_HONG -> R.color.rose
            KieuNut.CHU -> android.R.color.transparent
            else -> R.color.surface
        }
        val mauChu = if (coNen) R.color.surface else R.color.accent
        return MaterialButton(manHinh).apply {
            text = nhan
            isAllCaps = false
            typeface = phongChu(if (kieuNut == KieuNut.CHU) DoDamChu.DAM_VUA else DoDamChu.DAM)
            textSize = if (kieuNut == KieuNut.CHU) 13f else 15f
            letterSpacing = 0f
            minWidth = 0
            minimumWidth = 0
            minHeight = doiDpSangPx(if (kieuNut == KieuNut.CHU) 44 else 48)
            minimumHeight = minHeight
            insetTop = 0
            insetBottom = 0
            elevation = 0f
            stateListAnimator = null
            setPaddingRelative(doiDpSangPx(if (kieuNut == KieuNut.CHU) 6 else 10), doiDpSangPx(9), doiDpSangPx(if (kieuNut == KieuNut.CHU) 6 else 10), doiDpSangPx(9))
            cornerRadius = doiDpSangPx(14)
            setTextColor(ColorStateList(
                arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()),
                intArrayOf(layMau(R.color.muted), layMau(mauChu))
            ))
            backgroundTintList = ColorStateList(
                arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()),
                intArrayOf(layMau(R.color.line), layMau(nen))
            )
            rippleColor = if (coNen) ColorStateList.valueOf(0x28FFFFFF) else ColorStateList.valueOf(0x20C92F37)
            if (kieuNut == KieuNut.CO_VIEN) {
                strokeColor = taoMau(R.color.rose_border)
                strokeWidth = doiDpSangPx(1)
            }
            isSingleLine = false
            setOnClickListener { khiBam() }
        }
    }

    /** Đặt hai nút cạnh nhau và chia đều chiều rộng. */
    fun capNut(
        khungCha: LinearLayout,
        dauTien: View,
        thuHai: View,
        leTren: Int = 10,
        khoangCach: Int = 9
    ) {
        val hang = dong().apply { gravity = Gravity.TOP }
        chiaNgang(hang, dauTien)
        chiaNgang(hang, thuHai, khoangCach)
        dauTien.layoutParams.height = ViewGroup.LayoutParams.MATCH_PARENT
        thuHai.layoutParams.height = ViewGroup.LayoutParams.MATCH_PARENT
        xepDoc(khungCha, hang, leTren)
    }

    /** Bọc nội dung trong thẻ có nền, viền và góc bo. */
    fun the(noiDungKhung: View, @ColorRes mauNen: Int = R.color.surface, @ColorRes mauVien: Int = R.color.line, banKinh: Int = 19) =
        MaterialCardView(manHinh).apply {
            setCardBackgroundColor(layMau(mauNen))
            strokeColor = layMau(mauVien)
            strokeWidth = doiDpSangPx(1)
            this.radius = doiDpSangPx(banKinh).toFloat()
            cardElevation = 0f
            addView(noiDungKhung, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }

    /** Tạo thẻ XML có tiêu đề và trả vùng để gắn nội dung động. */
    fun khungNoiDung(khungCha: LinearLayout, tieuDe: String, tieuDePhu: String? = null, leTren: Int = 12): LinearLayout {
        val khung = ItemKhungNoiDungBinding.inflate(manHinh.layoutInflater, khungCha, false)
        khung.tieuDe.text = tieuDe
        androidx.core.view.ViewCompat.setAccessibilityHeading(khung.tieuDe, true)
        khung.moTa.text = tieuDePhu
        khung.moTa.isVisible = !tieuDePhu.isNullOrBlank()
        xepDoc(khungCha, khung.root, leTren)
        return khung.noiDung
    }

    /** Thêm tiêu đề nhóm và nút thao tác nếu có. */
    fun mucNoiDung(khungCha: LinearLayout, nhan: String, hanhDong: String? = null, leTren: Int = 14, khiBam: () -> Unit = {}) {
        if (hanhDong == null) {
            xepDoc(khungCha, taoTieuDe(nhan), leTren)
            return
        }
        val dauTrang = dong()
        chiaNgang(dauTrang, taoTieuDe(nhan))
        dauTrang.addView(nut(hanhDong, KieuNut.CHU, khiBam))
        xepDoc(khungCha, dauTrang, leTren)
    }

    /** Tạo nhãn nhỏ bo tròn theo màu chữ và màu nền. */
    fun nhanBoGoc(nhan: String, @ColorRes mau: Int = R.color.accent, @ColorRes mauNen: Int = R.color.rose): TextView =
        taoChu(nhan, 11, DoDamChu.DAM_VUA, mau).apply {
            background = nenBoGoc(mauNen, 100)
            gravity = Gravity.CENTER
            setPadding(doiDpSangPx(11), doiDpSangPx(6), doiDpSangPx(11), doiDpSangPx(6))
        }

    /** Tạo ảnh đại diện dạng chữ với nền tròn. */
    fun anhDaiDien(giaTri: String, kichCo: Int = 46, @ColorRes mau: Int = R.color.accent, @ColorRes mauNen: Int = R.color.rose) =
        taoChu(giaTri, if (kichCo > 55) 25 else 14, DoDamChu.DAM, mau).apply {
            layoutParams = LinearLayout.LayoutParams(doiDpSangPx(kichCo), doiDpSangPx(kichCo))
            background = nenBoGoc(mauNen, kichCo)
            gravity = Gravity.CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

    /** Gắn nhãn, biểu tượng và sự kiện vào thẻ thao tác dùng chung. */
    fun theHanhDong(
        nhan: String, chiTiet: String?, @DrawableRes hinh: Int, hanhDong: () -> Unit
    ): MaterialCardView {
        val khung = ItemHanhDongBinding.inflate(manHinh.layoutInflater)
        khung.tieuDe.text = nhan
        khung.moTa.text = chiTiet
        khung.moTa.isVisible = !chiTiet.isNullOrBlank()
        khung.bieuTuong.setImageResource(hinh)
        khung.root.setOnClickListener { hanhDong() }
        return khung.root
    }

    /** Hiện trạng thái trống cùng nút xử lý nếu màn hình có cung cấp. */
    fun hienTrangTrong(khungCha: LinearLayout, tieuDe: String, moTa: String, hanhDong: String? = null, khiBam: () -> Unit = {}) {
        val khung = ItemTrangTrongBinding.inflate(manHinh.layoutInflater, khungCha, false)
        khung.tieuDe.text = tieuDe
        khung.moTa.text = moTa
        khung.hanhDong.isVisible = hanhDong != null
        khung.hanhDong.text = hanhDong
        khung.hanhDong.setOnClickListener { khiBam() }
        xepDoc(khungCha, khung.root, 8)
    }

    /** Tạo nhóm thẻ chọn một hoặc nhiều mục và trả thay đổi lựa chọn. */
    fun cacTheChon(
        cacNhan: List<String>,
        banDau: Set<String>,
        chonMot: Boolean = false,
        batBuoc: Boolean = false,
        khiDoi: (Set<String>) -> Unit
    ): ChipGroup {
        val nhom = ChipGroup(manHinh).apply {
            isSingleSelection = chonMot
            isSelectionRequired = batBuoc
            chipSpacingHorizontal = doiDpSangPx(7)
            chipSpacingVertical = doiDpSangPx(1)
        }
        val cacKhung = cacNhan.associateBy({ View.generateViewId() }, { it })
        val cacTrangThai = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        for ((id, nhan) in cacKhung) {
            val theChon = Chip(manHinh).apply {
                this.id = id
                text = nhan
                isCheckable = true
                isCheckedIconVisible = false
                isCloseIconVisible = false
                isChecked = nhan in banDau
                typeface = phongChu(DoDamChu.DAM_VUA)
                textSize = 12f
                chipMinHeight = doiDpSangPx(34).toFloat()
                setEnsureMinTouchTargetSize(true)
                ensureAccessibleTouchTarget(doiDpSangPx(44))
                chipStartPadding = doiDpSangPx(9).toFloat()
                chipEndPadding = doiDpSangPx(9).toFloat()
                chipStrokeWidth = doiDpSangPx(1).toFloat()
                chipBackgroundColor = ColorStateList(cacTrangThai, intArrayOf(layMau(R.color.accent), layMau(R.color.surface)))
                chipStrokeColor = ColorStateList(cacTrangThai, intArrayOf(layMau(R.color.accent), layMau(R.color.field_outline)))
                setTextColor(ColorStateList(cacTrangThai, intArrayOf(Color.WHITE, layMau(R.color.ink))))
            }
            nhom.addView(theChon)
        }
        nhom.setOnCheckedStateChangeListener { _, cacId -> khiDoi(cacId.mapNotNull(cacKhung::get).toSet()) }
        return nhom
    }

    /** Gắn ô nhập từ XML và thiết lập giá trị, kiểu nhập cùng giới hạn. */
    fun oNhap(
        khungCha: LinearLayout,
        nhan: String,
        giaTri: String = "",
        kieuNhap: Int = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
        gioiHan: Int? = 120,
        leTren: Int = 10,
        nhieuDong: Boolean = false,
        matKhau: Boolean = false
    ): ItemFieldBinding {
        val lienKet = ItemFieldBinding.inflate(manHinh.layoutInflater, khungCha, false)
        lienKet.root.hint = nhan
        lienKet.input.inputType = kieuNhap
        lienKet.input.setSingleLine(!nhieuDong)
        if (nhieuDong) {
            lienKet.input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            lienKet.input.minLines = 2
            lienKet.input.maxLines = 5
            lienKet.input.gravity = Gravity.TOP or Gravity.START
        }
        if (matKhau) {
            lienKet.input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            lienKet.root.endIconMode = TextInputLayout.END_ICON_PASSWORD_TOGGLE
        }
        lienKet.input.typeface = phongChu(DoDamChu.THUONG)
        lienKet.input.filters = gioiHan?.let { arrayOf<InputFilter>(InputFilter.LengthFilter(it)) } ?: emptyArray()
        lienKet.input.isSaveEnabled = false
        lienKet.input.setText(giaTri)
        xepDoc(khungCha, lienKet.root, leTren)
        return lienKet
    }

    /** Gắn công tắc XML và trả giá trị mới khi người dùng chuyển trạng thái. */
    fun congTac(khungCha: LinearLayout, nhan: String, chiTiet: String?, giaTri: Boolean, khiDoi: (Boolean) -> Unit) {
        val khung = ItemCongTacBinding.inflate(manHinh.layoutInflater, khungCha, false)
        khung.tieuDe.text = nhan
        khung.moTa.text = chiTiet
        khung.moTa.isVisible = chiTiet != null
        khung.congTac.contentDescription = nhan
        khung.congTac.isChecked = giaTri
        khung.congTac.setOnCheckedChangeListener { _, daDanhDau -> khiDoi(daDanhDau) }
        khung.vungBam.setOnClickListener { khung.congTac.toggle() }
        xepDoc(khungCha, khung.root, 8)
    }

    /** Thêm thẻ XML cho những nhóm món nhỏ như kết quả gợi ý và chia sẻ. */
    fun theMon(khungCha: LinearLayout, mon: MonAn, ghiChu: String? = null, veLai: (() -> Unit)? = null, ganLuaChon: (() -> Unit)? = null) {
        val khung = ItemDishBinding.inflate(manHinh.layoutInflater, khungCha, false)
        ganTheMon(khung, mon, manHinh.moHinh.tinhSao(mon), ghiChu)
        khung.root.setOnClickListener { if (ganLuaChon == null) manHinh.moTrang(Trang.CHI_TIET, mon.id) else ganLuaChon() }
        ganNutTim(khung.favorite, mon.id, veLai ?: {})
        xepDoc(khungCha, khung.root, 9)
    }

    /** Gán ảnh, giá, sao và ghi chú vào một thẻ món được inflate từ XML. */
    internal fun ganTheMon(khung: ItemDishBinding, mon: MonAn, sao: Double, ghiChu: String?) {
        ganAnhMon(khung.dishImage, mon)
        khung.dishName.text = mon.ten
        khung.dishPrice.text = dinhDangTien(mon.gia)
        khung.dishMeta.text = if (sao > 0) manHinh.getString(R.string.dinh_dang_sao, dinhDangSao(sao))
            else manHinh.getString(R.string.chua_co_danh_gia)
        khung.dishNote.text = ghiChu ?: mon.loaiMon
        khung.dishNote.isVisible = !khung.dishNote.text.isNullOrBlank()
    }

    /** Cho phép lưu hoặc bỏ lưu món sau khi đăng nhập. */
    fun ganNutTim(khungHien: AppCompatImageButton, idMon: String, sauKhiDoi: () -> Unit = {}) {
        /** Kiểm tra món có trong danh sách yêu thích của tài khoản. */
        fun daLuu() = manHinh.moHinh.taiKhoan != null && idMon in manHinh.moHinh.thanhVien.yeuThich
        hienTim(khungHien, daLuu())
        khungHien.setOnClickListener {
            if (!manHinh.canDangNhap("lưu món yêu thích")) return@setOnClickListener
            manHinh.moHinh.doiYeuThich(idMon)
            hienTim(khungHien, daLuu())
            sauKhiDoi()
        }
    }

    /** Chỉ cập nhật biểu tượng tim khi danh sách nhận payload thay đổi yêu thích. */
    internal fun hienTim(nut: AppCompatImageButton, daLuu: Boolean) {
        nut.setImageResource(if (daLuu) R.drawable.ic_heart_solid else R.drawable.ic_heart)
        nut.contentDescription = manHinh.getString(if (daLuu) R.string.bo_yeu_thich else R.string.luu_mon_yeu_thich)
        nut.tooltipText = nut.contentDescription
    }

    /** Gắn ảnh đã lưu hoặc ảnh minh họa của món vào khung. */
    fun ganAnhMon(khungHien: ImageView, mon: MonAn, banKinh: Int = 14, bia: Boolean = false, viTriAnh: Int = 0) {
        val mau = when (mon.hinhMinhHoa) {
            HinhMon.PHO -> R.color.gold_soft
            HinhMon.COM, HinhMon.BANH_MI -> R.color.rose
            HinhMon.BUN_CHA -> R.color.gold_soft
            HinhMon.RAU_TRON -> R.color.green_soft
        }
        val taiNguyen = when (mon.hinhMinhHoa) {
            HinhMon.PHO -> R.drawable.art_pho
            HinhMon.COM -> R.drawable.art_rice
            HinhMon.BUN_CHA -> R.drawable.art_bun_cha
            HinhMon.BANH_MI -> R.drawable.art_banh_mi
            HinhMon.RAU_TRON -> R.drawable.art_salad
        }
        khungHien.background = nenBoGoc(mau, banKinh)
        khungHien.clipToOutline = true
        val anhBitmap = mon.anh?.let { manHinh.anhMon.docAnh(it, bia) }
        val anhThat = AnhMinhHoaMon.layNguonAnh(mon.id).getOrNull(viTriAnh)
        if (anhBitmap == null && anhThat == null) {
            khungHien.setImageResource(taiNguyen)
            datLeTrong(khungHien, if (bia) 23 else 9, if (bia) 20 else 9)
            khungHien.scaleType = ImageView.ScaleType.FIT_CENTER
        } else {
            if (anhBitmap != null) khungHien.setImageBitmap(anhBitmap) else khungHien.setImageResource(checkNotNull(anhThat))
            datLeTrong(khungHien, 0)
            khungHien.scaleType = ImageView.ScaleType.CENTER_CROP
        }
    }

    /** Hiện ngày người dùng lưu món vào yêu thích. */
    fun ngayLuuMon(mon: MonAn) = manHinh.moHinh.thanhVien.yeuThich[mon.id]?.let { "Lưu ngày " + dinhDangNgay(it) }

    /** Hiện khoảng cách dưới một km bằng mét và các giá trị còn lại bằng km. */
    fun dinhDangKhoangCach(km: Double) = if (km < 1.0) (km * 1000).roundToInt().toString() + " m"
        else String.format(tiengViet, "%.1f km", km)
    /** Hiện điểm sao với một chữ số thập phân. */
    fun dinhDangSao(soSao: Double) = String.format(tiengViet, "%.1f", soSao)

    /** Mở hộp xác nhận trước khi chạy thao tác được chọn. */
    fun xacNhan(tieuDe: String, noiDung: String, chuNutDongY: String, khiDongY: () -> Unit) {
        MaterialAlertDialogBuilder(manHinh).setTitle(tieuDe).setMessage(noiDung)
            .setNegativeButton("Hủy", null).setPositiveButton(chuNutDongY) { _, _ -> khiDongY() }.show()
    }

    /** Mở danh sách tùy chọn và trả vị trí của mục được chọn. */
    fun chon(tieuDe: String, cacNhan: List<String>, khiChon: (Int) -> Unit) {
        MaterialAlertDialogBuilder(manHinh).setTitle(tieuDe).setItems(cacNhan.toTypedArray()) { _, thuTu -> khiChon(thuTu) }
            .setNegativeButton("Đóng", null).show()
    }

    /** Mở hộp nhập ngắn và giữ hộp mở khi nội dung chưa hợp lệ. */
    fun nhapLieu(tieuDe: String, nhan: String, giaTri: String = "", khiGui: (String) -> String?) {
        val noiDungHop = cot().also { datLeTrong(it, 21, 5) }
        val oNhap = oNhap(noiDungHop, nhan, giaTri, gioiHan = 60)
        val hopThoai = MaterialAlertDialogBuilder(manHinh).setTitle(tieuDe).setView(noiDungHop)
            .setNegativeButton("Hủy", null).setPositiveButton("Lưu", null).create()
        hopThoai.show()
        hopThoai.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val ketQua = khiGui(oNhap.input.text.toString().trim())
            if (ketQua == null) hopThoai.dismiss() else oNhap.root.error = ketQua
        }
    }
}
