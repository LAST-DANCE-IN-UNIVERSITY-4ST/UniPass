# Mô tả kỹ thuật: model xác suất chấp nhận gợi ý vé (UNI-37)

| Mục | Giá trị |
|---|---|
| Vai trò | Tài liệu kỹ thuật đi kèm `docs/specs/tuan-anh/uni-37-kien-thuc-goi-y-ve.md` (kiến thức nền). File này mô tả đúng model đã cài: dữ liệu lấy từ đâu, huấn luyện thế nào, chạy ra sao trong hệ thống |
| Áp dụng cho | `api/scripts/train_recommendation_model.py`, `api/domain/scoring.py`, `server/.../TicketRecommendationServiceImpl.java` |
| Cập nhật | 02/11/2026, sau khi thử và loại bỏ một bộ dữ liệu công khai thật (mục 2) |

## 1. Model làm gì, không làm gì

**Làm:** nhận hai số đã tính sẵn ở Spring Boot — `estimated_saving_vnd` (số tiền tiết kiệm nếu đổi gói, đã tính bằng rule tất định, không phải của model) và `rides_count` (số lượt đi trong 30 ngày) — trả về một xác suất trong `[0,1]`: khả năng khách sẽ bấm "Nhận" nếu được gợi ý.

**Không làm:** không tính giá, không tính tiết kiệm, không quyết định có ghi `tblTicketRecommendation` hay không (việc đó là rule tất định ở `TicketRecommendationCalculator`, xảy ra **trước** khi gọi model). Xác suất chỉ được ghi vào `Explanation` để tham khảo/hiển thị, không bao giờ chặn hay đổi số tiền (UP-AI-04). Nguồn: `.vibe/UNI-37/SPECS.md` §2 mục 11-13.

## 2. Vì sao không dùng một bộ dữ liệu công khai thật

Đã thử nghiệm thật (không phải chỉ đọc tài liệu suông) hai bộ dữ liệu uy tín trước khi quyết định:

### 2.1 UCI Bank Marketing

