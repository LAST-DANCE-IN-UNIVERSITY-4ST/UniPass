# Kiến thức nền: Gợi ý gói vé rẻ hơn (UNI-37)

| Mục | Giá trị |
|---|---|
| Vai trò | Tài liệu **kiến thức nền**, không phải SRS. Không có mục nào ở đây là yêu cầu đã chốt — yêu cầu đã chốt nằm ở [srs-10a-goi-y-ve.md](srs-10a-goi-y-ve.md) và [10-ai.md](../../database/10-ai.md) |
| Mục đích | Giải thích cách các hệ thống lớn làm "gợi ý gói rẻ hơn", đối chiếu với thiết kế đã có của UniPass, để Tuấn Anh đọc hiểu trước khi vào `PLAN.md` của UNI-37 |
| Áp dụng cho | T15 (UNI-37): gợi ý gói vé rẻ hơn, ghi `tblTicketRecommendation` |

## 1. Đây có thực sự là "AI" không, và vì sao làm theo cách này

`10-ai.md §1` xếp "gợi ý vé tối ưu" là việc **ưu tiên số 1** trong domain AI của đồ án, nhưng cùng mục đó ghi rõ: **"toán tối ưu / rule — không bắt buộc ML"**. `10-ai.md §4.2` gọi thuật toán giai đoạn 1 là "không ML": lấy lịch sử chuyến → giả lập chi phí từng gói → chọn min. Đây không phải machine learning (không có mô hình huấn luyện, không có tập dữ liệu nhãn, không có việc học từ hành vi nhiều người dùng khác nhau) — đây là **rule-based recommender** (gợi ý dựa trên quy tắc tất định).

Ba lý do đây vẫn gọi đúng là "ứng dụng AI vào hệ thống" dù không có ML:

1. **Rule-based / deterministic-optimization recommender** là một nhánh chính thức của recommender systems (bên cạnh collaborative filtering và content-based filtering) — nhánh này được chọn khi hệ thống cần **minh bạch, giải thích được, và không được sai số tiền**. Tài liệu `tblAiModelRegistry` vẫn đăng ký thuật toán này dưới `Algorithm = 'RULE_COST_MIN'`, `ModelPurpose = 'RECOMMENDATION'` — tức là trong kiến trúc tổng thể, **rule hôm nay vẫn là một "model" có thể nâng cấp lên ML ở pha sau** (registry cho phép thay version/algorithm mà không đổi bảng `tblTicketRecommendation`).
2. Khóa cứng của đồ án (`CLAUDE.md`): *"AI may suggest a ticket and raise a fraud alert. AI never writes an amount."* — một gợi ý tiền bạc mà không giải thích được là rủi ro pháp lý và vận hành thật (xem mục 3 dưới, án lệ ngành viễn thông). Vì vậy việc chọn rule tất định thay vì ML là **đúng chuẩn ngành cho bài toán tài chính/giao thông công cộng**, không phải làm tắt.
3. Việc tách ra một bảng gợi ý độc lập (`tblTicketRecommendation`), không có khóa ngoại từ bảng tiền trỏ sang AI (UP-AI-05), và người dùng tự quyết định `ACCEPTED`/`DISMISSED` — đúng mô hình **"recommend, never auto-apply"** mà mọi hệ thống gợi ý tài chính lớn đều dùng.

## 2. Ba hệ thống lớn làm đúng bài toán này

### 2.1 Transport for London (TfL) — fare capping (Oyster / contactless)

Đây là **án lệ gần nhất với UNI-37** vì cùng ngành giao thông công cộng và cùng bài toán "so sánh trả theo lượt với một gói trọn gói":

- TfL ghi lại **mọi chuyến đi** của một thẻ/thiết bị thanh toán trong ngày và trong tuần (thứ Hai–Chủ Nhật).
- Mỗi ngày, hệ thống cộng dồn tiền trả theo lượt (pay-as-you-go); nếu tổng vượt qua mức "daily cap", hệ thống **tự động không trừ thêm tiền** — tức là so sánh trả-theo-lượt với giá một "gói ngày" ảo và áp mức thấp hơn.
- Việc này lặp lại ở cấp tuần: cap tuần được tính khi hệ thống cộng dồn các cap ngày trong tuần.
- Điểm mấu chốt: **so sánh luôn dùng cùng một công thức giá** (không tính lại ở nơi khác) và **chạy trên đúng lịch sử chuyến thật của tài khoản đó**, không phải trung bình toàn hệ thống.

