import axios from "axios";
import type { Data } from "../types";
export const api = axios.create({ baseURL: "/api", timeout: 15000 });
let csrf: Promise<unknown> | undefined;
api.interceptors.request.use(async (config) => {
  if (config.method !== "get" && !document.cookie.includes("XSRF-TOKEN=")) {
    await (csrf ??= api.get("/auth/csrf").finally(() => (csrf = undefined)));
  }
  return config;
});
let refresh: Promise<unknown> | undefined;
api.interceptors.response.use(
  (r) => r,
  async (e) => {
    const c = e.config;
    if (
      e.response?.status === 401 &&
      !c.retried &&
      !c.url.startsWith("/auth/")
    ) {
      c.retried = true;
      await (refresh ??= api
        .post("/auth/refresh")
        .finally(() => (refresh = undefined)));
      return api(c);
    }
    throw e;
  },
);
export async function snapshot(): Promise<Data> {
  const { data: profile } = await api.get("/users/me");
  const [groups, friends, notifications] = await Promise.all(
    ["/groups", "/friends", "/notifications"].map((p) => api.get(p)),
  );
  return {
    ...profile,
    groups: groups.data,
    friends: friends.data,
    notifications: notifications.data,
  };
}
export function errorText(e: unknown) {
  return axios.isAxiosError(e)
    ? e.response?.data?.message ||
        (
          {
            429: "Too many requests. Wait a minute.",
            403: "Access denied. Check your sign-in details or demo profile.",
            400: "Check the form fields.",
          } as Record<number, string>
        )[e.response?.status || 0] ||
        "Could not reach SettleUp. Please retry."
    : String(e);
}
