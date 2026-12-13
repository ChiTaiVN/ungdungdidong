package com.gocnho.homestay.activity;

import android.content.Intent;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.gocnho.homestay.BuildConfig;
import com.gocnho.homestay.R;
import com.gocnho.homestay.database.DatabaseHelper;
import com.gocnho.homestay.model.DatPhong;
import com.gocnho.homestay.model.HoaDon;
import com.gocnho.homestay.utils.DinhDang;
import com.gocnho.homestay.utils.PayOSHelper;
import com.gocnho.homestay.utils.SessionManager;

public class ThanhToanPayOSActivity extends AppCompatActivity {

    public static final String LOAI_COC = "COC";
    public static final String LOAI_TRA_PHONG = "TRA_PHONG";

    private String loaiThanhToan;
    private int maDatPhong;
    private long phiDenBu;
    private long soTienThat;
    private long soTienGui;
    private volatile long maThanhToan;

    // volatile: biến này được luồng giao diện đổi và luồng nền đọc, nên phải luôn đọc giá trị mới nhất
    private volatile boolean dangChoThanhToan = false;
    private boolean daXuLyXong = false;

    private TextView txtThongTin;
    private TextView txtTrangThai;
    private WebView webThanhToan;
    private DatabaseHelper db;
    private SessionManager session;

    // Màn hình dùng chung cho hai trường hợp, nhận qua Intent:
    // - LOAI_COC: khách trả tiền cọc (UC01). Trả xong thì đơn tự sang Đã xác nhận, nhân viên không cần bấm.
    // - LOAI_TRA_PHONG: khách trả tiền khi trả phòng (UC05). Trả xong thì app tự lưu hóa đơn như bấm Đã thu tiền.
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new SessionManager(this);
        if (!session.daDangNhap()) {
            finish();
            return;
        }

        setContentView(R.layout.activity_thanh_toan_payos);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        db = new DatabaseHelper(this);

        txtThongTin = findViewById(R.id.txtThongTinThanhToan);
        txtTrangThai = findViewById(R.id.txtTrangThaiThanhToan);
        webThanhToan = findViewById(R.id.webThanhToan);
        Button btnHuy = findViewById(R.id.btnHuyThanhToan);
        btnHuy.setOnClickListener(v -> finish());

        loaiThanhToan = getIntent().getStringExtra("loai");
        maDatPhong = getIntent().getIntExtra("maDatPhong", 0);
        phiDenBu = getIntent().getLongExtra("phiDenBu", 0);

        if (!PayOSHelper.daCauHinh()) {
            txtTrangThai.setText("Chưa cấu hình key payOS trong local.properties (xem mục Cài key trong README)");
            return;
        }

