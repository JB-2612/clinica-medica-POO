package br.uece.clinica.controller;

import br.uece.clinica.Main;
import br.uece.clinica.model.Especialidade;
import br.uece.clinica.model.Medico;
import br.uece.clinica.model.Paciente;
import br.uece.clinica.model.Usuario;
import br.uece.clinica.service.ClinicaService;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import java.util.LinkedHashSet;
import java.util.Set;


public class PerfilController {
    @FXML private Label login, tipo;
    @FXML private TextField nome, idade, valorBase;
    @FXML private CheckBox unimed, hapvida, bradesco, sulAmerica;
    @FXML private ComboBox<String> plano;
    @FXML private ComboBox<Especialidade> especialidade;
    @FXML private VBox camposPaciente, camposMedico;
    @FXML private PasswordField senhaAtual, novaSenha;
    private final ClinicaService servico = Main.getServico();

    @FXML
    private void initialize() {
        Usuario eu = servico.usuarioAtual();
        login.setText("@" + eu.getLogin());
        tipo.setText(eu.getTipo());
        nome.setText(eu.getNome());
        plano.getItems().addAll(ClinicaService.PLANOS);
        especialidade.getItems().addAll(Especialidade.values());

        boolean paciente = eu instanceof Paciente;
        camposPaciente.setVisible(paciente);
        camposPaciente.setManaged(paciente);
        camposMedico.setVisible(!paciente);
        camposMedico.setManaged(!paciente);

        if (paciente) {
            Paciente p = (Paciente) eu;
            idade.setText(String.valueOf(p.getIdade()));
            plano.setValue(p.getPlano());
        } else {
            carregarDadosMedico((Medico) eu);
        }
    }

    private void carregarDadosMedico(Medico medico) {
        nome.setText(medico.getNome());
        especialidade.setValue(medico.getEspecialidade());
        unimed.setSelected(medico.getPlanos().contains("Unimed"));
        hapvida.setSelected(medico.getPlanos().contains("Hapvida"));
        bradesco.setSelected(medico.getPlanos().contains("Bradesco"));
        sulAmerica.setSelected(medico.getPlanos().contains("SulAmérica"));
        valorBase.setText(medico.getValorBase().toPlainString());
        valorBase.setDisable(servico.temConsultaAgendada());
        valorBase.setPromptText(servico.temConsultaAgendada()
                ? "Valor bloqueado enquanto houver consulta agendada"
                : "");
        atualizarPlanosPermitidos();
    }

    @FXML
    private void atualizarPlanosPermitidos() {
        boolean dermatologia = especialidade.getValue() == Especialidade.DERMATOLOGIA;
        hapvida.setDisable(dermatologia);
        sulAmerica.setDisable(dermatologia);
        if (dermatologia) {
            hapvida.setSelected(false);
            sulAmerica.setSelected(false);
        }
    }

    private Set<String> planosSelecionados() {
        Set<String> planos = new LinkedHashSet<>();
        if (unimed.isSelected()) planos.add("Unimed");
        if (hapvida.isSelected()) planos.add("Hapvida");
        if (bradesco.isSelected()) planos.add("Bradesco");
        if (sulAmerica.isSelected()) planos.add("SulAmérica");
        return planos;
    }

    @FXML
    private void salvar() {
        try {
            if (servico.ehPaciente()) {
                servico.atualizarPerfilPaciente(nome.getText(), Formatador.lerIdade(idade.getText()), plano.getValue());
            } else {
                servico.atualizarPerfilMedico(nome.getText(), especialidade.getValue(), planosSelecionados(),
                        Formatador.lerValor(valorBase.getText()));
            }
            Mensagens.sucesso("Seu perfil foi atualizado.");
        } catch (RuntimeException erro) {
            Mensagens.erro(erro);
            if (servico.ehMedico()) carregarDadosMedico((Medico) servico.usuarioAtual());
        }
    }

    @FXML
    private void alterarSenha() {
        try {
            servico.trocarSenha(senhaAtual.getText(), novaSenha.getText());
            senhaAtual.clear();
            novaSenha.clear();
            Mensagens.sucesso("Senha alterada com sucesso.");
        } catch (RuntimeException erro) {
            Mensagens.erro(erro);
        }
    }
}
