import br.com.salomao.dashboardleitura.*;
import java.util.*;

public class TreinoTest {
    static int falhas = 0;
    static void ok(boolean c, String nome) { if (!c) { falhas++; System.out.println("FALHOU: " + nome); } }
    public static void main(String[] a) throws Exception {
        List<String> pg = Arrays.asList("CAPÍTULO I\n\nEra uma vez uma casa azul. " , "Texto corrido.\n\nII\n\nDo livro\n\nAgora que expliquei o título, passo a escrever.", "Diálogo.\n\nIV. A noite\n\nVI de longe o barco.");
        List<Treino.Marco> c = Treino.capitulos(pg);
        ok(c.size() == 3 && c.get(1).texto.equals("II — Do livro") && c.get(1).pagina == 1 && c.get(2).texto.equals("IV. A noite"), "capítulos");
        List<Treino.Marco> b = Treino.buscar(pg, "TITULO", 10);
        ok(b.size() == 1 && b.get(0).pagina == 1 && b.get(0).texto.contains("título"), "busca sem acento: " + b.size());
        ok(Treino.buscar(pg, "  ", 10).isEmpty(), "busca vazia");
        ok(Treino.simples("Ação É").equals("acao e"), "simples");

        String t = "Um dois três. Quatro cinco\nseis sete";
        List<int[]> g = Treino.grupos(t, 2);
        StringBuilder s = new StringBuilder(); int n = 0;
        for (int[] x : g) { s.append(t, x[0], x[1]).append('/'); n += x[2]; }
        ok(s.toString().equals("Um dois/três./Quatro cinco/seis sete/") && n == 7, "grupos " + s);
        ok(Treino.grupos(" ", 2).isEmpty(), "grupos vazio");
        ok(Treino.duracao(2, "casa", 240) == 500 && Treino.duracao(2, "casa.", 240) == 800, "pausa");

        String x = "O relojoeiro caminhou devagar pela praça antiga da cidade. Depois encontrou uma janela aberta sobre o jardim. "
            + "As crianças corriam alegres atrás do cachorro pequeno. Ninguém percebeu quando a chuva começou naquela tarde.";
        List<String[]> l = Treino.lacunas(x, 4, new Random(3));
        ok(l.size() == 4, "quatro lacunas: " + l.size());
        Set<String> certas = new HashSet<>();
        for (String[] q : l) {
            ok(q.length == 4 && q[0].contains("______") && x.contains(q[0].replace("______", q[1])), "frase original: " + q[0]);
            ok(!q[1].equals(q[2]) && !q[1].equals(q[3]) && !q[2].equals(q[3]) && !q[0].contains(q[2]), "alternativas");
            certas.add(q[1]);
        }
        ok(certas.size() == 4, "sem repetir");
        ok(Treino.lacunas("Curto.", 4, new Random(1)).isEmpty(), "texto curto");
        ok(Treino.feitosHoje("2026-12-24|LS", "2026-12-24").equals("LS") && Treino.feitosHoje("2026-12-23|LS", "2026-12-24").isEmpty(), "feitos hoje");
        if (a.length > 0) { // confere o índice num livro real
            List<String> p = Logica.paginar(Logica.limpar(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(a[0])), "UTF-8")), 1200);
            List<Treino.Marco> m = Treino.capitulos(p);
            System.out.println(p.size() + " páginas, " + m.size() + " capítulos");
            for (int i = 0; i < m.size(); i += Math.max(1, m.size() / 14)) System.out.println("  " + (m.get(i).pagina + 1) + " " + m.get(i).texto);
            for (String[] q : Treino.lacunas(p.get(50), 4, new Random(1))) System.out.println(Arrays.toString(q));
        }
        System.out.println(falhas == 0 ? "TreinoTest: PASS" : falhas + " falha(s)");
        if (falhas > 0) System.exit(1);
    }
}
