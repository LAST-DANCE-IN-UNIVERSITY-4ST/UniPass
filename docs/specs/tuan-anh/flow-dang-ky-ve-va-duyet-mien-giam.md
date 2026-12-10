# Flow đăng ký vé và duyệt miễn giảm cho người được miễn tiền vé

Soạn ngày 04/12/2026 cho Tuấn Anh, để đọc, trả lời các câu hỏi ở mục 6 rồi mới sửa code. Phần này sẽ bị hội đồng hỏi kỹ nên mỗi ý ghi rõ nguồn và ghi rõ chỗ **chưa chạy thử**.

Nhánh được kiểm tra: `origin/feat/baod/fix-comment` (hai commit: `30cec05 feat: update comment`, `1b0cfd2 feat: Update dashboard`), mở trong thư mục làm việc riêng, **không merge vào nhánh `feat/UNI-97_AI_AnhNT9` của bạn**.

## 0. Kết luận ngắn

1. **Test của nhánh Bảo:** phần chạy được đều đạt (mục 1). Một test đỏ (`EntitlementReviewPanel` T12) đỏ giống hệt trên nhánh của bạn, nên không do Bảo. Các test cần Postgres **chưa chạy được** ở đây, bạn cần chạy.
2. **Đúng nghiệp vụ chưa?** Phần xác thực CCCD, tự cấp theo tuổi, duyệt hồ sơ: **đúng theo tài liệu**. Nhưng có **một chỗ sai nghiệp vụ nghiêm trọng** ở luồng mua vé cho người được miễn tiền (mục 3): code chưa có đường nào cho người nhóm `FREE` mua vé giá 0 đồng, trong khi giao diện và thông báo đang hứa điều đó.
3. **Flow đúng** của người được miễn tiền vé (khớp với đoạn bạn dán 04/12/2026, mục 5b): **không mua vé**, chỉ cần có quyền miễn `APPROVED` còn hiệu lực rồi quẹt thẻ (mục 4). Đây là thứ tài liệu thiết kế và cả code quẹt thẻ đã làm.

## 1. Kết quả chạy thử nhánh của Bảo

Chạy trong thư mục riêng, không đụng nhánh của bạn.

| Việc chạy | Kết quả | Ghi chú |
|---|---|---|
| Frontend: 9 file test (`tests/lib`, `tests/components/tickets`, `tests/components/entitlement`, `StepperNav`, `isCccdPhotoFile`) | 24 đạt, 1 đỏ | Đỏ: `EntitlementReviewPanel.test.tsx` T12 "lists PENDING applications…", hết 10 giây chờ, không thấy tên "Nguyen Van A" |
| Cùng test T12 trên **nhánh của bạn** | Đỏ y hệt | Nên lỗi **có sẵn**, không do nhánh Bảo gây ra |
| Backend: `IdentityMatchCalculatorTest`, `IdentityVerificationUnitTest` | 12 đạt, 0 lỗi | Gồm hàm mới `proofAgainstCccdMismatches` |
| Backend: `EntitlementApplicationScenarioTest` và các test `Entitlement*Test` | **Chưa chạy được** | Cần Postgres. Lệnh Docker bị chặn trong phiên này. Bạn chạy `bash scripts/unipass.sh test EntitlementApplicationScenarioTest` |

Việc cần bạn làm: chạy các test scenario có Postgres trước khi kết luận nhánh Bảo an toàn.

## 2. Bảo đã đổi gì (liên quan miễn giảm)

Nguồn: `git diff HEAD...origin/feat/baod/fix-comment`.

