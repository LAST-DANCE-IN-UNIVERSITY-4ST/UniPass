---
name: unipass-responsive-ui
description: Responsive UI rules, viewport specifications, and Tailwind CSS patterns for the UniPass Next.js 16 web application. Covers iOS (notch & Dynamic Island) and Android smartphones (6.1-inch to 6.83-inch, 360px-440px CSS viewport) for passenger mobile views, and desktop displays (>=1024px) for gate and clearing operators. Web only; no native mobile app.
---

# Responsive UI for UniPass Web (Next.js 16 + Tailwind CSS)

UniPass delivers a single responsive web application (`web/`) built with **Next.js 16 (App Router)** and styled with **Tailwind CSS (v4)** for both mobile passengers and desktop operators. There is **no native mobile app** (no Android APK, iOS app, Flutter, or React Native).

Mobile devices (smartphones running iOS or Android) and desktop laptops open the exact same web app over the local network (Docker Compose). The layout dynamically adapts based on viewport and user role:
- **Passenger screens** (registration, period ticket purchase, dynamic 30s virtual card QR, ride history): Optimized for mobile smartphones across **iOS (Notch & Dynamic Island)** and **Android (6.1" to 6.83" screens, 360px – 440px CSS viewport)** using Tailwind mobile-first utilities.
- **Gate & Clearing screens** (QR webcam gate scanner, period closing, DTi settlement, two-tier approval): Optimized for desktop/laptop displays (`lg:` >= 1024px).

---

## 1. Supported Mobile Device Matrix (iOS & Android)

The passenger web UI adapts fluidly between compact 6.1-inch screens up to large 6.83-inch flagships:

| Platform | Screen / Form Factor | Screen Diagonal | Typical CSS Viewport | Hardware Notch / Inset Characteristics |
|---|---|---|---|---|
| **iOS (Notch)** | iPhone 12, 13, 14, 11 | 6.1" – 6.7" | `390 × 844` to `414 × 896` px | Classic top notch (`safe-area-inset-top`: ~44px–47px). Bottom Home bar (`34px`). |
| **iOS (Dynamic Island)** | iPhone 14 Pro, 15/15 Pro, 16/16 Pro Max | 6.1" – 6.9" | `393 × 852` to `430 × 932` px | Pill-shaped Dynamic Island cutout (`safe-area-inset-top`: ~54px–59px). Bottom Home bar (`34px`). |
| **Android (Compact)** | Galaxy S22/S23/S24, Xiaomi 13/14 | 6.1" – 6.36" | `360 × 800` to `393 × 852` px | Center punch-hole camera. Gesture navigation bar (`16px–24px`). |
| **Android (Standard FHD+)** | Redmi Note 12/13, Poco, Galaxy A54 | 6.67" | `412 × 915` px | 20:9 ratio, DPR ~2.625. Center punch-hole camera. |
| **Android (Large Flagship)** | Galaxy S23/S24 Ultra, Xiaomi Ultra | 6.8" – 6.83" | `412 × 915` to `440 × 960` px | Wide display, high density, tall aspect ratio (19.5:9 – 20:9). |

---

## 2. Safe Area Insets & Viewport Configuration

### Essential Viewport Meta Tag
Always configure `viewport-fit=cover` and handle interactive keyboard resizing in `web/app/layout.tsx`:

```html
<meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover, interactive-widget=resizes-content" />
```

### Safe Area Handling with Tailwind CSS Utilities
Never hardcode top or bottom paddings. Use Tailwind arbitrary values and CSS environment variables:

- **Top App Bar / Header**:
  ```tsx
  <header className="sticky top-0 z-40 w-full bg-white border-b border-slate-200 pt-[max(1rem,env(safe-area-inset-top))] pb-3 px-[max(1rem,env(safe-area-inset-left))]">
  ```
  Accommodates iOS Dynamic Island (54px+), classic notch, and Android punch-hole status bars.

- **Sticky Bottom Action Bar / Sheet**:
  ```tsx
  <div className="fixed bottom-0 inset-x-0 z-50 bg-white border-t border-slate-200 pt-3 pb-[max(0.75rem,env(safe-area-inset-bottom))] px-4 sm:static sm:border-0 sm:pb-0">
  ```
  Protects controls from overlapping iOS Home Indicator (34px) or Android gesture navigation.

### Height Units: Dynamic Viewport Height (`min-h-dvh`)
Mobile browsers dynamically expand and collapse address bars during scrolling.
- **Do not use `h-screen` or `min-h-screen`** (`100vh`), which causes content cutoff when the address bar is visible.
- **Use `min-h-dvh`** in Tailwind CSS:
  ```tsx
  <main className="min-h-dvh flex flex-col w-full max-w-md mx-auto">
  ```

---

## 3. Tailwind Breakpoints & Layout Architecture

UniPass follows a mobile-first responsive layout hierarchy:

