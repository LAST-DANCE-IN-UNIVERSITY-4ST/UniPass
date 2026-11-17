# Căn cứ vé liên thông — QĐ 3316, QĐ 3553 và thông báo triển khai

Đọc ngày 08/10/2026 từ bản PDF trên cổng chính quyền Hà Nội và bài đăng trên trang Sở Xây dựng. Số tiền trong bảng lấy đúng ô của văn bản.

## Phạm vi bài toán

Chỉ vé đa phương thức liên thông cho người đi thường xuyên cả xe buýt và đường sắt đô thị (QĐ 3316, Phụ lục I mục 3.2.2, gạch thứ ba; giá ở Phụ lục IV):

- Vé ngày, vé tuần, vé tháng.
- Một vé dùng chung hai loại phương tiện.
- Không giới hạn số tuyến.
- Vé tháng có hạng phổ thông và hạng ưu tiên. Vé ngày và vé tuần một giá.

Ba sản phẩm seed: `MULTI_DAY` 50.000 đồng, `MULTI_WEEK` 200.000 đồng, `MULTI_MONTH` 500.000 đồng phổ thông / 250.000 đồng ưu tiên.

Văn bản còn nhiều loại vé khác. Các mục dưới ghi lại để đối chiếu, không đưa vào seed và không làm thêm sản phẩm: vé lượt, vé buýt một tuyến, vé buýt liên tuyến, vé metro một mình, vé dài hạn 2–12 tháng, vé tháng tập thể giảm 30%, vé miễn phí.

## 1. Ba nguồn

