Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-15
Nguồn tham chiếu: `.vibe/UNI-15/TEST.md`, `PLAN.md`

# Chương 3 — Cài đặt và kiểm thử: Mạng lưới

## 3.1 Kiến trúc
Controller `NetworkController` → `NetworkCatalogService` / `NetworkQuery` → repository → entity. Calculator `CumulativeDistanceCalculator` thuần số nguyên mét.

## 3.2 API (prefix `API_BASE_PATH`)
| Method | Path | Auth |
|---|---|---|
| GET | `/routes`, `/routes/{code}` | JWT |
| GET | `/routes/{code}/variants/{direction}/stops` | JWT |
| GET | `/stops`, `/stops/{code}` | JWT |
| GET | `/afc-devices` | JWT |

## 3.3 Client
Không có màn hình riêng trong UNI-15; REST phục vụ demo và task cổng sau.

## 3.4 Kết quả kiểm thử
| Id | Expected | Result |
|---|---|---|
| T1–T12 seed + NetworkQuery | Theo SPECS / Q-SEED2 | PASS |
| T13 GET `/routes` không auth | 401 | PASS |
| T14 GET `/stops/M2A_02` | zone RING1 | PASS |
| U1–U6 | 700 / 12500 / 6000 / RING1 / org | PASS |

Lệnh: `.\mvnw.cmd test "-Dtest=NetworkSeedIT,CumulativeDistanceCalculatorTest,NetworkQueryTest"` (đã PASS 2026-10-26).

## 3.5 Giao diện kết quả
Swagger tag **Network** (nhóm Measure / `2-do`).
