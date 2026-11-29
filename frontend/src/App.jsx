import { useEffect, useMemo, useState } from "react";
import MapView from "./MapView.jsx";
import "./App.css";

const API_BASE = import.meta.env.VITE_API_BASE_URL || "";

const CATEGORIES = [
  { value: "POTHOLE", label: "Road damage", icon: "◉" },
  { value: "STREETLIGHT", label: "Streetlight", icon: "✦" },
  { value: "WASTE", label: "Waste", icon: "♻" },
  { value: "DRAINAGE", label: "Drainage", icon: "≈" },
  { value: "OTHER", label: "Other issue", icon: "＋" },
];

const STATUSES = [
  "SUBMITTED",
  "UNDER_REVIEW",
  "ASSIGNED",
  "IN_PROGRESS",
  "AWAITING_CITIZEN_CONFIRMATION",
  "RESOLVED",
  "REOPENED",
  "REJECTED",
];

const DETAIL_SUGGESTIONS = [
  "near a school or crossing",
  "blocking the footpath",
  "after recent rainfall",
  "causing traffic delays",
];

async function api(path, options = {}) {
  const headers = { Accept: "application/json", ...(options.headers || {}) };
  if (options.body !== undefined && !(options.body instanceof FormData)) headers["Content-Type"] = "application/json";
  if (options.token) headers.Authorization = "Bearer " + options.token;

  let response;
  try {
    response = await fetch(API_BASE + path, { ...options, headers });
  } catch {
    throw new Error("Could not reach CivicRise. Check that the services are running.");
  }

  const text = await response.text();
  let payload = null;
  try {
    payload = text ? JSON.parse(text) : null;
  } catch {
    payload = text;
  }

  if (!response.ok) {
    const message =
      (payload && (payload.message || payload.detail || payload.error)) ||
      "Request failed with status " + response.status + ".";
    const error = new Error(message);
    error.status = response.status;
    throw error;
  }
  return payload;
}

