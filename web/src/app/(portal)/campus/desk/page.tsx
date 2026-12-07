"use client";

import { useEffect, useState } from "react";
import { apiClient } from "@/lib/api-client";
import { useAuthStore } from "@/stores/auth-store";
import { BookOpen, LifeBuoy, PhoneCall, CheckCircle2 } from "lucide-react";

interface StudentOption {
    id: string;
    regNo: string;
    fullName: string;
}

interface LibraryLoan {
    id: string;
    studentRegNo: string;
    studentName: string;
    bookTitle: string;
    bookIsbn: string | null;
    issuedDate: string;
    dueDate: string;
    fineAmount: number;
    status: string;
}

interface GrievanceTicket {
    id: string;
    studentRegNo: string | null;
    studentName: string | null;
    raisedByName: string;
    category: string;
    subject: string;
    description: string;
    status: string;
    resolutionNotes: string | null;
}

interface DirectoryContact {
    userId: string;
    fullName: string;
    role: string;
    email: string;
    phone: string | null;
    departmentName: string;
}

export default function CampusDeskPage() {
    const user = useAuthStore((s) => s.user);
    const canManageLibrary = ["COLLEGE_ADMIN", "HOD", "FACULTY"].includes(user?.role || "");
    const canResolveGrievance = ["COLLEGE_ADMIN", "HOD", "ACCOUNTS", "COE"].includes(user?.role || "");

    const [activeTab, setActiveTab] = useState<"library" | "grievances" | "directory">("library");
    const [students, setStudents] = useState<StudentOption[]>([]);
    const [loans, setLoans] = useState<LibraryLoan[]>([]);
    const [tickets, setTickets] = useState<GrievanceTicket[]>([]);
    const [directory, setDirectory] = useState<DirectoryContact[]>([]);
    const [error, setError] = useState<string | null>(null);
    const [success, setSuccess] = useState<string | null>(null);

    // Issue Book form
    const [loanStudentId, setLoanStudentId] = useState("");
    const [bookTitle, setBookTitle] = useState("");
    const [bookIsbn, setBookIsbn] = useState("");
    const [dueDate, setDueDate] = useState("");

    // Grievance form
    const [gCategory, setGCategory] = useState("ACADEMIC");
    const [gSubject, setGSubject] = useState("");
    const [gDescription, setGDescription] = useState("");

    const loadAll = async () => {
        const [studRes, loanRes, ticketRes, dirRes] = await Promise.allSettled([
            apiClient.get<StudentOption[]>("/api/v1/admin/students"),
            apiClient.get<LibraryLoan[]>("/api/v1/campus/library/loans"),
            apiClient.get<GrievanceTicket[]>("/api/v1/campus/grievances"),
            apiClient.get<DirectoryContact[]>("/api/v1/campus/directory"),
        ]);
        if (studRes.status === "fulfilled" && studRes.value.data?.length) {
            setStudents(studRes.value.data);
            if (!loanStudentId) setLoanStudentId(studRes.value.data[0].id);
        }
        if (loanRes.status === "fulfilled") setLoans(loanRes.value.data || []);
        if (ticketRes.status === "fulfilled") setTickets(ticketRes.value.data || []);
        if (dirRes.status === "fulfilled") setDirectory(dirRes.value.data || []);
    };

    useEffect(() => {
        loadAll();
    }, []);

    const handleIssueBook = async (e: React.FormEvent) => {
        e.preventDefault();
        setError(null);
        setSuccess(null);
        try {
            await apiClient.post("/api/v1/campus/library/loans", {
                studentId: loanStudentId,
                bookTitle,
                bookIsbn: bookIsbn || null,
                dueDate,
            });
            setBookTitle("");
            setBookIsbn("");
            setSuccess("Book issued.");
            await loadAll();
        } catch (err: any) {
            setError(err.message || "Failed to issue book");
        }
    };

    const handleReturnBook = async (loanId: string) => {
        setError(null);
        setSuccess(null);
        try {
            await apiClient.post(`/api/v1/campus/library/loans/${loanId}/return`, {});
            setSuccess("Book marked as returned.");
            await loadAll();
        } catch (err: any) {
            setError(err.message || "Failed to return book");
        }
    };

    const handleCreateTicket = async (e: React.FormEvent) => {
        e.preventDefault();
        setError(null);
        setSuccess(null);
        try {
            await apiClient.post("/api/v1/campus/grievances", {
                category: gCategory,
                subject: gSubject,
                description: gDescription,
            });
            setGSubject("");
            setGDescription("");
            setSuccess("Grievance ticket submitted.");
            await loadAll();
        } catch (err: any) {
            setError(err.message || "Failed to submit ticket");
        }
    };

    const handleResolveTicket = async (ticketId: string) => {
        setError(null);
        setSuccess(null);
        try {
            await apiClient.patch(`/api/v1/campus/grievances/${ticketId}/resolve`, {
                status: "RESOLVED",
                resolutionNotes: "Resolved via Campus Desk.",
            });
            setSuccess("Ticket marked RESOLVED.");
            await loadAll();
        } catch (err: any) {
            setError(err.message || "Failed to resolve ticket");
        }
    };

    return (
        <div className="p-6 space-y-6">
            <div className="border-b border-stone-200 pb-4">
                <h1 className="text-2xl font-bold text-stone-900">Library &amp; Grievance Desk</h1>
                <p className="text-sm text-stone-500">
                    Manage library loans &amp; overdue fines, resolve grievance tickets, and browse the Mentor/HOD directory.
                </p>
            </div>

            {error && <div className="p-3 rounded-lg bg-red-50 text-red-700 text-sm">{error}</div>}
            {success && (
                <div className="p-3 rounded-lg bg-emerald-50 text-emerald-800 text-sm flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4 text-emerald-600" />
                    <span>{success}</span>
                </div>
            )}

            <div className="flex gap-2">
                <button
                    onClick={() => setActiveTab("library")}
                    className={`px-4 py-2 rounded-lg text-sm font-medium inline-flex items-center gap-2 ${
                        activeTab === "library" ? "bg-stone-900 text-white" : "bg-white border text-stone-700"
                    }`}
                >
                    <BookOpen className="w-4 h-4" /> Library Loans ({loans.length})
                </button>
                <button
                    onClick={() => setActiveTab("grievances")}
                    className={`px-4 py-2 rounded-lg text-sm font-medium inline-flex items-center gap-2 ${
                        activeTab === "grievances" ? "bg-stone-900 text-white" : "bg-white border text-stone-700"
                    }`}
                >
                    <LifeBuoy className="w-4 h-4" /> Grievances ({tickets.length})
                </button>
                <button
                    onClick={() => setActiveTab("directory")}
                    className={`px-4 py-2 rounded-lg text-sm font-medium inline-flex items-center gap-2 ${
                        activeTab === "directory" ? "bg-stone-900 text-white" : "bg-white border text-stone-700"
                    }`}
                >
                    <PhoneCall className="w-4 h-4" /> Staff Directory ({directory.length})
                </button>
            </div>

            {activeTab === "library" && (
                <div className="space-y-4">
                    {canManageLibrary && (
                        <form onSubmit={handleIssueBook} className="p-4 border rounded-xl bg-white grid grid-cols-1 sm:grid-cols-5 gap-3 text-sm">
                            <select
                                value={loanStudentId}
                                onChange={(e) => setLoanStudentId(e.target.value)}
                                className="border rounded-lg px-3 py-2"
                            >
                                {students.map((s) => (
                                    <option key={s.id} value={s.id}>{s.regNo} — {s.fullName}</option>
                                ))}
                            </select>
                            <input
                                type="text"
                                placeholder="Book Title"
                                value={bookTitle}
                                onChange={(e) => setBookTitle(e.target.value)}
                                className="border rounded-lg px-3 py-2"
                                required
                            />
                            <input
                                type="text"
                                placeholder="ISBN (optional)"
                                value={bookIsbn}
                                onChange={(e) => setBookIsbn(e.target.value)}
                                className="border rounded-lg px-3 py-2"
                            />
                            <input
                                type="date"
                                value={dueDate}
                                onChange={(e) => setDueDate(e.target.value)}
                                className="border rounded-lg px-3 py-2"
                                required
                            />
                            <button type="submit" className="px-4 py-2 bg-teal-700 text-white rounded-lg font-medium">
                                Issue Book
                            </button>
                        </form>
                    )}

                    <div className="border rounded-xl overflow-hidden bg-white">
                        <table className="w-full text-sm text-left">
                            <thead className="bg-stone-50 text-stone-600 border-b">
                                <tr>
                                    <th className="p-3">Student</th>
                                    <th className="p-3">Book</th>
                                    <th className="p-3">Due Date</th>
                                    <th className="p-3">Fine (₹)</th>
                                    <th className="p-3">Status</th>
                                    <th className="p-3 text-right">Action</th>
                                </tr>
                            </thead>
                            <tbody>
                                {loans.map((l) => (
                                    <tr key={l.id} className="border-b last:border-none">
                                        <td className="p-3">{l.studentRegNo} — {l.studentName}</td>
                                        <td className="p-3 font-medium">{l.bookTitle}</td>
                                        <td className="p-3">{l.dueDate}</td>
                                        <td className="p-3">{l.fineAmount}</td>
                                        <td className="p-3">{l.status}</td>
                                        <td className="p-3 text-right">
                                            {canManageLibrary && l.status !== "RETURNED" && (
                                                <button
                                                    onClick={() => handleReturnBook(l.id)}
                                                    className="px-3 py-1 bg-stone-900 text-white rounded text-xs"
                                                >
                                                    Mark Returned
                                                </button>
                                            )}
                                        </td>
                                    </tr>
                                ))}
                                {loans.length === 0 && (
                                    <tr><td colSpan={6} className="p-6 text-center text-stone-400">No library loans found.</td></tr>
                                )}
                            </tbody>
                        </table>
                    </div>
                </div>
            )}

            {activeTab === "grievances" && (
                <div className="space-y-4">
                    <form onSubmit={handleCreateTicket} className="p-4 border rounded-xl bg-white grid grid-cols-1 sm:grid-cols-4 gap-3 text-sm">
                        <select
                            value={gCategory}
                            onChange={(e) => setGCategory(e.target.value)}
                            className="border rounded-lg px-3 py-2"
                        >
                            <option value="ACADEMIC">ACADEMIC</option>
                            <option value="ATTENDANCE">ATTENDANCE</option>
                            <option value="FEES">FEES</option>
                            <option value="HOSTEL">HOSTEL</option>
                            <option value="TRANSPORT">TRANSPORT</option>
                            <option value="OTHER">OTHER</option>
                        </select>
                        <input
                            type="text"
                            placeholder="Subject"
                            value={gSubject}
                            onChange={(e) => setGSubject(e.target.value)}
                            className="border rounded-lg px-3 py-2"
                            required
                        />
                        <input
                            type="text"
                            placeholder="Description"
                            value={gDescription}
                            onChange={(e) => setGDescription(e.target.value)}
                            className="border rounded-lg px-3 py-2"
                            required
                        />
                        <button type="submit" className="px-4 py-2 bg-stone-900 text-white rounded-lg font-medium">
                            Submit Ticket
                        </button>
                    </form>

                    <div className="border rounded-xl overflow-hidden bg-white">
                        <table className="w-full text-sm text-left">
                            <thead className="bg-stone-50 text-stone-600 border-b">
                                <tr>
                                    <th className="p-3">Category</th>
                                    <th className="p-3">Subject</th>
                                    <th className="p-3">Raised By</th>
                                    <th className="p-3">Status</th>
                                    <th className="p-3 text-right">Action</th>
                                </tr>
                            </thead>
                            <tbody>
                                {tickets.map((t) => (
                                    <tr key={t.id} className="border-b last:border-none">
                                        <td className="p-3">{t.category}</td>
                                        <td className="p-3 font-medium">{t.subject}</td>
                                        <td className="p-3">{t.raisedByName}</td>
                                        <td className="p-3">{t.status}</td>
                                        <td className="p-3 text-right">
                                            {canResolveGrievance && t.status !== "RESOLVED" && t.status !== "CLOSED" && (
                                                <button
                                                    onClick={() => handleResolveTicket(t.id)}
                                                    className="px-3 py-1 bg-emerald-600 text-white rounded text-xs"
                                                >
                                                    Resolve
                                                </button>
                                            )}
                                        </td>
                                    </tr>
                                ))}
                                {tickets.length === 0 && (
                                    <tr><td colSpan={5} className="p-6 text-center text-stone-400">No grievance tickets found.</td></tr>
                                )}
                            </tbody>
                        </table>
                    </div>
                </div>
            )}

            {activeTab === "directory" && (
                <div className="border rounded-xl overflow-hidden bg-white">
                    <table className="w-full text-sm text-left">
                        <thead className="bg-stone-50 text-stone-600 border-b">
                            <tr>
                                <th className="p-3">Name</th>
                                <th className="p-3">Role</th>
                                <th className="p-3">Department</th>
                                <th className="p-3">Email</th>
                                <th className="p-3">Phone</th>
                            </tr>
                        </thead>
                        <tbody>
                            {directory.map((d) => (
                                <tr key={d.userId} className="border-b last:border-none">
                                    <td className="p-3 font-medium">{d.fullName}</td>
                                    <td className="p-3">{d.role}</td>
                                    <td className="p-3">{d.departmentName}</td>
                                    <td className="p-3">{d.email}</td>
                                    <td className="p-3">{d.phone || "-"}</td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}
        </div>
    );
}
