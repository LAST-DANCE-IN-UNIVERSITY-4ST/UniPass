#!/usr/bin/env node
/**
 * Numbers the raw screenshots of thesis section 4.5 and writes the Doc text, so that every image file name is
 * exactly the name written in the note of the Doc ("[Chèn ảnh <file> tại đây]").
 *
 * Input : docs/report/screens/_raw/captured.json (written by frontend/e2e/ui-screens.spec.ts) and the _raw/*.png files.
 * Output: docs/report/screens/final/hinh-4-<k>-<id>[-phan-<p>].png  (copies, _raw stays untouched)
 *         docs/report/doc-sections/4-5-1-dang-nhap.md, 4-5-2-dang-ky.md  (body of the two headings the team owns)
 *         docs/report/doc-sections/4-5-man-hinh-chinh.md                  (sub-sections 4.5.3 … 4.5.n)
 * Figure k starts at FIRST_FIGURE (4.1 = login, 4.2 = register); every part of a long screen gets its own figure number.
 * ZaloPay transfer screens cannot be taken by the demo, so they are notes only (images added by hand with the same names).
 * Usage: node finalize-screens.mjs [--root <repo>]
 */
import { copyFileSync, existsSync, mkdirSync, readdirSync, readFileSync, rmSync, writeFileSync } from "node:fs"
import path from "node:path"

const rootArg = process.argv.indexOf("--root")
const ROOT = path.resolve(rootArg > 0 ? process.argv[rootArg + 1] : process.cwd())
const RAW = path.join(ROOT, "docs/report/screens/_raw")
const FINAL = path.join(ROOT, "docs/report/screens/final")
const SECTIONS = path.join(ROOT, "docs/report/doc-sections")
const CHAPTER = 4
const FIRST_SUB = 3 // 4.5.1 and 4.5.2 exist already: login and register

const MANUAL = [
  {
    id: "zalopay-qr-trong-unipass",
    name: "mã QR ZaloPay khi nạp tiền vào ví",
    sentence: "Sau khi nhập số tiền và mã PIN, UniPass hiện mã QR để hành khách quét bằng ứng dụng ZaloPay.",
  },
  {
    id: "zalopay-xac-nhan-chuyen-khoan",
    name: "màn hình xác nhận chuyển khoản trên ứng dụng ZaloPay",
    sentence: "Trên ứng dụng ZaloPay, hành khách kiểm tra số tiền và người nhận rồi xác nhận chuyển khoản.",
  },
  {
    id: "zalopay-bien-lai",
    name: "biên lai nạp tiền thành công",
    sentence: "Biên lai báo nạp tiền thành công; số dư ví trong UniPass tăng đúng bằng số tiền đã chuyển.",
  },
]

const captured = JSON.parse(readFileSync(path.join(RAW, "captured.json"), "utf8"))
rmSync(FINAL, { recursive: true, force: true })
mkdirSync(FINAL, { recursive: true })
mkdirSync(SECTIONS, { recursive: true })

const cap = (s) => s.charAt(0).toUpperCase() + s.slice(1)
let figure = 0
const blocks = [] // { id, name, sentence, figures: [{n, file, label}] }

function addScreen(entry, files) {
  const figures = files.map((rawFile, i) => {
    figure += 1
    const suffix = files.length > 1 ? `-phan-${i + 1}` : ""
    const file = `hinh-${CHAPTER}-${figure}-${entry.id}${suffix}.png`
    if (rawFile && existsSync(path.join(RAW, rawFile))) copyFileSync(path.join(RAW, rawFile), path.join(FINAL, file))
    const part = files.length > 1 ? ` (phần ${i + 1}/${files.length})` : ""
    return { n: figure, file, caption: `Hình ${CHAPTER}.${figure}. Giao diện ${entry.name}${part}` }
  })
  blocks.push({ ...entry, figures })
}

for (const c of captured) addScreen(c, c.files)
// Manual ZaloPay screens follow the top-up screen so the story reads in order; figure numbers still run in file order.
const afterId = "nap-tien"
const manualBlocks = MANUAL.map((m) => ({ ...m, manual: true }))
const idx = captured.findIndex((c) => c.id === afterId)
// Rebuild with the manual blocks in place: renumber from scratch so numbers stay consecutive.
figure = 0
blocks.length = 0
rmSync(FINAL, { recursive: true, force: true })
mkdirSync(FINAL, { recursive: true })
captured.forEach((c, i) => {
  addScreen(c, c.files)
  if (i === idx) for (const m of manualBlocks) addScreen(m, [null])
})

const noteOf = (f) => `[Chèn ảnh ${f.file} tại đây]`
const body = (b) =>
  [cap(b.sentence), "", ...b.figures.flatMap((f) => [noteOf(f), "", f.caption, ""])].join("\n")

const login = blocks.find((b) => b.id === "dang-nhap")
const register = blocks.find((b) => b.id === "dang-ky")
writeFileSync(path.join(SECTIONS, "4-5-1-dang-nhap.md"), body(login))
writeFileSync(path.join(SECTIONS, "4-5-2-dang-ky.md"), body(register))

let n = FIRST_SUB
const rest = blocks
  .filter((b) => b !== login && b !== register)
  .map((b) => `### 4.5.${n++}. Giao diện ${b.name}\n\n${body(b)}`)
writeFileSync(path.join(SECTIONS, "4-5-man-hinh-chinh.md"), rest.join("\n"))

const index = blocks.flatMap((b) => b.figures.map((f) => `${f.file}\t${f.caption}`))
writeFileSync(path.join(ROOT, "docs/report/screens/final/_index.tsv"), index.join("\n") + "\n")
const missing = readdirSync(FINAL).length - 1
console.log(`${blocks.length} screens, ${figure} figures (Hình ${CHAPTER}.1 … ${CHAPTER}.${figure}), ${missing} images copied, sections 4.5.1 … 4.5.${n - 1}`)
