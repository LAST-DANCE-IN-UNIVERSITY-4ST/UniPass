Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên; phần ảnh giấy tờ thuộc Đo (Bảo), thẻ cứng thuộc Thu (Tuấn Anh)
Người phụ trách: Kiên
Mã Jira: UNI-86
Nguồn tham chiếu: `.vibe/UNI-86/SPECS.md`, `.vibe/UNI-86/PLAN.md`, `docs/specs/architecture/03-giao-dien-module.md`

# Chương 2 — Phân tích và thiết kế việc lưu và xem ảnh, tài liệu tải lên

## 2.1. Yêu cầu

| Mã | Yêu cầu |
|---|---|
| R1 | Xem ảnh và tài liệu nhanh, mở lại gần như tức thì; các ảnh của một hồ sơ hiện cùng lúc, mỗi ảnh có khung và trạng thái đang tải ngay từ đầu |
| R2 | Tải lên nhanh và ổn định; chọn nhiều tệp một lần, tải song song, có thanh tiến trình thật thay cho vòng quay |
| R3 | Giữ nguyên quyền xem tệp, giới hạn 5 MB và 5 tệp, định dạng cho phép, kiểm chữ ký tệp và SHA-256 |
| R4 | Chọn được kho lưu (Supabase hoặc Cloudinary) bằng một biến môi trường |
| R5 | Không đổi lược đồ cơ sở dữ liệu |

## 2.2. Các quyết định của người phụ trách

| Câu hỏi | Quyết định |
|---|---|
| Q1 | Mục tiêu "càng nhanh càng tốt", không đặt ngưỡng cứng; đo trước và sau |
| Q3, Q11 | Lúc đầu giữ Supabase, không đổi sang Cloudflare R2 trong hạn 20/11/2026. Sau đó Q15 đến Q21 đổi hướng sang Cloudinary, Supabase còn lại làm phương án lùi |
| Q4, Q12 | Ảnh căn cước luôn qua backend (kiểm quyền mỗi lần, truyền dần, cache riêng tư); bằng chứng sao kê, quyết định và quyền ưu tiên nhận URL ký, tải thẳng từ kho. Ảnh thẻ cứng chỉ được lưu song song, hiện chưa có điểm nào phục vụ xem lại ảnh này qua backend |
| Q5 | Tải lên vẫn qua backend để giữ kiểm chữ ký, cỡ, số tệp và SHA-256 |
| Q6 | Nén mọi ảnh JPEG và PNG ở trình duyệt trước khi gửi; PDF, DOCX, XLSX, CSV giữ nguyên; SHA-256 trong cơ sở dữ liệu là của tệp đã nén |
| Q9 | Thời gian chờ kho: đọc 10 giây, ghi 30 giây, đọc từ `.env` |
| Q12, Q18 | URL ký sống 300 giây chỉ thật với Supabase. Với Cloudinary gói Free, URL ký không hết hạn thật; `expiresAt` chỉ là gợi ý thời gian dùng lại cho giao diện |
| Q13 | Không thêm công việc nền giữ dự án Free hoạt động |
| Q14 | Trình duyệt giữ ảnh căn cước tối đa 300 giây (`Cache-Control: private`) |
| Q16 đến Q22 | Duyệt dịch vụ Cloudinary và SDK chính thức; mọi tệp có thể sang Cloudinary; không chuyển dữ liệu cũ; giữ hai lớp kho chọn bằng `STORAGE_PROVIDER`. Mặc định `cloudinary` trong `.env.example`, `init-env.mjs` và `docker-compose.yml`; trong mã Java, khi biến hoàn toàn vắng mặt thì lớp Supabase được bật (để test và chạy ngoài Docker không đòi khóa Cloudinary) |

## 2.3. Thiết kế

Mối nối là giao diện `EvidenceStorage`. Mọi dịch vụ nghiệp vụ gọi qua nó, nên đổi kho không đụng tới logic nghiệp vụ. Hai bản cài: `SupabaseEvidenceStorage` và `CloudinaryEvidenceStorage`. Biến `STORAGE_PROVIDER` chọn bản nào được tạo lúc khởi động.

