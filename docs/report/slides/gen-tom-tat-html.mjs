#!/usr/bin/env node
/**
 * Fullscreen HTML thesis summary deck with slide transitions.
 * Content follows the thesis Google Doc (chapters I–V); nothing the Doc does not state.
 * Run: node docs/report/slides/gen-tom-tat-html.mjs
 */
import { existsSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const __dir = dirname(fileURLToPath(import.meta.url));
const outHtml = join(__dir, "UniPass-tom-tat-bao-ve.html");

const img = (name) => (existsSync(join(__dir, "images", name)) ? `images/${name}` : null);

function esc(s) {
  return s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
}

/** **bold** and {{number}} highlight */
function rich(raw) {
  return esc(raw)
    .replace(/\{\{([^}]+)\}\}/g, '<em class="kpi">$1</em>')
    .replace(/\*\*(.+?)\*\*/g, "<strong>$1</strong>");
}

const head = (eyebrow, title) =>
  `        <header class="slide-head"><h2><span>${esc(eyebrow)}</span>${esc(title)}</h2></header>`;

function slide(eyebrow, title, body, extraClass = "") {
  return `      <section class="${["slide", extraClass].filter(Boolean).join(" ")}" data-slide>
        <div class="slide-frame">
${head(eyebrow, title)}
${body}
        </div>
      </section>`;
}

const lead = (text, i = 0) => `<p class="lead rv" style="--i:${i}">${rich(text)}</p>`;

/** One card: optional number, small label, title, then paragraphs or a bullet list. */
function card({ num, label, title, text, items, cls = "" }, i) {
  const n = num ? `<span class="card-num">${esc(String(num))}</span>` : "";
  const h = title ? `<h3>${label ? `<small>${esc(label)}</small>` : ""}${esc(title)}</h3>` : "";
  const p = text ? [].concat(text).map((t) => `<p>${rich(t)}</p>`).join("") : "";
  const ul = items ? `<ul>${items.map((t) => `<li>${rich(t)}</li>`).join("")}</ul>` : "";
  return `<article class="card rv ${cls}" style="--i:${i}">${n}${h}${p}${ul}</article>`;
}

const cards = (list, cols, start = 0) =>
  `<div class="cards cards--${cols}">${list.map((c, i) => card(c, start + i)).join("")}</div>`;

function table(cols, header, rows, start = 0) {
  const row = (cells, cls, i) =>
    `<div class="dtable-row ${cls}" style="--i:${i}">${cells.map((c) => `<div>${rich(c)}</div>`).join("")}</div>`;
  return `<div class="dtable rv" style="--cols:${cols};--i:${start}">${row(header, "dtable-head", start)}${rows
    .map((r) => row(r, "", start))
    .join("")}</div>`;
}

const note = (text, i) => `<div class="note-strip rv" style="--i:${i}">${rich(text)}</div>`;

const body = (inner, cls = "flow") => `          <div class="slide-body ${cls}">${inner}</div>`;

const parts = [];

// 1. Bìa
parts.push(`      <section class="slide slide--title" data-slide>
        <div class="slide-hero-bg" aria-hidden="true"></div>
        <div class="slide-frame slide-frame--hero">
          <div class="badge-row">
            <span class="badge">Học viện Công nghệ Bưu chính Viễn thông</span>
            <span class="badge">Khoa Công nghệ Thông tin</span>
          </div>
          <span class="transit-tag">Báo cáo đồ án tốt nghiệp</span>
          <h1>HỆ THỐNG VÉ ĐIỆN TỬ LIÊN THÔNG<br />VÀ BÙ TRỪ DOANH THU<br />ỨNG DỤNG TRÍ TUỆ NHÂN TẠO</h1>
          <p class="brand">UniPass</p>
          <div class="meta-card">
            <p class="meta-advisor"><span>Giảng viên hướng dẫn</span><strong>ThS. Trịnh Thị Vân Anh</strong></p>
            <div class="meta-divider" aria-hidden="true"></div>
            <p class="meta-label">Sinh viên thực hiện</p>
            <ul class="meta-students">
              <li>Ngô Tuấn Anh: <strong>B22DCCN024</strong></li>
              <li>Đặng Quân Bảo: <strong>B22DCCN060</strong></li>
              <li>Phạm Trung Kiên: <strong>B22DCCN432</strong></li>
            </ul>
          </div>
        </div>
      </section>`);

// 2. Cấu trúc báo cáo
const chapters = [
  ["I", "Tổng quan hệ thống và công nghệ sử dụng", "Lý do chọn đề tài, mục tiêu, thành viên, công cụ và công nghệ."],
  ["II", "Cơ sở lý thuyết và kiến trúc hệ thống AI", "Hai bài toán AI: gợi ý hành trình và cảnh báo gian lận."],
  ["III", "Phân tích và thiết kế hệ thống", "Tác nhân, use case, lớp thực thể, cơ sở dữ liệu và biểu đồ tuần tự."],
  ["IV", "Triển khai hệ thống", "Kiến trúc, môi trường triển khai trên Render và kiểm thử."],
  ["V", "Kết luận và hướng phát triển", "Kết quả đạt được, khó khăn và hướng phát triển."],
];
parts.push(
  slide(
    "Tổng quan",
    "Cấu trúc báo cáo",
    body(
      `<div class="toc">${chapters
        .map(([n, t, d], i) => `<div class="toc-row rv" style="--i:${i}"><b>${n}</b><h3>${esc(t)}</h3><p>${esc(d)}</p></div>`)
        .join("")}</div>`,
    ),
  ),
);

