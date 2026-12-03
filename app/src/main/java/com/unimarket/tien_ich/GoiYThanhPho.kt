package com.unimarket.tien_ich

import android.content.Context
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Filter

/**
 * Ô nhập thành phố có gợi ý: người dùng tự gõ, app gợi ý từ HangSo.DS_THANH_PHO.
 * Lọc KHÔNG DẤU và theo từ ở giữa: gõ "da" ra "Đà Nẵng", "Đà Lạt"; gõ "sai gon" / "hcm" ra "TP.HCM".
 * (Bộ lọc mặc định của Android chỉ so đầu chuỗi và phân biệt dấu nên phải tự viết.)
 */
object GoiYThanhPho {

    fun gan(o: AutoCompleteTextView) {
        o.setAdapter(BoLocKhongDau(o.context, HangSo.DS_THANH_PHO))
        o.threshold = 1
        // Chạm vào ô đang trống thì hiện luôn danh sách gợi ý
        o.setOnFocusChangeListener { _, coFocus -> if (coFocus && o.text.isEmpty()) o.post { o.showDropDown() } }
        o.setOnClickListener { if (o.text.isEmpty()) o.showDropDown() }
    }

    private class BoLocKhongDau(context: Context, private val tatCa: List<String>) :
        ArrayAdapter<String>(context, android.R.layout.simple_dropdown_item_1line, ArrayList(tatCa)) {

        private val boLoc = object : Filter() {
            override fun performFiltering(chu: CharSequence?): FilterResults {
                val khoa = HangSo.khoaThanhPho(chu?.toString())
                val chuan = HangSo.chuanHoaThanhPho(chu?.toString())
                val ketQua = if (khoa.isEmpty()) tatCa else tatCa.filter {
                    val k = HangSo.khoaThanhPho(it)
                    k.startsWith(khoa) || k.contains(" $khoa") || it == chuan
                }.sortedBy { if (HangSo.khoaThanhPho(it).startsWith(khoa)) 0 else 1 }
                return FilterResults().apply { values = ketQua; count = ketQua.size }
            }

            @Suppress("UNCHECKED_CAST")
            override fun publishResults(chu: CharSequence?, ketQua: FilterResults?) {
                clear()
                addAll(ketQua?.values as? List<String> ?: emptyList())
                notifyDataSetChanged()
            }
        }

        override fun getFilter(): Filter = boLoc
    }
}