function ReportPhoto({ photoUrl, token, className = "report-photo" }) {
  const [source, setSource] = useState("");

  useEffect(() => {
    if (!photoUrl) {
      setSource("");
      return undefined;
    }
    if (photoUrl.startsWith("data:image/") || /^https?:\/\//i.test(photoUrl)) {
      setSource(photoUrl);
      return undefined;
    }

    const controller = new AbortController();
    let objectUrl = "";
    fetch(API_BASE + photoUrl, {
      headers: token ? { Authorization: "Bearer " + token } : {},
      signal: controller.signal,
    })
      .then((response) => {
        if (!response.ok) throw new Error("Photo unavailable");
        return response.blob();
      })
      .then((blob) => {
        objectUrl = URL.createObjectURL(blob);
        setSource(objectUrl);
      })
      .catch(() => setSource(""));

    return () => {
      controller.abort();
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [photoUrl, token]);

  return source ? <img className={className} src={source} alt="Photo attached to this civic report" loading="lazy" /> : null;
}

function readSavedSession() {
  try {
    const saved = sessionStorage.getItem("civicrise-session");
    return saved ? JSON.parse(saved) : null;
  } catch {
    return null;
  }
}

function categoryName(value) {
  const found = CATEGORIES.find((item) => item.value === value);
  return found ? found.label : "Other issue";
}

function statusName(value) {
  return String(value || "SUBMITTED")
    .toLowerCase()
    .replaceAll("_", " ")
    .replace(/\b\w/g, (letter) => letter.toUpperCase());
}

function dateName(value) {
  if (!value) return "Just submitted";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "Recently";
  return new Intl.DateTimeFormat("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
  }).format(date);
}

function statusClass(value) {
  return String(value || "submitted").toLowerCase().replaceAll("_", "-");
}

function categorySuggestion(description) {
  const text = description.toLowerCase();
  if (/pothole|crater|road damage|broken road|asphalt/.test(text)) return "POTHOLE";
  if (/street ?light|lamp post|dark street|light is out/.test(text)) return "STREETLIGHT";
  if (/garbage|rubbish|waste|dump|litter|trash/.test(text)) return "WASTE";
  if (/drain|sewage|overflow|waterlogging|flooded/.test(text)) return "DRAINAGE";
  return "";
}

function Brand({ compact = false }) {
  return (
    <div className={"brand " + (compact ? "brand-compact" : "")}>
      <div className="brand-seal" aria-hidden="true"><span>CR</span></div>
      <div>
        <div className="brand-name">CivicRise</div>
        {!compact && <div className="brand-caption">CITIZEN ACCOUNTABILITY</div>}
      </div>
    </div>
  );
}

function AuthScreen({ onAuthenticated }) {
  const [mode, setMode] = useState("login");
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      const path = mode === "register" ? "/api/auth/register" : "/api/auth/login";
      const body =
        mode === "register"
          ? { fullName: fullName.trim(), email: email.trim(), password }
          : { email: email.trim(), password };
      const result = await api(path, { method: "POST", body: JSON.stringify(body) });
      if (!result || !result.accessToken) throw new Error("The server did not return a sign-in token.");
      onAuthenticated(result);
    } catch (issue) {
      setError(issue.message || "Please check your details and try again.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="auth-page">
      <header className="public-header">
        <Brand />
        <div className="public-header-note"><span className="live-dot" /> A clearer way to improve your neighbourhood</div>
      </header>
      <main className="auth-layout">
        <section className="welcome-panel">
          <div className="welcome-copy">
            <div className="eyebrow light-eyebrow"><span className="eyebrow-line" /> A CIVIC SERVICE FOR EVERY STREET</div>
            <h1>Better streets<br /><em>begin with us.</em></h1>
            <p className="welcome-lede">
              Report local infrastructure issues, follow their progress, and help make civic services more accountable.
            </p>
            <div className="welcome-divider" />
            <div className="welcome-points">
              <div><span className="point-mark">01</span><span>Report a local issue with its location</span></div>
              <div><span className="point-mark">02</span><span>Follow every update in one place</span></div>
              <div><span className="point-mark">03</span><span>Help your city act with transparency</span></div>
            </div>
          </div>
          <div className="welcome-foot">
            <span>BUILT FOR CITIZENS. DESIGNED FOR ACCOUNTABILITY.</span>
            <span>EST. 2026</span>
          </div>
        </section>

        <section className="auth-card-wrap">
          <div className="auth-card">
            <div className="auth-card-heading">
              <div className="eyebrow"><span className="eyebrow-line" /> CIVICRISE PORTAL</div>
              <h2>{mode === "login" ? "Welcome back" : "Join your community"}</h2>
              <p>{mode === "login" ? "Sign in to continue to your civic dashboard." : "Create a citizen account to report and follow issues."}</p>
            </div>

            <div className="auth-tabs" role="tablist" aria-label="Account access">
              <button className={mode === "login" ? "active" : ""} onClick={() => { setMode("login"); setError(""); }} type="button">Sign in</button>
              <button className={mode === "register" ? "active" : ""} onClick={() => { setMode("register"); setError(""); }} type="button">Create account</button>
            </div>

            <form className="auth-form" onSubmit={submit}>
              {mode === "register" && (
                <label>
                  <span>Full name</span>
                  <input autoComplete="name" maxLength="80" onChange={(event) => setFullName(event.target.value)} placeholder="Your full name" required value={fullName} />
                </label>
              )}
              <label>
                <span>Email address</span>
                <input autoComplete="email" onChange={(event) => setEmail(event.target.value)} placeholder="name@example.com" required type="email" value={email} />
              </label>
              <label>
                <span>Password</span>
                <input autoComplete={mode === "login" ? "current-password" : "new-password"} minLength={mode === "register" ? 10 : undefined} onChange={(event) => setPassword(event.target.value)} placeholder={mode === "register" ? "At least 10 characters" : "Enter your password"} required type="password" value={password} />
              </label>
              {error && <div className="form-alert" role="alert">{error}</div>}
              <button className="button button-primary auth-submit" disabled={busy} type="submit">
                {busy ? "Please wait…" : mode === "login" ? "Sign in to CivicRise" : "Create citizen account"}
                <span aria-hidden="true">↗</span>
              </button>
            </form>

            <div className="auth-footnote">
              <span className="lock-mark">◇</span>
              Your account is protected. Admin access is assigned by the city.
            </div>
          </div>
          <div className="auth-card-bottom">
            <span>PUBLIC SERVICE, MADE VISIBLE</span>
            <span>© CIVICRISE</span>
          </div>
        </section>
      </main>
      <footer className="public-footer">
        <span>INDIA · SMART CITY INITIATIVE</span>
        <span>REPORT RESPONSIBLY. FOLLOW THROUGH.</span>
      </footer>
    </div>
  );
}

function ReportCard({ report, admin, token, onUpdate, onCitizenResolution, allReports = [] }) {
  const linkedReports = admin ? allReports.filter((item) => item.primaryReportId === report.id) : [];
  const [showLinked, setShowLinked] = useState(linkedReports.length > 0);
  const [nextStatus, setNextStatus] = useState(report.status || "SUBMITTED");
  const [saving, setSaving] = useState(false);
  const [resolutionSaving, setResolutionSaving] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => setNextStatus(report.status || "SUBMITTED"), [report.status]);
  useEffect(() => setShowLinked(linkedReports.length > 0), [linkedReports.length, report.id]);

  async function saveStatus() {
    setSaving(true);
    setError("");
    try {
      await onUpdate(report.id, nextStatus);
    } catch (issue) {
      setError(issue.message);
    } finally {
      setSaving(false);
    }
  }

  async function sendCitizenResolution(action) {
    setResolutionSaving(true);
    setError("");
    try {
      await onCitizenResolution(report.id, action);
    } catch (issue) {
      setError(issue.message || "Could not update this report.");
    } finally {
      setResolutionSaving(false);
    }
  }

  return (
    <article className={`report-card ${admin && linkedReports.length > 0 ? "report-card-community" : ""}`}>
      <div className="report-card-icon" aria-hidden="true">{categorySymbol(report.category)}</div>
      <div className="report-main">
        <div className="report-title-line">
          <h3>{report.title || "Civic issue"}</h3>
          <span className={"status-pill " + statusClass(report.status)}>{statusName(report.status)}</span>
        </div>
        {admin && (
          <div className="primary-signal">
            <span className="primary-tag">PRIMARY ISSUE</span>
            <strong>{report.supportCount || 1} distinct resident{(report.supportCount || 1) === 1 ? "" : "s"} reporting</strong>
            {linkedReports.length > 0 && <span className="linked-count-tag">+{linkedReports.length} linked report{linkedReports.length === 1 ? "" : "s"}</span>}
            <small>Ranked by community support</small>
          </div>
        )}
        {!admin && report.primaryReportId && (
          <div className="linked-report-note">
            Linked to the nearby primary issue · {report.supportCount || 1} distinct resident{(report.supportCount || 1) === 1 ? "" : "s"} reporting
          </div>
        )}
        <p className="report-description">{report.description}</p>
        <ReportPhoto photoUrl={report.photoUrl} token={token} />
        <div className="report-meta">
          <span>{categoryName(report.category)}</span><i />
          <span>{dateName(report.createdAt)}</span><i />
          <span>{Number(report.latitude).toFixed(4)}, {Number(report.longitude).toFixed(4)}</span>
        </div>
        {admin && (
          <div className="admin-update">
            <label className="sr-only" htmlFor={"status-" + report.id}>Update status for {report.title}</label>
            <select id={"status-" + report.id} onChange={(event) => setNextStatus(event.target.value)} value={nextStatus}>
              {STATUSES.filter((status) => status !== "RESOLVED" || status === report.status)
                .map((status) => <option key={status} value={status}>{statusName(status)}</option>)}
            </select>
            <button className="button button-small" disabled={saving || nextStatus === report.status} onClick={saveStatus} type="button">
              {saving ? "Saving…" : "Save update"}
            </button>
            {error && <span className="inline-error">{error}</span>}
            {report.status !== "RESOLVED" && <small>After completing the work, choose Awaiting Citizen Confirmation. The citizen confirms it as resolved.</small>}
          </div>
        )}
        {admin && linkedReports.length > 0 && (
          <div className="linked-submissions linked-submissions-highlight">
            <button className="linked-toggle" onClick={() => setShowLinked((value) => !value)} type="button">
              {showLinked ? "Community reports linked to this issue" : "View " + linkedReports.length + " linked submissions"}
              <span>{showLinked ? "−" : "+"}</span>
            </button>
            {showLinked && (
              <div className="linked-submission-list">
                {linkedReports.map((item) => (
                  <article className="linked-submission" key={item.id}>
                    <div className="linked-submission-heading"><span className="linked-report-label">LINKED REPORT</span><time>{dateName(item.createdAt)}</time></div>
                    <strong>{item.title}</strong>
                    <p>{item.description}</p>
                    <ReportPhoto className="linked-report-photo" photoUrl={item.photoUrl} token={token} />
                    <small>{Number(item.latitude).toFixed(5)}, {Number(item.longitude).toFixed(5)}</small>
                  </article>
                ))}
              </div>
            )}
          </div>
        )}
        {!admin && report.status === "AWAITING_CITIZEN_CONFIRMATION" && (
          <div className="citizen-resolution">
            <div><strong>Was this issue fixed?</strong><span>The city has marked it as ready for your confirmation.</span></div>
            <button className="button button-confirm" disabled={resolutionSaving} onClick={() => sendCitizenResolution("CONFIRM_FIXED")} type="button">
              {resolutionSaving ? "Saving…" : "Yes, confirm fixed"}
            </button>
            <button className="button button-reopen" disabled={resolutionSaving} onClick={() => sendCitizenResolution("REOPEN")} type="button">
              It still needs attention
            </button>
          </div>
        )}
        {!admin && report.status === "RESOLVED" && (
          <div className="citizen-resolution citizen-resolution-resolved">
            <div><strong>Still seeing this problem?</strong><span>You can reopen the issue for the city to review.</span></div>
            <button className="button button-reopen" disabled={resolutionSaving} onClick={() => sendCitizenResolution("REOPEN")} type="button">
              {resolutionSaving ? "Reopening…" : "Reopen this issue"}
            </button>
          </div>
        )}
        {error && <span className="inline-error report-card-error">{error}</span>}
      </div>
    </article>
  );
}

