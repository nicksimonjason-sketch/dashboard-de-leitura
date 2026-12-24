import br.com.salomao.dashboardleitura.*;
import java.util.*;

public class NovidadesTest {
    static int falhas = 0;
    static void ok(boolean c, String nome) { if (!c) { falhas++; System.out.println("FALHOU: " + nome); } }
    public static void main(String[] a) throws Exception {
        String t = "O guarda-chuva, disse; d'água!";
        ok("guarda-chuva".equals(Logica.palavraEm(t, 6)), "hífen");
        ok("disse".equals(Logica.palavraEm(t, 21)), "fim da palavra");
        ok(Logica.palavraEm("a — b", 2) == null, "pontuação");
        ok(Logica.palavraEm("", 0) == null && "fim".equals(Logica.palavraEm("fim", 3)), "bordas");

        Calendar c = new GregorianCalendar(2026, Calendar.DECEMBER, 31, 20, 0, 0);
        Calendar r = Calendar.getInstance();
        r.setTimeInMillis(Logica.proximoLembrete(20 * 60 + 30, c));
        ok(r.get(Calendar.DAY_OF_MONTH) == 31 && r.get(Calendar.MINUTE) == 30, "ainda hoje");
        r.setTimeInMillis(Logica.proximoLembrete(20 * 60, c));
        ok(r.get(Calendar.YEAR) == 2027 && r.get(Calendar.DAY_OF_YEAR) == 1 && r.get(Calendar.HOUR_OF_DAY) == 20, "amanhã");
        ok(Logica.minutosNoDia("2026-12-24|10|1|A|08:00\n2026-12-23|9|1|A\n2026-12-24|20|0|B|09:00", "2026-12-24") == 30, "minutos do dia");
        ok(Logica.minutosNoDia("", "2026-12-24") == 0, "sem sessões");

        List<Anotacao> l = Arrays.asList(new Anotacao("Iracema", 3, "linha 1\nlinha | 2", 5L), new Anotacao("", 0, "solta", 4L), new Anotacao("Iracema", 1, "x", 3L));
        List<Anotacao> v = Anotacao.ler(Anotacao.escrever(l));
        ok(v.size() == 3 && v.get(0).texto.equals("linha 1\nlinha | 2") && v.get(0).pagina == 3 && v.get(0).quando == 5L, "anotação ida e volta");
        ok(Anotacao.porLivro(v).get("Iracema").size() == 2, "por livro");

        Map<String, Object> m = new HashMap<>();
        m.put("books", "A|B|Lendo|1|2|x.pdf"); m.put("ppm", 250); m.put("t", 5000000000L); m.put("ok", true);
        ok(m.equals(Backup.ler("leitura", Backup.escrever("leitura", m))), "backup ida e volta");
        for (String s : new String[]{Backup.escrever("teoria", m), "x", "{}"})
            try { Backup.ler("leitura", s); ok(false, "devia recusar"); } catch (IllegalArgumentException certo) { }

        String e = "= Português =\n\n\n== Substantivo ==\nca.sa, feminino\n\nedifício para habitação\nlar\n\n\n=== Expressões ===\ncasa cheia\n\n\n== Verbo ==\ncasar\nEla casa hoje.\n\n\n== Forma(s) alternativa(s) ==\nkasa\n\n\n= Espanhol =\n\n\n== Substantivo ==\ncasa espanhola\n";
        org.json.JSONObject p = new org.json.JSONObject().put("query", new org.json.JSONObject().put("pages",
            new org.json.JSONObject().put("1", new org.json.JSONObject().put("title", "casa").put("extract", e))));
        String d = Dicionario.ler(p.toString());
        ok(d.contains("• lar") && !d.contains("espanhola") && !d.contains("cheia") && !d.contains("feminino") && !d.contains("hoje") && !d.contains("kasa"), "dicionário: " + d);
        ok(Dicionario.ler("{\"query\":{\"pages\":{\"-1\":{\"title\":\"zzz\",\"missing\":\"\"}}}}").isEmpty(), "palavra ausente");
        ok(Dicionario.tentativas("Capitu").equals(Arrays.asList("capitu", "Capitu")) && Dicionario.tentativas("oblíquas").equals(Arrays.asList("oblíquas", "oblíqua", "oblíquo")), "tentativas");
        System.out.println(falhas == 0 ? "NovidadesTest: PASS" : falhas + " falha(s)");
        if (falhas > 0) System.exit(1);
    }
}
