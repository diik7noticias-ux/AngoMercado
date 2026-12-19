"use client";

import React from "react";
import type { APKRequiredContext } from "./APKRequiredModal";
import { useUIModals } from "./UIModalsContext";

interface APKActionButtonProps {
  context: APKRequiredContext;
  className?: string;
  children: React.ReactNode;
  ariaLabel?: string;
}

export default function APKActionButton({
  context,
  className = "",
  children,
  ariaLabel,
}: APKActionButtonProps) {
  const { openApkModal } = useUIModals();

  return (
    <button
      type="button"
      onClick={() => openApkModal(context)}
      aria-label={ariaLabel}
      className={className}
    >
      {children}
    </button>
  );
}
