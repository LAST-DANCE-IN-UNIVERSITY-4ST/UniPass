# Hướng dẫn làm AI "Gợi ý hành trình Bus + Metro" cho UniPass

| Mục | Giá trị |
|---|---|
| Vai trò | Tài liệu **đề xuất và hướng dẫn**, không phải SRS. Không dòng nào ở đây là yêu cầu đã chốt. Mọi điểm cần người quyết nằm ở mục 12 (`[Q#]`) |
| Ngày | 12/11/2026. Hạn nộp 20/11/2026, còn 8 ngày |
| Căn cứ trong repo | `docs/database/10-ai.md`, `docs/specs/tuan-anh/srs-10a-goi-y-ve.md`, `srs-10b-canh-bao-gian-lan.md`, `uni-37-model-goi-y-mo-ta-ky-thuat.md`, ADR-0003, `NetworkDemoSeeder`, `api/` |
| Khóa cứng | AI không ghi số tiền. Công thức cước chỉ ở Spring Boot (ADR-0003) |

---

## 1. Kết luận ngắn (đọc mục này trước)

**Chỉ làm MỘT tính năng AI để trình diễn: "Gợi ý hành trình Bus + Metro" (Journey Recommendation).** Đây cũng là đề xuất của giáo viên, và nó là lựa chọn đúng vì:

1. Nó là tính năng **hành khách nhìn thấy trực tiếp** trên app, dễ demo trong 5 phút, hội đồng hiểu ngay.
2. Nó dùng **dữ liệu đã có sẵn trong repo**: `tblRoute`, `tblRouteVariantStop` (cự ly tích lũy), `tblStop` (vĩ độ, kinh độ, `ZoneCode`), lịch chạy đã publish (`TimetableService`, `MetroTimetableService`), và công thức cước `FareCalculator`.
3. Nó **không đụng vào đường tiền**: công cụ tìm đường lấy cước từ `FareCalculator`, AI chỉ **xếp hạng** các hành trình hợp lệ và **giải thích**. Đúng khóa "AI never writes an amount".
4. Nó có **chiều sâu khoa học thật** (RAPTOR đa tiêu chí, mô hình lựa chọn rời rạc, đánh giá offline có số đo), khác với việc gắn một model vào cho có.

**Không làm thêm** (nói thẳng trong báo cáo là "thiết kế, chưa xây"): Isolation Forest cho bù trừ, dự báo doanh thu Prophet/XGBoost, LLM viết báo cáo. Lý do ở mục 3.

**Kiến trúc chốt (phương án khuyến nghị, gọi là phương án A):**

```text
Mobile/Next.js ──► Spring Boot  POST /journeys/recommend
                     │ 1. JourneyPlanner (RAPTOR đa tiêu chí, Java) → tập hành trình hợp lệ
                     │ 2. FareCalculator (đã có)               → cước từng chặng (tất định)
                     │ 3. gọi FastAPI /journeys/rank (timeout 2 s) → điểm phù hợp + đóng góp từng đặc trưng
                     │    lỗi/timeout → dùng trọng số mặc định ngay trong Java (không chặn)
                     └ 4. Explainer (mẫu câu, không cần LLM)    → "Vì sao đề xuất"
```

Đây **lặp lại đúng mẫu đã chạy ở UNI-37** (Spring Boot tính tiền trước, FastAPI chỉ trả điểm, lỗi thì rơi về mặc định), nên rủi ro tích hợp thấp.

---

## 2. Hiện trạng repo và điểm yếu cần sửa (đọc code, không đoán)

| Hạng mục | Hiện có | Nhận xét |
|---|---|---|
| Gợi ý vé (UNI-37) | Rule tất định `TicketRecommendationCalculator` + Logistic Regression ở `api/` (2 đặc trưng, `AUC 0,8467`) | **Điểm yếu lớn:** nhãn huấn luyện do chính công thức `4.0·saving + 2.0·rides − 2.5` sinh ra (`uni-37-model-goi-y-mo-ta-ky-thuat.md` §3.2). AUC chỉ chứng minh script chạy đúng, không chứng minh model giỏi. Tài liệu đã tự thừa nhận. Hội đồng hỏi "dữ liệu thật đâu" là hết đường đỡ |
| Cảnh báo gian lận (UNI-38/100) | Rule `FraudTravelTimeCalculator`: hai quẹt cách nhau dưới ngưỡng giây | Đúng phạm vi P0 (`srs-10b`). Isolation Forest **ngoài phạm vi** |
| Hành trình | **Chưa có.** App chỉ liệt kê tuyến (`Routes.tsx`), bản đồ, lịch chạy. Không có tìm đường A→B | Đây là chỗ trống để làm tính năng giá trị nhất |
| Mạng lưới demo | 5 tuyến bus + 5 tuyến metro, 6–9 điểm dừng mỗi tuyến, có tọa độ (`NetworkDemoSeeder`) | Đủ nhỏ để thuật toán chạy tức thì, đủ lớn để có 2–3 phương án khác nhau |
| FastAPI | Có `/score`, `joblib`, `lifespan` cache model | Mở rộng thêm `/journeys/rank` rất ít việc |

**Thay đổi định vị quan trọng:** từ "AI = model Logistic cho gợi ý vé" sang "AI = **bộ gợi ý hành trình có thuật toán đồ thị + mô hình lựa chọn + đánh giá khoa học**". Gợi ý vé giữ nguyên (đã xong), và được **nối vào** hành trình ở mục 9 để hai tính năng thành một câu chuyện.

---

## 3. Vì sao chỉ chọn một, và vì sao là cái này

Bảng chấm theo 4 tiêu chí: giá trị demo, độ khớp dữ liệu có sẵn, an toàn tiền, khả năng xong trước 20/11.

| Ứng viên | Demo | Dữ liệu có sẵn | An toàn tiền | Kịp 20/11 | Quyết định |
|---|---|---|---|---|---|
| **Gợi ý hành trình** | Rất cao | Đủ (tuyến, ga, cự ly, lịch) | Cao (chỉ xếp hạng) | **Kịp** (4 ngày code) | **Làm** |
| Isolation Forest bất thường bù trừ | Trung bình | **Thiếu**: chưa có dữ liệu bất thường thật, phải tự cài | Cao | Khó chứng minh F1 khi nhãn tự tạo | Thiết kế, chưa xây. `00-danh-gia` đã loại khỏi P0 |
| Dự báo doanh thu (Prophet) | Thấp | **Thiếu**: chuỗi lịch sử mới vài ngày | Cao | Không đủ chuỗi thời gian | Thiết kế, chưa xây (`CLAUDE.md`: forecast ngoài đợt này) |
| LLM diễn giải bù trừ | Trung bình | Có | Rủi ro (số liệu sai bị trình Sở) | Rủi ro | Không làm (`LLM-written reports` ngoài đợt này) |

**Nguyên tắc chọn:** hội đồng chấm **chiều sâu một thứ làm tới nơi**, không chấm số lượng model. Một tính năng có thuật toán đúng, có đánh giá định lượng, có phản biện giới hạn thì điểm cao hơn ba model làm dở.

---

## 4. Bài toán, nói bằng ví dụ ngoài đời

