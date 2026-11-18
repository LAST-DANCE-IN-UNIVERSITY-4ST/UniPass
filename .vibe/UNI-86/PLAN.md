# Plan: UNI-86 — Upload/xem ảnh và tài liệu trên Supabase nhanh và ổn định

Status: `APPROVED` (Q14 đã trả lời: 300 giây; mode auto, `approve 1` bao trùm bước 2 và 3)
Spec: `.vibe/UNI-86/SPECS.md` (Q1 đến Q14 đã trả lời)
Framework: Spring Boot 3.4 (`server/`) cho kho lưu, quyền và URL; Next.js (`frontend/`) cho cách hiển thị và nén ảnh. Không có công thức tiền. Không có migration. Không thư viện mới.

## 0. Quyết định thiết kế (từ Answer của người dùng)

| Mã | Quyết định | Nguồn |
|---|---|---|
| D1 | ~~Giữ Supabase, không thêm công cụ~~ Đổi ngày 12/11/2026: giữ lớp Supabase (đã lấy lại từ stash), **thêm lớp Cloudinary**, chọn bằng `STORAGE_PROVIDER=supabase\|cloudinary` (không đặt thì Supabase). Xem §9 | Q3, Q11 (bị thay), Q15–Q22 |
| D2 | Ảnh CCCD (hai mặt, người dùng và nhân viên) và ảnh thẻ cứng: vẫn qua backend, kiểm quyền mỗi lần, **stream** xuống trình duyệt, `Cache-Control: private, max-age=<env>` | Q4, Q12 (C) |
| D3 | Bằng chứng sao kê, bằng chứng quyết định, bằng chứng quyền ưu tiên (nhân viên và chủ hồ sơ): backend kiểm quyền rồi cấp **signed URL 300 giây** | Q4, Q8, Q12 |
| D4 | Upload qua backend, giữ kiểm chữ ký tệp, cỡ, số tệp, SHA-256. Không đọc tệp hai lần, không đệm RAM khi gửi sang Supabase, lưu nhiều ảnh **song song**, dọn ảnh đã lưu nếu một ảnh lỗi | Q5 |
| D5 | Nén mọi tệp ảnh ở trình duyệt trước khi gửi (mọi form có ảnh); không nén PDF, DOCX, XLSX, CSV | Q6 |
| D6 | Timeout đọc 10 giây, ghi 30 giây, từ `.env` | Q9 |
| D7 | Không thêm job giữ dự án Free, không ảnh thu nhỏ | Q13, Q7 |
| D8 | Màn xem ảnh dùng `<img src>`, tải các ảnh song song; PDF/CSV/văn bản vẫn qua `fetch` rồi `blob` (hiện nguyên ảnh nhưng không dùng `<iframe src=URL Supabase>` vì chưa kiểm chứng được Supabase có cho phép nhúng PDF không); nếu URL ký lỗi thì quay về đường backend cũ (`/download?inline=true`) | Q8 |

## 1. Functions

