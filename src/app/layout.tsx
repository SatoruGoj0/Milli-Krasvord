import type { Metadata, Viewport } from "next";
import "@fontsource/noto-serif/latin-400.css";
import "@fontsource/noto-serif/latin-ext-400.css";
import "@fontsource/noto-serif/latin-700.css";
import "@fontsource/noto-serif/latin-ext-700.css";
import "@fontsource/noto-sans/latin-400.css";
import "@fontsource/noto-sans/latin-ext-400.css";
import "@fontsource/noto-sans/latin-500.css";
import "@fontsource/noto-sans/latin-ext-500.css";
import "@fontsource/noto-sans/latin-600.css";
import "@fontsource/noto-sans/latin-ext-600.css";
import "@fontsource/noto-sans/latin-700.css";
import "@fontsource/noto-sans/latin-ext-700.css";
import "./globals.css";
import { AppShell } from "@/components/layout/AppShell";

export const metadata: Metadata = {
  title: "SözXana — Azərbaycan Skandinav Krossvordu",
  description:
    "Azərbaycan dilində ənənəvi qəzet üslubunda müasir skandinav krossvord oyunu.",
  manifest: "/manifest.webmanifest",
  icons: {
    icon: "/icons/favicon-48.png",
    apple: "/icons/apple-touch-icon.png",
  },
};

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  maximumScale: 5,
  viewportFit: "cover",
  themeColor: "#FAF8F3",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="az">
      <body className="font-ui antialiased">
        <AppShell>{children}</AppShell>
      </body>
    </html>
  );
}
