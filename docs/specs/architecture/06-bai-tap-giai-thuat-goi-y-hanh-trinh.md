# Bài tập và lời giải: các thuật toán của "Gợi ý hành trình"

| Mục | Giá trị |
|---|---|
| Vai trò | Tài liệu **học tập** để hiểu và bảo vệ. Không phải SRS, không phải yêu cầu. Đọc kèm `04-huong-dan-ai-goi-y-hanh-trinh.md` (thiết kế) và `05-huong-dan-tich-hop-goi-y-hanh-trinh-tu-dia-chi.md` (luồng tích hợp, quyết định Q0–Q20) |
| Ngày | 13/11/2026 |
| Số liệu | Mọi con số trong bài tập là **minh họa**, trừ ba số cước đã khóa của dự án được nhắc ở mục B (8.595, 18.625, 4.000). Các đáp án đã được kiểm lại bằng một chương trình tính riêng (khoảng cách, RAPTOR, xác suất, số đo xếp hạng) |
| Cách dùng | Mỗi bài có **đề**, **gợi ý**, rồi **lời giải từng bước**. Tự làm đề trước, rồi mới xem lời giải |

---

## 0. Đọc trước: bốn câu hỏi của người đọc

1. **Mình đang làm gì?** Khách chỉ biết chỗ mình đứng và nơi cần đến. Hệ thống phải trả lời "đi như thế nào", gồm đi bộ, lên xe nào, xuống đâu, tốn bao nhiêu tiền.
2. **Sao không dùng một thuật toán duy nhất?** Vì có bốn việc khác bản chất: (a) đo khoảng cách, (b) tìm đường có lịch chạy, (c) chọn những cách đi đáng xét, (d) chọn cách hợp từng khách. Việc (a) đến (c) cần **đúng tuyệt đối**; việc (d) là **sở thích con người**, nên mới là chỗ dùng AI.
3. **Cước ở đâu ra?** Chỉ từ `FareCalculator` của Spring Boot. Mọi thuật toán dưới đây **chỉ đọc** cước, không tạo ra cước.
4. **Thứ gì được phép sai?** Thời gian là **ước tính** (luôn ghi "khoảng"). Cước và cự ly là số nguyên chính xác.

---

## 1. Bản đồ thuật toán và lý do chọn

### 1.1 Dòng chảy một lượt gợi ý

```text
Tọa độ khách ─► [A] Haversine + lọc bán kính ─► tối đa 7 trạm gần nhất (kèm số phút đi bộ)
Tọa độ đích  ─► [A] (tương tự)               ─► tối đa 7 trạm gần đích
                         │
                         ▼
          [C] RAPTOR: các cách đi giữa hai tập trạm (theo vòng: 0 chuyển, 1 chuyển, ...)
                         │
                         ▼
          [B] FareCalculator: cước từng chặng xe (số nguyên đồng)
                         │
                         ▼
          [D] Lọc Pareto: bỏ cách đi bị cách khác thắng ở mọi mặt (tối đa 5 cách)
                         │
                         ▼
          [E] Xếp hạng theo khách: độ hữu dụng + softmax   ← đây là AI
                         │
                         ▼
          [F] Mẫu câu: hướng dẫn từng bước và "vì sao đề xuất"
```

### 1.2 Vì sao mỗi thuật toán, và vì sao không phải cái khác

| Bước | Thuật toán | Lý do chọn | Vì sao không chọn cái khác |
|---|---|---|---|
| A | Haversine, lọc bán kính, lấy 7 gần nhất | Công thức chuẩn cho khoảng cách trên mặt cầu; chính xác đủ cho vài km; rất nhanh | Gọi dịch vụ bản đồ ngoài: cần giấy phép và mạng, không chắc lúc demo |
| C | **RAPTOR** | Chạy **theo vòng**, mỗi vòng thêm một lần lên xe, nên tự ra cách đi 0 chuyển, 1 chuyển, 2 chuyển. Hiểu **lịch chạy** (phải chờ chuyến). Cài ngắn, kiểm được bằng vét cạn | Dijkstra và A\*: dành cho đường bộ, không có khái niệm "chờ chuyến kế tiếp". CSA: cũng đúng nhưng ít tự nhiên hơn với tiêu chí số lần chuyển |
| D | Lọc Pareto | Khi các tiêu chí xung đột (nhanh và rẻ) thì không có "tốt nhất" duy nhất; chỉ nên loại cách **tệ ở mọi mặt** | "Chỉ lấy nhanh nhất" bỏ mất phương án rẻ cho sinh viên |
| E | Mô hình lựa chọn rời rạc (hữu dụng, softmax) | Là chuẩn của ngành giao thông; giải thích được từng yếu tố; chạy được khi chưa có dữ liệu lớn (hệ số lấy từ văn liệu) | Mạng nơ-ron: cần dữ liệu hành vi thật mà hệ thống chưa có, khó giải thích với hội đồng |
| F | Mẫu câu có tham số | Mọi số trong câu lấy từ kết quả đã tính; không thể bịa tuyến hay tiền | LLM: có thể bịa; cần được duyệt công cụ (quyết định Q9: không dùng) |

Câu nên nhớ: **tìm đường là bài toán đồ thị cần kết quả đúng; chọn cách hợp khách là bài toán ưu tiên của con người.** Tách hai việc thì AI không thể làm sai đường đi hay số tiền.

---

## 2. Phần A: khoảng cách và tìm trạm gần

### 2.1 Kiến thức cần

- Vĩ độ và kinh độ tính bằng độ. **1 độ vĩ tuyến ≈ 111.195 m** (tính từ bán kính Trái Đất 6.371 km).
- **Haversine** cho khoảng cách giữa hai điểm trên mặt cầu bán kính `R = 6.371.000 m`:

```text
a = sin²(Δφ/2) + cos φ1 · cos φ2 · sin²(Δλ/2)
d = 2 · R · arcsin(√a)
(φ là vĩ độ, λ là kinh độ, đổi sang radian trước khi tính)
```

- Cách tính nhanh khi hai điểm gần nhau (xấp xỉ mặt phẳng): đi theo hướng bắc nam `dy = Δφ(độ) × 111.195 m`, đi theo hướng đông tây `dx = Δλ(độ) × 111.195 × cos φ`, rồi `d ≈ √(dx² + dy²)`.
- **Làm tròn:** cự ly lấy số nguyên mét. Thời gian đi bộ = mét ÷ 80 m/phút (quyết định Q12), làm tròn thường (0,5 lên) thành số nguyên phút, ghi "ước tính".

### Bài A1. Khoảng cách theo hướng bắc nam

**Đề.** Hai điểm cùng kinh độ 105,8500. Điểm P ở vĩ độ 21,0300, điểm Q ở 21,0320. Hỏi khoảng cách và thời gian đi bộ.

**Lời giải.** Δφ = 0,0020 độ. `d = 0,0020 × 111.195 = 222,39 m`, làm tròn **222 m**. Thời gian `222 ÷ 80 = 2,78`, làm tròn **3 phút**.

### Bài A2. Khoảng cách tổng quát (kinh độ khác nhau)

**Đề.** Điểm 1 (21,0285; 105,8542), điểm 2 (21,0245; 105,8412). Tính khoảng cách và thời gian đi bộ.

**Lời giải bằng xấp xỉ phẳng.**
1. Δφ = 21,0285 − 21,0245 = 0,0040 độ; Δλ = 105,8542 − 105,8412 = 0,0130 độ.
2. `dy = 0,0040 × 111.195 = 444,8 m`.
3. `cos(21,0265°) ≈ 0,9334`, nên `dx = 0,0130 × 111.195 × 0,9334 = 1.349,3 m`.
4. `d ≈ √(444,8² + 1.349,3²) = √(197.847 + 1.820.610) = √2.018.457 ≈ 1.420,7 m`.

