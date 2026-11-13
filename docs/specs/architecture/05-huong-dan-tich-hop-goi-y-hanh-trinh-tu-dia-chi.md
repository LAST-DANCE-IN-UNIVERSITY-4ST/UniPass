# Hướng dẫn tích hợp: "Tôi đang ở đây, tôi muốn đến A, đi thế nào?"

| Mục | Giá trị |
|---|---|
| Vai trò | Tài liệu **đề xuất và hướng dẫn từng bước**, viết cho người làm code và người bảo vệ đồ án. Không phải SRS. Mọi câu hỏi `[Q#]` đã có quyết định ngày 13/11/2026, ghi ở mục 9.2; khi mở task code, chép các quyết định đó vào ô Answer của `SPECS.md` |
| Ngày | 13/11/2026. Hạn nộp 20/11/2026 |
| Đọc kèm | `04-huong-dan-ai-goi-y-hanh-trinh.md` (phần lõi: tìm đường và xếp hạng). Tài liệu này chỉ thêm **cửa trước**: nhận địa chỉ hiện tại và nơi cần đến, thêm đoạn đi bộ, và viết hướng dẫn từng bước |
| Khóa cứng | AI không ghi số tiền. Công thức cước chỉ ở Spring Boot (`FareCalculator`). Tiền là số nguyên đồng, cự ly là số nguyên mét |

---

## 1. Câu chuyện cần giải quyết

Giáo viên đề xuất: *"Tôi là người không biết đường. Tôi có địa chỉ hiện tại, tôi muốn đến vị trí A. AI hãy cho tôi biết đi như thế nào."*

Ví dụ: Lan đang đứng ở phố Tây Sơn, muốn đến Hồ Gươm. Lan **không biết** ga nào gần mình, **không biết** đi tuyến nào, **không biết** xuống đâu. Lan chỉ biết hai nơi: chỗ mình đứng và chỗ mình muốn đến.

Tài liệu `04` đã giải quyết được phần giữa: nếu biết **ga lên** và **ga xuống** thì tìm được các cách đi và xếp hạng. Nhưng nó đòi khách tự biết ga. Tài liệu này nối thêm hai đầu:

```text
   [Chỗ Lan đứng]                                            [Hồ Gươm]
         │                                                        ▲
   (1) đi bộ ra trạm gần nhất                       (5) đi bộ từ trạm cuối đến nơi
         ▼                                                        │
   [Trạm lên] ── (2) tìm đường, (3) tính cước, (4) xếp hạng ──► [Trạm xuống]
                  └──────────── phần lõi của tài liệu 04 ─────────┘
```

---

## 2. Bức tranh một trang

Khách nhập hai ô, hệ thống làm sáu việc, mỗi việc có một chủ rõ ràng:

| # | Việc | Ai làm | Có phải AI không |
|---|---|---|---|
| 1 | Hiểu "chỗ tôi đứng" và "nơi cần đến" là tọa độ nào | Màn hình + dịch vụ địa điểm | Không (tra bảng, định vị) |
| 2 | Tìm các trạm gần mỗi đầu, tính đoạn đi bộ | Java (`NearestStopFinder`) | Không (công thức khoảng cách) |
| 3 | Tìm các cách đi giữa trạm lên và trạm xuống | Java (`JourneyPlanner`, tài liệu 04) | Không (thuật toán đồ thị) |
| 4 | Tính cước từng chặng xe | Java (`FareCalculator`, có sẵn) | Không (công thức đã khóa) |
| 5 | **Xếp hạng** các cách đi theo khách (nhanh, rẻ, ít chuyển, có vé tháng) | Java hoặc FastAPI (tài liệu 04) | **Có**: mô hình lựa chọn rời rạc |
| 6 | Viết hướng dẫn từng bước bằng câu dễ hiểu | Java (`JourneyGuideBuilder`, mẫu câu) | Không cần LLM |

Điểm cần nhớ khi trả lời hội đồng: **phần AI là bước 5 (xếp hạng cá nhân hóa)**. Các bước còn lại là thuật toán tất định, nên đúng, kiểm thử được và không bịa số.

---

## 3. Giải thích từng bước bằng ví dụ

Số trong ví dụ dưới đây là **minh họa để hiểu**, không phải số kiểm thử. Số kiểm thử thật lấy từ spec (mục 8).

### Bước 1. Biết khách đang ở đâu và muốn đến đâu

- **Điểm đi** có ba cách nhập, chọn một:
  1. Nút **"Vị trí của tôi"**: trình duyệt cho tọa độ (cần người dùng cho phép, cần HTTPS hoặc localhost).
  2. Gõ tên một **địa điểm** trong danh sách địa điểm demo (ví dụ "Hồ Gươm", "ĐH Bách Khoa", "Ga Cát Linh").
  3. Chọn trực tiếp một **trạm** trên bản đồ hoặc trong danh sách.
- **Điểm đến**: gõ tên địa điểm hoặc trạm, hệ thống gợi ý khi gõ.
- Kết quả của bước này luôn là **một tọa độ** (vĩ độ, kinh độ) cho mỗi đầu.

Hiện trạng (đã kiểm trong repo): API `/stops` trả mã, tên, loại, vùng, trạng thái của trạm, **chưa trả tọa độ**; tọa độ chỉ có ở `/routes/{id}/stop-sequence` cho từng tuyến. Chưa có bảng hoặc API địa điểm (POI). File `seed/transerco-terminal-places.json` chỉ giữ tọa độ hai đầu bến của từng tuyến, ghi rõ "display only". Vì vậy cần làm mới phần danh sách địa điểm demo (xem bước làm số 2, mục 5).

