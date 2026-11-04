/** Display integer metres from the API (no fare math). */
export function formatDistanceMetres(metres: number): string {
  if (metres >= 1000) {
    const km = metres / 1000
    const text = Number.isInteger(km) ? String(km) : km.toFixed(1).replace(".", ",")
    return `${text} km`
  }
  return `${metres.toLocaleString("vi-VN")} m`
}
