package vn.homnayangi.app.data

import vn.homnayangi.app.model.DuLieuUngDung

/** Hợp đồng lưu trữ để repository có thể kiểm thử bằng nguồn trong bộ nhớ. */
interface NguonLuuDuLieu {
    fun docDuLieu(): DuLieuUngDung?
    fun luuDuLieu(duLieu: DuLieuUngDung)
    fun docHanQuanTri(): Long
    fun luuHanQuanTri(thoiDiem: Long)
}
