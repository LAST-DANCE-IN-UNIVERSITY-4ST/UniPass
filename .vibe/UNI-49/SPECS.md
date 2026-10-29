# Spec: UNI-49 — Màn chính sách khi đăng nhập

Status: `APPROVED` (approve 1, 29/10/2026)
Database: không đọc, không ghi bảng (Q2, Q5). Liên quan: `docs/database/03-passenger-identity-entitlement.md` §4.7 `tblPassengerConsent` (ngoài P0, không dùng)
P0: không có trong danh sách P0 (`00-danh-gia-va-pham-vi.md` §3) và SRS; người dùng xác nhận làm trong đợt này, module Kiên (Q1)

## 1. Behavior

Chỉ câu có nguồn. Vị trí màn, cách hiện, bố cục chờ Q1–Q4.

### 1.1. Nội dung có nguồn để đưa lên màn (chờ Q6 chốt mục nào lên)

**A. Hệ thống liên thông hoạt động thế nào**

- A1. Vé liên thông dùng cho xe buýt có trợ giá và đường sắt đô thị (metro); xe đạp công cộng và taxi chưa áp dụng (`can-cu-qd-3316.md` §2.1).
- A2. Từ 01/09/2026, vé đa phương thức theo thời gian (ngày, tuần, tháng) và vé miễn phí dùng được trên toàn bộ xe buýt có trợ giá và hai tuyến metro 2A (Cát Linh – Hà Đông), 3.1 (Nhổn – Cầu Giấy) (`can-cu-qd-3316.md` §5.1).
- A3. Một tài khoản định danh; tại một thời điểm chỉ một thẻ ảo (`APP_QR`) hoặc thẻ vật lý (`NFC_CARD`) đang hoạt động (`00-danh-gia-va-pham-vi.md` §1; `CLAUDE.md`).
- A4. Một thẻ quẹt được cổng metro, cổng BRT và thiết bị trên xe buýt có trợ giá (`can-cu-qd-3316.md` §5.1).
- A5. Mã QR của thẻ ảo đổi mỗi 30 giây (`00-danh-gia-va-pham-vi.md` §1).
- A6. Quẹt khi lên (tap-in) và quẹt khi xuống (tap-out) (`CLAUDE.md`; `00` §1, §2).
- A7. Doanh thu vé đa phương thức được chia cho từng tuyến theo số lần lên xe và cự ly đã đi (DTi), rồi Trung tâm QL&ĐH GT và Sở Xây dựng duyệt hai cấp (`can-cu-qd-3316.md` §2.7; `00` §2; `can-cu-qd-3680.md` Điều 15, 19.1).

**B. Tiền tính như thế nào**

- B1. Vé lượt = giá mở cửa + cự ly × giá 1 km. Xe buýt 3.000 + 450 đ/km; metro 8.000 + 850 đ/km (`can-cu-qd-3316.md` §2.3).
- B2. Thanh toán điện tử tính đúng cự ly, kể cả phần lẻ km, không làm tròn. Tiền mặt làm tròn lên nghìn; tiền mặt xe buýt tính đến cuối tuyến, không quẹt ra (`can-cu-qd-3316.md` §2.3, §6 [Q6]; `CLAUDE.md`).
- B3. Ví dụ có sẵn trong văn bản: metro 2A ga 1 → ga 2 điện tử 8.595 đ; ga 1 → ga 12 18.625 đ; xe buýt tiền mặt 1 km 4.000 đ, điện tử 3.450 đ (`can-cu-qd-3316.md` §2.3, §4.1).
- B4. Xe buýt trả bằng ví: lên xe tạm giữ cước đến cuối tuyến (`FARE_HOLD`); xuống xe hoàn phần thừa (`FARE_RELEASE`); quên quẹt xuống thì không hoàn, giữ nguyên số đã tạm giữ (`00` §1; `CLAUDE.md`).
- B5. Vé đa phương thức (dùng chung buýt và metro, không giới hạn số tuyến): vé ngày 50.000 đ, vé tuần 200.000 đ, vé tháng 500.000 đ phổ thông / 250.000 đ ưu tiên (`can-cu-qd-3316.md` Phạm vi, §3.3).
- B6. Thời hạn vé tính từ lần dùng đầu tiên: 1 ngày, 1 tuần, 30 ngày. Ngày lễ, Tết không cộng thêm. Chỉ vé tháng có giá ưu tiên (`can-cu-qd-3316.md` §2.2, §2.5).
- B7. Có vé thời gian: quẹt lên chỉ kiểm hạn; quẹt xuống để thống kê và chia doanh thu, không trừ ví (`00` §2; `CLAUDE.md`).
- B8. Mọi mức giá đã gồm bảo hiểm thân thể hành khách (`can-cu-qd-3316.md` §2.9 đoạn cuối).

