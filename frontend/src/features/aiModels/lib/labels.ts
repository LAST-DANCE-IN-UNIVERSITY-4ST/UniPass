import type { Translate } from "../../../lib/i18n/i18nContext"
import type { Algorithm, DatasetSource } from "../../../types/aiModel"

const ALGORITHM_FALLBACK: Record<Algorithm, { name: string; hint: string }> = {
  LOGIT: { name: "Mô hình lựa chọn", hint: "Giải thích được từng yếu tố" },
  DECISION_TREE: { name: "Cây quyết định", hint: "Hỏi có hoặc không lần lượt" },
  RANDOM_FOREST: { name: "Rừng ngẫu nhiên", hint: "Nhiều cây cùng bỏ phiếu" },
  GRADIENT_BOOSTING: { name: "Tăng cường độ dốc", hint: "Cây sau sửa lỗi cây trước" },
}

/** Plain name of an algorithm. */
export function algorithmName(algorithm: Algorithm, t: Translate): string {
  return t(`aiModels.algo.${algorithm}.name`, { fallback: ALGORITHM_FALLBACK[algorithm].name })
}

/** A few words on what the algorithm does. */
export function algorithmHint(algorithm: Algorithm, t: Translate): string {
  return t(`aiModels.algo.${algorithm}.hint`, { fallback: ALGORITHM_FALLBACK[algorithm].hint })
}

/** Short name of where a dataset comes from. */
export function sourceName(source: DatasetSource, t: Translate): string {
  const fallback: Record<DatasetSource, string> = { BUILT_IN: "Gốc", SIMULATED: "Mô phỏng", UPLOADED: "Tải lên" }
  return t(`aiModels.source.${source}`, { fallback: fallback[source] })
}

/** Plain name of a simulated passenger group; an unknown group (an uploaded file) shows its own code. */
export function groupName(group: string, t: Translate): string {
  const fallback: Record<string, string> = {
    STUDENT: "Sinh viên",
    OFFICE: "Đi làm cần nhanh",
    PASS: "Có vé thời gian",
    SENIOR: "Người cao tuổi",
  }
  return t(`aiModels.group.${group}`, { fallback: fallback[group] ?? group })
}

/** "Sinh viên: 225 · Đi làm cần nhanh: 220 ...": the queries of each group in one line. */
export function groupLine(counts: Record<string, number>, t: Translate): string {
  return Object.entries(counts)
    .map(([group, count]) => `${groupName(group, t)}: ${count}`)
    .join(" · ")
}

/** A date and time in the user's locale; an unreadable value is shown as it came. */
export function formatDateTime(iso: string): string {
  const date = new Date(iso)
  return Number.isNaN(date.getTime()) ? iso : date.toLocaleString()
}
