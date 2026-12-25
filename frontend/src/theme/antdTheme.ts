import type { ThemeConfig } from "antd";
import { colors, font, layout, motion, radius } from "./tokens";

const reducedMotion =
  typeof window !== "undefined" &&
  window.matchMedia?.("(prefers-reduced-motion: reduce)").matches;

/** Theme Ant Design dùng chung, đọc từ tokens.ts. */
export const antdTheme: ThemeConfig = {
  token: {
    colorPrimary: colors.royal,
    colorInfo: colors.info,
    colorSuccess: colors.success,
    colorWarning: colors.warning,
    colorError: colors.error,
    colorText: colors.text,
    colorTextSecondary: colors.text2,
    colorTextDescription: colors.text2,
    colorBorder: colors.borderStrong,
    colorBorderSecondary: colors.border,
    colorBgLayout: colors.bg,
    colorBgContainer: colors.surface,
    colorLink: colors.royal,
    fontFamily: font.family,
    fontSize: font.body,
    controlHeight: layout.controlHeight,
    controlHeightLG: 44,
    controlHeightSM: 30,
    borderRadius: radius.md,
    borderRadiusLG: radius.lg,
    borderRadiusSM: radius.sm,
    motionDurationFast: `${motion.fast / 1000}s`,
    motionDurationMid: `${motion.base / 1000}s`,
    motionDurationSlow: `${motion.drawer / 1000}s`,
    motion: !reducedMotion,
    boxShadowTertiary: "0 1px 2px rgba(15, 23, 42, 0.04)",
  },
  components: {
    Button: {
      fontWeight: 600,
      primaryShadow: "0 6px 14px -8px rgba(0, 71, 255, 0.55)",
      defaultShadow: "none",
      dangerShadow: "none",
    },
    Card: {
      paddingLG: 20,
      headerFontSize: font.card,
      headerHeight: 52,
    },
    Table: {
      headerBg: colors.tableHeader,
      headerColor: "#475569",
      headerSplitColor: "transparent",
      rowHoverBg: colors.rowHover,
      borderColor: colors.border,
      cellPaddingBlock: 10,
      cellPaddingInline: 16,
      headerBorderRadius: radius.md,
      fixedHeaderSortActiveBg: colors.tableHeader,
    },
    Modal: {
      borderRadiusLG: radius.xl,
      titleFontSize: font.section,
    },
    Form: {
      labelFontSize: font.small,
      verticalLabelPadding: "0 0 6px",
      itemMarginBottom: 18,
    },
    Tabs: {
      titleFontSize: font.body,
    },
    Menu: {
      itemHeight: 44,
      iconSize: 18,
      collapsedIconSize: 18,
      itemBorderRadius: radius.md,
      itemMarginInline: 10,
      itemMarginBlock: 4,
      darkItemBg: "transparent",
      darkSubMenuItemBg: "transparent",
      darkItemColor: "rgba(255, 255, 255, 0.74)",
      darkItemHoverColor: "#FFFFFF",
      darkItemHoverBg: "rgba(255, 255, 255, 0.08)",
      darkItemSelectedColor: "#FFFFFF",
      darkGroupTitleColor: "rgba(167, 186, 214, 0.72)",
      groupTitleFontSize: 11,
    },
    Pagination: {
      itemSize: 34,
    },
    Dropdown: {
      paddingBlock: 8,
    },
    Drawer: {
      paddingLG: 20,
    },
  },
};
