package vn.homnayangi.app.ui

import vn.homnayangi.app.R

internal object AnhMinhHoaMon {
    private val anhMon = mapOf(
        "banh_canh_duyet" to listOf(R.drawable.food_banh_canh_duyet_1, R.drawable.food_banh_canh_duyet_2),
        "banh_mi" to listOf(R.drawable.food_banh_mi_1, R.drawable.food_banh_mi_2),
        "bun_cha" to listOf(R.drawable.food_bun_cha_1, R.drawable.food_bun_cha_2),
        "bun_chay" to listOf(R.drawable.food_bun_chay_1),
        "bun_rieu" to listOf(R.drawable.food_bun_rieu_1, R.drawable.food_bun_rieu_2),
        "chao" to listOf(R.drawable.food_chao_1, R.drawable.food_chao_2),
        "com_chay" to listOf(R.drawable.food_com_chay_1, R.drawable.food_com_chay_2),
        "com_ga" to listOf(R.drawable.food_com_ga_1),
        "com_tam" to listOf(R.drawable.food_com_tam_1, R.drawable.food_com_tam_2, R.drawable.food_com_tam_3),
        "goi_cuon" to listOf(R.drawable.food_goi_cuon_1, R.drawable.food_goi_cuon_2),
        "lau" to listOf(R.drawable.food_lau_1, R.drawable.food_lau_2),
        "mi_cay_mau" to listOf(R.drawable.food_mi_cay_mau_1),
        "mi_quang" to listOf(R.drawable.food_mi_quang_1, R.drawable.food_mi_quang_2),
        "pho" to listOf(R.drawable.food_pho_1, R.drawable.food_pho_2, R.drawable.food_pho_3),
        "salad" to listOf(R.drawable.food_salad_1, R.drawable.food_salad_2),
        "xoi" to listOf(R.drawable.food_xoi_1, R.drawable.food_xoi_2),
    )

    /** Lấy danh sách ảnh có sẵn khớp với món và loại món. */
    fun layNguonAnh(idMon: String): List<Int> = anhMon[idMon].orEmpty()
}
