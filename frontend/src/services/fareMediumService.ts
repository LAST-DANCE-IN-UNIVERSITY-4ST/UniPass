import { apiRequest, ApiError } from "../lib/api/apiClient"
import type { FareMedium, QrCode } from "../types/wallet"

function isFareMedium(value: unknown): value is FareMedium {
  const medium = value as Partial<FareMedium> | null
  return (
    medium !== null &&
    typeof medium === "object" &&
    typeof medium.fareMediumId === "string" &&
    typeof medium.transitAccountId === "string" &&
    typeof medium.mediumType === "string" &&
    typeof medium.status === "string" &&
    typeof medium.tokenLast4 === "string" &&
    typeof medium.issuedAt === "string"
  )
}

/** Narrows `data` of `GET /fare-media/mine` and `POST /fare-media/app-qr` (`FareMediumResponse.java`). */
function toFareMedium(data: unknown): FareMedium {
  if (!isFareMedium(data)) throw new ApiError(0, "")
  return data
}

function toFareMediaList(data: unknown): FareMedium[] {
  if (!Array.isArray(data) || !data.every(isFareMedium)) throw new ApiError(0, "")
  return data
}

/** Narrows `data` of `GET /fare-media/{id}/qr` (`QrCodeResponse.java`). */
function toQrCode(data: unknown): QrCode {
  const qr = data as Partial<QrCode> | null
  if (
    qr === null ||
    typeof qr !== "object" ||
    typeof qr.fareMediumId !== "string" ||
    typeof qr.qrCode !== "string" ||
    typeof qr.issuedAt !== "string" ||
    typeof qr.expiresAt !== "string"
  ) {
    throw new ApiError(0, "")
  }
  return { fareMediumId: qr.fareMediumId, qrCode: qr.qrCode, issuedAt: qr.issuedAt, expiresAt: qr.expiresAt }
}

/** My cards, newest first; an empty list when I have none yet (UNI-28 Q2). */
export async function fetchMyFareMedia(): Promise<FareMedium[]> {
  return toFareMediaList(await apiRequest<unknown>("/fare-media/mine"))
}

/** Activates a virtual card (APP_QR) on my transit account (srs-05 UP-WAL-02). */
export async function activateAppQr(transitAccountId: string): Promise<FareMedium> {
  return toFareMedium(await apiRequest<unknown>("/fare-media/app-qr", { method: "POST", body: { transitAccountId } }))
}

/** The current 30-second QR text of a virtual card; fetch again every 30 seconds (UNI-28 Q8). */
export async function fetchCurrentQr(fareMediumId: string): Promise<QrCode> {
  return toQrCode(await apiRequest<unknown>(`/fare-media/${fareMediumId}/qr`))
}
