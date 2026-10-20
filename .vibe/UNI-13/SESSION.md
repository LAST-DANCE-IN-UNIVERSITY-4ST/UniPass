# Session

- Jira: UNI-13
- Title: Backend module đăng nhập (srs-01) và migration cập nhật database theo spec đã sửa
- Session: 2026-10-19T18:42:44+07:00
- Status: awaiting-1 (mở lại 20/10/2026: quên mật khẩu 3 bước)
- Updated: 2026-10-19T18:42:44+07:00

## Task

Người giao: Kiên (kienpt), 19/10/2026.

Lời giao: "thực hiện implement backend module docs/specs/kien/module-dang-nhap theo specs. Tôi đã cập nhật specs hãy viết file migration cập nhật thêm database theo specs đã sửa."

Spec gốc: `docs/specs/kien/srs-01-dang-nhap.md` (v0.2, sửa ở commit 659ca46 ngày 17/10/2026), `docs/database/01-iam-rbac.md`.

"Xong" (theo lời giao): có migration Flyway mới bổ sung phần database srs-01 đã thêm, và backend Spring Boot cho đăng nhập theo srs-01. Phạm vi chính xác chờ câu trả lời Q-A1.

Ghi chú về cổng: hook `gate-step.ps1` coi mọi lần ghi có chuỗi đường dẫn mã nguồn là sửa code, nên file trong `.vibe` viết tên thư mục backend không kèm dấu `/`.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-19T18:42+07:00 | 1 | opened | `.cursor/agent-gate.json` đã có `UNI-13`, step 1, nhưng thư mục `.vibe/UNI-13` chưa có. Tạo mới |
| 2026-10-19T18:55+07:00 | 1 | SPECS.md written | 22 câu hỏi mở. Chờ trả lời rồi `approve 1` |
| 2026-10-19 | 1 | answers round 1 | Chép 22 câu trả lời. Q-A2 để trống. 21 đề xuất P1–P21 cho các câu «Đề xuất». Câu trả lời mới làm lệch srs-01 (OTP khi đăng nhập, chỉ mail, một phiên). Mở 7 câu vòng 2 (N1–N7). Vẫn chờ `approve 1` |
| 2026-10-19 | 1 | answer Q-A16.2 | Đăng ký bằng số điện thoại vẫn có; OTP qua SMS chưa phát triển. Sửa B28, P12, P16, §1.8, §2. Thêm N8 |
| 2026-10-19 | 1 | answers round 2 | N1–N8 đã trả lời, P1–P21 được duyệt. N3, N8 đưa `tblPassenger` vào phạm vi; N4 chỉ nhân viên dùng OTP khi đăng nhập. Mở N9–N13 (mã hóa số điện thoại, định danh đăng nhập, `VerificationLevel`, thời điểm tạo hồ sơ, quyền ghi bảng của module hành khách). Vẫn chờ `approve 1` |
| 2026-10-19 | 1 | answer N14 | Không tạo `tblPassenger`, làm như spec ban đầu. N9–N13 không còn áp dụng. Thêm P22 (số điện thoại là định danh, email lưu ở `tblMfaFactor` `EMAIL_OTP`). Mọi ô Answer đã có; chờ xác nhận P22 và `approve 1` |
| 2026-10-19 | 1 | approved | «Approve 1». SPECS `APPROVED`, P22 xác nhận. Cổng: step 2, approvedThrough 1 |
| 2026-10-19 | 2 | plan written | PLAN.md xong. Cổng chặn ghi file kết quả kiểm thử (tên file chứa chữ `test` sau dấu gạch chéo ngược, khớp mẫu đường dẫn mã của hook), nên bản ca kiểm thử đang ở scratchpad `UNI-13-cases.md`. Mở Q-A23 (độ dài số điện thoại). Chờ anh sửa hook hoặc tự chép file, rồi `approve 2` |
| 2026-10-19 | 2 | approved | «approve 2». Q-A23 chưa trả lời; làm theo đề xuất PLAN §9. TEST.md chép từ scratchpad sau khi cổng mở |
| 2026-10-19 | 3 | implemented | `V14`, gói `clearing` (domain, application, api, adapter, config), `vn.unipass.config`, `UuidV7`, pom, properties, `.env.example`, compose. Sửa srs-01 v0.3 và `01-iam-rbac.md` (N6). Ba trang overview + mục lục. `mvnw compile` thành công, không chạy test. Review: `CHƯA CHẠY TEST`. Chờ `approve 3` |
| 2026-10-19 | 3 | approved | «approve 3». Q-A23: «số điện thoại validate theo form số việt nam» |
| 2026-10-19 | 4 | verified | `PhoneNumber` theo đầu số di động VN. Bật Docker Desktop, `docker compose up -d postgres`. Ca kịch bản: lần 1 48/49 (T28 lỗi ở test), sửa test, lần 2 49/49. Unit U1–U22 đạt. Toàn bộ lệnh 97/97. T43 grep sạch. Chạy thử API trên DB tạm `unipass_smoke` (đã xóa): sửa lỗi email chữ hoa ở `LoginIdentifiers`, chạy lại 97/97. Review `KHỚP SPEC`. Chờ `approve 4` |
| 2026-10-19 | 4 | env | Điền `JWT_SECRET`, `OTP_HASH_SECRET` ngẫu nhiên vào `.env` (không in giá trị). Biến mail chờ anh cung cấp. Phát hiện `.env.example` (git theo dõi, chưa commit) chứa đúng hai khóa của `.env`; đã báo anh |
| 2026-10-19 | 1 | scope change | «Gộp vào UNI-13»: thêm Swagger. Quay lại bước 1 cho phần bổ sung (SPECS §4.4, Q-A24..Q-A26). Phần đăng nhập đã qua bước 4 giữ nguyên. Cổng: step 1, chờ trả lời rồi `approve 1` |
| 2026-10-19 | 1 | answers | Q-A24 «ok», Q-A25 «ok», Q-A26 «mô tả bằng tiếng anh». Mọi ô có câu trả lời. Chờ `approve 1` |
| 2026-10-19 | 1 | approved | «approve 1» cho Swagger. Cổng: step 2 |
| 2026-10-19 | 2 | scope change | Anh muốn `.env.example` có giá trị demo chạy ngay. Thêm SPECS §4.5 (B39, B40, Q-A27 về cách gửi OTP khi không có SMTP). springdoc chọn 2.8.17 (bản 2.8.x mới nhất, 11/04/2026, Maven Central) |
| 2026-10-19 | 2 | plan written | PLAN §10 (Swagger, `.env.example` demo, adapter log có điều kiện Q-A27). Ca T44–T50 ở scratchpad `UNI-13-cases-swagger.md`. Chờ Q-A27 và `approve 2` |
| 2026-10-19 | 2 | approved | «approve 2» (Q-A27 chưa trả lời). Chép T44–T50 vào TEST.md |
| 2026-10-19 | 3 | implemented | springdoc 2.8.17, `OpenApiConfig`, chú thích tiếng Anh `AuthController`, `SecurityConfig` mở trang docs, `SWAGGER_ENABLED` (properties, compose, `.env`), `.env.example` giá trị demo với khóa demo mới, orchestrator thêm dòng đã duyệt, overview. Bỏ qua `LogOtpSender` vì Q-A27 trống. `mvnw compile` thành công. Review §6.1 `CHƯA CHẠY TEST`. Chờ `approve 3` |
| 2026-10-19 | 3 | approved | «approve 3» |
| 2026-10-19 | 4 | verified | `SwaggerDocsTest`, `SwaggerDisabledTest` (`@SpringBootTest` trên DB tạm, đã xóa), `DemoEnvExampleTest`: 31/31 đạt lần đầu. Toàn bộ lệnh 128/128. T49 không áp dụng (Q-A27 trống). Review §6.1 `KHỚP SPEC`. Chờ `approve 4` |
| 2026-10-19 | 4 | diagnose | `docker compose` server thoát mã 1: Flyway `password authentication failed for user "unipass"`. Volume `unipass_unipass_pg` (tạo 14/10) nhận mật khẩu của `.env.example`, không nhận `.env`. Đã báo anh ba cách A/B/C |
| 2026-10-19 | 1 | scope change | Anh muốn mail dev giả lập nhận OTP và hỏi vì sao verify đăng ký dùng `phoneNumber`. Thêm SPECS §4.6 (Q-A28, Q-A29). Cổng: step 1 chờ trả lời |
| 2026-10-19 | 1 | answer | Q-A28: dùng mail dev nhận OTP (Mailpit theo đề xuất). Q-A29 chưa trả lời. DB A/B/C chưa chọn |
| 2026-10-19 | 1 | approved | «approve 1» cho §4.6 |
| 2026-10-19 | 2 | plan written | PLAN §11: Mailpit `v1.31.4` (bản mới nhất đã quá 2 tuần), compose + `.env.example`, không đổi Java. Ca T51–T53 ở scratchpad `UNI-13-cases-mailpit.md`. Chờ `approve 2` |
| 2026-10-19 | 2 | approved | «approve 2». Chép T51–T53 vào TEST.md |
| 2026-10-19 | 3 | implemented | Service `mailpit` trong compose, `server` gửi tới `mailpit:1025`; `.env.example` mail trỏ Mailpit; orchestrator, srs-01, overview. `docker compose config` hợp lệ. Review §6.2 `CHƯA CHẠY TEST`. Chờ `approve 3` và lựa chọn A/B/C cho DB |
| 2026-10-20 | 1 | scope change | Anh muốn người dùng chọn OTP qua SMS (smspit) hoặc email (Mailpit). Thay Q-A16, Q-A16.2. Tìm «smspit»: có 5 dự án cùng tên, đều nhỏ, chưa có bản phát hành. Thêm SPECS §4.7 (Q-A30..Q-A33). Phần Mailpit (bước 3) dồn vào đây. Cổng: step 1 chờ trả lời |
| 2026-10-20 | 1 | answer | Q-A32: «Tôi muốn dùng cách 1» — SMS giả lập bằng thư `[SMS]` trong Mailpit, không dùng smspit. Q-A33 viết lại theo cách 1. Còn trống: Q-A30, Q-A31, Q-A33, DB A/B/C |
| 2026-10-20 | 1 | approved | «đồng ý đề xuất Q-A30, Q-A31, Q-A33, DB chọn A», «approve 1». DB: sửa `.env` theo mật khẩu volume, đăng nhập owner qua mạng Docker được |
| 2026-10-20 | 2 | plan written | PLAN §12 (gồm §11). Ca T54–T60 ở scratchpad `UNI-13-cases-channel.md`. Chờ `approve 2` |
| 2026-10-20 | 1 | scope change | «Khi đăng kí tạo luôn passenger…». Thay N14. Thêm SPECS §4.8 (Q-A34..Q-A38). PLAN §12 chờ cùng. Cổng: step 1 |
| 2026-10-20 | 1 | scope change | Anh gửi ảnh luồng đăng ký 6 bước. Thêm SPECS §4.9 (Q-A39..Q-A44), thay P22, N8, Q-A30/31 cho đăng ký, Q-A34, Q-A36. Vẫn cần Q-A35, Q-A37, Q-A38. Cổng: step 1 |
| 2026-10-20 | 1 | approved | Đồng ý Q-A35, Q-A37, Q-A38, Q-A39..43; Q-A44 «vẫn login được và Hành khách có thể cập nhật thông tin sau» (thay Q-A40, Q-A42). «Approve 1» |
| 2026-10-20 | 2 | plan written | PLAN §13 (thay §12, giữ §11). Ca T61–T76, U23–U27 ở scratchpad `UNI-13-cases-register.md`. Chờ `approve 2` |
| 2026-10-20 | 1 | scope change | Hai tin giữa lượt: Q-A39 nhắc lại; «Số điện thoại và email đã dùng thì không cập nhật / đăng kí được nữa» (Q-A45); liên kết phương thức thứ hai sau đăng nhập, chỉ khi đã xác minh và không thuộc tài khoản khác. Thêm SPECS §4.10 (Q-A45..Q-A50). PLAN §13 đã có Q-A45, phải sửa theo Q-A46..Q-A50. Cổng: step 1 |
| 2026-10-20 | 1 | approved | «đồng ý đề xuất Q-A46..Q-A50», «approve 1» (trước đó một «approve 2» bị từ chối vì cổng ở bước 1) |
| 2026-10-20 | 2 | plan written | PLAN §13.5 (liên kết phương thức). Ca T61–T85, U23–U27 ở scratchpad. Chờ `approve 2` |
| 2026-10-20 | 2 | approved | «approve 2». Chép T61–T85, U23–U27 vào TEST.md |
| 2026-10-20 | 3 | implemented | Luồng đăng ký 6 bước, hồ sơ `tblPassenger` (AES-GCM/HMAC số điện thoại), liên kết phương thức, một email một số, đăng nhập/quên mật khẩu bằng phương thức đã liên kết, thư `[SMS]`/`[EMAIL]`. Biến `PII_*` (`.env` ngẫu nhiên, `.env.example` demo, compose). srs-01, `01`, `03`, overview. `mvnw compile` thành công. Review §6.3 `CHƯA CHẠY TEST`. Chờ `approve 3` |
| 2026-10-20 | 3 | approved | «approve 3» |
| 2026-10-20 | 4 | verified | Sửa fixture và lời gọi test theo chữ ký mới; thêm T61–T85, T59, T51, T52, U23–U27. Lệnh đầy đủ: 172/174; hỏng 2 ý T50 vì `.env` máy dùng khóa demo. T53 chạy thật trên Docker: đạt cả luồng. Review §6.3 `KHỚP SPEC`; §6.1 ghi T50. Chờ anh quyết T50 và `approve 4` |
| 2026-10-20 | 4 | approved | «T50 chọn b, approve 4». Bỏ ý T50 «khác `.env`» khỏi B40 và test; chạy lại 172/172 đạt. Overview «Sẵn sàng dán» |
| 2026-10-20 | 5 | delivered | Viết DELIVERY.md. `git add` 187 file của task (mã, test, migration, compose, `.env.example`, tài liệu, overview, DELIVERY.md). Không stage `.env`, `.cursor/agent-gate.json`, SESSION/SPECS/PLAN/TEST. Không commit. Chờ `approve 5` |
| 2026-10-20 | 5 | done | «approve 5». Task đóng |
| 2026-10-20 | 1 | reopened | «Mở lại UNI-13 và cập nhật theo mô tả trên của tôi»: quên mật khẩu 3 bước (gửi OTP → kiểm OTP riêng → đổi mật khẩu). Thay P10 phần «một lần gọi». Thêm SPECS §4.11 (Q-A51..Q-A53). Cổng: step 1 |
| 2026-10-20 | 1 | approved | «đồng ý đề xuất Q-A51..Q-A53», «approve 1» |
| 2026-10-20 | 2 | plan written | PLAN §14. Ca T86–T93, U28 ở scratchpad `UNI-13-cases-reset.md`. Chờ `approve 2` |
| 2026-10-20 | 2 | approved | «approve 2». Chép T86–T93, U28 vào TEST.md |
| 2026-10-20 | 3 | implemented | `ResetTokenService` + `NimbusResetTokenService`, `VerifyPasswordReset`, `ResetPassword.reset(resetToken, newPassword)`, `ResetTokenInvalid` (401 `RESET_TOKEN_INVALID`), `SessionJwtConverter` từ chối claim `purpose`, `POST /auth/password-resets/verify`, DTO mới, `PASSWORD_RESET_TOKEN_TTL_MINUTES` (`.env`, `.env.example`, compose). srs-01 UP-IAM-13, overview chương 2, 3. `mvnw compile` thành công. Review §6.4 `CHƯA CHẠY TEST`. Chờ `approve 3` |
| 2026-10-20 | 3 | approved | «approve 3» |
| 2026-10-20 | 4 | verified | Fixture có `NimbusResetTokenService` (decoder kiểm hạn theo đồng hồ test); viết lại T7–T10, T17, T28, T33, T72, T83; thêm T86–T93, U28; thuộc tính mới trong `TestDatabase` và test controller. Lệnh đầy đủ 187/187 đạt ở lần chạy đầu. Chạy thật trên Docker + Mailpit đạt, mật khẩu `auditor.fmc` đã đặt lại về seed. Review §6.4 `KHỚP SPEC`. Overview «Sẵn sàng dán». Chờ `approve 4` |
| 2026-10-20 | 4 | approved | «approve 4» |
| 2026-10-20 | 5 | delivered | Cập nhật DELIVERY.md (quên mật khẩu 3 bước, biến `PASSWORD_RESET_TOKEN_TTL_MINUTES`, 187/187). `git add` 29 file (mã, test, `.env.example`, compose, srs-01, overview chương 2 và 3, DELIVERY.md). Không stage `.env`, `.cursor/agent-gate.json`, SESSION/SPECS/PLAN/TEST. Không commit. Chờ `approve 5` |
| 2026-10-20 | 5 | done | «approve 5». Lần mở lại (quên mật khẩu 3 bước) đóng |
| 2026-10-20 | 1 | reopened | Anh review thấy 3 lỗi: lộ tài khoản qua 429 ở quên mật khẩu, thiếu unique cho địa chỉ đã xác minh, confirm đồng thời văng 500. «QA53: frontend tự đếm 60 giây», «Mở lại UNI-13 để fix lỗi này». Đã kiểm mã: cả 3 có thật. DB dev: 0 dòng trùng. Nguồn: OWASP Forgot Password Cheat Sheet, PostgreSQL CREATE INDEX (partial unique). Thêm SPECS §4.12 (B45–B48, Q-A54..Q-A59). Cổng: step 1 |
| 2026-10-20 | 1 | approved | Một «approve 1» không kèm câu trả lời bị từ chối; sau đó «Đồng ý các đề xuất và approve 1» (Q-A54..Q-A59) |
| 2026-10-20 | 2 | plan written | PLAN §15. Ca T94–T100, U29 và T29 đổi kết quả (theo Q-A53 sửa) ở scratchpad `UNI-13-cases-review.md`. Chờ `approve 2` |
| 2026-10-20 | 2 | approved | «approve 2». Chép T94–T100, U29 vào TEST.md; sửa kết quả mong đợi T29 theo Q-A53 |
| 2026-10-20 | 3 | implemented | `V15` unique index; `RequestPasswordReset` im lặng khi xin lại trong 60 giây; `UniqueViolations` + đổi lỗi ở `AuthController`, `PassengerContactController`; `ProblemDetailAdvice` 409 `CONCURRENT_UPDATE`; OpenAPI. `01-iam-rbac.md`, srs-01, SPECS §2, overview chương 2 và 3. `mvnw compile` thành công. Review §6.5 `CHƯA CHẠY TEST`. Chờ `approve 3` |
| 2026-10-20 | 3 | approved | «approve 3» |
| 2026-10-20 | 4 | verified | T29 viết lại theo Q-A53; thêm T94–T100, U29 (`UniqueViolationsTest`, `OptimisticLockTest`); `SchemaMigrationTest` mong 15. Lệnh đầy đủ (thêm `vn.unipass.OptimisticLockTest`) 202/202 đạt ở lần chạy đầu. Docker: Flyway 15, index có, xin lại 3 lần đều 202 và 1 thư. Review §6.5 `KHỚP SPEC`. Overview «Sẵn sàng dán». Chờ `approve 4` |
| 2026-10-20 | 4 | approved | «approve 4» |
| 2026-10-20 | 5 | delivered | Lần trước đã commit ở `4b3ef36`. Cập nhật DELIVERY.md (3 lỗi review, lệnh test thêm `OptimisticLockTest`, 202/202, báo Tuấn Anh Q-A57). `git add` 19 file (mã, `V15`, test, `01-iam-rbac.md`, srs-01, overview chương 2 và 3, DELIVERY.md). Không stage `.env`, `.cursor/agent-gate.json`, SESSION/SPECS/PLAN/TEST. Không commit. Chờ `approve 5` |
| 2026-10-20 | 5 | done | «approve 5». Lần mở lại sửa 3 lỗi review đóng |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Yêu cầu đăng nhập | `docs/specs/kien/srs-01-dang-nhap.md`, `docs/specs/kien/00-module-chia.md` | UP-IAM-01..18 |
| Bảng IAM | `docs/database/01-iam-rbac.md` §3, §4, §5, §6, §7 | `tblMfaFactor` có cột OTP mới, chưa có migration |
| P0 | `docs/database/00-danh-gia-va-pham-vi.md` §3 | `tblMfaFactor` vào P0 ngày 17/10/2026 |
| Migration hiện có | `V01`..`V13` trong `db/migration` của module Spring Boot | Đã có `tblUserAccount`, `tblRole`, `tblPermission`, `tblRolePermission`, `tblStaff`, `tblUserRole`, `tblOrganization`, `tblAfcDevice`, `tblPassenger.UserAccountId`. Chưa có `tblMfaFactor`, chưa có dòng seed nào |
| Token thiết bị | `docs/database/02-organization-network.md` §4.12 | `tblDeviceCredential` chỉ có `CertThumbprint`, không có cột băm secret. Q35 chưa trả lời |
| Giao diện `AuthZ` | `docs/specs/architecture/03-giao-dien-module.md` §2 | "Người đang đăng nhập, có quyền không, phạm vi tổ chức" |
| UUIDv7 trong Hibernate 6.6 (Spring Boot 3.4.13) | https://docs.hibernate.org/orm/6.6/javadocs/org/hibernate/annotations/UuidGenerator.Style.html và bản 7.0 cùng trang | 6.6 chỉ có `AUTO`, `RANDOM`, `TIME`. `VERSION_7` có từ Hibernate 7.0. JDK 21 không sinh UUIDv7 → Q-A15 |
| JWT khóa đối xứng | https://docs.spring.io/spring-security/reference/servlet/oauth2/ , mục Resource Server JWT, "Trusting a Single Symmetric Key" | `NimbusJwtDecoder.withSecretKey(key)`. Mặc định decoder chỉ tin `RS256`, dùng HMAC phải đặt thuật toán → Q-A14 |
| Tên 5 tổ chức (Q-A4) | Trang Sở Xây dựng Hà Nội (liên thông vé điện tử); Báo Đấu thầu (Transerco); VOV, Wikipedia (Hanoi Metro) | Có tên Trung tâm, Sở Xây dựng, Transerco. Tên pháp lý tiếng Việt của công ty metro chưa có văn bản gốc |
| Độ dài khóa HS256 | https://connect2id.com/products/nimbus-jose-jwt/examples/jwt-with-hmac | HS256 cần secret ≥ 256 bit |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| `spring-boot-starter-security`, `spring-boot-starter-oauth2-resource-server` | library | https://docs.spring.io/spring-security/reference/servlet/oauth2/ | Không cần (đã duyệt 17/10/2026 trong orchestrator) | approved |
| `spring-boot-starter-mail` | library | https://docs.spring.io/spring-boot/reference/io/email.html | Không cần (đã duyệt 17/10/2026) | approved |
| Thư viện sinh UUIDv7 | library | — | Có, Q-A15 | Chờ trả lời. Chưa thêm |
