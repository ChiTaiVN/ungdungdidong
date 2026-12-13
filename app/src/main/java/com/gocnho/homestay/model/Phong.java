package com.gocnho.homestay.model;

public class Phong {
    public static final String SAN_SANG = "SAN_SANG";
    public static final String CO_KHACH = "CO_KHACH";
    public static final String CHO_DON = "CHO_DON";

    private int maPhong;
    private String soPhong;
    private String loaiPhong;
    private long giaMotDem;
    private int sucChua;
    private String trangThai;

    public Phong() {
    }

    public static String tenTrangThai(String trangThai) {
        if (SAN_SANG.equals(trangThai)) {
            return "Sẵn sàng";
        } else if (CO_KHACH.equals(trangThai)) {
            return "Có khách";
        } else if (CHO_DON.equals(trangThai)) {
            return "Chờ dọn";
        } else {
            return trangThai;
        }
    }

    public int getMaPhong() {
        return maPhong;
    }

    public void setMaPhong(int maPhong) {
        this.maPhong = maPhong;
    }

    public String getSoPhong() {
        return soPhong;
    }

    public void setSoPhong(String soPhong) {
        this.soPhong = soPhong;
    }

    public String getLoaiPhong() {
        return loaiPhong;
    }

    public void setLoaiPhong(String loaiPhong) {
        this.loaiPhong = loaiPhong;
    }

    public long getGiaMotDem() {
        return giaMotDem;
    }

    public void setGiaMotDem(long giaMotDem) {
        this.giaMotDem = giaMotDem;
    }

    public int getSucChua() {
        return sucChua;
    }

    public void setSucChua(int sucChua) {
        this.sucChua = sucChua;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }
}
