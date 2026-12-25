import { useState } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { errorMessage, wasNotified } from "../api/errors";
import { notify } from "../services/notify";

/**
 * Chạy một thao tác ghi. Chỉ báo thành công sau khi backend xác nhận,
 * rồi làm mới toàn bộ dữ liệu đang cache.
 * Lỗi API đã được interceptor báo bằng toast; ở đây chỉ báo lỗi chưa được báo
 * (vd lỗi phát sinh trong code frontend) để không bị trùng.
 */
export function useAction() {
  const cache = useQueryClient();
  const [busy, setBusy] = useState(false);
  const run = async (fn: () => Promise<any>, success = "Đã lưu thành công") => {
    setBusy(true);
    try {
      const r = await fn();
      await cache.invalidateQueries();
      notify.success(success);
      if (r?.warning) notify.warning(r.warning);
      return true;
    } catch (e) {
      if (!wasNotified(e)) notify.error(errorMessage(e));
      return false;
    } finally {
      setBusy(false);
    }
  };
  return { busy, run };
}
