/* FellowLift Phase 3 — OAuth 2.0 PKCE (Basic Profile Only), Guest Mode & Offline-First Sync
 *
 * Security rules:
 * - ZERO client secrets in client code.
 * - Requests ONLY `openid email profile` scopes (NEVER Gmail mailbox access).
 * - Native apps MUST use system browser / ASWebAuthenticationSession / Custom Tabs, never embedded WebView.
 * - On iOS, Sign in with Apple satisfies App Store Guideline 4.8.
 * - Backups & exports STRIP sensitive tokens (`githubToken`, `users`, password hashes).
 * - Offline-first sync supports per-record `updatedAt`, `deletedAt` tombstones, conflict logs, and account deletion.
 */
(function (root) {
  "use strict";

  const GOOGLE_SCOPES = "openid email profile";
  const SECRET_KEYS = ["githubToken", "users", "passwordHash", "accessToken", "refreshToken"];

  function base64Url(bytes) {
    let bin = "";
    for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
    const b64 = typeof btoa === "function" ? btoa(bin) : Buffer.from(bytes).toString("base64");
    return b64.replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
  }

  function generateCodeVerifier(length = 64) {
    const arr = new Uint8Array(Math.max(43, Math.min(128, length)));
    if (root.crypto && root.crypto.getRandomValues) root.crypto.getRandomValues(arr);
    else {
      for (let i = 0; i < arr.length; i++) arr[i] = Math.floor(Math.random() * 256);
    }
    return base64Url(arr).slice(0, length);
  }

  async function generateCodeChallenge(verifier) {
    const enc = new TextEncoder().encode(String(verifier || ""));
    const subtle = root.crypto?.subtle;
    if (!subtle) throw new Error("WebCrypto subtle API unavailable for PKCE S256.");
    const digest = new Uint8Array(await subtle.digest("SHA-256", enc));
    return base64Url(digest);
  }

  function buildGoogleAuthUrl({ clientId, redirectUri, state, codeChallenge }) {
    if (!clientId || !redirectUri || !codeChallenge) {
      throw new Error("Missing clientId, redirectUri, or PKCE codeChallenge.");
    }
    const params = new URLSearchParams({
      client_id: clientId,
      redirect_uri: redirectUri,
      response_type: "code",
      scope: GOOGLE_SCOPES,
      code_challenge: codeChallenge,
      code_challenge_method: "S256",
      state: state || "",
      prompt: "select_account",
    });
    return `https://accounts.google.com/o/oauth2/v2/auth?${params.toString()}`;
  }

  function stripSecrets(obj) {
    if (!obj || typeof obj !== "object") return obj;
    const copy = Array.isArray(obj) ? obj.map(stripSecrets) : {};
    if (!Array.isArray(obj)) {
      Object.keys(obj).forEach((k) => {
        if (SECRET_KEYS.includes(k)) return;
        copy[k] = stripSecrets(obj[k]);
      });
    }
    return copy;
  }

  /**
   * Offline-first per-record merge supporting tombstones (`deletedAt`) and conflict reporting.
   * Each record shape: { id, updatedAt (ISO string), deletedAt?: (ISO string), ...data }
   */
  function mergeRecordsWithTombstones(localList, remoteList) {
    const byId = new Map();
    const conflicts = [];
    const put = (rec, origin) => {
      if (!rec || !rec.id) return;
      const cur = byId.get(rec.id);
      if (!cur) { byId.set(rec.id, { rec: Object.assign({}, rec), origin }); return; }
      const tCur = Date.parse(cur.rec.deletedAt || cur.rec.updatedAt || "") || 0;
      const tNew = Date.parse(rec.deletedAt || rec.updatedAt || "") || 0;
      if (tNew === tCur && JSON.stringify(cur.rec) !== JSON.stringify(rec)) {
        conflicts.push({ id: rec.id, local: cur.rec, remote: rec });
      }
      if (tNew > tCur) {
        if (cur.rec.updatedAt && rec.updatedAt && JSON.stringify(cur.rec) !== JSON.stringify(rec)) {
          conflicts.push({ id: rec.id, winner: origin, localUpdatedAt: cur.rec.updatedAt, remoteUpdatedAt: rec.updatedAt });
        }
        byId.set(rec.id, { rec: Object.assign({}, rec), origin });
      }
    };
    (localList || []).forEach((r) => put(r, "local"));
    (remoteList || []).forEach((r) => put(r, "remote"));

    const active = [];
    const tombstones = [];
    byId.forEach(({ rec }) => {
      if (rec.deletedAt) tombstones.push(rec);
      else active.push(rec);
    });
    return { active, tombstones, conflicts };
  }

  function sanitizeFilename(raw) {
    const base = String(raw || "FellowLift_Export.json")
      .split(/[\\/]/).pop()
      .replace(/[^A-Za-z0-9._-]/g, "_")
      .replace(/^\.+/, "");
    return base || "FellowLift_Export.json";
  }

  function supportsAppleSignIn() {
    return !!(root.webkit && root.webkit.messageHandlers && root.webkit.messageHandlers.fellowliftAppleSignIn);
  }

  function triggerAppleSignIn() {
    if (!supportsAppleSignIn()) return false;
    root.webkit.messageHandlers.fellowliftAppleSignIn.postMessage({ action: "signIn" });
    return true;
  }

  function deleteLocalAccountData(keys) {
    (keys || ["fellowlift_apple_state_v2", "fellowlift_sync_vault_v1", "fellowlift_conf_profile_v1", "fellowlift_conf_events_cache_v1", "fellowlift_conf_feedback_v1", "fellowlift_geocode_cache_v1"]).forEach((k) => {
      try { root.localStorage?.removeItem(k); } catch (_) {}
    });
  }

  const api = {
    GOOGLE_SCOPES, SECRET_KEYS, generateCodeVerifier, generateCodeChallenge,
    buildGoogleAuthUrl, stripSecrets, mergeRecordsWithTombstones,
    sanitizeFilename, supportsAppleSignIn, triggerAppleSignIn, deleteLocalAccountData,
  };
  if (typeof module !== "undefined" && module.exports) module.exports = api;
  root.FLAuthSync = api;
})(typeof window !== "undefined" ? window : globalThis);
