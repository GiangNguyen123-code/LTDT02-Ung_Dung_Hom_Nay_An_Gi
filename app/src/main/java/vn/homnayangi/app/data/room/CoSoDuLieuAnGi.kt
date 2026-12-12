package vn.homnayangi.app.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        TrangThaiHeThongEntity::class,
        MonAnEntity::class,
        QuanAnEntity::class,
        TaiKhoanEntity::class,
        DanhMucEntity::class,
        ThanhVienEntity::class,
        YeuThichEntity::class,
        LuotQuayEntity::class,
        DanhGiaEntity::class,
        BaiChiaSeEntity::class,
        CuocBinhChonEntity::class,
        LoiMoiKetBanEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(BoChuyenDoiRoom::class)
abstract class CoSoDuLieuAnGi : RoomDatabase() {
    abstract fun anGiDao(): AnGiDao

    companion object {
        const val TEN_CSDL = "hom_nay_an_gi.db"

        @Volatile
        private var theHien: CoSoDuLieuAnGi? = null

        /** Khởi tạo singleton RoomDatabase cho toàn ứng dụng. */
        fun layCoSoDuLieu(nguCanh: Context): CoSoDuLieuAnGi =
            theHien ?: synchronized(this) {
                theHien ?: Room.databaseBuilder(
                    nguCanh.applicationContext,
                    CoSoDuLieuAnGi::class.java,
                    TEN_CSDL
                )
                    // Chỉ dùng cho lần đọc khởi tạo ban đầu; mọi lượt ghi đều chạy trên luồng nền riêng.
                    .allowMainThreadQueries()
                    .build()
                    .also { theHien = it }
            }
    }
}
