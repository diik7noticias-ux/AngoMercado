"use client";

import React from "react";
import { UnifiedItemKind } from "@/lib/format";
import { useUIModals } from "./UIModalsContext";

interface CommentsTriggerButtonProps {
  itemId: string;
  kind: UnifiedItemKind;
  commentsCount: number;
  className?: string;
  ariaLabel?: string;
  children: React.ReactNode;
}

export default function CommentsTriggerButton({
  itemId,
  kind,
  commentsCount,
  className = "",
  ariaLabel,
  children,
}: CommentsTriggerButtonProps) {
  const { openCommentsSheet } = useUIModals();

  return (
    <button
      type="button"
      onClick={() => openCommentsSheet({ itemId, kind, commentsCount })}
      aria-label={ariaLabel}
      className={className}
    >
      {children}
    </button>
  );
}
