package vn.homnayangi.app.data.room

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import vn.homnayangi.app.model.*

/** Chuyển đổi các kiểu tập hợp, enum và đối tượng con để lưu trữ an toàn trong SQLite Room. */
class BoChuyenDoiRoom {
    private val gson = Gson()
    private val kieuListString = object : TypeToken<List<String>>() {}.type
    private val kieuSetString = object : TypeToken<Set<String>>() {}.type
    private val kieuSetThoiTiet = object : TypeToken<Set<ThoiTiet>>() {}.type
    private val kieuListMonBinhChon = object : TypeToken<List<MonBinhChon>>() {}.type
    private val kieuMapPhieu = object : TypeToken<Map<String, Set<String>>>() {}.type

    @TypeConverter
    fun tuListString(giaTri: List<String>): String = gson.toJson(giaTri)

    @TypeConverter
    fun sangListString(json: String?): List<String> = runCatching {
        if (json.isNullOrBlank()) emptyList() else gson.fromJson<List<String>>(json, kieuListString).orEmpty()
    }.getOrDefault(emptyList())

    @TypeConverter
    fun tuSetString(giaTri: Set<String>): String = gson.toJson(giaTri)

    @TypeConverter
    fun sangSetString(json: String?): Set<String> = runCatching {
        if (json.isNullOrBlank()) emptySet() else gson.fromJson<Set<String>>(json, kieuSetString).orEmpty()
    }.getOrDefault(emptySet())

    @TypeConverter
    fun tuSetThoiTiet(giaTri: Set<ThoiTiet>): String = gson.toJson(giaTri)

    @TypeConverter
    fun sangSetThoiTiet(json: String?): Set<ThoiTiet> = runCatching {
        if (json.isNullOrBlank()) emptySet() else gson.fromJson<Set<ThoiTiet>>(json, kieuSetThoiTiet).orEmpty()
    }.getOrDefault(emptySet())

    @TypeConverter
    fun tuHinhMon(giaTri: HinhMon): String = giaTri.name

    @TypeConverter
    fun sangHinhMon(ten: String?): HinhMon = runCatching {
        HinhMon.valueOf(ten.orEmpty())
    }.getOrDefault(HinhMon.PHO)

    @TypeConverter
    fun tuTrangThaiMon(giaTri: TrangThaiMon): String = giaTri.name

    @TypeConverter
    fun sangTrangThaiMon(ten: String?): TrangThaiMon = runCatching {
        TrangThaiMon.valueOf(ten.orEmpty())
    }.getOrDefault(TrangThaiMon.DANG_HIEN)

    @TypeConverter
    fun tuTrangThaiDanhGia(giaTri: TrangThaiDanhGia): String = giaTri.name

    @TypeConverter
    fun sangTrangThaiDanhGia(ten: String?): TrangThaiDanhGia = runCatching {
        TrangThaiDanhGia.valueOf(ten.orEmpty())
    }.getOrDefault(TrangThaiDanhGia.CHO_DUYET)

    @TypeConverter
    fun tuCheDoQuay(giaTri: CheDoQuay?): String? = giaTri?.name

    @TypeConverter
    fun sangCheDoQuay(ten: String?): CheDoQuay? = ten?.let {
        runCatching { CheDoQuay.valueOf(it) }.getOrNull()
    }

    @TypeConverter
    fun tuTuyChon(giaTri: TuyChon): String = gson.toJson(giaTri)

    @TypeConverter
    fun sangTuyChon(json: String?): TuyChon = runCatching {
        if (json.isNullOrBlank()) TuyChon() else gson.fromJson(json, TuyChon::class.java) ?: TuyChon()
    }.getOrDefault(TuyChon())

    @TypeConverter
    fun tuLichAn(giaTri: LichAnTuan?): String? = giaTri?.let { gson.toJson(it) }

    @TypeConverter
    fun sangLichAn(json: String?): LichAnTuan? = runCatching {
        if (json.isNullOrBlank()) null else gson.fromJson(json, LichAnTuan::class.java)
    }.getOrNull()

    @TypeConverter
    fun tuListMonBinhChon(giaTri: List<MonBinhChon>): String = gson.toJson(giaTri)

    @TypeConverter
    fun sangListMonBinhChon(json: String?): List<MonBinhChon> = runCatching {
        if (json.isNullOrBlank()) emptyList() else gson.fromJson<List<MonBinhChon>>(json, kieuListMonBinhChon).orEmpty()
    }.getOrDefault(emptyList())

    @TypeConverter
    fun tuMapPhieu(giaTri: Map<String, Set<String>>): String = gson.toJson(giaTri)

    @TypeConverter
    fun sangMapPhieu(json: String?): Map<String, Set<String>> = runCatching {
        if (json.isNullOrBlank()) emptyMap() else gson.fromJson<Map<String, Set<String>>>(json, kieuMapPhieu).orEmpty()
    }.getOrDefault(emptyMap())
}