// 3. Bài toán
parts.push(
  slide(
    "Chương I",
    "Lý do chọn đề tài",
    body(
      lead(
        "Từ **01/09/2026**, Hà Nội áp dụng vé điện tử liên thông trên toàn mạng xe buýt có trợ giá và metro **2A**, **3.1**. Hành khách trả **một lần**, nhưng tiền vé phải chia cho **nhiều đơn vị vận hành** theo số lượt và cự ly thực tế. Hệ thống phải làm được bốn việc nối tiếp nhau:",
      ) +
        cards(
          [
            { num: 1, title: "Biết ai đi", text: "Mỗi hành khách có **một tài khoản** và **một thẻ đang dùng**. Mã QR của thẻ ảo đổi sau **30 giây**." },
            { num: 2, title: "Thu đúng tiền", text: "Buýt **3.000đ + 450đ/km**, metro **8.000đ + 850đ/km**. Miễn, giảm vé đúng đối tượng." },
            { num: 3, title: "Ghi lại chuyến đi", text: "Quẹt thẻ khi **lên** và khi **xuống** để biết khách đi tuyến nào, bao nhiêu km." },
            { num: 4, title: "Chia lại doanh thu", text: "Chia tiền vé thời gian theo **công thức DTi**, tổng đúng đến từng đồng, qua **hai cấp duyệt**.", cls: "card--gold" },
          ],
          4,
          1,
        ) +
        note("Nhóm chọn mô hình **vé theo tài khoản (ABT)**: tài khoản giữ số dư và vé, còn thẻ chỉ là cách chạm vào tài khoản. Căn cứ là **QĐ 3316/QĐ-UBND**, **QĐ 3553/QĐ-UBND** và **QĐ 3680/QĐ-UBND**.", 5),
    ),
  ),
);

// 4. Mục tiêu
parts.push(
  slide(
    "Chương I",
    "Mục tiêu và tiêu chí kiểm chứng",
    body(
      lead("**Mục tiêu chung:** một người dân có một hồ sơ, một thẻ, đi được cả buýt lẫn metro. Cuối kỳ, tiền vé được chia đúng cho từng đơn vị vận hành và qua hai cấp duyệt.") +
        cards(
          [
            { label: "Mục tiêu 1", title: "Thu tiền", text: "Một công thức giá, không trừ tiền hai lần." },
            { label: "Mục tiêu 2", title: "Đo chuyến đi", text: "Quẹt lên, quẹt xuống. Vé thời gian không trừ ví." },
            { label: "Mục tiêu 3", title: "Phân bổ doanh thu", text: "Chia theo DTi, tổng bằng đúng giá vé." },
            { label: "Mục tiêu 4", title: "Chốt kỳ và duyệt", text: "Hai cấp duyệt, người lập không tự duyệt." },
          ].map((c) => ({ ...c, cls: "card--top" })),
          4,
          1,
        ) +
        table(
          "1fr 1.4fr",
          ["Tình huống kiểm chứng", "Kết quả đúng"],
          [
            ["Metro 2A, ga 1 → ga 2", "{{8.595đ}}"],
            ["Metro 2A, ga 1 → ga 12", "{{18.625đ}}"],
            ["Xe buýt trả tiền mặt, 1 km", "{{4.000đ}}"],
            ["Xe buýt điện tử, đi 6 km", "Hoàn = tiền giữ − (3.000 + 450 × 6). Quên quẹt xuống: không hoàn"],
            ["Vé 300.000đ (metro 651.200, buýt 250.800)", "{{216.585đ}} + {{83.415đ}} = 300.000đ"],
          ],
          5,
        ),
    ),
  ),
);

// 5. Công nghệ
parts.push(
  slide(
    "Chương I",
    "Công nghệ sử dụng",
    body(
      cards(
        [
          { label: "Dữ liệu", title: "PostgreSQL 16 · Flyway · Redis 8", items: ["Tiền lưu bằng **số nguyên đồng**, cự ly lưu bằng **mét**.", "Mỗi lần đổi bảng là **một tệp migration** đánh số.", "Redis chỉ truyền tín hiệu **có thông báo mới**."], cls: "card--top" },
          { label: "Máy chủ", title: "Java 21 · Spring Boot 3.4", items: ["**Một chương trình** chứa cả ba module.", "Spring Data JPA, Hibernate, Spring Security, Spring Session.", "WebSocket báo nạp ví thành công, Spring Mail gửi OTP và hóa đơn."], cls: "card--top" },
          { label: "Giao diện", title: "Next.js 16 · React 19 · TypeScript 5", items: ["**Ant Design 6** và **Tailwind CSS 4**.", "**Leaflet** và OpenStreetMap vẽ tuyến, điểm dừng.", "Chỉ hiện số máy chủ trả về, **không tự tính giá**."], cls: "card--top" },
          { label: "AI và dịch vụ ngoài", title: "FastAPI · ZaloPay · Gemini · Photon", items: ["**FastAPI** (Python) chạy hai mô hình AI.", "**ZaloPay** thử nghiệm để nạp ví, **Gemini** đọc ảnh căn cước.", "**Photon** đổi địa chỉ thành tọa độ cho tìm đường."], cls: "card--gold" },
        ],
        2,
      ) +
        note("**Công cụ:** Git và GitHub, Jira, Docker Compose, Swagger UI, Mailpit, JUnit 5, Vitest, Playwright, Visual Paradigm.", 4),
    ),
  ),
);

