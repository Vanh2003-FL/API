package com.unimarket.man_hinh.quan_tri

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.unimarket.R
import com.unimarket.databinding.ActivityDuyetDayTinBinding
import com.unimarket.databinding.BottomSheetTaiKhoanNhanTienBinding
import com.unimarket.databinding.ItemDuyetDayTinBinding
import com.unimarket.du_lieu.repository.DayTinRepository
import com.unimarket.du_lieu.repository.DayTinRepository.DongYeuCau
import com.unimarket.man_hinh.chi_tiet_san_pham.ChiTietSanPhamActivity
import com.unimarket.mo_hinh.NguoiDung
import com.unimarket.tien_ich.BanPhim
import com.unimarket.tien_ich.CanhLe
import com.unimarket.tien_ich.DinhDang
import com.unimarket.tien_ich.HangSo
import kotlinx.coroutines.launch

/**
 * Quản trị viên duyệt thanh toán đẩy tin.
 * Mở ứng dụng ngân hàng, đối chiếu số tiền + nội dung chuyển khoản ("UM DT15") với từng yêu cầu:
 * - Đã nhận tiền → tin lên mục Nổi bật, người đăng nhận thông báo "Thanh toán thành công".
 * - Từ chối → chọn lý do, người đăng nhận thông báo.
 * Thẻ trên cùng là tài khoản nhận tiền mà người đăng nhìn thấy; bấm "Sửa" để đổi.
 */
class DuyetDayTinActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDuyetDayTinBinding
    private lateinit var repo: DayTinRepository
    private var toi: NguoiDung? = null
    private var ds: List<DongYeuCau> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDuyetDayTinBinding.inflate(layoutInflater)
        setContentView(binding.root)
        CanhLe.chuaVienHeThong(binding.root)
        repo = DayTinRepository(this)
        binding.thanhTieuDe.setNavigationOnClickListener { finish() }
        binding.btnSuaTaiKhoan.setOnClickListener { suaTaiKhoan() }
        binding.ds.layoutManager = LinearLayoutManager(this)
        binding.ds.adapter = adapter
        QuyenQuanTri.kiemTra(this) {
            toi = it
            taiDuLieu()
        }
    }

    override fun onRestart() {
        super.onRestart()
        taiDuLieu()
    }

    private fun taiDuLieu() {
        lifecycleScope.launch {
            val tk = repo.layTaiKhoan()
            binding.tvTaiKhoan.text = if (tk.daCauHinh) "${tk.nganHang} · ${tk.soTaiKhoan}\n${tk.chuTaiKhoan}"
            else "Chưa cấu hình – người đăng chưa đẩy tin được"
            ds = repo.layChoXacNhan()
            adapter.notifyDataSetChanged()
            binding.tvNhanDanhSach.text = if (ds.isEmpty()) "Không có yêu cầu chờ xác nhận" else "${ds.size} yêu cầu chờ xác nhận"
            val t = binding.trong
            t.root.visibility = if (ds.isEmpty()) View.VISIBLE else View.GONE
            t.iconTrong.setImageResource(R.drawable.ic_rocket)
            t.tvTieuDeTrong.text = "Chưa có yêu cầu đẩy tin"
            t.tvPhuTrong.text = "Khi người đăng báo đã chuyển khoản, yêu cầu sẽ hiện ở đây để bạn đối chiếu và xác nhận."
            t.btnTrong1.visibility = View.GONE
            t.btnTrong2.visibility = View.GONE
        }
    }

    private fun suaTaiKhoan() {
        lifecycleScope.launch {
            val tk = repo.layTaiKhoan()
            val bang = BottomSheetDialog(this@DuyetDayTinActivity)
            val b = BottomSheetTaiKhoanNhanTienBinding.inflate(layoutInflater)
            bang.setContentView(b.root)
            BanPhim.gan(bang.window)
            bang.behavior.state = BottomSheetBehavior.STATE_EXPANDED
            b.nhapNganHang.setText(tk.nganHang)
            b.nhapSoTaiKhoan.setText(tk.soTaiKhoan)
            b.nhapChuTaiKhoan.setText(tk.chuTaiKhoan)
            b.btnHuy.setOnClickListener { bang.dismiss() }
            b.btnLuu.setOnClickListener {
                lifecycleScope.launch {
                    try {
                        repo.luuTaiKhoan(b.nhapNganHang.text.toString(), b.nhapSoTaiKhoan.text.toString(), b.nhapChuTaiKhoan.text.toString())
                        bang.dismiss()
                        Toast.makeText(this@DuyetDayTinActivity, "Đã lưu tài khoản nhận tiền", Toast.LENGTH_SHORT).show()
                        taiDuLieu()
                    } catch (e: IllegalStateException) {
                        val loi = e.message.orEmpty()
                        b.oNganHang.error = if (loi.contains("ngân hàng")) loi else null
                        b.oSoTaiKhoan.error = if (loi.contains("Số tài khoản")) loi else null
                        b.oChuTaiKhoan.error = if (loi.contains("chủ tài khoản")) loi else null
                    }
                }
            }
            bang.show()
        }
    }

    private fun xacNhan(d: DongYeuCau) {
        val yc = d.yeuCau
        AlertDialog.Builder(this)
            .setTitle("Đã nhận ${DinhDang.gia(yc.phi)}?")
            .setMessage("Chỉ xác nhận khi tài khoản đã nhận đúng ${DinhDang.gia(yc.phi)} với nội dung “${yc.noiDungChuyenKhoan}”. " +
                "Tin sẽ được đẩy lên mục Nổi bật ${yc.soNgay} ngày và người đăng nhận thông báo.")
            .setPositiveButton("Xác nhận") { _, _ -> chay("Đã xác nhận, tin đã được đẩy") { repo.xacNhan(yc.id, toi!!.id) } }
            .setNegativeButton("Huỷ", null)
            .show()
    }

    private fun tuChoi(d: DongYeuCau) {
        val lyDo = HangSo.LY_DO_TU_CHOI_DAY_TIN
        AlertDialog.Builder(this)
            .setTitle("Từ chối yêu cầu đẩy tin")
            .setItems(lyDo.toTypedArray()) { _, i -> chay("Đã từ chối và báo người đăng") { repo.tuChoi(d.yeuCau.id, toi!!.id, lyDo[i]) } }
            .setNegativeButton("Quay lại", null)
            .show()
    }

    private fun chay(thanhCong: String, viec: suspend () -> Unit) {
        lifecycleScope.launch {
            try {
                viec()
                Toast.makeText(this@DuyetDayTinActivity, thanhCong, Toast.LENGTH_SHORT).show()
            } catch (e: IllegalStateException) {
                AlertDialog.Builder(this@DuyetDayTinActivity).setMessage(e.message).setPositiveButton("Đã hiểu", null).show()
            }
            taiDuLieu()
        }
    }

    private val adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount() = ds.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            object : RecyclerView.ViewHolder(ItemDuyetDayTinBinding.inflate(LayoutInflater.from(parent.context), parent, false).root) {}

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val b = ItemDuyetDayTinBinding.bind(holder.itemView)
            val d = ds[position]
            val yc = d.yeuCau
            b.tvSoTien.text = DinhDang.gia(yc.phi)
            b.tvGoi.text = "Gói ${yc.soNgay} ngày"
            b.tvNoiDung.text = "Nội dung chuyển khoản: ${yc.noiDungChuyenKhoan}"
            b.tvTin.text = "“${d.tin?.tieuDe ?: "Tin đã bị xoá"}” ›"
            b.tvNguoiBan.text = "${d.nguoiBan?.hoTen} · ${d.nguoiBan?.soDienThoai} · gửi ${DinhDang.thoiGianTruoc(yc.ngayTao).lowercase()}"
            b.tvTin.setOnClickListener { d.tin?.let { ChiTietSanPhamActivity.mo(this@DuyetDayTinActivity, it.id) } }
            b.btnXacNhan.setOnClickListener { xacNhan(d) }
            b.btnTuChoi.setOnClickListener { tuChoi(d) }
        }
    }
}
