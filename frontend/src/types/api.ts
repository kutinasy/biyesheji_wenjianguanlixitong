export interface ApiResponse<T> {
  code: number
  message: string
  data: T
  traceId: string
}

export interface PageData<T> {
  total: number
  pageNo: number
  pageSize: number
  records: T[]
}