// 6. AI gợi ý hành trình: quy trình
const routeSteps = [
  ["Tìm trạm gần", "Haversine, quét 500 m rồi 1.000 m"],
  ["Tìm đường", "RAPTOR, tối đa 2 lần chuyển"],
  ["Tính cước", "Công thức duy nhất trên máy chủ, từng chặng"],
  ["Lọc Pareto", "Theo thời gian, cước và số lần chuyển"],
  ["Xếp hạng", "Mô hình logit đa thức trên FastAPI"],
];
parts.push(
  slide(
    "Chương II · AI gợi ý hành trình",
    "Bài toán và quy trình gợi ý hành trình",
    body(
      lead(
        "Cùng một điểm đi và điểm đến, mỗi người cần một câu trả lời khác: người **sắp trễ giờ** chọn cách nhanh nhất, người **ví còn ít tiền** chọn cách rẻ nhất, người **có vé tháng** không phải trả thêm cho chặng nào. Vì vậy hệ thống không chỉ tìm đường mà còn **xếp hạng theo từng hành khách**.",
      ) +
        `<div class="steps">${routeSteps
          .map(
            ([t, d], i) =>
              `${i ? '<span class="step-arrow">→</span>' : ""}<div class="step rv ${i === 4 ? "step--ai" : ""}" style="--i:${i + 1}"><b>BƯỚC ${i + 1}</b><h4>${esc(t)}</h4><p>${esc(d)}</p></div>`,
          )
          .join("")}</div>` +
        cards(
          [
            { title: "Kết quả cho hành khách", text: "Các phương án đi buýt và metro, mỗi phương án có bước đi bộ, lên xe, xuống xe, thời gian và cước. Một phương án gắn nhãn **Gợi ý cho bạn**." },
            { title: "Luôn có kết quả", text: "Dịch vụ AI lỗi thì máy chủ dùng **hàm điểm quy tắc** để xếp hạng, hành khách vẫn nhận kết quả bình thường." },
            { title: "Học từ lựa chọn thật", text: "Hành trình khách bấm mở được ghi làm **nhãn chọn**. Kết quả trả về được ký **HMAC-SHA256** để không bị sửa." },
          ],
          3,
          6,
        ),
    ),
  ),
);

// 7. AI gợi ý hành trình: mô hình
parts.push(
  slide(
    "Chương II · AI gợi ý hành trình",
    "Mô hình logit đa thức và cách đánh giá",
    body(
      `<div class="split">` +
        `<div class="formula-card">
              <h3>Xác suất hành khách chọn phương án j</h3>
              <div class="formula">
                <span class="f-lhs">P<sub>j</sub></span>
                <span class="f-eq">=</span>
                <span class="f-frac">
                  <span class="f-num">exp(V<sub>j</sub>)</span>
                  <span class="f-den">Σ<sub>k</sub> exp(V<sub>k</sub>)</span>
                </span>
              </div>
              <div class="formula">
                <span class="f-lhs">V<sub>j</sub></span>
                <span class="f-eq">=</span>
                <span>−(β<sub>1</sub>x<sub>1j</sub> + β<sub>2</sub>x<sub>2j</sub> + β<sub>3</sub>x<sub>3j</sub> + β<sub>4</sub>x<sub>4j</sub> + β<sub>5</sub>x<sub>5j</sub>)</span>
              </div>
              <ul class="formula-legend">
                <li><strong>x<sub>1</sub>, x<sub>2</sub>, x<sub>3</sub></strong>: số phút ngồi trên xe, chờ xe và đi bộ</li>
                <li><strong>x<sub>4</sub></strong>: số lần chuyển tuyến, <strong>x<sub>5</sub></strong>: cước phải trả, tính theo nghìn đồng</li>
                <li><strong>β<sub>1</sub> … β<sub>5</sub> ≥ 0</strong>: mức bất tiện, ước lượng bằng cực đại hợp lý (phương pháp Newton)</li>
              </ul>
            </div>` +
        `<div class="col">${[
          { title: "Cá nhân hóa", items: ["Có vé thời gian: hệ số cước bằng **0**.", "Nhanh nhất **×0,5**, cân bằng **×1**, tiết kiệm **×2**. Ví dưới 20.000đ nhân thêm **×1,5**.", "Loại đối tượng ưu đãi làm đổi hệ số **chờ, đi bộ, chuyển tuyến**."] },
          { title: "Đánh giá", items: ["Chỉ số **Top-1**, **MRR**, **NDCG@3** trên **800 truy vấn** kiểm tra.", "So với ba mốc: luôn nhanh nhất, luôn rẻ nhất, hàm điểm quy tắc."] },
          { title: "Quản lý phiên bản", items: ["Quản trị viên chọn dữ liệu, huấn luyện, xem báo cáo rồi mới **kích hoạt**.", "Mỗi lúc chỉ **một phiên bản** được dùng."] },
        ]
          .map((c, i) => card({ ...c, cls: "card--top" }, i + 1))
          .join("")}</div>` +
        `</div>`,
    ),
  ),
);

