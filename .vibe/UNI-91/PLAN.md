# Plan: UNI-91 — Gợi ý hành trình cho passenger

Status: `DRAFT` (sinh từ `SPECS.md` APPROVED, mọi Answer Q1–Q23 đã có chữ)

## 1. Framework và một backend cho công thức

- Spring Boot 3.4, Java 21 (`server/`) giữ **mọi** phép tính: Haversine, tìm trạm, RAPTOR, thời gian, cước (qua `FareService` → `FareCalculator`), xếp hạng. Next.js chỉ hiển thị. Không FastAPI (SPECS Q2).
- Không bảng mới, không migration (SPECS §3). `GET /stops` chỉ thêm trường DTO.
- Tiền là `long` VND, cự ly là `int` mét. Xếp hạng dùng số nguyên: không `float`/`double` cho tiền hay điểm. `double` chỉ nằm trong `GpsStopMatcher.haversineMetres` có sẵn của UNI-90 (toạ độ → mét nguyên, làm tròn xuống; Q23 đổi 16/11).

## 2. Quyết định thiết kế ở mức kế hoạch (không đổi hành vi trong SPECS)

| # | Quyết định | Căn cứ |
|---|---|---|
| D1 | Điểm đi/đến có 2 loại: `STOP` (một trạm đã seed, đi bộ 0 m, không quét) và `COORDINATE` (vị trí của tôi, không lưu, đi qua `NearbyStopFinder`). Không có địa danh, không có API địa điểm: tên trạm lấy từ `GET /stops`, lọc ở frontend | SPECS 1.1, Q8, Q10 (đổi 16/11) |
| D2 | `RAPTOR` nhiều nguồn: nhãn đầu = các trạm lên kèm phút đi bộ. Mỗi vòng k (0 đến `maxTransfers`) và mỗi trạm xuống cho một hành trình tốt nhất. Sau đó cộng cước, lọc Pareto 3 mặt, giữ 5, xếp hạng, trả tối đa 3 | SPECS 1.14, Q16 |
| D3 | Không có hành trình chỉ đi bộ (điểm đi sát điểm đến). Ngoài phạm vi, ghi trong báo cáo | SPECS không nêu |
| D4 | Rỗng không phải lỗi: `200` với `journeys = []` và `emptyReason` ∈ `NO_NEARBY_ORIGIN_STOP`, `NO_NEARBY_DESTINATION_STOP`, `NOT_CONNECTED`. Điểm đi trùng điểm đến: `AppException` 400 (`JOURNEY_SAME_POINT`) | docs 05 §7, SPECS 1.2 |
| D5 | Thời gian nguyên phút (làm tròn gần nhất, tối thiểu 1 phút nếu > 0 m, Q22): đi bộ = mét ÷ 80; xe = mét × 60 ÷ (km/h × 1000); chờ = giãn cách ÷ 2 (bus 10→5, metro 6→3) ở trạm lên đầu và mỗi trạm chuyển | Q6, Q15, Q22 |
| D6 | Xếp hạng bằng số nguyên "micro-phút": `trên xe×1.000.000 + chờ×2.000.000 + đi bộ×2.000.000 + chuyển×15.000.000 + cước×3.891×(ưu tiên% ÷ 100)×(ví thấp 150% ÷ 100)`. Càng thấp càng tốt. Ưu tiên: Nhanh nhất 50, Cân bằng 100, Tiết kiệm 200. Cước = số khách phải trả (0 nếu có vé hoặc Ring 1). Hệ số đọc từ cấu hình | Q13 |
| D7 | Cước chặng: `FareService.calculateFare(mode, ELECTRONIC, cự ly, ngày departAt)`; `BRT` định giá như `BUS`. `fareVnd` = phải trả (0 nếu Ring 1 hoặc vé); `standardFareVnd` = cước `FareCalculator`. Ring 1 chỉ cho chặng bus (`routeKind` ≠ metro), `IsSubsidized`, ≠ `BUS_TOURIST` (`Ring1WaiverCalculator`). Metro không miễn. Vé: khi `TicketLifecycle` read-only báo dùng được thì mọi chặng `coveredByPass = true`, `fareVnd = 0` | Q12, Q18, Q21 |
| D8 | Hướng dẫn: backend trả bước có cấu trúc (`stepCode` + số), frontend ghép câu vi/en từ từ điển. Mọi số lấy từ chặng | SPECS 1.12, docs 05 §3 bước 6 |
| D9 | So sánh với hạng 2: `comparison {deltaMinutes, deltaFareVnd, deltaTransfers}` (số nguyên, chỉ có khi ≥ 2 hành trình); frontend ghép câu "Vì sao" | docs 04 §5.4 |
| D10 | Vé và ví chỉ đọc cho người dùng đã đăng nhập có tài khoản thẻ. Chưa đăng nhập hoặc không có tài khoản: hồ sơ chung (không vé, ví không thấp) | Q19, Q17 |
| D11 | Loại tuyến: `routeKind = METRO_LINE` là metro, còn lại là bus (kể cả `BUS_BRT`, `BUS_TOURIST`). Chỉ dùng `RouteVariant` có hiệu lực ngày `departAt` và `Stop.status = ACTIVE` | docs 02 §4 |

