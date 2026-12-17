import React from "react";
import { cn } from "../lib/utils";

const GRID_DECORATION_STYLE: React.CSSProperties = {
  backgroundImage: `
    radial-gradient(ellipse 120% 80% at 85% 25%, rgba(99, 102, 241, 0.22), transparent 52%),
    linear-gradient(rgba(255, 255, 255, 0.45) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.45) 1px, transparent 1px)
  `,
  backgroundSize: "100% 100%, 22px 22px, 22px 22px",
  maskImage: "linear-gradient(to left, black 55%, transparent 100%)",
  WebkitMaskImage: "linear-gradient(to left, black 55%, transparent 100%)",
};

export type PageGradientBannerProps = {
  title: string;
  description?: React.ReactNode;
  /** 顶部灰色小字（如「FunAgent / 广场」）；不传则不展示 */
  breadcrumb?: string;
  className?: string;
};

/**
 * 列表 / 广场通用渐变顶栏：与广场页一致的渐变背景 + 右侧 CSS 网格装饰。
 */
export const PageGradientBanner: React.FC<PageGradientBannerProps> = ({
  title,
  description,
  breadcrumb,
  className,
}) => {
  return (
    <div
      className={cn(
        "relative mb-4 shrink-0 overflow-hidden rounded-2xl border border-indigo-100/90 bg-gradient-to-br from-violet-50 via-sky-50 to-indigo-100 shadow-sm",
        className,
      )}
    >
      <div
        className="pointer-events-none absolute inset-y-0 right-0 w-[min(52%,320px)] opacity-[0.92]"
        aria-hidden
        style={GRID_DECORATION_STYLE}
      />
      <div className="relative z-10 px-5 py-2.5 md:px-7 md:py-3">
        {breadcrumb ? (
          <p className="mb-1.5 text-xs text-muted-foreground">{breadcrumb}</p>
        ) : null}
        <h1 className="text-xl font-bold tracking-tight text-gray-900 md:text-2xl">
          {title}
        </h1>
        {description != null && description !== "" ? (
          <p className="mt-1 max-w-2xl text-xs leading-relaxed text-muted-foreground md:text-sm">
            {description}
          </p>
        ) : null}
      </div>
    </div>
  );
};
