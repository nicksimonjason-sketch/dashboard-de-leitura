package br.com.salomao.dashboardleitura;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import android.text.SpannableString;
import android.text.style.BackgroundColorSpan;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Leitor de domínio público: livro salvo no aparelho, paginado, com posição e sessão. */
final class Leitor {
    static final int POR_PAGINA = 1200;
    private final MainActivity m;
    private List<String> paginas;
    private String titulo, arquivo;
    /** Página de onde a pessoa saltou, para poder voltar; -1 = nenhuma. */
    private int antesDoSalto = -1;
    private String destaque = "";
    private SeekBar trilho;
    private HorizontalScrollView lado;
    private int pagina, maiorPagina;
    boolean aberto;
    private boolean pausadoPeloSistema;
    private TextView corpo, info;
    private Button relogio;
    private PdfRenderer pdf;
    private ImageView folha;
    private Bitmap desenho;
    private float zoom = 1f;
    private boolean baixando;

    Leitor(MainActivity m) { this.m = m; }

    static boolean ehPdf(String nome) { return nome.endsWith(".pdf"); }

    /** PDFs ficam fora do backup automático do Android, que tem limite de 25 MB. */
    static File arquivo(MainActivity m, String nome) {
        return new File(ehPdf(nome) ? m.getNoBackupFilesDir() : m.getFilesDir(), nome);
    }

    static int paginasDoPdf(File f) throws IOException {
        try (ParcelFileDescriptor d = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
             PdfRenderer r = new PdfRenderer(d)) { return r.getPageCount(); }
        catch (SecurityException e) { throw new IOException("PDF com senha"); }
    }

    static String nomeDoArchive(String id) { return "ia_" + id.replaceAll("[^A-Za-z0-9._-]", "_") + ".pdf"; }

    interface Fonte { InputStream abrir() throws IOException; }

