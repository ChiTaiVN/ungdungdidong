package com.gocnho.homestay.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.gocnho.homestay.R;
import com.gocnho.homestay.database.DatabaseHelper;
import com.gocnho.homestay.model.DatPhong;
import com.gocnho.homestay.model.DichVu;
import com.gocnho.homestay.model.NguoiDung;
import com.gocnho.homestay.model.Phong;
import com.gocnho.homestay.model.SuDungDichVu;
import com.gocnho.homestay.utils.DinhDang;
import com.gocnho.homestay.utils.SessionManager;

import java.util.ArrayList;

public class StayActivity extends AppCompatActivity {
    private Spinner spDonDangO;
    private Spinner spDichVu;
    private EditText edtSoLuong;
    private TextView txtTrong;
    private TextView txtThongTinDon;
    private TextView txtTongDichVu;
    private LinearLayout layoutChiTiet;
    private LinearLayout layoutDichVuDaGhi;

    private DatabaseHelper db;
    private ArrayList<DatPhong> danhSachDonDangO = new ArrayList<>();
    private DatPhong donDangChon;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager session = new SessionManager(this);
        if (!session.laNhanVien()) {
            Toast.makeText(this, "Chức năng này dành cho nhân viên", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_stay);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        db = new DatabaseHelper(this);

        spDonDangO = findViewById(R.id.spDonDangO);
        spDichVu = findViewById(R.id.spDichVu);
        edtSoLuong = findViewById(R.id.edtSoLuong);
        txtTrong = findViewById(R.id.txtTrong);
        txtThongTinDon = findViewById(R.id.txtThongTinDon);
        txtTongDichVu = findViewById(R.id.txtTongDichVu);
        layoutChiTiet = findViewById(R.id.layoutChiTiet);
        layoutDichVuDaGhi = findViewById(R.id.layoutDichVuDaGhi);
        Button btnThemDichVu = findViewById(R.id.btnThemDichVu);
        Button btnTraPhong = findViewById(R.id.btnTraPhong);

        ArrayList<DichVu> danhSachDichVu = db.layDanhSachDichVu();
        ArrayAdapter<DichVu> adapterDichVu = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, danhSachDichVu);
        adapterDichVu.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spDichVu.setAdapter(adapterDichVu);

        spDonDangO.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                donDangChon = danhSachDonDangO.get(position);
                hienChiTietDon();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        btnThemDichVu.setOnClickListener(v -> ghiNhanDichVu());
        btnTraPhong.setOnClickListener(v -> moHoaDon());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (db != null) {
            taiDanhSachDonDangO();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void taiDanhSachDonDangO() {
        danhSachDonDangO = db.layDonDangO();

        if (danhSachDonDangO.isEmpty()) {
            donDangChon = null;
            txtTrong.setVisibility(View.VISIBLE);
            spDonDangO.setVisibility(View.GONE);
            layoutChiTiet.setVisibility(View.GONE);
            return;
        }
        txtTrong.setVisibility(View.GONE);
        spDonDangO.setVisibility(View.VISIBLE);
        layoutChiTiet.setVisibility(View.VISIBLE);

        ArrayList<String> tenCacPhong = new ArrayList<>();
        for (DatPhong don : danhSachDonDangO) {
            Phong phong = db.layPhong(don.getMaPhong());
            NguoiDung khach = db.layNguoiDung(don.getMaKhach());
            tenCacPhong.add("Phòng " + phong.getSoPhong() + " - " + khach.getHoTen());
        }
        ArrayAdapter<String> adapterPhong = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, tenCacPhong);
        adapterPhong.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spDonDangO.setAdapter(adapterPhong);

        donDangChon = danhSachDonDangO.get(0);
        hienChiTietDon();
    }

