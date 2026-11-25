Trạng thái dán: Chưa khớp spec
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-91
Nguồn tham chiếu: Bản đặc tả chức năng gợi ý hành trình (`.vibe/UNI-91/SPECS.md`), hướng dẫn làm chức năng AI gợi ý hành trình (`docs/specs/architecture/04-huong-dan-ai-goi-y-hanh-trinh.md`), hướng dẫn tích hợp gợi ý hành trình từ địa chỉ (`docs/specs/architecture/05-huong-dan-tich-hop-goi-y-hanh-trinh-tu-dia-chi.md`), thiết kế cơ sở dữ liệu nhóm AI (`docs/database/10-ai.md`)

# Chương 1 — Gợi ý hành trình cho hành khách

Chương này giải thích vì sao cần chức năng gợi ý hành trình, các quy định và căn cứ khoa học áp dụng, và phạm vi đã xây dựng.

## 1.1. Bài toán

Một hành khách muốn đi từ nơi mình đang đứng đến một địa chỉ bất kỳ ở Hà Nội thường không biết nên lên tuyến buýt nào, xuống đâu, có cần chuyển sang metro không và mất bao nhiêu tiền. Trước chức năng này, hệ thống đã có mạng lưới tuyến, trạm, bảng giá và ví, nhưng hành khách phải tự tra từng tuyến [1].

Chức năng gợi ý hành trình nhận điểm đi và điểm đến do hành khách chọn (một trạm, một địa chỉ gõ tay, một điểm trên bản đồ, hoặc vị trí hiện tại), tìm các hành trình bằng buýt và metro, tính cước chính xác từng chặng bằng công thức cước duy nhất của hệ thống, ước lượng thời gian, hướng dẫn từng bước và xếp hạng các hành trình [1][3].

Phần xếp hạng được làm thành một chức năng trí tuệ nhân tạo có thể trình bày: mô hình học từ dữ liệu, có nơi xem dữ liệu, huấn luyện lại, so sánh và chọn phiên bản đưa vào phục vụ. Trí tuệ nhân tạo chỉ sắp thứ tự các hành trình đã hợp lệ, không bao giờ tính hay ghi số tiền [2][5].

## 1.2. Căn cứ quy định và khoa học

Bảng 1.1. Quy định và căn cứ áp dụng cho gợi ý hành trình

| Nội dung | Giá trị hoặc quy tắc | Căn cứ |
|---|---|---|
| Khoảng đi bộ tìm trạm | 500 m, nếu không có trạm thì mở rộng đến 1.000 m, tối đa 7 trạm | [6] |
| Khoảng đi bộ giữa hai trạm khi chuyển tuyến | 200 m | [6] |
| Tốc độ đi bộ | 80 mét mỗi phút | [7] |
| Tốc độ phương tiện ước tính | Buýt 18 km/h, metro 35 km/h; thời gian chỉ là ước tính | [3] |
| Cước chặng | Một công thức cước ở máy chủ: buýt 3.000 đồng và 450 đồng mỗi km, metro 8.000 đồng và 850 đồng mỗi km | [4] |
| Miễn cước Vành đai 1 | Buýt trợ giá, lên và xuống đều trong Vành đai 1, từ 01/07/2026 đến 30/06/2027, trừ buýt du lịch | [4] |
| Thuật toán tìm đường | Tìm theo số lần lên xe, tối đa hai lần chuyển tuyến, kiểm lại bằng cách vét cạn | [8] |
| Xếp hạng | Mô hình lựa chọn rời rạc: hành khách chọn hành trình có độ hữu dụng cao nhất, một lần chuyển tuyến nặng bằng khoảng 14 đến 18 phút ngồi trên xe | [2][9] |
| Ranh giới của trí tuệ nhân tạo | Chỉ đề xuất và xếp hạng, không ghi số tiền, cước chỉ là một đặc trưng đầu vào | [2][5] |

Các số liệu cước đã khóa của dự án không đổi: metro ga 1 đến ga 2 là 8.595 đồng và ga 1 đến ga 12 là 18.625 đồng [4].

## 1.3. Phạm vi đã xây dựng

Đã xây dựng: tìm hành trình và tính cước; gợi ý với vé thời gian, miễn cước Vành đai 1 và cảnh báo ví thấp; trang tìm đường trên web; xếp hạng bằng mô hình học có phương án dự phòng; trang quản trị "Mô hình AI" với tập dữ liệu, huấn luyện bốn thuật toán, phiên bản, xem, sửa, xóa và đưa vào phục vụ [1].

Đã thiết kế, chưa xây dựng: màn hình trên ứng dụng di động, học từ lựa chọn thật của khách (cần bảng ghi lựa chọn và sự đồng ý cá nhân hóa), phương án chỉ đi bộ cho hai điểm rất gần nhau, và việc lưu bền các phiên bản ngoài vùng lưu của dịch vụ [1].

## Tài liệu tham chiếu

[1] Bản đặc tả chức năng gợi ý hành trình, `.vibe/UNI-91/SPECS.md`.
[2] Hướng dẫn làm chức năng AI gợi ý hành trình Bus và Metro, `docs/specs/architecture/04-huong-dan-ai-goi-y-hanh-trinh.md`.
[3] Hướng dẫn tích hợp gợi ý hành trình từ địa chỉ, `docs/specs/architecture/05-huong-dan-tich-hop-goi-y-hanh-trinh-tu-dia-chi.md`.
[4] Đánh giá và phạm vi thiết kế cơ sở dữ liệu, các số liệu đã khóa, `docs/database/00-danh-gia-va-pham-vi.md`.
[5] Thiết kế cơ sở dữ liệu nhóm AI, `docs/database/10-ai.md`.
[6] Quy chuẩn kỹ thuật quốc gia QCVN 01:2021/BXD, mục 2.9.3.3 (khoảng cách đi bộ đến trạm).
[7] NZ Transport Agency Waka Kotahi, Getting to and from public transport, bảng 1 (tốc độ đi bộ).
[8] Delling, Pajor, Werneck, Round-based public transit routing, Transportation Science, 2015.
[9] Ben-Akiva và Lerman, Discrete Choice Analysis, MIT Press, 1985; Jara-Díaz và cộng sự, Transport Policy, tập 125, 2022 (đã nêu trong tài liệu [2], chưa đọc toàn văn).
