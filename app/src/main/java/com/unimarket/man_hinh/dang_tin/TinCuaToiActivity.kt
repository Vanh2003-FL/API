package com.unimarket.man_hinh.dang_tin

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import com.google.android.material.radiobutton.MaterialRadioButton
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import com.unimarket.tien_ich.BanPhim
import com.unimarket.R
import com.unimarket.databinding.ActivityTinCuaToiBinding
import com.unimarket.databinding.BottomSheetDayTinBinding
import com.unimarket.databinding.ChipLocBinding
import com.unimarket.du_lieu.repository.DangTinRepository
import com.unimarket.du_lieu.repository.DayTinRepository
import com.unimarket.databinding.DongChuyenKhoanBinding
import android.content.ClipData
import android.content.ClipboardManager
import androidx.core.content.ContextCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.unimarket.du_lieu.repository.GiaoDichRepository
import com.unimarket.du_lieu.repository.NguoiDungRepository
import com.unimarket.man_hinh.chat.BangGiaoDich
import com.unimarket.man_hinh.chi_tiet_san_pham.ChiTietSanPhamActivity
import com.unimarket.man_hinh.trang_chu.ManHinhChinhActivity
import com.unimarket.man_hinh.tai_khoan.BoSungHoSo
import com.unimarket.mo_hinh.TinDang
import com.unimarket.tien_ich.CanhLe
import com.unimarket.tien_ich.DinhDang
import com.unimarket.tien_ich.HangSo
import kotlinx.coroutines.launch

/**
 * Màn Tin của tôi: 5 tab Đang bán / Đang giao dịch / Đã bán / Hết hạn / Bị ẩn.
 * Thao tác: sửa, đánh dấu đã bán (nhập giá chốt + chọn người mua), đẩy tin (chuyển khoản, chờ quản trị viên xác nhận), gia hạn, xoá,
 * xem những người đang hỏi mua.
 */
class TinCuaToiActivity : AppCompatActivity(), TinCuaToiAdapter.ThaoTac {

    companion object {
        private const val EXTRA_TAB = "tab"

        fun mo(context: Context, tab: String = HangSo.TIN_DANG_BAN) {
            context.startActivity(Intent(context, TinCuaToiActivity::class.java).putExtra(EXTRA_TAB, tab))
        }

        private val DS_TAB = listOf(
            HangSo.TIN_DANG_BAN to "Đang bán",
            HangSo.TIN_DANG_GIAO_DICH to "Đang giao dịch",
            HangSo.TIN_DA_BAN to "Đã bán",
            HangSo.TIN_HET_HAN to "Hết hạn",
            HangSo.TIN_BI_AN to "Bị ẩn"
        )
    }

    private lateinit var binding: ActivityTinCuaToiBinding
    private lateinit var repo: DangTinRepository
    private lateinit var giaoDich: GiaoDichRepository
    private lateinit var dayTinRepo: DayTinRepository
    private var toiId = 0L
    private val adapter = TinCuaToiAdapter(this)
    private var tabDangChon = HangSo.TIN_DANG_BAN
    private var tatCa: List<TinDang> = emptyList()
    private var luotLuu: Map<Long, Int> = emptyMap()
    private var hoiMua: Map<Long, Int> = emptyMap()
    private var choDayTin: Set<Long> = emptySet()   // tin đang chờ xác nhận thanh toán đẩy tin

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTinCuaToiBinding.inflate(layoutInflater)
        setContentView(binding.root)
        CanhLe.chuaVienHeThong(binding.root)
        repo = DangTinRepository(this)
        giaoDich = GiaoDichRepository(this)
        dayTinRepo = DayTinRepository(this)
        tabDangChon = intent.getStringExtra(EXTRA_TAB) ?: HangSo.TIN_DANG_BAN

        binding.thanhTieuDe.setNavigationOnClickListener { finish() }
        binding.dsTin.layoutManager = LinearLayoutManager(this)
        binding.dsTin.adapter = adapter

