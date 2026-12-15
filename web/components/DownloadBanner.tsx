"use client";

import { useEffect, useState } from "react";
import { APP_DOWNLOAD_URL } from "@/lib/format";

type DevicePlatform = "android" | "ios" | "desktop";

interface DownloadBannerProps {
  downloadUrl?: string;
  browseTargetId?: string;
}

export default function DownloadBanner({
  downloadUrl = APP_DOWNLOAD_URL,
  browseTargetId = "vitrine",
}: DownloadBannerProps) {
  const [platform, setPlatform] = useState<DevicePlatform>("desktop");

  useEffect(() => {
    const ua = navigator.userAgent || "";
    if (/android/i.test(ua)) {
      setPlatform("android");
    } else if (/iphone|ipad|ipod/i.test(ua)) {
      setPlatform("ios");
    } else {
      setPlatform("desktop");
    }
  }, []);

  const handleBrowseInBrowser = () => {
    const target = document.getElementById(browseTargetId);
    if (target) {
      target.scrollIntoView({ behavior: "smooth", block: "start" });
    }
  };

  return (
    <div className="mt-6 flex flex-wrap items-center gap-3">
      {platform === "android" && (
        <>
          <a
            href={downloadUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex min-h-[46px] items-center justify-center rounded-xl bg-konexao-accent px-5 py-3 text-sm font-extrabold text-slate-950 shadow-lg shadow-konexao-accent/25 transition hover:brightness-110"
          >
            Baixar APK
          </a>
          <button
            type="button"
            onClick={handleBrowseInBrowser}
            className="inline-flex min-h-[46px] items-center justify-center rounded-xl border border-white/20 bg-white/5 px-5 py-3 text-sm font-semibold text-white transition hover:border-konexao-primary hover:bg-white/10"
          >
            Usar no navegador
          </button>
        </>
      )}

      {platform === "ios" && (
        <button
          type="button"
          onClick={handleBrowseInBrowser}
          className="inline-flex min-h-[46px] items-center justify-center rounded-xl border border-konexao-primary/60 bg-konexao-primary/20 px-5 py-3 text-sm font-bold text-white transition hover:bg-konexao-primary/35"
        >
          Use no navegador (app nativo em breve)
        </button>
      )}

      {platform === "desktop" && (
        <>
          <a
            href={downloadUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex min-h-[46px] items-center justify-center rounded-xl bg-konexao-accent px-5 py-3 text-sm font-extrabold text-slate-950 shadow-lg shadow-konexao-accent/25 transition hover:brightness-110"
          >
            Baixar para Android
          </a>
          <button
            type="button"
            onClick={handleBrowseInBrowser}
            className="inline-flex min-h-[46px] items-center justify-center rounded-xl border border-white/20 bg-white/5 px-5 py-3 text-sm font-semibold text-white transition hover:border-konexao-primary hover:bg-white/10"
          >
            Usar no navegador
          </button>
        </>
      )}
    </div>
  );
}
