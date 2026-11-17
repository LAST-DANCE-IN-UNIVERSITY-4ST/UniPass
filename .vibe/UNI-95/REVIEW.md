# REVIEW — UNI-95: phần AI "Gợi ý hành trình" (UNI-91, Kiên) đối chiếu docs UNI-85

Người review: Claude (UniBot), 17/11/2026. Người nhận: Kiên.
Đọc: `.vibe/UNI-91/SPECS.md`, docs `docs/specs/architecture/04`, `05`, `06`, mã backend của UNI-91, mẫu `.env`. Không đọc frontend (trừ `journeyText.ts`).
Cách kiểm: ba file test chạy trên mã thật, không sửa mã production (xem mục 6). Kết quả đầy đủ ở `TEST.md`.

## 1. Tóm tắt (đọc mục này trước)

**Nền tảng tốt.** Cước đúng số đã khóa (8.595, 18.625, 4.000), toàn số nguyên, một công thức, không ghi sổ cái, hệ số đọc từ cấu hình. 35 trên 42 ca test từ bài tập docs đạt, kể cả cước B1–B6, Pareto D1, nhiều bước RAPTOR C1–C3 và số học softmax E1–E5, H1.

**Bảy ca đỏ, gom thành bốn việc Kiên nên xem:**

| # | Mức | Việc | Bằng chứng ngắn |
|---|---|---|---|
| F1 | **Major** (lỗi mã, đã tái hiện nhỏ nhất) | `JourneyPlanner.plan` bỏ nhầm hành trình tốt hơn vì chữ ký trùng | Vét cạn 300 mạng: 23 lượt lệch, sửa tạm một dòng thì về 0. Ca nhỏ: kỳ vọng 10 phút, mã trả 12 |
| F2 | **Major** (hạn chế thiết kế, ảnh hưởng thứ hạng khách thấy) | Planner chỉ giữ một nhãn "đến sớm nhất" mỗi trạm nên mặt "cước" của Pareto gần như vô tác dụng | 19/141 mạng thiếu một hành trình rẻ hơn; ví dụ thật bên dưới |
| F3 | Medium (quyết định hệ số, cần người duyệt) | Mức "Nhanh nhất" và người có vé thời gian chưa ưu tiên thời gian | Bài E3: docs chọn A, mã chọn B (B chậm hơn 17 phút) |
| F4 | Low (docs, không phải mã) | Docs 06 làm tròn khác Q23 (A2, A3, A4) và C2 vượt bán kính 200 m | 1.420 so với 1.421; 396 so với 397; 727 so với 728 |

Ngoài ra: docs hứa softmax, đóng góp từng yếu tố, câu giải thích theo mô hình và đánh giá Top-1, MRR, NDCG, mã chưa có (F5, đã ghi "designed, not built" ở Q2). Review đầu phiên có một câu sai, đã đính chính ở mục 7.

## 2. Kết quả từng bài tập docs 06

Khớp = kỳ vọng docs đúng với mã. Lệch = mã và docs khác nhau. Không áp dụng = bài không có nghĩa với thiết kế của mã.

| Bài | Nội dung | Kết quả | Ghi chú |
|---|---|---|---|
| A1, A5, A6 | khoảng cách bắc nam, hai trạm cùng khoảng cách, biên 500 m | Khớp | |
| A2, A3, A4 | khoảng cách tổng quát, bảy trạm, quét 1.000 m | **Lệch 1 m** | mã làm tròn xuống (Q23), docs làm tròn thường. Xem F4 |
| B1 đến B6 | cước bus, metro, 8.595 và 18.625, 4.055, 3.450 và 4.000, 19.150 | Khớp | |
| C1, G1, D3 | mạng ba tuyến A→D | Khớp (phần không phụ thuộc lịch) | J1 cước 19.150, 1 chuyển; J2 cước 7.050, 0 chuyển; Pareto giữ cả hai. Giờ cụ thể không áp dụng (mã dùng giãn cách) |
| C2 | chuyển tuyến đi bộ 300 m | Khớp ở bán kính 300 m; **không tìm thấy ở cấu hình 200 m** | Q5 của UNI-91 chỉ nối trạm ≤ 200 m. Xem F4 |
| C3 | `maxTransfers` 2 và 1 | Khớp | |
| C4 | lỡ chuyến | Không áp dụng | mã dùng giãn cách, không có lịch từng chuyến |
| C5 | tư duy | Không có ca | |
| D1, D2 | lọc Pareto bảy cách, hai cách giống hệt | Khớp theo Q5 A | mã gộp P3 vào P2 (UNI-91 1.14). Docs D2 nói sản phẩm nên gộp cách trùng hoàn toàn, mã gộp cả khi khác tuyến: chấp nhận được, nên ghi |
| E1 đến E5, F1, H1 | softmax, câu giải thích, Top-1, MRR, NDCG | Số học docs đúng (kiểm bằng bộ tính trong test) | Mã chưa có phần này. Xem F5 |
| E3M | bốn loại khách E3 qua `JourneyScoreCalculator` thật | **Lệch 2 trên 4** | Xem F3 |
| G2 | vét cạn 300 mạng, thời gian nhanh nhất theo số lần lên xe | **Lệch** | Xem F1 |
| G3 | vét cạn, thêm chiều cước | Mọi hành trình của planner có thật; nhưng thiếu hành trình rẻ hơn ở 19/141 mạng | Xem F2 |

