package com.gocnho.homestay.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.gocnho.homestay.model.NguoiDung;

public class SessionManager {
    private SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences("phien_dang_nhap", Context.MODE_PRIVATE);
    }

    public void luuDangNhap(NguoiDung nguoiDung) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt("maNguoiDung", nguoiDung.getMaNguoiDung());
        editor.putString("hoTen", nguoiDung.getHoTen());
        editor.putString("vaiTro", nguoiDung.getVaiTro());
        editor.apply();
    }

    public boolean daDangNhap() {
        int ma = prefs.getInt("maNguoiDung", 0);
        return ma > 0;
    }

    public int getMaNguoiDung() {
        return prefs.getInt("maNguoiDung", 0);
    }

    public String getHoTen() {
        return prefs.getString("hoTen", "");
    }

    public String getVaiTro() {
        return prefs.getString("vaiTro", "");
    }

    public boolean laNhanVien() {
        return NguoiDung.NHAN_VIEN.equals(getVaiTro());
    }

    public boolean laQuanLy() {
        return NguoiDung.QUAN_LY.equals(getVaiTro());
    }

    public boolean laKhachHang() {
        return NguoiDung.KHACH_HANG.equals(getVaiTro());
    }

    public void dangXuat() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        editor.apply();
    }
}
