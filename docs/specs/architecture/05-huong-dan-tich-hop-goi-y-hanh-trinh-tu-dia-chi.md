# Hướng dẫn tích hợp: "Tôi đang ở đây, tôi muốn đến A, đi thế nào?"

| Mục | Giá trị |
|---|---|
| Vai trò | Tài liệu **đề xuất và hướng dẫn từng bước**, viết cho người làm code và người bảo vệ đồ án. Không phải SRS. Mọi câu hỏi `[Q#]` từ Q0 đến Q20 đã có quyết định ngày 13/11/2026, ghi ở mục 9.2 (chỉ còn Q21 về hệ số mô hình xếp hạng); khi mở task code, chép các quyết định đó vào ô Answer của `SPECS.md` |
| Ngày | 13/11/2026. Hạn nộp 20/11/2026 |
| Đọc kèm | `06-bai-tap-giai-thuat-goi-y-hanh-trinh.md` (bài tập và lời giải từng thuật toán để hiểu và bảo vệ); `04-huong-dan-ai-goi-y-hanh-trinh.md` (phần lõi: tìm đường và xếp hạng). Tài liệu này chỉ thêm **cửa trước**: nhận địa chỉ hiện tại và nơi cần đến, thêm đoạn đi bộ, và viết hướng dẫn từng bước |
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

**Mô hình, thuật toán, dữ liệu vào và ra của bước này được mô tả đầy đủ ở mục 3A.**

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

## 3A. Chi tiết mô hình AI ở bước 5 (xếp hạng theo khách)

Mục này mô tả **đầy đủ** phần AI duy nhất của tính năng: bản chất mô hình, thuật toán, dữ liệu đi vào, cách xử lý từng bước, dữ liệu đi ra, cách đặt tham số, kiểm thử và giới hạn. Ví dụ số dùng lại bài E3 của `06-bai-tap-giai-thuat-goi-y-hanh-trinh.md` (hệ số minh họa; hệ số thật theo quyết định Q3).

### 3A.1 Bản chất của mô hình

| Câu hỏi | Trả lời |
|---|---|
| Tên | **Mô hình lựa chọn rời rạc đa thức** (Multinomial Logit, viết tắt MNL). Mã model dự kiến trong `tblAiModelRegistry`: `JOURNEY_RANK_MNL` |
| Loại | Mô hình **thống kê có tham số**. Không phải mạng nơ-ron, không phải cây quyết định, không phải LLM |
| Mô hình trả lời câu hỏi gì? | "Trong các cách đi hợp lệ, **khách này nhiều khả năng ưa cách nào nhất?**" Không phải "cách nào tối ưu tuyệt đối" |
| Vì sao gọi là AI? | Vì nó **dự đoán lựa chọn của con người** từ đặc điểm của các phương án và hồ sơ của khách, bằng một mô hình xác suất có tham số ước lượng từ dữ liệu hoặc văn liệu |
| Nó **không** làm gì | Không tìm đường, không tính cước, không đọc tiền của khách, không tự học khi đang chạy. Cùng đầu vào luôn cho cùng đầu ra (không có yếu tố ngẫu nhiên) |
| Tham số là gì | Một vectơ hệ số `β` (độ "khó chịu" của mỗi đơn vị thời gian trên xe, chờ, đi bộ, mỗi lần chuyển, mỗi nghìn đồng). Đây là toàn bộ "kiến thức" của mô hình |

**Ý tưởng khoa học (lý thuyết độ hữu dụng ngẫu nhiên).** Mỗi cách đi `j` mang lại cho khách một độ hữu dụng thật `U_j = V_j + ε_j`. `V_j` là phần đo được (tính từ các đặc trưng), `ε_j` là phần không đo được (sở thích riêng, tâm trạng). Nếu `ε_j` độc lập và cùng theo phân phối Gumbel thì xác suất khách chọn cách `j` là công thức softmax: `P_j = e^{V_j} / Σ_k e^{V_k}`. Ta chỉ cần tính `V_j` (viết là `U_j` ở các mục sau) bằng tổng tuyến tính các đặc trưng nhân hệ số.

