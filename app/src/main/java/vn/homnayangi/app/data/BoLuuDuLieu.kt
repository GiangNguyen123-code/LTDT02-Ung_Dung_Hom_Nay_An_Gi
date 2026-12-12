package vn.homnayangi.app.data

import android.content.Context
import com.google.gson.Gson
import vn.homnayangi.app.data.room.CoSoDuLieuAnGi
import vn.homnayangi.app.data.room.taoBanChupRoom
import vn.homnayangi.app.model.DuLieuUngDung
import java.util.concurrent.Executors

/** Nguồn lưu trữ cục bộ dùng Room Database (SQLite), tự động di chuyển dữ liệu cũ từ SharedPreferences. */
class BoLuuDuLieu(nguCanh: Context) : NguonLuuDuLieu {
    private val nguCanhUngDung = nguCanh.applicationContext
    private val dao = CoSoDuLieuAnGi.layCoSoDuLieu(nguCanhUngDung).anGiDao()
    private val boLuuCu by lazy {
        nguCanhUngDung.getSharedPreferences(TEN_PREF_CU, Context.MODE_PRIVATE)
    }
    private val boJson = Gson()
    private val luongGhi = Executors.newSingleThreadExecutor { tacVu ->
        Thread(tacVu, "homnayangi-room-io").apply { isDaemon = true }
    }

    @Volatile
    private var hanQuanTriCache: Long? = null

    override fun docDuLieu(): DuLieuUngDung? = runCatching {
        dao.docToanBo()?.let { banChup ->
            hanQuanTriCache = banChup.trangThai.hanQuanTri
            return banChup.chuyenThanhDuLieu()
        }
        diChuyenTuSharedPreferencesCu()
    }.getOrNull()

    override fun luuDuLieu(duLieu: DuLieuUngDung) {
        val banChup = taoBanChupRoom(duLieu, docHanQuanTri())
        luongGhi.execute {
            runCatching { dao.ghiToanBo(banChup) }
        }
    }

    override fun docHanQuanTri(): Long {
        hanQuanTriCache?.let { return it }
        val giaTri = runCatching { dao.docTrangThai()?.hanQuanTri ?: 0L }.getOrDefault(0L)
        hanQuanTriCache = giaTri
        return giaTri
    }

    override fun luuHanQuanTri(thoiDiem: Long) {
        hanQuanTriCache = thoiDiem
        luongGhi.execute {
            runCatching { dao.luuHanQuanTriAnToan(thoiDiem) }
        }
    }

    /** Chuyển dữ liệu từ bản SharedPreferences cũ sang SQLite Room ngay trong lần mở đầu tiên. */
    private fun diChuyenTuSharedPreferencesCu(): DuLieuUngDung? {
        val jsonCu = boLuuCu.getString("data", null) ?: return null
        val duLieuCu = runCatching {
            boJson.fromJson(jsonCu, DuLieuUngDung::class.java)
        }.getOrNull() ?: return null
        val hanCu = boLuuCu.getLong("admin_until", 0L)
        hanQuanTriCache = hanCu
        runCatching {
            dao.ghiToanBo(taoBanChupRoom(duLieuCu, hanCu))
            boLuuCu.edit().remove("data").remove("admin_until").apply()
        }
        return duLieuCu
    }

    companion object {
        private const val TEN_PREF_CU = "hom_nay_an_gi_v1"
    }
}
