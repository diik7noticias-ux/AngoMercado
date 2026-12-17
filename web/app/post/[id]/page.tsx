import { redirect } from "next/navigation";

export const dynamic = "force-dynamic";

interface LegacyPostRedirectProps {
  params: {
    id: string;
  };
}

export default function LegacyPostRedirectPage({
  params,
}: LegacyPostRedirectProps) {
  redirect(`/item/${encodeURIComponent(decodeURIComponent(params.id))}`);
}
