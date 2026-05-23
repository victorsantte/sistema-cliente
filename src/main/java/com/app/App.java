package com.app;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import io.github.cdimascio.dotenv.Dotenv;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.*;
import java.util.Scanner;

public class App {
    private static Connection conn;
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        conectarBanco();
        boolean rodando = true;

        while (rodando) {
            System.out.println("\n=== SISTEMA DE CLIENTES E ENDEREÇOS ===");
            System.out.println("1. Cadastrar Cliente (Integração ViaCEP)");
            System.out.println("2. Listar Clientes e Endereços");
            System.out.println("3. Atualizar Cliente");
            System.out.println("4. Deletar Cliente");
            System.out.println("5. Sair");
            System.out.print("Escolha uma opção: ");

            int opcao = Integer.parseInt(scanner.nextLine());

            try {
                switch (opcao) {
                    case 1 -> cadastrarCliente();
                    case 2 -> listarClientes();
                    case 3 -> atualizarCliente();
                    case 4 -> deletarCliente();
                    case 5 -> rodando = false;
                    default -> System.out.println("Opção inválida!");
                }
            } catch (Exception e) {
                System.out.println("Erro na operação: " + e.getMessage());
            }
        }

        try {
            if (conn != null) conn.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private static void conectarBanco() {
        try {
            Dotenv dotenv = Dotenv.load();
            String url = dotenv.get("DB_URL");
            String user = dotenv.get("DB_USER");
            String password = dotenv.get("DB_PASSWORD");

            conn = DriverManager.getConnection(url, user, password);
            System.out.println("Conexão com o banco de dados estabelecida com sucesso!");
        } catch (Exception e) {
            System.out.println("Erro ao conectar no banco. Verifique seu arquivo .env");
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static JsonObject buscarCep(String cep) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://viacep.com.br/ws/" + cep + "/json/"))
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        JsonObject jsonResponse = new Gson().fromJson(response.body(), JsonObject.class);
        if (jsonResponse.has("erro")) {
            throw new Exception("CEP não encontrado.");
        }
        return jsonResponse;
    }



    // Inserindo nas 2 entidades
    private static void cadastrarCliente() throws Exception {
        System.out.print("Nome do Cliente: ");
        String nome = scanner.nextLine();
        System.out.print("CPF: ");
        String cpf = scanner.nextLine();

        System.out.print("Digite o CEP (apenas números): ");
        String cep = scanner.nextLine();

        // Consumo da API
        System.out.println("Buscando endereço na API ViaCEP...");
        JsonObject enderecoApi = buscarCep(cep);

        String logradouro = enderecoApi.get("logradouro").getAsString();
        String bairro = enderecoApi.get("bairro").getAsString();
        String localidade = enderecoApi.get("localidade").getAsString();
        String uf = enderecoApi.get("uf").getAsString();

        System.out.println("Endereço encontrado: " + logradouro + ", " + bairro + " - " + localidade + "/" + uf);

        conn.setAutoCommit(false); // Transação para garantir que ambas entidades salvem
        try {
            String sqlCliente = "INSERT INTO cliente (nome, cpf) VALUES (?, ?)";
            PreparedStatement stmtCliente = conn.prepareStatement(sqlCliente, Statement.RETURN_GENERATED_KEYS);
            stmtCliente.setString(1, nome);
            stmtCliente.setString(2, cpf);
            stmtCliente.executeUpdate();

            ResultSet rs = stmtCliente.getGeneratedKeys();
            if (rs.next()) {
                int clienteId = rs.getInt(1);

                String sqlEndereco = "INSERT INTO endereco (cliente_id, cep, logradouro, bairro, localidade, uf) VALUES (?, ?, ?, ?, ?, ?)";
                PreparedStatement stmtEndereco = conn.prepareStatement(sqlEndereco);
                stmtEndereco.setInt(1, clienteId);
                stmtEndereco.setString(2, cep);
                stmtEndereco.setString(3, logradouro);
                stmtEndereco.setString(4, bairro);
                stmtEndereco.setString(5, localidade);
                stmtEndereco.setString(6, uf);
                stmtEndereco.executeUpdate();
            }
            conn.commit();
            System.out.println("Cliente e Endereço cadastrados com sucesso!");
        } catch (SQLException e) {
            conn.rollback();
            throw new Exception("Erro ao salvar no banco: " + e.getMessage());
        } finally {
            conn.setAutoCommit(true);
        }
    }

    // Lendo com JOIN das 2 entidades
    private static void listarClientes() throws SQLException {
        String sql = "SELECT c.id, c.nome, c.cpf, e.logradouro, e.localidade, e.uf " +
                "FROM cliente c JOIN endereco e ON c.id = e.cliente_id";
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(sql);

        System.out.println("\n--- Lista de Clientes ---");
        while (rs.next()) {
            System.out.printf("ID: %d | Nome: %s | CPF: %s | Endereço: %s, %s-%s%n",
                    rs.getInt("id"), rs.getString("nome"), rs.getString("cpf"),
                    rs.getString("logradouro"), rs.getString("localidade"), rs.getString("uf"));
        }
    }

    // UPDATE
    private static void atualizarCliente() throws SQLException {
        System.out.print("ID do cliente que deseja atualizar o nome: ");
        int id = Integer.parseInt(scanner.nextLine());
        System.out.print("Novo nome: ");
        String novoNome = scanner.nextLine();

        String sql = "UPDATE cliente SET nome = ? WHERE id = ?";
        PreparedStatement stmt = conn.prepareStatement(sql);
        stmt.setString(1, novoNome);
        stmt.setInt(2, id);

        int linhas = stmt.executeUpdate();
        if (linhas > 0) {
            System.out.println("Cliente atualizado com sucesso!");
        } else {
            System.out.println("Cliente não encontrado.");
        }
    }

    // Como usamos ON DELETE CASCADE no SQL, o endereço também será apagado
    private static void deletarCliente() throws SQLException {
        System.out.print("ID do cliente que deseja deletar: ");
        int id = Integer.parseInt(scanner.nextLine());

        String sql = "DELETE FROM cliente WHERE id = ?";
        PreparedStatement stmt = conn.prepareStatement(sql);
        stmt.setInt(1, id);

        int linhas = stmt.executeUpdate();
        if (linhas > 0) {
            System.out.println("Cliente e seus endereços vinculados foram deletados com sucesso!");
        } else {
            System.out.println("Cliente não encontrado.");
        }
    }
}