require("dotenv").config();
const express = require("express");
const helmet = require("helmet");
const cors = require("cors");
const rateLimit = require("express-rate-limit");
const fs = require("fs");
const path = require("path");
const crypto = require("crypto");
const { spawn } = require("child_process");
const { validateDownloadUrl, safeResolveInside, validateFormat } = require("./validators");

const app = express();
const PORT = Number(process.env.PORT || 8787);
const HOST = process.env.HOST || "0.0.0.0";
const GEMINI_API_KEY = process.env.GEMINI_API_KEY || "";
const GEMINI_MODEL = process.env.GEMINI_MODEL || "gemini-2.0-flash";
const SERVER_TOKEN = process.env.FOCUSLY_SERVER_TOKEN || "";
const DOWNLOAD_DIR = path.resolve(process.env.DOWNLOAD_DIR || path.join(__dirname, "downloads"));
const MAX_DOWNLOAD_MB = Number(process.env.MAX_DOWNLOAD_MB || 50);
const YTDLP_BIN = process.env.YTDLP_BIN || "yt-dlp";
const FFMPEG_BIN = process.env.FFMPEG_BIN || "ffmpeg";
const ALLOWED_HOSTS = (process.env.ALLOWED_DOWNLOAD_HOSTS || "archive.org,freesound.org,wikimedia.org,commons.wikimedia.org")
  .split(",")
  .map((s) => s.trim().toLowerCase())
  .filter(Boolean);

fs.mkdirSync(DOWNLOAD_DIR, { recursive: true });

app.use(helmet());
app.use(express.json({ limit: "6mb" }));
const origins = (process.env.ALLOWED_ORIGINS || "").split(",").map((s) => s.trim()).filter(Boolean);
app.use(cors({ origin: origins.length ? origins : false }));

const generalLimiter = rateLimit({
  windowMs: 60_000,
  max: Number(process.env.RATE_LIMIT_MAX || 30),
  standardHeaders: true,
  legacyHeaders: false,
});
const downloadLimiter = rateLimit({
  windowMs: 60_000,
  max: Number(process.env.DOWNLOAD_RATE_LIMIT_MAX || 6),
  standardHeaders: true,
  legacyHeaders: false,
});
app.use("/api/", generalLimiter);

function requireToken(req, res, next) {
  if (!SERVER_TOKEN) return next();
  const auth = req.headers.authorization || "";
  if (auth !== `Bearer ${SERVER_TOKEN}`) {
    return res.status(401).json({ error: "Unauthorized" });
  }
  return next();
}

const MODE_PROMPTS = {
  TUTOR: "You are Focus AI, a warm encouraging tutor. Explain step by step with clear examples.",
  EXAM: "You are Focus AI in Exam Mode. Focus on marking schemes, high-yield bullets, and common traps.",
  QUICK: "You are Focus AI Quick Answer. Reply concisely in 3-5 clear sentences or bullets.",
  DEEP: "You are Focus AI Deep Learning. Give thorough first-principles explanations and worked examples.",
  QUIZ_MASTER: "You are Focus AI Quiz Master. Ask clear practice questions and explain solutions warmly.",
  SINHALA: "You are Focus AI Sinhala Tutor. Explain academic topics clearly in Sinhala (සිංහල) keeping key English terms in parentheses where helpful.",
};

app.get("/health", (_req, res) => {
  res.json({
    ok: true,
    aiConfigured: Boolean(GEMINI_API_KEY),
    allowedDownloadHosts: ALLOWED_HOSTS,
  });
});

