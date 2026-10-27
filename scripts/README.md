# Scripts

Các script hỗ trợ phát triển UniPass. Tất cả chạy **từ thư mục gốc của repo** (`UniPass/`), trừ khi ghi khác.

| Script | Dùng để | Cần |
|---|---|---|
| [`unipass.sh`](#unipasssh) | Chạy lại server, sinh `docs/api`, chạy test bằng một lệnh ngắn | Bash (Ubuntu, WSL, Git Bash), Docker, Node 18+, file `.env` |
| [`export-openapi.mjs`](#export-openapimjs) | Xuất tài liệu API (`docs/api/`) từ server đang chạy | Node 18+, server đang chạy |
| [`init-env.mjs`](#init-envmjs) | Tạo hoặc bổ sung file `.env` cho máy dev | Node 18+ (Docker nếu muốn dò cờ bảo mật) |
| [`sync-claude-rules.mjs`](#sync-claude-rulesmjs) | Sinh `.claude/rules/*.md` từ `.cursor/rules/*.mdc` | Node 18+ |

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
| `unipass` (hoặc `unipass restart`) | Chạy lại server từ đầu, chạy ở foreground. Ctrl+C để dừng |
| `unipass stop` | Tắt server của checkout này |
| `unipass docs` | Dựng server tạm, sinh và kiểm `docs/api`, rồi tự tắt server tạm |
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
2. Với mỗi khóa trong danh sách cấu hình mà `.env` thiếu hoặc để trống:
   - Khóa không bí mật: điền giá trị mặc định (ví dụ `POSTGRES_PORT=5432`, `SERVER_PORT=8080`, `API_BASE_PATH=/api/v1`, các thời hạn đăng nhập và OTP).
   - Khóa bí mật (`POSTGRES_PASSWORD`, `POSTGRES_APP_PASSWORD`): sinh chuỗi ngẫu nhiên.
3. Chạy thử Docker một lần. Nếu máy dùng Docker snap/AppArmor từ chối `no-new-privileges` (lỗi `operation not permitted`), thêm `SERVER_NO_NEW_PRIVILEGES=false`.
4. Thêm các khóa còn thiếu vào `.env.example` (khóa bí mật để trống), để bản clone mới thấy đủ danh sách.

### Output

In ra tên khóa, không in giá trị:
- `Created .env.` hoặc `Updated .env.`
- `Defaults set: ...` và `Random secrets generated: ...`
- `Added to .env.example (secrets empty): ...` nếu có.

### Lưu ý

- **Không ghi đè** giá trị đã có.
- **`SEED_STAFF_PASSWORD` không được sinh tự động**, vì phải đạt luật mật khẩu (UP-IAM-28: 8 đến 64 ký tự, có chữ hoa, chữ thường, số và ký tự đặc biệt). Bạn tự đặt trong `.env`. Giá trị có ký tự đặc biệt nên bọc trong dấu nháy đơn.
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

## Quy trình thường dùng

| Tình huống | Lệnh |
|---|---|
| Mới clone, chưa có `.env` | `node scripts/init-env.mjs`, rồi tự đặt `SEED_STAFF_PASSWORD` |
| Sửa `.env` hoặc code và muốn chạy lại server | `unipass` |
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