## 3. Điểm tốt nên giữ

| # | Điểm tốt | Căn cứ |
|---|---|---|
| 1 | Tách đúng hai tầng: tìm đường và tính cước tất định; chỉ phần xếp hạng là "AI". AI không ghi tiền | `JourneyScoreCalculator` chỉ trả `long` điểm. Mọi hành trình trong vét cạn đều tồn tại (G3 `unsound = 0`) |
| 2 | Cước một công thức, toàn số nguyên, khớp số khóa | B1–B6 đạt; service gọi `FareService`, không bản sao |
| 3 | Ring 1 gọi đúng `Ring1WaiverCalculator` (cả điểm lên và xuống) | UNI-91 Q12 |
| 4 | Điểm xếp hạng là số nguyên micro-phút, có test tràn số | `JourneyScoreCalculatorTest` U22 |
| 5 | Cá nhân hóa đặt ở dữ liệu vào: có vé hoặc Ring 1 thì cước chặng bằng 0; ví thấp nhân 1,5 | khớp docs 05 §3A.3 về cách làm |
| 6 | Xem gợi ý không ghi sổ cái, thêm hàm đọc-chỉ cho vé thay vì dùng `isUsable` (có tác dụng phụ) | Q21 |
| 7 | 23 tham số đọc từ cấu hình, không có giá trị mặc định. Mẫu `.env` khớp từng Answer Q5, Q6, Q9, Q13, Q15, Q16, Q18 | đã đối chiếu với mẫu `.env` |
| 8 | Không lưu toạ độ người dùng; log chỉ ghi loại điểm và số lượng | `recommend` |
| 9 | Câu hướng dẫn sinh từ mẫu, nhắc quẹt xuống sau chặng bus | `JourneyGuideBuilder`; khớp docs 04 §7.4 |
| 10 | Quy trình rõ: mỗi đổi hướng đều có Q, dùng lại `GpsStopMatcher.haversineMetres` thay vì viết lại | SPECS Q23 |
| 11 | Đã có test vét cạn U11 (mạng cố định). Đây là nền tốt để mở rộng, xem F1 | `JourneyPlannerTest.agreesWithEnumeration` |

## 4. Phát hiện cần Kiên đánh giá và sửa

### F1 (Major): hai điểm đến khác nhau cho cùng chữ ký, `plan()` giữ cái đến trước thay vì cái nhanh nhất

**Vị trí:** `JourneyPlanner.plan` (vòng lặp `seen.add(signature(journey))`) và `signature`.

**Nguyên nhân:** `mergeFinalWalks` gộp "đi bộ sang trạm bên cạnh" với "đi bộ tới đích" thành một chặng bắt đầu từ trạm xuống xe. Sau khi gộp, hai điểm đến khác nhau (trạm xuống xe và trạm bên cạnh) có cùng chuỗi chặng, nên cùng `signature` (chữ ký chỉ gồm loại chặng, trạm và tuyến, không có phút). Hành trình đến sau bị loại, dù nhanh hơn. Thứ tự do danh sách điểm đến quyết định.

