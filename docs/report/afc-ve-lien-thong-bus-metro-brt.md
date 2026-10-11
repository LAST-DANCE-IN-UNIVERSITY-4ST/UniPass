# Hệ thống AFC trong vé liên thông Bus - Metro - BRT

Ngày tổng hợp: 11/10/2026. Mỗi ý có nguồn ở cột bên phải. Nội dung được diễn đạt lại, không sao chép nguyên văn. Các link đã được kiểm tra mở được vào ngày tổng hợp (trừ một link có ghi chú ở mục 8).

## 1. AFC là gì

| Nội dung | Nguồn |
|---|---|
| AFC (Automatic Fare Collection) là hệ thống tự động hóa các khâu bán vé, soát vé, tính cước, nạp tiền, thống kê và quản lý. | [IGI Global](https://igi-global.com/article/management-of-new-automatic-ticket-vending-machine-system-in-urban-rail-transit/344796) |
| So với vé giấy, AFC khắc phục các nhược điểm: chậm, lỗ hổng tài chính, sai sót nhiều, tốn nhân công; đồng thời hạn chế vé giả và sơ suất của nhân viên. | [IGI Global](https://igi-global.com/article/management-of-new-automatic-ticket-vending-machine-system-in-urban-rail-transit/344796) |
| Với BRT, thu vé tự động ngoài xe giúp giảm thời gian lên xe, bổ sung giá vé mới nhanh, giảm thất thoát doanh thu, cung cấp dữ liệu để tối ưu hệ thống và hỗ trợ vé liên thông nhiều loại hình. | [ITDP BRT Planning Guide](https://brtguide.itdp.org/branch/master/guide/technology/fare-collection) |

## 2. Kiến trúc hệ thống (5 tầng)
https://hanoimoi.vn/ha-noi-ban-hanh-tieu-chuan-ky-thuat-he-thong-thu-soat-ve-tu-dong-lien-thong-672189.html

| Tầng | Nội dung | Nguồn |
|---|---|---|
| 0. Phương tiện thanh toán | Thẻ từ, thẻ thông minh, vé trên điện thoại; có thể thêm sinh trắc học (khuôn mặt, vân tay) làm yếu tố xác thực bổ sung.
| 1. Thiết bị đầu cuối | Máy bán vé tự động (trên đường, trên xe, tại ga), máy tại quầy vé, cổng soát vé; hệ thống nâng cao có camera nhận diện khuôn mặt hoặc quét vân tay tại cổng.
| 2. Thiết bị tại ga/depot | Tổng hợp dữ liệu vận hành và truyền qua mạng viễn thông về hệ thống trung tâm.
| 3. Back-office | Máy chủ và phần mềm xử lý dữ liệu: thay đổi giá vé và sản phẩm vé, chặn thẻ mất/bị đánh cắp, lập báo cáo vận hành, tài chính và hành trình.
| 4. Trung tâm bù trừ (CCH) | Trong môi trường nhiều nhà vận hành, CCH phân bổ doanh thu và đối soát giữa các bên theo thỏa thuận đã định; việc bù trừ thường được quyết toán định kỳ qua hệ thống ngân hàng.

## 3. Quy trình khi hành khách đi liên thông
https://transerco.com.vn/vi/tin-buyt/trien-khai-ve-dien-tu-lien-thong-doi-voi-toan-bo-he-thong-vthkcc-bang-xe-buyt-co-tro-gia-tu-ngay-2562026.html

Mục 2.2 trong bài báo của UTC 

| Bước | Nội dung | Nguồn |
|---|---|---|
| 1. Nhận diện | Đầu đọc nhận diện phương tiện thanh toán khi hành khách chạm thẻ trên xe buýt hoặc tại ga metro; thông tin được thu và truyền đến thiết bị. | [UTC 05/2026](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989) |
| 2. Thu thập dữ liệu | Dữ liệu từ đầu đọc của các loại hình vận tải được gửi về hệ thống thu thập. | [UTC 05/2026](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989) |
| 3. Truyền và bù trừ | Dữ liệu được chuyển đến hệ thống thanh toán và bù trừ tập trung để xử lý, tích hợp. | [UTC 05/2026](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989) |
| 4. Chia doanh thu | Doanh thu được phân bổ cho nhà vận hành, tổ chức tài chính, nhà mạng di động và các bên liên quan theo thỏa thuận. | [UTC 05/2026](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989) |
| 5. Đồng bộ danh sách thẻ | Các tổ chức cập nhật cho trung tâm bù trừ thông tin thẻ hợp lệ và không hợp lệ. | [UTC 05/2026](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989) |

## 4. Điều kiện để vé liên thông hoạt động

| Nội dung | Nguồn |
|---|---|
| Hà Nội từng chưa liên thông được vì AFC của từng loại hình do nhiều nhà thầu xây dựng, dùng công nghệ thẻ vé khác nhau và không có chuẩn dữ liệu chung. | [VietTimes, 06/03/2023](https://viettimes.vn/ha-noi-the-ve-lien-thong-di-tau-dien-xe-buyt-se-duoc-thuc-hien-vao-nam-2024-post164715.html) |
| Cùng bài trên: dữ liệu các tuyến rời rạc, chưa có dữ liệu tập trung, chưa có trung tâm quản trị hệ thống vé nên chưa thể triển khai vé điện tử liên thông. | [VietTimes, 06/03/2023](https://viettimes.vn/ha-noi-the-ve-lien-thong-di-tau-dien-xe-buyt-se-duoc-thuc-hien-vao-nam-2024-post164715.html) |
| Thẻ vé điện tử chia hai vùng dữ liệu: vùng dùng chung cho AFC liên thông và vùng riêng của từng công ty vận hành. | [Báo Đầu tư, 08/12/2018](https://baodautu.vn/ha-noi-se-ap-dung-the-ve-dien-tu-lien-thong-trong-giao-thong-cong-cong-d92234.html) |
| Tại thời điểm 2018, các dự án đường sắt đô thị dùng tiêu chuẩn thẻ khác nhau (tuyến 1 và 2A theo JIS X6319-4 của Nhật; tuyến 2 theo ISO 14443), là lý do cần chuẩn liên thông. | [Báo Đầu tư, 08/12/2018](https://baodautu.vn/ha-noi-se-ap-dung-the-ve-dien-tu-lien-thong-trong-giao-thong-cong-cong-d92234.html) |
| Chính sách vé theo dự án JICA: tính giá theo cự ly, dựa trên dữ liệu quẹt lên/vào và xuống/ra; giảm giá khi trung chuyển; lưu dữ liệu chuyến đi của từng hành khách để tối ưu mạng lưới. | [Báo Đầu tư, 08/12/2018](https://baodautu.vn/ha-noi-se-ap-dung-the-ve-dien-tu-lien-thong-trong-giao-thong-cong-cong-d92234.html) |
| Nên dùng chuẩn và đặc tả mở (bảo mật, mô hình dữ liệu, giao thức trao đổi), tránh hệ thống độc quyền không tương thích. | [UTC 05/2026](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989) |
| Chuyển tuyến miễn phí hoặc giảm giá trong một khung thời gian đòi hỏi các nhà vận hành phối hợp về phân bổ doanh thu, bù trừ và liên thông dữ liệu. | [UTC 05/2026](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989) |
| AFC cho phép tính giá theo quãng đường theo thời gian thực. Công thức tuyến tính: P = A + B × C (A là phí lên xe cố định, B là giá mỗi km, C là số km đã đi). | [UTC 05/2026](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989) |

## 5. Dữ liệu AFC tạo ra và lợi ích

| Nội dung | Nguồn |
|---|---|
| Dữ liệu vận hành: lượt lên/xuống từng điểm dừng, tải theo đoạn tuyến, thời gian xe đến/đi, tần suất chuyển tuyến. | [UTC 05/2026](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989) |
| Dữ liệu hành trình: phương thức đi, thời gian và chi phí trung bình, giờ vào/ra hệ thống, thời gian chuyển tuyến. | [UTC 05/2026](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989) |
| Dữ liệu về thẻ: số seri, loại thẻ, quy tắc tính giá, nhóm hành khách. | [UTC 05/2026](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989) |
| AFC giúp giảm thất thoát doanh thu, trốn vé và gian lận vé nhờ giao dịch được xử lý tự động, truy vết được. | [UTC 05/2026](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989) |
| Vé liên thông giúp giảm thời gian mua vé và soát vé, giảm nhân công trên xe, có số liệu thống kê nhu cầu đi lại để xây dựng kế hoạch vận hành. | [VietTimes, 06/03/2023](https://viettimes.vn/ha-noi-the-ve-lien-thong-di-tau-dien-xe-buyt-se-duoc-thuc-hien-vao-nam-2024-post164715.html) |

## 6. Thực tế triển khai tại Hà Nội (theo thời gian)

| Thời điểm | Nội dung | Nguồn |
|---|---|---|
| 2018 | Hà Nội đề xuất, JICA tài trợ dự án hỗ trợ phát triển hệ thống thẻ vé điện tử liên thông; vé điện tử bước đầu triển khai trên tuyến BRT 01. | [Báo Đầu tư](https://baodautu.vn/ha-noi-se-ap-dung-the-ve-dien-tu-lien-thong-trong-giao-thong-cong-cong-d92234.html) |
| 2023 | Vé điện tử mới áp dụng cho metro Cát Linh - Hà Đông và thí điểm 9 tuyến xe buýt điện; kế hoạch vé liên thông năm 2019 đã bị lùi nhiều lần. | [VietTimes](https://viettimes.vn/ha-noi-the-ve-lien-thong-di-tau-dien-xe-buyt-se-duoc-thuc-hien-vao-nam-2024-post164715.html) |
| 11/2023 - 4/2024 | Vé điện tử thí điểm trên 25 tuyến buýt từ cuối 11/2023; từ 4/2024 có ứng dụng với vé ảo dùng mã QR động cho vé tháng và vé miễn phí. | [UTC 05/2026](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989) |
| 2025 - 2030 | UBND Hà Nội duyệt hệ thống vé điện tử liên thông theo hình thức thuê dịch vụ CNTT (thiết bị trên xe, thiết bị cầm tay, máy chủ trung tâm, phần mềm); triển khai toàn mạng buýt năm 2025, tích hợp đường sắt đô thị và các dịch vụ khác năm 2026; hết thời gian thuê, thiết bị, dữ liệu, quyền dùng phần mềm chuyển giao cho thành phố. | [UTC 05/2026](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989) |
| 07/2025 | Phương án giá do Tramoc công bố: vé liên thông giảm 40% so với tổng vé đơn phương thức khi đi buýt và 2 tuyến đường sắt, giảm 10% khi đi buýt và 1 tuyến; ví dụ vé tháng 560.000 đồng còn 500.000 đồng; vé lượt buýt tính theo cự ly, từ 4.350 đến 32.000 đồng cho 3 - 64 km; giảm 3,5 - 6% khi mua 2 - 12 tháng. Đây là phương án công bố tháng 7/2025, mức giá thực tế cần đối chiếu lại. | [Báo Văn hóa](https://baovanhoa.vn/doi-song/gia-ve-luot-xe-buyt-cua-ha-noi-se-duoc-tinh-theo-cu-ly-di-chuyen-150135.html) |
| 12/2025 | Hiện trạng metro: AFC tuyến 2A và 3.1 chạy trên hai nền tảng độc lập, hạ tầng cáp quang và máy chủ đặt riêng tại từng depot; cả hai chỉ hỗ trợ mua vé bằng tiền mặt; phần mềm và cách tính thời gian sử dụng vé khác nhau nên không bán được vé liên tuyến. Tuyến 2A có 142 cổng soát vé, 28 máy bán vé; tuyến 3.1 có 80 cổng, 16 máy. | [Báo SGGP, 05/12/2025](https://www.sggp.org.vn/ba-giai-phap-nang-cap-he-thong-ve-metro-ha-noi-post827072.html) |
| 12/2025 | Gói nâng cấp AFC của Hà Nội Metro: dùng CCCD gắn chip, VNeID, xác thực khuôn mặt tại cổng hoặc sinh trắc học trên ứng dụng; máy bán vé tích hợp camera xác thực CCCD/VNeID; hỗ trợ vé lượt (QR, quẹt qua cổng), vé tuần/tháng, vé miễn phí cho người cao tuổi, thẻ ngân hàng; số hóa quy trình và liên thông dữ liệu giữa các tuyến. | [Báo SGGP, 05/12/2025](https://www.sggp.org.vn/ba-giai-phap-nang-cap-he-thong-ve-metro-ha-noi-post827072.html) |
| 12/2025 | AFC mới tích hợp Trung tâm quản trị vé của Tramoc (FMC), ghi lịch sử di chuyển của khách dùng vé liên thông, đồng bộ chính sách giá, dải số seri và dữ liệu vé bán ra; đã bước đầu thử nghiệm khuôn mặt qua cổng, thanh toán EMV, soát vé QR, bán vé online. | [Bộ Xây dựng](https://moc.gov.vn/vn/tin-tuc/1305/90173/huong-toi-chuyen-doi-so-trong-cong-tac-van-hanh-va-bao-tri-he-thong-duong-sat-do-thi.aspx) (xem ghi chú mục 8) |
| 02/2026 | Hà Nội có hệ thống soát vé điện tử thống nhất cho metro 2A và 3, dùng chung QR, CCCD, thẻ ngân hàng; mức độ liên thông ở backend (bù trừ doanh thu, phối hợp chính sách giá) chưa được ghi nhận rõ. | [UTC 05/2026](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989) |
| 25/06/2026 | Theo Tramoc, hệ thống thẻ vé điện tử liên thông đa phương thức chính thức vận hành. Tramoc có nền tảng chung (Trung tâm Quản trị FMC) để lập thời gian biểu, giám sát vận hành và phê duyệt lệnh vận chuyển của các đơn vị vận tải. | [Báo Nông nghiệp và Môi trường](https://nongnghiepmoitruong.vn/ha-noi-van-hanh-he-thong-the-ve-dien-tu-lien-thong-da-phuong-thuc-d817895.html) |
| 25/06/2026 | Quy trình nghiệm thu giữa Tramoc và đơn vị vận tải thực hiện điện tử, chu kỳ rút từ mỗi tháng một lần xuống hằng ngày; toàn bộ chuỗi nghiệp vụ từ lập kế hoạch, phát hành vé, giao lệnh đến đối soát doanh thu xử lý trên một hệ thống. | [Báo Nông nghiệp và Môi trường](https://nongnghiepmoitruong.vn/ha-noi-van-hanh-he-thong-the-ve-dien-tu-lien-thong-da-phuong-thuc-d817895.html) |
| 25/06/2026 | Phương tiện thanh toán gồm thẻ giao thông, thẻ ảo, thẻ ngân hàng, mã QR của ví điện tử; hành khách trên 60 tuổi chạm CCCD để hệ thống nhận diện. | [Báo Nông nghiệp và Môi trường](https://nongnghiepmoitruong.vn/ha-noi-van-hanh-he-thong-the-ve-dien-tu-lien-thong-da-phuong-thuc-d817895.html) |
| 25/06/2026 | Vé lượt tính theo quãng đường thực tế: quẹt thẻ khi lên, hệ thống tạm tính cước từ điểm lên đến hết tuyến; quẹt thẻ khi xuống, hệ thống tính lại và hoàn phần chênh lệch ngay lúc kết thúc hành trình. Hệ thống tự tính cự ly trong vành đai 1 để miễn phí theo nghị quyết HĐND từ 1/7/2026 đến 30/6/2027. | [Báo Nông nghiệp và Môi trường](https://nongnghiepmoitruong.vn/ha-noi-van-hanh-he-thong-the-ve-dien-tu-lien-thong-da-phuong-thuc-d817895.html) |
| 25/06/2026 | Giai đoạn tiếp theo, hệ thống sẽ mở rộng kết nối với metro, xe đạp công cộng, taxi, xe công nghệ, đường sắt, hàng không. | [Báo Nông nghiệp và Môi trường](https://nongnghiepmoitruong.vn/ha-noi-van-hanh-he-thong-the-ve-dien-tu-lien-thong-da-phuong-thuc-d817895.html) |
| 26/08/2026 | Đoàn giám sát HĐND ghi nhận hệ thống thẻ vé các tuyến metro vẫn độc lập, chưa liên thông liên tiếp do dùng nguồn vốn ODA khác nhau; Hanoi Metro đã tích hợp AFC thế hệ mới, liên thông dữ liệu dân cư VNeID. | [Báo Đại biểu Nhân dân](https://daibieunhandan.vn/dong-bo-cong-nghe-ve-va-ket-noi-de-phat-trien-duong-sat-do-thi-thu-do-10428704.html) |
| 26/08/2026 | Hanoi Metro kiến nghị thành phố chấp thuận chủ trương và bố trí nguồn lực cho hệ thống thẻ vé liên thông dùng chung toàn mạng đường sắt đô thị, giao Hanoi Metro làm đầu mối quản lý, vận hành. | [Báo Đại biểu Nhân dân](https://daibieunhandan.vn/dong-bo-cong-nghe-ve-va-ket-noi-de-phat-trien-duong-sat-do-thi-thu-do-10428704.html) |

## 7. Điểm cần lưu ý khi dùng thông tin

| Vấn đề | Giải thích | Nguồn |
|---|---|---|
| Mức độ liên thông metro với buýt | Bài ngày 24/06/2026 mở đầu nói hệ thống vận hành trên toàn mạng lưới giao thông công cộng, nhưng cũng nêu kết nối với metro là giai đoạn tiếp theo. Bài ngày 26/08/2026 vẫn ghi nhận các tuyến metro có hệ thống vé độc lập. Nên kiểm tra thêm thông báo mới nhất của Tramoc và Hanoi Metro. | [Báo Nông nghiệp và Môi trường](https://nongnghiepmoitruong.vn/ha-noi-van-hanh-he-thong-the-ve-dien-tu-lien-thong-da-phuong-thuc-d817895.html), [Báo Đại biểu Nhân dân](https://daibieunhandan.vn/dong-bo-cong-nghe-ve-va-ket-noi-de-phat-trien-duong-sat-do-thi-thu-do-10428704.html) |
| Backend liên thông | Bài nghiên cứu UTC nêu việc liên thông bù trừ doanh thu và phối hợp chính sách giá chưa được ghi nhận rõ. | [UTC 05/2026](https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989) |
| Bài cũ | Báo Đầu tư (2018) và VietTimes (2023) là bối cảnh lịch sử, không phản ánh hiện trạng 2026. | [Báo Đầu tư](https://baodautu.vn/ha-noi-se-ap-dung-the-ve-dien-tu-lien-thong-trong-giao-thong-cong-cong-d92234.html), [VietTimes](https://viettimes.vn/ha-noi-the-ve-lien-thong-di-tau-dien-xe-buyt-se-duoc-thuc-hien-vao-nam-2024-post164715.html) |
| Mức giá | Mức giảm giá và giá vé lượt là phương án công bố 07/2025, cần đối chiếu với biểu giá đang áp dụng. | [Báo Văn hóa](https://baovanhoa.vn/doi-song/gia-ve-luot-xe-buyt-cua-ha-noi-se-duoc-tinh-theo-cu-ly-di-chuyen-150135.html) |

## 8. Danh mục nguồn và kết quả kiểm tra link

| STT | Nguồn | Ngày đăng | Link | Kết quả kiểm tra 11/10/2026 |
|---|---|---|---|---|
| 1 | UTC - Tạp chí KHGTVT, tập 77, số 4 | 15/05/2026 | https://tcsj.utc.edu.vn/index.php/tcgtvt/article/view/2989 | Mở được |
| 2 | IGI Global - Management of New Automatic Ticket Vending Machine System in Urban Rail Transit | 2024 | https://igi-global.com/article/management-of-new-automatic-ticket-vending-machine-system-in-urban-rail-transit/344796 | Mở được |
| 3 | ITDP - BRT Planning Guide, mục 19.3 Fare Collection | Không ghi | https://brtguide.itdp.org/branch/master/guide/technology/fare-collection | Mở được |
| 4 | Allied Market Research - Automated Fare Collection System for Seamless Transit Transactions | 01/05/2016 | https://blog.alliedmarketresearch.com/automated-fare-collection-system-for-seamless-transit-transactions-287 | Mở được |
| 5 | Báo Đầu tư - Hà Nội sẽ áp dụng thẻ vé điện tử liên thông | 08/12/2018 | https://baodautu.vn/ha-noi-se-ap-dung-the-ve-dien-tu-lien-thong-trong-giao-thong-cong-cong-d92234.html | Mở được |
| 6 | VietTimes - Thẻ vé liên thông sẽ được thực hiện vào năm 2024 | 06/03/2023 | https://viettimes.vn/ha-noi-the-ve-lien-thong-di-tau-dien-xe-buyt-se-duoc-thuc-hien-vao-nam-2024-post164715.html | Mở được |
| 7 | Báo Văn hóa - Giá vé lượt xe buýt tính theo cự ly | 07/07/2025 | https://baovanhoa.vn/doi-song/gia-ve-luot-xe-buyt-cua-ha-noi-se-duoc-tinh-theo-cu-ly-di-chuyen-150135.html | Mở được |
| 8 | Báo SGGP - Ba giải pháp nâng cấp hệ thống vé metro Hà Nội | 05/12/2025 | https://www.sggp.org.vn/ba-giai-phap-nang-cap-he-thong-ve-metro-ha-noi-post827072.html | Mở được |
| 9 | Báo Nông nghiệp và Môi trường - Hà Nội vận hành hệ thống thẻ vé điện tử liên thông đa phương thức | 24/06/2026 | https://nongnghiepmoitruong.vn/ha-noi-van-hanh-he-thong-the-ve-dien-tu-lien-thong-da-phuong-thuc-d817895.html | Mở được |
| 10 | Báo Đại biểu Nhân dân - Đồng bộ công nghệ, vé và kết nối để phát triển đường sắt đô thị Thủ đô | 26/08/2026 | https://daibieunhandan.vn/dong-bo-cong-nghe-ve-va-ket-noi-de-phat-trien-duong-sat-do-thi-thu-do-10428704.html | Mở được |
| 11 | Bộ Xây dựng - Hướng tới chuyển đổi số trong công tác vận hành và bảo trì hệ thống đường sắt đô thị | 07/12/2025 | https://moc.gov.vn/vn/tin-tuc/1305/90173/huong-toi-chuyen-doi-so-trong-cong-tac-van-hanh-va-bao-tri-he-thong-duong-sat-do-thi.aspx | Trang chặn công cụ truy cập tự động nên chưa mở được để xác nhận. Link có trong kết quả tìm kiếm; vui lòng mở bằng trình duyệt. Phần nội dung chung (hai nền tảng độc lập, CCCD/VNeID/khuôn mặt, ghi lịch sử di chuyển) đã đối chiếu với nguồn số 8. Riêng chi tiết tích hợp FMC và thử nghiệm EMV/QR/bán vé online chỉ dựa trên trích đoạn của trang này. |
