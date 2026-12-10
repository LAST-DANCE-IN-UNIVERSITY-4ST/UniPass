Trạng thái dán: Chưa chạy test
Phân hệ / Module: Đo (Measure) - Tuấn Anh, phần cảnh báo gian lận và AI chống gian lận
Người phụ trách: Tuấn Anh
Mã Jira: UNI-97
Nguồn tham chiếu: .vibe/UNI-97/SPECS.md; .vibe/UNI-97/PLAN.md; docs/database/10-ai.md; docs/specs/tuan-anh/uni-97-huong-dan-tong-hop.md

# Chương 2 — Phân tích và thiết kế: UniPass Guard

Chương này mô tả ba lớp của hệ thống, dữ liệu, hai thuật toán, cách chia dữ liệu và chọn ngưỡng, vòng đời phiên bản model, phân quyền và các màn hình. Chương không có sơ đồ UML vì sơ đồ chưa được kiểm tra với mã nguồn và lược đồ.

## 2.1. Ba lớp của hệ thống

| Lớp | Việc | Chạy khi nào | Ai làm |
|---|---|---|---|
| 1. Luật cổng | Cho đi hoặc từ chối từng lượt quẹt | Ngay lúc quẹt | Máy chủ Spring Boot, không đổi trong chức năng này |
| 2. Chấm điểm AI | Cho mỗi thẻ một điểm rủi ro, tạo tối đa k cảnh báo kèm lý do | Theo lô, sau khi quẹt, khi nhân viên bấm "Chấm điểm ngay" | Spring Boot gom đặc trưng bằng SQL; dịch vụ FastAPI chỉ chấm điểm và huấn luyện [1][2] |
| 3. Con người và quản trị model | Duyệt cảnh báo, huấn luyện, thăng cấp phiên bản | Khi có người thao tác | Nhân viên, người huấn luyện AI, người duyệt model AI |

Bảng 2.1. Ba lớp. Dịch vụ FastAPI không đọc cơ sở dữ liệu và không đọc hay ghi tiền; máy chủ gọi nó qua địa chỉ cấu hình [3].

## 2.2. Yêu cầu chức năng

- Nhân viên có quyền duyệt cảnh báo: xem danh sách theo trạng thái, mở chi tiết và lý do, đổi trạng thái, bỏ qua nhiều cảnh báo một lần [2].
- Người huấn luyện AI: tạo dữ liệu mô phỏng, huấn luyện, huấn luyện lại, chấm điểm ngay.
- Người duyệt model AI: xem điều kiện, thăng cấp, quay lại phiên bản cũ.
- Tài khoản AI chỉ thấy các trang phục vụ việc của mình (màn Mô hình AI), không thấy tổng quan thẻ hay doanh thu [2].

## 2.3. Dữ liệu và bảy đặc trưng

Máy chủ Spring Boot là nơi duy nhất tính đặc trưng bằng SQL (một bộ dựng đặc trưng); FastAPI nhận các con số đã tính [2].

| Mã | Đặc trưng (tên trên màn hình) |
|---|---|
| F2 | Số thiết bị khác nhau trong 10 phút |
| F3 | Khoảng cách ngắn nhất giữa hai lượt quẹt (giây) |
| F4 | Tốc độ suy ra lớn nhất (km/h) |
| F5 | Số chuyến đang mở chồng nhau |
| F6 | Lần quẹt QR hết hạn trong 24 giờ (giả thuyết, câu Q45 a) |
| F7 | Lần quẹt bị từ chối trong 24 giờ |
| F12 | Lần quẹt lặp trong 24 giờ |

Bảng 2.2. Bảy đặc trưng [2]. Chưa có nguồn công bố nào xác nhận riêng cho các đặc trưng này của UniPass.

Cơ sở dữ liệu: migration V52 chỉ thêm, không xóa hay đổi tên [4]. `tblAiModelRegistry` thêm tám cột (loại huấn luyện, phiên bản cha, người huấn luyện, người duyệt, thời điểm duyệt, mã SHA-256 của tệp model, loại điểm, ngưỡng). Ba bảng mới: `tblFraudAlertRide` (cảnh báo và chuyến), `tblAiFeatureSnapshot` (đặc trưng đã dùng), `tblAiLabel` (nhãn mô phỏng, nhãn từ duyệt cảnh báo, nhãn mẫu ngẫu nhiên). Ba quyền mới `AI:FRAUD_REVIEW`, `AI:MODEL_TRAIN`, `AI:MODEL_PROMOTE`, hai vai trò mới `AI_TRAINER`, `AI_APPROVER` [4].

## 2.4. Hai thuật toán

