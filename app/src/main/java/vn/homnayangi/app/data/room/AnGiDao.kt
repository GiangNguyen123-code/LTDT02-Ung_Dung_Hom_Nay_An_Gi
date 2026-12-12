package vn.homnayangi.app.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/** DAO truy cập toàn bộ 12 bảng SQLite của ứng dụng Hôm Nay Ăn Gì?. */
@Dao
interface AnGiDao {
    @Query("SELECT * FROM trang_thai_he_thong WHERE id = 1")
    fun docTrangThai(): TrangThaiHeThongEntity?

    @Query("SELECT * FROM mon_an ORDER BY thuTu ASC")
    fun docTatCaMon(): List<MonAnEntity>

    @Query("SELECT * FROM quan_an ORDER BY thuTu ASC")
    fun docTatCaQuan(): List<QuanAnEntity>

    @Query("SELECT * FROM tai_khoan ORDER BY thuTu ASC")
    fun docTatCaTaiKhoan(): List<TaiKhoanEntity>

    @Query("SELECT * FROM danh_muc ORDER BY laNhan ASC, thuTu ASC")
    fun docTatCaDanhMuc(): List<DanhMucEntity>

    @Query("SELECT * FROM thanh_vien")
    fun docTatCaThanhVien(): List<ThanhVienEntity>

    @Query("SELECT * FROM yeu_thich ORDER BY thuTu ASC")
    fun docTatCaYeuThich(): List<YeuThichEntity>

    @Query("SELECT * FROM luot_quay ORDER BY thuTu ASC")
    fun docTatCaLuotQuay(): List<LuotQuayEntity>

    @Query("SELECT * FROM danh_gia ORDER BY thuTu ASC")
    fun docTatCaDanhGia(): List<DanhGiaEntity>

    @Query("SELECT * FROM bai_chia_se ORDER BY thuTu ASC")
    fun docTatCaBaiChiaSe(): List<BaiChiaSeEntity>

    @Query("SELECT * FROM cuoc_binh_chon ORDER BY thuTu ASC")
    fun docTatCaCuocBinhChon(): List<CuocBinhChonEntity>

    @Query("SELECT * FROM loi_moi_ket_ban ORDER BY thuTu ASC")
    fun docTatCaLoiMoi(): List<LoiMoiKetBanEntity>

    @Query("SELECT COUNT(*) FROM mon_an")
    fun demMonAn(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun chenTrangThai(trangThai: TrangThaiHeThongEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun chenMon(cacMon: List<MonAnEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun chenQuan(cacQuan: List<QuanAnEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun chenTaiKhoan(cacTaiKhoan: List<TaiKhoanEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun chenDanhMuc(cacDanhMuc: List<DanhMucEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun chenThanhVien(cacThanhVien: List<ThanhVienEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun chenYeuThich(cacYeuThich: List<YeuThichEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun chenLuotQuay(cacLuotQuay: List<LuotQuayEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun chenDanhGia(cacDanhGia: List<DanhGiaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun chenBaiChiaSe(cacBaiChiaSe: List<BaiChiaSeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun chenCuocBinhChon(cacCuocBinhChon: List<CuocBinhChonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun chenLoiMoi(cacLoiMoi: List<LoiMoiKetBanEntity>)

    @Query("DELETE FROM mon_an")
    fun xoaHetMon()

    @Query("DELETE FROM quan_an")
    fun xoaHetQuan()

    @Query("DELETE FROM tai_khoan")
    fun xoaHetTaiKhoan()

    @Query("DELETE FROM danh_muc")
    fun xoaHetDanhMuc()

    @Query("DELETE FROM thanh_vien")
    fun xoaHetThanhVien()

    @Query("DELETE FROM yeu_thich")
    fun xoaHetYeuThich()

    @Query("DELETE FROM luot_quay")
    fun xoaHetLuotQuay()

    @Query("DELETE FROM danh_gia")
    fun xoaHetDanhGia()

    @Query("DELETE FROM bai_chia_se")
    fun xoaHetBaiChiaSe()

    @Query("DELETE FROM cuoc_binh_chon")
    fun xoaHetCuocBinhChon()

    @Query("DELETE FROM loi_moi_ket_ban")
    fun xoaHetLoiMoi()

    @Query("UPDATE trang_thai_he_thong SET hanQuanTri = :hanMoi WHERE id = 1")
    fun capNhatHanQuanTri(hanMoi: Long): Int

    /** Đọc đồng nhất toàn bộ các bảng trong một giao dịch SQLite. */
    @Transaction
    fun docToanBo(): BanChupRoom? {
        val trangThai = docTrangThai() ?: return null
        return BanChupRoom(
            trangThai = trangThai,
            cacMon = docTatCaMon(),
            cacQuan = docTatCaQuan(),
            cacTaiKhoan = docTatCaTaiKhoan(),
            cacDanhMuc = docTatCaDanhMuc(),
            cacThanhVien = docTatCaThanhVien(),
            cacYeuThich = docTatCaYeuThich(),
            cacLuotQuay = docTatCaLuotQuay(),
            cacDanhGia = docTatCaDanhGia(),
            cacBaiChiaSe = docTatCaBaiChiaSe(),
            cacCuocBinhChon = docTatCaCuocBinhChon(),
            cacLoiMoi = docTatCaLoiMoi()
        )
    }

    /** Ghi đồng bộ toàn bộ dữ liệu vào SQLite trong một giao dịch nguyên tử. */
    @Transaction
    fun ghiToanBo(banChup: BanChupRoom) {
        chenTrangThai(banChup.trangThai)
        xoaHetMon(); if (banChup.cacMon.isNotEmpty()) chenMon(banChup.cacMon)
        xoaHetQuan(); if (banChup.cacQuan.isNotEmpty()) chenQuan(banChup.cacQuan)
        xoaHetTaiKhoan(); if (banChup.cacTaiKhoan.isNotEmpty()) chenTaiKhoan(banChup.cacTaiKhoan)
        xoaHetDanhMuc(); if (banChup.cacDanhMuc.isNotEmpty()) chenDanhMuc(banChup.cacDanhMuc)
        xoaHetThanhVien(); if (banChup.cacThanhVien.isNotEmpty()) chenThanhVien(banChup.cacThanhVien)
        xoaHetYeuThich(); if (banChup.cacYeuThich.isNotEmpty()) chenYeuThich(banChup.cacYeuThich)
        xoaHetLuotQuay(); if (banChup.cacLuotQuay.isNotEmpty()) chenLuotQuay(banChup.cacLuotQuay)
        xoaHetDanhGia(); if (banChup.cacDanhGia.isNotEmpty()) chenDanhGia(banChup.cacDanhGia)
        xoaHetBaiChiaSe(); if (banChup.cacBaiChiaSe.isNotEmpty()) chenBaiChiaSe(banChup.cacBaiChiaSe)
        xoaHetCuocBinhChon(); if (banChup.cacCuocBinhChon.isNotEmpty()) chenCuocBinhChon(banChup.cacCuocBinhChon)
        xoaHetLoiMoi(); if (banChup.cacLoiMoi.isNotEmpty()) chenLoiMoi(banChup.cacLoiMoi)
    }

    /** Lưu hạn phiên quản trị (tạo dòng trạng thái nếu chưa tồn tại). */
    @Transaction
    fun luuHanQuanTriAnToan(hanMoi: Long) {
        if (capNhatHanQuanTri(hanMoi) == 0) {
            chenTrangThai(TrangThaiHeThongEntity(id = 1, hanQuanTri = hanMoi))
        }
    }
}
