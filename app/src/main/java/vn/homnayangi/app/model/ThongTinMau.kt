package vn.homnayangi.app.model

object ThongTinMau {
    const val EMAIL_MAU = "an.nguyen@email.com"
    const val MAT_KHAU_MAU = "An123456"
    const val EMAIL_QUAN_TRI = "admin@angi.vn"
    const val MAT_KHAU_QUAN_TRI = "Admin123!"
    fun taoId(): String = java.util.UUID.randomUUID().toString()
}
