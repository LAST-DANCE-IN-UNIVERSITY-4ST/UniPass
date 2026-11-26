# Đề xuất tính năng AI: UniPass Guard, phát hiện gian lận quẹt thẻ có vòng đời model

| Mục | Nội dung |
|---|---|
| Người thực hiện đề xuất | Tuấn Anh (chờ xác nhận, xem Q1) |
| Ngày viết | 25/11/2026 |
| Trạng thái | **Đề xuất, chưa phải spec.** Chưa có Jira key. Muốn làm phải chạy `UniBot <jira-key> ...` qua đủ 5 bước |
| Hạn | Đóng băng code 18/12/2026, bảo vệ 25/12/2026 |

Quy ước trong file: câu có dẫn file `docs/...` hoặc mã nguồn là **sự thật của dự án**. Câu có nhãn **[Q#]** là **giả định chờ quyết định** (bảng câu hỏi ở mục 15). Công thức toán có dẫn bài báo gốc. Con số ví dụ trong mục 3 và mục 9 là **ví dụ minh họa để tính tay**, không phải kết quả đã chạy.

---

> Đọc thêm: `uni-97-huong-dan-tong-hop.md` (một file duy nhất: câu chuyện, kiến trúc, bảng cơ sở dữ liệu, ví dụ tính từng bước, nguồn số liệu, câu hỏi cần trả lời trước khi code UNI-97).

## Mục lục

1. [Tóm tắt một trang](#1-tóm-tắt-một-trang)
2. [Bài toán trong UniPass và khoảng trống hiện tại](#2-bài-toán-trong-unipass-và-khoảng-trống-hiện-tại)
3. [Cơ sở lý thuyết và toán](#3-cơ-sở-lý-thuyết-và-toán)
4. [Đặc trưng lấy từ dữ liệu UniPass](#4-đặc-trưng-lấy-từ-dữ-liệu-unipass)
5. [Dữ liệu huấn luyện: bộ mô phỏng có nhãn](#5-dữ-liệu-huấn-luyện-bộ-mô-phỏng-có-nhãn)
6. [Kiến trúc](#6-kiến-trúc)
7. [Vòng đời model: train, đánh giá, shadow, thăng cấp, retrain](#7-vòng-đời-model)
8. [Màn hình](#8-màn-hình)
9. [Ví dụ thực tế từ đầu đến cuối](#9-ví-dụ-thực-tế-từ-đầu-đến-cuối)
10. [Kiểm thử](#10-kiểm-thử)
11. [Model card](#11-model-card)
12. [Lộ trình 3 tuần và phương án cắt giảm](#12-lộ-trình)
13. [Rủi ro, giới hạn, pháp lý](#13-rủi-ro-giới-hạn-pháp-lý)
14. [Chuẩn bị cho buổi bảo vệ](#14-chuẩn-bị-cho-buổi-bảo-vệ)
15. [Câu hỏi mở](#15-câu-hỏi-mở)
16. [Tài liệu tham khảo](#16-tài-liệu-tham-khảo)

---

## 1. Tóm tắt một trang

**Một câu:** UniPass Guard chấm điểm rủi ro gian lận cho từng thẻ (QR ảo hoặc thẻ NFC) dựa trên hành vi quẹt, giải thích vì sao điểm cao, để nhân viên xem xét, và **tự quản lý model** của nó: train, đo Precision, Recall, F1, chạy thử song song (shadow), chỉ thăng cấp khi đạt ngưỡng và có người duyệt, rồi **retrain** từ phán quyết của nhân viên.

**Vì sao đây là tính năng đáng chọn nhất:**

| Lý do | Căn cứ |
|---|---|
| Thiết kế database xếp "phát hiện bất thường quẹt (rule → Isolation Forest)" ở ưu tiên **số 2**. Ưu tiên số 1 (gợi ý vé) đã bị gỡ ở UNI-96 | `docs/database/10-ai.md` mục 1 |
| `tblAiModelRegistry` đã có cột `Metrics` (precision/recall) và trạng thái `SHADOW`, `ACTIVE`, `RETIRED`. Thiết kế đã chừa chỗ cho quản lý vòng đời model, nhưng chưa có code dùng | `docs/database/10-ai.md` mục 4.1 |
| Luật hiện tại chỉ xét **thời gian**, bỏ qua **quãng đường**, trong khi yêu cầu nói "thời gian không đủ để đi giữa hai điểm". Điểm rủi ro cố định `0.75` | `FraudTravelAlertServiceImpl.java`, `docs/specs/bao/srs-10b-canh-bao-gian-lan.md` UP-AI-03 |
| Không đụng tiền. Đúng nguyên tắc "AI không ghi số tiền" và UP-AI-04 "sau khi sinh cảnh báo, không có dòng sổ mới, chuyến không đổi" | `CLAUDE.md`, srs-10b |
| Dùng lại hạ tầng có sẵn: FastAPI `api/` đã có `scikit-learn`, `numpy`, `joblib`; server đã biết gọi FastAPI và có đường lui khi FastAPI tắt | `api/pyproject.toml`, `docker-compose.yml` |
| Có đầy đủ "chất học thuật" để bảo vệ: bài báo gốc, công thức, quy trình đánh giá chuẩn cho dữ liệu lệch lớp, MLOps, giải thích được, công bằng, pháp lý | Mục 3, 13, 16 |

**Điểm khác biệt khi trình bày với hội đồng:** không phải "nhóm em dùng AI", mà là "nhóm em **đo được** AI tốt hơn luật cũ bao nhiêu, **kiểm soát được** khi nào model mới được lên, và **giải thích được** từng cảnh báo".

---

## 2. Bài toán trong UniPass và khoảng trống hiện tại

### 2.1 Các kiểu gian lận có thể xảy ra

Danh sách loại cảnh báo lấy từ cột `AlertType` của `tblFraudAlert` (`docs/database/10-ai.md` mục 4.3). Cách hiểu từng loại trong bối cảnh UniPass là đề xuất của file này **[Q6]**.

| `AlertType` | Hành vi | Dấu hiệu trong dữ liệu |
|---|---|---|
| `PASS_SHARING` | Nhiều người dùng chung một tài khoản hoặc vé tháng | Hai chuyến `OPEN` cùng lúc, nhiều thiết bị khác nhau trong thời gian ngắn |
| `IMPOSSIBLE_TRAVEL` | Hai lần quẹt ở hai nơi xa nhau, thời gian không đủ để đi | Tốc độ suy ra (quãng đường chia thời gian) vượt mức thực tế |
| `DUPLICATE_TAP` | Gửi lại bản ghi quẹt offline có sửa đổi | Trùng `(DeviceId, DeviceSeq)` nhưng nội dung khác (`docs/database/10-ai.md` mục 4.3) |
| `EXCESSIVE_INFERRED_EXIT` | Tỷ lệ chuyến "quên quẹt ra" cao bất thường | `tblRide.ExitInferred` |
| `VELOCITY` | Số lần quẹt dồn dập | Số quẹt mỗi giờ vượt xa mức bình thường |
| (đề xuất) chia sẻ ảnh chụp QR | QR ảo đổi mỗi 30 giây (`CLAUDE.md`). Chụp màn hình gửi người khác sẽ hay bị từ chối vì hết hạn | Nhiều dòng `tblTapAttempt.ResultCode = QR_CODE_EXPIRED` |

### 2.2 Luật hiện tại làm được gì

Đọc từ `server/src/main/java/vn/unipass/service/impl/FraudTravelAlertServiceImpl.java` và `application.properties`:

- Sau mỗi lần quẹt `ALLOW`, nếu lần quẹt `ALLOW` trước của cùng thẻ cách dưới `unipass.ride.fraud-min-travel-seconds` (mặc định **60 giây**) thì ghi một `tblFraudAlert`.
- Loại `IMPOSSIBLE_TRAVEL`, độ nghiêm trọng `MEDIUM`, **điểm rủi ro luôn là `0.75000`**, model `IMPOSSIBLE_TRAVEL_RULE`.

**Nguồn của các con số này (đã đối chiếu, không được nói nhiều hơn):**

| Con số | Nguồn thật | Mức độ có căn cứ |
|---|---|---|
| 60 giây | Ô Answer Q1 của `.vibe/UNI-100/SPECS.md` ("a. `UNIPASS_FRAUD_MIN_TRAVEL_SECONDS = 60(s)`"). `docs/database/10-ai.md` mục 4.3 và srs-10b mục 5.1 **không có số** (`.vibe/UNI-58/SPECS.md` Q7 ghi "im số") | **Giá trị demo do người vận hành chọn**, không rút ra từ dữ liệu hay luật. Đổi được qua biến môi trường |
| `0.75000` | **Không tìm thấy nguồn** trong `docs/` hay `.vibe/`. Chỉ có hằng số viết cứng ở `FraudTravelAlertServiceImpl.java` | **Chưa có căn cứ.** Không trình bày như kết quả đo hay hiệu chỉnh |
| `MEDIUM` | Không tìm thấy nguồn tương tự | Chưa có căn cứ |

Luật 60 giây cũng **không xét quãng đường**: hai lần quẹt cùng một điểm dừng cách nhau 30 giây cũng bị báo. Vì vậy tên "di chuyển bất khả thi" chỉ đúng khi có đặc trưng F4 (tốc độ suy ra từ Haversine, mục 4). Việc chốt ngưỡng tốc độ là **[Q6]**, và nguồn của điểm 0.75 là **[Q11]**.
- `FraudAlertController` chỉ có `GET /fraud-alerts` (quyền `FRAUD:VIEW`), **chưa có thao tác duyệt** cảnh báo.

### 2.3 Khoảng trống

| # | Khoảng trống | Hậu quả |
|---|---|---|
| G1 | Không xét quãng đường. Hai lần quẹt cách 2 phút ở hai đầu thành phố không bị bắt, hai lần quẹt cách 50 giây ở hai cửa cạnh nhau lại bị bắt | Vừa bỏ sót vừa báo nhầm |
| G2 | Điểm cố định 0.75 | Không xếp hạng được cảnh báo nào nên xem trước |
| G3 | Chỉ một dấu hiệu | Không bắt được chia sẻ QR, quẹt dồn dập, nhiều thiết bị |
| G4 | Không đo được chất lượng | Không ai biết luật bắt đúng bao nhiêu phần trăm |
| G5 | Không có vòng phản hồi | Nhân viên không đánh dấu được "đúng" hay "nhầm", hệ thống không học được |
| G6 | Không quản lý version | Đổi ngưỡng là đổi code, không có lịch sử, không rollback |

UniPass Guard lấp đủ 6 khoảng trống này.

---

## 3. Cơ sở lý thuyết và toán

### 3.1 Phát hiện bất thường là gì

Phát hiện bất thường (anomaly detection) là tìm các mẫu dữ liệu không khớp với hành vi được xem là bình thường. Chandola, Banerjee và Kumar (2009) phân ba nhóm cách tiếp cận theo nhãn: **có giám sát** (có nhãn cả bình thường lẫn bất thường), **bán giám sát** (chỉ có nhãn bình thường) và **không giám sát** (không có nhãn). Gian lận rơi đúng vào trường hợp khó: nhãn rất hiếm, đến muộn, và kẻ gian đổi chiêu theo thời gian.

Bolton và Hand (2002) trong bài tổng quan về phát hiện gian lận bằng thống kê nhấn mạnh hai điều vẫn đúng đến nay: dữ liệu cực kỳ lệch lớp, và cần kết hợp phương pháp không giám sát (bắt mẫu mới) với có giám sát (chính xác trên mẫu đã biết).

Dal Pozzolo và cộng sự (IEEE TNNLS, 2017) mô hình hóa một hệ thống phát hiện gian lận thẻ "thực tế" với ba vấn đề phải giải cùng lúc: **lệch lớp**, **trôi khái niệm** (concept drift) và **nhãn đến chậm** (verification latency). Điểm quan trọng nhất họ chỉ ra: nhãn mới nhất chỉ đến từ **tương tác cảnh báo và phản hồi** của điều tra viên. Đó chính là vòng phản hồi mà UniPass Guard xây dựng.

### 3.2 Vì sao chọn ba tầng model

| Tầng | Phương pháp | Cần nhãn | Vai trò |
|---|---|---|---|
| 0 | Luật hiện có (+ bản nâng cấp có quãng đường) | Không | **Baseline** để so sánh, luôn chạy, không bao giờ tắt |
| 1 | Isolation Forest (Liu, Ting, Zhou 2008) | Không | Bắt mẫu lạ chưa có luật nào mô tả |
| 2 | Random Forest (Breiman 2001) hoặc Histogram Gradient Boosting | Có | Chính xác hơn trên các mẫu đã biết, có độ quan trọng đặc trưng |

Cả ba nằm trong `scikit-learn`, thư viện đã có trong `api/pyproject.toml`. **Không cần thêm thư viện để làm phần lõi.**

Vì sao không dùng deep learning (autoencoder, LSTM, GNN): dữ liệu dạng bảng, ít mẫu, không có nhãn thật. Với dữ liệu bảng, các model cây vẫn là lựa chọn mạnh và dễ giải thích. Deep learning sẽ tốn thời gian và khó giải thích trước hội đồng. Nên đưa vào mục "hướng phát triển".

### 3.3 Isolation Forest: lý thuyết và toán

**Ý tưởng** (Liu, Ting, Zhou, ICDM 2008): điểm bất thường "ít và khác", nên **dễ bị cô lập**. Chia ngẫu nhiên không gian dữ liệu nhiều lần thì điểm bất thường bị tách riêng sau rất ít lần chia, còn điểm bình thường nằm giữa đám đông phải chia nhiều lần.

**Cách xây một cây cô lập (iTree):**

1. Lấy ngẫu nhiên ψ mẫu (bài báo dùng ψ = 256).
2. Chọn ngẫu nhiên một đặc trưng q, chọn ngẫu nhiên ngưỡng p nằm giữa min và max của q.
3. Chia thành hai nhánh: q < p và q ≥ p.
4. Lặp lại cho tới khi mỗi nút còn một mẫu hoặc đạt độ sâu giới hạn.

Rừng gồm t cây (bài báo dùng t = 100).

**Độ dài đường đi** h(x): số cạnh đi từ gốc tới lá chứa x.

**Hằng số chuẩn hóa** c(n): độ dài trung bình của một lần tìm kiếm không thành công trên cây nhị phân tìm kiếm có n nút:

$$
c(n) = 2H(n-1) - \frac{2(n-1)}{n}, \qquad H(i) \approx \ln(i) + 0.5772156649
$$

**Điểm bất thường:**

$$
s(x, n) = 2^{-\frac{E[h(x)]}{c(n)}}
$$

Trong đó E[h(x)] là trung bình h(x) trên t cây.

- E[h(x)] → 0 thì s → 1: rất bất thường.
- E[h(x)] = c(n) thì s = 0.5: không rõ ràng.
- E[h(x)] → n − 1 thì s → 0: rất bình thường.

**Tính tay với ψ = 256:**

$$
H(255) \approx \ln 255 + 0.5772 = 5.5413 + 0.5772 = 6.1185
$$

$$
c(256) = 2 \times 6.1185 - \frac{2 \times 255}{256} = 12.2370 - 1.9922 = 10.2448
$$

| E[h(x)] trung bình | Phép tính | s(x) | Diễn giải |
|---|---|---|---|
| 3.0 | 2^(−3.0 / 10.2448) = 2^(−0.2928) | **0.816** | Bị cô lập rất sớm, nghi ngờ cao |
| 10.2448 | 2^(−1) | **0.500** | Ranh giới |
| 14.0 | 2^(−14.0 / 10.2448) = 2^(−1.3665) | **0.388** | Bình thường |

**Ghi chú triển khai:** `sklearn.ensemble.IsolationForest` trả về `score_samples` là **số âm** của điểm s trong bài báo (càng âm càng bất thường), và `decision_function` dịch theo tham số `contamination`. Khi đưa ra màn hình, đổi về thang 0–1 của bài báo để nhân viên dễ hiểu **[Q7]**.

**Ưu điểm phù hợp UniPass:** không cần nhãn, độ phức tạp tuyến tính theo số mẫu, nhanh, ít tham số. **Nhược điểm:** không biết "bất thường" nào là gian lận, nên phải kết hợp với tầng 2 và với phản hồi của nhân viên.

**Cùng hướng trong ngành vận tải:** một báo cáo năm 2025 (arXiv 2510.23619) dùng khung học không giám sát nhiều "chuyên gia", trong đó có Isolation Forest, để phát hiện gian lận vé ngắn (short ticketing) trên đường sắt Anh từ dữ liệu vào và ra của 100 ga, đúng vì không có dữ liệu nhãn. Đây là tiền lệ trực tiếp cho lựa chọn của UniPass.

### 3.4 Random Forest và Gradient Boosting

**Random Forest** (Breiman 2001): tập hợp nhiều cây quyết định, mỗi cây học trên một mẫu bootstrap và chỉ xét một tập con ngẫu nhiên các đặc trưng ở mỗi lần chia. Dự đoán là trung bình xác suất của các cây:

$$
\hat{p}(y = 1 \mid x) = \frac{1}{T}\sum_{t=1}^{T} p_t(y = 1 \mid x)
$$

**Histogram Gradient Boosting** (`sklearn.ensemble.HistGradientBoostingClassifier`, lấy cảm hứng từ LightGBM, Ke và cộng sự 2017): xây cây lần lượt, mỗi cây sửa lỗi của tổng các cây trước:

$$
F_m(x) = F_{m-1}(x) + \eta \cdot h_m(x)
$$

Trong đó h_m khớp với gradient âm của hàm mất mát log-loss, η là tốc độ học.

**Xử lý lệch lớp:** dùng `class_weight="balanced"`, tức trọng số mỗi lớp là n / (k · n_lớp). Ví dụ 10.000 thẻ, 50 gian lận, k = 2 lớp:

$$
w_{\text{gian lận}} = \frac{10000}{2 \times 50} = 100, \qquad w_{\text{bình thường}} = \frac{10000}{2 \times 9950} \approx 0.5025
$$

Mỗi mẫu gian lận "nặng" gấp khoảng 199 lần mẫu bình thường khi tính mất mát.

### 3.5 Chỉ số đánh giá: vì sao không dùng Accuracy

**Ma trận nhầm lẫn:**

| | Thực tế gian lận | Thực tế bình thường |
|---|---|---|
| **Dự đoán gian lận** | TP | FP (báo nhầm) |
| **Dự đoán bình thường** | FN (bỏ sót) | TN |

**Công thức:**

$$
\text{Precision} = \frac{TP}{TP + FP}, \qquad \text{Recall} = \frac{TP}{TP + FN}
$$

$$
F_1 = \frac{2 \cdot P \cdot R}{P + R}, \qquad F_\beta = \frac{(1 + \beta^2) \cdot P \cdot R}{\beta^2 \cdot P + R}
$$

F2 (β = 2) coi Recall quan trọng gấp đôi Precision.

**Bẫy Accuracy, ví dụ có thật:** bộ dữ liệu gian lận thẻ tín dụng của ULB (Kaggle) có 492 giao dịch gian lận trên 284.807 giao dịch, tức 0,172%. Một "model" luôn trả lời "bình thường" đạt Accuracy 99,83% nhưng không bắt được vụ nào. Chính trang dữ liệu khuyên dùng diện tích dưới đường Precision-Recall (AUPRC) thay cho Accuracy.

**Tính tay, ví dụ minh họa:** 10.000 thẻ, 50 thẻ gian lận. Model gắn cờ 60 thẻ, đúng 40.

| Đại lượng | Giá trị |
|---|---|
| TP / FP / FN / TN | 40 / 20 / 10 / 9.930 |
| Precision | 40 / 60 = **0,667** |
| Recall | 40 / 50 = **0,800** |
| F1 | 2 × 0,667 × 0,8 / (0,667 + 0,8) = **0,727** |
| F2 | 5 × 0,667 × 0,8 / (4 × 0,667 + 0,8) = 2,667 / 3,467 = **0,769** |
| Accuracy | (40 + 9.930) / 10.000 = **99,70%** |
| Accuracy của "luôn nói bình thường" | 9.950 / 10.000 = **99,50%** |

Accuracy hai bên chênh 0,2 điểm, nghe như không khác gì nhau. Recall thì 0,8 so với 0. Đây là lý do UniPass Guard **báo cáo P, R, F1, F2, PR-AUC, không báo cáo Accuracy làm chỉ số chính**.

**PR-AUC thay vì ROC-AUC:** Saito và Rehmsmeier (PLOS ONE, 2015) chỉ ra đường ROC dễ gây hiểu lầm trên dữ liệu lệch lớp vì FPR luôn nhỏ khi TN khổng lồ, còn đường Precision-Recall phản ánh đúng tỷ lệ đúng trong số các cảnh báo, sát với điều người dùng quan tâm.

Average Precision (cách `sklearn.metrics.average_precision_score` tính PR-AUC):

$$
AP = \sum_n (R_n - R_{n-1}) \cdot P_n
$$

**Precision@k (độ chính xác trên k cảnh báo đầu):** nhân viên chỉ xem được k cảnh báo mỗi ngày. Dal Pozzolo và cộng sự dùng độ chính xác trên nhóm cảnh báo được điều tra làm thước đo chính vì đó là chi phí thật. UniPass Guard báo cáo thêm P@k với k là năng lực xem xét mỗi ngày **[Q3]**.

### 3.6 Chọn ngưỡng theo chi phí

Điểm rủi ro là số liên tục; cần một ngưỡng τ để quyết định có tạo cảnh báo hay không. Chọn τ làm cực tiểu tổng chi phí:

$$
\text{Cost}(\tau) = c_{FN} \cdot FN(\tau) + c_{FP} \cdot FP(\tau)
$$

- c_FP: công nhân viên xem một cảnh báo nhầm, và phiền cho hành khách bị nghi oan.
- c_FN: thiệt hại khi bỏ sót một vụ gian lận.

**Ví dụ minh họa** (tỷ lệ chi phí giả định c_FN = 5, c_FP = 1, cần nghiệp vụ quyết định **[Q3]**):

| τ | TP | FP | FN | Cost = 5·FN + 1·FP |
|---|---|---|---|---|
| 0,9 | 25 | 3 | 25 | 128 |
| 0,7 | 40 | 20 | 10 | **70** |
| 0,5 | 46 | 90 | 4 | 110 |

Chọn τ = 0,7. Trên màn hình, **thanh trượt ngưỡng** cho thấy P, R và Cost đổi theo τ ngay lập tức.

### 3.7 Giải thích từng cảnh báo

**Mức tối thiểu, không cần thư viện mới: mã lý do theo độ lệch chuẩn hóa vững** (robust z-score, Iglewicz và Hoaglin 1993):

$$
z_j = \frac{0.6745 \cdot (x_j - \text{median}_j)}{\text{MAD}_j}, \qquad \text{MAD}_j = \text{median}(|x_j - \text{median}_j|)
$$

Đặc trưng nào có |z| lớn nhất thì đưa lên làm lý do. Dùng median và MAD thay vì trung bình và độ lệch chuẩn vì chính các điểm gian lận làm lệch trung bình. Ví dụ: số thiết bị khác nhau trong 10 phút có median = 1, MAD = 0,5; thẻ đang xét có 5 thiết bị: z = 0,6745 × (5 − 1) / 0,5 = **5,40**, cao hơn nhiều so với ngưỡng 3,5 mà Iglewicz và Hoaglin gợi ý.

**Mức toàn cục:** `sklearn.inspection.permutation_importance` cho biết đặc trưng nào quan trọng nhất với cả model.

**Mức nâng cao (cần duyệt thư viện `shap`):** SHAP (Lundberg và Lee, NeurIPS 2017) chia phần đóng góp của mỗi đặc trưng theo giá trị Shapley của lý thuyết trò chơi:

$$
\phi_i = \sum_{S \subseteq F \setminus \{i\}} \frac{|S|!\,(|F| - |S| - 1)!}{|F|!} \left[ f(S \cup \{i\}) - f(S) \right]
$$

Tổng các φ_i cộng với giá trị nền đúng bằng đầu ra của model, nên lời giải thích "cộng lại khớp". Thư viện `shap` chưa có trong repo, phải duyệt trước theo `docs/agent/orchestrator.md` **[Q8]**.

### 3.8 Trôi dữ liệu và trôi khái niệm

Gama và cộng sự (ACM Computing Surveys, 2014) phân biệt: **trôi dữ liệu** (phân phối đầu vào P(X) đổi, ví dụ mở tuyến metro mới) và **trôi khái niệm** (quan hệ P(Y | X) đổi, ví dụ kẻ gian đổi chiêu). Cả hai đều làm model cũ kém dần nên cần theo dõi và retrain.

**Population Stability Index (PSI)** cho từng đặc trưng, chia thành các khoảng:

$$
PSI = \sum_{i=1}^{B} (a_i - e_i) \cdot \ln\frac{a_i}{e_i}
$$

Trong đó e_i là tỷ lệ mẫu ở khoảng i lúc train, a_i là tỷ lệ hiện tại.

**Tính tay, 3 khoảng:** e = (0,5; 0,3; 0,2), a = (0,4; 0,3; 0,3):

$$
(0.4 - 0.5)\ln\frac{0.4}{0.5} + 0 + (0.3 - 0.2)\ln\frac{0.3}{0.2} = 0.0223 + 0.0405 = 0.0629
$$

Ngưỡng kinh nghiệm phổ biến trong ngành tín dụng: dưới 0,10 là ổn định, 0,10 đến 0,25 là thay đổi vừa, trên 0,25 là thay đổi lớn và cần hành động. Lưu ý trung thực: các ngưỡng này là **quy ước kinh nghiệm, không có cơ sở kiểm định thống kê** và bị phê bình vì không xét cỡ mẫu (Journal of Risk Model Validation; arXiv 2303.01227). Khi trình bày, nói rõ đây là quy ước.

### 3.9 MLOps: vì sao cần một "server quản lý model"

Sculley và cộng sự (NeurIPS 2015, "Hidden Technical Debt in Machine Learning Systems") chỉ ra: trong một hệ thống ML thật, phần code model chỉ là một phần nhỏ. Phần lớn là thu thập dữ liệu, trích đặc trưng, theo dõi, cấu hình, phục vụ. Họ cảnh báo các rủi ro: vòng phản hồi ẩn, phụ thuộc dữ liệu, thế giới bên ngoài thay đổi.

Google Cloud ("MLOps: Continuous delivery and automation pipelines in machine learning") chia ba mức:

| Mức | Mô tả | UniPass Guard |
|---|---|---|
| 0 | Thủ công: train bằng notebook, copy model lên | Đây là cách UNI-37 đang làm |
| 1 | Tự động hóa pipeline ML, huấn luyện liên tục (continuous training) | **Mục tiêu của đề xuất** |
| 2 | Tự động CI/CD cho cả pipeline | Hướng phát triển |

Breck và cộng sự (IEEE Big Data 2017, "The ML Test Score") đưa ra 28 phép kiểm tra cho độ sẵn sàng production, chia nhóm dữ liệu, model, hạ tầng, giám sát. Mục 10 chọn ra các phép kiểm tra làm được trong 3 tuần.

Mitchell và cộng sự (FAT* 2019, "Model Cards for Model Reporting") đề xuất mỗi model kèm một "thẻ model" ghi mục đích, dữ liệu, chỉ số, giới hạn, đánh giá theo nhóm. Mục 11 là thẻ model của UniPass Guard.

### 3.10 Dữ liệu thẻ thông minh trong vận tải công cộng

Pelletier, Trépanier và Morency (Transportation Research Part C, 2011) tổng quan việc dùng dữ liệu thẻ thông minh trong vận tải công cộng: dữ liệu từ hệ thống thu vé tự động giúp từ vận hành hằng ngày tới chiến lược mạng lưới, nhưng phần mềm thường đóng và riêng từng nơi, và thường thiếu thông tin nhân khẩu học. Điều này giải thích vì sao **không có bộ dữ liệu gian lận vé công khai chuẩn** để huấn luyện, và vì sao cần bộ mô phỏng (mục 5).

---

## 4. Đặc trưng lấy từ dữ liệu UniPass

Mỗi đặc trưng tính theo **một thẻ** (`FareMediumId`) trong một cửa sổ thời gian. Cột nguồn lấy từ `docs/database/07-afc-events-rides.md` và `02-organization-network.md`. Danh sách đặc trưng và cửa sổ là đề xuất **[Q6]**.

| # | Tên | Công thức | Nguồn | Bắt được |
|---|---|---|---|---|
| F1 | `taps_per_hour_max` | Số `tblTapEvent` `ALLOW` lớn nhất trong một giờ, cửa sổ 24 giờ | `tblTapEvent.TappedAt`, `ResultCode` | `VELOCITY` |
| F2 | `distinct_devices_10m_max` | Số `DeviceId` khác nhau lớn nhất trong 10 phút | `tblTapEvent.DeviceId` | `PASS_SHARING` |
| F3 | `min_inter_tap_seconds` | Khoảng cách nhỏ nhất giữa hai lần quẹt `ALLOW` | `tblTapEvent.TappedAt` | Luật cũ |
| F4 | `max_implied_speed_kmh` | max(khoảng cách Haversine / Δt) giữa hai lần quẹt liên tiếp ở hai điểm khác nhau | `tblTapEvent.StopId`, `tblStop.Latitude`, `Longitude` | `IMPOSSIBLE_TRAVEL`, sửa khoảng trống G1 |
| F5 | `overlapping_open_rides` | Số cặp chuyến chồng thời gian | `tblRide.Status = OPEN`, thời điểm lên | `PASS_SHARING` |
| F6 | `qr_expired_attempts_24h` | Số `tblTapAttempt` có `ResultCode = QR_CODE_EXPIRED` | `tblTapAttempt` | Chia sẻ ảnh chụp QR |
| F7 | `deny_attempts_24h` | Tổng lượt bị từ chối | `tblTapAttempt` | Thử nhiều lần |
| F8 | `exit_inferred_ratio_7d` | Số chuyến `ExitInferred = true` / tổng chuyến, 7 ngày | `tblRide.ExitInferred` | `EXCESSIVE_INFERRED_EXIT` |
| F9 | `offline_tap_ratio_7d` | Số quẹt `IsOffline` / tổng quẹt | `tblTapEvent.IsOffline` | `DUPLICATE_TAP` |
| F10 | `night_ride_ratio_7d` | Tỷ lệ chuyến trong khung đêm | `tblRide` | Ngữ cảnh |
| F11 | `rides_per_day_7d` | Số chuyến trung bình mỗi ngày | `tblRide` | Ngữ cảnh |

### 4.1 Khoảng cách Haversine (cho F4)

$$
a = \sin^2\!\left(\frac{\Delta\varphi}{2}\right) + \cos\varphi_1 \cos\varphi_2 \sin^2\!\left(\frac{\Delta\lambda}{2}\right), \qquad d = 2R \cdot \operatorname{atan2}\!\left(\sqrt{a}, \sqrt{1 - a}\right)
$$

Với R = 6.371.000 m, φ là vĩ độ, λ là kinh độ (radian).

**Tính tay, hai điểm minh họa ở Hà Nội:** A (21,0285; 105,8542) khu Hoàn Kiếm và B (21,0362; 105,7906) khu Cầu Giấy.

| Bước | Giá trị |
|---|---|
| Δφ = 0,0077° | 1,3439 × 10⁻⁴ rad |
| Δλ = −0,0636° | −1,1100 × 10⁻³ rad |
| sin²(Δφ/2) | 4,515 × 10⁻⁹ |
| cos φ₁ · cos φ₂ | 0,9334 × 0,9334 ≈ 0,8712 |
| sin²(Δλ/2) | 3,080 × 10⁻⁷ |
| a | 4,515 × 10⁻⁹ + 0,8712 × 3,080 × 10⁻⁷ ≈ 2,729 × 10⁻⁷ |
| c = 2·atan2(√a, √(1 − a)) | ≈ 1,0448 × 10⁻³ |
| d = R · c | ≈ **6.656 m** |

Kiểm tra chéo bằng phép xấp xỉ phẳng: Bắc-Nam 0,0077 × 111.195 ≈ 856 m, Đông-Tây 0,0636 × 111.195 × cos(21,03°) ≈ 6.600 m, √(856² + 6.600²) ≈ 6.655 m. Khớp.

Nếu thẻ quẹt ở A rồi quẹt ở B sau 240 giây: tốc độ = 6.656 / 240 = 27,7 m/s ≈ **99,8 km/h**. Xe buýt nội đô không đạt được. Luật cũ (ngưỡng 60 giây) **không bắt** trường hợp này, F4 bắt được. Ngưỡng tốc độ (ví dụ 60 km/h) là tham số **[Q6]**.

Quãng đường lưu dạng **số nguyên mét** cho khớp quy ước của dự án (`CLAUDE.md`). Phép tính này không liên quan đến cước, nên không đi qua `DistanceMetres` của phần tiền.

### 4.2 Nguyên tắc tránh lệch train và phục vụ

Sculley và cộng sự cảnh báo lệch giữa đặc trưng lúc train và lúc chạy thật (training-serving skew). Vì vậy **chỉ có một chỗ tính đặc trưng: Spring Boot**, bằng SQL trên dữ liệu quẹt. Cả dữ liệu mô phỏng (mục 5) lẫn dữ liệu thật đều đi qua đúng đoạn code này. FastAPI chỉ nhận ma trận đặc trưng, không tự tính lại.

---

## 5. Dữ liệu huấn luyện: bộ mô phỏng có nhãn

### 5.1 Vì sao phải mô phỏng

Không có dữ liệu gian lận vé thật được công bố cho Hà Nội, và mục 3.10 cho thấy dữ liệu thẻ vận tải thường đóng. Hướng làm có tiền lệ: **PaySim** (Lopez-Rojas, Elmir, Axelsson, EMSS 2016) là bộ mô phỏng giao dịch tiền di động dựa trên mẫu nhật ký thật của một dịch vụ ở châu Phi, sinh ra 6.362.620 giao dịch có nhãn gian lận. PaySim được dùng rộng rãi để nghiên cứu phát hiện gian lận khi dữ liệu thật không thể công khai. UniPass làm tương tự cho quẹt thẻ.

Bài học từ PaySim cần tránh: một số cột số dư trong PaySim phản ánh "đường tắt" của bộ mô phỏng, nên model học được quy luật của bộ mô phỏng chứ không phải của gian lận. UniPass Guard phải kiểm tra điều này (mục 10, phép kiểm tra T-D3).

### 5.2 Cách mô phỏng

1. **Hành khách bình thường** trên mạng tuyến seed: mỗi người có điểm "nhà" và "nơi làm" gần các điểm dừng, đi sáng và chiều với giờ lệch ngẫu nhiên, số chuyến mỗi ngày theo phân phối Poisson, thỉnh thoảng có chuyến phụ.
2. **Chèn gian lận** với tỷ lệ cấu hình được (ví dụ 1% số thẻ **[Q5]**), mỗi kiểu một kịch bản:

| Kịch bản | Cách sinh |
|---|---|
| `PASS_SHARING` | Một thẻ, hai lịch trình độc lập chạy song song |
| `IMPOSSIBLE_TRAVEL` | Hai quẹt ở hai điểm cách hơn 5 km trong vòng 3 đến 5 phút |
| Chia sẻ QR | Chuỗi lượt từ chối `QR_CODE_EXPIRED` trước một lượt `ALLOW` ở thiết bị khác |
| `VELOCITY` | Hàng chục lượt quẹt trong một giờ |
| `DUPLICATE_TAP` | Bản ghi offline gửi lại với `DeviceSeq` trùng |
| **Gian lận "mới"** (chỉ có trong tập test) | Một kiểu không xuất hiện lúc train, để đo khả năng bắt mẫu lạ của Isolation Forest |

3. **Ghi dữ liệu** vào cơ sở dữ liệu demo qua Spring, giống cờ `SEED_*` hiện có, và **lưu nhãn thật** để tính chỉ số. Nơi lưu nhãn là câu hỏi đổi schema **[Q2]**.
4. **Có seed ngẫu nhiên cố định** để ai chạy lại cũng ra cùng dữ liệu.

### 5.3 Chia tập train và test đúng cách

- **Chia theo thời gian:** train 3 tuần đầu, test tuần thứ 4. Không chia ngẫu nhiên, vì chia ngẫu nhiên để lọt thông tin tương lai vào lúc train.
- **Chia theo thẻ:** một thẻ chỉ nằm ở một phía (`GroupKFold` theo `FareMediumId`), tránh model "nhớ" thẻ.
- Báo cáo kết quả trên **hai tập**: tập mô phỏng giữ lại, và tập nhãn do nhân viên gán thật (khi có).

---

## 6. Kiến trúc

### 6.1 Tổng thể

```mermaid
flowchart LR
    subgraph Gate["Cổng quẹt và app"]
        T["Quẹt thẻ QR hoặc NFC"]
    end

    subgraph Spring["Spring Boot server"]
        TS["Tap service: ghép chuyến, tính cước"]
        RULE["Luật: IMPOSSIBLE_TRAVEL_RULE"]
        FE["Feature builder: SQL, nguồn duy nhất"]
        GS["Guard service: gọi chấm điểm, ghi cảnh báo"]
        REG["Registry service: ghi tblAiModelRegistry"]
        FB["Feedback API: duyệt cảnh báo"]
    end

    subgraph AI["FastAPI api/ - UniPass Guard"]
        SC["POST /fraud/score"]
        TR["POST /models/train"]
        RT["POST /models/retrain"]
        EV["Đánh giá: P, R, F1, F2, PR-AUC, P@k"]
        DR["Drift: PSI"]
        ART[("Artifact store: file joblib + sha256")]
    end

    DB[("PostgreSQL: tblTapEvent, tblTapAttempt, tblRide, tblStop, tblFraudAlert, tblAiModelRegistry")]
    UI["Next.js: màn cảnh báo, màn AI Ops"]

    T --> TS --> DB
    TS --> RULE --> DB
    TS -. "sau commit, bất đồng bộ" .-> GS
    GS --> FE --> DB
    GS --> SC --> ART
    SC --> GS --> DB
    UI --> FB --> DB
    UI --> REG
    REG --> TR --> EV --> ART
    REG --> DR
    REG --> DB
```

**Nguyên tắc phân vai:**

| Thành phần | Được làm | Không được làm |
|---|---|---|
| Spring Boot | Đọc dữ liệu quẹt, tính đặc trưng, ghi `tblFraudAlert` và `tblAiModelRegistry`, phân quyền | Không để kết quả AI đổi ví, chuyến, sổ cái |
| FastAPI | Train, chấm điểm, đánh giá, tính drift, lưu file model | **Không kết nối cơ sở dữ liệu** (nên không cần thêm driver Postgres), không đọc hay ghi tiền |
| Next.js | Hiển thị số API trả về | Không tự tính điểm hay chỉ số |

Thiết kế "FastAPI không chạm cơ sở dữ liệu" khớp nguyên tắc của `docs/database/10-ai.md` (AI chỉ đọc dữ liệu chỉ đọc, không FK từ bảng tiền sang bảng AI) và giữ đúng mẫu tích hợp hiện có (server gọi FastAPI qua URL cấu hình).

### 6.2 Luồng chấm điểm khi quẹt

```mermaid
sequenceDiagram
    participant G as Cổng quẹt
    participant S as Spring Tap service
    participant Q as Guard service
    participant F as FastAPI /fraud/score
    participant D as PostgreSQL

    G->>S: Quẹt vào
    S->>D: Ghi tap, mở chuyến, giữ cước
    S-->>G: ALLOW (không chờ AI)
    S->>Q: Sự kiện sau commit
    Q->>D: SQL đặc trưng F1..F11 của thẻ
    Q->>F: Vector đặc trưng + mã model ACTIVE
    alt FastAPI trả lời trong thời hạn
        F-->>Q: điểm, lý do, version model
        Q->>D: Nếu điểm >= ngưỡng: ghi tblFraudAlert
    else FastAPI tắt hoặc quá hạn
        Q->>D: Ghi log, chỉ còn luật
    end
```

**Quyết định quan trọng:** chấm điểm **sau khi** cổng đã trả `ALLOW`, chạy bất đồng bộ. AI không bao giờ làm chậm hay chặn việc qua cổng. Đây là cách giữ UP-AI-04.

Phương án đơn giản hơn cho MVP: chấm điểm **theo lô** (mỗi đêm hoặc khi bấm nút), không chấm từng lần quẹt **[Q9]**.

### 6.3 Pipeline train và retrain

**Train** tạo version đầu tiên hoặc đổi thuật toán, cấu hình. **Retrain** học lại bằng đúng thuật toán và cấu hình của version `ACTIVE`, trên cửa sổ dữ liệu mới có thêm nhãn của nhân viên, và ghi lại version gốc (`parentVersion`). Cả hai cùng đi qua pipeline dưới đây, cùng cổng chất lượng, và đều ra version mới ở trạng thái `SHADOW`.

```mermaid
flowchart TD
    A["Admin bấm Train hoặc Retrain, hoặc lịch, hoặc PSI vượt ngưỡng, hoặc đủ nhãn mới"] --> B["Spring xuất ma trận đặc trưng + nhãn theo cửa sổ thời gian"]
    B --> C["FastAPI: chia theo thời gian và theo thẻ"]
    C --> D1["Tầng 0: luật, làm baseline"]
    C --> D2["Tầng 1: Isolation Forest"]
    C --> D3["Tầng 2: Random Forest hoặc HistGB"]
    D1 --> E["Đánh giá trên tập test: P, R, F1, F2, PR-AUC, P@k, chi phí, công bằng"]
    D2 --> E
    D3 --> E
    E --> F{"Đạt cổng chất lượng?"}
    F -- Không --> G["Lưu kết quả, không thăng cấp"]
    F -- Có --> H["Lưu file model + sha256, Spring ghi dòng registry mới trạng thái SHADOW"]
```

### 6.4 Hợp đồng API của FastAPI (đề xuất)

| Method | Đường dẫn | Vào | Ra |
|---|---|---|---|
| POST | `/fraud/score` | `modelVersion`, danh sách `{fareMediumId, features}` | `{fareMediumId, score, reasons[], modelVersion}` |
| POST | `/models/train` | `features[][]`, `labels[]`, `timestamps[]`, `groups[]`, cấu hình | `modelVersion`, `metrics`, `artifactSha256` |
| POST | `/models/retrain` | `parentVersion`, `features[][]`, `labels[]`, `labelSources[]`, `timestamps[]`, `groups[]` (cấu hình lấy từ `parentVersion`) | `modelVersion`, `parentVersion`, `metrics`, `metricsVsParent`, `artifactSha256` |
| GET | `/models/{version}/metrics` | | P, R, F1, F2, PR-AUC, P@k, ma trận nhầm lẫn, các điểm đường PR |
| POST | `/drift` | Phân phối đặc trưng lúc train và hiện tại | PSI từng đặc trưng |

Các thao tác thăng cấp, rollback, duyệt cảnh báo nằm ở **Spring**, vì cần phân quyền và ghi `tblSystemLog`. Quyền mới (ví dụ `AI_MODEL:TRAIN`, `AI_MODEL:RETRAIN`, `AI_MODEL:PROMOTE`, `FRAUD:REVIEW`) thuộc phần RBAC của Kiên **[Q10]**.

### 6.5 Bảo mật

- File model `joblib` thực chất là pickle: nạp một file lạ có thể chạy code tùy ý (tài liệu scikit-learn về lưu model có cảnh báo điều này). Chỉ nạp file do chính hệ thống tạo, **kiểm tra sha256** ghi trong registry trước khi nạp.
- FastAPI chỉ nghe trong mạng Docker nội bộ, không mở cổng ra ngoài (giống service `ai` hiện có: `127.0.0.1:8000`).

---

## 7. Vòng đời model

### 7.1 Trạng thái

Trạng thái lấy đúng từ `tblAiModelRegistry.Status` (`docs/database/10-ai.md` mục 4.1). Mỗi version là một dòng mới, không sửa dòng đã dùng để chấm điểm (mục 3 của cùng file).

```mermaid
stateDiagram-v2
    [*] --> SHADOW: Train hoặc Retrain xong và đạt cổng offline
    SHADOW --> ACTIVE: Đạt cổng shadow và người khác duyệt
    SHADOW --> RETIRED: Không đạt hoặc bị thay
    ACTIVE --> RETIRED: Version mới lên hoặc rollback
    RETIRED --> ACTIVE: Rollback có duyệt
```

### 7.2 Cổng chất lượng (quality gate)

Một version **chỉ được thăng `ACTIVE`** khi đạt tất cả các điều kiện sau. Mọi con số là tham số chờ quyết định **[Q3]**.

| # | Điều kiện | Lý do |
|---|---|---|
| QG1 | F2 trên tập test ≥ F2 của version `ACTIVE` hiện tại | Không lùi chất lượng |
| QG2 | Recall ≥ R_min | Không bỏ sót quá nhiều |
| QG3 | Precision@k ≥ P_min | Không làm ngập nhân viên bằng báo nhầm |
| QG4 | Tỷ lệ cảnh báo giữa các nhóm `CoverageType` không chênh quá hệ số cho phép | Công bằng (mục 13.2) |
| QG5 | Chạy shadow ít nhất N ngày, không lỗi | Ổn định trên dữ liệu thật |
| QG6 | **Người duyệt khác người bấm Train hoặc Retrain** | Cùng tinh thần "người lập không tự duyệt" của bù trừ (`CLAUDE.md`) |

### 7.3 Chế độ shadow

Version `SHADOW` chấm điểm song song với version `ACTIVE` trên cùng dữ liệu, kết quả chỉ được lưu để so sánh, **không sinh cảnh báo**. Đây là cách các hệ thống production kiểm tra model mới mà không gây rủi ro. Nơi lưu điểm shadow là câu hỏi **[Q2]**.

### 7.4 Train và retrain: khác nhau và khi nào retrain

| | Train | Retrain |
|---|---|---|
| Dùng khi | Chưa có model, hoặc đổi thuật toán, đặc trưng, cấu hình | Model `ACTIVE` kém dần hoặc đã có thêm nhãn |
| Cấu hình | Người train chọn | Kế thừa từ `parentVersion`, không đổi |
| Dữ liệu | Cửa sổ thời gian do người train chọn | Cửa sổ trượt mới, gồm nhãn nhân viên, ghi nguồn nhãn |
| Báo cáo thêm | Chỉ số so với baseline luật | Chỉ số so với `parentVersion` trên cùng tập test |
| Kết quả | Version mới `SHADOW` | Version mới `SHADOW`, có `parentVersion` |

| Kích hoạt | Điều kiện |
|---|---|
| Lịch | Mỗi tuần **[Q3]** |
| Đủ nhãn mới | Có thêm ít nhất M nhãn từ nhân viên kể từ lần train trước |
| Trôi dữ liệu | PSI của một đặc trưng quan trọng > 0,25 |
| Thủ công | Admin bấm Retrain (hoặc Train khi đổi cấu hình) |

Retrain **không tự động thăng cấp**. Version mới luôn đi qua `SHADOW` và cổng chất lượng.

### 7.5 Vòng phản hồi

Nhân viên mở một cảnh báo, chuyển trạng thái `NEW → UNDER_REVIEW → CONFIRMED` hoặc `FALSE_POSITIVE` hoặc `DISMISSED` (các giá trị có sẵn trong `tblFraudAlert.Status`). `CONFIRMED` thành nhãn 1, `FALSE_POSITIVE` thành nhãn 0 cho lần retrain sau. Theo Dal Pozzolo và cộng sự, nhãn phản hồi và nhãn đến chậm có bản chất khác nhau; ở quy mô đồ án, chỉ cần đánh dấu nguồn nhãn (mô phỏng hay nhân viên) và báo cáo chỉ số riêng cho từng nguồn.

**Rủi ro vòng phản hồi ẩn** (Sculley 2015): model chỉ nhận nhãn của những thẻ nó đã gắn cờ, nên không bao giờ biết mình bỏ sót gì. Cách giảm: mỗi ngày đưa thêm một số nhỏ thẻ chọn ngẫu nhiên vào danh sách xem xét **[Q3]**, để có nhãn không bị model chọn lọc.

---

## 8. Màn hình

Hai màn trên Next.js, theo `unipass-design-system`. Màn hình chỉ hiển thị số API trả về.

**Màn 1: Chi tiết cảnh báo** (mở rộng danh sách `GET /fraud-alerts` hiện có)

- Điểm rủi ro 0–1, độ nghiêm trọng, version model.
- Các "thẻ lý do", ví dụ "5 thiết bị trong 10 phút (z = 5,4)", "tốc độ 99,8 km/h giữa hai điểm dừng".
- Dòng thời gian các lần quẹt liên quan, bản đồ hai điểm quẹt.
- Nút **Xác nhận gian lận** và **Báo nhầm** (cần endpoint mới, mục 2.2).

**Màn 2: AI Ops** (quản trị model)

- Bảng version: mã, thuật toán, trạng thái, loại (train hay retrain), version gốc, ngày train, người train, người duyệt. Nơi lưu loại và version gốc là câu hỏi **[Q2]**.
- Thẻ chỉ số so với baseline luật: P, R, F1, F2, PR-AUC, P@k.
- Đường Precision-Recall, ma trận nhầm lẫn.
- **Thanh trượt ngưỡng**: kéo τ thì P, R, chi phí, số cảnh báo mỗi ngày đổi theo (số do API tính sẵn tại các mốc τ).
- Biểu đồ PSI từng đặc trưng theo thời gian.
- Nút **Train**, **Retrain** (chọn version gốc, mặc định là `ACTIVE`), **Thăng cấp** (bị khóa nếu chưa đạt cổng hoặc người duyệt trùng người train), **Rollback**.

---

## 9. Ví dụ thực tế từ đầu đến cuối

Số liệu dưới đây là **ví dụ minh họa** để thấy cả luồng, dùng lại các phép tính ở mục 3 và 4.

**Bối cảnh:** thẻ QR của hành khách X, sáng thứ Hai.

| Giờ | Sự kiện | Nguồn |
|---|---|---|
| 07:52 | 3 lượt từ chối `QR_CODE_EXPIRED` ở thiết bị 214 | `tblTapAttempt` |
| 07:54 | Quẹt vào `ALLOW` ở điểm dừng A (Hoàn Kiếm) | `tblTapEvent` |
| 07:58 | Quẹt vào `ALLOW` ở điểm dừng B (Cầu Giấy), thiết bị 377 | `tblTapEvent` |

**Bước 1, luật cũ:** Δt = 240 giây > 60 giây, **không cảnh báo**.

**Bước 2, đặc trưng** (Spring tính bằng SQL):

| Đặc trưng | Giá trị | Bình thường (median) |
|---|---|---|
| F2 `distinct_devices_10m_max` | 2 | 1 |
| F3 `min_inter_tap_seconds` | 240 | 2.400 |
| F4 `max_implied_speed_kmh` | 99,8 (6.656 m / 240 s) | 18 |
| F5 `overlapping_open_rides` | 1 | 0 |
| F6 `qr_expired_attempts_24h` | 3 | 0 |

**Bước 3, chấm điểm** (FastAPI):

- Isolation Forest: độ dài đường đi trung bình E[h] = 3,0 trên 100 cây, ψ = 256, nên s = 2^(−3,0 / 10,2448) = **0,816**.
- Random Forest: xác suất gian lận trung bình các cây, ví dụ **0,93**.
- Điểm cuối = kết hợp hai điểm theo quy tắc chọn ở **[Q7]** (ví dụ lấy giá trị lớn hơn).

**Bước 4, lý do** (robust z-score, sắp giảm dần): tốc độ 99,8 km/h; 3 lượt QR hết hạn; 2 chuyến mở chồng nhau.

**Bước 5, cảnh báo:** điểm ≥ τ = 0,7 nên Spring ghi `tblFraudAlert`: `AlertType = PASS_SHARING`, `Severity = HIGH`, `RiskScore = 0.93000`, `Explanation` chứa lý do và version model. **Ví và chuyến không đổi** (UP-AI-04).

**Bước 6, nhân viên** mở cảnh báo, xem dòng thời gian và bản đồ, bấm **Xác nhận gian lận**. Trạng thái thành `CONFIRMED`, trở thành một nhãn 1 cho lần retrain sau. Việc khóa thẻ (nếu có) là quyết định của con người theo quy trình riêng, không phải của AI.

**Bước 7, cuối tuần:** đã đủ nhãn mới, retrain tạo version `1.1.0` ở trạng thái `SHADOW`. Sau N ngày, F2 tăng so với `1.0.0`, Recall và P@k đạt ngưỡng. Một quản trị viên khác người train bấm **Thăng cấp**. `1.1.0` thành `ACTIVE`, `1.0.0` thành `RETIRED`.

---

## 10. Kiểm thử

Theo `unipass-unit-test`: giá trị kỳ vọng lấy từ công thức có nguồn, không lấy từ kết quả code chạy ra.

### 10.1 Kiểm thử công thức (giá trị tính tay ở mục 3, 4)

| ID | Kiểm tra | Kỳ vọng | Nguồn |
|---|---|---|---|
| T-M1 | c(256) | 10,2448 (sai số ±0,0001) | Liu 2008, mục 3.3 |
| T-M2 | s khi E[h] = c(n) | 0,5 | Liu 2008 |
| T-M3 | s khi E[h] = 3, ψ = 256 | 0,816 (±0,001) | Mục 3.3 |
| T-M4 | P, R, F1, F2 với TP = 40, FP = 20, FN = 10 | 0,667 / 0,800 / 0,727 / 0,769 | Mục 3.5 |
| T-M5 | PSI với e = (0,5; 0,3; 0,2), a = (0,4; 0,3; 0,3) | 0,0629 (±0,0001) | Mục 3.8 |
| T-M6 | Haversine A → B | 6.656 m (±2 m) | Mục 4.1 |
| T-M7 | Robust z với x = 5, median = 1, MAD = 0,5 | 5,40 (±0,01) | Mục 3.7 |

### 10.2 Kiểm thử nghiệp vụ và bất biến

| ID | Kiểm tra | Kỳ vọng |
|---|---|---|
| T-B1 | Sau khi Guard ghi cảnh báo | Không có dòng sổ cái mới, chuyến không đổi (UP-AI-04) |
| T-B2 | FastAPI tắt | Quẹt vẫn `ALLOW`, luật cũ vẫn ghi cảnh báo, có log lỗi |
| T-B3 | Người train hoặc retrain bấm thăng cấp model của chính mình | Bị từ chối |
| T-B4 | Version không đạt cổng | Không thăng cấp được |
| T-B5 | sha256 file model không khớp registry | FastAPI từ chối nạp |
| T-B6 | Train hai lần cùng dữ liệu, cùng seed | Cùng chỉ số |
| T-B7 | Retrain từ một `parentVersion` | Version mới có `parentVersion` đúng, cấu hình giống version gốc, trạng thái `SHADOW`, không tự thành `ACTIVE` |
| T-B8 | Retrain khi `parentVersion` không tồn tại hoặc sha256 không khớp | Bị từ chối |

### 10.3 Kiểm thử dữ liệu và model (chọn từ ML Test Score, Breck 2017)

| ID | Kiểm tra |
|---|---|
| T-D1 | Model mới so với baseline luật trên cùng tập test, báo cáo cả hai |
| T-D2 | Kiểu gian lận "mới" chỉ có trong tập test: đo Recall riêng của Isolation Forest |
| T-D3 | Bỏ từng đặc trưng, xem chỉ số có sụt bất thường không, để phát hiện "đường tắt" kiểu PaySim |
| T-D4 | Tỷ lệ cảnh báo theo `CoverageType` (QG4) |
| T-D5 | Đặc trưng tính từ dữ liệu mô phỏng và dữ liệu thật dùng cùng một đoạn code Spring |

---

## 11. Model card

Theo mẫu của Mitchell và cộng sự (2019). Phần trong ngoặc vuông điền khi có kết quả.

| Mục | Nội dung |
|---|---|
| Tên, version | UniPass Guard `FRAUD_IFOREST` / `FRAUD_RF`, [version] |
| Mục đích | Xếp hạng thẻ có hành vi quẹt bất thường để nhân viên xem xét |
| **Không dùng cho** | Tự khóa thẻ, tự trừ hay hoàn tiền, đánh giá tín nhiệm cá nhân |
| Dữ liệu train | Mô phỏng có nhãn [số thẻ, tỷ lệ gian lận, seed] + nhãn nhân viên [số lượng] |
| Đặc trưng | F1–F11 (mục 4). Không dùng tuổi, giới tính, loại ưu đãi làm đặc trưng |
| Chỉ số | P, R, F1, F2, PR-AUC, P@k trên tập test theo thời gian [giá trị], so với baseline luật [giá trị] |
| Đánh giá theo nhóm | Tỷ lệ cảnh báo theo `CoverageType` [giá trị] |
| Giới hạn | Train và retrain chủ yếu trên dữ liệu mô phỏng, chưa kiểm chứng trên gian lận thật. Dữ liệu là mô phỏng, nhưng kiến trúc (feature builder một nguồn, registry, SHADOW, cổng chất lượng, người duyệt khác người train) dựng như production để chứng minh trước hội đồng |
| Người chịu trách nhiệm | [người train], [người duyệt] |

---

## 12. Lộ trình

Từ 25/11 đến đóng băng 18/12/2026, theo quy trình 5 bước của repo.

| Thời gian | Việc | Sản phẩm kiểm chứng được |
|---|---|---|
| 25/11–27/11 | Bước 1 Analyze: SPECS.md, trả lời Q1–Q10. Bước 2 Plan: PLAN.md, TEST.md | `approve 1`, `approve 2` |
| 28/11–04/12 | Feature builder SQL F1–F11, bộ mô phỏng, FastAPI train + Isolation Forest + chỉ số, so với baseline | Bảng so sánh đầu tiên, T-M1–T-M7 đạt |
| 05/12–10/12 | Model có giám sát, registry SHADOW/ACTIVE/RETIRED, cổng chất lượng, chấm điểm (theo lô), endpoint duyệt cảnh báo | T-B1–T-B6 đạt |
| 11/12–16/12 | Màn chi tiết cảnh báo, màn AI Ops, PSI, model card, tài liệu `docs/overview` | `approve ui`, `approve 4` |
| 17/12–18/12 | Số liệu cho báo cáo, video dự phòng, đóng băng | `approve 5`, không sửa code nữa |

**Nếu trễ, cắt theo thứ tự này** (giữ phần cuối cùng là lõi):

1. SHAP (giữ robust z-score).
2. Chấm điểm theo từng lần quẹt (giữ theo lô).
3. PSI và retrain theo trôi dữ liệu (giữ retrain thủ công).
4. Model có giám sát (giữ Isolation Forest).
5. **Lõi không cắt:** đặc trưng F4 có quãng đường, Isolation Forest, so sánh với baseline bằng P/R/F1/PR-AUC, registry có SHADOW/ACTIVE và người duyệt khác người train.

---

## 13. Rủi ro, giới hạn, pháp lý

### 13.1 Giới hạn phải nói thẳng

- **Dữ liệu mô phỏng làm chỉ số đẹp hơn thực tế.** Model có thể học quy luật của bộ mô phỏng. Báo cáo phải ghi rõ, và trình bày T-D2, T-D3 để cho thấy nhóm đã kiểm tra. Hội đồng thường đánh giá cao việc biết giới hạn của mình.
- **Không hứa trước con số F1.** Chỉ số chỉ có khi chạy thật.
- **Nhãn của nhân viên trong demo rất ít**, chỉ đủ minh họa vòng phản hồi, chưa đủ chứng minh thống kê.

### 13.2 Công bằng

Hành khách miễn phí hoặc ưu đãi (ví dụ diện `FREE_POOR`, người từ 60 tuổi, `CLAUDE.md`) có thể có thói quen đi lại khác số đông và bị gắn cờ nhiều hơn. Cách xử lý:

- Không dùng tuổi, loại ưu đãi làm đặc trưng.
- Đo tỷ lệ cảnh báo theo `CoverageType` (QG4, T-D4) và hiển thị trên màn AI Ops.
- Mọi cảnh báo đều qua người xem xét, AI không tự xử lý.

### 13.3 Pháp lý về dữ liệu cá nhân

Luật Bảo vệ dữ liệu cá nhân số 91/2025/QH15 (thông qua 26/6/2025) và Nghị định 356/2025/NĐ-CP có hiệu lực từ 01/01/2026, thay thế Nghị định 13/2023/NĐ-CP, và siết yêu cầu về sự đồng ý. Phân tích hành vi đi lại của từng người để chống gian lận cần xác định **căn cứ xử lý** (sự đồng ý, hay một căn cứ khác luật cho phép). Phần gợi ý vé trước đây cần sự đồng ý `AI_PERSONALIZATION` (`docs/database/10-ai.md` mục 4.2). Việc chống gian lận có cần cùng điều kiện không là câu hỏi **[Q4]**; nên đối chiếu văn bản gốc trước khi trả lời. Trong demo chỉ dùng dữ liệu mô phỏng và seed.

### 13.4 Kỹ thuật

| Rủi ro | Giảm thiểu |
|---|---|
| Nạp file model độc hại (pickle) | Kiểm tra sha256 (mục 6.5) |
| AI làm chậm cổng | Chấm điểm sau commit, bất đồng bộ, hoặc theo lô |
| Lệch đặc trưng giữa train và chạy thật | Một feature builder duy nhất ở Spring (mục 4.2) |
| Vòng phản hồi ẩn | Mẫu ngẫu nhiên để xem xét (mục 7.5) |
| RAM trên máy demo | Model cây nhỏ, train theo lô nhỏ |

---

## 14. Chuẩn bị cho buổi bảo vệ

### 14.1 Kịch bản demo 5 phút

1. Mở màn AI Ops: bảng so sánh luật cũ với Isolation Forest và Random Forest theo P, R, F1, F2, PR-AUC.
2. Giải thích vì sao không dùng Accuracy bằng ví dụ ULB 0,172%.
3. Kéo thanh ngưỡng, cho thấy đánh đổi Precision và Recall.
4. Chạy kịch bản mục 9: luật cũ bỏ sót, Guard bắt được, có lý do.
5. Nhân viên bấm Xác nhận, bấm Retrain (từ version `ACTIVE`), version mới vào SHADOW.
6. Đăng nhập tài khoản khác để Thăng cấp. Thử thăng cấp bằng chính người train để thấy bị chặn.

### 14.2 Kịch bản demo trực tiếp: "tấn công trước hội đồng" (4 phút)

Đây là bản chi tiết, thay cho bản 5 bước ở mục 14.1 khi thuyết trình thật. Ý tưởng: **người thuyết trình tự gian lận ngay trên hệ thống thật**, hội đồng thấy luật cũ bỏ sót và AI bắt được. Không có gì chuẩn bị sẵn ở phần tấn công, nên đây là bằng chứng mạnh nhất.

Cơ sở trong repo: màn `/gate` (`frontend/src/app/(dashboard)/gate/page.tsx`) có `QrCameraScanner` quét QR bằng camera, và `GateKiosk`, `GateTapPanel` cho chọn thiết bị (`deviceId`), tuyến (`routeId`), điểm dừng (`stopId`). QR ảo đổi mỗi 30 giây (`CLAUDE.md`). Lượt quẹt bị từ chối ghi vào `tblTapAttempt`, có mã `QR_CODE_EXPIRED` (`docs/database/07-afc-events-rides.md` mục 4.2b).

#### Phân bổ thời gian trong 20 phút thuyết trình

| Phần | Thời lượng |
|---|---|
| Bài toán, kiến trúc tổng thể UniPass | 5 phút |
| Demo nghiệp vụ lõi (quẹt, cước, ví, bù trừ) | 7 phút |
| **Demo AI: UniPass Guard** | **4 phút** |
| Kết luận, giới hạn, hướng phát triển | 2 phút |
| Dự phòng | 2 phút |

Cách chia này là gợi ý; nhóm tự điều chỉnh theo phần của từng người.

#### Kịch bản từng giây

| Thời gian | Người làm | Thao tác | Hội đồng thấy | Câu nói gợi ý |
|---|---|---|---|---|
| 0:00–0:15 | Người nói | Giới thiệu | | "Luật hiện tại chỉ báo khi hai lần quẹt cách dưới 60 giây. Bây giờ em sẽ gian lận theo hai cách mà luật này không bắt được." |
| 0:15–0:45 | Người nói + trợ lý | **Tấn công 1, chia sẻ ảnh QR.** Mở QR ảo trên điện thoại A, chụp màn hình, gửi ảnh sang điện thoại B. Đợi hơn 30 giây. Trợ lý đưa ảnh vào camera của màn `/gate` | Cổng hiện **TỪ CHỐI, QR hết hạn**. Màn cảnh báo hiện thẻ đó, lý do "nhiều lần quét QR hết hạn" | "Ảnh chụp QR vô dụng sau 30 giây, và hệ thống còn ghi nhận ai đang cố chia sẻ." |
| 0:45–1:00 | Người nói | Mở hai tab `/gate`: tab 1 chọn điểm dừng P1, tab 2 chọn điểm dừng P2 (hai điểm xa nhau, xem phần chuẩn bị) | Hai cổng ở hai nơi | |
| 1:00–1:45 | Người nói | **Tấn công 2, di chuyển bất khả thi.** Quét cùng một thẻ ở tab 1. Nói tiếp trong khoảng 2 phút (có thể giải thích thuật toán Isolation Forest bằng hình ở mục 3.3 trong lúc chờ). Quét lại ở tab 2 | Luật cũ **không** báo (Δt > 60 giây). Guard báo, lý do "X km trong Y phút ≈ Z km/h" | "Không xe buýt nào đi nhanh như vậy trong nội đô. Đây là hai người dùng chung một thẻ." |
| 1:45–2:30 | Người nói | Mở màn **AI Ops**, bảng so sánh đã chạy sẵn trên dữ liệu mô phỏng | Luật cũ vs Isolation Forest vs Random Forest theo P, R, F1, F2, PR-AUC | "Gian lận rất hiếm, nên model luôn nói 'bình thường' cũng đạt độ chính xác 99,8%. Vì vậy chúng em đo bằng Precision, Recall và F1." (ví dụ ULB, mục 3.5) |
| 2:30–3:00 | Người nói | Kéo **thanh trượt ngưỡng** | P, R, số cảnh báo mỗi ngày đổi ngay | "Ngưỡng thấp bắt nhiều hơn nhưng báo nhầm nhiều hơn. Trung tâm điều hành chọn theo số nhân viên xem xét được mỗi ngày." |
| 3:00–3:20 | Người nói | Mở cảnh báo của tấn công 2, bấm **Xác nhận gian lận** | Trạng thái `CONFIRMED` | "Phán quyết của nhân viên trở thành dữ liệu để model học lại." |
| 3:20–3:40 | Người nói | Bấm **Retrain** (version gốc là `ACTIVE`) | Version mới hiện trạng thái `SHADOW`, có `parentVersion`, kèm chỉ số so với version gốc | "Model mới học thêm nhãn của nhân viên, nhưng chưa được phép sinh cảnh báo. Nó chạy song song để so sánh trước." |
| 3:40–4:00 | Người nói | Bấm **Thăng cấp** bằng chính tài khoản vừa retrain, rồi đăng nhập tài khoản quản trị khác để thăng cấp | Lần đầu **bị chặn**, lần sau thành công, version cũ thành `RETIRED` | "Người train hoặc retrain không được tự duyệt model của mình, giống quy tắc hai người duyệt của bù trừ." |

#### Những gì phải được build để kịch bản chạy

Phần này là phụ thuộc kỹ thuật của demo, **không thay đổi lộ trình ở mục 12**, chỉ để biết phần nào không được cắt nếu muốn demo đúng kịch bản trên.

| Bước demo | Cần có |
|---|---|
| Tấn công 1 | Đặc trưng F6 (`qr_expired_attempts_24h`), Guard chấm điểm sau lượt quẹt bị từ chối hoặc lượt `ALLOW` kế tiếp |
| Tấn công 2 | Đặc trưng F4 (tốc độ theo Haversine), **chấm điểm ngay sau mỗi lần quẹt** (mục 6.2). Nếu chỉ chấm theo lô (**[Q9]**) thì phải có nút "Chấm điểm ngay" trên màn AI Ops để bấm trong lúc demo |
| Màn cảnh báo | Danh sách cảnh báo tự làm mới (vài giây một lần) hoặc nút làm mới, hiển thị lý do |
| AI Ops | Bảng chỉ số, thanh trượt ngưỡng, nút Train, nút Retrain, nút Thăng cấp có kiểm tra người duyệt khác người train (QG6) |
| Xác nhận | Endpoint duyệt cảnh báo (hiện chưa có, mục 2.2) |

#### Chuẩn bị trước buổi bảo vệ

| # | Việc | Khi nào |
|---|---|---|
| D1 | **Kiểm tra ngay:** quét một QR đã hết hạn ở `/gate` có tạo dòng `tblTapAttempt` với `ResultCode = QR_CODE_EXPIRED` không. Nếu không, tấn công 1 cần thêm phần ghi nhận | Tuần đầu, trước khi viết PLAN.md |
| D2 | Chọn hai điểm dừng P1, P2 **có tọa độ thật trong dữ liệu seed**, cách nhau đủ xa (ví dụ trên 5 km). Tính trước tốc độ với Δt khoảng 2 phút để biết con số sẽ hiện ra. Con số 6,7 km ở mục 4.1 chỉ là ví dụ | Khi seed ổn định |
| D3 | Một tài khoản hành khách demo có QR ảo đang hoạt động, ví đủ tiền hoặc vé tháng còn hạn, để lượt quẹt đầu là `ALLOW` | Ngày trước buổi bảo vệ |
| D4 | Hai tài khoản quản trị khác nhau: một để Train, một để Thăng cấp | Ngày trước buổi bảo vệ |
| D5 | Chạy sẵn bộ mô phỏng và bảng so sánh; **không train lại toàn bộ trên sân khấu** | 17/12 |
| D6 | Xóa các cảnh báo cũ của thẻ demo để màn hình sạch | Sáng hôm bảo vệ |
| D7 | Thử camera laptop với ảnh QR trên điện thoại dưới ánh sáng phòng bảo vệ (độ sáng màn hình tối đa) | Hôm trước, tại phòng nếu được |
| D8 | **Quay video toàn bộ 4 phút** làm phương án dự phòng | 18/12 |
| D9 | Diễn tập có bấm giờ ít nhất 3 lần | 19/12–24/12 |

#### Khi có sự cố trên sân khấu

| Sự cố | Xử lý |
|---|---|
| Camera không đọc được ảnh QR | Dán chuỗi QR vào ô nhập tay của `GateKiosk` (nếu có), hoặc chuyển sang video |
| Cảnh báo không hiện sau tấn công 2 | Bấm "Chấm điểm ngay" hoặc làm mới danh sách; vẫn không có thì chiếu video phần đó, nói rõ nguyên nhân |
| FastAPI tắt | Nói đây là thiết kế: cổng vẫn hoạt động, luật cũ vẫn chạy (T-B2). Chuyển sang video phần AI Ops |
| Mạng chậm, server chậm | Chạy toàn bộ trên laptop (không phụ thuộc Internet), chỉ dùng bản deploy làm phụ |
| Hết giờ | Bỏ bước thanh trượt ngưỡng và Train, giữ hai tấn công và bảng so sánh |

#### Câu chốt cuối phần AI

"Luật cũ bỏ sót cả hai lần gian lận vừa rồi. UniPass Guard bắt được, giải thích được vì sao, đo được nó tốt hơn luật bao nhiêu, và không model nào được đưa vào chạy nếu chưa qua chỉ số và người duyệt thứ hai. AI chỉ cảnh báo, con người quyết định, và không bao giờ chạm vào tiền."

### 14.3 Câu hỏi hội đồng hay hỏi

| Câu hỏi | Ý trả lời |
|---|---|
| Không có dữ liệu thật thì sao biết model tốt? | Mô phỏng theo cách PaySim, chia theo thời gian và theo thẻ, so với baseline, có kiểu gian lận "mới" chỉ ở tập test, có kiểm tra đường tắt. Và nói rõ giới hạn |
| Sao chọn Isolation Forest? | Không cần nhãn, nhanh, tuyến tính, có tiền lệ trong phát hiện gian lận vé đường sắt (arXiv 2510.23619). Kết hợp model có giám sát khi có nhãn |
| Sao không dùng deep learning? | Dữ liệu bảng, ít mẫu, không nhãn; model cây mạnh trên dữ liệu bảng và giải thích được |
| Sao dùng F2 mà không dùng F1? | Bỏ sót gian lận tốn hơn xem nhầm một cảnh báo; F2 coi Recall nặng gấp đôi. Ngưỡng cuối chọn theo chi phí |
| Model sai thì ai chịu? | AI chỉ cảnh báo, con người quyết định; mỗi version có người train và người duyệt khác nhau, có lịch sử và rollback |
| Có phân biệt đối xử không? | Không dùng tuổi hay ưu đãi làm đặc trưng, đo tỷ lệ cảnh báo theo nhóm, có cổng QG4 |
| Model cũ dần thì sao? | PSI theo dõi trôi dữ liệu, retrain theo lịch và theo nhãn mới, luôn qua SHADOW |

---

## 15. Câu hỏi mở

Theo `CLAUDE.md`: im lặng là một câu hỏi. Các mục dưới đây phải có câu trả lời của người phụ trách trước `approve 1`.

| # | Câu hỏi | Lựa chọn gợi ý |
|---|---|---|
| Q1 | Luật gian lận (srs-10b) thuộc Bảo. Tuấn Anh làm toàn bộ, hay chia Tuấn Anh (server AI, đặc trưng) và Bảo (màn hình cảnh báo)? | Theo phân công trong `docs/report/00-phan-cong.md` |
| Q2 | Lưu nhãn mô phỏng, điểm shadow, lịch sử train ở đâu? Đây là **đổi schema**, phải qua quy trình của `docs/agent/orchestrator.md` | (a) Dựng `tblAiFeatureSnapshot` đã có trong thiết kế nhưng chưa build; (b) bảng mới; (c) jsonb `Metrics` của registry + file trong volume AI, không đổi schema |
| Q3 | Các tham số nghiệp vụ: R_min, P_min, k cảnh báo/ngày, tỷ lệ c_FN/c_FP, số ngày shadow N, số nhãn M để retrain, lịch retrain, số mẫu ngẫu nhiên mỗi ngày | Cần người phụ trách nghiệp vụ quyết |
| Q4 | Chống gian lận có cần sự đồng ý như `AI_PERSONALIZATION`, hay dùng căn cứ khác theo Luật 91/2025/QH15? | Đối chiếu văn bản gốc |
| Q5 | Quy mô mô phỏng: số thẻ, số ngày, tỷ lệ gian lận | Ví dụ 10.000 thẻ, 28 ngày, 1% |
| Q6 | Danh sách đặc trưng F1–F11, cửa sổ thời gian, ngưỡng tốc độ, cách hiểu từng `AlertType` | Như mục 2.1 và 4 |
| Q7 | Cách kết hợp điểm Isolation Forest và Random Forest, cách đổi về thang 0–1 | Lấy giá trị lớn hơn, hoặc trung bình có trọng số |
| Q8 | Duyệt thư viện `shap` không? | Không duyệt thì dùng robust z-score |
| Q9 | Chấm điểm theo từng lần quẹt hay theo lô | MVP theo lô |
| Q10 | Quyền mới `AI_MODEL:TRAIN`, `AI_MODEL:RETRAIN`, `AI_MODEL:PROMOTE`, `FRAUD:REVIEW` gán cho vai trò nào (RBAC của Kiên) | |
| Q11 | Điểm rủi ro `0.75000` và độ nghiêm trọng `MEDIUM` của luật `IMPOSSIBLE_TRAVEL_RULE` lấy từ đâu? Hiện chỉ là hằng số trong `FraudTravelAlertServiceImpl.java`, không có trong `docs/` hay `.vibe/`. Tham số 60 giây có đủ làm ngưỡng demo không, hay chuyển sang tốc độ (F4)? | (a) Bảo (chủ luật gian lận) chốt số và ghi vào srs-10b; (b) tính điểm từ dữ liệu mô phỏng (ví dụ phân vị của tốc độ suy ra), ghi cách tính; (c) giữ hằng số nhưng ghi rõ là giá trị demo trong báo cáo | |

---

## 16. Tài liệu tham khảo

### Bài báo gốc

1. Liu, F. T., Ting, K. M., Zhou, Z.-H. (2008). *Isolation Forest*. IEEE ICDM 2008, doi:10.1109/ICDM.2008.17. [Bản trên Academia](https://www.academia.edu/27129261/Isolation_Forest), [tổng quan Wikipedia](https://en.wikipedia.org/wiki/Isolation_forest)
2. Breiman, L. (2001). *Random Forests*. Machine Learning, 45, 5–32.
3. Ke, G. và cộng sự (2017). *LightGBM: A Highly Efficient Gradient Boosting Decision Tree*. NeurIPS 2017.
4. Chandola, V., Banerjee, A., Kumar, V. (2009). *Anomaly Detection: A Survey*. ACM Computing Surveys, 41(3).
5. Bolton, R. J., Hand, D. J. (2002). *Statistical Fraud Detection: A Review*. Statistical Science, 17(3).
6. Dal Pozzolo, A., Boracchi, G., Caelen, O., Alippi, C., Bontempi, G. (2017). *Credit Card Fraud Detection: A Realistic Modeling and a Novel Learning Strategy*. IEEE TNNLS. [Bản preprint](https://boracchi.faculty.polimi.it/docs/2017_FraudsTNNLS.pdf)
7. Saito, T., Rehmsmeier, M. (2015). *The Precision-Recall Plot Is More Informative than the ROC Plot When Evaluating Binary Classifiers on Imbalanced Datasets*. PLOS ONE 10(3): e0118432. [PMC](https://pmc.ncbi.nlm.nih.gov/articles/PMC4349800)
8. Lundberg, S. M., Lee, S.-I. (2017). *A Unified Approach to Interpreting Model Predictions*. NeurIPS 2017. [arXiv:1705.07874](https://arxiv.org/abs/1705.07874)
9. Gama, J., Žliobaitė, I., Bifet, A., Pechenizkiy, M., Bouchachia, A. (2014). *A Survey on Concept Drift Adaptation*. ACM Computing Surveys, 46(4).
10. Iglewicz, B., Hoaglin, D. C. (1993). *How to Detect and Handle Outliers*. ASQC Quality Press.
11. Pelletier, M.-P., Trépanier, M., Morency, C. (2011). *Smart card data use in public transit: A literature review*. Transportation Research Part C, 19(4), 557–568. [Bản CIRRELT 2009](https://www.cirrelt.ca/DocumentsTravail/CIRRELT-2009-46.pdf)
12. *Short Ticketing Detection Framework Analysis Report* (2025). [arXiv:2510.23619](https://arxiv.org/html/2510.23619v1)

### MLOps và quản trị model

13. Sculley, D. và cộng sự (2015). *Hidden Technical Debt in Machine Learning Systems*. NeurIPS 2015. [PDF](https://proceedings.neurips.cc/paper/2015/file/86df7dcfd896fcaf2674f757a2463eba-Paper.pdf)
14. Breck, E., Cai, S., Nielsen, E., Salib, M., Sculley, D. (2017). *The ML Test Score: A Rubric for ML Production Readiness and Technical Debt Reduction*. IEEE Big Data 2017. [Google Research](https://research.google/pubs/pub46555/)
15. Mitchell, M. và cộng sự (2019). *Model Cards for Model Reporting*. FAT* 2019. [arXiv:1810.03993](https://arxiv.org/abs/1810.03993v2)
16. Google Cloud. *MLOps: Continuous delivery and automation pipelines in machine learning*. [Tài liệu](https://docs.cloud.google.com/architecture/mlops-continuous-delivery-and-automation-pipelines-in-machine-learning)

### Bộ dữ liệu

17. ULB Machine Learning Group. *Credit Card Fraud Detection* (284.807 giao dịch, 492 gian lận, 0,172%). [Papers with Code](https://paperswithcode.com/dataset/kaggle-credit-card-fraud-dataset)
18. Lopez-Rojas, E. A., Elmir, A., Axelsson, S. (2016). *PaySim: A financial mobile money simulator for fraud detection*. EMSS 2016. [Bộ dữ liệu trên Mendeley](https://data.mendeley.com/datasets/zhj366m53p)

### Theo dõi trôi dữ liệu

19. *Statistical properties of the population stability index*. Journal of Risk Model Validation. [Risk.net](https://www.risk.net/journal-of-risk-model-validation/7725371/statistical-properties-of-the-population-stability-index)
20. *A critical review of existing and new population stability testing procedures in credit risk scoring*. [arXiv:2303.01227](https://arxiv.org/pdf/2303.01227)

### Thư viện

21. scikit-learn: `IsolationForest`, `RandomForestClassifier`, `HistGradientBoostingClassifier`, `average_precision_score`, `permutation_importance`, `GroupKFold`, và trang "Model persistence" về rủi ro pickle. https://scikit-learn.org/stable/

### Pháp lý Việt Nam

22. Luật Bảo vệ dữ liệu cá nhân số 91/2025/QH15 và Nghị định 356/2025/NĐ-CP (hiệu lực 01/01/2026). [PwC Việt Nam](https://www.pwc.com/vn/vn/publications/legal-news-brief/20260128-new-rules-personal-data-protection.html), [Thư viện Pháp luật](https://thuvienphapluat.vn/phap-luat-nha-dat/toan-van-nghi-dinh-3562025ndcp-huong-dan-luat-bao-ve-du-lieu-ca-nhan-13670.html). Cần đối chiếu văn bản gốc.

### Tài liệu trong repo

- `docs/database/10-ai.md` (thiết kế domain AI, thứ tự ưu tiên, `tblFraudAlert`, `tblAiModelRegistry`)
- `docs/database/07-afc-events-rides.md` (`tblTapEvent`, `tblTapAttempt`, `tblRide`)
- `docs/database/02-organization-network.md` (`tblStop.Latitude`, `Longitude`)
- `docs/specs/bao/srs-10b-canh-bao-gian-lan.md` (UP-AI-01, UP-AI-03, UP-AI-04)
- `server/src/main/java/vn/unipass/service/impl/FraudTravelAlertServiceImpl.java` (luật hiện tại)
- `api/pyproject.toml` (thư viện AI đã có)

**Ghi chú về nguồn:** các bài 2, 3, 4, 5, 9, 10 và trang scikit-learn được dẫn theo hiểu biết chuyên môn, chưa mở lại bản gốc trong đợt tra cứu ngày 25/11/2026. Các nguồn còn lại đã được đối chiếu qua tìm kiếm. Trước khi đưa vào báo cáo đồ án, người viết nên mở bản gốc để kiểm tra số trang và trích dẫn.
