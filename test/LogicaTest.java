import br.com.salomao.dashboardleitura.Logica;
import java.util.List;

public class LogicaTest {
    static int falhas = 0;
    static void ok(boolean c, String nome) { if (!c) { falhas++; System.out.println("FALHOU: " + nome); } }
    public static void main(String[] a) {
        String bruto = "cabecalho\n*** START OF THE PROJECT GUTENBERG EBOOK X ***\r\nUma linha\r\ncontinua aqui.\r\n\r\nOutro paragrafo.\r\n*** END OF THE PROJECT GUTENBERG EBOOK X ***\nlicenca";
        ok(Logica.limpar(bruto).equals("Uma linha continua aqui.\n\nOutro paragrafo."), "limpar");

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 500; i++) sb.append("palavra").append(i).append(i % 40 == 39 ? "\n\n" : " ");
        String texto = sb.toString().trim();
        List<String> p = Logica.paginar(texto, 600);
        ok(p.size() > 3, "varias paginas");
        for (String s : p) ok(s.length() <= 600 && !s.isEmpty(), "tamanho da pagina");
        ok(String.join(" ", p).replaceAll("\\s+", " ").equals(texto.replaceAll("\\s+", " ")), "nenhuma palavra perdida");
        ok(Logica.paginar("", 600).size() == 1, "texto vazio tem uma pagina");

        ok(Logica.contarPalavras("  um dois\n\ntres ") == 3, "contar");
        ok(Logica.ppm(200, 60000) == 200, "ppm 1 min");
        ok(Logica.ppm(100, 30000) == 200, "ppm 30 s");
        ok(Logica.ppm(100, 0) == 0, "ppm sem tempo");

        ok(Logica.minutos(0) == 0, "sem leitura nao conta");
        ok(Logica.minutos(59999) == 0, "menos de um minuto nao conta");
        ok(Logica.minutos(60000) == 1, "um minuto");
        ok(Logica.minutos(600400) == 10, "dez minutos");

        System.out.println(falhas == 0 ? "TODOS OS TESTES PASSARAM" : falhas + " falha(s)");
        System.exit(falhas == 0 ? 0 : 1);
    }
}
