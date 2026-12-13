package com.gocnho.homestay.activity;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.gocnho.homestay.R;
import com.gocnho.homestay.database.DatabaseHelper;
import com.gocnho.homestay.model.DichVu;
import com.gocnho.homestay.model.Phong;
import com.gocnho.homestay.utils.DinhDang;
import com.gocnho.homestay.utils.GeminiHelper;
import com.gocnho.homestay.utils.SessionManager;
import com.gocnho.homestay.utils.TroLyRAG;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;

public class ChatbotActivity extends AppCompatActivity {

    public static final String TEN_TAI_LIEU = "kien_thuc_homestay.txt";
    public static final int SO_DEM_XEM_TRUOC = 7;
    public static final int SO_CAU_LICH_SU = 6;

    private DatabaseHelper db;
    private TroLyRAG troLy;
    private ArrayList<String> lichSuVaiTro = new ArrayList<>();
    private ArrayList<String> lichSuNoiDung = new ArrayList<>();

    private LinearLayout layoutTinNhan;
    private ScrollView cuonTinNhan;
    private EditText edtCauHoi;
    private Button btnGui;
    private TextView txtDangTraLoi;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager session = new SessionManager(this);
        if (!session.daDangNhap()) {
            finish();
            return;
        }

        setContentView(R.layout.activity_chatbot);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        db = new DatabaseHelper(this);

        layoutTinNhan = findViewById(R.id.layoutTinNhan);
        cuonTinNhan = findViewById(R.id.cuonTinNhan);
        edtCauHoi = findViewById(R.id.edtCauHoi);
        btnGui = findViewById(R.id.btnGui);
        btnGui.setOnClickListener(v -> guiCauHoi());

