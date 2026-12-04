"use client";

import { useEffect, useState, useMemo } from "react";
import { apiClient } from "@/lib/api-client";
import {
    BookOpen,
    GraduationCap,
    Clock,
    AlertCircle,
    MapPin,
    Building2,
} from "lucide-react";

interface DepartmentInfo {
    id: string;
    code: string;
    name: string;
    programCode: string;
    programName: string;
}

interface FacultyCourseClassItem {
    courseId: string;
    courseCode: string;
    courseName: string;
    courseType: string;
    credits: number;
    batchId: string;
    batchName: string;
    semesterId: string;
    semesterNumber: number;
    section: string;
}

interface FacultyStudentItem {
    id: string;
    regNo: string;
    rollNo: string | null;
    fullName: string;
    courseCode: string;
    batchName: string;
    semesterNumber: number;
    section: string;
    accessStatus: string;
}

interface TimetableItem {
    id: string;
    dayOfWeek: "MON" | "TUE" | "WED" | "THU" | "FRI" | "SAT";
    periodNumber: number;
    courseCode: string;
    courseName: string;
    facultyName: string;
    batchName: string;
    semesterNumber: number;
    section: string;
    roomCode: string | null;
}

interface FacultyWorkspaceResponse {
    department: DepartmentInfo | null;
    courses: FacultyCourseClassItem[];
    students: FacultyStudentItem[];
    timetable: TimetableItem[];
}

const DAYS: Array<"MON" | "TUE" | "WED" | "THU" | "FRI" | "SAT"> = [
    "MON",
    "TUE",
    "WED",
    "THU",
    "FRI",
    "SAT",
];
const PERIODS = [1, 2, 3, 4, 5, 6, 7, 8];

