# Hướng dẫn tạo VNPay Sandbox và nối vào UniPass

Tài liệu này dành cho máy local. Tiền trên sandbox là tiền giả lập. Không dán `VNPAY_TMN_CODE` hay `VNPAY_HASH_SECRET` vào chat, commit, hoặc log.

Nguồn (kiểm tra lại ngày 10/11/2026):

- Thanh toán PAY: [https://sandbox.vnpayment.vn/apis/docs/thanh-toan-pay/pay.html](https://sandbox.vnpayment.vn/apis/docs/thanh-toan-pay/pay.html)
- Thẻ test: [https://sandbox.vnpayment.vn/apis/vnpay-demo/](https://sandbox.vnpayment.vn/apis/vnpay-demo/)
- Mã lỗi: [https://sandbox.vnpayment.vn/apis/docs/bang-ma-loi/](https://sandbox.vnpayment.vn/apis/docs/bang-ma-loi/)
- Liên hệ kỹ thuật: [https://sandbox.vnpayment.vn/apis/contact/](https://sandbox.vnpayment.vn/apis/contact/)
- Cổng merchant mới (đăng nhập, không phải form đăng ký): [https://doitac-test.vnpaytest.vn/login](https://doitac-test.vnpaytest.vn/login)

Code UniPass đã làm phần ký và xác nhận. Bạn chỉ đăng ký sandbox, điền `.env`, rồi nạp thử trên web.

## Báo cáo không chờ được mail VNPay

Đừng gắn cổng khác (MoMo, PayOS, SePay). Cổng nào cũng chờ duyệt tài khoản, và code chỉ ký với VNPay.

Đường đã có sẵn, chạy ngay: nạp thẳng vào ví. `POST /api/v1/wallets/{id}/top-up` kiểm PIN rồi cộng số dư và ghi sổ cái. Cờ này là Q22 = B: tắt mặc định, bật khi demo.

Trong `.env` gốc:

```text
VNPAY_ENABLED=false
PAYMENT_DIRECT_TOPUP_ENABLED=true
```

Rồi tạo lại container:

```powershell
docker compose up -d --force-recreate server
```

Màn ví: cổng trả 503 thì form gọi nạp trực tiếp. Nhập PIN xong số dư tăng, có biên lai «SANDBOX · TIỀN GIẢ LẬP». Khi mail VNPay tới, đặt `VNPAY_ENABLED=true`, điền hai mã, tạo lại container. Form tự chuyển sang cổng, không sửa code lần nữa.

## Code đang làm gì

| Việc | Chỗ trong code |
|---|---|
| Đọc cấu hình | `server/src/main/java/vn/unipass/config/VnPayProperties.java`, `application.properties` (`unipass.vnpay.*`) |
| Tạo URL thanh toán đã ký HMAC-SHA512 | `TopUpPaymentServiceImpl.doCreate` |
| Trình duyệt quay về | `GET /api/v1/payments/vnpay/return` |
| VNPay gọi máy chủ (IPN) | `GET /api/v1/payments/vnpay/ipn` |
| Hỏi VNPay giao dịch thật sự thành công chưa (QueryDr) | `VnPayGatewayClientImpl` → `VNPAY_API_URL` |
| Màn nạp và trang kết quả | `/wallet`, `/wallet/topup-result` |

`vnp_Amount` = số VND × 100. Nạp 10.000 đồng thì URL có `vnp_Amount=1000000`. `vnp_TxnRef` là UUID của payment, bỏ dấu `-`.

Số dư **không** tăng lúc bấm Nạp. Đơn ở `PENDING`. Số dư tăng khi QueryDr (hoặc IPN) báo thành công và số tiền khớp.

Máy local không nhận IPN (VNPay cần URL HTTPS công khai). Local vẫn cộng ví được: khi khách quay về `http://localhost:3000/wallet/topup-result`, frontend gọi `/payments/vnpay/return`, backend kiểm chữ ký rồi hỏi QueryDr.

```text
Ví (đã đăng nhập, đã có PIN)
  → POST /api/v1/wallets/{id}/top-up-requests
  → backend trả paymentUrl (sandbox.vnpayment.vn, đã ký)
  → trình duyệt sang trang VNPay, thanh toán bằng thẻ test
  → VNPay redirect về /wallet/topup-result?vnp_...
  → frontend GET /api/v1/payments/vnpay/return?...
  → backend QueryDr
  → SUCCEEDED thì cộng ví
```

IPN là đường phụ, dùng khi backend có địa chỉ công khai. Xem mục cuối.

## Trước khi bắt đầu

1. Backend đang chạy và nhận `.env` ở thư mục gốc repo. Cách đang dùng trong dự án là Docker Compose: service `server` có `env_file: .env` và các dòng `VNPAY_*` trong `docker-compose.yml`.
2. Frontend đang chạy (`npm run dev`), thường là `http://localhost:3000`.
3. `frontend/.env.local` có:

```text
API_URL=http://localhost:8080
NEXT_PUBLIC_API_BASE_PATH=/api/v1
```

`API_URL` trỏ tới Spring Boot. `NEXT_PUBLIC_API_BASE_PATH` trùng `API_BASE_PATH` trong `.env` gốc (mặc định `/api/v1`). Frontend **không** giữ mã VNPay.

4. Có một tài khoản hành khách, ví `ACTIVE`, và đã đặt PIN ví (6 số). Form nạp bắt PIN trước khi tạo đơn.

## Bước 1. Lấy mã sandbox

Form tự đăng ký [https://sandbox.vnpayment.vn/devreg/](https://sandbox.vnpayment.vn/devreg/) **đã chết**. Mở ra đúng câu bạn thấy: «Rất tiếc, trang bạn tìm kiếm không tồn tại. Phát triển bởi VNPAY © 2025». HTTP 404, kiểm tra ngày 10/11/2026. Trang tài liệu PAY vẫn gắn link đó, bấm vào cũng ra 404. Nút «Đăng ký» trên [trang đăng nhập merchant cũ](https://sandbox.vnpayment.vn/merchantv2/Users/Login.htm) cũng trỏ vào `/devreg`.

URL thanh toán `https://sandbox.vnpayment.vn/paymentv2/vpcpay.html` vẫn sống. Đừng mở URL đó bằng tay: thiếu chữ ký thì cổng không có gì để hiện. UniPass chỉ ghép URL đó sau khi bạn đã có hai mã và bấm Nạp trên ví.

Cách lấy `vnp_TmnCode` và `vnp_HashSecret` hiện tại:

1. Gửi mail tới `kythuatctt@vnpay.vn` (kỹ thuật cổng, ghi trên [trang liên hệ sandbox](https://sandbox.vnpayment.vn/apis/contact/)). Có thể gửi thêm `hotro@vnpay.vn`. Xin **thông số sandbox**, không xin cổng thật. Nội dung gợi ý:

```text
Em cần mã kết nối sandbox (vnp_TmnCode và vnp_HashSecret) để tích hợp thử.
Website: http://localhost:3000
Return URL: http://localhost:3000/wallet/topup-result
Môi trường: sandbox, tiền giả lập.
Form https://sandbox.vnpayment.vn/devreg/ hiện trả 404.
```

2. Nếu trước đây đã đăng ký và còn email VNPay, lấy hai mã trong email đó. Đăng nhập cổng mới [https://doitac-test.vnpaytest.vn/login](https://doitac-test.vnpaytest.vn/login) (số điện thoại hoặc VNPAY ID). Cổng cũ [https://sandbox.vnpayment.vn/merchantv2/Users/Login.htm](https://sandbox.vnpayment.vn/merchantv2/Users/Login.htm) có banner từ 20/08/2024 chuyển sang cổng này. Hash secret thường chỉ có trong email. Không thấy trên cổng thì hỏi lại `kythuatctt@vnpay.vn`, đừng tự bịa mã.

3. Khi mail trả lời, website khai báo phải là `http://localhost:3000`. `vnp_ReturnUrl` trong code đi về đúng origin đó. Khai báo domain khác rồi return về localhost thì VNPay từ chối URL thanh toán.

Sandbox không cần giấy phép kinh doanh. Giấy tờ doanh nghiệp chỉ khi xin môi trường thật. UniPass demo giữ URL sandbox.

Lấy hai giá trị từ email trả lời:

| Trong email | Biến UniPass |
|---|---|
| Mã website / Terminal ID / `vnp_TmnCode` | `VNPAY_TMN_CODE` |
| Chuỗi bí mật / Secret Key / `vnp_HashSecret` | `VNPAY_HASH_SECRET` |

Copy nguyên văn, không thêm dấu cách đầu cuối, không bọc thêm dấu `"`. Không gửi hai giá trị này cho người khác. UniPass demo giữ URL sandbox, không đổi sang cổng production.

## Bước 2. Điền `.env` ở thư mục gốc

Mở file `.env` cạnh `docker-compose.yml` (không phải `frontend/.env.local`). Khối mẫu nằm trong `.env.example`. Sửa thành:

```text
VNPAY_ENABLED=true
VNPAY_TMN_CODE=<mã website trong email>
VNPAY_HASH_SECRET=<chuỗi bí mật trong email>
VNPAY_PAY_URL=https://sandbox.vnpayment.vn/paymentv2/vpcpay.html
VNPAY_API_URL=https://sandbox.vnpayment.vn/merchant_webapi/api/transaction
VNPAY_RETURN_URL=http://localhost:3000/wallet/topup-result
VNPAY_EXPIRE_MINUTES=15
PAYMENT_DIRECT_TOPUP_ENABLED=false
```

Ý nghĩa, khớp code:

| Biến | Giá trị local | Code dùng để |
|---|---|---|
| `VNPAY_ENABLED` | `true` | `false` thì `POST .../top-up-requests` trả 503 “Cổng thanh toán đang tắt hoặc chưa được cấu hình” |
| `VNPAY_TMN_CODE` | mã email cấp | tham số `vnp_TmnCode` |
| `VNPAY_HASH_SECRET` | secret email cấp | HMAC-SHA512 khi tạo URL, khi kiểm return/IPN, và khi gọi QueryDr |
| `VNPAY_PAY_URL` | URL sandbox ở trên | gốc của `paymentUrl`. Có chữ `sandbox` thì màn hình hiện nhãn SANDBOX |
| `VNPAY_API_URL` | URL QueryDr ở trên | `POST` JSON `vnp_Command=querydr` |
| `VNPAY_RETURN_URL` | `http://localhost:3000/wallet/topup-result` | `vnp_ReturnUrl`. Phải trùng trang frontend, kể cả cổng |
| `VNPAY_EXPIRE_MINUTES` | `15` | `vnp_ExpireDate` = giờ tạo đơn + 15 phút (giờ `Asia/Ho_Chi_Minh`) |
| `PAYMENT_DIRECT_TOPUP_ENABLED` | `false` | `true` chỉ để nạp thẳng không qua cổng lúc dev. Demo để `false` |

Không thêm biến IPN. Code không gửi `vnp_IpnUrl` trên từng giao dịch. IPN là một URL bạn khai với VNPay khi đã có host công khai (mục cuối).

Đừng commit `.env`.

## Bước 3. Cho backend đọc lại cấu hình

Spring Boot không tự đọc file `.env`. Docker Compose mới đưa biến vào container. Sửa `.env` xong phải tạo lại container `server` (restart process cũ giữ env cũ).

Từ thư mục gốc repo, PowerShell:

```powershell
docker compose up -d --force-recreate server
```

Đợi container khỏe. API local mặc định là `http://localhost:8080`. Nếu `unipass start` đã dời cổng vì 8080 bận, `API_URL` trong `frontend/.env.local` phải trùng cổng đó, rồi chạy lại `npm run dev`.

Kiểm tra nhanh: đăng nhập hành khách, mở ví, bấm nạp. Nếu vẫn 503 “Cổng thanh toán đang tắt”, container chưa nhận `VNPAY_ENABLED=true`.

## Bước 4. Frontend

`npm run dev` đang chạy thì giữ nguyên. Trang kết quả đã có:

`frontend/src/app/(dashboard)/wallet/topup-result/page.tsx`

VNPay gắn query `vnp_TxnRef`, `vnp_Amount`, `vnp_SecureHash`, … vào `VNPAY_RETURN_URL`. `TopUpResultPanel` gửi nguyên query đó lên `GET /api/v1/payments/vnpay/return`. Next rewrite `/api/v1/*` sang `API_URL`. Không cấu hình thêm trên frontend.

Sau khi đổi `frontend/.env.local` thì tắt và chạy lại `npm run dev`.

## Bước 5. Thanh toán thử

1. Đăng nhập hành khách trên `http://localhost:3000`.
2. Vào ví. Nếu chưa có PIN, đặt PIN 6 số.
3. Nhập số tiền từ **10.000** đến **20.000.000**, bội số của **1.000**. Ví dụ `10000`.
4. Xác nhận bằng PIN. Trình duyệt chuyển sang `https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?...`.
5. Trên trang VNPay chọn **thẻ nội địa / NCB** (đừng dùng thẻ thật). Thẻ thành công, theo trang demo chính thức:

| Mục | Giá trị |
|---|---|
| Ngân hàng | NCB |
| Số thẻ | `9704198526191432198` |
| Tên chủ thẻ | `NGUYEN VAN A` |
| Ngày phát hành | `07/15` |
| OTP | `123456` |

6. Sau OTP, trình duyệt về:

```text
http://localhost:3000/wallet/topup-result?vnp_TxnRef=...&vnp_SecureHash=...
```

7. Trang hiện thành công, số dư tăng đúng số vừa nạp, biên lai có nhãn **SANDBOX · TIỀN GIẢ LẬP**.

Trong khoảng 15 phút kể từ lúc tạo đơn, trang kết quả có thể còn `PENDING` vài giây rồi tự hỏi lại (tối đa 8 lần, cách 3 giây). Hết 15 phút mà QueryDr vẫn không xác nhận thì đơn chuyển `FAILED`, ví không cộng.

Hủy trên trang VNPay (`vnp_ResponseCode=24`) thì IPN (nếu có) ghi `CANCELLED`. Đường return local lấy kết quả từ QueryDr, không lấy mã trên URL làm quyết định cộng tiền.

## Khi đã có domain công khai (IPN)

Chỉ làm bước này sau khi web và API có HTTPS. Máy `localhost` bỏ qua.

1. `VNPAY_RETURN_URL` = `https://<domain-web>/wallet/topup-result`.
2. Gửi VNPay **IPN URL** (tài liệu PAY: cài IPN rồi gửi lại URL này khi thiết lập xong):

```text
https://<domain-api>/api/v1/payments/vnpay/ipn
```

`/api/v1` là `API_BASE_PATH`. Method là **GET**. Endpoint public, không cần đăng nhập. Bảo vệ bằng HMAC. Trả JSON đúng tên trường VNPay yêu cầu, không bọc `ApiResponse`:

```json
{"RspCode":"00","Message":"Confirm Success"}
```

| `RspCode` | Khi nào |
|---|---|
| `00` | Đã ghi nhận (kể cả hủy / thất bại) |
| `01` | Không có đơn với `vnp_TxnRef` |
| `02` | Đơn không còn `PENDING` (gọi lại không cộng lần hai) |
| `04` | `vnp_Amount` khác số tiền đơn |
| `97` | Sai chữ ký |
| `99` | `VNPAY_ENABLED` đang tắt |

VNPay gọi lại tối đa 10 lần, cách 5 phút, khi nhận `01`, `04`, `97`, `99` hoặc timeout. `00` và `02` thì dừng.

Đổi return URL hoặc IPN thì khai lại đúng domain đã đăng ký với merchant sandbox đó. Secret sandbox không dùng cho cổng thật.

## Sự cố thường gặp

| Hiện tượng | Việc kiểm tra |
|---|---|
| 503, “Cổng thanh toán đang tắt hoặc chưa được cấu hình” | `VNPAY_ENABLED=true` và đã `--force-recreate server` |
| Trang VNPay báo sai chữ ký / không vào được cổng | `VNPAY_HASH_SECRET` lệch email (dấu cách, dấu ngoặc, nhầm mã website với secret) |
| “Website chưa đăng ký” / return URL không hợp lệ | Domain lúc đăng ký sandbox khác `http://localhost:3000` |
| Về đúng `/wallet/topup-result` nhưng báo chữ ký không hợp lệ | Secret lúc tạo URL khác secret lúc kiểm. Tạo lại container sau khi sửa secret, rồi nạp đơn mới |
| Kẹt `PENDING`, số dư không tăng | Backend không ra được `https://sandbox.vnpayment.vn`. Xem log `VnPayGatewayClient.queryTransaction`. QueryDr mã `97` là sai secret, `02` là sai `vnp_TmnCode`, `91` là không thấy giao dịch |
| Hết giờ, đơn `FAILED` | Quá `VNPAY_EXPIRE_MINUTES` (15). Tạo đơn mới |
| 400 số tiền | Dưới 10.000, trên 20.000.000, hoặc không chia hết 1.000 |
| Không hiện form nạp, bắt đặt PIN | Đặt PIN ví trước |
| Sửa `.env` mà hành vi không đổi | Container hoặc `npm run dev` vẫn giữ env cũ |

Log backend (không in secret):

```powershell
docker compose logs server --tail 100
```

Tìm `TopUpPaymentService.createTopUp`, `confirmFromReturn`, `VnPayGatewayClient.queryTransaction`.
