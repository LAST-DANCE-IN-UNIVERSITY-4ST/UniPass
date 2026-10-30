# Session

- Jira: UNI-49
- Title: Màn chính sách khi đăng nhập (cách hệ thống liên thông hoạt động, cách tính tiền, luật và quy định)
- Session: 2026-10-29T20:00:00+07:00
- Status: done
- Updated: 2026-10-29

## Task

Người yêu cầu: Kiên (kienpt), gọi UniBot.

"Thêm màn chính sách lúc đăng nhập: bao gồm hệ thống liên thông hoạt động sao, tiền tính như nào, có luật gì không, quy định như nào"

Done nghĩa là: trang công khai `/policy` 4 thẻ (Q2 A, Q4 B) với nội dung A1–E3 có nguồn, link từ đăng nhập và đăng ký, footer dùng lại được (Q13–Q19); test, lint, kiểm tra i18n/token và build đạt.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-29 | 1 | opened | UniBot, `"mode": "auto"`. Gate trước đó rỗng (`{}`), đặt lại cho UNI-49. Nhánh hiện tại `feat/UNI-54` (hỏi ở Q12) |
| 2026-10-29 | 1 | awaiting-1 | `SPECS.md` viết xong, 12 câu hỏi Q1–Q12 chờ trả lời |
| 2026-10-29 | 1 | answered | "Duyệt Q1-Q11, làm trên nhánh hiện tại feat/UNI-49". Mọi ô Answer đã điền. Nhánh xác nhận `feat/UNI-49`. Chờ `approve 1` |
| 2026-10-29 | 1 | approved | `approve 1`. SPECS `APPROVED` |
| 2026-10-29 | 2 | auto-advance | auto-advance: covered by approve 1. Gate `step 2, approvedThrough 1` |
| 2026-10-29 | 2 | done | `PLAN.md` (8 file), `TEST.md` (T1–T13, U1–U3) |
| 2026-10-29 | 3 | auto-advance | auto-advance: covered by approve 1. Gate `step 3, approvedThrough 2` |
| 2026-10-29 | 3 | coded | 4 file mới (`policy/page.tsx`, `policyContent.ts`, `PolicyPage.tsx`, `PolicyLink.tsx`), sửa `LoginForm.tsx`, `RegisterForm.tsx`, `vi.json`, `en.json`. Dùng lại khóa `common.backToLogin` có sẵn. E3 chỉnh theo srs-01 UP-IAM-23/24 (một phiên chỉ áp cho nhân viên), ghi ở SPECS §1.1 E3 |
| 2026-10-29 | 3 | ui-review | `npx tsc --noEmit` exit 0. Gate `"ui": "pending"`. Chờ người dùng chạy `npm run dev` và gửi `approve ui` |
| 2026-10-29 | 3 | ui change | "Thêm footer cho page". Thêm footer vào `PolicyPage.tsx`, cùng nội dung footer trang đăng nhập (`auth.login.footer`, `auth.login.version`); lề an toàn đáy chuyển từ `main` xuống footer. `npx tsc --noEmit` exit 0. Chờ `approve ui` |
| 2026-10-29 | 3 | ui change | "nó nên trùng màu vs header". Footer đổi sang `bg-primary-dark`, chữ `text-text-inverse`, bỏ viền trên. `npx tsc --noEmit` exit 0. Chờ `approve ui` |
| 2026-10-29 | 3 | ui change | "Làm theo form giống image, tạo 1 component footer để dùng nếu 1 page / màn khác cần thì có thể tái sử dụng" (ảnh footer Hanoi Metro: logo, liên hệ, về chúng tôi, đăng ký nhận tin, mạng xã hội, nút lên đầu trang). Đổi nội dung, không chỉ bố cục, và cần file mới ngoài `PLAN.md`: thêm Q13–Q18, chờ trả lời trước khi code |
| 2026-10-29 | 3 | answered | "Q13: chọn A nhưng có địa chỉ, điện thoại: 0123456789, email: fmc@unipass.vn. Component có tên Footer ở src/components/common/ còn lại duyệt". Địa chỉ chưa có giá trị → Q19. Thêm `Footer.tsx` vào `PLAN.md` (F6) theo yêu cầu của người dùng |
| 2026-10-29 | 3 | ui change | Viết `src/components/common/Footer.tsx` (4 cột, bản quyền, nút lên đầu trang), namespace `footer` trong hai từ điển; `PolicyPage` dùng `Footer`, tab điều khiển theo `#hash` (`isPolicyTabKey` thêm vào `policyContent.ts`). Link "Văn bản áp dụng" dùng `<a>` thay `Link` để trình duyệt phát `hashchange` trên cùng trang. `npx tsc --noEmit` exit 0. Chờ Q19 (địa chỉ) và `approve ui` |
| 2026-10-29 | 3 | ui approved | `approve ui` (Q19 chưa trả lời). Gate `"ui": "approved"`. `npm run lint` exit 0; `check-i18n` OK (276 khóa × 2); `check-design-tokens` OK (59 file) |
| 2026-10-29 | 3 | review | `unipass-review` tĩnh: `CHƯA CHẠY TEST`, không Blocker/Major, 1 Minor (F1, test cần stub `scrollIntoView`). Thêm T14–T17 và `Footer.test.tsx` cho footer. Dừng vì Q19 còn trống (quy tắc UniBot: dòng Question không có câu trả lời) |
| 2026-10-29 | 3 | answered | "Q19: duyệt" → giữ footer như đã duyệt, không ghi địa chỉ |
| 2026-10-29 | 4 | auto-advance | auto-advance: covered by approve 1 (UI đã `approve ui`). Gate `step 4, approvedThrough 3` |
| 2026-10-29 | 4 | tests | Thêm `PolicyPage.test.tsx`, `PolicyLink.test.tsx`, `Footer.test.tsx`, `policyContent.test.ts`. Lần 1: 15 ca lỗi (test không bọc `I18nProvider`; không có `jest-dom`) → sửa test, không đổi kỳ vọng hay mã. Lần 2: 23/23 + 75/75 đạt. `npm test` 208/208; `tsc`, lint, `npm run build` đạt |
| 2026-10-29 | 4 | docs | 3 trang overview `kien/uni-49-chinh-sach.md`, thêm dòng `00-muc-luc.md`. Không đụng `docs/report/`, không endpoint nên không export `docs/api/` |
| 2026-10-29 | 4 | awaiting-4 | SPECS §6 `KHỚP SPEC` (F1, F2 Minor). Chờ `approve 4` |
| 2026-10-29 | 4 | approved | `approve 4` |
| 2026-10-29 | 5 | deliver | Viết `DELIVERY.md`, stage 17 file của task và `.vibe/UNI-49/`. Không stage gate. Chờ người dùng commit rồi `approve 5` |
| 2026-10-29 | 5 | done | Người dùng commit `e4a8cc7`, gửi `approve 5`. Gate xóa |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Có thiết kế sẵn cho màn chính sách / điều khoản? | grep "chính sách", "điều khoản", "consent", "policy" trên `docs/` | Không có màn nào được thiết kế. Chỉ có bảng `tblPassengerConsent` (`03` §4.7), nằm ngoài P0 (`00` §3 dòng Hành khách: "consent" để trên giấy) |
| Màn đăng nhập hiện có | overview UNI-14 chương 2; `LoginForm.tsx`, `LoginBanner.tsx`, trang login | Trang `/login` hai cột (banner + form), có link `/register`. Chưa có link chính sách |
| Hệ thống liên thông hoạt động thế nào | `docs/database/can-cu-qd-3316.md` §2.1, §2.2, §5.1–5.3; `can-cu-qd-3680.md` §2; `docs/report/01-mo-dau.md` | Đủ ý để trích, xem SPECS §1 |
| Cách tính tiền | `can-cu-qd-3316.md` §2.3, §3.3; `00-danh-gia-va-pham-vi.md` §2, §5; `CLAUDE.md` Locked business rules | Công thức vé lượt, tiền mặt, hold/release, vé thời gian |
| Luật, quy định | `can-cu-qd-3316.md` §1, §2.5, §2.9; `can-cu-qd-3680.md`; srs-01 (UP-IAM-12, 23, 28) | Danh sách văn bản và quy định tài khoản |
| API giá công khai | `docs/api/thu.md` | `POST /fares/quote` không cần đăng nhập. Chưa có API công khai liệt kê giá vé thời gian (hỏi Q5) |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| Không thêm thư viện | | | | Dùng Ant Design, Tailwind, i18n đã duyệt |