| Hàm | Vào | Ra | Lỗi | Spec |
|---|---|---|---|---|
| `EvidenceStorage.createSignedUrl(key)` | khóa lưu trữ | `EvidenceUrlResponse(url, expiresAt)` | 404 `EVIDENCE_NOT_FOUND`; 503 `EVIDENCE_STORAGE_UNAVAILABLE` | Q4, Q12 |
| `SupabaseEvidenceStorage.store` (sửa) | khóa, luồng, cỡ, loại | khóa | 503 `EVIDENCE_STORAGE_UNAVAILABLE` | Q5, Q9 |
| `SupabaseEvidenceStorage.loadAsResource` (sửa) | khóa | `Resource` stream, có cỡ từ header `Content-Length` | 404 `EVIDENCE_NOT_FOUND` | Q4 (D2), Q9 |
| `PhotoStorageService.storeAll(files)` | danh sách ảnh | danh sách khóa cùng thứ tự | 422 `INVALID_PHOTO_FORMAT` (kiểm hết trước khi lưu); 503 | Q5 |
| `OperatorStatementService.evidenceUrl(statementId, evidenceId)` | | `EvidenceUrlResponse` | 403 `UNAUTHORIZED`, 404 `STATEMENT_NOT_FOUND`/`EVIDENCE_NOT_FOUND` (như `downloadEvidence`) | Q12 |
| `SettlementRunService.decisionEvidenceUrl(runId, evidenceId)` | | `EvidenceUrlResponse` | 404 `EVIDENCE_NOT_FOUND` (tệp chưa gắn quyết định chỉ người tải lên thấy, như `downloadDecisionEvidence`) | Q12 |
| `EntitlementReviewService.evidenceUrl(entitlementId, evidenceId)` | | `EvidenceUrlResponse` | 404 (như `downloadEvidence`) | Q12 |
| `PassengerEntitlementApplicationService.myEvidenceUrl(userId, entitlementId, evidenceId)` | | `EvidenceUrlResponse` | 403 `UNAUTHORIZED`, 404 | Q12 |
| `EvidenceFileStore.validateAndStore` (sửa) | tệp | `StoredFile` | như cũ | Q5 |
| Frontend `fetchEvidenceUrl(path)` | đường `.../download-url` | URL ký, dùng lại tới `expiresAt` trừ 30 giây | lỗi API | Q4, Q12 |
| Frontend `compressImageForUpload(file)` (sửa) | tệp | tệp nén, hoặc nguyên bản nếu lỗi giải mã | không ném lỗi | Q6 |

Mỗi hàm service ghi log vào, ra, lỗi; không ghi token của URL ký (Safety: không in bí mật).

## 2. Files (production)

### Backend (`server/src/main/java/vn/unipass/`)

| Tệp | Thay đổi | Chủ |
|---|---|---|
| `config/SupabaseProperties.java` | Thêm `readTimeoutSeconds`, `writeTimeoutSeconds`, `signedUrlTtlSeconds` (`@NotNull @Positive`) | Kiên |
| `config/FileCacheProperties.java` (mới) | `unipass.file-cache.private-max-age-seconds` (`@NotNull @PositiveOrZero`) | Kiên |
| `config/AppConfig.java` | Đăng ký `FileCacheProperties`; bean `storageExecutor` (luồng ảo, `Executors.newVirtualThreadPerTaskExecutor`); `httpClient` đặt `Version.HTTP_2` rõ ràng | Kiên |
| `service/EvidenceStorage.java` | Thêm `createSignedUrl` | Kiên |
| `dto/response/storage/EvidenceUrlResponse.java` (mới) | record `url`, `expiresAt` + `@Schema` | Kiên |
| `service/impl/StreamedStorageResource.java` (mới) | `Resource` bọc `InputStream` của phản hồi Supabase, `contentLength` lấy từ header, đóng luồng sau khi ghi | Kiên |
| `service/impl/SupabaseEvidenceStorage.java` | `store`: gửi luồng với `Content-Length` đã biết, header `cache-control`, timeout ghi; `loadAsResource`: `BodyHandlers.ofInputStream`, timeout đọc; `createSignedUrl`: `POST /storage/v1/object/sign/{bucket}/{key}`; `exists`, `delete` dùng timeout cấu hình | Kiên |
| `service/PhotoStorageService.java`, `service/impl/LocalPhotoStorageService.java` | Thêm `storeAll` song song, kiểm chữ ký hết rồi mới lưu, lỗi thì xóa các khóa đã lưu | Bảo (CCCD, quyền ưu tiên), Tuấn Anh (thẻ cứng) |
| `service/impl/PassengerIdentityApplicationServiceImpl.java` | `submit` dùng `storeAll` cho hai mặt | Bảo |
| `service/impl/PhysicalCardRequestServiceImpl.java` | `submit` dùng `storeAll` cho ba ảnh | Tuấn Anh |
| `service/impl/EvidenceFileStore.java` | Dùng lại byte đã đọc thay vì đọc `getInputStream` lần hai | Kiên |
| `service/OperatorStatementService.java`, `impl/OperatorStatementServiceImpl.java` | `evidenceUrl`; tách hàm tìm tệp dùng chung với `downloadEvidence` | Kiên |
| `service/SettlementRunService.java`, `impl/SettlementRunServiceImpl.java` | `decisionEvidenceUrl`; tách hàm tìm tệp dùng chung với `downloadDecisionEvidence` | Kiên |
| `service/EntitlementReviewService.java`, `impl/EntitlementReviewServiceImpl.java` | `evidenceUrl`; tách hàm tìm tệp | Bảo |
| `service/PassengerEntitlementApplicationService.java`, `impl/PassengerEntitlementApplicationServiceImpl.java` | `myEvidenceUrl`; tách hàm tìm tệp | Bảo |
| `controller/OperatorStatementController.java` | `GET /{id}/evidence/{evidenceId}/download-url` | Kiên |
| `controller/SettlementRunController.java` | `GET /{id}/decision-evidence/{evidenceId}/download-url` | Kiên |
| `controller/EntitlementReviewController.java` | `GET /{id}/evidence/{evidenceId}/download-url` | Bảo |
| `controller/PassengerEntitlementController.java` | `GET /passengers/me/entitlements/{id}/evidence/{evidenceId}/download-url` | Bảo |
| `controller/PassengerIdentityController.java`, `controller/IdentityReviewController.java` | `/photo/download` thêm `Cache-Control: private, max-age=<FileCacheProperties>` | Bảo |
| `constant/ResponseMessage.java` | `EVIDENCE_URL_SUCCESS` | Kiên |
| `server/src/main/resources/application.properties` | Khóa mới `${ENV}` không giá trị mặc định | Kiên |

