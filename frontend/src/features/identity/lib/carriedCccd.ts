/** CCCD vừa đọc ở màn mua vé, mang sang màn đăng ký đối tượng ưu tiên. */
export type CarriedCccd = {
  idNumber: string
  fullName?: string
  dateOfBirth?: string
  sex?: string
  nationality?: string
  placeOfOrigin?: string
  placeOfResidence?: string
  issueDate?: string
  placeOfIssue?: string
  expiryDate?: string
  features?: string
  photoFront: File | null
  photoBack: File | null
}
