package br.uece.clinica.repository;

import br.uece.clinica.BancoTest;
import br.uece.clinica.service.ErroClinica;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import java.sql.SQLException;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;


class BancoDadosTest {
    private BancoDados banco;

    @AfterEach
    void encerrar() {
        if (banco != null) banco.fechar();
    }

    private void prepararBanco() {
        assumeTrue(BancoTest.disponivel(), "MySQL de teste indisponível");
        banco = BancoTest.conectarLimpo();
    }

    
    private void criarBasico() {
        banco.executar("INSERT INTO usuarios (login, nome, senha_hash, tipo) VALUES ('med', 'Dr. M', 'h:h', 'MEDICO')");
        banco.executar("INSERT INTO medicos (id, especialidade, valor_base) VALUES (1, 'PEDIATRIA', 100)");
        banco.executar("INSERT INTO usuarios (login, nome, senha_hash, tipo) VALUES ('pac', 'Pac', 'h:h', 'PACIENTE')");
        banco.executar("INSERT INTO pacientes (id, idade, plano) VALUES (2, 30, 'Unimed')");
        new ConsultaRepository(banco).inserir(1, 2, java.time.LocalDate.now());
    }

    private static ErroClinica falha(Runnable acao) {
        return assertThrows(ErroClinica.class, acao::run);
    }

    @Test void conexaoRecusadaGeraMensagemClara() {
        ErroClinica erro = assertThrows(ErroClinica.class,
                () -> new BancoDados("jdbc:mysql://localhost:1/inexistente", "x", "y"));
        assertTrue(erro.getMessage().contains("MySQL"));
    }

    @Test void esquemaPodeSerCriadoVariasVezes() {
        prepararBanco();
        banco.fechar();
        banco = BancoTest.conectar(); 
        assertEquals(5, banco.numero("SELECT COUNT(*) FROM planos"));
        assertEquals(10, banco.numero("SELECT COUNT(*) FROM information_schema.tables "
                + "WHERE table_schema = DATABASE()"));
    }

    @Test void loginUnicoSemDiferenciarMaiusculas() {
        prepararBanco();
        criarBasico();
        falha(() -> banco.executar("INSERT INTO usuarios (login, nome, senha_hash, tipo) "
                + "VALUES ('MED', 'Outro', 'h:h', 'MEDICO')"));
    }

    @Test void chavesEstrangeirasImpedemReferenciasInexistentes() {
        prepararBanco();
        criarBasico();
        falha(() -> new ConsultaRepository(banco).inserir(99, 2, java.time.LocalDate.now())); 
        falha(() -> banco.executar("INSERT INTO pacientes (id, idade, plano) VALUES (50, 20, 'Unimed')")); 
        falha(() -> banco.executar("INSERT INTO medico_planos (medico_id, plano) VALUES (1, 'PlanoInventado')"));
        falha(() -> banco.executar("UPDATE pacientes SET plano = 'Inventado' WHERE id = 2"));
    }

    @Test void umaAvaliacaoEUmaContaPorConsulta() {
        prepararBanco();
        criarBasico();
        AvaliacaoRepository avaliacoes = new AvaliacaoRepository(banco);
        avaliacoes.inserir(1, 5, "Ótimo", java.time.LocalDateTime.now());
        falha(() -> avaliacoes.inserir(1, 4, "Duplicada", java.time.LocalDateTime.now()));
        ContaRepository contas = new ContaRepository(banco);
        contas.inserir(2, 1, new java.math.BigDecimal("100.00"));
        falha(() -> contas.inserir(2, 1, new java.math.BigDecimal("100.00")));
    }

    @Test void regrasDeValoresValidasNoBanco() {
        prepararBanco();
        criarBasico();
        falha(() -> new AvaliacaoRepository(banco).inserir(1, 6, "Nota inválida", java.time.LocalDateTime.now()));
        falha(() -> banco.executar("UPDATE pacientes SET idade = 200 WHERE id = 2"));
        falha(() -> banco.executar("UPDATE medicos SET valor_base = 0 WHERE id = 1"));
        falha(() -> banco.executar("UPDATE consultas SET estado = 'INVENTADO' WHERE id = 1"));
    }

    @Test void mesmoPacienteNaoEntraDuasVezesNaMesmaFila() {
        prepararBanco();
        criarBasico();
        EsperaRepository esperas = new EsperaRepository(banco);
        esperas.inserir(1, 2, java.time.LocalDate.now());
        falha(() -> esperas.inserir(1, 2, java.time.LocalDate.now()));
    }

    @Test void transacaoDesfeitaNaoGravaNada() throws SQLException {
        prepararBanco();
        banco.iniciar();
        banco.executar("INSERT INTO usuarios (login, nome, senha_hash, tipo) VALUES ('temp', 'Temp', 'h:h', 'PACIENTE')");
        assertEquals(1, banco.numero("SELECT COUNT(*) FROM usuarios")); 
        banco.desfazer();
        assertEquals(0, banco.numero("SELECT COUNT(*) FROM usuarios"));
        assertTrue(banco.conexao().getAutoCommit()); 
    }
}
