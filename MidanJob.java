package ye.field.midan;
import android.app.job.*;
// مزامنة دورية في الخلفية حتى والتطبيق مقفول: ترسل الحركات المعلقة وتحدّث العملاء وأرصدتهم
public class MidanJob extends JobService{
 public boolean onStartJob(JobParameters params){
  final Main m;
  try{m=new Main();}catch(Throwable e){return false;} // يُنشأ على الخيط الرئيسي
  new Thread(()->{try{if(m.prepareBackground(getApplicationContext()))m.pushAll();}catch(Throwable e){}jobFinished(params,false);}).start();
  return true;}
 public boolean onStopJob(JobParameters params){return true;}
}
