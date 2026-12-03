package com.unimarket.du_lieu.dulieu_mau

import androidx.room.withTransaction
import com.unimarket.du_lieu.database.AppDatabase
import com.unimarket.mo_hinh.BaoCao
import com.unimarket.mo_hinh.CauHinh
import com.unimarket.mo_hinh.CuocTroChuyen
import com.unimarket.mo_hinh.LichHen
import com.unimarket.mo_hinh.NguoiDung
import com.unimarket.mo_hinh.ThongBao
import com.unimarket.mo_hinh.TinDang
import com.unimarket.mo_hinh.TinNhan
import com.unimarket.mo_hinh.YeuCauDayTin
import com.unimarket.mo_hinh.YeuThich
import com.unimarket.tien_ich.DinhDang
import com.unimarket.tien_ich.HangSo
import com.unimarket.tien_ich.HangSo.MOT_GIO
import com.unimarket.tien_ich.HangSo.MOT_NGAY
import com.unimarket.tien_ich.LuuAnh
import com.unimarket.tien_ich.MaHoa
import com.unimarket.du_lieu.repository.DanhMucRepository
import com.unimarket.du_lieu.repository.DayTinRepository
import com.unimarket.xu_ly_nghiep_vu.GoiYGia
import com.unimarket.xu_ly_nghiep_vu.QuyTacLichHen
import java.util.Calendar
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Dữ liệu mẫu nạp vào database ở LẦN CHẠY ĐẦU TIÊN (khi bảng nguoi_dung còn trống).
 * Nội dung lấy theo bản thiết kế unimarket-ui.html để demo và để thuật toán gợi ý giá, thống kê có số liệu.
 * Tin đồ điện tử kèm ảnh chụp thật (assets/anh_mau); KHÔNG có tin nhóm Sách – nhóm này thêm tay khi demo.
 * Tất cả tài khoản mẫu dùng chung mật khẩu 123456.
 */
object DuLieuMau {

    /** Mật khẩu chung của mọi tài khoản mẫu (danh sách tài khoản: xem phần 1. Người dùng bên dưới). */
    const val MAT_KHAU_MAU = "123456"

    private val khoa = Mutex()

    /** Nạp dữ liệu mẫu nếu database còn trống. Gọi nhiều lần cũng chỉ nạp một lần. */
    suspend fun napNeuTrong(db: AppDatabase) = khoa.withLock {
        if (db.nguoiDungDao().dem() > 0) return@withLock
        db.withTransaction { nap(db) }
    }

