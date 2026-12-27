import type { Metadata } from "next";
import { Inter } from "next/font/google";
import "./globals.css";
import { Footer, Header } from "@/components/header";
import { SITE_NAME } from "@/lib/constants";

const inter = Inter({ subsets: ["latin", "cyrillic"], variable: "--font-inter", display: "swap" });

export const metadata: Metadata = {
  title: { default: SITE_NAME, template: `%s · ${SITE_NAME}` },
  description: "Монголын ажил олгогчдын тухай ажилтнуудын нэрээ нууцалсан үнэлгээ, цалин, ярилцлагын туршлага.",
};

export const dynamic = "force-dynamic";

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="mn" className={inter.variable}>
      <body className="flex min-h-screen flex-col">
        <Header />
        <main className="container-page flex-1 py-8">{children}</main>
        <Footer />
      </body>
    </html>
  );
}
