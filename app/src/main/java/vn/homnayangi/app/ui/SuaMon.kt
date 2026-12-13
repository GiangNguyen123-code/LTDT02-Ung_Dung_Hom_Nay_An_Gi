package vn.homnayangi.app.ui

import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.card.MaterialCardView
import vn.homnayangi.app.ManHinhChinh
import vn.homnayangi.app.R
import vn.homnayangi.app.databinding.ItemFieldBinding
import vn.homnayangi.app.model.ThoiTiet
import vn.homnayangi.app.model.TrangThaiMon
import vn.homnayangi.app.model.dinhDangTien
import vn.homnayangi.app.model.hinhTheoLoai
import vn.homnayangi.app.model.tenCacBua

class SuaMon(private val manHinh: ManHinhChinh) {
    private val giaoDien get() = manHinh.giaoDien
    private val moHinh get() = manHinh.moHinh
    private val banNhapMon get() = manHinh.banNhapMon

    /** Dựng biểu mẫu thông tin món và theo dõi giá trị đang nhập. */
    fun nhapThongTin(quanTri: Boolean = false) {
        val dangSua = banNhapMon.banGoc.id.isNotEmpty()
        val trang = manHinh.trang(
            if (dangSua) "Sửa món ăn" else "Thêm món ăn",
            if (quanTri) "Quản lý danh sách món" else "Bước 1/2 · Thông tin cơ bản"
        )
        val theAnh = giaoDien.cot().apply { gravity = Gravity.CENTER_HORIZONTAL }
        giaoDien.datLeTrong(theAnh, 10, 9)
        val anh = ImageView(manHinh).apply {
            contentDescription = "Ảnh món ăn"
            if (banNhapMon.anh != null) {
                giaoDien.ganAnhMon(
                    this,
                    banNhapMon.banGoc.copy(hinhMinhHoa = hinhTheoLoai(banNhapMon.loaiMon), anh = banNhapMon.anh),
                    bia = true
                )
            } else {
                setImageResource(R.drawable.ic_photo)
                imageTintList = giaoDien.taoMau(R.color.accent)
                scaleType = ImageView.ScaleType.CENTER
                background = giaoDien.nenBoGoc(R.color.rose, 15)
            }
        }
        theAnh.addView(
            anh,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                giaoDien.doiDpSangPx(if (banNhapMon.anh == null) 66 else 108)
            )
        )
        giaoDien.xepDoc(
            theAnh,
            giaoDien.nut(if (banNhapMon.anh == null) "Thêm ảnh món ăn" else "Đổi ảnh món ăn", KieuNut.CHU) {
                manHinh.chonAnh()
            }
        )
        giaoDien.xepDoc(trang.body, giaoDien.the(theAnh))

        val ten = giaoDien.oNhap(trang.body, "Tên món", banNhapMon.ten, gioiHan = 80, leTren = 13)
        val loaiMon = giaoDien.nut(banNhapMon.loaiMon + " ▾", KieuNut.CO_VIEN) {
            giaoDien.chon("Chọn danh mục", moHinh.duLieu.cacLoai.toList()) {
                banNhapMon.loaiMon = moHinh.duLieu.cacLoai[it]
                manHinh.veLai()
            }
        }
        giaoDien.xepDoc(trang.body, giaoDien.taoTieuDe("Danh mục"), 12)
        giaoDien.xepDoc(trang.body, loaiMon, 5)
        val hangGia = giaoDien.dong().apply { gravity = Gravity.TOP }
        val cotGia = giaoDien.cot()
        val cotXuatXu = giaoDien.cot()
        giaoDien.chiaNgang(hangGia, cotGia)
        giaoDien.chiaNgang(hangGia, cotXuatXu, 9)
        giaoDien.xepDoc(trang.body, hangGia, 1)
        val gia = giaoDien.oNhap(cotGia, "Giá (đ)", banNhapMon.gia, InputType.TYPE_CLASS_NUMBER, gioiHan = 8)
        val xuatXu = giaoDien.oNhap(cotXuatXu, "Xuất xứ", banNhapMon.xuatXu, gioiHan = 42)

