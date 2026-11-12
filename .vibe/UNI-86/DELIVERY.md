# Delivery: UNI-86

## What landed

Giảm độ trễ khi tải lên, xem ảnh và tài liệu, và cho chọn kho lưu bằng một biến môi trường.

- **Xem ảnh nhanh hơn.** Ảnh căn cước qua backend, truyền dần, `Cache-Control: private` 300 giây. Bằng chứng sao kê, văn bản quyết định và minh chứng quyền ưu tiên nhận URL ký từ bốn điểm `GET .../download-url`, tải thẳng từ kho. Các ảnh của một hồ sơ tải cùng lúc, mỗi ảnh có khung và vòng quay ngay từ đầu.
- **Tải lên.** Vẫn qua backend để giữ kiểm chữ ký tệp, cỡ, số tệp và SHA-256. Lưu các ảnh của một lần nộp song song, lỗi một ảnh thì dọn hết. Nén ảnh JPEG và PNG ở trình duyệt trước khi gửi. Chọn nhiều tệp, tải song song, thanh tiến trình thật cho mỗi tệp (bốn nơi tải tệp). Tệp vừa tải lên hiện ngay, trang không tải lại cả kỳ.
- **Chọn kho bằng `STORAGE_PROVIDER`**: `cloudinary` (mặc định trong `.env.example`, `init-env.mjs`, `docker-compose.yml`) hoặc `supabase`. Mã Java vẫn bật lớp Supabase khi biến hoàn toàn vắng mặt.
- Không đổi bảng, cột, khóa lưu trữ hay quy tắc nghiệp vụ.

## Files to add

Toàn bộ tệp của task nằm trong `server/`, `frontend/`, `docs/api/`, `docs/overview/`, `docs/agent/orchestrator.md`, `docs/deploy/backend-deploy.md`, `.env.example`, `docker-compose.yml`, `scripts/init-env.mjs` và thư mục `.vibe/UNI-86/`. Mới đáng chú ý:

- Backend: `CloudinaryEvidenceStorage`, `CloudinaryConfig`, `CloudinaryProperties`, `FileCacheProperties`, `StreamedStorageResource`, `EvidenceUrlResponse`; sửa `SupabaseEvidenceStorage`, `LocalPhotoStorageService`, `EvidenceFileStore`, bốn dịch vụ và sáu controller, `AppConfig`, `pom.xml`.
- Frontend: `evidenceUrl.ts`, `useEvidenceImageSources.ts`, `EvidenceImageFrame.tsx`, `useEvidenceList.ts`, `useEvidenceUploads.ts`, `EvidenceUploadProgress.tsx`, `evidenceLimits.ts`, `apiFormRequestWithProgress` trong `apiClient.ts`; sửa `FilePreviewModal`, `compressImage.ts`, ba service, bốn màn tải tệp.
- Test: `LocalPhotoStorageServiceTest`, `CloudinaryEvidenceStorageTest`, `CloudinaryConfigTest`, mở rộng `SupabaseEvidenceStorageTest` và bốn lớp scenario; ba tệp vitest mới.
- Tài liệu: `docs/api/do.md`, `docs/api/chia-duyet.md`, `docs/api/openapi.json`; ba trang overview `uni-86-luu-tru-tep.md`.

Không stage `.env`, `.cursor/agent-gate.json`.

## Commit message

`UNI-86: speed up file upload and view, and choose the file store (Supabase or Cloudinary) with STORAGE_PROVIDER`

## Human does this

1. Xem các tệp đã stage (`git diff --cached --stat`).
2. Commit với dòng trên.
3. Triển khai theo các bước dưới.

## Run

Từ thư mục gốc:

1. `node scripts/init-env.mjs` (thêm các khóa còn thiếu vào `.env`, không ghi đè giá trị cũ).
2. Nếu dùng Cloudinary (mặc định): tạo tài khoản, vào Settings → Security bật **"Allow delivery of PDF and ZIP files"**, rồi đặt `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` trong `.env`. Nếu thiếu một trong ba biến, server **không khởi động** và báo thiếu biến nào. Muốn quay lại Supabase: đặt `STORAGE_PROVIDER=supabase`.
3. `docker compose up -d --build server` (mã Java đổi nên bắt buộc build lại).
4. Frontend: `npm run dev` trong `frontend/` (hoặc build lại ảnh frontend).

Test (PowerShell, từ `server/`): `.\mvnw.cmd test -Dtest=LocalPhotoStorageServiceTest,SupabaseEvidenceStorageTest,CloudinaryEvidenceStorageTest,CloudinaryConfigTest`. Scenario cần PostgreSQL và `.env` nạp vào môi trường; `pom.xml` ép `STORAGE_PROVIDER=supabase` cho test. Frontend: `npx vitest run tests/unit/storage tests/unit/clearing/useEvidenceUploads.test.ts` (PowerShell, chữ `D:` viết hoa).

## Config

Tên biến, không có giá trị:

`SUPABASE_READ_TIMEOUT_SECONDS`, `SUPABASE_WRITE_TIMEOUT_SECONDS`, `SUPABASE_SIGNED_URL_TTL_SECONDS`, `FILE_CACHE_PRIVATE_MAX_AGE_SECONDS`, `STORAGE_PROVIDER`, `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`, `CLOUDINARY_SIGNED_URL_TTL_SECONDS`, `CLOUDINARY_TIMEOUT_SECONDS`. Đã thêm vào `.env.example`, `scripts/init-env.mjs`, `docker-compose.yml`, `docs/deploy/backend-deploy.md`. Biến `CLOUDINARY_*` chỉ được đọc khi `STORAGE_PROVIDER=cloudinary`; biến `SUPABASE_*` vẫn bắt buộc có trong `.env` (khi khởi động và khi chạy test).