**Tình huống thực tế để đánh giá.** Khách đứng gần ga B. Quanh điểm đến có hai trạm: C (đi bộ 3 phút tới đích, nối với B bằng đoạn đi bộ 100 m) và chính B (đi bộ 2 phút tới đích). Danh sách điểm đến xếp C trước B. Có một tuyến bus A→B.
- Đi đúng ý: xuống B, đi bộ thẳng tới đích: 5 phút chờ + 3 phút trên xe + 2 phút đi bộ = **10 phút**.
- Mã làm: xuống B, đi bộ sang C (1 phút), rồi từ C tới đích (3 phút): **12 phút**, và hiển thị đoạn đi bộ dài hơn cho khách. Hành trình 10 phút bị loại vì trùng chữ ký.

**Phạm vi ảnh hưởng.** Vét cạn 300 mạng, hạt giống 95000 đến 95299 (95000 + số thứ tự mạng), mạng dùng điểm đi và đến là toạ độ thật qua `NearbyStopFinder`: planner chậm hơn vét cạn ở **23 lượt** (mạng × `maxTransfers` từ 0 đến 3). Sửa tạm một dòng (thêm `totalMinutes` vào chữ ký) thì còn **0 lượt**. Trong dữ liệu thật điều này xảy ra khi một trạm xuống xe có trạm lân cận ≤ 200 m và cả hai đều nằm trong 7 trạm gần điểm đến, tức là khu trung tâm (đúng khu hay demo).

**Ca tái hiện nhỏ nhất** (dán vào `JourneyPlannerTest`; dùng helper `stop`, `bus`, `at`, `WALK` có sẵn trong file đó; hiện **đỏ**: mã trả `[12]`):

```java
@Test
@DisplayName("two end stops reached by the same ride: the direct end stop (2 min walk) must not be dropped for the one reached by a link and a walk")
void sameAlightingStopTwoEndStops() {
    // B and C are 0.0009 deg apart (100 m), linked. One bus A to B, 1,000 m: wait 5 + ride 3 = 8 minutes.
    JourneyNetwork network = JourneyNetwork.of(List.of(stop(1, 21.0000), stop(2, 21.0500), stop(3, 21.0509)),
            List.of(bus(1, 1, 0, 2, 1000)), 200, WALK);
    List<RawJourney> found = JourneyPlanner.plan(network, new PlannerParams(0, 18, 35, 10, 6), List.of(at(1, 0, 0)),
            List.of(new NearbyStop(3, "S3", 240, 3), new NearbyStop(2, "S2", 160, 2)));
    assertThat(found).extracting(RawJourney::totalMinutes).contains(10);
}
```

**Cách sửa gợi ý:** với cùng chữ ký giữ hành trình có `totalMinutes` nhỏ nhất (không chỉ cái gặp trước). Cách thứ hai: chữ ký thêm `totalMinutes`, rồi để lọc Pareto bỏ cái chậm hơn. Cách đầu sạch hơn vì không đẩy hành trình thừa sang bước sau.

**Prompt gợi ý cho Kiên:**

```text
UniBot <jira-key> sửa JourneyPlanner.plan: hai điểm đến khác nhau có thể cho cùng signature sau mergeFinalWalks, và vòng lặp seen.add(signature(journey)) giữ hành trình gặp trước chứ không phải hành trình có totalMinutes nhỏ nhất. Ví dụ: một tuyến bus A→B, trạm C cách B 100 m (có liên kết chuyển tuyến), điểm đến có hai trạm C (đi bộ 3 phút) và B (đi bộ 2 phút) theo thứ tự [C, B]: kỳ vọng hành trình 10 phút (chờ 5 + xe 3 + đi bộ 2), hiện trả 12 phút. Yêu cầu: với mỗi signature giữ hành trình có totalMinutes nhỏ nhất; không đổi spec UNI-91; không đổi kỳ vọng của test cũ. Thêm test hồi quy là test sameAlightingStopTwoEndStops (trong review UNI-95). Sau khi sửa chạy lại JourneyPlannerTest, JourneyParetoFilterTest, JourneyRecommendationScenarioTest. Mở rộng test vét cạn U11 từ mạng cố định sang nhiều mạng ngẫu nhiên có hạt giống cố định (docs 06 mục 8): so thời gian nhanh nhất theo số lần lên xe giữa planner và bộ liệt kê mọi chuỗi chặng, điểm đi và đến là toạ độ thật qua NearbyStopFinder (không dùng khoảng cách đi bộ ngẫu nhiên vì sẽ vi phạm bất đẳng thức tam giác).
```

