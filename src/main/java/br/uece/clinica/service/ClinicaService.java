package br.uece.clinica.service;

import br.uece.clinica.model.*;
import br.uece.clinica.policy.RegraFactory;
import br.uece.clinica.policy.EspecialidadePolicy;
import br.uece.clinica.repository.*;
import br.uece.clinica.util.Senhas;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;





public class ClinicaService {
    public static final List<String> PLANOS =
            List.of(Paciente.SEM_PLANO, "Unimed", "Hapvida", "Bradesco", "SulAmérica");

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private final BancoDados banco;
    private final UsuarioRepository usuarios;
    private final ConsultaRepository consultas;
    private final EsperaRepository esperas;
    private final AvaliacaoRepository avaliacoes;
    private final ContaRepository contas;
    private final NotificacaoRepository notificacoes;
    private long usuarioLogadoId = 0; 

    public ClinicaService(BancoDados banco) {
        this(banco, true);
    }

    public ClinicaService(BancoDados banco, boolean criarExemplos) {
        this.banco = banco;
        this.usuarios = new UsuarioRepository(banco);
        this.consultas = new ConsultaRepository(banco);
        this.esperas = new EsperaRepository(banco);
        this.avaliacoes = new AvaliacaoRepository(banco);
        this.contas = new ContaRepository(banco);
        this.notificacoes = new NotificacaoRepository(banco);
        if (criarExemplos && usuarios.contar() == 0) criarDadosExemplo();
    }

    public void fechar() {
        banco.fechar();
    }

    
    private void criarDadosExemplo() {
        banco.iniciar();
        try {
            inserirMedico("ana", "Dra. Ana Lima", Especialidade.PEDIATRIA,
                    Set.of("Unimed", "Hapvida", "Bradesco"), "180.00");
            inserirMedico("bruno", "Dr. Bruno Costa", Especialidade.CARDIOLOGIA,
                    Set.of("Unimed", "SulAmérica", "Bradesco"), "220.00");
            inserirMedico("carla", "Dra. Carla Martins", Especialidade.DERMATOLOGIA,
                    Set.of("Unimed", "Bradesco"), "200.00");
            inserirMedico("diego", "Dr. Diego Rocha", Especialidade.CLINICA_GERAL,
                    Set.of("Unimed", "Hapvida", "Bradesco", "SulAmérica"), "150.00");
            inserirPaciente("maria", "Maria Oliveira", 24, "Unimed");
            inserirPaciente("joao", "João Silva", 34, Paciente.SEM_PLANO);
            inserirPaciente("lara", "Lara Souza", 20, "Hapvida");
            banco.confirmar();
        } catch (RuntimeException erro) {
            banco.desfazer();
            throw erro;
        }
    }

    private void inserirMedico(String login, String nome, Especialidade especialidade, Set<String> planos, String valor) {
        usuarios.inserirMedico(login, nome, Senhas.criarHash("123456"), especialidade, planos, new BigDecimal(valor));
    }

    private void inserirPaciente(String login, String nome, int idade, String plano) {
        usuarios.inserirPaciente(login, nome, Senhas.criarHash("123456"), idade, plano);
    }

    

    public Usuario entrar(String login, String senha) {
        String loginDigitado = exigir(login, "Login");
        Usuario usuario = usuarios.buscarPorLogin(loginDigitado);
        if (usuario == null || !Senhas.conferir(senha == null ? "" : senha, usuario.getSenhaHash()))
            throw new ErroClinica("Login ou senha inválidos.");
        usuarioLogadoId = usuario.getId();
        return usuario;
    }

    public void sair() {
        usuarioLogadoId = 0;
    }

    public Usuario usuarioAtual() {
        return exigirUsuario();
    }

    public boolean ehMedico() {
        return exigirUsuario() instanceof Medico;
    }

    public boolean ehPaciente() {
        return exigirUsuario() instanceof Paciente;
    }

    

    public Paciente cadastrarPaciente(String login, String nome, String senha, int idade, String plano) {
        validarIdentidade(login, nome, senha);
        validarIdade(idade);
        validarPlano(plano);
        String loginLimpo = login.trim().toLowerCase(Locale.ROOT);
        conferirLoginLivre(loginLimpo);
        String hash = Senhas.criarHash(senha);

        banco.iniciar();
        try {
            long id = usuarios.inserirPaciente(loginLimpo, nome.trim(), hash, idade, plano);
            banco.confirmar();
            return usuarios.buscarPaciente(id);
        } catch (RuntimeException erro) {
            banco.desfazer();
            throw erro;
        }
    }

