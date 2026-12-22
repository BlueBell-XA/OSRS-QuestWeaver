import json,sys,collections
route_path, guides_path, out_path = sys.argv[1:4]
d=json.loads(open(route_path,encoding='utf8').read()); g=json.load(open(guides_path,encoding='utf8'))
def point(p):
    if not p: return None
    return [p[0],p[1],p[2] if len(p)>2 else 0]
def dist(a,b): return max(abs(a[0]-b[0]),abs(a[1]-b[1])) if a[2]==b[2] else 10**6
stats=collections.Counter()
for lane in d['lanes']:
    q=lane['quest']
    if q not in g: continue
    st=lane['stops']; lasts=sorted({s.get('last',1000) for s in st}|{-1})
    for i,s in enumerate(st):
        stats['steps']+=1
        hidden = i+1<len(st) and st[i+1].get('last')==s.get('last') and not s.get('done')
        if hidden: stats['hidden']+=1
        last=s.get('last',1000); prev=max([x for x in lasts if x<last],default=-1)
        here=point(s.get('at') or (s['path'][-1] if s.get('path') else None))
        if here is None: continue
        best=None
        for b,block in enumerate(g[q]):
            overlap=any(prev<v<=last for v in block['stages'])
            for k,p in enumerate(block['parts']):
                at=point(p.get('at'))
                if at is None or dist(at,here)>12: continue
                # Prefer the latest guide stage within the step's own stages; otherwise the earliest after them. Then the last part there.
                key=(0, -max(block['stages']), -k) if overlap else (1, min(block['stages']), -k)
                if best is None or key<best[0]: best=(key,b,k)
        if best:
            s['guide']=[best[1],best[2]]; stats['linked']+=1
            if hidden: stats['hidden linked']+=1
d['guides']=g
print(dict(stats))
def rows(items): return ',\n'.join(json.dumps(x,ensure_ascii=False,separators=(',',':')) for x in items)
text='{\n"regions":'+json.dumps(d['regions'])+',\n"links":[\n'+rows(d['links'])+'\n],\n"quests":[\n'+rows(d['quests'])+'\n],\n"guides":'+json.dumps(g,ensure_ascii=False,separators=(',',':'))+',\n"lanes":[\n'
text+=',\n'.join('{"quest":'+json.dumps(l['quest'])+',"stops":[\n'+rows(l['stops'])+']}' for l in d['lanes'])+'\n]\n}\n'
open(out_path,'w',encoding='utf8',newline='\n').write(text)
