import { useEffect, useState, type FormEvent } from "react";
import {
  Bot, Boxes, BrainCircuit, ChartLine, CircleHelp,
  Cpu, Database, FolderKanban, Gauge, HardDrive, LayoutDashboard,
  Network, Plus, Rocket, Send, Settings2, ShieldCheck, Sparkles, Workflow, X,
} from "lucide-react";
import { createProject, listProjects, type Project } from "./api/projects";
import { chatWithOllama, getOllamaStatus, listOllamaModels, type OllamaChatMessage, type OllamaModel, type OllamaRuntimeStatus } from "./api/runtime";
import { prepareCsv, type DataPreparationResult } from "./api/dataPreparation";
import { chatWithKnowledgeBase, uploadKnowledgeDocument, type KnowledgeChatResponse, type KnowledgeDocumentResult } from "./api/knowledge";
import { runModelEvaluation, type EvaluationCaseInput, type ModelEvaluationResult } from "./api/evaluations";

const navigation = [
  { label: "Overview", icon: LayoutDashboard, active: true },
  { label: "Projects", icon: FolderKanban },
  { label: "Models", icon: BrainCircuit },
  { label: "Datasets", icon: Database },
  { label: "Knowledge (RAG)", icon: Network },
  { label: "Training studio", icon: Workflow },
  { label: "AI agents", icon: Bot },
  { label: "Evaluation", icon: ChartLine },
  { label: "Deployments", icon: Rocket },
];

const metrics = [
  { label: "Active projects", detail: "Across your workspace", icon: FolderKanban, tone: "blue" },
  { label: "Connected models", detail: "Local runtimes", icon: BrainCircuit, tone: "violet" },
  { label: "Datasets", detail: "Ready to use", icon: Database, tone: "teal" },
  { label: "GPU utilization", detail: "Connect a node to monitor", icon: Cpu, tone: "amber" },
];

