import { useEffect } from "react";
import { useLocation } from "react-router-dom";
import { Drawer } from "antd";
import { AppSidebar } from "./AppSidebar";

/** Sidebar dạng Drawer trên mobile: có backdrop, nút đóng, tự đóng khi chuyển trang. */
export function MobileNavigation({ open, onClose }: { open: boolean; onClose: () => void }) {
  const location = useLocation();
  useEffect(() => {
    onClose();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [location.pathname]);
  return (
    <Drawer
      open={open}
      onClose={onClose}
      placement="left"
      width={288}
      closable={false}
      rootClassName="app-mobile-nav"
      styles={{ body: { padding: 0 } }}
      aria-label="Menu điều hướng"
    >
      <AppSidebar onClose={onClose} onNavigate={onClose} />
    </Drawer>
  );
}