// 8. AI cảnh báo gian lận: đặc trưng và mô hình
parts.push(
  slide(
    "Chương II · AI cảnh báo gian lận",
    "UniPass Guard: bảy đặc trưng và hai mô hình",
    body(
      lead("Cổng soát vé chỉ xét **từng lượt quẹt**. Thẻ bị **dùng chung** hay mã QR bị **sao chép** chỉ lộ ra khi xét nhiều lượt quẹt của cùng một thẻ trong **24 giờ** gần nhất.") +
        `<div class="split split--wide-left">` +
        table(
          "96px 1fr",
          ["Ký hiệu", "Đặc trưng của mỗi thẻ"],
          [
            ["f1", "Số thiết bị khác nhau trong 10 phút"],
            ["f2", "Khoảng cách ngắn nhất giữa hai lượt quẹt (giây)"],
            ["f3", "Tốc độ suy ra lớn nhất: v = d ÷ Δt × 3,6 (km/h)"],
            ["f4", "Số cặp chuyến mở chồng nhau"],
            ["f5", "Số lượt quẹt bị từ chối vì QR hết hạn"],
            ["f6", "Số lượt quẹt bị từ chối"],
            ["f7", "Số lần quẹt lặp trên cùng thiết bị"],
          ],
          1,
        ) +
        `<div class="col">${[
          { label: "Chưa có nhãn", title: "Isolation Forest", text: "Không cần nhãn. Thẻ càng **dễ bị tách riêng** thì càng bất thường. 100 cây, mỗi cây 256 mẫu." },
          { label: "Đã có nhãn", title: "Random Forest", text: "Học từ cảnh báo nhân viên đã **xác nhận hoặc bác bỏ**. Gán trọng số lớp vì thẻ gian lận rất ít." },
          { label: "Kết quả", title: "Điểm rủi ro từ 0 đến 1", text: "Dùng để **xếp thứ tự** thẻ cần xem. Mỗi lần chạy tối đa **k cảnh báo**, mỗi cảnh báo tối đa **3 lý do**." },
        ]
          .map((c, i) => card({ ...c, cls: "card--top" }, i + 2))
          .join("")}</div>` +
        `</div>`,
    ),
  ),
);

// 9. AI cảnh báo gian lận: đánh giá và thăng cấp
parts.push(
  slide(
    "Chương II · AI cảnh báo gian lận",
    "Đánh giá, chọn ngưỡng và thăng cấp mô hình",
    body(
      `<div class="split">` +
        `<div class="col">${[
          { title: "Chia dữ liệu và chỉ số", items: ["Chia thẻ **70/15/15** cho huấn luyện, kiểm định, kiểm tra. Kiểm định chéo **5 phần**.", "Đo bằng **Precision, Recall, F1, F2, PR-AUC, Precision@k**.", "Không dùng độ chính xác chung: 1.000 thẻ có 10 thẻ gian lận, không cảnh báo thẻ nào vẫn **đúng 99%**."] },
          { title: "Chọn ngưỡng cảnh báo", items: ["Khi huấn luyện: chọn ngưỡng có chi phí nhỏ nhất **C = 5 × FN + 1 × FP**, vì bỏ sót hại hơn báo nhầm.", "Khi chạy: **τ = 1 − k ÷ N**, giới hạn theo số ca nhân viên xem được."] },
        ]
          .map((c, i) => card({ ...c, cls: "card--top" }, i))
          .join("")}</div>` +
        table(
          "44px 1fr",
          ["", "Sáu cổng chất lượng trước khi thăng cấp"],
          [
            ["1", "F2 không thấp hơn phiên bản đang chạy"],
            ["2", "Recall từ **0,80** trở lên"],
            ["3", "Precision@k từ **0,60** trở lên"],
            ["4", "Chênh lệch tỷ lệ cảnh báo giữa các nhóm không quá **2**"],
            ["5", "Đã chạy song song đủ **3 ngày** và không lỗi"],
            ["6", "Người duyệt **khác** người huấn luyện"],
          ],
          2,
        ) +
        `</div>` +
        note("**AI chỉ đề xuất.** Cảnh báo không khóa thẻ, không trừ hay hoàn tiền. Nhân viên có quyền chọn **xác nhận**, **báo nhầm** hoặc **bỏ qua**.", 4),
    ),
  ),
);

// 10. Đối tượng sử dụng
parts.push(
  slide(
    "Chương III",
    "Đối tượng sử dụng hệ thống",
    body(
      lead("Hệ thống có **22 use case chính** và **12 tác nhân**, phân quyền theo vai trò (**RBAC**). Hành khách là nhóm duy nhất tự đăng ký, tài khoản nhân viên do quản trị tạo.") +
        cards(
          [
            { label: "Hành khách", title: "Ba diện hành khách", items: ["**Thông thường:** trả giá vé theo công thức chung.", "**Ưu tiên:** học sinh, sinh viên, công nhân khu công nghiệp, giảm **50%** vé tháng.", "**Miễn vé:** người có công, khuyết tật, từ **đủ 60 tuổi**, trẻ em dưới 6 tuổi, hộ nghèo."] },
            { label: "Đơn vị vận hành", title: "Quầy, ga, tài xế và kế toán", items: ["Nhân viên quầy, ga, tài xế **ghi lượt quẹt**, nạp ví giúp khách.", "Kế toán nhà vận hành **xác nhận hoặc từ chối** sao kê của đơn vị mình."] },
            { label: "Cơ quan quản lý", title: "Trung tâm, Sở GTVT, Sở Tài chính", items: ["**Trung tâm QL&ĐH GT:** lập kỳ và duyệt cấp 1, do hai người khác nhau làm.", "**Sở GTVT:** duyệt cấp 2. **Sở Tài chính:** cùng duyệt cấp 2 khi kỳ có trợ giá."] },
            { label: "Quản trị, hỗ trợ và hệ thống ngoài", title: "Quản trị, hỗ trợ khách hàng", items: ["**Quản trị:** tạo tài khoản nhân viên, gán vai trò, huấn luyện và kích hoạt mô hình AI.", "**Hỗ trợ khách hàng:** xét hồ sơ ưu đãi, xác minh danh tính.", "**Thiết bị soát vé**, **ZaloPay**, **dịch vụ AI** gọi vào hệ thống."] },
          ],
          2,
          1,
        ),
    ),
  ),
);

