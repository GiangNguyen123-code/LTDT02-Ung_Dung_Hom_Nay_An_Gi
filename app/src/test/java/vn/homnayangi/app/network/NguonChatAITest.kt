package vn.homnayangi.app.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.homnayangi.app.model.MonAn
import vn.homnayangi.app.model.ThoiTiet
import vn.homnayangi.app.model.TuyChon

class NguonChatAITest {
    @Test
    fun docPhanHoiJsonHopLeGiuNoiDungVaIdMon() {
        val raw = """
            {
              "candidates": [{
                "content": {
                  "parts": [{
                    "text": "{\"noiDung\":\"Trời mưa ăn Phở bò tái nóng hổi rất hợp, giá khoảng 35.000đ.\",\"idMon\":\"pho\"}"
                  }]
                }
              }]
            }
        """.trimIndent()
        val ketQua = NguonChatAI.docPhanHoi(raw, setOf("pho", "com_tam"))
        assertEquals("Trời mưa ăn Phở bò tái nóng hổi rất hợp, giá khoảng 35.000đ.", ketQua?.noiDung)
        assertEquals("pho", ketQua?.idMon)
    }

    @Test
    fun docPhanHoiBoKhungMarkdownVaChanIdMonBia() {
        val raw = """
            {
              "candidates": [{
                "content": {
                  "parts": [{
                    "text": "```json\n{\"noiDung\":\"Mình gợi ý Bún bò Huế nhé!\",\"idMon\":\"mon_khong_ton_tai\"}\n```"
                  }]
                }
              }]
            }
        """.trimIndent()
        val ketQua = NguonChatAI.docPhanHoi(raw, setOf("pho", "com_tam"))
        assertEquals("Mình gợi ý Bún bò Huế nhé!", ketQua?.noiDung)
        assertNull(ketQua?.idMon)
    }

    @Test
    fun docPhanHoiVanBanThuanKhongCrash() {
        val raw = """
            {
              "candidates": [{
                "content": {
                  "parts": [{
                    "text": "Chào bạn! Hôm nay bạn muốn ăn món nước hay món khô?"
                  }]
                }
              }]
            }
        """.trimIndent()
        val ketQua = NguonChatAI.docPhanHoi(raw, setOf("pho"))
        assertEquals("Chào bạn! Hôm nay bạn muốn ăn món nước hay món khô?", ketQua?.noiDung)
        assertNull(ketQua?.idMon)
    }

    @Test
    fun docPhanHoiRongTraNull() {
        assertNull(NguonChatAI.docPhanHoi("""{"candidates":[]}""", setOf("pho")))
        assertNull(NguonChatAI.docPhanHoi("""{}""", setOf("pho")))
    }

    @Test
    fun taoPromptChuaDuNguCanhMonVaKhauVi() {
        val mon = MonAn(
            id = "pho",
            ten = "Phở bò tái",
            loaiMon = "Món nước",
            gia = 35_000,
            nguyenLieu = listOf("Bánh phở", "Thịt bò"),
            nangLuong = 450
        )
        val prompt = NguonChatAI.taoPrompt(
            yeuCau = "Trời mưa ăn gì dưới 50k?",
            danhSachMon = listOf(mon),
            diemSaoTheoId = mapOf("pho" to 4.9),
            thoiTiet = ThoiTiet.MUA,
            tuyChon = TuyChon(monCanTranh = setOf("Hải sản"), kieuTraLoi = "Hài hước"),
            khauVi = setOf("Món nước"),
            idMonCu = null,
            lichSu = listOf(TinLichSuChat("Xin chào", true))
        )
        assertTrue(prompt.contains("id=pho"))
        assertTrue(prompt.contains("Phở bò tái"))
        assertTrue(prompt.contains("Hải sản"))
        assertTrue(prompt.contains("Trời mưa"))
        assertTrue(prompt.contains("hóm hỉnh"))
        assertTrue(prompt.contains("Xin chào"))
    }

    @Test
    fun docDanhSachQuanAiBoMucRong() {
        val raw = """
            {
              "candidates": [{
                "content": {
                  "parts": [{
                    "text": "[{\"tenQuan\":\"Phở Minh\",\"diaChi\":\"Hải Châu\",\"gioMoCua\":\"06:00 - 21:00\",\"dangMoCua\":true,\"viDo\":16.06,\"kinhDo\":108.22},{\"tenQuan\":\"   \",\"diaChi\":\"Rỗng\"}]"
                  }]
                }
              }]
            }
        """.trimIndent()
        val ds = NguonQuanAI.docDanhSachQuan(raw)
        assertEquals(1, ds.size)
        assertEquals("Phở Minh", ds.single().tenQuan)
    }
}
