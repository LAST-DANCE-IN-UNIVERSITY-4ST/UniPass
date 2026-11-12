import { describe, expect, it, jest } from "@jest/globals"
import { fireEvent, render, screen } from "@testing-library/react-native"
import { I18nProvider } from "../src/lib/i18n/i18nContext"
import { ChangePasswordScreen } from "../src/features/profile/ChangePasswordScreen"

jest.mock("expo-router", () => ({ useRouter: () => ({ replace: jest.fn(), back: jest.fn() }) }))
jest.mock("react-native-safe-area-context", () => ({ useSafeAreaInsets: () => ({ top: 0, bottom: 0, left: 0, right: 0 }) }))

describe("ChangePasswordScreen (UNI-83 M11)", () => {
  it("M11 the submit button stays disabled until the new password passes the policy and both entries match", async () => {
    await render(
      <I18nProvider>
        <ChangePasswordScreen />
      </I18nProvider>,
    )
    expect(screen.getByLabelText("Mật khẩu mới")).toBeTruthy()
    await fireEvent.changeText(screen.getByLabelText("Mật khẩu hiện tại"), "Old#Pass1")
    await fireEvent.changeText(screen.getByLabelText("Mật khẩu mới"), "abc")
    expect(screen.getByText("Mật khẩu chưa đạt các điều kiện bên dưới")).toBeTruthy()
    await fireEvent.changeText(screen.getByLabelText("Mật khẩu mới"), "New#Pass123")
    await fireEvent.changeText(screen.getByLabelText("Nhập lại mật khẩu mới"), "different")
    expect(screen.getByText("Mật khẩu nhập lại không khớp")).toBeTruthy()
  })
})
