Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-64
Nguồn tham chiếu: Đặc tả yêu cầu Chia doanh thu và duyệt [docs/specs/kien/srs-08-bu-tru.md]; Thiết kế cơ sở dữ liệu miền doanh thu và bù trừ, mục 3, 4.8 đến 4.14 và 9 [docs/database/08-revenue-clearing.md]; Đặc tả nhiệm vụ lược đồ bù trừ [.vibe/UNI-64/SPECS.md]; Kế hoạch cài đặt [.vibe/UNI-64/PLAN.md]

# Chương 2 — Phân tích và thiết kế lược đồ bù trừ

Chương này nêu các yêu cầu được đáp ứng ở mức dữ liệu, các luật khóa số kèm ví dụ, trạng thái của kỳ và sao kê, và các bảng cùng các thay đổi so với thiết kế gốc.

## 2.1. Tác nhân và yêu cầu

Nhiệm vụ không có ca sử dụng cho người dùng. Các tác nhân của phân hệ là người lập kỳ, kế toán nhà vận hành, người duyệt cấp 1, người duyệt cấp 2 và hệ thống [1]. Các yêu cầu dưới đây được đáp ứng ở mức dữ liệu.

Bảng 2.1. Yêu cầu đáp ứng ở mức dữ liệu

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| UP-CLR-01 | Lưu kỳ, dòng kỳ, sao kê, bằng chứng, cấu hình người duyệt và lượt duyệt; thêm hai bảng và các cột còn thiếu | Hệ thống | [2][3] |
| UP-CLR-08 | Sau khi duyệt, số của kỳ không sửa. Số của kỳ khóa từ lúc chờ duyệt; số của sao kê và dòng kỳ khóa ngay khi ghi | Người lập, người duyệt | [4][5] |
| UP-CLR-14 | Tính lại tạo version mới; sao kê và dòng kỳ không đổi số sau khi ghi, nên sửa số chỉ đi được bằng version mới | Người lập | [6][5] |
| UP-CLR-17 | Mỗi tháng một kỳ thường chưa bị hủy | Người lập | [7] |
| UP-CLR-20 | Version cũ giữ nguyên số, người, thời điểm và lý do; kỳ không hạ version | Kế toán nhà vận hành, người duyệt | [6][5] |
| Nhật ký duyệt | Dấu vết duyệt nằm ở bảng lượt duyệt và chỉ được thêm | Người duyệt | [8][5] |
| UP-CLR-28 (phần dữ liệu tạo sẵn) | Ba dòng cấu hình người duyệt | Người duyệt | [9][3] |
| UP-IAM-15 | Vai trò thứ 12, người duyệt trợ giá | Người duyệt cấp 2 | [10][3] |

Yêu cầu về hệ thống:
- Cột bắt buộc mới không có giá trị mặc định, để bước thay đổi cơ sở dữ liệu chạy được trên cơ sở dữ liệu trống [5].
- Mọi khóa ngoại mới có chỉ mục, kể cả hai cột người tạo và người sửa của bảng cấu hình người duyệt [3][5].
- Trigger của sao kê và dòng kỳ đọc kỳ bằng khóa chia sẻ, nên lệnh ghi sao kê hay dòng kỳ phải chờ giao dịch đang duyệt kỳ kết thúc [5].
- Chèn sao kê hay dòng kỳ cho kỳ không tồn tại thì khóa ngoại báo lỗi, không phải lỗi của trigger [5].
- Mật khẩu không nằm trong tệp thay đổi cơ sở dữ liệu: tài khoản người duyệt của Sở Tài chính dùng mật khẩu đọc từ cấu hình lúc tạo [3][10].

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Trong phần này, "kỳ đã khóa" là kỳ ở một trong ba trạng thái: đã duyệt, đang chi trả, đã đóng [5]. "Kỳ đang chờ duyệt" là kỳ chờ duyệt hoặc đã duyệt cấp 1 [5]. "Version cũ" là version nhỏ hơn version hiện tại của kỳ [5].

