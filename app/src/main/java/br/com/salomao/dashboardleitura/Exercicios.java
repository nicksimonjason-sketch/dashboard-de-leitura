package br.com.salomao.dashboardleitura;

import android.view.Gravity;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Treino: velocidade com compreensão, RSVP no livro atual e tabela de Schulte. */
final class Exercicios {
    private final MainActivity m;
    boolean rsvpRodando;
    private Runnable tique;
    private int grupo = 1;

    Exercicios(MainActivity m) { this.m = m; }

    /* título, texto, e 3 perguntas: enunciado, certa, errada, errada */
    static final String[][] TEXTOS = {
        {"O relógio da praça",
         "Na praça de uma cidade pequena havia um relógio que atrasava sete minutos por dia. O relojoeiro, seu Anselmo, prometera consertá-lo em março, mas faltava uma peça que só se fabricava longe dali. Enquanto esperavam, os moradores fizeram um acordo curioso: ninguém reclamaria do atraso, desde que o padeiro continuasse a abrir pelo relógio da igreja. Com o tempo, as crianças passaram a chegar sorrindo à escola, sempre alguns minutos depois, e a professora resolveu começar o dia com uma história. Quando a peça finalmente chegou, em agosto, houve quem pedisse a seu Anselmo que não a instalasse.",
         "Quanto o relógio atrasava?", "Sete minutos por dia", "Sete minutos por semana", "Uma hora por dia",
         "Por que o conserto demorou?", "Faltava uma peça feita longe", "O relojoeiro viajou", "A praça estava em obras",
         "Quando a peça chegou?", "Em agosto", "Em março", "Em dezembro"},
        {"A horta do telhado",
         "Dona Célia começou a plantar no telhado do prédio porque o apartamento quase não recebia sol. Levou primeiro três vasos de manjericão, depois tomates, e por fim um pé de limão dentro de um barril cortado ao meio. O síndico temia infiltrações e exigiu que todos os vasos ficassem sobre estrados de madeira. Ela aceitou sem discutir. No verão, o problema não foi a água, mas o vento, que derrubava os tomateiros à noite. A solução veio de um vizinho pescador, que amarrou uma rede velha entre duas colunas. Desde então, quem sobe para estender roupa desce com um punhado de folhas.",
         "Por que ela foi plantar no telhado?", "O apartamento quase não tinha sol", "O síndico pediu", "Queria vender limões",
         "O que o síndico exigiu?", "Vasos sobre estrados", "Menos vasos", "Uma taxa mensal",
         "Qual foi o problema no verão?", "O vento", "A infiltração", "Os insetos"},
        {"Cartas devolvidas",
         "Durante vinte anos, Irineu trabalhou na seção de cartas sem destinatário dos correios. Sua tarefa era descobrir para onde mandar envelopes com endereço incompleto. Ele desconfiava primeiro do número, depois do nome da rua, e só em último caso do bairro. Certa vez, recebeu uma carta endereçada apenas à moça da janela azul. Em vez de devolvê-la, caminhou no sábado por três ruas antigas até encontrar a casa. A destinatária já era avó. Leu a carta de pé, na calçada, riu muito e disse que o remetente sempre fora atrasado. Irineu voltou sem perguntar o resto da história.",
         "Onde Irineu trabalhava?", "Na seção de cartas sem destinatário", "No balcão de selos", "Numa biblioteca",
         "De que ele desconfiava primeiro?", "Do número", "Do bairro", "Do nome do remetente",
         "Como a destinatária reagiu?", "Riu muito", "Chorou", "Rasgou a carta"}
    };

    void tela() {
        parar();
        LinearLayout c = m.content;
        c.addView(m.tv("Treino de leitura", 22, MainActivity.INK, true));
        c.addView(m.tv("Velocidade só vale se a compreensão acompanha.", 13, MainActivity.MUTED, false));
        m.addSpace(c, 8);
        teste();
        rsvp();
        schulte();
    }

    private void teste() {
        LinearLayout card = m.card();
        card.addView(m.tv("1. Velocidade e compreensão", 18, MainActivity.INK, true));
        card.addView(m.tv("Leia um texto no seu ritmo, toque em Terminei e responda 3 perguntas sem voltar ao texto.", 13, MainActivity.MUTED, false));
        Button comecar = m.btn("▶ Fazer o teste", MainActivity.TEAL);
        card.addView(comecar);
        String hist = m.prefs.getString("exercicios", "");
        if (!hist.isEmpty()) {
            card.addView(m.tv("Sua evolução", 15, MainActivity.INK, true));
            String[] l = hist.split("\n");
            for (int i = l.length - 1; i >= Math.max(0, l.length - 6); i--) {
                String[] p = l[i].split("\\|");
                card.addView(m.tv(p[0] + " — " + p[1] + " palavras/min • " + p[2] + " de 3", 14, MainActivity.INK, false));
                card.addView(m.barra(600, m.parseInt(p[1])));
            }
        }
        comecar.setOnClickListener(v -> lerTexto(m.prefs.getInt("proximo_texto", 0) % TEXTOS.length));
        m.content.addView(card);
    }

