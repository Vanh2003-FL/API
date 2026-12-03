package com.unimarket.mo_hinh

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Bảng cau_hinh: các thiết lập do quản trị viên sửa trong app, lưu dạng khoá – giá trị.
 * Hiện dùng cho tài khoản ngân hàng nhận tiền đẩy tin (ngân hàng, số tài khoản, chủ tài khoản).
 */
@Entity(tableName = "cau_hinh")
data class CauHinh(
    @PrimaryKey val khoa: String,
    val giaTri: String
)
