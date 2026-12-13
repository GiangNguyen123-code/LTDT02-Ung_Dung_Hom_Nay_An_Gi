package vn.homnayangi.app.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import vn.homnayangi.app.ManHinhChinh
import vn.homnayangi.app.R
import vn.homnayangi.app.model.BoLocMon
import vn.homnayangi.app.model.CachSapXep
import vn.homnayangi.app.model.ThoiTiet
import vn.homnayangi.app.model.tiengViet
import vn.homnayangi.app.databinding.ContentCatalogBinding
import vn.homnayangi.app.databinding.HeaderDanhMucBinding

/** Quản lý giao diện và bộ lọc cho Khám phá, Món hợp thời tiết và Món yêu thích. */
class DanhMucFragment : Fragment(R.layout.content_catalog) {
    private var khung: ContentCatalogBinding? = null
    private val chu get() = requireActivity() as ManHinhChinh

    override fun onViewCreated(khungHien: View, trangThaiDaLuu: Bundle?) {
        super.onViewCreated(khungHien, trangThaiDaLuu)
        val man = ContentCatalogBinding.bind(khungHien)
        khung = man
        val danhSachCuon = man.root
        val dau = HeaderDanhMucBinding.inflate(LayoutInflater.from(requireContext()), danhSachCuon, false)
        val cheDo = requireArguments().getString("cheDo")
        val yeuThich = cheDo == Trang.YEU_THICH.name
        val thoiTiet = cheDo == Trang.THOI_TIET.name

        lateinit var danhSach: DanhSachMonAdapter
        danhSach = DanhSachMonAdapter(chu.giaoDien, xemMon = { chu.moTrang(Trang.CHI_TIET, it.id) }, bamTim = { mon ->
            if (chu.canDangNhap("lưu món yêu thích")) {
                chu.moHinh.doiYeuThich(mon.id)
                veDanhSach(dau, danhSach, yeuThich, thoiTiet)
            }
        })
        danhSachCuon.adapter = ConcatAdapter(DauDanhMucAdapter(dau.root), danhSach)
        // Tim đổi bằng payload, những mục khác giữ animation chèn/xóa/move mặc định.
        dau.khungTimMon.isVisible = !yeuThich
        dau.sapXep.isVisible = !yeuThich
        dau.thoiTietDanhMuc.root.isVisible = thoiTiet
        cauHinhBoLoc(man, dau, danhSach, yeuThich, thoiTiet)

        if (thoiTiet) ganThoiTiet(chu, dau.thoiTietDanhMuc, trangChu = false,
            conMo = { khung === man }, doiDuLieu = {
                if (khung === man) veDanhSach(dau, danhSach, yeuThich, thoiTiet)
            })
        chu.moHinh.trangThai.observe(viewLifecycleOwner) {
            if (khung === man) veDanhSach(dau, danhSach, yeuThich, thoiTiet)
        }
        veDanhSach(dau, danhSach, yeuThich, thoiTiet)

        val dong = requireArguments().getInt("dong")
        val le = requireArguments().getInt("le")
        if (dong > 0 || le != 0) {
            (danhSachCuon.layoutManager as LinearLayoutManager).scrollToPositionWithOffset(dong, le)
        }
    }

    /** Gắn ô tìm kiếm, các bộ lọc loại món và thao tác sắp xếp. */
    private fun cauHinhBoLoc(man: ContentCatalogBinding, dau: HeaderDanhMucBinding,
        danhSach: DanhSachMonAdapter, yeuThich: Boolean, thoiTiet: Boolean) {
        dau.tuKhoa.setText(chu.tuKhoa)
        dau.tuKhoa.doAfterTextChanged {
            if (khung !== man) return@doAfterTextChanged
            chu.tuKhoa = it.toString()
            veDanhSach(dau, danhSach, yeuThich, thoiTiet)
        }
        dau.tuKhoa.setOnEditorActionListener { _, hanhDong, _ ->
            (hanhDong == EditorInfo.IME_ACTION_SEARCH).also { if (it) chu.anBanPhim() }
        }
        if (chu.boLocMon.daLoc()) dau.locMon.contentDescription = getString(R.string.loc_dang_ap_dung)
        dau.locMon.setOnClickListener { chu.moTrang(Trang.BO_LOC, if (thoiTiet) "weather" else "") }
        dau.sapXep.setOnClickListener {
            chu.giaoDien.chon(getString(R.string.sap_xep_mon), CachSapXep.entries.map { it.nhan }) {
                chu.cachSapXep = CachSapXep.entries[it]
                veDanhSach(dau, danhSach, yeuThich, thoiTiet)
            }
        }
        if (!yeuThich) ganLoaiKhamPha(dau, danhSach, thoiTiet)
    }

    /** Các nhóm phổ biến và nhóm người dùng chọn từ Trang chủ. */
    private fun loaiKhamPha(): List<String> =
        (listOf(R.string.loai_mon_nuoc, R.string.loai_com_mi, R.string.loai_an_vat, R.string.loai_healthy)
            .map { getString(it) }.filter { it in chu.moHinh.duLieu.cacLoai } + listOfNotNull(chu.loaiChonNhanh)).distinct()

    /** Gắn chip từ tập loại món thật của màn hình. */
    private fun ganChip(dau: HeaderDanhMucBinding, tatCa: String, loai: List<String>, chon: String?,
        doiLoai: (String?) -> Unit) {
        dau.chonLoaiMon.removeAllViews()
        dau.chonLoaiMon.addView(chu.giaoDien.cacTheChon(listOf(tatCa) + loai, setOf(chon ?: tatCa),
            chonMot = true, batBuoc = true) { doiLoai(it.firstOrNull()?.takeUnless { ten -> ten == tatCa }) })
    }

