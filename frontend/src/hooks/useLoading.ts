import { useContext } from "react";
import { LoadingContext } from "../contexts/LoadingContext";

/**
 * Lớp phủ Crystal Loading dùng chung.
 *
 *   const loading = useLoading();
 *   await loading.run(() => downloadReport(params), "Đang xuất báo cáo Excel...");
 */
export function useLoading() {
  const ctx = useContext(LoadingContext);
  if (!ctx) throw new Error("useLoading phải được dùng bên trong <LoadingProvider>");
  return ctx;
}