| Thay đổi | Ở đâu | Đúng tài liệu? |
|---|---|---|
| Cấp quyền miễn theo tuổi ngay sau khi duyệt CCCD (không đợi job hằng ngày): `deriveForPassengerId` | `EntitlementDerivationServiceImpl` | **Đúng.** Người cao tuổi từ đủ 60 (`age >= 60`), trẻ dưới 6 (`age < 6`), chỉ khi CCCD đã xác thực (`EKYC_ID` hoặc `COUNTER_VERIFIED`). Khớp `03-passenger-identity-entitlement.md` bảng seed |
| Thông báo duyệt CCCD đổi lời cho người từ 60 tuổi | `PassengerIdentityApplicationServiceImpl` | **Sai ý.** Câu "Có thể mua vé tháng với giá 0 đồng" (mục 3 lỗi 2) |
| Đối chiếu giấy tờ minh chứng với CCCD (họ tên, ngày sinh, quê quán) | `IdentityMatchCalculator.proofAgainstCccdMismatches` | Dựa UNI-90 Q28. Không đọc kỹ Q28 trong phiên này, cần kiểm |
| "Mua nhanh" khi đã có miễn giảm: `purchaseExpressConcession`, `purchaseEntitlementGate`, `ConcessionExpressBanner` | `frontend/src/features/tickets/` | **Có lỗi với nhóm `FREE`** (mục 3 lỗi 1) |
| Bỏ bước CCCD nếu hồ sơ `APPROVED` còn hiệu lực, miễn giảm "Có / Không" | `BuyTicketFlow`, `PurchaseBenefitStep` | Đúng UNI-90 Q11 |
| Ảnh mặt: tối đa 3 file, mỗi file ≤ 5 MB, tải lên (không chụp) | Form hồ sơ | Đúng UNI-90 Q11, Q13 |

## 3. Chỗ chưa đúng nghiệp vụ (đọc code, chưa chạy vì thiếu Postgres)

### Lỗi 1 (nghiêm trọng): người nhóm FREE không có đường mua vé 0 đồng

- Giá vé chỉ có hai hạng: `RiderClass = STANDARD | PRIORITY` (`enums/RiderClass.java`; ràng buộc `CK_tblTicketPrice_Class` trong `V06__fare.sql` dòng 73; `docs/database/04-fare-product-catalog.md` dòng 169). Bảng giá seed `V18__fare_catalog_seed.sql` chỉ có 4 giá: 50.000, 200.000, 500.000 (`STANDARD`) và 250.000 (`PRIORITY`). **Không có giá 0 đồng nào.**
- `EntitlementService.hasValidPriorityEntitlement` ghi rõ: chỉ tính quyền `PRIORITY`, **"FREE does not count"** (`service/EntitlementService.java` dòng 14).
- Hậu quả theo code: một người `FREE` đã được duyệt vào "mua nhanh" (`pickExpressConcession` nhận mọi hồ sơ `APPROVED` có ảnh mặt, không phân biệt `FREE` hay `PRIORITY`). Giao diện hiện **"Miễn giảm đã được áp dụng"** nhưng giá đơn vẫn là `STANDARD` (500.000 đồng cho `MULTI_MONTH`). Họ bị hứa miễn nhưng bị thu tiền.
- Chưa xác nhận bằng chạy thật. Bạn nên thử: tạo tài khoản đủ 60 tuổi đã xác thực CCCD, vào `/tickets`, xem giá đơn.

### Lỗi 2: lời thông báo hứa "vé tháng giá 0 đồng"

- `PassengerIdentityApplicationServiceImpl`: "Bạn thuộc đối tượng miễn 100% giá vé (người cao tuổi). Có thể mua vé tháng với giá 0 đồng."
- Tài liệu thiết kế nói khác: người có quyền `FREE` **không cần vé**. Bước chọn quyền chi trả số 2 là "`FREE` entitlement APPROVED còn hiệu lực → `CoverageType = FREE_ENTITLEMENT`, cước 0" (`docs/database/07-afc-events-rides.md` mục B). Quy tắc ưu tiên: "`FREE` > vé thời gian > ví" (`03-passenger-identity-entitlement.md` mục 4.5).
- Code quẹt thẻ đã làm đúng: `TapServiceImpl.decideCoverage` kiểm `FREE` trước vé thời gian (dòng 691 trở đi).

### Lỗi 3: các câu trả lời đã chốt mâu thuẫn nhau (cần người quyết)