## 3. Hàm (tên, vào, ra, lỗi)

Pure, `service/calculator`, không Spring/IO/đồng hồ. Mỗi hàm một comment nghiệp vụ + nguồn.

| Hàm | Vào | Ra | Lỗi |
|---|---|---|---|
| `TravelTimeCalculator.walkMinutes / rideMinutes / waitMinutes` | mét, tốc độ, giãn cách | `int` phút (Q22) | `IllegalArgumentException` nếu số âm |
| `NearbyStopFinder.find` | điểm, danh sách trạm, bán kính 1, 2, tối đa trạm | `List<NearbyStop>` (mét, phút đi bộ), sắp mét rồi `stopCode` (Q9) | không (rỗng) |
| `JourneyPlanner.plan` | `JourneyNetwork` (tuyến+trạm+liên kết chuyển ≤ 200 m), danh sách trạm lên kèm phút, danh sách trạm xuống kèm phút, `maxTransfers`, giãn cách, tốc độ | `List<RawJourney>` | không (rỗng) |
| `JourneyParetoFilter.filter` | các hành trình đã có (phút, cước, chuyển) | tập không bị thắng ở cả 3 mặt; trùng bộ ba giữ một | không |
| `JourneyScoreCalculator.disutility` | phút trên xe/chờ/đi bộ, số chuyển, cước, ưu tiên, ví thấp, hệ số | `long` micro-phút | không |
| `JourneyGuideBuilder.build` | hành trình + tên trạm | `List<GuideStep>` | không |

Service (`service/impl`, `@Transactional(readOnly = true)`, log `@Slf4j` + `SystemLogService.log`):

| Method | Việc |
|---|---|
| `JourneyRecommendationService.recommend(JourneyRecommendRequest)` | Giải điểm, kiểm trùng, đọc mạng, tìm trạm, `plan`, cước, vé/ví, Pareto, xếp hạng, hướng dẫn, ghi log. Không ghi sổ cái |
| `TicketLifecycle.hasUsablePassReadOnly(UUID, OffsetDateTime)` | Chỉ đọc, cùng quy tắc hạn với `isUsable`, không ghi (Q21) |

API: `POST /journeys/recommend` (công khai, Q19). `GET /stops` thêm `latitude`, `longitude`.

## 4. Files

### 4.1 Backend (`server/src/main/java/vn/unipass/`)

| File | Thay đổi |
|---|---|
| `config/JourneyProperties.java` | mới, `record` bind `unipass.journey.*` |
| `service/calculator/TravelTimeCalculator.java`, `NearbyStopFinder.java`, `JourneyPlanner.java`, `JourneyParetoFilter.java`, `JourneyScoreCalculator.java`, `JourneyGuideBuilder.java` | mới |
| `service/calculator/journey/*` (records: `JourneyNetwork`, `PlannerStop`, `PlannerRoute`, `PlannerRouteStop`, `NearbyStop`, `RawJourney`, `RawLeg`) | mới (sub-package theo quy tắc > 5 class) |
| `service/JourneyRecommendationService.java`, `service/impl/JourneyRecommendationServiceImpl.java` | mới |
| `service/TicketLifecycle.java`, `service/impl/TicketLifecycleServiceImpl.java` | thêm `hasUsablePassReadOnly` (module Tuấn Anh, báo trong `DELIVERY.md`) |
| `repository/RouteVariantStopRepository.java`, `RouteVariantRepository.java`, `RouteRepository.java`, `StopRepository.java` | thêm truy vấn nạp mạng một lần (`JOIN FETCH`, không query trong vòng lặp) |
| `controller/JourneyController.java` | mới, `ApiResponse<T>`, OpenAPI tiếng Anh |
| `dto/request/journey/JourneyRecommendRequest.java`, `JourneyPointRequest.java` | mới |
| `dto/response/journey/JourneyRecommendResponse.java`, `JourneyResponse.java`, `JourneyLegResponse.java`, `GuideStepResponse.java`, `JourneyComparisonResponse.java` | mới |
| `dto/response/network/StopResponse.java` | thêm `latitude`, `longitude` |
| `mapper/JourneyMapper.java` | mới (MapStruct, không logic). `NetworkCatalogMapper` giữ nguyên, tự map toạ độ |
| `enums/JourneyPriority.java`, `JourneyPointType.java`, `JourneyLegMode.java`, `JourneyEmptyReason.java` | mới |
| `constant/ResponseMessage.java` | thêm `JOURNEY_RECOMMEND_SUCCESS` |
| `exception/ErrorCode.java` | thêm `JOURNEY_SAME_POINT` (400), `JOURNEY_STOP_NOT_FOUND` (404) |
| `config/SecurityConfig.java` | thêm `/journeys/**` vào `publicEndpoints` |
| `config/OpenApiConfig.java` | đưa hai controller mới vào group `2-do` |
| `server/src/main/resources/application.properties` | khoá `unipass.journey.*` = `${JOURNEY_*}` không fallback |

