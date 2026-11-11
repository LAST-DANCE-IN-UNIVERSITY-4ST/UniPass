/** Format integer VND from the API for gate / QR banners. */
export function formatVnd(amount: number): string {
  return `${amount.toLocaleString("vi-VN")} ₫`
}