| Chỗ | Nói gì | Mâu thuẫn với |
|---|---|---|
| UNI-90 Q16, Answer: "Vé miễn phí (`FREE_POOR`, giá 0): bỏ thanh toán, vẫn gọi API phát hành" | Có vé giá 0, phát hành qua API | `07 §B.2` và code quẹt thẻ: người `FREE` không cần vé. Và code không có giá 0: `TicketOrderServiceImpl` có nhánh `total = 0` bỏ PIN, nhưng bảng giá không có dòng 0 đồng nên không đơn nào tới nhánh đó |
| UNI-90 Q17, Answer | Dán một đoạn trả lời dài, trong đó ghi thẻ `FREE_POOR` "có giá trị đến hết 31/12 hàng năm" và xử lý hồ sơ tối đa 3 ngày làm việc, dẫn nguồn Facebook và baomoi.com | Nguồn là mạng xã hội và báo (mức C trong `van-ban-can-cu.md`, **không được viện làm căn cứ**). Code seed `DefaultValidityMonths = null` cho mọi nhóm `FREE`, tức không hết hạn (`EntitlementCatalogSeeder`). Chỉ `PRIORITY_STUDENT` có 12 tháng |
| `CLAUDE.md`: "`FREE_POOR` concession: age 60 and above" | Gắn mốc 60 tuổi với `FREE_POOR` | Tài liệu và code: mốc 60 là của `FREE_ELDERLY` (tự cấp theo tuổi, không cần giấy). `FREE_POOR` là hộ nghèo, cần giấy xác nhận. Đây là chỗ ghi nhầm tên mã trong `CLAUDE.md` (không tự sửa, cần bạn quyết) |

## 4. Flow đúng, theo từng nhóm

Chia theo **cách có được quyền**, vì flow khác nhau hoàn toàn.

### 4.1 Nhóm A: tự cấp theo tuổi (`FREE_ELDERLY` từ đủ 60, `FREE_CHILD_UNDER6` dưới 6)

Không giấy tờ, không nhân viên duyệt. Nguồn: `03 §4.4, 4.5`, `EntitlementDerivationServiceImpl`.

| Bước | Ai | Việc | Hệ thống |
|---|---|---|---|
| 1 | Hành khách | Đăng ký tài khoản, xác thực CCCD (eKYC) hoặc nhân viên quầy xác thực | Mức xác thực thành `EKYC_ID` hoặc `COUNTER_VERIFIED` |
| 2 | Hệ thống | Tự cấp ngay sau khi duyệt CCCD (nhánh Bảo) và job hằng ngày | Ghi `tblPassengerEntitlement`: `APPROVED`, `ValidFrom = hôm nay`, `SourceChannel = AUTO_DOB`. Trẻ đủ 6 tuổi thì tự đóng (`ValidTo = hôm qua`) |
| 3 | Hành khách | Có thể **quẹt thẻ ngay**, không mua vé | Quẹt vào: `FREE_ENTITLEMENT`, `COVERED_BY_FREE`, cước 0 (`TapServiceImpl`) |

Không có bước mua vé, không thanh toán, không PIN. Chuyến vẫn ghi `FareWeightMilli` để sau này quy đổi trợ giá (xem `dti-ve-mien-phi-nghiep-vu.md`).

### 4.2 Nhóm B: cần giấy tờ (`FREE_POOR`, `FREE_DISABLED`, `FREE_MERIT`)

Nguồn: `PassengerEntitlementApplicationServiceImpl`, `EntitlementReviewServiceImpl`, UNI-90 Q11, Q12, Q13.