**C. Miễn, giảm**

- C1. Miễn vé: người có công, người khuyết tật, người cao tuổi (từ đủ 60 tuổi), trẻ em dưới 6 tuổi, nhân khẩu hộ nghèo (`can-cu-qd-3316.md` §2.5; `CLAUDE.md`).
- C2. Giảm 50% vé tháng: học sinh phổ thông; sinh viên đại học, cao đẳng, trung cấp, dạy nghề (không kể hệ vừa học vừa làm); công nhân khu công nghiệp (`can-cu-qd-3316.md` §2.5).
- C3. Lên xe buýt tại điểm dừng trong Vành đai 1 được miễn cước từ 01/07/2026 đến 30/06/2027, trừ xe buýt du lịch (`CLAUDE.md`; `07-afc-events-rides.md` dòng 183; `docs/report/01-mo-dau.md`).
- C4. Tài khoản mới mặc định là phổ thông; muốn hưởng ưu tiên hoặc miễn phí thì nộp giấy tờ để duyệt (`can-cu-qd-3316.md` §5.3).

**D. Luật và quy định áp dụng**

- D1. QĐ 3316/QĐ-UBND ngày 27/06/2025 (phương án vé liên thông), đính chính bởi QĐ 3553/QĐ-UBND ngày 30/06/2025 (`can-cu-qd-3316.md` §1).
- D2. Nghị quyết 07/2019/NQ-HĐND ngày 10/07/2019 và QĐ 5290/QĐ-UBND ngày 09/10/2024 (miễn, giảm) (`can-cu-qd-3316.md` §2.5).
- D3. QĐ 3680/QĐ-UBND ngày 16/07/2024 (hệ thống thu soát vé tự động AFC liên thông) (`can-cu-qd-3680.md` §1).
- D4. Thông báo triển khai của Trung tâm QL&ĐH GT ngày 28/08/2026 (`can-cu-qd-3316.md` §1, §5).

**E. Quy định tài khoản**

- E1. Mật khẩu tối thiểu 8 ký tự, đủ chữ hoa, chữ thường, chữ số, ký tự đặc biệt (srs-01 UP-IAM-28, Q45).
- E2. Đăng nhập sai 5 lần thì khóa 15 phút (srs-01 UP-IAM-12, Q20; `can-cu-qd-3680.md` 12.8.đ).
- E3. Nhân viên chỉ có một phiên: đăng nhập ở máy khác thì phiên cũ hết (srs-01 UP-IAM-23; overview UNI-14 §2.2.1). Hành khách không giới hạn số phiên, phiên hết sau 30 ngày (srs-01 UP-IAM-24, Q47). Câu E3 bản đầu viết chung cho mọi tài khoản; đọc lại srs-01 ở bước 3 thì quy tắc một phiên chỉ áp cho nhân viên, nên câu trên màn ghi tách hai loại tài khoản.

### 1.2. Màn hiện có liên quan

- 1.2.1. `/login` gồm `LoginBanner` (cột trái) và `LoginForm` (cột phải), có link "Đăng ký tài khoản hành khách" tới `/register` (overview UNI-14 chương 2 §2.4.1; `LoginForm.tsx` dòng 198).
- 1.2.2. Mọi chữ hiển thị đi qua i18n vi/en, mặc định vi; màu chỉ lấy từ token; dùng được ở 360–440px và ≥1024px (overview UNI-14 §2.2.2; `CLAUDE.md` bảng Rules).
- 1.2.3. Next.js không tự tính cước; chỉ hiện số API trả về (`CLAUDE.md`; rule `unipass-frontend`). API `POST /fares/quote` không cần đăng nhập (`docs/api/thu.md`).

