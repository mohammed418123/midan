"""Private review queue. Configure HTTPS + login rate limiting before deployment."""
import os, json, sqlite3, secrets, re, base64, io, time, hashlib
from datetime import date, datetime
from zoneinfo import ZoneInfo
from decimal import Decimal
from uuid import UUID
from flask import Flask, request, abort
from werkzeug.security import check_password_hash
import requests
from PIL import Image

app=Flask(__name__)
app.config["MAX_CONTENT_LENGTH"]=4500000
DB=os.getenv("FIELD_DB","review.sqlite")
def accounts():
    with open(os.environ["FIELD_USERS"]) as f:
        return json.load(f)

def query(model,domain,fields):
    url=os.environ["ODOO_URL"]
    if not re.fullmatch(r'https://[a-z0-9-]+\.odoo\.com',url): abort(503)
    rows=[]
    while True:
        res=requests.post(url+"/json/2/"+model+"/search_read",
            headers={"Authorization":"Bearer "+os.environ["ODOO_KEY"]},
            json=dict(domain=domain,fields=fields,limit=500,offset=len(rows),order="id",
                      context={"allowed_company_ids":[1],"lang":"ar_001"}),timeout=15,allow_redirects=False)
        if res.status_code!=200: abort(503)
        chunk=res.json()
        rows.extend(chunk)
        if len(chunk)<500:return rows

def db():
    con=sqlite3.connect(DB)
    con.executescript("""
    create table if not exists sessions(hash text primary key, login text, emp integer, expires real);
    create table if not exists drafts(emp integer, uuid text, fingerprint text, journal integer, data text, unique(emp,uuid),unique(emp,fingerprint));
    """)
    return con

def customers():
    return [('active','=',True),('customer_rank','>',0),'|',('company_id','=',False),('company_id','=',1)]

@app.post('/login')
def login():
    data=request.get_json()
    name=data.get("login","")
    user=accounts().get(name)
    if not user or not check_password_hash(user["hash"],data.get("password","")):abort(401)
    emp=user["employee"]
    employee=query("hr.employee",[("id","=",emp),("active","=",True),("company_id","=",1)],["name"])
    if not employee:abort(403)
    partners=query("res.partner",customers(),["name"])
    token=secrets.token_hex(32)
    with db() as c:
        c.execute("delete from sessions where expires<=?",(time.time(),))
        c.execute("insert into sessions values(?,?,?,?)",(hashlib.sha256(token.encode()).hexdigest(),name,emp,time.time()+86400))
    return dict(token=token,id=emp,name=employee[0]["name"],customers=[[p["id"],p["name"]] for p in partners])

@app.post('/draft')
def draft():
    token=request.headers.get("Authorization","").removeprefix("Bearer ")
    with db() as c:
        row=c.execute("select login,emp from sessions where hash=? and expires>?",(hashlib.sha256(token.encode()).hexdigest(),time.time())).fetchone()
        if not row:abort(401)
        login,emp=row
        u=accounts().get(login)
        if not u or emp!=u["employee"]:abort(403)
        d=request.get_json()
        if not isinstance(d,dict) or set(d)!=set("uuid date kind partner customer amount currency ref note photo result".split()):abort(400)
        if type(d["partner"])!=int or any(type(v)!=str for k,v in d.items() if k!="partner"):abort(400)
        try:
            uid=str(UUID(d["uuid"]))
            if date.fromisoformat(d["date"])>datetime.now(ZoneInfo("Asia/Aden")).date():abort(400)
        except ValueError:abort(400)
        raw=json.dumps(d,ensure_ascii=False,sort_keys=True)
        old=c.execute("select data from drafts where emp=? and uuid=?",(emp,uid)).fetchone()
        if old:
            if old[0]!=raw:abort(409)
            return dict(stored=True,uuid=uid)
        k=d["kind"]
        if k not in ("receipt","visit","expense","deposit","clearance"):abort(400)
        if k in ("receipt","deposit","expense") and not d["ref"].strip():abort(400)
        if len(d["ref"])>80 or len(d["note"])>1000 or (k=="expense" and not d["note"].strip()):abort(400)
        if k in ("clearance","deposit","expense") and not d["photo"]:abort(400)
        if d["photo"]:
            try:
                buf=base64.b64decode(d["photo"],validate=True)
                with Image.open(io.BytesIO(buf)) as im:
                    if im.format!="JPEG" or max(im.size)>1801:abort(400)
                    im.verify()
            except (ValueError,OSError,Image.DecompressionBombError):abort(400)
        journal=None
        if k!="visit":
            journal=u["journals"].get(d["currency"])
            if not journal or not re.fullmatch(r"[0-9]{1,12}(\.[0-9]{1,2})?",d["amount"]) or Decimal(d["amount"])<=0:abort(400)
        elif d["result"] not in ("payment_promise","no_answer","statement_request","account_objection","needs_visit"):abort(400)
        if k in ("receipt","visit") and not query("res.partner",customers()+[("id","=",d["partner"])],["id"]):abort(403)
        fingerprint=str(journal)+":"+d["ref"].strip() if k=="receipt" else None
        try:c.execute("insert into drafts values(?,?,?,?,?)",(emp,uid,fingerprint,journal,raw))
        except sqlite3.IntegrityError:abort(409)
    return dict(stored=True,uuid=uid)
