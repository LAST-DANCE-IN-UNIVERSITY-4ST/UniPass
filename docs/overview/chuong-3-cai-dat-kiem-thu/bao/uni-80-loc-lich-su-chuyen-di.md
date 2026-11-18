Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo (Tuấn Anh/anhnt9 sửa hộ theo yêu cầu, ghi ở `docs/report/00-phan-cong.md`)
Mã Jira: UNI-80
Nguồn tham chiếu: Bản đặc tả chức năng cải tạo giao diện hành khách và rà soát máy chủ, kế hoạch thực hiện, kết quả kiểm thử, bản rà soát mã nguồn (`.vibe/UNI-80/SPECS.md`, `.vibe/UNI-80/PLAN.md`, `.vibe/UNI-80/TEST.md`, `.vibe/UNI-80/REVIEW.md`)

# Chương 3 — Cài đặt và thử nghiệm: Lọc lịch sử chuyến đi của hành khách

Chương này mô tả bộ lọc ngày, loại xe và ô tìm kiếm của danh sách chuyến đi mà hành khách xem, cách kiểm thử và các việc còn mở sau rà soát.

## 3.1. Cách triển khai

Trước chức năng này, danh sách chuyến đi của hành khách chỉ nhận số trang và số dòng mỗi trang, không lọc và không tìm kiếm [1]. Người phụ trách chọn mở rộng phạm vi để gồm lịch sử chuyến đi, và chọn thêm lọc theo khoảng ngày, theo xe buýt hoặc metro, và ô tìm theo tên tuyến hoặc tên ga [1].

Cơ sở dữ liệu. Cấu trúc bảng chuyến đi không đổi. Bộ lọc dùng các cột đã có, theo điều kiện của spec là không đổi cấu trúc bảng [1].

Máy chủ. Lời gọi lấy danh sách chuyến của chính hành khách nhận thêm ba tham số tùy chọn. Bộ lọc được chuyển xuống lớp truy vấn dữ liệu mà không phụ thuộc vào lớp trả lời của API [2]. Tổng số dòng, tổng số trang và dòng trả về dùng chung một bộ lọc để phân trang không lệch [2]. Thứ tự là chuyến lên xe gần nhất trước, rồi theo mã chuyến giảm dần [2].

Giao diện. Màn lịch sử chuyến đi gửi ngày đã chọn, loại xe và chuỗi tìm kiếm cho máy chủ. Ngày được đổi thành 00:00 đến 23:59:59.999 theo giờ Hà Nội (UTC+7). Chuỗi tìm kiếm được cắt khoảng trắng và bị bỏ nếu rỗng hoặc ngắn hơn 2 ký tự [3].

## 3.2. Giao diện và giao tiếp

Hành khách mở mục chuyến đi, chọn thẻ lịch sử, đặt khoảng ngày, chọn xe buýt hoặc metro, hoặc gõ tên tuyến hoặc tên ga. Danh sách và tổng số chuyến cập nhật theo bộ lọc. Khi không có chuyến khớp, trang báo "Không có chuyến nào khớp bộ lọc" [3].

Quy tắc của ba tham số:

- Ngày bắt đầu và ngày kết thúc giữ các chuyến lên xe trong khoảng đó. Ngày bắt đầu sau ngày kết thúc thì máy chủ trả lỗi 400 [2] [4].
- Loại xe metro giữ chuyến metro. Loại xe buýt giữ mọi chuyến còn lại [2].
- Chuỗi tìm kiếm dài từ 2 đến 100 ký tự sau khi cắt khoảng trắng. Ngắn hơn hoặc dài hơn thì trả lỗi 400. Chuỗi toàn khoảng trắng coi như không lọc [2] [4]. Chuỗi được so khớp không phân biệt hoa thường với mã tuyến, tên tuyến, tên điểm lên và tên điểm xuống. Các ký tự đại diện của phép so khớp chỉ khớp chính chúng [2] [4].

Bảng 3.1. Lời gọi lấy lịch sử chuyến đi

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Lấy chuyến đi của chính mình, có lọc ngày (from, to), loại xe (mode) và chuỗi tìm (q) | GET /rides/mine | Hành khách đã đăng nhập |

## 3.3. Kiểm thử

Bảy ca máy chủ chạy trên PostgreSQL thật, một ca đơn vị cho việc đổi ngày ở giao diện và một ca Playwright trên Chromium. Bộ kiểm thử bộ lọc lịch sử chuyến của máy chủ có 10 ca và cả 10 đạt. Lần chạy ghi ngày 11/11/2026 [5]. Giá trị mong đợi lấy từ các điều kiện của kế hoạch thực hiện và câu trả lời của spec [2] [5].