[archive.ics.uci.edu/dataset/222](https://archive.ics.uci.edu/dataset/222/bank+marketing) — ~11.000-45.000 khách hàng thật của một ngân hàng, nhãn "có đăng ký tiền gửi không" khi được gọi điện mời. Đúng dạng bài (chấp nhận/từ chối một đề xuất), logistic regression công khai đạt AUC thật 0,80-0,90. Nhưng đặc trưng hoàn toàn thuộc lĩnh vực ngân hàng (số dư, nghề nghiệp, số lần liên hệ) — không có gì tương đương "số tiền tiết kiệm vé" hay "số chuyến đi". Loại vì không khớp bài toán, chỉ dùng để tham khảo rằng logistic regression là cách tiếp cận chuẩn ngành cho bài "chấp nhận một đề xuất" (mục 2.3 của `uni-37-kien-thuc-goi-y-ve.md`).

### 2.2 UCI In-Vehicle Coupon Recommendation — đã thử map thật, có số liệu

[archive.ics.uci.edu](https://archive.ics.uci.edu/) mã 603, 12.684 người thật nhận một ưu đãi (quán bar, cà phê, mang về, nhà hàng) lúc đang di chuyển trên xe — đúng kịch bản "gợi ý lúc đang đi" nhất trong các bộ đã tìm. Đã tải thật bằng `ucimlrepo`, map thử:

- `rides_count` ← cột tần suất ghé đúng loại quán đó của chính người đó (`never/less1/1~3/4~8/gt8`, quy đổi thành số lần/tháng).
- `estimated_saving_vnd` ← quy đổi từ loại ưu đãi (`Carry out` → 150.000đ, `Coffee House` → 250.000đ, `Bar` → 350.000đ, `Restaurant(<20$)` → 500.000đ, `Restaurant(20-50$)` → 1.200.000đ — thứ tự suy từ chính cái tên loại ưu đãi).
- Nhãn `accepted` ← giữ đúng cột `Y` thật (có nhận ưu đãi hay không).

**Kết quả đo thật trên 12.520 dòng còn lại sau khi bỏ dòng thiếu:**

| Đặc trưng | Tương quan thật với "chấp nhận" | Hệ số logistic thật |
|---|---|---|
| `rides_count` | **+0,237** | **+0,517** |
| `estimated_saving_vnd` (quy đổi từ loại ưu đãi) | **−0,079** | **−0,096** |

Cột tần suất cho tín hiệu đúng chiều, mạnh và thật — người quen ghé loại quán đó thì dễ nhận ưu đãi hơn, khớp trực giác "khách đi nhiều thì dễ nhận gợi ý đổi gói" mà không cần bịa. Nhưng cột tiền quy đổi từ loại ưu đãi lại **ngược chiều**: `Restaurant(20-50$)` (ưu đãi "lớn" hơn) có tỷ lệ nhận thật **44,1%**, thấp hơn `Restaurant(<20$)` (**70,7%**) và `Carry out` (**73,5%**). Đây không phải vì tiền nhiều làm người ta ít muốn nhận — mà vì loại ưu đãi "lớn" (đi ăn nhà hàng) đi kèm hành vi ít quen thuộc hơn so với mua mang về; biến "loại ưu đãi" bị **nhiễu** giữa hai thứ khác nhau (số tiền và độ quen thuộc). Train thẳng trên mapping này sẽ cho ra model nói "tiết kiệm nhiều hơn → khó nhận hơn" — sai với tính năng thật của UniPass và không có cách giải trình hợp lý trước hội đồng.

**Quyết định (người dùng, 02/11/2026):** không dùng bộ dữ liệu công khai nào làm nguồn train. Dữ liệu train lấy từ việc **mô phỏng chính sách giá và vé hiện tại của UniPass** (mục 3), không mượn hành vi của một hệ thống khác không giống UniPass.

## 3. Dữ liệu huấn luyện: mô phỏng neo vào chính sách thật của UniPass

File: `api/scripts/train_recommendation_model.py`. Không có hệ thống nào giống UniPass để lấy dữ liệu hành vi thật (hệ thống còn chưa có khách thật bấm Nhận/Bỏ), nên việc "seed" ở đây nghĩa là: dùng đúng các số và công thức hệ thống **đang** dùng để mô phỏng một tài khoản hợp lý, không bịa một phạm vi tùy ý.

### 3.1 Phạm vi hai đặc trưng, suy từ chính sách thật

- `rides_count ∈ [0, 120]`: 120 = một khách đi 4 lượt/ngày trong 30 ngày (cửa sổ quan sát, UNI-37 Q2) — mức cao nhưng còn hợp lý cho một người đi làm bằng cả hai chiều, nhiều tuyến.
- `estimated_saving_vnd ∈ [0, 2.000.000]`: ví dụ một khách đi metro nặng — 120 lượt, cước mở cửa 8.000đ/lượt đã là 960.000đ, cộng phần cự ly (850đ/km) dễ vượt 1.500.000-2.000.000đ cho `Baseline` (công thức ở `TicketRecommendationCalculator.baselineMilli`, giống hệt công thức đã chốt 8.595đ, 18.625đ). Trừ đi giá gói rẻ nhất đã nhân hệ số (`MULTI_MONTH` 500.000đ hoặc 250.000đ ưu tiên, `TicketRecommendationCalculator.scaledCandidateCostVnd`) ra đúng cỡ tiết kiệm tối đa hợp lý ~2.000.000đ.

### 3.2 Hàm sinh nhãn (label), và vì sao chọn chiều này

```python
saving_norm = saving / MAX_SAVING_VND      # 0..1
rides_norm  = rides  / MAX_RIDES           # 0..1
logit = 4.0 * saving_norm + 2.0 * rides_norm - 2.5
true_probability = sigmoid(logit)
label = Bernoulli(true_probability)        # có nhiễu, không phải ngưỡng cứng
```

Hệ số `4.0` (tiết kiệm) lớn hơn `2.0` (số chuyến) — cố ý, để tiết kiệm là yếu tố quyết định chính (đúng tên tính năng "gợi ý **gói rẻ hơn**"), số chuyến là yếu tố phụ làm model thêm thực tế (khách đi nhiều có xác suất nền cao hơn một chút, giống chiều thật đã đo được ở mục 2.2 cho riêng biến tần suất). Đây là **giả định nghiệp vụ đã ghi rõ nguồn**, không phải số đo thật — khác với mục 2.2 (tần suất) đã có một con số thật đối chiếu. Giả định "tiết kiệm nhiều hơn → dễ nhận hơn" dựa trên đúng mẫu hình đã dẫn ở `uni-37-kien-thuc-goi-y-ve.md` §2.1-2.2 (TfL fare capping, rate-plan recommender viễn thông: Telenor gợi ý đổi gói theo đúng chiều này).

Seed cố định `SEED=42`: chạy lại script luôn ra đúng cùng một model (tái lập được), đúng yêu cầu "train và retrain chuẩn".

## 4. Thuật toán huấn luyện

`sklearn.pipeline.make_pipeline(StandardScaler(), LogisticRegression())` — chuẩn hóa hai đặc trưng (khác đơn vị: VND vs số lượt) trước khi vào logistic regression, để hệ số không bị lệch chỉ vì đơn vị VND lớn hơn. Chia train/test 80/20 (`random_state=42`), đo `accuracy` và `roc_auc` trên tập test.

**Kết quả chạy thật** (02/11/2026, ghi trong `tblAiModelRegistry.Metrics` và `.vibe/UNI-37/TEST.md`):

| Chỉ số | Giá trị |
|---|---|
| Số mẫu | 2.000 |
| Accuracy (train) | 0,75 |
| Accuracy (test) | 0,775 |
| AUC-ROC (test) | 0,8467 |

AUC 0,8467 cùng cỡ với AUC thật 0,80-0,90 của UCI Bank Marketing (mục 2.1) — logistic regression hai biến tách được tín hiệu tốt khi nhãn thật sự theo một hàm logistic của hai biến đó, đúng kỳ vọng khi dữ liệu do chính công thức đó sinh ra (không phải bằng chứng model "giỏi" trên dữ liệu thật, chỉ là bằng chứng việc huấn luyện chạy đúng).

## 5. Luồng tích hợp hệ thống (từ lúc train đến lúc một gợi ý được ghi)

```mermaid
sequenceDiagram
    participant Dev as Người vận hành (chạy tay)
    participant Train as train_recommendation_model.py
    participant Artifact as api/models/*.joblib
    participant Migration as V21 (Flyway)
    participant DB as tblAiModelRegistry
    participant API as FastAPI (api/, container "ai")
    participant Job as TicketRecommendationServiceImpl
    participant Rec as tblTicketRecommendation

    Dev->>Train: chạy 1 lần (hoặc retrain khi có giả định mới)
    Train->>Train: sinh 2.000 mẫu mô phỏng (mục 3), fit StandardScaler+LogisticRegression
    Train->>Artifact: joblib.dump(model)
    Train->>Dev: in accuracy/AUC thật (mục 4)
    Dev->>Migration: chép số liệu thật vào V21 (không bịa)
    Migration->>DB: insert 1 dòng ACTIVE, ModelCode=TICKET_ACCEPT_LOGREG, ArtifactUri trỏ Artifact

    Note over API: Lúc container "ai" khởi động
    API->>Artifact: joblib.load (app/dependencies.py, cache 1 lần/tiến trình)

    Note over Job: Lúc job gợi ý chạy (gọi tay, không @Scheduled)
    Job->>Job: tính Baseline, CandidateCosts, EstimatedSavingVnd (rule tất định, KHÔNG dùng model)
    alt EstimatedSavingVnd > 0
        Job->>API: POST /score {estimated_saving_vnd, rides_count}
        API->>API: domain/scoring.py: model.predict_proba(...)
        API-->>Job: {acceptance_probability, model_code, model_version}
        Note right of Job: Lỗi mạng/timeout (2s) → log WARN, dùng 0.5, KHÔNG chặn ghi
        Job->>DB: đọc dòng ACTIVE của tblAiModelRegistry (lấy ModelId thật để FK)
        Job->>Rec: INSERT (Status=ACTIVE, Explanation chứa acceptanceProbability)
    else EstimatedSavingVnd <= 0
        Job->>Job: không ghi gì (UP-AI-02)
    end
```

Ba điểm an toàn tiền đáng chú ý trong sơ đồ trên:

1. `EstimatedSavingVnd` được tính **trước** khi gọi model, không phụ thuộc kết quả model.
2. Model lỗi/timeout không chặn việc ghi gợi ý — chỉ mất phần xác suất tham khảo.
3. FastAPI không có kết nối Postgres nào (`docker-compose.yml`, service `ai` không có biến `POSTGRES_*`) — không có đường nào để lỡ đọc/ghi một bảng tiền dù có lỗi code.

## 6. Khi nào và cách retrain

Không có job tự động retrain (ngoài phạm vi demo, xem `SPECS.md` §3 "không làm pipeline MLOps thật"). Retrain là chạy lại đúng lệnh:

```bash
cd api && .venv/bin/python scripts/train_recommendation_model.py
```

rồi chép số liệu `trainAccuracy/testAccuracy/testAucRoc` mới vào một migration mới (không sửa `V21` đã chạy) nếu muốn cập nhật `tblAiModelRegistry` — tăng `ModelVersion` (ví dụ `1.1.0`), giữ dòng cũ ở `Status='RETIRED'`, không xóa (lịch sử model, đúng mục đích bảng registry ở `10-ai.md §4.1`). Khi hệ thống có dữ liệu `ACCEPTED`/`DISMISSED` thật (sau khi có khách thật dùng), thay hàm `generate_demo_dataset` bằng việc đọc thật từ `tblTicketRecommendation`, giữ nguyên phần còn lại của pipeline.

## 7. Giới hạn đã biết

- Dữ liệu train là mô phỏng, không phải hành vi khách thật — đã ghi rõ ở mọi nơi (docstring, `Metrics`, tài liệu này) để không ai hiểu nhầm là dữ liệu thật.
- Hai bộ dữ liệu công khai đã thử (mục 2) chỉ dùng để kiểm chứng cách tiếp cận (logistic regression cho bài "chấp nhận một đề xuất" là chuẩn ngành) và để phát hiện một nhiễu cần tránh, không phải nguồn train.
- AUC/accuracy ở mục 4 đo trên dữ liệu mô phỏng, không phải thước đo hiệu năng thật khi có khách dùng.
