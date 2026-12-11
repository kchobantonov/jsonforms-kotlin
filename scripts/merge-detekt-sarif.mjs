import { existsSync, mkdirSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';

const modules = [
  'core', 'compose', 'material-renderers', 'cupertino-renderers',
  'extended-renderers', 'examples', 'examples-compose', 'webcomponent',
];
const reports = [];

for (const module of modules) {
  const directory = join(module, 'build', 'reports', 'detekt');
  if (!existsSync(directory)) throw new Error(`Missing Detekt reports for ${module}; run ./gradlew kotlinCodeHealth`);
  const names = readdirSync(directory).filter(name => name.endsWith('.sarif'));
  const expected = module === 'webcomponent' ? 'jsMainSourceSet.sarif' : 'mainJvm.sarif';
  if (!names.includes(expected)) throw new Error(`Missing ${directory}/${expected}; run ./gradlew kotlinCodeHealth`);
  for (const name of names.sort()) {
    if (name !== expected && (!name.endsWith('MainSourceSet.sarif') ||
        name === 'commonMainSourceSet.sarif' || name === 'jvmMainSourceSet.sarif')) continue;
    const document = JSON.parse(readFileSync(join(directory, name), 'utf8'));
    if (document.version !== '2.1.0' || !Array.isArray(document.runs)) {
      throw new Error(`Invalid SARIF report: ${directory}/${name}`);
    }
    reports.push({ module, name, document });
  }
}

const runs = reports.flatMap(({ module, name, document }) => document.runs.map(run => ({
  ...run,
  automationDetails: { id: `${module}/${name.slice(0, -6)}` },
})));
const outputDirectory = join('build', 'reports', 'detekt');
mkdirSync(outputDirectory, { recursive: true });
writeFileSync(join(outputDirectory, 'kotlin-code-health.sarif'), `${JSON.stringify({
  $schema: 'https://json.schemastore.org/sarif-2.1.0.json',
  version: '2.1.0',
  runs,
}, null, 2)}\n`);

const rows = reports.map(({ module, name, document }) => {
  const results = document.runs.flatMap(run => run.results ?? []);
  return { module, name, count: results.length,
    unused: results.filter(result => result.ruleId?.includes('.Unused')).length };
});
const total = rows.reduce((sum, row) => sum + row.count, 0);
const unused = rows.reduce((sum, row) => sum + row.unused, 0);
const unusedFindings = runs.flatMap(run => (run.results ?? [])
  .filter(result => result.ruleId?.includes('.Unused'))
  .map(result => ({
    rule: result.ruleId,
    path: result.locations?.[0]?.physicalLocation?.artifactLocation?.uri,
    message: result.message?.text,
  })));
const baseline = JSON.parse(readFileSync('.detekt-unused-baseline.json', 'utf8'));
if (baseline.version !== 1 || !Array.isArray(baseline.findings)) {
  throw new Error('Invalid Detekt unused-code baseline');
}
const identity = finding => JSON.stringify([finding.rule, finding.path, finding.message]);
const known = new Set(baseline.findings.map(identity));
const newFindings = [...new Map(unusedFindings
  .filter(finding => !known.has(identity(finding)))
  .map(finding => [identity(finding), finding])).values()];
const markdown = [
  '# Kotlin code health',
  '',
  `Detekt 2.0.0-alpha.7 report: ${total} findings, including ${unused} unused-code findings.`,
  `${newFindings.length} unused-code findings are new relative to the reviewed baseline.`,
  'JVM compilation reports have type resolution; platform-only source-set reports do not.',
  'Findings can overlap across source sets and need review before code removal.',
  '',
  '| Module | Report | Findings | Unused |',
  '| --- | --- | ---: | ---: |',
  ...rows.map(row => `| ${row.module} | ${row.name} | ${row.count} | ${row.unused} |`),
  '',
];
writeFileSync(join(outputDirectory, 'kotlin-code-health.md'), `${markdown.join('\n')}\n`);
console.log(`Detekt: ${total} findings across ${reports.length} reports (${unused} unused-code findings).`);
console.log(`Open ${outputDirectory}/kotlin-code-health.sarif in VS Code SARIF Viewer.`);
if (newFindings.length) {
  console.error(`New unused-code findings: ${newFindings.length}`);
  for (const finding of newFindings) console.error(`${finding.path}: ${finding.rule}: ${finding.message}`);
  if (process.argv.includes('--check-unused')) process.exitCode = 1;
}