    public Medico cadastrarMedico(String login, String nome, String senha, Especialidade especialidade,
                                  Set<String> planos, BigDecimal valorBase) {
        validarIdentidade(login, nome, senha);
        validarMedico(especialidade, planos, valorBase);
        String loginLimpo = login.trim().toLowerCase(Locale.ROOT);
        conferirLoginLivre(loginLimpo);
        String hash = Senhas.criarHash(senha);

        banco.iniciar();
        try {
            long id = usuarios.inserirMedico(loginLimpo, nome.trim(), hash, especialidade, planos, valorBase);
            banco.confirmar();
            return usuarios.buscarMedico(id);
        } catch (RuntimeException erro) {
            banco.desfazer();
            throw erro;
        }
    }

    public void atualizarPerfilPaciente(String nome, int idade, String plano) {
        Paciente paciente = exigirPaciente();
        String novoNome = validarNomePerfil(nome);
        validarIdade(idade);
        validarPlano(plano);
        if (!paciente.getPlano().equalsIgnoreCase(plano) && temReservaAtiva(paciente))
            throw new ErroClinica("Você tem consulta agendada ou está em lista de espera. Cancele-as antes de trocar de plano de saúde.");

        paciente.setNome(novoNome);
        paciente.setIdade(idade);
        paciente.setPlano(plano);
        banco.iniciar();
        try {
            usuarios.atualizarPaciente(paciente);
            banco.confirmar();
        } catch (RuntimeException erro) {
            banco.desfazer();
            throw erro;
        }
    }

    public void atualizarPerfilMedico(String nome, Set<String> planos, BigDecimal valorBase) {
        Medico medico = exigirMedico();
        atualizarPerfilMedico(nome, medico.getEspecialidade(), planos, valorBase);
    }

    public void atualizarPerfilMedico(String nome, Especialidade especialidade,
                                      Set<String> planos, BigDecimal valorBase) {
        Medico medico = exigirMedico();
        String novoNome = validarNomePerfil(nome);
        validarMedico(especialidade, planos, valorBase);
        if (!medico.getPlanos().equals(planos) && temConsultaAgendada(medico))
            throw new ErroClinica("Você tem consultas agendadas. Cancele-as antes de alterar os planos atendidos.");
        if (especialidade != medico.getEspecialidade() && temConsultaAgendada(medico))
            throw new ErroClinica("Você tem consultas agendadas. Cancele-as antes de trocar de especialidade.");
        if (valorBase.compareTo(medico.getValorBase()) != 0 && temConsultaAgendada(medico))
            throw new ErroClinica("Você tem consultas agendadas. Cancele-as antes de reajustar o valor da consulta.");

        medico.setNome(novoNome);
        medico.setEspecialidade(especialidade);
        medico.setPlanos(planos);
        medico.setValorBase(valorBase);
        banco.iniciar();
        try {
            usuarios.atualizarMedico(medico);
            banco.confirmar();
        } catch (RuntimeException erro) {
            banco.desfazer();
            throw erro;
        }
    }

    public void atualizarPerfilMedico(String nome, Set<String> planos,
                                      BigDecimal valorBase, Especialidade especialidade) {
        atualizarPerfilMedico(nome, especialidade, planos, valorBase);
    }

    public void trocarSenha(String senhaAtual, String novaSenha) {
        Usuario logado = exigirUsuario();
        if (senhaAtual == null || !Senhas.conferir(senhaAtual, logado.getSenhaHash()))
            throw new ErroClinica("Senha atual incorreta.");
        if (novaSenha == null || novaSenha.length() < 6)
            throw new ErroClinica("A nova senha deve ter pelo menos 6 caracteres.");
        usuarios.atualizarSenha(logado.getId(), Senhas.criarHash(novaSenha));
    }

    

    
    public List<Medico> buscarMedicos(String pesquisa) {
        Usuario ator = exigirUsuario();
        String termo = normalizar(pesquisa == null ? "" : pesquisa);

        List<Medico> resultado = new ArrayList<>();
        for (Medico medico : usuarios.listarMedicos()) {
            boolean combina = normalizar(medico.getNome()).contains(termo)
                    || normalizar(medico.getEspecialidade().getNome()).contains(termo);
            boolean atende = true;
            if (ator instanceof Paciente) atende = atendePlano(medico, (Paciente) ator);
            if (combina && atende) resultado.add(medico);
        }
        return resultado; 
    }