**Vì sao chọn mô hình này:** là chuẩn của ngành giao thông, giải thích chính xác được (đóng góp của từng yếu tố bằng `β × giá trị`), chạy được khi chưa có dữ liệu lớn vì hệ số có thể lấy từ văn liệu, chạy trong vài micro-giây, và dễ kiểm thử.

**Giới hạn cố hữu cần biết:** tính chất "độc lập với phương án không liên quan" (IIA). Hai cách đi gần như giống nhau sẽ **chia nhau** xác suất. Giảm bằng cách gộp các cách đi trùng nhau và chỉ giữ tối đa 5 ứng viên sau lọc Pareto. Hướng nâng cấp là mô hình lồng nhau (nested logit), ghi "designed, not built".

### 3A.2 Dữ liệu vào: đặc trưng của mỗi cách đi và hồ sơ khách

**Từ bộ tìm đường (bước 3) và bộ tính cước (bước 4), với mỗi ứng viên:**

| Đặc trưng | Kiểu | Lấy từ đâu | Ghi chú |
|---|---|---|---|
| `inVehicleMin` | số nguyên phút | Tổng thời gian ngồi trên xe của các chặng bus và metro | Ước tính từ cự ly và tốc độ (Q2) |
| `waitMin` | số nguyên phút | Tổng thời gian chờ chuyến (từ giãn cách hoặc lịch) | Ước tính |
| `walkMin` | số nguyên phút | Đi bộ ra trạm đầu, chuyển tuyến, từ trạm cuối đến đích | Cự ly mét ÷ 80, làm tròn thường |
| `transfers` | số nguyên | Số lần lên xe trừ 1 | Đi bộ chuyển trạm không tính thêm |
| `effectiveCostVnd` | số nguyên đồng | Tổng cước các chặng xe **khách phải trả bằng ví**, lấy từ `FareCalculator` | Chặng nằm trong vé tháng hoặc được miễn (Ring 1) tính **0** |

**Hồ sơ khách:**

| Trường | Giá trị | Nguồn |
|---|---|---|
| `priority` | `FAST` (nhanh nhất), `BALANCED` (cân bằng), `CHEAP` (tiết kiệm) | Thanh ưu tiên trên màn hình |
| `hasPeriodTicket` | đúng/sai | Hệ thống biết khách đang giữ vé thời gian nào (quyết định Q4) |
| `walletLow` | đúng/sai | Số dư ví so với ngưỡng "ví thấp" (ngưỡng chưa chốt, mục Q21) |

Không đưa vào mô hình: tuổi, giới tính, mã khách, số dư cụ thể (quyết định Q4: không cá nhân hóa theo tuổi). Đầu vào **không** chứa tên hay mã định danh của khách.

**Lưu ý về kiểu dữ liệu.** Tài liệu `04` mục 7.5 viết `effectiveCostK` (nghìn đồng, số thập phân). Đề xuất điều chỉnh: **gửi `effectiveCostVnd` là số nguyên đồng**, và chia 1.000 **bên trong mô hình** để đưa về cùng thang đo với các đặc trưng khác. Như vậy không có số thập phân nào của tiền đi qua giao diện giữa hai dịch vụ; số thập phân chỉ là phép co giãn nội bộ để cộng với phút, **không bao giờ** được trả ra thành tiền. Chốt ở `SPECS.md` khi làm.

**Kiểm tra đầu vào (trước khi tính):**

| Điều kiện | Nếu sai |
|---|---|
| Có từ 1 đến 5 ứng viên | FastAPI trả 422; Java dùng xếp hạng mặc định |
| Mọi đặc trưng là số nguyên không âm | 422 |
| `id` của ứng viên không trùng nhau | 422 |
| `priority` thuộc ba giá trị cho phép | 422 |

### 3A.3 Tham số: hệ số `β` và cách hồ sơ khách điều chỉnh chúng

**Bộ hệ số cơ sở** (giá trị minh họa dùng trong tài liệu `06`; giá trị thật theo Q3):

| Đặc trưng | Hệ số | Đơn vị |
|---|---|---|
| Thời gian trên xe | 0,05 | mỗi phút |
| Thời gian chờ | 0,08 | mỗi phút (nặng hơn ngồi trên xe) |
| Thời gian đi bộ | 0,09 | mỗi phút (nặng nhất) |
| Chuyển tuyến | 0,5 | mỗi lần |
| Cước | 0,1 | mỗi 1.000 đồng |

