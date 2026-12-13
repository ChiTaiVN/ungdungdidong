package com.gocnho.homestay.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.gocnho.homestay.R;
import com.gocnho.homestay.database.DatabaseHelper;
import com.gocnho.homestay.model.DatPhong;
import com.gocnho.homestay.model.NguoiDung;
import com.gocnho.homestay.model.Phong;
import com.gocnho.homestay.utils.SessionManager;

import java.util.ArrayList;

public class RoomMapActivity extends AppCompatActivity {
    private GridLayout gridPhong;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager session = new SessionManager(this);
        if (!session.laNhanVien()) {
            Toast.makeText(this, "Chức năng này dành cho nhân viên", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_room_map);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        db = new DatabaseHelper(this);
        gridPhong = findViewById(R.id.gridPhong);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (db != null) {
            taiSoDoPhong();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void taiSoDoPhong() {
        gridPhong.removeAllViews();
        ArrayList<Phong> danhSachPhong = db.layTatCaPhong();
        ArrayList<DatPhong> danhSachDonDangO = db.layDonDangO();
        for (Phong phong : danhSachPhong) {
            themMotOPhong(phong, danhSachDonDangO);
        }
    }

    private void themMotOPhong(Phong phong, ArrayList<DatPhong> danhSachDonDangO) {
        View oPhong = getLayoutInflater().inflate(R.layout.item_o_phong, gridPhong, false);
        TextView txtSoPhong = oPhong.findViewById(R.id.txtSoPhong);
        TextView txtLoaiPhong = oPhong.findViewById(R.id.txtLoaiPhong);
        TextView txtTrangThai = oPhong.findViewById(R.id.txtTrangThai);
        TextView txtKhach = oPhong.findViewById(R.id.txtKhach);
        Button btnDonXong = oPhong.findViewById(R.id.btnDonXong);

        txtSoPhong.setText(phong.getSoPhong());
        txtLoaiPhong.setText(phong.getLoaiPhong() + ", " + phong.getSucChua() + " khách");
        txtTrangThai.setText(Phong.tenTrangThai(phong.getTrangThai()));

        String trangThai = phong.getTrangThai();
        if (Phong.CO_KHACH.equals(trangThai)) {
            oPhong.setBackgroundResource(R.drawable.bg_o_co_khach);
            txtTrangThai.setTextColor(getColor(R.color.chu_do));

            for (DatPhong don : danhSachDonDangO) {
                if (don.getMaPhong() == phong.getMaPhong()) {
                    NguoiDung khach = db.layNguoiDung(don.getMaKhach());
                    txtKhach.setText("Khách: " + khach.getHoTen());
                    txtKhach.setVisibility(View.VISIBLE);
                }
            }
        } else if (Phong.CHO_DON.equals(trangThai)) {
            oPhong.setBackgroundResource(R.drawable.bg_o_cho_don);
            txtTrangThai.setTextColor(getColor(R.color.chu_vang));
            btnDonXong.setVisibility(View.VISIBLE);
            btnDonXong.setOnClickListener(v -> hoiDonXong(phong));
        } else {
            oPhong.setBackgroundResource(R.drawable.bg_o_san_sang);
            txtTrangThai.setTextColor(getColor(R.color.chu_xanh));
        }

        gridPhong.addView(oPhong);
    }

    private void hoiDonXong(Phong phong) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Phòng " + phong.getSoPhong());
        builder.setMessage("Phòng đã được dọn và kiểm tra xong?");
        builder.setPositiveButton("Dọn xong", (dialog, which) -> donXong(phong));
        builder.setNegativeButton("Không", null);
        builder.show();
    }

    private void donXong(Phong phong) {
        try {
            db.donXong(phong.getMaPhong());
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, "Phòng " + phong.getSoPhong() + " đã Sẵn sàng", Toast.LENGTH_SHORT).show();
        taiSoDoPhong();
    }
}
