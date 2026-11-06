Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-103
Nguồn tham chiếu: `.vibe/UNI-103/SPECS.md` (Q1–Q12), `docs/database/03-passenger-identity-entitlement.md` §4.1–4.2 §7, `can-cu-qd-3316.md` §5.3, UNI-102 Q6 **b**

# Chương 1 — Cơ sở: Xác thực danh tính COUNTER (UNI-103)

## 1.1 Khảo sát

Vận hành vé liên thông yêu cầu xác thực CCCD trước khi đăng ký đối tượng ưu tiên/miễn phí (`can-cu-qd-3316.md` §5.3). UniPass tách mức `VerificationLevel` trên `tblPassenger` (`NONE` … `EKYC_ID`, `COUNTER_VERIFIED`) và giấy tờ trên `tblPassengerIdentity` với `VerifiedMethod` ∈ `EKYC_CHIP_NFC` / `COUNTER_MANUAL` (`03` §4.1–4.2).

## 1.2 Mô tả bài toán

UNI-103 triển khai đường đơn giản: hành khách upload ảnh CCCD trên `/profile` → staff/admin có `ENTITLEMENT:REVIEW` duyệt trên `/identity/review` → gán `COUNTER_VERIFIED` và `COUNTER_MANUAL`. Không invent `EKYC_ID` / NFC. Form miễn giảm (UNI-102) chỉ mở sau khi đã `EKYC_ID` hoặc `COUNTER_VERIFIED` (Q6 **b**, Q10 **a**).

## 1.3 Tính cấp thiết

Đăng ký app chỉ đạt `EMAIL_OTP`; nếu không có luồng COUNTER thì hành khách demo không vượt được ngưỡng nộp miễn giảm mà `03` §4.1 và UNI-102 đã khóa.

## 1.4 Công nghệ

Spring Boot 3.4 (Flyway `V28` cột Review/Photo; `V29` unique partial một `PENDING` / passenger theo Q6 **a**; `PhotoStorageService` / `PHYSICAL_CARD_UPLOAD_DIR` theo Q2 **b**), Next.js + Ant Design + i18n vi/en; quyền duyệt tái dùng `ENTITLEMENT:REVIEW` (Q3 **a**).

**Kết đoạn.** UNI-103 mở khóa chuỗi xác thực quầy trên web trước khi nộp đối tượng ưu tiên.
