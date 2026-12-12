package vn.homnayangi.app.repository

import vn.homnayangi.app.data.NguonLuuDuLieu
import vn.homnayangi.app.data.DuLieuMau
import vn.homnayangi.app.model.*

import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import java.util.Base64
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class KhoUngDung(private val boLuu: NguonLuuDuLieu) {
    val duLieu = boLuu.docDuLieu() ?: DuLieuMau.tao()
    var thoiTiet: ThoiTiet = ThoiTiet.BAT_KY
    val taiKhoan: TaiKhoan?
        get() = duLieu.cacTaiKhoan.firstOrNull { it.id == duLieu.idTaiKhoanDangDung && !it.daKhoa }
    val idThanhVien: String get() = taiKhoan?.id ?: KHACH
    val thanhVien: DuLieuThanhVien get() = duLieu.cacThanhVien.getOrPut(idThanhVien) { DuLieuThanhVien() }

    init {
        if (duLieu.phienBanDuLieu < 1) {
            duLieu.cacMon.replaceAll {
                if (it.trangThai == TrangThaiMon.CHO_DUYET && it.chuSoHuu != null) it.copy(trangThai = TrangThaiMon.RIENG_TU) else it
            }
            duLieu.phienBanDuLieu = 1
            luu()
        }
        if (duLieu.phienBanDuLieu < 2) {
            duLieu.cacBaiChiaSe.replaceAll { bai ->
                bai.copy(nguoiNhan = bai.nguoiNhan.map { giaTri ->
                    duLieu.cacTaiKhoan.firstOrNull { it.email.equals(giaTri, true) }?.id ?: giaTri
                }.distinct())
            }
            duLieu.phienBanDuLieu = 2
            luu()
        }

    }

    /** Xóa phiên đăng nhập khi mở app mới; không xóa dữ liệu của các tài khoản. */
    fun batDauPhienMoi() {
        //duLieu.idTaiKhoanDangDung = null
        thoatQuanTri()
        //luu()
    }

    /** Ghi dữ liệu hiện tại vào bộ nhớ cục bộ. */
    fun luu() {
        boLuu.luuDuLieu(duLieu)
    }

    /** Tìm một món bằng mã định danh. */
    fun timMon(id: String?) = duLieu.cacMon.firstOrNull { it.id == id }
    /** Tìm một quán bằng mã định danh. */
    fun timQuan(id: String?) = duLieu.cacQuan.firstOrNull { it.id == id }
    /** Lấy món công khai và món riêng của tài khoản đang dùng. */
    fun monDuocXem(): List<MonAn> = duLieu.cacMon.filter {
        it.trangThai == TrangThaiMon.DANG_HIEN || it.trangThai == TrangThaiMon.RIENG_TU && taiKhoan != null && it.chuSoHuu == idThanhVien
    }

    /** Tính điểm món từ điểm gốc và các đánh giá đã được công bố. */
    fun tinhSao(mon: MonAn): Double {
        val danhGia = duLieu.danhGia.filter { it.idMon == mon.id && it.trangThai != TrangThaiDanhGia.CHO_DUYET }
        if (danhGia.isEmpty()) return mon.diemSao
        val dem = if (mon.diemSao > 0) 12 else 0
        return (mon.diemSao * dem + danhGia.sumOf { it.soSao }) / (dem + danhGia.size)
    }

    /** Thêm hoặc bỏ món khỏi danh sách yêu thích rồi lưu. */
    fun doiYeuThich(id: String): Boolean {
        if (taiKhoan == null || monDuocXem().none { it.id == id }) return false
        val daLuu = thanhVien.yeuThich
        val daThem = !daLuu.containsKey(id)
        if (daThem) daLuu[id] = System.currentTimeMillis() else daLuu.remove(id)
        luu()
        return daThem
    }

    /** Lưu món và chế độ của lượt quay mới vào lịch sử. */
    fun luuLuotQuay(mon: MonAn, cheDo: CheDoQuay): LuotQuay {
        val lichSu = thanhVien.lichSu
        val luotQuay = LuotQuay(taoId(), mon.id, mon.ten, mon.loaiMon, mon.gia, System.currentTimeMillis(), mon.idQuan, cheDo = cheDo)
        lichSu.add(0, luotQuay)
        luu()
        return luotQuay
    }

    /** Chuyển các lượt quay được chọn từ khách sang tài khoản đăng nhập. */
    fun nhapLuotQuayKhach(cacId: Set<String>) {
        if (taiKhoan == null || cacId.isEmpty()) return
        val khach = duLieu.cacThanhVien[KHACH] ?: return
        val cacMuc = khach.lichSu.filter { it.id in cacId }
        if (cacMuc.isEmpty()) return
        khach.lichSu.removeAll(cacMuc.toSet())
        thanhVien.lichSu.addAll(cacMuc.filterNot { muc -> thanhVien.lichSu.any { it.id == muc.id } })
        thanhVien.lichSu.sortByDescending { it.thoiDiem }
        luu()
    }

    /** Cập nhật món thay thế trong lượt quay chưa ghi nhận đã ăn. */
    fun chonMonThayThe(idLuot: String, mon: MonAn) {
        val viTriMuc = thanhVien.lichSu.indexOfFirst { it.id == idLuot && it.lucDaAn == null }
        if (viTriMuc < 0 || monDuocXem().none { it.id == mon.id }) return
        val cu = thanhVien.lichSu[viTriMuc]
        thanhVien.lichSu[viTriMuc] = cu.copy(
            idMon = mon.id, ten = mon.ten, gia = mon.gia, loaiMon = mon.loaiMon,
            idQuan = mon.idQuan, idMonQuay = cu.idMonQuay ?: cu.idMon
        )
        luu()
    }

    /** Ghi thời điểm đã ăn của một lượt quay. */
    fun danhDauDaAn(idLuot: String) {
        if (taiKhoan == null) return
        val lichSu = thanhVien.lichSu
        val viTriMuc = lichSu.indexOfFirst { it.id == idLuot }
        if (viTriMuc < 0) return
        val luotQuay = lichSu[viTriMuc]
        lichSu[viTriMuc] = luotQuay.copy(lucDaAn = luotQuay.lucDaAn ?: System.currentTimeMillis())
        luu()
    }

    /** Thêm món mới hoặc cập nhật món cùng mã định danh. */
    fun capNhatMon(mon: MonAn): MonAn {
        val ketQua = if (mon.id.isBlank()) mon.copy(id = taoId()) else mon
        val viTriMuc = duLieu.cacMon.indexOfFirst { it.id == ketQua.id }
        if (viTriMuc < 0) duLieu.cacMon.add(0, ketQua) else duLieu.cacMon[viTriMuc] = ketQua
        luu()
        return ketQua
    }

    /** Xóa món, đánh giá và mục yêu thích liên quan. */
    fun xoaMon(idMon: String) {
        duLieu.cacMon.removeAll { it.id == idMon }
        duLieu.danhGia.removeAll { it.idMon == idMon }
        duLieu.cacThanhVien.values.forEach { it.yeuThich.remove(idMon) }
        luu()
    }

    /** Cho phép thành viên tự xóa món riêng tư do chính mình tạo. */
    fun xoaMonRieng(idMon: String): Boolean {
        val taiKhoanToi = taiKhoan ?: return false
        val hopLe = duLieu.cacMon.any {
            it.id == idMon && it.chuSoHuu == taiKhoanToi.id && it.trangThai == TrangThaiMon.RIENG_TU
        }
        if (!hopLe) return false
        xoaMon(idMon)
        return true
    }

    /** Thêm hoặc cập nhật một quán theo mã định danh. */
    fun luuQuan(quan: QuanAn) {
        val viTriMuc = duLieu.cacQuan.indexOfFirst { it.id == quan.id }
        if (viTriMuc < 0) duLieu.cacQuan.add(quan) else duLieu.cacQuan[viTriMuc] = quan
        luu()
    }

    /** Xóa quán và bỏ liên kết từ các món thuộc quán đó. */
    fun xoaQuan(idQuan: String) {
        duLieu.cacQuan.removeAll { it.id == idQuan }
        duLieu.cacMon.replaceAll { if (it.idQuan == idQuan) it.copy(idQuan = "") else it }
        luu()
    }

    /** Đổi tên loại món trong danh mục, khẩu vị và lịch sử. */
    fun doiTenLoai(cu: String, ten: String) {
        val viTri = duLieu.cacLoai.indexOf(cu)
        if (viTri < 0) return
        duLieu.cacLoai[viTri] = ten
        duLieu.cacMon.replaceAll { if (it.loaiMon == cu) it.copy(loaiMon = ten) else it }
        duLieu.cacTaiKhoan.replaceAll { if (cu in it.khauVi) it.copy(khauVi = it.khauVi - cu + ten) else it }
        duLieu.cacThanhVien.values.forEach { thanhVien ->
            thanhVien.lichSu.replaceAll { if (it.loaiMon == cu) it.copy(loaiMon = ten) else it }
        }
        luu()
    }

    /** Đổi tên nhãn trong danh mục và các món có gắn nhãn đó. */
    fun doiTenNhan(cu: String, ten: String) {
        val viTri = duLieu.cacNhan.indexOf(cu)
        if (viTri < 0) return
        duLieu.cacNhan[viTri] = ten
        duLieu.cacMon.replaceAll { if (cu in it.cacNhan) it.copy(cacNhan = it.cacNhan - cu + ten) else it }
        luu()
    }

    /** Xóa danh mục chưa gắn món nào khi có quyền quản trị. */
    fun xoaLoai(loai: String): String? {
        if (!laQuanTri()) return "Cần quyền quản trị."
        if (loai !in duLieu.cacLoai) return null
        if (duLieu.cacLoai.size <= 1) return "Cần giữ lại ít nhất một danh mục."
        if (duLieu.cacMon.any { it.loaiMon == loai }) {
            return "Đang có món thuộc danh mục này. Hãy đổi danh mục của món trước khi xóa."
        }
        duLieu.cacLoai.remove(loai)
        duLieu.cacTaiKhoan.replaceAll { if (loai in it.khauVi) it.copy(khauVi = it.khauVi - loai) else it }
        luu()
        return null
    }

    /** Xóa nhãn khỏi hệ thống và gỡ nhãn đó khỏi các món ăn. */
    fun xoaNhan(nhan: String): Boolean {
        if (!laQuanTri()) return false
        if (!duLieu.cacNhan.remove(nhan)) return false
        duLieu.cacMon.replaceAll { if (nhan in it.cacNhan) it.copy(cacNhan = it.cacNhan - nhan) else it }
        luu()
        return true
    }

    /** Tạo dữ liệu hiển thị bạn bè từ một tài khoản. */
    private fun taoBanBe(taiKhoan: TaiKhoan): BanBe {
        val mau = DuLieuMau.banBe.firstOrNull { it.id == taiKhoan.id }
        return BanBe(taiKhoan.id, taiKhoan.ten, taiKhoan.email,
            mau?.hoatDong ?: "Tài khoản trên thiết bị này", daMoi = mau?.daMoi == true)
    }

    /** Lấy danh sách bạn đã kết nối với người đang đăng nhập. */
    fun banDaKetNoi(): List<BanBe> {
        val taiKhoanToi = taiKhoan ?: return emptyList()
        val laTaiKhoanMau = DuLieuMau.banBe.any { it.id == taiKhoanToi.id }
        return duLieu.cacTaiKhoan.filter { it.id != taiKhoanToi.id && !it.daKhoa }
            .map(::taoBanBe)
            .filter { nguoiBan ->
                nguoiBan.id in thanhVien.banDaDongY ||
                    laTaiKhoanMau && !nguoiBan.daMoi &&
                    nguoiBan.id !in thanhVien.banDaTuChoi &&
                    DuLieuMau.banBe.any { it.id == nguoiBan.id }
            }
    }

    /** Lấy các lời mời kết bạn đang chờ người dùng trả lời. */
    fun loiMoi(): List<BanBe> {
        val taiKhoanToi = taiKhoan ?: return emptyList()
        val daGuiLoiMoi = duLieu.cacLoiMoi.filter { it.idNguoiNhan == taiKhoanToi.id }.map { it.idNguoiGui }.toSet()
        val loiMoiMau = if (DuLieuMau.banBe.any { it.id == taiKhoanToi.id }) {
            DuLieuMau.banBe.filter { it.daMoi && it.id !in thanhVien.banDaTuChoi }.map { it.id }
        } else emptyList()
        return duLieu.cacTaiKhoan.filter {
            it.id != taiKhoanToi.id && !it.daKhoa && it.id !in thanhVien.banDaDongY &&
                (it.id in daGuiLoiMoi || it.id in loiMoiMau)
        }.map(::taoBanBe)
    }

    /** Lấy các lời mời kết bạn do người đang đăng nhập gửi đi và đang chờ đối phương chấp nhận. */
    fun loiMoiDaGui(): List<BanBe> {
        val taiKhoanToi = taiKhoan ?: return emptyList()
        val nguoiNhanIds = duLieu.cacLoiMoi
            .filter { it.idNguoiGui == taiKhoanToi.id }
            .map { it.idNguoiNhan }
            .toSet()
        return duLieu.cacTaiKhoan.filter {
            it.id != taiKhoanToi.id && !it.daKhoa && it.id in nguoiNhanIds
        }.map(::taoBanBe)
    }

    /** Thu hồi một lời mời kết bạn đã gửi. */
    fun huyLoiMoiDaGui(idNguoiNhan: String): Boolean {
        val taiKhoanToi = taiKhoan ?: return false
        val daXoa = duLieu.cacLoiMoi.removeAll { it.idNguoiGui == taiKhoanToi.id && it.idNguoiNhan == idNguoiNhan }
        if (daXoa) luu()
        return daXoa
    }

    /** Hủy kết bạn hai chiều giữa tài khoản hiện tại và người bạn đã chọn. */
    fun huyKetBan(idBan: String): Boolean {
        val taiKhoanToi = taiKhoan ?: return false
        if (banDaKetNoi().none { it.id == idBan }) return false
        thanhVien.banDaDongY.remove(idBan)
        val duLieuBan = duLieu.cacThanhVien.getOrPut(idBan) { DuLieuThanhVien() }
        duLieuBan.banDaDongY.remove(taiKhoanToi.id)
        if (DuLieuMau.banBe.any { it.id == taiKhoanToi.id } && DuLieuMau.banBe.any { it.id == idBan }) {
            thanhVien.banDaTuChoi.add(idBan)
            duLieuBan.banDaTuChoi.add(taiKhoanToi.id)
        }
        luu()
        return true
    }

    /** Kiểm tra ID tài khoản, chặn tự kết bạn và lời mời trùng. */
    fun ketBanBangId(idTaiKhoan: String): String? {
        val taiKhoanToi = taiKhoan ?: return "Hãy đăng nhập để thêm bạn."
        val dich = duLieu.cacTaiKhoan.firstOrNull { !it.daKhoa && it.id.equals(idTaiKhoan.trim(), true) }
            ?: return "Không tìm thấy tài khoản có ID này trên thiết bị."
        if (dich.id == taiKhoanToi.id) return "Bạn không thể kết bạn với chính mình."
        if (banDaKetNoi().any { it.id == dich.id }) return "Hai bạn đã kết bạn."
        if (duLieu.cacLoiMoi.any { it.idNguoiGui == taiKhoanToi.id && it.idNguoiNhan == dich.id }) {
            return "Lời mời này đang chờ chấp nhận."
        }
        if (duLieu.cacLoiMoi.any { it.idNguoiGui == dich.id && it.idNguoiNhan == taiKhoanToi.id }) {
            return "Bạn này đã gửi lời mời. Hãy mở mục Lời mời."
        }
        duLieu.cacLoiMoi.add(LoiMoiKetBan(taiKhoanToi.id, dich.id))
        luu()
        return null
    }

    /** Lưu quyết định đồng ý hoặc từ chối lời mời kết bạn. */
    fun traLoiLoiMoi(id: String, dongY: Boolean) {
        val taiKhoanToi = taiKhoan ?: return
        if (loiMoi().none { it.id == id }) return
        duLieu.cacLoiMoi.removeAll { it.idNguoiGui == id && it.idNguoiNhan == taiKhoanToi.id }
        if (dongY) {
            thanhVien.banDaDongY.add(id)
            thanhVien.banDaTuChoi.remove(id)
            val duLieuBan = duLieu.cacThanhVien.getOrPut(id) { DuLieuThanhVien() }
            duLieuBan.banDaDongY.add(taiKhoanToi.id)
            duLieuBan.banDaTuChoi.remove(taiKhoanToi.id)
        } else {
            thanhVien.banDaTuChoi.add(id)
        }
        luu()
    }

    /** Lấy các cuộc bình chọn mà người dùng tham gia. */
    fun cuocBinhChonCuaToi(): List<CuocBinhChon> {
        val taiKhoanToi = taiKhoan ?: return emptyList()
        return duLieu.cacCuocBinhChon.filter { taiKhoanToi.id in it.nguoiThamGia }
    }

    /** Lưu cuộc bình chọn 15 phút cho các món công khai đã chọn. */
    fun taoBinhChon(tieuDe: String, cacIdBan: Set<String>, cacIdMon: Set<String>, nhieuLuaChon: Boolean): CuocBinhChon? {
        val taiKhoanToi = taiKhoan ?: return null
        val banBe = banDaKetNoi().map { it.id }.toSet()
        if (tieuDe.isBlank() || cacIdBan.isEmpty() || !banBe.containsAll(cacIdBan)) return null
        val cacMon = duLieu.cacMon.filter { it.id in cacIdMon && it.trangThai == TrangThaiMon.DANG_HIEN }
        if (cacMon.size < 2 || cacMon.size != cacIdMon.size) return null
        val binhChon = CuocBinhChon(taoId(), tieuDe.trim(), taiKhoanToi.id, cacIdBan + taiKhoanToi.id,
            cacMon.map { MonBinhChon(it.id, it.ten, it.gia, it.khauPhan) },
            nhieuLuaChon, System.currentTimeMillis() + 15 * 60_000L)
        duLieu.cacCuocBinhChon.add(0, binhChon)
        luu()
        return binhChon
    }

    /** Ghi hoặc bỏ phiếu của tài khoản trong cuộc bình chọn còn mở. */
    fun boPhieu(idBinhChon: String, daChon: Set<String>): Boolean {
        val taiKhoanToi = taiKhoan ?: return false
        val viTriMuc = duLieu.cacCuocBinhChon.indexOfFirst { it.id == idBinhChon && taiKhoanToi.id in it.nguoiThamGia }
        val binhChon = duLieu.cacCuocBinhChon.getOrNull(viTriMuc) ?: return false
        if (!binhChon.dangMo() || !binhChon.choChonNhieu && daChon.size > 1) return false
        if (!binhChon.cacMon.map { it.id }.containsAll(daChon)) return false
        val phieuChon = if (daChon.isEmpty()) binhChon.phieuChon - taiKhoanToi.id else binhChon.phieuChon + (taiKhoanToi.id to daChon.toSet())
        duLieu.cacCuocBinhChon[viTriMuc] = binhChon.copy(phieuChon = phieuChon)
        luu()
        return true
    }

    /** Ghi món thắng khi người tạo chốt một món đang dẫn đầu. */
    fun chotBinhChon(idBinhChon: String, idMonThang: String): Boolean {
        val taiKhoanToi = taiKhoan ?: return false
        val viTriMuc = duLieu.cacCuocBinhChon.indexOfFirst { it.id == idBinhChon && it.idNguoiTao == taiKhoanToi.id }
        val binhChon = duLieu.cacCuocBinhChon.getOrNull(viTriMuc) ?: return false
        if (binhChon.idMonThang != null || binhChon.cacMonDanDau().none { it.id == idMonThang }) return false
        duLieu.cacCuocBinhChon[viTriMuc] = binhChon.copy(idMonThang = idMonThang)
        luu()
        return true
    }

    /** Xóa cuộc bình chọn do chính người đang đăng nhập tạo. */
    fun xoaBinhChon(idBinhChon: String): Boolean {
        val taiKhoanToi = taiKhoan ?: return false
        val daXoa = duLieu.cacCuocBinhChon.removeAll { it.id == idBinhChon && it.idNguoiTao == taiKhoanToi.id }
        if (daXoa) luu()
        return daXoa
    }

    /** Hợp nhất dữ liệu bạn bè, lời mời, chia sẻ và bình chọn từ Firebase vào bộ nhớ & Room. */
    fun dongBoTuCloud(idToi: String, duLieuCloud: DuLieuBanBeCloud) {
        val lucNay = System.currentTimeMillis()
        for (hoSo in duLieuCloud.hoSoBan) {
            if (hoSo.id.isBlank() || hoSo.id == idToi) continue
            val viTri = duLieu.cacTaiKhoan.indexOfFirst { it.id == hoSo.id }
            if (viTri < 0) {
                duLieu.cacTaiKhoan.add(
                    TaiKhoan(
                        id = hoSo.id,
                        ten = hoSo.ten.ifBlank { hoSo.id },
                        email = hoSo.email,
                        ngayThamGia = lucNay,
                        daKhoa = hoSo.daKhoa
                    )
                )
            } else {
                val cu = duLieu.cacTaiKhoan[viTri]
                duLieu.cacTaiKhoan[viTri] = cu.copy(
                    ten = hoSo.ten.ifBlank { cu.ten },
                    email = hoSo.email.ifBlank { cu.email },
                    daKhoa = hoSo.daKhoa
                )
            }
        }

        val thanhVienToi = duLieu.cacThanhVien.getOrPut(idToi) { DuLieuThanhVien() }
        val banCloud = duLieuCloud.quanHe
            .filter { it.daChapNhan }
            .mapNotNull { it.idNguoiKia(idToi) }
            .toSet()
        thanhVienToi.banDaDongY.clear()
        thanhVienToi.banDaDongY.addAll(banCloud)
        thanhVienToi.banDaTuChoi.removeAll(banCloud)

        duLieu.cacLoiMoi.removeAll { it.idNguoiGui == idToi || it.idNguoiNhan == idToi }
        duLieuCloud.quanHe
            .filter { !it.daChapNhan }
            .forEach { qh ->
                if (duLieu.cacLoiMoi.none { it.idNguoiGui == qh.idNguoiGui && it.idNguoiNhan == qh.idNguoiNhan }) {
                    duLieu.cacLoiMoi.add(LoiMoiKetBan(qh.idNguoiGui, qh.idNguoiNhan))
                }
            }

        duLieu.cacBaiChiaSe.removeAll { it.idNguoiViet == idToi || idToi in it.nguoiNhan }
        duLieu.cacBaiChiaSe.addAll(0, duLieuCloud.baiChiaSe.sortedByDescending { it.thoiDiem })
        duLieu.cacBaiChiaSe.sortByDescending { it.thoiDiem }

        duLieu.cacCuocBinhChon.removeAll { idToi in it.nguoiThamGia }
        duLieu.cacCuocBinhChon.addAll(0, duLieuCloud.cuocBinhChon.sortedByDescending { it.lucHetHan })

        luu()
    }

    /** Lưu món chia sẻ và nội dung gửi cho bạn bè đã kết nối. */
    fun chiaSe(mon: MonAn, banBe: List<BanBe>, tinNhan: String, idLuotQuay: String? = null): BaiChiaSe? {
        val taiKhoanToi = taiKhoan ?: return null
        if (mon.trangThai != TrangThaiMon.DANG_HIEN || banBe.isEmpty()) return null
        val danhBa = banDaKetNoi().map { it.id }.toSet()
        if (banBe.any { it.id !in danhBa }) return null
        if (idLuotQuay != null && thanhVien.lichSu.none { it.id == idLuotQuay && it.idMon == mon.id }) return null
        val banGhi = BaiChiaSe(taoId(), mon.id, mon.ten, taiKhoanToi.id, taiKhoanToi.ten,
            banBe.map { it.id }.distinct(), tinNhan.trim(), System.currentTimeMillis(), idLuotQuay)
        duLieu.cacBaiChiaSe.add(0, banGhi)
        luu()
        return banGhi
    }

    /** Lấy các món người khác gửi đến tài khoản. */
    fun hopThuDen() = duLieu.cacBaiChiaSe.filter { taiKhoan != null && idThanhVien in it.nguoiNhan }
    /** Lấy các món tài khoản đã gửi cho người khác. */
    fun hopThuGui() = duLieu.cacBaiChiaSe.filter { it.idNguoiViet == idThanhVien }

    /** Lịch sử gửi và nhận chỉ giữa tài khoản hiện tại với người bạn đã kết nối. */
    fun lichSuChiaSeVoiBan(idBan: String): List<BaiChiaSe> {
        val idToi = taiKhoan?.id ?: return emptyList()
        if (banDaKetNoi().none { it.id == idBan }) return emptyList()
        return duLieu.cacBaiChiaSe.filter {
            it.idNguoiViet == idToi && idBan in it.nguoiNhan ||
                it.idNguoiViet == idBan && idToi in it.nguoiNhan
        }.sortedByDescending { it.thoiDiem }
    }

    fun capNhatTuyChon(tuyChon: TuyChon) { thanhVien.tuyChon = tuyChon; luu() }
    fun hoanTatChaoMung() { duLieu.daChaoMung = true; luu() }
    fun themDanhMuc(laNhan: Boolean, ten: String) {
        (if (laNhan) duLieu.cacNhan else duLieu.cacLoai).add(ten)
        luu()
    }

    /** Ghi đánh giá mới hoặc thay nội dung đánh giá trước của người dùng. */
    fun luuDanhGia(mon: MonAn, soSao: Int, noiDung: String) {
        val taiKhoanToi = taiKhoan ?: return
        if (soSao !in 1..5 || this.timMon(mon.id)?.trangThai != TrangThaiMon.DANG_HIEN) return
        val truocDo = duLieu.danhGia.firstOrNull { it.idMon == mon.id && it.idNguoiViet == taiKhoanToi.id }
        duLieu.danhGia.removeAll { it.idMon == mon.id && it.idNguoiViet == taiKhoanToi.id }
        val trangThai = if (truocDo?.trangThai == TrangThaiDanhGia.BI_BAO_CAO) TrangThaiDanhGia.BI_BAO_CAO else TrangThaiDanhGia.DA_DANG
        duLieu.danhGia.add(0, DanhGia(truocDo?.id ?: taoId(), mon.id, taiKhoanToi.id, taiKhoanToi.ten, soSao, noiDung, trangThai))
        luu()
    }

    /** Đánh dấu đánh giá của người khác là bị báo cáo. */
    fun baoCaoDanhGia(id: String) {
        val taiKhoanToi = taiKhoan ?: return
        val viTriMuc = duLieu.danhGia.indexOfFirst {
            it.id == id && it.idNguoiViet != taiKhoanToi.id && it.trangThai == TrangThaiDanhGia.DA_DANG
        }
        if (viTriMuc < 0) return
        duLieu.danhGia[viTriMuc] = duLieu.danhGia[viTriMuc].copy(trangThai = TrangThaiDanhGia.BI_BAO_CAO)
        luu()
    }

    /** Công bố lại đánh giá khi quản trị viên duyệt. */
    fun duyetDanhGia(id: String) {
        if (!laQuanTri()) return
        duLieu.danhGia.replaceAll { if (it.id == id) it.copy(trangThai = TrangThaiDanhGia.DA_DANG) else it }
        luu()
    }

    /** Xóa đánh giá (kể cả đã đăng) khi đang có quyền quản trị. */
    fun xoaDanhGia(id: String) {
        if (!laQuanTri()) return
        duLieu.danhGia.removeAll { it.id == id }
        luu()
    }

    /** Xác thực tài khoản và lưu phiên đăng nhập trên thiết bị. */
    fun dangNhap(email: String, matKhau: String): String? {
        val giaTri = duLieu.cacTaiKhoan.firstOrNull { it.email.equals(email.trim(), true) }
            ?: return "Email hoặc mật khẩu chưa đúng."
        if (!kiemTraMatKhau(giaTri, matKhau)) return "Email hoặc mật khẩu chưa đúng."
        if (giaTri.daKhoa) return "Tài khoản đang bị khóa."
        capNhatTaiKhoan(giaTri.copy(lanDangNhap = System.currentTimeMillis()))
        duLieu.idTaiKhoanDangDung = giaTri.id
        luu()
        return null
    }

    /** Tạo tài khoản, đăng nhập và trả mã khôi phục cho người dùng. */
    fun dangKy(ten: String, email: String, matKhau: String): String? {
        val emailChuan = email.trim().lowercase(tiengViet)
        if (emailChuan == EMAIL_QUAN_TRI || duLieu.cacTaiKhoan.any { it.email == emailChuan }) return null

        val maKhoiPhuc = UUID.randomUUID().toString().take(8).uppercase()
        val lucNay = System.currentTimeMillis()
        val idMoi = taoIdTaiKhoan()
        val giaTri = TaiKhoan(idMoi, ten.trim(), emailChuan, lucNay, bamBiMat(matKhau), bamBiMat(maKhoiPhuc), lanDangNhap = lucNay)
        duLieu.cacTaiKhoan.add(giaTri)
        duLieu.idTaiKhoanDangDung = giaTri.id
        luu()
        return maKhoiPhuc
    }

    /** Tạo mã ID tài khoản ngắn gọn, duy nhất để người dùng dễ chia sẻ kết bạn. */
    private fun taoIdTaiKhoan(): String {
        repeat(10) {
            val ungVien = "u_" + UUID.randomUUID().toString().replace("-", "").take(8)
            if (duLieu.cacTaiKhoan.none { it.id.equals(ungVien, true) }) return ungVien
        }
        return taoId()
    }

    /** Kiểm tra mã khôi phục rồi cập nhật mật khẩu. */
    fun datLaiMatKhau(email: String, maKhoiPhuc: String, matKhauMoi: String): Boolean {
        val giaTri = duLieu.cacTaiKhoan.firstOrNull { it.email.equals(email.trim(), true) } ?: return false
        val noiDung = maKhoiPhuc.trim().uppercase()
        val hopLe = giaTri.maKhoiPhuc?.let { khop(noiDung, it) } ?: (giaTri.id == "nguyen_an" && noiDung == MA_KHOI_PHUC_MAU)
        if (!hopLe || giaTri.daKhoa) return false
        capNhatTaiKhoan(giaTri.copy(matKhau = bamBiMat(matKhauMoi)))
        return true
    }

    /** Đổi mật khẩu cho tài khoản đang đăng nhập sau khi xác nhận mật khẩu hiện tại. */
    fun doiMatKhau(matKhauCu: String, matKhauMoi: String): String? {
        val taiKhoanToi = taiKhoan ?: return "Hãy đăng nhập để đổi mật khẩu."
        if (!kiemTraMatKhau(taiKhoanToi, matKhauCu)) return "Mật khẩu hiện tại chưa đúng."
        if (matKhauMoi.length < 6) return "Nhập mật khẩu mới ít nhất 6 ký tự."
        if (matKhauMoi == matKhauCu) return "Mật khẩu mới cần khác mật khẩu hiện tại."
        capNhatTaiKhoan(taiKhoanToi.copy(matKhau = bamBiMat(matKhauMoi)))
        return null
    }

    /** Lưu thay đổi hồ sơ và hết phiên hiện hành nếu tài khoản bị khóa. */
    fun capNhatTaiKhoan(taiKhoan: TaiKhoan) {
        val viTriMuc = duLieu.cacTaiKhoan.indexOfFirst { it.id == taiKhoan.id }
        if (viTriMuc < 0) return
        duLieu.cacTaiKhoan[viTriMuc] = taiKhoan
        if (taiKhoan.daKhoa && duLieu.idTaiKhoanDangDung == taiKhoan.id) duLieu.idTaiKhoanDangDung = null
        luu()
    }

    /** Xóa tài khoản và xử lý dữ liệu liên quan trong kho cục bộ. */
    fun xoaTaiKhoan(id: String) {
        duLieu.cacTaiKhoan.removeAll { it.id == id }
        duLieu.cacThanhVien.remove(id)
        duLieu.cacLoiMoi.removeAll { it.idNguoiGui == id || it.idNguoiNhan == id }
        duLieu.cacThanhVien.values.forEach { it.banDaDongY.remove(id); it.banDaTuChoi.remove(id) }
        duLieu.cacCuocBinhChon.removeAll { it.idNguoiTao == id }
        duLieu.cacCuocBinhChon.replaceAll { it.copy(nguoiThamGia = it.nguoiThamGia - id, phieuChon = it.phieuChon - id) }
        duLieu.danhGia.removeAll { it.idNguoiViet == id }
        duLieu.cacBaiChiaSe.removeAll { it.idNguoiViet == id }
        val monDaXoa = duLieu.cacMon.filter { it.chuSoHuu == id && it.trangThai != TrangThaiMon.DANG_HIEN }.map { it.id }.toSet()
        duLieu.cacMon.removeAll { it.id in monDaXoa }
        duLieu.danhGia.removeAll { it.idMon in monDaXoa }
        duLieu.cacThanhVien.values.forEach { thanhVien -> thanhVien.yeuThich.keys.removeAll(monDaXoa) }
        duLieu.cacMon.replaceAll { if (it.chuSoHuu == id) it.copy(chuSoHuu = null) else it }
        if (duLieu.idTaiKhoanDangDung == id) duLieu.idTaiKhoanDangDung = null
        luu()
    }

    /** Kiểm tra dữ liệu của khách có món riêng hoặc mục yêu thích để nhập. */
    fun coDuLieuKhach(): Boolean = duLieu.cacThanhVien[KHACH]?.yeuThich?.isNotEmpty() == true ||
        duLieu.cacMon.any { it.chuSoHuu == KHACH && it.trangThai == TrangThaiMon.RIENG_TU }

    /** Chuyển món riêng và mục yêu thích của khách sang tài khoản. */
    fun nhapDuLieuKhach() {
        val taiKhoanToi = taiKhoan ?: return
        val cu = duLieu.cacThanhVien[KHACH]
        cu?.yeuThich?.forEach { (idMon, thoiGian) -> thanhVien.yeuThich.putIfAbsent(idMon, thoiGian) }
        cu?.yeuThich?.clear()
        duLieu.cacMon.replaceAll {
            if (it.chuSoHuu == KHACH && it.trangThai == TrangThaiMon.RIENG_TU) it.copy(chuSoHuu = taiKhoanToi.id) else it
        }
        luu()
    }

    /** Kết thúc phiên người dùng đang hoạt động. */
    fun dangXuat() {
        duLieu.idTaiKhoanDangDung = null
        luu()
    }

    /** Xác thực quản trị và lưu thời hạn phiên nếu được chọn ghi nhớ. */
    fun dangNhapQuanTri(email: String, matKhau: String, ghiNho: Boolean): Boolean {
        if (!email.trim().equals(EMAIL_QUAN_TRI, true) || matKhau != MAT_KHAU_QUAN_TRI) return false
        hanQuanTri = System.currentTimeMillis() + THOI_HAN_QUAN_TRI
        boLuu.luuHanQuanTri(if (ghiNho) hanQuanTri else 0L)
        return true
    }

    /** Kiểm tra phiên quản trị còn hiệu lực. */
    fun laQuanTri(): Boolean = maxOf(hanQuanTri, boLuu.docHanQuanTri()) > System.currentTimeMillis()

    /** Gia hạn phiên quản trị đang hoạt động. */
    fun giaHanQuanTri() {
        if (!laQuanTri()) return
        val lucNay = System.currentTimeMillis()
        if (maxOf(hanQuanTri, boLuu.docHanQuanTri()) - lucNay > THOI_HAN_QUAN_TRI - 15_000L) return
        hanQuanTri = lucNay + THOI_HAN_QUAN_TRI
        if (boLuu.docHanQuanTri() > 0L) boLuu.luuHanQuanTri(hanQuanTri)
    }

    /** Kết thúc phiên quản trị hiện hành và phiên đã ghi nhớ. */
    fun thoatQuanTri() {
        hanQuanTri = 0L
        boLuu.luuHanQuanTri(0L)
    }

    /** Gợi ý bữa trưa và tối trong tuần theo khẩu vị, ngân sách và điểm sao. */
    fun taoLichAn(ngayDauTuan: LocalDate): LichAnTuan? {
        val monPhuHop = GoiYMon.hopKhauVi(monDuocXem(), thanhVien.tuyChon)
        val tuyChon = thanhVien.tuyChon
        val monVuaTuiTien = monPhuHop.filter {
            it.gia in tuyChon.giaThapNhat..tuyChon.giaCaoNhat && tinhSao(it) >= tuyChon.saoToiThieu
        }
        if (monVuaTuiTien.isEmpty()) return null

        val cacId = mutableListOf<String>()
        repeat(14) { oTrongLich ->
            val buaUuTien = if (oTrongLich % 2 == 0) "Trưa" else "Tối"
            val monTheoBua = monVuaTuiTien.filter { buaUuTien in it.cacBua }
            val luaChon = monTheoBua.filter { it.id != cacId.lastOrNull() }.ifEmpty { monTheoBua }
            cacId.add(luaChon.randomOrNull()?.id.orEmpty())
        }
        if (cacId.all { it.isEmpty() }) return null
        return LichAnTuan(ngayDauTuan.toString(), cacId).also {
            thanhVien.lichAn = it
            luu()
        }
    }

    /** Xác thực mật khẩu đã lưu hoặc mật khẩu của tài khoản mẫu. */
    private fun kiemTraMatKhau(taiKhoan: TaiKhoan, matKhau: String): Boolean {
        taiKhoan.matKhau?.let { return khop(matKhau, it) }
        val mau = if (taiKhoan.id == "nguyen_an") MAT_KHAU_MAU else MAT_KHAU_BAN_MAU
        return matKhau == mau
    }

    companion object {
        const val KHACH = "guest"
        const val EMAIL_MAU = ThongTinMau.EMAIL_MAU
        const val MAT_KHAU_MAU = ThongTinMau.MAT_KHAU_MAU
        const val MA_KHOI_PHUC_MAU = "ANDEMO26"
        const val MAT_KHAU_BAN_MAU = "BanBe123!"
        const val EMAIL_QUAN_TRI = ThongTinMau.EMAIL_QUAN_TRI
        const val MAT_KHAU_QUAN_TRI = ThongTinMau.MAT_KHAU_QUAN_TRI
        private const val THOI_HAN_QUAN_TRI = 30 * 60 * 1_000L
        private var hanQuanTri = 0L
        private val boNgauNhien = SecureRandom()

        /** Tạo mã định danh mới cho một mục dữ liệu. */
        fun taoId(): String = UUID.randomUUID().toString()

        /** Tạo chuỗi băm có muối bằng PBKDF2 để lưu thông tin xác thực. */
        private fun bamBiMat(matKhau: String, muoiBam: ByteArray = ByteArray(16).also(boNgauNhien::nextBytes)): String {
            val thamSoBam = PBEKeySpec(matKhau.toCharArray(), muoiBam, 80_000, 256)
            val maBam = try {
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(thamSoBam).encoded
            } finally {
                thamSoBam.clearPassword()
            }
            return Base64.getEncoder().encodeToString(muoiBam) + "." + Base64.getEncoder().encodeToString(maBam)
        }

        /** So sánh thông tin nhập với giá trị băm đã lưu. */
        private fun khop(giaTri: String, chuoiDaBam: String): Boolean = runCatching {
            val muoiBam = Base64.getDecoder().decode(chuoiDaBam.substringBefore('.'))
            MessageDigest.isEqual(chuoiDaBam.toByteArray(), bamBiMat(giaTri, muoiBam).toByteArray())
        }.getOrDefault(false)
    }
}
