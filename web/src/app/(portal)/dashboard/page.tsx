"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { apiClient } from "@/lib/api-client";
import { useAuthStore } from "@/stores/auth-store";
import { getAuthorizedDashboardCards } from "@/lib/rbac-nav";
import {
    ArrowRight,
    Building2,
    Users,
    GraduationCap,
    BookOpen,
    Megaphone,
    Zap,
} from "lucide-react";

interface LiveMetrics {
    departmentsCount: number | null;
    studentsCount: number | null;
    staffCount: number | null;
    coursesCount: number | null;
}

interface CircularSummary {
    id: string;
    title: string;
    category: string;
    publishedAt: string;
}

export default function DashboardPage() {
    const router = useRouter();
    const { user, collegeName } = useAuthStore();
    const [metrics, setMetrics] = useState<LiveMetrics>({
        departmentsCount: null,
        studentsCount: null,
        staffCount: null,
        coursesCount: null,
    });
    const [recentCirculars, setRecentCirculars] = useState<CircularSummary[]>([]);

    useEffect(() => {
        if (user?.role === "SUPER_ADMIN") {
            router.replace("/super-admin/colleges");
            return;
        }
        if (!user?.role) return;

        // Fetch live circulars (permitted for all staff roles)
        apiClient
            .get<CircularSummary[]>("/api/v1/staff/circulars")
            .then((res) => {
                setRecentCirculars((res.data || []).slice(0, 4));
            })
            .catch(() => {});

        // Fetch role-scoped counts without triggering unauthorized requests
        if (user.role === "COLLEGE_ADMIN") {
            Promise.allSettled([
                apiClient.get<any[]>("/api/v1/admin/departments"),
                apiClient.get<any[]>("/api/v1/admin/students"),
                apiClient.get<any[]>("/api/v1/admin/staff"),
                apiClient.get<any[]>("/api/v1/admin/courses"),
            ]).then(([depts, studs, staff, courses]) => {
                setMetrics({
                    departmentsCount: depts.status === "fulfilled" ? (depts.value.data || []).length : null,
                    studentsCount: studs.status === "fulfilled" ? (studs.value.data || []).length : null,
                    staffCount: staff.status === "fulfilled" ? (staff.value.data || []).length : null,
                    coursesCount: courses.status === "fulfilled" ? (courses.value.data || []).length : null,
                });
            });
        } else if (user.role === "HOD") {
            apiClient
                .get<{ faculty?: any[]; students?: any[]; courses?: any[] }>("/api/v1/hod/workspace")
                .then((res) => {
                    setMetrics({
                        departmentsCount: 1,
                        studentsCount: res.data?.students?.length ?? 0,
                        staffCount: res.data?.faculty?.length ?? 0,
                        coursesCount: res.data?.courses?.length ?? 0,
                    });
                })
                .catch(() => {});
        }
    }, [user?.role, router]);

    const permittedModules = getAuthorizedDashboardCards(user?.role);

    const kpiCards = [
        {
            label: "Departments",
            value: metrics.departmentsCount !== null ? String(metrics.departmentsCount) : "—",
            icon: Building2,
            bg: "bg-teal-50",
            iconColor: "text-teal-700",
        },
        {
            label: "Enrolled Students",
            value: metrics.studentsCount !== null ? String(metrics.studentsCount) : "—",
            icon: GraduationCap,
            bg: "bg-emerald-50",
            iconColor: "text-emerald-700",
        },
        {
            label: "Faculty & Staff",
            value: metrics.staffCount !== null ? String(metrics.staffCount) : "—",
            icon: Users,
            bg: "bg-teal-50",
            iconColor: "text-teal-700",
        },
        {
            label: "Active Courses",
            value: metrics.coursesCount !== null ? String(metrics.coursesCount) : "—",
            icon: BookOpen,
            bg: "bg-stone-100",
            iconColor: "text-stone-700",
        },
    ];

    return (
        <div className="p-4 sm:p-6 w-full space-y-6">
            {/* Header Greeting */}
            <div>
                <h1 className="text-2xl sm:text-3xl font-extrabold tracking-tight text-stone-900">
                    Welcome back, {user?.fullName || "User"}
                </h1>
                <p className="text-xs sm:text-sm text-stone-500 mt-1">
                    {collegeName || "Institutional Workspace"} &bull; Role: {user?.role}
                </p>
            </div>

            {/* 4 KPI Summary Cards (College Admin only) */}
            {user?.role === "COLLEGE_ADMIN" && (
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                    {kpiCards.map((kpi) => {
                        const Icon = kpi.icon;
                        return (
                            <div
                                key={kpi.label}
                                className="p-5 rounded-2xl bg-white border border-stone-200/80 shadow-xs flex items-center gap-4"
                            >
                                <div
                                    className={`w-12 h-12 rounded-xl ${kpi.bg} ${kpi.iconColor} flex items-center justify-center shrink-0`}
                                >
                                    <Icon className="w-6 h-6" />
                                </div>
                                <div className="min-w-0">
                                    <p className="text-2xl font-extrabold text-stone-900 leading-none">
                                        {kpi.value}
                                    </p>
                                    <p className="text-xs font-medium text-stone-500 mt-1.5 truncate">
                                        {kpi.label}
                                    </p>
                                </div>
                            </div>
                        );
                    })}
                </div>
            )}

            {/* Middle Row: Quick Modules + Recent Notices */}
            <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                {/* Left 2 Columns: Permitted Workspace Modules */}
                <div className="lg:col-span-2 bg-white border border-stone-200/80 rounded-2xl p-5 sm:p-6 shadow-xs">
                    <div className="flex items-center justify-between mb-4">
                        <div className="flex items-center gap-2">
                            <Zap className="w-4 h-4 text-teal-700" />
                            <h2 className="text-sm font-bold text-stone-900">
                                Workspace Modules ({permittedModules.length})
                            </h2>
                        </div>
                    </div>

                    {permittedModules.length === 0 ? (
                        <p className="text-xs text-stone-500 py-8 text-center">
                            No modules assigned to your role.
                        </p>
                    ) : (
                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                            {permittedModules.map((mod) => {
                                const Icon = mod.icon;
                                return (
                                    <Link
                                        key={mod.href}
                                        href={mod.href}
                                        className="p-4 rounded-xl border border-stone-200/80 bg-stone-50/50 hover:bg-teal-50/50 hover:border-teal-300 transition-all group flex items-start gap-3.5 cursor-pointer"
                                    >
                                        <div className="w-9 h-9 rounded-lg bg-white border border-stone-200 text-teal-700 flex items-center justify-center shrink-0 group-hover:border-teal-200 group-hover:bg-gradient-to-r from-[#0b2b26] to-teal-700 group-hover:text-white transition-colors">
                                            <Icon className="w-4 h-4" />
                                        </div>
                                        <div className="min-w-0 flex-1">
                                            <div className="flex items-center justify-between gap-2">
                                                <h3 className="text-xs font-bold text-stone-900 truncate">
                                                    {mod.label}
                                                </h3>
                                                <ArrowRight className="w-3.5 h-3.5 text-stone-400 group-hover:text-teal-700 shrink-0 transition-colors" />
                                            </div>
                                            <p className="text-[11px] text-stone-500 mt-1 line-clamp-2">
                                                {mod.description}
                                            </p>
                                        </div>
                                    </Link>
                                );
                            })}
                        </div>
                    )}
                </div>

                {/* Right Column: Recent Circulars & Status */}
                <div className="space-y-6">
                    <div className="bg-white border border-stone-200/80 rounded-2xl p-5 sm:p-6 shadow-xs">
                        <div className="flex items-center justify-between mb-4">
                            <div className="flex items-center gap-2">
                                <Megaphone className="w-4 h-4 text-teal-700" />
                                <h2 className="text-sm font-bold text-stone-900">Recent Circulars</h2>
                            </div>
                            <Link
                                href="/admin/circulars"
                                className="text-xs font-semibold text-teal-700 hover:text-teal-800 cursor-pointer"
                            >
                                View All
                            </Link>
                        </div>

                        {recentCirculars.length === 0 ? (
                            <p className="text-xs text-stone-500 py-6 text-center">
                                No circulars published yet.
                            </p>
                        ) : (
                            <div className="space-y-3">
                                {recentCirculars.map((c) => (
                                    <Link
                                        key={c.id}
                                        href="/admin/circulars"
                                        className="block p-3 rounded-xl bg-stone-50 hover:bg-teal-50/50 border border-stone-200/60 transition-colors cursor-pointer"
                                    >
                                        <div className="flex items-center justify-between gap-2">
                                            <span className="text-[10px] font-bold uppercase tracking-wider px-2 py-0.5 rounded-full bg-teal-100 text-teal-800">
                                                {c.category}
                                            </span>
                                            <span className="text-[11px] text-stone-400">
                                                {new Date(c.publishedAt).toLocaleDateString()}
                                            </span>
                                        </div>
                                        <p className="text-xs font-semibold text-stone-900 mt-1.5 truncate">
                                            {c.title}
                                        </p>
                                    </Link>
                                ))}
                            </div>
                        )}
                    </div>
                </div>
            </div>
        </div>
    );
}
