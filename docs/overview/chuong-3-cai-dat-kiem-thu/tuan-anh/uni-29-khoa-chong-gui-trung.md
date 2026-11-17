Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-29
Nguồn tham chiếu: Đặc tả Nền tảng hệ thống, Đặc tả Bán vé, bảng câu hỏi nghiệp vụ, kế hoạch triển khai và báo cáo kiểm thử của chức năng (`.vibe/UNI-29/`)

# Chương 3 — Cài đặt và thử nghiệm khóa chống gửi trùng

Phần này mô tả cách cài đặt khóa chống gửi trùng, kết quả của 12 ca kịch bản và 7 hàng kiểm thử đơn vị, và các giới hạn còn lại.

## 3.1. Cách triển khai

Giao diện: chức năng không có màn hình. Spec không nêu phần này.

Máy chủ: một dịch vụ dùng chung nhận loại lệnh, người dùng đang đăng nhập, khóa của khách, dấu vân tay của lệnh và phần việc cần chạy. Dịch vụ áp dụng bốn bước của mục 2.4 và trả kết quả kèm cờ cho biết đó là bản lặp [1]. Các quy tắc thuần (ghép khóa lưu, kiểm độ dài, băm SHA-256, hạn 7 ngày) nằm trong một lớp tính toán không phụ thuộc cơ sở dữ liệu [1][2]. Dịch vụ dùng thêm một mã lỗi mới cho khóa không hợp lệ (mã 400) và dùng lại mã lỗi xung đột (mã 409) đã có [1].

Cơ sở dữ liệu: PostgreSQL 16, dùng bảng khóa đã có sẵn, không thêm bản di chuyển (migration) mới [1][3]. Khóa lưu, phần việc của người gọi và dòng sổ cái nằm trong cùng một giao dịch. Lần gửi đồng thời bị chặn bằng khóa tư vấn của PostgreSQL, nên lần gửi thứ hai nhận mã 409 ngay [1].

## 3.2. Giao diện và giao tiếp

Chức năng không có màn hình và không có lệnh gọi HTTP. Các chức năng bán vé gọi trực tiếp dịch vụ trong cùng tiến trình máy chủ, nên tài liệu API không đổi sau khi cài đặt [1][3].

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Chạy một lệnh tạo đơn hoặc thanh toán một lần duy nhất theo khóa | Gọi hàm trong cùng tiến trình | Dịch vụ khóa chống gửi trùng |

Lệnh tạo đơn và lệnh thanh toán vé thật chưa có. Vì vậy các ca kiểm thử dùng một lệnh thanh toán chỉ tồn tại trong thư mục kiểm thử: lệnh ghi một dòng thanh toán và một dòng ghi nợ vào sổ cái [1][3].

## 3.3. Kiểm thử

Các ca được sinh từ đặc tả và chạy bằng Maven với PostgreSQL 16 thật trong Docker, trên Linux với JDK 21, ngày 29/10/2026. Ca kịch bản dùng cơ sở dữ liệu riêng của bộ kiểm thử ví; ca đơn vị là hàm thuần, không Spring, không cơ sở dữ liệu [3].