function categorySymbol(category) {
  const item = CATEGORIES.find((entry) => entry.value === category);
  return item ? item.icon : "＋";
}

function ReportForm({ user, token, onCancel, onCreated }) {
  const [title, setTitle] = useState("");
  const [category, setCategory] = useState("");
  const [description, setDescription] = useState("");
  const [photo, setPhoto] = useState(null);
  const [photoPreview, setPhotoPreview] = useState("");
  const [latitude, setLatitude] = useState("");
  const [longitude, setLongitude] = useState("");
  const [locating, setLocating] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const suggestion = categorySuggestion(description);

  useEffect(() => {
    if (!photo) {
      setPhotoPreview("");
      return undefined;
    }
    const previewUrl = URL.createObjectURL(photo);
    setPhotoPreview(previewUrl);
    return () => URL.revokeObjectURL(previewUrl);
  }, [photo]);

  function useLocation() {
    if (!navigator.geolocation) {
      setError("Location is not available in this browser. Enter the coordinates manually.");
      return;
    }
    setLocating(true);
    setError("");
    navigator.geolocation.getCurrentPosition(
      (position) => {
        setLatitude(position.coords.latitude.toFixed(6));
        setLongitude(position.coords.longitude.toFixed(6));
        setLocating(false);
      },
      () => {
        setError("Location permission was not granted. You can enter the coordinates manually.");
        setLocating(false);
      },
      { enableHighAccuracy: true, timeout: 12000 }
    );
  }

  function addDetail(detail) {
    const current = description.trim();
    setDescription(current ? current + (/[.!?]$/.test(current) ? " " : ", ") + detail : detail);
  }

  function selectPhoto(file, input) {
    if (!file) {
      setPhoto(null);
      return;
    }
    if (!file.type.startsWith("image/") || !["image/jpeg", "image/png", "image/webp"].includes(file.type)) {
      setError("Choose a JPG, PNG, or WebP image.");
      input.value = "";
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      setError("Choose an image that is 5 MB or smaller.");
      input.value = "";
      return;
    }
    setError("");
    setPhoto(file);
  }

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      const payload = {
        reporterId: user.id,
        title: title.trim(),
        category,
        description: description.trim(),
        latitude: Number(latitude),
        longitude: Number(longitude),
        photoUrl: null,
      };
      if (photo) {
        const imageBody = new FormData();
        imageBody.append("file", photo);
        const uploaded = await api("/api/reports/images", { method: "POST", token, body: imageBody });
        payload.photoUrl = uploaded.photoUrl;
      }
      const created = await api("/api/reports", { method: "POST", token, body: JSON.stringify(payload) });
      onCreated(created);
    } catch (issue) {
      setError(issue.message || "The report could not be submitted.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="form-panel">
      <div className="section-intro">
        <div>
          <div className="eyebrow"><span className="eyebrow-line" /> NEW CIVIC REPORT</div>
          <h2>Tell us what needs attention.</h2>
          <p>Share a clear description and the exact location so the responsible team can act.</p>
        </div>
        <button className="text-button" onClick={onCancel} type="button">← Back to dashboard</button>
      </div>
      <form className="report-form" onSubmit={submit}>
        <div className="field-row">
          <label className="field">
            <span>Report title</span>
            <input maxLength="120" onChange={(event) => setTitle(event.target.value)} placeholder="e.g. Deep pothole near the bus stop" required value={title} />
          </label>
          <label className="field">
            <span>Issue category</span>
            <select onChange={(event) => setCategory(event.target.value)} required value={category}>
              <option value="">Choose a category</option>
              {CATEGORIES.map((item) => <option key={item.value} value={item.value}>{item.label}</option>)}
            </select>
          </label>
        </div>

        {suggestion && suggestion !== category && (
          <div className="assist-banner">
            <span className="assist-star">✦</span>
            <span>Quick category suggestion: <strong>{categoryName(suggestion)}</strong></span>
            <button onClick={() => setCategory(suggestion)} type="button">Use suggestion</button>
          </div>
        )}

        <label className="field">
          <span>Description</span>
          <textarea maxLength="2000" onChange={(event) => setDescription(event.target.value)} placeholder="Describe the issue, when you noticed it, and how it affects the area." required rows="5" value={description} />
          <small>{description.length}/2000 characters</small>
        </label>
        <div className="detail-prompts">
          <span>Helpful details</span>
          {DETAIL_SUGGESTIONS.map((detail) => (
            <button key={detail} onClick={() => addDetail(detail)} type="button">+ {detail}</button>
          ))}
        </div>

        <div className="photo-upload-panel">
          <label className="field photo-upload-field">
            <span>Attach a photo <small>Optional · JPG, PNG, or WebP · up to 5 MB</small></span>
            <input accept="image/jpeg,image/png,image/webp" onChange={(event) => selectPhoto(event.target.files?.[0], event.target)} type="file" />
          </label>
          {photoPreview && (
            <div className="photo-preview-row">
              <img className="photo-preview" src={photoPreview} alt="Selected issue preview" />
              <div><strong>{photo.name}</strong><span>{(photo.size / 1024 / 1024).toFixed(2)} MB · ready to attach</span></div>
              <button className="text-button" onClick={() => setPhoto(null)} type="button">Remove</button>
            </div>
          )}
          <p className="photo-upload-note">A clear photo helps city teams understand the issue before visiting the location.</p>
        </div>

        <div className="location-block">
          <div className="location-heading">
            <div><span className="location-icon">⌖</span><strong>Issue location</strong><p>Coordinates help the city find the exact spot.</p></div>
            <button className="button button-outline" disabled={locating} onClick={useLocation} type="button">{locating ? "Finding location…" : "Use my current location"}</button>
          </div>
          <div className="field-row">
            <label className="field"><span>Latitude</span><input max="90" min="-90" onChange={(event) => setLatitude(event.target.value)} placeholder="e.g. 17.3850" required step="any" type="number" value={latitude} /></label>
            <label className="field"><span>Longitude</span><input max="180" min="-180" onChange={(event) => setLongitude(event.target.value)} placeholder="e.g. 78.4867" required step="any" type="number" value={longitude} /></label>
          </div>
          <div className="location-note"><span>✓</span> Your browser will ask permission before sharing your location.</div>
        </div>

        {error && <div className="form-alert" role="alert">{error}</div>}
        <div className="form-actions">
          <button className="button button-quiet" onClick={onCancel} type="button">Cancel</button>
          <button className="button button-primary" disabled={busy} type="submit">{busy ? "Submitting report…" : "Submit report"} <span>↗</span></button>
        </div>
      </form>
    </section>
  );
}