    public Medico buscarMedico(long id) {
        exigirUsuario();
        Medico medico = usuarios.buscarMedico(id);
        if (medico == null) throw new ErroClinica("Médico não encontrado.");
        return medico;
    }

    public Paciente buscarPaciente(long id) {
        Usuario ator = exigirUsuario();
        if (!podeVerPaciente(ator, id))
            throw new ErroClinica("Você não tem permissão para visualizar este paciente.");
        Paciente paciente = usuarios.buscarPaciente(id);
        if (paciente == null) throw new ErroClinica("Paciente não encontrado.");
        return paciente;
    }

    public String nomeMedico(long id) {
        exigirUsuario();
        Medico medico = usuarios.buscarMedico(id);
        return medico == null ? "Desconhecido" : medico.getNome();
    }

    
    public String nomePaciente(long id) {
        Usuario ator = exigirUsuario();
        if (!podeVerPaciente(ator, id)) return "Paciente";
        Paciente paciente = usuarios.buscarPaciente(id);
        return paciente == null ? "Paciente" : paciente.getNome();
    }

    public int limiteDiario(Medico medico) {
        return regraDe(medico).limiteDiario();
    }

    public BigDecimal precoParticular(Medico medico) {
        return regraDe(medico).precoParticular(medico.getValorBase());
    }

    public double mediaDoMedico(long medicoId) {
        exigirUsuario();
        return calcularMedia(avaliacoes.listarDoMedico(medicoId));
    }

    public List<Avaliacao> avaliacoesDoMedico(long medicoId) {
        exigirUsuario();
        return avaliacoes.listarDoMedico(medicoId);
    }

    

    public AgendamentoResult agendar(long medicoId, LocalDate data) {
        Paciente paciente = exigirPaciente();
        if (data == null || data.isBefore(LocalDate.now()))
            throw new ErroClinica("Selecione uma data de hoje em diante.");
        Medico medico = usuarios.buscarMedico(medicoId);
        if (medico == null) throw new ErroClinica("Médico não encontrado.");
        if (!atendePlano(medico, paciente))
            throw new ErroClinica("Este médico não atende ao seu plano de saúde.");

        banco.iniciar();
        try {
            usuarios.bloquearMedico(medicoId); 

            
            if (consultas.existeAtiva(medicoId, paciente.getId(), data)
                    || esperas.existe(medicoId, paciente.getId(), data))
                throw new ErroClinica("Você já tem uma consulta ou inscrição na espera deste médico nesta data.");

            AgendamentoResult resultado;
            if (consultas.contarOcupadas(medicoId, data) >= limiteDiario(medico)) {
                
                esperas.inserir(medicoId, paciente.getId(), data);
                int posicao = esperas.contar(medicoId, data);
                notificacoes.inserir(paciente.getId(),
                        "Você entrou na lista de espera de " + medico.getNome() + " para "
                                + FORMATO_DATA.format(data) + " (posição " + posicao + ").",
                        LocalDateTime.now());
                notificacoes.inserir(medicoId,
                        paciente.getNome() + " entrou na lista de espera para "
                                + FORMATO_DATA.format(data) + " (posição " + posicao + ").",
                        LocalDateTime.now());
                resultado = new AgendamentoResult(false,
                        "Agenda lotada. Você entrou na lista de espera (posição " + posicao + ").");
            } else {
                consultas.inserir(medicoId, paciente.getId(), data);
                notificacoes.inserir(medicoId,
                        "Nova consulta agendada com " + paciente.getNome() + " para "
                                + FORMATO_DATA.format(data) + ".",
                        LocalDateTime.now());
                notificacoes.inserir(paciente.getId(),
                        "Consulta agendada com " + medico.getNome() + " para "
                                + FORMATO_DATA.format(data) + ".",
                        LocalDateTime.now());
                resultado = new AgendamentoResult(true, "Consulta agendada para " + FORMATO_DATA.format(data) + "!");
            }
            banco.confirmar();
            return resultado;
        } catch (RuntimeException erro) {
            banco.desfazer();
            throw erro;
        }
    }

    
    public List<Consulta> minhasConsultas() {
        Usuario ator = exigirUsuario();
        if (ator instanceof Medico) return consultas.listarDoMedico(ator.getId());
        return consultas.listarDoPaciente(ator.getId());
    }