### Bước 2. Tìm trạm gần nhất và tính đoạn đi bộ

Ý tưởng: không ép khách ra đúng một trạm. Hệ thống lấy **vài trạm gần nhất** trong một bán kính, mỗi trạm là một lựa chọn "điểm lên", rồi để bước 3 quyết định cái nào cho đường tốt nhất.

```text
Lan đứng ở P. Tây Sơn (tọa độ P)
  Trạm A cách 220 m  → đi bộ ≈ 3 phút
  Trạm B cách 480 m  → đi bộ ≈ 6 phút
  Trạm C cách 1,2 km → ngoài bán kính, bỏ
```

- Khoảng cách tính bằng công thức Haversine trên vĩ độ, kinh độ, **làm tròn thành số nguyên mét**.
- Thời gian đi bộ = mét ÷ tốc độ đi bộ. Giữ ở dạng số nguyên phút, ghi rõ là **ước tính**.
- Làm tương tự ở đầu **điểm đến**: các trạm gần Hồ Gươm là các "trạm xuống" có thể.
- Hai con số đọc từ cấu hình, không hard-code: **bán kính tìm trạm 500 m** và **tốc độ đi bộ 80 m/phút**. Căn cứ và link ở mục 9.1.
- Quét 500 m trước. Nếu có ít nhất một trạm thì dùng các trạm đó. Nếu không có trạm nào thì quét lại trong **1.000 m**. Lần 1.000 m vẫn không có trạm thì báo "không có trạm gần". Mỗi lần quét **hiển thị và đưa vào bộ tìm đường tối đa 7 trạm gần nhất**, xếp theo khoảng cách tăng dần (hai trạm cùng khoảng cách thì xếp theo mã trạm). Quy tắc chỉ phụ thuộc vào dữ liệu, **không phụ thuộc thời gian chạy**, nên cùng đầu vào luôn cho cùng kết quả. 1.000 m và 7 trạm là điều kiện vận hành đã chốt ngày 13/11/2026, không phải câu trong QCVN.

### Bước 3. Tìm các cách đi giữa trạm lên và trạm xuống

Đây là `JourneyPlanner` ở tài liệu `04` (RAPTOR hai tiêu chí: thời gian và số lần chuyển). Điểm khác duy nhất so với tài liệu `04`: **đầu vào là một tập trạm kèm "chi phí đi bộ"** thay vì một trạm duy nhất.

```text
Đi bộ 3 phút → Trạm A ─ Bus 04 ─┐
                                 ├─ chuyển tại Ga X ─ Metro 2A ─ Ga Y → đi bộ 4 phút → Hồ Gươm
Đi bộ 6 phút → Trạm B ─ Bus 12 ─┘ (đi thẳng, không chuyển) ───────── Trạm Z → đi bộ 9 phút
```

Mỗi cách đi là một danh sách **chặng**: đi bộ, xe buýt, đi bộ (chuyển), tàu metro, đi bộ. Giữ lại các cách đi **không bị cách khác thắng ở cả ba mặt**: thời gian, cước, số lần chuyển (tập Pareto, tài liệu `04` mục 5.1).

### Bước 4. Tính cước từng chặng xe

Với mỗi chặng xe buýt hoặc metro, gọi **đúng một** `FareCalculator` với cự ly nguyên số mét giữa hai trạm trên cùng một biến thể tuyến. Chặng đi bộ không có cước.

Các quy tắc khóa cần hiển thị đúng (nguồn: `CLAUDE.md`):

- Cước điện tử không làm tròn lên. Bus 3.000 + 450 mỗi km; metro 8.000 + 850 mỗi km.
- Khách có vé tháng: chặng nằm trong vé không trừ ví, hiển thị "đã bao gồm trong vé", không hiển thị 0đ khô khan.
- Lên xe tại điểm dừng thuộc Ring 1 trong cửa sổ 01/07/2026 đến 30/06/2027: miễn phí (trừ xe buýt du lịch).
- Xe buýt điện tử **giữ tiền đến cuối tuyến**; số hiển thị phải là **cước thực đi** (đến điểm xuống). Nhắc khách quẹt xuống để được hoàn phần dư.

Chuyển Bus ↔ Metro có được giảm cước hay không: spec chưa nói, là `[Q5]`; mặc định cộng hai cước.

### Bước 5. Xếp hạng theo khách (phần AI)

Giữ nguyên như tài liệu `04` mục 5.2: mỗi cách đi có một điểm hữu dụng, tính từ thời gian trên xe, thời gian chờ, **thời gian đi bộ**, số lần chuyển và cước quy đổi. Điểm mới ở tài liệu này: đoạn đi bộ đầu và cuối là một đặc trưng, vì người lớn tuổi hoặc ví thấp cảm nhận đi bộ dài khác nhau.

Kết quả: một cách đi được gắn "Gợi ý cho bạn", hai cách còn lại là phương án thay thế.

### Bước 6. Viết hướng dẫn từng bước

Đây là điểm trả lời **thẳng** câu hỏi của giáo viên ("đi như thế nào"). Hướng dẫn được sinh từ mẫu câu có tham số, mọi con số lấy từ kết quả bước 2 đến 5, **không dùng LLM**, nên không thể bịa:

