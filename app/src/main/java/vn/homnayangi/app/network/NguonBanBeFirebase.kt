package vn.homnayangi.app.network

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import vn.homnayangi.app.BuildConfig
import vn.homnayangi.app.model.*
import java.util.Locale

/** Kết nối Cloud Firestore cho cụm Bạn bè, an toàn tuyệt đối khi chưa cấu hình google-services.json. */
class NguonBanBeFirebase(nguCanh: Context) {
    private val nguCanhUngDung = nguCanh.applicationContext
    private val phamVi = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var lgQuanHe: ListenerRegistration? = null
    private var lgChiaSe: ListenerRegistration? = null
    private var lgBinhChon: ListenerRegistration? = null

    private var idDangNghe: String? = null
    private var quanHeHienTai: List<QuanHeBanCloud> = emptyList()
    private var chiaSeHienTai: List<BaiChiaSe> = emptyList()
    private var binhChonHienTai: List<CuocBinhChon> = emptyList()
    private val hoSoDaTai = linkedMapOf<String, HoSoCloud>()
    private var daThuDangNhapAnDanh = false

    /** Kiểm tra dự án đã có google-services.json và FirebaseApp khởi tạo thành công. */
    val coSan: Boolean
        get() {
            if (!BuildConfig.HAS_FIREBASE_CONFIG) return false
            return runCatching {
                FirebaseApp.getApps(nguCanhUngDung).isNotEmpty() ||
                    FirebaseApp.initializeApp(nguCanhUngDung) != null
            }.getOrDefault(false)
        }

    private fun layFirestore(): FirebaseFirestore? {
        if (!coSan) return null
        return runCatching { FirebaseFirestore.getInstance() }.getOrNull()
    }

    /** Thử đăng nhập ẩn danh nếu Firebase Console có bật Anonymous Auth; bỏ qua êm nếu chưa bật. */
    suspend fun damBaoPhienAuth() {
        if (!coSan || daThuDangNhapAnDanh) return
        daThuDangNhapAnDanh = true
        try {
            val auth = FirebaseAuth.getInstance()
            if (auth.currentUser == null) {
                withTimeoutOrNull(4_000L) { auth.signInAnonymously().await() }
            }
        } catch (loi: CancellationException) {
            throw loi
        } catch (loi: Exception) {
            ghiLog("Bỏ qua đăng nhập ẩn danh: ${loi.message}")
        }
    }

    /** Đẩy hồ sơ công khai của người dùng lên Firestore để máy khác tìm được qua ID. */
    suspend fun dayHoSo(taiKhoan: TaiKhoan): Result<Unit> = thucThiAnToan { db ->
        val duLieu = hashMapOf(
            "id" to taiKhoan.id,
            "idLower" to taiKhoan.id.trim().lowercase(Locale.ROOT),
            "ten" to taiKhoan.ten.trim(),
            "email" to taiKhoan.email.trim(),
            "daKhoa" to taiKhoan.daKhoa,
            "updatedAt" to System.currentTimeMillis()
        )
        db.collection(BANG_USERS).document(taiKhoan.id).set(duLieu, SetOptions.merge()).await()
    }

