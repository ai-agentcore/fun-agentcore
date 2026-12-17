import React from "react";

export interface OverlayProps {
  /** When true, the overlay is visible and covers the viewport */
  visible: boolean;
  /** Optional click handler (e.g. for close/cancel). Clicks on children do not trigger this. */
  onClick?: () => void;
  /** Optional content rendered on top of the overlay (e.g. loading indicator) */
  children?: React.ReactNode;
  /** Optional z-index. When not set, overlay uses document order so modal content can sit on top. */
  zIndex?: number;
}

/**
 * Shared full-screen semi-transparent backdrop for modals and loading states.
 * Used by ConfirmModal and can be reused for delete-in-progress overlays.
 */
export const Overlay: React.FC<OverlayProps> = ({
  visible,
  onClick,
  children,
  zIndex,
}) => {
  if (!visible) return null;

  return (
    <div
      className="fixed inset-0 bg-black/50"
      style={zIndex != null ? { zIndex } : undefined}
      onClick={onClick}
      onKeyDown={(e) => e.key === "Escape" && onClick?.()}
      role="presentation"
      aria-hidden
    >
      {children != null ? (
        <div onClick={(e) => e.stopPropagation()}>{children}</div>
      ) : null}
    </div>
  );
};
