import { PublicProduct } from "@/lib/format";
import ProductCard from "./ProductCard";

interface ProductGridProps {
  products: PublicProduct[];
  emptyMessage?: string;
}

export default function ProductGrid({
  products,
  emptyMessage = "Nenhum produto disponível nesta seleção no momento.",
}: ProductGridProps) {
  if (products.length === 0) {
    return (
      <div className="rounded-2xl border border-dashed border-white/15 bg-konexao-surface/40 px-6 py-14 text-center">
        <p className="text-base font-semibold text-slate-200">{emptyMessage}</p>
        <p className="mt-1.5 text-sm text-slate-400">
          Experimente outra categoria ou baixe o aplicativo Konexão para explorar e publicar.
        </p>
      </div>
    );
  }

  return (
    <div className="grid grid-cols-2 gap-3 sm:gap-4 md:grid-cols-3 lg:grid-cols-4 lg:gap-5">
      {products.map((product) => (
        <ProductCard key={product.id} product={product} />
      ))}
    </div>
  );
}
