package br.uece.clinica.controller;

import br.uece.clinica.Main;
import br.uece.clinica.service.ClinicaService;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;


public class PainelController {
    @FXML private StackPane area;
    @FXML private Label tituloPagina, nomePerfil, tipoPerfil;
    @FXML private Label seloNotificacoes, seloContas;
    @FXML private Button botaoBusca, botaoConsultas, botaoContas, botaoAgenda, botaoAvaliacoes;

    @FXML
    private void initialize() {
        ClinicaService servico = Main.getServico();
        boolean medico = servico.ehMedico();
        
        mostrar(botaoBusca, !medico);
        mostrar(botaoConsultas, !medico);
        mostrar(botaoContas, !medico);
        mostrar(botaoAgenda, medico);
        mostrar(botaoAvaliacoes, medico);
        nomePerfil.setText(servico.usuarioAtual().getNome());
        tipoPerfil.setText(medico ? "Médico(a)" : "Paciente");
        atualizarSeloNotificacoes();
        atualizarSeloContas();
        inicio();
    }

    public void atualizarSeloNotificacoes() {
        int quantidade = Main.getServico().contarNotificacoesNaoLidas();
        seloNotificacoes.setText(quantidade > 99 ? "99+" : String.valueOf(quantidade));
        seloNotificacoes.setVisible(quantidade > 0);
        seloNotificacoes.setManaged(quantidade > 0);
    }

    public void atualizarSeloContas() {
        if (Main.getServico().ehMedico()) {
            seloContas.setVisible(false);
            seloContas.setManaged(false);
            return;
        }
        int quantidade = Main.getServico().contarContasPendentes();
        seloContas.setText(quantidade > 99 ? "99+" : String.valueOf(quantidade));
        seloContas.setVisible(quantidade > 0);
        seloContas.setManaged(quantidade > 0);
    }

    private void mostrar(Button botao, boolean visivel) {
        botao.setVisible(visivel);
        botao.setManaged(visivel);
    }

    private void abrir(String tela, String titulo) {
        try {
            Node pagina = Main.carregarTela(tela);
            area.getChildren().clear();
            area.getChildren().add(pagina);
            tituloPagina.setText(titulo);
            nomePerfil.setText(Main.getServico().usuarioAtual().getNome());
        } catch (RuntimeException erro) {
            Mensagens.erro(erro);
        }
    }

    @FXML private void inicio() { abrir("inicio", "Visão geral"); }
    @FXML private void busca() { abrir("busca", "Buscar médicos"); }
    @FXML private void consultas() { abrir("consultas", "Minhas consultas"); }
    @FXML private void agenda() { abrir("agenda", "Agenda médica"); }
    @FXML private void prontuarios() { abrir("prontuarios", "Prontuários"); }
    @FXML private void contas() {
        abrir("contas", "Minhas contas");
        atualizarSeloContas();
    }
    @FXML private void avaliacoes() { abrir("avaliacoes", "Minhas avaliações"); }
    @FXML private void notificacoes() {
        abrir("notificacoes", "Notificações");
        atualizarSeloNotificacoes();
    }
    @FXML private void estatisticas() { abrir("estatisticas", "Estatísticas"); }
    @FXML private void perfil() { abrir("perfil", "Meu perfil"); }
    @FXML private void sair() { Main.sair(); }
}
