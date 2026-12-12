package vn.homnayangi.app

import android.app.Application
import vn.homnayangi.app.data.BoLuuDuLieu
import vn.homnayangi.app.repository.KhoBanBeCloud
import vn.homnayangi.app.repository.KhoChatAI
import vn.homnayangi.app.repository.KhoDiaDiem
import vn.homnayangi.app.repository.KhoUngDung
import vn.homnayangi.app.viewmodel.NhaMayViewModel

class UngDungAnGi : Application() {
    val nhaMayMoHinh by lazy {
        val khoUngDung = KhoUngDung(BoLuuDuLieu(this))
        NhaMayViewModel(
            khoUngDung,
            KhoDiaDiem(this),
            KhoChatAI(khoUngDung),
            KhoBanBeCloud(this, khoUngDung)
        )
    }
}
