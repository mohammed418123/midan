from pathlib import Path
import tempfile,subprocess
s=Path('Main.java').read_text()
m=s[s.index(' static boolean splitAt'):s.index(' class Adaptive')]
src='public class Screen{'+m+'''
public static void main(String[] args){
 int[][] cases={{280,440},{320,568},{336,720},{360,800},{412,915},{720,336},{800,360},{600,960},{1024,768},{1280,800}};
 for(int[] p:cases)for(float f:new float[]{1f,1.3f,1.6f}){
 int width=p[0]-24;
 boolean split=splitAt(width,f); int grid=split?(int)((width-14)*.56):width;
 int cols=gridAt(grid,f);int cell=(grid-7*(cols-1))/cols;
 if(cell<90||split&&grid<290||p[0]<420&&split||p[0]>=720&&f==1&&!split)throw new Error();
 if(f==1)System.out.println(p[0]+"x"+p[1]+" panes="+(split?2:1)+" grid="+cols+" cell="+cell);
 }
 if(!splitAt(558,1)||splitAt(557,1))throw new Error();
}}'''
with tempfile.TemporaryDirectory() as d:
 Path(d,'Screen.java').write_text(src)
 subprocess.run(['java','-jar','/tmp/sdk/ecj.jar','-17','Screen.java'],cwd=d,check=True)
 subprocess.run(['java','-cp','.','Screen'],cwd=d,check=True)