### F2 (Major): Pareto theo cước gần như không tác dụng, khách không thấy phương án rẻ hơn

**Vị trí:** `JourneyPlanner.scanRoute` (mỗi trạm, mỗi vòng chỉ giữ nhãn có `arrival` nhỏ nhất) và `JourneyRecommendationServiceImpl.rank` (Pareto chạy sau, trên tập đã bị thu hẹp).

**Nguyên nhân:** docs 04 §8 bước 3 viết "tính cước sau khi có hành trình, rồi lọc Pareto theo (thời gian, cước, chuyển tuyến)". Tập hành trình đó đã bị planner cắt theo một tiêu chí (thời gian), nên các hành trình cùng số lần lên xe nhưng chậm hơn và rẻ hơn không bao giờ tới được bước Pareto. Chỉ hành trình khác số lần lên xe hoặc khác trạm xuống mới có thể còn lại để so cước.

**Tình huống thực tế để đánh giá** (mạng hạt giống 95016 của bộ vét cạn, không phải ví dụ bịa):
- Khách xuất phát gần trạm S1, đến gần trạm S6. Cùng 0 lần chuyển có hai cách:
  - **Metro** R3: 15 phút, cước **9.955 đ**.
  - **Xe buýt** R1: 22 phút, cước **4.260 đ**.
- Planner chỉ trả metro, vì metro đến S6 sớm hơn. Xe buýt không bao giờ tới bước xếp hạng.
- Tính tay theo hệ số UNI-91 Q13 (mức Cân bằng): metro khoảng 65 phút quy đổi, xe buýt khoảng 52 phút quy đổi. **Nếu xe buýt được đưa vào, chính nó là "Gợi ý cho bạn" ở mức Cân bằng**, và cả người chọn Tiết kiệm hay ví thấp. Hiện tại khách chỉ thấy metro đắt gấp hơn hai lần.
- Hệ quả khác: bộ lọc Pareto "ba mặt" ở UNI-91 1.14 thực chất chỉ còn hai mặt (thời gian, số lần chuyển).

**Phạm vi:** vét cạn 300 mạng, tính bằng Pareto ba mặt: ở `maxTransfers = 2` có **19/141 mạng** (khoảng 13%) thiếu một hành trình Pareto theo cước. Sau khi sửa tạm F1 con số còn **16/141** (khoảng 11%): lỗi F2 độc lập với F1. Mọi hành trình planner trả có thật trong vét cạn (không có hành trình sai).

**Hướng sửa gợi ý (Kiên chọn):**
- A. Mỗi trạm, mỗi vòng giữ một tập nhãn không bị thắng theo (thời gian, cước) thay vì một nhãn. Đúng tinh thần McRAPTOR ở docs 04 §5.1. Tốn công hơn, thêm cước vào nhãn.
- B. Giữ planner nhưng chạy thêm một lượt "rẻ nhất" cho mỗi vòng (một nhãn thứ hai theo cước). Ít thay đổi, bắt được trường hợp bus so với metro.
- C. Không sửa, ghi giới hạn vào báo cáo: "planner tối ưu thời gian; cước chỉ dùng để xếp hạng". Phải sửa lời trong SPECS 1.14 (nói "lọc Pareto ba mặt").

A hoặc B đụng spec nên cần người duyệt: đây là quyết định của Kiên và của người phụ trách tuyến.

**Prompt gợi ý cho Kiên:**

