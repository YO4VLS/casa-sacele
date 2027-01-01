package ro.yo4vls.casasacele;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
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
    private static final String V5_SHA="dc795dacd6b264d22a471ed13ad7f845552a9eb04306880ec5280ac8b58c5393";
    private static final String V4_SHA="f2b7539ab3b8a2f556df06fda3688c7884ab59b9ff784c7fa71267f0334a79e0";
    private static final String ORIGIN="https://casa-sacele.local/";
    private static final int MODEL=10,PICK_JSON=11,EXPORT=12, MAX_MODEL=1500000,MAX_HA=4000000;
    private static final int BG=0xffedf0e9,INK=0xff223b2e,GREEN=0xff345a41,MUTED=0xff607469,WHITE=0xfffbfcf9;
    private WebView web; private ScrollView dashboard; private LinearLayout root,bar,bottom,grid; private TextView title,status;
    private ValueCallback<Uri[]> chooser; private String pendingExport, pendingModule="model",haBase="",haToken="";
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private boolean modelLoaded,modelV5,webReady,showingDashboard=true; private int columns=0;
    private final String[][] modules={
      {"model","▣","Model 2D / 3D","Plan și proprietate"},{"editor","✎","Editor","Camere, obiecte, cote"},{"tour","◈","Tur interior","Deplasare geometrică"},{"section","▤","Secțiuni","Vizualizare verticală"},
      {"ha5","⌂","Home Assistant","Entități și control"},{"energy5","⚡","Energie","Citiri și istoric"},{"thermal","♨","Încălzire","Pierderi estimate"},{"history","↗","Temperaturi","Istoric local"},
      {"wifi","⌁","Rețea Wi-Fi","Hartă de semnal"},{"camera","◉","Supraveghere","Vizibilitate 2D"},{"radio","⌖","Radio","Antene și inventar"},{"meteo","☀","Meteo","Date senzori"},
      {"yard","✿","Curte","Amenajări"},{"routes","⊞","Instalații","Trasee conceptuale"},{"inventory","▦","Inventar","Echipamente"},{"inspection","✓","Inspecție","Fișe și mentenanță"},
      {"budget","₤","Devize","Cantități și costuri"},{"scenarios","◇","Variante","Scenarii independente"},{"projects","▢","Proiecte","Import și export"}};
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
      LinearLayout hero=new LinearLayout(this);hero.setOrientation(LinearLayout.VERTICAL);hero.setPadding(dp(18),dp(18),dp(18),dp(14));hero.setBackground(shape(GREEN,18));TextView h=text("Proprietatea ta,\nîntr-un singur loc.",25,WHITE,true);hero.addView(h);status=text(modelLoaded?(modelV5?"Model V5 încărcat local":"Model V4 încărcat · importă V5 pentru toate modulele"):"Importă modelul privat pentru a începe",14,0xffd5e7d9,false);status.setPadding(0,dp(9),0,dp(12));hero.addView(status);Button z=btn(modelLoaded?"Deschide modelul":"Importă modelul",()->{if(modelLoaded)showModule("model");else chooseModel();});hero.addView(z,new LinearLayout.LayoutParams(-1,-2));body.addView(hero,new LinearLayout.LayoutParams(-1,-2));TextView l=text("Module",18,INK,true);l.setPadding(0,dp(17),0,dp(9));body.addView(l);grid=new LinearLayout(this);grid.setOrientation(LinearLayout.VERTICAL);body.addView(grid);
      for(int i=0;i<modules.length;i+=columns){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.TOP);grid.addView(row,new LinearLayout.LayoutParams(-1,-2));for(int j=0;j<columns;j++){int k=i+j;LinearLayout cell=new LinearLayout(this);cell.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(108),1);lp.setMargins(dp(4),dp(4),dp(4),dp(4));row.addView(cell,lp);if(k>=modules.length){cell.setVisibility(View.INVISIBLE);continue;}String[] m=modules[k];cell.setBackground(shape(WHITE,13));cell.setPadding(dp(12),dp(10),dp(10),dp(8));TextView ic=text(m[1],24,GREEN,true);cell.addView(ic);TextView name=text(m[2],14,INK,true);name.setMaxLines(2);cell.addView(name);TextView sub=text(m[3],11,MUTED,false);sub.setMaxLines(2);cell.addView(sub);cell.setContentDescription(m[2]+", "+m[3]);cell.setClickable(true);cell.setFocusable(true);cell.setOnClickListener(v->showModule(m[0]));}}
      TextView footer=text("Offline • date locale • v0.5.0 beta",12,MUTED,false);footer.setPadding(0,dp(14),0,0);body.addView(footer);}
    private void home(){showingDashboard=true;dashboard.setVisibility(View.VISIBLE);web.setVisibility(View.GONE);title.setText("Casa Săcele");buildDashboard();}
    private void showModule(String id){if(!modelLoaded){toast("Importă întâi modelul privat.");chooseModel();return;}showingDashboard=false;dashboard.setVisibility(View.GONE);web.setVisibility(View.VISIBLE);pendingModule=id;String name=id;for(String[] m:modules)if(m[0].equals(id))name=m[2];title.setText(name);if(webReady)navigate(id);}
    private void navigate(String id){String js="if(window.casaOpen){window.casaOpen("+JSONObject.quote(id)+");}else{var e=document.getElementById('techPanel');if(e)e.scrollIntoView();}";web.evaluateJavascript(js,null);}
    private void save(){if(!modelLoaded){toast("Niciun model încărcat.");return;}web.evaluateJavascript("document.getElementById('saveLocal')?.click()",null);toast("Salvare solicitată în proiect.");}
    private void settings(){new AlertDialog.Builder(this).setTitle("Setări").setItems(new String[]{"Import model privat V5","Import / export configurație JSON","Conectare Home Assistant (HTTPS)","Deconectare HA / ștergere token","Despre și confidențialitate"},(d,w)->{switch(w){case 0:chooseModel();break;case 1:showModule("projects");break;case 2:configureHA();break;case 3:haBase="";haToken="";toast("Sesiune HA închisă.");break;case 4:new AlertDialog.Builder(this).setTitle("Casa Săcele 0.5.0 beta").setMessage("Modelul și configurația sunt locale. APK-ul nu conține planul real. Doar modelul verificat prin SHA-256 poate fi executat. HA folosește HTTPS, fără redirecționări. Senzorii și simulările nu sunt calibrați automat.").setPositiveButton("Închide",null).show();break;}}).show();}
    private void setupWeb(){web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);web.getSettings().setAllowFileAccess(false);web.getSettings().setAllowContentAccess(true);web.getSettings().setAllowFileAccessFromFileURLs(false);web.getSettings().setAllowUniversalAccessFromFileURLs(false);web.getSettings().setBlockNetworkLoads(true);web.getSettings().setSupportMultipleWindows(false);web.getSettings().setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
      web.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}@Override public void onPageFinished(WebView v,String url){webReady=true;if(!showingDashboard)navigate(pendingModule);}});
      web.setWebChromeClient(new WebChromeClient(){@Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){if(!modelLoaded)return false;if(chooser!=null)chooser.onReceiveValue(null);chooser=cb;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(i,PICK_JSON);return true;}catch(Exception e){chooser.onReceiveValue(null);chooser=null;return false;}}@Override public boolean onJsConfirm(WebView v,String url,String message,android.webkit.JsResult result){new AlertDialog.Builder(MainActivity.this).setMessage(message).setPositiveButton("Da",(d,w)->result.confirm()).setNegativeButton("Nu",(d,w)->result.cancel()).setOnCancelListener(d->result.cancel()).show();return true;}});web.addJavascriptInterface(new Bridge(),"CasaAndroid");}
    private void chooseModel(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,MODEL);}
    private static byte[] readBounded(InputStream in,int max)throws Exception{if(in==null)throw new IllegalArgumentException("Fișier indisponibil");ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>max)throw new IllegalArgumentException("Fișier prea mare");out.write(b,0,n);}return out.toByteArray();}
    private static String hash(byte[] bytes)throws Exception{StringBuilder s=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))s.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return s.toString();}
    private boolean trusted(String s){return V5_SHA.equals(s)||V4_SHA.equals(s);}
    private void openModel(byte[] bytes)throws Exception{String sha=hash(bytes);if(!trusted(sha))throw new SecurityException("Model neautorizat: folosește HTML-ul original V4/V5.");modelLoaded=true;modelV5=V5_SHA.equals(sha);webReady=false;web.loadDataWithBaseURL(ORIGIN,new String(bytes,StandardCharsets.UTF_8),"text/html","UTF-8",ORIGIN);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);Uri uri=data==null?null:data.getData();if(request==PICK_JSON){if(chooser!=null){chooser.onReceiveValue(result==RESULT_OK&&uri!=null?new Uri[]{uri}:null);chooser=null;}return;}if(request==EXPORT){String value=pendingExport;pendingExport=null;if(result==RESULT_OK&&uri!=null&&value!=null){try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new IllegalStateException("Destinație indisponibilă");out.write(value.getBytes(StandardCharsets.UTF_8));toast("Fișier salvat.");}catch(Exception e){toast("Exportul a eșuat.");}}return;}if(request==MODEL&&result==RESULT_OK&&uri!=null){try(InputStream in=getContentResolver().openInputStream(uri)){byte[] bytes=readBounded(in,MAX_MODEL);if(!trusted(hash(bytes)))throw new SecurityException("Model neautorizat.");try(FileOutputStream out=openFileOutput("model.html",MODE_PRIVATE)){out.write(bytes);}openModel(bytes);home();toast("Model privat importat.");}catch(Exception e){toast(e.getMessage()==null?"Import eșuat":e.getMessage());}}}
    private void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    private String checkedBase(String base)throws Exception{URI u=new URI(base.trim());if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getQuery()!=null||u.getFragment()!=null)throw new SecurityException("URL HTTPS invalid.");return u.toString().replaceAll("/+$","");}
    private void checkToken(String t){if(t==null||t.isEmpty()||t.length()>4096||t.contains("\n")||t.contains("\r"))throw new SecurityException("Token invalid.");}
    private void configureHA(){LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(20),dp(10),dp(20),dp(4));EditText url=new EditText(this);url.setHint("https://ha.exemplu.ro");url.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);url.setText(haBase);content.addView(url);EditText token=new EditText(this);token.setHint("Token (numai în sesiune)");token.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);content.addView(token);TextView n=text("Tokenul nu este salvat. Conectare directă HTTPS la instanța ta.",12,MUTED,false);content.addView(n);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Home Assistant").setView(content).setPositiveButton("Conectează",null).setNegativeButton("Anulează",null).create();dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(x->{try{String b=checkedBase(url.getText().toString()),t=token.getText().toString().trim();checkToken(t);haBase=b;haToken=t;token.setText("");dialog.dismiss();refreshHA();}catch(Exception e){token.setError(e.getMessage());}}));dialog.show();}
    private void refreshHA(){if(!modelLoaded){toast("Importă întâi modelul.");return;}if(haToken.isEmpty()){configureHA();return;}readHA(haBase,haToken);}
    private void callback(String fn,boolean ok,String payload){runOnUiThread(()->{if(modelLoaded&&!isFinishing())web.evaluateJavascript("window."+fn+"?.("+ok+","+JSONObject.quote(payload)+")",null);});}
    private void readHA(String base,String token){executor.execute(()->{try{String b=checkedBase(base);checkToken(token);String json=requestHA(b,token,"/api/states",null);new JSONArray(json);callback("haLiveResult",true,json);}catch(Exception e){callback("haLiveResult",false,safeError(e));}});}
    private String safeError(Exception e){return e.getClass().getSimpleName()+": "+String.valueOf(e.getMessage()).replaceAll("https?://\\S+","[URL]");}
    private String requestHA(String base,String token,String path,String body)throws Exception{HttpsURLConnection connection=null;try{connection=(HttpsURLConnection)new URL(base+path).openConnection();connection.setConnectTimeout(12000);connection.setReadTimeout(15000);connection.setInstanceFollowRedirects(false);connection.setRequestMethod(body==null?"GET":"POST");connection.setRequestProperty("Authorization","Bearer "+token);connection.setRequestProperty("Accept","application/json");if(body!=null){connection.setDoOutput(true);connection.setRequestProperty("Content-Type","application/json");try(OutputStream out=connection.getOutputStream()){out.write(body.getBytes(StandardCharsets.UTF_8));}}int code=connection.getResponseCode();if(code!=200&&code!=201)throw new IllegalStateException("HTTP "+code);try(InputStream in=connection.getInputStream()){return new String(readBounded(in,MAX_HA),StandardCharsets.UTF_8);}}finally{if(connection!=null)connection.disconnect();}}
    private void controlHA(String entity){if(!modelLoaded||entity==null||!entity.matches("(light|switch)\\.[a-z0-9_]+")){toast("Control permis doar pentru light/switch.");return;}if(haToken.isEmpty()){configureHA();return;}String domain=entity.substring(0,entity.indexOf('.'));String[] actions={"Pornește","Oprește"};new AlertDialog.Builder(this).setTitle("Control Home Assistant").setMessage("Entitate: "+entity+". Alege acțiunea într-o comandă explicită.").setPositiveButton(actions[0],(d,w)->confirmCommand(entity,domain,"turn_on",actions[0])).setNegativeButton(actions[1],(d,w)->confirmCommand(entity,domain,"turn_off",actions[1])).setNeutralButton("Anulează",null).show();}
    private void confirmCommand(String entity,String domain,String action,String label){new AlertDialog.Builder(this).setTitle(label+" "+entity+"?").setMessage("Aceasta va schimba starea dispozitivului real.").setNegativeButton("Anulează",null).setPositiveButton("Confirm",(d,w)->{String b=haBase,t=haToken;if(t.isEmpty()){toast("Sesiune HA închisă.");return;}executor.execute(()->{try{String payload=new JSONObject().put("entity_id",entity).toString();requestHA(checkedBase(b),t,"/api/services/"+domain+"/"+action,payload);callback("haControlResult",true,label+" "+entity);}catch(Exception e){callback("haControlResult",false,safeError(e));}});}).show();}
    private void exportText(String name,String value,String mime){if(!modelLoaded||value==null||value.length()>MAX_MODEL)return;runOnUiThread(()->{if(pendingExport!=null)return;pendingExport=value;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType(mime).addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,name);try{startActivityForResult(i,EXPORT);}catch(Exception e){pendingExport=null;toast("Selector fișiere indisponibil.");}});}
    private class Bridge {
      @JavascriptInterface public void exportJson(String value){MainActivity.this.exportText("Casa-Sacele-V5-config.json",value,"application/json");}
      @JavascriptInterface public void exportText(String name,String value,String mime){if(name!=null&&name.matches("[A-Za-z0-9_-]+\\.csv")&&"text/csv".equals(mime))MainActivity.this.exportText(name,value,mime);}
      @JavascriptInterface public void readStates(String base,String token){if(modelLoaded)readHA(base,token);}
      @JavascriptInterface public void configureHA(){runOnUiThread(()->MainActivity.this.configureHA());}
      @JavascriptInterface public void refreshHA(){runOnUiThread(()->MainActivity.this.refreshHA());}
      @JavascriptInterface public void controlHA(String entity){runOnUiThread(()->MainActivity.this.controlHA(entity));}
    }
    @Override public void onBackPressed(){if(!showingDashboard){web.evaluateJavascript("(()=>{let d=document.getElementById('walkDialog');if(d&&!d.hidden){d.hidden=true;return true}return false})()",v->{if(!"true".equals(v))home();});}else new AlertDialog.Builder(this).setMessage("Închizi aplicația? Salvează întâi proiectul.").setPositiveButton("Închide",(d,w)->finish()).setNegativeButton("Rămâi",null).show();}
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);if(showingDashboard)buildDashboard();}
    @Override protected void onDestroy(){modelLoaded=false;haToken="";haBase="";executor.shutdownNow();if(chooser!=null)chooser.onReceiveValue(null);if(web!=null){web.removeJavascriptInterface("CasaAndroid");web.destroy();}super.onDestroy();}
}
