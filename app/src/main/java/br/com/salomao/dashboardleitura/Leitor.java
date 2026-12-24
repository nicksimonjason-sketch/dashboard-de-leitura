package br.com.salomao.dashboardleitura;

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

    Leitor(MainActivity m) { this.m = m; }

    static File arquivo(MainActivity m, String nome) { return new File(m.getFilesDir(), nome); }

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
            try { total = Logica.paginar(ler(arquivo(m, nome)), POR_PAGINA).size(); } catch (IOException ignored) {}
            todos.add(new String[]{t, a, "Quero ler", "0", String.valueOf(total), nome});
        }
        m.saveBooks(todos);
    }

    void abrir(String titulo, String nome) {
        try { paginas = Logica.paginar(ler(arquivo(m, nome)), POR_PAGINA); }
        catch (IOException e) { Toast.makeText(m, "Arquivo do livro não encontrado.", Toast.LENGTH_LONG).show(); return; }
        this.titulo = titulo;
        List<String[]> todos = m.books();
        pagina = 0;
        for (String[] b : todos) {
            if (b.length > 5 && b[5].equals(nome)) {
                b[2] = "Lendo";
                pagina = Math.max(0, Math.min(paginas.size() - 1, m.parseInt(b[3]) - 1));
            } else if (b[2].equals("Lendo")) b[2] = "Quero ler";
        }
        m.saveBooks(todos);
        maiorPagina = pagina;
        aberto = true;
        desenhar();
        m.iniciarCronometro();
    }

    private void desenhar() {
        LinearLayout c = m.content;
        c.removeAllViews();
        c.addView(m.tv(titulo, 20, MainActivity.INK, true));
        info = m.tv("", 13, MainActivity.MUTED, false);
        c.addView(info);
        barra = m.barra(paginas.size(), 0);
        c.addView(barra);

        LinearLayout ferramentas = new LinearLayout(m);
        Button menor = m.ghost("A−"), maior = m.ghost("A+");
        relogio = m.ghost("");
        menor.setOnClickListener(v -> fonte(-2));
        maior.setOnClickListener(v -> fonte(2));
        relogio.setOnClickListener(v -> m.toggleTimer());
        ferramentas.addView(menor, new LinearLayout.LayoutParams(0, -2, 1));
        ferramentas.addView(relogio, new LinearLayout.LayoutParams(0, -2, 2));
        ferramentas.addView(maior, new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(ferramentas);
        m.addSpace(c, 8);

        LinearLayout cartao = m.card();
        corpo = m.tv("", m.prefs.getInt("fonte", 18), MainActivity.INK, false);
        corpo.setLineSpacing(0, 1.35f);
        corpo.setTextIsSelectable(true);
        cartao.addView(corpo);
        c.addView(cartao);

        LinearLayout navegar = new LinearLayout(m);
        Button antes = m.ghost("← Anterior"), depois = m.btn("Próxima →", MainActivity.TEAL);
        antes.setOnClickListener(v -> virar(-1));
        depois.setOnClickListener(v -> virar(1));
        navegar.addView(antes, new LinearLayout.LayoutParams(0, -2, 1));
        navegar.addView(depois, new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(navegar);
        m.addSpace(c, 8);
        Button fim = m.btn("✓ Encerrar e registrar sessão", MainActivity.GOLD);
        fim.setOnClickListener(v -> m.encerrarSessao("Livros"));
        c.addView(fim);
        mostrarPagina();
    }

    private void fonte(int d) {
        int f = Math.max(14, Math.min(28, m.prefs.getInt("fonte", 18) + d));
        m.prefs.edit().putInt("fonte", f).apply();
        corpo.setTextSize(f);
    }

    private void virar(int d) {
        int nova = pagina + d;
        if (nova < 0) return;
        if (nova >= paginas.size()) { Toast.makeText(m, "Fim do livro. Parabéns!", Toast.LENGTH_LONG).show(); return; }
        pagina = nova;
        if (pagina > maiorPagina) { maiorPagina = pagina; m.somarPagina(); }
        mostrarPagina();
    }

    private void mostrarPagina() {
        corpo.setText(paginas.get(pagina));
        barra.setProgress(pagina + 1);
        int palavras = 0;
        for (int i = pagina; i < paginas.size(); i++) palavras += Logica.contarPalavras(paginas.get(i));
        int min = Math.max(1, palavras / Math.max(100, m.prefs.getInt("ppm_medido", 200)));
        info.setText("Página " + (pagina + 1) + " de " + paginas.size() + " (" + ((pagina + 1) * 100 / paginas.size()) + "%) • faltam ~"
                + (min >= 60 ? (min / 60) + " h " + (min % 60) + " min" : min + " min"));
        List<String[]> todos = m.books();
        for (String[] b : todos) if (b[0].length() > 0 && b[2].equals("Lendo") && b.length > 5) {
            b[3] = String.valueOf(pagina + 1); b[4] = String.valueOf(paginas.size());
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
    }

    void segundoPlano() {
        if (aberto && m.timerRunning) { pausadoPeloSistema = true; m.pausarCronometro(); }
    }

    void voltou() {
        if (aberto && pausadoPeloSistema) { pausadoPeloSistema = false; m.iniciarCronometro(); }
    }
}
