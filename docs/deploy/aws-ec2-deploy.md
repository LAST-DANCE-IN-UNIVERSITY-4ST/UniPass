# Deploy UniPass lên AWS EC2 (Docker Compose + Nginx + HTTPS), từng bước

Mục tiêu: có một địa chỉ `https://<tên>.duckdns.org` chạy được UniPass để demo bảo vệ đồ án ngày 25/12/2026, **chi phí gần 0 đồng** (nằm trong credit của gói AWS Free), và học được các phần cốt lõi của AWS (VPC, Security Group, EC2, EBS, Elastic IP).

Đây là hướng dẫn, không có lệnh nào ở đây đã được chạy. Con số về gói Free và giá phải kiểm lại trên trang AWS ngay trước khi tạo tài khoản, vì AWS đổi chính sách. Tài liệu bổ sung cho `docs/deploy/backend-deploy.md` (Render, Oracle).

Cách đọc: mỗi bước có **một lệnh** và **kỳ vọng**. Lệnh chạy trên EC2 (qua SSH) trừ khi bước ghi "máy của bạn" hoặc "Console". Nếu kết quả khác kỳ vọng thì dừng, đừng chạy bước tiếp theo.

---

## 0. Kiến trúc và những gì sẽ chạy

```
Trình duyệt ──HTTPS 443──► Nginx (cài trên EC2, cổng 80/443)
                              │  proxy_pass http://127.0.0.1:3000
                              ▼
                         frontend (Next.js :3000)
                              │  rewrites /api/v1/*  (cùng origin, không cần CORS)
                              ▼
                         server (Spring Boot :8080) ──► postgres :5432
                                                   ├──► redis :6379
                                                   └──► mailpit :1025 (OTP)
```

Nguồn: `docker-compose.yml`, `frontend/Dockerfile`, `frontend/next.config.ts`, `docs/deploy/backend-deploy.md`.

Điểm khác với compose gốc:

| Việc | Lý do |
|---|---|
| Compose gốc **không có** service frontend và không có Nginx | Thêm bằng file `docker-compose.aws.yml` (bước 17), không sửa file gốc |
| Chỉ chạy `postgres redis mailpit server frontend` | `ai` đã tắt (profile `ai`). `logview` và `log-collector` bỏ đi để tiết kiệm RAM, và `log-collector` gắn `docker.sock` nên không nên để trên máy public |
| `server` publish `8080` ra mọi interface trong compose gốc | File override đổi thành `127.0.0.1:8080`, chỉ Nginx và máy chủ gọi được |
| Mailpit (OTP) chỉ gắn `127.0.0.1:8025` | Xem OTP qua SSH tunnel (bước 31), không mở ra Internet |

Ước tính chi phí (kiểm lại bằng AWS Pricing Calculator): EC2 `t3.small` khoảng 15 USD/tháng, IPv4 công khai khoảng 3,6 USD/tháng, EBS 20 GB gp3 khoảng 1,6 USD/tháng, tổng khoảng 20 USD. Credit của Free plan (khoảng 100 USD, tối đa khoảng 200 USD) đủ cho một tháng. **Free ở đây nghĩa là trừ vào credit, không phải 0 đồng nếu tài khoản không có credit.** Credit và Free plan chỉ dành cho khách hàng AWS mới. Spend limit tự động chỉ có trên Paid plan, nên trên Free plan bạn phải tự theo dõi (Bước 1).

---

## Phần A. Chuẩn bị trên AWS Console (không có lệnh)

### Bước 1. Tài khoản, project và theo dõi credit

