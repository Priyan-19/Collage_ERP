"use client";

import { useEffect, useState, useMemo } from "react";
import { apiClient } from "@/lib/api-client";
import { useAuthStore } from "@/stores/auth-store";
import {
    IndianRupee,
    Plus,
    Trash2,
    Zap,
    X,
    AlertCircle,
    CheckCircle2,
} from "lucide-react";

interface Program {
    id: string;
    code: string;
    name: string;
}

interface Batch {
    id: string;
    programId: string;
    name: string;
}

interface Semester {
    id: string;
    batchId: string;
    semesterNumber: number;
}

interface Student {
    id: string;
    regNo: string;
    fullName: string;
}

interface FeeStructure {
    id: string;
    programId: string;
    batchId: string;
    semesterId: string;
    feeHead: "TUITION" | "HOSTEL_MESS" | "EXAM_ARREAR" | "LAB_LIBRARY" | "OTHER";
    title: string;
    amount: number;
    dueDate: string;
}

interface Scholarship {
    id: string;
    studentId: string;
    studentRegNo: string;
    studentName: string;
    semesterId: string;
    scholarshipType: "FIRST_GRADUATE" | "MERIT" | "SC_ST" | "SPORTS" | "MANAGEMENT";
    title: string;
    discountType: "FIXED" | "PERCENTAGE";
    discountValue: number;
}

interface Invoice {
    id: string;
    invoiceNumber: string;
    studentRegNo: string;
    studentName: string;
    semesterId: string;
    grossAmount: number;
    scholarshipDiscount: number;
    netAmount: number;
    paidAmount: number;
    status: "UNPAID" | "PARTIAL" | "PAID" | "OVERDUE";
    dueDate: string;
}