| Văn bản | Ngày | Việc nó làm | Nơi đọc |
|---|---|---|---|
| 3316/QĐ-UBND | 27/06/2025, hiệu lực từ ngày ký | Ban hành phương án vé liên thông và bốn phụ lục giá | [Cổng thông tin UBND Hà Nội](https://vanban.hanoi.gov.vn/van-ban/ve-viec-ban-hanh-phuong-an-ve-lien-thong-da-phuong-thuc-cho-he-thong-van-tai-hanh-khach-cong-con-220707), file `QD-3316-2025.pdf` |
| 3553/QĐ-UBND | 30/06/2025, hiệu lực từ ngày ký | Đính chính Điều 4 khoản 2 và mục 1 Phụ lục III của QĐ 3316 | [Trung tâm Phục vụ hành chính công Hà Nội](https://ttpvhcc.hanoi.gov.vn/van-ban-chi-dao-dieu-hanh/ve-viec-dinh-chinh-noi-dung-tai-quyet-dinh-so-3316-qd-ubnd-ngay-27-6-2025-cua-ubnd-thanh-pho-ha--221406), file `QĐ-UBND-3553-2025.pdf` |
| Thông báo Trung tâm QL&ĐH GT | Đăng 17:11 28/08/2026 | Áp dụng vé điện tử liên thông từ 01/09/2026 | [Sở Xây dựng Hà Nội](https://soxaydung.hanoi.gov.vn/quan-ly-giao-thong-van-tai/thuc-hien-lien-thong-he-thong-ve-dien-tu-da-phuong-thuc-giao-thong-cong-cong-thanh-pho-ha-noi-2661260828171045134.htm) |

Người ký hai quyết định: Nguyễn Mạnh Quyền, Phó Chủ tịch UBND Thành phố.

QĐ 3316 là văn bản đã ban hành, số hiệu 3316/QĐ-UBND. Dòng đầu các phụ lục trong file PDF trên cổng vẫn để trống số quyết định. Phần quyết định (Điều 1 đến Điều 5) đã ghi đủ số và ngày. Giá nạp vào hệ thống gắn văn bản này ở trạng thái chính thức, không còn để `DRAFT` chỉ vì dòng đầu phụ lục trống.

QĐ 3553 giữ nguyên mọi nội dung khác của QĐ 3316. Chỉ hai chỗ dưới đây đổi.

## 2. QĐ 3316 nói gì

### 2.1 Phạm vi

Giai đoạn đầu chỉ áp dụng cho vận tải hành khách công cộng có trợ giá: xe buýt và đường sắt đô thị (Phụ lục I, mục 1.2). Xe đạp công cộng và taxi được nêu là hướng nghiên cứu sau, chỉ quản lý, không ấn định giá.

Phương án áp dụng cho tổ chức và cá nhân tham gia vận tải này. Miễn, giảm giá vé theo Nghị quyết 07/2019/NQ-HĐND ngày 10/07/2019 cho đến khi có quy định khác (Phụ lục I, mục II).

### 2.2 Hai loại vé

Vé tính tiền có hai dạng (mục 3.1.1):

- Vé lượt: một hành khách, từ lúc lên đến lúc xuống. Giá = giá mở cửa + cự ly × giá 1 km. Vé lượt không định danh.
- Vé đồng hạng theo thời gian: vé ngày, vé tuần, vé tháng, vé dài hạn từ 2 đến 12 tháng. Một vé cho một hành khách. Thời hạn tính từ lần dùng đầu tiên: 1 ngày, 1 tuần, 30 ngày, hoặc nhiều tháng. Ngày lễ, Tết không được cộng thêm vào số ngày hiệu lực. Chỉ vé tháng và vé dài hạn mới giảm giá cho đối tượng ưu tiên.

Vé không tính tiền (mục 3.1.2) là vé định danh cho người được miễn theo nghị quyết của HĐND. Khoản này là doanh thu nhà nước trợ giá, gồm cả tiền vé và bảo hiểm hành khách. Hành khách chọn một trong ba cách: CCCD gắn chip, vé ảo, hoặc thẻ miễn phí vật lý do cơ quan quản lý phát hành. Thẻ vật lý này có phí phát hành.

### 2.3 Công thức vé lượt

Phụ lục I, mục 3.2.1:

Giá vé lượt = Giá mở cửa + Cự ly di chuyển × Giá 1 km.

| Phương thức | Giá mở cửa | Giá 1 km |
|---|---:|---:|
| Xe buýt | 3.000 | 450 |
| Đường sắt đô thị | 8.000 | 850 |

Sau khi thu soát vé tự động chạy đồng bộ, Sở Xây dựng xem dữ liệu đi lại rồi mới đề xuất sửa hai đơn giá này. Công thức hiện hành vẫn là hai số trên.

Thanh toán điện tử lấy cự ly từ điểm lên đến điểm xuống, kể cả phần lẻ kilômét. Thanh toán tiền mặt làm tròn lên hàng nghìn gần nhất.

Với xe buýt, chú thích [3] của Phụ lục II nói rõ tiền mặt lấy khoảng cách từ điểm lên đến cuối tuyến. Ô đã kiểm trong bảng minh họa:

| Cự ly đến cuối tuyến | Điện tử | Tiền mặt |
|---|---:|---:|
| 1 km | 3.450 | 4.000 |
| 6 km | 5.700 | 6.000 |
| 64 km | 31.800 | 32.000 |

Bảng 1–64 km trong Phụ lục II là bảng minh họa cho số km nguyên. Giá thật của từng chuyến vẫn tính bằng công thức, gồm cả km lẻ.

Với metro, Phụ lục III công bố giá từng cặp ga, không công bố giá “đến ga cuối” cho mọi chuyến. Ga 1 → ga 2 tuyến 2A: điện tử 8.595 đồng, tiền mặt 9.000 đồng. Ga 1 → ga 12: điện tử 18.625 đồng, tiền mặt 19.000 đồng. Tiền mặt metro trong phụ lục là cùng cặp ga, làm tròn lên nghìn. Câu “đến cuối tuyến” ở mục 3.2.1 được bảng xe buýt minh họa; bảng metro thì tính theo cặp ga.

### 2.4 Khi nào dùng vé nào

Mục 3.2.2:

- Đi không thường xuyên, cả buýt lẫn metro: trả vé lượt từng chuyến. Ngoài phạm vi bài toán.
- Đã có vé một phương thức, đột xuất sang phương thức kia: mua vé lượt phương thức đó. Ngoài phạm vi bài toán.
- Đi thường xuyên cả hai: mua vé ngày, vé tuần hoặc vé tháng đa phương thức, dùng chung hai loại phương tiện, không giới hạn số tuyến. Đây là phạm vi bài toán.

### 2.5 Đối tượng miễn và giảm theo Nghị quyết 07 và QĐ 5290

Nghị quyết 07/2019/NQ-HĐND ngày 10/07/2019, hiệu lực 20/07/2019, Điều 2 khoản 3. Cổng VBPL ghi nghị quyết hết hiệu lực một phần, nhưng không liệt kê điều nào hết. QĐ 3316 và QĐ 5290 vẫn viện nghị quyết này cho miễn, giảm giá vé.

| Điểm | Chính sách | Trong seed |
|---|---|---|
| b | Miễn vé: người có công, người khuyết tật, người cao tuổi, trẻ em dưới 6 tuổi, nhân khẩu thuộc hộ nghèo | `FREE_MERIT`, `FREE_DISABLED`, `FREE_ELDERLY`, `FREE_CHILD_UNDER6`, `FREE_POOR` |
| c | Hỗ trợ 50% giá vé tháng: học sinh, sinh viên, công nhân các khu công nghiệp | `PRIORITY_STUDENT`, `PRIORITY_IZ_WORKER` |
| d | Hỗ trợ 30% giá vé tháng tập thể cho cán bộ, nhân viên văn phòng ngoài khu công nghiệp | Ngoài phạm vi bài toán. Không seed |
| đ | Hỗ trợ 100% giá vé trong 15 ngày đầu khi một tuyến metro bắt đầu khai thác thương mại | Không phải một đối tượng hành khách thường xuyên. Chưa có dòng seed |

Nguồn tiền của phần miễn, giảm theo toàn văn Nghị quyết 07/2019 (người vận hành dán lại ngày 17/11/2026, UNI-90). Văn bản ghi: Điều 2 khoản 3 điểm a "Ngân sách Thành phố trợ giá"; điểm b "miễn tiền vé"; điểm c "Ngân sách Thành phố hỗ trợ 50% giá vé tháng"; Điều 7 khoản 4 "hàng năm, trình HĐND bố trí dự toán ngân sách để triển khai chính sách". Văn bản **không** ghi ngân sách chi trả cho nhà vận hành qua cơ chế nào (trả thẳng cho hành khách, cộng vào phần chia của nhà xe, hay thanh toán riêng cuối năm) và không có điều khoản hoàn tiền hay hiệu lực lùi. Vì vậy UniPass không suy ra từ văn bản này một luồng trợ giá cho vé `PRIORITY`: phần chênh được ngân sách chi trả nằm ngoài vé, "designed, not built" (xem `.vibe/UNI-90/SPECS.md` mục 4b, R14).

Hướng triển khai tiếp (17/11/2026, UNI-90, chưa làm trong đồ án này): hai nhóm chưa có trong danh mục miễn giảm. (1) Cán bộ, nhân viên văn phòng ngoài khu công nghiệp, hỗ trợ 30% vé tháng mua theo hình thức tập thể (NQ 07/2019 Điều 2 khoản 3 điểm d; QĐ 5290 Phụ lục mục b: từ 30 người, 100.000 đồng một tuyến, 200.000 đồng liên tuyến). Cần luồng mua theo tổ chức và một hạng giá thứ ba, tức đổi ràng buộc `CK_tblTicketPrice_Class`; chưa có nguồn giá cho vé liên thông. (2) Người có tài năng và thành viên gia đình, miễn 100% tiền vé (NQ 92/2026/NQ-HĐND, Quy định Điều 9 khoản 4), phải được Chủ tịch UBND Thành phố phê duyệt (Điều 4 khoản 4); thêm được như một nhóm `FREE` khi có quy định về giấy tờ chứng minh và thời hạn. Câu hỏi mở: `.vibe/UNI-90/SPECS.md` mục 4d (T1 đến T5).

QĐ 5290/QĐ-UBND ngày 09/10/2024, giá áp dụng từ 01/11/2024, phụ lục:

- Mục a, vé tháng ưu tiên, đúng danh sách hẹp hơn chữ "học sinh, sinh viên" của nghị quyết: học sinh phổ thông; sinh viên đại học, cao đẳng, trung học chuyên nghiệp, dạy nghề, không kể hệ vừa học vừa làm; công nhân khu công nghiệp. Một tuyến 70.000 đồng, liên tuyến 140.000 đồng.
- Mục b, vé tháng tập thể từ 30 người trở lên: một tuyến 100.000 đồng, liên tuyến 200.000 đồng. Dòng này không nhắc lại điều kiện "văn phòng, ngoài khu công nghiệp" của điểm d.
- Mục c, không ưu tiên: một tuyến 140.000 đồng, liên tuyến 280.000 đồng.
- Mục 3, miễn vé: người có công, người cao tuổi, người khuyết tật, trẻ em dưới 6 tuổi, nhân khẩu thuộc hộ nghèo.

Cả nghị quyết và QĐ 5290 đều ghi "người cao tuổi", không ghi "trên 60 tuổi". Seed lấy mốc từ đủ 60 tuổi. "Dưới 6 tuổi" nghĩa là chưa tròn 6 tuổi.

Chú thích [1] Phụ lục II của QĐ 3316 lặp lại đúng danh sách ưu tiên 50% của QĐ 5290 mục a. Vé ngày và vé tuần trong QĐ 3316 một giá cho mọi người. Cột ưu tiên chỉ có ở vé tháng và vé dài hạn.

### 2.6 Doanh thu vé miễn phí

Mục 3.3. Vé không tính tiền coi như vé tháng buýt liên tuyến, và lấy mức giá ưu tiên. Chỉ đếm thẻ thực tế được hệ thống ghi nhận đã dùng trong tháng, không đếm thẻ đã phát hành mà không đi.

Doanh thu một vé = (cự ly bình quân của người dùng thẻ miễn phí trong tháng / cự ly bình quân của người dùng vé tháng trong tháng) × giá vé tháng ưu tiên bình quân.

Tổng doanh thu = doanh thu một vé × số thẻ miễn phí thực tế dùng trong tháng.

QĐ không nói “người dùng vé tháng” gồm những nhóm nào. Câu này vẫn là [Q10].

### 2.7 Chia doanh thu vé liên thông

Mục 3.4:

- Vé lượt: giao thẳng cho tuyến của chuyến, gồm giá mở cửa và giá theo cự ly.
- Vé tháng buýt một tuyến và vé tháng đường sắt đô thị: giao thẳng cho tuyến đó.
- Vé ngày, vé tuần, vé tháng liên tuyến, vé tháng đa phương thức, vé dài hạn (gọi chung là vé cần phân bổ):

DTi = (aᵢ × giá mở cửa + bᵢ × giá 1 km) / tổng cùng loại trên mọi tuyến đã đi × giá vé cần phân bổ.

aᵢ là số lần lên xe trên tuyến i. bᵢ là tổng cự ly trên tuyến i. Giá mở cửa và giá 1 km lấy theo phương thức của tuyến đó. Nhiều hành khách mua cùng loại vé thì cộng DTi của từng người cho tuyến i.

### 2.8 Điều chỉnh giá về sau

Mục 4.1, sau khi đã có vé điện tử. Công thức không tự đổi giá đang bán.

ΔG = 0,5 × ΔCP + 0,5 × ΔTN + ΔML

- ΔG: tỷ lệ thay đổi giá vé.
- ΔCP: tỷ lệ thay đổi chi phí vận hành giữa năm gốc và năm tính.
- ΔTN: tỷ lệ thay đổi thu nhập bình quân tháng giữa hai năm đó.
- ΔML: tỷ lệ thay đổi chiều dài mạng buýt cộng metro. QĐ viết ΔML = (ln(Ltt) / ln(Lg) − 1) × 100%. Ltt là chiều dài năm tính, Lg là chiều dài năm gốc. Nếu mạng ngắn lại hoặc giữ nguyên thì ΔML = 0.

QĐ chỉ viết “× 100%” ở ΔML. ΔCP và ΔTN được gọi là tỷ lệ thay đổi nhưng không có dòng nhân 100. Ba số được cộng với nhau nên phải cùng một đơn vị. Bảng `tblFareAdjustmentRun` đang lưu cả ba ở dạng tỷ lệ (không nhân 100). Giữ cách đó cho đến khi có hướng dẫn đơn vị.

Mục 4.2: Sở Xây dựng theo dõi và báo cáo UBND khi cần điều chỉnh. Trong PDF, chữ “UBDN” là lỗi đánh máy của “UBND”.

### 2.9 Hiệu lực và giai đoạn chuyển tiếp

Điều 4 QĐ 3316, sau khi đã tính QĐ 3553:

1. QĐ 3316 có hiệu lực từ ngày ký, 27/06/2025.
2. QĐ 07/2021/QĐ-UBND ngày 04/06/2021 (giá tuyến 2A) và QĐ 4083/QĐ-UBND ngày 07/08/2024 (giá đoạn trên cao tuyến 3.1 Nhổn – Ga Hà Nội) hết hiệu lực từ 01/08/2025. Bản in đầu của QĐ 3316 ghi 01/07/2025. QĐ 3553 sửa thành 01/08/2025.
3. QĐ 5290/QĐ-UBND ngày 09/10/2024 (giá xe buýt có trợ giá) còn áp dụng đến khi hệ thống thu soát vé tự động được đưa vào thực hiện.
4. Giá vé liên thông đa phương thức (buýt và metro) áp dụng sau khi hệ thống đó được đưa vào thực hiện.

Điều 3 giao Sở Xây dựng, cùng Sở Tài chính, hướng dẫn Trung tâm QL&ĐH GT và các đơn vị vận hành về mức giá, loại vé, cách thanh toán. Sở Xây dựng phải có hướng dẫn riêng cho giai đoạn AFC chưa phủ hết mạng và giai đoạn đã phủ hết mạng.

Mọi mức giá trong bốn phụ lục đã gồm bảo hiểm thân thể hành khách và chi phí trung gian thanh toán nếu có (ghi chú cuối Phụ lục IV).

## 3. Giá thời gian sau đính chính

Đơn vị: đồng. Cột ghi “phổ thông / ưu tiên”. Vé ngày và vé tuần không tách hai hạng.

### 3.1 Xe buýt — Phụ lục II, QĐ 3316, không bị 3553 sửa

| Loại vé | Một tuyến | Liên tuyến |
|---|---:|---:|
| Ngày | 30.000 | 30.000 |
| Tuần | 120.000 | 120.000 |
| 01 tháng | 140.000 / 70.000 | 280.000 / 140.000 |
| 02 tháng | 270.000 / 135.000 | 550.000 / 270.000 |
| 03 tháng | 410.000 / 205.000 | 820.000 / 410.000 |
| 04 tháng | 535.000 / 270.000 | 1.075.000 / 535.000 |
| 05 tháng | 670.000 / 335.000 | 1.345.000 / 670.000 |
| 06 tháng | 805.000 / 400.000 | 1.615.000 / 805.000 |
| 07 tháng | 920.000 / 460.000 | 1.840.000 / 920.000 |
| 08 tháng | 1.050.000 / 525.000 | 2.105.000 / 1.050.000 |
| 09 tháng | 1.185.000 / 590.000 | 2.367.000 / 1.185.000 |
| 10 tháng | 1.315.000 / 660.000 | 2.630.000 / 1.315.000 |
| 11 tháng | 1.450.000 / 725.000 | 2.895.000 / 1.450.000 |
| 12 tháng | 1.580.000 / 790.000 | 3.158.000 / 1.580.000 |

### 3.2 Đường sắt đô thị — mục 1 Phụ lục III, lấy bản QĐ 3553

QĐ 3316 in vé 01 tháng metro là 200.000 / 100.000 và vé 12 tháng là 2.255.000 / 1.130.000. QĐ 3553 ghi đó là sơ suất khi soạn thảo, rồi thay cả bảng tháng và dài hạn. Vé ngày 40.000 và vé tuần 160.000 giữ nguyên. Lý do kèm theo: cần thời gian tuyên truyền và chuẩn bị trước khi áp giá metro mới.

| Loại vé | Phổ thông / ưu tiên |
|---|---:|
| Ngày | 40.000 |
| Tuần | 160.000 |
| 01 tháng | 280.000 / 140.000 |
| 02 tháng | 550.000 / 270.000 |
| 03 tháng | 820.000 / 410.000 |
| 04 tháng | 1.075.000 / 535.000 |
| 05 tháng | 1.345.000 / 670.000 |
| 06 tháng | 1.615.000 / 805.000 |
| 07 tháng | 1.840.000 / 920.000 |
| 08 tháng | 2.105.000 / 1.050.000 |
| 09 tháng | 2.367.000 / 1.185.000 |
| 10 tháng | 2.630.000 / 1.315.000 |
| 11 tháng | 2.895.000 / 1.450.000 |
| 12 tháng | 3.158.000 / 1.580.000 |

Bảng metro sau đính chính trùng từng ô với cột liên tuyến của xe buýt. Seed đường sắt đô thị lấy bảng này. Không còn dùng 200.000 / 100.000.

Vé 01 tháng ưu tiên đúng bằng một nửa giá phổ thông. Một số vé dài hạn không đúng một nửa vì đã làm tròn trong quyết định. Ví dụ buýt liên tuyến 02 tháng là 550.000 và 270.000. Seed chép ô trong bảng, không tự nhân 50% cho vé dài hạn.

### 3.3 Đa phương thức — Phụ lục IV, QĐ 3316, không bị 3553 sửa

Dùng chung buýt và metro, không giới hạn số tuyến.

| Loại vé | Phổ thông / ưu tiên |
|---|---:|
| Ngày | 50.000 |
| Tuần | 200.000 |
| 01 tháng | 500.000 / 250.000 |
| 02 tháng | 980.000 / 490.000 |
| 03 tháng | 1.470.000 / 735.000 |
| 04 tháng | 1.920.000 / 960.000 |
| 05 tháng | 2.400.000 / 1.200.000 |
| 06 tháng | 2.880.000 / 1.440.000 |
| 07 tháng | 3.290.000 / 1.645.000 |
| 08 tháng | 3.760.000 / 1.880.000 |
| 09 tháng | 4.230.000 / 2.115.000 |
| 10 tháng | 4.700.000 / 2.350.000 |
| 11 tháng | 5.170.000 / 2.585.000 |
| 12 tháng | 5.640.000 / 2.820.000 |

## 4. Giá lượt metro theo cặp ga

Phụ lục III, QĐ 3316. QĐ 3553 không sửa các bảng này. Đơn vị: đồng.

Tuyến 2A, chú thích [4]: Ga 1 Cát Linh, Ga 2 La Thành, Ga 3 Thái Hà, Ga 4 Láng, Ga 5 Thượng Đình, Ga 6 Vành Đai 3, Ga 7 Phùng Khoang, Ga 8 Văn Quán, Ga 9 Hà Đông, Ga 10 La Khê, Ga 11 Văn Khê, Ga 12 Yên Nghĩa.

Tuyến 3.1 trong điều khoản giá cũ gọi là Nhổn – Ga Hà Nội. Bảng ga của phụ lục dừng ở đoạn đang chạy: Ga 1 Nhổn, Ga 2 Minh Khai, Ga 3 Phú Diễn, Ga 4 Cầu Diễn, Ga 5 Lê Đức Thọ, Ga 6 Đại học Quốc Gia, Ga 7 Chùa Hà, Ga 8 Cầu Giấy. Thông báo ngày 28/08/2026 gọi tuyến này là Nhổn – Cầu Giấy.

### 4.1 Tuyến 2A, thanh toán điện tử

| Ga | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 0 | 8.595 | 9.360 | 10.295 | 11.315 | 12.250 | 13.440 | 14.375 | 15.480 | 16.500 | 17.690 | 18.625 |
| 2 | 8.595 | 0 | 8.765 | 9.700 | 10.720 | 11.655 | 12.845 | 13.780 | 14.885 | 15.905 | 17.095 | 18.030 |
| 3 | 9.360 | 8.765 | 0 | 8.935 | 9.955 | 10.890 | 12.080 | 13.015 | 14.120 | 15.140 | 16.330 | 17.265 |
| 4 | 10.295 | 9.700 | 8.935 | 0 | 9.020 | 9.955 | 11.145 | 12.080 | 13.185 | 14.205 | 15.395 | 16.330 |
| 5 | 11.315 | 10.720 | 9.955 | 9.020 | 0 | 8.935 | 10.125 | 11.060 | 12.165 | 13.185 | 14.375 | 15.310 |
| 6 | 12.250 | 11.655 | 10.890 | 9.955 | 8.935 | 0 | 9.190 | 10.125 | 11.230 | 12.250 | 13.440 | 14.375 |
| 7 | 13.440 | 12.845 | 12.080 | 11.145 | 10.125 | 9.190 | 0 | 8.935 | 10.040 | 11.060 | 12.250 | 13.185 |
| 8 | 14.375 | 13.780 | 13.015 | 12.080 | 11.060 | 10.125 | 8.935 | 0 | 9.105 | 10.125 | 11.315 | 12.250 |
| 9 | 15.480 | 14.885 | 14.120 | 13.185 | 12.165 | 11.230 | 10.040 | 9.105 | 0 | 9.020 | 10.210 | 11.145 |
| 10 | 16.500 | 15.905 | 15.140 | 14.205 | 13.185 | 12.250 | 11.060 | 10.125 | 9.020 | 0 | 9.190 | 10.125 |
| 11 | 17.690 | 17.095 | 16.330 | 15.395 | 14.375 | 13.440 | 12.250 | 11.315 | 10.210 | 9.190 | 0 | 8.935 |
| 12 | 18.625 | 18.030 | 17.265 | 16.330 | 15.310 | 14.375 | 13.185 | 12.250 | 11.145 | 10.125 | 8.935 | 0 |

### 4.2 Tuyến 2A, thanh toán tiền mặt

| Ga | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 0 | 9.000 | 10.000 | 11.000 | 12.000 | 13.000 | 14.000 | 15.000 | 16.000 | 17.000 | 18.000 | 19.000 |
| 2 | 9.000 | 0 | 9.000 | 10.000 | 11.000 | 12.000 | 13.000 | 14.000 | 15.000 | 16.000 | 18.000 | 19.000 |
| 3 | 10.000 | 9.000 | 0 | 9.000 | 10.000 | 11.000 | 13.000 | 14.000 | 15.000 | 16.000 | 17.000 | 18.000 |
| 4 | 11.000 | 10.000 | 9.000 | 0 | 10.000 | 10.000 | 12.000 | 13.000 | 14.000 | 15.000 | 16.000 | 17.000 |
| 5 | 12.000 | 11.000 | 10.000 | 10.000 | 0 | 9.000 | 11.000 | 12.000 | 13.000 | 14.000 | 15.000 | 16.000 |
| 6 | 13.000 | 12.000 | 11.000 | 10.000 | 9.000 | 0 | 10.000 | 11.000 | 12.000 | 13.000 | 14.000 | 15.000 |
| 7 | 14.000 | 13.000 | 13.000 | 12.000 | 11.000 | 10.000 | 0 | 9.000 | 11.000 | 12.000 | 13.000 | 14.000 |
| 8 | 15.000 | 14.000 | 14.000 | 13.000 | 12.000 | 11.000 | 9.000 | 0 | 10.000 | 11.000 | 12.000 | 13.000 |
| 9 | 16.000 | 15.000 | 15.000 | 14.000 | 13.000 | 12.000 | 11.000 | 10.000 | 0 | 10.000 | 11.000 | 12.000 |
| 10 | 17.000 | 16.000 | 16.000 | 15.000 | 14.000 | 13.000 | 12.000 | 11.000 | 10.000 | 0 | 10.000 | 11.000 |
| 11 | 18.000 | 18.000 | 17.000 | 16.000 | 15.000 | 14.000 | 13.000 | 12.000 | 11.000 | 10.000 | 0 | 9.000 |
| 12 | 19.000 | 19.000 | 18.000 | 17.000 | 16.000 | 15.000 | 14.000 | 13.000 | 12.000 | 11.000 | 9.000 | 0 |

### 4.3 Tuyến 3.1, thanh toán điện tử

| Ga | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 0 | 8.935 | 9.870 | 10.550 | 11.485 | 12.335 | 13.355 | 14.290 |
| 2 | 8.935 | 0 | 8.935 | 9.615 | 10.550 | 11.400 | 12.420 | 13.355 |
| 3 | 9.870 | 8.935 | 0 | 8.680 | 9.615 | 10.465 | 11.485 | 12.420 |
| 4 | 10.550 | 9.615 | 8.680 | 0 | 8.935 | 9.785 | 10.805 | 11.740 |
| 5 | 11.485 | 10.550 | 9.615 | 8.935 | 0 | 8.850 | 9.870 | 10.805 |
| 6 | 12.335 | 11.400 | 10.465 | 9.785 | 8.850 | 0 | 9.020 | 9.955 |
| 7 | 13.355 | 12.420 | 11.485 | 10.805 | 9.870 | 9.020 | 0 | 8.935 |
| 8 | 14.290 | 13.355 | 12.420 | 11.740 | 10.805 | 9.955 | 8.935 | 0 |

### 4.4 Tuyến 3.1, thanh toán tiền mặt

| Ga | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 0 | 9.000 | 10.000 | 11.000 | 12.000 | 13.000 | 14.000 | 15.000 |
| 2 | 9.000 | 0 | 9.000 | 10.000 | 11.000 | 12.000 | 13.000 | 14.000 |
| 3 | 10.000 | 9.000 | 0 | 9.000 | 10.000 | 11.000 | 12.000 | 13.000 |
| 4 | 11.000 | 10.000 | 9.000 | 0 | 9.000 | 10.000 | 11.000 | 12.000 |
| 5 | 12.000 | 11.000 | 10.000 | 9.000 | 0 | 9.000 | 10.000 | 11.000 |
| 6 | 13.000 | 12.000 | 11.000 | 10.000 | 9.000 | 0 | 10.000 | 10.000 |
| 7 | 14.000 | 13.000 | 12.000 | 11.000 | 10.000 | 10.000 | 0 | 9.000 |
| 8 | 15.000 | 14.000 | 13.000 | 12.000 | 11.000 | 10.000 | 9.000 | 0 |

Ma trận này là cache để tra cứu. Chuyến đi thật vẫn tính bằng công thức ở mục 2.3. Ba số kiểm thử của đồ án nằm trong bảng điện tử tuyến 2A và bảng tiền mặt xe buýt: 8.595, 18.625, 4.000.

## 5. Thông báo triển khai ngày 28/08/2026

Trung tâm Quản lý và Điều hành giao thông đăng trên trang Sở Xây dựng. Đây là hướng dẫn thực hiện, không phải một quyết định giá mới. Giá tháng đa phương thức trong bài trùng Phụ lục IV: ưu tiên 250.000 đồng/tháng, phổ thông 500.000 đồng/tháng.

### 5.1 Phạm vi và ngày áp dụng

Từ 01/09/2026, vé liên thông đa phương thức theo thời gian (ngày, tuần, tháng) và vé miễn phí dùng được trên toàn bộ xe buýt có trợ giá và hai tuyến metro 2A (Cát Linh – Hà Đông), 3.1 (Nhổn – Cầu Giấy).

Phương tiện đi lại của vé này là thẻ chip vật lý hoặc thẻ ảo trên điện thoại. Một thẻ quẹt cổng metro, cổng BRT và thiết bị trên xe buýt có trợ giá. Dữ liệu định danh buýt và metro nối theo thời gian thực. Thẻ vật lý, thẻ ảo hoặc thẻ miễn phí gắn chip đã có được kích hoạt liên thông lên metro, không phải đổi thẻ mới.

### 5.2 Cách thành phố giải thích mức 250.000 và 500.000

Bài báo so với việc mua riêng ba vé tháng: liên tuyến buýt, tuyến 2A, tuyến 3.1. Mỗi vé tháng một tuyến metro trong bài lấy đúng giá đã đính chính: 140.000 đồng ưu tiên, 280.000 đồng phổ thông.

| Hạng | Ba vé tháng riêng | Vé đa phương thức | Chênh |
|---|---:|---:|---:|
| Ưu tiên | 140.000 × 3 = 420.000 | 250.000 | 170.000 |
| Phổ thông | 280.000 × 3 = 840.000 | 500.000 | 340.000 |

Bài viết 250.000 / 420.000 = 0,595 và 500.000 / 840.000 = 0,595, rồi gọi là giảm khoảng 40%. Phụ lục III là một bảng giá cho đường sắt đô thị. Bài triển khai áp bảng đó cho từng tuyến 2A và 3.1 khi so với vé đa phương thức.

### 5.3 Đăng ký và mua

Ứng dụng “Thẻ vé giao thông HN”. Web thẻ vật lý cho người không dùng điện thoại: [vedientuonline.com.vn](https://vedientuonline.com.vn/).

Trên ứng dụng:

1. Tải ứng dụng, nhập số điện thoại, mã OTP, đặt mật khẩu.
2. Xác thực CCCD gắn chip. Tài khoản mới mặc định là phổ thông.
3. Nếu thuộc ưu tiên hoặc miễn phí: nộp giấy tờ trong mục đăng ký đối tượng. Bài liệt kê học sinh, sinh viên, công nhân khu công nghiệp, hộ nghèo, người khuyết tật. Duyệt trong 3 ngày làm việc, không tính thứ bảy, chủ nhật và ngày lễ.
4. Mua vé: chọn “Thẻ đa phương thức”, thanh toán quét QR bằng ứng dụng ngân hàng hoặc ví điện tử.

Trên web, người không dùng điện thoại nhập CCCD, số điện thoại, ảnh hai mặt CCCD, ảnh chân dung, đối tượng, địa chỉ nhận thẻ, rồi mua và thanh toán. Thẻ chip gửi sau 3–5 ngày làm việc, không tính cuối tuần và ngày lễ.

## 6. Việc đã chốt cho thiết kế

| Câu hỏi cũ | Kết luận từ ba nguồn này |
|---|---|
| [Q1] Số hiệu phương án vé | 3316/QĐ-UBND ngày 27/06/2025, đính chính bởi 3553/QĐ-UBND ngày 30/06/2025. Giá metro theo thời gian gắn QĐ 3553. Phần còn lại của phương án gắn QĐ 3316. |
| [Q6] Làm tròn và cự ly tiền mặt | Điện tử không làm tròn nghìn. Tiền mặt buýt: lên đến cuối tuyến, làm tròn lên nghìn. Tiền mặt metro: cặp ga, làm tròn lên nghìn. |

Còn mở, vì ba văn bản này không nói: [Q2] chia vé dài hạn lúc hết hạn hay theo từng tháng; [Q3] cách chia doanh thu vé miễn phí xuống từng tuyến; [Q5] vé thời gian không đi lần nào thì tiền thuộc về ai; [Q8] quên quẹt ra thì lấy cự ly nào; [Q10] nhóm nào là “người dùng vé tháng” trong công thức vé miễn phí.