function Portal({ session, reports, notifications, busy, page, setPage, onLogout, onRefresh, onStatusUpdate, onCitizenResolution, onMarkRead, onCreateReport, notice, dismissNotice }) {
  const admin = String(session.user?.role || "").toUpperCase().includes("ADMIN");
  const userName = session.user?.fullName || session.user?.name || "Citizen";
  const primaryReports = admin ? reports.filter((report) => !report.primaryReportId) : reports;
  const orderedReports = admin
    ? [...primaryReports].sort((left, right) => (right.supportCount || 1) - (left.supportCount || 1))
    : primaryReports;
  const openReports = primaryReports.filter((report) => !["RESOLVED", "REJECTED"].includes(report.status));
  const resolvedReports = primaryReports.filter((report) => report.status === "RESOLVED");
  const reviewReports = primaryReports.filter((report) => ["SUBMITTED", "UNDER_REVIEW"].includes(report.status));
  const unread = notifications.filter((item) => !item.read).length;
  const title = page === "new-report" ? "Submit an issue" : page === "notifications" ? "Your notifications" : page === "all-reports" ? "All reports" : page === "map" ? "Civic issue map" : admin ? "Administration" : "Citizen dashboard";

  return (
    <div className={`portal-shell ${admin ? "admin-portal" : "citizen-portal"}`}>
      <aside className="sidebar">
        <div className="sidebar-brand"><Brand /></div>
        <div className="portal-label">{admin ? "CITY ADMINISTRATION" : "CITIZEN PORTAL"}</div>
        <nav className="side-nav" aria-label="Main navigation">
          <button className={page === "overview" ? "selected" : ""} onClick={() => setPage("overview")}><span className="nav-symbol">⌂</span> Overview</button>
          {admin ? (
            <button className={page === "all-reports" ? "selected" : ""} onClick={() => setPage("all-reports")}><span className="nav-symbol">▤</span> Report queue</button>
          ) : (
            <button className={page === "new-report" ? "selected" : ""} onClick={() => setPage("new-report")}><span className="nav-symbol">＋</span> Submit an issue</button>
          )}
          <button className={page === "map" ? "selected" : ""} onClick={() => setPage("map")}><span className="nav-symbol">⌖</span> Issue map</button>
          <button className={page === "notifications" ? "selected" : ""} onClick={() => setPage("notifications")}><span className="nav-symbol">♧</span> Notifications{unread > 0 && <span className="nav-count">{unread}</span>}</button>
        </nav>
        <div className="sidebar-bottom">
          <div className="help-card"><span className="help-spark">✦</span><strong>Every report matters.</strong><p>Clear details help city teams respond faster.</p></div>
          <div className="sidebar-user">
            <div className="avatar">{userName.slice(0, 1).toUpperCase()}</div>
            <div className="sidebar-user-text"><strong>{userName}</strong><span>{admin ? "Administrator" : "Citizen account"}</span></div>

          </div>
        </div>
      </aside>

      <main className="portal-main">
        <header className="portal-header">
          <div>
            <div className="eyebrow"><span className="eyebrow-line" /> {admin ? "CIVICRISE ADMINISTRATION" : "YOUR CIVICRISE ACCOUNT"}</div>
            <h1>{title}</h1>
          </div>
          <div className="header-actions">
            <button className="icon-button notification-trigger" onClick={() => setPage("notifications")} title="Notifications" aria-label="Open notifications">
              ♧{unread > 0 && <span className="notification-dot" />}
            </button>
            <div className="header-user"><div className="avatar">{userName.slice(0, 1).toUpperCase()}</div><span>{userName}</span></div>
            <button className="header-logout" onClick={onLogout} type="button"><span aria-hidden="true">↪</span><span>Log out</span></button>
          </div>
        </header>

        {notice && <div className="notice-banner"><span>{notice}</span><button onClick={dismissNotice} aria-label="Dismiss message">×</button></div>}

        {page === "new-report" && !admin && (
          <ReportForm user={session.user} token={session.accessToken} onCancel={() => setPage("overview")} onCreated={onCreateReport} />
        )}

        {page === "notifications" && (
          <section className="content-section">
            <div className="section-heading">
              <div><h2>Updates on your reports</h2><p>Important activity from your CivicRise account.</p></div>
              <button className="button button-outline" onClick={onRefresh} type="button">Refresh</button>
            </div>
            {busy ? <div className="empty-state">Loading notifications…</div> : notifications.length === 0 ? (
              <div className="empty-state"><span className="empty-icon">♧</span><h3>You’re all caught up.</h3><p>Updates about your reports will appear here.</p></div>
            ) : (
              <div className="notification-list">
                {notifications.map((item) => (
                  <article className={"notification-card " + (item.read ? "" : "unread")} key={item.id}>
                    <div className="notification-mark">{item.read ? "○" : "●"}</div>
                    <div className="notification-copy"><div className="notification-title-row"><h3>{item.title}</h3><time>{dateName(item.createdAt)}</time></div><p>{item.message}</p>{item.reportId && <span className="notification-ref">Report {item.reportId.slice(-7)}</span>}</div>
                    {!item.read && <button className="text-button" onClick={() => onMarkRead(item.id)} type="button">Mark read</button>}
                  </article>
                ))}
              </div>
            )}
          </section>
        )}

        {page === "map" && (
          <section className="content-section map-page-section">
            <div className="section-heading map-page-heading">
              <div>
                <div className="eyebrow"><span className="eyebrow-line" /> {admin ? "CITYWIDE ISSUE LANDSCAPE" : "YOUR NEIGHBOURHOOD"}</div>
                <h2>{admin ? "Every concern, clearly located." : "Your reports, on the map."}</h2>
                <p>{admin ? "Amber rings mark the 75 m zones where citizens have reported the same type of issue." : "Explore your reported issues and see when residents have joined a nearby concern."}</p>
              </div>
              <button className="button button-outline" onClick={onRefresh} type="button">Refresh map</button>
            </div>
            <MapView admin={admin} large reports={reports} />
          </section>
        )}

        {(page === "overview" || page === "all-reports") && (
          <>
            <section className="dashboard-hero">
              <div className="dashboard-hero-copy">
                <div className="hero-kicker">{admin ? "SERVICE OVERVIEW" : "YOUR VOICE, YOUR NEIGHBOURHOOD"}</div>
                <h2>{admin ? "A clearer view of local needs." : "Small actions. Stronger neighbourhoods."}</h2>
                <p>{admin ? "Review incoming concerns and keep residents informed at every step." : "Report an issue, follow its progress, and help keep your community moving."}</p>
                {!admin && <button className="button button-light" onClick={() => setPage("new-report")} type="button">Create a civic report <span>↗</span></button>}
                {admin && <button className="button button-light" onClick={() => setPage("all-reports")} type="button">Open report queue <span>→</span></button>}
              </div>
              <div className="dashboard-hero-seal" aria-hidden="true"><span>नागरिक</span><b>✦</b><small>CITIZEN FIRST</small></div>
            </section>

            <section className="stats-grid" aria-label="Report summary">
              <div className="stat-card"><div className="stat-label">{admin ? "PRIMARY ISSUES" : "TOTAL REPORTS"} <span>▤</span></div><strong>{admin ? primaryReports.length : reports.length}</strong><small>{admin ? "Nearby reports are grouped" : "Submitted by you"}</small></div>
              <div className="stat-card"><div className="stat-label">{admin ? "NEEDS REVIEW" : "IN PROGRESS"} <span>◷</span></div><strong>{admin ? reviewReports.length : openReports.length}</strong><small>{admin ? "Awaiting department action" : "Being handled by the city"}</small></div>
              <div className="stat-card"><div className="stat-label">RESOLVED <span>✓</span></div><strong>{resolvedReports.length}</strong><small>Marked as completed</small></div>
              <div className="stat-card stat-accent"><div className="stat-label">{admin ? "LINKED REPORTS" : "UNREAD UPDATES"} <span>♧</span></div><strong>{admin ? reports.length - primaryReports.length : unread}</strong><small>{admin ? "Included under primary issues" : "Notifications in your inbox"}</small></div>
            </section>

            {page === "overview" && (
              <section className="content-section overview-map-section">
                <div className="section-heading">
                  <div><div className="eyebrow"><span className="eyebrow-line" /> LOCATION INTELLIGENCE</div><h2>Issues across your city</h2><p>Nearby reports are highlighted together so urgent areas are easy to spot.</p></div>
                  <button className="text-button" onClick={() => setPage("map")} type="button">Open full map →</button>
                </div>
                <MapView admin={admin} reports={reports} />
              </section>
            )}

            <section className="content-section">
              <div className="section-heading">
                <div><div className="eyebrow"><span className="eyebrow-line" /> {admin ? "CITYWIDE ACTIVITY" : "RECENT ACTIVITY"}</div><h2>{admin ? "Primary issues" : "Your recent reports"}</h2><p>{admin ? "Queue order follows the number of distinct residents reporting each nearby issue." : "Nearby reports are linked to one primary issue."}</p></div>
                <div className="section-tools">
                  <button className="button button-outline" onClick={onRefresh} type="button">Refresh</button>
                  {admin ? <button className="text-button" onClick={() => setPage("all-reports")} type="button">Open queue →</button> : <button className="text-button" onClick={() => setPage("new-report")} type="button">+ New report</button>}
                </div>
              </div>
              {busy ? <div className="empty-state">Loading reports…</div> : orderedReports.length === 0 ? (
                <div className="empty-state"><span className="empty-icon">⌖</span><h3>{admin ? "No reports have arrived yet." : "Your first report starts here."}</h3><p>{admin ? "New citizen submissions will appear in this queue." : "Share an infrastructure issue and make it visible to your city."}</p>{!admin && <button className="button button-primary" onClick={() => setPage("new-report")} type="button">Submit an issue</button>}</div>
              ) : (
                <div className="report-list">
                  {orderedReports.slice(0, page === "all-reports" ? orderedReports.length : 5).map((report) => <ReportCard admin={admin} allReports={reports} key={report.id} onUpdate={onStatusUpdate} onCitizenResolution={onCitizenResolution} report={report} token={session.accessToken} />)}
                </div>
              )}
            </section>
          </>
        )}

        <footer className="portal-footer"><span>CIVICRISE · CITIZEN-DRIVEN ACCOUNTABILITY</span><span>Public service starts with listening.</span></footer>
      </main>
    </div>
  );
}

