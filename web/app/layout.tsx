import type { Metadata, Viewport } from "next";
import "./globals.css";
import Footer from "@/components/Footer";
import Header from "@/components/Header";
import ServiceWorkerRegister from "@/components/ServiceWorkerRegister";
import { UIModalsProvider } from "@/components/UIModalsContext";
import { AuthProvider } from "@/contexts/AuthContext";

export const viewport: Viewport = {
  themeColor: "#6366F1",
};

export const metadata: Metadata = {
  title: {
    default: "Konexão — onde tudo é mais fácil",
    template: "%s | Konexão",
  },
  description:
    "Explore produtos, negócios e oportunidades em toda Angola na vitrine pública da Konexão. Rápido, próximo e sem complicações.",
  manifest: "/manifest.json",
  appleWebApp: {
    capable: true,
    statusBarStyle: "black-translucent",
    title: "Konexão",
  },
  icons: {
    icon: "/icons/icon-192.png",
    apple: "/icons/icon-192.png",
  },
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
      <head>
        <link rel="manifest" href="/manifest.json" />
        <meta name="theme-color" content="#6366F1" />
        <meta name="apple-mobile-web-app-capable" content="yes" />
        <link rel="apple-touch-icon" href="/icons/icon-192.png" />
      </head>
      <body className="flex min-h-screen flex-col bg-konexao-bg text-slate-100 antialiased">
        <UIModalsProvider>
          <AuthProvider>
            <ServiceWorkerRegister />
            <Header />
            <main className="flex-1">{children}</main>
            <Footer />
          </AuthProvider>
        </UIModalsProvider>
      </body>
    </html>
  );
}
