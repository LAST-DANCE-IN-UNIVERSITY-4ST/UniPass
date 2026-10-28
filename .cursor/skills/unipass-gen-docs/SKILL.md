---
name: unipass-gen-docs
description: Generate and write UniPass thesis report sections directly into Google Docs and local markdown files. When given a section or topic from the report outline (or when asked to write docs for a module/feature), it inspects the actual codebase, database schemas, specs, and business rules, then writes high-quality graduation thesis content into the exact corresponding section in Google Docs (using GOOGLE_DOCS_REPORT_ID from .env) without breaking the outline or overwriting other sections.
---

# Generate Thesis Docs (Google Docs & Local Markdown)

Skill này chuyên trách việc viết tài liệu đồ án tốt nghiệp UniPass bằng tiếng Việt học thuật, bám sát 100% mã nguồn thực tế và nghiệp vụ hệ thống. Tài liệu được đồng bộ trực tiếp vào đúng vị trí từng mục trong **Google Docs** đã cấu hình sẵn trong `.env`, đồng thời cập nhật bản lưu trữ cục bộ trong `docs/report/` và `docs/overview/`.

---

## 1. Cấu hình Google Docs (`.env`)

Mọi thành viên khi gọi skill này sẽ đọc cấu hình tài liệu từ file `.env`:

```env
# Google Docs Báo cáo đồ án UniPass
GOOGLE_DOCS_REPORT_ID=1SHd6EC2IXLZTf7xqV0fYDFwQhz7lrtLjuK5-8eADW6w
GOOGLE_DOCS_REPORT_URL=https://docs.google.com/document/d/1SHd6EC2IXLZTf7xqV0fYDFwQhz7lrtLjuK5-8eADW6w/edit
```

*Nếu trong môi trường chưa có biến, lấy giá trị từ `.env` trong thư mục gốc dự án.*

---

## 2. Bố cục mục lục chuẩn của đồ án (Đã đồng bộ với Google Docs)

Tài liệu đồ án trên Google Docs hiện có outline chuẩn 4 chương như sau:

```text
LỜI CẢM ƠN
MỤC LỤC
DANH MỤC BẢNG BIỂU
DANH MỤC HÌNH ẢNH
LỜI MỞ ĐẦU
GIẢI THÍCH THUẬT NGỮ
CHƯƠNG I. TỔNG QUAN HỆ THỐNG VÀ GIỚI THIỆU VỀ CÁC CÔNG NGHỆ SỬ DỤNG
  1.1. Giới thiệu đề tài (1.1.1. Lý do chọn đề tài, 1.1.2. Mục tiêu làm đề tài)
  1.2. Thành viên tham gia dự án
  1.3. Các công cụ và công nghệ sử dụng (1.3.1. Các công cụ, 1.3.2. Các công nghệ)
CHƯƠNG II. PHÂN TÍCH VÀ THIẾT KẾ HỆ THỐNG
  2.1. Khảo sát hệ thống (2.1.1. Bài toán nghiệp vụ, 2.1.2. Hệ thống tương tự, 2.1.3. Đối tượng sử dụng)
  2.2. Phân tích hệ thống
    2.2.1. Phân tích hiện trạng
    2.2.2. Danh sách tác nhân (Actor)
    2.2.3. Danh sách các use case
    2.2.4. Mô hình hệ thống (Use case model)
    2.2.5. Mô tả Use case
    2.2.6. Ma trận phân quyền chức năng
    2.2.7. Sơ đồ hoạt động (Activity diagram)
  2.3. Thiết kế hệ thống
    2.3.1. Thiết kế kiến trúc hệ thống
    2.3.2. Thuật toán (công nghệ tính cước vé, phân bổ doanh thu DTi)
CHƯƠNG III. XÂY DỰNG CSDL VÀ GIAO DIỆN DEMO
  3.1. Cơ sở dữ liệu
  3.2. Chi tiết các bảng (Chỉ các bảng P0)
  3.3. Demo giao diện Website
  3.4. Triển khai hệ thống (3.4.1. Yêu cầu phần cứng - phần mềm, 3.4.2. Test case, 3.4.3. Hướng dẫn cài đặt)
CHƯƠNG IV. KẾT LUẬN VÀ TÀI LIỆU THAM KHẢO
  4.1. Thời gian triển khai dự án
  4.2. Mức độ hoàn thành dự án
  4.3. Những khó khăn gặp phải và cách giải quyết
  4.4. Những bài học rút ra sau khi làm dự án
  4.5. Kế hoạch phát triển trong tương lai
  4.6. Tài liệu tham khảo
```

---

## 3. Quy trình viết tài liệu theo từng mục (Section-by-Section Workflow)

Khi người dùng yêu cầu viết tài liệu cho một mục cụ thể (ví dụ: *"Viết mục 2.2.3 Danh sách use case cho Module Thu của Tuấn Anh"* hoặc *"Viết mục 2.3.2 Thuật toán tính cước"*), Agent **BẮT BUỘC** thực hiện theo 5 bước:

### Bước 1: Khảo sát mục tiêu trong Google Docs
1. Lấy `DOC_ID` từ `GOOGLE_DOCS_REPORT_ID` trong `.env`.
2. Kiểm tra danh sách mục lục hiện tại:
   ```bash
   gdocs readonly toc $DOC_ID
   ```
