# UNI-97: UniPass Guard, hướng dẫn đọc từ đầu đến cuối

Người phụ trách: Tuấn Anh. Tài liệu đề xuất gốc (chi tiết học thuật, giữ nguyên): `de-xuat-ai-unipass-guard.md`.
**Đây là file duy nhất bạn cần đọc để hiểu.** Chưa có dòng code nào cho UNI-97. Mọi câu hỏi cần bạn trả lời nằm ở **mục 10**.

## Mục lục

1. Câu chuyện: vì sao cần Guard
2. Kiến trúc UniPass trong một hình
3. Ba nhóm người và việc của họ
4. Bản đồ cơ sở dữ liệu: Guard đọc và ghi bảng nào
5. Hành trình một lượt quẹt, từng bước (ví dụ hành khách Nam đi xe buýt)
6. Đo xem model tốt hơn luật cũ bao nhiêu
7. Khi cảnh báo quá nhiều, nhân viên không thể bấm hết: cách xử lý thông minh
8. Train và Retrain: dùng khi nào
9. Số liệu có nguồn: 60 giây, 80 km/h, 0,75 lấy từ đâu
10. Hiện trạng repo, phạm vi demo và bảng câu hỏi QA
11. Sổ công thức đầy đủ (đọc hết rồi mới chọn)
12. Phản biện đề xuất ngoài (bản dán ngày 30/11/2026)
13. Phụ lục: mã chạy lại các số trong ví dụ

## Cách đọc

- Mọi số trong ví dụ ở mục 5 và 6 là **dữ liệu mô phỏng**, chạy thật bằng `scikit-learn 1.6.0` và `numpy 2.2.1` (đúng phiên bản trong `api/pyproject.toml`), `seed = 42`. Mã nguồn ở phụ lục. **Không có số nào do tôi tự đặt** trừ khi ghi "giả định".
- Hành khách Nam, Lan, Hùng là nhân vật tưởng tượng. Tọa độ hai điểm dừng lấy từ ví dụ trong `de-xuat-ai-unipass-guard.md` mục 4.1, cũng là giả định minh họa.
- **Mỗi phép tính theo một khuôn cố định:** *Công thức* (khung chữ đơn cách), *Ký hiệu* (bảng), *Các bước* (khung chữ đơn cách, có nhãn Bước 1, Bước 2…), rồi dòng `← KẾT QUẢ`. Công thức viết như toán: phân số có gạch ngang (tử số ở trên, mẫu số ở dưới), dùng ký hiệu √, Σ, ln, và hiện đúng ở mọi trình xem vì chỉ là chữ trong khung chữ đơn cách.
- Tên bảng và cột lấy từ `docs/database/` và các file migration `server/src/main/resources/db/migration/V*.sql`. Chỗ nào bảng **chưa có trong code** thì ghi rõ.
- `[U#]` là câu hỏi mở ở mục 10, `[Q#]` là câu hỏi mở của `de-xuat-ai-unipass-guard.md`. Đều là giả định, chưa phải quyết định.

---

## 1. Câu chuyện: vì sao cần Guard

### 1.1 UniPass đã chống gian lận được những gì

Hành khách quẹt thẻ ảo (`APP_QR`) hoặc thẻ NFC. Hệ thống đã có hai lớp bảo vệ bằng luật:

| Lớp 1 (luật, đã có) | Chặn được |
|---|---|
| QR ảo đổi mỗi 30 giây | Chụp màn hình QR gửi người khác (ảnh hết hạn sau 30 giây) |
| Một người một CCCD, mỗi tài khoản một thẻ `ACTIVE` | Một người có nhiều tài khoản, nhiều thẻ |

### 1.2 Còn lỗ hổng gì

Luật lớp 1 không chặn được những trường hợp sau, vì thẻ **vẫn hợp lệ**:

- Hai người dùng chung một thẻ hợp lệ (đưa QR trực tiếp lúc quẹt, hoặc cho mượn thẻ NFC).
- Cùng một thẻ quẹt ở hai nơi cách xa nhau, trong thời gian không thể đi kịp.
- Lạm dụng thẻ miễn giảm của người khác, hoặc vé tháng.
- Quẹt vào mà không bao giờ quẹt ra, lặp đi lặp lại.

### 1.3 Guard là lớp 2

**UniPass Guard** chấm điểm "mức đáng nghi" cho từng thẻ dựa trên hành vi quẹt, giải thích vì sao, rồi **để nhân viên xem xét**. Ví von: lớp 1 là **bảo vệ ở cổng** (kiểm tra thẻ có hợp lệ không), Guard là **camera giám sát** trong phòng điều khiển (nhìn hành vi bất thường, báo cho người trực).

### 1.4 Nói thẳng về giới hạn

- Giá vé buýt thấp (3.000 đồng cộng 450 đồng mỗi km), nên thiệt hại mỗi vụ nhỏ. Giá trị của Guard nằm ở **vé tháng, vé miễn giảm**, và ở việc giúp nhân viên **ưu tiên** ca nào xem trước.
- Dữ liệu demo là **mô phỏng**. Không chứng minh được "bắt được gian lận thật". Cái chứng minh được trước hội đồng là **kiến trúc chuẩn production**: một chỗ tính đặc trưng, registry có version, chạy thử song song (shadow), cổng chất lượng, người duyệt khác người train.
- AI chỉ cảnh báo. **AI không bao giờ ghi số tiền, không khóa thẻ** (quy tắc UP-AI-04 trong `CLAUDE.md`).

---

## 2. Kiến trúc UniPass trong một hình

Ví von **tòa nhà ba tầng**:

- **Tầng cổng (luật):** trả lời ngay `ALLOW` hoặc `DENY`. AI không can thiệp, nên AI hỏng thì hành khách vẫn đi bình thường.
- **Tầng chấm điểm (AI):** chạy sau, âm thầm, chấm điểm rủi ro.
- **Tầng con người:** nhân viên xem cảnh báo, đội kỹ thuật quản lý model.

```mermaid
flowchart TB
    subgraph NGUOI["Con người"]
        HK["Hành khách"]
        NV["Nhân viên vận hành"]
        AD["Đội kỹ thuật (admin AI)"]
    end

    subgraph WEB["Next.js frontend (chỉ hiển thị, không tính tiền)"]
        GATE["Màn /gate: cổng quẹt"]
        ALERT["Màn cảnh báo gian lận"]
        OPS["Màn AI Ops"]
    end

    subgraph SPRING["Spring Boot server (một process, package vn.unipass)"]
        TAP["Dịch vụ quẹt: kiểm tra luật, ghi lượt quẹt"]
        FEAT["Feature builder: SQL, nguồn đặc trưng DUY NHẤT"]
        GUARD["Guard service: gọi chấm điểm, ghi cảnh báo"]
        REG["Registry service: version, thăng cấp, rollback"]
        FB["Feedback API: nhân viên xác nhận hoặc báo nhầm"]
    end

    subgraph FAST["FastAPI api/ (chỉ chấm điểm, KHÔNG nối cơ sở dữ liệu, KHÔNG đụng tiền)"]
        SCORE["POST /fraud/score"]
        TRAIN["POST /models/train, /models/retrain"]
        DRIFT["POST /drift, GET /models/version/metrics"]
        FILES[("File model .joblib + sha256")]
    end

    DB[("PostgreSQL 16")]

    HK --> GATE --> TAP
    NV --> ALERT --> FB
    AD --> OPS --> REG
    TAP -->|ghi| DB
    TAP -.->|sau khi ALLOW, bất đồng bộ| FEAT
    FEAT -->|đọc| DB
    FEAT --> GUARD --> SCORE
    SCORE --> FILES
    GUARD -->|ghi cảnh báo| DB
    FB -->|cập nhật trạng thái, nhãn| DB
    REG -->|ghi registry| DB
    REG --> TRAIN
    TRAIN --> FILES
    TRAIN --> DRIFT
```

**Ba luật kiến trúc cần nhớ:**

1. **Chỉ có một chỗ tính đặc trưng: Spring Boot, bằng SQL.** Lúc train và lúc chạy thật dùng cùng một cách tính, tránh lệch (training-serving skew, mục 4.2 của đề xuất).
2. **FastAPI không nối cơ sở dữ liệu.** Spring gửi ma trận đặc trưng, FastAPI trả điểm. Nên không cần thêm driver Postgres.
3. **Thăng cấp, rollback, duyệt cảnh báo nằm ở Spring**, vì cần phân quyền và ghi `tblSystemLog`.

---

## 3. Ba nhóm người và việc của họ

| Ai | Việc | Màn hình | Họ **không** làm |
|---|---|---|---|
| **Hành khách** | Quẹt thẻ hoặc QR ở cổng | `/gate` | Không biết AI tồn tại |
| **Nhân viên vận hành** | Mở cảnh báo, xem lý do, dòng thời gian, bản đồ. Bấm **Xác nhận gian lận** hoặc **Báo nhầm** | Màn cảnh báo | Không train model |
| **Đội kỹ thuật (admin AI)** | Train, Retrain, xem chỉ số, Thăng cấp, Rollback | Màn AI Ops | Không xử lý từng cảnh báo. Người bấm Train hoặc Retrain **không được** tự bấm Thăng cấp (QG6) |

Các nhóm này nối nhau bằng vòng sau:

```mermaid
flowchart LR
    A["Hành khách quẹt"] --> B["Cổng: luật ALLOW/DENY"]
    B --> C["Guard chấm điểm sau"]
    C --> D["Cảnh báo NEW"]
    D --> E["Nhân viên duyệt"]
    E -->|nhãn 1 hoặc 0| F["Đội kỹ thuật Retrain"]
    F --> G["Version mới SHADOW"]
    G -->|đạt cổng, người KHÁC duyệt| H["ACTIVE"]
    H --> C
```

---

## 4. Bản đồ cơ sở dữ liệu: Guard đọc và ghi bảng nào

### 4.1 Hình quan hệ các bảng liên quan

```mermaid
erDiagram
    tblFareMedium ||--o{ tblTapEvent : "thẻ nào quẹt"
    tblFareMedium ||--o{ tblTapAttempt : "lượt bị từ chối"
    tblFareMedium ||--o{ tblRide : "chuyến của thẻ"
    tblStop ||--o{ tblTapEvent : "quẹt ở điểm dừng nào"
    tblFareMedium ||--o{ tblFraudAlert : "cảnh báo về thẻ"
    tblAiModelRegistry ||--o{ tblFraudAlert : "model nào chấm"
    tblFraudAlert ||--o{ tblFraudAlertRide : "bằng chứng (CHƯA CÓ trong code)"
    tblRide ||--o{ tblFraudAlertRide : "chuyến bằng chứng"

    tblTapEvent {
        bigint TapEventId PK
        timestamptz TappedAt
        int DeviceId
        uuid FareMediumId FK
        int StopId
        varchar ResultCode
    }
    tblTapAttempt {
        bigint TapAttemptId PK
        timestamptz AttemptedAt
        uuid FareMediumId
        varchar ResultCode
    }
    tblStop {
        int StopId PK
        numeric Latitude
        numeric Longitude
    }
    tblRide {
        bigint RideId PK
        uuid FareMediumId FK
        varchar Status
        timestamptz BoardedAt
    }
    tblFraudAlert {
        uuid FraudAlertId PK
        int ModelId FK
        varchar AlertType
        numeric RiskScore
        varchar Status
    }
    tblAiModelRegistry {
        int ModelId PK
        varchar ModelCode
        varchar ModelVersion
        varchar Status
    }
```

### 4.2 Bảng nào làm việc gì, và tình trạng trong code

| Bảng | Guard dùng để | Đọc / Ghi | Có trong code? | Nguồn thiết kế |
|---|---|---|---|---|
| `tblFareMedium` | Biết thẻ nào (`FareMediumId`), loại thẻ, trạng thái `ACTIVE`, `BLOCKED` | Đọc | Có (`V07__wallet.sql`) | `docs/database/05-account-wallet.md` mục 4.3 |
| `tblTapEvent` | Lượt quẹt **hợp lệ**: `TappedAt`, `DeviceId`, `StopId`, `FareMediumId`, `ResultCode` | Đọc | Có (`V10__tap_ride.sql`) | `07-afc-events-rides.md` mục 4.2 |
| `tblTapAttempt` | Lượt quẹt **bị từ chối**, đặc biệt `ResultCode = QR_CODE_EXPIRED` | Đọc | Có (`V43__tap_attempt.sql`) | `07-afc-events-rides.md` mục 4.2b |
| `tblStop` | Tọa độ `Latitude`, `Longitude` của điểm dừng để tính quãng đường | Đọc | Có (`V03__network.sql`) | `02-organization-network.md` mục 4.7 |
| `tblRide` | Chuyến đang mở (`Status = OPEN`), chồng nhau (`BoardedAt`, `AlightedAt`) | Đọc | Có (`V10__tap_ride.sql`) | `07-afc-events-rides.md` mục 4.3 |
| `tblAiModelRegistry` | Danh sách version model, `Status` (`SHADOW`, `ACTIVE`, `RETIRED`), `Metrics` (jsonb), `ArtifactUri` | Đọc và **ghi** | Có (`V21__ai_model_registry.sql`) | `10-ai.md` mục 4.1 |
| `tblFraudAlert` | Cảnh báo: `AlertType`, `Severity`, `RiskScore`, `Explanation` (jsonb), `Status`, `ReviewedBy`, `ReviewedAt` | **Ghi**, và nhân viên cập nhật | Có (`V12__ai_idempotency.sql`) | `10-ai.md` mục 4.3 |
| `tblFraudAlertRide` | Nối cảnh báo với các chuyến bằng chứng | **Ghi** | **Chưa có** | `10-ai.md` mục 4.4 |
| `tblSystemLog` | Nhật ký nghiệp vụ: ai bấm Train, ai Thăng cấp, ai duyệt | **Ghi** | Có (`V14__system_log.sql`) | `docs/database/11-system-audit.md` |
| `tblAiFeatureSnapshot` | Lưu lại đặc trưng để tái lập kết quả | Ghi | **Chưa có** (có thể để ngoài DB giai đoạn 1) | `10-ai.md` mục 3 |

**Quy tắc cứng (`10-ai.md` mục 1):** không có khóa ngoại nào từ `tblRide` hay sổ cái trỏ vào bảng AI, và AI không `UPDATE` giá hay trừ ví. Guard chỉ **đọc** bảng sự kiện, **ghi** bảng AI.

### 4.3 Mười một đặc trưng lấy từ bảng nào

Mỗi đặc trưng tính theo một thẻ (`FareMediumId`) trong một cửa sổ thời gian. Ví dụ ở mục 5 chỉ dùng F2 đến F6. Danh sách đặc trưng còn là đề xuất **[Q6]**.

| # | Đặc trưng | Đọc từ bảng và cột |
|---|---|---|
| F1 | Số lượt quẹt nhiều nhất trong một giờ | `tblTapEvent` (`TappedAt`, `FareMediumId`, `ResultCode = ALLOW`) |
| F2 | Số thiết bị khác nhau trong 10 phút | `tblTapEvent` (`DeviceId`, `TappedAt`, `FareMediumId`) |
| F3 | Số giây nhỏ nhất giữa hai lần quẹt `ALLOW` | `tblTapEvent` (`TappedAt`, `FareMediumId`) |
| F4 | Tốc độ suy ra lớn nhất (km/h) | `tblTapEvent` (`StopId`, `TappedAt`) nối `tblStop` (`Latitude`, `Longitude`) |
| F5 | Số chuyến chồng thời gian | `tblRide` (`Status = OPEN`, `BoardedAt`, `AlightedAt`, `FareMediumId`) |
| F6 | Số lần QR hết hạn trong 24 giờ | `tblTapAttempt` (`ResultCode = QR_CODE_EXPIRED`, `AttemptedAt`, `FareMediumId`) |
| F7 | Tổng lượt bị từ chối | `tblTapAttempt` |
| F8 | Tỷ lệ chuyến suy ra điểm xuống, 7 ngày | `tblRide` (`ExitInferred`) |
| F9 | Tỷ lệ quẹt ngoại tuyến, 7 ngày | `tblTapEvent` (`IsOffline`) |
| F10 | Tỷ lệ chuyến ban đêm, 7 ngày | `tblRide` (`BoardedAt`) |
| F11 | Số chuyến mỗi ngày, 7 ngày | `tblRide` |

**Hai lưu ý từ cấu trúc bảng thật:**

- `tblTapEvent.StopId` có thể **NULL** (cổng không rõ điểm dừng). Khi đó **không tính được F4** cho lượt quẹt đó. Cần quyết định xử lý thế nào, xem **U9**.
- `tblTapAttempt.FareMediumId` cũng có thể NULL ("khi đọc được QR"). Lượt QR sai chữ ký không gắn được vào thẻ nào, nên **không đếm vào F6** của thẻ nào cả. Tôi chưa kiểm tra trong code xem QR hết hạn nhưng đúng chữ ký có luôn ghi `FareMediumId` hay không.

---

## 5. Hành trình một lượt quẹt, từng bước

Nhân vật chính: **Nam**, dùng thẻ QR ảo đi xe buýt. Hai nhân vật đối chiếu: **Lan** (đi làm bình thường) và **Hùng** (nửa nghi ngờ).

### Bước 1. Nam quẹt, cổng trả lời ngay (tầng luật)

Sáng thứ Hai, Nam có hai chuyện:

| Giờ | Chuyện xảy ra | Bảng ghi |
|---|---|---|
| 07:52 | 3 lần quét QR bị từ chối vì hết hạn, thiết bị 214 | `tblTapAttempt` (`ResultCode = QR_CODE_EXPIRED`) |
| 07:54 | Quẹt lên xe, điểm dừng **A** (khu Hoàn Kiếm), `ALLOW` | `tblTapEvent` (`ResultCode = ALLOW`) |
| 07:58 | Quẹt lên xe, điểm dừng **B** (khu Cầu Giấy), thiết bị 377, `ALLOW` | `tblTapEvent` |

Cổng đọc `tblFareMedium` để biết thẻ còn `ACTIVE`, rồi trả `ALLOW` hoặc `DENY`. Cổng **không biết** hai lần quẹt của Nam đáng ngờ, vì luật cổng chỉ hỏi "thẻ có hợp lệ không".

**Luật cũ (60 giây)** hỏi: hai lần `ALLOW` có cách nhau dưới 60 giây không? Nam cách nhau 240 giây, 240 lớn hơn 60, nên luật cũ **không báo**. Luật cũ **bỏ sót** Nam.

### Bước 2. Spring gom "đặc trưng" bằng SQL (tầng chấm điểm bắt đầu)

Sau khi cổng đã trả lời, Spring Boot chạy các câu SQL đọc bảng ở mục 4.3 và tạo một hàng số cho thẻ của Nam:

