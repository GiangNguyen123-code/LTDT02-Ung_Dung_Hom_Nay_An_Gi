package vn.homnayangi.app.ui

import vn.homnayangi.app.ManHinhChinh

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.Handler
import android.os.Looper
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat

/** Lấy một vị trí hiện tại để gợi ý quán gần và cập nhật dự báo thời tiết. */
class ViTriThietBi(private val manHinh: ManHinhChinh) {
    private var choBatViTri: ((Result<Location>) -> Unit)? = null
    private var choKetQuaQuyen: ((Boolean) -> Unit)? = null
    private var cacLenhHuy: List<CancellationSignal> = emptyList()
    private val boHenGio = Handler(Looper.getMainLooper())
    private var hetGio: Runnable? = null
    private val boNhoQuyen by lazy { manHinh.getSharedPreferences("quyen_vi_tri", 0) }
    private val cacQuyen = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    private val moCaiDat = manHinh.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val traKetQua = choKetQuaQuyen
        choKetQuaQuyen = null
        traKetQua?.invoke(coQuyen())
    }
    private val moCaiDatViTri = manHinh.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val traKetQua = choBatViTri
        choBatViTri = null
        if (traKetQua != null) layViTriMotLan(traKetQua, hoiBatViTri = false)
    }
    private val boXinQuyen = manHinh.registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val traKetQua = choKetQuaQuyen
        choKetQuaQuyen = null
        traKetQua?.invoke(coQuyen())
    }

    /** Chấp nhận cả vị trí gần đúng và vị trí chính xác. */
    fun coQuyen() = cacQuyen.any(::daCapQuyen)

    /** Chỉ xin quyền khi sử dụng tính năng. Trường hợp chặn vĩnh viễn có đường tới Cài đặt. */
    fun yeuCauQuyenViTri(mucDich: String, traKetQua: (Boolean) -> Unit) {
        if (coQuyen()) { traKetQua(true); return }
        if (choKetQuaQuyen != null) { traKetQua(false); return }
        choKetQuaQuyen = traKetQua
        val daHoi = boNhoQuyen.getBoolean("da_hoi", false)
        val canGiaiThich = cacQuyen.any { manHinh.shouldShowRequestPermissionRationale(it) }
        fun xinQuyen() {
            boNhoQuyen.edit().putBoolean("da_hoi", true).apply()
            boXinQuyen.launch(cacQuyen)
        }
        if (!daHoi) { xinQuyen(); return }
        MaterialAlertDialogBuilder(manHinh)
            .setTitle("Cấp quyền vị trí")
            .setMessage("Ứng dụng cần vị trí để " + mucDich + ". Bạn có thể cho phép vị trí gần đúng.")
            .setPositiveButton(if (canGiaiThich) "Tiếp tục" else "Mở Cài đặt") { _, _ ->
                if (canGiaiThich) xinQuyen()
                else moCaiDat.launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + manHinh.packageName)))
            }
            .setNegativeButton("Để sau") { _, _ -> ketThucQuyen(false) }
            .setOnCancelListener { ketThucQuyen(false) }.show()
    }
    private fun ketThucQuyen(duocCap: Boolean) {
        val traKetQua = choKetQuaQuyen
        choKetQuaQuyen = null
        traKetQua?.invoke(duocCap)
    }
    fun layViTri(traKetQua: (Result<Location>) -> Unit) {
        yeuCauQuyenViTri("tìm quán gần bạn và xem thời tiết địa phương") { duocCap ->
            if (duocCap) layViTriMotLan(traKetQua)
            else traKetQua(Result.failure(IllegalStateException("Chưa có quyền vị trí. Nhấn Cấp quyền vị trí để thử lại.")))
        }
    }

    /** Hủy các yêu cầu vị trí đang chờ khi màn hình đóng. */
    fun dong() {
        choKetQuaQuyen = null
        choBatViTri = null
        huyLayViTri()
    }

    /** Dùng vị trí mới lấy gần đây hoặc hỏi các nguồn vị trí đang bật. */
    @SuppressLint("MissingPermission")
    private fun layViTriMotLan(traKetQua: (Result<Location>) -> Unit, hoiBatViTri: Boolean = true) {
        huyLayViTri()
        val quanLy = manHinh.getSystemService(LocationManager::class.java)
        val coQuyenChinhXac = daCapQuyen(Manifest.permission.ACCESS_FINE_LOCATION)
        val nguonViTri = if (coQuyenChinhXac) listOf("fused", LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
        else listOf("fused", LocationManager.NETWORK_PROVIDER)

        val nguonDangBat = nguonViTri.filter { runCatching { quanLy.isProviderEnabled(it) }.getOrDefault(false) }
        val luongChinh = ContextCompat.getMainExecutor(manHinh)
        val moiNhat = nguonDangBat.mapNotNull {
            runCatching { quanLy.getLastKnownLocation(it) }.getOrNull()
        }.filter { it.hasAccuracy() && it.accuracy <= (if (coQuyenChinhXac) 1_000f else 10_000f) && soMiliGiayDaQua(it) <= 45_000 }
            .minByOrNull { it.accuracy }
        if (moiNhat != null) {
            traKetQua(Result.success(moiNhat))
            return
        }
        if (nguonDangBat.isEmpty()) {
            val loi = Result.failure<Location>(IllegalStateException("Hãy bật Vị trí và thử lại."))
            if (!hoiBatViTri || LocationManagerCompat.isLocationEnabled(quanLy)) {
                val thongBao = if (LocationManagerCompat.isLocationEnabled(quanLy) && !coQuyenChinhXac)
                    "Thiết bị chưa lấy được vị trí gần đúng. Hãy cho phép vị trí chính xác và thử lại."
                else "Hãy bật Vị trí và thử lại."
                traKetQua(Result.failure(IllegalStateException(thongBao)))
                return
            }
            MaterialAlertDialogBuilder(manHinh).setTitle("Bật vị trí trên thiết bị")
                .setMessage("Hãy bật Vị trí để tìm quán gần đây và cập nhật thời tiết.")
                .setPositiveButton("Bật vị trí") { _, _ ->
                    choBatViTri = traKetQua
                    moCaiDatViTri.launch(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                }
                .setNegativeButton("Để sau") { _, _ -> traKetQua(loi) }
                .setOnCancelListener { traKetQua(loi) }
                .show()
            return
        }

        val dotYeuCau = nguonDangBat.map { CancellationSignal() }
        cacLenhHuy = dotYeuCau
        var soDangCho = dotYeuCau.size
        /** Trả vị trí hợp lệ đầu tiên hoặc báo lỗi sau khi mọi nguồn đã phản hồi. */
        fun nhanViTri(viTri: Location?) {
            if (cacLenhHuy !== dotYeuCau) return
            soDangCho--
            if (viTri == null && soDangCho > 0) return
            huyLayViTri()
            if (viTri != null) traKetQua(Result.success(viTri))
            else traKetQua(Result.failure(IllegalStateException("Thiết bị chưa lấy được vị trí. Hãy thử lại.")))
        }
        hetGio = Runnable {
            if (cacLenhHuy === dotYeuCau) {
                huyLayViTri()
                traKetQua(Result.failure(IllegalStateException("Chưa xác định được vị trí. Hãy kiểm tra GPS rồi thử lại.")))
            }
        }.also { boHenGio.postDelayed(it, 20_000L) }
        nguonDangBat.zip(dotYeuCau).forEach { (nguon, lenhHuy) ->
            if (!lenhHuy.isCanceled) {
                try {
                    LocationManagerCompat.getCurrentLocation(quanLy, nguon, lenhHuy, luongChinh, ::nhanViTri)
                } catch (_: SecurityException) {
                    nhanViTri(null)
                } catch (_: IllegalArgumentException) {
                    nhanViTri(null)
                }
            }
        }
    }

    /** Gửi lệnh hủy tới các nguồn vị trí của đợt tìm hiện tại. */
    private fun huyLayViTri() {
        hetGio?.let { boHenGio.removeCallbacks(it) }
        hetGio = null
        val dangDung = cacLenhHuy
        cacLenhHuy = emptyList()
        dangDung.forEach { it.cancel() }
    }

    /** Tính thời gian đã qua kể từ khi thiết bị ghi nhận vị trí. */
    private fun soMiliGiayDaQua(viTri: Location): Long =
        (android.os.SystemClock.elapsedRealtimeNanos() - viTri.elapsedRealtimeNanos) / 1_000_000

    /** Kiểm tra thiết bị đã cấp quyền vị trí được truyền vào. */
    private fun daCapQuyen(quyen: String) = ContextCompat.checkSelfPermission(manHinh, quyen) ==
        PackageManager.PERMISSION_GRANTED
}
