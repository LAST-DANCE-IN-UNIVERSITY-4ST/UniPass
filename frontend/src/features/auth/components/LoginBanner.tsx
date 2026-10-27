"use client"

import React from "react"
import Image from "next/image"
import {
  SafetyOutlined,
  LinkOutlined,
  LineChartOutlined,
} from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"

/** Left column of the auth pages: emblem, system name and three value badges (UNI-14 SPECS §1.9 mục 31–32). */
export function LoginBanner() {
  const { t } = useTranslation()
  return (
    <section className="lg:w-1/2 relative bg-primary-dark overflow-hidden flex flex-col justify-between shrink-0 min-h-[360px] lg:min-h-full p-6 sm:p-8 lg:p-10">
      {/* Background Image: High-Resolution 8K Bus & Metro Artwork */}
      <div
        className="absolute inset-0 bg-cover bg-center transition-transform duration-700 ease-out"
        style={{ backgroundImage: "url('/images/login-banner.jpg')" }}
        aria-hidden="true"
      />

      {/* Emerald & Dark Atmospheric Overlays for maximum contrast and sharpness */}
      <div className="absolute inset-0 bg-gradient-to-b from-black/55 via-transparent to-black/75 pointer-events-none" />
      <div className="absolute inset-0 bg-primary/20 mix-blend-multiply pointer-events-none" />

      {/* 1. Top Header: FMC Emblem & Governmental Typography */}
      <header className="relative z-10 flex items-center gap-3">
        <Image
          src="/images/fmc-logo.svg"
          alt={t("auth.banner.logoAlt", { fallback: "Biểu trưng Trung tâm Quản lý và Điều hành giao thông Thành phố" })}
          width={44}
          height={44}
          className="w-10 h-10 sm:w-11 sm:h-11 drop-shadow-lg shrink-0"
          priority
        />
        <div>
          <div className="text-white font-bold text-xs sm:text-sm tracking-wider uppercase drop-shadow-md">
            {t("auth.banner.authority", { fallback: "Ủy ban nhân dân thành phố Hà Nội" })}
          </div>
          <div className="text-white/95 text-[11px] sm:text-xs font-medium tracking-wide drop-shadow-md">
            {t("auth.banner.center", { fallback: "Trung tâm Quản lý và Điều hành giao thông Thành phố" })}
          </div>
        </div>
      </header>

      {/* 2. Middle Hero Title: Razor-sharp vector typography */}
      <div className="relative z-10 my-auto py-4">
        <div className="text-white/90 text-sm sm:text-base font-semibold tracking-wide drop-shadow-md">
          {t("auth.banner.kicker", { fallback: "Hệ thống quản lý bù trừ" })}
        </div>
        <h2 className="text-2xl sm:text-3xl lg:text-4xl font-extrabold text-white tracking-tight leading-tight mt-1 mb-2 drop-shadow-lg">
          {t("auth.banner.title", { fallback: "Doanh thu vé liên thông" })}
        </h2>
        <div className="inline-block text-xs sm:text-sm font-bold text-bus tracking-widest uppercase bg-black/40 px-3 py-1 rounded-md border border-white/15 backdrop-blur-sm shadow-sm mb-3">
          BUS - METRO
        </div>
        <p className="text-xs sm:text-sm text-white/85 max-w-md m-0 leading-relaxed drop-shadow-md hidden sm:block">
          {t("auth.banner.tagline", { fallback: "Kết nối giao thông công cộng — Minh bạch doanh thu — Phục vụ người dân tốt hơn" })}
        </p>
      </div>

      {/* 3. Bottom Value Badges: Crisp SVG Icons and Frosted Glass Container */}
      <div className="relative z-10 grid grid-cols-3 gap-2 sm:gap-4 p-3 sm:p-4 rounded-xl text-white">
        <div className="flex items-center gap-2 sm:gap-3">
          <SafetyOutlined className="text-base sm:text-xl text-primary-soft shrink-0" aria-hidden />
          <div className="leading-tight">
            <div className="text-[11px] sm:text-xs font-bold text-white">{t("auth.banner.safeTitle", { fallback: "An toàn" })}</div>
            <div className="text-[10px] text-white/75">{t("auth.banner.safeText", { fallback: "Bảo mật" })}</div>
          </div>
        </div>
        <div className="flex items-center gap-2 sm:gap-3 border-l border-white pl-2 sm:pl-4">
          <LinkOutlined className="text-base sm:text-xl text-primary-soft shrink-0" aria-hidden />
          <div className="leading-tight">
            <div className="text-[11px] sm:text-xs font-bold text-white">{t("auth.banner.linkTitle", { fallback: "Kết nối" })}</div>
            <div className="text-[10px] text-white/75">{t("auth.banner.linkText", { fallback: "Liên thông" })}</div>
          </div>
        </div>
        <div className="flex items-center gap-2 sm:gap-3 border-l border-white pl-2 sm:pl-4">
          <LineChartOutlined className="text-base sm:text-xl text-primary-soft shrink-0" aria-hidden />
          <div className="leading-tight">
            <div className="text-[11px] sm:text-xs font-bold text-white">{t("auth.banner.clearTitle", { fallback: "Minh bạch" })}</div>
            <div className="text-[10px] text-white/75">{t("auth.banner.clearText", { fallback: "Hiệu quả" })}</div>
          </div>
        </div>
      </div>
    </section>
  )
}
