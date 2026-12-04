Trạng thái: bản đọc ở nhà, viết ngày 04/12/2026, chưa qua `approve 3`. Mã của lát cắt "tách theo phương tiện" chưa biên dịch, chưa chạy test.
Mã Jira: UNI-97 (UniPass Guard), người phụ trách Tuấn Anh
Nguồn: `.vibe/UNI-97/SPECS.md` (Q và mục 4.13), `.vibe/UNI-97/PLAN.md` (mục 13), `api/domain/guard_*.py`, `api/application/guard_train.py`, `server/.../FraudFeatureBuilderImpl.java`, `server/.../GuardFeatureCalculator.java`, `docs/specs/tuan-anh/de-xuat-ai-unipass-guard.md`

# UniPass Guard: từ dữ liệu thô đến lúc train xong model

Tài liệu này đi theo đúng thứ tự mã chạy, từ các lượt quẹt thô đến một phiên bản model nằm trong sổ đăng ký. Mỗi bước có công thức, các đại lượng, và một ví dụ bằng số. Cuối tài liệu có bảng tra mọi ký hiệu và danh sách chỗ còn là giả thuyết.

## 0. Cách đọc

- **Các số trong ví dụ có hai loại.** Loại 1 là số tôi chạy thật bằng mã của dự án (`api/domain/guard_*.py`, hạt giống 42) trên bộ 20 thẻ nhỏ ở mục 3. Loại 2 là số tự đặt tay để dễ cộng trừ (mục 6 đến 8), đã đối chiếu bằng cùng các hàm. Mỗi ví dụ ghi rõ loại nào.
- **Bộ 20 thẻ chỉ để minh họa.** Thực tế mỗi phương tiện có khoảng chục nghìn thẻ mô phỏng (mặc định 9.800 bình thường và 200 gian lận, biến môi trường `GUARD_SIM_*`). Với 20 thẻ thì tập validation chỉ có 3 thẻ, nên các chỉ số trên đó không có ý nghĩa thống kê. Vì vậy mục 6 đến 8 dùng bảng 10 thẻ tự đặt.
- **Điểm rủi ro không phải xác suất gian lận.** Nó là thứ hạng (Isolation Forest) hoặc điểm của model chưa hiệu chuẩn (Random Forest). SPECS Q7.
- **AI không bao giờ ghi số tiền.** Toàn bộ đường đi này chỉ đọc lượt quẹt, chuyến, lượt bị từ chối, và chỉ ghi cảnh báo, ảnh chụp đặc trưng, nhãn, sổ đăng ký model.

## 1. Bức tranh chung

```
lượt quẹt thô ──(Spring, SQL)──► 7 đặc trưng mỗi thẻ ──► ma trận số
                                                          │
          chia 70/15/15 theo nhãn ◄───────────────────────┘
          │
   train ─┴─► học model ──► (Isolation Forest) nhóm tham chiếu = thẻ bình thường của tập train
   valid ───► chọn ngưỡng τ* theo chi phí  5·FN + 1·FP
   test  ───► đo một lần: Precision, Recall, F1, F2, PR-AUC, Precision@k, so với 2 luật đơn giản
   train ───► kiểm chéo 5 phần (độ ổn định)
   test  ───► độ quan trọng đặc trưng (xáo cột)
   train ───► hồ sơ "thẻ bình thường": median, MAD, p99 (để viết lý do cảnh báo)
          └──► lưu phiên bản SHADOW vào tblAiModelRegistry (chưa chạy thật)
```

Việc chia nhiệm vụ: Spring Boot là nơi **duy nhất** tính đặc trưng (một bộ dựng đặc trưng cho cả thẻ mô phỏng lẫn thẻ thật, SPECS Q36 a). FastAPI chỉ nhận các con số đó để huấn luyện và chấm điểm, không đọc cơ sở dữ liệu.

**Điểm mới từ mục 4.13 (04/12/2026): tách theo phương tiện.** Chạy hai lần, một lần cho `BUS`, một lần cho `METRO`. Mỗi phương tiện có bộ dữ liệu riêng, model riêng (`FRAUD_GUARD_BUS`, `FRAUD_GUARD_METRO`), k riêng, trần tốc độ riêng. Công thức giữ nguyên, chỉ **đầu vào được lọc theo phương tiện** (Q53, Q56, Q57, Q58, Q70). Mục 11 nói rõ phần này.

## 2. Bước 1: từ lượt quẹt thô đến 7 đặc trưng (Spring Boot)

Cửa sổ thời gian: **24 giờ** trước thời điểm chấm (`asOf`). SPECS Q34 a. Mỗi thẻ được tính trên các lượt quẹt, lượt bị từ chối và chuyến của **một phương tiện** trong cửa sổ đó.

### 2.1 Bảng bảy đặc trưng