### 4.2 Cấu hình (cùng một thay đổi)

`.env.example`, `scripts/init-env.mjs` (`KEYS`), `docker-compose.yml` (truyền tên vào service `server`), `frontend/.env.example` không cần. Tên biến (giá trị mặc định mẫu theo SPECS): `JOURNEY_SEARCH_RADIUS_1_M=500`, `JOURNEY_SEARCH_RADIUS_2_M=1000`, `JOURNEY_MAX_NEARBY_STOPS=7`, `JOURNEY_TRANSFER_RADIUS_M=200`, `JOURNEY_FAR_WALK_M=500`, `JOURNEY_WALK_M_PER_MIN=80`, `JOURNEY_BUS_KMH=18`, `JOURNEY_METRO_KMH=35`, `JOURNEY_BUS_HEADWAY_MIN=10`, `JOURNEY_METRO_HEADWAY_MIN=6`, `JOURNEY_MAX_TRANSFERS=2`, `JOURNEY_MAX_CANDIDATES=5`, `JOURNEY_MAX_RESULTS=3`, `JOURNEY_LOW_WALLET_VND=20000`, `JOURNEY_W_IN_VEHICLE=1000000`, `JOURNEY_W_WAIT=2000000`, `JOURNEY_W_WALK=2000000`, `JOURNEY_W_TRANSFER=15000000`, `JOURNEY_W_COST_PER_VND=3891`, `JOURNEY_PRIORITY_FASTEST_PCT=50`, `JOURNEY_PRIORITY_BALANCED_PCT=100`, `JOURNEY_PRIORITY_SAVER_PCT=200`, `JOURNEY_LOW_WALLET_COST_PCT=150`. Không sửa `.env`.

### 4.3 Frontend (`frontend/src/`)

| File | Thay đổi |
|---|---|
| `app/(dashboard)/journey/page.tsx` | mới |
| `features/journey/components/JourneyScreen.tsx`, `JourneyForm.tsx` (điểm đi/đến: Vị trí của tôi, địa điểm, trạm), `JourneyResultCard.tsx`, `JourneyGuideList.tsx`, `JourneyMap.tsx` (Leaflet, đoạn đi bộ nét đứt) | mới |
| `features/journey/lib/journeyText.ts` | ghép `stepCode` + số thành câu qua từ điển; định dạng phút, tiền, mét |
| `features/journey/types.ts`, `services/journeyService.ts` | mới (`apiRequest`) |
| `features/trips/components/TripsScreen.tsx` | thêm nút "Gợi ý chuyến đi" liên kết `/journey` (Q3) |
| `lib/i18n/dictionaries/vi.json`, `en.json` | khoá `journey.*` |
| `services/networkCatalogService.ts` | kiểu `Stop` thêm `latitude`, `longitude` |

Không tính cước ở frontend. Màn hình qua `approve ui` (`unipass-frontend`, `unipass-design-system`, `unipass-responsive-ui`: 360–440 px, không cuộn ngang).

### 4.4 Tài liệu (chỉ viết ở bước 4)

- `docs/overview/chuong-1-co-so/bao/uni-91-goi-y-hanh-trinh.md`, `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-91-goi-y-hanh-trinh.md`, `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-91-goi-y-hanh-trinh.md`
- `docs/api/` bằng `scripts/unipass.sh docs` (không sửa tay)
- `docs/database/00-danh-gia-va-pham-vi.md` (dòng P0 mới: tính năng, không bảng), `docs/database/02-organization-network.md` ("Nhật ký thay đổi thiết kế": `StopResponse` thêm toạ độ, không đổi bảng)
- `.vibe/UNI-91/DELIVERY.md`: mục "Thay đổi thiết kế cần báo team": Bảo (`StopResponse`, đọc `tblRouteVariantStop`), Tuấn Anh (`TicketLifecycle.hasUsablePassReadOnly`, đọc ví)

## 5. Test sẽ thêm ở bước 4 (chưa tạo)

| Loại | File | Lệnh |
|---|---|---|
| Unit (JUnit, không Spring) | `server/src/test/java/vn/unipass/service/calculator/TravelTimeCalculatorTest.java`, `NearbyStopFinderTest.java`, `JourneyPlannerTest.java` (kèm vét cạn), `JourneyParetoFilterTest.java`, `JourneyScoreCalculatorTest.java`, `JourneyGuideBuilderTest.java` | `.\scripts\unipass-test.ps1 -TestClasses "TravelTimeCalculatorTest,NearbyStopFinderTest,JourneyPlannerTest,JourneyParetoFilterTest,JourneyScoreCalculatorTest,JourneyGuideBuilderTest"` |
| Scenario (Postgres, như các scenario test hiện có) | `server/src/test/java/vn/unipass/JourneyRecommendationScenarioTest.java` | `.\scripts\unipass-test.ps1 -TestClasses "JourneyRecommendationScenarioTest"` |
| Frontend (Vitest, PowerShell, `D:` hoa) | `frontend/src/features/journey/lib/journeyText.test.ts` | `npx vitest run src/features/journey` |
| Hồi quy (giữ nguyên) | `FareCalculatorTest`, `DtiAllocationCalculatorTest` | `.\scripts\unipass-test.ps1 -TestClasses "FareCalculatorTest,DtiAllocationCalculatorTest"` |

