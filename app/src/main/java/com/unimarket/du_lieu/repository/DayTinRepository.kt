package com.unimarket.du_lieu.repository

import android.content.Context
import androidx.room.withTransaction
import com.unimarket.du_lieu.database.AppDatabase
import com.unimarket.mo_hinh.CauHinh
import com.unimarket.mo_hinh.NguoiDung
import com.unimarket.mo_hinh.ThongBao
import com.unimarket.mo_hinh.TinDang
import com.unimarket.mo_hinh.YeuCauDayTin
import com.unimarket.tien_ich.DinhDang
import com.unimarket.tien_ich.HangSo
import com.unimarket.xu_ly_nghiep_vu.LocTinDang
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Đẩy tin có thanh toán (UC-17), làm theo 3 bước:
 *  1. Người đăng chọn gói, chuyển khoản tới tài khoản của quản trị viên rồi bấm "Tôi đã chuyển khoản"
 *     → tạo yêu cầu CHO_XAC_NHAN, quản trị viên nhận thông báo.
 *  2. Quản trị viên kiểm tra tài khoản ngân hàng. Tiền đã về → "Đã nhận tiền": tin lên mục Nổi bật,
 *     doanh thu được cộng, người đăng nhận thông báo "Thanh toán thành công".
 *  3. Chưa nhận được / sai số tiền → "Từ chối" kèm lý do, người đăng nhận thông báo.
 * App không tự trừ tiền: việc đối chiếu tiền về là của quản trị viên.
 */
class DayTinRepository(context: Context) {

    private val db = AppDatabase.layDb(context)
    private val dao = db.dayTinDao()
    private val tinDao = db.tinDangDao()

    /** Tài khoản ngân hàng nhận tiền đẩy tin (quản trị viên cấu hình). */
    data class TaiKhoanNhanTien(val nganHang: String, val soTaiKhoan: String, val chuTaiKhoan: String) {
        val daCauHinh get() = nganHang.isNotBlank() && soTaiKhoan.isNotBlank() && chuTaiKhoan.isNotBlank()
    }

    /** Một dòng ở màn duyệt của quản trị viên. */
    data class DongYeuCau(val yeuCau: YeuCauDayTin, val tin: TinDang?, val nguoiBan: NguoiDung?)

    companion object {
        /** Nội dung chuyển khoản để quản trị viên đối chiếu sao kê, ví dụ "UM DT15". */
        fun noiDungChuyenKhoan(tinId: Long) = "UM DT$tinId"
    }

    // ===================== CẤU HÌNH TÀI KHOẢN NHẬN TIỀN =====================

    suspend fun layTaiKhoan() = TaiKhoanNhanTien(
        nganHang = dao.layCauHinh(HangSo.CH_NGAN_HANG).orEmpty(),
        soTaiKhoan = dao.layCauHinh(HangSo.CH_SO_TAI_KHOAN).orEmpty(),
        chuTaiKhoan = dao.layCauHinh(HangSo.CH_CHU_TAI_KHOAN).orEmpty()
    )

    suspend fun luuTaiKhoan(nganHang: String, soTaiKhoan: String, chuTaiKhoan: String) {
        val stk = soTaiKhoan.replace(" ", "")
        if (nganHang.trim().length < 2) error("Nhập tên ngân hàng.")
        if (!Regex("^\\d{6,20}$").matches(stk)) error("Số tài khoản gồm 6–20 chữ số.")
        if (chuTaiKhoan.trim().length < 3) error("Nhập tên chủ tài khoản.")
        dao.luuCauHinh(
            listOf(
                CauHinh(HangSo.CH_NGAN_HANG, nganHang.trim()),
                CauHinh(HangSo.CH_SO_TAI_KHOAN, stk),
                CauHinh(HangSo.CH_CHU_TAI_KHOAN, chuTaiKhoan.trim().uppercase())
            )
        )
    }

    // ===================== NGƯỜI ĐĂNG GỬI YÊU CẦU =====================

    /** Người đăng báo đã chuyển khoản → tạo yêu cầu chờ xác nhận và báo cho mọi quản trị viên. */
    suspend fun guiYeuCau(tinId: Long, nguoiBanId: Long, goi: HangSo.GoiDayTin): Long = db.withTransaction {
        val tin = tinDao.layTheoId(tinId) ?: error("Tin không còn tồn tại.")
        if (tin.nguoiBanId != nguoiBanId) error("Chỉ chủ tin mới đẩy tin được.")
        if (tin.trangThai != HangSo.TIN_DANG_BAN) error("Chỉ đẩy được tin đang bán.")
        if (LocTinDang.dangNoiBat(tin)) error("Tin đang ở mục Nổi bật, hết hạn đẩy rồi hãy đẩy tiếp.")
        if (dao.demChoCuaTin(tinId) > 0) error("Tin này đang chờ quản trị viên xác nhận thanh toán.")
        if (!layTaiKhoan().daCauHinh) error("Quản trị viên chưa cấu hình tài khoản nhận tiền, hãy thử lại sau.")

        val noiDung = noiDungChuyenKhoan(tinId)
        val id = dao.them(
            YeuCauDayTin(tinDangId = tinId, nguoiBanId = nguoiBanId, soNgay = goi.soNgay, phi = goi.phi, noiDungChuyenKhoan = noiDung)
        )
        val tenNguoiBan = db.nguoiDungDao().layTheoId(nguoiBanId)?.hoTen
        for (qt in db.nguoiDungDao().layIdQuanTri()) {
            db.thongBaoDao().them(
                ThongBao(
                    nguoiNhanId = qt, loai = "DAY_TIN_CHO", tieuDe = "Có yêu cầu đẩy tin cần xác nhận",
                    noiDung = "$tenNguoiBan báo đã chuyển ${DinhDang.gia(goi.phi)} (ND: $noiDung) để đẩy “${tin.tieuDe}” ${goi.soNgay} ngày. " +
                        "Kiểm tra tài khoản rồi xác nhận.",
                    loaiLienKet = "DUYET_DAY_TIN", lienKetId = id
                )
            )
        }
        id
    }

