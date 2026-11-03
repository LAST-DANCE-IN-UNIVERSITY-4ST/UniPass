Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-71
Nguồn tham chiếu: `.vibe/UNI-71/SPECS.md`, `.vibe/UNI-71/PLAN.md`, UNI-59 Q3 b

# Chương 2 — Phân tích và thiết kế: Form ngữ cảnh cổng

## 2.1 Yêu cầu chức năng

| UC | Mô tả | Nguồn |
|---|---|---|
| Chọn ngữ cảnh | Staff mở `/gate`, chọn routeId, stopId, direction, deviceId | Q1 a |
| Đọc catalog | GET `/routes`, `/stops`, `/afc-devices` qua `networkCatalogService` | UNI-59 Q3 b |
| Tóm tắt chọn | Hiện mã/tên đã chọn; không POST quẹt | Q1 a, Q2 c |
| Lỗi tải | Alert i18n khi GET lỗi mạng | Q1 a |
| Viewport | Form dùng được desktop và mobile | Q5 b |

Không: nút Quẹt/Cho đi, camera, device token public route (Q2 c, Q4 N/A, Q3 a).

## 2.2 Nghiệp vụ

Chiều lên/xuống là nhãn UI (`BOARD`/`ALIGHT`) theo demo §4; chưa gửi server. Next.js không tính cước. Auth: staff đã login trong shell (Q3 a).

## 2.3 Phân tích động

1. `SessionBootstrap` → `GET /auth/me` → `ProtectedRoute` cho staff vào `/gate`.
2. `GateContextForm` `Promise.all` ba list → đổ Select.
3. `Form.useWatch` → khi đủ bốn trường hiện Card tóm tắt.
4. Không gọi path chứa tap/ride.

## 2.4 Lớp thiết kế

| Lớp | Thành phần |
|---|---|
| Page | `app/(dashboard)/gate/page.tsx` → `GateContextForm` |
| Feature | `features/gate/components/GateContextForm.tsx`, `lib/direction.ts` |
| Service | `services/networkCatalogService.ts` → `apiClient` |
| Types | `types/network.ts` (DTO khớp UNI-59) |
| i18n | `dictionaries/vi.json` + `en.json` namespace `gate` |

**Kết đoạn.** Thiết kế UNI-71 là form đọc catalog + state chiều; không mở API quẹt.
