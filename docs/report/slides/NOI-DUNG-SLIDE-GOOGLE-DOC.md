# UniPass — Nội dung 17 slide tóm tắt báo cáo bảo vệ

Dùng để dán vào Google Slides / Google Docs (một slide = một mục `---`). Ảnh UI: thư mục `images/`. File PowerPoint: `UniPass-tom-tat-bao-ve.pptx`.

**Lưu ý:** Điền **họ tên đầy đủ** (3 SV, GVHD) ở slide 1 trước khi gửi phản biện. Thời lượng trình bày: **10–12 phút**.

---

## Slide 1 — Bìa

**Học viện Công nghệ Bưu chính Viễn thông**  
**Khoa Công nghệ Thông tin**

**ĐỀ TÀI:** Xây dựng hệ thống vé theo tài khoản liên thông và bù trừ doanh thu cho giao thông công cộng Hà Nội (**UniPass**)

- Sinh viên: Nguyễn Tuấn Anh · Phan Minh Bảo · [Họ tên thành viên thứ 3]
- GVHD: [Họ tên]
- Đơn vị công tác: [nếu có]

---

## Slide 2 — Cấu trúc đề tài

| Chương | Nội dung chính |
|--------|----------------|
| I | Cơ sở lý thuyết: bài toán, mục tiêu, phạm vi, công nghệ |
| II | Phân tích & thiết kế: use case, tuần tự, CSDL (Thu – Đo – Chia & Duyệt) |
| III | Cài đặt: Spring Boot, Next.js, Expo, Docker Compose |
| IV | Kiểm thử & triển khai demo |
| V | Kết luận, hạn chế, hướng phát triển |

**Thuận lợi:** QĐ 3316 và quy trình Trung tâm QL&ĐH GT — đối chiếu được từng con số.  
**Khó khăn:** văn bản/quy trình đổi giữa chừng → nhóm ghi câu trả lời vào tài liệu, không tự đoán.

---

## Slide 3 — Lý do chọn đề tài

- Vé đa phương thức buýt trợ giá + metro 2A, 3.1 từ **01/09/2026** (QĐ 3316/QĐ-UBND).
- Bốn bài toán: **định danh** (một tài khoản — một thẻ đang dùng; QR 30 giây), **tính cước** đúng công thức, **miễn giảm**, **bù trừ DTi**.
- Chọn mô hình **vé theo tài khoản (ABT)** phù hợp triển khai thực tế và khóa luận có số liệu kiểm chứng.

---

## Slide 4 — Mục tiêu & kiểm chứng

**Mục tiêu:** demo end-to-end — đăng ký, mua vé/nạp ví, quẹt thẻ, chia DTi, **duyệt hai cấp**.

**Tiêu chí số (không làm tròn lại):**

| Tình huống | Kết quả |
|------------|---------|
| Metro 2A ga 1 → 2 | **8.595 đ** |
| Metro 2A ga 1 → 12 | **18.625 đ** |
| Buýt tiền mặt 1 km | **4.000 đ** |
| Chia vé 300.000 đ (trọng số đã chốt) | **216.585 + 83.415** |

---

## Slide 5 — Kiến trúc (Hình 4.1)

*[Chèn ảnh: `docs/specs/architecture/uc/img/pkg-01-kien-truc.png`]*

- **Next.js:** hành khách, cổng, vận hành  
- **Spring Boot:** một nơi duy nhất tính giá, tạm giữ–hoàn, DTi  
- **PostgreSQL** + Redis (tín hiệu thông báo)

---

## Slide 6 — Ba phân hệ dòng tiền

```
THU → ĐO → PHÂN BỔ DTi → KỲ, SAO KÊ, DUYỆT
```

- **Thu:** ví, vé, thẻ/QR, phân bổ vé thời gian  
- **Đo:** tuyến–điểm dừng, quẹt & chuyến đi, xác minh ưu đãi  
- **Chia & Duyệt:** OTP, RBAC, kỳ bù trừ, sao kê, duyệt Trung tâm → Sở GTVT

