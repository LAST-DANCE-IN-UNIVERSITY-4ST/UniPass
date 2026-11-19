# Scripts

Các script hỗ trợ phát triển UniPass. Tất cả chạy **từ thư mục gốc của repo** (`UniPass/`), trừ khi ghi khác.

| Script | Dùng để | Cần |
|---|---|---|
| [`unipass.sh`](#unipasssh) | `unipass start`: chạy toàn bộ backend bằng Docker, `.env` tự hoàn thiện, seed sẵn. Cũng dùng để chạy lại server trên máy, sinh `docs/api`, chạy test | Bash (Ubuntu, WSL, Git Bash), Docker, Node 18+ |
| [`export-openapi.mjs`](#export-openapimjs) | Xuất tài liệu API (`docs/api/`) từ server đang chạy | Node 18+, server đang chạy |
| [`init-env.mjs`](#init-envmjs) | Tạo hoặc bổ sung file `.env` cho máy dev | Node 18+ (Docker nếu muốn dò cờ bảo mật) |
| [`sync-claude-rules.mjs`](#sync-claude-rulesmjs) | Sinh `.claude/rules/*.md` từ `.cursor/rules/*.mdc` | Node 18+ |
| [`gdocs.mjs`](#gdocsmjs) | Đọc mục lục và thêm nội dung vào một mục của Google Docs báo cáo | Node 18+, tài khoản Google, OAuth client tự tạo |

Quy ước chung:
- Không script nào in giá trị bí mật. `init-env.mjs` chỉ in tên khóa. `unipass.sh` nạp `.env` vào tiến trình của nó và không in giá trị nào.
- Không script nào commit, push hay triển khai.
- Lệnh có tiền tố `node` chạy được trên Ubuntu, macOS và Windows. `unipass.sh` cần Bash, nên trên Windows dùng WSL hoặc Git Bash.

---

## unipass.sh

Lệnh dev ngắn cho terminal của server. Mỗi lần chạy đều **nạp lại `.env` mới nhất**, nên sửa `.env` xong chỉ cần chạy lại.

### Cài một lần

```
ln -sf "$(pwd)/scripts/unipass.sh" ~/.local/bin/unipass
```

Chạy từ thư mục gốc repo. Sau đó gõ `unipass` ở bất kỳ thư mục nào. Cần `~/.local/bin` có trong `PATH` (Ubuntu thường đã có). Gỡ cài: `rm ~/.local/bin/unipass`.

### Các lệnh

| Lệnh | Việc |
|---|---|
| `unipass start` | **Lệnh một-phát cho người mới**: hoàn thiện `.env`, build và chạy toàn bộ backend (`postgres`, `mailpit`, `ai`, `server`) bằng Docker Compose, chờ khỏe, in địa chỉ API/Swagger/Mailpit. Bật sẵn cờ seed nếu `.env` mới tạo |
| `unipass down` | Dừng và xóa container mà `unipass start` tạo ra (giữ nguyên dữ liệu trong volume) |
| `unipass` (hoặc `unipass restart`) | Chạy lại server **trên máy, không qua Docker**, ở foreground. Ctrl+C để dừng |
| `unipass stop` | Tắt server trên máy của checkout này |
| `unipass docs` | Dựng server tạm trên máy, sinh và kiểm `docs/api`, rồi tự tắt server tạm |
| `unipass test [Lớp1,Lớp2]` | Chạy test bằng Maven, in tóm tắt ngắn |
| `unipass help` | In hướng dẫn ngắn |

### Đầu vào

| Nguồn | Tên | Ý nghĩa |
|---|---|---|
| Tệp | `.env` ở thư mục gốc | Toàn bộ cấu hình của server và test. Thiếu thì script dừng và nhắc chạy `node scripts/init-env.mjs` |
| Biến môi trường (tùy chọn) | `UNIPASS_PORT` | Cổng cho `unipass`. Mặc định lấy `SERVER_PORT` trong `.env`, thiếu thì 8080 |
| Biến môi trường (tùy chọn) | `UNIPASS_DOCS_PORT` | Cổng bắt đầu dò cho `unipass docs`. Mặc định 8090 |
| Tham số | `Lớp1,Lớp2` của `unipass test` | Tên lớp test, ngăn cách bằng dấu phẩy. Bỏ trống thì chạy cả bộ |

Ví dụ: `UNIPASS_PORT=8088 unipass`, `unipass test FareCalculatorTest,FareQuoteScenarioTest`.

### Cách xử lý chung (mọi lệnh trừ `stop` và `help`)

1. **Nạp `.env`.** Kiểm tra `SEED_STAFF_PASSWORD` có ít nhất 8 ký tự sau khi nạp. Nếu ngắn hơn, script dừng và nhắc bọc giá trị trong dấu nháy đơn (`SEED_STAFF_PASSWORD='...'`). Nguyên nhân thường gặp là ký tự đặc biệt như `$` bị shell hiểu nhầm.
2. **Bật hạ tầng.** Chạy `docker compose up -d postgres mailpit`, chờ Postgres báo healthy (tối đa khoảng 2 phút). Đặt `POSTGRES_HOST=localhost` và lấy `POSTGRES_PORT` thật từ Docker (ví dụ 5435), nên không phụ thuộc cổng trong `.env`.

### Từng lệnh

**`unipass start`**
- Chạy `node scripts/init-env.mjs` để hoàn thiện `.env` (không ghi đè giá trị đã có).
- Chọn cổng: `UNIPASS_PORT`, nếu không có thì `SERVER_PORT` của `.env`, nếu không có thì 8080. Cổng bị chiếm thì tự chuyển sang cổng trống từ 8088 trở lên.
- Chạy `docker compose up -d --build --wait postgres mailpit ai server`. `--wait` khiến lệnh tự đợi đến khi mỗi service báo khỏe (dựa vào `healthcheck` trong `docker-compose.yml`), không cần tự `curl`.
- In địa chỉ API (kèm `API_BASE_PATH`), Swagger UI, Mailpit.
- Không chạy ở foreground: trả lại terminal ngay sau khi mọi service khỏe. Xem log: `docker compose logs -f server`.

**`unipass down`**: `docker compose down`. Dừng và xóa container, **giữ** volume Postgres. Muốn xóa luôn dữ liệu: `docker compose down -v`.

**`unipass`**
- Tắt mọi tiến trình Java chạy từ `server/target/classes` của checkout này (không đụng server của dự án khác).
- Chọn cổng: `UNIPASS_PORT`, nếu không có thì `SERVER_PORT` của `.env`, nếu không có thì 8080. Cổng bị chiếm bởi chương trình khác thì chuyển sang cổng trống đầu tiên từ 8088 trở lên và báo trên màn hình.
- Chạy `./mvnw spring-boot:run` ở foreground. Maven biên dịch lại code, Flyway tự áp migration mới.
- Output: log của Spring Boot ngay trên terminal, kèm địa chỉ Swagger `http://localhost:<cổng>/swagger-ui.html`.

**`unipass stop`**: chỉ tắt server như trên, không nạp `.env`, không đụng Docker.

**`unipass docs`**
- Chọn cổng trống từ `UNIPASS_DOCS_PORT` (mặc định 8090). **Không tắt** server bạn đang chạy ở cổng khác.
- Dựng server tạm (Maven và Java cùng một nhóm tiến trình), chờ `/actuator/health/readiness` trả 200 (tối đa 300 giây).
- Gọi `node scripts/export-openapi.mjs http://localhost:<cổng>` rồi `... --check`.
- Tự tắt server tạm khi kết thúc, kể cả khi có lỗi.
- Output: tóm tắt trên màn hình và ghi vào `server/target/unipass-docs.result` (`export=ok|fail`, `check=ok|fail`, `git diff --stat -- docs/api`). Log của server tạm ở `server/target/unipass-server.log` (ghi đè mỗi lần).
- Mã thoát 0 chỉ khi cả xuất lẫn kiểm đều đạt.
- Đây là lệnh UniBot tự chạy ở bước 4 của mỗi task có API.

**`unipass test [Lớp1,Lớp2]`**
- Chạy `./mvnw test` (có `-Dtest=...` nếu truyền lớp).
- Log đầy đủ ghi vào `server/target/unipass-test.log`. Trên màn hình chỉ in tối đa 30 dòng: dòng `Tests run:`, `BUILD ...` và các dòng `Caused by:`.
- Mã thoát giống Maven (0 là đạt).
- Test kịch bản tạo database riêng (`unipass_auth_test`, `unipass_fare_test`, `unipass_schema_test`) và xóa sau khi xong, không đụng database chính.

### Tệp script tạo ra

Tất cả nằm trong `server/target/` (đã được git bỏ qua): `unipass-server.log`, `unipass-test.log`, `unipass-docs.result`.

---

## export-openapi.mjs

Xuất tài liệu API từ server đang chạy thành các file đọc được trong `docs/api/`.

### Cách chạy

```
node scripts/export-openapi.mjs [baseUrl]
node scripts/export-openapi.mjs --check [baseUrl]
```

### Tham số

| Tham số | Ý nghĩa |
|---|---|
| `baseUrl` (tùy chọn) | Địa chỉ server, ví dụ `http://localhost:8088`. Mặc định lấy biến môi trường `UNIPASS_API_URL`, nếu không có thì `http://localhost:8080` |
| `--check` | Không ghi gì. Chỉ so sánh với `docs/api/` hiện có và thoát mã 1 nếu cũ |

### Xử lý

1. Gọi `GET <baseUrl>/v3/api-docs` và `GET <baseUrl>/v3/api-docs/swagger-config` (danh sách nhóm API).
2. Với mỗi nhóm có endpoint (bỏ nhóm bắt đầu bằng `0-`), gọi tài liệu của nhóm đó.
3. Dựng file Markdown tiếng Anh: mỗi endpoint có phương thức, đường dẫn, dòng xác thực, tham số, trường request, bảng phản hồi và trường dữ liệu.
4. Không có tùy chọn `--check`: ghi file và xóa file cũ không còn trong kết quả.

### Output

| File | Nội dung |
|---|---|
| `docs/api/openapi.json` | Tài liệu OpenAPI đầy đủ |
| `docs/api/<nhóm>.md` | Một file cho mỗi nhóm, ví dụ `thu.md`, `chia-duyet.md` |
| `docs/api/README.md` | Danh sách các nhóm |

In `wrote N files to docs/api` (khi ghi), hoặc `docs/api is up to date` (khi `--check` đạt). Mã thoát 1 nếu `--check` thấy file cũ hoặc không gọi được server.

### Lưu ý

- Các file trong `docs/api/` là file sinh ra. **Sửa chú thích trong controller và DTO, không sửa tay các file này.**
- Lỗi `Unexpected token '<', "<!doctype"` nghĩa là cổng đó đang do chương trình khác trả HTML (ví dụ frontend của dự án khác ở 8080), không phải server UniPass. Truyền đúng cổng: `node scripts/export-openapi.mjs http://localhost:8088`.
- Server phải chạy **code mới nhất** thì tài liệu mới đúng. Cách dễ nhất là `unipass docs`, lệnh này tự dựng server tạm từ code hiện tại.

---

## init-env.mjs

Tạo hoặc bổ sung file `.env` cho máy dev.

### Cách chạy

```
node scripts/init-env.mjs [thư-mục]
```

`thư-mục` (tùy chọn) là nơi đặt `.env`. Mặc định là thư mục hiện tại (`.`).

### Xử lý

1. Chưa có `.env`: sao chép từ `.env.example`.
2. Với mỗi khóa trong danh sách cấu hình mà `.env` thiếu hoặc để trống — đủ mọi biến `server/src/main/resources/application.properties` cần, không thiếu biến nào:
   - Khóa không bí mật: điền giá trị mặc định (ví dụ `POSTGRES_PORT=5432`, `SERVER_PORT=8080`, `API_BASE_PATH=/api/v1`, các thời hạn đăng nhập và OTP, 5 cờ `SEED_*` = `true`, hạn mức bằng chứng tra soát và số ngày tự xác nhận sao kê theo đúng số đã khóa trong srs-08).
   - Khóa bí mật (`POSTGRES_PASSWORD`, `POSTGRES_APP_PASSWORD`, các khóa ký QR thẻ ảo...): sinh chuỗi ngẫu nhiên.
   - `SEED_STAFF_PASSWORD`: sinh một mật khẩu ngẫu nhiên **đạt luật mật khẩu** (UP-IAM-28: 8-64 ký tự, có chữ hoa, chữ thường, số và ký tự đặc biệt) — không còn phải tự đặt tay.
   - `SUPABASE_URL`/`SUPABASE_KEY`/`SUPABASE_STORAGE_BUCKET`: điền giá trị giữ chỗ để server khởi động được; tải lên bằng chứng tra soát thật sẽ lỗi cho tới khi bạn thay bằng dự án Supabase thật.
3. Chạy thử Docker một lần. Nếu máy dùng Docker snap/AppArmor từ chối `no-new-privileges` (lỗi `operation not permitted`), thêm `SERVER_NO_NEW_PRIVILEGES=false`.
4. Thêm các khóa còn thiếu vào `.env.example` (khóa bí mật để trống), để bản clone mới thấy đủ danh sách.

### Output

In ra tên khóa, không in giá trị:
- `Created .env.` hoặc `Updated .env.`
- `Defaults set: ...` và `Random secrets generated: ...`
- `Added to .env.example (secrets empty): ...` nếu có.

### Lưu ý

- **Không ghi đè** giá trị đã có.
- `SEED_STAFF_PASSWORD` giờ được sinh tự động và đạt luật mật khẩu (UP-IAM-28). Muốn đặt một giá trị dễ nhớ, tự sửa `.env` rồi bọc trong dấu nháy đơn nếu có ký tự đặc biệt — script sẽ không ghi đè giá trị bạn đã đặt.
- Script có thể sửa `.env.example` khi thêm khóa mới. Đừng commit nhầm thay đổi đó chung với task khác nếu bạn không định thêm khóa.
- Không commit `.env`.

---

## sync-claude-rules.mjs

Giữ quy tắc cho Claude Code và Cursor đồng bộ. Nguồn duy nhất của quy tắc là `.cursor/rules/*.mdc`; script sinh bản `.claude/rules/*.md` từ đó.

### Cách chạy

```
node scripts/sync-claude-rules.mjs
node scripts/sync-claude-rules.mjs --check
```

### Xử lý

- Đọc từng file `.cursor/rules/*.mdc` (trừ `unipass-orchestrator.mdc`, vì quy trình đã nằm trong `CLAUDE.md`).
- Đổi phần đầu `globs:` của Cursor thành `paths:` của Claude Code, thêm dòng ghi chú "Generated from ...", rồi ghi ra `.claude/rules/<tên>.md`.
- Không có `--check`: ghi file và xóa file thừa trong `.claude/rules/`.
- `--check`: không ghi gì, chỉ so sánh.

### Output

- Ghi: `wrote N rules to .claude/rules`.
- `--check`: không in gì và thoát mã 0 nếu khớp; in `out of date: <file>` hoặc `unexpected: <file>` và thoát mã 1 nếu lệch.

### Lưu ý

- **Sửa file `.mdc`, rồi chạy script này.** Không sửa tay file trong `.claude/rules/`.
- Skill thì khác: `.claude/skills/` và `.cursor/skills/` phải giống hệt nhau và bạn sửa cả hai; kiểm bằng `diff -rq .claude/skills .cursor/skills`.

---

## gdocs.mjs

Đọc Google Docs báo cáo và thêm nội dung vào **một mục** mà không đụng mục khác. Chạy giống nhau trên Ubuntu, macOS và Windows, không cài thêm gói.

### Các biến trong `.env`

Script tự đọc `.env` ở thư mục gốc repo (không in giá trị ra màn hình). `.env` không được commit; `.env.example` chỉ chứa tên khóa, giá trị để trống.

| Biến | Là gì | Lấy ở đâu | Bí mật? |
|---|---|---|---|
| `GOOGLE_DOCS_REPORT_ID` | Mã định danh của Google Docs báo cáo | Trong link của Doc: `https://docs.google.com/document/d/`**`ĐOẠN_NÀY`**`/edit`. Chỉ lấy đoạn giữa `/d/` và `/edit` | Không, nhưng ai có mã và quyền truy cập thì mở được Doc |
| `GOOGLE_OAUTH_CLIENT_ID` | Tên "ứng dụng" của nhóm trong Google Cloud. Google dùng nó để biết ai đang xin quyền sửa Doc | Bước 4 bên dưới. Có dạng `123...-abc....apps.googleusercontent.com` | Không quá nhạy cảm, nhưng không đưa lên repo |
| `GOOGLE_OAUTH_CLIENT_SECRET` | "Mật khẩu" của ứng dụng đó | Cùng chỗ với Client ID, dạng `GOCSPX-...` | **Có.** Không dán vào chat, issue, commit hay ảnh chụp màn hình |

Token đăng nhập của riêng bạn **không** nằm trong `.env`. Script lưu nó ở `~/.unipass/gdocs-token.json` (Windows: `C:\Users\<tên bạn>\.unipass\gdocs-token.json`), ngoài repo, nên mỗi người một token và không bao giờ vào git.

### Hướng dẫn cài từng bước

Làm một lần cho mỗi máy. Bước 1 đến 4 chỉ cần **một người** làm cho cả nhóm, những người còn lại nhận Client ID và Client Secret từ người đó qua kênh riêng (không qua repo hay nhóm chat công khai) rồi làm từ bước 5. Cũng có thể mỗi người tự làm bước 1 đến 4 cho dự án Google Cloud của mình.

**Chuẩn bị:** Node 18 trở lên (`node -v`), một tài khoản Google (Gmail thường là đủ) **đã được cấp quyền Chỉnh sửa** trên Doc báo cáo.

1. **Tạo dự án Google Cloud.** Vào https://console.cloud.google.com, chọn danh sách dự án ở thanh trên, bấm *New project*, đặt tên (ví dụ `unipass-docs`), bấm *Create*, rồi chọn dự án vừa tạo.
2. **Bật Google Docs API.** Menu *APIs & Services* → *Library*, tìm "Google Docs API", bấm *Enable*.
3. **Cấu hình màn hình đồng ý OAuth.** Menu *APIs & Services* → *OAuth consent screen* (giao diện mới tên *Google Auth platform*). Bấm *Get started*, điền tên ứng dụng và email hỗ trợ, chọn đối tượng **External**, điền email liên hệ rồi hoàn tất. Giữ trạng thái **Testing**. Ở mục *Audience* → *Test users*, bấm *Add users* và thêm email Google của **từng thành viên** sẽ dùng script. Người không có trong danh sách sẽ bị Google chặn.
4. **Tạo OAuth client.** Menu *APIs & Services* → *Credentials* (hoặc *Clients*) → *Create credentials* → *OAuth client ID*, loại ứng dụng **Desktop app**, đặt tên bất kỳ, bấm *Create*. Sao chép **Client ID** và **Client secret** hiển thị. Chọn đúng *Desktop app*: các loại khác sẽ báo lỗi `redirect_uri_mismatch`.
5. **Tạo `.env`.** Ở thư mục gốc repo:
   - Chưa có `.env`: chạy `node scripts/init-env.mjs` (hoặc sao chép `.env.example` thành `.env`).
   - Mở `.env` và thêm ba dòng (không có dấu cách quanh dấu `=`):
     ```
     GOOGLE_DOCS_REPORT_ID=<mã Doc>
     GOOGLE_OAUTH_CLIENT_ID=<client id>
     GOOGLE_OAUTH_CLIENT_SECRET=<client secret>
     ```
6. **Đăng nhập.** Chạy `node scripts/gdocs.mjs login`. Script in ra một đường link dài. Mở link trong trình duyệt, chọn tài khoản Google đã nằm trong danh sách Test users.
   - Google báo *"Google hasn't verified this app"*: bấm *Advanced* rồi *Go to ... (unsafe)*. Đây là ứng dụng của chính nhóm bạn ở chế độ Testing nên bình thường.
   - Tích cho phép xem và quản lý Google Docs, bấm *Continue*. Trang chuyển sang "Signed in. You can close this tab."
   - Terminal in `Signed in. Token saved to ...`.
7. **Thử đọc.** Chạy `node scripts/gdocs.mjs toc`. Kết quả đúng là danh sách heading của Doc, mỗi cấp thụt lề thêm hai dấu cách. Tới đây là cấu hình xong. Lệnh này chỉ đọc, không ghi gì.

Khi thử ghi lần đầu, làm trên **bản sao** của Doc (*File → Make a copy*, đổi `GOOGLE_DOCS_REPORT_ID` tạm thời), chạy `insert-after-heading` không có `--yes` để xem bản chạy thử, rồi mới thêm `--yes`.

### Gỡ lỗi khi cài

| Thông báo hoặc dấu hiệu | Nguyên nhân | Cách xử lý |
|---|---|---|
| `GOOGLE_... is missing` | Thiếu khóa trong `.env`, hoặc chạy sai thư mục, hoặc có dấu cách quanh `=` | Kiểm tra ba dòng ở bước 5. Lưu file `.env` |
| Trang Google báo `access_denied` / "app is being tested" | Email chưa nằm trong *Test users* | Bước 3, thêm email rồi đăng nhập lại |
| `redirect_uri_mismatch` | OAuth client không phải loại *Desktop app* | Tạo lại client đúng loại ở bước 4, cập nhật `.env` |
| `invalid_client` | Client ID hoặc Secret chép sai, thừa dấu cách | Chép lại từ trang Credentials |
| `Docs API 403 ... has not been used in project` | Chưa bật Docs API | Bước 2, đợi vài phút |
| `Docs API 403 ... permission` hoặc `404` | Tài khoản đăng nhập không có quyền Chỉnh sửa trên Doc, hoặc `GOOGLE_DOCS_REPORT_ID` sai | Xin quyền Chỉnh sửa, kiểm tra lại mã Doc |
| `Google sent no refresh token` | Ứng dụng đã được cấp quyền trước đó | Vào https://myaccount.google.com/permissions gỡ ứng dụng, chạy lại `login` |
| `invalid_grant` hoặc `Not signed in` sau vài ngày | Ở chế độ Testing Google thu hồi đăng nhập sau 7 ngày | Chạy lại `node scripts/gdocs.mjs login` |
| Muốn đăng xuất | | Xóa file `~/.unipass/gdocs-token.json` và gỡ ứng dụng ở trang permissions nói trên |

### Các lệnh

| Lệnh | Việc |
|---|---|
| `node scripts/gdocs.mjs toc` | In danh sách heading của Doc |
| `node scripts/gdocs.mjs get-url --heading "<tên>"` | In link đến heading đó |
| `node scripts/gdocs.mjs insert-after-heading --heading "<tên>" --file <file.md>` | **Chạy thử**: in vị trí và số đoạn sẽ thêm, không ghi gì |
| `... insert-after-heading ... --yes` | Ghi thật |
| `... insert-after-heading ... --no-format` | Giữ kiểu chữ có sẵn của Doc, không áp quy cách trường |
| `... insert-after-heading ... --list` | Dành cho mục DANH MỤC BẢNG BIỂU và DANH MỤC HÌNH ẢNH: mỗi dòng không rỗng trong file là một đoạn, không căn giữa, không in nghiêng, không thụt dòng đầu. Thêm vào cuối mục, nên dòng mới nằm sau các dòng đã có |
| `node scripts/gdocs.mjs read-section --heading "<tên>"` | Chỉ đọc: in các đoạn chữ và các dòng bảng của một mục, để biết mục đã có gì |
| `node scripts/gdocs.mjs append-rows --heading "<tên>" --file rows.md` | **Chạy thử**: thêm dòng vào bảng cuối của mục (dùng cho GIẢI THÍCH THUẬT NGỮ). File chỉ chứa dòng bảng `\| a \| b \| c \|`, không tiêu đề. Các dòng trống ở cuối bảng được điền trước, chỉ thêm dòng mới khi hết dòng trống. Không đổi dòng đã có |
| `... append-rows ... --yes` | Ghi thật |
| `node scripts/gdocs.mjs add-column --heading "<tên>" --file col.md` | **Chạy thử**: thêm một cột vào cuối bảng cuối của mục. File gồm một dòng `| nội dung |` cho mỗi hàng, dòng đầu là tiêu đề cột; số dòng phải bằng số hàng của bảng. Độ rộng cột để mặc định, chỉnh tay |
| `node scripts/gdocs.mjs set-cells --heading "<tên>" --file cells.md` | **Chạy thử**: thay chữ của đúng các ô được nêu. Mỗi dòng `| hàng | cột | chữ mới |`, đếm từ 1. Đây là lệnh duy nhất thay chữ; in chữ cũ và chữ mới trước khi ghi |
| `... add-column ...` và `... set-cells ... --yes` | Ghi thật |
| `node scripts/gdocs.mjs fit-table --heading "<tên>" --widths 7,14,29,50` | **Chạy thử**: đặt độ rộng từng cột của bảng cuối trong mục, tính bằng phần trăm vùng chữ (chiều rộng trang trừ hai lề), tổng bằng 100. In tổng độ rộng hiện tại, vùng chữ và độ rộng mới. `add-column` cũng nhận `--widths` (đủ số cột sau khi thêm) để không làm bảng tràn lề |
| `... fit-table ... --yes` | Ghi thật |
| `node scripts/gdocs.mjs format-section --heading "<tên>"` | **Chạy thử**: áp quy cách trường lên văn bản đã có trong mục, không đổi chữ nào |
| `... format-section ... --yes` | Ghi thật |
| `node scripts/gdocs.mjs renumber-captions --out-dir docs/report/danh-muc` | **Chạy thử**: đánh số lại mọi Hình và Bảng trong thân Doc theo số chương của mục chứa nó và thứ tự xuất hiện (CHƯƠNG III thành 3.1, 3.2, ...). In bảng số cũ và số mới, các chỗ nhắc "Hình x.y" trong văn bản sẽ đổi theo, và ghi ba file cục bộ: `danh-muc-bang.txt`, `danh-muc-hinh.txt`, `doi-chieu-so-hieu.md`. Số cũ dùng hai lần thì chỉ báo, không đổi |
| `... renumber-captions ... --yes` | Ghi thật (một lần ghi, kiểm tra Doc không đổi giữa chừng) |
| `node scripts/gdocs.mjs replace-lists --tables docs/report/danh-muc/danh-muc-bang.txt --figures docs/report/danh-muc/danh-muc-hinh.txt` | **Chạy thử**: thay toàn bộ dòng của hai danh mục (Bảng dưới heading "DANH MỤC BẢNG BIỂU", Hình dưới đoạn "DANH MỤC HÌNH ẢNH") bằng hai file dòng chú thích. Chỉ xóa dòng chú thích (loại nào cũng được), gặp thứ khác thì dừng, không ghi gì |
| `... replace-lists ... --yes` | Ghi thật, một lần |
| `node scripts/gdocs.mjs insert-figures --map docs/report/figure-images.json` | **Chạy thử**: liệt kê ảnh sơ đồ sẽ chèn phía trên dòng chú thích `Hình x.y. <tên>`, khớp theo tên nên đổi số không làm lệch. Hình đã có ảnh, tên trùng hai lần hoặc không có trong Doc thì bỏ qua và báo |
| `... insert-figures ... --yes` | Tải ảnh lên Drive tạm thời (chia sẻ bằng link chỉ trong lúc Docs đọc, rồi xóa), chèn ảnh căn giữa, rộng 450 pt (đổi bằng `--width`), mỗi lần ghi 3 ảnh (đổi bằng `--batch`). Gặp lỗi mạng thì chạy lại cùng lệnh, ảnh đã chèn được bỏ qua. `--replace "^Biểu đồ use case"` thay cả ảnh đã có phía trên các chú thích có tên khớp biểu thức |

### Định dạng tự áp

Văn bản chèn bằng `insert-after-heading` được định dạng theo quy cách trình bày của trường (hằng số `FORMAT` đầu file `gdocs.mjs`, đổi số ở đó nếu quy cách đổi):

| Thành phần | Định dạng |
|---|---|
| Đoạn văn, danh sách | Times New Roman 13, dãn dòng 1,5, cách trên và dưới 6 pt |
| Tiêu đề bảng (`Bảng x.y. ...`) | Times New Roman 12, căn giữa, cách trên và dưới 12 pt, nhãn `Bảng x.y` in nghiêng, đi liền bảng bên dưới |
| Tiêu đề hình (`Hình x.y. ...`) | Như tiêu đề bảng, đặt dưới hình |
| Chữ trong ô bảng | Times New Roman 12, cách trên và dưới 4 pt, dòng đầu in đậm |
| Tiêu đề con (`####`...) | Times New Roman 14, in đậm |

Không áp được qua API và cần làm tay: căn bảng ra giữa trang, lề trang, số trang, và font của tiêu đề chương/mục có sẵn. `format-section` chỉ đổi kiểu chữ và giãn cách, không đổi chữ; nó áp lên mọi đoạn thường trong mục (kể cả đoạn người khác viết), và bỏ qua tiêu đề.

### Cách xử lý của `insert-after-heading`

1. Tìm heading đúng tên (không phân biệt hoa thường, bỏ khoảng trắng thừa). Không có hoặc trùng thì dừng và liệt kê heading gần giống.
2. Thêm nội dung ở **cuối mục**, ngay trước heading kế tiếp. Không xóa và không ghi đè gì. Nếu mục đã có nội dung, in cảnh báo.
3. Gửi một yêu cầu duy nhất kèm số phiên bản của Doc. Nếu ai đó sửa Doc giữa chừng, Google từ chối và không có gì bị ghi.

### Markdown được hỗ trợ

Tiêu đề `#` đến `######`, đoạn văn, danh sách `-` và `1.`, **in đậm** `**x**`, mã `` `x` ``, và **bảng** (`| a | b |` kèm dòng `|---|---|`; dòng đầu là tiêu đề cột, được in đậm).

Bảng ghi thành hai bước: chèn bảng rỗng cùng văn bản, rồi đọc lại Doc để lấy vị trí ô thật và điền chữ. Nếu bước hai lỗi thì văn bản và bảng rỗng đã nằm trong Doc, script báo rõ để bạn điền tay hoặc xóa. Số cột mỗi dòng phải bằng dòng tiêu đề, và ô không chứa dấu `|`. Tiêu đề bảng ("Bảng 2.1. ...") viết thành một đoạn văn ngay trên bảng.

**Khối mã (` ``` `, Mermaid) chưa hỗ trợ**: script dừng và báo lỗi. Sơ đồ giữ ở file riêng và chèn hình vào Doc bằng tay.

### Lưu ý

- Script không in token hay mã bí mật.
- Mọi lệnh ghi cần `--yes`. Agent chỉ chạy `--yes` sau khi bạn xác nhận từng lần.
- Chưa thử ghi thật với một Doc có dữ liệu. Lần đầu hãy thử trên một bản sao của Doc.

---

## Quy trình thường dùng

| Tình huống | Lệnh |
|---|---|
| Mới clone, muốn chạy cả backend + dữ liệu demo | `unipass start` |
| Sửa `.env` và muốn áp dụng lại (Docker) | `unipass start` (tự build lại container) |
| Sửa code backend và muốn chạy lại server trên máy, không qua Docker | `unipass` |
| Xong task có đổi API, cần cập nhật tài liệu | `unipass docs` |
| Chạy test của một task | `unipass test TenLop1,TenLop2` |
| Chạy cả bộ test trước khi commit | `unipass test` |
| Sau khi sửa file `.mdc` | `node scripts/sync-claude-rules.mjs` |

## Xử lý sự cố

| Dấu hiệu | Nguyên nhân thường gặp | Cách xử lý |
|---|---|---|
| `SEED_STAFF_PASSWORD has only N characters` | Ký tự đặc biệt bị shell cắt | Bọc giá trị trong `.env` bằng dấu nháy đơn |
| 107 test lỗi `ApplicationContext failure` | Cấu hình `.env` sai, thường là `SEED_STAFF_PASSWORD` | Xem dòng `Caused by:` trong `unipass test`, hoặc `server/target/surefire-reports` |
| `Unexpected token '<', "<!doctype"` khi xuất tài liệu | Cổng 8080 do chương trình khác giữ | Truyền đúng cổng, hoặc dùng `unipass docs` |
| Docker báo `operation not permitted` khi chạy container server | Docker snap chặn `no-new-privileges` | `node scripts/init-env.mjs` hoặc đặt `SERVER_NO_NEW_PRIVILEGES=false` trong `.env` |
| `docker compose up postgres mailpit failed` | Docker chưa chạy | Bật Docker rồi chạy lại |
| `the temporary server stopped before it was ready` | Server tạm lỗi khi khởi động | Đọc `server/target/unipass-server.log` |