**Kết quả:** **1.421 m** (công thức Haversine đầy đủ cho cùng kết quả 1.420,70 m). Thời gian `1.421 ÷ 80 = 17,8`, tức **18 phút**.

**Ý nghĩa:** hai điểm cách nhau hơn 1 km, nên ngoài cả bán kính 1.000 m của quy tắc tìm trạm.

### Bài A3. Tìm trạm gần: vùng đông trạm (quy tắc 500 m và tối đa 7 trạm)

**Quy tắc (quyết định Q11):** quét 500 m; nếu có trạm thì dùng; nếu không có thì quét lại 1.000 m; vẫn không có thì báo "không có trạm gần". Mỗi lần quét lấy **tối đa 7 trạm gần nhất**, xếp theo khoảng cách tăng dần; cùng khoảng cách thì xếp theo mã trạm.

**Đề.** Khách đứng tại O (21,0300; 105,8500). Có 9 trạm:

| Trạm | Vĩ độ | Kinh độ |
|---|---|---|
| S1 | 21,030809 | 105,850578 |
| S2 | 21,031079 | 105,848555 |
| S3 | 21,029460 | 105,852023 |
| S4 | 21,028201 | 105,847688 |
| S5 | 21,032338 | 105,852890 |
| S6 | 21,033417 | 105,849133 |
| S7 | 21,027752 | 105,853180 |
| S8 | 21,027752 | 105,846339 |
| S9 | 21,032068 | 105,854047 |

Hãy tìm các trạm được đưa vào bộ tìm đường và thời gian đi bộ tới từng trạm.

**Lời giải.** Tính khoảng cách từ O đến từng trạm bằng Haversine hoặc xấp xỉ phẳng, rồi sắp xếp:

| Hạng | Trạm | Cách O | Đi bộ (÷ 80) |
|---|---|---|---|
| 1 | S1 | 108 m | 1 phút |
| 2 | S2 | 192 m | 2 phút |
| 3 | S3 | 218 m | 3 phút |
| 4 | S4 | 312 m | 4 phút |
| 5 | S6 | 390 m | 5 phút |
| 6 | S5 | 397 m | 5 phút |
| 7 | S7 | 414 m | 5 phút |
| (loại) | S8 | 455 m | vì đã đủ 7 trạm |
| (loại) | S9 | 479 m | vì đã đủ 7 trạm |

Cả 9 trạm đều trong 500 m, nên **không cần quét 1.000 m**. Giới hạn 7 trạm cắt bỏ S8 và S9. Chỉ 7 trạm này làm "điểm lên" cho bước RAPTOR.

**Vì sao giới hạn 7?** Nếu không giới hạn, vùng trung tâm có hàng chục trạm, RAPTOR phải thử tất cả và kết quả hiển thị rối. Bảy trạm gần nhất đủ để có lựa chọn mà vẫn nhanh.

### Bài A4. Vùng thưa trạm (mở rộng 1.000 m và nhãn "xa hơn 500 m")

**Đề.** Khách vẫn ở O. Có bốn trạm: T1 (21,032698; 105,855010), T2 (21,031799; 105,843256), T3 (21,034497; 105,858671), T4 (21,030000; 105,861562). Áp dụng quy tắc.

**Lời giải.**

| Trạm | Cách O | Đi bộ |
|---|---|---|
| T1 | 600 m | 8 phút (7,5 làm tròn lên) |
| T2 | 728 m | 9 phút |
| T3 | 1.030 m | không dùng (quá 1.000 m) |
| T4 | 1.200 m | không dùng |

1. Quét 500 m: **không có trạm nào**.
2. Quét lại 1.000 m: có T1 và T2.
3. Hai trạm này được hiển thị kèm nhãn **"xa hơn 500 m"** (quyết định Q16), vì quy chuẩn QCVN 01:2021/BXD mục 2.9.3.3 ghi khoảng cách đi bộ tối đa 500 m.
4. Nếu cả T1 và T2 cũng không có, kết quả là thông báo "không có trạm gần", không phải lỗi 500.

### Bài A5. Hai trạm cùng khoảng cách

**Đề.** Hai trạm B07 và B12 đều cách khách đúng 324 m. Trạm nào xếp trước?

**Lời giải.** Cùng khoảng cách thì xếp theo **mã trạm** tăng dần: **B07 trước B12**. Quy tắc này làm kết quả tất định: cùng đầu vào luôn ra cùng thứ tự, nên test không lúc đạt lúc không. (Đây là lý do đã bỏ điều kiện "10 giây" ở bản trước: một quy tắc phụ thuộc thời gian chạy sẽ cho kết quả khác nhau tùy máy.)

### Bài A6. Bẫy làm tròn ở biên 500 m

**Đề.** Một trạm cách 500,38 m. Có nằm trong bán kính 500 m không?

**Lời giải.** Phụ thuộc quy ước, và phải **ghi cố định** trong `SPECS.md` khi làm task. Quy ước khuyến nghị: **làm tròn cự ly thành số nguyên mét trước, rồi so sánh `≤ 500`**. Khi đó 500,38 m làm tròn thành 500 m, nên **vào**. Nếu so sánh số thực thì trạm này **ra**. Hai cách cho hai kết quả; đó là lý do cự ly luôn phải là số nguyên mét trước khi so sánh, và test phải có một ca ở biên.

---

## 3. Phần B: tính cước (số nguyên, không số thực)

### 3.1 Kiến thức cần

`FareCalculator` làm việc **bằng số nguyên theo phần nghìn đồng** (đọc `FareCalculator.java`):

```text
fare_milli = giá_mở_cửa × 1.000 + cự_ly_mét × giá_mỗi_km
cước (đồng) = fare_milli ÷ 1.000, cắt phần dưới 1 đồng  (cước điện tử, chế độ NONE)
cước tiền mặt = làm tròn LÊN đến bội của 1.000 đồng      (chế độ CEIL, chỉ tiền mặt)
```

Giá: bus 3.000 + 450 mỗi km; metro 8.000 + 850 mỗi km. **Cước điện tử không làm tròn lên.**

### Bài B1. Cước bus

**Đề.** Chặng bus 3.000 m. Cước điện tử?

**Lời giải.** `fare_milli = 3.000 × 1.000 + 3.000 × 450 = 3.000.000 + 1.350.000 = 4.350.000`; chia 1.000 được **4.350 đồng**.

### Bài B2. Cước metro

**Đề.** Chặng metro 8.000 m.

**Lời giải.** `8.000 × 1.000 + 8.000 × 850 = 8.000.000 + 6.800.000 = 14.800.000` → **14.800 đồng**.

### Bài B3. Kiểm lại hai số đã khóa của dự án

**Đề.** Dùng công thức trên, kiểm tra: metro 2A ga 1 → ga 2 (700 m) và ga 1 → ga 12 (12.500 m).

**Lời giải.**
- 700 m: `8.000.000 + 700 × 850 = 8.000.000 + 595.000 = 8.595.000` → **8.595 đồng**.
- 12.500 m: `8.000.000 + 12.500 × 850 = 8.000.000 + 10.625.000 = 18.625.000` → **18.625 đồng**.

Hai kết quả khớp với số đã khóa trong `CLAUDE.md`. Đây là bài kiểm tra bắt buộc của mọi task đụng tới cước.

