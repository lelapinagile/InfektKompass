import "./globals.css";
import { Inter } from "next/font/google";
import { CsrfProvider } from "@/app/api/CsrfContext";
import { UserProvider } from "@/app/_context/UserContext";

const inter = Inter({
  subsets: ["latin"],
  variable: "--font-inter",
  display: "swap",
});

export const metadata = {
  title: "SALK Infekt Kompass",
  description:
    "An app, where doctors can view different infections and how to handle them.",
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="en" className={inter.variable}>
      <body>
        <CsrfProvider>
          <UserProvider>
            {children}
          </UserProvider>
        </CsrfProvider>
      </body>
    </html>
  );
}