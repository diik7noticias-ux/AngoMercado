"use client";

import { useRouter } from "next/navigation";
import { MapPin } from "lucide-react";
import { PROVINCE_OPTIONS } from "@/lib/format";

interface ProvinceSelectProps {
  activeProvince: string;
  basePath?: string;
  searchQuery?: string;
  fullWidth?: boolean;
}

export default function ProvinceSelect({
  activeProvince,
  basePath = "/",
  searchQuery,
  fullWidth = false,
}: ProvinceSelectProps) {
  const router = useRouter();

  const handleChange = (nextProvince: string) => {
    const params = new URLSearchParams();
    if (searchQuery && searchQuery.trim()) {
      params.set("q", searchQuery.trim());
    }
    if (nextProvince && nextProvince !== "Todas") {
      params.set("provincia", nextProvince);
    }
    const qs = params.toString();
    router.push(qs ? `${basePath}?${qs}` : basePath);
  };

  return (
    <div className={`flex items-center gap-2 ${fullWidth ? "w-full" : ""}`}>
      <label
        htmlFor={fullWidth ? "province-filter-sidebar" : "province-filter"}
        className="inline-flex shrink-0 items-center gap-1 text-xs font-semibold text-slate-400"
      >
        <MapPin className="h-3.5 w-3.5" aria-hidden="true" />
        <span className={fullWidth ? "sr-only" : "hidden sm:inline"}>Província</span>
      </label>
      <select
        id={fullWidth ? "province-filter-sidebar" : "province-filter"}
        value={activeProvince}
        onChange={(e) => handleChange(e.target.value)}
        className={`${
          fullWidth ? "w-full" : ""
        } min-h-[40px] rounded-xl border border-white/10 bg-black/35 px-3 py-1.5 text-xs font-semibold text-white outline-none transition focus:border-konexao-primary sm:text-sm`}
      >
        {PROVINCE_OPTIONS.map((prov) => (
          <option key={prov} value={prov} className="bg-konexao-bg text-white">
            {prov === "Todas" ? "Todas as províncias" : prov}
          </option>
        ))}
      </select>
    </div>
  );
}
