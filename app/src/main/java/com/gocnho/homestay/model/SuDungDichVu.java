package com.gocnho.homestay.model;

public class SuDungDichVu {
    private int maSuDung;
    private int maDatPhong;
    private int maDichVu;
    private int soLuong;
    // QD04: giá chép từ bảng DichVu lúc ghi, để sau này đổi giá cũng không làm sai hóa đơn cũ.
    private long donGia;
    private String thoiGian;

    public SuDungDichVu() {
    }

    public long thanhTien() {
        long thanhTien = soLuong * donGia;
        return thanhTien;
    }

    public int getMaSuDung() {
        return maSuDung;
    }

    public void setMaSuDung(int maSuDung) {
        this.maSuDung = maSuDung;
    }

    public int getMaDatPhong() {
        return maDatPhong;
    }

    public void setMaDatPhong(int maDatPhong) {
        this.maDatPhong = maDatPhong;
    }

    public int getMaDichVu() {
        return maDichVu;
    }

    public void setMaDichVu(int maDichVu) {
        this.maDichVu = maDichVu;
    }

    public int getSoLuong() {
        return soLuong;
    }

    public void setSoLuong(int soLuong) {
        this.soLuong = soLuong;
    }

    public long getDonGia() {
        return donGia;
    }

    public void setDonGia(long donGia) {
        this.donGia = donGia;
    }

    public String getThoiGian() {
        return thoiGian;
    }

    public void setThoiGian(String thoiGian) {
        this.thoiGian = thoiGian;
    }
}
