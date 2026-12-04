"use client";

import { useEffect, useState, useMemo } from "react";
import Link from "next/link";
import { apiClient } from "@/lib/api-client";
import { Department, Program } from "@/types/campus";
import {
    Building2,
    Plus,
    Search,
    Edit2,
    Trash2,
    X,
    RefreshCw,
    AlertCircle,
    CheckCircle,
    Filter,
    Layers,
    ArrowRight,
    ChevronRight,
} from "lucide-react";

export default function DepartmentsPage() {
    const [departments, setDepartments] = useState<Department[]>([]);
    const [programs, setPrograms] = useState<Program[]>([]);
    const [loading, setLoading] = useState(true);
    const [searchQuery, setSearchQuery] = useState("");
    const [selectedProgramFilter, setSelectedProgramFilter] = useState("ALL");
    const [errorMsg, setErrorMsg] = useState<string | null>(null);
    const [successMsg, setSuccessMsg] = useState<string | null>(null);

    // Modal State
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [editingDepartment, setEditingDepartment] = useState<Department | null>(null);
    const [code, setCode] = useState("");
    const [name, setName] = useState("");
    const [programId, setProgramId] = useState("");
    const [submitting, setSubmitting] = useState(false);

    // Delete Confirmation State
    const [departmentToDelete, setDepartmentToDelete] = useState<Department | null>(null);
    const [deleting, setDeleting] = useState(false);

    const fetchData = async () => {
        setLoading(true);
        setErrorMsg(null);
        try {
            const [deptRes, progRes] = await Promise.all([
                apiClient.get<Department[]>("/api/v1/admin/departments"),
                apiClient.get<Program[]>("/api/v1/admin/programs"),
            ]);
            setDepartments(deptRes.data || []);
            setPrograms(progRes.data || []);
        } catch (err: any) {
            setErrorMsg(err.message || "Failed to load academic records");
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        fetchData();
    }, []);

    // Lookup map: Program ID -> Program Object
    const programMap = useMemo(() => {
        const map = new Map<string, Program>();
        programs.forEach((p) => map.set(p.id, p));
        return map;
    }, [programs]);

    const openCreateModal = () => {
        setEditingDepartment(null);
        setCode("");
        setName("");
        setProgramId(programs.length > 0 ? programs[0].id : "");
        setIsModalOpen(true);
    };

    const openEditModal = (dept: Department) => {
        setEditingDepartment(dept);
        setCode(dept.code);
        setName(dept.name);
        setProgramId(dept.programId);
        setIsModalOpen(true);
    };

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setErrorMsg(null);
        setSuccessMsg(null);
        setSubmitting(true);

        const payload = {
            programId,
            code: code.trim().toUpperCase(),
            name: name.trim(),
        };

        try {
            if (editingDepartment) {
                await apiClient.put(`/api/v1/admin/departments/${editingDepartment.id}`, payload);
                setSuccessMsg(`Department '${payload.code}' updated successfully.`);
            } else {
                await apiClient.post("/api/v1/admin/departments", payload);
                setSuccessMsg(`Department '${payload.code}' created successfully.`);
            }
            setIsModalOpen(false);
            fetchData();
        } catch (err: any) {
            setErrorMsg(err.message || "Failed to save department");
        } finally {
            setSubmitting(false);
        }
    };

    const executeDelete = async () => {
        if (!departmentToDelete) return;
        setDeleting(true);
        setErrorMsg(null);
        setSuccessMsg(null);

        try {
            await apiClient.delete(`/api/v1/admin/departments/${departmentToDelete.id}`);
            setSuccessMsg(`Department '${departmentToDelete.code}' deleted.`);
            setDepartmentToDelete(null);
            fetchData();
        } catch (err: any) {
            setErrorMsg(err.message || "Failed to delete department");
        } finally {
            setDeleting(false);
        }
    };

    // Filter Logic
    const filteredDepartments = useMemo(() => {
        return departments.filter((dept) => {
            const matchesSearch =
                dept.code.toLowerCase().includes(searchQuery.toLowerCase()) ||
                dept.name.toLowerCase().includes(searchQuery.toLowerCase());

            const matchesProgram =
                selectedProgramFilter === "ALL" || dept.programId === selectedProgramFilter;

            return matchesSearch && matchesProgram;
        });
    }, [departments, searchQuery, selectedProgramFilter]);

    return (
        <div className="p-4 sm:p-6 lg:p-8 w-full text-stone-900">
            {/* Breadcrumb Navigation */}
            <div className="flex items-center gap-2 text-xs text-stone-500 mb-3 font-medium">
                <Link href="/dashboard" className="hover:text-teal-700 transition-colors">
                    Dashboard
                </Link>
                <ChevronRight className="w-3.5 h-3.5" />
                <span>Academic Hierarchy</span>
                <ChevronRight className="w-3.5 h-3.5" />
                <span className="text-stone-800 font-semibold">Departments</span>
            </div>

            {/* Header */}
            <div className="flex flex-col sm:flex-row sm:items-center justify-between pb-6 mb-8 border-b border-stone-200 gap-4">
                <div>
                    <h1 className="text-2xl font-bold tracking-tight text-stone-900">
                        Academic Departments
                    </h1>
                    <p className="text-sm text-stone-500 mt-1">
                        Configure academic departments and associate them with institutional degree programs.
                    </p>
                </div>

                <button
                    onClick={openCreateModal}
                    disabled={programs.length === 0}
                    className="inline-flex items-center gap-2 px-4 py-2.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 disabled:bg-stone-300 disabled:cursor-not-allowed text-white text-xs font-semibold shadow-sm transition-all rounded-xl self-start sm:self-auto"
                >
                    <Plus className="w-4 h-4" />
                    <span>Add Department</span>
                </button>
            </div>

            {/* Dependency Warning if No Programs Exist */}
            {!loading && programs.length === 0 && (
                <div className="mb-6 p-4 border border-stone-300 bg-stone-50 text-stone-900 text-xs flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3 rounded-xl">
                    <div className="flex items-center gap-2.5">
                        <AlertCircle className="w-4 h-4 text-stone-700 shrink-0" />
                        <span>
                            Degree Programs are required before departments can be established. Please create at least one program first.
                        </span>
                    </div>
                    <Link
                        href="/admin/campus/programs"
                        className="inline-flex items-center gap-1.5 font-bold text-stone-800 hover:underline shrink-0"
                    >
                        <span>Manage Degree Programs</span>
                        <ArrowRight className="w-3.5 h-3.5" />
                    </Link>
                </div>
            )}

            {/* Success Alert */}
            {successMsg && (
                <div className="mb-6 p-4 border border-emerald-300 bg-emerald-50 text-emerald-900 text-xs flex items-center justify-between rounded-xl">
                    <div className="flex items-center gap-2">
                        <CheckCircle className="w-4 h-4 text-emerald-600 shrink-0" />
                        <span>{successMsg}</span>
                    </div>
                    <button onClick={() => setSuccessMsg(null)} aria-label="Dismiss alert">
                        <X className="w-4 h-4 text-emerald-700 hover:text-emerald-900" />
                    </button>
                </div>
            )}

            {/* Error Alert */}
            {errorMsg && (
                <div className="mb-6 p-4 border border-rose-300 bg-rose-50 text-rose-900 text-xs flex items-center justify-between rounded-xl">
                    <div className="flex items-center gap-2">
                        <AlertCircle className="w-4 h-4 text-rose-600 shrink-0" />
                        <span>{errorMsg}</span>
                    </div>
                    <button onClick={() => setErrorMsg(null)} aria-label="Dismiss alert">
                        <X className="w-4 h-4 text-rose-700 hover:text-rose-900" />
                    </button>
                </div>
            )}

            {/* Toolbar: Search and Filter */}
            <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-3 mb-6">
                <div className="relative flex-1">
                    <Search className="w-4 h-4 text-stone-400 absolute inset-y-0 left-3 my-auto pointer-events-none" />
                    <input
                        type="text"
                        value={searchQuery}
                        onChange={(e) => setSearchQuery(e.target.value)}
                        placeholder="Search by department code or name..."
                        className="w-full pl-9 pr-4 py-2 text-xs border border-stone-300 bg-white focus:outline-none focus:ring-2 focus:ring-teal-500 rounded-xl"
                    />
                </div>

                <div className="flex items-center gap-2">
                    <div className="relative shrink-0">
                        <div className="absolute inset-y-0 left-3 flex items-center pointer-events-none text-stone-400">
                            <Filter className="w-3.5 h-3.5" />
                        </div>
                        <select
                            value={selectedProgramFilter}
                            onChange={(e) => setSelectedProgramFilter(e.target.value)}
                            aria-label="Filter by degree program"
                            className="pl-8 pr-8 py-2 text-xs border border-stone-300 bg-white focus:outline-none focus:ring-2 focus:ring-teal-500 rounded-xl font-medium cursor-pointer"
                        >
                            <option value="ALL">All Programs ({departments.length})</option>
                            {programs.map((prog) => (
                                <option key={prog.id} value={prog.id}>
                                    {prog.code} - {prog.name}
                                </option>
                            ))}
                        </select>
                    </div>

                    {(searchQuery || selectedProgramFilter !== "ALL") && (
                        <button
                            onClick={() => {
                                setSearchQuery("");
                                setSelectedProgramFilter("ALL");
                            }}
                            className="px-3 py-2 text-xs border border-stone-300 text-stone-600 hover:bg-stone-100 rounded-xl transition-colors"
                        >
                            Reset
                        </button>
                    )}
                </div>
            </div>

            {/* Main Content Area */}
            {loading ? (
                <div className="p-16 border border-stone-200 bg-white flex flex-col items-center justify-center text-stone-500 text-xs gap-3 rounded-xl">
                    <RefreshCw className="w-5 h-5 animate-spin text-teal-600" />
                    <span>Loading academic department records...</span>
                </div>
            ) : filteredDepartments.length === 0 ? (
                <div className="p-12 border border-dashed border-stone-300 bg-white text-center rounded-xl max-w-xl mx-auto my-8">
                    <Building2 className="w-10 h-10 text-stone-300 mx-auto mb-3" />
                    <h3 className="font-bold text-stone-800 text-sm mb-1">No Departments Found</h3>
                    <p className="text-xs text-stone-500 mb-6 max-w-md mx-auto">
                        {searchQuery || selectedProgramFilter !== "ALL"
                            ? "No academic departments match your filter parameters. Try refining your search query."
                            : "No academic departments have been created yet. Add a department under an approved degree program."}
                    </p>
                    {programs.length > 0 && (
                        <button
                            onClick={openCreateModal}
                            className="inline-flex items-center gap-2 px-4 py-2 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold rounded-xl shadow-sm transition-all"
                        >
                            <Plus className="w-4 h-4" />
                            <span>Add Department</span>
                        </button>
                    )}
                </div>
            ) : (
                <div className="border border-stone-200 bg-white overflow-hidden rounded-xl shadow-sm">
                    <div className="overflow-x-auto">
                        <table className="w-full text-left text-xs text-stone-700">
                            <thead className="bg-stone-100/75 border-b border-stone-200 uppercase font-bold text-[11px] text-stone-600 tracking-wider">
                                <tr>
                                    <th scope="col" className="px-5 py-3.5">
                                        Department Code
                                    </th>
                                    <th scope="col" className="px-5 py-3.5">
                                        Department Name
                                    </th>
                                    <th scope="col" className="px-5 py-3.5">
                                        Associated Program
                                    </th>
                                    <th scope="col" className="px-5 py-3.5 text-right">
                                        Actions
                                    </th>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-stone-200">
                                {filteredDepartments.map((dept) => {
                                    const prog = programMap.get(dept.programId);
                                    return (
                                        <tr key={dept.id} className="hover:bg-stone-50/80 transition-colors">
                                            <td className="px-5 py-4 whitespace-nowrap font-mono font-bold text-teal-700">
                                                <span className="px-2 py-1 bg-teal-50 border border-teal-200">
                                                    {dept.code}
                                                </span>
                                            </td>
                                            <td className="px-5 py-4 font-semibold text-stone-900">
                                                {dept.name}
                                            </td>
                                            <td className="px-5 py-4">
                                                {prog ? (
                                                    <div className="inline-flex items-center gap-1.5 px-2 py-0.5 bg-stone-100 border border-stone-200 text-stone-700 text-[11px] font-medium">
                                                        <Layers className="w-3 h-3 text-stone-500" />
                                                        <span>
                                                            {prog.code} &bull; {prog.name}
                                                        </span>
                                                    </div>
                                                ) : (
                                                    <span className="text-stone-400 italic font-mono">
                                                        Unlinked
                                                    </span>
                                                )}
                                            </td>
                                            <td className="px-5 py-4 text-right whitespace-nowrap">
                                                <div className="inline-flex items-center gap-1">
                                                    <button
                                                        onClick={() => openEditModal(dept)}
                                                        aria-label={`Edit department ${dept.code}`}
                                                        className="p-1.5 text-stone-600 hover:text-teal-700 hover:bg-stone-100 border border-transparent hover:border-stone-300 transition-all rounded-xl"
                                                        title="Edit Department"
                                                    >
                                                        <Edit2 className="w-3.5 h-3.5" />
                                                    </button>
                                                    <button
                                                        onClick={() => setDepartmentToDelete(dept)}
                                                        aria-label={`Delete department ${dept.code}`}
                                                        className="p-1.5 text-stone-600 hover:text-rose-600 hover:bg-rose-50 border border-transparent hover:border-rose-200 transition-all rounded-xl"
                                                        title="Delete Department"
                                                    >
                                                        <Trash2 className="w-3.5 h-3.5" />
                                                    </button>
                                                </div>
                                            </td>
                                        </tr>
                                    );
                                })}
                            </tbody>
                        </table>
                    </div>

                    <div className="px-5 py-3 border-t border-stone-200 bg-stone-50 text-[11px] text-stone-500 flex items-center justify-between">
                        <span>
                            Showing {filteredDepartments.length} of {departments.length} department(s)
                        </span>
                        <span>Multi-tenant RLS Isolation Active</span>
                    </div>
                </div>
            )}

            {/* Create / Edit Modal */}
            {isModalOpen && (
                <div className="fixed inset-0 z-50 bg-stone-900/50 backdrop-blur-sm flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 shadow-2xl w-full max-w-md p-6 rounded-xl max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between pb-4 mb-4 border-b border-stone-200">
                            <h3 className="font-bold text-base text-stone-900">
                                {editingDepartment ? `Edit Department: ${editingDepartment.code}` : "Add Department"}
                            </h3>
                            <button
                                onClick={() => setIsModalOpen(false)}
                                aria-label="Close dialog"
                                className="text-stone-400 hover:text-stone-700 p-1"
                            >
                                <X className="w-4 h-4" />
                            </button>
                        </div>

                        <form onSubmit={handleSubmit} className="space-y-4">
                            <div>
                                <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                    Degree Program
                                </label>
                                <select
                                    required
                                    value={programId}
                                    onChange={(e) => setProgramId(e.target.value)}
                                    className="w-full px-3 py-2 text-xs border border-stone-300 bg-white focus:outline-none focus:ring-2 focus:ring-teal-500 rounded-xl font-medium cursor-pointer"
                                >
                                    {programs.map((prog) => (
                                        <option key={prog.id} value={prog.id}>
                                            {prog.code} &bull; {prog.name}
                                        </option>
                                    ))}
                                </select>
                            </div>

                            <div>
                                <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                    Department Code
                                </label>
                                <input
                                    type="text"
                                    required
                                    value={code}
                                    onChange={(e) => setCode(e.target.value)}
                                    placeholder="Enter department code"
                                    maxLength={20}
                                    className="w-full px-3 py-2 text-xs border border-stone-300 font-mono uppercase focus:outline-none focus:ring-2 focus:ring-teal-500 rounded-xl"
                                />
                            </div>

                            <div>
                                <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                    Department Name
                                </label>
                                <input
                                    type="text"
                                    required
                                    value={name}
                                    onChange={(e) => setName(e.target.value)}
                                    placeholder="Enter official department name"
                                    maxLength={150}
                                    className="w-full px-3 py-2 text-xs border border-stone-300 focus:outline-none focus:ring-2 focus:ring-teal-500 rounded-xl font-medium"
                                />
                            </div>

                            <div className="pt-4 border-t border-stone-200 flex items-center justify-end gap-2.5">
                                <button
                                    type="button"
                                    onClick={() => setIsModalOpen(false)}
                                    className="px-4 py-2 border border-stone-300 text-stone-700 hover:bg-stone-100 text-xs font-semibold rounded-xl transition-colors"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    disabled={submitting}
                                    className="inline-flex items-center gap-1.5 px-4 py-2 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 disabled:opacity-70 text-white text-xs font-semibold rounded-xl shadow-sm transition-all"
                                >
                                    {submitting && <RefreshCw className="w-3.5 h-3.5 animate-spin" />}
                                    <span>{editingDepartment ? "Update Department" : "Save Department"}</span>
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* Delete Confirmation Modal */}
            {departmentToDelete && (
                <div className="fixed inset-0 z-50 bg-stone-900/50 backdrop-blur-sm flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 shadow-2xl w-full max-w-md p-6 rounded-xl max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center gap-3 mb-4">
                            <div className="w-10 h-10 border border-rose-300 bg-rose-50 text-rose-700 flex items-center justify-center shrink-0">
                                <Trash2 className="w-5 h-5" />
                            </div>
                            <div>
                                <h3 className="font-bold text-stone-900 text-base">Delete Academic Department</h3>
                                <p className="text-xs text-stone-500">Action cannot be reversed</p>
                            </div>
                        </div>

                        <p className="text-xs text-stone-600 mb-6 leading-relaxed">
                            Are you sure you want to permanently delete{" "}
                            <strong className="text-stone-900">{departmentToDelete.name}</strong> (
                            {departmentToDelete.code})? This department will be permanently removed from the college database.
                        </p>

                        <div className="flex items-center justify-end gap-2.5 border-t border-stone-200 pt-4">
                            <button
                                type="button"
                                disabled={deleting}
                                onClick={() => setDepartmentToDelete(null)}
                                className="px-4 py-2 border border-stone-300 text-stone-700 hover:bg-stone-100 text-xs font-semibold rounded-xl transition-colors"
                            >
                                Cancel
                            </button>
                            <button
                                type="button"
                                disabled={deleting}
                                onClick={executeDelete}
                                className="inline-flex items-center gap-1.5 px-4 py-2 bg-rose-600 hover:bg-rose-700 text-white text-xs font-semibold rounded-xl shadow-sm transition-colors"
                            >
                                {deleting && <RefreshCw className="w-3.5 h-3.5 animate-spin" />}
                                <span>{deleting ? "Deleting..." : "Confirm Delete"}</span>
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
}