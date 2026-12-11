# Example catalog provenance

The individual Kotlin files in [`examples/upstream`](src/commonMain/kotlin/com/chobantonov/jsonfroms/examples/upstream)
are generated from `@jsonforms/examples`
**3.9.0-alpha.2**, [upstream commit](https://github.com/eclipsesource/jsonforms/tree/2c5fae62a8aace19970ac037d122fa6428cd0436/packages/examples).
The files cover all 79 entries returned by upstream `getExamples()` and store their
serializable data, schema, UI schema, and config as readable literals. Handwritten
Kotlin adapters preserve supported actions, translations, and UI schema registries;
JavaScript callbacks cannot be serialized by the upstream bundle.

The 47 imported spec examples are copied as individual JSON fixture folders in
[`examples/spec`](spec) from the pinned
[`@chobantonov/jsonforms-extended-spec@0.2.0` release](https://github.com/kchobantonov/jsonforms-extended-spec/tree/v0.2.0/examples).
Fixtures that require AG Grid, Monaco, TemplateLayout, or named Template slots
are omitted. The file-control fixture keeps its normal table and omits its AG Grid
category. Those UI integrations have no Compose Multiplatform implementation.
The sync step supplies fallback text for translated `Label` elements that have no
literal `text`, so the shared Kotlin UI schema parser can load them. Gradle generates
the Kotlin catalog under `examples/build/generated/spec-examples` from the checked-in
JSON. Normal Kotlin builds need no sibling checkout or npm package.

Refresh the individual upstream Kotlin files with `node scripts/sync-upstream-examples.mjs`.
Refresh the spec JSON with `npm ci` and `npm run spec:sync`. The sync script reads
the locked npm release and checks its version, integrity and registry tarball URL.
Gradle consumes the checked-in JSON snapshot, including its release version and
source commit; normal Kotlin builds do not require npm or a sibling checkout.
