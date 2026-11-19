# unipass-graduation-report

Skill duy nhất để viết quyển đồ án UniPass: từ repo đến Google Doc, kèm sơ đồ UML. Thay thế ba skill cũ `unipass-gen-docs`, `unipass-overview-docs`, `unipass-uc-vpp` (đã xóa). Phần chỉ dẫn cho AI (`SKILL.md`, `references/`) viết bằng tiếng Anh; file này dành cho người trong nhóm.

## Skill làm gì

1. Đọc nguồn (SRS, `docs/database`, code, test) và ghi mỗi nhận định vào sổ bằng chứng: nguồn nào, ở đâu, commit nào, là **Required** (yêu cầu), **Implemented** (code đã làm) hay **Verified** (test đã chạy).
2. Hai nguồn nói khác nhau thì ghi **CONFLICT** và dừng hỏi bạn, không tự chọn.
3. Viết bản nháp tiếng Việt vào `docs/report/doc-sections/`, mỗi quy tắc có trích dẫn `[n]`.
4. Sơ đồ: AI viết **Mermaid**, script kiểm với Flyway, `openapi.json`, code Java, mã SRS rồi vẽ bằng Visual Paradigm CE.
5. Chạy thử, đưa bạn đọc, và chỉ ghi vào Google Doc khi bạn xác nhận đúng thao tác đó. Ghi xong đọc lại để kiểm tra.
6. Cuối mỗi task code, viết trang `docs/overview/` và kiểm tra độ dễ đọc.

Không bao giờ: bịa số liệu, tự đổi tên heading, xóa nội dung trong Doc, tự chèn ảnh, commit.

## Chạy nhanh trên Windows (máy có Visual Paradigm CE)

Máy Linux của công ty không được tải thêm phần mềm, nên **Linux chỉ sinh và kiểm Mermaid** (lệnh `--check-only`). Việc vẽ ra `.vpp` và ảnh PNG làm trên máy Windows ở nhà. Làm đúng ba bước:

