# Delivery: UNI-49

## What landed

Trang công khai `/policy` "Chính sách và quy định", mở được khi chưa đăng nhập, có link từ màn đăng nhập và bước 1 của màn đăng ký.

- 4 thẻ: **Liên thông** (phạm vi, một tài khoản một thẻ đang hoạt động, QR 30 giây, quẹt lên/xuống, chia doanh thu hai cấp duyệt), **Giá vé** (công thức vé lượt, điện tử/tiền mặt, giữ và hoàn cước xe buýt, ba vé đa phương thức, bảng ví dụ 8.595 / 18.625 / 3.450 / 4.000 đ), **Miễn giảm** (miễn vé từ đủ 60 tuổi…, giảm 50% vé tháng, Vành đai 1), **Quy định** (văn bản áp dụng, quy định tài khoản).
- Mỗi khối có dòng "Nguồn:" ghi số hiệu văn bản; dòng "Cập nhật 29/10/2026"; đủ tiếng Việt và tiếng Anh.
- Trang chỉ hiển thị chữ trích văn bản: không tính cước, không gọi API, không ghi đồng ý điều khoản.
- Component dùng lại được `Footer` (`src/components/common/`): cùng màu đầu trang, 4 cột (biểu trưng; liên hệ 0123456789, fmc@unipass.vn; liên kết; văn bản áp dụng trỏ `/policy#rules`), bản quyền, nút "Lên đầu trang". Hiện chỉ gắn vào `/policy`.
- Không backend, không migration, không thư viện mới.

## Files to add

- `frontend/src/app/(auth)/policy/page.tsx`
- `frontend/src/features/policy/policyContent.ts`
- `frontend/src/features/policy/components/PolicyPage.tsx`
- `frontend/src/features/policy/components/PolicyLink.tsx`
- `frontend/src/components/common/Footer.tsx`
- `frontend/src/features/auth/components/LoginForm.tsx`
- `frontend/src/features/auth/components/RegisterForm.tsx`
- `frontend/src/lib/i18n/dictionaries/vi.json`
- `frontend/src/lib/i18n/dictionaries/en.json`
- `frontend/tests/components/policy/PolicyPage.test.tsx`
- `frontend/tests/components/policy/PolicyLink.test.tsx`
- `frontend/tests/components/common/Footer.test.tsx`
- `frontend/tests/unit/policy/policyContent.test.ts`
- `docs/overview/chuong-1-co-so/kien/uni-49-chinh-sach.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-49-chinh-sach.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-49-chinh-sach.md`
- `docs/overview/00-muc-luc.md`
- `.vibe/UNI-49/` (`SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `DELIVERY.md`)

Không stage: `.cursor/agent-gate.json`.

## Commit message

`UNI-49: add a public policy page on fares, concessions and rules with a reusable site footer`

## Human does this

1. Review the staged files.
2. Commit with the message above.
3. Deploy using the steps below.

## Run

Trong `frontend/`:

- `npm run dev` rồi mở `http://localhost:3000/policy`
- `npm test`
- `npm run build`

## Config

Không thêm biến môi trường. Dùng các biến có sẵn của frontend (`API_URL`, `NEXT_PUBLIC_API_BASE_PATH`); trang `/policy` không gọi API.

## Tests that passed

| Lệnh | Kết quả |
|---|---|
| `npx vitest run tests/components/policy tests/components/common` | 23/23 (T1–T17) |
| `npx vitest run tests/unit/policy` | 75/75 (U1–U3) |
| `npm test` | 26 file, 208/208 |
| `npx tsc --noEmit`; `npm run lint` | exit 0; exit 0 |
| `check-i18n.mjs`; `check-design-tokens.mjs` | OK (276 khóa × 2); OK (59 file) |
| `npm run build` | OK, `/policy` tĩnh |

Review: SPECS §6 `KHỚP SPEC`; F1, F2 mức Minor, đã ghi lý do.

## Thay đổi thiết kế cần báo team

Không có. Không bảng hay cột nào bị bỏ, đổi tên hay chuyển.

Ghi chú cho team: nội dung trang trích từ `docs/database/can-cu-qd-3316.md`, `can-cu-qd-3680.md`, `00-danh-gia-va-pham-vi.md` và srs-01. Khi các tài liệu này đổi (ví dụ giá, đối tượng miễn giảm), cần sửa chữ trong namespace `policy` của `vi.json` và `en.json`. Số điện thoại và email ở footer do Kiên cung cấp (SPECS Q13).
