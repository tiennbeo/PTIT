import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
  ReactNode,
} from "react";
import { useQueryClient } from "@tanstack/react-query";
import { api, refresh, setToken } from "../api/client";
import { CrystalLoader } from "../components/common/loading/CrystalLoader";
import type { User } from "../types";

type AuthState = {
  user: User | null;
  ready: boolean;
  login: (username: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  reload: () => Promise<void>;
  can: (p: string) => boolean;
};

const Context = createContext<AuthState>(null!);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null),
    [ready, setReady] = useState(false),
    [bootDone, setBootDone] = useState(false);
  const endBoot = useCallback(() => setBootDone(true), []);
  const cache = useQueryClient();
  useEffect(() => {
    let live = true;
    refresh()
      .then((r) => {
        if (live) setUser(r.user);
      })
      .catch(() => {})
      .finally(() => {
        if (live) setReady(true);
      });
    const expire = () => {
      setUser(null);
      cache.clear();
    };
    window.addEventListener("pims:expired", expire);
    return () => {
      live = false;
      window.removeEventListener("pims:expired", expire);
    };
  }, [cache]);
  const reload = async () => {
    // Chạy ngầm mỗi 60 giây để cập nhật quyền; lỗi không cần báo cho người dùng.
    const r = await api.get("/auth/me", { skipErrorToast: true });
    setUser(r.data);
  };
  useEffect(() => {
    if (!user) return;
    const t = window.setInterval(() => {
      reload().catch(() => {});
    }, 60000);
    return () => clearInterval(t);
  }, [user?.id]);
  const login = async (username: string, password: string) => {
    // Trang đăng nhập tự hiện toast "Đăng nhập thất bại", interceptor không báo lần nữa.
    const r = await api.post(
      "/auth/login",
      { username, password },
      { skipErrorToast: true },
    );
    setToken(r.data.accessToken);
    cache.clear();
    setUser(r.data.user);
  };
  const logout = async () => {
    try {
      await api.post("/auth/logout");
    } finally {
      setToken("");
      cache.clear();
      setUser(null);
    }
  };
  return (
    <Context.Provider
      value={{
        user,
        ready,
        login,
        logout,
        reload,
        can: (p) => !!user?.permissions.includes(p),
      }}
    >
      {/* Chỉ dựng trang khi đã biết trạng thái phiên, tránh lộ trang đăng nhập/dashboard sai. */}
      {ready && children}
      {/* Màn hình khởi động: khi sẵn sàng thì mờ dần trên nền trang đã dựng xong. */}
      {!bootDone && (
        <CrystalLoader
          variant="fullscreen"
          message="Đang khởi tạo hệ thống..."
          leaving={ready}
          onExited={endBoot}
        />
      )}
    </Context.Provider>
  );
}

export const useAuth = () => useContext(Context);
