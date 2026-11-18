# ZaloPay Sandbox cho nạp ví UniPass

Cổng nạp ví là ZaloPay Sandbox. Tiền trên sandbox là tiền giả lập. App id, key1 và key2 dưới đây là bộ sandbox **công khai** trên FAQ của ZaloPay, không phải cổng thật.

Nguồn: [tổng quan API v2](https://developer.zalopay.vn/v2/general/overview.html), [FAQ mục 3](https://developer.zalopay.vn/v2/reference/faq/overview.html).

## Bộ sandbox công khai

FAQ mục 3 đăng sẵn một ứng dụng sandbox. `.env.example` đã ghi đúng bộ này:

| Khoá | Giá trị công khai |
|---|---|
| Cổng merchant | https://sbmc.zalopay.vn |
| Tài khoản merchant | `0925226173` / `Z@lopay123` |
| `ZALOPAY_APP_ID` | `553` |
| `ZALOPAY_KEY1` | `9phuAOYhan4urywHTh0ndEXiV3pKHr5Q` |
| `ZALOPAY_KEY2` | `Iyz2habzyr7AG8SgvoBCbKwKi3UzlLi3` |
| Tạo đơn | `https://sb-openapi.zalopay.vn/v2/create` |
| Hỏi trạng thái | `https://sb-openapi.zalopay.vn/v2/query` |

Muốn app riêng thì liên hệ ZaloPay rồi thay ba khoá. Không cần chờ mail mới chạy được sandbox công khai.

## Luồng nạp ví

App sandbox 553 trả `order_url` là chuỗi VietQR (`000201...`), không phải địa chỉ https. Nếu trình duyệt mở chuỗi đó, Next.js hiểu thành một đường dẫn trên UniPass và hiện 404. API ghép trang cổng từ `zp_trans_token`: `https://qcgateway.zalopay.vn/openinapp?order=` cộng base64 của `{"zptranstoken","appid"}`, đúng mẫu trên trang tổng quan của ZaloPay. Ví chỉ được cộng sau khi hỏi `v2/query` thấy đã thu tiền và số tiền khớp.

```mermaid
sequenceDiagram
    actor Khach as Hanh khach
    participant Web as Web UniPass
    participant API as API Spring Boot
    participant ZP as ZaloPay Sandbox

    Khach->>Web: Nhap so tien (boi so 1.000) va PIN 6 so
    Web->>API: POST /api/v1/wallets/{id}/top-up-requests<br/>Idempotency-Key, amountVnd, pin
    API->>API: Kiem so tien, PIN, so huu vi
    API->>API: Ghi tblPayment PENDING, ProviderCode ZALOPAY<br/>app_trans_id = yyMMdd_ + id khong dau gach
    API->>ZP: POST https://sb-openapi.zalopay.vn/v2/create<br/>HMAC-SHA256 key1 tren app_id|app_trans_id|app_user|amount|app_time|embed_data|item<br/>bank_code=zalopayapp, amount la VND
    alt ZaloPay khong goi duoc hoac tu choi
        ZP-->>API: Loi mang, hoac return_code khac 1
        API-->>Web: 502, khong co trang thanh toan
        Web-->>Khach: Bao loi, so du khong doi
    else Tao don duoc
        ZP-->>API: return_code 1, zp_trans_token<br/>order_url thuong la chuoi VietQR
        API->>API: Neu order_url khong phai http, ghep<br/>qcgateway.zalopay.vn/openinapp?order=base64(token, appid)
        API-->>Web: 200, paymentUrl la trang https
        Web->>ZP: Trinh duyet mo paymentUrl
        Khach->>ZP: Thanh toan tren trang sandbox
        ZP-->>Web: Redirect ZALOPAY_REDIRECT_URL?app_trans_id=...
        Web->>API: GET /api/v1/payments/zalopay/return?app_trans_id=
        API->>ZP: POST /v2/query<br/>HMAC-SHA256 key1 tren app_id|app_trans_id|key1
        alt return_code 1 va amount khop
            ZP-->>API: Da thu dung so tien
            API->>API: Mot dong so cai TOPUP, payment SUCCEEDED<br/>goi lai khong cong lan hai
            API-->>Web: status SUCCEEDED
            Web-->>Khach: Bao nap thanh cong va so du moi
        else return_code 3, chua qua 15 phut
            ZP-->>API: Dang xu ly
            API-->>Web: van PENDING, so du khong doi
        else return_code 2, hoac qua 15 phut ma chua tra
            API->>API: payment FAILED, khong cong vi
            API-->>Web: status FAILED
        end
    end
    opt May co URL HTTPS cong khai
        ZP->>API: POST /api/v1/payments/zalopay/callback<br/>HMAC-SHA256 key2 tren chuoi data goc
        API-->>ZP: return_code 1 da cong, 2 da xu ly, -1 tu choi
    end
```

Callback không chạy trên máy local vì `ZALOPAY_CALLBACK_URL` để trống. Lần cộng ví trên máy này là bước query khi khách quay về.

## Cách demo từng bước

Mã QR là cách khách trả tiền trong bản demo này. UniPass không quét mã. Máy tính hiện mã của đúng chuỗi `order_url` (`https://qcgateway.zalopay.vn/openinapp?order=...`), vẽ SVG mức sửa lỗi H, viền trắng 4 module, đen trên trắng. Điện thoại cài **ứng dụng ZaloPay Sandbox** và quét bằng nút **Thanh Toán** trong app. Không dùng camera sẵn của điện thoại: camera mở trang `/pay/v2` rồi vẽ mã VietQR, app Sandbox báo không kết nối được.

Vì sao ra mã quét, không ra ô nhập thẻ: đơn gửi `bank_code=zalopayapp`. Trang cổng của ZaloPay ghi rõ mã này nghĩa là hiện QR để trả bằng ví ZaloPay, hoặc mở app ZaloPay. Thẻ Visa thử `4111111111111111` thuộc hình thức thẻ (`bank_code=CC`), không dùng trên trang QR này. Nguồn: [API cổng](https://developer.zalopay.vn/docs/gateway/api.html), [FAQ mục 3](https://developer.zalopay.vn/v2/reference/faq/overview.html).

Tiền trên trang đó là tiền giả lập. App ZaloPay trên CH Play hoặc App Store không quét đơn sandbox này.

**Lưu ý về dữ liệu cá nhân khi định danh.** Tôi chưa đọc đủ trang hướng dẫn của ZaloPay để biết bước định danh của ví sandbox đòi gì. Dùng một điện thoại hoặc tài khoản thử riêng, không liên kết thẻ hay tài khoản ngân hàng thật, và không nhập CCCD hay ảnh khuôn mặt của chính bạn trừ khi trang hướng dẫn nói rõ là bắt buộc (khi đó hỏi người phụ trách trước). Chỉ tải app từ trang `developers.zalopay.vn`, kiểm tên app là **ZaloPay Sandbox**, không phải app ZaloPay thật.

Cài app trên điện thoại thật, từ [trang tải v2](https://developers.zalopay.vn/v2/downloads/), mục **Ứng dụng ZaloPay Sandbox**. Trang đó không gắn file APK. Bấm ảnh tải, sang [Test wallets](https://beta-docs.zalopay.vn/docs/developer-tools/test-instructions/test-wallets/). Trang ví thử ghi bản đang dùng: Android `11.6.0` (`app_11.6.0.apk`), iOS `11.10.0`. Tài khoản phải là tài khoản Zalo. Sau khi cài, định danh trong app rồi mới trả được. Mỗi số điện thoại chỉ một ví sandbox. OTP trên trang ví thử là `111111`. Trước khi quét mã, làm bước nạp tiền trong mục Deposit của trang đó, vì ví sandbox mới tạo chưa có số dư để trả.

1. Trên máy tính, đăng nhập tài khoản hành khách UniPass và mở Ví.
2. Nhập số tiền, bội của 1.000, từ 10.000 đến 20.000.000. Bấm nạp và nhập PIN 6 số.
3. UniPass kiểm tra PIN, ghi một đơn `PENDING`, rồi nhờ ZaloPay tạo hóa đơn. Số dư ví lúc này chưa đổi.
4. Trên máy tính, UniPass hiện trang QR đúng mẫu merchant của ZaloPay: cột UniPass, mã QR của link `https://qcgateway.zalopay.vn/openinapp?order=...`, đồng hồ đếm ngược và ba bước quét. Không mở trang `/pay/v2` của cổng, vì trang đó vẽ mã VietQR và app Sandbox báo không kết nối được. Nếu chính UniPass đang mở bên trong app ZaloPay Sandbox, trang không hiện mã này: file `frontend/public/zalopay.js` gọi `ZaloPay.payOrder` và app hiện màn xác nhận của nó.
5. Trên điện thoại, mở app ZaloPay Sandbox, chọn **Thanh Toán**, quét mã trên màn hình máy tính. Không dùng camera sẵn của máy. Bước này chỉ cần khi UniPass đang mở trên máy tính.
6. App hiện số tiền. Xác nhận bằng mật khẩu thanh toán của ví sandbox. Đây là lúc ZaloPay ghi đã thu tiền giả lập.
7. Trên máy tính, bấm "Tôi đã thanh toán". Trình duyệt mở `http://localhost:3000/wallet/topup-result?app_trans_id=...`.
8. Trang kết quả hỏi server UniPass. Server hỏi lại ZaloPay (`/v2/query`). ZaloPay trả đã thu và đúng số tiền thì UniPass cộng ví đúng một lần và hiện thành công.
9. Không quét, hoặc đóng trang QR: ví giữ nguyên. Quá 15 phút mà chưa trả, đơn chuyển `FAILED`. Quét xong mà trang kết quả vẫn chờ: bấm về ví rồi mở lại kết quả, server hỏi ZaloPay lần nữa, không cộng trùng.

Cổng merchant `https://sbmc.zalopay.vn` (tài khoản ở bảng trên) chỉ để xem đơn đã tạo. Không quét mã ở trang đó.

## Máy local

1. Chạy `node scripts/init-env.mjs`. Script thêm các khoá `ZALOPAY_*` còn thiếu vào `.env`. Không sửa tay file `.env.example` cho lệch script.
2. Trong `.env`: `ZALOPAY_ENABLED=true`, ba khoá ở bảng trên, `ZALOPAY_REDIRECT_URL=http://localhost:3000/wallet/topup-result`. `ZALOPAY_CALLBACK_URL` để trống: máy local không có URL HTTPS để ZaloPay gọi vào.
3. Tạo lại container API để nó nhận biến mới: `docker compose up -d --build server` (hoặc `docker compose up -d --force-recreate server` nếu image không đổi).
4. Đăng nhập hành khách, mở ví, nạp một số bội của 1.000 (từ 10.000 đến 20.000.000), nhập PIN. UniPass hiện mã QR của link `openinapp`. Tạo lần nạp mới sau mỗi lần sửa mã. Quét bằng **Thanh Toán** trong app ZaloPay Sandbox, rồi bấm "Tôi đã thanh toán" để về `/wallet/topup-result?app_trans_id=...`.
5. Trang kết quả gọi `GET /api/v1/payments/zalopay/return?app_trans_id=...`. Backend hỏi `v2/query`. Chỉ khi `return_code = 1` và số tiền khớp thì ví được cộng. Gọi lại không cộng lần hai.

Nhãn SANDBOX hiện khi cả URL tạo đơn và URL hỏi trạng thái đều là `https://sb-openapi.zalopay.vn`. Form và biên lai chỉ hiện nhãn đó khi response có `sandbox=true`.

`ZALOPAY_ALLOW_PRODUCTION` mặc định `false`. Gateway đang bật mà một trong hai URL không phải host sandbox thì API từ chối khởi động. Đặt `true` chỉ khi chủ ý gọi cổng thật và thu tiền thật. Cờ này có trong `.env.example`, `scripts/init-env.mjs` và `docker-compose.yml`.

Đơn gửi `expire_duration_seconds` = cửa sổ 15 phút cộng 1 phút (960 giây, trong khoảng 300 đến 2.592.000 của tài liệu ZaloPay). Callback có MAC đúng, `app_id` khớp và số tiền khớp thì cộng ví một lần kể cả khi đơn đã `FAILED`. Callback lặp trả `return_code` 2 và không cộng lần hai.

Nếu cổng tắt (`ZALOPAY_ENABLED=false` hoặc thiếu key), `POST .../top-up-requests` trả 503. Form ví khi đó đi đường nạp trực tiếp, chỉ khi `PAYMENT_DIRECT_TOPUP_ENABLED=true`.

## Hợp đồng với ZaloPay

- Tạo đơn: `POST` JSON. MAC là HMAC-SHA256(key1, `app_id|app_trans_id|app_user|amount|app_time|embed_data|item`). `amount` là VND, không nhân 100. `app_trans_id` bắt đầu bằng `yyMMdd` theo giờ Việt Nam.
- `embed_data` chứa `redirecturl` trỏ về trang kết quả, kèm `app_trans_id`.
- Callback `POST /api/v1/payments/zalopay/callback`, không cần phiên. Hợp lệ khi HMAC-SHA256(key2, chuỗi `data` gốc) bằng `mac`. Trả `return_code` 1 (nhận), 2 (đã xử lý), -1 (từ chối). Lệch số tiền thì đơn vẫn `PENDING` và trả -1.
- Đơn còn hiệu lực 15 phút (`ZALOPAY_EXPIRE_MINUTES`). Hỏi trạng thái mà ZaloPay báo chưa thanh toán (`return_code` 3) thì đơn ở `PENDING`; quá 15 phút thì `FAILED`. `return_code` 2 trên query là `FAILED`. ZaloPay không gửi callback khi khách huỷ.

## Khi có tên miền

- `ZALOPAY_REDIRECT_URL` = `https://<tên-miền-web>/wallet/topup-result`.
- `ZALOPAY_CALLBACK_URL` = `https://<tên-miền-api>/api/v1/payments/zalopay/callback`. Tài liệu ZaloPay: callback production là HTTPS, cổng 443, TLS 1.2, không dùng IP trần. Sandbox cho phép cổng 80.
- Không có callback, ví vẫn được cộng khi khách quay về và query báo đã thanh toán.
