"use client";

import { useEffect, useState, useMemo } from "react";
import { apiClient } from "@/lib/api-client";
import {
    FileCheck2,
    Check,
    X,
    ExternalLink,
    AlertCircle,
    CheckCircle2,
    Clock,
} from "lucide-react";

interface LeaveOdItem {
    id: string;
    studentId: string;
    studentRegNo: string;
    studentName: string;
    departmentCode: string;
    requestType: "MEDICAL_LEAVE" | "PERSONAL_LEAVE" | "ON_DUTY";
    fromDate: string;
    toDate: string;
    reason: string;
    proofKey: string | null;
    approvalStage: "PENDING_MENTOR" | "PENDING_HOD" | "APPROVED" | "REJECTED";
    mentorRemarks: string | null;
    hodRemarks: string | null;
    createdAt: string;
}

export default function LeaveOdApprovalInboxPage() {
    const [requests, setRequests] = useState<LeaveOdItem[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [successMessage, setSuccessMessage] = useState<string | null>(null);

    const [stageFilter, setStageFilter] = useState<string>("ALL");
    const [reviewTarget, setReviewTarget] = useState<{
        item: LeaveOdItem;
        roleStage: "MENTOR" | "HOD";
        decision: "APPROVE" | "REJECT";
    } | null>(null);
    const [remarks, setRemarks] = useState("");
    const [submitting, setSubmitting] = useState(false);

    const loadRequests = async () => {
        try {
            setLoading(true);
            setError(null);
            const res = await apiClient.get<LeaveOdItem[]>("/api/v1/staff/leave-od");
            setRequests(res.data || []);
        } catch (err: any) {
            setError(err.message || "Failed to load Leave & OD requests");
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        loadRequests();
    }, []);

    const filteredRequests = useMemo(() => {
        if (stageFilter === "ALL") return requests;
        return requests.filter((r) => r.approvalStage === stageFilter);
    }, [requests, stageFilter]);

    const openProof = async (objectKey: string) => {
        try {
            const res = await apiClient.get<{ downloadUrl: string }>(
                `/api/v1/storage/presign-download?objectKey=${encodeURIComponent(objectKey)}`
            );
            window.open(res.data.downloadUrl, "_blank", "noopener,noreferrer");
        } catch (err: any) {
            setError(err.message || "Failed to open proof document");
        }
    };

    const submitDecision = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!reviewTarget) return;
        setSubmitting(true);
        setError(null);
        try {
            const endpoint =
                reviewTarget.roleStage === "MENTOR"
                    ? `/api/v1/staff/leave-od/${reviewTarget.item.id}/mentor-decision`
                    : `/api/v1/staff/leave-od/${reviewTarget.item.id}/hod-decision`;

            const res = await apiClient.post<{ syncedAttendanceCount: number }>(endpoint, {
                decision: reviewTarget.decision,
                remarks: remarks.trim() || null,
            });

            setReviewTarget(null);
            setRemarks("");
            if (reviewTarget.roleStage === "HOD" && reviewTarget.decision === "APPROVE") {
                setSuccessMessage(
                    `HOD approved request. Auto-synced ${res.data.syncedAttendanceCount} period attendance record(s).`
                );
            } else {
                setSuccessMessage(`Decision (${reviewTarget.decision}) recorded.`);
            }
            setTimeout(() => setSuccessMessage(null), 5000);
            await loadRequests();
        } catch (err: any) {
            setError(err.message || "Failed to submit decision");
        } finally {
            setSubmitting(false);
        }
    };

    const stageBadge = (stage: LeaveOdItem["approvalStage"]) => {
        switch (stage) {
            case "PENDING_MENTOR":
                return "bg-stone-50 text-stone-800 border-stone-300";
            case "PENDING_HOD":
                return "bg-teal-50 text-teal-800 border-teal-300";
            case "APPROVED":
                return "bg-emerald-50 text-emerald-800 border-emerald-300";
            default:
                return "bg-rose-50 text-rose-800 border-rose-300";
        }
    };

    return (
        <div className="p-4 sm:p-6 w-full space-y-6">
            <div className="border-b border-stone-200 pb-5">
                <h1 className="text-xl font-bold tracking-tight text-stone-900">
                    Leave & On-Duty (OD) Approval Inbox
                </h1>
                <p className="text-xs text-stone-500 mt-1">
                    Two-stage Mentor ? HOD review workflow. Final HOD approval automatically syncs matching period attendance to OD or LEAVE.
                </p>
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

            {/* Stage Filter Tabs */}
            <div className="flex flex-wrap gap-1 bg-white p-2 border border-stone-200 rounded-xl">
                {["ALL", "PENDING_MENTOR", "PENDING_HOD", "APPROVED", "REJECTED"].map((stage) => (
                    <button
                        key={stage}
                        onClick={() => setStageFilter(stage)}
                        className={`px-3 py-1.5 text-xs font-mono font-semibold rounded-xl ${stageFilter === stage
                                ? "bg-gradient-to-r from-[#0b2b26] to-teal-700 text-white"
                                : "text-stone-600 hover:bg-stone-100"
                            }`}
                    >
                        {stage}
                    </button>
                ))}
            </div>

            {/* Table */}
            <div className="border border-stone-200 bg-white rounded-xl overflow-x-auto">
                {loading ? (
                    <div className="py-16 text-center text-xs text-stone-500">
                        Loading Leave & OD requests...
                    </div>
                ) : filteredRequests.length === 0 ? (
                    <div className="py-16 text-center text-stone-500 space-y-2">
                        <FileCheck2 className="w-8 h-8 mx-auto text-stone-400 stroke-1" />
                        <p className="text-xs font-semibold text-stone-700">
                            No Leave or OD requests in this queue.
                        </p>
                    </div>
                ) : (
                    <table className="w-full text-left border-collapse text-xs">
                        <thead>
                            <tr className="bg-stone-50 border-b border-stone-200 text-stone-600 uppercase font-mono text-[10px]">
                                <th className="py-2.5 px-4">Student</th>
                                <th className="py-2.5 px-4">Type & Dates</th>
                                <th className="py-2.5 px-4">Reason</th>
                                <th className="py-2.5 px-4">Proof</th>
                                <th className="py-2.5 px-4">Stage</th>
                                <th className="py-2.5 px-4 text-right">Actions</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-stone-100">
                            {filteredRequests.map((item) => (
                                <tr key={item.id} className="hover:bg-stone-50/60">
                                    <td className="py-3 px-4">
                                        <div className="font-mono font-bold text-stone-900">
                                            {item.studentRegNo}
                                        </div>
                                        <div className="font-semibold text-stone-800">{item.studentName}</div>
                                        <div className="text-[10px] font-mono text-stone-500">
                                            {item.departmentCode}
                                        </div>
                                    </td>
                                    <td className="py-3 px-4">
                                        <div className="font-mono font-bold text-stone-800">
                                            {item.requestType}
                                        </div>
                                        <div className="text-[11px] font-mono text-stone-500 flex items-center gap-1 mt-0.5">
                                            <Clock className="w-3 h-3" />
                                            <span>
                                                {item.fromDate} ? {item.toDate}
                                            </span>
                                        </div>
                                    </td>
                                    <td className="py-3 px-4 max-w-xs">
                                        <p className="text-stone-700">{item.reason}</p>
                                        {item.mentorRemarks && (
                                            <p className="text-[10px] text-stone-500 mt-1">
                                                Mentor: {item.mentorRemarks}
                                            </p>
                                        )}
                                        {item.hodRemarks && (
                                            <p className="text-[10px] text-stone-500">
                                                HOD: {item.hodRemarks}
                                            </p>
                                        )}
                                    </td>
                                    <td className="py-3 px-4">
                                        {item.proofKey ? (
                                            <button
                                                onClick={() => openProof(item.proofKey!)}
                                                className="inline-flex items-center gap-1 text-teal-700 hover:underline font-semibold text-[11px]"
                                            >
                                                <ExternalLink className="w-3 h-3" />
                                                <span>View Proof</span>
                                            </button>
                                        ) : (
                                            <span className="text-stone-400">—</span>
                                        )}
                                    </td>
                                    <td className="py-3 px-4">
                                        <span
                                            className={`px-2 py-0.5 text-[10px] font-mono font-bold border rounded-xl ${stageBadge(
                                                item.approvalStage
                                            )}`}
                                        >
                                            {item.approvalStage}
                                        </span>
                                    </td>
                                    <td className="py-3 px-4 text-right space-x-1 whitespace-nowrap">
                                        {item.approvalStage === "PENDING_MENTOR" && (
                                            <>
                                                <button
                                                    onClick={() => {
                                                        setRemarks("");
                                                        setReviewTarget({
                                                            item,
                                                            roleStage: "MENTOR",
                                                            decision: "APPROVE",
                                                        });
                                                    }}
                                                    className="inline-flex items-center gap-1 px-2.5 py-1 bg-emerald-600 hover:bg-emerald-700 text-white text-[11px] font-semibold rounded-xl"
                                                >
                                                    <Check className="w-3 h-3" />
                                                    <span>Mentor Approve</span>
                                                </button>
                                                <button
                                                    onClick={() => {
                                                        setRemarks("");
                                                        setReviewTarget({
                                                            item,
                                                            roleStage: "MENTOR",
                                                            decision: "REJECT",
                                                        });
                                                    }}
                                                    className="inline-flex items-center gap-1 px-2.5 py-1 border border-rose-300 text-rose-700 hover:bg-rose-50 text-[11px] font-semibold rounded-xl"
                                                >
                                                    <X className="w-3 h-3" />
                                                    <span>Reject</span>
                                                </button>
                                            </>
                                        )}
                                        {item.approvalStage === "PENDING_HOD" && (
                                            <>
                                                <button
                                                    onClick={() => {
                                                        setRemarks("");
                                                        setReviewTarget({
                                                            item,
                                                            roleStage: "HOD",
                                                            decision: "APPROVE",
                                                        });
                                                    }}
                                                    className="inline-flex items-center gap-1 px-2.5 py-1 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-[11px] font-semibold rounded-xl"
                                                >
                                                    <Check className="w-3 h-3" />
                                                    <span>HOD Approve & Sync</span>
                                                </button>
                                                <button
                                                    onClick={() => {
                                                        setRemarks("");
                                                        setReviewTarget({
                                                            item,
                                                            roleStage: "HOD",
                                                            decision: "REJECT",
                                                        });
                                                    }}
                                                    className="inline-flex items-center gap-1 px-2.5 py-1 border border-rose-300 text-rose-700 hover:bg-rose-50 text-[11px] font-semibold rounded-xl"
                                                >
                                                    <X className="w-3 h-3" />
                                                    <span>Reject</span>
                                                </button>
                                            </>
                                        )}
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                )}
            </div>

            {/* Decision Modal */}
            {reviewTarget && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 w-full max-w-md shadow-xl rounded-xl p-5 space-y-4 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <h2 className="text-sm font-bold text-stone-900">
                                {reviewTarget.roleStage} {reviewTarget.decision} — {reviewTarget.item.studentRegNo}
                            </h2>
                            <button onClick={() => setReviewTarget(null)} className="text-stone-400">
                                <X className="w-4 h-4" />
                            </button>
                        </div>

                        <form onSubmit={submitDecision} className="space-y-3 text-xs">
                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">
                                    Review Remarks (optional)
                                </label>
                                <textarea
                                    rows={3}
                                    value={remarks}
                                    onChange={(e) => setRemarks(e.target.value)}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl"
                                />
                            </div>
                            <div className="flex justify-end gap-2 pt-3 border-t border-stone-200">
                                <button
                                    type="button"
                                    onClick={() => setReviewTarget(null)}
                                    className="px-3 py-1.5 border border-stone-300 text-stone-700 font-semibold rounded-xl"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    disabled={submitting}
                                    className={`px-4 py-1.5 text-white font-semibold rounded-xl disabled:opacity-50 ${reviewTarget.decision === "APPROVE"
                                            ? "bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800"
                                            : "bg-rose-600 hover:bg-rose-700"
                                        }`}
                                >
                                    {submitting ? "Submitting..." : `Confirm ${reviewTarget.decision}`}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
}