# SESSION — UNI-95

| Field | Value |
|---|---|
| Jira key | UNI-95 |
| Title | Review phần AI "Gợi ý hành trình" của UNI-91 theo docs UNI-85; kiểm chứng bằng test vét cạn RAPTOR và các bài tập docs 06 |
| Opened | 2026-11-17 |
| Status | step-5 |
| Asked by | human (UniBot) |
| Done when | Test vét cạn (mạng ngẫu nhiên, hạt giống cố định) và các bài tập docs 06 chạy được trên mã của UNI-91; kết quả ghi vào `TEST.md`; `REVIEW.md` ghi điểm tốt, điểm nên cải thiện, và kết quả test; không sửa mã production |
| Mode | auto |

## Lifecycle

| When (ISO-8601) | Step | Event | Note |
|---|---|---|---|
| 2026-11-17 | 0 | opened | Jira key UNI-95 do người dùng cấp. `.cursor/agent-gate.json` trước đó là của UNI-90 (step 5), ghi đè bằng UNI-95 |
| 2026-11-17 | 0 | review đọc-chỉ đã làm trước khi mở task | Đọc `.vibe/UNI-91/SPECS.md`, docs 04/05/06, `JourneyPlanner`, `JourneyScoreCalculator`, `JourneyParetoFilter`, `JourneyRecommendationServiceImpl`, mẫu `.env`. Không sửa file nào |
| 2026-11-17 | 0 | đính chính review đọc-chỉ | Review trước viết "không có test vét cạn". Sai: `JourneyPlannerTest.agreesWithEnumeration` (U11) đã có, nhưng chỉ trên một mạng cố định viết tay và chỉ so thời gian nhanh nhất theo số lần lên xe. Docs 06 §8 đòi mạng ngẫu nhiên, hàng trăm mạng, so tập Pareto. Nguyên nhân sai: grep `brute` và `vét cạn` không khớp tên `everySequence`, `enumeration` |
| 2026-11-17 | 1 | SPECS.md DRAFT | Chờ Answer và `approve 1` |
| 2026-11-17 | 1 | `approve 1` | Q1 đến Q11 có Answer. Q10: output chỉ là một file review có tình huống thực tế và prompt sửa cho Kiên, không sửa mã production. Q11 A: test chỉ để lấy bằng chứng, không đưa vào commit |
| 2026-11-17 | 2 | auto-advance: covered by approve 1 | Viết PLAN.md và TEST.md |
| 2026-11-17 | 2 | PLAN.md và TEST.md written | 3 file test, 42 ca |
| 2026-11-17 | 3 | auto-advance: covered by approve 1 | Viết ba file test (không sửa mã production). Mạng ngẫu nhiên sinh lại sau khi thấy khoảng cách đi bộ ban đầu không nhất quán hình học |
| 2026-11-17 | 4 | tests run | 42 ca, 7 đỏ (A2, A3, A4, G2, E3M x2, ca tái hiện). `mvnw` không có quyền chạy, dùng `bash mvnw`. Sửa tạm một dòng ở `JourneyPlanner.signature` để kiểm giả thuyết, chạy lại, hoàn tác bằng bản sao; không còn diff ở `server/src/main` |
| 2026-11-17 | 4 | REVIEW.md written | Theo Q10: có tình huống thực tế và prompt cho Kiên. Chuỗi `auto-review`, `auto-review-docs`, `auto-review-round2` không chạy: task không đổi mã hay docs, người dùng muốn output chỉ là một file review |
| 2026-11-17 | 4 | awaiting approve 4 | Chờ người dùng đọc REVIEW.md |
| 2026-11-17 | 4→5 | `approve 4` | Kèm yêu cầu đưa ba file test vào commit (Q12 thay Q11 A). `approvedThrough = 4` |
| 2026-11-17 | 5 | DELIVERY.md written, staged | Chờ người dùng commit, rồi `approve 5` |

## Search log (primary sources)

| Source | Used for |
|---|---|
| `docs/specs/architecture/04`, `05`, `06` | Mục tiêu, bài tập, kỳ vọng |
| `.vibe/UNI-91/SPECS.md`, `PLAN.md` | Hành vi đã chốt, Answer Q1–Q33 |
| `server/src/main/java/vn/unipass/service/calculator/Journey*.java`, `NearbyStopFinder`, `TravelTimeCalculator`, `GpsStopMatcher` | Mã được kiểm |
| `server/src/test/java/vn/unipass/service/calculator/*Journey*Test.java` | Test đã có (tránh trùng) |
