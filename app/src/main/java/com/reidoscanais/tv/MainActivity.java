package com.reidoscanais.tv;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import android.net.Uri;
import android.text.*;

public class MainActivity extends Activity {
  final int gold=0xffedbd54, bg=0xff101010;
  static final String GLOBOSP_URL="https://rdcanais.run/globosp";
  LinearLayout root,main,nav;
  String page="Início";
  String[] names={"Arena Sports","Cine Max","News 24","Mundo Kids","Nature","Music Live","Studio Series","Cinema Classics","Drama Studio"};
  String[] cats={"Esportes","Filmes","Notícias","Infantil","Documentários","Música","Séries","Filmes","Séries"};
  int[] colors={0xff1e563c,0xff4c2e60,0xff234d78,0xff98652b,0xff35594c,0xff73334e,0xff33445e,0xff634329,0xff54334d};
  String[] ids, current, next;
  String status="Carregando catálogo...";
  boolean playing=false;
  void loadCatalog(){
    new Thread(()->{
      java.net.HttpURLConnection c=null;
      try{
        c=(java.net.HttpURLConnection)new java.net.URL("https://api.reidoscanais.love/channels").openConnection();
        c.setConnectTimeout(10000);c.setReadTimeout(15000);
        java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
        try(java.io.InputStream in=c.getInputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){out.write(buf,0,n);if(out.size()>8000000)throw new java.io.IOException("Catálogo muito grande");}}
        org.json.JSONArray a=new org.json.JSONObject(out.toString("UTF-8")).getJSONArray("data");
        int n=a.length();if(n==0)throw new java.io.IOException("Catálogo vazio");
        String[] nn=new String[n],cc=new String[n],ii=new String[n],now=new String[n],later=new String[n];int[] co=new int[n];
        for(int i=0;i<n;i++){org.json.JSONObject x=a.getJSONObject(i);nn[i]=x.optString("name");cc[i]=x.optString("category");ii[i]=x.optString("id",nn[i]);co[i]=0xff30303a;
          org.json.JSONObject ep=x.optJSONObject("epg");org.json.JSONObject cur=ep==null?null:ep.optJSONObject("current"),nx=ep==null?null:ep.optJSONObject("next");
          now[i]=cur==null?"":cur.optString("title");later[i]=nx==null?"":nx.optString("title");
        }
        runOnUiThread(()->{if(isFinishing()||isDestroyed())return;names=nn;cats=cc;ids=ii;current=now;next=later;colors=co;status="Catálogo atualizado";if(!playing)show(page);});
      }catch(Exception e){runOnUiThread(()->{if(isFinishing()||isDestroyed())return;status="API indisponível · catálogo demonstrativo";if(!playing)show(page);});}
      finally{if(c!=null)c.disconnect();}
    }).start();
  }
  boolean matches(int i,String category){
    String c=cats[i].toLowerCase(java.util.Locale.ROOT),k=category.toLowerCase(java.util.Locale.ROOT);
    return c.equals(k)||((k.equals("filmes")||k.equals("séries"))&&c.contains("filmes")&&c.contains("séries"));
  }
  String key(int i){return ids==null?"fav"+i:"channel:"+ids[i];}

  VideoView video;
  android.webkit.WebView testWeb;
  LinearLayout webScreen;
  View customView;
  android.webkit.WebChromeClient.CustomViewCallback customCb;

  int d(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
  @Override public void onCreate(Bundle b){super.onCreate(b);show("Início");loadCatalog();}
  TextView label(String s,int size,int color){
    TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
    t.setPadding(d(12),d(8),d(12),d(8));return t;
  }
  LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
  GradientDrawable shape(int color,boolean focus){
    GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(d(9));
    if(focus)g.setStroke(d(3),gold);return g;
  }
  Button button(String s,int color,Runnable action){
    Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setAllCaps(false);
    b.setTextSize(15);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(d(8),d(4),d(8),d(4));b.setGravity(Gravity.CENTER);b.setFocusable(true);b.setBackground(shape(color,false));
    b.setOnFocusChangeListener((v,f)->{b.setBackground(shape(color,f));b.animate().scaleX(f?1.05f:1f).scaleY(f?1.05f:1f).setDuration(150).start();});
    b.setOnClickListener(v->action.run());return b;
  }
  boolean favorite(int i){return getPreferences(0).getBoolean(key(i),false);}
  void show(String p){
    if(customView!=null){if(customCb!=null)customCb.onCustomViewHidden();customView=null;customCb=null;}
    if(testWeb!=null){testWeb.stopLoading();testWeb.destroy();testWeb=null;}
    if(video!=null){video.stopPlayback();video=null;}
    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    webScreen=null;
    playing=false;page=p;root=column();root.setBackgroundColor(bg);
    root.setPadding(d(20),d(12),d(20),d(12));setContentView(root);
    root.addView(label("♛  REI DOS CANAIS   ·   ANDROID TV",23,gold));
    LinearLayout body=new LinearLayout(this);
    root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
    ScrollView menuScroll=new ScrollView(this);body.addView(menuScroll,new LinearLayout.LayoutParams(d(175),-1));nav=column();menuScroll.addView(nav);
    for(String m:new String[]{"Início","TV ao vivo","Esportes","Filmes","Séries","Programação","Favoritos","Pesquisar","Configurações"}){
      Button b=button(m,m.equals(p)?0xff77602d:0xff23242d,()->show(m));
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,d(42));
      lp.setMargins(0,d(3),d(10),d(3));nav.addView(b,lp);
    }
    ScrollView scroll=new ScrollView(this);body.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));
    main=column();scroll.addView(main);
    main.addView(label(status,14,gold));
    main.addView(label(p.equals("Início")?"Seu próximo canal está aqui.":p,25,Color.WHITE));
    if(p.equals("Configurações")){
      main.addView(label("Versão 1.2 · Catálogo e EPG · Vídeo público de teste",18,Color.WHITE));
      main.addView(button("Atualizar catálogo",0xff33343b,()->loadCatalog()));
      main.addView(button("Testar WebView",0xff33343b,()->webTest()));
    } else if(p.equals("Pesquisar")){
      EditText e=new EditText(this);e.setSingleLine();e.setHint("Nome ou categoria");main.addView(e);
      LinearLayout results=column();main.addView(results);cards(results,"");
      e.addTextChangedListener(new TextWatcher(){
        public void beforeTextChanged(CharSequence s,int a,int c,int f){}
        public void onTextChanged(CharSequence s,int a,int b,int c){cards(results,s.toString());}
        public void afterTextChanged(Editable e){}
      });
    } else {
      if(p.equals("Início")){
        LinearLayout hero=column();hero.setBackground(shape(0xff30291b,false));hero.setPadding(d(18),d(12),d(18),d(12));
        hero.addView(label("EM DESTAQUE",14,gold));
        hero.addView(label("O melhor do entretenimento",32,Color.WHITE));
        hero.addView(label("Explore esportes, filmes e séries.",18,Color.WHITE));
        hero.addView(button("▶ Globo SP ao vivo",0xff77602d,()->webPlayer("Globo SP",GLOBOSP_URL)));
        hero.addView(button("▶ Assistir demonstração",0xff33343b,()->play()));
        main.addView(hero);
        for(String category:new String[]{"Esportes","Filmes","Séries","Documentários"}){main.addView(label(category,22,Color.WHITE));rail(main,category);}
      }else if(p.equals("Esportes")||p.equals("Filmes")||p.equals("Séries")){
        main.addView(label("Em destaque",22,gold));rail(main,p);
      }else{
        if(p.equals("TV ao vivo")){
          main.addView(button("▶ Globo SP ao vivo",0xff77602d,()->webPlayer("Globo SP",GLOBOSP_URL)));
        }
        main.addView(label("Canais",16,gold));cards(main,"");
      }
    }
    nav.getChildAt(0).requestFocus();
  }
  void rail(LinearLayout parent,String category){
    HorizontalScrollView scroll=new HorizontalScrollView(this);scroll.setHorizontalScrollBarEnabled(false);scroll.setClipChildren(false);
    LinearLayout row=new LinearLayout(this);row.setClipChildren(false);row.setPadding(d(8),d(8),d(8),d(8));scroll.addView(row);parent.addView(scroll);
    for(int i=0;i<names.length;i++){if(!matches(i,category))continue;final int index=i;
      Button b=button(names[i]+"\n"+cats[i]+(favorite(i)?" ★":""),colors[i],()->detail(index));
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(d(210),d(118));lp.setMargins(d(6),d(6),d(6),d(6));row.addView(b,lp);
    }
  }
  void cards(LinearLayout parent,String q){
    if(parent!=main)parent.removeAllViews();
    LinearLayout row=null;int count=0;
    for(int i=0;i<names.length;i++){
      if(page.equals("Favoritos")&&!favorite(i)
          ||page.equals("Esportes")&&!cats[i].equals("Esportes")
          ||!(names[i]+cats[i]+(current==null?"":current[i])).toLowerCase().contains(q.toLowerCase()))continue;
      final int index=i;
      if(count++%3==0){row=new LinearLayout(this);parent.addView(row);}
      Button b=button(names[i]+"\n"+cats[i]+(favorite(i)?" ★":""),colors[i],()->detail(index));
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,d(100),1);
      lp.setMargins(d(4),d(4),d(4),d(4));row.addView(b,lp);
    }
    if(count==0)parent.addView(label("Nenhum canal encontrado",18,Color.WHITE));
  }
  void detail(int i){
    main.removeAllViews();main.addView(label(names[i],28,gold));
    main.addView(label(cats[i]+" · Reprodução demonstrativa",16,Color.WHITE));
    if(current!=null){main.addView(label("Agora: "+current[i],20,Color.WHITE));main.addView(label("A seguir: "+next[i],18,Color.WHITE));}
    Button play=button("▶ Reproduzir demonstração",0xff33343b,()->play());main.addView(play);
    main.addView(button(favorite(i)?"Remover favorito":"Adicionar favorito",0xff33343b,()->{
      getPreferences(0).edit().putBoolean(key(i),!favorite(i)).apply();detail(i);
    }));
    main.addView(button("Voltar",0xff33343b,()->show(page)));play.requestFocus();
  }

  // Player WebView: carrega a página do canal dentro do app
  void webPlayer(String title,String url){
    playing=true;
    if(testWeb!=null){testWeb.stopLoading();testWeb.destroy();testWeb=null;}
    if(video!=null){video.stopPlayback();video=null;}
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    LinearLayout screen=column();screen.setBackgroundColor(Color.BLACK);webScreen=screen;setContentView(screen);
    Button back=button("Voltar ao catálogo",0xff33343b,()->show(page));
    screen.addView(back);
    TextView info=label(title+" · carregando...",16,Color.WHITE);screen.addView(info);
    final android.webkit.WebView web=new android.webkit.WebView(this);
    testWeb=web;
    web.setBackgroundColor(Color.BLACK);
    screen.addView(web,new LinearLayout.LayoutParams(-1,0,1));
    android.webkit.WebSettings s=web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setMediaPlaybackRequiresUserGesture(false);
    s.setJavaScriptCanOpenWindowsAutomatically(false);
    s.setSupportMultipleWindows(false);
    s.setAllowFileAccess(false);
    s.setAllowContentAccess(false);
    s.setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
    web.setWebChromeClient(new android.webkit.WebChromeClient(){
      @Override public void onShowCustomView(View v,CustomViewCallback cb){
        if(customView!=null){cb.onCustomViewHidden();return;}
        customView=v;customCb=cb;setContentView(v);v.requestFocus();
      }
      @Override public void onHideCustomView(){exitFullscreen();}
    });
    web.setWebViewClient(new android.webkit.WebViewClient(){
      @Override public boolean shouldOverrideUrlLoading(android.webkit.WebView v,android.webkit.WebResourceRequest req){
        if(!req.isForMainFrame())return false;
        String h=req.getUrl().getHost();
        // bloqueia redirecionamentos/popups da página principal para outros domínios
        return !(h!=null&&(h.equals("rdcanais.run")||h.endsWith(".rdcanais.run")));
      }
      @Override public void onPageFinished(android.webkit.WebView v,String u){info.setText(title+" · ao vivo");}
      @Override public void onReceivedError(android.webkit.WebView v,android.webkit.WebResourceRequest req,android.webkit.WebResourceError err){
        if(req.isForMainFrame())info.setText("Erro ao carregar: "+err.getDescription());
      }
    });
    web.loadUrl(url);
    web.requestFocus();
  }
  void exitFullscreen(){
    if(customView==null)return;
    if(customCb!=null)customCb.onCustomViewHidden();
    customView=null;customCb=null;
    if(webScreen!=null){setContentView(webScreen);if(testWeb!=null)testWeb.requestFocus();}
  }

  void webTest(){
    playing=true;
    LinearLayout screen=column();screen.setBackgroundColor(Color.BLACK);setContentView(screen);
    screen.addView(button("Voltar ao catálogo",0xff33343b,()->show(page)));
    TextView info=label("Teste WebView · vídeo público",16,Color.WHITE);screen.addView(info);
    testWeb=new android.webkit.WebView(this);
    screen.addView(testWeb,new LinearLayout.LayoutParams(-1,0,1));
    testWeb.getSettings().setJavaScriptEnabled(true);
    testWeb.getSettings().setDomStorageEnabled(true);
    testWeb.getSettings().setAllowFileAccess(false);
    testWeb.getSettings().setAllowContentAccess(false);
    testWeb.setWebViewClient(new android.webkit.WebViewClient(){
      @Override public void onReceivedError(android.webkit.WebView v,android.webkit.WebResourceRequest req,android.webkit.WebResourceError err){if(req.isForMainFrame())info.setText("Erro WebView: "+err.getDescription());}
    });
    testWeb.loadDataWithBaseURL("https://storage.googleapis.com/","<!doctype html><html><body style='background:#111;color:white'><h2>Teste de reprodução HTML5</h2><video controls width='95%' src='https://storage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4'></video></body></html>","text/html","UTF-8",null);
    testWeb.requestFocus();
  }
  void play(){
    playing=true;LinearLayout screen=column();screen.setBackgroundColor(Color.BLACK);setContentView(screen);
    screen.addView(button("Voltar ao catálogo",0xff33343b,()->show(page)));
    TextView loading=label("Carregando vídeo de teste...",18,Color.WHITE);screen.addView(loading);
    video=new VideoView(this);screen.addView(video,new LinearLayout.LayoutParams(-1,0,1));
    final VideoView active=video;
    video.setOnPreparedListener(mp->{loading.setVisibility(View.GONE);mp.start();});
    video.postDelayed(()->{if(video==active&&loading.getVisibility()==View.VISIBLE)loading.setText("Vídeo ainda indisponível. Volte ao catálogo e tente novamente.");},15000);
    video.setVideoURI(Uri.parse("https://storage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"));
    MediaController controls=new MediaController(this);controls.setAnchorView(video);
    video.setMediaController(controls);
    video.setOnErrorListener((m,w,e)->{
      Toast.makeText(this,"Não foi possível reproduzir o vídeo",Toast.LENGTH_LONG).show();
      show(page);return true;
    });video.start();video.requestFocus();
  }
  @Override public void onBackPressed(){
    if(customView!=null){exitFullscreen();return;}
    show(page.equals("Início")?"Início":page);
  }
  @Override protected void onStop(){super.onStop();if(video!=null)video.pause();if(testWeb!=null)testWeb.onPause();}
  @Override protected void onStart(){super.onStart();if(testWeb!=null)testWeb.onResume();}
  @Override protected void onDestroy(){
    if(testWeb!=null){testWeb.destroy();testWeb=null;}
    super.onDestroy();
  }
}