Bảng 3.1. Kết quả các ca kịch bản

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Ví A có 600.000 đồng; một lệnh thanh toán 500.000 đồng, khóa K1, một lần | Thành công, không phải bản lặp; một dòng khóa ở trạng thái hoàn thành, mã phản hồi 200, hạn bằng lúc tạo cộng 7 ngày; một dòng ghi nợ 500.000, số dư 100.000 | UP-PLT-01 [4]; thời hạn 7 ngày [2] | Đạt theo báo cáo | Đạt |
| Gửi lại lệnh trên: cùng người dùng, cùng 500.000 đồng, cùng khóa K1 | Thành công, là bản lặp, mã thanh toán và số dư bằng lần một; vẫn một dòng ghi nợ; số dư 100.000 | UP-SALE-05 [5] | Đạt theo báo cáo | Đạt |
| Cùng khóa K1 nhưng số tiền 400.000 đồng | Mã 409; không thêm dòng nào; số dư vẫn 100.000; gửi lại đúng 500.000 vẫn nhận bản lặp | Quy tắc cùng khóa khác nội dung [6] | Đạt theo báo cáo | Đạt |
| Ví B có 300.000 đồng; lệnh 500.000 đồng bị từ chối vì thiếu số dư; nạp thêm 300.000 đồng; gửi lại cùng khóa; gửi lần ba | Lần một: lỗi thiếu số dư (mã 422), không còn dòng khóa, dòng thanh toán hay dòng ghi nợ, số dư 300.000. Lần hai: thành công, một dòng ghi nợ 500.000, số dư 100.000. Lần ba: bản lặp, số dư 100.000 | Câu trả lời về lệnh lỗi và về cùng giao dịch [6] | Đạt theo báo cáo | Đạt |
| Ví A có 600.000 đồng; bốn luồng cùng lúc gửi lệnh 500.000 đồng, cùng khóa; sau đó gọi thêm một lần | Mỗi luồng hoặc thành công hoặc mã 409; ít nhất một luồng thành công; một dòng ghi nợ 500.000; số dư 100.000; lần gọi thêm là bản lặp | UP-SALE-05 [5]; câu trả lời về đồng thời [6] | Đạt theo báo cáo | Đạt |
| Hai người dùng, mỗi người một ví 600.000 đồng, cùng gửi lệnh 500.000 đồng với cùng khóa của ứng dụng | Cả hai thành công, mã thanh toán khác nhau; mỗi ví một dòng ghi nợ, số dư 100.000; hai dòng khóa riêng | Câu trả lời về quyền sở hữu [6] | Đạt theo báo cáo | Đạt |
| Một người dùng gọi cùng khóa cho loại tạo đơn rồi loại thanh toán | Mỗi phần việc chạy đúng một lần; hai dòng khóa riêng | UP-PLT-01 [4]; câu trả lời về định dạng khóa [6] | Đạt theo báo cáo | Đạt |
| Gửi lại sau 7 ngày trừ 1 giây, rồi sau 7 ngày cộng 1 giây (ví A có 1.200.000 đồng) | Lần đầu: bản lặp, một dòng ghi nợ. Lần sau: coi như khóa mới, hai dòng ghi nợ tổng cộng, vẫn một dòng khóa với hạn mới | Thời hạn 7 ngày [6] | Đạt theo báo cáo | Đạt |
| Khóa của khách rỗng, toàn khoảng trắng, 71 ký tự; và đúng 70 ký tự với loại dài nhất | Ba khóa đầu: lỗi 400, không chạy phần việc, không thêm dòng khóa. Khóa 70 ký tự: thành công, khóa lưu dài đúng 120 ký tự | Câu trả lời về độ dài khóa [6] | Đạt theo báo cáo | Đạt |
| Người gọi là hệ thống, không có người dùng, gửi hai lần cùng khóa | Lần một không phải bản lặp, lần hai là bản lặp; phần việc chạy một lần; khóa lưu mang chữ SYSTEM, cột người dùng rỗng | Câu trả lời về quyền sở hữu [6] | Đạt theo báo cáo | Đạt |
| Lần gửi đầu còn đang chạy thì lần gửi thứ hai, cùng khóa, đến từ luồng khác | Lần hai nhận mã 409 ngay, không chờ lần đầu; khi lần đầu xong, lần ba là bản lặp | Câu trả lời về đồng thời [6] | Đạt theo báo cáo | Đạt |
| Kiểm tra tĩnh thư mục migration và mã nguồn | Không có migration mới; bảng khóa chỉ được truy cập qua một lớp truy cập dữ liệu; không có mã thanh toán thử trong mã sản phẩm; không controller nào đổi | Phạm vi của chức năng [6] | Đạt theo báo cáo: migration cuối cùng là số 18, không có số 19 | Đạt |

Bảng 3.2. Kết quả các hàng kiểm thử đơn vị (13 test cho 7 hàng)

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Ghép khóa lưu cho loại thanh toán, một mã người dùng cho trước và khóa abc | Khóa lưu có ba đoạn theo thứ tự loại, người dùng, khóa khách | Ví dụ khóa của thiết kế cơ sở dữ liệu [3] | Đạt | Đạt |
| Ghép khóa lưu khi người gọi là hệ thống | Đoạn người dùng là chữ SYSTEM | Câu trả lời về quyền sở hữu [6] | Đạt | Đạt |
| Khóa khách dài 1 và 70 ký tự; rỗng; toàn khoảng trắng; 71 ký tự | 1 và 70 đạt; ba trường hợp còn lại bị từ chối; khóa lưu của trường hợp 70 dài đúng 120 | Câu trả lời về độ dài khóa [6] | Đạt | Đạt |
| Băm chuỗi abc, abc lần nữa, abd | abc cho ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad (64 ký tự); lần hai bằng lần một; abd khác | Vectơ thử chuẩn SHA-256 của chuỗi abc, FIPS 180-2 [6] | Đạt | Đạt |
| Tính hạn từ thời điểm tạo 29/10/2026 00:00 UTC | 05/11/2026 00:00 UTC | Thời hạn 7 ngày [6] | Đạt | Đạt |
| Hỏi khóa hết hạn: 1 giây trước, đúng bằng, 1 giây sau thời điểm hết hạn | Không; không; có | Câu trả lời về dòng quá hạn [6] | Đạt | Đạt |
| Băm dấu vân tay rỗng hoặc toàn khoảng trắng | Bị từ chối bằng lỗi lập trình, không phải lỗi nghiệp vụ | Câu trả lời về băm nội dung [6] | Đạt | Đạt |