// 11. Nhóm Thu
parts.push(
  slide(
    "Chương III · Nhóm Thu",
    "Ví, thẻ, vé và cước chuyến đi",
    body(
      cards(
        [
          { title: "Ví và nạp tiền", items: ["Nạp qua **ZaloPay** từ 10.000đ đến 20.000.000đ, bội số 1.000đ. Ví phải có **mã PIN**.", "Nạp xong xem **biên lai** gồm mã giao dịch và số dư sau giao dịch.", "Sổ ví **chỉ ghi thêm**, không sửa dòng cũ."] },
          { title: "Thẻ và mã QR", items: ["Mỗi tài khoản **một thẻ đang dùng**: thẻ ảo QR hoặc thẻ vật lý.", "Mã QR đổi sau **30 giây** để người khác không chụp màn hình rồi dùng chung.", "Mất thẻ thì **khóa thẻ cũ**, rồi **cấp thẻ mới**."] },
          { title: "Vé thời gian", items: ["Vé ngày **50.000đ**, vé tuần **200.000đ**, vé tháng **500.000đ** hoặc **250.000đ** cho diện ưu tiên.", "**Hủy vé** và nhận hoàn tiền vào ví.", "Gửi lại cùng một lệnh thanh toán **không trừ tiền hai lần**."] },
          { title: "Cước chuyến đi", items: ["**Buýt trả bằng ví:** giữ cước đến cuối tuyến khi lên, hoàn phần thừa khi xuống. Quên quẹt xuống thì không hoàn.", "**Metro trả bằng ví:** vào ga cần số dư từ {{8.000đ}}, ra ga trừ một lần đúng cặp ga.", "**Tiền mặt** tính đến cuối tuyến, làm tròn lên nghìn đồng. Buýt trọn trong **Vành đai 1** miễn cước đến 30/06/2027."] },
        ],
        2,
      ),
    ),
    "slide--dense",
  ),
);

// 12. Phân bổ DTi
parts.push(
  slide(
    "Chương III · Nhóm Thu",
    "Phân bổ doanh thu vé thời gian theo DTi",
    body(
      `<div class="split split--wide-left">` +
        `<div class="formula-card">
              <h3>Công thức DTi <span>QĐ 3316, Phụ lục I, mục 3.4</span></h3>
              <div class="formula">
                <span class="f-lhs">DT<sub>i</sub></span>
                <span class="f-eq">=</span>
                <span class="f-frac">
                  <span class="f-num">a<sub>i</sub> × G<sub>mở cửa</sub> + b<sub>i</sub> × G<sub>1 km</sub></span>
                  <span class="f-den">Σ<sub>j</sub> (a<sub>j</sub> × G<sub>mở cửa</sub> + b<sub>j</sub> × G<sub>1 km</sub>)</span>
                </span>
                <span class="f-eq">×</span>
                <span class="f-lhs">Giá vé</span>
              </div>
              <ul class="formula-legend">
                <li><strong>DT<sub>i</sub></strong>: phần tiền vé chia cho tuyến <strong>i</strong></li>
                <li><strong>a<sub>i</sub></strong>: số lần lên xe, <strong>b<sub>i</sub></strong>: cự ly đã đi trên tuyến i</li>
                <li><strong>G<sub>mở cửa</sub>, G<sub>1 km</sub></strong>: giá mở cửa và giá mỗi km của tuyến</li>
                <li>Mẫu số là tổng trọng số của <strong>mọi tuyến</strong> khách đã đi</li>
              </ul>
              <p class="formula-example">Vé <strong>300.000đ</strong>, trọng số metro <strong>651.200</strong>, buýt <strong>250.800</strong>: metro nhận <em class="kpi">216.585đ</em>, buýt nhận <em class="kpi">83.415đ</em>, cộng lại đúng <em class="kpi">300.000đ</em>.</p>
            </div>` +
        `<div class="col">${[
          { title: "Tổng luôn đúng giá vé", text: "Tính bằng **số nguyên**. Mỗi tuyến lấy phần nguyên, đồng lẻ còn lại thuộc về tuyến có **phần thập phân lớn hơn**." },
          { title: "Vé qua hai tháng", text: "Chia tiếp theo **số ngày hiệu lực** của từng tháng." },
          { title: "Vé chưa đi lần nào", text: "Không có trọng số nên tiền **chưa chia** cho đơn vị nào." },
          { title: "Vé lượt", text: "Được **cộng thẳng** cho đúng đơn vị và đúng tuyến, không qua DTi." },
        ]
          .map((c, i) => card({ ...c, cls: "card--top" }, i + 1))
          .join("")}</div>` +
        `</div>`,
    ),
  ),
);

// 13. Nhóm Đo
parts.push(
  slide(
    "Chương III · Nhóm Đo",
    "Mạng lưới, quẹt thẻ và chuyến đi",
    body(
      cards(
        [
          { title: "Mạng lưới và lịch chạy", items: ["Quản lý tuyến **buýt** và **metro**, điểm dừng, nhà ga và **lịch chạy**.", "Vẽ tuyến và điểm dừng trên **bản đồ** OpenStreetMap."] },
          { title: "Quẹt thẻ lên và xuống", items: ["Đọc mã QR bằng **camera**, hoặc dán mã rồi gửi quẹt. Kiểm tra mã còn mới và **đúng chữ ký**.", "Mất mạng gửi lại lượt cũ: trả **kết quả cũ**, không mở thêm chuyến, không giữ thêm tiền.", "Quẹt lên chuyến khác khi chuyến cũ chưa xuống: chuyến cũ được đóng như **quên quẹt xuống**."] },
          { title: "Tìm đường", items: ["Chọn điểm đi, điểm đến bằng **địa chỉ**, **bản đồ**, **vị trí của tôi** hoặc **tên trạm**.", "Hệ thống trả các hành trình đã **xếp hạng** bằng AI (Chương II)."] },
          { title: "Lịch sử chuyến đi và ca xe", items: ["Hành khách xem lại **các chuyến đã đi**.", "Tài xế **đăng nhập ca** trước khi đầu đọc trên xe nhận lượt quẹt."] },
        ],
        2,
      ),
    ),
  ),
);