    // ------------------------------------------------------------------
    private suspend fun nap(db: AppDatabase) {
        val bayGio = System.currentTimeMillis()

        // ---------- 1. Người dùng ----------
        fun nd(email: String, hoTen: String, sdt: String, thanhPho: String, vaiTro: String = HangSo.VAI_TRO_NGUOI_DUNG) =
            NguoiDung(
                email = email,
                matKhauMaHoa = MaHoa.bamMatKhau(email, MAT_KHAU_MAU),
                hoTen = hoTen,
                soDienThoai = sdt,
                thanhPho = thanhPho,
                vaiTro = vaiTro,
                ngayTao = bayGio - 60 * MOT_NGAY
            )

        val dsNguoiDung = listOf(
            nd("lan@unimarket.vn", "Nguyễn Thị Lan", "0912345678", "Hà Nội"),
            nd("huy@unimarket.vn", "Phạm Đức Huy", "0987654321", "Hà Nội"),
            nd("admin@unimarket.vn", "Quản trị viên", "0900000000", "Hà Nội", HangSo.VAI_TRO_QUAN_TRI),
            nd("vy@unimarket.vn", "Đinh Khánh Vy", "", ""),          // tài khoản mới, hồ sơ còn thiếu
            nd("minhanh@unimarket.vn", "Trần Minh Anh", "0911000001", "Hà Nội"),
            nd("quanghuy@unimarket.vn", "Lê Quang Huy", "0911000002", "Hà Nội"),
            nd("trang@unimarket.vn", "Phạm Thu Trang", "0911000003", "Hà Nội"),
            nd("nam@unimarket.vn", "Đỗ Văn Nam", "0911000004", "Hà Nội"),
            nd("my@unimarket.vn", "Ngô Hà My", "0911000005", "Hà Nội"),
            nd("hoa@unimarket.vn", "Vũ Thị Hoa", "0911000006", "Hà Nội"),
            nd("long@unimarket.vn", "Bùi Đức Long", "0911000007", "Hà Nội"),
            nd("bao@unimarket.vn", "Huỳnh Gia Bảo", "0911000008", "TP.HCM"),
            nd("linh@unimarket.vn", "Trương Mỹ Linh", "0911000009", "TP.HCM"),
            nd("thanh@unimarket.vn", "Lâm Chí Thanh", "0911000010", "TP.HCM"),
            nd("khoa@unimarket.vn", "Phan Minh Khoa", "0911000011", "Đà Nẵng"),
            nd("tung@unimarket.vn", "Nguyễn Văn Tùng", "0911000012", "Hà Nội"),
            nd("khai@unimarket.vn", "Hoàng Khải", "0911000013", "Hà Nội"),
            nd("thao@unimarket.vn", "Lý Thảo", "0911000014", "Hà Nội")
        )
        val dsId = db.nguoiDungDao().themNhieu(dsNguoiDung)
        // Tra id theo phần trước @ của email cho dễ đọc: id("lan"), id("huy")...
        val theoEmail = dsNguoiDung.map { it.email.substringBefore('@') }.zip(dsId).toMap()
        fun id(ten: String) = theoEmail.getValue(ten)

        // ---------- 2. Tin đăng ----------
        /** Ảnh mẫu đóng gói trong app (assets/anh_mau, nguồn ghi ở NGUON_ANH.md). */
        fun anhMau(vararg ten: String) = ten.joinToString(";") { "${LuuAnh.TIEN_TO_ASSET}anh_mau/$it.jpg" }

        fun tin(
            ban: String, tieuDe: String, maCon: String, gia: Long, tinhTrang: String, thanhPho: String,
            gioTruoc: Double, moTa: String = "", thuocTinh: String = "", giaGoc: Long? = null, namMua: Int? = null,
            trangThai: String = HangSo.TIN_DANG_BAN, giaBan: Long? = null, banCachDayNgay: Double? = null,
            mua: String? = null, luotXem: Int = 0, dayTin: Boolean = false, soLanGiaHan: Int = 0, soBaoCao: Int = 0,
            anh: String = ""
        ): TinDang {
            val ngayTao = bayGio - (gioTruoc * MOT_GIO).toLong()
            return TinDang(
                nguoiBanId = id(ban),
                tieuDe = tieuDe,
                moTa = moTa,
                danhMucCha = HangSo.timChaCua(maCon).ma,
                danhMucCon = maCon,
                gia = gia,
                giaGoc = giaGoc,
                namMua = namMua,
                tinhTrang = tinhTrang,
                thuocTinh = thuocTinh,
                anh = anh,
                thanhPho = thanhPho,
                trangThai = trangThai,
                giaBan = giaBan,
                ngayBan = banCachDayNgay?.let { bayGio - (it * MOT_NGAY).toLong() },
                nguoiMuaId = mua?.let { id(it) },
                luotXem = luotXem,
                soBaoCao = soBaoCao,
                soLanGiaHan = soLanGiaHan,
                soLanDayTin = if (dayTin) 1 else 0,
                doanhThuDayTin = if (dayTin) HangSo.PHI_DAY_TIN else 0,
                dayTinDen = if (dayTin) bayGio + 2 * MOT_NGAY else null,
                tuKhoa = DinhDang.boDau("$tieuDe $moTa"),
                ngayTao = ngayTao,
                ngayCapNhat = ngayTao,
                ngayHetHan = ngayTao + HangSo.SO_NGAY_HIEN_TIN * MOT_NGAY
            )
        }

        // Ghi chú: dữ liệu mẫu KHÔNG có tin nhóm Sách – nhóm này sẽ được thêm tay khi demo.
        val ban = HangSo.TIN_DA_BAN
        val dsTin = listOf(
            // ===== ĐỒ ĐIỆN TỬ – có ảnh chụp thật =====
            tin("quanghuy", "Laptop Dell Inspiron 15 cũ, RAM 4GB, SSD 128GB", "LAPTOP", 2_500_000, "KHA", "Hà Nội", 20.0,
                "Máy cũ dùng học Word, Excel, Zoom vẫn mượt sau khi thay SSD. Pin yếu, cần cắm sạc khi dùng lâu. Vỏ trầy theo thời gian.",
                "Hãng: Dell\nModel: Inspiron 15 (dòng 1525)\nRAM / Ổ cứng: 4GB / SSD 128GB\nNăm mua: 2017\nBảo hành: Hết",
                giaGoc = 12_000_000, namMua = 2017, luotXem = 128, dayTin = true, anh = anhMau("dell_1", "dell_2")),
            tin("my", "Máy tính Casio FX-580VN X", "MAY_TINH_CAM_TAY", 350_000, "NHU_MOI", "Hà Nội", 24.0,
                "Mua đầu năm, dùng rất ít, còn hộp và sách hướng dẫn. Được mang vào phòng thi.", "Hãng: Casio\nModel: FX-580VN X",
                giaGoc = 680_000, luotXem = 41, anh = anhMau("casio580_1", "casio580_5")),
            tin("linh", "Tai nghe chụp tai Sony, màu trắng", "PHU_KIEN", 350_000, "TOT", "TP.HCM", 12.0,
                "Âm bass ổn, đệm tai còn đẹp, dây dài 1,2 m. Hợp nghe nhạc, học online.",
                "Hãng: Sony\nKết nối: Dây 3,5 mm\nNăm mua: 2024", giaGoc = 600_000, namMua = 2024, luotXem = 38, dayTin = true,
                anh = anhMau("sony_1")),
            tin("khoa", "iPhone 11 64GB, có đủ màu", "DIEN_THOAI", 4_200_000, "TOT", "Đà Nẵng", 16.0,
                "Gom máy của cả nhóm bạn đi du học: đen, trắng, đỏ, tím, xanh. Máy zin, pin trên 85%. Nhắn tin để chọn màu.",
                "Hãng: Apple\nModel: iPhone 11\nDung lượng: 64GB\nNăm mua: 2021", giaGoc = 17_000_000, namMua = 2021, luotXem = 90,
                anh = anhMau("iphone11_1")),
            tin("thanh", "Samsung Galaxy A52 128GB", "DIEN_THOAI", 3_500_000, "TOT", "TP.HCM", 48.0,
                "Máy đẹp, pin tốt, kèm ốp. Ảnh chụp lúc mới mua ở cửa hàng.", "Hãng: Samsung\nModel: Galaxy A52",
                giaGoc = 8_000_000, namMua = 2022, luotXem = 33, anh = anhMau("galaxy_1")),
            tin("my", "MacBook Air M1 2020 8/256", "LAPTOP", 13_500_000, "TOT", "Hà Nội", 72.0,
                "Pin 89%, không cấn móp, màu xám.", "Hãng: Apple\nModel: MacBook Air M1\nNăm mua: 2021",
                giaGoc = 22_000_000, namMua = 2021, luotXem = 70, anh = anhMau("macbook_1", "macbook_2")),
            tin("lan", "Casio FX-570ES Plus", "MAY_TINH_CAM_TAY", 200_000, "TOT", "Hà Nội", 32 * 24.0,
                "Máy còn tốt, đủ chức năng, kèm nắp trượt.", "Hãng: Casio\nModel: FX-570ES Plus",
                trangThai = HangSo.TIN_HET_HAN, soLanGiaHan = 1, luotXem = 30, anh = anhMau("casio570_1", "casio570_2")),
            tin("lan", "Chuột Logitech M310 không dây", "PHU_KIEN", 150_000, "TOT", "Hà Nội", 12 * 24.0,
                "Bấm êm, dùng pin AA, kèm đầu thu USB.", "Hãng: Logitech\nModel: M310",
                trangThai = ban, giaBan = 140_000, banCachDayNgay = 2.0, mua = "huy",
                anh = anhMau("logitech_1", "logitech_2", "logitech_3")),
            tin("linh", "Bàn phím cơ 65% (68 phím), keycap nhiều màu", "PHU_KIEN", 650_000, "TOT", "TP.HCM", 18 * 24.0,
                "Switch êm, đủ keycap, kèm dây cáp.", "Bố cục: 65%\nKết nối: Dây USB-C",
                trangThai = ban, giaBan = 600_000, banCachDayNgay = 4.0, mua = "bao", anh = anhMau("banphim_1", "banphim_2")),
            // Mẫu giá "Casio FX-580VN X" ở nhiều thành phố → gợi ý giá cho đồ điện tử có dữ liệu so sánh
            tin("nam", "Casio FX-580VN X còn bảo hành", "MAY_TINH_CAM_TAY", 380_000, "NHU_MOI", "Hà Nội", 10 * 24.0,
                "Còn bảo hành 1 năm, đủ hộp.", "Hãng: Casio\nModel: FX-580VN X",
                trangThai = ban, giaBan = 360_000, banCachDayNgay = 7.0, mua = "long", anh = anhMau("casio580_2")),
            tin("hoa", "Máy tính Casio 580VN X", "MAY_TINH_CAM_TAY", 320_000, "TOT", "Hà Nội", 20 * 24.0,
                "Dùng 1 năm, phím bấm tốt, có trầy nhẹ.", "Hãng: Casio\nModel: FX-580VN X",
                trangThai = ban, giaBan = 300_000, banCachDayNgay = 15.0, mua = "trang", anh = anhMau("casio580_3")),
            tin("bao", "Casio FX-580VN X chính hãng", "MAY_TINH_CAM_TAY", 340_000, "TOT", "TP.HCM", 3 * 24.0,
                "Máy chính hãng, đủ chức năng thi.", "Hãng: Casio\nModel: FX-580VN X", luotXem = 20,
                anh = anhMau("casio580_4")),

            // ===== ĐỒ DÙNG – có ảnh chụp thật =====
            tin("trang", "Bàn gấp kèm 4 ghế nhựa, gấp gọn như vali", "NOI_THAT", 300_000, "TOT", "Hà Nội", 30.0,
                "Bàn và ghế gấp gọn thành một khối, có quai xách. Hợp phòng trọ nhỏ hoặc đi dã ngoại.",
                "Chất liệu: Nhựa, khung nhôm\nKích thước mở: 85 × 65 cm", trangThai = HangSo.TIN_DANG_GIAO_DICH,
                luotXem = 54, dayTin = true, anh = anhMau("bangap_1")),
            tin("nam", "Quạt cây đứng 3 cánh, chân tròn", "GIA_DUNG", 180_000, "TOT", "Hà Nội", 5.0,
                "Quạt chạy êm, đủ 3 số, chỉnh được độ cao. Chuyển trọ nên bán lại.", "Loại: Quạt cây\nNăm mua: 2024",
                namMua = 2024, luotXem = 22, anh = anhMau("quatcay_1")),
            tin("long", "Nồi cơm điện 1,8 lít nắp kính", "GIA_DUNG", 250_000, "KHA", "Hà Nội", 72.0,
                "Nấu vẫn ngon, kèm cốc đong gạo. Lòng nồi hơi tróc chống dính ở đáy.", "Dung tích: 1,8 lít\nNăm mua: 2023",
                namMua = 2023, luotXem = 29, anh = anhMau("noicom_1")),
            tin("thanh", "Xe đạp đường phố 26 inch, có giỏ sau", "XE_DAP", 900_000, "KHA", "TP.HCM", 40.0,
                "Xe đi êm, vừa thay lốp sau, có chắn bùn và đèn.", "Loại xe: Đường phố\nCỡ bánh: 26 inch",
                luotXem = 44, anh = anhMau("xedap_1")),
            tin("lan", "Quạt bàn 3 cánh 30 cm", "GIA_DUNG", 120_000, "TOT", "Hà Nội", 18 * 24.0,
                "Quạt chạy êm, 3 tốc độ, có chế độ xoay.", "Đường kính cánh: 30 cm\nNăm mua: 2024", namMua = 2024,
                luotXem = 18, anh = anhMau("quatban_1")),
            tin("lan", "Kệ sách gỗ 4 tầng", "NOI_THAT", 300_000, "TOT", "Hà Nội", 10 * 24.0,
                "Kệ chắc chắn, tháo lắp dễ, cao khoảng 1 m.", "Chất liệu: Gỗ ép phủ veneer\nKích thước: 80 × 106 cm",
                trangThai = HangSo.TIN_DANG_GIAO_DICH, luotXem = 54, anh = anhMau("kesach_1")),
            tin("thao", "Áo hoodie đen in hoạ tiết, size L", "THOI_TRANG", 120_000, "KHA", "Hà Nội", 9 * 24.0,
                "Mặc vài lần, không xù lông.", trangThai = ban, giaBan = 100_000, banCachDayNgay = 3.0, mua = "my",
                anh = anhMau("hoodie_1")),
            tin("hoa", "Nồi lẩu điện mini 1,5L", "GIA_DUNG", 160_000, "TOT", "Hà Nội", 20 * 24.0,
                "Dùng 1 học kỳ, nấu lẩu 2–3 người vừa đủ. Ảnh lúc đang dùng.", trangThai = ban, giaBan = 150_000,
                banCachDayNgay = 5.0, mua = "huy", anh = anhMau("noilau_1")),
            tin("khoa", "Xe đạp mini bánh nhỏ màu vàng", "XE_DAP", 1_200_000, "TOT", "Đà Nẵng", 30 * 24.0,
                "Xe nhẹ, phanh tốt, có baga sau.", trangThai = ban, giaBan = 1_100_000, banCachDayNgay = 10.0, mua = "khai",
                anh = anhMau("xemini_1")),
            tin("khai", "Ghế xoay văn phòng có tay vịn", "NOI_THAT", 450_000, "KHA", "Hà Nội", 96.0,
                "Ghế còn chắc, đệm hơi xẹp, bánh xe trơn.", luotXem = 14, anh = anhMau("ghexoay_1")),
            tin("trang", "Đèn bàn học LED chống cận", "KHAC", 90_000, "NHU_MOI", "Hà Nội", 10.0,
                "3 chế độ sáng, sạc USB, đế gỗ tre.", luotXem = 5, anh = anhMau("denban_1")),

            // ===== Tin bị báo cáo (màn kiểm duyệt của quản trị) =====
            // Tin lừa đảo dùng ảnh máy thật lấy trên mạng, giá rẻ bất thường → đủ 3 báo cáo nên đã tự ẩn
            tin("khai", "iPhone 13 Pro Max giá 2 triệu, cần cọc trước", "DIEN_THOAI", 2_000_000, "NHU_MOI", "Hà Nội", 14.0,
                "Chuyển khoản cọc trước 500k để giữ máy.", "Hãng: Apple\nModel: iPhone 13 Pro Max",
                trangThai = HangSo.TIN_BI_AN, soBaoCao = 3, luotXem = 60, anh = anhMau("iphone13_1", "iphone13_2")),
            tin("thao", "Áo khoác đồng phục khoa", "KHAC", 80_000, "TOT", "Hà Nội", 60.0,
                "Size M, mặc vài lần.", soBaoCao = 1, luotXem = 11, anh = anhMau("aokhoac_1", "aokhoac_2"))
        )
        db.danhMucDao().themNhieu(DanhMucRepository.dongMacDinh())
        val idTin = db.tinDangDao().themNhieu(ganGoiYGia(dsTin))
        fun tinCo(tieuDe: String) = idTin[dsTin.indexOfFirst { it.tieuDe == tieuDe }]

        // ---------- 3. Yêu thích ----------
        db.yeuThichDao().themNhieu(
            listOf(
                YeuThich(id("lan"), tinCo("Máy tính Casio FX-580VN X")),
                YeuThich(id("lan"), tinCo("Laptop Dell Inspiron 15 cũ, RAM 4GB, SSD 128GB")),
                YeuThich(id("huy"), tinCo("MacBook Air M1 2020 8/256"))
            )
        )

        // ---------- 4. Báo cáo vi phạm ----------
        val iphone = tinCo("iPhone 13 Pro Max giá 2 triệu, cần cọc trước")
        val aoKhoac = tinCo("Áo khoác đồng phục khoa")
        db.baoCaoDao().themNhieu(
            listOf(
                BaoCao(tinDangId = iphone, nguoiBaoCaoId = id("huy"), lyDo = "Lừa đảo", ghiChu = "Đòi chuyển cọc trước", ngayTao = bayGio - 10 * MOT_GIO),
                BaoCao(tinDangId = iphone, nguoiBaoCaoId = id("nam"), lyDo = "Lừa đảo", ngayTao = bayGio - 4 * MOT_GIO),
                BaoCao(tinDangId = iphone, nguoiBaoCaoId = id("lan"), lyDo = "Thông tin sai sự thật", ghiChu = "Giá rẻ bất thường, ảnh lấy trên mạng", ngayTao = bayGio - 3 * MOT_GIO),
                BaoCao(tinDangId = aoKhoac, nguoiBaoCaoId = id("lan"), lyDo = "Sai danh mục", ngayTao = bayGio - 30 * MOT_GIO)
            )
        )
        // Thông báo kiểm duyệt tương ứng (giống khi báo cáo thật trong app)
        fun tbQuanTri(tin: Long, tieuDe: String, noiDung: String, gioTruoc: Int) = ThongBao(
            nguoiNhanId = id("admin"), loai = "BAO_CAO", tieuDe = tieuDe, noiDung = noiDung,
            loaiLienKet = "KIEM_DUYET", lienKetId = tin, daDay = true, thoiGian = bayGio - gioTruoc * MOT_GIO
        )
        listOf(
            tbQuanTri(aoKhoac, "Có tin bị báo cáo", "“Áo khoác đồng phục khoa” bị báo cáo: Sai danh mục (1/3). Đủ 3 báo cáo tin sẽ tự ẩn.", 30),
            tbQuanTri(iphone, "Có tin bị báo cáo", "“iPhone 13 Pro Max giá 2 triệu, cần cọc trước” bị báo cáo: Lừa đảo (2/3). Đủ 3 báo cáo tin sẽ tự ẩn.", 4),
            tbQuanTri(iphone, "Tin đã tự ẩn – cần xử lý", "“iPhone 13 Pro Max giá 2 triệu, cần cọc trước” bị 3 người báo cáo (mới nhất: Thông tin sai sự thật) nên đã tạm ẩn. Vào Kiểm duyệt để giữ hoặc gỡ tin.", 3)
        ).forEach { db.thongBaoDao().them(it) }
        db.thongBaoDao().them(
            ThongBao(
                nguoiNhanId = id("khai"), loai = "TIN_BI_AN", tieuDe = "Tin đang tạm ẩn",
                noiDung = "“iPhone 13 Pro Max giá 2 triệu, cần cọc trước” bị báo cáo 3 lần nên tạm ẩn, chờ quản trị viên xem xét.",
                loaiLienKet = "TIN_CUA_TOI", lienKetId = iphone, daDay = true, thoiGian = bayGio - 3 * MOT_GIO
            )
        )

        // ---------- 5. Phòng chat, lịch hẹn, đánh giá ----------
        napGiaoDich(db, bayGio, dsTin, idTin, ::id, ::tinCo)

        // ---------- 6. Đẩy tin có thanh toán ----------
        // Tài khoản nhận tiền MẪU (quản trị viên sửa trong Quản trị → Thanh toán đẩy tin)
        db.dayTinDao().luuCauHinh(
            listOf(
                CauHinh(HangSo.CH_NGAN_HANG, "Vietcombank"),
                CauHinh(HangSo.CH_SO_TAI_KHOAN, "1023456789"),
                CauHinh(HangSo.CH_CHU_TAI_KHOAN, "UNIMARKET ADMIN")
            )
        )
        // Các tin đang nổi bật trong dữ liệu mẫu = yêu cầu đã được quản trị viên xác nhận
        dsTin.forEachIndexed { i, t ->
            if (t.soLanDayTin == 0) return@forEachIndexed
            db.dayTinDao().them(
                YeuCauDayTin(
                    tinDangId = idTin[i], nguoiBanId = t.nguoiBanId, soNgay = 3, phi = HangSo.PHI_DAY_TIN,
                    noiDungChuyenKhoan = DayTinRepository.noiDungChuyenKhoan(idTin[i]), trangThai = HangSo.YC_DA_XAC_NHAN,
                    nguoiXuLyId = id("admin"), ngayTao = bayGio - MOT_NGAY - 2 * MOT_GIO, ngayXuLy = bayGio - MOT_NGAY
                )
            )
        }
        // Một yêu cầu đang chờ: Lan vừa chuyển khoản đẩy tin quạt → quản trị viên có việc để demo
        val quatLan = tinCo("Quạt bàn 3 cánh 30 cm")
        val ycCho = db.dayTinDao().them(
            YeuCauDayTin(
                tinDangId = quatLan, nguoiBanId = id("lan"), soNgay = 3, phi = HangSo.PHI_DAY_TIN,
                noiDungChuyenKhoan = DayTinRepository.noiDungChuyenKhoan(quatLan), ngayTao = bayGio - 20 * 60_000
            )
        )
        db.thongBaoDao().them(
            ThongBao(
                nguoiNhanId = id("admin"), loai = "DAY_TIN_CHO", tieuDe = "Có yêu cầu đẩy tin cần xác nhận",
                noiDung = "Nguyễn Thị Lan báo đã chuyển 10.000đ (ND: ${DayTinRepository.noiDungChuyenKhoan(quatLan)}) để đẩy " +
                    "“Quạt bàn 3 cánh 30 cm” 3 ngày. Kiểm tra tài khoản rồi xác nhận.",
                loaiLienKet = "DUYET_DAY_TIN", lienKetId = ycCho, daDay = true, thoiGian = bayGio - 20 * 60_000
            )
        )
    }