| Mã | Tên trong mã | Công thức | Đơn vị | Khi thẻ không có dữ liệu |
|---|---|---|---|---|
| F2 | `distinct_devices_10m_max` | Với mỗi lượt quẹt làm mốc, đếm số thiết bị khác nhau trong 10 phút kể từ mốc (cả đầu mút), lấy **lớn nhất** | thiết bị | 0 |
| F3 | `min_inter_tap_seconds` | Nhỏ nhất của khoảng cách (giây) giữa **hai lượt quẹt liền kề** theo giờ | giây | thay bằng **86.400** (một ngày: "rất êm") |
| F4 | `max_implied_speed_kmh` | Lớn nhất của `khoảng cách ÷ thời gian × 3,6` trên mọi cặp liền kề **ở hai điểm dừng khác nhau** | km/h | thay bằng **0** |
| F5 | `overlapping_open_rides` | Số **cặp** chuyến có thời gian mở chồng nhau (chạm đúng một thời điểm thì không tính) | cặp | 0 |
| F6 | `qr_expired_attempts_24h` | Số lượt bị từ chối với mã `QR_CODE_EXPIRED` | lượt | 0 |
| F7 | `deny_attempts_24h` | Số lượt bị từ chối, **mọi lý do** | lượt | 0 |
| F12 | `duplicate_tap_attempts_24h` | Số lượt `TAP_ALREADY_IN` xảy ra trên **cùng thiết bị**, trong vòng `duplicateTapSeconds` giây sau một lượt vào đã được cho qua | lượt | 0 |

Nguồn: `GuardFeatureCalculator.java`, `FraudFeatureBuilderImpl.java`, `api/domain/guard_features.py`. Hai giá trị thay thế (86.400 và 0) là để thẻ không có cặp quẹt trông "êm" ở hai đặc trưng đó; thứ tự cột cố định, huấn luyện và chấm điểm dùng chung.

### 2.2 Cách tính khoảng cách và tốc độ (F4)

- Hai điểm dừng **cùng một biến thể tuyến**, cả hai có quãng đường tích lũy: `d = |tích lũy_B − tích lũy_A|` (mét, đi theo tuyến). SPECS Q31 a.
- Ngược lại: khoảng cách đường chim bay Haversine, làm tròn xuống mét: `d = ⌊ R · 2 · atan2(√a, √(1−a)) ⌋`, với `a = sin²(Δφ/2) + cos φ₁ · cos φ₂ · sin²(Δλ/2)`, R là bán kính Trái Đất.
- Tốc độ: `v = d(mét) ÷ giây × 3,6`. Không có khoảng thời gian dương thì bỏ cặp đó. Lượt quẹt không có điểm dừng bị bỏ khỏi F4 (Q10 a).

### 2.3 Ví dụ bằng số (loại 1: tính bằng đúng công thức trên)

Thẻ A, tuyến xe buýt, ba lượt quẹt ALLOW và các lượt bị từ chối trong ngày:

| Lượt | Giờ | Thiết bị | Điểm dừng (vĩ độ, kinh độ, ví dụ) |
|---|---|---|---|
| 1 | 08:00:00 | 11 | S1 (21,0285; 105,8542) |
| 2 | 08:03:20 | 12 | S2 (21,0278; 105,8160) |
| 3 | 08:09:00 | 13 | S3 (21,0070; 105,8010) |

Hai chuyến: 08:00 đến 08:40 và 08:05 đến 09:00 (mở chồng nhau). Ba lượt bị từ chối: 2 lượt `QR_CODE_EXPIRED`, 1 lượt `DEVICE_BLOCKED`; trong đó có 1 lượt `TAP_ALREADY_IN` cách một lượt vào được qua 1 giây trên cùng thiết bị (giả sử `duplicateTapSeconds` lớn hơn 1).

- **F2.** Mốc 08:00: cửa sổ đến 08:10 chứa cả 3 lượt, 3 thiết bị khác nhau. F2 = **3**.
- **F3.** Khoảng cách các cặp liền kề: 200 s (lượt 1 → 2) và 340 s (lượt 2 → 3). F3 = **200**.
- **F4.** Cặp 1 → 2: Haversine S1–S2 = 3.965 m, 3.965 ÷ 200 × 3,6 = 71,37 km/h. Cặp 2 → 3: S2–S3 = 2.788 m, 2.788 ÷ 340 × 3,6 = 29,52 km/h. F4 = **71,37** (vượt trần xe buýt 70 km/h, Q5 a và Q32).
- **F5.** Hai chuyến chồng nhau: 1 cặp. F5 = **1**.
- **F6** = 2. **F7** = 3 (mọi lý do). **F12** = 1.

Vector của thẻ A theo thứ tự cột F2, F3, F4, F5, F6, F7, F12: `[3; 200; 71,37; 1; 2; 3; 1]`.

Chú ý: mã tính toàn bộ ở **Spring Boot** bằng SQL và `GuardFeatureCalculator`. Python không tính lại.

## 3. Bước 2: bộ dữ liệu mẫu 20 thẻ (loại 1)

16 thẻ bình thường (N01 đến N16), 4 thẻ gian lận (F01 đến F04). Nhãn: 0 = bình thường, 1 = gian lận. Các cột theo thứ tự F2, F3, F4, F5, F6, F7, F12.

