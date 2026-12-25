import {
  createContext,
  ReactNode,
  useCallback,
  useMemo,
  useRef,
  useState,
} from "react";
import { CrystalLoader } from "../components/common/loading/CrystalLoader";

/**
 * Lớp phủ Crystal Loading dùng chung cho tác vụ quan trọng hoặc kéo dài
 * (đăng nhập, xuất báo cáo...). Không dùng cho mọi API.
 *
 * Mỗi tác vụ có một id riêng: nhiều tác vụ chạy đồng thời thì lớp phủ chỉ tắt
 * khi tác vụ cuối cùng kết thúc, và hiển thị nội dung của tác vụ mới nhất.
 */
export interface LoadingApi {
  /** Bắt đầu một tác vụ; trả về hàm kết thúc (gọi nhiều lần cũng an toàn). */
  start: (message?: string) => () => void;
  /** Chạy fn kèm lớp phủ; luôn tắt trong finally, kể cả khi lỗi/timeout/hủy. */
  run: <T>(fn: () => Promise<T>, message?: string) => Promise<T>;
  /** Có tác vụ đang chạy. */
  active: boolean;
}

/** Dự phòng: tự tắt sau thời gian này (dài hơn timeout lớn nhất của API là 120 giây). */
const MAX_TASK_MS = 130_000;

export const LoadingContext = createContext<LoadingApi | null>(null);

export function LoadingProvider({ children }: { children: ReactNode }) {
  const [tasks, setTasks] = useState<{ id: number; message: string }[]>([]);
  const seq = useRef(0);

  const start = useCallback((message = "Đang xử lý...") => {
    const id = ++seq.current;
    setTasks((t) => [...t, { id, message }]);
    let done = false;
    const stop = () => {
      if (done) return;
      done = true;
      window.clearTimeout(timer);
      setTasks((t) => t.filter((x) => x.id !== id));
    };
    const timer = window.setTimeout(stop, MAX_TASK_MS);
    return stop;
  }, []);

  const run = useCallback(
    async <T,>(fn: () => Promise<T>, message?: string) => {
      const stop = start(message);
      try {
        return await fn();
      } finally {
        stop();
      }
    },
    [start],
  );

  const api = useMemo(
    () => ({ start, run, active: tasks.length > 0 }),
    [start, run, tasks.length],
  );
  const current = tasks[tasks.length - 1];

  return (
    <LoadingContext.Provider value={api}>
      {children}
      {current && <CrystalLoader variant="overlay" message={current.message} />}
    </LoadingContext.Provider>
  );
}
