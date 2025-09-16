import apiConfig from "@/config/api";

export async function refreshAccessToken() {
  try {
    // call refresh endpoint which reads the refresh token from HttpOnly cookie
    const resp = await fetch(apiConfig.endpoints.auth.refresh, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      credentials: "include",
    });

    if (!resp.ok) return false;

    const data = await resp.json();
    if (data.token) localStorage.setItem("token", data.token);
    if (data.user) localStorage.setItem("user", JSON.stringify(data.user));
    return true;
  } catch (err) {
    console.error("Failed to refresh token", err);
    return false;
  }
}
