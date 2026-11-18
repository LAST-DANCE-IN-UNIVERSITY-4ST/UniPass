Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-14
Nguồn tham chiếu: Đặc tả nhiệm vụ giao diện đăng nhập, bản 3, mục 6 [.vibe/UNI-14/SPECS.md]; Kế hoạch cài đặt [.vibe/UNI-14/PLAN.md]; Bản ghi kết quả kiểm thử [.vibe/UNI-14/TEST.md]

# Chương 3 — Cài đặt và thử nghiệm giao diện đăng nhập

Chương này nêu cách cài đặt giao diện đăng nhập, các màn hình và lời gọi, kết quả kiểm thử ngày 27/10/2026 và phần chưa làm. Nhiệm vụ không sửa phía máy chủ [1].

## 3.1. Cách triển khai

Giao diện viết bằng Next.js 16.4.3 (App Router) và TypeScript ở chế độ nghiêm ngặt. Phiên bản Next.js được nâng lên 16.4.3 vì bản 16.4.0 bị công cụ kiểm tra lỗ hổng báo lỗi nghiêm trọng [2]. Form, hộp thoại và ô nhập mã dùng Ant Design 6; bố cục dùng Tailwind CSS 4 với màu lấy từ bộ màu của hệ thống thiết kế; thông tin người dùng đang đăng nhập nằm trong bộ nhớ nhờ Zustand; chữ hiển thị có hai ngôn ngữ vi (mặc định) và en [2][3].

Trình duyệt chỉ gọi các đường dẫn cùng gốc với trang web. Cấu hình của Next.js chuyển tiếp các đường dẫn này đến máy chủ theo địa chỉ đọc từ tệp cấu hình môi trường, nên cookie phiên và cookie chống giả mạo yêu cầu là cookie của chính trang web [1]. Trong một màn hình, thứ tự xử lý là: thành phần màn hình gọi lớp dịch vụ; lớp dịch vụ gọi lớp gọi API, lớp này thêm header chống giả mạo yêu cầu, đọc phản hồi dạng mã, thông điệp và dữ liệu, rồi đổi lỗi thành một loại lỗi chung; kết quả cập nhật kho trạng thái người dùng; một thành phần canh cổng chuyển trang theo trạng thái đó [1][2].

Phía máy chủ và cơ sở dữ liệu không đổi: giao diện dùng lại máy chủ của chức năng đăng nhập phía máy chủ và không đọc bảng nào [1].

Dữ liệu người dùng trả về được kiểm kiểu khi chạy; sai dạng thì báo lỗi chung và không dùng dữ liệu hỏng [2]. Khi máy chủ trả 401 lúc đang đăng nhập, kho trạng thái về chưa đăng nhập kèm thông báo hết phiên, rồi trang chuyển về trang đăng nhập [1]. Câu lỗi của máy chủ được đối chiếu với 29 câu lỗi đã biết để hiện theo vi hoặc en; câu lạ hiện nguyên văn [1][2].

## 3.2. Giao diện và giao tiếp

Bảng 3.1. Các màn hình của giao diện đăng nhập

| Đường dẫn | Màn hình | Nội dung |
|---|---|---|
| /login | Khung hai cột: biểu ngữ bên trái, form bên phải | Email và mật khẩu, liên kết "Quên mật khẩu?", liên kết đăng ký, hộp tài khoản thử nghiệm, nút đổi ngôn ngữ [1] |
| /login (hộp thoại) | Nhập mã OTP của nhân viên | 6 ô mã, chữ "hiệu lực 3 phút", nút "Gửi lại mã" đếm 60 giây [1] |
| /login (hộp thoại) | Quên mật khẩu | Ba bước: email, mã xác thực, mật khẩu mới [1] |
| /register | Đăng ký hành khách | Hai bước; danh sách 5 điều kiện mật khẩu tự đánh dấu khi gõ [1] |
| /change-password | Đổi mật khẩu | Cảnh báo khi bị buộc đổi; nút "Đăng xuất" [1] |
| / và trang không tìm thấy | Chuyển trang | Đường dẫn gốc đưa đến trang đăng nhập hoặc trang của người dùng; hai trang đích bảng điều khiển và vé chưa làm nên hiện trang không tìm thấy [1] |

Ảnh chụp các màn hình do người phụ trách chèn khi dán vào đồ án.

