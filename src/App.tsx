const FILE_TREE: string[] = [
  "app/src/main/java/com/zelagentic/studio/MainActivity.kt",
  "app/src/main/java/com/zelagentic/studio/data/GraphEngine.kt",
  "app/src/main/java/com/zelagentic/studio/data/GitHubExporter.kt",
  "app/src/main/java/com/zelagentic/studio/data/ProjectStore.kt",
  "app/src/main/java/com/zelagentic/studio/data/ZelLogger.kt",
  "app/src/main/java/com/zelagentic/studio/data/Models.kt",
  "app/src/main/java/com/zelagentic/studio/viewmodel/MainViewModel.kt",
  "app/src/main/java/com/zelagentic/studio/ui/CanvasScreen.kt",
  "app/src/main/java/com/zelagentic/studio/ui/CommandCenterScreen.kt",
  "app/src/main/java/com/zelagentic/studio/ui/AgentConfigSheet.kt",
  "app/src/main/java/com/zelagentic/studio/ui/WebViewScreen.kt",
  "app/src/main/java/com/zelagentic/studio/ui/ProjectListScreen.kt",
  "app/src/main/java/com/zelagentic/studio/ui/Components.kt",
  "app/src/main/java/com/zelagentic/studio/ui/Theme.kt",
];

const PILLARS: { title: string; body: string; accent: string }[] = [
  {
    title: "3D Node Canvas",
    body: "Drag agent cards, wire them with glowing Bezier connections, and pinch to zoom.",
    accent: "from-emerald-400/30 to-emerald-400/0 border-emerald-400/40",
  },
  {
    title: "Graph Execution",
    body: "A coroutine engine calls the Senior agent's LLM endpoint with the full graph topology.",
    accent: "from-violet-500/30 to-violet-500/0 border-violet-500/40",
  },
  {
    title: "GitHub Export",
    body: "Ship the graph as a Python FastAPI-ready backend into a private repo with one tap.",
    accent: "from-emerald-400/20 to-violet-500/20 border-white/10",
  },
];

export default function App() {
  return (
    <div className="min-h-screen bg-[#0A0E1A] text-slate-100 font-sans">
      <div className="pointer-events-none fixed inset-0 overflow-hidden">
        <div className="absolute -top-40 -left-32 h-96 w-96 rounded-full bg-emerald-400/20 blur-3xl" />
        <div className="absolute top-1/3 -right-40 h-[28rem] w-[28rem] rounded-full bg-violet-600/20 blur-3xl" />
      </div>

      <main className="relative mx-auto max-w-5xl px-6 py-16">
        <header className="mb-14">
          <p className="text-xs font-semibold uppercase tracking-[0.3em] text-emerald-400">
            Native Android · Jetpack Compose
          </p>
          <h1 className="mt-4 text-5xl font-extrabold tracking-tight md:text-6xl">
            Zel <span className="bg-gradient-to-r from-emerald-400 to-violet-500 bg-clip-text text-transparent">Agentic Studio</span>
          </h1>
          <p className="mt-5 max-w-2xl text-lg text-slate-400">
            A 3D visual builder for AI agent graphs. Create projects, drop agents onto a canvas,
            connect them with glowing wires, and run the graph or export it as a backend.
          </p>
        </header>

        <section className="grid gap-6 md:grid-cols-3">
          {PILLARS.map((p) => (
            <div
              key={p.title}
              className={`relative rounded-2xl border bg-gradient-to-b ${p.accent} p-6 shadow-[0_20px_50px_-20px_rgba(0,229,160,0.35)] backdrop-blur`}
            >
              <h3 className="text-lg font-bold">{p.title}</h3>
              <p className="mt-2 text-sm leading-relaxed text-slate-400">{p.body}</p>
            </div>
          ))}
        </section>

        <section className="mt-14 rounded-2xl border border-white/10 bg-white/[0.03] p-6">
          <h2 className="text-sm font-semibold uppercase tracking-widest text-violet-400">Project layout</h2>
          <ul className="mt-4 space-y-2 font-mono text-xs text-slate-400">
            {FILE_TREE.map((f) => (
              <li key={f} className="truncate">
                {f}
              </li>
            ))}
          </ul>
          <p className="mt-6 text-sm text-slate-500">
            Build with <code className="text-emerald-400">gradle assembleDebug</code> or the included GitHub Actions workflow.
          </p>
        </section>
      </main>
    </div>
  );
}
