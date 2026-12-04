import { create } from "zustand";
import { persist, createJSONStorage } from "zustand/middleware";
import { AuthenticatedUserInfo, AuthTokenResponse } from "@/types/auth";

interface CollegeMetadata {
    name?: string;
    logoUrl?: string;
    primaryColor?: string;
}

interface AuthState {
    user: AuthenticatedUserInfo | null;
    accessToken: string | null;
    refreshToken: string | null;
    collegeId: string | null;
    collegeName: string | null;
    collegeLogoUrl: string | null;
    collegePrimaryColor: string | null;

    setAuth: (tokens: AuthTokenResponse, collegeMeta?: CollegeMetadata) => void;
    setAccessToken: (accessToken: string) => void;
    setCollege: (collegeId: string, meta?: CollegeMetadata) => void;
    updateBranding: (name?: string, logoUrl?: string, primaryColor?: string) => void;
    logout: () => void;
}

export const useAuthStore = create<AuthState>()(
    persist(
        (set) => ({
            user: null,
            accessToken: null,
            refreshToken: null,
            collegeId: null,
            collegeName: null,
            collegeLogoUrl: null,
            collegePrimaryColor: null,

            setAuth: (tokens, collegeMeta) =>
                set((state) => ({
                    user: tokens.user,
                    accessToken: tokens.accessToken,
                    refreshToken: tokens.refreshToken,
                    collegeId: tokens.user.collegeId || state.collegeId,
                    collegeName: collegeMeta?.name || state.collegeName,
                    collegeLogoUrl: collegeMeta?.logoUrl || state.collegeLogoUrl,
                    collegePrimaryColor: collegeMeta?.primaryColor || state.collegePrimaryColor || "#1e3a8a",
                })),

            setAccessToken: (accessToken) => set({ accessToken }),

            setCollege: (collegeId, meta) =>
                set({
                    collegeId,
                    collegeName: meta?.name || null,
                    collegeLogoUrl: meta?.logoUrl || null,
                    collegePrimaryColor: meta?.primaryColor || "#1e3a8a",
                }),

            updateBranding: (name, logoUrl, primaryColor) =>
                set((state) => ({
                    collegeName: name !== undefined ? name : state.collegeName,
                    collegeLogoUrl: logoUrl !== undefined ? logoUrl : state.collegeLogoUrl,
                    collegePrimaryColor: primaryColor !== undefined ? primaryColor : state.collegePrimaryColor,
                })),

            logout: () =>
                set({
                    user: null,
                    accessToken: null,
                    refreshToken: null,
                    collegeId: null,
                    collegeName: null,
                    collegeLogoUrl: null,
                    collegePrimaryColor: null,
                }),
        }),
        {
            name: "campuscloud_auth_session",
            storage: createJSONStorage(() => localStorage),
        }
    )
);