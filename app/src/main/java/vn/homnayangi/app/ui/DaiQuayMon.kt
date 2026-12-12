package vn.homnayangi.app.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.util.AttributeSet
import android.view.View
import android.view.animation.PathInterpolator
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.homnayangi.app.ManHinhChinh
import vn.homnayangi.app.R
import vn.homnayangi.app.databinding.DialogGachaBinding
import vn.homnayangi.app.model.MonAn
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

/** Nạp ảnh thu nhỏ ngoài luồng UI, rồi chỉ vẽ các thẻ đang nằm trong cửa sổ quay. */
class DaiQuayMon(private val chu: ManHinhChinh) {
    fun mo(monTrung: MonAn, tapMon: List<MonAn>, xong: () -> Unit): AlertDialog {
        val dich = 14
        val cacMonKhac = tapMon.filter { it.id != monTrung.id }.ifEmpty { listOf(monTrung) }
        val cacMon = List(dich + 5) { if (it == dich) monTrung else cacMonKhac.random() }
        val khung = DialogGachaBinding.inflate(chu.layoutInflater)
        val hop = MaterialAlertDialogBuilder(chu).setTitle(R.string.dang_quay_mon)
            .setView(khung.root).setPositiveButton(R.string.bo_qua_hieu_ung, null).create()
        var chuyenDong: ValueAnimator? = null
        var nhanMon: ValueAnimator? = null
        var taiAnh: Job? = null
        var daDong = false
        val ketThuc = Runnable {
            if (!daDong && hop.isShowing) {
                daDong = true
                hop.dismiss()
                xong()
            }
        }
        hop.setOnDismissListener {
            daDong = true
            khung.cuaSoQuay.removeCallbacks(ketThuc)
            chuyenDong?.cancel()
            nhanMon?.cancel()
            taiAnh?.cancel()
            khung.cuaSoQuay.donDep()
        }
        hop.show()
        hop.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { ketThuc.run() }
        if (!ValueAnimator.areAnimatorsEnabled()) {
            khung.cuaSoQuay.post(ketThuc)
            return hop
        }
        taiAnh = chu.lifecycleScope.launch {
            val anhTheoMa = withContext(Dispatchers.IO) {
                cacMon.distinctBy { it.id }.associate { mon -> mon.id to layAnhNho(mon) }
            }
            if (daDong || !hop.isShowing) return@launch
            khung.dangChuanBi.isVisible = false
            khung.moTaQuay.setText(R.string.dang_chon_mon)
            khung.cuaSoQuay.chuanBi(cacMon, anhTheoMa)
            khung.cuaSoQuay.doOnLayout {
                if (daDong || !hop.isShowing) return@doOnLayout
                // Vị trí dạng float giữ chuyển động dưới một pixel, tránh giật khi giảm tốc.
                chuyenDong = ValueAnimator.ofFloat(0f, dich.toFloat()).apply {
                    duration = 3_400L
                    interpolator = PathInterpolator(.18f, 0f, .16f, 1f)
                    addUpdateListener { khung.cuaSoQuay.datViTri(it.animatedValue as Float) }
                    addListener(object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(hieuUng: Animator) {
                            if (daDong) return
                            khung.cuaSoQuay.datViTri(dich.toFloat())
                            khung.cuaSoQuay.chonThe(dich)
                            khung.moTaQuay.text = monTrung.ten
                            khung.cuaSoQuay.announceForAccessibility(monTrung.ten)
                            nhanMon = ValueAnimator.ofFloat(0f, 1f, 0f).apply {
                                duration = 360L
                                addUpdateListener { khung.cuaSoQuay.noiBat(it.animatedValue as Float) }
                                start()
                            }
                            khung.cuaSoQuay.postDelayed(ketThuc, 520L)
                        }
                    })
                    start()
                }
            }
        }
        return hop
    }

    /** Ảnh chỉ cần kích thước tương ứng thẻ; không giải mã ảnh lớn lặp lại theo từng thẻ. */
    private fun layAnhNho(mon: MonAn): Bitmap? = runCatching {
        mon.anh?.let { chu.anhMon.docAnh(it, false) } ?: run {
            val maAnh = AnhMinhHoaMon.layNguonAnh(mon.id).firstOrNull() ?: return@runCatching null
            val mucTieu = chu.resources.getDimensionPixelSize(R.dimen.rong_the_quay)
            val tuyChon = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(chu.resources, maAnh, tuyChon)
            tuyChon.inSampleSize = 1
            while (tuyChon.outWidth / tuyChon.inSampleSize > mucTieu * 2 &&
                tuyChon.outHeight / tuyChon.inSampleSize > mucTieu * 2) tuyChon.inSampleSize *= 2
            tuyChon.inJustDecodeBounds = false
            BitmapFactory.decodeResource(chu.resources, maAnh, tuyChon)
        }
    }.getOrNull()
}

