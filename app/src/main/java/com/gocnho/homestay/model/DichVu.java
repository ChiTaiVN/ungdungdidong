package com.gocnho.homestay.model;

import com.gocnho.homestay.utils.DinhDang;

public class DichVu {
    private int maDichVu;
    private String tenDichVu;
    private long donGia;

    public DichVu() {
    }

    // Spinner ở M07 gọi toString() để lấy chữ hiển thị cho mỗi dịch vụ.
    @Override
    public String toString() {
        return tenDichVu + " - " + DinhDang.tien(donGia);
    }

    public int getMaDichVu() {
        return maDichVu;
    }

    public void setMaDichVu(int maDichVu) {
        this.maDichVu = maDichVu;
    }

    public String getTenDichVu() {
        return tenDichVu;
    }

    public void setTenDichVu(String tenDichVu) {
        this.tenDichVu = tenDichVu;
    }

    public long getDonGia() {
        return donGia;
    }

    public void setDonGia(long donGia) {
        this.donGia = donGia;
    }
}
