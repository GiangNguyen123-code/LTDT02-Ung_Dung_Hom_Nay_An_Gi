package vn.homnayangi.app

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import vn.homnayangi.app.model.TuyChon
import java.util.Calendar

object NhacBuaAn {
    private const val KENH_NHAC = "meal_reminders"
    internal const val TAC_VU_NHAC = "vn.homnayangi.app.MEAL_REMINDER"
    private const val KHO_NHAC = "nhac_bua_an"
    private const val KHOA_NHAC_THONG_MINH = "nhac_thong_minh"
    private const val KHOA_NHAC_BUA_TRUA = "nhac_bua_trua"

    /** Tạo kênh thông báo nhắc giờ ăn. */
    fun taoKenh(nguCanh: Context) {
        val quanLy = nguCanh.getSystemService(NotificationManager::class.java)
        quanLy.createNotificationChannel(
            NotificationChannel(KENH_NHAC, "Nhắc giờ ăn", NotificationManager.IMPORTANCE_DEFAULT)
        )
    }

    /** Lưu tùy chọn nhắc gọn nhẹ và đặt lịch nhắc theo quyền thông báo. */
    fun henGio(nguCanh: Context, caiDat: TuyChon) {
        boLuuNhac(nguCanh).edit()
            .putBoolean(KHOA_NHAC_THONG_MINH, caiDat.nhacThongMinh)
            .putBoolean(KHOA_NHAC_BUA_TRUA, caiDat.nhacBuaTrua)
            .apply()
        datLich(nguCanh, caiDat.nhacThongMinh, caiDat.nhacBuaTrua)
    }

    /** Khôi phục lịch nhắc từ tùy chọn đã lưu mà không cần đọc toàn bộ dữ liệu ứng dụng. */
    fun henGioTuLuu(nguCanh: Context) {
        val boLuu = boLuuNhac(nguCanh)
        datLich(
            nguCanh,
            boLuu.getBoolean(KHOA_NHAC_THONG_MINH, false),
            boLuu.getBoolean(KHOA_NHAC_BUA_TRUA, false)
        )
    }

    /** Đặt lại lịch khi giờ hệ thống đổi hoặc gửi thông báo khi đến bữa. */
    @SuppressLint("MissingPermission")
    fun xuLyNhac(nguCanh: Context, lenhMo: Intent) {
        val boLuu = boLuuNhac(nguCanh)
        val nhacThongMinh = boLuu.getBoolean(KHOA_NHAC_THONG_MINH, false)
        val nhacBuaTrua = boLuu.getBoolean(KHOA_NHAC_BUA_TRUA, false)
        when (lenhMo.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> {
                datLich(nguCanh, nhacThongMinh, nhacBuaTrua)
                return
            }
            TAC_VU_NHAC -> Unit
            else -> return
        }
        val gio = lenhMo.getIntExtra("hour", 11)
        val boThongBao = NotificationManagerCompat.from(nguCanh)
        if (!daBatNhac(nhacThongMinh, nhacBuaTrua, gio) || !boThongBao.areNotificationsEnabled()) return

        taoKenh(nguCanh)
        val dangMo = Intent(nguCanh, ManHinhChinh::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val dich = PendingIntent.getActivity(
            nguCanh, 101, dangMo, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val noiDung = if (gio == 11) "Tới giờ chọn món cho bữa trưa rồi." else "Bạn muốn ăn gì cho bữa tối?"
        val thongBao = NotificationCompat.Builder(nguCanh, KENH_NHAC)
            .setSmallIcon(R.drawable.ic_meal)
            .setContentTitle(nguCanh.getString(R.string.app_name))
            .setContentText(noiDung)
            .setContentIntent(dich)
            .setAutoCancel(true)
            .build()
        boThongBao.notify(gio, thongBao)
    }

    private fun datLich(nguCanh: Context, nhacThongMinh: Boolean, nhacBuaTrua: Boolean) {
        val quanLy = nguCanh.getSystemService(AlarmManager::class.java)
        val coTheThongBao = NotificationManagerCompat.from(nguCanh).areNotificationsEnabled()
        for (gio in listOf(11, 18)) {
            val lenhMo = Intent(nguCanh, BoNhanNhacBuaAn::class.java)
                .setAction(TAC_VU_NHAC)
                .putExtra("hour", gio)
            val lenhHenGio = PendingIntent.getBroadcast(
                nguCanh, gio, lenhMo, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            quanLy.cancel(lenhHenGio)
            if (!coTheThongBao || !daBatNhac(nhacThongMinh, nhacBuaTrua, gio)) continue
            val lucNay = System.currentTimeMillis()
            val gioGui = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, gio)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= lucNay) add(Calendar.DAY_OF_YEAR, 1)
            }
            quanLy.setInexactRepeating(AlarmManager.RTC_WAKEUP, gioGui.timeInMillis, AlarmManager.INTERVAL_DAY, lenhHenGio)
        }
    }

    private fun boLuuNhac(nguCanh: Context) =
        nguCanh.applicationContext.getSharedPreferences(KHO_NHAC, Context.MODE_PRIVATE)

    /** Kiểm tra có bật nhắc cho bữa tương ứng với giờ được truyền vào. */
    private fun daBatNhac(nhacThongMinh: Boolean, nhacBuaTrua: Boolean, gio: Int) =
        nhacThongMinh || (gio == 11 && nhacBuaTrua)
}

class BoNhanNhacBuaAn : BroadcastReceiver() {
    /** Kiểm tra action hợp lệ trước khi chuyển sự kiện hẹn giờ hoặc đổi giờ hệ thống đến phần nhắc bữa. */
    override fun onReceive(nguCanh: Context, lenhMo: Intent) {
        when (lenhMo.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            NhacBuaAn.TAC_VU_NHAC -> NhacBuaAn.xuLyNhac(nguCanh, lenhMo)
        }
    }
}
