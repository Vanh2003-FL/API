package com.unimarket.man_hinh.tai_khoan

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.google.android.material.chip.Chip
import com.unimarket.tien_ich.CanhLe
import com.unimarket.R
import com.unimarket.databinding.ActivityHoSoBinding
import com.unimarket.du_lieu.repository.NguoiDungRepository
import com.unimarket.mo_hinh.NguoiDung
import com.unimarket.tien_ich.HangSo
import com.unimarket.tien_ich.LuuAnh
import com.unimarket.xu_ly_nghiep_vu.KiemTraHoSo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Màn Hồ sơ: sửa họ tên, số điện thoại, thành phố, ảnh đại diện.
 * Nếu mở từ bảng "Bổ sung thông tin để tiếp tục" thì các mục thiếu được tô đỏ,
 * lưu đủ xong sẽ tự quay lại làm tiếp việc đang dở (đăng tin, đặt mua...).
 */
class HoSoActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_LAN_DAU = "lan_dau"            // mở ngay sau khi đăng ký
        const val EXTRA_TU_CONG_CHAN = "tu_cong_chan"  // mở từ bảng nhắc bổ sung hồ sơ
    }

    private lateinit var binding: ActivityHoSoBinding
    private lateinit var repo: NguoiDungRepository
    private var nguoiDung: NguoiDung? = null
    private var anhMoi: String? = null
    private var tuCongChan = false
    private var daHoanTat = false

    // Trình chọn ảnh của Android (không cần xin quyền đọc bộ nhớ)
    private val chonAnh = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val nd = nguoiDung ?: return@registerForActivityResult
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            try {
                val duongDan = withContext(Dispatchers.IO) {
                    LuuAnh.chepVaoApp(this@HoSoActivity, uri, "dai_dien_${nd.id}_${System.currentTimeMillis()}.jpg")
                }
                anhMoi = duongDan
                hienAnhDaiDien(duongDan)
            } catch (e: Exception) {
                Toast.makeText(this@HoSoActivity, "Không đọc được ảnh", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHoSoBinding.inflate(layoutInflater)
        setContentView(binding.root)
        CanhLe.chuaVienHeThong(binding.root)
        repo = NguoiDungRepository(this)
        tuCongChan = intent.getBooleanExtra(EXTRA_TU_CONG_CHAN, false)

        binding.tvCanhBao.visibility = if (tuCongChan) View.VISIBLE else View.GONE
        binding.tvGioiThieu.visibility = if (tuCongChan) View.GONE else View.VISIBLE
        binding.thanhTieuDe.setNavigationOnClickListener { finish() }
        binding.btnDeSau.setOnClickListener { finish() }
        binding.btnLuu.setOnClickListener { luu() }
        binding.hangAnh.setOnClickListener {
            chonAnh.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        taoChipThanhPho()
        // Người dùng gõ lại thì xoá dòng báo lỗi đỏ của ô đó
        binding.nhapHoTen.doAfterTextChanged { binding.oHoTen.error = null }
        binding.nhapSoDienThoai.doAfterTextChanged { binding.oSoDienThoai.error = null }

        lifecycleScope.launch {
            val nd = repo.layNguoiDangNhap()
            if (nd == null) {
                finish()
                return@launch
            }
            nguoiDung = nd
            dienForm(nd)
            if (tuCongChan) danhDauMucThieu(KiemTraHoSo.mucConThieu(nd))
        }
    }

    /** Đóng màn mà chưa lưu đủ → bỏ luôn việc đang chờ (ví dụ huỷ đăng tin). */
    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing && tuCongChan && !daHoanTat) BoSungHoSo.boQua()
    }

    // ------------------------------------------------------------------
    private fun dienForm(nd: NguoiDung) {
        binding.nhapHoTen.setText(nd.hoTen)
        binding.nhapSoDienThoai.setText(nd.soDienThoai)
        binding.cbZalo.isChecked = nd.zaloCungSo
        for (i in 0 until binding.nhomThanhPho.childCount) {
            val chip = binding.nhomThanhPho.getChildAt(i) as Chip
            chip.isChecked = chip.text == nd.thanhPho
        }
        if (!nd.anhDaiDien.isNullOrBlank()) hienAnhDaiDien(nd.anhDaiDien)
    }

    private fun taoChipThanhPho() {
        for (tp in HangSo.DS_THANH_PHO) {
            val chip = Chip(this).apply {
                id = View.generateViewId()
                text = tp
                isCheckable = true
            }
            binding.nhomThanhPho.addView(chip)
        }
        binding.nhomThanhPho.setOnCheckedStateChangeListener { _, _ ->
            binding.tvNhanThanhPho.setTextColor(ContextCompat.getColor(this, R.color.chu))
            binding.tvNhanThanhPho.text = "Thành phố *"
        }
    }

    private fun thanhPhoDangChon(): String {
        val chip = binding.nhomThanhPho.findViewById<Chip>(binding.nhomThanhPho.checkedChipId)
        return chip?.text?.toString() ?: ""
    }

    private fun hienAnhDaiDien(duongDan: String) {
        if (LuuAnh.hienAnh(binding.anhDaiDien, duongDan, 300)) {
            binding.anhDaiDien.setContentPadding(0, 0, 0, 0)
        }
    }

    // ------------------------------------------------------------------
    private fun luu() {
        val goc = nguoiDung ?: return
        binding.oHoTen.error = null
        binding.oSoDienThoai.error = null

        val hoTen = binding.nhapHoTen.text.toString().trim()
        val sdt = binding.nhapSoDienThoai.text.toString().replace(" ", "")

        // Kiểm tra những gì người dùng ĐÃ nhập có đúng định dạng không
        if (hoTen.length < 2) {
            binding.oHoTen.error = "Họ và tên cần ít nhất 2 ký tự"
            return
        }
        if (sdt.isNotEmpty() && !KiemTraHoSo.soDienThoaiHopLe(sdt)) {
            binding.oSoDienThoai.error = "Số điện thoại gồm 10 chữ số, bắt đầu bằng 0"
            return
        }

        val moi = goc.copy(
            hoTen = hoTen,
            soDienThoai = sdt,
            zaloCungSo = binding.cbZalo.isChecked,
            thanhPho = thanhPhoDangChon(),
            anhDaiDien = anhMoi ?: goc.anhDaiDien
        )

        lifecycleScope.launch {
            repo.luuHoSo(moi)
            nguoiDung = moi
            val thieu = KiemTraHoSo.mucConThieu(moi)
            when {
                thieu.isEmpty() && tuCongChan -> {
                    // Đủ hồ sơ → đóng màn này và làm tiếp việc đang dở
                    daHoanTat = true
                    Toast.makeText(this@HoSoActivity, "Đã lưu hồ sơ", Toast.LENGTH_SHORT).show()
                    finish()
                    BoSungHoSo.chayViecDangCho()
                }
                thieu.isEmpty() -> {
                    Toast.makeText(this@HoSoActivity, "Đã lưu hồ sơ", Toast.LENGTH_SHORT).show()
                    finish()
                }
                tuCongChan -> {
                    danhDauMucThieu(thieu)
                    Toast.makeText(this@HoSoActivity, "Còn thiếu: ${thieu.joinToString(", ")}", Toast.LENGTH_LONG).show()
                }
                else -> {
                    Toast.makeText(this@HoSoActivity, "Đã lưu. Còn thiếu: ${thieu.joinToString(", ")}", Toast.LENGTH_LONG).show()
                    finish()
                }
            }
        }
    }

    /** Tô đỏ các mục còn thiếu. */
    private fun danhDauMucThieu(thieu: List<String>) {
        if (KiemTraHoSo.MUC_HO_TEN in thieu) binding.oHoTen.error = "Cần nhập họ và tên"
        if (KiemTraHoSo.MUC_SO_DIEN_THOAI in thieu) binding.oSoDienThoai.error = "Cần số điện thoại 10 số, bắt đầu bằng 0"
        if (KiemTraHoSo.MUC_THANH_PHO in thieu) {
            binding.tvNhanThanhPho.setTextColor(ContextCompat.getColor(this, R.color.loi))
            binding.tvNhanThanhPho.text = "Thành phố * (chưa chọn)"
        }
    }
}
