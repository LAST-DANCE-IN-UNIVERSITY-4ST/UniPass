# KHUNG TÀI LIỆU BÁO CÁO ĐỒ ÁN TỐT NGHIỆP — UNIPASS

> **Mẫu chuẩn theo bố cục mục lục đồ án tốt nghiệp:**
> Áp dụng khi tạo tài liệu báo cáo phân hệ (Module) hoặc chức năng cho UniPass. Tài liệu bám sát 100% mục lục chuẩn từ Chương 1 đến Chương 3, kết hợp dữ liệu đặc tả hệ thống vé giao thông công cộng Hà Nội.

---

## DÒNG ĐẦU MỖI TỆP TÀI LIỆU
```markdown
Trạng thái dán: <Chưa chạy test | Sẵn sàng dán | Chưa khớp spec>
Phân hệ / Module: <Thu (Collect) - Bảo | Đo (Measure) - Tuấn Anh | Chia & Duyệt (Clearing) - Kiên>
Người phụ trách: <Bảo | Tuấn Anh | Kiên>
Mã Jira: <JIRA-KEY>
Nguồn tham chiếu: <SPECS.md>, <docs/database/...>, <docs/specs/...>
```

---

# MỞ ĐẦU
- **Bối cảnh**: Xu hướng chuyển đổi số trong giao thông công cộng thông minh (Smart Mobility) tại thủ đô Hà Nội.
- **Vấn đề đặt ra**: Hiện trạng thanh toán phân mảnh giữa xe buýt (vé giấy, vé tháng 1 tuyến/liên tuyến dán ảnh) và đường sắt đô thị Metro (thẻ token/thẻ IC riêng biệt).
- **Mục tiêu của hệ thống UniPass**: Xây dựng hệ thống vé điện tử dựa trên tài khoản (Account-Based Ticketing - ABT), tích hợp một định danh duy nhất (thẻ NFC hoặc mã QR động), cho phép liên thông thanh toán toàn mạng lưới và tự động phân bổ doanh thu (DTi clearing) 2 cấp.
- **Phạm vi của phân hệ**: Giới thiệu vị trí và vai trò của module được báo cáo trong toàn bộ chuỗi giá trị: **Thu (Collect) -> Đo (Measure) -> Chia & Duyệt (Clearing)**.

---

# CHƯƠNG 1: BÀI TOÁN HỆ THỐNG VÉ ĐIỆN TỬ VÀ PHÂN HỆ <TÊN_MODULE>

## 1.1. Khảo sát các hệ thống liên quan
### 1.1.1. Khảo sát các hệ thống trong nước
- **Hệ thống vé Metro Hà Nội (Tuyến 2A Cát Linh - Hà Đông)**: Vé lượt RFID token, thẻ nạp tiền IC Card, cơ chế tính cước theo khoảng cách (8.000đ mở cửa + cước/km).
- **Hệ thống xe buýt Hà Nội (Transerco)**: Vé lượt đồng giá theo cự ly tuyến (7.000đ - 9.000đ), vé tháng 1 tuyến và liên tuyến; quy trình kiểm soát thủ công.
- **Đánh giá ưu nhược điểm**: Thiếu liên thông giữa đường sắt và xe buýt, chưa có cơ chế giữ cọc (hold) và hoàn tiền (release) tự động khi đi xe buýt bằng thẻ/QR điện tử.

### 1.1.2. Khảo sát các hệ thống quốc tế
- **Thẻ Octopus (Hồng Kông)** & **EZ-Link (Singapore)**: Chuẩn Account-Based Ticketing (ABT), tự động thanh toán đa phương thức (Multi-modal transit).
- **Hệ thống Suica/Pasmo (Nhật Bản)**: Tốc độ xử lý quẹt thẻ tại cổng gate siêu nhanh (< 200ms), đối soát bù trừ doanh thu liên thông giữa hàng chục công ty đường sắt tư nhân.

## 1.2. Mô tả bài toán
- Mô tả chi tiết nghiệp vụ mà phân hệ này đảm nhiệm:
  - *Module Thu (Collect)*: Mua vé, nạp tiền ví điện tử, quản lý giá cước, cấp phát thẻ vật lý NFC, gợi ý gói vé tối ưu.
  - *Module Đo (Measure)*: Quản lý mạng lưới tuyến, điểm dừng/nhà ga, xử lý Tap-in/Tap-out tại cổng/thiết bị xe buýt, giữ/hoàn cọc cước (`FARE_HOLD` / `FARE_RELEASE`), phát hiện gian lận quẹt thẻ.
  - *Module Chia & Duyệt (Clearing)*: Đăng nhập RBAC, phân bổ doanh thu vé tháng liên thông theo tỷ trọng DTi (Largest Remainder), lập bảng kê nhà vận hành, quy trình phê duyệt 2 cấp (Trung tâm ĐH -> Sở GTVT).

