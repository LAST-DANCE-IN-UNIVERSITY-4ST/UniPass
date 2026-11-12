# Session

- Jira: UNI-86
- Title: Xử lý vấn đề upload/get image (ảnh, tài liệu trên Supabase) rất chậm
- Session: 2026-11-12
- Status: done
- Updated: 2026-11-12

## Task

Người dùng giao ngày 12/11/2026 (nguyên văn):
- Chủ đề: "Xử lý vấn đề upload/get image rất chậm".
- Chi tiết: "Hiện tại hệ thống đang dùng supabase để lưu, xem,.. ảnh hoặc tài liệu tải lên. Tuy nhiên khi tải, xem hoặc thực hiện các hành động liên quan đến tài liệu quá trình mất vài giây hoặc thậm chí lâu hơn mới hiển thị hoặc tương tác => tìm solution fix tối ưu hơn hiệu quả đảm bảo độ trễ thấp nhất gần như là tức thì".
- Skills: áp dụng các skills liên quan trong `.cursor/`.

"Xong" nghĩa là: xem và tải ảnh/tài liệu hiện ngay (mục tiêu số cụ thể chờ người dùng ở Q1), không đổi schema, không làm yếu quyền truy cập ảnh CCCD.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-11-12 | 1 | opened | Mở task UNI-86 qua UniBot, mode auto. Đọc `SupabaseEvidenceStorage`, `LocalPhotoStorageService`, `EvidenceFileStore`, các controller `.../download`, `AuthenticatedEvidenceImages`, `EvidenceImageModal`, `FilePreviewModal`, `compressImage.ts` |
| 2026-11-12 | 1 | specs-written | `SPECS.md` có bảng nguyên nhân chậm và bảng câu hỏi, chờ trả lời và `approve 1` |
| 2026-11-12 | 1 | answers-1 | Người dùng trả Q1–Q10 (nhiều câu giao quyền chọn cho UniBot). Tra thêm: Supabase Free tạm dừng sau 1 tuần, chỉ CDN cơ bản; Cloudflare R2 free 10 GB, egress miễn phí. Thêm Q11 (R2), Q12 (quyền xem ảnh CCCD với signed URL), Q13 (job giữ dự án Free hoạt động). Chờ trả lời Q11–Q13 rồi `approve 1` |
| 2026-11-12 | 1 | answers-2 | Người dùng: Q11 không đổi, Q12 duyệt (hướng C), Q13 chưa làm (không thêm job). Mọi ô Answer đã có. Chờ `approve 1` |

| 2026-11-12 | 1 | approved | Người dùng gửi `approve 1` |
| 2026-11-12 | 2 | auto-advance | covered by approve 1. `approvedThrough = 1`. Đọc controller, service, kho giả, test hiện có, `AppConfig`, `application.properties`, `compressImage.ts`, `FilePreviewModal.tsx` |
| 2026-11-12 | 2 | plan-written | `PLAN.md`, `TEST.md` (T1–T15, U1–U10) viết xong. Phát hiện thiếu một con số: thời gian cache ảnh CCCD trong trình duyệt (Q14). Dừng, `awaitingApproval = true`, chưa viết mã |

| 2026-11-12 | 2 | answer-14 | Người dùng: Q14 "duyệt" (A, 300 giây). `SPECS.md`, `PLAN.md`, `TEST.md` về `APPROVED` |
| 2026-11-12 | 3 | auto-advance | covered by approve 1. `approvedThrough = 2`. Code theo `PLAN.md`; có màn hình nên dừng ở `approve ui` (người dùng gõ `approve ui` trước khi có mã: không tính, đã báo) |

