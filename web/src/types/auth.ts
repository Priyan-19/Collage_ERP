export type UserRole =
    | "SUPER_ADMIN"
    | "COLLEGE_ADMIN"
    | "COE"
    | "HOD"
    | "FACULTY"
    | "ACCOUNTS"
    | "PARENT";

export interface AuthenticatedUserInfo {
    id: string;
    collegeId: string | null;
    role: UserRole;
    email: string | null;
    phone: string | null;
    fullName: string;
}

export interface AuthTokenResponse {
    accessToken: string;
    refreshToken: string;
    tokenType: string;
    expiresInSeconds: number;
    user: AuthenticatedUserInfo;
}

export interface ApiErrorPayload {
    code: string;
    message: string;
    details?: Record<string, string>;
}

export interface ApiResponse<T> {
    success: boolean;
    data: T;
    error?: ApiErrorPayload;
    timestamp: string;
    path: string;
}