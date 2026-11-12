import { useState } from "react"
import { Image, Linking, StyleSheet, View } from "react-native"
import { AlertBox, Button, Text } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { colors, radius } from "../../theme/tokens"
import { pickDocumentPhoto, type PickedPhoto } from "./pickPhoto"

/** One document photo: take it or choose it, a small preview, and a notice with a link to the settings when a permission is refused. */
export function PhotoPicker({ label, name, photo, onChange }: { label: string; name: string; photo: PickedPhoto | null; onChange: (photo: PickedPhoto | null) => void }) {
  const { t } = useTranslation()
  const [busy, setBusy] = useState<"library" | "camera" | null>(null)
  const [denied, setDenied] = useState(false)
  const choose = async (source: "library" | "camera") => {
    setBusy(source)
    setDenied(false)
    try {
      const result = await pickDocumentPhoto(name, source)
      if (result.status === "ok") onChange(result.photo)
      else if (result.status === "denied") setDenied(true)
    } finally {
      setBusy(null)
    }
  }
  return (
    <View style={{ gap: 8 }}>
      <Text variant="label">{label}</Text>
      {photo ? <Image source={{ uri: photo.uri }} style={styles.preview} accessibilityLabel={label} resizeMode="cover" /> : null}
      <Button title={t("mobile.photoCamera", { fallback: "Chụp ảnh" })} icon="camera" onPress={() => void choose("camera")} loading={busy === "camera"} />
      <Button
        title={photo ? t("mobile.photoRetake", { fallback: "Chọn ảnh khác" }) : t("mobile.photoChoose", { fallback: "Chọn ảnh từ thư viện" })}
        icon="picture"
        onPress={() => void choose("library")}
        loading={busy === "library"}
      />
      {denied ? (
        <>
          <AlertBox kind="warning" message={t("mobile.photoDenied", { fallback: "UniPass chưa được cấp quyền máy ảnh hoặc ảnh. Hãy cấp quyền trong Cài đặt rồi thử lại." })} />
          <Button kind="link" title={t("mobile.openSettings", { fallback: "Mở Cài đặt" })} onPress={() => void Linking.openSettings()} />
        </>
      ) : null}
    </View>
  )
}

const styles = StyleSheet.create({
  preview: { width: "100%", height: 160, borderRadius: radius.md, backgroundColor: colors.surfaceMuted },
})
