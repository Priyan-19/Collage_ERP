"use client";

import { useEffect, useState, useMemo, useRef } from "react";
import { apiClient } from "@/lib/api-client";
import { useAuthStore } from "@/stores/auth-store";
import {
    GraduationCap,
    Plus,
    Upload,
    Download,
    Search,
    Edit2,
    Trash2,
    X,
    AlertCircle,
    CheckCircle2,
    Phone,
    FileSpreadsheet,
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

interface FacultyOption {
    id: string;
    fullName: string;
    departmentId: string | null;
}

interface Student {
    id: string;
    regNo: string;
    rollNo: string | null;
    fullName: string;
    departmentId: string;
    batchId: string;
    currentSemesterId: string;
    section: string;
    mentorUserId: string | null;
    accessStatus: "ACTIVE" | "RESTRICTED";
    restrictionReason: string | null;
    parentPhone: string | null;
    bloodGroup?: string | null;
    schoolingDetails?: string | null;
    previousSemDetails?: string | null;
    extracurricularActivities?: string | null;
    dateOfBirth?: string | null;
    gender?: string | null;
    studentPhone?: string | null;
    studentEmail?: string | null;
    address?: string | null;
    emergencyContact?: string | null;
}

interface ImportRowError {
    rowNumber: number;
    regNo: string;
    message: string;
}

interface BulkImportReport {
    totalRows: number;
    importedCount: number;
    skippedCount: number;
    durationMs: number;
    errors: ImportRowError[];
}

export default function StudentsRegistryPage() {
    const user = useAuthStore((s) => s.user);
    const isCollegeAdmin = user?.role === "COLLEGE_ADMIN";
    const [students, setStudents] = useState<Student[]>([]);
    const [departments, setDepartments] = useState<Department[]>([]);
    const [batches, setBatches] = useState<Batch[]>([]);
    const [semesters, setSemesters] = useState<Semester[]>([]);
    const [facultyList, setFacultyList] = useState<FacultyOption[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [successMessage, setSuccessMessage] = useState<string | null>(null);

    // Filters
    const [searchQuery, setSearchQuery] = useState("");
    const [deptFilter, setDeptFilter] = useState("ALL");
    const [batchFilter, setBatchFilter] = useState("ALL");
    const [statusFilter, setStatusFilter] = useState("ALL");

    // Modals
    const [isCreateOpen, setIsCreateOpen] = useState(false);
    const [isEditOpen, setIsEditOpen] = useState(false);
    const [isDeleteOpen, setIsDeleteOpen] = useState(false);
    const [isImportOpen, setIsImportOpen] = useState(false);
    const [activeStudent, setActiveStudent] = useState<Student | null>(null);

    // Single Student Form
    const [formData, setFormData] = useState({
        regNo: "",
        rollNo: "",
        fullName: "",
        departmentId: "",
        batchId: "",
        currentSemesterId: "",
        section: "A",
        mentorUserId: "",
        parentPhone: "",
        parentName: "",
        parentEmail: "",
        relationship: "GUARDIAN",
        accessStatus: "ACTIVE" as "ACTIVE" | "RESTRICTED",
        restrictionReason: "",
        bloodGroup: "",
        schoolingDetails: "",
        previousSemDetails: "",
        extracurricularActivities: "",
        dateOfBirth: "",
        gender: "",
        studentPhone: "",
        studentEmail: "",
        address: "",
        emergencyContact: "",
    });
    const [formSubmitting, setFormSubmitting] = useState(false);
    const [formError, setFormError] = useState<string | null>(null);

    // Bulk Import State
    const fileInputRef = useRef<HTMLInputElement | null>(null);
    const [selectedFile, setSelectedFile] = useState<File | null>(null);
    const [importing, setImporting] = useState(false);
    const [importReport, setImportReport] = useState<BulkImportReport | null>(null);
    const [importError, setImportError] = useState<string | null>(null);

    const loadData = async () => {
        try {
            setLoading(true);
            setError(null);
            const [studRes, deptRes, batchRes, semRes, staffRes] = await Promise.allSettled([
                apiClient.get<Student[]>("/api/v1/admin/students"),
                apiClient.get<Department[]>("/api/v1/admin/departments"),
                apiClient.get<Batch[]>("/api/v1/admin/batches"),
                apiClient.get<Semester[]>("/api/v1/admin/semesters"),
                isCollegeAdmin
                    ? apiClient.get<FacultyOption[]>("/api/v1/admin/staff?role=FACULTY")
                    : Promise.resolve({ data: [] as FacultyOption[] }),
            ]);
            if (studRes.status === "fulfilled") setStudents(studRes.value.data || []);
            if (deptRes.status === "fulfilled") setDepartments(deptRes.value.data || []);
            if (batchRes.status === "fulfilled") setBatches(batchRes.value.data || []);
            if (semRes.status === "fulfilled") setSemesters(semRes.value.data || []);
            if (staffRes.status === "fulfilled") setFacultyList(staffRes.value.data || []);
        } catch (err: any) {
            setError(err.message || "Failed to load student registry");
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

    const availableSemestersForForm = useMemo(
        () => semesters.filter((s) => s.batchId === formData.batchId),
        [semesters, formData.batchId]
    );

    const filteredStudents = useMemo(() => {
        const q = searchQuery.trim().toLowerCase();
        return students.filter((s) => {
            const matchesSearch =
                !q ||
                s.regNo.toLowerCase().includes(q) ||
                (s.rollNo && s.rollNo.toLowerCase().includes(q)) ||
                s.fullName.toLowerCase().includes(q) ||
                (s.parentPhone && s.parentPhone.toLowerCase().includes(q));
            const matchesDept = deptFilter === "ALL" || s.departmentId === deptFilter;
            const matchesBatch = batchFilter === "ALL" || s.batchId === batchFilter;
            const matchesStatus = statusFilter === "ALL" || s.accessStatus === statusFilter;
            return matchesSearch && matchesDept && matchesBatch && matchesStatus;
        });
    }, [students, searchQuery, deptFilter, batchFilter, statusFilter]);

    const openCreateModal = () => {
        const firstBatchId = batches[0]?.id || "";
        const firstSemId = semesters.find((s) => s.batchId === firstBatchId)?.id || "";
        setFormData({
            regNo: "",
            rollNo: "",
            fullName: "",
            departmentId: departments[0]?.id || "",
            batchId: firstBatchId,
            currentSemesterId: firstSemId,
            section: "A",
            mentorUserId: "",
            parentPhone: "",
            parentName: "",
            parentEmail: "",
            relationship: "GUARDIAN",
            accessStatus: "ACTIVE",
            restrictionReason: "",
            bloodGroup: "",
            schoolingDetails: "",
            previousSemDetails: "",
            extracurricularActivities: "",
            dateOfBirth: "",
            gender: "",
            studentPhone: "",
            studentEmail: "",
            address: "",
            emergencyContact: "",
        });
        setFormError(null);
        setIsCreateOpen(true);
    };

    const openEditModal = (s: Student) => {
        setActiveStudent(s);
        setFormData({
            regNo: s.regNo,
            rollNo: s.rollNo || "",
            fullName: s.fullName,
            departmentId: s.departmentId,
            batchId: s.batchId,
            currentSemesterId: s.currentSemesterId,
            section: s.section,
            mentorUserId: s.mentorUserId || "",
            parentPhone: s.parentPhone || "",
            parentName: "",
            parentEmail: "",
            relationship: "GUARDIAN",
            accessStatus: s.accessStatus,
            restrictionReason: s.restrictionReason || "",
            bloodGroup: s.bloodGroup || "",
            schoolingDetails: s.schoolingDetails || "",
            previousSemDetails: s.previousSemDetails || "",
            extracurricularActivities: s.extracurricularActivities || "",
            dateOfBirth: s.dateOfBirth || "",
            gender: s.gender || "",
            studentPhone: s.studentPhone || "",
            studentEmail: s.studentEmail || "",
            address: s.address || "",
            emergencyContact: s.emergencyContact || "",
        });
        setFormError(null);
        setIsEditOpen(true);
    };

    const handleCreateSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setFormError(null);
        setFormSubmitting(true);
        try {
            await apiClient.post("/api/v1/admin/students", {
                regNo: formData.regNo.trim(),
                rollNo: formData.rollNo.trim() || null,
                fullName: formData.fullName.trim(),
                departmentId: formData.departmentId,
                batchId: formData.batchId,
                currentSemesterId: formData.currentSemesterId,
                section: formData.section.trim() || "A",
                mentorUserId: formData.mentorUserId || null,
                parentPhone: formData.parentPhone.trim() || null,
                parentName: formData.parentName.trim() || null,
                parentEmail: formData.parentEmail.trim() || null,
                relationship: formData.relationship,
                bloodGroup: formData.bloodGroup.trim() || null,
                schoolingDetails: formData.schoolingDetails.trim() || null,
                previousSemDetails: formData.previousSemDetails.trim() || null,
                extracurricularActivities: formData.extracurricularActivities.trim() || null,
                dateOfBirth: formData.dateOfBirth.trim() || null,
                gender: formData.gender.trim() || null,
                studentPhone: formData.studentPhone.trim() || null,
                studentEmail: formData.studentEmail.trim() || null,
                address: formData.address.trim() || null,
                emergencyContact: formData.emergencyContact.trim() || null,
            });
            setIsCreateOpen(false);
            setSuccessMessage("Student registered successfully.");
            setTimeout(() => setSuccessMessage(null), 4000);
            await loadData();
        } catch (err: any) {
            setFormError(err.message || "Failed to register student");
        } finally {
            setFormSubmitting(false);
        }
    };

    const handleEditSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!activeStudent) return;
        setFormError(null);
        setFormSubmitting(true);
        try {
            await apiClient.put(`/api/v1/admin/students/${activeStudent.id}`, {
                regNo: formData.regNo.trim(),
                rollNo: formData.rollNo.trim() || null,
                fullName: formData.fullName.trim(),
                departmentId: formData.departmentId,
                batchId: formData.batchId,
                currentSemesterId: formData.currentSemesterId,
                section: formData.section.trim() || "A",
                mentorUserId: formData.mentorUserId || null,
                accessStatus: formData.accessStatus,
                restrictionReason:
                    formData.accessStatus === "RESTRICTED" ? formData.restrictionReason.trim() : null,
                bloodGroup: formData.bloodGroup.trim() || null,
                schoolingDetails: formData.schoolingDetails.trim() || null,
                previousSemDetails: formData.previousSemDetails.trim() || null,
                extracurricularActivities: formData.extracurricularActivities.trim() || null,
                dateOfBirth: formData.dateOfBirth.trim() || null,
                gender: formData.gender.trim() || null,
                studentPhone: formData.studentPhone.trim() || null,
                studentEmail: formData.studentEmail.trim() || null,
                address: formData.address.trim() || null,
                emergencyContact: formData.emergencyContact.trim() || null,
            });
            setIsEditOpen(false);
            setSuccessMessage("Student record updated.");
            setTimeout(() => setSuccessMessage(null), 4000);
            await loadData();
        } catch (err: any) {
            setFormError(err.message || "Failed to update student");
        } finally {
            setFormSubmitting(false);
        }
    };

    const handleDeleteSubmit = async () => {
        if (!activeStudent) return;
        setFormSubmitting(true);
        try {
            await apiClient.delete(`/api/v1/admin/students/${activeStudent.id}`);
            setIsDeleteOpen(false);
            setSuccessMessage("Student record deleted.");
            setTimeout(() => setSuccessMessage(null), 4000);
            await loadData();
        } catch (err: any) {
            alert(err.message || "Failed to delete student");
        } finally {
            setFormSubmitting(false);
        }
    };

    const downloadCsvTemplate = () => {
        const headers = "RegNo,RollNo,Name,Dept,Batch,Sem,Section,ParentPhone,Email\n";
        const blob = new Blob([headers], { type: "text/csv;charset=utf-8;" });
        const url = URL.createObjectURL(blob);
        const a = document.createElement("a");
        a.href = url;
        a.download = "students_import_template.csv";
        a.click();
        URL.revokeObjectURL(url);
    };

    const handleBulkImport = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!selectedFile) return;
        setImporting(true);
        setImportError(null);
        setImportReport(null);
        try {
            const payload = new FormData();
            payload.append("file", selectedFile);
            const res = await apiClient.post<BulkImportReport>("/api/v1/admin/students/import", payload);
            setImportReport(res.data);
            await loadData();
        } catch (err: any) {
            setImportError(err.message || "Bulk import failed");
        } finally {
            setImporting(false);
        }
    };

    return (
        <div className="p-4 sm:p-6 w-full space-y-6">
            {/* Header */}
            <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 border-b border-stone-200 pb-5">
                <div>
                    <h1 className="text-xl font-bold tracking-tight text-stone-900">Student Registry</h1>
                    <p className="text-xs text-stone-500 mt-1">
                        Manage enrolled students, parent mobile linkages, and bulk Excel/CSV onboarding.
                    </p>
                </div>
                {isCollegeAdmin && (
                    <div className="flex items-center gap-2 shrink-0">
                        <button
                            onClick={() => {
                                setSelectedFile(null);
                                setImportReport(null);
                                setImportError(null);
                                setIsImportOpen(true);
                            }}
                            className="inline-flex items-center gap-2 px-3.5 py-2 bg-white border border-stone-300 hover:bg-stone-50 text-stone-800 text-xs font-semibold rounded-xl shadow-2xs transition-colors"
                        >
                            <Upload className="w-4 h-4 text-teal-600" />
                            <span>Bulk Import (Excel/CSV)</span>
                        </button>
                        <button
                            onClick={openCreateModal}
                            className="inline-flex items-center gap-2 px-4 py-2 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold rounded-xl shadow-xs transition-colors"
                        >
                            <Plus className="w-4 h-4" />
                            <span>Add Student</span>
                        </button>
                    </div>
                )}
            </div>

            {successMessage && (
                <div className="p-3 bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-center gap-2 rounded-xl">
                    <CheckCircle2 className="w-4 h-4 shrink-0 text-emerald-600" />
                    <span>{successMessage}</span>
                </div>
            )}
            {error && (
                <div className="p-3 bg-rose-50 border border-rose-200 text-rose-800 text-xs flex items-center gap-2 rounded-xl">
                    <AlertCircle className="w-4 h-4 shrink-0 text-rose-600" />
                    <span>{error}</span>
                </div>
            )}

            {/* Filter Bar */}
            <div className="grid grid-cols-1 sm:grid-cols-4 gap-3 bg-white p-3 border border-stone-200 rounded-xl shadow-2xs">
                <div className="relative">
                    <Search className="w-4 h-4 absolute left-3 top-2.5 text-stone-400" />
                    <input
                        type="text"
                        placeholder="Search RegNo, RollNo, Name, Phone..."
                        value={searchQuery}
                        onChange={(e) => setSearchQuery(e.target.value)}
                        className="w-full pl-9 pr-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl focus:outline-hidden focus:border-teal-600"
                    />
                </div>
                <select
                    value={deptFilter}
                    onChange={(e) => setDeptFilter(e.target.value)}
                    aria-label="Filter by department"
                    className="px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl focus:outline-hidden focus:border-teal-600"
                >
                    <option value="ALL">All Departments</option>
                    {departments.map((d) => (
                        <option key={d.id} value={d.id}>
                            {d.code} - {d.name}
                        </option>
                    ))}
                </select>
                <select
                    value={batchFilter}
                    onChange={(e) => setBatchFilter(e.target.value)}
                    aria-label="Filter by batch"
                    className="px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl focus:outline-hidden focus:border-teal-600"
                >
                    <option value="ALL">All Batches</option>
                    {batches.map((b) => (
                        <option key={b.id} value={b.id}>
                            {b.name}
                        </option>
                    ))}
                </select>
                <select
                    value={statusFilter}
                    onChange={(e) => setStatusFilter(e.target.value)}
                    aria-label="Filter by access status"
                    className="px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl focus:outline-hidden focus:border-teal-600"
                >
                    <option value="ALL">All Access Statuses</option>
                    <option value="ACTIVE">Active</option>
                    <option value="RESTRICTED">Restricted</option>
                </select>
            </div>

            {/* Table */}
            <div className="border border-stone-200 bg-white rounded-xl shadow-2xs overflow-x-auto">
                {loading ? (
                    <div className="py-20 flex flex-col items-center justify-center gap-3">
                        <div className="w-6 h-6 border-2 border-teal-600/20 border-t-teal-600 rounded-full animate-spin" />
                        <span className="text-xs text-stone-500">Loading student records...</span>
                    </div>
                ) : filteredStudents.length === 0 ? (
                    <div className="py-16 text-center text-stone-500 space-y-2">
                        <GraduationCap className="w-8 h-8 mx-auto text-stone-400 stroke-1" />
                        <p className="text-xs font-semibold text-stone-700">No student records found.</p>
                        <p className="text-[11px] text-stone-400">
                            Use &quot;Bulk Import&quot; or &quot;Add Student&quot; to enroll students.
                        </p>
                    </div>
                ) : (
                    <table className="w-full text-left border-collapse text-xs">
                        <thead>
                            <tr className="bg-stone-50/80 border-b border-stone-200 text-stone-600 uppercase font-mono text-[10px] tracking-wider">
                                <th className="py-2.5 px-4 font-semibold">Reg No / Roll No</th>
                                <th className="py-2.5 px-4 font-semibold">Student Name</th>
                                <th className="py-2.5 px-4 font-semibold">Dept / Batch / Sem</th>
                                <th className="py-2.5 px-4 font-semibold">Parent Phone</th>
                                <th className="py-2.5 px-4 font-semibold">Status</th>
                                <th className="py-2.5 px-4 font-semibold text-right">Actions</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-stone-100">
                            {filteredStudents.map((s) => {
                                const dept = deptMap.get(s.departmentId);
                                const batch = batchMap.get(s.batchId);
                                const sem = semMap.get(s.currentSemesterId);
                                return (
                                    <tr key={s.id} className="hover:bg-stone-50/60 transition-colors">
                                        <td className="py-3 px-4 font-mono">
                                            <div className="font-bold text-stone-900">{s.regNo}</div>
                                            {s.rollNo && (
                                                <div className="text-[11px] text-stone-500">Roll: {s.rollNo}</div>
                                            )}
                                        </td>
                                        <td className="py-3 px-4 font-semibold text-stone-900">{s.fullName}</td>
                                        <td className="py-3 px-4">
                                            <div className="font-semibold text-stone-800">
                                                {dept?.code || "—"} • Sec {s.section}
                                            </div>
                                            <div className="text-[11px] text-stone-500">
                                                {batch?.name || "—"} • Sem {sem?.semesterNumber ?? "—"}
                                            </div>
                                        </td>
                                        <td className="py-3 px-4 font-mono text-[11px] text-stone-700">
                                            {s.parentPhone ? (
                                                <span className="inline-flex items-center gap-1.5">
                                                    <Phone className="w-3 h-3 text-stone-400" />
                                                    {s.parentPhone}
                                                </span>
                                            ) : (
                                                <span className="text-stone-400">—</span>
                                            )}
                                        </td>
                                        <td className="py-3 px-4">
                                            <span
                                                className={`inline-flex items-center gap-1 px-1.5 py-0.5 text-[10px] font-semibold border rounded-xl ${s.accessStatus === "ACTIVE"
                                                        ? "bg-emerald-50 text-emerald-800 border-emerald-300"
                                                        : "bg-rose-50 text-rose-800 border-rose-300"
                                                    }`}
                                            >
                                                {s.accessStatus === "RESTRICTED" && (
                                                    <AlertCircle className="w-3 h-3" />
                                                )}
                                                <span>{s.accessStatus}</span>
                                            </span>
                                        </td>
                                        <td className="py-3 px-4 text-right space-x-1">
                                            {isCollegeAdmin && (
                                                <>
                                                    <button
                                                        onClick={() => openEditModal(s)}
                                                        className="p-1 hover:bg-stone-100 text-stone-600 hover:text-teal-700 rounded-xl"
                                                        title="Edit student"
                                                    >
                                                        <Edit2 className="w-3.5 h-3.5" />
                                                    </button>
                                                    <button
                                                        onClick={() => {
                                                            setActiveStudent(s);
                                                            setIsDeleteOpen(true);
                                                        }}
                                                        className="p-1 hover:bg-rose-50 text-stone-400 hover:text-rose-700 rounded-xl"
                                                        title="Delete student"
                                                    >
                                                        <Trash2 className="w-3.5 h-3.5" />
                                                    </button>
                                                </>
                                            )}
                                        </td>
                                    </tr>
                                );
                            })}
                        </tbody>
                    </table>
                )}
            </div>

            {/* Bulk Import Modal */}
            {isImportOpen && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 w-full max-w-2xl shadow-xl rounded-xl p-5 space-y-4 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <div className="flex items-center gap-2">
                                <FileSpreadsheet className="w-4 h-4 text-teal-600" />
                                <h2 className="text-sm font-bold text-stone-900">
                                    Bulk Student & Parent Import
                                </h2>
                            </div>
                            <button
                                onClick={() => setIsImportOpen(false)}
                                className="text-stone-400 hover:text-stone-700"
                            >
                                <X className="w-4 h-4" />
                            </button>
                        </div>

                        <div className="p-3 bg-stone-50 border border-stone-200 text-xs flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2 rounded-xl">
                            <div>
                                <p className="font-semibold text-stone-800">Required Columns</p>
                                <p className="font-mono text-[11px] text-stone-600 mt-0.5">
                                    RegNo, RollNo, Name, Dept, Batch, Sem, Section, ParentPhone, Email
                                </p>
                            </div>
                            <button
                                type="button"
                                onClick={downloadCsvTemplate}
                                className="inline-flex items-center gap-1.5 px-3 py-1.5 bg-white border border-stone-300 hover:bg-stone-100 text-stone-800 text-xs font-semibold rounded-xl shrink-0"
                            >
                                <Download className="w-3.5 h-3.5" />
                                <span>CSV Template</span>
                            </button>
                        </div>

                        <form onSubmit={handleBulkImport} className="space-y-4 text-xs">
                            <div className="border-2 border-dashed border-stone-300 p-6 text-center bg-stone-50/50 rounded-xl">
                                <input
                                    ref={fileInputRef}
                                    type="file"
                                    accept=".csv,.xlsx,.xls"
                                    onChange={(e) => setSelectedFile(e.target.files?.[0] || null)}
                                    className="hidden"
                                />
                                <button
                                    type="button"
                                    onClick={() => fileInputRef.current?.click()}
                                    className="px-4 py-2 bg-white border border-stone-300 hover:bg-stone-50 text-stone-800 font-semibold rounded-xl"
                                >
                                    {selectedFile ? selectedFile.name : "Choose .csv, .xlsx, or .xls File"}
                                </button>
                            </div>

                            {importError && (
                                <div className="p-3 bg-rose-50 border border-rose-200 text-rose-800 text-xs rounded-xl">
                                    {importError}
                                </div>
                            )}

                            {importReport && (
                                <div className="space-y-3 border border-stone-200 p-3 bg-stone-50 rounded-xl">
                                    <div className="grid grid-cols-4 gap-2 text-center">
                                        <div className="bg-white p-2 border border-stone-200">
                                            <div className="text-[10px] text-stone-500 uppercase">Total Rows</div>
                                            <div className="text-sm font-bold text-stone-900">
                                                {importReport.totalRows}
                                            </div>
                                        </div>
                                        <div className="bg-white p-2 border border-emerald-200">
                                            <div className="text-[10px] text-emerald-700 uppercase">Imported</div>
                                            <div className="text-sm font-bold text-emerald-700">
                                                {importReport.importedCount}
                                            </div>
                                        </div>
                                        <div className="bg-white p-2 border border-rose-200">
                                            <div className="text-[10px] text-rose-700 uppercase">Skipped</div>
                                            <div className="text-sm font-bold text-rose-700">
                                                {importReport.skippedCount}
                                            </div>
                                        </div>
                                        <div className="bg-white p-2 border border-stone-200">
                                            <div className="text-[10px] text-stone-500 uppercase">Duration</div>
                                            <div className="text-sm font-bold text-stone-900">
                                                {importReport.durationMs} ms
                                            </div>
                                        </div>
                                    </div>

                                    {importReport.errors.length > 0 && (
                                        <div className="max-h-44 overflow-y-auto border border-rose-200 bg-white">
                                            <table className="w-full text-left text-[11px]">
                                                <thead className="bg-rose-50 text-rose-900 border-b border-rose-200">
                                                    <tr>
                                                        <th className="p-2">Row</th>
                                                        <th className="p-2">RegNo</th>
                                                        <th className="p-2">Error</th>
                                                    </tr>
                                                </thead>
                                                <tbody className="divide-y divide-rose-100">
                                                    {importReport.errors.map((err, idx) => (
                                                        <tr key={idx}>
                                                            <td className="p-2 font-mono">{err.rowNumber}</td>
                                                            <td className="p-2 font-mono">{err.regNo || "—"}</td>
                                                            <td className="p-2 text-rose-700">{err.message}</td>
                                                        </tr>
                                                    ))}
                                                </tbody>
                                            </table>
                                        </div>
                                    )}
                                </div>
                            )}

                            <div className="pt-2 border-t border-stone-100 space-y-3">
                                <p className="text-[11px] font-bold text-teal-700 uppercase tracking-wider">
                                    Student Basic &amp; Compulsory Details
                                </p>
                                <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Date of Birth
                                        </label>
                                        <input
                                            type="date"
                                            value={formData.dateOfBirth}
                                            onChange={(e) =>
                                                setFormData({ ...formData, dateOfBirth: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Gender
                                        </label>
                                        <select
                                            value={formData.gender}
                                            onChange={(e) =>
                                                setFormData({ ...formData, gender: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                        >
                                            <option value="">-- Select --</option>
                                            <option value="MALE">Male</option>
                                            <option value="FEMALE">Female</option>
                                            <option value="OTHER">Other</option>
                                        </select>
                                    </div>
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Blood Group
                                        </label>
                                        <input
                                            type="text"
                                            placeholder="e.g. O+"
                                            value={formData.bloodGroup}
                                            onChange={(e) =>
                                                setFormData({ ...formData, bloodGroup: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                </div>
                                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Student Mobile
                                        </label>
                                        <input
                                            type="text"
                                            placeholder="e.g. +91 98401 11223"
                                            value={formData.studentPhone}
                                            onChange={(e) =>
                                                setFormData({ ...formData, studentPhone: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Student Email
                                        </label>
                                        <input
                                            type="email"
                                            placeholder="e.g. student@college.edu.in"
                                            value={formData.studentEmail}
                                            onChange={(e) =>
                                                setFormData({ ...formData, studentEmail: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                </div>
                                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Emergency Contact
                                        </label>
                                        <input
                                            type="text"
                                            placeholder="e.g. Father • +91 9876543210"
                                            value={formData.emergencyContact}
                                            onChange={(e) =>
                                                setFormData({ ...formData, emergencyContact: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Residential Address
                                        </label>
                                        <input
                                            type="text"
                                            placeholder="Door No, Street, City, Pincode"
                                            value={formData.address}
                                            onChange={(e) =>
                                                setFormData({ ...formData, address: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                </div>
                                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Schooling (10th / 12th)
                                        </label>
                                        <input
                                            type="text"
                                            placeholder="e.g. 92% HSC, ABC Hr Sec School"
                                            value={formData.schoolingDetails}
                                            onChange={(e) =>
                                                setFormData({ ...formData, schoolingDetails: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                </div>
                                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Previous Sem Details &amp; Marks
                                        </label>
                                        <input
                                            type="text"
                                            placeholder="e.g. Sem 1: 8.6 SGPA, All Clear"
                                            value={formData.previousSemDetails}
                                            onChange={(e) =>
                                                setFormData({ ...formData, previousSemDetails: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Extracurricular Activities
                                        </label>
                                        <input
                                            type="text"
                                            placeholder="e.g. NSS, Hackathon, Cricket"
                                            value={formData.extracurricularActivities}
                                            onChange={(e) =>
                                                setFormData({
                                                    ...formData,
                                                    extracurricularActivities: e.target.value,
                                                })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                </div>
                            </div>

                            <div className="flex justify-end gap-2 pt-3 border-t border-stone-200">
                                <button
                                    type="button"
                                    onClick={() => setIsImportOpen(false)}
                                    className="px-3 py-1.5 border border-stone-300 text-stone-700 font-semibold hover:bg-stone-50 rounded-xl"
                                >
                                    Close
                                </button>
                                <button
                                    type="submit"
                                    disabled={!selectedFile || importing}
                                    className="px-4 py-1.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white font-semibold rounded-xl disabled:opacity-50"
                                >
                                    {importing ? "Importing..." : "Run Bulk Import"}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* Create / Edit Modal */}
            {(isCreateOpen || isEditOpen) && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 w-full max-w-lg shadow-xl rounded-xl p-5 space-y-4 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <h2 className="text-sm font-bold text-stone-900">
                                {isCreateOpen ? "Register Student" : "Edit Student"}
                            </h2>
                            <button
                                onClick={() => {
                                    setIsCreateOpen(false);
                                    setIsEditOpen(false);
                                }}
                                className="text-stone-400 hover:text-stone-700"
                            >
                                <X className="w-4 h-4" />
                            </button>
                        </div>

                        {formError && (
                            <div className="p-2.5 bg-rose-50 border border-rose-200 text-rose-800 text-xs rounded-xl">
                                {formError}
                            </div>
                        )}

                        <form
                            onSubmit={isCreateOpen ? handleCreateSubmit : handleEditSubmit}
                            className="space-y-3 text-xs"
                        >
                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Reg No *</label>
                                    <input
                                        type="text"
                                        required
                                        value={formData.regNo}
                                        onChange={(e) => setFormData({ ...formData, regNo: e.target.value })}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                    />
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Roll No</label>
                                    <input
                                        type="text"
                                        value={formData.rollNo}
                                        onChange={(e) => setFormData({ ...formData, rollNo: e.target.value })}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                    />
                                </div>
                            </div>

                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">Full Name *</label>
                                <input
                                    type="text"
                                    required
                                    value={formData.fullName}
                                    onChange={(e) => setFormData({ ...formData, fullName: e.target.value })}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                />
                            </div>

                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Department *</label>
                                    <select
                                        required
                                        value={formData.departmentId}
                                        onChange={(e) =>
                                            setFormData({ ...formData, departmentId: e.target.value })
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
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Batch *</label>
                                    <select
                                        required
                                        value={formData.batchId}
                                        onChange={(e) => {
                                            const newBatchId = e.target.value;
                                            const firstSem = semesters.find((s) => s.batchId === newBatchId)?.id || "";
                                            setFormData({
                                                ...formData,
                                                batchId: newBatchId,
                                                currentSemesterId: firstSem,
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
                            </div>

                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Semester *</label>
                                    <select
                                        required
                                        value={formData.currentSemesterId}
                                        onChange={(e) =>
                                            setFormData({ ...formData, currentSemesterId: e.target.value })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                    >
                                        {availableSemestersForForm.map((s) => (
                                            <option key={s.id} value={s.id}>
                                                Semester {s.semesterNumber}
                                            </option>
                                        ))}
                                    </select>
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Section *</label>
                                    <input
                                        type="text"
                                        required
                                        maxLength={10}
                                        value={formData.section}
                                        onChange={(e) => setFormData({ ...formData, section: e.target.value })}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                    />
                                </div>
                            </div>

                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">
                                    Assigned Mentor (Faculty Group)
                                </label>
                                <select
                                    value={formData.mentorUserId}
                                    onChange={(e) => setFormData({ ...formData, mentorUserId: e.target.value })}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                >
                                    <option value="">-- Unassigned --</option>
                                    {facultyList
                                        .filter((f) => !formData.departmentId || !f.departmentId || f.departmentId === formData.departmentId)
                                        .map((f) => (
                                            <option key={f.id} value={f.id}>
                                                {f.fullName}
                                            </option>
                                        ))}
                                </select>
                            </div>

                            {isCreateOpen && (
                                <div className="grid grid-cols-2 gap-3 pt-2 border-t border-stone-100">
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Parent Phone
                                        </label>
                                        <input
                                            type="text"
                                            value={formData.parentPhone}
                                            onChange={(e) =>
                                                setFormData({ ...formData, parentPhone: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Parent Email
                                        </label>
                                        <input
                                            type="email"
                                            value={formData.parentEmail}
                                            onChange={(e) =>
                                                setFormData({ ...formData, parentEmail: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                </div>
                            )}

                            {isEditOpen && (
                                <div className="grid grid-cols-2 gap-3 pt-2 border-t border-stone-100">
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Access Status
                                        </label>
                                        <select
                                            value={formData.accessStatus}
                                            onChange={(e) =>
                                                setFormData({
                                                    ...formData,
                                                    accessStatus: e.target.value as "ACTIVE" | "RESTRICTED",
                                                })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                        >
                                            <option value="ACTIVE">ACTIVE</option>
                                            <option value="RESTRICTED">RESTRICTED</option>
                                        </select>
                                    </div>
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Restriction Reason
                                        </label>
                                        <input
                                            type="text"
                                            disabled={formData.accessStatus !== "RESTRICTED"}
                                            value={formData.restrictionReason}
                                            onChange={(e) =>
                                                setFormData({ ...formData, restrictionReason: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl disabled:bg-stone-100"
                                        />
                                    </div>
                                </div>
                            )}

                            <div className="pt-2 border-t border-stone-100 space-y-3">
                                <p className="text-[11px] font-bold text-teal-700 uppercase tracking-wider">
                                    Student Basic &amp; Compulsory Details
                                </p>
                                <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Date of Birth
                                        </label>
                                        <input
                                            type="date"
                                            value={formData.dateOfBirth}
                                            onChange={(e) =>
                                                setFormData({ ...formData, dateOfBirth: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Gender
                                        </label>
                                        <select
                                            value={formData.gender}
                                            onChange={(e) =>
                                                setFormData({ ...formData, gender: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl bg-white"
                                        >
                                            <option value="">-- Select --</option>
                                            <option value="MALE">Male</option>
                                            <option value="FEMALE">Female</option>
                                            <option value="OTHER">Other</option>
                                        </select>
                                    </div>
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Blood Group
                                        </label>
                                        <input
                                            type="text"
                                            placeholder="e.g. O+"
                                            value={formData.bloodGroup}
                                            onChange={(e) =>
                                                setFormData({ ...formData, bloodGroup: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                </div>
                                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Student Mobile
                                        </label>
                                        <input
                                            type="text"
                                            placeholder="e.g. +91 98401 11223"
                                            value={formData.studentPhone}
                                            onChange={(e) =>
                                                setFormData({ ...formData, studentPhone: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Student Email
                                        </label>
                                        <input
                                            type="email"
                                            placeholder="e.g. student@college.edu.in"
                                            value={formData.studentEmail}
                                            onChange={(e) =>
                                                setFormData({ ...formData, studentEmail: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                </div>
                                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Emergency Contact
                                        </label>
                                        <input
                                            type="text"
                                            placeholder="e.g. Father • +91 9876543210"
                                            value={formData.emergencyContact}
                                            onChange={(e) =>
                                                setFormData({ ...formData, emergencyContact: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Residential Address
                                        </label>
                                        <input
                                            type="text"
                                            placeholder="Door No, Street, City, Pincode"
                                            value={formData.address}
                                            onChange={(e) =>
                                                setFormData({ ...formData, address: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                </div>
                                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Schooling (10th / 12th)
                                        </label>
                                        <input
                                            type="text"
                                            placeholder="e.g. 92% HSC, ABC Hr Sec School"
                                            value={formData.schoolingDetails}
                                            onChange={(e) =>
                                                setFormData({ ...formData, schoolingDetails: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                </div>
                                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Previous Sem Details &amp; Marks
                                        </label>
                                        <input
                                            type="text"
                                            placeholder="e.g. Sem 1: 8.6 SGPA, All Clear"
                                            value={formData.previousSemDetails}
                                            onChange={(e) =>
                                                setFormData({ ...formData, previousSemDetails: e.target.value })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                    <div>
                                        <label className="block font-semibold text-stone-700 mb-1">
                                            Extracurricular Activities
                                        </label>
                                        <input
                                            type="text"
                                            placeholder="e.g. NSS, Hackathon, Cricket"
                                            value={formData.extracurricularActivities}
                                            onChange={(e) =>
                                                setFormData({
                                                    ...formData,
                                                    extracurricularActivities: e.target.value,
                                                })
                                            }
                                            className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                        />
                                    </div>
                                </div>
                            </div>

                            <div className="flex justify-end gap-2 pt-3 border-t border-stone-200">
                                <button
                                    type="button"
                                    onClick={() => {
                                        setIsCreateOpen(false);
                                        setIsEditOpen(false);
                                    }}
                                    className="px-3 py-1.5 border border-stone-300 text-stone-700 font-semibold hover:bg-stone-50 rounded-xl"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    disabled={formSubmitting}
                                    className="px-4 py-1.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white font-semibold rounded-xl disabled:opacity-50"
                                >
                                    {formSubmitting ? "Saving..." : isCreateOpen ? "Register" : "Update"}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* Delete Modal */}
            {isDeleteOpen && activeStudent && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 w-full max-w-md shadow-xl rounded-xl p-5 space-y-4 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <h2 className="text-sm font-bold text-stone-900">Delete Student Record</h2>
                            <button
                                onClick={() => setIsDeleteOpen(false)}
                                className="text-stone-400 hover:text-stone-700"
                            >
                                <X className="w-4 h-4" />
                            </button>
                        </div>
                        <p className="text-xs text-stone-600">
                            Remove student{" "}
                            <span className="font-bold text-stone-900">
                                {activeStudent.fullName} ({activeStudent.regNo})
                            </span>
                            ?
                        </p>
                        <div className="flex justify-end gap-2 pt-3 border-t border-stone-200">
                            <button
                                type="button"
                                onClick={() => setIsDeleteOpen(false)}
                                className="px-3 py-1.5 border border-stone-300 text-stone-700 font-semibold hover:bg-stone-50 rounded-xl"
                            >
                                Cancel
                            </button>
                            <button
                                type="button"
                                onClick={handleDeleteSubmit}
                                disabled={formSubmitting}
                                className="px-4 py-1.5 bg-rose-600 hover:bg-rose-700 text-white font-semibold rounded-xl disabled:opacity-50"
                            >
                                {formSubmitting ? "Deleting..." : "Confirm Delete"}
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
}