    /** Gắn lại loại món sau khi xóa bộ lọc hoặc đổi nhóm. */
    private fun ganLoaiKhamPha(dau: HeaderDanhMucBinding, danhSach: DanhSachMonAdapter, thoiTiet: Boolean) {
        ganChip(dau, getString(R.string.tat_ca_mon), loaiKhamPha(), chu.loaiChonNhanh) {
            chu.loaiChonNhanh = it
            veDanhSach(dau, danhSach, yeuThich = false, thoiTiet = thoiTiet)
        }
    }

    /** Tạo bản chụp kết quả lọc và gửi vào DiffUtil qua submitList. */
    private fun veDanhSach(dau: HeaderDanhMucBinding, danhSach: DanhSachMonAdapter, yeuThich: Boolean, thoiTiet: Boolean) {
        val moHinh = chu.moHinh
        val yeuThichHienTai = if (moHinh.taiKhoan == null) emptyMap() else moHinh.thanhVien.yeuThich
        val duBao = moHinh.thoiTiet.takeIf { thoiTiet && chu.duBao != null }
        val danhSachMon = if (yeuThich) {
            val daLuu = moHinh.monDuocXem().filter { it.id in yeuThichHienTai }
                .sortedByDescending { yeuThichHienTai[it.id] }
            val loai = daLuu.map { it.loaiMon }.distinct()
            if (chu.loaiYeuThich !in loai) chu.loaiYeuThich = null
            val tatCa = getString(R.string.tat_ca_mon) + " (" + daLuu.size + ")"
            ganChip(dau, tatCa, loai, chu.loaiYeuThich) {
                chu.loaiYeuThich = it
                veDanhSach(dau, danhSach, yeuThich, thoiTiet)
            }
            daLuu.filter { chu.loaiYeuThich == null || it.loaiMon == chu.loaiYeuThich }
        } else {
            moHinh.locDanhMuc(chu.tuKhoa, chu.loaiChonNhanh, duBao, chu.boLocMon, chu.cachSapXep)
        }
        dau.soMon.text = getString(if (thoiTiet && duBao != null) R.string.so_mon_thoi_tiet else R.string.so_mon, danhSachMon.size)
        dau.sapXep.text = getString(R.string.dinh_dang_sap_xep, chu.cachSapXep.nhan)
        dau.trong.root.isVisible = danhSachMon.isEmpty()
        if (danhSachMon.isEmpty()) {
            dau.trong.tieuDe.setText(if (yeuThich) R.string.chua_co_mon_luu else R.string.chua_tim_thay_mon)
            dau.trong.moTa.setText(if (yeuThich) R.string.huong_dan_luu_mon else R.string.doi_tu_khoa)
            dau.trong.hanhDong.setText(if (yeuThich) R.string.kham_pha_mon_an else R.string.xoa_bo_loc)
            dau.trong.hanhDong.setOnClickListener {
                if (yeuThich) chu.chuyenTab(Trang.KHAM_PHA)
                else {
                    chu.tuKhoa = ""
                    chu.loaiChonNhanh = null
                    chu.boLocMon = BoLocMon()
                    dau.locMon.contentDescription = getString(R.string.filters)
                    ganLoaiKhamPha(dau, danhSach, thoiTiet)
                    if (dau.tuKhoa.text.isNullOrEmpty()) veDanhSach(dau, danhSach, yeuThich, thoiTiet)
                    else dau.tuKhoa.setText("")
                }
            }
        }

        danhSach.submitList(danhSachMon.map { mon ->
            val ghiChu = when {
                yeuThich -> chu.giaoDien.ngayLuuMon(mon)
                duBao == null || duBao == ThoiTiet.BAT_KY -> null
                ThoiTiet.BAT_KY in mon.thoiTiet -> "Hợp mọi thời tiết"
                else -> "Hợp " + duBao.nhan.lowercase(tiengViet)
            }
            DongMon(mon, moHinh.tinhSao(mon), mon.id in yeuThichHienTai, ghiChu)
        })
    }

    /** Ghi lại dòng và độ lệch để cuộn về đúng vị trí khi quay lại. */
    internal fun viTriCuon(): Pair<Int, Int> {
        val danhSachCuon = khung?.root ?: return 0 to 0
        val boTri = danhSachCuon.layoutManager as LinearLayoutManager
        val dong = boTri.findFirstVisibleItemPosition().coerceAtLeast(0)
        val le = boTri.findViewByPosition(dong)?.let { boTri.getDecoratedTop(it) - danhSachCuon.paddingTop } ?: 0
        return dong to le
    }

    override fun onDestroyView() {
        // Fragment có thể sống lâu hơn View, giải phóng binding và adapter tại đây.
        khung?.root?.adapter = null
        khung = null
        super.onDestroyView()
    }

    companion object {
        /** Truyền chế độ và vị trí bằng arguments để FragmentManager khôi phục được. */
        internal fun tao(trangHienTai: Trang, dong: Int, le: Int) = DanhMucFragment().apply {
            arguments = bundleOf("cheDo" to trangHienTai.name, "dong" to dong, "le" to le)
        }
    }
}

private class DauDanhMucAdapter(private val khungHien: View) : RecyclerView.Adapter<DauDanhMucAdapter.GiuDau>() {
    class GiuDau(khungHien: View) : RecyclerView.ViewHolder(khungHien)

    override fun getItemCount() = 1
    override fun onCreateViewHolder(khungCha: ViewGroup, loaiDong: Int) = GiuDau(khungHien)
    override fun onBindViewHolder(khungDong: GiuDau, viTri: Int) = Unit
}