    /** Bắt đầu lắng nghe realtime lời mời, bạn bè, bài chia sẻ và bình chọn nhóm cho tài khoản. */
    fun batDauLangNghe(
        idToi: String,
        khiCoDuLieu: (DuLieuBanBeCloud) -> Unit,
        khiLoi: (String) -> Unit
    ) {
        dungLangNghe()
        val db = layFirestore() ?: return
        idDangNghe = idToi
        quanHeHienTai = emptyList()
        chiaSeHienTai = emptyList()
        binhChonHienTai = emptyList()
        hoSoDaTai.clear()

        fun phatDuLieu() {
            if (idDangNghe != idToi) return
            val idLienQuan = linkedSetOf<String>()
            quanHeHienTai.forEach { qh -> qh.idNguoiKia(idToi)?.let(idLienQuan::add) }
            chiaSeHienTai.forEach { b ->
                if (b.idNguoiViet != idToi) idLienQuan.add(b.idNguoiViet)
                b.nguoiNhan.filter { it != idToi }.forEach(idLienQuan::add)
            }
            binhChonHienTai.forEach { bc ->
                bc.nguoiThamGia.filter { it != idToi }.forEach(idLienQuan::add)
            }
            val thieu = idLienQuan.filter { it.isNotBlank() && it !in hoSoDaTai }
            if (thieu.isEmpty()) {
                khiCoDuLieu(
                    DuLieuBanBeCloud(
                        hoSoBan = hoSoDaTai.values.toList(),
                        quanHe = quanHeHienTai,
                        baiChiaSe = chiaSeHienTai,
                        cuocBinhChon = binhChonHienTai
                    )
                )
                return
            }
            phamVi.launch {
                val moi = taiHoSoTheoIds(db, thieu)
                if (idDangNghe != idToi) return@launch
                synchronized(hoSoDaTai) {
                    moi.forEach { hoSoDaTai[it.id] = it }
                }
                val danhSachHoSo = synchronized(hoSoDaTai) { hoSoDaTai.values.toList() }
                khiCoDuLieu(
                    DuLieuBanBeCloud(
                        hoSoBan = danhSachHoSo,
                        quanHe = quanHeHienTai,
                        baiChiaSe = chiaSeHienTai,
                        cuocBinhChon = binhChonHienTai
                    )
                )
            }
        }

        lgQuanHe = db.collection(BANG_FRIENDSHIPS)
            .whereArrayContains("users", idToi)
            .addSnapshotListener { snap, loi ->
                if (loi != null) {
                    khiLoi(thongDiepLoi(loi))
                    return@addSnapshotListener
                }
                quanHeHienTai = snap?.documents.orEmpty().mapNotNull { docQuanHe(it.data) }
                phatDuLieu()
            }

        lgChiaSe = db.collection(BANG_SHARES)
            .whereArrayContains("participants", idToi)
            .addSnapshotListener { snap, loi ->
                if (loi != null) {
                    khiLoi(thongDiepLoi(loi))
                    return@addSnapshotListener
                }
                chiaSeHienTai = snap?.documents.orEmpty()
                    .mapNotNull { docBaiChiaSe(it.id, it.data) }
                    .sortedByDescending { it.thoiDiem }
                phatDuLieu()
            }

        lgBinhChon = db.collection(BANG_POLLS)
            .whereArrayContains("nguoiThamGia", idToi)
            .addSnapshotListener { snap, loi ->
                if (loi != null) {
                    khiLoi(thongDiepLoi(loi))
                    return@addSnapshotListener
                }
                binhChonHienTai = snap?.documents.orEmpty()
                    .mapNotNull { docCuocBinhChon(it.id, it.data) }
                    .sortedByDescending { it.lucHetHan }
                phatDuLieu()
            }
    }

    /** Hủy toàn bộ listener realtime khi đăng xuất hoặc đóng ViewModel. */
    fun dungLangNghe() {
        idDangNghe = null
        lgQuanHe?.remove(); lgQuanHe = null
        lgChiaSe?.remove(); lgChiaSe = null
        lgBinhChon?.remove(); lgBinhChon = null
    }

    /** Tìm tài khoản trên Firestore theo ID (không phân biệt hoa thường) và gửi lời mời kết bạn. */
    suspend fun guiLoiMoiKetBan(taiKhoanToi: TaiKhoan, idDichNhap: String): Result<String?> = thucThiAnToan { db ->
        val idChuan = idDichNhap.trim()
        if (idChuan.isEmpty()) return@thucThiAnToan "Hãy nhập ID tài khoản của bạn bè."
        if (idChuan.equals(taiKhoanToi.id, true)) {
            return@thucThiAnToan "Bạn không thể kết bạn với chính mình."
        }
        val ketQuaTim = db.collection(BANG_USERS)
            .whereEqualTo("idLower", idChuan.lowercase(Locale.ROOT))
            .limit(1)
            .get()
            .await()
        val hoSoDich = ketQuaTim.documents.firstOrNull()?.let { docHoSo(it.id, it.data) }
            ?: return@thucThiAnToan "Không tìm thấy tài khoản có ID \"$idChuan\" trên hệ thống."
        if (hoSoDich.daKhoa) return@thucThiAnToan "Tài khoản này đang bị khóa."
        if (hoSoDich.id == taiKhoanToi.id) return@thucThiAnToan "Bạn không thể kết bạn với chính mình."

        synchronized(hoSoDaTai) { hoSoDaTai[hoSoDich.id] = hoSoDich }
        val maCap = maCapBan(taiKhoanToi.id, hoSoDich.id)
        val taiLieuCap = db.collection(BANG_FRIENDSHIPS).document(maCap)
        val hienCo = taiLieuCap.get().await()
        if (hienCo.exists()) {
            val qh = docQuanHe(hienCo.data)
            if (qh != null) {
                if (qh.daChapNhan) return@thucThiAnToan "Hai bạn đã kết bạn."
                if (qh.idNguoiGui == taiKhoanToi.id) return@thucThiAnToan "Lời mời này đang chờ chấp nhận."
                return@thucThiAnToan "Bạn này đã gửi lời mời. Hãy mở mục Lời mời."
            }
        }
        val duLieuMoi = hashMapOf(
            "pairId" to maCap,
            "users" to listOf(taiKhoanToi.id, hoSoDich.id),
            "senderId" to taiKhoanToi.id,
            "recipientId" to hoSoDich.id,
            "status" to TRANG_THAI_CHO,
            "updatedAt" to System.currentTimeMillis()
        )
        taiLieuCap.set(duLieuMoi).await()
        null
    }