Cấu hình (chỉ tên, cùng thay đổi): `.env.example`, `scripts/init-env.mjs` (`KEYS`), `docker-compose.yml`, `docs/deploy/backend-deploy.md`:
`SUPABASE_READ_TIMEOUT_SECONDS`, `SUPABASE_WRITE_TIMEOUT_SECONDS`, `SUPABASE_SIGNED_URL_TTL_SECONDS`, `FILE_CACHE_PRIVATE_MAX_AGE_SECONDS`.

### Frontend (`frontend/src/`)

| Tệp | Thay đổi |
|---|---|
| `lib/images/compressImage.ts` | Bọc `try/catch` (HEIC hoặc lỗi giải mã trả tệp gốc), tên mặc định `image`, bỏ qua tệp không phải JPEG/PNG |
| `lib/storage/evidenceUrl.ts` (mới) | `fetchEvidenceUrl(path)` có bộ nhớ đệm theo `path` tới `expiresAt` trừ 30 giây |
| `types/storage.ts` (mới) | `EvidenceUrl` |
| `services/identityService.ts`, `services/entitlementService.ts`, `services/clearingService.ts` | Nén các tệp ảnh song song (`Promise.all`) trước khi tạo `FormData`; URL xem ảnh quyền ưu tiên chuyển sang `.../download-url` |
| `components/review/useEvidenceImageSources.ts` (mới), `components/review/EvidenceImageFrame.tsx` (mới, thêm sau lần xem giao diện đầu: mỗi ảnh có khung và trạng thái đang tải ngay lập tức) |  Hook và khung dùng chung cho hai component dưới đây |
| `components/review/EvidenceImageModal.tsx`, `components/review/AuthenticatedEvidenceImages.tsx` | `<img src>` cho mọi ảnh, tải song song, bỏ `ensureCsrfToken` và `blob`; ảnh có `signed: true` thì lấy URL ký trước; `onError` hiện `Alert` và thử đường backend |
| `features/clearing/components/FilePreviewModal.tsx` | Với `fileUrl` kết thúc bằng `/download`: lấy URL ký từ `.../download-url`; ảnh dùng `<img src>`; PDF/CSV/văn bản `fetch` URL ký rồi `blob`; lỗi thì dùng đường `inline=true` cũ. Nút "Tải xuống" giữ nguyên. Sáu nơi gọi không đổi |
| `features/identity/components/IdentityReviewPanel.tsx`, `features/entitlement/components/EntitlementReviewPanel.tsx`, `features/profile/components/PassengerVerifyHistory.tsx` | Truyền `signed: true` cho ảnh quyền ưu tiên; ảnh CCCD vẫn đường backend |

