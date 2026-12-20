package ye.field.midan;
import android.app.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.content.*;
import android.widget.*;
import android.view.*;
import android.text.*;
import android.security.keystore.*;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.math.*;
import org.json.*;
public class Main extends Activity {
 static final String API="https://gmbqieuyuptnxlddyaer.supabase.co/functions/v1/midan-gateway"; // بوابة ميدان إلى أودو التجريبي
 static final String REL="https://github.com/mohammed418123/midan/releases/"; // التحديثات من إصدارات جيت هاب
 boolean demo=API.isEmpty(),busy,checked;
 int run;String runDay,runLast="",keepDay; // إدخال متتابع: عدد السندات المحفوظة في هذه الجلسة
 int ink=0xff153549,teal=0xff00695e,muted=0xff476274;
 LinearLayout body; JSONObject session; SecretKey key;
 String[] types={"سند تحصيل","متابعة ميدانية","إخلاء يومي","سند إيداع","مصروف","توريد معلّق"};
 String[] codes={"receipt","visit","clearance","deposit","expense","pending_deposit"};
 String[] money={"YER","SAR","USD"};
 String photo=""; TextView hint; ImageView preview; int page;
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 LinearLayout root,foot; ScrollView scroll;
 GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
 Drawable glyph(int index,int color){
 Drawable icon=getDrawable(getResources().getIdentifier("mark"+index,"drawable",getPackageName())).mutate();icon.setTint(color);return icon;}
 Button small(String name,int ic,boolean selected,Runnable go){
 Button b=new Button(this);b.setStateListAnimator(null);b.setElevation(0);b.setText(name);b.setTextSize(13);b.setAllCaps(false);b.setTextColor(selected?teal:muted);b.setPadding(dp(2),dp(8),dp(2),dp(8));b.setMinimumWidth(0);b.setMinWidth(0);b.setMinHeight(dp(48));b.setGravity(Gravity.CENTER);
 b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x22008076),shape(selected?0xffdcf5ef:Color.WHITE,12),null));
 if(ic>=0)b.setCompoundDrawablesWithIntrinsicBounds(null,glyph(ic,selected?teal:muted),null,null);
 b.setOnClickListener(v->{if(!busy)go.run();});return b;}
 void nav(int selected){
 LinearLayout n=new LinearLayout(this);foot.addView(n);
 String[] names={"اليوم","السجل","التقارير","المعلّقات"};
 Runnable[] go={()->home(),()->history(),()->report(today()),()->pendingView()};
 for(int i=0;i<4;i++)n.addView(small(names[i],i,i==selected,go[i]),new LinearLayout.LayoutParams(0,-2,1));}
 static boolean splitAt(int width,float scale){return width>=Math.round(558*Math.max(1f,scale/1.12f));}
 static int gridAt(int width,float scale){return width>=Math.round(295*Math.max(1f,scale))?3:2;}
 class Adaptive extends LinearLayout{
 int threshold;boolean horizontal;
 Adaptive(int threshold){super(Main.this);this.threshold=threshold;setOrientation(VERTICAL);setGravity(Gravity.TOP);}
 protected void onMeasure(int w,int h){
 int width=MeasureSpec.getSize(w)-getPaddingLeft()-getPaddingRight();
 float scale=getResources().getConfiguration().fontScale;
 horizontal=getChildCount()==2&&(threshold==0?splitAt((int)(width/getResources().getDisplayMetrics().density),scale):width>=dp(Math.round(threshold*Math.max(1f,scale/1.15f))));
 int direction=horizontal?HORIZONTAL:VERTICAL;if(getOrientation()!=direction)setOrientation(direction);
 for(int i=0;i<getChildCount();i++){LayoutParams p=(LayoutParams)getChildAt(i).getLayoutParams();p.width=horizontal?0:-1;p.weight=horizontal?(threshold==0?(i==0?0.44f:0.56f):1):0;p.rightMargin=horizontal&&i==1?dp(threshold==0?14:8):0;}
 super.onMeasure(w,h);
 }
 }
 Adaptive panes;
 LinearLayout grid(){LinearLayout r=add(new LinearLayout(this));r.setOrientation(0);r.setBaselineAligned(false);return r;}
 LinearLayout cell(LinearLayout row,float weight){LinearLayout c=new LinearLayout(this);c.setOrientation(1);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,weight);if(row.getChildCount()>0)lp.setMarginStart(dp(8));row.addView(c,lp);return c;}
 TextView mini(String s){TextView t=label(s,12,muted);t.setTypeface(Typeface.DEFAULT_BOLD);((LinearLayout.LayoutParams)t.getLayoutParams()).topMargin=dp(8);return t;}
 <T extends TextView>T compact(T v){v.setMinHeight(dp(44));v.setMinimumHeight(dp(44));v.setPadding(dp(10),dp(4),dp(10),dp(4));((LinearLayout.LayoutParams)v.getLayoutParams()).topMargin=dp(3);return v;}
 LinearLayout column(Adaptive a){LinearLayout box=new LinearLayout(this);box.setOrientation(1);a.addView(box,new LinearLayout.LayoutParams(-1,-2));return box;}
 void second(){body=column(panes);}
 class QuickGrid extends ViewGroup{
 int cols,cell,rowHeight;
 QuickGrid(){super(Main.this);}
 protected void onMeasure(int w,int h){int width=MeasureSpec.getSize(w);cols=gridAt((int)(width/getResources().getDisplayMetrics().density),getResources().getConfiguration().fontScale);
 cell=(width-dp(7)*(cols-1))/cols;rowHeight=dp(64);
 for(int i=0;i<getChildCount();i++){View b=getChildAt(i);b.measure(MeasureSpec.makeMeasureSpec(cell,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));rowHeight=Math.max(rowHeight,b.getMeasuredHeight());}
 int lines=(getChildCount()+cols-1)/cols;setMeasuredDimension(width,lines*rowHeight+(lines-1)*dp(7));}
 protected void onLayout(boolean changed,int l,int t,int r,int b){for(int i=0;i<getChildCount();i++){int x=getWidth()-cell-(i%cols)*(cell+dp(7)),y=i/cols*(rowHeight+dp(7));getChildAt(i).layout(x,y,x+cell,y+rowHeight);}}
 }
 void pickCustomer(AutoCompleteTextView field,Collection<String> values,Runnable after){
 field.dismissDropDown();LinearLayout box=new LinearLayout(this);box.setLayoutDirection(1);box.setOrientation(1);box.setPadding(dp(14),dp(8),dp(14),dp(4));
 EditText query=new EditText(this);style(query,Color.WHITE,ink);query.setSingleLine();query.setHint("ابحث بالاسم أو الرقم");box.addView(query,new LinearLayout.LayoutParams(-1,-2));
 TextView empty=new TextView(this);empty.setText("لا يوجد عميل مطابق");empty.setGravity(Gravity.CENTER);empty.setPadding(0,dp(10),0,dp(10));box.addView(empty);
 ListView list=new ListView(this);box.addView(list,new LinearLayout.LayoutParams(-1,-2));
 ArrayList<String> shown=new ArrayList<>();ArrayAdapter<String> adapter=new ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,shown){public View getView(int i,View c,ViewGroup g){TextView t=(TextView)super.getView(i,c,g);String key=shown.get(i),bal=balance(idOf(key));
  SpannableString sp=new SpannableString(bal.isEmpty()?key:key+"\n"+bal);if(!bal.isEmpty()){sp.setSpan(new android.text.style.RelativeSizeSpan(0.8f),key.length()+1,sp.length(),0);sp.setSpan(new android.text.style.ForegroundColorSpan(teal),key.length()+1,sp.length(),0);}t.setText(sp);t.setGravity(Gravity.RIGHT);return t;}};list.setAdapter(adapter);
 Runnable update=()->{String q=clean(query.getText().toString());shown.clear();for(String name:values)if(clean(name).contains(q))shown.add(name);empty.setVisibility(shown.isEmpty()?0:8);adapter.notifyDataSetChanged();};update.run();
 query.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}public void afterTextChanged(Editable e){update.run();}});
 AlertDialog dialog=new AlertDialog.Builder(this).setView(box).setNegativeButton("إلغاء",null).create();
 list.setOnItemClickListener((p,v,i,id)->{field.setText(shown.get(i),false);field.setError(null);dialog.dismiss();field.post(after);});
 dialog.show();dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
 }
 void start(String title){
 returnTo=null;
 if(page==0)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
 else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
 if(body!=null)((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(body.getWindowToken(),0);
 root=new LinearLayout(this);root.setLayoutDirection(1);root.setOrientation(1);root.setBackgroundColor(0xfff3f6fa);
 root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
 LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(dp(10),dp(4),dp(10),dp(4));bar.setBackgroundColor(Color.WHITE);root.addView(bar);
 if(page>1){Button back=small("",7,false,()->onBackPressed());back.setContentDescription("رجوع");bar.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));}
 TextView h=new TextView(this);h.setText(title);h.setTextColor(ink);h.setTypeface(Typeface.DEFAULT_BOLD);h.setTextSize(20);h.setPadding(dp(6),dp(7),dp(6),dp(7));h.setGravity(Gravity.RIGHT);bar.addView(h,new LinearLayout.LayoutParams(0,-2,1));
 if(page==1)bar.addView(small("التحديثات",-1,false,()->remote(true)));
 root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob)->{
 int hgt=b-t-v.getPaddingBottom()-v.getPaddingTop();
 boolean compact=hgt<dp(245);
 bar.setVisibility(compact&&page==3?View.GONE:View.VISIBLE);
 if(v==root&&page==3&&foot!=null&&foot.getChildCount()==2)foot.getChildAt(0).setVisibility(compact?View.GONE:View.VISIBLE);
 });
 scroll=new ScrollView(this);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
 panes=new Adaptive(0);panes.setPadding(dp(12),dp(3),dp(12),dp(12));body=column(panes);body.setFocusableInTouchMode(true);scroll.addView(panes);
 foot=page==3?new Adaptive(0):new LinearLayout(this);foot.setOrientation(1);foot.setElevation(dp(7));foot.setPadding(dp(9),dp(5),dp(9),dp(6));foot.setBackgroundColor(Color.WHITE);root.addView(foot);setContentView(root);
 if(page==1)nav(0);else if(page==2)nav(title.contains("تقرير")?2:title.contains("معلّقات")?3:1);
 }
 int chosen;
 void dashboard(List<JSONObject> all,int pending){
 label(session.optString("name")+"    •    "+today(),14,muted);
 LinearLayout main=body,card=add(new LinearLayout(this));card.setOrientation(1);card.setPadding(dp(13),dp(2),dp(13),dp(10));
 GradientDrawable paint=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff102e44,0xff075f61});paint.setCornerRadius(dp(22));card.setBackground(paint);body=card;
 label("التحصيل الفعلي اليوم",15,0xffbcece1);TextView value=label("",25,Color.WHITE);
 TextView breakdown=label("",13,0xffe6f6f6);LinearLayout selector=add(new LinearLayout(this));
 Button[] tabs=new Button[3];
 Runnable redraw=()->{
 BigDecimal[] sums=new BigDecimal[6];Arrays.fill(sums,BigDecimal.ZERO);BigDecimal hold=BigDecimal.ZERO;
 for(JSONObject a:all)if(a.optInt("stage")>=0&&today().equals(a.optString("date"))&&money[chosen].equals(a.optString("currency"))&&type(a)!=1){int k=type(a);sums[k]=sums[k].add(num(a.optString("amount")));if(k==0)hold=hold.add(num(a.optString("pending")));}
 value.setText(fmt(sums[0].subtract(hold).add(sums[5]))+"  "+money[chosen]);breakdown.setText("إيداع  "+fmt(sums[3])+"     •     مصروف  "+fmt(sums[4])+"     •     معلّق  "+fmt(hold));
 for(int j=0;j<3;j++){tabs[j].setBackground(shape(j==chosen?0xffb6f6df:0x18ffffff,11));tabs[j].setTextColor(j==chosen?ink:Color.WHITE);tabs[j].setSelected(j==chosen);}
 };
 String[] names={"يمني","سعودي","دولار"};for(int i=0;i<3;i++){final int j=i;tabs[i]=small(names[i],-1,false,()->{chosen=j;redraw.run();});LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);if(i>0)p.rightMargin=dp(5);selector.addView(tabs[i],p);}redraw.run();body=main;
 Button snap=action("📷   رفع صور التحصيل والإخلاء",true,()->photoUpload());
 Button fund=action("صندوق التحصيل: "+fundName("YER")+"   ▾",false,()->chooseFund());fund.setTextSize(13);snap.setTextSize(18);snap.setMinHeight(dp(64));
 Button syncBtn=action("مزامنة أودو    •    "+pending+" بانتظار الإرسال",false,()->sync());syncBtn.setTextColor(teal);syncBtn.setCompoundDrawablesWithIntrinsicBounds(null,null,glyph(6,teal),null);syncBtn.setCompoundDrawablePadding(dp(9));
 {String st=syncText.startsWith("الحفظ على الجهاز")?getSharedPreferences("odoo",0).getString("status",syncText):syncText;int w=pending();label(st+(w>0?"\nبانتظار الإرسال: "+w:"")+(syncedAgo().isEmpty()?"":"\nآخر تحديث من النظام "+syncedAgo()),13,muted);}
 second();label("تسجيل حركة",16,ink);
 String[] captions={"تحصيل","متابعة","توريد معلّق","إيداع","مصروف","إخلاء يومي"};
 int[] icons={5,8,3,9,4,1};
 Runnable[] acts={()->new Batch(false,true),()->form(1),()->new Batch(true),()->form(3),()->form(4),()->form(2)};
 QuickGrid grid=add(new QuickGrid());
 for(int i=0;i<6;i++){Button b=small(captions[i],icons[i],i==0,acts[i]);b.setTypeface(Typeface.DEFAULT_BOLD);b.setCompoundDrawablePadding(dp(4));grid.addView(b);}
 action("تحصيل جماعي",false,()->new Batch(false));action("كشف حساب عميل",false,()->chooseStatement());
 label("ميدان "+version()+"  •  "+session.optString("url").replace("https://",""),13,muted);
 action("تسجيل الخروج",false,()->new AlertDialog.Builder(this).setTitle("تسجيل الخروج؟").setMessage("ستحتاج إلى إدخال اسم المستخدم والمفتاح مرة أخرى. تبقى حركاتك على الهاتف.").setPositiveButton("خروج",(d,w)->{if(file("session").delete()){chosen=0;login();}else toast("تعذّر الخروج");}).setNegativeButton("إلغاء",null).show());
 }
 <T extends View>T add(T v){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(6);body.addView(v,p);return v;}
 void style(TextView v,int bg,int fg){GradientDrawable d=new GradientDrawable();d.setColor(bg);d.setCornerRadius(dp(13));if(v instanceof EditText){
 android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
 GradientDrawable focus=shape(0xfff1fffa,12);focus.setStroke(dp(2),teal);d.setStroke(dp(1),0xffd5dfe7);
 states.addState(new int[]{android.R.attr.state_focused},focus);states.addState(new int[0],d);v.setBackground(states);v.setHintTextColor(muted);
 }else if(v instanceof Button)v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x2264bda7),d,null));else v.setBackground(d);v.setPadding(dp(10),dp(8),dp(10),dp(8));if(v instanceof EditText)v.setMinHeight(dp(48));v.setTextColor(fg);v.setTextSize(15);v.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);}
 TextView label(String s,int n,int c){TextView t=add(new TextView(this));t.setText(s);t.setTextSize(n);t.setTextColor(c);t.setGravity(Gravity.RIGHT);if(n>19)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 Button action(String s,boolean strong,Runnable r){Button b=add(new Button(this));style(b,strong?teal:Color.WHITE,strong?Color.WHITE:ink);b.setStateListAnimator(null);b.setElevation(0);b.setText(s);b.setMinHeight(dp(50));if(strong){b.setGravity(Gravity.CENTER);b.setTypeface(Typeface.DEFAULT_BOLD);}b.setAllCaps(false);b.setOnClickListener(v->{if(!busy)r.run();});return b;}
 EditText input(String s){EditText e=add(new EditText(this));style(e,Color.WHITE,ink);e.setHint(s);e.setHintTextColor(muted);e.setSingleLine();return e;}
 Spinner choices(String[] a){Spinner s=add(new Spinner(this,Spinner.MODE_DIALOG));s.setPrompt(a.length==3?"اختيار العملة":a[0].equals("وعد بالسداد")?"نتيجة المتابعة":a[0]);s.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,a));s.setMinimumHeight(dp(50));GradientDrawable box=shape(0xfff6f9fb,12);box.setStroke(dp(1),0xffd3dfe7);s.setBackground(box);return s;}
 public void onCreate(Bundle b){super.onCreate(b);if(Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(false);getWindow().setSoftInputMode(16);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);getWindow().setStatusBarColor(ink);
 try{openDb();loadKey();
 watchNetwork();
 if(file("session").exists()){session=read("session");if(session.getBoolean("demo")==demo&&active()&&"odoo".equals(session.optString("environment"))){scheduleBackground();home();return;}}login();
 }catch(Exception e){start("تعذّر فتح التخزين الآمن");label("احتفظ ببيانات التطبيق وراجع المسؤول",16,ink);}}
 boolean active(){return session!=null&&session.optLong("until")>System.currentTimeMillis();}
 File file(String name){return new File(getFilesDir(),name);}
 void save(String name,JSONObject value)throws Exception{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(1,key);File tmp=file(name+".tmp");try(FileOutputStream out=new FileOutputStream(tmp)){out.write(c.getIV());out.write(c.doFinal(value.toString().getBytes("UTF-8")));out.getFD().sync();}if(!tmp.renameTo(file(name)))throw new IOException();}
 JSONObject read(String name)throws Exception{File f=file(name);byte[] data=new byte[(int)f.length()];try(DataInputStream in=new DataInputStream(new FileInputStream(f))){in.readFully(data);}Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(2,key,new GCMParameterSpec(128,data,0,12));return new JSONObject(new String(c.doFinal(data,12,data.length-12),"UTF-8"));}
 String prefix(){return (demo?"demo":"user")+session.optInt("id")+"_";}
 List<String> queue(){List<String> result=new ArrayList<>();for(String f:fileList())if(f.startsWith(prefix())&&f.endsWith(".bin"))result.add(f);return result;}
 JSONObject post(String path,JSONObject data,String token)throws Exception{
 if(!API.startsWith("https://"))throw new IOException();HttpURLConnection h=(HttpURLConnection)new URL(API).openConnection();try{h.setInstanceFollowRedirects(false);h.setConnectTimeout(10000);h.setReadTimeout(30000);h.setDoOutput(true);h.setRequestProperty("Content-Type","application/json");data=new JSONObject().put("ticket",token).put("op",path.substring(1)).put("body",data);
 try(OutputStream out=h.getOutputStream()){out.write(data.toString().getBytes("UTF-8"));}if(h.getResponseCode()!=200)throw new IOException();
 try(Scanner s=new Scanner(h.getInputStream(),"UTF-8")){return new JSONObject(s.useDelimiter("\\A").next());}}finally{h.disconnect();}}
 // مزامنة تلقائية: كل حركة تُحفظ أولًا على الهاتف، وتُرسل وحدها عند رجوع الإنترنت
 boolean autoTried;
 int pending(){if(session==null)return 0;try(android.database.Cursor c=db.rawQuery("SELECT COUNT(*) FROM entries WHERE owner=? AND stage=0",new String[]{prefix()})){return c.moveToFirst()?c.getInt(0):0;}catch(Exception e){return 0;}}
 void autoSync(){if(autoTried||busy||!active()||page!=1||pending()==0)return;autoTried=true;toast("رجع الإنترنت • جارٍ إرسال "+pending()+" حركة");sync();}
 void watchNetwork(){try{android.net.ConnectivityManager cm=(android.net.ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
 cm.registerDefaultNetworkCallback(new android.net.ConnectivityManager.NetworkCallback(){
  public void onAvailable(android.net.Network n){runOnUiThread(()->{autoTried=false;if(root!=null)root.postDelayed(()->autoSync(),4000);});}
  public void onLost(android.net.Network n){runOnUiThread(()->{if(active()&&!busy&&page==1){syncText="بدون إنترنت • الحركات تُحفظ على الهاتف وتُرسل عند رجوع الاتصال";home();}});}});}catch(Exception e){}}
 void login(){page=0;session=null;start("الدخول إلى ميدان");
 SharedPreferences pref=getSharedPreferences("odoo",0);
 label("أدخل بيانات حسابك في أودو مرة واحدة. بعدها تحفظ وتزامن بدون إعادة إدخال.",16,muted);
 field("رابط أودو");EditText url=input("https://اسم-القاعدة.odoo.com");url.setText(pref.getString("url",""));url.setTextDirection(View.TEXT_DIRECTION_LTR);url.setInputType(17);
 field("اسم المستخدم");EditText user=input("البريد أو اسم الدخول");user.setText(pref.getString("login",""));user.setTextDirection(View.TEXT_DIRECTION_LTR);user.setInputType(33);
 field("مفتاح API");EditText k=input("المفتاح من إعدادات حسابك في أودو");k.setTextDirection(View.TEXT_DIRECTION_LTR);k.setInputType(129);
 label("المفتاح من: صورتك في أودو ← التفضيلات ← أمان الحساب ← مفتاح API جديد",13,muted);
 action("دخول",true,()->{if(url.length()==0||user.length()==0||k.length()==0){toast("أكمل البيانات الثلاث");return;}connect(url.getText().toString(),user.getText().toString(),k.getText().toString());});
 }
 static String q(String v){return JSONObject.quote(v);}
 // يقبل الرابط كما يُنسخ من المتصفح (مثل .../odoo أو .../web#...) ويأخذ عنوان الموقع فقط
 static String origin(String u){try{URL x=new URL(u.trim().replace("http://","https://"));return "https://"+x.getHost()+(x.getPort()>0&&x.getPort()!=443?":"+x.getPort():"");}catch(Exception e){return u.trim();}}
 // رصيد العميل كما جاء من أودو في آخر مزامنة، محفوظ على الهاتف
 String balance(int partner){if(session==null)return "";JSONArray arr=session.optJSONArray("customers");if(arr==null)return "";
 for(int i=0;i<arr.length();i++){JSONArray a=arr.optJSONArray(i);if(a!=null&&a.optInt(0)==partner&&a.length()>2){double v=a.optDouble(2,0);return "الرصيد في النظام: "+fmt(BigDecimal.valueOf(v).setScale(2,RoundingMode.HALF_UP))+" "+session.optString("home_currency","YER");}}return "";}
 static int idOf(String key){int i=key.lastIndexOf("• ");try{return i<0?0:Integer.parseInt(key.substring(i+2).trim());}catch(Exception e){return 0;}}
 String syncedAgo(){long t=session==null?0:session.optLong("synced_at");if(t==0)return "";long m=(System.currentTimeMillis()-t)/60000;return m<1?"الآن":m<60?"قبل "+m+" دقيقة":m<1440?"قبل "+(m/60)+" ساعة":"قبل "+(m/1440)+" يوم";}
 static String str(JSONObject o,String k){Object v=o.opt(k);if(v instanceof String)return (String)v;if(v instanceof JSONArray)return ((JSONArray)v).optString(1);return "";}
 Object odoo(JSONObject s,String model,String method,JSONObject payload)throws Exception{
 String base=origin(s.getString("url"));if(!base.startsWith("https://"))throw new IOException("الرابط يجب أن يبدأ بـ https");
 HttpURLConnection h=(HttpURLConnection)new URL(base+"/json/2/"+model+"/"+method).openConnection();
 try{h.setInstanceFollowRedirects(false);h.setConnectTimeout(15000);h.setReadTimeout(90000);h.setDoOutput(true);
 h.setRequestProperty("Content-Type","application/json; charset=utf-8");h.setRequestProperty("Authorization","bearer "+s.getString("key"));
 String dbn=s.optString("db");if(!dbn.isEmpty())h.setRequestProperty("X-Odoo-Database",dbn);
 if(!payload.has("context"))payload.put("context",new JSONObject().put("lang","ar_001"));
 try(OutputStream o=h.getOutputStream()){o.write(payload.toString().getBytes("UTF-8"));}
 int c=h.getResponseCode();InputStream in=c<400?h.getInputStream():h.getErrorStream();String text="";
 if(in!=null)try(Scanner sc=new Scanner(in,"UTF-8")){sc.useDelimiter("\\A");if(sc.hasNext())text=sc.next();}
 if(c!=200){String m=text;try{m=new JSONObject(text).optString("message",text);}catch(Exception e){}
  throw new IOException(c==401||c==403?"اسم المستخدم أو المفتاح غير صحيح":c==404?"الرابط غير صحيح أو النموذج غير موجود":m.length()>180?m.substring(0,180):m);}
 return text.isEmpty()?JSONObject.NULL:new JSONTokener(text).nextValue();}finally{h.disconnect();}}
 JSONArray find(JSONObject s,String model,String domain,String fields,int limit)throws Exception{return (JSONArray)odoo(s,model,"search_read",new JSONObject().put("domain",new JSONArray(domain)).put("fields",new JSONArray(fields)).put("limit",limit));}
 int create(String model,JSONObject vals)throws Exception{return ((JSONArray)odoo(session,model,"create",new JSONObject().put("vals_list",new JSONArray().put(vals)))).getInt(0);}
 void connect(String url,String login,String k){busy=true;toast("جارٍ الاتصال بأودو");new Thread(()->{try{
 String u=url.trim();if(!u.startsWith("http"))u="https://"+u;u=origin(u);
 JSONObject s=new JSONObject().put("url",u).put("db","").put("login",login.trim()).put("key",k.trim()).put("environment","odoo");
 JSONArray us=find(s,"res.users","[[\"login\",\"=\","+q(login.trim())+"]]","[\"id\",\"name\"]",1);
 if(us.length()==0)throw new IOException("اسم المستخدم غير موجود في هذه القاعدة");
 s.put("id",us.getJSONObject(0).getInt("id")).put("name",us.getJSONObject(0).getString("name"));
 refreshOdoo(s);
 getSharedPreferences("odoo",0).edit().putString("url",u).putString("login",login.trim()).apply();
 runOnUiThread(()->{busy=false;try{enter(s);scheduleBackground();toast("مرحبًا "+s.optString("name"));}catch(Exception e){toast("تعذّر حفظ الجلسة");}});
 }catch(Exception e){String m=e.getMessage();runOnUiThread(()->{busy=false;toast(m==null||m.isEmpty()?"تعذّر الاتصال بأودو، تحقق من الرابط والإنترنت":m);});}}).start();}
 void refreshOdoo(JSONObject s)throws Exception{
 // العملاء الذين تعاملنا معهم فقط: لهم فاتورة مبيعات مرحّلة (عليهم أو على أحد فروعهم)
 JSONArray ps=find(s,"res.partner","[[\"parent_id\",\"=\",false],\"|\",[\"invoice_ids\",\"any\",[[\"move_type\",\"in\",[\"out_invoice\",\"out_refund\"]],[\"state\",\"=\",\"posted\"]]],[\"child_ids\",\"any\",[[\"invoice_ids\",\"any\",[[\"move_type\",\"in\",[\"out_invoice\",\"out_refund\"]],[\"state\",\"=\",\"posted\"]]]]]]","[\"id\",\"name\",\"credit\"]",5000);
 JSONArray cs=new JSONArray();for(int i=0;i<ps.length();i++){JSONObject x=ps.getJSONObject(i);cs.put(new JSONArray().put(x.getInt("id")).put(x.optString("name")).put(x.optDouble("credit",0)));}
 s.put("customers",cs);
 JSONObject cur=new JSONObject();JSONArray cu=(JSONArray)odoo(s,"res.currency","search_read",new JSONObject().put("domain",new JSONArray("[[\"name\",\"in\",[\"YER\",\"SAR\",\"USD\"]]]")).put("fields",new JSONArray("[\"id\",\"name\"]")).put("context",new JSONObject().put("active_test",false)));
 for(int i=0;i<cu.length();i++)cur.put(cu.getJSONObject(i).getString("name"),cu.getJSONObject(i).getInt("id"));s.put("currencies",cur);
 JSONArray co=find(s,"res.company","[]","[\"currency_id\"]",1);String home=co.length()>0?str(co.getJSONObject(0),"currency_id"):"YER";s.put("home_currency",home).put("synced_at",System.currentTimeMillis());
 JSONObject jr=s.optJSONObject("journals")!=null?s.getJSONObject("journals"):new JSONObject(),opts=new JSONObject();
 JSONArray js=find(s,"account.journal","[[\"type\",\"=\",\"cash\"]]","[\"id\",\"name\",\"currency_id\"]",200);
 for(int i=0;i<js.length();i++){JSONObject j=js.getJSONObject(i);String code=j.optJSONArray("currency_id")==null?home:str(j,"currency_id");if(opts.optJSONArray(code)==null)opts.put(code,new JSONArray());opts.getJSONArray(code).put(new JSONArray().put(j.getInt("id")).put(j.optString("name")));}
 s.put("journal_options",opts);
 String who=s.optString("fund_hint",s.optString("name"));
 for(String code:new String[]{"YER","SAR","USD"}){JSONArray o=opts.optJSONArray(code);if(o==null||o.length()==0)continue;int keep=jr.optInt(code);boolean ok=false;for(int i=0;i<o.length();i++)if(o.optJSONArray(i).optInt(0)==keep)ok=true;
  if(ok&&s.optBoolean("fund_pinned"))continue;int best=fundFor(o,who);jr.put(code,best>0?best:(ok?keep:o.optJSONArray(0).optInt(0)));}
 s.put("journals",jr);}
 // صندوق المتحصل: يطابق اسمه مع اسم الصندوق (مثل "صندوق تحصيل حسين")
 static int fundFor(JSONArray options,String who){for(String w:who.split("[\\s•\\-]+")){if(w.length()<3)continue;for(int i=0;i<options.length();i++){JSONArray o=options.optJSONArray(i);if(o.optString(1).contains("تحصيل")&&o.optString(1).contains(w))return o.optInt(0);}}return 0;}
 String fundName(String code){JSONArray o=session==null||session.optJSONObject("journal_options")==null?null:session.optJSONObject("journal_options").optJSONArray(code);int id=session==null||session.optJSONObject("journals")==null?0:session.optJSONObject("journals").optInt(code);if(o!=null)for(int i=0;i<o.length();i++)if(o.optJSONArray(i).optInt(0)==id)return o.optJSONArray(i).optString(1);return "غير محدد";}
 void chooseFund(){JSONArray o=session.optJSONObject("journal_options")==null?null:session.optJSONObject("journal_options").optJSONArray("YER");if(o==null||o.length()==0){toast("لا توجد صناديق نقدية، زامن أولًا");return;}
 String[] names=new String[o.length()];for(int i=0;i<o.length();i++)names[i]=o.optJSONArray(i).optString(1);
 new AlertDialog.Builder(this).setTitle("صندوق التحصيل").setItems(names,(d,i)->{try{String pick=names[i],hintName=pick.replaceAll(".*تحصيل\\s*","").replaceAll("\\s*-.*","").trim();JSONObject jr=session.getJSONObject("journals");jr.put("YER",o.optJSONArray(i).optInt(0));
  JSONObject opts=session.getJSONObject("journal_options");for(String c:new String[]{"SAR","USD"}){JSONArray oc=opts.optJSONArray(c);int f=oc==null||hintName.isEmpty()?0:fundFor(oc,hintName);if(f>0)jr.put(c,f);}
  session.put("fund_pinned",true).put("fund_hint",hintName);save("session",session);home();toast("الصندوق: "+pick);}catch(Exception e){toast("تعذّر حفظ الاختيار");}}).show();}
 int dayBatch(String date,String code)throws Exception{
 int journal=session.getJSONObject("journals").optInt(code);if(journal<=0)throw new IOException("لا يوجد صندوق نقدي بعملة "+code);
 int curId=session.getJSONObject("currencies").getInt(code);
 // دفعة التحصيل اليومية نفسها للصندوق والتاريخ والعملة، إن كانت مسودة
 JSONArray f=find(session,"x_payment_bulk_receipt_wizard","[[\"x_date\",\"=\","+q(date)+"],[\"x_journal_id\",\"=\","+journal+"],[\"x_currency_id\",\"=\","+curId+"],[\"x_state\",\"=\",\"draft\"]]","[\"id\"]",1);
 if(f.length()>0)return f.getJSONObject(0).getInt("id");
 return create("x_payment_bulk_receipt_wizard",new JSONObject().put("x_date",date).put("x_currency_id",curId).put("x_journal_id",journal).put("x_notes","أُنشئت من تطبيق ميدان • "+session.optString("name")));}
 int note(int batch,String html)throws Exception{Object r=odoo(session,"x_payment_bulk_receipt_wizard","message_post",new JSONObject().put("ids",new JSONArray().put(batch)).put("body",html).put("message_type","comment").put("subtype_xmlid","mail.mt_note"));return r instanceof JSONArray?((JSONArray)r).getInt(0):((Number)r).intValue();}
 static String esc(String v){return v.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");}
 int submitOdoo(JSONObject a)throws Exception{
 String uuid=a.getString("uuid"),kind=a.getString("kind"),date=a.getString("date"),code=a.optString("currency");if(code.isEmpty())code="YER";
 String tag="ميدان "+uuid,ref=digits(a.optString("ref")),note=a.optString("note").trim();int batch=dayBatch(date,code);
 if(kind.equals("receipt")){JSONArray f=find(session,"x_payment_bulk_receipt_line","[[\"x_name\",\"=\","+q(tag)+"]]","[\"id\"]",1);if(f.length()>0)return f.getJSONObject(0).getInt("id");
  BigDecimal pending=num(a.optString("pending","0"));JSONObject v=new JSONObject().put("x_wizard_id",batch).put("x_partner_id",a.getInt("partner")).put("x_receipt_number",ref.isEmpty()?uuid.substring(0,8):ref).put("x_amount",num(a.getString("amount")).doubleValue()).put("x_pending_amount",pending.doubleValue()).put("x_name",tag);
  if(pending.signum()>0)v.put("x_pending_reason",a.optString("reason").isEmpty()?"other":a.optString("reason"));if(!note.isEmpty())v.put("x_notes",note);
  return create("x_payment_bulk_receipt_line",v);}
 if(kind.equals("pending_deposit")){JSONArray f=find(session,"x_pending_bulk_deposit_line","[[\"x_name\",\"=\","+q(tag)+"]]","[\"id\"]",1);if(f.length()>0)return f.getJSONObject(0).getInt("id");
  JSONObject v=new JSONObject().put("x_receipt_wizard_id",batch).put("x_partner_id",a.getInt("partner")).put("x_amount",num(a.getString("amount")).doubleValue()).put("x_currency_id",session.getJSONObject("currencies").getInt(code)).put("x_allocation_mode","fifo").put("x_name",tag);
  if(!ref.isEmpty())v.put("x_reference",ref);if(!note.isEmpty())v.put("x_notes",note);
  return create("x_pending_bulk_deposit_line",v);}
 if(kind.equals("clearance")){String[] pics=a.optString("photo").split("\\|");String[] titles={"إشعار الإخلاء","ورقة التحصيل"};
  boolean any=false;for(String x:pics)if(x.length()>100)any=true;if(!any)throw new IOException("الصور مفقودة");
  int eb=clearanceBatch(batch,date,code);
  String text=a.optBoolean("photos_only")?"صور التحصيل والإخلاء من ميدان • "+session.optString("name")+" • بانتظار الإدخال والمراجعة":"إخلاء يومي من ميدان • "+session.optString("name")+" • المبلغ "+a.optString("amount")+" "+code+(note.isEmpty()?"":" • "+note);
  appendNote("x_rp_expense_batch",eb,text+" ["+tag+"]",tag);
  int first=0;
  for(int i=0;i<pics.length&&i<2;i++){String pic=pics[i].replaceFirst("^data:[^,]+,","");if(pic.length()<100)continue;String t=tag+"#"+i;
   JSONArray f=find(session,"ir.attachment","[[\"description\",\"=\","+q(t)+"]]","[\"id\"]",1);
   int aid;if(f.length()>0){aid=f.getJSONObject(0).getInt("id");write("ir.attachment",aid,new JSONObject().put("res_model","x_rp_expense_batch").put("res_id",eb));}
   else aid=create("ir.attachment",new JSONObject().put("name",titles[i]+" - "+session.optString("name")+" - "+date+".jpg").put("datas",pic).put("res_model","x_rp_expense_batch").put("res_id",eb).put("mimetype","image/jpeg").put("description",t));
   // صور الإخلاء والمرفقات: تظهر أيضًا في دفعة التحصيل اليومي (مرفقات الإخلاء والتحصيل)
   write("x_rp_expense_batch",eb,new JSONObject().put("x_image_ids",new JSONArray().put(new JSONArray().put(4).put(aid))));
   if(first==0)first=aid;}
  return first;}
 String label=kind.equals("deposit")?"سند إيداع":kind.equals("expense")?"مصروف":"متابعة ميدانية";
 appendNote("x_payment_bulk_receipt_wizard",batch,label+" من ميدان • "+date+(a.optString("customer").isEmpty()?"":" • "+a.optString("customer"))+(kind.equals("visit")?"":" • "+a.optString("amount")+" "+code)+(ref.isEmpty()?"":" • رقم "+ref)+(note.isEmpty()?"":" • "+note)+" ["+tag+"]",tag);
 return batch;}
 void write(String model,int id,JSONObject vals)throws Exception{odoo(session,model,"write",new JSONObject().put("ids",new JSONArray().put(id)).put("vals",vals));}
 // يضيف سطرًا إلى الملاحظات العامة مرة واحدة فقط (لا يتكرر عند إعادة الإرسال)
 void appendNote(String model,int id,String line,String tag)throws Exception{JSONArray r=find(session,model,"[[\"id\",\"=\","+id+"]]","[\"x_notes\"]",1);String old=r.length()>0?str(r.getJSONObject(0),"x_notes"):"";if(old.contains(tag))return;write(model,id,new JSONObject().put("x_notes",old.isEmpty()?line:old+"\n"+line));}
 // الإخلاء اليومي (x_rp_expense_batch) المرتبط بدفعة التحصيل لنفس اليوم والصندوق
 int clearanceBatch(int batch,String date,String code)throws Exception{
 JSONArray f=find(session,"x_rp_expense_batch","[[\"x_receipt_wizard_id\",\"=\","+batch+"],[\"x_state\",\"=\",\"draft\"]]","[\"id\"]",1);if(f.length()>0)return f.getJSONObject(0).getInt("id");
 JSONObject v=new JSONObject().put("x_date",date).put("x_journal_id",session.getJSONObject("journals").getInt(code)).put("x_currency_id",session.getJSONObject("currencies").getInt(code)).put("x_receipt_wizard_id",batch).put("x_state","draft");
 try{JSONArray e=find(session,"hr.employee","[[\"user_id\",\"=\","+session.getInt("id")+"]]","[\"id\"]",1);if(e.length()>0)v.put("x_collector_id",e.getJSONObject(0).getInt("id"));}catch(Exception ignore){}
 return create("x_rp_expense_batch",v);}
 void activate(Intent data){
 try(InputStream stream=getContentResolver().openInputStream(data.getData());Scanner scan=new Scanner(stream,"UTF-8")){
 String t=scan.nextLine().trim();if(!t.matches("[0-9a-f]{64}"))throw new IOException();
 busy=true;toast("جارٍ التحقق من التفعيل");new Thread(()->{try{JSONObject res=post("/login",new JSONObject(),t);res.put("token",t);runOnUiThread(()->{busy=false;try{enter(res);}catch(Exception e){toast("تعذّر حفظ الجلسة");}});}catch(Exception e){runOnUiThread(()->{busy=false;toast("تحقق من اتصال الإنترنت وملف التفعيل");});}}).start();
 }catch(Exception e){toast("اختر ملف التفعيل الصحيح");}}
 byte[] fetch(String url,int max)throws IOException{
 for(int hop=0;hop<6;hop++){if(!url.startsWith("https://"))throw new IOException();HttpURLConnection h=(HttpURLConnection)new URL(url).openConnection();try{h.setInstanceFollowRedirects(false);h.setConnectTimeout(15000);h.setReadTimeout(60000);h.setRequestProperty("Accept","application/octet-stream");int c=h.getResponseCode();
 if(c>=300&&c<400){url=new URL(new URL(url),h.getHeaderField("Location")).toString();continue;}
 if(c!=200)throw new IOException("HTTP "+c);ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[65536];int n;try(InputStream in=h.getInputStream()){while((n=in.read(b))>0){o.write(b,0,n);if(o.size()>max)throw new IOException();}}return o.toByteArray();}finally{h.disconnect();}}
 throw new IOException();}
 void update(boolean quiet){
 if(busy)return;busy=true;if(!quiet)toast("جارٍ التحقق من التحديثات");
 new Thread(()->{try{
 int current=getPackageManager().getPackageInfo(getPackageName(),0).versionCode;
 JSONObject r=new JSONObject(new String(fetch(REL+"latest/download/latest.json",65536),"UTF-8"));
 int code=r.getInt("code");String url=r.getString("apk"),sum=r.getString("sha256");
 if(code<=current){runOnUiThread(()->{busy=false;if(!quiet)toast("لديك أحدث إصدار");});return;}
 if(!url.startsWith(REL+"download/"))throw new IOException();
 runOnUiThread(()->{if(!quiet)toast("جارٍ تنزيل التحديث");});
 byte[] bytes=fetch(url,80<<20);
 StringBuilder hex=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(bytes))hex.append(String.format("%02x",x));
 if(!hex.toString().equalsIgnoreCase(sum))throw new IOException();
 File f=new File(getCacheDir(),"Midan.apk");try(FileOutputStream out=new FileOutputStream(f)){out.write(bytes);}
 android.content.pm.PackageInfo p=getPackageManager().getPackageArchiveInfo(f.getPath(),64),me=getPackageManager().getPackageInfo(getPackageName(),64);
 if(p==null||!getPackageName().equals(p.packageName)||p.versionCode!=code||p.signatures==null||p.signatures.length!=1||!Arrays.equals(me.signatures,p.signatures)){f.delete();throw new IOException();}
 String notes=r.optString("notes","");
 runOnUiThread(()->{busy=false;new AlertDialog.Builder(this).setTitle("تحديث ميدان "+p.versionName).setMessage((notes.isEmpty()?"":notes+"\n\n")+"تم تنزيل التحديث والتحقق من توقيعه. سجلاتك تبقى كما هي.").setNegativeButton("لاحقًا",null).setPositiveButton("تثبيت الآن",(d,w)->{try{startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(UpdateFile.URI,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}catch(Exception e){toast("تعذّر فتح المثبّت");}}).show();});
 }catch(Exception e){runOnUiThread(()->{busy=false;if(!quiet)toast("تعذّر التحقق من التحديث. تأكد من الإنترنت");});}}).start();}
 void remote(boolean update){
 if(update){update(false);return;}
 busy=true;toast(update?"جارٍ التحقق من التحديثات":"جارٍ تحميل السجل");
 new Thread(()->{try{
 int current=getPackageManager().getPackageInfo(getPackageName(),0).versionCode;
 JSONArray got=find(session,"x_payment_bulk_receipt_line","[[\"x_name\",\"like\",\"ميدان \"],[\"create_uid\",\"=\","+session.getInt("id")+"]]","[\"x_partner_id\",\"x_amount\",\"x_receipt_number\",\"x_notes\",\"create_date\",\"x_currency_id\"]",200);
 JSONArray items=new JSONArray();for(int i=0;i<got.length();i++){JSONObject g=got.getJSONObject(i);items.put(new JSONObject().put("kind","receipt").put("date",str(g,"create_date").split(" ")[0]).put("customer",str(g,"x_partner_id")).put("amount",g.opt("x_amount")).put("currency",str(g,"x_currency_id")).put("ref",str(g,"x_receipt_number")).put("note",str(g,"x_notes")));}
 JSONObject r=new JSONObject().put("items",items);
 if(update&&r.getInt("code")>current){
 byte[] bytes=android.util.Base64.decode(r.getString("apk"),2);
 File f=new File(getCacheDir(),"Midan.apk");try(FileOutputStream out=new FileOutputStream(f)){out.write(bytes);}
 android.content.pm.PackageInfo p=getPackageManager().getPackageArchiveInfo(f.getPath(),64),me=getPackageManager().getPackageInfo(getPackageName(),64);
 if(p==null||!getPackageName().equals(p.packageName)||p.versionCode!=r.getInt("code")||p.signatures==null||p.signatures.length!=1||!Arrays.equals(me.signatures,p.signatures)){f.delete();throw new IOException();}
 runOnUiThread(()->{busy=false;new AlertDialog.Builder(this).setTitle("تحديث ميدان "+p.versionName).setMessage("تم التحقق من توقيع التطبيق. هل تريد فتح مثبّت أندرويد؟").setNegativeButton("لاحقًا",null).setPositiveButton("تحديث",(d,w)->{try{startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(UpdateFile.URI,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}catch(Exception e){toast("تعذّر فتح المثبّت");}}).show();});return;}
 runOnUiThread(()->{busy=false;if(update){toast(r.optInt("code")==current?"لديك أحدث إصدار":"لا يوجد إصدار أحدث منشور");return;}
 page=2;start("المستلم على الخادم");action("العودة للرئيسية",false,()->home());JSONArray list=r.optJSONArray("items");if(list==null||list.length()==0)label("لم تصل أي مسودات بعد",17,muted);else for(int i=0;i<list.length();i++){JSONObject a=list.optJSONObject(i);int idx=Arrays.asList(codes).indexOf(a.optString("kind"));if(idx<0)continue;TextView v=label(types[idx]+" • "+a.optString("date")+"\n"+a.optString("customer")+" "+a.optString("amount")+" "+a.optString("currency")+"\n"+a.optString("ref")+" "+a.optString("note")+(a.optBoolean("attached")?" • صورة مستلمة":""),16,ink);style(v,Color.WHITE,ink);}});
 }catch(Exception e){runOnUiThread(()->{busy=false;toast("تعذّر الاتصال أو التحقق. لم تتغير المسودات");});}}).start();}
 void enter(JSONObject s)throws Exception{s.put("demo",demo).put("until",System.currentTimeMillis()+315360000000L);save("session",s);session=s;home();}
 String version(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception e){return "";}}
 android.database.sqlite.SQLiteDatabase db;
 String syncText="الحفظ على الجهاز • اضغط مزامنة أودو للإرسال";
 void openDb(){
 db=openOrCreateDatabase("midan.db",MODE_PRIVATE,null);
 db.execSQL("CREATE TABLE IF NOT EXISTS entries(owner TEXT,id TEXT,stage INTEGER NOT NULL,summary BLOB NOT NULL,PRIMARY KEY(owner,id))");
 db.execSQL("CREATE TABLE IF NOT EXISTS pictures(owner TEXT,id TEXT,part INTEGER,data BLOB NOT NULL,PRIMARY KEY(owner,id,part))");
 }
 byte[] crypt(String scope,byte[] input,boolean encrypt)throws Exception{
 Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
 if(encrypt)c.init(1,key);else c.init(2,key,new GCMParameterSpec(128,input,0,12));
 c.updateAAD(scope.getBytes("UTF-8"));
 if(!encrypt)return c.doFinal(input,12,input.length-12);
 ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(c.getIV());out.write(c.doFinal(input));return out.toByteArray();
 }
 synchronized void insertRecord(JSONObject source,int stage)throws Exception{
 String owner=prefix(),id=source.getString("uuid"),scope=owner+id;
 UUID.fromString(id);
 try(android.database.Cursor c=db.rawQuery("SELECT id FROM entries WHERE owner=? AND id=?",new String[]{owner,id})){if(c.moveToFirst())return;}
 JSONObject a=new JSONObject(source.toString());String image=a.optString("photo");a.remove("photo");a.put("attached",!image.isEmpty());
 db.beginTransaction();
 try{db.execSQL("INSERT INTO entries VALUES(?,?,?,?)",new Object[]{owner,id,stage,crypt(scope,a.toString().getBytes("UTF-8"),true)});
 for(int pos=0;pos<image.length();pos+=240000){int part=pos/240000;
 db.execSQL("INSERT INTO pictures VALUES(?,?,?,?)",new Object[]{owner,id,part,crypt(scope+":"+part,image.substring(pos,Math.min(pos+240000,image.length())).getBytes("UTF-8"),true)});}
 db.setTransactionSuccessful();}finally{db.endTransaction();}
 }
 List<JSONObject> rows(){
 ArrayList<JSONObject> list=new ArrayList<>();String owner=prefix();
 try(android.database.Cursor c=db.rawQuery("SELECT id,stage,summary FROM entries WHERE owner=? ORDER BY rowid DESC",new String[]{owner})){
 while(c.moveToNext()){JSONObject a=new JSONObject(new String(crypt(owner+c.getString(0),c.getBlob(2),false),"UTF-8"));a.put("stage",c.getInt(1));list.add(a);}
 }catch(Exception e){throw new IllegalStateException(e);}return list;}
 String imageFor(JSONObject a)throws Exception{
 String id=a.getString("uuid"),owner=prefix();StringBuilder s=new StringBuilder();
 try(android.database.Cursor c=db.rawQuery("SELECT part,data FROM pictures WHERE owner=? AND id=? ORDER BY part",new String[]{owner,id})){while(c.moveToNext())s.append(new String(crypt(owner+id+":"+c.getInt(0),c.getBlob(1),false),"UTF-8"));}
 if(a.optBoolean("attached")&&s.length()==0)throw new IOException();return s.toString();}
 String fmt(BigDecimal amount){return new java.text.DecimalFormat("#,##0.##",new java.text.DecimalFormatSymbols(Locale.US)).format(amount);}
 String stage(JSONObject a){int n=a.optInt("stage");return n<0?"اختبار سابق":n==0?"بانتظار المزامنة":"مسودة أودو رقم "+n;}
 int type(JSONObject a){return Arrays.asList(codes).indexOf(a.optString("kind"));}
 void pair(String s,Runnable left,String t,Runnable right){
 LinearLayout l=add(new LinearLayout(this));l.setLayoutDirection(1);
 String[] names={s,t};Runnable[] clicks={left,right};
 for(int i=0;i<2;i++){Button b=new Button(this);style(b,Color.WHITE,ink);b.setText(names[i]);b.setTextSize(16);b.setTypeface(Typeface.DEFAULT_BOLD);b.setMinHeight(dp(64));final int j=i;b.setOnClickListener(v->{if(!busy)clicks[j].run();});
 LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);if(i==1)p.rightMargin=dp(9);l.addView(b,p);}}
 String totals(List<JSONObject> data,String day,boolean full){
 StringBuilder result=new StringBuilder();int visits=0,count=0;
 for(JSONObject a:data)if(day.equals(a.optString("date"))&&a.optInt("stage")>=0){count++;if(type(a)==1)visits++;}
 result.append(count+" حركة    •    "+visits+" متابعة ميدانية");
 for(String cur:money){BigDecimal[] v=new BigDecimal[6];Arrays.fill(v,BigDecimal.ZERO);int n=0;BigDecimal hold=BigDecimal.ZERO;
 for(JSONObject a:data){if(a.optInt("stage")<0||!day.equals(a.optString("date"))||!cur.equals(a.optString("currency")))continue;int k=type(a);if(k<0||k==1)continue;if(k==0)hold=hold.add(new BigDecimal(a.optString("pending","0")));v[k]=v[k].add(new BigDecimal(a.optString("amount")));n++;}
 if(n==0)continue;
 BigDecimal actual=v[0].subtract(hold).add(v[5]);result.append("\n\n"+cur+"    •    التحصيل الفعلي "+fmt(actual)+"\nالسندات "+fmt(v[0])+"   |   المعلّق "+fmt(hold)+"\nتوريد معلّقات "+fmt(v[5])+"\nإيداع "+fmt(v[3])+"    |    مصروف "+fmt(v[4]));
 if(full)result.append("\nإخلاء "+fmt(v[2])+"    |    صافي الحركة "+fmt(actual.subtract(v[3]).subtract(v[4])));}
 return result.toString();}
 void home(){if(!active()){login();return;}if(!checked){checked=true;update(true);}page=1;photo="";preview=null;start("ميدان");
 for(String f:queue())try{insertRecord(read(f),0);}catch(Exception e){label("تعذّر استيراد مسودة قديمة، احتفظ بالنسخة.",15,ink);}
 List<JSONObject> all=rows();int pending=0;for(JSONObject a:all)if(a.optInt("stage")==0)pending++;
 dashboard(all,pending);
 }
 Runnable returnTo;
 String[] outcomes={"وعد بالسداد","لم يرد","طلب كشف حساب","اعتراض على الحساب","يحتاج زيارة"};
 String[] outcomeKeys={"payment_promise","no_answer","statement_request","account_objection","needs_visit"};
 LinearLayout panel(int bg){
 LinearLayout parent=body;body=add(new LinearLayout(this));body.setOrientation(1);body.setPadding(dp(13),dp(4),dp(13),dp(14));body.setBackground(shape(bg,17));return parent;}
 void field(String name){TextView t=label(name,14,muted);t.setTypeface(Typeface.DEFAULT_BOLD);}
 void metric(String key,String val,int color){
 LinearLayout row=add(new LinearLayout(this));row.setGravity(Gravity.CENTER_VERTICAL);
 TextView a=new TextView(this),b=new TextView(this);a.setText(key);b.setText(val);a.setTextSize(15);b.setTextSize(16);a.setTextColor(muted);b.setTextColor(color);b.setTypeface(Typeface.DEFAULT_BOLD);a.setGravity(Gravity.RIGHT);b.setGravity(Gravity.LEFT);
 row.addView(a,new LinearLayout.LayoutParams(0,-2,1));row.addView(b,new LinearLayout.LayoutParams(0,-2,1));}
 void tabs(String[] values,int index,java.util.function.IntConsumer pick){
 LinearLayout r=add(new LinearLayout(this));for(int i=0;i<values.length;i++){int j=i;Button b=small(values[i],-1,index==i,()->pick.accept(j));b.setSelected(i==index);b.setTypeface(Typeface.DEFAULT_BOLD);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);if(i!=0)p.rightMargin=dp(4);r.addView(b,p);}}
 void report(String day){page=2;start("التقرير اليومي");
 action("تاريخ التقرير    "+day+"     ▾",false,()->{String[] p=day.split("-");new DatePickerDialog(this,(x,y,m,d)->report(String.format(Locale.US,"%04d-%02d-%02d",y,m+1,d)),Integer.parseInt(p[0]),Integer.parseInt(p[1])-1,Integer.parseInt(p[2])).show();});
 List<JSONObject> data=rows();int count=0,waiting=0,visits=0;
 Map<String,BigDecimal[]> sums=new LinkedHashMap<>();
 for(JSONObject a:data){if(!day.equals(a.optString("date"))||a.optInt("stage")<0)continue;count++;if(a.optInt("stage")==0)waiting++;int k=type(a);if(k==1){visits++;continue;}
 String cur=a.optString("currency");if(!sums.containsKey(cur)){BigDecimal[] z=new BigDecimal[7];Arrays.fill(z,BigDecimal.ZERO);sums.put(cur,z);}
 BigDecimal[] v=sums.get(cur);v[k]=v[k].add(num(a.optString("amount")));if(k==0)v[6]=v[6].add(num(a.optString("pending")));}
 LinearLayout parent=panel(ink);label("الحركات  "+count+"     •     المتابعات  "+visits,18,Color.WHITE);label("بانتظار الإرسال   "+waiting,15,0xffa7edda);body=parent;
 if(count==0)label("لا توجد حركات في هذا التاريخ. اختر يومًا آخر لعرض تقريره.",16,muted);
 if(!sums.isEmpty())second();for(String cur:sums.keySet()){
 BigDecimal[] v=sums.get(cur);BigDecimal actual=v[0].subtract(v[6]).add(v[5]);parent=panel(Color.WHITE);label(cur+"    •    صافي الحركة",15,muted);label(fmt(actual.subtract(v[3]).subtract(v[4])),26,teal);
 metric("قيمة السندات",fmt(v[0]),ink);metric("المعلّق منها",fmt(v[6]),0xff975109);metric("توريد معلّقات",fmt(v[5]),teal);metric("التحصيل الفعلي",fmt(actual),teal);metric("الإيداعات",fmt(v[3]),ink);metric("المصروفات",fmt(v[4]),ink);metric("الإخلاء",fmt(v[2]),ink);body=parent;}
 if(count>0){label("الصافي هو التحصيل الفعلي بعد خصم الإيداعات والمصروفات. يُعرض الإخلاء منفصلًا.",14,muted);action("استعراض حركات هذا اليوم",true,()->records(day,false));}
 }
 String clean(String value){return digits(value).replace("أ","ا").replace("إ","ا").replace("آ","ا").replace("ى","ي").replace("ـ","").replace(",","").replace("٬","").toLowerCase(Locale.ROOT);}
 void history(){records("",false);}
 void records(String day,boolean pending){browse(day,pending,false,"",0,0);}
 void pendingView(){browse("",false,true,"",0,0);}
 void browse(String day,boolean pending,boolean debts,String query,int filter,int offset){browse(day,pending,debts,query,filter,offset,0);}
 void browse(String day,boolean pending,boolean debts,String query,int filter,int offset,int partnerFilter){
 page=2;start(debts?"المعلّقات":day.isEmpty()?"سجل الحركات":"حركات "+day);
 if(!day.isEmpty())returnTo=()->report(day);else if(partnerFilter>0)returnTo=()->history();
 List<JSONObject> data=rows();Map<String,BigDecimal> due=remaining(data);
 List<JSONObject> exportRows=new ArrayList<>();
 EditText search=input(debts?"اسم العميل أو رقم السند":"العميل، رقم السند، المبلغ أو البيان");search.setText(query);search.setSelection(query.length());
 if(debts){tabs(new String[]{"الكل","يمني","سعودي","دولار"},filter,i->browse(day,false,true,search.getText().toString(),i,0,partnerFilter));}
 else{
 tabs(new String[]{"كل الحركات","بانتظار الإرسال"},pending?1:0,i->browse(day,i==1,false,search.getText().toString(),filter,0,partnerFilter));
 String[] list=new String[types.length+1];list[0]="جميع أنواع الحركات";System.arraycopy(types,0,list,1,types.length);Spinner kind=choices(list);kind.setSelection(filter);kind.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int i,long id){if(i!=filter&&kind.isAttachedToWindow())browse(day,pending,false,search.getText().toString(),i,0,partnerFilter);}public void onNothingSelected(AdapterView<?> p){}});
 }
 TextView result=label("",14,muted);Button export=!debts?action(partnerFilter>0?"تنزيل سجل العميل":"تنزيل نتائج البحث",false,()->{}):null;second();LinearLayout container=add(new LinearLayout(this));container.setOrientation(1);
 if(debts){action("توريد لعدة عملاء",true,()->new Batch(true));label("الأرصدة من سندات هذا الهاتف فقط.",14,muted);}
 Runnable render=()->{
 if(container.getParent()!=body)return;
 String q=clean(search.getText().toString());container.removeAllViews();exportRows.clear();LinearLayout outer=body;body=container;int n=0;Map<String,BigDecimal> totals=new LinkedHashMap<>();
 for(JSONObject a:data){
 int k=type(a);String cur=a.optString("currency");BigDecimal left=due.get(a.optString("uuid"));
 if(partnerFilter>0&&a.optInt("partner")!=partnerFilter)continue;
 if(debts){if(left==null||left.signum()<=0||filter>0&&!cur.equals(money[filter-1]))continue;}
 else if(filter>0&&k!=filter-1||pending&&a.optInt("stage")!=0||!day.isEmpty()&&(!day.equals(a.optString("date"))||a.optInt("stage")<0))continue;
 String ref=a.optString("ref"),who=a.optString("customer"),amount=a.optString("amount");
 if(!clean(who+" "+ref+" "+amount+" "+a.optString("note")+" "+types[k]+" "+a.optString("date")+" "+cur+" "+(left==null?"":fmt(left))).contains(q))continue;
 n++;exportRows.add(a);if(debts)totals.put(cur,totals.getOrDefault(cur,BigDecimal.ZERO).add(left));
 LinearLayout parent=panel(Color.WHITE);LinearLayout card=body;
 String caption=types[k]+(ref.isEmpty()?"":"   #"+ref);
 label(caption+"     •     "+a.optString("date"),14,muted);
 if(!who.isEmpty())label(who,18,ink).setTypeface(Typeface.DEFAULT_BOLD);
 if(k==1){int pos=Arrays.asList(outcomeKeys).indexOf(a.optString("result"));if(pos>=0)label(outcomes[pos],16,teal);}
 else metric(debts?"المتبقي":"المبلغ",fmt(debts?left:num(amount))+" "+cur,debts?0xff975109:ink);
 if(debts){int reason=Arrays.asList(keys).indexOf(a.optString("reason"));if(reason>0)label(reasons[reason],14,muted);}
 else label(stage(a)+(a.optBoolean("attached")?"   •   صورة":""),14,a.optInt("stage")==0?0xff925515:teal);
 Runnable open=()->{int y=scroll.getScrollY();String term=search.getText().toString();detail(a);returnTo=()->browse(day,pending,debts,term,filter,y,partnerFilter);};
 card.setOnClickListener(v->open.run());if(debts)pair("تفاصيل السند",open,"توريد الآن",()->settle(a,left));body=parent;}
 body=outer;
 StringBuilder message=new StringBuilder(n==0?(debts&&q.isEmpty()?"لا توجد معلّقات مفتوحة":"لا توجد نتائج مطابقة"):"عدد النتائج   "+n);for(String c:totals.keySet())message.append("    "+fmt(totals.get(c))+" "+c);result.setText(message);
 };
 if(export!=null)export.setOnClickListener(v->{render.run();exportRecords(exportRows);});
 render.run();ScrollView host=scroll;if(offset>0)host.post(()->host.scrollTo(0,offset));
 search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence t,int a,int b,int c){}public void onTextChanged(CharSequence t,int a,int b,int c){}public void afterTextChanged(Editable t){search.removeCallbacks(render);search.postDelayed(render,160);}});
 }
 void settle(JSONObject a,BigDecimal left){
 Batch b=new Batch(true);int i=Arrays.asList(money).indexOf(a.optString("currency"));if(i>=0)b.currency.setSelection(i);
 Line l=b.current;l.who.setText(a.optString("customer"),false);l.ref.setText(a.optString("ref"));l.amount.setText(left.toPlainString());l.amount.selectAll();b.refresh();b.expand(l,l.amount);
 }
 void detail(JSONObject a){page=2;start(types[type(a)]);
 LinearLayout parent=panel(Color.WHITE);label(stage(a),15,teal);if(!a.optString("customer").isEmpty())label(a.optString("customer"),20,ink);
 metric("التاريخ",a.optString("date"),ink);if(!a.optString("ref").isEmpty())metric("رقم السند",a.optString("ref"),ink);
 if(type(a)!=1)metric("المبلغ",fmt(num(a.optString("amount")))+" "+a.optString("currency"),ink);
 if(type(a)==0){int why=Arrays.asList(keys).indexOf(a.optString("reason"));metric("التحصيل الفعلي",fmt(num(a.optString("actual",a.optString("amount")))),teal);metric("المعلّق الأصلي",fmt(num(a.optString("pending"))),ink);
 if(why>0)metric("السبب",reasons[why],ink);
 BigDecimal left=remaining(rows()).get(a.optString("uuid"));if(left!=null&&left.signum()>0){metric("المتبقي الآن",fmt(left),0xff935014);action("توريد من هذا السند",true,()->settle(a,left));}}
 if(type(a)==5){JSONArray splits=a.optJSONArray("allocations");if(splits!=null)for(int j=0;j<splits.length();j++){JSONObject x=splits.optJSONObject(j);metric("سند "+x.optString("ref"),fmt(num(x.optString("amount"))),teal);}}
 int i=Arrays.asList(outcomeKeys).indexOf(a.optString("result"));if(i>=0)metric("النتيجة",outcomes[i],teal);body=parent;
 second();if(!a.optString("note").isEmpty()){field("الملاحظات");label(a.optString("note"),17,ink);}
 JSONObject attachment=a;if(!a.optBoolean("attached")&&!a.optString("batch").isEmpty())for(JSONObject row:rows())if(row.optString("batch").equals(a.optString("batch"))&&row.optBoolean("attached")){attachment=row;break;}
 action("تنزيل هذا السجل",false,()->exportRecords(Collections.singletonList(a)));
 if(a.optInt("partner")>0)action("سجل هذا العميل",false,()->browse("",false,false,"",0,0,a.optInt("partner")));
 if(attachment.optBoolean("attached"))try{field("الصور");for(String part:imageFor(attachment).split("\\|")){if(part.isEmpty())continue;byte[] b=android.util.Base64.decode(part,2);ImageView v=add(new ImageView(this));v.setAdjustViewBounds(true);v.setImageBitmap(BitmapFactory.decodeByteArray(b,0,b.length));}}catch(Exception e){toast("تعذّر فتح الصورة");}}
 void sync(){if(!active()){login();return;}busy=true;ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setIndeterminate(true);foot.addView(progress,0);toast("جارٍ فحص الاتصال");new Thread(()->{
 String status=pushAll();
 final String message=status;runOnUiThread(()->{busy=false;syncText=message;home();});}).start();}
 static final Object SYNC_LOCK=new Object();
 String pushAll(){synchronized(SYNC_LOCK){String status;
 try{find(session,"res.currency","[[\"name\",\"=\",\"YER\"]]","[\"id\"]",1);
 int n=0,failed=0;String last="";
 for(JSONObject a:rows()){if(a.optInt("stage")!=0)continue;
 try{String id=a.getString("uuid");a.put("photo",imageFor(a));int rid=submitOdoo(a);if(rid<=0)throw new IOException();
 db.execSQL("UPDATE entries SET stage=? WHERE owner=? AND id=? AND stage=0",new Object[]{rid,prefix(),id});n++;
 }catch(Exception e){failed++;last=e.getMessage();}}
 status=failed==0?(n==0?"✓ متزامن مع أودو":"✓ وصلت إلى أودو "+n+" حركة"):"وصلت "+n+" • تعذّر "+failed+(last==null?"":" • "+last);
 try{refreshOdoo(session);save("session",session);}catch(Exception e){}
 try{JSONObject st=statements();if(System.currentTimeMillis()-st.optLong("at")>6*3600000L)fetchStatements(0);}catch(Exception e){}
 }catch(Exception e){status="تعذّر الاتصال بأودو • "+(e.getMessage()==null?"تحقق من الإنترنت":e.getMessage())+" • الحركات محفوظة على الهاتف";}
 try{getSharedPreferences("odoo",0).edit().putString("status",status).apply();}catch(Exception e){}
 return status;}}
 // تشغيل المزامنة في الخلفية والتطبيق مقفول (MidanJob)
 boolean prepareBackground(Context c){try{attachBaseContext(c);openDb();loadKey();if(!file("session").exists())return false;session=read("session");return active()&&"odoo".equals(session.optString("environment"));}catch(Exception e){return false;}}
 void loadKey()throws Exception{KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);if(!ks.containsAlias("field")){KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");gen.init(new KeyGenParameterSpec.Builder("field",3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());gen.generateKey();}key=(SecretKey)ks.getKey("field",null);}
 void scheduleBackground(){try{android.app.job.JobScheduler js=(android.app.job.JobScheduler)getSystemService(JOB_SCHEDULER_SERVICE);
 if(js.getPendingJob(160)!=null)return;
 js.schedule(new android.app.job.JobInfo.Builder(160,new ComponentName(this,MidanJob.class)).setPeriodic(15*60*1000L).setRequiredNetworkType(android.app.job.JobInfo.NETWORK_TYPE_ANY).setPersisted(true).build());}catch(Exception e){}}
 // ===== كشف حساب العميل: حركات الذمم المرحّلة من أودو، محفوظة على الهاتف =====
 static final int STATEMENT_DAYS=180;
 JSONObject statements(){try{if(file(prefix()+"statements").exists())return read(prefix()+"statements");}catch(Exception e){}return new JSONObject();}
 // partner=0: كل العملاء (تحديث دوري)، وإلا عميل واحد
 void fetchStatements(int partner)throws Exception{synchronized(STATEMENT_LOCK){
 String since=new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date(System.currentTimeMillis()-STATEMENT_DAYS*86400000L));
 String dom="[[\"parent_state\",\"=\",\"posted\"],[\"account_id.account_type\",\"=\",\"asset_receivable\"],[\"date\",\">=\","+q(since)+"]"+(partner>0?",[\"partner_id\",\"child_of\","+partner+"]":"")+"]";
 JSONArray got=(JSONArray)odoo(session,"account.move.line","search_read",new JSONObject().put("domain",new JSONArray(dom)).put("fields",new JSONArray("[\"date\",\"move_name\",\"name\",\"ref\",\"debit\",\"credit\",\"partner_id\"]")).put("limit",partner>0?3000:30000).put("order","date,id"));
 Map<Integer,Integer> parent=new HashMap<>();JSONArray arr=session.optJSONArray("customers");Set<Integer> known=new HashSet<>();if(arr!=null)for(int i=0;i<arr.length();i++)known.add(arr.optJSONArray(i).optInt(0));
 JSONObject st=statements(),lines=st.optJSONObject("lines")==null?new JSONObject():st.getJSONObject("lines");
 JSONObject fresh=new JSONObject();
 for(int i=0;i<got.length();i++){JSONObject g=got.getJSONObject(i);JSONArray pa=g.optJSONArray("partner_id");if(pa==null)continue;int pid=partner>0?partner:pa.optInt(0);if(partner==0&&!known.contains(pid))continue;
  String label=str(g,"ref");if(label.isEmpty())label=str(g,"name");
  JSONArray row=new JSONArray().put(str(g,"date")).put(str(g,"move_name")).put(label.length()>60?label.substring(0,60):label).put(g.optDouble("debit",0)).put(g.optDouble("credit",0));
  JSONArray list=fresh.optJSONArray(String.valueOf(pid));if(list==null){list=new JSONArray();fresh.put(String.valueOf(pid),list);}list.put(row);}
 if(partner>0){lines.put(String.valueOf(partner),fresh.optJSONArray(String.valueOf(partner))==null?new JSONArray():fresh.getJSONArray(String.valueOf(partner)));st.put("at_"+partner,System.currentTimeMillis());}
 else{lines=fresh;st.put("at",System.currentTimeMillis());}
 st.put("since",since).put("lines",lines);save(prefix()+"statements",st);}}
 static final Object STATEMENT_LOCK=new Object();
 void chooseStatement(){if(session==null)return;Map<String,Integer> ids=new LinkedHashMap<>();JSONArray arr=session.optJSONArray("customers");for(int i=0;i<arr.length();i++){JSONArray a=arr.optJSONArray(i);ids.put(a.optString(1)+" • "+a.optInt(0),a.optInt(0));}
 AutoCompleteTextView tmp=new AutoCompleteTextView(this);pickCustomer(tmp,ids.keySet(),()->{Integer id=ids.get(tmp.getText().toString());if(id!=null)statement(id,tmp.getText().toString().replaceAll(" • [0-9]+$",""));});}
 void statement(int partner,String name){page=2;start("كشف حساب");action("العودة للرئيسية",false,()->home());
 label(name,20,ink);
 JSONObject st=statements();JSONArray rows=st.optJSONObject("lines")==null?null:st.optJSONObject("lines").optJSONArray(String.valueOf(partner));if(rows==null)rows=new JSONArray();
 double now=0;JSONArray arr=session.optJSONArray("customers");for(int i=0;i<arr.length();i++){JSONArray a=arr.optJSONArray(i);if(a.optInt(0)==partner)now=a.optDouble(2,0);}
 double moves=0;for(int i=0;i<rows.length();i++){JSONArray r=rows.optJSONArray(i);moves+=r.optDouble(3)-r.optDouble(4);}
 double run=now-moves;String cur=session.optString("home_currency","YER");
 long at=Math.max(st.optLong("at"),st.optLong("at_"+partner));
 TextView head=label("الرصيد الحالي: "+money2(now)+" "+cur+"\nمن "+st.optString("since","")+" • رصيد أول المدة: "+money2(run)+(at>0?"\nآخر تحديث من النظام: "+new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US).format(new Date(at)):"\nلم يُحمّل الكشف بعد"),14,muted);
 style(head,0xffe4f6ee,ink);head.setTextSize(14);
 LinearLayout bar=grid();body=cell(bar,1);action("تحديث من النظام",true,()->{busy=true;toast("جارٍ تحميل الكشف");new Thread(()->{String m;try{fetchStatements(partner);m=null;}catch(Exception e){m=e.getMessage();}String msg=m;runOnUiThread(()->{busy=false;if(msg!=null)toast("تعذّر التحديث • "+msg);statement(partner,name);});}).start();});
 body=cell(bar,1);final JSONArray all=rows;final double open=run;action("تنزيل CSV",false,()->exportStatement(name,all,open,cur));body=(LinearLayout)bar.getParent();
 if(rows.length()==0){label("لا توجد حركات محفوظة لهذا العميل في آخر "+STATEMENT_DAYS+" يومًا. اضغط تحديث من النظام عند توفر الإنترنت.",15,muted);return;}
 LinearLayout table=add(new LinearLayout(this));table.setOrientation(1);table.setBackground(shape(Color.WHITE,14));table.setPadding(dp(8),dp(6),dp(8),dp(6));
 tableRow(table,new String[]{"التاريخ","المستند","مدين","دائن","الرصيد"},true);
 for(int i=0;i<rows.length();i++){JSONArray r=rows.optJSONArray(i);run+=r.optDouble(3)-r.optDouble(4);
  tableRow(table,new String[]{r.optString(0).length()>=10?r.optString(0).substring(2):r.optString(0),r.optString(1)+(r.optString(2).isEmpty()?"":"\n"+r.optString(2)),r.optDouble(3)>0?money2(r.optDouble(3)):"",r.optDouble(4)>0?money2(r.optDouble(4)):"",money2(run)},false);}
 }
 String money2(double v){return fmt(BigDecimal.valueOf(v).setScale(2,RoundingMode.HALF_UP));}
 void tableRow(LinearLayout table,String[] cells,boolean header){LinearLayout row=new LinearLayout(this);row.setOrientation(0);row.setPadding(0,dp(6),0,dp(6));float[] w={1.1f,1.9f,1.1f,1.1f,1.2f};
 for(int i=0;i<cells.length;i++){TextView t=new TextView(this);t.setText(cells[i]);t.setTextSize(header?12:12.5f);t.setTextColor(header?muted:i==4?teal:ink);if(header||i==4)t.setTypeface(Typeface.DEFAULT_BOLD);t.setGravity(i==1?Gravity.RIGHT:Gravity.CENTER);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,w[i]);lp.setMarginStart(dp(2));row.addView(t,lp);}
 table.addView(row);if(!header){View line=new View(this);line.setBackgroundColor(0xffe6edf2);table.addView(line,new LinearLayout.LayoutParams(-1,1));}}
 void exportStatement(String name,JSONArray rows,double open,String cur){StringBuilder csv=new StringBuilder("\uFEFF");csvLine(csv,"كشف حساب",name,cur);csvLine(csv,"التاريخ","المستند","البيان","مدين","دائن","الرصيد");csvLine(csv,"","","رصيد أول المدة","","",String.format(Locale.US,"%.2f",open));
 double run=open;for(int i=0;i<rows.length();i++){JSONArray r=rows.optJSONArray(i);run+=r.optDouble(3)-r.optDouble(4);csvLine(csv,r.optString(0),r.optString(1),r.optString(2),String.format(Locale.US,"%.2f",r.optDouble(3)),String.format(Locale.US,"%.2f",r.optDouble(4)),String.format(Locale.US,"%.2f",run));}
 pendingCsv=csv.toString();try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/csv").putExtra(Intent.EXTRA_TITLE,"كشف-"+name.replaceAll("[^\\p{L}\\p{N} ]","")+"-"+today()+".csv"),91);}catch(ActivityNotFoundException e){pendingCsv=null;toast("لا يوجد تطبيق لحفظ الملف");}}
 String today(){return new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());}
 String digits(String s){StringBuilder v=new StringBuilder();for(char c:s.trim().toCharArray())v.append(Character.isDigit(c)?(char)(48+Character.digit(c,10)):c=='٫'?'.':c);return v.toString();}
 String[] reasons={"اختر سبب التعليق","متبقي لدى العميل","خصم معلق","حوالة / توريد منتظر","فرق سند","تسوية معلقة","أخرى"};
 String[] keys={"","customer_balance","discount","transfer","difference","settlement","other"};
 BigDecimal num(String s){String v=digits(s);if(v.isEmpty())return BigDecimal.ZERO;if(!v.matches("[0-9]{1,12}([.][0-9]{1,2})?"))throw new IllegalArgumentException("راجع المبلغ");return new BigDecimal(v);}
 static BigDecimal heldFromDelivered(BigDecimal gross,BigDecimal delivered){if(delivered.signum()<0||delivered.compareTo(gross)>0)throw new IllegalArgumentException("المورّد يتجاوز قيمة السند");return gross.subtract(delivered);}
 static int receiptDialogWidth(int screenDp){return Math.max(1,Math.min(700,screenDp-32));}
 static String csvCell(String v){String t=v.replaceFirst("^[\\p{Z}\\p{Cc}\\p{Cf}]+","");if(v.startsWith("\t")||v.startsWith("\r")||v.startsWith("\n")||!t.isEmpty()&&"=+-@＝＋－＠".indexOf(t.charAt(0))>=0)v="'"+v;return "\""+v.replace("\"","\"\"")+"\"";}
 class Line{
 LinearLayout box,fields;TextView summary;Button remove;boolean over;AutoCompleteTextView who;EditText ref,amount,hold,note,delivered;Spinner reason;TextView actual,heading;
 String customer(){return who.getText().toString().trim();}
 String reference(){return digits(ref.getText().toString());}
 }
 class Batch{
 Line current;boolean settlement,quick,editingDelivered,next;AlertDialog editor;List<Line> lines=new ArrayList<>();Map<String,Integer> customers=new LinkedHashMap<>();TextView total;Spinner currency;EditText day;LinearLayout group;
 String cur(){return money[currency.getSelectedItemPosition()];}
 List<JSONObject> saved;
 Batch(boolean mode){this(mode,false);}
 Batch(boolean mode,boolean single){
 settlement=mode;quick=single;saved=rows();photo="";
 LinearLayout homeBody=body;
 LinearLayout modal=null;
 ScrollView modalScroll=null;
 if(quick){
  modal=new LinearLayout(Main.this);modal.setOrientation(1);modal.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  modal.setPadding(dp(14),dp(2),dp(14),dp(8));
  modalScroll=new ScrollView(Main.this);modalScroll.setFillViewport(false);modalScroll.addView(modal);
  body=modal;page=3;
 }else{page=3;start(mode?"توريد المعلّقات":"تحصيل جماعي");}
 JSONArray arr=session.optJSONArray("customers");for(int i=0;i<arr.length();i++){JSONArray a=arr.optJSONArray(i);customers.put(a.optString(1)+" • "+a.optInt(0),a.optInt(0));}
 LinearLayout top=body;LinearLayout dates=quick?grid():null;Adaptive ad=quick?null:add(new Adaptive(265));body=quick?cell(dates,1):column(ad);if(quick)mini("التاريخ");else field("التاريخ");day=input("تاريخ الدفعة");if(quick)compact(day);day.setText(today());day.setTextDirection(View.TEXT_DIRECTION_LTR);day.setTextSize(14);day.setFocusable(false);
 day.setOnClickListener(v->{Calendar c=Calendar.getInstance();DatePickerDialog d=new DatePickerDialog(Main.this,(x,y,m,z)->{day.setText(String.format(Locale.US,"%04d-%02d-%02d",y,m+1,z));refresh();},c.get(1),c.get(2),c.get(5));d.getDatePicker().setMaxDate(System.currentTimeMillis());d.show();});
 body=quick?cell(dates,1.2f):column(ad);if(quick)mini("العملة");else field("العملة");currency=choices(new String[]{"ريال يمني","ريال سعودي","دولار أمريكي"});currency.setSelection(chosen);if(quick&&run>0&&runDay!=null)day.setText(runDay);if(quick){currency.setMinimumHeight(dp(44));((LinearLayout.LayoutParams)currency.getLayoutParams()).topMargin=dp(3);}body=top;
 if(mode)label("اترك رقم السند فارغًا للتوريد من الأقدم أولًا.",14,muted);
 if(!quick)second();LinearLayout screen=body;if(!quick)body=foot;
 total=label("",13,ink);total.setBackground(shape(0xffe3f6f0,12));total.setPadding(dp(4),dp(5),dp(4),dp(5));total.setGravity(Gravity.CENTER);total.setTypeface(Typeface.DEFAULT_BOLD);if(quick)total.setVisibility(8);body=screen;
 
 group=add(new LinearLayout(Main.this));group.setOrientation(1);
 line();currency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int i,long id){refresh();}public void onNothingSelected(AdapterView<?> p){}});

 // لا مرفقات في السندات: الصورة للإخلاء اليومي فقط
 if(quick){
  body=homeBody;
  TextView head=new TextView(Main.this);head.setText(run>0?"سند جديد  •  محفوظ "+run+(runLast.isEmpty()?"":"\nآخر سند: "+runLast):"سند تحصيل جديد");head.setTextSize(19);head.setTypeface(Typeface.DEFAULT_BOLD);head.setTextColor(ink);head.setGravity(Gravity.RIGHT);head.setPadding(dp(18),dp(16),dp(18),dp(2));
  editor=new AlertDialog.Builder(Main.this).setCustomTitle(head).setView(modalScroll)
   .setNegativeButton(run>0?"إنهاء":"إلغاء",(d,w)->{}).setPositiveButton("حفظ ← التالي",null).create();
  editor.setCanceledOnTouchOutside(false);
  editor.show();
  editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->commit());
  Line first=current;if(first!=null&&first.customer().isEmpty())first.who.postDelayed(()->{if(editor.isShowing()&&first.customer().isEmpty())first.who.performClick();},250);
  Window w=editor.getWindow();w.getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
  View host=root;Runnable resize=()->{if(!editor.isShowing())return;int available=host.getWidth();float density=getResources().getDisplayMetrics().density;if(available>0)w.setLayout(dp(receiptDialogWidth((int)(available/density))),-2);};
  host.post(resize);View.OnLayoutChangeListener fit=(v,l,t,r,b,ol,ot,orr,ob)->{if(r-l!=orr-ol)resize.run();};host.addOnLayoutChangeListener(fit);
  editor.setOnDismissListener(d->{host.removeOnLayoutChangeListener(fit);if(next){root.post(()->new Batch(false,true));return;}if(page==3){page=1;photo="";}if(run>0){String rd=runDay;run=0;runLast="";runDay=null;report(rd);toast("تم إدخال السندات");}});
  return;
 }
 body=foot;
 LinearLayout controls=add(new LinearLayout(Main.this));
 Button more=small("＋ عميل آخر",-1,true,()->nextLine());Button done=small("مراجعة وحفظ",-1,false,()->review());
 done.setBackground(shape(teal,12));done.setTextColor(Color.WHITE);
 for(Button b:new Button[]{more,done}){b.setTextSize(16);b.setTypeface(Typeface.DEFAULT_BOLD);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(b==done)lp.rightMargin=dp(8);controls.addView(b,lp);}body=screen;
 }
 void review(){
 if(!valid())return;
 try{List<JSONObject> data=calculate(true);StringBuilder text=new StringBuilder(day.getText().toString()+"   •   "+cur()+"\n"+total.getText()+"\n");
 for(JSONObject a:data){text.append("\n").append(a.getString("customer")).append("    ").append(a.getString("ref")).append("\n").append(settlement?"توريد ":"سند ").append(fmt(num(a.getString("amount"))));
 if(!settlement)text.append("    معلّق ").append(fmt(num(a.getString("pending"))));text.append("\n");}
 new AlertDialog.Builder(Main.this).setTitle("مراجعة الدفعة").setMessage(text.toString()).setNegativeButton("تعديل",null).setPositiveButton("حفظ على الجهاز",(d,w)->commit()).show();
 }catch(Exception e){toast("راجع بيانات الدفعة");}
 }
 void nextLine(){if(!valid())return;line();Line next=current;expand(next,next.who);next.who.post(()->{if(next==current&&next.who.isAttachedToWindow())next.who.performClick();});}
 void expand(Line selected,View target){
 current=selected;
 for(Line x:lines){boolean open=x==selected;x.fields.setVisibility(open?0:8);x.summary.setVisibility(open?8:0);
 x.summary.setText(x.customer()+"   •   "+x.reference()+"\n"+x.amount.getText()+" "+cur()+"     تعديل");
 x.heading.setTextColor(open?teal:muted);}
 target.requestFocus();target.post(()->{if(target.isAttachedToWindow())target.requestRectangleOnScreen(new Rect(0,0,target.getWidth(),target.getHeight()+dp(12)),true);});
 }
 boolean problem(Line l,TextView field,String msg){expand(l,field);field.setError(msg);toast(msg);return false;}
 boolean valid(){
 Set<String> used=new HashSet<>();for(JSONObject a:saved)if(type(a)==0&&cur().equals(a.optString("currency"))&&a.optInt("stage")>=0)used.add(a.optString("ref"));
 refresh();for(Line l:lines){
 if(!customers.containsKey(l.customer())){expand(l,l.who);l.who.post(()->l.who.performClick());return false;}
 if(!settlement&&l.reference().isEmpty())return problem(l,l.ref,"أدخل رقم السند");
 if(!settlement&&!used.add(l.reference()))return problem(l,l.ref,"رقم السند مكرر في هذه العملة");
 if(l.reference().length()>80)return problem(l,l.ref,"اختصر رقم السند");
 if(l.note.length()>1000)return problem(l,l.note,"اختصر الملاحظة");
 BigDecimal amt,held;
 try{amt=num(l.amount.getText().toString());if(amt.signum()<=0)throw new Exception();}catch(Exception e){return problem(l,l.amount,"أدخل مبلغًا موجبًا بمنزلتين عشريتين كحد أقصى");}
 try{held=num(l.hold.getText().toString());}catch(Exception e){return problem(l,l.hold,"راجع المبلغ المعلّق");}
 if(quick){try{if(heldFromDelivered(amt,num(l.delivered.getText().toString())).compareTo(held)!=0)return problem(l,l.delivered,"راجع المبلغ المورّد");}catch(Exception ex){return problem(l,l.delivered,"المبلغ المورّد يجب ألا يتجاوز قيمة السند");}}
 if(held.compareTo(amt)>0)return problem(l,l.hold,"المعلّق يتجاوز قيمة السند");
 if(held.signum()>0&&l.reason.getSelectedItemPosition()==0){expand(l,l.reason);l.reason.post(()->l.reason.performClick());toast("حدد سبب التعليق");return false;}
 if(settlement&&l.over)return problem(l,l.amount,"راجع الرصيد المتاح لهذا العميل والسند");
 }
 return true;
 }
 TextWatcher watch=new TextWatcher(){public void beforeTextChanged(CharSequence t,int a,int b,int c){}public void onTextChanged(CharSequence t,int a,int b,int c){}public void afterTextChanged(Editable t){refresh();}};
 void line(){
 LinearLayout main=body;Line l=new Line();l.box=new LinearLayout(Main.this);l.box.setOrientation(1);group.addView(l.box,new LinearLayout.LayoutParams(-1,-2));body=l.box;
 l.box.setBackground(shape(Color.WHITE,16));l.box.setPadding(dp(10),dp(6),dp(10),dp(13));
 ((LinearLayout.LayoutParams)l.box.getLayoutParams()).topMargin=dp(9);
 l.heading=label("",16,teal);l.heading.setTypeface(Typeface.DEFAULT_BOLD);
 l.summary=action("",false,()->expand(l,l.who));l.summary.setVisibility(8);
 l.heading.setOnClickListener(v->expand(l,l.who));
 l.fields=add(new LinearLayout(Main.this));l.fields.setOrientation(1);body=l.fields;
 
 LinearLayout r1=quick?grid():null;if(quick){l.heading.setVisibility(8);l.box.setBackground(null);l.box.setPadding(0,0,0,0);body=cell(r1,1.7f);mini("العميل");}else label("العميل",14,muted);l.who=add(new AutoCompleteTextView(Main.this));style(l.who,Color.WHITE,ink);if(quick)compact(l.who);l.who.setHint("اختر العميل  ▾");l.who.setThreshold(1);l.who.setSingleLine(true);l.who.setEllipsize(TextUtils.TruncateAt.END);
 l.who.setAdapter(new ArrayAdapter<String>(Main.this,android.R.layout.simple_dropdown_item_1line,new ArrayList<>(customers.keySet())));l.who.setFocusable(false);l.who.setOnClickListener(v->pickCustomer(l.who,customers.keySet(),()->{l.ref.requestFocus();((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(l.ref,0);}));
 if(quick){body=cell(r1,1);mini("رقم السند");}else label(settlement?"رقم السند المعلّق":"رقم السند",14,muted);l.ref=input(settlement?"فارغ للأقدم":quick?"0":"رقم السند");l.ref.setInputType(2);l.ref.setTextDirection(View.TEXT_DIRECTION_LTR);if(quick){compact(l.ref);l.ref.setGravity(Gravity.CENTER);body=l.fields;}
 LinearLayout fields=body;
 if(quick){LinearLayout r2=grid();body=cell(r2,1);mini("قيمة السند");l.amount=compact(input("0"));body=cell(r2,1);mini("المعلّق");l.hold=compact(input("0"));body=cell(r2,1);mini("المورّد");l.delivered=compact(input("0"));
  for(EditText e:new EditText[]{l.amount,l.hold,l.delivered}){e.setInputType(8194);e.setGravity(Gravity.CENTER);e.setTextDirection(View.TEXT_DIRECTION_LTR);}
  body=fields;
 }else{
 Adaptive amounts=add(new Adaptive(240));body=column(amounts);label(settlement?"مبلغ التوريد":"قيمة السند",14,muted);l.amount=input("0");l.amount.setInputType(8194);
 if(!settlement){body=column(amounts);label("المعلّق",14,muted);}l.hold=input("0");l.hold.setInputType(8194);
 body=fields;}
 if(quick){l.actual=label("",15,teal);style(l.actual,0xffe4f6ee,teal);l.actual.setTextSize(14);l.actual.setGravity(Gravity.CENTER);l.actual.setTypeface(Typeface.DEFAULT_BOLD);((LinearLayout.LayoutParams)l.actual.getLayoutParams()).topMargin=dp(10);
  LinearLayout r3=grid();body=cell(r3,1);l.reason=choices(reasons);l.reason.setMinimumHeight(dp(44));body=cell(r3,1.4f);l.note=compact(input("ملاحظات اختيارية"));body=fields;
  ((View)l.reason.getParent()).setVisibility(8);l.reason.setVisibility(8);
 }else{
 l.reason=choices(reasons);l.reason.setVisibility(8);if(settlement)l.hold.setVisibility(8);
 l.actual=label("",16,teal);style(l.actual,0xffe4f6ee,teal);l.actual.setTextSize(15);l.note=input("ملاحظات اختيارية");}
 l.who.setOnItemClickListener((p,v,i,id)->{l.ref.requestFocus();((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(l.ref,0);});
 l.who.setImeOptions(5);l.ref.setImeOptions(5);l.amount.setImeOptions(5);l.hold.setImeOptions(5);l.note.setImeOptions(6);l.note.setImeActionLabel("عميل آخر",6);
 l.ref.setOnEditorActionListener((v,id,e)->{if(id!=5)return false;l.amount.requestFocus();return true;});
 l.amount.setOnEditorActionListener((v,id,e)->{if(id!=5)return false;(settlement?l.note:l.hold).requestFocus();return true;});
 l.note.setOnEditorActionListener((v,id,e)->{if(id!=6)return false;if(quick)commit();else nextLine();return true;});
 if(quick)l.note.setImeActionLabel("حفظ السند",6);
 
 Button remove=action("حذف هذا البند",false,()->{if(lines.size()==1){toast("أبقِ بندًا واحدًا على الأقل");return;}new AlertDialog.Builder(Main.this).setMessage("حذف البند من الدفعة؟").setPositiveButton("حذف",(d,w)->{lines.remove(l);group.removeView(l.box);refresh();Line last=lines.get(lines.size()-1);expand(last,last.who);}).setNegativeButton("إلغاء",null).show();});
 l.remove=remove;remove.setTextColor(0xffa52b36);body=main;lines.add(l);current=l;
 for(EditText e:new EditText[]{l.who,l.ref,l.amount,l.hold})e.addTextChangedListener(watch);
 if(quick)l.delivered.addTextChangedListener(new TextWatcher(){
  public void beforeTextChanged(CharSequence t,int a,int c,int f){}public void onTextChanged(CharSequence t,int a,int b,int c){}
  public void afterTextChanged(Editable t){if(editingDelivered||!l.delivered.hasFocus())return;
   editingDelivered=true;try{BigDecimal held=heldFromDelivered(num(l.amount.getText().toString()),num(t.toString()));l.hold.setText(held.toPlainString());l.delivered.setError(null);}
   catch(Exception e){l.delivered.setError("راجع المبلغ المورّد");}finally{editingDelivered=false;}
  }});
 refresh();
 }
 List<JSONObject> eligible(Line l){
 List<JSONObject> out=new ArrayList<>();Integer partner=customers.get(l.customer());if(partner==null)return out;
 for(int i=saved.size()-1;i>=0;i--){JSONObject a=saved.get(i);if(type(a)==0&&a.optInt("stage")>=0&&a.optInt("partner")==partner&&cur().equals(a.optString("currency"))&&a.optString("date").compareTo(day.getText().toString())<=0&&(l.reference().isEmpty()||l.reference().equals(a.optString("ref"))))out.add(a);}
 Collections.sort(out,(a,b)->a.optString("date").compareTo(b.optString("date")));return out;
 }
 void refresh(){for(Line e:lines)e.remove.setVisibility(lines.size()==1?8:0);try{calculate(false);for(Line x:lines)if(x!=current)x.summary.setText(x.customer()+"   •   "+x.reference()+"\n"+x.amount.getText()+" "+cur()+"     تعديل");}catch(Exception e){total.setText("راجع المبالغ المدخلة");}}
 List<JSONObject> calculate(boolean strict)throws Exception{
 String batch=UUID.randomUUID().toString();Set<String> refs=new HashSet<>();Map<String,BigDecimal> rem=remaining(saved);List<JSONObject> result=new ArrayList<>();
 for(JSONObject a:saved)if(type(a)==0&&cur().equals(a.optString("currency"))&&a.optInt("stage")>=0)refs.add(a.optString("ref"));
 BigDecimal gross=BigDecimal.ZERO,pending=BigDecimal.ZERO;int i=0;
 for(Line l:lines){
 String tag="البند "+(++i);l.heading.setText(tag);String ref=l.reference();Integer partner=customers.get(l.customer());BigDecimal amount=num(l.amount.getText().toString()),hold=num(l.hold.getText().toString());
 if(strict&&(partner==null||amount.signum()<=0||(!settlement&&ref.isEmpty())))throw new IllegalArgumentException(tag+" • اختر العميل وأكمل السند والمبلغ");
 if(strict&&(ref.length()>80||l.note.length()>1000))throw new IllegalArgumentException(tag+" • اختصر المرجع أو الملاحظات");
 BigDecimal net=amount.subtract(hold);JSONArray allocations=new JSONArray();
 if(quick&&!editingDelivered&&l.delivered.getError()==null&&net.signum()>=0){
  String v=net.stripTrailingZeros().toPlainString();
  if(!v.equals(l.delivered.getText().toString())){
   editingDelivered=true;try{l.delivered.setText(v);l.delivered.setError(null);}finally{editingDelivered=false;}
  }
 }
 if(settlement){
 BigDecimal left=amount,available=BigDecimal.ZERO;
 for(JSONObject a:eligible(l)){String id=a.optString("uuid");BigDecimal v=rem.get(id);if(v.signum()<=0)continue;available=available.add(v);BigDecimal take=v.min(left);if(take.signum()>0){allocations.put(new JSONObject().put("source",id).put("ref",a.optString("ref")).put("amount",take.toPlainString()));rem.put(id,v.subtract(take));left=left.subtract(take);}}
 l.over=left.signum()>0;l.actual.setText("المتاح "+fmt(available)+"   •   "+(left.signum()>0?"المبلغ أكبر من المعلّق":"المتبقي "+fmt(available.subtract(amount))));
 if(strict&&left.signum()>0)throw new IllegalArgumentException(tag+" • المبلغ يتجاوز المعلّق المتاح");
 }else{
 l.reason.setVisibility(hold.signum()>0?0:8);if(quick)((View)l.reason.getParent()).setVisibility(hold.signum()>0?0:8);
 boolean dup=!ref.isEmpty()&&!refs.add(ref);
 {String bal=balance(idOf(l.customer()));l.actual.setText((bal.isEmpty()?"":bal+"\n")+(dup?"رقم السند مكرر":net.signum()<0?"المعلّق أكبر من السند":"التحصيل الفعلي   "+fmt(net)+" "+cur()));}
 if(strict&&(dup||net.signum()<0||hold.signum()>0&&l.reason.getSelectedItemPosition()==0))throw new IllegalArgumentException(tag+" • "+(dup?"رقم مكرر":net.signum()<0?"راجع المعلّق":"حدد سبب التعليق"));
 }
 gross=gross.add(amount);pending=pending.add(hold);
 if(strict)result.add(new JSONObject().put("uuid",UUID.randomUUID().toString()).put("batch",batch).put("line",i).put("kind",codes[settlement?5:0]).put("date",day.getText().toString()).put("currency",cur()).put("partner",partner).put("customer",l.customer()).put("amount",amount.toPlainString()).put("ref",ref).put("note",l.note.getText().toString()).put("pending",hold.toPlainString()).put("reason",hold.signum()>0?keys[l.reason.getSelectedItemPosition()]:"").put("actual",net.toPlainString()).put("allocations",allocations).put("mode",settlement?(ref.isEmpty()?"fifo":"specific"):"").put("photo",i==1?photo:""));
 }
 total.setText((lines.size()==1?"بند واحد":lines.size()+" بنود")+"  •  "+(settlement?"توريد ":"الفعلي ")+fmt(gross.subtract(pending))+" "+cur()+(settlement?"":"\nالسندات "+fmt(gross)+"   |   المعلّق "+fmt(pending)));
 return result;
 }
 void commit(){
 if(!active()){toast("انتهت الجلسة");return;}
 if(!valid())return;try{List<JSONObject> data=calculate(true);db.beginTransaction();try{for(JSONObject a:data)insertRecord(a,0);db.setTransactionSuccessful();}finally{db.endTransaction();}chosen=currency.getSelectedItemPosition();if(quick){JSONObject a=data.get(0);run++;runDay=day.getText().toString();runLast=a.optString("customer").replaceAll(" • [0-9]+$","")+"  "+fmt(num(a.optString("amount")))+" "+cur();next=true;editor.dismiss();toast("✓ حُفظ السند "+run);}else{home();toast("حُفظت الدفعة • "+data.size()+" بنود");}}
 catch(IllegalArgumentException e){toast(e.getMessage());}catch(Exception e){toast("تعذّر حفظ الدفعة");}
 }
 }
 Map<String,BigDecimal> remaining(List<JSONObject> saved){Map<String,BigDecimal> m=new HashMap<>();for(JSONObject a:saved)if(a.optInt("stage")>=0&&type(a)==0)m.put(a.optString("uuid"),num(a.optString("pending")));
 for(JSONObject a:saved)if(a.optInt("stage")>=0&&type(a)==5){JSONArray ar=a.optJSONArray("allocations");if(ar!=null)for(int i=0;i<ar.length();i++){JSONObject p=ar.optJSONObject(i);String id=p.optString("source");if(m.containsKey(id))m.put(id,m.get(id).subtract(num(p.optString("amount"))));}}return m;}

 void form(int k){page=3;photo="";start(types[k]);JSONArray customers=session.optJSONArray("customers");Map<String,Integer> ids=new LinkedHashMap<>();
 LinearLayout parent=panel(Color.WHITE);if(k==1)field("العميل");AutoCompleteTextView who=add(new AutoCompleteTextView(this));style(who,Color.WHITE,ink);who.setHint("ابحث عن العميل بالاسم أو الرقم");who.setThreshold(1);
 if(k<2){for(int i=0;i<customers.length();i++){JSONArray a=customers.optJSONArray(i);ids.put(a.optString(1)+" • "+a.optInt(0),a.optInt(0));}who.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_dropdown_item_1line,new ArrayList<String>(ids.keySet())));}else who.setVisibility(8);
 if(k==1){who.setFocusable(false);who.setOnClickListener(v->pickCustomer(who,ids.keySet(),()->{}));}field(k==1?"تاريخ المتابعة":"تاريخ الحركة");EditText date=input("تاريخ الحركة");date.setText(today());if(keepDay!=null){date.setText(keepDay);keepDay=null;}date.setFocusable(false);date.setOnClickListener(v->{Calendar c=Calendar.getInstance();DatePickerDialog d=new DatePickerDialog(this,(x,y,m,z)->date.setText(String.format(Locale.US,"%04d-%02d-%02d",y,m+1,z)),c.get(1),c.get(2),c.get(5));d.getDatePicker().setMaxDate(System.currentTimeMillis());d.show();});
 if(k>=3)field(k==4?"رقم سند المصروف":"رقم سند الإيداع");EditText ref=input(k==0?"رقم سند التحصيل":"رقم المستند");ref.setInputType(2);ref.setTextDirection(View.TEXT_DIRECTION_LTR);if(k==1||k==2)ref.setVisibility(8);
 body=parent;second();LinearLayout lastPanel=panel(Color.WHITE);if(k!=1)field("العملة");Spinner cur=choices(new String[]{"ريال يمني","ريال سعودي","دولار أمريكي"});cur.setSelection(chosen);if(k!=1)field(k==2?"مبلغ الإخلاء":k==3?"المبلغ المودع":"قيمة المصروف");EditText amount=input("المبلغ");amount.setInputType(8194);if(k==1){cur.setVisibility(8);amount.setVisibility(8);}
 if(k==1)field("نتيجة المتابعة");Spinner result=choices(outcomes);if(k!=1)result.setVisibility(8);
 field(k==4?"تفاصيل المصروف":"الملاحظات");EditText note=input(k==4?"بيان المصروف والجهة":"ملاحظات");note.setSingleLine(false);note.setMinLines(2);body=lastPanel;
 if(k==2){shots=new String[]{"",""};shotsRequired=true;shotPreview=new ImageView[2];shotHint=new TextView[2];
 TextView sum=label("",14,ink);style(sum,0xffe4f6ee,ink);sum.setTextSize(14);
 Runnable calc=()->{BigDecimal[] t=dayTotals(date.getText().toString(),money[cur.getSelectedItemPosition()]);
  sum.setText("تحصيل اليوم من هذا الهاتف ("+date.getText()+")\nالسندات "+fmt(t[0])+"   •   المعلّق "+fmt(t[1])+"\nالتحصيل الفعلي "+fmt(t[0].subtract(t[1]))+"   •   توريد معلّقات سابقة "+fmt(t[2])+"\nالمطلوب إخلاؤه: "+fmt(t[3])+" "+money[cur.getSelectedItemPosition()]);
  String was=amount.getTag()==null?"":(String)amount.getTag(),now=amount.getText().toString();if(now.isEmpty()||now.equals(was)){String v=t[3].signum()>0?t[3].toPlainString():"";amount.setTag(v);amount.setText(v);}};
 date.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence x,int a,int b,int c){}public void onTextChanged(CharSequence x,int a,int b,int c){}public void afterTextChanged(Editable e){calc.run();}});
 cur.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> v,View w,int i,long id){calc.run();}public void onNothingSelected(AdapterView<?> v){}});
 calc.run();
 photoSlot(0,"صورة إشعار الإخلاء");photoSlot(1,"صورة ورقة التحصيل اليومية");}
 LinearLayout screen=body;body=foot;action("حفظ "+types[k]+" على الجهاز",true,()->{if(!active()){toast("انتهت الجلسة");return;}try{
 String customer=who.getText().toString(),r=digits(ref.getText().toString()),a=digits(amount.getText().toString()),n=note.getText().toString().trim();
 if(k<2&&!ids.containsKey(customer)){who.performClick();return;}
 if((k==0||k>=3)&&r.isEmpty()||k==4&&n.isEmpty()||k==2&&(shots[0].isEmpty()||shots[1].isEmpty())){if((k==0||k>=3)&&r.isEmpty()){ref.requestFocus();ref.setError("أدخل الرقم");}else if(k==4&&n.isEmpty()){note.requestFocus();note.setError("أدخل البيان");}else{int miss=shots[0].isEmpty()?0:1;shotHint[miss].setTextColor(0xffb72828);shotHint[miss].setText((miss==0?"صورة إشعار الإخلاء":"صورة ورقة التحصيل")+" مطلوبة للحفظ");scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}return;}
 if(k!=1&&(!a.matches("[0-9]{1,12}([.][0-9]{1,2})?")||new BigDecimal(a).signum()<=0)){amount.requestFocus();amount.setError("راجع المبلغ");return;}
 if(r.length()>80||n.length()>1000){toast("اختصر المرجع أو الملاحظات");return;}
 String currency=k==1?"":money[cur.getSelectedItemPosition()];
 if(k==0)for(JSONObject b:rows()){if("receipt".equals(b.optString("kind"))&&r.equals(b.optString("ref"))&&currency.equals(b.optString("currency"))){toast("السند محفوظ مسبقًا");return;}}
 String id=UUID.randomUUID().toString();JSONObject data=new JSONObject().put("uuid",id).put("date",date.getText().toString()).put("kind",codes[k]).put("partner",k<2?ids.get(customer).intValue():0).put("customer",customer).put("amount",a).put("currency",currency).put("ref",r).put("note",n).put("photo",k==2?shots[0]+"|"+shots[1]:photo).put("result",k==1?new String[]{"payment_promise","no_answer","statement_request","account_objection","needs_visit"}[result.getSelectedItemPosition()]:"");
 insertRecord(data,0);if(k!=1)chosen=cur.getSelectedItemPosition();if(k==2){home();toast("✓ حُفظ الإخلاء مع الصورتين • يُرسل تلقائيًا مع المزامنة");autoTried=false;autoSync();return;}keepDay=date.getText().toString();form(k);toast("✓ حُفظ • أدخل التالي، أو ارجع للرئيسية");}catch(Exception e){toast("تعذّر الحفظ، راجع البيانات والمساحة");}});
 body=screen;}
 Button removePicture;
 String[] shots={"",""},shotTitle={"إشعار الإخلاء","ورقة التحصيل"};ImageView[] shotPreview;TextView[] shotHint;int slot;boolean shotsRequired=true;
 // مجموع اليوم من سجلات الهاتف: [السندات، المعلّق، توريد المعلقات، المطلوب إخلاؤه]
 // رفع صور التحصيل والإخلاء مباشرة بدون إدخال بيانات: تاريخ + صور، والمراجعة والإدخال في أودو
 void photoUpload(){page=3;photo="";start("رفع صور التحصيل والإخلاء");shots=new String[]{"",""};shotPreview=new ImageView[2];shotHint=new TextView[2];shotsRequired=false;
 label("صوّر ورقة التحصيل وإشعار الإخلاء وارفعها. تصل الصور إلى دفعة التحصيل في النظام، والإدخال والمراجعة تتم هناك.",15,muted);
 field("التاريخ");EditText date=input("التاريخ");date.setText(today());date.setFocusable(false);date.setTextDirection(View.TEXT_DIRECTION_LTR);
 date.setOnClickListener(v->{Calendar c=Calendar.getInstance();DatePickerDialog d=new DatePickerDialog(this,(x,y,m,z)->date.setText(String.format(Locale.US,"%04d-%02d-%02d",y,m+1,z)),c.get(1),c.get(2),c.get(5));d.getDatePicker().setMaxDate(System.currentTimeMillis());d.show();});
 photoSlot(1,"صورة ورقة التحصيل");photoSlot(0,"صورة إشعار الإخلاء");
 LinearLayout screen=body;body=foot;action("رفع الصور",true,()->{if(shots[0].isEmpty()&&shots[1].isEmpty()){toast("صوّر ورقة التحصيل أو إشعار الإخلاء أولًا");return;}
  try{String cur=session.optString("home_currency","YER");if(!Arrays.asList(money).contains(cur))cur="YER";
  JSONObject data=new JSONObject().put("uuid",UUID.randomUUID().toString()).put("date",date.getText().toString()).put("kind","clearance").put("partner",0).put("customer","").put("amount","0").put("currency",cur).put("ref","").put("note","صور التحصيل والإخلاء").put("photos_only",true).put("photo",shots[0]+"|"+shots[1]).put("result","");
  insertRecord(data,0);home();toast("✓ حُفظت الصور • جارٍ الرفع");autoTried=false;autoSync();}catch(Exception e){toast("تعذّر حفظ الصور، راجع مساحة الهاتف");}});
 body=screen;}
 BigDecimal[] dayTotals(String day,String cur){BigDecimal g=BigDecimal.ZERO,h=BigDecimal.ZERO,d=BigDecimal.ZERO;
 for(JSONObject a:rows()){if(a.optInt("stage")<0||!day.equals(a.optString("date"))||!cur.equals(a.optString("currency")))continue;int t=type(a);
  try{if(t==0){g=g.add(num(a.optString("amount")));h=h.add(num(a.optString("pending","0")));}else if(t==5)d=d.add(num(a.optString("amount")));}catch(Exception e){}}
 return new BigDecimal[]{g,h,d,g.subtract(h).add(d)};}
 void photoSlot(int i,String title){LinearLayout row=grid();row.setGravity(Gravity.CENTER_VERTICAL);((LinearLayout.LayoutParams)row.getLayoutParams()).topMargin=dp(12);LinearLayout back=body;body=row;
 shotTitle[i]=title.replace("صورة ","");shotHint[i]=label(title+(shotsRequired?" • مطلوبة":""),14,muted);shotHint[i].setTypeface(Typeface.DEFAULT_BOLD);
 Button cam=action("📷 تصوير",true,()->{slot=i;try{file("cam").mkdirs();startActivityForResult(new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).putExtra(android.provider.MediaStore.EXTRA_OUTPUT,UpdateFile.CAMERA).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION),20);}catch(Exception e){toast("لا يوجد تطبيق كاميرا");}});
 Button gal=action("المعرض",false,()->{slot=i;startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"),21);});
 for(int c=0;c<row.getChildCount();c++){View v=row.getChildAt(c);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(c==0?0:-2,-2,c==0?1:0);if(c>0)lp.setMarginStart(dp(6));v.setLayoutParams(lp);if(v instanceof Button){((Button)v).setMinHeight(dp(44));((Button)v).setPadding(dp(12),0,dp(12),0);}}
 body=back;shotPreview[i]=add(new ImageView(this));shotPreview[i].setAdjustViewBounds(true);shotPreview[i].setMaxHeight(dp(150));}
 Bitmap scaled(android.net.Uri u)throws Exception{BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(u)){BitmapFactory.decodeStream(in,null,o);}
 o.inJustDecodeBounds=false;o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>1800)o.inSampleSize*=2;try(InputStream in=getContentResolver().openInputStream(u)){return BitmapFactory.decodeStream(in,null,o);}}
 void gotShot(android.net.Uri u){try{Bitmap b=scaled(u);if(b==null)throw new IOException();ByteArrayOutputStream buf=new ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.JPEG,80,buf);if(buf.size()>3000000)throw new IOException();
 shots[slot]=android.util.Base64.encodeToString(buf.toByteArray(),2);shotPreview[slot].setImageBitmap(b);shotHint[slot].setTextColor(teal);shotHint[slot].setText("✓ "+shotTitle[slot]+" مرفقة");}catch(Exception e){toast("تعذّر قراءة الصورة");}}
 void pictureControls(){
 String hintText=hint.getText().toString();
 action("اختيار صورة من الهاتف",false,()->startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"),9));
 removePicture=action("إزالة الصورة",false,()->{photo="";preview.setImageDrawable(null);hint.setText(hintText);hint.setTextColor(muted);removePicture.setVisibility(8);});
 removePicture.setTextColor(0xffaa3540);removePicture.setVisibility(8);
 }
 String pendingCsv;
 void exportRecords(List<JSONObject> rows){
 if(!active())return;
 if(rows.isEmpty()){toast("لا توجد سجلات للتنزيل");return;}
 StringBuilder csv=new StringBuilder("\uFEFF");
 csvLine(csv,"نوع الحركة","العميل","رقم المستند","التاريخ","العملة","المبلغ","المعلّق","التحصيل الفعلي","توريد المعلّقات","حالة المزامنة","ملاحظات");
 for(JSONObject a:rows){
 int k=type(a);if(k<0)continue;String gross=a.optString("amount");
 String net=k==0?num(gross).subtract(num(a.optString("pending"))).toPlainString():"";
 csvLine(csv,types[k],a.optString("customer"),a.optString("ref"),a.optString("date"),a.optString("currency"),gross,k==0?a.optString("pending","0"):"",net,k==5?gross:"",stage(a),a.optString("note"));}
 pendingCsv=csv.toString();
 try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/csv").putExtra(Intent.EXTRA_TITLE,"ميدان-"+today()+".csv"),91);}
 catch(ActivityNotFoundException e){pendingCsv=null;toast("لا يوجد تطبيق لحفظ الملف");}
 }
 void csvLine(StringBuilder out,String... values){for(int i=0;i<values.length;i++){if(i>0)out.append(',');out.append(csvCell(values[i]));}out.append("\r\n");}
 protected void onActivityResult(int request,int status,Intent data){super.onActivityResult(request,status,data);
 if(request==91){String csv=pendingCsv;pendingCsv=null;if(status==RESULT_OK&&data!=null&&csv!=null&&active())try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){if(out==null)throw new IOException();out.write(csv.getBytes(java.nio.charset.StandardCharsets.UTF_8));out.flush();toast("حُفظ ملف السجل");}catch(Exception e){toast("تعذّر تنزيل السجل");}return;}if(request==77&&status==RESULT_OK&&data!=null){activate(data);return;}if(request==20||request==21){if(status==RESULT_OK&&page==3&&shotPreview!=null){if(request==20)gotShot(UpdateFile.CAMERA);else if(data!=null)gotShot(data.getData());}return;}if(page!=3||status!=RESULT_OK||data==null)return;try{BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;try(InputStream i=getContentResolver().openInputStream(data.getData())){BitmapFactory.decodeStream(i,null,o);}o.inJustDecodeBounds=false;o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>1800)o.inSampleSize*=2;Bitmap b;try(InputStream i=getContentResolver().openInputStream(data.getData())){b=BitmapFactory.decodeStream(i,null,o);}ByteArrayOutputStream buf=new ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.JPEG,84,buf);if(buf.size()>3000000)throw new IOException();photo=android.util.Base64.encodeToString(buf.toByteArray(),2);preview.setImageBitmap(b);hint.setTextColor(teal);hint.setText("تم إرفاق الصورة");removePicture.setVisibility(0);}catch(Exception e){toast("تعذّر قراءة الصورة");}}
 public void onBackPressed(){if(busy)return;if(page==3)new AlertDialog.Builder(this).setMessage("تجاهل الإدخال الحالي؟").setPositiveButton("تجاهل",(d,w)->home()).setNegativeButton("متابعة",null).show();else if(page==2&&returnTo!=null)returnTo.run();else if(page==2)home();else finish();}
}
