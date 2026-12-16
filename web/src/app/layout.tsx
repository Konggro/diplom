import type { Metadata } from "next";
import "./globals.css";
import { Footer, Header } from "@/components/header";
import { SITE_NAME } from "@/lib/constants";

export const metadata: Metadata = {
  title: { default: SITE_NAME, template: `%s · ${SITE_NAME}` },
  description: "Монголын ажил олгогчдын тухай ажилтнуудын нэрээ нууцалсан үнэлгээ, цалин, ярилцлагын туршлага.",
};

export const dynamic = "force-dynamic";

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="mn">
      <body className="flex min-h-screen flex-col">
        <Header />
        <main className="container-page flex-1 py-6">{children}</main>
        <Footer />
      </body>
    </html>
  );
}
