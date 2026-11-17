# PLAN — UNI-95

Spec: `.vibe/UNI-95/SPECS.md` (APPROVED 17/11/2026). Task không sửa mã production, không bảng, không endpoint, không giao diện.

## 1. Files

| File | Việc | Ghi chú |
|---|---|---|
| `server/src/test/java/vn/unipass/service/calculator/Uni95JourneyDocsExercisesTest.java` | Bài tập A1–A6, B1–B6, C2, C3, D1–D3, C1/G1 (phần không phụ thuộc lịch) | Kỳ vọng chép từ docs 06; không sửa kỳ vọng |
| `server/src/test/java/vn/unipass/service/calculator/Uni95JourneyOracleTest.java` | Vét cạn: 300 mạng ngẫu nhiên, hạt giống cố định, `maxTransfers` 0..3 | Bộ vét cạn chỉ ở test (docs 06 §8). So (thời gian, số lần lên xe) theo docs; chiều cước ghi là phát hiện (Q4 B) |
| `server/src/test/java/vn/unipass/service/calculator/Uni95JourneyRankingDocsTest.java` | E1–E5, F1, H1: bộ tính tham chiếu trong test; rồi bốn loại khách E3 qua `JourneyScoreCalculator` với hệ số UNI-91 | Q7 C. Phần đầu kiểm số học của docs, phần sau kiểm mã |
| `.vibe/UNI-95/REVIEW.md` | Sản phẩm của task | Điểm tốt, cải thiện, kết quả bài tập, tình huống thực tế, prompt cho Kiên |

Không sửa file nào dưới `server/src/main/`. Không sửa test đã có. Ba file test chỉ lấy bằng chứng, không đưa vào lần commit (Q11 A).

## 2. Cách chạy

`cd server && ./mvnw -o -q test -Dtest=Uni95*Test` (lớp thuần, không cần Postgres, Q2). Nếu chạy offline không được thì bỏ `-o`. Log đầy đủ lưu lại để trích vào `REVIEW.md`.

## 3. Số cụ thể chốt ở bước này (Q4)

300 mạng, hạt giống `95_000 + n`, 6 đến 8 trạm, 3 đến 4 tuyến (2 đến 4 trạm mỗi tuyến, khoảng cách cộng dồn là bội của 100 m, một số tuyến là metro), một đến hai trạm đi và đến.

## 4. API docs, overview

Không có (Q8).

## 5. Mandatory figures

B3: 8.595 và 18.625; B5: 4.000 (tiền mặt, chỉ để kiểm không lẫn). Không đụng phân bổ DTi.
