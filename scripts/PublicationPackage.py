"""Package a completed campaign without changing its raw data. Standard library only."""
import csv, hashlib, html, json, math, shutil, sys, uuid, zipfile
from pathlib import Path
from datetime import datetime, timezone
from collections import defaultdict

def rows(path):
    with path.open(encoding='utf-8-sig',newline='') as f:return list(csv.DictReader(f))
def digest(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def esc(s):
    return ''.join({'&':r'\&','%':r'\%','$':r'\$','#':r'\#','_':r'\_','{':r'\{','}':r'\}','~':r'\textasciitilde{}','^':r'\textasciicircum{}','\\':r'\textbackslash{}'}.get(c,c) for c in str(s))
def num(s):
    if s=='':return '--'
    v=float(s)
    if not math.isfinite(v):raise ValueError('Nonfinite statistic')
    return f'{v:.4g}'
def plot(items,key,path,development):
    family,size,intensity,metric=key
    # One panel per homogeneous family/size/intensity; error bars are unadjusted t intervals.
    w=760; h=135+52*len(items); vals=[float(r[k]) for r in items for k in ('mean','ci95_low','ci95_high') if r[k]!=''];lo=min([0]+vals);hi=max([0]+vals);hi=hi if hi>lo else lo+1
    x=lambda v:230+470*(v-lo)/(hi-lo)
    parts=[f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}">','<rect width="100%" height="100%" fill="white"/>','<g font-family="sans-serif" font-size="14" fill="#182b3b">',f'<text x="20" y="25" font-size="17">{html.escape(f"{family}, n={size}, intensity={intensity}: {metric}")} — mean and 95% CI</text>',f'<text x="20" y="48" font-size="12">{"DEVELOPMENT ONLY — " if development else "Research run — not acceptance certified; "}conditional on verified successful trials</text>']
    for i,r in enumerate(items):
        y=78+i*52; parts.append(f'<text x="20" y="{y+5}">{html.escape(r["method"])} (n={r["n_pass"]}/{r["total"]})</text>')
        if r['mean']=='':continue
        v=float(r['mean']);parts.append(f'<rect x="{min(x(0),x(v)):.2f}" y="{y-10}" width="{abs(x(v)-x(0)):.2f}" height="20" fill="#35668a"/>')
        if r['ci95_low']!='':
            a,b=x(float(r['ci95_low'])),x(float(r['ci95_high']));parts.append(f'<path d="M{a:.2f} {y-7}V{y+7} M{a:.2f} {y}H{b:.2f} M{b:.2f} {y-7}V{y+7}" stroke="#111" fill="none"/>')
    y=h-40;parts.append(f'<path d="M230 {y}H700" stroke="#111"/>')
    for i in range(5):
        v=lo+(hi-lo)*i/4;parts.append(f'<text x="{x(v):.2f}" y="{y+20}" text-anchor="middle" font-size="11">{v:.3g}</text>')
    parts.append('</g></svg>');path.write_text('\n'.join(parts),encoding='utf-8')
def package(root,run,paper):
    root=root.resolve();run=run.resolve();evidence=root/'evidence';rel=run.relative_to(evidence.resolve());
    if paper not in ('P1-C','P2-C') or rel.parts[0] not in ('Development','Research'):raise ValueError('Select a campaign inside evidence/Development or evidence/Research')
    if not ((run/'SUCCESS.txt').is_file() or (run/'PARTIAL.txt').is_file()):raise ValueError('Campaign not completed')
    for name in ('summary.csv','statistics.csv','paired-differences.csv','campaign.properties','method.txt','source-fingerprints.csv'):
        if not (run/name).is_file():raise ValueError('Missing '+name)
    development=rel.parts[0]=='Development';tag='DEVELOPMENT' if development else 'RESEARCH-UNREVIEWED';out=root/'temp/manuscript-packages';out.mkdir(parents=True,exist_ok=True);name=f'JyaPRaS-{paper}-{tag}-{datetime.now(timezone.utc):%Y%m%dT%H%M%S}-{uuid.uuid4().hex[:8]}'
    dest=out/name;dest.mkdir();(dest/'figures').mkdir();(dest/'tables').mkdir();(dest/'datasets').mkdir();
    for n in ('summary.csv','statistics.csv','paired-differences.csv','campaign.properties','method.txt','source-fingerprints.csv'):
        shutil.copy2(run/n,dest/'datasets'/n)
    stat=rows(run/'statistics.csv');groups=defaultdict(list)
    for r in stat:groups[tuple(r[k] for k in ('family','size','intensity','metric'))].append(r)
    idx=[]
    for i,(key,items) in enumerate(sorted(groups.items()),1):
        filename=f'figures/F{i:03d}.svg';plot(items,key,dest/filename,development);idx.append([filename,str(rel),'statistics.csv',','.join(key),digest(run/'statistics.csv')])
    tab=dest/'tables/campaign-statistics.tex';lines=['% '+tag+'; conditional descriptive statistics; failed runs excluded','\\begin{tabular}{llllrrr}','\\hline','Family & Size/intensity & Method & Metric & $n/N$ & Mean & 95\\% CI \\\\','\\hline']
    for r in stat:
        ci='--' if r['ci95_low']=='' else f'[{num(r["ci95_low"])}, {num(r["ci95_high"])}]';lines.append(' & '.join([esc(r['family']),esc(r['size']+' / '+r['intensity']),esc(r['method']),esc(r['metric']),r['n_pass']+'/'+r['total'],num(r['mean']),ci])+r' \\')
    lines+=['\\hline','\\end{tabular}'];tab.write_text('\n'.join(lines)+'\n',encoding='utf-8');idx.append(['tables/campaign-statistics.tex',str(rel),'statistics.csv','all strata',digest(run/'statistics.csv')]);
    with (dest/'evidence-index.csv').open('w',newline='',encoding='utf-8') as f:w=csv.writer(f);w.writerow(['artifact','source_run','source_file','stratum','source_sha256']);w.writerows(idx)
    (dest/'README.md').write_text(f'# {paper} publication preview — {tag}\nSource run: {rel.as_posix()}\n\nNot a manuscript acceptance certificate. Preserve failures and compare losses only at comparable delivered demand. Confidence intervals are conditional on successful trials. Size column includes intensity. SVG may be converted to PDF for LaTeX. Raw campaign traces and linked optimization runs are included under raw-evidence; copied datasets and hashes allow tracing.\n',encoding='utf-8')
    # Preserve the complete campaign and linked solver runs with project-relative provenance.
    raw=dest/'raw-evidence'
    def copy_run(source):
        source=source.resolve(); relative=source.relative_to(evidence.resolve()); target=raw/relative
        if target.exists():return
        if any(p.is_symlink() for p in source.rglob('*')):raise ValueError('Symlinks are not permitted in evidence')
        shutil.copytree(source,target)
    copy_run(run)
    for link in run.rglob('linked-run.txt'):
        source=(root/link.read_text(encoding='utf-8').strip()).resolve()
        source.relative_to(evidence.resolve())
        if not (source/'method.txt').is_file():raise ValueError('Invalid linked run')
        copy_run(source)
    (dest/'DEVELOPER.txt').write_text('Developed by Prof. Dr. Bishnu Prasad Gautam\nDepartment of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan\nhttps://github.com/jygauchi3535/JyaPRaS-Sim\n',encoding='utf-8')
    manifest={p.relative_to(dest).as_posix():digest(p) for p in sorted(dest.rglob('*')) if p.is_file()};(dest/'manifest.json').write_text(json.dumps(manifest,indent=2),encoding='utf-8');z=out/(name+'.zip');
    with zipfile.ZipFile(z,'x',zipfile.ZIP_DEFLATED) as f:
        for p in sorted(dest.rglob('*')):
            if p.is_file():f.write(p,p.relative_to(dest))
    with zipfile.ZipFile(z) as f:
        if f.testzip():raise ValueError('ZIP integrity failure')
    return z
if __name__=='__main__':
    if len(sys.argv)!=4:raise SystemExit('Usage: PublicationPackage.py projectRoot campaignRun P1-C|P2-C')
    print(package(Path(sys.argv[1]),Path(sys.argv[2]),sys.argv[3]))
