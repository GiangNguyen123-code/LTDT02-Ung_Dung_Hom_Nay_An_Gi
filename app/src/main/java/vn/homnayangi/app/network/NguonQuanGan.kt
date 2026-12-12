package vn.homnayangi.app.network

import android.content.Context
import android.location.Location
import android.net.Uri
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.model.RectangularBounds
import com.google.android.libraries.places.api.model.TimeOfWeek
import com.google.android.libraries.places.api.net.SearchByTextRequest
import vn.homnayangi.app.BuildConfig
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import kotlin.math.cos

import vn.homnayangi.app.model.*

/** Tìm quán trên Places API (New) dùng chung cho Kết quả và Tìm quán. */
internal object NguonQuanGan {
    private const val BAN_KINH_MET = 5_000f
    private const val PHUT_MOI_NGAY = 24 * 60

    val daCauHinh get() = BuildConfig.PLACES_API_KEY.isNotBlank()

    /** Hỏi Google các nhà hàng phù hợp, rồi lọc theo khoảng cách thực từ vị trí lấy được. */
    fun tim(nguCanh: Context, tuKhoa: String, tam: LatLng, huy: CancellationTokenSource,
        traVe: (Result<List<QuanGan>>) -> Unit) {
        val gui = runCatching {
            if (!Places.isInitialized()) {
                Places.initializeWithNewPlacesApiEnabled(nguCanh.applicationContext, BuildConfig.PLACES_API_KEY, tiengViet)
            }
            val truong = listOf(
                Place.Field.ID, Place.Field.DISPLAY_NAME, Place.Field.FORMATTED_ADDRESS,
                Place.Field.LOCATION, Place.Field.CURRENT_OPENING_HOURS, Place.Field.UTC_OFFSET,
                Place.Field.RATING
            )
            val yeuCau = SearchByTextRequest.builder("Quán ăn " + tuKhoa, truong)
                .setIncludedType("restaurant")
                .setStrictTypeFiltering(true)
                .setRankPreference(SearchByTextRequest.RankPreference.DISTANCE)
                .setLocationRestriction(vungTim(tam))
                .setMaxResultCount(20)
                .setCancellationToken(huy.token)
                .build()
            Places.createClient(nguCanh.applicationContext).searchByText(yeuCau)
        }
        gui.onSuccess { tacVu ->
            tacVu.addOnSuccessListener {
                if (!huy.token.isCancellationRequested) traVe(runCatching { chonBaQuan(tam, it.places) })
            }.addOnFailureListener {
                if (!huy.token.isCancellationRequested) traVe(Result.failure(it))
            }
        }.onFailure { if (!huy.token.isCancellationRequested) traVe(Result.failure(it)) }
    }

    /** Bỏ kết quả thiếu tọa độ, loại trùng và lấy ba khoảng cách nhỏ nhất trong bán kính. */
    internal fun chonBaQuan(tam: LatLng, ketQua: List<Place>): List<QuanGan> =
        ketQua.mapNotNull { duLieu ->
            val id = duLieu.id?.takeIf(String::isNotBlank) ?: return@mapNotNull null
            val ten = duLieu.displayName?.takeIf(String::isNotBlank) ?: return@mapNotNull null
            val viTri = duLieu.location ?: return@mapNotNull null
            val khoangCach = FloatArray(1)
            Location.distanceBetween(tam.latitude, tam.longitude, viTri.latitude, viTri.longitude, khoangCach)
            val met = khoangCach[0]
            if (met !in 0f..BAN_KINH_MET) return@mapNotNull null
            QuanGan(id, ten, duLieu.formattedAddress?.takeIf(String::isNotBlank), viTri, met,
                gioHomNay(duLieu), duLieu.rating?.takeIf { it in 1.0..5.0 },
                duLieu.attributions.orEmpty().filter(String::isNotBlank))
        }.sortedBy { it.met }.distinctBy { it.id }.take(3)