| Bước | Ai | Việc | Hệ thống và luật |
|---|---|---|---|
| 1 | Hành khách | Xác thực CCCD trước | Chưa xác thực thì chặn: `ENTITLEMENT_VERIFICATION_REQUIRED`. Đây là Q12: chặn vé ưu tiên và miễn phí khi CCCD chưa duyệt, vé giá thường vẫn mua được |
| 2 | Hành khách | Chọn "Có, tôi muốn nhận ưu đãi", chọn đối tượng | Có hồ sơ `APPROVED` còn hiệu lực thì bỏ bước này (Q11) |
| 3 | Hành khách | Tải ảnh giấy tờ (một file chính, `FREE_POOR` thêm được trang hai), điền nơi cấp | Chỉ ảnh JPEG hoặc PNG, ≤ 5 MB. Bắt buộc có tên nơi cấp (`ENTITLEMENT_ISSUER_REQUIRED`). Có thể đọc tự động bằng OCR Gemini (tùy chọn) |
| 4 | Hành khách | Tải ảnh mặt | Tối đa 3 file, ≤ 5 MB mỗi file (Q11) |
| 5 | Hệ thống | Tạo hồ sơ `PENDING` | Mỗi người **chỉ một hồ sơ `PENDING`** (`ENTITLEMENT_PENDING_EXISTS`), và không nộp khi đã có quyền cùng loại còn hiệu lực (`ENTITLEMENT_ACTIVE_EXISTS`) |
| 6 | Nhân viên | Mở `/entitlements/review`, xem hồ sơ, giấy tờ, ảnh mặt | `GET /entitlements` |
| 7a | Nhân viên | **Duyệt** | `POST /entitlements/{id}/approve`: `APPROVED`, `ValidFrom = hôm nay`, `ValidTo` theo `DefaultValidityMonths` (các nhóm `FREE` đang là trống, tức không hết hạn). Gửi thông báo cho hành khách |
| 7b | Nhân viên | **Từ chối** | `POST /entitlements/{id}/reject`: `REJECTED` kèm lý do. Gửi thông báo |
| 8 | Hành khách | Quẹt thẻ, không mua vé | Như nhóm A bước 3 |

Chưa có câu trả lời nguồn nào về: hồ sơ phải duyệt trong bao lâu, và giấy tờ hộ nghèo hết hạn lúc nào (mục 6).

### 4.3 Nhóm C: ưu tiên giảm giá (`PRIORITY_STUDENT`, `PRIORITY_IZ_WORKER`)

Không miễn tiền, **vẫn mua vé**. Mục này chỉ để phân biệt với A và B. Nộp hồ sơ giống 4.2 (bước 1 đến 7), nhưng sau khi duyệt:

| Bước | Việc | Nguồn |
|---|---|---|
| 8 | Mua vé tháng `MULTI_MONTH` giá ưu tiên: hệ thống chọn hạng giá `PRIORITY` nếu quyền còn hiệu lực | `TicketPriceServiceImpl.getTimePassPrice`, `RiderClassSelector` |
| 9 | Thanh toán bằng ví UniPass và PIN ví (Q15); thiếu tiền thì nạp ZaloPay rồi quay lại | UNI-90 Q15 |
| 10 | Hồ sơ còn chờ duyệt thì **vẫn mua được mọi vé, vé tháng cũng vậy**, ở giá phổ thông (từ 10/12/2026, thay quyết định chặn 409 `ENTITLEMENT_REVIEW_PENDING` của ngày 08/12/2026). Vé đã mua dùng đến hết hạn, hệ thống không hoàn chênh lệch và không đổi giá lùi (bỏ hoàn ngày 08/12/2026, V56). Màn mua vé chỉ hiện một thông báo ngắn, không hứa hoàn tiền. Người được miễn (`FREE_*`) đã `APPROVED` thì không mua vé (409 `ACTIVE_FREE_ENTITLEMENT_EXISTS`) | UNI-90 mục 4e; UNI-97 mục 4.16 (Q110, Q111, Q113) |

### 4.4 Chuyến đi của người được miễn tiền (cả A và B)

Thứ tự chọn quyền chi trả khi quẹt thẻ lên xe (`07-afc-events-rides.md` mục B; `TapServiceImpl.decideCoverage`):

1. Miễn vùng Vành đai 1 (chốt lúc quẹt xuống, UNI-90 R1 b).
2. **Quyền `FREE` còn hiệu lực** → cước 0, `FREE_ENTITLEMENT`, `COVERED_BY_FREE`.
3. Vé thời gian còn hạn → `TIME_PASS`.
4. Ví điện tử → giữ tiền, trả lại phần thừa.

Người có cả quyền `FREE` lẫn vé tháng đi theo quyền `FREE`, **không trừ vé tháng** (`03 §4.5`). Quên quẹt xuống: chuyến để `OPEN`, không vào DTi (`07 §B.2`, UNI-58 Q4).

