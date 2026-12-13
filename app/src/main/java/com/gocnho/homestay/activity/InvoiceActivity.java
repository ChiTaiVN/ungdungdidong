package com.gocnho.homestay.activity;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.gocnho.homestay.R;
import com.gocnho.homestay.database.DatabaseHelper;
import com.gocnho.homestay.model.DatPhong;
import com.gocnho.homestay.model.DichVu;
import com.gocnho.homestay.model.HoaDon;
import com.gocnho.homestay.model.NguoiDung;
import com.gocnho.homestay.model.Phong;
import com.gocnho.homestay.model.SuDungDichVu;
import com.gocnho.homestay.utils.DinhDang;
import com.gocnho.homestay.utils.SessionManager;

import java.util.ArrayList;

public class InvoiceActivity extends AppCompatActivity {
    private int maDatPhong;
    private DatPhong don;
    private Phong phong;
    private DatabaseHelper db;

    private EditText edtPhiDenBu;
    private TextView txtPhiDenBu;
    private TextView txtTienPhong;
    private TextView txtTienDichVu;
    private TextView txtTienCoc;
    private TextView txtTongTien;
    private RadioGroup rgPhuongThuc;
    private LinearLayout layoutThanhToan;
    private LinearLayout layoutDaThanhToan;
    private TextView txtThongTinHoaDon;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager session = new SessionManager(this);
        if (!session.laNhanVien()) {
            Toast.makeText(this, "Chức năng này dành cho nhân viên", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_invoice);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        db = new DatabaseHelper(this);

        maDatPhong = getIntent().getIntExtra("maDatPhong", 0);
        don = db.layDatPhong(maDatPhong);
        if (don == null || !DatPhong.DANG_O.equals(don.getTrangThai())) {
            Toast.makeText(this, "Đơn này không ở trạng thái Đang ở", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        phong = db.layPhong(don.getMaPhong());
        setTitle("Hóa đơn phòng " + phong.getSoPhong());

        edtPhiDenBu = findViewById(R.id.edtPhiDenBu);
        txtPhiDenBu = findViewById(R.id.txtPhiDenBu);
        txtTienPhong = findViewById(R.id.txtTienPhong);
        txtTienDichVu = findViewById(R.id.txtTienDichVu);
        txtTienCoc = findViewById(R.id.txtTienCoc);
        txtTongTien = findViewById(R.id.txtTongTien);
        rgPhuongThuc = findViewById(R.id.rgPhuongThuc);
        layoutThanhToan = findViewById(R.id.layoutThanhToan);
        layoutDaThanhToan = findViewById(R.id.layoutDaThanhToan);
        txtThongTinHoaDon = findViewById(R.id.txtThongTinHoaDon);
        Button btnDaThuTien = findViewById(R.id.btnDaThuTien);
        Button btnThuQuaPayOS = findViewById(R.id.btnThuQuaPayOS);
        Button btnXong = findViewById(R.id.btnXong);

        hienThongTinDon();

        edtPhiDenBu.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                tinhLaiTongTien();
            }
        });

        btnDaThuTien.setOnClickListener(v -> hoiDaThuTien());
        btnThuQuaPayOS.setOnClickListener(v -> moThanhToanPayOS());
        btnXong.setOnClickListener(v -> finish());