## 2. Out of scope

- Ghi nhận "đồng ý điều khoản" vào cơ sở dữ liệu (`tblPassengerConsent` ngoài P0) — trừ khi Q2 nói khác.
- Vé lượt, vé một phương thức, vé dài hạn, vé tập thể: không bán trong UniPass (`00` §3, `can-cu-qd-3316.md` Phạm vi). Chỉ nhắc nếu Q7 đồng ý.
- Câu còn mở trong tài liệu: quên quẹt ra với vé thời gian [Q8], vé không đi thì tiền thuộc về ai [Q5] (`can-cu-qd-3316.md` §6). Không đưa lên màn.
- Thông báo, báo cáo (`09`): "designed, not built".

## 3. Data

Không bảng, không migration (chờ Q2, Q5). File dự kiến (chốt ở `PLAN.md`): một route mới trong `frontend/src/app/(auth)/`, các thành phần trong `features/auth/` hoặc `features/policy/`, `vi.json`, `en.json`, sửa `LoginForm.tsx` (thêm link).

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | `00-danh-gia-va-pham-vi.md` §3; `docs/specs/*`; overview UNI-14 | Màn chính sách không có trong P0 hay SRS nào. Xác nhận làm trong đợt này và thuộc module của Kiên (trang overview đặt ở `kien/`)? | "Duyệt Q1-Q11" (29/10/2026): làm trong đợt này, module của Kiên, overview ở `kien/` |
| Q2 | `03-passenger-identity-entitlement.md` §4.7 (`tblPassengerConsent`, ngoài P0); trang `/login` | "Màn chính sách lúc đăng nhập" nghĩa là gì? **(A)** trang công khai `/policy`, mở từ link trên trang đăng nhập (và đăng ký), chỉ để đọc, không bắt đồng ý; **(B)** như A, thêm ô "Tôi đã đọc và đồng ý" bắt buộc ở bước đăng ký, chỉ kiểm ở giao diện, không lưu DB; **(C)** bắt đồng ý và lưu vào `tblPassengerConsent` — phải thêm bảng vào P0, migration, API (task backend lớn hơn); **(D)** Modal mở ngay trên trang đăng nhập thay vì trang riêng. Đề xuất: **A** | "Duyệt Q1-Q11" (29/10/2026): **A** — trang công khai `/policy`, chỉ để đọc, không bắt đồng ý, không lưu DB |
| Q3 | srs-01 (hai loại người dùng); overview UNI-14 §2.1 | Màn dành cho ai? Hành khách và nhân viên cùng một nội dung, hay nhân viên thấy thêm phần bù trừ / duyệt hai cấp (A7)? Có cần mở được từ khung dashboard sau khi đăng nhập không? Đề xuất: một nội dung chung, công khai, chỉ link từ `/login` và `/register` | "Duyệt Q1-Q11": một nội dung chung, công khai, chỉ link từ `/login` và `/register` |
| Q4 | overview UNI-14 §2.4.1; skill `unipass-design-system` | Bố cục: **(A)** một trang dài chia mục (Collapse/Anchor mục lục bên trái ở desktop); **(B)** Tabs 4 thẻ: Liên thông / Giá vé / Miễn giảm / Quy định; **(C)** giữ banner trái như trang đăng nhập, nội dung bên phải. Đề xuất: **B** (ngắn trên điện thoại, đúng 4 ý trong yêu cầu) | "Duyệt Q1-Q11": **B** — Tabs 4 thẻ |
| Q5 | `docs/api/thu.md` (`POST /fares/quote` công khai); không có API công khai liệt kê giá vé thời gian | Số tiền trên màn lấy từ đâu? **(A)** chữ tĩnh trong `vi.json`/`en.json`, trích văn bản (mục B1–B8), ghi "theo QĐ 3316"; **(B)** gọi API để hiện giá hiện hành — phải thêm endpoint công khai cho giá vé thời gian (backend, file của Tuấn Anh). Đề xuất: **A** — đây là trang giải thích quy định, số lấy từ văn bản, không phải bảng giá sống | "Duyệt Q1-Q11": **A** — chữ tĩnh trong từ điển i18n, không backend |
| Q6 | SPECS §1.1 mục A–E | Duyệt danh sách nội dung: giữ nguyên A1–E3, bỏ mục nào, hay thêm mục nào (kèm nguồn)? | "Duyệt Q1-Q11": giữ nguyên A1–E3 |
| Q7 | `00` §3 ("không bán vé lượt"); `CLAUDE.md` (hold/release xe buýt, tiền mặt); overview UNI-24, UNI-27 | Hai tài liệu khác nhau: `00` §3 nói UniPass chỉ bán vé ngày/tuần/tháng đa phương thức, còn `CLAUDE.md` và UNI-24/27 có cước lượt trừ ví (hold/release) và tiền mặt. Màn có giải thích cước lượt (B1–B4) không, hay chỉ nói vé đa phương thức (B5–B8)? Đề xuất: có cả hai, ghi rõ vé lượt là trả theo chuyến bằng ví hoặc tiền mặt | "Duyệt Q1-Q11": có cả cước lượt (B1–B4) và vé đa phương thức (B5–B8), ghi rõ vé lượt trả theo chuyến bằng ví hoặc tiền mặt |
| Q8 | `can-cu-qd-3316.md` §2.3, §4.1; `CLAUDE.md` bảng số bắt buộc | Có đưa ví dụ số (8.595 đ; 18.625 đ; buýt 1 km: điện tử 3.450 đ, tiền mặt 4.000 đ) lên màn không? Có thêm ô "Thử tính cước" gọi `POST /fares/quote` (máy chủ tính, giao diện chỉ hiện) không? Đề xuất: có ví dụ, không có ô thử tính (giữ phạm vi nhỏ) | "Duyệt Q1-Q11": có ví dụ số (B3), không có ô thử tính |
| Q9 | rule `unipass-frontend-i18n` | Bản tiếng Anh: agent tự dịch toàn bộ nội dung chính sách (tên văn bản pháp luật giữ nguyên số hiệu)? | "Duyệt Q1-Q11": agent tự dịch, giữ nguyên số hiệu văn bản |
| Q10 | Không có tài liệu | Có ghi dòng "Cập nhật ngày …" và tên văn bản nguồn dưới mỗi mục cho hành khách xem không? Ngày nào? Đề xuất: có, "Cập nhật 29/10/2026", nguồn ghi số hiệu văn bản | "Duyệt Q1-Q11": có, "Cập nhật 29/10/2026", nguồn ghi số hiệu văn bản dưới mỗi mục |
| Q11 | Không có tài liệu | Đường dẫn và tên link: route `/policy`, link "Chính sách và quy định" dưới nút đăng nhập và dưới form đăng ký? | "Duyệt Q1-Q11": route `/policy`, link "Chính sách và quy định" dưới form đăng nhập và form đăng ký |
| Q13 | Ảnh mẫu footer Hanoi Metro (người dùng gửi ở bước 3a); `docs/` không có địa chỉ, điện thoại, email, hotline nào của UniPass hay Trung tâm QL&ĐH GT; UNI-52 Q6: mail OTP "không ghi hotline, email hay địa chỉ hỗ trợ" | Cột "Thông tin liên hệ": ghi gì? **(A)** chỉ tên đơn vị (Sở Xây dựng Hà Nội; Trung tâm Quản lý và Điều hành giao thông Thành phố), không địa chỉ/điện thoại/email; **(B)** bạn đưa nguyên văn địa chỉ, điện thoại, email, hotline; **(C)** bỏ cột này. Đề xuất: **A** (không tự điền liên hệ của đơn vị thật) | "Q13: chọn A nhưng có địa chỉ, điện thoại: 0123456789, email: fmc@unipass.vn" (29/10/2026). Địa chỉ: chưa có giá trị, hỏi lại ở Q19 |
| Q14 | Ảnh mẫu (cột "Về chúng tôi"); route hiện có `/policy`, `/login`, `/register`; URL trong `can-cu-qd-3316.md` §1, §5.3 | Cột link: các trang "Công bố thông tin", "Sơ đồ tổ chức", "Tầm nhìn – Sứ mệnh" chưa có. Thay bằng cột "Liên kết": Chính sách và quy định (`/policy`), Đăng nhập, Đăng ký, và link ngoài Sở Xây dựng Hà Nội (soxaydung.hanoi.gov.vn), Thẻ vé điện tử (vedientuonline.com.vn)? Đề xuất: có | "còn lại duyệt": có |
| Q15 | Ảnh mẫu (cột "Đăng ký nhận tin mới"); `CLAUDE.md`: thông báo (`09`) "designed, not built"; không có API | Ô đăng ký nhận tin cần backend gửi tin, ngoài phạm vi. **(A)** bỏ cột; **(B)** thay bằng cột "Văn bản áp dụng" (QĐ 3316, QĐ 3553, NQ 07/2019, QĐ 3680, trỏ tới tab Quy định); **(C)** ô nhập hiện nhưng không gửi đi (không đề xuất: người dùng tưởng đã đăng ký). Đề xuất: **B** | "còn lại duyệt": **B** — cột "Văn bản áp dụng", trỏ tới tab Quy định |
| Q16 | Ảnh mẫu (Facebook, Twitter, YouTube, Instagram); `docs/` không có tài khoản mạng xã hội nào | Biểu tượng mạng xã hội: bỏ, hay bạn đưa URL từng tài khoản? Đề xuất: bỏ | "còn lại duyệt": bỏ |
| Q17 | Ảnh mẫu (nút tròn lên đầu trang, màu đỏ); `unipass-design-system` (đỏ chỉ cho lỗi) | Có nút "Lên đầu trang" không? Nếu có thì màu `primary`, không đỏ. Footer giữ màu xanh `primary-dark` như header (không lấy màu xanh dương của ảnh). Đề xuất: có nút, màu primary | "còn lại duyệt": có nút, màu primary; footer màu `primary-dark` |
| Q18 | Yêu cầu "tạo 1 component footer để dùng nếu 1 page / màn khác cần"; footer hiện có ở `LoginForm` (cột phải) và khung dashboard | Component mới `SiteFooter` đặt ở `src/components/layout/`. Lần này chỉ gắn vào `/policy`; trang đăng nhập/đăng ký và dashboard giữ footer cũ (bố cục hai cột khác hẳn). Đúng không? Logo dùng `fmc-logo.svg` + chữ "UniPass" | "Component có tên Footer ở src/components/common/ còn lại duyệt": `frontend/src/components/common/Footer.tsx`; chỉ gắn vào `/policy`; logo `fmc-logo.svg` + "UniPass" |
| Q19 | Q13 trả lời "có địa chỉ" nhưng chưa ghi địa chỉ; `docs/` không có địa chỉ nào | Địa chỉ ghi nguyên văn là gì? Dòng địa chỉ chưa đưa lên footer cho đến khi có câu trả lời | "Q19: duyệt" (29/10/2026), sau khi đã `approve ui` footer không có dòng địa chỉ. Agent hiểu là giữ footer như đã duyệt: không ghi địa chỉ |
| Q12 | git: đang ở `feat/UNI-54` (đã merge vào main?) | Làm UNI-49 trên nhánh nào? Đề xuất: bạn tạo `feat/UNI-49` từ `main` (agent không tạo nhánh khi chưa được bảo) | "làm trên nhánh hiện tại feat/UNI-49" (người dùng đã tạo nhánh) |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| Không thêm thư viện | | | | Dùng Ant Design (Tabs/Collapse/Anchor), Tailwind, i18n đã duyệt |

