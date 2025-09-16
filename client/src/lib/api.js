import apiConfig from "@/config/api";
import { refreshAccessToken } from "@/lib/auth";

/**
 * apiFetch wraps fetch to attach Authorization header from localStorage token,
 * include credentials (for refresh cookie), and automatically try token refresh on 401.
 * Usage: apiFetch(url, options) - url can be relative or absolute.
 */
export async function apiFetch(url, options = {}) {
  const resolvedUrl = url.startsWith("http")
    ? url
    : `${apiConfig.baseUrl}${url.startsWith("/") ? "" : "/"}${url}`;

  const token = localStorage.getItem("token");

  const headers = new Headers(options.headers || {});
  // Only set a default Content-Type when the body is not FormData
  const body = options.body;
  if (!(body instanceof FormData)) {
    headers.set(
      "Content-Type",
      headers.get("Content-Type") || "application/json"
    );
  }
  if (token) headers.set("Authorization", `Bearer ${token}`);

  const opts = {
    ...options,
    credentials: options.credentials || "include",
    headers,
  };

  let resp = await fetch(resolvedUrl, opts);

  if (resp.status === 401) {
    // try refresh
    const refreshed = await refreshAccessToken();
    if (refreshed) {
      const newToken = localStorage.getItem("token");
      if (newToken) headers.set("Authorization", `Bearer ${newToken}`);
      const retryOpts = { ...opts, headers };
      resp = await fetch(resolvedUrl, retryOpts);
    }
  }

  return resp;
}

export default apiFetch;
