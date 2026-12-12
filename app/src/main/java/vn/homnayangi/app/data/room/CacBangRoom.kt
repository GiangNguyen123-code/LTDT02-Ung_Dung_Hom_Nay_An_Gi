package vn.homnayangi.app.data.room

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import vn.homnayangi.app.model.*

@Entity(tableName = "trang_thai_he_thong")
data class TrangThaiHeThongEntity(
    @PrimaryKey val id: Int = 1,
    val daChaoMung: Boolean = false,
    val idTaiKhoanDangDung: String? = null,
    val phienBanDuLieu: Int = 0,
    val hanQuanTri: Long = 0L
)

@Entity(
    tableName = "mon_an",
    indices = [Index("loaiMon"), Index("trangThai")]
)
data class MonAnEntity(
    @PrimaryKey val id: String,
    val ten: String,
    val loaiMon: String,
    val gia: Int,
    val diemSao: Double,
    val idQuan: String,
    val soPhut: String,
    val xuatXu: String,
    val khauPhan: Int,
    val moTa: String,
    val nguyenLieu: List<String>,
    val chatGayDiUng: Set<String>,
    val thoiTiet: Set<ThoiTiet>,
    val cacBua: Set<String>,
    val cacNhan: Set<String>,
    val hinhMinhHoa: HinhMon,
    val anh: String?,
    val nangLuong: Int?,
    val chuSoHuu: String?,
    val trangThai: TrangThaiMon,
    val thuTu: Int
)

@Entity(tableName = "quan_an")
data class QuanAnEntity(
    @PrimaryKey val id: String,
    val ten: String,
    val diaChi: String,
    val gioMo: String,
    val khoangCach: Double?,
    val diemSao: Double,
    val thuTu: Int
)

@Entity(
    tableName = "tai_khoan",
    indices = [Index("email")]
)
data class TaiKhoanEntity(
    @PrimaryKey val id: String,
    val ten: String,
    val email: String,
    val ngayThamGia: Long,
    val matKhau: String?,
    val maKhoiPhuc: String?,
    val daKhoa: Boolean,
    val khauVi: Set<String>,
    val lanDangNhap: Long,
    val thuTu: Int
)

@Entity(
    tableName = "danh_muc",
    primaryKeys = ["laNhan", "ten"]
)
data class DanhMucEntity(
    val laNhan: Boolean,
    val ten: String,
    val thuTu: Int
)

@Entity(tableName = "thanh_vien")
data class ThanhVienEntity(
    @PrimaryKey val idThanhVien: String,
    val tuyChon: TuyChon,
    val lichAn: LichAnTuan?,
    val banDaDongY: Set<String>,
    val banDaTuChoi: Set<String>
)

@Entity(
    tableName = "yeu_thich",
    primaryKeys = ["idThanhVien", "idMon"],
    indices = [Index("idThanhVien")]
)
data class YeuThichEntity(
    val idThanhVien: String,
    val idMon: String,
    val thoiGian: Long,
    val thuTu: Int
)

@Entity(
    tableName = "luot_quay",
    primaryKeys = ["idThanhVien", "id"],
    indices = [Index("idThanhVien")]
)
data class LuotQuayEntity(
    val idThanhVien: String,
    val id: String,
    val idMon: String,
    val ten: String,
    val loaiMon: String,
    val gia: Int,
    val thoiDiem: Long,
    val idQuan: String,
    val lucDaAn: Long?,
    val idMonQuay: String?,
    val cheDo: CheDoQuay?,
    val thuTu: Int
)

@Entity(
    tableName = "danh_gia",
    indices = [Index("idMon"), Index("trangThai")]
)
data class DanhGiaEntity(
    @PrimaryKey val id: String,
    val idMon: String,
    val idNguoiViet: String,
    val tenNguoiViet: String,
    val soSao: Int,
    val noiDung: String,
    val trangThai: TrangThaiDanhGia,
    val thuTu: Int
)

@Entity(
    tableName = "bai_chia_se",
    indices = [Index("idNguoiViet")]
)
data class BaiChiaSeEntity(
    @PrimaryKey val id: String,
    val idMon: String,
    val tenMon: String,
    val idNguoiViet: String,
    val tenNguoiViet: String,
    val nguoiNhan: List<String>,
    val tinNhan: String,
    val thoiDiem: Long,
    val idLuotQuay: String?,
    val thuTu: Int
)

