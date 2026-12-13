package vn.homnayangi.app.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import androidx.core.view.ViewCompat
import androidx.core.view.doOnAttach
import androidx.core.view.doOnDetach
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import vn.homnayangi.app.ManHinhChinh
import vn.homnayangi.app.R
import vn.homnayangi.app.model.MonAn
import vn.homnayangi.app.databinding.ContentHomeBinding
import vn.homnayangi.app.databinding.ItemAnhMonBinding
import vn.homnayangi.app.databinding.ItemChamAnhBinding
import vn.homnayangi.app.databinding.SectionAnhMonBinding
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Đặt ảnh mới lên trên ảnh cũ, giữ ảnh cũ hiện đủ trong suốt lúc chuyển ảnh. */
internal fun chayBanner(chu: ManHinhChinh, khung: ContentHomeBinding, cacMon: List<MonAn>) {
    var anhHien = khung.bannerAnh
    var anhKe = khung.bannerAnhKe
    var viTri = 0
    cacMon.firstOrNull()?.let { chu.giaoDien.ganAnhMon(anhHien, it, banKinh = 60) }
    if (!ValueAnimator.areAnimatorsEnabled()) return

    val nen = NenBanner(chu.giaoDien.doiDpSangPx(23).toFloat())
    khung.banner.background = nen
    val dongNen = ValueAnimator.ofFloat(0f, (2 * PI).toFloat()).apply {
        duration = 12_000
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { nen.chuyen(it.animatedValue as Float) }
    }
    var chuyenAnh: ValueAnimator? = null
    var dangChay = false
    val vungHien = Rect()
    val thayAnh = object : Runnable {
        override fun run() {
            if (!dangChay) return
            if (khung.banner.getGlobalVisibleRect(vungHien)) {
                val hen = this
                val tiep = (viTri + 1) % cacMon.size
                // Lớp trên được chuẩn bị trong suốt. Lớp bên dưới luôn giữ alpha = 1.
                anhKe.alpha = 0f
                anhKe.bringToFront()
                chu.giaoDien.ganAnhMon(anhKe, cacMon[tiep], banKinh = 60)
                chuyenAnh = ValueAnimator.ofFloat(0f, 1f).apply {
                    duration = 480
                    interpolator = PathInterpolator(.2f, 0f, .2f, 1f)
                    addUpdateListener { anhKe.alpha = it.animatedValue as Float }
                    addListener(object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(hieuUng: Animator) {
                            if (!dangChay) return
                            anhHien.alpha = 0f
                            val lopCu = anhHien
                            anhHien = anhKe
                            anhKe = lopCu
                            viTri = tiep
                            khung.banner.postDelayed(hen, 1_870)
                        }
                    })
                    start()
                }
            } else khung.banner.postDelayed(this, 2_350)
        }
    }
    chayKhiHien(chu, khung.banner, batDau = {
        dangChay = true
        dongNen.start()
        if (cacMon.size > 1) khung.banner.postDelayed(thayAnh, 2_350)
    }, dung = {
        dangChay = false
        dongNen.cancel()
        khung.banner.removeCallbacks(thayAnh)
        chuyenAnh?.cancel()
        anhKe.alpha = 0f
        anhHien.alpha = 1f
    })
}

/** Gắn ViewPager2 và tạo một chấm có thể chọn cho mỗi ảnh. */
internal fun ganBoAnh(chu: ManHinhChinh, khung: SectionAnhMonBinding, mon: MonAn, viTri: Int) {
    val boAnh = khung.boAnh
    val soAnh = if (mon.anh != null) 1 else AnhMinhHoaMon.layNguonAnh(mon.id).size.coerceAtLeast(1)
    boAnh.adapter = DanhSachAnh(chu, mon, soAnh)
    boAnh.isUserInputEnabled = soAnh > 1
    boAnh.setCurrentItem(viTri.coerceIn(0, soAnh - 1), false)

    val tuChuyen = Runnable { boAnh.setCurrentItem((boAnh.currentItem + 1) % soAnh, true) }
    /** Đặt lại lịch tự chuyển ảnh sau khi người dùng dừng vuốt. */
    fun henChuyen() {
        boAnh.removeCallbacks(tuChuyen)
        if (soAnh > 1 && chu.lifecycle.currentState == Lifecycle.State.RESUMED &&
            ValueAnimator.areAnimatorsEnabled() && boAnh.isAttachedToWindow &&
            boAnh.scrollState == ViewPager2.SCROLL_STATE_IDLE
        ) boAnh.postDelayed(tuChuyen, 4_500)
    }
    val cacCham = List(soAnh) { so ->
        ItemChamAnhBinding.inflate(chu.layoutInflater, khung.chamAnh, false).root.apply {
            contentDescription = chu.getString(R.string.cham_anh, so + 1)
            if (soAnh > 1) setOnClickListener {
                boAnh.setCurrentItem(so, true)
                henChuyen()
            }
            isClickable = soAnh > 1
            isFocusable = soAnh > 1
            khung.chamAnh.addView(this)
        }
    }
    val trangAnh = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageSelected(viTri: Int) {
            cacCham.forEachIndexed { thuTu, cham ->
                cham.isSelected = thuTu == viTri
                ViewCompat.setStateDescription(cham, if (cham.isSelected) chu.getString(R.string.da_chon) else null)
            }
        }

        override fun onPageScrollStateChanged(trangThai: Int) = henChuyen()
    }
    trangAnh.onPageSelected(boAnh.currentItem)
    boAnh.registerOnPageChangeCallback(trangAnh)
    // Chỉ dọn sau khi View đã được gắn. Khi đang inflate, bộ ảnh vẫn cần giữ adapter.
    boAnh.doOnAttach {
        it.doOnDetach {
            boAnh.removeCallbacks(tuChuyen)
            boAnh.unregisterOnPageChangeCallback(trangAnh)
            boAnh.adapter = null
        }
    }
    chayKhiHien(chu, boAnh, ::henChuyen) { boAnh.removeCallbacks(tuChuyen) }
}

