# Tests: UNI-91

Status: `DRAFT`

Cases below are generated from the spec. Leave Result empty until step 4; then fill only via `scripts/test-report.mjs` (labels: `Đạt` / `Không đạt` / `Lỗi chạy` / `Chưa test` / `Chờ người chạy`).

Quy ước oracle số mét (Q23 đổi 16/11/2026: dùng `GpsStopMatcher.haversineMetres` của UNI-90, bán kính 6.371.000 m, **làm tròn xuống**): trên một kinh tuyến, Haversine = bán kính × Δvĩ độ (radian). 1° ≈ 111.194,93 m. Các điểm thử dịch theo vĩ độ nên số mét là số học, không lấy từ mã. Mốc (cắt phần thập phân): 0,0010° → 111 m; 0,0020° → 222 m; 0,0030° → 333 m; 0,0040° → 444 m; 0,0045° → 500 m; 0,0046° → 511 m; 0,0089° → 989 m; 0,0090° → 1.000 m; 0,0091° → 1.011 m. Phút (Q22, làm tròn gần nhất): đi bộ mét ÷ 80; bus 18 km/h = 300 m/phút; metro 35 km/h; chờ = giãn cách ÷ 2 (bus 5, metro 3).

## Generated cases

| Id | Spec section | Kind (function / screen) | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T1 | 1.6, 1.7; 00 §5 test 1 | function | Điểm đi = trạm metro 2A ga 1, điểm đến = ga 2 (`STOP`), `departAt` trong cửa sổ Ring 1 | Có hành trình một chặng `METRO`, `fareVnd = standardFareVnd = 8.595`, `transfers = 0`, tổng phút = 3 (chờ) + 1 (xe) = 4 | | | |
| T2 | 1.6, 1.7; 00 §5 test 1 | function | Như T1 nhưng đến ga 12 | Có hành trình một chặng `METRO`, `fareVnd = 18.625`, tổng phút = 3 + 21 = 24 (cự ly 12.500 m suy từ 18.625) | | | |
| T3 | 1.2, Q9 | function | Điểm (`COORDINATE`) cách đúng một trạm 222 m, không trạm khác trong 500 m | Trạm đó là trạm lên duy nhất; đoạn đi bộ 222 m, 3 phút | | | |
| T4 | 1.2, Q9 | function | Không trạm nào trong 500 m, có một trạm ở 989 m (0,0089°) | Dùng kết quả quét 1.000 m; đoạn đi bộ 989 m, 12 phút, nhãn "xa hơn 500 m" | | | |
| T5 | 1.2, Q9, D4 | function | Không trạm nào trong 1.000 m (trạm gần nhất 1.011 m, 0,0091°) | `200`, `journeys = []`, `emptyReason = NO_NEARBY_ORIGIN_STOP`, không lỗi 500 | | | |
| T6 | 1.2, Q9 | function | 9 trạm trong 500 m, hai trạm cùng khoảng cách | Chỉ 7 trạm gần nhất, sắp mét tăng dần; hai trạm bằng nhau xếp theo `stopCode` | | | |
| T7 | 1.2, D4 | function | Điểm đi và điểm đến cùng một trạm | `400` `JOURNEY_SAME_POINT` | | | |
| T8 | D4, docs 05 §7 | function | Hai đầu ở hai mạng không nối nhau (dữ liệu dựng trong test, hoặc đích không có tuyến tới) | `200`, `journeys = []`, `emptyReason = NOT_CONNECTED` | | | |
| T9 | 1.4, Q5 | function | Hai trạm khác tuyến cách 199 m và 201 m | Chuyển tuyến được ở 199 m (đi bộ 2 phút), không được ở 201 m | | | |
| T10 | 1.7, Q7 | function | Hành trình bus → metro có hai chặng xe | `totalFareVnd` = tổng hai `fareVnd`; không giảm liên thông; mọi số là số nguyên | | | |
| T11 | 1.9, Q12 | function | Chặng bus `IsSubsidized`, trạm lên và trạm xuống đều `RING1`, `departAt` 16/11/2026 | `fareVnd = 0`, `standardFareVnd` = cước `FareCalculator`, `waivedRing1 = true` | | | |
| T12 | 1.9, Q12 | function | Cùng T11 nhưng tuyến `BUS_TOURIST`, hoặc `departAt` 01/07/2027, hoặc chặng metro, hoặc trạm xuống `OUTSIDE` | `fareVnd = standardFareVnd`, `waivedRing1 = false` | | | |
| T13 | 1.15, Q18, Q21 | function | Tài khoản có vé thời gian dùng được tại `departAt` | Mọi chặng `coveredByPass = true`, `fareVnd = 0`; thứ hạng khác khi cùng truy vấn không vé | | | |
| T14 | 1.15, Q18, Q21 | function | Vé ACTIVE đã quá `ValidTo` | Không coi là có vé; `tblPassengerTicket` vẫn `ACTIVE` sau cuộc gọi (không ghi EXPIRED) | | | |
| T15 | 1.15, Q18 | function | Số dư 19.999 đ so với 20.000 đ | 19.999: `lowWallet = true` và điểm cước cao hơn; 20.000: `lowWallet = false` | | | |
| T16 | 1.11, UP-AI-04 | function | Gọi `/journeys/recommend` khi đăng nhập có ví | Không có dòng `tblLedgerEntry` mới, số dư không đổi, không bản ghi vé đổi | | | |
| T17 | 1.14, Q16 | function | Truy vấn cho nhiều hơn 3 hành trình không bị thắng | Tối đa 3 hành trình, đúng một `recommended = true` ở hạng 1; ít hơn thì trả bấy nhiêu | | | |
| T18 | 1.14, Q13 | function | Cùng truy vấn, ưu tiên Nhanh nhất so với Tiết kiệm | Hạng 1 của Nhanh nhất có tổng phút ≤ hạng 1 của Tiết kiệm; hạng 1 của Tiết kiệm có `totalFareVnd` ≤ hạng 1 của Nhanh nhất | | | |
| T19 | 1.12, 1.13 | function | Hành trình có chặng bus | Có bước `TAP_OUT_REMINDER` sau chặng bus; mọi số trong bước khớp số chặng tương ứng | | | |
| T20 | Q19 | function | Gọi `/journeys/recommend` không đăng nhập | `200`; hồ sơ chung (`hasPass = false`, `lowWallet = false`) | | | |
| T21 | Q10 (đổi 16/11) | screen | Ô chọn trạm trên `/journey`, gõ `cat linh` (không dấu, chữ thường) rồi `Cát Linh` | Danh sách lọc từ `GET /stops` cho cùng tập trạm, không gọi API địa điểm | | | |
| T22 | Q8, 1.1 | function | `COORDINATE` hợp lệ, hai request liên tiếp | Không có bản ghi nào lưu toạ độ (không bảng, không `tblSystemLog` chứa toạ độ) | | | |
| T23 | 1.17, Q3 | screen | `/trips` | Có nút "Gợi ý chuyến đi" dẫn tới `/journey` | | | |
| T24 | 1.1, 1.17, Q8 | screen | `/journey`: nhập địa điểm đến, bấm "Vị trí của tôi" (từ chối quyền) | Hiện thông báo từ chối, vẫn chọn được địa điểm hoặc trạm | | | |
| T25 | 1.3, Q16 | screen | Kết quả có đoạn đi bộ > 500 m | Thẻ có nhãn "xa hơn 500 m"; đoạn đi bộ trên bản đồ nét đứt, nhãn "ước tính" | | | |
| T28 | 1.18, Q25 | screen | Bước "Xác nhận & thanh toán" của luồng mua vé, tài khoản chưa đặt PIN, tổng tiền > 0 | Hiện form đặt PIN (PIN mới + nhập lại, 6 số) ngay tại bước; nút thanh toán bị khoá; đặt xong thì ô nhập PIN thanh toán hiện ra, không chuyển trang | | | |
| T29 | 1.18, Q25 | screen | Cùng bước, tài khoản đã có PIN; hoặc đơn 0 đ (FREE_POOR) | Chỉ ô nhập PIN như cũ (đơn 0 đ không có PIN); không hiện form đặt PIN | | | |
| T30 | 1.1, Q26 | screen | Ô điểm đến: gõ `ho guom` (≥ 3 ký tự), chờ gợi ý | Nhóm "Địa chỉ và địa danh" có kết quả từ Photon; chọn một kết quả thì hiện nhãn địa chỉ và gửi `POST /journeys/recommend` với `type = COORDINATE` và toạ độ của kết quả; không lưu | | | |
| T31 | 1.1, Q26 | screen | Bấm "Chọn trên bản đồ", bấm một điểm bất kỳ, "Dùng điểm này" | Điểm đi (hoặc đến) là toạ độ vừa bấm, nhãn "Điểm trên bản đồ (lat, lon)"; nút "Dùng điểm này" khoá cho đến khi đã bấm điểm | | | |
| T32 | Q26 | screen | `NEXT_PUBLIC_GEOCODER_URL` để trống, hoặc Photon lỗi/ngoại tuyến | Không báo lỗi: vẫn chọn trạm theo tên, bản đồ và "Vị trí của tôi"; không có nhóm địa chỉ | | | |
| T33 | Q26 | function | `parsePhotonResponse` với một FeatureCollection mẫu (toạ độ `[lon, lat]`, thiếu tên, thiếu toạ độ) | Trả đúng toạ độ (lat = phần tử thứ hai); bỏ feature không có tên hoặc toạ độ; nhãn không lặp phần | | | |
| T34 | 1.19, Q28 | screen | Đăng nhập passenger, nhìn sidebar (≥ 1024 px) và thanh dưới (360 px) | Có mục "Tìm đường" ở cả hai, mở `/journey`, mục đang chọn được tô | | | |
| T35 | 1.20, Q28 | screen | `/journey`: chọn điểm đi, rồi điểm đến (gõ, trạm, vị trí của tôi hoặc bấm bản đồ) | Mỗi lần chọn, chấm ghim A (đi) hoặc B (đến) hiện ngay trên bản đồ với hiệu ứng ping; chọn cả hai thì bản đồ co vừa hai điểm | | | |
| T36 | 1.20, Q28 | screen | Bấm nút đổi chỗ A/B | Điểm đi và điểm đến đổi chỗ, ghim đổi theo | | | |
| T37 | 1.20, Q28 | screen | Bấm "Tìm đường" | Màn "Kết quả tìm đường": thẻ đánh số 1, 2, 3; mỗi thẻ có chuỗi đi bộ › tuyến › đi bộ, "Quãng đường (km)", "Đi bộ (m)", "Chuyển tuyến", thời gian "khoảng N phút", cước `15.000đ`; nút quay lại về màn chọn điểm | | | |
| T38 | 1.20, Q28 | screen | Bấm một thẻ kết quả | Màn "Thông tin lộ trình": bản đồ vẽ đường qua các điểm dừng, "Tổng quãng đường", chuỗi chặng, các bước theo thứ tự có tên trạm và quãng đường/thời gian; chặng đi bộ nét đứt | | | |
| T39 | 1.20, Q28 | screen | Cả ba màn ở 360, 390, 768, 1280 px | Không cuộn ngang; chữ không bị cắt; nút đủ lớn để bấm; bản đồ không che thanh dưới | | | |
| T40 | 1.20 | function | `POST /journeys/recommend` với hành trình có chặng bus hoặc metro | `totalDistanceM` bằng tổng `distanceM` các chặng; mỗi chặng xe có `stops` theo thứ tự đi qua, từ trạm lên đến trạm xuống (số phần tử = `stopCount` + 1), chặng đi bộ có `stops` rỗng | | | |
| T41 | Q29 | function | `queryVariants("22, Ngõ 332 Nguyễn Trãi, P. Thanh Xuân Trung, Q. Thanh Xuân, TP. Hà Nội")` | Bản đầu bỏ "P.", "Q.", "TP." và dấu phẩy: `22 Ngõ 332 Nguyễn Trãi Thanh Xuân Trung Thanh Xuân Hà Nội`; có bản bỏ số nhà đứng đầu (`Ngõ 332 Nguyễn Trãi ...`) và bản bỏ phần cụ thể nhất; không trùng; mỗi bản ≥ 3 ký tự | | | |
| T42 | Q29 | screen | Gõ `Lê Lai, P. Hà Cầu, Q. Hà Đông` ở điểm đi | Có nhóm "Địa chỉ và địa danh" với kết quả ở Hà Đông (không báo "không tìm thấy") | | | |
| T43 | Q29 | screen | Gõ 1–2 ký tự; `NEXT_PUBLIC_GEOCODER_URL` trống; geocoder lỗi | Lần lượt hiện: "Gõ ít nhất 3 ký tự…", "Tìm địa chỉ đang tắt…", "Chưa tìm địa chỉ được lúc này…"; không bao giờ chỉ ghi "không tìm thấy" khi lỗi | | | |
| T44 | Q29 | function | `GET /api/geocode?q=ho guom` không có cookie `SESSION`, có cookie, q 2 ký tự | 401; kết quả có `suggestions`; `suggestions` rỗng và 200 | | | |
| T45 | 1.20, Q28 | screen | Khối chọn điểm A/B | Luôn là một khối cố định nằm phía trên bản đồ, không đè lên bản đồ; từ 768 px A và B cạnh nhau, dưới đó xếp dọc. A và B là hai nút mở hộp thoại toàn màn hình (xem T56–T61); chọn xong thì ghim hiện trên bản đồ của trang. (Chế độ bấm bản đồ ngay trên trang đã được thay bằng tab Bản đồ, Q31) | | | |
| T46 | Q30 | function | `locate` với geolocation giả: trả vị trí ngay | `ok = true`, `accuracyM` làm tròn từ `coords.accuracy`; đã `clearWatch` mọi watch | | | |
| T47 | Q30 | function | Geolocation giả báo lỗi mã 3 (hết giờ) rồi 2 s sau mới có vị trí | `ok = true` (lỗi giữa chừng không kết thúc tìm kiếm) | | | |
| T48 | Q30 | function | Lỗi mã 1; hoặc Permissions API báo `denied` | `failure = denied` ngay, trường hợp `denied` sẵn thì không gọi `watchPosition` | | | |
| T49 | Q30 | function | `isSecureContext = false`; không có `navigator.geolocation` | `insecure`; `unsupported`, không gọi định vị | | | |
| T50 | Q30 | function | Không có vị trí trong 30 s sau khi quyền `granted`; hoặc lỗi cuối là mã 2 | `timeout`; `unavailable`; có `detail` là chữ của trình duyệt | | | |
| T51 | Q30 | function | Quyền `prompt`, 40 s chưa trả lời, sau đó `change` thành `granted` rồi có vị trí | Không hết giờ trong lúc chờ hộp xin quyền; trả vị trí | | | |
| T52 | Q30 | function | `AbortSignal` bị hủy giữa chừng | `cancelled`; mọi watch và đồng hồ được dọn | | | |
| T53 | Q30 | screen | Bấm "Vị trí của tôi", cho phép | Ghim A hiện, nhãn "Vị trí của tôi" (không hiện sai số, người dùng 16/11); không báo lỗi | | | |
| T54 | Q30 | screen | Vị trí sai số > 3.000 m, hoặc ngoài Hà Nội | Dòng cảnh báo vàng "gần đúng" hoặc "ngoài Hà Nội"; xoá khi bỏ chọn | | | |
| T55 | Q30 | screen | Chặn quyền vị trí cho trang; mở bằng IP mạng nội bộ | Lỗi nêu đúng cách xử lý (ổ khóa → Cho phép; mở bằng `localhost`/HTTPS) kèm "Chi tiết: …"; nút Hủy khi đang chờ | | | |
| T56 | 1.21, Q31 | screen | Bấm nút "Chọn điểm đi", rồi "Chọn điểm đến" | Mở hộp thoại toàn màn hình (phủ kín cả khung nhìn, không cuộn trang nền), tiêu đề đúng điểm đang chọn, ba tab Địa chỉ / Bản đồ / Điểm dừng; Esc hoặc nút quay lại đóng mà không đổi điểm | | | |
| T57 | 1.21, Q31 | screen | Tab Địa chỉ: gõ địa chỉ, chọn một gợi ý | Hộp thoại đóng; ô hiện nhãn địa chỉ; ghim A (hoặc B) hiện trên bản đồ trang | | | |
| T58 | 1.21, Q31 | screen | Tab Địa chỉ ở điểm đi: bấm "Vị trí của tôi"; ở điểm đến | Điểm đi có dòng "Vị trí của tôi" và trạng thái chờ/lỗi; điểm đến không có dòng này | | | |
| T59 | 1.21, Q31 | screen | Tab Bản đồ: mở tab (cho phép vị trí), bấm một điểm, rồi "Dùng điểm này" | Bản đồ mở quanh vị trí của người dùng (zoom khoảng 15) với chấm xanh; không có vị trí thì mở Hà Nội kèm dòng giải thích; điểm chưa được chọn cho đến khi bấm; ghim hiện ngay trên bản đồ của tab; nút khoá cho đến khi đã bấm; xong thì đóng và ô hiện "Điểm trên bản đồ (lat, lon)" | | | |
| T60 | 1.21, Q31 | screen | Tab Điểm dừng: gõ `cat linh`, chọn một trạm | Danh sách lọc không dấu; chọn thì đóng, ô hiện tên trạm; mỗi dòng có loại (xe buýt/metro) | | | |
| T61 | 1.21, Q31 | screen | Chọn 9 điểm khác nhau, một điểm bằng "Vị trí của tôi"; tải lại trang; bấm xóa | Tab Địa chỉ liệt kê tối đa 8 điểm gần đây, mới nhất trên cùng, không trùng, không có "Vị trí của tôi"; còn sau khi tải lại; nút xóa làm rỗng | | | |
| T62 | 1.21, Q31 | function | `addRecent`, `parseRecents` (đơn vị) | Thêm trùng thì đưa lên đầu, tối đa 8, bỏ điểm `fromDevice`; chuỗi hỏng hoặc phần tử sai kiểu thì bỏ qua, không lỗi | | | |
| T63 | 1.21, Q31 | screen | Tab Địa chỉ: gõ `220 Nguyễn Trãi` (danh sách không có số 220), bấm "Chọn vị trí chính xác trên bản đồ" | Chuyển sang tab Bản đồ, bản đồ mở gần kết quả đầu tiên (không hỏi vị trí thiết bị), dòng gợi ý nêu tên đã gõ; bấm đúng vị trí rồi "Dùng điểm này": ô hiện `220 Nguyễn Trãi` (không phải toạ độ), ghim hiện, điểm gửi đi là toạ độ đã bấm; không có kết quả nào thì nút vẫn hiện và bản đồ mở ở Hà Nội | | | |
| T64 | 1.20, 1.21 | screen | Chọn A bằng địa chỉ, B bằng trạm (hoặc "Vị trí của tôi", điểm trên bản đồ có tên), bấm "TÌM ĐƯỜNG", mở một kết quả | Màn "Kết quả tìm đường", màn "Thông tin lộ trình" và chú thích ghim hiện đúng tên đã chọn ở bước nhập, không hiện toạ độ dạng `21.02850, 105.85420` | | | |
| T65 | 1.20 | screen | Mở một kết quả có chặng bus và một có chặng metro | Danh sách bước đánh số có đường nối; mỗi chặng xe có "Lên tàu/xe …", "Lên tại ga/trạm …", "Hướng đi …", "Đi N ga/điểm dừng · km · phút", "Xuống tại ga/trạm …", "Chờ xe", "Cước"; chặng bus có nhắc quẹt xuống; chặng đi bộ nói "Đi bộ tới ga/trạm …" hoặc tới nơi cần đến; metro dùng chữ "ga", bus dùng chữ "trạm" | | | |
| T66 | 1.20 | function | `POST /journeys/recommend`, chặng xe | `towards` bằng tên điểm dừng cuối của chiều tuyến; chặng đi bộ có `towards` rỗng | | | |
| T67 | 1.5 | function | Hành trình mà sau chặng xe phải đi bộ sang trạm bên cạnh (≤ 200 m) rồi mới tới đích (trạm đó thuộc nhóm trạm gần đích) | Cuối hành trình chỉ có **một** chặng đi bộ, bắt đầu từ trạm xuống xe; quãng đường và số phút bằng tổng hai đoạn; tổng phút và tổng mét của hành trình không đổi; không có hai chặng `WALK` liền nhau ở bất cứ đâu | | | |
| T68 | Q32 | screen | iPhone (Safari/Chrome): mở hộp chọn điểm đi, rồi bấm vào ô địa chỉ, ô lọc điểm dừng | Mở hộp thoại không tự bật bàn phím; bấm vào ô thì trang **không** bị zoom (chữ ô nhập 16 px); thoát hộp thoại trang giữ nguyên tỷ lệ | | | |
| T69 | Q32 | screen | Điện thoại mở `https://…` (npm run dev:https), tab Địa chỉ, "Vị trí của tôi", cho phép | Lấy được vị trí, ghim A hiện; trên `http://` địa chỉ IP thì báo đúng "chỉ dùng được khi trang mở bằng HTTPS" kèm chi tiết "page is not a secure context" | | | |
| T70 | 1.21 | screen | Hộp thoại chọn điểm ở 1280 px và ở 360 px | 1280 px: hộp thoại đặt giữa trên nền mờ (bấm nền mờ hoặc Esc thì đóng), hai cột: danh sách trái, bản đồ xem trước phải; rê chuột vào một gợi ý địa chỉ hoặc một điểm dừng thì ghim A/B hiện trên bản đồ phải; chưa rê thì có dòng gợi ý; tab Bản đồ dùng toàn bộ chiều ngang. 360 px: phủ kín màn hình một cột, không có bản đồ xem trước | | | |
| T27 | Q18 (1) | function | Đăng nhập, số dư 10.000 đ, hành trình có cước 18.625 đ | `insufficientBalance = true` trên hành trình đó; không chặn, vẫn trả kết quả | | | |
| T26 | 1.17 | screen | `/journey` ở 360 px, vi và en | Không cuộn ngang; mọi chữ có khoá vi/en; cước định dạng `15.000đ` | | | |

