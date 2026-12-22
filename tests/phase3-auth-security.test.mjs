import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { createRequire } from "node:module";

const require = createRequire(import.meta.url);
const auth = require("../apple/shared-web/auth-sync.js");
const ROOT = path.resolve(import.meta.dirname, "..");

test("Phase 3 Auth: Google OAuth PKCE requests only basic profile scopes (no Gmail)", async () => {
  assert.equal(auth.GOOGLE_SCOPES, "openid email profile");
  assert.ok(!auth.GOOGLE_SCOPES.includes("gmail"), "Must never request Gmail scopes");
  const verifier = auth.generateCodeVerifier(64);
  assert.ok(verifier.length >= 43);
  const challenge = await auth.generateCodeChallenge(verifier);
  const url = auth.buildGoogleAuthUrl({
    clientId: "demo-client-id.apps.googleusercontent.com",
    redirectUri: "https://fellowlift.app/callback",
    state: "csrf_123",
    codeChallenge: challenge,
  });
  assert.ok(url.includes("code_challenge_method=S256"));
  assert.ok(url.includes("scope=openid+email+profile"));
});

test("Phase 3 Sync: tombstones propagate deletions and secrets are stripped from exports", () => {
  const local = [
    { id: "r1", title: "Old Title", updatedAt: "2026-12-20T10:00:00Z" },
    { id: "r2", title: "Keep Me", updatedAt: "2026-12-21T10:00:00Z" },
  ];
  const remote = [
    { id: "r1", title: "Deleted", updatedAt: "2026-12-20T10:00:00Z", deletedAt: "2026-12-22T12:00:00Z" },
    { id: "r3", title: "New Remote", updatedAt: "2026-12-22T11:00:00Z" },
  ];
  const merged = auth.mergeRecordsWithTombstones(local, remote);
  assert.equal(merged.active.length, 2);
  assert.equal(merged.tombstones.length, 1);
  assert.equal(merged.tombstones[0].id, "r1");

  const clean = auth.stripSecrets({ name: "User", githubToken: "ghp_secret", users: { a: "hash" }, nested: { accessToken: "tok" } });
  assert.equal(clean.githubToken, undefined);
  assert.equal(clean.users, undefined);
  assert.equal(clean.nested.accessToken, undefined);
  assert.equal(clean.name, "User");
  assert.equal(auth.sanitizeFilename("../../etc/passwd.json"), "passwd.json");
});

test("Phase 3 Security hardening verified on macOS, iOS, and Web", () => {
  const macSwift = fs.readFileSync(path.join(ROOT, "apple/macOS/main.swift"), "utf8");
  const iosPlist = fs.readFileSync(path.join(ROOT, "apple/iOS/FellowLift/Info.plist"), "utf8");
  const macPlist = fs.readFileSync(path.join(ROOT, "apple/macOS/Info.plist"), "utf8");
  const iosSwift = fs.readFileSync(path.join(ROOT, "apple/iOS/FellowLift/ContentView.swift"), "utf8");
  const indexHtml = fs.readFileSync(path.join(ROOT, "apple/shared-web/index.html"), "utf8");

  assert.doesNotMatch(macSwift, /allowUniversalAccessFromFileURLs/, "Removed dangerous universal file access");
  assert.doesNotMatch(macSwift, /allowFileAccessFromFileURLs/, "Removed dangerous file access flag");
  assert.match(macSwift, /lastPathComponent/, "Sanitized macOS save filename");
  assert.match(iosPlist, /<key>NSAllowsArbitraryLoads<\/key>\s*<false\/>/, "iOS ATS hardened");
  assert.match(macPlist, /<key>NSAllowsArbitraryLoads<\/key>\s*<false\/>/, "macOS ATS hardened");
  assert.match(iosSwift, /ASAuthorizationAppleIDProvider/, "iOS Sign in with Apple (Guideline 4.8) wired");
  assert.match(indexHtml, /Content-Security-Policy/, "CSP meta header added");
});