Tổng hợp: 12 ca kịch bản đạt, 0 không đạt, 0 chưa chạy; 7 hàng đơn vị đạt. Lần chạy riêng của chức năng có 27 test (14 kịch bản, 13 đơn vị), 0 lỗi, 0 bỏ qua. Cả bộ dự án có 371 test, 0 lỗi, 0 bỏ qua [3]. Lần chạy đầu của nhóm kịch bản có 7 test lỗi vì dữ liệu thử ghi hướng thanh toán sai kiểu cột; nhóm sửa dữ liệu thử, không đổi giá trị mong đợi [3].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1 (gửi lại cùng khóa không trừ tiền lần nữa): đạt, ca gửi lại và ca bốn luồng đồng thời đều chỉ có một dòng ghi nợ [5][3]. Mục tiêu 2 (cùng khóa khác nội dung hoặc lần đầu đang chạy thì mã 409 ngay): đạt, ca số tiền khác và ca lần đầu còn đang chạy [3]. Mục tiêu 3 (lệnh lỗi không để lại dấu vết): đạt, ca thiếu số dư rồi nạp thêm [3]. Mục tiêu 4 (hai người dùng không thấy kết quả của nhau): đạt, ca hai người dùng cùng mã [3].

Kết luận đối chiếu của lần xem xét bước kiểm tra cuối: khớp đặc tả. Sáu quyết định thiết kế vẫn chờ người phụ trách xác nhận [2][7].

## 3.5. Giới hạn

Lệnh tạo đơn và thanh toán vé thật chưa có; dịch vụ sẽ được nối vào ở phần bán vé [2]. Tiến trình dọn dòng quá hạn chưa xây dựng, nên bảng lớn dần [7]. Hai chỗ chống trùng cũ của ví chưa dùng bảng này [7]. Khóa tư vấn băm 64 bit có thể va chạm và gây mã 409 oan cực hiếm; ứng dụng gửi lại thì qua [7]. Một lỗi thiết kế dữ liệu được phát hiện ngoài phạm vi: cột hướng thanh toán dài 2 ký tự nhưng ràng buộc cho phép giá trị hoàn tiền 3 ký tự, nên dòng hoàn tiền không ghi được; chưa xử lý, chờ chủ sở hữu bảng khi làm phần hoàn tiền [7].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Dịch vụ khóa chống gửi trùng | IdempotencyService, IdempotencyServiceImpl.execute | server/src/main/java/vn/unipass/service |
| Truy cập bảng khóa | IdempotencyKeyJdbcRepository | server/src/main/java/vn/unipass/repository |
| Quy tắc thuần: ghép khóa, độ dài, băm, hạn | IdempotencyKeys | server/src/main/java/vn/unipass/service/calculator |
| Loại lệnh và trạng thái khóa | IdempotencyScope, IdempotencyStatus | server/src/main/java/vn/unipass/enums |
| Lệnh vào và kết quả ra | IdempotencyRequest, IdempotentResult | server/src/main/java/vn/unipass/dto |
| Mã lỗi khóa không hợp lệ (400) | IDEMPOTENCY_KEY_INVALID | server/src/main/java/vn/unipass/exception/ErrorCode.java |
| Mã lỗi xung đột (409) | IDEMPOTENCY_CONFLICT | server/src/main/java/vn/unipass/exception/ErrorCode.java |
| Bảng khóa chống gửi trùng | tblIdempotencyKey | server/src/main/resources/db/migration (bản 12) |
| Hàm khóa tư vấn gắn giao dịch | pg_try_advisory_xact_lock | PostgreSQL |
| Kiểm thử | IdempotencyScenarioTest, IdempotencyKeysTest | server/src/test |

**Kết đoạn.** Phần này nêu cách cài đặt, lệnh gọi, 12 ca kịch bản và 7 hàng đơn vị đều đạt, đối chiếu bốn mục tiêu, các giới hạn và bảng tham chiếu mã nguồn của khóa chống gửi trùng.

## Tài liệu tham chiếu

[1] Kế hoạch triển khai của chức năng khóa chống gửi trùng, mục 3 và mục các bước. (.vibe/UNI-29/PLAN.md)
[2] Bảng câu hỏi nghiệp vụ của chức năng, các câu trả lời ngày 29/10/2026 và mục 6 (đối chiếu với đặc tả). (.vibe/UNI-29/SPECS.md)
[3] Báo cáo chạy kiểm thử của chức năng, ngày 29/10/2026. (.vibe/UNI-29/TEST.md)
[4] Đặc tả yêu cầu phần Nền tảng hệ thống, yêu cầu UP-PLT-01. (docs/specs/shared/srs-11-nen-tang.md)
[5] Đặc tả yêu cầu phần Bán vé và đăng ký thẻ cứng, yêu cầu UP-SALE-05. (docs/specs/tuan-anh/srs-06-ban-ve.md)
[6] Bảng ca kiểm thử sinh từ đặc tả, cột giá trị mong đợi và nguồn. (.vibe/UNI-29/TEST.md)
[7] Mục 6 của bảng câu hỏi nghiệp vụ, phần đề xuất không phải lỗi. (.vibe/UNI-29/SPECS.md)
