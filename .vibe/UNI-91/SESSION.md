# SESSION — UNI-91

| Field | Value |
|---|---|
| Jira key | UNI-91 |
| Title | Gợi ý hành trình cho passenger: nhập điểm đi và điểm đến, hệ thống gợi ý các hành trình bus/metro |
| Opened | 2026-11-16 |
| Status | awaiting-1 |
| Asked by | human (UniBot) |
| Done when | Passenger nhập điểm đi và điểm đến (vị trí của tôi, địa điểm demo hoặc trạm) trên web `/journey` → nhận tối đa 3 hành trình bus/metro có cước từ `FareCalculator`, thời gian ước tính, hướng dẫn từng bước, một hành trình được đánh dấu "Gợi ý cho bạn"; xem gợi ý không ghi sổ cái; tests + API docs + overview + stage xong |
| Mode | auto |
| Plan file | `C:\Users\ADMIN\.claude\plans\fizzy-leaping-rocket.md` (đã duyệt 2026-11-16) |

## Lifecycle

| When (ISO-8601) | Step | Event | Note |
|---|---|---|---|
| 2026-11-16 | 1 | opened | mode=auto; Jira key UNI-91 do người dùng cấp |
| 2026-11-16 | 1 | SPECS.md DRAFT | Chờ Answer các dòng còn trống và `approve 1` |
| 2026-11-16 | 1 | `approve 1` | Q13, Q15 (a), Q18, Q20 đã điền theo "đồng ý đề xuất"; mọi Answer có chữ; SPECS APPROVED |
| 2026-11-16 | 2 | auto-advance: covered by approve 1 | Viết PLAN.md và TEST.md |
| 2026-11-16 | 2 | new questions | Q21 (đọc vé chỉ đọc), Q22 (làm tròn phút), Q23 (bán kính Trái Đất) hỏi và đã trả lời trong lúc lập kế hoạch |
| 2026-11-16 | 2 | PLAN.md + TEST.md written | 26 T, 22 U |
| 2026-11-16 | 3 | auto-advance: covered by approve 1 | Bắt đầu cài đặt backend, rồi frontend (ui=pending) |
| 2026-11-16 | 3 | backend coded | `mvnw compile` ok; chưa chạy kiểm thử (chưa approve 3). Bỏ địa danh theo lời người dùng (Q10 đổi) |
| 2026-11-16 | 3 | pull `feat/UNI-90` | Merge vào develop sạch; `stash pop` xung đột `OpenApiConfig.java`, đã gộp tay. `.env` bổ sung qua `node scripts/init-env.mjs` (GPS_STOP_RADIUS_METERS, TAP_SAME_TRIP_MINUTES, ZALOPAY_CALLBACK_URL). `Ring1WaiverCalculator` đổi chữ ký (cả điểm lên và xuống RING1, `CLAUDE.md` dòng 37): code UNI-91 đã theo; SPECS 1.9, Q12, Q11 cập nhật |
| 2026-11-16 | 3 | scope add: đặt PIN ngay ở bước thanh toán | Người dùng "Làm luôn trong task này". SPECS 1.18, Q25; PLAN mục 8; T28, T29. `OrderSummary.tsx`, `BuyTicketFlow.tsx`, vi/en; `npx tsc --noEmit` sạch |
| 2026-11-16 | 3→4 | `approve 3` | R1 = A: khôi phục form đặt PIN tại chỗ trong `OrderSummary.tsx`. `approvedThrough = 3`, step 4: viết và chạy kiểm thử |
| 2026-11-16 | 3 | rà soát tĩnh (`unipass-review`) | Kết luận `CHƯA CHẠY TEST`. Câu hỏi R1 (OrderSummary bị thay bằng hộp thoại chuyển sang trang Ví, trái Q25). Lỗi F1 (route địa chỉ chỉ kiểm tra chuỗi cookie) đã sửa. Đề xuất G1–G5. Chờ trả lời R1 và `approve 3` |
| 2026-11-16 | 3a | `approve ui` | Người dùng duyệt giao diện (`/journey` ba màn, hộp thoại chọn điểm, menu "Tìm đường", nút trên `/trips`, đặt PIN ở bước mua vé). `ui = approved`; chạy lint, check-i18n, check-design-tokens, rồi rà soát tĩnh |
| 2026-11-16 | 3a | ui change: hộp thoại chọn điểm trên máy tính trống và thô sơ | Từ 768 px: hộp thoại đặt giữa, nền mờ, hai cột (danh sách + bản đồ xem trước, rê chuột vào kết quả thì ghim hiện). Điện thoại giữ nguyên toàn màn hình. `PointPickerModal` (kiểu `PreviewSpot`), `PickerAddressTab`/`PickerStopsTab` (`onPreview`). `tsc` sạch, eslint 0 lỗi, `check-i18n` OK |
| 2026-11-16 | 3a | `npm run dev:https` lỗi: `mkcert -install` thất bại, Next quay về HTTP | Log người dùng dán. Thay bằng `frontend/scripts/dev-https.cjs`: cert không `-install` cho `localhost` + IP mạng nội bộ, `next dev --experimental-https` với cert đó, phát `/rootCA.crt` (cổng 3999) cho iPhone. Đã thử mkcert tạo cert với `192.168.1.78` thành công; `node --check` ok. Chưa chạy cả server (cổng 3000 đang có server dev của người dùng) và chưa thử trên điện thoại |
| 2026-11-16 | 3a | fix trên điện thoại: zoom khi mở hộp chọn điểm, "Vị trí của tôi" (Q32) | Ảnh iPhone mở `http://192.168.1.78:3000`, lỗi "page is not a secure context". Zoom do ô nhập < 16 px và `autoFocus`: nay 16 px, không tự lấy tiêu điểm trên thiết bị cảm ứng (`lib/device.ts`). Định vị cần HTTPS: thêm `npm run dev:https`, `.gitignore` bỏ `/certificates/`, sửa thông báo. `tsc` sạch, eslint 0 lỗi, `check-i18n` OK. Chưa thử trên điện thoại thật |
| 2026-11-16 | 3a | ui change: các trang trên điện thoại nhìn xấu | Người dùng: "sao các page vừa làm trên điện thoại nhìn xấu thế???". Rà theo `unipass-responsive-ui`: ô bấm ≥ 44 px, chữ cơ bản 16 px, vùng an toàn của hộp thoại, bỏ thanh xanh đặc chồng thanh header, bỏ khung lồng khung. Làm lại `RouteSummaryCard` (giờ và cước cỡ lớn, một dòng phụ), `RouteChain` (chip nhẹ, bus hổ phách, metro xanh), `DirectionsResultsView`, `DirectionsDetailView` (dòng thời gian một đường ray), ô A/B, nút tìm cỡ lớn, hộp thoại chọn điểm; bỏ phụ đề và breadcrumb ở trang chọn điểm để bản đồ cao hơn. `tsc` sạch, eslint 0 lỗi, `check-i18n` OK; `check-design-tokens` còn vi phạm có sẵn ở màn khác (approvals…), không ở file của task |
| 2026-11-16 | 3a | bug: hai chặng đi bộ liền nhau ở cuối hành trình | `JourneyPlanner` cho "đi bộ sang trạm bên cạnh" rồi "đi bộ từ trạm đó tới đích". Thêm `mergeFinalWalks`: gộp thành một chặng đi bộ từ trạm xuống xe, cộng mét và phút. `mvnw compile` sạch. Chưa chạy kiểm thử (T67 ở bước 4) |
| 2026-11-16 | 3a | ui change: thông tin lộ trình rõ hơn (lên ga nào, xe nào, xuống ga nào) | Backend: `PricedLeg.towardsName` và `JourneyLegResponse.towards` (tên điểm cuối của chiều tuyến), `mvnw compile` sạch. Frontend: `DirectionsDetailView` làm lại thành các bước đánh số có đường nối; `journeyService` mặc định `towards` rỗng cho server cũ. `tsc` sạch, eslint 0 lỗi, `check-i18n` OK |
| 2026-11-16 | 3a | bug: "Quãng đường NaN km" | `totalDistanceM` có trong mã đã biên dịch (`JourneyMapperImpl` dòng 79) nên backend người dùng đang chạy nhiều khả năng là bản cũ. `journeyService` thêm `withDefaults`: thiếu `stops` thì rỗng, thiếu `totalDistanceM` thì cộng `distanceM` các chặng. `tsc` sạch, eslint 0 lỗi |
| 2026-11-16 | 3a | ui change: kết quả tìm đường hiện toạ độ thay vì tên điểm | Server chỉ biết toạ độ nên đặt nhãn là số. `DirectionsScreen` thay nhãn A/B của kết quả bằng tên người dùng đã chọn (địa chỉ, tên trạm, "Vị trí của tôi", điểm trên bản đồ có tên gõ); ảnh hưởng cả màn kết quả, màn thông tin lộ trình và chú thích ghim. `tsc` sạch, eslint 0 lỗi |
| 2026-11-16 | 3a | ui change: địa chỉ không có trong danh sách gợi ý | Người dùng gõ `220 Nguyễn Trãi`, Photon chỉ ra đường, không có số nhà. Thêm "Không thấy đúng địa chỉ của bạn? Chọn vị trí chính xác trên bản đồ": chuyển tab Bản đồ mở gần kết quả đầu, điểm chọn lấy tên đã gõ. `PickerAddressTab`, `PickerMapTab`, `PointPickerModal`. `tsc` sạch, eslint 0 lỗi, `check-i18n` OK |
| 2026-11-16 | 3a | ui change: ô chọn điểm bị tràn khi địa chỉ dài | Cột lưới của hai ô A/B tự giãn theo chữ nên tràn khung. Đổi sang cột `minmax(0,1fr)`, thêm `min-w-0` cho ô, nhãn tối đa 2 dòng (`line-clamp-2`) có `title` đầy đủ. `tsc` sạch, eslint 0 lỗi |
| 2026-11-16 | 3a | ui change: tab Bản đồ mở quanh vị trí của người dùng | `PickerMapTab` gọi `locate` khi mở; `PointsMap` thêm `focus` (căn giữa khi chưa chọn điểm) và `here` (chấm xanh); sửa con trỏ chữ thập chưa áp dụng khi tạo bản đồ. `tsc` sạch, eslint 0 lỗi, `check-i18n` OK |
| 2026-11-16 | 3a | ui change: chọn điểm bằng hộp thoại toàn màn hình ba tab (Q31) | Người dùng yêu cầu; hỏi nơi lưu "điểm mới đi", chọn localStorage 8 điểm không lưu vị trí thiết bị (đổi Q27). `PointPickerModal` + `PickerAddressTab`/`PickerMapTab`/`PickerStopsTab`, `DirectionsPointField`, `lib/recentPoints.ts`; xóa `JourneyPointPicker`; bỏ chế độ chọn trên bản đồ của trang. `tsc` sạch, eslint 0 lỗi, `check-i18n` OK |
| 2026-11-16 | 3a | ui change: "Vị trí của tôi" chuẩn và ổn định (Q30) | Đọc W3C Geolocation và MDN (qua web-fetch). Viết `lib/locate.ts` (chờ vị trí đầu tiên, nguồn thô + chính xác, đếm giờ sau khi quyền được cấp, `denied` trả lỗi ngay, không an toàn báo cách mở, nêu lý do và chi tiết, hủy được); picker dùng nó; hiện ±sai số, cảnh báo gần đúng/ngoài Hà Nội. `tsc` sạch, eslint 0 lỗi. Chưa thử trên trình duyệt thật |
| 2026-11-16 | 3a | ui change: bản đồ full width và full height | Người dùng: "cho bản đồ bên dưới full width và height". Khung bản đồ bù phần đệm của trang (`-mx-3 sm:-mx-6 md:-mx-8`), bỏ bo góc, chiếm hết chiều cao còn lại (`flex-1`, tối thiểu 22 rem; gốc màn có `min-h` theo chiều cao khung nhìn). `tsc` sạch, eslint 0 lỗi |
| 2026-11-16 | 3a | ui change: phần chọn điểm thành một khối cố định phía trên bản đồ | Người dùng: "chỗ nhập điểm đi và điểm đến là 1 section hiện cố định ngay bên trên bản đồ thay vì 1 popup hiện trồng lên bản đồ". `DirectionsSearchView` viết lại: khối A/B + ưu tiên + nút tìm nằm trên, bản đồ riêng bên dưới (ô A/B cạnh nhau từ `md`, xếp dọc trên điện thoại); chọn trên bản đồ thì khối báo, bản đồ có viền và cuộn vào tầm nhìn; bỏ thu gọn. `tsc` sạch, eslint 0 lỗi |
| 2026-11-16 | 3a | ui change: "Vị trí của tôi" báo lỗi rồi vài giây sau mới có vị trí | Không còn chỗ nào khác dùng định vị, không có header chặn quyền. Đổi từ một lần `getCurrentPosition` sang `watchPosition` chờ tối đa 30 s, chấp nhận vị trí cũ ≤ 10 phút, chỉ báo lỗi khi bị chặn quyền hoặc hết 30 s; báo đúng lý do. Dọn cảnh báo lint của `JourneyPointPicker`, lỗi `react-hooks/refs` của `JourneyMap`; `tsc` sạch, eslint 0 lỗi |
| 2026-11-16 | 3a | ui change: chưa duyệt, đẹp hơn và sửa tìm địa chỉ | Q29. Photon qua route `/api/geocode`, thử dạng ngắn hơn, nêu lý do khi rỗng; thẻ chọn điểm thiết kế lại (nút tròn, đường chấm, thu gọn, thanh chọn trên bản đồ); `tsc` sạch; chờ `approve ui` |
| 2026-11-16 | 3a | ui change: menu "Tìm đường" và giao diện 3 màn như ảnh mẫu | Q27 (bỏ lịch sử), Q28. Backend thêm `totalDistanceM`, `stops` của chặng xe (`mvnw compile` sạch). Frontend: `DirectionsScreen` + Search/Results/Detail view, `PointsMap` (ghim A/B có ping, bấm bản đồ để chọn), `JourneyMap` vẽ qua các điểm dừng, menu `nav.directions` trong sidebar và thanh dưới; xoá `JourneyScreen`, `JourneyResultCard`, `MapPickModal`; `npx tsc --noEmit` sạch; chờ `approve ui` |
| 2026-11-16 | 3a | ui change: chưa duyệt, nhập điểm tùy ý | Người dùng: điểm đi/đến phải nhập tùy ý, không chỉ ga. Hỏi hai lần, chọn gõ địa chỉ + bản đồ + vị trí của tôi. Q26; Photon duyệt và ghi vào bảng công cụ của orchestrator. `geocode.ts`, `MapPickModal.tsx`, `JourneyPointPicker.tsx` viết lại; `tsc` sạch; chờ `approve ui` |
| 2026-11-16 | 3a | frontend coded, ui=pending | `npx tsc --noEmit` sạch; chờ `approve ui` |
| 2026-11-16 | 1 | (lịch sử) `approve 1` chưa hợp lệ | Người dùng "đồng ý đề xuất + approve 1"; đã chép Q12, Q15 (b)(c), Q16, Q17, Q19. Còn trống: Q13, Q15 (a), Q18, Q20, nên giữ step 1 |

