package vn.homnayangi.app.ui

import androidx.core.view.isVisible
import androidx.core.view.doOnAttach
import androidx.core.view.doOnDetach
import androidx.lifecycle.Observer
import vn.homnayangi.app.viewmodel.TrangThaiThoiTiet
import vn.homnayangi.app.ManHinhChinh
import vn.homnayangi.app.R
import vn.homnayangi.app.model.BoLocMon
import vn.homnayangi.app.model.ThoiTiet
import vn.homnayangi.app.databinding.SectionThoiTietBinding
import java.time.LocalDate

/** Điền dự báo vào thẻ XML và cập nhật gợi ý món khi chọn ngày. */
internal fun ganThoiTiet(
    chu: ManHinhChinh,
    khung: SectionThoiTietBinding,
    trangChu: Boolean,
    conMo: () -> Boolean,
    doiDuLieu: () -> Unit
) {
    if (khung.root.getTag(R.id.theo_doi_thoi_tiet) == null) {
        khung.root.setTag(R.id.theo_doi_thoi_tiet, true)
        var lanGanDau = true
        val boTheoDoi = Observer<TrangThaiThoiTiet> { trangThai ->
            if (!conMo()) return@Observer
            if (trangThai.dangTai) {
                khung.layViTri.isEnabled = false
                khung.layViTri.setText(R.string.dang_lay_thoi_tiet)
            } else {
                if (!lanGanDau) {
                    chu.moHinh.thoiTiet = (trangThai.duBao?.cacNgay?.firstOrNull { it.ngay == chu.ngayDuBao }
                        ?: trangThai.duBao?.hienTai)?.thoiTietMon ?: ThoiTiet.BAT_KY
                    ganThoiTiet(chu, khung, trangChu, conMo, doiDuLieu)
                    doiDuLieu()
                }
                khung.thongBaoLoi.text = trangThai.loi.orEmpty()
                khung.thongBaoLoi.isVisible = trangThai.loi != null
            }
            lanGanDau = false
        }
        khung.root.doOnAttach {
            chu.moHinhThoiTiet.trangThai.observe(chu, boTheoDoi)
            it.doOnDetach { chu.moHinhThoiTiet.trangThai.removeObserver(boTheoDoi) }
        }
    }
    val duBao = chu.duBao
    val ngayChon = duBao?.cacNgay?.firstOrNull { it.ngay == chu.ngayDuBao } ?: duBao?.hienTai
    val thoiTiet = ngayChon?.thoiTietMon ?: ThoiTiet.BAT_KY
    val (chuMau, nen) = when (thoiTiet) {
        ThoiTiet.MUA, ThoiTiet.SE_LANH -> R.color.blue to R.color.blue_soft
        ThoiTiet.NANG -> R.color.gold to R.color.gold_soft
        ThoiTiet.BAT_KY -> R.color.green to R.color.green_soft
    }
    val mau = chu.giaoDien.layMau(chuMau)
    khung.root.setCardBackgroundColor(chu.giaoDien.layMau(nen))
    khung.bieuTuong.text = thoiTiet.bieuTuong
    listOf(khung.tieuDeThoiTiet, khung.trangThai, khung.goiY, khung.nguon, khung.thongBaoLoi).forEach {
        it.setTextColor(mau)
    }
    khung.trangThai.text = ngayChon?.let { it.tinhTrang + " · " + it.nhietDo }
        ?: chu.getString(R.string.thoi_tiet_goi_y)
    khung.goiY.text = thoiTiet.goiY
    khung.goiY.isVisible = duBao != null
    khung.nguon.isVisible = duBao != null
    khung.nguon.setOnClickListener { chu.moLienKet("https://open-meteo.com/") }
    khung.chonNgay.isVisible = duBao != null
    khung.chonNgay.removeAllViews()

    if (duBao != null) {
        val ngay = linkedMapOf<String, String?>("Hiện tại" to null)
        duBao.cacNgay.forEach {
            val ngayDuBao = LocalDate.parse(it.ngay)
            ngay[if (it.ngay == duBao.hienTai.ngay) "Hôm nay" else
                ngayDuBao.dayOfMonth.toString() + "/" + ngayDuBao.monthValue] = it.ngay
        }
        val nhanDangChon = ngay.entries.firstOrNull { it.value == chu.ngayDuBao }?.key ?: "Hiện tại"
        khung.chonNgay.addView(chu.giaoDien.cacTheChon(ngay.keys.toList(), setOf(nhanDangChon), chonMot = true, batBuoc = true) {
            val chon = ngay[it.firstOrNull()]
            if (chon == chu.ngayDuBao) return@cacTheChon
            chu.ngayDuBao = chon
            chu.moHinh.thoiTiet = (duBao.cacNgay.firstOrNull { mau -> mau.ngay == chon } ?: duBao.hienTai).thoiTietMon
            ganThoiTiet(chu, khung, trangChu, conMo, doiDuLieu)
            doiDuLieu()
        })
    }
    khung.xemMon.isVisible = trangChu && duBao != null
    khung.xemMon.setOnClickListener {
        chu.tuKhoa = ""
        chu.loaiChonNhanh = null
        chu.boLocMon = BoLocMon()
        chu.moTrang(Trang.THOI_TIET)
    }
    khung.thongBaoLoi.isVisible = false
    khung.layViTri.isEnabled = true
    khung.layViTri.setText(if (duBao == null) R.string.dung_vi_tri else R.string.cap_nhat_thoi_tiet)
    khung.layViTri.setOnClickListener { taiDuBao(chu, khung, trangChu, conMo, doiDuLieu) }
    if (!trangChu && duBao == null && !chu.moHinhThoiTiet.daYeuCauViTri) {
        chu.moHinhThoiTiet.daYeuCauViTri = true
        khung.root.doOnAttach { khung.layViTri.performClick() }
    }
}

/** Xin quyền và tọa độ tại UI, giao việc gọi mạng cho ViewModel. */
private fun taiDuBao(chu: ManHinhChinh, khung: SectionThoiTietBinding, trangChu: Boolean,
    conMo: () -> Boolean, doiDuLieu: () -> Unit) {
    khung.layViTri.isEnabled = false
    khung.layViTri.setText(R.string.dang_lay_thoi_tiet)
    khung.thongBaoLoi.isVisible = false
    chu.moHinhThoiTiet.dangChoViTri = true
    chu.viTriThietBi.layViTri { ketQua ->
        if (!conMo()) return@layViTri
        chu.moHinhThoiTiet.dangChoViTri = false
        ketQua.onSuccess { viTri -> chu.moHinhThoiTiet.taiDuBao(viTri.latitude, viTri.longitude) }
            .onFailure { loi ->
                khung.thongBaoLoi.text = loi.message ?: chu.getString(R.string.chua_co_vi_tri)
                khung.thongBaoLoi.isVisible = true
                khung.layViTri.setText(if (chu.viTriThietBi.coQuyen()) R.string.thu_lai else R.string.cap_quyen_vi_tri)
                khung.layViTri.isEnabled = true
            }
    }
}