    /** Chấp nhận lời mời kết bạn trên Firestore. */
    suspend fun chapNhanLoiMoi(idToi: String, idNguoiGui: String): Result<Unit> = thucThiAnToan { db ->
        val maCap = maCapBan(idToi, idNguoiGui)
        db.collection(BANG_FRIENDSHIPS).document(maCap)
            .update(mapOf("status" to TRANG_THAI_DONG_Y, "updatedAt" to System.currentTimeMillis()))
            .await()
    }

    /** Từ chối lời mời, thu hồi lời mời đã gửi, hoặc hủy kết bạn hai chiều trên Firestore. */
    suspend fun xoaQuanHeBan(idToi: String, idNguoiKia: String): Result<Unit> = thucThiAnToan { db ->
        val maCap = maCapBan(idToi, idNguoiKia)
        db.collection(BANG_FRIENDSHIPS).document(maCap).delete().await()
    }

    /** Ghi bài chia sẻ món ăn lên Firestore để bạn bè nhận được ngay. */
    suspend fun luuBaiChiaSe(bai: BaiChiaSe): Result<Unit> = thucThiAnToan { db ->
        val thamGia = (bai.nguoiNhan + bai.idNguoiViet).distinct()
        val duLieu = hashMapOf(
            "id" to bai.id,
            "idMon" to bai.idMon,
            "tenMon" to bai.tenMon,
            "idNguoiViet" to bai.idNguoiViet,
            "tenNguoiViet" to bai.tenNguoiViet,
            "nguoiNhan" to bai.nguoiNhan,
            "participants" to thamGia,
            "tinNhan" to bai.tinNhan,
            "thoiDiem" to bai.thoiDiem,
            "idLuotQuay" to bai.idLuotQuay
        )
        db.collection(BANG_SHARES).document(bai.id).set(duLieu).await()
    }

    /** Tạo cuộc bình chọn nhóm ăn trưa trên Firestore. */
    suspend fun luuCuocBinhChon(binhChon: CuocBinhChon): Result<Unit> = thucThiAnToan { db ->
        val duLieu = hashMapOf(
            "id" to binhChon.id,
            "tieuDe" to binhChon.tieuDe,
            "idNguoiTao" to binhChon.idNguoiTao,
            "nguoiThamGia" to binhChon.nguoiThamGia.toList(),
            "cacMon" to binhChon.cacMon.map {
                mapOf("id" to it.id, "ten" to it.ten, "gia" to it.gia, "khauPhan" to it.khauPhan)
            },
            "choChonNhieu" to binhChon.choChonNhieu,
            "lucHetHan" to binhChon.lucHetHan,
            "phieuChon" to binhChon.phieuChon.mapValues { it.value.toList() },
            "idMonThang" to binhChon.idMonThang
        )
        db.collection(BANG_POLLS).document(binhChon.id).set(duLieu).await()
    }

