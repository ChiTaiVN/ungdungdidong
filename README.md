# App Android Homestay Góc nhỏ

Ứng dụng Android quản lý đặt phòng cho Homestay Góc nhỏ: 6 phòng, tối đa 15 khách, nhận phòng từ 14:00, trả phòng trước 12:00. Đồ án môn Phát triển ứng dụng trên thiết bị di động, Khoa Công nghệ Thông tin, Trường Đại học Sư phạm TP. Hồ Chí Minh.

App có ba vai trò: **Khách hàng** đặt phòng, **Nhân viên** vận hành (xác nhận đơn, nhận phòng, dịch vụ, trả phòng), **Quản lý** xem thống kê doanh thu và đánh giá của khách.

App làm việc trên SQLite trong điện thoại và đồng bộ toàn bộ dữ liệu với MySQL trên máy chủ XAMPP (thư mục `MayChu_XAMPP`). Nhờ vậy đăng nhập trên máy khác, hoặc gỡ app cài lại, vẫn thấy tài khoản, đơn, hóa đơn và đánh giá cũ. Không bật máy chủ thì app vẫn chạy bằng dữ liệu trên máy. Thanh toán qua payOS và trợ lý ảo cần Internet và khóa API.

## Công nghệ

- Android Studio, Java 17, giao diện XML. Mỗi màn hình là một Activity và một file layout.
- SQLite qua `SQLiteOpenHelper` (file `DatabaseHelper.java`).
- Thư viện: chỉ `androidx.appcompat`. Biểu đồ doanh thu tự vẽ bằng `Canvas`, không dùng thư viện ngoài.
- Gọi API (payOS, Gemini, máy chủ đồng bộ): `HttpURLConnection` và `org.json` có sẵn trong Android.
- Máy chủ đồng bộ: XAMPP (Apache, PHP 8, MySQL/MariaDB), PHP dùng `mysqli` và prepared statement.
- Kiểm thử: JUnit 4, AndroidX Test.
- Cấu hình: Android Gradle Plugin 8.7.3, Gradle 8.14.3, `minSdk 26` (Android 8.0), `compileSdk` và `targetSdk 34`.

## Chức năng

| Mã       | Chức năng                                                                              | Vai trò          | Màn hình |
| -------- | -------------------------------------------------------------------------------------- | ---------------- | -------- |
| Nền tảng | Đăng nhập, đăng ký khách hàng, phân quyền, đăng xuất                                   | Tất cả           | M01, M02 |
| UC01     | Đặt phòng: tìm phòng trống, tiền phòng, tiền cọc 30%, nhân viên xác nhận hoặc từ chối  | Khách, Nhân viên | M03, M05 |
| UC02     | Hủy đặt phòng, tự tính tiền hoàn theo mốc 24 giờ                                       | Khách            | M04      |
| UC03     | Nhận phòng                                                                             | Nhân viên        | M05      |
| UC04     | Ghi nhận dịch vụ, xóa dòng ghi nhầm                                                    | Nhân viên        | M07      |
| UC05     | Trả phòng và thanh toán, lập hóa đơn                                                   | Nhân viên        | M07, M08 |
| UC06     | Đánh giá 1 đến 5 sao kèm nhận xét                                                      | Khách            | M04      |
| UC07     | Thống kê doanh thu: tổng doanh thu, biểu đồ 7 ngày gần nhất, danh sách hóa đơn         | Quản lý          | M11      |
| UC08     | Xem đánh giá: điểm trung bình, số lượt theo mức sao, toàn bộ nhận xét                  | Quản lý          | M12      |
| Tích hợp | Trả tiền cọc và tiền trả phòng bằng mã QR payOS                                        | Khách, Nhân viên | M09      |
| Tích hợp | Trợ lý ảo Gemini có RAG                                                                | Khách            | M10      |
| Tích hợp | Đồng bộ dữ liệu với MySQL (XAMPP): tải về khi đăng nhập và về Trang chủ, gửi lên sau mỗi lần ghi | Tất cả | M01, M02 |

12 màn hình:

| Mã  | Activity                 | Màn hình             | Vai trò          |
| --- | ------------------------ | -------------------- | ---------------- |
| M01 | `LoginActivity`          | Đăng nhập            | Tất cả           |
| M02 | `HomeActivity`           | Trang chủ            | Tất cả           |
| M03 | `BookRoomActivity`       | Tìm và đặt phòng     | Khách hàng       |
| M04 | `MyBookingsActivity`     | Đơn của tôi          | Khách hàng       |
| M05 | `ManageBookingsActivity` | Quản lý đơn          | Nhân viên        |
| M06 | `RoomMapActivity`        | Sơ đồ phòng          | Nhân viên        |
| M07 | `StayActivity`           | Phòng đang ở         | Nhân viên        |
| M08 | `InvoiceActivity`        | Hóa đơn              | Nhân viên        |
| M09 | `ThanhToanPayOSActivity` | Thanh toán payOS     | Khách, Nhân viên |
| M10 | `ChatbotActivity`        | Trợ lý ảo            | Khách hàng       |
| M11 | `ThongKeActivity`        | Thống kê doanh thu   | Quản lý          |
| M12 | `DanhGiaKhachActivity`   | Đánh giá của khách   | Quản lý          |

Trang chủ chỉ hiện nhóm nút của đúng vai trò. Mỗi màn hình còn tự kiểm tra vai trò ở đầu `onCreate()`, sai vai trò thì báo và đóng lại.

## Cấu trúc mã nguồn

```
app/src/main/java/com/gocnho/homestay/
  activity/   12 màn hình (bảng ở trên)
  model/      7 lớp trùng tên 7 bảng: NguoiDung, Phong, DatPhong, DanhGia, DichVu, SuDungDichVu, HoaDon
              (thuộc tính = cột của bảng; hàm tính tiền, kiểm tra quy định; hằng trạng thái và vai trò)
  database/   DatabaseHelper: tạo 7 bảng, nạp dữ liệu mẫu, nâng phiên bản CSDL, các hàm đọc và ghi
  utils/      SessionManager (phiên đăng nhập, vai trò), DinhDang (tiền, ngày), LoiNghiepVu (lỗi vi phạm quy định),
              HttpHelper (gửi yêu cầu HTTP), PayOSHelper (gọi payOS), GeminiHelper (gọi Gemini),
              TroLyRAG (tìm đoạn tài liệu liên quan cho trợ lý ảo),
              DongBoHelper (gửi và tải dữ liệu với máy chủ XAMPP)
  view/       BieuDoCot: biểu đồ cột doanh thu tự vẽ bằng Canvas
app/src/main/assets/kien_thuc_homestay.txt   tài liệu kiến thức cho trợ lý ảo (14 đoạn)
app/src/main/res/layout/   giao diện XML
app/src/test/              kiểm thử quy định và phần tích hợp (chạy trên máy tính)
app/src/androidTest/       kiểm thử DatabaseHelper trên máy ảo
MayChu_XAMPP/homestay.sql          tạo CSDL homestay trên MySQL (7 bảng + bảng DongBo)
MayChu_XAMPP/homestay_api/         3 file PHP: ket_noi.php, tai_ve.php (GET), gui_len.php (POST)
```

Ba tầng: Activity nhận thao tác và hiển thị; các lớp model chứa công thức tính tiền và điều kiện của quy định; DatabaseHelper đọc và ghi SQLite. Activity không viết câu SQL. Vi phạm quy định thì DatabaseHelper ném `LoiNghiepVu` kèm câu tiếng Việt, màn hình hiện câu đó bằng Toast.

## Cơ sở dữ liệu

7 bảng: NguoiDung, Phong, DatPhong, DanhGia, DichVu, SuDungDichVu, HoaDon. Phiên bản CSDL hiện tại: **2**.

