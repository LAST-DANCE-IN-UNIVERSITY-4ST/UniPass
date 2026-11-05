# Review PR #41: skill `unipass-automation-test`

Chào Bảo, mình đã đọc PR. Ý tưởng tách phần chạy test ra khỏi cổng và tự điền kết quả vào `TEST.md` rất hợp lý. Dưới đây là phần mình thấy tốt và phần nên sửa. Mục tiêu chung của mình là: chạy test nhanh, điền kết quả đúng theo log, phân loại rõ đạt, không đạt và chưa test.

Mình chưa đọc kỹ `playwright-e2e.md`, `locator-strategy.md`, `automation-principles.md`, nên không nhận xét ba file này.

## Flow hiện tại (tóm tắt)

- Dev gõ `unipass-automation-test UNI-28` sau khi task đã xong (có `DELIVERY.md`).
- Agent đọc `TEST.md`, `PLAN.md`, `SPECS.md`, kiểm tra môi trường, viết thêm test còn thiếu.
- Chạy backend (`scripts/unipass.sh test`), chạy frontend (`npm test`), rồi Playwright, thủ công hoặc kiểm tĩnh.
- Agent đọc log, tự ghi cột Result trong `TEST.md`, chạy unit nếu có, báo cáo trong chat.
- PR cũng bỏ việc chạy ca T khỏi bước 4 (`unipass-verify`, `orchestrator.md`, `unibot`).

## Điểm tốt

- Nguyên tắc đúng: Expected lấy từ spec, không sửa Expected cho khớp, không ghi Pass khi chưa chạy.
- Thiếu môi trường thì dừng và nói rõ, không đoán.
- Tên test chứa mã T, nên truy ngược được ca nào.
- Quy ước test tốt: đồng hồ giả, mỗi ca tự tạo dữ liệu bằng UUID, không `sleep` cố định, không log bí mật.
- Mô hình `*ScenarioSupport` dùng chung, không chép cấu hình DB vào từng lớp.
- Phân loại ca `function`/`screen`, thủ công, tĩnh và test mặc định cho từng loại rõ ràng.
- Dùng được cho task cũ (legacy).
- Tách T (kịch bản) và U (đơn vị) rõ.

## Vấn đề cần sửa

### Mâu thuẫn với `CLAUDE.md` (nên xử lý trước khi merge)

1. `CLAUDE.md` yêu cầu bước 4 chạy ca đã sinh rồi unit test, và cấm ghi `KHỚP SPEC` khi kết quả rỗng hoặc lỗi. PR cho phép điền chương 3 và `KHỚP SPEC` "theo phạm vi cổng" khi cột Result còn trống. Như vậy có thể gắn "Sẵn sàng dán" cho chức năng chưa chạy test ca T.
2. Bảng bước trong `CLAUDE.md` chưa được sửa theo thay đổi này.
3. Các câu "Unit tests (if gate)" và "if step 4 still requires it" mơ hồ, mỗi lần chạy có thể hiểu khác nhau.

### Phân loại kết quả chưa đủ rõ

4. Có ba bộ nhãn lẫn nhau: `Pass/Fail/Awaiting manual run` (SKILL), "để trống" (`post-vibe-run.md`), `Not run (environment required)` (`test-data-and-environment.md`).
5. Trong các `.vibe/*/TEST.md` hiện có, 196 ô Result đều là "Đạt", không có nhãn tiếng Anh nào. Skill mặc định tiếng Anh sẽ lệch quy ước đang dùng.
6. "Để trống" vừa là chưa chạy vừa là chờ người, nên không phân biệt được "chưa viết test", "không chạy được", "chờ thủ công".
7. Không có trạng thái cho lỗi biên dịch hoặc lỗi dựng môi trường. Hiện lỗi loại này dễ bị lẫn với test fail.

### Điền kết quả bằng đọc log: chậm và dễ sai

8. Agent tự "map log sang T-id" bằng mắt rồi sửa bảng markdown bằng tay. Dễ sót, dễ ghi nhầm, tốn token.
9. Không có bước phát hiện: T-id không có test nào, test mang mã T không có trong `TEST.md`, mã T trùng.
10. `scripts/unipass.sh test` chỉ in tối đa 30 dòng, không đủ để map từng T. Skill không nhắc đọc `server/target/surefire-reports/*.xml` hay reporter JSON của Vitest, hai nguồn có kết quả từng test.
11. Ô Result chỉ có chữ, không có bằng chứng (lớp và phương thức test), thời điểm, commit. Khó đối chiếu khi viết báo cáo.