    /** Cập nhật nguyên tử phiếu bầu của riêng tài khoản hiện tại trong cuộc bình chọn. */
    suspend fun capNhatPhieuChon(idBinhChon: String, idToi: String, daChon: Set<String>): Result<Unit> =
        thucThiAnToan { db ->
            val giaTri: Any = if (daChon.isEmpty()) FieldValue.delete() else daChon.toList()
            db.collection(BANG_POLLS).document(idBinhChon)
                .update(FieldPath.of("phieuChon", idToi), giaTri)
                .await()
        }

    /** Ghi món thắng cuộc vào cuộc bình chọn trên Firestore. */
    suspend fun chotCuocBinhChon(idBinhChon: String, idMonThang: String): Result<Unit> = thucThiAnToan { db ->
        db.collection(BANG_POLLS).document(idBinhChon)
            .update("idMonThang", idMonThang)
            .await()
    }

    /** Xóa cuộc bình chọn trên Firestore. */
    suspend fun xoaCuocBinhChon(idBinhChon: String): Result<Unit> = thucThiAnToan { db ->
        db.collection(BANG_POLLS).document(idBinhChon).delete().await()
    }

    private suspend fun taiHoSoTheoIds(db: FirebaseFirestore, ids: List<String>): List<HoSoCloud> {
        val ketQua = mutableListOf<HoSoCloud>()
        for (nhom in ids.distinct().chunked(10)) {
            try {
                val snap = withTimeoutOrNull(6_000L) {
                    db.collection(BANG_USERS).whereIn("id", nhom).get().await()
                }
                snap?.documents.orEmpty().mapNotNullTo(ketQua) { docHoSo(it.id, it.data) }
            } catch (loi: CancellationException) {
                throw loi
            } catch (loi: Exception) {
                ghiLog("Không tải được nhóm hồ sơ bạn bè: ${loi.message}")
            }
        }
        return ketQua
    }

    private suspend fun <T> thucThiAnToan(tacVu: suspend (FirebaseFirestore) -> T): Result<T> {
        val db = layFirestore() ?: return Result.failure(IllegalStateException("Chưa cấu hình Firebase."))
        return try {
            damBaoPhienAuth()
            val ketQua = withTimeoutOrNull(10_000L) { tacVu(db) }
                ?: return Result.failure(IllegalStateException("Kết nối Firebase quá thời gian chờ. Hãy kiểm tra mạng."))
            Result.success(ketQua)
        } catch (loi: CancellationException) {
            throw loi
        } catch (loi: Exception) {
            ghiLog("Lỗi thao tác Firebase: ${loi.message}")
            Result.failure(IllegalStateException(thongDiepLoi(loi)))
        }
    }

    private fun thongDiepLoi(loi: Exception): String {
        if (loi is FirebaseFirestoreException) {
            return when (loi.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Firestore từ chối truy cập (Rules). Kiểm tra cấu hình trong HUONG_DAN_FIREBASE.md."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "Chưa kết nối được máy chủ Firebase. Kiểm tra mạng rồi thử lại."
                else -> "Lỗi đồng bộ Firebase (${loi.code.name})."
            }
        }
        return loi.message?.takeIf { it.isNotBlank() } ?: "Chưa kết nối được Firebase."
    }

    private fun ghiLog(thongDiep: String) {
        if (BuildConfig.DEBUG) Log.d(THE_LOG, thongDiep)
    }