    /**
     * Mô phỏng "giá gợi ý lúc đăng" cho tin mẫu: mỗi tin chạy thuật toán GoiYGia với các tin đăng TRƯỚC nó
     * (tin bán sau thời điểm đó coi như còn đang rao). Nhờ vậy KPI-07 (tỷ lệ dùng giá gợi ý)
     * và KPI-08 (sai số MAPE) có số liệu ngay từ đầu.
     */
    private fun ganGoiYGia(ds: List<TinDang>): List<TinDang> {
        val nam = Calendar.getInstance().get(Calendar.YEAR)
        return ds.mapIndexed { i, t ->
            val truoc = ds.filterIndexed { j, m ->
                j != i && m.danhMucCon == t.danhMucCon && m.ngayTao < t.ngayTao &&
                    m.ngayTao >= t.ngayTao - GoiYGia.SO_NGAY_LAY_MAU * MOT_NGAY
            }.map { m ->
                if (m.trangThai == HangSo.TIN_DA_BAN && (m.ngayBan ?: Long.MAX_VALUE) > t.ngayTao) m.copy(trangThai = HangSo.TIN_DANG_BAN) else m
            }
            val kq = GoiYGia.tinh(
                dsMau = GoiYGia.chonMau(t.tieuDe, truoc, boQuaId = -1),
                tinhTrang = t.tinhTrang, thanhPho = t.thanhPho,
                laSach = HangSo.timChaCua(t.danhMucCon).ma == HangSo.SACH,
                maDanhMucCon = t.danhMucCon, giaGoc = t.giaGoc, namMua = t.namMua, namHienTai = nam
            )
            if (!kq.coGoiY) t else t.copy(
                giaGoiY = kq.giaGoiY, goiYThap = kq.giaThap, goiYCao = kq.giaCao,
                doTinCay = kq.doTinCay.name, soMau = if (kq.tuDuLieuThat) kq.soMau else null
            )
        }
    }

