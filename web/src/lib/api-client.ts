import { useAuthStore } from "@/stores/auth-store";
import { ApiResponse, AuthTokenResponse } from "@/types/auth";

class ApiClient {
    private baseUrl: string;
    private isRefreshing = false;

    constructor() {
        this.baseUrl = process.env.NEXT_PUBLIC_API_URL || "";
    }

    private async request<T>(
        endpoint: string,
        options: RequestInit = {},
        retryOnUnauthorized = true
    ): Promise<ApiResponse<T>> {
        const { accessToken, collegeId, refreshToken, user, setAccessToken, logout } =
            useAuthStore.getState();

        const headers = new Headers(options.headers);
        if (!headers.has("Content-Type") && !(options.body instanceof FormData)) {
            headers.set("Content-Type", "application/json");
        }

        const isPublicOrLoginEndpoint =
            endpoint.startsWith("/api/v1/public/") ||
            endpoint === "/api/v1/auth/login" ||
            endpoint === "/api/v1/auth/super-admin/login";

        if (accessToken && !isPublicOrLoginEndpoint) {
            headers.set("Authorization", `Bearer ${accessToken}`);
        }

        if (collegeId && !endpoint.startsWith("/api/v1/public/") && endpoint !== "/api/v1/auth/super-admin/login") {
            headers.set("X-College-ID", collegeId);
        }

        const url = `${this.baseUrl}${endpoint}`;

        try {
            const response = await fetch(url, {
                ...options,
                headers,
            });

            // Handle 401 Unauthorized via Silent Refresh Rotation
            if (response.status === 401 && retryOnUnauthorized && refreshToken) {
                if (!this.isRefreshing) {
                    this.isRefreshing = true;
                    try {
                        const isSuperAdmin = user?.role === "SUPER_ADMIN";
                        const refreshEndpoint = isSuperAdmin
                            ? "/api/v1/auth/super-admin/refresh"
                            : "/api/v1/auth/refresh";

                        const refreshRes = await fetch(`${this.baseUrl}${refreshEndpoint}`, {
                            method: "POST",
                            headers: {
                                "Content-Type": "application/json",
                                ...(collegeId ? { "X-College-ID": collegeId } : {}),
                            },
                            body: JSON.stringify({ refreshToken }),
                        });

                        if (refreshRes.ok) {
                            const refreshJson: ApiResponse<AuthTokenResponse> = await refreshRes.json();
                            setAccessToken(refreshJson.data.accessToken);
                            this.isRefreshing = false;
                            // Retry original request with fresh token
                            return this.request<T>(endpoint, options, false);
                        } else {
                            logout();
                            if (typeof window !== "undefined") {
                                window.location.href = "/login?expired=true";
                            }
                        }
                    } catch {
                        logout();
                    } finally {
                        this.isRefreshing = false;
                    }
                }
            }

            let responseData: ApiResponse<T>;
            const rawText = await response.text();
            try {
                responseData = JSON.parse(rawText);
            } catch {
                if (!response.ok) {
                    throw new Error(
                        `Backend server unreachable (${response.status} ${response.statusText}). Please verify Spring Boot is running on port 8080.`
                    );
                }
                throw new Error("Received non-JSON response from server.");
            }

            if (!response.ok || !responseData.success) {
                let errorMsg = responseData.error?.message;
                if (responseData.error?.details && typeof responseData.error.details === "object") {
                    const fieldErrors = Object.entries(responseData.error.details)
                        .map(([field, msg]) => `${field}: ${msg}`)
                        .join(", ");
                    if (fieldErrors) {
                        errorMsg = `${errorMsg} (${fieldErrors})`;
                    }
                }
                throw new Error(errorMsg || `Request failed with HTTP status ${response.status}`);
            }

            return responseData;
        } catch (err: any) {
            throw new Error(err.message || "Network request failed. Is the backend running?");
        }
    }

    get<T>(endpoint: string, options?: RequestInit) {
        return this.request<T>(endpoint, { ...options, method: "GET" });
    }

    post<T>(endpoint: string, body?: any, options?: RequestInit) {
        return this.request<T>(endpoint, {
            ...options,
            method: "POST",
            body: body instanceof FormData ? body : body ? JSON.stringify(body) : undefined,
        });
    }



    put<T>(endpoint: string, body?: any, options?: RequestInit) {
        return this.request<T>(endpoint, {
            ...options,
            method: "PUT",
            body: body ? JSON.stringify(body) : undefined,
        });
    }
    patch<T>(endpoint: string, body?: any, options?: RequestInit) {
        return this.request<T>(endpoint, {
            ...options,
            method: "PATCH",
            body: body instanceof FormData ? body : body ? JSON.stringify(body) : undefined,
        });
    }

    delete<T>(endpoint: string, options?: RequestInit) {
        return this.request<T>(endpoint, { ...options, method: "DELETE" });
    }
}

export const apiClient = new ApiClient();