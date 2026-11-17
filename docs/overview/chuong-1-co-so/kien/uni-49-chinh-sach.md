Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-49
Nguồn tham chiếu: Quyết định 3316/QĐ-UBND và Quyết định 3553/QĐ-UBND [docs/database/can-cu-qd-3316.md]; Quyết định 3680/QĐ-UBND [docs/database/can-cu-qd-3680.md]; Đặc tả nhiệm vụ trang chính sách [.vibe/UNI-49/SPECS.md]; Đánh giá và phạm vi cơ sở dữ liệu [docs/database/00-danh-gia-va-pham-vi.md]; Đặc tả yêu cầu Đăng nhập và phân quyền [docs/specs/kien/srs-01-dang-nhap.md]

# Chương 1 — Trang chính sách và quy định của vé liên thông

Chương này nêu vì sao hành khách cần một trang tập hợp quy định của vé liên thông, các quy định mà trang trích, mục tiêu cần kiểm và phạm vi đã làm.

## 1.1. Bài toán

Quy định về vé liên thông xe buýt và metro ở Hà Nội nằm trong nhiều văn bản. Quyết định 3316/QĐ-UBND ngày 27/06/2025 ban hành phương án vé liên thông, và Quyết định 3553/QĐ-UBND ngày 30/06/2025 đính chính bảng giá metro [1]. Nghị quyết 07/2019/NQ-HĐND ngày 10/07/2019 và Quyết định 5290/QĐ-UBND ngày 09/10/2024 quy định đối tượng miễn và giảm vé [3]. Quyết định 3680/QĐ-UBND ngày 16/07/2024 quy định hệ thống thu soát vé tự động (AFC) liên thông [4]. Thông báo ngày 28/08/2026 của Trung tâm Quản lý và Điều hành giao thông thành phố áp dụng vé điện tử liên thông từ 01/09/2026 [5].

Hành khách muốn biết một chuyến đi tốn bao nhiêu, ai được miễn vé hay mật khẩu cần đạt điều gì thì phải tìm ở nhiều văn bản khác nhau. Chức năng này gom các nội dung đó vào một trang công khai, mở được trước khi đăng nhập, chia theo chủ đề và ghi nguồn văn bản dưới mỗi khối [6][7].

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Quy định mà trang chính sách trích và nguồn của từng quy định

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Phạm vi vé liên thông | Dùng cho xe buýt có trợ giá và đường sắt đô thị; xe đạp công cộng và taxi chưa áp dụng. Từ 01/09/2026, vé đa phương thức theo thời gian và vé miễn phí dùng trên toàn bộ xe buýt có trợ giá và hai tuyến metro 2A và 3.1 | Quyết định 3316/QĐ-UBND, mục phạm vi; thông báo ngày 28/08/2026 [1][5] |
| Một tài khoản, một thẻ | Mỗi thẻ vé liên thông có một tài khoản; một tài khoản chỉ có một thẻ ảo hoặc thẻ vật lý đang hoạt động | Quyết định 3680/QĐ-UBND, Điều 2.8 [4]; đánh giá và phạm vi cơ sở dữ liệu, mục 1 [8] |
| Công thức vé lượt | Giá mở cửa cộng cự ly nhân giá mỗi km: xe buýt 3.000 đồng cộng 450 đồng mỗi km, metro 8.000 đồng cộng 850 đồng mỗi km | Quyết định 3316/QĐ-UBND, mục công thức vé lượt [2] |
| Làm tròn | Thanh toán điện tử tính đúng cự ly, không làm tròn; tiền mặt làm tròn lên nghìn đồng | Quyết định 3316/QĐ-UBND, mục công thức vé lượt [2] |
| Tạm giữ và hoàn cước xe buýt | Trả bằng ví thì lên xe tạm giữ cước đến cuối tuyến, xuống xe hoàn phần thừa; quên quẹt xuống thì không hoàn | Đánh giá và phạm vi cơ sở dữ liệu, mục 1 [8]; quy tắc nghiệp vụ đã khóa của dự án [9] |
| Giá vé đa phương thức | Vé ngày 50.000 đồng, vé tuần 200.000 đồng, vé tháng 500.000 đồng (phổ thông) hoặc 250.000 đồng (ưu tiên) | Quyết định 3316/QĐ-UBND, Phụ lục IV [10] |
| Miễn vé | Người có công, người khuyết tật, người cao tuổi từ đủ 60 tuổi, trẻ em dưới 6 tuổi, nhân khẩu hộ nghèo | Quyết định 3316/QĐ-UBND, mục đối tượng miễn và giảm [3] |
| Giảm 50% vé tháng | Học sinh phổ thông; sinh viên đại học, cao đẳng, trung cấp, dạy nghề (không kể hệ vừa học vừa làm); công nhân khu công nghiệp | Quyết định 3316/QĐ-UBND, mục đối tượng miễn và giảm [3] |
| Mật khẩu và khóa tài khoản | Mật khẩu từ 8 ký tự, đủ chữ hoa, chữ thường, chữ số, ký tự đặc biệt; sai 5 lần thì khóa 15 phút | Yêu cầu UP-IAM-28 và UP-IAM-12 [11] |