Kỳ đã khóa chỉ đổi được trạng thái, ghi chú và các cột theo dõi người sửa. Trạng thái chỉ đi tiếp theo thứ tự đã duyệt, đang chi trả, đã đóng. Kỳ đã khóa không xóa được [5].

Sao kê của kỳ đã khóa chỉ đổi được trạng thái, theo thứ tự: đã xác nhận sang chốt, chốt sang đã lên lịch chi, rồi đã chi hoặc chi một phần. Sao kê không xóa được và không quay về trạng thái nháp, đã xác nhận hay bị từ chối [5].

Dòng kỳ của kỳ đã khóa không sửa và không xóa [5]. Dòng kỳ không xóa được ở mọi trạng thái; sai thì tính lại thành version mới [5][11].

Không chèn thêm sao kê hay dòng kỳ vào kỳ đã khóa hoặc kỳ đang chờ duyệt, và không xóa sao kê hay dòng kỳ của kỳ đang chờ duyệt, để người duyệt sau thấy đúng bộ dòng mà người duyệt trước đã thấy [5].

Sao kê và dòng kỳ chỉ được chèn cho version hiện tại của kỳ [5]. Sao kê của version cũ chỉ được chuyển sang bị thay thế, không xóa; dòng kỳ của version cũ không sửa, không xóa [5][6]. Luật của version cũ được xét trước luật của kỳ đã khóa, nên sao kê version cũ của một kỳ đã khóa vẫn chuyển được sang bị thay thế mà không đổi số [5].

Ở mọi trạng thái, sao kê và dòng kỳ không đổi kỳ hay version của mình, và kỳ không giảm version [5].

Ở mọi trạng thái, số của sao kê và dòng kỳ không đổi sau khi ghi. Sao kê chỉ đổi trạng thái, người xác nhận, thời điểm xác nhận, ghi chú xác nhận và cột theo dõi. Dòng kỳ chỉ được gán sao kê một lần, khi cột này còn trống. Kỳ đang chờ duyệt chỉ đổi trạng thái, ghi chú và cột theo dõi [5].

Dòng kỳ chỉ được gán vào sao kê cùng kỳ, cùng version, cùng tổ chức với dòng đó [5].

Lượt duyệt chỉ được thêm: không sửa, không xóa [5]. Lượt duyệt từ chối phải có lý do, và mỗi dòng cấu hình người duyệt có tối đa một lượt đồng ý trên một version [12][9]. Sao kê đã xác nhận hoặc bị từ chối phải có người và thời điểm, và sao kê bị từ chối phải có lý do [3][11].

Bằng chứng chỉ nhận tệp PDF, PNG hoặc JPG, dung lượng lớn hơn 0 [5].

Ví dụ có số, về độ dài số hiệu sao kê. Số hiệu sao kê có dạng số hiệu kỳ, mã tổ chức và version, ví dụ CLR-20261001-001-TRANSERCO-V1, dài 29 ký tự; sao kê của Transerco ở version 11 dài 31 ký tự, vượt giới hạn cũ là 30 ký tự [13][5]. Vì vậy cột số hiệu sao kê được nới từ 30 lên 60 ký tự, và việc nới này được ghi vào nhật ký thay đổi thiết kế [5][11].

Ví dụ về luật khóa trong các ca kiểm thử: với kỳ ở trạng thái đã tính, tăng tổng doanh thu của sao kê đã xác nhận thêm 1 đồng bị cơ sở dữ liệu từ chối; sao kê chuyển từ nháp sang đã xác nhận kèm người và thời điểm thì được nhận [5][14].

## 2.3. Luồng xử lý

Trạng thái của kỳ theo máy trạng thái của đặc tả: nháp, đã tính, chờ duyệt, đã duyệt cấp 1, đã duyệt, đang chi trả, đã đóng [15]. Từ chờ duyệt hoặc đã duyệt cấp 1, kỳ có thể sang bị từ chối, rồi người lập tính lại thành version mới [15]. Kỳ chỉ sang đã duyệt cấp 1 khi mọi dòng cấu hình cấp 1 phải áp dụng đã có lượt đồng ý ở version hiện tại, và sang đã duyệt khi mọi dòng cấu hình cấp 2 phải áp dụng đã có lượt đồng ý [16].

