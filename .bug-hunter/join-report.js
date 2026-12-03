const fs = require('fs');
const findings = JSON.parse(fs.readFileSync('.bug-hunter/hunter-findings.json', 'utf8'));
const skepticFiles = process.argv.slice(2);
const challenges = [];
for (const f of skepticFiles) challenges.push(...JSON.parse(fs.readFileSync(f, 'utf8')));
const referee = JSON.parse(fs.readFileSync('.bug-hunter/referee.json', 'utf8'));

const chBy = Object.fromEntries(challenges.map(c => [c.bugId, c]));
const refBy = Object.fromEntries(referee.map(r => [r.bugId, r]));

const items = findings.map(f => {
  const c = chBy[f.bugId] || null;
  const r = refBy[f.bugId] || null;
  let status;
  if (!r) status = 'unreviewed';
  else if (r.verdict === 'REAL_BUG') status = 'confirmed';
  else if (r.verdict === 'NOT_A_BUG') status = 'dismissed';
  else status = 'manualReview';
  return {
    bugId: f.bugId,
    status,
    severity: f.severity,
    trueSeverity: r ? (r.trueSeverity || f.severity) : null,
    category: f.category,
    file: f.file,
    lines: f.lines,
    claim: f.claim,
    evidence: f.evidence,
    runtimeTrigger: f.runtimeTrigger,
    crossReferences: f.crossReferences,
    hunterConfidence: f.confidenceScore,
    stride: f.stride,
    cwe: f.cwe,
    skepticResponse: c ? c.response : null,
    skepticSummary: c ? c.analysisSummary : null,
    skepticCounterEvidence: c ? (c.counterEvidence || null) : null,
    refereeVerdict: r ? r.verdict : null,
    refereeConfidence: r ? r.confidenceScore : null,
    refereeSummary: r ? r.analysisSummary : null,
    suggestedFix: r ? (r.suggestedFix || null) : null,
    verificationMode: r ? (r.verificationMode || null) : null,
  };
});

const counts = items.reduce((acc, i) => { acc[i.status] = (acc[i.status] || 0) + 1; return acc; }, {});
const report = {
  schemaVersion: 1,
  scan: {
    target: '.',
    repository: 'data-transfer-app (Copia Dati, Android)',
    strategy: 'extended (single pass; local-sequential + delegated subagents)',
    startedAt: '2026-12-02T16:00:00Z',
    completedAt: new Date().toISOString(),
    filesInScope: 27,
    filesScanned: 27,
  },
  counts,
  findings: items,
  coverage: {
    delegatedHunterChunks: ['chunk-1 (7 files)', 'hunter-a (AppViewModel)', 'hunter-d (6 screens)'],
    localSequentialChunks: ['chunk-l1 (Components, Format, L10n, HomeScreen, Color, Theme, Type, gradlew)', 'chunk-l2 (TransferProtocol)', 'chunk-l3 (cross-file USB/receive paths)'],
    zeroFindingFiles: ['MainActivity.kt', 'ContentRepositories.kt', 'ReceivedDatabase.kt', 'TransferModels.kt', 'NetworkDiscoveryManager.kt (only 102/104)', 'WifiDirectManager.kt', 'QrCode.kt', 'ThumbnailLoader.kt', 'Components.kt', 'Format.kt', 'L10n.kt', 'HomeScreen.kt', 'Color.kt', 'Theme.kt', 'Type.kt', 'gradlew'],
  },
};
fs.writeFileSync('.bug-hunter/scan-report.json', JSON.stringify(report, null, 2) + '\n');
console.log('scan-report.json written:', JSON.stringify(counts));
