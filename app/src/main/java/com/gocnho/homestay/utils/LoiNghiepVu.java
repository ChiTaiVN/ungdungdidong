package com.gocnho.homestay.utils;

public class LoiNghiepVu extends Exception {
    // Ném ra khi vi phạm quy định. Kế thừa Exception nên nơi gọi bắt buộc phải try-catch.
    public LoiNghiepVu(String thongBao) {
        super(thongBao);
    }
}