```text
UniBot <jira-key> JourneyPlanner chỉ giữ một nhãn đến sớm nhất mỗi trạm mỗi vòng nên bộ lọc Pareto theo cước (SPECS UNI-91 1.14) gần như không tác dụng. Bằng chứng: vét cạn 300 mạng ngẫu nhiên (hạt giống 95000 + n), ở maxTransfers 2 có 16 đến 19 trên 141 mạng thiếu ít nhất một hành trình không bị thắng theo (thời gian, cước, số chuyển). Ví dụ có thật: mạng hạt giống 95016, điểm đi gần S1 và điểm đến gần S6, cùng 0 chuyển: metro R3 15 phút 9.955 đ và bus R1 22 phút 4.260 đ; hiện chỉ có metro. Hỏi tôi chọn A (nhãn Pareto theo thời gian và cước mỗi trạm mỗi vòng), B (thêm một nhãn rẻ nhất mỗi vòng) hay C (giữ nguyên, sửa lời SPECS 1.14) trước khi viết mã. Sau khi chọn A hoặc B: thêm test vét cạn ngẫu nhiên so tập Pareto (thời gian, cước, số chuyển) giữa planner và bộ liệt kê, 300 mạng, hạt giống cố định, kỳ vọng planner không thiếu hành trình nào trong tập Pareto của bộ liệt kê. Cước trong test lấy từ FareCalculator, không viết công thức riêng.
```

### F3 (Medium): mức "Nhanh nhất" và người có vé thời gian chưa ưu tiên thời gian

**Vị trí:** `JourneyScoreCalculator.disutility`, hệ số ở `.env` (Q13).

**Hiện tượng.** Ba mức ưu tiên chỉ nhân hệ số cước (×0,5, ×1, ×2). Hệ số thời gian giữ nguyên. Với ba hành trình của bài E3 (A: 22 phút trên xe, 1 chuyển, 19.150 đ; B: 45 phút trên xe, 0 chuyển, 7.050 đ; C: giữa hai bên), điểm của mã (phút quy đổi, càng nhỏ càng tốt):

| Loại khách | A | B | C | Mã chọn | Docs 06 E3 chọn |
|---|---|---|---|---|---|
| Cân bằng | 133,5 | 82,4 | 118,0 | B | B |
| Ví thấp | 170,8 | 96,1 | 142,5 | B | B |
| **Nhanh nhất** | 96,3 | **68,7** | 93,5 | **B** | **A** |
| **Có vé thời gian** (cước 0) | 59,0 | **55,0** | 69,0 | **B** | **A** |

**Tình huống thực tế để đánh giá.**
- Người vội đã chọn "Nhanh nhất". A đến sau 33 phút (22 trên xe, 5 chờ, 6 đi bộ), B mất 50 phút. App vẫn gợi ý B (chậm hơn 17 phút) vì B rẻ hơn 12.100 đ, và với "Nhanh nhất" 12.100 đ vẫn bằng khoảng 23 phút quy đổi. Nhãn không đúng nghĩa.
- Người có vé tháng (cước 0): A nhanh hơn 17 phút nhưng mã vẫn chọn B, vì mỗi lần chuyển bị phạt 15 phút và mỗi phút đi bộ, chờ nặng gấp đôi (6×2 + 5×2 + 15 = 37 phút cho A, so với 3×2 + 2×2 = 10 cho B). Đây có thể là đúng ý (tránh chuyển tuyến) nhưng khác docs và chưa có ai nói rõ. Q33 đã duyệt "giữ Pareto" nhưng không nói đến điểm này.

Docs 05 §3A.3 làm khác: `FAST` nhân ba **hệ số thời gian** (không nhân hệ số cước), nên cước bị lấn át.

**Việc cần quyết định (không phải lỗi mã):** thay đổi này đụng Q13, cần Kiên và người duyệt trả lời: (A) giữ nguyên, đổi nhãn "Nhanh nhất" thành "Ưu tiên thời gian ít tốn"; (B) làm `FASTEST` giảm hệ số cước mạnh hơn nhiều (ví dụ ×0,1) hoặc nhân hệ số thời gian như docs 05; (C) như B và giảm hệ số phạt chuyển tuyến cho người có vé.

**Prompt gợi ý cho Kiên:**

