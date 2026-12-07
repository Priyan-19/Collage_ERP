"use client";

import { useEffect, useState } from "react";
import { apiClient } from "@/lib/api-client";
import { ClipboardList, Upload, Plus, CheckCircle2 } from "lucide-react";

interface SemesterOption {
    id: string;
    semesterNumber: number;
}

interface CourseOption {
    id: string;
    courseCode: string;
    courseName: string;
}

interface ExamSession {
    id: string;
    examType: string;
    title: string;
    maxMarks: number;
    passMarks: number;
    status: string;
}

interface BulkImportReport {
    totalRows: number;
    importedCount: number;
    errors: string[];
}

export default function FacultyMarksPage() {
    const [semesters, setSemesters] = useState<SemesterOption[]>([]);
    const [courses, setCourses] = useState<CourseOption[]>([]);
    const [sessions, setSessions] = useState<ExamSession[]>([]);
    const [semesterId, setSemesterId] = useState("");
    const [courseId, setCourseId] = useState("");
    const [examType, setExamType] = useState("CIA_1");
    const [title, setTitle] = useState("CIA 1 Assessment");
    const [maxMarks, setMaxMarks] = useState("50");
    const [passMarks, setPassMarks] = useState("25");

    const [selectedSessionId, setSelectedSessionId] = useState("");
    const [excelFile, setExcelFile] = useState<File | null>(null);
    const [report, setReport] = useState<BulkImportReport | null>(null);
    const [error, setError] = useState<string | null>(null);
    const [success, setSuccess] = useState<string | null>(null);

    useEffect(() => {
        Promise.allSettled([
            apiClient.get<SemesterOption[]>("/api/v1/admin/semesters"),
            apiClient.get<CourseOption[]>("/api/v1/admin/courses"),
        ]).then(([semRes, courseRes]) => {
            if (semRes.status === "fulfilled" && semRes.value.data?.length) {
                setSemesters(semRes.value.data);
                setSemesterId(semRes.value.data[0].id);
            }
            if (courseRes.status === "fulfilled" && courseRes.value.data?.length) {
                setCourses(courseRes.value.data);
                setCourseId(courseRes.value.data[0].id);
            }
        });
    }, []);

    const loadSessions = async (semId: string) => {
        if (!semId) return;
        try {
            const res = await apiClient.get<ExamSession[]>(`/api/v1/exams/sessions?semesterId=${semId}`);
            const list = res.data || [];
            setSessions(list);
            if (list.length > 0 && !selectedSessionId) {
                setSelectedSessionId(list[0].id);
            }
        } catch (err: any) {
            setError(err.message || "Failed to load sessions");
        }
    };

    useEffect(() => {
        if (semesterId) loadSessions(semesterId);
    }, [semesterId]);

    const handleCreateSession = async (e: React.FormEvent) => {
        e.preventDefault();
        setError(null);
        setSuccess(null);
        try {
            const res = await apiClient.post<ExamSession>("/api/v1/exams/sessions", {
                semesterId,
                courseId,
                examType,
                title,
                maxMarks: Number(maxMarks),
                passMarks: Number(passMarks),
            });
            setSuccess(`Created exam session: ${res.data?.title}`);
            if (res.data?.id) setSelectedSessionId(res.data.id);
            await loadSessions(semesterId);
        } catch (err: any) {
            setError(err.message || "Failed to create exam session");
        }
    };

    const handleImportExcel = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!selectedSessionId || !excelFile) return;
        setError(null);
        setSuccess(null);
        setReport(null);
        try {
            const formData = new FormData();
            formData.append("file", excelFile);
            const res = await apiClient.post<BulkImportReport>(
                `/api/v1/exams/sessions/${selectedSessionId}/import`,
                formData
            );
            setReport(res.data || null);
            setSuccess(`Imported ${res.data?.importedCount ?? 0} mark entries.`);
        } catch (err: any) {
            setError(err.message || "Excel marks import failed");
        }
    };

    return (
        <div className="p-6 space-y-6">
            <div className="border-b border-stone-200 pb-4">
                <h1 className="text-2xl font-bold text-stone-900 flex items-center gap-2">
                    <ClipboardList className="w-6 h-6 text-teal-700" />
                    CIA &amp; Semester Exam Marks
                </h1>
                <p className="text-sm text-stone-500">
                    Create exam sessions and bulk-upload student marks via Excel (.xlsx/.xls).
                </p>
            </div>

            {error && <div className="p-3 rounded-lg bg-red-50 text-red-700 text-sm">{error}</div>}
            {success && (
                <div className="p-3 rounded-lg bg-emerald-50 text-emerald-800 text-sm flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4 text-emerald-600" />
                    <span>{success}</span>
                </div>
            )}

            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                <form onSubmit={handleCreateSession} className="p-5 border rounded-xl bg-white space-y-4">
                    <h2 className="font-semibold text-stone-800 flex items-center gap-2">
                        <Plus className="w-4 h-4" /> Create Exam Session
                    </h2>
                    <div className="grid grid-cols-2 gap-3 text-sm">
                        <select
                            value={semesterId}
                            onChange={(e) => setSemesterId(e.target.value)}
                            className="border rounded-lg px-3 py-2"
                        >
                            {semesters.map((s) => (
                                <option key={s.id} value={s.id}>Semester {s.semesterNumber}</option>
                            ))}
                        </select>
                        <select
                            value={courseId}
                            onChange={(e) => setCourseId(e.target.value)}
                            className="border rounded-lg px-3 py-2"
                        >
                            {courses.map((c) => (
                                <option key={c.id} value={c.id}>{c.courseCode} — {c.courseName}</option>
                            ))}
                        </select>
                        <select
                            value={examType}
                            onChange={(e) => setExamType(e.target.value)}
                            className="border rounded-lg px-3 py-2"
                        >
                            <option value="CIA_1">CIA 1</option>
                            <option value="CIA_2">CIA 2</option>
                            <option value="MODEL">MODEL</option>
                            <option value="LAB">LAB</option>
                            <option value="END_SEM">END_SEM</option>
                        </select>
                        <input
                            type="text"
                            value={title}
                            onChange={(e) => setTitle(e.target.value)}
                            placeholder="Session Title"
                            className="border rounded-lg px-3 py-2"
                            required
                        />
                        <input
                            type="number"
                            value={maxMarks}
                            onChange={(e) => setMaxMarks(e.target.value)}
                            placeholder="Max Marks"
                            className="border rounded-lg px-3 py-2"
                            required
                        />
                        <input
                            type="number"
                            value={passMarks}
                            onChange={(e) => setPassMarks(e.target.value)}
                            placeholder="Pass Marks"
                            className="border rounded-lg px-3 py-2"
                            required
                        />
                    </div>
                    <button type="submit" className="px-4 py-2 bg-stone-900 text-white rounded-lg text-sm font-medium">
                        Create Draft Session
                    </button>
                </form>

                <form onSubmit={handleImportExcel} className="p-5 border rounded-xl bg-white space-y-4">
                    <h2 className="font-semibold text-stone-800 flex items-center gap-2">
                        <Upload className="w-4 h-4" /> Bulk Import Marks (Excel)
                    </h2>
                    <p className="text-xs text-stone-500">
                        Columns: <code>RegNo, Marks, Absent (true/false), Remarks</code>
                    </p>
                    <select
                        value={selectedSessionId}
                        onChange={(e) => setSelectedSessionId(e.target.value)}
                        className="border rounded-lg px-3 py-2 text-sm w-full"
                    >
                        <option value="">Select Exam Session</option>
                        {sessions.map((s) => (
                            <option key={s.id} value={s.id}>
                                {s.title} ({s.examType} — {s.status})
                            </option>
                        ))}
                    </select>
                    <input
                        type="file"
                        accept=".xlsx,.xls"
                        onChange={(e) => setExcelFile(e.target.files?.[0] || null)}
                        className="block w-full text-sm text-stone-600"
                    />
                    <button
                        type="submit"
                        disabled={!selectedSessionId || !excelFile}
                        className="px-4 py-2 bg-teal-700 hover:bg-teal-800 disabled:opacity-50 text-white rounded-lg text-sm font-medium"
                    >
                        Upload &amp; Import Marks
                    </button>

                    {report && (
                        <div className="p-3 bg-stone-50 rounded-lg text-xs space-y-1">
                            <div>Total Rows: {report.totalRows} | Imported: {report.importedCount}</div>
                            {report.errors.length > 0 && (
                                <ul className="text-red-600 list-disc pl-4">
                                    {report.errors.map((err, i) => <li key={i}>{err}</li>)}
                                </ul>
                            )}
                        </div>
                    )}
                </form>
            </div>
        </div>
    );
}
