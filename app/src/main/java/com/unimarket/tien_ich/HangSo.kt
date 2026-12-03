package com.unimarket.tien_ich

import com.unimarket.R

/**
 * Các hằng số dùng chung toàn app: thành phố, danh mục, tình trạng, trạng thái tin...
 * Đặt hết ở một chỗ để dễ tìm và dễ sửa khi bảo vệ đồ án.
 */
object HangSo {

    // ===================== THÀNH PHỐ =====================
    /**
     * Hồ sơ và tin đăng chỉ cần THÀNH PHỐ (để lọc "Tin ở thành phố tôi" và so giá cùng khu vực).
     * Người dùng TỰ GÕ thành phố; danh sách dưới đây chỉ là GỢI Ý (63 tỉnh/thành + vài thành phố đại học).
     * Không hỏi trường học hay điểm giao dịch: sau khi chốt hẹn, hai bên tự nhắn nơi gặp trong phòng chat.
     */
    val DS_THANH_PHO = listOf(
        "Hà Nội", "TP.HCM", "Đà Nẵng", "Hải Phòng", "Cần Thơ", "Huế",
        "Thái Nguyên", "Vinh", "Quy Nhơn", "Nha Trang", "Đà Lạt", "Buôn Ma Thuột", "Vũng Tàu", "Biên Hòa", "Thủ Dầu Một",
        "An Giang", "Bà Rịa – Vũng Tàu", "Bạc Liêu", "Bắc Giang", "Bắc Kạn", "Bắc Ninh", "Bến Tre", "Bình Dương",
        "Bình Định", "Bình Phước", "Bình Thuận", "Cà Mau", "Cao Bằng", "Đắk Lắk", "Đắk Nông", "Điện Biên", "Đồng Nai",
        "Đồng Tháp", "Gia Lai", "Hà Giang", "Hà Nam", "Hà Tĩnh", "Hải Dương", "Hậu Giang", "Hòa Bình", "Hưng Yên",
        "Khánh Hòa", "Kiên Giang", "Kon Tum", "Lai Châu", "Lâm Đồng", "Lạng Sơn", "Lào Cai", "Long An", "Nam Định",
        "Nghệ An", "Ninh Bình", "Ninh Thuận", "Phú Thọ", "Phú Yên", "Quảng Bình", "Quảng Nam", "Quảng Ngãi",
        "Quảng Ninh", "Quảng Trị", "Sóc Trăng", "Sơn La", "Tây Ninh", "Thái Bình", "Thanh Hóa", "Tiền Giang",
        "Trà Vinh", "Tuyên Quang", "Vĩnh Long", "Vĩnh Phúc", "Yên Bái"
    )

    /** Cách gọi khác của cùng một thành phố → tên chuẩn. */
    private val TEN_KHAC_THANH_PHO = mapOf(
        "hcm" to "TP.HCM", "ho chi minh" to "TP.HCM", "sai gon" to "TP.HCM", "saigon" to "TP.HCM", "sg" to "TP.HCM",
        "hn" to "Hà Nội", "hanoi" to "Hà Nội", "dn" to "Đà Nẵng", "danang" to "Đà Nẵng",
        "thua thien hue" to "Huế", "hp" to "Hải Phòng"
    )

    /** Khoá so sánh: bỏ dấu, chữ thường, bỏ tiền tố "TP.", "thành phố", "tỉnh". "TP. Hà Nội" và "ha noi" cho cùng khoá. */
    fun khoaThanhPho(ten: String?): String {
        var k = DinhDang.boDau(ten.orEmpty()).replace(Regex("[^a-z0-9]+"), " ").trim()
        for (tienTo in listOf("thanh pho ", "tinh ", "tp ")) if (k.startsWith(tienTo)) k = k.removePrefix(tienTo)
        return k.trim()
    }

    /**
     * Chuẩn hoá thành phố người dùng gõ: trùng gợi ý (kể cả gõ không dấu, "sai gon", "hcm") → tên chuẩn;
     * không trùng → giữ nguyên chữ người dùng gõ (bỏ khoảng trắng thừa).
     */
    fun chuanHoaThanhPho(nhap: String?): String {
        val sach = nhap.orEmpty().trim().replace(Regex("\\s+"), " ")
        val khoa = khoaThanhPho(sach)
        if (khoa.isEmpty()) return ""
        TEN_KHAC_THANH_PHO[khoa]?.let { return it }
        return DS_THANH_PHO.firstOrNull { khoaThanhPho(it) == khoa } ?: sach
    }

