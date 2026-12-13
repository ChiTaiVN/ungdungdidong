package com.gocnho.homestay.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.gocnho.homestay.R;
import com.gocnho.homestay.database.DatabaseHelper;
import com.gocnho.homestay.model.DanhGia;
import com.gocnho.homestay.model.DatPhong;
import com.gocnho.homestay.model.NguoiDung;
import com.gocnho.homestay.model.Phong;
import com.gocnho.homestay.utils.DinhDang;
import com.gocnho.homestay.utils.SessionManager;

import java.util.ArrayList;
import java.util.Locale;

// M12 Đánh giá của khách (quản lý): điểm trung bình, số lượt theo từng mức sao và toàn bộ nhận xét.
public class DanhGiaKhachActivity extends AppCompatActivity {
    private DatabaseHelper db;
    private TextView txtDiemTrungBinh;
    private TextView txtPhanBoSao;
    private TextView txtChuaCoDanhGia;
    private LinearLayout dsDanhGia;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager session = new SessionManager(this);
        if (!session.laQuanLy()) {
            Toast.makeText(this, "Chức năng này dành cho quản lý", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        setContentView(R.layout.activity_danh_gia_khach);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        db = new DatabaseHelper(this);

        txtDiemTrungBinh = findViewById(R.id.txtDiemTrungBinh);
        txtPhanBoSao = findViewById(R.id.txtPhanBoSao);
        txtChuaCoDanhGia = findViewById(R.id.txtChuaCoDanhGia);
        dsDanhGia = findViewById(R.id.dsDanhGia);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (db != null) {
            hienDanhGia();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void hienDanhGia() {
        int soDanhGia = db.demSoDanhGia();
        if (soDanhGia == 0) {
            txtDiemTrungBinh.setText("Chưa có đánh giá");
        } else {
            String diem = String.format(Locale.US, "%.1f", db.tinhDiemTrungBinh()).replace('.', ',');
            txtDiemTrungBinh.setText(diem + " / 5 sao (" + soDanhGia + " lượt đánh giá)");
        }

        // Số lượt theo từng mức, từ 5 sao xuống 1 sao.
        StringBuilder phanBo = new StringBuilder();
        for (int sao = 5; sao >= 1; sao--) {
            phanBo.append(sao).append(" sao: ").append(db.demDanhGiaTheoSao(sao)).append(" lượt");
            if (sao > 1) {
                phanBo.append("\n");
            }
        }
        txtPhanBoSao.setText(phanBo.toString());

        ArrayList<DanhGia> danhSach = db.layTatCaDanhGia();
        dsDanhGia.removeAllViews();
        txtChuaCoDanhGia.setVisibility(danhSach.isEmpty() ? View.VISIBLE : View.GONE);
        for (DanhGia danhGia : danhSach) {
            themMotDanhGia(danhGia);
        }
    }

    private void themMotDanhGia(DanhGia danhGia) {
        View the = getLayoutInflater().inflate(R.layout.item_danh_gia, dsDanhGia, false);
        TextView txtSao = the.findViewById(R.id.txtSao);
        TextView txtNguoiDanhGia = the.findViewById(R.id.txtNguoiDanhGia);
        TextView txtNhanXet = the.findViewById(R.id.txtNhanXet);

        DatPhong don = db.layDatPhong(danhGia.getMaDatPhong());
        Phong phong = db.layPhong(don.getMaPhong());
        NguoiDung khach = db.layNguoiDung(don.getMaKhach());

        txtSao.setText(veSao(danhGia.getSoSao()) + "  " + danhGia.getSoSao() + "/5");
        txtNguoiDanhGia.setText(khach.getHoTen() + ", phòng " + phong.getSoPhong()
                + ", ngày " + DinhDang.ngayHienThi(danhGia.getNgayDanhGia()));

        String nhanXet = danhGia.getNhanXet();
        if (nhanXet == null || nhanXet.trim().isEmpty()) {
            txtNhanXet.setText("(Khách không viết nhận xét)");
        } else {
            txtNhanXet.setText(nhanXet);
        }

        dsDanhGia.addView(the);
    }

    // 4 sao -> "★★★★☆"
    private String veSao(int soSao) {
        StringBuilder sao = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            sao.append(i <= soSao ? "★" : "☆");
        }
        return sao.toString();
    }
}
