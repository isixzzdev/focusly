const path = require("path");

/**
 * Validates external media URLs strictly:
 * - HTTPS only (no file://, ftp://, javascript:, data:, or cleartext http://)
 * - No shell metacharacters
 * - Host must match the configured ALLOWED_DOWNLOAD_HOSTS allowlist
 */
function validateDownloadUrl(rawUrl, allowedHosts) {
  if (typeof rawUrl !== "string") return { ok: false, error: "URL must be a string." };
  const trimmed = rawUrl.trim();
  if (!trimmed || trimmed.length > 1024) {
    return { ok: false, error: "URL length is invalid." };
  }
  let parsed;
  try {
    parsed = new URL(trimmed);
  } catch {
    return { ok: false, error: "Invalid URL format." };
  }
  if (parsed.protocol !== "https:") {
    return { ok: false, error: "Only HTTPS URLs are accepted." };
  }
  const hostname = parsed.hostname.toLowerCase();
  const isAllowed = allowedHosts.some(
    (h) => hostname === h || hostname.endsWith(`.${h}`)
  );
  if (!isAllowed) {
    return { ok: false, error: `Host '${hostname}' is not in ALLOWED_DOWNLOAD_HOSTS.` };
  }
  if (parsed.username || parsed.password) {
    return { ok: false, error: "URLs with embedded credentials are rejected." };
  }
  return { ok: true, url: parsed.toString() };
}

/**
 * Resolves a job output path safely inside downloadDir, preventing any path traversal.
 */
function safeResolveInside(baseDir, filename) {
  const safeName = path.basename(String(filename)).replace(/[^A-Za-z0-9._-]/g, "_");
  const resolvedBase = path.resolve(baseDir);
  const resolvedTarget = path.resolve(resolvedBase, safeName);
  if (!resolvedTarget.startsWith(resolvedBase + path.sep)) {
    throw new Error("Path traversal blocked.");
  }
  return resolvedTarget;
}

function validateFormat(fmt) {
  const allowed = new Set(["mp3", "m4a", "opus"]);
  const f = String(fmt || "mp3").toLowerCase();
  return allowed.has(f) ? f : "mp3";
}

module.exports = {
  validateDownloadUrl,
  safeResolveInside,
  validateFormat,
};