    /** Có thành phố hợp lệ (tự gõ, ít nhất 2 ký tự chữ/số). */
    fun laThanhPho(ten: String?): Boolean = khoaThanhPho(ten).length >= 2

    /** Hai cách viết có cùng là một thành phố không ("Ha noi" = "Hà Nội", "Sài Gòn" = "TP.HCM"). */
    fun cungThanhPho(a: String?, b: String?): Boolean {
        val ka = khoaThanhPho(chuanHoaThanhPho(a))
        return ka.isNotEmpty() && ka == khoaThanhPho(chuanHoaThanhPho(b))
    }

    // ===================== DANH MỤC =====================
    /**
     * Danh mục con. khauHaoNam = tỷ lệ mất giá mỗi năm (dùng cho gợi ý giá khi thiếu dữ liệu).
     * an = quản trị viên đã ẩn: không cho chọn khi đăng tin/lọc nữa, nhưng tin cũ vẫn hiện đúng tên.
     */
    data class DanhMucCon(val ma: String, val ten: String, val icon: Int, val khauHaoNam: Double, val an: Boolean = false)

    /** Danh mục cha: có màu nền và màu icon riêng như bản thiết kế. */
    data class DanhMuc(
        val ma: String,
        val ten: String,
        val icon: Int,
        val mauNen: Int,
        val mauIcon: Int,
        val dsCon: List<DanhMucCon>
    )

    const val SACH = "SACH"
    const val DIEN_TU = "DIEN_TU"
    const val DO_DUNG = "DO_DUNG"

    /**
     * Danh mục MẶC ĐỊNH: dùng để nạp bảng danh_muc lần đầu. Từ Sprint 6 quản trị viên thêm/sửa/ẩn
     * danh mục con trong app; danh sách thật nằm trong database và được chép lên DS_DANH_MUC
     * (bộ nhớ đệm) bằng DanhMucRepository.napVaoBoNho(). 3 danh mục cha luôn cố định.
     */
    val DANH_MUC_MAC_DINH = listOf(
        DanhMuc(
            SACH, "Sách", R.drawable.ic_book, R.color.nen_sach, R.color.icon_sach, listOf(
                DanhMucCon("GIAO_TRINH", "Giáo trình", R.drawable.ic_book, 0.0),
                DanhMucCon("THAM_KHAO", "Sách tham khảo, ngoại ngữ", R.drawable.ic_book, 0.0),
                DanhMucCon("TRUYEN", "Truyện, tiểu thuyết", R.drawable.ic_book, 0.0)
            )
        ),
        DanhMuc(
            DIEN_TU, "Đồ điện tử", R.drawable.ic_laptop, R.color.nen_dien_tu, R.color.icon_dien_tu, listOf(
                DanhMucCon("DIEN_THOAI", "Điện thoại, máy tính bảng", R.drawable.ic_phone, 0.25),
                DanhMucCon("LAPTOP", "Laptop", R.drawable.ic_laptop, 0.20),
                DanhMucCon("PHU_KIEN", "Tai nghe, loa, phụ kiện", R.drawable.ic_headphones, 0.30),
                DanhMucCon("MAY_TINH_CAM_TAY", "Máy tính cầm tay", R.drawable.ic_calc, 0.10)
            )
        ),
        DanhMuc(
            DO_DUNG, "Đồ dùng", R.drawable.ic_fan, R.color.nen_do_dung, R.color.icon_do_dung, listOf(
                DanhMucCon("GIA_DUNG", "Gia dụng", R.drawable.ic_fan, 0.15),
                DanhMucCon("NOI_THAT", "Nội thất", R.drawable.ic_desk, 0.10),
                DanhMucCon("THOI_TRANG", "Quần áo, giày dép", R.drawable.ic_tag, 0.30),
                DanhMucCon("XE_DAP", "Xe đạp", R.drawable.ic_bike, 0.15),
                DanhMucCon("KHAC", "Dụng cụ học tập, khác", R.drawable.ic_tag, 0.20)
            )
        )
    )

    /** Danh mục đang dùng (gồm cả danh mục con đã ẩn). Đọc nhiều, chỉ thay cả danh sách khi nạp lại. */
    @Volatile
    var DS_DANH_MUC: List<DanhMuc> = DANH_MUC_MAC_DINH
        private set

