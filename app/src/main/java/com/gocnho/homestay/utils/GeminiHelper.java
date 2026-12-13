package com.gocnho.homestay.utils;

import com.gocnho.homestay.BuildConfig;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

public class GeminiHelper {

    // Chỉ dẫn cố định cho AI: chỉ trả lời dựa trên thông tin app gửi kèm, không bịa giá hay quy định.
    public static final String CHI_DAN_HE_THONG = "Bạn là trợ lý ảo của Homestay Góc nhỏ, trả lời khách bằng tiếng Việt, "
            + "ngắn gọn, lịch sự. Chỉ dùng THÔNG TIN THAM KHẢO và DỮ LIỆU HIỆN TẠI được gửi kèm câu hỏi. "
            + "Không tự bịa giá, quy định, số điện thoại hay thông tin không có trong đó. "
            + "Nếu không có thông tin để trả lời, nói rõ là chưa có thông tin và mời khách liên hệ nhân viên homestay. "
            + "Chỉ trả lời các câu hỏi liên quan đến homestay. Không dùng định dạng markdown.";

    public static boolean daCauHinh() {
        return !BuildConfig.GEMINI_API_KEY.isEmpty();
    }

    // Gửi cả đoạn hội thoại cho Gemini (API không nhớ các lần gọi trước, nên lần nào cũng phải gửi lại lịch sử).
    // vaiTro[i] là "user" (khách) hoặc "model" (trợ lý), noiDung[i] là câu tương ứng. Phải gọi ở luồng nền.
    public static String hoi(ArrayList<String> vaiTro, ArrayList<String> noiDung) throws Exception {
        String duongDan = "https://generativelanguage.googleapis.com/v1beta/models/"
                + BuildConfig.GEMINI_MODEL + ":generateContent";

        JSONObject chiDan = new JSONObject();
        chiDan.put("parts", taoMangChu(CHI_DAN_HE_THONG));

        JSONArray hoiThoai = new JSONArray();
        for (int i = 0; i < noiDung.size(); i++) {
            JSONObject luot = new JSONObject();
            luot.put("role", vaiTro.get(i));
            luot.put("parts", taoMangChu(noiDung.get(i)));
            hoiThoai.put(luot);
        }

        JSONObject duLieuGui = new JSONObject();
        duLieuGui.put("systemInstruction", chiDan);
        duLieuGui.put("contents", hoiThoai);

        String[] tenHeader = {"x-goog-api-key"};
        String[] giaTriHeader = {BuildConfig.GEMINI_API_KEY};
        String phanHoi = HttpHelper.guiYeuCau("POST", duongDan, tenHeader, giaTriHeader, duLieuGui.toString());
        return docCauTraLoi(phanHoi);
    }

    private static JSONArray taoMangChu(String chu) throws Exception {
        JSONObject phan = new JSONObject();
        phan.put("text", chu);
        JSONArray mang = new JSONArray();
        mang.put(phan);
        return mang;
    }

    // Câu trả lời nằm ở candidates[0].content.parts. Có thể có nhiều phần, ghép các phần chữ lại
    // (bỏ phần "thought" là phần suy nghĩ nội bộ của model). Không có candidates nghĩa là câu hỏi bị chặn.
    public static String docCauTraLoi(String phanHoi) throws Exception {
        JSONObject ketQua = new JSONObject(phanHoi);
        JSONArray cacUngVien = ketQua.optJSONArray("candidates");
        if (cacUngVien == null || cacUngVien.length() == 0) {
            throw new Exception("Gemini không trả lời câu hỏi này");
        }
        JSONObject noiDung = cacUngVien.getJSONObject(0).optJSONObject("content");
        if (noiDung == null) {
            throw new Exception("Gemini không trả lời câu hỏi này");
        }
        JSONArray cacPhan = noiDung.getJSONArray("parts");
        StringBuilder cauTraLoi = new StringBuilder();
        for (int i = 0; i < cacPhan.length(); i++) {
            JSONObject phan = cacPhan.getJSONObject(i);
            if (phan.has("text") && !phan.optBoolean("thought", false)) {
                cauTraLoi.append(phan.getString("text"));
            }
        }
        return cauTraLoi.toString().trim();
    }
}
