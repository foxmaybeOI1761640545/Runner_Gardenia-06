import json,sqlite3,urllib.parse
db=sqlite3.connect("file:sample.sqlite?mode=ro",uri=True)
for i,j in db.execute('select id,tags from ways order by id'):
    tags=';'.join(k+'='+urllib.parse.quote(v) for k,v in json.loads(j).items() if k in ['highway','access','foot','bridge','tunnel','layer','area','foot:conditional','access:conditional','foot:forward','foot:backward','foot:forward:conditional','foot:backward:conditional','oneway:foot'])
    nodes=';'.join(','.join(map(str,node)) for node in db.execute('select n.id,n.lat,n.lon from way_nodes w join nodes n on n.id=w.node_id where w.way_id=? order by w.seq',(i,)))
    print(str(i),tags,nodes,sep='\t')
