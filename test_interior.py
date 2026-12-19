from pathlib import Path
import tempfile,subprocess
s=Path('Main.java').read_text()
def chunk(a,b):return s[s.index(a):s.index(b,s.index(a))]
parts='\n'.join(l for l in s.splitlines() if l.startswith((' String fmt(',' int type(',' String[] codes',' String digits(',' BigDecimal num(')))
src="""import java.util.*;import java.math.*;import org.json.*;
public class Test {
 List<JSONObject> sample=new ArrayList<>();List<JSONObject> rows(){return sample;}
 StringBuilder view=new StringBuilder();
 void second(){} Object body; int ink,teal,muted; static class Color{static int WHITE;}
 static class LinearLayout{} LinearLayout panel(int x){return null;}
 void label(String t,int a,int b){view.append(t+";");}
 void metric(String k,String v,int c){view.append(k+"="+v+";");}
 void action(String t,boolean b,Runnable r){}
 void records(String d,boolean b){}
"""+parts+"""
 void report(String day){
"""+chunk(' List<JSONObject> data=rows();int count=0',' void history()')+"""
 public static void main(String[] args)throws Exception{
 Test t=new Test();
 String[] values={"100","0","500","30","15","5","9","200","777"};
 for(int j=0;j<values.length;j++)t.sample.add(new JSONObject().put("date",j==7?"prev":"now").put("stage",j==8?-1:0).put("kind",t.codes[j%6]).put("currency",j==6?"SAR":"YER").put("pending",j==0?"10":"0").put("amount",values[j]));
 t.report("now");String result=t.view.toString();System.out.println(result);
 if(!result.contains("الحركات  7")||!result.contains("التحصيل الفعلي=95")||!result.contains("50;")||!result.contains("التحصيل الفعلي=9;")||result.contains("777"))throw new Error();
 if(!t.clean("أحمد ١٬٢٣٤").equals("احمد 1234"))throw new Error();
 System.out.println("PASS");
 }}
"""
with tempfile.TemporaryDirectory() as d:
 Path(d,'Test.java').write_text(src)
 subprocess.run(['java','-jar','/tmp/sdk/ecj.jar','-17','-cp','/tmp/sdk/json.jar','Test.java'],cwd=d,check=True)
 subprocess.run(['java','-cp','.:/tmp/sdk/json.jar','Test'],cwd=d,check=True)