---

## Slide 7 — Chương II: Phân hệ Thu

- Tra giá lượt; mua/hủy vé ngày–tuần–tháng; nạp ví; sổ cái **chỉ ghi thêm**.
- Buýt điện tử: **tạm giữ** đến cuối tuyến, **hoàn** phần thừa khi xuống.
- Metro ví PAYG: vào ga kiểm tra số dư; **ra ga trừ một lần** theo cặp ga.
- Phân bổ DTi: tổng dòng = đúng giá vé.

---

## Slide 8 — Chương II: Phân hệ Đo

*[Chèn ảnh: `docs/report/diagrams/bao-gen/Hinh-2.21_usecase_tong-quan-do.png`]*

- Mạng lưới & lịch chạy; hồ sơ & miễn giảm; quẹt lên/xuống.
- Miễn Vành đai 1 (quy tắc đã chốt: cả điểm lên và xuống trong Ring 1).
- Lịch sử chuyến, tra cứu tuyến, **gợi ý hành trình** (số tiền vẫn do máy chủ).

---

## Slide 9 — Chương II: Chốt kỳ & duyệt

- Kỳ bù trừ theo tháng; sao kê từng nhà vận hành.
- **Hai cấp duyệt**; người lập **không** tự duyệt kỳ của mình.
- Thông báo in-app + email (PostgreSQL, Redis SSE).
- *Chưa xây dựng:* chi trả Kho bạc, tiền mặt thu hộ trong kỳ — đã thiết kế.

---

## Slide 10 — Công nghệ

| Tầng | Công nghệ |
|------|-----------|
| Dữ liệu | PostgreSQL 16, Flyway; Redis |
| API | Spring Boot 3.4, Java 21 |
| Web | Next.js 16, Ant Design 6, i18n vi/en |
| Mobile | Expo (hành khách) |
| Demo | Docker Compose |

---

## Slide 11 — UI: Trang chủ & QR

*[Chèn: `images/ui-home.png`]*

Mã QR đi xe làm mới **30 giây**; lối vào mua vé liên thông.

---

## Slide 12 — UI: Ví

*[Chèn: `images/ui-wallet.png`]*

Số dư, khoản tạm giữ (buýt), lịch sử giao dịch.

---

## Slide 13 — UI: Chuyến đi

*[Chèn: `images/ui-trips.png`]*

Lịch sử, lọc, gợi ý hành trình — **không tính cước trên trình duyệt**.

---

## Slide 14 — UI: Bù trừ (nhân viên)

*[Chèn: `images/ui-clearing.png`]*

Màn **/settlement**: danh sách kỳ, sao kê, luồng duyệt.

---

## Slide 15 — Kết quả đạt được

- Bốn mục tiêu dòng tiền chạy được trên **dữ liệu mẫu** và cổng thanh toán thử.
- Đúng các **số bắt buộc** trong bảng kiểm chứng.
- Thiết kế ~91 bảng; hiện thực **P0 (~39 bảng)** đến 20/11/2026.

---

## Slide 16 — Khó khăn, bài học, đề xuất

- **Khó:** thiết kế ban đầu lệch quy trình thực tế; metro không giữ cước lúc vào ga; đổi tên cơ quan duyệt.
- **Bài học:** hỏi khi văn bản mâu thuẫn; **một công thức — một backend**; đổi CSDL có nhật ký.
- **Đề xuất:** đóng chuyến quên quẹt; tiền mặt trong kỳ; Kho bạc; khiếu nại & báo cáo; trợ lý hội thoại (guardrail không ghi tiền).

---

## Slide 17 — Kết luận & cảm ơn

**Kết luận:** UniPass chứng minh khả thi vé liên thông Hà Nội ở mức demo — đúng cước, đo chuyến, chia DTi, duyệt hai cấp.

**Xin trân trọng cảm ơn** Hội đồng, GVHD và nhóm thực hiện!

*Tóm tắt trình bày: 10–12 phút.*