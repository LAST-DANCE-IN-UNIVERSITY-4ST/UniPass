Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-37
Nguồn tham chiếu: `.vibe/UNI-37/SPECS.md`, `docs/database/10-ai.md`, `docs/specs/tuan-anh/srs-10a-goi-y-ve.md`

# Chương 1 — Gợi ý gói vé rẻ hơn

## 1.1. Khảo sát các hệ thống liên quan

### 1.1.1. Trong nước

Chưa có hệ thống vé liên thông trong nước nào tự động gợi ý đổi gói vé dựa trên lịch sử đi lại thật của hành khách.

### 1.1.2. Quốc tế

**Transport for London (TfL) — fare capping:** cộng dồn tiền trả theo lượt mỗi ngày/tuần của một thẻ, tự áp mức phí thấp hơn giữa trả-theo-lượt và một "cap" nếu trả theo lượt vượt mức đó. **Rate-plan recommender viễn thông** (Virgin Mobile, Telenor và các bằng sáng chế Mỹ US8005726, US6631185): lấy lịch sử dùng, tính lại chi phí theo mỗi gói đang bán, gợi ý gói rẻ nhất mà vẫn đủ nhu cầu. Chi tiết, nguồn: `docs/specs/tuan-anh/uni-37-kien-thuc-goi-y-ve.md`.

## 1.2. Mô tả bài toán

Hệ thống đọc lịch sử chuyến thật của một tài khoản trong 30 ngày, tính lại chi phí nếu khách chỉ mua vé lượt (Baseline), so với giá ba gói vé thời gian đang bán (đã quy đổi theo đúng cửa sổ 30 ngày), và ghi một gợi ý nếu có gói rẻ hơn. Không tính, không ghi, không đổi bất kỳ số tiền hay dòng sổ nào — chỉ đọc và ghi một bảng riêng (`tblTicketRecommendation`).

## 1.3. Tính cấp thiết

Khuyến khích hành khách dùng vé liên thông (ngày/tuần/tháng) thay vì trả theo lượt lặp lại, đúng mục tiêu ABT của đồ án, và là một ứng dụng AI thật trong hệ thống (không phải chỉ thiết kế trên giấy) — yêu cầu của hội đồng bảo vệ.

## 1.4. Công nghệ

- **Server (Spring Boot)**: rule tất định tính Baseline/giá gói/tiết kiệm — không đổi so với các module khác.
- **AI (FastAPI, Python)**: ngoại lệ duy nhất của ADR-0003 (02/11/2026) — một service riêng chỉ huấn luyện và phục vụ xác suất chấp nhận, không tính và không đụng tiền. `scikit-learn` (`LogisticRegression` + `StandardScaler`), `joblib` lưu model, `uvicorn` chạy server.
- **CSDL**: thêm `tblAiModelRegistry` (migration `V21`), không sửa bảng tiền nào.