| Thẻ | Nhãn | F2 | F3 (s) | F4 (km/h) | F5 | F6 | F7 | F12 |
|---|---|---|---|---|---|---|---|---|
| N01 | 0 | 1 | 14.400 | 28 | 0 | 0 | 0 | 0 |
| N02 | 0 | 1 | 9.000 | 35 | 0 | 0 | 1 | 0 |
| N03 | 0 | 1 | 21.600 | 22 | 0 | 0 | 0 | 0 |
| N04 | 0 | 1 | 7.200 | 41 | 0 | 1 | 1 | 0 |
| N05 | 0 | 1 | 28.800 | 30 | 0 | 0 | 0 | 0 |
| N06 | 0 | 1 | 3.600 | 38 | 0 | 0 | 0 | 0 |
| N07 | 0 | 1 | 18.000 | 26 | 0 | 0 | 1 | 0 |
| N08 | 0 | 1 | 12.600 | 33 | 0 | 0 | 0 | 0 |
| N09 | 0 | 1 | 5.400 | 44 | 0 | 1 | 1 | 0 |
| N10 | 0 | 1 | 32.400 | 20 | 0 | 0 | 0 | 0 |
| N11 | 0 | 1 | 10.800 | 36 | 0 | 0 | 0 | 0 |
| N12 | 0 | 1 | 16.200 | 29 | 0 | 0 | 1 | 0 |
| N13 | 0 | 1 | 25.200 | 24 | 0 | 0 | 0 | 0 |
| N14 | 0 | 1 | 6.300 | 40 | 0 | 0 | 0 | 0 |
| N15 | 0 | 1 | 19.800 | 31 | 0 | 0 | 0 | 0 |
| N16 | 0 | 1 | 8.100 | 37 | 0 | 0 | 1 | 0 |
| F01 | 1 | 3 | 45 | 160 | 1 | 4 | 6 | 2 |
| F02 | 1 | 2 | 20 | 95 | 2 | 0 | 3 | 1 |
| F03 | 1 | 4 | 30 | 210 | 1 | 3 | 8 | 0 |
| F04 | 1 | 2 | 12 | 120 | 0 | 5 | 4 | 3 |

Số liệu là minh họa tự đặt; không phải dữ liệu thật của hệ thống.

## 4. Bước 3: chia dữ liệu 70 / 15 / 15 theo nhãn

Mỗi thẻ là một dòng, nên chia dòng chính là chia thẻ: không có thẻ nào ở hai tập. SPECS Q12, Q46; Kohavi, IJCAI 1995 (chia phân tầng).

**Công thức** (số nguyên, làm tròn nửa lên). Với mỗi nhãn, có `n_c` thẻ, xáo trộn bằng hạt giống 42, rồi:

- `n_valid = (n_c × 15 + 50) ÷ 100` (chia nguyên)
- `n_test = (n_c × 15 + 50) ÷ 100`
- phần còn lại vào train.

**Áp dụng.** 16 thẻ bình thường: `(16×15+50)÷100 = 2`, nên valid 2, test 2, train 12. 4 thẻ gian lận: `(4×15+50)÷100 = 1`, nên valid 1, test 1, train 2.

Kết quả chạy thật (hạt giống 42):

| Tập | Thẻ | Số thẻ | Số gian lận |
|---|---|---|---|
| Train | N01 N02 N03 N04 N05 N06 N08 N09 N10 N13 N14 N15 F02 F03 | 14 | 2 |
| Validation | N07 N16 F04 | 3 | 1 |
| Test | N11 N12 F01 | 3 | 1 |

Mỗi tập phải có đủ hai nhãn, nếu không huấn luyện báo lỗi `GuardTrainingDataError`. Tối thiểu 10 dòng có nhãn và có cả hai lớp.

**Vai trò ba tập:**

- **Train** để model học. Kiểm chéo 5 phần chỉ chạy bên trong train.
- **Validation** để chọn ngưỡng τ\*. Theo scikit-learn: không chọn ngưỡng trên dữ liệu dùng để đo.
- **Test** chỉ để đo, dùng một lần.

**Kiểm chéo 5 phần (bên trong train).** Chia train thành 5 phần rời nhau, mỗi nhãn rải đều (`vị trí mod 5`). Với mỗi phần giữ lại, học trên 4 phần còn lại, chấm phần giữ lại, tính Average Precision (mục 7.5). Phần nào không có thẻ gian lận, hoặc phần còn lại chỉ một lớp, thì bỏ qua. Kết quả là danh sách các AP (`crossValidationAveragePrecision`); nó chỉ để nhìn độ ổn định, không ảnh hưởng đến ngưỡng hay cổng. Với bộ 20 thẻ, 5 phần của train 14 thẻ chỉ có hai thẻ gian lận nên hầu hết bị bỏ qua.

## 5. Bước 4: học model

Thư viện đã duyệt: `scikit-learn`, `numpy`, `joblib` (SPECS Q17). Hạt giống cố định 42.

### 5.1 Isolation Forest (không cần nhãn)

Liu, Ting, Zhou, IEEE ICDM 2008. Cây cô lập chọn ngẫu nhiên một đặc trưng và một điểm cắt; điểm lạ bị tách ra sau ít lần cắt hơn.

