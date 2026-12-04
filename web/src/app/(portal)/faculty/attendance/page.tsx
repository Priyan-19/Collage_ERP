"use client";

import { useEffect, useState, useMemo } from "react";
import { apiClient } from "@/lib/api-client";
import {
    UserCheck,
    CheckCircle2,
    AlertCircle,
    AlertTriangle,
    Save,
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

interface Course {
    id: string;
    departmentId: string;
    semesterNumber: number;
    courseCode: string;
    courseName: string;
}

type AttendanceStatus = "PRESENT" | "ABSENT" | "OD" | "LEAVE";

interface RosterStudent {
    studentId: string;
    regNo: string;
    rollNo: string | null;
    fullName: string;
    status: AttendanceStatus;
    remarks: string | null;
}

interface ShortageRow {
    studentId: string;
    regNo: string;
    fullName: string;
    attendedPeriods: number;
    totalPeriods: number;
    percentage: number;
    thresholdStatus: "SAFE" | "WARNING" | "DANGER";
    classesNeededFor75: number;
}

export default function PeriodAttendancePage() {
    const [activeTab, setActiveTab] = useState<"MARK" | "SHORTAGE">("MARK");

    const [departments, setDepartments] = useState<Department[]>([]);
    const [batches, setBatches] = useState<Batch[]>([]);
    const [semesters, setSemesters] = useState<Semester[]>([]);
    const [courses, setCourses] = useState<Course[]>([]);

    const [deptId, setDeptId] = useState("");
    const [batchId, setBatchId] = useState("");
    const [semesterId, setSemesterId] = useState("");
    const [section, setSection] = useState("A");
    const [courseId, setCourseId] = useState("");
    const [sessionDate, setSessionDate] = useState(() => new Date().toISOString().slice(0, 10));
    const [periodNumber, setPeriodNumber] = useState(1);
    const [topicCovered, setTopicCovered] = useState("");

    const [roster, setRoster] = useState<RosterStudent[]>([]);
    const [alreadyMarked, setAlreadyMarked] = useState(false);
    const [shortageRows, setShortageRows] = useState<ShortageRow[]>([]);

    const [loading, setLoading] = useState(true);
    const [fetching, setFetching] = useState(false);
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [successMessage, setSuccessMessage] = useState<string | null>(null);

    useEffect(() => {
        const init = async () => {
            try {
                setLoading(true);
                const [deptRes, batchRes, semRes, courseRes] = await Promise.all([
                    apiClient.get<Department[]>("/api/v1/admin/departments"),
                    apiClient.get<Batch[]>("/api/v1/admin/batches"),
                    apiClient.get<Semester[]>("/api/v1/admin/semesters"),
                    apiClient.get<Course[]>("/api/v1/admin/courses"),
                ]);
                const depts = deptRes.data || [];
                const bts = batchRes.data || [];
                const sems = semRes.data || [];
                const crs = courseRes.data || [];
                setDepartments(depts);
                setBatches(bts);
                setSemesters(sems);
                setCourses(crs);

                const firstDept = depts[0]?.id || "";
                const firstBatch = bts[0]?.id || "";
                const firstSemObj = sems.find((s) => s.batchId === firstBatch);
                const firstSem = firstSemObj?.id || "";
                const firstCourse =
                    crs.find(
                        (c) =>
                            c.departmentId === firstDept &&
                            (!firstSemObj || c.semesterNumber === firstSemObj.semesterNumber)
                    )?.id || "";

                setDeptId(firstDept);
                setBatchId(firstBatch);
                setSemesterId(firstSem);
                setCourseId(firstCourse);
            } catch (err: any) {
                setError(err.message || "Failed to load attendance dependencies");
            } finally {
                setLoading(false);
            }
        };
        init();
    }, []);

    const batchSemesters = useMemo(
        () => semesters.filter((s) => s.batchId === batchId),
        [semesters, batchId]
    );

    const activeSemNumber = useMemo(
        () => semesters.find((s) => s.id === semesterId)?.semesterNumber ?? null,
        [semesters, semesterId]
    );

    const eligibleCourses = useMemo(() => {
        return courses.filter(
            (c) =>
                c.departmentId === deptId &&
                (activeSemNumber === null || c.semesterNumber === activeSemNumber)
        );
    }, [courses, deptId, activeSemNumber]);

    const loadRosterOrShortage = async () => {
        if (!deptId || !batchId || !semesterId || !courseId) return;
        setFetching(true);
        setError(null);
        try {
            if (activeTab === "MARK") {
                const res = await apiClient.get<{
                    alreadyMarked: boolean;
                    topicCovered: string | null;
                    students: RosterStudent[];
                }>(
                    `/api/v1/faculty/attendance/roster?departmentId=${deptId}&batchId=${batchId}&semesterId=${semesterId}&section=${encodeURIComponent(
                        section || "A"
                    )}&courseId=${courseId}&sessionDate=${sessionDate}&periodNumber=${periodNumber}`
                );
                setRoster(res.data?.students || []);
                setAlreadyMarked(Boolean(res.data?.alreadyMarked));
                setTopicCovered(res.data?.topicCovered || "");
            } else {
                const res = await apiClient.get<ShortageRow[]>(
                    `/api/v1/faculty/attendance/shortage-report?departmentId=${deptId}&batchId=${batchId}&semesterId=${semesterId}&section=${encodeURIComponent(
                        section || "A"
                    )}&courseId=${courseId}`
                );
                setShortageRows(res.data || []);
            }
        } catch (err: any) {
            setError(err.message || "Failed to fetch attendance data");
        } finally {
            setFetching(false);
        }
    };

    useEffect(() => {
        loadRosterOrShortage();
    }, [activeTab, deptId, batchId, semesterId, section, courseId, sessionDate, periodNumber]);

    const toggleQuickStatus = (studentId: string) => {
        setRoster((prev) =>
            prev.map((s) =>
                s.studentId === studentId
                    ? { ...s, status: s.status === "PRESENT" ? "ABSENT" : "PRESENT" }
                    : s
            )
        );
    };

    const setStudentStatus = (studentId: string, status: AttendanceStatus) => {
        setRoster((prev) =>
            prev.map((s) => (s.studentId === studentId ? { ...s, status } : s))
        );
    };

    const markAllPresent = () => {
        setRoster((prev) => prev.map((s) => ({ ...s, status: "PRESENT" })));
    };

    const counts = useMemo(() => {
        const c = { PRESENT: 0, ABSENT: 0, OD: 0, LEAVE: 0 };
        roster.forEach((s) => {
            c[s.status]++;
        });
        return c;
    }, [roster]);

    const handleSubmitAttendance = async () => {
        if (roster.length === 0) return;
        setSubmitting(true);
        setError(null);
        setSuccessMessage(null);
        try {
            const res = await apiClient.post<{
                totalMarked: number;
                presentCount: number;
                absentCount: number;
                durationMs: number;
            }>("/api/v1/faculty/attendance/mark", {
                departmentId: deptId,
                batchId,
                semesterId,
                section: section.trim() || "A",
                courseId,
                sessionDate,
                periodNumber,
                topicCovered: topicCovered.trim() || null,
                records: roster.map((s) => ({
                    studentId: s.studentId,
                    status: s.status,
                    remarks: s.remarks,
                })),
            });
            setAlreadyMarked(true);
            setSuccessMessage(
                `Saved ${res.data.totalMarked} student marks (${res.data.presentCount} Present, ${res.data.absentCount} Absent) in ${res.data.durationMs} ms.`
            );
            setTimeout(() => setSuccessMessage(null), 5000);
        } catch (err: any) {
            setError(err.message || "Failed to submit attendance");
        } finally {
            setSubmitting(false);
        }
    };

    return (
        <div className="p-4 sm:p-6 w-full space-y-6">
            {/* Header */}
            <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 border-b border-stone-200 pb-5">
                <div>
                    <h1 className="text-xl font-bold tracking-tight text-stone-900">
                        Period Attendance & 75% Shortage Engine
                    </h1>
                    <p className="text-xs text-stone-500 mt-1">
                        1-click period roster marking (defaults to Present) and live subject-wise 75% shortage tracking.
                    </p>
                </div>

                <div className="inline-flex border border-stone-300 bg-white rounded-xl">
                    <button
                        onClick={() => setActiveTab("MARK")}
                        className={`px-4 py-2 text-xs font-semibold rounded-xl ${activeTab === "MARK"
                            ? "bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white"
                            : "text-stone-700 hover:bg-stone-50"
                            }`}
                    >
                        Mark Period Attendance
                    </button>
                    <button
                        onClick={() => setActiveTab("SHORTAGE")}
                        className={`px-4 py-2 text-xs font-semibold rounded-xl border-l border-stone-300 ${activeTab === "SHORTAGE"
                            ? "bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white"
                            : "text-stone-700 hover:bg-stone-50"
                            }`}
                    >
                        75% Shortage Report
                    </button>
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

            {/* Context Filter Bar */}
            <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-7 gap-3 bg-white p-3 border border-stone-200 rounded-xl">
                <div>
                    <label className="block text-[10px] font-mono uppercase text-stone-500 mb-1">
                        Department
                    </label>
                    <select
                        value={deptId}
                        onChange={(e) => setDeptId(e.target.value)}
                        className="w-full px-2.5 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl"
                    >
                        {departments.map((d) => (
                            <option key={d.id} value={d.id}>
                                {d.code}
                            </option>
                        ))}
                    </select>
                </div>
                <div>
                    <label className="block text-[10px] font-mono uppercase text-stone-500 mb-1">
                        Batch
                    </label>
                    <select
                        value={batchId}
                        onChange={(e) => {
                            const bId = e.target.value;
                            setBatchId(bId);
                            const firstSem = semesters.find((s) => s.batchId === bId)?.id || "";
                            setSemesterId(firstSem);
                        }}
                        className="w-full px-2.5 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl"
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
                        value={semesterId}
                        onChange={(e) => setSemesterId(e.target.value)}
                        className="w-full px-2.5 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl"
                    >
                        {batchSemesters.map((s) => (
                            <option key={s.id} value={s.id}>
                                Sem {s.semesterNumber}
                            </option>
                        ))}
                    </select>
                </div>
                <div>
                    <label className="block text-[10px] font-mono uppercase text-stone-500 mb-1">
                        Section
                    </label>
                    <input
                        type="text"
                        maxLength={10}
                        value={section}
                        onChange={(e) => setSection(e.target.value.toUpperCase())}
                        className="w-full px-2.5 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl font-mono"
                    />
                </div>
                <div>
                    <label className="block text-[10px] font-mono uppercase text-stone-500 mb-1">
                        Course
                    </label>
                    <select
                        value={courseId}
                        onChange={(e) => setCourseId(e.target.value)}
                        className="w-full px-2.5 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl"
                    >
                        <option value="">Select course...</option>
                        {eligibleCourses.map((c) => (
                            <option key={c.id} value={c.id}>
                                {c.courseCode} - {c.courseName}
                            </option>
                        ))}
                    </select>
                </div>
                {activeTab === "MARK" && (
                    <>
                        <div>
                            <label className="block text-[10px] font-mono uppercase text-stone-500 mb-1">
                                Date
                            </label>
                            <input
                                type="date"
                                value={sessionDate}
                                onChange={(e) => setSessionDate(e.target.value)}
                                className="w-full px-2.5 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl"
                            />
                        </div>
                        <div>
                            <label className="block text-[10px] font-mono uppercase text-stone-500 mb-1">
                                Period (1–8)
                            </label>
                            <select
                                value={periodNumber}
                                onChange={(e) => setPeriodNumber(Number(e.target.value))}
                                className="w-full px-2.5 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl"
                            >
                                {[1, 2, 3, 4, 5, 6, 7, 8].map((p) => (
                                    <option key={p} value={p}>
                                        Period {p}
                                    </option>
                                ))}
                            </select>
                        </div>
                    </>
                )}
            </div>

            {activeTab === "MARK" ? (
                <div className="space-y-4">
                    {/* Action & Summary Strip */}
                    <div className="flex flex-col md:flex-row md:items-center justify-between gap-3 bg-white p-3 border border-stone-200 rounded-xl">
                        <div className="flex flex-wrap items-center gap-3 text-xs">
                            <span className="px-2 py-1 bg-emerald-50 border border-emerald-200 text-emerald-800 font-mono font-bold">
                                PRESENT: {counts.PRESENT}
                            </span>
                            <span className="px-2 py-1 bg-rose-50 border border-rose-200 text-rose-800 font-mono font-bold">
                                ABSENT: {counts.ABSENT}
                            </span>
                            <span className="px-2 py-1 bg-teal-50 border border-teal-200 text-teal-800 font-mono font-bold">
                                OD: {counts.OD}
                            </span>
                            <span className="px-2 py-1 bg-stone-50 border border-stone-200 text-stone-800 font-mono font-bold">
                                LEAVE: {counts.LEAVE}
                            </span>
                            {alreadyMarked && (
                                <span className="text-[11px] font-semibold text-teal-700">
                                    (Editing existing session)
                                </span>
                            )}
                        </div>

                        <div className="flex flex-wrap items-center gap-2">
                            <input
                                type="text"
                                placeholder="Topic covered (optional)..."
                                value={topicCovered}
                                onChange={(e) => setTopicCovered(e.target.value)}
                                className="px-3 py-1.5 text-xs border border-stone-300 rounded-xl w-56"
                            />
                            <button
                                type="button"
                                onClick={markAllPresent}
                                className="px-3 py-1.5 border border-stone-300 text-stone-700 hover:bg-stone-50 text-xs font-semibold rounded-xl"
                            >
                                Reset All Present
                            </button>
                            <button
                                type="button"
                                onClick={handleSubmitAttendance}
                                disabled={submitting || roster.length === 0 || !courseId}
                                className="inline-flex items-center gap-1.5 px-4 py-1.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold rounded-xl disabled:opacity-50"
                            >
                                <Save className="w-3.5 h-3.5" />
                                <span>{submitting ? "Saving..." : "Submit Attendance"}</span>
                            </button>
                        </div>
                    </div>

                    {/* 1-Click Student Roster Table */}
                    <div className="border border-stone-200 bg-white rounded-xl overflow-x-auto">
                        {loading || fetching ? (
                            <div className="py-16 text-center text-xs text-stone-500">Loading class roster...</div>
                        ) : roster.length === 0 ? (
                            <div className="py-16 text-center text-stone-500 space-y-2">
                                <UserCheck className="w-8 h-8 mx-auto text-stone-400 stroke-1" />
                                <p className="text-xs font-semibold text-stone-700">
                                    No students enrolled in this Department / Batch / Semester / Section.
                                </p>
                            </div>
                        ) : (
                            <table className="w-full text-left border-collapse text-xs">
                                <thead>
                                    <tr className="bg-stone-50 border-b border-stone-200 text-stone-600 uppercase font-mono text-[10px]">
                                        <th className="py-2.5 px-4">Reg No</th>
                                        <th className="py-2.5 px-4">Student Name (Click row to toggle Present/Absent)</th>
                                        <th className="py-2.5 px-4 text-right">Status</th>
                                    </tr>
                                </thead>
                                <tbody className="divide-y divide-stone-100">
                                    {roster.map((st) => (
                                        <tr
                                            key={st.studentId}
                                            onClick={() => toggleQuickStatus(st.studentId)}
                                            className={`cursor-pointer transition-colors ${st.status === "ABSENT"
                                                ? "bg-rose-50/70 hover:bg-rose-50"
                                                : st.status === "OD"
                                                    ? "bg-teal-50/50"
                                                    : st.status === "LEAVE"
                                                        ? "bg-stone-50/50"
                                                        : "hover:bg-stone-50"
                                                }`}
                                        >
                                            <td className="py-2.5 px-4 font-mono font-bold text-stone-900">
                                                {st.regNo}
                                            </td>
                                            <td className="py-2.5 px-4 font-semibold text-stone-800">
                                                {st.fullName}
                                            </td>
                                            <td
                                                className="py-2.5 px-4 text-right"
                                                onClick={(e) => e.stopPropagation()}
                                            >
                                                <div className="inline-flex border border-stone-300 rounded-xl">
                                                    {(["PRESENT", "ABSENT", "OD", "LEAVE"] as AttendanceStatus[]).map(
                                                        (status) => (
                                                            <button
                                                                key={status}
                                                                type="button"
                                                                onClick={() =>
                                                                    setStudentStatus(st.studentId, status)
                                                                }
                                                                className={`px-2.5 py-1 text-[10px] font-mono font-bold rounded-xl ${st.status === status
                                                                    ? status === "PRESENT"
                                                                        ? "bg-emerald-600 text-white"
                                                                        : status === "ABSENT"
                                                                            ? "bg-rose-600 text-white"
                                                                            : status === "OD"
                                                                                ? "bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white"
                                                                                : "bg-stone-600 text-white"
                                                                    : "bg-white text-stone-600 hover:bg-stone-50"
                                                                    }`}
                                                            >
                                                                {status}
                                                            </button>
                                                        )
                                                    )}
                                                </div>
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        )}
                    </div>
                </div>
            ) : (
                <div className="border border-stone-200 bg-white rounded-xl overflow-x-auto">
                    {fetching ? (
                        <div className="py-16 text-center text-xs text-stone-500">
                            Calculating 75% thresholds...
                        </div>
                    ) : shortageRows.length === 0 ? (
                        <div className="py-16 text-center text-xs text-stone-500">
                            No students found for this filter.
                        </div>
                    ) : (
                        <table className="w-full text-left border-collapse text-xs">
                            <thead>
                                <tr className="bg-stone-50 border-b border-stone-200 text-stone-600 uppercase font-mono text-[10px]">
                                    <th className="py-2.5 px-4">Reg No</th>
                                    <th className="py-2.5 px-4">Student Name</th>
                                    <th className="py-2.5 px-4">Attended / Total</th>
                                    <th className="py-2.5 px-4">Attendance %</th>
                                    <th className="py-2.5 px-4">Threshold</th>
                                    <th className="py-2.5 px-4">Action Required</th>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-stone-100">
                                {shortageRows.map((row) => (
                                    <tr key={row.studentId} className="hover:bg-stone-50/60">
                                        <td className="py-3 px-4 font-mono font-bold text-stone-900">
                                            {row.regNo}
                                        </td>
                                        <td className="py-3 px-4 font-semibold text-stone-800">
                                            {row.fullName}
                                        </td>
                                        <td className="py-3 px-4 font-mono">
                                            {row.attendedPeriods} / {row.totalPeriods}
                                        </td>
                                        <td className="py-3 px-4 font-mono font-bold">
                                            {row.percentage.toFixed(2)}%
                                        </td>
                                        <td className="py-3 px-4">
                                            <span
                                                className={`inline-flex items-center gap-1 px-2 py-0.5 text-[10px] font-mono font-bold border rounded-xl ${row.thresholdStatus === "SAFE"
                                                    ? "bg-emerald-50 text-emerald-800 border-emerald-300"
                                                    : row.thresholdStatus === "WARNING"
                                                        ? "bg-stone-50 text-stone-800 border-stone-300"
                                                        : "bg-rose-50 text-rose-800 border-rose-300"
                                                    }`}
                                            >
                                                {row.thresholdStatus === "WARNING" && (
                                                    <AlertTriangle className="w-3 h-3" />
                                                )}
                                                {row.thresholdStatus === "DANGER" && (
                                                    <AlertCircle className="w-3 h-3" />
                                                )}
                                                <span>{row.thresholdStatus}</span>
                                            </span>
                                        </td>
                                        <td className="py-3 px-4 text-xs">
                                            {row.classesNeededFor75 > 0 ? (
                                                <span className="text-rose-700 font-semibold">
                                                    Attend next {row.classesNeededFor75} class(es) to reach 75%
                                                </span>
                                            ) : (
                                                <span className="text-stone-500">On track</span>
                                            )}
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    )}
                </div>
            )}
        </div>
    );
}