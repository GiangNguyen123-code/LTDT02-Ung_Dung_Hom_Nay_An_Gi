package vn.homnayangi.app.ui

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.os.BundleCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import vn.homnayangi.app.ManHinhChinh
import vn.homnayangi.app.R
import vn.homnayangi.app.databinding.DialogChatBinding
import vn.homnayangi.app.databinding.ItemTinNhanBinding
import vn.homnayangi.app.viewmodel.TinChat
import vn.homnayangi.app.viewmodel.TrangThaiChat

/** Điều khiển cửa sổ Măm Măm AI, quan sát ChatViewModel và gọi Gemini AI bất đồng bộ. */
class TroChuyen(private val chu: ManHinhChinh) {
    private var cuaSo: BottomSheetDialog? = null
    private var khung: DialogChatBinding? = null
    private var choMoLai = false

    private val moHinhChat get() = chu.moHinhChat

    /** Mở khung XML co theo nội dung, giới hạn chiều cao khi cuộc trò chuyện dài. */
    @Suppress("DEPRECATION")
    fun mo() {
        if (cuaSo?.isShowing == true) return
        moHinhChat.damBaoPhien(chu.moHinh.idThanhVien, chu.getString(R.string.chat_chao))

        val hop = BottomSheetDialog(chu)
        val khungHien = DialogChatBinding.inflate(chu.layoutInflater)
        hop.setContentView(khungHien.root)
        val giaoDien = chu.giaoDien
        hop.behavior.maxWidth = giaoDien.doiDpSangPx(540)
        hop.behavior.maxHeight = giaoDien.doiDpSangPx((chu.resources.configuration.screenHeightDp * .76f).toInt().coerceIn(180, 570))
        hop.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        hop.behavior.skipCollapsed = true
        hop.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        val boGan = DanhSachTin(chu) { id ->
            dong()
            chu.moTrang(Trang.CHI_TIET, id)
        }
        val cacChipGoiY = listOf(khungHien.duoi50k, khungHien.troiMua, khungHien.healthy, khungHien.anChay)

        khungHien.tinNhan.adapter = boGan
        khungHien.tinNhan.itemAnimator = null
        khungHien.chatInput.setText(moHinhChat.banNhap)
        khungHien.chatInput.setSelection(khungHien.chatInput.text?.length ?: 0)
        khungHien.chatVoice.isVisible = chu.moHinh.thanhVien.tuyChon.giongNoi
        khungHien.chatVoice.setOnClickListener { chu.nhapGiongNoi() }
        khungHien.chatClose.setOnClickListener { dong() }
        khungHien.chatSend.setOnClickListener { guiTuO(khungHien) }
        khungHien.chatInput.setOnEditorActionListener { _, hanhDong, _ ->
            (hanhDong == EditorInfo.IME_ACTION_SEND).also { if (it) guiTuO(khungHien) }
        }
        cacChipGoiY.forEach { theChon ->
            theChon.setOnClickListener { gui(theChon.text.toString(), khungHien) }
        }
        khungHien.root.requestFocus()

        val boTheoDoi = Observer<TrangThaiChat> { trangThai ->
            if (khung !== khungHien) return@Observer
            khungHien.chatSubtitleText.setText(
                if (trangThai.coGemini) R.string.chat_subtitle_gemini else R.string.chat_subtitle
            )
            khungHien.dangSuyNghi.isVisible = trangThai.dangTraLoi
            val sanSang = !trangThai.dangTraLoi
            khungHien.chatSend.isEnabled = sanSang
            khungHien.chatSend.alpha = if (sanSang) 1f else .5f
            khungHien.chatVoice.isEnabled = sanSang
            cacChipGoiY.forEach { it.isEnabled = sanSang }

            boGan.submitList(trangThai.cacTin) {
                if (khung === khungHien && boGan.itemCount > 0) {
                    khungHien.tinNhan.scrollToPosition(boGan.itemCount - 1)
                }
            }
        }
        moHinhChat.trangThai.observe(chu, boTheoDoi)

        hop.setOnDismissListener {
            moHinhChat.trangThai.removeObserver(boTheoDoi)
            if (cuaSo === hop) {
                moHinhChat.banNhap = khungHien.chatInput.text?.toString().orEmpty()
                khungHien.tinNhan.adapter = null
                cuaSo = null
                khung = null
            }
        }
        khung = khungHien
        cuaSo = hop
        hop.show()
    }

    /** Đóng chat và để listener lưu bản nhập đang gõ. */
    fun dong() {
        cuaSo?.dismiss()
    }

    /** Gửi nội dung khi Activity Result API trả kết quả nhận giọng nói. */
    fun nhanGiongNoi(noiDung: String) {
        mo()
        gui(noiDung, khung)
    }