Không thêm chuỗi i18n mới (dùng `common.imageLoadError` có sẵn). Không đổi bảng, cột, màu, bố cục.

## 3. Mapper

Không có chuyển entity sang DTO mới: `EvidenceUrlResponse` chỉ mang `url` và `expiresAt` do kho lưu trả. Không cần `mapper/`.

## 4. API docs (`unipass-api-docs`)

| Endpoint | Tag | Công khai? | Mã lỗi nghiệp vụ | Nhóm `OpenApiConfig` |
|---|---|---|---|---|
| `GET /operator-statements/{id}/evidence/{evidenceId}/download-url` | `Operator Statements` (tag hiện có của controller) | Không, `SETTLEMENT:READ` kèm phạm vi tổ chức | 403 `UNAUTHORIZED`, 404 `EVIDENCE_NOT_FOUND`, 503 `EVIDENCE_STORAGE_UNAVAILABLE` | `3-chia-duyet` |
| `GET /settlement-runs/{id}/decision-evidence/{evidenceId}/download-url` | tag hiện có của controller | Không, `SETTLEMENT:RUN` hoặc `SETTLEMENT:APPROVE` | 404 `EVIDENCE_NOT_FOUND`, 503 | `3-chia-duyet` |
| `GET /entitlements/{id}/evidence/{evidenceId}/download-url` | tag hiện có | Không, `ENTITLEMENT:REVIEW` | 404 `EVIDENCE_NOT_FOUND`, 503 | `2-do` |
| `GET /passengers/me/entitlements/{id}/evidence/{evidenceId}/download-url` | tag hiện có | Không, chủ hồ sơ | 403 `UNAUTHORIZED`, 404, 503 | `2-do` |

Hai `GET .../photo/download` của CCCD: cập nhật mô tả (có cache riêng tư). Xác minh ở bước 3 tên tag và nhóm thật bằng cách đọc controller và `OpenApiConfig`. `EvidenceUrlResponse` có `@Schema` cho `url` và `expiresAt`. Tệp xuất: `docs/api/openapi.json`, `docs/api/chia-duyet.md`, `docs/api/do.md`, `docs/api/README.md` nếu đổi (`scripts/unipass.sh docs`).

## 5. Tệp test (bước 4 thêm, bước này chưa tạo)

| Loại | Tệp |
|---|---|
| Kịch bản (T) | `server/src/test/java/vn/unipass/storage/EvidenceUrlScenarioTest.java` (mới, nền `AuthScenarioSupport`, kho giả) cho T1 đến T9 |
| Đơn vị (U) backend | `server/src/test/java/vn/unipass/service/impl/SupabaseEvidenceStorageTest.java` (sửa); `LocalPhotoStorageServiceTest.java` (mới) |
| Cập nhật kho giả | `OperatorStatementScenarioTest.InMemoryEvidenceStorage`, `EntitlementScenarioSupport.InMemoryEvidenceStorage` thêm `createSignedUrl` |
| Đơn vị frontend | `frontend/src/lib/storage/evidenceUrl.test.ts`, `frontend/src/lib/images/compressImage.test.ts` |
| Màn hình | Người dùng kiểm tay ở `approve ui` (T10 đến T13); đo độ trễ T14 |

Test cũ `SupabaseEvidenceStorageTest.storeThrowsOnSupabaseError`, `storeThrowsOnIOException` đang kỳ vọng `UNCATEGORIZED_EXCEPTION` trong khi mã ném `EVIDENCE_STORAGE_UNAVAILABLE`. Bước 4 sửa kỳ vọng theo `ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE` (mã hiện hành là nguồn), ghi vào `TEST.md`.