| Đặc trưng | Ý nghĩa | **Nam** | **Hùng** | **Lan** | Trung vị thẻ bình thường (mô phỏng) |
|---|---|---|---|---|---|
| F2 | Số thiết bị khác nhau trong 10 phút | 2 | 1 | 1 | 1 |
| F3 | Số giây nhỏ nhất giữa hai lần quẹt | 240 | 900 | 2.400 | 2.425 |
| F4 | Tốc độ suy ra (km/h) | 99,8 | 45 | 18 | 18,0 |
| F5 | Số chuyến đang mở chồng nhau | 1 | 0 | 0 | 0 |
| F6 | Số lần QR hết hạn trong 24 giờ | 3 | 1 | 0 | 0 |

Nhìn bảng, **Nam lệch hẳn** so với thẻ bình thường. Lan sát mức trung vị. Hùng ở giữa.

**Bảng gọi:** `tblTapEvent`, `tblTapAttempt`, `tblRide`, `tblStop`. Spring **chỉ đọc**.

### Bước 3. Tính tốc độ suy ra (đặc trưng F4)

Đặc trưng F4 trả lời: "để quẹt ở A rồi quẹt ở B, một người phải đi nhanh bao nhiêu?"

**3a. Quãng đường giữa A và B (công thức Haversine).** Công thức này đổi hai tọa độ (vĩ độ, kinh độ) thành khoảng cách theo đường chim bay trên mặt cầu Trái Đất. Tọa độ lấy từ `tblStop.Latitude` và `tblStop.Longitude`.

| Điểm | Vĩ độ | Kinh độ |
|---|---|---|
| A (giả định) | 21,0285 | 105,8542 |
| B (giả định) | 21,0362 | 105,7906 |

**Công thức (Haversine)**, nguồn: `de-xuat-ai-unipass-guard.md` mục 4.1:

```
           Δφ                               Δλ
a = sin²( ──── ) + cos φ₁ · cos φ₂ · sin²( ──── )
           2                                2

d = 2 · R · atan2( √a , √(1 − a) )
```

| Ký hiệu | Nghĩa | Lấy từ đâu |
|---|---|---|
| φ₁, φ₂ | Vĩ độ điểm A, điểm B, **đổi sang radian** (radian = độ × π ÷ 180) | `tblStop.Latitude` |
| λ₁, λ₂ | Kinh độ điểm A, điểm B, đổi sang radian | `tblStop.Longitude` |
| Δφ, Δλ | Hiệu vĩ độ (φ₂ − φ₁) và hiệu kinh độ (λ₂ − λ₁) | Tính ra |
| R | Bán kính Trái Đất = 6.371.000 m | Hằng số |
| a | Số trung gian, nằm giữa 0 và 1 | Tính ra |
| d | Khoảng cách đường chim bay, đơn vị mét | Kết quả |

**Hướng dẫn tính từng bước** với A (21,0285; 105,8542) và B (21,0362; 105,7906):

```
Bước 1  Hiệu vĩ độ    Δφ = 21,0362 − 21,0285 = 0,0077°     →  1,3439 × 10⁻⁴ rad
Bước 2  Hiệu kinh độ   Δλ = 105,7906 − 105,8542 = −0,0636° →  −1,1100 × 10⁻³ rad
Bước 3  sin²(Δφ ÷ 2)                                          =  4,515 × 10⁻⁹
Bước 4  cos φ₁ × cos φ₂  (hai vĩ độ gần nhau)                ≈  0,8712
Bước 5  sin²(Δλ ÷ 2)                                          =  3,080 × 10⁻⁷
Bước 6  a = 4,515×10⁻⁹ + 0,8712 × 3,080×10⁻⁷                  ≈  2,729 × 10⁻⁷
Bước 7  c = 2 × atan2(√a, √(1−a))
          với √a = 5,224×10⁻⁴ và √(1−a) ≈ 0,9999999           ≈  1,0448 × 10⁻³ rad
Bước 8  d = R × c = 6.371.000 × 1,0448×10⁻³                   ≈  6.656 m   ← KẾT QUẢ
```

**Kiểm tra chéo bằng phép xấp xỉ phẳng** (mục 4.1 của đề xuất): Bắc–Nam 0,0077 × 111.195 ≈ 856 m. Đông–Tây 0,0636 × 111.195 × cos 21,03° ≈ 6.600 m. Cạnh huyền √(856² + 6.600²) ≈ 6.655 m. Khớp 6.656 m. Kết quả lưu dạng **số nguyên mét**, đúng quy ước dự án (tính khoảng cách này không liên quan tới cước nên không đi qua `DistanceMetres` của phần tiền).

**3b. Đổi thành tốc độ.**

**Công thức:**

```
           d
v (m/s) = ────
           Δt

v (km/h) = v · 3,6

            d
Δt_min = ───────
          v_max
```

Trong đó d là khoảng cách ở bước 3a (mét), Δt là số giây giữa hai lần quẹt (`tblTapEvent.TappedAt`), v_max là trần tốc độ (80 km/h = 80 ÷ 3,6 = 22,22 m/s, nguồn mục 9), Δt_min là thời gian tối thiểu để đi kịp. Nhân 3,6 để đổi m/s sang km/h.

**Hướng dẫn tính** (Nam đi 6.656 m trong 240 giây):


```
tốc độ = 6.656 m ÷ 240 s = 27,73 m/s
27,73 m/s × 3,6 = 99,8 km/h        (v > 80 nên bất khả thi)
Δt_min = 6.656 ÷ 22,22 = 299,5 giây (Nam chỉ mất 240 giây, thiếu khoảng 60 giây)
```

**Hiểu đơn giản:** để quẹt ở A rồi 4 phút sau quẹt ở B, một người phải đi **99,8 km/h**. Trần tốc độ của cả mạng (tàu metro 2A vận hành tối đa) là **80 km/h** (nguồn ở mục 9).

Nhìn ngược lại: ở 80 km/h (22,2 m/s), đi 6.656 m cần `6.656 ÷ 22,22 = 299,5 giây`, gần 5 phút. Nam chỉ mất 240 giây, **thiếu khoảng 60 giây**. Đây là dấu hiệu hai người dùng chung một thẻ, hoặc QR bị sao chép.

**Một điểm thuận lợi (suy luận toán học):** khoảng cách đường chim bay luôn nhỏ hơn hoặc bằng quãng đường đi thật. Nếu ngay cả tốc độ tính bằng đường chim bay đã vượt trần, thì tốc độ thật còn cao hơn. Nên ngưỡng này **không báo nhầm vì đo thiếu quãng đường**.

**Luật 60 giây tương đương gì:** ở 80 km/h, 60 giây đi được khoảng 1.333 m. Tức luật cũ chỉ đúng cho cặp điểm dừng cách nhau khoảng 1,3 km. Với cặp xa hơn nó bỏ sót, với cặp gần hơn nó báo thừa (hai lần quẹt cùng một điểm dừng cách nhau 30 giây cũng bị báo "di chuyển bất khả thi").

### Bước 4. Chấm điểm bằng Isolation Forest (độ "lạ")

**"Chấm điểm" là gì:** trả lời một câu hỏi bằng **một con số từ 0 đến 1**: "thẻ này, với hành vi vừa rồi, đáng nghi đến mức nào?". 0 là rất bình thường, 1 là rất đáng nghi. Con số **không phải xác suất chắc chắn** có gian lận, chỉ để **xếp hạng** ca nào xem trước.

Guard dùng **hai cách chấm** cùng lúc, vì mỗi cách bù điểm yếu của cách kia:

| Cách | Hỏi gì | Cần nhãn? | Ví von |
|---|---|---|---|
| **Isolation Forest** | "Thẻ này có **lạ** so với đám đông không?" | Không | Người lạ nổi bật trong đám đông, dù chưa ai nói họ làm gì sai |
| **Random Forest** | "Thẻ này có **giống** các vụ gian lận đã biết không?" | Có | Thám tử đã gặp nhiều vụ, nhận ra chiêu quen |

**Ý tưởng Isolation Forest bằng trò chơi 20 câu hỏi.** Chọn ngẫu nhiên một đặc trưng, đặt ngẫu nhiên một ngưỡng và hỏi "giá trị có nhỏ hơn ngưỡng này không?". Mỗi câu chia đám dữ liệu làm đôi.

- Người **bình thường** nằm giữa đám đông, phải hỏi rất nhiều câu mới tách được họ.
- Người **bất thường** như Nam (99,8 km/h trong khi hầu hết dưới 60) bị tách riêng chỉ sau vài câu.

Số câu hỏi cần để cô lập một thẻ gọi là **h**. Rừng có 100 cây, mỗi cây hỏi một kiểu, lấy trung bình ra **E[h]**. E[h] càng nhỏ, thẻ càng lạ.

**Cách xây một cây cô lập (iTree), theo bài báo gốc** (Liu, Ting, Zhou, IEEE ICDM 2008):

1. Lấy ngẫu nhiên ψ mẫu (bài báo dùng **ψ = 256**).
2. Chọn ngẫu nhiên một đặc trưng q, rồi chọn ngẫu nhiên một ngưỡng p nằm giữa giá trị nhỏ nhất và lớn nhất của q.
3. Chia thành hai nhánh: q < p và q ≥ p.
4. Lặp lại cho tới khi mỗi nút còn một mẫu hoặc đạt độ sâu giới hạn. Rừng gồm **t = 100** cây.

**Công thức:**

```
                       2 · (n − 1)
c(n) = 2 · H(n − 1) − ─────────────
                            n

H(i) ≈ ln(i) + 0,5772156649
```

```
                   E[h(x)]
s(x, n) = 2 ^ ( − ───────── )
                     c(n)
```

| Ký hiệu | Nghĩa |
|---|---|
| h(x) | Độ dài đường đi: số lần chia từ gốc tới lá chứa thẻ x trong **một** cây |
| E[h(x)] | Trung bình h(x) trên cả t = 100 cây |
| n | Số mẫu mỗi cây (ψ = 256) |
| H(i) | Số điều hòa, xấp xỉ ln(i) cộng hằng số Euler 0,5772156649 |
| c(n) | Độ dài đường đi **trung bình** để cô lập một điểm điển hình trong n mẫu. Dùng để chuẩn hóa |
| s(x, n) | Điểm bất thường từ 0 đến 1 |

**Cách đọc s:** E[h] tiến về 0 thì s tiến về 1 (rất bất thường). E[h] đúng bằng c(n) thì s = 0,5 (ranh giới). E[h] lớn thì s tiến về 0 (rất bình thường).

**Hướng dẫn tính c(256) từng bước:**

```
Bước 1  n = 256, nên n − 1 = 255
Bước 2  H(255) ≈ ln(255) + 0,5772 = 5,5413 + 0,5772   =  6,1185
Bước 3  2 × H(255) = 2 × 6,1185                       = 12,2370
Bước 4  2 × (n − 1) ÷ n = 2 × 255 ÷ 256               =  1,9922
Bước 5  c(256) = 12,2370 − 1,9922                     = 10,2448   ← KẾT QUẢ
```

Tức một điểm điển hình cần khoảng **10,2 câu hỏi** mới bị cô lập.

**Hướng dẫn tính s cho một thẻ** (ví dụ Nam):

```
Bước 1  Lấy E[h] do rừng đo                      E[h] = 5,83
Bước 2  Chia cho c(256)                          5,83 ÷ 10,2448 = 0,569
Bước 3  Đổi dấu, lấy 2 mũ kết quả                2 ^ (−0,569)   = 0,674   ← KẾT QUẢ s
```

**Lưu ý khi dùng thư viện:** `sklearn.ensemble.IsolationForest.score_samples` trả về **số âm** của s (càng âm càng bất thường). Khi đưa lên màn hình phải đổi về thang 0 đến 1 như trên **[Q7]**.

**Áp dụng cho ba người** (E[h] do `scikit-learn` đo thật trên dữ liệu mô phỏng):

| Người | E[h] | Phép tính | **s** | Nghĩa |
|---|---|---|---|---|
| Nam | 5,83 | 2^(−5,83 ÷ 10,2448) = 2^(−0,569) | **0,674** | Bị tách rất sớm, lạ |
| Hùng | 10,73 | 2^(−10,73 ÷ 10,2448) = 2^(−1,047) | **0,484** | Gần mức điển hình, hơi lạ |
| Lan | 16,09 | 2^(−16,09 ÷ 10,2448) = 2^(−1,571) | **0,337** | Rất bình thường |

**Cách đọc:** s = 0,5 là ranh giới. Lớn hơn 0,5 là lạ hơn mức điển hình, nhỏ hơn 0,5 là bình thường hơn.

**Giới hạn:** Isolation Forest chỉ nói "lạ", không nói "gian lận". Người đổi tuyến bất thường kiểu hợp lệ cũng có điểm cao.

**Bảng gọi:** không có. FastAPI nhận ma trận số từ Spring, **không nối cơ sở dữ liệu**. Model đọc từ file `.joblib` trong kho artifact (đường dẫn lưu ở `tblAiModelRegistry.ArtifactUri`).

### Bước 5. Chấm điểm bằng Random Forest (độ "giống gian lận đã biết")

Random Forest cần **dữ liệu có nhãn**: thẻ đã được xác nhận gian lận (nhãn 1) hay bình thường (nhãn 0). Nhãn đến từ nhân viên (bước 9).

**Ý tưởng** (Breiman, Machine Learning, 2001): 100 cây quyết định, mỗi cây học trên một mẫu bootstrap (bốc ngẫu nhiên có hoàn lại) và chỉ xét một tập con ngẫu nhiên các đặc trưng ở mỗi lần chia. Mỗi cây "bỏ phiếu".

**Công thức:**

```
      p₁ + p₂ + … + p_T
p̂ = ───────────────────
              T
```

| Ký hiệu | Nghĩa |
|---|---|
| x | Hàng đặc trưng (F2 đến F6) của một thẻ |
| T | Số cây (100) |
| p_t(y = 1 \| x) | Xác suất cây thứ t cho rằng thẻ x là gian lận (tỷ lệ mẫu gian lận trong lá mà x rơi vào) |
| p̂ | Điểm cuối của Random Forest, từ 0 đến 1 |

**Hướng dẫn tính:** bước 1 cho thẻ chạy qua từng cây, lấy p_t. Bước 2 cộng 100 giá trị. Bước 3 chia cho T = 100. Ví dụ Hùng: 41 cây nghiêng về gian lận, tính cả xác suất từng cây ra p̂ ≈ 0,40. Bảng dưới là kết quả:


| Người | Số cây bỏ phiếu gian lận | **p** |
|---|---|---|
| Nam | 100 / 100 | **1,00** |
| Hùng | 41 / 100 | **0,40** |
| Lan | 0 / 100 | **0,00** |

**Dữ liệu lệch lớp.** Trong dữ liệu mô phỏng chỉ có 63 thẻ gian lận trên 2.163 thẻ để học. Nếu để nguyên, model học "đoán bình thường là đúng gần hết". Giải pháp `class_weight="balanced"` làm mỗi mẫu gian lận nặng hơn theo công thức:

```
          n
w_c = ─────────
       k · n_c
```

Trong đó n là tổng số mẫu học (2.163), k là số lớp (2: bình thường, gian lận), n_c là số mẫu của lớp c. Cách tính từng bước:


```
trọng số gian lận     = 2163 ÷ (2 × 63)   ≈ 17,2
trọng số bình thường  = 2163 ÷ (2 × 2100) ≈ 0,515
```

Mỗi thẻ gian lận "nặng" gấp khoảng **33 lần** thẻ bình thường (17,2 ÷ 0,515 ≈ 33,3, đúng bằng 2.100 ÷ 63).

**Tăng cường độ dốc (Histogram Gradient Boosting)** là phương án thay cho Random Forest ở tầng 2 (Ke và cộng sự, NeurIPS 2017; trong `scikit-learn` là `HistGradientBoostingClassifier`). Xây cây lần lượt, mỗi cây sửa lỗi của tổng các cây trước:

```
F_m(x) = F_(m−1)(x) + η · h_m(x)
```

η là tốc độ học, h_m là cây mới khớp với gradient âm của hàm mất mát log-loss. Ví dụ F₀ = 0, η = 0,1, ba cây cho h₁ = 2, h₂ = 1,5, h₃ = 1 thì F₃ = 0 + 0,1×2 + 0,1×1,5 + 0,1×1 = 0,45 (số minh họa, không phải kết quả chạy). Điểm xác suất là sigmoid(F₃). Đề xuất chọn một trong hai, chưa chốt **[Q7]**.

**Đặc trưng quan trọng nhất theo model** (`feature_importances_`, lần chạy này): F3 0,442, F6 0,235, F4 0,225, F5 0,086, F2 0,012.

### Bước 6. Kết hợp hai điểm và so với ngưỡng τ

Quy tắc kết hợp là câu hỏi mở **[Q7]**. Giả sử lấy giá trị lớn hơn và ngưỡng τ = 0,7 (giả định):

| Người | s (IF) | p (RF) | Điểm cuối | So với τ = 0,7 | Kết quả |
|---|---|---|---|---|---|
| Nam | 0,674 | 1,00 | **1,00** | ≥ 0,7 | **Có cảnh báo** |
| Hùng | 0,484 | 0,40 | **0,484** | < 0,7 | Không cảnh báo |
| Lan | 0,337 | 0,00 | **0,337** | < 0,7 | Không cảnh báo |

Hùng không bị báo vì chưa đủ nghi ngờ. Hạ τ thì bắt nhiều hơn nhưng nhân viên phải xem thêm nhiều ca vô ích (mục 6.3).

### Bước 7. Tạo "lý do" để cảnh báo giải thích được

Nhân viên không tin một con số trần trụi. Cách đơn giản: xem đặc trưng nào của Nam lệch xa nhất so với thẻ bình thường, bằng **độ lệch chuẩn hóa vững**:

**Công thức** (Iglewicz và Hoaglin, *How to Detect and Handle Outliers*, 1993):

```
     0,6745 · (x − median)
z = ───────────────────────
              MAD

MAD = median( | x − median | )
```

| Ký hiệu | Nghĩa |
|---|---|
| x_j | Giá trị đặc trưng j của thẻ đang xét |
| median_j | Trung vị của đặc trưng j trên các thẻ bình thường |
| MAD_j | Độ lệch tuyệt đối trung vị: trung vị của khoảng cách từ mỗi giá trị đến trung vị |
| 0,6745 | Hệ số để MAD tương đương độ lệch chuẩn khi dữ liệu gần phân phối chuẩn |
| z_j | Độ lệch của thẻ này so với thẻ bình thường. |z| lớn hơn khoảng 3,5 là lệch đáng kể |