- Khóa chính tự tăng. Khóa ngoại: `DatPhong.maKhach`, `DatPhong.maPhong`, `DanhGia.maDatPhong`, `SuDungDichVu.maDatPhong`, `SuDungDichVu.maDichVu`, `HoaDon.maDatPhong`. Khóa ngoại được bật bằng `setForeignKeyConstraintsEnabled(true)`.
- UNIQUE: `NguoiDung.tenDangNhap`, `DanhGia.maDatPhong` (mỗi đơn một đánh giá), `HoaDon.maDatPhong` (mỗi đơn một hóa đơn).
- Vai trò (`NguoiDung.vaiTro`): `KHACH_HANG`, `NHAN_VIEN`, `QUAN_LY`.
- Trạng thái đơn: `CHO_XAC_NHAN`, `DA_XAC_NHAN`, `DANG_O`, `DA_TRA`, `DA_HUY`. Trạng thái phòng: `SAN_SANG`, `CO_KHACH`, `CHO_DON`.
- Tiền lưu kiểu INTEGER (Java `long`). Ngày lưu chuỗi `yyyy-MM-dd`, giờ lập hóa đơn `yyyy-MM-dd HH:mm`.
- Nhận phòng và thanh toán ghi nhiều bảng trong một giao tác: lỗi giữa chừng thì không bảng nào bị đổi.
- Phiên bản 1 lên 2: `onUpgrade()` chỉ thêm tài khoản `quanly`, không xóa bảng, nên máy đã cài bản cũ vẫn giữ đơn và hóa đơn.

Doanh thu của một hóa đơn (dùng ở M11) = tiền phòng + tiền dịch vụ + phí đền bù, tức tiền cọc đã nhận cộng số tiền thu khi trả phòng. Tiền cọc giữ lại của đơn bị hủy không tính vào doanh thu.

## Tài khoản và dữ liệu mẫu

| Tên đăng nhập | Mật khẩu | Vai trò    |
| ------------- | -------- | ---------- |
| khach01       | 123456   | Khách hàng |
| khach02       | 123456   | Khách hàng |
| nhanvien      | 123456   | Nhân viên  |
| quanly        | 123456   | Quản lý    |

Phòng: P101 đến P103 Tiêu chuẩn (2 khách, 350.000 đ/đêm), P201 và P202 Gia đình (3 khách, 550.000 đ/đêm), P301 VIP (3 khách, 750.000 đ/đêm). Dịch vụ: Thuê xe máy 150.000 đ, Giặt ủi 50.000 đ, Bữa sáng 40.000 đ, Nước uống 15.000 đ.

## Cách chạy

1. Cài Android Studio bản Ladybug (2024.2) trở lên. Chọn **File > Open**, chọn thư mục `HomestayGocNho`, bấm **Trust Project**.
2. Muốn dùng đồng bộ thì cài và bật máy chủ trước (mục **Máy chủ đồng bộ** bên dưới); không bật thì app vẫn chạy.
3. Chờ Gradle Sync (lần đầu cần mạng). Nếu báo thiếu Android SDK Platform 34, bấm dòng gợi ý để cài.
4. Tạo máy ảo trong Device Manager (Android 8.0 trở lên) hoặc cắm điện thoại Android, rồi bấm **Run**.
5. Xuất file cài đặt: **Build > Generate App Bundles or APKs > Generate APKs** (bản cũ: **Build > Build Bundle(s) / APK(s) > Build APK(s)**), hoặc gõ `.\gradlew assembleDebug` trong Terminal. File ở `app/build/outputs/apk/debug/app-debug.apk`.

Đưa dữ liệu về ban đầu: Import lại `homestay.sql` trên phpMyAdmin (xóa dữ liệu máy chủ), rồi gỡ app và cài lại (hoặc **Wipe Data** máy ảo trong Device Manager). Chỉ gỡ app mà không xóa máy chủ thì lần đăng nhập sau dữ liệu cũ sẽ được tải về lại. Xem dữ liệu trong bảng khi app đang chạy: **View > Tool Windows > App Inspection**, thẻ **Database Inspector**.

## Tích hợp thêm: payOS và trợ lý ảo Gemini

### Cài khóa API (mỗi máy làm một lần)