Trigger của nhiệm vụ này chỉ giữ ba điểm của luồng đó [5]:
1. Kỳ đã duyệt chỉ đi tiếp sang đang chi trả rồi đã đóng.
2. Sao kê của kỳ đã khóa chỉ đi tiếp theo chuỗi đã xác nhận, chốt, đã lên lịch chi, đã chi hoặc chi một phần; sao kê version cũ chỉ sang bị thay thế.
3. Ngoài trạng thái, trigger giữ số: kỳ đang chờ duyệt không đổi số, kỳ không hạ version, sao kê và dòng kỳ không đổi số sau khi ghi.

Các bước chuyển còn lại, ví dụ từ đã tính sang chờ duyệt hay sang bị từ chối, do phần xử lý của các nhiệm vụ tính kỳ và duyệt kỳ kiểm [5][8].

Không có sơ đồ nào được vẽ cho nhiệm vụ này, nên các bước trên được viết thẳng từ đặc tả.

## 2.4. Dữ liệu liên quan

Các dữ kiện được lưu và quan hệ giữa chúng [3][11]:
- Kỳ bù trừ: một lần tính theo tháng, có loại, trạng thái, version hiện tại và tổng tiền. Mỗi tháng một kỳ thường chưa bị hủy [7].
- Sao kê nhà vận hành: bảng kê số tiền của một tổ chức trong một kỳ. Một kỳ có nhiều sao kê, mỗi tổ chức một sao kê cho mỗi version. Sao kê giữ thêm người xác nhận, thời điểm và ghi chú xác nhận [3].
- Dòng kỳ: từng khoản tiền theo tổ chức và loại doanh thu, thuộc một kỳ và một version. Mỗi dòng sau đó được gán vào một sao kê [3].
- Lượt duyệt: mỗi lượt gắn với một kỳ, một version và một dòng cấu hình người duyệt, ghi quyết định, lý do và thời điểm [3].
- Cấu hình người duyệt: mỗi dòng nêu cấp duyệt, vai trò phải có, loại tổ chức của người duyệt và điều kiện áp dụng (luôn áp dụng, hoặc chỉ khi kỳ có trợ giá). Có ba dòng tạo sẵn: cấp 1 do người duyệt của Trung tâm; cấp 2 do người duyệt của Sở Giao thông Vận tải; cấp 2 do người duyệt của Sở Tài chính, chỉ khi kỳ có trợ giá [3][9].
- Tệp bằng chứng: tệp đính kèm một sao kê khi từ chối, thuộc về version của sao kê, ghi tên tệp, loại, dung lượng, mã băm và người tải lên [3].
- Vai trò thứ 12 và tài khoản nhân viên thứ 17 của người duyệt trợ giá [3][10].

Không bảng hay cột nào bị xóa hoặc đổi tên. Các thay đổi so với thiết kế gốc, đã ghi ở thiết kế cơ sở dữ liệu miền doanh thu và bù trừ, nằm ở Bảng 2.2 [3][5].

Bảng 2.2. Thay đổi so với thiết kế gốc và lý do