// 14. Nhóm Xác minh và giám sát
parts.push(
  slide(
    "Chương III · Nhóm Xác minh và giám sát",
    "Căn cước, miễn giảm và thống kê",
    body(
      cards(
        [
          { title: "Xác thực căn cước", items: ["Hành khách chụp **hai mặt CCCD**, **Gemini** đọc ảnh và điền sẵn thông tin.", "Dưới 60 tuổi được **xác thực ngay**. Từ **đủ 60 tuổi** chờ nhân viên đối chiếu."] },
          { title: "Nộp hồ sơ miễn giảm", items: ["Chọn nhóm đối tượng, tải **giấy tờ minh chứng** và **ảnh khuôn mặt**.", "Mỗi tệp tối đa **5 MB**. Đang chờ duyệt thì chưa mua được vé tháng."] },
          { title: "Duyệt hồ sơ miễn giảm", items: ["Nhân viên đối chiếu giấy tờ và **khuôn mặt** với ảnh trên căn cước.", "**Duyệt** hoặc **từ chối kèm lý do**. Hồ sơ miễn giảm luôn do người duyệt."] },
          { title: "Thống kê quẹt thẻ", items: ["Màn thống kê **chia theo vai trò**: nhân viên Transerco chỉ xem chuyến buýt.", "**Không thống kê tiền doanh thu** để giữ bảo mật cho từng tổ chức."] },
        ],
        2,
      ),
    ),
  ),
);

// 15. Đăng nhập, Chia và Duyệt
parts.push(
  slide(
    "Chương III · Nhóm Đăng nhập, Chia và Duyệt",
    "Tài khoản, kỳ quyết toán, sao kê và duyệt hai cấp",
    body(
      cards(
        [
          { title: "Tài khoản", items: ["Hành khách đăng ký bằng họ tên, email, mật khẩu, xác minh bằng **mã OTP**.", "Nhân viên đăng nhập bằng **mật khẩu và OTP**, chỉ dùng chức năng của **vai trò** mình."] },
          { title: "Kỳ quyết toán", items: ["Mỗi tháng **một kỳ thường**, mã theo mẫu **CLR-20261001-001**.", "Kỳ đọc phân bổ từ nhóm **Thu** và cước vé lượt từ nhóm **Đo**, tạo dòng kỳ và sao kê, lưu **mã băm** dữ liệu đầu vào."] },
          { title: "Sao kê", items: ["Kế toán **xác nhận**, hoặc **từ chối** kèm lý do và tệp (tối đa 5 tệp, dưới 5 MB).", "Quá **5 ngày** không trả lời thì hệ thống **tự xác nhận**."] },
          { title: "Duyệt hai cấp", items: ["Cấp 1 **Trung tâm QL&ĐH GT**, cấp 2 **Sở GTVT** (Sở Tài chính cùng duyệt khi có trợ giá).", "**Người lập kỳ không tự duyệt**, mọi người duyệt phải khác nhau.", "Dữ liệu đầu vào đổi thì kỳ **tự bị từ chối**. Duyệt xong số liệu **không sửa được**."] },
        ],
        2,
      ),
    ),
    "slide--dense",
  ),
);

// 16. Kiến trúc
parts.push(`      <section class="slide slide--arch" data-slide>
        <div class="slide-frame">
${head("Chương IV", "Kiến trúc hệ thống")}
          <div class="slide-body arch arch--simple">
            <div class="arch-tier arch-tier--clients">
              <span class="arch-tier-label">Người dùng</span>
              <div class="arch-node arch-node--client"><b>Web</b><em class="arch-stack">Next.js 16 · React 19 · Ant Design 6</em><small>Hành khách, nhân viên, cổng soát vé</small></div>
              <div class="arch-node arch-node--client"><b>Thiết bị soát vé</b><em class="arch-stack">Token thiết bị</em><small>Gửi lượt quẹt lên và xuống</small></div>
            </div>

            <div class="arch-link"><span>REST API</span></div>

            <div class="arch-middle">
              <div class="arch-side">
                <div class="arch-node arch-node--ext"><b>ZaloPay Sandbox</b><em class="arch-stack">Cổng thanh toán</em><small>Nạp tiền vào ví</small></div>
                <div class="arch-node arch-node--ext"><b>Email</b><em class="arch-stack">Spring Mail</em><small>Mã OTP, hóa đơn</small></div>
              </div>
              <div class="arch-server">
                <div class="arch-server-title">Server<small>Spring Boot 3.4 · Java 21</small></div>
                <div class="arch-tech">
                  <span>Spring Web (REST)</span>
                  <span>Spring Security · Session</span>
                  <span>Spring Data JPA · Hibernate</span>
                  <span>WebSocket</span>
                </div>
              </div>
              <div class="arch-side">
                <div class="arch-node arch-node--ai"><b>Dịch vụ AI</b><em class="arch-stack">Python 3.12 · FastAPI</em><small>Gợi ý hành trình, cảnh báo gian lận</small></div>
                <div class="arch-node arch-node--ext"><b>Gemini · Photon</b><em class="arch-stack">Dịch vụ ngoài</em><small>Đọc CCCD, tìm địa chỉ</small></div>
              </div>
            </div>

            <div class="arch-link"><span>Lưu trữ</span></div>

            <div class="arch-tier arch-tier--data">
              <span class="arch-tier-label">Dữ liệu</span>
              <div class="arch-node arch-node--db"><b>PostgreSQL 16</b><em class="arch-stack">Flyway</em><small>Cơ sở dữ liệu chính</small></div>
              <div class="arch-node arch-node--db"><b>Redis 8</b><em class="arch-stack">Tín hiệu thông báo</em><small>Báo người dùng có thông báo mới</small></div>
            </div>
          </div>
        </div>
      </section>`);

