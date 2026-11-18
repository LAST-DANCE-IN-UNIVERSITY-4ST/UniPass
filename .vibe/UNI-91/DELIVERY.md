# UNI-91 Gợi ý hành trình: bàn giao

Ngày 16/11/2026. Người duyệt: approve 1, approve ui, approve 3, approve 4 (approve 4 được duyệt khi còn thiếu các mục ở phần "Chưa làm").

## Làm gì
Passenger nhập điểm đi và điểm đến (trạm, địa chỉ qua Photon, chọn trên bản đồ, "Vị trí của tôi"). `POST /journeys/recommend` (công khai) trả tối đa 3 hành trình bus/metro, có cước nguyên VND từ `FareService`/`FareCalculator`, thời gian ước tính, từng bước hướng dẫn, xếp hạng. Trang web `/journey` (menu "Tìm đường"). Không ghi sổ cái, không lưu toạ độ.

## Kết quả test đã chạy
| Lớp | Kết quả |
|---|---|
| TravelTimeCalculatorTest, NearbyStopFinderTest, JourneyParetoFilterTest, JourneyScoreCalculatorTest, JourneyPlannerTest, JourneyGuideBuilderTest | 29/29 đạt |
| JourneyRecommendationScenarioTest | 6/6 đạt (Metro 2A 8.595 và 18.625) |
| FareCalculatorTest, DtiAllocationCalculatorTest | 8/8 và 9/9 đạt (216.585 + 83.415) |

## Chưa làm (báo rõ, kết luận SPECS mục 6 là `KHÔNG KHỚP`)
- Test dịch vụ vé tháng, Ring 1, ví thấp, thiếu số dư (T11-T15, T27).
- Vitest frontend (`geocodeCore`, `recentPoints`, `locate`, `journeyText`).
- Cột Kết quả của `TEST.md` (`node scripts/test-report.mjs`).
- `docs/overview/` ba chương, `docs/api/` (`scripts/unipass.sh docs`), dòng P0 trong `docs/database/00-danh-gia-va-pham-vi.md`, nhật ký thiết kế `02-organization-network.md`.
- Chuỗi review `auto-review`, `auto-review-docs`, `auto-review-round2` (không có REVIEW.md, REVIEW-2.md).
- Câu hỏi "AI ở đâu": chưa chọn, chưa xây (FastAPI `/journeys/rank`, trang quản trị AI, mobile: designed, not built).

## Thay đổi cần báo chủ module
- Bảo (tuyến, trạm): `StopResponse` thêm `latitude`, `longitude`; đọc `tblRouteVariantStop`.
- Tuấn Anh (vé, ví): thêm `TicketLifecycle.hasUsablePassReadOnly`, `PassengerAccountService.findMyOpenAccountId`; đọc `WalletService.getBalance`.
- Không có migration mới, không đổi bảng hay cột.

## Môi trường
Biến mới `JOURNEY_*` (tên trong `.env.example`, `scripts/init-env.mjs`, `docker-compose.yml`); frontend `NEXT_PUBLIC_GEOCODER_URL`. Chạy `node scripts/init-env.mjs` để bổ sung vào `.env`. Server cũ phải build lại và khởi động lại. Điện thoại cần HTTPS để dùng vị trí: `npm run dev:https` trong `frontend/`.

## Lưu ý khác
- `OrderSummary.tsx:79` còn một cảnh báo lint; `WalletSetupRequiredModal.tsx` không còn được dùng.
- Một số file frontend đã được stage từ trước, không do bước này.

## Commit đề xuất
`UNI-91: add journey recommendation (planner, fare per leg, ranking) and the /journey screen`
