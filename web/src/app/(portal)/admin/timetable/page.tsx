"use client";

import { useEffect, useState, useMemo } from "react";
import { apiClient } from "@/lib/api-client";
import {
    Clock,
    Plus,
    Trash2,
    X,
    AlertCircle,
    CheckCircle2,
    MapPin,
    User,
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
    courseType: string;
}

interface StaffMember {
    id: string;
    fullName: string;
    role: string;
    departmentId: string | null;
}

interface TimetableSlot {
    id: string;
    departmentId: string;
    batchId: string;
    semesterId: string;
    section: string;
    dayOfWeek: "MON" | "TUE" | "WED" | "THU" | "FRI" | "SAT";
    periodNumber: number;
    courseId: string;
    facultyUserId: string | null;
    roomCode: string | null;
}

const DAYS: Array<{ key: "MON" | "TUE" | "WED" | "THU" | "FRI" | "SAT"; label: string }> = [
    { key: "MON", label: "Monday" },
    { key: "TUE", label: "Tuesday" },
    { key: "WED", label: "Wednesday" },
    { key: "THU", label: "Thursday" },
    { key: "FRI", label: "Friday" },
    { key: "SAT", label: "Saturday" },
];

const PERIODS = [1, 2, 3, 4, 5, 6, 7, 8];