    /** Thay danh mục con của 3 danh mục cha bằng danh sách đọc từ database. */
    fun datDanhMucCon(dsCon: Map<String, List<DanhMucCon>>) {
        DS_DANH_MUC = DANH_MUC_MAC_DINH.map { cha -> cha.copy(dsCon = dsCon[cha.ma].orEmpty()) }
    }

    /** Danh mục con còn hiện (dùng cho màn đăng tin, bộ lọc, tab Danh mục). */
    fun conDangHien(cha: DanhMuc): List<DanhMucCon> = cha.dsCon.filter { !it.an }

    /** Bộ icon quản trị viên được chọn cho danh mục con (lưu TÊN icon trong database). */
    val DS_ICON_DANH_MUC = linkedMapOf(
        "ic_book" to R.drawable.ic_book, "ic_laptop" to R.drawable.ic_laptop, "ic_phone" to R.drawable.ic_phone,
        "ic_headphones" to R.drawable.ic_headphones, "ic_calc" to R.drawable.ic_calc, "ic_camera" to R.drawable.ic_camera,
        "ic_fan" to R.drawable.ic_fan, "ic_cooker" to R.drawable.ic_cooker, "ic_desk" to R.drawable.ic_desk,
        "ic_bike" to R.drawable.ic_bike, "ic_tag" to R.drawable.ic_tag, "ic_star" to R.drawable.ic_star
    )

    fun iconTheoTen(ten: String?): Int = DS_ICON_DANH_MUC[ten] ?: R.drawable.ic_tag

    fun tenIcon(icon: Int): String = DS_ICON_DANH_MUC.entries.firstOrNull { it.value == icon }?.key ?: "ic_tag"

    fun timDanhMuc(ma: String?): DanhMuc? = DS_DANH_MUC.find { it.ma == ma }

    fun timDanhMucCon(ma: String?): DanhMucCon? =
        DS_DANH_MUC.flatMap { it.dsCon }.find { it.ma == ma }

    /** Danh mục cha chứa danh mục con này, ví dụ "LAPTOP" → danh mục "Đồ điện tử". */
    fun timChaCua(maCon: String?): DanhMuc =
        DS_DANH_MUC.find { cha -> cha.dsCon.any { it.ma == maCon } } ?: DS_DANH_MUC.last()

    // ===================== TÌNH TRẠNG =====================
    /** heSo: hệ số giá so với "Như mới". tyLeSach: % giá bìa khi ước tính giá sách. */
    data class TinhTrang(
        val ma: String,
        val ten: String,
        val heSo: Double,
        val tyLeSach: Double,
        val moTa: String,
        val mau: Int
    )

    val DS_TINH_TRANG = listOf(
        TinhTrang("NHU_MOI", "Như mới", 1.00, 0.60, "Dùng rất ít, không trầy xước, còn đủ phụ kiện", R.color.tt_nhu_moi),
        TinhTrang("TOT", "Tốt", 0.85, 0.50, "Có dấu hiệu sử dụng nhẹ, hoạt động hoàn hảo", R.color.tt_tot),
        TinhTrang("KHA", "Khá", 0.70, 0.40, "Trầy xước hoặc ghi chú rõ, vẫn dùng tốt", R.color.tt_kha),
        TinhTrang("CU", "Cũ", 0.50, 0.30, "Hao mòn nhiều hoặc có lỗi nhỏ, ghi rõ trong mô tả", R.color.tt_cu)
    )

    fun timTinhTrang(ma: String?): TinhTrang = DS_TINH_TRANG.find { it.ma == ma } ?: DS_TINH_TRANG[1]

    // ===================== TRẠNG THÁI TIN ĐĂNG =====================
    const val TIN_DANG_BAN = "DANG_BAN"
    const val TIN_DANG_GIAO_DICH = "DANG_GIAO_DICH"
    const val TIN_DA_BAN = "DA_BAN"
    const val TIN_HET_HAN = "HET_HAN"
    const val TIN_BI_AN = "BI_AN"
    const val TIN_DA_XOA = "DA_XOA"
    const val TIN_BI_GO = "BI_GO"          // quản trị viên gỡ vĩnh viễn sau khi xem báo cáo

    // ===================== BÁO CÁO VI PHẠM =====================
    val LY_DO_BAO_CAO = listOf(
        "Lừa đảo", "Hàng cấm", "Sai danh mục", "Thông tin sai sự thật", "Bùng hẹn nhiều lần", "Spam"
    )

