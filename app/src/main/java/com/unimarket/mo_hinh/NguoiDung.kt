package com.unimarket.mo_hinh

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Bảng nguoi_dung: tài khoản và hồ sơ của sinh viên (và quản trị viên).
 * Hồ sơ "đầy đủ" khi có họ tên, số điện thoại và thành phố.
 * Không lưu trường học hay điểm giao dịch: nơi gặp cụ thể hai bên tự nhắn với nhau trong phòng chat.
 */
@Entity(tableName = "nguoi_dung", indices = [Index(value = ["email"], unique = true)])
data class NguoiDung(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val email: String,
    val matKhauMaHoa: String,            // mật khẩu đã băm SHA-256, không lưu mật khẩu gốc
    val hoTen: String,
    val soDienThoai: String = "",
    val zaloCungSo: Boolean = true,      // Zalo dùng chung số điện thoại
    val thanhPho: String = "",           // người dùng tự gõ (có gợi ý), đã chuẩn hoá bằng HangSo.chuanHoaThanhPho
    val anhDaiDien: String? = null,      // đường dẫn file ảnh trong bộ nhớ app
    val vaiTro: String = "NGUOI_DUNG",   // NGUOI_DUNG hoặc QUAN_TRI
    val biKhoa: Boolean = false,
    val ngayTao: Long = System.currentTimeMillis()
)