export default function TimetableBuilderPage() {
    const [departments, setDepartments] = useState<Department[]>([]);
    const [batches, setBatches] = useState<Batch[]>([]);
    const [semesters, setSemesters] = useState<Semester[]>([]);
    const [courses, setCourses] = useState<Course[]>([]);
    const [staff, setStaff] = useState<StaffMember[]>([]);
    const [slots, setSlots] = useState<TimetableSlot[]>([]);

    const [selectedDeptId, setSelectedDeptId] = useState("");
    const [selectedBatchId, setSelectedBatchId] = useState("");
    const [selectedSemId, setSelectedSemId] = useState("");
    const [selectedSection, setSelectedSection] = useState("A");

    const [loading, setLoading] = useState(true);
    const [gridLoading, setGridLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [successMessage, setSuccessMessage] = useState<string | null>(null);

    // Slot Editor Modal
    const [editingCell, setEditingCell] = useState<{
        day: "MON" | "TUE" | "WED" | "THU" | "FRI" | "SAT";
        period: number;
        existing?: TimetableSlot;
    } | null>(null);
    const [slotForm, setSlotForm] = useState({
        courseId: "",
        facultyUserId: "",
        roomCode: "",
    });
    const [slotError, setSlotError] = useState<string | null>(null);
    const [saving, setSaving] = useState(false);

    useEffect(() => {
        const init = async () => {
            try {
                setLoading(true);
                const [deptRes, batchRes, semRes, courseRes, staffRes] = await Promise.all([
                    apiClient.get<Department[]>("/api/v1/admin/departments"),
                    apiClient.get<Batch[]>("/api/v1/admin/batches"),
                    apiClient.get<Semester[]>("/api/v1/admin/semesters"),
                    apiClient.get<Course[]>("/api/v1/admin/courses"),
                    apiClient.get<StaffMember[]>("/api/v1/admin/staff"),
                ]);
                const depts = deptRes.data || [];
                const bts = batchRes.data || [];
                const sems = semRes.data || [];
                setDepartments(depts);
                setBatches(bts);
                setSemesters(sems);
                setCourses(courseRes.data || []);
                setStaff(staffRes.data || []);

                const firstDept = depts[0]?.id || "";
                const firstBatch = bts[0]?.id || "";
                const firstSem = sems.find((s) => s.batchId === firstBatch)?.id || "";
                setSelectedDeptId(firstDept);
                setSelectedBatchId(firstBatch);
                setSelectedSemId(firstSem);
            } catch (err: any) {
                setError(err.message || "Failed to load timetable dependencies");
            } finally {
                setLoading(false);
            }
        };
        init();
    }, []);

    const batchSemesters = useMemo(
        () => semesters.filter((s) => s.batchId === selectedBatchId),
        [semesters, selectedBatchId]
    );

    const activeSemesterNumber = useMemo(
        () => semesters.find((s) => s.id === selectedSemId)?.semesterNumber ?? null,
        [semesters, selectedSemId]
    );

    const eligibleCourses = useMemo(() => {
        return courses.filter(
            (c) =>
                c.departmentId === selectedDeptId &&
                (activeSemesterNumber === null || c.semesterNumber === activeSemesterNumber)
        );
    }, [courses, selectedDeptId, activeSemesterNumber]);

    const facultyList = useMemo(
        () => staff.filter((s) => s.role === "FACULTY" || s.role === "HOD"),
        [staff]
    );

    const courseMap = useMemo(() => new Map(courses.map((c) => [c.id, c])), [courses]);
    const staffMap = useMemo(() => new Map(staff.map((s) => [s.id, s])), [staff]);

    const loadGrid = async () => {
        if (!selectedDeptId || !selectedBatchId || !selectedSemId) {
            setSlots([]);
            return;
        }
        try {
            setGridLoading(true);
            setError(null);
            const res = await apiClient.get<TimetableSlot[]>(
                `/api/v1/admin/timetable?departmentId=${selectedDeptId}&batchId=${selectedBatchId}&semesterId=${selectedSemId}&section=${encodeURIComponent(
                    selectedSection || "A"
                )}`
            );
            setSlots(res.data || []);
        } catch (err: any) {
            setError(err.message || "Failed to load timetable grid");
        } finally {
            setGridLoading(false);
        }
    };

    useEffect(() => {
        loadGrid();
    }, [selectedDeptId, selectedBatchId, selectedSemId, selectedSection]);

    const slotLookup = useMemo(() => {
        const map = new Map<string, TimetableSlot>();
        slots.forEach((s) => map.set(`${s.dayOfWeek}-${s.periodNumber}`, s));
        return map;
    }, [slots]);

    const openCellEditor = (
        day: "MON" | "TUE" | "WED" | "THU" | "FRI" | "SAT",
        period: number
    ) => {
        const existing = slotLookup.get(`${day}-${period}`);
        setEditingCell({ day, period, existing });
        setSlotForm({
            courseId: existing?.courseId || eligibleCourses[0]?.id || "",
            facultyUserId: existing?.facultyUserId || "",
            roomCode: existing?.roomCode || "",
        });
        setSlotError(null);
    };

    const handleSaveSlot = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!editingCell) return;
        setSaving(true);
        setSlotError(null);
        try {
            await apiClient.put("/api/v1/admin/timetable/slot", {
                departmentId: selectedDeptId,
                batchId: selectedBatchId,
                semesterId: selectedSemId,
                section: selectedSection.trim() || "A",
                dayOfWeek: editingCell.day,
                periodNumber: editingCell.period,
                courseId: slotForm.courseId,
                facultyUserId: slotForm.facultyUserId || null,
                roomCode: slotForm.roomCode.trim() || null,
            });
            setEditingCell(null);
            setSuccessMessage("Timetable slot saved.");
            setTimeout(() => setSuccessMessage(null), 3000);
            await loadGrid();
        } catch (err: any) {
            setSlotError(err.message || "Failed to save timetable slot");
        } finally {
            setSaving(false);
        }
    };

    const handleClearSlot = async () => {
        if (!editingCell?.existing) return;
        setSaving(true);
        try {
            await apiClient.delete(`/api/v1/admin/timetable/slot/${editingCell.existing.id}`);
            setEditingCell(null);
            setSuccessMessage("Timetable slot cleared.");
            setTimeout(() => setSuccessMessage(null), 3000);
            await loadGrid();
        } catch (err: any) {
            setSlotError(err.message || "Failed to clear slot");
        } finally {
            setSaving(false);
        }
    };

    return (
        <div className="p-4 sm:p-6 w-full space-y-6">
            <div className="border-b border-stone-200 pb-5">
                <h1 className="text-xl font-bold tracking-tight text-stone-900">
                    Hour-by-Hour Timetable Builder
                </h1>
                <p className="text-xs text-stone-500 mt-1">
                    Configure Monday–Saturday periods (1–8) mapped to courses, faculty, and classrooms with automatic faculty conflict detection.
                </p>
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

            {/* Context Selector */}
            <div className="grid grid-cols-1 sm:grid-cols-4 gap-3 bg-white p-3 border border-stone-200 rounded-xl">
                <div>
                    <label className="block text-[10px] font-mono uppercase text-stone-500 mb-1">
                        Department
                    </label>
                    <select
                        value={selectedDeptId}
                        onChange={(e) => setSelectedDeptId(e.target.value)}
                        className="w-full px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl"
                    >
                        {departments.map((d) => (
                            <option key={d.id} value={d.id}>
                                {d.code} - {d.name}
                            </option>
                        ))}
                    </select>
                </div>
                <div>
                    <label className="block text-[10px] font-mono uppercase text-stone-500 mb-1">
                        Batch
                    </label>
                    <select
                        value={selectedBatchId}
                        onChange={(e) => {
                            const bId = e.target.value;
                            setSelectedBatchId(bId);
                            const firstSem = semesters.find((s) => s.batchId === bId)?.id || "";
                            setSelectedSemId(firstSem);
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
                        value={selectedSemId}
                        onChange={(e) => setSelectedSemId(e.target.value)}
                        className="w-full px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl"
                    >
                        {batchSemesters.map((s) => (
                            <option key={s.id} value={s.id}>
                                Semester {s.semesterNumber}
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
                        value={selectedSection}
                        onChange={(e) => setSelectedSection(e.target.value.toUpperCase())}
                        className="w-full px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl font-mono"
                    />
                </div>
            </div>

            {/* Timetable Matrix */}
            <div className="border border-stone-200 bg-white rounded-xl overflow-x-auto">
                {loading || gridLoading ? (
                    <div className="py-16 text-center text-xs text-stone-500">Loading timetable grid...</div>
                ) : !selectedDeptId || !selectedSemId ? (
                    <div className="py-16 text-center text-xs text-stone-500">
                        Select a Department, Batch, and Semester to configure timetable slots.
                    </div>
                ) : (
                    <table className="w-full border-collapse text-xs min-w-[900px]">
                        <thead>
                            <tr className="bg-stone-50 border-b border-stone-200 text-stone-600 font-mono text-[10px] uppercase">
                                <th className="py-2.5 px-3 border-r border-stone-200 w-24 text-left">
                                    Day / Hour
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
                                <tr key={day.key}>
                                    <td className="py-3 px-3 border-r border-stone-200 bg-stone-50/70 font-bold text-stone-800">
                                        <div>{day.key}</div>
                                        <div className="text-[10px] font-normal text-stone-500">{day.label}</div>
                                    </td>
                                    {PERIODS.map((period) => {
                                        const slot = slotLookup.get(`${day.key}-${period}`);
                                        const course = slot ? courseMap.get(slot.courseId) : null;
                                        const faculty = slot?.facultyUserId
                                            ? staffMap.get(slot.facultyUserId)
                                            : null;

                                        return (
                                            <td
                                                key={period}
                                                className={`p-0 border-r border-stone-200 align-top min-w-[110px] h-20 ${slot
                                                        ? "bg-teal-50/40 hover:bg-teal-50"
                                                        : "hover:bg-stone-50"
                                                    }`}
                                            >
                                                <button
                                                    type="button"
                                                    onClick={() => openCellEditor(day.key, period)}
                                                    aria-label={`${day.key} Period ${period} timetable slot`}
                                                    className="w-full h-full min-h-[80px] p-2 text-left cursor-pointer transition-colors block"
                                                >
                                                    {slot && course ? (
                                                        <div className="space-y-1">
                                                            <div className="font-mono font-bold text-[11px] text-teal-900">
                                                                {course.courseCode}
                                                            </div>
                                                            <div className="text-[11px] text-stone-700 line-clamp-1">
                                                                {course.courseName}
                                                            </div>
                                                            {faculty && (
                                                                <div className="flex items-center gap-1 text-[10px] text-stone-600">
                                                                    <User className="w-2.5 h-2.5 shrink-0" />
                                                                    <span className="truncate">{faculty.fullName}</span>
                                                                </div>
                                                            )}
                                                            {slot.roomCode && (
                                                                <div className="flex items-center gap-1 text-[10px] font-mono text-stone-500">
                                                                    <MapPin className="w-2.5 h-2.5 shrink-0" />
                                                                    <span>{slot.roomCode}</span>
                                                                </div>
                                                            )}
                                                        </div>
                                                    ) : (
                                                        <div className="h-full flex items-center justify-center text-stone-300 hover:text-teal-600">
                                                            <Plus className="w-4 h-4" />
                                                        </div>
                                                    )}
                                                </button>
                                            </td>
                                        );
                                    })}
                                </tr>
                            ))}
                        </tbody>
                    </table>
                )}
            </div>

            {/* Slot Editor Modal */}
            {editingCell && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 w-full max-w-md shadow-xl rounded-xl p-5 space-y-4 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <h2 className="text-sm font-bold text-stone-900 flex items-center gap-2">
                                <Clock className="w-4 h-4 text-teal-600" />
                                <span>
                                    {editingCell.day} — Period {editingCell.period} (Sec {selectedSection})
                                </span>
                            </h2>
                            <button onClick={() => setEditingCell(null)} className="text-stone-400">
                                <X className="w-4 h-4" />
                            </button>
                        </div>

                        {slotError && (
                            <div className="p-2.5 bg-rose-50 border border-rose-200 text-rose-800 text-xs rounded-xl">
                                {slotError}
                            </div>
                        )}

                        <form onSubmit={handleSaveSlot} className="space-y-3 text-xs">
                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">Course *</label>
                                <select
                                    required
                                    value={slotForm.courseId}
                                    onChange={(e) => setSlotForm({ ...slotForm, courseId: e.target.value })}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                >
                                    <option value="">Select course...</option>
                                    {eligibleCourses.map((c) => (
                                        <option key={c.id} value={c.id}>
                                            {c.courseCode} - {c.courseName} ({c.courseType})
                                        </option>
                                    ))}
                                </select>
                            </div>

                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">
                                    Assigned Faculty
                                </label>
                                <select
                                    value={slotForm.facultyUserId}
                                    onChange={(e) =>
                                        setSlotForm({ ...slotForm, facultyUserId: e.target.value })
                                    }
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                >
                                    <option value="">Unassigned</option>
                                    {facultyList.map((f) => (
                                        <option key={f.id} value={f.id}>
                                            {f.fullName} ({f.role})
                                        </option>
                                    ))}
                                </select>
                            </div>

                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">Room / Lab Code</label>
                                <input
                                    type="text"
                                    maxLength={30}
                                    value={slotForm.roomCode}
                                    onChange={(e) => setSlotForm({ ...slotForm, roomCode: e.target.value })}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl font-mono"
                                />
                            </div>

                            <div className="flex items-center justify-between pt-3 border-t border-stone-200">
                                {editingCell.existing ? (
                                    <button
                                        type="button"
                                        onClick={handleClearSlot}
                                        disabled={saving}
                                        className="inline-flex items-center gap-1 px-3 py-1.5 border border-rose-300 text-rose-700 hover:bg-rose-50 font-semibold rounded-xl"
                                    >
                                        <Trash2 className="w-3.5 h-3.5" />
                                        <span>Clear Slot</span>
                                    </button>
                                ) : (
                                    <span />
                                )}
                                <div className="flex gap-2">
                                    <button
                                        type="button"
                                        onClick={() => setEditingCell(null)}
                                        className="px-3 py-1.5 border border-stone-300 text-stone-700 font-semibold rounded-xl"
                                    >
                                        Cancel
                                    </button>
                                    <button
                                        type="submit"
                                        disabled={saving || !slotForm.courseId}
                                        className="px-4 py-1.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white font-semibold rounded-xl disabled:opacity-50"
                                    >
                                        {saving ? "Saving..." : "Save Slot"}
                                    </button>
                                </div>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
}