**Điều chỉnh theo hồ sơ** (hệ số nhân lên hệ số cơ sở; giá trị nhân dùng trong bài E3, giá trị chốt cuối ở Q21):

| Hồ sơ | Tác động |
|---|---|
| `BALANCED` | Giữ nguyên |
| `FAST` | Ba hệ số thời gian (trên xe, chờ, đi bộ) nhân 3 |
| `CHEAP` | Hệ số cước nhân 2 |
| `walletLow` | Hệ số cước nhân 2 |
| `hasPeriodTicket` | Không đổi hệ số: tác động nằm ở **dữ liệu vào**, vì cước các chặng nằm trong vé đã được tính là 0 (xem 3A.2). Bài E2 là trường hợp mọi chặng nằm trong vé |

Khi nhiều điều kiện cùng đúng, các hệ số nhân **nhân dồn** (ví dụ `CHEAP` cùng `walletLow` thì hệ số cước nhân 4). Cách gộp này cũng thuộc Q21.

**Nơi lưu:** hệ số cơ sở và hệ số nhân đọc từ **cấu hình** (không viết cứng trong mã), cùng một bản cho Java và Python. Thông tin mô hình (mã, phiên bản, thuật toán, trạng thái) nằm ở `tblAiModelRegistry`. Đổi hệ số = **một phiên bản mới** (dòng mới qua migration Flyway), không sửa dòng đã dùng để chấm điểm (`docs/database/10-ai.md`).

### 3A.4 Luồng xử lý khi dữ liệu đi vào mô hình

```text
          (Spring Boot đã có: các ứng viên + đặc trưng + hồ sơ khách)
                              │
   POST /journeys/rank  ──────▼───────────────────────────────────────────────
   1. Nhận và KIỂM TRA đầu vào (3A.2)         ─ sai → 422 (Java rơi về mặc định)
   2. ĐIỀU CHỈNH HỆ SỐ theo hồ sơ (3A.3)      → bộ hệ số hiệu lực β*
   3. CO GIÃN: cước đồng ÷ 1.000 → nghìn đồng
   4. TÍNH ĐỘ HỮU DỤNG mỗi ứng viên:
        U_j = −( β*_time·inVehicle + β*_wait·wait + β*_walk·walk
               + β*_transfer·transfers + β*_cost·cost_nghìn )
   5. ỔN ĐỊNH SỐ: m = max(U_j); e_j = exp(U_j − m)      (tránh tràn số khi U rất âm)
   6. SOFTMAX: P_j = e_j / Σ e_k                        (P_j từ 0 đến 1, tổng bằng 1)
   7. ĐÓNG GÓP từng yếu tố: contrib_ij = −β*_i · x_ij   (số âm: càng âm càng "khó chịu")
   8. SẮP XẾP giảm dần theo P_j; hòa thì: ít chuyển hơn, rồi tổng phút (trên xe + chờ + đi bộ) ít hơn, rồi `id` tăng dần
   9. TRẢ KẾT QUẢ: hạng, điểm, độ hữu dụng, đóng góp, thông tin mô hình
   ───────────────────────────────────────────────────────────────────────────
                              │
          (Spring Boot ghép: cước từ FareCalculator, câu giải thích, hướng dẫn)
```

**Vì sao bước 5 quan trọng:** nếu `U` rất âm (ví dụ −1.000 và −1.001), `exp(U)` làm tròn thành 0 và phép chia 0 ÷ 0 sinh lỗi. Trừ đi giá trị lớn nhất `m` trước khi lấy mũ không làm đổi kết quả softmax nhưng tránh tràn số.

**Độ phức tạp:** mỗi ứng viên cần vài phép nhân và cộng; với tối đa 5 ứng viên và 5 đặc trưng là vài micro-giây. Không có vòng lặp học, không đọc cơ sở dữ liệu.

### 3A.5 Ví dụ chạy từng bước (khách cân bằng, ba ứng viên)

**Đầu vào** (Spring Boot gửi):