    public List<Espera> minhasEsperas() {
        Paciente paciente = exigirPaciente();
        return esperas.listarDoPaciente(paciente.getId());
    }

    public void sairDaEspera(long esperaId) {
        Paciente paciente = exigirPaciente();
        Espera espera = esperas.buscar(esperaId);
        if (espera == null || espera.getPacienteId() != paciente.getId())
            throw new ErroClinica("Inscrição não encontrada.");
        banco.iniciar();
        try {
            esperas.remover(esperaId);
            notificacoes.inserir(paciente.getId(),
                    "Você saiu da lista de espera para " + FORMATO_DATA.format(espera.getData()) + ".",
                    LocalDateTime.now());
            notificacoes.inserir(espera.getMedicoId(),
                    paciente.getNome() + " saiu da lista de espera para "
                            + FORMATO_DATA.format(espera.getData()) + ".",
                    LocalDateTime.now());
            banco.confirmar();
        } catch (RuntimeException erro) {
            banco.desfazer();
            throw erro;
        }
    }

    
    public void cancelarConsulta(long consultaId) {
        Usuario ator = exigirUsuario();
        Consulta consulta = consultas.buscar(consultaId);
        if (consulta == null) throw new ErroClinica("Consulta inexistente.");
        boolean medicoDaConsulta = ator instanceof Medico && consulta.getMedicoId() == ator.getId();
        boolean pacienteDaConsulta = ator instanceof Paciente && consulta.getPacienteId() == ator.getId();
        if (!medicoDaConsulta && !pacienteDaConsulta)
            throw new ErroClinica("Você não pode cancelar esta consulta.");

        banco.iniciar();
        try {
            usuarios.bloquearMedico(consulta.getMedicoId());
            consulta = consultas.buscar(consultaId); 
            if (consulta.getEstado() != EstadoConsulta.AGENDADA)
                throw new ErroClinica("Apenas consultas agendadas podem ser canceladas.");

            consulta.cancelar();
            consultas.atualizar(consulta);
            Paciente pacienteCancelamento = usuarios.buscarPaciente(consulta.getPacienteId());
            Medico medicoCancelamento = usuarios.buscarMedico(consulta.getMedicoId());
            notificacoes.inserir(consulta.getMedicoId(),
                    "A consulta com " + pacienteCancelamento.getNome() + " em "
                            + FORMATO_DATA.format(consulta.getData()) + " foi cancelada.",
                    LocalDateTime.now());
            notificacoes.inserir(pacienteCancelamento.getId(),
                    "Sua consulta com " + medicoCancelamento.getNome() + " em "
                            + FORMATO_DATA.format(consulta.getData()) + " foi cancelada.",
                    LocalDateTime.now());

            Espera primeira = esperas.primeira(consulta.getMedicoId(), consulta.getData());
            if (primeira != null) {
                esperas.remover(primeira.getId());
                consultas.inserir(primeira.getMedicoId(), primeira.getPacienteId(), primeira.getData());
                Medico medico = usuarios.buscarMedico(primeira.getMedicoId());
                String mensagem = "Sua vaga na lista de espera foi confirmada com " + medico.getNome()
                        + " para " + FORMATO_DATA.format(primeira.getData()) + ".";
                notificacoes.inserir(primeira.getPacienteId(), mensagem, LocalDateTime.now());
                notificacoes.inserir(primeira.getMedicoId(),
                        "A vaga da lista de espera de " + usuarios.buscarPaciente(primeira.getPacienteId()).getNome()
                                + " foi confirmada para " + FORMATO_DATA.format(primeira.getData()) + ".",
                        LocalDateTime.now());
            }
            banco.confirmar();
        } catch (RuntimeException erro) {
            banco.desfazer();
            throw erro;
        }
    }

    

    
    public void realizarConsulta(long consultaId, DetalhesClinicos detalhes) {
        Medico medico = exigirMedico();
        Consulta consulta = consultas.buscar(consultaId);
        if (consulta == null || consulta.getMedicoId() != medico.getId())
            throw new ErroClinica("Consulta não encontrada na sua agenda.");
        if (detalhes == null) throw new ErroClinica("Informe os sintomas e o diagnóstico.");
        exigir(detalhes.getSintomas(), "Sintomas");
        exigir(detalhes.getDiagnostico(), "Diagnóstico");

        banco.iniciar();
        try {
            usuarios.bloquearMedico(medico.getId());
            consulta = consultas.buscar(consultaId); 
            if (consulta.getEstado() != EstadoConsulta.AGENDADA)
                throw new ErroClinica("Apenas consultas agendadas podem ser realizadas.");

            Paciente paciente = usuarios.buscarPaciente(consulta.getPacienteId());
            BigDecimal valor = BigDecimal.ZERO;
            if (!paciente.temPlano()) valor = precoParticular(medico);

            consulta.realizar(detalhes, valor);
            consultas.atualizar(consulta);
            if (!paciente.temPlano()) contas.inserir(paciente.getId(), consultaId, valor);
            notificacoes.inserir(paciente.getId(),
                    "Sua consulta com " + medico.getNome() + " em "
                            + FORMATO_DATA.format(consulta.getData()) + " foi realizada.",
                    LocalDateTime.now());
            banco.confirmar();
        } catch (RuntimeException erro) {
            banco.desfazer();
            throw erro;
        }
    }

    
    public List<Paciente> pacientesAutorizados() {
        Medico medico = exigirMedico();
        return usuarios.listarPacientesAutorizados(medico.getId());
    }

    
    public List<Consulta> prontuario(long pacienteId) {
        Usuario ator = exigirUsuario();
        if (!podeVerPaciente(ator, pacienteId))
            throw new ErroClinica("Acesso ao prontuário não autorizado.");
        return consultas.listarRealizadasDoPaciente(pacienteId);
    }

    