1. Cài một lần: Node.js 20 trở lên (https://nodejs.org) và Visual Paradigm Community Edition 17.2 trở lên, tải từ trang chính thức của hãng. Chỉ cần cài ở đường dẫn mặc định `C:\Program Files\Visual Paradigm CE ...`.
2. Lấy code mới nhất: `git pull` (nhánh `feat/UNI-96` hoặc nhánh đã gộp).
3. Mở PowerShell ở thư mục gốc repo và chạy **một lệnh** cho mỗi module:

```powershell
node .claude/skills/unipass-graduation-report/scripts/mermaid-to-vpp.mjs docs/specs/tuan-anh/uc/mermaid --project uc-thu-01
```

Kết quả nằm cạnh thư mục `mermaid`:

| File | Là gì |
|---|---|
| `docs/specs/tuan-anh/uc/uc-thu-01.vpp` | Project Visual Paradigm, mở được để chỉnh |
| `docs/specs/tuan-anh/uc/img/*.png` | Ảnh các sơ đồ, nền trắng. Đây là ảnh chèn vào Doc |
| `docs/specs/tuan-anh/uc/uc-thu-01.describe.md` | Đoạn chữ mô tả sơ đồ, dùng viết đoạn dưới hình |
| `docs/specs/tuan-anh/uc/uc-thu-01.uc.json` | File trung gian, sinh lại mỗi lần, không sửa tay |

Script tự làm theo thứ tự: chuyển Mermaid, kiểm chuẩn UML, kiểm với code và tài liệu, vẽ bằng Visual Paradigm, kiểm ảnh. Dừng ở lỗi đầu tiên và nói rõ file và dòng cần sửa. Nếu không tìm thấy Visual Paradigm, thêm `--vp-home "C:\Program Files\Visual Paradigm CE 17.2"`.

Sau khi có ảnh: mở từng PNG để xem, rồi chèn ảnh vào Doc ở dòng `Hình x.y.` tương ứng (chèn tay). Hai sơ đồ đang chờ vẽ: `uc-thu-01-tinh-gia-ve-luot` (Hình 2.3). Use case đăng nhập của Kiên đã có ảnh sẵn.

## Chạy một lần cho một mục (đủ mọi yêu cầu)

Làm theo đúng thứ tự, không bỏ bước. Mỗi mục báo cáo một lượt.

| # | Việc | Lệnh hoặc nơi |
|---|---|---|
| 1 | Lấy code mới nhất, chọn mục, xem số nhãn còn trống trong Doc | `git fetch` rồi `node scripts/gdocs.mjs captions` |
| 2 | Xem ai viết code nào, code đổi gì từ lần trước | `scripts/code-trace.mjs <file> --since <commit>` |
| 3 | Lập sổ bằng chứng (nguồn, vị trí, commit) và tìm mâu thuẫn | `docs/report/evidence/<mục>.md` |
| 4 | Viết sơ đồ Mermaid: tổng quan trước, chi tiết sau | `docs/specs/<chủ>/uc/mermaid/*.mmd`, công thức ở `references/mermaid-conventions.md` |
| 5 | Kiểm chuẩn UML và đối chiếu với code | `scripts/mermaid-to-vpp.mjs <thư mục> --project <tên> --check-only` (Linux) hoặc bản đầy đủ (Windows) |
| 6 | Viết bản nháp: dòng đậm `**● Use case: <tên>**`, hình, bảng kịch bản dưới hình, người làm trước và xen kẽ với hệ thống | `docs/report/doc-sections/<mục>.md` |
| 7 | Rà bản nháp: không mã code, không tên người, `[n]` đều có trong danh sách tham khảo | `scripts/audit-sections.mjs --since-ledger` |
| 8 | Chạy thử (dry run), đưa người dùng đọc | `node scripts/gdocs.mjs insert-after-heading --heading "..." --file ...` |
| 9 | Ghi sau khi người dùng xác nhận, rồi đọc lại | thêm `--yes`, rồi `read-section` |
| 10 | Gắn link cho mọi `[n]`, sửa số nhãn nếu trùng, thêm dòng đậm vào khối đã có | `link-citations --yes`, `rename-caption`, `mark-use-case` |
| 11 | Cập nhật sổ đăng ký nhãn và sổ bằng chứng | `docs/report/doc-sections/danh-muc-bang-hinh.md` |
| 12 | Khi quy tắc, code hoặc nguồn đổi: chạy lại "update pass" cho mọi mục đã gen | `scripts/audit-sections.mjs --since-ledger`, sinh lại mục bị liệt kê |

Điều kiện hoàn thành: bước 7 báo sạch, `captions` không báo trùng nhãn của mục, mọi `[n]` đã có link, đã đọc lại Doc. Ảnh sơ đồ và ảnh màn hình do bạn chèn tay. Danh sách tham khảo chỉ gồm văn bản nhà nước và nguồn web, bài báo công khai đã dùng. Tên người phụ trách chỉ điền vào Doc ở cuối.

## Tạo ảnh sơ đồ trên Windows (từng bước)

**Ảnh nằm ở đâu.** Mỗi thư mục Mermaid có một thư mục `img` cùng cấp sau khi render:

| Loại | File nguồn (sửa ở đây) | File sinh ra |
|---|---|---|
| Use case của Thu | `docs/specs/tuan-anh/uc/mermaid/*.mmd` | `docs/specs/tuan-anh/uc/img/*.png`, project `docs/specs/tuan-anh/uc/uc-thu.vpp` |
| Tuần tự của Thu và Đo | `docs/specs/tuan-anh/seq/mermaid/*.mmd` | `docs/specs/tuan-anh/seq/img/*.png`, project `docs/specs/tuan-anh/seq/seq-thu.vpp` |
| Use case đăng nhập (Kiên) | `docs/specs/kien/uc/uc-dang-nhap.uc.json` | `docs/specs/kien/uc/img/*.png` |

Trên máy Linux các thư mục `img` của Thu **chưa có**, vì chưa render được. Chỉ máy có Visual Paradigm mới tạo ra ảnh.

**Làm trên Windows.**

1. Cài một lần: Node.js 20 trở lên (https://nodejs.org) và Visual Paradigm Community Edition 17.2 trở lên từ trang chính thức của hãng, cài ở thư mục mặc định. Mở PowerShell và gõ `node -v` để kiểm tra.
2. Lấy code: `git pull` trong thư mục repo (nhánh có các file `.mmd` mới nhất).
3. Mở PowerShell **ở thư mục gốc repo** và chạy một lệnh:

```powershell
powershell -ExecutionPolicy Bypass -File .\.claude\skills\unipass-graduation-report\scripts\render-windows.ps1
```

Nếu script báo không thấy Visual Paradigm, thêm đường dẫn cài đặt: `-VpHome "C:\Program Files\Visual Paradigm CE 17.2"`.

4. Đợi từng sơ đồ chạy. Với mỗi sơ đồ script chuyển Mermaid, kiểm chuẩn UML, đối chiếu với code, rồi vẽ. Cuối cùng nó in danh sách file PNG vừa tạo. Một sơ đồ lỗi thì script dừng ở đó và in dòng `ERROR` có tên file và số dòng cần sửa.
5. Mở từng PNG và xem: chữ không bị cắt, mũi tên đúng chiều, nền trắng.
6. Chèn ảnh vào Google Doc bằng tay: đặt con trỏ ở dòng trống **ngay trên** dòng chú thích, chọn *Chèn → Hình ảnh → Tải lên từ máy tính*, căn giữa. Mỗi ảnh vào đúng dòng "Hình x.y." theo bảng dưới.

| File ảnh | Chèn trên dòng chú thích |
|---|---|
| `uc-thu-00-tong-quan.png` | Hình 2.1 |
| `uc-thu-01-tinh-gia-ve-luot.png` | Hình 2.9 |
| `uc-thu-03-vi-va-nap-tien.png` | Hình 2.10 |
| `uc-thu-02-the-va-ma-qr.png` | Hình 2.11 |
| `uc-thu-04-ve-thoi-gian.png` | Hình 2.12 |
| `seq-thu-01-nap-vi-tao-yeu-cau.png` | Hình 2.13 |
| `seq-thu-02-nap-vi-xac-nhan.png` | Hình 2.14 |
| `seq-thu-03-nap-vi-xem-ket-qua.png` | Hình 2.15 |
| `uc-thu-06-tra-cuoc-chuyen-di.png` | Hình 2.16 |
| `uc-thu-07-phan-bo-doanh-thu.png` | Hình 2.17 |
| `uc-do-00-tong-quan.png` | tổng quan phân hệ Đo của Tuấn Anh (chưa có số hình, Hình 2.21 của Doc là bản của Bảo) |
| `uc-do-01-mang-luoi-lich-chay.png` | Hình 2.30 |
| `uc-do-02-quet-the-chuyen-di.png` | Hình 2.31 |
| `uc-do-03-ca-xe.png` | Hình 2.32 |
| `uc-do-04-lich-su-chuyen-di.png` | Hình 2.33 |
| `seq-do-01-quet-the-len-xe.png` | Hình 2.18 |
| `seq-do-02-quet-the-xuong-xe.png` | Hình 2.19 |
| `seq-do-03-goi-y-hanh-trinh.png` | Hình 2.20 |
| `seq-thu-04-kich-hoat-the-ao.png` | Hình 2.38 |
| `seq-thu-05-mua-ve-tao-don.png` | Hình 2.39 |
| `seq-thu-06-mua-ve-thanh-toan.png` | Hình 2.40 |
| `seq-thu-07-huy-ve.png` | Hình 2.41 |
| `seq-thu-08-phan-bo-doanh-thu.png` | Hình 2.42 |
| `seq-do-04-mo-ca-xe.png` | Hình 2.43 |

**Khi gặp lỗi**

| Dấu hiệu | Cách xử lý |
|---|---|
| `Node.js was not found` | Cài Node.js rồi mở PowerShell mới |
| `Visual Paradigm not found` | Thêm `-VpHome` với thư mục cài đặt (thư mục có `scripts\ImportXML.bat`) |
| `ERROR ...mmd:12: cannot read ...` | Sửa dòng đó trong file `.mmd` theo `references/mermaid-conventions.md`, chạy lại |
| `Lint` báo `error` | Sửa theo thông báo (quan hệ sai chiều, tác nhân không có use case...) |
| `source error` | Sơ đồ ghi tên hàm, đường dẫn API hoặc cột bảng không có trong code: sửa sơ đồ cho khớp code |
| Chạy treo hoặc báo bản quyền | Mở Visual Paradigm CE một lần, đăng nhập hoặc kích hoạt bản Community, rồi chạy lại |
| Ảnh có chữ "evaluation copy" chéo ảnh | Đang dùng bản dùng thử, không dùng ảnh này. Dùng bản Community Edition |
| Đường dẫn repo có dấu tiếng Việt hoặc quá dài | Đặt repo ở thư mục ngắn không dấu, ví dụ `C:\UniPass` |

Sau khi sửa `.mmd`, chạy lại cùng một lệnh. Ảnh cũ bị ghi đè, nên chèn lại ảnh mới vào Doc.

## Chụp ảnh màn hình cho mục 4.5 (tạo dữ liệu, chụp từng phần, đặt tên khớp Doc)

Ba bước, chạy từ thư mục gốc repo với stack local đang chạy (web :3000, server, Mailpit):

1. `node .claude/skills/unipass-graduation-report/scripts/seed-report-data.mjs`: tạo 12 hành khách demo (kh.01 đến kh.12) qua API thật, ví, vé, chuyến metro và bus, một kỳ bù trừ. Mật khẩu dùng chung là mật khẩu nhân viên seed trong `.env`, không in ra.
2. `cd frontend && PLAYWRIGHT_BASE_URL=http://localhost:3000 npx playwright test e2e/ui-screens.spec.ts --reporter=line`: chụp các màn trong `docs/report/screens/screens.json` vào `_raw/`. Màn dài được chụp từng phần (tối đa 3 ảnh, mỗi ảnh một khung nhìn), không chụp một ảnh dài. `SHOT_ONLY=<id>` chụp lại một màn.
3. `node .claude/skills/unipass-graduation-report/scripts/finalize-screens.mjs`: đánh số hình liên tục, copy ảnh sang `docs/report/screens/final/hinh-4-<k>-<id>[-phan-<p>].png` và ghi văn bản Doc (`docs/report/doc-sections/4-5-1-*.md`, `4-5-2-*.md`, `4-5-man-hinh-chinh.md`). Tên file ảnh trùng đúng tên trong dòng "[Chèn ảnh ... tại đây]". Ba màn ZaloPay chỉ có ghi chú, bạn tự thêm ảnh với tên đã ghi.

## Sơ đồ cơ sở dữ liệu và sơ đồ lớp (mục 3.3.1 và 3.3.2): xuất ERD ra Visual Paradigm

Cơ sở dữ liệu có 61 bảng nghiệp vụ, chia thành 9 nhóm trong `references/db-groups.json`. Ảnh xuất từ công cụ cơ sở dữ liệu (`unipass - unipass - public.png`) quá lớn để đọc, nên các sơ đồ trong báo cáo được **sinh thẳng từ các tệp Flyway** (cùng nguồn với cơ sở dữ liệu thật), không gõ tay cột nào.

Cách làm, trên Windows có Visual Paradigm CE:

1. Chạy `powershell -ExecutionPolicy Bypass -File .\.claude\skills\unipass-graduation-report\scripts\render-windows.ps1`. Script tự chạy `db-diagrams.mjs` (sinh lại các tệp Mermaid từ Flyway) rồi vẽ.
2. Kết quả nằm ở `docs/specs/db/`: `db.vpp` (một dự án Visual Paradigm, có 9 ERD và 9 sơ đồ lớp) và `docs/specs/db/img/*.png` (ảnh nền trắng).
3. Mở `db.vpp` trong Visual Paradigm CE. Trong Diagram Navigator chọn từng ERD để xem, kéo lại vị trí hộp nếu muốn.
4. Xuất ảnh từ chính Visual Paradigm: mở sơ đồ, vào Diagram > Export As Image (hoặc chuột phải vào nền sơ đồ > Export As Image), chọn PNG, bật nền trắng. Hoặc dùng luôn ảnh script đã vẽ.
5. Xuất cả dự án: File > Export > Project Report (HTML hoặc PDF) nếu cần bản tài liệu.

Điều cần biết:
- Bản Community của Visual Paradigm **không** có chức năng đọc ngược (reverse engineer) từ cơ sở dữ liệu. Vì vậy đường chuẩn nhất là đường Flyway → Mermaid → `db.vpp` ở trên. Tên bảng, kiểu cột, khóa chính, khóa ngoại, cột duy nhất và cột được trống đều được `verify-diagrams.mjs` so với Flyway, sai là lỗi.
- Khi đổi cơ sở dữ liệu: thêm tệp Flyway rồi chạy lại bước 1. Muốn thêm hoặc chuyển bảng giữa các nhóm thì sửa `references/db-groups.json`, và mô tả một câu của bảng mới trong `references/db-table-purposes.json`.
- Năm cột kiểm soát (CreatedAt, CreatedBy, UpdatedAt, UpdatedBy, RowVersion) có ở mọi bảng. Sơ đồ ER vẽ đủ, sơ đồ lớp bỏ vì đã nằm ở lớp cha chung. CreatedBy và UpdatedBy không vẽ thành đường nối. Mọi bảng đều có một khóa chính.
- Bảng ánh xạ ảnh với số hình: `cls-01…cls-09` là Hình 2.52 đến 2.60 (mục 3.3.1), `erd-01…erd-09` là Hình 2.61 đến 2.69 (mục 3.3.2), theo đúng thứ tự nhóm 01 đến 09.

Bảng 3.3.2 gồm hai bảng cho mỗi nhóm: bảng các bảng (việc của bảng, khóa chính, khóa duy nhất, số cột) và bảng quan hệ (bảng cha, bảng con, khóa ngoại, bội số). Cả hai cũng do `db-diagrams.mjs` sinh ra (`tables-*.md` và `db-*.md`), chỉ phần mô tả một câu cho mỗi bảng là viết tay.

## Cách gọi

Gõ `/unipass-graduation-report` rồi nói rõ một mục và một người phụ trách. Mỗi lượt chỉ một mục.

```text
/unipass-graduation-report viết mục 2.2.4 Mô hình use case của phân hệ Thu
/unipass-graduation-report vẽ sơ đồ tuần tự tap-in cho mục 2.3 (Mermaid -> Visual Paradigm)
/unipass-graduation-report kiểm tra mục 1.3.2 xem nhận định nào chưa có nguồn
/unipass-graduation-report viết trang overview cho UNI-91
/unipass-graduation-report thiết kế chatbot agent (đã thiết kế, chưa xây dựng) cho mục AI
```

Cũng gọi được bằng lời thường ("viết mục báo cáo…", "vẽ sơ đồ…"). Nếu mục có hình, AI hỏi trước: hình nào, đặt ở đâu, có vẽ không.

## Quy trình một mục

| Bước | Việc | Bạn làm gì |
|---|---|---|
| 1-2 | Lấy commit, đọc mục lục thật của Doc | Chọn mục |
| 3-4 | Đọc nguồn, lập sổ bằng chứng, tìm mâu thuẫn | Trả lời câu hỏi, quyết định CONFLICT |
| 5 | Viết bản nháp | Đọc |
| 6 | Sơ đồ Mermaid, kiểm, vẽ | Xem từng ảnh PNG |
| 7 | Bốn cổng: nguồn, bằng chứng, nội dung, xuất bản | Đọc báo cáo cổng |
| 8 | Kế hoạch ghi có hash, `--yes`, đọc lại | Xác nhận đúng từng thao tác ghi |
| 9 | Trang overview (cuối task code) | |

## Sơ đồ: từ Mermaid đến Visual Paradigm

Mermaid đặt trong `docs/specs/<owner>/uc/mermaid/*.mmd`, mỗi file một sơ đồ, đầu file có `%% id:` và `%% name:`.

```bash
# toàn bộ chuỗi: chuyển, kiểm với repo, sinh text mô tả, vẽ, kiểm ảnh
node .claude/skills/unipass-graduation-report/scripts/mermaid-to-vpp.mjs docs/specs/<owner>/uc/mermaid --project <ten>

# Linux hoặc máy không có Visual Paradigm: chỉ kiểm nguồn và sinh text, không vẽ
node .claude/skills/unipass-graduation-report/scripts/mermaid-to-vpp.mjs docs/specs/<owner>/uc/mermaid --project <ten> --check-only

# ERD sinh từ migration, không gõ tay cột
node .claude/skills/unipass-graduation-report/scripts/mermaid-to-spec.mjs --scaffold-erd tblStop,tblRoute > docs/specs/<owner>/uc/mermaid/erd-01-x.mmd
```

| Loại | Mermaid | Kiểm với |
|---|---|---|
| Sequence | `sequenceDiagram` | endpoint trong `openapi.json`, method trong Java |
| Class | `classDiagram` | file Java (khi gắn `%% entity:`) |
| ERD | `erDiagram` | Flyway migration |
| Use case | `flowchart` theo quy ước | mã SRS trong `docs/specs/` |

Quy ước viết từng loại: `references/mermaid-conventions.md`. Activity, state, kiến trúc, luồng xử lý chưa có script vẽ và kiểm; skill ghi rõ "chưa kiểm bằng script".

Lưu ý:
- Visual Paradigm CE: chỉ dùng trên Windows. Code cho Linux/macOS có trong `lib/vp.mjs` nhưng **chưa thử và không dùng**, vì máy Linux không được tải phần mềm. Không tìm thấy VP thì sơ đồ ở trạng thái **chưa render**, không đưa vào Doc.
- Sửa file `.mmd`, không sửa `.uc.json` hay `.vpp` (sinh lại mỗi lần chạy).
- Ảnh PNG bạn chèn vào Doc bằng tay.

## Chuẩn bị một lần

- Google Docs: xem `scripts/README.md` (mục `gdocs.mjs`). Doc ID nằm trong `.env` (`GOOGLE_DOCS_REPORT_ID`), skill không đọc file này.
- Visual Paradigm CE 17.2 hoặc mới hơn trên Windows, tải từ trang chính thức của hãng.

## Cấu trúc

```text
unipass-graduation-report/
  SKILL.md                   điều phối: quy tắc, 9 bước, 4 cổng
  README.md                  file này
  references/
    evidence-policy.md       nguồn nào chứng minh điều gì, sổ bằng chứng, CONFLICT
    content-guide.md         mỗi heading phải nói gì
    writing-rules.md         dàn ý Doc, quy tắc viết, trích dẫn, định dạng trường
    gdocs-tool.md            lệnh gdocs.mjs, danh mục bảng/hình, thuật ngữ
    gdocs-policy.md          kế hoạch ghi, hash, chống ghi trùng, đọc lại
    mermaid-conventions.md   cách viết Mermaid để chuyển được
    diagram-catalog.md       các hình của đồ án mẫu và nguồn/kiểm tra tương ứng
    vpp-recipe.md, thesis-diagram-template.md   công thức Visual Paradigm, bố cục
    overview-pages.md        trang docs/overview
  templates/overview-page.md
  scripts/
    mermaid-to-vpp.mjs       một lệnh từ Mermaid đến .vpp + PNG
    render-windows.ps1       chạy mọi thư mục Mermaid của Thu trên Windows bằng một lệnh
    mermaid-to-spec.mjs      Mermaid -> spec JSON (và --scaffold-erd)
    verify-diagrams.mjs, uc-to-vpp.mjs, lib/   kiểm với repo và vẽ
    check-readability.mjs    kiểm trang overview
    audit-sections.mjs       update pass: rà mọi bản nháp theo quy tắc hiện tại
    code-trace.mjs           ai viết code, commit cuối, code đổi gì
    capture-screens.mjs      (cũ) chụp thủ công nhiều vai trò; thay bằng seed-report-data + ui-screens.spec + finalize-screens
    fetch-reference.mjs      lấy trang tham khảo và ghi dấu vết nguồn
```

Bản trong `.cursor/skills/` phải giống hệt bản trong `.claude/skills/`.

## Chưa có (đề xuất làm tiếp)

Script kiểm sổ bằng chứng (nguồn còn tồn tại, hash khớp), `verify-arch.mjs` cho sơ đồ kiến trúc, và tự động hóa kế hoạch ghi có hash. Hiện các bước này theo quy trình chữ trong `references/`.

## Sơ đồ lớp thiết kế (3.3.1): mũi tên lấy từ Hình 3.26

`references/cls-relations.json` liệt kê đúng các mũi tên của sơ đồ thực thể pha phân tích (Hình 3.26): composition (hình thoi đặc ở phía tổng thể), aggregation (hình thoi rỗng), và quan hệ n-n được tách qua lớp trung gian (RolePermission, UserRole, RouteOperator, RouteVariantStop, TicketOrderLine, mỗi lớp nối hai đường 1 - 0..*). Mọi khóa ngoại khác vẫn là đường kết hợp `-->`. `db-modules.mjs` và `db-diagrams.mjs` đọc file này qua `scripts/lib/clsrel.mjs`; sửa file JSON rồi chạy lại, không sửa tay file `.mmd`. Cách chạy: `node .claude/skills/unipass-graduation-report/scripts/db-modules.mjs docs/specs/db/modules/mermaid --no-audit-fk`, sau đó render trên Windows bằng `render-windows.ps1`. Lấy lại ảnh một hình trong Doc để xem: `node scripts/gdocs.mjs save-figure --caption "Hình 3.26." --out <file.png>`.