### Bài B4. Cự ly lẻ: cắt phần dưới 1 đồng

**Đề.** Chặng bus 2.345 m, trả bằng ví.

**Lời giải.** `3.000.000 + 2.345 × 450 = 3.000.000 + 1.055.250 = 4.055.250` phần nghìn đồng. Chia 1.000 được 4.055,25; chế độ NONE **cắt** phần lẻ: **4.055 đồng** (không làm tròn lên).

### Bài B5. Điện tử và tiền mặt

**Đề.** Bus 1 km. Cước điện tử và cước tiền mặt?

**Lời giải.** `3.000.000 + 1.000 × 450 = 3.450.000` → điện tử **3.450 đồng**. Tiền mặt làm tròn lên đến bội của 1.000: **4.000 đồng** (đúng số đã khóa "Cash bus, 1 km = 4,000"). Gợi ý hành trình cho khách dùng ví nên hiển thị cước **điện tử**; tiền mặt chỉ ở quầy.

### Bài B6. Cộng cước nhiều chặng

**Đề.** Hành trình gồm bus 3.000 m rồi metro 8.000 m. Tổng cước? Có giảm vì chuyển Bus ↔ Metro không?

**Lời giải.** `4.350 + 14.800 = 19.150 đồng`. **Không giảm** (quyết định Q5): cộng hai cước. Tổng là **số nguyên đồng**, không có số thực.

### Bài B7. Các trường hợp đặc biệt khi hiển thị cước

| Tình huống | Hiển thị | Nguồn |
|---|---|---|
| Khách có vé tháng, chặng nằm trong vé | "đã bao gồm trong vé", không hiển thị 0đ | `CLAUDE.md`: vé thời gian chỉ kiểm hạn lúc quẹt lên, không trừ ví |
| Lên xe tại điểm dừng Ring 1 từ 01/07/2026 đến 30/06/2027 | Miễn phí (trừ xe buýt du lịch) | `CLAUDE.md` |
| Xe buýt điện tử | Cước **thực đi** (đến điểm xuống), nhắc quẹt xuống | Hệ thống giữ tiền đến cuối tuyến, hoàn phần dư khi quẹt xuống; không quẹt xuống thì không hoàn |

---

## 4. Phần C: RAPTOR, tìm đường theo vòng

### 4.1 Ý tưởng bằng lời

Tìm đường xe buýt và metro khác tìm đường ô tô ở hai điểm: (1) xe **chạy theo lịch**, đến trạm mà lỡ chuyến thì phải chờ chuyến sau; (2) khách **quan tâm số lần chuyển**.

RAPTOR giải bằng cách chạy theo **vòng**:
- **Vòng 1** = mọi chỗ đến được chỉ với **1 lần lên xe** (đi thẳng, không chuyển).
- **Vòng 2** = thêm **1 lần chuyển**, tức tổng 2 lần lên xe.
- Cứ thế đến vòng K (K = số lần chuyển tối đa + 1).

Mỗi trạm giữ **giờ đến sớm nhất đã biết**, ký hiệu τ. Vòng nào cải thiện được giờ đến thì đánh dấu trạm đó; vòng sau chỉ xét các tuyến đi qua trạm đã đánh dấu.

### 4.2 Mã giả

```text
Input: trạm nguồn S, giờ xuất phát t0, số vòng K
τ*[p] = ∞ với mọi trạm p;  τ*[S] = t0;  đánh dấu S
for k = 1..K:
    for mỗi tuyến r đi qua một trạm đã đánh dấu:
        duyệt các trạm của r từ trạm đã đánh dấu sớm nhất trở đi:
            nếu đang ngồi trên một chuyến và giờ đến p ≤ τ*[p]:  cập nhật τ_k[p], τ*[p], đánh dấu p
            nếu τ_{k-1}[p] cho phép lên chuyến sớm hơn chuyến đang ngồi: đổi sang chuyến đó
    cho mỗi trạm vừa cập nhật: thử đi bộ chuyển sang trạm lân cận (cộng số phút đi bộ)
Kết quả: mỗi vòng k cho (nếu có) giờ đến đích tốt nhất với đúng k lần lên xe
```

Ghi chú: **đi bộ chuyển không được tính là một vòng.** Vòng đếm số lần **lên xe**.

### Bài C1. Một vòng thẳng và một vòng chuyển

**Đề.** Khách ở trạm A lúc 07:00, cần đến D.

| Tuyến | Chuyến | Lịch | Cự ly |
|---|---|---|---|
| R1 (bus 04) | T1 | A 07:00 → B 07:10 → C 07:20 | A–B 3.000 m; B–C 2.000 m |
| R1 | T2 | A 07:15 → B 07:25 → C 07:35 | như trên |
| R2 (metro) | M1 | B 07:12 → D 07:22 | B–D 8.000 m |
| R2 | M2 | B 07:32 → D 07:42 | như trên |
| R3 (bus 12) | một chuyến | A 07:00 → C 07:20 → D 07:45 | A–D 9.000 m |

Tìm giờ đến sớm nhất tại D với 0 và với 1 lần chuyển, rồi tính cước.

**Lời giải.**

Khởi tạo: τ(A) = 07:00, các trạm khác ∞. Đánh dấu {A}.

**Vòng 1** (đi không chuyển): tuyến qua A là R1 và R3.
- R1, chuyến sớm nhất rời A không trước 07:00 là T1: τ₁(B) = **07:10**, τ₁(C) = **07:20**.
- R3: τ₁(C) = 07:20 (bằng, không cải thiện thêm), τ₁(D) = **07:45**.
- Đánh dấu {B, C, D}.

**Vòng 2** (thêm một lần chuyển): xét tuyến qua trạm đã đánh dấu.
- R2 đi qua B. Khách đến B lúc 07:10, nên lấy chuyến sớm nhất rời B **không trước 07:10**: M1 lúc 07:12. Đến D lúc 07:22 < 07:45, nên τ₂(D) = **07:22**.
- Không còn cải thiện nào khác. Dừng.

**Truy ngược:** D lúc 07:22 đến từ M1 (lên tại B); B lúc 07:10 đến từ R1 T1 (lên tại A).

| | Cách đi | Đến D | Thời gian | Cước |
|---|---|---|---|---|
| J1 | R1 T1 (A→B 3.000 m), chuyển, M1 (B→D 8.000 m) | 07:22 | 22 phút, 1 chuyển | 4.350 + 14.800 = **19.150** |
| J2 | R3 thẳng (A→D 9.000 m) | 07:45 | 45 phút, 0 chuyển | 3.000 + 450×9 = **7.050** |

**Bài học:** nếu vòng 2 chỉ cho giờ đến **muộn hơn** vòng 1 (07:45) thì RAPTOR bỏ luôn, vì vòng trước đã tốt hơn mà ít chuyển hơn.

### Bài C2. Chuyển tuyến bằng đi bộ

**Đề.** Khách ở S lúc 08:00 cần đến T. R1: S 08:00 → X 08:10. R2: Y 08:20 → T 08:30 và Y 08:40 → T 08:50. Hai trạm X và Y cách nhau 300 m (đi bộ). Tìm giờ đến T.

**Lời giải.**
1. Đi bộ X → Y: `300 ÷ 80 = 3,75`, làm tròn **4 phút**.
2. **Vòng 1:** R1 đưa khách đến X lúc 08:10. Sau vòng 1, thử đi bộ: X → Y đến Y lúc `08:10 + 4 = 08:14`. (Vẫn chỉ là **1 lần lên xe**: đi bộ không tăng số vòng.)
3. **Vòng 2:** R2 qua Y. Đến Y lúc 08:14, chuyến sớm nhất rời Y không trước 08:14 là chuyến 08:20. Đến T lúc **08:30**.