Số khoá cho task đụng cước (CLAUDE.md): metro 2A ga 1→2 = **8.595**, ga 1→12 = **18.625** (scenario), phân bổ **216.585 + 83.415 = 300.000** (hồi quy: tính năng không đổi phân bổ). Xem `TEST.md`.

## 6. API docs (`unipass-api-docs`)

Bước 3: `@Tag`, `@Operation`, `@ApiResponses` (400 trùng điểm, 404 địa điểm/trạm), `@SecurityRequirements` rỗng (công khai), `@Schema` mọi field DTO, tiếng Anh. Bước 4: `scripts/unipass.sh docs` đến `check=ok`, stage `docs/api/`.

## 7. Không làm (ghi "designed, not built")

FastAPI `/journeys/rank`, trang quản trị AI, `AI:READ/AI:MANAGE`, màn mobile, hành trình chỉ đi bộ, học từ hành vi, chỉ đường theo phố, lưu lịch sử.

## 8. Bổ sung khi cài đặt (16/11/2026)

- Mới ngoài danh sách trên, cùng một thay đổi: `domain/journey/*` (record kết quả: `PricedLeg`, `PricedJourney`, `JourneyComparison`, `JourneyEndpoint`, `JourneyRecommendation`), `dto/response/journey/JourneyEndpointResponse.java`, `service/calculator/journey/GuideStep.java`, `PlannerParams.java`, `StopLink.java`.
- `PassengerAccountService.findMyOpenAccountId()` (+ impl): đọc tài khoản thẻ đang mở mà không mở mới, vì `findMine()` có thể tạo tài khoản (module Tuấn Anh, báo trong `DELIVERY.md`). Dùng thay cho `findMine()` ở D10.
- Bỏ địa danh: không có `seed/journey-places.json`, `PlaceSearchService`, `PlaceController`, `PlaceMapper`, `PlaceResponse`, loại điểm `PLACE` (người dùng 16/11/2026, SPECS Q10).
- Frontend thực tế (thay cho `JourneyForm.tsx` trong mục 4.3): `features/journey/components/JourneyScreen.tsx`, `JourneyPointPicker.tsx`, `JourneyResultCard.tsx`, `JourneyMap.tsx`; `features/journey/lib/journeyText.ts`; `features/journey/types.ts`; `services/journeyService.ts`; `app/(dashboard)/journey/page.tsx`; `types/network.ts` (thêm toạ độ); `TripsScreen.tsx` (nút); `vi.json`, `en.json` (khoá `journey.*`, `trips.planTrip`).
- Đặt PIN ngay ở bước thanh toán mua vé (SPECS 1.18, Q25; người dùng đồng ý đưa vào UNI-91): sửa `features/tickets/components/OrderSummary.tsx` (đọc `getWalletPinStatus`, hiện `WalletPinSetupForm` khi `pinSet = false`), `features/tickets/components/BuyTicketFlow.tsx` (truyền `transitAccountId`), `vi.json`, `en.json` (khoá `ticket.purchase.pinRequired*`). Dùng lại `features/wallet/components/WalletPinSetupForm.tsx` và `services/walletService.ts`, không sửa. Không đụng backend.
- Nhập điểm tùy ý (SPECS 1.1, Q26): `features/journey/lib/geocode.ts` (gọi và đọc Photon, `parsePhotonResponse`), `features/journey/components/MapPickModal.tsx` (chọn điểm trên bản đồ Leaflet), `JourneyPointPicker.tsx` viết lại (gõ địa chỉ/địa danh hoặc tên trạm, bản đồ, vị trí của tôi), `JourneyScreen.tsx` giữ nguyên; `frontend/.env.example` (`NEXT_PUBLIC_GEOCODER_URL`); `docs/agent/orchestrator.md` (bảng công cụ đã duyệt, thêm Photon). Backend không đổi: `COORDINATE` đã có. Kiểm thử frontend sẽ thêm: `features/journey/lib/geocode.test.ts` (T33), `journeyText.test.ts`.
- Menu và giao diện "Tìm đường" (SPECS 1.19, 1.20, Q27, Q28):
  - Backend (nhỏ, chỉ thêm trường): `PricedLeg.stops` (điểm dừng đã đi qua của chặng xe: tên, toạ độ), `PricedJourney.totalDistanceM`; `JourneyLegResponse.stops` (`LegStopResponse`), `JourneyResponse.totalDistanceM`; `JourneyRecommendationServiceImpl` điền hai trường.
  - Frontend: `components/layout/navConfig.ts` (mục "Tìm đường" → `/journey`), `vi.json`, `en.json` (`nav.directions`, `journey.*`); thay `JourneyScreen.tsx`, `JourneyResultCard.tsx`, `MapPickModal.tsx` bằng `DirectionsScreen.tsx`, `DirectionsSearchView.tsx`, `DirectionsResultsView.tsx`, `DirectionsDetailView.tsx`, `RouteSummaryCard.tsx`, `RouteChain.tsx`, `PointsMap.tsx` (bản đồ chọn điểm, chấm ghim A/B có ping, chọn điểm bằng cách bấm lên bản đồ); viết lại `JourneyPointPicker.tsx` thành ô điểm gọn; `JourneyMap.tsx` vẽ đường đi qua các điểm dừng; `features/journey/lib/journeyView.ts` (định dạng km, chuỗi chặng); `app/(dashboard)/journey/page.tsx` đổi sang `DirectionsScreen`. Giữ nút "Gợi ý chuyến đi" ở `/trips`.