        try {
            soTienThat = tinhSoTienCanThu();
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        hienThongTin();
        caiDatWebView();
        new Thread(() -> taoLinkTrongNen()).start();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    // Thoát màn hình khi chưa thấy kết quả: dừng việc kiểm tra mỗi 3 giây, rồi hỏi payOS lần cuối.
    @Override
    protected void onDestroy() {
        super.onDestroy();
        dangChoThanhToan = false;
        if (maThanhToan > 0 && !daXuLyXong) {
            new Thread(() -> kiemTraLanCuoiTrongNen()).start();
        }
    }

    // Số tiền lấy từ đúng các hàm tính tiền đã có: tiền cọc lưu trong đơn, hoặc tổng hóa đơn từ tinhHoaDon.
    private long tinhSoTienCanThu() throws Exception {
        DatPhong don = db.layDatPhong(maDatPhong);
        if (don == null) {
            throw new Exception("Không tìm thấy đơn");
        }
        if (LOAI_COC.equals(loaiThanhToan)) {
            if (don.getMaKhach() != session.getMaNguoiDung()) {
                throw new Exception("Chỉ khách đặt đơn mới trả tiền cọc cho đơn này");
            }
            if (!DatPhong.CHO_XAC_NHAN.equals(don.getTrangThai())) {
                throw new Exception("Đơn không còn ở trạng thái Chờ xác nhận");
            }
            return don.getTienCoc();
        }
        if (!session.laNhanVien()) {
            throw new Exception("Chức năng này dành cho nhân viên");
        }
        if (!DatPhong.DANG_O.equals(don.getTrangThai())) {
            throw new Exception("Đơn không còn ở trạng thái Đang ở");
        }
        HoaDon hoaDonTam = db.tinhHoaDon(maDatPhong, phiDenBu);
        if (hoaDonTam.getTongTien() <= 0) {
            throw new Exception("Tổng phải thu là 0 đ, không cần thanh toán, hãy bấm Đã thu tiền");
        }
        return hoaDonTam.getTongTien();
    }

    // PAYOS_SO_TIEN_DEMO khác 0 thì chỉ chuyển số tiền nhỏ đó để demo không tốn tiền thật.
    private void hienThongTin() {
        String noiDung;
        if (LOAI_COC.equals(loaiThanhToan)) {
            noiDung = "Đơn số " + maDatPhong + ": thanh toán tiền cọc " + DinhDang.tien(soTienThat);
        } else {
            noiDung = "Đơn số " + maDatPhong + ": thanh toán khi trả phòng " + DinhDang.tien(soTienThat);
        }
        soTienGui = soTienThat;
        if (BuildConfig.PAYOS_SO_TIEN_DEMO > 0) {
            soTienGui = BuildConfig.PAYOS_SO_TIEN_DEMO;
            noiDung = noiDung + "\nChế độ demo: chỉ chuyển " + DinhDang.tien(soTienGui);
        }
        txtThongTin.setText(noiDung);
    }

    // Trang thanh toán của payOS cần JavaScript. Khi payOS chuyển về URL_THANH_CONG hoặc URL_HUY
    // thì chặn lại (không mở), vì kết quả thật được lấy bằng cách hỏi payOS mỗi 3 giây
    // (địa chỉ chuyển về có thể bị sửa tay, còn trạng thái hỏi từ payOS thì không).
    private void caiDatWebView() {
        webThanhToan.getSettings().setJavaScriptEnabled(true);
        webThanhToan.getSettings().setDomStorageEnabled(true);
        webThanhToan.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (!url.startsWith("http")) {
                    moAppNgoai(url);
                    return true;
                }
                if (url.startsWith(PayOSHelper.URL_HUY)) {
                    finish();
                    return true;
                }
                if (url.startsWith(PayOSHelper.URL_THANH_CONG)) {
                    txtTrangThai.setText("Đang xác nhận giao dịch với payOS...");
                    return true;
                }
                return false;
            }
        });
    }

    // Chạy ở luồng nền vì Android cấm gọi mạng trên luồng giao diện. maThanhToan lấy theo giây hiện tại nên mỗi lần tạo link là một mã khác nhau.
    // Mô tả tối đa 9 ký tự, không dấu: COC12 là tiền cọc đơn 12, TT12 là trả phòng đơn 12.
    private void taoLinkTrongNen() {
        maThanhToan = System.currentTimeMillis() / 1000;
        String moTa;
        if (LOAI_COC.equals(loaiThanhToan)) {
            moTa = "COC" + maDatPhong;
        } else {
            moTa = "TT" + maDatPhong;
        }
        try {
            String linkThanhToan = PayOSHelper.taoLinkThanhToan(maThanhToan, soTienGui, moTa);
            runOnUiThread(() -> moTrangThanhToan(linkThanhToan));
        } catch (Exception e) {
            maThanhToan = 0;
            String loi = e.getMessage();
            runOnUiThread(() -> baoLoi("Không tạo được mã QR: " + loi));
        }
    }

    private void moTrangThanhToan(String linkThanhToan) {
        webThanhToan.loadUrl(linkThanhToan);
        txtTrangThai.setText("Quét mã QR bằng app ngân hàng. App tự kiểm tra mỗi 3 giây.");
        dangChoThanhToan = true;
        new Thread(() -> choThanhToanTrongNen()).start();
    }

    // Chạy ở luồng nền: cứ 3 giây hỏi payOS một lần cho tới khi đã trả, bị hủy, hết hạn, hoặc thoát màn hình.
    // Lỗi mạng một lần thì bỏ qua và hỏi lại lần sau.
    private void choThanhToanTrongNen() {
        while (dangChoThanhToan) {
            try {
                String trangThai = PayOSHelper.layTrangThai(maThanhToan);
                if ("PAID".equals(trangThai)) {
                    dangChoThanhToan = false;
                    runOnUiThread(() -> xuLyDaThanhToan());
                    return;
                }
                if ("CANCELLED".equals(trangThai) || "EXPIRED".equals(trangThai)) {
                    dangChoThanhToan = false;
                    runOnUiThread(() -> baoLoi("Giao dịch đã bị hủy hoặc hết hạn, vui lòng tạo lại"));
                    return;
                }
            } catch (Exception e) {
                runOnUiThread(() -> txtTrangThai.setText("Mất kết nối, đang thử lại..."));
            }
            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    // payOS báo đã nhận tiền: ghi vào CSDL bằng đúng các hàm nghiệp vụ đã có.
    // Tiền cọc: xacNhanDon (đơn sang Đã xác nhận). Trả phòng: thanhToan với cách trả Chuyển khoản.
    // Nếu người dùng vừa thoát màn hình thì vẫn ghi CSDL nhưng chỉ báo bằng Toast (không mở hộp thoại được nữa).
    private void xuLyDaThanhToan() {
        daXuLyXong = true;
        String ketQua = ghiThanhToanVaoCSDL();
        if (isFinishing()) {
            Toast.makeText(getApplicationContext(), ketQua, Toast.LENGTH_LONG).show();
            return;
        }
        txtTrangThai.setText("Thanh toán thành công");

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Thanh toán thành công");
        builder.setMessage(ketQua);
        builder.setPositiveButton("Đóng", (dialog, which) -> finish());
        builder.setCancelable(false);
        builder.show();
    }

    // Chạy ở luồng nền sau khi thoát màn hình. Khách có thể vừa chuyển tiền xong thì thoát:
    // nếu payOS báo đã trả thì vẫn ghi vào CSDL, còn chưa trả thì hủy link để mã QR cũ không dùng được nữa.
    // Lỗi mạng thì bỏ qua: link tự hết hạn sau 15 phút.
    private void kiemTraLanCuoiTrongNen() {
        try {
            String trangThai = PayOSHelper.layTrangThai(maThanhToan);
            if ("PAID".equals(trangThai)) {
                ghiThanhToanVaoCSDL();
            } else {
                PayOSHelper.huyLink(maThanhToan);
            }
        } catch (Exception e) {
            return;
        }
    }

    // Ghi hai lần (ví dụ vừa kiểm tra định kỳ vừa kiểm tra lần cuối) cũng không sai dữ liệu:
    // xacNhanDon chỉ nhận đơn Chờ xác nhận, thanhToan không cho lập hóa đơn thứ hai, lần sau sẽ báo lỗi.
    private String ghiThanhToanVaoCSDL() {
        try {
            if (LOAI_COC.equals(loaiThanhToan)) {
                db.xacNhanDon(maDatPhong);
                return "Đã nhận tiền cọc. Đơn số " + maDatPhong + " đã được xác nhận tự động.";
            }
            db.thanhToan(maDatPhong, phiDenBu, HoaDon.CHUYEN_KHOAN);
            return "Đã nhận tiền. Hóa đơn đã được lưu, phòng chuyển sang Chờ dọn.";
        } catch (Exception e) {
            return "Đã nhận tiền qua payOS nhưng không cập nhật được đơn: " + e.getMessage()
                    + "\nVui lòng báo nhân viên xử lý.";
        }
    }

    // Trang payOS trên điện thoại có nút mở thẳng app ngân hàng (link dạng intent:// hoặc tên app://),
    // WebView không tự mở được nên chuyển cho Android mở. Chỉ cho mở app nhận link từ trình duyệt (BROWSABLE)
    // và bỏ tên app cụ thể trong link, để trang web không mở được màn hình nội bộ của app khác.
    private void moAppNgoai(String url) {
        try {
            Intent intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            intent.setComponent(null);
            intent.setSelector(null);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Không mở được app ngân hàng, hãy quét mã QR", Toast.LENGTH_LONG).show();
        }
    }

    private void baoLoi(String thongBao) {
        txtTrangThai.setText(thongBao);
        Toast.makeText(this, thongBao, Toast.LENGTH_LONG).show();
    }
}
