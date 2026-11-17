# DELIVERY — UNI-95

Task: review phần AI "Gợi ý hành trình" của UNI-91 (Kiên) theo docs UNI-85, kèm bộ test vét cạn và bài tập docs 06.
Không sửa mã production. Không bảng, endpoint, migration, giao diện, biến môi trường mới.

## Tóm tắt

| Hạng mục | Kết quả |
|---|---|
| Sản phẩm chính | `.vibe/UNI-95/REVIEW.md`: điểm tốt, 4 phát hiện chính (F1–F4), phần còn thiếu (F5), mục còn lại (R1–R9), tình huống thực tế và prompt sửa cho Kiên |
| Test | 3 lớp mới, 42 ca: 35 đạt, **7 đỏ có chủ đích** |
| Số khóa | 8.595, 18.625, 4.000 khớp (B3, B5) |

## Files được stage

| File | Việc |
|---|---|
| `.vibe/UNI-95/SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `REVIEW.md`, `DELIVERY.md` | nhật ký, spec, kế hoạch, kết quả, review |
| `server/src/test/java/vn/unipass/service/calculator/Uni95JourneyDocsExercisesTest.java` | bài tập A, B, C, D docs 06 và ca tái hiện F1 |
| `server/src/test/java/vn/unipass/service/calculator/Uni95JourneyOracleTest.java` | vét cạn 300 mạng ngẫu nhiên (G2, G3) |
| `server/src/test/java/vn/unipass/service/calculator/Uni95JourneyRankingDocsTest.java` | bài E, F, H và bốn loại khách qua `JourneyScoreCalculator` |

Không stage: `.cursor/agent-gate.json` (không commit), `node_modules/`.

## Lưu ý trước khi commit: 7 ca đỏ có chủ đích

Chạy cả ba lớp (`./mvnw test`, hoặc `bash scripts/unipass.sh test`) sẽ **báo lỗi** cho tới khi Kiên xử lý. Đây là các phát hiện, không phải test hỏng. Kỳ vọng chép từ docs, không sửa cho xanh.

| Ca đỏ | Phát hiện | Cách làm xanh |
|---|---|---|
| `sameAlightingStopTwoEndStops`, `Uni95JourneyOracleTest.sameFastestMinutesForEveryNumberOfRides` | F1, lỗi mã `JourneyPlanner` | sửa chữ ký trùng (REVIEW F1) |
| `e3WithTheRealScore` ca Nhanh nhất và Có vé | F3, quyết định hệ số | chốt A, B hoặc C ở REVIEW F3 rồi cập nhật hệ số hoặc kỳ vọng |
| `a2`, `a3`, `a4` | F4, docs 06 làm tròn thường còn mã làm tròn xuống (Q23) | sửa số trong docs 06 (nguồn kỳ vọng) rồi đổi kỳ vọng trong test cho khớp docs mới |

Nếu CI chạy toàn bộ test và không chấp nhận đỏ, có hai cách: gắn `@Disabled("UNI-95 REVIEW F1")` vào từng ca trên (không sửa kỳ vọng) hoặc commit sau khi Kiên sửa. Mình không tự thêm `@Disabled`. Bạn chọn.

Ca F2 (Pareto theo cước) không có test đỏ: `soundnessAndFareCompleteness` chỉ in số mạng thiếu và kiểm "không có hành trình sai", đạt.

## Lệnh

```bash
cd server && bash mvnw -o -q test -Dtest='Uni95*Test'
```

`./mvnw` không có quyền thực thi trên máy này nên gọi qua `bash`. Lớp thuần, không Postgres. Khi chạy, test in các dòng `UNI95-G2`, `UNI95-G3`, `UNI95-E3M` ra stdout.

## Env, API docs, overview

Không có (SPECS Q8). Không đổi `docs/api/`, `docs/overview/`.

## Thay đổi thiết kế cần báo team

Không đổi bảng hay cột. Cần báo Kiên và người phụ trách tuyến, điểm dừng về REVIEW F1, F2, F3.

## Kiểm lại

| Kiểm | Kết quả |
|---|---|
| Mã production không đổi | `git status`: chỉ file mới; một sửa tạm ở `JourneyPlanner` đã hoàn tác |
| Chuỗi `auto-review`, `auto-review-docs`, `auto-review-round2` | Không chạy (REVIEW §6) |

## Commit message đề xuất

```text
UNI-95: review the AI journey recommendation of UNI-91 against the UNI-85 docs, with 3 test classes (random-network oracle, docs 06 exercises, ranking)

REVIEW.md lists what to keep and 4 findings for Kien (planner drops a faster journey on a duplicate signature, Pareto on fare is weak, "fastest" and pass-holder ranking differ from docs, docs 06 rounding), with a real example and a fix prompt for each. 7 of 42 new tests are red on purpose until those are fixed. No production code changed.

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
```