export default function FacultyWorkspacePage() {
    const [data, setData] = useState<FacultyWorkspaceResponse | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [activeTab, setActiveTab] = useState<"COURSES" | "STUDENTS" | "TIMETABLE">("COURSES");
    const [courseFilter, setCourseFilter] = useState("ALL");

    useEffect(() => {
        const load = async () => {
            try {
                setLoading(true);
                const res = await apiClient.get<FacultyWorkspaceResponse>("/api/v1/faculty/workspace");
                setData(res.data);
            } catch (err: any) {
                setError(err.message || "Failed to load faculty workspace");
            } finally {
                setLoading(false);
            }
        };
        load();
    }, []);

    const timetableGrid = useMemo(() => {
        const map = new Map<string, TimetableItem>();
        (data?.timetable || []).forEach((slot) => {
            map.set(`${slot.dayOfWeek}-${slot.periodNumber}`, slot);
        });
        return map;
    }, [data]);

    const uniqueCourseCodes = useMemo(() => {
        return Array.from(new Set((data?.courses || []).map((c) => c.courseCode)));
    }, [data]);

    const filteredStudents = useMemo(() => {
        return (data?.students || []).filter(
            (s) => courseFilter === "ALL" || s.courseCode === courseFilter
        );
    }, [data, courseFilter]);

    if (loading) {
        return (
            <div className="p-4 sm:p-6 w-full text-center text-xs text-stone-500">
                Loading faculty workspace...
            </div>
        );
    }

    if (error || !data) {
        return (
            <div className="p-4 sm:p-6 w-full">
                <div className="p-4 bg-rose-50 border border-rose-200 text-rose-800 text-xs flex items-center gap-2 rounded-xl">
                    <AlertCircle className="w-4 h-4 shrink-0" />
                    <span>{error || "Faculty workspace unavailable."}</span>
                </div>
            </div>
        );
    }

    return (
        <div className="p-4 sm:p-6 w-full space-y-6">
            {/* Faculty Header */}
            <div className="bg-white border border-stone-200 p-5 rounded-xl flex flex-col md:flex-row md:items-center md:justify-between gap-4">
                <div className="flex items-start gap-3">
                    <div className="w-11 h-11 bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white flex items-center justify-center rounded-xl shrink-0">
                        <Building2 className="w-5 h-5" />
                    </div>
                    <div>
                        <div className="text-[10px] font-mono uppercase font-bold text-teal-700">
                            {data.department
                                ? `${data.department.code} • ${data.department.name}`
                                : "Faculty Portal"}
                        </div>
                        <h1 className="text-xl font-bold text-stone-900">My Teaching Workspace</h1>
                        <p className="text-xs text-stone-500 mt-0.5">
                            Assigned courses, enrolled class students, and weekly timetable.
                        </p>
                    </div>
                </div>

                <div className="grid grid-cols-3 gap-2 text-center">
                    <div className="px-3 py-2 bg-stone-50 border border-stone-200">
                        <div className="text-[10px] font-mono text-stone-500 uppercase">Courses</div>
                        <div className="text-base font-bold font-mono">{data.courses.length}</div>
                    </div>
                    <div className="px-3 py-2 bg-stone-50 border border-stone-200">
                        <div className="text-[10px] font-mono text-stone-500 uppercase">Students</div>
                        <div className="text-base font-bold font-mono">{data.students.length}</div>
                    </div>
                    <div className="px-3 py-2 bg-stone-50 border border-stone-200">
                        <div className="text-[10px] font-mono text-stone-500 uppercase">Hours/Wk</div>
                        <div className="text-base font-bold font-mono">{data.timetable.length}</div>
                    </div>
                </div>
            </div>

            {/* Tabs */}
            <div className="inline-flex border border-stone-300 bg-white rounded-xl">
                {[
                    { key: "COURSES", label: "My Courses", icon: BookOpen },
                    { key: "STUDENTS", label: "My Students", icon: GraduationCap },
                    { key: "TIMETABLE", label: "My Timetable", icon: Clock },
                ].map((t, idx) => {
                    const Icon = t.icon;
                    return (
                        <button
                            key={t.key}
                            onClick={() => setActiveTab(t.key as any)}
                            className={`inline-flex items-center gap-2 px-4 py-2 text-xs font-semibold rounded-xl ${
                                idx > 0 ? "border-l border-stone-300" : ""
                            } ${
                                activeTab === t.key
                                    ? "bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white"
                                    : "text-stone-700 hover:bg-stone-50"
                            }`}
                        >
                            <Icon className="w-3.5 h-3.5" />
                            <span>{t.label}</span>
                        </button>
                    );
                })}
            </div>

            {/* My Courses */}
            {activeTab === "COURSES" && (
                <div className="border border-stone-200 bg-white rounded-xl overflow-x-auto">
                    <table className="w-full text-left border-collapse text-xs">
                        <thead>
                            <tr className="bg-stone-50 border-b border-stone-200 text-stone-600 uppercase font-mono text-[10px]">
                                <th className="py-2.5 px-4">Course Code</th>
                                <th className="py-2.5 px-4">Course Name</th>
                                <th className="py-2.5 px-4">Batch & Semester</th>
                                <th className="py-2.5 px-4">Section</th>
                                <th className="py-2.5 px-4">Type / Credits</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-stone-100">
                            {data.courses.length === 0 ? (
                                <tr>
                                    <td colSpan={5} className="py-12 text-center text-stone-500">
                                        No courses assigned in the timetable yet.
                                    </td>
                                </tr>
                            ) : (
                                data.courses.map((c, idx) => (
                                    <tr key={`${c.courseId}-${c.semesterId}-${c.section}-${idx}`} className="hover:bg-stone-50/60">
                                        <td className="py-3 px-4 font-mono font-bold text-stone-900">
                                            {c.courseCode}
                                        </td>
                                        <td className="py-3 px-4 font-semibold text-stone-800">
                                            {c.courseName}
                                        </td>
                                        <td className="py-3 px-4 font-mono">
                                            {c.batchName} • Sem {c.semesterNumber}
                                        </td>
                                        <td className="py-3 px-4 font-mono">{c.section}</td>
                                        <td className="py-3 px-4 font-mono">
                                            {c.courseType} ({c.credits} cr)
                                        </td>
                                    </tr>
                                ))
                            )}
                        </tbody>
                    </table>
                </div>
            )}

            {/* My Students */}
            {activeTab === "STUDENTS" && (
                <div className="space-y-3">
                    <div className="bg-white p-3 border border-stone-200 rounded-xl">
                        <select
                            value={courseFilter}
                            onChange={(e) => setCourseFilter(e.target.value)}
                            className="px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl w-full sm:w-64"
                        >
                            <option value="ALL">All Assigned Courses</option>
                            {uniqueCourseCodes.map((code) => (
                                <option key={code} value={code}>
                                    {code}
                                </option>
                            ))}
                        </select>
                    </div>

                    <div className="border border-stone-200 bg-white rounded-xl overflow-x-auto">
                        <table className="w-full text-left border-collapse text-xs">
                            <thead>
                                <tr className="bg-stone-50 border-b border-stone-200 text-stone-600 uppercase font-mono text-[10px]">
                                    <th className="py-2.5 px-4">Course</th>
                                    <th className="py-2.5 px-4">Reg No / Roll No</th>
                                    <th className="py-2.5 px-4">Student Name</th>
                                    <th className="py-2.5 px-4">Batch & Semester</th>
                                    <th className="py-2.5 px-4">Status</th>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-stone-100">
                                {filteredStudents.length === 0 ? (
                                    <tr>
                                        <td colSpan={5} className="py-12 text-center text-stone-500">
                                            No students associated with your assigned courses yet.
                                        </td>
                                    </tr>
                                ) : (
                                    filteredStudents.map((st, idx) => (
                                        <tr key={`${st.id}-${st.courseCode}-${idx}`} className="hover:bg-stone-50/60">
                                            <td className="py-3 px-4 font-mono font-bold text-teal-800">
                                                {st.courseCode}
                                            </td>
                                            <td className="py-3 px-4 font-mono font-bold text-stone-900">
                                                {st.regNo}
                                                {st.rollNo ? ` (${st.rollNo})` : ""}
                                            </td>
                                            <td className="py-3 px-4 font-semibold text-stone-800">
                                                {st.fullName}
                                            </td>
                                            <td className="py-3 px-4 font-mono">
                                                {st.batchName} • Sem {st.semesterNumber} ({st.section})
                                            </td>
                                            <td className="py-3 px-4">
                                                <span
                                                    className={`px-2 py-0.5 text-[10px] font-mono font-bold border ${
                                                        st.accessStatus === "ACTIVE"
                                                            ? "bg-emerald-50 text-emerald-800 border-emerald-300"
                                                            : "bg-rose-50 text-rose-800 border-rose-300"
                                                    }`}
                                                >
                                                    {st.accessStatus}
                                                </span>
                                            </td>
                                        </tr>
                                    ))
                                )}
                            </tbody>
                        </table>
                    </div>
                </div>
            )}

            {/* My Timetable */}
            {activeTab === "TIMETABLE" && (
                <div className="border border-stone-200 bg-white rounded-xl overflow-x-auto">
                    <table className="w-full border-collapse text-xs min-w-[900px]">
                        <thead>
                            <tr className="bg-stone-50 border-b border-stone-200 text-stone-600 font-mono text-[10px] uppercase">
                                <th className="py-2.5 px-3 border-r border-stone-200 w-20 text-left">
                                    Day
                                </th>
                                {PERIODS.map((p) => (
                                    <th key={p} className="py-2.5 px-2 border-r border-stone-200 text-center">
                                        Period {p}
                                    </th>
                                ))}
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-stone-200">
                            {DAYS.map((day) => (
                                <tr key={day}>
                                    <td className="py-3 px-3 border-r border-stone-200 bg-stone-50/70 font-mono font-bold text-stone-800">
                                        {day}
                                    </td>
                                    {PERIODS.map((p) => {
                                        const sl = timetableGrid.get(`${day}-${p}`);
                                        return (
                                            <td
                                                key={p}
                                                className="p-2 border-r border-stone-200 align-top min-w-[115px] h-20"
                                            >
                                                {sl ? (
                                                    <div className="p-1.5 bg-teal-50/70 border border-teal-200 space-y-0.5">
                                                        <div className="font-mono font-bold text-[11px] text-teal-900">
                                                            {sl.courseCode}
                                                        </div>
                                                        <div className="text-[10px] text-stone-700 truncate">
                                                            {sl.batchName} • Sem {sl.semesterNumber}-{sl.section}
                                                        </div>
                                                        {sl.roomCode && (
                                                            <div className="flex items-center gap-1 text-[10px] font-mono text-stone-500">
                                                                <MapPin className="w-2.5 h-2.5" />
                                                                <span>{sl.roomCode}</span>
                                                            </div>
                                                        )}
                                                    </div>
                                                ) : (
                                                    <span className="text-stone-300 font-mono text-[10px]">—</span>
                                                )}
                                            </td>
                                        );
                                    })}
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}
        </div>
    );
}
