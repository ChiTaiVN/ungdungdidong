package com.gocnho.homestay.utils;

import com.gocnho.homestay.BuildConfig;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class PayOSHelper {

    private static final String DIA_CHI_API = "https://api-merchant.payos.vn/v2/payment-requests";

    // payOS chuyển trang về hai địa chỉ này sau khi khách trả xong hoặc bấm hủy trên trang thanh toán.
    // App không mở chúng (example.com là tên miền dành riêng cho ví dụ), chỉ dùng để nhận biết và chặn lại trong WebView.
    public static final String URL_THANH_CONG = "https://example.com/homestay-gocnho/thanh-cong";
    public static final String URL_HUY = "https://example.com/homestay-gocnho/huy";

    public static boolean daCauHinh() {
        if (BuildConfig.PAYOS_CLIENT_ID.isEmpty()) {
            return false;
        }
        if (BuildConfig.PAYOS_API_KEY.isEmpty()) {
            return false;
        }
        return !BuildConfig.PAYOS_CHECKSUM_KEY.isEmpty();
    }

    // Chuỗi cần ký theo quy định của payOS: 5 trường xếp theo thứ tự chữ cái, nối bằng dấu &.
    public static String taoChuoiCanKy(long soTien, String cancelUrl, String moTa, long maThanhToan, String returnUrl) {
        return "amount=" + soTien
                + "&cancelUrl=" + cancelUrl
                + "&description=" + moTa
                + "&orderCode=" + maThanhToan
                + "&returnUrl=" + returnUrl;
    }

    // Chữ ký HMAC-SHA256 dạng chuỗi hex. payOS dùng Checksum Key ký lại cùng chuỗi đó để kiểm tra
    // yêu cầu đúng là của mình và không bị sửa số tiền trên đường đi.
    public static String kyHmacSha256(String duLieu, String khoa) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(khoa.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] ketQua = mac.doFinal(duLieu.getBytes(StandardCharsets.UTF_8));
        StringBuilder chuoiHex = new StringBuilder();
        for (byte b : ketQua) {
            chuoiHex.append(String.format("%02x", b));
        }
        return chuoiHex.toString();
    }

    private static String[] tenHeader() {
        return new String[]{"x-client-id", "x-api-key"};
    }

    private static String[] giaTriHeader() {
        return new String[]{BuildConfig.PAYOS_CLIENT_ID, BuildConfig.PAYOS_API_KEY};
    }

    // Tạo link thanh toán, trả về checkoutUrl (trang có mã QR để khách quét bằng app ngân hàng).
    // maThanhToan phải khác nhau cho mỗi lần tạo link. moTa tối đa 9 ký tự, không dấu.
    // Link hết hạn sau 15 phút để link bị bỏ dở không còn trả tiền được.
    public static String taoLinkThanhToan(long maThanhToan, long soTien, String moTa) throws Exception {
        String chuKy = kyHmacSha256(taoChuoiCanKy(soTien, URL_HUY, moTa, maThanhToan, URL_THANH_CONG),
                BuildConfig.PAYOS_CHECKSUM_KEY);
        long hetHanLuc = System.currentTimeMillis() / 1000 + 15 * 60;

        JSONObject duLieuGui = new JSONObject();
        duLieuGui.put("orderCode", maThanhToan);
        duLieuGui.put("amount", soTien);
        duLieuGui.put("description", moTa);
        duLieuGui.put("cancelUrl", URL_HUY);
        duLieuGui.put("returnUrl", URL_THANH_CONG);
        duLieuGui.put("expiredAt", hetHanLuc);
        duLieuGui.put("signature", chuKy);

        String phanHoi = HttpHelper.guiYeuCau("POST", DIA_CHI_API, tenHeader(), giaTriHeader(), duLieuGui.toString());
        JSONObject ketQua = new JSONObject(phanHoi);
        if (!"00".equals(ketQua.optString("code"))) {
            throw new Exception("payOS từ chối: " + ketQua.optString("desc"));
        }
        return ketQua.getJSONObject("data").getString("checkoutUrl");
    }

    // Hỏi payOS trạng thái của link: PENDING (chưa trả), PAID (đã trả đủ), CANCELLED (đã hủy), EXPIRED (hết hạn)...
    public static String layTrangThai(long maThanhToan) throws Exception {
        String phanHoi = HttpHelper.guiYeuCau("GET", DIA_CHI_API + "/" + maThanhToan, tenHeader(), giaTriHeader(), null);
        JSONObject ketQua = new JSONObject(phanHoi);
        if (!"00".equals(ketQua.optString("code"))) {
            throw new Exception("payOS từ chối: " + ketQua.optString("desc"));
        }
        return ketQua.getJSONObject("data").getString("status");
    }

    // Hủy link khi khách thoát màn hình thanh toán, để mã QR cũ không còn dùng được.
    public static void huyLink(long maThanhToan) throws Exception {
        JSONObject duLieuGui = new JSONObject();
        duLieuGui.put("cancellationReason", "Khach thoat man hinh thanh toan");
        HttpHelper.guiYeuCau("POST", DIA_CHI_API + "/" + maThanhToan + "/cancel", tenHeader(), giaTriHeader(),
                duLieuGui.toString());
    }
}