| 2026-11-12 | 3 | scope-note | Người dùng hỏi "Q12 cách nào nhanh hơn" (trả lời: B nhanh hơn C một chặng ở lần xem đầu) rồi chốt "Không cần Q12 chuyển hướng B. Đây là phạm vi demo". Giữ hướng C |
| 2026-11-12 | 3 | coded | Backend: `SupabaseProperties`, `FileCacheProperties`, `AppConfig` (executor, HTTP/2), `EvidenceStorage.createSignedUrl`, `EvidenceUrlResponse`, `StreamedStorageResource`, `SupabaseEvidenceStorage` (stream, timeout, ký URL), `LocalPhotoStorageService.storeAll`, `EvidenceFileStore` (không đọc hai lần), 4 service + 4 controller `download-url`, 2 controller CCCD có `Cache-Control private`, `ResponseMessage.EVIDENCE_URL_SUCCESS`, `.env.example`, `scripts/init-env.mjs`, `docker-compose.yml`, `application.properties`, `docs/deploy/backend-deploy.md`. `mvnw compile` ok. Frontend: `lib/storage/evidenceUrl.ts`, `types/storage.ts`, `useEvidenceImageSources.ts`, `EvidenceImageModal`, `AuthenticatedEvidenceImages`, `FilePreviewModal`, `compressImage.ts`, 3 service nén ảnh, `EntitlementReviewPanel` và `PassengerVerifyHistory` thêm `signed: true`. Chưa sửa test (bước 4): kho giả `InMemoryEvidenceStorage` trong 2 tệp test và `SupabaseEvidenceStorageTest` cần theo chữ ký mới |
| 2026-11-12 | 3 | ui-review | `npx tsc --noEmit` 0 lỗi. `"ui": "pending"`, chờ `approve ui` |

| 2026-11-12 | 3 | ui-fix | Người dùng chạy `docker compose up -d --build server` và gặp lỗi biên dịch test (4 lỗi: 2 kho giả thiếu `createSignedUrl`, `SupabaseEvidenceStorageTest` dùng constructor cũ). Đã sửa các tệp test sẵn có để biên dịch: `OperatorStatementScenarioTest`, `EntitlementScenarioSupport` (thêm `createSignedUrl`), `SupabaseEvidenceStorageTest` (constructor, kỳ vọng `EVIDENCE_STORAGE_UNAVAILABLE` theo mã, phản hồi stream có `content-length`), `IdentityVerificationUnitTest` (stub `storeAll`). `mvnw test-compile` ok. Chưa chạy test |

| 2026-11-12 | 3 | ui change | Người dùng chưa duyệt giao diện: "ở giao diện xem ảnh cccd phải hiện khung xong kiểu load ảnh chứ không phải là không hiện gì rồi 1 lúc sau ra 2 cái ảnh. Như thế user rất khó nhìn và không biết có ảnh hay không". Sửa: `useEvidenceImageSources` trả khung cho từng ảnh ngay (nhãn, vòng quay, chữ "Đang tải..."), từng ảnh hiện khi tải xong, lỗi hiện trong khung của ảnh đó; thêm `EvidenceImageFrame.tsx`; `EvidenceImageModal`, `AuthenticatedEvidenceImages` dùng khung. Không thêm chuỗi i18n (dùng `common.loading`, `common.imageLoadError`). `tsc --noEmit` 0 lỗi. `"ui": "pending"`, chờ `approve ui` |

| 2026-11-12 | 3 | ui change | Người dùng: "Quá trình upload tài liệu vẫn diễn ra rất là lâu. Không có cách nào tối ưu hơn à". Lần theo đường upload: sau khi POST xong, `StatementEvidenceSection` và `DecisionEvidenceUpload` gọi `onFilesChanged` làm tải lại cả trang (kỳ: `getSettlementRun` mọi dòng + `getSettlementApprovals` + `getRoutes` toàn mạng, kèm vòng quay toàn trang; sao kê: `getOperatorStatement` + `getSettlementRun` mọi dòng). Sửa: `features/clearing/lib/useEvidenceList.ts` (tệp mới ngoài PLAN gốc) cho tệp vừa tải lên hoặc vừa xóa hiện ngay từ phản hồi của server; `StatementDetailScreen.loadData(showSpinner, refreshLines)` làm mới chỉ sao kê; `ApprovalDetailScreen.refreshApprovals` chỉ đọc lại danh sách phê duyệt. Backend: log thời gian gọi Supabase (`store`, `loadAsResource`, `createSignedUrl`, đơn vị ms) để đo. `tsc` 0 lỗi, `mvnw test-compile` ok. `"ui": "pending"` |

| 2026-11-12 | 3 | env-fix | Người dùng đổi sang dự án Supabase vùng Nhật. Log: `Bucket not found` (đã tạo bucket), rồi `new row violates row-level security policy` (khóa là anon, cần service role). Mỗi lần POST lên Supabase mất 15 đến 17 giây dù file 20 KB; DELETE 0,15 đến 0,4 giây |
| 2026-11-12 | 1 | change-direction | Người dùng: "Vẫn lâu. Hãy stash code này trước sau đó chuyển qua hướng lưu bằng cloudinary cho tôi (hình như có thư viện)". Đã `git stash push -u` toàn bộ code (trừ `.vibe/UNI-86/`) với tên `UNI-86: speed up Supabase storage ...` (stash@{0}). Gate về bước 1, `approvedThrough = 0`. Thêm Q15–Q22 vào `SPECS.md` (mã Jira, duyệt SDK và dịch vụ, phạm vi tài liệu, quyền xem CCCD, kiểm tra nguyên nhân mạng, dùng lại stash, dữ liệu cũ, tài khoản). Chờ trả lời, chưa lập kế hoạch, chưa viết mã |

