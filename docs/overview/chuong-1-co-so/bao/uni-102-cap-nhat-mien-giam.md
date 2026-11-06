Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-102
Nguồn tham chiếu: `.vibe/UNI-102/SPECS.md` (Q1–Q12, R1 **a**), `docs/database/03-passenger-identity-entitlement.md` §4.4–4.6, `docs/database/can-cu-qd-3316.md` §5.3, `.vibe/UNI-102/REVIEW.md`

# Chương 1 — Cơ sở: Cập nhật miễn giảm / ưu tiên (UNI-102)

## 1.1 Khảo sát

Hà Nội vận hành ưu tiên/miễn phí theo đối tượng (học sinh–sinh viên, hộ nghèo, khuyết tật, công nhân KCN…) sau khi xác thực giấy tờ (`can-cu-qd-3316.md` §5.3). Catalog UniPass (`03` §4.4) tách `FREE` (miễn vé) và `PRIORITY` (hỗ trợ 50% vé tháng đa phương thức).

## 1.2 Mô tả bài toán

UNI-102 cho hành khách đã `EKYC_ID`/`COUNTER_VERIFIED` nộp hồ sơ trên `/profile` (đối tượng cần minh chứng, ảnh JPEG/PNG, SĐT/họ tên/DOB), và cho staff có `ENTITLEMENT:REVIEW` (SUPPORT_AGENT + SYS_ADMIN theo Q7 **c**) duyệt/từ chối trên `/entitlements/review`. Sau `APPROVED`, luồng FREE/PRIORITY hiện có tự áp (Q9 **a**). Khi còn dòng `APPROVED` hiệu lực cùng `EntitlementType`, chặn nộp mới bằng 409 `ENTITLEMENT_ACTIVE_EXISTS` (REVIEW **R1 a**).

## 1.3 Tính cấp thiết

Không có nộp/duyệt minh chứng thì demo không khép chuỗi «xác thực → đối tượng → giá ưu tiên/miễn» mà vận hành §5.3 và SRS Đo yêu cầu.

## 1.4 Công nghệ

Spring Boot 3.4 (API + Flyway `V27` + `tblEntitlementEvidence` theo Q3 **b**), Next.js App Router + Ant Design + i18n vi/en; lưu file qua `EvidenceStorage` (test: in-memory).

**Kết đoạn.** UNI-102 nối hồ sơ đối tượng trên web với quyền duyệt IAM và catalog `03` §4.4.
