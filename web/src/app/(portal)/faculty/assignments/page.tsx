"use client";

import { useEffect, useState, useMemo } from "react";
import { apiClient } from "@/lib/api-client";
import {
    ClipboardList,
    Plus,
    Trash2,
    Upload,
    ExternalLink,
    X,
    Calendar,
    AlertCircle,
    CheckCircle2,
} from "lucide-react";

interface Course {
    id: string;
    courseCode: string;
    courseName: string;
    semesterNumber: number;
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

interface Assignment {
    id: string;
    courseId: string;
    semesterId: string;
    title: string;
    description: string;
    dueDate: string | null;
    maxMarks: number | null;
    attachmentKey: string | null;
    createdAt: string;
}

export default function CourseAssignmentsPage() {
    const [assignments, setAssignments] = useState<Assignment[]>([]);
    const [courses, setCourses] = useState<Course[]>([]);
    const [batches, setBatches] = useState<Batch[]>([]);
    const [semesters, setSemesters] = useState<Semester[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [successMessage, setSuccessMessage] = useState<string | null>(null);

    const [courseFilter, setCourseFilter] = useState("ALL");

    const [isModalOpen, setIsModalOpen] = useState(false);
    const [uploadingFile, setUploadingFile] = useState(false);
    const [saving, setSaving] = useState(false);
    const [formData, setFormData] = useState({
        courseId: "",
        semesterId: "",
        title: "",
        description: "",
        dueDate: "",
        maxMarks: "20",
        attachmentKey: "",
    });

    const loadData = async () => {
        try {
            setLoading(true);
            const [assignRes, courseRes, batchRes, semRes] = await Promise.all([
                apiClient.get<Assignment[]>("/api/v1/faculty/assignments"),
                apiClient.get<Course[]>("/api/v1/admin/courses"),
                apiClient.get<Batch[]>("/api/v1/admin/batches"),
                apiClient.get<Semester[]>("/api/v1/admin/semesters"),
            ]);
            setAssignments(assignRes.data || []);
            setCourses(courseRes.data || []);
            setBatches(batchRes.data || []);
            setSemesters(semRes.data || []);
        } catch (err: any) {
            setError(err.message || "Failed to load assignments");
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        loadData();
    }, []);

    const courseMap = useMemo(() => new Map(courses.map((c) => [c.id, c])), [courses]);
    const batchMap = useMemo(() => new Map(batches.map((b) => [b.id, b])), [batches]);
    const semMap = useMemo(() => new Map(semesters.map((s) => [s.id, s])), [semesters]);

    const filteredAssignments = useMemo(
        () => assignments.filter((a) => courseFilter === "ALL" || a.courseId === courseFilter),
        [assignments, courseFilter]
    );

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
                    folder: "assignments",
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
            setError(err.message || "Upload failed");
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

    const handleCreate = async (e: React.FormEvent) => {
        e.preventDefault();
        setSaving(true);
        setError(null);
        try {
            await apiClient.post("/api/v1/faculty/assignments", {
                courseId: formData.courseId,
                semesterId: formData.semesterId,
                title: formData.title.trim(),
                description: formData.description.trim(),
                dueDate: formData.dueDate || null,
                maxMarks: formData.maxMarks ? Number(formData.maxMarks) : null,
                attachmentKey: formData.attachmentKey || null,
            });
            setIsModalOpen(false);
            setSuccessMessage("Course assignment published.");
            setTimeout(() => setSuccessMessage(null), 3500);
            await loadData();
        } catch (err: any) {
            setError(err.message || "Failed to create assignment");
        } finally {
            setSaving(false);
        }
    };

    const handleDelete = async (id: string) => {
        try {
            await apiClient.delete(`/api/v1/faculty/assignments/${id}`);
            await loadData();
        } catch (err: any) {
            setError(err.message || "Failed to delete assignment");
        }
    };

    return (
        <div className="p-4 sm:p-6 w-full space-y-6">
            <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 border-b border-stone-200 pb-5">
                <div>
                    <h1 className="text-xl font-bold tracking-tight text-stone-900">
                        Course Assignments & Academic Updates
                    </h1>
                    <p className="text-xs text-stone-500 mt-1">
                        Publish coursework, lab manuals, and submission deadlines per course and semester.
                    </p>
                </div>
                <button
                    onClick={() => {
                        setFormData({
                            courseId: courses[0]?.id || "",
                            semesterId: semesters[0]?.id || "",
                            title: "",
                            description: "",
                            dueDate: "",
                            maxMarks: "20",
                            attachmentKey: "",
                        });
                        setIsModalOpen(true);
                    }}
                    className="inline-flex items-center gap-2 px-4 py-2 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold rounded-xl"
                >
                    <Plus className="w-4 h-4" />
                    <span>New Assignment</span>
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

            <div className="bg-white p-3 border border-stone-200 rounded-xl">
                <select
                    value={courseFilter}
                    onChange={(e) => setCourseFilter(e.target.value)}
                    className="px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl w-full sm:w-80"
                >
                    <option value="ALL">All Courses</option>
                    {courses.map((c) => (
                        <option key={c.id} value={c.id}>
                            {c.courseCode} - {c.courseName}
                        </option>
                    ))}
                </select>
            </div>

            <div className="border border-stone-200 bg-white rounded-xl overflow-x-auto">
                {loading ? (
                    <div className="py-16 text-center text-xs text-stone-500">Loading assignments...</div>
                ) : filteredAssignments.length === 0 ? (
                    <div className="py-16 text-center text-stone-500 space-y-2">
                        <ClipboardList className="w-8 h-8 mx-auto text-stone-400 stroke-1" />
                        <p className="text-xs font-semibold text-stone-700">No assignments posted yet.</p>
                    </div>
                ) : (
                    <table className="w-full text-left border-collapse text-xs">
                        <thead>
                            <tr className="bg-stone-50 border-b border-stone-200 text-stone-600 uppercase font-mono text-[10px]">
                                <th className="py-2.5 px-4">Course</th>
                                <th className="py-2.5 px-4">Title & Instructions</th>
                                <th className="py-2.5 px-4">Due Date</th>
                                <th className="py-2.5 px-4">Max Marks</th>
                                <th className="py-2.5 px-4">Attachment</th>
                                <th className="py-2.5 px-4 text-right">Actions</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-stone-100">
                            {filteredAssignments.map((a) => {
                                const course = courseMap.get(a.courseId);
                                const sem = semMap.get(a.semesterId);
                                const batch = sem ? batchMap.get(sem.batchId) : null;
                                return (
                                    <tr key={a.id} className="hover:bg-stone-50/60">
                                        <td className="py-3 px-4">
                                            <div className="font-mono font-bold text-stone-900">
                                                {course?.courseCode || "—"}
                                            </div>
                                            <div className="text-[11px] text-stone-500">
                                                {batch?.name || ""} {sem ? `Sem ${sem.semesterNumber}` : ""}
                                            </div>
                                        </td>
                                        <td className="py-3 px-4">
                                            <div className="font-semibold text-stone-900">{a.title}</div>
                                            <div className="text-[11px] text-stone-500 mt-0.5 line-clamp-2">
                                                {a.description}
                                            </div>
                                        </td>
                                        <td className="py-3 px-4 font-mono text-[11px] text-stone-700">
                                            {a.dueDate ? (
                                                <span className="inline-flex items-center gap-1">
                                                    <Calendar className="w-3 h-3 text-stone-400" />
                                                    {a.dueDate}
                                                </span>
                                            ) : (
                                                "—"
                                            )}
                                        </td>
                                        <td className="py-3 px-4 font-mono">
                                            {a.maxMarks !== null ? a.maxMarks : "—"}
                                        </td>
                                        <td className="py-3 px-4">
                                            {a.attachmentKey ? (
                                                <button
                                                    onClick={() => openAttachment(a.attachmentKey!)}
                                                    className="inline-flex items-center gap-1 text-teal-700 hover:underline font-semibold text-[11px]"
                                                >
                                                    <ExternalLink className="w-3 h-3" />
                                                    <span>View File</span>
                                                </button>
                                            ) : (
                                                <span className="text-stone-400">—</span>
                                            )}
                                        </td>
                                        <td className="py-3 px-4 text-right">
                                            <button
                                                onClick={() => handleDelete(a.id)}
                                                className="p-1 text-stone-400 hover:text-rose-700"
                                                title="Delete assignment"
                                            >
                                                <Trash2 className="w-3.5 h-3.5" />
                                            </button>
                                        </td>
                                    </tr>
                                );
                            })}
                        </tbody>
                    </table>
                )}
            </div>

            {isModalOpen && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 w-full max-w-lg shadow-xl rounded-xl p-5 space-y-4 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <h2 className="text-sm font-bold text-stone-900">Create Course Assignment</h2>
                            <button onClick={() => setIsModalOpen(false)} className="text-stone-400">
                                <X className="w-4 h-4" />
                            </button>
                        </div>

                        <form onSubmit={handleCreate} className="space-y-3 text-xs">
                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Course *</label>
                                    <select
                                        required
                                        value={formData.courseId}
                                        onChange={(e) => setFormData({ ...formData, courseId: e.target.value })}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                    >
                                        {courses.map((c) => (
                                            <option key={c.id} value={c.id}>
                                                {c.courseCode} - {c.courseName}
                                            </option>
                                        ))}
                                    </select>
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Semester *</label>
                                    <select
                                        required
                                        value={formData.semesterId}
                                        onChange={(e) =>
                                            setFormData({ ...formData, semesterId: e.target.value })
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
                            </div>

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

                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">Description *</label>
                                <textarea
                                    required
                                    rows={3}
                                    value={formData.description}
                                    onChange={(e) => setFormData({ ...formData, description: e.target.value })}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                />
                            </div>

                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Due Date</label>
                                    <input
                                        type="date"
                                        value={formData.dueDate}
                                        onChange={(e) => setFormData({ ...formData, dueDate: e.target.value })}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                    />
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Max Marks</label>
                                    <input
                                        type="number"
                                        min={0}
                                        value={formData.maxMarks}
                                        onChange={(e) => setFormData({ ...formData, maxMarks: e.target.value })}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                    />
                                </div>
                            </div>

                            <div>
                                <label className="inline-flex items-center gap-2 px-3 py-1.5 bg-stone-50 border border-stone-300 hover:bg-stone-100 cursor-pointer rounded-xl">
                                    <Upload className="w-3.5 h-3.5 text-teal-600" />
                                    <span>
                                        {uploadingFile
                                            ? "Uploading..."
                                            : formData.attachmentKey
                                                ? "File Attached ?"
                                                : "Attach Assignment PDF"}
                                    </span>
                                    <input
                                        type="file"
                                        accept=".pdf,.png,.jpg,.jpeg,.webp"
                                        onChange={(e) => handleFileUpload(e.target.files?.[0] || null)}
                                        className="hidden"
                                    />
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
                                    disabled={saving || uploadingFile}
                                    className="px-4 py-1.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white font-semibold rounded-xl disabled:opacity-50"
                                >
                                    {saving ? "Saving..." : "Post Assignment"}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
}