@Entity(tableName = "cuoc_binh_chon")
data class CuocBinhChonEntity(
    @PrimaryKey val id: String,
    val tieuDe: String,
    val idNguoiTao: String,
    val nguoiThamGia: Set<String>,
    val cacMon: List<MonBinhChon>,
    val choChonNhieu: Boolean,
    val lucHetHan: Long,
    val phieuChon: Map<String, Set<String>>,
    val idMonThang: String?,
    val thuTu: Int
)

@Entity(
    tableName = "loi_moi_ket_ban",
    primaryKeys = ["idNguoiGui", "idNguoiNhan"]
)
data class LoiMoiKetBanEntity(
    val idNguoiGui: String,
    val idNguoiNhan: String,
    val thuTu: Int
)

/** Bản chụp bất biến của toàn bộ các bảng SQLite để đọc/ghi an toàn ngoài luồng UI. */
data class BanChupRoom(
    val trangThai: TrangThaiHeThongEntity,
    val cacMon: List<MonAnEntity>,
    val cacQuan: List<QuanAnEntity>,
    val cacTaiKhoan: List<TaiKhoanEntity>,
    val cacDanhMuc: List<DanhMucEntity>,
    val cacThanhVien: List<ThanhVienEntity>,
    val cacYeuThich: List<YeuThichEntity>,
    val cacLuotQuay: List<LuotQuayEntity>,
    val cacDanhGia: List<DanhGiaEntity>,
    val cacBaiChiaSe: List<BaiChiaSeEntity>,
    val cacCuocBinhChon: List<CuocBinhChonEntity>,
    val cacLoiMoi: List<LoiMoiKetBanEntity>
) {
    /** Dựng lại mô hình nghiệp vụ từ dữ liệu các bảng Room. */
    fun chuyenThanhDuLieu(): DuLieuUngDung {
        val yeuThichTheoTv = cacYeuThich.groupBy { it.idThanhVien }
        val luotQuayTheoTv = cacLuotQuay.groupBy { it.idThanhVien }
        val thanhVienMap = linkedMapOf<String, DuLieuThanhVien>()
        for (tv in cacThanhVien) {
            val yeuThich = LinkedHashMap<String, Long>()
            yeuThichTheoTv[tv.idThanhVien].orEmpty().forEach { yeuThich[it.idMon] = it.thoiGian }
            val lichSu = luotQuayTheoTv[tv.idThanhVien].orEmpty().map {
                LuotQuay(
                    id = it.id,
                    idMon = it.idMon,
                    ten = it.ten,
                    loaiMon = it.loaiMon,
                    gia = it.gia,
                    thoiDiem = it.thoiDiem,
                    idQuan = it.idQuan,
                    lucDaAn = it.lucDaAn,
                    idMonQuay = it.idMonQuay,
                    cheDo = it.cheDo
                )
            }.toMutableList()
            thanhVienMap[tv.idThanhVien] = DuLieuThanhVien(
                yeuThich = yeuThich,
                lichSu = lichSu,
                banDaDongY = tv.banDaDongY.toMutableSet(),
                banDaTuChoi = tv.banDaTuChoi.toMutableSet(),
                tuyChon = tv.tuyChon,
                lichAn = tv.lichAn
            )
        }
        return DuLieuUngDung(
            daChaoMung = trangThai.daChaoMung,
            idTaiKhoanDangDung = trangThai.idTaiKhoanDangDung,
            cacMon = cacMon.map {
                MonAn(
                    id = it.id,
                    ten = it.ten,
                    loaiMon = it.loaiMon,
                    gia = it.gia,
                    diemSao = it.diemSao,
                    idQuan = it.idQuan,
                    soPhut = it.soPhut,
                    xuatXu = it.xuatXu,
                    khauPhan = it.khauPhan,
                    moTa = it.moTa,
                    nguyenLieu = it.nguyenLieu,
                    chatGayDiUng = it.chatGayDiUng,
                    thoiTiet = it.thoiTiet,
                    cacBua = it.cacBua,
                    cacNhan = it.cacNhan,
                    hinhMinhHoa = it.hinhMinhHoa,
                    anh = it.anh,
                    nangLuong = it.nangLuong,
                    chuSoHuu = it.chuSoHuu,
                    trangThai = it.trangThai
                )
            }.toMutableList(),
            cacQuan = cacQuan.map {
                QuanAn(it.id, it.ten, it.diaChi, it.gioMo, it.khoangCach, it.diemSao)
            }.toMutableList(),
            cacTaiKhoan = cacTaiKhoan.map {
                TaiKhoan(
                    id = it.id,
                    ten = it.ten,
                    email = it.email,
                    ngayThamGia = it.ngayThamGia,
                    matKhau = it.matKhau,
                    maKhoiPhuc = it.maKhoiPhuc,
                    daKhoa = it.daKhoa,
                    khauVi = it.khauVi,
                    lanDangNhap = it.lanDangNhap
                )
            }.toMutableList(),
            cacLoai = cacDanhMuc.filter { !it.laNhan }.map { it.ten }.toMutableList(),
            cacNhan = cacDanhMuc.filter { it.laNhan }.map { it.ten }.toMutableList(),
            cacThanhVien = thanhVienMap,
            danhGia = cacDanhGia.map {
                DanhGia(it.id, it.idMon, it.idNguoiViet, it.tenNguoiViet, it.soSao, it.noiDung, it.trangThai)
            }.toMutableList(),
            cacBaiChiaSe = cacBaiChiaSe.map {
                BaiChiaSe(
                    it.id, it.idMon, it.tenMon, it.idNguoiViet, it.tenNguoiViet,
                    it.nguoiNhan, it.tinNhan, it.thoiDiem, it.idLuotQuay
                )
            }.toMutableList(),
            cacCuocBinhChon = cacCuocBinhChon.map {
                CuocBinhChon(
                    it.id, it.tieuDe, it.idNguoiTao, it.nguoiThamGia, it.cacMon,
                    it.choChonNhieu, it.lucHetHan, it.phieuChon, it.idMonThang
                )
            }.toMutableList(),
            cacLoiMoi = cacLoiMoi.map { LoiMoiKetBan(it.idNguoiGui, it.idNguoiNhan) }.toMutableList(),
            phienBanDuLieu = trangThai.phienBanDuLieu
        )
    }
}

