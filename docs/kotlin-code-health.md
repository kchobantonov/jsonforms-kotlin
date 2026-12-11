# Kotlin code health checks

## Exact duplication

`npm run code:duplicates` scans production Kotlin sources with pinned `jscpd@5.4.3`. The initial inventory on 2026-12-03 found 218 exact clones across 379 files: 6,264 of 58,101 lines (10.78%). These are candidates for review, not automatically safe extractions. In particular, Material and Cupertino code may have similar structure but distinct behavior.

`npm run code:duplicates:check` compares fingerprints with `.jscpd-baseline.json` and fails if a new exact clone appears. The Pages workflow runs it after `npm ci`. The baseline records existing debt; update it only after reviewing a deliberate clone or after removing clones. Do not regenerate it automatically in CI. The detector uses a minimum of 100 tokens and 10 lines, so shorter or structurally similar code can still be duplicated without triggering this gate.

The array action localization edit changed two fingerprints in the existing Material/Cupertino ListWithDetail and Material array-renderer pairs. The paired renderers retain distinct UI behavior; their shared action translation is extracted into one helper. The reviewed baseline was refreshed after the edit. The current scan reports 219 clones across 380 production Kotlin files (10.81% of lines), and the no-new-clones gate passes.

## Unused Kotlin code

Duplication detection does not find dead code. `npm run code:health` runs pinned Detekt 2.0.0-alpha.7 across the Multiplatform production sources and writes [a merged SARIF report](../build/reports/detekt/kotlin-code-health.sarif) and [a Markdown summary](../build/reports/detekt/kotlin-code-health.md). JVM compilation reports have type resolution; [JS, Wasm, native and source-set tasks](https://detekt.dev/docs/gettingstarted/type-resolution/) run without it. `npm run code:health:check` also fails on unused-code findings absent from the reviewed `.detekt-unused-baseline.json`, and the Pages workflow runs it. Other style and complexity findings remain report-only; Detekt is not part of the normal Gradle `check` lifecycle.

The first project scan found 44 unused-code findings. The 42 unused imports were checked against their exact source lines and removed. The second scan reports two unused parameters: `schema` in the public `errorsAt` API and `compact` in the demo's `FormCard`. Neither was deleted during this mechanical cleanup because changing their signatures affects callers. The report also contains other style and complexity findings; the current total is 2,044 across 25 production reports. This is an inventory, not a clean-code claim.

Public renderers, serializers, registry entries, platform entry points and code reached reflectively need a separate reachability review. Compiler warnings, relevant tests and coverage can add evidence, but no static checker proves every public declaration is unused across Kotlin Multiplatform consumers. Track reviewed findings and remaining exceptions in this document or a linked issue before claiming a clean audit.

## Current evidence

The exact-duplication gate passes against its reviewed baseline. The Detekt report runs on all eight Multiplatform modules; the separate Android demo application is not yet included. Public-symbol reachability and behavior reached through registration or reflection remain unaudited. There is no claim of zero duplication or zero dead code.

## VS Code

The workspace recommends [jscpd for VS Code](https://marketplace.visualstudio.com/items?itemName=kucherenko.jscpd). It reads `.jscpd.json`, shows clones in the editor and side bar, and has a duplication status item. Use the repository's pinned `node_modules/.bin/jscpd` executable if configuring `jscpd.path` so editor results use the same version as CI. The VS Code view is convenient for inspection; `npm run code:duplicates:check` is the reproducible project gate. Its dead-code analysis does not support Kotlin, even though the extension has a dead-code panel for supported languages.

The workspace also recommends [Microsoft's SARIF Viewer](https://github.com/microsoft/sarif-vscode-extension). Run the **Kotlin: code health report** VS Code task, then open `build/reports/detekt/kotlin-code-health.sarif` in SARIF Viewer for source navigation and findings; the task also writes a Markdown summary. The **Kotlin: duplication check** and **Kotlin: unused-code gate** tasks run the project gates. A [Detekt VS Code extension](https://marketplace.visualstudio.com/items?itemName=SidFerreira.very-simple-detekt-extension) can run a separate Detekt CLI on save, but it does not use the Gradle Multiplatform compilation classpath, so its results may differ. The [JetBrains Kotlin VS Code extension](https://marketplace.visualstudio.com/items?itemName=JetBrains.kotlin-server) currently documents JVM project support and says Multiplatform support is still forthcoming.