Kết quả: R1, đi bộ 300 m, R2; đến T **08:30**; 1 lần chuyển (một lần đi bộ chuyển trạm). Hai chuyến R2 có chuyến 08:40 nhưng chuyến 08:20 đã đón được nên không dùng.

### Bài C3. Giới hạn số lần chuyển

**Đề.** Khách ở A lúc 08:00 đến D. R1: A 08:00 → B 08:10. R2: B 08:12 → C 08:22. R3: C 08:24 → D 08:34. R4 (chậm, thẳng): A 08:00 → D 09:00. Tìm giờ đến D khi cho phép tối đa 2 lần chuyển và khi chỉ cho 1 lần chuyển.

**Lời giải.**
- Vòng 1: R1 đến B 08:10; R4 đến D **09:00**.
- Vòng 2: R2 từ B (08:12) đến C **08:22**. D chưa cải thiện.
- Vòng 3: R3 từ C (08:24) đến D **08:34** (< 09:00).

| `maxTransfers` | Số vòng K | Kết quả tại D |
|---|---|---|
| 2 | 3 | Hai cách: R4 thẳng 09:00 (0 chuyển) và R1+R2+R3 **08:34** (2 chuyển) |
| 1 | 2 | Chỉ R4 thẳng 09:00, vì 08:34 cần 3 lần lên xe |

**Bài học:** tham số `maxTransfers` quyết định có thấy cách đi nhanh nhưng nhiều chuyển hay không. Đặt thấp để đỡ rối cho khách, đặt cao để không bỏ sót.

### Bài C4. Lỡ chuyến

**Đề.** Khách ở A lúc 08:00. R1: A 08:00 → B 08:13. R2: B 08:12 → C 08:22 và B 08:42 → C 08:52. Tìm giờ đến C.

**Lời giải.** Đến B lúc 08:13. Chuyến R2 lúc 08:12 **đã đi mất** (08:12 < 08:13). Chuyến sớm nhất không trước 08:13 là 08:42, đến C **08:52**. Nếu quên điều kiện "không trước giờ đến" mà lấy chuyến 08:12 thì ra 08:22, **sai** 30 phút. Đây là lỗi hay gặp nhất khi cài đặt.

### Bài C5. Tại sao đúng?

**Đề (tư duy).** Vì sao có thể tin RAPTOR cho giờ đến sớm nhất đúng với mỗi số lần chuyển?

**Gợi ý trả lời.** Quy nạp theo vòng. Giả sử sau vòng k−1, mỗi trạm có giờ đến sớm nhất với **tối đa** k−1 lần lên xe. Một hành trình k lần lên xe là hành trình (k−1) lần đến một trạm p, rồi lên một chuyến của một tuyến qua p. Vòng k thử đúng việc đó cho mọi tuyến qua mọi trạm vừa cải thiện, nên không sót. Đây là lý do bộ **vét cạn** (mục 8) cho cùng kết quả.

---

## 5. Phần D: lọc Pareto

### 5.1 Khái niệm

Cách đi X **thắng** (dominate) cách đi Y khi X tốt hơn hoặc bằng ở **mọi** tiêu chí và **tốt hơn hẳn** ở ít nhất một tiêu chí. Cách đi bị thắng thì bỏ. Những cách còn lại hợp thành **tập Pareto**. Ở đây ba tiêu chí đều "càng nhỏ càng tốt": thời gian, cước, số lần chuyển.

### Bài D1. Lọc danh sách

**Đề.** Có bảy cách đi, ghi (thời gian phút, cước đồng, số chuyển):

| Cách | Thời gian | Cước | Chuyển |
|---|---|---|---|
| P1 | 30 | 12.000 | 0 |
| P2 | 25 | 18.000 | 1 |
| P3 | 25 | 18.000 | 1 |
| P4 | 40 | 9.000 | 0 |
| P5 | 28 | 15.000 | 2 |
| P6 | 25 | 20.000 | 1 |
| P7 | 45 | 9.000 | 0 |

Cách nào bị loại, bị cách nào thắng?

**Lời giải.**
- P6 (25, 20.000, 1) bị **P2 và P3** thắng: thời gian và chuyển bằng, cước thấp hơn.
- P7 (45, 9.000, 0) bị **P4** thắng: cước và chuyển bằng, thời gian thấp hơn.
- P1, P2, P3, P4, P5 không bị cách nào thắng nên được **giữ**. P5 (28, 15.000, 2) không bị P1 thắng vì P1 chậm hơn 2 phút; không bị P2 thắng vì P2 đắt hơn.

**Kết quả:** giữ P1, P2, P3, P4, P5; loại P6, P7.

### Bài D2. Hai cách giống hệt nhau

**Đề.** P2 và P3 ở trên giống hệt nhau. Có loại một cái không?

**Lời giải.** Theo định nghĩa, **không cái nào thắng cái nào** (cần "tốt hơn hẳn ở ít nhất một tiêu chí"), nên cả hai đều được giữ. Trong sản phẩm, nên **gộp các cách đi hoàn toàn trùng nhau** (cùng tuyến, cùng trạm, cùng chuyến) để khách không thấy hai dòng giống nhau. Hai cách khác chuyến nhưng cùng ba số vẫn có thể khác nhau ở giờ khởi hành, nên đó là quyết định thiết kế cần ghi trong `SPECS.md`.

### Bài D3. Pareto với dữ liệu C1

**Đề.** Từ bài C1, liệt kê mọi cách đi A → D (kể cả đi trễ) rồi lọc Pareto.

**Lời giải.** Xem bài G1 (vét cạn): có bốn cách đi; sau khi lọc còn J1 (22 phút, 19.150 đồng, 1 chuyển) và J2 (45 phút, 7.050 đồng, 0 chuyển).

---

## 6. Phần E: xếp hạng theo khách (phần AI)

> Mô tả đầy đủ mô hình AI này (bản chất, dữ liệu vào, luồng xử lý, đầu ra, hệ số, kiểm thử, giới hạn) nằm ở `05-huong-dan-tich-hop-goi-y-hanh-trinh-tu-dia-chi.md` mục 3A. Phần này chỉ dạy cách tính bằng bài tập.

### 6.1 Công thức

Mỗi cách đi có một **độ hữu dụng** U; U càng lớn càng đáng chọn. Mô hình dùng tổng có dấu trừ, mỗi yếu tố có một hệ số β (độ "khó chịu" của một đơn vị yếu tố đó):

```text
U = −( β_time × phút_trên_xe + β_wait × phút_chờ + β_walk × phút_đi_bộ
     + β_transfer × số_lần_chuyển + β_cost × cước_nghìn_đồng )

P(chọn j) = e^{U_j} / Σ_k e^{U_k}        (softmax: biến U thành xác suất, tổng bằng 1)
```

Hệ số minh họa dùng trong bài này: `β_time = 0,05` mỗi phút trên xe; `β_wait = 0,08` mỗi phút chờ; `β_walk = 0,09` mỗi phút đi bộ; `β_transfer = 0,5` mỗi lần chuyển; `β_cost = 0,1` mỗi 1.000 đồng.

(Đi bộ và chờ nặng hơn ngồi trên xe, đúng như các nghiên cứu về chọn tuyến. Hệ số thật sẽ lấy từ văn liệu, quyết định Q3. Các số ở đây chỉ để học.)

