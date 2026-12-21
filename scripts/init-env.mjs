#!/usr/bin/env node
// Creates or completes .env for local development. Run from the repo root: node scripts/init-env.mjs [directory]
// - Copies .env.example to .env when .env is missing.
// - Adds every missing or empty key: fixed defaults for non-secret settings, random values for secrets.
// - Probes Docker once: when the host refuses `no-new-privileges` (snap Docker with AppArmor: "exec ...: operation not permitted"),
//   sets SERVER_NO_NEW_PRIVILEGES=false so the API container can start.
// - Never overwrites a value that is already set. Never prints a value, only key names.
// - Adds missing keys (secrets left empty) to .env.example so a fresh clone sees the full list.
// Works the same on Ubuntu, macOS and Windows. Needs Node 18+.
import { execFileSync } from "node:child_process";
import { generateKeyPairSync, randomBytes } from "node:crypto";
import { existsSync, readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";

const DIR = process.argv[2] ?? ".";
const ENV = join(DIR, ".env");
const EXAMPLE = join(DIR, ".env.example");

// key, default value (a number = size in bytes of a random secret), comment
const KEYS = [
  ["POSTGRES_DB", "unipass", "Database name"],
  ["POSTGRES_USER", "unipass", "Table owner, used by Flyway"],
  ["POSTGRES_PASSWORD", 24, "Password of POSTGRES_USER"],
  ["POSTGRES_APP_USER", "unipass_app", "Application role. Keep unipass_app"],
  ["POSTGRES_APP_PASSWORD", 24, "Password of the application role. Different from POSTGRES_PASSWORD"],
  ["POSTGRES_PORT", "5432", "Host port of Postgres"],
  ["SERVER_PORT", "8080", "Host port of the API"],
  ["API_BASE_PATH", "/api/v1", "Prefix of every controller path. Starts with /, no trailing /"],
  // Login and sessions (srs-01 UP-IAM-12, 13, 14, 22, 23, 24, 26). Durations use Spring Boot format.
  ["AUTH_STAFF_SESSION_IDLE_TIMEOUT", "30m", "Staff session idle timeout"],
  ["AUTH_STAFF_SESSION_MAX_LIFETIME", "8h", "Staff session maximum age"],
  ["AUTH_PASSENGER_SESSION_MAX_LIFETIME", "30d", "Passenger session maximum age"],
  ["AUTH_STAFF_LOGIN_OTP_ENABLED", "true", "Staff need an email OTP to log in (false = demo only)"],
  ["AUTH_OTP_TTL", "3m", "OTP lifetime"],
  ["AUTH_OTP_MAX_FAILED_ATTEMPTS", "5", "Wrong codes before an OTP is void"],
  ["AUTH_OTP_RESEND_INTERVAL", "60s", "Minimum time between two OTP mails"],
  ["AUTH_OTP_SEND_WINDOW", "15m", "Window of the OTP send limit"],
  ["AUTH_OTP_MAX_SENDS_PER_WINDOW", "5", "OTP mails allowed per window"],
  ["AUTH_LOGIN_MAX_FAILED_ATTEMPTS", "5", "Wrong passwords before the account locks"],
  ["AUTH_LOGIN_LOCK_DURATION", "15m", "Lock duration"],
  ["AUTH_PASSENGER_PENDING_REUSE_AFTER", "24h", "Age after which a PENDING sign-up email can sign up again"],
  ["MAIL_HOST", "localhost", "OTP mail. Dev: Mailpit from docker compose"],
  ["MAIL_PORT", "1025", "Mailpit SMTP port"],
  ["MAIL_FROM", "no-reply@unipass.local", "Sender of OTP mails"],
  ["WEB_BASE_URL", "http://localhost:3000", "Address of the web that the buttons in a mail open; the public web address on deploy (UNI-98)"],
  ["CORS_ALLOWED_ORIGINS", "http://localhost:3000", "Comma-separated web origins allowed to send the session cookie"],
  ["SEED_STAFF_EMAIL_DOMAIN", "unipass.local", "Email domain of the seed staff accounts"],
  // Card module (UNI-28): the Ed25519 pair signs and verifies the 30-second QR; the pepper keys the HMAC of card tokens.
  ["FARE_MEDIUM_QR_SIGNING_KEY", "ed25519-private", "Ed25519 private key (PKCS#8, Base64) that signs the 30-second QR of a virtual card"],
  ["FARE_MEDIUM_QR_PUBLIC_KEY", "ed25519-public", "Matching public key (X.509, Base64); gates verify the QR with it"],
  ["FARE_MEDIUM_TOKEN_PEPPER", 32, "Secret that keys the HMAC of card UIDs and tokens"],
  ["FARE_MEDIUM_QR_KEY_REF", "v1", "Version label of the QR signing key, stored in tblFareMedium.KeyRef"],
  ["FARE_MEDIUM_QR_TTL_SECONDS", "30", "Seconds a virtual-card QR stays valid (UNI-28 Q8; locked default 30)"],
  // Physical card requests (UNI-32 Q1): local folder for the three uploaded photos, and the pepper for the CCCD hash.
  ["PHYSICAL_CARD_UPLOAD_DIR", "./uploads/physical-card", "Local folder the three uploaded card photos are written to"],
  ["PHYSICAL_CARD_ID_NUMBER_PEPPER", 32, "Secret that keys the HMAC of CCCD numbers on physical card requests"],
  // ZaloPay Sandbox (UNI-79). The FAQ publishes one public sandbox app; replace the three credentials for a private app.
  // Source: https://developer.zalopay.vn/v2/reference/faq/overview.html
  ["ZALOPAY_ENABLED", "true", "true turns on top-up through the ZaloPay Sandbox; false refuses gateway top-up requests"],
  ["ZALOPAY_APP_ID", "553", "Public sandbox app_id from the ZaloPay FAQ. Replace for a private merchant app"],
  ["ZALOPAY_KEY1", "9phuAOYhan4urywHTh0ndEXiV3pKHr5Q", "Public sandbox key1 (create and query MAC). Replace for a private app"],
  ["ZALOPAY_KEY2", "Iyz2habzyr7AG8SgvoBCbKwKi3UzlLi3", "Public sandbox key2 (callback MAC). Replace for a private app"],
  ["ZALOPAY_CREATE_URL", "https://sb-openapi.zalopay.vn/v2/create", "ZaloPay Sandbox create-order endpoint"],
  ["ZALOPAY_QUERY_URL", "https://sb-openapi.zalopay.vn/v2/query", "ZaloPay Sandbox order-status endpoint"],
  ["ZALOPAY_REDIRECT_URL", "http://localhost:3000/wallet/topup-result", "Frontend page the browser returns to after paying"],
  ["ZALOPAY_CALLBACK_URL", "", "Public callback URL. Empty on a machine ZaloPay cannot reach; the return page queries status instead"],
  ["ZALOPAY_EXPIRE_MINUTES", "15", "Minutes a top-up request stays open (UNI-79 Q12)"],
  ["ZALOPAY_RECONCILE_DELAY_SECONDS", "10", "Seconds between background checks of open ZaloPay top-ups (UNI-83)"],
  ["ZALOPAY_RECONCILE_BATCH_SIZE", "100", "Open top-ups one background check asks ZaloPay about (UNI-83)"],
  ["ZALOPAY_ALLOW_PRODUCTION", "false", "true lets this process call a ZaloPay host other than sb-openapi.zalopay.vn and take real money. Leave false for the sandbox"],
  ["PAYMENT_DIRECT_TOPUP_ENABLED", "false", "true keeps the old top-up that credits the wallet without a gateway (dev and automated runs only, UNI-79 Q22)"],
  // Ticket-recommendation AI scorer (UNI-37, ADR-0003 "Sửa đổi 2026-11-02"): base URL of the FastAPI service and its HTTP timeout.
  ["AI_RECOMMENDATION_SERVICE_URL", "http://localhost:8000", "Base URL of the FastAPI ticket-recommendation scorer"],
  ["AI_RECOMMENDATION_TIMEOUT_MS", "2000", "HTTP timeout (ms) calling the AI scorer before falling back to a neutral probability"],
  ["AI_TRAIN_TIMEOUT_MS", "60000", "HTTP timeout (ms) of the journey-ranking retraining call"],
  // Journey recommendation (UNI-91): radii in metres, times in minutes, integer ranking weights.
  ["JOURNEY_SEARCH_RADIUS_1_M", "500", "First stop search radius (m)"],
  ["JOURNEY_SEARCH_RADIUS_2_M", "1000", "Wider stop search radius (m), used only when the first finds no stop"],
  ["JOURNEY_MAX_NEARBY_STOPS", "7", "Most nearby stops used per search"],
  ["JOURNEY_TRANSFER_RADIUS_M", "200", "Longest walk (m) between two stops to change route"],
  ["JOURNEY_FAR_WALK_M", "500", "A walk longer than this (m) is labelled farther than 500 m"],
  ["JOURNEY_WALK_M_PER_MIN", "80", "Walking speed in metres per minute"],
  ["JOURNEY_BUS_KMH", "18", "Estimated bus speed (km/h)"],
  ["JOURNEY_METRO_KMH", "35", "Estimated metro speed (km/h)"],
  ["JOURNEY_BUS_HEADWAY_MIN", "10", "Estimated bus headway (min); the wait is half of it (demo value)"],
  ["JOURNEY_METRO_HEADWAY_MIN", "6", "Estimated metro headway (min); the wait is half of it (demo value)"],
  ["JOURNEY_MAX_TRANSFERS", "2", "Most transfers in a journey"],
  ["JOURNEY_MAX_CANDIDATES", "5", "Candidates kept after the Pareto filter"],
  ["JOURNEY_MAX_RESULTS", "5", "Journeys returned to the passenger"],
  ["JOURNEY_LOW_WALLET_VND", "20000", "Wallet balance (VND) below which the cost weight is raised"],
  ["JOURNEY_W_IN_VEHICLE", "1000000", "Ranking weight per in-vehicle minute (micro-minutes)"],
  ["JOURNEY_W_WAIT", "2000000", "Ranking weight per waiting minute (micro-minutes)"],
  ["JOURNEY_W_WALK", "2000000", "Ranking weight per walking minute (micro-minutes)"],
  ["JOURNEY_W_TRANSFER", "15000000", "Ranking weight per transfer (micro-minutes)"],
  ["JOURNEY_W_COST_PER_VND", "3891", "Ranking weight per VND of fare (micro-minutes)"],
  ["JOURNEY_PRIORITY_FASTEST_PCT", "50", "Cost weight factor in percent for the fastest priority"],
  ["JOURNEY_PRIORITY_BALANCED_PCT", "100", "Cost weight factor in percent for the balanced priority"],
  ["JOURNEY_PRIORITY_SAVER_PCT", "200", "Cost weight factor in percent for the saver priority"],
  ["JOURNEY_LOW_WALLET_COST_PCT", "150", "Cost weight factor in percent when the wallet is low"],
  ["JOURNEY_RANKING_MODE", "MODEL", "MODEL asks the AI ranking service, RULE uses the fixed weights"],
  // UniPass Guard (UNI-97): every value is a demo value chosen by the operator (SPECS Q8, Q9, Q32, Q35, Q42).
  ["GUARD_ALERTS_PER_RUN_BUS", "20", "k of the bus team: most alerts a scoring run may raise for the BUS model, demo value (UNI-97 Q57, Q71)"],
  ["GUARD_ALERTS_PER_RUN_METRO", "20", "k of the metro team: most alerts a scoring run may raise for the METRO model, demo value (UNI-97 Q57, Q71)"],
  ["GUARD_COST_FN", "5", "Cost of one missed fraud when choosing the cheapest threshold (UNI-97 Q9)"],
  ["GUARD_COST_FP", "1", "Cost of one false alarm when choosing the cheapest threshold (UNI-97 Q9)"],
  ["GUARD_HIGH_SCORE", "0.999", "Risk score from which an alert is HIGH instead of MEDIUM (UNI-97 Q8)"],
  ["GUARD_RANDOM_SAMPLES_PER_RUN", "5", "Random cards below the threshold sent to staff for labelling per scoring run (UNI-97 Q35)"],
  ["GUARD_SHADOW_MIN_DAYS", "3", "Days a model must run in SHADOW before it can be promoted (UNI-97 Q9, QG5)"],
  ["GUARD_MIN_NEW_LABELS", "30", "New staff labels before a Retrain is suggested (UNI-97 Q9)"],
  ["GUARD_RECALL_MIN", "0.80", "Minimum Recall over every card above the threshold to promote (UNI-97 Q9, QG2)"],
  ["GUARD_PRECISION_AT_K_MIN", "0.60", "Minimum Precision@k to promote (UNI-97 Q9, QG3)"],
  ["GUARD_GROUP_RATIO_MAX", "2", "Largest allowed ratio of alert rates between CoverageType groups (UNI-97 Q9, QG4)"],
  ["GUARD_BUS_CEILING_KMH", "70", "Speed ceiling for a bus pair of taps, Thông tư 38/2024 Điều 6 Bảng 2 (UNI-97 Q32)"],
  ["GUARD_METRO_CEILING_KMH", "80", "Speed ceiling for a metro pair of taps, operating maximum of line 2A (UNI-97 Q5)"],
  ["UNIPASS_FRAUD_DUPLICATE_TAP_SECONDS", "60", "Seconds within which a second tap-in on the same device is a DUPLICATE_TAP (UNI-97 Q42, demo value)"],
  ["GUARD_CARD_RULE_FAIL_SHORT", "5", "Card rule: refused taps with no route that raise an alert inside the short window, demo value (UNI-97 Q60)"],
  ["GUARD_CARD_RULE_SHORT_MINUTES", "15", "Card rule: length of the short window in minutes (UNI-97 Q60, Q73)"],
  ["GUARD_CARD_RULE_FAIL_LONG", "10", "Card rule: refused taps with no route that raise an alert inside the long window, demo value (UNI-97 Q60)"],
  ["GUARD_CARD_RULE_LONG_MINUTES", "60", "Card rule: length of the long window in minutes (UNI-97 Q60, Q73)"],
  ["GUARD_SIM_NORMAL_CARDS", "9800", "Simulated normal cards per transport mode created by the Guard simulation, example of Q57 (UNI-97 Q12, Q57)"],
  ["GUARD_SIM_FRAUD_CARDS", "200", "Simulated fraud cards per transport mode created by the Guard simulation, example of Q57 (UNI-97 Q12, Q57)"],
  ["GUARD_SIM_SEED", "42", "Random seed of the Guard simulation (UNI-97 Q12)"],
  ["JOURNEY_RESULT_SIGNING_KEY", 32, "Secret that keys the HMAC-SHA256 signature of a journey search result (UNI-91 Q70)"],
  ["JOURNEY_REAL_RETENTION_MONTHS", "12", "Calendar months real journey queries are kept before the background job deletes them (UNI-91 Q60)"],
  // Notification (UNI-81): Redis only carries a "new notification for user X" signal; Postgres keeps every notification.
  ["REDIS_HOST", "localhost", "Redis host for the notification signal. Docker compose overrides it with the service name"],
  ["REDIS_PORT", "6379", "Redis port"],
  ["REDIS_PASSWORD", 24, "Password of the Redis container and of the API connection to it"],
  ["NOTIFICATION_RETENTION_DAYS", "90", "Days a notification is kept before the daily purge (UNI-81 B10)"],
  ["NOTIFICATION_DISPATCH_INTERVAL", "10s", "How often due EMAIL notifications are sent (UNI-81 Q12)"],
  ["NOTIFICATION_MAX_ATTEMPTS", "3", "Send attempts for an EMAIL notification before it is FAILED (UNI-81 Q12)"],
  ["NOTIFICATION_RETRY_DELAYS", "1m,5m", "Waits between EMAIL attempts; the last value repeats (UNI-81 Q12)"],
  ["NOTIFICATION_SSE_HEARTBEAT", "25s", "Heartbeat of the notification stream (UNI-81 Q14)"],
  ["NOTIFICATION_REDIS_CHANNEL", "unipass.notification", "Redis channel of the new-notification signal (UNI-81 Q13)"],
  ["NOTIFICATION_TIMEZONE", "Asia/Ho_Chi_Minh", "Time zone of passenger quiet hours (UNI-81 Q10, 11 DEFAULT_TZ)"],
  // Seed flags (CommandLineRunner, off unless true). Default true here so one command gets a fully seeded dev database.
  // Tap tuning (UNI-90): demo assumptions, no document gives these numbers. The real network is seeded without a flag.
  ["GPS_STOP_RADIUS_METERS", "100", "Radius in metres within which a GPS fix of a bus reader matches a stop (UNI-90 U2)"],
  ["DASHBOARD_TRANSFER_MINUTES", "30", "Maximum minutes between alighting and boarding the other mode on the staff overview"],
  ["TAP_SAME_TRIP_MINUTES", "30", "Minutes window of \"same trip\" when no timetable applies, metro and BRT only (UNI-90 T3)"],
  ["SEED_WALLET_DEMO", "true", "Seed demo passengers and wallets (UNI-26). Set to false to skip"],
  ["SEED_ANALYTICS_DEMO", "true", "Bulk tap/ride demo for /dashboard stats (needs SEED_WALLET_DEMO). Set false on empty DB"],
  ["SEED_ANALYTICS_DEMO_DAYS", "90", "How many past days of synthetic taps to insert"],
  ["SEED_ANALYTICS_DEMO_PAIRS_PER_DAY", "100", "Rough in+out pairs per day (weekends lighter, Mon/Fri busier)"],
  ["SEED_TICKET_DEMO", "true", "Seed 20 demo tickets for passenger pax02 (UNI-72). Set to false to skip"],
  ["SEED_ENTITLEMENT_CATALOG", "true", "Seed the concession entitlement catalog. Set to false to skip"],
  ["SEED_CLEARING_DEMO", "true", "Seed demo routes, tickets and allocations for the settlement run (UNI-66). Set to false to skip"],
  // srs-01 UP-IAM-28: the password every seeded staff account gets. Auto-generated so the server never refuses to start
  // over a missing value; change it by hand if you need a memorable one.
  ["SEED_STAFF_PASSWORD", "strong-password", "Password of every seeded staff account (auto-generated, meets the 8-64 char/upper/lower/digit/special policy)"],
  // Statement evidence storage (UNI-67, srs-08 UP-CLR-29, Q94b/c). @EnableConfigurationProperties binds these eagerly at
  // startup (AppConfig.java), so a missing value here stops the whole server, not just evidence upload.
  ["SUPABASE_URL", "http://localhost:54321", "Supabase Storage project URL. Placeholder: the server boots, but evidence upload fails until you set a real project"],
  ["SUPABASE_KEY", "local-dev-placeholder-key", "Supabase service key. Placeholder: replace with a real key to actually upload evidence files"],
  ["SUPABASE_STORAGE_BUCKET", "statement-evidence", "Supabase Storage bucket name for evidence files"],
  ["SUPABASE_READ_TIMEOUT_SECONDS", "10", "Seconds to wait for Supabase Storage when reading or signing a file (UNI-86 Q9)"],
  ["SUPABASE_WRITE_TIMEOUT_SECONDS", "30", "Seconds to wait for Supabase Storage when writing a file (UNI-86 Q9)"],
  ["SUPABASE_SIGNED_URL_TTL_SECONDS", "300", "Lifetime in seconds of a signed file URL for evidence preview (UNI-86 Q12)"],
  ["FILE_CACHE_PRIVATE_MAX_AGE_SECONDS", "300", "Seconds the browser may keep a CCCD photo served through the API, Cache-Control private (UNI-86 Q14)"],
  ["STORAGE_PROVIDER", "cloudinary", "File store: cloudinary (default) or supabase (UNI-86 Q21). With cloudinary the three CLOUDINARY_* values below must be set or the server does not start"],
  ["CLOUDINARY_CLOUD_NAME", "", "Cloudinary cloud name. Needed only when STORAGE_PROVIDER=cloudinary (UNI-86 Q22)"],
  ["CLOUDINARY_API_KEY", "", "Cloudinary API key. Needed only when STORAGE_PROVIDER=cloudinary"],
  ["CLOUDINARY_API_SECRET", "", "Cloudinary API secret. Needed only when STORAGE_PROVIDER=cloudinary"],
  ["CLOUDINARY_SIGNED_URL_TTL_SECONDS", "300", "Seconds the screen may reuse a signed Cloudinary file URL (UNI-86 Q12)"],
  ["CLOUDINARY_TIMEOUT_SECONDS", "30", "Seconds to wait for Cloudinary (UNI-86 Q9)"],
  ["EVIDENCE_MAX_FILE_SIZE_BYTES", "5242880", "Max evidence file size in bytes = 5 MB (locked figure, srs-08 UP-CLR-29)"],
  ["EVIDENCE_MAX_FILES_PER_STATEMENT", "5", "Max evidence files per statement (locked figure, srs-08 UP-CLR-29)"],
  // Clearing auto-confirm (UNI-73, srs-08 UP-CLR-30). Also bound eagerly at startup (ClearingProperties).
  ["STATEMENT_AUTO_CONFIRM_DAYS", "5", "Days an unanswered DRAFT statement waits before it auto-confirms (locked figure, UP-CLR-30)"],
  ["STATEMENT_AUTO_CONFIRM_SCAN_INTERVAL", "1h", "How often the @Scheduled job scans for overdue statements"],
  // Void a settlement run (UNI-88 Q6). Bound eagerly at startup (ClearingProperties). Demo only, off by default.
  ["SETTLEMENT_RUN_VOID_ENABLED", "true", "true lets a holder of SETTLEMENT:VOID void a settlement run from any status (demo only)"],
  // Passenger phone PII (UNI-102 Q5 a): HMAC pepper and AES-256 key. Bound at startup via PhoneHasher / PhoneEncryptor.
  ["PASSENGER_PHONE_PEPPER", 32, "Secret that keys the HMAC of passenger phone numbers"],
  ["PASSENGER_PHONE_AES_KEY", "aes-256-base64", "AES-256 key (Base64 of 32 raw bytes) for passenger phone encryption"],
];
// The two Ed25519 keys are generated together, so a half-filled pair is an error, never a silent overwrite.
const ED25519 = new Set(["ed25519-private", "ed25519-public"]);
// A spec that must be generated rather than written as literal text.
const GENERATED_SPECS = new Set(["ed25519-private", "ed25519-public", "strong-password", "aes-256-base64"]);

// 2 upper, 2 lower, 2 digits, 2 special, then padded to 20 characters with random base64url text, shuffled —
// always passes PasswordValidator (srs-01 UP-IAM-28) however the characters land.
function randomStrongPassword() {
  const pick = (chars, n) => Array.from({ length: n }, () => chars[randomBytes(1)[0] % chars.length]).join("");
  const core = pick("ABCDEFGHJKLMNPQRSTUVWXYZ", 2) + pick("abcdefghijkmnpqrstuvwxyz", 2) + pick("23456789", 2) + pick("!@#$%^&*-_", 2);
  const padding = randomBytes(10).toString("base64url").slice(0, 10);
  return (core + padding).split("").sort(() => randomBytes(1)[0] - 128).join("");
}

// True when this Docker host cannot exec any process under no-new-privileges. False when it can, or when Docker is unavailable.
function dockerBlocksNoNewPrivileges() {
  try {
    execFileSync("docker", ["run", "--rm", "--security-opt", "no-new-privileges:true", "alpine", "true"], { stdio: "pipe", timeout: 180000 });
    return false;
  } catch (error) {
    return /operation not permitted/i.test(`${error.stderr ?? ""}${error.stdout ?? ""}`);
  }
}

const read = (path) => (existsSync(path) ? readFileSync(path, "utf8") : "");
const newline = (text) => (text.includes("\r\n") ? "\r\n" : "\n");

function parse(text) {
  const values = new Map();
  for (const line of text.split(/\r?\n/)) {
    const match = /^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=(.*)$/.exec(line);
    if (match) values.set(match[1], match[2].trim());
  }
  return values;
}

// Sets KEY=value on the existing line, or appends it. Keeps every other line as is.
function upsert(text, key, value, comment) {
  const eol = newline(text);
  const pattern = new RegExp(`^(\\s*${key}\\s*=).*$`, "m");
  if (pattern.test(text)) return text.replace(pattern, `$1${value}`);
  const head = text && !text.endsWith("\n") ? text + eol : text;
  return `${head}# ${comment}${eol}${key}=${value}${eol}`;
}

const example = read(EXAMPLE);
let envText = existsSync(ENV) ? read(ENV) : example;
const created = !existsSync(ENV);
const have = parse(envText);
const added = [];
const generated = [];

const pairKeys = KEYS.filter(([, spec]) => ED25519.has(spec)).map(([key]) => key);
const pairSet = pairKeys.filter((key) => have.get(key));
if (pairSet.length === 1) {
  console.error(`${pairKeys.join(" and ")} must be set together; only ${pairSet[0]} is set. Fix the file by hand (nothing was written).`);
  process.exit(1);
}
let pair = null;
if (pairSet.length === 0) {
  const { privateKey, publicKey } = generateKeyPairSync("ed25519");
  pair = {
    "ed25519-private": privateKey.export({ type: "pkcs8", format: "der" }).toString("base64"),
    "ed25519-public": publicKey.export({ type: "spki", format: "der" }).toString("base64"),
  };
}

for (const [key, spec, comment] of KEYS) {
  const current = have.get(key);
  if (current !== undefined && current !== "") continue;
  const secret = typeof spec === "number" || GENERATED_SPECS.has(spec);
  const value = ED25519.has(spec)
    ? pair[spec]
    : spec === "strong-password"
      ? randomStrongPassword()
      : spec === "aes-256-base64"
        ? randomBytes(32).toString("base64")
        : secret
          ? randomBytes(spec).toString("hex")
          : spec;
  envText = upsert(envText, key, value, comment);
  (secret ? generated : added).push(key);
}
if (!have.get("SERVER_NO_NEW_PRIVILEGES") && dockerBlocksNoNewPrivileges()) {
  envText = upsert(envText, "SERVER_NO_NEW_PRIVILEGES", "false", "This Docker host refuses no-new-privileges. Dev only");
  added.push("SERVER_NO_NEW_PRIVILEGES");
}
writeFileSync(ENV, envText);

// .env.example lists every key. Secrets stay empty there.
let exampleText = example;
const inExample = parse(example);
const addedToExample = [];
for (const [key, spec, comment] of KEYS) {
  if (inExample.has(key)) continue;
  exampleText = upsert(exampleText, key, typeof spec === "number" || GENERATED_SPECS.has(spec) ? "" : spec, comment);
  addedToExample.push(key);
}
if (addedToExample.length) writeFileSync(EXAMPLE, exampleText);

console.log(created ? `Created ${ENV}.` : `Updated ${ENV}.`);
console.log(`Defaults set: ${added.length ? added.join(", ") : "none"}`);
console.log(`Random secrets generated: ${generated.length ? generated.join(", ") : "none"}`);
if (addedToExample.length) console.log(`Added to ${EXAMPLE} (secrets empty): ${addedToExample.join(", ")}`);
console.log("Existing values were kept. Do not commit .env.");
