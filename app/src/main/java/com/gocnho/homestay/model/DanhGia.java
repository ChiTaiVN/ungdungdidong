package com.gocnho.homestay.model;

public class DanhGia {
    public static final int SO_KY_TU_TOI_DA = 1000;

    private int maDanhGia;
    private int maDatPhong;
    private int soSao;
    private String nhanXet;
    private String ngayDanhGia;

    public DanhGia() {
    }

    // QD07: 1 đến 5 sao, nhận xét tối đa 1.000 ký tự. Trả về null nếu hợp lệ.
    public static String kiemTra(int soSao, String nhanXet) {
        if (soSao < 1 || soSao > 5) {
            return "Vui lòng chọn từ 1 đến 5 sao";
        }
        if (nhanXet != null && nhanXet.length() > SO_KY_TU_TOI_DA) {
            return "Nhận xét tối đa 1.000 ký tự";
        }
        return null;
    }

    public int getMaDanhGia() {
        return maDanhGia;
    }

    public void setMaDanhGia(int maDanhGia) {
        this.maDanhGia = maDanhGia;
    }

    public int getMaDatPhong() {
        return maDatPhong;
    }

    public void setMaDatPhong(int maDatPhong) {
        this.maDatPhong = maDatPhong;
    }

    public int getSoSao() {
        return soSao;
    }

    public void setSoSao(int soSao) {
        this.soSao = soSao;
    }

    public String getNhanXet() {
        return nhanXet;
    }

    public void setNhanXet(String nhanXet) {
        this.nhanXet = nhanXet;
    }

    public String getNgayDanhGia() {
        return ngayDanhGia;
    }

    public void setNgayDanhGia(String ngayDanhGia) {
        this.ngayDanhGia = ngayDanhGia;
    }
}