Nguồn: [TfL — Pay as you go caps](https://tfl.gov.uk/fares/find-fares/tube-and-rail-fares/pay-as-you-go-caps), [NFCW — Oyster weekly fare capping](https://www.nfcw.com/?p=74009), [oysterfares.com — full weekly capping](https://oysterfares.com/?p=3374).

**Đối chiếu UNI-37:** TfL "cap" = tự động áp giá thấp hơn ngay lúc đó (auto-apply). UniPass **không làm vậy** — UP-AI-04 cấm AI tự đổi vé hay trừ tiền; UniPass chỉ **gợi ý**, con người/khách bấm nhận. Công thức so sánh (trả theo lượt lịch sử vs. giá gói) thì giống nhau; cách hành động sau so sánh thì khác, đúng theo khóa cứng của đồ án.

### 2.2 Viễn thông — rate-plan recommender (gợi ý đổi gói cước)

Nhiều nhà mạng (Virgin Mobile, Telenor, và các hệ thống được mô tả trong bằng sáng chế Mỹ US8005726, US6631185, US8315594) dùng đúng mẫu: **lấy lịch sử dùng (phút gọi, SMS, data) → tính lại chi phí nếu dùng mỗi gói đang bán → chọn gói rẻ nhất mà vẫn đủ nhu cầu → gửi thông báo trước ngày gia hạn**. Virgin Mobile gửi gợi ý "mức data/gọi/SMS lý tưởng" cho từng khách vài ngày trước khi gói hiện tại hết hạn, dựa trên dùng thực tế gần nhất.

Nguồn: [CloudSense — price plan recommendations](https://blog.cloudsense.com/price-plan-recommendations), [US Patent 8005726 — interactive rate plan recommender](https://patents.google.com/patent/US8005726), [US Patent 6631185 — comparing communication service plans](https://patents.google.com/patent/US6631185).

**Bài học quan trọng từ bằng sáng chế US8005726:** các hệ thống cũ bị phê bình vì hai lỗi, cả hai đều liên quan trực tiếp đến UNI-37:

1. **Chỉ dùng vài tháng lịch sử gần nhất** → sai lệch theo mùa (ai đó đi công tác một tháng rồi thôi sẽ bị gợi ý sai). ⇒ UNI-37 cũng phải chọn **cửa sổ quan sát** (`ObservationStart/End`) đủ dài để không bị nhiễu bởi vài ngày bất thường, nhưng đủ ngắn để còn "mới" — xem câu hỏi ở `SPECS.md`.
2. **Chỉ tối ưu theo phía khách, không xét ràng buộc vận hành.** Với UniPass thì ràng buộc tương đương là: không được đụng số dư/sổ cái/giá/vé/kỳ bù trừ (UP-AI-04) — và UNI-37 tuân đúng vì chỉ ghi một bảng đọc riêng.

### 2.3 Khung lý thuyết recommender systems (để gọi đúng tên)

Sách giáo trình chuẩn (ví dụ *Recommender Systems: The Textbook*, Aggarwal, 2016) chia recommender thành ba nhóm chính:

| Nhóm | Dựa vào | Có hợp với UNI-37 giai đoạn 1 không |
|---|---|---|
| Collaborative filtering | Hành vi của **nhiều người dùng khác** (ma trận user-item) | Không — cần nhiều dữ liệu, không giải thích được bằng số tiền cụ thể, vi phạm "AI never writes an amount" (không tính ra số tiền tiết kiệm chính xác) |
| Content-based filtering | Đặc điểm của **sản phẩm** so với hồ sơ người dùng | Một phần — nhưng đồ án chỉ có 3 sản phẩm (ngày/tuần/tháng), không cần mô hình |
| **Knowledge-based / rule-based (cost-minimization)** | Một **công thức tất định** áp lên dữ liệu của chính người đó | **Đúng** — đây là nhóm UNI-37 thuộc về, và đúng với `Algorithm = RULE_COST_MIN` đã khai báo ở `tblAiModelRegistry` |

Knowledge-based recommender là lựa chọn chuẩn khi: (a) ít sản phẩm để so sánh, (b) cần giải thích được cho người dùng ("bạn tiết kiệm X đồng vì sao"), (c) không có đủ dữ liệu hành vi nhiều người để học. Cả ba điều kiện đều đúng với UNI-37 — đây là lựa chọn đúng kỹ thuật, không phải "làm cho có AI".

## 3. Flow nghiệp vụ chi tiết, ánh xạ vào UniPass

Đây là bước chuyển từ mẫu chung (mục 2) sang các hàm/bảng **đã có thật** trong UniPass — không bước nào ở đây bịa thêm bảng hay API mới ngoài những gì `03-giao-dien-module.md`, `10-ai.md`, `srs-10a` đã cho phép.

```text
Bước 0 — Điều kiện chạy
  Có consent AI_PERSONALIZATION hợp lệ (10-ai.md §4.2) không? → Nếu bảng consent chưa code (P0),
  ghi rõ giới hạn này, không tự chặn bằng một bảng không tồn tại (xem SPECS.md Câu hỏi).

Bước 1 — Lấy lịch sử chuyến của tài khoản
  RideQuery (giao diện của Bảo) → danh sách chuyến/tuyến trong cửa sổ quan sát
  [ObservationStart, ObservationEnd] của TransitAccountId đang xét.

Bước 2 — Tính "Baseline": chi phí NẾU chỉ mua vé lượt
  Với mỗi chuyến/tuyến: tính lại cước vé lượt bằng FareQuote (hàm giá của chính Tuấn Anh,
  03-giao-dien-module.md §2) — KHÔNG lấy số tiền đã ghi trên tblRide, vì vé thời gian ghi
  FareAmountVnd = 0 (07-afc-events-rides.md §4, cột FareAmountVnd). Đây chính là "giả lập chi phí"
  mà 10-ai.md §4.2 gọi tên.
  Baseline = tổng cước vé lượt giả lập của toàn bộ chuyến trong cửa sổ.

Bước 3 — Tính giá từng "gói" đang bán
  Với mỗi tblTicketProduct đang IsActive (MULTI_DAY, MULTI_WEEK, MULTI_MONTH) →
  TicketPriceService.getTimePassPrice(...) lấy đúng giá theo đối tượng (RiderClass) của khách,
  KHÔNG tính lại giá ở nơi khác (đúng yêu cầu "bằng FareQuote và bảng giá" của đề bài T15).
  → CandidateCosts = { "MULTI_DAY": ..., "MULTI_WEEK": ..., "MULTI_MONTH": ... }

Bước 4 — So sánh và chọn
  RecommendedProduct = gói có giá nhỏ nhất trong CandidateCosts.
  Nếu giá gói đó < Baseline → sinh một gợi ý (EstimatedSavingVnd = Baseline − giá gói, floor 0).
  Nếu không có gói nào rẻ hơn Baseline → không ghi gì (đúng "Xong khi" của T15:
  "lịch sử đắt hơn một gói thì có đúng một gợi ý").

Bước 5 — Ghi, không đụng tiền
  INSERT một dòng tblTicketRecommendation, Status = 'ACTIVE'.
  Không UPDATE ví, sổ cái, giá, vé hay kỳ bù trừ nào (UP-AI-04).
  Không có FK từ bảng tiền sang bảng này (UP-AI-05) — kiểm bằng cách đọc migration, không chỉ đọc code.

Bước 6 — Người dùng quyết định (ngoài phạm vi code của T15, nhưng cần biết để không làm sai)
  Hành khách xem gợi ý trên app → bấm ACCEPTED hay DISMISSED. AI không tự đổi vé.
```

## 4. Những điểm cần quyết định trước khi viết `PLAN.md`

Các điểm này được đưa sang `SPECS.md` của UNI-37 dưới dạng câu hỏi chính thức (không tự chọn), nhưng liệt kê ở đây để thấy *vì sao* mỗi điểm quan trọng, dựa trên bài học ở mục 2:

1. **Độ dài cửa sổ quan sát.** Ngắn quá → nhiễu (một tuần đi nhiều bất thường). Dài quá → gợi ý "cũ", không còn đúng hành vi hiện tại (bài học US8005726, mục 2.2). `10-ai.md` chỉ gợi ý "30–60 ngày", chưa chốt.
2. **`RideQuery` hiện tại chỉ đọc theo một vé** (`ridesOfTicketInWindow`, UNI-32). T15 cần đọc theo **tài khoản**, qua nhiều vé/kỳ thanh toán khác nhau — cần một chữ ký mới trên `RideQuery`, giống cách UNI-32 đã tự định nghĩa khi Bảo chưa code xong.
3. **`ValidUntil`** (hạn dùng của một gợi ý) — chưa có nguồn nào chốt số ngày.
4. **`ModelId`** — bảng `tblAiModelRegistry` không nằm trong P0 (00-danh-gia-va-pham-vi.md), nên cột `ModelId` trên `tblTicketRecommendation` không có FK (đã ghi rõ trong `V12__ai_idempotency.sql`). Cần một giá trị số nguyên cố định đại diện cho rule `RULE_COST_MIN`, ghi rõ lý do bằng comment, không bịa một bảng registry ngoài phạm vi.

## 5. Việc sẽ KHÔNG làm ở T15 (đúng khung AI của đồ án)

- Không huấn luyện mô hình, không MLflow, không feature store (`10-ai.md §1` loại hẳn khỏi phạm vi: "kho mô hình, dự báo, what-if, hỏi đáp tài liệu").
- Không tự động đổi loại vé hay trừ tiền (UP-AI-04).
- Không thêm khóa ngoại từ bảng tiền sang bảng AI (UP-AI-05).
- Không cá nhân hóa qua nhiều người dùng khác (collaborative filtering) — chỉ dùng đúng lịch sử của chính tài khoản đó.

## Nguồn

- [TfL — Pay as you go caps](https://tfl.gov.uk/fares/find-fares/tube-and-rail-fares/pay-as-you-go-caps)
- [NFCW — Oyster card users get weekly fare capping](https://www.nfcw.com/?p=74009)
- [oysterfares.com — Full Weekly Capping Starts 27/09/2021](https://oysterfares.com/?p=3374)
- [CloudSense — Price plan recommendations](https://blog.cloudsense.com/price-plan-recommendations)
- [US Patent 8005726B1 — Method and system for interactive rate plan recommender](https://patents.google.com/patent/US8005726)
- [US Patent 6631185B1 — Method and apparatus for comparing communication service plans based on usage statistics](https://patents.google.com/patent/US6631185)
- `docs/database/10-ai.md`, `docs/specs/tuan-anh/srs-10a-goi-y-ve.md`, `docs/specs/architecture/03-giao-dien-module.md`, `docs/database/07-afc-events-rides.md` (nguồn nội bộ, đã có sẵn trong repo)