```text
UniBot <jira-key> xem lại hệ số xếp hạng UNI-91 Q13. Bằng chứng: bài E3 của docs 06 với hệ số thật của UNI-91 (JOURNEY_W_* trong .env.example, 1/2/2/15 phút, 3.891 micro-phút mỗi đồng): hành trình A (22 phút trên xe, 5 chờ, 6 đi bộ, 1 chuyển, 19.150 đ), B (45, 3, 2, 0, 7.050 đ), C (34, 6, 4, 1, 12.600 đ). Mức Nhanh nhất (cước ×0,5) cho B đứng đầu (68,7 so với 96,3 của A); người có vé (cước 0) cho B (55,0) hơn A (59,0). Docs 06 E3 chọn A ở cả hai. Hỏi tôi chọn A, B hay C (xem REVIEW UNI-95 F3) rồi ghi Answer vào SPECS trước khi sửa. Nếu đổi hệ số: cập nhật JourneyScoreCalculatorTest (các số lấy từ SPECS, không tính lại), .env.example, scripts/init-env.mjs, và thêm test cho hai ca trên (Nhanh nhất, có vé) với kỳ vọng "A đứng đầu".
```

### F4 (Low): docs 06 lệch với quyết định đã duyệt của UNI-91 (sửa docs, không sửa mã)

| Bài | Docs | Mã | Nguyên nhân | Việc làm |
|---|---|---|---|---|
| A2 | 1.421 m | 1.420 m | docs làm tròn thường (1.420,70), mã làm tròn xuống (Q23, `GpsStopMatcher.haversineMetres`) | sửa số trong docs 06 hoặc thêm ghi chú "làm tròn xuống theo UNI-91 Q23" |
| A3 | S5 397 m | 396 m | cùng lý do | cùng cách |
| A4 | T2 728 m | 727 m | cùng lý do | cùng cách |
| C2 | đi bộ 300 m giữa X và Y | không nối ở cấu hình 200 m | UNI-91 Q5 (QCVN 01:2021/BXD, 200 m) | đổi ví dụ C2 sang 190 m hoặc ghi chú |

Số phút đi bộ không đổi trong cả ba bài (tính tay: 17,75 → 18; 4,95 → 5; 9,09 → 9). Không ảnh hưởng người dùng. Đáng làm vì docs 06 là tài liệu "để bảo vệ": hội đồng đối chiếu số.

**Prompt gợi ý cho Kiên:**

```text
UniBot <jira-key> chỉ sửa docs: docs/specs/architecture/06-bai-tap-giai-thuat-goi-y-hanh-trinh.md. Quy tắc: cự ly Haversine làm tròn xuống (UNI-91 Q23), đổi A2 thành 1.420 m, A3 S5 thành 396 m, A4 T2 thành 727 m (phút đi bộ giữ nguyên), và bài C2 dùng khoảng cách 190 m hoặc ghi chú rằng UNI-91 Q5 chỉ nối trạm trong 200 m. Chỉ sửa chữ và số trong bài, không sửa mã. Chạy lại ba ví dụ bằng GpsStopMatcher.haversineMetres để lấy số.
```

### F5 (Low, đã ghi "designed, not built"): các phần docs có mà mã chưa có

- **Softmax và điểm 0..1**, `contrib` từng yếu tố, `utility`, `fallback`, `model.code/version` (docs 05 §3A.5b). Mã trả một `long` xếp hạng.
- **Câu "vì sao đề xuất" theo mô hình** (docs 05 §3A.8). Mã chỉ trả ba hiệu số: phút nhanh hơn, đồng rẻ hơn, chuyển ít hơn (`JourneyComparison`). Ví dụ: "nhanh hơn 2 phút" có thể được nói dù lý do thật là "ít đi bộ".
- **Đánh giá Top-1, MRR, NDCG@3 và độ nhạy ±30%** (docs 04 §10.3, 06 phần H). Chưa có số đo thật cho chương 3. Bộ tính tham chiếu trong `Uni95JourneyRankingDocsTest` cho thấy số học docs đúng (E1–E5, H1) và có thể dùng lại khi viết đánh giá.
- **FastAPI `/journeys/rank`, `tblAiModelRegistry`** (Q2).

Lưu ý khi làm softmax: các số kỳ vọng của docs 05 §3A.9 (0,576; 0,752; 0,442; 0,402) dùng hệ số minh họa (0,05 / 0,08 / 0,09 / 0,5 / 0,1) khác hệ số thật của env (1/2/2/15 phút, 3.891 micro-phút mỗi đồng). **Không thể** copy bảng đó làm kỳ vọng cho mã. Kỳ vọng phải lấy từ SPECS mới.

**Prompt gợi ý cho Kiên (nhỏ nhất, chỉ Java, không FastAPI, phương án B của docs 04):**

