package com.gocnho.homestay.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.gocnho.homestay.R;
import com.gocnho.homestay.database.DatabaseHelper;
import com.gocnho.homestay.model.DatPhong;
import com.gocnho.homestay.model.HoaDon;
import com.gocnho.homestay.model.NguoiDung;
import com.gocnho.homestay.model.Phong;
import com.gocnho.homestay.utils.DinhDang;
import com.gocnho.homestay.utils.SessionManager;
import com.gocnho.homestay.view.BieuDoCot;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

// M11 Thống kê doanh thu (quản lý): tổng doanh thu, biểu đồ 7 ngày gần nhất, danh sách hóa đơn đã thanh toán.
public class ThongKeActivity extends AppCompatActivity {
    public static final int SO_NGAY_BIEU_DO = 7;

    private DatabaseHelper db;
    private TextView txtTongDoanhThu;
    private TextView txtSoHoaDon;
    private TextView txtChuaCoHoaDon;
    private BieuDoCot bieuDo;
    private LinearLayout dsHoaDon;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager session = new SessionManager(this);
        if (!session.laQuanLy()) {
            Toast.makeText(this, "Chức năng này dành cho quản lý", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        setContentView(R.layout.activity_thong_ke);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        db = new DatabaseHelper(this);

        txtTongDoanhThu = findViewById(R.id.txtTongDoanhThu);
        txtSoHoaDon = findViewById(R.id.txtSoHoaDon);
        txtChuaCoHoaDon = findViewById(R.id.txtChuaCoHoaDon);
        bieuDo = findViewById(R.id.bieuDo);
        dsHoaDon = findViewById(R.id.dsHoaDon);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (db != null) {
            hienThongKe();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void hienThongKe() {
        ArrayList<HoaDon> danhSach = db.layTatCaHoaDon();
        txtTongDoanhThu.setText(DinhDang.tien(db.tinhTongDoanhThu()));
        txtSoHoaDon.setText("Từ " + danhSach.size() + " hóa đơn đã thanh toán");

        // Biểu đồ: ngày cũ nhất bên trái, hôm nay bên phải.
        String[] nhan = new String[SO_NGAY_BIEU_DO];
        long[] giaTri = new long[SO_NGAY_BIEU_DO];
        LocalDate homNay = LocalDate.now();
        for (int i = 0; i < SO_NGAY_BIEU_DO; i++) {
            LocalDate ngay = homNay.minusDays(SO_NGAY_BIEU_DO - 1 - i);
            nhan[i] = ngay.format(DateTimeFormatter.ofPattern("dd/MM"));
            giaTri[i] = db.tinhDoanhThuNgay(ngay.toString());
        }
        bieuDo.setDuLieu(nhan, giaTri);

        dsHoaDon.removeAllViews();
        txtChuaCoHoaDon.setVisibility(danhSach.isEmpty() ? View.VISIBLE : View.GONE);
        for (HoaDon hoaDon : danhSach) {
            themMotHoaDon(hoaDon);
        }
    }

    private void themMotHoaDon(HoaDon hoaDon) {
        View the = getLayoutInflater().inflate(R.layout.item_hoa_don, dsHoaDon, false);
        TextView txtTieuDe = the.findViewById(R.id.txtTieuDe);
        TextView txtThongTin = the.findViewById(R.id.txtThongTin);
        TextView txtDoanhThu = the.findViewById(R.id.txtDoanhThu);

        DatPhong don = db.layDatPhong(hoaDon.getMaDatPhong());
        Phong phong = db.layPhong(don.getMaPhong());
        NguoiDung khach = db.layNguoiDung(don.getMaKhach());

        long doanhThu = hoaDon.getTienPhong() + hoaDon.getTienDichVu() + hoaDon.getPhiDenBu();

        txtTieuDe.setText("Hóa đơn số " + hoaDon.getMaHoaDon() + ", phòng " + phong.getSoPhong());
        txtThongTin.setText("Khách: " + khach.getHoTen() + "\n"
                + "Lập lúc " + DinhDang.thoiGianHienThi(hoaDon.getNgayLap())
                + ", " + HoaDon.tenPhuongThuc(hoaDon.getPhuongThuc()) + "\n"
                + "Tiền phòng " + DinhDang.tien(hoaDon.getTienPhong())
                + ", dịch vụ " + DinhDang.tien(hoaDon.getTienDichVu())
                + ", đền bù " + DinhDang.tien(hoaDon.getPhiDenBu()));
        txtDoanhThu.setText("Doanh thu: " + DinhDang.tien(doanhThu)
                + " (cọc " + DinhDang.tien(hoaDon.getTienCoc())
                + " + thu khi trả phòng " + DinhDang.tien(hoaDon.getTongTien()) + ")");

        dsHoaDon.addView(the);
    }
}
