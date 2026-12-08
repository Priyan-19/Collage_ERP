import {
    School,
    LayoutDashboard,
    Layers,
    Building2,
    Calendar,
    Building,
    Users,
    BookOpen,
    GraduationCap,
    Clock,
    CalendarDays,
    Megaphone,
    ClipboardList,
    UserCheck,
    FileCheck2,
    IndianRupee,
    LifeBuoy,
    Briefcase,
    LucideIcon,
} from "lucide-react";

export type PortalRole =
    | "SUPER_ADMIN"
    | "COLLEGE_ADMIN"
    | "COE"
    | "HOD"
    | "FACULTY"
    | "ACCOUNTS"
    | "PARENT";

export type NavGroup = "core" | "academics" | "finance";

export interface NavModuleItem {
    label: string;
    href: string;
    description: string;
    icon: LucideIcon;
    roles: PortalRole[];
    group: NavGroup;
    showOnDashboard?: boolean;
}

export const PORTAL_MODULES: NavModuleItem[] = [
    {
        label: "Tenant Colleges",
        href: "/super-admin/colleges",
        description: "Onboard new institutions, inspect role counts, and manage tenants.",
        icon: Building,
        roles: ["SUPER_ADMIN"],
        group: "core",
        showOnDashboard: true,
    },
    {
        label: "Overview Dashboard",
        href: "/dashboard",
        description: "Role-scoped workspace overview and quick module navigation.",
        icon: LayoutDashboard,
        roles: ["COLLEGE_ADMIN", "COE", "HOD", "FACULTY", "ACCOUNTS"],
        group: "core",
        showOnDashboard: false,
    },
    {
        label: "Department Workspace",
        href: "/hod/workspace",
        description: "Your department profile, faculty, courses, students, and timetable.",
        icon: Building2,
        roles: ["HOD"],
        group: "core",
        showOnDashboard: true,
    },
    {
        label: "My Teaching Workspace",
        href: "/faculty/workspace",
        description: "Your assigned courses, class students, and weekly timetable.",
        icon: BookOpen,
        roles: ["FACULTY", "HOD"],
        group: "core",
        showOnDashboard: true,
    },
    {
        label: "Faculty & Staff",
        href: "/admin/faculty",
        description: "Onboard HODs, Faculty, COE, and Accounts personnel.",
        icon: Users,
        roles: ["COLLEGE_ADMIN", "HOD"],
        group: "core",
        showOnDashboard: true,
    },
    {
        label: "Students",
        href: "/admin/students",
        description: "Student registry, parent linkage, and bulk Excel/CSV import.",
        icon: GraduationCap,
        roles: ["COLLEGE_ADMIN", "COE", "ACCOUNTS", "HOD", "FACULTY"],
        group: "core",
        showOnDashboard: true,
    },
    {
        label: "Campus Branding",
        href: "/admin/campus/branding",
        description: "Logo, primary brand colors, and institution profile.",
        icon: School,
        roles: ["COLLEGE_ADMIN"],
        group: "academics",
        showOnDashboard: true,
    },
    {
        label: "Degree Programs",
        href: "/admin/campus/programs",
        description: "Configure undergraduate, graduate, and diploma programs.",
        icon: Layers,
        roles: ["COLLEGE_ADMIN"],
        group: "academics",
        showOnDashboard: true,
    },
    {
        label: "Departments",
        href: "/admin/campus/departments",
        description: "Manage academic departments and assign Department HODs.",
        icon: Building2,
        roles: ["COLLEGE_ADMIN"],
        group: "academics",
        showOnDashboard: true,
    },
    {
        label: "Batches & Semesters",
        href: "/admin/campus/batches",
        description: "Configure intake batches and semester date schedules.",
        icon: Calendar,
        roles: ["COLLEGE_ADMIN"],
        group: "academics",
        showOnDashboard: true,
    },
    {
        label: "Courses & Electives",
        href: "/admin/campus/courses",
        description: "Manage semester courses and allocate student electives.",
        icon: BookOpen,
        roles: ["COLLEGE_ADMIN"],
        group: "academics",
        showOnDashboard: true,
    },
    {
        label: "Timetable",
        href: "/admin/timetable",
        description: "Mon–Sat hour-by-hour class schedule and conflict detection.",
        icon: Clock,
        roles: ["COLLEGE_ADMIN", "HOD", "FACULTY"],
        group: "academics",
        showOnDashboard: true,
    },
    {
        label: "Exam Approval (CoE)",
        href: "/coe/exams",
        description: "Verify and publish CIA/Semester exam marks and CGPA.",
        icon: FileCheck2,
        roles: ["COLLEGE_ADMIN", "COE"],
        group: "academics",
        showOnDashboard: true,
    },
    {
        label: "Exam Marks",
        href: "/faculty/marks",
        description: "Enter and bulk-import CIA and semester exam marks.",
        icon: ClipboardList,
        roles: ["COLLEGE_ADMIN", "COE", "HOD", "FACULTY"],
        group: "academics",
        showOnDashboard: true,
    },
    {
        label: "Academic Calendar",
        href: "/admin/campus/calendar",
        description: "Holidays, CIA exam dates, symposiums, and campus events.",
        icon: CalendarDays,
        roles: ["COLLEGE_ADMIN"],
        group: "academics",
        showOnDashboard: true,
    },
    {
        label: "Assignments",
        href: "/faculty/assignments",
        description: "Post coursework, lab manuals, and submission deadlines.",
        icon: ClipboardList,
        roles: ["COLLEGE_ADMIN", "HOD", "FACULTY"],
        group: "academics",
        showOnDashboard: true,
    },
    {
        label: "Attendance",
        href: "/faculty/attendance",
        description: "1-click period attendance marking and 75% shortage reports.",
        icon: UserCheck,
        roles: ["COLLEGE_ADMIN", "HOD", "FACULTY"],
        group: "academics",
        showOnDashboard: true,
    },
    {
        label: "Leave & OD",
        href: "/approvals/leave-od",
        description: "Mentor & HOD Leave/OD approval inbox with attendance auto-sync.",
        icon: FileCheck2,
        roles: ["COLLEGE_ADMIN", "HOD", "FACULTY"],
        group: "academics",
        showOnDashboard: true,
    },
    {
        label: "Circulars",
        href: "/admin/circulars",
        description: "View and publish campus, department, and placement notices.",
        icon: Megaphone,
        roles: ["COLLEGE_ADMIN", "COE", "HOD", "FACULTY", "ACCOUNTS"],
        group: "finance",
        showOnDashboard: true,
    },
    {
        label: "Placements",
        href: "/admin/placements",
        description: "Track campus drives, rounds cleared, eliminations, and offer letters.",
        icon: Briefcase,
        roles: ["COLLEGE_ADMIN", "HOD", "FACULTY"],
        group: "academics",
        showOnDashboard: true,
    },
    {
        label: "Fees & Accounts",
        href: "/accounts/fees",
        description: "Fee heads, scholarships, concessions, and batch invoice generation.",
        icon: IndianRupee,
        roles: ["COLLEGE_ADMIN", "ACCOUNTS"],
        group: "finance",
        showOnDashboard: true,
    },
    {
        label: "Parent Feedback & Library",
        href: "/campus/desk",
        description: "Parent feedback/grievance tickets, central library loans, and staff directory.",
        icon: LifeBuoy,
        roles: ["COLLEGE_ADMIN", "COE", "HOD", "FACULTY", "ACCOUNTS"],
        group: "finance",
        showOnDashboard: true,
    },
];

export function getAuthorizedNavModules(role?: string | null): NavModuleItem[] {
    if (!role) return [];
    return PORTAL_MODULES.filter((m) => m.roles.includes(role as PortalRole));
}

export function getAuthorizedDashboardCards(role?: string | null): NavModuleItem[] {
    if (!role) return [];
    return PORTAL_MODULES.filter(
        (m) => m.showOnDashboard && m.roles.includes(role as PortalRole)
    );
}