| 2026-11-12 | 1 | approved-2 | Người dùng `approve 1` rồi "Dong y het de xuat" cho Q15–Q22. Mọi ô Answer đã có. `SPECS.md` về `APPROVED` |
| 2026-11-12 | 2 | auto-advance | covered by approve 1. `approvedThrough = 1`. Lập kế hoạch Cloudinary (`STORAGE_PROVIDER`, `CloudinaryEvidenceStorage`) trên nền code lấy lại từ stash |

| 2026-11-12 | 2 | plan-written-2 | `git stash apply` lấy lại code (stash còn nguyên). Xác nhận `cloudinary-http5` 2.6.0 trên Maven Central (28/10/2026, MIT; phụ thuộc httpclient5 5.6.4, httpcore5 5.4.3). `PLAN.md` §9 và `TEST.md` T16–T18, U11–U16 |
| 2026-11-12 | 3 | auto-advance | covered by approve 1. `approvedThrough = 2`. Code lớp Cloudinary |

| 2026-11-12 | 3 | coded-cloudinary | `server/pom.xml` (cloudinary-http5 2.6.0, httpclient5 5.6.4, httpcore5 5.4.3), `CloudinaryProperties`, `CloudinaryConfig`, `CloudinaryEvidenceStorage`, `@ConditionalOnProperty(STORAGE_PROVIDER)` trên `SupabaseEvidenceStorage` (mặc định Supabase), `application.properties`, `.env.example`, `scripts/init-env.mjs`, `docker-compose.yml`, `docs/deploy/backend-deploy.md`, `docs/agent/orchestrator.md` (hàng duyệt Cloudinary và SDK). `mvnw compile` và `test-compile` ok. Frontend không đổi so với bản lấy lại từ stash |
| 2026-11-12 | 3 | ui-review | Giao diện lấy lại từ stash (khung ảnh, danh sách tệp cập nhật ngay) người dùng chưa duyệt. `tsc --noEmit` 0 lỗi. `"ui": "pending"`, chờ `approve ui` |

| 2026-11-12 | 3 | ui change | Người dùng: "giao diện upload không cho chọn nhiều ảnh 1 lúc và nút upload phải chờ upload xong mới được upload tiếp -> chậm. Fix: cho upload nhiều ảnh 1 lúc. Thay quá trình load quay tròn bằng thanh tiến trình upload". Sửa 4 nơi tải tệp (`StatementEvidenceSection`, `DecisionEvidenceUpload`, `DisputeStatementModal`, `RejectRunModal`): `multiple`, tải song song, mỗi tệp một thanh tiến trình thật (XMLHttpRequest, `apiFormRequestWithProgress`), nút không bị khóa. Tệp mới ngoài PLAN gốc: `useEvidenceUploads.ts`, `EvidenceUploadProgress.tsx` (ghi `PLAN.md` §9.5). Thêm khóa i18n `common.uploadSending`, `uploadSaving`, `uploadFailed` (vi, en). `tsc --noEmit` 0 lỗi; eslint 0 lỗi (4 cảnh báo có sẵn ở hai modal). `"ui": "pending"`, chờ `approve ui` |

| 2026-11-12 | 3 | ui change | Người dùng: "Chỉ cho chọn tối đa số file được config thôi. Tại sao lúc chọn vẫn chọn được rất nhiều". Giải thích: thuộc tính `multiple` của trình duyệt không có giới hạn số tệp. Sửa: `evidenceLimits.ts` (một nơi giữ 5 tệp, 5 MB), hook `onRejected(reason, files[])` gọi một lần mỗi lý do, các màn chỉ nhận N tệp đầu và báo một thông báo gộp (số tệp bị bỏ qua, tên tệp quá cỡ), bỏ số 5 viết cứng ở 4 màn. `tsc` 0 lỗi |

| 2026-11-12 | 3 | config change | Người dùng: "default laf cloud". Đổi giá trị mặc định của `STORAGE_PROVIDER` thành `cloudinary` ở `.env.example`, `scripts/init-env.mjs`, `docker-compose.yml` (`${STORAGE_PROVIDER:-cloudinary}`), cập nhật `orchestrator.md`, `SPECS.md` Q21, `PLAN.md` C2. Mã Java không đổi: biến hoàn toàn không có thì vẫn bật lớp Supabase để test không đòi khóa Cloudinary |

