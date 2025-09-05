<div align="center" style="background:#0d1117;padding:32px 18px;border-radius:12px;border:1px solid #161b22;">
  <h1 style="margin:0;color:#00ff88;font-family:ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, 'Liberation Mono', 'Courier New', monospace;letter-spacing:1px;">
    KillStreaks <span style="color:#4afc9c;">(Spigot/Paper)</span>
  </h1>
  <p style="margin-top:10px;color:#8b949e;font-family:Inter,ui-sans-serif,system-ui,-apple-system,Segoe UI,Roboto,'Helvetica Neue',Arial,'Noto Sans','Apple Color Emoji','Segoe UI Emoji';">
    Minimal, fast, and configurable kill-streaks plugin with progressive rewards and live reload.
  </p>

  <div style="margin-top:14px;display:flex;gap:8px;flex-wrap:wrap;justify-content:center;">
    <span style="color:#c9d1d9;background:#11181f;border:1px solid #1f2937;padding:6px 10px;border-radius:6px;font-family:ui-monospace,Menlo,Consolas;">Java 17+</span>
- Optional per-kill visuals (particles + sounds)
    <span style="color:#00ff88;background:#0b1220;border:1px solid #113d2f;padding:6px 10px;border-radius:6px;font-family:ui-monospace,Menlo,Consolas;">Async I/O</span>
    <span style="color:#00ff88;background:#0b1220;border:1px solid #113d2f;padding:6px 10px;border-radius:6px;font-family:ui-monospace,Menlo,Consolas;">Live Reload</span>
  </div>

  <div style="margin-top:18px;color:#7ee2a8;font-family:ui-monospace,Menlo,Consolas;font-size:13px;">Powered By Owal Ft Z</div>
</div>

<hr style="border:none;border-top:1px solid #161b22;margin:24px 0;"/>

<p align="center" style="font-family:ui-monospace,Menlo,Consolas;color:#8b949e;">
  <a href="#features" style="color:#00ff88;text-decoration:none;">Features</a> •
  <a href="#commands" style="color:#00ff88;text-decoration:none;">Commands</a> •
  <a href="#permissions" style="color:#00ff88;text-decoration:none;">Permissions</a> •
  <a href="#configuration" style="color:#00ff88;text-decoration:none;">Configuration</a> •
  <a href="#build--windows" style="color:#00ff88;text-decoration:none;">Build</a> •
  <a href="#install" style="color:#00ff88;text-decoration:none;">Install</a>
</p>

<h2 id="features" style="color:#00ff88;font-family:ui-monospace,Menlo,Consolas;margin-top:28px;">▎Features</h2>
<ul style="color:#c9d1d9;line-height:1.7;background:#0d1117;border:1px solid #161b22;border-radius:10px;padding:14px 18px;font-family:Inter,ui-sans-serif,system-ui;">
  <li>Per-player streaks; reset on death/quit (death reset is configurable).</li>
  <li>Milestone broadcasts + epic titles (configurable per threshold).</li>
  <li>Progressive rewards: Speed, Fireworks, Golden Apple, Strength, Named Item, Particle Rain.</li>
  <li>Action bar per kill: shows current streak and <em>next reward countdown</em>.</li>
  <li>Live config reload: <code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">/killstreaks reload</code>.</li>
  <li>Best streaks stored in <code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937">plugins/KillStreaks/highscores.yml</code>.</li>
  <li>Optional per-kill visuals (particles + sounds).</li>
  <li>Safe multi-threading: ConcurrentHashMap state + debounced async autosave.</li>
</ul>

<h2 id="commands" style="color:#00ff88;font-family:ui-monospace,Menlo,Consolas;margin-top:28px;">▎Commands</h2>
<div style="background:#081017;border:1px solid #0f1a23;border-radius:10px;padding:14px 18px;color:#c9d1d9;font-family:ui-monospace,Menlo,Consolas;">
  <div><span style="color:#4afc9c;">/killstreaks</span> — show your streak and next milestone</div>
  <div><span style="color:#4afc9c;">/killstreaks &lt;player&gt;</span> — view others (perm)</div>
  <div><span style="color:#4afc9c;">/killstreaks top [n]</span> — top n best streaks (perm)</div>
  <div><span style="color:#4afc9c;">/killstreaks reset [player]</span> — reset current streak (perm)</div>
  <div><span style="color:#4afc9c;">/killstreaks reload</span> — live reload config (perm)</div>
</div>

<h2 id="permissions" style="color:#00ff88;font-family:ui-monospace,Menlo,Consolas;margin-top:28px;">▎Permissions</h2>
<ul style="color:#c9d1d9;line-height:1.8;font-family:Inter,ui-sans-serif,system-ui;">
  <li><code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">killstreaks.view</code> (default: true)</li>
  <li><code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">killstreaks.view.others</code> (default: op)</li>
  <li><code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">killstreaks.top</code> (default: op)</li>
  <li><code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">killstreaks.reset</code> (default: op)</li>
  <li><code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">killstreaks.reload</code> (default: op)</li>
