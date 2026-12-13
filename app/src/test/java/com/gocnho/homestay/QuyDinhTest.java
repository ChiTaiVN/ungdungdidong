package com.gocnho.homestay;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.gocnho.homestay.model.DanhGia;
import com.gocnho.homestay.model.DatPhong;
import com.gocnho.homestay.model.HoaDon;
import com.gocnho.homestay.model.Phong;
import com.gocnho.homestay.model.SuDungDichVu;
import com.gocnho.homestay.utils.DinhDang;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class QuyDinhTest {

    /** Tạo đơn P101 hai đêm, nhận phòng vào ngày ngayNhan. */
    private DatPhong taoDon(LocalDate ngayNhan, String trangThai) {
        DatPhong don = new DatPhong();
        don.setNgayNhan(ngayNhan.toString());
        don.setNgayTra(ngayNhan.plusDays(2).toString());
        don.setSoKhach(2);
        don.setTienCoc(210000);
        don.setTrangThai(trangThai);
        return don;
    }

    private Phong taoPhongP101(String trangThai) {
        Phong phong = new Phong();
        phong.setSoPhong("P101");
        phong.setGiaMotDem(350000);
        phong.setSucChua(2);
        phong.setTrangThai(trangThai);
        return phong;
    }

    @Test
    public void tienPhongVaTienCoc_haiDem350000() {
        DatPhong don = new DatPhong();
        don.setNgayNhan("2026-12-01");
        don.setNgayTra("2026-12-03");
        assertEquals(2, don.tinhSoDem());
        assertEquals(700000, don.tinhTienPhong(350000));
        assertEquals(210000, don.tinhTienCoc(350000));
    }

    @Test
    public void kiemTraNgayDat() {
        LocalDate homNay = LocalDate.now();
        assertNull(DatPhong.kiemTraNgayDat(homNay, homNay.plusDays(2), 2));
        assertNotNull("ngày trả bằng ngày nhận", DatPhong.kiemTraNgayDat(homNay, homNay, 2));
        assertNotNull("ngày trả trước ngày nhận", DatPhong.kiemTraNgayDat(homNay.plusDays(3), homNay.plusDays(1), 2));
        assertNotNull("ngày nhận đã qua", DatPhong.kiemTraNgayDat(homNay.minusDays(1), homNay.plusDays(1), 2));
        assertNotNull("số khách bằng 0", DatPhong.kiemTraNgayDat(homNay, homNay.plusDays(1), 0));
    }

    @Test
    public void chiHuyDuocKhiChuaNhanPhong() {
        LocalDate ngay = LocalDate.of(2026, 12, 5);
        assertTrue(taoDon(ngay, DatPhong.CHO_XAC_NHAN).coTheHuy());
        assertTrue(taoDon(ngay, DatPhong.DA_XAC_NHAN).coTheHuy());
        assertFalse(taoDon(ngay, DatPhong.DANG_O).coTheHuy());
        assertFalse(taoDon(ngay, DatPhong.DA_TRA).coTheHuy());
        assertFalse(taoDon(ngay, DatPhong.DA_HUY).coTheHuy());
    }

    @Test
    public void tienHoan_theoMoc24Gio() {
        // Ngày nhận 05/12: mốc 14:00 ngày 05/12, hạn chót được hoàn là 14:00 ngày 04/12
        LocalDate ngayNhan = LocalDate.of(2026, 12, 5);
        DatPhong daXacNhan = taoDon(ngayNhan, DatPhong.DA_XAC_NHAN);
        DatPhong choXacNhan = taoDon(ngayNhan, DatPhong.CHO_XAC_NHAN);

        assertEquals("trước 3 ngày", 210000, daXacNhan.tinhTienHoan(LocalDateTime.of(2026, 12, 2, 9, 0)));
        assertEquals("đúng ranh giới 24 giờ", 210000, daXacNhan.tinhTienHoan(LocalDateTime.of(2026, 12, 4, 14, 0)));
        assertEquals("trễ 1 phút", 0, daXacNhan.tinhTienHoan(LocalDateTime.of(2026, 12, 4, 14, 1)));
        assertEquals("sáng ngày nhận", 0, daXacNhan.tinhTienHoan(LocalDateTime.of(2026, 12, 5, 8, 0)));
        assertEquals("chờ xác nhận chưa có cọc", 0, choXacNhan.tinhTienHoan(LocalDateTime.of(2026, 12, 1, 9, 0)));
    }

    @Test
    public void dieuKienNhanPhong() {
        LocalDate homNay = LocalDate.now();
        DatPhong don = taoDon(homNay, DatPhong.DA_XAC_NHAN);
        Phong sanSang = taoPhongP101(Phong.SAN_SANG);

        assertNull(don.kiemTraNhanPhong(sanSang, 2, "079123456789"));
        assertNotNull("đơn chưa xác nhận", taoDon(homNay, DatPhong.CHO_XAC_NHAN).kiemTraNhanPhong(sanSang, 2, "079123456789"));
        assertNotNull("chưa tới ngày nhận", taoDon(homNay.plusDays(1), DatPhong.DA_XAC_NHAN).kiemTraNhanPhong(sanSang, 2, "079123456789"));
        assertNotNull("phòng chờ dọn", don.kiemTraNhanPhong(taoPhongP101(Phong.CHO_DON), 2, "079123456789"));
        assertNotNull("thiếu giấy tờ", don.kiemTraNhanPhong(sanSang, 2, "  "));
        assertNotNull("vượt sức chứa", don.kiemTraNhanPhong(sanSang, 3, "079123456789"));
        assertNotNull("số khách 0", don.kiemTraNhanPhong(sanSang, 0, "079123456789"));
    }

    @Test
    public void thanhTienDichVu() {
        SuDungDichVu xeMay = new SuDungDichVu();
        xeMay.setSoLuong(1);
        xeMay.setDonGia(150000);
        SuDungDichVu giatUi = new SuDungDichVu();
        giatUi.setSoLuong(2);
        giatUi.setDonGia(50000);
        assertEquals(150000, xeMay.thanhTien());
        assertEquals(100000, giatUi.thanhTien());
    }

    @Test
    public void tongTienHoaDon() {
        HoaDon hoaDon = new HoaDon();
        hoaDon.setTienPhong(700000);
        hoaDon.setTienDichVu(200000);
        hoaDon.setPhiDenBu(0);
        hoaDon.setTienCoc(210000);
        assertEquals("kịch bản demo", 690000, hoaDon.tinhTongTien());

        hoaDon.setPhiDenBu(300000);
        assertEquals("có đền bù", 990000, hoaDon.tinhTongTien());

        HoaDon soAm = new HoaDon();
        soAm.setTienPhong(100000);
        soAm.setTienCoc(210000);
        assertEquals("ra số âm thì lấy 0", 0, soAm.tinhTongTien());
    }

    @Test
    public void kiemTraDanhGia() {
        assertNull(DanhGia.kiemTra(5, "Rất tốt"));
        assertNull(DanhGia.kiemTra(1, null));
        assertNotNull(DanhGia.kiemTra(0, ""));
        assertNotNull(DanhGia.kiemTra(6, ""));
        StringBuilder dai = new StringBuilder();
        for (int i = 0; i < 1000; i++) {
            dai.append("a");
        }
        assertNull("đúng 1.000 ký tự", DanhGia.kiemTra(4, dai.toString()));
        dai.append("a");
        assertNotNull("1.001 ký tự", DanhGia.kiemTra(4, dai.toString()));
    }

    @Test
    public void dinhDangTienVaNgay() {
        assertEquals("690.000 đ", DinhDang.tien(690000));
        assertEquals("0 đ", DinhDang.tien(0));
        assertEquals("1.200.000 đ", DinhDang.tien(1200000));
        assertEquals("01/12/2026", DinhDang.ngayHienThi("2026-12-01"));
        assertEquals("09:30 01/12/2026", DinhDang.thoiGianHienThi("2026-12-01 09:30"));
    }
}
