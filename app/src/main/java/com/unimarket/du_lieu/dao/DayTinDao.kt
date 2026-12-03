package com.unimarket.du_lieu.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.unimarket.mo_hinh.CauHinh
import com.unimarket.mo_hinh.YeuCauDayTin

/** Các câu lệnh đọc/ghi bảng yeu_cau_day_tin và cau_hinh. */
@Dao
interface DayTinDao {

    @Insert
    suspend fun them(yeuCau: YeuCauDayTin): Long

    @Update
    suspend fun capNhat(yeuCau: YeuCauDayTin)

    @Query("SELECT * FROM yeu_cau_day_tin WHERE id = :id")
    suspend fun layTheoId(id: Long): YeuCauDayTin?

    /** Yêu cầu đang chờ quản trị viên xác nhận, cũ nhất lên đầu (xử lý theo thứ tự). */
    @Query("SELECT * FROM yeu_cau_day_tin WHERE trangThai = 'CHO_XAC_NHAN' ORDER BY ngayTao")
    suspend fun layChoXacNhan(): List<YeuCauDayTin>

    @Query("SELECT COUNT(*) FROM yeu_cau_day_tin WHERE trangThai = 'CHO_XAC_NHAN'")
    suspend fun demChoXacNhan(): Int

    /** Id các tin của một người bán đang chờ xác nhận thanh toán (để hiện nhãn ở Tin của tôi). */
    @Query("SELECT tinDangId FROM yeu_cau_day_tin WHERE nguoiBanId = :nguoiBanId AND trangThai = 'CHO_XAC_NHAN'")
    suspend fun layTinDangCho(nguoiBanId: Long): List<Long>

    @Query("SELECT COUNT(*) FROM yeu_cau_day_tin WHERE tinDangId = :tinDangId AND trangThai = 'CHO_XAC_NHAN'")
    suspend fun demChoCuaTin(tinDangId: Long): Int

    // ----- cau_hinh -----
    @Query("SELECT giaTri FROM cau_hinh WHERE khoa = :khoa")
    suspend fun layCauHinh(khoa: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun luuCauHinh(ds: List<CauHinh>)
}
