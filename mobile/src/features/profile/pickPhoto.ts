import * as ImageManipulator from "expo-image-manipulator"
import * as ImagePicker from "expo-image-picker"

/** A picked and shrunk photo, ready to be a multipart part. React Native reads `{ uri, name, type }` as a file. */
export interface PickedPhoto {
  uri: string
  name: string
  type: "image/jpeg"
}

const MAX_WIDTH = 1600
const QUALITY = 0.7

/** What happened when the rider tried to add a photo: a photo, a cancel, or a refused permission (so the screen can explain). */
export type PhotoResult = { status: "ok"; photo: PickedPhoto } | { status: "cancelled" } | { status: "denied" }

/**
 * Lets the rider take a photo with the camera or choose one from the library, and shrinks it to at most 1600 px wide as JPEG, so
 * a phone photo (often over 5 MB) uploads fast on mobile data. A refused permission is reported as `denied`, never silently
 * (UNI-83 Q14, review F11 and review-2 N8).
 */
export async function pickDocumentPhoto(name: string, source: "library" | "camera"): Promise<PhotoResult> {
  const permission = source === "camera" ? await ImagePicker.requestCameraPermissionsAsync() : await ImagePicker.requestMediaLibraryPermissionsAsync()
  if (!permission.granted) return { status: "denied" }
  const options: ImagePicker.ImagePickerOptions = { mediaTypes: ["images"], quality: 1, allowsEditing: false }
  const result = source === "camera" ? await ImagePicker.launchCameraAsync(options) : await ImagePicker.launchImageLibraryAsync(options)
  const asset = result.canceled ? undefined : result.assets[0]
  if (!asset) return { status: "cancelled" }
  const resized = await ImageManipulator.manipulateAsync(
    asset.uri,
    asset.width > MAX_WIDTH ? [{ resize: { width: MAX_WIDTH } }] : [],
    { compress: QUALITY, format: ImageManipulator.SaveFormat.JPEG },
  )
  return { status: "ok", photo: { uri: resized.uri, name: `${name}.jpg`, type: "image/jpeg" } }
}

/** The multipart services take a web `File`; React Native sends the `{ uri, name, type }` object in its place. */
export function asUploadFile(photo: PickedPhoto): File {
  return photo as unknown as File
}