## 5. Việc cần sửa nếu bạn chốt hướng ở mục 4

**Cập nhật 04/12/2026:** các mục 1 đến 4 đã sửa trong UNI-97 (câu 1 mục 6 trả lời (a), mã lỗi 409; xem `.vibe/UNI-97/SPECS.md` mục 4.11). Mục 5 (Answer, `CLAUDE.md`) còn chờ người vận hành. Ban đầu: chưa sửa gì. Theo năm cổng của `CLAUDE.md` cần mã Jira (chưa có) và các câu ở mục 6 phải có Answer trước.

| # | Sửa | Chạm module của |
|---|---|---|
| 1 | Màn mua vé: người có quyền `FREE` còn hiệu lực **không vào luồng mua**; hiện thông báo "Bạn được miễn tiền vé, không cần mua vé, chỉ cần quẹt thẻ" | Frontend màn vé (Thu, Tuấn Anh); code mới do Bảo viết |
| 2 | `pickExpressConcession`, `purchaseEntitlementGate`: chỉ nhận quyền `PRIORITY`; bỏ `FREE` ra khỏi "mua nhanh" | Frontend |
| 3 | Sửa lời thông báo duyệt CCCD cho người từ 60 tuổi: bỏ "mua vé tháng giá 0 đồng" | Bảo |
| 4 | Test mới cho cả hai hướng: người `FREE` vào `/tickets` không thấy giá `STANDARD`; người `PRIORITY` vẫn mua nhanh đúng giá ưu tiên | Test |
| 5 | Cập nhật Answer của UNI-90 Q16, Q17 và sửa `CLAUDE.md` dòng `FREE_POOR` 60 tuổi, ghi vào nhật ký thay đổi thiết kế | Tài liệu |

## 5b. Mô tả flow do người vận hành dán ngày 04/12/2026, đối chiếu với code

Đoạn dán không ghi nguồn. Tôi coi nó là **mô tả ý định của bạn**, không phải căn cứ pháp lý. Phần giống tài liệu và code thì xác nhận; phần mới hoặc khác thì thành câu hỏi (mục 6).

| Ý trong đoạn dán | Đối chiếu | Kết luận |
|---|---|---|
| Nhóm miễn phí **không cần mua vé**, chỉ cần quyền `APPROVED`, quẹt cước 0 đồng | Khớp `07 §B.2`, `03 §4.5` và `TapServiceImpl.decideCoverage` | **Xác nhận hướng (a) của câu 1 mục 6.** Lỗi 1 và lỗi 2 ở mục 3 vẫn là lỗi cần sửa |
| Người ≥ 60 tuổi được nhận diện tự động qua CCCD | Khớp `EntitlementDerivationServiceImpl` (`age >= 60`, sau khi CCCD xác thực) | Đúng |
| Nhóm khác: tải ảnh chân dung, ảnh CCCD và giấy minh chứng, chờ duyệt | Khớp mục 4.2. Code: ảnh mặt tối đa 3 file ≤ 5 MB, giấy minh chứng ảnh JPEG hoặc PNG | Đúng |
| Nhóm ưu tiên (học sinh, sinh viên, công nhân KCN) bắt buộc mua vé tháng, giá ưu tiên 50% | Khớp: seed `MULTI_MONTH` 500.000 `STANDARD` và 250.000 `PRIORITY` (`V18__fare_catalog_seed.sql`) | Đúng |
| Phương tiện qua cổng: CCCD gắn chip, thẻ ảo QR, thẻ chip NFC | Code có đủ ba loại: `MediumType` = `APP_QR`, `NFC_CARD`, `CCCD_CHIP` | Đúng. Nhớ rằng mỗi tài khoản chỉ một `APP_QR` hoặc `NFC_CARD` ở `ACTIVE` (`CLAUDE.md`) |
| Thời gian duyệt 2 đến 5 ngày làm việc (miễn phí), 2 đến 3 ngày (ưu tiên) | Ba con số khác nhau trong ba nơi (UNI-90 Q17 ghi 3 ngày; đoạn dán ghi 2 đến 5 và 2 đến 3). Code không đặt hạn | **Chưa có nguồn chính thức** → câu 3 |
| Thẻ miễn phí mẫu cũ không gắn chip chỉ có giá trị đến hết 31/12/2026 | Không có trong code hay tài liệu. Seed không đặt hạn cho nhóm `FREE` | **Chưa có nguồn** → câu 2. Đây là thẻ giấy cũ ngoài hệ thống, không phải quyền `FREE` của UniPass |
| Nhóm mới từ 15/11/2026: người có tài năng và thân nhân, người làm việc tại Khu công nghệ cao Hòa Lạc | Người có tài năng: mới có đề xuất `FREE_TALENT` ở UNI-90 T3 đến T5, **cả ba chưa có Answer**, chưa có trong `EntitlementCatalogSeeder`. Khu CNC Hòa Lạc: **không có ở bất kỳ tài liệu hay code nào** trong repo | **Chưa có trong hệ thống** → câu 7 |
| Thanh toán vé ưu tiên "qua QR ngân hàng hoặc ví điện tử" | Khác UNI-90 Q15 đã chốt: trừ **ví UniPass + PIN ví**, thiếu tiền thì nạp ZaloPay rồi quay lại | **Khác nhau** → câu 8 |
| Đường đăng ký thẻ vật lý trên web `vedientuonline.com.vn` | Hệ thống có hồ sơ thẻ cứng (UNI-32, `docs/overview/.../uni-32-ho-so-the-phan-bo-dti.md`) | Không kiểm tiếp trong phiên này |

