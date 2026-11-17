Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-49
Nguồn tham chiếu: Đặc tả nhiệm vụ trang chính sách, mục 6 [.vibe/UNI-49/SPECS.md]; Kế hoạch cài đặt [.vibe/UNI-49/PLAN.md]; Bản ghi kết quả kiểm thử [.vibe/UNI-49/TEST.md]

# Chương 3 — Cài đặt và thử nghiệm trang chính sách và quy định

Chương này nêu cách cài đặt trang chính sách, các thành phần giao diện, kết quả kiểm thử ngày 29/10/2026 và các giới hạn. Nhiệm vụ không có phần máy chủ [1].

## 3.1. Cách triển khai

Trang được cài đặt hoàn toàn ở phía giao diện, viết bằng Next.js (App Router) và TypeScript ở chế độ nghiêm ngặt, dùng Ant Design cho thẻ, bảng và nút lên đầu trang, Tailwind CSS với màu của hệ thống thiết kế, và hai từ điển vi và en [2]. Trang là một đường dẫn công khai trong nhóm trang xác thực, không bọc kiểm tra phiên đăng nhập và được dựng sẵn khi biên dịch [2][3].

Nội dung tách khỏi giao diện. Một tệp nội dung giữ 4 thẻ và 12 khối; mỗi khối chỉ có khóa tiêu đề, khóa các câu và khóa nguồn, còn chữ nằm trong hai từ điển [2]. Khối vé lượt bật thêm bảng ví dụ giá [2].

Thành phần trang gồm đầu trang nền xanh đậm (biểu trưng, tên UniPass, đổi ngôn ngữ), liên kết quay lại đăng nhập, tiêu đề, dòng ngày cập nhật, các thẻ điều khiển theo địa chỉ, và chân trang [2]. Chân trang là một thành phần dùng lại được, cùng màu với đầu trang, có bốn cột (biểu trưng, liên hệ, liên kết, văn bản áp dụng), dòng bản quyền và nút lên đầu trang; bố cục là 1 cột trên điện thoại, 2 cột từ 640 pixel và 4 cột từ 1024 pixel [2]. Liên kết "Chính sách và quy định" được gắn vào form đăng nhập và bước đầu của form đăng ký [2]. Liên kết ra ngoài trang mở trong thẻ mới với thuộc tính bảo mật cho liên kết ngoài [2].

Phía máy chủ và cơ sở dữ liệu không đổi: không có lời gọi, không có thay đổi cấu trúc dữ liệu [1].

## 3.2. Giao diện và giao tiếp

Bảng 3.1. Các trang của chức năng

| Đường dẫn | Màn hình | Nội dung |
|---|---|---|
| /policy | Trang chính sách | Đầu trang xanh đậm, tiêu đề "Chính sách và quy định", bốn thẻ; mỗi khối là một thẻ trắng viền mảnh, cuối khối có dòng nguồn; thẻ giá vé có bảng ví dụ giá; chân trang bốn cột; nút tròn lên đầu trang màu xanh [2][4] |
| /login và /register | Hai form hiện có | Có thêm liên kết "Chính sách và quy định" [2] |

Trang không gọi máy chủ nên chương này không có bảng lời gọi [1]. Ảnh chụp màn hình do người phụ trách chèn khi dán vào đồ án; spec không nêu ảnh nào.

## 3.3. Kiểm thử

Các ca kiểm thử được sinh từ đặc tả: 17 ca màn hình (T1 đến T17) và 3 nhóm ca đơn vị (U1 đến U3), chạy bằng Vitest và Testing Library [5]. Bản ghi kiểm thử ghi kết quả bước kiểm thử ngày 29/10/2026; spec không nêu hệ điều hành và phiên bản công cụ của lần chạy [5].

Bảng 3.2. Kết quả kiểm thử trang chính sách (chạy ngày 29/10/2026)