## 6. Overview (bước 4 mới tạo)

- `docs/overview/chuong-1-co-so/kien/uni-86-luu-tru-tep.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-86-luu-tru-tep.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-86-luu-tru-tep.md`

(Tên tệp đổi từ `...-supabase` thành `uni-86-luu-tru-tep` vì task nay có hai kho, Supabase và Cloudinary.)

## 7. Lệnh test

- Backend, từ `server/` trong PowerShell: `.\mvnw.cmd test -Dtest=SupabaseEvidenceStorageTest,LocalPhotoStorageServiceTest,EvidenceUrlScenarioTest` (kịch bản cần PostgreSQL thật như các scenario hiện có; theo ghi chú `running-server-tests` của dự án).
- Frontend, từ `frontend/` trong PowerShell (ổ `D:` viết hoa): `npx vitest run src/lib`; `npx tsc --noEmit`; sau `approve ui`: `npm run lint`, `node .cursor/skills/unipass-frontend/scripts/check-i18n.mjs`, `node .cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs`, `npm run build` một lần cuối.
- Tài liệu API: `scripts/unipass.sh docs`.

## 9. Cloudinary (đổi hướng 12/11/2026, Q15–Q22)

Nền: toàn bộ §1 đến §8 giữ nguyên (stash đã `apply`, không `pop`, stash còn làm bản sao lưu). Thêm một lớp kho mới sau cùng mối nối `EvidenceStorage`; không đổi controller, service nghiệp vụ, frontend, bảng, cột.

### 9.1 Quyết định

| Mã | Quyết định | Nguồn |
|---|---|---|
| C1 | Thư viện `com.cloudinary:cloudinary-http5` **2.6.0** (bản mới nhất trên Maven Central 28/10/2026, MIT). Ghim `httpclient5.version` 5.6.4 và `httpcore5.version` 5.4.3 theo POM của SDK, vì Spring Boot 3.4 quản lý bản cũ hơn | Q16 |
| C2 | Lớp mới `CloudinaryEvidenceStorage`; `SupabaseEvidenceStorage` giữ nguyên. Chọn bằng biến `STORAGE_PROVIDER` đọc trực tiếp từ môi trường qua `@ConditionalOnProperty(name = "STORAGE_PROVIDER")`: `cloudinary` bật lớp Cloudinary, `supabase` bật lớp Supabase; biến hoàn toàn không có thì lớp Supabase bật (để test không đòi khóa Cloudinary). Giá trị mặc định ghi trong `.env.example`, `init-env.mjs`, `docker-compose.yml` là **cloudinary** (người dùng 12/11/2026: "default là cloud") | Q21 |
| C3 | Mọi tệp đặt loại phát `authenticated`: ảnh JPEG/PNG là `resource_type=image` (public_id bỏ đuôi), tệp khác (PDF, DOCX, XLSX, CSV) là `resource_type=raw` (public_id giữ đuôi). Loại suy ra từ đuôi của khóa lưu trữ nên không cần cột mới | Q17 (A), Q18 (A) |
| C4 | URL ký: `cloudinary.url().resourceType(..).type("authenticated").signed(true)`. Trên gói Free URL ký **không hết hạn thật**; `expiresAt` = giờ hiện tại + `CLOUDINARY_SIGNED_URL_TTL_SECONDS` chỉ là gợi ý thời gian giao diện dùng lại URL | Q18 (A) |
| C5 | `loadAsResource` (ảnh CCCD và thẻ cứng qua backend) lấy bằng `HttpClient` hiện có từ URL ký, stream như lớp Supabase (`StreamedStorageResource`) | Q18 (A), Q14 |
| C6 | Cấu hình Cloudinary chỉ được nạp khi `STORAGE_PROVIDER=cloudinary`; khi dùng Supabase thì không cần biến `CLOUDINARY_*` | Q21 |
| C7 | Việc người dùng làm ngoài mã: tạo tài khoản, đặt `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` vào `.env`, bật "Allow delivery of PDF and ZIP files" trong Settings → Security | Q17, Q22 |

