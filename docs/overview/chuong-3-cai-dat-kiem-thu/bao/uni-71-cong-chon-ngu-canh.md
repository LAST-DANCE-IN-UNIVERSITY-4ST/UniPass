Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-71
Nguồn tham chiếu: `.vibe/UNI-71/TEST.md`, `.vibe/UNI-71/PLAN.md`, `.vibe/UNI-71/SPECS.md` §6

# Chương 3 — Cài đặt và thử nghiệm: Form ngữ cảnh cổng

## 3.1 Kiến trúc

Website Next.js trong App Shell (UNI-44). Trình duyệt gọi `/api/v1/...` cùng gốc; không đổi rewrite. Backend catalog giữ nguyên UNI-59.

## 3.2 Cài đặt phía server

Spec không nêu phần này. UNI-71 không sửa Spring.

## 3.3 Cài đặt phía client

| Đường dẫn | Nội dung |
|---|---|
| `/gate` | `GateContextForm`: 4 Select + tóm tắt; i18n `gate.*` |
| `networkCatalogService` | `listRoutes` / `listStops` / `listDevices` |
| `direction.ts` | `BOARD`\|`ALIGHT`, `catalogOptionLabel`, `directionLabelKey` |

Playwright `baseURL` dùng `http://localhost:3000` (tránh Next 16 chặn HMR từ `127.0.0.1`).

## 3.4 Chạy thử nghiệm

**Môi trường:** Windows, Node 24, Vitest (jsdom, fake GET), Playwright Chromium + route mock auth/catalog (không cần Spring session).

Lệnh: `cd frontend && npm run test -- tests/components/gate --pool=threads`; `npm run test:e2e -- e2e/gate-context.spec.ts` (dev server `localhost:3000`).

**Ca kịch bản (TEST.md):**

| Id | Nội dung | Kết quả |
|---|---|---|
| T1 | Bốn Select sau fake GET | Đạt |
| T2 | Options BUS_01 + METRO_2A | Đạt |
| T3 | Tóm tắt đủ 4 trường; không POST tap/ride (U3) | Đạt |
| T4 | Không nút Quẹt/Cho đi | Đạt |
| T5 | Lỗi mạng → Alert | Đạt |
| T6 | Viewport hẹp vẫn render | Đạt |
| T7 | Playwright staff `/gate` thấy tiêu đề + form | Đạt |

**Unit:**

| Id | Nội dung | Kết quả |
|---|---|---|
| U1 | `catalogOptionLabel` = mã + tên | Đạt |
| U2 | `directionLabelKey` BOARD/ALIGHT | Đạt |
| U3 | Không fetch `/taps`\|`/rides` (trong T3) | Đạt |

## 3.5 Giao diện kết quả

Staff đăng nhập → Cổng soát vé → chọn tuyến/điểm/chiều/thiết bị → Card «Ngữ cảnh đã chọn». Chưa có bước quẹt.

**Kết đoạn.** T1–T7 và U1–U3 đạt; overview sẵn sàng dán; chờ `approve 4`.
