import {
  Activity, Bot, Boxes, BrainCircuit, ChartNoAxesCombined, CircleHelp,
  Cpu, Database, FolderKanban, Gauge, HardDrive, LayoutDashboard,
  Network, Plus, Rocket, Settings2, ShieldCheck, Sparkles, Workflow,
} from "lucide-react";

const navigation = [
  { label: "Overview", icon: LayoutDashboard, active: true },
  { label: "Projects", icon: FolderKanban },
  { label: "Models", icon: BrainCircuit },
  { label: "Datasets", icon: Database },
  { label: "Knowledge (RAG)", icon: Network },
  { label: "Training studio", icon: Workflow },
  { label: "AI agents", icon: Bot },
  { label: "Evaluation", icon: ChartNoAxesCombined },
  { label: "Deployments", icon: Rocket },
];

const metrics = [
  { label: "Active projects", value: "04", detail: "Across your workspace", icon: FolderKanban, tone: "blue" },
  { label: "Connected models", value: "02", detail: "Local runtimes", icon: BrainCircuit, tone: "violet" },
  { label: "Datasets", value: "08", detail: "Ready to use", icon: Database, tone: "teal" },
  { label: "GPU utilization", value: "—", detail: "Connect a node to monitor", icon: Cpu, tone: "amber" },
];

function App() {
  return (
    <div className="app-shell">
      <aside className="sidebar">
        <a className="brand" href="/" aria-label="AI Factory Local home">
          <span className="brand-mark"><BrainCircuit size={25} /></span>
          <span>AI_FACTORY <b>LOCAL</b></span>
        </a>
        <div className="workspace-label">WORKSPACE</div>
        <button className="workspace-switch"><span className="workspace-dot" /> Personal workspace <span>⌄</span></button>
        <nav className="navigation" aria-label="Main navigation">
          {navigation.map(({ label, icon: Icon, active }) => (
            <a className={active ? "nav-link active" : "nav-link"} href="#" key={label}>
              <Icon size={18} /><span>{label}</span>
            </a>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <a className="nav-link" href="#"><Settings2 size={18} /><span>Settings</span></a>
          <div className="privacy-card">
            <ShieldCheck size={21} />
            <div><strong>Your data stays yours.</strong><span>Local-first by design.</span></div>
          </div>
          <div className="profile"><div className="avatar">U</div><div><strong>Workspace owner</strong><span>Local administrator</span></div></div>
        </div>
      </aside>

      <main className="main-content">
        <header className="topbar">
          <div><span className="eyebrow">YOUR AI WORKSPACE</span><h1>Model factory overview</h1></div>
          <div className="topbar-actions"><span className="environment"><span /> LOCAL ENVIRONMENT</span><button className="icon-button" aria-label="Help"><CircleHelp size={19} /></button><div className="avatar">U</div></div>
        </header>

        <section className="welcome-row">
          <div><h2>Build your own AI.</h2><p>Connect models, prepare knowledge and create specialized AI solutions.</p></div>
          <button className="primary-button"><Plus size={17} /> New project</button>
        </section>

        <section className="metrics-grid" aria-label="Workspace metrics">
          {metrics.map(({ label, value, detail, icon: Icon, tone }) => (
            <article className="metric-card" key={label}>
              <div className={`metric-icon ${tone}`}><Icon size={20} /></div>
              <div className="metric-copy"><span>{label}</span><strong>{value}</strong><small>{detail}</small></div>
            </article>
          ))}
        </section>

        <div className="content-grid">
          <section className="panel getting-started">
            <div className="panel-heading"><div><span className="eyebrow">GET STARTED</span><h3>Your AI production workflow</h3></div><span className="soft-badge">4 stages</span></div>
            <div className="workflow">
              <div className="workflow-step done"><span><Database size={20} /></span><strong>Connect data</strong><small>Import files or sources</small><em>Ready to configure</em></div>
              <div className="workflow-line" />
              <div className="workflow-step"><span><BrainCircuit size={20} /></span><strong>Choose a model</strong><small>Use a local model</small><em>Next step</em></div>
              <div className="workflow-line" />
              <div className="workflow-step"><span><Sparkles size={20} /></span><strong>Build knowledge</strong><small>RAG or fine-tuning</small><em>Coming next</em></div>
              <div className="workflow-line" />
              <div className="workflow-step"><span><Rocket size={20} /></span><strong>Evaluate & deploy</strong><small>Validate your AI</small><em>Coming next</em></div>
            </div>
          </section>

          <section className="panel assistant-panel">
            <div className="panel-heading"><div className="assistant-title"><span className="assistant-icon"><Bot size={19} /></span><div><h3>AI Factory Copilot</h3><small>Your project assistant</small></div></div><span className="online-dot">● Local UI</span></div>
            <div className="assistant-message">Welcome! I can help you plan a local AI project, select an approach and understand the next steps.</div>
            <div className="suggestions"><button>Prepare my dataset</button><button>Connect a local model</button><button>Explain RAG vs fine-tuning</button></div>
            <div className="chat-input"><span>Describe what you want to build…</span><button aria-label="Send prompt"><Activity size={17} /></button></div>
            <small className="disclaimer">Assistant interface preview — AI orchestration will be connected in a later milestone.</small>
          </section>

          <section className="panel projects-panel">
            <div className="panel-heading"><div><span className="eyebrow">WORKSPACE</span><h3>Recent projects</h3></div><button className="text-button">View all <span>→</span></button></div>
            <div className="empty-state"><div className="empty-icon"><Boxes size={25} /></div><strong>Your projects will appear here</strong><p>Create a workspace project to organize its models, datasets, knowledge and experiments.</p><button className="secondary-button"><Plus size={16} /> Create first project</button></div>
          </section>

          <section className="panel resources-panel">
            <div className="panel-heading"><div><span className="eyebrow">SYSTEM</span><h3>Local resources</h3></div><Gauge size={19} className="muted-icon" /></div>
            <div className="resource-empty"><HardDrive size={23} /><div><strong>No compute node connected</strong><span>Connect a local runtime to monitor CPU, RAM and GPU resources.</span></div></div>
            <button className="secondary-button full-width">Configure local connection</button>
          </section>
        </div>
        <footer className="footer"><span><ShieldCheck size={15} /> Local-first · Your data stays under your control</span><span>AI_FACTORY_LOCAL <i>•</i> Early development</span></footer>
      </main>
    </div>
  );
}

export default App;