        tinhLaiTongTien();
    }

    // Quay lại từ màn hình payOS: nếu khách đã trả xong thì hóa đơn đã được lưu, hiện luôn hóa đơn đó.
    @Override
    protected void onResume() {
        super.onResume();
        HoaDon hoaDonDaLuu = db.layHoaDon(maDatPhong);
        if (hoaDonDaLuu != null) {
            hienHoaDonDaLuu(hoaDonDaLuu);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void hienThongTinDon() {
        NguoiDung khach = db.layNguoiDung(don.getMaKhach());
        TextView txtThongTinDon = findViewById(R.id.txtThongTinDon);
        txtThongTinDon.setText("Đơn số " + don.getMaDatPhong() + ", phòng " + phong.getSoPhong() + "\n"
                + "Khách: " + khach.getHoTen() + "\n"
                + "Từ " + DinhDang.ngayHienThi(don.getNgayNhan()) + " đến " + DinhDang.ngayHienThi(don.getNgayTra()));

        TextView txtNhanTienPhong = findViewById(R.id.txtNhanTienPhong);
        txtNhanTienPhong.setText("Tiền phòng (" + don.tinhSoDem() + " đêm x " + DinhDang.tien(phong.getGiaMotDem()) + ")");

        ArrayList<SuDungDichVu> danhSach = db.layDichVuCuaDon(maDatPhong);
        String chuoiDichVu = "";
        for (SuDungDichVu suDung : danhSach) {
            DichVu dichVu = db.layDichVu(suDung.getMaDichVu());
            chuoiDichVu = chuoiDichVu + "- " + dichVu.getTenDichVu() + ": " + suDung.getSoLuong()
                    + " x " + DinhDang.tien(suDung.getDonGia()) + "\n";
        }
        if (danhSach.isEmpty()) {
            chuoiDichVu = "Không dùng dịch vụ";
        }
        TextView txtDanhSachDichVu = findViewById(R.id.txtDanhSachDichVu);
        txtDanhSachDichVu.setText(chuoiDichVu.trim());
    }

    // Để trống tính là 0; nhập sai trả về -1.
    private long docPhiDenBu() {
        String chu = edtPhiDenBu.getText().toString().trim();
        if (chu.isEmpty()) {
            return 0;
        }
        try {
            return Long.parseLong(chu);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private String layPhuongThucDangChon() {
        if (rgPhuongThuc.getCheckedRadioButtonId() == R.id.rbChuyenKhoan) {
            return HoaDon.CHUYEN_KHOAN;
        }
        return HoaDon.TIEN_MAT;
    }

    // Dùng DatabaseHelper.tinhHoaDon, cùng hàm lúc lưu, nên tổng hiện ra luôn khớp hóa đơn.
    private void tinhLaiTongTien() {
        long phiDenBu = docPhiDenBu();
        if (phiDenBu < 0) {
            txtTongTien.setText("Phí đền bù không hợp lệ");
            return;
        }
        try {
            HoaDon hoaDonTam = db.tinhHoaDon(maDatPhong, phiDenBu);
            hienSoTien(hoaDonTam);
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void hienSoTien(HoaDon hoaDon) {
        txtTienPhong.setText(DinhDang.tien(hoaDon.getTienPhong()));
        txtTienDichVu.setText(DinhDang.tien(hoaDon.getTienDichVu()));
        txtPhiDenBu.setText(DinhDang.tien(hoaDon.getPhiDenBu()));
        txtTienCoc.setText("- " + DinhDang.tien(hoaDon.getTienCoc()));
        txtTongTien.setText(DinhDang.tien(hoaDon.getTongTien()));
    }

    private void hoiDaThuTien() {
        long phiDenBu = docPhiDenBu();
        if (phiDenBu < 0) {
            Toast.makeText(this, "Phí đền bù không hợp lệ", Toast.LENGTH_SHORT).show();
            return;
        }
        String phuongThuc = layPhuongThucDangChon();

        HoaDon hoaDonTam;
        try {
            hoaDonTam = db.tinhHoaDon(maDatPhong, phiDenBu);
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Xác nhận đã thu tiền");
        builder.setMessage("Đã thu " + DinhDang.tien(hoaDonTam.getTongTien()) + " bằng "
                + HoaDon.tenPhuongThuc(phuongThuc) + "?\n\n"
                + "Sau khi lưu, đơn chuyển sang Đã trả phòng và phòng " + phong.getSoPhong() + " chuyển sang Chờ dọn.");
        builder.setPositiveButton("Đã thu tiền", (dialog, which) -> thanhToan(phiDenBu, phuongThuc));
        builder.setNegativeButton("Không", null);
        builder.show();
    }

    // Gửi phí đền bù đang nhập sang màn hình payOS để tính đúng tổng bằng tinhHoaDon.
    // Tổng bằng 0 (tiền cọc đã đủ) thì không cần mã QR, nhân viên bấm Đã thu tiền như bình thường.
    private void moThanhToanPayOS() {
        long phiDenBu = docPhiDenBu();
        if (phiDenBu < 0) {
            Toast.makeText(this, "Phí đền bù không hợp lệ", Toast.LENGTH_SHORT).show();
            return;
        }
        HoaDon hoaDonTam;
        try {
            hoaDonTam = db.tinhHoaDon(maDatPhong, phiDenBu);
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        if (hoaDonTam.getTongTien() <= 0) {
            Toast.makeText(this, "Tổng phải thu là 0 đ, hãy bấm Đã thu tiền", Toast.LENGTH_LONG).show();
            return;
        }
        Intent intent = new Intent(this, ThanhToanPayOSActivity.class);
        intent.putExtra("loai", ThanhToanPayOSActivity.LOAI_TRA_PHONG);
        intent.putExtra("maDatPhong", maDatPhong);
        intent.putExtra("phiDenBu", phiDenBu);
        startActivity(intent);
    }

    private void thanhToan(long phiDenBu, String phuongThuc) {
        HoaDon hoaDon;
        try {
            hoaDon = db.thanhToan(maDatPhong, phiDenBu, phuongThuc);
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, "Đã lưu hóa đơn", Toast.LENGTH_SHORT).show();
        hienHoaDonDaLuu(hoaDon);
    }

    private void hienHoaDonDaLuu(HoaDon hoaDon) {
        edtPhiDenBu.setVisibility(View.GONE);
        txtPhiDenBu.setVisibility(View.VISIBLE);
        layoutThanhToan.setVisibility(View.GONE);
        layoutDaThanhToan.setVisibility(View.VISIBLE);
        hienSoTien(hoaDon);
        txtThongTinHoaDon.setText("Đã thanh toán. Hóa đơn số " + hoaDon.getMaHoaDon() + "\n"
                + "Lập lúc " + DinhDang.thoiGianHienThi(hoaDon.getNgayLap()) + "\n"
                + "Cách trả: " + HoaDon.tenPhuongThuc(hoaDon.getPhuongThuc()) + "\n"
                + "Phòng " + phong.getSoPhong() + " chuyển sang Chờ dọn.");
    }
}