```text
Gợi ý cho bạn · khoảng 40 phút · 23.110đ · 1 lần chuyển
 1. Đi bộ 220 m (khoảng 3 phút) đến trạm "A".
 2. Lên xe buýt tuyến 04, đi 6 điểm dừng, xuống tại "Nguyễn Trãi".
    Nhớ quẹt xuống khi xuống xe để được hoàn phần tiền đã giữ.
 3. Đi bộ 250 m (khoảng 3 phút) sang ga "X".
 4. Lên metro tuyến 2A, xuống tại ga "Y".
 5. Đi bộ 300 m (khoảng 4 phút) đến Hồ Gươm.
```

Mẫu câu có hai ngôn ngữ vi/en trong từ điển giao diện (quy tắc `unipass-frontend`). Thời gian luôn kèm chữ "khoảng" (ước tính); cước là số chính xác.

---

## 4. Luồng dữ liệu giữa các thành phần

```text
Màn hình (Next.js)                     Spring Boot                          FastAPI (tùy chọn)
   │  GET /places/search?q=ho gu          │
   │ ───────────────────────────────────► │  PlaceSearchService: tra danh sách địa điểm
   │ ◄─────────────────────────────────── │  [{placeId, name, lat, lng}]
   │                                       │
   │  POST /journeys/recommend             │
   │  {origin:{type,lat,lng|stopId|placeId},
   │   destination:{...}, departAt, priority, maxTransfers}
   │ ───────────────────────────────────► │ 1. NearestStopFinder: trạm gần + đoạn đi bộ (hai đầu)
   │                                       │ 2. JourneyPlanner: các cách đi (tập Pareto)
   │                                       │ 3. FareCalculator: cước từng chặng xe
   │                                       │ 4. xếp hạng ───────────────────────► /journeys/rank (timeout 2 s)
   │                                       │    lỗi hoặc timeout → xếp hạng mặc định ngay trong Java
   │                                       │ 5. JourneyGuideBuilder: câu hướng dẫn
   │ ◄─────────────────────────────────── │ {recommended, journeys[{legs[], durationMin, transfers,
   │                                       │   totalFareVnd, guide[], why[]}], model:{fallback}}
```

Đây là cùng mẫu đã chạy ở UNI-37 (Spring Boot tính tiền trước, FastAPI chỉ trả điểm, lỗi thì rơi về mặc định).

Mỗi chặng (`leg`) có `mode` là `WALK`, `BUS` hoặc `METRO`. Chặng `WALK` chỉ có `distanceM` và `minutes`, **không có** `fareVnd`. Chặng xe có `routeCode`, trạm lên, trạm xuống, `distanceM`, `fareVnd` (số nguyên đồng, từ `FareCalculator`).

---

## 5. Các bước làm theo thứ tự (cho người code)

Quy trình repo bắt buộc: gọi `UniBot <jira-key> <việc>`; không code khi chưa `approve 2`; chưa có mã Jira thì hỏi, không tự đặt.

| # | Việc | Sản phẩm | Ghi chú |
|---|---|---|---|
| 0 | Chốt các `[Q]` ở mục 9 và mở rộng phạm vi | Bảng Answer trong `SPECS.md` | Tính năng này **không có trong P0**; phải ghi quyết định mở rộng |
| 1 | Cho API trạm trả tọa độ | `StopResponse` có `latitude`, `longitude` (số thập phân 6 chữ số, như các API chuyến đã có) hoặc API `GET /stops/nearby` | Chỉ thêm trường, không đổi bảng |
| 2 | Danh sách địa điểm demo | File seed `places.json` (tên, tọa độ, loại) và `PlaceSearchService` tìm theo tên không phân biệt hoa thường, bỏ dấu | **Không** gọi dịch vụ bản đồ bên ngoài; thêm bảng thì phải hỏi (`[Q6]`); mặc định đọc từ file seed |
| 3 | `NearestStopFinder` (hàm thuần) | Test: tọa độ cố định, ra đúng thứ tự trạm gần và số mét nguyên | Đặt cạnh `JourneyPlanner` trong `service.calculator` |
| 4 | `JourneyPlanner` nhận tập trạm đầu và cuối kèm thời gian đi bộ | Test đối chiếu vét cạn (tài liệu `04` mục 10.2) | Kiểm tra mạng demo **có cặp bus và metro đủ gần nhau** để có chuyển tuyến (`[Q8]`) |
| 5 | Nối `FareCalculator` cho từng chặng xe | Test ca đã khóa: 8.595; 18.625 | Không tính lại cước ở Python |
| 6 | Xếp hạng + `fallback` | Test: FastAPI lỗi vẫn có kết quả (`fallback=true`) | Theo tài liệu `04` mục 8, bước 4 |
| 7 | `JourneyGuideBuilder` | Test: mẫu câu đúng số mét, số điểm dừng, nhắc quẹt xuống | Mọi số lấy từ kết quả tính, không tự viết |
| 8 | Màn hình: ô điểm đi, điểm đến, thanh ưu tiên, thẻ kết quả, danh sách bước, bản đồ | Màn `/journey` (tên do task chốt) | Qua `approve ui` trước khi chạy lint và test |
| 9 | Trang quản trị mô hình AI cho đội kỹ thuật | API đọc, API bật/tắt, màn danh sách (mục 5.1) | Làm sau bước 6; có thể cắt phần "trạng thái chạy" nếu hết thời gian |
| 10 | OpenAPI, overview, `DELIVERY.md`, nhật ký thiết kế | `docs/api/`, `docs/overview/` | Theo `unipass-api-docs`, `unipass-overview-docs` |

