# TEST — UNI-95

Kỳ vọng chép từ `docs/specs/architecture/05` §3A.9 và `06`. Cột Result điền ở bước 4.

| Id | Ca | Kỳ vọng (nguồn) | Test | Result |
|---|---|---|---|---|
| A1 | 21,0300 → 21,0320 cùng kinh độ 105,85 | 222 m, 3 phút (06 A1) | `Uni95JourneyDocsExercisesTest` | |
| A2 | (21,0285; 105,8542) → (21,0245; 105,8412) | 1.421 m, 18 phút (06 A2) | cùng lớp | |
| A3 | 9 trạm quanh O, 500 m, tối đa 7 | S1 108, S2 192, S3 218, S4 312, S6 390, S5 397, S7 414 m; 1,2,3,4,5,5,5 phút (06 A3) | cùng lớp | |
| A4 | Vùng thưa: T1..T4 | T1 600 m 8 phút, T2 728 m 9 phút, không T3 T4 (06 A4) | cùng lớp | |
| A5 | Hai trạm cùng khoảng cách | B07 trước B12 (06 A5) | cùng lớp | |
| A6 | 500,38 m | Vào bán kính 500 m (06 A6) | cùng lớp | |
| B1 | Bus 3.000 m | 4.350 (06 B1) | cùng lớp | |
| B2 | Metro 8.000 m | 14.800 (06 B2) | cùng lớp | |
| B3 | Metro 700 m, 12.500 m | 8.595; 18.625 (06 B3, `CLAUDE.md`) | cùng lớp | |
| B4 | Bus 2.345 m ví | 4.055 (06 B4) | cùng lớp | |
| B5 | Bus 1 km | điện tử 3.450; tiền mặt 4.000 (06 B5, `CLAUDE.md`) | cùng lớp | |
| B6 | Bus 3.000 m + metro 8.000 m | 19.150, không giảm (06 B6, Q7 của UNI-91) | cùng lớp | |
| C1/G1 | Mạng C1: A→D bằng R3 thẳng và R1+R2 | J1: cước 19.150, 1 chuyển; J2: cước 7.050, 0 chuyển; Pareto giữ cả hai (06 C1, G1, D3). Giờ cụ thể: không áp dụng (Q6 A) | cùng lớp | |
| C2 | Chuyển tuyến bằng đi bộ 300 m | 4 phút, 1 chuyển (06 C2). Bán kính chuyển tuyến của UNI-91 là 200 m (Q5): ghi nếu lệch | cùng lớp | |
| C3 | `maxTransfers` 2 và 1 | 2: có cách 0 và 2 chuyển; 1: chỉ cách 0 chuyển (06 C3) | cùng lớp | |
| C4 | Lỡ chuyến | Không áp dụng (mã dùng giãn cách, Q6 A) | — | không áp dụng |
| C5 | Tư duy | Không có ca | — | không áp dụng |
| D1 | Bảy cách đi | Loại P6, P7; giữ P1, P4, P5 và P2 (06 D1). P3 trùng ba số với P2: mã chỉ giữ một (Q5 A) | cùng lớp | |
| D2 | Hai cách giống hệt | Mã giữ một cách (Q5 A, UNI-91 1.14) | cùng lớp | |
| G2 | Vét cạn 300 mạng, theo (thời gian, số lần lên xe) | Planner và vét cạn cho cùng thời gian nhanh nhất cho mỗi số lần lên xe và mỗi trạm đến, `maxTransfers` 0..3 (06 §8, 04 §10.2) | `Uni95JourneyOracleTest` | |
| G3 | Vét cạn 300 mạng, thêm chiều cước (Q4 B) | Mỗi hành trình planner có thật trong vét cạn; số mạng planner thiếu hành trình Pareto theo cước: ghi lại, không là lỗi test | cùng lớp | |
| E1 | Hai cách, ba yếu tố | P(J2) 0,64 (06 E1) | `Uni95JourneyRankingDocsTest` | |
| E2 | Có vé tháng | P(J1) 0,657 (06 E2) | cùng lớp | |
| E3 | Ba cách, bốn loại khách | 0,196/0,576/0,228; 0,076/0,752/0,171; 0,442/0,369/0,190; 0,402/0,353/0,244 (06 E3, 05 §3A.9) | cùng lớp | |
| E4 | Độ nhạy ±30% | B đứng đầu ở mọi dòng (06 E4) | cùng lớp | |
| E5 | Bài của Lan | U −4,105 và −3,485, P 0,35 và 0,65; vé: −2,190 và −2,780, P 0,643 (06 E5) | cùng lớp | |
| F1 | Câu giải thích | 12.100 đồng, 1 lần chuyển, 23 phút (06 F1) | cùng lớp | |
| H1 | Số đo | Top-1 0,40; MRR 0,607; NDCG@3 0,626 (06 H1) | cùng lớp | |
| E3M | Bốn loại khách E3 qua `JourneyScoreCalculator` với hệ số UNI-91 | Hạng đầu B, B, A, A như 06 E3 (Q7 C). Lệch ghi là phát hiện | cùng lớp | |