Bảng 3.2. Kết quả kiểm thử lọc lịch sử chuyến đi

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Ngày bắt đầu sau ngày kết thúc | Lỗi 400 | Điều kiện của kế hoạch về khoảng ngày ngược [2] | Đúng như mong đợi | Đạt |
| Loại xe metro với 2 chuyến metro và 3 chuyến buýt | 2 chuyến, tổng số theo bộ lọc là 2 | Kế hoạch và câu trả lời về lọc [2] [4] | Đúng như mong đợi | Đạt |
| Khoảng một ngày có 2 chuyến lên xe trong ngày và 3 chuyến ngoài ngày | 2 chuyến; chuyến lúc 23:59 vẫn thuộc ngày đó theo giờ Hà Nội | [2] [4] | Đúng như mong đợi | Đạt |
| Tìm theo mã tuyến, tên tuyến, tên điểm lên, tên điểm xuống, viết hoa và viết thường | Mỗi trường trả đúng chuyến khớp, không phân biệt hoa thường | [2] [4] | Đúng như mong đợi (4 trường, 2 kiểu chữ) | Đạt |
| Chuỗi chỉ gồm ký tự đại diện, 1 ký tự, 101 ký tự, toàn khoảng trắng | Ký tự đại diện không khớp mọi dòng; 1 ký tự và 101 ký tự trả 400; khoảng trắng coi như không lọc | [2] | Đúng như mong đợi | Đạt |
| Chuyến chưa quẹt xuống hoặc không có điểm lên | Vẫn được trả về, không lỗi | [2] | Đúng như mong đợi | Đạt |
| Tài khoản khác có chuyến khớp chuỗi tìm | Chuyến của người khác không lộ | Yêu cầu về quyền xem chuyến của chức năng trước [5] | Đúng như mong đợi | Đạt |
| Đổi ngày ở giao diện | Từ 00:00 đến 23:59:59.999 theo giờ Hà Nội, có độ lệch +07:00; chuỗi tìm bị cắt khoảng trắng; chuỗi dưới 2 ký tự bị bỏ | [3] [5] | Đúng như mong đợi | Đạt |
| Giao diện lịch sử chuyến đi: lọc ngày, loại xe và chuỗi tìm | Kết quả và tổng khớp các ca máy chủ; báo "Không có chuyến nào khớp bộ lọc" khi rỗng | Câu trả lời về lọc lịch sử [4] [5] | Chuỗi tìm và loại xe được gửi đúng; thông báo hiển thị | Đạt |

Tổng: 9 đạt, 0 không đạt, 0 chưa chạy [5].

## 3.4. Kết quả đối chiếu với đặc tả

Yêu cầu 1 (lọc theo khoảng ngày và loại xe): đạt, theo ca khoảng ngày, ca loại xe và ca ngày ở giao diện [5]. Yêu cầu 2 (tìm theo tên tuyến và tên ga, có giới hạn độ dài): đạt, theo ca tìm bốn trường và ca độ dài chuỗi [5]. Yêu cầu 3 (không đổi cấu trúc bảng, không lộ chuyến của người khác): đạt, theo ca chuyến của người khác [1] [5]. Kết luận chung của spec cho cả chức năng cải tạo giao diện ghi là chưa khớp vì các ca về ví và giao diện khác chưa đạt, còn riêng phần lọc lịch sử chuyến đi đạt [5].

## 3.5. Giới hạn

Rà soát mã nguồn ghi ba việc nhỏ chưa sửa [6].

- Loại xe metro được nhận diện bằng một số cứng. Loại xe buýt là mọi phương thức còn lại, nên nếu thêm phương thức thứ ba, chẳng hạn xe du lịch, bộ lọc buýt sẽ gom cả phương thức đó mà không báo [6].
- Hai nhánh lỗi 400 mới ghi vào nhật ký của máy chủ, chưa ghi vào nhật ký nghiệp vụ [6].
- Lớp truy vấn dữ liệu dùng một kiểu dữ liệu của lớp API. Rà soát chưa xác nhận dòng này có trước chức năng hay không [6].

Chưa có ca kiểm thử cho ký tự gạch chéo ngược trong chuỗi tìm [6].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Bộ lọc lịch sử chuyến | RideHistoryFilter | server/src/main/java/vn/unipass/domain/ride/RideHistoryFilter.java |
| Truy vấn dữ liệu chuyến | RideJdbcRepository | server/src/main/java/vn/unipass/repository/RideJdbcRepository.java |
| Dịch vụ lịch sử chuyến | RideHistoryServiceImpl | server/src/main/java/vn/unipass/service/impl/RideHistoryServiceImpl.java |
| Bộ kiểm thử máy chủ | RideHistoryFilterScenarioTest | server/src/test/java |
| Đổi ngày và chuỗi tìm ở giao diện | rideFilter | frontend (kiểm bằng rideFilter.test.ts) |
| Kiểm thử trình duyệt | trips-filters.spec.ts | frontend/e2e/trips-filters.spec.ts |

**Kết đoạn.** Chương này gồm cách triển khai bộ lọc, quy tắc ba tham số và lời gọi, bảng 9 ca đạt, đối chiếu ba yêu cầu, ba việc nhỏ chưa sửa và bảng tham chiếu mã nguồn.

## Tài liệu tham chiếu

[1] Bản đặc tả chức năng cải tạo giao diện màn hành khách và rà soát máy chủ, mục 1 (hiện trạng) và mục 4 (câu trả lời về phạm vi và lọc lịch sử chuyến). (`.vibe/UNI-80/SPECS.md`)
[2] Kế hoạch thực hiện của chức năng, mục 1 (các điều kiện cần chứng minh) và mục 3 (danh sách tệp). (`.vibe/UNI-80/PLAN.md`)
[3] Kết quả kiểm thử của chức năng, các ca về giao diện và hành vi đổi ngày. (`.vibe/UNI-80/TEST.md`)
[4] Bản đặc tả chức năng, mục 4, câu trả lời về lọc lịch sử chuyến đi (làm theo đề xuất: lọc ngày, loại xe và ô tìm tên tuyến hoặc ga). (`.vibe/UNI-80/SPECS.md`)
[5] Kết quả kiểm thử của chức năng, mục "Kết quả chạy" ngày 11/11/2026. (`.vibe/UNI-80/TEST.md`)
[6] Bản rà soát mã nguồn vòng 1 của chức năng, phát hiện mức nhỏ về loại xe, nhật ký lỗi và kiểu dữ liệu. (`.vibe/UNI-80/REVIEW.md`)