Tính chất cần nhớ của softmax: chỉ **hiệu** giữa hai độ hữu dụng mới quyết định xác suất. Với hai phương án, `P(j tốt hơn) = 1 / (1 + e^{−hiệu})`.

### Bài E1. Hai cách đi, một thời gian chung

**Đề.** Dùng J1 (22 phút, 19,15 nghìn đồng, 1 chuyển) và J2 (45 phút, 7,05 nghìn đồng, 0 chuyển). Để đơn giản, chỉ dùng ba yếu tố: thời gian cả chuyến (hệ số 0,05), chuyển tuyến, cước. Khách là sinh viên dùng ví. Xếp hạng?

**Lời giải.**
- U(J1) = −(0,05×22 + 0,5×1 + 0,1×19,15) = −(1,10 + 0,5 + 1,915) = **−3,515**
- U(J2) = −(0,05×45 + 0 + 0,1×7,05) = −(2,25 + 0,705) = **−2,955**
- Hiệu U(J2) − U(J1) = 0,56. `P(J2) = 1 / (1 + e^{−0,56}) = 1 / (1 + 0,5712) ≈ 0,64`; `P(J1) ≈ 0,36`.

**Đề xuất J2** (rẻ, chậm, không chuyển).

### Bài E2. Khách có vé tháng

**Đề.** Cùng J1 và J2, nhưng khách có vé tháng đa phương thức. Chặng trong vé không trừ ví nên cước biên bằng 0.

**Lời giải.**
- U(J1) = −(1,10 + 0,5 + 0) = **−1,60**
- U(J2) = −(2,25 + 0 + 0) = **−2,25**
- Hiệu = 0,65; `P(J1) = 1 / (1 + e^{−0,65}) = 1 / (1 + 0,5220) ≈ 0,657`; `P(J2) ≈ 0,343`.

**Đề xuất J1** (nhanh). Cùng hai cách đi, **thứ hạng đảo** vì khách khác nhau. Đây là điểm cá nhân hóa mà ứng dụng bản đồ thông thường không có: chỉ UniPass biết khách giữ loại vé nào.

### Bài E3. Ba cách đi, nhiều yếu tố

**Đề.** Ba cách đi, mỗi cái có (phút trên xe, phút chờ, phút đi bộ, số chuyển, cước nghìn đồng):

| Cách | Trên xe | Chờ | Đi bộ | Chuyển | Cước (nghìn đ) |
|---|---|---|---|---|---|
| A (nhanh, đắt) | 22 | 5 | 6 | 1 | 19,15 |
| B (chậm, rẻ) | 45 | 3 | 2 | 0 | 7,05 |
| C (trung bình) | 34 | 6 | 4 | 1 | 12,60 |

Xếp hạng cho bốn loại khách, dùng hệ số mục 6.1:
1. Cân bằng.
2. Ví thấp (hệ số cước gấp đôi: `β_cost = 0,2`).
3. Đi gấp (các hệ số thời gian trên xe, chờ, đi bộ gấp ba: 0,15; 0,24; 0,27).
4. Có vé tháng (`β_cost = 0`).

**Lời giải.** Tính U cho từng cách rồi softmax:

| Loại khách | U(A) | U(B) | U(C) | P(A) | P(B) | P(C) | Thứ hạng |
|---|---|---|---|---|---|---|---|
| Cân bằng | −4,455 | −3,375 | −4,300 | 0,196 | **0,576** | 0,228 | B, C, A |
| Ví thấp | −6,370 | −4,080 | −5,560 | 0,076 | **0,752** | 0,171 | B, C, A |
| Đi gấp | −8,535 | −8,715 | −9,380 | **0,442** | 0,369 | 0,190 | A, B, C |
| Có vé tháng | −2,540 | −2,670 | −3,040 | **0,402** | 0,353 | 0,244 | A, B, C |

Ví dụ tính một ô (cân bằng, cách A): `0,05×22 + 0,08×5 + 0,09×6 + 0,5×1 + 0,1×19,15 = 1,10 + 0,40 + 0,54 + 0,50 + 1,915 = 4,455`, nên U = −4,455.

**Bài học:** cùng ba cách đi, **bốn loại khách ra ba thứ hạng đầu khác nhau** (B, B, A, A). Khi ví thấp, B nổi bật hơn nữa (0,752); khi đi gấp hoặc có vé tháng, A lên đầu.

### Bài E4. Độ nhạy: hệ số sai 30% thì sao?

**Đề.** Hệ số lấy từ văn liệu nên có thể lệch. Nếu cước hoặc thời gian lệch ±30%, người dùng cân bằng ở bài E3 có đổi thứ hạng đầu không?

**Lời giải.** Thử từng yếu tố:

| Thay đổi | U(A) | U(B) | U(C) | Cách đứng đầu |
|---|---|---|---|---|
| Cước ×0,7 | −3,880 | −3,164 | −3,922 | B |
| Cước ×1,0 | −4,455 | −3,375 | −4,300 | B |
| Cước ×1,3 | −5,030 | −3,587 | −4,678 | B |
| Mọi hệ số thời gian ×0,7 | −3,843 | −2,574 | −3,538 | B |
| Mọi hệ số thời gian ×1,3 | −5,067 | −4,176 | −5,062 | B |
| Hệ số chuyển ×0,7 | −4,305 | −3,375 | −4,150 | B |
| Hệ số chuyển ×1,3 | −4,605 | −3,375 | −4,450 | B |

Trong các thử này **B luôn đứng đầu**, nên kết luận "đề xuất B cho người cân bằng" **vững** trước sai số 30% của hệ số. Cách đọc đúng: *kết quả không phụ thuộc quá nhạy vào con số cụ thể*. Đây là phép thử nên có trong báo cáo (tài liệu `04` mục 10.3).

### Bài E5. Bài tổng hợp từ chỗ đứng đến đích (Lan)

**Đề.** Lan đứng ở O, xuất phát lúc **06:58**. Trạm gần nhất là A, cách 108 m (bài A3: 1 phút đi bộ), nên Lan đến A lúc 06:59. Mạng lưới là bài C1. Đích của Lan cách trạm D 300 m (4 phút đi bộ). Tính hai hành trình đầy đủ rồi xếp hạng cho sinh viên ví và cho người có vé tháng.

**Lời giải.**

*Hành trình J1:* đi bộ 1 phút đến A (06:59); chờ 1 phút (T1 rời A 07:00); R1 đến B 07:10; chờ 2 phút (M1 rời B 07:12); M1 đến D 07:22; đi bộ 4 phút. **Đến nơi 07:26**, tổng **28 phút**, 1 chuyển. Cước 19.150 đồng.
Yếu tố: trên xe 10 + 10 = **20** phút; chờ 1 + 2 = **3** phút; đi bộ 1 + 4 = **5** phút; chuyển **1**; cước **19,15**.

*Hành trình J2:* đi bộ 1 phút đến A (06:59); chờ 1 phút; R3 đến D lúc 07:45; đi bộ 4 phút. **Đến nơi 07:49**, tổng **51 phút**, 0 chuyển. Cước 7.050 đồng.
Yếu tố: trên xe **45**; chờ **1**; đi bộ **5**; chuyển **0**; cước **7,05**.

*Xếp hạng, sinh viên ví (hệ số mục 6.1):*
- U(J1) = −(0,05×20 + 0,08×3 + 0,09×5 + 0,5×1 + 0,1×19,15) = −(1,00 + 0,24 + 0,45 + 0,5 + 1,915) = **−4,105**
- U(J2) = −(0,05×45 + 0,08×1 + 0,09×5 + 0 + 0,1×7,05) = −(2,25 + 0,08 + 0,45 + 0,705) = **−3,485**
- P(J1) = 0,35; P(J2) = **0,65**. Đề xuất **J2**.

