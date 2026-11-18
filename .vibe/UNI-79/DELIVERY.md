# DELIVERY: UNI-79

## 1. Tóm tắt

Nạp ví đi qua ZaloPay Sandbox thay cho VNPay. API tạo đơn tại `sb-openapi.zalopay.vn`, mở trang QR `qcgateway.zalopay.vn`, rồi cộng ví khi callback hoặc query báo đã thu đúng số tiền. Callback hợp lệ vẫn cộng một lần khi đơn đã `FAILED`. Host khác sandbox không cho process khởi động trừ khi `ZALOPAY_ALLOW_PRODUCTION=true`. Nhãn SANDBOX lấy từ `sandbox` do API trả.

Mục 6 của `SPECS.md` chưa là `KHỚP SPEC`. Người dùng vẫn gửi `approve 4` để đưa phần này lên nhánh hiện tại.

## 2. File đưa vào commit

Phần ZaloPay trong `server/`, `frontend/`, `scripts/`, `docker-compose.yml`, `docs/deploy/` và cả thư mục `.vibe/UNI-79/`. Không gồm `.env`, `.cursor/agent-gate.json`, `node_modules/`, file PDF trong `assets/`.

## 3. Commit message

```text
UNI-79: switch wallet top-up to the ZaloPay sandbox
```

## 4. Chạy

```text
docker compose up -d --build server
```

Web: đăng nhập hành khách, mở Ví, nạp bội số 1.000. Trình duyệt mở trang QR sandbox. App ZaloPay Sandbox quét mã đó.

## 5. Biến môi trường

`ZALOPAY_ENABLED`, `ZALOPAY_APP_ID`, `ZALOPAY_KEY1`, `ZALOPAY_KEY2`, `ZALOPAY_CREATE_URL`, `ZALOPAY_QUERY_URL`, `ZALOPAY_REDIRECT_URL`, `ZALOPAY_CALLBACK_URL`, `ZALOPAY_EXPIRE_MINUTES`, `ZALOPAY_ALLOW_PRODUCTION`, `PAYMENT_DIRECT_TOPUP_ENABLED`.

## 6. Kết quả test

- `ZaloPaySignerTest`, `ZaloPayEndpointsTest`, `ZaloPayOrderLinkTest`: 12 ca đạt (2026-11-11).
- `ZaloPayTopUpScenarioTest`: 19 ca đạt, gồm T1–T14 và T22–T24.
- T15–T18 và các ca màn hình S: chưa chạy.
- Vitest form nạp ví: ca nhãn SANDBOX đạt. Một ca Idempotency-Key đổi số tiền vẫn fail sẵn trong jsdom vì modal không bắn `transitionend`.

## 7. Thay đổi thiết kế cần báo team

Không có. Không xoá, đổi tên hay chuyển bảng hoặc cột.
