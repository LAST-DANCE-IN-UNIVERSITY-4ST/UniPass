import type { ThemeConfig } from "antd"

export const antdTheme: ThemeConfig = {
  token: {
    colorPrimary: "#07965f",
    colorSuccess: "#159957",
    colorWarning: "#e99a16",
    colorError: "#d64545",
    colorInfo: "#1686d9",
    colorBgLayout: "#f6f9f8",
    colorBgContainer: "#ffffff",
    colorBorder: "#e4ebe8",
    colorBorderSecondary: "#e4ebe8",
    colorText: "#233b3b",
    colorTextSecondary: "#718582",
    borderRadius: 8,
    borderRadiusLG: 12,
    controlHeight: 40,
  },
  components: {
    Layout: { headerBg: "#006b45", siderBg: "#006b45", bodyBg: "#f6f9f8" },
    Menu: { darkItemBg: "#006b45", darkSubMenuItemBg: "#006b45" },
    Tabs: {
      itemColor: "#718582",
      itemSelectedColor: "#07965f",
      itemHoverColor: "#067d50",
      inkBarColor: "#07965f",
    },
    Segmented: {
      trackBg: "#f2f6f5",
      trackPadding: 4,
      itemColor: "#718582",
      itemHoverColor: "#233b3b",
      itemSelectedBg: "#ffffff",
      itemSelectedColor: "#07965f",
    },
    Button: {
      colorPrimary: "#07965f",
      colorPrimaryHover: "#067d50",
      colorPrimaryActive: "#006b45",
    },
  },
}