- Sửa tìm địa chỉ và làm đẹp giao diện chọn điểm (SPECS Q29): `app/api/geocode/route.ts` (server Next.js gọi Photon, cần cookie `SESSION`, thử các dạng ngắn hơn), `features/journey/lib/geocodeCore.ts` (hàm thuần: `queryVariants`, `parsePhotonResponse`, `photonUrl`), `lib/geocode.ts` (gọi `/api/geocode`, trả `failed`), `JourneyPointPicker.tsx` (nút bản đồ và vị trí dạng biểu tượng tròn, lý do khi không có kết quả), `DirectionsSearchView.tsx` (thẻ A/B có đường chấm nối, tiêu đề, thu gọn một dòng, khi chọn trên bản đồ thì thẻ nhường chỗ cho thanh hướng dẫn), `vi.json`, `en.json`, `docs/agent/orchestrator.md`, `frontend/.env.example`. Thêm kiểm thử đơn vị `features/journey/lib/geocodeCore.test.ts` ở bước 4.
- "Vị trí của tôi" chuẩn và ổn định (SPECS Q30): `features/journey/lib/locate.ts` (hàm `locate` đọc vị trí và nêu đúng lý do thất bại, có thể thay đối tượng trình duyệt để kiểm thử), `features/journey/lib/geocodeCore.ts` (`isInHanoi`), `JourneyPointPicker.tsx` (dùng `locate`, nút Hủy, sai số, cảnh báo gần đúng/ngoài Hà Nội, chi tiết lỗi), `vi.json`, `en.json`. Kiểm thử đơn vị `features/journey/lib/locate.test.ts` ở bước 4.
- Hộp thoại chọn điểm toàn màn hình ba tab (SPECS 1.21, Q31): `features/journey/components/PointPickerModal.tsx` (khung toàn màn hình, ba tab, đóng bằng Esc và nút quay lại), `PickerAddressTab.tsx` (gõ địa chỉ, "Vị trí của tôi" cho điểm đi, điểm gần đây), `PickerMapTab.tsx` (bấm bản đồ chọn điểm), `PickerStopsTab.tsx` (danh sách điểm dừng có lọc), `DirectionsPointField.tsx` (nút A/B ở trang chính), `lib/recentPoints.ts` (điểm gần đây trong `localStorage`, tối đa 8, không lưu vị trí thiết bị); sửa `DirectionsSearchView.tsx`, `DirectionsScreen.tsx` (bỏ chế độ chọn trên bản đồ của trang), `PointsMap.tsx` (chọn điểm tùy chọn), `types.ts` (`PointValue` thêm `fromDevice`, `note`); xóa `JourneyPointPicker.tsx`; `vi.json`, `en.json`. Kiểm thử đơn vị `features/journey/lib/recentPoints.test.ts` ở bước 4.
- Thêm `insufficientBalance` (boolean) vào `JourneyResponse`: cảnh báo khi số dư thấp hơn cước hành trình, đúng SPECS Q18 (1). Ca kiểm thử T27 ghi trong file ca kiểm thử.

## 9. Mở rộng AI (18/11/2026, SPECS 1.22 đến 1.27, Q34 đến Q37)

Một backend cho công thức cước không đổi (Spring Boot). Python chỉ xếp hạng, không đọc hay ghi tiền (nhận `fareVnd` nguyên làm đặc trưng, không trả số tiền), không thêm thư viện (`scikit-learn`, `numpy`, `joblib` đã có trong `api/pyproject.toml`; nếu cần `scipy` thì hỏi trước).

