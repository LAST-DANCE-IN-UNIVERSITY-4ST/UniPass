import { render, screen } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { LoginForm } from "../../../src/features/auth/components/LoginForm"
import { RegisterForm } from "../../../src/features/auth/components/RegisterForm"
import { PolicyLink } from "../../../src/features/policy/components/PolicyLink"

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace: vi.fn(), push: vi.fn(), prefetch: vi.fn() }),
  usePathname: () => "/login",
}))

describe("PolicyLink", () => {
  it("T10 links to /policy under the name «Chính sách và quy định»", () => {
    // Given / When
    render(<PolicyLink />)

    // Then — SPECS Q11
    expect(screen.getByRole("link", { name: "Chính sách và quy định" }).getAttribute("href")).toBe("/policy")
  })

  it("T11 the login form shows the policy link", () => {
    // Given / When
    render(<LoginForm />)

    // Then — SPECS Q11
    expect(screen.getByRole("link", { name: "Chính sách và quy định" }).getAttribute("href")).toBe("/policy")
  })

  it("T11 step 1 of the sign-up form shows the policy link", () => {
    // Given / When
    render(<RegisterForm />)

    // Then — SPECS Q11
    expect(screen.getByRole("link", { name: "Chính sách và quy định" }).getAttribute("href")).toBe("/policy")
  })
})
