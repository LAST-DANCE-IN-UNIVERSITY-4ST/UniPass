Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-28
Nguồn tham chiếu: bản đặc tả, kế hoạch triển khai và bản ghi kiểm thử của nhiệm vụ thẻ và mã QR (`.vibe/UNI-28/SPECS.md`, `.vibe/UNI-28/PLAN.md`, `.vibe/UNI-28/TEST.md`)

# Chương 3 — Cài đặt và thử nghiệm thẻ và mã QR 30 giây

Phần này mô tả cách cài đặt thẻ và mã QR, bốn lời gọi cho hành khách, kết quả kiểm thử đơn vị và kiểm thử kịch bản, và đối chiếu với đặc tả.

## 3.1. Cách triển khai

Giao diện. Màn hình danh sách thẻ của hành khách thuộc một nhiệm vụ giao diện khác; chức năng này chỉ cung cấp các lời gọi [1].

Máy chủ. Chương trình dùng Spring Boot 3.4 và Java 21. Hai lớp dịch vụ: một lớp giữ quy tắc thẻ và mã QR cho hệ thống gọi, một lớp bọc nó cho hành khách và kiểm chủ tài khoản. Quy tắc thuần của mã QR (dựng và tách chuỗi, kiểm tuổi) nằm ở các lớp không phụ thuộc Spring. Phần mật mã gồm chữ ký Ed25519 để ký mã QR và HMAC-SHA256 để băm mã thẻ, đều dùng thư viện có sẵn của JDK [2].

Cơ sở dữ liệu. PostgreSQL 16. Chức năng không thêm bản cập nhật cơ sở dữ liệu, dùng bảng thẻ và hai chỉ mục duy nhất đã có: một thẻ đang dùng trên mỗi tài khoản, và cặp loại thẻ với mã băm [2]. Hai yêu cầu kích hoạt đồng thời được chỉ mục phân xử, và lỗi vi phạm được đổi thành lỗi 409. Khi đổi loại thẻ, việc khóa thẻ cũ được ghi trước khi chèn thẻ mới, vì Hibernate chạy lệnh thêm trước lệnh sửa khi ghi chung [2]. Khóa ký, khóa công khai và bí mật băm đến từ cấu hình môi trường; thiếu hoặc sai thì ứng dụng không khởi động [2].

## 3.2. Giao diện và giao tiếp

Chức năng có bốn lời gọi cho hành khách đã đăng nhập, chỉ chủ tài khoản được dùng [2][3]. Tra từ mã QR ra tài khoản và thẻ là hàm trong chương trình máy chủ cho module Đo, không có lời gọi qua HTTP [3].

Bảng 3.1. Lời gọi cho hành khách

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Liệt kê các thẻ của hành khách | GET /api/v1/fare-media/mine | Hành khách đã đăng nhập |
| Kích hoạt thẻ ảo cho ví của mình | POST /api/v1/fare-media/app-qr | Chủ tài khoản đã đăng nhập |
| Khóa thẻ của mình, kèm lý do | POST /api/v1/fare-media/{id}/block | Chủ tài khoản đã đăng nhập |
| Lấy mã QR hiện tại và giờ hết hạn | GET /api/v1/fare-media/{id}/qr | Chủ tài khoản đã đăng nhập |

Lỗi: 401 khi chưa đăng nhập, 403 khi không phải chủ, 404 khi thẻ không có, 422 khi thẻ đã khóa. Tài liệu API đã được sinh lại và kiểm tra khớp [3][4].

## 3.3. Kiểm thử

Kiểm thử chạy ngày 28/10/2026 trên Linux, JDK 21, PostgreSQL 16 bằng Docker, với cơ sở dữ liệu riêng và cặp khóa Ed25519 do JDK sinh lúc chạy, không dùng khóa thật [4]. Cả bộ test của dự án cho 344 test đạt, 0 lỗi, 0 bỏ qua; trong đó 54 test thuộc chức năng này [4].

Bảng 3.2. Kết quả kiểm thử đơn vị

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Dựng rồi tách chuỗi mã QR | Ra đúng ba phần ban đầu, tải trọng ký đúng dạng | [4] | Đúng như mong đợi | Đạt |
| Chuỗi rỗng, sai số phần, mã thẻ không hợp lệ, thời điểm không phải số, sai tiền tố | Mọi trường hợp báo lỗi 400, không lỗi khác | [4] | Đúng như mong đợi | Đạt |
| Tuổi mã −1, 0, 29, 30, 31 giây | −1 từ chối; 0 và 29 dùng được; 30 và 31 từ chối | [3] | Đúng như mong đợi | Đạt |
| Cùng thời điểm cấp, giờ kiểm tra khác ngày | Qua nửa đêm không đổi kết quả | [4] | Đúng như mong đợi | Đạt |
| Ký bằng khóa A, kiểm bằng khóa A; khóa B; tải trọng đổi 1 ký tự; chữ ký đổi 1 ký tự | Chỉ lần đầu đạt | [3] | Đúng như mong đợi | Đạt |
| Khóa trống, sai định dạng, bí mật dưới 32 byte, khóa công khai không khớp | Ứng dụng không khởi động | [4] | Đúng như mong đợi | Đạt |
| Băm cùng mã hai lần; mã khác; bí mật khác | Hai lần đầu bằng nhau; hai trường hợp sau khác; độ dài 32 byte | [2] | Đúng như mong đợi | Đạt |
| Giá trị băm của mã thẻ | Không chứa các byte của mã gốc | [2] | Đúng như mong đợi | Đạt |

