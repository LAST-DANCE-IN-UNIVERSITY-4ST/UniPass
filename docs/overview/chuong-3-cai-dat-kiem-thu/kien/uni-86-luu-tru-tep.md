Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên; phần ảnh giấy tờ thuộc Đo (Bảo), thẻ cứng thuộc Thu (Tuấn Anh)
Người phụ trách: Kiên
Mã Jira: UNI-86
Nguồn tham chiếu: `.vibe/UNI-86/SPECS.md` §6, `.vibe/UNI-86/PLAN.md`, `.vibe/UNI-86/TEST.md`

# Chương 3 — Cài đặt và kiểm thử việc lưu và xem ảnh, tài liệu tải lên

## 3.1. Cài đặt phía server

Backend Spring Boot 3.4, Java 21. Task thêm bốn điểm cấp URL ký và không đổi lược đồ.

| Tệp | Việc |
|---|---|
| `service/EvidenceStorage.java`, `dto/response/storage/EvidenceUrlResponse.java` | Thêm `createSignedUrl` và bản ghi trả `url`, `expiresAt` |
| `service/impl/SupabaseEvidenceStorage.java` | Gửi theo luồng với độ dài biết trước, thời gian chờ đọc và ghi lấy từ cấu hình, tiêu đề cache; đọc truyền dần qua `StreamedStorageResource`; ký URL; ghi thời gian mỗi lần gọi vào nhật ký |
| `service/impl/CloudinaryEvidenceStorage.java`, `config/CloudinaryConfig.java`, `config/CloudinaryProperties.java` | Kho Cloudinary, loại phát `authenticated`, ảnh dạng image và tệp khác dạng raw; chỉ được tạo khi `STORAGE_PROVIDER=cloudinary` |
| `service/impl/LocalPhotoStorageService.java` | `storeAll`: kiểm hết chữ ký trước, lưu song song bằng luồng ảo, lỗi một ảnh thì xóa các ảnh đã lưu |
| `service/impl/EvidenceFileStore.java` | Dùng lại byte đã đọc để băm và lưu, không đọc hai lần |
| Bốn dịch vụ và bốn controller | `.../download-url` cho bằng chứng sao kê, văn bản quyết định, minh chứng quyền ưu tiên (nhân viên và chủ hồ sơ), cùng quy tắc quyền với điểm tải xuống |
| Hai controller căn cước | `Cache-Control: private, max-age=<cấu hình>` cho ảnh qua backend |
| `pom.xml` | Thêm `cloudinary-http5` 2.6.0, ghim `httpclient5` 5.6.4 và `httpcore5` 5.4.3; tệp surefire đặt `STORAGE_PROVIDER=supabase` và các giá trị cấu hình kho cho kiểm thử |

Biến môi trường mới: `SUPABASE_READ_TIMEOUT_SECONDS`, `SUPABASE_WRITE_TIMEOUT_SECONDS`, `SUPABASE_SIGNED_URL_TTL_SECONDS`, `FILE_CACHE_PRIVATE_MAX_AGE_SECONDS`, `STORAGE_PROVIDER` (mặc định `cloudinary`), `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`, `CLOUDINARY_SIGNED_URL_TTL_SECONDS`, `CLOUDINARY_TIMEOUT_SECONDS`. Đã thêm vào `.env.example`, `scripts/init-env.mjs` và `docker-compose.yml`.

## 3.2. Cài đặt phía giao diện

`lib/storage/evidenceUrl.ts` nhớ URL ký tới 30 giây trước khi hết hạn. `useEvidenceImageSources` và `EvidenceImageFrame` cho mỗi ảnh một khung ngay lập tức với vòng quay, hiện ảnh khi xong, hiện lỗi trong khung của ảnh lỗi. `FilePreviewModal` lấy URL ký trước và quay về đường qua backend nếu lỗi. `compressImage.ts` nén ảnh và không bao giờ ném lỗi. `useEvidenceList` cho tệp vừa tải lên hiện ngay, và hai màn chi tiết chỉ làm mới phần cần thiết thay vì tải lại cả trang. `useEvidenceUploads`, `EvidenceUploadProgress`, `apiFormRequestWithProgress` (XMLHttpRequest) và `evidenceLimits.ts` làm phần chọn nhiều tệp, tải song song và thanh tiến trình ở bốn nơi tải tệp.

## 3.3. Kiểm thử

