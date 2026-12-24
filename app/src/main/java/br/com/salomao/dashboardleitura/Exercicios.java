package br.com.salomao.dashboardleitura;

import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.BackgroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Treino do dia: velocidade com compreensão, guia visual, complete o trecho e Schulte. Ritmo é extra. */
final class Exercicios {
    private final MainActivity m;
    /** Dentro de um exercício: o botão voltar do celular leva à lista. */
    boolean dentro;
    private boolean rodando;
    private Runnable tique;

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
         "Como a destinatária reagiu?", "Riu muito", "Chorou", "Rasgou a carta"},
        {"O barco emprestado",
         "Todo inverno, Tomé emprestava o barco ao cunhado, e todo inverno o barco voltava com um defeito novo. Primeiro foi um remo trocado por outro mais curto; depois, a âncora perdida perto da ilha. No terceiro ano, Tomé resolveu não reclamar. Pediu apenas que o cunhado anotasse num caderno cada passeio, com o tempo, a pesca e o que tivesse quebrado. O caderno voltou cheio, e os consertos vieram feitos. O cunhado explicou que, ao escrever, sentia vergonha de deixar a linha dos consertos em aberto. Desde então, o caderno mora dentro do barco, embrulhado em lona, e já está no segundo volume.",
         "O que se perdeu perto da ilha?", "A âncora", "Um remo", "O caderno",
         "O que Tomé pediu no terceiro ano?", "Que anotasse cada passeio", "Que pagasse os consertos", "Que devolvesse o barco antes",
         "Por que os consertos passaram a vir feitos?", "O cunhado tinha vergonha de deixar em aberto", "Tomé ameaçou não emprestar", "Um pescador ajudava"},
        {"A biblioteca do ônibus",
         "O motorista Josué percebeu que a linha 42 parava onze minutos no ponto final, e que os passageiros passavam esse tempo olhando para o chão. Pendurou então uma sacola com seis livros atrás do banco. A regra era simples: quem quisesse levar um livro deixava outro no lugar. Na primeira semana sumiram quatro. Josué não disse nada e repôs a sacola com revistas velhas. No mês seguinte, os quatro livros voltaram, acompanhados de mais nove, e um deles trazia um bilhete pedindo desculpas pela demora: a leitora tinha letra miúda para vencer e dois empregos. Hoje a sacola virou estante, e o ponto final ganhou um banco.",
         "Quanto tempo o ônibus ficava parado?", "Onze minutos", "Quarenta e dois minutos", "Seis minutos",
         "Qual era a regra?", "Levar um e deixar outro", "Devolver em uma semana", "Ler só dentro do ônibus",
         "O que explicava a demora no bilhete?", "Letra miúda e dois empregos", "Uma viagem", "Uma doença"},
        {"O silêncio do poço",
         "Quando o poço da fazenda secou, chamaram três pessoas para opinar. O engenheiro mediu o terreno e sugeriu cavar mais doze metros. O vizinho garantiu que a culpa era dos eucaliptos plantados no morro. A avó, que ninguém tinha chamado, perguntou apenas quando tinham limpado o fundo pela última vez. Ninguém soube responder. Desceram com cordas e encontraram um palmo de barro duro, folhas e uma chaleira de ferro. Limpo o fundo, a água voltou em dois dias, mais fria do que antes. O engenheiro cobrou a visita, o vizinho manteve a opinião, e a chaleira foi parar na prateleira da cozinha.",
         "O que o engenheiro sugeriu?", "Cavar mais doze metros", "Cortar os eucaliptos", "Limpar o fundo",
         "Quem fez a pergunta que resolveu o caso?", "A avó", "O vizinho", "O engenheiro",
         "O que encontraram no fundo?", "Barro, folhas e uma chaleira", "Uma corda antiga", "Raízes de eucalipto"},
        {"A partitura riscada",
         "Marta comprou num sebo uma partitura cheia de riscos a lápis. Pensou em apagá-los, mas o professor pediu que tocasse primeiro como estava escrito e depois como estava riscado. A versão impressa era correta e um pouco fria. A riscada pedia pausas em lugares estranhos e, no fim, repetia baixinho os quatro primeiros compassos. Marta estranhou, estudou uma semana e acabou preferindo a segunda. No verso da última folha havia uma data e a frase: tocar assim quando ele dormir. Só então as pausas fizeram sentido. Eram os momentos de escutar se a criança ainda respirava devagar no quarto ao lado.",
         "Onde ela comprou a partitura?", "Num sebo", "Na escola de música", "Num leilão",
         "O que a versão riscada repetia no fim?", "Os quatro primeiros compassos", "A última nota", "O refrão inteiro",
         "Para que serviam as pausas?", "Escutar se a criança dormia", "Virar a página", "Descansar as mãos"},
        {"O mapa errado",
         "O guia distribuiu cópias de um mapa antigo e avisou que ele tinha um erro. Não disse qual. O grupo de estudantes passou a manhã desconfiando de tudo: contaram pontes, conferiram curvas do rio, discutiram a posição de uma capela. Ao meio-dia, haviam anotado dezessete detalhes que ninguém costuma notar naquela trilha. O erro, afinal, era pequeno: o norte estava inclinado alguns graus. Uma aluna reclamou que podiam ter sido avisados. O guia respondeu que, no ano anterior, entregara o mapa certo, e que o grupo atravessara o vale inteiro sem levantar os olhos do papel.",
         "Qual era o erro do mapa?", "O norte inclinado", "Uma ponte a mais", "A capela fora do lugar",
         "Quantos detalhes o grupo anotou?", "Dezessete", "Sete", "Doze",
         "O que aconteceu com o mapa certo no ano anterior?", "O grupo não olhou em volta", "O grupo se perdeu", "Ninguém quis usá-lo"}
    };

    /* letra, nome, para que serve */
    private static final String[][] LISTA = {
        {"L", "Velocidade e compreensão", "Leia um texto curto e responda sem olhar. Mede o seu ritmo real • 2 min"},
        {"G", "Guia visual", "Siga o destaque pelo texto, sem voltar os olhos. Usa o seu livro • 2 min"},
        {"C", "Complete o trecho", "Leia uma página e lembre as palavras que o autor usou. Treina atenção • 3 min"},
        {"S", "Tabela de Schulte", "Ache os números de 1 a 25 olhando para o centro. Treina o campo visual • 1 min"},
        {"R", "Ritmo (extra)", "Palavras passam no centro da tela. Bom para aquecer; não troca a leitura normal"}};
    private static final String DO_DIA = "LGCS";

    private String feitos() { return Treino.feitosHoje(m.prefs.getString("treino_feitos", ""), m.today()); }
    private void feito(String letra) {
        String f = feitos();
        if (!f.contains(letra)) m.prefs.edit().putString("treino_feitos", m.today() + "|" + f + letra).apply();
    }
    private String proximo() {
        for (char c : DO_DIA.toCharArray()) if (feitos().indexOf(c) < 0) return String.valueOf(c);
        return null;
    }
    private void abrir(String letra) {
        parar();
        if (letra.equals("L")) lerTexto(m.prefs.getInt("proximo_texto", 0) % TEXTOS.length);
        else if (letra.equals("G")) guia();
        else if (letra.equals("C")) completar();
        else if (letra.equals("S")) schulte();
        else ritmo();
    }

    void tela() {
        parar();
        LinearLayout c = m.content;
        c.addView(m.tv("Treino de leitura", 22, MainActivity.INK, true));
        c.addView(m.tv("Velocidade só vale se a compreensão acompanha.", 13, MainActivity.MUTED, false));
        m.addSpace(c, 8);
        int n = 0;
        for (char x : DO_DIA.toCharArray()) if (feitos().indexOf(x) >= 0) n++;
        LinearLayout dia = m.card();
        dia.addView(m.tv("Treino de hoje", 13, MainActivity.GOLD, true));
        dia.addView(m.tv(n == 4 ? "Completo 🎉" : n + " de 4 exercícios", 24, MainActivity.INK, true));
        dia.addView(m.barra(4, n));
        final String prox = proximo();
        if (prox != null) {
            m.addSpace(dia, 6);
            Button ir = m.btn(n == 0 ? "▶ Começar (uns 8 min)" : "▶ Continuar o treino", MainActivity.TEAL);
            ir.setOnClickListener(v -> abrir(prox));
            dia.addView(ir);
        }
        c.addView(dia);
        for (final String[] e : LISTA) {
            LinearLayout card = m.card();
            card.addView(m.tv((feitos().contains(e[0]) ? "✓ " : "") + e[1], 17, feitos().contains(e[0]) ? MainActivity.TEAL : MainActivity.INK, true));
            card.addView(m.tv(e[2], 13, MainActivity.MUTED, false));
            m.addSpace(card, 6);
            Button b = m.ghost("Abrir");
            b.setContentDescription("Abrir " + e[1]);
            b.setOnClickListener(v -> abrir(e[0]));
            card.addView(b);
            c.addView(card);
        }
        evolucao();
    }

    private void evolucao() {
        String hist = m.prefs.getString("exercicios", "");
        if (hist.isEmpty()) return;
        LinearLayout card = m.card();
        card.addView(m.tv("Sua evolução", 18, MainActivity.INK, true));
        card.addView(m.tv("A barra é a leitura útil: velocidade × acertos. Correr sem entender não aumenta a barra.", 13, MainActivity.MUTED, false));
        String[] l = hist.split("\n");
        for (int i = l.length - 1; i >= Math.max(0, l.length - 8); i--) {
            String[] p = l[i].split("\\|");
            if (p.length < 3) continue;
            m.addSpace(card, 6);
            card.addView(m.tv(p[0] + " — " + p[1] + " palavras/min • " + p[2] + " de 3", 14, MainActivity.INK, false));
            card.addView(m.barra(400, m.parseInt(p[1]) * m.parseInt(p[2]) / 3));
        }
        m.content.addView(card);
    }

    /* ---------- peças comuns ---------- */
    private LinearLayout abrirTela(String nome, String instrucao) {
        dentro = true;
        LinearLayout c = m.content;
        c.removeAllViews();
        Button voltar = m.ghost("‹ Treinos");
        voltar.setOnClickListener(v -> m.show("Treino"));
        c.addView(voltar, new LinearLayout.LayoutParams(-2, -2));
        m.addSpace(c, 8);
        c.addView(m.tv(nome, 20, MainActivity.INK, true));
        if (!instrucao.isEmpty()) c.addView(m.tv(instrucao, 14, MainActivity.MUTED, false));
        m.addSpace(c, 8);
        rolagem().scrollTo(0, 0);
        return c;
    }
    private ScrollView rolagem() { return (ScrollView) m.content.getParent(); }

    private TextView texto(String t) {
        TextView v = m.tv(t, Fontes.tamanho(m.prefs), MainActivity.INK, false);
        v.setTypeface(Fontes.letra(m, Fontes.escolhida(m.prefs)));
        v.setLineSpacing(0, 1.4f);
        return v;
    }

    /** Marca como feito e oferece o próximo do dia. */
    private void continuar(String letra, LinearLayout c) {
        feito(letra);
        final String prox = proximo();
        m.addSpace(c, 8);
        Button b = m.btn(prox == null ? "Treino de hoje completo 🎉" : "Próximo exercício ›", MainActivity.TEAL);
        b.setOnClickListener(v -> { if (prox == null) m.show("Treino"); else abrir(prox); });
        c.addView(b);
    }

    private interface Fim { void com(int acertos); }

    /** Perguntas de múltipla escolha {enunciado, certa, errada, errada}; ao conferir, mostra a resposta certa. */
    private void perguntas(String nome, String instrucao, final List<String[]> qs, final Fim fim) {
        LinearLayout c = abrirTela(nome, instrucao);
        final RadioGroup[] grupos = new RadioGroup[qs.size()];
        for (int q = 0; q < qs.size(); q++) {
            String[] p = qs.get(q);
            LinearLayout card = m.card();
            card.addView(m.tv(p[0], 16, MainActivity.INK, true));
            grupos[q] = new RadioGroup(m);
            List<String> op = new ArrayList<>(Arrays.asList(p[1], p[2], p[3]));
            Collections.shuffle(op);
            for (String o : op) {
                RadioButton r = new RadioButton(m);
                r.setText(o); r.setTextColor(MainActivity.INK); r.setTextSize(16);
                r.setMinHeight(m.dp(44));
                r.setId(View.generateViewId());
                grupos[q].addView(r, new RadioGroup.LayoutParams(-1, -2));
            }
            card.addView(grupos[q]);
            c.addView(card);
        }
        final Button conferir = m.btn("Conferir", MainActivity.TEAL);
        conferir.setOnClickListener(v -> {
            for (RadioGroup g : grupos) if (g.getCheckedRadioButtonId() == -1) {
                Toast.makeText(m, "Responda todas as perguntas", Toast.LENGTH_SHORT).show(); return;
            }
            int certas = 0;
            for (int q = 0; q < grupos.length; q++) for (int i = 0; i < grupos[q].getChildCount(); i++) {
                RadioButton r = (RadioButton) grupos[q].getChildAt(i);
                boolean certa = r.getText().toString().equals(qs.get(q)[1]);
                if (certa) { r.setText("✓ " + r.getText()); r.setTextColor(MainActivity.TEAL); r.setTypeface(android.graphics.Typeface.DEFAULT_BOLD); if (r.isChecked()) certas++; }
                else if (r.isChecked()) { r.setText("✗ " + r.getText()); r.setTextColor(MainActivity.ERRO); }
                r.setEnabled(false);
            }
            final int total = certas;
            conferir.setText("Ver resultado ›");
            conferir.setOnClickListener(x -> fim.com(total));
            rolagem().smoothScrollTo(0, 0);
        });
        c.addView(conferir);
    }

    /* ---------- 1. velocidade e compreensão ---------- */
    private void lerTexto(final int n) {
        final String[] t = TEXTOS[n];
        LinearLayout c = abrirTela("Velocidade e compreensão", "Leia no seu ritmo normal. O tempo começa ao abrir o texto; depois vêm 3 perguntas, sem voltar.");
        Button ok = m.btn("▶ Abrir o texto", MainActivity.TEAL);
        ok.setOnClickListener(v -> {
            LinearLayout d = abrirTela(t[0], "");
            LinearLayout card = m.card();
            card.addView(texto(t[1]));
            d.addView(card);
            final long inicio = android.os.SystemClock.elapsedRealtime();
            Button fim = m.btn("Terminei de ler", MainActivity.GOLD);
            fim.setOnClickListener(x -> {
                final int ppm = Logica.ppm(Logica.contarPalavras(t[1]), android.os.SystemClock.elapsedRealtime() - inicio);
                List<String[]> qs = new ArrayList<>();
                for (int q = 0; q < 3; q++) qs.add(Arrays.copyOfRange(t, 2 + q * 4, 6 + q * 4));
                perguntas("Sem olhar o texto", "", qs, acertos -> resultado(n, ppm, acertos));
            });
            d.addView(fim);
        });
        c.addView(ok);
    }

    private void resultado(int n, int ppm, int acertos) {
        android.content.SharedPreferences.Editor e = m.prefs.edit().putInt("proximo_texto", n + 1);
        LinearLayout c = abrirTela("Resultado", "");
        LinearLayout card = m.card();
        // tocar em "Terminei" sem ler não é medida
        if (ppm > 900) {
            e.apply();
            card.addView(m.tv("Rápido demais para medir", 22, MainActivity.INK, true));
            card.addView(m.tv("Este resultado não entrou na sua evolução. Tente de novo lendo o texto inteiro.", 14, MainActivity.MUTED, false));
            c.addView(card);
            Button outra = m.btn("Tentar com outro texto", MainActivity.TEAL);
            outra.setOnClickListener(v -> abrir("L"));
            c.addView(outra);
            return;
        }
        String linha = new SimpleDateFormat("dd/MM", Locale.US).format(new Date()) + "|" + ppm + "|" + acertos;
        String antes = m.prefs.getString("exercicios", "");
        int ritmo = m.prefs.getInt("ppm", 250);
        int novo = acertos == 3 ? Math.min(600, ritmo + 25) : acertos <= 1 ? Math.max(100, ritmo - 25) : ritmo;
        e.putString("exercicios", antes.isEmpty() ? linha : antes + "\n" + linha).putInt("ppm", novo);
        // medida só vale para estimar tempo de leitura quando houve compreensão
        if (acertos >= 2 && ppm >= 80 && ppm <= 800) e.putInt("ppm_medido", ppm);
        e.apply();
        card.addView(m.tv(ppm + " palavras/min", 30, MainActivity.INK, true));
        card.addView(m.tv(acertos + " de 3 respostas certas", 18, MainActivity.TEAL, true));
        card.addView(m.tv((acertos == 3 ? "Ótima compreensão." : acertos == 2 ? "Boa. Mantenha o ritmo até acertar as 3." : "Vá mais devagar: primeiro compreender, depois acelerar.")
            + (novo == ritmo ? "" : " O guia visual passou de " + ritmo + " para " + novo + " palavras/min."), 14, MainActivity.MUTED, false));
        c.addView(card);
        continuar("L", c);
    }

    /* ---------- texto do livro ---------- */
    /** {texto, origem}: a página atual do livro em texto; sem livro, um texto do app. */
    private String[] textoAtual() {
        for (String[] b : m.books())
            if (b[2].equals("Lendo") && b.length > 5 && !Leitor.ehPdf(b[5])) {
                try {
                    List<String> p = Logica.paginar(Leitor.ler(Leitor.arquivo(m, b[5])), Leitor.POR_PAGINA);
                    int i = Math.max(0, Math.min(p.size() - 1, m.parseInt(b[3]) - 1));
                    if (Logica.contarPalavras(p.get(i)) >= 60) return new String[]{p.get(i), "Página " + (i + 1) + " de " + b[0] + ". O marcador do livro não muda."};
                } catch (Exception ignored) {}
            }
        String[] t = TEXTOS[new Random().nextInt(TEXTOS.length)];
        return new String[]{t[1], "Texto do app. Com um livro do Gutenberg em “Lendo agora”, o treino usa a página dele."};
    }

    /** Botões de velocidade e tamanho do grupo; o rótulo fica entre eles. */
    private void ajustes(LinearLayout card, final String chaveGrupo, final int padrao) {
        final TextView vel = m.tv("", 15, MainActivity.TEAL, true);
        vel.setGravity(Gravity.CENTER);
        final Runnable rotulo = () -> { int g = m.prefs.getInt(chaveGrupo, padrao);
            vel.setText(m.prefs.getInt("ppm", 250) + " palavras/min • " + (g == 1 ? "1 palavra" : g + " palavras") + " por vez"); };
        rotulo.run();
        card.addView(vel);
        Button menos = m.ghost("Mais lento"), mais = m.ghost("Mais rápido"), grupo = m.ghost("Grupo");
        menos.setOnClickListener(v -> { m.prefs.edit().putInt("ppm", Math.max(100, m.prefs.getInt("ppm", 250) - 25)).apply(); rotulo.run(); });
        mais.setOnClickListener(v -> { m.prefs.edit().putInt("ppm", Math.min(600, m.prefs.getInt("ppm", 250) + 25)).apply(); rotulo.run(); });
        grupo.setOnClickListener(v -> { m.prefs.edit().putInt(chaveGrupo, m.prefs.getInt(chaveGrupo, padrao) % 4 + 1).apply(); rotulo.run(); });
        LinearLayout l = new LinearLayout(m);
        l.setPadding(0, m.dp(6), 0, m.dp(6));
        for (Button b : new Button[]{menos, grupo, mais}) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            p.setMargins(m.dp(2), 0, m.dp(2), 0);
            l.addView(b, p);
        }
        card.addView(l);
    }

    /* ---------- 2. guia visual ---------- */
    private void guia() {
        final String[] t = textoAtual();
        LinearLayout c = abrirTela("Guia visual", "Acompanhe o destaque com os olhos e não volte. Se perder o sentido, diminua a velocidade. Toque no texto para pausar. " + t[1]);
        LinearLayout controle = m.card();
        ajustes(controle, "grupo_guia", 3);
        final Button iniciar = m.btn("▶ Começar", MainActivity.TEAL);
        controle.addView(iniciar);
        c.addView(controle);
        LinearLayout card = m.card();
        final TextView corpo = texto("");
        final SpannableString s = new SpannableString(t[0]);
        corpo.setText(s, TextView.BufferType.SPANNABLE);
        card.addView(corpo);
        c.addView(card);
        corpo.setOnClickListener(v -> iniciar.performClick());
        final LinearLayout depois = new LinearLayout(m);
        depois.setOrientation(LinearLayout.VERTICAL);
        c.addView(depois);
        final int[] pos = {0};
        final BackgroundColorSpan marca = new BackgroundColorSpan(0xFFF3CF8E);
        iniciar.setOnClickListener(v -> {
            if (rodando) { parar(); iniciar.setText("▶ Continuar"); return; }
            rodando = true; iniciar.setText("⏸ Pausar");
            m.telaAcesa(true);
            tique = new Runnable() { public void run() {
                if (!rodando) return;
                Spannable x = (Spannable) corpo.getText();
                // procura a partir da posição: o tamanho do grupo pode mudar no meio
                List<int[]> g = Treino.grupos(t[0].substring(pos[0]), m.prefs.getInt("grupo_guia", 3));
                if (g.isEmpty()) {
                    parar(); x.removeSpan(marca); pos[0] = 0; iniciar.setText("▶ Fazer de novo");
                    if (depois.getChildCount() == 0) continuar("G", depois);
                    rolagem().post(() -> rolagem().fullScroll(View.FOCUS_DOWN));
                    return;
                }
                int a = pos[0] + g.get(0)[0], b = pos[0] + g.get(0)[1];
                x.setSpan(marca, a, b, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                acompanhar(corpo, a);
                pos[0] = b;
                m.ui.postDelayed(this, Treino.duracao(g.get(0)[2], t[0].substring(a, b), m.prefs.getInt("ppm", 250)));
            }};
            m.ui.post(tique);
        });
    }
    /** Mantém a linha destacada no terço de cima da tela. */
    private void acompanhar(TextView v, int posicao) {
        if (v.getLayout() == null) return;
        int y = v.getLayout().getLineTop(v.getLayout().getLineForOffset(posicao));
        int[] a = new int[2], b = new int[2];
        v.getLocationInWindow(a); rolagem().getLocationInWindow(b);
        int naTela = a[1] + y - b[1], alto = rolagem().getHeight();
        if (naTela > alto * 2 / 3 || naTela < 0) rolagem().smoothScrollBy(0, naTela - alto / 4);
    }

    /* ---------- 3. complete o trecho ---------- */
    private void completar() {
        String[] t = textoAtual();
        List<String[]> qs = Treino.lacunas(t[0], 4, new Random());
        if (qs.size() < 3) { // página com pouco texto corrido: usa um texto do app
            t = new String[]{TEXTOS[new Random().nextInt(TEXTOS.length)][1], "Texto do app."};
            qs = Treino.lacunas(t[0], 4, new Random());
        }
        final List<String[]> perguntas = qs;
        LinearLayout c = abrirTela("Complete o trecho", "Leia com atenção: depois o texto some e você escolhe as palavras que o autor usou. " + t[1]);
        LinearLayout card = m.card();
        card.addView(texto(t[0]));
        c.addView(card);
        Button ok = m.btn("Já li, esconder o texto", MainActivity.GOLD);
        ok.setOnClickListener(v -> perguntas("Qual palavra o autor usou?", "", perguntas, acertos -> {
            LinearLayout r = abrirTela("Resultado", "");
            LinearLayout k = m.card();
            k.addView(m.tv(acertos + " de " + perguntas.size(), 30, MainActivity.INK, true));
            k.addView(m.tv(acertos == perguntas.size() ? "Leitura atenta: você guardou até as palavras." : acertos * 2 >= perguntas.size() ? "Bom. Na próxima, faça uma pausa curta no fim de cada parágrafo."
                : "Leia mais devagar e tente resumir cada parágrafo em uma frase, de cabeça.", 14, MainActivity.MUTED, false));
            r.addView(k);
            continuar("C", r);
        }));
        c.addView(ok);
    }

    /* ---------- extra: ritmo ---------- */
    private void ritmo() {
        final String[] t = textoAtual();
        LinearLayout c = abrirTela("Ritmo", "Mantenha os olhos no centro. " + t[1]);
        LinearLayout card = m.card();
        final TextView visor = m.tv("Pronto?", 28, MainActivity.INK, true);
        visor.setGravity(Gravity.CENTER); visor.setMinLines(3); visor.setPadding(0, m.dp(20), 0, m.dp(20));
        card.addView(visor);
        ajustes(card, "grupo_ritmo", 1);
        final Button iniciar = m.btn("▶ Começar", MainActivity.TEAL);
        card.addView(iniciar);
        c.addView(card);
        final int[] pos = {0};
        iniciar.setOnClickListener(v -> {
            if (rodando) { parar(); iniciar.setText("▶ Continuar"); return; }
            rodando = true; iniciar.setText("⏸ Pausar");
            m.telaAcesa(true);
            tique = new Runnable() { public void run() {
                if (!rodando) return;
                List<int[]> g = Treino.grupos(t[0].substring(pos[0]), m.prefs.getInt("grupo_ritmo", 1));
                if (g.isEmpty()) { parar(); pos[0] = 0; visor.setText("Fim ✓"); iniciar.setText("▶ Fazer de novo"); feito("R"); return; }
                String x = t[0].substring(pos[0] + g.get(0)[0], pos[0] + g.get(0)[1]);
                pos[0] += g.get(0)[1];
                visor.setText(x.replaceAll("\\s+", " "));
                m.ui.postDelayed(this, Treino.duracao(g.get(0)[2], x, m.prefs.getInt("ppm", 250)));
            }};
            m.ui.post(tique);
        });
    }

    void parar() {
        rodando = false; dentro = false;
        if (tique != null) m.ui.removeCallbacks(tique);
        tique = null;
        m.telaAcesa(false);
    }

    /* ---------- 4. Schulte ---------- */
    private void schulte() {
        LinearLayout c = abrirTela("Tabela de Schulte", "Olhe para o centro e toque de 1 a 25 em ordem. O tempo começa no 1.");
        LinearLayout card = m.card();
        final int recorde = m.prefs.getInt("schulte_recorde", 0);
        final TextView status = m.tv("Próximo: 1" + (recorde > 0 ? " • recorde " + recorde + " s" : ""), 18, MainActivity.TEAL, true);
        status.setGravity(Gravity.CENTER);
        card.addView(status);
        m.addSpace(card, 8);
        GridLayout grade = new GridLayout(m);
        grade.setColumnCount(5);
        List<Integer> nums = new ArrayList<>();
        for (int i = 1; i <= 25; i++) nums.add(i);
        Collections.shuffle(nums);
        final int[] prox = {1};
        final long[] t0 = {0};
        final LinearLayout depois = new LinearLayout(m);
        depois.setOrientation(LinearLayout.VERTICAL);
        for (final int n : nums) {
            final Button b = m.ghost(String.valueOf(n));
            b.setTextSize(18); b.setMinWidth(0); b.setMinimumWidth(0); b.setPadding(0, 0, 0, 0);
            b.setOnClickListener(v -> {
                if (n < prox[0]) return;
                if (n != prox[0]) { // erro: pisca, sem interromper
                    b.setBackground(m.bg(0xFFE9B9A8, 14));
                    m.ui.postDelayed(() -> b.setBackground(m.bg(MainActivity.CREME, 14)), 200);
                    return;
                }
                if (n == 1) t0[0] = android.os.SystemClock.elapsedRealtime();
                if (++prox[0] > 25) {
                    int s = (int) Math.max(1, Math.round((android.os.SystemClock.elapsedRealtime() - t0[0]) / 1000.0));
                    boolean novo = recorde == 0 || s < recorde;
                    if (novo) m.prefs.edit().putInt("schulte_recorde", s).apply();
                    status.setText("Completo em " + s + " s" + (novo ? " • novo recorde!" : " • recorde " + recorde + " s"));
                    continuar("S", depois);
                    rolagem().post(() -> rolagem().fullScroll(View.FOCUS_DOWN));
                } else status.setText("Próximo: " + prox[0]);
            });
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = 0; p.height = m.dp(56); p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            p.setMargins(m.dp(3), m.dp(3), m.dp(3), m.dp(3));
            b.setLayoutParams(p);
            grade.addView(b);
        }
        card.addView(grade);
        c.addView(card);
        Button outra = m.ghost("↻ Nova tabela");
        outra.setOnClickListener(v -> schulte());
        c.addView(outra);
        c.addView(depois);
    }
}