- **Siêu tham số:** 100 cây (`N_ESTIMATORS`), mỗi cây dùng `min(256, số dòng train)` mẫu (`MAX_SAMPLES`), như bài báo gốc.
- **Điểm thô** (`raw`) = `−score_samples` của scikit-learn, nên **lớn hơn là lạ hơn**. Khoảng thường nằm quanh 0,35 đến 0,75.
- **Nhóm tham chiếu** = điểm thô của các thẻ **bình thường (nhãn 0) trong tập train**, xếp tăng dần, lưu cùng file model.
- **Điểm rủi ro** (percentile):

  `risk = (số điểm thô trong nhóm tham chiếu thấp hơn điểm thô của thẻ) ÷ (kích thước nhóm tham chiếu)`

  Giá trị trong [0, 1]; 0,75 nghĩa là thẻ này lạ hơn 75% thẻ bình thường tham chiếu. Đây là thứ hạng, không phải xác suất. SPECS Q7 (b).

**Ví dụ (loại 1).** Nhóm tham chiếu có 12 thẻ bình thường của train, điểm thô tăng dần:

`0,3714 · 0,3793 · 0,3818 · 0,3934 · 0,4010 · 0,4013 · 0,4089 · 0,4124 · 0,4567 · 0,4810 · 0,4884 · 0,5075`

| Thẻ | Điểm thô | Số điểm tham chiếu thấp hơn | Điểm rủi ro |
|---|---|---|---|
| N11 (test) | 0,3797 | 2 | 2 ÷ 12 = **0,1667** |
| N07 (validation) | 0,4668 | 9 | 9 ÷ 12 = **0,7500** |
| N12 (test) | 0,4622 | 9 | **0,7500** |
| F01 (test) | 0,7436 | 12 | 12 ÷ 12 = **1,0000** |
| F04 (validation) | 0,6827 | 12 | **1,0000** |

### 5.2 Random Forest (học từ nhãn)

Breiman, Machine Learning 2001. 100 cây, `class_weight="balanced"`, `min_samples_leaf=2`. Cần cả hai lớp trong nhãn.

- **Trọng số lớp:** `w_c = n ÷ (k × n_c)`, với `n` là số mẫu, `k` = 2 là số lớp, `n_c` là số mẫu của lớp c.
- **Điểm** = trung bình xác suất lớp "gian lận" của các cây, trong [0, 1]. **Chưa hiệu chuẩn**, nên gọi là điểm, không phải xác suất gian lận.

**Ví dụ (loại 1).** Train 14 thẻ: 12 bình thường, 2 gian lận. `w_0 = 14 ÷ (2×12) = 0,5833`, `w_1 = 14 ÷ (2×2) = 3,5`. Thẻ gian lận nặng gấp 6 lần mỗi thẻ bình thường. Điểm Random Forest trên 3 thẻ validation: 0,135 / 0,161 / 0,714 (thẻ thứ ba là F04), trên test: 0,088 / 0,135 / 0,744 (thẻ thứ ba là F01).

Hai thuật toán có **loại điểm khác nhau** (`ScoreType`): Isolation Forest là `PERCENTILE`, Random Forest là `PROBABILITY` (chưa hiệu chuẩn). Điều này quyết định cách đặt ngưỡng vận hành ở mục 9.

## 6. Bước 5: chọn ngưỡng τ\* trên tập validation

**Chi phí** (số nguyên): `Cost = c_FN × FN + c_FP × FP`, với `c_FN = 5` (bỏ sót một thẻ gian lận), `c_FP = 1` (báo nhầm một thẻ bình thường). Các số này là giá trị demo do người vận hành chọn (SPECS Q9), cấu hình bằng `GUARD_COST_FN` và `GUARD_COST_FP`.

**Cách chọn.** Mỗi điểm khác nhau của các thẻ validation là một ứng viên τ. Thẻ bị đánh dấu khi `điểm ≥ τ`. Tính chi phí cho từng ứng viên, chọn ứng viên **rẻ nhất**; nếu hòa thì lấy τ **cao hơn**. Toàn bộ đường cong được trả về để màn hình vẽ thanh trượt.

**Ví dụ (loại 2, số tự đặt, đã đối chiếu bằng `best_threshold`).** 10 thẻ validation, 3 gian lận (F), 7 bình thường (N), sắp theo điểm giảm dần:

`F 0,99 · N 0,97 · F 0,95 · N 0,90 · N 0,80 · F 0,70 · N 0,60 · N 0,40 · N 0,30 · N 0,10`

| τ | Số cảnh báo | Precision | Recall | FN | FP | Chi phí 5·FN + FP |
|---|---|---|---|---|---|---|
| 0,10 | 10 | 0,300 | 1,000 | 0 | 7 | 7 |
| 0,30 | 9 | 0,333 | 1,000 | 0 | 6 | 6 |
| 0,40 | 8 | 0,375 | 1,000 | 0 | 5 | 5 |
| 0,60 | 7 | 0,429 | 1,000 | 0 | 4 | 4 |
| **0,70** | **6** | **0,500** | **1,000** | **0** | **3** | **3** |
| 0,80 | 5 | 0,400 | 0,667 | 1 | 3 | 8 |
| 0,90 | 4 | 0,500 | 0,667 | 1 | 2 | 7 |
| 0,95 | 3 | 0,667 | 0,667 | 1 | 1 | 6 |
| 0,97 | 2 | 0,500 | 0,333 | 2 | 1 | 11 |
| 0,99 | 1 | 1,000 | 0,333 | 2 | 0 | 10 |

