"use client";

import { useEffect, useState, useMemo } from "react";
import { apiClient } from "@/lib/api-client";
import {
    BookOpen,
    Plus,
    Trash2,
    Users,
    X,
    CheckCircle2,
    AlertCircle,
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
    credits: number;
    courseType: "CORE" | "LAB" | "ELECTIVE";
}

interface Student {
    id: string;
    regNo: string;
    fullName: string;
    departmentId: string;
    currentSemesterId: string;
}

export default function CoursesAndElectivesPage() {
    const [courses, setCourses] = useState<Course[]>([]);
    const [departments, setDepartments] = useState<Department[]>([]);
    const [batches, setBatches] = useState<Batch[]>([]);
    const [semesters, setSemesters] = useState<Semester[]>([]);
    const [students, setStudents] = useState<Student[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [successMessage, setSuccessMessage] = useState<string | null>(null);

    const [deptFilter, setDeptFilter] = useState("ALL");
    const [semFilter, setSemFilter] = useState("ALL");

    // Create Course Modal
    const [isCreateOpen, setIsCreateOpen] = useState(false);
    const [formData, setFormData] = useState({
        departmentId: "",
        semesterNumber: 1,
        courseCode: "",
        courseName: "",
        credits: "3.0",
        courseType: "CORE" as "CORE" | "LAB" | "ELECTIVE",
    });
    const [submitting, setSubmitting] = useState(false);

    // Elective Allocation Modal
    const [allocCourse, setAllocCourse] = useState<Course | null>(null);
    const [allocSemesterId, setAllocSemesterId] = useState("");
    const [selectedStudentIds, setSelectedStudentIds] = useState<Set<string>>(new Set());
    const [allocSaving, setAllocSaving] = useState(false);

    const loadData = async () => {
        try {
            setLoading(true);
            const [courseRes, deptRes, batchRes, semRes, studRes] = await Promise.all([
                apiClient.get<Course[]>("/api/v1/admin/courses"),
                apiClient.get<Department[]>("/api/v1/admin/departments"),
                apiClient.get<Batch[]>("/api/v1/admin/batches"),
                apiClient.get<Semester[]>("/api/v1/admin/semesters"),
                apiClient.get<Student[]>("/api/v1/admin/students"),
            ]);
            setCourses(courseRes.data || []);
            setDepartments(deptRes.data || []);
            setBatches(batchRes.data || []);
            setSemesters(semRes.data || []);
            setStudents(studRes.data || []);
        } catch (err: any) {
            setError(err.message || "Failed to load courses");
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        loadData();
    }, []);

    const deptMap = useMemo(() => new Map(departments.map((d) => [d.id, d])), [departments]);
    const batchMap = useMemo(() => new Map(batches.map((b) => [b.id, b])), [batches]);

    const filteredCourses = useMemo(() => {
        return courses.filter((c) => {
            const matchDept = deptFilter === "ALL" || c.departmentId === deptFilter;
            const matchSem = semFilter === "ALL" || String(c.semesterNumber) === semFilter;
            return matchDept && matchSem;
        });
    }, [courses, deptFilter, semFilter]);

    const handleCreateCourse = async (e: React.FormEvent) => {
        e.preventDefault();
        setSubmitting(true);
        setError(null);
        try {
            await apiClient.post("/api/v1/admin/courses", {
                departmentId: formData.departmentId,
                semesterNumber: Number(formData.semesterNumber),
                courseCode: formData.courseCode.trim(),
                courseName: formData.courseName.trim(),
                credits: Number(formData.credits),
                courseType: formData.courseType,
            });
            setIsCreateOpen(false);
            setSuccessMessage("Course created successfully.");
            setTimeout(() => setSuccessMessage(null), 4000);
            await loadData();
        } catch (err: any) {
            setError(err.message || "Failed to create course");
        } finally {
            setSubmitting(false);
        }
    };

    const handleDeleteCourse = async (id: string) => {
        try {
            await apiClient.delete(`/api/v1/admin/courses/${id}`);
            await loadData();
        } catch (err: any) {
            setError(err.message || "Failed to delete course");
        }
    };

    const openAllocationModal = async (course: Course) => {
        setAllocCourse(course);
        const matchingSem = semesters.find((s) => s.semesterNumber === course.semesterNumber);
        const semId = matchingSem?.id || semesters[0]?.id || "";
        setAllocSemesterId(semId);
        if (semId) {
            try {
                const res = await apiClient.get<{ studentIds: string[] }>(
                    `/api/v1/admin/courses/${course.id}/allocations?semesterId=${semId}`
                );
                setSelectedStudentIds(new Set(res.data?.studentIds || []));
            } catch {
                setSelectedStudentIds(new Set());
            }
        }
    };

    const handleSemesterChangeForAllocation = async (semId: string) => {
        setAllocSemesterId(semId);
        if (!allocCourse || !semId) return;
        try {
            const res = await apiClient.get<{ studentIds: string[] }>(
                `/api/v1/admin/courses/${allocCourse.id}/allocations?semesterId=${semId}`
            );
            setSelectedStudentIds(new Set(res.data?.studentIds || []));
        } catch {
            setSelectedStudentIds(new Set());
        }
    };

    const eligibleStudents = useMemo(() => {
        if (!allocCourse) return [];
        return students.filter(
            (s) =>
                s.departmentId === allocCourse.departmentId &&
                (!allocSemesterId || s.currentSemesterId === allocSemesterId)
        );
    }, [students, allocCourse, allocSemesterId]);

    const toggleStudent = (id: string) => {
        setSelectedStudentIds((prev) => {
            const next = new Set(prev);
            if (next.has(id)) next.delete(id);
            else next.add(id);
            return next;
        });
    };

    const saveElectiveAllocations = async () => {
        if (!allocCourse || !allocSemesterId) return;
        setAllocSaving(true);
        try {
            await apiClient.post(`/api/v1/admin/courses/${allocCourse.id}/allocations`, {
                semesterId: allocSemesterId,
                studentIds: Array.from(selectedStudentIds),
            });
            setAllocCourse(null);
            setSuccessMessage("Elective allocations saved.");
            setTimeout(() => setSuccessMessage(null), 4000);
        } catch (err: any) {
            setError(err.message || "Failed to save elective allocations");
        } finally {
            setAllocSaving(false);
        }
    };

    return (
        <div className="p-4 sm:p-6 w-full space-y-6">
            <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 border-b border-stone-200 pb-5">
                <div>
                    <h1 className="text-xl font-bold tracking-tight text-stone-900">
                        Courses & Elective Allocation
                    </h1>
                    <p className="text-xs text-stone-500 mt-1">
                        Manage semester curriculum courses and assign elective enrollments to students.
                    </p>
                </div>
                <button
                    onClick={() => {
                        setFormData({
                            departmentId: departments[0]?.id || "",
                            semesterNumber: 1,
                            courseCode: "",
                            courseName: "",
                            credits: "3.0",
                            courseType: "CORE",
                        });
                        setIsCreateOpen(true);
                    }}
                    className="inline-flex items-center gap-2 px-4 py-2 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold rounded-xl shadow-xs"
                >
                    <Plus className="w-4 h-4" />
                    <span>Add Course</span>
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
                    value={deptFilter}
                    onChange={(e) => setDeptFilter(e.target.value)}
                    className="px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl"
                >
                    <option value="ALL">All Departments</option>
                    {departments.map((d) => (
                        <option key={d.id} value={d.id}>
                            {d.code} - {d.name}
                        </option>
                    ))}
                </select>
                <select
                    value={semFilter}
                    onChange={(e) => setSemFilter(e.target.value)}
                    className="px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl"
                >
                    <option value="ALL">All Semesters</option>
                    {[1, 2, 3, 4, 5, 6, 7, 8].map((n) => (
                        <option key={n} value={String(n)}>
                            Semester {n}
                        </option>
                    ))}
                </select>
            </div>

            {/* Courses Table */}
            <div className="border border-stone-200 bg-white rounded-xl overflow-x-auto">
                {loading ? (
                    <div className="py-16 text-center text-xs text-stone-500">Loading courses...</div>
                ) : filteredCourses.length === 0 ? (
                    <div className="py-16 text-center text-stone-500 space-y-2">
                        <BookOpen className="w-8 h-8 mx-auto text-stone-400 stroke-1" />
                        <p className="text-xs font-semibold text-stone-700">No courses configured.</p>
                    </div>
                ) : (
                    <table className="w-full text-left border-collapse text-xs">
                        <thead>
                            <tr className="bg-stone-50 border-b border-stone-200 text-stone-600 uppercase font-mono text-[10px]">
                                <th className="py-2.5 px-4">Code</th>
                                <th className="py-2.5 px-4">Course Name</th>
                                <th className="py-2.5 px-4">Department</th>
                                <th className="py-2.5 px-4">Sem</th>
                                <th className="py-2.5 px-4">Credits</th>
                                <th className="py-2.5 px-4">Type</th>
                                <th className="py-2.5 px-4 text-right">Actions</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-stone-100">
                            {filteredCourses.map((c) => {
                                const dept = deptMap.get(c.departmentId);
                                return (
                                    <tr key={c.id} className="hover:bg-stone-50/60">
                                        <td className="py-3 px-4 font-mono font-bold text-stone-900">
                                            {c.courseCode}
                                        </td>
                                        <td className="py-3 px-4 font-semibold text-stone-800">{c.courseName}</td>
                                        <td className="py-3 px-4 text-stone-600">{dept?.code || "—"}</td>
                                        <td className="py-3 px-4 font-mono">Sem {c.semesterNumber}</td>
                                        <td className="py-3 px-4 font-mono">{c.credits}</td>
                                        <td className="py-3 px-4">
                                            <span
                                                className={`px-2 py-0.5 text-[10px] font-mono font-semibold border rounded-xl ${c.courseType === "ELECTIVE"
                                                        ? "bg-teal-50 text-teal-700 border-teal-100"
                                                        : c.courseType === "LAB"
                                                            ? "bg-stone-50 text-stone-800 border-stone-300"
                                                            : "bg-stone-50 text-stone-700 border-stone-300"
                                                    }`}
                                            >
                                                {c.courseType}
                                            </span>
                                        </td>
                                        <td className="py-3 px-4 text-right space-x-2">
                                            {c.courseType === "ELECTIVE" && (
                                                <button
                                                    onClick={() => openAllocationModal(c)}
                                                    className="inline-flex items-center gap-1 px-2 py-1 bg-teal-50 border border-teal-100 text-teal-700 hover:bg-teal-100 text-[11px] font-semibold rounded-xl"
                                                >
                                                    <Users className="w-3 h-3" />
                                                    <span>Allocate</span>
                                                </button>
                                            )}
                                            <button
                                                onClick={() => handleDeleteCourse(c.id)}
                                                className="p-1 text-stone-400 hover:text-rose-700"
                                                title="Delete course"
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

            {/* Create Course Modal */}
            {isCreateOpen && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 w-full max-w-md shadow-xl rounded-xl p-5 space-y-4 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <h2 className="text-sm font-bold text-stone-900">Add Course</h2>
                            <button onClick={() => setIsCreateOpen(false)} className="text-stone-400">
                                <X className="w-4 h-4" />
                            </button>
                        </div>
                        <form onSubmit={handleCreateCourse} className="space-y-3 text-xs">
                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">Department *</label>
                                <select
                                    required
                                    value={formData.departmentId}
                                    onChange={(e) => setFormData({ ...formData, departmentId: e.target.value })}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                >
                                    {departments.map((d) => (
                                        <option key={d.id} value={d.id}>
                                            {d.code} - {d.name}
                                        </option>
                                    ))}
                                </select>
                            </div>
                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Course Code *</label>
                                    <input
                                        type="text"
                                        required
                                        value={formData.courseCode}
                                        onChange={(e) => setFormData({ ...formData, courseCode: e.target.value })}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                    />
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Semester (1-12) *</label>
                                    <input
                                        type="number"
                                        min={1}
                                        max={12}
                                        required
                                        value={formData.semesterNumber}
                                        onChange={(e) =>
                                            setFormData({ ...formData, semesterNumber: Number(e.target.value) })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                    />
                                </div>
                            </div>
                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">Course Name *</label>
                                <input
                                    type="text"
                                    required
                                    value={formData.courseName}
                                    onChange={(e) => setFormData({ ...formData, courseName: e.target.value })}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                />
                            </div>
                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Credits *</label>
                                    <input
                                        type="number"
                                        step="0.5"
                                        min="0"
                                        required
                                        value={formData.credits}
                                        onChange={(e) => setFormData({ ...formData, credits: e.target.value })}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                    />
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Type *</label>
                                    <select
                                        value={formData.courseType}
                                        onChange={(e) =>
                                            setFormData({ ...formData, courseType: e.target.value as any })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                    >
                                        <option value="CORE">CORE</option>
                                        <option value="LAB">LAB</option>
                                        <option value="ELECTIVE">ELECTIVE</option>
                                    </select>
                                </div>
                            </div>
                            <div className="flex justify-end gap-2 pt-3 border-t border-stone-200">
                                <button
                                    type="button"
                                    onClick={() => setIsCreateOpen(false)}
                                    className="px-3 py-1.5 border border-stone-300 text-stone-700 font-semibold rounded-xl"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    disabled={submitting}
                                    className="px-4 py-1.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white font-semibold rounded-xl disabled:opacity-50"
                                >
                                    {submitting ? "Saving..." : "Save Course"}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* Elective Allocation Modal */}
            {allocCourse && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 w-full max-w-lg shadow-xl rounded-xl p-5 space-y-4 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <h2 className="text-sm font-bold text-stone-900">
                                Allocate Elective: {allocCourse.courseCode} - {allocCourse.courseName}
                            </h2>
                            <button onClick={() => setAllocCourse(null)} className="text-stone-400">
                                <X className="w-4 h-4" />
                            </button>
                        </div>

                        <div className="text-xs space-y-3">
                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">
                                    Target Batch & Semester
                                </label>
                                <select
                                    value={allocSemesterId}
                                    onChange={(e) => handleSemesterChangeForAllocation(e.target.value)}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                >
                                    {semesters.map((s) => (
                                        <option key={s.id} value={s.id}>
                                            {batchMap.get(s.batchId)?.name || "Batch"} - Semester {s.semesterNumber}
                                        </option>
                                    ))}
                                </select>
                            </div>

                            <div className="border border-stone-200 max-h-64 overflow-y-auto divide-y divide-stone-100">
                                {eligibleStudents.length === 0 ? (
                                    <div className="p-4 text-center text-stone-500">
                                        No students found in this department and semester.
                                    </div>
                                ) : (
                                    eligibleStudents.map((s) => (
                                        <label
                                            key={s.id}
                                            className="flex items-center gap-3 p-2.5 hover:bg-stone-50 cursor-pointer"
                                        >
                                            <input
                                                type="checkbox"
                                                checked={selectedStudentIds.has(s.id)}
                                                onChange={() => toggleStudent(s.id)}
                                                className="rounded-xl border-stone-300 text-teal-600"
                                            />
                                            <span className="font-mono font-bold text-stone-800">{s.regNo}</span>
                                            <span className="text-stone-700">{s.fullName}</span>
                                        </label>
                                    ))
                                )}
                            </div>

                            <div className="flex justify-between items-center pt-3 border-t border-stone-200">
                                <span className="text-stone-600 font-semibold">
                                    Selected: {selectedStudentIds.size} student(s)
                                </span>
                                <div className="flex gap-2">
                                    <button
                                        type="button"
                                        onClick={() => setAllocCourse(null)}
                                        className="px-3 py-1.5 border border-stone-300 text-stone-700 font-semibold rounded-xl"
                                    >
                                        Cancel
                                    </button>
                                    <button
                                        type="button"
                                        onClick={saveElectiveAllocations}
                                        disabled={allocSaving}
                                        className="px-4 py-1.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white font-semibold rounded-xl disabled:opacity-50"
                                    >
                                        {allocSaving ? "Saving..." : "Save Allocations"}
                                    </button>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
}