package br.uece.clinica.service;

import br.uece.clinica.BancoTest;
import br.uece.clinica.model.*;
import br.uece.clinica.repository.BancoDados;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;



class ClinicaServiceTest {
    private BancoDados banco;
    private ClinicaService servico;
    private final LocalDate dia = LocalDate.now().plusDays(3);

    @BeforeEach
    void preparar() {
        assumeTrue(BancoTest.disponivel(), "MySQL de teste indisponível");
        banco = BancoTest.conectarLimpo();
        servico = new ClinicaService(banco); 
    }

    @AfterEach
    void encerrar() {
        if (servico != null) servico.fechar();
    }

    

    private void entrar(String login) {
        servico.entrar(login, "123456");
    }

    private long idDo(String login) {
        entrar(login);
        long id = servico.usuarioAtual().getId();
        servico.sair();
        return id;
    }

    
    private long agendarComo(String pacienteLogin, long medicoId) {
        entrar(pacienteLogin);
        assertTrue(servico.agendar(medicoId, dia).isAgendada());
        long id = servico.minhasConsultas().get(0).getId();
        servico.sair();
        return id;
    }

    private static DetalhesClinicos prontuario() {
        return new DetalhesClinicos("Febre e tosse", "Virose", "Hidratação e repouso",
                "Analgésico", "Hemograma", "Retorno se persistir");
    }

    
    private void reiniciar() {
        servico.fechar();
        banco = BancoTest.conectar();
        servico = new ClinicaService(banco);
    }

