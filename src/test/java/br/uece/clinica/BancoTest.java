package br.uece.clinica;

import br.uece.clinica.repository.BancoDados;
import br.uece.clinica.service.ErroClinica;
import java.sql.Connection;
import java.sql.Statement;



public class BancoTest {
    public static final String URL = BancoDados.configuracao("teste.url",
            "jdbc:mysql://localhost:3306/clinica_medica_teste"
            + "?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
    private static final String[] TABELAS = {"notificacoes", "contas", "avaliacoes", "esperas", "consultas",
            "medico_planos", "pacientes", "medicos", "usuarios"};
    private static Boolean disponivel;

    public static BancoDados conectar() {
        return new BancoDados(URL, BancoDados.configuracao("usuario", BancoDados.USUARIO_PADRAO),
                BancoDados.configuracao("senha", BancoDados.SENHA_PADRAO));
    }

    
    public static boolean disponivel() {
        if (disponivel == null) {
            try {
                conectar().fechar();
                disponivel = true;
            } catch (ErroClinica erro) {
                System.err.println("MySQL de teste indisponível, testes de banco ignorados: " + erro.getCause());
                disponivel = false;
            }
        }
        return disponivel;
    }

    
    public static BancoDados conectarLimpo() {
        BancoDados banco = conectar();
        limpar(banco);
        return banco;
    }

    public static void limpar(BancoDados banco) {
        try {
            Connection conexao = banco.conexao();
            if (!conexao.getCatalog().endsWith("_teste"))
                throw new IllegalStateException("Recusado: só é permitido limpar bancos terminados em _teste.");
            try (Statement comando = conexao.createStatement()) {
                comando.execute("SET FOREIGN_KEY_CHECKS = 0");
                for (String tabela : TABELAS) comando.execute("TRUNCATE TABLE " + tabela);
                comando.execute("SET FOREIGN_KEY_CHECKS = 1");
            }
        } catch (java.sql.SQLException erro) {
            throw new IllegalStateException("Não foi possível limpar o banco de teste.", erro);
        }
    }
}