Chạy test thật ở bước 4. Test đỏ vì mã lệch docs thì ghi vào REVIEW, không sửa cột Kỳ vọng.

## Kết quả chạy (17/11/2026)

Lệnh: `cd server && bash mvnw -o -q test -Dtest='Uni95*Test'` (lớp thuần, không Postgres). `./mvnw` không có quyền thực thi trên máy này nên gọi qua `bash mvnw`. Mã production không đổi: một sửa tạm một dòng ở `JourneyPlanner` để kiểm giả thuyết đã hoàn tác, `git status` chỉ còn file mới.

Tổng: 42 ca, 35 đạt, **7 đỏ**. Cả 7 đỏ là mã hoặc docs lệch nhau, không sửa kỳ vọng.

| Id | Kết quả | Ghi chú |
|---|---|---|
| A1, A5, A6 | Đạt | |
| A2 | **Đỏ** | mã 1.420 m, docs 1.421 m (làm tròn xuống theo Q23) |
| A3 | **Đỏ** | S5 396 m, docs 397 m (cùng lý do) |
| A4 | **Đỏ** | T2 727 m, docs 728 m (cùng lý do) |
| B1 đến B6 | Đạt | 8.595, 18.625, 4.000 khớp |
| C1, G1, D3 (phần không phụ thuộc lịch) | Đạt | J1 19.150 và 1 chuyển, J2 7.050 và 0 chuyển, Pareto giữ cả hai |
| C2 | Đạt ở bán kính 300 m; ở cấu hình 200 m (Q5) không tìm thấy hành trình | docs C2 đi bộ 300 m, UNI-91 chỉ nối trạm ≤ 200 m |
| C3 | Đạt | |
| C4, C5 | Không áp dụng | |
| D1, D2 | Đạt theo Q5 A | mã gộp P3 vào P2 |
| G2 (vét cạn, thời gian nhanh nhất theo số lần lên xe) | **Đỏ** | 23 lượt (mạng × maxTransfers) lệch trong 300 mạng; nguyên nhân: chữ ký trùng (REVIEW F1). Sửa tạm một dòng thì về 0 |
| G3 (vét cạn, thêm cước) | Đạt (không có hành trình planner nào ngoài vét cạn) | 19 trên 141 mạng thiếu một hành trình Pareto theo cước ở `maxTransfers` 2 (REVIEW F2) |
| E1 đến E5, F1, H1 | Đạt | số học của docs đúng |
| E3M | Đạt 2 trên 4 | Nhanh nhất và có vé: mã chọn B, docs chọn A (REVIEW F3) |
| Ca tái hiện chữ ký trùng | **Đỏ** | kỳ vọng 10 phút, mã trả 12 |