| Tình huống (mã ca) | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Mở trang bằng tiếng Việt (T1) | Bốn thẻ đúng thứ tự: liên thông, giá vé, miễn giảm, quy định; thẻ đầu đang mở | Câu trả lời về bố cục [1] | Đạt | Đạt |
| Đọc thẻ liên thông (T2) | Có tuyến 2A, tuyến 3.1, từ 01/09/2026; một tài khoản chỉ một thẻ đang hoạt động; mã QR đổi mỗi 30 giây | Đặc tả, nhóm A [6] | Đạt | Đạt |
| Đọc thẻ giá vé, công thức và ví dụ (T3) | Công thức xe buýt 3.000 đồng cộng 450 đồng mỗi km, metro 8.000 đồng cộng 850 đồng mỗi km; bảng ví dụ có 8.595 đồng, 18.625 đồng, 3.450 đồng, 4.000 đồng | Đặc tả, nhóm B; Quyết định 3316/QĐ-UBND, mục 2.3 và 4.1 [6][7] | Đạt | Đạt |
| Đọc thẻ giá vé, giữ và hoàn cước (T4) | Giữ cước đến cuối tuyến khi lên xe, hoàn phần thừa khi xuống, quên quẹt xuống thì không hoàn | Đặc tả, nhóm B [6] | Đạt | Đạt |
| Đọc thẻ giá vé, vé thời gian (T5) | Vé ngày 50.000 đồng, vé tuần 200.000 đồng, vé tháng 500.000 đồng hoặc 250.000 đồng; hạn tính từ lần dùng đầu | Đặc tả, nhóm B; Quyết định 3316/QĐ-UBND, Phụ lục IV [6][8] | Đạt | Đạt |
| Đọc thẻ miễn giảm (T6) | "Từ đủ 60 tuổi"; miễn cước trong Vành đai 1 từ 01/07/2026 đến 30/06/2027, trừ xe buýt du lịch | Đặc tả, nhóm C [6] | Đạt | Đạt |
| Đọc thẻ quy định (T7) | Có năm số hiệu văn bản; mật khẩu tối thiểu 8 ký tự; sai 5 lần thì khóa 15 phút | Đặc tả, nhóm D và E [6] | Đạt | Đạt |
| Kiểm tra ngày cập nhật và dòng nguồn (T8) | Dòng "Cập nhật 29/10/2026"; mỗi khối của thẻ đang mở có dòng "Nguồn:" | Câu trả lời về dòng cập nhật và nguồn [1] | Đạt | Đạt |
| Mở trang bằng tiếng Anh (T9) | Tên thẻ được dịch; số hiệu văn bản giữ nguyên | Câu trả lời về bản tiếng Anh [1] | Đạt | Đạt |
| Kiểm tra liên kết chính sách (T10) | Liên kết "Chính sách và quy định" trỏ đến trang chính sách | Câu trả lời về đường dẫn và tên liên kết [1] | Đạt | Đạt |
| Kiểm tra liên kết trong form đăng nhập và đăng ký (T11) | Mỗi form có liên kết tới trang chính sách | Câu trả lời về đường dẫn và tên liên kết [1] | Đạt | Đạt |
| Chạy lại test cũ của hai form (T12) | Vẫn đạt, không sửa | Đặc tả, mục 1.2 [6] | Đạt (trong bộ test 208 trên 208) | Đạt |
| Mở trang với máy chủ giả ghi lại cuộc gọi (T13) | Không có cuộc gọi nào | Câu trả lời về nguồn số tiền [1] | Đạt | Đạt |
| Kiểm tra chân trang, liên hệ (T14) | Có tên đơn vị, liên kết gọi điện và liên kết gửi email theo giá trị đã duyệt | Câu trả lời về cột liên hệ [1] | Đạt | Đạt |
| Kiểm tra chân trang, liên kết (T15) | Liên kết trang chính sách; liên kết ngoài mở thẻ mới; 5 dòng văn bản đều trỏ tới thẻ quy định; không có mạng xã hội | Câu trả lời về liên kết, văn bản áp dụng và mạng xã hội [1] | Đạt | Đạt |
| Mở trang với địa chỉ chỉ định thẻ quy định (T16) | Thẻ quy định đang mở | Câu trả lời về văn bản áp dụng [1] | Đạt | Đạt |
| Kiểm tra bản quyền và nút lên đầu trang (T17) | Có dòng bản quyền; nút lên đầu trang chỉ hiện khi đã cuộn | Câu trả lời về nút lên đầu trang [1] | Đạt (dòng bản quyền bằng Vitest; nút lên đầu trang do người phụ trách xem khi duyệt giao diện) | Đạt |
| Thứ tự thẻ trong dữ liệu nội dung (U1) | Liên thông, giá vé, miễn giảm, quy định | Câu trả lời về bố cục [1] | Đạt | Đạt |
| Mỗi nhóm có ít nhất một mục và một khóa nguồn (U2) | Có đủ | Câu trả lời về dòng nguồn [1] | Đạt | Đạt |
| Mỗi khóa nội dung có trong cả hai từ điển (U3) | Không khóa nào thiếu | Câu trả lời về bản tiếng Anh [1] | Đạt | Đạt |

Tổng kết: 17 ca màn hình và 3 nhóm ca đơn vị đạt; không ca nào không đạt hay chưa chạy. Bộ test mới có 23 ca giao diện và 75 ca đơn vị; cả bộ test của giao diện đạt 208 trên 208 trong 26 tệp [5].