## 1.3. Tính cấp thiết của đề tài đồ án
- Tối ưu hóa chi phí vận hành cho cơ quan quản lý nhà nước và doanh nghiệp vận tải.
- Nâng cao trải nghiệm của người dân (một thẻ duy nhất cho mọi phương tiện công cộng).
- Đảm bảo tính minh bạch, chính xác tuyệt đối trong việc phân chia doanh thu trợ giá và doanh thu vé liên thông (không thất thoát đồng lẻ, giải thuật chia tiền nguyên vẹn số học).

## 1.4. Các bước phát triển hệ thống và công nghệ kỹ thuật sử dụng
### 1.4.1. Xây dựng Server
- Công nghệ: **Spring Boot 3.4**, **Java 21**.
- Kiến trúc phân tầng Layered Architecture (Controller -> Service/ServiceImpl -> Repository -> Entity, DTO, MapStruct, Exception handling tập trung với `ErrorCode` và `ApiResponse<T>`).
- Bảo mật: **Spring Security 6 Stateless**, **OAuth2 Resource Server**, **JWT (HMAC-SHA512)**.
- Quản lý giao dịch: `@Transactional`, xử lý tiền tệ tuyệt đối bằng số nguyên VND (`Long`), khoảng cách mét (`Integer`), chống trùng lặp Idempotency Key.

### 1.4.2. Xây dựng giao diện website
- Công nghệ: **Next.js App Router**, **TypeScript** (Strict mode, không dùng `any`).
- Thiết kế giao diện: **Ant Design 5**, **Tailwind CSS**, thiết kế responsive đa thiết bị, chuẩn hóa màu sắc và token hệ thống.
- Quản lý trạng thái & đa ngôn ngữ: **Zustand Store**, **i18n** (2 ngôn ngữ `vi` và `en`, mặc định là `vi`).

### 1.4.3. Tạo cơ sở dữ liệu
- Hệ quản trị: **PostgreSQL**.
- Quản lý lược đồ CSDL: **Flyway Migration** (các file version `V01` đến `V13`, không sửa trực tiếp CSDL sản xuất).

---

# CHƯƠNG 2: PHÂN TÍCH THIẾT KẾ HỆ THỐNG

## 2.1. Yêu cầu chức năng
- Liệt kê các ca sử dụng (Use Cases) chính của phân hệ:
  - *2.1.1. Nhóm chức năng người dùng / hành khách*: Đăng ký, đăng nhập, nạp ví, tra cứu số dư, mua vé tháng, lấy mã QR động ảo (thay đổi mỗi 30s), tap-in / tap-out.
  - *2.1.2. Nhóm chức năng nhân viên / thiết bị*: Xác thực thẻ tại cổng ga metro, kiểm soát vé trên xe buýt, in vé giấy tiền mặt (làm tròn lên 1.000đ).
  - *2.1.3. Nhóm chức năng đối soát & quản trị*: Chạy phiên thanh quyết toán DTi, duyệt quyết toán cấp 1 & cấp 2, lập bảng kê báo cáo nhà xe/ga metro.

## 2.2. Xác định yêu cầu
### 2.2.1. Yêu cầu nghiệp vụ (Business Requirements)
- Quy tắc giá vé khóa:
  - Xe buýt: Cước mở cửa 3.000đ + 450đ/km.
  - Metro Tuyến 2A: Cước mở cửa 8.000đ + 850đ/km (Ga 1 -> Ga 2: đúng 8.595đ; Ga 1 -> Ga 12: đúng 18.625đ).
  - Xe buýt tiền mặt: Thu theo khoảng cách đến cuối tuyến, làm tròn lên 1.000đ tiếp theo (1 km = 4.000đ).
  - Xe buýt điện tử: Lên xe giữ cọc (`FARE_HOLD`) tối đa đến cuối tuyến, xuống xe (`FARE_RELEASE`) trả lại phần dư. Quên quẹt xuống không hoàn cọc.
  - Miễn phí xe buýt trong Vành đai 1 (`Ring 1`) từ 01/07/2026 đến 30/06/2027.
  - Vé ưu tiên / người cao tuổi: Miễn phí đối tượng từ đủ 60 tuổi (`FREE_POOR`).
  - Chia DTi vé liên thông 300.000đ (Trọng số Metro 651.200, Buýt 250.800) -> Đúng 216.585đ + 83.415đ = 300.000đ. Người tạo phiên quyết toán không được tự duyệt.
