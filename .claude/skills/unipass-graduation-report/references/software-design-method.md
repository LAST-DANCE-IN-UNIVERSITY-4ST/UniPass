# Software design method: what the agent takes from two public tutorials

Sources (public web pages, read and traced by `scripts/fetch-reference.mjs` on 17/11/2026; the page text is kept only in a local cache, never in git; this file is a summary in the team's own words):

- Hotel reservation management application, Manh Hung Nguyen, "Software: Art of Design and Programming" (English). https://softwaredesign.home.blog/tutorials/hotel-reservation-management-application/
- Hệ thống quản lí đăng kí tín chỉ và điểm sinh viên, cùng tác giả (Vietnamese). https://softwaredesign.home.blog/tutorials/he-thong-quan-li-dang-ki-tin-chi-va-diem-sinh-vien/

Trace (path under softwaredesign.home.blog, access date, first 12 hex of the SHA-256 of the HTML, words of text). To refresh: `node .cursor/skills/unipass-graduation-report/scripts/fetch-reference.mjs <url> --follow`, then compare the hashes.

| Page | Accessed | SHA-256 | Words |
|---|---|---|---|
| /tutorials/hotel-reservation-management-application/ | 2026-11-17 | `fc47b93805e4` | 134 |
| /tutorials/hotel-reservation-management-application/system-description-in-the-natural-language/ | 2026-11-17 | `acf57454e3a4` | 1378 |
| /tutorials/hotel-reservation-management-application/system-description-in-uml/ | 2026-11-17 | `6c5b87109f14` | 1860 |
| /tutorials/hotel-reservation-management-application/scenarios/ | 2026-11-17 | `ef38367135fd` | 827 |
| /tutorials/hotel-reservation-management-application/entity-class-extraction/ | 2026-11-17 | `00a66db68847` | 763 |
| /tutorials/hotel-reservation-management-application/classes-diagram-analysis/ | 2026-11-17 | `7931094e98ef` | 1195 |
| /tutorials/hotel-reservation-management-application/sequence-diagram-analysis/ | 2026-11-17 | `f14ea329685f` | 823 |
| /tutorials/hotel-reservation-management-application/design-of-entity-classes/ | 2026-11-17 | `18e6111312e0` | 262 |
| /tutorials/hotel-reservation-management-application/database-design/ | 2026-11-17 | `e182853b4793` | 665 |
| /tutorials/hotel-reservation-management-application/classes-diagram-design/ | 2026-11-17 | `19d0272bbe0a` | 678 |
| /tutorials/hotel-reservation-management-application/sequence-diagram-design/ | 2026-11-17 | `b9ee846c2418` | 1428 |
| /tutorials/hotel-reservation-management-application/coding/ | 2026-11-17 | `7ef17162f187` | 2684 |
| /tutorials/hotel-reservation-management-application/black-box-testing/ | 2026-11-17 | `2756be4a45b6` | 928 |
| /tutorials/he-thong-quan-li-dang-ki-tin-chi-va-diem-sinh-vien/ | 2026-11-17 | `bacdf602f9f4` | 278 |
| /tutorials/he-thong-quan-li-dang-ki-tin-chi-va-diem-sinh-vien/mo-ta-he-thong-bang-ngon-ngu-tu-nhien/ | 2026-11-17 | `cd2344ce9a58` | 1813 |
| /tutorials/he-thong-quan-li-dang-ki-tin-chi-va-diem-sinh-vien/mo-ta-he-thong-bang-uml-use-case/ | 2026-11-17 | `f01c26c903dd` | 1555 |
| /tutorials/he-thong-quan-li-dang-ki-tin-chi-va-diem-sinh-vien/kich-ban/ | 2026-11-17 | `dbe50a717c9c` | 893 |
| /tutorials/he-thong-quan-li-dang-ki-tin-chi-va-diem-sinh-vien/lop-thuc-the-phan-tich/ | 2026-11-17 | `273afd1b2700` | 1816 |
| /tutorials/he-thong-quan-li-dang-ki-tin-chi-va-diem-sinh-vien/bieu-do-lop-modul-phan-tich/ | 2026-11-17 | `28de4ee0a489` | 1561 |
| /tutorials/he-thong-quan-li-dang-ki-tin-chi-va-diem-sinh-vien/phan-tich-hoat-dong-phan-tich/ | 2026-11-17 | `c7ab623490ff` | 1521 |
| /tutorials/he-thong-quan-li-dang-ki-tin-chi-va-diem-sinh-vien/thiet-ke-lop-thuc-the/ | 2026-11-17 | `aba7afad7a18` | 452 |
| /tutorials/he-thong-quan-li-dang-ki-tin-chi-va-diem-sinh-vien/thiet-ke-csdl/ | 2026-11-17 | `858a297635ef` | 700 |
| /tutorials/he-thong-quan-li-dang-ki-tin-chi-va-diem-sinh-vien/thiet-ke-tinh-giao-dien-va-bieu-do-lop-cho-tung-chuc-nang/ | 2026-11-17 | `b985aeb6a9cb` | 458 |
| /tutorials/he-thong-quan-li-dang-ki-tin-chi-va-diem-sinh-vien/thiet-ke-dong-bieu-do-hoat-dong-va-bieu-do-tuan-tu-cho-tung-modul/ | 2026-11-17 | `61d8f94dc46f` | 1505 |
| /tutorials/he-thong-quan-li-dang-ki-tin-chi-va-diem-sinh-vien/thiet-ke-trien-khai/ | 2026-11-17 | `9d3f73c7304e` | 187 |
| /tutorials/he-thong-quan-li-dang-ki-tin-chi-va-diem-sinh-vien/cai-dat/ | 2026-11-17 | `94fbd487635d` | 5987 |
| /tutorials/he-thong-quan-li-dang-ki-tin-chi-va-diem-sinh-vien/junit-test/ | 2026-11-17 | `088e8bbf25d3` | 1128 |

These tutorials are listed in the thesis reference list only if the thesis text relies on them (for example when it states the use case method). They are method sources, not facts about UniPass.

## 1. What the tutorials teach (the parts that held up)

**Use case diagram, overview.** (1) Every user is an actor; users with common functions inherit from an abstract actor; also look for **indirect actors** that kick off a function (the hotel client who books through a receptionist). (2) Each function of an actor is one use case. (3) Merge similar use cases; if merging hides which actors take part, keep them as children of an abstract use case.

**Use case diagram, detail for one function.** (1) Take the use case out of the overview. (2) Break it into sub use cases: each screen or interface the actor interacts with can be one. (3) The actor links only to the main use case. A sub use case the function cannot finish without is `include` (the tutorial: \"Đăng nhập, chọn môn học, chọn lớp học phần là bắt buộc ... do đó UC đăng kí include các UC này\"); a screen that is optional from the one before is `extend` (\"giao diện sau là tùy chọn từ giao diện trước\"). The tutorial uses generalization only in the overview. Decided for UniPass on 09/12/2026: no generalization in a detail diagram.

**Scenario.** One standard scenario and several exceptional scenarios per main use case. A use case with N actors has a scenario with N actors. As detailed as possible: what the system shows, what the user types, **with concrete data** (a named user, real values, the table the screen shows). Exceptional scenarios are numbered by the standard step they replace. Use case table: use case, actor, precondition, postcondition, main scenario, exceptions.

**The rhythm of a scenario.** Each actor action is followed by what the system shows or answers ("the room list appears with: id, name, price"). The actor acts, the system responds, the actor acts again.

**Analysis.** (a) Entity classes by noun extraction: write the function in one paragraph, take each noun once, keep it as a class, make it an attribute, or reject it (too general, too abstract, out of scope); a 1-1 relation is kept or merged, 1-n is kept, **n-n is split through a junction class** (client and room become Booking). (b) Module class diagram with boundary (screen), control and entity classes. (c) One waiting state per screen, transitions are the user's actions. (d) **Scenario version 2**: every step is an action of a class or of the actor; from it the communication diagram, then the sequence diagram; relations between classes must match the class diagram.

**Design.** Entity classes with types, database tables from them, class diagram per function, activity diagram where each action is a designed method, **scenario version 3** and the design sequence diagram with method names matching the class diagram and with the span of each method.

**Test.** A black-box test case list by module and situation (the normal run, a record that does not exist, two consecutive runs, no result found), and for each case the database **before**, the scenario with the expected result of each step, and the database **after** (only what changed).

## 2. What does not fit UniPass, and the improvement

| Gap | Rule for this skill |
|---|---|
| The tutorials are screen centred; many UniPass actions are a card or QR tap at a gate or a validator, with no screen | The system's answer to a tap is the gate result: pass or refuse, the sound or light, the amount shown. Write it as the system's step |
| Actors are only people | Add system actors (the trip system, the payment partner, the recommendation service) as secondary actors. The **primary actor is always a human who starts the function**, directly (opens a screen) or indirectly (taps a card). A function that looks automatic names the human or the device event that starts it |
| Nothing says how steps alternate | **Step 1 is always the human actor. Then actor and system alternate: odd steps are the actor, even steps are the system answering.** Never two system steps in a row in the main flow; if the system does several things, they are one step or sub use cases named in it. A reply with several results is one step |
| Scenario data are invented | Data come from a real source: a locked figure of `CLAUDE.md`, a legal table, a seed row. Never an invented amount |
| Use case relationships are loosely stated | Follow the stricter rules of `thesis-diagram-template.md` and the lint (include only for a shared step, extend only for a conditional addition at a named point, errors in the exceptions of the table) |
| No traceability | Every use case carries its requirement code (`%% srs:`), checked by `verify-diagrams.mjs`; the ledger keeps the source of each step |
| No money rule | A step that moves money quotes the locked rule and figure (integer VND, rounding, hold and release); AI never writes an amount |
| Tests are hotel UI | Test cases for UniPass quote the scenario, the expected value with its source, and the ledger or table that changes before and after |

## 3. How the agent applies it in a section

1. Overview diagram: actors first (human, then system actors, abstract actor if several share functions), then use cases named as the actor's verb.
2. Detail diagram: sub use cases are the interactions of the human with the function; relationships by the rules above.
3. Scenario table below the figure: actor row lists the human first; main flow alternates actor and system starting with the human; exceptions are numbered by the main step they replace; concrete data from a real source.
4. Entity classes by noun extraction from the function's paragraph; split n-n.
5. Sequence diagram from "scenario version 2": the same steps, each as a message between actor, boundary, control, entity.
6. Test cases (in `TEST.md`, not in the report body unless a section asks) with before and after states.
