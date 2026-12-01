function App() {
  return (
    <main className="sc-container">
      <section className="sc-card">
        <span className="sc-badge">Phase 2B Initialized</span>
        <h1>SkillConnect</h1>
        <p className="sc-subtitle">
          Online Training and Course Enrollment Platform
        </p>
        <div className="sc-status-box">
          <h2>Service Readiness</h2>
          <ul>
            <li><strong>Frontend (React + Vite):</strong> Port 5173 — Scaffolded</li>
            <li><strong>Auth Service:</strong> Port 8081 — Scaffolded</li>
            <li><strong>Course Service:</strong> Port 8082 — Scaffolded</li>
            <li><strong>Enrollment Service:</strong> Port 8083 — Scaffolded</li>
          </ul>
          <p className="sc-note">
            Database schemas, authentication, and feature views will be wired in upcoming phases.
          </p>
        </div>
      </section>
    </main>
  );
}

export default App;