Bảng 3.2. Các lời gọi từ giao diện đến máy chủ

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Xin mã chống giả mạo yêu cầu, khi chưa có cookie | GET /auth/csrf | Máy chủ, do lớp gọi API tự gọi |
| Đăng nhập chung | POST /auth/login | Máy chủ |
| Nhập mã OTP đăng nhập; gửi lại mã đăng nhập | POST /auth/login/verify-otp; POST /auth/login/resend-otp | Máy chủ |
| Đăng ký; xác minh email kèm họ tên; gửi lại mã đăng ký | POST /auth/register; POST /auth/register/verify-otp; POST /auth/register/resend-otp | Máy chủ |
| Quên mật khẩu: xin mã, kiểm mã, đặt mật khẩu mới | POST /auth/forgot-password; POST /auth/forgot-password/verify-otp; POST /auth/reset-password | Máy chủ |
| Hỏi người đang đăng nhập khi mở hoặc tải lại trang | GET /auth/me | Máy chủ |
| Đổi mật khẩu; đăng xuất | POST /auth/change-password; POST /auth/logout | Máy chủ |

Nguồn của bảng: danh sách lời gọi trong đặc tả giao diện [1]. Mỗi lời gọi gửi đi gắn header chống giả mạo yêu cầu đọc từ cookie [1].

## 3.3. Kiểm thử

Các ca kiểm thử được sinh từ đặc tả, gồm ca kịch bản tự động, ca thủ công với máy chủ thật và hàng kiểm thử đơn vị [4]. Môi trường: Windows 11, Node.js 24, Vitest 4.1 với jsdom; lời gọi mạng được giả ở ranh giới mạng nên không cần máy chủ [4]. Kết quả ngày 27/10/2026: 15 tệp, 92 trên 92 test đạt. Kiểm tra kiểu của TypeScript, kiểm tra mã, kiểm tra từ điển (136 khóa cho mỗi ngôn ngữ), kiểm tra màu theo bộ màu (34 tệp) và bản dựng đều đạt [4]. Thư mục test chia theo yêu cầu của người phụ trách: đơn vị, thành phần, và hướng dẫn các ca thủ công; không dùng Playwright theo quyết định trong đặc tả [4][1].

Bảng 3.3. Kết quả kiểm thử giao diện đăng nhập (chạy ngày 27/10/2026)

