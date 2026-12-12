package vn.homnayangi.app.repository

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import vn.homnayangi.app.model.*
import vn.homnayangi.app.network.NguonDuBao
import vn.homnayangi.app.network.NguonQuanAI
import vn.homnayangi.app.network.NguonQuanGan
import vn.homnayangi.app.network.NguonQuanMo
import java.io.IOException
import java.util.Calendar
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class KetQuaTimQuan(val cacQuan: List<QuanGan>, val ghiChu: String? = null)

class KhoDiaDiem(nguCanh: Context) {
    private val nguCanhUngDung = nguCanh.applicationContext
    private val khoaTai = Mutex()
    private var boNhoQuan: List<DiaDiemQuan>? = null
    private var tamDaTai: LatLng? = null
    private var lucDaTai = 0L
    private val quanDaNang by lazy {
        nguCanhUngDung.assets.open("quan_da_nang_osm.json").bufferedReader(Charsets.UTF_8).use {
            NguonQuanMo.docJson(it.readText())
        }
    }

    suspend fun taiDuBao(viDo: Double, kinhDo: Double) = withContext(Dispatchers.IO) { NguonDuBao.tai(viDo, kinhDo) }

    suspend fun timQuan(tuKhoa: String, tam: LatLng): KetQuaTimQuan {
        // 1. Ưu tiên gọi Google Places nếu có cấu hình khóa
        if (NguonQuanGan.daCauHinh) {
            try {
                val tuGoogle = withTimeoutOrNull(8_000L) {
                    timQuanGoogle(tuKhoa.ifBlank { "nhà hàng" }, tam)
                }
                if (!tuGoogle.isNullOrEmpty()) return KetQuaTimQuan(tuGoogle)
            } catch (loi: CancellationException) {
                throw loi
            } catch (_: Exception) {
                /* Chuyển sang nguồn tiếp theo nếu Google Places chưa sẵn sàng. */
            }
        }

        // 2. Gọi Gemini AI kèm tên khu vực thực tế và lọc nghiêm ngặt trong bán kính 5 km
        try {
            val khuVucHienTai = layTenKhuVuc(tam)
            val tuAI = withTimeoutOrNull(15_000L) {
                withContext(Dispatchers.IO) {
                    NguonQuanAI.timQuanTheoMon(
                        tenMon = tuKhoa.ifBlank { "quán ăn ngon" },
                        viDo = tam.latitude,
                        kinhDo = tam.longitude,
                        khuVuc = khuVucHienTai
                    )
                }
            }
            if (!tuAI.isNullOrEmpty()) {
                val cacQuanAI = tuAI.mapIndexedNotNull { thuTu, muc ->
                    val coToaDo = muc.viDo.isFinite() && muc.kinhDo.isFinite() &&
                        muc.viDo in -90.0..90.0 && muc.kinhDo in -180.0..180.0 &&
                        (muc.viDo != 0.0 || muc.kinhDo != 0.0)
                    val met = if (coToaDo) {
                        BoLocQuanGan.khoangCachMet(tam.latitude, tam.longitude, muc.viDo, muc.kinhDo)
                    } else 0.0
                    if (coToaDo && met > BoLocQuanGan.BAN_KINH_MET) return@mapIndexedNotNull null
                    QuanGan(
                        id = "ai_$thuTu",
                        ten = muc.tenQuan,
                        diaChi = muc.diaChi.ifBlank { null },
                        viTri = if (coToaDo) LatLng(muc.viDo, muc.kinhDo) else tam,
                        met = met.toFloat(),
                        gioMo = dinhDangGioMoCua(muc.gioMoCua, muc.dangMoCua),
                        sao = null,
                        ghiNguon = emptyList(),
                        nguon = NguonQuan.AI
                    )
                }.sortedBy { if (it.met > 0f) it.met else Float.MAX_VALUE }.take(3)

                if (cacQuanAI.isNotEmpty()) {
                    val nhanKhuVuc = if (khuVucHienTai.isNotBlank()) " ($khuVucHienTai)" else ""
                    return KetQuaTimQuan(
                        cacQuan = cacQuanAI,
                        ghiChu = "Gợi ý tham khảo bởi Gemini AI$nhanKhuVuc trong 5 km · Nhấn vào quán để mở Google Maps hoặc GrabFood."
                    )
                }
            }
        } catch (loi: CancellationException) {
            throw loi
        } catch (_: Exception) {
            /* Chuyển sang nguồn OpenStreetMap nếu AI lỗi hoặc không trả kết quả hợp lệ. */
        }

        // 3. Dự phòng: OpenStreetMap trực tuyến và dữ liệu đã tải cho trung tâm Đà Nẵng (chỉ trong 5 km)
        val (ketQua, dungDuLieuDaTai) = withContext(Dispatchers.IO) {
            val daLuu = BoLocQuanGan.loc(quanDaNang, tam.latitude, tam.longitude, tuKhoa)
            val ketQuaTrucTuyen = try {
                val choToiDa = if (daLuu.cacQuan.isEmpty()) 30_000L else 9_000L
                withTimeoutOrNull(choToiDa) {
                    khoaTai.withLock {
                        val tamCu = tamDaTai
                        val duocDungLai = boNhoQuan != null && tamCu != null &&
                            android.os.SystemClock.elapsedRealtime() - lucDaTai < 5 * 60_000 &&
                            BoLocQuanGan.khoangCachMet(tam.latitude, tam.longitude, tamCu.latitude, tamCu.longitude) < 50
                        val tatCa = if (duocDungLai) boNhoQuan.orEmpty() else {
                            NguonQuanMo.tai(tam.latitude, tam.longitude, choToiDa).also {
                                if (it.isNotEmpty()) {
                                    boNhoQuan = it
                                    tamDaTai = tam
                                    lucDaTai = android.os.SystemClock.elapsedRealtime()
                                }
                            }
                        }
                        BoLocQuanGan.loc(tatCa, tam.latitude, tam.longitude, tuKhoa)
                    }
                }
            } catch (loi: IOException) {
                if (daLuu.cacQuan.isEmpty()) throw loi
                null
            }
            when {
                ketQuaTrucTuyen != null && ketQuaTrucTuyen.cacQuan.isNotEmpty() -> ketQuaTrucTuyen to false
                daLuu.cacQuan.isNotEmpty() -> daLuu to true
                ketQuaTrucTuyen != null -> ketQuaTrucTuyen to false
                else -> throw IOException("Nguồn quán phản hồi quá chậm.")
            }
        }

        val cacQuan = ketQua.cacQuan.map { muc ->
            val quan = muc.quan
            QuanGan(
                quan.id, quan.ten, quan.diaChi, LatLng(quan.viDo, quan.kinhDo), muc.met.toFloat(),
                dinhDangGioMoCua(quan.gioMo), null, emptyList(), NguonQuan.OPENSTREETMAP
            )
        }

        val ghiChu = buildList {
            if (dungDuLieuDaTai) {
                add("Dữ liệu OpenStreetMap tại Đà Nẵng đã tải ngày 20/11/2026.")
            }
            if (tuKhoa.isNotBlank() && !ketQua.khopTuKhoa && cacQuan.isNotEmpty()) {
                add("Chưa xác nhận quán có món này. Bạn có thể xem các quán gợi ý gần đây bên dưới.")
            }
        }.joinToString("\n").ifBlank { null }

        return KetQuaTimQuan(cacQuan, ghiChu)
    }

