package com.unimarket.mo_hinh

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Bảng yeu_cau_day_tin: mỗi lần người đăng xin đẩy tin lên mục Nổi bật.
 * Luồng: người đăng chuyển khoản theo thông tin tài khoản của quản trị viên → bấm "Tôi đã chuyển khoản"
 * → CHO_XAC_NHAN → quản trị viên kiểm tra tiền về → DA_XAC_NHAN (tin được đẩy) hoặc TU_CHOI.
 * Doanh thu đẩy tin chỉ được cộng khi quản trị viên xác nhận.
 */
@Entity(
    tableName = "yeu_cau_day_tin",
    foreignKeys = [
        ForeignKey(entity = TinDang::class, parentColumns = ["id"], childColumns = ["tinDangId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = NguoiDung::class, parentColumns = ["id"], childColumns = ["nguoiBanId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("tinDangId"), Index("nguoiBanId"), Index("trangThai")]
)
data class YeuCauDayTin(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tinDangId: Long,
    val nguoiBanId: Long,
    val soNgay: Int,                     // gói 3 ngày / 7 ngày
    val phi: Long,                       // số tiền phải chuyển
    val noiDungChuyenKhoan: String,      // ví dụ "UM DT15" để quản trị viên đối chiếu sao kê
    val trangThai: String = "CHO_XAC_NHAN", // CHO_XAC_NHAN / DA_XAC_NHAN / TU_CHOI
    val lyDoTuChoi: String? = null,
    val nguoiXuLyId: Long? = null,       // quản trị viên đã xác nhận / từ chối
    val ngayTao: Long = System.currentTimeMillis(),
    val ngayXuLy: Long? = null
)