```
Xem ảnh căn cước (ảnh thẻ cứng chỉ lưu, chưa có điểm xem lại)
  Trình duyệt ──(cookie phiên)──> Backend: kiểm quyền ──> kho (truyền dần)
                                         └─ Cache-Control: private, max-age=300

Xem bằng chứng sao kê, quyết định, quyền ưu tiên
  Trình duyệt ──> Backend: kiểm quyền ──> trả URL ký (url, expiresAt)
  Trình duyệt ──(URL ký)──> Kho/CDN       (ảnh: <img>; PDF, CSV: tải rồi hiện)
  Nếu URL ký lỗi: quay về đường qua backend

Tải lên
  Trình duyệt: nén ảnh, gửi bằng XMLHttpRequest (có phần trăm gửi đi)
  Backend: kiểm quyền, kiểm chữ ký, cỡ, số tệp, SHA-256 ──> lưu song song các ảnh của một lần nộp
           một ảnh lỗi thì xóa các ảnh đã lưu của lần đó
           và cả khóa của ảnh lỗi (khóa sinh trước khi ghi)
```

Bốn điểm xem URL ký mới, mỗi điểm giữ nguyên quy tắc quyền của điểm tải xuống tương ứng: sao kê theo tổ chức của người xem, văn bản quyết định (tệp chưa gắn quyết định chỉ người tải lên thấy), minh chứng quyền ưu tiên cho nhân viên duyệt, và cho chủ hồ sơ.

Cloudinary: mọi tệp đặt loại phát `authenticated`; JPEG và PNG lưu dạng ảnh, tệp khác dạng `raw`; loại suy ra từ đuôi của khóa lưu trữ nên không cần cột mới. URL ký sinh cục bộ bằng khóa bí mật của tài khoản, không gọi dịch vụ.

Giao diện tải lên dùng một hook chung gửi nhiều tệp song song, một thanh tiến trình cho mỗi tệp (phần trăm đã gửi, rồi "Đang lưu vào kho..."), và một nơi giữ giới hạn 5 tệp, 5 MB. Hộp chọn tệp của trình duyệt không đặt được số tệp tối đa, nên trang nhận các tệp đầu vừa giới hạn và báo một thông báo gộp cho phần bị bỏ.

## 2.4. Thay đổi so với thiết kế gốc

Không đổi bảng, cột hay khóa lưu trữ. Không có mục nào phải ghi vào "Nhật ký thay đổi thiết kế".

## 2.5. Rủi ro đã biết

| Rủi ro | Ghi chú |
|---|---|
| URL ký của Cloudinary không hết hạn thật trên gói Free | Ai có đường dẫn xem được tới khi tệp bị xóa; vì vậy ảnh căn cước vẫn đi qua backend. Bằng chứng quyền ưu tiên cũng nhận URL loại này: review vòng 1 (H1, CRITICAL) hỏi liệu loại giấy tờ trong minh chứng quyền ưu tiên có phải dữ liệu cá nhân cần đi qua backend không; người dùng chưa trả lời |
| Ảnh căn cước chưa có `ETag` | Review vòng 1 (F3): Q12 nêu `ETag` nhưng mã chỉ có `Cache-Control: private, max-age`; hết hạn thì tải lại cả ảnh. Chờ người quyết thêm hoặc bỏ |
| PDF bị chặn phát trên gói Free của Cloudinary | Chủ tài khoản phải bật mục phát PDF và ZIP trong phần bảo mật |
| Kiểm số tệp ở server làm trước khi lưu | Hai yêu cầu gửi đồng thời có thể cùng qua; giao diện đã chặn việc chọn quá giới hạn |
| Dự án Supabase gói Free tạm dừng sau một tuần không dùng | Chưa có biện pháp trong mã (người dùng chưa chọn); lần gọi đầu sau thời gian nghỉ có thể chờ lâu |
| Mạng Docker gây kẹt 15 đến 17 giây cho mỗi lần gửi tệp | Chưa kiểm chứng nguyên nhân; đổi kho không chắc khắc phục |
| Thêm thư viện Cloudinary kéo theo Apache HttpClient 5 | Các lời gọi AI, Gemini và ZaloPay trong cấu hình có thể chuyển sang thư viện này; cần kiểm tay. Review vòng 1 (F2) đề nghị thêm ca kiểm ZaloPay, OCR, gợi ý vé hoặc cố định nhà máy HTTP; chờ người quyết |

## 2.6. Giao diện giữa các module

Task chạm vào phần của ba người: Kiên (kho lưu, bằng chứng sao kê và quyết định), Bảo (ảnh căn cước, minh chứng quyền ưu tiên), Tuấn Anh (lưu ba ảnh của yêu cầu thẻ cứng song song). Các thay đổi nằm ở tầng dịch vụ và giao diện chung, không đổi hàm nào của giao diện giữa các module ngoài việc thêm `createSignedUrl` vào `EvidenceStorage`.
