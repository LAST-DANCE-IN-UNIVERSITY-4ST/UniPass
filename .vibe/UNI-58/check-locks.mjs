/**
 * UNI-58: verify locked answers appear in source docs. No production runtime.
 * Spec: .vibe/UNI-58/TEST.md T1–T10, U1–U5.
 */
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'

const root = resolve(import.meta.dirname, '../..')
const read = (rel) => readFileSync(resolve(root, rel), 'utf8')

const checks = [
  {
    id: 'T1',
    file: 'docs/specs/architecture/03-giao-dien-module.md',
    needles: ['distanceMetres', 'distanceToTerminalMetres', 'zoneCode', 'operatorOrganizationId', 'SeqNo'],
  },
  {
    id: 'T2',
    file: 'docs/database/00-danh-gia-va-pham-vi.md',
    needles: ['tblRouteOperator'],
  },
  {
    id: 'T3',
    file: 'docs/database/07-afc-events-rides.md',
    needles: ['FREE_ENTITLEMENT', 'FareStatus = WAIVED', 'ZONE_WAIVER', 'UNI-58 Q5 b'],
  },
  {
    id: 'T4',
    file: 'docs/database/README.md',
    needles: ['UNI-58 Q4', 'suy luận quên xuống'],
  },
  {
    id: 'T5',
    file: 'docs/specs/architecture/03-giao-dien-module.md',
    needles: ['UNI-58 Q6 (a)', 'tiền mặt'],
  },
  {
    id: 'T6',
    file: 'docs/specs/bao/srs-10b-canh-bao-gian-lan.md',
    needles: ['UNI-58 Q7 (d)', 'cấm hard-code'],
  },
  {
    id: 'T7',
    file: 'docs/report/nghiep-vu-thu-va-do.md',
    needles: ['UNI-58 Q8 (a)', 'UNI-58 Q9 (a)', 'FareRuleId', 'RouteVariantId'],
  },
  {
    id: 'T8',
    file: 'docs/report/nghiep-vu-thu-va-do.md',
    needles: ['UNI-58 Q10', 'chỉ nhận diện bằng quẹt QR', 'UNI-58 Q11', 'ngoài `RING1`'],
  },
  {
    id: 'T9',
    file: 'docs/report/nghiep-vu-thu-va-do.md',
    needles: ['UNI-58 Q12 (a)', 'UNI-58 Q14', 'OrganizationId', 'ModeId', 'DistanceM'],
  },
  {
    id: 'T10',
    file: 'docs/specs/bao/00-module-do.md',
    needles: ['UNI-58 Q15 (a)', 'UNI-58 Q16 (a)', 'designed, not built'],
  },
  {
    id: 'U1',
    file: 'docs/specs/architecture/03-giao-dien-module.md',
    needles: ['UNI-27 Q1', 'UNI-58 Q2 a'],
  },
  {
    id: 'U2',
    file: 'docs/database/07-afc-events-rides.md',
    needles: ['Q5 b'],
  },
  {
    id: 'U3',
    file: 'docs/specs/bao/srs-07-chuyen-di.md',
    needles: ['không suy luận quên xuống', 'OPEN'],
  },
  {
    id: 'U4',
    file: 'docs/database/02-organization-network.md',
    needles: ['UNI-58 Q1 (a)', 'P0'],
  },
  {
    id: 'U5',
    file: 'docs/database/07-afc-events-rides.md',
    needles: ['UNI-58 Q14', 'RideId'],
  },
]

let failed = 0
for (const c of checks) {
  const text = read(c.file)
  const missing = c.needles.filter((n) => !text.includes(n))
  if (missing.length) {
    failed += 1
    console.error(`FAIL ${c.id} ${c.file}: missing ${JSON.stringify(missing)}`)
  } else {
    console.log(`PASS ${c.id}`)
  }
}

if (failed) {
  console.error(`\n${failed} check(s) failed`)
  process.exit(1)
}
console.log(`\nok ${checks.length}/${checks.length}`)