```text
UniBot <jira-key> thêm vào xếp hạng hành trình UNI-91 một điểm phù hợp 0..1 (softmax trên disutility hiện có, làm trong test được kiểm bằng ổn định số trừ max), trả thêm đóng góp từng yếu tố (trên xe, chờ, đi bộ, chuyển, cước) và câu "vì sao đề xuất" chọn hai yếu tố chênh nhất giữa hạng 1 và hạng 2, vi/en, mọi số lấy từ kết quả tính, không dùng LLM. Phạm vi: server (JourneyScoreCalculator, JourneyComparison, JourneyMapper, DTO, OpenAPI), frontend chỉ hiển thị. Không FastAPI, không bảng mới. Mở trước các câu hỏi cần Answer: công thức softmax dùng điểm nào làm utility (disutility micro-phút chia 1 triệu?), nhiệt độ softmax, câu mẫu. Kỳ vọng của test lấy từ SPECS mới, không lấy bảng 0,576/0,752 của docs 05 vì hệ số khác. Test: tổng điểm bằng 1, hạng 1 trùng sort theo disutility, hai ứng viên giống hệt bằng 0,5, U rất âm vẫn ra xác suất hợp lệ, tắt model không ảnh hưởng.
```

## 5. Còn lại từ review đọc-chỉ (không kiểm bằng test)

| # | Mức | Việc | Gợi ý |
|---|---|---|---|
| R1 | Medium | Hệ số `β` tự đặt (Q13: "chưa đối chiếu toàn văn"). Nguồn 257,4 đ/phút và phạt chuyển tuyến 15 phút trong docs 04 §5.5 chưa mở bài gốc | Mở bài gốc, ghi tác giả, trang và con số trước khi nộp. Bài Hà Nội 2017 còn chưa xác nhận là bài nào trong hai đường dẫn |
| R2 | Medium | G1 trong SPECS UNI-91: cảnh báo thiếu tiền so cước thực đi, không so tiền tạm giữ đến cuối tuyến. Khách có 10.000 đ có thể bị từ chối lên bus dù cước thực nhỏ hơn | Cần thêm `distanceToTerminalMetres` và quyết định nghiệp vụ |
| R3 | Medium | G3 trong SPECS UNI-91: endpoint công khai nạp cả mạng lưới mỗi lần gọi (4 truy vấn, dựng liên kết O(n²)), không có bộ nhớ đệm hay giới hạn tần suất | Cache theo ngày và giới hạn tần suất trước demo đông người |
| R4 | Low | Thứ tự hòa điểm lệch docs 05 §3A.4 bước 8: docs là ít chuyển hơn, rồi tổng phút, rồi `id`. Mã là điểm, phút, cước, chuyển, không có khoá cuối | Thêm khoá `id` cuối để kết quả ổn định |
| R5 | Low | `limit(maxCandidates).limit(maxResults)` chạy sau khi xếp hạng; docs 04 giữ 5 ứng viên trước khi xếp | Kết quả gần như giống nhau; sửa tên bước trong tài liệu |
| R6 | Low | `departAt` bỏ qua giờ phục vụ tuyến (Q15 c): gợi ý metro lúc 2 giờ sáng vẫn ra | Ghi giới hạn trong báo cáo, hoặc lọc bằng `tblRouteServiceWindow` |
| R7 | Low | Photon công cộng ở `NEXT_PUBLIC_GEOCODER_URL` dùng "ở mức hợp lý"; route `/api/geocode` chưa có giới hạn tần suất theo người dùng (chưa đọc kỹ route) | Ghi giới hạn, chuẩn bị tự dựng Photon dự phòng. Tiền tố `NEXT_PUBLIC_` không cần cho route phía server |
| R8 | Low | Test U22 của `JourneyScoreCalculatorTest` tự tính lại công thức trong phần expected (`1_000_000L * 3_891 * 200 * 150 / 10_000`) | Thay bằng hằng số đã cố định, theo `unipass-unit-test` |
| R9 | Low | G2 trong SPECS UNI-91: điểm đi sát điểm đến (ví dụ 300 m) trả "không có hành trình" thay vì gợi ý đi bộ | Gợi ý đi bộ |

## 6. Cách đã kiểm và giới hạn của review này

