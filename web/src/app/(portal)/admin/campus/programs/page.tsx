"use client";

import { useEffect, useState } from "react";
import { apiClient } from "@/lib/api-client";
import { Program } from "@/types/campus";
import {
    Layers,
    Plus,
    Search,
    BookOpen,
    Calendar,
    Clock,
    Trash2,
    Edit2,
    CheckCircle,
    AlertCircle,
    X,
    RefreshCw,
} from "lucide-react";

export default function ProgramsPage() {
    const [programs, setPrograms] = useState<Program[]>([]);
    const [loading, setLoading] = useState(true);
    const [searchQuery, setSearchQuery] = useState("");
    const [errorMsg, setErrorMsg] = useState<string | null>(null);
    const [successMsg, setSuccessMsg] = useState<string | null>(null);

    // Modal State
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [editingProgram, setEditingProgram] = useState<Program | null>(null);
    const [code, setCode] = useState("");
    const [name, setName] = useState("");
    const [durationYears, setDurationYears] = useState<number>(4);
    const [totalSemesters, setTotalSemesters] = useState<number>(8);
    const [submitting, setSubmitting] = useState(false);

    const fetchPrograms = async () => {
        setLoading(true);
        setErrorMsg(null);
        try {
            const res = await apiClient.get<Program[]>("/api/v1/admin/programs");
            setPrograms(res.data);
        } catch (err: any) {
            setErrorMsg(err.message || "Failed to load degree programs");
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        fetchPrograms();
    }, []);

    const openCreateModal = () => {
        setEditingProgram(null);
        setCode("");
        setName("");
        setDurationYears(4);
        setTotalSemesters(8);
        setIsModalOpen(true);
    };

    const openEditModal = (prog: Program) => {
        setEditingProgram(prog);
        setCode(prog.code);
        setName(prog.name);
        setDurationYears(prog.durationYears);
        setTotalSemesters(prog.totalSemesters);
        setIsModalOpen(true);
    };

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setSubmitting(true);
        setErrorMsg(null);
        setSuccessMsg(null);

        const payload = {
            code: code.trim().toUpperCase(),
            name: name.trim(),
            durationYears: Number(durationYears),
            totalSemesters: Number(totalSemesters),
        };

        try {
            if (editingProgram) {
                await apiClient.put(`/api/v1/admin/programs/${editingProgram.id}`, payload);
                setSuccessMsg(`Program '${payload.code}' updated successfully.`);
            } else {
                await apiClient.post("/api/v1/admin/programs", payload);
                setSuccessMsg(`Program '${payload.code}' registered successfully.`);
            }
            setIsModalOpen(false);
            fetchPrograms();
        } catch (err: any) {
            setErrorMsg(err.message || "Operation failed.");
        } finally {
            setSubmitting(false);
        }
    };

    const handleDelete = async (id: string, progCode: string) => {
        if (!confirm(`Are you sure you want to delete program ${progCode}?`)) return;

        try {
            await apiClient.delete(`/api/v1/admin/programs/${id}`);
            setSuccessMsg(`Program '${progCode}' removed.`);
            fetchPrograms();
        } catch (err: any) {
            setErrorMsg(err.message || "Failed to delete program.");
        }
    };

    const filteredPrograms = programs.filter(
        (p) =>
            p.code.toLowerCase().includes(searchQuery.toLowerCase()) ||
            p.name.toLowerCase().includes(searchQuery.toLowerCase())
    );

    return (
        <div className="p-4 sm:p-6 lg:p-8 w-full text-stone-900">
            {/* Page Header */}
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-8">
                <div>
                    <h1 className="text-2xl font-bold tracking-tight text-stone-900">Degree & Academic Programs</h1>
                    <p className="text-sm text-stone-500">
                        Define undergraduate, postgraduate, and doctoral degree structures.
                    </p>
                </div>
                <button
                    onClick={openCreateModal}
                    className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold shadow-md shadow-teal-600/15 transition-all self-start sm:self-auto"
                >
                    <Plus className="w-4 h-4" />
                    <span>Add Degree Program</span>
                </button>
            </div>

            {successMsg && (
                <div className="mb-6 p-4 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-semibold flex items-center justify-between">
                    <div className="flex items-center gap-2.5">
                        <CheckCircle className="w-4 h-4 text-emerald-600 shrink-0" />
                        <span>{successMsg}</span>
                    </div>
                    <button onClick={() => setSuccessMsg(null)}>
                        <X className="w-4 h-4 text-emerald-600" />
                    </button>
                </div>
            )}

            {errorMsg && (
                <div className="mb-6 p-4 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-xs font-semibold flex items-center justify-between">
                    <div className="flex items-center gap-2.5">
                        <AlertCircle className="w-4 h-4 text-rose-600 shrink-0" />
                        <span>{errorMsg}</span>
                    </div>
                    <button onClick={() => setErrorMsg(null)}>
                        <X className="w-4 h-4 text-rose-600" />
                    </button>
                </div>
            )}

            {/* Search Bar */}
            <div className="mb-6 max-w-md">
                <div className="relative">
                    <Search className="w-4 h-4 text-stone-400 absolute inset-y-0 left-3 my-auto pointer-events-none" />
                    <input
                        type="text"
                        value={searchQuery}
                        onChange={(e) => setSearchQuery(e.target.value)}
                        placeholder="Search programs by code or name..."
                        className="w-full pl-9 pr-4 py-2 text-xs rounded-xl border border-stone-300 bg-white focus:outline-none focus:ring-2 focus:ring-teal-500"
                    />
                </div>
            </div>

            {/* Program Grid */}
            {loading ? (
                <div className="p-12 flex items-center justify-center text-stone-500 text-xs gap-3">
                    <RefreshCw className="w-4 h-4 animate-spin text-teal-600" />
                    <span>Loading academic programs...</span>
                </div>
            ) : filteredPrograms.length === 0 ? (
                <div className="bg-white rounded-xl border border-dashed border-stone-300 p-12 text-center max-w-lg mx-auto">
                    <Layers className="w-10 h-10 text-stone-300 mx-auto mb-3" />
                    <h3 className="font-semibold text-stone-700 text-sm mb-1">No Academic Programs Found</h3>
                    <p className="text-xs text-stone-400 mb-5">
                        Get started by adding your institution's degree programs.
                    </p>
                    <button
                        onClick={openCreateModal}
                        className="inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white text-xs font-semibold shadow-sm"
                    >
                        <Plus className="w-4 h-4" />
                        <span>Create First Program</span>
                    </button>
                </div>
            ) : (
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
                    {filteredPrograms.map((prog) => (
                        <div
                            key={prog.id}
                            className="bg-white rounded-xl border border-stone-200 p-5 shadow-sm hover:shadow-md hover:border-stone-300 transition-all flex flex-col justify-between"
                        >
                            <div>
                                <div className="flex items-center justify-between mb-3">
                                    <span className="px-2.5 py-1 rounded-xl bg-teal-50 text-teal-700 font-mono font-bold text-xs tracking-wider border border-teal-100">
                                        {prog.code}
                                    </span>
                                    <div className="flex items-center gap-1">
                                        <button
                                            onClick={() => openEditModal(prog)}
                                            className="p-1.5 text-stone-400 hover:text-teal-600 hover:bg-stone-50 rounded-xl transition-all"
                                            title="Edit Program"
                                        >
                                            <Edit2 className="w-3.5 h-3.5" />
                                        </button>
                                        <button
                                            onClick={() => handleDelete(prog.id, prog.code)}
                                            className="p-1.5 text-stone-400 hover:text-rose-600 hover:bg-rose-50 rounded-xl transition-all"
                                            title="Delete Program"
                                        >
                                            <Trash2 className="w-3.5 h-3.5" />
                                        </button>
                                    </div>
                                </div>

                                <h3 className="font-bold text-stone-900 text-base mb-1">{prog.name}</h3>
                            </div>

                            <div className="mt-5 pt-4 border-t border-stone-100 flex items-center justify-between text-xs text-stone-500">
                                <div className="flex items-center gap-1.5">
                                    <Clock className="w-3.5 h-3.5 text-stone-400" />
                                    <span>{prog.durationYears} Years</span>
                                </div>
                                <div className="flex items-center gap-1.5">
                                    <Calendar className="w-3.5 h-3.5 text-stone-400" />
                                    <span>{prog.totalSemesters} Semesters</span>
                                </div>
                            </div>
                        </div>
                    ))}
                </div>
            )}

            {/* Add / Edit Modal */}
            {isModalOpen && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-sm flex items-center justify-center p-4">
                    <div className="bg-white rounded-xl border border-stone-200 shadow-2xl w-full max-w-md p-6 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between pb-4 mb-4 border-b border-stone-100">
                            <h3 className="font-bold text-base text-stone-900">
                                {editingProgram ? `Edit Program: ${editingProgram.code}` : "New Degree Program"}
                            </h3>
                            <button
                                onClick={() => setIsModalOpen(false)}
                                className="text-stone-400 hover:text-stone-600 p-1 rounded-xl"
                            >
                                <X className="w-5 h-5" />
                            </button>
                        </div>

                        <form onSubmit={handleSubmit} className="space-y-4">
                            <div>
                                <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                    Program Code
                                </label>
                                <input
                                    type="text"
                                    required
                                    value={code}
                                    onChange={(e) => setCode(e.target.value)}
                                    placeholder="Enter program code"
                                    className="w-full px-3.5 py-2 text-xs rounded-xl border border-stone-300 font-mono uppercase focus:outline-none focus:ring-2 focus:ring-teal-500"
                                />
                            </div>

                            <div>
                                <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                    Program Full Name
                                </label>
                                <input
                                    type="text"
                                    required
                                    value={name}
                                    onChange={(e) => setName(e.target.value)}
                                    placeholder="Enter program full name"
                                    className="w-full px-3.5 py-2 text-xs rounded-xl border border-stone-300 focus:outline-none focus:ring-2 focus:ring-teal-500 font-medium"
                                />
                            </div>

                            <div className="grid grid-cols-2 gap-4">
                                <div>
                                    <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                        Duration (Years)
                                    </label>
                                    <input
                                        type="number"
                                        min={1}
                                        max={10}
                                        required
                                        value={durationYears}
                                        onChange={(e) => setDurationYears(Number(e.target.value))}
                                        className="w-full px-3.5 py-2 text-xs rounded-xl border border-stone-300 focus:outline-none focus:ring-2 focus:ring-teal-500"
                                    />
                                </div>
                                <div>
                                    <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                        Total Semesters
                                    </label>
                                    <input
                                        type="number"
                                        min={1}
                                        max={20}
                                        required
                                        value={totalSemesters}
                                        onChange={(e) => setTotalSemesters(Number(e.target.value))}
                                        className="w-full px-3.5 py-2 text-xs rounded-xl border border-stone-300 focus:outline-none focus:ring-2 focus:ring-teal-500"
                                    />
                                </div>
                            </div>

                            <div className="pt-4 border-t border-stone-100 flex justify-end gap-2.5">
                                <button
                                    type="button"
                                    onClick={() => setIsModalOpen(false)}
                                    className="px-4 py-2 rounded-xl text-stone-600 hover:bg-stone-100 text-xs font-medium"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    disabled={submitting}
                                    className="px-5 py-2 rounded-xl bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold shadow-md shadow-teal-600/15 disabled:opacity-60"
                                >
                                    {submitting ? "Saving..." : editingProgram ? "Update Program" : "Create Program"}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
}
