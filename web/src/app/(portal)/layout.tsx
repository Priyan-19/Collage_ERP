"use client";

import { useEffect, useState, useMemo } from "react";
import { useRouter, usePathname } from "next/navigation";
import Link from "next/link";
import { apiClient } from "@/lib/api-client";
import { getAuthorizedNavModules, NavModuleItem } from "@/lib/rbac-nav";
import { useAuthStore } from "@/stores/auth-store";
import {
    LogOut,
    User,
    Search,
    Menu,
    X,
    ChevronDown,
    GraduationCap,
    Building2,
} from "lucide-react";

export default function PortalLayout({
    children,
}: {
    children: React.ReactNode;
}) {
    const router = useRouter();
    const pathname = usePathname();
    const { user, collegeName, collegeLogoUrl, logout } = useAuthStore();
    const [mounted, setMounted] = useState(false);
    const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
    const [academicsOpen, setAcademicsOpen] = useState(true);
    const [financeOpen, setFinanceOpen] = useState(true);
    const [moduleSearch, setModuleSearch] = useState("");
    const [searchFocused, setSearchFocused] = useState(false);

    useEffect(() => {
        setMounted(true);
        const state = useAuthStore.getState();
        if (!state.accessToken) {
            router.push("/login");
            return;
        }

        if (state.user?.role === "COLLEGE_ADMIN" && state.collegeId) {
            apiClient
                .get<{ name: string; logoUrl: string; primaryColor: string }>("/api/v1/admin/campus")
                .then((res) => {
                    if (res.data) {
                        useAuthStore.getState().updateBranding(
                            res.data.name,
                            res.data.logoUrl,
                            res.data.primaryColor
                        );
                    }
                })
                .catch(() => { });
        }
    }, [router]);

    useEffect(() => {
        setMobileMenuOpen(false);
        setModuleSearch("");
        setSearchFocused(false);
    }, [pathname]);

    useEffect(() => {
        if (!mobileMenuOpen) return;
        const onKeyDown = (e: KeyboardEvent) => {
            if (e.key === "Escape") setMobileMenuOpen(false);
        };
        window.addEventListener("keydown", onKeyDown);
        return () => window.removeEventListener("keydown", onKeyDown);
    }, [mobileMenuOpen]);

    const isSuperAdmin = user?.role === "SUPER_ADMIN";
    const navLinks = useMemo(() => getAuthorizedNavModules(user?.role), [user?.role]);

    const coreLinks = useMemo(() => navLinks.filter((i) => i.group === "core"), [navLinks]);
    const academicLinks = useMemo(() => navLinks.filter((i) => i.group === "academics"), [navLinks]);
    const financeLinks = useMemo(() => navLinks.filter((i) => i.group === "finance"), [navLinks]);

    const searchResults = useMemo(() => {
        const q = moduleSearch.trim().toLowerCase();
        if (!q) return [];
        return navLinks.filter(
            (item) =>
                item.label.toLowerCase().includes(q) ||
                item.description.toLowerCase().includes(q)
        );
    }, [moduleSearch, navLinks]);

    const handleLogout = () => {
        const wasSuperAdmin = user?.role === "SUPER_ADMIN";
        logout();
        router.push(wasSuperAdmin ? "/superadmin/login" : "/login");
    };

    if (!mounted) {
        return (
            <div className="min-h-screen flex items-center justify-center bg-[#f6f6f2]">
                <div className="w-8 h-8 border-4 border-teal-600/20 border-t-teal-600 rounded-full animate-spin" />
            </div>
        );
    }

    const renderNavItem = (item: NavModuleItem) => {
        const active = pathname === item.href;
        const Icon = item.icon;
        return (
            <Link
                key={item.href}
                href={item.href}
                    className={`flex items-center gap-3 px-3 py-2.5 text-xs font-medium transition-all cursor-pointer ${active
                        ? "border-l-2 border-teal-300 bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white shadow-sm shadow-teal-950/30 font-semibold"
                        : "text-teal-100/75 hover:text-white hover:bg-white/10"
                    }`}
            >
                <Icon className={`w-4 h-4 shrink-0 ${active ? "text-white" : "text-teal-300/70"}`} />
                <span className="truncate">{item.label}</span>
            </Link>
        );
    };

    const SidebarContent = (
        <div className="flex flex-col h-full bg-[#0b2b26] text-white select-none">
            {/* Brand Header */}
            <div className="px-5 py-5 flex items-center justify-between border-b border-white/10">
                <Link href={isSuperAdmin ? "/super-admin/colleges" : "/dashboard"} className="flex items-center gap-3 min-w-0">
                    {!isSuperAdmin && collegeLogoUrl ? (
                        <img
                            src={collegeLogoUrl}
                            alt={collegeName || "College Logo"}
                            className="w-9 h-9 object-contain bg-white p-0.5 shrink-0"
                        />
                    ) : (
                        <div className="w-9 h-9 bg-teal-500/20 border border-teal-400/30 flex items-center justify-center shrink-0">
                            <GraduationCap className="w-5 h-5 text-teal-300" />
                        </div>
                    )}
                    <div className="min-w-0">
                        <p className="text-sm font-bold tracking-tight text-white truncate">College ERP</p>
                        <p className="text-[11px] text-teal-200/70 truncate">
                            {isSuperAdmin ? "Platform Console" : collegeName || "College Portal"}
                        </p>
                    </div>
                </Link>
                <button
                    onClick={() => setMobileMenuOpen(false)}
                    className="lg:hidden p-1.5 rounded-lg text-teal-200 hover:text-white hover:bg-white/10 cursor-pointer"
                    aria-label="Close navigation menu"
                >
                    <X className="w-4 h-4" />
                </button>
            </div>

            {/* Scrollable Nav */}
            <nav aria-label="Primary Navigation" className="flex-1 overflow-y-auto px-3 py-4 space-y-5">
                {coreLinks.length > 0 && (
                    <div className="space-y-1">{coreLinks.map(renderNavItem)}</div>
                )}

                {academicLinks.length > 0 && (
                    <div>
                        <button
                            type="button"
                            onClick={() => setAcademicsOpen((o) => !o)}
                            className="w-full flex items-center justify-between px-3 py-1.5 text-[11px] font-semibold uppercase tracking-wider text-teal-200/60 hover:text-teal-100 cursor-pointer"
                        >
                            <span>Academics</span>
                            <ChevronDown
                                className={`w-3.5 h-3.5 transition-transform ${academicsOpen ? "rotate-0" : "-rotate-90"}`}
                            />
                        </button>
                        {academicsOpen && (
                            <div className="mt-1 space-y-1">{academicLinks.map(renderNavItem)}</div>
                        )}
                    </div>
                )}

                {financeLinks.length > 0 && (
                    <div>
                        <button
                            type="button"
                            onClick={() => setFinanceOpen((o) => !o)}
                            className="w-full flex items-center justify-between px-3 py-1.5 text-[11px] font-semibold uppercase tracking-wider text-teal-200/60 hover:text-teal-100 cursor-pointer"
                        >
                            <span>Notices &amp; Finance</span>
                            <ChevronDown
                                className={`w-3.5 h-3.5 transition-transform ${financeOpen ? "rotate-0" : "-rotate-90"}`}
                            />
                        </button>
                        {financeOpen && (
                            <div className="mt-1 space-y-1">{financeLinks.map(renderNavItem)}</div>
                        )}
                    </div>
                )}
            </nav>

            {/* Bottom Profile & Logout */}
            <div className="p-3 border-t border-white/10 space-y-2.5">
                <div className="p-3 rounded-xl bg-white/5 border border-white/10">
                    <div className="flex items-center gap-2.5">
                        <div className="w-8 h-8 rounded-lg bg-teal-500/25 border border-teal-400/30 flex items-center justify-center text-teal-100 font-bold text-xs shrink-0">
                            {user?.fullName?.charAt(0)?.toUpperCase() || <User className="w-4 h-4" />}
                        </div>
                        <div className="min-w-0 flex-1">
                            <p className="text-xs font-semibold text-white truncate">
                                {user?.fullName || "User"}
                            </p>
                            <p className="text-[10px] font-semibold text-teal-300">
                                {user?.role || "STAFF"}
                            </p>
                        </div>
                    </div>
                </div>

                <button
                    type="button"
                    onClick={handleLogout}
                    className="w-full flex items-center justify-center gap-2 px-3 py-2 rounded-xl text-xs font-semibold text-teal-100/80 hover:text-white hover:bg-rose-500/20 border border-transparent hover:border-rose-400/30 transition-all cursor-pointer"
                >
                    <LogOut className="w-3.5 h-3.5" />
                    <span>Sign Out</span>
                </button>
            </div>
        </div>
    );

    return (
        <div className="min-h-screen flex bg-[#f6f6f2] text-stone-900">
            {/* Desktop Fixed Sidebar */}
            <aside className="hidden lg:block w-64 shrink-0 sticky top-0 h-screen">
                {SidebarContent}
            </aside>

            {/* Mobile Drawer Sidebar */}
            {mobileMenuOpen && (
                <div className="fixed inset-0 z-50 lg:hidden flex">
                    <div
                        className="fixed inset-0 bg-stone-950/50 backdrop-blur-xs"
                        onClick={() => setMobileMenuOpen(false)}
                    />
                    <aside className="relative w-72 max-w-[85vw] h-full z-10 shadow-2xl">
                        {SidebarContent}
                    </aside>
                </div>
            )}

            {/* Main Workspace Column */}
            <div className="flex-1 min-w-0 flex flex-col">
                {/* Top Utility Header */}
                <header className="sticky top-0 z-30 h-14 sm:h-16 bg-white/85 backdrop-blur-md border-b border-stone-200/80 px-3 sm:px-6 lg:px-8 flex items-center justify-between gap-2.5 sm:gap-4">
                    <div className="flex items-center gap-2 sm:gap-3 flex-1 min-w-0 max-w-md relative">
                        <button
                            type="button"
                            onClick={() => setMobileMenuOpen(true)}
                            className="lg:hidden p-2.5 border border-stone-200 bg-white text-stone-700 hover:bg-stone-50 cursor-pointer shrink-0"
                            aria-label="Open navigation menu"
                        >
                            <Menu className="w-4 h-4" />
                        </button>

                        <div className="relative flex-1 min-w-0">
                            <Search className="w-4 h-4 text-stone-400 absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
                            <input
                                type="text"
                                value={moduleSearch}
                                onFocus={() => setSearchFocused(true)}
                                onBlur={() => setTimeout(() => setSearchFocused(false), 180)}
                                onChange={(e) => setModuleSearch(e.target.value)}
                                placeholder="Jump to module..."
                                aria-label="Search permitted modules"
                                className="w-full pl-10 pr-4 py-2 text-xs bg-stone-100/80 border border-stone-200 rounded-xl text-stone-900 placeholder:text-stone-400 focus:outline-none focus:bg-white focus:border-teal-600 focus:ring-2 focus:ring-teal-600/15 transition-all"
                            />
                            {searchFocused && searchResults.length > 0 && (
                                <div className="absolute left-0 right-0 mt-2 bg-white border border-stone-200 rounded-xl shadow-lg py-1.5 z-50 max-h-72 overflow-y-auto">
                                    {searchResults.map((item) => {
                                        const Icon = item.icon;
                                        return (
                                            <button
                                                key={item.href}
                                                type="button"
                                                onMouseDown={() => router.push(item.href)}
                                                className="w-full px-3.5 py-2 text-left flex items-center gap-3 hover:bg-teal-50/70 transition-colors cursor-pointer"
                                            >
                                                <Icon className="w-4 h-4 text-teal-700 shrink-0" />
                                                <div className="min-w-0">
                                                    <p className="text-xs font-semibold text-stone-900 truncate">
                                                        {item.label}
                                                    </p>
                                                    <p className="text-[11px] text-stone-500 truncate">
                                                        {item.description}
                                                    </p>
                                                </div>
                                            </button>
                                        );
                                    })}
                                </div>
                            )}
                        </div>
                    </div>

                    <div className="flex items-center gap-3 shrink-0">
                        <div className="hidden sm:inline-flex items-center gap-2 px-3 py-1.5 rounded-xl bg-stone-100 border border-stone-200 text-xs font-medium text-stone-700">
                            <Building2 className="w-3.5 h-3.5 text-teal-700" />
                            <span className="max-w-[180px] truncate">
                                {isSuperAdmin ? "All Tenants" : collegeName || "Active Institution"}
                            </span>
                        </div>
                        <div className="flex items-center gap-2 pl-2 border-l border-stone-200">
                            <div className="w-8 h-8 rounded-full bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white flex items-center justify-center text-xs font-bold">
                                {user?.fullName?.charAt(0)?.toUpperCase() || "U"}
                            </div>
                            <span className="hidden md:inline text-xs font-semibold text-stone-800 max-w-[140px] truncate">
                                {user?.fullName}
                            </span>
                        </div>
                    </div>
                </header>

                {/* Page Content */}
                <main className="flex-1 min-w-0">{children}</main>
            </div>
        </div>
    );
}
