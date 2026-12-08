package com.reidoscanais.tv;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import android.text.*;
import android.text.style.ForegroundColorSpan;

public class MainActivity extends Activity {
  // ===== Tema "Rei dos Canais" (layout web) =====
  final int bg=0xff0d0f17, bg2=0xff151826, cardC=0xff1b1f2e, cardH=0xff232842;
  final int accent=0xffe11d48, accent2=0xfff43f5e, textC=0xffe5e7eb, muted=0xff9ca3af, border=0xff2a2f45;

  static final String API="https://api.reidoscanais.love/channels";
  static final String[] MENU={"Início","Todos","Esportes","Filmes e Séries","Notícias","Infantil","Documentários","Canais Abertos","Favoritos","Pesquisar","Configurações"};

  LinearLayout root,main,nav;
  String page="Início";
  // dados do catálogo
  String[] names={"Carregando..."},cats={"..."},ids,desc,logo,current,next,nowTime,nextTime,quality,embed,altEmbed;
  String status="Carregando catálogo...";
  boolean playing=false;
  boolean tv;
  boolean isAndroidTV(){
    android.app.UiModeManager m=(android.app.UiModeManager)getSystemService(UI_MODE_SERVICE);
    return (m!=null && m.getCurrentModeType()==android.content.res.Configuration.UI_MODE_TYPE_TELEVISION) || getPackageManager().hasSystemFeature("android.software.leanback");
  }

  java.util.HashMap<String,Bitmap> imgCache=new java.util.HashMap<>();
  final java.util.concurrent.ExecutorService logoExecutor=java.util.concurrent.Executors.newFixedThreadPool(4);