Lan ở Hà Đông, 7:30 sáng cần đến Hồ Gươm. Cô có ví UniPass 120.000đ, **không** có vé tháng. App hiển thị 3 lựa chọn:

| Phương án | Thời gian | Cước ước tính | Số lần chuyển | Ghi chú |
|---|---|---|---|---|
| Bus rồi Metro | 40 phút | 15.000đ | 1 | Cân bằng |
| Bus thẳng | 55 phút | 9.000đ | 0 | Rẻ nhất, chậm nhất |
| Metro rồi Bus | 35 phút | 18.000đ | 1 | Nhanh nhất, đắt nhất |

*(Số trong bảng là **minh họa để hiểu bài toán**, không phải expected value. Số kiểm thử thật lấy từ spec, xem mục 10.)*

Cùng một cặp A→B, **người khác nhau cần câu trả lời khác nhau**:

- Sinh viên ví 120.000đ, không vội: chọn "Bus thẳng".
- Nhân viên sắp trễ họp: chọn "Metro rồi Bus".
- Người có **vé tháng đa phương thức** của UniPass: cước biên mỗi chặng bằng 0 (vé thời gian chỉ kiểm hạn lúc quẹt lên, không trừ ví; nguồn `CLAUDE.md`, "Period ticket"). Với người này, "rẻ nhất" mất nghĩa, phải xếp theo thời gian và số lần chuyển. **Đây là điểm cá nhân hóa mà Google Maps không có**, vì chỉ UniPass biết khách đang giữ loại vé nào.

Đó là lý do cần xếp hạng cá nhân hóa chứ không chỉ "đường ngắn nhất".

---

## 5. Cơ sở khoa học (có tài liệu tham chiếu, đã kiểm chứng đầu mục)

Phân tầng giống đề xuất của giáo viên nhưng chính xác hơn về mặt học thuật.

### 5.1 Tầng 1: sinh hành trình hợp lệ, thuật toán tất định

Đây **không phải ML**. Tìm đường giao thông công cộng khác tìm đường ô tô, vì phải tính **lịch chạy** và **chuyển tuyến**. Dijkstra và A\* dùng trực tiếp trên đồ thị đường bộ, nhưng với giao thông công cộng, tài liệu chuẩn dùng thuật toán theo lịch chạy:

| Thuật toán | Ý chính | Dùng khi nào | Tham chiếu |
|---|---|---|---|
| **RAPTOR** | Chạy theo **vòng**, mỗi vòng = thêm một lần lên xe. Mỗi tuyến duyệt tối đa một lần mỗi vòng. Không dựa Dijkstra, không cần tiền xử lý | **Khuyến nghị.** Tự nhiên cho ra tập Pareto (thời gian, số lần chuyển) | Delling, Pajor, Werneck (2015) |
| **McRAPTOR** | Mở rộng RAPTOR cho nhiều tiêu chí (thêm cước, độ tiện lợi) | Nếu muốn 3 tiêu chí: thời gian, cước, số lần chuyển | Cùng bài trên; Delling et al. (2013) |
| **CSA** (Connection Scan) | Một mảng "kết nối" quét tuyến tính một lần. Rất ngắn gọn | Phương án thay thế nếu muốn code ít nhất | Dibbelt, Pajor, Strasser, Wagner (2013, 2018) |
| Dijkstra / A\* | Đồ thị đường đi | Chỉ cho đoạn **đi bộ** từ nhà đến điểm dừng | Dijkstra (1959); Hart, Nilsson, Raphael (1968) |

**Vì sao RAPTOR:** bản journal ghi rõ nó tính hành trình Pareto-tối-ưu nhanh hơn một bậc độ lớn so với các cách trước trên mạng London, không cần tiền xử lý nên hợp với dữ liệu thay đổi, và có mở rộng cho vùng giá. Với 10 tuyến demo, bản cài đặt ngây thơ cũng chạy dưới 10 ms, nên **độ phức tạp không phải rủi ro**. Rủi ro duy nhất là cài sai, và có thể kiểm bằng đối chiếu với vét cạn (mục 10).

**Tập Pareto là gì, ví dụ:** hành trình X (40 phút, 15.000đ, 1 chuyển) và Y (55 phút, 9.000đ, 0 chuyển) đều giữ lại vì mỗi cái hơn cái kia ở một tiêu chí. Hành trình Z (60 phút, 16.000đ, 2 chuyển) bị **loại** vì X tốt hơn Z ở cả ba tiêu chí. Hệ thống không bao giờ đề xuất Z.

### 5.2 Tầng 2: xếp hạng cá nhân hóa, dùng mô hình lựa chọn rời rạc

Đây là chỗ "AI" nằm. Chuẩn ngành giao thông không dùng deep learning mà dùng **mô hình lựa chọn rời rạc** (Ben-Akiva & Lerman, 1985): mỗi hành trình có **độ hữu dụng** (utility), hành khách chọn hành trình có utility cao.

```text
U(hành trình) = −β_time · phút_trên_xe
                −β_wait · phút_chờ
                −β_walk · phút_đi_bộ
                −β_transfer · số_lần_chuyển
                −β_cost · cước_VND_hiệu_dụng
P(chọn j) = exp(U_j) / Σ_k exp(U_k)          (multinomial logit)
```

Các hệ số `β` có **nguồn khoa học để neo**, không phải bịa:

- Thời gian đi bộ và chờ thường bị cảm nhận **nặng hơn** thời gian ngồi trên xe, và các mô hình chọn tuyến giao thông công cộng thường gồm riêng thời gian tiếp cận, trên xe, chờ, đi bộ cùng một **hình phạt chuyển tuyến** chung (tổng quan trong các nghiên cứu về chọn tuyến; Wardman có nhiều bài meta-analysis về hệ số thời gian).
- **Hình phạt chuyển tuyến thuần** (pure transfer penalty) đã được đo: các nghiên cứu quốc tế báo cáo khoảng 14–18 phút thời gian-trên-xe tương đương cho mỗi lần chuyển (Jara-Díaz và cộng sự, 2022, Madrid khoảng 15–18).
- **Giá trị thời gian tại Hà Nội** có số đo thật: nghiên cứu năm 2017 trên 762 người trả lời, mô hình binary logit, trung bình khoảng **257,4 VND/phút** (nhóm thu nhập cao hơn thì cao hơn). Đây là nguồn neo cho `β_time / β_cost`. Tại TP.HCM, một thí nghiệm lựa chọn rời rạc ghi người đi metro sẵn sàng trả khoảng 667–976 VND mỗi phút tiết kiệm.

> Lưu ý trung thực: các số trên là **điểm neo từ tài liệu**, tôi chỉ đọc tóm tắt kết quả tìm kiếm, **chưa đọc toàn văn từng bài**. Trước khi đưa số vào báo cáo, hãy mở bài gốc, ghi đúng trang. Số cuối cùng nào dùng làm `β` là một câu hỏi `[Q3]`.

**Cá nhân hóa bằng cách nào (không cần dữ liệu lớn):** mỗi hành khách có vector ưu tiên `w = (thời gian, cước, chuyển tuyến)`. Có ba nguồn:

1. Người dùng chọn thanh trượt trên app: "Nhanh nhất / Cân bằng / Tiết kiệm" (đề xuất của ChatGPT, giữ lại).
2. **Hồ sơ đã biết của UniPass**, đây là phần độc đáo: có vé tháng thì `β_cost = 0`; ví thấp thì tăng `β_cost`; thuộc nhóm ưu tiên (`FREE_POOR`, từ 60 tuổi) thì tăng `β_transfer` và `β_walk` (người lớn tuổi ngại chuyển và đi bộ). *Mỗi quy tắc này là một giả định nghiệp vụ, phải ghi vào `[Q4]`.*
3. Học dần từ hành vi bấm chọn (mục 5.3).

### 5.3 Học từ hành vi: contextual bandit, không phải mạng nơ-ron

Khi hành khách chọn một phương án, đó là một **nhãn ưu tiên thật**. Cập nhật `β` bằng hồi quy logistic có điều chỉnh (online SGD), hoặc **Thompson sampling** để vừa khai thác vừa thử phương án mới. Ở quy mô đồ án, **dừng ở mức thiết kế và mô phỏng**, đừng giả vờ có dữ liệu thật. Khi có đủ dữ liệu bấm chọn, có thể nâng cấp lên **LambdaMART** (xếp hạng theo danh sách, Burges 2010) bằng LightGBM `lambdarank`. *(Tôi chưa kiểm chứng riêng nguồn LambdaMART trong phiên này, hãy tra bài "From RankNet to LambdaRank to LambdaMART: An Overview" của Burges, Microsoft Research TR-2010-82 trước khi trích dẫn.)*

### 5.4 Giải thích (XAI): không cần LLM

Mô hình logit là **tuyến tính trong utility**, nên đóng góp của từng đặc trưng là chính xác, không cần SHAP xấp xỉ: `đóng góp_i = β_i · x_i`. So hành trình được đề xuất với phương án xếp thứ hai, lấy hai đặc trưng chênh lệch lớn nhất để sinh câu:

> "Đề xuất Bus → Metro: nhanh hơn Bus thẳng 15 phút, chỉ tốn thêm 6.000đ và 1 lần chuyển."

Câu sinh từ **mẫu có tham số**, mọi con số lấy từ kết quả tất định. Việc này an toàn hơn LLM (LLM có thể bịa số). Nếu muốn có LLM cho phần ngôn ngữ tự nhiên, chỉ cho nó **viết lại câu từ JSON số đã chốt**, và đó là tùy chọn, không bắt buộc. Việc thêm LLM cần hỏi người vận hành trước (`CLAUDE.md`: hỏi trước khi dùng thư viện/công cụ ngoài danh sách).

### 5.5 Danh mục tài liệu tham khảo

Đã kiểm chứng đầu mục trong phiên này (có đường dẫn):

