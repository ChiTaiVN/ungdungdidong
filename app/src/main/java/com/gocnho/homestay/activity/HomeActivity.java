package com.gocnho.homestay.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.gocnho.homestay.R;
import com.gocnho.homestay.database.DatabaseHelper;
import com.gocnho.homestay.utils.DongBoHelper;
import com.gocnho.homestay.utils.SessionManager;

import java.util.Locale;

public class HomeActivity extends AppCompatActivity {
    private TextView txtDiemDanhGia;
    private DatabaseHelper db;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new SessionManager(this);
        if (!session.daDangNhap()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_home);
        db = new DatabaseHelper(this);

        TextView txtXinChao = findViewById(R.id.txtXinChao);
        TextView txtVaiTro = findViewById(R.id.txtVaiTro);
        txtDiemDanhGia = findViewById(R.id.txtDiemDanhGia);
        LinearLayout nhomKhachHang = findViewById(R.id.nhomKhachHang);
        LinearLayout nhomNhanVien = findViewById(R.id.nhomNhanVien);
        LinearLayout nhomQuanLy = findViewById(R.id.nhomQuanLy);

        txtXinChao.setText("Xin chào, " + session.getHoTen());

        // Mỗi vai trò chỉ thấy nhóm nút của mình.
        nhomKhachHang.setVisibility(View.GONE);
        nhomNhanVien.setVisibility(View.GONE);
        nhomQuanLy.setVisibility(View.GONE);
        if (session.laNhanVien()) {
            txtVaiTro.setText("Vai trò: Nhân viên");
            nhomNhanVien.setVisibility(View.VISIBLE);
        } else if (session.laQuanLy()) {
            txtVaiTro.setText("Vai trò: Quản lý");
            nhomQuanLy.setVisibility(View.VISIBLE);
        } else {
            txtVaiTro.setText("Vai trò: Khách hàng");
            nhomKhachHang.setVisibility(View.VISIBLE);
        }

        Button btnTimDatPhong = findViewById(R.id.btnTimDatPhong);
        Button btnDonCuaToi = findViewById(R.id.btnDonCuaToi);
        Button btnTroLyAo = findViewById(R.id.btnTroLyAo);
        Button btnQuanLyDon = findViewById(R.id.btnQuanLyDon);
        Button btnSoDoPhong = findViewById(R.id.btnSoDoPhong);
        Button btnPhongDangO = findViewById(R.id.btnPhongDangO);
        Button btnThongKe = findViewById(R.id.btnThongKe);
        Button btnDanhGiaKhach = findViewById(R.id.btnDanhGiaKhach);
        Button btnDangXuat = findViewById(R.id.btnDangXuat);

        btnTimDatPhong.setOnClickListener(v -> startActivity(new Intent(this, BookRoomActivity.class)));
        btnDonCuaToi.setOnClickListener(v -> startActivity(new Intent(this, MyBookingsActivity.class)));
        btnTroLyAo.setOnClickListener(v -> startActivity(new Intent(this, ChatbotActivity.class)));
        btnQuanLyDon.setOnClickListener(v -> startActivity(new Intent(this, ManageBookingsActivity.class)));
        btnSoDoPhong.setOnClickListener(v -> startActivity(new Intent(this, RoomMapActivity.class)));
        btnPhongDangO.setOnClickListener(v -> startActivity(new Intent(this, StayActivity.class)));
        btnThongKe.setOnClickListener(v -> startActivity(new Intent(this, ThongKeActivity.class)));
        btnDanhGiaKhach.setOnClickListener(v -> startActivity(new Intent(this, DanhGiaKhachActivity.class)));
        btnDangXuat.setOnClickListener(v -> dangXuat());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (db != null) {
            hienDiemDanhGia();
            taiDuLieuMoi();
        }
    }

    // Mỗi lần về Trang chủ: tải dữ liệu mới nhất từ máy chủ ở luồng nền (máy khác có thể vừa đặt phòng,
    // nhận phòng...), xong thì cập nhật lại điểm đánh giá. Mất kết nối thì im lặng, dùng dữ liệu trên máy.
    private void taiDuLieuMoi() {
        new Thread(() -> {
            String loi = DongBoHelper.taiVe(this);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                hienDiemDanhGia();
                if (loi != null && !loi.equals(DongBoHelper.LOI_MAT_KET_NOI)) {
                    Toast.makeText(this, loi, Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }

    // Chưa có đánh giá thì hiện chữ thay vì chia cho 0. Điểm viết dấu phẩy kiểu Việt Nam (4,5).
    private void hienDiemDanhGia() {
        int soDanhGia = db.demSoDanhGia();
        if (soDanhGia == 0) {
            txtDiemDanhGia.setText("Chưa có đánh giá");
            return;
        }
        double diemTrungBinh = db.tinhDiemTrungBinh();
        String diem = String.format(Locale.US, "%.1f", diemTrungBinh);
        diem = diem.replace('.', ',');
        txtDiemDanhGia.setText(diem + " / 5 sao (" + soDanhGia + " lượt đánh giá)");
    }

    private void dangXuat() {
        session.dangXuat();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