| 2026-11-12 | 3 | ui-approved | Người dùng gửi `approve ui`. `"ui": "approved"`. Chạy lint, `check-i18n`, `check-design-tokens`, rồi review tĩnh |

| 2026-11-12 | 3 | static-review | eslint 0 lỗi (8 cảnh báo `set-state-in-effect`, cùng kiểu mã có sẵn), `check-i18n` ok (1596 khóa × 2), `check-design-tokens` 500 (bằng mức cũ; đã thay `text-red-600` bằng `Typography type="danger"`). Review tĩnh theo `unipass-review`: không có công thức tiền, không đổi bảng/cột; quyền xem giữ nguyên ở service; URL ký không bị ghi log; khóa Cloudinary chỉ đọc từ `.env` |
| 2026-11-12 | 4 | auto-advance | covered by approve 1. `approvedThrough = 3`. Viết test: `LocalPhotoStorageServiceTest`, `CloudinaryEvidenceStorageTest`, `CloudinaryConfigTest`, mở rộng `SupabaseEvidenceStorageTest`; `pom.xml` thêm `systemPropertyVariables` cho surefire (`STORAGE_PROVIDER=supabase` và 4 giá trị cấu hình kho tệp) để test không phụ thuộc `.env` |

| 2026-11-12 | 4 | verified | Test đơn vị backend 22/22 và frontend mới 10/10 đạt; kịch bản backend T1–T7 đạt; hồi quy 117/118 (1 ca thẻ cứng hỏng từ trước task); toàn bộ frontend 422/429 (7 ca hỏng thuộc phần không đụng tới); `next build` ok. Điền `TEST.md` bằng tay vì `scripts/test-report.mjs` ghép nhầm mã T trùng giữa các task. Ba trang overview viết xong. `SPECS.md` §6 điền |
| 2026-11-12 | 4 | review-1 | `auto-review` viết `REVIEW.md`: không có Blocker; F1 (bộ nhớ URL ký theo `path`), F5 (Cloudinary không bắt `RuntimeException`), F6 (khóa của ảnh lỗi), F7 (mô tả OpenAPI), F11 (PNG trong suốt) là lỗi mã: UniBot đã sửa. Còn chờ người: H1 (minh chứng quyền ưu tiên có là dữ liệu cá nhân cần qua backend không, CRITICAL), F2 (thư viện HTTP của ba `RestTemplate`), F3 (`ETag` ở ảnh căn cước). F4 (thời hạn đọc thân luồng) ghi nhận là giới hạn. Thêm ca T20 vào `TEST.md`. Test lại sau sửa: backend 22/22, frontend 11/11, `tsc` ok |

| 2026-11-12 | 4 | docs-api | `docs/api/` xuất lại bằng server tạm cổng 8090 (Supabase), kiểm "up to date", đã tắt server: `do.md`, `chia-duyet.md`, `openapi.json` có đủ 4 điểm `download-url` |
| 2026-11-12 | 4 | review-docs | `auto-review-docs` cập nhật 3 trang overview và `SPECS.md` §6 (kết luận đổi thành "chưa đủ bằng chứng để kết luận khớp spec" vì T11–T20 chờ người chạy; H1, F2, F3 ghi chờ người quyết) |
| 2026-11-12 | 4 | review-2-skipped | Người dùng: "bỏ round 2". Đã dừng agent `auto-review-round2`, không có `REVIEW-2.md`, không có điểm vòng 2 |
| 2026-11-12 | 4 | awaiting-4 | Chờ người dùng trả lời H1, F2, F3 và gõ `approve 4` |

| 2026-11-12 | 4 | approved | Người dùng gõ `approve 4` hai lần, không trả lời H1, F2, F3 (đã được báo). Ghi `SPECS.md` Q23–Q25 là "chưa trả lời", mã giữ nguyên, rủi ro ghi ở `DELIVERY.md`. `approvedThrough = 4` |
| 2026-11-12 | 5 | deliver | Viết `DELIVERY.md`, `git add` các tệp của task và cả `.vibe/UNI-86/` (không gồm `.env`, `.cursor/agent-gate.json`). Dừng chờ người dùng commit, rồi `approve 5` |