    public void avaliarConsulta(long consultaId, int estrelas, String comentario) {
        Paciente paciente = exigirPaciente();
        if (estrelas < 1 || estrelas > 5) throw new ErroClinica("A nota deve ser de 1 a 5 estrelas.");
        String texto = exigir(comentario, "Avaliação");
        Consulta consulta = consultas.buscar(consultaId);
        if (consulta == null || consulta.getPacienteId() != paciente.getId())
            throw new ErroClinica("Consulta não encontrada para este paciente.");
        if (consulta.getEstado() != EstadoConsulta.REALIZADA)
            throw new ErroClinica("Apenas consultas realizadas podem ser avaliadas.");
        if (avaliacoes.existeDaConsulta(consultaId)) throw new ErroClinica("Esta consulta já recebeu uma avaliação.");

        avaliacoes.inserir(consultaId, estrelas, texto, LocalDateTime.now());
        Medico medico = usuarios.buscarMedico(consulta.getMedicoId());
        notificacoes.inserir(medico.getId(),
                paciente.getNome() + " enviou uma avaliação de " + estrelas + " estrela"
                        + (estrelas == 1 ? "" : "s") + " para sua consulta.",
                LocalDateTime.now());
    }

    public boolean temAvaliacao(long consultaId) {
        exigirUsuario();
        return avaliacoes.existeDaConsulta(consultaId);
    }

    

    public List<Conta> minhasContas() {
        Paciente paciente = exigirPaciente();
        return contas.listarDoPaciente(paciente.getId());
    }

    public void pagarConta(long contaId) {
        Paciente paciente = exigirPaciente();
        Conta conta = contas.buscar(contaId);
        if (conta == null || conta.getPacienteId() != paciente.getId())
            throw new ErroClinica("Conta não encontrada.");
        if (conta.isPaga()) throw new ErroClinica("Esta conta já está paga.");

        banco.iniciar();
        try {
            conta.pagar();
            contas.atualizar(conta);
            notificacoes.inserir(paciente.getId(),
                    "Pagamento da consulta particular realizado no valor de R$ "
                            + conta.getValor().toPlainString() + ".",
                    LocalDateTime.now());
            banco.confirmar();
        } catch (RuntimeException erro) {
            banco.desfazer();
            throw erro;
        }
    }