## 1.3. Mục tiêu của chức năng

1. Trang công khai chia thành bốn thẻ (liên thông, giá vé, miễn giảm, quy định), mỗi khối có dòng nguồn văn bản [6][7]. Kết quả ở mục 3.3 và 3.4.
2. Mọi số tiền trên trang trùng văn bản nguồn, và trang không tự tính cước [6][7]. Kết quả ở mục 3.3 và 3.4.
3. Trang mở được từ màn đăng nhập và màn đăng ký, có hai ngôn ngữ vi và en [6][7]. Kết quả ở mục 3.3 và 3.4.

## 1.4. Phạm vi và giới hạn

Đã xây dựng:
- Trang công khai chỉ để đọc, với bốn thẻ và chân trang có thông tin liên hệ, các liên kết và danh sách văn bản áp dụng [7].
- Liên kết từ màn đăng nhập và màn đăng ký tới trang [7].

Đã thiết kế nhưng chưa xây dựng:
- Việc ghi nhận hành khách đồng ý điều khoản vào cơ sở dữ liệu. Bảng lưu sự đồng ý nằm ngoài danh sách bảng của đợt này [6][7].
- Ô thử tính cước gọi máy chủ. Người phụ trách chọn không làm [7].
- Việc lấy giá hiện hành từ máy chủ. Giá trên trang là chữ cố định trích từ văn bản, nên khi cơ quan quản lý đổi giá phải sửa chữ trong hai từ điển [7][12].

**Kết đoạn.** Mục 1.1 đến 1.4 nêu các văn bản quy định vé liên thông, chín quy định mà trang trích ở Bảng 1.1, ba mục tiêu cần kiểm và phạm vi đã xây dựng hay chưa xây dựng.

## Tài liệu tham chiếu

[1] Quyết định 3316/QĐ-UBND ngày 27/06/2025 của UBND thành phố Hà Nội về phương án vé liên thông đa phương thức, đính chính bởi Quyết định 3553/QĐ-UBND ngày 30/06/2025, và phần phạm vi bài toán của tài liệu căn cứ. (docs/database/can-cu-qd-3316.md, mục Phạm vi và mục 1, mục 2.1)
[2] Quyết định 3316/QĐ-UBND, công thức vé lượt, và giá lượt metro 2A điện tử và tiền mặt. (docs/database/can-cu-qd-3316.md, mục 2.3)
[3] Quyết định 3316/QĐ-UBND, đối tượng miễn và giảm theo Nghị quyết 07/2019/NQ-HĐND và Quyết định 5290/QĐ-UBND. (docs/database/can-cu-qd-3316.md, mục 2.5)
[4] Quyết định 3680/QĐ-UBND ngày 16/07/2024 của UBND thành phố Hà Nội, Quy định về hệ thống thu soát vé tự động liên thông, Điều 2.8 và Điều 15. (docs/database/can-cu-qd-3680.md)
[5] Thông báo triển khai ngày 28/08/2026 của Trung tâm Quản lý và Điều hành giao thông thành phố, phạm vi và ngày áp dụng. (docs/database/can-cu-qd-3316.md, mục 5.1)
[6] Đặc tả nhiệm vụ trang chính sách, mục 1.1 (nội dung có nguồn, nhóm A đến E) và mục 2 (ngoài phạm vi). (.vibe/UNI-49/SPECS.md)
[7] Đặc tả nhiệm vụ trang chính sách, mục 4, các câu hỏi đã duyệt ngày 29/10/2026 về loại trang, bố cục, nguồn số liệu, ví dụ số, liên kết và chân trang. (.vibe/UNI-49/SPECS.md)
[8] Đánh giá và phạm vi cơ sở dữ liệu, mục 1 (một tài khoản một thẻ, tạm giữ và hoàn cước). (docs/database/00-danh-gia-va-pham-vi.md)
[9] Quy tắc nghiệp vụ đã khóa của dự án UniPass, mục Locked business rules (tạm giữ và hoàn cước xe buýt điện tử). (CLAUDE.md)
[10] Quyết định 3316/QĐ-UBND, Phụ lục IV, giá vé đa phương thức. (docs/database/can-cu-qd-3316.md, mục 3.3)
[11] Đặc tả yêu cầu Đăng nhập và phân quyền (UP-SRS-01), bản 0.5, 23/10/2026, mục 3, yêu cầu UP-IAM-28 và UP-IAM-12. (docs/specs/kien/srs-01-dang-nhap.md)
[12] Đặc tả nhiệm vụ trang chính sách, mục 6.3, đề xuất bổ sung về giá lấy từ máy chủ. (.vibe/UNI-49/SPECS.md)