export default function AccountsFeesPage() {
    const user = useAuthStore((s) => s.user);
    const canManageFees = user?.role === "ACCOUNTS";
    const [activeTab, setActiveTab] = useState<"STRUCTURES" | "SCHOLARSHIPS" | "INVOICES">("STRUCTURES");

    const [programs, setPrograms] = useState<Program[]>([]);
    const [batches, setBatches] = useState<Batch[]>([]);
    const [semesters, setSemesters] = useState<Semester[]>([]);
    const [students, setStudents] = useState<Student[]>([]);

    const [structures, setStructures] = useState<FeeStructure[]>([]);
    const [scholarships, setScholarships] = useState<Scholarship[]>([]);
    const [invoices, setInvoices] = useState<Invoice[]>([]);

    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [successMessage, setSuccessMessage] = useState<string | null>(null);

    // Modals
    const [isStructOpen, setIsStructOpen] = useState(false);
    const [structForm, setStructForm] = useState({
        programId: "",
        batchId: "",
        semesterId: "",
        feeHead: "TUITION" as FeeStructure["feeHead"],
        title: "",
        amount: "",
        dueDate: "",
    });

    const [isScholOpen, setIsScholOpen] = useState(false);
    const [scholForm, setScholForm] = useState({
        studentId: "",
        semesterId: "",
        scholarshipType: "FIRST_GRADUATE" as Scholarship["scholarshipType"],
        title: "",
        discountType: "FIXED" as "FIXED" | "PERCENTAGE",
        discountValue: "",
    });

    const [genForm, setGenForm] = useState({
        programId: "",
        batchId: "",
        semesterId: "",
    });
    const [submitting, setSubmitting] = useState(false);

    const loadAll = async () => {
        try {
            setLoading(true);
            const [progRes, batchRes, semRes, studRes, strRes, schRes, invRes] = await Promise.all([
                apiClient.get<Program[]>("/api/v1/admin/programs"),
                apiClient.get<Batch[]>("/api/v1/admin/batches"),
                apiClient.get<Semester[]>("/api/v1/admin/semesters"),
                apiClient.get<Student[]>("/api/v1/admin/students"),
                apiClient.get<FeeStructure[]>("/api/v1/accounts/fees/structures"),
                apiClient.get<Scholarship[]>("/api/v1/accounts/fees/scholarships"),
                apiClient.get<Invoice[]>("/api/v1/accounts/fees/invoices"),
            ]);
            const progs = progRes.data || [];
            const bts = batchRes.data || [];
            const sems = semRes.data || [];
            setPrograms(progs);
            setBatches(bts);
            setSemesters(sems);
            setStudents(studRes.data || []);
            setStructures(strRes.data || []);
            setScholarships(schRes.data || []);
            setInvoices(invRes.data || []);

            if (!genForm.programId && progs[0]) {
                const firstProg = progs[0].id;
                const firstBatch = bts.find((b) => b.programId === firstProg)?.id || bts[0]?.id || "";
                const firstSem = sems.find((s) => s.batchId === firstBatch)?.id || "";
                setGenForm({ programId: firstProg, batchId: firstBatch, semesterId: firstSem });
            }
        } catch (err: any) {
            setError(err.message || "Failed to load accounts & fee data");
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        loadAll();
    }, []);

    const progMap = useMemo(() => new Map(programs.map((p) => [p.id, p])), [programs]);
    const batchMap = useMemo(() => new Map(batches.map((b) => [b.id, b])), [batches]);
    const semMap = useMemo(() => new Map(semesters.map((s) => [s.id, s])), [semesters]);

    const handleCreateStructure = async (e: React.FormEvent) => {
        e.preventDefault();
        setSubmitting(true);
        setError(null);
        try {
            await apiClient.post("/api/v1/accounts/fees/structures", {
                programId: structForm.programId,
                batchId: structForm.batchId,
                semesterId: structForm.semesterId,
                feeHead: structForm.feeHead,
                title: structForm.title.trim(),
                amount: Number(structForm.amount),
                dueDate: structForm.dueDate,
            });
            setIsStructOpen(false);
            setSuccessMessage("Fee structure item saved.");
            setTimeout(() => setSuccessMessage(null), 3500);
            await loadAll();
        } catch (err: any) {
            setError(err.message || "Failed to create fee structure");
        } finally {
            setSubmitting(false);
        }
    };

    const handleCreateScholarship = async (e: React.FormEvent) => {
        e.preventDefault();
        setSubmitting(true);
        setError(null);
        try {
            await apiClient.post("/api/v1/accounts/fees/scholarships", {
                studentId: scholForm.studentId,
                semesterId: scholForm.semesterId,
                scholarshipType: scholForm.scholarshipType,
                title: scholForm.title.trim(),
                discountType: scholForm.discountType,
                discountValue: Number(scholForm.discountValue),
            });
            setIsScholOpen(false);
            setSuccessMessage("Scholarship concession applied.");
            setTimeout(() => setSuccessMessage(null), 3500);
            await loadAll();
        } catch (err: any) {
            setError(err.message || "Failed to apply scholarship");
        } finally {
            setSubmitting(false);
        }
    };

    const handleGenerateBatch = async () => {
        if (!genForm.programId || !genForm.batchId || !genForm.semesterId) return;
        setSubmitting(true);
        setError(null);
        try {
            const res = await apiClient.post<{
                totalStudents: number;
                createdCount: number;
                updatedCount: number;
                totalNetBilled: number;
            }>("/api/v1/accounts/fees/invoices/generate", genForm);
            setSuccessMessage(
                `Processed ${res.data.totalStudents} students (${res.data.createdCount} created, ${res.data.updatedCount} updated). Total Net Billed: ?${Number(
                    res.data.totalNetBilled
                ).toLocaleString("en-IN", { minimumFractionDigits: 2 })}`
            );
            setTimeout(() => setSuccessMessage(null), 6000);
            await loadAll();
        } catch (err: any) {
            setError(err.message || "Batch invoice generation failed");
        } finally {
            setSubmitting(false);
        }
    };

    const handleDeleteStructure = async (id: string) => {
        await apiClient.delete(`/api/v1/accounts/fees/structures/${id}`);
        await loadAll();
    };

    const handleDeleteScholarship = async (id: string) => {
        await apiClient.delete(`/api/v1/accounts/fees/scholarships/${id}`);
        await loadAll();
    };

    return (
        <div className="p-4 sm:p-6 w-full space-y-6">
            <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 border-b border-stone-200 pb-5">
                <div>
                    <h1 className="text-xl font-bold tracking-tight text-stone-900">
                        College Fee & Concession Engine
                    </h1>
                    <p className="text-xs text-stone-500 mt-1">
                        Configure Tuition, Hostel/Mess & Exam fee heads, apply First-Graduate/Merit scholarships, and generate semester invoices in batch.
                    </p>
                </div>

                <div className="inline-flex border border-stone-300 bg-white rounded-xl">
                    {(["STRUCTURES", "SCHOLARSHIPS", "INVOICES"] as const).map((tab, idx) => (
                        <button
                            key={tab}
                            onClick={() => setActiveTab(tab)}
                            className={`px-3.5 py-2 text-xs font-semibold rounded-xl ${idx > 0 ? "border-l border-stone-300" : ""
                                } ${activeTab === tab
                                    ? "bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white"
                                    : "text-stone-700 hover:bg-stone-50"
                                }`}
                        >
                            {tab === "STRUCTURES"
                                ? "Fee Structures"
                                : tab === "SCHOLARSHIPS"
                                    ? "Scholarships"
                                    : "Student Invoices"}
                        </button>
                    ))}
                </div>
            </div>

            {successMessage && (
                <div className="p-3 bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-center gap-2 rounded-xl">
                    <CheckCircle2 className="w-4 h-4 text-emerald-600 shrink-0" />
                    <span>{successMessage}</span>
                </div>
            )}
            {error && (
                <div className="p-3 bg-rose-50 border border-rose-200 text-rose-800 text-xs flex items-center gap-2 rounded-xl">
                    <AlertCircle className="w-4 h-4 text-rose-600 shrink-0" />
                    <span>{error}</span>
                </div>
            )}

            {activeTab === "STRUCTURES" && (
                <div className="space-y-4">
                    {!canManageFees && (
                        <div className="p-3 rounded-xl bg-amber-50 border border-amber-200 text-amber-800 text-xs">
                            Read-Only View: Fee structures, concessions, and invoice generation are managed exclusively by the Accounts Department.
                        </div>
                    )}
                    {canManageFees && (
                        <div className="flex justify-end">
                            <button
                                onClick={() => {
                                    const firstProg = programs[0]?.id || "";
                                    const firstBatch = batches[0]?.id || "";
                                    const firstSem = semesters.find((s) => s.batchId === firstBatch)?.id || "";
                                    setStructForm({
                                        programId: firstProg,
                                        batchId: firstBatch,
                                        semesterId: firstSem,
                                        feeHead: "TUITION",
                                        title: "",
                                        amount: "",
                                        dueDate: "",
                                    });
                                    setIsStructOpen(true);
                                }}
                                className="inline-flex items-center gap-2 px-4 py-2 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold rounded-xl"
                            >
                                <Plus className="w-4 h-4" />
                                <span>Add Fee Head</span>
                            </button>
                        </div>
                    )}

                    <div className="border border-stone-200 bg-white rounded-xl overflow-x-auto">
                        <table className="w-full text-left border-collapse text-xs">
                            <thead>
                                <tr className="bg-stone-50 border-b border-stone-200 text-stone-600 uppercase font-mono text-[10px]">
                                    <th className="py-2.5 px-4">Program / Batch / Sem</th>
                                    <th className="py-2.5 px-4">Fee Head</th>
                                    <th className="py-2.5 px-4">Title</th>
                                    <th className="py-2.5 px-4">Amount</th>
                                    <th className="py-2.5 px-4">Due Date</th>
                                    <th className="py-2.5 px-4 text-right">Actions</th>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-stone-100">
                                {structures.map((s) => (
                                    <tr key={s.id} className="hover:bg-stone-50/60">
                                        <td className="py-3 px-4">
                                            <span className="font-semibold text-stone-800">
                                                {progMap.get(s.programId)?.code || "—"}
                                            </span>{" "}
                                            • {batchMap.get(s.batchId)?.name || "—"} • Sem{" "}
                                            {semMap.get(s.semesterId)?.semesterNumber ?? "—"}
                                        </td>
                                        <td className="py-3 px-4 font-mono font-bold text-teal-800">
                                            {s.feeHead}
                                        </td>
                                        <td className="py-3 px-4 font-semibold text-stone-900">{s.title}</td>
                                        <td className="py-3 px-4 font-mono font-bold">
                                            ?{Number(s.amount).toLocaleString("en-IN", { minimumFractionDigits: 2 })}
                                        </td>
                                        <td className="py-3 px-4 font-mono">{s.dueDate}</td>
                                        <td className="py-3 px-4 text-right">
                                            {canManageFees && (
                                                <button
                                                    onClick={() => handleDeleteStructure(s.id)}
                                                    className="p-1 text-stone-400 hover:text-rose-700"
                                                >
                                                    <Trash2 className="w-3.5 h-3.5" />
                                                </button>
                                            )}
                                        </td>
                                    </tr>
                                ))}
                                {!loading && structures.length === 0 && (
                                    <tr>
                                        <td colSpan={6} className="py-12 text-center text-stone-500">
                                            No fee structures configured.
                                        </td>
                                    </tr>
                                )}
                            </tbody>
                        </table>
                    </div>
                </div>
            )}

            {activeTab === "SCHOLARSHIPS" && (
                <div className="space-y-4">
                    {canManageFees && (
                        <div className="flex justify-end">
                            <button
                                onClick={() => {
                                    setScholForm({
                                        studentId: students[0]?.id || "",
                                        semesterId: semesters[0]?.id || "",
                                        scholarshipType: "FIRST_GRADUATE",
                                        title: "",
                                        discountType: "FIXED",
                                        discountValue: "",
                                    });
                                    setIsScholOpen(true);
                                }}
                                className="inline-flex items-center gap-2 px-4 py-2 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold rounded-xl"
                            >
                                <Plus className="w-4 h-4" />
                                <span>Apply Scholarship</span>
                            </button>
                        </div>
                    )}

                    <div className="border border-stone-200 bg-white rounded-xl overflow-x-auto">
                        <table className="w-full text-left border-collapse text-xs">
                            <thead>
                                <tr className="bg-stone-50 border-b border-stone-200 text-stone-600 uppercase font-mono text-[10px]">
                                    <th className="py-2.5 px-4">Student</th>
                                    <th className="py-2.5 px-4">Type</th>
                                    <th className="py-2.5 px-4">Title</th>
                                    <th className="py-2.5 px-4">Concession</th>
                                    <th className="py-2.5 px-4 text-right">Actions</th>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-stone-100">
                                {scholarships.map((sc) => (
                                    <tr key={sc.id} className="hover:bg-stone-50/60">
                                        <td className="py-3 px-4">
                                            <div className="font-mono font-bold text-stone-900">
                                                {sc.studentRegNo}
                                            </div>
                                            <div className="text-stone-700">{sc.studentName}</div>
                                        </td>
                                        <td className="py-3 px-4 font-mono font-bold text-teal-700">
                                            {sc.scholarshipType}
                                        </td>
                                        <td className="py-3 px-4 font-semibold text-stone-800">{sc.title}</td>
                                        <td className="py-3 px-4 font-mono font-bold text-emerald-700">
                                            {sc.discountType === "PERCENTAGE"
                                                ? `${sc.discountValue}%`
                                                : `?${Number(sc.discountValue).toLocaleString("en-IN", {
                                                    minimumFractionDigits: 2,
                                                })}`}
                                        </td>
                                        <td className="py-3 px-4 text-right">
                                            {canManageFees && (
                                                <button
                                                    onClick={() => handleDeleteScholarship(sc.id)}
                                                    className="p-1 text-stone-400 hover:text-rose-700"
                                                >
                                                    <Trash2 className="w-3.5 h-3.5" />
                                                </button>
                                            )}
                                        </td>
                                    </tr>
                                ))}
                                {!loading && scholarships.length === 0 && (
                                    <tr>
                                        <td colSpan={5} className="py-12 text-center text-stone-500">
                                            No scholarships applied yet.
                                        </td>
                                    </tr>
                                )}
                            </tbody>
                        </table>
                    </div>
                </div>
            )}

            {activeTab === "INVOICES" && (
                <div className="space-y-4">
                    {/* Batch Invoice Generator Bar */}
                    <div className="grid grid-cols-1 sm:grid-cols-4 gap-3 bg-white p-3 border border-stone-200 rounded-xl items-end">
                        <div>
                            <label className="block text-[10px] font-mono uppercase text-stone-500 mb-1">
                                Program
                            </label>
                            <select
                                value={genForm.programId}
                                onChange={(e) => setGenForm({ ...genForm, programId: e.target.value })}
                                className="w-full px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl"
                            >
                                {programs.map((p) => (
                                    <option key={p.id} value={p.id}>
                                        {p.code} - {p.name}
                                    </option>
                                ))}
                            </select>
                        </div>
                        <div>
                            <label className="block text-[10px] font-mono uppercase text-stone-500 mb-1">
                                Batch
                            </label>
                            <select
                                value={genForm.batchId}
                                onChange={(e) => {
                                    const bId = e.target.value;
                                    const firstSem = semesters.find((s) => s.batchId === bId)?.id || "";
                                    setGenForm({ ...genForm, batchId: bId, semesterId: firstSem });
                                }}
                                className="w-full px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl"
                            >
                                {batches.map((b) => (
                                    <option key={b.id} value={b.id}>
                                        {b.name}
                                    </option>
                                ))}
                            </select>
                        </div>
                        <div>
                            <label className="block text-[10px] font-mono uppercase text-stone-500 mb-1">
                                Semester
                            </label>
                            <select
                                value={genForm.semesterId}
                                onChange={(e) => setGenForm({ ...genForm, semesterId: e.target.value })}
                                className="w-full px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl"
                            >
                                {semesters
                                    .filter((s) => s.batchId === genForm.batchId)
                                    .map((s) => (
                                        <option key={s.id} value={s.id}>
                                            Semester {s.semesterNumber}
                                        </option>
                                    ))}
                            </select>
                        </div>
                        {canManageFees && (
                            <button
                                type="button"
                                onClick={handleGenerateBatch}
                                disabled={submitting}
                                className="inline-flex items-center justify-center gap-2 px-4 py-2 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold rounded-xl disabled:opacity-50"
                            >
                                <Zap className="w-4 h-4" />
                                <span>{submitting ? "Generating..." : "Generate Batch Invoices"}</span>
                            </button>
                        )}
                    </div>

                    <div className="border border-stone-200 bg-white rounded-xl overflow-x-auto">
                        <table className="w-full text-left border-collapse text-xs">
                            <thead>
                                <tr className="bg-stone-50 border-b border-stone-200 text-stone-600 uppercase font-mono text-[10px]">
                                    <th className="py-2.5 px-4">Invoice #</th>
                                    <th className="py-2.5 px-4">Student</th>
                                    <th className="py-2.5 px-4">Gross</th>
                                    <th className="py-2.5 px-4">Scholarship</th>
                                    <th className="py-2.5 px-4">Net Payable</th>
                                    <th className="py-2.5 px-4">Status</th>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-stone-100">
                                {invoices.map((inv) => (
                                    <tr key={inv.id} className="hover:bg-stone-50/60">
                                        <td className="py-3 px-4 font-mono font-bold text-stone-900">
                                            {inv.invoiceNumber}
                                        </td>
                                        <td className="py-3 px-4">
                                            <div className="font-mono font-semibold">{inv.studentRegNo}</div>
                                            <div className="text-[11px] text-stone-500">{inv.studentName}</div>
                                        </td>
                                        <td className="py-3 px-4 font-mono">
                                            ?{Number(inv.grossAmount).toLocaleString("en-IN", { minimumFractionDigits: 2 })}
                                        </td>
                                        <td className="py-3 px-4 font-mono text-emerald-700">
                                            -?{Number(inv.scholarshipDiscount).toLocaleString("en-IN", { minimumFractionDigits: 2 })}
                                        </td>
                                        <td className="py-3 px-4 font-mono font-bold text-stone-900">
                                            ?{Number(inv.netAmount).toLocaleString("en-IN", { minimumFractionDigits: 2 })}
                                        </td>
                                        <td className="py-3 px-4">
                                            <span
                                                className={`px-2 py-0.5 text-[10px] font-mono font-bold border rounded-xl ${inv.status === "PAID"
                                                        ? "bg-emerald-50 text-emerald-800 border-emerald-300"
                                                        : inv.status === "PARTIAL"
                                                            ? "bg-stone-50 text-stone-800 border-stone-300"
                                                            : "bg-rose-50 text-rose-800 border-rose-300"
                                                    }`}
                                            >
                                                {inv.status}
                                            </span>
                                        </td>
                                    </tr>
                                ))}
                                {!loading && invoices.length === 0 && (
                                    <tr>
                                        <td colSpan={6} className="py-12 text-center text-stone-500">
                                            No invoices generated yet.
                                        </td>
                                    </tr>
                                )}
                            </tbody>
                        </table>
                    </div>
                </div>
            )}

            {/* Add Fee Structure Modal */}
            {isStructOpen && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 w-full max-w-md shadow-xl rounded-xl p-5 space-y-4 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <h2 className="text-sm font-bold text-stone-900">Add Fee Head</h2>
                            <button onClick={() => setIsStructOpen(false)} className="text-stone-400">
                                <X className="w-4 h-4" />
                            </button>
                        </div>
                        <form onSubmit={handleCreateStructure} className="space-y-3 text-xs">
                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Program *</label>
                                    <select
                                        required
                                        value={structForm.programId}
                                        onChange={(e) =>
                                            setStructForm({ ...structForm, programId: e.target.value })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                    >
                                        {programs.map((p) => (
                                            <option key={p.id} value={p.id}>
                                                {p.code}
                                            </option>
                                        ))}
                                    </select>
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Batch *</label>
                                    <select
                                        required
                                        value={structForm.batchId}
                                        onChange={(e) => {
                                            const bId = e.target.value;
                                            const firstSem =
                                                semesters.find((s) => s.batchId === bId)?.id || "";
                                            setStructForm({
                                                ...structForm,
                                                batchId: bId,
                                                semesterId: firstSem,
                                            });
                                        }}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                    >
                                        {batches.map((b) => (
                                            <option key={b.id} value={b.id}>
                                                {b.name}
                                            </option>
                                        ))}
                                    </select>
                                </div>
                            </div>
                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Semester *</label>
                                    <select
                                        required
                                        value={structForm.semesterId}
                                        onChange={(e) =>
                                            setStructForm({ ...structForm, semesterId: e.target.value })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                    >
                                        {semesters
                                            .filter((s) => s.batchId === structForm.batchId)
                                            .map((s) => (
                                                <option key={s.id} value={s.id}>
                                                    Sem {s.semesterNumber}
                                                </option>
                                            ))}
                                    </select>
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Fee Head *</label>
                                    <select
                                        value={structForm.feeHead}
                                        onChange={(e) =>
                                            setStructForm({
                                                ...structForm,
                                                feeHead: e.target.value as FeeStructure["feeHead"],
                                            })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                    >
                                        <option value="TUITION">TUITION</option>
                                        <option value="HOSTEL_MESS">HOSTEL_MESS</option>
                                        <option value="EXAM_ARREAR">EXAM_ARREAR</option>
                                        <option value="LAB_LIBRARY">LAB_LIBRARY</option>
                                        <option value="OTHER">OTHER</option>
                                    </select>
                                </div>
                            </div>
                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">Title *</label>
                                <input
                                    type="text"
                                    required
                                    value={structForm.title}
                                    onChange={(e) => setStructForm({ ...structForm, title: e.target.value })}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                />
                            </div>
                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Amount (?) *</label>
                                    <input
                                        type="number"
                                        step="0.01"
                                        min="0"
                                        required
                                        value={structForm.amount}
                                        onChange={(e) => setStructForm({ ...structForm, amount: e.target.value })}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                    />
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Due Date *</label>
                                    <input
                                        type="date"
                                        required
                                        value={structForm.dueDate}
                                        onChange={(e) =>
                                            setStructForm({ ...structForm, dueDate: e.target.value })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                    />
                                </div>
                            </div>
                            <div className="flex justify-end gap-2 pt-3 border-t border-stone-200">
                                <button
                                    type="button"
                                    onClick={() => setIsStructOpen(false)}
                                    className="px-3 py-1.5 border border-stone-300 text-stone-700 font-semibold rounded-xl"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    disabled={submitting}
                                    className="px-4 py-1.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white font-semibold rounded-xl disabled:opacity-50"
                                >
                                    {submitting ? "Saving..." : "Save Fee Head"}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* Add Scholarship Modal */}
            {isScholOpen && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 w-full max-w-md shadow-xl rounded-xl p-5 space-y-4 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <h2 className="text-sm font-bold text-stone-900">Apply Scholarship</h2>
                            <button onClick={() => setIsScholOpen(false)} className="text-stone-400">
                                <X className="w-4 h-4" />
                            </button>
                        </div>
                        <form onSubmit={handleCreateScholarship} className="space-y-3 text-xs">
                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">Student *</label>
                                <select
                                    required
                                    value={scholForm.studentId}
                                    onChange={(e) => setScholForm({ ...scholForm, studentId: e.target.value })}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                >
                                    {students.map((s) => (
                                        <option key={s.id} value={s.id}>
                                            {s.regNo} - {s.fullName}
                                        </option>
                                    ))}
                                </select>
                            </div>
                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Semester *</label>
                                    <select
                                        required
                                        value={scholForm.semesterId}
                                        onChange={(e) =>
                                            setScholForm({ ...scholForm, semesterId: e.target.value })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                    >
                                        {semesters.map((s) => (
                                            <option key={s.id} value={s.id}>
                                                {batchMap.get(s.batchId)?.name || "Batch"} - Sem {s.semesterNumber}
                                            </option>
                                        ))}
                                    </select>
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">
                                        Scholarship Type *
                                    </label>
                                    <select
                                        value={scholForm.scholarshipType}
                                        onChange={(e) =>
                                            setScholForm({
                                                ...scholForm,
                                                scholarshipType: e.target.value as Scholarship["scholarshipType"],
                                            })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                    >
                                        <option value="FIRST_GRADUATE">FIRST_GRADUATE</option>
                                        <option value="MERIT">MERIT</option>
                                        <option value="SC_ST">SC_ST</option>
                                        <option value="SPORTS">SPORTS</option>
                                        <option value="MANAGEMENT">MANAGEMENT</option>
                                    </select>
                                </div>
                            </div>
                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">Title *</label>
                                <input
                                    type="text"
                                    required
                                    value={scholForm.title}
                                    onChange={(e) => setScholForm({ ...scholForm, title: e.target.value })}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                />
                            </div>
                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">
                                        Discount Type *
                                    </label>
                                    <select
                                        value={scholForm.discountType}
                                        onChange={(e) =>
                                            setScholForm({
                                                ...scholForm,
                                                discountType: e.target.value as "FIXED" | "PERCENTAGE",
                                            })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                    >
                                        <option value="FIXED">FIXED (?)</option>
                                        <option value="PERCENTAGE">PERCENTAGE (%)</option>
                                    </select>
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Value *</label>
                                    <input
                                        type="number"
                                        step="0.01"
                                        min="0"
                                        required
                                        value={scholForm.discountValue}
                                        onChange={(e) =>
                                            setScholForm({ ...scholForm, discountValue: e.target.value })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                    />
                                </div>
                            </div>
                            <div className="flex justify-end gap-2 pt-3 border-t border-stone-200">
                                <button
                                    type="button"
                                    onClick={() => setIsScholOpen(false)}
                                    className="px-3 py-1.5 border border-stone-300 text-stone-700 font-semibold rounded-xl"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    disabled={submitting}
                                    className="px-4 py-1.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white font-semibold rounded-xl disabled:opacity-50"
                                >
                                    {submitting ? "Applying..." : "Apply Scholarship"}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
}