Bảng 3.3. Kết quả kiểm thử kịch bản

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Kích hoạt thẻ ảo cho một ví | Một thẻ đang hoạt động, có mã băm và nhãn khóa, không hết hạn | [2][3] | Đúng như mong đợi | Đạt |
| Ví đã có thẻ ảo, kích hoạt thêm thẻ ảo hoặc thẻ vật lý | Cả hai bị từ chối lỗi 409, thẻ cũ giữ nguyên | [1][3] | Đúng như mong đợi | Đạt |
| Bốn luồng cùng kích hoạt thẻ ảo | Một luồng thắng, ba luồng lỗi 409, đúng một thẻ hoạt động | [3] | Đúng như mong đợi | Đạt |
| Căn cước và thẻ ảo hoặc thẻ vật lý, theo hai thứ tự | Cả bốn lần kích hoạt thành công, hai loại cùng hoạt động | [1][2] | Đúng như mong đợi | Đạt |
| Đổi loại thẻ: khóa cũ, kích hoạt mới | Thẻ cũ bị khóa kèm lý do, thẻ mới hoạt động, còn đúng một thẻ đang dùng | [1][3] | Đúng như mong đợi | Đạt |
| Đổi loại thẻ khi thẻ mới trùng mã với ví khác | Lỗi 409, thẻ cũ vẫn hoạt động | [3] | Đúng như mong đợi | Đạt |
| Đổi loại thẻ khi chưa có thẻ cũ | Chỉ kích hoạt, không có dòng bị khóa | [3] | Đúng như mong đợi | Đạt |
| Khóa thẻ: khóa thường, báo mất, khóa lại, lý do trống, thẻ không có, kích hoạt lại thẻ đã khóa | Lần lượt: khóa; báo mất; 422; 400; 404; 409 | [3] | Đúng như mong đợi | Đạt |
| Kích hoạt cho tài khoản không có, ví bị khóa, ví đóng | 404; 422; 422 | [3] | Đúng như mong đợi | Đạt |
| Mã thẻ vật lý lưu trong cơ sở dữ liệu | Chỉ có mã băm và 4 ký tự cuối; mã trùng với ví khác bị lỗi 409 | [2][3] | Đúng như mong đợi | Đạt |
| Cấp mã QR | Mã đúng dạng, hạn 30 giây, chữ ký kiểm được bằng khóa công khai | [3] | Đúng như mong đợi | Đạt |
| Tra mã QR vừa cấp | Ra đúng thẻ, tài khoản và loại thẻ | [3] | Đúng như mong đợi | Đạt |
| Kiểm mã cấp lúc t ở t + 29, t + 30, t + 31 giây và t − 1 giây | Dùng được; hết hạn; hết hạn; hết hạn | [3] | Đúng như mong đợi | Đạt |
| Mã rác, sửa mã thẻ, sửa thời điểm, sửa chữ ký, ký bằng khóa khác, sai tiền tố | Cả sáu lỗi 400, kể cả khi mã đã quá 30 giây | [3] | Đúng như mong đợi | Đạt |
| Mã còn tươi của thẻ đã khóa, báo mất, hết hạn, thẻ không có, thẻ vật lý | 422; 422; 422; 404; 400 | [3] | Đúng như mong đợi | Đạt |
| Cấp hai mã cách nhau 30 giây | Hai mã khác nhau; mã cũ hết hạn ở giây 31, mã mới dùng được; mã cũ vẫn dùng được ở giây 29 | [3] | Đúng như mong đợi | Đạt |
| Hành khách A dùng bốn lời gọi; hành khách B thử thẻ của A | A thành công và khóa được; B nhận lỗi 403; mã QR sau khi khóa lỗi 422 | [3] | Đúng như mong đợi | Đạt |
| Chưa đăng nhập; chưa có tài khoản đi lại; thẻ không có mã QR; kích hoạt cho ví người khác | 401; danh sách rỗng; 404; 403 | [3] | Đúng như mong đợi | Đạt |
| Đọc nhật ký sau các lần từ chối | Có dòng cảnh báo và dòng thông tin; không chứa mã QR, mã thẻ hay chữ ký | [3] | Đúng như mong đợi | Đạt |
| Đọc mã nguồn và cấu hình tìm giá trị mặc định, số ngẫu nhiên yếu, thư viện mới | Không có | [3] | Kiểm bằng đọc mã, không có | Đạt |

