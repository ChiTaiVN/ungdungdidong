package com.gocnho.homestay.activity;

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
import com.gocnho.homestay.model.NguoiDung;
import com.gocnho.homestay.model.Phong;
import com.gocnho.homestay.utils.DinhDang;
import com.gocnho.homestay.utils.SessionManager;

import java.util.ArrayList;

public class ManageBookingsActivity extends AppCompatActivity {
    private LinearLayout layoutChoXacNhan;
    private LinearLayout layoutNhanPhong;
    private TextView txtTrongChoXacNhan;
    private TextView txtTrongNhanPhong;

    private EditText edtGiayTo;
    private EditText edtSoKhachThucTe;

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

        setContentView(R.layout.activity_manage_bookings);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        db = new DatabaseHelper(this);

        layoutChoXacNhan = findViewById(R.id.layoutChoXacNhan);
        layoutNhanPhong = findViewById(R.id.layoutNhanPhong);
        txtTrongChoXacNhan = findViewById(R.id.txtTrongChoXacNhan);
        txtTrongNhanPhong = findViewById(R.id.txtTrongNhanPhong);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (db != null) {
            taiDanhSach();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void taiDanhSach() {
        taiDonChoXacNhan();
        taiDonNhanPhongHomNay();
    }

    private View taoTheDon(DatPhong don, LinearLayout layoutCha) {
        View item = getLayoutInflater().inflate(R.layout.item_don, layoutCha, false);
        TextView txtTieuDe = item.findViewById(R.id.txtTieuDeDon);
        TextView txtTrangThai = item.findViewById(R.id.txtTrangThai);
        TextView txtThongTin = item.findViewById(R.id.txtThongTin);

        Phong phong = db.layPhong(don.getMaPhong());
        NguoiDung khach = db.layNguoiDung(don.getMaKhach());

        txtTieuDe.setText("Đơn số " + don.getMaDatPhong() + ", phòng " + phong.getSoPhong());
        txtTrangThai.setText("Trạng thái: " + DatPhong.tenTrangThai(don.getTrangThai()));
        txtThongTin.setText("Khách: " + khach.getHoTen() + ", SĐT " + khach.getSoDienThoai() + "\n"
                + "Từ " + DinhDang.ngayHienThi(don.getNgayNhan()) + " đến " + DinhDang.ngayHienThi(don.getNgayTra())
                + ", " + don.getSoKhach() + " khách\n"
                + "Tiền cọc: " + DinhDang.tien(don.getTienCoc()));
        return item;
    }

    private void taiDonChoXacNhan() {
        layoutChoXacNhan.removeAllViews();
        ArrayList<DatPhong> danhSach = db.layDonChoXacNhan();
        if (danhSach.isEmpty()) {
            txtTrongChoXacNhan.setVisibility(View.VISIBLE);
        } else {
            txtTrongChoXacNhan.setVisibility(View.GONE);
        }

        for (DatPhong don : danhSach) {
            View item = taoTheDon(don, layoutChoXacNhan);
            Button btnChinh = item.findViewById(R.id.btnChinh);
            Button btnPhu = item.findViewById(R.id.btnPhu);

            btnChinh.setText("Xác nhận");
            btnChinh.setVisibility(View.VISIBLE);
            btnChinh.setOnClickListener(v -> hoiXacNhanDon(don));

            btnPhu.setText("Từ chối");
            btnPhu.setVisibility(View.VISIBLE);
            btnPhu.setOnClickListener(v -> hoiTuChoiDon(don));

            layoutChoXacNhan.addView(item);
        }
    }

    private void hoiXacNhanDon(DatPhong don) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Xác nhận đơn số " + don.getMaDatPhong());
        builder.setMessage("Đã nhận đủ tiền cọc " + DinhDang.tien(don.getTienCoc()) + "?");
        builder.setPositiveButton("Đã nhận cọc", (dialog, which) -> xacNhanDon(don));
        builder.setNegativeButton("Không", null);
        builder.show();
    }