        for ((ma, ten) in DS_TAB) {
            val chip = ChipLocBinding.inflate(layoutInflater, binding.nhomTab, false).root
            chip.id = View.generateViewId()
            chip.tag = ma
            chip.text = ten
            binding.nhomTab.addView(chip)
            if (ma == tabDangChon) binding.nhomTab.check(chip.id)
        }
        binding.nhomTab.setOnCheckedStateChangeListener { g, ids ->
            tabDangChon = ids.firstOrNull()?.let { g.findViewById<Chip>(it).tag as String } ?: return@setOnCheckedStateChangeListener
            veDanhSach()
        }
    }

    override fun onResume() {
        super.onResume()
        taiDuLieu()
    }

    private fun taiDuLieu() {
        lifecycleScope.launch {
            val nd = NguoiDungRepository(this@TinCuaToiActivity).layNguoiDangNhap()
            if (nd == null) {
                finish()
                return@launch
            }
            toiId = nd.id
            tatCa = repo.layTinCuaToi(nd.id)
            luotLuu = repo.demLuotLuu(tatCa)
            hoiMua = giaoDich.demHoiMua(tatCa)
            choDayTin = dayTinRepo.tinDangCho(nd.id)
            veDanhSach()
        }
    }

    private fun veDanhSach() {
        // Cập nhật số đếm trên từng tab
        for (i in 0 until binding.nhomTab.childCount) {
            val chip = binding.nhomTab.getChildAt(i) as Chip
            val ten = DS_TAB.first { it.first == chip.tag }.second
            chip.text = "$ten (${tatCa.count { thuocTab(it, chip.tag as String) }})"
        }
        val ds = tatCa.filter { thuocTab(it, tabDangChon) }
        adapter.capNhat(ds, luotLuu, hoiMua, choDayTin)

        val trong = binding.trong
        trong.root.visibility = if (ds.isEmpty()) View.VISIBLE else View.GONE
        val laTabAn = tabDangChon == HangSo.TIN_BI_AN
        trong.iconTrong.setImageResource(if (laTabAn) R.drawable.ic_shield else R.drawable.ic_list)
        trong.tvTieuDeTrong.text = if (laTabAn) "Không có tin nào bị ẩn" else "Chưa có tin ở mục này"
        trong.tvPhuTrong.text = if (laTabAn) "Tin bị báo cáo nhiều lần sẽ tạm ẩn và hiện ở đây." else ""
        trong.btnTrong1.visibility = if (tabDangChon == HangSo.TIN_DANG_BAN) View.VISIBLE else View.GONE
        trong.btnTrong1.text = "Đăng tin"
        trong.btnTrong1.setOnClickListener { BoSungHoSo.kiemTra(this) { DangTinActivity.moMoi(this) } }
    }

    /** Tab "Bị ẩn" gồm tin tạm ẩn do báo cáo và tin đã bị quản trị viên gỡ. */
    private fun thuocTab(tin: TinDang, tab: String) =
        tin.trangThai == tab || (tab == HangSo.TIN_BI_AN && tin.trangThai == HangSo.TIN_BI_GO)

    // ===================== THAO TÁC TRÊN MỘT TIN =====================
    override fun mo(tin: TinDang) = ChiTietSanPhamActivity.mo(this, tin.id)

    override fun sua(tin: TinDang) = DangTinActivity.moSua(this, tin.id)

    /** Đã bán: nhập giá chốt và chọn người mua (người đã chốt hẹn được chọn sẵn). */
    override fun daBan(tin: TinDang) {
        lifecycleScope.launch {
            val ungVien = giaoDich.layUngVienNguoiMua(tin.id)
            BangGiaoDich.moBangDaBan(this@TinCuaToiActivity, tin, ungVien) { gia, nguoiMuaId ->
                lifecycleScope.launch {
                    try {
                        giaoDich.daBan(tin.id, toiId, gia, nguoiMuaId)
                        thongBao("Đã chuyển sang Đã bán với giá ${DinhDang.gia(gia)}")
                    } catch (e: IllegalStateException) {
                        BangGiaoDich.baoLoi(this@TinCuaToiActivity, e.message)
                    }
                    taiDuLieu()
                }
            }
        }
    }

    override fun xemHoiMua(tin: TinDang) = ManHinhChinhActivity.moTinNhanTheoTin(this, tin.id, tin.tieuDe)

    /**
     * Đẩy tin: chọn gói → xem tài khoản nhận tiền của quản trị viên → chuyển khoản → bấm "Tôi đã chuyển khoản".
     * Tin chưa được đẩy ngay: chờ quản trị viên xác nhận đã nhận tiền (người đăng sẽ nhận thông báo).
     */
    override fun dayTin(tin: TinDang) {
        BoSungHoSo.kiemTra(this) {
            lifecycleScope.launch {
                val tk = dayTinRepo.layTaiKhoan()
                if (!tk.daCauHinh) {
                    BangGiaoDich.baoLoi(this@TinCuaToiActivity, "Quản trị viên chưa cấu hình tài khoản nhận tiền, hãy thử lại sau.")
                    return@launch
                }
                val bang = BottomSheetDialog(this@TinCuaToiActivity)
                val b = BottomSheetDayTinBinding.inflate(layoutInflater)
                bang.setContentView(b.root)
                BanPhim.gan(bang.window)
                bang.behavior.state = BottomSheetBehavior.STATE_EXPANDED
                b.tvTenTin.text = tin.tieuDe

                val noiDung = DayTinRepository.noiDungChuyenKhoan(tin.id)
                datDong(b.dongNganHang, "Ngân hàng", tk.nganHang, null)
                datDong(b.dongSoTaiKhoan, "Số tài khoản", tk.soTaiKhoan, tk.soTaiKhoan)
                datDong(b.dongChuTaiKhoan, "Chủ tài khoản", tk.chuTaiKhoan, null)
                datDong(b.dongNoiDung, "Nội dung", noiDung, noiDung)

                var goiChon = HangSo.DS_GOI_DAY_TIN.first()
                fun veGoi() {
                    datDong(b.dongSoTien, "Số tiền", DinhDang.gia(goiChon.phi), goiChon.phi.toString())
                    b.dongSoTien.tvGiaTri.setTextColor(ContextCompat.getColor(this@TinCuaToiActivity, R.color.gia))
                    b.btnThanhToan.text = "Tôi đã chuyển khoản ${DinhDang.gia(goiChon.phi)}"
                }
                HangSo.DS_GOI_DAY_TIN.forEachIndexed { i, goi ->
                    val nut = MaterialRadioButton(this@TinCuaToiActivity).apply {
                        id = View.generateViewId()
                        text = "${goi.ten} — ${DinhDang.gia(goi.phi)}"
                        textSize = 15f
                        setOnClickListener { goiChon = goi; veGoi() }
                    }
                    b.nhomGoi.addView(nut)
                    if (i == 0) b.nhomGoi.check(nut.id)
                }
                veGoi()
                b.btnHuy.setOnClickListener { bang.dismiss() }
                b.btnThanhToan.setOnClickListener {
                    b.btnThanhToan.isEnabled = false
                    lifecycleScope.launch {
                        try {
                            dayTinRepo.guiYeuCau(tin.id, toiId, goiChon)
                            bang.dismiss()
                            AlertDialog.Builder(this@TinCuaToiActivity)
                                .setTitle("Đã gửi yêu cầu")
                                .setMessage("Quản trị viên sẽ kiểm tra khoản chuyển ${DinhDang.gia(goiChon.phi)} (ND: $noiDung). " +
                                    "Khi xác nhận, tin được đẩy lên mục Nổi bật và bạn sẽ nhận thông báo.")
                                .setPositiveButton("Đã hiểu", null)
                                .show()
                        } catch (e: IllegalStateException) {
                            bang.dismiss()
                            BangGiaoDich.baoLoi(this@TinCuaToiActivity, e.message)
                        }
                        taiDuLieu()
                    }
                }
                bang.show()
            }
        }
    }

    /** Một dòng thông tin chuyển khoản; giaTriSaoChep khác null thì hiện nút "Sao chép". */
    private fun datDong(d: DongChuyenKhoanBinding, nhan: String, giaTri: String, giaTriSaoChep: String?) {
        d.tvNhan.text = nhan
        d.tvGiaTri.text = giaTri
        d.btnSaoChep.visibility = if (giaTriSaoChep == null) View.GONE else View.VISIBLE
        d.btnSaoChep.setOnClickListener {
            getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(nhan, giaTriSaoChep))
            thongBao("Đã sao chép $nhan")
        }
    }

    override fun giaHan(tin: TinDang) {
        lifecycleScope.launch {
            try {
                repo.giaHan(tin.id)
                thongBao("Đã gia hạn thêm ${HangSo.SO_NGAY_HIEN_TIN} ngày")
                binding.nhomTab.findViewWithTag<Chip>(HangSo.TIN_DANG_BAN)?.let { binding.nhomTab.check(it.id) }
                taiDuLieu()
            } catch (e: IllegalStateException) {
                thongBao(e.message ?: "Không gia hạn được")
            }
        }
    }

    override fun xoa(tin: TinDang) {
        AlertDialog.Builder(this)
            .setTitle("Xoá tin?")
            .setMessage("“${tin.tieuDe}” sẽ không còn hiển thị với người mua.")
            .setPositiveButton("Xoá") { _, _ ->
                lifecycleScope.launch {
                    repo.xoaTin(tin.id)
                    thongBao("Đã xoá tin")
                    taiDuLieu()
                }
            }
            .setNegativeButton("Huỷ", null)
            .show()
    }

    private fun thongBao(chu: String) = Toast.makeText(this, chu, Toast.LENGTH_SHORT).show()
}
