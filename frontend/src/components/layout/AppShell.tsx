"use client"

import React, { useState, type ReactNode } from "react"
import { Drawer, Layout } from "antd"
import { Footer } from "../common/Footer"
import { AppHeader } from "./AppHeader"
import { SidebarNavigation } from "./SidebarNavigation"
import { BottomNav } from "./BottomNav"
import { ShortBalanceToast } from "../../features/notifications/components/ShortBalanceToast"
import { useAuthStore } from "../../stores/authStore"
import { useTranslation } from "../../lib/i18n/i18nContext"

const { Sider, Content } = Layout

export interface AppShellProps {
  children: ReactNode
}

/**
 * Main application shell integrating Header, Desktop Layout.Sider, Mobile Drawer,
 * Bottom Navigation, and the content container (unipass-design-system §4, §9).
 */
export function AppShell({ children }: AppShellProps) {
  const [collapsed, setCollapsed] = useState(false)
  const [drawerOpen, setDrawerOpen] = useState(false)
  const user = useAuthStore((s) => s.user)
  const { t } = useTranslation()

  const isPassenger = user?.userType === "PASSENGER"

  return (
    <div className="min-h-dvh flex flex-col bg-page text-text">
      {/* Top Header */}
      <AppHeader
        collapsed={collapsed}
        onToggleCollapse={() => setCollapsed((c) => !c)}
        onOpenDrawer={() => setDrawerOpen(true)}
      />
      {isPassenger ? <ShortBalanceToast /> : null}

      {/* Main Body with Ant Design Layout.Sider + Content */}
      <Layout hasSider className="flex-1 w-full bg-page">
        {/* Desktop Sidebar using Layout.Sider with collapsed prop */}
        <Sider
          aria-label="Desktop sidebar"
          collapsible
          collapsed={collapsed}
          trigger={null}
          width={240}
          collapsedWidth={80}
          className="hidden lg:block !bg-primary-deep border-r border-surface/10 flex-shrink-0 select-none"
          style={{ backgroundColor: "var(--color-primary-deep)" }}
        >
          <div
            className="sticky top-18 flex max-h-[calc(100dvh-4.5rem)] min-h-[calc(100dvh-4.5rem)] flex-col overflow-y-auto py-2"
            style={{
              backgroundColor: "var(--color-primary-deep)",
              backgroundImage: collapsed ? undefined : "url('/images/sidebar-bg.jpg?v=3')",
              backgroundSize: "100% auto",
              backgroundPosition: "center bottom",
              backgroundRepeat: "no-repeat",
            }}
          >
            <SidebarNavigation collapsed={collapsed} />
          </div>
        </Sider>

        {/* Mobile/Tablet Drawer Navigation */}
        <Drawer
          title={
            <div className="flex items-center gap-2 text-text-inverse">
              <span className="font-bold text-base">
                {t("layout.brandTitle", { fallback: "UniPass" })}
              </span>
            </div>
          }
          placement="left"
          open={drawerOpen}
          onClose={() => setDrawerOpen(false)}
          className="lg:hidden"
          styles={{
            wrapper: {
              width: 280,
              maxWidth: "80vw",
            },
            header: {
              background: "var(--gradient-hero)",
              borderBottom: "1px solid var(--color-surface-muted)",
              color: "var(--color-text-inverse)",
            },
            body: {
              backgroundColor: "var(--color-primary-deep)",
              backgroundImage: "url('/images/sidebar-bg.jpg?v=3')",
              backgroundSize: "100% auto",
              backgroundPosition: "center bottom",
              backgroundRepeat: "no-repeat",
              padding: "0.5rem",
            },
          }}
        >
          <SidebarNavigation onItemClick={() => setDrawerOpen(false)} />
        </Drawer>

        {/* Content Container */}
        <Content
          className={`flex min-w-0 flex-1 flex-col min-h-[calc(100dvh-4rem)] overflow-x-hidden bg-page text-text sm:min-h-[calc(100dvh-4.5rem)] ${
            isPassenger
              ? "pb-[calc(3.75rem+env(safe-area-inset-bottom))] md:pb-0"
              : ""
          }`}
        >
          <div
            className={`w-full min-w-0 flex-1 ${
              isPassenger ? "mx-auto max-w-lg px-3 py-3 sm:max-w-none sm:p-6 md:p-8" : "p-4 sm:p-6 md:p-8"
            }`}
          >
            {children}
          </div>
          {/* Full footer is too dense on passenger phones; keep it from md up. */}
          <div className={isPassenger ? "hidden md:block" : undefined}>
            <Footer />
          </div>
        </Content>
      </Layout>

      {/* Mobile Bottom Navigation for Passenger */}
      <BottomNav />
    </div>
  )
}
