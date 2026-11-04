# DELIVERY — UNI-58

## 1. Task summary

Bảo-00: chốt câu hỏi và hợp đồng liên module (docs only). Ghi Answer Q1–Q16 vào tài liệu nguồn và hợp đồng Thu–Đo; đưa `tblRouteOperator` vào P0 (chưa migration); sửa miễn RING1 thành `FREE_ENTITLEMENT` + `WAIVED`; khóa chữ ký `NetworkQuery` / trường `RideQuery`. Không production Java/FE.

## 2. Files staged

```
docs/report/nghiep-vu-thu-va-do.md
docs/report/00-phan-cong.md
docs/specs/architecture/03-giao-dien-module.md
docs/specs/bao/00-module-do.md
docs/specs/bao/srs-02-mang-luoi.md
docs/specs/bao/srs-07-chuyen-di.md
docs/specs/bao/srs-10b-canh-bao-gian-lan.md
docs/database/README.md
docs/database/00-danh-gia-va-pham-vi.md
docs/database/02-organization-network.md
docs/database/07-afc-events-rides.md
docs/overview/00-muc-luc.md
docs/overview/chuong-1-co-so/bao/uni-58-chot-hop-dong.md
docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-58-chot-hop-dong.md
docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-58-chot-hop-dong.md
.vibe/UNI-58/SESSION.md
.vibe/UNI-58/SPECS.md
.vibe/UNI-58/PLAN.md
.vibe/UNI-58/TEST.md
.vibe/UNI-58/DELIVERY.md
.vibe/UNI-58/check-locks.mjs
```

Không stage: `.cursor/agent-gate.json`, `.env`, `server/**`, `frontend/**`.

## 3. Commit message

```text
UNI-58: chốt hợp đồng liên module và câu hỏi nghiệp vụ Đo
```

## 4. Deployment / run

Không deploy runtime. Sau commit, task mạng của Bảo: migration + seed `tblRouteOperator`; cài `NetworkQuery` thật theo chữ ký đã chốt; seed thiết bị buýt ngoài `RING1`.

Kiểm lại khóa tài liệu:

```bash
node .vibe/UNI-58/check-locks.mjs
```

## 5. Environment variables

Không có biến mới. (Pepper QR/NFC vẫn của Thu UNI-28; demo không NFC.)

## 6. Test results (bước 4)

| Command | Result |
|---|---|
| `node .vibe/UNI-58/check-locks.mjs` | `ok 15/15` (T1–T10, U1–U5) |

Review: `KHỚP SPEC`.

## 7. Thay đổi thiết kế cần báo team

| Thay đổi | Owner | Ghi ở |
|---|---|---|
| `tblRouteOperator` từ giấy → **P0** (giữ bảng, chưa migration trong task này) | Bảo (mạng); Thu/Kiên đọc qua snapshot / `NetworkQuery` | `00-danh-gia-va-pham-vi.md` §3; `02` §7 nhật ký; SPECS Q1; DELIVERY |
| Bỏ chữ `ZONE_WAIVER` trong thuật toán B.1; RING1 = `FREE_ENTITLEMENT` + `WAIVED` | Bảo (chuyến) | `07` §7 nhật ký; SPECS Q5 |

Không drop / rename / move cột.