</ul>

<h2 id="configuration" style="color:#00ff88;font-family:ui-monospace,Menlo,Consolas;margin-top:28px;">▎Configuration</h2>
<div style="background:#0d1117;border:1px solid #161b22;border-radius:10px;padding:14px 18px;color:#c9d1d9;font-family:Inter,ui-sans-serif,system-ui;">
  <p>File: <code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">plugins/KillStreaks/config.yml</code></p>
  <ul>
    <li>Edit titles/messages/effects under <code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">rewards.&lt;streak&gt;</code> (e.g., "3", "5", "7", ...).</li>
    <li>Optional settings:
      <ul>
        <li><code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">settings.perKillVisuals</code>: true|false</li>
        <li><code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">settings.autoSaveSeconds</code>: 120</li>
        <li><code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">settings.resetOnDeath</code>: true|false</li>
        <li><code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">settings.thresholds</code>: fallback if no rewards keys</li>
      </ul>
    </li>
    <li>Reload live with <code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">/killstreaks reload</code>.</li>
  </ul>
</div>

<h2 id="build--windows" style="color:#00ff88;font-family:ui-monospace,Menlo,Consolas;margin-top:28px;">▎Build (Windows)</h2>
<div style="background:#050a0f;border:1px solid #0f1a23;border-radius:10px;padding:14px 18px;color:#c9d1d9;font-family:ui-monospace,Menlo,Consolas;">
  <div style="opacity:.9;"># Java 17+ required</div>
  <pre style="margin:10px 0;padding:12px;background:#000;border:1px solid #113d2f;border-radius:8px;color:#7ee2a8;overflow:auto;">java -version
C:\Users\stryk\IdeaProjects\KillStreaks\gradlew.bat clean build -x test</pre>
  <div style="opacity:.9;"># Output JAR</div>
  <pre style="margin:10px 0;padding:12px;background:#000;border:1px solid #113d2f;border-radius:8px;color:#7ee2a8;overflow:auto;">build\libs\KillStreaks-1.0-SNAPSHOT.jar</pre>
</div>

<h2 id="install" style="color:#00ff88;font-family:ui-monospace,Menlo,Consolas;margin-top:28px;">▎Install</h2>
<ol style="color:#c9d1d9;line-height:1.8;font-family:Inter,ui-sans-serif,system-ui;">
  <li>Copy the JAR to your server's <code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">plugins/</code> folder.</li>
  <li>Start/restart the server.</li>
  <li>Edit <code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">plugins/KillStreaks/config.yml</code>.</li>
  <li>Run <code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">/killstreaks reload</code> to apply changes.</li>
</ol>

<h3 style="color:#4afc9c;font-family:ui-monospace,Menlo,Consolas;margin-top:14px;">Optional: Install Gradle (PowerShell)</h3>
<div style="background:#0b1220;border:1px solid #113d2f;border-radius:10px;padding:14px 18px;color:#c9d1d9;font-family:ui-monospace,Menlo,Consolas;">
  <div># Scoop</div>
  <pre style="margin:10px 0;padding:12px;background:#000;border:1px solid #113d2f;border-radius:8px;color:#7ee2a8;overflow:auto;">scoop install gradle</pre>
  <div># Chocolatey (Admin)</div>
  <pre style="margin:10px 0;padding:12px;background:#000;border:1px solid #113d2f;border-radius:8px;color:#7ee2a8;overflow:auto;">choco install gradle
gradle clean build -x test</pre>
</div>

<h2 style="color:#00ff88;font-family:ui-monospace,Menlo,Consolas;margin-top:28px;">▎Multi-threading Notes</h2>
<ul style="color:#c9d1d9;line-height:1.7;background:#0d1117;border:1px solid #161b22;border-radius:10px;padding:14px 18px;font-family:Inter,ui-sans-serif,system-ui;">
  <li>ConcurrentHashMap for in-memory state.</li>
  <li>Highscores saved asynchronously with periodic autosave and debounced quick-save.</li>
  <li>All Bukkit API calls (effects/items/titles) executed on the main thread.</li>
</ul>

<h2 style="color:#00ff88;font-family:ui-monospace,Menlo,Consolas;margin-top:28px;">▎Troubleshooting</h2>
<ul style="color:#c9d1d9;line-height:1.8;font-family:Inter,ui-sans-serif,system-ui;">
  <li>Use Java 17+ and matching server <code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">api-version</code>.</li>
  <li>For verbose build logs: <code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">./gradlew build --warning-mode all</code>.</li>
  <li>If artifacts seem stale, delete <code style="background:#11181f;padding:2px 6px;border-radius:5px;border:1px solid #1f2937;">build/</code> and rebuild.</li>
</ul>

<hr style="border:none;border-top:1px solid #161b22;margin:28px 0;"/>

<div align="center" style="color:#7ee2a8;font-family:ui-monospace,Menlo,Consolas;opacity:.9;">
  <span>Powered By Owal Ft Z</span>
</div>