### Không có vòng sửa lỗi khi viết test

12. Khi Fail: "đánh dấu Fail, chỉ sửa code nếu dev yêu cầu". Nhưng lỗi do chính test (biên dịch, thiếu setup, locator sai, flaky) thì agent nên tự sửa và chạy lại.
13. Không phân loại nguyên nhân lỗi và không giới hạn số lần thử. `CLAUDE.md` đã có luật dừng sau 3 lần sửa nhưng skill không dùng.
14. Không chạy lại chỉ các ca fail, không phát hiện hồi quy (trước Đạt, nay Không đạt).

### Khác

15. Playwright được tài liệu hóa nhưng `frontend/package.json` chưa có Playwright, nên ca cần trình duyệt thật sẽ rơi vào thủ công.
16. Bắt buộc có `DELIVERY.md` nên không dùng được để lấy phản hồi nhanh khi đang code.
17. Hơn 1.600 dòng văn xuôi cho việc phần lớn là cơ học, nạp skill mỗi lần tốn token.

## Đề xuất

1. **Một bộ nhãn duy nhất**, tiếng Việt như repo đang dùng, ô trống không còn nghĩa:
   - `Đạt`: có test mang mã T và đã chạy qua.
   - `Không đạt`: test chạy nhưng sai Expected.
   - `Lỗi chạy`: test không chạy được (biên dịch, môi trường, timeout). Khác với `Không đạt`.
   - `Chưa test`: không có test nào mang mã T, ghi kèm lý do.
   - `Chờ người chạy`: ca thủ công.
   - Thêm cột **Bằng chứng** (lớp#phương thức hoặc lệnh grep) và **Lần chạy** (ngày, commit).
2. **Viết `scripts/test-report.mjs`**, không dùng thư viện như các script khác trong repo:
   - Đọc T-id từ `TEST.md`, đọc `surefire-reports/*.xml` và JSON của Vitest.
   - Ghép theo mã `T\d+` trong tên test, tự điền Result và Bằng chứng.
   - Báo T-id không có test, test mồ côi, mã trùng.
   - Có `--check` để so sánh với bản đã ghi.
   - Agent chỉ chạy script, không sửa bảng bằng tay.
3. **Vòng sửa lỗi có phân loại**, tối đa 3 lần, mỗi lần chỉ chạy lại các ca fail:
   - Lỗi của test: agent tự sửa.
   - Lỗi của code production: ghi `Không đạt` và báo dev, không tự sửa.
   - Expected nghi sai so với spec: hỏi người, không tự đổi.
4. **Nhanh hơn:** chạy backend và frontend song song, cho phép "chế độ dev" ngay sau bước 3 không cần `DELIVERY.md`.
5. **Giữ cổng bước 4:** `unipass-verify` gọi skill này. Không ghi `KHỚP SPEC` hay "Sẵn sàng dán" nếu còn ca `Chưa test`, `Lỗi chạy`, `Không đạt`. Chạy riêng sau khi xong task chỉ để chạy lại. Cập nhật `CLAUDE.md` cho khớp.
6. **Đồng bộ báo cáo:** sau khi điền Result, tự cập nhật trạng thái trong `docs/overview/00-muc-luc.md` và chương 3.
7. **Playwright:** thêm vào `frontend/package.json` (cần nhóm duyệt thư viện), hoặc ghi rõ mọi ca cần trình duyệt là thủ công.

## Câu hỏi cho Bảo

- Bảo muốn giữ phần chạy test ca T ngoài cổng bước 4 vì lý do gì (tốc độ, tránh kẹt cổng)? Nếu chỉ vì tốc độ thì đề xuất 4 và 5 có thể giải quyết mà vẫn giữ cổng.
- Bảo có đồng ý dùng bộ nhãn ở đề xuất 1 không?
- Phần `scripts/test-report.mjs` Bảo muốn tự viết hay để người khác làm?
