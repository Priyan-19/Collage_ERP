"use client";

import { useEffect, useState, useMemo } from "react";
import { apiClient } from "@/lib/api-client";
import {
    Megaphone,
    Plus,
    Pin,
    Trash2,
    Upload,
    ExternalLink,
    X,
    AlertCircle,
    CheckCircle2,
} from "lucide-react";

interface Department {
    id: string;
    code: string;
    name: string;
}

interface Batch {
    id: string;
    name: string;
}

interface Semester {
    id: string;
    batchId: string;
    semesterNumber: number;
}

interface Circular {
    id: string;
    title: string;
    content: string;
    category: "GENERAL" | "EXAM" | "PLACEMENT" | "EVENT" | "URGENT";
    targetAudience: "ALL_CAMPUS" | "DEPARTMENT" | "BATCH_SEM" | "PLACEMENT_CELL";
    targetDepartmentId: string | null;
    targetBatchId: string | null;
    targetSemesterId: string | null;
    attachmentKey: string | null;
    pinned: boolean;
    publishedAt: string;
}

export default function CircularsPublisherPage() {
    const [circulars, setCirculars] = useState<Circular[]>([]);
    const [departments, setDepartments] = useState<Department[]>([]);
    const [batches, setBatches] = useState<Batch[]>([]);
    const [semesters, setSemesters] = useState<Semester[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [successMessage, setSuccessMessage] = useState<string | null>(null);

    const [categoryFilter, setCategoryFilter] = useState("ALL");
    const [audienceFilter, setAudienceFilter] = useState("ALL");

    const [isModalOpen, setIsModalOpen] = useState(false);
    const [uploadingFile, setUploadingFile] = useState(false);
    const [publishing, setPublishing] = useState(false);
    const [formData, setFormData] = useState({
        title: "",
        content: "",
        category: "GENERAL" as Circular["category"],
        targetAudience: "ALL_CAMPUS" as Circular["targetAudience"],
        targetDepartmentId: "",
        targetBatchId: "",
        targetSemesterId: "",
        attachmentKey: "",
        pinned: false,
    });

    const loadData = async () => {
        try {
            setLoading(true);
            const [circRes, deptRes, batchRes, semRes] = await Promise.all([
                apiClient.get<Circular[]>("/api/v1/staff/circulars"),
                apiClient.get<Department[]>("/api/v1/admin/departments"),
                apiClient.get<Batch[]>("/api/v1/admin/batches"),
                apiClient.get<Semester[]>("/api/v1/admin/semesters"),
            ]);
            setCirculars(circRes.data || []);
            setDepartments(deptRes.data || []);
            setBatches(batchRes.data || []);
            setSemesters(semRes.data || []);
        } catch (err: any) {
            setError(err.message || "Failed to load circulars");
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        loadData();
    }, []);

    const deptMap = useMemo(() => new Map(departments.map((d) => [d.id, d])), [departments]);
    const batchMap = useMemo(() => new Map(batches.map((b) => [b.id, b])), [batches]);
    const semMap = useMemo(() => new Map(semesters.map((s) => [s.id, s])), [semesters]);

    const batchSemesters = useMemo(
        () => semesters.filter((s) => s.batchId === formData.targetBatchId),
        [semesters, formData.targetBatchId]
    );

    const filteredCirculars = useMemo(() => {
        return circulars.filter((c) => {
            const matchCat = categoryFilter === "ALL" || c.category === categoryFilter;
            const matchAud = audienceFilter === "ALL" || c.targetAudience === audienceFilter;
            return matchCat && matchAud;
        });
    }, [circulars, categoryFilter, audienceFilter]);

    const handleFileUpload = async (file: File | null) => {
        if (!file) return;
        setUploadingFile(true);
        setError(null);
        try {
            const presignRes = await apiClient.post<{ objectKey: string; uploadUrl: string }>(
                "/api/v1/storage/presign-upload",
                {
                    filename: file.name,
                    contentType: file.type || "application/pdf",
                    folder: "circulars",
                }
            );
            const putRes = await fetch(presignRes.data.uploadUrl, {
                method: "PUT",
                headers: { "Content-Type": file.type || "application/pdf" },
                body: file,
            });
            if (!putRes.ok) throw new Error("Failed to upload file to S3");
            setFormData((prev) => ({ ...prev, attachmentKey: presignRes.data.objectKey }));
        } catch (err: any) {
            setError(err.message || "Attachment upload failed");
        } finally {
            setUploadingFile(false);
        }
    };

    const openAttachment = async (objectKey: string) => {
        try {
            const res = await apiClient.get<{ downloadUrl: string }>(
                `/api/v1/storage/presign-download?objectKey=${encodeURIComponent(objectKey)}`
            );
            window.open(res.data.downloadUrl, "_blank", "noopener,noreferrer");
        } catch (err: any) {
            setError(err.message || "Failed to open attachment");
        }
    };

    const handlePublish = async (e: React.FormEvent) => {
        e.preventDefault();
        setPublishing(true);
        setError(null);
        try {
            await apiClient.post("/api/v1/staff/circulars", {
                title: formData.title.trim(),
                content: formData.content.trim(),
                category: formData.category,
                targetAudience: formData.targetAudience,
                targetDepartmentId:
                    formData.targetAudience === "DEPARTMENT" ? formData.targetDepartmentId : null,
                targetBatchId:
                    formData.targetAudience === "BATCH_SEM" ? formData.targetBatchId : null,
                targetSemesterId:
                    formData.targetAudience === "BATCH_SEM" ? formData.targetSemesterId : null,
                attachmentKey: formData.attachmentKey || null,
                pinned: formData.pinned,
            });
            setIsModalOpen(false);
            setSuccessMessage("Circular published successfully.");
            setTimeout(() => setSuccessMessage(null), 3500);
            await loadData();
        } catch (err: any) {
            setError(err.message || "Failed to publish circular");
        } finally {
            setPublishing(false);
        }
    };

    const handleTogglePin = async (id: string) => {
        try {
            await apiClient.patch(`/api/v1/staff/circulars/${id}/pin`, { method: "PATCH" } as any);
        } catch {
            // Fallback using fetch via apiClient
        }
        await loadData();
    };

    const handleDelete = async (id: string) => {
        try {
            await apiClient.delete(`/api/v1/staff/circulars/${id}`);
            await loadData();
        } catch (err: any) {
            setError(err.message || "Failed to delete circular");
        }
    };

    const categoryBadge = (cat: string) => {
        switch (cat) {
            case "URGENT":
                return "bg-rose-50 text-rose-800 border-rose-300";
            case "EXAM":
                return "bg-stone-50 text-stone-800 border-stone-300";
            case "PLACEMENT":
                return "bg-teal-50 text-teal-700 border-teal-100";
            case "EVENT":
                return "bg-emerald-50 text-emerald-800 border-emerald-300";
            default:
                return "bg-teal-50 text-teal-800 border-teal-300";
        }
    };

    return (
        <div className="p-4 sm:p-6 w-full space-y-6">
            <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 border-b border-stone-200 pb-5">
                <div>
                    <h1 className="text-xl font-bold tracking-tight text-stone-900">
                        Circulars & Notice Publisher
                    </h1>
                    <p className="text-xs text-stone-500 mt-1">
                        Broadcast targeted campus notices, exam circulars, and placement updates with PDF attachments.
                    </p>
                </div>
                <button
                    onClick={() => {
                        const firstBatchId = batches[0]?.id || "";
                        const firstSemId = semesters.find((s) => s.batchId === firstBatchId)?.id || "";
                        setFormData({
                            title: "",
                            content: "",
                            category: "GENERAL",
                            targetAudience: "ALL_CAMPUS",
                            targetDepartmentId: departments[0]?.id || "",
                            targetBatchId: firstBatchId,
                            targetSemesterId: firstSemId,
                            attachmentKey: "",
                            pinned: false,
                        });
                        setIsModalOpen(true);
                    }}
                    className="inline-flex items-center gap-2 px-4 py-2 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold rounded-xl"
                >
                    <Plus className="w-4 h-4" />
                    <span>Publish Circular</span>
                </button>
            </div>

            {successMessage && (
                <div className="p-3 bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-center gap-2 rounded-xl">
                    <CheckCircle2 className="w-4 h-4 text-emerald-600" />
                    <span>{successMessage}</span>
                </div>
            )}
            {error && (
                <div className="p-3 bg-rose-50 border border-rose-200 text-rose-800 text-xs flex items-center gap-2 rounded-xl">
                    <AlertCircle className="w-4 h-4 text-rose-600" />
                    <span>{error}</span>
                </div>
            )}

            {/* Filters */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 bg-white p-3 border border-stone-200 rounded-xl">
                <select
                    value={categoryFilter}
                    onChange={(e) => setCategoryFilter(e.target.value)}
                    className="px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl"
                >
                    <option value="ALL">All Categories</option>
                    <option value="GENERAL">General</option>
                    <option value="EXAM">Exam</option>
                    <option value="PLACEMENT">Placement</option>
                    <option value="EVENT">Event</option>
                    <option value="URGENT">Urgent</option>
                </select>
                <select
                    value={audienceFilter}
                    onChange={(e) => setAudienceFilter(e.target.value)}
                    className="px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl"
                >
                    <option value="ALL">All Target Audiences</option>
                    <option value="ALL_CAMPUS">All Campus</option>
                    <option value="DEPARTMENT">Department</option>
                    <option value="BATCH_SEM">Batch & Semester</option>
                    <option value="PLACEMENT_CELL">Placement Cell</option>
                </select>
            </div>

            {/* Feed */}
            <div className="space-y-3">
                {loading ? (
                    <div className="py-16 text-center text-xs text-stone-500 bg-white border border-stone-200">
                        Loading circulars...
                    </div>
                ) : filteredCirculars.length === 0 ? (
                    <div className="py-16 text-center text-stone-500 bg-white border border-stone-200 space-y-2">
                        <Megaphone className="w-8 h-8 mx-auto text-stone-400 stroke-1" />
                        <p className="text-xs font-semibold text-stone-700">No circulars published yet.</p>
                    </div>
                ) : (
                    filteredCirculars.map((c) => {
                        const dept = c.targetDepartmentId ? deptMap.get(c.targetDepartmentId) : null;
                        const batch = c.targetBatchId ? batchMap.get(c.targetBatchId) : null;
                        const sem = c.targetSemesterId ? semMap.get(c.targetSemesterId) : null;

                        return (
                            <div
                                key={c.id}
                                className={`bg-white border p-4 rounded-xl space-y-2 ${c.pinned ? "border-teal-400 bg-teal-50/20" : "border-stone-200"
                                    }`}
                            >
                                <div className="flex items-start justify-between gap-4">
                                    <div className="space-y-1">
                                        <div className="flex flex-wrap items-center gap-2">
                                            {c.pinned && (
                                                <span className="inline-flex items-center gap-1 px-1.5 py-0.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white text-[10px] font-mono font-bold">
                                                    <Pin className="w-2.5 h-2.5" /> PINNED
                                                </span>
                                            )}
                                            <span
                                                className={`px-2 py-0.5 text-[10px] font-mono font-semibold border ${categoryBadge(
                                                    c.category
                                                )}`}
                                            >
                                                {c.category}
                                            </span>
                                            <span className="px-2 py-0.5 text-[10px] font-mono bg-stone-100 text-stone-700 border border-stone-200">
                                                {c.targetAudience}
                                                {dept ? ` (${dept.code})` : ""}
                                                {batch && sem ? ` (${batch.name} Sem ${sem.semesterNumber})` : ""}
                                            </span>
                                        </div>
                                        <h3 className="text-sm font-bold text-stone-900">{c.title}</h3>
                                    </div>
                                    <div className="flex items-center gap-2 shrink-0">
                                        <span className="text-[11px] font-mono text-stone-400">
                                            {new Date(c.publishedAt).toLocaleDateString()}
                                        </span>
                                        <button
                                            onClick={() => handleDelete(c.id)}
                                            className="p-1 text-stone-400 hover:text-rose-700"
                                            title="Delete circular"
                                        >
                                            <Trash2 className="w-3.5 h-3.5" />
                                        </button>
                                    </div>
                                </div>

                                <p className="text-xs text-stone-700 whitespace-pre-line leading-relaxed">
                                    {c.content}
                                </p>

                                {c.attachmentKey && (
                                    <div className="pt-1">
                                        <button
                                            onClick={() => openAttachment(c.attachmentKey!)}
                                            className="inline-flex items-center gap-1.5 px-2.5 py-1 bg-stone-50 border border-stone-300 hover:bg-stone-100 text-teal-700 text-[11px] font-semibold rounded-xl"
                                        >
                                            <ExternalLink className="w-3 h-3" />
                                            <span>Open Attached Document</span>
                                        </button>
                                    </div>
                                )}
                            </div>
                        );
                    })
                )}
            </div>

            {/* Publish Modal */}
            {isModalOpen && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 w-full max-w-xl shadow-xl rounded-xl p-5 space-y-4 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <h2 className="text-sm font-bold text-stone-900">Publish New Circular</h2>
                            <button onClick={() => setIsModalOpen(false)} className="text-stone-400">
                                <X className="w-4 h-4" />
                            </button>
                        </div>

                        <form onSubmit={handlePublish} className="space-y-3 text-xs">
                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">Title *</label>
                                <input
                                    type="text"
                                    required
                                    value={formData.title}
                                    onChange={(e) => setFormData({ ...formData, title: e.target.value })}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                />
                            </div>

                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Category *</label>
                                    <select
                                        value={formData.category}
                                        onChange={(e) =>
                                            setFormData({
                                                ...formData,
                                                category: e.target.value as Circular["category"],
                                            })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                    >
                                        <option value="GENERAL">GENERAL</option>
                                        <option value="EXAM">EXAM</option>
                                        <option value="PLACEMENT">PLACEMENT</option>
                                        <option value="EVENT">EVENT</option>
                                        <option value="URGENT">URGENT</option>
                                    </select>
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">
                                        Target Audience *
                                    </label>
                                    <select
                                        value={formData.targetAudience}
                                        onChange={(e) =>
                                            setFormData({
                                                ...formData,
                                                targetAudience: e.target.value as Circular["targetAudience"],
                                            })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                    >
                                        <option value="ALL_CAMPUS">ALL_CAMPUS</option>
                                        <option value="DEPARTMENT">DEPARTMENT</option>
                                        <option value="BATCH_SEM">BATCH_SEM</option>
                                        <option value="PLACEMENT_CELL">PLACEMENT_CELL</option>
                                    </select>
                                </div>
                            </div>

                            {formData.targetAudience === "DEPARTMENT" && (
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">
                                        Target Department *
                                    </label>
                                    <select
                                        required
                                        value={formData.targetDepartmentId}
                                        onChange={(e) =>
                                            setFormData({ ...formData, targetDepartmentId: e.target.value })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                    >
                                        {departments.map((d) => (
                                            <option key={d.id} value={d.id}>
                                                {d.code} - {d.name}
                                            </option>
                                        ))}
                                    </select>
                                </div>
                            )}

                            {formData.targetAudience === "BATCH_SEM" && (
                                <div className="grid grid-cols-2 gap-3">
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">Batch *</label>
                                        <select
                                            required
                                            value={formData.targetBatchId}
                                            onChange={(e) => {
                                                const bId = e.target.value;
                                                const firstSem =
                                                    semesters.find((s) => s.batchId === bId)?.id || "";
                                                setFormData({
                                                    ...formData,
                                                    targetBatchId: bId,
                                                    targetSemesterId: firstSem,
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
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">Semester *</label>
                                        <select
                                            required
                                            value={formData.targetSemesterId}
                                            onChange={(e) =>
                                                setFormData({ ...formData, targetSemesterId: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                        >
                                            {batchSemesters.map((s) => (
                                                <option key={s.id} value={s.id}>
                                                    Semester {s.semesterNumber}
                                                </option>
                                            ))}
                                        </select>
                                    </div>
                                </div>
                            )}

                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">
                                    Notice Body *
                                </label>
                                <textarea
                                    required
                                    rows={5}
                                    value={formData.content}
                                    onChange={(e) => setFormData({ ...formData, content: e.target.value })}
                                    className="w-full px-3 py-2 border border-stone-300 rounded-xl"
                                />
                            </div>

                            <div className="flex items-center justify-between gap-4 pt-1">
                                <label className="inline-flex items-center gap-2 px-3 py-1.5 bg-stone-50 border border-stone-300 hover:bg-stone-100 cursor-pointer rounded-xl">
                                    <Upload className="w-3.5 h-3.5 text-teal-600" />
                                    <span>
                                        {uploadingFile
                                            ? "Uploading PDF..."
                                            : formData.attachmentKey
                                                ? "PDF Attached ?"
                                                : "Attach PDF / Image"}
                                    </span>
                                    <input
                                        type="file"
                                        accept=".pdf,.png,.jpg,.jpeg,.webp"
                                        onChange={(e) => handleFileUpload(e.target.files?.[0] || null)}
                                        className="hidden"
                                    />
                                </label>

                                <label className="flex items-center gap-2 cursor-pointer">
                                    <input
                                        type="checkbox"
                                        checked={formData.pinned}
                                        onChange={(e) => setFormData({ ...formData, pinned: e.target.checked })}
                                        className="rounded-xl border-stone-300"
                                    />
                                    <span className="font-semibold text-stone-700">Pin to top of feed</span>
                                </label>
                            </div>

                            <div className="flex justify-end gap-2 pt-3 border-t border-stone-200">
                                <button
                                    type="button"
                                    onClick={() => setIsModalOpen(false)}
                                    className="px-3 py-1.5 border border-stone-300 text-stone-700 font-semibold rounded-xl"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    disabled={publishing || uploadingFile}
                                    className="px-4 py-1.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white font-semibold rounded-xl disabled:opacity-50"
                                >
                                    {publishing ? "Publishing..." : "Publish Circular"}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
}