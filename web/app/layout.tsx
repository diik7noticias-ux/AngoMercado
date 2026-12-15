import type { Metadata } from "next";
import "./globals.css";
import Header from "@/components/Header";
import Footer from "@/components/Footer";

export const metadata: Metadata = {
  title: {
    default: "Konexão — onde tudo é mais fácil",
    template: "%s | Konexão",
  },
  description:
    "Explore produtos, negócios e oportunidades em toda Angola na vitrine pública da Konexão. Rápido, próximo e sem complicações.",
  openGraph: {
    title: "Konexão — onde tudo é mais fácil",
    description:
      "Explore anúncios, lojas locais e oportunidades em Angola no Konexão.",
    type: "website",
    locale: "pt_AO",
    siteName: "Konexão",
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="pt-AO" className="dark">
      <body className="flex min-h-screen flex-col bg-konexao-bg text-slate-100 antialiased">
        <Header />
        <main className="flex-1">{children}</main>
        <Footer />
      </body>
    </html>
  );
}