| Tailwind Breakpoint | CSS Range | Primary Target & Layout Role |
|---|---|---|
| *(default, mobile)* | `< 640px` | **Passenger view**: 1 column, fluid width (360px – 440px), centered container (`max-w-md mx-auto`), sticky bottom CTA bar. |
| `sm:` | `640px – 767px` | Tablet preview, 2-column forms. |
| `md:` | `768px – 1023px` | Intermediate tablet/laptop view. |
| `lg:` | `>= 1024px` | **Operator & Gate view**: Multi-column split grid (`lg:grid-cols-[480px_1fr]`), QR webcam scanner, clearing tables, approval modals. |

---

## 4. Mobile Ergonomics & Browser Quirks

1. **One-Handed Thumb Zone (6.1" to 6.83" Screens)**:
   - On tall screens (aspect ratios up to 20:9), the top 30% is unreachable with one hand.
   - Primary interactive triggers (Buy Ticket CTA, Virtual Card Refresh, Payment Confirm) must reside in the bottom 40% thumb zone (`fixed bottom-0`).
2. **Touch Targets (WCAG 2.5.5 / 2.5.8)**:
   - Use `min-h-[48px] min-w-[48px]` for all interactive buttons and tap targets.
   - Separate adjacent buttons by at least `gap-2` (8px).
3. **Preventing iOS Safari Auto-Zoom**:
   - Form inputs (`input`, `select`, `textarea`) must use `text-base` (`font-size: 16px`) minimum. Smaller sizes trigger unwanted auto-zoom in iOS Safari.
   - Add `inputMode="numeric"` on phone, OTP, and identity card fields.
4. **Touch Highlight & Overscroll**:
   - Apply `touch-manipulation select-none` to interactive components to prevent 300ms click delay.

---

## 5. Tailwind Component Patterns

### A. Dynamic Virtual Card QR (Passenger View)
- Responsive QR card with solid white quiet zone:
  ```tsx
  <div className="flex flex-col items-center bg-white rounded-2xl p-5 shadow-sm my-4">
    <div className="bg-white p-4 rounded-lg flex items-center justify-center">
      {/* Responsive canvas/svg: scales between 220px (on 360px) and 250px (on 412px+) */}
      <canvas className="w-[min(65vw,250px)] h-[min(65vw,250px)] block" />
    </div>
    <div className="mt-4 w-full max-w-[min(65vw,250px)] text-center">
      <span className="text-xs text-slate-500 font-medium">Mã tự đổi sau: {remainingSeconds}s</span>
      <div className="h-1 bg-blue-600 rounded-full mt-1.5 transition-all duration-1000" style={{ width: `${(remainingSeconds / 30) * 100}%` }} />
    </div>
  </div>
  ```

### B. Prevention of Horizontal Scroll
- Never use `w-screen` with vertical scrollbars.
- Use `w-full` and ensure root layout applies `overflow-x-hidden`.

---

## 6. Clean Architecture & Data Constraints

1. **No Client-Side Fare Math**:
   - The web UI only formats and displays integers returned by the Spring Boot backend (`MoneyVnd` in VND, `DistanceMetres` in metres).
   - Never compute bus hold/release or DTi revenue formulas inside client components or Tailwind templates.
2. **Formatting**:
   - VND formatting: `new Intl.NumberFormat('vi-VN').format(amount) + ' đ'`.
   - Never use float rounding.

---

## 7. Testing & Emulation Guidelines

When writing Playwright tests (`web/e2e/`) or verifying responsive layouts across iOS and Android:

1. **Device Emulation Profiles**:
   - **iOS (Dynamic Island)**: `{ width: 393, height: 852, deviceScaleFactor: 3 }` (iPhone 15 / 16 Pro).
   - **iOS (Classic Notch)**: `{ width: 390, height: 844, deviceScaleFactor: 3 }` (iPhone 13 / 14).
   - **Android (Standard 6.67" FHD+)**: `{ width: 412, height: 915, deviceScaleFactor: 2.625 }` (Redmi Note / Poco).
   - **Android (Compact 6.1")**: `{ width: 360, height: 800, deviceScaleFactor: 3 }` (Galaxy S23).
   - **Android (Large Flagship 6.83")**: `{ width: 440, height: 960, deviceScaleFactor: 3.5 }` (Galaxy S24 Ultra).
   - **Gate / Operator Desktop**: `{ width: 1280, height: 800 }`.
2. **Automated Layout Assertions**:
   - Verify zero horizontal overflow: `await expect(page.locator('body')).not.toHaveCSS('overflow-x', 'scroll')`.
   - Verify touch targets are at least 44px × 44px on mobile viewports.

---

## References

| Topic | Reference File / Link |
|---|---|
| iOS & Android Device Matrix (6.1"–6.83") | [references/device-specs.md](references/device-specs.md) |
| Responsive Layout & Tailwind Patterns | [references/responsive-patterns.md](references/responsive-patterns.md) |
| UniPass Architecture & Demo Spec | `docs/specs/architecture/02-cong-nghe-va-demo.md` |
| Next.js App Router Setup | `.cursor/rules/unipass-nextjs.mdc` |
| Tailwind CSS v4 Documentation | https://tailwindcss.com/docs |
| WebKit Safe Area Insets | https://webkit.org/blog/7929/designing-websites-for-iphone-x/ |
| W3C WCAG Target Size | https://www.w3.org/WAI/WCAG21/Understanding/target-size.html |
