"use client";

import { useEffect, useState } from "react";
import { apiClient } from "@/lib/api-client";
import { useAuthStore } from "@/stores/auth-store";
import { CollegeSummary } from "@/types/campus";
import {
    School,
    Save,
    Palette,
    Image as ImageIcon,
    CheckCircle,
    AlertCircle,
    Building,
    RefreshCw,
} from "lucide-react";

export default function CampusBrandingPage() {
    const updateBranding = useAuthStore((s) => s.updateBranding);

    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);
    const [successMsg, setSuccessMsg] = useState<string | null>(null);
    const [errorMsg, setErrorMsg] = useState<string | null>(null);

    const [code, setCode] = useState("");
    const [name, setName] = useState("");
    const [logoUrl, setLogoUrl] = useState("");
    const [primaryColor, setPrimaryColor] = useState("#0f766e");

    const colorPresets = [
        { label: "Botanical Teal", hex: "#0f766e" },
        { label: "Pine Forest", hex: "#115e59" },
        { label: "Emerald", hex: "#059669" },
        { label: "Deep Cyan", hex: "#0e7490" },
        { label: "Crimson Rose", hex: "#be123c" },
        { label: "Charcoal", hex: "#292524" },
    ];

    const fetchCampus = async () => {
        setLoading(true);
        setErrorMsg(null);
        try {
            const res = await apiClient.get<CollegeSummary>("/api/v1/admin/campus");
            setCode(res.data.code);
            setName(res.data.name);
            setLogoUrl(res.data.logoUrl || "");
            setPrimaryColor(res.data.primaryColor || "#0f766e");
            updateBranding(res.data.name, res.data.logoUrl, res.data.primaryColor);
        } catch (err: any) {
            setErrorMsg(err.message || "Failed to load campus details");
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        fetchCampus();
    }, []);

    const handleSave = async (e: React.FormEvent) => {
        e.preventDefault();
        setSaving(true);
        setSuccessMsg(null);
        setErrorMsg(null);

        try {
            const res = await apiClient.put<CollegeSummary>("/api/v1/admin/campus", {
                name: name.trim(),
                logoUrl: logoUrl.trim() || null,
                primaryColor: primaryColor.trim(),
            });

            updateBranding(res.data.name, res.data.logoUrl, res.data.primaryColor);
            setSuccessMsg("Campus identity & branding updated successfully!");
        } catch (err: any) {
            setErrorMsg(err.message || "Failed to update branding");
        } finally {
            setSaving(false);
        }
    };

    if (loading) {
        return (
            <div className="p-8 flex items-center justify-center min-h-[400px]">
                <div className="flex items-center gap-3 text-stone-500 text-sm">
                    <RefreshCw className="w-5 h-5 animate-spin text-teal-600" />
                    <span>Loading campus settings...</span>
                </div>
            </div>
        );
    }

    return (
        <div className="p-4 sm:p-6 lg:p-8 w-full text-stone-900">
            {/* Page Title */}
            <div className="mb-8">
                <h1 className="text-2xl font-bold tracking-tight text-stone-900">Campus Identity & Branding</h1>
                <p className="text-sm text-stone-500">
                    Configure institutional metadata, brand accent color, and emblem for portal portals.
                </p>
            </div>

            {successMsg && (
                <div className="mb-6 p-4 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-semibold flex items-center gap-2.5">
                    <CheckCircle className="w-4 h-4 text-emerald-600 shrink-0" />
                    <span>{successMsg}</span>
                </div>
            )}

            {errorMsg && (
                <div className="mb-6 p-4 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-xs font-semibold flex items-center gap-2.5">
                    <AlertCircle className="w-4 h-4 text-rose-600 shrink-0" />
                    <span>{errorMsg}</span>
                </div>
            )}

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
                {/* Settings Form */}
                <div className="lg:col-span-2 bg-white rounded-xl border border-stone-200 p-6 sm:p-8 shadow-sm">
                    <form onSubmit={handleSave} className="space-y-6">
                        <div>
                            <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                Institution Code (Locked)
                            </label>
                            <div className="relative">
                                <input
                                    type="text"
                                    disabled
                                    value={code}
                                    className="w-full px-3.5 py-2.5 text-xs rounded-xl bg-stone-100 border border-stone-200 text-stone-500 font-mono cursor-not-allowed"
                                />
                            </div>
                            <p className="text-[11px] text-stone-400 mt-1">Tenant unique identifier assigned at onboarding.</p>
                        </div>

                        <div>
                            <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                Official College Name
                            </label>
                            <input
                                type="text"
                                required
                                value={name}
                                onChange={(e) => setName(e.target.value)}
                                placeholder="Enter college name"
                                className="w-full px-3.5 py-2.5 text-sm rounded-xl border border-stone-300 focus:outline-none focus:ring-2 focus:ring-teal-500 focus:border-transparent font-medium"
                            />
                        </div>

                        <div>
                            <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                Logo Image URL
                            </label>
                            <div className="relative">
                                <div className="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none text-stone-400">
                                    <ImageIcon className="w-4 h-4" />
                                </div>
                                <input
                                    type="url"
                                    value={logoUrl}
                                    onChange={(e) => setLogoUrl(e.target.value)}
                                    placeholder="Enter logo image URL"
                                    className="w-full pl-9 pr-3.5 py-2.5 text-xs rounded-xl border border-stone-300 focus:outline-none focus:ring-2 focus:ring-teal-500 focus:border-transparent"
                                />
                            </div>
                        </div>

                        <div>
                            <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-2">
                                Primary Brand Accent Color
                            </label>
                            <div className="flex flex-wrap items-center gap-2 mb-3">
                                {colorPresets.map((preset) => (
                                    <button
                                        key={preset.hex}
                                        type="button"
                                        onClick={() => setPrimaryColor(preset.hex)}
                                        className={`w-7 h-7 rounded-xl border-2 transition-all ${primaryColor.toLowerCase() === preset.hex.toLowerCase()
                                                ? "border-stone-900 scale-110 shadow-sm"
                                                : "border-transparent hover:scale-105"
                                            }`}
                                        style={{ backgroundColor: preset.hex }}
                                        title={preset.label}
                                    />
                                ))}
                            </div>
                            <div className="flex items-center gap-3">
                                <input
                                    type="color"
                                    value={primaryColor}
                                    onChange={(e) => setPrimaryColor(e.target.value)}
                                    className="w-10 h-10 rounded-xl cursor-pointer border border-stone-300 p-0.5 bg-white"
                                />
                                <input
                                    type="text"
                                    value={primaryColor}
                                    onChange={(e) => setPrimaryColor(e.target.value)}
                                    className="w-32 px-3 py-2 text-xs font-mono rounded-xl border border-stone-300 uppercase"
                                />
                            </div>
                        </div>

                        <div className="pt-4 border-t border-stone-100 flex justify-end">
                            <button
                                type="submit"
                                disabled={saving}
                                className="inline-flex items-center gap-2 px-6 py-2.5 rounded-xl bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white font-semibold text-xs transition-all shadow-md shadow-teal-600/15 disabled:opacity-60"
                            >
                                {saving ? (
                                    <div className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" />
                                ) : (
                                    <>
                                        <Save className="w-4 h-4" />
                                        <span>Save Changes</span>
                                    </>
                                )}
                            </button>
                        </div>
                    </form>
                </div>

                {/* Live Visual Preview Card */}
                <div className="space-y-4">
                    <div className="text-xs font-bold text-stone-700 uppercase tracking-wider">
                        Live Portal Preview
                    </div>

                    <div className="bg-white rounded-xl border border-stone-200 p-6 shadow-sm text-center">
                        <div
                            style={{ backgroundColor: primaryColor }}
                            className="w-16 h-16 rounded-xl mx-auto flex items-center justify-center text-white shadow-md mb-4 transition-colors"
                        >
                            {logoUrl ? (
                                <img
                                    src={logoUrl}
                                    alt="Logo"
                                    className="w-12 h-12 object-contain"
                                    onError={(e) => {
                                        (e.target as HTMLElement).style.display = "none";
                                    }}
                                />
                            ) : (
                                <School className="w-8 h-8" />
                            )}
                        </div>

                        <h3 className="font-bold text-base text-stone-900 mb-1">{name || "College Name"}</h3>
                        <p className="text-xs font-mono text-stone-400 mb-4">{code || "COL_CODE"}</p>

                        <div className="p-3 rounded-xl bg-stone-50 border border-stone-100 text-left">
                            <p className="text-[11px] font-semibold text-stone-600 mb-1">Theme Accent Color:</p>
                            <div className="flex items-center gap-2">
                                <span
                                    className="w-3.5 h-3.5 rounded-xl inline-block shadow-sm"
                                    style={{ backgroundColor: primaryColor }}
                                />
                                <span className="font-mono text-xs text-stone-700">{primaryColor}</span>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    );
}