    public int contarContasPendentes() {
        Paciente paciente = exigirPaciente();
        int quantidade = 0;
        for (Conta conta : contas.listarDoPaciente(paciente.getId())) {
            if (!conta.isPaga()) quantidade++;
        }
        return quantidade;
    }

    

    public List<Notificacao> minhasNotificacoes() {
        Usuario ator = exigirUsuario();
        return notificacoes.listarDoUsuario(ator.getId());
    }

    public int contarNotificacoesNaoLidas() {
        int quantidade = 0;
        for (Notificacao notificacao : minhasNotificacoes()) {
            if (!notificacao.isLida()) quantidade++;
        }
        return quantidade;
    }

    public boolean temConsultaAgendada() {
        Medico medico = exigirMedico();
        return temConsultaAgendada(medico);
    }

    public void marcarComoLida(long notificacaoId) {
        Usuario ator = exigirUsuario();
        Notificacao notificacao = notificacoes.buscar(notificacaoId);
        if (notificacao == null || notificacao.getUsuarioId() != ator.getId())
            throw new ErroClinica("Notificação não encontrada.");

        notificacao.marcarComoLida();
        notificacoes.atualizar(notificacao);
    }

    

    public Estatisticas estatisticas() {
        exigirUsuario();
        List<Medico> medicos = usuarios.listarMedicos();

        
        long realizadas = consultas.contarRealizadas();
        double mediaGeral = avaliacoes.mediaGeral();

        
        String melhorMedico = "Ainda sem avaliações";
        Medico melhor = null;
        double melhorMedia = 0;
        for (Medico m : medicos) {
            List<Avaliacao> lista = avaliacoes.listarDoMedico(m.getId());
            if (lista.isEmpty()) continue;
            double media = calcularMedia(lista);
            if (melhor == null || media > melhorMedia
                    || (media == melhorMedia && m.getNome().compareTo(melhor.getNome()) < 0)) {
                melhor = m;
                melhorMedia = media;
            }
        }
        if (melhor != null) {
            melhorMedico = melhor.getNome() + " (" + String.format(PT_BR, "%.1f", melhorMedia) + " ★)";
        }

        
        long[] porEspecialidade = consultas.contarPorEspecialidade();
        String maisProcurada = "Ainda sem consultas";
        Especialidade maior = null;
        for (Especialidade e : Especialidade.values()) {
            long quantidade = porEspecialidade[e.ordinal()];
            if (quantidade == 0) continue;
            if (maior == null || quantidade > porEspecialidade[maior.ordinal()]
                    || (quantidade == porEspecialidade[maior.ordinal()]
                        && e.getNome().compareTo(maior.getNome()) < 0)) {
                maior = e;
            }
        }
        if (maior != null) {
            maisProcurada = maior.getNome() + " (" + porEspecialidade[maior.ordinal()] + ")";
        }

        
        List<ContagemMedico> porMedico = new ArrayList<>();
        for (Medico m : medicos) {
            porMedico.add(new ContagemMedico(m.getNome(), consultas.contarRealizadasDoMedico(m.getId())));
        }
        porMedico.sort((a, b) -> {
            int porQuantidade = Long.compare(b.getQuantidade(), a.getQuantidade());
            if (porQuantidade != 0) return porQuantidade;
            return a.getNome().compareTo(b.getNome());
        });

        return new Estatisticas(melhorMedico, maisProcurada, realizadas, mediaGeral, porMedico);
    }

    

    private EspecialidadePolicy regraDe(Medico medico) {
        return RegraFactory.paraEspecialidade(medico.getEspecialidade());
    }

    private boolean temReservaAtiva(Paciente paciente) {
        for (Consulta consulta : consultas.listarDoPaciente(paciente.getId())) {
            if (consulta.getEstado() == EstadoConsulta.AGENDADA) return true;
        }
        return !esperas.listarDoPaciente(paciente.getId()).isEmpty();
    }

    private boolean temConsultaAgendada(Medico medico) {
        for (Consulta consulta : consultas.listarDoMedico(medico.getId())) {
            if (consulta.getEstado() == EstadoConsulta.AGENDADA) return true;
        }
        return false;
    }

    
    private boolean atendePlano(Medico medico, Paciente paciente) {
        if (!paciente.temPlano()) return true;
        boolean medicoAceita = false;
        for (String plano : medico.getPlanos()) {
            if (plano.equalsIgnoreCase(paciente.getPlano())) medicoAceita = true;
        }
        return medicoAceita && regraDe(medico).aceitaPlano(paciente.getPlano());
    }

