import { apiRequest } from "../lib/api/apiClient"
import type { TapRequestDto, TapResponseDto } from "../types/tap"

export function processTap(body: TapRequestDto): Promise<TapResponseDto> {
  return apiRequest<TapResponseDto>("/taps", { method: "POST", body })
}