Dùng trung vị và MAD thay vì trung bình và độ lệch chuẩn vì chính các điểm gian lận kéo lệch trung bình.

**Hướng dẫn tính MAD bằng tay** (ví dụ giả định, 5 thẻ bình thường có đặc trưng 1, 1, 2, 2, 10):

```
Dữ liệu: 5 thẻ bình thường có đặc trưng  1, 1, 2, 2, 10

Bước 1  Sắp xếp, lấy giá trị giữa:  1, 1, [2], 2, 10        →  median = 2
Bước 2  Khoảng cách tới median:     |1−2| |1−2| |2−2| |2−2| |10−2|
                                  =   1     1     0     0     8
Bước 3  Sắp xếp, lấy giá trị giữa:  0, 0, [1], 1, 8         →  MAD = 1
Bước 4  Thẻ có x = 10:  z = 0,6745 × (10 − 2) ÷ 1           ≈  5,40   ← KẾT QUẢ
```

Giá trị 10 bị coi là lệch rõ (5,40 > 3,5), dù nếu dùng trung bình thì 10 đã kéo trung bình lên 3,2 và che bớt độ lệch.

**Áp dụng cho Nam.** Với thẻ bình thường (mô phỏng), F4 có trung vị 18,03 và MAD 4,85. Với Nam, x = 99,8:

```
z(F4) = 0,6745 × (99,8 − 18,03) ÷ 4,85 = 0,6745 × 81,77 ÷ 4,85 ≈ 11,4
```

11,4 rất lớn so với ngưỡng 3,5 mà Iglewicz và Hoaglin gợi ý. F3 của Nam chỉ có z = −1,61, **không nổi bật** khi nhìn riêng. Lý do hàng đầu hiện cho nhân viên: "tốc độ suy ra 99,8 km/h".

> **Lỗ hổng phát hiện khi chạy thật:** với đặc trưng đếm (F2, F5, F6) hầu hết thẻ bình thường có giá trị 0 hoặc 1, nên **MAD = 0 và công thức chia cho 0**. Lần chạy này MAD của F2, F5, F6 đều bằng 0. Đề xuất mục 3.7 chưa nói cách xử lý. Xem **U10**.

### Bước 8. Ghi cảnh báo vào cơ sở dữ liệu

Điểm vượt τ, Spring ghi **một dòng `tblFraudAlert`**:

| Cột | Giá trị cho Nam |
|---|---|
| `FraudAlertId` | UUID mới |
| `ModelId` | Khóa ngoại tới `tblAiModelRegistry` (version `ACTIVE`) |
| `AlertType` | Một trong `PASS_SHARING`, `IMPOSSIBLE_TRAVEL`, `DUPLICATE_TAP`, `EXCESSIVE_INFERRED_EXIT`, `BALANCE_MISMATCH`, `VELOCITY` (do CHECK trong `V12`). Ca của Nam gần `PASS_SHARING` nhất |
| `Severity` | `LOW`, `MEDIUM`, `HIGH` hoặc `CRITICAL`. Cách ánh xạ từ điểm là **U6** |
| `RiskScore` | Điểm 0 đến 1, kiểu `numeric(6,5)`, ví dụ `1.00000` |
| `FareMediumId`, `TransitAccountId` | Thẻ và tài khoản của Nam |
| `Explanation` (jsonb) | Lý do (tốc độ, QR hết hạn, số thiết bị) và version model |
| `Status` | `NEW` |

Đồng thời (theo thiết kế): ghi các chuyến bằng chứng vào `tblFraudAlertRide` (**bảng chưa có trong code**, xem U12) và ghi `tblSystemLog` (nhật ký nghiệp vụ).

**Ví và chuyến không đổi.** Không có dòng sổ cái mới, `tblRide` giữ nguyên (UP-AI-04).

### Bước 9. Nhân viên mở cảnh báo, quyết định (tầng con người)

Nhân viên mở màn cảnh báo, gọi `GET /fraud-alerts` (đã có, quyền `FRAUD:VIEW`, đọc `tblFraudAlert`). Thấy lý do "99,8 km/h", 3 lần QR hết hạn, 2 thiết bị. Bấm **Xác nhận gian lận**:

| Cột `tblFraudAlert` | Thay đổi |
|---|---|
| `Status` | `NEW` → `UNDER_REVIEW` → `CONFIRMED` (hoặc `FALSE_POSITIVE`, `DISMISSED`) |
| `ReviewedBy`, `ReviewedAt` | Người và thời điểm duyệt |
| `ResolutionAction` | `BLACKLIST_MEDIUM`, `SUSPEND_ACCOUNT` hoặc `NONE`. **Khóa thẻ là quyết định của con người**, không phải AI |

**Quy ước nhãn** (mục 7.5 đề xuất): `CONFIRMED` thành **nhãn 1**, `FALSE_POSITIVE` thành **nhãn 0** cho lần Retrain sau. `DISMISSED` không thành nhãn.

**Hiện trạng:** `FraudAlertController` mới chỉ có `GET /fraud-alerts`. **Thao tác duyệt (đổi `Status`) chưa có**, UNI-97 phải xây. Tên quyền cho thao tác này đang không thống nhất, xem **U13**.

### Bước 10. Học lại và đưa model mới lên (tầng kỹ thuật)

1. Đủ M nhãn mới (số M là **[Q3]**), đội kỹ thuật bấm **Retrain** ở màn AI Ops.
2. Spring xuất ma trận đặc trưng và nhãn theo cửa sổ thời gian, gọi FastAPI `/models/retrain`. FastAPI trả `modelVersion`, `metrics`, `artifactSha256`.
3. Spring ghi **một dòng mới** vào `tblAiModelRegistry` (ví dụ `ModelCode = FRAUD_IFOREST`, `ModelVersion = 1.1.0`, `Status = SHADOW`, `Metrics` là jsonb chỉ số, `ArtifactUri` trỏ file). Mỗi version là một dòng mới.
4. Version `SHADOW` chạy **song song** với version `ACTIVE`, điểm của nó chỉ được lưu để so sánh, **không sinh cảnh báo**. Nơi lưu điểm shadow là câu hỏi **[Q2]**.
5. Đạt cổng chất lượng QG1 đến QG6 (mục 7.2 đề xuất) và có **người khác** người train bấm Thăng cấp: `1.1.0` thành `ACTIVE` (`ActivatedAt` được ghi), `1.0.0` thành `RETIRED` (`RetiredAt`).

```mermaid
stateDiagram-v2
    [*] --> SHADOW: Train hoặc Retrain xong, đạt cổng offline
    SHADOW --> ACTIVE: đạt cổng shadow và người KHÁC duyệt
    SHADOW --> RETIRED: không đạt hoặc bị thay
    ACTIVE --> RETIRED: version mới lên hoặc rollback
    RETIRED --> ACTIVE: rollback có duyệt
```

**Thiếu cột:** bảng `tblAiModelRegistry` hiện **không có** cột "người train", "người duyệt", "loại train hay retrain", "version gốc" mà QG6 và Retrain cần. Việc thêm cột là **đổi schema**, phải hỏi và ghi nhật ký theo `docs/agent/orchestrator.md`. Xem **U12**.

---

## 6. Đo xem model tốt hơn luật cũ bao nhiêu

Đây là bước chứng minh trước hội đồng. Đo trên **tập test mô phỏng: 927 thẻ, trong đó 27 thẻ gian lận và 900 thẻ bình thường**, không dùng lại thẻ đã học.

### 6.1 Bốn ô của ma trận nhầm lẫn

| | Thực tế gian lận | Thực tế bình thường |
|---|---|---|
| **Model báo gian lận** | TP (bắt đúng) | FP (báo nhầm) |
| **Model báo bình thường** | FN (bỏ sót) | TN (đúng) |

**Công thức, nói bằng lời:**

- **Precision** = TP ÷ (TP + FP): *trong số cảnh báo đã bật, bao nhiêu phần là thật.* Cao thì nhân viên ít xem oan.
- **Recall** = TP ÷ (TP + FN): *trong số gian lận có thật, bắt được bao nhiêu phần.* Cao thì ít bỏ sót.
- **F1** = 2·P·R ÷ (P + R): một con số cân bằng hai cái trên.
- **F2** coi Recall quan trọng gấp đôi Precision (bỏ sót nặng hơn báo nhầm).

**Công thức:**

```
                TP
Precision = ─────────
             TP + FP

             TP
Recall = ─────────
          TP + FN
```

```
      2 · P · R
F1 = ───────────
        P + R

      (1 + β²) · P · R
Fβ = ──────────────────
         β² · P + R

                  5 · P · R
F2 (β = 2): F2 = ───────────
                  4 · P + R
```

F₂ là F_β với β = 2, nên viết ra là F₂ = 5·P·R ÷ (4·P + R).

**Hướng dẫn tính F2** cho Random Forest ở τ = 0,7:

```
P = 25 ÷ 25 = 1,000          R = 25 ÷ 27 = 0,926
Tử số   = 5 × P × R     = 5 × 1,000 × 0,926 = 4,630
Mẫu số  = 4 × P + R     = 4 × 1,000 + 0,926 = 4,926
F2      = 4,630 ÷ 4,926                      = 0,940   ← KẾT QUẢ
```

**Điểm trung bình (Average Precision) và PR-AUC.** Sắp các cảnh báo từ điểm cao xuống thấp, mỗi lần gặp một ca gian lận thật thì cộng thêm phần tăng Recall nhân với Precision lúc đó (cách `average_precision_score` của `scikit-learn` tính PR-AUC; Saito và Rehmsmeier, PLOS ONE, 2015, vì đường ROC dễ gây hiểu lầm khi dữ liệu lệch lớp):

```
AP = Σ (Rₙ − Rₙ₋₁) · Pₙ
```

**Ví dụ tay** (giả định): 4 cảnh báo xếp theo điểm giảm dần, nhãn thật là 1, 1, 0, 1, tổng có 3 ca gian lận thật.

```
Cảnh báo xếp theo điểm giảm dần. Nhãn thật: 1, 1, 0, 1  (tổng 3 ca gian lận thật)

Vị trí  Nhãn  Precision tới đây   Recall tới đây   Phần cộng (Rₙ − Rₙ₋₁) × Pₙ
  1      1      1 ÷ 1 = 1,000      1 ÷ 3 = 0,333     0,333 × 1,000 = 0,333
  2      1      2 ÷ 2 = 1,000      2 ÷ 3 = 0,667     0,333 × 1,000 = 0,333
  3      0      2 ÷ 3 = 0,667      0,667 (không đổi)  0
  4      1      3 ÷ 4 = 0,750      3 ÷ 3 = 1,000     0,333 × 0,750 = 0,250
                                                     ─────────────────────
                                                     AP = 0,917   ← KẾT QUẢ
```


**Precision@k (độ chính xác trên k cảnh báo đầu).** Nhân viên chỉ xem được k ca mỗi ngày, nên đo Precision chỉ trên k ca điểm cao nhất (Dal Pozzolo và cộng sự, IEEE TNNLS, 2017). Với ví dụ trên, k = 3: trong 3 ca đầu có 2 ca gian lận thật, P@3 = 2 ÷ 3 = **0,667**.

### 6.2 Kết quả

| Cách phát hiện | TP | FP | FN | TN | Precision | Recall | F1 | Accuracy |
|---|---|---|---|---|---|---|---|---|
| Luôn nói "bình thường" | 0 | 0 | 27 | 900 | 0 | **0** | 0 | **97,09%** |
| Luật cũ (dưới 60 giây) | 1 | 0 | 26 | 900 | 1,000 | 0,037 | 0,071 | 97,20% |
| Luật tốc độ (trên 80 km/h) | 15 | 23 | 12 | 877 | 0,395 | 0,556 | 0,462 | 96,22% |
| Random Forest, τ = 0,7 | 25 | 0 | 2 | 900 | 1,000 | 0,926 | 0,962 | 99,78% |

**Tính tay hai dòng cuối:**

```
Luật tốc độ: Precision = 15 ÷ (15+23) = 0,395   Recall = 15 ÷ (15+12) = 0,556
             F1 = 2 × 0,395 × 0,556 ÷ (0,395 + 0,556) = 0,462
Random Forest τ=0,7: Precision = 25 ÷ 25 = 1,000   Recall = 25 ÷ 27 = 0,926
             F1 = 2 × 1,000 × 0,926 ÷ 1,926 = 0,962
Luôn bình thường:    Accuracy = 900 ÷ 927 = 97,09%
```

**Vì sao không dùng Accuracy làm chỉ số chính:** dòng đầu là một "model" không làm gì, vậy mà đạt 97,09%, cao hơn cả luật tốc độ (96,22%). Chỉ Recall lộ ra nó bắt được 0 trên 27. Gian lận ngoài đời còn hiếm hơn 3%, nên Accuracy càng vô nghĩa.

### 6.3 Điều phải nói thẳng khi trình bày

1. Luật cũ bắt được 1 trên 27 là hệ quả cách tôi mô phỏng (khoảng cách giữa hai lần quẹt rải từ 30 đến 900 giây). Nó minh họa điểm yếu của luật chỉ nhìn thời gian, **chưa phải tỷ lệ ngoài đời**.
2. Luật tốc độ có Precision thấp (0,395) vì tôi cố ý thêm 3% thẻ bình thường có tốc độ suy ra trên 60 km/h (ví dụ sai tọa độ điểm dừng). Bài học: **chỉ dựa vào tốc độ thì báo nhầm nhiều**, nên cần model kết hợp nhiều đặc trưng.
3. Random Forest đạt Precision 1,000 vì dữ liệu mô phỏng còn quá sạch (thẻ bình thường hầu như không bao giờ có F3 dưới 600 giây). **Đừng trình bày 0,962 như kết quả thực tế.** Nó chứng minh "pipeline chạy đúng", chưa chứng minh "bắt gian lận thật". Xem **U11**.
4. PR-AUC (diện tích dưới đường Precision-Recall): Random Forest 0,997, Isolation Forest (không dùng nhãn) 0,91.

### 6.4 Chọn ngưỡng τ theo chi phí

**Công thức:**

```
Cost(τ) = c_FN · FN(τ) + c_FP · FP(τ)
```

c_FP là công nhân viên xem một cảnh báo nhầm (và phiền cho hành khách bị nghi oan). c_FN là thiệt hại khi bỏ sót một vụ gian lận. Chọn τ làm Cost nhỏ nhất. **Hướng dẫn tính:** với mỗi τ, đếm FN và FP trên tập test, rồi nhân hệ số và cộng. Ví dụ τ = 0,9 có FN = 6, FP = 0: Cost = 5 × 6 + 1 × 0 = 30.

Hai hệ số **c_FN, c_FP là giả định**, cần nghiệp vụ quyết **[Q3]**. Dùng c_FN = 5, c_FP = 1:

| τ | FN | FP | Cost = 5×FN + 1×FP |
|---|---|---|---|
| 0,9 | 6 | 0 | 30 |
| 0,7 | 2 | 0 | 10 |
| 0,5 | 1 | 0 | 5 |
| 0,3 | 1 | 0 | 5 |

Trên dữ liệu mô phỏng sạch, hạ τ gần như không tốn thêm báo nhầm, nên cost cứ giảm. Dữ liệu thật sẽ kéo FP tăng và có điểm tối ưu ở giữa. Màn AI Ops có **thanh trượt ngưỡng** để người xem tự thấy sự đánh đổi.

---

## 7. Khi cảnh báo quá nhiều, nhân viên không thể bấm hết: cách xử lý thông minh

Nhân viên không cần xem từng cảnh báo. Các cách dưới đây giảm khối lượng mà vẫn giữ nguyên "con người quyết định, AI không đụng tiền".

| # | Cách | Ý tưởng | Đổi schema? |
|---|---|---|---|
| 1 | **Giới hạn theo sức người** | Đặt k = số ca xem được mỗi ngày, chỉ đưa k ca điểm cao nhất lên màn hình (Precision@k, mục 3.5 đề xuất, k là Q3) | Không |
| 2 | **Gộp thành hồ sơ theo thẻ** | Một thẻ đáng nghi thường sinh nhiều cảnh báo. Gộp theo thẻ và ngày, xem một lần, bấm một lần | **Có**, cần bảng "case" mới |
| 3 | **Ưu tiên theo thiệt hại** | Cùng điểm 0,8, ca vé tháng hoặc miễn giảm xem trước vé lượt giá thấp. Trọng số này cần nguồn | Không |
| 4 | **Bấm hàng loạt (bulk)** | Chọn nhiều cảnh báo cùng lý do, đóng một lần bằng `DISMISSED` (trạng thái đã có trong `tblFraudAlert.Status`). `DISMISSED` **không thành nhãn**, nên không làm hỏng dữ liệu học | Không |
| 5 | **Chỉ hỏi người ca "không chắc"** (active learning) | Ca model chắc chắn (p ≈ 1 hoặc 0) dạy model rất ít. Ca p ≈ 0,4 đến 0,6 (như Hùng, p = 0,40) dạy nhiều nhất. **Phải trộn mẫu ngẫu nhiên mỗi ngày** (Q3), nếu không dữ liệu học bị lệch vì model không bao giờ biết mình bỏ sót gì | Không |
| 6 | **Chống báo lặp (cooldown)** | Thẻ đã có cảnh báo đang mở cùng lý do thì không sinh mới trong N giờ. Số N cần nguồn | Không |

**Cách không nên làm:** để model tự gán nhãn cho ca điểm cao rồi tự học lại. Đây là vòng lặp tự củng cố: model tin chính quyết định cũ của mình, sai lệch tăng dần mà không ai biết. **Nhãn dùng để học chỉ nên đến từ người**, hoặc từ bằng chứng độc lập (hành khách khiếu nại, thẻ bị khóa theo quy trình riêng).

**Gợi ý cho demo:** làm thật cách 1, 4, 5 (mẫu ngẫu nhiên). Ghi "thiết kế, chưa build" cho cách 2, 3, 6. Lý do cắt cách 2: cần bảng mới, tức đổi schema. Xem **U14**.

---

## 8. Train và Retrain: dùng khi nào

| | **Train** | **Retrain** |
|---|---|---|
| Hiểu đơn giản | Dạy model từ đầu | Dạy lại model đang chạy bằng dữ liệu mới, giữ nguyên cách học |
| Dùng khi | Chưa có model, hoặc đổi thuật toán, đặc trưng, cấu hình | Model `ACTIVE` kém dần, hoặc đã có thêm nhãn |
| Cấu hình | Người train chọn | Kế thừa từ version gốc (`parentVersion`), không đổi |
| Dữ liệu | Cửa sổ do người train chọn | Cửa sổ trượt mới, gồm nhãn nhân viên, ghi nguồn nhãn |
| Báo cáo thêm | Chỉ số so với luật baseline | Chỉ số so với version gốc, trên **cùng tập test** |
| Kết quả | Version mới `SHADOW` | Version mới `SHADOW`, có version gốc |
| API (đề xuất) | `POST /models/train` | `POST /models/retrain` |

