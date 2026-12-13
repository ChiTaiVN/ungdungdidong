package com.gocnho.homestay.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.gocnho.homestay.R;
import com.gocnho.homestay.database.DatabaseHelper;
import com.gocnho.homestay.model.DanhGia;
import com.gocnho.homestay.model.DatPhong;
import com.gocnho.homestay.model.Phong;
import com.gocnho.homestay.utils.DinhDang;
import com.gocnho.homestay.utils.SessionManager;

import java.time.LocalDateTime;
import java.util.ArrayList;

public class MyBookingsActivity extends AppCompatActivity {
    private LinearLayout layoutDanhSachDon;
    private TextView txtTrong;

    private RatingBar ratingSao;
    private EditText edtNhanXet;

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

        setContentView(R.layout.activity_my_bookings);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        db = new DatabaseHelper(this);
        layoutDanhSachDon = findViewById(R.id.layoutDanhSachDon);
        txtTrong = findViewById(R.id.txtTrong);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (db != null) {
            taiDanhSachDon();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void taiDanhSachDon() {
        layoutDanhSachDon.removeAllViews();
        ArrayList<DatPhong> danhSachDon = db.layDonCuaKhach(session.getMaNguoiDung());

        if (danhSachDon.isEmpty()) {
            txtTrong.setVisibility(View.VISIBLE);
        } else {
            txtTrong.setVisibility(View.GONE);
        }

        for (DatPhong don : danhSachDon) {
            themMotDon(don);
        }
    }

    private void themMotDon(DatPhong don) {
        View item = getLayoutInflater().inflate(R.layout.item_don, layoutDanhSachDon, false);
        TextView txtTieuDe = item.findViewById(R.id.txtTieuDeDon);
        TextView txtTrangThai = item.findViewById(R.id.txtTrangThai);
        TextView txtThongTin = item.findViewById(R.id.txtThongTin);
        TextView txtGhiChu = item.findViewById(R.id.txtGhiChu);
        Button btnChinh = item.findViewById(R.id.btnChinh);
        Button btnPhu = item.findViewById(R.id.btnPhu);

        Phong phong = db.layPhong(don.getMaPhong());
        long tienPhong = don.tinhTienPhong(phong.getGiaMotDem());

        txtTieuDe.setText("Đơn số " + don.getMaDatPhong() + ", phòng " + phong.getSoPhong());
        txtTrangThai.setText("Trạng thái: " + DatPhong.tenTrangThai(don.getTrangThai()));
        txtThongTin.setText("Từ " + DinhDang.ngayHienThi(don.getNgayNhan())
                + " đến " + DinhDang.ngayHienThi(don.getNgayTra())
                + " (" + don.tinhSoDem() + " đêm), " + don.getSoKhach() + " khách\n"
                + "Tiền phòng: " + DinhDang.tien(tienPhong) + ", tiền cọc: " + DinhDang.tien(don.getTienCoc()));

        String trangThai = don.getTrangThai();
        if (DatPhong.CHO_XAC_NHAN.equals(trangThai)) {
            txtGhiChu.setText("Vui lòng chuyển khoản tiền cọc. Nhân viên sẽ xác nhận khi nhận được tiền. "
                    + "Trả cọc qua payOS thì đơn được xác nhận ngay.");
            txtGhiChu.setVisibility(View.VISIBLE);
            btnChinh.setText("Trả cọc qua payOS");
            btnChinh.setVisibility(View.VISIBLE);
            btnChinh.setOnClickListener(v -> moThanhToanCoc(don));
        } else if (DatPhong.DA_HUY.equals(trangThai)) {
            txtGhiChu.setText("Tiền được hoàn: " + DinhDang.tien(don.getTienHoan()));
            txtGhiChu.setVisibility(View.VISIBLE);
        } else if (DatPhong.DA_TRA.equals(trangThai)) {
            DanhGia danhGia = db.layDanhGiaCuaDon(don.getMaDatPhong());
            if (danhGia != null) {
                txtGhiChu.setText("Bạn đã đánh giá " + danhGia.getSoSao() + " sao");
                txtGhiChu.setVisibility(View.VISIBLE);
            } else {
                btnChinh.setText("Đánh giá");
                btnChinh.setVisibility(View.VISIBLE);
                btnChinh.setOnClickListener(v -> moHopThoaiDanhGia(don));
            }
        }

        if (don.coTheHuy()) {
            btnPhu.setText("Hủy đơn");
            btnPhu.setVisibility(View.VISIBLE);
            btnPhu.setOnClickListener(v -> hoiHuyDon(don));
        }

        layoutDanhSachDon.addView(item);
    }

    private void moThanhToanCoc(DatPhong don) {
        Intent intent = new Intent(this, ThanhToanPayOSActivity.class);
        intent.putExtra("loai", ThanhToanPayOSActivity.LOAI_COC);
        intent.putExtra("maDatPhong", don.getMaDatPhong());
        startActivity(intent);
    }

    // Báo trước số tiền hoàn để khách quyết định; lúc đồng ý, DatabaseHelper tính lại tại đúng thời điểm đó.
    private void hoiHuyDon(DatPhong don) {
        long tienHoanDuKien = don.tinhTienHoan(LocalDateTime.now());

        String lyDo;
        if (DatPhong.CHO_XAC_NHAN.equals(don.getTrangThai())) {
            lyDo = "Đơn chưa được xác nhận nên chưa có tiền cọc để hoàn.";
        } else if (tienHoanDuKien > 0) {
            lyDo = "Hủy trước 24 giờ so với 14:00 ngày nhận phòng nên được hoàn 100% tiền cọc.";
        } else {
            lyDo = "Đã quá mốc 24 giờ trước 14:00 ngày nhận phòng nên không được hoàn tiền cọc.";
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Hủy đơn số " + don.getMaDatPhong());
        builder.setMessage(lyDo + "\nSố tiền hoàn: " + DinhDang.tien(tienHoanDuKien));
        builder.setPositiveButton("Đồng ý hủy", (dialog, which) -> huyDon(don));
        builder.setNegativeButton("Không", null);
        builder.show();
    }

    private void huyDon(DatPhong don) {
        long tienHoan;
        try {
            tienHoan = db.huyDatPhong(don.getMaDatPhong(), session.getMaNguoiDung());
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, "Đã hủy đơn. Tiền hoàn: " + DinhDang.tien(tienHoan), Toast.LENGTH_LONG).show();
        taiDanhSachDon();
    }

    // Gắn xử lý nút Gửi sau show() để chưa chọn sao thì hộp thoại không tự đóng.
    private void moHopThoaiDanhGia(DatPhong don) {
        View view = getLayoutInflater().inflate(R.layout.dialog_danh_gia, null);
        ratingSao = view.findViewById(R.id.ratingSao);
        edtNhanXet = view.findViewById(R.id.edtNhanXet);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Đánh giá đơn số " + don.getMaDatPhong());
        builder.setView(view);
        builder.setPositiveButton("Gửi đánh giá", null);
        builder.setNegativeButton("Để sau", null);
        AlertDialog hopThoai = builder.create();
        hopThoai.show();

        Button btnGui = hopThoai.getButton(AlertDialog.BUTTON_POSITIVE);
        btnGui.setOnClickListener(v -> guiDanhGia(hopThoai, don));
    }

    private void guiDanhGia(AlertDialog hopThoai, DatPhong don) {
        int soSao = (int) ratingSao.getRating();
        String nhanXet = edtNhanXet.getText().toString().trim();
        try {
            db.danhGia(don.getMaDatPhong(), session.getMaNguoiDung(), soSao, nhanXet);
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        hopThoai.dismiss();
        Toast.makeText(this, "Cảm ơn bạn đã đánh giá " + soSao + " sao", Toast.LENGTH_SHORT).show();
        taiDanhSachDon();
    }
}