1. Delling, D., Pajor, T., Werneck, R. F. (2015). *Round-Based Public Transit Routing*. Transportation Science 49(3), 591–604. DOI 10.1287/trsc.2014.0534. Bản ALENEX 2012: [i11www.iti.kit.edu/extra/publications/dpw-rbptr-12.pdf](https://i11www.iti.kit.edu/extra/publications/dpw-rbptr-12.pdf). Bản trên [Microsoft Research](https://www.microsoft.com/en-us/research/?p=162045).
2. Delling, D., Dibbelt, J., Pajor, T., Wagner, D., Werneck, R. F. (2013). *Computing Multimodal Journeys in Practice*. SEA 2013. [PDF KIT](https://i11www.iti.kit.edu/extra/publications/ddpww-cmjp-13.pdf).
3. Dibbelt, J., Pajor, T., Strasser, B., Wagner, D. (2013). *Intriguingly Simple and Fast Transit Routing*. SEA 2013, LNCS 7933, 43–54. [PDF](https://i11www.iti.kit.edu/extra/publications/dpsw-isftr-13.pdf). Bản journal *Connection Scan Algorithm*, ACM JEA, [arXiv:1703.05997](https://arxiv.org/abs/1703.05997).
4. Liu, F. T., Ting, K. M., Zhou, Z.-H. (2008). *Isolation Forest*. ICDM 2008, 413–422. DOI 10.1109/ICDM.2008.17. (Dùng cho mục 11, phần "thiết kế, chưa xây".)
5. Jara-Díaz và cộng sự (2022). Nghiên cứu hình phạt chuyển tuyến thuần quốc tế. Transport Policy 125, 48–55 ([EconPapers](https://econpapers.repec.org/RePEc:eee:trapol:v:125:y:2022:i:c:p:48-55)). Kiểm tra lại danh sách tác giả đầy đủ khi trích.
6. Nghiên cứu giá trị thời gian đi lại tại Hà Nội (2017), binary logit, 762 người, 6.096 quan sát. Tìm trên [tcsj.utc.edu.vn](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/download/2687/1447) hoặc [stce.huce.edu.vn](https://stce.huce.edu.vn/index.php/en/article/download/3158/1534). **Cần mở bài gốc xác nhận đúng bài nào trong hai đường dẫn**, tôi chưa đọc toàn văn.
7. Dữ liệu mở GTFS Hà Nội (World Bank / TUMI): [hub.tumidata.org/dataset/gtfs-hanoi](https://hub.tumidata.org/dataset/gtfs-hanoi), [World Bank Data Catalog](https://datacatalog.worldbank.org/search/dataset/0038236/hanoi-vietnam-general-transit-feed-specification-gtfs). Chỉ có xe buýt, bản chất lượng không đảm bảo, **kiểm giấy phép trước khi dùng**.

Kinh điển, trích theo trí nhớ, **chưa kiểm chứng trong phiên này**, hãy tra lại trước khi đưa vào báo cáo:

8. Dijkstra, E. W. (1959). *A note on two problems in connexion with graphs*. Numerische Mathematik 1, 269–271.
9. Hart, P., Nilsson, N., Raphael, B. (1968). *A formal basis for the heuristic determination of minimum cost paths*. IEEE Trans. SSC 4(2), 100–107.
10. Ben-Akiva, M., Lerman, S. (1985). *Discrete Choice Analysis: Theory and Application to Travel Demand*. MIT Press, ISBN 9780262022170. (Đã đối chiếu thông tin xuất bản qua danh mục nhà xuất bản; chưa mở toàn văn.)
11. Burges, C. J. C. (2010). *From RankNet to LambdaRank to LambdaMART: An Overview*. Microsoft Research, MSR-TR-2010-82. [Trang Microsoft Research](https://www.microsoft.com/en-us/research/?p=159784). (Đã xác nhận có bản PDF; chưa đọc toàn văn.)
12. Aggarwal, C. C. (2016). *Recommender Systems: The Textbook*. Springer. (Đã được trích trong `uni-37-kien-thuc-goi-y-ve.md`.)

---

## 6. Dữ liệu: lấy ở đâu, khai báo thế nào

Repo đã quyết ở UNI-37 (02/11/2026): **không mượn dữ liệu hành vi của hệ thống khác, mô phỏng theo chính sách UniPass và ghi rõ là mô phỏng.** Giữ nguyên nguyên tắc đó.

| Loại dữ liệu | Nguồn | Thật hay mô phỏng | Ghi chú |
|---|---|---|---|
| Mạng lưới (tuyến, điểm dừng, tọa độ, cự ly) | `tblRoute`, `tblStop`, `tblRouteVariantStop` | Dữ liệu demo của dự án | Đã có, không phải làm thêm |
| Lịch chạy, giãn cách | `TimetableService`, `MetroTimetableService` | Dữ liệu demo đã publish | Dùng giãn cách để ước lượng thời gian chờ |
| Cước | `FareCalculator` | Công thức đã khóa | **Không tính lại ở Python** |
| Thời gian đi giữa hai điểm dừng | Ước tính từ cự ly và tốc độ | **Ước tính** | `Routes.tsx` đã dùng 18 km/h bus, 35 km/h metro và gắn nhãn "ước tính". Giữ cùng hằng số, đưa vào cấu hình. Số cuối là `[Q2]` |
| Khoảng cách chuyển tuyến đi bộ | Công thức Haversine trên `Latitude`, `Longitude` | Tính từ tọa độ demo | Bán kính chuyển tuyến tối đa là `[Q1]` |
| Hành vi chọn của hành khách | **Mô phỏng** theo mục 8.3 | **Mô phỏng, nói rõ** | Không có khách thật |
| Dữ liệu tham chiếu thêm | GTFS Hà Nội (mục 5.5, số 7) | Thật nhưng chỉ bus, chất lượng chưa rõ | **Tùy chọn**, chỉ để kiểm thử độ vững thuật toán, không đưa vào demo. Dùng thì phải hỏi (`CLAUDE.md`: hỏi trước khi dùng nguồn ngoài) |

**Điểm mấu chốt để không bị bắt bẻ:** trong báo cáo viết thẳng: *"Thuật toán tìm đường được kiểm thử trên mạng demo; mô hình ưu tiên dùng hệ số lấy từ văn liệu; hành vi chọn trong đánh giá là mô phỏng có kiểm soát; chưa có dữ liệu hành khách thật."* Trung thực thì được cộng điểm, bị phát hiện giấu thì mất điểm nặng.

---

## 7. Thiết kế kỹ thuật theo repo hiện tại

### 7.1 Phân chia trách nhiệm (theo `CLAUDE.md`, không đổi chủ sở hữu bảng)

| Phần | Người phụ trách gợi ý | Lý do |
|---|---|---|
| `JourneyPlanner` (đọc mạng lưới, tuyến, điểm dừng) | Bảo, module Đo | Tuyến, điểm dừng là bảng của Bảo. `CLAUDE.md` + memory ghi người dùng có thể làm thay nếu Bảo chưa kịp |
| Gọi `FareCalculator` cho từng chặng, hành trình trả về kèm cước | Tuấn Anh, module Thu | Cước là của Tuấn Anh |
| FastAPI `/journeys/rank`, huấn luyện, đánh giá | Tuấn Anh (đã sở hữu `api/` và gợi ý vé) | Đã có hạ tầng `api/` |
| Màn hình | Người làm `mobile/` hoặc `frontend/` | Theo `unipass-frontend`, vi/en |

Gọi chéo module qua interface như `docs/specs/architecture/03-giao-dien-module.md` (ví dụ `NetworkQuery`). Cần xác nhận chữ ký phương thức thực tế trong tài liệu đó trước khi thêm, **tôi chưa đọc file này**.

### 7.2 Backend Spring Boot (`server/`)

Theo kiến trúc lớp, chỉ gọi xuống (controller → service → repository):

```text
controller/JourneyController                POST /journeys/recommend
service/JourneyRecommendationService        điều phối
service/impl/JourneyRecommendationServiceImpl
service/calculator/JourneyPlanner           RAPTOR, hàm thuần, không I/O  (đặt cạnh FareCalculator)
service/calculator/JourneyUtilityCalculator tính utility mặc định (fallback khi FastAPI lỗi)
service/calculator/JourneyExplainer         sinh câu giải thích từ số
service/RankingScoringClient                gọi FastAPI (mẫu giống RecommendationScoringClient)
dto/request/JourneyRecommendRequest         điểm đi, điểm đến, giờ khởi hành, ưu tiên, số lần chuyển tối đa
dto/response/JourneyRecommendResponse       danh sách hành trình + giải thích
```

Quy tắc bắt buộc của repo, đừng quên: `ApiResponse<T>`, `AppException`, ghi `tblSystemLog`, **chuyển entity sang DTO chỉ qua MapStruct** trong `mapper/`, chú thích OpenAPI rồi chạy `node scripts/export-openapi.mjs` (skill `unipass-api-docs`).

**Request mẫu:**

```json
{
  "originStopId": 41,
  "destinationStopId": 87,
  "departAt": "2026-11-16T07:30:00+07:00",
  "priority": "BALANCED",
  "maxTransfers": 2
}
```

**Response mẫu (số minh họa):**

```json
{
  "recommended": "J1",
  "journeys": [
    {
      "id": "J1",
      "legs": [
        {"mode": "BUS",   "routeCode": "BUS_04", "fromStop": "Hà Đông", "toStop": "Nguyễn Trãi", "distanceM": 3300, "fareVnd": 4485},
        {"mode": "WALK",  "distanceM": 250},
        {"mode": "METRO", "routeCode": "METRO_2A", "fromStop": "Ga 1", "toStop": "Ga 12", "distanceM": 12500, "fareVnd": 18625}
      ],
      "durationMin": 40, "transfers": 1, "totalFareVnd": 23110,
      "score": 0.62,
      "why": ["Nhanh hơn phương án rẻ nhất 15 phút", "Chỉ 1 lần chuyển"],
      "fareSource": "FareCalculator"
    }
  ],
  "model": {"code": "JOURNEY_RANK_MNL", "version": "1.0.0", "fallback": false}
}
```

`fareVnd` luôn là **số nguyên VND** từ `FareCalculator`. Metro 18.625 là số đã khóa của spec (ga 1 → ga 12, tuyến 2A). Số bus ở ví dụ là công thức `3.000 + 450 × km` chưa làm tròn, chỉ để minh họa, không phải expected value.

### 7.3 Thuật toán RAPTOR rút gọn (mã giả để cài đặt)

```text
Input: nguồn S, đích T, giờ đi t0, K = số chuyển tối đa + 1
τ*[p]  = ∞ với mọi điểm dừng p      (thời điểm đến sớm nhất tốt nhất)
τ_0[S] = t0 ; τ*[S] = t0
đánh dấu S
for k = 1..K:
    Q = {(route r, điểm dừng p đã đánh dấu sớm nhất trên r)}
    for each (r, p) in Q:
        trip = chuyến sớm nhất của r đến p không trước τ_{k-1}[p]
        for p' sau p trên r:
            if arrTime(trip, p') < min(τ*[p'], τ*[T]):
                τ_k[p'] = τ*[p'] = arrTime(trip, p'); đánh dấu p'
            (cập nhật trip nếu τ_{k-1}[p'] cho phép lên chuyến sớm hơn)
    for each p đánh dấu: duyệt "chuyển đi bộ" tới p'' trong bán kính R
        τ_k[p''] = min(τ_k[p''], τ_k[p] + walk(p, p''))
Kết quả: mỗi vòng k cho một hành trình (k lần lên xe) → lọc Pareto
```

Với demo, dùng `departure` ước tính từ giãn cách (`headway`) thay cho lịch từng chuyến nếu lịch chuyến chưa đủ chi tiết. Đó là giả định cần ghi rõ `[Q2]`. Khi cài, đối chiếu với **thuật toán vét cạn** trên mạng nhỏ làm "test thần thánh" (mục 10).

### 7.4 Tích hợp cước, chỗ dễ sai nhất

Mỗi chặng (leg) gọi **đúng một** `FareCalculator` với cự ly nguyên số mét lấy từ `CumulativeDistanceM` (hiệu hai điểm dừng trên cùng biến thể tuyến). Không cộng số thực. Quy tắc theo `CLAUDE.md`:

- Ví: cước điện tử, **không làm tròn lên**.
- Vé thời gian: cước biên của hành khách = 0 cho các chặng nằm trong phạm vi vé. Hiển thị "đã bao gồm trong vé tháng", không hiển thị 0đ khô khan.
- Lên xe tại điểm dừng thuộc Ring 1 (`ZoneCode`) từ 01/07/2026 đến 30/06/2027: miễn phí, **trừ xe buýt du lịch** (`RouteKind = BUS_TOURIST`). Ngày demo 16/11/2026 nằm trong cửa sổ này, nên gợi ý phải thể hiện đúng (nguồn `Ring1WaiverCalculator`).
- Xe buýt điện tử có tạm giữ (`FARE_HOLD`) đến cuối tuyến. **Cước ước tính hiển thị là cước thực đi** (đến điểm xuống), không phải số tiền giữ. Nên ghi chú để khách không hoảng khi thấy số dư tạm giảm.
- Hai tuyến liên tiếp có được giảm khi liên thông hay không: **spec chưa nói**, là `[Q5]`. Mặc định cộng hai cước, không giảm.

**Chuyển tuyến mà không quẹt xuống/lên đúng quy trình** là rủi ro nghiệp vụ: nếu hành khách không quẹt xuống bus thì `FARE_RELEASE` = 0, tiền giữ không hoàn. Gợi ý hành trình nên nhắc "nhớ quẹt xuống" ở chặng bus. Đây là một câu một dòng, không phải code phức tạp.

### 7.5 FastAPI mở rộng (`api/`), theo `unipass-fastapi`

Lớp miền không import FastAPI, đúng như `domain/scoring.py` đang làm:

```text
api/domain/journey_ranking.py          hàm thuần: utility, softmax, đóng góp
api/application/rank_journeys.py       use case
api/app/routers/journey.py             POST /journeys/rank
api/app/schemas/journey.py             pydantic: đặc trưng vào, điểm ra
api/scripts/fit_journey_utility.py     (tùy chọn) ước lượng β từ dữ liệu mô phỏng
api/tests/domain/test_journey_ranking.py
```

**Vào (không có tiền thô, chỉ đặc trưng):**

```json
{"candidates": [
  {"id":"J1","inVehicleMin":28,"waitMin":6,"walkMin":4,"transfers":1,"effectiveCostK":23.1},
  {"id":"J2","inVehicleMin":50,"waitMin":4,"walkMin":1,"transfers":0,"effectiveCostK":9.0}
 ],
 "profile": {"priority":"BALANCED","hasPeriodTicket":false,"walletLow":false,"ageBand":"ADULT"}}
```

`effectiveCostK` là cước **đã quy đổi nghìn đồng, chỉ để làm đặc trưng**. Python không tính cước và không trả ra số tiền. Điều này khớp ADR-0003 sửa đổi: *"đầu vào không phải tiền"*. Thực tế `estimated_saving_vnd` đã là số tiền đi qua `/score`, nên ranh giới "không phải tiền" cần **xác nhận lại với người vận hành** vì mình sắp mở rộng ngoại lệ sang bài toán thứ hai: câu hỏi `[Q6]`. Nếu bị từ chối, phương án B ở mục 12 chuyển toàn bộ xếp hạng vào Java.

**Ra:**

```json
{"ranking":[{"id":"J1","score":0.62,"contrib":{"time":-0.9,"cost":-0.6,"transfer":-0.3}},
            {"id":"J2","score":0.38,"contrib":{"time":-1.4,"cost":-0.2,"transfer":0.0}}],
 "modelCode":"JOURNEY_RANK_MNL","modelVersion":"1.0.0"}
```

Ghi model vào `tblAiModelRegistry` bằng **migration Flyway mới** (đừng sửa `V21`), thêm dòng `ModelCode = JOURNEY_RANK_MNL`, `Algorithm = MNL_UTILITY`, `Status = ACTIVE`. Cột `Algorithm` hiện liệt kê `RULE_COST_MIN`, `ISOLATION_FOREST`, `LIGHTGBM`, `PROPHET`, `LLM_RAG`. Thêm giá trị mới là **thay đổi nghiệp vụ nhỏ** cần ghi vào `10-ai.md` mục "Nhật ký thay đổi thiết kế" theo quy tắc thay đổi schema.

### 7.6 Lưu vết gợi ý (tùy chọn, làm nếu còn thời gian)

Bảng `tblTicketRecommendation` chỉ cho gợi ý vé, **không dùng chung** cho hành trình. Hành trình là phép tính tức thời, **không cần lưu**. Chỉ ghi `tblSystemLog` (đã có) với tham số truy vấn và model dùng. Nếu muốn đo tỷ lệ khách chọn phương án đầu, cần một bảng mới, nghĩa là thêm bảng, và theo `CLAUDE.md` việc đó phải hỏi và ghi nhật ký thiết kế, **không tự thêm**. Khuyến nghị: bỏ qua ở đợt này.

---

## 8. Cách làm từng bước (kế hoạch 8 ngày)

Quy trình của repo bắt buộc: dùng `UniBot <jira-key> <task>`, mỗi bước chờ `approve N`. **Không tự code khi chưa `approve 2`** (hook `gate-step.mjs` chặn). Chưa có Jira key: hỏi người vận hành, không tự đặt.

| Ngày | Việc | Sản phẩm | Cổng |
|---|---|---|---|
| 12/11 | Chốt các `[Q]` ở mục 12, xin Jira key, quyết ADR-0003 | Bảng Answer đã điền | `approve 1` |
| 13/11 | Lập `PLAN.md`, `TEST.md` (mục 10) | Kế hoạch + ca kiểm thử | `approve 2` |
| 13–15/11 | `JourneyPlanner` + `FareCalculator` tích hợp + endpoint | Backend chạy, test tất định xanh | |
| 15/11 | FastAPI `/journeys/rank` + test | Service xếp hạng | |
| 16/11 | Màn hình app (kết quả + thanh ưu tiên + "Vì sao") | Màn hình | `approve ui` |
| 17/11 | Kịch bản đánh giá offline, số đo thật (mục 10.3) | Bảng số liệu cho báo cáo | |
| 18/11 | Review, docs overview, OpenAPI, báo cáo chương 3 | `docs/overview/`, `docs/api/` | `approve 4` |
| 19/11 | Dự phòng, tập demo | | |
| 20/11 | Nộp | | |

### Bước 1. Chuẩn bị đầu vào (ngày 12/11)

1. Đọc `docs/overview/` cho chức năng liên quan và P0. **Gợi ý hành trình có nằm trong P0 không?** Tôi tìm trong `00-danh-gia-va-pham-vi.md` và không thấy dòng nào nói tới tìm đường A→B. Theo `CLAUDE.md` "silence is a question", nên **đây là việc phải hỏi và được người vận hành duyệt mở rộng phạm vi**, rồi ghi vào `SPECS.md`, `DELIVERY.md` và nhật ký thiết kế. Không được coi đề xuất của giáo viên là đã nằm trong P0.
2. Chốt `[Q1]–[Q8]` ở mục 12.

### Bước 2. Đồ thị mạng lưới

1. Từ `RouteVariantStop` dựng, với mỗi biến thể tuyến, **danh sách điểm dừng có thứ tự** và cự ly tích lũy.
2. Dựng **liên kết chuyển tuyến**: hai điểm dừng khác tuyến cách nhau ≤ `R` mét (Haversine) là chuyển được, thời gian đi bộ = `mét / 80 m/phút`. 80 m/phút được xác nhận ở tài liệu `05` mục 9.1 (bảng vùng đi bộ của NZTA: 400 m đi 5 phút). Nếu điểm dừng cha-con đã có `ParentStop` (bảng `tblStop` có quan hệ cha), ưu tiên dùng quan hệ đó thay vì khoảng cách.
3. **Phát hiện thực tế:** các điểm dừng bus và ga metro trong seeder là **các bản ghi riêng** với tọa độ khác nhau (ví dụ `BUS_04_S04 Nguyễn Trãi`), nên không có chuyển tuyến nào trừ khi dựng theo khoảng cách. Hãy chắc chắn dữ liệu demo **có ít nhất một cặp bus và metro đủ gần nhau** để demo có chuyển tuyến. Nếu không, thêm điểm dừng demo qua seeder (việc này đổi dữ liệu seed, không phải schema, nhưng vẫn nên hỏi `[Q8]`).

### Bước 3. Cài `JourneyPlanner` (hàm thuần, dễ test)

1. Ưu tiên cài RAPTOR theo mục 7.3 với hai tiêu chí (thời gian đến, số lần chuyển). Cước tính **sau** khi có hành trình, nên không cần McRAPTOR ba tiêu chí. Điều này giảm rủi ro cài đặt, và là một quyết định thiết kế đáng nói trong báo cáo.
2. Với mỗi hành trình, tính cước bằng `FareCalculator`, rồi lọc Pareto theo (thời gian, cước, chuyển tuyến).
3. Giữ tối đa 5 ứng viên để xếp hạng.

### Bước 4. Xếp hạng và giải thích

1. Java: `JourneyUtilityCalculator` với `β` mặc định đọc từ cấu hình `AiRecommendationProperties` (đã có lớp tương tự), **không hard-code** (`CLAUDE.md` đã cấm hard-code hằng số chưa có nguồn).
2. Python: cùng công thức, trả thêm `contrib`. **Hai bản phải cho cùng kết quả**, thêm một test đối chiếu chéo (vector đặc trưng cố định → cùng thứ hạng).
3. `JourneyExplainer`: chọn 2 đặc trưng có chênh lệch lớn nhất giữa hạng 1 và hạng 2, đổ vào mẫu câu đa ngôn ngữ vi/en.

### Bước 5. Màn hình

1. Ô chọn điểm đi, đến (dùng danh sách `/stops`), thanh ưu tiên 3 mức, kết quả: thẻ "Gợi ý cho bạn" + 2 phương án thay thế.
2. Thẻ hiển thị: thời gian, cước (số nguyên VND, định dạng `15.000đ`), số lần chuyển, nhãn "Vì sao đề xuất", và dòng "ước tính" cho thời gian (thời gian là ước tính, cước là chính xác).
3. Bản đồ: dùng `MapView` đã có, vẽ các chặng bằng hai màu bus và metro.
4. Phải qua `approve ui` trước khi lint và test (quy trình repo).

### Bước 6. Đánh giá để có số liệu cho báo cáo (mục 10.3)

### Bước 7. Tài liệu và báo cáo

Theo `unipass-graduation-report`: chương 1 cơ sở (mục 5 ở đây), chương 2 thiết kế (mục 7), chương 3 cài đặt và kiểm thử (mục 10). Mỗi câu hành vi cần dẫn nguồn trong `docs/database/` hoặc ô Answer.

---

## 9. Nối với các tính năng đã có (làm cho thành một câu chuyện)

Đây là phần giúp **một** tính năng AI trông có chiều sâu mà không phải làm nhiều model:

1. **Gợi ý hành trình ↔ vé thời gian.** Người có vé tháng: cước biên = 0, thứ hạng chuyển sang thời gian và số lần chuyển. Chỉ UniPass biết điều này.
2. **Gợi ý hành trình → gợi ý vé (UNI-37).** Khi hành khách **thường xuyên** chọn một hành trình lặp lại (ví dụ 20 lượt/tháng), thông báo "đi tuyến này hằng ngày, vé tháng đa phương thức rẻ hơn" được **tính bằng rule tất định đã có** (`TicketRecommendationCalculator`). Không thêm model nào, chỉ thêm **một lối vào dữ liệu**.
3. **Ring 1 miễn phí.** Hành trình xuất phát từ Ring 1 hiển thị cước 0đ cho chặng đầu, đúng quy tắc khóa.
4. **Gian lận (đã có rule).** Giữ nguyên. Đừng thêm gì ở đợt này.

---

## 10. Kiểm thử và đánh giá (phần quyết định điểm)

### 10.1 Kiểm thử tất định (bắt buộc, theo `unipass-unit-test`)

Quy tắc: **giá trị kỳ vọng lấy từ spec, không tính lại từ code, không sửa expected để test xanh.** Task đụng tới cước phải có ít nhất một trong các ca đã khóa:

| Ca | Kỳ vọng (đã khóa) | Người chịu trách nhiệm |
|---|---|---|
| Chặng metro 2A, ga 1 → ga 2, tích hợp trong hành trình | cước chặng = 8.595đ | Tuấn Anh |
| Chặng metro 2A, ga 1 → ga 12 | 18.625đ | Tuấn Anh |
| Tiền mặt bus 1 km | 4.000đ (không áp dụng cho gợi ý điện tử, chỉ để kiểm chứng không bị lẫn) | Tuấn Anh |
| Vé 300.000đ, trọng số metro 651.200 và bus 250.800 | 216.585 + 83.415 = 300.000 (kiểm tra gợi ý hành trình **không làm đổi** phân bổ DTi) | Tuấn Anh |
| Bus hold/release | theo spec | Bảo |

Ca nghiệp vụ riêng của hành trình, **cần người duyệt ghi kỳ vọng vào `SPECS.md` trước khi viết test** (không tự bịa):

- Hành trình hợp lệ: không có hành trình nào vượt `maxTransfers`.
- **Tính Pareto:** không có hành trình nào bị hành trình khác "thắng" ở cả ba tiêu chí.
- **Không có đường:** hai điểm không nối được thì trả danh sách rỗng, không lỗi.
- Điểm đi trùng điểm đến: lỗi nghiệp vụ rõ ràng.
- Người có vé tháng: tổng cước biên = 0 và thứ hạng thay đổi so với người dùng ví.
- Lỗi/timeout FastAPI: vẫn có kết quả, `fallback = true`.
- **Bất biến tiền:** sau khi gọi `/journeys/recommend`, không có dòng sổ cái mới, số dư không đổi (giống UP-AI-04).

### 10.2 Test đối chiếu thuật toán (rất có giá trị khi bảo vệ)

Viết thêm một bộ **vét cạn** (liệt kê mọi chuỗi chuyển tuyến ≤ K trên mạng demo) và kiểm tra RAPTOR cho ra **cùng tập Pareto**. Bộ vét cạn chỉ dùng trong test, không vào production. Đây là cách chứng minh thuật toán đúng mà không cần tin vào lời tác giả.

### 10.3 Đánh giá mô hình xếp hạng, nói thẳng điều gì chứng minh được

Dữ liệu hành vi thật chưa có, nên **không** báo cáo "độ chính xác X% trên khách thật". Thay vào đó làm thí nghiệm mô phỏng có kiểm soát, giống tinh thần UNI-37 nhưng chặt chẽ hơn:

1. Tạo 3–4 **nhóm hành khách tổng hợp** với `β` thật (ẩn): sinh viên, nhân viên văn phòng gấp, người có vé tháng, người cao tuổi.
2. Với mỗi nhóm, sinh 1.000 truy vấn ngẫu nhiên trên mạng demo; "khách" chọn theo logit với `β` thật của nhóm.
3. So sánh ba bộ xếp hạng trên **đúng cùng truy vấn**:
   - Cơ sở 1: luôn "nhanh nhất".
   - Cơ sở 2: luôn "rẻ nhất".
   - **Đề xuất:** utility cá nhân hóa theo hồ sơ.
4. Số đo: **Top-1 hit rate** (đề xuất đầu tiên trùng lựa chọn của khách), **MRR**, và **NDCG@3**.
5. **Phép thử độ nhạy:** làm nhiễu `β` ±30% xem kết quả có sụp không. Nếu vẫn hơn hai cơ sở thì kết luận mạnh hơn.

**Phải ghi rõ trong báo cáo:** "Hơn hai cơ sở" ở đây chứng minh *cá nhân hóa có ích nếu giả định về hành vi đúng*, **không** chứng minh giả định đó đúng với người Hà Nội. Đây là giới hạn trung thực, và nên đứng trước mặt hội đồng nói ra chứ đừng để họ hỏi trước. Kết quả định lượng phải là **số đo thật từ chương trình chạy**, không điền trước.

Một cải tiến đáng giá nếu còn thời gian: **khảo sát nhỏ** 20–30 bạn sinh viên làm bài chọn giữa 3 phương án (stated preference) để có `β` từ dữ liệu của chính mình. Nếu làm, đây là dữ liệu thật duy nhất, và là cách thoát khỏi chỉ trích "toàn dữ liệu mô phỏng". Đã làm khảo sát thì phải xin phép người vận hành vì có thu thập dữ liệu người thật.

---

## 11. Phần "thiết kế, chưa xây" (để hội đồng thấy tầm nhìn mà không tốn công)

Trong báo cáo có một mục "Hướng phát triển", mô tả kiến trúc Revenue Intelligence nhưng **nêu rõ chưa xây**, đúng theo `CLAUDE.md` ("designed, not built"):

| Nội dung | Thiết kế | Dữ liệu cần có | Điều kiện mở khóa |
|---|---|---|---|
| Phát hiện bất thường bù trừ | Isolation Forest (Liu, Ting, Zhou 2008) trên đặc trưng sự kiện quẹt và phân bổ. Đầu ra điểm bất thường + lý do, **người duyệt quyết định** | Nhãn bất thường thật, hoặc tập kiểm thử có cài bất thường chủ đích | Có dữ liệu vận hành thật. Khi đó đánh giá Precision, Recall, F1 |
| Dự báo doanh thu | Prophet hoặc XGBoost, đánh giá MAE/RMSE | Chuỗi doanh thu nhiều tháng theo tuyến | Có lịch sử đủ dài. Dự báo **không thay số liệu thật** khi quyết toán |
| Diễn giải bù trừ bằng LLM | Chỉ viết lại số liệu đã chốt, có trích dẫn, lọc theo RBAC | Bảng `tblSettlementInsight` | Phê duyệt công cụ LLM |

Nguyên tắc chung đã có trong `10-ai.md §1`: AI **đề xuất và cảnh báo**, tầng **tất định** chạy kiểm tra bắt buộc, `IsBlocking`, và **chỉ người duyệt** mới thực thi.

---

## 12. Các câu hỏi phải do người quyết định (`[Q#]`)

Theo `CLAUDE.md`, tôi **không tự trả lời**. Mỗi câu cần điền ô Answer vào `SPECS.md` của task trước `approve 1`. **Cập nhật 13/11/2026:** người dùng đã đồng ý với các đề xuất bên dưới; bảng quyết định cuối nằm ở `05-huong-dan-tich-hop-goi-y-hanh-trinh-tu-dia-chi.md` mục 9.2 (`Q0` đến `Q10` và các câu thêm `Q11` đến `Q20`).

| Mã | Câu hỏi | Ảnh hưởng | Tôi khuyến nghị (chỉ là gợi ý) |
|---|---|---|---|
| Q0 | Gợi ý hành trình không thấy trong P0 (`00-danh-gia-va-pham-vi.md`). Có mở rộng phạm vi và ai là chủ? | Toàn bộ kế hoạch | Mở rộng, thêm vào bảng P0, ghi nhật ký thiết kế. Bảo là chủ tuyến, điểm dừng. Nếu Bảo chưa kịp, người dùng làm (theo memory) |
| Q1 | Bán kính chuyển tuyến đi bộ tối đa (mét)? | Có hay không hành trình liên thông | Cần số từ nghiệp vụ. Chưa có nguồn trong repo |
| Q2 | Tốc độ ước tính bus, metro, đi bộ, và dùng giãn cách hay lịch từng chuyến? | Thời gian hiển thị | Dùng lại hằng số đã có ở app (18 và 35 km/h), nhãn "ước tính", đưa vào cấu hình |
| Q3 | Hệ số `β` mặc định lấy từ nguồn nào (văn liệu, khảo sát, hay chỉnh tay)? | Thứ hạng | Văn liệu cộng khảo sát nhỏ. Ghi rõ nguồn từng số |
| Q4 | Quy tắc cá nhân hóa theo hồ sơ (vé tháng, ví thấp, ưu tiên tuổi 60): chấp nhận không? | Cá nhân hóa | Chấp nhận vé tháng, ví thấp. Quy tắc theo tuổi cần cân nhắc quyền riêng tư (`AI_PERSONALIZATION` consent, `10-ai.md §6`) |
| Q5 | Chuyển Bus ↔ Metro có giảm cước liên thông không? | Tổng cước | Spec chưa nói. Mặc định không giảm |
| Q6 | Mở rộng ngoại lệ ADR-0003 để FastAPI phục vụ thêm `/journeys/rank` (nhận đặc trưng gồm cước quy đổi, không ghi tiền)? | Kiến trúc | Đồng ý, ghi vào ADR-0003 phần "Sửa đổi". Nếu không: phương án B |
| Q7 | Cần lưu lịch sử gợi ý hoặc lựa chọn của khách? | Thêm bảng | Không, đợt này không thêm bảng |
| Q8 | Có thêm điểm dừng demo để bảo đảm có chuyển tuyến bus ↔ metro trong dữ liệu seed? | Dữ liệu demo | Có, nhưng hỏi vì đổi dữ liệu seed |
| Q9 | Có dùng LLM chỉ để viết lại câu giải thích không? | Công cụ mới | Không, dùng mẫu câu |
| Q10 | Có dùng GTFS Hà Nội (World Bank/TUMI) để kiểm thử độ vững không? | Nguồn ngoài, giấy phép | Tùy chọn, kiểm giấy phép trước |

**Phương án B** (nếu `Q6` bị từ chối): bỏ `/journeys/rank` ở FastAPI, đặt toàn bộ utility và giải thích trong Java; Python chỉ dùng **offline** để ước lượng `β` và đánh giá (mục 10.3) rồi đưa `β` vào cấu hình. Mất phần "có service AI riêng" nhưng vẫn giữ nguyên chiều sâu khoa học và vẫn đúng ADR-0003 gốc. Đây là phương án an toàn nhất về kiến trúc.

---

## 13. Rủi ro và cách giảm

| Rủi ro | Xác suất | Giảm bằng |
|---|---|---|
| Không có hành trình nào có chuyển tuyến trong dữ liệu demo | Cao nếu chưa kiểm | Bước 2.3, hỏi `Q8` |
| Hội đồng hỏi "AI ở đâu, sao không phải deep learning" | Cao | Trả lời có căn cứ: mô hình lựa chọn rời rạc là chuẩn ngành giao thông, giải thích được, phù hợp khi không có dữ liệu lớn; deep learning không có dữ liệu để học. Đưa lộ trình nâng cấp lên LambdaMART khi có dữ liệu |
| Hội đồng hỏi "dữ liệu đâu" | Cao | Mục 6: nói thẳng là mô phỏng có kiểm soát, `β` từ văn liệu, nếu kịp có khảo sát |
| Hai bản utility (Java, Python) lệch nhau | Trung bình | Test đối chiếu chéo mục 8, bước 4 |
| Cước hiển thị lệch số đã khóa | Thấp nhưng nghiêm trọng | Chỉ gọi `FareCalculator`, test 8.595 / 18.625 |
| Hết thời gian | Trung bình | Cắt FastAPI (phương án B) trước, giữ RAPTOR + giải thích. Giữ lại ngày 19/11 dự phòng |
| Vi phạm quy trình (code trước khi `approve 2`) | Thấp | Hook chặn. Dùng `UniBot` |

---

## 14. Gợi ý cách trình bày với hội đồng (3 phút)

1. **Vấn đề:** một người, một thẻ, nhiều tuyến, nhưng app chưa nói "đi đường nào". (20 giây)
2. **Demo:** nhập Hà Đông → Hồ Gươm. Ba phương án hiện ra, gạt thanh "Tiết kiệm" thứ hạng đổi. Đăng nhập tài khoản có vé tháng, cước biên về 0 và thứ hạng đổi tiếp. (60 giây)
3. **Vì sao tin được:** thuật toán RAPTOR (trích Delling 2015), kiểm bằng vét cạn; cước chỉ do `FareCalculator` tính; AI không ghi số tiền, người dùng không bị trừ gì khi xem gợi ý. (40 giây)
4. **Số liệu:** bảng Top-1, MRR, NDCG của ba bộ xếp hạng (số thật từ lần chạy). (30 giây)
5. **Trung thực về giới hạn:** dữ liệu hành vi là mô phỏng; hướng phát triển: Isolation Forest và dự báo khi có dữ liệu vận hành. (30 giây)

---

## 15. Danh sách việc bàn giao (checklist)

- [ ] Người vận hành đã trả lời `Q0`–`Q10`, có Jira key.
- [ ] `approve 1`, `approve 2` ghi trong `SESSION.md`.
- [ ] `JourneyPlanner` có test đối chiếu vét cạn xanh.
- [ ] Cước hành trình khớp 8.595 và 18.625 ở ca đã khóa.
- [ ] Kiểm tra bất biến tiền (không dòng sổ mới).
- [ ] Fallback khi FastAPI lỗi có test.
- [ ] Bảng số đo Top-1, MRR, NDCG từ lần chạy thật, kèm seed.
- [ ] Mục "Dữ liệu mô phỏng" và "Giới hạn" trong báo cáo.
- [ ] Migration mới cho `tblAiModelRegistry` (không sửa `V21`).
- [ ] Nhật ký thay đổi thiết kế trong `docs/database/10-ai.md`, `SPECS.md`, `DELIVERY.md`.
- [ ] OpenAPI đã export, `docs/api/` đã stage.
- [ ] Người vận hành tự commit sau `approve 5` (agent không commit).

---

## 16. Ghi chú bổ sung (13/11/2026): hướng 2, thêm "cửa trước" cho tình huống người lạ đường

Giáo viên nêu tình huống: *người không biết đường, có địa chỉ hiện tại, muốn đến vị trí A, AI hỗ trợ chỉ đường.* Đối chiếu với tài liệu này:

| Điều giáo viên cần | Tài liệu này đã có chưa |
|---|---|
| Tìm các cách đi giữa hai điểm, có chuyển tuyến | Có (mục 5.1, 7.3: RAPTOR) |
| Xếp hạng theo khách, có vé tháng và ví | Có (mục 5.2) |
| Giải thích "vì sao đề xuất" | Có (mục 5.4, mẫu câu) |
| **Nhập địa chỉ hiện tại và nơi cần đến** | **Chưa.** Đầu vào là `originStopId` và `destinationStopId` (mục 7.2), khách phải biết trước trạm |
| **Đoạn đi bộ từ chỗ đứng ra trạm và từ trạm cuối đến nơi cần đến** | **Chưa.** Đi bộ chỉ được tính khi chuyển tuyến (mục 8, bước 2) |
| **Hướng dẫn từng bước dạng câu** | **Chưa.** Kết quả là bảng so sánh phương án |

Hướng 2 được đề xuất: **giữ nguyên lõi ở tài liệu này** và thêm lớp phía trước: nhập điểm đi bằng "Vị trí của tôi", tên địa điểm demo hoặc chọn trạm; tìm vài trạm gần nhất ở hai đầu cùng đoạn đi bộ; truyền tập trạm đó vào `JourneyPlanner`; sinh hướng dẫn từng bước bằng mẫu câu (không LLM). Cách làm chi tiết, luồng dữ liệu, các bước code, ca kiểm thử và câu hỏi cần chốt (`Q11` đến `Q16`) nằm ở **`05-huong-dan-tich-hop-goi-y-hanh-trinh-tu-dia-chi.md`**.

Hiện trạng đã kiểm trong repo khi viết ghi chú này: `GET /stops` chưa trả tọa độ (chỉ `stop-sequence` theo tuyến có), chưa có API hoặc bảng địa điểm. Quyết định mở rộng phạm vi (`Q0`) đã chốt ngày 13/11/2026 (xem tài liệu `05` mục 9.2); khi mở task code phải ghi vào nhóm P0 và nhật ký thiết kế theo `CLAUDE.md`.