**Kết quả: τ\* = 0,70** (chi phí nhỏ nhất, 3). Lưu ý: một ngưỡng rẻ nhất vẫn cho 3 báo nhầm, vì bỏ sót đắt gấp năm lần báo nhầm.

> Cách đọc nhanh: giảm τ thì Recall tăng và số báo nhầm tăng. Chi phí 5:1 đẩy τ\* xuống thấp cho đến khi báo nhầm thêm còn đắt hơn một lần bỏ sót.

## 7. Bước 6: đo trên tập test

Dùng τ\* đã chọn ở bước 5, **không chọn lại** trên test. SPECS Q43 a; scikit-learn: không chỉnh ngưỡng trên dữ liệu dùng để đo.

### 7.1 Ma trận nhầm lẫn

Với mỗi thẻ: `flagged = (điểm ≥ τ*)`. Đếm:

| | Thực sự gian lận (1) | Thực sự bình thường (0) |
|---|---|---|
| Bị đánh dấu | TP | FP |
| Không bị đánh dấu | FN | TN |

### 7.2 Các chỉ số (công thức)

- `Precision = TP ÷ (TP + FP)`, bằng 0 khi không có thẻ nào bị đánh dấu.
- `Recall = TP ÷ (TP + FN)`.
- `F_β = (1 + β²) · P · R ÷ (β² · P + R)`. **F1** dùng β = 1. **F2** dùng β = 2, Recall đáng giá gấp đôi, hợp với bài toán bỏ sót đắt hơn báo nhầm.
- `Accuracy = (TP + TN) ÷ tổng`. Chỉ in ra để thấy vì sao nó đánh lừa.
- `Cost = 5·FN + 1·FP`.
- **PR-AUC** = Average Precision, công thức ở 7.5.
- **Precision@k** ở 7.6.

### 7.3 Ví dụ (loại 2, số tự đặt, đối chiếu bằng `evaluate_scores`, τ\* = 0,70, k = 3)

10 thẻ test, 3 gian lận, sắp theo điểm giảm dần:

`F 0,98 · N 0,96 · N 0,92 · F 0,85 · N 0,74 · N 0,66 · F 0,40 · N 0,35 · N 0,20 · N 0,05`

Đánh dấu khi điểm ≥ 0,70: 5 thẻ đầu (F, N, N, F, N). Vậy **TP = 2** (0,98 và 0,85), **FP = 3** (0,96, 0,92, 0,74), **FN = 1** (0,40), **TN = 4**.

| Chỉ số | Phép tính | Giá trị |
|---|---|---|
| Precision | 2 ÷ (2 + 3) | **0,4000** |
| Recall | 2 ÷ (2 + 1) | **0,6667** |
| F1 | 2 · 0,4 · 0,6667 ÷ (0,4 + 0,6667) | **0,5000** |
| F2 | 5 · 0,4 · 0,6667 ÷ (4 · 0,4 + 0,6667) = 1,3333 ÷ 2,2667 | **0,5882** |
| Accuracy | (2 + 4) ÷ 10 | **0,6000** |
| Cost | 5 · 1 + 3 | **8** |

**Vì sao Accuracy đánh lừa.** Nếu model **không cảnh báo thẻ nào**, TP = 0, FP = 0, FN = 3, TN = 7 thì Accuracy = 7 ÷ 10 = **0,70**, cao hơn model ở trên (0,60), trong khi Recall = 0. Vì gian lận hiếm, Accuracy luôn cao. Nên chỉ số chính là Precision, Recall, F2, PR-AUC, Precision@k và chi phí.

### 7.4 Hai luật đơn giản để so sánh (baseline)

Cùng tập test, tính các chỉ số cho hai luật không dùng AI. Nếu model không hơn luật thì không đáng dùng.

- Luật tốc độ: đánh dấu khi `F4 > trần tốc độ` (`speedCeilingKmh`: xe buýt 70, metro 80, SPECS Q5 a và Q32).
- Luật khoảng cách ngắn: đánh dấu khi `F3 < duplicateTapSeconds`.

### 7.5 PR-AUC (Average Precision)

Sắp thẻ test theo điểm giảm dần. Xét từng vị trí n có thẻ gian lận:

`AP = Σ (R_n − R_(n−1)) × P_n`, với `R_n` là Recall và `P_n` là Precision tại vị trí n. Saito và Rehmsmeier, PLOS ONE 2015.

**Ví dụ (loại 2).** Nhãn theo thứ tự điểm: `1, 0, 0, 1, 0, 0, 1, 0, 0, 0`. Thẻ gian lận ở vị trí 1, 4, 7.

| Vị trí | Recall R | Precision P | R − R trước | Đóng góp |
|---|---|---|---|---|
| 1 | 1/3 | 1/1 | 1/3 | 0,3333 |
| 4 | 2/3 | 2/4 | 1/3 | 0,1667 |
| 7 | 3/3 | 3/7 | 1/3 | 0,1429 |

`AP = 0,3333 + 0,1667 + 0,1429 = 0,6429`. Mã in `prAuc = 0,6429`.

### 7.6 Precision@k

Lấy k thẻ điểm cao nhất, đếm bao nhiêu thẻ là gian lận, chia cho k: `P@k = (số gian lận trong top k) ÷ k`.

