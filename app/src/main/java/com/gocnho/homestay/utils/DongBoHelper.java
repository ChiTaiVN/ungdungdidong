package com.gocnho.homestay.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.gocnho.homestay.BuildConfig;
import com.gocnho.homestay.database.DatabaseHelper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Đồng bộ dữ liệu SQLite trên máy với MySQL trên máy chủ XAMPP (thư mục homestay_api).
// App vẫn làm mọi việc trên SQLite như cũ; lớp này chỉ:
//  - tải toàn bộ dữ liệu từ máy chủ về (khi đăng nhập, khi mở Trang chủ),
//  - gửi toàn bộ dữ liệu lên máy chủ sau mỗi lần ghi (đặt phòng, nhận phòng, thanh toán...).
// Máy chủ giữ số phiên bản: máy nào gửi lên mà dữ liệu đang cũ hơn máy chủ thì bị từ chối (mã 409),
// để không ghi đè thay đổi của máy khác.
public class DongBoHelper {
    private static final String TEN_FILE = "dong_bo";
    private static final String KHOA_PHIEN_BAN = "phienBan";
    private static final String KHOA_CHUA_GUI = "chuaGui";

    // Mọi việc đồng bộ xếp hàng chạy lần lượt trên một luồng nền, không chen nhau.
    private static final ExecutorService HANG_DOI = Executors.newSingleThreadExecutor();

    private static final String LOI_XUNG_DOT = "Máy khác vừa cập nhật dữ liệu nên thay đổi vừa rồi chưa lưu lên máy chủ. "
            + "Hãy về Trang chủ để tải dữ liệu mới rồi làm lại.";
    public static final String LOI_MAT_KET_NOI = "Không kết nối được máy chủ, đang dùng dữ liệu trên máy";

    // Để trống MAY_CHU_URL trong local.properties thì tắt đồng bộ, app chạy như trước.
    public static boolean daCauHinh() {
        return !BuildConfig.MAY_CHU_URL.isEmpty();
    }

    // Gọi ngay sau mỗi lần ghi vào SQLite. Không chặn giao diện; lỗi thì hiện Toast.
    public static void guiLenNen(Context context) {
        if (!daCauHinh()) {
            return;
        }
        Context app = context.getApplicationContext();
        luuChuaGui(app, true);
        HANG_DOI.execute(() -> {
            String loi = guiLen(app);
            if (loi != null) {
                hienThongBao(app, loi);
            }
        });
    }

    // Tải dữ liệu mới nhất về SQLite. Phải gọi ở luồng nền; hàm chờ đến khi xong.
    // Trả về null nếu ổn, ngược lại là câu thông báo cho người dùng.
    public static String taiVe(Context context) {
        if (!daCauHinh()) {
            return null;
        }
        Context app = context.getApplicationContext();
        try {
            Callable<String> viec = () -> taiVeNgay(app);
            return HANG_DOI.submit(viec).get();
        } catch (Exception e) {
            return LOI_MAT_KET_NOI;
        }
    }

    private static String taiVeNgay(Context app) {
        String thongBao = null;
        try {
            // Còn thay đổi chưa gửi được (lúc trước mất mạng) thì gửi trước, kẻo bị dữ liệu tải về đè mất.
            if (laChuaGui(app)) {
                String loi = guiLen(app);
                if (LOI_XUNG_DOT.equals(loi)) {
                    thongBao = loi;
                } else if (loi != null) {
                    return loi;
                }
            }

            JSONObject ketQua = new JSONObject(goiMayChu("GET", "tai_ve.php", null));
            long phienBanMayChu = ketQua.getLong("phienBan");
            JSONObject duLieu = ketQua.getJSONObject("duLieu");

            // Máy chủ chưa có dữ liệu (lần chạy đầu): đưa dữ liệu trên máy lên làm bản đầu tiên.
            if (duLieu.getJSONArray("NguoiDung").length() == 0) {
                luuPhienBan(app, phienBanMayChu);
                return guiLen(app);
            }

            if (phienBanMayChu != layPhienBan(app) || thongBao != null) {
                new DatabaseHelper(app).nhapDuLieu(duLieu);
                luuPhienBan(app, phienBanMayChu);
            }
            luuChuaGui(app, false);
            return thongBao;
        } catch (Exception e) {
            return LOI_MAT_KET_NOI;
        }
    }

    // Gửi toàn bộ dữ liệu lên kèm phiên bản đã tải về. Trả về null nếu thành công.
    private static String guiLen(Context app) {
        try {
            JSONObject goiGui = new JSONObject();
            goiGui.put("phienBanGoc", layPhienBan(app));
            goiGui.put("duLieu", new DatabaseHelper(app).xuatDuLieu());

            JSONObject ketQua = new JSONObject(goiMayChu("POST", "gui_len.php", goiGui.toString()));
            luuPhienBan(app, ketQua.getLong("phienBan"));
            luuChuaGui(app, false);
            return null;
        } catch (Exception e) {
            if (e.getMessage() != null && e.getMessage().startsWith("409")) {
                return LOI_XUNG_DOT;
            }
            return LOI_MAT_KET_NOI;
        }
    }

    // Gửi yêu cầu tới máy chủ, chờ tối đa 5 giây để kết nối (XAMPP tắt thì báo lỗi nhanh).
    // Máy chủ trả mã lỗi thì ném Exception có câu bắt đầu bằng mã đó, ví dụ "409: ...".
    private static String goiMayChu(String phuongThuc, String tenFile, String noiDungGui) throws Exception {
        URL url = new URL(BuildConfig.MAY_CHU_URL + "/" + tenFile);
        HttpURLConnection ketNoi = (HttpURLConnection) url.openConnection();
        ketNoi.setRequestMethod(phuongThuc);
        ketNoi.setConnectTimeout(5000);
        ketNoi.setReadTimeout(15000);
        ketNoi.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        if (noiDungGui != null) {
            ketNoi.setDoOutput(true);
            OutputStream luongGhi = ketNoi.getOutputStream();
            luongGhi.write(noiDungGui.getBytes(StandardCharsets.UTF_8));
            luongGhi.close();
        }

        int maTraVe = ketNoi.getResponseCode();
        boolean thanhCong = maTraVe >= 200 && maTraVe < 300;
        String phanHoi = docHet(thanhCong ? ketNoi.getInputStream() : ketNoi.getErrorStream());
        ketNoi.disconnect();
        if (!thanhCong) {
            throw new Exception(maTraVe + ": " + phanHoi);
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
            ketQua.append(dong);
            dong = boDoc.readLine();
        }
        boDoc.close();
        return ketQua.toString();
    }

    private static void hienThongBao(Context app, String noiDung) {
        new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(app, noiDung, Toast.LENGTH_LONG).show());
    }

    private static SharedPreferences luuTru(Context app) {
        return app.getSharedPreferences(TEN_FILE, Context.MODE_PRIVATE);
    }

    private static long layPhienBan(Context app) {
        return luuTru(app).getLong(KHOA_PHIEN_BAN, 0);
    }

    private static void luuPhienBan(Context app, long phienBan) {
        luuTru(app).edit().putLong(KHOA_PHIEN_BAN, phienBan).apply();
    }

    private static boolean laChuaGui(Context app) {
        return luuTru(app).getBoolean(KHOA_CHUA_GUI, false);
    }

    private static void luuChuaGui(Context app, boolean chuaGui) {
        luuTru(app).edit().putBoolean(KHOA_CHUA_GUI, chuaGui).apply();
    }
}
