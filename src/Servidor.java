import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.BindException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.text.Normalizer;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Servidor de consulta de contatos.
 *
 * Protocolo (texto, uma mensagem por linha):
 *   Cliente envia:  SETORES | SETOR;nome | NOME;texto | SAIR
 *   Servidor envia: linhas de dados (SETOR;x ou CONTATO;nome;setor;ramal;email)
 *                   ou ERRO;mensagem, sempre terminando com a linha FIM.
 */
public class Servidor {

    private static final int MAX_CLIENTES_SIMULTANEOS = 20;
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final List<Contato> contatos;

    public Servidor(List<Contato> contatos) {
        this.contatos = contatos;
    }

    public static void main(String[] args) {
        Config.configurarConsole();
        try {
            List<Contato> contatos = carregarContatos();
            log(contatos.size() + " contatos carregados.");
            new Servidor(contatos).iniciar();
        } catch (BindException e) {
            System.out.println("A porta " + Config.PORTA + " já está em uso. "
                    + "Feche o outro servidor e tente de novo.");
        } catch (IOException | GeneralSecurityException e) {
            System.out.println("Não foi possível iniciar o servidor: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Inicialização
    // ------------------------------------------------------------------

    private void iniciar() throws IOException, GeneralSecurityException {
        SSLContext contexto = Seguranca.contextoServidor();
        ExecutorService atendentes = Executors.newFixedThreadPool(MAX_CLIENTES_SIMULTANEOS);

        try (SSLServerSocket servidor =
                     (SSLServerSocket) contexto.getServerSocketFactory().createServerSocket(Config.PORTA)) {
            servidor.setEnabledProtocols(Seguranca.PROTOCOLOS);
            log("Servidor seguro (TLS) aguardando na porta " + Config.PORTA + "...");

            while (true) {
                try {
                    SSLSocket cliente = (SSLSocket) servidor.accept();
                    atendentes.execute(() -> atender(cliente));
                } catch (IOException e) {
                    log("Falha ao aceitar conexão: " + e.getMessage());
                }
            }
        }
    }

    /** Lê o arquivo contatos.csv (formato: Nome;Setor;Ramal;Email). */
    private static List<Contato> carregarContatos() throws IOException {
        Path arquivo = Config.arquivo("contatos.csv");
        if (!Files.exists(arquivo)) {
            throw new IOException("Arquivo não encontrado: " + arquivo);
        }

        List<Contato> lista = new ArrayList<>();
        List<String> linhas = Files.readAllLines(arquivo, StandardCharsets.UTF_8);

        for (int i = 0; i < linhas.size(); i++) {
            String linha = linhas.get(i).replace("﻿", "").trim();
            if (linha.isEmpty() || (i == 0 && linha.toLowerCase().startsWith("nome;"))) {
                continue; // linha vazia ou cabeçalho
            }
            String[] c = linha.split(";");
            if (c.length < 4) {
                log("Linha " + (i + 1) + " do CSV ignorada (esperado: Nome;Setor;Ramal;Email).");
                continue;
            }
            lista.add(new Contato(c[0].trim(), c[1].trim(), c[2].trim(), c[3].trim()));
        }
        return lista;
    }

    // ------------------------------------------------------------------
    // Atendimento de um cliente (executa em uma thread própria)
    // ------------------------------------------------------------------

    private void atender(SSLSocket socket) {
        String origem = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();

        try (socket;
             BufferedReader entrada = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter saida = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

            socket.setSoTimeout(Config.TIMEOUT_INATIVIDADE_MS);
            socket.startHandshake();
            log("Cliente conectado: " + origem + " [" + socket.getSession().getProtocol() + "]");

            String linha;
            while ((linha = entrada.readLine()) != null) {
                String[] partes = linha.split(";", 2);
                String comando = partes[0].trim().toUpperCase();
                String valor = partes.length > 1 ? partes[1].trim() : "";

                if (comando.equals("SAIR")) {
                    break;
                }
                log(origem + " pediu: " + comando + (valor.isEmpty() ? "" : " \"" + valor + "\""));
                processar(comando, valor, saida);
                saida.println("FIM");
            }
            log("Cliente desconectado: " + origem);

        } catch (SocketTimeoutException e) {
            log("Cliente " + origem + " encerrado por inatividade.");
        } catch (SSLException e) {
            log("Conexão recusada de " + origem + " (falha de segurança: " + e.getMessage() + ")");
        } catch (IOException e) {
            log("Erro na conexão com " + origem + ": " + e.getMessage());
        }
    }

    private void processar(String comando, String valor, PrintWriter saida) {
        switch (comando) {
            case "SETORES" -> responderSetores(saida);
            case "SETOR", "NOME" -> {
                if (valor.isEmpty()) {
                    saida.println("ERRO;Informe o texto da busca.");
                } else if (valor.length() > Config.TAMANHO_MAX_BUSCA) {
                    saida.println("ERRO;Texto de busca muito longo.");
                } else if (comando.equals("SETOR")) {
                    responderPorSetor(valor, saida);
                } else {
                    responderPorNome(valor, saida);
                }
            }
            default -> saida.println("ERRO;Comando inválido.");
        }
    }

    // ------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------

    private void responderSetores(PrintWriter saida) {
        List<String> enviados = new ArrayList<>();
        for (Contato c : contatos) {
            if (!enviados.contains(c.setor())) {
                enviados.add(c.setor());
                saida.println("SETOR;" + c.setor());
            }
        }
    }

    private void responderPorSetor(String setor, PrintWriter saida) {
        String procurado = normalizar(setor);
        for (Contato c : contatos) {
            if (normalizar(c.setor()).equals(procurado)) {
                saida.println(c.paraProtocolo());
            }
        }
    }

    private void responderPorNome(String nome, PrintWriter saida) {
        String procurado = normalizar(nome);
        for (Contato c : contatos) {
            if (normalizar(c.nome()).contains(procurado)) {
                saida.println(c.paraProtocolo());
            }
        }
    }

    /** Ignora maiúsculas/minúsculas e acentos: "joao" encontra "João". */
    private static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .trim();
    }

    private static void log(String mensagem) {
        System.out.println("[" + LocalTime.now().format(HORA) + "] " + mensagem);
    }
}