| Tình huống (mã ca) | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Gọi API (T1–T6): có hoặc chưa có cookie chống giả mạo yêu cầu; lỗi máy chủ; mất mạng; 401 khi đang đăng nhập | Header đúng; chưa có cookie thì xin mã trước; lỗi mang câu của máy chủ; mất mạng hiện câu theo ngôn ngữ; 401 kết thúc phiên; các hàm gọi đúng đường dẫn và thân | Đặc tả giao diện, mục 1.1 [1] | Đạt | Đạt |
| Đăng nhập (T7–T9, T11, T21, T22, T26) | Hành khách vào trang vé; nhân viên qua hộp thoại OTP vào bảng điều khiển; sai mật khẩu hiện câu của máy chủ; phải đổi mật khẩu thì vào trang đổi mật khẩu; hộp 16 email thử nghiệm; giao diện và lỗi hiện tiếng Anh | Đặc tả giao diện, mục 1.2, 1.4, 1.9 [1] | Đạt | Đạt |
| OTP nhân viên (T10, T27) | "Hiệu lực 3 phút"; khóa gửi lại 60 giây; gửi lại chỉ bằng email; đăng nhập lại khi mã còn chờ thì xin gửi lại và mở hộp thoại | Đặc tả giao diện, mục 1.3 [1] | Đạt | Đạt |
| Phiên (T5, T19, T20) | Thông báo hết phiên; chặn trang theo trạng thái; kết quả 200, 401, 403 của lời gọi hỏi người đang đăng nhập | Đặc tả giao diện, mục 1.4 [1] | Đạt | Đạt |
| Quên mật khẩu (T12, T13) | Ba lời gọi đúng thứ tự, gửi lại mã ở bước ba; mã sai giữ ở bước hai | Đặc tả giao diện, mục 1.5 [1] | Đạt | Đạt |
| Đăng ký (T14–T16, T25) | Họ tên gửi lại ở bước xác minh; email đã có giữ ở bước một; mật khẩu yếu không gửi request; quay lại cùng email không đăng ký lại | Đặc tả giao diện, mục 1.6 [1] | Đạt | Đạt |
| Đổi mật khẩu và đăng xuất (T17, T18, T24) | Đổi xong vào trang của người dùng; đăng xuất về trang đăng nhập; đăng xuất lỗi thì ở lại, vẫn đăng nhập | Đặc tả giao diện, mục 1.7 [1] | Đạt | Đạt |
| Kiểm tra tĩnh (T23) | Kiểm tra kiểu, kiểm tra mã, bản dựng, bộ màu đạt | Đặc tả giao diện, mục 1.9 [1] | Đạt | Đạt |
| Thủ công với máy chủ thật (M1–M4) | Đăng ký qua Mailpit; nhân viên đăng nhập với OTP; quên mật khẩu rồi đăng nhập lại; đăng nhập ở trình duyệt thứ hai đẩy trình duyệt thứ nhất về trang đăng nhập | Đặc tả giao diện, mục 1.2 đến 1.5 [1] | Đạt (người phụ trách chạy 27/10/2026) | Đạt |
| Kiểm tra mật khẩu (U1–U5): biên 7 và 8 ký tự, 64 và 65 ký tự, thiếu từng loại ký tự, quá 72 byte | 7 ký tự bị báo, 8 ký tự đạt; 64 đạt, 65 bị báo; mỗi mật khẩu thiếu một loại bị báo đúng điều kiện thiếu; quá 72 byte bị báo dù không quá 64 ký tự | Yêu cầu UP-IAM-28 [5] | Đạt | Đạt |
| Nơi đến (U6), email thử nghiệm (U7) | Nhân viên về bảng điều khiển, hành khách về trang vé, tài khoản bị buộc đổi mật khẩu về trang đổi mật khẩu; miền trống thì không có email, có miền thì có 16 email | Đặc tả giao diện, mục 1.2 và 1.4 [1] | Đạt | Đạt |
| Câu lỗi (U8, U11), đồng hồ đếm (U9), kho trạng thái (U10) | Câu đã biết hiện đúng ngôn ngữ, 29 câu khớp danh sách của máy chủ; đồng hồ 59 giây còn 1, 60 giây còn 0; thông báo hết phiên hiện một lần | Đặc tả giao diện, mục 1.1, 1.3, 1.4 [1] | Đạt | Đạt |

Tổng kết: 27 ca kịch bản tự động, 4 ca thủ công và 11 hàng kiểm thử đơn vị đều đạt; không ca nào không đạt hay chưa chạy. Ca T28 bị bỏ khi người phụ trách đổi quyết định về mục 1.3 của đặc tả [4].

Trong lúc kiểm thử, ca T25 tìm ra một lỗi thật: quay lại bước một với cùng email vẫn hiện ô mật khẩu. Lỗi đã sửa trong form đăng ký mà không đổi giá trị mong đợi nào [4].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1, đăng nhập chung và hộp thoại OTP cho nhân viên: đạt, theo nhóm đăng nhập và nhóm OTP nhân viên ở Bảng 3.3 [4].

Mục tiêu 2, đăng ký hai bước và quên mật khẩu ba bước: đạt, theo nhóm đăng ký và nhóm quên mật khẩu [4].

Mục tiêu 3, giữ các điểm an toàn của máy chủ: đạt, theo nhóm gọi API, nhóm phiên và nhóm quên mật khẩu [4].

Mục tiêu 4, chữ hiển thị đủ hai ngôn ngữ: đạt, theo ca giao diện tiếng Anh, ca lỗi tiếng Anh và hàng kiểm tra câu lỗi [4].

Bản ghi kiểm thử kết luận giao diện khớp đặc tả và gọi đúng các lời gọi của máy chủ [4].

## 3.5. Giới hạn

