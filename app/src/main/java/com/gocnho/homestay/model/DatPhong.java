package com.gocnho.homestay.model;

import com.gocnho.homestay.utils.DinhDang;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class DatPhong {
    public static final String CHO_XAC_NHAN = "CHO_XAC_NHAN";
    public static final String DA_XAC_NHAN = "DA_XAC_NHAN";
    public static final String DANG_O = "DANG_O";
    public static final String DA_TRA = "DA_TRA";
    public static final String DA_HUY = "DA_HUY";

    // QD01: tiền cọc = 30% tiền phòng. QD02: hủy trước 24 giờ so với 14:00 ngày nhận thì được hoàn cọc.
    public static final int TY_LE_COC = 30;
    public static final int GIO_NHAN_PHONG = 14;
    public static final int SO_GIO_DUOC_HOAN = 24;

    private int maDatPhong;
    private int maKhach;
    private int maPhong;
    private String ngayNhan;
    private String ngayTra;
    private int soKhach;
    private long tienCoc;
    private String trangThai;
    private String thongTinKhaiBao;
    private long tienHoan;

    public DatPhong() {
    }

    public long tinhSoDem() {
        LocalDate nhan = LocalDate.parse(ngayNhan);
        LocalDate tra = LocalDate.parse(ngayTra);
        long soDem = ChronoUnit.DAYS.between(nhan, tra);
        return soDem;
    }

    // QD01: tiền phòng = số đêm x giá một đêm.
    // Giá một đêm nằm ở bảng Phong (không phải cột của DatPhong) nên phải truyền vào.
    public long tinhTienPhong(long giaMotDem) {
        long soDem = tinhSoDem();
        long tienPhong = soDem * giaMotDem;
        return tienPhong;
    }

    // QD01: ví dụ tiền phòng 700.000 đ thì cọc 210.000 đ.
    public long tinhTienCoc(long giaMotDem) {
        long tienPhong = tinhTienPhong(giaMotDem);
        long tienCoc = tienPhong * TY_LE_COC / 100;
        return tienCoc;
    }

    // Trả về null nếu hợp lệ, ngược lại trả về câu báo lỗi để hiện cho khách.
    public static String kiemTraNgayDat(LocalDate ngayNhan, LocalDate ngayTra, int soKhach) {
        LocalDate homNay = LocalDate.now();
        if (ngayNhan.isBefore(homNay)) {
            return "Ngày nhận phòng không được trước hôm nay";
        }
        if (!ngayTra.isAfter(ngayNhan)) {
            return "Ngày trả phòng phải sau ngày nhận phòng";
        }
        if (soKhach <= 0) {
            return "Số khách phải lớn hơn 0";
        }
        return null;
    }

    // QD02: chỉ hủy được khi chưa nhận phòng (Chờ xác nhận hoặc Đã xác nhận).
    public boolean coTheHuy() {
        if (CHO_XAC_NHAN.equals(trangThai)) {
            return true;
        }
        if (DA_XAC_NHAN.equals(trangThai)) {
            return true;
        }
        return false;
    }

    // QD02: đơn Chờ xác nhận chưa có cọc nên hoàn 0.
    // Đơn Đã xác nhận: hủy không muộn hơn 14:00 ngày nhận trừ 24 giờ thì hoàn 100% cọc (đúng 24 giờ vẫn hoàn),
    // muộn hơn thì hoàn 0. Ví dụ nhận 05/12: hủy trước hoặc đúng 14:00 ngày 04/12 mới được hoàn.
    public long tinhTienHoan(LocalDateTime thoiDiemHuy) {
        if (!DA_XAC_NHAN.equals(trangThai)) {
            return 0;
        }
        LocalDate ngay = LocalDate.parse(ngayNhan);
        LocalDateTime gioNhanPhong = ngay.atTime(GIO_NHAN_PHONG, 0);
        LocalDateTime hanChotDuocHoan = gioNhanPhong.minusHours(SO_GIO_DUOC_HOAN);
        if (thoiDiemHuy.isAfter(hanChotDuocHoan)) {
            return 0;
        }
        return tienCoc;
    }

    // QD03: nhận phòng khi đơn Đã xác nhận, đúng ngày nhận, phòng Sẵn sàng, có CCCD/hộ chiếu,
    // số khách thực tế không vượt sức chứa. Trả về null nếu đủ, ngược lại trả về lý do.
    public String kiemTraNhanPhong(Phong phong, int soKhachThucTe, String giayTo) {
        if (!DA_XAC_NHAN.equals(trangThai)) {
            return "Đơn đang ở trạng thái " + tenTrangThai(trangThai) + ", chỉ nhận phòng cho đơn Đã xác nhận";
        }
        String homNay = LocalDate.now().toString();
        if (!ngayNhan.equals(homNay)) {
            return "Chỉ nhận phòng đúng ngày nhận đã đặt (" + DinhDang.ngayHienThi(ngayNhan) + ")";
        }
        if (!Phong.SAN_SANG.equals(phong.getTrangThai())) {
            return "Phòng " + phong.getSoPhong() + " đang " + Phong.tenTrangThai(phong.getTrangThai())
                    + ", phải Sẵn sàng mới nhận được";
        }
        if (giayTo == null || giayTo.trim().isEmpty()) {
            return "Vui lòng nhập số CCCD hoặc hộ chiếu";
        }
        if (soKhachThucTe <= 0) {
            return "Số khách thực tế phải lớn hơn 0";
        }
        if (soKhachThucTe > phong.getSucChua()) {
            return "Phòng " + phong.getSoPhong() + " chỉ chứa tối đa " + phong.getSucChua() + " khách";
        }
        return null;
    }

    public static String tenTrangThai(String trangThai) {
        if (CHO_XAC_NHAN.equals(trangThai)) {
            return "Chờ xác nhận";
        } else if (DA_XAC_NHAN.equals(trangThai)) {
            return "Đã xác nhận";
        } else if (DANG_O.equals(trangThai)) {
            return "Đang ở";
        } else if (DA_TRA.equals(trangThai)) {
            return "Đã trả phòng";
        } else if (DA_HUY.equals(trangThai)) {
            return "Đã hủy";
        } else {
            return trangThai;
        }
    }

    public int getMaDatPhong() {
        return maDatPhong;
    }

    public void setMaDatPhong(int maDatPhong) {
        this.maDatPhong = maDatPhong;
    }

    public int getMaKhach() {
        return maKhach;
    }

    public void setMaKhach(int maKhach) {
        this.maKhach = maKhach;
    }

    public int getMaPhong() {
        return maPhong;
    }

    public void setMaPhong(int maPhong) {
        this.maPhong = maPhong;
    }

    public String getNgayNhan() {
        return ngayNhan;
    }

    public void setNgayNhan(String ngayNhan) {
        this.ngayNhan = ngayNhan;
    }

    public String getNgayTra() {
        return ngayTra;
    }

    public void setNgayTra(String ngayTra) {
        this.ngayTra = ngayTra;
    }

    public int getSoKhach() {
        return soKhach;
    }

    public void setSoKhach(int soKhach) {
        this.soKhach = soKhach;
    }

    public long getTienCoc() {
        return tienCoc;
    }

    public void setTienCoc(long tienCoc) {
        this.tienCoc = tienCoc;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    public String getThongTinKhaiBao() {
        return thongTinKhaiBao;
    }

    public void setThongTinKhaiBao(String thongTinKhaiBao) {
        this.thongTinKhaiBao = thongTinKhaiBao;
    }

    public long getTienHoan() {
        return tienHoan;
    }

    public void setTienHoan(long tienHoan) {
        this.tienHoan = tienHoan;
    }
}
