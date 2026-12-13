package com.gocnho.homestay;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.gocnho.homestay.database.DatabaseHelper;
import com.gocnho.homestay.model.DatPhong;
import com.gocnho.homestay.model.DichVu;
import com.gocnho.homestay.model.HoaDon;
import com.gocnho.homestay.model.NguoiDung;
import com.gocnho.homestay.model.Phong;
import com.gocnho.homestay.model.SuDungDichVu;
import com.gocnho.homestay.utils.LoiNghiepVu;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.LocalDate;
import java.util.ArrayList;

@RunWith(AndroidJUnit4.class)
public class KichBanDemoTest {

    private static final String TEN_CSDL = "kiem_thu_homestay.db";

    private Context context;
    private DatabaseHelper db;

    @Before
    public void taoCsdlMoi() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(TEN_CSDL);
        db = new DatabaseHelper(context, TEN_CSDL);
    }

    @After
    public void xoaCsdl() {
        db.close();
        context.deleteDatabase(TEN_CSDL);
    }

    private int maNguoiDung(String tenDangNhap) {
        NguoiDung nguoiDung = db.dangNhap(tenDangNhap, "123456");
        assertNotNull("không đăng nhập được " + tenDangNhap, nguoiDung);
        return nguoiDung.getMaNguoiDung();
    }

    private Phong phong(String soPhong) {
        for (Phong p : db.layTatCaPhong()) {
            if (p.getSoPhong().equals(soPhong)) {
                return p;
            }
        }
        throw new AssertionError("không có phòng " + soPhong);
    }

    /** Ngày cách hôm nay soNgay ngày, dạng yyyy-MM-dd. */
    private String ngay(int soNgay) {
        return LocalDate.now().plusDays(soNgay).toString();
    }

    private boolean coPhong(ArrayList<Phong> danhSach, String soPhong) {
        for (Phong p : danhSach) {
            if (p.getSoPhong().equals(soPhong)) {
                return true;
            }
        }
        return false;
    }

    /** Đặt, xác nhận, nhận phòng P101 hôm nay 2 đêm cho khach01; trả về mã đơn. */
    private int taoDonDangO() throws LoiNghiepVu {
        int maDon = db.taoDonDatPhong(maNguoiDung("khach01"), phong("P101").getMaPhong(), ngay(0), ngay(2), 2);
        db.xacNhanDon(maDon);
        db.nhanPhong(maDon, "079123456789", 2);
        return maDon;
    }

    @Test
    public void duLieuMau_vaDangNhap() {
        assertTrue(db.dangNhap("nhanvien", "123456").laNhanVien());
        assertFalse(db.dangNhap("khach01", "123456").laNhanVien());
        assertNotNull(db.dangNhap("khach02", "123456"));
        assertNull("sai mật khẩu", db.dangNhap("khach01", "654321"));
        assertNull("không tồn tại", db.dangNhap("khongco", "123456"));
        assertTrue(db.tonTaiTenDangNhap("khach01"));
        assertFalse(db.tonTaiTenDangNhap("khongco"));
        assertEquals(6, db.layTatCaPhong().size());
        assertEquals(350000, phong("P101").getGiaMotDem());
        assertEquals(4, db.layDanhSachDichVu().size());
        assertEquals(0, db.demSoDanhGia());
        assertEquals(0.0, db.tinhDiemTrungBinh(), 0.001);
    }

    @Test
    public void dangKy_taoKhachHang_khongTrungTen() throws LoiNghiepVu {
        db.dangKyKhachHang("Khách mới", "0911111111", "khach03", "abcdef");
        NguoiDung moi = db.dangNhap("khach03", "abcdef");
        assertNotNull(moi);
        assertEquals(NguoiDung.KHACH_HANG, moi.getVaiTro());
        assertThrows(LoiNghiepVu.class, () -> db.dangKyKhachHang("X", "0911111112", "khach01", "abcdef"));
    }

    /** Kịch bản demo: đặt, xác nhận, nhận phòng, dịch vụ, trả phòng, dọn, đánh giá, hủy. */
    @Test
    public void kichBanDemo_tronVong() throws LoiNghiepVu {
        int khach01 = maNguoiDung("khach01");
        int khach02 = maNguoiDung("khach02");
        int p101 = phong("P101").getMaPhong();

        // khach01 đặt P101 2 đêm từ hôm nay: cọc 210.000 đ, Chờ xác nhận
        int maDon = db.taoDonDatPhong(khach01, p101, ngay(0), ngay(2), 2);
        DatPhong don = db.layDatPhong(maDon);
        assertEquals(DatPhong.CHO_XAC_NHAN, don.getTrangThai());
        assertEquals(210000, don.getTienCoc());
        assertEquals(700000, don.tinhTienPhong(350000));

        // nhân viên xác nhận, nhận phòng
        db.xacNhanDon(maDon);
        assertEquals(DatPhong.DA_XAC_NHAN, db.layDatPhong(maDon).getTrangThai());
        db.nhanPhong(maDon, "079123456789", 2);
        assertEquals(DatPhong.DANG_O, db.layDatPhong(maDon).getTrangThai());
        assertEquals(Phong.CO_KHACH, phong("P101").getTrangThai());
        assertTrue(db.layDatPhong(maDon).getThongTinKhaiBao().contains("079123456789"));

        // ghi thuê xe máy và giặt ủi: 200.000 đ
        ArrayList<DichVu> danhMuc = db.layDanhSachDichVu();
        db.ghiNhanDichVu(maDon, danhMuc.get(0).getMaDichVu(), 1);
        db.ghiNhanDichVu(maDon, danhMuc.get(1).getMaDichVu(), 1);
        assertEquals(200000, db.tinhTienDichVu(maDon));

        // trả phòng, đền bù 0, tiền mặt: 690.000 đ
        HoaDon hoaDon = db.thanhToan(maDon, 0, HoaDon.TIEN_MAT);
        assertEquals(690000, hoaDon.getTongTien());
        HoaDon daLuu = db.layHoaDon(maDon);
        assertEquals(700000, daLuu.getTienPhong());
        assertEquals(200000, daLuu.getTienDichVu());
        assertEquals(210000, daLuu.getTienCoc());
        assertEquals(690000, daLuu.getTongTien());
        assertEquals(HoaDon.TIEN_MAT, daLuu.getPhuongThuc());
        assertEquals(DatPhong.DA_TRA, db.layDatPhong(maDon).getTrangThai());
        assertEquals(Phong.CHO_DON, phong("P101").getTrangThai());
        assertThrows("không lập hóa đơn lần hai", LoiNghiepVu.class, () -> db.thanhToan(maDon, 0, HoaDon.TIEN_MAT));

        // dọn xong
        db.donXong(p101);
        assertEquals(Phong.SAN_SANG, phong("P101").getTrangThai());

        // khach01 đánh giá 5 sao
        db.danhGia(maDon, khach01, 5, "Phòng sạch, chủ nhà thân thiện");
        assertEquals(1, db.demSoDanhGia());
        assertEquals(5.0, db.tinhDiemTrungBinh(), 0.001);

        // khach02 đặt P101 từ 3 ngày sau; khach01 tìm những ngày đó không thấy P101; khach02 hủy được hoàn 100%
        int maDon2 = db.taoDonDatPhong(khach02, p101, ngay(3), ngay(4), 2);
        db.xacNhanDon(maDon2);
        assertFalse(coPhong(db.timPhongTrong(ngay(3), ngay(4), 2), "P101"));
        long tienHoan = db.huyDatPhong(maDon2, khach02);
        assertEquals(105000, tienHoan);
        assertEquals(DatPhong.DA_HUY, db.layDatPhong(maDon2).getTrangThai());
        assertEquals(105000, db.layDatPhong(maDon2).getTienHoan());
        assertTrue("hủy xong thì phòng trống lại", coPhong(db.timPhongTrong(ngay(3), ngay(4), 2), "P101"));
    }

    @Test
    public void datPhong_khongChoTrungNgay_nhungChoNoiTiep() throws LoiNghiepVu {
        int khach01 = maNguoiDung("khach01");
        int khach02 = maNguoiDung("khach02");
        int p101 = phong("P101").getMaPhong();
        db.taoDonDatPhong(khach01, p101, ngay(1), ngay(3), 2);

        // Đơn Chờ xác nhận vẫn giữ lịch
        assertFalse(coPhong(db.timPhongTrong(ngay(2), ngay(4), 2), "P101"));
        assertThrows(LoiNghiepVu.class, () -> db.taoDonDatPhong(khach02, p101, ngay(2), ngay(4), 2));

        // Nhận đúng ngày khách trước trả: được
        assertTrue(coPhong(db.timPhongTrong(ngay(3), ngay(5), 2), "P101"));
        db.taoDonDatPhong(khach02, p101, ngay(3), ngay(5), 2);

        // Sức chứa và ngày không hợp lệ
        assertTrue(db.timPhongTrong(ngay(10), ngay(11), 4).isEmpty());
        assertEquals(3, db.timPhongTrong(ngay(10), ngay(11), 3).size());
        assertThrows("quá sức chứa", LoiNghiepVu.class, () -> db.taoDonDatPhong(khach01, p101, ngay(10), ngay(11), 3));
        assertThrows("trả bằng nhận", LoiNghiepVu.class, () -> db.taoDonDatPhong(khach01, p101, ngay(10), ngay(10), 1));
        assertThrows("ngày đã qua", LoiNghiepVu.class, () -> db.taoDonDatPhong(khach01, p101, ngay(-1), ngay(1), 1));
    }

    @Test
    public void tuChoiDon_phongTrongLai() throws LoiNghiepVu {
        int p102 = phong("P102").getMaPhong();
        int maDon = db.taoDonDatPhong(maNguoiDung("khach01"), p102, ngay(1), ngay(2), 1);
        db.tuChoiDon(maDon);
        assertEquals(DatPhong.DA_HUY, db.layDatPhong(maDon).getTrangThai());
        db.taoDonDatPhong(maNguoiDung("khach02"), p102, ngay(1), ngay(2), 1);
        assertThrows(LoiNghiepVu.class, () -> db.xacNhanDon(maDon));
    }

    @Test
    public void huyDon_cacTruongHop() throws LoiNghiepVu {
        int khach01 = maNguoiDung("khach01");
        int khach02 = maNguoiDung("khach02");
        int p103 = phong("P103").getMaPhong();

        int choXacNhan = db.taoDonDatPhong(khach01, p103, ngay(5), ngay(6), 1);
        assertThrows("khách khác", LoiNghiepVu.class, () -> db.huyDatPhong(choXacNhan, khach02));
        assertEquals("chờ xác nhận hoàn 0", 0, db.huyDatPhong(choXacNhan, khach01));
        assertThrows("không hủy lần hai", LoiNghiepVu.class, () -> db.huyDatPhong(choXacNhan, khach01));

        // Ngày nhận là hôm nay: đã quá hạn chót (14:00 hôm qua) nên không hoàn
        int homNay = db.taoDonDatPhong(khach01, p103, ngay(0), ngay(1), 1);
        db.xacNhanDon(homNay);
        assertEquals(0, db.huyDatPhong(homNay, khach01));

        int dangO = taoDonDangO();
        assertThrows("đang ở không hủy được", LoiNghiepVu.class, () -> db.huyDatPhong(dangO, khach01));
    }

    @Test
    public void nhanPhong_baoLoiKhiKhongDuDieuKien() throws LoiNghiepVu {
        int p201 = phong("P201").getMaPhong();
        int maDon = db.taoDonDatPhong(maNguoiDung("khach01"), p201, ngay(0), ngay(1), 2);

        assertThrows("chưa xác nhận", LoiNghiepVu.class, () -> db.nhanPhong(maDon, "079123456789", 2));
        db.xacNhanDon(maDon);
        assertThrows("thiếu giấy tờ", LoiNghiepVu.class, () -> db.nhanPhong(maDon, "", 2));
        assertThrows("vượt sức chứa", LoiNghiepVu.class, () -> db.nhanPhong(maDon, "079123456789", 4));
        assertEquals(DatPhong.DA_XAC_NHAN, db.layDatPhong(maDon).getTrangThai());
        assertEquals(Phong.SAN_SANG, phong("P201").getTrangThai());

        int sapToi = db.taoDonDatPhong(maNguoiDung("khach02"), p201, ngay(3), ngay(4), 2);
        db.xacNhanDon(sapToi);
        assertThrows("chưa tới ngày nhận", LoiNghiepVu.class, () -> db.nhanPhong(sapToi, "079123456789", 2));

        db.nhanPhong(maDon, "079123456789", 3);
        assertEquals(Phong.CO_KHACH, phong("P201").getTrangThai());
    }

    @Test
    public void dichVu_giuGiaLucGhi_vaXoaDongNham() throws LoiNghiepVu {
        int maDon = taoDonDangO();
        DichVu xeMay = db.layDanhSachDichVu().get(0);
        assertThrows("số lượng 0", LoiNghiepVu.class, () -> db.ghiNhanDichVu(maDon, xeMay.getMaDichVu(), 0));

        db.ghiNhanDichVu(maDon, xeMay.getMaDichVu(), 2);
        // Đổi giá trong danh mục sau khi đã ghi: dòng đã ghi vẫn giữ giá cũ
        db.getWritableDatabase().execSQL("UPDATE DichVu SET donGia = 999000 WHERE maDichVu = " + xeMay.getMaDichVu());
        ArrayList<SuDungDichVu> daGhi = db.layDichVuCuaDon(maDon);
        assertEquals(1, daGhi.size());
        assertEquals(150000, daGhi.get(0).getDonGia());
        assertEquals(300000, db.tinhTienDichVu(maDon));

        int maSuDung = daGhi.get(0).getMaSuDung();
        db.xoaDichVuDaGhi(maSuDung);
        assertEquals(0, db.tinhTienDichVu(maDon));
        assertThrows("xóa lần hai", LoiNghiepVu.class, () -> db.xoaDichVuDaGhi(maSuDung));

        int chuaO = db.taoDonDatPhong(maNguoiDung("khach02"), phong("P202").getMaPhong(), ngay(1), ngay(2), 1);
        assertThrows("đơn chưa nhận phòng", LoiNghiepVu.class, () -> db.ghiNhanDichVu(chuaO, xeMay.getMaDichVu(), 1));
    }

    @Test
    public void thanhToan_coDenBu_chuyenKhoan() throws LoiNghiepVu {
        int maDon = taoDonDangO();
        HoaDon xemTruoc = db.tinhHoaDon(maDon, 300000);
        assertEquals(790000, xemTruoc.getTongTien());   // 700.000 + 0 + 300.000 - 210.000
        assertNull("xem trước chưa lưu", db.layHoaDon(maDon));
        assertThrows("đền bù âm", LoiNghiepVu.class, () -> db.thanhToan(maDon, -5, HoaDon.TIEN_MAT));
        HoaDon hoaDon = db.thanhToan(maDon, 300000, HoaDon.CHUYEN_KHOAN);
        assertEquals(790000, hoaDon.getTongTien());
        assertEquals(HoaDon.CHUYEN_KHOAN, db.layHoaDon(maDon).getPhuongThuc());
    }

    /** Lỗi xảy ra giữa transaction thanh toán thì cả hóa đơn và trạng thái đơn đều không bị lưu. */
    @Test
    public void thanhToan_loiGiuaChung_thiKhongLuuGi() throws LoiNghiepVu {
        int maDon = taoDonDangO();
        // Giả lập lỗi: cấm cập nhật bảng Phong, nên bước 3 của thanhToan sẽ lỗi
        db.getWritableDatabase().execSQL("CREATE TRIGGER gia_lap_loi BEFORE UPDATE ON Phong "
                + "BEGIN SELECT RAISE(ABORT, 'gia lap loi'); END");
        boolean coLoi = false;
        try {
            db.thanhToan(maDon, 0, HoaDon.TIEN_MAT);
        } catch (Exception e) {
            coLoi = true;
        }
        assertTrue(coLoi);
        assertNull("hóa đơn đã bị hủy theo", db.layHoaDon(maDon));
        assertEquals("đơn vẫn Đang ở", DatPhong.DANG_O, db.layDatPhong(maDon).getTrangThai());
        assertEquals("phòng vẫn Có khách", Phong.CO_KHACH, phong("P101").getTrangThai());
    }

    @Test
    public void danhGia_dieuKien_vaDiemTrungBinh() throws LoiNghiepVu {
        int khach01 = maNguoiDung("khach01");
        int maDon = taoDonDangO();
        assertThrows("chưa trả phòng", LoiNghiepVu.class, () -> db.danhGia(maDon, khach01, 5, ""));
        db.thanhToan(maDon, 0, HoaDon.TIEN_MAT);
        assertThrows("6 sao", LoiNghiepVu.class, () -> db.danhGia(maDon, khach01, 6, ""));
        assertThrows("khách khác", LoiNghiepVu.class, () -> db.danhGia(maDon, maNguoiDung("khach02"), 4, ""));
        db.danhGia(maDon, khach01, 4, "");
        assertThrows("đánh giá lại", LoiNghiepVu.class, () -> db.danhGia(maDon, khach01, 5, ""));

        db.donXong(phong("P101").getMaPhong());
        int maDon2 = db.taoDonDatPhong(khach01, phong("P101").getMaPhong(), ngay(0), ngay(1), 1);
        db.xacNhanDon(maDon2);
        db.nhanPhong(maDon2, "079123456789", 1);
        db.thanhToan(maDon2, 0, HoaDon.TIEN_MAT);
        db.danhGia(maDon2, khach01, 2, "Hơi ồn");
        assertEquals(2, db.demSoDanhGia());
        assertEquals(3.0, db.tinhDiemTrungBinh(), 0.001);
    }

    @Test
    public void duLieuConSauKhiDongMoLai() throws LoiNghiepVu {
        int maDon = db.taoDonDatPhong(maNguoiDung("khach01"), phong("P301").getMaPhong(), ngay(1), ngay(2), 1);
        db.close();
        db = new DatabaseHelper(context, TEN_CSDL);
        assertEquals(DatPhong.CHO_XAC_NHAN, db.layDatPhong(maDon).getTrangThai());
        assertEquals("dữ liệu mẫu không bị chèn lại", 6, db.layTatCaPhong().size());
    }
}