*Xếp hạng, có vé tháng (`β_cost = 0`):*
- U(J1) = −2,190; U(J2) = −2,780.
- P(J1) = **0,643**; P(J2) = 0,357. Đề xuất **J1**.

*Hướng dẫn cho J1 (mẫu câu):*

```text
1. Đi bộ 108 m (khoảng 1 phút) đến trạm A.
2. Lên xe buýt tuyến 04, xuống tại trạm B. Nhớ quẹt xuống để được hoàn phần tiền đã giữ.
3. Chuyển sang metro tuyến 2A tại B, xuống tại trạm D.
4. Đi bộ khoảng 300 m (khoảng 4 phút) đến nơi cần đến.
Tổng khoảng 28 phút, cước 19.150đ, 1 lần chuyển.
```

---

## 7. Phần F: sinh câu giải thích ("Vì sao đề xuất")

### Ý tưởng

Vì U là tổng **tuyến tính**, đóng góp của từng yếu tố là chính xác: `đóng góp = β × giá trị`. Không cần phương pháp xấp xỉ nào. So cách xếp hạng 1 với cách xếp hạng 2, chọn hai yếu tố có chênh lệch lớn nhất, đổ vào mẫu câu.

### Bài F1. Viết câu giải thích

**Đề.** Với khách cân bằng ở bài E3, B xếp hạng 1, A xếp hạng 3 (A đứng ngay sau C, nhưng hãy so B với A để dễ thấy). Viết câu "vì sao đề xuất B".

**Lời giải.**
1. Đóng góp của A: thời gian 1,10; chờ 0,40; đi bộ 0,54; chuyển 0,50; cước 1,915.
2. Đóng góp của B: thời gian 2,25; chờ 0,24; đi bộ 0,18; chuyển 0,00; cước 0,705.
3. Chênh lệch (A trừ B, dương là A khó chịu hơn): thời gian −1,15; chờ +0,16; đi bộ +0,36; chuyển +0,50; cước **+1,21**.
4. Hai yếu tố lệch nhất theo lợi cho B: **cước** (+1,21) và **chuyển** (+0,50). Số thật để đưa vào câu: rẻ hơn `19,15 − 7,05 = 12,10` nghìn tức **12.100 đồng**; ít hơn **1 lần chuyển**. Điểm trừ của B là chậm hơn `45 − 22 =` **23 phút**.

**Câu sinh ra (mẫu):** "Đề xuất B: rẻ hơn 12.100đ và ít hơn 1 lần chuyển so với A, nhưng chậm hơn khoảng 23 phút."

**Bài học:** mọi con số trong câu đến từ kết quả tính, không tự nghĩ. Đó là lý do không cần LLM và câu không thể bịa số.

---

## 8. Phần G: kiểm chứng RAPTOR bằng vét cạn

### 8.1 Vì sao cần

RAPTOR dễ cài sai (xem bài C4). Cách chứng minh đúng mà không cần tin lời tác giả: viết một bộ **vét cạn** chỉ dùng trong test, liệt kê mọi cách đi trên mạng nhỏ, rồi so với kết quả RAPTOR. Hai bên phải cho **cùng tập Pareto**.

### Bài G1. Vét cạn mạng ở bài C1

**Đề.** Liệt kê mọi cách đi từ A đến D trong mạng bài C1 (khách tới A lúc 07:00), kể cả cách đi chờ chuyến muộn hơn.

**Lời giải.** Thử mọi chuỗi chuyến:

| Cách | Chuỗi | Đến D | Thời gian | Cước | Chuyển |
|---|---|---|---|---|---|
| a | R3 thẳng | 07:45 | 45 | 7.050 | 0 |
| b | R1 T1 (đến B 07:10), M1 (07:12) | 07:22 | 22 | 19.150 | 1 |
| c | R1 T1 (đến B 07:10), M2 (07:32) | 07:42 | 42 | 19.150 | 1 |
| d | R1 T2 (đến B 07:25; M1 07:12 đã lỡ), M2 (07:32) | 07:42 | 42 | 19.150 | 1 |

(Cách R1 T2 chỉ bắt được M2 vì đến B lúc 07:25 sau khi M1 đã đi.)

Lọc Pareto: c và d bị **b** thắng (b nhanh hơn, cước và chuyển bằng nhau). Còn a và b.

**Đối chiếu:** RAPTOR cho J2 = a (vòng 1) và J1 = b (vòng 2). **Khớp.** Hai cách đi c, d đều đến sau b nên RAPTOR không cần liệt kê chúng.

### Cách làm trong test (cho task code)

1. Tạo mạng ngẫu nhiên nhỏ (khoảng 6 đến 8 trạm, 3 đến 4 tuyến, vài chuyến mỗi tuyến) với hạt giống cố định.
2. Chạy RAPTOR và bộ vét cạn với `maxTransfers` từ 0 đến 3.
3. Khẳng định: cùng tập Pareto (so theo giờ đến và số chuyến, bỏ qua thứ tự). Lặp trên hàng trăm mạng ngẫu nhiên.
4. Bộ vét cạn **không** vào production.

---

## 9. Phần H: đánh giá chất lượng xếp hạng bằng số đo

### 9.1 Khái niệm

Khi chưa có khách thật, đánh giá bằng **thí nghiệm mô phỏng có kiểm soát**: tạo vài nhóm khách tổng hợp với hệ số "thật" ẩn, sinh nhiều truy vấn, cho "khách" chọn theo mô hình, rồi xem bộ xếp hạng đoán trúng đến đâu. Ba số đo:

- **Top-1:** tỷ lệ truy vấn mà cách đi xếp hạng 1 trùng cách khách chọn.
- **MRR** (mean reciprocal rank): trung bình của `1 ÷ hạng` của cách khách chọn.
- **NDCG@3:** như điểm thưởng giảm dần theo hạng: `1 ÷ log₂(hạng + 1)` nếu hạng ≤ 3, ngược lại 0. Với một đáp án đúng duy nhất, NDCG@3 của một truy vấn bằng đúng giá trị này.

### Bài H1. Tính số đo

**Đề.** Năm truy vấn, hạng mà bộ xếp hạng gán cho cách khách **thực sự chọn** là: 1, 2, 1, 3, 5. Tính Top-1, MRR, NDCG@3.

**Lời giải.**
- **Top-1** = số truy vấn hạng 1 ÷ 5 = 2 ÷ 5 = **0,40**.
- **MRR** = (1 + 1/2 + 1 + 1/3 + 1/5) ÷ 5 = 3,0333 ÷ 5 = **0,607**.
- **NDCG@3:** hạng 1 → 1,000; hạng 2 → `1 ÷ log₂3` = 0,631; hạng 1 → 1,000; hạng 3 → `1 ÷ log₂4` = 0,500; hạng 5 → 0 (ngoài top 3). Trung bình = (1,000 + 0,631 + 1,000 + 0,500 + 0) ÷ 5 = **0,626**.

### Điều phải nói trung thực khi báo cáo

Nếu bộ xếp hạng đề xuất hơn hai cơ sở ("luôn nhanh nhất", "luôn rẻ nhất") trên **cùng** các truy vấn, kết luận chỉ là: *cá nhân hóa có ích **nếu** giả định về hành vi đúng.* Nó **không** chứng minh giả định đúng với người Hà Nội, vì khách ở đây là mô phỏng. Nói ra điều này trước khi hội đồng hỏi sẽ được điểm trung thực.

