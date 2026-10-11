# Device Specifications Matrix: iOS & Android (6.1" – 6.83")

This document details hardware parameters, CSS logical viewports, cutout characteristics (iOS Notch, Dynamic Island, Android Punch-Holes), and emulation configurations across the supported mobile spectrum.

---

## 1. Comprehensive Device Matrix

| Device Model | OS & Display Type | Screen Size | Aspect Ratio | Physical Pixels | DPR | CSS Viewport (WxH) | Safe Area Insets (Top / Bottom) |
|---|---|---|---|---|---|---|---|
| **iPhone 13 / 14** | iOS (Classic Notch) | 6.1" OLED | 19.5:9 | 2532 × 1170 | 3.0 | `390 × 844` px | Top: `47px`, Bottom: `34px` |
| **iPhone 11 / XR** | iOS (Notch, @2x) | 6.1" LCD | 19.5:9 | 1792 × 828 | 2.0 | `414 × 896` px | Top: `48px`, Bottom: `34px` |
| **iPhone 14 Pro / 15 / 16** | iOS (Dynamic Island) | 6.1"–6.12" | 19.5:9 | 2556 × 1179 | 3.0 | `393 × 852` px | Top: `59px`, Bottom: `34px` |
| **iPhone 15/16 Pro Max** | iOS (Dynamic Island) | 6.7"–6.9" | 19.5:9 | 2796 × 1290 | 3.0 | `430 × 932` px | Top: `59px`, Bottom: `34px` |
| **Galaxy S22 / S23 / S24** | Android (Compact FHD+) | 6.1"–6.2" | 19.5:9 | 2340 × 1080 | 3.0 | `360 × 780` – `393 × 852` px | Top: `24px–32px`, Bottom: `16px–24px` |
| **Redmi Note 12 / 13 Pro** | Android (Mid-range FHD+) | 6.67" AMOLED | 20:9 | 2400 × 1080 | 2.625 | `412 × 915` px | Top: `28px–36px`, Bottom: `16px–24px` |
| **Xiaomi Poco X5 / F5** | Android (Standard FHD+) | 6.67" AMOLED | 20:9 | 2400 × 1080 | 2.625 | `412 × 915` px | Top: `28px–36px`, Bottom: `16px–24px` |
| **Galaxy S23 / S24 Ultra** | Android (Flagship QHD+) | 6.8"–6.82" Dynamic AMOLED | 19.5:9 | 3088 × 1440 | 3.5 | `412 × 915` – `440 × 960` px | Top: `32px–40px`, Bottom: `16px–24px` |
| **Xiaomi 13 / 14 Ultra** | Android (Flagship WQHD+) | 6.73"–6.83" AMOLED | 20:9 | 3200 × 1440 | 3.5 | `412 × 915` – `440 × 960` px | Top: `32px–40px`, Bottom: `16px–24px` |

---

## 2. Inset Specifics: Notch vs. Dynamic Island vs. Android Cutouts

### A. iOS Classic Notch (Tai Thỏ)
- **Top Inset**: `44px` (iPhone X/XS/11 Pro) or `47px` (iPhone 12/13/14).
- **Behavior**: The notch is static and physically occupies the center top `~160px × 30px`.
- **Rule**: Content headers must not be placed inside the top 47px area; status bar icons occupy the "ears".

### B. iOS Dynamic Island
- **Top Inset**: `59px` (portrait).
- **Behavior**: The cutout is floating below the very top edge. Hardware island is approx `126px × 36px`, but interactive alerts expand it dynamically.
- **Rule**: Minimum `padding-top: max(16px, env(safe-area-inset-top))` ensures all titles and back buttons sit comfortably below the 59px island boundary.

### C. Android Punch-Holes (6.1" to 6.83")
- **Top Inset**: Typically `24px` to `40px` (depending on OEM status bar height: Samsung OneUI vs. Xiaomi HyperOS).
- **Bottom Inset (Gesture Navigation)**: When 3-button navigation is replaced by gesture bar, Android exposes `env(safe-area-inset-bottom)` between `16px` and `24px`.
- **Rule**: Never pin CTA buttons flush to `bottom: 0` without adding `env(safe-area-inset-bottom)` padding.

---

## 3. Playwright Testing Profiles (iOS & Android)

Add the following device presets to `web/playwright.config.ts`:

```typescript
import { devices, PlaywrightTestConfig } from '@playwright/test';

const config: PlaywrightTestConfig = {
  projects: [
    // 1. iOS Dynamic Island (iPhone 15 Pro)
    {
      name: 'ios-dynamic-island',
      use: {
        ...devices['iPhone 15 Pro'],
      },
    },
    // 2. iOS Classic Notch (iPhone 13 / 14)
    {
      name: 'ios-notch',
      use: {
        ...devices['iPhone 14'],
      },
    },
    // 3. Android Baseline 6.67" FHD+ (Redmi Note / Poco)
    {
      name: 'android-6.67-fhd',
      use: {
        userAgent: 'Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36',
        viewport: { width: 412, height: 915 },
        deviceScaleFactor: 2.625,
        isMobile: true,
        hasTouch: true,
      },
    },
    // 4. Android Compact 6.1" (Galaxy S23/S24)
    {
      name: 'android-6.1-compact',
      use: {
        ...devices['Galaxy S9+'], // fallback close to 360x780 or define custom:
        viewport: { width: 360, height: 800 },
        deviceScaleFactor: 3,
        isMobile: true,
        hasTouch: true,
      },
    },
    // 5. Android Large Flagship 6.83" (Galaxy Ultra / Xiaomi Ultra)
    {
      name: 'android-6.83-ultra',
      use: {
        viewport: { width: 440, height: 960 },
        deviceScaleFactor: 3.5,
        isMobile: true,
        hasTouch: true,
      },
    },
    // 6. Desktop Gate & Operator View
    {
      name: 'desktop-gate',
      use: {
        viewport: { width: 1280, height: 800 },
        isMobile: false,
        hasTouch: false,
      },
    },
  ],
};

export default config;
```

---

## 4. One-Handed Reachability Curves (6.1" vs. 6.83")

- **On a compact 6.1" screen** (~146 mm height): The thumb can reach ~60% of the screen comfortably.
- **On a large 6.83" screen** (~163 mm height, 20:9 ratio): Reachability drops to ~38% of the bottom viewport.
- **Unified Guideline**: Keep all interactive triggers (tab navigation, payment button, ticket selection card, QR refresh) within the bottom `320px` of the viewport.
