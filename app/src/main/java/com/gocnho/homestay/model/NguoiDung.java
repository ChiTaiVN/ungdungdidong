package com.gocnho.homestay.model;

public class NguoiDung {
    // Khách hàng, nhân viên và quản lý chung một bảng, phân biệt bằng cột vaiTro.
    public static final String KHACH_HANG = "KHACH_HANG";
    public static final String NHAN_VIEN = "NHAN_VIEN";
    public static final String QUAN_LY = "QUAN_LY";

    private int maNguoiDung;
    private String tenDangNhap;
    private String matKhau;
    private String hoTen;
    private String soDienThoai;
    private String vaiTro;

    public NguoiDung() {
    }

    public boolean laNhanVien() {
        return NHAN_VIEN.equals(vaiTro);
    }

    public boolean laQuanLy() {
        return QUAN_LY.equals(vaiTro);
    }

    public int getMaNguoiDung() {
        return maNguoiDung;
    }

    public void setMaNguoiDung(int maNguoiDung) {
        this.maNguoiDung = maNguoiDung;
    }

    public String getTenDangNhap() {
        return tenDangNhap;
    }

    public void setTenDangNhap(String tenDangNhap) {
        this.tenDangNhap = tenDangNhap;
    }

    public String getMatKhau() {
        return matKhau;
    }

    public void setMatKhau(String matKhau) {
        this.matKhau = matKhau;
    }

    public String getHoTen() {
        return hoTen;
    }

    public void setHoTen(String hoTen) {
        this.hoTen = hoTen;
    }

    public String getSoDienThoai() {
        return soDienThoai;
    }

    public void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = soDienThoai;
    }

    public String getVaiTro() {
        return vaiTro;
    }

    public void setVaiTro(String vaiTro) {
        this.vaiTro = vaiTro;
    }
}