## Source search

| When | What read | Result |
|---|---|---|
| 2026-11-16 | `docs/specs/architecture/04-huong-dan-ai-goi-y-hanh-trinh.md` | Kiến trúc RAPTOR + xếp hạng; Q0–Q10 đã đồng ý 13/11 |
| 2026-11-16 | `docs/specs/architecture/05-huong-dan-tich-hop-goi-y-hanh-trinh-tu-dia-chi.md` §9.2 | Q0–Q20 đã chốt 13/11, yêu cầu chép vào Answer của SPECS khi mở task |
| 2026-11-16 | `docs/database/00-danh-gia-va-pham-vi.md` | Gợi ý hành trình **không** có trong P0; bảng AI chỉ có `tblTicketRecommendation`, `tblFraudAlert`, `tblAiModelRegistry` |
| 2026-11-16 | `docs/database/02-organization-network.md` §4 (`tblStop`, `tblRoute`, `tblRouteVariantStop`) | Có `Latitude/Longitude`, `ZoneCode`, `RouteKind`, `IsSubsidized`; cự ly hai tuyến khác nhau không cộng gộp |
| 2026-11-16 | `docs/database/04-fare-product-catalog.md` | Ba vé seed đều `CoverageScope = MULTIMODAL` |
| 2026-11-16 | `docs/specs/architecture/03-giao-dien-module.md` | `FareQuote`, `NetworkQuery`, `TicketLifecycle`; dòng 64: phần AI không gọi `Wallet` |
| 2026-11-16 | `docs/specs/tuan-anh/srs-10a-goi-y-ve.md` UP-AI-04 | Phần AI không đổi số dư, sổ, giá, vé |
| 2026-11-16 | Code `server/` (khảo sát chỉ đọc) | Chưa có planner; `StopResponse` thiếu tọa độ; 5 cặp bus–metro cùng tọa độ trong seeder; migration mới nhất V43 |
| 2026-11-16 | `docs/overview/` | Chưa có trang cho gợi ý hành trình (UNI-24, UNI-37, UNI-59 liên quan) |

