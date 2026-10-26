# Specs

Mỗi phần dưới đây là một SRS theo dàn ý ISO/IEC/IEEE 29148:2018, viết tắt cho đồ án. Kiến trúc một trang theo arc42 rút gọn. Quyết định ghi theo ADR ngắn.

Đã xem trước khi viết, và không chép kho về repo:

| Nguồn | Vì sao chọn |
|---|---|
| [ISO/IEC/IEEE 29148:2018](https://www.iso.org/standard/72089.html) | Chuẩn quốc tế cho đặc tả yêu cầu phần mềm |
| [Dàn mục SRS công khai](https://github.com/bonellia/srs-ieee-latex) | Thấy thứ tự mục 1–5 |
| [arc42](https://arc42.org/overview), [kho mẫu](https://github.com/arc42/arc42-template) | Cách kể kiến trúc mà đội khác đọc được |
| [architecture-decision-record](https://github.com/architecture-decision-record/architecture-decision-record) | Cách ghi một quyết định: bối cảnh, lựa chọn, hệ quả |

Cột bảng vẫn ở [docs/database](../database/README.md). File spec không chép lại từng cột.

Việc từng task Jira vẫn nằm ở `.vibe/<mã>/`, không ghi đè lên đây.

## Cây thư mục

| Thư mục | Người | File |
|---|---|---|
| [template](template/srs.md) | Cả nhóm | Mẫu SRS và [mẫu ADR](template/adr.md) |
| [architecture](architecture/01-tong-quan.md) | Cả nhóm | Một trang kiến trúc, [công nghệ và demo](architecture/02-cong-nghe-va-demo.md), [giao diện giữa module](architecture/03-giao-dien-module.md), [ba ADR](architecture/adr/0001-pham-vi-p0.md) |
| [tuan-anh](tuan-anh/00-module-thu.md) | Tuấn Anh — module **Thu** và phân bổ DTi | [Giá](tuan-anh/srs-04-gia.md), [ví](tuan-anh/srs-05-vi.md), [bán vé](tuan-anh/srs-06-ban-ve.md), [gợi ý vé](tuan-anh/srs-10a-goi-y-ve.md), [phân bổ DTi](kien/srs-08-bu-tru.md) (UP-CLR-03..05, 09..11) |
| [bao](bao/00-module-do.md) | Bảo — module **Đo** | [Tuyến](bao/srs-02-mang-luoi.md), [hành khách](bao/srs-03-hanh-khach.md), [chuyến đi](bao/srs-07-chuyen-di.md), [cảnh báo gian lận](bao/srs-10b-canh-bao-gian-lan.md) |
| [kien](kien/00-module-chia.md) | Kiên — module **Chia & Duyệt** | [Đăng nhập](kien/srs-01-dang-nhap.md), [kỳ, sao kê, duyệt](kien/srs-08-bu-tru.md) (phần còn lại của UP-CLR) |
| [shared](shared/srs-09-khieu-nai.md) | Cả nhóm | Khiếu nại để giấy, [nền tảng](shared/srs-11-nen-tang.md) (khóa chống gửi trùng thuộc Tuấn Anh) |

Mỗi thư mục người có một file `00-module-*.md`. File đó nói module làm gì trong bài toán bù trừ, liệt kê SRS, bảng P0, giao diện, bài kiểm tra bắt buộc, lịch và câu hỏi còn mở. Phân công đổi ngày 11/10/2026: chia theo chuỗi Thu → Đo → Chia. Ngày 26/10/2026 phần bù trừ chia đôi giữa Tuấn Anh (phân bổ DTi) và Kiên (kỳ, sao kê, duyệt) để hai phần có khối lượng bằng nhau.

## Cách đọc một file

1. Mục 1 nói phần này để làm gì.
2. Bảng mục 3 là việc hệ thống phải làm. Mã không đổi khi sửa câu chữ.
3. Mục 4 là cách biết việc đó đúng.
4. Mục 5.1 còn trống là chưa được trả lời. Không code phần đó như thể đã chốt.

Trạng thái mọi SRS đang là `DRAFT`.