    /** Id các tin của người bán đang chờ xác nhận thanh toán. */
    suspend fun tinDangCho(nguoiBanId: Long): Set<Long> = dao.layTinDangCho(nguoiBanId).toSet()

    // ===================== QUẢN TRỊ VIÊN XỬ LÝ =====================

    suspend fun demChoXacNhan(): Int = dao.demChoXacNhan()

    suspend fun layChoXacNhan(): List<DongYeuCau> = dao.layChoXacNhan().map {
        DongYeuCau(it, tinDao.layTheoId(it.tinDangId), db.nguoiDungDao().layTheoId(it.nguoiBanId))
    }

    /** Đã nhận tiền → đẩy tin lên Nổi bật, cộng doanh thu, báo người đăng "Thanh toán thành công". */
    suspend fun xacNhan(yeuCauId: Long, quanTriId: Long) = db.withTransaction {
        val bayGio = System.currentTimeMillis()
        val yc = layYeuCauCho(yeuCauId)
        val tin = tinDao.layTheoId(yc.tinDangId) ?: error("Tin không còn tồn tại, hãy từ chối và hoàn tiền cho người đăng.")
        if (tin.trangThai != HangSo.TIN_DANG_BAN && tin.trangThai != HangSo.TIN_DANG_GIAO_DICH) {
            error("Tin không còn bán, hãy từ chối và hoàn tiền cho người đăng.")
        }
        // Đang nổi bật thì cộng nối tiếp, chưa thì tính từ bây giờ
        val tuLuc = maxOf(bayGio, tin.dayTinDen ?: 0)
        val denLuc = tuLuc + yc.soNgay * HangSo.MOT_NGAY
        tinDao.capNhat(
            tin.copy(
                dayTinDen = denLuc,
                soLanDayTin = tin.soLanDayTin + 1,
                doanhThuDayTin = tin.doanhThuDayTin + yc.phi,
                ngayCapNhat = bayGio
            )
        )
        dao.capNhat(yc.copy(trangThai = HangSo.YC_DA_XAC_NHAN, nguoiXuLyId = quanTriId, ngayXuLy = bayGio))
        db.thongBaoDao().danhDauDaDocTheoLienKet("DUYET_DAY_TIN", yc.id)
        val den = SimpleDateFormat("HH:mm dd/MM", Locale("vi")).format(Date(denLuc))
        db.thongBaoDao().them(
            ThongBao(
                nguoiNhanId = yc.nguoiBanId, loai = "DAY_TIN_OK", tieuDe = "Thanh toán thành công",
                noiDung = "Đã nhận ${DinhDang.gia(yc.phi)}. “${tin.tieuDe}” đã được đẩy lên mục Nổi bật đầu trang chủ đến $den.",
                loaiLienKet = "TIN_DANG", lienKetId = tin.id
            )
        )
    }

    /** Chưa nhận được tiền / sai số tiền… → từ chối, báo người đăng kèm lý do. */
    suspend fun tuChoi(yeuCauId: Long, quanTriId: Long, lyDo: String) = db.withTransaction {
        val yc = layYeuCauCho(yeuCauId)
        dao.capNhat(
            yc.copy(trangThai = HangSo.YC_TU_CHOI, lyDoTuChoi = lyDo, nguoiXuLyId = quanTriId, ngayXuLy = System.currentTimeMillis())
        )
        db.thongBaoDao().danhDauDaDocTheoLienKet("DUYET_DAY_TIN", yc.id)
        val tieuDeTin = tinDao.layTheoId(yc.tinDangId)?.tieuDe
        db.thongBaoDao().them(
            ThongBao(
                nguoiNhanId = yc.nguoiBanId, loai = "DAY_TIN_TU_CHOI", tieuDe = "Thanh toán đẩy tin chưa thành công",
                noiDung = "Yêu cầu đẩy “$tieuDeTin” (${DinhDang.gia(yc.phi)}, ND: ${yc.noiDungChuyenKhoan}) bị từ chối: $lyDo. " +
                    "Nếu bạn đã chuyển khoản, hãy liên hệ quản trị viên kèm ảnh biên lai.",
                loaiLienKet = "TIN_CUA_TOI", lienKetId = yc.tinDangId
            )
        )
    }

    private suspend fun layYeuCauCho(id: Long): YeuCauDayTin {
        val yc = dao.layTheoId(id) ?: error("Không tìm thấy yêu cầu.")
        if (yc.trangThai != HangSo.YC_CHO_XAC_NHAN) error("Yêu cầu này đã được xử lý.")
        return yc
    }
}