1. Mở file `local.properties` ở thư mục gốc dự án (Android Studio tự tạo, có sẵn dòng `sdk.dir`).
2. Chép các dòng dưới đây vào cuối file, thay phần sau dấu `=` bằng khóa thật:

```
PAYOS_CLIENT_ID=dan-client-id-vao-day
PAYOS_API_KEY=dan-api-key-vao-day
PAYOS_CHECKSUM_KEY=dan-checksum-key-vao-day
PAYOS_SO_TIEN_DEMO=2000
GEMINI_API_KEY=dan-gemini-api-key-vao-day
GEMINI_MODEL=gemini-3.8-flash
```

   - payOS: vào my.payos.vn, tạo kênh thanh toán, lấy Client ID, API Key, Checksum Key. Ô Webhook URL để trống: app tự hỏi trạng thái, không dùng webhook.
   - Gemini: vào Google AI Studio, chọn **Get API key**. `GEMINI_MODEL` là tên model trong AI Studio; nếu báo lỗi 404 thì chép tên model Flash mới nhất.
   - Không đặt khóa trong dấu ngoặc kép.
3. Chọn **File > Sync Project with Gradle Files**, rồi Run lại app. Mỗi lần sửa `local.properties` đều phải Sync và chạy lại.

`local.properties` đã có trong `.gitignore`: không đẩy lên GitHub, không gửi file này hay khóa cho ai. `PAYOS_SO_TIEN_DEMO` khác 0 thì mỗi lần quét QR chỉ chuyển đúng số tiền đó thay cho số tiền thật, để demo không tốn tiền; đặt `0` để thu đúng số tiền thật. Ghi số liền (viết `2000`, không viết `2.000`). Chưa cài khóa thì M09 và M10 báo chưa cấu hình, các chức năng khác vẫn chạy bình thường.

### Thanh toán tự động payOS (tiền cọc trong UC01, tiền trả phòng trong UC05)

| Nơi bấm                                                                                    | Ai dùng                        | Khi payOS báo đã nhận tiền                                                |
| ------------------------------------------------------------------------------------------ | ------------------------------ | ------------------------------------------------------------------------- |
| M03 hộp thoại "Đặt phòng thành công" hoặc M04 đơn Chờ xác nhận, nút **Trả cọc qua payOS**  | Khách                          | Gọi `xacNhanDon`: đơn tự sang Đã xác nhận                                 |
| M08, nút **Thu qua payOS (khách quét mã QR)**                                              | Nhân viên mở mã cho khách quét | Gọi `thanhToan(..., CHUYEN_KHOAN)`: lưu hóa đơn, đơn Đã trả, phòng Chờ dọn |

App ký yêu cầu bằng HMAC-SHA256 với Checksum Key, tạo link thanh toán, mở trang QR của payOS trong WebView, rồi cứ 3 giây hỏi payOS trạng thái. Thấy `PAID` thì ghi vào CSDL bằng đúng các hàm nghiệp vụ đã có. Thoát màn hình thì app hỏi lần cuối: đã trả thì vẫn ghi, chưa trả thì hủy link. Link hết hạn sau 15 phút. Tiền mặt, chuyển khoản thường và nhân viên xác nhận tay vẫn dùng được như cũ.

### Trợ lý ảo có RAG (nút Hỏi trợ lý ảo, vai trò khách)

1. **Tài liệu:** `assets/kien_thuc_homestay.txt`, 14 đoạn viết lại từ quy định QD01 đến QD07 và cách dùng app.
2. **Tìm (Retrieval):** `TroLyRAG` bỏ dấu câu hỏi, tách từ khóa (từng tiếng và cặp hai tiếng), chấm điểm từng đoạn theo TF-IDF rút gọn, lấy 3 đoạn điểm cao nhất.
3. **Dữ liệu thật:** đọc từ SQLite lúc hỏi: danh sách phòng và giá, giá dịch vụ, phòng trống 7 đêm tới, điểm đánh giá trung bình.
4. **Sinh câu trả lời (Generation):** gửi Gemini chỉ dẫn hệ thống (chỉ trả lời theo thông tin gửi kèm, không bịa giá), 6 câu hội thoại gần nhất và câu hỏi kèm ngữ cảnh.

