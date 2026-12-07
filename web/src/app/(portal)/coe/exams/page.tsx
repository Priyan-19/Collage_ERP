"use client";

import { useEffect, useState } from "react";
import { apiClient } from "@/lib/api-client";
import { useAuthStore } from "@/stores/auth-store";
import { Download, CheckCircle2, FileCheck2 } from "lucide-react";

interface SemesterOption {
    id: string;
    semesterNumber: number;
    batchId: string;
}

interface StudentOption {
    id: string;
    regNo: string;
    fullName: string;
}

interface ExamSession {
    id: string;
    semesterId: string;
    courseId: string;
    examType: string;
    title: string;
    maxMarks: number;
    passMarks: number;
    status: "DRAFT" | "VERIFIED" | "PUBLISHED";
}

export default function CoeExamsPage() {
    const { accessToken, collegeId, user } = useAuthStore();
    const isCoe = user?.role === "COE";
    const [semesters, setSemesters] = useState<SemesterOption[]>([]);
    const [students, setStudents] = useState<StudentOption[]>([]);
    const [semesterId, setSemesterId] = useState("");
    const [selectedStudentId, setSelectedStudentId] = useState("");
    const [sessions, setSessions] = useState<ExamSession[]>([]);
    const [loading, setLoading] = useState(false);
    const [downloadingPdf, setDownloadingPdf] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [success, setSuccess] = useState<string | null>(null);

    useEffect(() => {
        Promise.allSettled([
            apiClient.get<SemesterOption[]>("/api/v1/admin/semesters"),
            apiClient.get<StudentOption[]>("/api/v1/admin/students"),
        ]).then(([semRes, studRes]) => {
            if (semRes.status === "fulfilled" && semRes.value.data?.length) {
                setSemesters(semRes.value.data);
                setSemesterId(semRes.value.data[0].id);
            }
            if (studRes.status === "fulfilled" && studRes.value.data?.length) {
                setStudents(studRes.value.data);
                setSelectedStudentId(studRes.value.data[0].id);
            }
        });
    }, []);

    const loadSessions = async (semId: string) => {
        if (!semId) return;
        setLoading(true);
        setError(null);
        try {
            const res = await apiClient.get<ExamSession[]>(`/api/v1/exams/sessions?semesterId=${semId}`);
            setSessions(res.data || []);
        } catch (err: any) {
            setError(err.message || "Failed to load exam sessions");
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        if (semesterId) {
            loadSessions(semesterId);
        }
    }, [semesterId]);

    const handleVerify = async (sessionId: string) => {
        setError(null);
        setSuccess(null);
        try {
            await apiClient.post<ExamSession>(`/api/v1/exams/sessions/${sessionId}/verify`, {});
            setSuccess("Exam session verified.");
            await loadSessions(semesterId);
        } catch (err: any) {
            setError(err.message || "Verification failed");
        }
    };

    const handlePublish = async (sessionId: string) => {
        setError(null);
        setSuccess(null);
        try {
            await apiClient.post<ExamSession>(`/api/v1/exams/sessions/${sessionId}/publish`, {});
            setSuccess("Results published, CGPA recalculated, and parent notifications queued.");
            await loadSessions(semesterId);
        } catch (err: any) {
            setError(err.message || "Publish failed");
        }
    };

    const handleDownloadGradeSheet = async () => {
        if (!selectedStudentId) return;
        setDownloadingPdf(true);
        setError(null);
        try {
            const baseUrl = process.env.NEXT_PUBLIC_API_URL || "";
            const res = await fetch(`${baseUrl}/api/v1/exams/students/${selectedStudentId}/grade-sheet.pdf`, {
                headers: {
                    ...(accessToken ? { Authorization: `Bearer ${accessToken}` } : {}),
                    ...(collegeId ? { "X-College-ID": collegeId } : {}),
                },
            });
            if (!res.ok) {
                throw new Error(`Unable to generate grade sheet (HTTP ${res.status})`);
            }
            const blob = await res.blob();
            const url = URL.createObjectURL(blob);
            const a = document.createElement("a");
            a.href = url;
            a.download = `grade-sheet-${selectedStudentId}.pdf`;
            a.click();
            URL.revokeObjectURL(url);
        } catch (err: any) {
            setError(err.message || "Failed to download grade sheet PDF");
        } finally {
            setDownloadingPdf(false);
        }
    };

    return (
        <div className="p-6 space-y-6">
            <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 border-b border-stone-200 pb-4">
                <div>
                    <h1 className="text-2xl font-bold text-stone-900 flex items-center gap-2">
                        <FileCheck2 className="w-6 h-6 text-teal-700" />
                        CoE Exam Verification &amp; Publish Gate
                    </h1>
                    <p className="text-sm text-stone-500">
                        Verify DRAFT sessions, publish results with CGPA recalculation, and download official Grade Sheet PDFs.
                    </p>
                </div>
            </div>

            {error && <div className="p-3 rounded-lg bg-red-50 text-red-700 text-sm">{error}</div>}
            {success && (
                <div className="p-3 rounded-lg bg-emerald-50 text-emerald-800 text-sm flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4 text-emerald-600" />
                    <span>{success}</span>
                </div>
            )}

            <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
                <div className="p-4 border rounded-xl bg-white flex flex-wrap gap-3 items-center">
                    <label className="text-xs font-semibold text-stone-600 uppercase">Semester</label>
                    <select
                        value={semesterId}
                        onChange={(e) => setSemesterId(e.target.value)}
                        className="border rounded-lg px-3 py-2 text-sm flex-1 min-w-48"
                    >
                        {semesters.map((sem) => (
                            <option key={sem.id} value={sem.id}>
                                Semester {sem.semesterNumber} ({sem.id.slice(0, 8)})
                            </option>
                        ))}
                    </select>
                    <button
                        onClick={() => loadSessions(semesterId)}
                        className="px-4 py-2 bg-stone-900 text-white rounded-lg text-sm font-medium"
                    >
                        Refresh
                    </button>
                </div>

                <div className="p-4 border rounded-xl bg-white flex flex-wrap gap-3 items-center">
                    <label className="text-xs font-semibold text-stone-600 uppercase">Grade Sheet PDF</label>
                    <select
                        value={selectedStudentId}
                        onChange={(e) => setSelectedStudentId(e.target.value)}
                        className="border rounded-lg px-3 py-2 text-sm flex-1 min-w-48"
                    >
                        {students.map((st) => (
                            <option key={st.id} value={st.id}>
                                {st.regNo} — {st.fullName}
                            </option>
                        ))}
                    </select>
                    <button
                        onClick={handleDownloadGradeSheet}
                        disabled={!selectedStudentId || downloadingPdf}
                        className="inline-flex items-center gap-1.5 px-4 py-2 bg-teal-700 hover:bg-teal-800 disabled:opacity-50 text-white rounded-lg text-sm font-medium"
                    >
                        <Download className="w-4 h-4" />
                        {downloadingPdf ? "Generating..." : "Download PDF"}
                    </button>
                </div>
            </div>

            {loading && <p className="text-sm text-stone-500">Loading exam sessions...</p>}

            <div className="border rounded-xl overflow-hidden bg-white">
                <table className="w-full text-sm text-left">
                    <thead className="bg-stone-50 text-stone-600 border-b">
                        <tr>
                            <th className="p-3">Title</th>
                            <th className="p-3">Type</th>
                            <th className="p-3">Max / Pass</th>
                            <th className="p-3">Status</th>
                            <th className="p-3 text-right">Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        {sessions.map((s) => (
                            <tr key={s.id} className="border-b last:border-none">
                                <td className="p-3 font-medium">{s.title}</td>
                                <td className="p-3">{s.examType}</td>
                                <td className="p-3">{s.maxMarks} / {s.passMarks}</td>
                                <td className="p-3">
                                    <span className="px-2 py-1 rounded text-xs font-semibold bg-stone-100">
                                        {s.status}
                                    </span>
                                </td>
                                <td className="p-3 text-right space-x-2">
                                    {isCoe && s.status === "DRAFT" && (
                                        <button
                                            onClick={() => handleVerify(s.id)}
                                            className="px-3 py-1.5 rounded bg-amber-600 text-white text-xs font-medium"
                                        >
                                            Verify
                                        </button>
                                    )}
                                    {isCoe && s.status !== "PUBLISHED" && (
                                        <button
                                            onClick={() => handlePublish(s.id)}
                                            className="px-3 py-1.5 rounded bg-emerald-600 text-white text-xs font-medium"
                                        >
                                            Publish Results
                                        </button>
                                    )}
                                </td>
                            </tr>
                        ))}
                        {sessions.length === 0 && !loading && (
                            <tr>
                                <td colSpan={5} className="p-6 text-center text-stone-400">
                                    No exam sessions found for the selected semester.
                                </td>
                            </tr>
                        )}
                    </tbody>
                </table>
            </div>
        </div>
    );
}
