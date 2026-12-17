"use client";

import { useRouter } from "next/navigation";
import { PROVINCE_OPTIONS } from "@/lib/format";

interface ProvinceSelectProps {
  activeProvince: string;
  activeCategory: string;
  basePath?: string;
}

export default function ProvinceSelect({
  activeProvince,
  activeCategory,
  basePath = "/",
}: ProvinceSelectProps) {
  const router = useRouter();

  const handleChange = (nextProvince: string) => {
    const params = new URLSearchParams();
    if (
      activeCategory &&
      activeCategory !== "Tudo" &&
      activeCategory !== "Todas" &&
      basePath === "/"
    ) {
      params.set("categoria", activeCategory);
    }
    if (nextProvince && nextProvince !== "Todas") {
      params.set("provincia", nextProvince);
    }
    const qs = params.toString();
    router.push(qs ? `${basePath}?${qs}` : basePath);
  };

  return (
    <div className="flex items-center gap-2">
      <label
        htmlFor="province-filter"
        className="shrink-0 text-xs font-semibold text-slate-400"
      >
        Província:
      </label>
      <select
        id="province-filter"
        value={activeProvince}
        onChange={(e) => handleChange(e.target.value)}
        className="min-h-[38px] rounded-xl border border-white/15 bg-konexao-surface px-3 py-1.5 text-xs font-semibold text-white outline-none transition focus:border-konexao-primary sm:text-sm"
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