Quy tắc code của repo cần nhớ: trả `ApiResponse<T>`, lỗi bằng `AppException`, ghi `tblSystemLog`, chuyển entity sang DTO **chỉ qua MapStruct**, mọi hằng số chưa có nguồn đọc từ cấu hình (`.env` và `frontend/.env.example`).

### 5.1 Trang quản trị mô hình AI cho đội kỹ thuật

Đã có mô hình AI thì đội kỹ thuật cần biết nó đang chạy thế nào và có cách tắt khi chạy sai. Hiện trạng đã kiểm trong repo: có bảng `tblAiModelRegistry` (nhóm P0, hiện một dòng cho model gợi ý vé) và lớp `AiModelRegistryRepository`; **chưa có API hay màn hình quản lý model**. Theo `docs/database/10-ai.md`, **không sửa hàng model đã dùng để chấm điểm**; đổi phiên bản bằng dòng mới.

Bản nhỏ cho đợt này, ưu tiên **chỉ đọc**, kèm một thao tác khẩn cấp:

| Khối | Nội dung | Ghi chú |
|---|---|---|
| Danh sách model | Mã, mục đích, thuật toán, phiên bản, trạng thái, ngày tạo | Đọc từ `tblAiModelRegistry` |
| Trạng thái chạy | Số lần gọi, tỷ lệ lỗi, tỷ lệ rơi về cấu hình mặc định (`fallback`) trong 24 giờ và 7 ngày | Cần thu số liệu gọi (ví dụ từ `tblSystemLog`); **cắt đầu tiên nếu hết thời gian** |
| Tham số đang dùng | Các hệ số xếp hạng `β` và nguồn của từng số | **Chỉ xem.** Không chỉnh trên màn hình: đổi `β` làm đổi thứ hạng khách thấy, phải qua duyệt |
| Bật/tắt | Chuyển trạng thái model; khi tắt, hệ thống dùng xếp hạng mặc định trong Java (`fallback`) | Nút khẩn cấp; bắt buộc nhập lý do |
| Lịch sử | Ai bật hoặc tắt, lúc nào, lý do | Ghi `tblSystemLog` (không thêm bảng; thêm bảng phải hỏi, `[Q19]`) |

Luật phải giữ:

- **Quyền riêng**, tách khỏi quyền nhân viên vận hành: ví dụ `AI:READ` (xem) và `AI:MANAGE` (bật/tắt). Tên quyền và vai trò nào được cấp là `[Q17]`.
- Trang chỉ nằm ở khu dành cho nhân viên hệ thống, không lộ cho hành khách và nhân viên Transeco hoặc Metro.
- Bật/tắt chỉ đổi trạng thái, không sửa hàng đã dùng để chấm điểm; phiên bản mới là dòng mới qua migration Flyway.
- Không đụng đường tiền; xem hay tắt model không tạo dòng sổ cái nào (cùng bất biến tiền ở mục 7).

Các bước, theo quy tắc lớp của repo (controller → service → repository):

| # | Việc | Ghi chú |
|---|---|---|
| a | `GET /ai-models` (danh sách) và `GET /ai-models/{modelCode}` (chi tiết, tham số) | Quyền `AI:READ`; `ApiResponse<T>`; DTO qua MapStruct |
| b | `PATCH /ai-models/{modelCode}/status` (bật hoặc tắt, có `reason`) | Quyền `AI:MANAGE`; ghi `tblSystemLog` kèm người làm và lý do; trả 404 nếu model không có |
| c | `JourneyRecommendationService` đọc trạng thái model trước khi gọi FastAPI | Tắt thì dùng xếp hạng mặc định trong Java, `fallback=true`, không lỗi |
| d | Màn hình danh sách và ngăn chi tiết, nút bật/tắt có hộp xác nhận và ô lý do | Theo `unipass-design-system`; vi/en; qua `approve ui` |
| e | Test: người không có quyền bị 403; tắt model thì gợi ý vẫn trả kết quả; mọi lần đổi trạng thái có dòng nhật ký | Kỳ vọng do người duyệt ghi vào `SPECS.md` |

**Không làm trong đợt này** (ghi "designed, not built"): huấn luyện hoặc tải model mới từ giao diện, chỉnh `β` trực tiếp, kiểm thử A/B, tự động hạ cấp theo ngưỡng lỗi. Các việc đó cần cơ chế người lập và người duyệt và thêm bảng.

---

## 6. Điều gì **không** làm, và vì sao

| Không làm | Lý do |
|---|---|
| Gọi dịch vụ tìm địa chỉ bên ngoài (geocoding, bản đồ chỉ đường) | Nguồn ngoài, giấy phép và mạng không chắc chắn lúc demo; cần được duyệt (`CLAUDE.md`: hỏi trước khi dùng công cụ ngoài). Danh sách địa điểm demo đủ để chứng minh luồng |
| Dùng LLM để hiểu câu tự do hoặc viết hướng dẫn | LLM có thể bịa tuyến hoặc số tiền; cần duyệt công cụ mới (`[Q9]` ở tài liệu `04`). Mẫu câu có tham số an toàn hơn. Nếu sau này được duyệt, LLM chỉ **đổi câu của khách thành điểm đi và điểm đến có cấu trúc**, rồi mọi thứ sau đó vẫn tất định |
| Chỉ đường đi bộ chi tiết theo phố (rẽ trái, rẽ phải) | Cần dữ liệu đường bộ; ngoài phạm vi. Đoạn đi bộ chỉ hiển thị khoảng cách và thời gian ước tính, đường thẳng trên bản đồ |
| Thời gian thực, vị trí xe thật | Hệ thống chưa có vị trí xe; tài liệu `04` đã xử lý bằng nhãn "ước tính" |
| Ghi lịch sử gợi ý vào cơ sở dữ liệu | Hành trình là phép tính tức thời; thêm bảng phải hỏi (`[Q7]` ở tài liệu `04`) |