    /**
     * Giao dịch mẫu:
     * (a) Mỗi tin ĐÃ BÁN có người mua → một phòng chat + lịch HOAN_TAT + đánh giá (người bán có điểm sao thật).
     * (b) 4 cuộc trao đổi đang diễn ra ở các trạng thái khác nhau để demo tab Tin nhắn và thanh ghim.
     */
    private suspend fun napGiaoDich(
        db: AppDatabase, bayGio: Long, dsTin: List<TinDang>, idTin: List<Long>,
        id: (String) -> Long, tinCo: (String) -> Long
    ) {
        val cuocDao = db.cuocTroChuyenDao()
        val lichDao = db.lichHenDao()
        val tinNhanDao = db.tinNhanDao()
        fun luc(gioTruoc: Double) = bayGio - (gioTruoc * MOT_GIO).toLong()
        fun chu(cuoc: Long, nguoi: Long, noiDung: String, thoiGian: Long) =
            TinNhan(cuocTroChuyenId = cuoc, nguoiGuiId = nguoi, noiDung = noiDung, thoiGian = thoiGian)
        fun suKien(cuoc: Long, nguoi: Long, loai: String, cumTu: String, thoiGian: Long, lich: LichHen? = null) =
            TinNhan(
                cuocTroChuyenId = cuoc, nguoiGuiId = nguoi, loai = HangSo.TIN_NHAN_SU_KIEN, noiDung = cumTu, suKien = loai,
                thoiGianHen = lich?.thoiGianHen, thoiGian = thoiGian
            )
        fun sao(n: Int) = "★".repeat(n) + "☆".repeat(5 - n)

        // (a) Tin đã bán → đánh giá
        val dsSao = listOf(5, 4, 5, 5, 4, 5)
        val dsNhanXet = listOf(
            "Người bán nhiệt tình, đồ đúng mô tả", "Đúng hẹn, hàng như ảnh", "Giao dịch nhanh gọn",
            "Hàng ok, giá hợp lý", "Bạn bán dễ thương, sẽ ủng hộ tiếp", ""
        )
        var thuTu = 0
        dsTin.forEachIndexed { i, t ->
            val nguoiMua = t.nguoiMuaId ?: return@forEachIndexed
            val ngayBan = t.ngayBan ?: return@forEachIndexed
            val soSao = dsSao[thuTu % dsSao.size]
            val nhanXet = dsNhanXet[thuTu % dsNhanXet.size]
            thuTu++
            val gia = DinhDang.gia(t.giaBan ?: t.gia)
            val cuoc = cuocDao.them(
                CuocTroChuyen(
                    tinDangId = idTin[i], nguoiMuaId = nguoiMua, nguoiBanId = t.nguoiBanId,
                    tinNhanCuoi = "Đánh giá ${sao(soSao)}", capNhatLuc = ngayBan + MOT_GIO
                )
            )
            val lich = LichHen(
                cuocTroChuyenId = cuoc, tinDangId = idTin[i], nguoiMuaId = nguoiMua, nguoiBanId = t.nguoiBanId,
                thoiGianHen = ngayBan,
                trangThai = HangSo.LICH_HOAN_TAT, nguoiDeXuatId = nguoiMua, soSao = soSao, nhanXet = nhanXet.ifEmpty { null },
                ngayTao = ngayBan - MOT_NGAY, ngayChot = ngayBan - MOT_NGAY + MOT_GIO, hetHanLuc = ngayBan
            )
            lichDao.them(lich)
            val danhGia = "đánh giá người bán ${sao(soSao)}" + if (nhanXet.isNotEmpty()) " · “$nhanXet”" else ""
            tinNhanDao.themNhieu(
                listOf(
                    chu(cuoc, nguoiMua, "Chào bạn, món này còn không?", ngayBan - MOT_NGAY - MOT_GIO),
                    chu(cuoc, t.nguoiBanId, "Còn bạn nhé", ngayBan - MOT_NGAY - 30 * 60_000),
                    suKien(cuoc, nguoiMua, HangSo.SK_DAT_MUA, "gửi yêu cầu mua", ngayBan - MOT_NGAY, lich),
                    suKien(cuoc, t.nguoiBanId, HangSo.SK_CHOT_HEN, "xác nhận · lịch hẹn đã chốt, hai bên nhắn nơi gặp cụ thể nhé", ngayBan - MOT_NGAY + MOT_GIO, lich),
                    suKien(cuoc, t.nguoiBanId, HangSo.SK_DA_BAN, "đánh dấu đã bán · $gia", ngayBan),
                    suKien(cuoc, nguoiMua, HangSo.SK_DANH_GIA, danhGia, ngayBan + MOT_GIO)
                )
            )
        }

        // (b) Các cuộc trao đổi đang diễn ra; giờ hẹn lấy theo gợi ý "Mai 11:30", "Mai 17:00"
        val goiY = QuyTacLichHen.goiYGioHen(bayGio).toMap()
        val mai1130 = goiY.getValue("Mai 11:30")
        val mai1700 = goiY.getValue("Mai 17:00")

        // 1. Huy đặt mua quạt của Lan → CHỜ LAN XÁC NHẬN (cùng với Trang ở mục 4: Lan thấy "2 người đang hỏi mua")
        val quat = tinCo("Quạt bàn 3 cánh 30 cm")
        val c1 = cuocDao.them(
            CuocTroChuyen(
                tinDangId = quat, nguoiMuaId = id("huy"), nguoiBanId = id("lan"),
                tinNhanCuoi = "Mình lấy luôn nếu quạt ok", chuaDocNguoiBan = 2, capNhatLuc = luc(0.08)
            )
        )
        val l1 = LichHen(
            cuocTroChuyenId = c1, tinDangId = quat, nguoiMuaId = id("huy"), nguoiBanId = id("lan"),
            thoiGianHen = mai1130, loiNhan = "Mình lấy luôn nếu quạt ok",
            nguoiDeXuatId = id("huy"), ngayTao = luc(0.1), hetHanLuc = luc(0.1) + MOT_NGAY
        )
        lichDao.them(l1)
        tinNhanDao.themNhieu(
            listOf(
                chu(c1, id("huy"), "Chào bạn, quạt còn không?", luc(5.0)),
                chu(c1, id("lan"), "Còn bạn nhé, quạt mình dùng kỹ lắm", luc(4.5)),
                suKien(c1, id("huy"), HangSo.SK_DAT_MUA, "gửi yêu cầu mua", luc(0.1), l1),
                chu(c1, id("huy"), "Mình lấy luôn nếu quạt ok", luc(0.08))
            )
        )

        // 2. Huy chỉ nhắn tin trả giá laptop Dell của Quang Huy → CHƯA ĐẶT MUA
        val dell = tinCo("Laptop Dell Inspiron 15 cũ, RAM 4GB, SSD 128GB")
        val c2 = cuocDao.them(
            CuocTroChuyen(
                tinDangId = dell, nguoiMuaId = id("huy"), nguoiBanId = id("quanghuy"),
                tinNhanCuoi = "Mình để 2,3 triệu kèm chuột nhé", chuaDocNguoiMua = 1, capNhatLuc = luc(2.0)
            )
        )
        tinNhanDao.themNhieu(
            listOf(
                chu(c2, id("huy"), "Máy học Zoom có giật không bạn? Bớt còn 2 triệu được không?", luc(3.0)),
                chu(c2, id("quanghuy"), "Mình để 2,3 triệu kèm chuột nhé", luc(2.0))
            )
        )

        // 3. Lan mua Casio của My → ĐÃ CHỐT HẸN, tin chuyển "Đang giao dịch"
        val casio = tinCo("Máy tính Casio FX-580VN X")
        val c3 = cuocDao.them(
            CuocTroChuyen(
                tinDangId = casio, nguoiMuaId = id("lan"), nguoiBanId = id("my"),
                tinNhanCuoi = "Ok bạn, 5h chiều mai gặp ở thư viện tầng 1 trường FTU nhé", capNhatLuc = luc(18.0)
            )
        )
        val l3 = LichHen(
            cuocTroChuyenId = c3, tinDangId = casio, nguoiMuaId = id("lan"), nguoiBanId = id("my"),
            thoiGianHen = mai1700, trangThai = HangSo.LICH_DA_CHOT,
            nguoiDeXuatId = id("lan"), ngayTao = luc(20.0), ngayChot = luc(19.0), hetHanLuc = luc(20.0) + MOT_NGAY
        )
        lichDao.them(l3)
        tinNhanDao.themNhieu(
            listOf(
                chu(c3, id("lan"), "Máy còn bảo hành không bạn?", luc(21.0)),
                chu(c3, id("my"), "Còn 6 tháng nhé, đủ hộp", luc(20.5)),
                suKien(c3, id("lan"), HangSo.SK_DAT_MUA, "gửi yêu cầu mua", luc(20.0), l3),
                suKien(c3, id("my"), HangSo.SK_CHOT_HEN, "xác nhận · lịch hẹn đã chốt", luc(19.0), l3),
                chu(c3, id("lan"), "Mình gặp ở đâu nhé?", luc(18.5)),
                chu(c3, id("my"), "Ok bạn, 5h chiều mai gặp ở thư viện tầng 1 trường FTU nhé", luc(18.0))
            )
        )
        db.tinDangDao().layTheoId(casio)?.let { db.tinDangDao().capNhat(it.copy(trangThai = HangSo.TIN_DANG_GIAO_DICH)) }

        // 4. Trang hỏi quạt của Lan → CHƯA ĐẶT MUA, Lan chưa đọc
        val c4 = cuocDao.them(
            CuocTroChuyen(
                tinDangId = quat, nguoiMuaId = id("trang"), nguoiBanId = id("lan"),
                tinNhanCuoi = "Quạt còn chạy êm không bạn?", chuaDocNguoiBan = 1, capNhatLuc = luc(1.0)
            )
        )
        tinNhanDao.them(chu(c4, id("trang"), "Quạt còn chạy êm không bạn?", luc(1.0)))

        // Thông báo đi kèm (trung tâm thông báo làm ở Sprint 5)
        val tb = db.thongBaoDao()
        tb.them(
            ThongBao(
                nguoiNhanId = id("lan"), loai = "DAT_MUA", tieuDe = "Có người muốn mua",
                noiDung = "Phạm Đức Huy muốn mua “Quạt bàn 3 cánh 30 cm” · hẹn lúc ${DinhDang.gioHen(mai1130, bayGio)}",
                loaiLienKet = "CHAT", lienKetId = c1, daDay = true, thoiGian = luc(0.1)
            )
        )
        for (nguoi in listOf(id("lan"), id("my"))) {
            tb.them(
                ThongBao(
                    nguoiNhanId = nguoi, loai = "CHOT_HEN", tieuDe = "Đã chốt hẹn",
                    noiDung = "hẹn lúc ${DinhDang.gioHen(mai1700, bayGio)} · “Máy tính Casio FX-580VN X”",
                    loaiLienKet = "CHAT", lienKetId = c3, daDay = true, daDoc = nguoi == id("my"), thoiGian = luc(19.0)
                )
            )
        }
    }
}

