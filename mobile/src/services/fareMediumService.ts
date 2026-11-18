import { apiRequest } from "../lib/api/apiClient"
import type { FareMediumDto, QrCodeDto } from "../types/fareMedium"

export function listMyFareMedia(): Promise<FareMediumDto[]> {
  return apiRequest<FareMediumDto[]>("/fare-media/mine")
}

export function activateAppQr(transitAccountId: string): Promise<FareMediumDto> {
  return apiRequest<FareMediumDto>("/fare-media/app-qr", {
    method: "POST",
    body: { transitAccountId },
  })
}

export function fetchCurrentQr(fareMediumId: string): Promise<QrCodeDto> {
  return apiRequest<QrCodeDto>(`/fare-media/${fareMediumId}/qr`)
}
