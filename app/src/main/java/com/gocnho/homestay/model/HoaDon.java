package com.gocnho.homestay.model;

public class HoaDon {
    public static final String TIEN_MAT = "TIEN_MAT";
    public static final String CHUYEN_KHOAN = "CHUYEN_KHOAN";

    private int maHoaDon;
    private int maDatPhong;
    private long tienPhong;
    private long tienDichVu;
    private long phiDenBu;
    private long tienCoc;
    private long tongTien;
    private String phuongThuc;
    private String ngayLap;

    public HoaDon() {
    }

    // QD06: tổng = tiền phòng + tiền dịch vụ + phí đền bù - tiền cọc; ra số âm thì lấy 0.
    public long tinhTongTien() {
        long tong = tienPhong + tienDichVu + phiDenBu - tienCoc;
        if (tong < 0) {
            tong = 0;
        }
        return tong;
    }

    public static String tenPhuongThuc(String phuongThuc) {
        if (TIEN_MAT.equals(phuongThuc)) {
            return "Tiền mặt";
        } else if (CHUYEN_KHOAN.equals(phuongThuc)) {
            return "Chuyển khoản";
        } else {
            return phuongThuc;
        }
    }

    public int getMaHoaDon() {
        return maHoaDon;
    }

    public void setMaHoaDon(int maHoaDon) {
        this.maHoaDon = maHoaDon;
    }

    public int getMaDatPhong() {
        return maDatPhong;
    }

    public void setMaDatPhong(int maDatPhong) {
        this.maDatPhong = maDatPhong;
    }

    public long getTienPhong() {
        return tienPhong;
    }

    public void setTienPhong(long tienPhong) {
        this.tienPhong = tienPhong;
    }

    public long getTienDichVu() {
        return tienDichVu;
    }

    public void setTienDichVu(long tienDichVu) {
        this.tienDichVu = tienDichVu;
    }

    public long getPhiDenBu() {
        return phiDenBu;
    }

    public void setPhiDenBu(long phiDenBu) {
        this.phiDenBu = phiDenBu;
    }

    public long getTienCoc() {
        return tienCoc;
    }

    public void setTienCoc(long tienCoc) {
        this.tienCoc = tienCoc;
    }

    public long getTongTien() {
        return tongTien;
    }

    public void setTongTien(long tongTien) {
        this.tongTien = tongTien;
    }

    public String getPhuongThuc() {
        return phuongThuc;
    }

    public void setPhuongThuc(String phuongThuc) {
        this.phuongThuc = phuongThuc;
    }

    public String getNgayLap() {
        return ngayLap;
    }

    public void setNgayLap(String ngayLap) {
        this.ngayLap = ngayLap;
    }
}