| 2026-11-12 | 5 | done | Người dùng đã commit `7ef7420` và gõ `approve 5`. Đóng task UNI-86. `.cursor/agent-gate.json` được đặt lại rỗng. Còn mở: Q23 (CRITICAL), Q24, Q25 chưa trả lời; ca kiểm tay T11–T20 chờ người dùng |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Ảnh/tệp đang lưu và đọc thế nào | `server/.../SupabaseEvidenceStorage.java`, `LocalPhotoStorageService.java`, `EvidenceFileStore.java` | Backend là cầu nối: upload đọc hết file vào RAM rồi POST sang Supabase; download tải hết file từ Supabase về RAM rồi trả cho trình duyệt |
| Ảnh hiển thị ra sao ở frontend | `AuthenticatedEvidenceImages.tsx`, `EvidenceImageModal.tsx`, `FilePreviewModal.tsx` | `fetch` rồi `blob` rồi `createObjectURL`, tuần tự từng ảnh, không có cache phía trình duyệt |
| Nén ảnh khi upload | `frontend/src/lib/images/compressImage.ts` | Chỉ form xác minh CCCD (`IdentityVerifySection.tsx`) có nén; các form khác thì không |
| Thiết kế tài liệu nói gì về nơi lưu | `docs/database/03-passenger-identity-entitlement.md` dòng 117, `06-ticket-sales.md` dòng 278, `08-revenue-clearing.md` dòng 454, `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-29 | Tệp thật nằm ngoài CSDL, bảng chỉ giữ khóa lưu trữ và mã băm. Tài liệu không nói về độ trễ, signed URL hay cache |
| Supabase: signed URL, CDN, cache | https://supabase.com/docs/guides/storage/cdn/smart-cdn , https://supabase.com/docs/guides/storage/serving/downloads | Smart CDN cache cả signed URL (mỗi token là một khóa cache riêng); `cacheControl` chỉ điều khiển cache trình duyệt; hết hạn token không xóa bản đã cache ở CDN |
| Supabase: upload trực tiếp, ảnh nhỏ | https://supabase.com/docs/guides/storage/uploads/standard-uploads , https://supabase.com/docs/guides/storage/serving/image-transformations | Upload chuẩn dành cho tệp dưới 6 MB; `createSignedUploadUrl` cho phép trình duyệt upload thẳng; biến đổi ảnh (resize, quality) chỉ có từ gói Pro |
| Supabase Free: giới hạn, tạm dừng, CDN | https://supabase.com/pricing , https://supabase.com/docs/guides/platform/manage-your-usage/egress | Free: 1 GB lưu trữ, egress 5 GB + 5 GB dùng chung, tạm dừng sau 1 tuần không hoạt động, CDN cơ bản (Smart CDN từ gói Pro) |
| Cloudinary: SDK Java | https://central.sonatype.com/artifact/com.cloudinary/cloudinary-http5 , changelog qua PR dependabot | `com.cloudinary:cloudinary-http5`; changelog ghi 2.6.0 (28/10/2026), trang Maven còn hiện 2.4.0, phải kiểm tra lại bản thật |
| Cloudinary: gói Free | https://cloudinary.com/documentation/billing_and_plans | 25 credits/tháng (1 credit = 1 GB lưu trữ, hoặc 1 GB băng thông, hoặc 1.000 biến đổi). PDF và ZIP bị chặn phát mặc định ở gói Free, bật "Allow delivery of PDF and ZIP files" trong Security settings |
| Cloudinary: kiểm soát truy cập | https://cloudinary.com/documentation/control_access_to_media | `upload` công khai; `authenticated` cần URL ký; token có thời hạn từ gói Advanced; `private_download_url` có thời hạn nhưng không cache CDN |
| Kho miễn phí thay thế | https://developers.cloudflare.com/r2/pricing/ | R2 Standard: 10 GB-tháng, 1 triệu thao tác ghi, 10 triệu thao tác đọc mỗi tháng, egress miễn phí. Chưa được duyệt trong `docs/agent/orchestrator.md`, chỉ đề xuất ở Q11 |

## References

- `docs/agent/orchestrator.md`
- `docs/database/03-passenger-identity-entitlement.md`, `06-ticket-sales.md`, `08-revenue-clearing.md`
- `docs/specs/kien/srs-08-bu-tru.md` (UP-CLR-29)
- https://supabase.com/docs/guides/storage/cdn/smart-cdn
- https://supabase.com/docs/guides/storage/serving/downloads
- https://supabase.com/docs/guides/storage/uploads/standard-uploads
- https://supabase.com/docs/guides/storage/serving/image-transformations