Gói miễn phí của Gemini giới hạn số câu mỗi phút: lỗi 429 thì đợi khoảng 1 phút rồi hỏi lại.

## Vai trò quản lý

- **M11 Thống kê doanh thu:** tổng doanh thu và số hóa đơn; biểu đồ cột doanh thu 7 ngày gần nhất (ngày cũ bên trái, hôm nay bên phải, giá trị ghi trên đầu cột dạng `690k`, `1,2tr`); danh sách hóa đơn mới nhất lên đầu, mỗi hóa đơn có phòng, khách, giờ lập, cách trả và các khoản tiền.
- **M12 Đánh giá của khách:** điểm trung bình, số lượt theo từng mức từ 5 sao xuống 1 sao, toàn bộ nhận xét kèm tên khách, phòng, ngày đánh giá.
- Quản lý chỉ xem, không sửa dữ liệu, và không vào được màn hình của khách hay nhân viên.

## Máy chủ đồng bộ (XAMPP + MySQL)

### Cài đặt

1. Mở XAMPP Control Panel, bấm **Start** cho **Apache** và **MySQL**.
2. Chép thư mục `MayChu_XAMPP/homestay_api` vào `C:\xampp\htdocs\`.
3. Mở `http://localhost/phpmyadmin`, thẻ **Import**, chọn `MayChu_XAMPP/homestay.sql`, bấm **Import**. Có CSDL `homestay` với 8 bảng.
4. Mở `http://localhost/homestay_api/tai_ve.php`: thấy `{"phienBan":0,"duLieu":{"NguoiDung":[],...}}` là máy chủ chạy đúng. MySQL có đặt mật khẩu root thì sửa `$MAT_KHAU` trong `ket_noi.php`.
5. Địa chỉ máy chủ trong app:
   - Máy ảo trên cùng máy tính: không cần làm gì, mặc định là `http://10.0.2.2/homestay_api` (10.0.2.2 là máy tính, nhìn từ máy ảo).
   - Điện thoại thật: điện thoại và máy tính cùng Wi-Fi. Lấy IPv4 của máy tính bằng `ipconfig`, thêm vào `local.properties` dòng `MAY_CHU_URL=http://192.168.1.5/homestay_api` (thay IP), Sync Gradle rồi cài lại app. Không vào được thì cho Apache qua Windows Firewall.
   - Tắt đồng bộ: ghi `MAY_CHU_URL=` (để trống); app chạy hoàn toàn trên SQLite.

### Cách hoạt động

- **Gửi lên:** 11 hàm ghi của `DatabaseHelper` (đăng ký, đặt phòng, xác nhận, từ chối, hủy, nhận phòng, ghi và xóa dịch vụ, thanh toán, đánh giá, dọn phòng xong) gọi `baoThayDoi()`. `DongBoHelper` xuất cả 7 bảng thành JSON và gửi lên `gui_len.php` ở luồng nền.
- **Tải về:** khi đăng nhập, đăng ký và mỗi lần về Trang chủ, app gọi `tai_ve.php`. Phiên bản máy chủ khác phiên bản trên máy thì `nhapDuLieu()` thay 7 bảng trong một giao tác, giữ nguyên mã khóa chính.
- **Chống ghi đè:** bảng `DongBo` giữ số phiên bản, tăng 1 sau mỗi lần gửi. App gửi kèm phiên bản nó đã tải; máy khác đã gửi trước thì máy chủ trả HTTP 409 và app báo "Máy khác vừa cập nhật dữ liệu...".
- **Mất kết nối:** app báo và vẫn dùng dữ liệu trên máy; thay đổi chưa gửi được sẽ gửi ở lần tải sau.
- **Lần đầu:** máy chủ trống thì app đưa dữ liệu mẫu trên máy lên làm bản đầu tiên.

## Kiểm thử

### Danh sách

