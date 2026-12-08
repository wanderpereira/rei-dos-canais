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
  LinearLayout root,main,nav;
  String page="Início";
  String[] names={"Arena Sports","Cine Max","News 24","Mundo Kids","Nature","Music Live","Studio Series","Cinema Classics","Drama Studio"};
  String[] cats={"Esportes","Filmes","Notícias","Infantil","Documentários","Música","Séries","Filmes","Séries"};
  int[] colors={0xff1e563c,0xff4c2e60,0xff234d78,0xff98652b,0xff35594c,0xff73334e,0xff33445e,0xff634329,0xff54334d};
  boolean playing=false;
  VideoView video;

  int d(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
  @Override public void onCreate(Bundle b){super.onCreate(b);show("Início");}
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
    b.setFocusable(true);b.setBackground(shape(color,false));
    b.setOnFocusChangeListener((v,f)->{b.setBackground(shape(color,f));b.animate().scaleX(f?1.05f:1f).scaleY(f?1.05f:1f).setDuration(150).start();});
    b.setOnClickListener(v->action.run());return b;
  }
  boolean favorite(int i){return getPreferences(0).getBoolean("fav"+i,false);}
  void show(String p){
    if(video!=null){video.stopPlayback();video=null;}
    playing=false;page=p;root=column();root.setBackgroundColor(bg);
    root.setPadding(d(20),d(12),d(20),d(12));setContentView(root);
    root.addView(label("♛  REI DOS CANAIS   ·   ANDROID TV",23,gold));
    LinearLayout body=new LinearLayout(this);
    root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
    nav=column();body.addView(nav,new LinearLayout.LayoutParams(d(145),-1));
    for(String m:new String[]{"Início","TV ao vivo","Esportes","Filmes","Séries","Programação","Favoritos","Pesquisar","Configurações"}){
      Button b=button(m,m.equals(p)?0xff77602d:0xff23242d,()->show(m));
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,0,1);
      lp.setMargins(0,d(3),d(10),d(3));nav.addView(b,lp);
    }
    ScrollView scroll=new ScrollView(this);body.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));
    main=column();scroll.addView(main);
    main.addView(label(p.equals("Início")?"Seu próximo canal está aqui.":p,25,Color.WHITE));
    if(p.equals("Configurações")){
      main.addView(label("Versão 1.1 · Catálogo demonstrativo · Vídeo público de teste",18,Color.WHITE));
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
        hero.addView(label("EM DESTAQUE · DEMONSTRAÇÃO",14,gold));
        hero.addView(label("O melhor do entretenimento",32,Color.WHITE));
        hero.addView(label("Explore esportes, filmes e séries.",18,Color.WHITE));
        hero.addView(button("▶ Assistir demonstração",0xff77602d,()->play()));
        main.addView(hero);
        for(String category:new String[]{"Esportes","Filmes","Séries","Documentários"}){main.addView(label(category,22,Color.WHITE));rail(main,category);}
      }else if(p.equals("Esportes")||p.equals("Filmes")||p.equals("Séries")){
        main.addView(label("Em destaque",22,gold));rail(main,p);
      }else{main.addView(label("Canais demonstrativos",16,gold));cards(main,"");}
    }
    nav.getChildAt(0).requestFocus();
  }
  void rail(LinearLayout parent,String category){
    HorizontalScrollView scroll=new HorizontalScrollView(this);scroll.setHorizontalScrollBarEnabled(false);scroll.setClipChildren(false);
    LinearLayout row=new LinearLayout(this);row.setClipChildren(false);row.setPadding(d(8),d(8),d(8),d(8));scroll.addView(row);parent.addView(scroll);
    for(int i=0;i<names.length;i++){if(!cats[i].equals(category))continue;final int index=i;
      Button b=button(names[i]+"\\n"+cats[i]+(favorite(i)?" ★":""),colors[i],()->detail(index));
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(d(210),d(118));lp.setMargins(d(6),d(6),d(6),d(6));row.addView(b,lp);
    }
  }
  void cards(LinearLayout parent,String q){
    if(parent!=main)parent.removeAllViews();
    LinearLayout row=null;int count=0;
    for(int i=0;i<names.length;i++){
      if(page.equals("Favoritos")&&!favorite(i)
          ||page.equals("Esportes")&&!cats[i].equals("Esportes")
          ||!(names[i]+cats[i]).toLowerCase().contains(q.toLowerCase()))continue;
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
    main.addView(label("Canal fictício · Reprodução de vídeo público de demonstração",16,Color.WHITE));
    Button play=button("▶ Reproduzir demonstração",0xff33343b,()->play());main.addView(play);
    main.addView(button(favorite(i)?"Remover favorito":"Adicionar favorito",0xff33343b,()->{
      getPreferences(0).edit().putBoolean("fav"+i,!favorite(i)).apply();detail(i);
    }));
    main.addView(button("Voltar",0xff33343b,()->show(page)));play.requestFocus();
  }
  void play(){
    playing=true;video=new VideoView(this);setContentView(video);
    video.setVideoURI(Uri.parse("https://storage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"));
    MediaController controls=new MediaController(this);controls.setAnchorView(video);
    video.setMediaController(controls);
    video.setOnErrorListener((m,w,e)->{
      Toast.makeText(this,"Não foi possível reproduzir o vídeo",Toast.LENGTH_LONG).show();
      show(page);return true;
    });video.start();video.requestFocus();
  }
  @Override public void onBackPressed(){show(page.equals("Início")?"Início":page);}
  @Override protected void onStop(){super.onStop();if(video!=null)video.pause();}
}