    /** Tạo giới hạn chữ nhật trước khi lọc chính xác theo bán kính. */
    private fun vungTim(tam: LatLng): RectangularBounds {
        val leVi = BAN_KINH_MET / 110_500.0
        val leKinh = leVi / cos(Math.toRadians(tam.latitude)).coerceAtLeast(.01)
        return RectangularBounds.newInstance(
            LatLng((tam.latitude - leVi).coerceAtLeast(-90.0), tam.longitude - leKinh),
            LatLng((tam.latitude + leVi).coerceAtMost(90.0), tam.longitude + leKinh)
        )
    }

    /** Ghép các ca mở cửa trong hôm nay theo múi giờ quán, kể cả ca qua nửa đêm. */
    internal fun gioHomNay(quan: Place, lucNay: Instant = Instant.now()): String {
        val cacCa = quan.currentOpeningHours?.periods.orEmpty()
        val lePhut = quan.utcOffsetMinutes
        val thieuGio = "Chưa có giờ mở cửa hôm nay"
        if (cacCa.isEmpty() || lePhut == null || lePhut !in -1_080..1_080) return thieuGio
        if (cacCa.size == 1 && cacCa.first().open != null && cacCa.first().close == null) return "Hôm nay · Mở 24 giờ"

        val homNay = lucNay.atOffset(ZoneOffset.ofTotalSeconds(lePhut * 60)).toLocalDate()
        val khoang = cacCa.mapNotNull { ca ->
            val batDau = ca.open ?: return@mapNotNull null
            val ngayMo = leNgay(batDau, homNay)
                ?: -Math.floorMod(homNay.dayOfWeek.value - DayOfWeek.valueOf(batDau.day.name).value, 7).toLong()
            val phutMo = ngayMo * PHUT_MOI_NGAY + phutTrongNgay(batDau)
            val phutDong = ca.close?.let { dong ->
                val ngayDong = leNgay(dong, homNay)
                    ?: (ngayMo + Math.floorMod(dong.day.ordinal - batDau.day.ordinal, 7))
                ngayDong * PHUT_MOI_NGAY + phutTrongNgay(dong)
            } ?: PHUT_MOI_NGAY.toLong()
            val tu = phutMo.coerceIn(0, PHUT_MOI_NGAY.toLong()).toInt()
            val den = phutDong.coerceIn(0, PHUT_MOI_NGAY.toLong()).toInt()
            (tu to den).takeIf { den > tu }
        }.sortedBy { it.first }
        if (khoang.isEmpty()) return thieuGio

        val gio = mutableListOf<Pair<Int, Int>>()
        for ((tu, den) in khoang) {
            val cuoi = gio.lastOrNull()
            if (cuoi != null && tu <= cuoi.second) gio[gio.lastIndex] = cuoi.first to maxOf(cuoi.second, den)
            else gio.add(tu to den)
        }
        if (gio == listOf(0 to PHUT_MOI_NGAY)) return "Hôm nay · Mở 24 giờ"
        return "Hôm nay · " + gio.joinToString(", ") { (tu, den) -> dinhDangGio(tu) + "–" + dinhDangGio(den) }
    }

    /** Số ngày cách hôm nay nếu Places cung cấp ngày cụ thể của ca. */
    private fun leNgay(moc: TimeOfWeek, homNay: LocalDate): Long? = moc.date?.let {
        LocalDate.of(it.year, it.month, it.day).toEpochDay() - homNay.toEpochDay()
    }

    /** Đổi giờ và phút của Places thành số phút kể từ đầu ngày. */
    private fun phutTrongNgay(moc: TimeOfWeek) = moc.time.hours * 60 + moc.time.minutes

    /** Hiển thị số phút trong ngày theo dạng giờ và phút. */
    private fun dinhDangGio(phut: Int) = String.format(Locale.ROOT, "%02d:%02d", phut / 60, phut % 60)
}