Tổng cộng: 8 hàng đơn vị (35 test) và 20 ca kịch bản, trong đó 19 ca chạy tự động và 1 ca kiểm bằng đọc mã. Đạt 28, không đạt 0, chưa chạy 0 [4].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1, tối đa một thẻ đang dùng: đạt, theo ca thẻ thứ hai và ca bốn luồng đồng thời [4].

Mục tiêu 2, căn cước không chiếm chỗ: đạt [4].

Mục tiêu 3, đổi loại thẻ trong một giao dịch: đạt, theo ba ca đổi loại [4].

Mục tiêu 4, mã QR dùng được từ 0 đến dưới 30 giây: đạt, theo ca kiểm tuổi mã [4].

Mục tiêu 5, mã giả hoặc bị sửa bị từ chối: đạt, theo ca mã rác và sửa mã [4].

Mục tiêu 6, hành khách chỉ dùng thẻ của mình: đạt, theo ca hành khách A và B [4]. Kết luận đối chiếu của đặc tả ghi khớp; mười một quyết định thiết kế của kế hoạch triển khai chờ người duyệt xác nhận [3][5].

## 3.5. Giới hạn

Mã QR bị chụp lại dùng được trong 30 giây, vì mã không dùng một lần [3]. Thiết bị ở cổng cần khóa công khai nhưng chưa có lời gọi công khai trả khóa [3]. Khi đổi khóa ký, mọi mã QR cũ sai chữ ký ngay [3]. Chưa có lời gọi cho nhân viên quầy kích hoạt thẻ vật lý vì chưa có quyền riêng [3]. Chưa giới hạn số lần cấp mã QR mỗi phút [3].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Quy tắc thẻ và mã QR cho hệ thống gọi | `FareMediumService`, `FareMediumServiceImpl` | `server/src/main/java/vn/unipass/service/`, `service/impl/` |
| Lớp dành cho hành khách, kiểm chủ tài khoản | `PassengerFareMediumService`, `PassengerFareMediumServiceImpl` | `server/src/main/java/vn/unipass/service/`, `service/impl/` |
| Bốn lời gọi của hành khách | `FareMediumController` | `server/src/main/java/vn/unipass/controller/` |
| Thẻ trong chương trình, loại thẻ, trạng thái | `FareMedium`, `MediumType`, `FareMediumStatus`, `FareMediumRepository` | `server/src/main/java/vn/unipass/entity/`, `enums/`, `repository/` |
| Dựng và tách chuỗi mã QR, kiểm tuổi | `QrCodeFormat`, `QrFreshness` | `server/src/main/java/vn/unipass/service/calculator/` |
| Chữ ký mã QR, băm mã thẻ | `QrCodeSigner`, `TokenHasher` | `server/src/main/java/vn/unipass/security/` |
| Cấu hình khóa | `FareMediumProperties` | `server/src/main/java/vn/unipass/config/` |
| Bốn giá trị cấu hình môi trường | `FARE_MEDIUM_QR_SIGNING_KEY`, `FARE_MEDIUM_QR_PUBLIC_KEY`, `FARE_MEDIUM_TOKEN_PEPPER`, `FARE_MEDIUM_QR_KEY_REF` | cấu hình môi trường, `scripts/init-env.mjs` |
| Kiểm thử đơn vị | `QrCodeFormatTest`, `QrFreshnessTest`, `QrCodeSignerTest`, `TokenHasherTest` | `server/src/test/java/vn/unipass/service/calculator/`, `security/` |
| Kiểm thử kịch bản | `FareMediumScenarioTest`, `FareMediumHttpScenarioTest` | `server/src/test/java/vn/unipass/wallet/` |

**Kết đoạn.** Mục 3.1 đến 3.6 nêu cách cài đặt thẻ và mã QR, bốn lời gọi cho hành khách, kết quả 8 hàng đơn vị và 20 ca kịch bản đều đạt, đối chiếu sáu mục tiêu, giới hạn và bảng tên trong mã.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Ví và thẻ, mã UP-SRS-05, yêu cầu UP-WAL-02, UP-WAL-03, UP-WAL-04 (`docs/specs/tuan-anh/srs-05-vi.md`).
[2] Kế hoạch triển khai nhiệm vụ thẻ và mã QR, danh sách tệp và mục 3, các quyết định thiết kế (`.vibe/UNI-28/PLAN.md`); thiết kế cơ sở dữ liệu, tài khoản và ví, mục 4.3 (`docs/database/05-account-wallet.md`).
[3] Bản đặc tả nhiệm vụ thẻ và mã QR đã được duyệt ngày 28/10/2026, mục 1, 2, 4 và 6 (`.vibe/UNI-28/SPECS.md`).
[4] Bản ghi kiểm thử của nhiệm vụ thẻ và mã QR, các lần chạy ngày 28/10/2026, lần chạy cuối cho 344 test và 54 test của chức năng (`.vibe/UNI-28/TEST.md`).
[5] Kế hoạch triển khai nhiệm vụ thẻ và mã QR, mục 3, các quyết định thiết kế chờ người duyệt xác nhận (`.vibe/UNI-28/PLAN.md`).