    private void lerTexto(int n) {
        String[] t = TEXTOS[n];
        m.content.removeAllViews();
        m.content.addView(m.tv(t[0], 20, MainActivity.INK, true));
        LinearLayout card = m.card();
        TextView corpo = m.tv(t[1], 18, MainActivity.INK, false);
        corpo.setLineSpacing(0, 1.35f);
        card.addView(corpo);
        m.content.addView(card);
        final long inicio = System.currentTimeMillis();
        Button fim = m.btn("Terminei de ler", MainActivity.GOLD);
        fim.setOnClickListener(v -> perguntas(n, Logica.ppm(Logica.contarPalavras(t[1]), System.currentTimeMillis() - inicio)));
        m.content.addView(fim);
        ((android.view.View) m.content.getParent()).scrollTo(0, 0);
    }

    private void perguntas(int n, int ppm) {
        String[] t = TEXTOS[n];
        m.content.removeAllViews();
        m.content.addView(m.tv("Sem olhar o texto:", 20, MainActivity.INK, true));
        final RadioGroup[] grupos = new RadioGroup[3];
        final int[] certas = new int[3];
        for (int q = 0; q < 3; q++) {
            int base = 2 + q * 4;
            LinearLayout card = m.card();
            card.addView(m.tv(t[base], 16, MainActivity.INK, true));
            grupos[q] = new RadioGroup(m);
            List<String> op = new ArrayList<>(Arrays.asList(t[base + 1], t[base + 2], t[base + 3]));
            Collections.shuffle(op);
            for (String o : op) {
                RadioButton r = new RadioButton(m);
                r.setText(o); r.setTextColor(MainActivity.INK); r.setTextSize(15);
                r.setId(android.view.View.generateViewId());
                grupos[q].addView(r);
                if (o.equals(t[base + 1])) certas[q] = r.getId();
            }
            card.addView(grupos[q]);
            m.content.addView(card);
        }
        Button conferir = m.btn("Conferir", MainActivity.TEAL);
        conferir.setOnClickListener(v -> {
            int acertos = 0;
            for (int q = 0; q < 3; q++) {
                if (grupos[q].getCheckedRadioButtonId() == -1) {
                    Toast.makeText(m, "Responda as 3 perguntas", Toast.LENGTH_SHORT).show(); return;
                }
                if (grupos[q].getCheckedRadioButtonId() == certas[q]) acertos++;
            }
            resultado(n, ppm, acertos);
        });
        m.content.addView(conferir);
        ((android.view.View) m.content.getParent()).scrollTo(0, 0);
    }

    private void resultado(int n, int ppm, int acertos) {
        String linha = new SimpleDateFormat("dd/MM", Locale.US).format(new Date()) + "|" + ppm + "|" + acertos;
        String antes = m.prefs.getString("exercicios", "");
        android.content.SharedPreferences.Editor e = m.prefs.edit()
                .putString("exercicios", antes.isEmpty() ? linha : antes + "\n" + linha)
                .putInt("proximo_texto", n + 1);
        String conselho;
        if (acertos == 3) conselho = "Ótima compreensão. O treino palavra a palavra subiu 25 ppm.";
        else if (acertos == 2) conselho = "Boa. Mantenha o ritmo até acertar as 3.";
        else conselho = "Vá mais devagar: primeiro compreender, depois acelerar.";
        // medida só vale para estimar tempo de leitura quando houve compreensão
        if (acertos >= 2 && ppm >= 80 && ppm <= 800) e.putInt("ppm_medido", ppm);
        if (acertos == 3) e.putInt("ppm", Math.min(600, m.prefs.getInt("ppm", 250) + 25));
        e.apply();
        m.content.removeAllViews();
        LinearLayout card = m.card();
        card.addView(m.tv(ppm + " palavras/min", 30, MainActivity.INK, true));
        card.addView(m.tv(acertos + " de 3 respostas certas", 18, MainActivity.TEAL, true));
        card.addView(m.tv(conselho, 14, MainActivity.MUTED, false));
        m.content.addView(card);
        Button voltar = m.btn("Voltar ao treino", MainActivity.TEAL);
        voltar.setOnClickListener(v -> m.show("Treino"));
        m.content.addView(voltar);
    }

    /** Texto do treino: a página atual do livro baixado; sem livro, um texto do app. */
    private String textoAtual() {
        for (String[] b : m.books())
            if (b[2].equals("Lendo") && b.length > 5 && !Leitor.ehPdf(b[5])) {
                try {
                    List<String> p = Logica.paginar(Leitor.ler(Leitor.arquivo(m, b[5])), Leitor.POR_PAGINA);
                    return p.get(Math.max(0, Math.min(p.size() - 1, m.parseInt(b[3]) - 1)));
                } catch (Exception ignored) {}
            }
        return MainActivity.SAMPLE;
    }