- Dữ liệu tiền tệ lưu `bigint` / `Long`, khoảng cách lưu `int` mét. Không dùng số thực `float`/`double`.

### 2.2.2. Yêu cầu hệ thống (System & Non-functional Requirements)
- Hiệu năng xử lý API Tap-in/Tap-out dưới 200ms.
- Tính toàn vẹn giao dịch ACID trên sổ cái (`tblLedgerEntry`) và khóa Idempotency (`tblIdempotencyKey`).
- Bảo mật thông tin danh tính, mã hóa mật khẩu BCrypt, xác thực JWT.

## 2.3. Phân tích yêu cầu
### 2.3.1. Phân tích tĩnh
- **Sơ đồ Use Case tổng thể và phân rã**: Mô tả tương tác giữa các tác nhân (Hành khách, Tài xế, Nhân viên ga, Cán bộ đối soát, Quản trị viên) với hệ thống.
- **Sơ đồ lớp phân tích / Lược đồ khái niệm (Domain Model)**: Các thực thể chính và mối quan hệ nghiệp vụ giữa chúng.

### 2.3.2. Phân tích động
- **Sơ đồ hoạt động (Activity Diagram)**: Quy trình nghiệp vụ chính của module (VD: Quy trình quẹt thẻ lên/xuống buýt, quy trình chạy và duyệt quyết toán DTi).
- **Sơ đồ tuần tự (Sequence Diagram)**: Luồng gọi giữa Client -> Controller -> Service -> Repository -> Database.

## 2.4. Thiết kế
### 2.4.1. Xây dựng mô hình lớp thiết kế (Design Class Diagram)
- Cấu trúc các lớp theo tầng:
  - `Controller`: Nhận request, gọi validation, trả về `ApiResponse<T>`.
  - `Service` & `ServiceImpl`: Chứa logic nghiệp vụ, xử lý giao dịch `@Transactional`.
  - `Repository`: Kế thừa `JpaRepository`, custom query qua JPQL hoặc Native SQL.
  - `Entity`: Kế thừa `BaseEntity`, ánh xạ bảng CSDL.
  - `DTO` & `Mapper`: Tách biệt dữ liệu request/response với Entity bằng MapStruct.

### 2.4.2. Xây dựng lược đồ cơ sở dữ liệu
- Danh sách các bảng P0 liên quan trong CSDL:
  - Tên bảng, khóa chính (`UUID` hoặc `bigint`/`int`), các trường dữ liệu và ràng buộc khóa ngoại.
  - Sơ đồ quan hệ thực thể (ERD) trích xuất từ 38 bảng P0 trong `docs/database/`.

---

# CHƯƠNG 3: CÀI ĐẶT VÀ THỬ NGHIỆM HỆ THỐNG

## 3.1. Kiến trúc hệ thống
### 3.1.1. Website (máy khách)
- Kiến trúc Next.js App Router, quản lý client state bằng Zustand, giao tiếp REST API qua chuẩn JSON.
### 3.1.2. Backend (máy chủ)
- Kiến trúc Spring Boot 3.4 theo mô hình Layered Architecture, xử lý bất đồng bộ và kiểm soát bảo mật qua Spring Security + JWT.
### 3.1.3. PostgreSQL (cơ sở dữ liệu)
- CSDL quan hệ PostgreSQL, tích hợp Flyway Migration quản lý phiên bản lược đồ CSDL tự động.

## 3.2. Cài đặt phía Server
### 3.2.1. Khởi tạo Project
- Cấu hình Maven `pom.xml`: Khai báo Java 21, Spring Boot 3.4, Lombok, MapStruct, Spring Security, JWT, OpenAPI Swagger, Flyway, PostgreSQL Driver.
### 3.2.2. Xây dựng các API
- Danh sách các Endpoint RESTful của module:
  - Phương thức (GET, POST, PUT, DELETE), URL đường dẫn, tham số truyền vào, cấu trúc phản hồi `ApiResponse<T>`.
  - Cơ chế xử lý ngoại lệ với `ErrorCode`, `AppException`, `GlobalExceptionHandler`.
### 3.2.3. Tạo cơ sở dữ liệu và kết nối với Server
- Cấu hình DataSource HikariCP trong `application.properties`.
- Viết các Entity JPA và Spring Data JPA Repositories tương ứng với các bảng CSDL.