**Ví dụ chọn:**

| Tình huống | Chọn |
|---|---|
| Tuần 1, chưa có model | Train |
| Tuần 3, nhân viên xác nhận thêm nhiều ca, Recall tụt | Retrain |
| Thấy Isolation Forest bỏ sót, muốn thử Random Forest | Train |
| Mở tuyến metro mới, dữ liệu đổi phân phối (PSI > 0,25) | Retrain |

**Công thức PSI (Population Stability Index)**, dùng để biết dữ liệu hiện tại đã lệch bao nhiêu so với lúc train, tính riêng cho từng đặc trưng (Gama và cộng sự, ACM Computing Surveys, 2014 phân biệt trôi dữ liệu và trôi khái niệm):

```
                         aᵢ
PSI = Σ (aᵢ − eᵢ) · ln( ──── )
                         eᵢ
```

| Ký hiệu | Nghĩa |
|---|---|
| B | Số khoảng chia giá trị của đặc trưng |
| e_i | Tỷ lệ mẫu rơi vào khoảng i **lúc train** |
| a_i | Tỷ lệ mẫu rơi vào khoảng i **hiện tại** |

**Hướng dẫn tính** (ví dụ trong đề xuất mục 3.8, chia 3 khoảng): e = (0,5; 0,3; 0,2), a = (0,4; 0,3; 0,3).

```
e (lúc train) = 0,5 ; 0,3 ; 0,2        a (hiện tại) = 0,4 ; 0,3 ; 0,3

Khoảng   a − e          ln(a ÷ e)         Phần cộng (a − e) × ln(a ÷ e)
  1      −0,1           ln(0,8) = −0,2231        0,0223
  2       0             ln(1)   =  0             0
  3      +0,1           ln(1,5) =  0,4055        0,0405
                                                 ──────
                                       PSI =     0,0629   ← KẾT QUẢ (dưới 0,10: ổn định)
```


**Ngưỡng kinh nghiệm:** dưới 0,10 ổn định, 0,10 đến 0,25 thay đổi vừa, **trên 0,25 thay đổi lớn và cần hành động** (đây là con số ở bảng kích hoạt Retrain). Nói trung thực: các ngưỡng này là **quy ước kinh nghiệm** của ngành tín dụng, không có cơ sở kiểm định thống kê và bị phê bình vì không xét cỡ mẫu (Journal of Risk Model Validation; arXiv 2303.01227). Khi trình bày phải nói rõ đây là quy ước.

**Retrain không tự động thăng cấp.** Version mới luôn qua `SHADOW` và cổng chất lượng. Với demo, một nút Retrain **thủ công** là đủ. Lịch tự động và PSI tự kích hoạt là phần có thể cắt (mục 12 đề xuất).

---

## 9. Số liệu có nguồn: 60 giây, 80 km/h, 0,75 lấy từ đâu

Hội đồng sẽ hỏi "con số này ở đâu ra". Đây là kết quả tra cứu ngày 26/11/2026.

### 9.1 Hai số của luật hiện tại (UNI-100, do Bảo làm) không có căn cứ

| Con số | Nguồn đã tìm | Kết luận |
|---|---|---|
| **60 giây** | Ô Answer Q1 của `.vibe/UNI-100/SPECS.md`, người làm UNI-100 chọn làm giá trị demo. `docs/database/10-ai.md` mục 4.3 và srs-10b mục 5.1 **không có số** | Giá trị chọn tay, không có căn cứ thực tế |
| **0.75000** và `MEDIUM` | Không có trong `docs/` hay `.vibe/`. Chỉ là hằng số trong `FraudTravelAlertServiceImpl.java` | **Chưa có căn cứ** |

Luật 60 giây còn **không xét quãng đường**, nên tên "di chuyển bất khả thi" chưa đúng.

### 9.2 Con số có nguồn: tốc độ tàu metro 2A

