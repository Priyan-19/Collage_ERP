"use client";

import { useEffect, useState } from "react";
import { apiClient } from "@/lib/api-client";
import {
    CalendarDays,
    Plus,
    Trash2,
    X,
    Upload,
    ExternalLink,
    AlertCircle,
    CheckCircle2,
} from "lucide-react";

interface CalendarEvent {
    id: string;
    title: string;
    eventType: "HOLIDAY" | "CIA_EXAM" | "SYMPOSIUM" | "ACADEMIC" | "OTHER";
    startDate: string;
    endDate: string;
    description: string | null;
    attachmentKey: string | null;
}

export default function AcademicCalendarPage() {
    const [events, setEvents] = useState<CalendarEvent[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [successMessage, setSuccessMessage] = useState<string | null>(null);
    const [typeFilter, setTypeFilter] = useState("ALL");

    const [isModalOpen, setIsModalOpen] = useState(false);
    const [formData, setFormData] = useState({
        title: "",
        eventType: "ACADEMIC" as CalendarEvent["eventType"],
        startDate: "",
        endDate: "",
        description: "",
        attachmentKey: "",
    });
    const [uploadingFile, setUploadingFile] = useState(false);
    const [saving, setSaving] = useState(false);

    const loadEvents = async () => {
        try {
            setLoading(true);
            const res = await apiClient.get<CalendarEvent[]>("/api/v1/admin/calendar");
            setEvents(res.data || []);
        } catch (err: any) {
            setError(err.message || "Failed to load academic calendar");
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        loadEvents();
    }, []);

    const handleFileUpload = async (file: File | null) => {
        if (!file) return;
        setUploadingFile(true);
        setError(null);
        try {
            const presignRes = await apiClient.post<{
                objectKey: string;
                uploadUrl: string;
            }>("/api/v1/storage/presign-upload", {
                filename: file.name,
                contentType: file.type || "application/pdf",
                folder: "calendar",
            });
            const { objectKey, uploadUrl } = presignRes.data;
            const putRes = await fetch(uploadUrl, {
                method: "PUT",
                headers: { "Content-Type": file.type || "application/pdf" },
                body: file,
            });
            if (!putRes.ok) throw new Error("Failed to upload file to S3 storage");
            setFormData((prev) => ({ ...prev, attachmentKey: objectKey }));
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
            setError(err.message || "Failed to generate download link");
        }
    };

    const handleCreate = async (e: React.FormEvent) => {
        e.preventDefault();
        setSaving(true);
        setError(null);
        try {
            await apiClient.post("/api/v1/admin/calendar", {
                title: formData.title.trim(),
                eventType: formData.eventType,
                startDate: formData.startDate,
                endDate: formData.endDate || formData.startDate,
                description: formData.description.trim() || null,
                attachmentKey: formData.attachmentKey || null,
            });
            setIsModalOpen(false);
            setSuccessMessage("Calendar event added.");
            setTimeout(() => setSuccessMessage(null), 3000);
            await loadEvents();
        } catch (err: any) {
            setError(err.message || "Failed to create event");
        } finally {
            setSaving(false);
        }
    };

    const handleDelete = async (id: string) => {
        try {
            await apiClient.delete(`/api/v1/admin/calendar/${id}`);
            await loadEvents();
        } catch (err: any) {
            setError(err.message || "Failed to delete event");
        }
    };

    const filteredEvents = events.filter(
        (ev) => typeFilter === "ALL" || ev.eventType === typeFilter
    );

    const badgeColor = (type: string) => {
        switch (type) {
            case "HOLIDAY":
                return "bg-emerald-50 text-emerald-800 border-emerald-300";
            case "CIA_EXAM":
                return "bg-rose-50 text-rose-800 border-rose-300";
            case "SYMPOSIUM":
                return "bg-teal-50 text-teal-700 border-teal-100";
            default:
                return "bg-teal-50 text-teal-800 border-teal-300";
        }
    };

    return (
        <div className="p-4 sm:p-6 w-full space-y-6">
            <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 border-b border-stone-200 pb-5">
                <div>
                    <h1 className="text-xl font-bold tracking-tight text-stone-900">
                        Academic Calendar
                    </h1>
                    <p className="text-xs text-stone-500 mt-1">
                        Publish institutional holidays, CIA exam schedules, symposiums, and academic milestones.
                    </p>
                </div>
                <button
                    onClick={() => {
                        setFormData({
                            title: "",
                            eventType: "ACADEMIC",
                            startDate: "",
                            endDate: "",
                            description: "",
                            attachmentKey: "",
                        });
                        setIsModalOpen(true);
                    }}
                    className="inline-flex items-center gap-2 px-4 py-2 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold rounded-xl"
                >
                    <Plus className="w-4 h-4" />
                    <span>Add Event</span>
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

            <div className="bg-white p-3 border border-stone-200 rounded-xl flex items-center gap-3">
                <select
                    value={typeFilter}
                    onChange={(e) => setTypeFilter(e.target.value)}
                    className="px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl"
                >
                    <option value="ALL">All Event Types</option>
                    <option value="HOLIDAY">Holidays</option>
                    <option value="CIA_EXAM">CIA Exams</option>
                    <option value="SYMPOSIUM">Symposiums</option>
                    <option value="ACADEMIC">Academic</option>
                    <option value="OTHER">Other</option>
                </select>
            </div>

            <div className="border border-stone-200 bg-white rounded-xl overflow-x-auto">
                {loading ? (
                    <div className="py-16 text-center text-xs text-stone-500">Loading calendar events...</div>
                ) : filteredEvents.length === 0 ? (
                    <div className="py-16 text-center text-stone-500 space-y-2">
                        <CalendarDays className="w-8 h-8 mx-auto text-stone-400 stroke-1" />
                        <p className="text-xs font-semibold text-stone-700">No calendar events scheduled.</p>
                    </div>
                ) : (
                    <table className="w-full text-left border-collapse text-xs">
                        <thead>
                            <tr className="bg-stone-50 border-b border-stone-200 text-stone-600 uppercase font-mono text-[10px]">
                                <th className="py-2.5 px-4">Dates</th>
                                <th className="py-2.5 px-4">Type</th>
                                <th className="py-2.5 px-4">Title & Description</th>
                                <th className="py-2.5 px-4">Attachment</th>
                                <th className="py-2.5 px-4 text-right">Actions</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-stone-100">
                            {filteredEvents.map((ev) => (
                                <tr key={ev.id} className="hover:bg-stone-50/60">
                                    <td className="py-3 px-4 font-mono text-[11px] whitespace-nowrap">
                                        {ev.startDate}
                                        {ev.endDate !== ev.startDate ? ` → ${ev.endDate}` : ""}
                                    </td>
                                    <td className="py-3 px-4">
                                        <span
                                            className={`px-2 py-0.5 text-[10px] font-mono font-semibold border rounded-xl ${badgeColor(
                                                ev.eventType
                                            )}`}
                                        >
                                            {ev.eventType}
                                        </span>
                                    </td>
                                    <td className="py-3 px-4">
                                        <div className="font-semibold text-stone-900">{ev.title}</div>
                                        {ev.description && (
                                            <div className="text-[11px] text-stone-500 mt-0.5">{ev.description}</div>
                                        )}
                                    </td>
                                    <td className="py-3 px-4">
                                        {ev.attachmentKey ? (
                                            <button
                                                onClick={() => openAttachment(ev.attachmentKey!)}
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
                                            onClick={() => handleDelete(ev.id)}
                                            className="p-1 text-stone-400 hover:text-rose-700"
                                            title="Delete event"
                                        >
                                            <Trash2 className="w-3.5 h-3.5" />
                                        </button>
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                )}
            </div>

            {/* Create Event Modal */}
            {isModalOpen && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 w-full max-w-md shadow-xl rounded-xl p-5 space-y-4 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <h2 className="text-sm font-bold text-stone-900">Add Calendar Event</h2>
                            <button onClick={() => setIsModalOpen(false)} className="text-stone-400">
                                <X className="w-4 h-4" />
                            </button>
                        </div>

                        <form onSubmit={handleCreate} className="space-y-3 text-xs">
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
                                <label className="block font-semibold text-stone-700 mb-1">Event Type *</label>
                                <select
                                    value={formData.eventType}
                                    onChange={(e) =>
                                        setFormData({
                                            ...formData,
                                            eventType: e.target.value as CalendarEvent["eventType"],
                                        })
                                    }
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                >
                                    <option value="ACADEMIC">ACADEMIC</option>
                                    <option value="HOLIDAY">HOLIDAY</option>
                                    <option value="CIA_EXAM">CIA_EXAM</option>
                                    <option value="SYMPOSIUM">SYMPOSIUM</option>
                                    <option value="OTHER">OTHER</option>
                                </select>
                            </div>
                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Start Date *</label>
                                    <input
                                        type="date"
                                        required
                                        value={formData.startDate}
                                        onChange={(e) =>
                                            setFormData({
                                                ...formData,
                                                startDate: e.target.value,
                                                endDate: formData.endDate || e.target.value,
                                            })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                    />
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">End Date *</label>
                                    <input
                                        type="date"
                                        required
                                        value={formData.endDate}
                                        onChange={(e) => setFormData({ ...formData, endDate: e.target.value })}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                    />
                                </div>
                            </div>
                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">Description</label>
                                <textarea
                                    rows={2}
                                    value={formData.description}
                                    onChange={(e) => setFormData({ ...formData, description: e.target.value })}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                />
                            </div>
                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">
                                    Attachment (PDF / Image via S3)
                                </label>
                                <label className="inline-flex items-center gap-2 px-3 py-1.5 bg-stone-50 border border-stone-300 hover:bg-stone-100 cursor-pointer rounded-xl">
                                    <Upload className="w-3.5 h-3.5 text-teal-600" />
                                    <span>
                                        {uploadingFile
                                            ? "Uploading to S3..."
                                            : formData.attachmentKey
                                                ? "File attached ✓"
                                                : "Upload PDF or Image"}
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
                                    {saving ? "Saving..." : "Save Event"}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
}