- **Isolation Forest** (không cần nhãn): học dáng vẻ của thẻ bình thường. Điểm của một thẻ là thứ hạng so với nhóm thẻ bình thường dùng để tham chiếu, từ 0 đến 1. Điểm này không phải xác suất [2][5].
- **Random Forest** (học từ nhãn): học từ thẻ đã được gán nhãn gian lận hoặc bình thường, có trọng số lớp để lớp hiếm được coi trọng hơn (w = n ÷ (k × số mẫu của lớp)). Điểm là điểm của model, chưa hiệu chuẩn thành xác suất [2][5].

Tên thuật toán giữ nguyên tiếng Anh như trong tài liệu khoa học.

## 2.5. Chia dữ liệu và chọn ngưỡng

Mỗi thẻ là một dòng và chỉ ở một tập, nên không thể rò rỉ giữa các tập [2]. Chia phân tầng theo nhãn thành train 70%, validation 15%, test 15% (hạt giống 42). Dữ liệu mô phỏng: 6.800 thẻ bình thường và 200 thẻ gian lận [2].

- **Train** để model học. Kiểm chéo 5 phần chỉ chạy trong tập train để xem độ ổn định.
- **Validation** để chọn ngưỡng đánh giá τ\*, là ngưỡng làm chi phí 5 × (bỏ sót) + 1 × (báo nhầm) nhỏ nhất.
- **Test** chỉ để đo, dùng một lần. Các chỉ số: Precision, Recall, F1, F2, PR-AUC, Precision@k, ma trận nhầm lẫn, so với hai luật đơn giản (tốc độ và khoảng cách giữa hai lượt quẹt) [2][5].

Ngưỡng vận hành mỗi lần chấm: với model dạng thứ hạng, τ = 1 − k ÷ N (k = số ca nhân viên xem được mỗi lần, N = số thẻ được chấm), để chỉ k thẻ điểm cao nhất tạo cảnh báo. Với model dạng xác suất dùng ngưỡng τ\* đã lưu [2][6].

## 2.6. Vòng đời phiên bản và sáu cổng chất lượng

Huấn luyện hoặc huấn luyện lại tạo phiên bản ở giai đoạn **chạy song song**. Thăng cấp đưa phiên bản thành **đang chạy** và chuyển phiên bản cũ sang **đã thay thế**. Quay lại đưa một phiên bản đã thay thế về đang chạy. Mỗi mã model chỉ có một phiên bản đang chạy (chỉ mục duy nhất) [4].

Sáu cổng khi thăng cấp [2]:

| Cổng | Nội dung |
|---|---|
| QG1 | F2 không thấp hơn model đang chạy (bỏ qua khi chưa có model đang chạy) |
| QG2 | Recall không thấp hơn 0,80 |
| QG3 | Precision@k không thấp hơn 0,60 |
| QG4 | Chênh lệch tỷ lệ cảnh báo giữa các nhóm (bỏ qua khi chỉ có một nhóm) |
| QG5 | Đã chạy song song đủ số ngày quy định và không lỗi |
| QG6 | Người duyệt khác người huấn luyện |

Bảng 2.3. Sáu cổng. Phần "số ngày chạy song song" của QG5 đang được bỏ qua cho phiên bản đầu tiên vì chưa có model đang chạy để chạy song song cùng; **việc bỏ này đang chờ người phụ trách xác nhận (câu Q49)**.

## 2.6a. Tách theo phương tiện và nhà vận hành (04/12/2026)

Xe buýt và metro khác nhau về tốc độ và thời gian di chuyển, và mỗi phương tiện do một đội vận hành riêng, nên Guard chạy riêng cho từng phương tiện [2][8]:

- **Dữ liệu và model riêng.** Mỗi phương tiện có bộ dữ liệu mô phỏng, nhãn, model (một cho xe buýt, một cho metro), số ca tối đa k và trần tốc độ riêng. Công thức bảy đặc trưng không đổi, đầu vào được lọc theo phương tiện; lượt bị từ chối không có `RouteId` không tính vào F6, F7, F12.
- **Cảnh báo theo đơn vị.** Cảnh báo ghi `ModeId` và `OrganizationId` (nhà vận hành của chuyến `PRIMARY` mới nhất). Nhân viên một nhà vận hành chỉ thấy và duyệt cảnh báo của nhà mình; `REGULATOR` thấy và duyệt tất cả; hiện mở cảnh báo của nhà khác bị từ chối bằng mã 403, người phụ trách chưa chốt dùng 403 hay 404 [8].
- **Hai luật ngoài model.** Liên thông: hai lượt quẹt liền kề ở hai phương tiện khác nhau với tốc độ suy ra trên 80 km/h, gửi cho đơn vị của lượt thứ hai. Cấp thẻ: từ 5 lượt bị từ chối không có `RouteId` trong 15 phút hoặc 10 lượt trong 60 phút (tính cả biên), gửi cho `REGULATOR`. Điểm rủi ro 1,00000 và mức `MEDIUM` của hai luật là giá trị demo [2]. Một thẻ đang có cảnh báo mở cùng nguồn (cùng model hoặc cùng luật) không bị báo thêm, nhưng cảnh báo của nguồn khác vẫn được ghi [8].
- **Màn hình.** Trang Mô hình AI có hai thẻ Xe buýt và Metro; danh sách và chi tiết cảnh báo có dòng phương tiện.

