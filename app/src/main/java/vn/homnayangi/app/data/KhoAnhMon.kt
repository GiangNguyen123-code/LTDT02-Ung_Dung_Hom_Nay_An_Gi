package vn.homnayangi.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import java.util.UUID
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

class KhoAnhMon(private val nguCanh: Context) {
    private val thuMuc = File(nguCanh.filesDir, "dish_photos")
    private val boDem = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(khoa: String, giaTri: Bitmap) = giaTri.byteCount
    }

    /** Đọc ảnh đã nhập và giữ ảnh giải mã trong bộ đệm. */
    fun docAnh(ten: String, anhDayDu: Boolean): Bitmap? {
        val khoa = ten + if (anhDayDu) "/full" else "/thumb"
        boDem.get(khoa)?.let { return it }
        val tuyChon = BitmapFactory.Options().apply { inSampleSize = if (anhDayDu) 1 else 4 }
        return BitmapFactory.decodeFile(File(thuMuc, ten).absolutePath, tuyChon)?.also { boDem.put(khoa, it) }
    }

    /** Thu nhỏ ảnh người dùng chọn và lưu vào thư mục ảnh của ứng dụng. */
    fun nhapAnh(uri: Uri): String {
        val anhBitmap = if (Build.VERSION.SDK_INT >= 28) {
            val nguon = ImageDecoder.createSource(nguCanh.contentResolver, uri)
            ImageDecoder.decodeBitmap(nguon) { boGiaiMa, thongTin, _ ->
                val canhLonNhat = max(thongTin.size.width, thongTin.size.height)
                val tiLe = (1_080f / canhLonNhat).coerceAtMost(1f)
                boGiaiMa.setTargetSize((thongTin.size.width * tiLe).roundToInt().coerceAtLeast(1),
                    (thongTin.size.height * tiLe).roundToInt().coerceAtLeast(1))
                boGiaiMa.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val kichThuoc = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            nguCanh.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, kichThuoc) }
            var mau = 1
            while (max(kichThuoc.outWidth, kichThuoc.outHeight) / mau > 1_500) mau *= 2
            val tuyChon = BitmapFactory.Options().apply { inSampleSize = mau }
            nguCanh.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, tuyChon) }
                ?: error("Tệp ảnh không đọc được.")
        }
        check(thuMuc.isDirectory || thuMuc.mkdirs())
        val ten = UUID.randomUUID().toString() + ".jpg"
        val noiLuu = File(thuMuc, ten)
        try {
            noiLuu.outputStream().use { check(anhBitmap.compress(Bitmap.CompressFormat.JPEG, 88, it)) }
        } catch (loi: Exception) {
            noiLuu.delete()
            throw loi
        } finally {
            anhBitmap.recycle()
        }
        return ten
    }

    /** Xóa tệp ảnh cùng các bản đã giải mã trong bộ đệm. */
    fun xoaAnh(ten: String?) {
        if (ten == null) return
        boDem.remove(ten + "/full")
        boDem.remove(ten + "/thumb")
        File(thuMuc, ten).delete()
    }
}