## Tests that passed

- Đơn vị backend: 22/22 (`SupabaseEvidenceStorageTest` 9, `LocalPhotoStorageServiceTest` 3, `CloudinaryEvidenceStorageTest` 8, `CloudinaryConfigTest` 2).
- Đơn vị frontend: 11/11 (`evidenceUrl` 4, `compressImage` 4, `useEvidenceUploads` 3).
- Kịch bản backend trên PostgreSQL thật: UNI-86 T1 đến T7 đạt; hồi quy `OperatorStatementScenarioTest` 47, `SettlementApprovalScenarioTest` 33, `EntitlementApplicationScenarioTest` 14, `IdentityVerificationScenarioTest` 15, `IdentityVerificationUnitTest` 8 đạt. Sau các sửa theo review chỉ chạy lại 22 ca đơn vị backend và 11 ca frontend, không chạy lại các ca scenario.
- `tsc`, eslint (0 lỗi), `check-i18n`, `check-design-tokens` (500, bằng mức cũ), `next build`: đạt.
- `docs/api/` xuất lại từ server tạm và kiểm "up to date".

Không đạt, không do task: `PhysicalCardRequestScenarioTest#t4_photosWrittenToDisk` (hỏng từ trước: mã gốc đã lưu ảnh qua kho, ca đọc từ đĩa; lớp test này không có kho giả nên chạy nó lưu ảnh lên kho thật theo `.env`). 7 ca frontend hỏng ở phần không đụng tới: `navConfig` U1 và U9, `demoStaffEmails` U7, `LoginForm` T21b, `RecommendationCard`, `EntitlementApplyForm` T11, `NotificationInbox` T20. Chỉ `EntitlementApplyForm` T11 đã thử gỡ thay đổi của task mà vẫn hỏng.

## Việc người dùng phải kiểm tay (chưa chạy)

T11, T12, T13 (màn xem ảnh và xem trước), T14 và T18 (đo độ trễ trong và ngoài Docker), T15 (nén ảnh), T16 và T17 (Cloudinary thật, gồm PDF và tải về), T19 (chọn nhiều tệp, thanh tiến trình), T20 (ZaloPay, quét CCCD bằng AI, gợi ý vé sau khi build).

## Điều cần biết và rủi ro còn mở

- **Q23 (CRITICAL), chưa trả lời.** Khi dùng Cloudinary, bằng chứng quyền ưu tiên nhận URL ký **không hết hạn thật** trên gói Free: ai có đường dẫn xem được tới khi tệp bị xóa. Thu hồi: xóa tệp, hoặc đổi API secret làm vô hiệu mọi URL đã ký. Ảnh căn cước và ảnh thẻ cứng không bị ảnh hưởng (căn cước đi qua backend).
- **Q24, chưa trả lời.** Thư viện Cloudinary kéo `httpclient5` vào classpath; ba `RestTemplate` (ZaloPay, Gemini, AI gợi ý) trong `AppConfig` có thể chuyển sang Apache HttpClient 5. Chưa kiểm. ZaloPay nằm trên đường nạp tiền, cần thử tay (T20). Nếu lỗi: ép ba lời gọi này dùng JDK `HttpClient`.
- **Q25, chưa trả lời.** Ảnh căn cước không có `ETag` (spec Q12 có nhắc); hết 300 giây thì tải lại toàn bộ.
- **Chưa chứng minh được nguyên nhân kẹt 15 đến 17 giây** mỗi lần gửi tệp lên Supabase từ Docker; log chỉ ra lỗi mạng, nên đổi kho chưa chắc nhanh hơn. Cần T14 và T18.
- **Supabase gói Free tự tạm dừng** sau một tuần không dùng (chưa làm job giữ hoạt động theo Q13).
- Hai yêu cầu gửi đồng thời có thể cùng qua kiểm số tệp ở server; giao diện đã chặn việc chọn quá 5 tệp.
- Thời hạn đọc thân luồng từ kho chưa có (chỉ có khi nhận header); đường lỗi giữa lúc mở luồng và lúc ghi chưa đóng luồng (F4).
- Rà soát vòng 2 đã bị người dùng bỏ; không có `REVIEW-2.md` và không có điểm vòng 2.
- Mã Java vẫn bật lớp Supabase khi `STORAGE_PROVIDER` hoàn toàn vắng mặt (để test và chạy ngoài Docker không đòi khóa Cloudinary), trái với mặc định `cloudinary` của cấu hình.
- Tệp đã lưu ở kho này không mở được khi đổi sang kho kia (khóa trong cơ sở dữ liệu không ghi kho nào giữ tệp); không chuyển dữ liệu cũ (Q21).
- `scripts/test-report.mjs` ghép nhầm mã T trùng giữa các task nên `TEST.md` điền tay.

## Thay đổi thiết kế cần báo team

Không có. Không bảng hay cột nào bị bỏ, đổi tên hay chuyển. Task chạm vào phần của ba người nên cần báo: Kiên (kho lưu, bằng chứng sao kê và quyết định), Bảo (ảnh căn cước, minh chứng quyền ưu tiên, bốn endpoint `download-url` mới của quyền ưu tiên và hai endpoint ảnh căn cước có cache), Tuấn Anh (`PhysicalCardRequestServiceImpl.submit` lưu ba ảnh song song bằng `storeAll`; ca scenario thẻ cứng T4 hỏng từ trước).