- Ba file test **đưa vào commit theo lời người dùng khi `approve 4` (17/11/2026, thay Q11 A)**; 7 trong 42 ca **đỏ có chủ đích** cho tới khi Kiên sửa F1, F3 hoặc chốt F2, F4 (xem `DELIVERY.md`): `Uni95JourneyDocsExercisesTest` (20 ca + ca tái hiện), `Uni95JourneyOracleTest` (vét cạn 300 mạng), `Uni95JourneyRankingDocsTest` (19 ca). Chạy: `cd server && bash mvnw -o -q test -Dtest='Uni95*Test'` (`./mvnw` không có quyền thực thi trên máy này). Lớp thuần, không Postgres. Kết quả: 42 ca, 7 đỏ (`TEST.md`).
- Mã production không đổi. Mình **có** sửa tạm một dòng ở `JourneyPlanner.signature` (thêm `totalMinutes`) để kiểm giả thuyết F1, rồi khôi phục từ bản sao; `git status` xác nhận không còn diff ở `server/src/main`.
- Bộ vét cạn: mạng 6 đến 8 trạm, 3 đến 4 tuyến (2 đến 4 trạm, cự ly cộng dồn bội của 100 m, một nửa là metro), điểm đi và đến là toạ độ thật quanh một trạm, `maxTransfers` 0 đến 3, 142 trên 300 mạng có hành trình. Vét cạn do mình viết, độc lập với planner, nhưng cùng dùng `TravelTimeCalculator`, `JourneyNetwork` và `FareCalculator`. Nếu hàm thời gian sai thì cả hai cùng sai, bộ vét cạn không bắt được.
- Mạng ngẫu nhiên không phản ánh phân bố thực tế (khoảng cách trạm, số tuyến). Con số "13%" hay "11%" là của mạng sinh ra, không phải tỷ lệ trên dữ liệu thật. Mình chưa chạy trên `RealNetworkSeeder` của UNI-90.
- Vét cạn không có Ring 1, vé thời gian, ví thấp, hệ số xếp hạng: chỉ kiểm planner và cước thô.
- Không kiểm giao diện `/journey`, `mobile/`, test kịch bản cần Postgres, `FareService` (thay bằng `FareCalculator`, cùng công thức). Không kiểm `JourneyGuideBuilder`, `JourneyMapper` ngoài việc đọc.
- Chuỗi `auto-review`, `auto-review-docs`, `auto-review-round2` không chạy: task không đổi mã hay docs, và output cần là một file review (SPECS Q10). Đây là chỗ lệch so với trả lời Q9; nếu muốn có điểm round 2 thì chạy thêm.

## 7. Đính chính review đầu phiên

Review đầu phiên (trước khi mở task) có một câu sai: "không có test vét cạn". Thực tế `JourneyPlannerTest.agreesWithEnumeration` (U11) đã có, trên một mạng cố định viết tay và so thời gian nhanh nhất theo số lần lên xe. Nguyên nhân sai: grep `brute` và `vét cạn` không khớp tên `everySequence`, `enumeration`. Điều còn thiếu so với docs 06 mục 8 là mạng ngẫu nhiên nhiều lần: đúng thứ đã tìm ra F1 và F2.

Hai điều khác trong review đầu phiên đã được thay bằng số liệu: "nghi vấn A4" (planner giữ một nhãn) nay là F2 có bằng chứng; "N1" (Nhanh nhất chưa ưu tiên thời gian) nay là F3 có bảng.

## 8. Thứ tự gợi ý cho Kiên

1. **F1** trước: một lỗi, sửa ngắn, có ca tái hiện, có thể làm trong nửa giờ.
2. **F4** (docs): sửa số trước khi nộp, rẻ.
3. **F3**: cần quyết định hệ số, ảnh hưởng nhãn hiển thị cho khách.
4. **F2**: lớn nhất về ý nghĩa, nhưng đụng spec và thiết kế planner: nên quyết định A, B hay C trước 20/11 dựa vào thời gian còn lại. Nếu hết giờ thì chọn C và ghi giới hạn trong báo cáo.
5. **F5** nếu còn giờ: softmax, `contrib` và câu "vì sao" là phần làm phần "AI" đủ để trả lời câu hỏi "AI ở đâu".
6. **R1** (nguồn hệ số) song song, vì cần người mở bài gốc.