    private void xacNhanDon(DatPhong don) {
        try {
            db.xacNhanDon(don.getMaDatPhong());
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, "Đã xác nhận đơn số " + don.getMaDatPhong(), Toast.LENGTH_SHORT).show();
        taiDanhSach();
    }

    private void hoiTuChoiDon(DatPhong don) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Từ chối đơn số " + don.getMaDatPhong());
        builder.setMessage("Chưa nhận được tiền cọc? Đơn sẽ chuyển sang Đã hủy và phòng trống lại.");
        builder.setPositiveButton("Từ chối", (dialog, which) -> tuChoiDon(don));
        builder.setNegativeButton("Không", null);
        builder.show();
    }

    private void tuChoiDon(DatPhong don) {
        try {
            db.tuChoiDon(don.getMaDatPhong());
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, "Đã từ chối đơn số " + don.getMaDatPhong(), Toast.LENGTH_SHORT).show();
        taiDanhSach();
    }

    private void taiDonNhanPhongHomNay() {
        layoutNhanPhong.removeAllViews();
        ArrayList<DatPhong> danhSach = db.layDonNhanPhongHomNay();
        if (danhSach.isEmpty()) {
            txtTrongNhanPhong.setVisibility(View.VISIBLE);
        } else {
            txtTrongNhanPhong.setVisibility(View.GONE);
        }

        for (DatPhong don : danhSach) {
            View item = taoTheDon(don, layoutNhanPhong);
            Button btnChinh = item.findViewById(R.id.btnChinh);
            btnChinh.setText("Nhận phòng");
            btnChinh.setVisibility(View.VISIBLE);
            btnChinh.setOnClickListener(v -> moHopThoaiNhanPhong(don));
            layoutNhanPhong.addView(item);
        }
    }

    // Gắn xử lý nút Nhận phòng sau show() để thiếu điều kiện thì hộp thoại không tự đóng.
    private void moHopThoaiNhanPhong(DatPhong don) {
        View view = getLayoutInflater().inflate(R.layout.dialog_nhan_phong, null);
        TextView txtThongTinDon = view.findViewById(R.id.txtThongTinDon);
        edtGiayTo = view.findViewById(R.id.edtGiayTo);
        edtSoKhachThucTe = view.findViewById(R.id.edtSoKhachThucTe);

        Phong phong = db.layPhong(don.getMaPhong());
        txtThongTinDon.setText("Phòng " + phong.getSoPhong() + " (tối đa " + phong.getSucChua() + " khách)\n"
                + "Đặt cho " + don.getSoKhach() + " khách");
        edtSoKhachThucTe.setText(String.valueOf(don.getSoKhach()));

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Nhận phòng, đơn số " + don.getMaDatPhong());
        builder.setView(view);
        builder.setPositiveButton("Nhận phòng", null);
        builder.setNegativeButton("Hủy", null);
        AlertDialog hopThoai = builder.create();
        hopThoai.show();

        Button btnNhanPhong = hopThoai.getButton(AlertDialog.BUTTON_POSITIVE);
        btnNhanPhong.setOnClickListener(v -> nhanPhong(hopThoai, don));
    }

    private void nhanPhong(AlertDialog hopThoai, DatPhong don) {
        String giayTo = edtGiayTo.getText().toString().trim();
        int soKhachThucTe;
        try {
            soKhachThucTe = Integer.parseInt(edtSoKhachThucTe.getText().toString().trim());
        } catch (NumberFormatException e) {
            soKhachThucTe = 0;
        }

        try {
            db.nhanPhong(don.getMaDatPhong(), giayTo, soKhachThucTe);
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        hopThoai.dismiss();
        Toast.makeText(this, "Đã nhận phòng. Giao chìa khóa cho khách.", Toast.LENGTH_SHORT).show();
        taiDanhSach();
    }
}
