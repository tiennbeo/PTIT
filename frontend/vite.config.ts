import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      "/api": {
        target: process.env.API_PROXY_TARGET || "http://localhost:8081",
        // target: process.env.API_PROXY_TARGET || "http://100.71.185.20:8081",
        changeOrigin: true,
      },
    },
  },
});