**Ví dụ (loại 2, k = 3).** Top 3 nhãn là `1, 0, 0`, nên `P@3 = 1 ÷ 3 = 0,3333`. k là số ca nhân viên xem được mỗi lần chấm (`GUARD_ALERTS_PER_RUN_BUS`, `GUARD_ALERTS_PER_RUN_METRO`; demo = 20, SPECS Q9, Q57, Q71).

### 7.7 Chênh lệch tỷ lệ cảnh báo giữa các nhóm (cổng QG4)

Nhóm = loại phủ chuyến (`CoverageType`) của chuyến gần nhất của thẻ; không có chuyến thì `NONE`. Với mỗi nhóm có ít nhất 30 thẻ: `tỷ lệ = số thẻ bị đánh dấu ÷ số thẻ`. `groupRatio = tỷ lệ lớn nhất ÷ tỷ lệ nhỏ nhất`. Ít hơn hai nhóm đủ lớn thì `groupRatio` rỗng và cổng QG4 được bỏ qua. Nếu nhóm nhỏ nhất không bao giờ bị đánh dấu mà nhóm khác có, `groupRatio` là vô hạn. SPECS Q9 (ρ = 2).

**Ví dụ (loại 2).** Nhóm A: 40 thẻ, 8 bị đánh dấu, tỷ lệ 0,20. Nhóm B: 40 thẻ, 2 bị đánh dấu, tỷ lệ 0,05. `groupRatio = 0,20 ÷ 0,05 = 4,0` (lớn hơn ρ = 2, cổng không đạt).

## 8. Bước 7: những thứ lưu cùng phiên bản

### 8.1 Độ quan trọng đặc trưng (xáo cột)

Với mỗi đặc trưng j: xáo ngẫu nhiên cột j trong ma trận test (hạt giống 42), chấm lại, tính AP mới.

`Importance_j = AP gốc − AP sau khi xáo cột j`

Giảm càng nhiều thì đặc trưng càng quan trọng. Trên bộ 20 thẻ, test chỉ 3 thẻ và AP gốc là 1, nên mọi giá trị đều bằng 0 (không dùng được). Ví dụ giả định (loại 2): AP gốc 0,90, xáo F4 còn 0,60 thì `Importance_F4 = 0,30`.

### 8.2 Hồ sơ "thẻ bình thường" để viết lý do cảnh báo

Tính trên các thẻ bình thường của train: **median**, **MAD** (median của |x − median|), **p99** của từng đặc trưng. Kết quả bộ 20 thẻ (loại 1, 12 thẻ bình thường):

| Đặc trưng | Median | MAD | p99 |
|---|---|---|---|
| F2 thiết bị trong 10 phút | 1 | 0 | 1 |
| F3 khoảng cách quẹt ngắn nhất | 13.500 | 7.650 | 32.004 |
| F4 tốc độ lớn nhất | 32 | 7 | 43,67 |
| F5 chuyến chồng | 0 | 0 | 0 |
| F6 QR hết hạn | 0 | 0 | 1 |
| F7 bị từ chối | 0 | 0 | 1 |
| F12 quẹt lặp | 0 | 0 | 0 |

### 8.3 Lý do cảnh báo

- **Đặc trưng liên tục** (F3, F4): robust z-score `z = 0,6745 × (x − median) ÷ MAD` (Iglewicz và Hoaglin, 1993). Là lý do khi `|z| > 3,5` **và** theo chiều bất thường: tốc độ cao (z > 0), khoảng cách quẹt quá ngắn (z < 0).
- **Đặc trưng đếm** (F2, F5, F6, F7, F12): phần lớn bằng 0 hoặc 1 nên MAD = 0, công thức z không xác định (chia cho 0). Thay bằng so với **p99** của thẻ bình thường: là lý do khi `x > p99` và `x > 0`. SPECS Q11 a.
- Chọn tối đa 3 lý do mạnh nhất. Độ mạnh: `|z|` cho kiểu z, `x − p99` cho kiểu p99.

**Ví dụ (loại 1).** Thẻ F01 (test): tốc độ x = 160, `z = 0,6745 × (160 − 32) ÷ 7 = 12,334`, vượt 3,5 và z dương nên là lý do. F7 = 6 > p99 = 1 (độ mạnh 5); F6 = 4 > p99 = 1 (độ mạnh 3). Lý do theo thứ tự mạnh: tốc độ (12,334), bị từ chối (6 so với 1), QR hết hạn (4 so với 1). Thẻ N11 và N12 không có lý do nào.

Loại cảnh báo chọn theo lý do mạnh nhất: tốc độ cho `IMPOSSIBLE_TRAVEL`; nhiều thiết bị, chuyến chồng hoặc QR hết hạn cho `PASS_SHARING`; quẹt lặp cho `DUPLICATE_TAP`; còn lại `VELOCITY`. Không có lý do thì `PASS_SHARING`. SPECS Q29 a.

## 9. Từ điểm đến cảnh báo (khi chấm điểm, ngoài lúc train)

Mục này không thuộc bước train nhưng cần để hiểu k và τ.

