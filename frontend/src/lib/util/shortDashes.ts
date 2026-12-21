/** Route and stop names in the published timetables use several dash styles. */
export function shortDashes(text: string): string {
  return text.replace(/\s*(?:[–—]+|-{2,})\s*/g, " - ")
}
