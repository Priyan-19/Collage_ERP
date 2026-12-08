"use client";

import { useEffect, useState } from "react";
import { apiClient } from "@/lib/api-client";
import { Briefcase, Plus, Trash2, Award, X, CheckCircle2, AlertCircle } from "lucide-react";

interface PlacementDrive {
    id: string;
    companyName: string;
    jobRole: string;
    packageLpa: number | null;
    driveDate: string;
    description: string | null;
    applicantsCount: number;
    offersCount: number;
}

interface PlacementApplication {
    id: string;
    driveId: string;
    studentId: string;
    studentRegNo: string;
    studentName: string;
    departmentCode: string;
    status: "APPLIED" | "IN_PROGRESS" | "SELECTED" | "ELIMINATED";
    roundsCleared: number;
    eliminatedRound: string | null;
    offerLetterReceived: boolean;
    offerPackage: string | null;
    remarks: string | null;
}

interface StudentOption {
    id: string;
    regNo: string;
    fullName: string;
}

export default function PlacementsPage() {
    const [drives, setDrives] = useState<PlacementDrive[]>([]);
    const [selectedDrive, setSelectedDrive] = useState<PlacementDrive | null>(null);
    const [applications, setApplications] = useState<PlacementApplication[]>([]);
    const [students, setStudents] = useState<StudentOption[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [success, setSuccess] = useState<string | null>(null);

    const [isDriveModalOpen, setIsDriveModalOpen] = useState(false);
    const [driveForm, setDriveForm] = useState({
        companyName: "",
        jobRole: "",
        packageLpa: "",
        driveDate: new Date().toISOString().slice(0, 10),
        description: "",
    });

    const [appForm, setAppForm] = useState({
        studentId: "",
        status: "IN_PROGRESS" as PlacementApplication["status"],
        roundsCleared: 1,
        eliminatedRound: "",
        offerLetterReceived: false,
        offerPackage: "",
        remarks: "",
    });

    const loadAll = async () => {
        setLoading(true);
        setError(null);
        try {
            const [dRes, sRes] = await Promise.all([
                apiClient.get<PlacementDrive[]>("/api/v1/admin/placements/drives"),
                apiClient.get<StudentOption[]>("/api/v1/admin/students"),
            ]);
            const list = dRes.data || [];
            setDrives(list);
            setStudents(sRes.data || []);
            if (list.length > 0 && !selectedDrive) {
                setSelectedDrive(list[0]);
            }
        } catch (err: any) {
            setError(err.message || "Failed to load placement drives");
        } finally {
            setLoading(false);
        }
    };

    const loadApplications = async (driveId: string) => {
        try {
            const res = await apiClient.get<PlacementApplication[]>(
                `/api/v1/admin/placements/drives/${driveId}/applications`
            );
            setApplications(res.data || []);
        } catch {
            setApplications([]);
        }
    };

    useEffect(() => {
        loadAll();
    }, []);

    useEffect(() => {
        if (selectedDrive) {
            loadApplications(selectedDrive.id);
        } else {
            setApplications([]);
        }
    }, [selectedDrive]);

    const handleCreateDrive = async (e: React.FormEvent) => {
        e.preventDefault();
        setError(null);
        try {
            const res = await apiClient.post<PlacementDrive>("/api/v1/admin/placements/drives", {
                companyName: driveForm.companyName.trim(),
                jobRole: driveForm.jobRole.trim(),
                packageLpa: driveForm.packageLpa ? Number(driveForm.packageLpa) : null,
                driveDate: driveForm.driveDate,
                description: driveForm.description.trim() || null,
            });
            setIsDriveModalOpen(false);
            setDriveForm({
                companyName: "",
                jobRole: "",
                packageLpa: "",
                driveDate: new Date().toISOString().slice(0, 10),
                description: "",
            });
            setSuccess("Placement drive created.");
            await loadAll();
            setSelectedDrive(res.data);
        } catch (err: any) {
            setError(err.message || "Failed to create drive");
        }
    };

    const handleDeleteDrive = async (id: string) => {
        try {
            await apiClient.delete(`/api/v1/admin/placements/drives/${id}`);
            if (selectedDrive?.id === id) setSelectedDrive(null);
            await loadAll();
        } catch (err: any) {
            setError(err.message || "Failed to delete drive");
        }
    };

    const handleSaveApplication = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!selectedDrive || !appForm.studentId) return;
        setError(null);
        try {
            const res = await apiClient.post<PlacementApplication[]>(
                `/api/v1/admin/placements/drives/${selectedDrive.id}/applications`,
                {
                    studentId: appForm.studentId,
                    status: appForm.status,
                    roundsCleared: Number(appForm.roundsCleared),
                    eliminatedRound: appForm.status === "ELIMINATED" ? appForm.eliminatedRound.trim() : null,
                    offerLetterReceived: appForm.offerLetterReceived,
                    offerPackage: appForm.offerPackage.trim() || null,
                    remarks: appForm.remarks.trim() || null,
                }
            );
            setApplications(res.data || []);
            setSuccess("Student placement progress updated.");
            await loadAll();
        } catch (err: any) {
            setError(err.message || "Failed to update student placement");
        }
    };

    return (
        <div className="p-4 sm:p-6 w-full space-y-6">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-stone-200 pb-5">
                <div>
                    <h1 className="text-xl font-bold text-stone-900">Campus Placements</h1>
                    <p className="text-xs text-stone-500 mt-1">
                        Track company drives, student rounds cleared, elimination rounds, and offer letters.
                    </p>
                </div>
                <button
                    onClick={() => setIsDriveModalOpen(true)}
                    className="inline-flex items-center gap-2 px-4 py-2 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold cursor-pointer self-start sm:self-auto"
                >
                    <Plus className="w-4 h-4" />
                    <span>Add Placement Drive</span>
                </button>
            </div>

            {success && (
                <div className="p-3 bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4 text-emerald-600" />
                    <span>{success}</span>
                </div>
            )}
            {error && (
                <div className="p-3 bg-rose-50 border border-rose-200 text-rose-800 text-xs flex items-center gap-2">
                    <AlertCircle className="w-4 h-4 text-rose-600" />
                    <span>{error}</span>
                </div>
            )}

            <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
                {/* Drives List */}
                <div className="lg:col-span-4 space-y-2.5">
                    <h2 className="text-xs font-bold uppercase tracking-wider text-stone-600">
                        Placement Drives ({drives.length})
                    </h2>
                    {loading ? (
                        <p className="text-xs text-stone-500">Loading...</p>
                    ) : drives.length === 0 ? (
                        <div className="p-6 bg-white border border-dashed border-stone-300 text-xs text-stone-500 text-center">
                            No placement drives added yet.
                        </div>
                    ) : (
                        drives.map((d) => (
                            <div
                                key={d.id}
                                onClick={() => setSelectedDrive(d)}
                                className={`p-4 border cursor-pointer transition-all ${
                                    selectedDrive?.id === d.id
                                        ? "bg-teal-50/70 border-teal-700"
                                        : "bg-white border-stone-200 hover:border-teal-400"
                                }`}
                            >
                                <div className="flex items-start justify-between gap-2">
                                    <div>
                                        <p className="font-bold text-sm text-stone-900">{d.companyName}</p>
                                        <p className="text-xs text-stone-600">{d.jobRole}</p>
                                    </div>
                                    <button
                                        type="button"
                                        onClick={(e) => {
                                            e.stopPropagation();
                                            handleDeleteDrive(d.id);
                                        }}
                                        className="text-stone-400 hover:text-rose-600 p-1"
                                        title="Delete drive"
                                    >
                                        <Trash2 className="w-3.5 h-3.5" />
                                    </button>
                                </div>
                                <div className="mt-2 flex items-center justify-between text-[11px] text-stone-500">
                                    <span>{d.driveDate}</span>
                                    <span>
                                        {d.applicantsCount} attended &bull; {d.offersCount} offers
                                    </span>
                                </div>
                            </div>
                        ))
                    )}
                </div>

                {/* Selected Drive Student Tracker */}
                <div className="lg:col-span-8 space-y-4">
                    {!selectedDrive ? (
                        <div className="p-10 bg-white border border-dashed border-stone-300 text-center text-xs text-stone-500">
                            <Briefcase className="w-8 h-8 text-stone-300 mx-auto mb-2" />
                            Select a placement drive to record student round progress and offer letters.
                        </div>
                    ) : (
                        <>
                            {/* Record / Update Student Progress Form */}
                            <form
                                onSubmit={handleSaveApplication}
                                className="p-4 bg-white border border-stone-200 space-y-3"
                            >
                                <h3 className="text-xs font-bold uppercase tracking-wider text-stone-700">
                                    Update Student Round Progress — {selectedDrive.companyName}
                                </h3>
                                <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-xs">
                                    <select
                                        required
                                        value={appForm.studentId}
                                        onChange={(e) => setAppForm({ ...appForm, studentId: e.target.value })}
                                        className="px-3 py-2 border border-stone-300 bg-white"
                                    >
                                        <option value="">Select Student...</option>
                                        {students.map((s) => (
                                            <option key={s.id} value={s.id}>
                                                {s.regNo} — {s.fullName}
                                            </option>
                                        ))}
                                    </select>
                                    <select
                                        value={appForm.status}
                                        onChange={(e) =>
                                            setAppForm({
                                                ...appForm,
                                                status: e.target.value as PlacementApplication["status"],
                                            })
                                        }
                                        className="px-3 py-2 border border-stone-300 bg-white"
                                    >
                                        <option value="APPLIED">APPLIED</option>
                                        <option value="IN_PROGRESS">IN_PROGRESS</option>
                                        <option value="SELECTED">SELECTED</option>
                                        <option value="ELIMINATED">ELIMINATED</option>
                                    </select>
                                    <input
                                        type="number"
                                        min={0}
                                        value={appForm.roundsCleared}
                                        onChange={(e) =>
                                            setAppForm({ ...appForm, roundsCleared: Number(e.target.value) })
                                        }
                                        placeholder="Rounds Cleared"
                                        className="px-3 py-2 border border-stone-300"
                                    />
                                </div>
                                <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-xs items-center">
                                    <input
                                        type="text"
                                        disabled={appForm.status !== "ELIMINATED"}
                                        value={appForm.eliminatedRound}
                                        onChange={(e) => setAppForm({ ...appForm, eliminatedRound: e.target.value })}
                                        placeholder="Eliminated Round (e.g. Round 2 Tech)"
                                        className="px-3 py-2 border border-stone-300 disabled:bg-stone-100"
                                    />
                                    <input
                                        type="text"
                                        value={appForm.offerPackage}
                                        onChange={(e) => setAppForm({ ...appForm, offerPackage: e.target.value })}
                                        placeholder="Offer Package (e.g. 6.5 LPA)"
                                        className="px-3 py-2 border border-stone-300"
                                    />
                                    <label className="inline-flex items-center gap-2 font-semibold text-stone-700 cursor-pointer">
                                        <input
                                            type="checkbox"
                                            checked={appForm.offerLetterReceived}
                                            onChange={(e) =>
                                                setAppForm({ ...appForm, offerLetterReceived: e.target.checked })
                                            }
                                        />
                                        <span>Offer Letter Received</span>
                                    </label>
                                </div>
                                <div className="flex justify-end">
                                    <button
                                        type="submit"
                                        className="px-4 py-2 bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white text-xs font-semibold cursor-pointer"
                                    >
                                        Save Student Status
                                    </button>
                                </div>
                            </form>

                            {/* Applications Table */}
                            <div className="bg-white border border-stone-200 overflow-x-auto">
                                <table className="w-full min-w-[600px] text-left text-xs text-stone-700">
                                    <thead className="bg-stone-100 border-b border-stone-200 uppercase font-bold text-[11px] text-stone-600">
                                        <tr>
                                            <th className="px-4 py-3">Student</th>
                                            <th className="px-4 py-3">Status</th>
                                            <th className="px-4 py-3">Rounds Cleared</th>
                                            <th className="px-4 py-3">Eliminated Round</th>
                                            <th className="px-4 py-3">Offer Letter</th>
                                        </tr>
                                    </thead>
                                    <tbody className="divide-y divide-stone-200">
                                        {applications.length === 0 ? (
                                            <tr>
                                                <td colSpan={5} className="px-4 py-8 text-center text-stone-500">
                                                    No students recorded for this drive yet.
                                                </td>
                                            </tr>
                                        ) : (
                                            applications.map((a) => (
                                                <tr key={a.id}>
                                                    <td className="px-4 py-3">
                                                        <div className="font-bold text-stone-900">{a.studentName}</div>
                                                        <div className="font-mono text-[11px] text-stone-500">
                                                            {a.studentRegNo} &bull; {a.departmentCode}
                                                        </div>
                                                    </td>
                                                    <td className="px-4 py-3 font-semibold">{a.status}</td>
                                                    <td className="px-4 py-3 font-mono">{a.roundsCleared}</td>
                                                    <td className="px-4 py-3">{a.eliminatedRound || "—"}</td>
                                                    <td className="px-4 py-3">
                                                        {a.offerLetterReceived ? (
                                                            <span className="inline-flex items-center gap-1 text-emerald-700 font-bold">
                                                                <Award className="w-3.5 h-3.5" />
                                                                Yes {a.offerPackage ? `(${a.offerPackage})` : ""}
                                                            </span>
                                                        ) : (
                                                            <span className="text-stone-400">No</span>
                                                        )}
                                                    </td>
                                                </tr>
                                            ))
                                        )}
                                    </tbody>
                                </table>
                            </div>
                        </>
                    )}
                </div>
            </div>

            {isDriveModalOpen && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 w-full max-w-md p-5 space-y-4 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <h2 className="text-sm font-bold text-stone-900">Add Placement Drive</h2>
                            <button onClick={() => setIsDriveModalOpen(false)} className="text-stone-400 hover:text-stone-700">
                                <X className="w-4 h-4" />
                            </button>
                        </div>
                        <form onSubmit={handleCreateDrive} className="space-y-3 text-xs">
                            <input
                                type="text"
                                required
                                value={driveForm.companyName}
                                onChange={(e) => setDriveForm({ ...driveForm, companyName: e.target.value })}
                                placeholder="Company Name (e.g. TCS, Zoho)"
                                className="w-full px-3 py-2 border border-stone-300"
                            />
                            <input
                                type="text"
                                required
                                value={driveForm.jobRole}
                                onChange={(e) => setDriveForm({ ...driveForm, jobRole: e.target.value })}
                                placeholder="Job Role (e.g. Software Engineer)"
                                className="w-full px-3 py-2 border border-stone-300"
                            />
                            <div className="grid grid-cols-2 gap-3">
                                <input
                                    type="number"
                                    step="0.1"
                                    value={driveForm.packageLpa}
                                    onChange={(e) => setDriveForm({ ...driveForm, packageLpa: e.target.value })}
                                    placeholder="Package (LPA)"
                                    className="w-full px-3 py-2 border border-stone-300"
                                />
                                <input
                                    type="date"
                                    required
                                    value={driveForm.driveDate}
                                    onChange={(e) => setDriveForm({ ...driveForm, driveDate: e.target.value })}
                                    className="w-full px-3 py-2 border border-stone-300"
                                />
                            </div>
                            <textarea
                                rows={2}
                                value={driveForm.description}
                                onChange={(e) => setDriveForm({ ...driveForm, description: e.target.value })}
                                placeholder="Drive notes / eligibility"
                                className="w-full px-3 py-2 border border-stone-300"
                            />
                            <div className="flex justify-end gap-2 pt-2">
                                <button
                                    type="button"
                                    onClick={() => setIsDriveModalOpen(false)}
                                    className="px-3 py-2 border border-stone-300 text-stone-700 font-semibold"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    className="px-4 py-2 bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white font-semibold"
                                >
                                    Create Drive
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
}
