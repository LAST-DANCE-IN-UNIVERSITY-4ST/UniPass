import { Suspense } from "react"
import type { Metadata, Viewport } from "next"
import { AntdRegistry } from "@ant-design/nextjs-registry"
import { Providers } from "../components/providers/Providers"
import "./globals.css"

export const metadata: Metadata = {
  title: "UniPass — Hệ thống Vé điện tử Liên thông Hà Nội",
  description: "Cổng xác thực và quản lý vé giao thông công cộng liên thông Hà Nội",
}

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  viewportFit: "cover",
  interactiveWidget: "resizes-content",
}

export default function RootLayout({
  children,
}: {
  children: React.ReactNode
}) {
  return (
    <html lang="vi" className="h-full">
      <body className="min-h-dvh flex flex-col antialiased">
        {/* AntdRegistry creates random style ids; with cacheComponents it must render per request, not at prerender
            (https://nextjs.org/docs/messages/blocking-prerender-random-client). */}
        <Suspense>
          <AntdRegistry>
            <Providers>{children}</Providers>
          </AntdRegistry>
        </Suspense>
      </body>
    </html>
  )
}
