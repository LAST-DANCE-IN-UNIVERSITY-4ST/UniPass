# Slide tóm tắt bảo vệ UniPass (HTML)

## Mở slide

Mở file trong trình duyệt (Chrome/Edge):

```text
docs/report/slides/UniPass-tom-tat-bao-ve.html
```

- **Toàn màn hình:** nút góc phải hoặc phím `F`.
- **Chuyển slide:** `←` `→`, `Space`, click hai mép màn hình, hoặc vuốt (mobile). Không cuộn dọc.
- **In / PDF:** Ctrl+P → khổ **ngang (Landscape)** → lưu PDF (24 trang).

## Tạo lại

```bash
node docs/report/slides/gen-tom-tat-html.mjs
```

Ảnh giao diện (cần frontend `:3000`, backend và Mailpit đang chạy):

```bash
node docs/report/slides/capture-ui-for-slides.mjs
```

## PPTX đồng bộ với HTML

`gen-tom-tat-pptx.mjs` mở bản HTML bằng Playwright, đo từng khung, thẻ, ảnh, đoạn chữ rồi vẽ lại thành shape và text box sửa được trong PowerPoint. Hiệu ứng chuyển slide (Fade) và hiệu ứng hiện dần từng mục lấy độ trễ, thời lượng từ CSS. Luôn chạy sau `gen-tom-tat-html.mjs`:

```bash
node docs/report/slides/gen-tom-tat-html.mjs
node docs/report/slides/gen-tom-tat-pptx.mjs
```

- Cần font **Be Vietnam Pro** (bản OFL trong `fonts/`) đã cài trên máy tạo file.
- Nếu máy có PowerPoint, `pptx-embed-fonts.ps1` nhúng font vào file và xuất ảnh xem trước vào `preview-pptx/`. Máy chiếu không cần cài font.
- Sửa nội dung thì sửa `gen-tom-tat-html.mjs` rồi chạy lại cả hai lệnh, không sửa tay file PPTX.

## Chỉnh bìa

Sửa họ tên, GVHD và đơn vị trong `gen-tom-tat-html.mjs` (slide bìa), rồi chạy lại hai generator.

Nội dung lấy từ `docs/report/01-mo-dau.md`, `00-phan-cong.md`, `doc-sections/5-1-cac-ket-qua-dat-duoc.md` và các ảnh trong `images/`, `docs/specs/architecture/`, `docs/report/diagrams/`.