- Hai trang đích sau đăng nhập (bảng điều khiển và trang vé) chưa làm trong nhiệm vụ này; tạm hiện trang không tìm thấy [1].
- Nút đăng xuất chỉ có trên trang đổi mật khẩu vì khi đó chưa có khung trang chung [1].
- Ảnh chụp màn hình chưa có trong chương này; người phụ trách chèn khi dán [4].
- Ca thủ công với máy chủ thật do người phụ trách chạy một lần ngày 27/10/2026; không có kiểm thử tự động đầu cuối [4][1].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Form đăng nhập | LoginForm | frontend/src/features/auth/components/LoginForm.tsx |
| Hộp thoại OTP nhân viên | StaffOtpModal | frontend/src/features/auth/components/StaffOtpModal.tsx |
| Bước nhập mã dùng chung | OtpCodeStep | frontend/src/features/auth/components/OtpCodeStep.tsx |
| Hộp thoại quên mật khẩu | ForgotPasswordModal | frontend/src/features/auth/components/ForgotPasswordModal.tsx |
| Form đăng ký | RegisterForm | frontend/src/features/auth/components/RegisterForm.tsx |
| Form đổi mật khẩu | ChangePasswordForm | frontend/src/features/auth/components/ChangePasswordForm.tsx |
| Gợi ý quy tắc mật khẩu | PasswordPolicyHint | frontend/src/features/auth/components/PasswordPolicyHint.tsx |
| Biểu ngữ trang đăng nhập | LoginBanner | frontend/src/features/auth/components/LoginBanner.tsx |
| Nút đổi ngôn ngữ | LanguageSwitcher | frontend/src/components/LanguageSwitcher.tsx |
| Khôi phục phiên khi mở trang | SessionBootstrap, restoreSession | frontend/src/features/auth/components/SessionBootstrap.tsx; frontend/src/features/auth/lib/restoreSession.ts |
| Canh cổng chuyển trang | SessionGate, destination | frontend/src/features/auth/components/SessionGate.tsx; frontend/src/features/auth/lib/destination.ts |
| Kho trạng thái người dùng | useAuthStore | frontend/src/stores/authStore.ts |
| Lớp dịch vụ gọi máy chủ | authService | frontend/src/services/authService.ts |
| Lớp gọi API, header chống giả mạo yêu cầu | apiClient | frontend/src/lib/api/apiClient.ts |
| Kiểm tra quy tắc mật khẩu | checkPasswordPolicy | frontend/src/features/auth/lib/passwordPolicy.ts |
| Danh sách email thử nghiệm | demoStaffEmails | frontend/src/features/auth/lib/demoStaffEmails.ts |
| Đổi lỗi máy chủ sang câu theo ngôn ngữ | authErrorMessage | frontend/src/features/auth/lib/authErrorMessage.ts |
| Đồng hồ đếm lùi gửi lại | useCountdown | frontend/src/features/auth/hooks/useCountdown.ts |
| Chuyển tiếp đường dẫn đến máy chủ | rewrites | frontend/next.config.ts |
| Thông số cấu hình môi trường | API_URL, NEXT_PUBLIC_API_BASE_PATH, NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN | frontend/.env.example |

**Kết đoạn.** Mục 3.1 đến 3.6 nêu cách cài đặt giao diện, các màn hình và lời gọi, kết quả 27 ca kịch bản, 4 ca thủ công và 11 hàng kiểm thử đơn vị, đối chiếu bốn mục tiêu, các giới hạn và bảng tên trong mã.

## Tài liệu tham chiếu

[1] Đặc tả nhiệm vụ giao diện đăng nhập, bản 3, duyệt 27/10/2026, mục 1 (mục 1.1 đến 1.10). (.vibe/UNI-14/SPECS.md)
[2] Đặc tả nhiệm vụ giao diện đăng nhập, bản 3, mục 6 (đối chiếu với đặc tả, kết quả rà soát) và kế hoạch cài đặt giao diện đăng nhập. (.vibe/UNI-14/SPECS.md, .vibe/UNI-14/PLAN.md)
[3] Đặc tả nhiệm vụ giao diện đăng nhập, bản 3, mục 1.9 (giao diện chung: ngôn ngữ, màu, TypeScript).
[4] Bản ghi kết quả kiểm thử giao diện đăng nhập, chạy ngày 27/10/2026: 92 trên 92 test đạt. (.vibe/UNI-14/TEST.md)
[5] Đặc tả yêu cầu Đăng nhập và phân quyền (UP-SRS-01), bản 0.5, 23/10/2026, mục 3, yêu cầu UP-IAM-28 (chính sách mật khẩu). (docs/specs/kien/srs-01-dang-nhap.md)
