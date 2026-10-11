# Responsive Tailwind CSS v4 & Next.js 16 Component Patterns

This reference provides production-ready Tailwind CSS v4 utility classes and Next.js 16 App Router component patterns for iOS (Notch, Dynamic Island) and Android smartphones (6.1" to 6.83").

---

## 1. Tailwind CSS v4 Configuration & Base Setup

In Tailwind CSS v4, configuration is CSS-first. In `web/app/globals.css`:

```css
@import "tailwindcss";

@layer base {
  /* Prevent horizontal overflow and enable smooth tap feedback */
  *, *::before, *::after {
    box-sizing: border-box;
    -webkit-tap-highlight-color: transparent;
  }

  html, body {
    width: 100%;
    min-height: 100%;
    overflow-x: hidden;
    -webkit-text-size-adjust: 100%;
    text-size-adjust: 100%;
    background-color: #f8fafc;
    color: #0f172a;
  }
}

/* Custom theme tokens for safe areas */
@theme {
  --spacing-safe-top: max(1rem, env(safe-area-inset-top));
  --spacing-safe-bottom: max(1rem, env(safe-area-inset-bottom));
  --spacing-safe-left: max(1rem, env(safe-area-inset-left));
  --spacing-safe-right: max(1rem, env(safe-area-inset-right));
}
```

---

## 2. Next.js 16 App Router Root Layout (`app/layout.tsx`)

```tsx
import type { Metadata, Viewport } from 'next';
import './globals.css';

export const viewport: Viewport = {
  width: 'device-width',
  initialScale: 1,
  viewportFit: 'cover',
  themeColor: '#2563eb',
  interactiveWidget: 'resizes-content',
};

export const metadata: Metadata = {
  title: 'UniPass - Thẻ vé giao thông công cộng',
  description: 'Hệ thống thẻ vé liên thông Hà Nội',
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="vi">
      <body className="min-h-dvh flex flex-col font-sans antialiased overflow-x-hidden">
        {children}
      </body>
    </html>
  );
}
```

---

## 3. Passenger Mobile Shell Layout

Optimized for 6.1" to 6.83" phones. Stays centered with `max-w-md` if tested on desktop:

```tsx
export default function PassengerLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <div className="w-full max-w-md mx-auto min-h-dvh flex flex-col bg-white shadow-sm sm:my-4 sm:rounded-2xl sm:min-h-[844px] overflow-hidden">
      {/* Top Header with Safe Area Inset (Notch & Dynamic Island proof) */}
      <header className="sticky top-0 z-40 bg-white/95 backdrop-blur-md border-b border-slate-100 pt-[max(1rem,env(safe-area-inset-top))] pb-3 px-4 flex items-center justify-between">
        <h1 className="text-base font-bold text-slate-900 tracking-tight">UniPass</h1>
        <div className="text-xs font-semibold px-2.5 py-1 bg-blue-50 text-blue-700 rounded-full">
          Thẻ hoạt động
        </div>
      </header>

      {/* Main Scrollable Body */}
      <main className="flex-1 px-4 py-4 pb-[calc(5rem+env(safe-area-inset-bottom))] space-y-4 overflow-y-auto">
        {children}
      </main>

      {/* Sticky Bottom Action Bar (Home Bar & Gesture Bar proof) */}
      <footer className="fixed bottom-0 inset-x-0 z-50 sm:static bg-white border-t border-slate-200 px-4 pt-3 pb-[max(0.75rem,env(safe-area-inset-bottom))]">
        <button
          type="button"
          className="w-full min-h-[48px] bg-blue-600 hover:bg-blue-700 active:scale-[0.99] text-white font-semibold rounded-xl text-base flex items-center justify-center transition-all shadow-md shadow-blue-500/20"
        >
          Mua vé tháng đa phương thức
        </button>
      </footer>
    </div>
  );
}
```

---

## 4. Virtual Card QR Component with Tailwind

```tsx
'use client';

interface VirtualCardQrProps {
  tokenString: string;
  remainingSeconds: number;
}

export function VirtualCardQr({ tokenString, remainingSeconds }: VirtualCardQrProps) {
  return (
    <div className="bg-slate-50 border border-slate-100 rounded-2xl p-5 flex flex-col items-center shadow-inner">
      <span className="text-xs uppercase font-bold tracking-wider text-slate-500 mb-3">
        Mã QR lên xe & cổng
      </span>

      {/* High-contrast QR Container with Solid White Quiet Zone */}
      <div className="bg-white p-4 rounded-xl shadow-sm border border-slate-200 flex items-center justify-center">
        {/* Scales gracefully between 220px (on 360px screens) and 250px (on 412px-440px screens) */}
        <canvas
          id="qr-code-canvas"
          className="w-[min(65vw,250px)] h-[min(65vw,250px)] block"
        />
      </div>

      {/* 30-Second Countdown Indicator */}
      <div className="w-full max-w-[min(65vw,250px)] mt-4">
        <div className="flex justify-between items-center text-xs text-slate-600 font-medium mb-1.5">
          <span>Tự động làm mới</span>
          <span className="font-semibold text-blue-600">{remainingSeconds}s</span>
        </div>
        <div className="h-1.5 w-full bg-slate-200 rounded-full overflow-hidden">
          <div
            className="h-full bg-blue-600 rounded-full transition-all duration-1000 ease-linear"
            style={{ width: `${(remainingSeconds / 30) * 100}%` }}
          />
        </div>
      </div>

      {/* Camera Failure Fallback Token */}
      <div className="mt-4 flex items-center gap-2 text-xs text-slate-500 bg-white border border-slate-200 px-3 py-1.5 rounded-lg max-w-full">
        <span className="font-mono truncate">{tokenString}</span>
        <button
          type="button"
          onClick={() => navigator.clipboard.writeText(tokenString)}
          className="text-blue-600 font-medium shrink-0 hover:underline"
        >
          Sao chép
        </button>
      </div>
    </div>
  );
}
```

---

## 5. Input Zoom Prevention in Mobile Forms

Tailwind utility `text-base` (`16px`) is mandatory for all inputs:

```tsx
<div className="space-y-1.5">
  <label htmlFor="nationalId" className="text-xs font-semibold text-slate-700">
    Số CCCD / Định danh cá nhân
  </label>
  <input
    id="nationalId"
    type="text"
    inputMode="numeric"
    pattern="[0-9]*"
    placeholder="Nhập 12 số CCCD"
    className="w-full min-h-[48px] px-3.5 py-2.5 text-base bg-white border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-blue-500 focus:border-transparent text-slate-900 placeholder:text-slate-400"
  />
</div>
```
