PROJETO INTEGRADOR III-A - CONSULTA DE CONTATOS (CLIENTE-SERVIDOR COM TLS)
PUC Goias - Analise e Desenvolvimento de Sistemas

DESCRICAO
Aplicacao de linha de comando para consultar contatos (nome, setor, ramal e
e-mail) de uma instituicao. O servidor guarda os contatos em um arquivo CSV e
responde as consultas dos clientes pela rede. A comunicacao e protegida com
TLS (biblioteca JSSE, que ja vem no Java).

REQUISITOS
- JDK 17 ou superior (testado com JDK 21). Conferir com: java -version e javac -version
- Nenhuma biblioteca externa e nenhum banco de dados.

ESTRUTURA
  src/                 codigo-fonte
    Config.java          portas, tempos e localizacao dos arquivos
    Contato.java         dados de um contato
    Seguranca.java       configuracao do TLS (certificados)
    Servidor.java        servidor
    Cliente.java         cliente (menu no terminal)
  certs/               certificados (servidor.p12 e truststore.p12)
  contatos.csv         dados exibidos pela aplicacao
  docs/                diagrama da arquitetura
  *.bat / *.sh         scripts para compilar e executar

COMO EXECUTAR NO WINDOWS (mais simples)
1. De dois cliques em compilar.bat (so na primeira vez).
2. De dois cliques em servidor.bat e deixe a janela aberta.
3. De dois cliques em cliente.bat para abrir a consulta.
   Pode abrir varios clientes ao mesmo tempo.

COMO EXECUTAR PELO TERMINAL (Windows, Linux ou Mac)
Dentro da pasta do projeto:
  javac -encoding UTF-8 -d out src/*.java      (Windows: src\*.java)
  java -cp out Servidor                        (um terminal)
  java -cp out Cliente                         (outro terminal)

COMO EXECUTAR PELA IDE (IntelliJ, Eclipse, VS Code)
Abra a PASTA do projeto e marque "src" como pasta de codigo-fonte. Rode a
classe Servidor e depois a classe Cliente. Nao e preciso configurar VM options.
Se a IDE perguntar, a pasta de trabalho (working directory) e a raiz do projeto.

COMO USAR
  1 - Listar setores
  2 - Buscar por setor (ex.: Vendas)
  3 - Buscar por nome ou parte do nome (ex.: joao encontra Joao Lima)
  0 - Sair
A busca ignora maiusculas, minusculas e acentos.

PROTOCOLO (texto, uma mensagem por linha)
  Cliente envia:  SETORES | SETOR;nome | NOME;texto | SAIR
  Servidor envia: SETOR;x ou CONTATO;nome;setor;ramal;email (ou ERRO;mensagem)
                  e sempre termina a resposta com a linha FIM.

SEGURANCA
- Toda a comunicacao usa TLS 1.3 (ou 1.2). Versoes antigas ficam desligadas.
- O servidor usa certs/servidor.p12 (chave privada e certificado).
- O cliente usa certs/truststore.p12, que guarda so o certificado do servidor.
  Se outro servidor aparecer, o cliente recusa a conexao.
- O cliente confere se o certificado vale para o endereco acessado.
- O servidor devolve apenas nome, setor, ramal e e-mail institucional; o CSV
  nao e enviado inteiro. Os dados de exemplo sao ficticios.
- A senha dos certificados esta no codigo (Config.java) por ser um prototipo
  de estudo. Em producao ela ficaria fora do codigo.

USAR EM DOIS COMPUTADORES
1. No computador do servidor, descubra o IP (ipconfig no Windows).
2. Gere novos certificados com esse IP:  gerar-certificados.bat 192.168.0.10
3. Copie a pasta certs inteira para o computador do cliente (substituindo a de la).
4. Libere a porta 5000 no firewall do servidor.
5. No cliente:  java -cp out Cliente 192.168.0.10

PROBLEMAS COMUNS
- "Servidor indisponivel": o servidor nao esta rodando. Abra servidor.bat primeiro.
- "A porta 5000 ja esta em uso": ja existe um servidor aberto. Feche-o.
- "Falha na conexao segura": certificado do cliente diferente do servidor, ou
  endereco diferente do certificado. Rode gerar-certificados de novo e use a
  mesma pasta certs nos dois lados.
- "Arquivo de certificado nao encontrado": a pasta certs nao esta junto do
  projeto. Rode gerar-certificados.
- Acentos estranhos no terminal: use o terminal do Windows (CMD ou PowerShell)
  ou a IDE. Isso afeta so a exibicao, nao os dados.
- Para trocar os contatos, edite contatos.csv (formato Nome;Setor;Ramal;Email,
  uma linha por contato, salvo em UTF-8) e reinicie o servidor.
