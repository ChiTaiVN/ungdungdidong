package com.gocnho.homestay.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.gocnho.homestay.R;
import com.gocnho.homestay.database.DatabaseHelper;
import com.gocnho.homestay.model.NguoiDung;
import com.gocnho.homestay.utils.SessionManager;

public class LoginActivity extends AppCompatActivity {
    private EditText edtTenDangNhap;
    private EditText edtMatKhau;

    private EditText edtHoTen;
    private EditText edtSoDienThoai;
    private EditText edtTenDangNhapMoi;
    private EditText edtMatKhauMoi;
    private EditText edtNhapLaiMatKhau;

    private DatabaseHelper db;
    private SessionManager session;

    // Lần trước chưa đăng xuất thì vào thẳng trang chủ.
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new SessionManager(this);

        if (session.daDangNhap()) {
            moTrangChu();
            return;
        }

        setContentView(R.layout.activity_login);
        db = new DatabaseHelper(this);

        edtTenDangNhap = findViewById(R.id.edtTenDangNhap);
        edtMatKhau = findViewById(R.id.edtMatKhau);
        Button btnDangNhap = findViewById(R.id.btnDangNhap);
        Button btnDangKy = findViewById(R.id.btnDangKy);

        btnDangNhap.setOnClickListener(v -> dangNhap());
        btnDangKy.setOnClickListener(v -> moHopThoaiDangKy());
    }

    private void dangNhap() {
        String tenDangNhap = edtTenDangNhap.getText().toString().trim();
        String matKhau = edtMatKhau.getText().toString();

        if (tenDangNhap.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập tên đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        if (matKhau.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập mật khẩu", Toast.LENGTH_SHORT).show();
            return;
        }

        NguoiDung nguoiDung = db.dangNhap(tenDangNhap, matKhau);
        if (nguoiDung == null) {
            if (db.tonTaiTenDangNhap(tenDangNhap)) {
                Toast.makeText(this, "Sai mật khẩu", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Tài khoản không tồn tại", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        session.luuDangNhap(nguoiDung);
        moTrangChu();
    }

    private void moTrangChu() {
        Intent intent = new Intent(this, HomeActivity.class);
        startActivity(intent);
        finish();
    }

    // Gắn xử lý nút Đăng ký sau show() để nhập sai thì hộp thoại không tự đóng.
    private void moHopThoaiDangKy() {
        View view = getLayoutInflater().inflate(R.layout.dialog_dang_ky, null);
        edtHoTen = view.findViewById(R.id.edtHoTen);
        edtSoDienThoai = view.findViewById(R.id.edtSoDienThoai);
        edtTenDangNhapMoi = view.findViewById(R.id.edtTenDangNhapMoi);
        edtMatKhauMoi = view.findViewById(R.id.edtMatKhauMoi);
        edtNhapLaiMatKhau = view.findViewById(R.id.edtNhapLaiMatKhau);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Đăng ký tài khoản khách hàng");
        builder.setView(view);
        builder.setPositiveButton("Đăng ký", null);
        builder.setNegativeButton("Hủy", null);
        AlertDialog hopThoai = builder.create();
        hopThoai.show();

        Button btnXacNhanDangKy = hopThoai.getButton(AlertDialog.BUTTON_POSITIVE);
        btnXacNhanDangKy.setOnClickListener(v -> dangKy(hopThoai));
    }

    private void dangKy(AlertDialog hopThoai) {
        String hoTen = edtHoTen.getText().toString().trim();
        String soDienThoai = edtSoDienThoai.getText().toString().trim();
        String tenDangNhap = edtTenDangNhapMoi.getText().toString().trim();
        String matKhau = edtMatKhauMoi.getText().toString();
        String nhapLaiMatKhau = edtNhapLaiMatKhau.getText().toString();

        if (hoTen.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập họ tên", Toast.LENGTH_SHORT).show();
            return;
        }
        if (soDienThoai.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập số điện thoại", Toast.LENGTH_SHORT).show();
            return;
        }
        if (tenDangNhap.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập tên đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }
        if (matKhau.length() < 6) {
            Toast.makeText(this, "Mật khẩu ít nhất 6 ký tự", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!matKhau.equals(nhapLaiMatKhau)) {
            Toast.makeText(this, "Nhập lại mật khẩu không khớp", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            db.dangKyKhachHang(hoTen, soDienThoai, tenDangNhap, matKhau);
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }

        hopThoai.dismiss();
        edtTenDangNhap.setText(tenDangNhap);
        edtMatKhau.setText("");
        Toast.makeText(this, "Đăng ký thành công, mời bạn đăng nhập", Toast.LENGTH_SHORT).show();
    }
}
