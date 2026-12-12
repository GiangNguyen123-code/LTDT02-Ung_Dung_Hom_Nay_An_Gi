package vn.homnayangi.app.ui

import android.content.Intent
import android.net.Uri
import android.text.method.LinkMovementMethod
import android.widget.LinearLayout
import androidx.core.text.HtmlCompat
import androidx.core.view.doOnAttach
import androidx.core.view.doOnDetach
import androidx.core.view.isVisible
import com.google.android.gms.maps.model.LatLng
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.homnayangi.app.ManHinhChinh
import vn.homnayangi.app.R
import vn.homnayangi.app.databinding.ItemQuanGanDayBinding
import vn.homnayangi.app.databinding.SectionQuanGanDayBinding
import vn.homnayangi.app.model.NguonQuan
import vn.homnayangi.app.model.QuanGan
import vn.homnayangi.app.model.tiengViet

/** Điều khiển khối quán gợi ý trên màn hình Tìm quán. */
internal class BangQuanGan(private val chu: ManHinhChinh, private val khung: SectionQuanGanDayBinding) {
    private var lanTim = 0
    private var tuKhoaDangTim: String? = null

    /** UI nhận trạng thái chỉ đọc từ ViewModel và vẽ thẻ quán. */
    fun gan(
        tuKhoa: () -> String,
        moBanDo: (() -> Unit)? = null,
        tuDong: Boolean = false,
        capNhatBanDo: ((LatLng, List<QuanGan>) -> Unit)? = null
    ) {
        val moHinh = chu.moHinhTimQuan
        khung.trangThai.text = ""
        khung.timQuan.isVisible = true
        khung.timQuan.setText(R.string.nut_tim_quan)
        khung.moBanDo.isVisible = moBanDo != null
        khung.moBanDo.setOnClickListener { moBanDo?.invoke() }
        khung.timQuan.setOnClickListener {
            chu.anBanPhim()
            val lan = ++lanTim
            val tuKhoaLanNay = tuKhoa()
            tuKhoaDangTim = tuKhoaLanNay
            khung.timQuan.isEnabled = false
            khung.dangTai.isVisible = true
            khung.trangThai.setText(R.string.dang_lay_vi_tri)
            chu.viTriThietBi.layViTri { ketQua ->
                if (!khung.root.isAttachedToWindow || lan != lanTim) return@layViTri
                ketQua.onSuccess { viTri -> moHinh.timQuan(tuKhoaLanNay, LatLng(viTri.latitude, viTri.longitude)) }
                    .onFailure { loi ->
                        khung.trangThai.text = loi.message ?: chu.getString(R.string.chua_co_vi_tri)
                        khung.dangTai.isVisible = false
                        khung.timQuan.isEnabled = true
                        khung.timQuan.setText(if (chu.viTriThietBi.coQuyen()) R.string.thu_lai else R.string.cap_quyen_vi_tri)
                    }
            }
        }
        khung.nguonOsm.setOnClickListener { chu.moLienKet("https://www.openstreetmap.org/copyright") }
        val boTheoDoi = androidx.lifecycle.Observer<vn.homnayangi.app.viewmodel.TrangThaiTimQuan> { trangThai ->
            if (trangThai.tam == null) return@Observer
            if (trangThai.tuKhoa != tuKhoaDangTim && trangThai.tuKhoa != tuKhoa()) return@Observer
            khung.timQuan.isEnabled = !trangThai.dangTai
            khung.dangTai.isVisible = trangThai.dangTai
            khung.danhSachQuan.removeAllViews()
            khung.nguonQuan.isVisible = trangThai.cacQuan.isNotEmpty()
            khung.logoGoogleMaps.isVisible = trangThai.cacQuan.any { it.nguon == NguonQuan.GOOGLE }
            khung.nguonOsm.isVisible = trangThai.cacQuan.any { it.nguon == NguonQuan.OPENSTREETMAP }
            khung.nguonAi.isVisible = trangThai.cacQuan.any { it.nguon == NguonQuan.AI }
            hienQuan(trangThai.cacQuan, trangThai.tuKhoa, trangThai.tam)
            khung.trangThai.text = when {
                trangThai.dangTai -> chu.getString(R.string.dang_tim_quan)
                trangThai.loi != null -> trangThai.loi
                trangThai.cacQuan.isEmpty() -> chu.getString(R.string.chua_co_quan_5km)
                trangThai.ghiChu != null -> trangThai.ghiChu
                else -> chu.resources.getQuantityString(R.plurals.quan_gan_trong_5km, trangThai.cacQuan.size, trangThai.cacQuan.size)
            }
            khung.timQuan.setText(if (trangThai.loi != null) R.string.thu_lai else R.string.nut_tim_quan)
            if (!trangThai.dangTai && trangThai.cacQuan.isNotEmpty()) {
                trangThai.tam?.let { capNhatBanDo?.invoke(it, trangThai.cacQuan) }
            }
        }
        khung.root.doOnAttach { khungHien ->
            moHinh.trangThai.observe(chu, boTheoDoi)
            if (tuDong) khungHien.post {
                if (khungHien.isAttachedToWindow &&
                    (moHinh.trangThai.value?.dangTai != true || moHinh.trangThai.value?.tuKhoa != tuKhoa())
                ) {
                    khung.timQuan.performClick()
                }
            }
            khungHien.doOnDetach {
                lanTim++
                moHinh.trangThai.removeObserver(boTheoDoi)
            }
        }
    }