Điểm chưa chốt của lát này, chờ người phụ trách trả lời [8]: (1) mã trả về khi xem cảnh báo ngoài phạm vi; (2) các vai trò kiểm toán, chăm sóc khách hàng và duyệt bước một đang có quyền xem cảnh báo nhưng thuộc trung tâm bù trừ, nên thấy danh sách rỗng; (3) cảnh báo do luật có được dùng làm nhãn huấn luyện không; (4) cảnh báo model không tìm được chuyến cùng phương tiện trong 24 giờ chỉ `REGULATOR` thấy; (5) mã trả về khi hai đơn vị cùng duyệt một cảnh báo cùng lúc.

Số ví dụ từng bước tính (bộ 20 thẻ chạy thật) nằm ở `docs/specs/tuan-anh/uni-97-huong-dan-cong-thuc-den-train.md`.

## 2.7. Màn hình

| Màn | Đường dẫn | Việc |
|---|---|---|
| Cảnh báo gian lận | `/fraud-alerts` | Lọc, xem lý do, đổi trạng thái, bỏ qua hàng loạt |
| Mô hình AI | `/ai-models` | Quy trình huấn luyện (chia tập, thanh tiến độ thật, công thức), việc tiếp theo, danh sách phiên bản |
| Chi tiết phiên bản | `/ai-models/guard/[số phiên bản]` | Tổng quan, hiệu năng, dữ liệu và đặc trưng, điều kiện thăng cấp, lịch sử |

Bảng 2.4. Màn hình. Trang chi tiết chia nhóm thông tin gần với trang phiên bản của ba hệ thống registry (SageMaker Model Registry, MLflow, Vertex AI Model Registry); các trang tài liệu của chúng không liệt kê đủ nhãn từng trường nên không thể nói giống từng chữ [7]. "Lịch sử" chỉ dựa trên bốn mốc thời gian có trong bảng registry, chưa có bảng ghi sự kiện riêng.

**Kết đoạn.** Chương này nêu ba lớp, bảy đặc trưng, hai thuật toán, cách chia 70/15/15 và chọn ngưỡng trên validation, sáu cổng thăng cấp và ba màn hình.

## Tài liệu tham chiếu

[1] Hướng dẫn tổng hợp UniPass Guard, mục 2 và 5. (docs/specs/tuan-anh/uni-97-huong-dan-tong-hop.md)

[2] Bảng câu hỏi và câu trả lời, Q5, Q9, Q12, Q13, Q27, Q34, Q39, Q43 đến Q47. (.vibe/UNI-97/SPECS.md)

[3] Quy ước kiến trúc: FastAPI là ngoại lệ duy nhất của ADR-0003, không đọc hay ghi tiền. (CLAUDE.md, mục Architecture)

[4] Thiết kế cơ sở dữ liệu nhóm AI, mục 4.1, 4.4, 4.9 và Nhật ký thay đổi thiết kế; migration V52. (docs/database/10-ai.md; server/src/main/resources/db/migration/V52__ai_guard.sql)

[5] Đề xuất AI UniPass Guard, mục 3.4 đến 3.7 (trọng số lớp, chỉ số, chi phí, điểm z), và hướng dẫn tổng hợp mục 6. (docs/specs/tuan-anh/de-xuat-ai-unipass-guard.md; docs/specs/tuan-anh/uni-97-huong-dan-tong-hop.md)

[6] Hướng dẫn tổng hợp UniPass Guard, mục 12.5 và 12.5.1. (docs/specs/tuan-anh/uni-97-huong-dan-tong-hop.md)

[7] Tài liệu chính thức: SageMaker Model Registry (model-registry-details), MLflow Model Registry, Vertex AI Model Registry (introduction, versioning), đọc ngày 02/12/2026. (.vibe/UNI-97/SESSION.md, mục Source search)

[8] Tách model và cảnh báo theo phương tiện, Q53 đến Q74; migration V54. (.vibe/UNI-97/SPECS.md mục 4.13; server/src/main/resources/db/migration/V54__ai_guard_by_mode.sql)