**Nguồn:** Nguyễn Đức Toàn, Đỗ Đức Tuấn, *Xác định một số chỉ tiêu khai thác đoàn tàu metro trên tuyến đường sắt đô thị Cát Linh – Hà Đông*, Tạp chí Công nghiệp Mỏ số 4 (2024), ISSN 0868-7052. Đã tải PDF và trích văn bản để đối chiếu, tại [vjol.info.vn](https://vjol.info.vn/miningindustryjournal-vn/article/view/102243).

| Số liệu | Giá trị | Vị trí |
|---|---|---|
| Tốc độ thiết kế tối đa | **90 km/h** | Mục 3.3.1 b |
| Tốc độ vận hành tối đa | **80 km/h** | Mục 3.3.1 b |
| Tốc độ kỹ thuật, thương mại, lữ hành (phương án 80 km/h) | 54,314 / 37,380 / 34,100 km/h | Bảng 23 |
| Thời gian chạy toàn tuyến một hướng | 20,32 phút | Bảng 23 |

**Dữ liệu đầu vào của bài lấy từ:** hồ sơ quy cách đoàn tàu Cát Linh – Hà Đông (Công ty TNHH Thiết bị đoàn tàu đường sắt Bắc Kinh, 2016) và bài giảng của tác giả (ĐH Giao thông vận tải, 2019), mục tài liệu tham khảo [2], [5].

**Mức tin cậy:** trung bình đến cao. 80 và 90 km/h là thông số của tàu. Các tốc độ ở Bảng 23 là **kết quả tính lý thuyết** (giả định tàu chạy đều ở tốc độ tối đa), không phải số đo thực tế. Báo chí ([PLO](https://plo.vn/tau-cat-linh-ha-dong-chay-nhanh-hon-xe-buyt-post492991.html), [VnEconomy](https://vneconomy.vn/dung-song-ngu-viet-anh-tren-duong-sat-cat-linh-ha-dong.htm)) cùng ghi 80 km/h tối đa và khoảng 35 km/h khai thác, gần với tốc độ lữ hành 34,1. Một báo cáo giai đoạn chạy thử ghi 65 km/h tối đa ([VietnamFinance](https://vietnamfinance.vn/chinh-thuc-van-hanh-thu-nghiem-tuyen-duong-sat-cat-linh--ha-dong-d25024.html)), chưa kiểm chứng.

### 9.3 Chưa có nguồn chính thức

| Cần | Kết quả tra cứu |
|---|---|
| **Tốc độ vận hành tối đa của xe buýt Hà Nội** | **Không có nguồn chính thức.** Ba báo cáo JICA (tôi tìm theo từ khóa km/h, chưa đọc từng trang) chỉ có tốc độ trung bình toàn mạng đường bộ 26 km/h (HAIDEP, Bảng 8.2.11, dữ liệu 2005) và giả định BRT 15 km/h (khảo sát BRT). Báo chí ghi buýt 14 đến 15 km/h, BRT 20 đến 22 km/h. Đều là **tốc độ trung bình**, không dùng làm ngưỡng |
| **Giới hạn tốc độ đường bộ** (Thông tư 38/2024/TT-BGTVT, Điều 6) | **Đã có**, từ ảnh Điều 6 bạn gửi (`.vibe/UNI-97/image.png`, xem mục 12.8): xe buýt tối đa **60 km/h** (đường đôi, từ hai làn) hoặc **50 km/h** (đường hai chiều, một làn) trong khu đông dân cư; **70 km/h** hoặc **60 km/h** ngoài khu đông dân cư. Đây là tốc độ **khai thác tối đa cho phép**, không phải tốc độ chạy thực tế. QCVN 41:2024/BGTVT chỉ là quy chuẩn biển báo, không quy định tốc độ |
| **Điểm 0,75 và mức `MEDIUM`** | Tài liệu [Microsoft Entra ID Protection](https://learn.microsoft.com/en-us/entra/id-protection/concept-identity-protection-risks) chỉ chia ba mức chữ Low, Medium, High, **không có điểm số cố định**. Không có nguồn nào cho 0,75 |
| **Ngưỡng giây cho quẹt lặp (`DUPLICATE_TAP`)** | Chưa thấy nguồn nào |

### 9.4 Nên nói và không nên nói với hội đồng

| Có thể nói | **Không** được nói |
|---|---|
| "Trần 80 km/h lấy từ tốc độ vận hành tối đa của tàu metro 2A, theo bài báo Tạp chí Công nghiệp Mỏ số 4/2024, mục 3.3.1." | "Xe buýt Hà Nội chạy thực tế X km/h" (chưa có nguồn đo thực tế; chỉ có giới hạn pháp lý tối đa, xem mục 9.3) |
| "Khoảng cách tính bằng đường chim bay nên ngưỡng không báo nhầm vì đo thiếu quãng đường." | "0,75 là điểm đã hiệu chỉnh" (không có nguồn) |
| "Giới hạn pháp lý tối đa của xe buýt lấy từ Điều 6 Thông tư 38/2024/TT-BGTVT, Bảng 1 và Bảng 2 (60/50 trong khu đông dân cư, 70/60 ngoài khu đông dân cư)." | "Xe buýt chạy 60 km/h" (đó là mức **cho phép tối đa**, không phải tốc độ thực tế) |

**Giới hạn phải nói thẳng:** một người có thể quẹt ở A, đổi sang phương tiện khác (taxi, xe máy) rồi quẹt ở B. Trần 80 km/h chỉ nói "đi bằng chính mạng lưới này thì không kịp". Vì vậy cảnh báo chỉ để **nhân viên xem xét**, không tự khóa thẻ.

---

## 10. Hiện trạng repo, phạm vi demo và bảng câu hỏi QA

### 10.1 Đã có và chưa có

| Đã có trong repo | Chưa có (UNI-97 phải xây) |
|---|---|
| Cổng quẹt, ghi `tblTapEvent`, `tblTapAttempt`, `tblRide` | Chấm điểm bằng model (FastAPI `/fraud/score`) |
| Luật 60 giây ghi `tblFraudAlert` (`FraudTravelAlertServiceImpl`) | Feature builder SQL F1 đến F11 |
| `GET /fraud-alerts` (quyền `FRAUD:VIEW`) | Thao tác nhân viên xác nhận hoặc báo nhầm cảnh báo |
| Bảng `tblFraudAlert`, `tblAiModelRegistry` (đã có một dòng cho mô hình gợi ý vé `TICKET_ACCEPT_LOGREG`, UNI-37) | Màn AI Ops, Train, Retrain, Thăng cấp, Rollback, shadow |
| `tblSystemLog` | Bảng `tblFraudAlertRide`, cột người train, người duyệt, loại train hay retrain, version gốc |

### 10.2 Phạm vi gợi ý cho demo

Bạn đã chốt: **dữ liệu mô phỏng, nhưng kiến trúc chuẩn production.**

- **Làm thật:** feature builder một nguồn, Isolation Forest + baseline luật, so sánh bằng Precision, Recall, F1, PR-AUC, registry có `SHADOW` và `ACTIVE`, người duyệt khác người train (QG6), nút Train và Retrain thủ công, duyệt cảnh báo của nhân viên, top-k, bấm hàng loạt `DISMISSED`.
- **Ghi "thiết kế, chưa build":** lịch retrain tự động, PSI tự kích hoạt, gộp hồ sơ theo thẻ, cooldown, ưu tiên theo thiệt hại.

### 10.3 Bảng câu hỏi QA (gộp)

Cột **Đề xuất** là gợi ý của tôi, **không phải quyết định**. Cột **Answer** để bạn điền. Trong quy trình của repo, các câu này sẽ chuyển sang bảng Question của `.vibe/UNI-97/SPECS.md` ở bước 1 (UniBot). Chưa tạo thư mục đó vì chưa có `approve 1`.

| # | Câu hỏi | Lựa chọn | Đề xuất | Answer |
|---|---|---|---|---|
| U1 | Trần tốc độ để gọi là "bất khả thi" | (a) 80 km/h, tốc độ vận hành tối đa tàu 2A. (b) 90 km/h, tốc độ thiết kế. (c) Trần riêng theo phương tiện: metro 80, buýt chờ nguồn | (a) cho cả mạng tới khi có nguồn tốc độ buýt. 80 là mức thận trọng: ít báo nhầm, nhưng có thể bỏ sót ca chỉ bất khả thi với xe buýt (chậm hơn 80) | |
| U2 | Thông tư 38/2024/TT-BGTVT: bạn gửi đường dẫn hoặc nội dung được không | (a) Gửi link hoặc dán điều liên quan. (b) Bỏ qua | (a). Cần để biết giới hạn tốc độ buýt | |
| U3 | Luật 60 giây cũ (UNI-100) xử lý thế nào | (a) Thay bằng luật tốc độ. (b) Giữ làm luật phụ, đổi thành loại `DUPLICATE_TAP` cho quẹt lặp cùng điểm dừng. (c) Giữ nguyên | (b). `DUPLICATE_TAP` đã có sẵn trong CHECK của `tblFraudAlert`. Ngưỡng giây cho quẹt lặp cần hỏi riêng vì chưa có nguồn | |
| U4 | Điểm rủi ro `0.75000` lấy từ đâu | (a) Bỏ điểm cố định, luật chỉ gán mức Low, Medium, High theo bảng có nguồn. (b) Điểm do model tính từ dữ liệu mô phỏng, ghi rõ cách tính. (c) Giữ hằng số nhưng ghi rõ là giá trị demo | (b). Điểm có nguồn từ chính dữ liệu | |
| U5 | Ngưỡng τ và các hệ số c_FN, c_FP, k mỗi ngày, M nhãn để retrain, N ngày shadow (Q3) | Do nghiệp vụ chốt | Chốt trước để màn AI Ops có số thật | |
| U6 | Ánh xạ điểm sang `Severity` (`LOW` đến `CRITICAL`) | (a) Theo mức vượt ngưỡng, ghi rõ các mốc. (b) Mọi cảnh báo luật đều `MEDIUM`. (c) Bảo chốt | (a), mốc cụ thể bạn chốt, tôi không tự đặt | |
| U7 | UNI-100 là của Bảo. UNI-97 có được sửa luật `IMPOSSIBLE_TRAVEL` (`FraudTravelAlertServiceImpl`) không | (a) Có, báo Bảo và cập nhật `.vibe/UNI-100`. (b) Không, UNI-97 tạo luật mới chạy song song. (c) Hỏi Bảo trước | (c) rồi chọn (a) hoặc (b) | |
| U8 | Có tự đối chiếu bài báo khoa học (mục 3.3.1, Bảng 23) trên PDF gốc trước buổi bảo vệ không | (a) Có. (b) Không | (a). Hội đồng có thể hỏi | |
| U9 | `tblTapEvent.StopId` có thể NULL nên không tính được F4. Xử lý thế nào | (a) Bỏ qua lượt quẹt đó khi tính F4. (b) Dùng điểm dừng gần nhất theo `RouteVariantId`. (c) Đặt F4 thiếu, để model xử lý giá trị thiếu | (a), đơn giản và không bịa dữ liệu | |
| U10 | Công thức lý do chia cho MAD, nhưng F2, F5, F6 có MAD = 0 | (a) Chỉ dùng z cho đặc trưng liên tục (F3, F4), đặc trưng đếm so với bách phân vị 99 của thẻ bình thường. (b) Thêm hằng nhỏ vào MAD. (c) Bỏ z, dùng độ quan trọng đặc trưng toàn cục | (a) | |
| U11 | Dữ liệu mô phỏng có cần ca khó (thẻ bình thường giống gian lận, gian lận giống bình thường) không | (a) Có, ghi tỷ lệ ca khó trong model card. (b) Không | (a). Tránh chỉ số đẹp giả tạo | |
| U12 | Cần **đổi schema** (theo quy tắc phải hỏi, ghi nhật ký ở `docs/database/10-ai.md` mục "Nhật ký thay đổi thiết kế"): cột người train, người duyệt, loại train hay retrain, version gốc cho `tblAiModelRegistry`; bảng `tblFraudAlertRide`; nơi lưu điểm shadow | (a) Dựng thêm cột và bảng đã có trong thiết kế (`tblFraudAlertRide`, `tblAiFeatureSnapshot`). (b) Bảng mới. (c) Dùng jsonb `Metrics` của registry và file trong volume AI, **không đổi schema** (Q2 của đề xuất) | (c) cho demo nếu muốn tránh đổi schema. Nhưng QG6 cần ghi được "người train" và "người duyệt": có thể đặt trong `Metrics`, nhưng khó truy vấn | |
| U13 | Tên quyền cho duyệt cảnh báo và quản lý model. `10-ai.md` mục 4.3 ghi `AI:FRAUD_REVIEW`. Repo hiện có `FRAUD:VIEW`. Đề xuất của tôi dùng `FRAUD:REVIEW`, `AI_MODEL:TRAIN`, `AI_MODEL:RETRAIN`, `AI_MODEL:PROMOTE`. **Ba cách đặt tên đang lệch nhau** | (a) Theo `10-ai.md`: `AI:FRAUD_REVIEW`. (b) Theo repo: `FRAUD:REVIEW`. (c) Hỏi Kiên (RBAC) | (c). Thuộc phần RBAC của Kiên (Q10) | |
| U14 | Phạm vi xử lý "quá nhiều cảnh báo" trong demo (mục 7) | (a) Top-k, bấm hàng loạt `DISMISSED`, mẫu ngẫu nhiên. (b) Thêm gộp hồ sơ theo thẻ (cần bảng mới). (c) Chỉ thiết kế | (a) | |
| U15 | Cách kết hợp điểm Isolation Forest và Random Forest (Q7) | (a) Lấy lớn hơn. (b) Trung bình có trọng số. (c) Isolation Forest khi chưa có nhãn, chuyển Random Forest khi đủ nhãn | (c). Lúc đầu chưa có nhãn nhân viên | |
| U16 | Chọn công thức nào dùng cho UNI-97 | Điền ở bảng chọn công thức cuối mục 11 (A1 đến F1) | Đọc mục 11 xong mới chọn. Gợi ý: giữ các dòng DEMO, quyết riêng B5 (thay Random Forest), C3 (SHAP) và F1 (PSI) | |

### 10.4 Bước tiếp theo

1. Bạn đọc từ mục 1 đến 9, hỏi lại chỗ chưa rõ.
2. Bạn điền cột Answer (đặc biệt U1, U2, U4, U7, U12, U13).
3. Khi các câu trả lời đã điền, chạy `UniBot UNI-97 <nội dung>` để vào bước 1 và chuyển bảng này sang `.vibe/UNI-97/SPECS.md`.
4. Chỉ sau `approve 1` mới có kế hoạch và code.

---

## 11. Sổ công thức đầy đủ (đọc hết rồi mới chọn)

Mục này ghi **tất cả** công thức xuất hiện trong đề xuất và trong tài liệu này. Mỗi công thức theo cùng một khuôn:

1. **Dùng để** làm gì.
2. **Công thức**, viết như toán (phân số có gạch ngang, đọc từ trên xuống).
3. **Trong đó**: giải thích từng đại lượng.
4. **Ví dụ**: thay số và tính từng bước.
5. **Nguồn**, và **trạng thái** trong đề xuất:
   - **DEMO**: đề xuất dùng trong demo.
   - **THAY THẾ**: phương án thay cho công thức khác, chưa chốt.
   - **NÂNG CAO**: chỉ để mô tả, ngoài phạm vi demo.

Cách đọc phân số: số ở **trên** gạch là tử số, số ở **dưới** gạch là mẫu số. Ví dụ phân số có tử là TP, mẫu là TP + FP nghĩa là TP chia cho (TP + FP).

Bạn đọc xong toàn bộ rồi chọn ở bảng cuối mục (câu **U16**). Ví dụ ghi "giả định" là số minh họa của tài liệu đề xuất hoặc do tôi lập để dễ hiểu, không phải kết quả chạy.

### Nhóm A. Quãng đường và tốc độ

**A1. Khoảng cách Haversine** — trạng thái **DEMO (đặc trưng F4)**

Dùng để: đổi tọa độ của hai điểm dừng thành khoảng cách theo đường chim bay trên mặt cầu Trái Đất.

**Công thức**

```
           Δφ                               Δλ
a = sin²( ──── ) + cos φ₁ · cos φ₂ · sin²( ──── )
           2                                2

d = 2 · R · atan2( √a , √(1 − a) )
```

**Trong đó**

- `φ₁, φ₂`: vĩ độ của điểm A và điểm B, **đã đổi sang radian** (radian = độ × π ÷ 180). Lấy từ `tblStop.Latitude`
- `λ₁, λ₂`: kinh độ của điểm A và điểm B, đã đổi sang radian. Lấy từ `tblStop.Longitude`
- `Δφ`: hiệu vĩ độ = φ₂ − φ₁
- `Δλ`: hiệu kinh độ = λ₂ − λ₁
- `sin², cos`: hàm lượng giác sin và cos. sin² nghĩa là bình phương của sin
- `a`: số trung gian nằm giữa 0 và 1, đo "độ lệch" giữa hai điểm
- `R`: bán kính Trái Đất = 6.371.000 mét
- `atan2(y, x)`: hàm cho góc của điểm (x, y), dùng để đổi a thành góc ở tâm Trái Đất
- `d`: khoảng cách cần tìm, đơn vị mét

**Ví dụ**

```
Δφ = 21,0362 − 21,0285 = 0,0077°   →  1,3439 × 10⁻⁴ rad

Δλ = 105,7906 − 105,8542 = −0,0636°  →  −1,1100 × 10⁻³ rad

a = 4,515 × 10⁻⁹ + 0,8712 × 3,080 × 10⁻⁷ ≈ 2,729 × 10⁻⁷

c = 2 · atan2(√a, √(1 − a)) ≈ 1,0448 × 10⁻³ rad

d = R · c = 6.371.000 × 1,0448 × 10⁻³ ≈ 6.656 m
```

Nguồn: `de-xuat-ai-unipass-guard.md` mục 4.1. Các bước chi tiết hơn ở mục 5, bước 3a.


**A2. Xấp xỉ phẳng (chỉ để kiểm tra chéo A1)** — trạng thái **DEMO (kiểm tra)**

Dùng để: tính nhanh khoảng cách bằng hình học phẳng để đối chiếu với kết quả Haversine.

**Công thức**

```
d_BN = Δφ(độ) · 111.195

d_ĐT = Δλ(độ) · 111.195 · cos φ

d = √( d_BN² + d_ĐT² )
```

**Trong đó**

- `d_BN`: khoảng cách theo hướng Bắc–Nam, mét
- `d_ĐT`: khoảng cách theo hướng Đông–Tây, mét
- `111.195`: số mét ứng với một độ vĩ tuyến
- `cos φ`: cos của vĩ độ. Càng xa xích đạo, một độ kinh độ càng ngắn nên phải nhân cos φ
- `d`: cạnh huyền của tam giác vuông có hai cạnh d_BN và d_ĐT

**Ví dụ**

```
d_BN = 0,0077 · 111.195 = 856 m

d_ĐT = 0,0636 · 111.195 · cos 21,03° = 6.601 m

d = √( 856² + 6.601² ) = 6.656 m   (khớp A1)
```

Nguồn: `de-xuat-ai-unipass-guard.md` mục 4.1.


**A3. Tốc độ suy ra và thời gian tối thiểu** — trạng thái **DEMO (đặc trưng F4)**

Dùng để: biết một người phải đi nhanh bao nhiêu km/h để quẹt kịp ở hai nơi, và tối thiểu cần bao nhiêu giây.

**Công thức**

```
           d
v (m/s) = ────
           Δt

v (km/h) = v · 3,6

            d
Δt_min = ───────
          v_max
```

**Trong đó**

- `v (m/s)`: tốc độ suy ra, mét trên giây
- `v (km/h)`: tốc độ suy ra, kilômét trên giờ. Nhân 3,6 để đổi từ m/s
- `d`: khoảng cách giữa hai điểm dừng (kết quả A1), mét
- `Δt`: số giây giữa hai lần quẹt, tính từ `tblTapEvent.TappedAt`
- `v_max`: trần tốc độ của mạng, đổi ra m/s bằng cách chia km/h cho 3,6. Ví dụ 80 km/h = 22,22 m/s (câu U1 chưa chốt)
- `Δt_min`: thời gian ngắn nhất để đi kịp quãng d ở tốc độ v_max

**Ví dụ**

```
     6.656 m
v = ───────── = 27,73 m/s
      240 s

v (km/h) = 27,73 · 3,6 = 99,8 km/h   (lớn hơn 80, bất khả thi)

           6.656 m
Δt_min = ─────────── = 299,5 giây   (Nam chỉ mất 240 giây)
          22,22 m/s
```

Nguồn: suy ra từ A1. Trần 80 km/h: mục 9.


**A4. Luật 60 giây tương đương khoảng cách nào** — trạng thái **GIẢI THÍCH**

Dùng để: hiểu luật cũ "dưới 60 giây" thực chất đang kiểm tra khoảng cách nào.

**Công thức**

```
d_tương_đương = v_max · Δt
```

**Trong đó**

- `d_tương_đương`: khoảng cách mà luật 60 giây ngầm hiểu
- `v_max`: 22,22 m/s (80 km/h)
- `Δt`: 60 giây

**Ví dụ**

```
d_tương_đương = 22,22 · 60 = 1.333 m
```

Nguồn: suy ra từ A3. Luật chỉ đúng cho cặp điểm dừng cách nhau khoảng 1,3 km.



### Nhóm B. Chấm điểm

**B1. Hằng số chuẩn hóa của Isolation Forest** — trạng thái **DEMO**

Dùng để: tính số câu hỏi trung bình cần để cô lập một điểm điển hình, làm mốc chuẩn hóa điểm B2.

**Công thức**

```
                       2 · (n − 1)
c(n) = 2 · H(n − 1) − ─────────────
                            n

H(i) ≈ ln(i) + 0,5772156649
```

**Trong đó**

- `n`: số mẫu mỗi cây (ψ = 256)
- `H(i)`: số điều hòa, xấp xỉ ln(i) cộng hằng số Euler
- `ln`: logarit tự nhiên
- `0,5772156649`: hằng số Euler–Mascheroni
- `c(n)`: độ dài đường đi trung bình để cô lập một điểm điển hình trong n mẫu

**Ví dụ**

```
H(255) ≈ ln 255 + 0,5772 = 5,5413 + 0,5772 = 6,1185

                       2 · 255
c(256) = 2 · 6,1185 − ───────── = 12,2370 − 1,9922 = 10,2448
                         256
```

Nguồn: Liu, Ting, Zhou, IEEE ICDM 2008.


**B2. Điểm bất thường Isolation Forest** — trạng thái **DEMO**

Dùng để: đổi độ dài đường đi thành điểm từ 0 đến 1. Càng gần 1 càng lạ.

**Công thức**

```
                   E[h(x)]
s(x, n) = 2 ^ ( − ───────── )
                     c(n)
```

**Trong đó**

- `x`: hàng đặc trưng của một thẻ
- `n`: số mẫu mỗi cây (256)
- `h(x)`: số lần chia để cô lập thẻ x trong **một** cây
- `E[h(x)]`: trung bình của h(x) trên cả 100 cây
- `c(n)`: hằng số ở B1
- `s`: điểm, từ 0 đến 1. E[h] nhỏ thì s lớn (lạ). E[h] bằng c(n) thì s = 0,5 (ranh giới)

**Ví dụ**

```
                              3,0
E[h] = 3,0  :  s = 2 ^ ( − ───────── ) = 2 ^ (−0,2928) = 0,816   (nghi ngờ cao)
                            10,2448

                               10,2448
E[h] = 10,2448 :  s = 2 ^ ( − ───────── ) = 2 ^ (−1) = 0,500   (ranh giới)
                               10,2448

                              14,0
E[h] = 14,0 :  s = 2 ^ ( − ───────── ) = 2 ^ (−1,3665) = 0,388   (bình thường)
                            10,2448
```

Nguồn: Liu, Ting, Zhou (2008). Ví dụ giả định của đề xuất mục 3.3. Có số đo thật của ba hành khách ở mục 5, bước 4.


**B3. Điểm Random Forest** — trạng thái **DEMO**

Dùng để: gộp ý kiến của nhiều cây quyết định thành một xác suất gian lận.

**Công thức**

```
      p₁ + p₂ + … + p_T
p̂ = ───────────────────
              T
```

**Trong đó**

- `p̂`: điểm cuối của Random Forest, từ 0 đến 1
- `p_t`: xác suất gian lận mà cây thứ t đưa ra cho thẻ này
- `T`: số cây (100)

**Ví dụ**

```
4 cây cho:  1,0 ;  1,0 ;  0,5 ;  0,0

      1,0 + 1,0 + 0,5 + 0,0     2,5
p̂ = ─────────────────────── = ───── = 0,625
                4                4
```

Nguồn: Breiman, Machine Learning, 2001. Ví dụ giả định. Số đo thật ở mục 5, bước 5.


**B4. Trọng số lớp khi dữ liệu lệch** — trạng thái **DEMO**

Dùng để: làm mẫu gian lận (rất ít) "nặng" hơn khi học, để model không học theo kiểu "cứ đoán bình thường là đúng gần hết".

**Công thức**

```
          n
w_c = ─────────
       k · n_c
```

**Trong đó**

- `w_c`: trọng số của lớp c (bình thường hoặc gian lận)
- `n`: tổng số mẫu học
- `k`: số lớp = 2
- `n_c`: số mẫu của lớp c

**Ví dụ**

```
10.000 thẻ, 50 gian lận, 9.950 bình thường

              10.000
w_gian_lận = ──────── = 100
              2 · 50

                   10.000
w_bình_thường = ─────────── ≈ 0,5025
                 2 · 9.950

                    100
Gian lận nặng gấp ──────── ≈ 199 lần
                   0,5025
```

Nguồn: `scikit-learn`, `class_weight="balanced"`. Ví dụ giả định của đề xuất mục 3.4. Số đo thật (2.163 thẻ, 63 gian lận) ở mục 5, bước 5.


**B5. Tăng cường độ dốc (Histogram Gradient Boosting)** — trạng thái **THAY THẾ (cho Random Forest, chưa chốt Q7)**

Dùng để: xây cây lần lượt, mỗi cây sửa lỗi của tổng các cây trước.

**Công thức**

```
F_m(x) = F_(m−1)(x) + η · h_m(x)
```

**Trong đó**

- `F_m(x)`: điểm của model sau m cây
- `F_(m−1)(x)`: điểm sau m − 1 cây (cây trước)
- `η`: tốc độ học, số nhỏ để mỗi cây chỉ sửa một phần
- `h_m(x)`: cây thứ m, khớp với gradient âm của hàm mất mát log-loss
- `sigmoid(F_M)`: cách đổi điểm cuối thành xác suất từ 0 đến 1

**Ví dụ**

```
F₀ = 0, η = 0,1, ba cây cho h₁ = 2 ; h₂ = 1,5 ; h₃ = 1

F₃ = 0 + 0,1 · 2 + 0,1 · 1,5 + 0,1 · 1 = 0,45
```

Nguồn: Ke và cộng sự, NeurIPS 2017 (LightGBM). Trong `scikit-learn` là `HistGradientBoostingClassifier`. Ví dụ giả định.



### Nhóm C. Giải thích cảnh báo

**C1. Độ lệch chuẩn hóa vững (robust z-score)** — trạng thái **DEMO (lý do cảnh báo)**

Dùng để: xem đặc trưng nào của thẻ lệch xa nhất so với các thẻ bình thường.

**Công thức**

```
     0,6745 · (x − median)
z = ───────────────────────
              MAD

MAD = median( | x − median | )
```

**Trong đó**

- `x`: giá trị đặc trưng của thẻ đang xét
- `median`: trung vị (giá trị ở giữa khi sắp xếp) của đặc trưng đó trên các thẻ bình thường
- `MAD`: độ lệch tuyệt đối trung vị: trung vị của các khoảng cách |x − median| trên thẻ bình thường
- `0,6745`: hệ số để MAD tương đương độ lệch chuẩn khi dữ liệu gần phân phối chuẩn
- `z`: độ lệch. |z| lớn hơn khoảng 3,5 là lệch đáng kể. Không tính được khi MAD = 0 (câu U10)

**Ví dụ**

```
median = 1, MAD = 0,5, x = 5

     0,6745 · (5 − 1)     2,698
z = ────────────────── = ─────── = 5,40   (lớn hơn 3,5, lệch đáng kể)
           0,5             0,5
```

Nguồn: Iglewicz và Hoaglin, *How to Detect and Handle Outliers*, 1993. Ví dụ giả định của đề xuất mục 3.7. Số đo thật của Nam ở mục 5, bước 7.


**C2. Độ quan trọng đặc trưng toàn cục (permutation importance)** — trạng thái **DEMO (mức toàn cục)**

Dùng để: biết đặc trưng nào quan trọng nhất với cả model: xáo trộn nó rồi xem chất lượng tụt bao nhiêu.

**Công thức**

```
Importance_j = Điểm_gốc − Điểm_sau_khi_xáo_trộn_cột_j
```

**Trong đó**

- `Điểm_gốc`: điểm chất lượng của model trên tập test (ví dụ F2)
- `Điểm_sau_khi_xáo_trộn_cột_j`: điểm sau khi xáo trộn ngẫu nhiên các giá trị của đặc trưng j (phá liên hệ của nó với nhãn)
- `Importance_j`: độ quan trọng của đặc trưng j. Tụt càng nhiều thì càng quan trọng

**Ví dụ**

```
Điểm_gốc F2 = 0,94

Xáo F4:  F2 còn 0,70  →  Importance_F4 = 0,94 − 0,70 = 0,24

Xáo F2 (số thiết bị):  F2 còn 0,93  →  Importance = 0,94 − 0,93 = 0,01
```

Nguồn: hàm `sklearn.inspection.permutation_importance`, mục 3.7 của đề xuất. Công thức "hiệu hai điểm" là định nghĩa chuẩn của phương pháp, tôi viết lại cho dễ đọc, không trích nguyên văn. Ví dụ giả định, chỉ để minh họa.


**C3. Giá trị Shapley (SHAP)** — trạng thái **NÂNG CAO (cần duyệt thư viện `shap`, Q8)**

Dùng để: chia phần đóng góp của từng đặc trưng vào kết quả theo lý thuyết trò chơi. Tổng các phần đóng góp cộng giá trị nền đúng bằng đầu ra của model.

**Công thức**

```
         |S|! · (|F| − |S| − 1)!
φᵢ = Σ  ───────────────────────── · [ f(S ∪ {i}) − f(S) ]
                   |F|!

(cộng qua mọi tập con S của F không chứa i)
```

**Trong đó**

- `φᵢ`: phần đóng góp của đặc trưng i vào kết quả
- `F`: tập tất cả các đặc trưng
- `S`: một tập con của F **không** chứa i
- `|S|, |F|`: số phần tử của S và của F
- `n!`: giai thừa: n × (n−1) × … × 1
- `f(S)`: đầu ra model khi chỉ biết các đặc trưng trong S
- `f(S ∪ {i}) − f(S)`: mức tăng của đầu ra khi thêm đặc trưng i vào S

**Ví dụ**

```
Hai đặc trưng A, B (|F| = 2). Đầu ra giả định: f(∅) = 0,10 ; f({A}) = 0,50 ; f({B}) = 0,20 ; f({A,B}) = 0,70

                           |S|! · (2 − |S| − 1)!     1
Trọng số mỗi trường hợp = ─────────────────────── = ─── (cả S rỗng lẫn S có một đặc trưng)
                                     2!              2

       1                     1
φ_A = ─── · (0,50 − 0,10) + ─── · (0,70 − 0,20) = 0,20 + 0,25 = 0,45
       2                     2

       1                     1
φ_B = ─── · (0,20 − 0,10) + ─── · (0,70 − 0,50) = 0,05 + 0,10 = 0,15
       2                     2

Kiểm tra: φ_A + φ_B = 0,60 = f({A,B}) − f(∅) = 0,70 − 0,10   ✓
```

Nguồn: Lundberg và Lee, NeurIPS 2017. Ví dụ tay giả định.



### Nhóm D. Đo chất lượng

Số liệu dùng chung cho nhóm D (giả định, của đề xuất mục 3.5): 10.000 thẻ, 50 gian lận thật. Model gắn cờ 60 thẻ, đúng 40. Tức **TP = 40** (bắt đúng), **FP = 20** (báo nhầm), **FN = 10** (bỏ sót), **TN = 9.930** (đúng là bình thường).

**D1. Accuracy** — trạng thái **CHỈ ĐỂ SO SÁNH, không dùng làm chỉ số chính**

Dùng để: tỷ lệ dự đoán đúng trên tổng số. Nên dùng để thấy vì sao nó đánh lừa khi gian lận hiếm.

**Công thức**

```
                 TP + TN
Accuracy = ───────────────────
            TP + TN + FP + FN
```

**Trong đó**

- `TP, TN`: dự đoán đúng (gian lận bắt được, bình thường được bỏ qua)
- `FP, FN`: dự đoán sai (báo nhầm, bỏ sót)

**Ví dụ**

```
            40 + 9.930
Accuracy = ──────────── = 99,70%
              10.000

                                     9.950
"Luôn nói bình thường":  Accuracy = ──────── = 99,50%   nhưng Recall = 0
                                     10.000
```

Nguồn: `de-xuat-ai-unipass-guard.md` mục 3.5. Bộ dữ liệu ULB: 0,172% gian lận, "luôn bình thường" đạt 99,83%.


**D2. Precision và Recall** — trạng thái **DEMO**

Dùng để: đo hai mặt: báo có chuẩn không (Precision), bắt có đủ không (Recall).

**Công thức**

```
                TP
Precision = ─────────
             TP + FP

             TP
Recall = ─────────
          TP + FN
```

**Trong đó**

- `TP`: gian lận thật và model báo đúng
- `FP`: bình thường nhưng model báo nhầm
- `FN`: gian lận thật nhưng model bỏ sót
- `Precision`: trong các cảnh báo đã bật, bao nhiêu phần là thật. Cao thì nhân viên ít xem oan
- `Recall`: trong các gian lận có thật, bắt được bao nhiêu phần. Cao thì ít bỏ sót

**Ví dụ**

```
                40       40
Precision = ───────── = ──── = 0,667
             40 + 20     60

             40       40
Recall = ───────── = ──── = 0,800
          40 + 10     50
```

Nguồn: chuẩn. Số đo thật ở mục 6.2.


**D3. F1 và Fβ (gồm F2)** — trạng thái **DEMO**

Dùng để: gộp Precision và Recall thành một con số. F2 coi Recall quan trọng gấp đôi.

**Công thức**

```
      2 · P · R
F1 = ───────────
        P + R

      (1 + β²) · P · R
Fβ = ──────────────────
         β² · P + R

                  5 · P · R
F2 (β = 2): F2 = ───────────
                  4 · P + R
```

**Trong đó**

- `P, R`: Precision và Recall (D2)
- `β`: hệ số ưu tiên Recall. β = 1 là F1 (ngang nhau). β = 2 là F2 (Recall nặng gấp đôi)
- `F1, F2`: điểm cân bằng, từ 0 đến 1

**Ví dụ**

```
      2 · 0,667 · 0,8     1,0667
F1 = ───────────────── = ──────── = 0,727
        0,667 + 0,8       1,4667

      5 · 0,667 · 0,8     2,667
F2 = ───────────────── = ─────── = 0,769
      4 · 0,667 + 0,8     3,467
```

Nguồn: chuẩn. Số đo thật ở mục 6.1.


**D4. Vì sao đường ROC dễ gây hiểu lầm** — trạng thái **GIẢI THÍCH (lý do chọn PR-AUC)**

Dùng để: cho thấy FPR luôn nhỏ khi có quá nhiều thẻ bình thường, dù cảnh báo vẫn nhầm nhiều.

**Công thức**

```
          FP
FPR = ─────────
       FP + TN
```

**Trong đó**

- `FPR`: tỷ lệ thẻ bình thường bị báo nhầm. Trục ngang của đường ROC
- `FP`: báo nhầm
- `TN`: bình thường được bỏ qua đúng

**Ví dụ**

```
           20
FPR = ──────────── = 0,0020   (chỉ 0,2%, trông rất tốt)
       20 + 9.930

                   40
Nhưng Precision = ──── = 0,667: cứ 3 cảnh báo thì 1 là báo nhầm
                   60
```

Nguồn: Saito và Rehmsmeier, PLOS ONE, 2015.


**D5. Điểm trung bình Average Precision (PR-AUC)** — trạng thái **DEMO**

Dùng để: một con số tóm tắt cả đường Precision–Recall, phù hợp dữ liệu lệch.

**Công thức**

```
AP = Σ (Rₙ − Rₙ₋₁) · Pₙ
```

**Trong đó**

- `n`: thứ tự ca gian lận thật trong danh sách xếp theo điểm giảm dần
- `Rₙ`: Recall tại ca thứ n
- `Rₙ₋₁`: Recall ngay trước đó
- `Pₙ`: Precision tại ca thứ n

**Ví dụ**

```
Cảnh báo xếp giảm dần có nhãn thật: 1, 1, 0, 1 (tổng 3 ca thật)

AP = (1/3 − 0) · 1,000 + (2/3 − 1/3) · 1,000 + (3/3 − 2/3) · 0,750

AP = 0,333 + 0,333 + 0,250 = 0,917
```

Nguồn: `sklearn.metrics.average_precision_score`; Saito và Rehmsmeier (2015). Bảng từng bước ở mục 6.1.


**D6. Precision@k** — trạng thái **DEMO**

Dùng để: đo độ chính xác trên đúng k ca mà nhân viên xem được mỗi ngày.

**Công thức**

```
       số ca gian lận thật trong k ca điểm cao nhất
P@k = ──────────────────────────────────────────────
                            k
```

**Trong đó**

- `k`: số ca nhân viên xem được mỗi ngày (chờ nghiệp vụ chốt, Q3)

**Ví dụ**

```
k = 3, trong 3 ca đầu có 2 ca thật

       2
P@3 = ─── = 0,667
       3
```

Nguồn: Dal Pozzolo và cộng sự, IEEE TNNLS, 2017.



### Nhóm E. Chọn ngưỡng và cổng thăng cấp

**E1. Chi phí theo ngưỡng** — trạng thái **DEMO**

Dùng để: chọn ngưỡng τ làm tổng chi phí nhỏ nhất.

**Công thức**

```
Cost(τ) = c_FN · FN(τ) + c_FP · FP(τ)
```

**Trong đó**

- `τ`: ngưỡng điểm. Điểm lớn hơn hoặc bằng τ thì sinh cảnh báo
- `FN(τ), FP(τ)`: số ca bỏ sót và số ca báo nhầm tại ngưỡng τ
- `c_FN`: thiệt hại khi bỏ sót một vụ (chờ nghiệp vụ chốt, Q3)
- `c_FP`: công nhân viên xem một ca báo nhầm (chờ nghiệp vụ chốt, Q3)

**Ví dụ**

```
c_FN = 5, c_FP = 1 (giả định)

τ = 0,9 :  Cost = 5 · 25 + 1 · 3  = 128

τ = 0,7 :  Cost = 5 · 10 + 1 · 20 = 70    ← nhỏ nhất, chọn τ = 0,7

τ = 0,5 :  Cost = 5 · 4  + 1 · 90 = 110
```

Nguồn: `de-xuat-ai-unipass-guard.md` mục 3.6. Số đo thật ở mục 6.4.


**E2. Điều kiện cổng chất lượng QG1 đến QG6** — trạng thái **DEMO**

Dùng để: quy định khi nào một version model mới được phép lên `ACTIVE` (mục 7.2 của đề xuất).

**Công thức** (viết dạng bất đẳng thức)

```
QG1   F2(mới)  ≥  F2(ACTIVE hiện tại)

QG2   Recall(mới)  ≥  R_min

QG3   P@k(mới)  ≥  P_min

               tỷ lệ cảnh báo lớn nhất giữa các nhóm CoverageType
QG4   ───────────────────────────────────────────────────────────  ≤  ρ
               tỷ lệ cảnh báo nhỏ nhất giữa các nhóm CoverageType

QG5   số ngày chạy shadow  ≥  N     và không lỗi

QG6   người duyệt  ≠  người bấm Train hoặc Retrain
```

**Trong đó**

- `mới`, `ACTIVE hiện tại`: version đang xét và version đang chạy.
- `R_min`, `P_min`: ngưỡng tối thiểu của Recall và P@k (chờ nghiệp vụ chốt, Q3).
- `ρ`: hệ số chênh lệch cho phép giữa các nhóm (chờ nghiệp vụ chốt, Q3).
- `N`: số ngày shadow tối thiểu (chờ nghiệp vụ chốt, Q3).
- `CoverageType`: loại thanh toán của chuyến (`STORED_VALUE`, `TIME_PASS`, `SINGLE_TICKET`, `FREE_ENTITLEMENT`, `UNPAID`), cột của `tblRide`.

**Ví dụ** (giả định): version ACTIVE có F2 = 0,85. Version mới có F2 = 0,88, Recall = 0,90 (R_min = 0,80), P@k = 0,70 (P_min = 0,60), shadow 7 ngày (N = 5), người duyệt khác người train. Tất cả QG1 đến QG6 đạt, nên được phép Thăng cấp.

Nguồn: mục 7.2 của đề xuất. Cách viết QG4 thành tỷ số là tôi diễn đạt lại câu chữ "không chênh quá hệ số cho phép", chưa phải công thức có nguồn.



### Nhóm F. Theo dõi dữ liệu trôi

**F1. Chỉ số ổn định quần thể (PSI)** — trạng thái **DEMO (nếu giữ Retrain tự động) hoặc NÂNG CAO (nếu chỉ Retrain thủ công)**

Dùng để: đo dữ liệu hiện tại đã lệch bao nhiêu so với lúc train, tính riêng cho từng đặc trưng. Dùng để quyết định có nên Retrain.

**Công thức**

```
                         aᵢ
PSI = Σ (aᵢ − eᵢ) · ln( ──── )
                         eᵢ
```

**Trong đó**

- `B`: số khoảng chia giá trị của đặc trưng
- `i`: thứ tự khoảng, từ 1 đến B
- `eᵢ`: tỷ lệ mẫu rơi vào khoảng i **lúc train**
- `aᵢ`: tỷ lệ mẫu rơi vào khoảng i **hiện tại**
- `ln`: logarit tự nhiên
- `PSI`: chỉ số ổn định. Dưới 0,10 ổn định; 0,10 đến 0,25 thay đổi vừa; trên 0,25 thay đổi lớn

**Ví dụ**

```
e = (0,5 ; 0,3 ; 0,2)      a = (0,4 ; 0,3 ; 0,3)

                              0,4
Khoảng 1:  (0,4 − 0,5) · ln( ───── ) = (−0,1) · (−0,2231) = 0,0223
                              0,5

                              0,3
Khoảng 2:  (0,3 − 0,3) · ln( ───── ) = 0 · 0 = 0
                              0,3

                              0,3
Khoảng 3:  (0,3 − 0,2) · ln( ───── ) = 0,1 · 0,4055 = 0,0405
                              0,2

PSI = 0,0223 + 0 + 0,0405 = 0,0629   (dưới 0,10, ổn định)
```

Nguồn: Gama và cộng sự, ACM Computing Surveys, 2014. Các ngưỡng 0,10 và 0,25 là **quy ước kinh nghiệm** của ngành tín dụng, không có cơ sở kiểm định thống kê (Journal of Risk Model Validation; arXiv 2303.01227).

### Bảng chọn công thức (câu U16)

| Mã | Công thức | Trạng thái đề xuất | Chọn (Answer) |
|---|---|---|---|
| A1 | Haversine | DEMO | |
| A2 | Xấp xỉ phẳng (kiểm tra) | DEMO (kiểm tra) | |
| A3 | Tốc độ suy ra, thời gian tối thiểu | DEMO | |
| A4 | Quy đổi luật 60 giây | Giải thích | |
| B1, B2 | Isolation Forest | DEMO | |
| B3 | Random Forest | DEMO | |
| B4 | Trọng số lớp | DEMO | |
| B5 | Tăng cường độ dốc | THAY THẾ | |
| C1 | Robust z-score | DEMO | |
| C2 | Permutation importance | DEMO | |
| C3 | SHAP | NÂNG CAO | |
| D1 | Accuracy | Chỉ so sánh | |
| D2, D3 | Precision, Recall, F1, F2 | DEMO | |
| D4 | FPR (giải thích ROC) | Giải thích | |
| D5 | Average Precision (PR-AUC) | DEMO | |
| D6 | Precision@k | DEMO | |
| E1 | Chi phí theo ngưỡng | DEMO | |
| E2 | Cổng chất lượng QG1 đến QG6 | DEMO | |
| F1 | PSI | DEMO hoặc NÂNG CAO | |

---

## 12. Phản biện đề xuất ngoài (bản dán ngày 30/11/2026)

Bạn dán một đề xuất chốt AI Guard do một nguồn khác viết. Mục này đọc từng ý, đối chiếu với **repo, cơ sở dữ liệu và các lần tính ở trên**, rồi kết luận: đồng ý, đồng ý một phần, không đồng ý, hoặc chưa kiểm chứng được. Đây là phản biện của tôi, **không phải quyết định**. Quyết định nằm ở các câu Q trong `SPECS.md` (cột Answer).

Một lưu ý chung: bản đề xuất ngoài có một số câu dẫn nguồn kiểu "Vanban Chinh Phu", "Springer Link", "byteboon.com" gắn vào các ý rất chung, và có câu "mình đã kiểm tra văn bản chính thức". Tôi **không kiểm chứng được** các dẫn nguồn đó, nên ở dưới tôi chỉ tin những gì đối chiếu được với file trong repo hoặc tính lại được.

### 12.1 Tóm tắt một bảng

| # | Ý của đề xuất ngoài | Kết luận | Lý do ngắn |
|---|---|---|---|
| 1 | Nguyên tắc: AI phát hiện, nhân viên xác minh, hệ thống không tự kết luận | **Đồng ý** | Khớp srs-10b §1.5, UP-AI-04 |
| 2 | Phân biệt phát hiện bất thường và phát hiện gian lận | **Đồng ý** | Đúng, và nên nói với hội đồng |
| 3 | Isolation Forest không trả xác suất, dùng xếp hạng phân vị, đừng nói "99,8% gian lận" | **Đồng ý** | Đúng. Tôi bổ sung hai hạn chế ở 12.2 |
| 4 | Bỏ τ = 0,7, chuyển τ = 0,99 | **Đồng ý một phần** | Đúng khi điểm là phân vị. Nhưng 0,99 gây quá tải ở quy mô 10.000 thẻ (12.3) |
| 5 | Bảng mức NORMAL, LOW, MEDIUM, HIGH, CRITICAL | **Đồng ý một phần** | Mâu thuẫn với ngưỡng 0,99 và với ràng buộc cơ sở dữ liệu (12.4) |
| 6 | Bộ tham số k = 20, R_min = 0,80, P_min = 0,60... | **Đồng ý một phần** | Recall@20 không thể đạt 0,80 trong chính dữ liệu demo (12.5) |
| 7 | Dữ liệu mô phỏng 3.090 thẻ, có ca khó | **Đồng ý một phần, rồi đồng ý hẳn (Q46 a)** | Với 3.090 thẻ, chia 70/15/15 làm tập test chỉ khoảng 13 ca gian lận (12.6). Đã tăng lên 7.000 thẻ (6.800 + 200) để mỗi tập validation và test có khoảng 30 ca |
| 8 | **(Thay bởi Q44 a)** Q4: giữ 60 giây làm luật `DUPLICATE_TAP`, giới hạn cùng thẻ, cùng cổng, cùng thao tác | **Đồng ý một phần** | Quẹt lặp vào lúc đang có chuyến mở đã bị từ chối ở cổng, nên không nằm trong cặp `ALLOW` (12.7) |
| 9 | Q5: tách tốc độ buýt và metro, bỏ trần 80 chung | **Đồng ý, số liệu đã đối chiếu được** | Số 60/50/70/60 đúng với ảnh Điều 6 bạn gửi. Tôi đã sửa nhận định sai trước đó (12.8) |
| 10 | Tính "thời gian tối thiểu hợp lý theo lịch trình" | **Hay về nguyên tắc, thiếu dữ liệu** | P0 không có bảng lịch trình (12.8) |
| 11 | Đề xuất sự kiện `IMPOSSIBLE_TRANSFER` | **Phải hỏi trước** | Không có trong CHECK của `tblFraudAlert`, thêm là đổi schema (12.4) |
| 12 | Q13: Isolation Forest trước, Random Forest sau, không trộn điểm | **Đồng ý** | Trùng gợi ý (c) của tôi |
| 13 | Random Forest học từ nhãn nhân viên, cần 30 gian lận và 100 bình thường | **Đồng ý một phần** | Thiếu vấn đề lệch chọn mẫu (12.9) |
| 14 | Q14 Retrain thủ công, Shadow, Rollback | **Đồng ý** | Trùng gợi ý của tôi |
| 15 | Q16 chấm theo lô và bấm nút | **Đồng ý** | Trùng gợi ý của tôi |
| 16 | Q17 chỉ dùng numpy, scikit-learn, joblib, không SHAP | **Đồng ý** | Khớp `api/pyproject.toml`. Chú ý tham chiếu tài liệu bản 1.9.1 trong khi repo ghim 1.6.0 (12.10) |
| 17 | Q19 ma trận 4 vai trò AI Reviewer, Trainer, Approver, System Admin | **Đồng ý một phần** | Các vai trò này **chưa có** trong RBAC (12.10) |
| 18 | Danh sách 9 đặc trưng, lưu cả giao dịch bị từ chối | **Đồng ý một phần** | Giao dịch bị từ chối **đã được lưu** (`tblTapAttempt`). Vài đặc trưng thiếu dữ liệu nguồn (12.10) |
| 19 | Model card với trạng thái ACTIVE, SHADOW, ARCHIVED | **Sai một chỗ** | Cơ sở dữ liệu dùng `RETIRED`, không có `ARCHIVED` (12.4) |
| 20 | Đoạn trả lời hội đồng | **Dùng được, sửa hai câu** | Câu "giảm công việc, cải thiện khả năng phát hiện" là mục tiêu, chưa phải kết quả (12.11) |

### 12.2 Điểm 3: xếp hạng phân vị, và hai hạn chế đề xuất ngoài không nhắc

Đề xuất ngoài đúng ở ba ý: (1) điểm thô của Isolation Forest không phải xác suất (trong `scikit-learn`, `decision_function` càng thấp càng bất thường), (2) có thể đổi sang xếp hạng phân vị trong nhóm tham chiếu, (3) không được nói "99,8% xác suất gian lận". Cách này cũng nằm trong số các phương án tôi đã trình bày ở Q7.

Hai hạn chế cần nói thật:

**Hạn chế 1: luôn có một tỷ lệ cố định bị gắn cờ, dù không có gian lận.** Phân vị 0,99 nghĩa là 1% thẻ **của nhóm tham chiếu** nằm trên ngưỡng *theo định nghĩa*. Nếu hôm nay không có gian lận nào, hệ thống vẫn báo khoảng 1% thẻ bình thường. Khi nói với hội đồng, đây là "ưu tiên xem xét", không phải "phát hiện gian lận".

**Hạn chế 2: ý nghĩa của điểm đổi khi đổi model.** Giai đoạn 1 (Isolation Forest) điểm là phân vị. Giai đoạn 3 (Random Forest) điểm là xác suất dự đoán của cây, chưa hiệu chỉnh. Hai thứ này **không so sánh trực tiếp được**, nên một ngưỡng τ chung cho cả hai giai đoạn là sai. Cần lưu **loại điểm và ngưỡng τ theo từng version model** (vào `tblAiModelRegistry.Metrics` hoặc cột mới, tùy Q18). Điều kiện QG1 (F2 mới ≥ F2 cũ) cũng phải đo bằng cùng một thước trên cùng tập test.

Ngoài ra nhóm tham chiếu phải **cố định lúc train và lưu cùng file model**. Nếu tính phân vị lại trên từng đợt dữ liệu mới thì ngưỡng 0,99 luôn bắt đúng 1% đợt đó.

### 12.3 Điểm 4: τ = 0,99 gây quá tải ở quy mô 10.000 thẻ

Đề xuất ngoài đúng khi chỉ ra τ = 0,7 sai với điểm phân vị (sẽ gắn cờ khoảng 30%). Tôi nhận phần sai này: trong bản hướng dẫn, ví dụ Nam có điểm thô 0,674 đem so với τ = 0,7 là **lẫn hai loại điểm**.

Nhưng τ = 0,99 cũng chưa ổn khi đặt cạnh k = 20:

```
Số thẻ chấm mỗi lượt       N = 10.000   (ví dụ của chính đề xuất ngoài)
Tỷ lệ vượt ngưỡng          1 − τ = 1 − 0,99 = 0,01
Số cảnh báo mỗi lượt       10.000 × 0,01 = 100
Sức xem mỗi ngày           k = 20
Ca không ai xem            100 − 20 = 80   (80%)
```

Muốn số cảnh báo khớp sức xem, chọn τ theo k:

```
τ = 1 − ( k ÷ N ) = 1 − ( 20 ÷ 10.000 ) = 1 − 0,002 = 0,998
```

Nên nói với hội đồng: "τ không tự đặt mà suy ra từ năng lực xem xét k và số thẻ N", thay vì "τ = 0,99". Đây là một ý hay hơn bản đề xuất ngoài, và có đủ nguồn từ chính các tham số đã nêu. Đã ghi thành câu **Q27**.

### 12.4 Điểm 5, 11, 19: ba chỗ mâu thuẫn với cơ sở dữ liệu thật

Tôi đối chiếu với các migration đã có:

| Đề xuất ngoài viết | Cơ sở dữ liệu thật | Nguồn |
|---|---|---|
| Mức `NORMAL` | `Severity` chỉ được `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`. `NORMAL` không có (điểm dưới ngưỡng thì **không tạo hàng** cảnh báo) | `V12__ai_idempotency.sql` (`CK_tblFraudAlert_Severity`) |
| Sự kiện `IMPOSSIBLE_TRANSFER` | `AlertType` chỉ được 6 giá trị: `PASS_SHARING`, `IMPOSSIBLE_TRAVEL`, `DUPLICATE_TAP`, `EXCESSIVE_INFERRED_EXIT`, `BALANCE_MISMATCH`, `VELOCITY`. Thêm giá trị mới là **sửa ràng buộc CHECK bằng migration, tức đổi schema** | `V12`, `10-ai.md` §4.3 |
| Trạng thái model `ARCHIVED` | `Status` chỉ được `SHADOW`, `ACTIVE`, `RETIRED` | `V21__ai_model_registry.sql` (`CK_tblAiModelRegistry_Status`) |

Hệ quả cho bảng mức độ của đề xuất ngoài: với τ = 0,99, dải **LOW (0,95 đến dưới 0,99) nằm dưới ngưỡng**, nên **không bao giờ sinh cảnh báo**. Bảng tự mâu thuẫn. Hai cách sửa:

- (a) Hạ τ xuống 0,95 để LOW có cảnh báo, nhưng khi đó quá tải gấp 5 lần (12.3).
- (b) Bỏ LOW và NORMAL, chỉ dùng `MEDIUM` (từ τ) và `HIGH`. Đúng với ràng buộc hiện có và với năng lực xem xét.

Khuyên (b). `CRITICAL` giữ làm mức người xác lập, như đề xuất ngoài nói (AI không tự gán). Đã ghi thành câu **Q29**.

### 12.5 Điểm 6: Recall tối thiểu 0,80 và k = 20 mâu thuẫn nhau

Bộ tham số của đề xuất ngoài có R_min = 0,80 và k = 20. Hai thứ này xung đột nếu Recall đo trên 20 ca đầu:

```
Recall@k tối đa = k ÷ (số gian lận thật)
```

Với tập test của lần chạy mô phỏng ở mục 6 (27 ca gian lận trong 927 thẻ):

```
Recall@20 tối đa = 20 ÷ 27 = 0,74    nhỏ hơn R_min = 0,80
```

> Cập nhật 01/12/2026 (Q46 a): demo dùng 7.000 thẻ (6.800 + 200), tập test 15% có khoảng 30 ca gian lận, nên Recall@20 tối đa = 20 ÷ 30 = **0,67**, vẫn nhỏ hơn R_min = 0,80. Số 20 ÷ 27 ở trên là của lần chạy thử cũ.

Với ví dụ 10.000 thẻ và 2,91% gian lận (khoảng 291 ca): Recall@20 tối đa = 20 ÷ 291 = 0,069.

Phải định nghĩa rõ: **R_min đo trên mọi ca vượt τ, không phải trên 20 ca đầu**. Còn **P_min đo trên 20 ca đầu** (Precision@20). Đã ghi thành câu **Q28**.

Một chi tiết nhỏ: ví dụ chi phí của đề xuất ngoài đúng số học (A: 5×5 + 10 = 35; B: 2×5 + 20 = 30).

### 12.5.1 Nguồn của D9 (hai ngưỡng) và một lỗi tôi tìm ra khi đọc nguồn

Đã mở và đọc ngày 01/12/2026. Câu trích ngắn, giữ nguyên tiếng Anh.

**Nguồn 1. scikit-learn 1.6, mục "Tuning the decision threshold for class prediction"** (https://scikit-learn.org/1.6/modules/classification_threshold.html).

- "...they are most certainly not ideal for most use cases." (nói về ngưỡng mặc định 0,5). Lý do: bỏ sót một ca ung thư tốn hơn nhiều so với xét nghiệm thêm, nên nên chọn ngưỡng thấp hơn 0,5.
- "The optimum threshold is chosen to maximize a given metric." và "...a utility metric defined by the business".
- **"You should never use the same data for training the classifier and tuning the decision threshold due to the risk of overfitting."**

**Nguồn 2. scikit-learn 1.6, ví dụ cost-sensitive** (https://scikit-learn.org/1.6/auto_examples/model_selection/plot_cost_sensitive_learning.html). Ví dụ German credit: "misclassifying a 'bad' credit as 'good' is five times more costly on average than misclassifying a 'good' credit as 'bad'". Ma trận lợi ích là -1 cho báo nhầm và -5 cho bỏ sót, ngưỡng được chọn bằng `TunedThresholdClassifierCV` trên **dữ liệu train** (kiểm chéo 5 phần), rồi đánh giá trên tập kiểm. Đây là nguồn cho **cách làm** (chọn ngưỡng theo chi phí). Tỷ lệ 5:1 của ví dụ là của bài tín dụng, **không chứng minh c_FN = 5 đúng cho UniPass**.

**Nguồn 3. Fraud Detection Handbook** (ULB Machine Learning Group; https://fraud-detection-handbook.github.io/fraud-detection-handbook/Chapter_4_PerformanceMetrics/TopKBased.html và .../Summary.html).

- P@k(d) = |A_d^Fraud| / k, trong đó k là "the number of alerts that investigators can process during a day". Lý do: "The process of contacting cardholders is time-consuming, and the number of fraud investigators is limited."
- Ví dụ của sách dùng k = 100, không giải thích vì sao 100. Sách cũng nêu: ngày có 55 giao dịch gian lận thì "the maximum P@100(129) which can be achieved is 55/100=0.55", tức độ chính xác tối đa bị chặn bởi k so với số gian lận. Phép chặn **Recall@k ≤ k ÷ số gian lận** ở mục 12.5 cùng bản chất, nhưng sách **không** nói câu đó về Recall.
- Phần Summary: "The cost structure of a fraud detection system is however complex, if not impossible, to determine." Sách khuyên đánh giá bằng ba thước: AUC ROC, Average Precision và CP@k. Câu này nghĩa là c_FN = 5 phải được ghi rõ là **giả định demo**, đúng như Q9.
- Sách trích Dal Pozzolo (2015, luận án ULB) và Dal Pozzolo và cộng sự (2017, IEEE TNNLS 29(8):3784-3797) cho P@k. Hai bài này tôi chưa mở.

**Kết luận về nguồn.** Hai nửa của D9 đều có nguồn: chọn ngưỡng theo chi phí (nguồn 1, 2) và giới hạn cảnh báo theo sức người duyệt (nguồn 3). **Không có nguồn nào nêu tên "hai ngưỡng"**, và phép tính 20 ÷ 36 = 0,56 là toán của dự án trên dữ liệu mô phỏng. Khi trình bày, nói "thiết kế của dự án, dựa trên hai thực hành có nguồn".

**Lỗi tìm được (D9b).** Hiện `api/application/guard_train.py` chọn τ\* **trên tập kiểm** rồi đo Precision, Recall, F1, F2 và QG2 **cũng trên tập kiểm đó**. Điều này đúng thứ nguồn 1 cấm: dùng cùng dữ liệu để chọn ngưỡng và để đánh giá, nên số đo bị lạc quan. Đề xuất sửa: chọn τ\* bằng **điểm ngoài-phần (out-of-fold)** trên phần train (code đã có 5 phần kiểm chéo), rồi áp **ngưỡng đã cố định** đó lên tập kiểm. Tập kiểm chỉ để đo. Đã sửa. Q43 (a) dùng điểm ngoài-phần, sau đó Q46 (a) ngày 01/12/2026 thay bằng **tập validation riêng**: dữ liệu mô phỏng tăng lên 6.800 + 200 thẻ, chia 70/15/15 (mỗi tập validation và test có khoảng 30 ca gian lận). τ\* chọn trên validation, tập kiểm chỉ đo; model card ghi `thresholdSource = VALIDATION`. Khi Retrain, version cha và version mới cùng được chọn ngưỡng trên validation mới. Kiểm chéo 5 phần trên train vẫn giữ để báo độ ổn định.

### 12.5.2 Nguồn cho danh sách đặc trưng F2 đến F12 (tra ngày 01/12/2026, chưa đủ)

Câu hỏi: đặc trưng nào UniPass nên dùng, theo nguồn chính thức và dataset đã được chứng minh. **Kết quả thẳng thắn: chưa có nguồn nào xác nhận danh sách F2 đến F12.** Cụ thể:

| Điều tìm được | Nguồn | Giá trị với UniPass |
|---|---|---|
| Đặc trưng "gộp theo cửa sổ thời gian" để đặt một giao dịch vào bối cảnh các giao dịch trước và hồ sơ chủ thẻ. Ví dụ đặc trưng rủi ro theo cửa sổ 1, 7, 30 ngày | Fraud Detection Handbook, chương Baseline feature transformation và chương FDS (https://fraud-detection-handbook.github.io/fraud-detection-handbook/Chapter_3_GettingStarted/BaselineFeatureTransformation.html) | Nguồn cho **cách làm** (gộp đếm theo cửa sổ: F2, F6, F7, F12). Không nói đặc trưng cụ thể của giao thông |
| RFM (gần đây, tần suất, giá trị) là khung được nhiều nghiên cứu thẻ tín dụng dùng; chưa có đồng thuận về chọn cửa sổ thời gian | Khảo sát "Credit card fraud detection using machine learning: A survey" (https://arxiv.org/pdf/2010.06479) | Cho thấy độ dài cửa sổ (10 phút, 24 giờ của ta) **không có chuẩn**, phải ghi là giả định |
| Chấm điểm bất thường trên dữ liệu thẻ giao thông, dùng học sâu, độ lệch dạng z-score | "Mobility Irregularity Detection with Smart Transit Card Data" (https://pmc.ncbi.nlm.nih.gov/articles/PMC7206176/) | Liên quan nhất về chủ đề. **Chưa đọc được nội dung** (trang bị chặn bằng reCAPTCHA), nên chưa trích đặc trưng nào |
| Một thẻ quẹt ở hai nơi quá xa nhau thì nghi dùng chung (tap velocity) | Trang hướng dẫn thực hành transit-fare.org | Cùng ý với F4. **Không phải bài báo thẩm định**, chỉ là bài viết thực hành |
| Phát hiện gian lận quẹt thẻ bằng camera CCTV và âm thanh, độ chính xác 89,5%, precision 87,2%, recall 84,0% | arXiv 2510.02165 (Wauyo và cộng sự, Carnegie Mellon University Africa, bản tiền ấn phẩm, 10/2025). Đã đọc phần tóm tắt và phần dữ liệu | Hỗ trợ ý **hướng phát triển** (camera, quét mặt, đưa máy cho người sau quẹt). Dữ liệu là bộ tự thu 820 cặp video-âm thanh, **không phải dataset công khai**, và không dùng đặc trưng quẹt thẻ |
| Dataset công khai: ULB Credit Card Fraud (đặc trưng đã PCA, ẩn nghĩa) và IEEE-CIS (Vesta, khoảng 590 nghìn giao dịch, 3,5% gian lận) | Fraud Dataset Benchmark (https://arxiv.org/pdf/2208.14417) | **Không dùng được** để chứng minh đặc trưng của UniPass: đều là thẻ tín dụng, không có quãng đường, tốc độ, chuyến đi. Chỉ dùng làm tham chiếu cho quy trình đánh giá |

**Kết luận.** Tôi không tìm thấy dataset công khai nào về dùng chung vé hay gian lận thẻ giao thông có nhãn thật. Nên các đặc trưng F2 đến F12 là **giả thuyết của dự án**, có nguồn cho cách gộp theo cửa sổ nhưng không có nguồn cho từng đặc trưng. Dữ liệu mô phỏng do ta tự viết nên cũng không chứng minh được gì ngoài việc model học lại quy tắc đó (mục 6.3). Việc còn lại để có nguồn tốt hơn: đọc PMC7206176 (cần bạn mở và dán nội dung), và hỏi đơn vị vận hành xem họ có dữ liệu gian lận thật không.

### 12.6 Điểm 7: chia 70/15/15 làm tập test quá nhỏ

Với 90 ca gian lận, tập test 15% chỉ có khoảng 13 đến 14 ca (90 × 0,15 = 13,5). Bỏ sót thêm một ca là Recall tụt khoảng 7 điểm phần trăm. Chỉ số trên tập này **rất nhiễu**. Đề xuất ngoài đã thừa nhận điều này và khuyên báo TP, FP, FN, TN. Tôi đồng ý, và thêm hai cách giảm nhiễu:

- Tăng số ca gian lận mô phỏng (ví dụ 300 thay vì 90).
- Hoặc dùng kiểm tra chéo nhiều lần và báo khoảng dao động, thay vì một con số.

Hai điểm tôi **không đồng ý**:

- Bản mô phỏng của tôi mỗi thẻ chỉ một hàng, nên câu "cùng một thẻ không xuất hiện ở cả train và test" không có tác dụng trong lần chạy thử. Nó chỉ có nghĩa khi mỗi thẻ có nhiều cửa sổ thời gian.
- Chia **ngẫu nhiên** (phân tầng) dễ làm tương lai lọt vào quá khứ. Đề xuất gốc (mục 5.3) chia **theo thời gian** (3 tuần đầu để train, tuần cuối để test). Với dữ liệu thật hoặc dữ liệu nhiều ngày nên giữ cách chia theo thời gian.

Các "ca khó" mà đề xuất ngoài liệt kê (đổi điện thoại mới, nhiều lần QR hết hạn do lỗi thao tác, chuyển tuyến hợp lệ) **thực tế hơn** các ca khó trong lần chạy thử của tôi. Nên dùng. Nhưng nhớ rằng nhãn mô phỏng do **quy tắc người viết ra**, nên model chỉ chứng minh học được quy tắc đó (xem mục 6.3).

### 12.7 Điểm 8: quẹt lặp không nằm trong cặp `ALLOW`

Đề xuất ngoài đặt `DUPLICATE_TAP` cho "cùng thẻ, cùng cổng, cùng loại thao tác, trong 60 giây". Tôi kiểm tra cổng quẹt:

- `TapServiceImpl.java` dòng 402 ném `TAP_ALREADY_IN` khi hành khách đang có chuyến chưa quẹt ra. Mã lỗi này có trong `ErrorCode.java` dòng 120.
- Một lượt bị từ chối **được ghi vào `tblTapAttempt`**, không vào `tblTapEvent` (`07-afc-events-rides.md` mục 4.2b).

Vậy quẹt vào lần hai ngay sau lần một (cùng cổng) thường bị **từ chối** chứ không phải hai lượt `ALLOW`. Luật `DUPLICATE_TAP` phải đọc **`tblTapAttempt`**, không chỉ cặp `ALLOW` như luật 60 giây hiện tại (`FraudTravelAlertServiceImpl`). Tôi chưa đọc hết ngữ cảnh dòng 402, nên cần kiểm tra khi lập kế hoạch.

Hai điểm khác: "cổng" cần định nghĩa bằng `DeviceId` hay `StopId` (hai cột khác nhau), và ngưỡng 60 giây vẫn chỉ là **giá trị demo** chưa có nguồn. Đã ghi thành câu **Q30**.

> **Cập nhật 01/12/2026 (Q44 a):** quẹt lặp trên cùng thiết bị là thao tác bình thường (hành khách bấm hai lần), nên hệ thống **không tạo cảnh báo** từ luật `DUPLICATE_TAP` nữa. Quẹt lặp chỉ còn là đặc trưng F12 (số lần trong 24 giờ) đưa vào model. Việc đưa máy cho người đi sau quẹt thuộc **hướng phát triển** (camera, quét mặt), nằm ngoài phạm vi. Các câu Q4 (b), Q30, Q42 và D11 không còn áp dụng; Q44 thay thế.

### 12.8 Điểm 9, 10: tốc độ buýt và metro

**Hướng đi đúng.** Tôi đồng ý không dùng một ngưỡng 80 km/h cho mọi trường hợp, và đồng ý ý "tách buýt và metro". Đề xuất ngoài cũng đúng khi nói tốc độ thiết kế không phải tốc độ vận hành thực tế.

**Số liệu pháp lý: đã đối chiếu được với ảnh bạn gửi.** Ban đầu tôi ghi "chưa kiểm chứng và có dấu hiệu gắn sai điều" và đoán xe buýt có thể thuộc Điều 7. **Nhận định đó sai.** Đoạn bạn dán ở Q31 cho thấy Điều 7 là xe máy chuyên dùng và xe gắn máy (40 km/h), Điều 8 là xe bốn bánh có gắn động cơ. Ảnh Điều 6 (`.vibe/UNI-97/image.png`) cho thấy:

| Bảng trong Điều 6 | Loại xe | Đường đôi hoặc một chiều từ hai làn | Đường hai chiều hoặc một chiều một làn |
|---|---|---|---|
| Bảng 1, **trong** khu đông dân cư | "Các loại xe cơ giới, trừ các xe được quy định tại Điều 7 và Điều 8" (**gồm xe buýt**) | **60 km/h** | **50 km/h** |
| Bảng 2, **ngoài** khu đông dân cư | Dòng riêng: "Xe buýt; ô tô đầu kéo sơ mi rơ moóc (trừ xi téc); xe mô tô; ô tô chuyên dụng (trừ ô tô trộn vữa, trộn bê tông lưu động)" | **70 km/h** | **60 km/h** |

Vậy 60/50/70/60 cho xe buýt **đúng**. Ba lưu ý:

- Ảnh chỉ cắt phần Điều 6, không có tiêu đề văn bản. Tôi ghi nhận là "ảnh do người dùng cung cấp, thuộc Thông tư 38/2024/TT-BGTVT theo lời người dùng". Nên giữ ảnh này và ghi số hiệu văn bản đầy đủ trong báo cáo.
- Đây là **tốc độ khai thác tối đa cho phép**, không phải tốc độ buýt chạy thực tế (buýt Hà Nội chạy thực tế chậm hơn nhiều, mục 9.3). Dùng làm **trần để gọi là bất khả thi** thì hợp lý, vì chạy nhanh hơn mức luật cho phép là bất thường.
- Đường cao tốc **không** nằm trong Điều 6 ("trừ đường cao tốc"). Nếu có tuyến buýt đi đường cao tốc thì cần quy định khác.

Nguồn đã thấy trong kết quả tìm kiếm (chưa đọc nội dung): [Hoa Tiêu](https://hoatieu.vn/phap-luat/thong-tu-38-2024-tt-bgtvt-227183), [LuatVietnam](https://luatvietnam.vn/tin-van-ban-moi/da-co-thong-tu-38-2024-tt-bgtvt-quy-dinh-toc-do-va-khoang-cach-an-toan-cua-xe-co-gioi-xe-may-chuyen-dung-186-100059-article.html), [bản văn bản vbpl.vn](https://vbpl.vn/TW/Lists/vbpq/Attachments/173068/Th%C3%B4ng%20t%C6%B0%20s%E1%BB%91%2038.2024.TT-BGTVT.docx).

**Chọn trần nào cho xe buýt (câu Q32).** Có ba cách:

```
(a) 60 km/h : trần trong khu đông dân cư, đường đôi. Bắt chặt hơn, nhưng một chuyến buýt có thể đi qua đoạn ngoài khu dân cư (trần 70)
(b) 70 km/h : trần cao nhất của xe buýt ngoài cao tốc. Thận trọng hơn: ít báo nhầm, có thể bỏ sót ca chỉ bất khả thi ở 60 đến 70
(c) Theo từng đoạn: cần biết đoạn nào là "khu đông dân cư", mà P0 không có cột này
```

Lưu ý `tblStop.ZoneCode` chỉ có `RING1` hoặc `OUTSIDE`. RING1 là khái niệm miễn cước theo NQ 68/2026 và **không đồng nghĩa** với "khu vực đông dân cư" của Thông tư 38, nên không được dùng thay.

**Tốc độ tối đa của metro cũng ghi không thống nhất.** Bài báo Tạp chí Công nghiệp Mỏ số 4/2024 ghi 90 km/h là **tốc độ thiết kế tối đa** và 80 km/h là **tốc độ vận hành tối đa**. Báo chí (PLO) ghi 80 km/h là "tốc độ thiết kế". Cần ghi theo bài báo khoa học, có trích mục 3.3.1 b.

**"Thời gian tối thiểu theo lịch trình" cần dữ liệu P0 chưa có.** Ý tưởng so sánh thời gian thực giữa hai lần quẹt với thời gian di chuyển tối thiểu là **đúng hướng và có thể chính xác hơn** công thức khoảng cách chia thời gian. Nhưng tôi tìm trong `docs/database/` và **không thấy bảng lịch trình, biểu đồ chạy hay thời gian chuyển tuyến**. Cái P0 có là `tblRouteVariantStop.CumulativeDistanceM` (cự ly cộng dồn dọc tuyến) và `tblStop` (tọa độ). Từ hai nguồn này làm được:

```
Cùng một tuyến      :  d_mạng = |CumulativeDistanceM(B) − CumulativeDistanceM(A)|
Khác tuyến          :  d = khoảng cách Haversine (đường chim bay, luôn ngắn hơn đường thật)
Thời gian tối thiểu :  Δt_min = d ÷ v_max(theo loại phương tiện)
```

Chờ lịch trình thì thêm dữ liệu, tức đổi schema và ngoài P0. Đã ghi thành câu **Q31**.

**Giới hạn cần nói thật.** Một người có thể quẹt ở A, đổi sang taxi hoặc xe máy rồi quẹt ở B. Trần tốc độ của mạng lưới chỉ nói "đi bằng chính mạng này thì không kịp". Vì vậy kết quả luôn là "hành trình không hợp lý theo dữ liệu", chưa phải gian lận, và chỉ để nhân viên xem.

### 12.9 Điểm 13: nhãn của nhân viên bị lệch chọn mẫu

Đề xuất ngoài nói Random Forest học từ nhãn nhân viên xác nhận, tối thiểu 30 ca gian lận và 100 ca bình thường. Cái bị thiếu là **lệch chọn mẫu**:

- Nhân viên chỉ xem các ca **model đã báo** (vượt τ).
- Thẻ dưới ngưỡng **không bao giờ được gắn nhãn**, kể cả khi đó là gian lận bị bỏ sót.
- Nên tập nhãn chỉ chứa ca "đáng ngờ theo model". Random Forest học trên đó sẽ giỏi phân biệt trong vùng đáng ngờ, nhưng **không học được những gì model cũ bỏ sót**, và điểm của nó khi áp lên toàn bộ thẻ bị lệch.

Cách chữa (đã có trong gợi ý Q20 và mục 7): **mỗi ngày lấy một số thẻ ngẫu nhiên dưới ngưỡng để nhân viên gắn nhãn**, và ghi nguồn nhãn (từ cảnh báo hay từ mẫu ngẫu nhiên). Dal Pozzolo và cộng sự (IEEE TNNLS, 2017) phân biệt nhãn phản hồi và nhãn đến chậm vì lý do này. Cần chốt **số mẫu ngẫu nhiên mỗi ngày** (câu Q28).

Thêm một chi tiết: với τ rất cao thì phần lớn ca xem là báo nhầm, nên nhãn "bình thường" tích lũy nhanh hơn nhãn "gian lận" nhiều. Điều kiện "30 gian lận và 100 bình thường" có thể mất rất lâu mới đủ gian lận. Điều này đã được đề xuất ngoài nói gián tiếp ("đừng nhầm 30 nhãn với đủ dữ liệu").

### 12.10 Điểm 16, 17, 18: ba kiểm tra nhỏ

**Thư viện (Q17).** Đề xuất ngoài dẫn tài liệu `scikit-learn 1.9.1`, còn repo ghim `scikit-learn==1.6.0` (`api/pyproject.toml`). Khi viết tài liệu đồ án phải trích tài liệu **bản 1.6**. Hành vi của `IsolationForest.decision_function` mô tả đúng ở cả hai bản, nhưng không nên để hội đồng thấy hai số phiên bản lệch nhau.

**Phân quyền (Q19).** Các vai trò AI Reviewer, AI Trainer, AI Approver **chưa có**. Vai trò hiện có trong `docs/database/01-iam-rbac.md` dòng 360 đến 369 gồm `OPERATOR_STAFF`, `REGULATOR_APPROVER`, `AUDITOR`... và quyền hiện có là `FRAUD:VIEW`. Việc thêm vai trò hay quyền là phần của Kiên. Ma trận của đề xuất ngoài dùng được làm **bản nháp để đưa cho Kiên**, với nguyên tắc người Train không được tự duyệt (khớp QG6).

**Đặc trưng và dữ liệu nguồn (mục "Những Feature nên có").** Câu "phải lưu cả giao dịch bị từ chối" đã được **đáp ứng**: `tblTapAttempt` (`V43__tap_attempt.sql`) ghi mọi lượt từ chối. Chín đặc trưng đề xuất ngoài đưa ra:

| Đặc trưng | Có dữ liệu nguồn trong P0 không |
|---|---|
| `tap_count_1h`, `tap_count_24h`, `distinct_device_count`, `expired_qr_count_24h`, `failed_tap_count_24h`, `duplicate_tap_count` | Có: `tblTapEvent`, `tblTapAttempt` |
| `concurrent_usage_flag` | Có thể: chuyến mở chồng nhau (`tblRide.Status = OPEN`) và nhiều thiết bị |
| `impossible_transfer_count` | Cần quy tắc thời gian di chuyển tối thiểu (xem 12.8, Q31) |
| `route_deviation_count` | **Chưa định nghĩa**: "khác biệt so với thông thường" cần một thước thường ngày của từng thẻ, và thẻ mới chưa có lịch sử (vấn đề khởi đầu nguội) |

Hai nhận xét của đề xuất ngoài **tôi đồng ý**: đổi điện thoại không đồng nghĩa gian lận (cần phân biệt thiết bị mới và dùng đồng thời), và QR hết hạn chỉ là tín hiệu phụ, tự nó không nên tạo cảnh báo.

### 12.11 Điểm 20: đoạn trả lời hội đồng

Đoạn văn dùng được, vì nó giữ đúng các nguyên tắc: AI chỉ xếp hạng, nhân viên quyết định, mô hình mới qua đánh giá, shadow và người duyệt độc lập. Cần sửa hai câu:

- "**giảm công việc kiểm tra thủ công và cải thiện khả năng phát hiện**": đây là **mục tiêu**, chưa có số đo nào trên dữ liệu thật. Nên viết "nhằm hỗ trợ" thay vì khẳng định kết quả.
- "**được chuẩn hóa bằng xếp hạng phân vị... tạo Risk Score**": thêm câu "điểm này chỉ đúng với giai đoạn Isolation Forest; khi chuyển sang Random Forest, loại điểm và ngưỡng thay đổi và được ghi cùng phiên bản model" (xem 12.2).

### 12.12 Tôi đề xuất cập nhật các câu trả lời như sau (bạn chọn)

| Câu | Đề xuất cập nhật | Lý do |
|---|---|---|
| Q7 | Chọn (b) với **điểm = phân vị theo nhóm tham chiếu cố định lúc train** và lưu cùng model | 12.2 |
| Q8 | Chỉ `MEDIUM` (từ τ) và `HIGH` (từ ngưỡng cao hơn), `CRITICAL` do người xác lập. **Bỏ `NORMAL` và `LOW`** | 12.4 |
| Q9 | Giữ k = 20, c_FN = 5, c_FP = 1, M = 30, N = 3, ρ = 2. **Đổi τ theo công thức τ = 1 − k ÷ N**. Đo R_min trên mọi ca vượt τ, P_min trên 20 ca đầu | 12.3, 12.5 |
| Q12 | Giữ ca khó (dùng các ca khó của đề xuất ngoài), **tăng số ca gian lận mô phỏng** hoặc báo khoảng dao động, chia theo thời gian | 12.6 |
| Q4 | Giữ `DUPLICATE_TAP` nhưng đọc từ `tblTapAttempt` | 12.7 |
| Q5, Q32 | Tách theo loại phương tiện. Buýt dùng trần pháp lý của Điều 6 (đề xuất 70 km/h, câu Q32). Metro 80 km/h | 12.8 |
| Q19 | Dùng ma trận của đề xuất ngoài làm bản nháp gửi Kiên | 12.10 |

### 12.13 Câu hỏi mới phát sinh (đã ghi vào `SPECS.md` mục 4.6)

| # | Câu hỏi | Lựa chọn |
|---|---|---|
| Q27 | Ngưỡng τ có tính từ năng lực xem xét k không | (a) Cố định 0,99. (b) τ = 1 − k ÷ N. (c) Giữ 0,7 trên điểm thô |
| Q28 | R_min và P_min đo trên tập nào, và số thẻ ngẫu nhiên gắn nhãn mỗi ngày | Bạn nêu |
| Q29 | `NORMAL`, `LOW`, `IMPOSSIBLE_TRANSFER` không có trong CHECK của cơ sở dữ liệu. Thêm hay bỏ | (a) Bỏ `NORMAL`, `LOW`, dùng `IMPOSSIBLE_TRAVEL`. (b) Sửa CHECK bằng migration |
| Q30 | `DUPLICATE_TAP`: đọc `tblTapAttempt`, "cổng" là `DeviceId` hay `StopId`, ngưỡng giây | Bạn nêu |
| Q31 | Thời gian di chuyển tối thiểu: dùng `CumulativeDistanceM` và Haversine với trần theo loại phương tiện, hay chờ dữ liệu lịch trình | (a) Dùng dữ liệu P0. (b) Thêm dữ liệu lịch trình (đổi schema, ngoài P0) |
| Q32 | Trần tốc độ pháp lý cho xe buýt (Điều 6 Thông tư 38/2024, ảnh bạn gửi) | (a) 60 km/h. (b) 70 km/h. (c) Theo từng đoạn (cần dữ liệu khu đông dân cư, P0 không có) |

---

## 13. Phụ lục: mã chạy lại các số trong ví dụ

Chạy trong môi trường có `scikit-learn==1.6.0` và `numpy==2.2.1`. Đây là mã minh họa, **không phải mã của UNI-97** và không nằm trong repo. Haversine ở bước 3 dùng R = 6.371.000 m và công thức mục 4.1 của `de-xuat-ai-unipass-guard.md`: d = 6.656,14 m, tốc độ 99,84 km/h.

```python
import numpy as np, math
from sklearn.ensemble import IsolationForest, RandomForestClassifier
from sklearn.model_selection import train_test_split
from sklearn.metrics import precision_score, recall_score, f1_score, fbeta_score, average_precision_score, confusion_matrix
rng=np.random.default_rng(42)
N,M=3000,90
def normal(n):
    base=np.column_stack([
      1+(rng.random(n)<0.04),                           # F2 devices
      np.clip(rng.lognormal(math.log(2400),0.6,n),600,None), # F3
      np.clip(rng.normal(18,7,n),1,60),                 # F4
      (rng.random(n)<0.02).astype(int),                 # F5
      rng.poisson(0.15,n)])                             # F6
    k=rng.random(n)<0.03   # normal cards with odd readings (stop-coordinate error)
    base[k,2]=rng.uniform(60,110,k.sum()); base[k,3]=0
    k2=rng.random(n)<0.03  # shared family phone
    base[k2,0]=2; base[k2,4]=rng.integers(2,4,k2.sum())
    return base
def fraud(n):
    f=np.column_stack([
      rng.integers(2,6,n),
      rng.uniform(30,900,n),
      rng.uniform(70,140,n),
      rng.integers(1,4,n),
      rng.integers(1,9,n)])
    sub=rng.random(n)<0.35  # subtle fraud: weak signals only
    f[sub,2]=rng.uniform(15,55,sub.sum()); f[sub,0]=rng.integers(1,3,sub.sum())
    f[sub,3]=rng.integers(0,2,sub.sum()); f[sub,4]=rng.integers(1,5,sub.sum())
    return f
Xn,Xf=normal(N),fraud(M)
X=np.vstack([Xn,Xf]); y=np.r_[np.zeros(N),np.ones(M)]
names=["F2 thiet bi/10p","F3 giay giua 2 quet","F4 km/h suy ra","F5 chuyen chong","F6 QR het han"]
Xtr,Xte,ytr,yte=train_test_split(X,y,test_size=0.3,stratify=y,random_state=42)
# Isolation Forest (unsupervised, normal+fraud unlabeled)
iso=IsolationForest(n_estimators=100,max_samples=256,random_state=42).fit(Xtr)
def c(n): return 2*(math.log(n-1)+0.5772156649)-2*(n-1)/n
print("c(256)=",round(c(256),4))
P={"Nam (the X)":[2,240,99.8,1,3],"Lan (binh thuong)":[1,2400,18,0,0],"Hung (nghi ngo vua)":[1,900,45,0,1]}
rf=RandomForestClassifier(n_estimators=100,class_weight="balanced",random_state=42,min_samples_leaf=2).fit(Xtr,ytr)
for k,v in P.items():
    x=np.array([v],float); s=-iso.score_samples(x)[0]; eh=-c(256)*math.log2(s)
    trees=[t.predict_proba(x)[0][1] for t in rf.estimators_]
    print(k,"s=%.3f E[h]=%.2f"%(s,eh),"RF p=%.2f"%rf.predict_proba(x)[0][1],"trees_fraud=%d/100"%sum(t>0.5 for t in trees))
print("train class counts",int((ytr==0).sum()),int((ytr==1).sum()),"test",int((yte==0).sum()),int((yte==1).sum()))
def rep(name,pred):
    tn,fp,fn,tp=confusion_matrix(yte,pred).ravel()
    print(f"{name}: TP={tp} FP={fp} FN={fn} TN={tn} P={precision_score(yte,pred,zero_division=0):.3f} R={recall_score(yte,pred):.3f} F1={f1_score(yte,pred):.3f} F2={fbeta_score(yte,pred,beta=2):.3f} Acc={(tp+tn)/len(yte):.4f}")
rep("luat cu F3<60s",(Xte[:,1]<60).astype(int))
rep("luat toc do F4>80",(Xte[:,2]>80).astype(int))
rep("luon binh thuong",np.zeros(len(yte),int))
prf=rf.predict_proba(Xte)[:,1]
for t in (0.9,0.7,0.5,0.3): rep(f"RF tau={t}",(prf>=t).astype(int))
print("PR-AUC RF",round(average_precision_score(yte,prf),3))
siso=-iso.score_samples(Xte); print("PR-AUC IF",round(average_precision_score(yte,siso),3))
# cost
for t in (0.9,0.7,0.5,0.3):
    pr=(prf>=t); fn=int(((~pr)&(yte==1)).sum()); fp=int((pr&(yte==0)).sum()); print("tau",t,"FN",fn,"FP",fp,"cost(5,1)",5*fn+fp)
# robust z
med=np.median(Xn,axis=0); mad=np.median(abs(Xn-med),axis=0); print("median",med,"MAD",mad)
x=np.array(P["Nam (the X)"],float)
print("z",[ (round(0.6745*(x[j]-med[j])/mad[j],2) if mad[j]>0 else None) for j in range(5)])
imp=sorted(zip(names,rf.feature_importances_),key=lambda t:-t[1]); print([(n,round(i,3)) for n,i in imp])

```

Lệnh chạy: `python sim.py`.
