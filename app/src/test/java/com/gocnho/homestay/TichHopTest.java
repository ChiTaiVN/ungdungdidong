package com.gocnho.homestay;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.gocnho.homestay.utils.PayOSHelper;
import com.gocnho.homestay.utils.TroLyRAG;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;

public class TichHopTest {

    @Test
    public void chuoiCanKyPayOS_dungThuTuChuCai() {
        String chuoi = PayOSHelper.taoChuoiCanKy(2000, "https://a.vn/huy", "COC12", 1765432100L, "https://a.vn/ok");
        assertEquals("amount=2000&cancelUrl=https://a.vn/huy&description=COC12&orderCode=1765432100"
                + "&returnUrl=https://a.vn/ok", chuoi);
    }

    /** Giá trị mong đợi là mẫu chuẩn của HMAC-SHA256 (RFC 4231 / Wikipedia). */
    @Test
    public void kyHmacSha256_dungMauChuan() throws Exception {
        assertEquals("f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8",
                PayOSHelper.kyHmacSha256("The quick brown fox jumps over the lazy dog", "key"));
    }

    /** Giá trị mong đợi được tính bằng thư viện hmac của Python với cùng chuỗi và khóa. */
    @Test
    public void kyHmacSha256_chuoiThanhToanCoc() throws Exception {
        String chuoi = PayOSHelper.taoChuoiCanKy(2000, PayOSHelper.URL_HUY, "COC12", 1765432100L,
                PayOSHelper.URL_THANH_CONG);
        String chuKy = PayOSHelper.kyHmacSha256(chuoi, "khoa-kiem-thu-123");
        assertEquals("96ae710e1585816f59ecd059d28d29ad305110ceaa1a0cc0dc9332e887c33d90", chuKy);
        assertEquals(64, chuKy.length());
    }

    @Test
    public void chuanHoa_boDauVaChuHoa() {
        assertEquals("huy phong dat coc 30", TroLyRAG.chuanHoa("Hủy PHÒNG, Đặt cọc 30%!"));
        assertEquals("huy phong", TroLyRAG.chuanHoa("HUỶ   phòng?"));
    }

    @Test
    public void tachTuKhoa_coCapHaiTieng_boTuThuongGap() {
        ArrayList<String> tuKhoa = TroLyRAG.tachTuKhoa("Tiền cọc là bao nhiêu?");
        assertTrue(tuKhoa.contains("tien"));
        assertTrue(tuKhoa.contains("coc"));
        assertTrue(tuKhoa.contains("tien coc"));
        assertTrue(!tuKhoa.contains("bao"));
    }

    @Test
    public void timDoan_dungChuDe() {
        String taiLieu = "Hủy đặt phòng\nHủy trước 24 giờ thì hoàn 100% tiền cọc.\n\n"
                + "Dịch vụ\nCó thuê xe máy, giặt ủi.\n\n"
                + "Nhận phòng\nMang căn cước công dân khi nhận phòng.";
        TroLyRAG troLy = new TroLyRAG(taiLieu);
        assertEquals(3, troLy.soDoan());

        ArrayList<String> ketQua = troLy.timDoanLienQuan("hủy phòng có được hoàn cọc không");
        assertTrue(ketQua.get(0).startsWith("Hủy đặt phòng"));

        ketQua = troLy.timDoanLienQuan("cho thuê xe máy không?");
        assertEquals(1, ketQua.size());
        assertTrue(ketQua.get(0).startsWith("Dịch vụ"));

        ketQua = troLy.timDoanLienQuan("thời tiết hôm nay");
        assertEquals(0, ketQua.size());
    }

    /** Dùng đúng file tài liệu thật trong assets để chắc chắn các câu hỏi hay gặp tìm ra đúng đoạn. */
    @Test
    public void timDoan_trenTaiLieuThat() throws Exception {
        File file = new File("src/main/assets/kien_thuc_homestay.txt");
        if (!file.exists()) {
            file = new File("app/src/main/assets/kien_thuc_homestay.txt");
        }
        String taiLieu = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        TroLyRAG troLy = new TroLyRAG(taiLieu);

        assertTrue(troLy.timDoanLienQuan("Hủy phòng có được hoàn tiền cọc không?").get(0)
                .startsWith("Hủy đặt phòng"));
        assertTrue(troLy.timDoanLienQuan("Mấy giờ được nhận phòng, cần mang giấy tờ gì?").get(0)
                .startsWith("Nhận phòng"));
        assertTrue(troLy.timDoanLienQuan("trả phòng thì tính tiền thế nào").get(0)
                .startsWith("Trả phòng và thanh toán"));
        assertTrue(troLy.timDoanLienQuan("Quét mã QR payOS như thế nào").get(0)
                .startsWith("Thanh toán qua payOS"));
        assertTrue(troLy.timDoanLienQuan("Có cho thuê xe máy không").get(0)
                .startsWith("Dịch vụ thêm"));
        assertTrue(troLy.timDoanLienQuan("đánh giá mấy sao").get(0)
                .startsWith("Đánh giá sau khi ở"));
        assertTrue(troLy.timDoanLienQuan("Hủy phòng có được hoàn tiền cọc không?").size() <= TroLyRAG.SO_DOAN_LAY);
    }

    @Test
    public void tinNhanGuiAI_coDuBaPhan() {
        TroLyRAG troLy = new TroLyRAG("Dịch vụ\nCó thuê xe máy.");
        String tinNhan = troLy.taoTinNhanCoNguCanh("thuê xe máy giá bao nhiêu", "Thuê xe máy: 150.000 đ");
        assertTrue(tinNhan.contains("Có thuê xe máy."));
        assertTrue(tinNhan.contains("Thuê xe máy: 150.000 đ"));
        assertTrue(tinNhan.endsWith("CÂU HỎI CỦA KHÁCH: thuê xe máy giá bao nhiêu"));
    }
}
