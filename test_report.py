from pathlib import Path
import subprocess, tempfile, re,sqlite3
s=Path("Main.java").read_text()
parts='\n'.join(line for line in s.splitlines() if line.startswith((' String fmt(',' int type(',' String[] codes',' String[] money')))
parts+=s[s.index(' String totals('):s.index(' void home()')]
src='import java.math.*;import org.json.*;import java.util.*; public class Test{\n'+parts+'''
public static void main(String[] a){
Test t=new Test();List<JSONObject> rows=new ArrayList<>();
String[] kind={"receipt","visit","clearance","deposit","expense","receipt","receipt","receipt"};
int[] amounts={100,0,500,30,15,9,999,20};
for(int i=0;i<8;i++)rows.add(new JSONObject().put("date",i==7?"other":"day").put("kind",kind[i]).put("amount",""+amounts[i]).put("currency",i==5?"SAR":i==1?"":"YER").put("stage",i==6?-1:0));
String r=t.totals(rows,"day",true);System.out.println(r);
if(!r.contains("صافي الحركة 55")||!r.contains("صافي الحركة 9")||!r.contains("6 حركة")||!r.contains("1 متابعة")||r.contains("999"))throw new Error();
}}'''
with tempfile.TemporaryDirectory() as d:
 Path(d,'Test.java').write_text(src)
 subprocess.run(['java','-jar','/tmp/sdk/ecj.jar','-17','-cp','/tmp/sdk/json.jar','Test.java'],cwd=d,check=True)
 subprocess.run(['java','-cp','.:/tmp/sdk/json.jar','Test'],cwd=d,check=True)
 db=sqlite3.connect(d+'/db')
 for ddl in re.findall(r'db.execSQL\("(CREATE TABLE [^"]+)"',s):db.execute(ddl)
 with db:
  db.execute('insert into entries values(?,?,?,?)',('a','uuid',0,b'abc'))
  for i in range(17):db.execute('insert into pictures values(?,?,?,?)',('a','uuid',i,bytes(240000)))
 db.close()
 db=sqlite3.connect(d+'/db')
 assert db.execute("select sum(length(data)) from pictures where owner='a'").fetchone()==(4080000,)
 assert not db.execute("select * from entries where owner='b'").fetchall()
 db.execute("update entries set stage=45 where owner='a' and stage=0")
 assert db.execute('select stage from entries').fetchone()==(45,)
 print('SQLite persistence and isolation OK')