/** Adapter cho số ảnh cố định của một món. */
private class DanhSachAnh(private val chu: ManHinhChinh, private val mon: MonAn, private val soAnh: Int) :
    RecyclerView.Adapter<DanhSachAnh.GiuAnh>() {
    class GiuAnh(val khung: ItemAnhMonBinding) : RecyclerView.ViewHolder(khung.root)

    override fun getItemCount() = soAnh

    override fun onCreateViewHolder(khungCha: ViewGroup, loaiDong: Int) =
        GiuAnh(ItemAnhMonBinding.inflate(LayoutInflater.from(khungCha.context), khungCha, false))

    override fun onBindViewHolder(khungDong: GiuAnh, viTri: Int) {
        val anh = khungDong.khung.root
        anh.contentDescription = chu.getString(R.string.anh_mon, mon.ten)
        chu.giaoDien.ganAnhMon(anh, mon, banKinh = 16, bia = true, viTriAnh = viTri)
    }
}

/** Dừng timer và animation khi Activity tạm dừng hoặc View bị tháo khỏi trang. */
private fun chayKhiHien(chu: ManHinhChinh, khungHien: View, batDau: () -> Unit, dung: () -> Unit) {
    val theoDoi = object : DefaultLifecycleObserver {
        override fun onResume(chuSoHuu: LifecycleOwner) = batDau()
        override fun onPause(chuSoHuu: LifecycleOwner) = dung()
    }
    khungHien.doOnAttach {
        chu.lifecycle.addObserver(theoDoi)
        it.doOnDetach {
            chu.lifecycle.removeObserver(theoDoi)
            dung()
        }
    }
}

/** Nền động dùng lại các shader, chỉ đổi vị trí để giảm việc cấp phát mỗi khung hình. */
private class NenBanner(private val goc: Float) : Drawable() {
    private val but = Paint(Paint.ANTI_ALIAS_FLAG)
    private val khung = RectF()
    private val maTran = Matrix()
    private var pha = 0f
    private val mauCam = vungSang(0xD5DF4A38.toInt())
    private val mauDao = vungSang(0xA9E67448.toInt())
    private val mauTim = vungSang(0xB36A295E.toInt())
    private val mauXanh = vungSang(0x6B3F5773.toInt())

    /** Cập nhật pha chuyển động và yêu cầu vẽ lại banner. */
    fun chuyen(giaTri: Float) {
        pha = giaTri
        invalidateSelf()
    }

    override fun onBoundsChange(kichThuoc: Rect) {
        khung.set(kichThuoc)
    }

    override fun draw(khungVe: Canvas) {
        if (khung.isEmpty) return
        but.shader = null
        but.color = 0xFF8A2042.toInt()
        khungVe.drawRoundRect(khung, goc, goc, but)
        val ngang = sin(pha)
        val doc = cos(pha)
        veMau(khungVe, mauCam, .76f + .2f * ngang, .2f + .26f * doc, .85f)
        veMau(khungVe, mauDao, .75f + .17f * doc, .94f + .12f * ngang, .65f)
        veMau(khungVe, mauTim, .18f + .14f * ngang, .7f + .18f * doc, .78f)
        veMau(khungVe, mauXanh, .22f + .31f * doc, 1.04f + .2f * ngang, .65f)
    }

    /** Tịnh tiến và đổi bán kính của một vùng sáng trong nền. */
    private fun veMau(khungVe: Canvas, shader: RadialGradient, x: Float, y: Float, doRong: Float) {
        val banKinh = khung.width() * doRong
        maTran.setScale(banKinh, banKinh)
        maTran.postTranslate(khung.left + khung.width() * x, khung.top + khung.height() * y)
        shader.setLocalMatrix(maTran)
        but.shader = shader
        khungVe.drawRoundRect(khung, goc, goc, but)
    }

    /** Tạo màu tròn mờ cho một vùng sáng của nền. */
    private fun vungSang(mau: Int) =
        RadialGradient(0f, 0f, 1f, mau, mau and 0x00FFFFFF, Shader.TileMode.CLAMP)

    override fun setAlpha(doTrongSuot: Int) { but.alpha = doTrongSuot }
    override fun setColorFilter(boLocMau: ColorFilter?) { but.colorFilter = boLocMau }

    @Deprecated("Nền sử dụng các lớp màu trong suốt")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
