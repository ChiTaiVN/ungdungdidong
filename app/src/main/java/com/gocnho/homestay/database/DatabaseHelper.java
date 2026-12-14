package com.gocnho.homestay.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.gocnho.homestay.model.DanhGia;
import com.gocnho.homestay.model.DatPhong;
import com.gocnho.homestay.model.DichVu;
import com.gocnho.homestay.model.HoaDon;
import com.gocnho.homestay.model.NguoiDung;
import com.gocnho.homestay.model.Phong;
import com.gocnho.homestay.model.SuDungDichVu;
import com.gocnho.homestay.utils.DinhDang;
import com.gocnho.homestay.utils.DongBoHelper;
import com.gocnho.homestay.utils.LoiNghiepVu;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String TEN_CSDL = "homestay_gocnho.db";
    // Phiên bản 2: thêm tài khoản quản lý (vai trò QUAN_LY).
    private static final int PHIEN_BAN = 2;

    // 7 bảng được đồng bộ lên máy chủ, xếp bảng cha trước, bảng con sau (theo khóa ngoại).
    private static final String[] CAC_BANG = {
            "NguoiDung", "Phong", "DichVu", "DatPhong", "SuDungDichVu", "HoaDon", "DanhGia"};

    private final Context context;
    // true: sau mỗi lần ghi thì gửi dữ liệu lên máy chủ. CSDL kiểm thử để false nên không đụng máy chủ.
    private final boolean dongBo;

    public DatabaseHelper(Context context) {
        super(context, TEN_CSDL, null, PHIEN_BAN);
        this.context = context.getApplicationContext();
        this.dongBo = true;
    }

    // Dùng cho kiểm thử: tạo CSDL tên khác để không đụng vào dữ liệu demo.
    public DatabaseHelper(Context context, String tenCsdl) {
        super(context, tenCsdl, null, PHIEN_BAN);
        this.context = context.getApplicationContext();
        this.dongBo = false;
    }

    // Gọi cuối mỗi hàm ghi dữ liệu: gửi bản mới lên máy chủ ở luồng nền.
    private void baoThayDoi() {
        if (dongBo) {
            DongBoHelper.guiLenNen(context);
        }
    }

    // Xuất toàn bộ 7 bảng thành JSON để gửi lên máy chủ: {"NguoiDung": [{...}, ...], "Phong": [...], ...}
    public JSONObject xuatDuLieu() throws JSONException {
        SQLiteDatabase db = getReadableDatabase();
        JSONObject duLieu = new JSONObject();
        for (String tenBang : CAC_BANG) {
            JSONArray cacDong = new JSONArray();
            Cursor cursor = db.rawQuery("SELECT * FROM " + tenBang, null);
            while (cursor.moveToNext()) {
                JSONObject dong = new JSONObject();
                for (int i = 0; i < cursor.getColumnCount(); i++) {
                    int kieu = cursor.getType(i);
                    if (kieu == Cursor.FIELD_TYPE_NULL) {
                        dong.put(cursor.getColumnName(i), JSONObject.NULL);
                    } else if (kieu == Cursor.FIELD_TYPE_INTEGER) {
                        dong.put(cursor.getColumnName(i), cursor.getLong(i));
                    } else {
                        dong.put(cursor.getColumnName(i), cursor.getString(i));
                    }
                }
                cacDong.put(dong);
            }
            cursor.close();
            duLieu.put(tenBang, cacDong);
        }
        return duLieu;
    }

    // Thay toàn bộ dữ liệu trên máy bằng dữ liệu tải từ máy chủ, trong một giao tác:
    // lỗi giữa chừng thì giữ nguyên dữ liệu cũ. Giữ nguyên mã (khóa chính) để các khóa ngoại vẫn khớp.
    public void nhapDuLieu(JSONObject duLieu) throws JSONException {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (int i = CAC_BANG.length - 1; i >= 0; i--) {
                db.delete(CAC_BANG[i], null, null);
            }
            for (String tenBang : CAC_BANG) {
                JSONArray cacDong = duLieu.optJSONArray(tenBang);
                if (cacDong == null) {
                    continue;
                }
                for (int i = 0; i < cacDong.length(); i++) {
                    JSONObject dong = cacDong.getJSONObject(i);
                    ContentValues values = new ContentValues();
                    JSONArray cacCot = dong.names();
                    for (int j = 0; cacCot != null && j < cacCot.length(); j++) {
                        String tenCot = cacCot.getString(j);
                        Object giaTri = dong.get(tenCot);
                        if (giaTri == JSONObject.NULL) {
                            values.putNull(tenCot);
                        } else if (giaTri instanceof Number) {
                            values.put(tenCot, ((Number) giaTri).longValue());
                        } else {
                            values.put(tenCot, giaTri.toString());
                        }
                    }
                    db.insertOrThrow(tenBang, null, values);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // SQLite mặc định không kiểm tra khóa ngoại, phải bật mỗi lần mở CSDL.
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);

        db.setForeignKeyConstraintsEnabled(true);
    }

    // Chỉ chạy một lần khi chưa có file CSDL, nên dữ liệu mẫu không bị chèn lại.
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE NguoiDung ("
                + "maNguoiDung INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "tenDangNhap TEXT NOT NULL UNIQUE, "
                + "matKhau TEXT NOT NULL, "
                + "hoTen TEXT NOT NULL, "
                + "soDienThoai TEXT, "
                + "vaiTro TEXT NOT NULL)");

        db.execSQL("CREATE TABLE Phong ("
                + "maPhong INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "soPhong TEXT NOT NULL, "
                + "loaiPhong TEXT NOT NULL, "
                + "giaMotDem INTEGER NOT NULL, "
                + "sucChua INTEGER NOT NULL, "
                + "trangThai TEXT NOT NULL)");

        db.execSQL("CREATE TABLE DatPhong ("
                + "maDatPhong INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "maKhach INTEGER NOT NULL, "
                + "maPhong INTEGER NOT NULL, "
                + "ngayNhan TEXT NOT NULL, "
                + "ngayTra TEXT NOT NULL, "
                + "soKhach INTEGER NOT NULL, "
                + "tienCoc INTEGER NOT NULL, "
                + "trangThai TEXT NOT NULL, "
                + "thongTinKhaiBao TEXT, "
                + "tienHoan INTEGER NOT NULL DEFAULT 0, "
                + "FOREIGN KEY (maKhach) REFERENCES NguoiDung(maNguoiDung), "
                + "FOREIGN KEY (maPhong) REFERENCES Phong(maPhong))");

        db.execSQL("CREATE TABLE DanhGia ("
                + "maDanhGia INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "maDatPhong INTEGER NOT NULL UNIQUE, "
                + "soSao INTEGER NOT NULL, "
                + "nhanXet TEXT, "
                + "ngayDanhGia TEXT NOT NULL, "
                + "FOREIGN KEY (maDatPhong) REFERENCES DatPhong(maDatPhong))");

        db.execSQL("CREATE TABLE DichVu ("
                + "maDichVu INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "tenDichVu TEXT NOT NULL, "
                + "donGia INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE SuDungDichVu ("
                + "maSuDung INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "maDatPhong INTEGER NOT NULL, "
                + "maDichVu INTEGER NOT NULL, "
                + "soLuong INTEGER NOT NULL, "
                + "donGia INTEGER NOT NULL, "
                + "thoiGian TEXT NOT NULL, "
                + "FOREIGN KEY (maDatPhong) REFERENCES DatPhong(maDatPhong), "
                + "FOREIGN KEY (maDichVu) REFERENCES DichVu(maDichVu))");

        db.execSQL("CREATE TABLE HoaDon ("
                + "maHoaDon INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "maDatPhong INTEGER NOT NULL UNIQUE, "
                + "tienPhong INTEGER NOT NULL, "
                + "tienDichVu INTEGER NOT NULL, "
                + "phiDenBu INTEGER NOT NULL, "
                + "tienCoc INTEGER NOT NULL, "
                + "tongTien INTEGER NOT NULL, "
                + "phuongThuc TEXT NOT NULL, "
                + "ngayLap TEXT NOT NULL, "
                + "FOREIGN KEY (maDatPhong) REFERENCES DatPhong(maDatPhong))");

        napDuLieuMau(db);
    }

    // Đổi cấu trúc bảng thì tăng PHIEN_BAN và viết ALTER TABLE ở đây, không xóa bảng để giữ dữ liệu.
    // Máy đã cài bản cũ (phiên bản 1) chỉ cần thêm tài khoản quản lý, các đơn và hóa đơn cũ giữ nguyên.
    @Override
    public void onUpgrade(SQLiteDatabase db, int phienBanCu, int phienBanMoi) {
        if (phienBanCu < 2) {
            themNguoiDungMau(db, "quanly", "Quản lý homestay", "0900000010", NguoiDung.QUAN_LY);
        }
    }

    // Dữ liệu mẫu để demo.
    private void napDuLieuMau(SQLiteDatabase db) {
        themNguoiDungMau(db, "khach01", "Khách hàng 01", "0900000001", NguoiDung.KHACH_HANG);
        themNguoiDungMau(db, "khach02", "Khách hàng 02", "0900000002", NguoiDung.KHACH_HANG);
        themNguoiDungMau(db, "nhanvien", "Nhân viên lễ tân", "0900000009", NguoiDung.NHAN_VIEN);
        themNguoiDungMau(db, "quanly", "Quản lý homestay", "0900000010", NguoiDung.QUAN_LY);

        themPhongMau(db, "P101", "Tiêu chuẩn", 350000, 2);
        themPhongMau(db, "P102", "Tiêu chuẩn", 350000, 2);
        themPhongMau(db, "P103", "Tiêu chuẩn", 350000, 2);
        themPhongMau(db, "P201", "Gia đình", 550000, 3);
        themPhongMau(db, "P202", "Gia đình", 550000, 3);
        themPhongMau(db, "P301", "VIP", 750000, 3);

        themDichVuMau(db, "Thuê xe máy", 150000);
        themDichVuMau(db, "Giặt ủi", 50000);
        themDichVuMau(db, "Bữa sáng", 40000);
        themDichVuMau(db, "Nước uống", 15000);
    }

    private void themNguoiDungMau(SQLiteDatabase db, String tenDangNhap, String hoTen, String soDienThoai, String vaiTro) {
        ContentValues values = new ContentValues();
        values.put("tenDangNhap", tenDangNhap);
        values.put("matKhau", "123456");
        values.put("hoTen", hoTen);
        values.put("soDienThoai", soDienThoai);
        values.put("vaiTro", vaiTro);
        db.insert("NguoiDung", null, values);
    }

    private void themPhongMau(SQLiteDatabase db, String soPhong, String loaiPhong, long giaMotDem, int sucChua) {
        ContentValues values = new ContentValues();
        values.put("soPhong", soPhong);
        values.put("loaiPhong", loaiPhong);
        values.put("giaMotDem", giaMotDem);
        values.put("sucChua", sucChua);
        values.put("trangThai", Phong.SAN_SANG);
        db.insert("Phong", null, values);
    }

    private void themDichVuMau(SQLiteDatabase db, String tenDichVu, long donGia) {
        ContentValues values = new ContentValues();
        values.put("tenDichVu", tenDichVu);
        values.put("donGia", donGia);
        db.insert("DichVu", null, values);
    }

    private NguoiDung docNguoiDung(Cursor cursor) {
        NguoiDung nguoiDung = new NguoiDung();
        nguoiDung.setMaNguoiDung(cursor.getInt(cursor.getColumnIndexOrThrow("maNguoiDung")));
        nguoiDung.setTenDangNhap(cursor.getString(cursor.getColumnIndexOrThrow("tenDangNhap")));
        nguoiDung.setMatKhau(cursor.getString(cursor.getColumnIndexOrThrow("matKhau")));
        nguoiDung.setHoTen(cursor.getString(cursor.getColumnIndexOrThrow("hoTen")));
        nguoiDung.setSoDienThoai(cursor.getString(cursor.getColumnIndexOrThrow("soDienThoai")));
        nguoiDung.setVaiTro(cursor.getString(cursor.getColumnIndexOrThrow("vaiTro")));
        return nguoiDung;
    }

    private Phong docPhong(Cursor cursor) {
        Phong phong = new Phong();
        phong.setMaPhong(cursor.getInt(cursor.getColumnIndexOrThrow("maPhong")));
        phong.setSoPhong(cursor.getString(cursor.getColumnIndexOrThrow("soPhong")));
        phong.setLoaiPhong(cursor.getString(cursor.getColumnIndexOrThrow("loaiPhong")));
        phong.setGiaMotDem(cursor.getLong(cursor.getColumnIndexOrThrow("giaMotDem")));
        phong.setSucChua(cursor.getInt(cursor.getColumnIndexOrThrow("sucChua")));
        phong.setTrangThai(cursor.getString(cursor.getColumnIndexOrThrow("trangThai")));
        return phong;
    }

    private DatPhong docDatPhong(Cursor cursor) {
        DatPhong don = new DatPhong();
        don.setMaDatPhong(cursor.getInt(cursor.getColumnIndexOrThrow("maDatPhong")));
        don.setMaKhach(cursor.getInt(cursor.getColumnIndexOrThrow("maKhach")));
        don.setMaPhong(cursor.getInt(cursor.getColumnIndexOrThrow("maPhong")));
        don.setNgayNhan(cursor.getString(cursor.getColumnIndexOrThrow("ngayNhan")));
        don.setNgayTra(cursor.getString(cursor.getColumnIndexOrThrow("ngayTra")));
        don.setSoKhach(cursor.getInt(cursor.getColumnIndexOrThrow("soKhach")));
        don.setTienCoc(cursor.getLong(cursor.getColumnIndexOrThrow("tienCoc")));
        don.setTrangThai(cursor.getString(cursor.getColumnIndexOrThrow("trangThai")));
        don.setThongTinKhaiBao(cursor.getString(cursor.getColumnIndexOrThrow("thongTinKhaiBao")));
        don.setTienHoan(cursor.getLong(cursor.getColumnIndexOrThrow("tienHoan")));
        return don;
    }

    private DichVu docDichVu(Cursor cursor) {
        DichVu dichVu = new DichVu();
        dichVu.setMaDichVu(cursor.getInt(cursor.getColumnIndexOrThrow("maDichVu")));
        dichVu.setTenDichVu(cursor.getString(cursor.getColumnIndexOrThrow("tenDichVu")));
        dichVu.setDonGia(cursor.getLong(cursor.getColumnIndexOrThrow("donGia")));
        return dichVu;
    }

    private SuDungDichVu docSuDungDichVu(Cursor cursor) {
        SuDungDichVu suDung = new SuDungDichVu();
        suDung.setMaSuDung(cursor.getInt(cursor.getColumnIndexOrThrow("maSuDung")));
        suDung.setMaDatPhong(cursor.getInt(cursor.getColumnIndexOrThrow("maDatPhong")));
        suDung.setMaDichVu(cursor.getInt(cursor.getColumnIndexOrThrow("maDichVu")));
        suDung.setSoLuong(cursor.getInt(cursor.getColumnIndexOrThrow("soLuong")));
        suDung.setDonGia(cursor.getLong(cursor.getColumnIndexOrThrow("donGia")));
        suDung.setThoiGian(cursor.getString(cursor.getColumnIndexOrThrow("thoiGian")));
        return suDung;
    }

    private HoaDon docHoaDon(Cursor cursor) {
        HoaDon hoaDon = new HoaDon();
        hoaDon.setMaHoaDon(cursor.getInt(cursor.getColumnIndexOrThrow("maHoaDon")));
        hoaDon.setMaDatPhong(cursor.getInt(cursor.getColumnIndexOrThrow("maDatPhong")));
        hoaDon.setTienPhong(cursor.getLong(cursor.getColumnIndexOrThrow("tienPhong")));
        hoaDon.setTienDichVu(cursor.getLong(cursor.getColumnIndexOrThrow("tienDichVu")));
        hoaDon.setPhiDenBu(cursor.getLong(cursor.getColumnIndexOrThrow("phiDenBu")));
        hoaDon.setTienCoc(cursor.getLong(cursor.getColumnIndexOrThrow("tienCoc")));
        hoaDon.setTongTien(cursor.getLong(cursor.getColumnIndexOrThrow("tongTien")));
        hoaDon.setPhuongThuc(cursor.getString(cursor.getColumnIndexOrThrow("phuongThuc")));
        hoaDon.setNgayLap(cursor.getString(cursor.getColumnIndexOrThrow("ngayLap")));
        return hoaDon;
    }

    private DanhGia docDanhGia(Cursor cursor) {
        DanhGia danhGia = new DanhGia();
        danhGia.setMaDanhGia(cursor.getInt(cursor.getColumnIndexOrThrow("maDanhGia")));
        danhGia.setMaDatPhong(cursor.getInt(cursor.getColumnIndexOrThrow("maDatPhong")));
        danhGia.setSoSao(cursor.getInt(cursor.getColumnIndexOrThrow("soSao")));
        danhGia.setNhanXet(cursor.getString(cursor.getColumnIndexOrThrow("nhanXet")));
        danhGia.setNgayDanhGia(cursor.getString(cursor.getColumnIndexOrThrow("ngayDanhGia")));
        return danhGia;
    }

    public NguoiDung dangNhap(String tenDangNhap, String matKhau) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM NguoiDung WHERE tenDangNhap = ? AND matKhau = ?",
                new String[]{tenDangNhap, matKhau});
        NguoiDung nguoiDung = null;
        if (cursor.moveToFirst()) {
            nguoiDung = docNguoiDung(cursor);
        }
        cursor.close();
        return nguoiDung;
    }

    // Để màn hình đăng nhập báo được "Tài khoản không tồn tại" khác với "Sai mật khẩu".
    public boolean tonTaiTenDangNhap(String tenDangNhap) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT maNguoiDung FROM NguoiDung WHERE tenDangNhap = ?",
                new String[]{tenDangNhap});
        boolean coTonTai = cursor.moveToFirst();
        cursor.close();
        return coTonTai;
    }

    public NguoiDung layNguoiDung(int maNguoiDung) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM NguoiDung WHERE maNguoiDung = ?",
                new String[]{String.valueOf(maNguoiDung)});
        NguoiDung nguoiDung = null;
        if (cursor.moveToFirst()) {
            nguoiDung = docNguoiDung(cursor);
        }
        cursor.close();
        return nguoiDung;
    }

    // Đăng ký luôn tạo vai trò KHACH_HANG; tài khoản nhân viên không tự đăng ký được.
    public void dangKyKhachHang(String hoTen, String soDienThoai, String tenDangNhap, String matKhau)
            throws LoiNghiepVu {
        if (tonTaiTenDangNhap(tenDangNhap)) {
            throw new LoiNghiepVu("Tên đăng nhập \"" + tenDangNhap + "\" đã có người dùng");
        }
        ContentValues values = new ContentValues();
        values.put("tenDangNhap", tenDangNhap);
        values.put("matKhau", matKhau);
        values.put("hoTen", hoTen);
        values.put("soDienThoai", soDienThoai);
        values.put("vaiTro", NguoiDung.KHACH_HANG);
        SQLiteDatabase db = getWritableDatabase();
        db.insert("NguoiDung", null, values);
        baoThayDoi();
    }

    public ArrayList<Phong> layTatCaPhong() {
        ArrayList<Phong> danhSach = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM Phong ORDER BY soPhong", null);
        while (cursor.moveToNext()) {
            danhSach.add(docPhong(cursor));
        }
        cursor.close();
        return danhSach;
    }

    public Phong layPhong(int maPhong) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM Phong WHERE maPhong = ?", new String[]{String.valueOf(maPhong)});
        Phong phong = null;
        if (cursor.moveToFirst()) {
            phong = docPhong(cursor);
        }
        cursor.close();
        return phong;
    }

    // QD01: phòng trống khi không có đơn nào khác (trừ Đã hủy, Đã trả) chồng ngày.
    // Hai khoảng chồng nhau khi: ngayNhan cũ < ngayTra mới VÀ ngayTra cũ > ngayNhan mới.
    // Vì vậy khách cũ trả ngày 03/12 thì khách mới nhận ngày 03/12 vẫn được (trả 12:00, nhận 14:00).
    // Ngày lưu dạng yyyy-MM-dd nên so sánh chuỗi cũng đúng thứ tự thời gian.
    public boolean kiemTraPhongTrong(int maPhong, String ngayNhan, String ngayTra) {
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM DatPhong"
                + " WHERE maPhong = ?"
                + " AND trangThai != ? AND trangThai != ?"
                + " AND ngayNhan < ? AND ngayTra > ?";
        String[] thamSo = {String.valueOf(maPhong), DatPhong.DA_HUY, DatPhong.DA_TRA, ngayTra, ngayNhan};
        Cursor cursor = db.rawQuery(sql, thamSo);
        cursor.moveToFirst();
        int soDonChongNgay = cursor.getInt(0);
        cursor.close();
        return soDonChongNgay == 0;
    }

    public ArrayList<Phong> timPhongTrong(String ngayNhan, String ngayTra, int soKhach) {
        ArrayList<Phong> ketQua = new ArrayList<>();
        ArrayList<Phong> tatCaPhong = layTatCaPhong();
        for (Phong phong : tatCaPhong) {
            boolean duSucChua = phong.getSucChua() >= soKhach;
            if (duSucChua && kiemTraPhongTrong(phong.getMaPhong(), ngayNhan, ngayTra)) {
                ketQua.add(phong);
            }
        }
        return ketQua;
    }

    // Chỉ phòng Chờ dọn mới chuyển về Sẵn sàng được.
    public void donXong(int maPhong) throws LoiNghiepVu {
        Phong phong = layPhong(maPhong);
        if (phong == null || !Phong.CHO_DON.equals(phong.getTrangThai())) {
            throw new LoiNghiepVu("Phòng không ở trạng thái Chờ dọn");
        }
        capNhatTrangThaiPhong(getWritableDatabase(), maPhong, Phong.SAN_SANG);
    }

    private void capNhatTrangThaiPhong(SQLiteDatabase db, int maPhong, String trangThaiMoi) {
        ContentValues values = new ContentValues();
        values.put("trangThai", trangThaiMoi);
        db.update("Phong", values, "maPhong = ?", new String[]{String.valueOf(maPhong)});
        baoThayDoi();
    }

    // QD01: kiểm tra ngày, sức chứa, rồi kiểm tra lại phòng trống ngay trước khi lưu
    // để hai khách không đặt trùng. Đơn mới ở trạng thái Chờ xác nhận, tiền cọc 30%.
    public int taoDonDatPhong(int maKhach, int maPhong, String ngayNhan, String ngayTra, int soKhach)
            throws LoiNghiepVu {
        String loi = DatPhong.kiemTraNgayDat(LocalDate.parse(ngayNhan), LocalDate.parse(ngayTra), soKhach);
        if (loi != null) {
            throw new LoiNghiepVu(loi);
        }

        Phong phong = layPhong(maPhong);
        if (phong == null) {
            throw new LoiNghiepVu("Không tìm thấy phòng");
        }
        if (soKhach > phong.getSucChua()) {
            throw new LoiNghiepVu("Phòng " + phong.getSoPhong() + " chỉ chứa tối đa " + phong.getSucChua() + " khách");
        }

        if (!kiemTraPhongTrong(maPhong, ngayNhan, ngayTra)) {
            throw new LoiNghiepVu("Phòng " + phong.getSoPhong() + " vừa có người đặt trùng ngày, vui lòng chọn phòng khác");
        }

        DatPhong donMoi = new DatPhong();
        donMoi.setNgayNhan(ngayNhan);
        donMoi.setNgayTra(ngayTra);
        long tienCoc = donMoi.tinhTienCoc(phong.getGiaMotDem());

        ContentValues values = new ContentValues();
        values.put("maKhach", maKhach);
        values.put("maPhong", maPhong);
        values.put("ngayNhan", ngayNhan);
        values.put("ngayTra", ngayTra);
        values.put("soKhach", soKhach);
        values.put("tienCoc", tienCoc);
        values.put("trangThai", DatPhong.CHO_XAC_NHAN);
        values.put("tienHoan", 0);
        SQLiteDatabase db = getWritableDatabase();
        long maDonMoi = db.insert("DatPhong", null, values);
        baoThayDoi();
        return (int) maDonMoi;
    }

    public DatPhong layDatPhong(int maDatPhong) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM DatPhong WHERE maDatPhong = ?",
                new String[]{String.valueOf(maDatPhong)});
        DatPhong don = null;
        if (cursor.moveToFirst()) {
            don = docDatPhong(cursor);
        }
        cursor.close();
        return don;
    }

    private ArrayList<DatPhong> layDanhSachDon(String sql, String[] thamSo) {
        ArrayList<DatPhong> danhSach = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(sql, thamSo);
        while (cursor.moveToNext()) {
            danhSach.add(docDatPhong(cursor));
        }
        cursor.close();
        return danhSach;
    }

    public ArrayList<DatPhong> layDonCuaKhach(int maKhach) {
        return layDanhSachDon("SELECT * FROM DatPhong WHERE maKhach = ? ORDER BY maDatPhong DESC",
                new String[]{String.valueOf(maKhach)});
    }

    public ArrayList<DatPhong> layDonChoXacNhan() {
        return layDanhSachDon("SELECT * FROM DatPhong WHERE trangThai = ? ORDER BY ngayNhan",
                new String[]{DatPhong.CHO_XAC_NHAN});
    }

    public ArrayList<DatPhong> layDonNhanPhongHomNay() {
        String homNay = LocalDate.now().toString();
        return layDanhSachDon("SELECT * FROM DatPhong WHERE trangThai = ? AND ngayNhan = ?",
                new String[]{DatPhong.DA_XAC_NHAN, homNay});
    }

    public ArrayList<DatPhong> layDonDangO() {
        return layDanhSachDon("SELECT * FROM DatPhong WHERE trangThai = ?", new String[]{DatPhong.DANG_O});
    }

    private void capNhatTrangThaiDon(SQLiteDatabase db, int maDatPhong, String trangThaiMoi) {
        ContentValues values = new ContentValues();
        values.put("trangThai", trangThaiMoi);
        db.update("DatPhong", values, "maDatPhong = ?", new String[]{String.valueOf(maDatPhong)});
    }

    // Nhân viên thấy tiền cọc đã chuyển khoản (ngoài app) thì xác nhận.
    public void xacNhanDon(int maDatPhong) throws LoiNghiepVu {
        DatPhong don = layDatPhong(maDatPhong);
        if (don == null || !DatPhong.CHO_XAC_NHAN.equals(don.getTrangThai())) {
            throw new LoiNghiepVu("Đơn không còn ở trạng thái Chờ xác nhận");
        }
        capNhatTrangThaiDon(getWritableDatabase(), maDatPhong, DatPhong.DA_XAC_NHAN);
        baoThayDoi();
    }

    // Không thấy tiền cọc thì từ chối: đơn sang Đã hủy nên phòng trống lại cho khoảng ngày đó.
    public void tuChoiDon(int maDatPhong) throws LoiNghiepVu {
        DatPhong don = layDatPhong(maDatPhong);
        if (don == null || !DatPhong.CHO_XAC_NHAN.equals(don.getTrangThai())) {
            throw new LoiNghiepVu("Đơn không còn ở trạng thái Chờ xác nhận");
        }
        capNhatTrangThaiDon(getWritableDatabase(), maDatPhong, DatPhong.DA_HUY);
        baoThayDoi();
    }

    // QD02: tính tiền hoàn tại đúng lúc hủy, ghi vào cột tienHoan và trả về số tiền đó.
    // App chỉ ghi nhận, nhân viên chuyển trả tiền ngoài app.
    public long huyDatPhong(int maDatPhong, int maKhach) throws LoiNghiepVu {
        DatPhong don = layDatPhong(maDatPhong);
        if (don == null) {
            throw new LoiNghiepVu("Không tìm thấy đơn");
        }
        if (don.getMaKhach() != maKhach) {
            throw new LoiNghiepVu("Đây không phải đơn của bạn");
        }
        if (!don.coTheHuy()) {
            throw new LoiNghiepVu("Đơn đang ở trạng thái " + DatPhong.tenTrangThai(don.getTrangThai())
                    + ", không hủy được");
        }

        long tienHoan = don.tinhTienHoan(LocalDateTime.now());

        ContentValues values = new ContentValues();
        values.put("trangThai", DatPhong.DA_HUY);
        values.put("tienHoan", tienHoan);
        SQLiteDatabase db = getWritableDatabase();
        db.update("DatPhong", values, "maDatPhong = ?", new String[]{String.valueOf(maDatPhong)});
        baoThayDoi();
        return tienHoan;
    }

    // QD03: đơn sang Đang ở (kèm thông tin khai báo) và phòng sang Có khách.
    // Hai bảng cùng đổi nên dùng transaction: endTransaction chỉ lưu thật khi đã gọi setTransactionSuccessful,
    // một lệnh lỗi thì cả hai thay đổi bị hủy.
    public void nhanPhong(int maDatPhong, String giayTo, int soKhachThucTe) throws LoiNghiepVu {
        DatPhong don = layDatPhong(maDatPhong);
        if (don == null) {
            throw new LoiNghiepVu("Không tìm thấy đơn");
        }
        Phong phong = layPhong(don.getMaPhong());

        String loi = don.kiemTraNhanPhong(phong, soKhachThucTe, giayTo);
        if (loi != null) {
            throw new LoiNghiepVu(loi);
        }

        String thongTinKhaiBao = "CCCD/Hộ chiếu: " + giayTo.trim() + ", số khách thực tế: " + soKhachThucTe;

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues giaTriDon = new ContentValues();
            giaTriDon.put("trangThai", DatPhong.DANG_O);
            giaTriDon.put("thongTinKhaiBao", thongTinKhaiBao);
            db.update("DatPhong", giaTriDon, "maDatPhong = ?", new String[]{String.valueOf(maDatPhong)});

            capNhatTrangThaiPhong(db, phong.getMaPhong(), Phong.CO_KHACH);

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        baoThayDoi();
    }

    public ArrayList<DichVu> layDanhSachDichVu() {
        ArrayList<DichVu> danhSach = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM DichVu ORDER BY maDichVu", null);
        while (cursor.moveToNext()) {
            danhSach.add(docDichVu(cursor));
        }
        cursor.close();
        return danhSach;
    }

    public DichVu layDichVu(int maDichVu) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM DichVu WHERE maDichVu = ?", new String[]{String.valueOf(maDichVu)});
        DichVu dichVu = null;
        if (cursor.moveToFirst()) {
            dichVu = docDichVu(cursor);
        }
        cursor.close();
        return dichVu;
    }

    // QD04: chỉ ghi cho đơn Đang ở; đơn giá chép từ bảng DichVu, nhân viên không sửa được giá.
    public void ghiNhanDichVu(int maDatPhong, int maDichVu, int soLuong) throws LoiNghiepVu {
        if (soLuong <= 0) {
            throw new LoiNghiepVu("Số lượng phải lớn hơn 0");
        }
        DatPhong don = layDatPhong(maDatPhong);
        if (don == null || !DatPhong.DANG_O.equals(don.getTrangThai())) {
            throw new LoiNghiepVu("Chỉ ghi dịch vụ cho đơn đang ở");
        }
        DichVu dichVu = layDichVu(maDichVu);
        if (dichVu == null) {
            throw new LoiNghiepVu("Không tìm thấy dịch vụ");
        }

        ContentValues values = new ContentValues();
        values.put("maDatPhong", maDatPhong);
        values.put("maDichVu", maDichVu);
        values.put("soLuong", soLuong);
        values.put("donGia", dichVu.getDonGia());
        values.put("thoiGian", DinhDang.thoiGianHienTai());
        SQLiteDatabase db = getWritableDatabase();
        db.insert("SuDungDichVu", null, values);
        baoThayDoi();
    }

    // QD04: xóa dòng ghi nhầm, chỉ khi đơn còn Đang ở (chưa lập hóa đơn).
    public void xoaDichVuDaGhi(int maSuDung) throws LoiNghiepVu {
        SQLiteDatabase db = getWritableDatabase();
        Cursor cursor = db.rawQuery("SELECT maDatPhong FROM SuDungDichVu WHERE maSuDung = ?",
                new String[]{String.valueOf(maSuDung)});
        int maDatPhong = 0;
        if (cursor.moveToFirst()) {
            maDatPhong = cursor.getInt(0);
        }
        cursor.close();
        if (maDatPhong == 0) {
            throw new LoiNghiepVu("Dòng dịch vụ này không còn");
        }
        DatPhong don = layDatPhong(maDatPhong);
        if (!DatPhong.DANG_O.equals(don.getTrangThai())) {
            throw new LoiNghiepVu("Đơn đã trả phòng, không xóa được dịch vụ");
        }
        db.delete("SuDungDichVu", "maSuDung = ?", new String[]{String.valueOf(maSuDung)});
        baoThayDoi();
    }

    public ArrayList<SuDungDichVu> layDichVuCuaDon(int maDatPhong) {
        ArrayList<SuDungDichVu> danhSach = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM SuDungDichVu WHERE maDatPhong = ? ORDER BY maSuDung",
                new String[]{String.valueOf(maDatPhong)});
        while (cursor.moveToNext()) {
            danhSach.add(docSuDungDichVu(cursor));
        }
        cursor.close();
        return danhSach;
    }

    public long tinhTienDichVu(int maDatPhong) {
        long tong = 0;
        ArrayList<SuDungDichVu> danhSach = layDichVuCuaDon(maDatPhong);
        for (SuDungDichVu suDung : danhSach) {
            tong = tong + suDung.thanhTien();
        }
        return tong;
    }

    // Tính hóa đơn chưa lưu để hiện trên M08. thanhToan dùng lại hàm này,
    // nên số hiện trên màn hình và số được lưu luôn giống nhau.
    public HoaDon tinhHoaDon(int maDatPhong, long phiDenBu) throws LoiNghiepVu {
        if (phiDenBu < 0) {
            throw new LoiNghiepVu("Phí đền bù không được âm");
        }
        DatPhong don = layDatPhong(maDatPhong);
        if (don == null) {
            throw new LoiNghiepVu("Không tìm thấy đơn");
        }
        Phong phong = layPhong(don.getMaPhong());

        HoaDon hoaDon = new HoaDon();
        hoaDon.setMaDatPhong(maDatPhong);
        hoaDon.setTienPhong(don.tinhTienPhong(phong.getGiaMotDem()));
        hoaDon.setTienDichVu(tinhTienDichVu(maDatPhong));
        hoaDon.setPhiDenBu(phiDenBu);
        hoaDon.setTienCoc(don.getTienCoc());
        hoaDon.setTongTien(hoaDon.tinhTongTien());
        return hoaDon;
    }

    // QD05, QD06: lưu hóa đơn, đơn sang Đã trả, phòng sang Chờ dọn.
    // Ba bảng cùng đổi nên dùng một transaction: một việc lỗi thì cả ba bị hủy.
    // Mỗi đơn chỉ có một hóa đơn (maDatPhong trong HoaDon là UNIQUE).
    public HoaDon thanhToan(int maDatPhong, long phiDenBu, String phuongThuc) throws LoiNghiepVu {
        DatPhong don = layDatPhong(maDatPhong);
        if (don == null || !DatPhong.DANG_O.equals(don.getTrangThai())) {
            throw new LoiNghiepVu("Chỉ thanh toán cho đơn đang ở");
        }
        if (layHoaDon(maDatPhong) != null) {
            throw new LoiNghiepVu("Đơn này đã có hóa đơn");
        }
        if (!HoaDon.TIEN_MAT.equals(phuongThuc) && !HoaDon.CHUYEN_KHOAN.equals(phuongThuc)) {
            throw new LoiNghiepVu("Vui lòng chọn cách trả: Tiền mặt hoặc Chuyển khoản");
        }

        HoaDon hoaDon = tinhHoaDon(maDatPhong, phiDenBu);
        hoaDon.setPhuongThuc(phuongThuc);
        hoaDon.setNgayLap(DinhDang.thoiGianHienTai());

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues giaTriHoaDon = new ContentValues();
            giaTriHoaDon.put("maDatPhong", maDatPhong);
            giaTriHoaDon.put("tienPhong", hoaDon.getTienPhong());
            giaTriHoaDon.put("tienDichVu", hoaDon.getTienDichVu());
            giaTriHoaDon.put("phiDenBu", hoaDon.getPhiDenBu());
            giaTriHoaDon.put("tienCoc", hoaDon.getTienCoc());
            giaTriHoaDon.put("tongTien", hoaDon.getTongTien());
            giaTriHoaDon.put("phuongThuc", hoaDon.getPhuongThuc());
            giaTriHoaDon.put("ngayLap", hoaDon.getNgayLap());
            long maHoaDon = db.insertOrThrow("HoaDon", null, giaTriHoaDon);
            hoaDon.setMaHoaDon((int) maHoaDon);

            capNhatTrangThaiDon(db, maDatPhong, DatPhong.DA_TRA);

            capNhatTrangThaiPhong(db, don.getMaPhong(), Phong.CHO_DON);

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        baoThayDoi();
        return hoaDon;
    }

    public HoaDon layHoaDon(int maDatPhong) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM HoaDon WHERE maDatPhong = ?",
                new String[]{String.valueOf(maDatPhong)});
        HoaDon hoaDon = null;
        if (cursor.moveToFirst()) {
            hoaDon = docHoaDon(cursor);
        }
        cursor.close();
        return hoaDon;
    }

    public DanhGia layDanhGiaCuaDon(int maDatPhong) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM DanhGia WHERE maDatPhong = ?",
                new String[]{String.valueOf(maDatPhong)});
        DanhGia danhGia = null;
        if (cursor.moveToFirst()) {
            danhGia = docDanhGia(cursor);
        }
        cursor.close();
        return danhGia;
    }

    // QD07: chỉ đánh giá đơn Đã trả của chính khách đó, mỗi đơn một lần.
    public void danhGia(int maDatPhong, int maKhach, int soSao, String nhanXet) throws LoiNghiepVu {
        String loi = DanhGia.kiemTra(soSao, nhanXet);
        if (loi != null) {
            throw new LoiNghiepVu(loi);
        }
        DatPhong don = layDatPhong(maDatPhong);
        if (don == null || don.getMaKhach() != maKhach) {
            throw new LoiNghiepVu("Đây không phải đơn của bạn");
        }
        if (!DatPhong.DA_TRA.equals(don.getTrangThai())) {
            throw new LoiNghiepVu("Chỉ đánh giá được đơn đã trả phòng");
        }
        if (layDanhGiaCuaDon(maDatPhong) != null) {
            throw new LoiNghiepVu("Đơn này đã được đánh giá");
        }

        ContentValues values = new ContentValues();
        values.put("maDatPhong", maDatPhong);
        values.put("soSao", soSao);
        values.put("nhanXet", nhanXet);
        values.put("ngayDanhGia", LocalDate.now().toString());
        SQLiteDatabase db = getWritableDatabase();
        db.insert("DanhGia", null, values);
        baoThayDoi();
    }

    public int demSoDanhGia() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM DanhGia", null);
        cursor.moveToFirst();
        int soDanhGia = cursor.getInt(0);
        cursor.close();
        return soDanhGia;
    }

    // Chưa có đánh giá thì AVG trả về NULL, khi đó trả về 0.
    public double tinhDiemTrungBinh() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT AVG(soSao) FROM DanhGia", null);
        double diemTrungBinh = 0;
        if (cursor.moveToFirst() && !cursor.isNull(0)) {
            diemTrungBinh = cursor.getDouble(0);
        }
        cursor.close();
        return diemTrungBinh;
    }

    // ===== Dành cho quản lý: thống kê hóa đơn và xem đánh giá =====

    // Hóa đơn mới nhất lên đầu.
    public ArrayList<HoaDon> layTatCaHoaDon() {
        ArrayList<HoaDon> danhSach = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM HoaDon ORDER BY ngayLap DESC, maHoaDon DESC", null);
        while (cursor.moveToNext()) {
            danhSach.add(docHoaDon(cursor));
        }
        cursor.close();
        return danhSach;
    }

    // Doanh thu của một hóa đơn = tiền phòng + tiền dịch vụ + phí đền bù,
    // tức tiền cọc đã nhận trước cộng số tiền thu lúc trả phòng.
    public long tinhTongDoanhThu() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT SUM(tienPhong + tienDichVu + phiDenBu) FROM HoaDon", null);
        long tong = 0;
        if (cursor.moveToFirst() && !cursor.isNull(0)) {
            tong = cursor.getLong(0);
        }
        cursor.close();
        return tong;
    }

    // ngay dạng yyyy-MM-dd. Cột ngayLap dạng "yyyy-MM-dd HH:mm" nên lấy 10 ký tự đầu để so ngày.
    public long tinhDoanhThuNgay(String ngay) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT SUM(tienPhong + tienDichVu + phiDenBu) FROM HoaDon "
                + "WHERE substr(ngayLap, 1, 10) = ?", new String[]{ngay});
        long tong = 0;
        if (cursor.moveToFirst() && !cursor.isNull(0)) {
            tong = cursor.getLong(0);
        }
        cursor.close();
        return tong;
    }

    // Đánh giá mới nhất lên đầu.
    public ArrayList<DanhGia> layTatCaDanhGia() {
        ArrayList<DanhGia> danhSach = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM DanhGia ORDER BY maDanhGia DESC", null);
        while (cursor.moveToNext()) {
            danhSach.add(docDanhGia(cursor));
        }
        cursor.close();
        return danhSach;
    }

    public int demDanhGiaTheoSao(int soSao) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM DanhGia WHERE soSao = ?",
                new String[]{String.valueOf(soSao)});
        cursor.moveToFirst();
        int soLuong = cursor.getInt(0);
        cursor.close();
        return soLuong;
    }
}