| Nhóm | Ca | Kết quả |
|---|---|---|
| Đơn vị backend | `SupabaseEvidenceStorageTest` (9), `LocalPhotoStorageServiceTest` (3), `CloudinaryEvidenceStorageTest` (8), `CloudinaryConfigTest` (2) | Đạt 22/22 |
| Kịch bản backend (PostgreSQL thật) | UNI-86 T1, T2, T5 (minh chứng quyền ưu tiên), T3 (sao kê theo tổ chức), T4 (tệp quyết định chưa gắn chỉ người tải lên thấy), T6, T7 (ảnh căn cước: cache riêng tư 300 giây, không `no-store`, chủ hồ sơ mới tải được) | Đạt |
| Đơn vị giao diện | `evidenceUrl.test.ts` (4, thêm một ca bỏ bộ nhớ đệm khi đổi người đăng nhập), `compressImage.test.ts` (4), `useEvidenceUploads.test.ts` (3) | Đạt 11/11 |
| Hồi quy | `OperatorStatementScenarioTest` (47), `SettlementApprovalScenarioTest` (33), `EntitlementApplicationScenarioTest` (14), `IdentityVerificationScenarioTest` (15), `IdentityVerificationUnitTest` (8) | Đạt |
| Kiểm tra kiểu, eslint, i18n, design token, `next build` | | Đạt; design token 500 vi phạm, bằng mức trước task |

Các ca màn hình (T11 đến T19) do người dùng kiểm tay vì cần trình duyệt, Supabase hoặc Cloudinary thật; cho tới khi điền xong thì kết luận chưa phải `KHỚP SPEC`. Ca T8 (lưu mặt sau lỗi thì trả 503 và dọn mặt trước) chỉ phủ ở mức đơn vị bằng U7, kèm ca kịch bản T1 của UNI-103 cho nhánh lưu thành công; chưa có ca kịch bản lỗi lưu vì kho giả không có chế độ lỗi.

### Sửa mã sau review vòng 1

| Mã | Sửa |
|---|---|
| F1 | `evidenceUrl.ts`: bộ nhớ đệm URL ký bị bỏ khi người đăng nhập đổi, để người sau không nhận URL đã cấp cho người trước mà không qua kiểm quyền; thêm một ca vitest |
| F5 | `CloudinaryEvidenceStorage`: lỗi chạy bất ngờ (`RuntimeException`) được đổi thành `EVIDENCE_STORAGE_UNAVAILABLE`, nhật ký chỉ ghi khóa, không ghi URL ký |
| F6 | `LocalPhotoStorageService.storeAll`: khóa sinh trước khi ghi, khi lỗi xóa cả khóa của ảnh lỗi chứ không chỉ các ảnh đã lưu |
| F7 | `IdentityReviewController`, `PassengerIdentityController`: mô tả OpenAPI của hai điểm ảnh căn cước nêu đúng quyền và cache riêng tư; `docs/api/` do UniBot xuất lại |
| F11 | `compressImage.ts`: tô nền trắng trước khi mã hóa JPEG nên PNG trong suốt không thành nền đen |

Số ca sau sửa: backend 22 ca đơn vị, frontend 11 ca cho kho và tải lên.

## 3.4. Giới hạn đã biết

| Giới hạn | Ghi chú |
|---|---|
| Chưa kiểm với Cloudinary thật | Không có tài khoản trong lúc làm; định dạng URL ký, việc phát PDF và việc ghi đè loại `authenticated` cho tệp raw cần thử thật (ca T16, T17) |
| Chưa có số đo độ trễ thật | Ca T14 và T18 chờ người dùng đo trước và sau, và so sánh chạy trong Docker với ngoài Docker |
| Chưa chứng minh được nguyên nhân kẹt 15 giây | Nhật ký chỉ ra lỗi mạng; nếu đúng thì đổi kho không khắc phục |
| Ca cũ `PhysicalCardRequestScenarioTest#t4_photosWrittenToDisk` hỏng | Hỏng từ trước task: mã gốc đã lưu ảnh qua kho, còn ca đọc tệp từ thư mục đĩa. Lớp test này không có kho giả nên chạy nó ghi ảnh lên kho thật theo `.env` |
| 7 ca frontend hỏng ở phần không đụng tới | Menu, 16 tài khoản demo, gợi ý chuyến, form quyền ưu tiên, hộp thư thông báo. Ca form quyền ưu tiên hỏng cả khi gỡ thay đổi của task |
| Chưa chạy lại toàn bộ test backend | Chỉ chạy 6 lớp liên quan và các ca đơn vị của task |
| Quyết định đang chờ người | H1 (minh chứng quyền ưu tiên nhận URL không hết hạn thật trên Cloudinary), F2 (Apache HttpClient 5 lan sang ba `RestTemplate`), F3 (ảnh căn cước chưa có `ETag`). Chưa xử lý |
| Chưa có ca cho hai đường tải lên đồng thời vượt giới hạn 5 tệp | Rủi ro đã nêu ở chương 2 |