---

## 10. Câu hỏi bảo vệ thường gặp và gợi ý trả lời

| Câu hỏi | Gợi ý trả lời |
|---|---|
| AI nằm ở đâu? | Ở bước xếp hạng cá nhân hóa: mô hình lựa chọn rời rạc. Tìm đường là thuật toán đồ thị tất định, không phải AI |
| Sao không dùng deep learning? | Chưa có dữ liệu hành vi thật để học. Mô hình lựa chọn rời rạc là chuẩn của ngành, giải thích được từng yếu tố, chạy tốt khi hệ số lấy từ văn liệu. Có lộ trình nâng cấp lên xếp hạng học từ dữ liệu khi có đủ lượt chọn |
| Dữ liệu đâu? | Mạng lưới là dữ liệu demo của dự án; hệ số lấy từ văn liệu; hành vi chọn trong đánh giá là mô phỏng có kiểm soát. Nói thẳng, không giấu |
| Làm sao biết RAPTOR đúng? | Có bộ vét cạn trong test cho cùng tập Pareto trên hàng trăm mạng ngẫu nhiên (mục 8) |
| AI có thể ghi sai tiền không? | Không. Cước chỉ do `FareCalculator` tính, AI chỉ nhận cước làm đặc trưng và chỉ trả điểm xếp hạng. Xem gợi ý không tạo dòng sổ cái nào |
| Sao dùng 500 m rồi 1.000 m? | 500 m là khoảng đi bộ tối đa theo QCVN 01:2021/BXD mục 2.9.3.3; 1.000 m là mở rộng vận hành của UniPass khi 500 m không có trạm, và có nhãn "xa hơn 500 m" |
| Sao chỉ 7 trạm? | Đủ để có lựa chọn mà thuật toán vẫn nhanh và kết quả không rối |
| Thời gian có chính xác không? | Không: là ước tính từ tốc độ và giãn cách, luôn ghi "khoảng". Cước và cự ly là số nguyên chính xác |
| Mô hình sai thì sao? | Có trang quản trị mô hình AI cho đội kỹ thuật: xem trạng thái, tắt khẩn cấp có lý do và dấu vết; tắt thì dùng xếp hạng mặc định trong Java |
| Hai khách khác nhau có cùng kết quả không? | Không, và đó là điều mong muốn: ví thấp ưu tiên rẻ, đi gấp ưu tiên nhanh, có vé tháng bỏ qua cước (bài E3) |

---

## 11. Lỗi thường gặp khi cài đặt

| Lỗi | Hậu quả | Cách tránh |
|---|---|---|
| Lên chuyến mà giờ chuyến **sớm hơn** giờ khách đến trạm (bài C4) | Giờ đến sai hàng chục phút | Điều kiện "chuyến rời trạm **không trước** giờ đến" |
| Đếm đi bộ chuyển như một lần lên xe | Số lần chuyển sai | Chỉ đếm số lần lên xe là số vòng |
| So sánh cự ly số thực với 500 (bài A6) | Kết quả biên lệch giữa hai máy | Làm tròn mét trước, rồi so sánh |
| Điều kiện chọn bán kính phụ thuộc thời gian chạy | Test lúc đạt lúc không | Quy tắc chỉ phụ thuộc dữ liệu |
| Cộng cước bằng số thực | Sai số, vi phạm luật tiền số nguyên | Cước từ `FareCalculator` ở dạng nguyên; tổng là phép cộng số nguyên |
| Làm tròn cước điện tử lên 1.000 | Lệch số đã khóa | Chỉ tiền mặt làm tròn lên (bài B5) |
| Tính lại cước ở Python | Hai bản cước lệch nhau | Python chỉ nhận đặc trưng, không tính tiền |
| Hai bản xếp hạng (Java, Python) cho thứ hạng khác nhau | Kết quả đổi theo việc FastAPI có chạy hay không | Test đối chiếu chéo với cùng vector đặc trưng |
| Bỏ lọc Pareto mà chỉ lấy vài cách đầu | Mất cách rẻ hoặc cách ít chuyển | Lọc Pareto trước khi xếp hạng |
| Hiển thị số tiền giữ là cước | Khách hoảng khi số dư tạm giảm | Hiển thị cước thực đi, nhắc quẹt xuống |

---

## 12. Bảng công thức tóm tắt

| Việc | Công thức | Ghi chú |
|---|---|---|
| Khoảng cách | Haversine, `R = 6.371.000 m` | Làm tròn mét |
| Đi bộ | phút = mét ÷ 80, làm tròn thường | Ước tính |
| Bán kính | 500 m, nếu không có thì 1.000 m, tối đa 7 trạm | Không có điều kiện thời gian |
| Cước điện tử | `(giá_mở_cửa × 1000 + mét × giá_km) ÷ 1000`, cắt phần dưới 1 đồng | Bus 3.000 + 450/km; metro 8.000 + 850/km |
| Cước tiền mặt | làm tròn lên bội của 1.000 | Chỉ tiền mặt |
| RAPTOR | Vòng k = k lần lên xe | Chuyến phải rời trạm không trước giờ đến |
| Pareto | X thắng Y: tốt hơn hoặc bằng mọi tiêu chí, hơn hẳn ít nhất một | Ba tiêu chí: thời gian, cước, chuyển |
| Độ hữu dụng | `U = −(β·x)` cộng các yếu tố | Hệ số lấy từ văn liệu |
| Xác suất | `P_j = e^{U_j} / Σ e^{U_k}`; hai phương án: `1/(1+e^{−hiệu})` | Chỉ hiệu U quyết định |
| Top-1, MRR, NDCG@3 | mục 9 | Chỉ dùng với dữ liệu mô phỏng, nói rõ |

---

## 13. Liên hệ với mã sẽ viết

| Thuật toán | Lớp dự kiến (tài liệu `04` mục 7.2 và `05` mục 5) |
|---|---|
| Haversine, tìm trạm gần | `NearestStopFinder` (hàm thuần) |
| RAPTOR, Pareto | `JourneyPlanner` (hàm thuần, đặt cạnh `FareCalculator`) |
| Cước | `FareCalculator` (có sẵn, không sửa) |
| Độ hữu dụng mặc định | `JourneyUtilityCalculator` (hệ số đọc từ cấu hình) |
| Xếp hạng có giải thích (tùy chọn) | FastAPI `/journeys/rank` |
| Câu giải thích và hướng dẫn | `JourneyExplainer`, `JourneyGuideBuilder` |
| Kiểm chứng | bộ vét cạn trong test, không vào production |

Mọi lớp "hàm thuần" không gọi cơ sở dữ liệu, không đọc đồng hồ, không dùng số thực cho tiền, nên kiểm thử được mà không cần khởi động Spring.

---

## 14. Tài liệu tham khảo

Đầy đủ ở `04-huong-dan-ai-goi-y-hanh-trinh.md` mục 5.5. Những nguồn dùng trực tiếp trong bài này:

1. Delling, Pajor, Werneck (2015), *Round-Based Public Transit Routing*, Transportation Science 49(3): RAPTOR.
2. Dibbelt, Pajor, Strasser, Wagner (2013, 2018): Connection Scan Algorithm (phương án thay thế).
3. Ben-Akiva, Lerman (1985), *Discrete Choice Analysis*: mô hình lựa chọn rời rạc (trích theo trí nhớ, tra lại trước khi đưa vào báo cáo).
4. QCVN 01:2021/BXD, mục 2.9.3.3: khoảng cách đi bộ tối đa 500 m tới ga, bến (đã đối chiếu văn bản gốc).
5. Hướng dẫn thiết kế giao thông công cộng của NZ Transport Agency Waka Kotahi, bảng vùng đi bộ: 400 m = 5 phút, 800 m = 10 phút, 1.200 m = 15 phút, tức 80 m/phút (chưa mở được văn bản trong phiên kiểm tra; đọc lại trước khi trích số trang).