## 6. Câu hỏi cần bạn trả lời

**Trạng thái 04/12/2026:** câu 1 chọn (a). Câu 2 và 3 còn chờ văn bản (SPECS Q79). Câu 4 sửa `CLAUDE.md` (Q88). Câu 5 và 6 giữ như hiện tại (Q89). Câu 7 ghi "designed, not built" (Q80). Câu 8 giữ ví + PIN (Q90).

| # | Câu hỏi | Nguồn đã tra | Phương án |
|---|---|---|---|
| 1 | Người nhóm `FREE` có mua vé giá 0 không, hay chỉ cần quyền `FREE` rồi quẹt thẻ? | Hai nguồn trái nhau (mục 3 lỗi 3). Đoạn người vận hành dán 04/12/2026 mô tả hướng (a) (mục 5b), cần bạn xác nhận một câu | (a) Chỉ quyền `FREE`, không vé (khớp `07 §B.2`, code quẹt thẻ, `03 §4.5`; ít code nhất). (b) Có vé 0 đồng: phải thêm hạng giá `FREE` (đổi bảng giá, đổi kiểu `RiderClass`, quy tắc đổi lược đồ của `CLAUDE.md` phải hỏi và ghi nhật ký) |
| 2 | Giấy tờ `FREE_POOR` hết hạn lúc nào? | Văn bản gốc chưa đọc lại; chỉ có Facebook (mức C) nói 31/12 hàng năm. Seed đang để không hết hạn | Không hạn (như seed); hoặc 12 tháng như `PRIORITY_STUDENT`; hoặc hết 31/12 (cần văn bản chính thức) |
| 3 | Hồ sơ phải duyệt trong bao lâu? | Chỉ nguồn mức C nói 3 ngày làm việc | Không đặt hạn; hoặc đặt hạn nhưng cần văn bản |
| 4 | Sửa mốc `FREE_POOR` 60 tuổi trong `CLAUDE.md` thành `FREE_ELDERLY`? | `03` và seeder đều ghi `FREE_ELDERLY` từ 60 | Sửa; hoặc giữ và giải thích lý do |
| 5 | Người từ 60 tuổi nộp hồ sơ tay `FREE_ELDERLY` được không? | Code: loại tự cấp trả `ENTITLEMENT_TYPE_NOT_APPLYABLE` | Giữ (chỉ tự cấp); hoặc cho nộp tay khi CCCD thiếu ngày sinh |
| 6 | Mức xác thực `PENDING` của CCCD: người đủ 60 tuổi đang chờ duyệt CCCD có đi miễn được không? | Q12 chặn vé ưu tiên và miễn phí; quyền tự cấp chỉ chạy khi `EKYC_ID` hoặc `COUNTER_VERIFIED` | Giữ (chặn đến khi CCCD duyệt) |
| 7 | Có thêm nhóm **người có tài năng và thân nhân** (`FREE_TALENT`) và **người làm việc tại Khu CNC Hòa Lạc** vào hệ thống không? | Đoạn dán nói có từ 15/11/2026. `FREE_TALENT` mới là đề xuất chưa trả lời (UNI-90 T3 đến T5); Hòa Lạc không có nguồn nào trong repo | Làm cả hai (cần văn bản gốc để chốt giấy tờ và thời hạn, thêm loại vào `tblEntitlementType`, form hồ sơ, màn duyệt, test); hoặc ghi "designed, not built" |
| 8 | Thanh toán vé ưu tiên: ví UniPass + PIN (Q15) hay QR ngân hàng trực tiếp? | Đoạn dán nói QR ngân hàng hoặc ví điện tử; UNI-90 Q15 đã chốt ví UniPass + PIN | Giữ Q15 (nạp ví qua ZaloPay trước rồi trừ ví); hoặc đổi và ghi nhật ký |

