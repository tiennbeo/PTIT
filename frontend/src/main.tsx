import ReactDOM from "react-dom/client";
import { BrowserRouter } from "react-router-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { App as AntApp, ConfigProvider } from "antd";
import viVN from "antd/locale/vi_VN";
import dayjs from "dayjs";
import "dayjs/locale/vi";
import { AuthProvider } from "./contexts/AuthContext";
import { LoadingProvider } from "./contexts/LoadingContext";
import { AppRoutes } from "./routes/AppRoutes";
import { ToastViewport } from "./components/toast/ToastViewport";
import { antdTheme } from "./theme/antdTheme";
import { applyCssVariables } from "./theme/tokens";
import "./styles/global.css";
dayjs.locale("vi");
// Sinh biến CSS --pims-* từ tokens.ts trước khi vẽ giao diện.
applyCssVariables();
const client = new QueryClient({
  defaultOptions: {
    queries: { retry: 1, refetchOnWindowFocus: true, staleTime: 15000 },
  },
});
ReactDOM.createRoot(document.getElementById("root")!).render(
  <ConfigProvider locale={viVN} theme={antdTheme}>
    <AntApp>
      <QueryClientProvider client={client}>
        <BrowserRouter>
          <LoadingProvider>
            <AuthProvider>
              <AppRoutes />
            </AuthProvider>
          </LoadingProvider>
        </BrowserRouter>
        {/* Toast dùng chung: hoạt động cả ở trang đăng nhập và mọi trang nghiệp vụ. */}
        <ToastViewport />
      </QueryClientProvider>
    </AntApp>
  </ConfigProvider>,
);
