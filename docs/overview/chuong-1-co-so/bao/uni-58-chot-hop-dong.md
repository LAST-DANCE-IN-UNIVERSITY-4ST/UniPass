# Chương 1 — Cơ sở: Chốt câu hỏi và hợp đồng liên module (UNI-58)

Người đọc thấy vì sao module Đo phải chốt năm nhóm nghiệp vụ với Thu trước khi code quẹt/chuyến, và các quyết định lấy từ đâu.

## 1.1 Khảo sát

Thiết kế mạng–chuyến–ví nằm rải ở `docs/database/02`, `07`, hợp đồng `03-giao-dien-module.md`, và bảng T1–T9 trong `docs/report/nghiep-vu-thu-va-do.md`. Nhiều ô Trả lời trống; PR mạng và mã Thu từng lệch chữ ký `NetworkQuery`.

## 1.2 Mô tả bài toán

Cần một bản chốt duy nhất về: snapshot nhà vận hành, thanh toán demo, cự ly khi thiếu tap-out, ngưỡng gian lận, trạng thái miễn phí — rồi ghi vào tài liệu nguồn. Không đoán, không production code trong task này (SPECS UNI-58 §1).

## 1.3 Tính cấp thiết

Thu đã có hold/release (UNI-27) theo `SeqNo` và `RideId`. Nếu Đo nối sai chữ ký hoặc seed RING1 mặc định, bài buýt 6 km và chống giữ kép hỏng im lặng.

## 1.4 Công nghệ

Chỉ Markdown dưới `docs/` và script kiểm tra chuỗi `.vibe/UNI-58/check-locks.mjs`. Spring Boot / Next.js không đổi.

**Kết đoạn.** UNI-58 là cổng tài liệu: khóa hợp đồng trước khi task mạng/quẹt của Bảo viết mã.
