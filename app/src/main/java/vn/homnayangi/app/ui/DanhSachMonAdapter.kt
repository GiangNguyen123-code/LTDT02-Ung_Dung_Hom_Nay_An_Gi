package vn.homnayangi.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.core.view.isVisible
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import vn.homnayangi.app.model.MonAn
import vn.homnayangi.app.databinding.ItemDishBinding

/** Dữ liệu hiển thị tại một thời điểm, gồm cả trạng thái tim và điểm đã tính. */
internal data class DongMon(
    val mon: MonAn,
    val sao: Double,
    val daLuu: Boolean,
    val ghiChu: String? = null
)

/** Hiển thị danh sách món bằng ViewHolder và chỉ cập nhật dòng thay đổi. */
internal class DanhSachMonAdapter(
    private val giaoDien: GiaoDien,
    private val xemMon: (MonAn) -> Unit,
    private val bamTim: ((MonAn) -> Unit)? = null
) : ListAdapter<DongMon, DanhSachMonAdapter.GiuDong>(SoSanhMon) {

    class GiuDong(val khung: ItemDishBinding) : RecyclerView.ViewHolder(khung.root)

    override fun onCreateViewHolder(khungCha: ViewGroup, loaiDong: Int): GiuDong {
        val khung = ItemDishBinding.inflate(LayoutInflater.from(khungCha.context), khungCha, false)
        val le = khung.root.layoutParams as RecyclerView.LayoutParams
        le.topMargin = giaoDien.doiDpSangPx(9)
        return GiuDong(khung)
    }

    override fun onBindViewHolder(khungDong: GiuDong, viTri: Int) {
        val dong = getItem(viTri)
        val khung = khungDong.khung
        giaoDien.ganTheMon(khung, dong.mon, dong.sao, dong.ghiChu)
        khung.favorite.isVisible = bamTim != null
        khung.root.setOnClickListener { xemMon(dong.mon) }
        bamTim?.let { khiBam ->
            giaoDien.hienTim(khung.favorite, dong.daLuu)
            khung.favorite.setOnClickListener { khiBam(dong.mon) }
        }
    }

    override fun onBindViewHolder(khungDong: GiuDong, viTri: Int, phanThayDoi: MutableList<Any>) {
        if (phanThayDoi.isNotEmpty() && phanThayDoi.all { it == Tim }) {
            giaoDien.hienTim(khungDong.khung.favorite, getItem(viTri).daLuu)
        } else {
            super.onBindViewHolder(khungDong, viTri, phanThayDoi)
        }
    }

    private data object Tim

    private object SoSanhMon : DiffUtil.ItemCallback<DongMon>() {
        override fun areItemsTheSame(mucCu: DongMon, mucMoi: DongMon) = mucCu.mon.id == mucMoi.mon.id

        override fun areContentsTheSame(mucCu: DongMon, mucMoi: DongMon) = mucCu == mucMoi

        override fun getChangePayload(mucCu: DongMon, mucMoi: DongMon): Any? =
            Tim.takeIf { mucCu.daLuu != mucMoi.daLuu && mucCu.copy(daLuu = mucMoi.daLuu) == mucMoi }
    }
}
