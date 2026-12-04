"use client";

import { useEffect, useState, useMemo } from "react";
import Link from "next/link";
import { apiClient } from "@/lib/api-client";
import { Batch, Semester, Program } from "@/types/campus";
import {
    Calendar,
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
    ChevronRight,
    Clock,
    Check,
    CalendarDays,
} from "lucide-react";

export default function BatchesAndSemestersPage() {
    const [batches, setBatches] = useState<Batch[]>([]);
    const [programs, setPrograms] = useState<Program[]>([]);
    const [selectedBatchId, setSelectedBatchId] = useState<string | null>(null);
    const [semesters, setSemesters] = useState<Semester[]>([]);

    const [loading, setLoading] = useState(true);
    const [loadingSemesters, setLoadingSemesters] = useState(false);
    const [searchQuery, setSearchQuery] = useState("");
    const [programFilter, setProgramFilter] = useState("ALL");
    const [errorMsg, setErrorMsg] = useState<string | null>(null);
    const [successMsg, setSuccessMsg] = useState<string | null>(null);

    // Batch Modal State
    const [isBatchModalOpen, setIsBatchModalOpen] = useState(false);
    const [editingBatch, setEditingBatch] = useState<Batch | null>(null);
    const [batchProgramId, setBatchProgramId] = useState("");
    const [batchName, setBatchName] = useState("");
    const [startYear, setStartYear] = useState<number>(new Date().getFullYear());
    const [endYear, setEndYear] = useState<number>(new Date().getFullYear() + 4);
    const [currentSemester, setCurrentSemester] = useState<number>(1);
    const [batchActive, setBatchActive] = useState<boolean>(true);
    const [submittingBatch, setSubmittingBatch] = useState(false);

    // Semester Modal State
    const [isSemModalOpen, setIsSemModalOpen] = useState(false);
    const [editingSemester, setEditingSemester] = useState<Semester | null>(null);
    const [semNumber, setSemNumber] = useState<number>(1);
    const [semLabel, setSemLabel] = useState("");
    const [semStartDate, setSemStartDate] = useState("");
    const [semEndDate, setSemEndDate] = useState("");
    const [semCurrent, setSemCurrent] = useState(false);
    const [submittingSem, setSubmittingSem] = useState(false);

    // Delete Confirmation State
    const [itemToDelete, setItemToDelete] = useState<{ type: "BATCH" | "SEMESTER"; id: string; label: string } | null>(null);
    const [deleting, setDeleting] = useState(false);

    const fetchData = async () => {
        setLoading(true);
        setErrorMsg(null);
        try {
            const [batchRes, progRes] = await Promise.all([
                apiClient.get<Batch[]>("/api/v1/admin/batches"),
                apiClient.get<Program[]>("/api/v1/admin/programs"),
            ]);
            const batchList = batchRes.data || [];
            setBatches(batchList);
            setPrograms(progRes.data || []);

            if (batchList.length > 0 && !selectedBatchId) {
                setSelectedBatchId(batchList[0].id);
            }
        } catch (err: any) {
            setErrorMsg(err.message || "Failed to load academic batches");
        } finally {
            setLoading(false);
        }
    };

    const fetchSemesters = async (batchId: string) => {
        setLoadingSemesters(true);
        try {
            const res = await apiClient.get<Semester[]>(`/api/v1/admin/semesters?batchId=${batchId}`);
            setSemesters(res.data || []);
        } catch {
            setSemesters([]);
        } finally {
            setLoadingSemesters(false);
        }
    };

    useEffect(() => {
        fetchData();
    }, []);

    useEffect(() => {
        if (selectedBatchId) {
            fetchSemesters(selectedBatchId);
        } else {
            setSemesters([]);
        }
    }, [selectedBatchId]);

    const programMap = useMemo(() => {
        const map = new Map<string, Program>();
        programs.forEach((p) => map.set(p.id, p));
        return map;
    }, [programs]);

    const selectedBatch = useMemo(() => {
        return batches.find((b) => b.id === selectedBatchId) || null;
    }, [batches, selectedBatchId]);

    // Open Batch Modal
    const openCreateBatchModal = () => {
        setEditingBatch(null);
        const defaultProg = programs[0];
        const defaultProgId = defaultProg?.id || "";
        const curYear = new Date().getFullYear();
        const duration = defaultProg?.durationYears || 4;

        setBatchProgramId(defaultProgId);
        setStartYear(curYear);
        setEndYear(curYear + duration);
        setBatchName(`${curYear}-${curYear + duration}`);
        setCurrentSemester(1);
        setBatchActive(true);
        setIsBatchModalOpen(true);
    };

    const openEditBatchModal = (batch: Batch) => {
        setEditingBatch(batch);
        setBatchProgramId(batch.programId);
        setBatchName(batch.name);
        setStartYear(batch.startYear);
        setEndYear(batch.endYear);
        setCurrentSemester(batch.currentSemester);
        setBatchActive(batch.active);
        setIsBatchModalOpen(true);
    };

    const handleBatchSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setSubmittingBatch(true);
        setErrorMsg(null);
        setSuccessMsg(null);

        const payload = {
            programId: batchProgramId,
            name: batchName.trim(),
            startYear: Number(startYear),
            endYear: Number(endYear),
            currentSemester: Number(currentSemester),
            active: batchActive,
        };

        try {
            if (editingBatch) {
                await apiClient.put(`/api/v1/admin/batches/${editingBatch.id}`, payload);
                setSuccessMsg(`Batch '${payload.name}' updated.`);
            } else {
                const res = await apiClient.post<Batch>("/api/v1/admin/batches", payload);
                setSuccessMsg(`Batch '${payload.name}' created.`);
                if (res.data) setSelectedBatchId(res.data.id);
            }
            setIsBatchModalOpen(false);
            fetchData();
        } catch (err: any) {
            setErrorMsg(err.message || "Failed to save batch");
        } finally {
            setSubmittingBatch(false);
        }
    };

    // Open Semester Modal
    const openCreateSemesterModal = () => {
        if (!selectedBatchId) return;
        setEditingSemester(null);
        const nextSemNum = semesters.length + 1;
        setSemNumber(nextSemNum);
        setSemLabel(`Semester ${nextSemNum}`);
        setSemStartDate("");
        setSemEndDate("");
        setSemCurrent(semesters.length === 0);
        setIsSemModalOpen(true);
    };

    const openEditSemesterModal = (sem: Semester) => {
        setEditingSemester(sem);
        setSemNumber(sem.semesterNumber);
        setSemLabel(sem.label);
        setSemStartDate(sem.startDate || "");
        setSemEndDate(sem.endDate || "");
        setSemCurrent(sem.current);
        setIsSemModalOpen(true);
    };

    const handleSemesterSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!selectedBatchId) return;
        setSubmittingSem(true);
        setErrorMsg(null);
        setSuccessMsg(null);

        const payload = {
            batchId: selectedBatchId,
            semesterNumber: Number(semNumber),
            label: semLabel.trim(),
            startDate: semStartDate || null,
            endDate: semEndDate || null,
            current: semCurrent,
        };

        try {
            if (editingSemester) {
                await apiClient.put(`/api/v1/admin/semesters/${editingSemester.id}`, payload);
                setSuccessMsg(`Semester '${payload.label}' updated.`);
            } else {
                await apiClient.post("/api/v1/admin/semesters", payload);
                setSuccessMsg(`Semester '${payload.label}' added.`);
            }
            setIsSemModalOpen(false);
            fetchSemesters(selectedBatchId);
        } catch (err: any) {
            setErrorMsg(err.message || "Failed to save semester");
        } finally {
            setSubmittingSem(false);
        }
    };

    const executeDelete = async () => {
        if (!itemToDelete) return;
        setDeleting(true);
        setErrorMsg(null);
        setSuccessMsg(null);

        try {
            if (itemToDelete.type === "BATCH") {
                await apiClient.delete(`/api/v1/admin/batches/${itemToDelete.id}`);
                setSuccessMsg(`Batch '${itemToDelete.label}' and its semesters deleted.`);
                if (selectedBatchId === itemToDelete.id) {
                    setSelectedBatchId(null);
                }
                fetchData();
            } else {
                await apiClient.delete(`/api/v1/admin/semesters/${itemToDelete.id}`);
                setSuccessMsg(`Semester '${itemToDelete.label}' removed.`);
                if (selectedBatchId) fetchSemesters(selectedBatchId);
            }
            setItemToDelete(null);
        } catch (err: any) {
            setErrorMsg(err.message || "Failed to delete item");
        } finally {
            setDeleting(false);
        }
    };

    const filteredBatches = useMemo(() => {
        return batches.filter((b) => {
            const matchesSearch = b.name.toLowerCase().includes(searchQuery.toLowerCase());
            const matchesProg = programFilter === "ALL" || b.programId === programFilter;
            return matchesSearch && matchesProg;
        });
    }, [batches, searchQuery, programFilter]);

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
                <span className="text-stone-800 font-semibold">Batches & Semesters</span>
            </div>

            {/* Header */}
            <div className="flex flex-col sm:flex-row sm:items-center justify-between pb-6 mb-8 border-b border-stone-200 gap-4">
                <div>
                    <h1 className="text-2xl font-bold tracking-tight text-stone-900">
                        Batches & Semester Cycles
                    </h1>
                    <p className="text-sm text-stone-500 mt-1">
                        Configure student cohort cycles, academic years, and active semester schedules.
                    </p>
                </div>

                <button
                    onClick={openCreateBatchModal}
                    disabled={programs.length === 0}
                    className="inline-flex items-center gap-2 px-4 py-2.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 disabled:bg-stone-300 disabled:cursor-not-allowed text-white text-xs font-semibold shadow-sm transition-all rounded-xl self-start sm:self-auto"
                >
                    <Plus className="w-4 h-4" />
                    <span>Create Batch</span>
                </button>
            </div>

            {/* Alerts */}
            {successMsg && (
                <div className="mb-6 p-4 border border-emerald-300 bg-emerald-50 text-emerald-900 text-xs flex items-center justify-between rounded-xl">
                    <div className="flex items-center gap-2">
                        <CheckCircle className="w-4 h-4 text-emerald-600 shrink-0" />
                        <span>{successMsg}</span>
                    </div>
                    <button onClick={() => setSuccessMsg(null)}>
                        <X className="w-4 h-4 text-emerald-700" />
                    </button>
                </div>
            )}

            {errorMsg && (
                <div className="mb-6 p-4 border border-rose-300 bg-rose-50 text-rose-900 text-xs flex items-center justify-between rounded-xl">
                    <div className="flex items-center gap-2">
                        <AlertCircle className="w-4 h-4 text-rose-600 shrink-0" />
                        <span>{errorMsg}</span>
                    </div>
                    <button onClick={() => setErrorMsg(null)}>
                        <X className="w-4 h-4 text-rose-700" />
                    </button>
                </div>
            )}

            {/* Toolbar */}
            <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-3 mb-6">
                <div className="relative flex-1">
                    <Search className="w-4 h-4 text-stone-400 absolute inset-y-0 left-3 my-auto pointer-events-none" />
                    <input
                        type="text"
                        value={searchQuery}
                        onChange={(e) => setSearchQuery(e.target.value)}
                        placeholder="Search batches..."
                        className="w-full pl-9 pr-4 py-2 text-xs border border-stone-300 bg-white focus:outline-none focus:ring-2 focus:ring-teal-500 rounded-xl"
                    />
                </div>

                <div className="flex items-center gap-2">
                    <div className="relative shrink-0">
                        <div className="absolute inset-y-0 left-3 flex items-center pointer-events-none text-stone-400">
                            <Filter className="w-3.5 h-3.5" />
                        </div>
                        <select
                            value={programFilter}
                            onChange={(e) => setProgramFilter(e.target.value)}
                            className="pl-8 pr-8 py-2 text-xs border border-stone-300 bg-white focus:outline-none focus:ring-2 focus:ring-teal-500 rounded-xl font-medium cursor-pointer"
                        >
                            <option value="ALL">All Programs ({batches.length})</option>
                            {programs.map((p) => (
                                <option key={p.id} value={p.id}>
                                    {p.code} &bull; {p.name}
                                </option>
                            ))}
                        </select>
                    </div>
                </div>
            </div>

            {/* Split View: Batches on Left, Semesters Timeline on Right */}
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
                {/* Batches Column (5 Cols) */}
                <div className="lg:col-span-5 space-y-3">
                    <div className="flex items-center justify-between pb-2 border-b border-stone-200">
                        <h2 className="text-xs font-bold uppercase tracking-wider text-stone-600">
                            Student Batches ({filteredBatches.length})
                        </h2>
                    </div>

                    {loading ? (
                        <div className="p-8 border border-stone-200 bg-white flex items-center justify-center text-xs text-stone-500 gap-2 rounded-xl">
                            <RefreshCw className="w-4 h-4 animate-spin text-teal-600" />
                            <span>Loading batches...</span>
                        </div>
                    ) : filteredBatches.length === 0 ? (
                        <div className="p-8 border border-dashed border-stone-300 bg-white text-center rounded-xl">
                            <Calendar className="w-8 h-8 text-stone-300 mx-auto mb-2" />
                            <p className="text-xs text-stone-500">No student batches found.</p>
                        </div>
                    ) : (
                        <div className="space-y-2">
                            {filteredBatches.map((batch) => {
                                const prog = programMap.get(batch.programId);
                                const isSelected = selectedBatchId === batch.id;
                                return (
                                    <div
                                        key={batch.id}
                                        onClick={() => setSelectedBatchId(batch.id)}
                                        className={`p-4 border transition-all cursor-pointer rounded-xl flex items-center justify-between ${isSelected
                                                ? "bg-teal-50/70 border-teal-600 shadow-sm"
                                                : "bg-white border-stone-200 hover:border-stone-300"
                                            }`}
                                    >
                                        <div className="flex-1 pr-3">
                                            <div className="flex items-center gap-2 mb-1">
                                                <span className="font-bold text-sm text-stone-900">{batch.name}</span>
                                                <span
                                                    className={`px-1.5 py-0.5 text-[10px] font-mono font-bold uppercase ${batch.active
                                                            ? "bg-emerald-100 text-emerald-800"
                                                            : "bg-stone-200 text-stone-600"
                                                        }`}
                                                >
                                                    {batch.active ? "Active" : "Archived"}
                                                </span>
                                            </div>

                                            <p className="text-xs text-stone-600 mb-2">
                                                {prog ? `${prog.code} - ${prog.name}` : "Program Unlinked"}
                                            </p>

                                            <div className="flex items-center gap-3 text-[11px] text-stone-500 font-mono">
                                                <span>Span: {batch.startYear} - {batch.endYear}</span>
                                                <span>&bull;</span>
                                                <span>Current Sem: {batch.currentSemester}</span>
                                            </div>
                                        </div>

                                        <div className="flex items-center gap-1 shrink-0" onClick={(e) => e.stopPropagation()}>
                                            <button
                                                onClick={() => openEditBatchModal(batch)}
                                                className="p-1.5 text-stone-500 hover:text-teal-700 hover:bg-white border border-transparent hover:border-stone-300 rounded-xl"
                                                title="Edit Batch"
                                            >
                                                <Edit2 className="w-3.5 h-3.5" />
                                            </button>
                                            <button
                                                onClick={() => setItemToDelete({ type: "BATCH", id: batch.id, label: batch.name })}
                                                className="p-1.5 text-stone-500 hover:text-rose-600 hover:bg-white border border-transparent hover:border-rose-200 rounded-xl"
                                                title="Delete Batch"
                                            >
                                                <Trash2 className="w-3.5 h-3.5" />
                                            </button>
                                        </div>
                                    </div>
                                );
                            })}
                        </div>
                    )}
                </div>

                {/* Semesters Timeline Column (7 Cols) */}
                <div className="lg:col-span-7 space-y-3">
                    <div className="flex items-center justify-between pb-2 border-b border-stone-200">
                        <div className="flex items-center gap-2">
                            <h2 className="text-xs font-bold uppercase tracking-wider text-stone-600">
                                Semesters Schedule
                            </h2>
                            {selectedBatch && (
                                <span className="px-2 py-0.5 bg-teal-100 text-teal-900 font-bold text-[11px] rounded-xl">
                                    {selectedBatch.name}
                                </span>
                            )}
                        </div>

                        {selectedBatch && (
                            <button
                                onClick={openCreateSemesterModal}
                                className="inline-flex items-center gap-1.5 px-3 py-1 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold rounded-xl shadow-sm"
                            >
                                <Plus className="w-3.5 h-3.5" />
                                <span>Add Semester</span>
                            </button>
                        )}
                    </div>

                    {!selectedBatch ? (
                        <div className="p-12 border border-dashed border-stone-300 bg-white text-center rounded-xl">
                            <CalendarDays className="w-10 h-10 text-stone-300 mx-auto mb-2" />
                            <p className="text-xs text-stone-500">Select a student batch on the left to configure semesters.</p>
                        </div>
                    ) : loadingSemesters ? (
                        <div className="p-12 border border-stone-200 bg-white flex items-center justify-center text-xs text-stone-500 gap-2 rounded-xl">
                            <RefreshCw className="w-4 h-4 animate-spin text-teal-600" />
                            <span>Loading semesters...</span>
                        </div>
                    ) : semesters.length === 0 ? (
                        <div className="p-10 border border-dashed border-stone-300 bg-white text-center rounded-xl">
                            <CalendarDays className="w-8 h-8 text-stone-300 mx-auto mb-2" />
                            <h3 className="text-xs font-bold text-stone-800 mb-1">No Semesters Configured</h3>
                            <p className="text-xs text-stone-500 mb-4">Add academic terms for {selectedBatch.name}.</p>
                            <button
                                onClick={openCreateSemesterModal}
                                className="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white text-xs font-semibold rounded-xl"
                            >
                                <Plus className="w-3.5 h-3.5" />
                                <span>Add Semester</span>
                            </button>
                        </div>
                    ) : (
                        <div className="border border-stone-200 bg-white shadow-sm overflow-x-auto">
                            <table className="w-full min-w-[520px] text-left text-xs text-stone-700">
                                <thead className="bg-stone-100 border-b border-stone-200 text-[11px] uppercase tracking-wider font-bold text-stone-600">
                                    <tr>
                                        <th className="px-4 py-3">Term</th>
                                        <th className="px-4 py-3">Dates</th>
                                        <th className="px-4 py-3">Status</th>
                                        <th className="px-4 py-3 text-right">Actions</th>
                                    </tr>
                                </thead>
                                <tbody className="divide-y divide-stone-200">
                                    {semesters.map((sem) => (
                                        <tr key={sem.id} className="hover:bg-stone-50 transition-colors">
                                            <td className="px-4 py-3.5">
                                                <div className="font-bold text-stone-900">{sem.label}</div>
                                                <span className="text-[10px] text-stone-400 font-mono">
                                                    Semester {sem.semesterNumber}
                                                </span>
                                            </td>
                                            <td className="px-4 py-3.5 text-stone-600 font-mono text-[11px]">
                                                {sem.startDate && sem.endDate
                                                    ? `${sem.startDate} - ${sem.endDate}`
                                                    : "Unscheduled"}
                                            </td>
                                            <td className="px-4 py-3.5">
                                                {sem.current ? (
                                                    <span className="inline-flex items-center gap-1 px-2 py-0.5 bg-emerald-100 text-emerald-800 text-[10px] font-bold uppercase rounded-xl">
                                                        <Check className="w-3 h-3 text-emerald-700" />
                                                        Active Term
                                                    </span>
                                                ) : (
                                                    <span className="text-stone-400 text-[10px] uppercase font-mono">
                                                        Inactive
                                                    </span>
                                                )}
                                            </td>
                                            <td className="px-4 py-3.5 text-right whitespace-nowrap">
                                                <div className="inline-flex items-center gap-1">
                                                    <button
                                                        onClick={() => openEditSemesterModal(sem)}
                                                        className="p-1.5 text-stone-500 hover:text-teal-700 hover:bg-stone-100 border border-transparent hover:border-stone-300 rounded-xl"
                                                        title="Edit Semester"
                                                    >
                                                        <Edit2 className="w-3.5 h-3.5" />
                                                    </button>
                                                    <button
                                                        onClick={() => setItemToDelete({ type: "SEMESTER", id: sem.id, label: sem.label })}
                                                        className="p-1.5 text-stone-500 hover:text-rose-600 hover:bg-rose-50 border border-transparent hover:border-rose-200 rounded-xl"
                                                        title="Delete Semester"
                                                    >
                                                        <Trash2 className="w-3.5 h-3.5" />
                                                    </button>
                                                </div>
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </div>
            </div>

            {/* Batch Modal */}
            {isBatchModalOpen && (
                <div className="fixed inset-0 z-50 bg-stone-900/50 backdrop-blur-sm flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 shadow-2xl w-full max-w-md p-6 rounded-xl max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between pb-4 mb-4 border-b border-stone-200">
                            <h3 className="font-bold text-base text-stone-900">
                                {editingBatch ? `Edit Batch: ${editingBatch.name}` : "Create Student Batch"}
                            </h3>
                            <button onClick={() => setIsBatchModalOpen(false)}>
                                <X className="w-4 h-4 text-stone-500" />
                            </button>
                        </div>

                        <form onSubmit={handleBatchSubmit} className="space-y-4">
                            <div>
                                <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                    Degree Program
                                </label>
                                <select
                                    required
                                    value={batchProgramId}
                                    onChange={(e) => {
                                        const pid = e.target.value;
                                        setBatchProgramId(pid);
                                        const p = programMap.get(pid);
                                        if (p) {
                                            setEndYear(startYear + p.durationYears);
                                            setBatchName(`${startYear}-${startYear + p.durationYears}`);
                                        }
                                    }}
                                    className="w-full px-3 py-2 text-xs border border-stone-300 bg-white focus:outline-none focus:ring-2 focus:ring-teal-500 rounded-xl font-medium cursor-pointer"
                                >
                                    {programs.map((p) => (
                                        <option key={p.id} value={p.id}>
                                            {p.code} &bull; {p.name} ({p.durationYears} Years)
                                        </option>
                                    ))}
                                </select>
                            </div>

                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                        Start Year
                                    </label>
                                    <input
                                        type="number"
                                        required
                                        min={1990}
                                        max={2100}
                                        value={startYear}
                                        onChange={(e) => {
                                            const y = Number(e.target.value);
                                            setStartYear(y);
                                            const p = programMap.get(batchProgramId);
                                            const duration = p?.durationYears || 4;
                                            setEndYear(y + duration);
                                            setBatchName(`${y}-${y + duration}`);
                                        }}
                                        className="w-full px-3 py-2 text-xs border border-stone-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-teal-500 font-mono"
                                    />
                                </div>
                                <div>
                                    <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                        End Year
                                    </label>
                                    <input
                                        type="number"
                                        required
                                        min={1990}
                                        max={2100}
                                        value={endYear}
                                        onChange={(e) => setEndYear(Number(e.target.value))}
                                        className="w-full px-3 py-2 text-xs border border-stone-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-teal-500 font-mono"
                                    />
                                </div>
                            </div>

                            <div>
                                <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                    Batch Name / Cohort Label
                                </label>
                                <input
                                    type="text"
                                    required
                                    value={batchName}
                                    onChange={(e) => setBatchName(e.target.value)}
                                    placeholder="Enter batch name"
                                    className="w-full px-3 py-2 text-xs border border-stone-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-teal-500 font-medium"
                                />
                            </div>

                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                        Current Semester
                                    </label>
                                    <input
                                        type="number"
                                        required
                                        min={1}
                                        max={20}
                                        value={currentSemester}
                                        onChange={(e) => setCurrentSemester(Number(e.target.value))}
                                        className="w-full px-3 py-2 text-xs border border-stone-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-teal-500 font-mono"
                                    />
                                </div>
                                <div className="flex items-center pt-5">
                                    <label className="inline-flex items-center gap-2 cursor-pointer text-xs font-bold text-stone-700">
                                        <input
                                            type="checkbox"
                                            checked={batchActive}
                                            onChange={(e) => setBatchActive(e.target.checked)}
                                            className="w-4 h-4 rounded-xl text-teal-600"
                                        />
                                        <span>Active Cohort</span>
                                    </label>
                                </div>
                            </div>

                            <div className="pt-4 border-t border-stone-200 flex justify-end gap-2.5">
                                <button
                                    type="button"
                                    onClick={() => setIsBatchModalOpen(false)}
                                    className="px-4 py-2 border border-stone-300 text-stone-700 text-xs font-semibold rounded-xl"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    disabled={submittingBatch}
                                    className="inline-flex items-center gap-1.5 px-4 py-2 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold rounded-xl"
                                >
                                    {submittingBatch && <RefreshCw className="w-3.5 h-3.5 animate-spin" />}
                                    <span>{editingBatch ? "Update Batch" : "Create Batch"}</span>
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* Semester Modal */}
            {isSemModalOpen && (
                <div className="fixed inset-0 z-50 bg-stone-900/50 backdrop-blur-sm flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 shadow-2xl w-full max-w-md p-6 rounded-xl max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between pb-4 mb-4 border-b border-stone-200">
                            <h3 className="font-bold text-base text-stone-900">
                                {editingSemester ? `Edit ${editingSemester.label}` : "Add Semester Term"}
                            </h3>
                            <button onClick={() => setIsSemModalOpen(false)}>
                                <X className="w-4 h-4 text-stone-500" />
                            </button>
                        </div>

                        <form onSubmit={handleSemesterSubmit} className="space-y-4">
                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                        Semester Number
                                    </label>
                                    <input
                                        type="number"
                                        required
                                        min={1}
                                        max={20}
                                        value={semNumber}
                                        onChange={(e) => {
                                            const n = Number(e.target.value);
                                            setSemNumber(n);
                                            setSemLabel(`Semester ${n}`);
                                        }}
                                        className="w-full px-3 py-2 text-xs border border-stone-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-teal-500 font-mono"
                                    />
                                </div>
                                <div>
                                    <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                        Term Label
                                    </label>
                                    <input
                                        type="text"
                                        required
                                        value={semLabel}
                                        onChange={(e) => setSemLabel(e.target.value)}
                                        placeholder="Semester label"
                                        className="w-full px-3 py-2 text-xs border border-stone-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-teal-500 font-medium"
                                    />
                                </div>
                            </div>

                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                        Start Date
                                    </label>
                                    <input
                                        type="date"
                                        value={semStartDate}
                                        onChange={(e) => setSemStartDate(e.target.value)}
                                        className="w-full px-3 py-2 text-xs border border-stone-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-teal-500 font-mono"
                                    />
                                </div>
                                <div>
                                    <label className="block text-xs font-bold text-stone-700 uppercase tracking-wider mb-1.5">
                                        End Date
                                    </label>
                                    <input
                                        type="date"
                                        value={semEndDate}
                                        onChange={(e) => setSemEndDate(e.target.value)}
                                        className="w-full px-3 py-2 text-xs border border-stone-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-teal-500 font-mono"
                                    />
                                </div>
                            </div>

                            <div className="pt-2">
                                <label className="inline-flex items-center gap-2 cursor-pointer text-xs font-bold text-stone-700">
                                    <input
                                        type="checkbox"
                                        checked={semCurrent}
                                        onChange={(e) => setSemCurrent(e.target.checked)}
                                        className="w-4 h-4 rounded-xl text-teal-600"
                                    />
                                    <span>Set as Active / Current Term</span>
                                </label>
                            </div>

                            <div className="pt-4 border-t border-stone-200 flex justify-end gap-2.5">
                                <button
                                    type="button"
                                    onClick={() => setIsSemModalOpen(false)}
                                    className="px-4 py-2 border border-stone-300 text-stone-700 text-xs font-semibold rounded-xl"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    disabled={submittingSem}
                                    className="inline-flex items-center gap-1.5 px-4 py-2 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold rounded-xl"
                                >
                                    {submittingSem && <RefreshCw className="w-3.5 h-3.5 animate-spin" />}
                                    <span>{editingSemester ? "Update Term" : "Save Term"}</span>
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* Delete Confirmation Modal */}
            {itemToDelete && (
                <div className="fixed inset-0 z-50 bg-stone-900/50 backdrop-blur-sm flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 shadow-2xl w-full max-w-md p-6 rounded-xl max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center gap-3 mb-4">
                            <div className="w-10 h-10 border border-rose-300 bg-rose-50 text-rose-700 flex items-center justify-center shrink-0">
                                <Trash2 className="w-5 h-5" />
                            </div>
                            <div>
                                <h3 className="font-bold text-stone-900 text-base">
                                    Delete {itemToDelete.type === "BATCH" ? "Student Batch" : "Semester Term"}
                                </h3>
                                <p className="text-xs text-stone-500">Action cannot be reversed</p>
                            </div>
                        </div>

                        <p className="text-xs text-stone-600 mb-6 leading-relaxed">
                            Are you sure you want to permanently delete{" "}
                            <strong className="text-stone-900">{itemToDelete.label}</strong>?{" "}
                            {itemToDelete.type === "BATCH" &&
                                "All associated semester schedules for this batch will also be removed."}
                        </p>

                        <div className="flex items-center justify-end gap-2.5 border-t border-stone-200 pt-4">
                            <button
                                type="button"
                                disabled={deleting}
                                onClick={() => setItemToDelete(null)}
                                className="px-4 py-2 border border-stone-300 text-stone-700 text-xs font-semibold rounded-xl"
                            >
                                Cancel
                            </button>
                            <button
                                type="button"
                                disabled={deleting}
                                onClick={executeDelete}
                                className="inline-flex items-center gap-1.5 px-4 py-2 bg-rose-600 hover:bg-rose-700 text-white text-xs font-semibold rounded-xl"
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