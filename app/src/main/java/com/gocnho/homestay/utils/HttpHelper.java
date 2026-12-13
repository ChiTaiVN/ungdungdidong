package com.gocnho.homestay.utils;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class HttpHelper {

    // Gửi một yêu cầu HTTP (GET hoặc POST) có nội dung JSON và trả về chữ máy chủ trả lời.
    // Phải gọi ở luồng nền: Android cấm gọi mạng trên luồng giao diện (báo lỗi NetworkOnMainThreadException).
    // Máy chủ trả mã lỗi (không phải 2xx) thì ném Exception kèm nội dung lỗi.
    public static String guiYeuCau(String phuongThuc, String duongDan, String[] tenHeader, String[] giaTriHeader,
                                   String noiDungGui) throws Exception {
        URL url = new URL(duongDan);
        HttpURLConnection ketNoi = (HttpURLConnection) url.openConnection();
        ketNoi.setRequestMethod(phuongThuc);
        ketNoi.setConnectTimeout(15000);
        ketNoi.setReadTimeout(60000);
        ketNoi.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        for (int i = 0; i < tenHeader.length; i++) {
            ketNoi.setRequestProperty(tenHeader[i], giaTriHeader[i]);
        }

        if (noiDungGui != null) {
            ketNoi.setDoOutput(true);
            OutputStream luongGhi = ketNoi.getOutputStream();
            luongGhi.write(noiDungGui.getBytes(StandardCharsets.UTF_8));
            luongGhi.close();
        }

        int maTraVe = ketNoi.getResponseCode();
        boolean thanhCong = maTraVe >= 200 && maTraVe < 300;
        InputStream luongDoc;
        if (thanhCong) {
            luongDoc = ketNoi.getInputStream();
        } else {
            luongDoc = ketNoi.getErrorStream();
        }
        String phanHoi = docHet(luongDoc);
        ketNoi.disconnect();

        if (!thanhCong) {
            throw new Exception("Máy chủ báo lỗi (mã " + maTraVe + "): " + phanHoi);
        }
        return phanHoi;
    }

    private static String docHet(InputStream luongDoc) throws Exception {
        if (luongDoc == null) {
            return "";
        }
        BufferedReader boDoc = new BufferedReader(new InputStreamReader(luongDoc, StandardCharsets.UTF_8));
        StringBuilder ketQua = new StringBuilder();
        String dong = boDoc.readLine();
        while (dong != null) {
            ketQua.append(dong).append("\n");
            dong = boDoc.readLine();
        }
        boDoc.close();
        return ketQua.toString();
    }
}