    /** Đổi tọa độ GPS thành tên Phường/Quận/Tỉnh; không gán cứng một thành phố khi không có kết quả. */
    private suspend fun layTenKhuVuc(tam: LatLng): String {
        if (!Geocoder.isPresent()) return ""
        return try {
            val diaChi = withTimeoutOrNull(3_000L) {
                val geocoder = Geocoder(nguCanhUngDung, tiengViet)
                if (Build.VERSION.SDK_INT >= 33) {
                    suspendCancellableCoroutine<Address?> { cho ->
                        geocoder.getFromLocation(tam.latitude, tam.longitude, 1) { ds ->
                            if (cho.isActive) cho.resume(ds.firstOrNull())
                        }
                    }
                } else {
                    withContext(Dispatchers.IO) {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(tam.latitude, tam.longitude, 1)?.firstOrNull()
                    }
                }
            } ?: return ""
            val phuong = diaChi.subLocality?.takeIf { it.isNotBlank() }
            val quan = diaChi.subAdminArea?.takeIf { it.isNotBlank() }
            val thanhPho = diaChi.adminArea?.takeIf { it.isNotBlank() }
            listOfNotNull(phuong, quan, thanhPho).joinToString(", ")
        } catch (loi: CancellationException) {
            throw loi
        } catch (_: Exception) {
            ""
        }
    }

    /** So sánh giờ hiện tại với khung giờ quán để hiển thị rõ Đang mở cửa / Đã đóng cửa. */
    private fun dinhDangGioMoCua(gioMoGoc: String?, macDinhDangMo: Boolean? = null): String {
        val chuoi = gioMoGoc?.trim().orEmpty()
        if (chuoi.isEmpty()) {
            return when (macDinhDangMo) {
                true -> "Đang mở cửa"
                false -> "Đã đóng cửa"
                null -> "Chưa rõ giờ mở cửa"
            }
        }
        if (chuoi.contains("24/7")) return "Đang mở cửa · Mở cả ngày (24/7)"

        val match = Regex("""(\d{1,2}):(\d{2})\s*[-–]\s*(\d{1,2}):(\d{2})""").find(chuoi)
        if (match != null) {
            val gioMo = match.groupValues[1].toInt()
            val phutMo = match.groupValues[2].toInt()
            val gioDong = match.groupValues[3].toInt()
            val phutDong = match.groupValues[4].toInt()

            val hienTai = Calendar.getInstance()
            val phutHienTai = hienTai.get(Calendar.HOUR_OF_DAY) * 60 + hienTai.get(Calendar.MINUTE)
            val batDau = gioMo * 60 + phutMo
            val ketThuc = gioDong * 60 + phutDong

            val dangMo = if (ketThuc >= batDau) {
                phutHienTai in batDau..ketThuc
            } else {
                phutHienTai >= batDau || phutHienTai <= ketThuc
            }

            val trangThai = if (dangMo) "Đang mở cửa" else "Đã đóng cửa"
            val strMo = String.format(Locale.ROOT, "%02d:%02d", gioMo, phutMo)
            val strDong = String.format(Locale.ROOT, "%02d:%02d", gioDong, phutDong)
            return "$trangThai · Mở: $strMo – Đóng: $strDong"
        }

        val tienTo = when (macDinhDangMo) {
            true -> "Đang mở cửa · "
            false -> "Đã đóng cửa · "
            null -> "Giờ mở cửa: "
        }
        return "$tienTo$chuoi"
    }

    private suspend fun timQuanGoogle(tuKhoa: String, tam: LatLng): List<QuanGan> = suspendCancellableCoroutine { cho ->
        val lenhHuy = CancellationTokenSource()
        cho.invokeOnCancellation { lenhHuy.cancel() }
        NguonQuanGan.tim(nguCanhUngDung, tuKhoa, tam, lenhHuy) { ketQua ->
            if (cho.isActive) ketQua.fold({ cho.resume(it) }, { cho.resumeWithException(it) })
        }
    }
}