## References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| QCVN 01:2021/BXD mục 2.9.3.3 | văn bản pháp lý | https://congbaocdn.chinhphu.vn/CongBaoCP/VanBan/2021/5/33751/35832-1-2021599-60001-2021-tt-bxd.pdf | đã đồng ý 13/11 (docs 05 §9.1) | Căn cứ 500 m và 200 m |
| NZTA Waka Kotahi, Getting to and from public transport, Table 1 | tài liệu hướng dẫn | https://fyi.org.nz/request/15674/response/61509/attach/3/Forming%20guidance%20from%20Waka%20Kotahi%20attachment%20NZPTDG%20Getting%20to%20and%20from%20public%20transport%20v13%20Jacobs%2016032021%20002.pdf | đã đồng ý 13/11 | Căn cứ 80 m/phút |
| RAPTOR (Delling, Pajor, Werneck 2015) | thuật toán | DOI 10.1287/trsc.2014.0534 | đã đồng ý 13/11 | Tự cài, không thêm thư viện |
| Leaflet 1.9.4 | thư viện | đã có trong `docs/agent/orchestrator.md` | đã duyệt 2026-11-10 | Dùng lại cho bản đồ đoạn đi bộ |

| 2026-11-16 | step 4 | approve 4 (người dùng, lặp lại 2 lần sau khi được báo thiếu) | Đã báo còn thiếu: test dịch vụ T11-T15/T27, Vitest frontend, TEST.md Result, docs/overview, docs/api, review chain. Người dùng vẫn duyệt; ghi rõ chưa làm vào SPECS 6 và DELIVERY |
