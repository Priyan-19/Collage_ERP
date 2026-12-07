"use client";

import { useEffect, useState, useMemo } from "react";
import { apiClient } from "@/lib/api-client";
import { useAuthStore } from "@/stores/auth-store";
import {
    Users,
    Plus,
    Search,
    Building2,
    Mail,
    Phone,
    Edit2,
    Trash2,
    X,
    AlertCircle,
    CheckCircle2,
    Check,
} from "lucide-react";

interface Department {
    id: string;
    name: string;
    code: string;
}

interface StaffMember {
    id: string;
    collegeId: string;
    role: "COLLEGE_ADMIN" | "COE" | "HOD" | "FACULTY" | "ACCOUNTS";
    fullName: string;
    email: string;
    phone: string | null;
    departmentId: string | null;
    isActive: boolean;
    createdAt: string;
}

export default function FacultyManagementPage() {
    const user = useAuthStore((s) => s.user);
    const isCollegeAdmin = user?.role === "COLLEGE_ADMIN";
    const [staffList, setStaffList] = useState<StaffMember[]>([]);
    const [departments, setDepartments] = useState<Department[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [successMessage, setSuccessMessage] = useState<string | null>(null);

    // Filters & Search
    const [searchQuery, setSearchQuery] = useState("");
    const [selectedRole, setSelectedRole] = useState<string>("ALL");
    const [selectedDeptFilter, setSelectedDeptFilter] = useState<string>("ALL");

    // Modal States
    const [isCreateOpen, setIsCreateOpen] = useState(false);
    const [isEditOpen, setIsEditOpen] = useState(false);
    const [isDeleteOpen, setIsDeleteOpen] = useState(false);
    const [activeStaff, setActiveStaff] = useState<StaffMember | null>(null);

    // Form fields
    const [formData, setFormData] = useState({
        fullName: "",
        email: "",
        phone: "",
        role: "FACULTY" as "COLLEGE_ADMIN" | "COE" | "HOD" | "FACULTY" | "ACCOUNTS",
        departmentId: "",
        password: "",
        isActive: true,
    });
    const [formSubmitting, setFormSubmitting] = useState(false);
    const [formError, setFormError] = useState<string | null>(null);

    const loadData = async () => {
        try {
            setLoading(true);
            setError(null);
            const [staffRes, deptRes] = await Promise.all([
                apiClient.get<StaffMember[]>("/api/v1/admin/staff"),
                apiClient.get<Department[]>("/api/v1/admin/departments"),
            ]);
            setStaffList(staffRes.data || []);
            setDepartments(deptRes.data || []);
        } catch (err: any) {
            setError(err.message || "Failed to load personnel data");
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        loadData();
    }, []);

    const filteredStaff = useMemo(() => {
        return staffList.filter((s) => {
            const matchesQuery =
                s.fullName.toLowerCase().includes(searchQuery.toLowerCase()) ||
                s.email.toLowerCase().includes(searchQuery.toLowerCase()) ||
                (s.phone && s.phone.includes(searchQuery));
            const matchesRole = selectedRole === "ALL" || s.role === selectedRole;
            const matchesDept =
                selectedDeptFilter === "ALL" || s.departmentId === selectedDeptFilter;
            return matchesQuery && matchesRole && matchesDept;
        });
    }, [staffList, searchQuery, selectedRole, selectedDeptFilter]);

    const departmentMap = useMemo(() => {
        const map = new Map<string, Department>();
        departments.forEach((d) => map.set(d.id, d));
        return map;
    }, [departments]);

    const openCreateModal = () => {
        setFormData({
            fullName: "",
            email: "",
            phone: "",
            role: "FACULTY",
            departmentId: departments[0]?.id || "",
            password: "",
            isActive: true,
        });
        setFormError(null);
        setIsCreateOpen(true);
    };

    const openEditModal = (staff: StaffMember) => {
        setActiveStaff(staff);
        setFormData({
            fullName: staff.fullName,
            email: staff.email,
            phone: staff.phone || "",
            role: staff.role,
            departmentId: staff.departmentId || "",
            password: "",
            isActive: staff.isActive,
        });
        setFormError(null);
        setIsEditOpen(true);
    };

    const handleCreateSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setFormError(null);
        setFormSubmitting(true);
        try {
            await apiClient.post("/api/v1/admin/staff", {
                fullName: formData.fullName.trim(),
                email: formData.email.trim(),
                phone: formData.phone.trim() || null,
                role: formData.role,
                departmentId: formData.departmentId || null,
                password: formData.password,
            });
            setIsCreateOpen(false);
            setSuccessMessage("Personnel account registered successfully.");
            setTimeout(() => setSuccessMessage(null), 4000);
            await loadData();
        } catch (err: any) {
            setFormError(err.message || "Failed to register staff account");
        } finally {
            setFormSubmitting(false);
        }
    };

    const handleEditSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!activeStaff) return;
        setFormError(null);
        setFormSubmitting(true);
        try {
            await apiClient.put(`/api/v1/admin/staff/${activeStaff.id}`, {
                fullName: formData.fullName.trim(),
                email: formData.email.trim(),
                phone: formData.phone.trim() || null,
                role: formData.role,
                departmentId: formData.departmentId || null,
                isActive: formData.isActive,
            });
            setIsEditOpen(false);
            setSuccessMessage("Staff details updated successfully.");
            setTimeout(() => setSuccessMessage(null), 4000);
            await loadData();
        } catch (err: any) {
            setFormError(err.message || "Failed to update staff details");
        } finally {
            setFormSubmitting(false);
        }
    };

    const handleDeleteSubmit = async () => {
        if (!activeStaff) return;
        setFormSubmitting(true);
        try {
            await apiClient.delete(`/api/v1/admin/staff/${activeStaff.id}`);
            setIsDeleteOpen(false);
            setSuccessMessage("Staff record removed successfully.");
            setTimeout(() => setSuccessMessage(null), 4000);
            await loadData();
        } catch (err: any) {
            alert(err.message || "Failed to delete staff member");
        } finally {
            setFormSubmitting(false);
        }
    };

    const getRoleBadge = (role: string) => {
        switch (role) {
            case "COLLEGE_ADMIN":
                return "bg-teal-50 text-teal-700 border-teal-100";
            case "HOD":
                return "bg-teal-50 text-teal-800 border-teal-300";
            case "COE":
                return "bg-stone-50 text-stone-800 border-stone-300";
            case "ACCOUNTS":
                return "bg-emerald-50 text-emerald-800 border-emerald-300";
            default:
                return "bg-stone-50 text-stone-800 border-stone-300";
        }
    };

    return (
        <div className="p-4 sm:p-6 w-full space-y-6">
            {/* Header */}
            <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 border-b border-stone-200 pb-5">
                <div>
                    <h1 className="text-xl font-bold tracking-tight text-stone-900">
                        Faculty & Staff Directory
                    </h1>
                    <p className="text-xs text-stone-500 mt-1">
                        Institutional personnel management, departmental allocation, and system role authorization.
                    </p>
                </div>
                {isCollegeAdmin && (
                    <button
                        onClick={openCreateModal}
                        className="inline-flex items-center gap-2 px-4 py-2 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold rounded-xl shadow-xs transition-colors shrink-0"
                    >
                        <Plus className="w-4 h-4" />
                        <span>Add Personnel</span>
                    </button>
                )}
            </div>

            {/* Notification Alerts */}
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

            {/* Filter Toolbar */}
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 bg-white p-3 border border-stone-200 rounded-xl shadow-2xs">
                <div className="relative">
                    <Search className="w-4 h-4 absolute left-3 top-2.5 text-stone-400" />
                    <input
                        type="text"
                        placeholder="Search by name, email, or phone..."
                        value={searchQuery}
                        onChange={(e) => setSearchQuery(e.target.value)}
                        className="w-full pl-9 pr-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl focus:outline-hidden focus:border-teal-600 text-stone-900"
                    />
                </div>
                <div>
                    <select
                        value={selectedRole}
                        onChange={(e) => setSelectedRole(e.target.value)}
                        aria-label="Filter by institutional role"
                        className="w-full px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl focus:outline-hidden focus:border-teal-600 text-stone-900"
                    >
                        <option value="ALL">All Roles</option>
                        <option value="FACULTY">Faculty</option>
                        <option value="HOD">Head of Department (HOD)</option>
                        <option value="COE">Controller of Examinations (COE)</option>
                        <option value="ACCOUNTS">Accounts Officer</option>
                        <option value="COLLEGE_ADMIN">College Admin</option>
                    </select>
                </div>
                <div>
                    <select
                        value={selectedDeptFilter}
                        onChange={(e) => setSelectedDeptFilter(e.target.value)}
                        aria-label="Filter by department"
                        className="w-full px-3 py-1.5 text-xs bg-stone-50 border border-stone-200 rounded-xl focus:outline-hidden focus:border-teal-600 text-stone-900"
                    >
                        <option value="ALL">All Departments</option>
                        {departments.map((dept) => (
                            <option key={dept.id} value={dept.id}>
                                {dept.code} - {dept.name}
                            </option>
                        ))}
                    </select>
                </div>
            </div>

            {/* Table */}
            <div className="border border-stone-200 bg-white rounded-xl shadow-2xs overflow-x-auto">
                {loading ? (
                    <div className="py-20 flex flex-col items-center justify-center gap-3">
                        <div className="w-6 h-6 border-2 border-teal-600/20 border-t-teal-600 rounded-full animate-spin" />
                        <span className="text-xs text-stone-500">Loading personnel records...</span>
                    </div>
                ) : filteredStaff.length === 0 ? (
                    <div className="py-16 text-center text-stone-500 space-y-2">
                        <Users className="w-8 h-8 mx-auto text-stone-400 stroke-1" />
                        <p className="text-xs font-semibold text-stone-700">No personnel records found.</p>
                        <p className="text-[11px] text-stone-400">
                            Adjust your filters or click &quot;Add Personnel&quot; to onboard staff.
                        </p>
                    </div>
                ) : (
                    <table className="w-full text-left border-collapse text-xs">
                        <thead>
                            <tr className="bg-stone-50/80 border-b border-stone-200 text-stone-600 uppercase font-mono text-[10px] tracking-wider">
                                <th className="py-2.5 px-4 font-semibold">Name & Email</th>
                                <th className="py-2.5 px-4 font-semibold">Role</th>
                                <th className="py-2.5 px-4 font-semibold">Department</th>
                                <th className="py-2.5 px-4 font-semibold">Contact</th>
                                <th className="py-2.5 px-4 font-semibold">Status</th>
                                <th className="py-2.5 px-4 font-semibold text-right">Actions</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-stone-100">
                            {filteredStaff.map((staff) => {
                                const dept = staff.departmentId
                                    ? departmentMap.get(staff.departmentId)
                                    : null;
                                return (
                                    <tr key={staff.id} className="hover:bg-stone-50/60 transition-colors">
                                        <td className="py-3 px-4">
                                            <div className="font-semibold text-stone-900">{staff.fullName}</div>
                                            <div className="text-[11px] text-stone-500 flex items-center gap-1.5 mt-0.5">
                                                <Mail className="w-3 h-3 text-stone-400" />
                                                <span>{staff.email}</span>
                                            </div>
                                        </td>
                                        <td className="py-3 px-4">
                                            <span
                                                className={`inline-block px-2 py-0.5 text-[10px] font-mono font-semibold border ${getRoleBadge(
                                                    staff.role
                                                )} rounded-xl`}
                                            >
                                                {staff.role}
                                            </span>
                                        </td>
                                        <td className="py-3 px-4">
                                            {dept ? (
                                                <div>
                                                    <span className="font-semibold text-stone-800">{dept.code}</span>
                                                    <span className="text-[11px] text-stone-500 ml-1.5 truncate">
                                                        {dept.name}
                                                    </span>
                                                </div>
                                            ) : (
                                                <span className="text-stone-400 italic text-[11px]">Unassigned</span>
                                            )}
                                        </td>
                                        <td className="py-3 px-4 text-stone-600">
                                            {staff.phone ? (
                                                <div className="flex items-center gap-1.5">
                                                    <Phone className="w-3 h-3 text-stone-400" />
                                                    <span className="font-mono text-[11px]">{staff.phone}</span>
                                                </div>
                                            ) : (
                                                <span className="text-stone-400 text-[11px]">—</span>
                                            )}
                                        </td>
                                        <td className="py-3 px-4">
                                            <span
                                                className={`inline-flex items-center gap-1 px-1.5 py-0.5 text-[10px] font-semibold border rounded-xl ${staff.isActive
                                                        ? "bg-emerald-50 text-emerald-800 border-emerald-300"
                                                        : "bg-rose-50 text-rose-800 border-rose-300"
                                                    }`}
                                            >
                                                <span
                                                    className={`w-1.5 h-1.5 rounded-xl ${staff.isActive ? "bg-emerald-600" : "bg-rose-600"
                                                        }`}
                                                />
                                                <span>{staff.isActive ? "Active" : "Inactive"}</span>
                                            </span>
                                        </td>
                                        <td className="py-3 px-4 text-right space-x-1">
                                            <button
                                                onClick={() => openEditModal(staff)}
                                                className="p-1 hover:bg-stone-100 text-stone-600 hover:text-teal-700 transition-colors rounded-xl"
                                                title="Edit staff details"
                                            >
                                                <Edit2 className="w-3.5 h-3.5" />
                                            </button>
                                            {isCollegeAdmin && (
                                                <button
                                                    onClick={() => {
                                                        setActiveStaff(staff);
                                                        setIsDeleteOpen(true);
                                                    }}
                                                    className="p-1 hover:bg-rose-50 text-stone-400 hover:text-rose-700 transition-colors rounded-xl"
                                                    title="Delete staff record"
                                                >
                                                    <Trash2 className="w-3.5 h-3.5" />
                                                </button>
                                            )}
                                        </td>
                                    </tr>
                                );
                            })}
                        </tbody>
                    </table>
                )}
            </div>

            {/* Create Staff Modal */}
            {isCreateOpen && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 w-full max-w-lg shadow-xl rounded-xl p-5 space-y-4 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <h2 className="text-sm font-bold text-stone-900">Add Personnel</h2>
                            <button
                                onClick={() => setIsCreateOpen(false)}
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

                        <form onSubmit={handleCreateSubmit} className="space-y-3 text-xs">
                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">Full Name *</label>
                                <input
                                    type="text"
                                    required
                                    value={formData.fullName}
                                    onChange={(e) => setFormData({ ...formData, fullName: e.target.value })}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl focus:outline-hidden focus:border-teal-600"
                                />
                            </div>

                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Email Address *</label>
                                    <input
                                        type="email"
                                        required
                                        value={formData.email}
                                        onChange={(e) => setFormData({ ...formData, email: e.target.value })}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl focus:outline-hidden focus:border-teal-600"
                                    />
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Phone Number</label>
                                    <input
                                        type="text"
                                        value={formData.phone}
                                        onChange={(e) => setFormData({ ...formData, phone: e.target.value })}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl focus:outline-hidden focus:border-teal-600"
                                    />
                                </div>
                            </div>

                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Role *</label>
                                    <select
                                        value={formData.role}
                                        onChange={(e) =>
                                            setFormData({
                                                ...formData,
                                                role: e.target.value as any,
                                            })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl focus:outline-hidden focus:border-teal-600 bg-white"
                                    >
                                        <option value="FACULTY">Faculty</option>
                                        <option value="HOD">HOD</option>
                                        <option value="COE">COE</option>
                                        <option value="ACCOUNTS">Accounts</option>
                                        <option value="COLLEGE_ADMIN">College Admin</option>
                                    </select>
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Department</label>
                                    <select
                                        value={formData.departmentId}
                                        onChange={(e) => setFormData({ ...formData, departmentId: e.target.value })}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl focus:outline-hidden focus:border-teal-600 bg-white"
                                    >
                                        <option value="">Unassigned</option>
                                        {departments.map((d) => (
                                            <option key={d.id} value={d.id}>
                                                {d.code} - {d.name}
                                            </option>
                                        ))}
                                    </select>
                                </div>
                            </div>

                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">
                                    Initial Password (min. 8 characters) *
                                </label>
                                <input
                                    type="password"
                                    required
                                    minLength={8}
                                    value={formData.password}
                                    onChange={(e) => setFormData({ ...formData, password: e.target.value })}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl focus:outline-hidden focus:border-teal-600"
                                />
                            </div>

                            <div className="flex justify-end gap-2 pt-3 border-t border-stone-200">
                                <button
                                    type="button"
                                    onClick={() => setIsCreateOpen(false)}
                                    className="px-3 py-1.5 border border-stone-300 text-stone-700 text-xs font-semibold hover:bg-stone-50 rounded-xl"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    disabled={formSubmitting}
                                    className="px-4 py-1.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold rounded-xl disabled:opacity-50"
                                >
                                    {formSubmitting ? "Creating..." : "Save Personnel"}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* Edit Staff Modal */}
            {isEditOpen && activeStaff && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 w-full max-w-lg shadow-xl rounded-xl p-5 space-y-4 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <h2 className="text-sm font-bold text-stone-900">Edit Personnel Record</h2>
                            <button onClick={() => setIsEditOpen(false)} className="text-stone-400 hover:text-stone-700">
                                <X className="w-4 h-4" />
                            </button>
                        </div>

                        {formError && (
                            <div className="p-2.5 bg-rose-50 border border-rose-200 text-rose-800 text-xs rounded-xl">
                                {formError}
                            </div>
                        )}

                        <form onSubmit={handleEditSubmit} className="space-y-3 text-xs">
                            <div>
                                <label className="block font-semibold text-stone-700 mb-1">Full Name *</label>
                                <input
                                    type="text"
                                    required
                                    value={formData.fullName}
                                    onChange={(e) => setFormData({ ...formData, fullName: e.target.value })}
                                    className="w-full px-3 py-1.5 border border-stone-300 rounded-xl focus:outline-hidden focus:border-teal-600"
                                />
                            </div>

                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Email Address *</label>
                                    <input
                                        type="email"
                                        required
                                        value={formData.email}
                                        onChange={(e) => setFormData({ ...formData, email: e.target.value })}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl focus:outline-hidden focus:border-teal-600"
                                    />
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Phone Number</label>
                                    <input
                                        type="text"
                                        value={formData.phone}
                                        onChange={(e) => setFormData({ ...formData, phone: e.target.value })}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl focus:outline-hidden focus:border-teal-600"
                                    />
                                </div>
                            </div>

                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Role *</label>
                                    <select
                                        value={formData.role}
                                        onChange={(e) =>
                                            setFormData({
                                                ...formData,
                                                role: e.target.value as any,
                                            })
                                        }
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl focus:outline-hidden focus:border-teal-600 bg-white"
                                    >
                                        <option value="FACULTY">Faculty</option>
                                        <option value="HOD">HOD</option>
                                        <option value="COE">COE</option>
                                        <option value="ACCOUNTS">Accounts</option>
                                        <option value="COLLEGE_ADMIN">College Admin</option>
                                    </select>
                                </div>
                                <div>
                                    <label className="block font-semibold text-stone-700 mb-1">Department</label>
                                    <select
                                        value={formData.departmentId}
                                        onChange={(e) => setFormData({ ...formData, departmentId: e.target.value })}
                                        className="w-full px-3 py-1.5 border border-stone-300 rounded-xl focus:outline-hidden focus:border-teal-600 bg-white"
                                    >
                                        <option value="">Unassigned</option>
                                        {departments.map((d) => (
                                            <option key={d.id} value={d.id}>
                                                {d.code} - {d.name}
                                            </option>
                                        ))}
                                    </select>
                                </div>
                            </div>

                            <div className="pt-2">
                                <label className="flex items-center gap-2 cursor-pointer">
                                    <input
                                        type="checkbox"
                                        checked={formData.isActive}
                                        onChange={(e) => setFormData({ ...formData, isActive: e.target.checked })}
                                        className="rounded-xl border-stone-300 text-teal-600 focus:ring-0"
                                    />
                                    <span className="font-semibold text-stone-700 text-xs">
                                        Account Active & Authorized to Login
                                    </span>
                                </label>
                            </div>

                            <div className="flex justify-end gap-2 pt-3 border-t border-stone-200">
                                <button
                                    type="button"
                                    onClick={() => setIsEditOpen(false)}
                                    className="px-3 py-1.5 border border-stone-300 text-stone-700 text-xs font-semibold hover:bg-stone-50 rounded-xl"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    disabled={formSubmitting}
                                    className="px-4 py-1.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-semibold rounded-xl disabled:opacity-50"
                                >
                                    {formSubmitting ? "Updating..." : "Update Personnel"}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* Delete Modal */}
            {isDeleteOpen && activeStaff && (
                <div className="fixed inset-0 z-50 bg-stone-900/40 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white border border-stone-300 w-full max-w-md shadow-xl rounded-xl p-5 space-y-4 max-h-[90vh] overflow-y-auto">
                        <div className="flex items-center justify-between border-b border-stone-200 pb-3">
                            <h2 className="text-sm font-bold text-stone-900">Delete Personnel Record</h2>
                            <button
                                onClick={() => setIsDeleteOpen(false)}
                                className="text-stone-400 hover:text-stone-700"
                            >
                                <X className="w-4 h-4" />
                            </button>
                        </div>

                        <p className="text-xs text-stone-600">
                            Are you sure you want to remove the record for{" "}
                            <span className="font-bold text-stone-900">{activeStaff.fullName}</span>?
                        </p>

                        <div className="flex justify-end gap-2 pt-3 border-t border-stone-200">
                            <button
                                type="button"
                                onClick={() => setIsDeleteOpen(false)}
                                className="px-3 py-1.5 border border-stone-300 text-stone-700 text-xs font-semibold hover:bg-stone-50 rounded-xl"
                            >
                                Cancel
                            </button>
                            <button
                                type="button"
                                onClick={handleDeleteSubmit}
                                disabled={formSubmitting}
                                className="px-4 py-1.5 bg-rose-600 hover:bg-rose-700 text-white text-xs font-semibold rounded-xl disabled:opacity-50"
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