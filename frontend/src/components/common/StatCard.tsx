import { ReactNode } from "react";
import type { Tone } from "../../theme/tokens";

/** Thẻ thống kê: icon nhỏ, nhãn, số liệu. Chỉ dùng với số liệu thật từ backend. */
export function StatCard({
  label,
  value,
  icon,
  tone = "blue",
  hint,
  suffix,
}: {
  label: ReactNode;
  value: ReactNode;
  icon?: ReactNode;
  tone?: Tone;
  hint?: ReactNode;
  suffix?: ReactNode;
}) {
  return (
    <div className={`stat-card stat-card--${tone}`}>
      {icon && (
        <span className="stat-card__icon" aria-hidden="true">
          {icon}
        </span>
      )}
      <div className="stat-card__body">
        <span className="stat-card__label">{label}</span>
        <span className="stat-card__value">
          {value}
          {suffix && <small>{suffix}</small>}
        </span>
        {hint && <span className="stat-card__hint">{hint}</span>}
      </div>
    </div>
  );
}