```json
{
  "requestId": "r-001",
  "candidates": [
    {"id": "A", "inVehicleMin": 22, "waitMin": 5, "walkMin": 6, "transfers": 1, "effectiveCostVnd": 19150},
    {"id": "B", "inVehicleMin": 45, "waitMin": 3, "walkMin": 2, "transfers": 0, "effectiveCostVnd": 7050},
    {"id": "C", "inVehicleMin": 34, "waitMin": 6, "walkMin": 4, "transfers": 1, "effectiveCostVnd": 12600}
  ],
  "profile": {"priority": "BALANCED", "hasPeriodTicket": false, "walletLow": false}
}
```

**Bước 1–3:** hợp lệ; hồ sơ cân bằng nên hệ số giữ nguyên; cước đổi sang nghìn đồng: 19,15; 7,05; 12,60.

**Bước 4, đóng góp từng yếu tố (số dương là mức "khó chịu"):**

| Ứng viên | Trên xe | Chờ | Đi bộ | Chuyển | Cước | Tổng → U |
|---|---|---|---|---|---|---|
| A | 0,05×22 = 1,100 | 0,08×5 = 0,400 | 0,09×6 = 0,540 | 0,5×1 = 0,500 | 0,1×19,15 = 1,915 | 4,455 → **U = −4,455** |
| B | 0,05×45 = 2,250 | 0,08×3 = 0,240 | 0,09×2 = 0,180 | 0,5×0 = 0,000 | 0,1×7,05 = 0,705 | 3,375 → **U = −3,375** |
| C | 0,05×34 = 1,700 | 0,08×6 = 0,480 | 0,09×4 = 0,360 | 0,5×1 = 0,500 | 0,1×12,60 = 1,260 | 4,300 → **U = −4,300** |

**Bước 5–6:** lớn nhất `m = −3,375` (B). `e_A = e^{−1,080} = 0,3395`; `e_B = e^0 = 1`; `e_C = e^{−0,925} = 0,3965`; tổng = 1,7360. Xác suất: `P_A = 0,196`; `P_B = 0,576`; `P_C = 0,228` (tổng bằng 1,000).

**Bước 8:** sắp xếp giảm dần: **B (0,576), C (0,228), A (0,196)**.

**Đầu ra** (FastAPI trả về):

```json
{
  "ranking": [
    {"id": "B", "rank": 1, "score": 0.576, "utility": -3.375,
     "contrib": {"time": -2.25, "wait": -0.24, "walk": -0.18, "transfer": 0.0, "cost": -0.705}},
    {"id": "C", "rank": 2, "score": 0.228, "utility": -4.3,
     "contrib": {"time": -1.7, "wait": -0.48, "walk": -0.36, "transfer": -0.5, "cost": -1.26}},
    {"id": "A", "rank": 3, "score": 0.196, "utility": -4.455,
     "contrib": {"time": -1.1, "wait": -0.4, "walk": -0.54, "transfer": -0.5, "cost": -1.915}}
  ],
  "model": {"code": "JOURNEY_RANK_MNL", "version": "1.0.0"},
  "fallback": false
}
```

**Đối chiếu với các loại khách khác** (cùng ba ứng viên, bài E3): ví thấp cho B đứng đầu với 0,752; đi gấp cho A đứng đầu với 0,442; có vé tháng (mọi chặng nằm trong vé, cước 0) cho A đứng đầu với 0,402. Cùng dữ liệu cách đi, **hồ sơ khách khác nhau cho thứ hạng khác nhau**: đó là điều mô hình làm.

### 3A.5b Ý nghĩa của từng trường ở đầu ra

| Trường | Ý nghĩa | Spring Boot dùng để |
|---|---|---|
| `rank` | Thứ hạng, 1 là đáng đề xuất nhất | Chọn `recommended` = hạng 1; hạng 2, 3 là phương án thay thế |
| `score` | Xác suất khách chọn cách đó, từ 0 đến 1, tổng các cách bằng 1 | Hiển thị "mức phù hợp" (không phải số tiền, không phải thời gian) |
| `utility` | Độ hữu dụng thô (âm; gần 0 hơn là tốt hơn) | Ghi nhật ký, kiểm thử, đối chiếu Java và Python |
| `contrib` | Đóng góp từng yếu tố vào `utility` | `JourneyExplainer` chọn hai yếu tố chênh lệch nhất giữa hạng 1 và hạng 2 để viết câu "vì sao" |
| `model.code`, `model.version` | Mô hình và phiên bản đã chấm | Ghi nhật ký và hiển thị ở trang quản trị |
| `fallback` | Có phải bản xếp hạng mặc định của Java không | Hiển thị, ghi nhật ký, đếm tỷ lệ rơi về mặc định (trang quản trị) |

