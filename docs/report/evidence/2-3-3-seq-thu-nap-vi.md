# Evidence ledger: 2.3.3 Biểu đồ tuần tự, Thu, nhóm Ví, chức năng Nạp tiền vào ví

Code authority: HEAD fefaade (after merging origin/develop). Files: `TopUpPaymentController`, `TopUpPaymentServiceImpl` (last 11ee753, 12/11/2026, AnhNT9), `ZaloPayCallbackController`, `WalletPinService`, `LedgerService`, `NotificationPublisher`, frontend `WalletTopUpForm`, `ZaloPayScanPanel`. No external references used in the text (internal facts carry no [n]).

| ID | Claim | Source (read at HEAD) | Status |
|---|---|---|---|
| N-01 | Amount must be a positive integer VND and a multiple of 1,000 | `createTopUp` (`amount % 1_000`) | Implemented |
| N-02 | Checks owner, ACTIVE wallet, PIN before creating the request | `doCreate`, `requireOwnedAccount`, `verifyPin` | Implemented |
| N-03 | A PENDING payment is saved, then a ZaloPay order is created; the wallet is not credited then | `doCreate`; controller description | Implemented |
| N-04 | Same idempotency key and amount returns the first result | `idempotencyService.execute`, controller description | Implemented |
| N-05 | Request valid for 15 minutes by default | `unipass.zalopay.expire-minutes` default 15 | Implemented (configuration) |
| N-06 | Callback checks signature, app id, order, amount; credits once with one TOPUP ledger line; notifies the passenger | `confirmFromCallback`, `creditIfCollected`, `credit` | Implemented |
| N-07 | A FAILED (expired) request is still credited once if the gateway confirms collection | comment and code in `creditIfCollected` | Implemented |
| N-08 | Status read: pending request is re-checked with the gateway; older than 15 minutes and unpaid becomes FAILED | `getStatus`, controller description | Implemented |
| N-09 | "ZaloPay shows success to the passenger" | outside UniPass code | External behavior, not verified here; drawn as the gateway's return to the user |
| N-10 | Group table: Thu groups (wallet, fare, trip fare, time ticket, card and QR) and Đo group (tap) | controllers present at HEAD (`Wallet`, `Fare`, `RideWallet` service, `TicketOrder`, `FareMedium`, `PhysicalCardRequest`, `Tap`) | Existence of controllers only; the detail of ticket and card groups not read |
| N-11 | Direct top-up without a gateway (`POST /wallets/{id}/top-up`) | `WalletController.topUp` | Exists at HEAD, not drawn in this section; ask the owner whether it stays a main flow |

Tests: not looked up for this section; no "đã kiểm thử" sentence is written.
Diagrams: `docs/specs/tuan-anh/seq/mermaid/seq-thu-0[1-3]-*.mmd`; lint 0 errors, 1 warning (external system placed rightmost versus order of first appearance), 0 repo errors; not rendered.