    /** Gán các quán vào thẻ XML, gồm khoảng cách km, khung giờ, sao đánh giá và nút mở rộng trên Google Maps. */
    private fun hienQuan(quan: List<QuanGan>, tuKhoa: String, tam: LatLng?) {
        for (muc in quan) {
            val the = ItemQuanGanDayBinding.inflate(chu.layoutInflater, khung.danhSachQuan, false)
            val km = muc.met / 1_000.0
            val khoangCach = String.format(tiengViet, if (km < 1) "%.2f km" else "%.1f km", km)
            the.tenQuan.text = muc.ten
            the.diaChi.text = muc.diaChi ?: chu.getString(R.string.chua_co_dia_chi)
            the.khoangCach.isVisible = muc.nguon != NguonQuan.AI || muc.met > 0f
            the.khoangCach.text = chu.getString(R.string.khoang_cach_quan, khoangCach)
            the.gioMo.text = muc.gioMo
            the.soSao.isVisible = muc.sao != null
            the.soSao.text = muc.sao?.let { chu.getString(R.string.dinh_dang_sao, chu.giaoDien.dinhDangSao(it)) }
                ?: chu.getString(R.string.chua_co_danh_gia)
            the.ghiNguon.isVisible = muc.ghiNguon.isNotEmpty()
            if (the.ghiNguon.isVisible) {
                the.ghiNguon.text = HtmlCompat.fromHtml(muc.ghiNguon.joinToString("<br>"), HtmlCompat.FROM_HTML_MODE_COMPACT)
                the.ghiNguon.movementMethod = LinkMovementMethod.getInstance()
            }
            the.root.tooltipText = chu.getString(R.string.xem_chi_duong, muc.ten)
            val moTuyChon = { hienChonMapsHoacGrab(muc) }
            the.tenQuan.setOnClickListener { moTuyChon() }
            the.root.setOnClickListener { moTuyChon() }
            khung.danhSachQuan.addView(the.root)
        }

        // Thêm nút tìm nhiều quán hơn trên Google Maps ngay dưới danh sách quán
        if (quan.isNotEmpty()) {
            val nutTimThem = MaterialButton(
                chu,
                null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle
            ).apply {
                setText(R.string.tim_them_google_maps)
                isAllCaps = false
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = chu.giaoDien.doiDpSangPx(8)
                }
                setOnClickListener { moTimThemTrenGoogleMaps(tuKhoa, tam) }
            }
            khung.danhSachQuan.addView(nutTimThem)
        }
    }

    /** Hiện hộp thoại Material cho người dùng chọn mở Google Maps hoặc tìm đặt món trên GrabFood. */
    private fun hienChonMapsHoacGrab(muc: QuanGan) {
        val luaChon = arrayOf(
            chu.getString(R.string.chi_duong_google_maps),
            chu.getString(R.string.tim_dat_grabfood)
        )
        MaterialAlertDialogBuilder(chu)
            .setTitle(muc.ten)
            .setItems(luaChon) { _, which ->
                when (which) {
                    0 -> chu.moLienKet(muc.lienKetChiDuong())
                    1 -> moGrabFood(muc.ten)
                }
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    /** Mở thẳng tìm kiếm trên ứng dụng Grab (ưu tiên app, fallback sang web). */
    private fun moGrabFood(tenQuan: String) {
        val uri = Uri.parse(
            "https://food.grab.com/vn/vi/restaurants?search=${Uri.encode(tenQuan.trim())}"
        )
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.grabtaxi.passenger")
        }
        try {
            chu.startActivity(intent)
        } catch (_: Exception) {
            chu.moLienKet(uri.toString())
        }
    }

    /** Mở Google Maps tìm toàn bộ các quán bán món này quanh vị trí người dùng. */
    private fun moTimThemTrenGoogleMaps(tuKhoa: String, tam: LatLng?) {
        val monCanTim = tuKhoa.trim().ifBlank { "quán ăn ngon" }
        val uri = if (tam != null) {
            Uri.parse("geo:${tam.latitude},${tam.longitude}?q=${Uri.encode(monCanTim)}")
        } else {
            Uri.parse("geo:0,0?q=${Uri.encode(monCanTim)}")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
        }
        try {
            chu.startActivity(intent)
        } catch (_: Exception) {
            chu.moLienKet("https://www.google.com/maps/search/?api=1&query=${Uri.encode(monCanTim)}")
        }
    }
}