**Điều mô hình không bao giờ trả ra:** số tiền, thời gian, tuyến, trạm. Những thứ đó Spring Boot đã có từ các bước trước và giữ nguyên. Mô hình chỉ trả **thứ tự và điểm phù hợp**. Vì vậy dù mô hình sai, đường đi và cước hiển thị vẫn đúng.

### 3A.6 Hai nơi chạy cùng một công thức, và khi nào dùng cái nào

| | Java (`JourneyUtilityCalculator`) | FastAPI (`api/domain/journey_ranking.py`) |
|---|---|---|
| Vai trò | Xếp hạng **mặc định** (fallback) và nguồn chuẩn để đối chiếu | Xếp hạng **chính** khi dịch vụ AI chạy |
| Công thức | Giống hệt (cùng hệ số từ cấu hình) | Giống hệt |
| Gọi | Hàm thuần, không I/O | Spring Boot gọi `POST /journeys/rank`, thời gian chờ tối đa **2 giây** |

Trình tự trong Spring Boot (`JourneyRecommendationService`):

```text
1. Đọc trạng thái model trong tblAiModelRegistry:  Status ≠ ACTIVE  → dùng Java, fallback=true
2. Gọi FastAPI (≤ 2 giây)
3. Thành công                          → dùng kết quả, fallback=false
4. Hết thời gian / lỗi 5xx / lỗi 422   → dùng Java, fallback=true (ghi nhật ký lý do)
5. Gắn cước từ FareCalculator, câu giải thích, hướng dẫn → trả cho giao diện
```

Vì hai bản dùng cùng công thức và cùng hệ số, **thứ hạng không đổi** khi dịch vụ AI không chạy; khác biệt duy nhất là cờ `fallback`. Test đối chiếu chéo (3A.9) giữ điều đó đúng.

### 3A.7 Cách có được hệ số `β` (hiệu chuẩn và ước lượng)

| Cách | Mô tả | Dùng ở đâu |
|---|---|---|
| (1) Từ văn liệu | Lấy giá trị thời gian, phạt chuyển tuyến từ nghiên cứu (tài liệu `04` mục 5.2), quy về thang của mô hình. Mở bài gốc, ghi trang | **Bản mặc định của đợt này** (quyết định Q3) |
| (2) Khảo sát nhỏ | 20 đến 30 người chọn giữa 3 phương án (stated preference), rồi ước lượng | Nếu còn thời gian; cần xin phép vì thu thập dữ liệu người |
| (3) Mô phỏng có kiểm soát | Sinh nhóm khách tổng hợp có hệ số ẩn, kiểm tra thuật toán ước lượng tìm lại được hệ số | Chứng minh phương pháp ước lượng đúng, **không** chứng minh hệ số đúng với người Hà Nội |

**Thuật toán ước lượng (khi có dữ liệu lựa chọn): cực đại hóa khả năng (maximum likelihood).** Với mỗi lựa chọn đã quan sát, xác suất mô hình gán cho cách khách thực sự chọn là `P_chosen`. Ta tìm `β` làm tổng `Σ ln P_chosen` lớn nhất (thêm phạt L2 để tránh hệ số quá lớn; ràng buộc mọi hệ số không âm để "nhiều thời gian hơn thì khó chịu hơn").

**Ví dụ minh họa một hệ số.** Chỉ để cước `β_cost` thay đổi, các hệ số khác như bài E1. Quan sát một sinh viên chọn **J2** (rẻ, chậm) thay vì J1:

| `β_cost` | Chênh lệch U(J2) − U(J1) | `P(J2)` | `ln P(J2)` |
|---|---|---|---|
| 0,05 | −0,045 | 0,489 | −0,716 |
| 0,10 | +0,560 | 0,636 | −0,452 |
| 0,20 | +1,770 | 0,855 | −0,157 |