- **Ngưỡng vận hành** của model dạng thứ hạng (Isolation Forest): `τ = 1 − k ÷ N`, với `k` là số ca tối đa mỗi lần, `N` là số thẻ được chấm của phương tiện đó. Ví dụ với k = 20, N = 3.090: `τ = 1 − 20 ÷ 3.090 = 0,9935`. Với N = 9.800: `τ = 1 − 20 ÷ 9.800 = 0,9980`. SPECS Q9, Q27 b. Với model dạng xác suất (Random Forest) dùng τ\* đã lưu ở bước 5.
- Chỉ **tối đa k thẻ** điểm cao nhất tạo cảnh báo; thẻ đã có cảnh báo `NEW` hoặc `UNDER_REVIEW` không tạo thêm.
- **Mức độ:** `MEDIUM` từ τ; `HIGH` khi điểm ≥ 0,999 (giá trị demo, Q8).
- **Mẫu ngẫu nhiên:** một số thẻ điểm thấp được chọn ngẫu nhiên cho nhân viên gắn nhãn, để nhãn không chỉ đến từ các thẻ đã bị đánh dấu (tránh lệch chọn mẫu, Q35, Q28).

## 10. Bước cuối: lưu phiên bản và vòng đời

Phiên bản mới ghi vào `tblAiModelRegistry` với trạng thái **SHADOW**, người huấn luyện, mã SHA-256 của file, loại điểm, và ngưỡng (chỉ với dạng xác suất). Nó **chưa tạo cảnh báo thật**. Muốn chạy thật phải thăng cấp qua sáu cổng, bởi **người khác** người huấn luyện:

| Cổng | Điều kiện | Giá trị demo |
|---|---|---|
| QG1 | F2 không thấp hơn model đang chạy (bỏ qua khi chưa có) | so với model đang chạy |
| QG2 | Recall không thấp hơn R_min | 0,80 |
| QG3 | Precision@k không thấp hơn P_min | 0,60 |
| QG4 | `groupRatio` không quá ρ (bỏ qua khi một nhóm) | 2 |
| QG5 | Số ngày chạy song song, không lỗi (bỏ qua số ngày với phiên bản đầu, chờ Q49) | 3 ngày |
| QG6 | Người duyệt khác người huấn luyện | — |

(Các số 0,80; 0,60; 2; 3 ngày là giá trị demo do người vận hành chọn, SPECS Q9.)

## 11. Tách theo phương tiện (mục 4.13): điều gì đổi, điều gì không

**Không đổi:** bảy đặc trưng, công thức, cách chia 70/15/15, hai thuật toán, cách chọn τ\*, các chỉ số, sáu cổng.

**Đổi (đầu vào được lọc, các tham số tách đôi):**

| Việc | Trước | Sau | Nguồn |
|---|---|---|---|
| Tập dữ liệu | một tập chung | một tập cho `BUS`, một tập cho `METRO` | Q56, Q57 |
| Lượt từ chối thuộc phương tiện nào | không phân biệt | theo `tblTapAttempt.RouteId` rồi `tblRoute.ModeId`; **lượt không có RouteId bị loại khỏi F6, F7, F12** | Q56, Q62, Q67 |
| Mã model | `FRAUD_GUARD` | `FRAUD_GUARD_BUS`, `FRAUD_GUARD_METRO`; `FRAUD_GUARD` cũ thành `RETIRED` khi cả hai mới ở `ACTIVE` | Q63, Q70 |
| k | một số | `GUARD_ALERTS_PER_RUN_BUS`, `GUARD_ALERTS_PER_RUN_METRO` | Q57, Q71 |
| Trần tốc độ khi đánh giá luật | 70 | xe buýt 70, metro 80; cặp lẫn lộn lấy số lớn hơn (80) | Q5 a, Q32 |
| Nhãn | không có phương tiện | `tblAiLabel.ModeId` | Q68 |
| Cảnh báo | không có đơn vị | `ModeId`, `OrganizationId` (nhà vận hành của chuyến PRIMARY mới nhất); `REGULATOR` thấy và duyệt tất cả | Q53, Q54, Q59, Q72a |

**Hai luật ngoài model** (không có điểm, không qua train):

- **Liên thông** (đi hai phương tiện nhanh hơn mọi phương tiện): hai lượt quẹt liền kề của một thẻ ở **hai phương tiện khác nhau**, tốc độ suy ra `> 80 km/h` (trần lớn hơn của hai phương tiện) thì cảnh báo `IMPOSSIBLE_TRAVEL`, gửi cho đơn vị của **lượt quẹt thứ hai**. Thiếu `RouteId` hoặc `StopId` thì bỏ. Q55, Q61.
- **Cấp thẻ** (lượt bị từ chối không có `RouteId`, nên không model nào đếm): cảnh báo `VELOCITY` khi **≥ 5 lượt trong 15 phút hoặc ≥ 10 lượt trong 60 phút**, tính cả biên (đúng 15:00 và 60:00 vẫn trong cửa sổ), gửi cho `REGULATOR`. Hai luật đều `RiskScore = 1,00000` và `MEDIUM` (giá trị demo, Q69). Q60, Q67, Q73.