/** Một Canvas nhẹ thay cho dải dài nhiều ImageView. Không cấp phát ảnh/layout trong onDraw. */
class DaiQuay(nguCanh: Context, thuocTinh: AttributeSet?) : View(nguCanh, thuocTinh) {
    private val matDo = resources.displayMetrics.density
    private val rongThe = resources.getDimension(R.dimen.rong_the_quay)
    private val khoangThe = resources.getDimension(R.dimen.khoang_the_quay)
    private val caoThe = 132 * matDo
    private val nen = Paint(Paint.ANTI_ALIAS_FLAG)
    private val vien = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val netAnh = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val netChu = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(nguCanh, R.color.ink)
        textSize = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, 14f, resources.displayMetrics)
        typeface = ResourcesCompat.getFont(nguCanh, R.font.work_sans_bold)
    }
    private val maTranAnh = Matrix()
    private val khungAnh = RectF()
    private val mauNen = ContextCompat.getColor(nguCanh, R.color.surface)
    private val mauTrung = ContextCompat.getColor(nguCanh, R.color.rose)
    private val mauVien = ContextCompat.getColor(nguCanh, R.color.line)
    private val mauChon = ContextCompat.getColor(nguCanh, R.color.accent)
    private var viTri = 0f
    private var theChon = -1
    private var doNoiBat = 0f
    private var cacThe: List<TheVe> = emptyList()
    private data class TheVe(val ten: StaticLayout, val anh: Bitmap?, val mauAnh: BitmapShader?)

    fun chuanBi(cacMon: List<MonAn>, anhTheoMa: Map<String, Bitmap?>) {
        val rongChu = (rongThe - 12 * matDo).toInt().coerceAtLeast(1)
        cacThe = cacMon.map { mon ->
            val anh = anhTheoMa[mon.id]
            val chu = StaticLayout.Builder.obtain(mon.ten, 0, mon.ten.length, netChu, rongChu)
                .setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(false)
                .setMaxLines(2).setEllipsize(TextUtils.TruncateAt.END).build()
            TheVe(chu, anh, anh?.let { BitmapShader(it, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) })
        }
        invalidate()
    }
    fun datViTri(giaTri: Float) { viTri = giaTri; postInvalidateOnAnimation() }
    fun chonThe(thuTu: Int) { theChon = thuTu; invalidate() }
    fun noiBat(giaTri: Float) { doNoiBat = giaTri; postInvalidateOnAnimation() }
    fun donDep() { cacThe = emptyList(); netAnh.shader = null }

    override fun onDraw(khungVe: Canvas) {
        super.onDraw(khungVe)
        val buoc = rongThe + khoangThe
        val soBen = ceil(width / (2 * buoc)).toInt() + 1
        val batDau = (floor(viTri).toInt() - soBen).coerceAtLeast(0)
        val ketThuc = (ceil(viTri).toInt() + soBen).coerceAtMost(cacThe.lastIndex)
        for (thuTu in batDau..ketThuc) {
            val the = cacThe[thuTu]
            val ganTam = (1 - abs(thuTu - viTri)).coerceIn(0f, 1f)
            val tiLe = .91f + .09f * ganTam + if (thuTu == theChon) .04f * doNoiBat else 0f
            val trai = width / 2f - rongThe / 2 + (thuTu - viTri) * buoc
            val tren = (height - caoThe) / 2
            khungVe.save()
            khungVe.translate(trai, tren)
            khungVe.scale(tiLe, tiLe, rongThe / 2, caoThe / 2)
            nen.color = if (thuTu == theChon) mauTrung else mauNen
            khungVe.drawRoundRect(0f, 0f, rongThe, caoThe, 14 * matDo, 14 * matDo, nen)
            vien.color = if (thuTu == theChon) mauChon else mauVien
            vien.strokeWidth = (if (thuTu == theChon) 2f else 1f) * matDo
            khungVe.drawRoundRect(matDo, matDo, rongThe - matDo, caoThe - matDo, 14 * matDo, 14 * matDo, vien)
            khungAnh.set(6 * matDo, 6 * matDo, rongThe - 6 * matDo, 78 * matDo)
            val anh = the.anh
            if (anh != null && the.mauAnh != null) {
                val tiLeAnh = max(khungAnh.width() / anh.width, khungAnh.height() / anh.height)
                maTranAnh.setScale(tiLeAnh, tiLeAnh)
                maTranAnh.postTranslate(khungAnh.left + (khungAnh.width() - anh.width * tiLeAnh) / 2,
                    khungAnh.top + (khungAnh.height() - anh.height * tiLeAnh) / 2)
                the.mauAnh.setLocalMatrix(maTranAnh)
                netAnh.shader = the.mauAnh
                netAnh.alpha = (195 + 60 * ganTam).toInt()
                khungVe.drawRoundRect(khungAnh, 10 * matDo, 10 * matDo, netAnh)
            } else {
                nen.color = mauTrung
                khungVe.drawRoundRect(khungAnh, 10 * matDo, 10 * matDo, nen)
            }
            netChu.alpha = (185 + 70 * ganTam).toInt()
            khungVe.translate(6 * matDo, 85 * matDo)
            the.ten.draw(khungVe)
            khungVe.restore()
        }
    }
}
