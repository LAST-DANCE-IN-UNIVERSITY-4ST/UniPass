Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-24
Nguồn tham chiếu: Quyết định 3316/QĐ-UBND, đặc tả yêu cầu phần Giá vé, thiết kế cơ sở dữ liệu phần quy tắc giá và phần sự kiện thu soát vé (`docs/database/can-cu-qd-3316.md`, `docs/specs/tuan-anh/srs-04-gia.md`, `docs/database/04-fare-product-catalog.md`, `docs/database/07-afc-events-rides.md`)

# Chương 1 — Tính cước vé lượt từ bảng giá

Phần này nói vì sao cước vé lượt cần được tính từ bảng giá có ngày hiệu lực, công thức được dùng, cách xử lý số tiền lẻ, mục tiêu và phạm vi của chức năng.

## 1.1. Bài toán

Một chuyến buýt hoặc metro trả theo vé lượt phải ra một số tiền cụ thể ngay khi hành khách xuống. Số tiền đó phụ thuộc phương tiện, quãng đường, cách trả tiền và ngày đi, vì giá do văn bản của UBND Thành phố quy định và có thể đổi [1][2]. Nếu mã chương trình ghi cứng giá, mỗi lần đổi giá cần sửa và phát hành lại chương trình, còn chuyến đã đi có nguy cơ bị tính lại theo giá mới [3][4].

Chức năng này cho hệ thống một cách tính cước duy nhất: chọn dòng giá đang hiệu lực tại ngày đi, áp công thức bằng số nguyên và trả số tiền cùng mã dòng giá đã dùng. Phần chia doanh thu cũng lấy từ đây giá mở cửa và giá một km của từng phương thức [4].

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Quy định tính cước vé lượt

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Công thức | Cước bằng giá mở cửa cộng cự ly nhân giá một km | [1] |
| Xe buýt (kể cả BRT) | Giá mở cửa 3.000 đ, giá một km 450 đ | [1][5] |
| Đường sắt đô thị | Giá mở cửa 8.000 đ, giá một km 850 đ | [1] |
| Thanh toán điện tử | Cự ly từ điểm lên đến điểm xuống, không làm tròn lên nghìn | [1][2][6] |
| Tiền mặt | Cự ly từ điểm lên đến cuối tuyến (buýt) hoặc theo cặp ga (metro), làm tròn lên đến nghìn đồng | [1][2][6] |
| Đổi giá | Thêm dòng giá mới và đóng hiệu lực dòng cũ; chuyến đã lưu mã dòng giá cũ không bị tính lại | [2][3] |
| Số tiền | Là số nguyên đồng; số thực không được làm tròn mà bị từ chối | [7] |

Ba số kiểm chứng của dự án: metro ga 1 đến ga 2 tuyến 2A (0,7 km), thanh toán điện tử, là 8.595 đ; metro ga 1 đến ga 12 (12,5 km), điện tử, là 18.625 đ; buýt 1 km, tiền mặt, là 4.000 đ, vì 3.450 đ làm tròn lên [2][3].

Công thức được tính bằng phần nghìn đồng để tránh số thực: phần nghìn đồng bằng giá mở cửa nhân 1.000 cộng cự ly (mét) nhân giá một km, rồi chia 1.000 và làm tròn theo dòng giá [8]. Ví dụ metro 700 m cho 8.000 × 1.000 + 700 × 850 = 8.595.000 phần nghìn đồng, tức 8.595 đ [8].

Với thanh toán điện tử, phần lẻ dưới một đồng bị cắt bỏ: 3.555,3 đ thành 3.555 đ [9]. Kiểu làm tròn gần nhất (nửa lên) chưa được hỗ trợ và hệ thống báo lỗi, vì tài liệu chưa nêu quy tắc [9].

## 1.3. Mục tiêu của chức năng

1. Cước được tính từ dòng giá đang hiệu lực, không từ số ghi cứng [3] (xem mục 2.2 chương 2 và mục 3.3 chương 3).
2. Ba số kiểm chứng ra đúng 8.595 đ, 18.625 đ và 4.000 đ [2] (xem mục 3.3).
3. Điện tử không làm tròn lên nghìn, tiền mặt làm tròn lên nghìn [1] (xem mục 3.3).
4. Đổi giá không làm sai cước của ngày đi trước ngày đổi [3] (xem mục 3.3).
5. Không có dòng giá khớp thì báo lỗi, không trả 0 đ [9] (xem mục 3.3).

## 1.4. Phạm vi và giới hạn

Đã xây dựng: tính cước một chuyến, tra giá mở cửa và giá một km theo phương thức và ngày, tính lại cước theo một dòng giá đã lưu kể cả dòng đã đóng [9].

Đã thiết kế nhưng chưa xây dựng: màn hình quản trị đổi giá, mô phỏng điều chỉnh giá và bảng giá sinh sẵn theo cặp ga [4][9]. Chức năng nhận cự ly từ nơi gọi và không tự tính cự ly đến cuối tuyến [9]. Giá vé ngày, tuần, tháng thuộc chức năng khác [9].

**Kết đoạn.** Mục 1.1 đến 1.4 nêu bài toán tính cước từ bảng giá, bảy quy tắc cùng ba số kiểm chứng, năm mục tiêu và phạm vi đã làm.

## Tài liệu tham chiếu

[1] Quyết định 3316/QĐ-UBND ngày 27/06/2025 của UBND Thành phố Hà Nội, Phụ lục I mục 3.2.1 (`docs/database/can-cu-qd-3316.md`, mục 2.3).
[2] Đặc tả yêu cầu phần Giá vé, mã UP-SRS-04, các yêu cầu UP-FARE-03, UP-FARE-04, UP-FARE-06 và mục 5.1 (`docs/specs/tuan-anh/srs-04-gia.md`).
[3] Thiết kế cơ sở dữ liệu, quy tắc giá, sản phẩm vé và điều chỉnh giá, mục 1 và 3 (`docs/database/04-fare-product-catalog.md`).
[4] Thiết kế cơ sở dữ liệu, doanh thu và bù trừ, mục 1, trọng số chia doanh thu (`docs/database/08-revenue-clearing.md`).
[5] Thiết kế cơ sở dữ liệu, doanh thu và bù trừ, ví dụ tuyến BRT tính 3.000 + 450 đ/km (`docs/database/08-revenue-clearing.md`), và câu trả lời của người phụ trách ngày 27/10/2026 rằng BRT tính như buýt (`.vibe/UNI-24/SPECS.md`, mục 4).
[6] Quyết định 3316/QĐ-UBND, Phụ lục I mục 3.2.1 và Phụ lục III (`docs/database/can-cu-qd-3316.md`, mục 2.3 và 4).
[7] Quy tắc nghiệp vụ của dự án: tiền là số nguyên đồng, số thực bị từ chối (`CLAUDE.md`), và đặc tả yêu cầu phần Giá vé, mục 3.2 (`docs/specs/tuan-anh/srs-04-gia.md`).
[8] Thiết kế cơ sở dữ liệu, sự kiện thu soát vé và chuyến đi, mục 4.4 C (`docs/database/07-afc-events-rides.md`).
[9] Bản đặc tả nhiệm vụ tính cước đã được duyệt ngày 27/10/2026, mục 1, 2 và các câu trả lời ở mục 4 của người phụ trách (`.vibe/UNI-24/SPECS.md`).
