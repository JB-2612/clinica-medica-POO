# Clínica Médica

Aplicação desktop acadêmica para gerenciamento de consultas. Pacientes podem se cadastrar, buscar médicos, agendar consultas, acompanhar prontuários e pagar contas. Médicos podem organizar a agenda, registrar atendimentos e consultar avaliações.

O projeto usa Java 21, JavaFX, arquitetura MVC, Maven e MySQL/MariaDB via JDBC. As tabelas são criadas automaticamente na inicialização.

## Requisitos

- JDK 21
- Docker com Docker Compose **ou** XAMPP com MySQL/MariaDB compatível
- Ambiente gráfico para executar a aplicação JavaFX
- Acesso à internet na primeira execução, para baixar o Maven e as dependências

## Executar com Docker

Na pasta raiz do projeto, inicie o MySQL:

```bash
docker compose up -d
docker compose ps
```

Quando o serviço `mysql` estiver como `healthy`, execute a aplicação:

```bash
./mvnw javafx:run
```

No Windows PowerShell, use `.\mvnw.cmd javafx:run`.

O Docker inicia o MySQL 8.4 e cria os bancos e o usuário necessários na primeira inicialização. Para parar o banco, use `docker compose down`. Para apagar também os dados persistidos, use `docker compose down -v`.

## Executar com XAMPP (MySQL/MariaDB)

1. Abra o XAMPP Control Panel e inicie **MySQL**. O servidor deve estar disponível em `localhost:3306`.
2. No XAMPP Shell, vá para a pasta raiz do projeto e crie os bancos e o usuário da aplicação:

   ```bash
   mysql -u root < database/criar-banco.sql
   ```

   Se `root` tiver senha, acrescente `-p` e informe-a quando solicitado.
3. Execute a aplicação com `./mvnw javafx:run` (Linux/macOS) ou `.\mvnw.cmd javafx:run` (Windows).

O script cria os bancos `clinica_medica` e `clinica_medica_teste`, além do usuário `clinica` com senha `clinica123`. O XAMPP normalmente inclui MariaDB; confira a versão com `mysql --version`. Versões antigas podem ser incompatíveis com o driver MySQL do projeto. Se ocorrer `Unknown system variable 'transaction_isolation'`, use o MySQL 8.4 do Docker ou MariaDB 11.1 ou mais recente.

Na primeira inicialização com o banco vazio, são criadas contas de demonstração: paciente `maria` e médica `ana`, ambas com a senha `123456`.

## Testes

Execute na raiz do projeto:

```bash
./mvnw test
```

No Windows PowerShell:

```powershell
.\mvnw.cmd test
```

A suíte tem **65 testes**:

- `policy/EspecialidadePolicyTest`: regras de limite diário, preço particular e aceitação de planos.
- `service/ClinicaServiceTest`: cadastro, autenticação, agendamentos, fila de espera, troca de plano, prontuários, pagamentos, avaliações, permissões e persistência.
- `repository/BancoDadosTest`: criação do esquema, restrições, chaves estrangeiras e transações.

Os testes de serviço e repositório precisam de um MySQL/MariaDB ligado. Suba o banco com Docker antes de executar a suíte para rodar também os testes de integração. Se o banco não estiver disponível, esses testes são ignorados; os testes de `policy` não dependem de banco. Os testes usam o banco separado `clinica_medica_teste`, que é limpo durante a execução.

## Estrutura do projeto

```text
clinica-medica-mvc/
├── .mvn/wrapper/                  # configuração do Maven Wrapper
├── database/
│   └── criar-banco.sql            # cria os bancos e o usuário da aplicação
├── docs/
│   ├── diagrama-classes.dot       # fonte editável do diagrama UML
│   ├── diagrama-classes.svg       # diagrama completo das classes
│   ├── modelo-banco.dot           # fonte editável do modelo relacional
│   ├── modelo-banco.svg           # diagrama das tabelas e relacionamentos
│   └── Trabalho Final 2026.2 - Clinica Medica.pdf
├── src/
│   ├── main/
│   │   ├── java/br/uece/clinica/
│   │   │   ├── Main.java
│   │   │   ├── controller/        # controladores das telas JavaFX
│   │   │   ├── model/             # entidades e estados do domínio
│   │   │   ├── policy/            # regras por especialidade
│   │   │   ├── repository/        # conexão e persistência JDBC
│   │   │   ├── service/           # regras de negócio
│   │   │   └── util/              # utilitários, incluindo hash de senhas
│   │   └── resources/
│   │       ├── css/tema.css
│   │       ├── sql/esquema.sql    # tabelas criadas na inicialização
│   │       └── view/              # telas FXML
│   └── test/java/br/uece/clinica/
│       ├── BancoTest.java        # preparação do banco exclusivo de testes
│       ├── policy/
│       │   └── EspecialidadePolicyTest.java
│       ├── repository/
│       │   └── BancoDadosTest.java
│       └── service/
│           └── ClinicaServiceTest.java
├── docker-compose.yml
├── mvnw / mvnw.cmd
└── pom.xml
```

## Créditos

Os ícones da interface são do [Material Design Icons](https://pictogrammers.com/library/mdi/) (Pictogrammers), licença Apache 2.0. Eles estão embutidos como formas vetoriais em `src/main/resources/css/tema.css` (classes `.icon-*`), sem dependências adicionais.
