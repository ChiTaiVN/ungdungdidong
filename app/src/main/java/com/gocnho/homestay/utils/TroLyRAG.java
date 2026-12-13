package com.gocnho.homestay.utils;

import java.text.Normalizer;
import java.util.ArrayList;

public class TroLyRAG {

    public static final int SO_DOAN_LAY = 3;

    // Các từ xuất hiện trong hầu hết câu hỏi nên không giúp phân biệt đoạn nào liên quan hơn.
    private static final String[] TU_BO_QUA = {"la", "co", "khong", "toi", "minh", "ban", "em", "anh", "chi",
            "cho", "cua", "va", "thi", "duoc", "nhu", "nao", "gi", "the", "may", "bao", "nhieu", "o", "a", "nhe",
            "voi", "neu", "khi", "hay", "hoac", "can", "muon", "phai", "lam", "sao", "vay", "ah", "hoi"};

    private ArrayList<String> danhSachDoan = new ArrayList<>();
    private ArrayList<String> danhSachDoanChuanHoa = new ArrayList<>();
    private ArrayList<String> danhSachTieuDeChuanHoa = new ArrayList<>();

    // Tài liệu kiến thức (assets/kien_thuc_homestay.txt) được chia thành từng đoạn, mỗi đoạn cách nhau một dòng trống
    // và nói về một chủ đề, dòng đầu của đoạn là tiêu đề. Đoạn và tiêu đề được chuẩn hóa sẵn một lần.
    public TroLyRAG(String noiDungTaiLieu) {
        String[] cacDoan = noiDungTaiLieu.replace("\r", "").split("\n\\s*\n");
        for (String doan : cacDoan) {
            String doanGon = doan.trim();
            if (!doanGon.isEmpty()) {
                danhSachDoan.add(doanGon);
                danhSachDoanChuanHoa.add(" " + chuanHoa(doanGon) + " ");
                String tieuDe = doanGon.split("\n")[0];
                danhSachTieuDeChuanHoa.add(" " + chuanHoa(tieuDe) + " ");
            }
        }
    }

    public int soDoan() {
        return danhSachDoan.size();
    }

    // Đưa chữ về dạng không dấu, chữ thường, chỉ còn chữ và số cách nhau một dấu cách,
    // để "Hủy phòng", "huy phong", "HUỶ PHÒNG" đều so khớp được với nhau.
    public static String chuanHoa(String chu) {
        String ketQua = chu.toLowerCase();
        ketQua = ketQua.replace("đ", "d");
        ketQua = Normalizer.normalize(ketQua, Normalizer.Form.NFD);
        ketQua = ketQua.replaceAll("\\p{M}", "");
        ketQua = ketQua.replaceAll("[^a-z0-9]+", " ");
        return ketQua.trim();
    }

    // Tách câu hỏi thành các từ khóa: các tiếng (bỏ từ trong TU_BO_QUA) và các cặp hai tiếng liền nhau
    // (bỏ cặp mà cả hai tiếng đều thuộc TU_BO_QUA, ví dụ "bao nhieu").
    // Tiếng Việt nhiều từ ghép hai tiếng (tiền cọc, trả phòng) nên cặp hai tiếng giúp tìm đúng hơn.
    public static ArrayList<String> tachTuKhoa(String cauHoi) {
        ArrayList<String> tuKhoa = new ArrayList<>();
        String chuanHoa = chuanHoa(cauHoi);
        if (chuanHoa.isEmpty()) {
            return tuKhoa;
        }
        String[] cacTieng = chuanHoa.split(" ");
        for (int i = 0; i < cacTieng.length; i++) {
            String tieng = cacTieng[i];
            if (!laTuBoQua(tieng) && !tuKhoa.contains(tieng)) {
                tuKhoa.add(tieng);
            }
            if (i + 1 < cacTieng.length) {
                String capTieng = tieng + " " + cacTieng[i + 1];
                boolean haiTuBoQua = laTuBoQua(tieng) && laTuBoQua(cacTieng[i + 1]);
                if (!haiTuBoQua && !tuKhoa.contains(capTieng)) {
                    tuKhoa.add(capTieng);
                }
            }
        }
        return tuKhoa;
    }

