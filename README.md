# Dashboard de Leitura 1.6 (Android)

30 minutos de leitura por dia, em 3 sessões de 10. Java puro, sem dependências. Android 7.0+.

## Novidades da 1.6
- Seis tipos de letra nos livros em texto (Literata, Lora, Atkinson Hyperlegible, OpenDyslexic e as duas do celular)
  e tamanho de 12 a 40, com amostra ao vivo. Fontes sob licença SIL OFL, em `app/src/main/assets/fontes`.

## Novidades da 1.5
- Buscas e dicionário tentam de novo sozinhos em falhas passageiras e dizem o motivo certo do erro.
- Botão "Tentar de novo"; a lupa do teclado também busca; busca antiga não aparece por cima da nova.
- Palavra já consultada aparece na hora.
- Aba Online mais simples: um botão principal e, sem resultado em texto, atalho para procurar em PDF.

## Novidades da 1.4
- Leitor em tela cheia: deslizar vira a página; fundo creme, branco ou noite; letra e espaço ajustáveis.
- Índice de capítulos, busca no livro, páginas marcadas, barra para saltar e "voltar para a página".
- Ao completar 10 minutos, dá para registrar e seguir lendo.
- Treino do dia com 4 exercícios: velocidade, guia visual no livro, complete o trecho e Schulte. Ritmo é extra.
- Livros e Hoje mais enxutos: a ação principal em destaque, o resto em menus.

## Novidades da 1.3
- Lembrete diário no horário escolhido, só se a meta do dia não foi cumprida.
- Anotações por livro, com a página, direto do leitor.
- Toque numa palavra do texto para ver o significado (Wikcionário). Em PDF não funciona: a página é imagem.
- Backup em arquivo (aba Notas).

## Novidades da 1.2
- PDFs em domínio público do Internet Archive: busca, download com aviso de tamanho e leitura no app.
  Só aparecem obras publicadas até 1930 ou marcadas como domínio público por quem enviou.
- "PDF do celular": abre um PDF que já está no aparelho.
- PDF com zoom, marcador de página e sessão cronometrada, como nos outros livros.
- Busca do Gutenberg pelo catálogo oficial do site (o serviço usado antes ficava fora do ar).
- Remover livro da fila, apagando o arquivo salvo.

## Novidades da 1.1
- Paleta creme (café, terracota, verde-oliva) e ícone novo.
- Livros de domínio público (Gutenberg) baixados e lidos no app: páginas, marcador, tamanho da letra,
  tempo restante estimado e leitura sem internet depois de baixado.
- Sessão cronometrada no próprio leitor; o cronômetro é salvo e não se perde se o app fechar.
- Menos de 1 minuto cronometrado não registra nada.
- Gráfico dos últimos 7 dias.
- Treino: teste de velocidade com 3 perguntas, ritmo no texto do livro atual, Schulte com recorde.
- Correção: a tela Hoje usava `String.repeat`, que não existe em Android antigo.

## Compilar
`./build-local.sh` (ver variáveis no início do arquivo). Testes: `test/run.sh`.

O APK é assinado com `chave.keystore`, que fica fora do repositório. Guarde a cópia do arquivo zip para que as próximas versões instalem por cima.
