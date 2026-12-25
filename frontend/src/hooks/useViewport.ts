import { useSyncExternalStore } from "react";
import { breakpoints } from "../theme/tokens";

const queries = {
  mobile: `(max-width: ${breakpoints.tablet - 0.02}px)`,
  desktop: `(min-width: ${breakpoints.desktop}px)`,
};

function subscribe(cb: () => void) {
  const lists = Object.values(queries).map((q) => window.matchMedia(q));
  lists.forEach((l) => l.addEventListener("change", cb));
  return () => lists.forEach((l) => l.removeEventListener("change", cb));
}
function snapshot() {
  if (window.matchMedia(queries.mobile).matches) return "mobile";
  if (window.matchMedia(queries.desktop).matches) return "desktop";
  return "tablet";
}

export type Viewport = "mobile" | "tablet" | "desktop";

/** Breakpoint hiện tại: mobile < 768 ≤ tablet < 1024 ≤ desktop. */
export function useViewport() {
  const vp = useSyncExternalStore(subscribe, snapshot, () => "desktop") as Viewport;
  return {
    viewport: vp,
    isMobile: vp === "mobile",
    isTablet: vp === "tablet",
    isDesktop: vp === "desktop",
  };
}
