import { defineConfig } from "vitest/config"
import react from "@vitejs/plugin-react"
import tsconfigPaths from "vite-tsconfig-paths"

/** Vitest setup from the Next.js guide (https://nextjs.org/docs/app/guides/testing/vitest); UNI-14 Q22. */
export default defineConfig({
  plugins: [tsconfigPaths(), react()],
  test: {
    environment: "jsdom",
    setupFiles: ["./tests/support/setup.ts"],
    include: ["tests/**/*.test.{ts,tsx}"],
    env: {
      NEXT_PUBLIC_API_BASE_PATH: "/api/v1",
      NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN: "unipass.local",
    },
  },
})
