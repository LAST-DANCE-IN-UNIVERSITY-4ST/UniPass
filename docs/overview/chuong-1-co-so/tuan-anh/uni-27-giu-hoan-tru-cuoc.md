Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-27
Nguồn tham chiếu: đặc tả yêu cầu phần Ví và thẻ, thiết kế cơ sở dữ liệu phần tài khoản và ví, phần sự kiện thu soát vé và chuyến đi, bảng giao diện giữa các module (`docs/specs/tuan-anh/srs-05-vi.md`, `docs/database/05-account-wallet.md`, `docs/database/07-afc-events-rides.md`, `docs/specs/architecture/03-giao-dien-module.md`)

# Chương 1 — Giữ cước, hoàn phần thừa và trừ một lần

Phần này nói vì sao xe buýt điện tử tạm giữ cước đến cuối tuyến rồi hoàn phần thừa, vì sao quên quẹt xuống thì không hoàn, vì sao metro trả bằng ví chỉ trừ một lần, và phạm vi của chức năng.

## 1.1. Bài toán

Khi hành khách quẹt thẻ lên xe buýt, thiết bị trên xe chưa biết họ xuống ở đâu, nên chưa biết cước thực. Hệ thống phải bảo đảm ví đủ tiền cho trường hợp đi đến hết tuyến, và trả lại phần dư khi hành khách xuống sớm hơn [1][2].

Chức năng này cho module Đo (phần quẹt thẻ và chuyến đi, do Bảo phụ trách) ba thao tác trên ví: tạm giữ cước khi lên buýt, hoàn phần thừa khi xuống buýt, và trừ cước một lần cho metro. Mỗi thao tác là một dòng trong sổ cái chỉ ghi thêm [1][2].

## 1.2. Căn cứ pháp lý và quy định

Chức năng này không có căn cứ pháp lý riêng. Quy định đến từ đặc tả yêu cầu và thiết kế cơ sở dữ liệu.

Bảng 1.1. Quy định về giữ cước, hoàn phần thừa và trừ cước

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Tạm giữ khi lên buýt điện tử | Ghi một dòng trừ bằng cước từ điểm lên đến cuối tuyến; số dư nhỏ hơn khoản đó thì từ chối | [1] |
| Hoàn phần thừa khi xuống | Ghi một dòng cộng bằng phần thừa, bằng khoản giữ trừ cước thực từ điểm lên đến điểm xuống | [1][2] |
| Quên xuống | Không có dòng hoàn; khoản đã giữ là cước cuối | [1][2] |
| Metro trả bằng ví | Không tạm giữ lúc vào ga, chỉ kiểm tra số dư; lúc ra ga trừ một lần đúng cự ly từ ga vào đến ga ra | [1][3] |
| Số dư và sổ | Sau một cụm giữ và hoàn, số dư khớp tổng sổ | [1] |
| Cước điện tử | Không làm tròn lên nghìn | [3] |

Ví dụ kiểm tra đã chốt: buýt xuống ở 6 km, phần hoàn bằng khoản giữ trừ (3.000 + 450 × 6), tức trừ 5.700 đ. Khi người xuống quên quẹt, phần hoàn bằng 0 [1][3].

## 1.3. Mục tiêu của chức năng

1. Lên buýt điện tử giữ đúng cước đến cuối tuyến, và từ chối khi số dư nhỏ hơn khoản đó [1] (xem mục 3.3 chương 3).
2. Xuống buýt hoàn đúng phần thừa; cước thực bằng khoản giữ thì không ghi dòng nào [1][2] (xem mục 3.3).
3. Quên xuống thì không có dòng hoàn và khoản giữ nằm nguyên [1][2] (xem mục 3.3).
4. Metro trừ một lần đúng cước của cặp ga [1] (xem mục 3.3).
5. Gọi lặp lại không giữ, hoàn hay trừ hai lần [4] (xem mục 2.3 chương 2 và mục 3.3).
6. Số dư luôn khớp tổng sổ [1] (xem mục 3.3).

## 1.4. Phạm vi và giới hạn

Đã xây dựng: ba thao tác giữ, hoàn, trừ cho module Đo gọi trong cùng chương trình, kiểm tra trạng thái ví, chống ghi trùng và bản mặc định từ chối khi chưa có phần tra cự ly thật [4].

Đã thiết kế nhưng chưa xây dựng: bản thật của phần tra cự ly do Bảo cài; việc ghi số tiền giữ và hoàn lên bản ghi chuyến đi; công việc suy luận quên xuống; xử lý tiền mặt trên xe, vé thời gian, miễn cước vùng và đối tượng miễn vé [4]. Chức năng không có lời gọi qua HTTP [4].

Điểm này chưa được chốt: sàn số dư tối thiểu lúc quẹt lên. Ví chỉ kiểm số dư không nhỏ hơn khoản giữ, không áp dụng sàn nào khác; việc chặn thêm lúc quẹt lên thuộc module Đo [4].

**Kết đoạn.** Mục 1.1 đến 1.4 nêu bài toán giữ cước và hoàn phần thừa, sáu quy định, sáu mục tiêu, phạm vi đã làm và điểm chưa chốt về sàn số dư lúc quẹt lên.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Ví và thẻ, mã UP-SRS-05, yêu cầu UP-WAL-05, UP-WAL-06, UP-WAL-07 và mục 3.2, 4 (`docs/specs/tuan-anh/srs-05-vi.md`).
[2] Thiết kế cơ sở dữ liệu, tài khoản và ví, mục 6.1; sự kiện thu soát vé và chuyến đi, mục B.5 (`docs/database/05-account-wallet.md`, `docs/database/07-afc-events-rides.md`).
[3] Quy tắc nghiệp vụ đã chốt của dự án: cước điện tử không làm tròn, buýt điện tử giữ cước đến cuối tuyến, metro trả bằng ví trừ một lần khi ra ga (`CLAUDE.md`, mục Locked business rules).
[4] Bản đặc tả nhiệm vụ giữ, hoàn, trừ cước đã được duyệt ngày 28/10/2026, mục 1, 2 và các câu trả lời ở mục 4 của người phụ trách (`.vibe/UNI-27/SPECS.md`).