        try {
            troLy = new TroLyRAG(docTaiLieu());
        } catch (Exception e) {
            Toast.makeText(this, "Không đọc được tài liệu của trợ lý", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        themTinNhan("Xin chào, tôi là trợ lý ảo của Homestay Góc nhỏ. Bạn có thể hỏi về giá phòng, phòng trống, "
                + "tiền cọc, hủy phòng, nhận và trả phòng, dịch vụ, thanh toán.", false);
        if (!GeminiHelper.daCauHinh()) {
            themTinNhan("Chưa cấu hình GEMINI_API_KEY trong local.properties (xem mục Cài key trong README).", false);
            btnGui.setEnabled(false);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private String docTaiLieu() throws Exception {
        BufferedReader boDoc = new BufferedReader(
                new InputStreamReader(getAssets().open(TEN_TAI_LIEU), StandardCharsets.UTF_8));
        StringBuilder noiDung = new StringBuilder();
        String dong = boDoc.readLine();
        while (dong != null) {
            noiDung.append(dong).append("\n");
            dong = boDoc.readLine();
        }
        boDoc.close();
        return noiDung.toString();
    }

    // Dữ liệu lấy thật từ SQLite lúc khách hỏi (giá phòng, dịch vụ, phòng trống), nên khi nhân viên đổi giá
    // hoặc có đơn mới thì trợ lý trả lời theo số liệu mới mà không phải sửa tài liệu.
    // Phòng trống chỉ xét SO_DEM_XEM_TRUOC đêm tới, mỗi đêm hỏi kiemTraPhongTrong như lúc đặt phòng.
    private String taoDuLieuHienTai() {
        LocalDate homNay = LocalDate.now();
        StringBuilder duLieu = new StringBuilder();
        duLieu.append("Hôm nay là ").append(DinhDang.ngayHienThi(homNay)).append(".\n");

        duLieu.append("Danh sách phòng:\n");
        ArrayList<Phong> danhSachPhong = db.layTatCaPhong();
        for (Phong phong : danhSachPhong) {
            duLieu.append("- Phòng ").append(phong.getSoPhong()).append(", loại ").append(phong.getLoaiPhong())
                    .append(", giá ").append(DinhDang.tien(phong.getGiaMotDem())).append(" một đêm, tối đa ")
                    .append(phong.getSucChua()).append(" khách\n");
        }

        duLieu.append("Bảng giá dịch vụ:\n");
        ArrayList<DichVu> danhSachDichVu = db.layDanhSachDichVu();
        for (DichVu dichVu : danhSachDichVu) {
            duLieu.append("- ").append(dichVu.getTenDichVu()).append(": ")
                    .append(DinhDang.tien(dichVu.getDonGia())).append("\n");
        }

        duLieu.append("Phòng còn trống từng đêm trong ").append(SO_DEM_XEM_TRUOC)
                .append(" đêm tới (đêm ngày X là nhận ngày X, trả ngày X + 1):\n");
        for (int i = 0; i < SO_DEM_XEM_TRUOC; i++) {
            LocalDate ngay = homNay.plusDays(i);
            String chuoiPhongTrong = "";
            for (Phong phong : danhSachPhong) {
                if (db.kiemTraPhongTrong(phong.getMaPhong(), ngay.toString(), ngay.plusDays(1).toString())) {
                    chuoiPhongTrong = chuoiPhongTrong + " " + phong.getSoPhong();
                }
            }
            if (chuoiPhongTrong.isEmpty()) {
                chuoiPhongTrong = " hết phòng";
            }
            duLieu.append("- Đêm ").append(DinhDang.ngayHienThi(ngay)).append(":").append(chuoiPhongTrong).append("\n");
        }
        duLieu.append("Ngày xa hơn: khách dùng chức năng Tìm và đặt phòng để xem.\n");

        int soDanhGia = db.demSoDanhGia();
        if (soDanhGia > 0) {
            duLieu.append("Điểm đánh giá trung bình: ").append(String.format("%.1f", db.tinhDiemTrungBinh()))
                    .append(" trên 5 sao, từ ").append(soDanhGia).append(" lượt đánh giá.\n");
        }
        return duLieu.toString();
    }

    // Câu hỏi gửi cho Gemini = lịch sử vài câu gần nhất + câu hỏi mới đã ghép ngữ cảnh RAG.
    // Lịch sử chỉ lưu câu hỏi gốc (không lưu ngữ cảnh) để mỗi lần gửi không quá dài.
    private void guiCauHoi() {
        String cauHoi = edtCauHoi.getText().toString().trim();
        if (cauHoi.isEmpty()) {
            return;
        }
        edtCauHoi.setText("");
        themTinNhan(cauHoi, true);
        btnGui.setEnabled(false);
        txtDangTraLoi = themTinNhan("Trợ lý đang trả lời...", false);

        ArrayList<String> vaiTroGui = new ArrayList<>();
        ArrayList<String> noiDungGui = new ArrayList<>();
        int batDau = lichSuNoiDung.size() - SO_CAU_LICH_SU;
        if (batDau < 0) {
            batDau = 0;
        }
        for (int i = batDau; i < lichSuNoiDung.size(); i++) {
            vaiTroGui.add(lichSuVaiTro.get(i));
            noiDungGui.add(lichSuNoiDung.get(i));
        }
        vaiTroGui.add("user");
        noiDungGui.add(troLy.taoTinNhanCoNguCanh(cauHoi, taoDuLieuHienTai()));

        new Thread(() -> hoiGeminiTrongNen(cauHoi, vaiTroGui, noiDungGui)).start();
    }

    // Chạy ở luồng nền vì gọi mạng. Kết quả đưa về luồng giao diện bằng runOnUiThread.
    private void hoiGeminiTrongNen(String cauHoi, ArrayList<String> vaiTroGui, ArrayList<String> noiDungGui) {
        try {
            String cauTraLoi = GeminiHelper.hoi(vaiTroGui, noiDungGui);
            runOnUiThread(() -> hienCauTraLoi(cauHoi, cauTraLoi));
        } catch (Exception e) {
            String loi = e.getMessage();
            runOnUiThread(() -> hienLoi(loi));
        }
    }

    // Chỉ lưu vào lịch sử khi có câu trả lời, để lịch sử luôn xen kẽ khách - trợ lý như Gemini yêu cầu.
    private void hienCauTraLoi(String cauHoi, String cauTraLoi) {
        if (isFinishing()) {
            return;
        }
        layoutTinNhan.removeView(txtDangTraLoi);
        if (cauTraLoi.isEmpty()) {
            themTinNhan("Xin lỗi, tôi chưa trả lời được câu này. Bạn hỏi lại theo cách khác nhé.", false);
        } else {
            themTinNhan(cauTraLoi, false);
            lichSuVaiTro.add("user");
            lichSuNoiDung.add(cauHoi);
            lichSuVaiTro.add("model");
            lichSuNoiDung.add(cauTraLoi);
        }
        btnGui.setEnabled(true);
    }

    // Lỗi 429 là gửi quá nhiều câu trong một phút (gói miễn phí có giới hạn), lỗi 404 thường là sai GEMINI_MODEL.
    private void hienLoi(String loi) {
        if (isFinishing()) {
            return;
        }
        layoutTinNhan.removeView(txtDangTraLoi);
        String thongBao = "Không kết nối được trợ lý.";
        if (loi != null && loi.contains("429")) {
            thongBao = "Bạn hỏi hơi nhanh, vui lòng đợi khoảng 1 phút rồi hỏi lại.";
        } else if (loi != null && loi.contains("404")) {
            thongBao = "Không tìm thấy model AI, kiểm tra lại GEMINI_MODEL trong local.properties.";
        } else if (loi != null) {
            thongBao = thongBao + " " + loi;
        }
        themTinNhan(thongBao, false);
        btnGui.setEnabled(true);
    }

    private TextView themTinNhan(String noiDung, boolean laCuaKhach) {
        TextView txtTinNhan = new TextView(this);
        txtTinNhan.setText(noiDung);
        txtTinNhan.setTextSize(15);
        txtTinNhan.setTextColor(getColor(R.color.chu_chinh));
        txtTinNhan.setTextIsSelectable(true);
        int doDem = (int) (12 * getResources().getDisplayMetrics().density);
        txtTinNhan.setPadding(doDem, doDem, doDem, doDem);

        LinearLayout.LayoutParams viTri = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        viTri.bottomMargin = doDem / 2;
        if (laCuaKhach) {
            viTri.gravity = Gravity.END;
            viTri.leftMargin = doDem * 4;
            txtTinNhan.setBackgroundResource(R.drawable.bg_tin_nhan_khach);
        } else {
            viTri.gravity = Gravity.START;
            viTri.rightMargin = doDem * 4;
            txtTinNhan.setBackgroundResource(R.drawable.bg_the);
        }
        txtTinNhan.setLayoutParams(viTri);
        layoutTinNhan.addView(txtTinNhan);

        cuonTinNhan.post(() -> cuonTinNhan.fullScroll(ScrollView.FOCUS_DOWN));
        return txtTinNhan;
    }
}
