"use client";

import { useUIModals } from "./UIModalsContext";

interface PWAInstallButtonProps {
  className?: string;
  label?: string;
}

export default function PWAInstallButton({
  className = "inline-flex min-h-[40px] items-center justify-center rounded-xl bg-konexao-accent px-3.5 py-2 text-xs font-bold text-slate-950 shadow-md shadow-konexao-accent/20 transition hover:brightness-110 sm:px-4 sm:text-sm",
  label = "Instalar App",
}: PWAInstallButtonProps) {
  const {
    isInstalled,
    isIos,
    canPromptInstall,
    promptPwaInstall,
    openIosInstallModal,
    openApkModal,
  } = useUIModals();

  if (isInstalled) {
    return null;
  }

  const handleClick = async () => {
    if (canPromptInstall) {
      await promptPwaInstall();
      return;
    }
    if (isIos) {
      openIosInstallModal();
      return;
    }
    openApkModal("publish");
  };

  return (
    <button type="button" onClick={handleClick} className={className}>
      {label}
    </button>
  );
}