### 9.2 Files

| Tệp | Thay đổi |
|---|---|
| `server/pom.xml` | Thêm dependency `cloudinary-http5` 2.6.0 và hai property `httpclient5.version`, `httpcore5.version` |
| `config/CloudinaryProperties.java` (mới) | `unipass.cloudinary.*`: `cloudName`, `apiKey`, `apiSecret`, `signedUrlTtlSeconds`, `timeoutSeconds` (`@Validated`) |
| `config/CloudinaryConfig.java` (mới) | `@ConditionalOnProperty(STORAGE_PROVIDER=cloudinary)` + `@EnableConfigurationProperties(CloudinaryProperties)`; bean `Cloudinary` (`secure=true`, `timeout` giây) |
| `service/impl/CloudinaryEvidenceStorage.java` (mới) | `store` (upload byte[], `type=authenticated`, `overwrite=true`), `loadAsResource` (stream từ URL ký), `createSignedUrl`, `delete` (`invalidate=true`), `exists` (Admin API). Lỗi SDK hoặc mạng: `EVIDENCE_STORAGE_UNAVAILABLE`; không thấy tệp: `EVIDENCE_NOT_FOUND` |
| `service/impl/SupabaseEvidenceStorage.java` | Thêm `@ConditionalOnProperty(name = "STORAGE_PROVIDER", havingValue = "supabase", matchIfMissing = true)` |
| `server/src/main/resources/application.properties` | Khóa `unipass.cloudinary.*` = `${CLOUDINARY_...}` không giá trị mặc định (chỉ đọc khi lớp Cloudinary bật) |
| `.env.example`, `scripts/init-env.mjs`, `docker-compose.yml`, `docs/deploy/backend-deploy.md` | `STORAGE_PROVIDER`, `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`, `CLOUDINARY_SIGNED_URL_TTL_SECONDS`, `CLOUDINARY_TIMEOUT_SECONDS` |
| `docs/agent/orchestrator.md` | Thêm hàng duyệt Cloudinary và SDK (UNI-86 Q16) vào danh sách đã duyệt |

### 9.5 Giao diện upload nhiều tệp và thanh tiến trình (yêu cầu 12/11/2026)

Người dùng: "giao diện upload không cho chọn nhiều ảnh 1 lúc và nút upload phải chờ upload xong mới được upload tiếp -> chậm. Fix: cho upload nhiều ảnh 1 lúc. Thay quá trình load quay tròn bằng thanh tiến trình upload". Áp dụng cho bốn nơi tải tệp bằng chứng và văn bản đính kèm; không đổi backend, bảng, cột.

| Tệp | Thay đổi |
|---|---|
| `frontend/src/lib/api/apiClient.ts` | `UploadProgress` và `apiFormRequestWithProgress` (XMLHttpRequest, vì `fetch` không báo tiến trình gửi); `percent` tối đa 99 khi đang gửi, `sent` khi đã gửi đủ byte |
| `frontend/src/services/clearingService.ts` | `uploadStatementEvidence`, `uploadDecisionEvidence` nhận `onProgress` |
| `frontend/src/features/clearing/lib/useEvidenceUploads.ts` (mới) | Hook gửi nhiều tệp song song; giới hạn 5 tệp và 5 MB tính cả tệp đang gửi; làm mới trang một lần khi cả đợt xong |
| `frontend/src/features/clearing/lib/evidenceLimits.ts` (mới) | Một nơi giữ giới hạn 5 tệp và 5 MB (khớp `EVIDENCE_MAX_FILES_PER_STATEMENT`, `EVIDENCE_MAX_FILE_SIZE_BYTES`, srs-08 UP-CLR-29) cho cả 4 màn; hộp chọn tệp của trình duyệt không đặt được tối đa N tệp nên chỉ nhận N tệp đầu và báo một thông báo gộp |
| `frontend/src/features/clearing/components/EvidenceUploadProgress.tsx` (mới) | Mỗi tệp một thanh tiến trình: phần trăm gửi đi, rồi "Đang lưu vào kho...", hoặc lỗi kèm nút đóng |
| `StatementEvidenceSection.tsx`, `DecisionEvidenceUpload.tsx`, `DisputeStatementModal.tsx`, `RejectRunModal.tsx` | `<input multiple>`, bỏ vòng quay và `loading` trên nút, dùng hook và thanh tiến trình |
| `dictionaries/vi.json`, `en.json` | `common.uploadSending`, `common.uploadSaving`, `common.uploadFailed` |

