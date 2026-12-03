const fs = require('fs');
const files = process.argv.slice(2);
const all = [];
for (const f of files) {
  const arr = JSON.parse(fs.readFileSync(f, 'utf8'));
  for (const item of arr) all.push(item);
}
fs.writeFileSync('.bug-hunter/hunter-findings.json', JSON.stringify(all, null, 2) + '\n');
console.log('merged', all.length, 'findings from', files.length, 'chunks');
