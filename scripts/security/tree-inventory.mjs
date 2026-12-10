import fs from 'node:fs';
const [input, output] = process.argv.slice(2);
const rows = [];
for (const line of fs.readFileSync(input,'utf8').split(/\r?\n/)) {
  const match = line.match(/([\w.\-]+):([\w.\-]+):jar:(?:([^:\s]+):)?([^:\s]+):(compile|runtime|test|provided)\b/);
  if (match) {
    const [, group, artifact, classifier, version, scope] = match;
    rows.push({group, artifact, classifier, version, scope});
  }
}
if (!rows.length) throw new Error('No dependency records found');
fs.writeFileSync(output, JSON.stringify(rows,null,2));
console.log(`${rows.length} resolved dependencies`);