    private static boolean laTuBoQua(String tieng) {
        for (String tu : TU_BO_QUA) {
            if (tu.equals(tieng)) {
                return true;
            }
        }
        return false;
    }

    // Chấm điểm mọi đoạn theo cách TF-IDF rút gọn. Từ khóa càng ít đoạn chứa thì càng quan trọng:
    // trọng số = tổng số đoạn / số đoạn chứa từ đó (ví dụ "phong" có ở gần hết các đoạn nên gần như không giúp phân biệt,
    // còn "payos" chỉ có ở vài đoạn nên được điểm cao). Cặp hai tiếng nhân đôi trọng số.
    // Từ khóa nằm trong tiêu đề đoạn được cộng thêm một lần nữa.
    // Thêm dấu cách hai đầu khi so để "phong" không khớp nhầm vào giữa một từ khác.
    public double[] chamDiem(ArrayList<String> tuKhoa) {
        double[] diem = new double[danhSachDoan.size()];
        for (String tu : tuKhoa) {
            String tuCoDauCach = " " + tu + " ";
            int soDoanChua = 0;
            for (String doan : danhSachDoanChuanHoa) {
                if (doan.contains(tuCoDauCach)) {
                    soDoanChua++;
                }
            }
            if (soDoanChua == 0) {
                continue;
            }

            double trongSo = (double) danhSachDoan.size() / soDoanChua;
            if (tu.contains(" ")) {
                trongSo = trongSo * 2;
            }
            for (int i = 0; i < danhSachDoan.size(); i++) {
                if (danhSachDoanChuanHoa.get(i).contains(tuCoDauCach)) {
                    diem[i] = diem[i] + trongSo;
                    if (danhSachTieuDeChuanHoa.get(i).contains(tuCoDauCach)) {
                        diem[i] = diem[i] + trongSo;
                    }
                }
            }
        }
        return diem;
    }

    // Bước "Retrieval" của RAG: chọn tối đa SO_DOAN_LAY đoạn điểm cao nhất (điểm phải lớn hơn 0).
    // Chỉ các đoạn này được gửi cho Gemini, nên AI trả lời theo đúng quy định của homestay thay vì tự đoán.
    public ArrayList<String> timDoanLienQuan(String cauHoi) {
        double[] diem = chamDiem(tachTuKhoa(cauHoi));

        ArrayList<String> ketQua = new ArrayList<>();
        for (int lan = 0; lan < SO_DOAN_LAY; lan++) {
            int viTriTotNhat = -1;
            for (int i = 0; i < diem.length; i++) {
                if (diem[i] > 0) {
                    if (viTriTotNhat == -1 || diem[i] > diem[viTriTotNhat]) {
                        viTriTotNhat = i;
                    }
                }
            }
            if (viTriTotNhat == -1) {
                break;
            }
            ketQua.add(danhSachDoan.get(viTriTotNhat));
            diem[viTriTotNhat] = 0;
        }
        return ketQua;
    }

    // Ghép phần tin nhắn gửi cho Gemini: các đoạn tài liệu tìm được, dữ liệu phòng lấy thật từ CSDL, rồi câu hỏi.
    public String taoTinNhanCoNguCanh(String cauHoi, String duLieuHienTai) {
        ArrayList<String> cacDoan = timDoanLienQuan(cauHoi);
        StringBuilder tinNhan = new StringBuilder();
        tinNhan.append("THÔNG TIN THAM KHẢO TỪ TÀI LIỆU CỦA HOMESTAY:\n");
        if (cacDoan.isEmpty()) {
            tinNhan.append("(Không tìm thấy đoạn tài liệu nào liên quan)\n");
        }
        for (String doan : cacDoan) {
            tinNhan.append("---\n").append(doan).append("\n");
        }
        tinNhan.append("\nDỮ LIỆU HIỆN TẠI CỦA HOMESTAY:\n");
        tinNhan.append(duLieuHienTai).append("\n");
        tinNhan.append("\nCÂU HỎI CỦA KHÁCH: ").append(cauHoi);
        return tinNhan.toString();
    }
}
