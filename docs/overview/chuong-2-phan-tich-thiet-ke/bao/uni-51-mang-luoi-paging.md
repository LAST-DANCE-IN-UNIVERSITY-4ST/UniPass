Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-51
Nguồn tham chiếu: Answer Q1–Q7

# Chương 2 — Phân tích: paging mạng lưới

## 2.1 Yêu cầu
- BE+FE (Q1 a); cả 4 list (Q2 c).
- Param `q`, `page` (1-based), `size` (mặc định 10, max 50) — Q3, Q5, Q5b.
- Match contains ignore-case: route code/name; stop code/name; device serial; variant stopCode+stopName (Q7 a).
- Debounce 300ms chỉ khi nhập; đổi page/size gọi ngay; đổi q/size → page=1 (Q4).
- Ô Tra cứu exact UNI-50 giữ riêng (Q6 a).

## 2.2 Ngoài phạm vi
`NetworkQuery` HTTP, quẹt, CRUD.

## 2.3 Luồng
Gõ → chờ 300ms → GET list?q&page&size; bấm trang → GET ngay.

Kết đoạn: Tách debounce nhập và phân trang tức thì.