## 6. Đối chiếu spec

Skill: `unipass-review`.

Kết luận: `KHỚP SPEC`

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| §1.1 A1–A7 | `policyContent.ts` (tab `system`), `vi.json`/`en.json` `policy.groups.network/card/revenue` | T2, U1–U3 | Đọc khớp | Đạt |
| §1.1 B1–B4, Q7, Q8 | tab `fares`, nhóm `singleRide` (+ `FareExamplesTable`), `busHold`; số tiền là chữ trong từ điển | T3, T4 | Đọc khớp; 8.595 / 18.625 / 3.450 / 4.000 chép đúng `can-cu-qd-3316.md` §2.3, §4.1 | Đạt |
| §1.1 B5–B8 | nhóm `passes` | T5 | Đọc khớp | Đạt |
| §1.1 C1–C4 | tab `concessions` | T6 | Đọc khớp ("từ đủ 60 tuổi"; Vành đai 1 01/07/2026–30/06/2027, trừ buýt du lịch) | Đạt |
| §1.1 D1–D4, E1–E3 | tab `rules` | T7 | Đọc khớp; E3 tách nhân viên / hành khách theo UP-IAM-23, 24 | Đạt |
| Q4, Q10 | `PolicyPage.tsx` `Tabs`, `PolicyGroupSection` (dòng "Nguồn:"), `policy.updated` | T1, T8 | Đọc khớp | Đạt |
| Q9 | `en.json` namespace `policy`, `footer` | T9 | `check-i18n` OK (276 khóa × 2) | Đạt |
| Q11 | `PolicyLink.tsx`, `LoginForm.tsx`, `RegisterForm.tsx` | T10–T12 | Đọc khớp | Đạt |
| Q2 A, Q5 A | `policy/page.tsx` không `SessionGate`; không gọi API | T13 | Đọc khớp | Đạt |
| Q13–Q18 | `components/common/Footer.tsx`, `PolicyPage.tsx` (tab theo `#hash`) | T14–T17 | Đọc khớp; không địa chỉ (Q19) | Đạt |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt: `tsc` exit 0, `npm run lint` exit 0, `check-i18n` OK, `check-design-tokens` OK (59 file) | Đạt: chạy lại `tsc`, lint sau khi thêm test; `npm run build` OK |
| Logic | Đạt khi đọc tĩnh; Q19 còn mở | Đạt; Q19 đã trả lời |
| Ca trong TEST.md | Chưa chạy | T1–T17 đạt (23 ca Vitest) |
| Unit test | Chưa chạy | U1–U3 đạt (75 ca); `npm test` 208/208 |

