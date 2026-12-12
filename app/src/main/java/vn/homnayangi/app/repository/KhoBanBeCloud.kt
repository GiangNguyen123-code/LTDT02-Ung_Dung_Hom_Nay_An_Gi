package vn.homnayangi.app.repository

import android.content.Context
import vn.homnayangi.app.model.*
import vn.homnayangi.app.network.NguonBanBeFirebase

/** Điều phối cụm Bạn bè giữa Cloud Firestore (đa thiết bị) và KhoUngDung (Room cục bộ). */
class KhoBanBeCloud(nguCanh: Context, val khoUngDung: KhoUngDung) {
    private val nguonCloud = NguonBanBeFirebase(nguCanh)

    val coFirebase: Boolean get() = nguonCloud.coSan

    suspend fun dayHoSo(taiKhoan: TaiKhoan): Result<Unit> = nguonCloud.dayHoSo(taiKhoan)

    fun batDauLangNghe(
        idToi: String,
        khiCoDuLieu: (DuLieuBanBeCloud) -> Unit,
        khiLoi: (String) -> Unit
    ) {
        nguonCloud.batDauLangNghe(idToi, khiCoDuLieu, khiLoi)
    }

    fun dungLangNghe() = nguonCloud.dungLangNghe()

    suspend fun guiLoiMoiKetBan(idDichNhap: String): String? {
        val taiKhoanToi = khoUngDung.taiKhoan ?: return "Hãy đăng nhập để thêm bạn."
        if (!coFirebase) return khoUngDung.ketBanBangId(idDichNhap)
        val ketQua = nguonCloud.guiLoiMoiKetBan(taiKhoanToi, idDichNhap)
        return ketQua.fold(
            onSuccess = { loiNghiepVu -> loiNghiepVu },
            onFailure = { loi -> loi.message ?: "Chưa gửi được lời mời qua Firebase." }
        )
    }

    suspend fun traLoiLoiMoi(idNguoiGui: String, dongY: Boolean): String? {
        val taiKhoanToi = khoUngDung.taiKhoan ?: return "Hãy đăng nhập để tiếp tục."
        if (!coFirebase) {
            khoUngDung.traLoiLoiMoi(idNguoiGui, dongY)
            return null
        }
        val ketQua = if (dongY) {
            nguonCloud.chapNhanLoiMoi(taiKhoanToi.id, idNguoiGui)
        } else {
            nguonCloud.xoaQuanHeBan(taiKhoanToi.id, idNguoiGui)
        }
        return ketQua.fold(
            onSuccess = {
                khoUngDung.traLoiLoiMoi(idNguoiGui, dongY)
                null
            },
            onFailure = { it.message ?: "Không cập nhật được lời mời trên Firebase." }
        )
    }

    suspend fun huyLoiMoiDaGui(idNguoiNhan: String): String? {
        val taiKhoanToi = khoUngDung.taiKhoan ?: return "Hãy đăng nhập để tiếp tục."
        if (!coFirebase) {
            khoUngDung.huyLoiMoiDaGui(idNguoiNhan)
            return null
        }
        return nguonCloud.xoaQuanHeBan(taiKhoanToi.id, idNguoiNhan).fold(
            onSuccess = {
                khoUngDung.huyLoiMoiDaGui(idNguoiNhan)
                null
            },
            onFailure = { it.message ?: "Chưa hủy được lời mời." }
        )
    }

    suspend fun huyKetBan(idBan: String): String? {
        val taiKhoanToi = khoUngDung.taiKhoan ?: return "Hãy đăng nhập để tiếp tục."
        if (!coFirebase) {
            return if (khoUngDung.huyKetBan(idBan)) null else "Không thể hủy kết bạn."
        }
        return nguonCloud.xoaQuanHeBan(taiKhoanToi.id, idBan).fold(
            onSuccess = {
                khoUngDung.huyKetBan(idBan)
                null
            },
            onFailure = { it.message ?: "Chưa hủy kết bạn được." }
        )
    }

    suspend fun chiaSe(mon: MonAn, banBe: List<BanBe>, tinNhan: String, idLuotQuay: String?): Pair<BaiChiaSe?, String?> {
        val bai = khoUngDung.chiaSe(mon, banBe, tinNhan, idLuotQuay)
            ?: return null to "Chưa gửi được. Hãy chọn lại người nhận."
        if (!coFirebase) return bai to null
        return nguonCloud.luuBaiChiaSe(bai).fold(
            onSuccess = { bai to null },
            onFailure = { bai to (it.message ?: "Đã lưu trên máy, chưa đồng bộ được lên Firebase.") }
        )
    }

    suspend fun taoBinhChon(
        tieuDe: String,
        cacIdBan: Set<String>,
        cacIdMon: Set<String>,
        nhieuLuaChon: Boolean
    ): Pair<CuocBinhChon?, String?> {
        val binhChon = khoUngDung.taoBinhChon(tieuDe, cacIdBan, cacIdMon, nhieuLuaChon)
            ?: return null to "Danh sách đã thay đổi. Hãy chọn lại."
        if (!coFirebase) return binhChon to null
        return nguonCloud.luuCuocBinhChon(binhChon).fold(
            onSuccess = { binhChon to null },
            onFailure = { binhChon to (it.message ?: "Đã tạo trên máy, chưa đồng bộ được lên Firebase.") }
        )
    }

    suspend fun boPhieu(idBinhChon: String, daChon: Set<String>): Pair<Boolean, String?> {
        val taiKhoanToi = khoUngDung.taiKhoan ?: return false to "Hãy đăng nhập để bỏ phiếu."
        if (!khoUngDung.boPhieu(idBinhChon, daChon)) return false to "Cuộc bình chọn đã đóng."
        if (!coFirebase) return true to null
        return nguonCloud.capNhatPhieuChon(idBinhChon, taiKhoanToi.id, daChon).fold(
            onSuccess = { true to null },
            onFailure = { true to it.message }
        )
    }

    suspend fun chotBinhChon(idBinhChon: String, idMonThang: String): Pair<Boolean, String?> {
        if (!khoUngDung.chotBinhChon(idBinhChon, idMonThang)) return false to "Không thể chốt cuộc bình chọn này."
        if (!coFirebase) return true to null
        return nguonCloud.chotCuocBinhChon(idBinhChon, idMonThang).fold(
            onSuccess = { true to null },
            onFailure = { true to it.message }
        )
    }

    suspend fun xoaBinhChon(idBinhChon: String): String? {
        if (!khoUngDung.xoaBinhChon(idBinhChon)) return "Chỉ người tạo mới có thể xóa cuộc bình chọn."
        if (!coFirebase) return null
        return nguonCloud.xoaCuocBinhChon(idBinhChon).fold(
            onSuccess = { null },
            onFailure = { it.message }
        )
    }
}