## 3.3. Cài đặt phía Client
### 3.3.1. Khởi tạo project
- Cài đặt Next.js App Router, Ant Design, Tailwind CSS, Zustand, cấu hình i18n hỗ trợ 2 ngôn ngữ `vi` và `en` (mặc định là `vi`).
### 3.3.2. Xây dựng giao diện
- Thiết kế các màn hình chức năng thuộc module, đảm bảo tính thẩm mỹ, đồng bộ màu sắc và trải nghiệm người dùng (UX/UI).
### 3.3.3. Kết nối với API Back-end
- Xây dựng tầng gọi API (Service Client), xử lý Token Bearer, bắt lỗi HTTP và hiển thị thông báo phản hồi từ Server.

## 3.4. Chạy thử nghiệm
- **Môi trường thử nghiệm**: Phần cứng, phần mềm, cấu hình máy chủ và CSDL test.
- **Bảng ca kiểm thử chức năng (Scenario Tests)**:
  | STT | Tên ca test | Mục tiêu | Dữ liệu đầu vào | Kết quả kỳ vọng | Kết quả thực tế | Trạng thái |
  |---|---|---|---|---|---|---|
  | 1 | Test tính cước Ga 1 -> Ga 2 | Kiểm tra cước Metro chặng ngắn | Mode: METRO, distance: 700m | Đúng 8.595 VND | 8.595 VND | PASS |
  | 2 | Test giữ cọc xe buýt | Kiểm tra hold cước đầu tuyến | Mode: BUS, lên xe tại bến đầu | Hold = cước cuối tuyến | Đã giữ cọc | PASS |
  | 3 | Test hoàn cọc xe buýt | Kiểm tra release khi quẹt xuống | Xuống xe sau 6km | Hoàn lại tiền cọc dư | Hoàn đúng số tiền | PASS |
  | 4 | Test chia DTi vé liên thông | Kiểm tra thuật toán Largest Remainder | Vé 300.000đ, Trọng số Metro/Bus | 216.585đ + 83.415đ | 216.585đ + 83.415đ | PASS |
  | 5 | Test duyệt quyết toán 2 cấp | Kiểm tra quy tắc tự duyệt | Người tạo phiên tự bấm duyệt | Bị từ chối (422) | Bị từ chối (422) | PASS |
- **Kiểm thử đơn vị (Unit Tests)**:
  - Kết quả chạy kiểm thử JUnit 5 / Vitest cho các hàm tính toán nghiệp vụ (không phụ thuộc kết nối bên ngoài).

## 3.5. Các giao diện kết quả
### 3.5.1. Các giao diện phía quản trị viên
- Hình ảnh chụp màn hình + mô tả: Dashboard tổng quan, Quản lý tài khoản, Giám sát cảnh báo gian lận, Phê duyệt quyết toán DTi.
### 3.5.2. Các giao diện phía nhân viên vận hành
- Hình ảnh chụp màn hình + mô tả: Màn hình kiểm tra vé trên xe buýt, Màn hình bán vé giấy tiền mặt ga/bến.
### 3.5.3. Các giao diện phía hành khách
- Hình ảnh chụp màn hình + mô tả: Đăng ký/Đăng nhập, Nạp tiền ví, Mua vé tháng, Hiển thị mã QR thẻ ảo quẹt cổng, Lịch sử chuyến đi.
### 3.5.4. Các giao diện phía nhà vận hành & quyết toán
- Hình ảnh chụp màn hình + mô tả: Bảng kê chi tiết sản lượng lượt đi, Báo cáo doanh thu phân bổ DTi giữa Metro Hà Nội và Xe buýt Transerco.

---

# KẾT LUẬN
- **Kết quả đạt được**: Tổng kết các chức năng đã hoàn thành theo phạm vi đồ án, tính năng chạy mượt mà theo đúng đặc tả nghiệp vụ.
- **Hạn chế**: Các phần thiết kế nhưng chưa đưa vào triển khai demo (EMV, PostGIS, thanh toán Kho bạc nhà nước, phân vùng bảng dữ liệu CSDL).
- **Hướng phát triển tiếp theo**: Tích hợp thanh toán liên ngân hàng Napas, hỗ trợ Apple Pay / Google Wallet, mở rộng liên thông mạng lưới xe buýt điện VinBus.

---

# TÀI LIỆU THAM KHẢO
1. Tiêu chuẩn quốc tế ISO/IEC/IEEE 29148:2018 về Kỹ thuật hệ thống và phần mềm — Quy trình vòng đời — Kỹ thuật yêu cầu.
2. Tài liệu đặc tả kỹ thuật CSDL và nghiệp vụ UniPass (`docs/database/` và `docs/specs/`).
3. Tài liệu kiến trúc Clean Architecture & Domain-Driven Design (Uncle Bob).
4. Spring Boot Documentation: https://docs.spring.io/spring-boot/
5. Next.js App Router Documentation: https://nextjs.org/docs
