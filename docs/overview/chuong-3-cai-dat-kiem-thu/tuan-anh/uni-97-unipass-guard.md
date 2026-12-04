Trạng thái dán: Chưa khớp spec
Phân hệ / Module: Đo (Measure) - Tuấn Anh, phần cảnh báo gian lận và AI chống gian lận
Người phụ trách: Tuấn Anh
Mã Jira: UNI-97
Nguồn tham chiếu: .vibe/UNI-97/TEST.md (mục "Kết quả chạy"); .vibe/UNI-97/SPECS.md; docs/api/openapi.json

# Chương 3 — Cài đặt và kiểm thử: UniPass Guard

Chương này nêu cái đã cài đặt, cách kiểm thử, kết quả đã chạy và cái chưa chạy. Trạng thái là **chưa khớp spec** vì còn các ca chưa test (mục 3.4) và một câu hỏi phê duyệt chưa được trả lời (Q49).

## 3.1. Cài đặt

| Thành phần | Nội dung | Vị trí |
|---|---|---|
| Cơ sở dữ liệu | Migration V52: thêm cột, ba bảng, ba quyền, hai vai trò | `server/src/main/resources/db/migration/V52__ai_guard.sql` |
| Máy chủ Spring Boot | Dựng đặc trưng bằng SQL, chấm điểm theo lô, duyệt cảnh báo, vòng đời phiên bản, mô phỏng dữ liệu, máy tính thuần (`AlertThresholdCalculator`, `AlertSeverityCalculator`, `ImpliedSpeedCalculator`, `SpeedCeilingCalculator`, `QualityGateCalculator`) | `server/src/main/java/vn/unipass/` |
| Dịch vụ FastAPI | Huấn luyện, chấm điểm, độ đo, chia dữ liệu, tiến độ huấn luyện, lưu phiên bản kèm mã SHA-256 | `api/domain/guard_*.py`, `api/application/guard_*.py`, `api/app/routers/guard.py` |
| Giao diện | Màn duyệt cảnh báo, màn Mô hình AI (quy trình, danh sách), trang chi tiết phiên bản, menu theo quyền | `frontend/src/features/fraud/`, `frontend/src/features/aiModels/guard/` |
| Tài liệu API | Tạo từ máy chủ đang chạy, không sửa tay | `docs/api/` |

Bảng 3.1. Thành phần đã cài đặt

## 3.2. Cách kiểm thử

Giá trị mong đợi lấy từ bảng câu hỏi và đề xuất, không lấy từ kết quả chạy của mã [1]. Dịch vụ AI được thay bằng bản giả trong các test kịch bản của máy chủ, nên các test đó kiểm luật nghiệp vụ của máy chủ (ngưỡng, số cảnh báo, cổng thăng cấp, quyền) chứ không kiểm chất lượng model. Chất lượng model chỉ được kiểm ở phía Python, trên dữ liệu tổng hợp nhỏ.

## 3.3. Kết quả đã chạy (02/12/2026)

| Bộ chạy | Kết quả |
|---|---|
| Python (toàn bộ) | 80 đạt, trong đó 19 ca mới cho độ đo, chia dữ liệu, huấn luyện, huấn luyện lại, chấm điểm, file bị đổi [1] |
| Java, ba lớp mới | 19 đạt: tính tốc độ, trần tốc độ, ngưỡng 1 − k ÷ N, mức độ cảnh báo, sáu cổng; vòng đời phiên bản; chấm điểm và duyệt cảnh báo [1] |
| Java, bốn lớp cũ phải sửa | Đạt sau khi đổi số đếm (14 vai trò, 19 nhân viên, V52) và ca T8 của Bảo, vì quẹt lặp không còn sinh cảnh báo lúc quẹt (Q44 a) [1] |
| Java, toàn bộ | 1.514 ca; 2 lỗi do UNI-97 đã sửa; 7 lỗi còn ở ba lớp tính hành trình của UNI-95, không chạm vào mã đó, chưa kiểm trên nhánh gốc [1] |
| Frontend | 5 ca mới cho phần hiển thị và trạng thái cảnh báo, thêm ca phân quyền menu cho tài khoản AI; sáu ca có sẵn từ trước vẫn lỗi vì số mục menu lỗi thời [1] |