Quyết định: màn sao kê và hộp thoại khiếu nại giữ giới hạn 5 tệp mỗi sao kê (srs-08 UP-CLR-29); màn duyệt và hộp thoại từ chối kỳ chỉ giới hạn mỗi đợt 5 tệp, tổng số tệp chờ do server giữ. Rủi ro đã biết: kiểm số tệp ở server làm trước khi lưu nên hai yêu cầu gửi đồng thời có thể cùng qua; giao diện đã chặn việc chọn quá 5 tệp.

### 9.3 Test (bước 4)

`CloudinaryEvidenceStorageTest` (mới, Mockito cho `Cloudinary` và `Uploader`, `Cloudinary` thật chỉ để dựng URL), `CloudinaryConfigTest` (mới, `ApplicationContextRunner`). Ca trong `TEST.md` U11 đến U16 và T16 đến T18.

### 9.4 Rủi ro

| # | Điều | Xử lý |
|---|---|---|
| R6 | Thêm `httpclient5` vào classpath làm `ClientHttpRequestFactories.get(settings)` trong `AppConfig` (AI, Gemini, ZaloPay) chuyển sang Apache HttpClient 5 | Ghi vào `DELIVERY.md`; kiểm tay ZaloPay, OCR, gợi ý vé sau khi build |
| R7 | PDF bị chặn phát trên gói Free nếu chưa bật "Allow delivery of PDF and ZIP files" | `DELIVERY.md` ghi bước bật; lỗi hiện là `EVIDENCE_STORAGE_UNAVAILABLE` |
| R8 | Nếu nguyên nhân chậm là mạng Docker (Q19) thì Cloudinary cũng chậm | Q19 (A): người dùng kiểm tra ngoài Docker; kho chọn bằng `STORAGE_PROVIDER` nên đổi lại không mất công |
| R9 | `type=authenticated` với `resource_type=raw` và `overwrite`: tài liệu SDK chưa nêu rõ | Test thật bằng T16; nếu lỗi, thử bỏ `overwrite` (khóa lưu trữ có UUID nên không ghi đè) |

## 8. Rủi ro và điều chưa kiểm chứng

| # | Điều | Cách xử lý |
|---|---|---|
| R1 | Định dạng phản hồi `POST /object/sign` của Supabase (`signedURL` tương đối) suy từ SDK, chưa gọi thật | Đọc `signedURL` từ JSON; ghép với `{url}/storage/v1`; test bằng phản hồi giả; người dùng thử với Supabase thật ở T14 |
| R2 | `fetch` URL ký từ trình duyệt cần CORS của Supabase | Có đường lùi về backend (D8) nên không chặn |
| R3 | Spring Security mặc định thêm `Cache-Control: no-store`; header của controller phải thắng | T6 kiểm header thực tế qua `MockMvc` chạy đủ bộ lọc bảo mật |
| R4 | Trình duyệt giữ ảnh CCCD trong cache tới `max-age` trên máy dùng chung | `private`, thời gian đọc từ `.env`, giá trị ở Q14 |
| R5 | Supabase Free tạm dừng sau 1 tuần không dùng | Q13: không làm; ghi `DELIVERY.md` |