function App() {
  const [projects, setProjects] = useState<Project[]>([]);
  const [isLoadingProjects, setIsLoadingProjects] = useState(true);
  const [projectsError, setProjectsError] = useState("");
  const [isCreateDialogOpen, setIsCreateDialogOpen] = useState(false);
  const [projectName, setProjectName] = useState("");
  const [projectDescription, setProjectDescription] = useState("");
  const [formError, setFormError] = useState("");
  const [isSaving, setIsSaving] = useState(false);
  const [runtimeStatus, setRuntimeStatus] = useState<OllamaRuntimeStatus | null>(null);
  const [runtimeModels, setRuntimeModels] = useState<OllamaModel[]>([]);
  const [runtimeError, setRuntimeError] = useState("");
  const [isCheckingRuntime, setIsCheckingRuntime] = useState(false);
  const [selectedChatModel, setSelectedChatModel] = useState("");
  const [chatPrompt, setChatPrompt] = useState("");
  const [chatMessages, setChatMessages] = useState<OllamaChatMessage[]>([
    { role: "assistant", content: "Welcome. Select a local model and send a prompt to start a private conversation through your Ollama runtime." },
  ]);
  const [chatError, setChatError] = useState("");
  const [isSendingPrompt, setIsSendingPrompt] = useState(false);
  const [datasetFile, setDatasetFile] = useState<File | null>(null);
  const [isPreparingDataset, setIsPreparingDataset] = useState(false);
  const [dataPreparationResult, setDataPreparationResult] = useState<DataPreparationResult | null>(null);
  const [dataPreparationError, setDataPreparationError] = useState("");
  const [knowledgeProjectId, setKnowledgeProjectId] = useState("");
  const [knowledgeEmbeddingModel, setKnowledgeEmbeddingModel] = useState("nomic-embed-text");
  const [knowledgeDocument, setKnowledgeDocument] = useState<File | null>(null);
  const [knowledgeDocumentResult, setKnowledgeDocumentResult] = useState<KnowledgeDocumentResult | null>(null);
  const [knowledgeQuestion, setKnowledgeQuestion] = useState("");
  const [knowledgeChatResult, setKnowledgeChatResult] = useState<KnowledgeChatResponse | null>(null);
  const [knowledgeError, setKnowledgeError] = useState("");
  const [isKnowledgeBusy, setIsKnowledgeBusy] = useState(false);
  const [evaluationModel, setEvaluationModel] = useState("");
  const [evaluationCases, setEvaluationCases] = useState<EvaluationCaseInput[]>([
    { prompt: "What is 2 + 2? Reply with only the number.", referenceAnswer: "4" },
    { prompt: "What is the capital of France? Reply with the city name only.", referenceAnswer: "Paris" },
  ]);
  const [evaluationResult, setEvaluationResult] = useState<ModelEvaluationResult | null>(null);
  const [evaluationError, setEvaluationError] = useState("");
  const [isRunningEvaluation, setIsRunningEvaluation] = useState(false);
  const activeKnowledgeBaseId = knowledgeProjectId || projects[0]?.id || "";
  const activeEvaluationModel = evaluationModel || selectedChatModel || runtimeModels[0]?.name || "";

  useEffect(() => {
    listProjects()
      .then(setProjects)
      .catch((error: unknown) => setProjectsError(
        error instanceof Error ? error.message : "Unable to load projects.",
      ))
      .finally(() => setIsLoadingProjects(false));
  }, []);

  const refreshRuntime = async () => {
    setIsCheckingRuntime(true);
    setRuntimeError("");
    try {
      const status = await getOllamaStatus();
      setRuntimeStatus(status);
      const models = await listOllamaModels();
      setRuntimeModels(models);
      setSelectedChatModel((current) => models.some((model) => model.name === current) ? current : (models[0]?.name ?? ""));
    } catch (error) {
      setRuntimeStatus(null);
      setRuntimeModels([]);
      setSelectedChatModel("");
      setRuntimeError(error instanceof Error ? error.message : "Unable to reach Ollama.");
    } finally {
      setIsCheckingRuntime(false);
    }
  };

  useEffect(() => {
    void refreshRuntime();
  }, []);

  const handleSendPrompt = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const prompt = chatPrompt.trim();
    if (!prompt || !selectedChatModel || isSendingPrompt) return;

    const userMessage: OllamaChatMessage = { role: "user", content: prompt };
    const nextMessages = [...chatMessages, userMessage];
    setChatMessages(nextMessages);
    setChatPrompt("");
    setChatError("");
    setIsSendingPrompt(true);

    try {
      const result = await chatWithOllama({
        model: selectedChatModel,
        messages: nextMessages.slice(-40),
        temperature: 0.2,
      });
      setChatMessages([...nextMessages, { role: "assistant", content: result.content }]);
    } catch (error) {
      setChatError(error instanceof Error ? error.message : "The local model did not respond.");
    } finally {
      setIsSendingPrompt(false);
    }
  };

  const handlePrepareDataset = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!datasetFile || isPreparingDataset) return;

    setIsPreparingDataset(true);
    setDataPreparationError("");
    setDataPreparationResult(null);
    try {
      const result = await prepareCsv(datasetFile);
      setDataPreparationResult(result);
    } catch (error) {
      setDataPreparationError(error instanceof Error ? error.message : "Dataset preparation failed.");
    } finally {
      setIsPreparingDataset(false);
    }
  };

  const downloadAnonymizedCsv = () => {
    if (!dataPreparationResult) return;
    const blob = new Blob([dataPreparationResult.anonymizedCsv], { type: "text/csv;charset=utf-8" });
    const objectUrl = URL.createObjectURL(blob);
    const anchor = document.createElement("a");
    const safeName = dataPreparationResult.fileName.replace(/[^a-zA-Z0-9._-]/g, "_");
    anchor.href = objectUrl;
    anchor.download = `anonymized-${safeName}`;
    document.body.appendChild(anchor);
    anchor.click();
    anchor.remove();
    URL.revokeObjectURL(objectUrl);
  };

  const handleIngestKnowledgeDocument = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!activeKnowledgeBaseId || !knowledgeDocument || isKnowledgeBusy) return;

    if (knowledgeDocument.size > 5 * 1024 * 1024) {
      setKnowledgeError("Documents are limited to 5 MB per upload.");
      return;
    }

    setIsKnowledgeBusy(true);
    setKnowledgeError("");
    setKnowledgeDocumentResult(null);
    setKnowledgeChatResult(null);
    try {
      const result = await uploadKnowledgeDocument(
        activeKnowledgeBaseId,
        knowledgeDocument,
        knowledgeEmbeddingModel.trim(),
      );
      setKnowledgeDocumentResult(result);
      setKnowledgeDocument(null);
    } catch (error) {
      setKnowledgeError(error instanceof Error ? error.message : "Document indexing failed.");
    } finally {
      setIsKnowledgeBusy(false);
    }
  };

  const handleKnowledgeQuestion = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const question = knowledgeQuestion.trim();
    if (!activeKnowledgeBaseId || !question || !selectedChatModel || isKnowledgeBusy) return;

    setIsKnowledgeBusy(true);
    setKnowledgeError("");
    setKnowledgeChatResult(null);
    try {
      const result = await chatWithKnowledgeBase({
        knowledgeBaseId: activeKnowledgeBaseId,
        query: question,
        embeddingModel: knowledgeEmbeddingModel.trim(),
        generationModel: selectedChatModel,
        topK: 5,
        temperature: 0.2,
      });
      setKnowledgeChatResult(result);
    } catch (error) {
      setKnowledgeError(error instanceof Error ? error.message : "Knowledge chat failed.");
    } finally {
      setIsKnowledgeBusy(false);
    }
  };

  const handleRunEvaluation = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!activeEvaluationModel || isRunningEvaluation) return;

    const cases = evaluationCases.map((item) => ({
      prompt: item.prompt.trim(),
      referenceAnswer: item.referenceAnswer.trim(),
    }));
    if (cases.some((item) => !item.prompt || !item.referenceAnswer)) {
      setEvaluationError("Every test case needs both a question and a reference answer.");
      return;
    }

    setIsRunningEvaluation(true);
    setEvaluationError("");
    setEvaluationResult(null);
    try {
      const result = await runModelEvaluation({
        model: activeEvaluationModel,
        cases,
        temperature: 0.2,
        numPredict: 256,
      });
      setEvaluationResult(result);
    } catch (error) {
      setEvaluationError(error instanceof Error ? error.message : "Model evaluation failed.");
    } finally {
      setIsRunningEvaluation(false);
    }
  };

  const updateEvaluationCase = (index: number, field: keyof EvaluationCaseInput, value: string) => {
    setEvaluationCases((current) => current.map((item, itemIndex) => {
      if (itemIndex !== index) return item;
      return field === "prompt"
        ? { ...item, prompt: value }
        : { ...item, referenceAnswer: value };
    }));
    setEvaluationResult(null);
    setEvaluationError("");
  };

  const addEvaluationCase = () => {
    setEvaluationCases((current) => current.length >= 5
      ? current
      : [...current, { prompt: "", referenceAnswer: "" }]);
    setEvaluationResult(null);
  };

  const removeEvaluationCase = (index: number) => {
    setEvaluationCases((current) => current.length <= 1
      ? current
      : current.filter((_, itemIndex) => itemIndex !== index));
    setEvaluationResult(null);
  };

  const downloadEvaluationReport = () => {
    if (!evaluationResult) return;
    const blob = new Blob([JSON.stringify(evaluationResult, null, 2)], { type: "application/json" });
    const objectUrl = URL.createObjectURL(blob);
    const anchor = document.createElement("a");
    anchor.href = objectUrl;
    anchor.download = `evaluation-${evaluationResult.model.replace(/[^a-zA-Z0-9._-]/g, "_")}.json`;
    document.body.appendChild(anchor);
    anchor.click();
    anchor.remove();
    URL.revokeObjectURL(objectUrl);
  };

  const useSuggestion = (prompt: string) => {
    setChatPrompt(prompt);
    setChatError("");
  };

  const openCreateDialog = () => {
    setProjectName("");
    setProjectDescription("");
    setFormError("");
    setIsCreateDialogOpen(true);
  };

  const handleCreateProject = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setFormError("");
    setIsSaving(true);
    try {
      const created = await createProject({
        name: projectName.trim(),
        description: projectDescription.trim() || undefined,
      });
      setProjects((current) => [created, ...current]);
      setProjectsError("");
      setIsCreateDialogOpen(false);
    } catch (error) {
      setFormError(error instanceof Error ? error.message : "Project creation failed.");
    } finally {
      setIsSaving(false);
    }
  };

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
          <button className="primary-button" onClick={openCreateDialog}><Plus size={17} /> New project</button>
        </section>

        <section className="metrics-grid" aria-label="Workspace metrics">
          {metrics.map(({ label, detail, icon: Icon, tone }, index) => (
            <article className="metric-card" key={label}>
              <div className={`metric-icon ${tone}`}><Icon size={20} /></div>
              <div className="metric-copy"><span>{label}</span><strong>{index === 0 ? String(projects.length).padStart(2, "0") : "—"}</strong><small>{index === 0 ? "Created in this workspace" : detail}</small></div>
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
            <div className="panel-heading"><div className="assistant-title"><span className="assistant-icon"><Bot size={19} /></span><div><h3>Local AI Chat</h3><small>Private inference via Ollama</small></div></div><span className={runtimeStatus?.connected ? "online-dot" : "offline-dot"}>{runtimeStatus?.connected ? "● LOCAL" : "● OFFLINE"}</span></div>
            <div className="chat-toolbar">
              <label htmlFor="chat-model">Model</label>
              <select id="chat-model" value={selectedChatModel} onChange={(event) => setSelectedChatModel(event.target.value)} disabled={runtimeModels.length === 0 || isSendingPrompt}>
                {runtimeModels.length === 0 ? <option value="">No local model available</option> : runtimeModels.map((model) => <option value={model.name} key={model.name}>{model.name}</option>)}
              </select>
            </div>
            <div className="chat-history" role="log" aria-live="polite" aria-label="Conversation">
              {chatMessages.map((message, index) => (
                <div className={message.role === "user" ? "chat-bubble user" : "chat-bubble assistant"} key={index}>
                  <span>{message.role === "user" ? "YOU" : "MODEL"}</span>
                  <p>{message.content}</p>
                </div>
              ))}
              {isSendingPrompt && <div className="chat-pending" role="status">Generating with {selectedChatModel}…</div>}
            </div>
            {chatError && <p className="inline-error" role="alert">{chatError}</p>}
            <form className="chat-input" onSubmit={handleSendPrompt}>
              <input aria-label="Message to local model" value={chatPrompt} onChange={(event) => setChatPrompt(event.target.value)} placeholder={selectedChatModel ? "Ask your local model…" : "Install a model and refresh the connection"} disabled={!selectedChatModel || isSendingPrompt} maxLength={12000} />
              <button type="submit" aria-label="Send prompt" disabled={!selectedChatModel || !chatPrompt.trim() || isSendingPrompt}><Send size={16} /></button>
            </form>
            <div className="suggestions">
              <button type="button" onClick={() => useSuggestion("Explain the architecture of a local AI factory.")}>Explain the architecture</button>
              <button type="button" onClick={() => useSuggestion("What is the difference between RAG and fine-tuning?")}>RAG vs fine-tuning</button>
            </div>
            <small className="disclaimer">Prompts are sent to the configured local Ollama runtime through the backend. No cloud model provider is used by this chat.</small>
          </section>

          <section className="panel projects-panel">
            <div className="panel-heading"><div><span className="eyebrow">WORKSPACE</span><h3>Recent projects</h3></div><span className="soft-badge">{projects.length} projects</span></div>
            {projectsError && <p className="inline-error" role="alert">{projectsError} Check that the backend API and PostgreSQL are running.</p>}
            {isLoadingProjects ? (
              <div className="empty-state"><strong>Loading projects…</strong></div>
            ) : projects.length > 0 ? (
              <div className="project-list">
                {projects.map((project) => (
                  <article className="project-item" key={project.id}>
                    <div className="project-symbol"><BrainCircuit size={19} /></div>
                    <div className="project-details"><strong>{project.name}</strong><span>{project.description || "No description provided"}</span><small>Created {new Date(project.createdAt).toLocaleDateString()}</small></div>
                    <span className="project-status">{project.status.toLowerCase()}</span>
                  </article>
                ))}
              </div>
            ) : (
              <div className="empty-state"><div className="empty-icon"><Boxes size={25} /></div><strong>Your projects will appear here</strong><p>Create a workspace project to organize its models, datasets, knowledge and experiments.</p><button className="secondary-button" onClick={openCreateDialog}><Plus size={16} /> Create first project</button></div>
            )}
          </section>

          <section className="panel resources-panel">
            <div className="panel-heading"><div><span className="eyebrow">SYSTEM</span><h3>Local model runtime</h3></div><Gauge size={19} className="muted-icon" /></div>
            <div className="resource-empty"><HardDrive size={23} /><div><strong>{runtimeStatus?.connected ? "Ollama connected" : isCheckingRuntime ? "Checking Ollama…" : "Ollama not connected"}</strong><span>{runtimeStatus?.connected ? `${runtimeStatus.modelCount} local model(s) discovered. Runtime endpoint is configured on the backend.` : runtimeError || "Start Ollama locally, then check the connection again."}</span></div></div>
            {runtimeModels.length > 0 && <div className="runtime-models">{runtimeModels.slice(0, 3).map((model) => <span key={model.name}>{model.name}</span>)}</div>}
            <button className="secondary-button full-width" onClick={() => void refreshRuntime()} disabled={isCheckingRuntime}>{isCheckingRuntime ? "Checking…" : "Check Ollama connection"}</button>
          </section>
          <section className="panel data-studio-panel">
            <div className="panel-heading">
              <div><span className="eyebrow">DATA STUDIO</span><h3>Prepare and inspect a CSV</h3></div>
              <span className="soft-badge">Local processing</span>
            </div>
            <p className="dataset-intro">Upload a CSV to inspect its structure and create a copy with common direct identifiers masked. The original file is not modified.</p>
            <form className="dataset-upload-form" onSubmit={handlePrepareDataset}>
              <label className="dataset-file-label" htmlFor="dataset-csv">CSV file <span>Up to 10 MB</span></label>
              <input
                id="dataset-csv"
                type="file"
                accept=".csv,text/csv"
                disabled={isPreparingDataset}
                onChange={(event) => {
                  setDatasetFile(event.target.files?.[0] ?? null);
                  setDataPreparationResult(null);
                  setDataPreparationError("");
                }}
              />
              <div className="dataset-upload-actions">
                <span>{datasetFile ? `${datasetFile.name} · ${(datasetFile.size / 1024).toFixed(1)} KB` : "Choose a UTF-8 CSV file to begin."}</span>
                <button className="primary-button" type="submit" disabled={!datasetFile || isPreparingDataset}>
                  {isPreparingDataset ? "Preparing…" : "Profile and mask CSV"}
                </button>
              </div>
            </form>
            {dataPreparationError && <p className="inline-error" role="alert">{dataPreparationError}</p>}
            {dataPreparationResult && (
              <div className="dataset-results">
                <div className="dataset-summary-grid">
                  <div><span>Rows</span><strong>{dataPreparationResult.rowCount.toLocaleString()}</strong></div>
                  <div><span>Columns</span><strong>{dataPreparationResult.columnCount}</strong></div>
                  <div><span>Masked cells</span><strong>{dataPreparationResult.maskedCellCount.toLocaleString()}</strong></div>
                </div>
                <div className="dataset-results-heading">
                  <div><h4>Column profile</h4><small>Original values are never shown in this summary.</small></div>
                  <button className="secondary-button" type="button" onClick={downloadAnonymizedCsv}>Download masked CSV</button>
                </div>
                <div className="dataset-column-list">
                  {dataPreparationResult.columns.map((column) => (
                    <article className="dataset-column" key={column.name}>
                      <div className="dataset-column-main">
                        <strong>{column.name}</strong>
                        <span>{column.inferredType}</span>
                      </div>
                      <div className="dataset-column-metrics">
                        <small>{column.nullCount.toLocaleString()} empty</small>
                        <small>{column.distinctCount.toLocaleString()} distinct</small>
                        <small>{column.maskedValuesCount.toLocaleString()} masked</small>
                      </div>
                      <div className="dataset-pii-tags">
                        {column.detectedPiiTypes.length > 0
                          ? column.detectedPiiTypes.map((type) => <span key={type}>{type}</span>)
                          : <span className="no-pii-tag">No pattern detected</span>}
                      </div>
                    </article>
                  ))}
                </div>
                <div className="dataset-warnings">
                  <strong>Review before use</strong>
                  {dataPreparationResult.warnings.map((warning, index) => <p key={index}>{warning}</p>)}
                </div>
              </div>
            )}
            <small className="disclaimer">Detection is heuristic, not a GDPR compliance certification or a guarantee of irreversible anonymisation. Review the generated file before sharing or using it for training.</small>
          </section>
          <section className="panel knowledge-studio-panel">
            <div className="panel-heading">
              <div><span className="eyebrow">KNOWLEDGE STUDIO</span><h3>Build a local knowledge base</h3></div>
              <span className="soft-badge">RAG · Qdrant + Ollama</span>
            </div>
            <p className="knowledge-intro">Index private text and Markdown documents into a project-specific vector collection. Ask questions and receive answers grounded in retrieved passages.</p>
            <div className="knowledge-settings">
              <label>
                <span>Project knowledge base</span>
                <select
                  value={activeKnowledgeBaseId}
                  onChange={(event) => {
                    setKnowledgeProjectId(event.target.value);
                    setKnowledgeDocumentResult(null);
                    setKnowledgeChatResult(null);
                    setKnowledgeError("");
                  }}
                  disabled={projects.length === 0 || isKnowledgeBusy}
                >
                  {projects.length === 0
                    ? <option value="">Create a project first</option>
                    : projects.map((project) => <option value={project.id} key={project.id}>{project.name}</option>)}
                </select>
              </label>
              <label>
                <span>Embedding model</span>
                <input
                  value={knowledgeEmbeddingModel}
                  onChange={(event) => setKnowledgeEmbeddingModel(event.target.value)}
                  maxLength={120}
                  disabled={isKnowledgeBusy}
                  aria-label="Embedding model"
                />
              </label>
            </div>
            {projects.length === 0 && (
              <div className="knowledge-empty">
                <p>Create a project to give its documents an isolated knowledge collection.</p>
                <button className="secondary-button" type="button" onClick={openCreateDialog}><Plus size={15} /> Create project</button>
              </div>
            )}
            <form className="knowledge-upload" onSubmit={handleIngestKnowledgeDocument}>
              <label htmlFor="knowledge-document">Add a document <span>UTF-8 .txt or .md · up to 5 MB</span></label>
              <input
                id="knowledge-document"
                type="file"
                accept=".txt,.md,text/plain,text/markdown"
                disabled={!activeKnowledgeBaseId || isKnowledgeBusy}
                onChange={(event) => {
                  setKnowledgeDocument(event.target.files?.[0] ?? null);
                  setKnowledgeError("");
                  setKnowledgeDocumentResult(null);
                }}
              />
              <div className="knowledge-upload-actions">
                <span>{knowledgeDocument ? `${knowledgeDocument.name} · ${(knowledgeDocument.size / 1024).toFixed(1)} KB` : "Choose a text document to index."}</span>
                <button className="primary-button" type="submit" disabled={!activeKnowledgeBaseId || !knowledgeDocument || !knowledgeEmbeddingModel.trim() || isKnowledgeBusy}>
                  {isKnowledgeBusy ? "Processing…" : "Index document"}
                </button>
              </div>
            </form>
            {knowledgeDocumentResult && (
              <div className="knowledge-indexed" role="status">
                <span className="knowledge-indexed-icon"><ShieldCheck size={17} /></span>
                <div>
                  <strong>{knowledgeDocumentResult.fileName} indexed</strong>
                  <small>{knowledgeDocumentResult.chunkCount} passages · {knowledgeDocumentResult.vectorSize} dimensions · {knowledgeDocumentResult.embeddingModel}</small>
                </div>
              </div>
            )}
            <div className="knowledge-divider" />
            <form className="knowledge-question-form" onSubmit={handleKnowledgeQuestion}>
              <label htmlFor="knowledge-question">Ask your documents</label>
              <textarea
                id="knowledge-question"
                value={knowledgeQuestion}
                onChange={(event) => setKnowledgeQuestion(event.target.value)}
                maxLength={2000}
                rows={2}
                placeholder="Ask a question grounded in your indexed documents…"
                disabled={!activeKnowledgeBaseId || isKnowledgeBusy}
              />
              <div className="knowledge-question-footer">
                <span>{selectedChatModel ? `Answer model: ${selectedChatModel}` : "Connect Ollama and select a local generation model."}</span>
                <button className="secondary-button" type="submit" disabled={!activeKnowledgeBaseId || !knowledgeQuestion.trim() || !knowledgeEmbeddingModel.trim() || !selectedChatModel || isKnowledgeBusy}>
                  {isKnowledgeBusy ? "Searching and generating…" : "Ask with RAG"}
                </button>
              </div>
            </form>
            {knowledgeError && <p className="inline-error" role="alert">{knowledgeError}</p>}
            {knowledgeChatResult && (
              <div className="knowledge-answer">
                <div className="knowledge-answer-heading"><strong>Grounded answer</strong><span>{knowledgeChatResult.citations.length} source(s)</span></div>
                <p>{knowledgeChatResult.answer}</p>
                {knowledgeChatResult.citations.length > 0 && (
                  <div className="knowledge-citations">
                    <strong>Retrieved sources</strong>
                    {knowledgeChatResult.citations.map((citation, index) => (
                      <article className="knowledge-citation" key={`${citation.documentId}-${citation.chunkIndex}`}>
                        <div><span>[{index + 1}] {citation.fileName}</span><small>Passage {citation.chunkIndex + 1} · score {citation.score.toFixed(3)}</small></div>
                        <p>{citation.excerpt}</p>
                      </article>
                    ))}
                  </div>
                )}
              </div>
            )}
            <small className="disclaimer">Documents are indexed locally by Ollama and Qdrant. RAG can still hallucinate: verify citations for important decisions. This first version supports text and Markdown only.</small>
          </section>
          <section className="panel evaluation-studio-panel">
            <div className="panel-heading">
              <div><span className="eyebrow">EVALUATION LAB</span><h3>Benchmark a local model</h3></div>
              <span className="soft-badge">Local inference · Reproducible cases</span>
            </div>
            <p className="evaluation-intro">Run the same questions against an installed model and compare its answers with reference responses. Each case reports generation latency, token counts, exact match and lexical F1.</p>
            <div className="evaluation-model-row">
              <label htmlFor="evaluation-model">Generation model</label>
              <select id="evaluation-model" value={activeEvaluationModel} onChange={(event) => setEvaluationModel(event.target.value)} disabled={runtimeModels.length === 0 || isRunningEvaluation}>
                {runtimeModels.length === 0
                  ? <option value="">No local model available</option>
                  : runtimeModels.map((model) => <option value={model.name} key={model.name}>{model.name}</option>)}
              </select>
              <span>{runtimeModels.length > 0 ? "Runs locally through Ollama" : "Connect Ollama to run an evaluation"}</span>
            </div>
            <form className="evaluation-form" onSubmit={handleRunEvaluation}>
              <div className="evaluation-cases-heading">
                <strong>Test cases</strong>
                <span>{evaluationCases.length} / 5</span>
              </div>
              <div className="evaluation-case-list">
                {evaluationCases.map((testCase, index) => (
                  <article className="evaluation-case-editor" key={index}>
                    <div className="evaluation-case-editor-heading">
                      <strong>Case {index + 1}</strong>
                      <button type="button" className="evaluation-remove-case" onClick={() => removeEvaluationCase(index)} disabled={evaluationCases.length <= 1 || isRunningEvaluation}>Remove</button>
                    </div>
                    <label>
                      <span>Question / prompt</span>
                      <textarea
                        value={testCase.prompt}
                        onChange={(event) => updateEvaluationCase(index, "prompt", event.target.value)}
                        maxLength={4000}
                        rows={2}
                        placeholder="What should the model answer?"
                        disabled={isRunningEvaluation}
                      />
                    </label>
                    <label>
                      <span>Reference answer</span>
                      <textarea
                        value={testCase.referenceAnswer}
                        onChange={(event) => updateEvaluationCase(index, "referenceAnswer", event.target.value)}
                        maxLength={4000}
                        rows={2}
                        placeholder="Expected answer for comparison"
                        disabled={isRunningEvaluation}
                      />
                    </label>
                  </article>
                ))}
              </div>
              <div className="evaluation-actions">
                <button type="button" className="secondary-button" onClick={addEvaluationCase} disabled={evaluationCases.length >= 5 || isRunningEvaluation}><Plus size={14} /> Add case</button>
                <button type="submit" className="primary-button" disabled={!activeEvaluationModel || !evaluationCases.length || isRunningEvaluation}>
                  {isRunningEvaluation ? "Evaluating locally…" : "Run evaluation"}
                </button>
              </div>
            </form>
            {evaluationError && <p className="inline-error" role="alert">{evaluationError}</p>}
            {evaluationResult && (
              <div className="evaluation-results">
                <div className="evaluation-results-heading">
                  <div><h4>Evaluation report</h4><small>{evaluationResult.model} · {evaluationResult.summary.totalCases} cases</small></div>
                  <button type="button" className="secondary-button" onClick={downloadEvaluationReport}>Download JSON report</button>
                </div>
                <div className="evaluation-summary-grid">
                  <div><span>Exact matches</span><strong>{evaluationResult.summary.exactMatches}/{evaluationResult.summary.totalCases}</strong></div>
                  <div><span>Exact match rate</span><strong>{(evaluationResult.summary.exactMatchRate * 100).toFixed(0)}%</strong></div>
                  <div><span>Mean token F1</span><strong>{evaluationResult.summary.meanTokenF1.toFixed(2)}</strong></div>
                  <div><span>Average latency</span><strong>{evaluationResult.summary.averageLatencyMs.toLocaleString()} ms</strong></div>
                </div>
                <div className="evaluation-result-list">
                  {evaluationResult.results.map((result) => (
                    <article className="evaluation-result-case" key={result.caseNumber}>
                      <div className="evaluation-result-case-heading">
                        <strong>Case {result.caseNumber}</strong>
                        <span className={result.exactMatch ? "evaluation-pass" : "evaluation-review"}>{result.exactMatch ? "Exact match" : "Review answer"}</span>
                      </div>
                      <p className="evaluation-prompt">{result.prompt}</p>
                      <div className="evaluation-answer-grid">
                        <div><span>Reference</span><p>{result.referenceAnswer}</p></div>
                        <div><span>Model output</span><p>{result.generatedAnswer}</p></div>
                      </div>
                      <div className="evaluation-case-metrics">
                        <span>Token F1 <strong>{result.tokenF1.toFixed(2)}</strong></span>
                        <span>Latency <strong>{result.durationMs.toLocaleString()} ms</strong></span>
                        <span>Output tokens <strong>{result.generatedTokenCount ?? "—"}</strong></span>
                      </div>
                    </article>
                  ))}
                </div>
              </div>
            )}
            <small className="disclaimer">Exact match is strict after case/punctuation normalization. Token F1 measures word overlap, not semantic correctness. Review model outputs; these metrics are a screening aid, not a quality or safety certification.</small>
          </section>
        </div>
        <footer className="footer"><span><ShieldCheck size={15} /> Local-first · Your data stays under your control</span><span>AI_FACTORY_LOCAL <i>•</i> Early development</span></footer>
      </main>

      {isCreateDialogOpen && (
        <div className="dialog-backdrop" role="presentation" onMouseDown={(event) => {
          if (event.target === event.currentTarget && !isSaving) setIsCreateDialogOpen(false);
        }}>
          <section className="create-dialog" role="dialog" aria-modal="true" aria-labelledby="create-project-title">
            <div className="dialog-heading"><div><span className="eyebrow">WORKSPACE</span><h2 id="create-project-title">Create a project</h2></div><button className="icon-button" onClick={() => setIsCreateDialogOpen(false)} disabled={isSaving} aria-label="Close dialog"><X size={20} /></button></div>
            <p className="dialog-description">A project groups the models, datasets, knowledge bases and experiments for one AI objective.</p>
            <form onSubmit={handleCreateProject}>
              <label htmlFor="project-name">Project name <span>*</span></label>
              <input id="project-name" value={projectName} onChange={(event) => setProjectName(event.target.value)} maxLength={120} required autoFocus placeholder="e.g. Customer support assistant" />
              <label htmlFor="project-description">Description <small>Optional</small></label>
              <textarea id="project-description" value={projectDescription} onChange={(event) => setProjectDescription(event.target.value)} maxLength={1000} rows={3} placeholder="What do you want this AI project to accomplish?" />
              {formError && <p className="inline-error" role="alert">{formError}</p>}
              <div className="dialog-actions"><button type="button" className="secondary-button" onClick={() => setIsCreateDialogOpen(false)} disabled={isSaving}>Cancel</button><button type="submit" className="primary-button" disabled={isSaving || !projectName.trim()}>{isSaving ? "Creating…" : <><Plus size={16} /> Create project</>}</button></div>
            </form>
          </section>
        </div>
      )}
    </div>
  );
}

export default App;