---

## 7. Kiểm thử (lấy số từ spec, không tự bịa)

Ca bắt buộc nếu task đụng tới cước (nguồn `CLAUDE.md`): metro 2A ga 1 → ga 2 là 8.595; ga 1 → ga 12 là 18.625; vé 300.000 chia 216.585 + 83.415. Hành trình **không được làm đổi** phân bổ này và **không được ghi dòng sổ cái nào**.

Ca riêng của tính năng này, kỳ vọng do người duyệt ghi vào `SPECS.md` trước khi viết test:

| Ca | Điều cần chứng minh |
|---|---|
| Điểm đi gần một trạm | Trả trạm đó đầu tiên, số mét nguyên, thời gian đi bộ đúng công thức |
| Không có trạm trong 500 m, rồi cũng không có trong 1.000 m | Trả thông báo rõ ràng "không có trạm gần", không lỗi 500 |
| Không có trạm trong 500 m nhưng có trong 1.000 m | Dùng kết quả quét 1.000 m |
| Có hơn 7 trạm trong bán kính | Chỉ trả 7 trạm gần nhất, đúng thứ tự khoảng cách; hai trạm cùng khoảng cách xếp theo mã trạm |
| Điểm đi và điểm đến cùng một chỗ | Lỗi nghiệp vụ rõ ràng |
| Hai đầu không nối được | Trả danh sách rỗng, không lỗi |
| Có vé tháng | Cước biên các chặng trong vé là "đã bao gồm", thứ hạng đổi so với người dùng ví |
| Điểm lên ở Ring 1 trong cửa sổ miễn phí | Chặng đầu miễn phí, trừ xe buýt du lịch |
| FastAPI lỗi hoặc quá 2 giây | Vẫn có kết quả, `fallback=true` |
| Mọi chặng xe | Tổng cước = cộng các `fareVnd` nguyên; không có số thực |
| Hướng dẫn | Mỗi con số trong câu khớp con số của chặng tương ứng |

---

## 8. Cách trình bày với hội đồng (2 phút)

1. **Vấn đề:** khách không biết đường, chỉ biết chỗ mình đứng và nơi cần đến. (15 giây)
2. **Demo:** bấm "Vị trí của tôi", gõ "Hồ Gươm". Ba phương án hiện ra; bấm "Gợi ý cho bạn" thấy hướng dẫn từng bước; gạt thanh "Tiết kiệm" thứ hạng đổi; đăng nhập tài khoản có vé tháng, cước biên chuyển thành "đã bao gồm trong vé". (60 giây)
3. **Vì sao tin được:** tìm đường là thuật toán tất định kiểm bằng vét cạn; cước chỉ do `FareCalculator` tính; AI chỉ xếp hạng; xem gợi ý không trừ tiền, không ghi sổ. (30 giây)
4. **Trung thực về giới hạn:** địa điểm là danh sách demo; thời gian là ước tính; không có chỉ đường đi bộ theo phố; dữ liệu hành vi là mô phỏng. (15 giây)

---

## 9. Câu hỏi và quyết định

Mã `Q0` đến `Q10` của tài liệu `04` và `Q11` đến `Q20` của tài liệu này **đều đã có quyết định** (mục 9.2). `Q11` và `Q12` có căn cứ ở mục 9.1.

### 9.1 Căn cứ cho Q11 và Q12

Cuộc trao đổi đã đối chiếu: https://chatgpt.com/share/6af6d103-9c0c-83ec-adfb-4c5b798d576d. Bản ChatGPT chốt 400 m cho xe buýt và 800 m cho metro, rồi nói QCVN không có khoảng cách đi bộ tới trạm. Câu đó sai. Cùng mục 2.9.3.3 của quy chuẩn có câu khoảng cách đi bộ tối đa 500 m. Số dưới đây lấy từ văn bản gốc, không lấy từ phần kết luận của ChatGPT.

**Q11, bán kính tìm trạm: 500 m, rồi 1.000 m nếu 500 m không có trạm nào; tối đa 7 trạm gần nhất mỗi lần quét.**

