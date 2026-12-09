








CREATE TABLE IF NOT EXISTS planos (
    nome VARCHAR(20) NOT NULL PRIMARY KEY
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO planos (nome) VALUES ('Não tenho'), ('Unimed'), ('Hapvida'), ('Bradesco'), ('SulAmérica');



CREATE TABLE IF NOT EXISTS usuarios (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    login      VARCHAR(32)  NOT NULL,
    nome       VARCHAR(120) NOT NULL,
    senha_hash VARCHAR(200) NOT NULL,
    tipo       ENUM('MEDICO', 'PACIENTE') NOT NULL,
    CONSTRAINT uq_usuarios_login UNIQUE (login)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS medicos (
    id            BIGINT        NOT NULL PRIMARY KEY,
    especialidade ENUM('CLINICA_GERAL', 'PEDIATRIA', 'CARDIOLOGIA', 'DERMATOLOGIA') NOT NULL,
    valor_base    DECIMAL(10,2) NOT NULL,
    CONSTRAINT fk_medicos_usuario FOREIGN KEY (id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT ck_medicos_valor CHECK (valor_base > 0 AND valor_base <= 100000)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


CREATE TABLE IF NOT EXISTS medico_planos (
    medico_id BIGINT      NOT NULL,
    plano     VARCHAR(20) NOT NULL,
    PRIMARY KEY (medico_id, plano),
    CONSTRAINT fk_medico_planos_medico FOREIGN KEY (medico_id) REFERENCES medicos (id) ON DELETE CASCADE,
    CONSTRAINT fk_medico_planos_plano  FOREIGN KEY (plano) REFERENCES planos (nome)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS pacientes (
    id     BIGINT           NOT NULL PRIMARY KEY,
    idade  TINYINT UNSIGNED NOT NULL,
    plano  VARCHAR(20)      NOT NULL,
    CONSTRAINT fk_pacientes_usuario FOREIGN KEY (id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT fk_pacientes_plano   FOREIGN KEY (plano) REFERENCES planos (nome),
    CONSTRAINT ck_pacientes_idade   CHECK (idade <= 120)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


CREATE TABLE IF NOT EXISTS consultas (
    id            BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    medico_id     BIGINT        NOT NULL,
    paciente_id   BIGINT        NOT NULL,
    data          DATE          NOT NULL,
    estado        ENUM('AGENDADA', 'CANCELADA', 'REALIZADA') NOT NULL,
    sintomas      TEXT          NOT NULL,
    diagnostico   TEXT          NOT NULL,
    tratamento    TEXT          NOT NULL,
    medicamentos  TEXT          NOT NULL,
    exames        TEXT          NOT NULL,
    observacoes   TEXT          NOT NULL,
    valor_cobrado DECIMAL(10,2) NOT NULL,
    CONSTRAINT fk_consultas_medico   FOREIGN KEY (medico_id)   REFERENCES medicos (id),
    CONSTRAINT fk_consultas_paciente FOREIGN KEY (paciente_id) REFERENCES pacientes (id),
    CONSTRAINT ck_consultas_valor    CHECK (valor_cobrado >= 0),
    INDEX idx_consultas_medico_data (medico_id, data),
    INDEX idx_consultas_paciente (paciente_id, data)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;



CREATE TABLE IF NOT EXISTS esperas (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    medico_id   BIGINT NOT NULL,
    paciente_id BIGINT NOT NULL,
    data        DATE   NOT NULL,
    CONSTRAINT uq_esperas_inscricao UNIQUE (medico_id, paciente_id, data),
    CONSTRAINT fk_esperas_medico   FOREIGN KEY (medico_id)   REFERENCES medicos (id),
    CONSTRAINT fk_esperas_paciente FOREIGN KEY (paciente_id) REFERENCES pacientes (id),
    INDEX idx_esperas_medico_data (medico_id, data, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


CREATE TABLE IF NOT EXISTS avaliacoes (
    id          BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    consulta_id BIGINT      NOT NULL,
    estrelas    TINYINT     NOT NULL,
    texto       TEXT        NOT NULL,
    criada_em   DATETIME(6) NOT NULL,
    CONSTRAINT uq_avaliacoes_consulta UNIQUE (consulta_id),
    CONSTRAINT fk_avaliacoes_consulta FOREIGN KEY (consulta_id) REFERENCES consultas (id),
    CONSTRAINT ck_avaliacoes_estrelas CHECK (estrelas BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


CREATE TABLE IF NOT EXISTS contas (
    id          BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    paciente_id BIGINT        NOT NULL,
    consulta_id BIGINT        NOT NULL,
    valor       DECIMAL(10,2) NOT NULL,
    paga        BOOLEAN       NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_contas_consulta FOREIGN KEY (consulta_id) REFERENCES consultas (id),
    CONSTRAINT fk_contas_paciente FOREIGN KEY (paciente_id) REFERENCES pacientes (id),
    CONSTRAINT ck_contas_valor    CHECK (valor >= 0),
    UNIQUE KEY uq_contas_uma_por_consulta (consulta_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS notificacoes (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT       NOT NULL,
    mensagem   VARCHAR(255) NOT NULL,
    criada_em  DATETIME(6)  NOT NULL,
    lida       BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_notificacoes_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id),
    INDEX idx_notificacoes_usuario (usuario_id, criada_em)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