// 17. Triển khai Render
parts.push(
  slide(
    "Chương IV",
    "Môi trường triển khai trên Render",
    body(
      lead("Bản triển khai chạy trên **Render**, cấu hình theo tệp **render.yaml** trong mã nguồn. Mỗi khối là một dịch vụ hoặc một kho dữ liệu riêng.") +
        cards(
          [
            { label: "Giao diện web", title: "unipass-web", text: "Next.js 16, gọi API theo URL của backend." },
            { label: "Backend", title: "unipass-server", text: "Spring Boot 3.4, Java 21, kiểm tra sẵn sàng qua **health readiness**." },
            { label: "Dịch vụ AI", title: "unipass-ai", text: "Python 3.12, FastAPI. **Không ghi tiền.**", cls: "card--gold" },
            { label: "Cơ sở dữ liệu", title: "unipass-db", text: "PostgreSQL 16 do Render quản lý." },
            { label: "Tín hiệu", title: "unipass-redis", text: "Redis 8 (Key Value), tín hiệu thông báo." },
          ].map((c) => ({ cls: "card--top", ...c })),
          5,
          1,
        ) +
        cards(
          [
            { title: "Các bước dựng", items: ["Tạo **unipass-db** và **unipass-redis**, rồi đồng bộ Blueprint từ **render.yaml**.", "Mỗi dịch vụ build bằng **Dockerfile** riêng trong server/, frontend/, api/.", "Đợi readiness của unipass-server báo **UP** rồi mở trang web."], cls: "card--soft" },
            { title: "Cấu hình", items: ["Khóa ký QR, mật khẩu, khóa dịch vụ ngoài điền trên Render, **không đưa vào kho mã**.", "Mail gửi qua **Resend API** vì gói miễn phí chặn SMTP cổng 587.", "API_URL của web trỏ tới địa chỉ công khai của unipass-server."], cls: "card--soft" },
          ],
          2,
          6,
        ),
    ),
    "slide--dense",
  ),
);

// 18–19. Giao diện
function shots(eyebrow, title, list) {
  const figs = list
    .map(
      ([file, h, p], i) =>
        `<figure class="shot rv" style="--i:${i}"><img src="${esc(img(file) || "")}" alt="${esc(h)}" /><figcaption><h3>${esc(h)}</h3><p>${rich(p)}</p></figcaption></figure>`,
    )
    .join("");
  return slide(eyebrow, title, body(figs, "shots"));
}
parts.push(
  shots("Chương IV", "Giao diện hành khách", [
    ["ui-home.png", "Trang chủ hành khách", "Mua vé ngày, tuần hoặc tháng liên thông ngay trên trang chủ, bên cạnh nạp tiền và chuyến đi."],
    ["ui-wallet.png", "Ví điện tử", "Số dư ví và nạp tiền qua ZaloPay, xác nhận bằng mã PIN."],
  ]),
);
parts.push(
  shots("Chương IV", "Giao diện chuyến đi và chốt kỳ", [
    ["ui-trips.png", "Chuyến đi của hành khách", "Các chuyến buýt và metro hành khách đã đi."],
    ["ui-clearing.png", "Chốt kỳ bù trừ", "Danh sách kỳ quyết toán, sao kê từng đơn vị và trạng thái duyệt hai cấp."],
  ]),
);

// 20. Kết quả
parts.push(
  slide(
    "Chương V",
    "Kết quả đạt được",
    body(
      lead("Cả **bốn mục tiêu** theo dòng tiền đã chạy được từ đầu đến cuối, trên dữ liệu mẫu và cổng thanh toán thử nghiệm, không dùng tiền thật.") +
        table(
          "220px 1fr",
          ["Mục tiêu", "Kết quả"],
          [
            ["Tài khoản", "Hành khách đăng ký, đăng nhập. Nhân viên đăng nhập bằng mật khẩu và OTP, phân quyền theo vai trò."],
            ["Thu tiền", "Một công thức giá trong máy chủ. Ví sổ cái chỉ ghi thêm, nạp qua ZaloPay. Bán vé ngày, tuần, tháng, hủy vé có hoàn tiền, không trừ tiền hai lần."],
            ["Đo chuyến đi", "Tuyến, điểm dừng, lịch chạy, bản đồ. Giữ và hoàn cước buýt, metro trừ khi ra ga, miễn cước Vành đai 1. Xác thực căn cước, duyệt miễn giảm, gợi ý hành trình."],
            ["Phân bổ doanh thu", "Vé thời gian chia theo tuyến và tháng, tổng bằng đúng giá vé. Vé lượt cộng thẳng cho đơn vị vận hành."],
            ["Chốt kỳ và duyệt", "Kỳ hằng tháng, sao kê theo nhà vận hành, hai cấp duyệt, người lập không tự duyệt. Thông báo trong ứng dụng và qua email."],
          ],
          1,
        ) +
        note("**Mới dừng ở mức thiết kế:** tiền mặt thu hộ trong bù trừ, trợ lý hội thoại, thẻ EMV, PostGIS, phân vùng bảng, chi trả qua Kho bạc, khiếu nại, báo cáo và dự báo.", 3),
    ),
    "slide--dense",
  ),
);

