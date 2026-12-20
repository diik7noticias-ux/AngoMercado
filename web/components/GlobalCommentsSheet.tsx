"use client";

import CommentsBottomSheet from "./CommentsBottomSheet";
import { useUIModals } from "./UIModalsContext";

export default function GlobalCommentsSheet() {
  const { commentsSheet, closeCommentsSheet, openLoginModal, openApkModal } =
    useUIModals();

  return (
    <CommentsBottomSheet
      open={commentsSheet.open}
      itemId={commentsSheet.itemId}
      kind={commentsSheet.kind}
      commentsCount={commentsSheet.commentsCount}
      onClose={closeCommentsSheet}
      onOpenLogin={openLoginModal}
      onOpenApkChat={() => openApkModal("chat")}
    />
  );
}
