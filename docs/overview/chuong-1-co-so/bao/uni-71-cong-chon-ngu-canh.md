Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-71
Nguồn tham chiếu: `.vibe/UNI-71/SPECS.md` APPROVED (Q1 a, Q2 c, Q3 a, Q5 b, Q6 a), UNI-59 GET catalog, `docs/specs/architecture/02-cong-nghe-va-demo.md` §4

# Chương 1 — Cơ sở: Form chọn ngữ cảnh cổng (UNI-71)

Người đọc thấy vì sao màn `/gate` cần chọn tuyến, điểm, chiều và thiết bị từ danh mục mạng trước khi task sau gắn quẹt.

## 1.1 Khảo sát

Demo §4 bước 4 yêu cầu trên máy tính chọn tuyến / điểm / chiều lên|xuống trước khi quét. UNI-59 đã có GET public `/routes`, `/stops`, `/afc-devices` và seed demo. Trước UNI-71, `frontend/.../gate/page.tsx` chỉ là `PagePlaceholder` (UNI-44).

## 1.2 Mô tả bài toán

UNI-71 (Answer Q1 a) thay placeholder bằng form bốn Select gọi catalog UNI-59; chiều `BOARD`|`ALIGHT` chỉ state UI. Q2 c: chưa API/stub quẹt. Q3 a: giữ App Shell + login staff (lệch chữ UP-IAM-07 device token nhưng khớp shell hiện tại).

## 1.3 Tính cấp thiết

Không có ngữ cảnh mạng trên UI thì không demo được bước chọn cổng; gắn quẹt sớm khi chưa có controller tap sẽ lệch P0.

## 1.4 Công nghệ

Next.js App Router, Ant Design Select, Zustand session (staff), i18n `gate.*` (vi/en). Không tính cước trên browser. Không migration / không đổi Spring.

**Kết đoạn.** UNI-71 là lớp UI chọn ngữ cảnh mạng; quẹt để task sau.
