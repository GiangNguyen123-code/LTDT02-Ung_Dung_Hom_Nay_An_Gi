package vn.homnayangi.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import vn.homnayangi.app.repository.KhoBanBeCloud
import vn.homnayangi.app.repository.KhoChatAI
import vn.homnayangi.app.repository.KhoDiaDiem
import vn.homnayangi.app.repository.KhoUngDung

class NhaMayViewModel(
    private val khoDuLieu: KhoUngDung,
    private val khoDiaDiem: KhoDiaDiem,
    private val khoChat: KhoChatAI,
    private val khoBanBe: KhoBanBeCloud
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <Kieu : ViewModel> create(lopMoHinh: Class<Kieu>): Kieu = when {
        lopMoHinh.isAssignableFrom(ChinhViewModel::class.java) -> ChinhViewModel(khoDuLieu)
        lopMoHinh.isAssignableFrom(ThoiTietViewModel::class.java) -> ThoiTietViewModel(khoDiaDiem)
        lopMoHinh.isAssignableFrom(TimQuanViewModel::class.java) -> TimQuanViewModel(khoDiaDiem)
        lopMoHinh.isAssignableFrom(ChatViewModel::class.java) -> ChatViewModel(khoChat)
        lopMoHinh.isAssignableFrom(BanBeViewModel::class.java) -> BanBeViewModel(khoBanBe)
        else -> error("Không hỗ trợ ViewModel: " + lopMoHinh.name)
    } as Kieu
}