        val hangThoiGian = giaoDien.dong().apply { gravity = Gravity.TOP }
        val cotThoiGian = giaoDien.cot()
        val cotKhauPhan = giaoDien.cot()
        giaoDien.chiaNgang(hangThoiGian, cotThoiGian)
        giaoDien.chiaNgang(hangThoiGian, cotKhauPhan, 9)
        giaoDien.xepDoc(trang.body, hangThoiGian)
        val thoiGian = giaoDien.oNhap(cotThoiGian, "Thời gian (phút)", banNhapMon.soPhut, gioiHan = 9)
        val soSuat = giaoDien.oNhap(cotKhauPhan, "Khẩu phần", banNhapMon.khauPhan, InputType.TYPE_CLASS_NUMBER, gioiHan = 3)
        val nangLuong = giaoDien.oNhap(
            trang.body,
            "Năng lượng (kcal, tùy chọn)",
            banNhapMon.nangLuong,
            InputType.TYPE_CLASS_NUMBER,
            gioiHan = 4
        )
        val nguyenLieu = giaoDien.oNhap(
            trang.body,
            "Thành phần chính (ngăn cách dấu phẩy, tùy chọn)",
            banNhapMon.nguyenLieu,
            gioiHan = 240,
            nhieuDong = true
        )
        val moTa = giaoDien.oNhap(trang.body, "Mô tả ngắn", banNhapMon.moTa, gioiHan = 480, nhieuDong = true)

        /** Lấy nội dung mới mỗi khi người dùng đổi một trường. */
        fun theoDoiNhap(oNhap: ItemFieldBinding, khiNhap: (String) -> Unit) {
            oNhap.input.doAfterTextChanged {
                oNhap.root.error = null
                khiNhap(it.toString())
            }
        }
        theoDoiNhap(ten) { banNhapMon.ten = it }
        theoDoiNhap(gia) { banNhapMon.gia = it }
        theoDoiNhap(xuatXu) { banNhapMon.xuatXu = it }
        theoDoiNhap(thoiGian) { banNhapMon.soPhut = it }
        theoDoiNhap(soSuat) { banNhapMon.khauPhan = it }
        theoDoiNhap(nangLuong) { banNhapMon.nangLuong = it }
        theoDoiNhap(nguyenLieu) { banNhapMon.nguyenLieu = it }
        theoDoiNhap(moTa) { banNhapMon.moTa = it }

        /** Kiểm tra trường nhập và hiện lỗi trước khi sang bước tiếp. */
        fun kiemTraNhap(): Boolean {
            val cacMocGio = banNhapMon.soPhut.trim().split(Regex("\\s*[-–]\\s*")).map { it.toIntOrNull() }
            val hopLeSoPhut = cacMocGio.size in 1..2 && cacMocGio.all { it != null && it in 1..600 } &&
                (cacMocGio.first() ?: 0) <= (cacMocGio.last() ?: 0)
            val chuoiCalo = banNhapMon.nangLuong.trim()
            val hopLeCalo = chuoiCalo.isEmpty() || (chuoiCalo.toIntOrNull()?.let { it in 1..5_000 } == true)
            val cacLoi = listOf(
                ten to ("Nhập tên món từ 3 ký tự." to (banNhapMon.ten.trim().length >= 3)),
                gia to ("Nhập giá từ 1.000đ đến 9.999.999đ." to (banNhapMon.gia.toIntOrNull()?.let { it in 1_000..9_999_999 } == true)),
                xuatXu to ("Nhập xuất xứ." to banNhapMon.xuatXu.isNotBlank()),
                thoiGian to ("Nhập số phút hoặc khoảng phút, ví dụ 15–20." to hopLeSoPhut),
                soSuat to ("Nhập số nguyên từ 1 đến 100." to (banNhapMon.khauPhan.toIntOrNull()?.let { it in 1..100 } == true)),
                nangLuong to ("Nhập năng lượng từ 1 đến 5.000 kcal." to hopLeCalo)
            )
            val khongHopLe = cacLoi.firstOrNull { !it.second.second } ?: return true
            khongHopLe.first.root.error = khongHopLe.second.first
            khongHopLe.first.input.requestFocus()
            return false
        }

