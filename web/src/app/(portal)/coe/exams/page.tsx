"use client";

import { Construction } from "lucide-react";

export default function UnderConstructionPage() {
    return (
        <div className="flex flex-col items-center justify-center min-h-[60vh] text-center p-8">
            <div className="w-16 h-16 rounded-xl bg-stone-50 text-stone-600 flex items-center justify-center mb-4">
                <Construction className="w-8 h-8" />
            </div>
            <h1 className="text-2xl font-bold text-stone-800">Module Under Construction</h1>
            <p className="text-stone-500 mt-2 max-w-md">
                This module is scheduled for development in upcoming milestone sprints.
            </p>
        </div>
    );
}