### 9.1 Python (`api/`)
- `domain/journey_ranking.py` (hàm thuần, không import FastAPI): `utility(features, betas)`, `softmax(utilities)`, `contributions(features, betas)`, `rank(candidates, profile, model)`; β theo hồ sơ (ưu tiên, vé thời gian, ví thấp, dải tuổi). Lỗi: `ModelNotLoadedError` (đã có ở `domain/scoring.py`, dùng lại).
- `application/rank_journeys.py`: use case gọi hàm thuần.
- `app/schemas/journey.py`, `app/routers/journey.py` (đăng ký trong `app/main.py`), `app/dependencies.py` (nạp `models/journey_rank_mnl.json`, đường dẫn từ `AI_JOURNEY_RANK_MODEL_PATH`, tùy chọn). Số thực ở trường nguyên và giá trị âm: 422; chưa nạp model: 503.
- `scripts/fit_journey_utility.py`: sinh truy vấn và hành khách ảo (hạt giống cố định), ước lượng β bằng cực đại hợp lý, chia 80/20, ghi `models/journey_rank_mnl.json` và `.metrics.json`.
- `scripts/evaluate_journey_ranking.py`: bốn bộ xếp hạng, Top-1, MRR, NDCG@3, độ nhạy ±30%, ghi `models/journey_rank_eval.json`.
- Test: `tests/domain/test_journey_ranking.py`, `tests/test_journey_rank.py`.

### 9.2 Java (`server/`)
- `service/JourneyRankingClient.java` (giao diện) và `service/impl/HttpJourneyRankingClient.java` (`POST {AI_RECOMMENDATION_SERVICE_URL}/journeys/rank`, dùng bean `aiRecommendationRestTemplate`); record đầu vào và kết quả ở `domain/journey/`.
- `service/impl/JourneyRecommendationServiceImpl.java` (`rank`): theo `JOURNEY_RANKING_MODE` gọi client hoặc `JourneyScoreCalculator`; mọi lỗi thì dự phòng và ghi WARN (1.24).
- `config/JourneyProperties.java` (`rankingMode`), `application.properties`, `.env.example`, `scripts/init-env.mjs`, `docker-compose.yml`: biến mới `JOURNEY_RANKING_MODE`.
- DTO: `JourneyResponse.rankingModel`, `JourneyResponse.rankingModelVersion`, `JourneyResponse.contrib` ở từng hành trình qua `JourneyMapper`; OpenAPI annotation.
- Test: `FakeJourneyRankingClient`, `HttpJourneyRankingClientTest`, ca mới trong `JourneyRecommendationScenarioTest`.

### 9.3 Frontend
- `features/journey/types.ts`, `lib/journeyText.ts` (câu vì sao từ `contrib`), `RouteSummaryCard.tsx`, `DirectionsDetailView.tsx`, `lib/i18n/dictionaries/{vi,en}.json` (nhãn "AI xếp hạng" và "Xếp hạng theo quy tắc"). Màn hình chạm vào thì qua `approve ui`.

### 9.4 Tài liệu (bước 4)
ADR-0003 phần Sửa đổi (Q34), `docs/database/10-ai.md` nhật ký thiết kế (không migration, Q36), `docs/overview/`, `docs/api/`, DELIVERY.md ghi bảng Top-1, MRR, NDCG@3 thật và giới hạn dữ liệu mô phỏng (Q37).

### 9.5 Không làm (designed, not built)
Ghi lại lựa chọn thật của khách để huấn luyện lại, bảng mới, đồng ý `AI_PERSONALIZATION`, contextual bandit, LambdaMART, LLM (docs 04 §5.3, §5.4).

## 10. Phần 3: AI trình bày được (23/11/2026, SPECS 1.28 đến 1.34, Q41 đến Q44)

Kế hoạch chi tiết đã duyệt nằm ở `C:\Users\ADMIN\.claude\plans\fizzy-leaping-rocket.md`. Một backend cho công thức cước không đổi; Python không đọc hay ghi tiền; không thêm thư viện.

### 10.1 Python (`api/`)
- `scripts/collect_journey_candidates.py` (gọi server đang chạy, ghi `data/candidates.csv`), `scripts/simulate_journey_choices.py` (4 nhóm khách ảo, hạt giống cố định, ghi `data/journey_choices.csv` và `data/journey_choices.card.md`).
- `application/journey_training.py` (đọc CSV, chia 80/20 theo truy vấn, ước lượng β bằng `fit_betas`, bốn bộ xếp hạng, độ nhạy ±30%, ghi nguyên tử, giữ `.prev`), `application/journey_model_card.py` (thẻ mô hình, nghĩa quy đổi của β).
- `app/routers/journey.py` thêm `GET /journeys/model` và `POST /journeys/train` (khoá một lần chạy; lần thứ hai cùng lúc trả 409), `app/schemas/journey.py`, `app/dependencies.py` (xoá cache khi nạp lại), `Dockerfile` copy `data/`.
- Sửa `scripts/fit_journey_utility.py`, `scripts/evaluate_journey_ranking.py` để dùng `journey_training`.
- Test: `tests/domain/test_journey_training.py`, `tests/test_journey_model_api.py`.

