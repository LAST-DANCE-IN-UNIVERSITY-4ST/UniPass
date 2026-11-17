import { useState } from "react"
import { AlertBox, Button } from "../../../components/ui"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { uploadFacePhotos } from "../../../services/facePhotoService"
import { PhotoPicker } from "../../profile/PhotoPicker"
import { asUploadFile, type PickedPhoto } from "../../profile/pickPhoto"
import { StepShell } from "./StepShell"

/**
 * Step 4 of buying a ticket, only after a concession application: up to 3 face photos kept as evidence of that application (the picker
 * shrinks each one under 5 MB). Staff set them beside the portrait on the citizen ID; no software matches the face (UNI-90 item 7).
 */
export function FaceStep({ passengerEntitlementId, onContinue }: { passengerEntitlementId: string; onContinue: () => void }) {
  const { t } = useTranslation()
  const [photos, setPhotos] = useState<(PickedPhoto | null)[]>([null, null, null])
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const chosen = photos.filter((photo): photo is PickedPhoto => photo != null)

  const save = async () => {
    setBusy(true)
    setError(null)
    try {
      await uploadFacePhotos(passengerEntitlementId, chosen.map(asUploadFile))
      onContinue()
    } catch {
      setError(t("ticket.purchase.faceSaveFailed", { fallback: "Chưa lưu được ảnh. Vui lòng thử lại." }))
    } finally {
      setBusy(false)
    }
  }

  return (
    <StepShell
      icon="camera"
      title={t("ticket.purchase.faceTitle", { fallback: "Ảnh khuôn mặt" })}
      subtitle={t("ticket.purchase.faceSubtitle", { fallback: "Tải ảnh chân dung rõ mặt, nhìn thẳng, đủ sáng." })}
      footer={<Button kind="primary" loading={busy} disabled={chosen.length === 0} title={t("ticket.purchase.continue", { fallback: "Tiếp tục" })} onPress={() => void save()} />}
    >
      {error ? <AlertBox kind="error" message={error} /> : null}
      {photos.map((photo, index) => (
        <PhotoPicker
          key={index}
          label={`${t("ticket.purchase.facePhoto", { fallback: "Ảnh" })} ${index + 1}`}
          name={`face-${index + 1}`}
          photo={photo}
          onChange={(next) => setPhotos((current) => current.map((item, i) => (i === index ? next : item)))}
        />
      ))}
    </StepShell>
  )
}