| File | Nơi chạy | Số ca | Nội dung |
| ---- | -------- | ----- | -------- |
| `app/src/test/.../QuyDinhTest.java` | Máy tính (JVM), không cần máy ảo | 9 | Tiền phòng và cọc, kiểm tra ngày, chỉ hủy khi chưa nhận phòng, tiền hoàn theo mốc 24 giờ, điều kiện nhận phòng, thành tiền dịch vụ, tổng hóa đơn, đánh giá, định dạng tiền và ngày |
| `app/src/test/.../TichHopTest.java` | Máy tính (JVM), không cần mạng hay khóa | 8 | Chuỗi cần ký và chữ ký HMAC-SHA256 của payOS so với mẫu chuẩn, bỏ dấu, tách từ khóa, tìm đúng đoạn tài liệu (cả trên tài liệu thật), tin nhắn gửi Gemini đủ ba phần |
| `app/src/androidTest/.../KichBanDemoTest.java` | Máy ảo hoặc điện thoại đang kết nối | 12 | SQLite thật: dữ liệu mẫu và đăng nhập, đăng ký, trọn kịch bản demo, đặt trùng ngày, từ chối đơn, hủy, nhận phòng sai điều kiện, dịch vụ giữ giá cũ, thanh toán có đền bù, lỗi giữa giao tác thì không lưu gì, đánh giá, dữ liệu còn sau khi đóng mở lại |

Tổng 29 ca. `KichBanDemoTest` dùng file CSDL riêng và tắt đồng bộ, nên không đụng dữ liệu demo, không cần bật XAMPP.

### Cách 1: chạy trong Android Studio

1. **Hai file chạy trên máy tính:** trong cây thư mục, chuột phải `app/src/test/java` (thư mục có nhãn **test**), chọn **Run 'Tests in 'java''** (tên có thể khác theo phiên bản, ví dụ **Run 'All Tests'**). Hoặc chuột phải từng file, chọn **Run**.
2. **File chạy trên máy ảo:** bật máy ảo trước (Device Manager, bấm ▶), chọn máy ảo đó ở ô thiết bị trên thanh công cụ. Chuột phải `app/src/androidTest/java` (nhãn **androidTest**), chọn **Run 'All Tests'**, hoặc chuột phải `KichBanDemoTest.java`, chọn **Run**.
3. **Xem kết quả:** cửa sổ **Run** ở dưới hiện cây kiểm thử, dấu xanh là đạt, đỏ là lỗi; dòng trên cùng ghi dạng `Tests passed: 9 of 9 tests`. Bấm một ca lỗi để xem dòng `expected ... but was ...`.
4. **Lấy kết quả ra file:** trong cửa sổ Run, bấm biểu tượng **Export Test Results** (mũi tên ra khỏi hộp, ở thanh bên trái hoặc trong menu ⋮), chọn **HTML** hoặc **XML**, chọn nơi lưu. Mở file HTML bằng trình duyệt để chụp đưa vào báo cáo.

### Cách 2: chạy bằng Gradle trong Terminal (lấy báo cáo HTML đầy đủ)

Mở **View > Tool Windows > Terminal** ở thư mục gốc dự án (Windows dùng `.\gradlew`, macOS/Linux dùng `./gradlew`):

```
.\gradlew cleanTestDebugUnitTest testDebugUnitTest
.\gradlew connectedDebugAndroidTest
```

- Lệnh 1 chạy `QuyDinhTest` và `TichHopTest` (`cleanTestDebugUnitTest` bắt chạy lại, vì Gradle bỏ qua kiểm thử đã chạy nếu code không đổi).
- Lệnh 2 chạy `KichBanDemoTest`: cần đúng một máy ảo hoặc điện thoại đang kết nối (kiểm tra bằng `adb devices`). Gradle tự cài app và app kiểm thử rồi chạy.
- Cuối lệnh in `BUILD SUCCESSFUL` là tất cả đạt; có ca lỗi thì in `BUILD FAILED` kèm tên ca lỗi và đường dẫn báo cáo.

Kết quả nằm ở:

| Kiểm thử | Báo cáo HTML (mở `index.html` bằng trình duyệt) | File XML (từng ca, thời gian chạy) |
| -------- | ------------------------------------------------ | ---------------------------------- |
| QuyDinhTest, TichHopTest | `app/build/reports/tests/testDebugUnitTest/index.html` | `app/build/test-results/testDebugUnitTest/` |
| KichBanDemoTest | `app/build/reports/androidTests/connected/debug/index.html` | `app/build/outputs/androidTest-results/connected/debug/` |

Trang `index.html` cho số ca, số lỗi, tỉ lệ đạt và thời gian; bấm tên lớp để xem từng ca. Đây là hình nên chụp đưa vào báo cáo. Thư mục `build` không đẩy lên GitHub, nên muốn nộp kết quả thì chép hai thư mục báo cáo ra chỗ khác hoặc chụp màn hình.

### Kịch bản bằng tay

| Bước | Thao tác                                                                                   | Kết quả mong đợi                                   |
| ---- | ------------------------------------------------------------------------------------------ | -------------------------------------------------- |
| 1    | Đăng nhập lần lượt khach01, nhanvien, quanly                                               | Mỗi vai trò thấy nhóm nút khác nhau                |
| 2    | khach01 đặt P101, 2 đêm từ hôm nay; nhanvien bấm Xác nhận, chọn Đã nhận cọc                | Cọc 210.000 đ; đơn Đã xác nhận                     |
| 3    | nhanvien nhận phòng P101 (nhập CCCD), ghi Thuê xe máy và Giặt ủi                           | P101 Có khách; dịch vụ 200.000 đ                   |
| 4    | nhanvien trả phòng, đền bù 0, Tiền mặt, Đã thu tiền                                        | Tổng phải thu 690.000 đ, hiện hóa đơn              |
| 5    | Sơ đồ phòng: P101 Chờ dọn, bấm Dọn xong                                                    | P101 Sẵn sàng                                      |
| 6    | khach01 đánh giá 5 sao kèm nhận xét                                                        | Trang chủ: 5,0 / 5 sao                             |
| 7    | quanly mở Thống kê doanh thu, rồi Đánh giá của khách                                       | Doanh thu 900.000 đ, cột hôm nay 900k; thấy nhận xét |
| 8    | khach02 đặt phòng nhận sau 7 ngày, nhanvien xác nhận, khach02 hủy                          | Hoàn 100% tiền cọc                                 |
| 9    | Tắt app mở lại                                                                             | Dữ liệu vẫn còn                                    |
| 10   | Bật XAMPP; đăng ký khách mới, đặt một phòng; mở phpMyAdmin                                 | Bảng NguoiDung, DatPhong có dòng mới; `DongBo.phienBan` tăng |
| 11   | Gỡ app (hoặc Wipe Data), cài lại, đăng nhập khách vừa tạo                                  | Đăng nhập được, thấy đơn cũ                        |
| 12   | Tắt Apache rồi đăng nhập                                                                   | Báo không kết nối được máy chủ, vẫn vào bằng dữ liệu trên máy |

Chưa có kiểm thử tự động cho M11, M12 và phần đồng bộ máy chủ; các phần này được kiểm tra bằng bước 7, 10, 11, 12.

## Hạn chế

- Đồng bộ gửi và tải cả 7 bảng mỗi lần: hợp với dữ liệu nhỏ của một homestay. Hai máy ghi cùng lúc thì máy gửi sau bị từ chối và phải làm lại thao tác; chưa đồng bộ thời gian thực.
- API máy chủ chưa xác thực và chạy http, chỉ dùng trong mạng nội bộ để demo.
- Mật khẩu lưu dạng chữ thường; khóa API nằm trong file APK vì app gọi thẳng payOS và Gemini. Chỉ chia sẻ APK cho người cần chấm và đổi khóa sau khi dùng xong.
- Không nhận webhook từ payOS: nếu tắt hẳn app ngay sau khi chuyển tiền, nhân viên kiểm tra giao dịch trên my.payos.vn rồi xác nhận tay.
- Trợ lý ảo tìm tài liệu theo từ khóa nên có thể bỏ sót câu hỏi dùng từ đồng nghĩa.
