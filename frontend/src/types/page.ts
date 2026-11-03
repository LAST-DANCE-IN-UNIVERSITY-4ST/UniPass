export type PageResponse<T> = {
  page: number
  size: number
  totalElements: number
  totalPages: number
  items: T[]
}
