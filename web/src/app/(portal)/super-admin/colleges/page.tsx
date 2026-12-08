"use client";

import { useEffect, useState } from "react";
import { apiClient } from "@/lib/api-client";
import { CollegeSummary } from "@/types/campus";
import {
    Building2,
    Plus,
    Search,
    CheckCircle,
    AlertCircle,
    Calendar,
    X,
    RefreshCw,
    Mail,
    Lock,
    User,
    Copy,
    Check,
    Trash2,
    BarChart3,
} from "lucide-react";

interface OnboardedResult {
    collegeId: string;
    code: string;
    name: string;
    primaryColor: string;
    adminUserId: string;
}

export default function SuperAdminCollegesPage() {
    const [colleges, setColleges] = useState<CollegeSummary[]>([]);
    const [loading, setLoading] = useState(true);
    const [searchQuery, setSearchQuery] = useState("");
    const [errorMsg, setErrorMsg] = useState<string | null>(null);
    const [successMsg, setSuccessMsg] = useState<string | null>(null);

    // Modal State
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [code, setCode] = useState("");
    const [name, setName] = useState("");
    const [primaryColor, setPrimaryColor] = useState("#2563eb");
    const [adminName, setAdminName] = useState("");
    const [adminEmail, setAdminEmail] = useState("");
    const [adminPassword, setAdminPassword] = useState("");
    const [collegeType, setCollegeType] = useState<"CUSTOM" | "ENGINEERING" | "ARTS_AND_SCIENCE">("ENGINEERING");
    const [submitting, setSubmitting] = useState(false);
    const [createdResult, setCreatedResult] = useState<OnboardedResult | null>(null);

    const [copiedId, setCopiedId] = useState<string | null>(null);
    const [collegeToDelete, setCollegeToDelete] = useState<CollegeSummary | null>(null);
    const [deletingId, setDeletingId] = useState<string | null>(null);
    const [selectedCollege, setSelectedCollege] = useState<CollegeSummary | null>(null);
    const [collegeStats, setCollegeStats] = useState<{
        collegeAdmins: number;
        hods: number;
        faculty: number;
        coe: number;
        accounts: number;
        parents: number;
        totalStudents: number;
        activeStudents: number;
        restrictedStudents: number;
        programsCount: number;
        departmentsCount: number;
        batchesCount: number;
        coursesCount: number;
        totalBilledAmount: number;
        totalCollectedAmount: number;
    } | null>(null);
    const [statsLoading, setStatsLoading] = useState(false);

    const openCollegeStats = async (col: CollegeSummary) => {
        setSelectedCollege(col);
        setCollegeStats(null);
        setStatsLoading(true);
        try {
            const res = await apiClient.get<any>(`/api/v1/super-admin/colleges/${col.id}/stats`);
            setCollegeStats(res.data);
        } catch (err: any) {
            setErrorMsg(err.message || "Failed to load tenant stats");
        } finally {
            setStatsLoading(false);
        }
    };

    const fetchColleges = async () => {
        setLoading(true);
        setErrorMsg(null);
        try {
            const res = await apiClient.get<CollegeSummary[]>("/api/v1/super-admin/colleges");
            setColleges(res.data);
        } catch (err: any) {
            setErrorMsg(err.message || "Failed to load colleges");
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        fetchColleges();
    }, []);

    const openModal = () => {
        setCode("");
        setName("");
        setPrimaryColor("#2563eb");
        setAdminName("");
        setAdminEmail("");
        setAdminPassword("");
        setCollegeType("ENGINEERING");
        setCreatedResult(null);
        setIsModalOpen(true);
    };

    const handleOnboard = async (e: React.FormEvent) => {
        e.preventDefault();
        setSubmitting(true);
        setErrorMsg(null);
        setSuccessMsg(null);

        const payload = {
            code: code.trim().toUpperCase(),
            name: name.trim(),
            primaryColor: primaryColor.trim(),
            adminFullName: adminName.trim(),
            adminName: adminName.trim(),
            adminEmail: adminEmail.trim(),
            adminPassword: adminPassword,
            collegeType: collegeType,
        };

        try {
            const res = await apiClient.post<OnboardedResult>(
                "/api/v1/super-admin/colleges",
                payload
            );
            setCreatedResult(res.data);
            setSuccessMsg(`College '${res.data.name}' onboarded successfully!`);
            fetchColleges();
        } catch (err: any) {
            setErrorMsg(err.message || "Failed to onboard college");
        } finally {
            setSubmitting(false);
        }
    };

    const executeDelete = async () => {
        if (!collegeToDelete) return;
        setDeletingId(collegeToDelete.id);
        setErrorMsg(null);
        setSuccessMsg(null);

        try {
            await apiClient.delete(`/api/v1/super-admin/colleges/${collegeToDelete.id}`);
            setSuccessMsg(`College '${collegeToDelete.name}' has been permanently deleted.`);
            setCollegeToDelete(null);
            fetchColleges();
        } catch (err: any) {
            setErrorMsg(err.message || "Failed to delete college");
        } finally {
            setDeletingId(null);
        }
    };

    const copyToClipboard = (text: string) => {
        navigator.clipboard.writeText(text);
        setCopiedId(text);
        setTimeout(() => setCopiedId(null), 2000);
    };

    const filteredColleges = colleges.filter(
        (c) =>
            c.code.toLowerCase().includes(searchQuery.toLowerCase()) ||
            c.name.toLowerCase().includes(searchQuery.toLowerCase())
    );

    return (
        <div className="p-4 sm:p-6 lg:p-8 w-full text-stone-900">
            {/* Header */}
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-8">
                <div>

                    <h1 className="text-2xl font-bold tracking-tight text-stone-900">
                        Tenant College Management
                    </h1>
                    <p className="text-sm text-stone-500">
                        Onboard new academic institutions and manage tenant environments.
                    </p>
                </div>
                <button
                    onClick={openModal}
                    className="inline-flex items-center gap-2 px-4 py-2.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold shadow-sm transition-all self-start sm:self-auto cursor-pointer"
                >
                    <Plus className="w-4 h-4" />
                    <span>Onboard New College</span>
                </button>
            </div>

            {successMsg && (
                <div className="mb-6 p-4 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-semibold flex items-center justify-between">
                    <div className="flex items-center gap-2.5">
                        <CheckCircle className="w-4 h-4 text-emerald-600 shrink-0" />
                        <span>{successMsg}</span>
                    </div>
                    <button onClick={() => setSuccessMsg(null)}>
                        <X className="w-4 h-4 text-emerald-600" />
                    </button>
                </div>
            )}

            {errorMsg && (
                <div className="mb-6 p-4 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-xs font-semibold flex items-center justify-between">
                    <div className="flex items-center gap-2.5">
                        <AlertCircle className="w-4 h-4 text-rose-600 shrink-0" />
                        <span>{errorMsg}</span>
                    </div>
                    <button onClick={() => setErrorMsg(null)}>
                        <X className="w-4 h-4 text-rose-600" />
                    </button>
                </div>
            )}

            {/* Search */}
            <div className="mb-6 max-w-md">
                <div className="relative">
                    <Search className="w-4 h-4 text-stone-400 absolute inset-y-0 left-3 my-auto pointer-events-none" />
                    <input
                        type="text"
                        value={searchQuery}
                        onChange={(e) => setSearchQuery(e.target.value)}
                        placeholder="Search by college name or code..."
                        className="w-full pl-9 pr-4 py-2 text-xs rounded-xl border border-stone-300 bg-white focus:outline-none focus:ring-2 focus:ring-teal-600"
                    />
                </div>
            </div>

            {/* College Directory Grid */}
            {loading ? (
                <div className="p-12 flex items-center justify-center text-stone-500 text-xs gap-3">
                    <RefreshCw className="w-4 h-4 animate-spin text-teal-600" />
                    <span>Loading tenant directory...</span>
                </div>
            ) : filteredColleges.length === 0 ? (
                <div className="bg-white rounded-xl border border-dashed border-stone-300 p-12 text-center max-w-lg mx-auto">
                    <Building2 className="w-10 h-10 text-stone-300 mx-auto mb-3" />
                    <h3 className="font-semibold text-stone-700 text-sm mb-1">No Colleges Found</h3>
                    <p className="text-xs text-stone-400 mb-5">Click below to onboard your first college.</p>
                    <button
                        onClick={openModal}
                        className="inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold shadow-sm"
                    >
                        <Plus className="w-4 h-4" />
                        <span>Onboard College</span>
                    </button>
                </div>
            ) : (
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
                    {filteredColleges.map((col) => (
                        <div
                            key={col.id}
                            className="bg-white rounded-xl border border-stone-200 p-5 shadow-sm hover:shadow-md transition-all flex flex-col justify-between"
                        >
                            <div>
                                <div className="flex items-center justify-between mb-3">
                                    <span className="px-2.5 py-1 rounded-xl bg-stone-100 text-stone-800 font-mono font-bold text-xs tracking-wider border border-stone-200">
                                        {col.code}
                                    </span>
                                    <span
                                        className={`px-2 py-0.5 rounded-xl text-[10px] font-bold ${col.status === "ACTIVE"
                                            ? "bg-emerald-100 text-emerald-800"
                                            : "bg-rose-100 text-rose-800"
                                            }`}
                                    >
                                        {col.status}
                                    </span>
                                </div>

                                <div className="flex items-center gap-3 mb-2">
                                    {col.logoUrl ? (
                                        <img
                                            src={col.logoUrl}
                                            alt={col.name}
                                            className="w-10 h-10 object-contain bg-white border border-stone-200 p-0.5 shrink-0"
                                        />
                                    ) : (
                                        <div
                                            style={{ backgroundColor: col.primaryColor || "#0f766e" }}
                                            className={`w-10 h-10 flex items-center justify-center shrink-0 font-bold ${(col.primaryColor || "").toLowerCase() === "#ffffff" ||
                                                    (col.primaryColor || "").toLowerCase() === "#fff"
                                                    ? "text-stone-800 border border-stone-200"
                                                    : "text-white"
                                                }`}
                                        >
                                            <Building2 className="w-5 h-5" />
                                        </div>
                                    )}
                                    <h3 className="font-bold text-stone-900 text-base leading-snug">{col.name}</h3>
                                </div>
                            </div>

                            <div className="mt-5 pt-4 border-t border-stone-100 text-[11px] text-stone-500 space-y-1.5">
                                <div className="flex items-center justify-between">
                                    <span>Tenant ID:</span>
                                    <button
                                        onClick={() => copyToClipboard(col.id)}
                                        className="font-mono text-teal-700 hover:text-teal-900 flex items-center gap-1 group"
                                        title="Click to copy full ID"
                                    >
                                        <span>{col.id.slice(0, 13)}...</span>
                                        {copiedId === col.id ? (
                                            <Check className="w-3 h-3 text-emerald-600" />
                                        ) : (
                                            <Copy className="w-3 h-3 opacity-60 group-hover:opacity-100" />
                                        )}
                                    </button>
                                </div>

                            </div>

                            <div className="mt-3 pt-3 border-t border-stone-100 flex items-center justify-between">
                                <button
                                    onClick={() => openCollegeStats(col)}
                                    className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-xl text-teal-700 hover:text-teal-900 hover:bg-teal-50 text-[11px] font-semibold transition-colors"
                                >
                                    <BarChart3 className="w-3.5 h-3.5" />
                                    <span>View Stats</span>
                                </button>
                                <button
                                    onClick={() => setCollegeToDelete(col)}
                                    className="inline-flex items-center gap-1 px-2.5 py-1 rounded-xl text-rose-600 hover:text-rose-700 hover:bg-rose-50 text-[11px] font-semibold transition-colors"
                                    title="Delete College"
                                >
                                    <Trash2 className="w-3.5 h-3.5" />
                                    <span>Delete</span>
                                </button>
                            </div>
                        </div>
                    ))}
                </div>
            )}
            {/* Tenant Stats Modal */}
            {selectedCollege && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-sm flex items-center justify-center p-4">
                    <div className="bg-white rounded-xl border border-stone-300 shadow-2xl w-full max-w-2xl p-6 space-y-5 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <div>
                                <span className="text-[10px] font-mono font-bold uppercase text-teal-700">
                                    {selectedCollege.code} â€¢ Aggregate Metrics (No PII)
                                </span>
                                <h3 className="font-bold text-stone-900 text-base">{selectedCollege.name}</h3>
                            </div>
                            <button
                                onClick={() => setSelectedCollege(null)}
                                className="text-stone-400 hover:text-stone-700"
                            >
                                <X className="w-4 h-4" />
                            </button>
                        </div>

                        {statsLoading || !collegeStats ? (
                            <div className="py-12 text-center text-xs text-stone-500">
                                Loading tenant counts...
                            </div>
                        ) : (
                            <div className="space-y-5 text-xs">
                                <div>
                                    <h4 className="font-mono text-[10px] uppercase text-stone-500 mb-2">
                                        Users & Students by Role
                                    </h4>
                                    <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
                                        {[
                                            { label: "College Admins", val: collegeStats.collegeAdmins },
                                            { label: "HODs", val: collegeStats.hods },
                                            { label: "Faculty", val: collegeStats.faculty },
                                            { label: "COE", val: collegeStats.coe },
                                            { label: "Accounts", val: collegeStats.accounts },
                                            { label: "Parents", val: collegeStats.parents },
                                            { label: "Students (Total)", val: collegeStats.totalStudents },
                                            {
                                                label: "Active / Restricted",
                                                val: `${collegeStats.activeStudents} / ${collegeStats.restrictedStudents}`,
                                            },
                                        ].map((item) => (
                                            <div
                                                key={item.label}
                                                className="p-3 bg-stone-50 border border-stone-200 rounded-xl"
                                            >
                                                <div className="text-[10px] text-stone-500 uppercase">
                                                    {item.label}
                                                </div>
                                                <div className="text-lg font-bold font-mono text-stone-900 mt-0.5">
                                                    {item.val}
                                                </div>
                                            </div>
                                        ))}
                                    </div>
                                </div>

                                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2 border-t border-stone-100">
                                    <div>
                                        <h4 className="font-mono text-[10px] uppercase text-stone-500 mb-2">
                                            Academic Setup Footprint
                                        </h4>
                                        <div className="grid grid-cols-2 gap-2">
                                            <div className="p-2.5 border border-stone-200 bg-white">
                                                <span className="text-[10px] text-stone-500">Programs</span>
                                                <div className="font-mono font-bold text-sm">
                                                    {collegeStats.programsCount}
                                                </div>
                                            </div>
                                            <div className="p-2.5 border border-stone-200 bg-white">
                                                <span className="text-[10px] text-stone-500">Departments</span>
                                                <div className="font-mono font-bold text-sm">
                                                    {collegeStats.departmentsCount}
                                                </div>
                                            </div>
                                            <div className="p-2.5 border border-stone-200 bg-white">
                                                <span className="text-[10px] text-stone-500">Batches</span>
                                                <div className="font-mono font-bold text-sm">
                                                    {collegeStats.batchesCount}
                                                </div>
                                            </div>
                                            <div className="p-2.5 border border-stone-200 bg-white">
                                                <span className="text-[10px] text-stone-500">Courses</span>
                                                <div className="font-mono font-bold text-sm">
                                                    {collegeStats.coursesCount}
                                                </div>
                                            </div>
                                        </div>
                                    </div>

                                    <div>
                                        <h4 className="font-mono text-[10px] uppercase text-stone-500 mb-2">
                                            Aggregate Fee Health
                                        </h4>
                                        <div className="space-y-2">
                                            <div className="p-2.5 border border-stone-200 bg-white flex justify-between items-center">
                                                <span className="text-[11px] text-stone-600">Total Billed</span>
                                                <span className="font-mono font-bold text-stone-900">
                                                    â‚¹{Number(collegeStats.totalBilledAmount).toLocaleString("en-IN", { minimumFractionDigits: 2 })}
                                                </span>
                                            </div>
                                            <div className="p-2.5 border border-emerald-200 bg-emerald-50/50 flex justify-between items-center">
                                                <span className="text-[11px] text-emerald-800">Total Collected</span>
                                                <span className="font-mono font-bold text-emerald-800">
                                                    â‚¹{Number(collegeStats.totalCollectedAmount).toLocaleString("en-IN", { minimumFractionDigits: 2 })}
                                                </span>
                                            </div>
                                        </div>
                                    </div>
                                </div>
                            </div>
                        )}
                    </div>
                </div>
            )}
            {/* Delete Confirmation Modal */}
            {collegeToDelete && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-sm flex items-center justify-center p-4">
                    <div className="bg-white rounded-xl border border-stone-200 shadow-2xl w-full max-w-md p-6 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center gap-3 mb-4">
                            <div className="w-10 h-10 rounded-xl bg-rose-100 text-rose-600 flex items-center justify-center shrink-0">
                                <Trash2 className="w-5 h-5" />
                            </div>
                            <div>
                                <h3 className="font-bold text-stone-900 text-base">Delete College Tenant</h3>
                                <p className="text-xs text-stone-500">This action cannot be undone</p>
                            </div>
                        </div>
                        <p className="text-xs text-stone-600 mb-6 leading-relaxed">
                            Are you sure you want to permanently delete <strong className="text-stone-900">{collegeToDelete.name}</strong> ({collegeToDelete.code})?
                            This will purge all associated departments, academic programs, and faculty records for this college.
                        </p>
                        <div className="flex items-center justify-end gap-3">
                            <button
                                type="button"
                                disabled={deletingId !== null}
                                onClick={() => setCollegeToDelete(null)}
                                className="px-4 py-2 text-xs font-semibold rounded-xl text-stone-600 hover:bg-stone-100 transition-colors"
                            >
                                Cancel
                            </button>
                            <button
                                type="button"
                                disabled={deletingId !== null}
                                onClick={executeDelete}
                                className="inline-flex items-center gap-2 px-4 py-2 text-xs font-semibold rounded-xl bg-rose-600 hover:bg-rose-700 text-white shadow-sm transition-colors"
                            >
                                {deletingId ? (
                                    <RefreshCw className="w-3.5 h-3.5 animate-spin" />
                                ) : (
                                    <Trash2 className="w-3.5 h-3.5" />
                                )}
                                <span>{deletingId ? "Deleting..." : "Confirm Delete"}</span>
                            </button>
                        </div>
                    </div>
                </div>
            )}

            {/* Onboard College Modal */}
            {isModalOpen && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-sm flex items-center justify-center p-4">
                    <div className="bg-white rounded-xl border border-stone-200 shadow-2xl w-full max-w-lg p-6 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between pb-4 mb-4 border-b border-stone-100">
                            <h3 className="font-bold text-base text-stone-900">Onboard New Tenant College</h3>
                            <button
                                onClick={() => setIsModalOpen(false)}
                                className="text-stone-400 hover:text-stone-600 p-1 rounded-xl"
                            >
                                <X className="w-5 h-5" />
                            </button>
                        </div>

                        {createdResult ? (
                            <div className="space-y-4">
                                <div className="p-4 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs">
                                    <p className="font-bold mb-1">Tenant Successfully Created!</p>
                                    <p>The college environment and initial College Administrator account are live.</p>
                                </div>

                                <div className="bg-stone-50 p-4 rounded-xl border border-stone-200 space-y-2 text-xs font-mono">
                                    <div>
                                        <span className="text-stone-500">College ID: </span>
                                        <span className="font-bold text-teal-700">{createdResult.collegeId}</span>
                                    </div>
                                    <div>
                                        <span className="text-stone-500">College Code: </span>
                                        <span className="font-bold">{createdResult.code}</span>
                                    </div>
                                    <div>
                                        <span className="text-stone-500">Admin User ID: </span>
                                        <span>{createdResult.adminUserId}</span>
                                    </div>
                                </div>

                                <button
                                    onClick={() => setIsModalOpen(false)}
                                    className="w-full py-2.5 rounded-xl bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white font-semibold text-xs"
                                >
                                    Close & View Directory
                                </button>
                            </div>
                        ) : (
                            <form onSubmit={handleOnboard} className="space-y-4">
                                <div className="grid grid-cols-2 gap-4">
                                    <div>
                                        <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                            College Code
                                        </label>
                                        <input
                                            type="text"
                                            required
                                            value={code}
                                            onChange={(e) => setCode(e.target.value)}
                                            placeholder="Enter college code"
                                            className="w-full px-3.5 py-2 text-xs rounded-xl border border-stone-300 font-mono uppercase focus:outline-none focus:ring-2 focus:ring-teal-600"
                                        />
                                    </div>
                                    <div>
                                        <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                            Brand Accent Color
                                        </label>
                                        <div className="flex items-center gap-2">
                                            <input
                                                type="color"
                                                value={primaryColor}
                                                onChange={(e) => setPrimaryColor(e.target.value)}
                                                className="w-9 h-9 rounded-xl cursor-pointer border border-stone-300 p-0.5 bg-white shrink-0"
                                            />
                                            <input
                                                type="text"
                                                value={primaryColor}
                                                onChange={(e) => setPrimaryColor(e.target.value)}
                                                className="w-full px-3 py-2 text-xs font-mono rounded-xl border border-stone-300 uppercase"
                                            />
                                        </div>
                                    </div>
                                </div>

                                <div>
                                    <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                        College Name
                                    </label>
                                    <input
                                        type="text"
                                        required
                                        value={name}
                                        onChange={(e) => setName(e.target.value)}
                                        placeholder="Enter official college name"
                                        className="w-full px-3.5 py-2 text-xs rounded-xl border border-stone-300 font-medium focus:outline-none focus:ring-2 focus:ring-teal-600"
                                    />
                                </div>

                                <div>
                                    <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                        College Type (Default Programs &amp; Departments)
                                    </label>
                                    <select
                                        value={collegeType}
                                        onChange={(e) => setCollegeType(e.target.value as "CUSTOM" | "ENGINEERING" | "ARTS_AND_SCIENCE")}
                                        className="w-full px-3.5 py-2 text-xs border border-stone-300 bg-white font-medium focus:outline-none focus:ring-2 focus:ring-teal-600"
                                    >
                                        <option value="ENGINEERING">Engineering College (B.E: CSE, ECE, EEE, MECH &bull; B.TECH: IT, AIDS)</option>
                                        <option value="ARTS_AND_SCIENCE">Arts &amp; Science College (B.SC: CS, IT, MATHS, PHYSICS &bull; M.SC: CS, DATA_SCI)</option>
                                        <option value="CUSTOM">Custom (Empty — configure manually)</option>
                                    </select>
                                </div>

                                <div className="pt-2 border-t border-stone-100">
                                    <p className="text-[11px] font-bold text-teal-700 uppercase tracking-wider mb-3">
                                        Initial College Administrator Account
                                    </p>
                                    <div className="space-y-3">
                                        <div>
                                            <label className="block text-xs font-medium text-stone-700 mb-1">
                                                Admin Full Name
                                            </label>
                                            <input
                                                type="text"
                                                required
                                                value={adminName}
                                                onChange={(e) => setAdminName(e.target.value)}
                                                placeholder="Enter administrator full name"
                                                className="w-full px-3.5 py-2 text-xs rounded-xl border border-stone-300 focus:outline-none focus:ring-2 focus:ring-teal-600"
                                            />
                                        </div>
                                        <div>
                                            <label className="block text-xs font-medium text-stone-700 mb-1">
                                                Admin Work Email
                                            </label>
                                            <input
                                                type="email"
                                                required
                                                value={adminEmail}
                                                onChange={(e) => setAdminEmail(e.target.value)}
                                                placeholder="Enter administrator email"
                                                className="w-full px-3.5 py-2 text-xs rounded-xl border border-stone-300 focus:outline-none focus:ring-2 focus:ring-teal-600"
                                            />
                                        </div>
                                        <div>
                                            <label className="block text-xs font-medium text-stone-700 mb-1">
                                                Initial Password
                                            </label>
                                            <input
                                                type="password"
                                                required
                                                value={adminPassword}
                                                onChange={(e) => setAdminPassword(e.target.value)}
                                                placeholder="Enter initial password (min 8 characters)"
                                                className="w-full px-3.5 py-2 text-xs rounded-xl border border-stone-300 focus:outline-none focus:ring-2 focus:ring-teal-600"
                                            />
                                        </div>
                                    </div>
                                </div>

                                <div className="pt-4 border-t border-stone-100 flex justify-end gap-2.5">
                                    <button
                                        type="button"
                                        onClick={() => setIsModalOpen(false)}
                                        className="px-4 py-2 rounded-xl text-stone-600 hover:bg-stone-100 text-xs font-medium"
                                    >
                                        Cancel
                                    </button>
                                    <button
                                        type="submit"
                                        disabled={submitting}
                                        className="px-5 py-2 rounded-xl bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold shadow-md shadow-teal-600/20 disabled:opacity-60"
                                    >
                                        {submitting ? "Onboarding..." : "Provision College"}
                                    </button>
                                </div>
                            </form>
                        )}
                    </div>
                </div>
            )}
        </div>
    );
}
