import axios, {
  AxiosError,
  AxiosRequestConfig,
  InternalAxiosRequestConfig,
} from "axios";
import type { Row, User } from "../types";
import { notify } from "../services/notify";
import { errorMessage, markNotified } from "./errors";

export { errorMessage } from "./errors";

declare module "axios" {
  interface AxiosRequestConfig {
    /**
     * true: interceptor không hiện toast lỗi; nơi gọi tự xử lý lỗi.
     * Lỗi vẫn được reject như bình thường.
     */
    skipErrorToast?: boolean;
  }
}

/** Thời gian chờ tối đa cho một request thông thường. */
const REQUEST_TIMEOUT = 60_000;

let accessToken = "";

/** Axios không có interceptor, chỉ dùng để gọi /auth/refresh. */
const transport = axios.create({
  baseURL: "/api/v1",
  withCredentials: true,
  timeout: 30_000,
  headers: { "X-PIMs": "web" },
});

export const api = axios.create({
  baseURL: "/api/v1",
  withCredentials: true,
  timeout: REQUEST_TIMEOUT,
  headers: { "X-PIMs": "web" },
});

export function setToken(token: string) {
  accessToken = token;
}

let refreshing: Promise<{ accessToken: string; user: User }> | null = null;
/** Nhiều request cùng gặp 401 sẽ dùng chung một lần refresh. */
export function refresh() {
  if (!refreshing)
    refreshing = transport
      .post("/auth/refresh")
      .then((r) => {
        setToken(r.data.accessToken);
        return r.data;
      })
      .finally(() => {
        refreshing = null;
      });
  return refreshing;
}

/** Phiên không thể khôi phục: báo một lần rồi để AuthContext đưa về trang đăng nhập. */
function expireSession() {
  setToken("");
  notify.warning("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.", {
    title: "Phiên đăng nhập hết hạn",
    id: "session-expired",
  });
  window.dispatchEvent(new Event("pims:expired"));
}

/** Lỗi của request responseType=blob (tải Excel) có body JSON nằm trong Blob. */
async function readBlobError(error: AxiosError) {
  const res = error.response;
  if (!(res?.data instanceof Blob)) return;
  try {
    res.data = JSON.parse(await res.data.text());
  } catch {
    res.data = undefined;
  }
}

api.interceptors.request.use((config) => {
  if (accessToken) config.headers.Authorization = `Bearer ${accessToken}`;
  return config;
});

api.interceptors.response.use(
  (r) => r,
  async (error: AxiosError) => {
    // Request bị hủy chủ động (AbortController) không phải lỗi cần báo.
    if (error.code === "ERR_CANCELED") return Promise.reject(error);
    const config = error.config as
      | (InternalAxiosRequestConfig & { _retry?: boolean })
      | undefined;

    // 401 ở API nghiệp vụ: thử refresh một lần rồi gửi lại request.
    // 401 ở /auth/* (đăng nhập, đổi mật khẩu...) là lỗi nghiệp vụ, không refresh.
    if (
      error.response?.status === 401 &&
      config &&
      !config._retry &&
      !config.url?.startsWith("/auth/")
    ) {
      config._retry = true;
      try {
        await refresh();
      } catch {
        expireSession();
        markNotified(error);
        return Promise.reject(error);
      }
      // Lỗi của request gửi lại (nếu có) đi qua interceptor này một lần nữa.
      return api(config);
    }

    await readBlobError(error);
    if (!config?.skipErrorToast) {
      const message = errorMessage(error);
      // id theo status + nội dung: nhiều request lỗi giống nhau chỉ hiện một toast.
      notify.error(message, {
        id: `api:${error.response?.status ?? error.code}:${message}`,
      });
      markNotified(error);
    }
    return Promise.reject(error);
  },
);

export async function get(path: string, params?: Row, config?: AxiosRequestConfig) {
  return (await api.get(path, { ...config, params })).data;
}

export async function save(
  path: string,
  body: Row,
  method: "post" | "put" = "post",
  config?: AxiosRequestConfig,
) {
  return (await api[method](path, body, config)).data;
}

export async function downloadReport(params: Row) {
  const res = await api.get("/reports/excel", {
    params,
    responseType: "blob",
    // File Excel có thể lớn; nginx cho phép tối đa 120 giây.
    timeout: 120_000,
  });
  const url = URL.createObjectURL(res.data);
  const a = document.createElement("a");
  a.href = url;
  a.download = "pims-report.xlsx";
  a.click();
  URL.revokeObjectURL(url);
}

/** Tải tệp lên (multipart). Không đặt Content-Type để trình duyệt tự thêm boundary. */
export async function upload(path: string, file: File) {
  const body = new FormData();
  body.append("file", file);
  return (await api.post(path, body, { timeout: 120_000 })).data;
}
/** Tải tệp có kiểm tra quyền: gọi API kèm token rồi lưu blob về máy. */
export async function downloadFile(path: string, filename: string) {
  const res = await api.get(path, { responseType: "blob", timeout: 120_000 });
  const url = URL.createObjectURL(res.data);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename;
  a.click();
  URL.revokeObjectURL(url);
}
