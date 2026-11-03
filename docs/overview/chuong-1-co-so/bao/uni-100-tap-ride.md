Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-100
Nguồn tham chiếu: `.vibe/UNI-100/SPECS.md`, `docs/database/07-afc-events-rides.md`, `docs/specs/bao/srs-07-chuyen-di.md`

# Chương 1 — Cơ sở: Tap/ride nối Thu (UNI-100)

## 1.1 Khảo sát

UNI-59 đã seed mạng và `NetworkQuery`; UNI-27/28/31 đã có ví hold/release, QR 30 giây và vé tháng. Demo vẫn thiếu API quẹt ghi `tblTapEvent`/`tblRide` và màn `/gate` gửi quẹt thật.

## 1.2 Mô tả bài toán

Module Đo nhận quẹt staff, ghép tap-in/tap-out, chọn coverage (vé tháng, miễn RING1, ví), gọi Thu `holdFare`/`releaseFare`, cung cấp `RideQuery` cho DTi và một rule fraud «không đi kịp» (env `UNIPASS_FRAUD_MIN_TRAVEL_SECONDS`).

## 1.3 Tính cấp thiết

Không có luồng quẹt thì ví và vé tháng không chạy end-to-end với số khóa 5.700 VND (bus 6 km) và 8.595 VND (metro G1→G2).

## 1.4 Công nghệ

Spring Boot 3.4 (JDBC tap/ride), Next.js App Router + Ant Design cho `/card`, `/gate`, `/fraud-alerts`, profile DOB. Không migration mới trong task.

**Kết đoạn.** UNI-100 đóng khoảng trống giữa Thu và demo quẹt trên mạng seed UNI-59.
