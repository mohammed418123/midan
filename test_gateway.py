import gateway as g, tempfile, uuid, base64, io, sqlite3
from werkzeug.security import generate_password_hash
from PIL import Image
tmp=tempfile.TemporaryDirectory()
g.DB=tmp.name+'/test.db'
users={'test':{'employee':10,'hash':generate_password_hash('demo'),'journals':{'YER':61,'SAR':84,'USD':83}}}
g.accounts=lambda:users
g.query=lambda m,d,f:[dict(id=10,name='تجربة')] if m=='hr.employee' else [dict(id=1,name='عميل')] if ('id','=',9) not in d else []
c=g.app.test_client()
assert c.post('/login',json=dict(login='other',password='demo')).status_code==401
s=c.post('/login',json=dict(login='test',password='demo')).json
h={'Authorization':'Bearer '+s['token']}
d=dict(uuid=str(uuid.uuid4()),kind='receipt',date='2026-01-01',partner=1,customer='عميل',amount='1500',currency='YER',ref='100',note='تجربة',photo='',result='')
def send(code,**changes):
    r=c.post('/draft',headers=h,json={**d,**changes})
    assert r.status_code==code,(r.status_code,code)
assert c.post('/draft',json=d).status_code==401
send(200);send(200);send(409,amount='1')
d['uuid']=str(uuid.uuid4())
send(409);send(403,partner=9);send(400,amount='-1');send(400,currency='EUR');send(400,kind='deposit')
pic=io.BytesIO();Image.new('RGB',(100,100)).save(pic,'JPEG')
for kind in ('clearance','expense','deposit','visit'):
    send(200,uuid=str(uuid.uuid4()),kind=kind,photo=base64.b64encode(pic.getvalue()).decode(),result='no_answer')
with sqlite3.connect(g.DB) as db:
    assert db.execute('select count(*) from drafts').fetchone()==(5,)
    assert db.execute('select journal from drafts where uuid is not null order by rowid limit 1').fetchone()==(61,)
users.clear();send(403)
print('PASS: authentication, revocation, currency, cross-company, receipts, idempotence, 5 types, attachments')
