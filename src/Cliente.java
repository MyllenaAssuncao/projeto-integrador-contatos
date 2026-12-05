import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Cliente de linha de comando para consultar contatos no servidor.
 * Uso: java Cliente [endereço] [porta]   (padrão: localhost 5000)
 */
public class Cliente {

    private static final int TEMPO_RESPOSTA_MS = 10_000;

    public static void main(String[] args) {
        Config.configurarConsole();
        String host = args.length > 0 ? args[0] : Config.HOST_PADRAO;
        int porta = Config.PORTA;
        if (args.length > 1) {
            try {
                porta = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.out.println("Porta inválida: " + args[1]);
                return;
            }
        }

        Scanner teclado = new Scanner(System.in);

        try (SSLSocket socket = conectar(host, porta);
             BufferedReader entrada = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter saida = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

            System.out.println("Conectado com segurança a " + host + ":" + porta
                    + " (" + socket.getSession().getProtocol() + ")");

            int opcao;
            do {
                mostrarMenu();
                opcao = lerOpcao(teclado);
                System.out.println();

                switch (opcao) {
                    case 1 -> mostrarSetores(consultar("SETORES", entrada, saida));
                    case 2 -> {
                        System.out.print("Digite o setor (veja a opção 1): ");
                        mostrarContatos(consultar("SETOR;" + lerLinha(teclado), entrada, saida));
                    }
                    case 3 -> {
                        System.out.print("Digite o nome ou parte dele: ");
                        mostrarContatos(consultar("NOME;" + lerLinha(teclado), entrada, saida));
                    }
                    case 0 -> {
                        saida.println("SAIR");
                        System.out.println("Até logo!");
                    }
                    default -> System.out.println("Opção inválida.");
                }
            } while (opcao != 0);

        } catch (SSLHandshakeException e) {
            System.out.println("Falha na conexão segura: o certificado do servidor não é confiável "
                    + "ou não corresponde ao endereço \"" + host + "\".");
        } catch (ConnectException e) {
            System.out.println("Servidor indisponível em " + host + ":" + porta
                    + ". Verifique se ele está rodando.");
        } catch (UnknownHostException e) {
            System.out.println("Endereço não encontrado: " + host);
        } catch (SocketTimeoutException e) {
            System.out.println("O servidor demorou demais para responder.");
        } catch (SSLException e) {
            System.out.println("Erro de segurança na comunicação: " + e.getMessage());
        } catch (IOException e) {
            System.out.println("Erro na comunicação: " + e.getMessage());
        } catch (GeneralSecurityException e) {
            System.out.println("Erro ao carregar os certificados: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Conexão segura
    // ------------------------------------------------------------------

    private static SSLSocket conectar(String host, int porta) throws IOException, GeneralSecurityException {
        SSLContext contexto = Seguranca.contextoCliente();

        Socket simples = new Socket();
        simples.connect(new InetSocketAddress(host, porta), Config.TIMEOUT_CONEXAO_MS);

        SSLSocket socket = (SSLSocket) contexto.getSocketFactory().createSocket(simples, host, porta, true);
        try {
            SSLParameters parametros = socket.getSSLParameters();
            parametros.setProtocols(Seguranca.PROTOCOLOS);
            // Confere se o certificado foi emitido para o endereço acessado.
            parametros.setEndpointIdentificationAlgorithm("HTTPS");
            socket.setSSLParameters(parametros);
            socket.setSoTimeout(TEMPO_RESPOSTA_MS);
            socket.startHandshake();
            return socket;
        } catch (IOException e) {
            socket.close();
            throw e;
        }
    }

    // ------------------------------------------------------------------
    // Comunicação
    // ------------------------------------------------------------------

    /** Envia um pedido e devolve as linhas recebidas até a linha FIM. */
    private static List<String> consultar(String pedido, BufferedReader entrada,
                                          PrintWriter saida) throws IOException {
        saida.println(pedido);

        List<String> linhas = new ArrayList<>();
        String linha;
        while ((linha = entrada.readLine()) != null) {
            if (linha.equals("FIM")) {
                return linhas;
            }
            linhas.add(linha);
        }
        throw new IOException("O servidor encerrou a conexão.");
    }

    // ------------------------------------------------------------------
    // Apresentação
    // ------------------------------------------------------------------

    private static void mostrarSetores(List<String> linhas) {
        System.out.println("SETORES DISPONÍVEIS");
        for (String linha : linhas) {
            String[] c = linha.split(";", 2);
            if (c[0].equals("SETOR") && c.length == 2) {
                System.out.println("  - " + c[1]);
            } else {
                mostrarErro(linha);
            }
        }
    }

    private static void mostrarContatos(List<String> linhas) {
        int total = 0;
        for (String linha : linhas) {
            String[] c = linha.split(";", 5);
            if (!c[0].equals("CONTATO") || c.length < 5) {
                mostrarErro(linha);
                return;
            }
            if (total == 0) {
                System.out.printf("%-24s %-18s %-7s %s%n", "NOME", "SETOR", "RAMAL", "E-MAIL");
                System.out.println("-".repeat(78));
            }
            System.out.printf("%-24s %-18s %-7s %s%n", c[1], c[2], c[3], c[4]);
            total++;
        }
        if (total == 0) {
            System.out.println("Nenhum contato encontrado.");
        } else {
            System.out.println("\n" + total + " contato(s) encontrado(s).");
        }
    }

    private static void mostrarErro(String linha) {
        String[] c = linha.split(";", 2);
        System.out.println(c[0].equals("ERRO") && c.length == 2 ? c[1] : "Resposta inesperada: " + linha);
    }

    private static void mostrarMenu() {
        System.out.println();
        System.out.println("===== CONSULTA DE CONTATOS =====");
        System.out.println("1 - Listar setores");
        System.out.println("2 - Buscar por setor");
        System.out.println("3 - Buscar por nome");
        System.out.println("0 - Sair");
        System.out.print("Escolha uma opção: ");
    }

    private static int lerOpcao(Scanner teclado) {
        if (!teclado.hasNextLine()) {
            return 0; // entrada encerrada (Ctrl+D / Ctrl+Z)
        }
        try {
            return Integer.parseInt(teclado.nextLine().trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String lerLinha(Scanner teclado) {
        return teclado.hasNextLine() ? teclado.nextLine() : "";
    }
}