[QCVN 01:2021/BXD](https://congbaocdn.chinhphu.vn/CongBaoCP/VanBan/2021/5/33751/35832-1-2021599-60001-2021-tt-bxd.pdf), ban hành kèm Thông tư 01/2021/TT-BXD, Công báo số 599 + 600 ngày 31/5/2021, mục 2.9.3.3:

> Khoảng cách đi bộ từ nơi ở, nơi làm việc, nơi mua sắm, vui chơi giải trí… đến ga, bến công cộng tối đa là 500 m.

Đó là khoảng từ chỗ khách đứng tới ga hoặc bến, đúng việc tìm trạm quanh điểm đi và điểm đến. Cùng mục, hai số kia là cự ly **giữa các bến**, không phải bán kính tìm quanh khách: bến xe buýt và tàu điện cách nhau tối đa 600 m; bến BRT và ga đường sắt đô thị cách nhau tối thiểu 800 m. Chỗ chuyển giữa hai phương tiện đi bộ dưới 200 m.

Hướng dẫn quy hoạch của Queensland tách vùng tiếp cận theo loại trạm: 400 m từ bến xe buýt, 800 m từ ga đường sắt và ga BRT ([State Planning Policy guideline, State transport infrastructure](https://dilgpprd.blob.core.windows.net/general/spp-guideline-state-transport-infrastructure.pdf), mục 3.3). UniPass vẫn quét một bán kính, bắt đầu ở 500 m của quy chuẩn Việt Nam.

Điều kiện đã chốt ngày 13/11/2026: quét 500 m trước. Nếu có ít nhất một trạm thì dùng các trạm đó. Nếu không có trạm nào thì quét lại trong **1.000 m**. Lần 1.000 m vẫn không có trạm thì báo "không có trạm gần". Mỗi lần quét **hiển thị và đưa vào bộ tìm đường tối đa 7 trạm gần nhất**, xếp theo khoảng cách tăng dần (hai trạm cùng khoảng cách thì xếp theo mã trạm). Quy tắc chỉ phụ thuộc vào dữ liệu, **không phụ thuộc thời gian chạy**, nên cùng đầu vào luôn cho cùng kết quả. 1.000 m và 7 trạm là điều kiện vận hành đã chốt ngày 13/11/2026, không phải câu trong QCVN.

Đã bỏ điều kiện "10 giây" ở bản trước: tìm trạm trong 500 m trên mạng demo mất vài mili giây, và một quy tắc phụ thuộc thời gian chạy làm kết quả đổi theo tốc độ máy, khiến test lúc đạt lúc không. Nếu cần, đặt một thời gian chờ tối đa cho cả yêu cầu, không dùng nó để chọn bán kính.

Đã chốt ngày 13/11/2026 (đồng ý theo đề xuất): chặng đi bộ dài hơn 500 m có nhãn "xa hơn 500 m", vì QCVN ghi tối đa 500 m còn 1.000 m là lựa chọn vận hành của UniPass.

**Q12, tốc độ đi bộ: 80 m/phút. Thời gian hiển thị là số nguyên phút, nhãn "ước tính".**

Hướng dẫn thiết kế giao thông công cộng của NZ Transport Agency Waka Kotahi, bảng vùng đi bộ (nguồn bảng ghi là khảo sát hộ gia đình Đông Nam Queensland), ghép quãng đường với phút:

| Vùng đi bộ | Thời gian trong bảng | Ra mét mỗi phút |
|---|---|---|
| ≤ 400 m, điểm dừng tần suất thấp | 5 phút | 80 |
| ≤ 800 m, điểm dừng có chuyến ít nhất mỗi 15 phút | 10 phút | 80 |
| 800–1.200 m, ga hoặc dịch vụ nhanh | 15 phút | 80 |

80 m/phút bằng 4,8 km/h. Văn bản đính kèm của Waka Kotahi: [Getting to and from public transport, Table 1](https://fyi.org.nz/request/15674/response/61509/attach/3/Forming%20guidance%20from%20Waka%20Kotahi%20attachment%20NZPTDG%20Getting%20to%20and%20from%20public%20transport%20v13%20Jacobs%2016032021%20002.pdf). Tài liệu `04` đã dùng 80 m/phút như một giả định; bảng này xác nhận đúng con số đó. Thời gian hiển thị = số mét chia 80, làm tròn thành số nguyên phút, và ghi là ước tính. Tốc độ này là tốc độ mô hình vùng tiếp cận, không phải tốc độ thiết kế cho người đi chậm.

| Mã  | Câu hỏi                                                                                                                     | Ảnh hưởng                    | Quyết định đã chốt 13/11/2026 (chi tiết ở 9.2)                                                                                                                                         |
| --- | --------------------------------------------------------------------------------------------------------------------------- | ---------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Q11 | Bán kính tìm trạm quanh điểm đi và điểm đến (mét), và số trạm lấy mỗi lần quét? | Có hay không có kết quả; độ nhanh của thuật toán | **500, rồi 1.000; tối đa 7 trạm gần nhất.** Quét 500 m (QCVN 01:2021/BXD mục 2.9.3.3). Có trạm thì dừng; không có thì quét 1.000 m; vẫn trống thì "không có trạm gần". Không có điều kiện thời gian. 1.000 m và 7 trạm chốt 13/11/2026. Căn cứ mục 9.1. |
| Q12 | Tốc độ đi bộ (mét mỗi phút)?                                                                                                | Thời gian hiển thị           | **80.** Bảng NZTA: 400 m = 5 phút, 800 m = 10 phút, 1.200 m = 15 phút. Hiển thị mét ÷ 80, số nguyên phút, nhãn "ước tính". Căn cứ mục 9.1.                 |
| Q13 | Nguồn danh sách địa điểm demo: tự biên soạn khoảng 15 đến 30 địa điểm, hay dùng dữ liệu OpenStreetMap lấy một lần bằng tay? | Chất lượng demo, nguồn ngoài | Tự biên soạn từ các ga, bến và vài địa danh; nếu lấy từ OpenStreetMap thì lấy một lần, lưu thành file, ghi nguồn (như file Photon đã có). Đồng ý với đề xuất |
| Q14 | Điểm đi bằng "Vị trí của tôi" (định vị trình duyệt) có được dùng không? Cần HTTPS hoặc localhost, và hỏi quyền người dùng   | Quyền riêng tư               | Có, chỉ dùng tạm trong yêu cầu, **không lưu. Đồng ý với đề xuất**                                                                                            |
| Q15 | Màn hình đặt ở đâu: trang mới `/journey`, hay thêm vào màn `/trips` hiện có (đang là tìm tuyến và lịch chạy)?               | Phạm vi giao diện            | Trang mới, liên kết từ `/trips, có 1 nút gợi ý chuyến đi mà sử dụng nút đó tạo api mới cũng được`                                                            |
| Q16 | Có hiển thị đoạn đi bộ trên bản đồ bằng đường thẳng nét đứt không?                                                          | Giao diện                    | Có, nhãn "ước tính". Đồng ý theo gợi ý                                                                                                                       |
| Q17 | Trang quản trị mô hình AI: tên quyền và vai trò được cấp (ví dụ `AI:READ` cho đội kỹ thuật, `AI:MANAGE` cho trưởng nhóm)? | Phân quyền, có thể thêm quyền vào `tblPermission` | Hai quyền như ví dụ; cấp cho vai trò quản trị hệ thống. Cần xác nhận với `docs/database/01-iam-rbac.md` |
| Q18 | Màn hình đặt ở đâu trong giao diện nhân viên: mục riêng "Mô hình AI" hay trong khu quản trị hệ thống hiện có? | Giao diện | Mục riêng trong menu nhân viên hệ thống |
| Q19 | Lịch sử bật/tắt chỉ ghi `tblSystemLog` hay cần bảng riêng có người duyệt? | Thêm bảng (phải hỏi và ghi nhật ký thiết kế) | Chỉ `tblSystemLog`, không thêm bảng ở đợt này |
| Q20 | "Trạng thái chạy" (số lần gọi, tỷ lệ lỗi, tỷ lệ `fallback`) có làm trong đợt này không? | Công sức, nguồn số liệu | Chỉ làm nếu còn thời gian, đây là phần cắt đầu tiên |

---

### 9.2 Quyết định cho mọi câu hỏi (13/11/2026)

Người dùng đồng ý với các đề xuất của tài liệu `04` mục 12 và của tài liệu này. Bảng dưới là bản cuối. Khi mở task code, chép từng dòng vào ô Answer của `SPECS.md` (quy tắc `CLAUDE.md`: câu hỏi chưa có Answer thì chưa được `approve 1`).

| Mã | Quyết định |
|---|---|
| Q0 | Mở rộng phạm vi: thêm tính năng "Gợi ý hành trình" vào nhóm P0 khi mở task, ghi nhật ký thiết kế và `DELIVERY.md`. Chủ phần tuyến và điểm dừng là Bảo; người dùng làm thay vì Bảo không kịp |
| Q1 | Bán kính chuyển tuyến đi bộ giữa hai trạm: **200 m**, theo QCVN 01:2021/BXD mục 2.9.3.3 ("chiều dài đi bộ < 200 m" ở chỗ chuyển xe). Đọc từ cấu hình. *(Số này do tài liệu suy ra từ QCVN đã kiểm; người dùng có thể đổi ở `SPECS.md`.)* |
| Q2 | Tốc độ ước tính bus 18 km/h, metro 35 km/h (hằng số đã dùng ở `Routes.tsx`), đi bộ 80 m/phút. Thời gian chờ ước tính từ giãn cách đã publish. Mọi thời gian ghi "ước tính"; đọc từ cấu hình |
| Q3 | Hệ số `β` mặc định lấy từ văn liệu, cộng khảo sát nhỏ nếu kịp. Trước khi dùng phải mở bài gốc, ghi trang và nguồn từng số vào `SPECS.md`. Không ghi số cuối vào tài liệu này vì chưa đọc toàn văn từng bài |
| Q4 | Cá nhân hóa theo vé tháng và số dư ví thấp: **có**. Theo tuổi: **không làm** đợt này (cần đồng ý riêng về quyền riêng tư) |
| Q5 | Chuyển Bus ↔ Metro **không** giảm cước; cộng hai cước |
| Q6 | Mở rộng ngoại lệ ADR-0003: FastAPI phục vụ thêm `/journeys/rank`, nhận đặc trưng (cước quy đổi nghìn đồng chỉ làm đặc trưng, không trả ra tiền). Ghi vào ADR-0003 phần "Sửa đổi" khi làm. Hết thời gian thì dùng phương án B (xếp hạng trong Java) |
| Q7 | **Không** lưu lịch sử gợi ý, không thêm bảng |
| Q8 | Nếu mạng demo thiếu cặp bus và metro đủ gần, **thêm điểm dừng demo qua seeder** (đổi dữ liệu seed, không đổi lược đồ); kiểm trước khi thêm |
| Q9 | **Không** dùng LLM; câu hướng dẫn sinh từ mẫu |
| Q10 | GTFS Hà Nội: **không dùng** đợt này |
| Q11 | Bán kính tìm trạm: 500 m, nếu không có trạm thì 1.000 m, tối đa **7 trạm gần nhất** mỗi lần quét; không có điều kiện thời gian (mục 3, bước 2 và 9.1) |
| Q12 | Tốc độ đi bộ **80 m/phút**; hiển thị mét ÷ 80, số nguyên phút, nhãn "ước tính" |
| Q13 | Danh sách địa điểm demo **tự biên soạn** khoảng 15 đến 30 địa điểm từ các ga, bến và vài địa danh; nếu lấy từ OpenStreetMap thì lấy một lần, lưu file, ghi nguồn |
| Q14 | "Vị trí của tôi" **được dùng**, chỉ tạm trong yêu cầu, **không lưu** |
| Q15 | Trang mới `/journey`, liên kết từ `/trips`; trên `/trips` có một nút "Gợi ý chuyến đi" dẫn sang đó, nút này gọi API mới |
| Q16 | Hiển thị đoạn đi bộ trên bản đồ bằng đường thẳng nét đứt, nhãn "ước tính"; chặng dài hơn 500 m có nhãn "xa hơn 500 m" |
| Q17 | Hai quyền `AI:READ` (xem) và `AI:MANAGE` (bật/tắt) cho vai trò quản trị hệ thống. Khi làm, đối chiếu `docs/database/01-iam-rbac.md` để thêm quyền đúng cách (việc kiểm tra, không còn là câu hỏi) |
| Q18 | Mục riêng "Mô hình AI" trong menu nhân viên hệ thống |
| Q19 | Lịch sử bật/tắt chỉ ghi `tblSystemLog`, không thêm bảng |
| Q20 | "Trạng thái chạy" (số lần gọi, tỷ lệ lỗi, tỷ lệ `fallback`) làm **nếu còn thời gian**; là phần cắt đầu tiên |

## 10. Rủi ro

| Rủi ro | Giảm bằng |
|---|---|
| Không có cặp bus và metro đủ gần trong dữ liệu seed, nên không có chuyển tuyến để demo | Kiểm ở bước làm số 4; nếu thiếu, hỏi thêm điểm dừng demo (`[Q8]` của tài liệu `04`) |
| Danh sách địa điểm quá ít, hội đồng gõ một nơi lạ | Nói trước "danh sách demo"; hiển thị gợi ý khi gõ; cho phép chọn trạm trực tiếp |
| Hết thời gian | Cắt theo thứ tự: bỏ xếp hạng bằng FastAPI (xếp hạng trong Java), bỏ bản đồ đoạn đi bộ, giữ **tìm trạm gần, tìm đường, hướng dẫn từng bước** vì đó là phần trả lời đúng câu hỏi của giáo viên |
| Hai bản xếp hạng (Java và Python) lệch nhau | Test đối chiếu chéo với cùng vector đặc trưng |
| Khách hiểu số tiền giữ là cước | Ghi chú "cước thực đi" và nhắc quẹt xuống (bước 4) |
| Model chạy sai mà đội kỹ thuật không biết hoặc không tắt được | Trang quản trị mô hình (mục 5.1): danh sách, trạng thái, nút bật/tắt có lý do và dấu vết; tắt thì dùng xếp hạng mặc định |

## 11. Phạm vi và nghiệm thu cho task code

Task code (mã Jira do người vận hành cấp, chạy bằng `UniBot`) làm đúng các việc dưới đây, theo thứ tự mục 5. Việc nào không nằm trong danh sách này thì không làm.

| Nhóm | Việc | Nghiệm thu |
|---|---|---|
| Dữ liệu | API trạm trả tọa độ; file `places.json` 15 đến 30 địa điểm; điểm dừng demo thêm nếu thiếu cặp bus và metro | Mỗi trạm có tọa độ; tìm địa điểm theo tên không phân biệt hoa thường và dấu |
| Backend lõi | `PlaceSearchService`, `NearestStopFinder`, `JourneyPlanner`, tích hợp `FareCalculator`, `JourneyGuideBuilder`, `POST /journeys/recommend` | Test đối chiếu vét cạn xanh; cước chặng khớp 8.595 và 18.625; không có dòng sổ cái mới; hướng dẫn khớp số của chặng |
| AI | Xếp hạng theo khách (Java), `/journeys/rank` (FastAPI) và `fallback` | FastAPI lỗi hoặc quá 2 giây vẫn có kết quả `fallback=true`; hai bản xếp hạng cho cùng thứ hạng với cùng đặc trưng |
| Quản trị AI | `GET /ai-models`, `GET /ai-models/{modelCode}`, `PATCH /ai-models/{modelCode}/status`, màn hình, quyền `AI:READ`, `AI:MANAGE` | Không quyền thì 403; tắt model thì gợi ý vẫn chạy; mọi lần đổi trạng thái có dòng `tblSystemLog` |
| Giao diện | Trang `/journey`, nút trên `/trips`, bản đồ đoạn đi bộ nét đứt, nhãn "ước tính" và "xa hơn 500 m" | Qua `approve ui`; vi/en; không cuộn ngang ở 360 px |
| Tài liệu | OpenAPI, overview, ADR-0003 "Sửa đổi", nhật ký thiết kế (`docs/database/00` thêm dòng P0, `docs/database/10-ai.md` nếu thêm giá trị `Algorithm`), `DELIVERY.md` | `scripts/unipass.sh docs` đạt `check=ok` |

Cắt theo thứ tự khi hết thời gian: trạng thái chạy của trang quản trị, xếp hạng bằng FastAPI (dùng Java), bản đồ đoạn đi bộ. Giữ đến cùng: tìm trạm gần, tìm đường, hướng dẫn từng bước, trang quản trị (danh sách và bật/tắt).
