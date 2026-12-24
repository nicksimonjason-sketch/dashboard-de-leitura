package br.com.salomao.dashboardleitura;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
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
    private String titulo;
    private int pagina, maiorPagina;
    boolean aberto;
    private boolean pausadoPeloSistema;
    private TextView corpo, info;
    private ProgressBar barra;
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
        this.titulo = titulo;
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
        folha = null;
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
        } catch (RuntimeException | OutOfMemoryError e) {
            Toast.makeText(m, "Não consegui mostrar esta página.", Toast.LENGTH_SHORT).show();
        }
    }

    private void desenhar() {
        LinearLayout c = m.content;
        c.removeAllViews();
        c.addView(m.tv(titulo, 20, MainActivity.INK, true));
        info = m.tv("", 13, MainActivity.MUTED, false);
        c.addView(info);
        barra = m.barra(total(), 0);
        c.addView(barra);

        LinearLayout ferramentas = new LinearLayout(m);
        Button menor = m.ghost(pdf != null ? "Zoom −" : "A−"), maior = m.ghost(pdf != null ? "Zoom +" : "A+");
        relogio = m.ghost("");
        menor.setOnClickListener(v -> { if (pdf != null) mudarZoom(-0.5f); else fonte(-2); });
        maior.setOnClickListener(v -> { if (pdf != null) mudarZoom(0.5f); else fonte(2); });
        relogio.setOnClickListener(v -> m.toggleTimer());
        ferramentas.addView(menor, new LinearLayout.LayoutParams(0, -2, 1));
        ferramentas.addView(relogio, new LinearLayout.LayoutParams(0, -2, 2));
        ferramentas.addView(maior, new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(ferramentas);
        m.addSpace(c, 8);

        if (pdf != null) {
            HorizontalScrollView lado = new HorizontalScrollView(m);
            folha = new ImageView(m);
            folha.setScaleType(ImageView.ScaleType.FIT_XY);
            lado.addView(folha);
            c.addView(lado);
            m.addSpace(c, 8);
        } else {
        LinearLayout cartao = m.card();
        corpo = m.tv("", m.prefs.getInt("fonte", 18), MainActivity.INK, false);
        corpo.setLineSpacing(0, 1.35f);
        corpo.setTextIsSelectable(true);
        // toque simples = significado; segurar continua selecionando o texto
        final TextView alvo = corpo;
        final GestureDetector toque = new GestureDetector(m, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onSingleTapConfirmed(MotionEvent e) {
                if (alvo.hasSelection()) return false;
                String p = Logica.palavraEm(alvo.getText().toString(), alvo.getOffsetForPosition(e.getX(), e.getY()));
                if (p != null) significado(p);
                return false;
            }
        });
        corpo.setOnTouchListener((v, e) -> { toque.onTouchEvent(e); return false; });
        cartao.addView(corpo);
        c.addView(cartao);
        c.addView(m.tv("Toque numa palavra para ver o significado (usa internet).", 12, MainActivity.MUTED, false));
        m.addSpace(c, 8);
        }

        LinearLayout navegar = new LinearLayout(m);
        Button antes = m.ghost("← Anterior"), depois = m.btn("Próxima →", MainActivity.TEAL);
        antes.setOnClickListener(v -> virar(-1));
        depois.setOnClickListener(v -> virar(1));
        navegar.addView(antes, new LinearLayout.LayoutParams(0, -2, 1));
        navegar.addView(depois, new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(navegar);
        m.addSpace(c, 8);
        Button anotar = m.ghost("📝 Anotar nesta página");
        anotar.setOnClickListener(v -> anotar(""));
        c.addView(anotar);
        m.addSpace(c, 8);
        Button fim = m.btn("✓ Encerrar e registrar sessão", MainActivity.GOLD);
        fim.setOnClickListener(v -> m.encerrarSessao("Livros"));
        c.addView(fim);
        mostrarPagina();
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

    private void fonte(int d) {
        int f = Math.max(14, Math.min(28, m.prefs.getInt("fonte", 18) + d));
        m.prefs.edit().putInt("fonte", f).apply();
        corpo.setTextSize(f);
    }

    private void virar(int d) {
        int nova = pagina + d;
        if (nova < 0) return;
        if (nova >= total()) { Toast.makeText(m, "Fim do livro. Parabéns!", Toast.LENGTH_LONG).show(); return; }
        pagina = nova;
        if (pagina > maiorPagina) { maiorPagina = pagina; m.somarPagina(); }
        mostrarPagina();
    }

    private void mostrarPagina() {
        barra.setProgress(pagina + 1);
        String onde = "Página " + (pagina + 1) + " de " + total() + " (" + ((pagina + 1) * 100 / total()) + "%)";
        if (pdf != null) { desenharFolha(); info.setText(onde); }
        else {
        corpo.setText(paginas.get(pagina));
        int palavras = 0;
        for (int i = pagina; i < paginas.size(); i++) palavras += Logica.contarPalavras(paginas.get(i));
        int min = Math.max(1, palavras / Math.max(100, m.prefs.getInt("ppm_medido", 200)));
        info.setText(onde + " • faltam ~"
                + (min >= 60 ? (min / 60) + " h " + (min % 60) + " min" : min + " min"));
        }
        List<String[]> todos = m.books();
        for (String[] b : todos) if (b[0].length() > 0 && b[2].equals("Lendo") && b.length > 5) {
            b[3] = String.valueOf(pagina + 1); b[4] = String.valueOf(total());
        }
        m.saveBooks(todos);
        ((View) m.content.getParent()).scrollTo(0, 0);
        atualizarRelogio();
    }

    void atualizarRelogio() {
        if (aberto && relogio != null) relogio.setText((m.timerRunning ? "⏸ " : "▶ ") + m.fmt(m.timerElapsed()));
    }

    /** Saiu do leitor: o tempo para de contar, mas fica guardado. */
    void sair() {
        if (!aberto) return;
        aberto = false;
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