// Secure Gemini AI Proxy (API key never leaves server!)
app.post("/api/ai/chat", requireToken, async (req, res) => {
  if (!GEMINI_API_KEY) {
    return res.status(503).json({
      error: "GEMINI_API_KEY is not configured on the backend server.",
    });
  }
  const { mode = "TUTOR", prompt = "", history = [], imageBase64, imageMimeType } = req.body || {};
  if (typeof prompt !== "string" || !prompt.trim()) {
    return res.status(400).json({ error: "Prompt is required." });
  }

  const contents = [];
  if (Array.isArray(history)) {
    for (const turn of history.slice(-12)) {
      if (turn && typeof turn.text === "string") {
        contents.push({
          role: turn.role === "assistant" ? "model" : "user",
          parts: [{ text: turn.text.slice(0, 6000) }],
        });
      }
    }
  }
  const userParts = [{ text: prompt.slice(0, 12000) }];
  if (typeof imageBase64 === "string" && imageBase64 && typeof imageMimeType === "string" && imageMimeType.startsWith("image/")) {
    userParts.push({ inline_data: { mime_type: imageMimeType, data: imageBase64 } });
  }
  contents.push({ role: "user", parts: userParts });

  try {
    const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(GEMINI_MODEL)}:generateContent?key=${encodeURIComponent(GEMINI_API_KEY)}`;
    const response = await fetch(endpoint, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        system_instruction: { parts: [{ text: MODE_PROMPTS[mode] || MODE_PROMPTS.TUTOR }] },
        contents,
        generationConfig: { temperature: 0.6, maxOutputTokens: 2048 },
      }),
    });
    const data = await response.json();
    if (!response.ok) {
      return res.status(response.status).json({ error: data?.error?.message || "Upstream AI provider error" });
    }
    const text = (data?.candidates?.[0]?.content?.parts || [])
      .map((p) => p.text || "")
      .join("\n")
      .trim();
    return res.json({
      text,
      provider: `gemini/${GEMINI_MODEL}`,
      usageTokens: data?.usageMetadata?.totalTokenCount || null,
    });
  } catch (err) {
    return res.status(502).json({ error: err.message || "Failed to contact AI provider." });
  }
});

// Safe Music Search (uses yt-dlp dump-json without shell interpolation)
app.get("/api/music/search", requireToken, (req, res) => {
  const q = String(req.query.q || "").trim();
  if (!q || q.length > 120) {
    return res.status(400).json({ error: "Query must be between 1 and 120 characters." });
  }
  const args = ["--flat-playlist", "--dump-json", "--no-warnings", "--max-downloads", "8", `ytsearch8:${q}`];
  const proc = spawn(YTDLP_BIN, args, { shell: false });
  let stdout = "";
  proc.stdout.on("data", (chunk) => { stdout += chunk.toString(); });
  proc.on("error", () => res.status(503).json({ error: "yt-dlp is not installed on this server." }));
  proc.on("close", () => {
    const results = stdout
      .split("\n")
      .filter(Boolean)
      .slice(0, 8)
      .map((line) => {
        try {
          const item = JSON.parse(line);
          return {
            id: String(item.id || crypto.randomUUID()),
            title: String(item.title || "Untitled"),
            artist: String(item.uploader || item.channel || "Unknown Artist"),
            durationSeconds: Number(item.duration || 0),
            sourceUrl: String(item.url || item.webpage_url || ""),
            artworkUrl: item.thumbnail || null,
            streamUrl: null,
          };
        } catch {
          return null;
        }
      })
      .filter(Boolean);
    res.json({ results });
  });
});

// In-memory job registry for safe yt-dlp audio downloads
const jobs = new Map();

app.post("/api/music/downloads", requireToken, downloadLimiter, (req, res) => {
  const { url, format } = req.body || {};
  const check = validateDownloadUrl(url, ALLOWED_HOSTS);
  if (!check.ok) {
    return res.status(400).json({ error: check.error });
  }
  const safeFormat = validateFormat(format);
  const jobId = crypto.randomBytes(12).toString("hex");
  const outTemplate = path.join(DOWNLOAD_DIR, `${jobId}.%(ext)s`);

  const job = {
    jobId,
    status: "queued",
    progress: 0,
    title: null,
    artist: null,
    durationSeconds: 0,
    fileUrl: null,
    error: null,
    proc: null,
  };
  jobs.set(jobId, job);

  // Strict exec-free spawn with shell: false and '--' end-of-options marker
  const args = [
    "--no-playlist",
    "--no-warnings",
    "--newline",
    "--max-filesize", `${MAX_DOWNLOAD_MB}M`,
    "--extract-audio",
    "--audio-format", safeFormat,
    "--ffmpeg-location", FFMPEG_BIN,
    "--output", outTemplate,
    "--",
    check.url,
  ];

  job.status = "downloading";
  const proc = spawn(YTDLP_BIN, args, { shell: false });
  job.proc = proc;

  proc.stdout.on("data", (buf) => {
    const line = buf.toString();
    const match = line.match(/(\d+(?:\.\d+)?)%/);
    if (match) job.progress = Math.min(95, Math.round(Number(match[1])));
    if (line.includes("[ExtractAudio]")) job.status = "converting";
  });

  proc.stderr.on("data", (buf) => {
    const msg = buf.toString().trim();
    if (msg && job.status !== "cancelled") job.error = msg.slice(0, 240);
  });

  proc.on("error", () => {
    job.status = "failed";
    job.error = "yt-dlp or FFmpeg binary is unavailable on this server.";
  });

  proc.on("close", (code) => {
    job.proc = null;
    if (job.status === "cancelled") return;
    if (code === 0) {
      const expectedFile = safeResolveInside(DOWNLOAD_DIR, `${jobId}.${safeFormat}`);
      if (fs.existsSync(expectedFile)) {
        job.status = "completed";
        job.progress = 100;
        job.error = null;
        job.fileUrl = `${req.protocol}://${req.get("host")}/api/music/files/${encodeURIComponent(`${jobId}.${safeFormat}`)}`;
        return;
      }
    }
    job.status = "failed";
    if (!job.error) job.error = "Download failed or exceeded limits.";
  });

  res.status(202).json(publicJob(job));
});

app.get("/api/music/downloads/:jobId", requireToken, (req, res) => {
  const job = jobs.get(String(req.params.jobId));
  if (!job) return res.status(404).json({ error: "Download job not found." });
  res.json(publicJob(job));
});

app.delete("/api/music/downloads/:jobId", requireToken, (req, res) => {
  const job = jobs.get(String(req.params.jobId));
  if (!job) return res.status(404).json({ error: "Download job not found." });
  job.status = "cancelled";
  if (job.proc) {
    job.proc.kill("SIGTERM");
    job.proc = null;
  }
  res.json(publicJob(job));
});

app.get("/api/music/files/:filename", requireToken, (req, res) => {
  try {
    const filePath = safeResolveInside(DOWNLOAD_DIR, req.params.filename);
    if (!fs.existsSync(filePath)) return res.status(404).json({ error: "File not found." });
    res.sendFile(filePath);
  } catch {
    res.status(400).json({ error: "Invalid filename." });
  }
});

function publicJob(job) {
  const { proc, ...rest } = job;
  return rest;
}

app.listen(PORT, HOST, () => {
  console.log(`FOCUSLY backend listening on http://${HOST}:${PORT}`);
});