/** Chụp toàn bộ mô hình ứng dụng thành các thực thể Room bất biến. */
fun taoBanChupRoom(duLieu: DuLieuUngDung, hanQuanTri: Long): BanChupRoom {
    val dsThanhVien = mutableListOf<ThanhVienEntity>()
    val dsYeuThich = mutableListOf<YeuThichEntity>()
    val dsLuotQuay = mutableListOf<LuotQuayEntity>()
    for ((idTv, tv) in duLieu.cacThanhVien) {
        dsThanhVien.add(
            ThanhVienEntity(
                idThanhVien = idTv,
                tuyChon = tv.tuyChon.copy(monCanTranh = tv.tuyChon.monCanTranh.toSet()),
                lichAn = tv.lichAn?.let { it.copy(cacIdMon = it.cacIdMon.toList()) },
                banDaDongY = tv.banDaDongY.toSet(),
                banDaTuChoi = tv.banDaTuChoi.toSet()
            )
        )
        tv.yeuThich.entries.forEachIndexed { thuTu, (idMon, thoiGian) ->
            dsYeuThich.add(YeuThichEntity(idTv, idMon, thoiGian, thuTu))
        }
        tv.lichSu.forEachIndexed { thuTu, luot ->
            dsLuotQuay.add(
                LuotQuayEntity(
                    idThanhVien = idTv,
                    id = luot.id,
                    idMon = luot.idMon,
                    ten = luot.ten,
                    loaiMon = luot.loaiMon,
                    gia = luot.gia,
                    thoiDiem = luot.thoiDiem,
                    idQuan = luot.idQuan,
                    lucDaAn = luot.lucDaAn,
                    idMonQuay = luot.idMonQuay,
                    cheDo = luot.cheDo,
                    thuTu = thuTu
                )
            )
        }
    }
    val danhMuc = duLieu.cacLoai.distinct().mapIndexed { i, ten -> DanhMucEntity(laNhan = false, ten = ten, thuTu = i) } +
        duLieu.cacNhan.distinct().mapIndexed { i, ten -> DanhMucEntity(laNhan = true, ten = ten, thuTu = i) }

    return BanChupRoom(
        trangThai = TrangThaiHeThongEntity(
            id = 1,
            daChaoMung = duLieu.daChaoMung,
            idTaiKhoanDangDung = duLieu.idTaiKhoanDangDung,
            phienBanDuLieu = duLieu.phienBanDuLieu,
            hanQuanTri = hanQuanTri
        ),
        cacMon = duLieu.cacMon.mapIndexed { i, mon ->
            MonAnEntity(
                id = mon.id,
                ten = mon.ten,
                loaiMon = mon.loaiMon,
                gia = mon.gia,
                diemSao = mon.diemSao,
                idQuan = mon.idQuan,
                soPhut = mon.soPhut,
                xuatXu = mon.xuatXu,
                khauPhan = mon.khauPhan,
                moTa = mon.moTa,
                nguyenLieu = mon.nguyenLieu.toList(),
                chatGayDiUng = mon.chatGayDiUng.toSet(),
                thoiTiet = mon.thoiTiet.toSet(),
                cacBua = mon.cacBua.toSet(),
                cacNhan = mon.cacNhan.toSet(),
                hinhMinhHoa = mon.hinhMinhHoa,
                anh = mon.anh,
                nangLuong = mon.nangLuong,
                chuSoHuu = mon.chuSoHuu,
                trangThai = mon.trangThai,
                thuTu = i
            )
        },
        cacQuan = duLieu.cacQuan.mapIndexed { i, q ->
            QuanAnEntity(q.id, q.ten, q.diaChi, q.gioMo, q.khoangCach, q.diemSao, i)
        },
        cacTaiKhoan = duLieu.cacTaiKhoan.mapIndexed { i, tk ->
            TaiKhoanEntity(
                id = tk.id,
                ten = tk.ten,
                email = tk.email,
                ngayThamGia = tk.ngayThamGia,
                matKhau = tk.matKhau,
                maKhoiPhuc = tk.maKhoiPhuc,
                daKhoa = tk.daKhoa,
                khauVi = tk.khauVi.toSet(),
                lanDangNhap = tk.lanDangNhap,
                thuTu = i
            )
        },
        cacDanhMuc = danhMuc,
        cacThanhVien = dsThanhVien,
        cacYeuThich = dsYeuThich,
        cacLuotQuay = dsLuotQuay,
        cacDanhGia = duLieu.danhGia.mapIndexed { i, dg ->
            DanhGiaEntity(dg.id, dg.idMon, dg.idNguoiViet, dg.tenNguoiViet, dg.soSao, dg.noiDung, dg.trangThai, i)
        },
        cacBaiChiaSe = duLieu.cacBaiChiaSe.mapIndexed { i, b ->
            BaiChiaSeEntity(
                b.id, b.idMon, b.tenMon, b.idNguoiViet, b.tenNguoiViet,
                b.nguoiNhan.toList(), b.tinNhan, b.thoiDiem, b.idLuotQuay, i
            )
        },
        cacCuocBinhChon = duLieu.cacCuocBinhChon.mapIndexed { i, bc ->
            CuocBinhChonEntity(
                id = bc.id,
                tieuDe = bc.tieuDe,
                idNguoiTao = bc.idNguoiTao,
                nguoiThamGia = bc.nguoiThamGia.toSet(),
                cacMon = bc.cacMon.toList(),
                choChonNhieu = bc.choChonNhieu,
                lucHetHan = bc.lucHetHan,
                phieuChon = bc.phieuChon.mapValues { (_, v) -> v.toSet() },
                idMonThang = bc.idMonThang,
                thuTu = i
            )
        },
        cacLoiMoi = duLieu.cacLoiMoi
            .distinctBy { it.idNguoiGui to it.idNguoiNhan }
            .mapIndexed { i, lm -> LoiMoiKetBanEntity(lm.idNguoiGui, lm.idNguoiNhan, i) }
    )
}