## 7. Những câu hội đồng dễ hỏi

| Câu hỏi | Trả lời có nguồn |
|---|---|
| Người già có phải trả tiền vé tháng không? | Không có vé để trả: có quyền `FREE_ELDERLY` thì quẹt thẻ cước 0 (`07 §B.2`). Mốc từ đủ 60 tuổi (`03` bảng seed; NQ 07/2019 và QĐ 5290 ghi "người cao tuổi", không ghi "trên 60") |
| Ai duyệt, bao lâu? | Nhóm tuổi: không ai duyệt, hệ thống tự cấp sau xác thực CCCD. Nhóm giấy tờ: nhân viên duyệt ở `/entitlements/review`. Thời hạn chưa có nguồn chính thức (câu 3) |
| Nhà vận hành mất doanh thu khi chở người miễn không? | Thiết kế: doanh thu quy đổi thành trợ giá nhà nước (QĐ 3316 mục 3.3, xem `dti-ve-mien-phi-nghiep-vu.md`). Hiện P0 chưa tính (UP-CLR-18) |
| Trẻ đủ 6 tuổi thì sao? | Quyền tự đóng khi đủ 6 tuổi (`closeChild`, `ValidTo = hôm qua`) |
| Làm sao biết người dùng thẻ của người khác? | Ngoài phạm vi flow này; xem UniPass Guard (`uni-97-huong-dan-tong-hop.md`) |
| Vì sao có người miễn vẫn bị trừ tiền ví? | Không thể: `FREE` được kiểm trước vé và ví. Nhưng với lỗi 1 mục 3, có thể bị tính giá `STANDARD` khi **mua vé**. Phải sửa trước khi bảo vệ |

## 8. Nguồn

- Code nhánh `origin/feat/baod/fix-comment`: `EntitlementDerivationServiceImpl`, `PassengerIdentityApplicationServiceImpl`, `PassengerEntitlementApplicationServiceImpl`, `EntitlementReviewServiceImpl`, `EntitlementService`, `RiderClassSelector`, `TicketPriceServiceImpl`, `TicketOrderServiceImpl`, `TapServiceImpl`, `EntitlementCatalogSeeder`; `frontend/src/features/tickets/*`.
- `docs/database/03-passenger-identity-entitlement.md` (bảng seed, mục 4.4, 4.5), `07-afc-events-rides.md` mục B, `04-fare-product-catalog.md`.
- `.vibe/UNI-90/SPECS.md`: Q11, Q12, Q13, Q15, Q16, Q17 (Answer Q17 dẫn nguồn mức C), mục 4c.
- `docs/database/van-ban-can-cu.md` (bảng mức tin cậy).
- Đã chạy: Vitest và Maven unit test (mục 1). Chưa chạy: test scenario cần Postgres.