    // ===================== VAI TRÒ =====================
    const val VAI_TRO_NGUOI_DUNG = "NGUOI_DUNG"
    const val VAI_TRO_QUAN_TRI = "QUAN_TRI"

    // ===================== QUY TẮC NGHIỆP VỤ =====================
    const val SO_NGAY_HIEN_TIN = 30          // tin tự hết hạn sau 30 ngày
    const val SO_LAN_GIA_HAN_TOI_DA = 2      // mỗi tin gia hạn tối đa 2 lần
    const val NGUONG_BAO_CAO_TU_AN = 3       // đủ 3 báo cáo thì tin tự ẩn
    const val PHI_DAY_TIN = 10_000L          // phí đẩy tin 3 ngày

    /** Các gói đẩy tin. Người đăng chuyển khoản cho quản trị viên, quản trị viên xác nhận rồi tin mới được đẩy. */
    data class GoiDayTin(val soNgay: Int, val phi: Long, val ten: String)

    val DS_GOI_DAY_TIN = listOf(
        GoiDayTin(3, 10_000L, "Gói 3 ngày"),
        GoiDayTin(7, 20_000L, "Gói 7 ngày mùa tốt nghiệp")
    )

    // ===================== LỊCH HẸN GIAO DỊCH =====================
    // CHO_XAC_NHAN → DA_CHOT → HOAN_TAT, hoặc DA_HUY bất cứ lúc nào trước khi hoàn tất
    const val LICH_CHO_XAC_NHAN = "CHO_XAC_NHAN"
    const val LICH_DA_CHOT = "DA_CHOT"
    const val LICH_HOAN_TAT = "HOAN_TAT"
    const val LICH_DA_HUY = "DA_HUY"

    // Loại thẻ sự kiện trong phòng chat (cột tin_nhan.suKien)
    const val SK_DAT_MUA = "DAT_MUA"
    const val SK_DOI_HEN = "DOI_HEN"
    const val SK_CHOT_HEN = "CHOT_HEN"
    const val SK_HUY_HEN = "HUY_HEN"
    const val SK_NHAC_HEN = "NHAC_HEN"
    const val SK_DA_BAN = "DA_BAN"
    const val SK_MOI_DAT_MUA = "MOI_DAT_MUA"
    const val SK_DANH_GIA = "DANH_GIA"

    const val TIN_NHAN_VAN_BAN = "VAN_BAN"
    const val TIN_NHAN_SU_KIEN = "SU_KIEN"

    val LY_DO_HUY_HEN = listOf("Không tiện giờ hẹn", "Đổi ý, không mua nữa", "Đã mua được món khác", "Lý do khác")
    val LY_DO_TU_CHOI = listOf("Đã bán cho người khác", "Không tiện giờ hẹn", "Địa điểm quá xa", "Lý do khác")

    const val SO_YEU_CAU_CHO_TOI_DA = 5      // BR-33: tối đa 5 yêu cầu mua đang chờ cùng lúc
    const val PHUT_HEN_SOM_NHAT = 30         // BR-37: giờ hẹn sau hiện tại ít nhất 30 phút
    const val SO_NGAY_HEN_TOI_DA = 7         // BR-37: không hẹn quá 7 ngày

    // ===================== THANH TOÁN ĐẨY TIN =====================
    const val YC_CHO_XAC_NHAN = "CHO_XAC_NHAN"
    const val YC_DA_XAC_NHAN = "DA_XAC_NHAN"
    const val YC_TU_CHOI = "TU_CHOI"

    val LY_DO_TU_CHOI_DAY_TIN = listOf(
        "Chưa nhận được tiền", "Số tiền chuyển không đúng", "Sai nội dung chuyển khoản", "Tin không còn bán"
    )

    // Khoá trong bảng cau_hinh: tài khoản ngân hàng nhận tiền đẩy tin (quản trị viên sửa được)
    const val CH_NGAN_HANG = "ngan_hang"
    const val CH_SO_TAI_KHOAN = "so_tai_khoan"
    const val CH_CHU_TAI_KHOAN = "chu_tai_khoan"

    const val MOT_NGAY = 24L * 60 * 60 * 1000
    const val MOT_GIO = 60L * 60 * 1000
    const val MOT_PHUT = 60L * 1000
}
