package com.gocnho.homestay.utils;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class DinhDang {
    public static String tien(long soTien) {
        DecimalFormatSymbols kyHieu = new DecimalFormatSymbols();
        kyHieu.setGroupingSeparator('.');
        DecimalFormat mau = new DecimalFormat("#,##0", kyHieu);
        return mau.format(soTien) + " đ";
    }

    public static String ngayHienThi(String ngay) {
        LocalDate ngayDoc = LocalDate.parse(ngay);
        return ngayDoc.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    public static String ngayHienThi(LocalDate ngay) {
        return ngay.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    public static String thoiGianHienTai() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    public static String thoiGianHienThi(String thoiGian) {
        LocalDateTime thoiDiem = LocalDateTime.parse(thoiGian, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        return thoiDiem.format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"));
    }
}