  void loadCatalog(){
    new Thread(()->{
      java.net.HttpURLConnection c=null;
      try{
        c=(java.net.HttpURLConnection)new java.net.URL(API).openConnection();
        c.setConnectTimeout(10000);c.setReadTimeout(15000);
        java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
        try(java.io.InputStream in=c.getInputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){out.write(buf,0,n);if(out.size()>8000000)throw new java.io.IOException("Catálogo muito grande");}}
        org.json.JSONArray a=new org.json.JSONObject(out.toString("UTF-8")).getJSONArray("data");
        int n=a.length();if(n==0)throw new java.io.IOException("Catálogo vazio");
        String[] nn=new String[n],cc=new String[n],ii=new String[n],dd=new String[n],ll=new String[n],
                 now=new String[n],later=new String[n],nt=new String[n],lt=new String[n],qq=new String[n],
                 em=new String[n],al=new String[n];
        for(int i=0;i<n;i++){
          org.json.JSONObject x=a.getJSONObject(i);
          nn[i]=x.optString("name","Canal");
          cc[i]=x.optString("category","Outros");
          ii[i]=x.optString("id",nn[i]);
          dd[i]=x.optString("description","");
          ll[i]=x.optString("logo_url","");
          org.json.JSONArray eb=x.optJSONArray("embeds");
          if(eb!=null&&eb.length()>0){
            org.json.JSONObject e0=eb.getJSONObject(0);
            qq[i]=e0.optString("quality","TV");
            em[i]=e0.optString("embed_url","");
            al[i]=eb.length()>1?eb.getJSONObject(1).optString("embed_url",""):"";
          }else{qq[i]="TV";em[i]="";al[i]="";}
          org.json.JSONObject ep=x.optJSONObject("epg");
          org.json.JSONObject cur=ep==null?null:ep.optJSONObject("current"),nx=ep==null?null:ep.optJSONObject("next");
          now[i]=cur==null?"":cur.optString("title");
          nt[i]=cur==null?"":cur.optString("formatted_time");
          later[i]=nx==null?"":nx.optString("title");
          lt[i]=nx==null?"":nx.optString("formatted_time");
        }
        runOnUiThread(()->{if(isFinishing()||isDestroyed())return;
          names=nn;cats=cc;ids=ii;desc=dd;logo=ll;current=now;next=later;nowTime=nt;nextTime=lt;quality=qq;embed=em;altEmbed=al;
          status="● "+n+" canais ao vivo · catálogo atualizado";
          if(!playing)show(page);});
      }catch(Exception e){
        runOnUiThread(()->{if(isFinishing()||isDestroyed())return;
          status="⚠ API indisponível · tente novamente em Configurações";
          if(!playing)show(page);});
      }finally{if(c!=null)c.disconnect();}
    }).start();
  }

  boolean matches(int i,String category){
    String c=(cats[i]==null?"":cats[i]).toLowerCase(java.util.Locale.ROOT);
    String k=category.toLowerCase(java.util.Locale.ROOT);
    if(k.equals("todos")||k.equals("início"))return true;
    return c.equals(k);
  }
  String key(int i){return ids==null?"fav"+i:"channel:"+ids[i];}
  boolean favorite(int i){return getPreferences(0).getBoolean(key(i),false);}

  // ===== Player WebView =====
  android.webkit.WebView testWeb;
  LinearLayout webScreen;
  View customView;
  android.webkit.WebChromeClient.CustomViewCallback customCb;

  int d(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
  @Override public void onCreate(Bundle b){super.onCreate(b);tv=isAndroidTV();if(tv)setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);show("Início");loadCatalog();}

  // ===== helpers de UI =====
  TextView label(String s,int size,int color){
    TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
    t.setPadding(d(12),d(8),d(12),d(8));return t;
  }
  LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
  GradientDrawable shape(int color,int strokeColor){
    GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(d(10));
    if(strokeColor!=0)g.setStroke(d(2),strokeColor);return g;
  }
  Button button(String s,int bgColor,Runnable action){
    Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setAllCaps(false);
    b.setTextSize(15);b.setMinHeight(0);b.setMinimumHeight(0);
    b.setPadding(d(10),d(6),d(10),d(6));b.setGravity(Gravity.CENTER);
    b.setFocusable(true);b.setBackground(shape(bgColor,0));
    b.setOnFocusChangeListener((v,f)->{b.setBackground(shape(f?accent:bgColor,f?accent:0));
      b.animate().scaleX(f?1.05f:1f).scaleY(f?1.05f:1f).setDuration(150).start();});
    b.setOnClickListener(v->action.run());return b;
  }

  // carrega logo do canal em background (com cache)
  void loadLogo(ImageView iv,String url){
    if(url==null||url.isEmpty()){iv.setVisibility(View.GONE);return;}
    iv.setVisibility(View.VISIBLE);iv.setTag(url);
    Bitmap b;synchronized(imgCache){b=imgCache.get(url);}
    if(b!=null){iv.setImageBitmap(b);return;}
    logoExecutor.execute(()->{
      Bitmap bm=null;
      try{
        java.net.HttpURLConnection c=(java.net.HttpURLConnection)new java.net.URL(url).openConnection();
        c.setConnectTimeout(8000);c.setReadTimeout(8000);
        bm=BitmapFactory.decodeStream(c.getInputStream());c.disconnect();
      }catch(Exception ignored){}
      if(bm==null)return;
      synchronized(imgCache){if(imgCache.size()>=64)imgCache.clear();imgCache.put(url,bm);}
      Bitmap fbm=bm;
      runOnUiThread(()->{if(url.equals(iv.getTag())&&!isFinishing()&&!isDestroyed())iv.setImageBitmap(fbm);});
    });
  }

  // ===== telas =====
  void show(String p){
    if(customView!=null){if(customCb!=null)customCb.onCustomViewHidden();customView=null;customCb=null;}
    if(testWeb!=null){testWeb.stopLoading();testWeb.destroy();testWeb=null;}
    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    webScreen=null;playing=false;page=p;
    root=column();root.setBackgroundColor(bg);
    root.setPadding(d(tv?20:8),d(12),d(tv?20:8),d(8));setContentView(root);

    // header estilo web
    LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
    TextView title=new TextView(this);
    SpannableString ss=new SpannableString("📺 REI DOS CANAIS");
    ss.setSpan(new ForegroundColorSpan(Color.WHITE),0,ss.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    title.setText(ss);title.setTextSize(20);title.setTypeface(null,Typeface.BOLD);
    title.setPadding(d(4),0,d(16),0);header.addView(title);
    TextView st=label(status,13,0xff22c55e);if(tv)header.addView(st);
    root.addView(header);if(!tv)root.addView(label(status,12,muted));

    LinearLayout body=new LinearLayout(this);
    root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
    if(tv){
    ScrollView menuScroll=new ScrollView(this);body.addView(menuScroll,new LinearLayout.LayoutParams(d(180),-1));
    menuScroll.setBackground(shape(bg2,0));
    LinearLayout.LayoutParams ms=(LinearLayout.LayoutParams)menuScroll.getLayoutParams();
    ms.setMargins(0,d(8),d(12),d(8));menuScroll.setPadding(d(6),d(6),d(6),d(6));
    nav=column();menuScroll.addView(nav);
    for(String m:MENU){
      Button b=button(m,m.equals(p)?accent:bg2,()->show(m));
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,d(42));
      lp.setMargins(0,d(3),0,d(3));nav.addView(b,lp);
    }
    }
    ScrollView scroll=new ScrollView(this);body.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));
    main=column();scroll.addView(main);

    if(p.equals("Configurações")){
      main.addView(label("Versão 1.3 · Novo layout · Catálogo e EPG ao vivo",18,textC));
      main.addView(label("Tema escuro com destaque em rosa, logos reais dos canais e guia de programação.",14,muted));
      main.addView(button("Atualizar catálogo",cardC,()->loadCatalog()));
    }else if(p.equals("Pesquisar")){
      main.addView(label("Pesquisar canais",22,textC));
      EditText e=new EditText(this);e.setSingleLine();e.setHintTextColor(muted);
      e.setTextColor(textC);e.setHint("Nome, categoria ou programa...");e.setBackground(shape(bg2,border));
      e.setPadding(d(12),d(8),d(12),d(8));main.addView(e);
      LinearLayout results=column();main.addView(results);
      grid(results,"");
      e.addTextChangedListener(new TextWatcher(){
        public void beforeTextChanged(CharSequence s,int a,int c,int f){}
        public void onTextChanged(CharSequence s,int a,int b,int c){grid(results,s.toString());}
        public void afterTextChanged(Editable ed){}
      });
    }else if(p.equals("Início")){
      // hero
      LinearLayout hero=column();hero.setBackground(shape(cardH,accent));hero.setPadding(d(18),d(14),d(18),d(14));
      LinearLayout.LayoutParams hl=new LinearLayout.LayoutParams(-1,-2);hl.setMargins(0,d(8),0,d(12));main.addView(hero,hl);
      hero.addView(label("EM DESTAQUE",13,accent2));
      hero.addView(label("O melhor do entretenimento ao vivo",26,Color.WHITE));
      hero.addView(label("Esportes, filmes, séries e notícias — tudo em um só lugar.",14,muted));
      hero.addView(button("Explorar catálogo completo",accent,()->show("Todos")));
      for(String category:new String[]{"Esportes","Filmes e Séries","Notícias","Infantil"}){
        main.addView(label(category,20,textC));rail(main,category);
      }
    }else{
      if(!p.equals("Favoritos")){
        main.addView(label(p+" · "+countCat(p)+" canal(is)",14,muted));
        if(p.equals("Todos")){
          EditText search=new EditText(this);
          search.setSingleLine(true);
          search.setHint("Pesquisar canais...");
          search.setHintTextColor(muted);
          search.setTextColor(textC);
          search.setTextSize(16);
          search.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
          search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
          search.setBackground(shape(bg2,border));
          search.setPadding(d(14),d(8),d(14),d(8));
          LinearLayout.LayoutParams searchLp=new LinearLayout.LayoutParams(-1,d(48));
          searchLp.setMargins(d(4),d(4),d(4),d(12));
          main.addView(search,searchLp);
          LinearLayout g=column();main.addView(g);grid(g,"");
          search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){grid(g,s.toString());}
            public void afterTextChanged(Editable e){}
          });
        }else{
          rail(main,p);
        }
      }
      if(p.equals("Favoritos")){
        main.addView(label("Meus favoritos ★",20,textC));
        LinearLayout g=column();main.addView(g);grid(g,"");
      }
    }
    if(tv){nav.getChildAt(0).requestFocus();}else{
      LinearLayout bottom=new LinearLayout(this);bottom.setBackgroundColor(bg2);
      String[] tabs={"Início","Todos","Pesquisar","Favoritos","Mais"};
      String[] titles={"⌂\nInício","▦\nTodos","⌕\nBuscar","☆\nFavoritos","⋯\nMais"};
      for(int j=0;j<tabs.length;j++){final String tab=tabs[j];Button b=button(titles[j],p.equals(tab)?accent:bg2,()->{if(tab.equals("Mais"))new android.app.AlertDialog.Builder(this).setTitle("Categorias e configurações").setItems(MENU,(dialog,which)->show(MENU[which])).show();else show(tab);});b.setTextSize(12);bottom.addView(b,new LinearLayout.LayoutParams(0,d(58),1));}
      root.addView(bottom);
    }
  }

  int countCat(String p){int c=0;for(int i=0;i<names.length;i++)if(matches(i,p))c++;return c;}

  // ===== cards (grade 3 colunas) =====
  void grid(LinearLayout parent,String q){
    if(parent!=main)parent.removeAllViews();
    LinearLayout row=null;int count=0;
    for(int i=0;i<names.length;i++){
      if(page.equals("Favoritos")&&!favorite(i))continue;
      String hay=(names[i]+" "+cats[i]+" "+(current==null?"":current[i])).toLowerCase(java.util.Locale.ROOT);
      if(!q.isEmpty()&&!hay.contains(q.toLowerCase(java.util.Locale.ROOT)))continue;
      final int index=i;
      if(count++%(tv?3:2)==0){row=new LinearLayout(this);parent.addView(row);}
      LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-2,1);cp.setMargins(d(3),d(3),d(3),d(3));row.addView(channelCard(index),cp);
    }
    if(count==0)parent.addView(label("Nenhum canal encontrado 😕",16,muted));
  }

  // ===== trilho horizontal =====
  void rail(LinearLayout parent,String category){
    HorizontalScrollView scroll=new HorizontalScrollView(this);
    scroll.setHorizontalScrollBarEnabled(false);scroll.setClipChildren(false);
    LinearLayout row=new LinearLayout(this);row.setClipChildren(false);
    row.setPadding(d(8),d(8),d(8),d(8));scroll.addView(row);
    LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-1,-2);sl.setMargins(0,0,0,d(8));
    parent.addView(scroll,sl);
    int shown=0;
    for(int i=0;i<names.length;i++){
      if(!matches(i,category))continue;shown++;
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(d(tv?200:155),-2);
      lp.setMargins(d(6),d(6),d(6),d(6));row.addView(channelCard(i),lp);
    }
    if(shown==0)parent.addView(label("Nenhum canal nesta categoria",14,muted));
  }

  // ===== card de canal (logo + nome + EPG + badge) =====
  LinearLayout channelCard(int i){
    final int index=i;
    LinearLayout c=column();
    c.setFocusable(true);c.setClickable(true);
    c.setBackground(shape(cardC,border));c.setPadding(d(12),d(10),d(12),d(10));
    GradientDrawable def=shape(cardC,border);

    ImageView iv=new ImageView(this);
    iv.setBackground(shape(0xffffffff,0));iv.setPadding(d(6),d(6),d(6),d(6));
    c.addView(iv,new LinearLayout.LayoutParams(d(48),d(48)));
    loadLogo(iv,logo==null?"":logo[i]);

    TextView name=label(names[i],14,textC);
    name.setTypeface(null,Typeface.BOLD);name.setSingleLine();name.setEllipsize(TextUtils.TruncateAt.END);
    LinearLayout.LayoutParams nl=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
    nl.setMargins(0,d(8),0,0);c.addView(name,nl);

    TextView live=label("● AO VIVO · "+(quality==null?"TV":quality[i]),11,0xff22c55e);
    live.setPadding(d(12),d(2),d(12),d(2));c.addView(live);

    TextView now=label(current!=null&&!current[i].isEmpty()?"Agora: "+current[i]:(cats==null?"":cats[i]),11,muted);
    now.setSingleLine();now.setEllipsize(TextUtils.TruncateAt.END);
    c.addView(now);

    c.setOnFocusChangeListener((v,f)->{
      c.setBackground(shape(f?cardH:cardC,f?accent:border));
      c.animate().scaleX(f?1.06f:1f).scaleY(f?1.06f:1f).setDuration(150).start();
    });
    c.setOnClickListener(v->detail(index));
    return c;
  }

  // ===== detalhe do canal =====
  void detail(int i){
    main.removeAllViews();
    main.addView(label(names[i],26,accent2));
    main.addView(label((cats[i])+" · "+(quality==null?"TV":quality[i])+(favorite(i)?"  ★":""),14,muted));
    if(desc!=null&&!desc[i].isEmpty()){
      TextView dscr=label(desc[i],13,muted);main.addView(dscr);
    }
    if(current!=null&&!current[i].isEmpty()){
      main.addView(label("🔴 NO AR AGORA",12,accent2));
      main.addView(label(current[i],18,textC));
      if(!nowTime[i].isEmpty())main.addView(label("🕐 "+nowTime[i],12,muted));
    }
    if(next!=null&&!next[i].isEmpty()){
      main.addView(label("⏭ A SEGUIR",12,muted));
      main.addView(label(next[i],16,textC));
      if(!nextTime[i].isEmpty())main.addView(label("🕐 "+nextTime[i],12,muted));
    }
    if(embed!=null&&!embed[i].isEmpty()){
      Button watch=button("▶ Assistir ao vivo",accent,()->webPlayer(names[i],embed[i]));
      main.addView(watch);
      if(altEmbed!=null&&!altEmbed[i].isEmpty())
        main.addView(button("Servidor alternativo",cardC,()->webPlayer(names[i],altEmbed[i])));
      if(tv)watch.requestFocus();
    }else{
      main.addView(label("Transmissão indisponível no momento",14,muted));
    }
    main.addView(button(favorite(i)?"★ Remover dos favoritos":"☆ Adicionar aos favoritos",cardC,()->{
      getPreferences(0).edit().putBoolean(key(i),!favorite(i)).apply();detail(i);
    }));
    main.addView(button("← Voltar",cardC,()->show(page)));
  }

  // ===== player =====
  void webPlayer(String title,String url){
    if(url==null||url.isEmpty()){Toast.makeText(this,"URL de transmissão indisponível",Toast.LENGTH_LONG).show();return;}
    playing=true;
    if(testWeb!=null){testWeb.stopLoading();testWeb.destroy();testWeb=null;}
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    LinearLayout screen=column();screen.setBackgroundColor(Color.BLACK);webScreen=screen;setContentView(screen);
    LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
    top.setBackgroundColor(bg);top.setPadding(d(10),d(6),d(10),d(6));
    Button back=button("✕ Voltar",cardC,()->show(page));
    top.addView(back);
    TextView info=label("📺 "+title+" · carregando...",15,textC);top.addView(info);
    screen.addView(top);
    final android.webkit.WebView web=new android.webkit.WebView(this);
    testWeb=web;web.setBackgroundColor(Color.BLACK);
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
        return !(h!=null&&(h.equals("rdcanais.run")||h.endsWith(".rdcanais.run")));
      }
      @Override public void onPageFinished(android.webkit.WebView v,String u){info.setText("📺 "+title+" · AO VIVO");}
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

  @Override public void onBackPressed(){
    if(customView!=null){exitFullscreen();return;}
    show(page);
  }
  @Override protected void onStop(){super.onStop();if(testWeb!=null)testWeb.onPause();}
  @Override protected void onStart(){super.onStart();if(testWeb!=null)testWeb.onResume();}
  @Override protected void onDestroy(){
    if(testWeb!=null){testWeb.destroy();testWeb=null;}
    logoExecutor.shutdownNow();
    super.onDestroy();
  }
}