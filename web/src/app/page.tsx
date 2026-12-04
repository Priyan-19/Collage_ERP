import Link from "next/link";
import { GraduationCap, ArrowRight } from "lucide-react";

const PILLARS = [
    {
        index: "01",
        title: "Academic Structure",
        description: "Programs, departments, batches, semesters, and course allocations.",
    },
    {
        index: "02",
        title: "Directory & Timetable",
        description: "Role-based staff accounts, student registry, and conflict-free schedules.",
    },
    {
        index: "03",
        title: "Attendance & Finance",
        description: "Period attendance, 75% shortage tracking, leave approvals, and fee invoices.",
    },
];

export default function HomePage() {
    return (
        <div className="min-h-screen w-full flex flex-col justify-between bg-[#f6f6f2] text-stone-900">
            {/* Minimal Header */}
            <header className="w-full flex justify-between items-center px-4 sm:px-8 py-4 bg-white border-b border-stone-200">
                <div className="flex items-center gap-3">
                    <div className="w-9 h-9 bg-gradient-to-r from-[#0b2b26] to-teal-700 flex items-center justify-center text-white shrink-0">
                        <GraduationCap className="w-5 h-5" />
                    </div>
                    <span className="font-bold text-base tracking-tight text-stone-900">
                        College ERP
                    </span>
                </div>

                <Link
                    href="/login"
                    className="inline-flex items-center gap-2 px-5 py-2.5 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white font-semibold text-xs transition-colors cursor-pointer"
                >
                    <span>Sign In</span>
                    <ArrowRight className="w-3.5 h-3.5" />
                </Link>
            </header>

            {/* Swiss Minimalist Main Content */}
            <main className="w-full px-4 sm:px-8 py-10 sm:py-16 my-auto">
                <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-end pb-8 sm:pb-10 border-b border-stone-200">
                    <div className="lg:col-span-8">
                        <h1 className="text-3xl sm:text-5xl font-extrabold tracking-tight text-stone-900 leading-tight">
                            Institutional <span className="text-teal-700">College ERP</span>
                        </h1>
                        <p className="mt-3 text-sm sm:text-base text-stone-600 max-w-prose leading-relaxed">
                            Unified academic administration, faculty governance, student attendance, and fee management.
                        </p>
                    </div>

                    <div className="lg:col-span-4 flex lg:justify-end">
                        <Link
                            href="/login"
                            className="inline-flex items-center justify-center gap-2.5 w-full sm:w-auto px-6 py-3 bg-gradient-to-r from-[#0b2b26] to-teal-700 hover:from-teal-900 hover:to-teal-800 text-white text-xs font-bold uppercase tracking-wider transition-colors cursor-pointer"
                        >
                            <span>Access Portal</span>
                            <ArrowRight className="w-4 h-4" />
                        </Link>
                    </div>
                </div>

                {/* 3-Column Swiss Hairline Grid */}
                <div className="mt-8 sm:mt-10 grid grid-cols-1 md:grid-cols-3 border-t border-l border-stone-200 bg-white">
                    {PILLARS.map((item) => (
                        <Link
                            key={item.index}
                            href="/login"
                            className="p-6 sm:p-8 border-r border-b border-stone-200 hover:bg-teal-50/40 transition-colors group cursor-pointer flex flex-col justify-between"
                        >
                            <div>
                                <span className="text-xs font-mono font-bold text-teal-700">
                                    {item.index}
                                </span>
                                <h2 className="mt-3 text-base font-bold text-stone-900 group-hover:text-teal-800 transition-colors">
                                    {item.title}
                                </h2>
                                <p className="mt-2 text-xs sm:text-sm text-stone-600 leading-relaxed">
                                    {item.description}
                                </p>
                            </div>
                        </Link>
                    ))}
                </div>
            </main>

            {/* Minimal Footer */}
            <footer className="w-full px-4 sm:px-8 py-4 text-xs text-stone-500 bg-white border-t border-stone-200">
                College ERP
            </footer>
        </div>
    );
}
