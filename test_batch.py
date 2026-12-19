from pathlib import Path
import subprocess,tempfile
s=Path("Main.java").read_text()
def section(a,b):return s[s.index(a):s.index(b,s.index(a))]
methods='\n'.join(l for l in s.splitlines() if l.startswith((' String fmt(',' int type(',' String[] codes',' String[] money',' String digits(',' String[] keys',' BigDecimal num(')))
methods+=section(' String totals(',' void home()')+section(' Map<String,BigDecimal> remaining(',' void form(')
test="""import java.util.*;import java.math.*;import org.json.*;
public class Test{
 int teal=1;String photo="";static class View{String v="";int i=0;int length(){return v.length();}String getText(){return v;}void setText(String t){v=t;}void setVisibility(int n){}int getSelectedItemPosition(){return i;}}
 class Line{boolean over;View heading=new View(),amount=new View(),hold=new View(),reason=new View(),actual=new View(),note=new View();
 String name="A",ref; String customer(){return name;}String reference(){return ref;}}
 View day=new View(),total=new View();Map<String,Integer> customers=new HashMap<>();List<Line> lines=new ArrayList<>();List<JSONObject> saved=new ArrayList<>();boolean settlement;String cur(){return "YER";}
"""+methods+section(' List<JSONObject> eligible(',' void refresh()')+section(' List<JSONObject> calculate(',' void commit()')+"""
 void rejected()throws Exception{try{calculate(true);throw new Error("accepted");}catch(IllegalArgumentException correct){}}
 void run()throws Exception{
 customers.put("A",1);customers.put("B",2);day.v="2026-12-20";
 for(int i=0;i<12;i++){Line l=new Line();l.ref=""+(100+i);l.name=i%2==0?"A":"B";l.amount.v="١٠٠";l.hold.v=i==0?"100":"30";l.reason.i=1;lines.add(l);}
 lines.get(1).ref="100";rejected();lines.get(1).ref="101";lines.get(1).hold.v="110";rejected();lines.get(1).hold.v="30";lines.get(1).reason.i=0;rejected();lines.get(1).reason.i=2;
 saved.addAll(calculate(true));if(saved.size()!=12)throw new Error();
 lines.clear();settlement=true;Line l=new Line();lines.add(l);l.ref="";l.amount.v="120";Line b=new Line();lines.add(b);b.name="B";b.ref="101";b.amount.v="25";
 for(JSONObject j:saved)j.put("stage",0);Collections.reverse(saved);
 List<JSONObject> deposits=calculate(true);if(deposits.get(0).getJSONArray("allocations").length()!=2)throw new Error();
 for(JSONObject j:deposits)j.put("stage",0);saved.addAll(deposits);
 b.amount.v="6";rejected();b.amount.v="5";l.ref="102";l.amount.v="10";calculate(true);
 String report=totals(saved,day.v,true);System.out.println(report);if(!report.contains("صافي الحركة 915"))throw new Error();
 System.out.println("PASS");
 }
 public static void main(String[]args)throws Exception{new Test().run();}
}"""
with tempfile.TemporaryDirectory() as d:
 Path(d,'Test.java').write_text(test)
 subprocess.run(['java','-jar','/tmp/sdk/ecj.jar','-17','-cp','/tmp/sdk/json.jar','Test.java'],cwd=d,check=True)
 subprocess.run(['java','-cp','.:/tmp/sdk/json.jar','Test'],cwd=d,check=True)
