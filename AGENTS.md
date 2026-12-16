## Agent Skills (SkillsJars)

This project declares Agent Skills as build-only dependencies in the sbt plugin's `Skills` configuration. Before working, extract them with:

```bash
./sbta extractSkillsJars
```

The generated skills are written under `.kiro/skills/`. Read relevant `SKILL.md` files there and follow their guidance. The generated directory is ignored because it can be reproduced from the pinned dependency in `build.sbt`.

## Build, Test & Dev Workflow
- Use the MCP server named `sbta` for ALL sbt interactions. Run
  commands/tasks through its `sbt-task` tool; use `list-tasks` to discover
  tasks/settings or get per-task help. Do not invoke `sbt`, a shell, or a
  separate sbt client when the MCP tool is available. If the MCP server is
  unavailable, state that clearly and use a direct CLI fallback only when
  necessary. Separate multiple sbt commands with `;`.
- Use `sbta` for Scala/classpath symbol work: `glob-search` to
  find/list symbols, `inspect` for members/signatures, and `symbol-location`
  for source locations. Prefer these over text search, dependency-jar
  inspection, or guessed APIs whenever the question is about Scala symbols.
- JavaDoc/ScalaDoc lookups are available through the same server via its
  proxied javadocs.dev tools.
- sbt 2.x uses a persistent daemon. After changing environment variables or JVM `-D` properties, run `./sbta shutdown` before the next build so the new values take effect.

## Agent tooling

- Follow the `zen-of-projects` Skill (extract with `./sbta extractSkillsJars` into the gitignored `.kiro/skills/`); this file records only project-specific facts and exceptions.
- For Scala 3 and ZIO code (writing or reviewing it), follow `zen-of-scala`.
- For design, domain modeling, effects and testing strategy, follow `zen-of-james`.
- MCP server `sbta` (this build's `./sbta --mcp`, configured in `.mcp.json` and `.kiro/settings/mcp.json`, approved in `.claude/settings.json`): use it for all sbt work: `compile`, `test` (`full` for all), `run`, `check` after editing Scala 3 sources, `glob-search` / `inspect` / `symbol-location` for symbols, `sbt-task` for any other command. Its tools are deferred in Claude Code: load them with ToolSearch (search `sbta`). If it's unavailable, say so and use `./sbta <command>`. Logs: `project/target/sbta/mcp.log`.
- Maintenance routine: `.factory/MAINTENANCE.md` (weekly), following the `zen-of-projects` Skill.
- Full validation: `Test / compile; testFull; stage` (through `sbt-task`). With `TYPESAFE_API_KEY` in `.env`, `testFull` includes the paid `JevlmIntegrationSpec`.
- Projects: the root is the server (`src/`); `client/` (its own `build.sbt`) is the page's script, Scala.js, not published. The root `build.sbt`'s bare settings are what both share (sbt 2 applies them to every project); the server's own are in `root`'s `.settings`. `run` and `dev` don't aggregate to the client.
- The page (`UI`) links `/static/jevlm.css` and `/static/jevlm.js`, served from the resources under `jevlm/` (`Main.assets`). The stylesheet is compiled by sbt-tailwind4s from `src/main/tailwind/jevlm.css` (the page's own rules too) for the classes of the page and of the linked script; the script is `client`'s release link (`fullLinkJS`, minified), a resource of the server's. Classes are `tw"…"` in both, checked against that theme when they compile (`client` compiles no stylesheet, `tailwind4sCompile / skip`); `panel`, `response`, `status-dot`, `status-label`, `word-token` and the states `generating` / `complete` / `failed` are the stylesheet's own and stay plain strings. The state rules are outside any layer so they beat `bg-slate-600`.
- The client finds the page's elements by their ids in `UI` (`prompt-form`, `prompt`, `generate`, `cancel`, `response`, …): change them together. Its `Summary` facade (`client/.../Api.scala`) mirrors `WordGenerator.Summary`'s JSON. It keeps to JavaScript's arrays and string methods (`Js.scala`), not Scala's collections or regexes, which would be most of the script. sbt 2 caches `fullLinkJS` without its linker configuration: after changing that, `client/clean`.
- `zio-decisions` stays at 0.2.0 while the latest `zio-evals` (0.6.0) depends on it at 0.2.0: sbt's early-semver check rejects 0.2.1 beside it. Bump both together once `zio-evals` moves.