        if (quanTri) {
            hienTruongQuanTri(trang.body)
            giaoDien.xepDoc(
                trang.body,
                giaoDien.nut(if (banNhapMon.banGoc.trangThai == TrangThaiMon.CHO_DUYET) "Lưu và cập nhật trạng thái" else "Lưu thay đổi") {
                    if (kiemTraNhap()) manHinh.luuMon(quanTri = true)
                },
                16
            )
            if (dangSua) {
                giaoDien.xepDoc(
                    trang.body,
                    giaoDien.nut("Xóa món này", KieuNut.CO_VIEN) {
                        giaoDien.xacNhan("Xóa " + banNhapMon.banGoc.ten + "?", "Món sẽ được gỡ khỏi danh sách và các mục yêu thích.", "Xóa món") {
                            val banGoc = banNhapMon.banGoc
                            manHinh.anhMon.xoaAnh(banGoc.anh)
                            moHinh.xoaMon(banGoc.id)
                            manHinh.baoNgan("Đã xóa món.")
                            manHinh.quayLai()
                        }
                    },
                    8
                )
            }
        } else {
            giaoDien.xepDoc(
                trang.body,
                giaoDien.nut("Tiếp tục") {
                    if (kiemTraNhap()) manHinh.moTrang(Trang.THEM_THOI_TIET)
                },
                16
            )
            val ghiChu = "Món được lưu vào tài khoản này trên thiết bị và dùng được ngay."
            giaoDien.xepDoc(trang.body, giaoDien.chuPhu(ghiChu, 12), 9)
        }
    }

    /** Gắn các trường được phép chỉnh sửa trong khu vực quản trị. */
    private fun hienTruongQuanTri(thanTrang: LinearLayout) {
        giaoDien.mucNoiDung(thanTrang, "Thời tiết & quán ăn")
        giaoDien.xepDoc(
            thanTrang,
            giaoDien.nut(banNhapMon.thoiTiet.nhan + " ▾", KieuNut.CO_VIEN) {
                giaoDien.chon("Chọn thời tiết phù hợp", ThoiTiet.entries.map { it.nhan }) {
                    banNhapMon.thoiTiet = ThoiTiet.entries[it]
                    banNhapMon.daDoiThoiTiet = true
                    manHinh.veLai()
                }
            },
            6
        )
        val cacQuan = moHinh.duLieu.cacQuan
        giaoDien.xepDoc(
            thanTrang,
            giaoDien.nut((moHinh.timQuan(banNhapMon.idQuan)?.ten ?: "Chưa liên kết quán") + " ▾", KieuNut.CO_VIEN) {
                giaoDien.chon("Liên kết một quán ăn", listOf("Chưa liên kết") + cacQuan.map { it.ten }) {
                    banNhapMon.idQuan = cacQuan.getOrNull(it - 1)?.id.orEmpty()
                    manHinh.veLai()
                }
            },
            8
        )
        giaoDien.mucNoiDung(thanTrang, "Nhãn món ăn")
        giaoDien.xepDoc(thanTrang, giaoDien.cacTheChon(moHinh.duLieu.cacNhan, banNhapMon.cacNhan) { banNhapMon.cacNhan = it }, 4)
        giaoDien.mucNoiDung(thanTrang, "Lưu ý dị ứng & khẩu vị")
        val monCanTranh = (cacNhomDiUngMacDinh + banNhapMon.chatGayDiUng).distinct()
        giaoDien.xepDoc(thanTrang, giaoDien.cacTheChon(monCanTranh, banNhapMon.chatGayDiUng) { banNhapMon.chatGayDiUng = it }, 4)
        giaoDien.congTac(
            thanTrang,
            "Hiển thị với người dùng",
            if (banNhapMon.banGoc.trangThai == TrangThaiMon.CHO_DUYET) "Bật để duyệt và công khai món." else null,
            banNhapMon.congKhai
        ) { banNhapMon.congKhai = it }
    }

    /** Hiện bước chọn thời tiết, bữa ăn, nhãn và các nhóm dị ứng của món. */
    fun nhapThoiTiet() {
        val trang = manHinh.trang("Thêm món ăn", "Bước 2/2 · Hợp thời tiết")
        giaoDien.mucNoiDung(trang.body, "Món này hợp với thời tiết nào?", leTren = 0)
        val goiY = giaoDien.chuPhu("", 12).apply {
            setTextColor(giaoDien.layMau(R.color.blue))
            background = giaoDien.nenBoGoc(R.color.blue_soft, 13)
            giaoDien.datLeTrong(this, 12, 10)
        }
        val cacThe = linkedMapOf<ThoiTiet, Pair<MaterialCardView, android.widget.TextView>>()
        /** Đồng bộ các lựa chọn hiện tại với bản nhập. */
        fun capNhat() {
            for ((luaChon, cacKhung) in cacThe) {
                val dangDung = luaChon == banNhapMon.thoiTiet
                cacKhung.first.setCardBackgroundColor(giaoDien.layMau(if (dangDung) R.color.rose else R.color.surface))
                cacKhung.first.strokeColor = giaoDien.layMau(if (dangDung) R.color.accent else R.color.line)
                cacKhung.first.isSelected = dangDung
                cacKhung.second.text = if (dangDung) luaChon.nhan + "  ✓" else luaChon.nhan
                cacKhung.second.setTextColor(giaoDien.layMau(if (dangDung) R.color.accent else R.color.ink))
            }
            goiY.text = banNhapMon.thoiTiet.goiY
        }
        val cacChuThich = listOf("Món nóng, có nước", "Món nhẹ, thanh mát", "Món ấm, đậm vị", "Ăn ngon quanh năm")
        for ((viTriMuc, tuyChon) in ThoiTiet.entries.chunked(2).withIndex()) {
            val dong = giaoDien.dong().apply { gravity = Gravity.TOP }
            tuyChon.forEachIndexed { cot, luaChon ->
                val muc = giaoDien.cot().apply { minimumHeight = giaoDien.doiDpSangPx(102) }
                giaoDien.datLeTrong(muc, 10, 9)
                giaoDien.xepDoc(muc, giaoDien.taoChu(luaChon.bieuTuong, 23))
                val tieuDe = giaoDien.taoChu(luaChon.nhan, 13, DoDamChu.DAM)
                giaoDien.xepDoc(muc, tieuDe, 4)
                giaoDien.xepDoc(muc, giaoDien.chuPhu(cacChuThich[viTriMuc * 2 + cot], 11), 3)
                val the = giaoDien.the(muc, banKinh = 16).apply {
                    setOnClickListener {
                        banNhapMon.thoiTiet = luaChon
                        banNhapMon.daDoiThoiTiet = true
                        capNhat()
                    }
                }
                cacThe[luaChon] = the to tieuDe
                giaoDien.chiaNgang(dong, the, if (cot == 0) 0 else 8)
            }
            giaoDien.xepDoc(trang.body, dong, 9)
        }
        giaoDien.xepDoc(trang.body, goiY, 10)
        capNhat()

        giaoDien.mucNoiDung(trang.body, "Hợp với bữa")
        giaoDien.xepDoc(trang.body, giaoDien.cacTheChon(tenCacBua, banNhapMon.cacBua) { banNhapMon.cacBua = it }, 3)
        giaoDien.mucNoiDung(trang.body, "Lưu ý dị ứng & khẩu vị")
        val monCanTranh = (cacNhomDiUngMacDinh + banNhapMon.chatGayDiUng).distinct()
        giaoDien.xepDoc(trang.body, giaoDien.cacTheChon(monCanTranh, banNhapMon.chatGayDiUng) { banNhapMon.chatGayDiUng = it }, 3)
        giaoDien.mucNoiDung(trang.body, "Nhãn món ăn")
        giaoDien.xepDoc(trang.body, giaoDien.cacTheChon(moHinh.duLieu.cacNhan, banNhapMon.cacNhan) { banNhapMon.cacNhan = it }, 3)
        giaoDien.xepDoc(trang.body, giaoDien.chuPhu("Món sẽ xuất hiện ngay trong Khám phá và Món của tôi khi bạn lưu."), 12)
        giaoDien.xepDoc(
            trang.body,
            giaoDien.nut(if (banNhapMon.banGoc.id.isBlank()) "Thêm món ăn" else "Lưu món ăn") {
                if (banNhapMon.cacBua.isEmpty()) manHinh.baoNgan("Chọn ít nhất một bữa ăn.")
                else manHinh.luuMon(quanTri = false)
            },
            14
        )
    }

    /** Hiện thông tin món vừa lưu cùng các lối tắt tiếp theo. */
    fun daLuuMon(idMon: String) {
        val mon = moHinh.timMon(idMon)?.takeIf { it.chuSoHuu == moHinh.idThanhVien }
        val trang = manHinh.trang("Đã lưu món ăn")
        if (mon == null) {
            giaoDien.hienTrangTrong(trang.body, "Món không còn tồn tại", "Bạn có thể thêm món khác.", "Thêm món mới") { manHinh.moNhapMon() }
            return
        }
        val theNoiDung = giaoDien.cot().apply { gravity = Gravity.CENTER_HORIZONTAL }
        giaoDien.datLeTrong(theNoiDung, 16, 20)
        theNoiDung.addView(giaoDien.anhDaiDien("✓", 70, R.color.surface, R.color.green))
        giaoDien.xepDoc(theNoiDung, giaoDien.taoChu("Đã thêm món ăn!", 23, DoDamChu.RAT_DAM).apply { gravity = Gravity.CENTER }, 12)
        val ghiChu = "Món đã lưu riêng và có thể chọn ngay trong Khám phá hoặc Gacha."
        giaoDien.xepDoc(theNoiDung, giaoDien.chuPhu(ghiChu).apply { gravity = Gravity.CENTER }, 5)
        giaoDien.xepDoc(trang.body, giaoDien.the(theNoiDung, R.color.green_soft, R.color.green_soft, 22))
        val tomTat = giaoDien.khungNoiDung(trang.body, mon.ten, mon.loaiMon + "  ·  " + dinhDangTien(mon.gia))
        giaoDien.xepDoc(
            tomTat,
            giaoDien.taoChu(
                mon.thoiTiet.joinToString(" · ") { it.bieuTuong + " " + it.nhan } + "  ·  " + mon.trangThai.nhan,
                12,
                DoDamChu.DAM_VUA,
                R.color.accent
            ),
            8
        )
        giaoDien.xepDoc(trang.body, giaoDien.nut("Về trang chủ") { manHinh.chuyenTab(Trang.TRANG_CHU) }, 16)
        giaoDien.capNut(
            trang.body,
            giaoDien.nut("Món của tôi", KieuNut.CO_VIEN) { manHinh.thayTrang(Trang.MON_CUA_TOI) },
            giaoDien.nut("Thêm món khác", KieuNut.NEN_HONG) { manHinh.moNhapMon() }
        )
    }

    /** Liệt kê món của tài khoản để xem, sửa hoặc xóa. */
    fun monCuaToi() {
        val trang = manHinh.trang("Món của tôi", "Các món đã lưu trong tài khoản trên thiết bị")
        trang.headerActions.addView(giaoDien.nutBieuTuong(R.drawable.ic_plus, "Thêm món ăn") { manHinh.moNhapMon() })
        val cacMon = moHinh.duLieu.cacMon.filter { it.chuSoHuu == moHinh.idThanhVien }
        if (cacMon.isEmpty()) {
            giaoDien.hienTrangTrong(trang.body, "Chưa có món riêng", "Thêm món để xem và chọn trên thiết bị này.", "Thêm món đầu tiên") {
                manHinh.moNhapMon()
            }
            return
        }
        for (mon in cacMon) {
            val theNoiDung = giaoDien.khungNoiDung(trang.body, mon.ten, mon.loaiMon + "  ·  " + dinhDangTien(mon.gia))
            giaoDien.xepDoc(
                theNoiDung,
                giaoDien.taoChu(
                    mon.trangThai.nhan,
                    12,
                    DoDamChu.DAM_VUA,
                    if (mon.trangThai == TrangThaiMon.DANG_HIEN) R.color.green else R.color.accent
                ),
                5
            )
            val thongTin = giaoDien.nut("Xem chi tiết", KieuNut.NEN_HONG) { manHinh.moTrang(Trang.CHI_TIET, mon.id) }
            if (mon.trangThai == TrangThaiMon.RIENG_TU) {
                giaoDien.capNut(theNoiDung, thongTin, giaoDien.nut("Sửa món", KieuNut.CO_VIEN) { manHinh.moNhapMon(mon) }, 8)
                giaoDien.xepDoc(
                    theNoiDung,
                    giaoDien.nut("Xóa món này", KieuNut.CHU) {
                        giaoDien.xacNhan(
                            "Xóa " + mon.ten + "?",
                            "Món riêng sẽ được gỡ khỏi danh sách và mục yêu thích của bạn.",
                            "Xóa món"
                        ) {
                            if (moHinh.xoaMonRieng(mon.id)) {
                                manHinh.anhMon.xoaAnh(mon.anh)
                                manHinh.baoNgan("Đã xóa món.")
                                manHinh.veLai()
                            }
                        }
                    },
                    4
                )
            } else {
                giaoDien.xepDoc(theNoiDung, thongTin, 8)
            }
        }
    }

    companion object {
        private val cacNhomDiUngMacDinh = listOf("Hải sản", "Đậu phộng", "Món cay", "Trứng", "Sữa")
    }
}