**Ví dụ luật cấp thẻ (loại 2).** Một thẻ có các lượt bị từ chối không RouteId lúc 10:00, 10:03, 10:06, 10:09, 10:15. Từ lượt đầu đến lượt cuối là 15 phút, đúng biên, có 5 lượt nên **thỏa luật ngắn** (≥ 5 trong 15 phút) và tạo một cảnh báo.

## 12. Bảng tra các đại lượng

| Ký hiệu | Nghĩa | Đơn vị hoặc miền | Nguồn giá trị |
|---|---|---|---|
| `asOf` | thời điểm chấm | thời gian | lúc bấm "Chấm điểm ngay" |
| cửa sổ 24 giờ | khoảng lấy lượt quẹt | giờ | Q34 a |
| cửa sổ 10 phút (F2) | khoảng đếm thiết bị | phút | đề xuất §4, chưa có nguồn công bố riêng |
| `duplicateTapSeconds` | khe thời gian của F12 và luật khoảng cách ngắn | giây | `UNIPASS_FRAUD_DUPLICATE_TAP_SECONDS`, Q42 |
| F2, F3, F4, F5, F6, F7, F12 | bảy đặc trưng | xem mục 2.1 | Q34 a |
| 86.400 và 0 | giá trị thay khi thiếu F3 và F4 | giây, km/h | `guard_features.py` |
| `x` | giá trị một đặc trưng của một thẻ | — | — |
| `n`, `n_c`, `k` (lớp) | số mẫu, số mẫu lớp c, số lớp (2) | số | — |
| `w_c` | trọng số lớp | số thực | Breiman 2001 |
| 70 / 15 / 15 | train, validation, test | % | Q12, Q46 |
| 42 | hạt giống | số | Q12 |
| 5 phần | kiểm chéo | số | Q12 |
| `raw` | điểm thô Isolation Forest, lớn là lạ | khoảng 0,35 đến 0,75 | Liu 2008 |
| `risk` | điểm rủi ro (thứ hạng hoặc điểm của model) | [0, 1] | Q7 |
| τ | ngưỡng vận hành | [0, 1] | Q9, Q27 b |
| τ\* | ngưỡng chọn ở validation | [0, 1] | Q9, Q43 a |
| `k` (cảnh báo) | số ca tối đa mỗi lần | thẻ | env, demo 20 (Q9, Q71) |
| `N` | số thẻ được chấm của một phương tiện | thẻ | dữ liệu |
| `c_FN`, `c_FP` | giá bỏ sót, giá báo nhầm | 5 và 1 | Q9 |
| TP, FP, FN, TN | ma trận nhầm lẫn | số thẻ | — |
| Precision, Recall, F1, F2, Accuracy | chỉ số | [0, 1] | de-xuat §3.5 |
| PR-AUC (AP) | diện tích dưới đường Precision-Recall | [0, 1] | Saito 2015 |
| Precision@k | tỷ lệ gian lận trong k thẻ đầu | [0, 1] | — |
| `groupRatio`, ρ | chênh lệch tỷ lệ cảnh báo, ngưỡng cho phép | số, ρ = 2 | Q9 |
| `median`, `MAD`, `p99` | hồ sơ thẻ bình thường | cùng đơn vị đặc trưng | Q11 a |
| `z` | robust z-score `0,6745·(x − median)÷MAD` | không đơn vị | Iglewicz 1993 |
| 3,5 | ngưỡng `|z|` | không đơn vị | Iglewicz 1993 |
| `Importance_j` | độ quan trọng đặc trưng j | AP | de-xuat §3.7 |
| R_min, P_min | Recall và Precision@k tối thiểu khi thăng cấp | 0,80 và 0,60 | Q9 |
| `highScore` | điểm bắt đầu mức `HIGH` | 0,999 | Q8 |
| `ModeId`, `OrganizationId` | phương tiện (1 buýt, 2 metro), đơn vị xử lý | số | Q53, Q68 |

## 13. Những chỗ còn là giả thuyết hoặc chờ xác nhận

1. Mọi số "demo" (k = 20, c_FN = 5, c_FP = 1, R_min, P_min, ρ, số ngày shadow, `highScore`, 5 và 10 lần của luật cấp thẻ) là giá trị người vận hành chọn, **không có nguồn công bố**. Khi hội đồng hỏi, trả lời đây là giá trị demo và nói được vì sao có công thức.
2. Cửa sổ 10 phút của F2 và việc chọn bảy đặc trưng này chưa có nguồn công bố riêng cho UniPass (chương 2 của báo cáo cũng ghi như vậy).
3. Điểm Random Forest chưa hiệu chuẩn, không được gọi là xác suất.
4. Số liệu mô phỏng không phản ánh hiệu quả thực tế (màn hình cũng ghi dòng này).
5. QG5 bỏ số ngày chạy song song cho phiên bản đầu tiên: chờ Q49.
6. Câu hỏi mở của lát cắt tách phương tiện (SPECS mục 6.0.1): R1 (403 hay 404 cho cảnh báo của đơn vị khác), R2 (nhãn từ cảnh báo do luật), R3 (cảnh báo model không có chuyến cùng phương tiện thì `OrganizationId` để trống).
7. Phần tách theo phương tiện chưa biên dịch, chưa chạy test (trạng thái `CHƯA CHẠY TEST`).
