import { CSSProperties, useEffect } from "react";
import logo from "../../../assets/images/logo.png";
import logo320 from "../../../assets/images/logo-320.png";
import "./CrystalLoader.css";

export type CrystalLoaderVariant = "fullscreen" | "overlay" | "inline";

export interface CrystalLoaderProps {
  variant?: CrystalLoaderVariant;
  /** Nội dung trạng thái, mặc định "Đang tải dữ liệu". Dấu "..." ở cuối được thay bằng hiệu ứng ba chấm. */
  message?: string;
  /** Kích thước logo (px). Mặc định: fullscreen 120 (mobile 104), overlay 90 (mobile 80), inline 52. */
  size?: number;
  /** Hiện chữ PIMs. Mặc định: có ở fullscreen/overlay, không ở inline. */
  showBrand?: boolean;
  className?: string;
  /**
   * Trì hoãn hiện (ms) để request nhanh không gây nhấp nháy.
   * Trong lúc chờ, lớp phủ vẫn chặn thao tác nhưng chưa hiện ra.
   */
  delay?: number;
  /** true: chạy hiệu ứng mờ dần rồi gọi onExited. */
  leaving?: boolean;
  onExited?: () => void;
}

const DEFAULT_SIZE: Record<CrystalLoaderVariant, number> = {
  fullscreen: 120,
  overlay: 90,
  inline: 52,
};
const DEFAULT_DELAY: Record<CrystalLoaderVariant, number> = {
  fullscreen: 150,
  overlay: 200,
  inline: 200,
};
/** Dự phòng nếu animationend không bắn (vd tab bị ẩn): không để loader treo. */
const EXIT_FALLBACK_MS = 700;

/**
 * Crystal Orbit Loading: logo PIMs ở giữa, vòng trong xoay thuận (1.8s),
 * vòng ngoài xoay ngược (3s), quầng sáng Crystal Glow phía sau.
 * Chỉ dùng transform/opacity cho chuyển động nên mượt trên mọi màn hình.
 */
export function CrystalLoader({
  variant = "inline",
  message = "Đang tải dữ liệu",
  size,
  showBrand = variant !== "inline",
  className = "",
  delay = DEFAULT_DELAY[variant],
  leaving = false,
  onExited,
}: CrystalLoaderProps) {
  const logoSize = size ?? DEFAULT_SIZE[variant];
  const text = message.replace(/(\.{3}|…)\s*$/, "");

  useEffect(() => {
    if (!leaving || !onExited) return;
    const t = window.setTimeout(onExited, EXIT_FALLBACK_MS);
    return () => window.clearTimeout(t);
  }, [leaving, onExited]);

  return (
    <div
      className={`crystal-loader crystal-loader--${variant}${leaving ? " is-leaving" : ""} ${className}`.trim()}
      role="status"
      aria-live="polite"
      aria-busy={!leaving}
      style={
        {
          ...(size ? { "--cl-logo": `${size}px` } : null),
          "--cl-delay": `${delay}ms`,
        } as CSSProperties
      }
      onAnimationEnd={(e) => {
        if (
          leaving &&
          e.target === e.currentTarget &&
          e.animationName === "crystal-loader-out"
        )
          onExited?.();
      }}
    >
      <div className="crystal-loader__content">
        <div className="crystal-loader__orbit" aria-hidden="true">
          <span className="crystal-loader__glow" />
          <span className="crystal-loader__halo" />
          <span className="crystal-loader__ring crystal-loader__ring--outer" />
          <span className="crystal-loader__ring crystal-loader__ring--inner" />
          {/* Logo PNG gốc; trình duyệt chọn bản 320px (đủ nét Retina cho ≤160px) hoặc bản gốc khi cần lớn hơn. */}
          <img
            className="crystal-loader__logo"
            src={logo320}
            srcSet={`${logo320} 320w, ${logo} 1254w`}
            sizes={`${logoSize}px`}
            width={logoSize}
            height={logoSize}
            alt=""
            draggable={false}
            decoding="async"
          />
        </div>
        {showBrand && <p className="crystal-loader__brand">PIMs</p>}
        <p className="crystal-loader__message">
          {text}
          <span className="crystal-loader__dots" aria-hidden="true">
            <i />
            <i />
            <i />
          </span>
        </p>
      </div>
    </div>
  );
}
