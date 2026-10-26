---
name: unipass-gen-docs
description: Write one UniPass thesis-report chapter or module documentation in plain Vietnamese following the master graduation thesis layout (template.md). Use when the user asks to generate docs, specs, a report chapter, or the module part owned by Bảo (Measure), Tuấn Anh (Collect), or Kiên (Clearing). Read docs/overview/template.md, docs/report/00-phan-cong.md, and docs/database first. Do not guess. Do not write all three parts in one turn.
---

# Generate thesis docs

Human-facing pages go in `docs/report/` and copy-ready sections go in `docs/overview/`. Write them in Vietnamese. The team reads this as one thesis (đồ án tốt nghiệp), split into three module parts:
- **Module Thu (Collect)**: Tuấn Anh phụ trách (`docs/report/03-tuan-anh.md`)
- **Module Đo (Measure)**: Bảo phụ trách (`docs/report/02-bao.md`)
- **Module Chia & Duyệt (Clearing)**: Kiên phụ trách (`docs/report/04-kien.md`)

## Bố cục mục lục chuẩn (Master Layout)

Khi viết tài liệu cho bất kỳ module hoặc chức năng nào, **BẮT BUỘC tuân thủ cấu trúc mục lục chuẩn** tại [docs/overview/template.md](../../docs/overview/template.md):

```text
MỞ ĐẦU
CHƯƠNG 1: BÀI TOÁN HỆ THỐNG VÉ ĐIỆN TỬ VÀ PHÂN HỆ <TÊN_MODULE>
  1.1. Khảo sát các hệ thống liên quan (Trong nước, Quốc tế)
  1.2. Mô tả bài toán
  1.3. Tính cấp thiết của đề tài / phân hệ
  1.4. Các bước phát triển hệ thống và công nghệ kỹ thuật sử dụng (1.4.1 Server, 1.4.2 Website, 1.4.3 CSDL)
CHƯƠNG 2: PHÂN TÍCH THIẾT KẾ HỆ THỐNG
  2.1. Yêu cầu chức năng
  2.2. Xác định yêu cầu (2.2.1 Nghiệp vụ, 2.2.2 Hệ thống & Phi chức năng)
  2.3. Phân tích yêu cầu (2.3.1 Phân tích tĩnh: Use Case, Lớp phân tích; 2.3.2 Phân tích động: Activity, Sequence)
  2.4. Thiết kế (2.4.1 Mô hình lớp thiết kế; 2.4.2 Lược đồ CSDL & bảng P0)
CHƯƠNG 3: CÀI ĐẶT VÀ THỬ NGHIỆM HỆ THỐNG
  3.1. Kiến trúc hệ thống (3.1.1 Website, 3.1.2 Backend, 3.1.3 PostgreSQL)
  3.2. Cài đặt phía Server (3.2.1 Khởi tạo Project, 3.2.2 Xây dựng API, 3.2.3 Tạo CSDL và kết nối)
  3.3. Cài đặt phía Client (3.3.1 Khởi tạo, 3.3.2 Xây dựng giao diện, 3.3.3 Kết nối API)
  3.4. Chạy thử nghiệm (Môi trường, Kịch bản kiểm thử, Ca kiểm thử tự động, Unit test)
  3.5. Các giao diện kết quả (Quản trị viên, Nhân viên vận hành, Hành khách, Báo cáo/Quyết toán)
KẾT LUẬN
TÀI LIỆU THAM KHẢO
```

## When to write

Generate **one** part per turn: Bảo, Tuấn Anh, or Kiên, or one shared page (`01-mo-dau`, `06-ket-luan`) when the user names it.
Do not write the other two parts in the same turn. Do not invent a fourth owner.

If a sentence is not in `docs/database/` and the user has not answered it, put it in the open-questions table and stop that section. Leave the answer empty.

## File names

| Page | File |
|---|---|
| Assignment (already written) | `docs/report/00-phan-cong.md` |
| Opening, shared | `docs/report/01-mo-dau.md` |
| Bảo (Đo) | `docs/report/02-bao.md` |
| Tuấn Anh (Thu) | `docs/report/03-tuan-anh.md` |
| Kiên (Chia & Duyệt) | `docs/report/04-kien.md` |
| Tests, each person adds their rows | `docs/report/05-kiem-thu.md` |
| Closing, shared | `docs/report/06-ket-luan.md` |

## How the page must read

- Short sentences. One idea in a paragraph.
- The heading says the point. The next lines explain it.
- First time a term appears, give the Vietnamese meaning in the same sentence (ví dụ: tạm giữ cước, tức là giữ một khoản đến cuối tuyến khi khách lên xe).
- Prefer a table over a long paragraph when listing work, data, or tests.
- Quote a number only when the database doc or the P0 scope states it.
- Point at the database file instead of copying every column.

## References

| Item | Source |
|---|---|
| Master Layout Template | `docs/overview/template.md` |
| Assignment | `docs/report/00-phan-cong.md` |
| P0 scope | `docs/database/00-danh-gia-va-pham-vi.md` |
| Database index | `docs/database/README.md` |
