"use client";

import { useEffect, useState, useMemo } from "react";
import { apiClient } from "@/lib/api-client";
import {
    Building2,
    Users,
    BookOpen,
    GraduationCap,
    Clock,
    AlertCircle,
    Mail,
    Phone,
    MapPin,
} from "lucide-react";

interface DepartmentInfo {
    id: string;
    code: string;
    name: string;
    programCode: string;
    programName: string;
}

interface DeptFacultyItem {
    id: string;
    fullName: string;
    email: string;
    phone: string | null;
    role: string;
    active: boolean;
}

interface DeptCourseItem {
    id: string;
    courseCode: string;
    courseName: string;
    semesterNumber: number;
    credits: number;
    courseType: string;
}

interface DeptStudentItem {
    id: string;
    regNo: string;
    rollNo: string | null;
    fullName: string;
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

interface HodWorkspaceResponse {
    department: DepartmentInfo;
    faculty: DeptFacultyItem[];
    courses: DeptCourseItem[];
    students: DeptStudentItem[];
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

export default function HodWorkspacePage() {
    const [data, setData] = useState<HodWorkspaceResponse | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [activeTab, setActiveTab] = useState<"FACULTY" | "COURSES" | "STUDENTS" | "TIMETABLE">(
        "FACULTY"
    );

    useEffect(() => {
        const load = async () => {
            try {
                setLoading(true);
                const res = await apiClient.get<HodWorkspaceResponse>("/api/v1/hod/workspace");
                setData(res.data);
            } catch (err: any) {
                setError(err.message || "Failed to load HOD department workspace");
            } finally {
                setLoading(false);
            }
        };
        load();
    }, []);

    const timetableGrid = useMemo(() => {
        const map = new Map<string, TimetableItem[]>();
        (data?.timetable || []).forEach((slot) => {
            const key = `${slot.dayOfWeek}-${slot.periodNumber}`;
            const list = map.get(key) || [];
            list.push(slot);
            map.set(key, list);
        });
        return map;
    }, [data]);

    if (loading) {
        return (
            <div className="p-4 sm:p-6 w-full text-center text-xs text-stone-500">
                Loading department workspace...
            </div>
        );
    }

    if (error || !data) {
        return (
            <div className="p-4 sm:p-6 w-full">
                <div className="p-4 bg-rose-50 border border-rose-200 text-rose-800 text-xs flex items-center gap-2 rounded-xl">
                    <AlertCircle className="w-4 h-4 shrink-0" />
                    <span>{error || "Department workspace unavailable."}</span>
                </div>
            </div>
        );
    }

    return (
        <div className="p-4 sm:p-6 w-full space-y-6">
            {/* Department Header Card */}
            <div className="bg-white border border-stone-200 p-5 rounded-xl flex flex-col md:flex-row md:items-center md:justify-between gap-4">
                <div className="flex items-start gap-3">
                    <div className="w-11 h-11 bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white flex items-center justify-center rounded-xl shrink-0">
                        <Building2 className="w-5 h-5" />
                    </div>
                    <div>
                        <div className="text-[10px] font-mono uppercase font-bold text-teal-700">
                            {data.department.programCode} • {data.department.programName}
                        </div>
                        <h1 className="text-xl font-bold text-stone-900">
                            {data.department.code} — {data.department.name}
                        </h1>
                        <p className="text-xs text-stone-500 mt-0.5">
                            Head of Department Workspace (Department-Scoped View)
                        </p>
                    </div>
                </div>

                <div className="grid grid-cols-4 gap-2 text-center">
                    <div className="px-3 py-2 bg-stone-50 border border-stone-200">
                        <div className="text-[10px] font-mono text-stone-500 uppercase">Faculty</div>
                        <div className="text-base font-bold font-mono">{data.faculty.length}</div>
                    </div>
                    <div className="px-3 py-2 bg-stone-50 border border-stone-200">
                        <div className="text-[10px] font-mono text-stone-500 uppercase">Courses</div>
                        <div className="text-base font-bold font-mono">{data.courses.length}</div>
                    </div>
                    <div className="px-3 py-2 bg-stone-50 border border-stone-200">
                        <div className="text-[10px] font-mono text-stone-500 uppercase">Students</div>
                        <div className="text-base font-bold font-mono">{data.students.length}</div>
                    </div>
                    <div className="px-3 py-2 bg-stone-50 border border-stone-200">
                        <div className="text-[10px] font-mono text-stone-500 uppercase">Slots</div>
                        <div className="text-base font-bold font-mono">{data.timetable.length}</div>
                    </div>
                </div>
            </div>

            {/* Section Tabs */}
            <div className="inline-flex border border-stone-300 bg-white rounded-xl">
                {[
                    { key: "FACULTY", label: "Department Faculty", icon: Users },
                    { key: "COURSES", label: "Courses", icon: BookOpen },
                    { key: "STUDENTS", label: "Students", icon: GraduationCap },
                    { key: "TIMETABLE", label: "Department Timetable", icon: Clock },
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

            {/* Tab 1: Faculty */}
            {activeTab === "FACULTY" && (
                <div className="border border-stone-200 bg-white rounded-xl overflow-x-auto">
                    <table className="w-full text-left border-collapse text-xs">
                        <thead>
                            <tr className="bg-stone-50 border-b border-stone-200 text-stone-600 uppercase font-mono text-[10px]">
                                <th className="py-2.5 px-4">Name</th>
                                <th className="py-2.5 px-4">Role</th>
                                <th className="py-2.5 px-4">Email</th>
                                <th className="py-2.5 px-4">Phone</th>
                                <th className="py-2.5 px-4">Status</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-stone-100">
                            {data.faculty.map((f) => (
                                <tr key={f.id} className="hover:bg-stone-50/60">
                                    <td className="py-3 px-4 font-semibold text-stone-900">{f.fullName}</td>
                                    <td className="py-3 px-4 font-mono font-bold text-teal-800">{f.role}</td>
                                    <td className="py-3 px-4 text-stone-600">
                                        <span className="inline-flex items-center gap-1.5">
                                            <Mail className="w-3 h-3 text-stone-400" />
                                            {f.email}
                                        </span>
                                    </td>
                                    <td className="py-3 px-4 font-mono text-stone-600">
                                        {f.phone ? (
                                            <span className="inline-flex items-center gap-1">
                                                <Phone className="w-3 h-3 text-stone-400" />
                                                {f.phone}
                                            </span>
                                        ) : (
                                            "—"
                                        )}
                                    </td>
                                    <td className="py-3 px-4">
                                        <span
                                            className={`px-2 py-0.5 text-[10px] font-mono font-bold border ${
                                                f.active
                                                    ? "bg-emerald-50 text-emerald-800 border-emerald-300"
                                                    : "bg-rose-50 text-rose-800 border-rose-300"
                                            }`}
                                        >
                                            {f.active ? "ACTIVE" : "INACTIVE"}
                                        </span>
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}

            {/* Tab 2: Courses */}
            {activeTab === "COURSES" && (
                <div className="border border-stone-200 bg-white rounded-xl overflow-x-auto">
                    <table className="w-full text-left border-collapse text-xs">
                        <thead>
                            <tr className="bg-stone-50 border-b border-stone-200 text-stone-600 uppercase font-mono text-[10px]">
                                <th className="py-2.5 px-4">Code</th>
                                <th className="py-2.5 px-4">Course Name</th>
                                <th className="py-2.5 px-4">Semester</th>
                                <th className="py-2.5 px-4">Credits</th>
                                <th className="py-2.5 px-4">Type</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-stone-100">
                            {data.courses.length === 0 ? (
                                <tr>
                                    <td colSpan={5} className="py-12 text-center text-stone-500">
                                        No courses configured for this department yet.
                                    </td>
                                </tr>
                            ) : (
                                data.courses.map((c) => (
                                    <tr key={c.id} className="hover:bg-stone-50/60">
                                        <td className="py-3 px-4 font-mono font-bold text-stone-900">
                                            {c.courseCode}
                                        </td>
                                        <td className="py-3 px-4 font-semibold text-stone-800">
                                            {c.courseName}
                                        </td>
                                        <td className="py-3 px-4 font-mono">Sem {c.semesterNumber}</td>
                                        <td className="py-3 px-4 font-mono">{c.credits}</td>
                                        <td className="py-3 px-4 font-mono font-bold">{c.courseType}</td>
                                    </tr>
                                ))
                            )}
                        </tbody>
                    </table>
                </div>
            )}

            {/* Tab 3: Students */}
            {activeTab === "STUDENTS" && (
                <div className="border border-stone-200 bg-white rounded-xl overflow-x-auto">
                    <table className="w-full text-left border-collapse text-xs">
                        <thead>
                            <tr className="bg-stone-50 border-b border-stone-200 text-stone-600 uppercase font-mono text-[10px]">
                                <th className="py-2.5 px-4">Reg No / Roll No</th>
                                <th className="py-2.5 px-4">Student Name</th>
                                <th className="py-2.5 px-4">Batch & Semester</th>
                                <th className="py-2.5 px-4">Section</th>
                                <th className="py-2.5 px-4">Status</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-stone-100">
                            {data.students.length === 0 ? (
                                <tr>
                                    <td colSpan={5} className="py-12 text-center text-stone-500">
                                        No students enrolled in this department yet.
                                    </td>
                                </tr>
                            ) : (
                                data.students.map((st) => (
                                    <tr key={st.id} className="hover:bg-stone-50/60">
                                        <td className="py-3 px-4 font-mono font-bold text-stone-900">
                                            {st.regNo}
                                            {st.rollNo ? ` (${st.rollNo})` : ""}
                                        </td>
                                        <td className="py-3 px-4 font-semibold text-stone-800">
                                            {st.fullName}
                                        </td>
                                        <td className="py-3 px-4 font-mono">
                                            {st.batchName} • Sem {st.semesterNumber}
                                        </td>
                                        <td className="py-3 px-4 font-mono">{st.section}</td>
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
            )}

            {/* Tab 4: Department Timetable */}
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
                                        const cellSlots = timetableGrid.get(`${day}-${p}`) || [];
                                        return (
                                            <td
                                                key={p}
                                                className="p-2 border-r border-stone-200 align-top min-w-[120px] space-y-1.5"
                                            >
                                                {cellSlots.length === 0 ? (
                                                    <span className="text-stone-300 font-mono text-[10px]">—</span>
                                                ) : (
                                                    cellSlots.map((sl) => (
                                                        <div
                                                            key={sl.id}
                                                            className="p-1.5 bg-teal-50/60 border border-teal-200 space-y-0.5"
                                                        >
                                                            <div className="font-mono font-bold text-[11px] text-teal-900">
                                                                {sl.courseCode} • Sem {sl.semesterNumber}-{sl.section}
                                                            </div>
                                                            <div className="text-[10px] text-stone-700 truncate">
                                                                {sl.facultyName}
                                                            </div>
                                                            {sl.roomCode && (
                                                                <div className="flex items-center gap-1 text-[10px] font-mono text-stone-500">
                                                                    <MapPin className="w-2.5 h-2.5" />
                                                                    <span>{sl.roomCode}</span>
                                                                </div>
                                                            )}
                                                        </div>
                                                    ))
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
