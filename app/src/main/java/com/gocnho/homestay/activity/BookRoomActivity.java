package com.gocnho.homestay.activity;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.gocnho.homestay.R;
import com.gocnho.homestay.database.DatabaseHelper;
import com.gocnho.homestay.model.DatPhong;
import com.gocnho.homestay.model.Phong;
import com.gocnho.homestay.utils.DinhDang;
import com.gocnho.homestay.utils.SessionManager;

import java.time.LocalDate;
import java.util.ArrayList;

public class BookRoomActivity extends AppCompatActivity {
    private LocalDate ngayNhan;
    private LocalDate ngayTra;

    private Button btnNgayNhan;
    private Button btnNgayTra;
    private EditText edtSoKhach;
    private TextView txtKetQua;
    private LinearLayout layoutDanhSachPhong;

    private DatabaseHelper db;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new SessionManager(this);
        if (!session.laKhachHang()) {
            Toast.makeText(this, "Chức năng này dành cho khách hàng", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_book_room);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        db = new DatabaseHelper(this);

        btnNgayNhan = findViewById(R.id.btnNgayNhan);
        btnNgayTra = findViewById(R.id.btnNgayTra);
        edtSoKhach = findViewById(R.id.edtSoKhach);
        txtKetQua = findViewById(R.id.txtKetQua);
        layoutDanhSachPhong = findViewById(R.id.layoutDanhSachPhong);
        Button btnTimPhong = findViewById(R.id.btnTimPhong);

        ngayNhan = LocalDate.now();
        ngayTra = ngayNhan.plusDays(1);
        hienNgayDaChon();

        btnNgayNhan.setOnClickListener(v -> chonNgayNhan());
        btnNgayTra.setOnClickListener(v -> chonNgayTra());
        btnTimPhong.setOnClickListener(v -> timPhong());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void hienNgayDaChon() {
        btnNgayNhan.setText(DinhDang.ngayHienThi(ngayNhan));
        btnNgayTra.setText(DinhDang.ngayHienThi(ngayTra));
    }

    // DatePicker đếm tháng từ 0 (tháng 1 là 0) nên truyền vào tháng - 1.
    private void chonNgayNhan() {
        DatePickerDialog hopThoai = new DatePickerDialog(this,
                (view, nam, thang, ngay) -> datNgayNhan(nam, thang, ngay),
                ngayNhan.getYear(), ngayNhan.getMonthValue() - 1, ngayNhan.getDayOfMonth());
        hopThoai.show();
    }

    // DatePicker trả về tháng tính từ 0 nên phải cộng 1. Ngày trả phải sau ngày nhận.
    private void datNgayNhan(int nam, int thang, int ngay) {
        ngayNhan = LocalDate.of(nam, thang + 1, ngay);

        if (!ngayTra.isAfter(ngayNhan)) {
            ngayTra = ngayNhan.plusDays(1);
        }
        hienNgayDaChon();
        xoaKetQua();
    }

    private void chonNgayTra() {
        DatePickerDialog hopThoai = new DatePickerDialog(this,
                (view, nam, thang, ngay) -> datNgayTra(nam, thang, ngay),
                ngayTra.getYear(), ngayTra.getMonthValue() - 1, ngayTra.getDayOfMonth());
        hopThoai.show();
    }

    private void datNgayTra(int nam, int thang, int ngay) {
        ngayTra = LocalDate.of(nam, thang + 1, ngay);
        hienNgayDaChon();
        xoaKetQua();
    }

    private void xoaKetQua() {
        txtKetQua.setText("");
        layoutDanhSachPhong.removeAllViews();
    }

    private int docSoKhach() {
        String chu = edtSoKhach.getText().toString().trim();
        try {
            return Integer.parseInt(chu);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void timPhong() {
        int soKhach = docSoKhach();
        String loi = DatPhong.kiemTraNgayDat(ngayNhan, ngayTra, soKhach);
        if (loi != null) {
            Toast.makeText(this, loi, Toast.LENGTH_SHORT).show();
            return;
        }

        ArrayList<Phong> danhSachPhong = db.timPhongTrong(ngayNhan.toString(), ngayTra.toString(), soKhach);
        layoutDanhSachPhong.removeAllViews();

        if (danhSachPhong.isEmpty()) {
            txtKetQua.setText("Không còn phòng trống cho " + soKhach + " khách trong những ngày này. "
                    + "Phòng lớn nhất chứa 3 khách, nhóm đông hơn có thể đặt nhiều phòng.");
            return;
        }

        txtKetQua.setText("Có " + danhSachPhong.size() + " phòng trống");
        for (Phong phong : danhSachPhong) {
            themMotPhong(phong, soKhach);
        }
    }

    // Đơn tạm (không lưu) chỉ để gọi các hàm tính tiền của DatPhong, không tự viết lại công thức.
    private DatPhong taoDonTamTinh() {
        DatPhong donTam = new DatPhong();
        donTam.setNgayNhan(ngayNhan.toString());
        donTam.setNgayTra(ngayTra.toString());
        return donTam;
    }

    private void themMotPhong(Phong phong, int soKhach) {
        View item = getLayoutInflater().inflate(R.layout.item_phong, layoutDanhSachPhong, false);
        TextView txtSoPhong = item.findViewById(R.id.txtSoPhong);
        TextView txtLoaiPhong = item.findViewById(R.id.txtLoaiPhong);
        TextView txtTienPhong = item.findViewById(R.id.txtTienPhong);
        Button btnDat = item.findViewById(R.id.btnDat);

        DatPhong donTam = taoDonTamTinh();
        long tienPhong = donTam.tinhTienPhong(phong.getGiaMotDem());
        long tienCoc = donTam.tinhTienCoc(phong.getGiaMotDem());

        txtSoPhong.setText("Phòng " + phong.getSoPhong());
        txtLoaiPhong.setText(phong.getLoaiPhong() + ", tối đa " + phong.getSucChua() + " khách, "
                + DinhDang.tien(phong.getGiaMotDem()) + " một đêm");
        txtTienPhong.setText("Tiền phòng " + donTam.tinhSoDem() + " đêm: " + DinhDang.tien(tienPhong)
                + "\nTiền cọc (30%): " + DinhDang.tien(tienCoc));

        btnDat.setOnClickListener(v -> hoiXacNhanDatPhong(phong, soKhach));
        layoutDanhSachPhong.addView(item);
    }

    private void hoiXacNhanDatPhong(Phong phong, int soKhach) {
        DatPhong donTam = taoDonTamTinh();
        long tienPhong = donTam.tinhTienPhong(phong.getGiaMotDem());
        long tienCoc = donTam.tinhTienCoc(phong.getGiaMotDem());

        String noiDung = "Phòng " + phong.getSoPhong() + " (" + phong.getLoaiPhong() + ")\n"
                + "Từ " + DinhDang.ngayHienThi(ngayNhan) + " đến " + DinhDang.ngayHienThi(ngayTra)
                + ", " + soKhach + " khách\n"
                + "Tiền phòng: " + DinhDang.tien(tienPhong) + "\n"
                + "Tiền cọc cần chuyển khoản: " + DinhDang.tien(tienCoc) + "\n\n"
                + "Nhân viên sẽ xác nhận đơn khi nhận được tiền cọc.";

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Xác nhận đặt phòng");
        builder.setMessage(noiDung);
        builder.setPositiveButton("Đặt phòng", (dialog, which) -> datPhong(phong, soKhach));
        builder.setNegativeButton("Không", null);
        builder.show();
    }

    // Lỗi thì tải lại danh sách vì phòng có thể vừa bị người khác đặt.
    private void datPhong(Phong phong, int soKhach) {
        int maDonMoi;
        try {
            maDonMoi = db.taoDonDatPhong(session.getMaNguoiDung(), phong.getMaPhong(),
                    ngayNhan.toString(), ngayTra.toString(), soKhach);
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            timPhong();
            return;
        }

        DatPhong don = db.layDatPhong(maDonMoi);
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Đặt phòng thành công");
        builder.setMessage("Đơn số " + don.getMaDatPhong() + ", phòng " + phong.getSoPhong() + "\n"
                + "Trạng thái: " + DatPhong.tenTrangThai(don.getTrangThai()) + "\n"
                + "Tiền cọc cần chuyển khoản: " + DinhDang.tien(don.getTienCoc()) + "\n"
                + "Trả cọc qua payOS thì đơn được xác nhận ngay, không cần chờ nhân viên.");
        builder.setPositiveButton("Trả cọc qua payOS", (dialog, which) -> moThanhToanCoc(maDonMoi));
        builder.setNeutralButton("Xem đơn của tôi", (dialog, which) -> moDonCuaToi());
        builder.setNegativeButton("Đóng", (dialog, which) -> timPhong());
        builder.setCancelable(false);
        builder.show();
    }

    // Mở màn hình payOS rồi đóng màn hình đặt phòng; trả xong khách xem kết quả ở Đơn của tôi.
    private void moThanhToanCoc(int maDon) {
        Intent intent = new Intent(this, ThanhToanPayOSActivity.class);
        intent.putExtra("loai", ThanhToanPayOSActivity.LOAI_COC);
        intent.putExtra("maDatPhong", maDon);
        startActivity(intent);
        finish();
    }

    private void moDonCuaToi() {
        startActivity(new Intent(this, MyBookingsActivity.class));
        finish();
    }
}