### 10.2 Java (`server/`)
- `controller/AiModelController.java`, `service/AiModelService.java`, `service/impl/AiModelServiceImpl.java`, `service/AiModelClient.java`, `service/impl/HttpAiModelClient.java`, `dto/response/aimodel/*`, `mapper/AiModelMapper.java`.
- `config/AiRecommendationProperties.java` thêm `trainTimeoutMs` và bean RestTemplate dùng timeout dài; biến `AI_TRAIN_TIMEOUT_MS` ở `application.properties`, `.env.example`, `scripts/init-env.mjs`, `docker-compose.yml`.
- `db/migration/V51__ai_permissions.sql`: hai quyền `AI:READ`, `AI:MANAGE`, gán SYS_ADMIN (Q41).
- Giải thích: `RankedCandidate.probability` đi qua `PricedJourney.choiceProbability` và `JourneyResponse` (`JourneyMapper`), OpenAPI.
- Test: `FakeAiModelClient`, `AiModelServiceImplTest`, ca quyền (403 và 200) trong lớp kịch bản mới `AiModelScenarioTest`, ca `choiceProbability` trong `JourneyRecommendationScenarioTest`.

### 10.3 Frontend
- `app/(dashboard)/ai-models/page.tsx`, `features/aiModels/` (`AiModelScreen`, `ModelCard`, `MetricsChart`, `BetaTable`, `RetrainButton`), `services/aiModelService.ts`, `types/aiModel.ts`, `components/layout/navConfig.ts` (mục "Mô hình AI", quyền `AI:READ`), `lib/i18n/dictionaries/{vi,en}.json`.
- `features/journey/components/DirectionsDetailView.tsx`, `features/journey/types.ts`, `features/journey/lib/journeyText.ts` (xác suất và thanh đóng góp). Màn hình qua `approve ui`.

### 10.4 Tài liệu (bước 4)
`docs/database/10-ai.md` nhật ký thiết kế (hai quyền mới, không đổi bảng), `docs/overview/`, `docs/api/`, DELIVERY.md ghi số truy vấn thật, bảng số liệu thật và giới hạn dữ liệu mô phỏng (Q37).

### 10.5 Không làm (designed, not built)
Ghi lại lựa chọn thật của khách để huấn luyện lại, bảng mới, đồng ý `AI_PERSONALIZATION`, theo dõi trôi dạt, so sánh trực tuyến.

- Khung tài khoản demo ở trang đăng nhập hiện lại `fmc.sys-admin` (người dùng 23/11/2026): sửa `frontend/src/features/auth/lib/demoStaffEmails.ts`, bỏ cờ `hidden`.

## 11. Phần 4: trang quản trị dễ hiểu, nhiều tập dữ liệu, chọn thuật toán và phiên bản (23/11/2026, SPECS 1.35 đến 1.43, Q45 đến Q47)

Không thêm thư viện: `scikit-learn`, `numpy`, `joblib` đã có; tải CSV nhận thân `text/csv` (không dùng `python-multipart`); phía Spring dùng `MultipartFile` có sẵn của Spring MVC. Cước chỉ là đặc trưng; AI không tạo số tiền.

### 11.1 Python (`api/`)
- Cấu trúc ghi: `data/datasets/<datasetId>/{journey_choices.csv,card.json}` (có `builtin`), `data/candidates.csv` giữ nguyên; `models/journey/versions/<versionId>/{model.json|model.joblib,card.json}` và `models/journey/active.json`. Thư mục gốc đọc từ `AI_JOURNEY_DATA_DIR` và `AI_JOURNEY_RANK_MODEL_PATH` như hiện nay.
- `domain/journey_ranking.py`: thêm `classifier_features` (đặc trưng ứng viên, tương đối trong truy vấn và hồ sơ) và `rank_with_classifier` (xác suất chuẩn hóa trong truy vấn, không có `contrib`); `LOGIT` giữ `rank` cũ.
- `application/journey_datasets.py`: liệt kê, xem (thẻ, thống kê nhóm, 20 dòng đầu), tạo tập mô phỏng (từ `candidates.csv`, số truy vấn, tỉ lệ nhóm, hạt giống), lưu tập tải lên (kiểm tra cột, số nguyên không âm, mỗi truy vấn từ 2 ứng viên và đúng 1 nhãn, 5 MB, 20.000 dòng, tên do hệ thống đặt), giới hạn 20 tập tạo thêm (Q45, Q46).
- `application/journey_training.py` viết lại: `train(datasetId, algorithm)` với `LOGIT`, `DECISION_TREE`, `RANDOM_FOREST`, `GRADIENT_BOOSTING`, chia 80/20 theo truy vấn, bốn cách xếp hạng và độ nhạy, tạo phiên bản mới, không đổi mô hình đang phục vụ; `list_versions`, `activate_version` (Q46: tối đa 20 phiên bản, không xóa bản đang phục vụ; Q47).
- `application/journey_model_card.py`, `app/schemas/journey.py`, `app/routers/journey.py` (`GET /journeys/datasets`, `GET /journeys/datasets/{id}`, `POST /journeys/datasets/simulate`, `POST /journeys/datasets/upload`, `POST /journeys/train`, `GET /journeys/versions`, `POST /journeys/versions/{id}/activate`, `GET /journeys/model`), `app/dependencies.py` (nạp mô hình theo phiên bản đang phục vụ và xóa bộ nhớ đệm khi đổi).
- `scripts/simulate_journey_choices.py` ghi tập `builtin`; `scripts/fit_journey_utility.py` huấn luyện `LOGIT` trên `builtin` và đưa vào phục vụ.
- Test: `tests/domain/test_journey_ranking.py` mở rộng, `tests/test_journey_datasets.py`, `tests/test_journey_training.py`, `tests/test_journey_model_api.py`.