### Nguồn cho mô hình xếp hạng (mô hình logit nhiều lựa chọn, MNL) và phần đánh giá

Phân loại: **[A]** đã xác nhận thông tin xuất bản (tác giả, năm, nơi đăng, DOI hoặc trang) qua tìm kiếm trong phiên này, **chưa đọc toàn văn**; **[B]** trích theo kiến thức chung, chưa xác nhận trong phiên.

6. **[A]** McFadden, D. (1974). *Conditional logit analysis of qualitative choice behavior*. Trong P. Zarembka (chủ biên), *Frontiers in Econometrics*, Academic Press, tr. 105–142. Bản lưu: [escholarship.org/uc/item/0p99072q](https://escholarship.org/uc/item/0p99072q) (bản in lại của IURD ghi năm 1973) và [danh mục của McFadden tại Berkeley](https://eml.berkeley.edu/~mcfadden/dlmcv10.html). Dùng cho: nguồn gốc mô hình softmax trên độ hữu dụng (`05` mục 3A.1).
7. **[A]** McFadden, D. (2001). *Economic Choices* (bài giảng Nobel 8/12/2000). American Economic Review 91(3), 351–378. Toàn văn: [eml.berkeley.edu/~mcfadden/nobel/final-nobel.pdf](https://eml.berkeley.edu/~mcfadden/nobel/final-nobel.pdf). Bài nói rõ mô hình ban đầu gọi là conditional logit, nay thường gọi là MNL. Số trang trên tạp chí là theo một trích dẫn, đối chiếu lại.
8. **[A]** Train, K. (2009). *Discrete Choice Methods with Simulation*, ấn bản 2, Cambridge University Press. Các chương cho phép tải cá nhân để học: [eml.berkeley.edu/books/choice2.html](https://eml.berkeley.edu/books/choice2.html). Dùng cho: ước lượng bằng cực đại hợp lý (`05` mục 3A.7), tính chất IIA (chương 3).
9. **[A]** Ben-Akiva, M., Lerman, S. (1985). *Discrete Choice Analysis: Theory and Application to Travel Demand*. MIT Press, ISBN 9780262022170. Số trang trong các nguồn không thống nhất (khoảng 390 đến 412), không ghi số trang khi chưa cầm sách.
10. **[A]** Debreu, G. (1960). Bài điểm sách *Individual Choice Behavior* của Luce. American Economic Review 50, 186–188. Là nguồn của phản biện "bản sao gần giống" (ví dụ xe buýt đỏ, xe buýt xanh sau này) đối với tính chất độc lập với phương án không liên quan (IIA). Lưu ý: ví dụ gốc của Debreu dùng bản nhạc, không dùng xe buýt; "xe buýt đỏ/xanh" là cách kể lại của các tài liệu sau. Luce, R. D. (1959), *Individual Choice Behavior: A Theoretical Analysis*, Wiley **[B]**. Dùng cho: giới hạn IIA ở `05` mục 3A.10 và câu hỏi bảo vệ.
11. **[A]** Wardman, M. (2004). *Public transport values of time*. Transport Policy 11(4), 363–377, DOI 10.1016/j.tranpol.2004.05.001. Bản tác giả: [eprints.whiterose.ac.uk/id/eprint/3393](https://eprints.whiterose.ac.uk/id/eprint/3393/). Tổng hợp (meta-analysis) bằng chứng của Anh về giá trị thời gian đi bộ, chờ so với thời gian trên xe; kết luận có nhắc quy ước "đi bộ, chờ nặng gấp đôi trên xe" còn bị thách thức. Dùng làm **cơ sở để đối chiếu** hệ số β ở `05` mục 3A.2, không phải nguồn của số cụ thể; số cuối cùng ghi vào SPECS sau khi đọc bài gốc. Số liệu của một nước khác (Anh) không mặc nhiên đúng cho Hà Nội, nói rõ khi bảo vệ.
12. **[A]** Järvelin, K., Kekäläinen, J. (2002). *Cumulated gain-based evaluation of IR techniques*. ACM Transactions on Information Systems 20(4), 422–446, DOI 10.1145/582415.582418. Nguồn của NDCG (mục 9 của bài này).
13. **[A]** Voorhees, E. M. (1999). *The TREC-8 Question Answering Track Report*. Trong *Proceedings of the 8th Text REtrieval Conference (TREC-8)*, tr. 77–82 (NIST ghi năm 2000, nên năm khác nhau tùy nguồn). Trang NIST: [nist.gov/publications/trec-8-question-answering-track-report](https://www.nist.gov/publications/trec-8-question-answering-track-report). Nguồn thường được trích cho MRR (nghịch đảo thứ hạng của đáp án đúng đầu tiên, 0 nếu không có).
14. **[A]** Kung, H. T., Luccio, F., Preparata, F. P. (1975). *On finding the maxima of a set of vectors*. Journal of the ACM 22(4), 469–476, DOI 10.1145/321906.321910. Nguồn của bài toán tìm tập không bị trội (Pareto) ở mục 5.
15. **[A]** Burges, C. J. C. (2010). *From RankNet to LambdaRank to LambdaMART: An Overview*. MSR-TR-2010-82, [trang Microsoft Research](https://www.microsoft.com/en-us/research/?p=159784). Chỉ để nói "hướng học xếp hạng khi có dữ liệu thật, chưa dùng trong bản giao"; không dùng cho công thức nào trong tài liệu này.
16. **[B]** Sinnott, R. W. (1984). *Virtues of the Haversine*. Sky and Telescope 68(2), 159. Công thức haversine có từ trước Sinnott; chỉ có nguồn thứ cấp trong phiên này, ví dụ [movable-type.co.uk/scripts/gis-faq-5.1.html](https://movable-type.co.uk/scripts/gis-faq-5.1.html). Dùng khi cần một dẫn chiếu cho mục 2.

Ghi chú về RAPTOR (mục 1): thông tin xuất bản của Delling, Pajor, Werneck (2015) đã đối chiếu qua RePEc ([ideas.repec.org](https://ideas.repec.org/a/inm/ortrsc/v49y2015i3p591-604.html)): Transportation Science 49(3), 591–604. Số DOI 10.1287/trsc.2014.0534 **chưa thấy** trong kết quả tìm kiếm của phiên này; kiểm tra lại trên trang nhà xuất bản INFORMS trước khi ghi vào báo cáo. Bản hội nghị đầu tiên: ALENEX 2012, tr. 130–140.

### Cách dùng danh mục này

- Mọi nguồn loại **[A]** mới xác nhận *thông tin xuất bản*, chưa xác nhận *nội dung cụ thể* nào được dùng. Trước khi đưa vào báo cáo, mở **bài gốc** của từng nguồn và ghi đúng trang; không trích theo bản tóm tắt.
- Hệ số β, tốc độ đi bộ 80 m/phút, ngưỡng 500 m **không** lấy trực tiếp từ nguồn nào ở trên ngoài QCVN 01:2021/BXD mục 2.9.3.3 (đã đối chiếu). Phần còn lại là tham số cấu hình của dự án, nguồn chỉ để đối chiếu mức độ hợp lý.