    companion object {
        private const val THE_LOG = "NguonBanBeFirebase"
        private const val BANG_USERS = "users"
        private const val BANG_FRIENDSHIPS = "friendships"
        private const val BANG_SHARES = "shares"
        private const val BANG_POLLS = "polls"
        private const val TRANG_THAI_CHO = "PENDING"
        private const val TRANG_THAI_DONG_Y = "ACCEPTED"

        /** Tạo mã định danh duy nhất không phụ thuộc thứ tự cho một cặp bạn bè. */
        fun maCapBan(idA: String, idB: String): String = listOf(idA.trim(), idB.trim()).sorted().joinToString("__")

        internal fun docHoSo(docId: String, data: Map<String, Any?>?): HoSoCloud? {
            if (data == null) return null
            val id = (data["id"] as? String)?.takeIf { it.isNotBlank() } ?: docId
            val ten = (data["ten"] as? String)?.trim().orEmpty().ifBlank { id }
            val email = (data["email"] as? String)?.trim().orEmpty()
            val daKhoa = data["daKhoa"] as? Boolean ?: false
            return HoSoCloud(id = id, ten = ten, email = email, daKhoa = daKhoa)
        }

        internal fun docQuanHe(data: Map<String, Any?>?): QuanHeBanCloud? {
            if (data == null) return null
            val gui = (data["senderId"] as? String)?.takeIf { it.isNotBlank() } ?: return null
            val nhan = (data["recipientId"] as? String)?.takeIf { it.isNotBlank() } ?: return null
            val trangThai = data["status"] as? String ?: TRANG_THAI_CHO
            val capNhat = (data["updatedAt"] as? Number)?.toLong() ?: 0L
            return QuanHeBanCloud(gui, nhan, daChapNhan = trangThai == TRANG_THAI_DONG_Y, capNhatLuc = capNhat)
        }

        internal fun docBaiChiaSe(docId: String, data: Map<String, Any?>?): BaiChiaSe? {
            if (data == null) return null
            val id = (data["id"] as? String)?.takeIf { it.isNotBlank() } ?: docId
            val idMon = (data["idMon"] as? String)?.takeIf { it.isNotBlank() } ?: return null
            val tenMon = (data["tenMon"] as? String).orEmpty()
            val idNguoiViet = (data["idNguoiViet"] as? String)?.takeIf { it.isNotBlank() } ?: return null
            val tenNguoiViet = (data["tenNguoiViet"] as? String).orEmpty().ifBlank { idNguoiViet }
            val nguoiNhan = (data["nguoiNhan"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            val tinNhan = (data["tinNhan"] as? String).orEmpty()
            val thoiDiem = (data["thoiDiem"] as? Number)?.toLong() ?: 0L
            val idLuotQuay = data["idLuotQuay"] as? String
            return BaiChiaSe(id, idMon, tenMon, idNguoiViet, tenNguoiViet, nguoiNhan, tinNhan, thoiDiem, idLuotQuay)
        }

        internal fun docCuocBinhChon(docId: String, data: Map<String, Any?>?): CuocBinhChon? {
            if (data == null) return null
            val id = (data["id"] as? String)?.takeIf { it.isNotBlank() } ?: docId
            val tieuDe = (data["tieuDe"] as? String)?.takeIf { it.isNotBlank() } ?: return null
            val idNguoiTao = (data["idNguoiTao"] as? String)?.takeIf { it.isNotBlank() } ?: return null
            val nguoiThamGia = (data["nguoiThamGia"] as? List<*>)?.mapNotNull { it as? String }?.toSet().orEmpty()
            val cacMon = (data["cacMon"] as? List<*>)?.mapNotNull { muc ->
                val map = muc as? Map<*, *> ?: return@mapNotNull null
                val idMon = map["id"] as? String ?: return@mapNotNull null
                val ten = map["ten"] as? String ?: return@mapNotNull null
                val gia = (map["gia"] as? Number)?.toInt() ?: 0
                val khauPhan = ((map["khauPhan"] as? Number)?.toInt() ?: 1).coerceAtLeast(1)
                MonBinhChon(idMon, ten, gia, khauPhan)
            }.orEmpty()
            if (cacMon.isEmpty()) return null
            val choChonNhieu = data["choChonNhieu"] as? Boolean ?: false
            val lucHetHan = (data["lucHetHan"] as? Number)?.toLong() ?: 0L
            val phieuRaw = data["phieuChon"] as? Map<*, *>
            val phieuChon = linkedMapOf<String, Set<String>>()
            phieuRaw?.forEach { (k, v) ->
                val idTv = k as? String ?: return@forEach
                val chon = (v as? List<*>)?.mapNotNull { it as? String }?.toSet().orEmpty()
                if (chon.isNotEmpty()) phieuChon[idTv] = chon
            }
            val idMonThang = (data["idMonThang"] as? String)?.takeIf { it.isNotBlank() }
            return CuocBinhChon(
                id = id,
                tieuDe = tieuDe,
                idNguoiTao = idNguoiTao,
                nguoiThamGia = nguoiThamGia,
                cacMon = cacMon,
                choChonNhieu = choChonNhieu,
                lucHetHan = lucHetHan,
                phieuChon = phieuChon,
                idMonThang = idMonThang
            )
        }
    }
}
