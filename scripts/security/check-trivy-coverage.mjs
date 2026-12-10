import assert from 'node:assert/strict';
import fs from 'node:fs';

const [inventoryFile, reportFile] = process.argv.slice(2);
const inventory = JSON.parse(fs.readFileSync(inventoryFile, 'utf8'));
const report = JSON.parse(fs.readFileSync(reportFile, 'utf8'));
const packages = new Set((report.Results || []).filter(r => r.Type === 'pom')
  .flatMap(r => r.Packages || []).map(p => p.Name + '@' + p.Version));
const runtime = inventory.filter(p => ['compile', 'runtime'].includes(p.scope));
assert(runtime.length > 0, 'Empty Maven runtime dependency inventory');
for (const p of runtime) {
  const coordinate = p.group + ':' + p.artifact + '@' + p.version;
  assert(packages.has(coordinate), 'Missing from Trivy manifest scan: ' + coordinate);
}
console.log('Verified Trivy coverage for ' + runtime.length + ' runtime dependencies');