Ghi chú: màn chỉ hiển thị chữ trích văn bản, không tính tiền, không gọi API; mọi ca và unit test đạt.

### 6.1 Câu hỏi cần xác nhận

| # | Mức | Nghiệp vụ / mã | Căn cứ spec | Căn cứ mã | Câu hỏi | Trả lời |
|---|---|---|---|---|---|---|
| R1 | normal | Địa chỉ ở cột liên hệ | Q13, Q19 | `Footer.tsx` cột "Thông tin liên hệ" | Địa chỉ nguyên văn, hoặc không ghi địa chỉ? | "Q19: duyệt" → không ghi địa chỉ |

### 6.2 Phát hiện

| # | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|
| F1 | Minor | Xác nhận | `PolicyPage.tsx:85` | T16 | jsdom không có `scrollIntoView`; mở `/policy#rules` trong test sẽ ném `TypeError` | Ở bước 4 test T16 gán `Element.prototype.scrollIntoView` giả trong phần Given; mã không đổi |
| F2 | Minor | Xác nhận | `PolicyPage.tsx`, `Footer.tsx` (`t(group.titleKey)`, `t("footer.links." + key)`) | rule `unipass-frontend-i18n` (luôn có fallback) | Khóa nội dung dựng động gọi `t()` không fallback; thiếu `I18nProvider` thì hiện tên khóa (lần chạy test đầu) | Giữ: app luôn bọc `I18nProvider` (`Providers`), U3 bảo đảm mọi khóa có trong cả hai từ điển. Chép chữ tiếng Việt vào mã làm fallback sẽ tạo bản sao thứ hai của nội dung |

### 6.3 Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Giá trên màn là chữ tĩnh; khi Sở Xây dựng đổi đơn giá (QĐ 3316 §2.8) phải sửa tay hai từ điển | Q5 A | Task sau: endpoint công khai trả giá đang áp dụng, màn đọc từ đó | M | Không cần cho demo |
