import type { Metadata, Viewport } from "next";
import { Plus_Jakarta_Sans } from "next/font/google";
import "./globals.css";

const jakarta = Plus_Jakarta_Sans({
    subsets: ["latin"],
    weight: ["400", "500", "600", "700", "800"],
    variable: "--font-jakarta",
    display: "swap",
});

export const metadata: Metadata = {
    title: "EduLedger",
    description: "Multi-Tenant College ERP & Academic Operations Portal",
    icons: {
        icon: "/logo.png",
    },
};

export const viewport: Viewport = {
    width: "device-width",
    initialScale: 1,
    viewportFit: "cover",
};

export default function RootLayout({
    children,
}: {
    children: React.ReactNode;
}) {
    return (
        <html lang="en" className={jakarta.variable}>
            <body className="antialiased font-sans selection:bg-gradient-to-r from-[#0b2b26] to-teal-700 selection:text-white">
                {children}
            </body>
        </html>
    );
}