    /** Copia para o aparelho, confere se é um PDF que abre e coloca na fila. */
    void guardarPdf(String titulo, String autor, String nome, long esperado, Fonte fonte, Button botao) {
        if (baixando) { Toast.makeText(m, "Espere o outro livro terminar.", Toast.LENGTH_SHORT).show(); return; }
        baixando = true;
        final String antes = botao.getText().toString();
        botao.setEnabled(false); botao.setText("Baixando…");
        new Thread(() -> {
            File tmp = arquivo(m, "baixando.pdf");
            String erro = null;
            try {
                try (InputStream in = fonte.abrir(); OutputStream out = new FileOutputStream(tmp)) {
                    if (in == null) throw new IOException("não abriu");
                    byte[] buf = new byte[65536]; int n; long lidos = 0, avisados = 0;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n); lidos += n;
                        if (lidos - avisados > 524288) {
                            avisados = lidos;
                            final String quanto = esperado > 0 ? Math.min(99, lidos * 100 / esperado) + "%" : Acervo.tamanho(lidos);
                            m.ui.post(() -> botao.setText("Baixando… " + quanto));
                        }
                    }
                }
                if (paginasDoPdf(tmp) < 1) throw new IOException("PDF vazio");
                if (!tmp.renameTo(arquivo(m, nome))) throw new IOException("não salvou");
            } catch (Exception e) { erro = "Não consegui abrir este PDF. Confira a conexão e o espaço livre, ou tente outra edição."; }
            tmp.delete();
            final String falha = erro;
            m.ui.post(() -> {
                baixando = false; botao.setEnabled(true); botao.setText(antes);
                if (falha != null) { Toast.makeText(m, falha, Toast.LENGTH_LONG).show(); return; }
                registrarNaFila(titulo, autor, nome);
                if (botao.isShown()) abrir(titulo, nome);
                else Toast.makeText(m, "Livro salvo: está na aba Livros", Toast.LENGTH_LONG).show();
            });
        }).start();
    }

    static String ler(File f) throws IOException {
        try (InputStream in = new FileInputStream(f); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString("UTF-8");
        }
    }

    /** Baixa (só na primeira vez), coloca o livro como "Lendo" e abre na página salva. */
    void baixarEAbrir(String titulo, String autor, String url, Button botao) {
        final String nome = "livro_" + Integer.toHexString(url.hashCode()) + ".txt";
        if (arquivo(m, nome).exists()) { registrarNaFila(titulo, autor, nome); abrir(titulo, nome); return; }
        botao.setEnabled(false); botao.setText("Baixando…");
        new Thread(() -> {
            try {
                String texto = Logica.limpar(m.httpGet(url));
                if (texto.isEmpty()) throw new IOException("texto vazio");
                File tmp = arquivo(m, nome + ".tmp");
                try (OutputStream o = new FileOutputStream(tmp)) { o.write(texto.getBytes(StandardCharsets.UTF_8)); }
                if (!tmp.renameTo(arquivo(m, nome))) throw new IOException("não salvou");
                m.ui.post(() -> {
                    registrarNaFila(titulo, autor, nome);
                    // só abre sozinho se a pessoa ainda estiver na tela da busca
                    if (botao.isShown()) abrir(titulo, nome);
                    else Toast.makeText(m, "Livro baixado: está na aba Livros", Toast.LENGTH_LONG).show();
                });
            } catch (Exception e) {
                m.ui.post(() -> {
                    botao.setEnabled(true); botao.setText("Ler no app");
                    Toast.makeText(m, "Não consegui baixar. Confira a conexão.", Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private void registrarNaFila(String titulo, String autor, String nome) {
        String t = titulo.replace("|", " ").replace("\n", " "), a = autor.replace("|", " ").replace("\n", " ");
        List<String[]> todos = m.books();
        String[] livro = null;
        for (String[] b : todos) if (b.length > 5 && b[5].equals(nome)) livro = b;
        if (livro == null) for (String[] b : todos) if (b.length == 5 && b[0].equalsIgnoreCase(t)) { todos.remove(b); break; }
        if (livro == null) {
            int total = 0;
            try { total = ehPdf(nome) ? paginasDoPdf(arquivo(m, nome)) : Logica.paginar(ler(arquivo(m, nome)), POR_PAGINA).size(); } catch (IOException ignored) {}
            todos.add(new String[]{t, a, "Quero ler", "0", String.valueOf(total), nome});
        }
        m.saveBooks(todos);
    }

    void abrirDaBusca(String titulo, String autor, String nome) { registrarNaFila(titulo, autor, nome); abrir(titulo, nome); }

    void abrir(String titulo, String nome) {
        if (!arquivo(m, nome).exists()) {
            if (nome.startsWith("meu_")) m.escolherPdf(nome, titulo);
            else Toast.makeText(m, "O arquivo deste livro não está neste celular. Baixe de novo na aba Online: a página fica guardada.", Toast.LENGTH_LONG).show();
            return;
        }
        fecharPdf(); zoom = 1f;
        try {
            if (ehPdf(nome)) {
                ParcelFileDescriptor d = ParcelFileDescriptor.open(arquivo(m, nome), ParcelFileDescriptor.MODE_READ_ONLY);
                try { pdf = new PdfRenderer(d); } catch (IOException | RuntimeException e) { d.close(); throw new IOException(e); }
            } else paginas = Logica.paginar(ler(arquivo(m, nome)), POR_PAGINA);
        } catch (IOException e) { Toast.makeText(m, "Arquivo do livro não encontrado.", Toast.LENGTH_LONG).show(); return; }
        this.titulo = titulo; arquivo = nome; antesDoSalto = -1; destaque = "";
        List<String[]> todos = m.books();
        pagina = 0;
        for (String[] b : todos) {
            if (b.length > 5 && b[5].equals(nome)) {
                b[2] = "Lendo";
                pagina = Math.max(0, Math.min(total() - 1, m.parseInt(b[3]) - 1));
            } else if (b[2].equals("Lendo")) b[2] = "Quero ler";
        }
        m.saveBooks(todos);
        maiorPagina = pagina;
        aberto = true;
        desenhar();
        m.iniciarCronometro();
    }

    private int total() { return pdf != null ? pdf.getPageCount() : paginas.size(); }

    private void fecharPdf() {
        if (folha != null) folha.setImageDrawable(null);
        if (desenho != null) { desenho.recycle(); desenho = null; }
        if (pdf != null) { pdf.close(); pdf = null; }
        folha = null; lado = null;
    }

    private void mudarZoom(float d) {
        zoom = Math.max(1f, Math.min(3f, zoom + d));
        desenharFolha();
    }

    /** Desenha a página do PDF na largura da tela vezes o zoom. */
    private void desenharFolha() {
        int largura = Math.round((m.getResources().getDisplayMetrics().widthPixels - m.dp(32)) * zoom);
        try (PdfRenderer.Page p = pdf.openPage(pagina)) {
            int altura = Math.max(1, Math.round(largura * (float) p.getHeight() / p.getWidth()));
            // limite de memória: acima disso a imagem é ampliada pela tela
            float corte = Math.min(1f, (float) Math.sqrt(9_000_000.0 / ((double) largura * altura)));
            Bitmap novo = Bitmap.createBitmap(Math.max(1, (int) (largura * corte)), Math.max(1, (int) (altura * corte)), Bitmap.Config.ARGB_8888);
            novo.eraseColor(Color.WHITE);
            p.render(novo, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            folha.setImageBitmap(novo);
            if (desenho != null) desenho.recycle();
            desenho = novo;
            folha.setLayoutParams(new FrameLayout.LayoutParams(largura, altura));
            folha.setColorFilter(tema() == 2 ? new ColorMatrixColorFilter(new float[]{-.82f,0,0,0,235, 0,-.85f,0,0,225, 0,0,-.88f,0,210, 0,0,0,1,0}) : null);
        } catch (RuntimeException | OutOfMemoryError e) {
            Toast.makeText(m, "Não consegui mostrar esta página.", Toast.LENGTH_SHORT).show();
        }
    }

    /* ---------- aparência ---------- */
    private static final int[] FUNDO = {MainActivity.PAPER, 0xFFFFFFFF, 0xFF1D1814}, TINTA = {MainActivity.INK, 0xFF1F1F1F, 0xFFE6D9C3},
        APAGADA = {MainActivity.MUTED, 0xFF666666, 0xFFA99A85}, BOTAO = {MainActivity.CREME, 0xFFEFEFEF, 0xFF3A312A};
    private static final String[] TEMAS = {"Creme", "Branco", "Noite"}, ESPACOS = {"Junto", "Médio", "Largo"};
    private int tema() { return Math.max(0, Math.min(2, m.prefs.getInt("leitor_tema", 0))); }
    private int espaco() { return Math.max(0, Math.min(2, m.prefs.getInt("leitor_espaco", 1))); }

    private Button leve(String s, String descricao, View.OnClickListener ao) {
        Button b = m.ghost(s);
        b.setTextColor(TINTA[tema()]); b.setBackground(m.bg(BOTAO[tema()], 14));
        b.setMinWidth(0); b.setMinimumWidth(0);
        if (descricao != null) b.setContentDescription(descricao);
        b.setOnClickListener(ao);
        return b;
    }

    private void desenhar() {
        final int t = tema();
        m.modoLeitura(true, FUNDO[t], t == 2);
        LinearLayout c = m.content;
        c.removeAllViews();
        corpo = null;

        LinearLayout topo = new LinearLayout(m);
        topo.setGravity(Gravity.CENTER_VERTICAL);
        topo.addView(leve("‹ Sair", "Sair do livro", v -> m.show("Livros")), new LinearLayout.LayoutParams(-2, -2));
        relogio = leve("", "Pausar ou continuar o cronômetro", v -> m.toggleTimer());
        relogio.setBackgroundColor(Color.TRANSPARENT);
        topo.addView(relogio, new LinearLayout.LayoutParams(0, -2, 1));
        topo.addView(leve(pdf != null ? "Aa" : "Aa Letra", "Letra, tamanho e fundo", v -> aparencia()), new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams pm = new LinearLayout.LayoutParams(m.dp(52), -2); pm.leftMargin = m.dp(6);
        topo.addView(leve("☰", "Menu do livro", v -> menu()), pm);
        c.addView(topo);
        TextView nome = m.tv(titulo, 13, APAGADA[t], false);
        nome.setSingleLine(true); nome.setEllipsize(android.text.TextUtils.TruncateAt.END); nome.setGravity(Gravity.CENTER);
        nome.setPadding(0, m.dp(6), 0, m.dp(10));
        c.addView(nome);

        if (pdf != null) {
            lado = new HorizontalScrollView(m);
            folha = new ImageView(m);
            folha.setScaleType(ImageView.ScaleType.FIT_XY);
            folha.setContentDescription("Página do livro");
            lado.addView(folha);
            ouvirGestos(lado, null);
            c.addView(lado);
        } else {
            corpo = m.tv("", 18, TINTA[t], false);
            corpo.setPadding(m.dp(6), 0, m.dp(6), 0);
            corpo.setTextIsSelectable(true);
            vestirTexto();
            ouvirGestos(corpo, corpo);
            c.addView(corpo);
        }
        m.addSpace(c, 14);

        LinearLayout navegar = new LinearLayout(m);
        Button depois = m.btn("Próxima ›", MainActivity.TEAL);
        depois.setOnClickListener(v -> virar(1));
        navegar.addView(leve("‹ Anterior", null, v -> virar(-1)), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams pd = new LinearLayout.LayoutParams(0, -2, 2); pd.leftMargin = m.dp(8);
        navegar.addView(depois, pd);
        c.addView(navegar);
        trilho = new SeekBar(m);
        trilho.setMax(Math.max(1, total() - 1));
        trilho.setPadding(m.dp(16), m.dp(14), m.dp(16), m.dp(6));
        trilho.setContentDescription("Posição no livro");
        trilho.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean daPessoa) { if (daPessoa) info.setText("Ir para a página " + (p + 1)); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) { ir(s.getProgress()); }
        });
        c.addView(trilho);
        info = m.tv("", 13, APAGADA[t], false);
        info.setGravity(Gravity.CENTER);
        c.addView(info);
        m.addSpace(c, 12);
        c.addView(leve("✓ Encerrar e registrar sessão", null, v -> m.encerrarSessao("Livros")));
        if (!m.prefs.getBoolean("leitor_dica", false)) {
            m.addSpace(c, 8);
            c.addView(m.tv(pdf != null ? "Deslize o dedo para os lados para virar a página. Em Aa ficam o zoom e o modo noite."
                : "Deslize o dedo para os lados para virar a página. Toque numa palavra para ver o significado (usa internet).", 13, APAGADA[t], false));
        }
        mostrarPagina();
    }

    private void vestirTexto() {
        corpo.setTextSize(Fontes.tamanho(m.prefs));
        corpo.setTypeface(Fontes.letra(m, Fontes.escolhida(m.prefs)));
        corpo.setLineSpacing(0, new float[]{1.2f, 1.4f, 1.65f}[espaco()]);
    }

    /** Deslizar vira a página; no texto, toque simples mostra o significado. Segurar continua selecionando. */
    private void ouvirGestos(View v, final TextView texto) {
        final GestureDetector g = new GestureDetector(m, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onSingleTapConfirmed(MotionEvent e) {
                if (texto == null || texto.hasSelection()) return false;
                String p = Logica.palavraEm(texto.getText().toString(), texto.getOffsetForPosition(e.getX(), e.getY()));
                if (p != null) significado(p);
                return false;
            }
            @Override public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                if (a == null || b == null || (texto != null ? texto.hasSelection() : zoom > 1f)) return false;
                float dx = b.getRawX() - a.getRawX(), dy = b.getRawY() - a.getRawY();
                if (Math.abs(dx) < m.dp(60) || Math.abs(dx) < Math.abs(dy) * 1.5f) return false;
                m.prefs.edit().putBoolean("leitor_dica", true).apply();
                final int d = dx < 0 ? 1 : -1;
                m.ui.post(() -> { if (aberto) virar(d); });
                return true;
            }
        });
        v.setOnTouchListener((x, e) -> { g.onTouchEvent(e); return false; });
    }

    private void aparencia() {
        final LinearLayout c = new LinearLayout(m);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(m.dp(20), m.dp(12), m.dp(20), m.dp(4));
        if (pdf != null) {
            c.addView(m.tv("Em PDF a página é uma imagem: dá para ampliar, mas não trocar a letra. Livros em texto permitem as duas coisas.", 13, MainActivity.MUTED, false));
            m.addSpace(c, 8);
            linha(c, "Zoom", new String[]{"−", "+"}, -1, i -> mudarZoom(i == 0 ? -0.5f : 0.5f));
        } else {
            letras(c);
            linha(c, "Espaço entre linhas", ESPACOS, espaco(), i -> { m.prefs.edit().putInt("leitor_espaco", i).apply(); vestirTexto(); });
        }
        linha(c, "Fundo", TEMAS, tema(), i -> { m.prefs.edit().putInt("leitor_tema", i).apply(); desenhar(); });
        ScrollView rola = new ScrollView(m);
        rola.addView(c);
        new AlertDialog.Builder(m).setTitle("Aparência").setView(rola).setPositiveButton("Pronto", null).show();
    }

    /** Amostra, tamanho e tipo de letra; tudo muda na hora. */
    private void letras(LinearLayout c) {
        final TextView amostra = m.tv("Capitu, apesar daqueles olhos que o diabo lhe deu…", 18, MainActivity.INK, false);
        amostra.setBackground(m.bg(MainActivity.CAMPO, 12));
        amostra.setPadding(m.dp(12), m.dp(10), m.dp(12), m.dp(10));
        amostra.setMaxLines(3);
        c.addView(amostra);
        m.addSpace(c, 12);

        final TextView rotulo = m.tv("", 14, MainActivity.MUTED, true);
        c.addView(rotulo);
        final SeekBar barra = new SeekBar(m);
        barra.setMax(Fontes.MAIOR - Fontes.MENOR);
        barra.setContentDescription("Tamanho da letra");
        final Runnable vestir = () -> {
            int t = Fontes.tamanho(m.prefs);
            rotulo.setText("Tamanho da letra: " + t);
            amostra.setTextSize(t);
            amostra.setTypeface(Fontes.letra(m, Fontes.escolhida(m.prefs)));
            if (barra.getProgress() != t - Fontes.MENOR) barra.setProgress(t - Fontes.MENOR);
            if (corpo != null) vestirTexto();
        };
        barra.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean daPessoa) {
                if (daPessoa) { m.prefs.edit().putInt("fonte", Fontes.MENOR + p).apply(); vestir.run(); }
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        LinearLayout l = new LinearLayout(m);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(0, m.dp(4), 0, m.dp(12));
        for (final int d : new int[]{-1, 0, 1}) {
            if (d == 0) { l.addView(barra, new LinearLayout.LayoutParams(0, -2, 1)); continue; }
            Button b = m.ghost(d < 0 ? "A−" : "A+");
            b.setContentDescription(d < 0 ? "Diminuir a letra" : "Aumentar a letra");
            b.setOnClickListener(v -> { m.prefs.edit().putInt("fonte", Math.max(Fontes.MENOR, Math.min(Fontes.MAIOR, Fontes.tamanho(m.prefs) + d))).apply(); vestir.run(); });
            b.setMinWidth(0); b.setMinimumWidth(0);
            l.addView(b, new LinearLayout.LayoutParams(m.dp(56), -2));
        }
        c.addView(l);

        c.addView(m.tv("Tipo de letra", 14, MainActivity.MUTED, true));
        final Button[] bs = new Button[Fontes.LISTA.length];
        LinearLayout par = null;
        for (int i = 0; i < bs.length; i++) {
            final int fi = i;
            bs[i] = m.ghost(Fontes.LISTA[i][1]);
            bs[i].setTextSize(16);
            bs[i].setTypeface(Fontes.letra(m, i));
            bs[i].setOnClickListener(v -> { m.prefs.edit().putString("leitor_fonte", Fontes.LISTA[fi][0]).apply(); marcar(bs, fi); vestir.run(); });
            if (i % 2 == 0) { par = new LinearLayout(m); par.setPadding(0, m.dp(4), 0, m.dp(2)); c.addView(par); }
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
            if (i % 2 == 1) p.leftMargin = m.dp(6);
            par.addView(bs[i], p);
        }
        marcar(bs, Fontes.escolhida(m.prefs));
        m.addSpace(c, 10);
        vestir.run();
    }

    private interface Escolha { void em(int i); }

    /** Linha de botões; marcado = -1 quando não há opção escolhida. */
    private void linha(LinearLayout pai, String rotulo, String[] nomes, int marcado, Escolha ao) {
        pai.addView(m.tv(rotulo, 14, MainActivity.MUTED, true));
        LinearLayout l = new LinearLayout(m);
        l.setPadding(0, m.dp(4), 0, m.dp(12));
        final Button[] bs = new Button[nomes.length];
        for (int i = 0; i < nomes.length; i++) {
            final int fi = i;
            bs[i] = m.ghost(nomes[i]);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) p.leftMargin = m.dp(6);
            l.addView(bs[i], p);
            bs[i].setOnClickListener(v -> { ao.em(fi); if (marcado >= 0) marcar(bs, fi); });
        }
        if (marcado >= 0) marcar(bs, marcado);
        pai.addView(l);
    }
    private void marcar(Button[] bs, int n) {
        for (int i = 0; i < bs.length; i++) {
            bs[i].setBackground(m.bg(i == n ? MainActivity.TEAL : MainActivity.CREME, 14));
            bs[i].setTextColor(i == n ? MainActivity.CARD : MainActivity.INK);
        }
    }

    /* ---------- menu do livro ---------- */
    private void menu() {
        final List<String> nomes = new ArrayList<>();
        final List<Runnable> acoes = new ArrayList<>();
        if (antesDoSalto >= 0) { final int volta = antesDoSalto; nomes.add("↩ Voltar para a página " + (volta + 1)); acoes.add(() -> ir(volta)); }
        final boolean marcada = marcadas().contains(pagina);
        nomes.add("📝 Anotar nesta página"); acoes.add(() -> anotar(""));
        nomes.add(marcada ? "🔖 Desmarcar esta página" : "🔖 Marcar esta página"); acoes.add(() -> alternarMarca());
        if (!marcadas().isEmpty()) { nomes.add("Páginas marcadas (" + marcadas().size() + ")"); acoes.add(() -> {
            List<Treino.Marco> l = new ArrayList<>();
            for (int p : marcadas()) l.add(new Treino.Marco(p, pdf != null ? "" : inicio(p)));
            escolher("Páginas marcadas", l);
        }); }
        if (pdf == null) {
            nomes.add("Índice de capítulos"); acoes.add(() -> {
                List<Treino.Marco> l = Treino.capitulos(paginas);
                if (l.isEmpty()) Toast.makeText(m, "Não encontrei capítulos neste texto.", Toast.LENGTH_LONG).show();
                else escolher("Capítulos", l);
            });
            nomes.add("Buscar no livro"); acoes.add(this::perguntarBusca);
        }
        nomes.add("Ir para a página…"); acoes.add(this::perguntarPagina);
        new AlertDialog.Builder(m).setTitle(titulo).setItems(nomes.toArray(new String[0]), (d, i) -> acoes.get(i).run()).show();
    }
    private String inicio(int p) {
        String t = paginas.get(p).replace("\n", " ");
        return t.length() > 60 ? t.substring(0, 60) + "…" : t;
    }
    private void escolher(String nome, final List<Treino.Marco> l) {
        String[] itens = new String[l.size()];
        int atual = 0;
        for (int i = 0; i < itens.length; i++) {
            Treino.Marco x = l.get(i);
            itens[i] = "p. " + (x.pagina + 1) + (x.texto.isEmpty() ? "" : "  " + x.texto);
            if (x.pagina <= pagina) atual = i;
        }
        AlertDialog d = new AlertDialog.Builder(m).setTitle(nome).setItems(itens, (x, i) -> ir(l.get(i).pagina)).setNegativeButton("Fechar", null).create();
        d.show();
        d.getListView().setSelection(Math.max(0, atual - 1));
    }
    private void perguntarBusca() {
        final EditText q = m.input("Palavra ou frase");
        q.setSingleLine(true);
        new AlertDialog.Builder(m).setTitle("Buscar no livro").setView(q).setNegativeButton("Cancelar", null)
            .setPositiveButton("Buscar", (d, w) -> {
                String t = q.getText().toString().trim();
                List<Treino.Marco> l = Treino.buscar(paginas, t, 100);
                if (l.isEmpty()) { Toast.makeText(m, "Nada encontrado. Livros antigos usam outra grafia (ex.: “elle”).", Toast.LENGTH_LONG).show(); return; }
                destaque = t;
                escolher(l.size() == 100 ? "Primeiras 100 páginas" : l.size() == 1 ? "1 página" : l.size() + " páginas", l);
            }).show();
    }
    private void perguntarPagina() {
        final EditText q = m.input("De 1 a " + total());
        q.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        new AlertDialog.Builder(m).setTitle("Ir para a página").setView(q).setNegativeButton("Cancelar", null)
            .setPositiveButton("Ir", (d, w) -> { int p = m.parseInt(q.getText().toString()); if (p > 0) ir(Math.min(total(), p) - 1); }).show();
    }

    /** Páginas marcadas deste livro; a preferência guarda uma linha "arquivo|página" para cada. */
    private TreeSet<Integer> marcadas() {
        TreeSet<Integer> s = new TreeSet<>();
        for (String l : m.prefs.getString("marcadores", "").split("\n"))
            if (l.startsWith(arquivo + "|")) { int p = m.parseInt(l.substring(arquivo.length() + 1)); if (p < total()) s.add(p); }
        return s;
    }
    private void alternarMarca() {
        String linha = arquivo + "|" + pagina;
        List<String> l = new ArrayList<>(Arrays.asList(m.prefs.getString("marcadores", "").split("\n")));
        l.remove("");
        boolean tirou = l.remove(linha);
        if (!tirou) l.add(linha);
        m.prefs.edit().putString("marcadores", android.text.TextUtils.join("\n", l)).apply();
        Toast.makeText(m, tirou ? "Marca retirada" : "Página marcada", Toast.LENGTH_SHORT).show();
        mostrarPagina();
    }

    /** Completou 10 minutos no meio da leitura: registra e segue, sem sair da página. */
    void sessaoCompleta() {
        new AlertDialog.Builder(m).setTitle("10 minutos de leitura 🎉").setMessage("Quer registrar esta sessão e continuar lendo?")
            .setPositiveButton("Continuar lendo", (d, w) -> { m.registrarSessao(); m.iniciarCronometro(); })
            .setNegativeButton("Encerrar", (d, w) -> m.encerrarSessao("Livros"))
            .setCancelable(false).show();
    }

    private void significado(String palavra) {
        LinearLayout caixa = new LinearLayout(m);
        caixa.setOrientation(LinearLayout.VERTICAL);
        caixa.setPadding(m.dp(20), m.dp(10), m.dp(20), m.dp(10));
        ScrollView rola = new ScrollView(m);
        rola.setBackgroundColor(MainActivity.CARD);
        rola.addView(caixa);
        new AlertDialog.Builder(m).setTitle(palavra).setView(rola)
            .setPositiveButton("Fechar", null)
            .setNeutralButton("Anotar", (d, w) -> anotar(palavra + ": ")).show();
        m.lookupWord(palavra, caixa);
    }

    private void anotar(String inicio) {
        final int onde = pagina + 1; final String livro = titulo;
        EditText texto = m.input("O que ficou desta página?");
        texto.setMinLines(4); texto.setGravity(Gravity.TOP);
        texto.setText(inicio); texto.setSelection(inicio.length());
        new AlertDialog.Builder(m).setTitle("Anotação • página " + onde).setView(texto)
            .setPositiveButton("Salvar", (d, w) -> {
                if (m.salvarAnotacao(livro, onde, texto.getText().toString()))
                    Toast.makeText(m, "Anotação salva na aba Notas", Toast.LENGTH_SHORT).show();
            }).setNegativeButton("Cancelar", null).show();
    }

    private void virar(int d) {
        int nova = pagina + d;
        if (nova < 0) return;
        if (nova >= total()) { Toast.makeText(m, "Fim do livro. Parabéns!", Toast.LENGTH_LONG).show(); return; }
        pagina = nova;
        if (pagina > maiorPagina) { maiorPagina = pagina; m.somarPagina(); }
        mostrarPagina();
    }

    /** Salto: não conta como página lida e permite voltar. */
    private void ir(int p) {
        if (p != pagina) { antesDoSalto = pagina; pagina = p; maiorPagina = Math.max(maiorPagina, p); }
        mostrarPagina();
    }

    private void mostrarPagina() {
        trilho.setProgress(pagina);
        String onde = (marcadas().contains(pagina) ? "🔖 " : "") + "Página " + (pagina + 1) + " de " + total() + " (" + ((pagina + 1) * 100 / total()) + "%)";
        if (pdf != null) { desenharFolha(); lado.scrollTo(0, 0); }
        else {
            String texto = paginas.get(pagina);
            SpannableString s = new SpannableString(texto);
            String onde2 = Treino.simples(texto), alvo = Treino.simples(destaque);
            for (int k = alvo.isEmpty() ? -1 : onde2.indexOf(alvo); k >= 0; k = onde2.indexOf(alvo, k + alvo.length()))
                s.setSpan(new BackgroundColorSpan(tema() == 2 ? 0xFF7A4A1E : 0xFFF3CF8E), k, k + alvo.length(), 0);
            corpo.setText(s);
            int palavras = 0;
            for (int i = pagina; i < paginas.size(); i++) palavras += Logica.contarPalavras(paginas.get(i));
            int min = Math.max(1, palavras / Math.max(100, m.prefs.getInt("ppm_medido", 200)));
            onde += " • faltam ~" + (min >= 60 ? (min / 60) + " h " + (min % 60) + " min" : min + " min");
        }
        info.setText(onde);
        List<String[]> todos = m.books();
        for (String[] b : todos) if (b.length > 5 && b[5].equals(arquivo)) {
            b[3] = String.valueOf(pagina + 1); b[4] = String.valueOf(total());
        }
        m.saveBooks(todos);
        ((View) m.content.getParent()).scrollTo(0, 0);
        atualizarRelogio();
    }

    void atualizarRelogio() {
        if (!aberto || relogio == null) return;
        relogio.setText((m.timerRunning ? "⏸ " : "▶ ") + m.fmt(m.timerElapsed()));
        m.telaAcesa(m.timerRunning);
    }

    /** Saiu do leitor: o tempo para de contar, mas fica guardado. */
    void sair() {
        if (!aberto) return;
        aberto = false;
        m.modoLeitura(false, MainActivity.PAPER, false);
        m.telaAcesa(false);
        m.pausarCronometro();
        fecharPdf();
    }

    void segundoPlano() {
        if (aberto && m.timerRunning) { pausadoPeloSistema = true; m.pausarCronometro(); }
    }

    void voltou() {
        if (aberto && pausadoPeloSistema) { pausadoPeloSistema = false; m.iniciarCronometro(); }
    }
}
