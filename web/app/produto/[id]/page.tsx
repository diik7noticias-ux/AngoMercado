import { redirect } from "next/navigation";

export const dynamic = "force-dynamic";

interface LegacyProductRedirectProps {
  params: {
    id: string;
  };
}

export default function LegacyProductRedirectPage({
  params,
}: LegacyProductRedirectProps) {
  redirect(`/item/${encodeURIComponent(decodeURIComponent(params.id))}`);
}
