export interface CollegeSummary {
    id: string;
    code: string;
    name: string;
    logoUrl?: string;
    primaryColor?: string;
    status: "ACTIVE" | "SUSPENDED";
    createdAt: string;
}

export interface Program {
    id: string;
    collegeId: string;
    code: string;
    name: string;
    durationYears: number;
    totalSemesters: number;
    createdAt: string;
}

export interface Department {
    id: string;
    collegeId: string;
    programId: string;
    code: string;
    name: string;
    hodUserId?: string;
    createdAt: string;
}

export interface Batch {
    id: string;
    collegeId: string;
    programId: string;
    name: string;
    startYear: number;
    endYear: number;
    currentSemester: number;
    active: boolean;
    createdAt: string;
}

export interface Semester {
    id: string;
    collegeId: string;
    batchId: string;
    semesterNumber: number;
    label: string;
    startDate?: string;
    endDate?: string;
    current: boolean;
    createdAt: string;
}