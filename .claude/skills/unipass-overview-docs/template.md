# Mẫu một chức năng

Ba file. Giữ nguyên các đề mục. Xóa mục nào spec không có và ghi một câu `Spec không nêu phần này.`

Dòng đầu mỗi file:

```markdown
Trạng thái dán: Chưa chạy test
Người phụ trách: <Bảo | Tuấn Anh | Kiên>
Mã việc: <JIRA>
Nguồn: <SPECS.md mục>, <docs/database/...>, <docs/specs/...>
```

## Chương 1 — `chuong-1-co-so/<owner>/<jira>-<slug>.md`

```markdown
# <Tên chức năng> — cơ sở

Dán thành một mục của Chương 1.

## Mục này nói gì

Một câu: chức năng dựa trên quy tắc nào.

## Khái niệm

Lần đầu một từ chuyên môn xuất hiện thì giải thích trong câu đó, rồi dẫn file.

| Từ | Nghĩa trong bài | Nguồn |
|---|---|---|

## Quy tắc đã có trong tài liệu

Mỗi quy tắc một câu, kèm đường dẫn. Không thêm quy tắc mới.

## Kết đoạn

Một câu: phần cơ sở này đủ để đọc phần thiết kế.
```

## Chương 2 — `chuong-2-phan-tich-thiet-ke/<owner>/<jira>-<slug>.md`

```markdown
# <Tên chức năng> — phân tích và thiết kế

Dán thành một mục của Chương 2.

## Mục này nói gì

Một câu: ai làm việc gì, kết quả đúng là gì.

## Ai dùng

| Người dùng | Việc trong chức năng này |
|---|---|

## Việc hệ thống phải làm

| Mã | Phát biểu | Nguồn |
|---|---|---|

Mỗi phát biểu là một câu «phải» lấy từ spec.

## Không làm trong chức năng này

Gạch đầu dòng, lấy từ mục Out of scope.

## Dữ liệu

| Bảng | Đọc hay ghi | Nguồn |
|---|---|---|

Không chép lại từng cột.

## Luồng chính

Các bước đánh số. Mỗi bước một câu.

## Luồng lỗi

| Tình huống | Kết quả |
|---|---|

## Thiết kế hàm

| Hàm | Đầu vào | Đầu ra | Lỗi | File |
|---|---|---|---|---|

Tên hàm là tên trong `PLAN.md`.

## Vòng nào giữ quy tắc

| Vòng | File | Việc |
|---|---|---|

Domain giữ công thức. Adapter không tính lại.

## Kết đoạn

Một câu: thiết kế này cài ở chương sau bằng những hàm nào.
```

## Chương 3 — `chuong-3-cai-dat-kiem-thu/<owner>/<jira>-<slug>.md`

```markdown
# <Tên chức năng> — cài đặt và kiểm thử

Dán thành một mục của Chương 3.

## Mục này nói gì

Một câu: phần cài đặt nào đã có, kiểm thử đã chạy chưa.

## File đã viết

| File | Vai trò |
|---|---|

## Lệnh kiểm thử

Lệnh lấy từ `PLAN.md`. Không bịa cổng, mật khẩu, hay giá trị bí mật.

## Ca kiểm thử

| Mã | Spec | Đầu vào | Kết quả đúng | Kết quả chạy |
|---|---|---|---|---|

Kết quả đúng chép từ `TEST.md`. Ở bước 3, cột kết quả chạy là `Chưa chạy`. Ở bước 4, chép ô Result.

## Unit test

| File | Lệnh | Kết quả |
|---|---|---|

## Đối chiếu đặc tả

Chép bảng truy vết từ mục 6 của `SPECS.md`. Không viết một kết luận khác với bảng đó.

| Spec | Mã | Ca test | Kết quả |
|---|---|---|---|

## Kết đoạn

Một câu. Nếu chưa chạy test, câu đó nói kiểm thử chưa chạy. Nếu `KHỚP SPEC`, câu đó nói các ca trong bảng đều đạt.
```
