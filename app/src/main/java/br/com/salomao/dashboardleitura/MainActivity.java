package br.com.salomao.dashboardleitura;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Vibrator;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    // Paleta creme: café no texto, terracota e verde-oliva como complementares.
    static final int INK=Color.rgb(59,42,32), PAPER=Color.rgb(247,239,223), CARD=Color.rgb(255,251,242);
    static final int GOLD=Color.rgb(166,75,42), TEAL=Color.rgb(92,104,62), MUTED=Color.rgb(117,100,83);
    static final int CREME=Color.rgb(237,224,196), CAMPO=Color.rgb(244,234,212), ERRO=Color.rgb(154,54,40);
    final Leitor leitor=new Leitor(this);
    final Exercicios exercicios=new Exercicios(this);
    boolean avisado=false; int paginasSessao=0;
    SharedPreferences prefs; Handler ui=new Handler(Looper.getMainLooper());
    LinearLayout root, content, head, nav; TextView title, subtitle; final Map<String,Button> abas=new HashMap<>();
    String tab="Hoje";
    // timer
    boolean timerRunning=false; long timerStart=0, timerBase=0; Runnable timerTick;
    TextView timerView; Button timerBtn;

    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("dashboard_leitura",MODE_PRIVATE);
        seed();
        LembreteReceiver.agendar(this);
        carregarCronometro();
        buildShell();
        show("Hoje");
    }
    void seed(){
        if(prefs.contains("books")) return;
        String books="Os Doze Trabalhos de Hércules|Clóvis de Barros Filho e Joel Jota|Lendo|0|320\n"+
        "A morte e a morte de Quincas Berro D'Água|Jorge Amado|Quero ler|0|0\n"+
        "Hades — o “menos pior” dos deuses|Pol Gise|Quero ler|0|0\n"+
        "Setor Um|Colson Whitehead|Quero ler|0|0";
        prefs.edit().putString("books",books).putString("sessions","").putString("notes","").putInt("ppm",250).apply();
    }
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    TextView tv(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);t.setLineSpacing(0,1.12f);return t;
    }
    Button btn(String s,int color){
        Button b=new Button(this);b.setText(s);b.setTextColor(CARD);b.setTextSize(15);
        b.setTypeface(Typeface.DEFAULT_BOLD);b.setBackground(bg(color,14));b.setAllCaps(false);
        b.setPadding(dp(14),dp(10),dp(14),dp(10));return b;
    }
    Button ghost(String s){
        Button b=new Button(this);b.setText(s);b.setTextColor(INK);b.setTextSize(14);
        b.setBackground(bg(CREME,14));b.setAllCaps(false);
        b.setPadding(dp(12),dp(8),dp(12),dp(8));return b;
    }
    LinearLayout card(){
        LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(bg(CARD,18));c.setPadding(dp(16),dp(14),dp(16),dp(14));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(12));c.setLayoutParams(p);return c;
    }
    EditText input(String hint){
        EditText e=new EditText(this);e.setHint(hint);e.setTextSize(16);e.setTextColor(INK);
        e.setBackground(bg(CAMPO,12));e.setHintTextColor(MUTED);e.setPadding(dp(14),dp(12),dp(14),dp(12));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(6),0,dp(6));e.setLayoutParams(p);return e;
    }
    void addSpace(LinearLayout l,int h){View v=new View(this);v.setLayoutParams(new LinearLayout.LayoutParams(1,dp(h)));l.addView(v);}

    void buildShell(){
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(PAPER);
        head=new LinearLayout(this);head.setOrientation(LinearLayout.VERTICAL);
        head.setBackgroundColor(CREME);head.setPadding(dp(20),dp(12),dp(20),dp(10));
        title=tv("📚 Dashboard de Leitura",20,INK,true);
        subtitle=tv("30 minutos por dia • 3 sessões de 10",14,MUTED,false);
        head.addView(title);head.addView(subtitle);root.addView(head);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16),dp(16),dp(16),dp(16));
        scroll.addView(content);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        nav=new LinearLayout(this);nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackgroundColor(CARD);nav.setPadding(dp(6),dp(6),dp(6),dp(10));
        String[] tabs={"Hoje","Livros","Online","Treino","Notas"};
        String[] icons={"🏠","📖","🌐","⚡","📝"};
        for(int i=0;i<tabs.length;i++){
            final String t=tabs[i];
            Button b=new Button(this);b.setText(icons[i]+"\n"+t);b.setTextSize(12);b.setAllCaps(false);
            b.setTextColor(INK);b.setBackgroundColor(Color.TRANSPARENT);
            b.setOnClickListener(v->show(t));abas.put(t,b);b.setMinWidth(0);b.setMinimumWidth(0);
            nav.addView(b,new LinearLayout.LayoutParams(0,-2,1));
        }
        root.addView(nav);
        setContentView(root);
    }
    void show(String t){
        leitor.sair(); exercicios.parar();
        tab=t;content.removeAllViews();
        for(Map.Entry<String,Button> a:abas.entrySet()){
            boolean aqui=a.getKey().equals(t);
            a.getValue().setBackground(bg(aqui?CREME:Color.TRANSPARENT,14));
            a.getValue().setTypeface(aqui?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
            a.getValue().setTextColor(aqui?GOLD:MUTED);a.getValue().setSelected(aqui);
        }
        if(t.equals("Hoje")) screenToday();
        else if(t.equals("Livros")) screenBooks();
        else if(t.equals("Online")) screenOnline();
        else if(t.equals("Treino")) exercicios.tela();
        else screenNotes();
        ((View)content.getParent()).scrollTo(0,0);
    }
    /** No leitor, some o cabeçalho e o menu, e as barras do celular acompanham o fundo. */
    void modoLeitura(boolean ligado,int fundo,boolean noite){
        head.setVisibility(ligado?View.GONE:View.VISIBLE);nav.setVisibility(ligado?View.GONE:View.VISIBLE);
        root.setBackgroundColor(fundo);
        getWindow().setStatusBarColor(ligado?fundo:CREME);
        root.setSystemUiVisibility(noite?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
    }
    void telaAcesa(boolean sim){
        if(sim)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
    /** Botão que mostra ou esconde o que vem abaixo dele. */
    LinearLayout dobra(LinearLayout pai,String nome){
        LinearLayout dentro=new LinearLayout(this);dentro.setOrientation(LinearLayout.VERTICAL);dentro.setVisibility(View.GONE);
        Button b=ghost("＋ "+nome);
        b.setOnClickListener(v->{boolean abrir=dentro.getVisibility()!=View.VISIBLE;dentro.setVisibility(abrir?View.VISIBLE:View.GONE);b.setText((abrir?"－ ":"＋ ")+nome);});
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(4),0,dp(8));
        pai.addView(b,p);pai.addView(dentro);return dentro;
    }
    ProgressBar barra(int max,int valor){
        ProgressBar pb=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        pb.setMax(max);pb.setProgress(Math.min(max,valor));
        pb.setProgressTintList(android.content.res.ColorStateList.valueOf(GOLD));
        pb.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(MUTED));
        return pb;
    }
    String today(){return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());}
    List<String[]> sessions(){
        List<String[]> out=new ArrayList<>();String s=prefs.getString("sessions","");
        if(s.isEmpty())return out;
        for(String line:s.split("\n")){String[] p=line.split("\\|",-1);if(p.length>=3)out.add(p);}
        return out;
    }
    int minutesOn(String day){return Logica.minutosNoDia(prefs.getString("sessions",""),day);}
    int parseInt(String s){try{return Integer.parseInt(s.trim());}catch(Exception e){return 0;}}
    void register(int minutes,int pages,String book){
        if(minutes<=0)return;
        String line=today()+"|"+minutes+"|"+pages+"|"+book.replace("|"," ")+"|"+new SimpleDateFormat("HH:mm",Locale.US).format(new Date());
        String old=prefs.getString("sessions","");
        prefs.edit().putString("sessions",old.isEmpty()?line:old+"\n"+line).apply();
        Toast.makeText(this,"Leitura registrada: "+minutes+" min 📚",Toast.LENGTH_LONG).show();
    }
    List<String[]> books(){
        List<String[]> out=new ArrayList<>();
        for(String line:prefs.getString("books","").split("\n")){String[] p=line.split("\\|",-1);if(p.length>=5)out.add(p);}
        return out;
    }
    void saveBooks(List<String[]> bs){
        StringBuilder sb=new StringBuilder();
        for(String[] b:bs){if(sb.length()>0)sb.append("\n");sb.append(android.text.TextUtils.join("|",b));}
        prefs.edit().putString("books",sb.toString()).apply();
    }
    String currentBook(){for(String[] b:books())if(b[2].equals("Lendo"))return b[0];return "Os Doze Trabalhos de Hércules";}

    String bolinhas(int sess){StringBuilder b=new StringBuilder();for(int i=0;i<3;i++)b.append(i<sess?"● ":"○ ");return b.toString();}
    void screenToday(){
        for(String[] b:books())if(b[2].equals("Lendo")&&b.length>5){
            LinearLayout k=card();
            k.addView(tv("Continuar lendo",13,GOLD,true));
            k.addView(tv(b[0],18,INK,true));
            k.addView(tv("Página "+b[3]+" de "+b[4],14,MUTED,false));
            k.addView(barra(Math.max(1,parseInt(b[4])),parseInt(b[3])));
            Button abrir=btn("Abrir o livro",TEAL);
            abrir.setOnClickListener(v->leitor.abrir(b[0],b[5]));
            k.addView(abrir);content.addView(k);
        }
        int done=minutesOn(today());
        LinearLayout c=card();
        c.addView(tv("Meta de hoje",13,GOLD,true));
        c.addView(tv(done+" de 30 minutos",30,INK,true));
        c.addView(barra(30,done));
        int sess=0;for(String[] s:sessions())if(s[0].equals(today()))sess++;
        c.addView(tv("Sessões de hoje: "+bolinhas(sess)+"  ("+sess+"/3)",16,TEAL,true));
        c.addView(tv(done>=30?"Meta cumprida. Boa leitura, Salomão! 🎉":"Faltam "+(30-done)+" min. Sem cobrança: registre só quando ler.",14,MUTED,false));
        content.addView(c);

        LinearLayout t=card();
        t.addView(tv("Cronômetro para livro de papel",18,INK,true));
        t.addView(tv("Livro atual: "+currentBook(),14,MUTED,false));
        timerView=tv(fmt(timerElapsed()),44,INK,true);timerView.setGravity(Gravity.CENTER);t.addView(timerView);
        timerBtn=btn(timerRunning?"⏸ Pausar":"▶ Começar sessão",TEAL);
        timerBtn.setOnClickListener(v->toggleTimer());
        t.addView(timerBtn);addSpace(t,8);
        Button finish=btn("✓ Concluir e registrar",GOLD);
        finish.setOnClickListener(v->encerrarSessao("Hoje"));
        t.addView(finish);
        atualizarCronometro();
        t.addView(tv("Dentro do leitor o tempo já conta sozinho.",13,MUTED,false));
        addSpace(t,6);
        LinearLayout m=dobra(t,"Já li: registrar sem cronômetro");
        EditText mins=input("Minutos lidos (ex.: 10)");mins.setInputType(InputType.TYPE_CLASS_NUMBER);m.addView(mins);
        EditText pages=input("Páginas lidas (opcional)");pages.setInputType(InputType.TYPE_CLASS_NUMBER);m.addView(pages);
        Button save=btn("Registrar leitura",INK);
        save.setOnClickListener(v->{register(parseInt(mins.getText().toString()),parseInt(pages.getText().toString()),currentBook());show("Hoje");});
        m.addView(save);content.addView(t);

        cartaoLembrete();
        LinearLayout semana=card();
        semana.addView(tv("Últimos 7 dias",18,INK,true));
        Calendar dia=Calendar.getInstance();dia.add(Calendar.DAY_OF_YEAR,-6);
        for(int i=0;i<7;i++){
            int min=minutesOn(new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(dia.getTime()));
            semana.addView(tv(new SimpleDateFormat("EEE dd/MM",new Locale("pt","BR")).format(dia.getTime())+" — "+min+" min"+(min>=30?" ✓":""),13,INK,false));
            semana.addView(barra(30,min));
            dia.add(Calendar.DAY_OF_YEAR,1);
        }
        content.addView(semana);

        LinearLayout h=card();
        h.addView(tv("Histórico recente",18,INK,true));
        List<String[]> ss=sessions();
        if(ss.isEmpty())h.addView(tv("Nenhuma leitura registrada ainda neste aparelho.",14,MUTED,false));
        for(int i=ss.size()-1;i>=Math.max(0,ss.size()-8);i--){
            String[] s=ss.get(i);
            h.addView(tv("• "+s[0]+" — "+s[1]+" min"+(parseInt(s[2])>0?", "+s[2]+" págs":"")+" • "+s[3],14,INK,false));
        }
        int streak=0;Calendar cal=Calendar.getInstance();
        if(done==0)cal.add(Calendar.DAY_OF_YEAR,-1);
        while(true){String d=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(cal.getTime());
            if(minutesOn(d)>0){streak++;cal.add(Calendar.DAY_OF_YEAR,-1);}else break;}
        h.addView(tv("Sequência atual: "+streak+" dia(s) com leitura",14,TEAL,true));
        content.addView(h);
        if(timerRunning)startTick();
    }
    void cartaoLembrete(){
        int hora=prefs.getInt("lembrete",-1);
        LinearLayout c=card();
        c.addView(tv("Lembrete diário",18,INK,true));
        c.addView(tv(hora<0?"Desligado. O aviso só aparece nos dias em que a meta ainda não foi cumprida."
            :"Todo dia por volta de "+String.format(Locale.US,"%02d:%02d",hora/60,hora%60)+", se a meta ainda não foi cumprida.",14,MUTED,false));
        android.app.NotificationManager nm=(android.app.NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(hora>=0&&!nm.areNotificationsEnabled())c.addView(tv("As notificações deste app estão bloqueadas no celular. Libere em Configurações › Apps › Dashboard de Leitura › Notificações.",13,ERRO,false));
        addSpace(c,6);
        Button b=btn(hora<0?"Escolher horário":"Mudar horário",TEAL);
        b.setOnClickListener(v->new android.app.TimePickerDialog(this,(p,h,min)->{
            prefs.edit().putInt("lembrete",h*60+min).apply();LembreteReceiver.agendar(this);
            if(android.os.Build.VERSION.SDK_INT>=33&&!nm.areNotificationsEnabled())requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
            show("Hoje");
        },hora<0?20:hora/60,hora<0?0:hora%60,true).show());
        c.addView(b);
        if(hora>=0){
            Button d=ghost("Desligar lembrete");addSpace(c,6);
            d.setOnClickListener(v->{prefs.edit().putInt("lembrete",-1).apply();LembreteReceiver.agendar(this);show("Hoje");});
            c.addView(d);
        }
        content.addView(c);
    }
    @Override public void onRequestPermissionsResult(int req,String[] p,int[] r){
        super.onRequestPermissionsResult(req,p,r);
        if(tab.equals("Hoje")&&!leitor.aberto)show("Hoje");
    }
    long timerElapsed(){return timerBase+(timerRunning?System.currentTimeMillis()-timerStart:0);}
    String fmt(long ms){long s=ms/1000;return String.format(Locale.US,"%02d:%02d",s/60,s%60);}
    void carregarCronometro(){
        timerRunning=prefs.getBoolean("t_rodando",false);
        timerStart=prefs.getLong("t_inicio",0);timerBase=prefs.getLong("t_base",0);
        avisado=prefs.getBoolean("t_avisado",false);paginasSessao=prefs.getInt("t_paginas",0);
    }
    void salvarCronometro(){
        prefs.edit().putBoolean("t_rodando",timerRunning).putLong("t_inicio",timerStart).putLong("t_base",timerBase)
            .putBoolean("t_avisado",avisado).putInt("t_paginas",paginasSessao).apply();
    }
    void somarPagina(){paginasSessao++;salvarCronometro();}
    void iniciarCronometro(){
        if(!timerRunning){timerStart=System.currentTimeMillis();timerRunning=true;salvarCronometro();}
        startTick();atualizarCronometro();
    }
    void pausarCronometro(){
        if(timerRunning){timerBase=timerElapsed();timerRunning=false;salvarCronometro();}
        if(timerTick!=null)ui.removeCallbacks(timerTick);
        atualizarCronometro();
    }
    void toggleTimer(){if(timerRunning)pausarCronometro();else iniciarCronometro();}
    void atualizarCronometro(){
        if(timerView!=null)timerView.setText(fmt(timerElapsed()));
        if(timerBtn!=null)timerBtn.setText(timerRunning?"⏸ Pausar":timerElapsed()>0?"▶ Continuar sessão":"▶ Começar sessão");
        leitor.atualizarRelogio();
    }
    void startTick(){
        if(timerTick!=null)ui.removeCallbacks(timerTick);
        timerTick=new Runnable(){public void run(){
            if(!timerRunning)return;
            if(!avisado&&timerElapsed()>=600000){
                avisado=true;
                // para nos 10 minutos: app esquecido aberto não vira horas de leitura
                timerBase=600000;timerRunning=false;salvarCronometro();
                Vibrator v=(Vibrator)getSystemService(Context.VIBRATOR_SERVICE);
                if(v!=null)v.vibrate(400);
                atualizarCronometro();
                if(leitor.aberto)leitor.sessaoCompleta();
                else Toast.makeText(MainActivity.this,"10 minutos! Sessão completa 🎉",Toast.LENGTH_LONG).show();
                return;
            }
            atualizarCronometro();
            ui.postDelayed(this,500);
        }};
        ui.post(timerTick);
    }
    void encerrarSessao(String destino){
        int min=Logica.minutos(timerElapsed());
        if(min==0){Toast.makeText(this,"Menos de 1 minuto cronometrado: nada foi registrado.",Toast.LENGTH_LONG).show();return;}
        registrarSessao();
        show(destino);
    }
    void registrarSessao(){
        register(Logica.minutos(timerElapsed()),paginasSessao,currentBook());
        timerRunning=false;timerBase=0;avisado=false;paginasSessao=0;salvarCronometro();
        if(timerTick!=null)ui.removeCallbacks(timerTick);
    }
    @Override protected void onPause(){super.onPause();leitor.segundoPlano();}
    @Override protected void onResume(){super.onResume();leitor.voltou();if(timerRunning)startTick();}
    @Override public void onBackPressed(){
        if(leitor.aberto)show("Livros");
        else if(tab.equals("Treino")&&exercicios.dentro)show("Treino");
        else if(!tab.equals("Hoje"))show("Hoje");
        else super.onBackPressed();
    }

    void screenBooks(){
        content.addView(tv("Seus livros",22,INK,true));
        addSpace(content,8);
        List<String[]> bs=books();
        List<Integer> ordem=new ArrayList<>();
        for(int i=0;i<bs.size();i++)if(bs.get(i)[2].equals("Lendo"))ordem.add(i);
        for(int i=0;i<bs.size();i++)if(!bs.get(i)[2].equals("Lendo"))ordem.add(i);
        if(ordem.isEmpty())content.addView(tv("Nenhum livro ainda. Busque um na aba Online ou adicione abaixo.",14,MUTED,false));
        for(int idx:ordem){
            String[] b=bs.get(idx);boolean lendo=b[2].equals("Lendo"),noApp=b.length>5;
            LinearLayout c=card();
            c.addView(tv(lendo?"Lendo agora":noApp?"Salvo no app":"Quero ler",13,lendo?GOLD:MUTED,true));
            c.addView(tv(b[0],18,INK,true));
            c.addView(tv(b[1],14,MUTED,false));
            int page=parseInt(b[3]),total=parseInt(b[4]);
            if(total>0&&(page>0||lendo)){
                c.addView(barra(total,page));
                c.addView(tv("Página "+page+" de "+total+" ("+page*100/total+"%)",14,TEAL,true));
            }
            addSpace(c,6);
            LinearLayout row=new LinearLayout(this);
            Button principal=btn(noApp?(page>0?"Continuar lendo":"Começar a ler"):lendo?"Atualizar página":"Ler agora",TEAL);
            principal.setOnClickListener(v->{if(noApp)leitor.abrir(b[0],b[5]);else if(lendo)editBook(idx);else mudarStatus(idx,true);});
            row.addView(principal,new LinearLayout.LayoutParams(0,-2,1));
            Button mais=ghost("⋯");mais.setContentDescription("Mais opções de "+b[0]);
            mais.setOnClickListener(v->{
                List<String> nomes=new ArrayList<>();List<Runnable> acoes=new ArrayList<>();
                if(!noApp){nomes.add("Atualizar página");acoes.add(()->editBook(idx));}
                nomes.add(lendo?"Mover para “Quero ler”":"Marcar como lendo agora");acoes.add(()->mudarStatus(idx,!lendo));
                nomes.add("Remover livro");acoes.add(()->removerLivro(idx));
                new AlertDialog.Builder(this).setTitle(b[0]).setItems(nomes.toArray(new String[0]),(d,i)->acoes.get(i).run()).show();
            });
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(56),-2);p.leftMargin=dp(8);
            row.addView(mais,p);c.addView(row);content.addView(c);
        }
        LinearLayout add=card();
        add.addView(tv("Adicionar",18,INK,true));
        add.addView(tv("Domínio público fica na aba Online. Aqui entram seus PDFs e livros de papel.",13,MUTED,false));
        addSpace(add,8);
        botaoPdf=btn("Abrir um PDF do celular",TEAL);
        botaoPdf.setOnClickListener(v->escolherPdf(null,null));
        add.addView(botaoPdf);addSpace(add,4);
        LinearLayout papel=dobra(add,"Livro de papel");
        EditText t=input("Título");papel.addView(t);
        EditText a=input("Autor");papel.addView(a);
        Button save=btn("Adicionar à fila",TEAL);
        save.setOnClickListener(v->{
            if(t.getText().toString().trim().isEmpty())return;
            List<String[]> all=books();
            all.add(new String[]{limpo(t),limpo(a),"Quero ler","0","0"});
            saveBooks(all);show("Livros");
        });
        papel.addView(save);content.addView(add);
    }
    /** "|" separa os campos da fila, então não pode entrar no título. */
    String limpo(EditText e){return e.getText().toString().replace("|"," ").replace("\n"," ").trim();}
    void mudarStatus(int idx,boolean lendo){
        List<String[]> all=books();
        if(lendo)for(String[] x:all)if(x[2].equals("Lendo"))x[2]="Quero ler";
        all.get(idx)[2]=lendo?"Lendo":"Quero ler";
        saveBooks(all);show("Livros");
    }
    void pedirArquivo(android.content.Intent i,int codigo){
        try{startActivityForResult(i.addCategory(android.content.Intent.CATEGORY_OPENABLE),codigo);}
        catch(android.content.ActivityNotFoundException e){Toast.makeText(this,"Este celular não tem um seletor de arquivos.",Toast.LENGTH_LONG).show();}
    }
    /** nome/titulo: livro da fila cujo PDF precisa ser escolhido de novo; null = livro novo. */
    void escolherPdf(String nome,String titulo){
        pdfNome=nome;pdfTitulo=titulo;
        if(nome!=null)Toast.makeText(this,"O PDF não está neste celular. Escolha o arquivo de novo.",Toast.LENGTH_LONG).show();
        pedirArquivo(new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).setType("application/pdf"),PEGAR_PDF);
    }
    void backup(int req,android.net.Uri uri){
        try{
            if(req==SALVAR_BACKUP){
                Map<String,Object> m=new HashMap<>(prefs.getAll());
                for(Iterator<String> k=m.keySet().iterator();k.hasNext();)if(k.next().startsWith("t_"))k.remove();
                try(OutputStream o=getContentResolver().openOutputStream(uri,"wt")){o.write(Backup.escrever("dashboard-leitura",m).getBytes(StandardCharsets.UTF_8));}
                Toast.makeText(this,"Backup salvo.",Toast.LENGTH_LONG).show();return;
            }
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            try(InputStream in=getContentResolver().openInputStream(uri)){
                byte[] buf=new byte[8192];int n;
                while((n=in.read(buf))>0){out.write(buf,0,n);if(out.size()>10485760)throw new IOException("grande demais");}
            }
            Map<String,Object> m=Backup.ler("dashboard-leitura",out.toString("UTF-8"));
            if(!(m.get("books") instanceof String))throw new IllegalArgumentException("sem livros");
            if(m.get("anotacoes")!=null)Anotacao.ler((String)m.get("anotacoes"));
            new AlertDialog.Builder(this).setTitle("Restaurar backup?").setMessage("A fila, o histórico e as anotações atuais serão trocados pelos do arquivo.")
                .setPositiveButton("Restaurar",(d,w)->{restaurar(m);show("Livros");}).setNegativeButton("Cancelar",null).show();
        }catch(IOException e){Toast.makeText(this,"Não consegui acessar o arquivo.",Toast.LENGTH_LONG).show();}
        catch(RuntimeException e){Toast.makeText(this,"Este arquivo não é um backup do Dashboard de Leitura.",Toast.LENGTH_LONG).show();}
    }
    void restaurar(Map<String,Object> m){
        SharedPreferences.Editor e=prefs.edit().clear();
        for(Map.Entry<String,Object> x:m.entrySet()){
            Object v=x.getValue();
            if(v instanceof Boolean)e.putBoolean(x.getKey(),(Boolean)v);
            else if(v instanceof Integer)e.putInt(x.getKey(),(Integer)v);
            else if(v instanceof Long)e.putLong(x.getKey(),(Long)v);
            else e.putString(x.getKey(),(String)v);
        }
        e.apply();carregarCronometro();LembreteReceiver.agendar(this);
        Toast.makeText(this,"Backup restaurado.",Toast.LENGTH_LONG).show();
    }
    static final int PEGAR_PDF=7,SALVAR_BACKUP=8,ABRIR_BACKUP=9;
    String pdfNome,pdfTitulo;
    Button botaoPdf;
    @Override protected void onActivityResult(int req,int res,android.content.Intent dados){
        super.onActivityResult(req,res,dados);
        if(res!=RESULT_OK||dados==null||dados.getData()==null)return;
        final android.net.Uri uri=dados.getData();
        if(req!=PEGAR_PDF){backup(req,uri);return;}
        String nome="Livro em PDF";
        try(android.database.Cursor c=getContentResolver().query(uri,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){
            if(c!=null&&c.moveToFirst()&&c.getString(0)!=null)nome=c.getString(0).replaceFirst("(?i)\\.pdf$","");
        }catch(RuntimeException ignored){}
        if(botaoPdf==null||!botaoPdf.isAttachedToWindow())show("Livros");
        leitor.guardarPdf(pdfNome!=null?pdfTitulo:nome,"PDF do celular",pdfNome!=null?pdfNome:"meu_"+System.currentTimeMillis()+".pdf",0,()->getContentResolver().openInputStream(uri),botaoPdf);
    }
    void removerLivro(int idx){
        String[] b=books().get(idx);
        new AlertDialog.Builder(this).setTitle("Remover livro?")
            .setMessage(b[0]+"\n\nSai da fila"+(b.length>5?" e o arquivo salvo no app é apagado":"")+". O histórico de leitura continua.")
            .setPositiveButton("Remover",(d,w)->{
                List<String[]> todos=books();
                if(b.length>5)Leitor.arquivo(this,b[5]).delete();
                todos.remove(idx);saveBooks(todos);show("Livros");
            }).setNegativeButton("Cancelar",null).show();
    }
    void editBook(int idx){
        List<String[]> bs=books();String[] b=bs.get(idx);
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(20),dp(10),dp(20),0);
        EditText page=input("Página atual");page.setText(b[3]);page.setInputType(InputType.TYPE_CLASS_NUMBER);box.addView(page);
        EditText total=input("Total de páginas");total.setText(b[4]);total.setInputType(InputType.TYPE_CLASS_NUMBER);box.addView(total);
        new AlertDialog.Builder(this).setTitle(b[0]).setView(box)
            .setPositiveButton("Salvar",(d,w)->{b[3]=page.getText().toString();b[4]=total.getText().toString();saveBooks(bs);show("Livros");})
            .setNegativeButton("Cancelar",null).show();
    }

    // ---------- ONLINE (tudo dentro do app, via API) ----------
    void screenOnline(){
        content.addView(tv("🌐 Biblioteca online",22,INK,true));
        content.addView(tv("Livros gratuitos em domínio público. Depois de baixados, abrem sem internet.",13,MUTED,false));
        addSpace(content,8);
        LinearLayout search=card();
        search.addView(tv("Buscar livro",18,INK,true));
        EditText q=input("Título ou autor (ex.: Machado de Assis)");search.addView(q);
        LinearLayout results=new LinearLayout(this);results.setOrientation(LinearLayout.VERTICAL);
        Button gut=btn("Buscar livros para ler",TEAL);
        gut.setOnClickListener(v->{fecharTeclado(v);searchGutenberg(q.getText().toString(),results);});
        lupa(q,()->searchGutenberg(q.getText().toString(),results));
        search.addView(gut);addSpace(search,8);
        CheckBox idiomas=new CheckBox(this);idiomas.setText("PDFs em qualquer idioma");idiomas.setTextColor(INK);
        Button ia=ghost("Buscar em PDF");
        ia.setOnClickListener(v->{fecharTeclado(v);searchArchive(q.getText().toString(),!idiomas.isChecked(),results);});
        Button ol=ghost("Capas e resumos");
        ol.setOnClickListener(v->{fecharTeclado(v);searchOpenLibrary(q.getText().toString(),results);});
        LinearLayout outros=new LinearLayout(this);
        outros.addView(ia,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout.LayoutParams po=new LinearLayout.LayoutParams(0,-2,1);po.leftMargin=dp(8);outros.addView(ol,po);
        search.addView(outros);search.addView(idiomas);
        search.addView(results);content.addView(search);

        LinearLayout sug=card();
        sug.addView(tv("Sugestões para começar",18,INK,true));
        String[][] sugs={{"Dom Casmurro","Machado de Assis"},{"Memorias Posthumas de Braz Cubas","Machado de Assis"},
            {"O Cortiço","Aluísio Azevedo"},{"Iracema","José de Alencar"},{"Os Maias","Eça de Queirós"}};
        for(String[] s:sugs){
            Button b=ghost("📖 "+s[0]+" — "+s[1]);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(4),0,dp(4));b.setLayoutParams(p);
            b.setGravity(Gravity.START);
            b.setOnClickListener(v->{q.setText(s[0]);searchGutenberg(s[0],results);});
            sug.addView(b);
        }
        content.addView(sug);

        LinearLayout dic=card();
        dic.addView(tv("Dicionário online",18,INK,true));
        EditText w=input("Palavra para consultar");dic.addView(w);
        LinearLayout dres=new LinearLayout(this);dres.setOrientation(LinearLayout.VERTICAL);
        Button db=btn("Consultar significado",GOLD);
        db.setOnClickListener(v->{fecharTeclado(v);lookupWord(w.getText().toString().trim(),dres);});
        lupa(w,()->lookupWord(w.getText().toString().trim(),dres));
        dic.addView(db);dic.addView(dres);content.addView(dic);
    }
    void loading(LinearLayout box,String msg){box.removeAllViews();box.addView(tv(msg,14,MUTED,false));}
    /** Abre só por https, seguindo redirecionamentos. Quem chama fecha. */
    InputStream abrirUrl(String url)throws IOException{
        for(int volta=0;volta<6;volta++){
            HttpURLConnection c=(HttpURLConnection)new URL(url.replaceFirst("^http:","https:")).openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(15000);c.setReadTimeout(30000);
            c.setRequestProperty("User-Agent","DashboardDeLeitura/1.6 (Android; uso pessoal)");
            c.setRequestProperty("Accept","application/json,text/plain,*/*");
            int status=c.getResponseCode();
            if(status==200)return c.getInputStream();
            String para=c.getHeaderField("Location"),espera=c.getHeaderField("Retry-After");c.disconnect();
            if(status<300||status>=400||para==null)throw new ErroHttp(status,espera==null?1:Math.max(1,parseInt(espera)));
            url=new URL(c.getURL(),para).toString();
        }
        throw new IOException("redirecionamentos demais");
    }
    /** O site respondeu, mas recusou. */
    static final class ErroHttp extends IOException{
        final int status,espera;
        ErroHttp(int status,int espera){super("HTTP "+status);this.status=status;this.espera=espera;}
        boolean passageiro(){return status==429||status>=500;}
    }
    /** Tenta de novo uma vez quando a falha costuma passar sozinha. */
    String httpGet(String url)throws IOException{
        try{return baixarTexto(url);}
        catch(ErroHttp e){if(!e.passageiro()||e.espera>8)throw e;dormir(e.espera*1000L);}
        catch(java.net.UnknownHostException e){throw e;}
        catch(IOException e){dormir(1000);}
        return baixarTexto(url);
    }
    private static void dormir(long ms){try{Thread.sleep(ms);}catch(InterruptedException e){Thread.currentThread().interrupt();}}
    static String explicar(Exception e){
        if(e instanceof ErroHttp)return ((ErroHttp)e).passageiro()?"O site está ocupado agora. Espere um pouco e tente de novo.":"O site recusou o pedido (código "+((ErroHttp)e).status+").";
        return e instanceof IOException?"Não consegui conectar. Confira a internet e tente de novo.":"O site respondeu de um jeito inesperado. Tente de novo mais tarde.";
    }
    /** Cada busca ganha um número: resposta de busca antiga não aparece por cima da nova. */
    int buscaAtual=0;
    void falhou(LinearLayout box,Exception e,Runnable denovo){
        box.removeAllViews();box.addView(tv(explicar(e),14,ERRO,false));addSpace(box,6);
        Button b=ghost("↻ Tentar de novo");b.setOnClickListener(v->denovo.run());box.addView(b);
    }
    void fecharTeclado(View v){
        ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(v.getWindowToken(),0);
    }
    /** A tecla de lupa do teclado faz o mesmo que o botão. */
    void lupa(EditText e,Runnable acao){
        e.setSingleLine(true);e.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        e.setOnEditorActionListener((v,id,ev)->{if(id!=android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH)return false;fecharTeclado(v);acao.run();return true;});
    }
    private String baixarTexto(String url)throws IOException{
        try(InputStream in=abrirUrl(url);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[8192];int n;while((n=in.read(buf))>0)out.write(buf,0,n);
            return out.toString("UTF-8");
        }
    }
    Bitmap httpBitmap(String url){
        try(InputStream in=abrirUrl(url)){return BitmapFactory.decodeStream(in);}
        catch(Exception e){return null;}
    }
    void searchGutenberg(String query,LinearLayout box){
        String url=Acervo.urlGutenberg(query);
        if(url==null){Toast.makeText(this,"Digite um título ou autor",Toast.LENGTH_SHORT).show();return;}
        loading(box,"Buscando no Project Gutenberg…");final int vez=++buscaAtual;
        new Thread(()->{
            try{
                List<Acervo.Item> itens=Acervo.lerGutenberg(httpGet(url));
                ui.post(()->{
                    if(vez!=buscaAtual)return;
                    box.removeAllViews();
                    if(itens.isEmpty()){box.addView(tv("Nada em texto por esse termo. Tente o sobrenome do autor (títulos antigos usam outra grafia) ou procure em PDF.",14,MUTED,false));
                        addSpace(box,6);Button p=ghost("Procurar “"+query.trim()+"” em PDF");p.setOnClickListener(v->searchArchive(query,true,box));box.addView(p);return;}
                    box.addView(tv("Livros em texto (Project Gutenberg)",14,TEAL,true));
                    for(Acervo.Item it:itens.subList(0,Math.min(15,itens.size())))box.addView(linhaLivro(it,Acervo.urlCapaGutenberg(it.id),"📖 Ler no app",
                        b->leitor.baixarEAbrir(it.titulo,it.autor,Acervo.urlTextoGutenberg(it.id),b)));
                });
            }catch(Exception e){
                ui.post(()->{if(vez==buscaAtual)falhou(box,e,()->searchGutenberg(query,box));});
            }
        }).start();
    }
    interface AoLer{void ler(Button b);}
    View linhaLivro(Acervo.Item it,String capa,String rotulo,AoLer acao){
        LinearLayout row=new LinearLayout(this);row.setPadding(0,dp(8),0,dp(8));
        ImageView iv=new ImageView(this);iv.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(68)));
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);iv.setBackground(bg(CREME,6));row.addView(iv);
        LinearLayout col=new LinearLayout(this);col.setOrientation(LinearLayout.VERTICAL);col.setPadding(dp(12),0,0,0);
        col.addView(tv(it.titulo,16,INK,true));
        col.addView(tv(it.autor+(it.ano.isEmpty()?"":" • "+it.ano),13,MUTED,false));
        addSpace(col,4);Button ler=btn(rotulo,TEAL);ler.setOnClickListener(v->acao.ler(ler));col.addView(ler);addSpace(col,6);
        Button add=ghost("＋ Quero ler");
        add.setOnClickListener(v->{addBook(it.titulo.replace("|"," "),it.autor.replace("|"," "));Toast.makeText(this,"Adicionado à fila",Toast.LENGTH_SHORT).show();});
        col.addView(add);
        row.addView(col,new LinearLayout.LayoutParams(0,-2,1));
        new Thread(()->{Bitmap bm=httpBitmap(capa);if(bm!=null)ui.post(()->iv.setImageBitmap(bm));}).start();
        return row;
    }
    void addBook(String t,String a){
        List<String[]> bs=books();
        for(String[] b:bs)if(b[0].equalsIgnoreCase(t))return;
        bs.add(new String[]{t,a,"Quero ler","0","0"});saveBooks(bs);
    }
    void searchArchive(String termo,boolean soPortugues,LinearLayout box){
        String url=Acervo.urlBusca(termo,soPortugues);
        if(url==null){Toast.makeText(this,"Digite um título ou autor",Toast.LENGTH_SHORT).show();return;}
        loading(box,"Buscando PDFs no Internet Archive…");final int vez=++buscaAtual;
        new Thread(()->{
            try{
                List<Acervo.Item> itens=Acervo.lerBusca(httpGet(url));
                ui.post(()->{
                    if(vez!=buscaAtual)return;
                    box.removeAllViews();
                    if(itens.isEmpty()){box.addView(tv("Nenhum PDF em domínio público por esse termo. Tente só o sobrenome do autor ou inclua outros idiomas.",14,MUTED,false));return;}
                    box.addView(tv("PDFs do Internet Archive: até "+Acervo.ANO_LIMITE+" ou marcados como domínio público",14,TEAL,true));
                    for(Acervo.Item it:itens)box.addView(linhaLivro(it,Acervo.urlCapa(it.id),"📄 Ler PDF no app",b->baixarDoArchive(it,b)));
                });
            }catch(Exception e){
                ui.post(()->{if(vez==buscaAtual)falhou(box,e,()->searchArchive(termo,soPortugues,box));});
            }
        }).start();
    }
    void baixarDoArchive(Acervo.Item it,Button ler){
        String nome=Leitor.nomeDoArchive(it.id);
        if(Leitor.arquivo(this,nome).exists()){leitor.abrirDaBusca(it.titulo,it.autor,nome);return;}
        ler.setEnabled(false);ler.setText("Verificando…");
        new Thread(()->{
            Acervo.Pdf achado=null;boolean falhou=false;
            try{achado=Acervo.escolherPdf(it.id,httpGet(Acervo.urlDetalhes(it.id)));}catch(Exception e){falhou=true;}
            final Acervo.Pdf pdf=achado;final boolean erro=falhou;
            ui.post(()->{
                ler.setEnabled(true);ler.setText("📄 Ler PDF no app");
                if(!ler.isShown())return;
                if(pdf==null){Toast.makeText(this,erro?"Sem conexão agora. Tente de novo.":"Este item não tem PDF livre para baixar.",Toast.LENGTH_LONG).show();return;}
                new AlertDialog.Builder(this).setTitle("Baixar o livro?")
                    .setMessage(it.titulo+"\n\nTamanho: "+Acervo.tamanho(pdf.bytes)+". Depois de baixado, abre sem internet.")
                    .setPositiveButton("Baixar",(d,w)->leitor.guardarPdf(it.titulo,it.autor,nome,pdf.bytes,()->abrirUrl(pdf.url),ler))
                    .setNegativeButton("Cancelar",null).show();
            });
        }).start();
    }
    void searchOpenLibrary(String query,LinearLayout box){
        if(query.trim().isEmpty()){Toast.makeText(this,"Digite um título ou autor",Toast.LENGTH_SHORT).show();return;}
        loading(box,"Buscando capas e sinopses…");final int vez=++buscaAtual;
        new Thread(()->{
            try{
                String url="https://openlibrary.org/search.json?limit=10&fields=title,author_name,cover_i,first_publish_year,key&q="
                    +URLEncoder.encode(query.trim(),"UTF-8");
                JSONObject root=new JSONObject(httpGet(url));
                JSONArray docs=root.optJSONArray("docs");
                ui.post(()->{
                    if(vez!=buscaAtual)return;
                    box.removeAllViews();
                    if(docs==null||docs.length()==0){box.addView(tv("Nada encontrado por esse termo.",14,MUTED,false));return;}
                    box.addView(tv("Capas e resumos (Open Library). Aqui não dá para ler o livro.",14,TEAL,true));
                    for(int i=0;i<docs.length();i++){
                        try{
                            JSONObject d=docs.getJSONObject(i);
                            String t=d.optString("title","(sem título)");
                            String author="";JSONArray au=d.optJSONArray("author_name");
                            if(au!=null&&au.length()>0)author=au.optString(0);
                            int year=d.optInt("first_publish_year",0);
                            int cover=d.optInt("cover_i",0);
                            String key=d.optString("key","");
                            final String ft=t,fa=author,fk=key;
                            LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setPadding(0,dp(8),0,dp(8));
                            ImageView iv=new ImageView(this);iv.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(68)));
                            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);iv.setBackground(bg(CREME,6));
                            row.addView(iv);
                            LinearLayout col=new LinearLayout(this);col.setOrientation(LinearLayout.VERTICAL);
                            col.setPadding(dp(12),0,0,0);
                            col.addView(tv(ft,16,INK,true));
                            col.addView(tv(fa+(year>0?" • "+year:""),13,MUTED,false));
                            TextView syn=tv("",13,MUTED,false);col.addView(syn);
                            Button add=ghost("＋ Quero ler");
                            add.setOnClickListener(v->{addBook(ft,fa);Toast.makeText(this,"Adicionado à fila",Toast.LENGTH_SHORT).show();});
                            col.addView(add);
                            row.addView(col,new LinearLayout.LayoutParams(0,-2,1));
                            box.addView(row);
                            if(cover>0)new Thread(()->{Bitmap bm=httpBitmap("https://covers.openlibrary.org/b/id/"+cover+"-M.jpg");
                                if(bm!=null)ui.post(()->iv.setImageBitmap(bm));}).start();
                            if(!fk.isEmpty())new Thread(()->{
                                try{JSONObject w=new JSONObject(httpGet("https://openlibrary.org"+fk+".json"));
                                    Object desc=w.opt("description");String s="";
                                    if(desc instanceof String)s=(String)desc;
                                    else if(desc instanceof JSONObject)s=((JSONObject)desc).optString("value","");
                                    s=s.replaceAll("[*_]{2}","").replaceAll("\\[([^\\]]*)\\]\\([^)]*\\)","$1").trim();
                                    if(s.length()>320)s=s.substring(0,320)+"…";
                                    final String fs=s;if(!fs.isEmpty())ui.post(()->syn.setText(fs));
                                }catch(Exception ignored){}
                            }).start();
                        }catch(Exception ignored){}
                    }
                });
            }catch(Exception e){
                ui.post(()->{if(vez==buscaAtual)falhou(box,e,()->searchOpenLibrary(query,box));});
            }
        }).start();
    }
    /** Palavras já consultadas: repetir não gasta internet. */
    final Map<String,String> consultadas=new HashMap<>();
    void lookupWord(String word,LinearLayout box){
        if(word.isEmpty())return;
        String pronta=consultadas.get(word);
        if(pronta!=null){box.removeAllViews();box.addView(tv(pronta,15,INK,false));return;}
        loading(box,"Consultando…");
        new Thread(()->{
            String achado="";Exception erro=null;
            try{
                for(String t:Dicionario.tentativas(word)){
                    achado=Dicionario.ler(httpGet(Dicionario.url(t)));
                    if(!achado.isEmpty()){if(!t.equalsIgnoreCase(word))achado=t+"\n"+achado;break;}
                }
            }catch(Exception e){erro=e;}
            if(achado.isEmpty())try{
                achado=new JSONObject(httpGet("https://pt.wikipedia.org/api/rest_v1/page/summary/"+URLEncoder.encode(word,"UTF-8").replace("+","%20"))).optString("extract","");
                if(!achado.isEmpty())achado="Na Wikipédia:\n"+achado;
            }catch(ErroHttp e){if(e.status!=404&&erro==null)erro=e;}
            catch(Exception e){if(erro==null)erro=e;}
            final String fr=achado;final Exception falha=erro;
            ui.post(()->{
                if(!fr.isEmpty()){consultadas.put(word,fr);box.removeAllViews();box.addView(tv(fr,15,INK,false));}
                else if(falha!=null)falhou(box,falha,()->lookupWord(word,box));
                else{box.removeAllViews();box.addView(tv("Não achei “"+word+"”. Livros antigos usam outra grafia: tente a atual (ex.: “elle” → “ele”).",15,INK,false));}
            });
        }).start();
    }

    List<Anotacao> anotacoes(){
        try{return Anotacao.ler(prefs.getString("anotacoes","[]"));}catch(IllegalArgumentException e){return new ArrayList<>();}
    }
    boolean salvarAnotacao(String livro,int pagina,String texto){
        if(texto.trim().isEmpty())return false;
        List<Anotacao> l=anotacoes();l.add(0,new Anotacao(livro,pagina,texto.trim(),System.currentTimeMillis()));
        prefs.edit().putString("anotacoes",Anotacao.escrever(l)).apply();return true;
    }
    void apagarAnotacao(Anotacao n){
        new AlertDialog.Builder(this).setTitle("Apagar anotação?").setMessage(n.texto)
            .setPositiveButton("Apagar",(d,w)->{
                List<Anotacao> l=anotacoes();
                for(int i=l.size()-1;i>=0;i--)if(l.get(i).quando==n.quando&&l.get(i).texto.equals(n.texto))l.remove(i);
                prefs.edit().putString("anotacoes",Anotacao.escrever(l)).apply();show("Notas");
            }).setNegativeButton("Cancelar",null).show();
    }
    void screenNotes(){
        content.addView(tv("📝 Anotações",22,INK,true));
        content.addView(tv("Ideias, frases e o que ficou da leitura, separadas por livro. No leitor, toque em ☰ e “Anotar nesta página”.",13,MUTED,false));
        addSpace(content,8);
        LinearLayout add=card();
        List<String> opcoes=new ArrayList<>();
        for(String[] b:books())if(b[2].equals("Lendo"))opcoes.add(b[0]);
        for(String[] b:books())if(!b[2].equals("Lendo"))opcoes.add(b[0]);
        opcoes.add("Sem livro");
        Spinner livro=new Spinner(this);
        livro.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,opcoes));
        add.addView(livro);
        EditText pag=input("Página (opcional)");pag.setInputType(InputType.TYPE_CLASS_NUMBER);add.addView(pag);
        EditText note=input("Escreva uma anotação…");note.setMinLines(3);note.setGravity(Gravity.TOP);add.addView(note);
        Button save=btn("Salvar anotação",TEAL);
        save.setOnClickListener(v->{
            boolean semLivro=livro.getSelectedItemPosition()==opcoes.size()-1;
            if(salvarAnotacao(semLivro?"":opcoes.get(livro.getSelectedItemPosition()),parseInt(pag.getText().toString()),note.getText().toString()))show("Notas");
        });
        add.addView(save);content.addView(add);
        String notes=prefs.getString("notes","");
        List<Anotacao> todas=anotacoes();
        if(notes.isEmpty()&&todas.isEmpty())content.addView(tv("Nenhuma anotação ainda.",14,MUTED,false));
        for(Map.Entry<String,List<Anotacao>> g:Anotacao.porLivro(todas).entrySet()){
            LinearLayout c=card();c.addView(tv(g.getKey().isEmpty()?"Sem livro":g.getKey(),17,INK,true));
            for(Anotacao n:g.getValue()){
                addSpace(c,8);
                c.addView(tv(new SimpleDateFormat("dd/MM/yyyy HH:mm",Locale.US).format(new Date(n.quando))+(n.pagina>0?" • página "+n.pagina:""),12,GOLD,true));
                TextView x=tv(n.texto,15,INK,false);x.setTextIsSelectable(true);c.addView(x);
                TextView ap=tv("Apagar",13,ERRO,false);ap.setPadding(0,dp(6),dp(20),dp(6));ap.setOnClickListener(v->apagarAnotacao(n));
                c.addView(ap,new LinearLayout.LayoutParams(-2,-2));
            }
            content.addView(c);
        }
        if(!notes.isEmpty()){
            LinearLayout c=card();c.addView(tv("Anotações antigas",17,INK,true));
            for(String line:notes.split("\n")){addSpace(c,6);c.addView(tv(line,15,INK,false));}
            content.addView(c);
        }
        LinearLayout bk=card();
        bk.addView(tv("Backup",18,INK,true));
        bk.addView(tv("Salva num arquivo a fila, as páginas, o histórico e as anotações. Os livros não vão junto: depois de restaurar, baixe de novo e a leitura continua na mesma página.",13,MUTED,false));
        addSpace(bk,6);
        Button sb=btn("Salvar backup",TEAL);
        sb.setOnClickListener(v->pedirArquivo(new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT).setType("application/json")
            .putExtra(android.content.Intent.EXTRA_TITLE,"dashboard-leitura-backup.json"),SALVAR_BACKUP));
        bk.addView(sb);addSpace(bk,6);
        Button rb=ghost("Restaurar backup");
        rb.setOnClickListener(v->pedirArquivo(new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).setType("*/*"),ABRIR_BACKUP));
        bk.addView(rb);content.addView(bk);
        LinearLayout about=card();
        about.addView(tv("Sobre este app",16,INK,true));
        about.addView(tv("Mesmos objetivos do Dashboard de Leitura: 30 min/dia em 3 sessões de 10, livro atual e registro só quando você conta. A internet entra como auxílio — domínio público, capas, sinopses e dicionário por API, tudo dentro do aplicativo, sem abrir navegador. Obra protegida: só a sua cópia ou ebook oficial.",13,MUTED,false));
        content.addView(about);
    }
    @Override protected void onDestroy(){super.onDestroy();ui.removeCallbacksAndMessages(null);}
}
