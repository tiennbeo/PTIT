/**
 * Design System PIMs – Crystal Enterprise / Hybrid Glass.
 *
 * Nguồn duy nhất cho màu sắc, kích thước, z-index và thời gian chuyển động.
 * - CSS dùng các biến --pims-* (được sinh từ file này khi ứng dụng khởi động).
 * - Ant Design dùng antdTheme (theme/antdTheme.ts) đọc cùng giá trị.
 * Muốn chỉnh giao diện sau khi trải nghiệm thực tế: sửa tại đây.
 */

export const colors = {
  navy: "#071B3D",
  navy2: "#163B70",
  royal: "#0047FF",
  cyan: "#00A8FF",
  orange: "#FF7A00",
  bg: "#F0F5FF",
  surface: "#FFFFFF",
  surface2: "#F8FAFC",
  text: "#0F172A",
  text2: "#64748B",
  border: "#E2E8F0",
  /** Viền ô nhập: đậm hơn border để đủ tương phản (WCAG non-text 3:1 gần đạt). */
  borderStrong: "#CBD5E1",
  tableHeader: "#F1F5FB",
  rowHover: "#F5F8FF",
  success: "#16A34A",
  warning: "#F59E0B",
  error: "#DC2626",
  info: "#2563EB",
} as const;

/** Cặp màu chữ/nền cho badge dạng pill. Luôn đi kèm nhãn văn bản. */
export const tones = {
  blue: { fg: "#0039CC", bg: "#E8EFFF" },
  purple: { fg: "#6D28D9", bg: "#F1EAFE" },
  teal: { fg: "#0F766E", bg: "#E2F6F3" },
  slate: { fg: "#475569", bg: "#EEF2F7" },
  green: { fg: "#15803D", bg: "#E7F6EC" },
  gray: { fg: "#64748B", bg: "#F1F5F9" },
  orange: { fg: "#C2410C", bg: "#FFF1E5" },
  red: { fg: "#B91C1C", bg: "#FDECEC" },
  cyan: { fg: "#0369A1", bg: "#E3F4FD" },
} as const;
export type Tone = keyof typeof tones;

/** Bảng màu biểu đồ (theo thứ tự trạng thái dự án). */
export const chartPalette = ["#94A3B8", colors.royal, colors.warning, colors.success, "#64748B"];

export const font = {
  family: '"Be Vietnam Pro", Inter, system-ui, -apple-system, "Segoe UI", sans-serif',
  pageTitle: 26,
  pageTitleMobile: 22,
  section: 18,
  card: 16,
  body: 14,
  small: 13,
  xs: 12,
} as const;

export const radius = {
  sm: 8,
  md: 10,
  lg: 14,
  xl: 16,
  pill: 999,
} as const;

export const layout = {
  sidebar: 256,
  sidebarCollapsed: 76,
  header: 64,
  headerMobile: 56,
  contentPad: 24,
  contentPadTablet: 16,
  contentPadMobile: 12,
  gap: 16,
  controlHeight: 40,
  rowHeight: 56,
  touch: 44,
} as const;

/** Thứ tự lớp hiển thị dùng chung; antd Modal/Drawer mặc định 1000. */
export const zIndex = {
  header: 90,
  sidebar: 100,
  overlayLoader: 2000,
  toast: 2100,
  fullscreenLoader: 2300,
} as const;

export const motion = {
  fast: 150,
  base: 200,
  sidebar: 220,
  drawer: 250,
} as const;

export const breakpoints = {
  /** < tablet = mobile */
  tablet: 768,
  /** >= desktop = desktop */
  desktop: 1024,
} as const;

/** Số bản ghi mỗi trang. */
export const pageSizes = {
  options: [5, 10, 20, 50],
  desktop: 10,
  tablet: 10,
  mobile: 5,
} as const;

/** Sinh biến CSS --pims-* lên :root để mọi file CSS dùng chung. */
export function applyCssVariables(root: HTMLElement = document.documentElement) {
  const vars: Record<string, string> = {};
  const kebab = (s: string) => s.replace(/[A-Z0-9]+/g, (m) => "-" + m.toLowerCase());
  Object.entries(colors).forEach(([k, v]) => (vars[`--pims-${kebab(k)}`] = v));
  Object.entries(tones).forEach(([k, v]) => {
    vars[`--pims-tone-${k}-fg`] = v.fg;
    vars[`--pims-tone-${k}-bg`] = v.bg;
  });
  Object.entries(radius).forEach(([k, v]) => (vars[`--pims-radius-${k}`] = `${v}px`));
  Object.entries(layout).forEach(([k, v]) => (vars[`--pims-${kebab(k)}`] = `${v}px`));
  Object.entries(zIndex).forEach(([k, v]) => (vars[`--pims-z-${kebab(k)}`] = String(v)));
  Object.entries(motion).forEach(([k, v]) => (vars[`--pims-motion-${kebab(k)}`] = `${v}ms`));
  vars["--pims-font"] = font.family;
  Object.entries(font).forEach(([k, v]) => {
    if (typeof v === "number") vars[`--pims-fs-${kebab(k)}`] = `${v}px`;
  });
  Object.entries(vars).forEach(([k, v]) => root.style.setProperty(k, v));
}