| Thay đổi | Lý do | Căn cứ |
|---|---|---|
| Số hiệu sao kê nới từ 30 lên 60 ký tự | Số hiệu của version 11 dài 31 ký tự | [5][13] |
| Bảng cấu hình người duyệt có 5 cột theo dõi; bảng tệp bằng chứng có thời điểm tạo | Theo quy ước cột theo dõi của thiết kế cơ sở dữ liệu | [5] |
| Khóa ngoại ghép giữa lượt duyệt và dòng cấu hình theo cặp mã cấu hình và cấp duyệt | Cấp duyệt của lượt luôn khớp dòng cấu hình | [5] |
| Hai ràng buộc cho bằng chứng: dung lượng lớn hơn 0 và loại tệp là PDF, PNG hoặc JPG | Chặn tệp sai ngay ở cơ sở dữ liệu | [5] |
| Chỉ mục dòng kỳ cũ được thay bằng chỉ mục có thêm version | Theo thiết kế cơ sở dữ liệu của dòng kỳ | [5][11] |
| Sơ đồ quan hệ của thiết kế cơ sở dữ liệu thêm bảng tệp bằng chứng | Sơ đồ trước đó thiếu bảng này | [5] |
| Khóa bằng trigger: số của sao kê và dòng kỳ khóa ngay khi ghi, số của kỳ khóa từ lúc chờ duyệt (bản đầu chỉ khóa từ lúc đã duyệt) | Sửa số sau khi kế toán xác nhận hay sau cấp 1 làm người duyệt sau thấy số chưa từng thấy | [5] |
| Sao kê và dòng kỳ không đổi kỳ hay version; kỳ không hạ version | Không đưa dòng vào kỳ đã duyệt, không biến version cũ thành hiện tại | [5] |
| Lượt duyệt chỉ thêm | Nhật ký duyệt là dấu vết người duyệt | [5][8] |
| Kỳ đang chờ duyệt không nhận thêm, không bị xóa sao kê và dòng kỳ; dòng kỳ không xóa ở mọi trạng thái | Chèn hay xóa sau cấp 1 làm cấp 2 duyệt bộ dòng cấp 1 chưa thấy | [5][11] |
| Dòng kỳ chỉ gán vào sao kê cùng kỳ, version, tổ chức | Không để dòng của kỳ đang mở vào sao kê đã duyệt, đã bị thay thế hay của tổ chức khác | [5] |

## 2.5. Điểm chưa chốt

Điểm này chưa được chốt: cách ghi lý do khi hệ thống tự chuyển kỳ sang bị từ chối vì dữ liệu đầu vào đã đổi. Đặc tả để nhiệm vụ duyệt kỳ quyết định, và nhiệm vụ này không đụng tới [15][8].

**Kết đoạn.** Mục 2.1 đến 2.5 nêu yêu cầu ở mức dữ liệu, các luật khóa số và ví dụ độ dài số hiệu sao kê, trạng thái của kỳ và phần trigger giữ, các bảng cùng Bảng 2.2 về thay đổi so với thiết kế gốc, và một điểm chưa chốt.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu Chia doanh thu và duyệt (UP-SRS-08), bản 0.4, 04/11/2026, mục 1.3 (người dùng). (docs/specs/kien/srs-08-bu-tru.md)
[2] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-01, và mục 3.1 (dữ liệu và thay đổi so với bản trước của cơ sở dữ liệu).
[3] Đặc tả nhiệm vụ lược đồ bù trừ, mục 1.1 và 1.2 (các thay đổi cơ sở dữ liệu, dữ liệu tạo sẵn, seeder), phiên bản đã duyệt ngày 31/10/2026. (.vibe/UNI-64/SPECS.md)
[4] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-08 (số đã duyệt không sửa).
[5] Đặc tả nhiệm vụ lược đồ bù trừ, mục 4, các câu hỏi và câu trả lời của người phụ trách ngày 31/10/2026 về khóa số, version cũ, nhật ký duyệt, ràng buộc bằng chứng, độ dài số hiệu sao kê và kiểm thử. (.vibe/UNI-64/SPECS.md)
[6] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-14 và UP-CLR-20.
[7] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-17.
[8] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3.3 (máy trạng thái, dấu vết duyệt).
[9] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-28 (cấu hình người duyệt).
[10] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-15 và UP-IAM-17 (vai trò thứ 12, mật khẩu tài khoản tạo sẵn). (docs/specs/kien/srs-01-dang-nhap.md)
[11] Thiết kế cơ sở dữ liệu miền doanh thu và bù trừ (08-revenue-clearing), mục 3, 4.8 đến 4.14 và 9 (bất biến, nhật ký thay đổi thiết kế). (docs/database/08-revenue-clearing.md)
[12] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-22.
[13] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-23 (mẫu số hiệu kỳ và sao kê).
[14] Bản ghi kết quả kiểm thử lược đồ bù trừ, các ca kiểm tra khóa số. (.vibe/UNI-64/TEST.md)
[15] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3.3 (máy trạng thái).
[16] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-27 và UP-CLR-28.