Bảng 3.2. Kết quả. Điểm đáng nêu: các cổng thăng cấp đúng chính xác tại ngưỡng (Recall 0,80 đạt và 0,79 rớt; Precision@k 0,60 đạt và 0,59 rớt); người huấn luyện không tự thăng cấp được; một mã model chỉ có một phiên bản đang chạy sau khi thăng cấp và quay lại.

## 3.3a. Kết quả lát cắt tách theo phương tiện (04/12/2026)

| Bộ chạy | Kết quả |
|---|---|
| Java, ba lớp tính thuần mới | 12 đạt: luật liên thông (U20), luật cấp thẻ gồm biên 15:00 và 60:00 (U21), phạm vi xem và duyệt cảnh báo (U22) [1] |
| Java, kịch bản Guard và lược đồ | Đạt (7/7 ca chấm điểm sau khi sửa lọc cảnh báo trùng theo model hoặc luật) sau khi đổi sang model theo phương tiện: chấm điểm theo từng phần, mô phỏng theo từng phương tiện, V54, ca duyệt của đơn vị khác bị 403 (T40 ý a) [1] |
| Python | 81 đạt, thêm ca chia 10.000 thẻ (U15b) [1] |
| Java, toàn bộ | 1.543 ca; 7 lỗi ở `NetworkDemoSeederTest` và `Uni95Journey*`, cùng nhóm đã ghi ở mục 3.3, không thuộc lát này [1] |

Bảng 3.2a. Kết quả lát tách phương tiện. Lát này đã tạo phiên bản đầu của mỗi phương tiện trong test bằng dịch vụ AI giả, chưa thử với dịch vụ AI thật.

Kết luận rà soát vòng một: không khớp spec. Chưa có test tự động cho T29 đến T39, T40 ý (b) và (c), T41 đến T44, U23, U24; các hàng này giữ trạng thái "Chưa test" trong bảng ca kiểm thử [1].

## 3.4. Chưa chạy hoặc chưa đầy đủ

- Lát tách phương tiện: hai câu hỏi phân quyền mức nghiêm trọng chưa có trả lời (mã trả về khi xem cảnh báo ngoài phạm vi; ba vai trò thuộc trung tâm bù trừ mất quyền xem) cùng ba câu khác (nhãn từ cảnh báo luật, cảnh báo thiếu đơn vị, duyệt đồng thời) [1].
- Chưa chạy trên trình duyệt thật, Playwright và `next build`.
- Các ca T1 và T5 chỉ chạy bản cỡ nhỏ (k = 5, N = 72); bản k = 20 chưa chạy. Số 0,9935 được kiểm ở mức máy tính thuần.
- Chưa có test cho T2, T3, T4, T6, T10, T16 qua HTTP, T20, T21, T24 đến T28.
- Số đo chất lượng model trên dữ liệu mô phỏng 6.800 + 200 thẻ chưa được ghi lại thành bảng trong tài liệu này; số trên màn hình đến từ lần huấn luyện của người dùng.
- Dữ liệu mô phỏng nên không suy ra hiệu quả thực tế. Với khoảng 30 thẻ gian lận mỗi tập validation và test, Recall tối đa khi chỉ báo 20 thẻ là 0,67, thấp hơn cổng 0,80 (xem chương 1).
- Câu Q49 (bỏ phần ngày chạy song song của cổng QG5 cho phiên bản đầu) chưa được người phụ trách trả lời.

**Kết đoạn.** Chương này nêu thành phần đã cài đặt, kết quả kiểm thử đã chạy, và danh sách cụ thể các phần chưa kiểm thử.

## Tài liệu tham chiếu

[1] Bảng ca kiểm thử và mục "Kết quả chạy". (.vibe/UNI-97/TEST.md)