    /** Lưu tin nhắn và bản nhập khi Android hủy tiến trình và tạo lại Activity. */
    internal fun luuTrangThai(): Bundle {
        val trangThai = moHinhChat.trangThai.value
        val cacTin = trangThai?.cacTin.orEmpty()
        return bundleOf(
            "taiKhoan" to moHinhChat.taiKhoan,
            "monCuoi" to moHinhChat.monCuoi,
            "banNhap" to (khung?.chatInput?.text?.toString() ?: moHinhChat.banNhap),
            "dangMo" to (cuaSo?.isShowing == true),
            "soTiep" to moHinhChat.soTiep,
            "tin" to ArrayList(cacTin.map {
                bundleOf("so" to it.so, "chu" to it.chu, "gui" to it.gui, "mon" to it.mon, "ai" to it.tuGemini)
            })
        )
    }

    /** Nạp phiên chat nếu tài khoản khôi phục trùng với phiên đã lưu. */
    internal fun khoiPhuc(trangThai: Bundle?) {
        if (trangThai == null || trangThai.getString("taiKhoan") != chu.moHinh.idThanhVien) return
        choMoLai = trangThai.getBoolean("dangMo")
        if (moHinhChat.taiKhoan == chu.moHinh.idThanhVien && !moHinhChat.trangThai.value?.cacTin.isNullOrEmpty()) return
        val sach = BundleCompat.getParcelableArrayList(trangThai, "tin", Bundle::class.java).orEmpty()
        val cacTin = sach.map {
            TinChat(
                it.getLong("so"),
                it.getString("chu").orEmpty(),
                it.getBoolean("gui"),
                it.getString("mon"),
                it.getBoolean("ai")
            )
        }
        moHinhChat.khoiPhuc(
            idThanhVien = chu.moHinh.idThanhVien,
            idMonCu = trangThai.getString("monCuoi"),
            noiDungNhap = trangThai.getString("banNhap").orEmpty(),
            soTiepTheo = trangThai.getLong("soTiep"),
            cacTin = cacTin
        )
    }

    /** Mở lại hộp chat sau khi Activity đã sẵn sàng nếu xoay máy trong lúc chat. */
    internal fun moNeuDangDo() {
        if (!choMoLai) return
        choMoLai = false
        if (chu.trangHienTai == Trang.TRANG_CHU) mo()
    }

    private fun guiTuO(khungHien: DialogChatBinding) {
        gui(khungHien.chatInput.text?.toString().orEmpty(), khungHien)
    }

    private fun gui(noiDung: String, khungHien: DialogChatBinding?) {
        if (noiDung.trim().isEmpty()) return
        if (moHinhChat.trangThai.value?.dangTraLoi == true) return
        khungHien?.chatInput?.text?.clear()
        moHinhChat.gui(noiDung)
    }

    /** Tái sử dụng row XML cho cả tin gửi và tin nhận. */
    private class DanhSachTin(private val chu: ManHinhChinh, private val moMon: (String) -> Unit) :
        ListAdapter<TinChat, DanhSachTin.GiuTin>(SoSanhTin) {
        class GiuTin(val khungHien: ItemTinNhanBinding) : RecyclerView.ViewHolder(khungHien.root)

        override fun onCreateViewHolder(khungCha: ViewGroup, loaiDong: Int): GiuTin =
            GiuTin(ItemTinNhanBinding.inflate(LayoutInflater.from(khungCha.context), khungCha, false))

        override fun onBindViewHolder(khungDong: GiuTin, viTri: Int) {
            val tin = getItem(viTri)
            val khungHien = khungDong.khungHien
            val le = khungHien.bongChat.layoutParams as FrameLayout.LayoutParams
            le.gravity = if (tin.gui) Gravity.END else Gravity.START
            le.marginStart = if (tin.gui) chu.giaoDien.doiDpSangPx(30) else 0
            le.marginEnd = if (tin.gui) 0 else chu.giaoDien.doiDpSangPx(30)
            khungHien.bongChat.layoutParams = le
            khungHien.bongChat.background = AppCompatResources.getDrawable(
                chu,
                if (tin.gui) R.drawable.bg_tin_gui else R.drawable.bg_tin_nhan
            )
            khungHien.noiDung.text = tin.chu
            khungHien.noiDung.setTextColor(chu.giaoDien.layMau(if (tin.gui) R.color.surface else R.color.ink))
            val mon = tin.mon?.takeIf { id -> chu.moHinh.monDuocXem().any { it.id == id } }
            khungHien.xemMon.isVisible = mon != null
            khungHien.xemMon.setOnClickListener { mon?.let(moMon) }
        }
    }

    private object SoSanhTin : DiffUtil.ItemCallback<TinChat>() {
        override fun areItemsTheSame(mucCu: TinChat, mucMoi: TinChat) = mucCu.so == mucMoi.so
        override fun areContentsTheSame(mucCu: TinChat, mucMoi: TinChat) = mucCu == mucMoi
    }
}