### 11.2 Java (`server/`)
- `AiModelClient` thêm: danh sách và chi tiết tập, tạo tập mô phỏng, gửi tập tải lên (`text/csv`), huấn luyện, danh sách phiên bản, đưa vào phục vụ. `HttpAiModelClient` dịch lỗi 409 (đang huấn luyện hoặc đã quá giới hạn), 422 (dữ liệu không hợp lệ), 404 (không có tập hoặc phiên bản), 503.
- `AiModelController` thêm `/ai-models/journey-ranking/datasets` (GET, GET `/{id}`, POST `/simulate`, POST `/upload` multipart), `/train` (POST), `/versions` (GET, POST `/{id}/activate`); `AI:READ` cho đọc, `AI:MANAGE` cho ghi; `AiModelServiceImpl` ghi `tblSystemLog` mỗi thao tác ghi.
- DTO `dto/request/aimodel/*`, `dto/response/aimodel/*`; mã lỗi mới trong `ErrorCode`; thông điệp trong `ResponseMessage`; `application.properties`, `.env.example`, `scripts/init-env.mjs`, `docker-compose.yml`: biến mới `AI_DATASET_MAX_UPLOAD` (giới hạn tệp tải lên của Spring, giá trị mẫu 5MB).
- Test: `AiModelServiceImplTest` (client giả), mở rộng `AiModelScenarioTest` (quyền, đường đi multipart).

### 11.3 Frontend
- `features/aiModels/components/`: làm lại `AiModelScreen.tsx` thành bốn tab (Tổng quan, Tập dữ liệu, Huấn luyện, Phiên bản); `OverviewTab.tsx` (câu diễn giải, ví dụ "trong 100 lần", mục gập "Chi tiết kỹ thuật" chứa `ModelMetrics.tsx` và bảng hệ số), `DatasetsTab.tsx`, `DatasetDetailDrawer.tsx`, `CreateDatasetModal.tsx`, `UploadDatasetModal.tsx`, `TrainTab.tsx`, `VersionsTab.tsx`; thay `RetrainButton.tsx` bằng nút "Huấn luyện phiên bản mới" trong `TrainTab`.
- `features/aiModels/lib/modelView.ts` thêm hàm diễn giải bằng lời (số lần trên 100, câu về chuyển tuyến); `services/aiModelService.ts`, `types/aiModel.ts`, `lib/i18n/dictionaries/{vi,en}.json`; `features/journey/components/AiBreakdown.tsx` ẩn thanh đóng góp khi phiên bản không có `contrib`. Màn hình qua `approve ui`.

### 11.4 Tài liệu (bước 4)
`docs/overview/`, `docs/api/`, `docs/database/10-ai.md` (không đổi bảng; ghi cấu trúc thư mục dữ liệu và phiên bản), DELIVERY.md ghi số liệu từng thuật toán chạy thật và giới hạn (nhãn mô phỏng; contrib chỉ có với LOGIT; huấn luyện trong Docker ghi vào ổ của container).

### 11.5 Không làm (designed, not built)
Chỉnh tham số huấn luyện (độ sâu cây, số vòng lặp), xóa tập dữ liệu từ giao diện, lưu bền ngoài container, học từ lựa chọn thật. (Xem, sửa tên và ghi chú, xóa phiên bản đã đưa vào phạm vi ngày 23/11/2026, SPECS 1.44 đến 1.46.)

### 11.6 Hành động trên phiên bản (23/11/2026, SPECS 1.44 đến 1.46, Q48, Q49)
- Python: `application/journey_errors.py` (`VersionInUseError`), `application/journey_model_store.py` (`update_version`, `delete_version`, bộ đếm số phiên bản không cấp lại), `app/schemas/journey.py` (`UpdateVersionRequest`, `label`, `description` trong thẻ), `app/routers/journey.py` (`PUT` và `DELETE /journeys/versions/{id}`).
- Java: `dto/request/aimodel/UpdateVersionRequest.java`, `JourneyModelCardResponse` thêm `label`, `description`; `AiModelClient`, `HttpAiModelClient`, `AiModelService`, `AiModelServiceImpl`, `AiModelController` (`PATCH` và `DELETE .../versions/{id}`, `AI:MANAGE`), `ResponseMessage`.
- Frontend: `VersionsTab.tsx` (cột hành động bằng biểu tượng có tooltip), `VersionDetailModal.tsx`, `EditVersionModal.tsx`, `services/aiModelService.ts`, `types/aiModel.ts`, `lib/i18n/dictionaries/{vi,en}.json`.