    private void rsvp() {
        LinearLayout card = m.card();
        card.addView(m.tv("2. Ritmo (palavras no centro)", 18, MainActivity.INK, true));
        String texto = textoAtual();
        card.addView(m.tv(texto.equals(MainActivity.SAMPLE) ? "Usando o texto de treino do app. Para treinar no seu livro, abra um do Gutenberg na aba Online (PDF não serve aqui)."
                : "Usando a página atual do seu livro. O treino não move o marcador.", 13, MainActivity.MUTED, false));
        final String[] palavras = texto.trim().split("\\s+");
        final int[] i = {0};
        TextView visor = m.tv("Pronto?", 28, MainActivity.INK, true);
        visor.setGravity(Gravity.CENTER); visor.setMinLines(2); visor.setPadding(0, m.dp(20), 0, m.dp(20));
        card.addView(visor);
        TextView vel = m.tv("", 15, MainActivity.TEAL, true);
        vel.setGravity(Gravity.CENTER);
        card.addView(vel);
        Runnable rotulo = () -> vel.setText(m.prefs.getInt("ppm", 250) + " palavras/min • grupos de " + grupo);
        rotulo.run();
        Button menos = m.ghost("− 25"), mais = m.ghost("+ 25"), grupos = m.ghost("Grupo"), iniciar = m.btn("▶ Treinar", MainActivity.TEAL);
        menos.setOnClickListener(v -> { m.prefs.edit().putInt("ppm", Math.max(100, m.prefs.getInt("ppm", 250) - 25)).apply(); rotulo.run(); });
        mais.setOnClickListener(v -> { m.prefs.edit().putInt("ppm", Math.min(600, m.prefs.getInt("ppm", 250) + 25)).apply(); rotulo.run(); });
        grupos.setOnClickListener(v -> { grupo = grupo % 3 + 1; rotulo.run(); });
        iniciar.setOnClickListener(v -> {
            if (rsvpRodando) { parar(); iniciar.setText("▶ Continuar"); return; }
            rsvpRodando = true; iniciar.setText("⏸ Pausar");
            tique = new Runnable() {
                public void run() {
                    if (!rsvpRodando) return;
                    if (i[0] >= palavras.length) { rsvpRodando = false; i[0] = 0; visor.setText("Fim ✓"); iniciar.setText("▶ Treinar de novo"); return; }
                    StringBuilder s = new StringBuilder();
                    int n = 0;
                    while (n < grupo && i[0] < palavras.length) { s.append(palavras[i[0]++]).append(' '); n++; }
                    visor.setText(s.toString().trim());
                    m.ui.postDelayed(this, 60000L * n / m.prefs.getInt("ppm", 250));
                }
            };
            m.ui.post(tique);
        });
        LinearLayout linha = new LinearLayout(m);
        for (Button b : new Button[]{menos, grupos, mais}) linha.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(linha);
        m.addSpace(card, 6);
        card.addView(iniciar);
        m.content.addView(card);
    }

    void parar() {
        rsvpRodando = false;
        if (tique != null) m.ui.removeCallbacks(tique);
    }

    private void schulte() {
        LinearLayout card = m.card();
        card.addView(m.tv("3. Tabela de Schulte (campo visual)", 18, MainActivity.INK, true));
        card.addView(m.tv("Olhe para o centro e toque de 1 a 25 em ordem.", 13, MainActivity.MUTED, false));
        GridLayout grade = new GridLayout(m);
        grade.setColumnCount(5);
        List<Integer> nums = new ArrayList<>();
        for (int i = 1; i <= 25; i++) nums.add(i);
        Collections.shuffle(nums);
        final int[] prox = {1};
        final long[] t0 = {0};
        int recorde = m.prefs.getInt("schulte_recorde", 0);
        TextView status = m.tv("Próximo: 1" + (recorde > 0 ? " • recorde " + recorde + " s" : ""), 15, MainActivity.TEAL, true);
        for (int n : nums) {
            Button b = m.ghost(String.valueOf(n));
            b.setTextSize(17);
            b.setOnClickListener(v -> {
                if (n != prox[0]) return;
                if (n == 1) t0[0] = System.currentTimeMillis();
                b.setEnabled(false); b.setText("✓");
                if (++prox[0] > 25) {
                    int s = (int) Math.max(1, Math.round((System.currentTimeMillis() - t0[0]) / 1000.0));
                    boolean novo = recorde == 0 || s < recorde;
                    if (novo) m.prefs.edit().putInt("schulte_recorde", s).apply();
                    status.setText("Completo em " + s + " s" + (novo ? " • novo recorde!" : " • recorde " + recorde + " s"));
                } else status.setText("Próximo: " + prox[0]);
            });
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = 0; p.height = m.dp(52); p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            p.setMargins(m.dp(3), m.dp(3), m.dp(3), m.dp(3));
            b.setLayoutParams(p);
            grade.addView(b);
        }
        card.addView(grade);
        card.addView(status);
        Button outra = m.ghost("↻ Nova tabela");
        outra.setOnClickListener(v -> m.show("Treino"));
        card.addView(outra);
        m.content.addView(card);
    }
}
