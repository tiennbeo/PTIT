import { Suspense, useCallback, useState } from "react";
import { Outlet, useLocation } from "react-router-dom";
import { AppSidebar } from "../components/layout/AppSidebar";
import { AppHeader } from "../components/layout/AppHeader";
import { MobileNavigation } from "../components/layout/MobileNavigation";
import { CrystalLoader } from "../components/common/loading/CrystalLoader";
import { useViewport } from "../hooks/useViewport";

import { APP_SCROLL_ID } from "../constants/layout";

const STORAGE_KEY = "pims.sidebar.collapsed";

function readCollapsed(): boolean | null {
  try {
    const v = localStorage.getItem(STORAGE_KEY);
    return v === null ? null : v === "1";
  } catch {
    return null;
  }
}

/**
 * Application Shell: Sidebar | (Header cố định + Main Content).
 * Toàn bộ khung cao 100dvh, chỉ Main Content được cuộn.
 * Desktop/tablet: sidebar thu gọn được (lưu localStorage; tablet mặc định thu gọn).
 * Mobile: sidebar ẩn, mở bằng Drawer.
 */
export function AppLayout() {
  const { isMobile, isTablet } = useViewport();
  const [pref, setPref] = useState<boolean | null>(readCollapsed);
  const [drawer, setDrawer] = useState(false);
  const location = useLocation();
  const collapsed = pref ?? isTablet;
  const closeDrawer = useCallback(() => setDrawer(false), []);

  const toggle = () => {
    const next = !collapsed;
    setPref(next);
    try {
      localStorage.setItem(STORAGE_KEY, next ? "1" : "0");
    } catch {
      // localStorage bị chặn (chế độ riêng tư): chỉ giữ trong phiên.
    }
  };

  return (
    <div className={`app-shell${collapsed && !isMobile ? " is-collapsed" : ""}${isMobile ? " is-mobile" : ""}`}>
      <a className="skip-link" href={`#${APP_SCROLL_ID}`}>
        Bỏ qua menu, tới nội dung
      </a>
      {/* Nút thu gọn nằm ở header (một nút duy nhất cho thao tác này). */}
      {!isMobile && <AppSidebar collapsed={collapsed} />}
      {isMobile && <MobileNavigation open={drawer} onClose={closeDrawer} />}
      <div className="app-main">
        <AppHeader mobile={isMobile} collapsed={collapsed} onMenu={isMobile ? () => setDrawer(true) : toggle} />
        <main id={APP_SCROLL_ID} className="app-content" tabIndex={-1}>
          {/* Chỉ vùng nội dung chờ tải trang (lazy), menu và header giữ nguyên. */}
          <Suspense fallback={<CrystalLoader variant="inline" message="Đang tải giao diện..." />}>
            <div key={location.pathname} className="app-page">
              <Outlet />
            </div>
          </Suspense>
        </main>
      </div>
    </div>
  );
}
