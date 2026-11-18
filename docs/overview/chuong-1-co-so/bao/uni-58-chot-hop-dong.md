Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-58
Nguồn tham chiếu: Bản đặc tả chức năng chốt hợp đồng liên module, thiết kế cơ sở dữ liệu nhóm mạng lưới và nhóm chuyến đi, đặc tả module Đo (`.vibe/UNI-58/SPECS.md`, `docs/database/`, `docs/specs/bao/`)

# Chương 1 — Chốt câu hỏi và hợp đồng giữa các module

Chương này giải thích vì sao module Đo cần chốt năm nhóm nghiệp vụ với hai module còn lại trước khi viết mã cho phần quẹt thẻ và chuyến đi, và các quyết định lấy từ tài liệu nào.

## 1.1. Bài toán

Hệ thống UniPass chia thành ba module: Thu (giá vé, ví, bán vé), Đo (tuyến, hành khách, quẹt thẻ, chuyến đi) và Chia & Duyệt (kỳ bù trừ, sao kê, duyệt hai cấp). Module Đo cung cấp cho hai module kia số lần lên xe và cự ly của từng chuyến, nên các module phải hiểu cùng một nghĩa cho cùng một hàm gọi [1].

Trước khi chốt, các điểm cần thống nhất nằm rải rác trong thiết kế cơ sở dữ liệu, bản hợp đồng giao diện giữa các module và bảng ghi chú nghiệp vụ Thu - Đo, và nhiều ô trả lời còn trống [1]. Có sáu chỗ hai tài liệu nói khác nhau. Ví dụ, thiết kế chuyến đi yêu cầu chụp nhà vận hành từ bảng tuyến - nhà vận hành, trong khi danh sách bảng được code ở giai đoạn đầu không có bảng đó [1].

Module Thu đã viết xong phần tạm giữ cước (hold) và hoàn cước (release) theo số thứ tự điểm dừng trên tuyến. Nếu module Đo nối sai chữ ký hàm hoặc gắn nhầm vùng miễn cước cho điểm lên mặc định, bài buýt 6 km và việc chống giữ cước hai lần sẽ sai mà không báo lỗi [1].

Chức năng này vì vậy chỉ chốt tài liệu và hợp đồng, không viết mã sản phẩm. Mọi câu trả lời được ghi lại và đối chiếu bằng một script đọc tài liệu [1].

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Các nhóm cần chốt và nguồn của từng nhóm

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Nhà vận hành trên chuyến | Chuyến chụp nhà vận hành của tuyến tại ngày đi; bảng tuyến - nhà vận hành đưa vào danh sách bảng cần code | [2] [3] |
| Thanh toán trong demo | Có trả theo lượt bằng ví cho buýt điện tử và metro; không có tiền mặt và không bán vé lượt tại quầy | [1] [4] |
| Cự ly khi thiếu tap-out | Buýt dùng ví: không hoàn, giữ nguyên số đã tạm giữ. Vé thời gian: demo không suy luận việc quên xuống | [1] [5] |
| Ngưỡng cảnh báo gian lận | Chưa gắn con số; cấm ghi cứng trong mã | [1] [6] |
| Trạng thái miễn phí trên chuyến | Chuyến miễn cước Vành đai 1 mang loại bao phủ "quyền miễn phí" và trạng thái cước "được miễn" | [1] [2] |

## 1.3. Mục tiêu của chức năng

1. Mỗi trong năm nhóm nghiệp vụ có một câu trả lời đã được người phụ trách duyệt, ghi vào tài liệu nguồn (mục 2.2 của chương 2 và mục 3.3 của chương 3) [1].
2. Hợp đồng giữa module Đo và hai module còn lại chỉ có một chữ ký và một nghĩa cho mỗi hàm gọi (mục 2.2) [1].
3. Việc tài liệu đích chứa các chuỗi đã chốt được kiểm bằng một script và có kết quả ghi lại (mục 3.3) [1].

## 1.4. Phạm vi và giới hạn

Đã xây dựng: các câu trả lời được ghi vào tài liệu đặc tả, thiết kế cơ sở dữ liệu và hợp đồng giao diện; một script đọc tài liệu để kiểm tra [1].

Đã thiết kế nhưng chưa xây dựng: mã cho mạng lưới, quẹt thẻ, chuyến đi và gian lận, thuộc các chức năng sau [1].

Điểm này chưa được chốt: con số ngưỡng của cảnh báo hai lần quẹt không thể đi kịp. Quyết định hiện tại là chưa gắn số [1].

**Kết đoạn.** Chương này nêu bài toán thống nhất hợp đồng giữa ba module, các nhóm quyết định cần chốt và nguồn của chúng, ba mục tiêu, và phạm vi chỉ gồm tài liệu và hợp đồng.

## Tài liệu tham chiếu

[1] Bản đặc tả chức năng "Chốt câu hỏi và hợp đồng liên module", mục 1 (hành vi) và mục 4 (câu hỏi và trả lời), duyệt ngày 30/10/2026. (`.vibe/UNI-58/SPECS.md`)
[2] Thiết kế cơ sở dữ liệu nhóm 07 "Sự kiện AFC và chuyến đi", mục A.3, B.1, B.5 và mục 4.3. (`docs/database/07-afc-events-rides.md`)
[3] Thiết kế cơ sở dữ liệu nhóm 02 "Tổ chức và mạng lưới", mục 6.1, và đánh giá phạm vi P0, mục 3, cập nhật ngày 30/10/2026. (`docs/database/02-organization-network.md`, `docs/database/00-danh-gia-va-pham-vi.md`)
[4] Quy tắc nghiệp vụ đã khóa của dự án, mục "Locked business rules" (buýt điện tử tạm giữ khi lên xe, hoàn phần thừa khi xuống). (`CLAUDE.md`)
[5] Đặc tả yêu cầu phần chuyến đi, mục 5.1. (`docs/specs/bao/srs-07-chuyen-di.md`)
[6] Đặc tả yêu cầu phần cảnh báo gian lận, mục 5.1. (`docs/specs/bao/srs-10b-canh-bao-gian-lan.md`)