`ln P` tăng khi `β_cost` tăng: dữ liệu "sinh viên chọn cách rẻ" **kéo hệ số cước lên**. Đạo hàm cũng cho kết luận đó: `∂(ln P_chosen)/∂β_cost = −(cước_của_cách_đã_chọn − cước_kỳ_vọng)`. Tại `β_cost = 0,1`: cước kỳ vọng `= 0,3635×19,15 + 0,6365×7,05 = 11,45` (nghìn đồng), cước cách đã chọn `= 7,05` nên đạo hàm `= +4,40 > 0`, tức tăng `β_cost` sẽ tăng khả năng. Với **một** quan sát, `ln P` tăng mãi khi `β_cost` tăng; đó là lý do cần **nhiều** quan sát và phạt L2.

**Công cụ:** script ước lượng ngoại tuyến tùy chọn `api/scripts/fit_journey_utility.py`; kết quả là một bộ hệ số mới, ghi thành **phiên bản mới** trong `tblAiModelRegistry`. Không có "học trực tuyến" khi đang chạy. Hướng nâng cấp khi đủ dữ liệu: học từ lượt khách bấm chọn (bandit, LambdaMART), ghi "designed, not built".

### 3A.8 Từ đầu ra đến câu "Vì sao đề xuất"

`JourneyExplainer` lấy `contrib` của hạng 1 và hạng 2, tính chênh lệch từng yếu tố, chọn hai yếu tố lệch nhiều nhất, rồi đổ **số thật** (phút, đồng, số lần chuyển do Spring Boot đã có) vào mẫu câu. Ví dụ B so với C ở trên: cước rẻ hơn `12.600 − 7.050 = 5.550` đồng, ít hơn 1 lần chuyển, chậm hơn `45 − 34 = 11` phút. Câu: "Đề xuất B: rẻ hơn 5.550đ và ít hơn 1 lần chuyển so với phương án C, nhưng chậm hơn khoảng 11 phút." Mọi con số trong câu đến từ kết quả tính, nên không thể bịa.

### 3A.9 Kiểm thử cho bước này (kỳ vọng lấy từ chính tài liệu này, không tự tính lại)

| Ca | Kỳ vọng |
|---|---|
| Ví dụ 3A.5, khách cân bằng | Thứ hạng B, C, A; điểm 0,576; 0,228; 0,196 (sai số 0,001); tổng bằng 1 (sai số 1e-9) |
| Cùng ba ứng viên, khách ví thấp | Hạng 1 là B với điểm 0,752 |
| Cùng ba ứng viên, khách đi gấp | Hạng 1 là A với điểm 0,442 |
| Cùng ba ứng viên, khách có vé tháng (cước 0) | Hạng 1 là A với điểm 0,402 |
| Một ứng viên | Điểm bằng 1, hạng 1 |
| Hai ứng viên giống hệt | Điểm bằng nhau (0,5 mỗi cái); hạng xác định theo `id` |
| Thuộc tính đơn điệu | Giảm cước của một ứng viên (giữ nguyên các thứ khác) **không bao giờ** làm điểm của nó giảm |
| Ổn định số | Độ hữu dụng rất âm (ví dụ −1.000 và −1.001) vẫn ra xác suất hợp lệ, không NaN |
| Đầu vào sai | 0 hoặc 6 ứng viên, số âm, `id` trùng, `priority` lạ: FastAPI 422, Java dùng mặc định |
| Đối chiếu Java và Python | Cùng vectơ đặc trưng cho cùng thứ hạng và điểm lệch không quá 1e-6 |
| Mô hình bị tắt hoặc FastAPI quá 2 giây | Vẫn có kết quả, `fallback=true`, thứ hạng bằng bản Java |
| Bất biến tiền | Gọi gợi ý không tạo dòng sổ cái, không đổi số dư |

### 3A.10 Giới hạn và những điều phải nói thẳng