3. Xác định chính xác:
   - **Tên Heading cần viết** (ví dụ: `2.2.3. Danh sách các use case`)
   - **Tên Heading kế tiếp** để xác định phạm vi kết thúc (ví dụ: `2.2.4. Mô hình hệ thống (Use case model)`).

### Bước 2: Thu thập thông tin từ Codebase & Nghiệp vụ (Trace Code)
Agent không được bịa số liệu hay tính năng. Phải tra cứu trực tiếp:
- **Phân công trách nhiệm:** `docs/report/00-phan-cong.md` (Tuấn Anh: Thu - Fare/Wallet/DTi Allocation; Bảo: Đo - Route/Stop/Ride/Fraud; Kiên: Chia & Duyệt - IAM/Settlement/Approval).
- **Quy tắc nghiệp vụ khóa (Locked Rules):** Tra cứu `AGENTS.md` (Giá vé buýt: 3.000 + 450đ/km, Metro: 8.000 + 850đ/km; Vé lượt tiền mặt làm tròn 1.000đ; Miễn phí Vành đai 1; Hold & Release cước buýt; DTi tỷ lệ 216.585 + 83.415 = 300.000; Maker không được duyệt run của mình).
- **Cơ sở dữ liệu (P0 Scope):** `docs/database/00-danh-gia-va-pham-vi.md` và các file `docs/database/*.md`. Chỉ mô tả các bảng thuộc phạm vi P0.
- **Mã nguồn thực tế Backend:**
  - `server/src/main/java/vn/unipass/controller/`: Danh sách REST API, Request/Response DTO.
  - `server/src/main/java/vn/unipass/service/impl/`: Logic xử lý nghiệp vụ, giao dịch.
  - `server/src/main/java/vn/unipass/service/calculator/`: Các công thức tính toán độc lập (`FareCalculator`, `PassAllocationCalculator`,...).
  - `server/src/main/java/vn/unipass/entity/` & `repository/`: Các bảng và phương thức truy vấn JPA.
- **Mã nguồn thực tế Frontend:**
  - `frontend/src/app/`: Giao diện các trang hành khách, nhân viên vận hành, quản trị viên.
- **Kiểm thử thực tế:** `TEST.md`, các lớp kiểm thử JUnit 5 trong `server/src/test/`.

### Bước 3: Soạn thảo nội dung chuẩn Đồ án tốt nghiệp
- **Văn phong:** Tiếng Việt học thuật, chuẩn mực, ngắn gọn, súc tích.
- **Tính chính xác:** Nêu rõ tên class, hàm, bảng CSDL, endpoint API khi mô tả kỹ thuật (ví dụ: `HoldFareService.holdFareUntilEndOfRoute`, bảng `tblFareHold`).
- **Bảng biểu & Sơ đồ:** Trình bày dạng bảng Markdown rõ ràng. Với biểu đồ luồng hoặc quan hệ (Sequence/Class/Activity), dùng cú pháp text hoặc Mermaid mô tả chi tiết các bước.
- **Không đoán mò:** Nếu nghiệp vụ chưa có trong code hoặc database doc, ghi rõ vào bảng câu hỏi mở, không tự bịa thông số.

### Bước 4: Chèn nội dung vào đúng mục trong Google Docs (KHÔNG phá vỡ mục lục)
> [!CAUTION]
> **TUYỆT ĐỐI KHÔNG** sử dụng `gdocs mutate import-md --update <DOC_ID>` vì lệnh này sẽ xóa toàn bộ tài liệu và ghi đè làm mất mục lục cùng bài làm của các thành viên khác!

Thực hiện cập nhật nhắm mục tiêu:
1. Chuẩn bị file JSON thao tác chèn nội dung `rich-text` hoặc file cập nhật:
   ```bash
   gdocs mutate batch $DOC_ID -f /tmp/section_content.json --after "<HEADING_CAN_VIET>" --before "<HEADING_KE_TIEP>"
   ```
   *(hoặc sử dụng `gdocs mutate append` / `gdocs mutate sed` tùy theo vị trí cụ thể).*
2. Đồng thời cập nhật hoặc tạo file bản sao cục bộ tương ứng trong `docs/report/` hoặc `docs/overview/` để lưu trong Git.

### Bước 5: Trả về link trực tiếp tới Heading vừa viết
Sử dụng lệnh:
```bash
gdocs readonly get-url $DOC_ID --heading "<TÊN_HEADING>"
```
Trả về link markdown có thể click trực tiếp cho người dùng mở ngay trên trình duyệt (ví dụ: `https://docs.google.com/document/d/.../edit#heading=...`).

---

## 4. Tham khảo bổ sung

| Thành phần | Đường dẫn |
|---|---|
| Master Template | `docs/overview/template.md` |
| Bảng phân công thành viên | `docs/report/00-phan-cong.md` |
| Bảng CSDL P0 | `docs/database/00-danh-gia-va-pham-vi.md` |
| Quy tắc nghiệp vụ bắt buộc | `AGENTS.md` |
| Google Docs CLI Skill | `C:\Users\ADMIN\.gemini\config\plugins\gdocs\skills\gdocs\SKILL.md` |