Các kiểm tra tĩnh đều đạt: kiểm tra kiểu của TypeScript không lỗi, kiểm tra mã không lỗi, kiểm tra từ điển đạt với 276 khóa cho mỗi ngôn ngữ, kiểm tra màu theo bộ màu đạt cho 59 tệp, bản dựng thành công và trang chính sách là trang tĩnh [5].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1, bốn thẻ có dòng nguồn: đạt, theo T1, T2, T6, T7, T8 và U1, U2 [5].

Mục tiêu 2, số tiền trùng văn bản nguồn và không tự tính cước: đạt, theo T3, T5 và T13 [5].

Mục tiêu 3, mở được từ màn đăng nhập và đăng ký, có hai ngôn ngữ: đạt, theo T9, T10, T11 và U3 [5].

Bản ghi kiểm thử kết luận trang khớp đặc tả [5]. Hai điểm về Vành đai 1 và tên cơ quan duyệt ở mục 2.5 còn chờ người phụ trách quyết định.

## 3.5. Giới hạn

- Giá trên trang là chữ cố định. Khi cơ quan quản lý đổi giá, phải sửa tay hai từ điển; đặc tả đề xuất một nhiệm vụ sau để lấy giá hiện hành từ máy chủ, và không cần cho trình diễn [9].
- Trang không ghi nhận sự đồng ý điều khoản [1].
- Chân trang không ghi địa chỉ, vì người phụ trách chưa cung cấp địa chỉ nguyên văn [1].
- Nút lên đầu trang chỉ được người phụ trách xem bằng mắt; test tự động không kiểm nút này trong môi trường jsdom [5].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Trang chính sách | policy/page | frontend/src/app/(auth)/policy/page.tsx |
| Dữ liệu nội dung, thứ tự thẻ | policyContent, POLICY_TABS, FARE_EXAMPLE_KEYS, isPolicyTabKey | frontend/src/features/policy/policyContent.ts |
| Thành phần trang | PolicyPage | frontend/src/features/policy/components/PolicyPage.tsx |
| Liên kết "Chính sách và quy định" | PolicyLink | frontend/src/features/policy/components/PolicyLink.tsx |
| Chân trang dùng lại được | Footer | frontend/src/components/common/Footer.tsx |
| Từ điển ngôn ngữ (nhóm policy và footer) | vi.json, en.json | frontend/src/lib/i18n/dictionaries/ |
| Form đăng nhập và đăng ký gắn liên kết | LoginForm, RegisterForm | frontend/src/features/auth/components/ |

**Kết đoạn.** Mục 3.1 đến 3.6 nêu cách cài đặt trang chính sách và chân trang, màn hình, kết quả 17 ca màn hình cùng 3 nhóm ca đơn vị và các kiểm tra tĩnh, đối chiếu ba mục tiêu, các giới hạn và bảng tên trong mã.

## Tài liệu tham chiếu

[1] Đặc tả nhiệm vụ trang chính sách, mục 4, các câu hỏi đã duyệt ngày 29/10/2026 và mục 2 (ngoài phạm vi, không đổi máy chủ). (.vibe/UNI-49/SPECS.md)
[2] Kế hoạch cài đặt trang chính sách, mục về thành phần, trang và chân trang. (.vibe/UNI-49/PLAN.md)
[3] Đặc tả nhiệm vụ trang chính sách, mục 6, bảng đối chiếu với đặc tả (trang công khai, không kiểm phiên). (.vibe/UNI-49/SPECS.md)
[4] Đặc tả nhiệm vụ trang chính sách, mục 4, câu hỏi về bố cục, liên kết, màu chân trang và nút lên đầu trang. (.vibe/UNI-49/SPECS.md)
[5] Bản ghi kết quả kiểm thử trang chính sách, kết quả bước kiểm thử ngày 29/10/2026. (.vibe/UNI-49/TEST.md)
[6] Đặc tả nhiệm vụ trang chính sách, mục 1.1 (nội dung có nguồn, nhóm A đến E). (.vibe/UNI-49/SPECS.md)
[7] Quyết định 3316/QĐ-UBND, công thức vé lượt và bảng giá lượt. (docs/database/can-cu-qd-3316.md, mục 2.3 và 4.1)
[8] Quyết định 3316/QĐ-UBND, Phụ lục IV, giá vé đa phương thức. (docs/database/can-cu-qd-3316.md, mục 3.3)
[9] Đặc tả nhiệm vụ trang chính sách, mục 6.3, đề xuất bổ sung P1. (.vibe/UNI-49/SPECS.md)