export default function App() {
  const [session, setSession] = useState(readSavedSession);
  const [reports, setReports] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [busy, setBusy] = useState(false);
  const [page, setPage] = useState("overview");
  const [notice, setNotice] = useState("");
  const [refreshKey, setRefreshKey] = useState(0);

  useEffect(() => {
    if (!session?.accessToken) return undefined;
    let cancelled = false;

    async function loadDashboard() {
      setBusy(true);
      try {
        const profile = await api("/api/auth/me", { token: session.accessToken });
        if (cancelled) return;
        const refreshedSession = { ...session, user: profile };
        sessionStorage.setItem("civicrise-session", JSON.stringify(refreshedSession));
        setSession(refreshedSession);

        const results = await Promise.allSettled([
          api("/api/reports", { token: session.accessToken }),
          api("/api/notifications", { token: session.accessToken }),
        ]);
        if (cancelled) return;
        if (results[0].status === "fulfilled") setReports(Array.isArray(results[0].value) ? results[0].value : []);
        else throw results[0].reason;
        if (results[1].status === "fulfilled") setNotifications(Array.isArray(results[1].value) ? results[1].value : []);
        else setNotifications([]);
      } catch (issue) {
        if (cancelled) return;
        if (issue.status === 401) {
          sessionStorage.removeItem("civicrise-session");
          setSession(null);
        } else {
          setNotice(issue.message || "Unable to load your latest information.");
        }
      } finally {
        if (!cancelled) setBusy(false);
      }
    }

    loadDashboard();
    return () => { cancelled = true; };
  }, [session?.accessToken, refreshKey]);

  function authenticated(result) {
    const next = { accessToken: result.accessToken, user: result.user };
    sessionStorage.setItem("civicrise-session", JSON.stringify(next));
    setSession(next);
    setPage("overview");
  }

  function logout() {
    sessionStorage.removeItem("civicrise-session");
    setSession(null);
    setReports([]);
    setNotifications([]);
    setPage("overview");
  }

  function refresh() {
    setRefreshKey((value) => value + 1);
  }

  async function updateStatus(id, status) {
    await api("/api/reports/" + id + "/status", {
      method: "PATCH",
      token: session.accessToken,
      body: JSON.stringify({ status }),
    });
    setNotice("Report status updated.");
    refresh();
  }

  async function updateCitizenResolution(id, action) {
    await api("/api/reports/" + id + "/citizen-resolution", {
      method: "PATCH",
      token: session.accessToken,
      body: JSON.stringify({ action }),
    });
    setNotice(action === "CONFIRM_FIXED" ? "Thank you for confirming the issue is fixed." : "The issue has been reopened for city review.");
    refresh();
  }

  async function markRead(id) {
    try {
      await api("/api/notifications/" + id + "/read", { method: "PATCH", token: session.accessToken });
      setNotifications((items) => items.map((item) => item.id === id ? { ...item, read: true } : item));
    } catch (issue) {
      setNotice(issue.message || "Could not update the notification.");
    }
  }

  function reportCreated(report) {
    setNotice(report?.primaryReportId
      ? "Your report was linked to a nearby primary issue with " + (report.supportCount || 1) + " distinct resident supporters."
      : "Your report is now the primary issue record for this area.");
    setPage("overview");
    refresh();
  }

  if (!session?.accessToken) return <AuthScreen onAuthenticated={authenticated} />;

  return (
    <Portal
      busy={busy}
      dismissNotice={() => setNotice("")}
      onCreateReport={reportCreated}
      onLogout={logout}
      onMarkRead={markRead}
      onRefresh={refresh}
      onStatusUpdate={updateStatus}
      onCitizenResolution={updateCitizenResolution}
      page={page}
      reports={reports}
      notifications={notifications}
      session={session}
      setPage={setPage}
      notice={notice}
    />
  );
}
