package br.uece.clinica.repository;

import br.uece.clinica.service.ErroClinica;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;







public final class BancoDados {
    
    public static final String URL_PADRAO = "jdbc:mysql://localhost:3306/clinica_medica"
            + "?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    public static final String USUARIO_PADRAO = "clinica";
    public static final String SENHA_PADRAO = "clinica123";

    private final String url;
    private final String usuario;
    private final String senha;
    private Connection conexao;

    
    
    public BancoDados() {
        this(configuracao("url", URL_PADRAO), configuracao("usuario", USUARIO_PADRAO),
                configuracao("senha", SENHA_PADRAO));
    }

    public BancoDados(String url, String usuario, String senha) {
        this.url = url;
        this.usuario = usuario;
        this.senha = senha;
        conexao(); 
        criarTabelas();
    }

    public static String configuracao(String nome, String padrao) {
        String valor = System.getProperty("clinica.db." + nome);
        if (valor == null) valor = System.getenv("CLINICA_DB_" + nome.toUpperCase().replace('.', '_'));
        return valor == null ? padrao : valor;
    }

    
    public Connection conexao() {
        try {
            boolean emTransacao = conexao != null && !conexao.isClosed() && !conexao.getAutoCommit();
            if (emTransacao) return conexao;
            if (conexao == null || conexao.isClosed() || !conexao.isValid(2)) {
                conexao = DriverManager.getConnection(url, usuario, senha);
            }
            return conexao;
        } catch (SQLException erro) {
            throw new ErroClinica("Não foi possível conectar ao MySQL. Verifique se o servidor está ligado "
                    + "e se a URL, o usuário e a senha estão corretos.", erro);
        }
    }

    public void iniciar() {
        try {
            conexao().setAutoCommit(false);
        } catch (SQLException erro) {
            throw BancoDados.erro("iniciar a transação", erro);
        }
    }

    public void confirmar() {
        try {
            conexao.commit();
            conexao.setAutoCommit(true);
        } catch (SQLException erro) {
            throw BancoDados.erro("confirmar a transação", erro);
        }
    }

    public void desfazer() {
        try {
            conexao.rollback();
            conexao.setAutoCommit(true);
        } catch (SQLException erro) {
            System.err.println("Aviso: não foi possível desfazer a transação: " + erro.getMessage());
        }
    }

    public void fechar() {
        try {
            if (conexao != null) conexao.close();
        } catch (SQLException erro) {
            System.err.println("Aviso: erro ao fechar a conexão: " + erro.getMessage());
        }
    }

    
    
    

    
    public PreparedStatement preparar(String sql, Object... parametros) throws SQLException {
        PreparedStatement comando = conexao().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        for (int i = 0; i < parametros.length; i++) {
            comando.setObject(i + 1, parametros[i]);
        }
        return comando;
    }

    
    public int executar(String sql, Object... parametros) {
        try (PreparedStatement comando = preparar(sql, parametros)) {
            return comando.executeUpdate();
        } catch (SQLException erro) {
            throw BancoDados.erro("gravar os dados", erro);
        }
    }

    
    public long inserir(String sql, Object... parametros) {
        try (PreparedStatement comando = preparar(sql, parametros)) {
            comando.executeUpdate();
            try (ResultSet chaves = comando.getGeneratedKeys()) {
                chaves.next();
                return chaves.getLong(1);
            }
        } catch (SQLException erro) {
            throw BancoDados.erro("gravar os dados", erro);
        }
    }

    
    public long numero(String sql, Object... parametros) {
        try (PreparedStatement comando = preparar(sql, parametros);
             ResultSet rs = comando.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException erro) {
            throw BancoDados.erro("consultar os dados", erro);
        }
    }

    
    private void criarTabelas() {
        try (InputStream arquivo = BancoDados.class.getResourceAsStream("/sql/esquema.sql");
             Statement comando = conexao().createStatement()) {
            String texto = new String(arquivo.readAllBytes(), StandardCharsets.UTF_8);
            for (String parte : texto.split(";")) {
                StringBuilder sql = new StringBuilder();
                for (String linha : parte.split("\n")) {
                    if (!linha.trim().startsWith("--")) sql.append(linha).append("\n");
                }
                if (!sql.toString().isBlank()) comando.execute(sql.toString());
            }
        } catch (SQLException | IOException erro) {
            throw new ErroClinica("Não foi possível criar as tabelas do banco de dados.", erro);
        }
    }

    
    public static ErroClinica erro(String acao, SQLException causa) {
        if (causa.getErrorCode() == 1062) { 
            return new ErroClinica("Já existe um registro com estes dados.", causa);
        }
        return new ErroClinica("Falha no banco de dados ao " + acao + ".", causa);
    }
}