## Unit behaviors

Designed at step 2 from the spec (`docs/agent/unit-test.md` §3). Encoded and run at step 4.

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | 1.3, Q23 | Hai điểm cùng kinh độ, vĩ độ lệch 0,0045°, 0,0046° và 0,0090° | `GpsStopMatcher.haversineMetres` (có sẵn từ UNI-90, dùng lại) | 500, 511 và 1.000 | Cung kinh tuyến = R × Δφ, R = 6.371.000, cắt phần thập phân | Dùng bán kính sai, làm tròn gần nhất (0,0090° sẽ ra 1.001) |
| U2 | 1.3, Q22 | 220 m, 111 m, 500 m, 0 m | `walkMinutes` | 3, 1, 6, 0 | mét ÷ 80 làm tròn gần nhất, tối thiểu 1 nếu > 0 | Làm tròn xuống, mất chặng ngắn |
| U3 | 1.3, Q22 | 700 m metro, 12.500 m metro, 3.300 m bus | `rideMinutes` | 1, 21, 11 | mét × 60 ÷ (km/h × 1000), 700 và 12.500 từ 8.595 và 18.625 | Nhầm đơn vị km/h |
| U4 | Q15 | giãn cách bus 10, metro 6 | `waitMinutes` | 5, 3 | giãn cách ÷ 2 | Nhầm dùng nguyên giãn cách |
| U5 | 1.2, Q9 | Điểm ở trung tâm, trạm ở 111, 222, 333, 444 m | `NearbyStopFinder.find` bán kính 500/1.000, tối đa 7 | Cả 4 trạm, sắp 111, 222, 333, 444 | Q9 + mốc mét ở trên | Sắp sai thứ tự |
| U6 | 1.2, Q9 | 8 trạm trong 500 m | `find` | 7 trạm gần nhất | Q9 | Quên cắt 7 |
| U7 | 1.2, Q9 | Hai trạm cùng 222 m, mã `A1` và `B1` | `find` | `A1` trước `B1` | Q9 (bằng nhau thì theo mã) | Thứ tự không xác định |
| U8 | 1.2, Q9 | Không trạm ≤ 500 m, một trạm ở 989 m | `find` | Chỉ trạm 989 m | Q9 | Không quét lại 1.000 m |
| U9 | 1.2, Q9 | Trạm ở 1.011 m (0,0091°); thêm ca trạm ở 1.000 m (0,0090°) | `find` | 1.011 m: rỗng; 1.000 m: có (≤ 1.000) | Q9 | Bán kính bao thừa hoặc thiếu |
| U10 | 1.4, Q5 | Trạm cách 199 m và 201 m | `JourneyPlanner.plan` | Chuyển ở 199 m, không ở 201 m | Q5 (≤ 200 m) | Dùng `<` hoặc bán kính sai |
| U11 | D2 | Mạng nhỏ tay dựng (3 tuyến, 6 trạm) | `plan` và bộ vét cạn trong test | Mỗi (số chuyển k, trạm xuống) có thời gian đến sớm nhất bằng nhau | Vét cạn độc lập, docs 04 §10.2 | RAPTOR cài sai, bỏ sót đường |
| U12 | D2, 1.14 | `maxTransfers = 2`, mạng cần 3 chuyển | `plan` | Không hành trình nào vượt 2 chuyển | Q16 | Vượt giới hạn |
| U13 | 1.6 | Hai trạm trên cùng variant, `CumulativeDistanceM` 400 và 1.100 | `plan` | Cự ly chặng 700 | 02 §4.11, SPECS 1.6 | Lấy khoảng cách đường chim bay |
| U14 | 1.6 | Đi ngược chiều (seq xuống < seq lên) | `plan` | Không tạo chặng đó | SPECS 1.6 | Đi ngược variant |
| U15 | 1.14 | Ba hành trình (40 phút, 15.000, 1), (55, 9.000, 0), (60, 16.000, 2) | `JourneyParetoFilter.filter` | Giữ hai đầu, loại cái thứ ba | docs 04 §5.1 | Pareto sai |
| U16 | 1.14 | Hai hành trình trùng bộ ba | `filter` | Giữ một | SPECS 1.14 | Trả trùng |
| U17 | Q13 | 10 phút trên xe, 0 chờ, 0 đi bộ, 0 chuyển, 0 cước | `disutility` | 10.000.000 | trên xe 1.000.000 µphút/phút | Sai hệ số |
| U18 | Q13 | 1 phút chờ, 1 phút đi bộ, 1 chuyển | `disutility` | 2.000.000 + 2.000.000 + 15.000.000 = 19.000.000 | Q13 | Nhầm trọng số |
| U19 | Q13 | cước 1.000 đ, ưu tiên Cân bằng | `disutility` | 1.000 × 3.891 = 3.891.000 | Q13 (1 phút ≈ 257 đ) | Sai quy đổi |
| U20 | Q13 | cước 1.000 đ, Nhanh nhất / Tiết kiệm / ví thấp+Cân bằng | `disutility` | 1.945.500 / 7.782.000 / 5.836.500 | 50 %, 200 %, 150 % | Nhân sai % |
| U21 | 1.12, 1.13 | Hành trình walk 220 m 3 phút, bus 04 sáu điểm dừng, metro | `JourneyGuideBuilder.build` | Bước WALK 220 m 3 phút, BUS 6 điểm dừng kèm `TAP_OUT_REMINDER`, METRO | docs 05 §3 bước 6 | Số trong bước lệch số chặng |
| U22 | Q23, 1.8 | Mọi kết quả tiền trong calculator | kiểu trả về | `long`, không `double`/`float` | `CLAUDE.md` (money integer) | Số thực lọt vào tiền |

## Unit-test run

Filled at step 4 after the generated cases pass.

| File | Command | Result | Note |
|---|---|---|---|
