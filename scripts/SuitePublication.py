"""Preview deterministic suite tables/figures and preserve all linked evidence. Not acceptance."""
import csv, hashlib, html, json, math, sys, uuid, zipfile
from pathlib import Path
from datetime import datetime, timezone
from PublicationPackage import rows, esc

def package(root, run, paper):
    root=root.resolve(); run=run.resolve(); evidence=(root/'evidence').resolve(); rel=run.relative_to(evidence)
    if paper not in ('P1-C','P2-C') or len(rel.parts)!=4 or rel.parts[0] not in ('Development','Research') or rel.parts[1]!='SIM-RC1-SUITE' or rel.parts[2]!=paper:
        raise ValueError('Expected RC1 manuscript suite run')
    if (run/'FAILURE.txt').exists() or not any((run/n).is_file() for n in ('SUCCESS.txt','PARTIAL.txt')):raise ValueError('Incomplete suite execution')
    tag='DEVELOPMENT' if rel.parts[0]=='Development' else 'RESEARCH-UNREVIEWED'
    if (run/'PARTIAL.txt').exists():tag+='-PARTIAL'
    content={}; index=[]
    def copy_tree(base):
        for p in sorted(base.rglob('*')):
            if p.is_symlink():raise ValueError('Symlink in evidence')
            if p.is_file():content['raw-evidence/'+p.relative_to(evidence).as_posix()]=p.read_bytes()
    copy_tree(run)
    def table_figure(name,source,labels,metrics):
        data=rows(source); sha=hashlib.sha256(source.read_bytes()).hexdigest()
        for column,title in metrics:
            vals=[(r[labels],float(r[column])) for r in data if r[column]!='']
            if not vals or any(not math.isfinite(v) or v<0 for _,v in vals):raise ValueError('Invalid plot data')
            w=820; h=112+34*len(vals); scale=480/max(1e-12,max(v for _,v in vals))
            s=[f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}">','<rect width="100%" height="100%" fill="white"/>','<g font-family="sans-serif" font-size="13" fill="#17334b">',f'<text x="16" y="24" font-size="16">{html.escape(title)}</text>',f'<text x="16" y="45">{tag}; single deterministic fixture; no confidence interval</text>']
            for i,(label,val) in enumerate(vals):
                y=66+34*i;s.append(f'<text x="16" y="{y+12}">{html.escape(label)}</text><rect x="220" y="{y}" width="{val*scale:.5f}" height="17" fill="#35668a"/><text x="{226+val*scale:.5f}" y="{y+12}">{val:.5g}</text>')
            s.append('</g></svg>'); filename=f'figures/{name}-{column}.svg';content[filename]='\n'.join(s).encode();index.append((filename,source.relative_to(evidence).as_posix(),sha))
        fields=[labels]+[m[0] for m in metrics]; lines=['% '+tag+'; deterministic fixture, not statistical estimates',r'\begin{tabular}{l'+'r'*len(metrics)+'}',r'\hline',' & '.join(esc(f) for f in fields)+r' \\',r'\hline']
        for r in data:lines.append(' & '.join([esc(r[labels])]+[format(float(r[f]),'.5g') if r[f] else '--' for f in fields[1:]])+r' \\')
        lines.extend([r'\hline',r'\end{tabular}']);filename=f'tables/{name}.tex';content[filename]='\n'.join(lines).encode();index.append((filename,source.relative_to(evidence).as_posix(),sha))
    if paper=='P2-C':
        for i,r in enumerate(rows(run/'index.csv'),1):
            source=(root/r['summary']).resolve();source.relative_to(evidence)
            if source.name!='summary.csv' or not (source.parent/'SUCCESS.txt').is_file():raise ValueError('Invalid linked evidence')
            copy_tree(source.parent); table_figure(f'E{i:02d}',source,'trial',[('delivered_W',r['experiment']+' — Delivered power (W)'),('loss_W',r['experiment']+' — Loss (W)')])
    else:
        # The existing E08/E09 trace audit preserves all algorithm labels and fixture names in CSV.
        source=run/'admission/pattern-audit.csv';content['datasets/pattern-audit.csv']=source.read_bytes();index.append(('datasets/pattern-audit.csv',source.relative_to(evidence).as_posix(),hashlib.sha256(source.read_bytes()).hexdigest()))
        source=run/'ledger/E06.csv';table_figure('E06',source,'requests',[('deliveredWh','Delivered energy (Wh)'),('seconds','Elapsed time (s)')])
    import io
    f=io.StringIO(newline='');w=csv.writer(f);w.writerow(['artifact','source','source_sha256']);w.writerows(index);content['evidence-index.csv']=f.getvalue().encode()
    content['README.md']=(f'# {paper} — {tag}\nSource: {rel.as_posix()}\nDeterministic suite preview; not scientific acceptance. No confidence intervals are inferred. Compare losses only at comparable delivery. Source traces and all known limitations are retained. P1-C E07 is local only and E08 provenance is pending.\n').encode()
    content['DEVELOPER.txt']='Developed by Prof. Dr. Bishnu Prasad Gautam\nDepartment of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan\nhttps://github.com/jygauchi3535/JyaPRaS-Sim\n'.encode('utf-8')
    content['manifest.json']=json.dumps({k:hashlib.sha256(v).hexdigest() for k,v in sorted(content.items())},indent=2).encode()
    out=root/'temp/manuscript-packages';out.mkdir(parents=True,exist_ok=True);z=out/f'JyaPRaS-{paper}-{tag}-suite-{datetime.now(timezone.utc):%Y%m%dT%H%M%S}-{uuid.uuid4().hex[:8]}.zip'
    with zipfile.ZipFile(z,'x',zipfile.ZIP_DEFLATED) as f:
        for k,v in sorted(content.items()):f.writestr(k,v)
    with zipfile.ZipFile(z) as f:
        if f.testzip() is not None:raise ValueError('Corrupt ZIP')
        manifest=json.loads(f.read('manifest.json'))
        if set(manifest)!=set(f.namelist())-{'manifest.json'} or any(hashlib.sha256(f.read(k)).hexdigest()!=v for k,v in manifest.items()):raise ValueError('Manifest mismatch')
    return z
if __name__=='__main__':
    if len(sys.argv)!=4:raise SystemExit('Usage: SuitePublication.py projectRoot runDirectory P1-C|P2-C')
    print(package(Path(sys.argv[1]),Path(sys.argv[2]),sys.argv[3]))