| Giới hạn | Cách nói / cách giảm |
|---|---|
| Hệ số lấy từ văn liệu nước ngoài và một số nghiên cứu Hà Nội, không phải từ khách của UniPass | Nói rõ nguồn; đo độ nhạy ±30% (bài E4) để chứng minh thứ hạng không quá nhạy |
| Thời gian là ước tính | Luôn ghi "khoảng"; cước và cự ly là số nguyên chính xác |
| IIA: hai cách giống nhau chia xác suất | Gộp cách đi trùng, tối đa 5 ứng viên |
| Mô hình tuyến tính: không bắt được tương tác (ví dụ "chuyển tuyến lúc trời mưa") | Chấp nhận ở mức đồ án; hướng nâng cấp ghi rõ |
| Không học từ hành vi thật khi đang chạy | Là thiết kế có chủ ý để kết quả tất định và kiểm thử được; học ngoại tuyến khi có dữ liệu |
| "Hơn hai cơ sở" trong đánh giá chỉ chứng minh cá nhân hóa có ích **nếu** giả định hành vi đúng | Báo cáo nói rõ (tài liệu `06` mục 9) |

### 3A.11 Tóm tắt một trang

```text
VÀO : tối đa 5 cách đi (mỗi cách: phút trên xe, phút chờ, phút đi bộ, số lần chuyển, cước đồng nguyên)
      + hồ sơ khách (ưu tiên, có vé tháng, ví thấp)
LÀM : kiểm tra → điều chỉnh hệ số theo hồ sơ → độ hữu dụng U (tổng tuyến tính, dấu trừ)
      → softmax (xác suất) → sắp xếp → đóng góp từng yếu tố
RA  : thứ hạng + điểm phù hợp (0..1, tổng 1) + đóng góp + mã và phiên bản mô hình + cờ fallback
KHÔNG RA : số tiền, thời gian, tuyến, trạm (do Spring Boot giữ)
LỖI : tắt model / quá 2 giây / lỗi → Spring Boot tự xếp hạng bằng cùng công thức, fallback=true
```

### 3A.12 Tài liệu tham khảo cho mô hình này

Danh mục đầy đủ, có phân loại mức kiểm chứng, nằm ở `06-bai-tap-giai-thuat-goi-y-hanh-trinh.md` mục 14 (các mục 6 đến 11 liên quan trực tiếp). Tóm tắt:

| Nội dung trong 3A | Nguồn |
|---|---|
| Softmax trên độ hữu dụng (MNL, conditional logit) | McFadden (1974); McFadden (2001), bài giảng Nobel, [toàn văn](https://eml.berkeley.edu/~mcfadden/nobel/final-nobel.pdf) |
| Ước lượng hệ số bằng cực đại hợp lý, IIA | Train (2009), [các chương](https://eml.berkeley.edu/books/choice2.html); Ben-Akiva và Lerman (1985) |
| Giới hạn IIA (phương án gần giống nhau) | Debreu (1960); Luce (1959) |
| Đối chiếu mức hợp lý của β (đi bộ, chờ so với trên xe) | Wardman (2004), [bản tác giả](https://eprints.whiterose.ac.uk/id/eprint/3393/) |
| Đánh giá xếp hạng (NDCG, MRR) | Järvelin và Kekäläinen (2002); Voorhees (1999) |

Các nguồn mới xác nhận thông tin xuất bản, chưa đọc toàn văn. Hệ số β của dự án là cấu hình, chưa phải kết quả ước lượng từ nguồn nào.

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
| 10 | OpenAPI, overview, `DELIVERY.md`, nhật ký thiết kế | `docs/api/`, `docs/overview/` | Theo `unipass-api-docs`, `unipass-graduation-report` |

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

Mã `Q0` đến `Q10` của tài liệu `04` và `Q11` đến `Q20` của tài liệu này **đều đã có quyết định** (mục 9.2). Riêng `Q21` (hệ số của mô hình xếp hạng, mục 3A.3) còn mở vì chưa có nguồn cho các con số. `Q11` và `Q12` có căn cứ ở mục 9.1.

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
| Q21 (**còn mở**) | Hệ số của mô hình xếp hạng (mục 3A.3): ngưỡng "ví thấp" (số dư bao nhiêu thì tính là thấp), các hệ số nhân cho `FAST` và `CHEAP` (đề xuất 3 và 2), và cách gộp khi nhiều điều kiện cùng đúng (đề xuất nhân dồn). Chưa có nguồn trong repo cho các con số này, nên không tự chốt: điền ô Answer của `SPECS.md` khi mở task, kèm nguồn |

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
