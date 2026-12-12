package vn.homnayangi.app.ui

import android.content.ComponentCallbacks
import android.content.res.Configuration
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import androidx.core.view.doOnDetach
import androidx.core.view.isVisible
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MarkerOptions
import vn.homnayangi.app.BuildConfig
import vn.homnayangi.app.ManHinhChinh
import vn.homnayangi.app.R
import vn.homnayangi.app.databinding.ContentQuanGanDayBinding
import vn.homnayangi.app.model.MonAn
import vn.homnayangi.app.model.QuanGan

class TrangTimQuan(private val chu: ManHinhChinh) {
    /** Mở màn hình tìm theo tên món hoặc tên quán và gắn bản đồ khi có cấu hình. */
    fun mo(mon: MonAn) {
        val trang = chu.trang(chu.getString(R.string.tim_quan_gan_day), mon.ten)
        val khung = ContentQuanGanDayBinding.inflate(chu.layoutInflater, trang.body, false)
        khung.banDo.clipToOutline = true
        khung.tuKhoaQuan.setText(mon.ten)
        /** Đọc từ khóa đang nhập; để trống để xem các quán gần nhất. */
        fun tuKhoa() = khung.tuKhoaQuan.text.toString().trim()
        val coBanDo = BuildConfig.HAS_MAPS_KEY &&
            GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(chu) == ConnectionResult.SUCCESS
        val banDo = if (coBanDo) BanDoNho(chu, khung.banDo) else null
        BangQuanGan(chu, khung.goiYQuan).gan(::tuKhoa, tuDong = true, capNhatBanDo = banDo?.let { it::hien })
        trang.body.addView(khung.root)
        khung.tuKhoaQuan.setOnEditorActionListener { _, hanhDong, _ ->
            if (hanhDong != EditorInfo.IME_ACTION_SEARCH) false
            else {
                if (khung.goiYQuan.timQuan.isEnabled) khung.goiYQuan.timQuan.performClick()
                true
            }
        }
    }
}

private class BanDoNho(private val chu: ManHinhChinh, private val khung: FrameLayout) {
    private var khungBanDo: MapView? = null
    private var banDo: GoogleMap? = null
    private var tam: LatLng? = null
    private var quan: List<QuanGan> = emptyList()

    /** Tạo bản đồ Lite theo nhu cầu, đồng bộ đủ vòng đời Android và cập nhật ghim khi tìm lại. */
    fun hien(viTri: LatLng, cacQuan: List<QuanGan>) {
        tam = viTri
        quan = cacQuan
        if (khungBanDo != null) {
            veGhim()
            return
        }
        val khungHien = MapView(chu, GoogleMapOptions().liteMode(true))
        khungBanDo = khungHien
        khung.addView(khungHien, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        khung.isVisible = true

        var daBatDau = false
        var dangHoatDong = false
        var daHuy = false

        fun batDau() {
            if (!daHuy && !daBatDau) {
                khungHien.onStart()
                daBatDau = true
            }
        }
        fun tiepTuc() {
            batDau()
            if (!daHuy && !dangHoatDong) {
                khungHien.onResume()
                dangHoatDong = true
            }
        }
        fun tamDung() {
            if (!daHuy && dangHoatDong) {
                khungHien.onPause()
                dangHoatDong = false
            }
        }
        fun dungLai() {
            tamDung()
            if (!daHuy && daBatDau) {
                khungHien.onStop()
                daBatDau = false
            }
        }

        val theoDoiVongDoi = object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = batDau()
            override fun onResume(owner: LifecycleOwner) = tiepTuc()
            override fun onPause(owner: LifecycleOwner) = tamDung()
            override fun onStop(owner: LifecycleOwner) = dungLai()
            override fun onDestroy(owner: LifecycleOwner) {
                if (!daHuy) {
                    dungLai()
                    khungHien.onDestroy()
                    daHuy = true
                }
            }
        }
        val theoDoiBoNho = object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) = Unit
            @Deprecated("Deprecated in Java")
            override fun onLowMemory() {
                if (!daHuy) khungHien.onLowMemory()
            }
        }

        khungHien.onCreate(null)
        val trangThai = chu.lifecycle.currentState
        if (trangThai.isAtLeast(Lifecycle.State.STARTED)) batDau()
        if (trangThai.isAtLeast(Lifecycle.State.RESUMED)) tiepTuc()
        chu.lifecycle.addObserver(theoDoiVongDoi)
        chu.applicationContext.registerComponentCallbacks(theoDoiBoNho)

        khung.doOnDetach {
            chu.lifecycle.removeObserver(theoDoiVongDoi)
            chu.applicationContext.unregisterComponentCallbacks(theoDoiBoNho)
            if (!daHuy) {
                dungLai()
                khungHien.onDestroy()
                daHuy = true
            }
            khungBanDo = null
            banDo = null
        }
        khungHien.getMapAsync {
            if (daHuy || !khung.isAttachedToWindow) return@getMapAsync
            banDo = it
            veGhim()
        }
    }

    /** Đặt ghim của người dùng và các quán rồi thu phóng đủ để nhìn thấy. */
    private fun veGhim() {
        val banDo = banDo ?: return
        val viTri = tam ?: return
        banDo.clear()
        banDo.addMarker(
            MarkerOptions().position(viTri).title("Vị trí của bạn")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
        )
        quan.forEach { banDo.addMarker(MarkerOptions().position(it.viTri).title(it.ten)) }
        if (quan.isEmpty() || quan.all { it.met < 50f }) {
            banDo.moveCamera(CameraUpdateFactory.newLatLngZoom(viTri, 15f))
        } else {
            val vung = LatLngBounds.builder().include(viTri).apply { quan.forEach { include(it.viTri) } }.build()
            banDo.moveCamera(
                CameraUpdateFactory.newLatLngBounds(
                    vung,
                    khung.width.coerceAtLeast(chu.giaoDien.doiDpSangPx(200)),
                    chu.giaoDien.doiDpSangPx(228),
                    chu.giaoDien.doiDpSangPx(34)
                )
            )
        }
    }
}