    private long contar(String sql) throws SQLException {
        try (Statement comando = banco.conexao().createStatement(); ResultSet rs = comando.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    

    @Test void loginExigeUsuarioESenhaCorretos() {
        assertThrows(ErroClinica.class, () -> servico.entrar("maria", "senha-errada"));
        assertThrows(ErroClinica.class, () -> servico.entrar("ninguem", "123456"));
        assertThrows(ErroClinica.class, () -> servico.entrar("", "123456"));
        assertThrows(ErroClinica.class, () -> servico.entrar("maria", ""));
        assertEquals("Maria Oliveira", servico.entrar("MARIA", "123456").getNome());
    }

    @Test void semLoginNenhumaOperacaoEhPermitida() {
        assertThrows(ErroClinica.class, () -> servico.minhasConsultas());
        entrar("maria");
        servico.sair();
        assertThrows(ErroClinica.class, () -> servico.usuarioAtual());
    }

    

    @Test void agendaCheiaAdicionaFilaEPromovePrimeiroComNotificacao() {
        long pediatra = idDo("ana");
        long primeira = agendarComo("maria", pediatra);
        agendarComo("joao", pediatra);

        entrar("lara");
        AgendamentoResult lara = servico.agendar(pediatra, dia);
        assertFalse(lara.isAgendada());
        assertTrue(lara.getMensagem().contains("posição 1"));
        assertEquals(1, servico.minhasEsperas().size());
        servico.sair();

        servico.cadastrarPaciente("pedro", "Pedro Gomes", "123456", 28, "Não tenho");
        entrar("pedro");
        assertTrue(servico.agendar(pediatra, dia).getMensagem().contains("posição 2"));
        servico.sair();

        entrar("maria");
        servico.cancelarConsulta(primeira);
        servico.sair();

        entrar("lara"); 
        assertEquals(0, servico.minhasEsperas().size());
        boolean temConsultaAgendada = false;
        for (Consulta c : servico.minhasConsultas()) {
            if (c.getData().equals(dia) && c.getEstado() == EstadoConsulta.AGENDADA) temConsultaAgendada = true;
        }
        assertTrue(temConsultaAgendada);
        assertEquals(2, servico.minhasNotificacoes().size());
        assertFalse(servico.minhasNotificacoes().get(0).isLida());
        servico.sair();

        entrar("pedro"); 
        assertEquals(1, servico.minhasEsperas().size());
    }

    @Test void promocaoENotificacaoPermanecemAposReinicio() {
        long pediatra = idDo("ana");
        long primeira = agendarComo("maria", pediatra);
        agendarComo("joao", pediatra);
        entrar("lara");
        servico.agendar(pediatra, dia);
        servico.sair();
        entrar("maria");
        servico.cancelarConsulta(primeira);
        servico.sair();

        reiniciar();
        entrar("lara");
        assertEquals(0, servico.minhasEsperas().size());
        assertEquals(2, servico.minhasNotificacoes().size());
        assertEquals(EstadoConsulta.AGENDADA, servico.minhasConsultas().get(0).getEstado());
    }

    @Test void medicoTambemPodeCancelarEPromoverAFila() {
        long pediatra = idDo("ana");
        long primeira = agendarComo("maria", pediatra);
        agendarComo("joao", pediatra);
        entrar("lara");
        servico.agendar(pediatra, dia);
        servico.sair();

        entrar("ana");
        servico.cancelarConsulta(primeira);
        servico.sair();
        entrar("lara");
        assertEquals(1, servico.minhasConsultas().size());
        assertEquals(0, servico.minhasEsperas().size());
    }

    @Test void pacientePodeSairDaListaDeEspera() {
        long pediatra = idDo("ana");
        agendarComo("maria", pediatra);
        agendarComo("joao", pediatra);
        entrar("lara");
        servico.agendar(pediatra, dia);
        Espera espera = servico.minhasEsperas().get(0);
        servico.sairDaEspera(espera.getId());
        assertEquals(0, servico.minhasEsperas().size());
        assertThrows(ErroClinica.class, () -> servico.sairDaEspera(espera.getId()));
    }

    @Test void inscricaoNaEsperaNaoPodeSerRepetida() {
        long pediatra = idDo("ana");
        agendarComo("maria", pediatra);
        agendarComo("joao", pediatra);
        entrar("lara");
        servico.agendar(pediatra, dia);
        assertThrows(ErroClinica.class, () -> servico.agendar(pediatra, dia));
    }

    

    @Test void consultaCanceladaNaoPodeSerRealizada() {
        long medico = idDo("ana");
        long id = agendarComo("maria", medico);
        entrar("maria");
        servico.cancelarConsulta(id);
        servico.sair();
        entrar("ana");
        assertThrows(ErroClinica.class, () -> servico.realizarConsulta(id, prontuario()));
    }

    @Test void realizadaNaoPodeSerCanceladaENaoPodeSerAvaliadaDuasVezes() {
        long medico = idDo("ana");
        long id = agendarComo("maria", medico);
        entrar("ana");
        servico.realizarConsulta(id, prontuario());
        assertThrows(ErroClinica.class, () -> servico.cancelarConsulta(id));
        assertThrows(ErroClinica.class, () -> servico.realizarConsulta(id, prontuario()));
        servico.sair();

        entrar("maria");
        servico.avaliarConsulta(id, 5, "Excelente atendimento!");
        assertThrows(ErroClinica.class, () -> servico.avaliarConsulta(id, 2, "Outra avaliação"));
        assertEquals(5.0, servico.mediaDoMedico(medico));
    }

    @Test void pacientePodeCancelarELiberarAVaga() {
        long medico = idDo("ana");
        entrar("maria");
        servico.agendar(medico, dia);
        long id = servico.minhasConsultas().get(0).getId();
        servico.cancelarConsulta(id);
        assertEquals(EstadoConsulta.CANCELADA, servico.minhasConsultas().get(0).getEstado());
        assertThrows(ErroClinica.class, () -> servico.cancelarConsulta(id));
        assertTrue(servico.agendar(medico, dia).isAgendada()); 
        assertEquals(2, servico.minhasConsultas().size());
    }

    @Test void consultaDeOutroPacienteNaoPodeSerCancelada() {
        long medico = idDo("ana");
        long id = agendarComo("maria", medico);
        entrar("joao");
        assertThrows(ErroClinica.class, () -> servico.cancelarConsulta(id));
        servico.sair();
        entrar("diego"); 
        assertThrows(ErroClinica.class, () -> servico.cancelarConsulta(id));
    }

    @Test void somenteOMedicoDaConsultaPodeRealizar() {
        long medico = idDo("ana");
        long id = agendarComo("maria", medico);
        entrar("diego");
        assertThrows(ErroClinica.class, () -> servico.realizarConsulta(id, prontuario()));
        servico.sair();
        entrar("maria");
        assertThrows(ErroClinica.class, () -> servico.realizarConsulta(id, prontuario()));
    }

    @Test void prontuarioExigeSintomasEDiagnostico() {
        long medico = idDo("ana");
        long id = agendarComo("maria", medico);
        entrar("ana");
        DetalhesClinicos semSintomas = new DetalhesClinicos("", "Virose", "", "", "", "");
        DetalhesClinicos semDiagnostico = new DetalhesClinicos("Febre", "  ", "", "", "", "");
        assertThrows(ErroClinica.class, () -> servico.realizarConsulta(id, semSintomas));
        assertThrows(ErroClinica.class, () -> servico.realizarConsulta(id, semDiagnostico));
        assertThrows(ErroClinica.class, () -> servico.realizarConsulta(id, null));
        assertEquals(EstadoConsulta.AGENDADA, servico.minhasConsultas().get(0).getEstado());
    }

    

    @Test void naoPermiteAgendamentoDuplicadoOuDataPassada() {
        long medico = idDo("ana");
        entrar("maria");
        assertThrows(ErroClinica.class, () -> servico.agendar(medico, LocalDate.now().minusDays(1)));
        assertThrows(ErroClinica.class, () -> servico.agendar(medico, null));
        assertThrows(ErroClinica.class, () -> servico.agendar(999, dia));
        servico.agendar(medico, dia);
        assertThrows(ErroClinica.class, () -> servico.agendar(medico, dia));
    }

    @Test void medicoNaoPodeAgendarComoPaciente() {
        long medico = idDo("ana");
        entrar("ana");
        assertThrows(ErroClinica.class, () -> servico.agendar(medico, dia));
    }

    @Test void agendarParaHojeEhPermitido() {
        long medico = idDo("diego");
        entrar("joao");
        assertTrue(servico.agendar(medico, LocalDate.now()).isAgendada());
    }

    @Test void cadaEspecialidadeTemSeuLimiteDiario() {
        long clinico = idDo("diego"); 
        agendarComo("maria", clinico);
        agendarComo("joao", clinico);
        agendarComo("lara", clinico);
        servico.cadastrarPaciente("pedro", "Pedro Gomes", "123456", 28, "Não tenho");
        entrar("pedro");
        assertFalse(servico.agendar(clinico, dia).isAgendada());
    }

    

    @Test void planoFiltraMedicosERestringeAgendamento() {
        entrar("lara"); 
        List<Medico> opcoes = servico.buscarMedicos("");
        assertEquals(2, opcoes.size());
        for (Medico m : opcoes) assertNotEquals(Especialidade.DERMATOLOGIA, m.getEspecialidade());
        servico.sair();

        long dermatologista = idDo("carla");
        entrar("lara");
        assertThrows(ErroClinica.class, () -> servico.agendar(dermatologista, dia));
    }

    @Test void pacienteSemPlanoVeTodosOsMedicos() {
        entrar("joao");
        assertEquals(4, servico.buscarMedicos("").size());
    }

    @Test void dermatologiaSoAceitaUnimedEBradescoMesmoQueOMedicoListeOutroPlano() {
        
        servico.cadastrarMedico("dermahap", "Dra. Helena Prado", "123456", Especialidade.DERMATOLOGIA,
                Set.of("Hapvida", "Unimed"), new BigDecimal("210.00"));
        entrar("lara");
        for (Medico m : servico.buscarMedicos("derma")) assertNotEquals("dermahap", m.getLogin());
        servico.sair();
        entrar("maria"); 
        boolean achou = false;
        for (Medico m : servico.buscarMedicos("derma")) if (m.getLogin().equals("dermahap")) achou = true;
        assertTrue(achou);
    }

    @Test void buscaIgnoraAcentosEMaiusculasEOrdenaPorNome() {
        entrar("joao");
        assertEquals(1, servico.buscarMedicos("clinica").size());
        assertEquals(1, servico.buscarMedicos("CARDIO").size());
        assertEquals(1, servico.buscarMedicos("ana").size());
        assertEquals(0, servico.buscarMedicos("oncologia").size());
        List<Medico> todos = servico.buscarMedicos("");
        assertEquals("Dr. Bruno Costa", todos.get(0).getNome());
        assertEquals("Dra. Carla Martins", todos.get(3).getNome());
    }

    @Test void limiteDiarioVemDaRegraDaEspecialidade() {
        entrar("joao");
        assertEquals(2, servico.limiteDiario(servico.buscarMedicos("pediatria").get(0)));
        assertEquals(3, servico.limiteDiario(servico.buscarMedicos("cardiologia").get(0)));
    }

    @Test void precoParticularUsaRegraDaEspecialidade() {
        entrar("joao");
        Medico cardiologista = servico.buscarMedicos("bruno").get(0);
        Medico clinico = servico.buscarMedicos("diego").get(0);
        assertEquals(new BigDecimal("275.00"), servico.precoParticular(cardiologista));
        assertEquals(new BigDecimal("150.00"), servico.precoParticular(clinico));
    }

    

    @Test void particularGeraContaEImpedePagamentoDuplicado() {
        long cardiologista = idDo("bruno");
        long id = agendarComo("joao", cardiologista);
        entrar("bruno");
        servico.realizarConsulta(id, prontuario());
        servico.sair();

        entrar("joao");
        assertEquals(1, servico.minhasContas().size());
        Conta conta = servico.minhasContas().get(0);
        assertEquals(0, new BigDecimal("275.00").compareTo(conta.getValor())); 
        assertFalse(conta.isPaga());
        assertEquals(1, servico.contarContasPendentes());
        servico.pagarConta(conta.getId());
        assertTrue(servico.minhasContas().get(0).isPaga());
        assertEquals(0, servico.contarContasPendentes());
        assertTrue(servico.minhasNotificacoes().stream()
                .anyMatch(aviso -> aviso.getMensagem().contains("Pagamento da consulta particular")
                        && aviso.getMensagem().contains("275.00")));
        assertThrows(ErroClinica.class, () -> servico.pagarConta(conta.getId()));
    }

    @Test void consultaCobertaPorPlanoNaoGeraConta() {
        long medico = idDo("ana");
        long id = agendarComo("maria", medico);
        entrar("ana");
        servico.realizarConsulta(id, prontuario());
        servico.sair();
        entrar("maria");
        assertEquals(0, servico.minhasContas().size());
        assertEquals(0, servico.minhasConsultas().get(0).getValorCobrado().signum());
    }

    @Test void valorParticularUsaOValorBaseDoMedico() {
        long clinico = idDo("diego");
        long id = agendarComo("joao", clinico);
        entrar("diego");
        servico.realizarConsulta(id, prontuario());
        servico.sair();
        entrar("joao");
        assertEquals("150.00", servico.minhasContas().get(0).getValor().toPlainString());
        assertEquals("150.00", servico.minhasConsultas().get(0).getValorCobrado().toPlainString());
    }

    @Test void pacienteNaoPodePagarContaDeOutraPessoa() {
        long medico = idDo("ana");
        long id = agendarComo("joao", medico);
        entrar("ana");
        servico.realizarConsulta(id, prontuario());
        servico.sair();
        entrar("joao");
        Conta conta = servico.minhasContas().get(0);
        servico.sair();
        entrar("maria");
        assertThrows(ErroClinica.class, () -> servico.pagarConta(conta.getId()));
        assertThrows(ErroClinica.class, () -> servico.pagarConta(9999));
    }

    

    @Test void acessoAoProntuarioERestrito() {
        long medico = idDo("ana");
        agendarComo("maria", medico);
        entrar("maria");
        long mariaId = servico.usuarioAtual().getId();
        servico.sair();

        entrar("bruno"); 
        assertThrows(ErroClinica.class, () -> servico.prontuario(mariaId));
        assertThrows(ErroClinica.class, () -> servico.buscarPaciente(mariaId));
        assertEquals("Paciente", servico.nomePaciente(mariaId));
        assertEquals(0, servico.pacientesAutorizados().size());
        servico.sair();

        entrar("ana"); 
        assertEquals(0, servico.prontuario(mariaId).size());
        assertEquals("Maria Oliveira", servico.nomePaciente(mariaId));
        assertEquals(1, servico.pacientesAutorizados().size());
        servico.sair();

        entrar("joao"); 
        assertThrows(ErroClinica.class, () -> servico.prontuario(mariaId));
    }

    @Test void medicoAutorizadoVeHistoricoCompletoDoPaciente() {
        long ana = idDo("ana");
        long diego = idDo("diego");
        long primeira = agendarComo("joao", diego);
        entrar("diego");
        servico.realizarConsulta(primeira, prontuario());
        servico.sair();
        agendarComo("joao", ana);
        entrar("joao");
        long joaoId = servico.usuarioAtual().getId();
        servico.sair();

        entrar("ana"); 
        List<Consulta> historico = servico.prontuario(joaoId);
        assertEquals(1, historico.size());
        assertEquals("Virose", historico.get(0).getDetalhes().getDiagnostico());
    }

    @Test void consultaCanceladaNaoDaAcessoAoPaciente() {
        long ana = idDo("ana");
        long id = agendarComo("maria", ana);
        entrar("maria");
        long mariaId = servico.usuarioAtual().getId();
        servico.cancelarConsulta(id);
        servico.sair();
        entrar("ana");
        assertThrows(ErroClinica.class, () -> servico.prontuario(mariaId));
    }

    

    @Test void avaliacaoTemRegras() {
        long medico = idDo("ana");
        long id = agendarComo("maria", medico);
        entrar("maria");
        assertThrows(ErroClinica.class, () -> servico.avaliarConsulta(id, 5, "Ainda não aconteceu"));
        servico.sair();
        entrar("ana");
        servico.realizarConsulta(id, prontuario());
        servico.sair();

        entrar("joao"); 
        assertThrows(ErroClinica.class, () -> servico.avaliarConsulta(id, 5, "Não foi minha consulta"));
        servico.sair();
        entrar("maria");
        assertThrows(ErroClinica.class, () -> servico.avaliarConsulta(id, 0, "Nota baixa demais"));
        assertThrows(ErroClinica.class, () -> servico.avaliarConsulta(id, 6, "Nota alta demais"));
        assertThrows(ErroClinica.class, () -> servico.avaliarConsulta(id, 4, "   "));
        assertFalse(servico.temAvaliacao(id));
        servico.avaliarConsulta(id, 4, "  Muito bom  ");
        assertTrue(servico.temAvaliacao(id));
        assertEquals("Muito bom", servico.avaliacoesDoMedico(medico).get(0).getTexto());
    }

    @Test void mediaDoMedicoConsideraTodasAsAvaliacoes() {
        long ana = idDo("ana");
        long bruno = idDo("bruno");
        long primeira = agendarComo("maria", ana);
        long segunda = agendarComo("joao", ana);
        entrar("ana");
        servico.realizarConsulta(primeira, prontuario());
        servico.realizarConsulta(segunda, prontuario());
        servico.sair();
        entrar("maria");
        servico.avaliarConsulta(primeira, 5, "Ótima");
        servico.sair();
        entrar("joao");
        servico.avaliarConsulta(segunda, 2, "Demorou");
        assertEquals(3.5, servico.mediaDoMedico(ana));
        assertEquals(2, servico.avaliacoesDoMedico(ana).size());
        assertEquals(0.0, servico.mediaDoMedico(bruno)); 
    }

    

    @Test void medicoRecebeNotificacoesDeAgendamentoECancelamento() {
        long diego = idDo("diego");
        long consulta = agendarComo("maria", diego);

        entrar("diego");
        assertEquals(1, servico.minhasNotificacoes().size());
        assertTrue(servico.minhasNotificacoes().get(0).getMensagem().contains("Maria Oliveira"));
        servico.sair();

        entrar("maria");
        servico.cancelarConsulta(consulta);
        servico.sair();

        entrar("diego");
        assertEquals(2, servico.minhasNotificacoes().size());
        assertTrue(servico.minhasNotificacoes().get(0).getMensagem().contains("cancelada"));
    }

    @Test void pacienteRecebeAvisoDeAgendamentoRealizacaoEAvaliacaoNotificaMedico() {
        long ana = idDo("ana");
        long consulta = agendarComo("maria", ana);

        entrar("maria");
        assertEquals(1, servico.minhasNotificacoes().size());
        assertTrue(servico.minhasNotificacoes().get(0).getMensagem().contains("Consulta agendada"));
        servico.sair();

        entrar("ana");
        servico.realizarConsulta(consulta, prontuario());
        servico.sair();

        entrar("maria");
        assertEquals(2, servico.minhasNotificacoes().size());
        assertTrue(servico.minhasNotificacoes().get(0).getMensagem().contains("foi realizada"));
        servico.avaliarConsulta(consulta, 5, "Excelente atendimento");
        servico.sair();

        entrar("ana");
        assertTrue(servico.minhasNotificacoes().stream()
                .anyMatch(aviso -> aviso.getMensagem().contains("Maria Oliveira")
                        && aviso.getMensagem().contains("5 estrelas")));
    }

    @Test void notificacaoPodeSerMarcadaComoLidaSomentePeloDono() {
        long pediatra = idDo("ana");
        long primeira = agendarComo("maria", pediatra);
        agendarComo("joao", pediatra);
        entrar("lara");
        servico.agendar(pediatra, dia);
        servico.sair();
        entrar("maria");
        servico.cancelarConsulta(primeira);
        servico.sair();

        entrar("lara");
        Notificacao aviso = servico.minhasNotificacoes().get(0);
        assertTrue(aviso.getMensagem().contains("Dra. Ana Lima"));
        servico.sair();
        entrar("maria");
        assertEquals(2, servico.minhasNotificacoes().size());
        assertTrue(servico.minhasNotificacoes().get(0).getMensagem().contains("cancelada"));
        assertThrows(ErroClinica.class, () -> servico.marcarComoLida(aviso.getId()));
        servico.sair();
        entrar("lara");
        servico.marcarComoLida(aviso.getId());
        assertTrue(servico.minhasNotificacoes().get(0).isLida());
    }

    

    @Test void estatisticasResumemAClinica() {
        Estatisticas vazias = comoLogado("maria").estatisticas();
        assertEquals("Ainda sem avaliações", vazias.getMelhorMedico());
        assertEquals("Ainda sem consultas", vazias.getEspecialidadeMaisProcurada());
        assertEquals(0, vazias.getConsultasRealizadas());
        assertEquals(4, vazias.getPorMedico().size());
        servico.sair();

        long ana = idDo("ana");
        long bruno = idDo("bruno");
        long primeira = agendarComo("maria", ana);
        long segunda = agendarComo("joao", ana);
        long terceira = agendarComo("joao", bruno);
        entrar("ana");
        servico.realizarConsulta(primeira, prontuario());
        servico.realizarConsulta(segunda, prontuario());
        servico.sair();
        entrar("bruno");
        servico.realizarConsulta(terceira, prontuario());
        servico.sair();
        entrar("maria");
        servico.avaliarConsulta(primeira, 5, "Ótima");
        servico.sair();
        entrar("joao");
        servico.avaliarConsulta(terceira, 3, "Boa");

        Estatisticas e = servico.estatisticas();
        assertEquals(3, e.getConsultasRealizadas());
        assertEquals(4.0, e.getMediaGeral());
        assertTrue(e.getMelhorMedico().startsWith("Dra. Ana Lima"));
        assertEquals("Pediatria (2)", e.getEspecialidadeMaisProcurada());
        assertEquals("Dra. Ana Lima", e.getPorMedico().get(0).getNome());
        assertEquals(2, e.getPorMedico().get(0).getQuantidade());
        assertEquals("Dr. Bruno Costa", e.getPorMedico().get(1).getNome());
    }

    private ClinicaService comoLogado(String login) {
        entrar(login);
        return servico;
    }

    

    @Test void cadastroValidaOsDadosEImpedeLoginRepetido() {
        assertThrows(ErroClinica.class, () -> servico.cadastrarPaciente("ab", "Pedro Gomes", "123456", 28, "Unimed"));
        assertThrows(ErroClinica.class, () -> servico.cadastrarPaciente("pedro silva", "Pedro", "123456", 28, "Unimed"));
        assertThrows(ErroClinica.class, () -> servico.cadastrarPaciente("pedro", "P", "123456", 28, "Unimed"));
        assertThrows(ErroClinica.class, () -> servico.cadastrarPaciente("pedro", "Pedro Gomes", "123", 28, "Unimed"));
        assertThrows(ErroClinica.class, () -> servico.cadastrarPaciente("pedro", "Pedro Gomes", "123456", -1, "Unimed"));
        assertThrows(ErroClinica.class, () -> servico.cadastrarPaciente("pedro", "Pedro Gomes", "123456", 121, "Unimed"));
        assertThrows(ErroClinica.class, () -> servico.cadastrarPaciente("pedro", "Pedro Gomes", "123456", 28, "PlanoInventado"));
        assertThrows(ErroClinica.class, () -> servico.cadastrarPaciente("MARIA", "Outra Maria", "123456", 30, "Unimed"));
        assertThrows(ErroClinica.class, () -> servico.cadastrarPaciente("ana", "Outra Ana", "123456", 30, "Unimed"));

        servico.cadastrarPaciente("  Pedro.G  ", "  Pedro Gomes ", "123456", 28, "Unimed");
        Usuario novo = servico.entrar("pedro.g", "123456");
        assertEquals("Pedro Gomes", novo.getNome());
        assertEquals("PACIENTE", novo.getTipo());
    }

    @Test void cadastroDeMedicoValidaEspecialidadePlanosEValor() {
        Set<String> planos = Set.of("Unimed");
        BigDecimal valor = new BigDecimal("200.00");
        assertThrows(ErroClinica.class, () -> servico.cadastrarMedico("paulo", "Dr. Paulo", "123456", null, planos, valor));
        assertThrows(ErroClinica.class, () -> servico.cadastrarMedico("paulo", "Dr. Paulo", "123456", Especialidade.PEDIATRIA, Set.of("Inventado"), valor));
        assertThrows(ErroClinica.class, () -> servico.cadastrarMedico("paulo", "Dr. Paulo", "123456", Especialidade.PEDIATRIA, Set.of("Não tenho"), valor));
        assertThrows(ErroClinica.class, () -> servico.cadastrarMedico("paulo", "Dr. Paulo", "123456", Especialidade.PEDIATRIA, null, valor));
        assertThrows(ErroClinica.class, () -> servico.cadastrarMedico("paulo", "Dr. Paulo", "123456", Especialidade.PEDIATRIA, Set.of(), valor));
        assertThrows(ErroClinica.class, () -> servico.cadastrarMedico("paulo", "Dr. Paulo", "123456", Especialidade.PEDIATRIA, planos, BigDecimal.ZERO));
        assertThrows(ErroClinica.class, () -> servico.cadastrarMedico("paulo", "Dr. Paulo", "123456", Especialidade.PEDIATRIA, planos, new BigDecimal("100000.01")));

        servico.cadastrarMedico("paulo", "Dr. Paulo Reis", "123456", Especialidade.CARDIOLOGIA, planos, valor);
        assertEquals("MÉDICO", servico.entrar("paulo", "123456").getTipo());
        assertTrue(servico.ehMedico());
        assertFalse(servico.ehPaciente());
    }

    @Test void medicoCadastradoPassaAAparecerNasBuscasEPermaneceAposReinicio() {
        servico.cadastrarMedico("paulo", "Dr. Paulo Reis", "123456", Especialidade.CARDIOLOGIA,
                Set.of("Unimed"), new BigDecimal("300.00"));
        reiniciar();
        entrar("joao");
        assertEquals(5, servico.buscarMedicos("").size());
        assertEquals(2, servico.buscarMedicos("cardiologia").size());
    }

    @Test void pacienteAtualizaSomenteOPropriPerfil() {
        entrar("maria");
        servico.atualizarPerfilPaciente("Maria Atualizada", 25, "Hapvida");
        Paciente maria = (Paciente) servico.usuarioAtual();
        assertEquals("Maria Atualizada", maria.getNome());
        assertEquals(25, maria.getIdade());
        assertEquals("Hapvida", maria.getPlano());
        assertThrows(ErroClinica.class, () -> servico.atualizarPerfilPaciente("M", 25, "Unimed"));
        assertThrows(ErroClinica.class, () -> servico.atualizarPerfilPaciente("Maria", 200, "Unimed"));
        assertThrows(ErroClinica.class, () -> servico.atualizarPerfilPaciente("Maria", 25, "Inventado"));
        assertThrows(ErroClinica.class, () -> servico.atualizarPerfilMedico("Maria", Set.of("Unimed"), BigDecimal.TEN));
        servico.sair();

        entrar("joao");
        assertEquals("João Silva", servico.usuarioAtual().getNome());
        servico.sair();
        reiniciar();
        entrar("maria");
        assertEquals("Maria Atualizada", servico.usuarioAtual().getNome());
    }

    @Test void trocaDePlanoExigeNaoTerConsultaAgendadaNemFila() {
        long pediatra = idDo("ana");
        long consultaMaria = agendarComo("maria", pediatra);

        entrar("maria");
        String mensagem = "Você tem consulta agendada ou está em lista de espera. "
                + "Cancele-as antes de trocar de plano de saúde.";
        ErroClinica erroConsulta = assertThrows(ErroClinica.class,
                () -> servico.atualizarPerfilPaciente("Maria Oliveira", 24, "Hapvida"));
        assertEquals(mensagem, erroConsulta.getMessage());
        servico.atualizarPerfilPaciente("Maria Atualizada", 25, "Unimed");
        servico.cancelarConsulta(consultaMaria);
        servico.atualizarPerfilPaciente("Maria Atualizada", 25, "Hapvida");
        servico.sair();

        agendarComo("maria", pediatra);
        agendarComo("joao", pediatra);
        entrar("lara");
        servico.agendar(pediatra, dia);
        Espera esperaLara = servico.minhasEsperas().get(0);
        ErroClinica erroFila = assertThrows(ErroClinica.class,
                () -> servico.atualizarPerfilPaciente("Lara Souza", 20, "Unimed"));
        assertEquals(mensagem, erroFila.getMessage());
        servico.sairDaEspera(esperaLara.getId());
        servico.atualizarPerfilPaciente("Lara Souza", 20, "Unimed");
    }

    @Test void medicoAtualizaPlanosEValorBase() {
        entrar("diego");
        servico.atualizarPerfilMedico("Dr. Diego R. Rocha", Set.of("Unimed"), new BigDecimal("170.50"));
        Medico diego = (Medico) servico.usuarioAtual();
        assertEquals("Dr. Diego R. Rocha", diego.getNome());
        assertEquals(Set.of("Unimed"), diego.getPlanos());
        assertEquals("170.50", diego.getValorBase().toPlainString());
        assertThrows(ErroClinica.class, () -> servico.atualizarPerfilMedico("Dr. Diego", Set.of("Inventado"), BigDecimal.TEN));
        assertThrows(ErroClinica.class, () -> servico.atualizarPerfilMedico("Dr. Diego", Set.of("Unimed"), BigDecimal.ZERO));
        assertThrows(ErroClinica.class, () -> servico.atualizarPerfilPaciente("Diego", 30, "Unimed"));
        servico.sair();

        
        entrar("lara");
        for (Medico m : servico.buscarMedicos("")) assertNotEquals("diego", m.getLogin());
    }

    @Test void medicoPodeAlterarEspecialidadeSemConsultasAgendadas() {
        entrar("diego");
        servico.atualizarPerfilMedico("Dr. Diego Especialista", Especialidade.CARDIOLOGIA,
                Set.of("Unimed"), new BigDecimal("170.50"));
        Medico diego = (Medico) servico.usuarioAtual();
        assertEquals(Especialidade.CARDIOLOGIA, diego.getEspecialidade());
        servico.sair();

        reiniciar();
        entrar("diego");
        assertEquals(Especialidade.CARDIOLOGIA, ((Medico) servico.usuarioAtual()).getEspecialidade());
    }

    @Test void medicoNaoPodeReajustarValorComConsultaAgendada() {
        long diego = idDo("diego");
        long consulta = agendarComo("maria", diego);

        entrar("diego");
        ErroClinica erro = assertThrows(ErroClinica.class,
                () -> servico.atualizarPerfilMedico("Dr. Diego", Especialidade.CLINICA_GERAL,
                        Set.of("Unimed", "Hapvida", "Bradesco", "SulAmérica"), new BigDecimal("180.00")));
        assertEquals("Você tem consultas agendadas. Cancele-as antes de reajustar o valor da consulta.",
                erro.getMessage());
        assertTrue(servico.temConsultaAgendada());

        servico.sair();
        entrar("maria");
        servico.cancelarConsulta(consulta);
        servico.sair();

        entrar("diego");
        servico.atualizarPerfilMedico("Dr. Diego", Especialidade.CLINICA_GERAL,
                Set.of("Unimed", "Hapvida", "Bradesco", "SulAmérica"), new BigDecimal("180.00"));
        assertEquals(new BigDecimal("180.00"), ((Medico) servico.usuarioAtual()).getValorBase());
        assertFalse(servico.temConsultaAgendada());
    }

    @Test void medicoNaoPodeAlterarPlanosComConsultaAgendada() {
        long diego = idDo("diego");
        long consulta = agendarComo("maria", diego);

        entrar("diego");
        ErroClinica erro = assertThrows(ErroClinica.class,
                () -> servico.atualizarPerfilMedico("Dr. Diego", Especialidade.CLINICA_GERAL,
                        Set.of("Unimed", "Bradesco"), new BigDecimal("150.00")));
        assertEquals("Você tem consultas agendadas. Cancele-as antes de alterar os planos atendidos.",
                erro.getMessage());

        servico.sair();
        entrar("maria");
        servico.cancelarConsulta(consulta);
        servico.sair();

        entrar("diego");
        servico.atualizarPerfilMedico("Dr. Diego", Especialidade.CLINICA_GERAL,
                Set.of("Unimed", "Bradesco"), new BigDecimal("150.00"));
        assertEquals(Set.of("Unimed", "Bradesco"), ((Medico) servico.usuarioAtual()).getPlanos());
    }

    @Test void trocaDeEspecialidadeExigeNaoTerConsultasAgendadas() {
        long diego = idDo("diego");
        long consulta = agendarComo("maria", diego);
        Set<String> planosDoDiego = Set.of("Unimed", "Hapvida", "Bradesco", "SulAmérica");

        entrar("diego");
        ErroClinica erro = assertThrows(ErroClinica.class,
                () -> servico.atualizarPerfilMedico("Dr. Diego", Especialidade.PEDIATRIA,
                        planosDoDiego, new BigDecimal("150.00")));
        assertEquals("Você tem consultas agendadas. Cancele-as antes de trocar de especialidade.", erro.getMessage());

        servico.sair();
        entrar("maria");
        servico.cancelarConsulta(consulta);
        servico.sair();

        entrar("diego");
        servico.atualizarPerfilMedico("Dr. Diego", Especialidade.PEDIATRIA,
                planosDoDiego, new BigDecimal("150.00"));
        assertEquals(Especialidade.PEDIATRIA, ((Medico) servico.usuarioAtual()).getEspecialidade());
    }

    @Test void trocaDeSenhaExigeASenhaAtualEUmaNovaValida() {
        entrar("maria");
        assertThrows(ErroClinica.class, () -> servico.trocarSenha("errada", "novasenha"));
        assertThrows(ErroClinica.class, () -> servico.trocarSenha(null, "novasenha"));
        assertThrows(ErroClinica.class, () -> servico.trocarSenha("123456", "123"));
        servico.trocarSenha("123456", "novasenha");
        servico.trocarSenha("novasenha", "outrasenha"); 
        servico.sair();

        assertThrows(ErroClinica.class, () -> servico.entrar("maria", "123456"));
        assertThrows(ErroClinica.class, () -> servico.entrar("maria", "novasenha"));
        reiniciar();
        assertEquals("Maria Oliveira", servico.entrar("maria", "outrasenha").getNome());
    }

    

    @Test void persistenciaDeConsultasProntuariosAvaliacoesContasEPagamentos() {
        long medico = idDo("bruno");
        long id = agendarComo("joao", medico);
        entrar("bruno");
        servico.realizarConsulta(id, prontuario());
        servico.sair();
        entrar("joao");
        servico.avaliarConsulta(id, 4, "Muito bom");
        servico.pagarConta(servico.minhasContas().get(0).getId());
        servico.sair();

        reiniciar();
        entrar("joao");
        long joaoId = servico.usuarioAtual().getId();
        assertEquals(1, servico.prontuario(joaoId).size());
        DetalhesClinicos salvo = servico.prontuario(joaoId).get(0).getDetalhes();
        assertEquals("Virose", salvo.getDiagnostico());
        assertEquals("Febre e tosse", salvo.getSintomas());
        assertEquals("Hidratação e repouso", salvo.getTratamento());
        assertEquals("Analgésico", salvo.getMedicamentos());
        assertEquals("Hemograma", salvo.getExames());
        assertEquals("Retorno se persistir", salvo.getObservacoes());
        assertTrue(servico.minhasContas().get(0).isPaga());
        assertEquals(4.0, servico.mediaDoMedico(medico));
    }

    @Test void textosComAcentosBarrasEQuebrasDeLinhaSobrevivemAoBanco() {
        long medico = idDo("ana");
        long id = agendarComo("maria", medico);
        entrar("ana");
        servico.realizarConsulta(id, new DetalhesClinicos("Dor | forte\nem ação", "Cefaleia", "Repouso",
                "Dipirona 500mg | 6/6h", "", "Voltar em 7 dias — urgente!"));
        reiniciar();
        entrar("ana");
        DetalhesClinicos lido = servico.minhasConsultas().get(0).getDetalhes();
        assertEquals("Dor | forte\nem ação", lido.getSintomas());
        assertEquals("Dipirona 500mg | 6/6h", lido.getMedicamentos());
        assertEquals("Voltar em 7 dias — urgente!", lido.getObservacoes());
    }

    @Test void identificadoresNuncaSeRepetemEntreExecucoes() {
        long medico = idDo("ana");
        long primeira = agendarComo("maria", medico);
        reiniciar();
        long segunda = agendarComo("joao", medico);
        assertTrue(segunda > primeira);
    }

    

    @Test void senhasFicamProtegidasNoBanco() throws Exception {
        assertEquals(7, contar("SELECT COUNT(*) FROM usuarios"));
        assertEquals(0, contar("SELECT COUNT(*) FROM usuarios WHERE senha_hash LIKE '%123456%'"));
        assertEquals(7, contar("SELECT COUNT(*) FROM usuarios WHERE senha_hash LIKE '%:%'")); 
    }

    @Test void primeiraExecucaoCriaOsDadosDeExemploEOsReutilizaDepois() throws Exception {
        assertEquals(4, contar("SELECT COUNT(*) FROM medicos"));
        assertEquals(3, contar("SELECT COUNT(*) FROM pacientes"));
        reiniciar(); 
        assertEquals(7, contar("SELECT COUNT(*) FROM usuarios"));
        entrar("ana");
        assertEquals(4, servico.buscarMedicos("").size());

        BancoTest.limpar(banco);
        ClinicaService semExemplos = new ClinicaService(banco, false);
        assertThrows(ErroClinica.class, () -> semExemplos.entrar("maria", "123456"));
    }

    @Test void cancelarEPromoverFilaEhUmaTransacaoUnica() throws Exception {
        long pediatra = idDo("ana");
        long primeira = agendarComo("maria", pediatra);
        agendarComo("joao", pediatra);
        entrar("lara");
        servico.agendar(pediatra, dia);
        servico.sair();

        
        try (Statement comando = banco.conexao().createStatement()) {
            comando.execute("RENAME TABLE notificacoes TO notificacoes_fora");
        }
        entrar("maria");
        assertThrows(ErroClinica.class, () -> servico.cancelarConsulta(primeira));
        try (Statement comando = banco.conexao().createStatement()) {
            comando.execute("RENAME TABLE notificacoes_fora TO notificacoes");
        }

        
        assertEquals(EstadoConsulta.AGENDADA, servico.minhasConsultas().get(0).getEstado());
        assertEquals(0, contar("SELECT COUNT(*) FROM consultas WHERE estado = 'CANCELADA'"));
        assertEquals(1, contar("SELECT COUNT(*) FROM esperas"));
        assertEquals(2, contar("SELECT COUNT(*) FROM consultas"));

        servico.cancelarConsulta(primeira); 
        assertEquals(0, contar("SELECT COUNT(*) FROM esperas"));
        assertEquals(3, contar("SELECT COUNT(*) FROM consultas"));
        assertEquals(10, contar("SELECT COUNT(*) FROM notificacoes"));
    }

    @Test void dadosGravadosSobrevivemAReiniciarComOutraConexao() {
        long medico = idDo("bruno");
        long id = agendarComo("joao", medico);
        entrar("bruno");
        servico.realizarConsulta(id, prontuario());
        servico.sair();
        reiniciar();
        entrar("joao");
        assertEquals(EstadoConsulta.REALIZADA, servico.minhasConsultas().get(0).getEstado());
        assertEquals(1, servico.minhasContas().size());
    }

    @Test void duasReservasSimultaneasNaUltimaVagaNaoEstouramOLimite() throws Exception {
        long pediatra = idDo("ana");
        agendarComo("maria", pediatra); 

        ClinicaService servicoB = new ClinicaService(BancoTest.conectar(), false);
        servico.entrar("joao", "123456");
        servicoB.entrar("lara", "123456");

        CountDownLatch largada = new CountDownLatch(1);
        ExecutorService threads = Executors.newFixedThreadPool(2);
        Future<AgendamentoResult> joao = threads.submit(() -> { largada.await(); return servico.agendar(pediatra, dia); });
        Future<AgendamentoResult> lara = threads.submit(() -> { largada.await(); return servicoB.agendar(pediatra, dia); });
        largada.countDown();
        boolean joaoAgendou = joao.get().isAgendada();
        boolean laraAgendou = lara.get().isAgendada();
        threads.shutdown();
        servicoB.fechar();

        assertTrue(joaoAgendou ^ laraAgendou, "exatamente um deve ficar com a última vaga");
        assertEquals(2, contar("SELECT COUNT(*) FROM consultas WHERE estado <> 'CANCELADA'"));
        assertEquals(1, contar("SELECT COUNT(*) FROM esperas"));
    }

    @Test void nomeMuitoLongoEValorComCentavosDemaisSaoRejeitados() {
        String nomeGrande = "A".repeat(121);
        assertThrows(ErroClinica.class, () -> servico.cadastrarPaciente("pedro", nomeGrande, "123456", 20, "Unimed"));
        assertThrows(ErroClinica.class, () -> servico.cadastrarMedico("paulo", "Dr. Paulo", "123456",
                Especialidade.PEDIATRIA, Set.of("Unimed"), new BigDecimal("200.505")));
        servico.cadastrarMedico("paulo", "Dr. Paulo", "123456", Especialidade.PEDIATRIA,
                Set.of("Unimed"), new BigDecimal("200.500")); 
        entrar("paulo");
        assertEquals("200.50", ((Medico) servico.usuarioAtual()).getValorBase().toPlainString());
    }

    @Test void textosEmojisEAspasSobrevivemAoBanco() {
        long medico = idDo("ana");
        long id = agendarComo("maria", medico);
        entrar("ana");
        servico.realizarConsulta(id, new DetalhesClinicos("Dor 'forte' \"aguda\"; DROP TABLE usuarios;--\nlinha 2",
                "Cefaleia ação 😀", "", "", "", "Voltar em 7 dias — urgente!"));
        reiniciar();
        entrar("ana");
        DetalhesClinicos lido = servico.minhasConsultas().get(0).getDetalhes();
        assertEquals("Dor 'forte' \"aguda\"; DROP TABLE usuarios;--\nlinha 2", lido.getSintomas());
        assertEquals("Cefaleia ação 😀", lido.getDiagnostico());
        assertEquals("Voltar em 7 dias — urgente!", lido.getObservacoes());
        assertEquals(4, servico.buscarMedicos("").size()); 
    }
}