    private void hienChiTietDon() {
        Phong phong = db.layPhong(donDangChon.getMaPhong());
        NguoiDung khach = db.layNguoiDung(donDangChon.getMaKhach());
        txtThongTinDon.setText("Phòng " + phong.getSoPhong() + " (" + phong.getLoaiPhong() + ")\n"
                + "Khách: " + khach.getHoTen() + ", SĐT " + khach.getSoDienThoai() + "\n"
                + "Từ " + DinhDang.ngayHienThi(donDangChon.getNgayNhan())
                + " đến " + DinhDang.ngayHienThi(donDangChon.getNgayTra()) + "\n"
                + donDangChon.getThongTinKhaiBao());
        taiDichVuDaGhi();
    }

    private void taiDichVuDaGhi() {
        layoutDichVuDaGhi.removeAllViews();
        ArrayList<SuDungDichVu> danhSach = db.layDichVuCuaDon(donDangChon.getMaDatPhong());

        for (SuDungDichVu suDung : danhSach) {
            View item = getLayoutInflater().inflate(R.layout.item_dich_vu, layoutDichVuDaGhi, false);
            TextView txtTenDichVu = item.findViewById(R.id.txtTenDichVu);
            TextView txtChiTiet = item.findViewById(R.id.txtChiTietDichVu);
            Button btnXoa = item.findViewById(R.id.btnXoa);

            DichVu dichVu = db.layDichVu(suDung.getMaDichVu());
            txtTenDichVu.setText(dichVu.getTenDichVu());
            txtChiTiet.setText(suDung.getSoLuong() + " x " + DinhDang.tien(suDung.getDonGia())
                    + " = " + DinhDang.tien(suDung.thanhTien())
                    + ", lúc " + DinhDang.thoiGianHienThi(suDung.getThoiGian()));
            btnXoa.setOnClickListener(v -> hoiXoaDichVu(suDung, dichVu.getTenDichVu()));
            layoutDichVuDaGhi.addView(item);
        }

        if (danhSach.isEmpty()) {
            txtTongDichVu.setText("Chưa ghi dịch vụ nào");
        } else {
            long tongDichVu = db.tinhTienDichVu(donDangChon.getMaDatPhong());
            txtTongDichVu.setText("Tổng dịch vụ: " + DinhDang.tien(tongDichVu));
        }
    }

    private void ghiNhanDichVu() {
        if (donDangChon == null) {
            return;
        }
        DichVu dichVu = (DichVu) spDichVu.getSelectedItem();
        int soLuong;
        try {
            soLuong = Integer.parseInt(edtSoLuong.getText().toString().trim());
        } catch (NumberFormatException e) {
            soLuong = 0;
        }

        try {
            db.ghiNhanDichVu(donDangChon.getMaDatPhong(), dichVu.getMaDichVu(), soLuong);
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, "Đã ghi " + soLuong + " " + dichVu.getTenDichVu(), Toast.LENGTH_SHORT).show();
        edtSoLuong.setText("1");
        taiDichVuDaGhi();
    }

    private void hoiXoaDichVu(SuDungDichVu suDung, String tenDichVu) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Xóa dòng ghi nhầm");
        builder.setMessage("Xóa " + suDung.getSoLuong() + " " + tenDichVu + "?");
        builder.setPositiveButton("Xóa", (dialog, which) -> xoaDichVu(suDung));
        builder.setNegativeButton("Không", null);
        builder.show();
    }

    private void xoaDichVu(SuDungDichVu suDung) {
        try {
            db.xoaDichVuDaGhi(suDung.getMaSuDung());
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        taiDichVuDaGhi();
    }

    // Gửi mã đơn sang M08; khóa "maDatPhong" phải trùng với khóa InvoiceActivity đọc ra.
    private void moHoaDon() {
        if (donDangChon == null) {
            return;
        }
        Intent intent = new Intent(this, InvoiceActivity.class);
        intent.putExtra("maDatPhong", donDangChon.getMaDatPhong());
        startActivity(intent);
    }
}