// 21. Khó khăn
parts.push(
  slide(
    "Chương V",
    "Khó khăn và cách giải quyết",
    body(
      table(
        "1fr 1.15fr",
        ["Khó khăn", "Cách giải quyết"],
        [
          ["Lúc đầu khó hiểu quy trình nghiệp vụ: tài khoản, vé, máy AFC, chia doanh thu.", "Đọc kỹ các văn bản do **UBND Thành phố** ban hành để hiểu chi tiết từng quy trình."],
          ["Không có tài liệu hay hệ thống tương tự cho quy trình **duyệt bù trừ** doanh thu.", "Đề xuất **duyệt hai cấp**, dựa trên tiêu chí an toàn, minh bạch, đảm bảo quyền lợi các bên."],
          ["Phát hiện gian lận cần **nhiều dữ liệu hơn**, ví dụ hình ảnh camera trên xe.", "Hiện huấn luyện trên **dữ liệu mô phỏng**. Các chỉ số cho thấy quy trình chạy đúng, chưa phản ánh hành khách thật."],
          ["Bài toán thống kê mơ hồ vì có nhiều vai trò: nhân viên, quản lý, hỗ trợ viên, kế toán.", "Chia màn thống kê **theo vai trò**. Nhân viên Transerco chỉ xem chuyến buýt, **không thống kê doanh thu** để bảo mật từng tổ chức."],
        ],
        1,
      ),
    ),
  ),
);

// 22. Hướng phát triển
parts.push(
  slide(
    "Chương V",
    "Hướng phát triển",
    body(
      lead("Xếp theo thứ tự ưu tiên: phần liên quan đến **tiền** làm trước, phần **mở rộng** làm sau.") +
        cards(
          [
            { num: 1, title: "Đóng chuyến theo thời gian", text: "Tự đóng chuyến quên quẹt xuống quá lâu, giữ nguyên tiền đã giữ." },
            { num: 2, title: "Tiền mặt thu hộ", text: "Đưa dòng tiền mặt vào kỳ và sao kê khi quy tắc được chốt." },
            { num: 3, title: "Chi trả qua Kho bạc", text: "Chuyển tiền cho nhà vận hành sau khi kỳ được duyệt." },
            { num: 4, title: "Khiếu nại và báo cáo", text: "Khiếu nại một chuyến hoặc một sao kê, báo cáo tổng hợp." },
            { num: 5, title: "Trợ lý hội thoại", text: "Tra giá, tuyến, điểm dừng. Chỉ gọi chức năng có sẵn, **không tự viết số tiền**." },
            { num: 6, title: "Đo hiệu năng và tải", text: "Đo thời gian đáp ứng, số người dùng đồng thời bằng công cụ chuyên dụng." },
            { num: 7, title: "Mở rộng kỹ thuật", text: "Thẻ EMV, PostGIS, phân vùng bảng, dự báo khi có đủ dữ liệu thật.", cls: "card--span" },
          ],
          3,
          1,
        ),
    ),
    "slide--dense",
  ),
);

// 23. Kết luận
parts.push(`      <section class="slide slide--closing" data-slide>
        <div class="slide-frame">
          <h2>KẾT LUẬN</h2>
          <p class="closing-text">
            <strong>UniPass</strong> đi trọn dòng tiền của vé liên thông Hà Nội: <strong>thu tiền</strong> đúng công thức,
            <strong>ghi lại từng chuyến đi</strong>, <strong>chia doanh thu đúng đến từng đồng</strong> và <strong>duyệt qua hai cấp</strong>.
            Hai bài toán AI, <strong>gợi ý hành trình</strong> và <strong>cảnh báo gian lận</strong>, chỉ đề xuất. Mọi số tiền vẫn do máy chủ tính.
          </p>
        </div>
      </section>`);

// 24. Cảm ơn
parts.push(`      <section class="slide slide--thanks" data-slide>
        <div class="slide-hero-bg" aria-hidden="true"></div>
        <div class="slide-frame slide-frame--hero">
          <h2 class="thanks-title">Em xin chân thành cảm ơn!</h2>
          <p class="thanks-sub">Cảm ơn quý thầy cô trong Hội đồng và cô <strong>ThS. Trịnh Thị Vân Anh</strong> đã lắng nghe và hướng dẫn nhóm.</p>
          <p class="thanks-sub">Nhóm rất mong nhận được góp ý của thầy cô.</p>
        </div>
      </section>`);

const total = parts.length;

const html = `<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>UniPass — Tóm tắt bảo vệ</title>
  <link rel="stylesheet" href="tom-tat-slides.css" />
</head>
<body>
  <div class="deck-chrome" aria-hidden="true">
    <button type="button" class="btn-fs" id="btn-fullscreen">Toàn màn hình (F)</button>
    <div class="progress-track"><div class="progress-fill" id="progress-fill"></div></div>
    <span class="page-pill" id="page-pill">01 / ${String(total).padStart(2, "0")}</span>
  </div>
  <div class="tap-prev" aria-hidden="true"></div>
  <div class="tap-next" aria-hidden="true"></div>

  <main class="deck">
${parts.join("\n\n")}
  </main>

  <script src="tom-tat-deck.js"></script>
</body>
</html>
`;

writeFileSync(outHtml, html, "utf8");
console.log(`Wrote ${outHtml} (${total} slides)`);