    private static double calcularMedia(List<Avaliacao> lista) {
        if (lista.isEmpty()) return 0;
        int soma = 0;
        for (Avaliacao a : lista) soma += a.getEstrelas();
        return (double) soma / lista.size();
    }

    private boolean podeVerPaciente(Usuario ator, long pacienteId) {
        if (ator instanceof Paciente) return ator.getId() == pacienteId;
        if (ator instanceof Medico) return consultas.medicoAutorizado(ator.getId(), pacienteId);
        return false;
    }

    

    private Usuario exigirUsuario() {
        if (usuarioLogadoId == 0) throw new ErroClinica("Faça login para continuar.");
        Usuario usuario = usuarios.buscarPorId(usuarioLogadoId);
        if (usuario == null) throw new ErroClinica("Usuário não encontrado.");
        return usuario;
    }

    private Paciente exigirPaciente() {
        Usuario usuario = exigirUsuario();
        if (!(usuario instanceof Paciente)) throw new ErroClinica("Operação permitida apenas para pacientes.");
        return (Paciente) usuario;
    }

    private Medico exigirMedico() {
        Usuario usuario = exigirUsuario();
        if (!(usuario instanceof Medico)) throw new ErroClinica("Operação permitida apenas para médicos.");
        return (Medico) usuario;
    }

    private void conferirLoginLivre(String login) {
        if (usuarios.buscarPorLogin(login) != null) throw new ErroClinica("Este login já está em uso.");
    }

    

    private static String exigir(String valor, String rotulo) {
        if (valor == null || valor.isBlank()) throw new ErroClinica(rotulo + " é obrigatório(a).");
        return valor.trim();
    }

    private static void validarIdentidade(String login, String nome, String senha) {
        String loginLimpo = exigir(login, "Login");
        if (!loginLimpo.matches("[A-Za-z0-9._-]{3,32}"))
            throw new ErroClinica("Login: use de 3 a 32 letras, números, ponto, traço ou sublinhado.");
        String nomeLimpo = exigir(nome, "Nome");
        if (nomeLimpo.length() < 2) throw new ErroClinica("Nome muito curto.");
        if (nomeLimpo.length() > 120) throw new ErroClinica("Nome muito longo (máximo de 120 caracteres).");
        if (senha == null || senha.length() < 6)
            throw new ErroClinica("Senha: informe pelo menos 6 caracteres.");
    }

    private static String validarNomePerfil(String nome) {
        String limpo = exigir(nome, "Nome");
        if (limpo.length() < 2) throw new ErroClinica("O nome precisa ter pelo menos 2 caracteres.");
        if (limpo.length() > 120) throw new ErroClinica("Nome muito longo (máximo de 120 caracteres).");
        return limpo;
    }

    private static void validarIdade(int idade) {
        if (idade < 0 || idade > 120) throw new ErroClinica("Idade inválida (0 a 120).");
    }

    private static void validarPlano(String plano) {
        if (plano == null || !PLANOS.contains(plano))
            throw new ErroClinica("Selecione um plano de saúde válido.");
    }

    private static void validarMedico(Especialidade especialidade, Set<String> planos, BigDecimal valorBase) {
        if (especialidade == null) throw new ErroClinica("Selecione a especialidade.");
        String erroPlanos = "Informe planos de saúde válidos, separados por vírgula.";
        if (planos == null || planos.isEmpty()) throw new ErroClinica("Selecione pelo menos um plano de saúde atendido.");
        for (String plano : planos) {
            if (plano == null || !PLANOS.contains(plano) || plano.equals(Paciente.SEM_PLANO))
                throw new ErroClinica(erroPlanos);
        }
        if (valorBase == null || valorBase.signum() <= 0 || valorBase.compareTo(new BigDecimal("100000")) > 0)
            throw new ErroClinica("O valor da consulta deve ser maior que zero.");
        if (valorBase.stripTrailingZeros().scale() > 2) 
            throw new ErroClinica("O valor da consulta deve ter no máximo 2 casas decimais.");
    }

    
    private static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).trim();
    }
}
