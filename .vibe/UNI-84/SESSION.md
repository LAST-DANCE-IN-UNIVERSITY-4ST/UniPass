# Session

- Jira: UNI-84
- Title: Quãng đường (`totalDistanceM`) của dòng vé lượt trong sao kê và kỳ bù trừ bị `null`, giao diện hiện 22 km / 13 km giả
- Session: 2026-11-12
- Status: done
- Updated: 2026-11-12

## Task

Người dùng giao ngày 12/11/2026:
- `GET /operator-statements/{id}` (và `lines` của kỳ) trả `totalDistanceM = null` cho dòng vé lượt (`SINGLE_RIDE`).
- Giao diện `SettlementBreakdownTreeTable.tsx` dòng 175-180 tự điền 22 km (bus) / 13 km (metro) khi thiếu số liệu, nên dòng vé lượt `VL-261112` hiện "22 km" nhưng cước 3.000đ.
- Hướng đã chọn (lời người dùng): A1, tính quãng đường từ `tblRide` lúc đọc, không đổi schema; giao diện hiện "—" thay cho số mặc định.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-11-12 | 1 | opened | Mở task UNI-84 qua UniBot, mode auto. Nghiên cứu mã: `SettlementLineEnricher`, `RideJdbcRepository.aggregateSingleRideFares`, `PassAllocationJdbcRepository`, `SettlementBreakdownTreeTable.tsx` |
| 2026-11-12 | 1 | specs-written | `SPECS.md` có bảng câu hỏi, chờ trả lời và `approve 1` |
| 2026-11-12 | 1 | approved | Người dùng: "Q6 hiện -, còn lại duyệt, approve 1". Q1–Q9 đã có Answer (Q8 ghi bỏ qua) |
| 2026-11-12 | 2 | auto-advance | covered by approve 1. Viết `PLAN.md` và `TEST.md` |
| 2026-11-12 | 3 | auto-advance | covered by approve 1. Code theo `PLAN.md`; task có màn hình nên sẽ dừng ở `approve ui` |
| 2026-11-12 | 3 | coded | Backend: `SingleRideUsage`, `RideQuery.singleRideUsages`, `RideJdbcRepository.aggregateSingleRideUsages` (bộ lọc dùng chung), `SettlementLineEnricher` nhánh vé lượt. Frontend: `lineMetrics.ts`, `SettlementBreakdownTreeTable.tsx`. Backend compile ok. `SettlementLineEnricherTest` cần thêm tham số `RideQuery` ở step 4 |
| 2026-11-12 | 3 | ui-review | `tsc --noEmit` 0 lỗi. `"ui": "pending"`, chờ `approve ui` |
| 2026-11-12 | 3 | ui-fix | Người dùng thấy `totalDistanceM` vẫn null: dữ liệu `RideId = 1` có `DistanceM = 0` (lên xuống cùng điểm dừng 1). Đổi: trả đúng tổng DB kể cả 0 (Q10). Docker build lỗi biên dịch test nên sửa `SettlementLineEnricherTest` truyền `FakeRideQuery` |
| 2026-11-12 | 3 | ui-approved | Người dùng gửi `approve ui`. eslint 0 lỗi (1 cảnh báo `isSingle` có sẵn), design token 500 vi phạm cũ không đổi, không thêm chuỗi i18n |
| 2026-11-12 | 4 | auto-advance | covered by approve 1. `approvedThrough = 3`, viết test và chạy |
| 2026-11-12 | 4 | verified | 22/22 ca Đạt (`TEST.md`). `next build` thành công. `REVIEW.md` (vòng 1, KHỚP SPEC), `auto-review-docs`, `REVIEW-2.md` (3/3). Docs API xuất lại từ server tạm cổng 8090 rồi tắt |
| 2026-11-12 | 4 | spec-change | Người dùng yêu cầu hiện tên hành khách ở dòng con vé lượt (ảnh `VL-261112`). Spec im lặng, thêm Q11–Q16 vào `SPECS.md`, `awaitingApproval = true`, chưa viết code |

| 2026-11-12 | 3 | coded-riders | Theo A (Q11 người dùng: chấm đỏ cột Hành khách của dòng con). Q12 đến Q14 theo đề xuất; Q15, Q16 hoãn. Backend: `SingleRideUsage` có tên và số người, `RideJdbcRepository` truy vấn tên, `SettlementLineResponse`, mapper, enricher. Frontend: `riderSummary`, cột Hành khách của dòng con, 2 khóa i18n. Backend compile ok, `tsc` 0 lỗi, eslint 0 lỗi, check-i18n ok. Backend test: `SettlementLineEnricherTest` 17, `SingleRideUsageScenarioTest` 8 đạt. Frontend vitest chờ `approve ui`. `"ui": "pending"` |

| 2026-11-12 | 4 | verified-2 | Người dùng `approve ui` cho phần tên người đi. Sửa 2 lớp `text-slate-800` thành `text-text` (design token về 500 như cũ). 33/33 ca Đạt (`TEST.md`), hồi quy backend 46+38+16+32+1+10 đạt, vitest 22 đạt, `tsc`, eslint, check-i18n, `next build` ok. `docs/api` xuất lại (server tạm cổng 8090 đã tắt). Người dùng yêu cầu bỏ auto-review vì task gấp: đã dừng agent review đang chạy, không chạy `auto-review-docs` và `auto-review-round2` cho phần tên. Chờ `approve 4` |

| 2026-11-12 | 4 | approved | Người dùng gửi `approve 4` (đã bỏ auto-review cho phần tên người đi) |
| 2026-11-12 | 5 | deliver | Viết `DELIVERY.md`, `git add` file của task và cả `.vibe/UNI-84/` (không gồm `.claude/settings.json`). Dừng chờ người dùng commit, rồi `approve 5` |

| 2026-11-12 | 5 | done | Người dùng gửi `approve 5`. Đóng task UNI-84 |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Km hiển thị trên sao kê | `docs/database/08-revenue-clearing.md` dòng 372 (Q18) | Chỉ nói về Σ `TotalDistanceM` của `tblPassAllocationLine`, "đọc lúc xem, không thêm cột". Không nói về dòng `SINGLE_RIDE` |
| Dòng `SINGLE_RIDE` gom theo mức nào | `docs/database/08-revenue-clearing.md` dòng 337, 504; `srs-08-bu-tru.md` UP-CLR-02, Q83 | Một dòng mỗi (tổ chức, tuyến, ngày vận hành), có `SourceRideBusinessDate`, lấy qua `RideQuery` của Bảo |
| Giao diện module | `docs/specs/architecture/03-giao-dien-module.md` §2, §2.1 | `RideQuery` thuộc Bảo; `SingleRideFare` chốt ở UNI-66 chưa có quãng đường |
| Cách cước vé lượt được ghi | `TapServiceImpl.tapOut`, `RideFareCalculator.releaseAmount` | Cước = hold − release = cước thực tế của chặng; không thể là 3.000đ cho 22 km theo luồng tap thật |
| Mã hiện tại | `SettlementLineEnricher.java:70-107`, `SettlementRunMapper.java` | `totalDistanceM` chỉ gán ở nhánh vé tháng; nhánh vé lượt gán `aiBoardings = 1` cứng |

## References

- `docs/agent/orchestrator.md`
- `docs/database/08-revenue-clearing.md`
- `docs/specs/kien/srs-08-bu-tru.md`
- `docs/specs/architecture/03-giao-dien-module.md`