Từ cuối năm 2026 AWS có quy trình đăng ký mới (Builder ID và project). Nguồn: [AWS reimagines the getting started experience](https://aws.amazon.com/blogs/aws/aws-reimagines-the-getting-started-experience/), [Create a project](https://docs.aws.amazon.com/accounts/latest/reference/create-project.html). Quy trình được triển khai dần theo từng khách hàng, nên màn hình của bạn có thể khác chút.

- Việc làm:
  1. Đăng ký AWS bằng Builder ID, chọn **Create new account** khi được hỏi. Free plan và credit chỉ dành cho khách hàng mới, tài khoản AWS cũ có thể không nhận được.
  2. Ở trang Builder Center nếu thấy "No projects", bấm **Create project**. Tên project chỉ dùng chữ, số và dấu chấm, ví dụ `unipass.demo`. Mỗi project có phần thanh toán riêng và hoạt động như một tài khoản con.
  3. Giữ **Free plan** (tự động cấp khoảng 100 USD credit, thêm tối đa khoảng 100 USD khi làm các bài hướng dẫn, chạy tối đa 6 tháng hoặc đến khi hết credit). **Không nâng lên Paid plan.**
  4. Vào **Billing, Credits** và ghi lại số credit cùng ngày hết hạn.
- Kỳ vọng: thấy credit còn lại và ngày hết hạn. Nếu không thấy credit, **dừng lại** và đọc điều kiện Free plan trên https://aws.amazon.com/free trước khi tạo EC2.
- **Spend limit (giới hạn chi tiêu tự động tắt tài nguyên) chỉ tạo được trên Paid plan** ([nguồn](https://builder.aws.com/content/3KhRoY1377bjJA9xiynASsbuSeq/aws-launched-hard-spend-limits-heres-how-they-work)). Vì vậy trên Free plan bạn **không có chặn tự động**. Tự đặt nhắc lịch kiểm tra Billing, Credits mỗi vài ngày, và làm Phần G ngay sau buổi bảo vệ.
- Chưa xác minh: có tạo được Budget cảnh báo email trên Free plan hay không. Nếu Billing có mục **Budgets**, tạo một Cost budget 5 USD với cảnh báo email ở 80%.

### Bước 2. Region và khóa SSH

- Việc làm: góc phải trên chọn Region **Asia Pacific (Singapore) ap-southeast-1**. Vào EC2, Key Pairs, Create key pair, tên `unipass-key`, loại ED25519, định dạng `.pem`. File tự tải về.
- Kỳ vọng: có file `unipass-key.pem` trên máy bạn. Đây là khóa riêng, không commit, không gửi vào chat.

### Bước 3. Security Group

- Việc làm: EC2, Security Groups, Create. Tên `unipass-sg`, VPC mặc định. Inbound rules đúng 3 dòng:

| Type | Port | Source |
|---|---|---|
| SSH | 22 | **My IP** (không để 0.0.0.0/0) |
| HTTP | 80 | 0.0.0.0/0 |
| HTTPS | 443 | 0.0.0.0/0 |

- Kỳ vọng: không có dòng nào cho 3000, 8080, 5432, 6379, 8025.

### Bước 4. Tạo EC2

- Việc làm: Launch instance với các lựa chọn sau.

| Mục | Giá trị |
|---|---|
| Name | `unipass` |
| AMI | Ubuntu Server 24.04 LTS |
| Instance type | `t3.small` (2 GB RAM), ghi "Free plan eligible". Nếu console không cho, chọn loại nhỏ nhất được ghi eligible và làm bước 7 với swap 4 GB |
| Key pair | `unipass-key` |
| Security group | `unipass-sg` |
| Storage | 20 GiB gp3, **Encrypted** |

- Kỳ vọng: Instance state là **Running**, status check **2/2 passed**.
- Vì sao không `t3.micro`: 1 GB RAM không đủ cho Spring Boot, Next.js, Postgres và Redis chạy cùng nhau, và build Maven cùng `npm run build` sẽ bị kill vì hết RAM.

### Bước 5. Elastic IP

- Việc làm: EC2, Elastic IPs, Allocate, rồi Associate với instance `unipass`.
- Kỳ vọng: instance có IP công khai cố định, **IP không đổi sau khi stop/start**. Ghi IP này lại (gọi là `<EIP>`).

### Bước 6. Tên miền miễn phí DuckDNS

- Việc làm: vào https://www.duckdns.org, đăng nhập, tạo subdomain (ví dụ `unipass-demo`), điền `<EIP>` vào ô current ip, bấm update.
- Kỳ vọng: có tên `unipass-demo.duckdns.org`. Kiểm tra ngay ở bước 8.

---

## Phần B. Chuẩn bị máy chủ

### Bước 7. Vào máy chủ bằng SSH

Chạy ở **máy của bạn**:

```bash
chmod 400 ~/Downloads/unipass-key.pem && ssh -i ~/Downloads/unipass-key.pem ubuntu@<EIP>
```

- Kỳ vọng: dấu nhắc đổi thành `ubuntu@ip-...:~$`. Hỏi "continue connecting" thì gõ `yes`. Nếu treo rồi timeout: kiểm tra Security Group dòng SSH có đúng IP hiện tại của bạn không (IP nhà mạng đổi thì phải sửa).

### Bước 8. Kiểm tra DNS

```bash
dig +short unipass-demo.duckdns.org
```

- Kỳ vọng: in ra đúng `<EIP>`. Nếu rỗng, đợi 1 đến 2 phút rồi chạy lại. Cài `dig` nếu thiếu: `sudo apt install -y dnsutils`. **Không làm bước 28 (cấp chứng chỉ) nếu DNS chưa đúng**, vì Let's Encrypt sẽ thất bại.

### Bước 9. Cập nhật hệ điều hành

```bash
sudo apt update && sudo apt -y upgrade
```

- Kỳ vọng: kết thúc không lỗi. Nếu hỏi khởi động lại dịch vụ, chọn mặc định (Enter).

### Bước 10. Tạo swap 2 GB

```bash
sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile && sudo mkswap /swapfile && sudo swapon /swapfile && echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
```

- Kỳ vọng: in `Setting up swapspace version 1...`. Kiểm tra bằng `free -h` thấy dòng `Swap: 2.0Gi`. Swap giúp bước build không bị kill khi thiếu RAM, và vẫn còn sau khi khởi động lại.

### Bước 11. Cài Docker Engine và Compose plugin

```bash
curl -fsSL https://get.docker.com | sudo sh
```

- Kỳ vọng: cuối cùng in phiên bản Docker (`Docker version ...`) và không có chữ `ERROR`. Script này là cách cài chính thức của Docker, hợp cho máy demo. Máy production nên cài từ apt repository theo tài liệu Docker.

### Bước 12. Cho user `ubuntu` chạy docker không cần sudo

```bash
sudo usermod -aG docker ubuntu && exit
```

Sau đó SSH lại bằng lệnh ở bước 7, rồi chạy:

```bash
docker run --rm hello-world
```

- Kỳ vọng: in `Hello from Docker!`. Nếu báo `permission denied`, bạn chưa đăng nhập lại.

### Bước 13. Cài Node (script `init-env.mjs` cần Node 18 trở lên) và tmux

```bash
sudo apt install -y nodejs tmux git && node --version
```

- Kỳ vọng: `v18.x` trở lên (Ubuntu 24.04 có 18.19). Node chỉ dùng để sinh file `.env`, không chạy ứng dụng.

---

## Phần C. Lấy mã và cấu hình

### Bước 14. Lấy mã nguồn

Repo là private, cách dễ nhất là HTTPS cộng Personal Access Token (nhập khi git hỏi mật khẩu, **không dán token vào file hay chat**):

```bash
git clone --depth 1 https://github.com/LAST-DANCE-IN-UNIVERSITY-4ST/UniPass.git ~/UniPass && cd ~/UniPass && git log --oneline -1
```

- Kỳ vọng: in commit mới nhất của nhánh mặc định. Muốn deploy nhánh khác, thêm `-b <tên-nhánh>` vào lệnh clone. Token nên chỉ có quyền đọc (read-only) cho đúng repo này và xóa sau 25/12.

### Bước 15. Sinh file `.env`

```bash
cd ~/UniPass && node scripts/init-env.mjs
```

- Kỳ vọng: script chỉ in **tên khóa** đã thêm, không in giá trị. Sau đó `ls -la .env` thấy file tồn tại. Mật khẩu và khóa bí mật được sinh ngẫu nhiên. Không `cat .env`, không commit file này.

### Bước 16. Sửa `.env` theo tên miền thật

Đặt biến `D` bằng tên miền của bạn rồi chạy một lệnh duy nhất:

```bash
D=unipass-demo.duckdns.org; sed -i \
  -e "s|^CORS_ALLOWED_ORIGINS=.*|CORS_ALLOWED_ORIGINS=https://$D|" \
  -e "s|^ZALOPAY_REDIRECT_URL=.*|ZALOPAY_REDIRECT_URL=https://$D/wallet/topup-result|" \
  -e "s|^STORAGE_PROVIDER=.*|STORAGE_PROVIDER=supabase|" \
  -e "s|^PAYMENT_DIRECT_TOPUP_ENABLED=.*|PAYMENT_DIRECT_TOPUP_ENABLED=false|" \
  ~/UniPass/.env && grep -c "$D" ~/UniPass/.env
```

- Kỳ vọng: in `2` (hai dòng chứa tên miền).
- Giải thích `STORAGE_PROVIDER`: mặc định là `cloudinary` và **server không khởi động nếu thiếu 3 khóa Cloudinary** (`scripts/init-env.mjs`). Đổi sang `supabase` để server lên được với giá trị giữ chỗ, đổi lại là tính năng tải ảnh/bằng chứng sẽ lỗi cho đến khi bạn có dịch vụ lưu tệp thật. Nếu cần tải ảnh khi demo, tạo tài khoản Cloudinary miễn phí, rồi dùng `nano ~/UniPass/.env` tự điền `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` và giữ `STORAGE_PROVIDER=cloudinary`.
- `ZALOPAY_*`: mặc định đã là Sandbox công khai (tiền giả lập). Callback công khai `ZALOPAY_CALLBACK_URL` để trống thì hệ thống tự hỏi trạng thái khi khách quay lại trang kết quả.
- Dữ liệu demo: các cờ `SEED_*` mặc định đã `true`, nên tài khoản và dữ liệu demo tự có. Tài khoản mẫu xem trong `docs/overview/`.

### Bước 17. Tạo file override `docker-compose.aws.yml`

File này **chỉ nằm trên máy chủ**, không commit. Nó thêm frontend, khóa cổng và bật tự khởi động lại:

```bash
cat > ~/UniPass/docker-compose.aws.yml <<'EOF'
services:
  postgres:
    restart: unless-stopped
  redis:
    restart: unless-stopped
  mailpit:
    restart: unless-stopped
  server:
    restart: unless-stopped
    ports: !override
      - "127.0.0.1:8080:8080"
  frontend:
    build:
      context: ./frontend
      dockerfile: Dockerfile
      args:
        API_URL: http://server:8080
        NEXT_PUBLIC_API_BASE_PATH: /api/v1
        NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN: unipass.local
    image: unipass-frontend:local
    restart: unless-stopped
    ports:
      - "127.0.0.1:3000:3000"
    depends_on:
      server:
        condition: service_healthy
EOF
```

- Kỳ vọng: không in gì. `NEXT_PUBLIC_API_BASE_PATH` phải bằng `API_BASE_PATH` trong `.env` (mặc định `/api/v1`). `ports: !override` cần Docker Compose v2.24 trở lên, bản cài từ bước 11 đủ.

### Bước 18. Cho Compose tự đọc cả hai file

```bash
echo 'COMPOSE_FILE=docker-compose.yml:docker-compose.aws.yml' >> ~/UniPass/.env && cd ~/UniPass && docker compose config --services
```

- Kỳ vọng: in danh sách service gồm `postgres`, `server`, `mailpit`, `redis`, `frontend`, `logview`, `log-collector` (profile `ai` không hiện). Có `frontend` nghĩa là override đã nhận. Nếu lỗi YAML, kiểm tra thụt lề ở bước 17.

---

## Phần D. Build và chạy

### Bước 19. Mở phiên tmux rồi build

Build mất khoảng 10 đến 25 phút trên máy nhỏ. Chạy trong tmux để mất mạng SSH không làm hỏng build:

```bash
tmux new -s deploy -d 'cd ~/UniPass && docker compose build server frontend 2>&1 | tee ~/build.log' && tail -f ~/build.log
```

- Kỳ vọng: log chạy Maven rồi `npm ci`, `npm run build`, kết thúc bằng `naming to docker.io/library/unipass-server:local` và `unipass-frontend:local`. Thoát `tail` bằng Ctrl+C (build vẫn chạy). Nếu thấy `Killed` hoặc `exit code 137`: hết RAM, kiểm tra swap (`free -h`) và chạy lại bước này.

### Bước 20. Khởi động các dịch vụ

```bash
cd ~/UniPass && docker compose up -d postgres redis mailpit server frontend
```

- Kỳ vọng: 5 container được tạo. Chạy `docker compose ps` đợi 1 đến 2 phút: `postgres` và `server` có trạng thái `healthy`. Flyway chạy migration và seed ở lần khởi động đầu nên `server` lâu hơn bình thường. Nếu `server` thoát, xem `docker compose logs server --tail 80`.

### Bước 21. Kiểm tra backend

```bash
curl -s http://127.0.0.1:8080/actuator/health/readiness
```

- Kỳ vọng: `{"status":"UP"}`.

### Bước 22. Kiểm tra frontend

```bash
curl -s -o /dev/null -w "%{http_code}\n" http://127.0.0.1:3000/
```

- Kỳ vọng: `200` (hoặc `307` nếu trang chủ chuyển hướng sang trang đăng nhập). Mã `5xx`: xem `docker compose logs frontend --tail 50`.

---

## Phần E. Nginx và HTTPS

### Bước 23. Cài Nginx

```bash
sudo apt install -y nginx
```

- Kỳ vọng: `systemctl is-active nginx` in `active`. Mở `http://<EIP>` trên trình duyệt thấy trang "Welcome to nginx".

### Bước 24. Viết cấu hình site cho UniPass

Thay `unipass-demo.duckdns.org` bằng tên miền của bạn:

```bash
sudo tee /etc/nginx/sites-available/unipass >/dev/null <<'EOF'
server {
    listen 80;
    listen [::]:80;
    server_name unipass-demo.duckdns.org;

    client_max_body_size 20m;

    location / {
        proxy_pass http://127.0.0.1:3000;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
        # Luồng thông báo SSE và OCR chờ Gemini lâu: không đệm, không ngắt sớm.
        proxy_buffering off;
        proxy_read_timeout 300s;
    }
}
EOF
```

- Kỳ vọng: không in gì. Một upstream duy nhất là Next.js vì Next đã chuyển tiếp `/api/v1/*` sang backend (cùng origin, cookie `SESSION` hoạt động, không cần CORS). `client_max_body_size` cho phép tải ảnh thẻ và CCCD. `proxy_read_timeout 300s` khớp thời gian chờ OCR dài của `frontend/next.config.ts`.

### Bước 25. Bật site và nạp lại Nginx

```bash
sudo ln -sf /etc/nginx/sites-available/unipass /etc/nginx/sites-enabled/unipass && sudo rm -f /etc/nginx/sites-enabled/default && sudo nginx -t && sudo systemctl reload nginx
```

- Kỳ vọng: `nginx: configuration file ... test is successful` rồi không lỗi. Nếu `test failed`, đọc dòng lỗi (thường thiếu dấu `;`).

### Bước 26. Kiểm tra qua tên miền (HTTP)

```bash
curl -sI http://unipass-demo.duckdns.org | head -1
```

- Kỳ vọng: `HTTP/1.1 200 OK` (hoặc `307`). Mở bằng trình duyệt thấy giao diện UniPass.

### Bước 27. Cài Certbot

```bash
sudo apt install -y certbot python3-certbot-nginx
```

- Kỳ vọng: `certbot --version` in số phiên bản.

### Bước 28. Cấp chứng chỉ HTTPS (Let's Encrypt, miễn phí)

```bash
sudo certbot --nginx -d unipass-demo.duckdns.org -m <email-của-bạn> --agree-tos --redirect -n
```

- Kỳ vọng: `Successfully received certificate` và `Successfully deployed certificate`. Certbot tự thêm khối `listen 443 ssl` và chuyển hướng 80 sang 443. Lỗi `Timeout during connect` nghĩa là DNS chưa đúng (bước 8) hoặc Security Group thiếu cổng 80.

### Bước 29. Kiểm tra gia hạn tự động

```bash
sudo certbot renew --dry-run
```

- Kỳ vọng: `Congratulations, all simulated renewals succeeded`. Chứng chỉ sống 90 ngày, timer của certbot tự gia hạn.

### Bước 30. Kiểm tra cuối từ máy của bạn

Chạy ở **máy của bạn**:

```bash
curl -sI https://unipass-demo.duckdns.org | head -1
```

- Kỳ vọng: `HTTP/2 200` (hoặc `307`). Mở trình duyệt thấy ổ khóa. Đăng nhập thử một tài khoản demo.

---

## Phần F. Dùng và vận hành

### Bước 31. Đọc mã OTP trong Mailpit (SSH tunnel)

OTP gửi vào Mailpit, giao diện chỉ gắn `127.0.0.1` trên máy chủ. Chạy ở **máy của bạn**:

```bash
ssh -i ~/Downloads/unipass-key.pem -L 8025:127.0.0.1:8025 ubuntu@<EIP>
```

- Kỳ vọng: giữ phiên SSH mở, vào `http://localhost:8025` trên máy bạn thấy hộp thư Mailpit và mail OTP khi đăng nhập hoặc đăng ký. Nếu muốn mail thật tới Gmail, đổi sang SMTP ngoài (cần duyệt thêm dịch vụ); với buổi bảo vệ, Mailpit qua tunnel là đủ và an toàn hơn.

### Bước 32. Xác nhận các cổng nội bộ bị đóng

Chạy ở **máy của bạn**:

```bash
for p in 3000 8080 5432 6379 8025 1025; do nc -zv -w3 <EIP> $p 2>&1 | tail -1; done
```

- Kỳ vọng: cả 6 dòng báo timeout hoặc `failed`. Dòng nào báo `succeeded` là lỗ hổng: sửa Security Group và kiểm tra `docker compose ps` xem cổng có gắn `127.0.0.1` không.

### Bước 33. Sao lưu CSDL hằng ngày

```bash
mkdir -p ~/backup && (crontab -l 2>/dev/null; echo '0 2 * * * cd ~/UniPass && docker compose exec -T postgres sh -c '"'"'pg_dump -U "$POSTGRES_USER" "$POSTGRES_DB"'"'"' | gzip > ~/backup/unipass-$(date +\%F).sql.gz && find ~/backup -mtime +7 -delete') | crontab -
```

- Kỳ vọng: `crontab -l` có dòng lệnh vừa thêm. Thử ngay một lần bằng cách chạy phần `docker compose exec ... | gzip > ~/backup/test.sql.gz` rồi `ls -lh ~/backup` thấy file lớn hơn 0 byte. Trước ngày bảo vệ, tải một bản về laptop bằng `scp`. Có thể tạo thêm EBS snapshot trong Console (rẻ, tính theo dung lượng dùng).

### Bước 34. Thử khởi động lại máy

```bash
sudo reboot
```

Đợi 1 phút, SSH lại rồi chạy:

```bash
cd ~/UniPass && docker compose ps
```

- Kỳ vọng: `postgres`, `redis`, `mailpit`, `server`, `frontend` tự lên lại nhờ `restart: unless-stopped`, `server` chuyển `healthy` sau vài phút, và Nginx tự chạy. Làm bước này **một tuần trước ngày bảo vệ** để còn thời gian sửa.

### Bước 35. Cập nhật mã khi có thay đổi

```bash
cd ~/UniPass && git pull && docker compose build server frontend && docker compose up -d server frontend
```

- Kỳ vọng: build xong, hai container được tạo lại, readiness (bước 21) báo `UP`. Migration Flyway mới tự chạy khi `server` khởi động. **Không deploy trong 3 ngày cuối trước buổi bảo vệ.**

---

## Phần G. Sau 25/12: tắt hết để không tốn tiền

Làm theo đúng thứ tự trong Console, vì Elastic IP không gắn vào instance vẫn bị tính tiền.

1. EC2, Instances, Terminate instance `unipass` (xóa luôn EBS nếu "Delete on termination" bật, kiểm tra tab Storage).
2. EC2, Elastic IPs, Disassociate rồi **Release**.
3. EC2, Snapshots và Volumes: xóa mọi thứ còn lại.
4. Billing, Cost Explorer: ngày hôm sau xác nhận chi phí ngày bằng 0.
5. Nếu không dùng nữa, xóa luôn project (trang AWS Settings, https://settings.aws.com) để chắc chắn không còn tài nguyên chạy ngầm. Xem [tài liệu project](https://docs.aws.amazon.com/accounts/latest/reference/create-project.html) về cách xóa, vì mình chưa kiểm chứng thao tác này.
6. Xóa Personal Access Token GitHub đã tạo ở bước 14 và subdomain DuckDNS nếu không dùng nữa.

---

## Phụ lục A. Phương án rẻ hoặc nhanh hơn

| Phương án | Chi phí | Thời gian làm | Khi nào chọn |
|---|---|---|---|
| **AWS EC2 như hướng dẫn trên** | Trừ vào credit | 2 đến 3 giờ | Muốn học AWS thật, ổn định cho cả buổi bảo vệ |
| **Chạy trên laptop và đưa ra Internet bằng Cloudflare Quick Tunnel** | 0 đồng | 10 phút | Làm **phương án dự phòng** khi mạng hoặc EC2 gặp sự cố ngay buổi demo |
| Oracle Cloud Always Free | 0 đồng | Nửa ngày | Chưa xác minh hạn mức hiện hành (xem `backend-deploy.md`), đăng ký cần thẻ và thường bị từ chối |
| Render | 0 đồng | 1 đến 2 giờ | Postgres hết hạn sau 30 ngày, dịch vụ ngủ sau 15 phút, không có SMTP; chỉ dùng khi hết cách |

### Phụ lục A1. Phương án dự phòng: laptop và Cloudflare Quick Tunnel

Trên laptop, chạy backend bằng `bash scripts/unipass.sh start` và web bằng `cd frontend && npm run dev`. Sau đó (cần cài `cloudflared`, công cụ này **chưa nằm trong danh sách đã duyệt** của `docs/agent/orchestrator.md`, bạn cần duyệt trước khi dùng):

```bash
cloudflared tunnel --url http://localhost:3000
```

- Kỳ vọng: in một địa chỉ `https://<ngẫu-nhiên>.trycloudflare.com`. Mở được UniPass từ điện thoại hoặc máy khác. Địa chỉ đổi mỗi lần chạy, và laptop phải bật, nên chỉ dùng để dự phòng. Nhớ đặt `CORS_ALLOWED_ORIGINS` và `ZALOPAY_REDIRECT_URL` theo địa chỉ mới nếu cần.

---

## Phụ lục B. Lỗi thường gặp

| Hiện tượng | Nguyên nhân thường gặp | Cách xử lý |
|---|---|---|
| Build bị `Killed` hoặc `137` | Hết RAM | Kiểm tra swap (`free -h`), chạy lại bước 19; build từng service: `docker compose build server` rồi `docker compose build frontend` |
| `server` thoát ngay, log nói thiếu Cloudinary | `STORAGE_PROVIDER=cloudinary` mà chưa có khóa | Bước 16: đổi sang `supabase` hoặc điền khóa Cloudinary, rồi `docker compose up -d server` |
| Đăng nhập xong bị văng, báo CSRF hoặc 403 | Sai `CORS_ALLOWED_ORIGINS` (không đúng `https://<tên-miền>`) | Sửa `.env` rồi `docker compose up -d server` để nạp lại biến |
| Trang trắng hoặc API trả 502 | `API_URL` lúc build sai, frontend không gọi được backend | Build lại frontend: `docker compose build frontend && docker compose up -d frontend` (rewrites được cố định lúc build) |
| Certbot báo `Timeout during connect` | DNS chưa trỏ đúng hoặc Security Group thiếu cổng 80 | Làm lại bước 8 và bước 3 |
| Không SSH được nữa | IP nhà bạn đổi nên Security Group chặn | Console: sửa nguồn của dòng SSH thành My IP mới |
| Hóa đơn tăng bất ngờ | Quên Elastic IP hoặc EBS sau khi tắt máy | Làm Phần G, kiểm tra Billing |

## Phụ lục C. Việc chưa kiểm chứng

- Cookie phiên `SESSION` được backend gắn cờ `Secure` khi request tới backend là HTTPS (`SessionConfig.java`). Với chuỗi Nginx, Next.js, backend, backend nhìn thấy HTTP nội bộ nên cờ này có thể không được gắn. Đăng nhập vẫn chạy qua HTTPS, nhưng cần kiểm tra thực tế bằng DevTools (tab Application, Cookies) sau khi deploy.
- Thư mục ảnh thẻ vật lý `PHYSICAL_CARD_UPLOAD_DIR` nằm trong container `server` chạy `read_only` (compose gốc chỉ có `/tmp` ghi được). Cần thử tải ảnh thẻ sau khi deploy và ghi lại kết quả.
- Nginx, Certbot, DuckDNS, Cloudflare Tunnel chưa nằm trong danh sách công cụ đã duyệt của `docs/agent/orchestrator.md`. Việc dùng chúng ở đây dựa trên yêu cầu của người vận hành.
- Giá và hạn mức Free plan lấy từ các trang AWS và Builder Center tìm được ngày 25/11/2026 (một số là bài cộng đồng), cần đối chiếu trang https://aws.amazon.com/free trước khi tạo tài nguyên. Các nguồn lệch nhau về ngày ra mắt quy trình đăng ký mới (tháng 9 hoặc tháng 10/2026).
- Trên Free plan: chưa kiểm chứng việc tạo Budget cảnh báo email, và thao tác xóa project.
- Các bước tạo EC2, Security Group, Elastic IP ở Phần A mô tả theo AWS Console quen thuộc. Trong quy trình project mới, các mục này có thể nằm sau một bước chọn project hoặc Region, và tên menu có thể khác.
