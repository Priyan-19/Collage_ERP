"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { useAuthStore } from "@/stores/auth-store";
import { apiClient } from "@/lib/api-client";
import { AuthTokenResponse } from "@/types/auth";
import {
    Lock,
    Mail,
    Building2,
    ArrowLeft,
    Eye,
    EyeOff,
    AlertCircle,
    CheckCircle2,
} from "lucide-react";

interface PublicCollege {
    id: string;
    code: string;
    name: string;
    logoUrl: string | null;
    primaryColor: string | null;
}

export default function LoginPage() {
    const router = useRouter();
    const setAuth = useAuthStore((s) => s.setAuth);

    const [collegeInput, setCollegeInput] = useState("");
    const [resolvedCollege, setResolvedCollege] = useState<PublicCollege | null>(null);
    const [subdomainLocked, setSubdomainLocked] = useState(false);

    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [showPassword, setShowPassword] = useState(false);
    const [loading, setLoading] = useState(false);
    const [errorMessage, setErrorMessage] = useState<string | null>(null);

    useEffect(() => {
        const initTenantResolution = async () => {
            try {
                if (typeof window !== "undefined") {
                    const host = window.location.hostname.toLowerCase();
                    const isIp = /^\d+\.\d+\.\d+\.\d+$/.test(host);
                    const parts = host.split(".");
                    const hasSubdomain =
                        !isIp &&
                        ((host.endsWith(".localhost") && parts.length >= 2) ||
                            (!host.endsWith("localhost") && parts.length >= 3));

                    if (hasSubdomain && parts[0] !== "www") {
                        try {
                            const res = await apiClient.get<PublicCollege>(
                                `/api/v1/public/colleges/resolve?identifier=${encodeURIComponent(parts[0])}`
                            );
                            if (res.data) {
                                setResolvedCollege(res.data);
                                setCollegeInput(res.data.code);
                                setSubdomainLocked(true);
                            }
                        } catch {
                            // Subdomain did not match; allow manual College Code entry
                        }
                    }
                }
            } catch {
                // Backend unreachable
            }
        };

        initTenantResolution();
    }, []);

    const handleLogin = async (e: React.FormEvent) => {
        e.preventDefault();
        setErrorMessage(null);
        setLoading(true);
        useAuthStore.getState().logout();

        try {
            let targetCollegeId = resolvedCollege?.id || "";

            if (!targetCollegeId && collegeInput.trim()) {
                const resolveRes = await apiClient.get<PublicCollege>(
                    `/api/v1/public/colleges/resolve?identifier=${encodeURIComponent(collegeInput.trim())}`
                );
                targetCollegeId = resolveRes.data.id;
                setResolvedCollege(resolveRes.data);
            }

            if (!targetCollegeId) {
                throw new Error("Please enter a valid College Code");
            }

            useAuthStore.getState().setCollege(targetCollegeId);

            const res = await apiClient.post<AuthTokenResponse>("/api/v1/auth/login", {
                email: email.trim(),
                password,
            });

            setAuth(res.data);
            router.push("/dashboard");
        } catch (err: any) {
            setErrorMessage(err.message || "Failed to sign in. Please verify your credentials.");
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="min-h-screen w-full relative overflow-hidden bg-white text-stone-900 flex flex-col justify-between">
            {/* Decorative Teal Geometric Accents (matching reference composition in our palette) */}
            <div
                aria-hidden="true"
                className="hidden sm:block pointer-events-none absolute -top-20 right-[12%] w-64 h-64 border-[28px] border-teal-700/15 rotate-12"
            />
            <div
                aria-hidden="true"
                className="hidden sm:block pointer-events-none absolute -bottom-24 -right-12 w-72 h-72 border-[32px] border-[#0b2b26]/15 -rotate-12"
            />
            <div
                aria-hidden="true"
                className="hidden sm:block pointer-events-none absolute -bottom-16 -left-16 w-44 h-44 border-[22px] border-teal-600/20 rotate-45"
            />

            {/* Top Bar */}
            <header className="relative z-10 w-full px-6 sm:px-10 pt-6">
                <Link
                    href="/"
                    className="inline-flex items-center gap-2 text-xs font-semibold text-stone-600 hover:text-teal-700 transition-colors cursor-pointer"
                >
                    <ArrowLeft className="w-4 h-4" />
                    <span>Back To Home</span>
                </Link>
            </header>

            {/* Main 2-Column Split */}
            <main className="relative z-10 w-full max-w-6xl mx-auto px-4 sm:px-10 py-6 sm:py-10 my-auto grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-14 items-center">
                {/* Left Column: Heading + Line-Art Illustration */}
                <div className="lg:col-span-6 flex flex-col items-center text-center">
                    <img
                        src="/logo.png"
                        alt="EduLedger"
                        className="w-12 h-12 object-cover mb-3"
                    />
                    <h1 className="text-xl sm:text-2xl font-extrabold tracking-wide uppercase text-stone-900 mb-2 sm:mb-3">
                        EduLedger
                    </h1>
                    <p className="text-xs sm:text-sm text-stone-500 max-w-md leading-relaxed mb-5 sm:mb-8">
                        Sign in with your College Code and institutional credentials to access academics, attendance, timetables, and finance.
                    </p>

                    {/* Clean Line-Art Illustration */}
                    <svg
                        viewBox="0 0 420 260"
                        fill="none"
                        xmlns="http://www.w3.org/2000/svg"
                        className="w-full max-w-[230px] sm:max-w-sm h-auto"
                        aria-hidden="true"
                    >
                        {/* Monitor / Portal Frame */}
                        <rect x="95" y="34" width="210" height="132" stroke="#18181b" strokeWidth="2" fill="#f6f6f2" />
                        <line x1="95" y1="58" x2="305" y2="58" stroke="#18181b" strokeWidth="2" />
                        <circle cx="110" cy="46" r="3" fill="#0f766e" />
                        <circle cx="122" cy="46" r="3" fill="#78716c" />
                        <circle cx="134" cy="46" r="3" fill="#d6d3d1" />

                        {/* Dashboard Grid Inside Screen */}
                        <rect x="115" y="74" width="76" height="36" stroke="#0f766e" strokeWidth="2" fill="#ffffff" />
                        <rect x="205" y="74" width="80" height="36" stroke="#18181b" strokeWidth="1.5" fill="#ffffff" />
                        <rect x="115" y="120" width="170" height="32" stroke="#18181b" strokeWidth="1.5" fill="#ffffff" />
                        <line x1="128" y1="90" x2="176" y2="90" stroke="#0f766e" strokeWidth="2" />
                        <line x1="128" y1="98" x2="162" y2="98" stroke="#a8a29e" strokeWidth="2" />
                        <line x1="218" y1="90" x2="270" y2="90" stroke="#0b2b26" strokeWidth="2" />
                        <line x1="130" y1="136" x2="245" y2="136" stroke="#0f766e" strokeWidth="2" />

                        {/* Stand */}
                        <line x1="200" y1="166" x2="200" y2="196" stroke="#18181b" strokeWidth="2" />
                        <line x1="162" y1="196" x2="238" y2="196" stroke="#18181b" strokeWidth="2" />

                        {/* Left Academic Cap Badge */}
                        <polygon points="48,108 76,94 104,108 76,122" stroke="#0f766e" strokeWidth="2" fill="#f0fdfa" />
                        <line x1="60" y1="115" x2="60" y2="132" stroke="#0f766e" strokeWidth="2" />
                        <line x1="92" y1="115" x2="92" y2="132" stroke="#0f766e" strokeWidth="2" />

                        {/* Right Document & Checkmark */}
                        <rect x="326" y="88" width="54" height="68" stroke="#18181b" strokeWidth="2" fill="#ffffff" />
                        <line x1="336" y1="106" x2="370" y2="106" stroke="#0f766e" strokeWidth="2" />
                        <line x1="336" y1="118" x2="370" y2="118" stroke="#a8a29e" strokeWidth="2" />
                        <line x1="336" y1="130" x2="360" y2="130" stroke="#a8a29e" strokeWidth="2" />

                        {/* Bottom Left Chart Nodes */}
                        <circle cx="64" cy="196" r="14" stroke="#18181b" strokeWidth="2" fill="#ffffff" />
                        <path d="M58 196 L63 201 L71 191" stroke="#0f766e" strokeWidth="2" />
                        <line x1="78" y1="196" x2="118" y2="196" stroke="#a8a29e" strokeWidth="1.5" strokeDasharray="4 4" />

                        {/* Bottom Right Nodes */}
                        <rect x="314" y="180" width="44" height="32" stroke="#0f766e" strokeWidth="2" fill="#f0fdfa" />
                        <line x1="322" y1="196" x2="350" y2="196" stroke="#0f766e" strokeWidth="2" />
                    </svg>
                </div>

                {/* Right Column: Elevated Login Card */}
                <div className="lg:col-span-6 flex justify-center">
                    <div className="w-full max-w-md bg-white border border-stone-200 shadow-2xl shadow-stone-900/10 p-8 sm:p-10">
                        <h2 className="text-base font-extrabold tracking-wider uppercase text-stone-900 text-center mb-8">
                            College Login
                        </h2>

                        {errorMessage && (
                            <div className="mb-6 p-3.5 bg-rose-50 border border-rose-200 text-rose-800 text-xs flex items-start gap-2.5">
                                <AlertCircle className="w-4 h-4 text-rose-600 shrink-0 mt-0.5" />
                                <span>{errorMessage}</span>
                            </div>
                        )}

                        <form onSubmit={handleLogin} className="space-y-6">
                            {/* College Code */}
                            <div>
                                {subdomainLocked && resolvedCollege ? (
                                    <div className="p-3 bg-teal-50 border border-teal-200 flex items-center gap-2.5">
                                        <CheckCircle2 className="w-4 h-4 text-teal-700 shrink-0" />
                                        <div className="min-w-0">
                                            <p className="text-xs font-bold text-teal-950 truncate">
                                                {resolvedCollege.name}
                                            </p>
                                            <p className="text-[11px] font-mono text-teal-700">
                                                Code: {resolvedCollege.code}
                                            </p>
                                        </div>
                                    </div>
                                ) : (
                                    <div className="flex items-center border-b-2 border-stone-200 focus-within:border-teal-700 transition-colors pb-2">
                                        <div className="pr-3 mr-3 border-r border-stone-200 text-teal-700">
                                            <Building2 className="w-4 h-4" />
                                        </div>
                                        <input
                                            id="college-code"
                                            type="text"
                                            required
                                            value={collegeInput}
                                            onChange={(e) => {
                                                setCollegeInput(e.target.value);
                                                setResolvedCollege(null);
                                            }}
                                            placeholder="College Code (e.g. 2035)"
                                            aria-label="College Code"
                                            className="w-full text-xs sm:text-sm bg-transparent text-stone-900 placeholder:text-stone-400 focus:outline-none"
                                        />
                                    </div>
                                )}
                            </div>

                            {/* Work Email */}
                            <div className="flex items-center border-b-2 border-stone-200 focus-within:border-teal-700 transition-colors pb-2">
                                <div className="pr-3 mr-3 border-r border-stone-200 text-teal-700">
                                    <Mail className="w-4 h-4" />
                                </div>
                                <input
                                    id="login-email"
                                    type="email"
                                    required
                                    value={email}
                                    onChange={(e) => setEmail(e.target.value)}
                                    placeholder="Work Email"
                                    aria-label="Work Email"
                                    className="w-full text-xs sm:text-sm bg-transparent text-stone-900 placeholder:text-stone-400 focus:outline-none"
                                />
                            </div>

                            {/* Password */}
                            <div className="flex items-center border-b-2 border-stone-200 focus-within:border-teal-700 transition-colors pb-2">
                                <div className="pr-3 mr-3 border-r border-stone-200 text-stone-400">
                                    <Lock className="w-4 h-4" />
                                </div>
                                <input
                                    id="login-password"
                                    type={showPassword ? "text" : "password"}
                                    required
                                    value={password}
                                    onChange={(e) => setPassword(e.target.value)}
                                    placeholder="Password"
                                    aria-label="Password"
                                    className="w-full text-xs sm:text-sm bg-transparent text-stone-900 placeholder:text-stone-400 focus:outline-none"
                                />
                                <button
                                    type="button"
                                    onClick={() => setShowPassword((v) => !v)}
                                    aria-label={showPassword ? "Hide password" : "Show password"}
                                    className="pl-2 text-stone-400 hover:text-stone-700 cursor-pointer"
                                >
                                    {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                                </button>
                            </div>

                            <button
                                type="submit"
                                disabled={loading}
                                className="w-full mt-4 py-3 px-4 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 disabled:opacity-60 text-white text-xs font-bold tracking-widest uppercase shadow-md shadow-teal-950/15 transition-all cursor-pointer"
                            >
                                {loading ? "Signing In..." : "Login"}
                            </button>
                        </form>
                    </div>
                </div>
            </main>

            <div className="h-6" />
        </div>
    );
}
