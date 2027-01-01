package ro.yo4vls.casasacele;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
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
    private static final String TRUSTED_SHA = "f2b7539ab3b8a2f556df06fda3688c7884ab59b9ff784c7fa71267f0334a79e0";
    private static final String ORIGIN = "https://casa-sacele.local/";
    private static final int MODEL = 10, PICK_JSON = 11, EXPORT = 12;
    private static final int MAX_MODEL = 1_500_000, MAX_HA = 4_000_000;
    private WebView web;
    private TextView welcome;
    private ValueCallback<Uri[]> chooser;
    private String pendingExport;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private boolean modelLoaded;
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Color.rgb(237,240,233));
        root.setOnApplyWindowInsetsListener((v,insets)->{ if(android.os.Build.VERSION.SDK_INT>=30){android.graphics.Insets a=insets.getInsets(android.view.WindowInsets.Type.systemBars());v.setPadding(a.left,a.top,a.right,a.bottom);}return insets;});
        LinearLayout bar = new LinearLayout(this); bar.setGravity(Gravity.CENTER_VERTICAL); bar.setPadding(12,4,12,4);
        TextView title = new TextView(this); title.setText("Casa Săcele"); title.setTextSize(20); title.setTextColor(Color.rgb(36,53,43)); title.setTypeface(null,1); bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        Button load = new Button(this); load.setText("Import model"); load.setOnClickListener(v->chooseModel()); bar.addView(load);
        root.addView(bar,new LinearLayout.LayoutParams(-1,-2));
        welcome = new TextView(this); welcome.setText("Proiect privat, offline\n\nImportă fișierul Casa-Sacele-V4-privat.html primit separat. Aplicația verifică integritatea modelului înainte de deschidere. Planul și inventarul nu sunt incluse în codul public.\n\nDupă import, proiectul rămâne pe acest dispozitiv."); welcome.setTextSize(17); welcome.setPadding(28,32,28,32); root.addView(welcome,new LinearLayout.LayoutParams(-1,-2));
        web = new WebView(this); web.setVisibility(View.GONE); root.addView(web,new LinearLayout.LayoutParams(-1,0,1)); setContentView(root);
        web.getSettings().setJavaScriptEnabled(true); web.getSettings().setDomStorageEnabled(true); web.getSettings().setAllowFileAccess(false); web.getSettings().setAllowContentAccess(true); web.getSettings().setAllowFileAccessFromFileURLs(false); web.getSettings().setAllowUniversalAccessFromFileURLs(false); web.getSettings().setBlockNetworkLoads(true); web.getSettings().setSupportMultipleWindows(false); web.getSettings().setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        web.setWebViewClient(new WebViewClient(){ @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r){return true;} });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){if(!modelLoaded)return false;if(chooser!=null)chooser.onReceiveValue(null);chooser=cb;Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(intent,PICK_JSON);return true;}catch(Exception e){chooser.onReceiveValue(null);chooser=null;return false;}}
            @Override public boolean onJsConfirm(WebView v,String url,String message,android.webkit.JsResult result){new AlertDialog.Builder(MainActivity.this).setMessage(message).setPositiveButton("Da",(d,w)->result.confirm()).setNegativeButton("Nu",(d,w)->result.cancel()).setOnCancelListener(d->result.cancel()).show();return true;}
        });
        web.addJavascriptInterface(new Bridge(),"CasaAndroid");
        File f=new File(getFilesDir(),"model.html");if(f.exists()){try(InputStream in=new java.io.FileInputStream(f)){openModel(readBounded(in,MAX_MODEL));}catch(Exception e){toast("Modelul local nu poate fi deschis. Importă-l din nou.");}}
    }
    private void chooseModel(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,MODEL);}
    private static byte[] readBounded(InputStream in,int max)throws Exception{if(in==null)throw new IllegalArgumentException("Fișier indisponibil");ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>max)throw new IllegalArgumentException("Fișier prea mare");out.write(b,0,n);}return out.toByteArray();}
    private static String hash(byte[] bytes)throws Exception {StringBuilder s=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))s.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return s.toString();}
    private void openModel(byte[] bytes)throws Exception{if(!TRUSTED_SHA.equals(hash(bytes)))throw new SecurityException("Fișierul nu este modelul V4 autorizat. Descarcă din nou fișierul original.");modelLoaded=true;welcome.setVisibility(View.GONE);web.setVisibility(View.VISIBLE);web.loadDataWithBaseURL(ORIGIN,new String(bytes,StandardCharsets.UTF_8),"text/html","UTF-8",ORIGIN);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);Uri uri=data==null?null:data.getData();if(request==PICK_JSON){if(chooser!=null){chooser.onReceiveValue(result==RESULT_OK&&uri!=null?new Uri[]{uri}:null);chooser=null;}return;}if(request==EXPORT){String value=pendingExport;pendingExport=null;if(result==RESULT_OK&&uri!=null&&value!=null){try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new IllegalStateException("Destinație indisponibilă");out.write(value.getBytes(StandardCharsets.UTF_8));toast("Proiect JSON salvat.");}catch(Exception e){toast("Exportul a eșuat.");}}return;}if(request==MODEL&&result==RESULT_OK&&uri!=null){try(InputStream in=getContentResolver().openInputStream(uri)){byte[] bytes=readBounded(in,MAX_MODEL);if(!TRUSTED_SHA.equals(hash(bytes)))throw new SecurityException("Model neautorizat: folosește fișierul V4 original.");try(FileOutputStream out=openFileOutput("model.html",MODE_PRIVATE)){out.write(bytes);}openModel(bytes);}catch(Exception e){toast(e.getMessage()==null?"Import eșuat":e.getMessage());}}}
    private void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    private void callback(boolean ok,String payload){runOnUiThread(()->{if(modelLoaded&&!isFinishing())web.evaluateJavascript("window.haLiveResult("+ok+","+JSONObject.quote(payload)+")",null);});}
    private class Bridge {
        @JavascriptInterface public void exportJson(String value){if(!modelLoaded||value==null||value.length()>MAX_MODEL)return;runOnUiThread(()->{if(pendingExport!=null)return;pendingExport=value;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"Casa-Sacele-V4-config.json");try{startActivityForResult(i,EXPORT);}catch(Exception e){pendingExport=null;toast("Nu se poate deschide selectorul de fișiere.");}});}
        @JavascriptInterface public void readStates(String base,String token){if(!modelLoaded)return;executor.execute(()->{HttpsURLConnection connection=null;try{URI u=new URI(base);if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getQuery()!=null||u.getFragment()!=null||token==null||token.length()>4096||token.contains("\n")||token.contains("\r"))throw new SecurityException("URL HTTPS sau token invalid.");String path=u.toString().replaceAll("/+$","")+"/api/states";connection=(HttpsURLConnection)new URL(path).openConnection();connection.setConnectTimeout(12000);connection.setReadTimeout(15000);connection.setInstanceFollowRedirects(false);connection.setRequestMethod("GET");connection.setRequestProperty("Authorization","Bearer "+token);connection.setRequestProperty("Accept","application/json");int code=connection.getResponseCode();if(code!=200)throw new IllegalStateException("HTTP "+code);String json;try(InputStream in=connection.getInputStream()){json=new String(readBounded(in,MAX_HA),StandardCharsets.UTF_8);}new JSONArray(json);callback(true,json);}catch(Exception e){callback(false,e.getClass().getSimpleName()+": "+String.valueOf(e.getMessage()).replaceAll("https?://\\S+","[URL]"));}finally{if(connection!=null)connection.disconnect();}});}
    }
    @Override public void onBackPressed(){if(modelLoaded){web.evaluateJavascript("(()=>{let d=document.getElementById('walkDialog');if(d&&!d.hidden){d.hidden=true;return true}return false})()",v->{if(!"true".equals(v))new AlertDialog.Builder(this).setMessage("Închizi aplicația? Salvează înainte modificările.").setPositiveButton("Închide",(d,w)->finish()).setNegativeButton("Rămâi",null).show();});}else super.onBackPressed();}
    @Override protected void onDestroy(){modelLoaded=false;executor.shutdownNow();if(chooser!=null)chooser.onReceiveValue(null);if(web!=null){web.removeJavascriptInterface("CasaAndroid");web.destroy();}super.onDestroy();}
}
