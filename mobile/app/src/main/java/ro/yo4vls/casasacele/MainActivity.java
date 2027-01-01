package ro.yo4vls.casasacele;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.provider.MediaStore;
import android.util.Base64;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final String V11_SHA="7215d231354e63cbfd5b484e4a9df6214df461b0ea4bc507299003363d7ba560";
    private static final String V10_SHA="dfe38d115fe10178feffe75f8e68344521f562341b36a22266591113bb74c859";
    private static final String V9_SHA="e9080078f0250b2c6c8c65c3359c64f9fb0eb560d8b4226242aac94517add624";
    private static final String V8_SHA="b9e55d3484d65ea83251eda0b30f89238786c1c4baf8806ca729f48407ae3329";
    private static final String V7_SHA="513d9552a229237cd6c4c4b2fd670b162a74c3d25f3f9b357d4a717f46957337";
    private static final String V6_SHA="6ed179fbe35faf92946711966c0aa4c80d36fdedbac5104997eaa9980c89f463";
    private static final String V5_SHA="dc795dacd6b264d22a471ed13ad7f845552a9eb04306880ec5280ac8b58c5393";
    private static final String V4_SHA="f2b7539ab3b8a2f556df06fda3688c7884ab59b9ff784c7fa71267f0334a79e0";
    private static final String ORIGIN="https://casa-sacele.local/";
    private static final int MODEL=10,PICK_JSON=11,EXPORT=12,CAPTURE=13, MAX_MODEL=2500000,MAX_HA=4000000;
    private static final int BG=0xffedf0e9,INK=0xff223b2e,GREEN=0xff345a41,MUTED=0xff607469,WHITE=0xfffbfcf9;
    private WebView web; private ScrollView dashboard; private LinearLayout root,bar,bottom,grid; private TextView title,status;
    private ValueCallback<Uri[]> chooser; private byte[] pendingPhotoExport; private String pendingExport, pendingModule="model",haBase="",haToken="";
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private final ExecutorService cameraExecutor=Executors.newSingleThreadExecutor();
    private final ExecutorService live9Executor=Executors.newSingleThreadExecutor();
    private final android.os.Handler live9Handler=new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean live9Active=false,live9Busy=false,activityResumed9=false;
    private volatile long live9Generation=0;
    private volatile HttpsURLConnection live9Connection;
    private int live9Interval=30;
    private final Runnable live9Tick=this::pollLive9;
    private volatile long cameraGeneration=0;
    private volatile HttpsURLConnection cameraConnection;
    private boolean modelLoaded,modelV5,modelV6,modelV7,modelV8,modelV9,modelV10,modelV11,webReady,showingDashboard=true; private int columns=0;
    private final String[][] modules={
      {"ops11","▦","Administrare V11","Lucrări, energie, senzori, backup"},{"yard10","▧","Proprietate V10","Curte, PV, radio și trasee"},{"live9","●","Casa Live","Stări HA · plan 2D/3D"},{"studio","◈","Studio 3D","Mobilier și finisaje"},{"survey8","▩","Releveu foto","Repere vizuale locale"},{"walk8","↗","Tur interior","Persoana întâi"},{"sun8","☀","Studiu solar","Iluminare prin ferestre"},{"renovation8","▤","Renovări","Înainte / după și materiale"},{"model","▣","Model 2D / 3D","Plan și proprietate"},{"editor","✎","Editor","Camere, obiecte, cote"},{"tour","◈","Tur interior","Deplasare geometrică"},{"section","▤","Secțiuni","Vizualizare verticală"},
      {"ha5","⌂","Home Assistant","Entități și control"},{"energy5","⚡","Energie","Citiri și istoric"},{"thermal","♨","Încălzire","Pierderi estimate"},{"history","↗","Temperaturi","Istoric local"},
      {"wifi","⌁","Rețea Wi-Fi","Hartă de semnal"},{"camera","◉","Supraveghere","Vizibilitate 2D"},{"radio","⌖","Radio","Antene și inventar"},{"meteo","☀","Meteo","Date senzori"},
      {"yard","✿","Curte","Amenajări"},{"routes","⊞","Instalații","Trasee conceptuale"},{"inventory","▦","Inventar","Echipamente"},{"inspection","✓","Inspecție","Fișe și mentenanță"},
      {"budget","₤","Devize","Cantități și costuri"},{"scenarios","◇","Variante","Scenarii independente"},{"projects","▢","Proiecte","Import și export"},{"photos","▩","Fotografii","Fișe și camere"},{"measure","⌗","Măsurare foto","Referință planară"},{"video","▶","Video live","MJPEG prin HA"},{"dynamic","♨","Termic dinamic","Scenariu RC"},{"radio6","⌖","Export RF","GeoJSON local"}};
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private TextView text(String s,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;}
    private Button btn(String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(INK);b.setOnClickListener(v->action.run());return b;}
    @Override public void onCreate(Bundle saved){super.onCreate(saved);root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(BG);root.setOnApplyWindowInsetsListener((v,i)->{if(android.os.Build.VERSION.SDK_INT>=30){android.graphics.Insets a=i.getInsets(android.view.WindowInsets.Type.systemBars());v.setPadding(a.left,a.top,a.right,a.bottom);}return i;});
      bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(dp(16),dp(5),dp(8),dp(5));title=text("Casa Săcele",22,INK,true);bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));bar.addView(btn("Setări",this::settings));root.addView(bar,new LinearLayout.LayoutParams(-1,-2));
      dashboard=new ScrollView(this);dashboard.setFillViewport(true);root.addView(dashboard,new LinearLayout.LayoutParams(-1,0,1));
      web=new WebView(this);web.setVisibility(View.GONE);root.addView(web,new LinearLayout.LayoutParams(-1,0,1));
      bottom=new LinearLayout(this);bottom.setGravity(Gravity.CENTER);bottom.setBackgroundColor(WHITE);for(String[] a:new String[][]{{"Acasă","home"},{"Model","model"},{"Tehnic","inventory"},{"Salvează","save"}}){Button b=btn(a[0],()->{switch(a[1]){case "home":home();break;case "save":save();break;default:showModule(a[1]);}});bottom.addView(b,new LinearLayout.LayoutParams(0,-2,1));}root.addView(bottom,new LinearLayout.LayoutParams(-1,-2));setContentView(root);
      setupWeb();root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob)->{int n=gridColumns();if(n!=columns&&showingDashboard)buildDashboard();});
      File f=new File(getFilesDir(),"model.html");if(f.exists()){try(InputStream in=new java.io.FileInputStream(f)){openModel(readBounded(in,MAX_MODEL));}catch(Exception e){toast("Importă din nou modelul privat.");}}home();
    }
    private int gridColumns(){int width=root!=null&&root.getWidth()>0?root.getWidth():getResources().getDisplayMetrics().widthPixels;int w=Math.round(width/getResources().getDisplayMetrics().density);return w>=1050?5:w>=730?4:w>=490?3:2;}
    private void buildDashboard(){columns=gridColumns();dashboard.removeAllViews();LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(16),dp(8),dp(16),dp(20));dashboard.addView(body,new ScrollView.LayoutParams(-1,-2));
      LinearLayout hero=new LinearLayout(this);hero.setOrientation(LinearLayout.VERTICAL);hero.setPadding(dp(18),dp(18),dp(18),dp(14));hero.setBackground(shape(GREEN,18));TextView h=text("Proprietatea ta,\nîntr-un singur loc.",25,WHITE,true);hero.addView(h);status=text(modelLoaded?(modelV11?"Model V11 încărcat local":modelV10?"Model V10 încărcat · importă V11":modelV9?"Model V9 încărcat · importă V11":modelV8?"Model V8 încărcat · importă V11":modelV7?"Model V7 încărcat · importă V11":modelV6?"Model V6 încărcat · importă V11":modelV5?"Model V5 încărcat · importă V11":"Model V4 încărcat · importă V11 pentru toate modulele"):"Importă modelul privat pentru a începe",14,0xffd5e7d9,false);status.setPadding(0,dp(9),0,dp(12));hero.addView(status);Button z=btn(modelLoaded?"Deschide modelul":"Importă modelul",()->{if(modelLoaded)showModule("model");else chooseModel();});hero.addView(z,new LinearLayout.LayoutParams(-1,-2));body.addView(hero,new LinearLayout.LayoutParams(-1,-2));TextView l=text("Module",18,INK,true);l.setPadding(0,dp(17),0,dp(9));body.addView(l);grid=new LinearLayout(this);grid.setOrientation(LinearLayout.VERTICAL);body.addView(grid);
      for(int i=0;i<modules.length;i+=columns){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.TOP);grid.addView(row,new LinearLayout.LayoutParams(-1,-2));for(int j=0;j<columns;j++){int k=i+j;LinearLayout cell=new LinearLayout(this);cell.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(108),1);lp.setMargins(dp(4),dp(4),dp(4),dp(4));row.addView(cell,lp);if(k>=modules.length){cell.setVisibility(View.INVISIBLE);continue;}String[] m=modules[k];cell.setBackground(shape(WHITE,13));cell.setPadding(dp(12),dp(10),dp(10),dp(8));TextView ic=text(m[1],24,GREEN,true);cell.addView(ic);TextView name=text(m[2],14,INK,true);name.setMaxLines(2);cell.addView(name);TextView sub=text(m[3],11,MUTED,false);sub.setMaxLines(2);cell.addView(sub);cell.setContentDescription(m[2]+", "+m[3]);cell.setClickable(true);cell.setFocusable(true);cell.setOnClickListener(v->showModule(m[0]));}}
      TextView footer=text("Offline • date locale • v0.9.0 beta",12,MUTED,false);footer.setPadding(0,dp(14),0,0);body.addView(footer);}
    private void home(){stopLive9(true);stopStream();showingDashboard=true;dashboard.setVisibility(View.VISIBLE);web.setVisibility(View.GONE);title.setText("Casa Săcele");buildDashboard();}
    private void showModule(String id){stopLive9(true);stopStream();if(modelLoaded&&id.equals("ops11")&&!modelV11){toast("Importă modelul V11 pentru administrare.");chooseModel();return;}if(modelLoaded&&id.equals("yard10")&&!modelV10&&!modelV11){toast("Importă modelul V10 pentru proprietate.");chooseModel();return;}if(modelLoaded&&id.equals("live9")&&!modelV9&&!modelV10&&!modelV11){toast("Importă modelul V9 pentru Casa Live.");chooseModel();return;}if(modelLoaded&&(id.equals("survey8")||id.equals("walk8")||id.equals("sun8")||id.equals("renovation8"))&&!modelV8&&!modelV9&&!modelV10&&!modelV11){toast("Importă modelul V8 pentru aceste module.");chooseModel();return;}if(modelLoaded&&id.equals("studio")&&!modelV7&&!modelV8&&!modelV9&&!modelV10&&!modelV11){toast("Importă modelul V7 pentru Studio 3D.");chooseModel();return;}if(!modelLoaded){toast("Importă întâi modelul privat.");chooseModel();return;}showingDashboard=false;dashboard.setVisibility(View.GONE);web.setVisibility(View.VISIBLE);pendingModule=id;String name=id;for(String[] m:modules)if(m[0].equals(id))name=m[2];title.setText(name);if(webReady)navigate(id);}
    private void navigate(String id){String js="if(window.casaOpen){window.casaOpen("+JSONObject.quote(id)+");}else{var e=document.getElementById('techPanel');if(e)e.scrollIntoView();}";web.evaluateJavascript(js,null);}
    private void save(){if(!modelLoaded){toast("Niciun model încărcat.");return;}web.evaluateJavascript("document.getElementById('saveLocal')?.click()",null);toast("Salvare solicitată în proiect.");}
    private void settings(){new AlertDialog.Builder(this).setTitle("Setări").setItems(new String[]{"Import model privat V11","Import / export configurație JSON","Conectare Home Assistant (HTTPS)","Deconectare HA / ștergere token","Despre și confidențialitate"},(d,w)->{switch(w){case 0:chooseModel();break;case 1:showModule("projects");break;case 2:configureHA();break;case 3:stopLive9(true);stopStream();haBase="";haToken="";toast("Sesiune HA închisă.");break;case 4:new AlertDialog.Builder(this).setTitle("Casa Săcele 0.11.0 beta").setMessage("Modelul și configurația sunt locale. APK-ul nu conține planul real. Doar modelul verificat prin SHA-256 poate fi executat. HA folosește HTTPS, fără redirecționări. Senzorii și simulările nu sunt calibrați automat.").setPositiveButton("Închide",null).show();break;}}).show();}
    private void setupWeb(){web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);web.getSettings().setAllowFileAccess(false);web.getSettings().setAllowContentAccess(true);web.getSettings().setAllowFileAccessFromFileURLs(false);web.getSettings().setAllowUniversalAccessFromFileURLs(false);web.getSettings().setBlockNetworkLoads(true);web.getSettings().setSupportMultipleWindows(false);web.getSettings().setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
      web.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}@Override public void onPageFinished(WebView v,String url){webReady=true;if(!showingDashboard)navigate(pendingModule);}});
      web.setWebChromeClient(new WebChromeClient(){@Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){if(!modelLoaded)return false;if(chooser!=null)chooser.onReceiveValue(null);chooser=cb;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(i,PICK_JSON);return true;}catch(Exception e){chooser.onReceiveValue(null);chooser=null;return false;}}@Override public boolean onJsConfirm(WebView v,String url,String message,android.webkit.JsResult result){new AlertDialog.Builder(MainActivity.this).setMessage(message).setPositiveButton("Da",(d,w)->result.confirm()).setNegativeButton("Nu",(d,w)->result.cancel()).setOnCancelListener(d->result.cancel()).show();return true;}});web.addJavascriptInterface(new Bridge(),"CasaAndroid");}
    private void chooseModel(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,MODEL);}
    private static byte[] readBounded(InputStream in,int max)throws Exception{if(in==null)throw new IllegalArgumentException("Fișier indisponibil");ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>max)throw new IllegalArgumentException("Fișier prea mare");out.write(b,0,n);}return out.toByteArray();}
    private static String hash(byte[] bytes)throws Exception{StringBuilder s=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))s.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return s.toString();}
    private boolean trusted(String s){return V11_SHA.equals(s)||V10_SHA.equals(s)||V9_SHA.equals(s)||V8_SHA.equals(s)||V7_SHA.equals(s)||V6_SHA.equals(s)||V5_SHA.equals(s)||V4_SHA.equals(s);}
    private void openModel(byte[] bytes)throws Exception{stopLive9(false);stopStream();String sha=hash(bytes);if(!trusted(sha))throw new SecurityException("Model neautorizat: folosește HTML-ul original V4/V5/V6/V7/V8/V9/V10/V11.");modelLoaded=true;modelV5=V5_SHA.equals(sha);modelV6=V6_SHA.equals(sha);modelV7=V7_SHA.equals(sha);modelV8=V8_SHA.equals(sha);modelV9=V9_SHA.equals(sha);modelV10=V10_SHA.equals(sha);modelV11=V11_SHA.equals(sha);webReady=false;web.loadDataWithBaseURL(ORIGIN,new String(bytes,StandardCharsets.UTF_8),"text/html","UTF-8",ORIGIN);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==CAPTURE){if(result==RESULT_OK&&data!=null&&data.getExtras()!=null){Object item=data.getExtras().get("data");if(item instanceof Bitmap){try{callback("casaPhotoResult",true,photoData((Bitmap)item));}catch(Exception e){callback("casaPhotoResult",false,"Imaginea nu a putut fi comprimată.");}}else callback("casaPhotoResult",false,"Camera nu a trimis o miniatură. Importă fotografia din galerie.");}else callback("casaPhotoResult",false,"Captură anulată.");return;}Uri uri=data==null?null:data.getData();if(request==PICK_JSON){if(chooser!=null){chooser.onReceiveValue(result==RESULT_OK&&uri!=null?new Uri[]{uri}:null);chooser=null;}return;}if(request==EXPORT){String value=pendingExport;byte[] image=pendingPhotoExport;pendingExport=null;pendingPhotoExport=null;if(result==RESULT_OK&&uri!=null&&(value!=null||image!=null)){try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new IllegalStateException("Destinație indisponibilă");out.write(image!=null?image:value.getBytes(StandardCharsets.UTF_8));toast("Fișier salvat.");}catch(Exception e){toast("Exportul a eșuat.");}}return;}if(request==MODEL&&result==RESULT_OK&&uri!=null){try(InputStream in=getContentResolver().openInputStream(uri)){byte[] bytes=readBounded(in,MAX_MODEL);if(!trusted(hash(bytes)))throw new SecurityException("Model neautorizat.");try(FileOutputStream out=openFileOutput("model.html",MODE_PRIVATE)){out.write(bytes);}openModel(bytes);home();toast("Model privat importat.");}catch(Exception e){toast(e.getMessage()==null?"Import eșuat":e.getMessage());}}}
    private void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    private String checkedBase(String base)throws Exception{URI u=new URI(base.trim());if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getQuery()!=null||u.getFragment()!=null)throw new SecurityException("URL HTTPS invalid.");return u.toString().replaceAll("/+$","");}
    private void checkToken(String t){if(t==null||t.isEmpty()||t.length()>4096||t.contains("\n")||t.contains("\r"))throw new SecurityException("Token invalid.");}
    private void configureHA(){LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(20),dp(10),dp(20),dp(4));EditText url=new EditText(this);url.setHint("https://ha.exemplu.ro");url.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);url.setText(haBase);content.addView(url);EditText token=new EditText(this);token.setHint("Token (numai în sesiune)");token.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);content.addView(token);TextView n=text("Tokenul nu este salvat. Conectare directă HTTPS la instanța ta.",12,MUTED,false);content.addView(n);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Home Assistant").setView(content).setPositiveButton("Conectează",null).setNegativeButton("Anulează",null).create();dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(x->{try{String b=checkedBase(url.getText().toString()),t=token.getText().toString().trim();checkToken(t);stopLive9(true);stopStream();haBase=b;haToken=t;token.setText("");dialog.dismiss();refreshHA();}catch(Exception e){token.setError(e.getMessage());}}));dialog.show();}
    private void refreshHA(){if(!modelLoaded){toast("Importă întâi modelul.");return;}if(haToken.isEmpty()){configureHA();return;}readHA(haBase,haToken);}
    private void callback(String fn,boolean ok,String payload){runOnUiThread(()->{if(modelLoaded&&!isFinishing())web.evaluateJavascript("window."+fn+"?.("+ok+","+JSONObject.quote(payload)+")",null);});}
    private void readHA(String base,String token){executor.execute(()->{try{String b=checkedBase(base);checkToken(token);String json=requestHA(b,token,"/api/states",null);new JSONArray(json);callback("haLiveResult",true,json);}catch(Exception e){callback("haLiveResult",false,safeError(e));}});}
    private String safeError(Exception e){return e.getClass().getSimpleName()+": "+String.valueOf(e.getMessage()).replaceAll("https?://\\S+","[URL]");}
    private String requestHA(String base,String token,String path,String body)throws Exception{HttpsURLConnection connection=null;try{connection=(HttpsURLConnection)new URL(base+path).openConnection();connection.setConnectTimeout(12000);connection.setReadTimeout(15000);connection.setInstanceFollowRedirects(false);connection.setRequestMethod(body==null?"GET":"POST");connection.setRequestProperty("Authorization","Bearer "+token);connection.setRequestProperty("Accept","application/json");if(body!=null){connection.setDoOutput(true);connection.setRequestProperty("Content-Type","application/json");try(OutputStream out=connection.getOutputStream()){out.write(body.getBytes(StandardCharsets.UTF_8));}}int code=connection.getResponseCode();if(code!=200&&code!=201)throw new IllegalStateException("HTTP "+code);try(InputStream in=connection.getInputStream()){return new String(readBounded(in,MAX_HA),StandardCharsets.UTF_8);}}finally{if(connection!=null)connection.disconnect();}}
    private String reduceStates9(String json)throws Exception {
      JSONArray src=new JSONArray(json),out=new JSONArray();
      for(int i=0;i<src.length()&&out.length()<4000;i++){JSONObject a=src.optJSONObject(i);if(a==null)continue;String id=a.optString("entity_id",""),state=a.optString("state","");
        if(id.length()>120||!id.matches("[a-z_]+\\.[a-z0-9_]+"))continue;
        JSONObject b=new JSONObject(),attrs=new JSONObject(),old=a.optJSONObject("attributes");
        if(old!=null){attrs.put("unit_of_measurement",short9(old.optString("unit_of_measurement",""),20));attrs.put("friendly_name",short9(old.optString("friendly_name",id),80));}
        b.put("entity_id",id).put("state",short9(state,80)).put("last_updated",short9(a.optString("last_updated",""),45)).put("attributes",attrs);out.put(b);
      }return out.toString();
    }
    private static String short9(String s,int n){return s.length()>n?s.substring(0,n):s;}
    private void emitLive9(boolean ok,String payload){if(modelLoaded&&(modelV9||modelV10||modelV11)&&webReady&&!showingDashboard&&!isFinishing())web.evaluateJavascript("window.casaLive9Result?.("+ok+","+JSONObject.quote(payload)+")",null);}
    private void stopLive9(boolean notify){live9Active=false;live9Generation++;live9Handler.removeCallbacks(live9Tick);HttpsURLConnection c=live9Connection;if(c!=null)c.disconnect();if(notify&&modelLoaded&&(modelV9||modelV10||modelV11)&&webReady&&!isFinishing())web.evaluateJavascript("window.casaLive9Stopped?.()",null);}
    private void startLive9(int interval){if(!modelLoaded||(!modelV9&&!modelV10&&!modelV11)||!webReady||showingDashboard||!activityResumed9)return;stopLive9(false);
      if(haToken.isEmpty()){emitLive9(false,"Conectează HA, apoi pornește din nou citirea.");configureHA();return;}
      live9Interval=interval==15||interval==60?interval:30;live9Active=true;live9Handler.post(live9Tick);
    }
    private String requestLive9(String base,String token,long gen)throws Exception {
      HttpsURLConnection c=(HttpsURLConnection)new URL(base+"/api/states").openConnection();live9Connection=c;
      try{if(gen!=live9Generation)throw new IllegalStateException("Stopped");c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(15000);c.setRequestMethod("GET");c.setRequestProperty("Authorization","Bearer "+token);c.setRequestProperty("Accept","application/json");if(c.getResponseCode()!=200)throw new IllegalStateException("HTTP");try(InputStream in=c.getInputStream()){return new String(readBounded(in,MAX_HA),StandardCharsets.UTF_8);}}
      finally{if(live9Connection==c)live9Connection=null;c.disconnect();}
    }
    private void pollLive9(){if(!live9Active||!activityResumed9||showingDashboard||haToken.isEmpty())return;
      if(live9Busy){live9Handler.postDelayed(live9Tick,1000);return;}
      live9Busy=true;final long gen=live9Generation;final String base=haBase,token=haToken;
      live9Executor.execute(()->{String value;boolean success;try{checkToken(token);value=reduceStates9(requestLive9(checkedBase(base),token,gen));success=true;}catch(Exception e){value="Citirea HTTPS a eșuat ("+e.getClass().getSimpleName()+"). Verifică URL, certificatul și sesiunea.";success=false;}
        final String result=value;final boolean ok=success;runOnUiThread(()->{live9Busy=false;if(!live9Active||gen!=live9Generation||!activityResumed9||showingDashboard||isFinishing())return;
          emitLive9(ok,result);live9Handler.removeCallbacks(live9Tick);live9Handler.postDelayed(live9Tick,live9Interval*1000L);
        });
      });
    }
    private void controlHA(String entity){if(!modelLoaded||entity==null||!entity.matches("(light|switch)\\.[a-z0-9_]+")){toast("Control permis doar pentru light/switch.");return;}if(haToken.isEmpty()){configureHA();return;}String domain=entity.substring(0,entity.indexOf('.'));String[] actions={"Pornește","Oprește"};new AlertDialog.Builder(this).setTitle("Control Home Assistant").setMessage("Entitate: "+entity+". Alege acțiunea într-o comandă explicită.").setPositiveButton(actions[0],(d,w)->confirmCommand(entity,domain,"turn_on",actions[0])).setNegativeButton(actions[1],(d,w)->confirmCommand(entity,domain,"turn_off",actions[1])).setNeutralButton("Anulează",null).show();}
    private void confirmCommand(String entity,String domain,String action,String label){new AlertDialog.Builder(this).setTitle(label+" "+entity+"?").setMessage("Aceasta va schimba starea dispozitivului real.").setNegativeButton("Anulează",null).setPositiveButton("Confirm",(d,w)->{String b=haBase,t=haToken;if(t.isEmpty()){toast("Sesiune HA închisă.");return;}executor.execute(()->{try{String payload=new JSONObject().put("entity_id",entity).toString();requestHA(checkedBase(b),t,"/api/services/"+domain+"/"+action,payload);callback("haControlResult",true,label+" "+entity);}catch(Exception e){callback("haControlResult",false,safeError(e));}});}).show();}
    private void exportText(String name,String value,String mime){if(!modelLoaded||value==null||value.getBytes(StandardCharsets.UTF_8).length>("Casa-backup-V11.json".equals(name)?4000000:MAX_MODEL))return;runOnUiThread(()->{if(pendingExport!=null||pendingPhotoExport!=null)return;pendingExport=value;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType(mime).addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,name);try{startActivityForResult(i,EXPORT);}catch(Exception e){pendingExport=null;toast("Selector fișiere indisponibil.");}});}
    private String photoData(Bitmap raw)throws Exception{int w=raw.getWidth(),h=raw.getHeight();float scale=Math.min(1f,640f/Math.max(w,h));Bitmap b=Bitmap.createScaledBitmap(raw,Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)),true);try{for(int quality=70;quality>=15;quality-=10){ByteArrayOutputStream o=new ByteArrayOutputStream();if(!b.compress(Bitmap.CompressFormat.JPEG,quality,o))throw new IllegalStateException("JPEG");String d="data:image/jpeg;base64,"+Base64.encodeToString(o.toByteArray(),Base64.NO_WRAP);if(d.length()<=105000)return d;}throw new IllegalStateException("Imagine prea mare");}finally{if(b!=raw)b.recycle();}}
    private void capturePhoto(){try{startActivityForResult(new Intent(MediaStore.ACTION_IMAGE_CAPTURE),CAPTURE);}catch(Exception e){callback("casaPhotoResult",false,"Aplicația camerei indisponibilă. Importă din galerie.");}}
    private void exportPhoto(String data){if(data==null||!data.startsWith("data:image/jpeg;base64,")||data.length()>105000)return;try{byte[] bytes=Base64.decode(data.substring(23),Base64.DEFAULT);runOnUiThread(()->{if(pendingExport!=null||pendingPhotoExport!=null)return;pendingPhotoExport=bytes;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("image/jpeg").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"Casa-fotografie.jpg");try{startActivityForResult(i,EXPORT);}catch(Exception e){pendingPhotoExport=null;toast("Export indisponibil.");}});}catch(Exception e){toast("Imagine invalidă.");}}
    private void cameraStatus(long gen,String status){runOnUiThread(()->{if(gen==cameraGeneration&&modelLoaded&&!isFinishing())web.evaluateJavascript("window.casaCameraStatus?.("+JSONObject.quote(status)+")",null);});}
    private void cameraFrame(long gen,String entity,byte[] jpg){if(jpg.length>1000000||jpg.length<4||gen!=cameraGeneration)return;String data="data:image/jpeg;base64,"+Base64.encodeToString(jpg,Base64.NO_WRAP);runOnUiThread(()->{if(gen==cameraGeneration&&modelLoaded&&!isFinishing())web.evaluateJavascript("window.casaCameraFrame?.("+JSONObject.quote(entity)+","+JSONObject.quote(data)+")",null);});}
    private void stopStream(){cameraGeneration++;HttpsURLConnection c=cameraConnection;cameraConnection=null;if(c!=null)c.disconnect();}
    private void startStream(String entity,boolean snapshot){if(entity==null||!entity.matches("camera\\.[a-z0-9_]+")){toast("Entitate camera invalidă.");return;}if(haToken.isEmpty()){configureHA();toast("Conectează HA, apoi pornește din nou camera.");return;}stopStream();final long gen=cameraGeneration;final String b=haBase,t=haToken;cameraExecutor.execute(()->{HttpsURLConnection c=null;try{if(gen!=cameraGeneration)return;c=(HttpsURLConnection)new URL(checkedBase(b)+(snapshot?"/api/camera_proxy/":"/api/camera_proxy_stream/")+entity).openConnection();cameraConnection=c;c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(18000);c.setRequestProperty("Authorization","Bearer "+t);c.setRequestProperty("Accept",snapshot?"image/jpeg,image/png":"multipart/x-mixed-replace,image/jpeg");int code=c.getResponseCode();if(code!=200)throw new IllegalStateException("HTTP "+code);String ct=String.valueOf(c.getContentType());if(!snapshot&&!ct.toLowerCase(java.util.Locale.ROOT).contains("multipart/")&&!ct.toLowerCase(java.util.Locale.ROOT).contains("image/jpeg"))throw new IllegalStateException("Sursa nu oferă MJPEG");try(InputStream in=new java.io.BufferedInputStream(c.getInputStream())){if(snapshot){byte[] a=readBounded(in,4000000);Bitmap bitmap=BitmapFactory.decodeByteArray(a,0,a.length);if(bitmap==null)throw new IllegalStateException("Fotogramă invalidă");String d=photoData(bitmap);bitmap.recycle();cameraFrame(gen,entity,Base64.decode(d.substring(23),Base64.DEFAULT));cameraStatus(gen,"Fotogramă primită");}else{ByteArrayOutputStream frame=new ByteArrayOutputStream();int prev=-1,x;boolean active=false;long last=0;cameraStatus(gen,"Flux MJPEG conectat");while(gen==cameraGeneration&&(x=in.read())!=-1){if(!active){if(prev==0xff&&x==0xd8){frame.reset();frame.write(0xff);frame.write(0xd8);active=true;}}else{frame.write(x);if(frame.size()>1000000){active=false;frame.reset();}else if(prev==0xff&&x==0xd9){long now=android.os.SystemClock.elapsedRealtime();if(now-last>=500){cameraFrame(gen,entity,frame.toByteArray());last=now;}active=false;frame.reset();}}prev=x;}if(gen==cameraGeneration)cameraStatus(gen,"Flux încheiat de sursă");}}}catch(Exception e){cameraStatus(gen,"Camera: "+safeError(e));}finally{if(c!=null)c.disconnect();if(gen==cameraGeneration)cameraConnection=null;}});}
    @Override protected void onResume(){super.onResume();activityResumed9=true;}
    @Override protected void onPause(){activityResumed9=false;stopLive9(true);super.onPause();stopStream();}
    private void openRadioIoT(){for(String pkg:new String[]{"ro.radioiot.control","ro.radioiot.control.preview12"}){Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i!=null){try{startActivity(i);return;}catch(Exception ignored){}}}toast("Radio & IoT Control Center nu este instalat sau nu este disponibil.");}
    private class Bridge {
      @JavascriptInterface public void openRadioIoT(){runOnUiThread(()->MainActivity.this.openRadioIoT());}
      @JavascriptInterface public void exportJson(String value){MainActivity.this.exportText("Casa-Sacele-V11-config.json",value,"application/json");}
      @JavascriptInterface public void exportText(String name,String value,String mime){if(name!=null&&name.matches("[A-Za-z0-9_-]+\\.csv")&&"text/csv".equals(mime))MainActivity.this.exportText(name,value,mime);}
      @JavascriptInterface public void readStates(String base,String token){if(modelLoaded)readHA(base,token);}
      @JavascriptInterface public void capturePhoto(){runOnUiThread(()->MainActivity.this.capturePhoto());}
      @JavascriptInterface public void exportPhoto(String data){MainActivity.this.exportPhoto(data);}
      @JavascriptInterface public void exportDocument(String name,String value,String mime){if((("Casa-antene.geojson".equals(name)||"Casa-antene-V10.geojson".equals(name))&&"application/geo+json".equals(mime))||(("Casa-legatura-RF-V10.json".equals(name)||"Casa-backup-V11.json".equals(name))&&"application/json".equals(mime)))MainActivity.this.exportText(name,value,mime);}
      @JavascriptInterface public void startCameraStream(String entity,boolean snapshot){runOnUiThread(()->MainActivity.this.startStream(entity,snapshot));}
      @JavascriptInterface public void stopCameraStream(){runOnUiThread(()->MainActivity.this.stopStream());}
      @JavascriptInterface public void startLive9(int interval){runOnUiThread(()->MainActivity.this.startLive9(interval));}
      @JavascriptInterface public void stopLive9(){runOnUiThread(()->MainActivity.this.stopLive9(false));}
      @JavascriptInterface public void configureHA(){runOnUiThread(()->MainActivity.this.configureHA());}
      @JavascriptInterface public void refreshHA(){runOnUiThread(()->MainActivity.this.refreshHA());}
      @JavascriptInterface public void controlHA(String entity){runOnUiThread(()->MainActivity.this.controlHA(entity));}
    }
    @Override public void onBackPressed(){if(!showingDashboard){web.evaluateJavascript("(()=>{let d=document.getElementById('walkDialog');if(d&&!d.hidden){d.hidden=true;return true}return false})()",v->{if(!"true".equals(v))home();});}else new AlertDialog.Builder(this).setMessage("Închizi aplicația? Salvează întâi proiectul.").setPositiveButton("Închide",(d,w)->finish()).setNegativeButton("Rămâi",null).show();}
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);if(showingDashboard)buildDashboard();}
    @Override protected void onDestroy(){modelLoaded=false;haToken="";haBase="";stopStream();cameraExecutor.shutdownNow();executor.shutdownNow();if(chooser!=null)chooser.onReceiveValue(null);if(web!=null){web.removeJavascriptInterface("CasaAndroid");web.destroy();}super.onDestroy();}
}
