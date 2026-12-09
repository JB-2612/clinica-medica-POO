package br.uece.clinica.controller;

import br.uece.clinica.Main;
import br.uece.clinica.model.Consulta;
import br.uece.clinica.model.EstadoConsulta;
import br.uece.clinica.model.Notificacao;
import br.uece.clinica.service.ClinicaService;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import java.util.ArrayList;
import java.util.List;

public class InicioController {
    @FXML private Label ola, introducao, resumoA, resumoB, resumoC;
    @FXML private ListView<String> proximas;

    @FXML
    private void initialize() {
        ClinicaService servico = Main.getServico();
        boolean medico = servico.ehMedico();
        String nome = servico.usuarioAtual().getNome().strip();
        ola.setText("Olá, " + nome);
        introducao.setText(medico ? "Acompanhe sua agenda e seus pacientes em um só lugar."
                                  : "Cuide da sua saúde com agendamentos simples e seguros.");

        int realizadas = 0;
        List<Consulta> agendadas = new ArrayList<>();
        for (Consulta c : servico.minhasConsultas()) {
            if (c.getEstado() == EstadoConsulta.AGENDADA) agendadas.add(c);
            if (c.getEstado() == EstadoConsulta.REALIZADA) realizadas++;
        }
        int naoLidas = 0;
        for (Notificacao n : servico.minhasNotificacoes()) {
            if (!n.isLida()) naoLidas++;
        }
        resumoA.setText(String.valueOf(agendadas.size()));
        resumoB.setText(String.valueOf(realizadas));
        resumoC.setText(String.valueOf(naoLidas));

        
        agendadas.sort((a, b) -> a.getData().compareTo(b.getData()));
        CartaoCell.aplicarEm(proximas);
        for (int i = 0; i < agendadas.size() && i < 8; i++) {
            Consulta c = agendadas.get(i);
            String quem = medico ? servico.nomePaciente(c.getPacienteId()) : servico.nomeMedico(c.getMedicoId());
            proximas.getItems().add(CartaoCell.texto(Formatador.data(c.getData()) + "  •  " + quem,
                    c.getEstado().name() + "  •  Consulta #" + c.getId()));
        }
    }
}
