# Diário de desenvolvimento — Sistema Web de Controle de Frequência

Registro curto de cada sessão: o que foi feito, decisões e dificuldades. Serve de base para as seções 3 (etapas) e 5 (reflexão) do relatório da ACE.

---

## 26/11/2026 · Sprint 0: Ideação e modelagem

**Feito:**
- Projeto Spring Boot 3 / Java 21 criado com a estrutura de camadas (domain, application, infrastructure, web) e H2 em arquivo.
- Domínio modelado com a linguagem da New Center: Aluno, Curso, Ciclo (cor), Turma, Matrícula, Aula, Registro de frequência e Contato, além dos value objects NumeroMatricula, Telefone e Horario.
- Regras de matrícula RN01, RN02, RN03, RN04 e RN06 implementadas, cada uma em uma classe (Strategy), reunidas no ValidadorMatricula (Composite). RN07, RN08, RN10 e RN11 ficaram nas entidades. RN09 está na CalculadoraFaltas, com critério plugável.
- 38 testes unitários de domínio (JUnit 5), cobrindo todos os casos da seção 10 (21º aluno, 6º avançado inclusive Kids, curso rápido em 2 turmas, ciclo Laranja, faltas consecutivas, presença parcial, data no dia errado).
- Diagramas UML de casos de uso e de classes (PlantUML).

**Decisões:**
- O domínio **não depende de Spring nem de JPA**: compila e é testado sozinho. A persistência (sprint 1) vai usar entidades JPA separadas na `infrastructure`, mapeadas para o domínio pelos adaptadores.
- Uma chamada nova começa com **todos PRESENTE** e o professor marca só as faltas. A primeira versão começava com todos em FALTA; a equipe (Marcos Felipe) preferiu o contrário, porque é mais rápido no dia a dia.
- A **Recepção também cadastra turmas**, já que as matrículas são feitas lá. O Proprietário usa o mesmo PC da recepção e por isso herda todos os casos de uso dela (generalização no diagrama).
- As regras são avaliadas na ordem ciclo → limite por aluno → capacidade → cota de avançados. A primeira violação interrompe a matrícula com uma mensagem pronta para a recepção.

**Dificuldades:**
- Parte do código foi escrita com apoio de IA (Claude) num ambiente sem acesso ao Maven Central nem ao PlantUML. Lá, o domínio e os testes foram conferidos só com o compilador Java, e o build Maven e a geração dos PNGs ficaram para o MacBook.
- No MacBook foi preciso instalar o ambiente do zero (Homebrew, Java 21, Maven, PlantUML). O Maven veio com um Java 27 como dependência e passou a usá-lo no lugar do 21; resolvemos fixando o JAVA_HOME no Java 21.
- Repositório publicado no GitHub (público): https://github.com/samoksss/ace-frequencia. Os testes rodaram no Mac: 39 testes, BUILD SUCCESS.

---

## 26/11/2026 (noite) · Sprint 1: Arquitetura e API

**Feito:**
- Camada de aplicação em Java puro: portas de repositório (uma por agregado) e casos de uso (matricular, cancelar, chamada, histórico, turmas, alunos, cursos e ciclos).
- Persistência com JPA + H2 em arquivo, usando **entidades JPA separadas do domínio** e um Mapeador. Os repositórios JPA implementam as portas (padrão Adapter).
- API REST com os endpoints da seção 8 (exceto faltosos, contatos e resumo, que entram na Sprint 3), validação dos campos, corpo de erro padrão (400/404/409/422) e documentação no Swagger.
- Testes novos: Mockito em 3 casos de uso (MatricularAluno, CancelarMatricula, RegistrarChamada), @WebMvcTest do 422, e um teste de integração que sobe a aplicação inteira e percorre o fluxo da demonstração (cadastros, 409, 422, chamada, correção, histórico, cancelamento).

**Decisões:**
- Os casos de uso não usam anotações do Spring; são montados na classe CasosDeUsoConfig (inversão de dependência). Assim a regra de negócio fica testável sem subir o servidor.
- Trade-off: as transações ficam nos adaptadores (cada gravação é atômica), e não no caso de uso inteiro. Para o uso da New Center (um computador na recepção), isso é suficiente.
- A turma é sempre carregada com todas as matrículas, inclusive as canceladas, para o histórico continuar completo (RN10).

**Dificuldades:**
- O ambiente de apoio continuou sem acesso ao Maven Central. Por isso a parte Spring (JPA, controllers) só pôde ser compilada e testada no MacBook; o teste de integração foi escrito justamente para pegar de uma vez qualquer erro de mapeamento.

---

## 28/11/2026 · Sprint 3: Painel de Faltosos e telas

**Feito:**
- **Painel de Faltosos** (prioridade máxima): caso de uso ListarFaltosos, com filtros por turno, turma, dia, ciclo, período, mínimo de faltas seguidas e nível. Ordena com CRÍTICO primeiro e mostra o último contato e a mensagem pronta do WhatsApp.
- Resumo dos cards (alunos ativos, em atenção, em crítico, turmas lotadas) e registro de **contatos** da recepção (WhatsApp, ligação, presencial).
- **Mensagens do WhatsApp** no tom que a recepção usa, com o texto de ATENÇÃO passado pelo Marcos Felipe em 27/11. O de CRÍTICO segue o mesmo tom, com aprovação da equipe. A saudação muda conforme a hora (bom dia/boa tarde/boa noite).
- **Carga de dados fictícios** (perfil dev) feita pelos próprios casos de uso, para as regras valerem também na carga: turma 20/20, turma com 5/5 avançados, aluno de curso rápido em 2 turmas, ciclo Laranja encerrando, 6 semanas de chamadas, alunos em atenção/crítico, presença parcial, uma matrícula cancelada e 5 alunos sem matrícula para a demonstração ao vivo.
- **Telas** em HTML + JavaScript + Bootstrap (copiado para dentro do projeto, para funcionar sem internet): Painel, Chamada, Histórico, Turmas e Matrículas, Alunos. Layout responsivo.
- Testes novos: textos das mensagens, Painel de Faltosos com repositórios em memória (ordenação, filtros, período, cancelados, resumo), carga de dados fictícios e endpoints novos no teste de integração.

**Decisões:**
- Sem período informado, o painel analisa as **últimas 8 semanas**.
- Os dados fictícios usam sobrenomes como "Teste", "Exemplo" e "Ficção", para ficar claro nos prints e no vídeo que não são alunos reais (LGPD).

**Dificuldades:**
- Sem conseguir rodar o Spring no ambiente de apoio, as telas foram testadas num navegador contra um servidor provisório que usava os mesmos controllers e casos de uso, com um banco em memória. Assim deu para conferir os fluxos (chamada, bloqueios RN01/RN02/RN07, contato) antes de rodar no MacBook.

---

## 28/11/2026 (noite) · Fechamento técnico

**Feito:**
- Sprint 3 conferida no MacBook (testes passando, dados fictícios carregados, telas e Swagger funcionando) e publicada no GitHub.
- Diagramas de **sequência** (matricular, registrar chamada, painel de faltosos), **visão da arquitetura** e diagrama de classes atualizado (MensagemContato).
- **Coleção Postman** com 26 requisições e testes automáticos, cobrindo o fluxo da demonstração; pode ser executada várias vezes.
- **README final**: telas, roteiro de demonstração, API, regras, arquitetura, padrões, SOLID/DDD, testes (64), Postman e evidências.
- **Guia de evidências e vídeo** (`docs/GUIA-EVIDENCIAS-E-VIDEO.md`) e imagem do "antes" para o pitch (`docs/video/slide-problema.png`), sem dados reais.

**Pendências (Samuel):** prints em `docs/evidencias/`, teste do link em aba anônima e gravação/publicação do vídeo (01/12).

**Dificuldades:**
- O Newman (Postman de linha de comando) não pôde ser executado no ambiente de apoio. Para conferir a coleção, foi usado um executor simples em Node com os mesmos scripts de teste, contra o servidor provisório. A única diferença encontrada vem do servidor provisório, que não tem a validação de campos do Spring; no sistema real a resposta esperada é 400.

---

## 30/11/2026 · Evidências

- Prints das evidências salvos em `docs/evidencias/` (16 imagens): `mvn test` com 64 testes passando; Swagger com matrícula 201, 21º aluno bloqueado (422/RN01), 6º avançado bloqueado (422/RN02), chamada salva e lista de faltosos; telas do Painel, Chamada, Histórico, Turmas, matrícula bloqueada na tela e Alunos; repositório aberto em aba anônima.
- Prof. Wagner confirmou que o vídeo de pitch pode ter até 3 minutos.
- Vídeo de pitch publicado no YouTube (não listado): https://youtu.be/_sj5sV2d3Nc. Narração dividida: Samuel (abertura), Marcos Felipe (problema, painel e regras de vaga, como funcionário da New Center) e Maria Leticia (modelagem, chamada/histórico e encerramento); edição do Samuel a partir dos prints do sistema.

---

## 01/12/2026 · Deploy e ajuste da cor da turma

- Projeto compatível com **Java 17** (o computador da New Center usa Windows 7, que não instala o Java 21).
- **Deploy na Vercel** (container com `Dockerfile.vercel` e perfil `vercel`): https://ace-frequencia.vercel.app. Banco em memória com os dados fictícios recarregados a cada inicialização; console do H2 desligado no link público.
- **Ajuste pedido pela New Center (Marcos Felipe):** a cor é da **turma**, não de cada aluno; todos os alunos de um horário começaram juntos e são do mesmo ciclo. Criada a **RN12** (`CicloUnicoNaTurmaRegra`, mais uma Strategy plugada no Composite sem mexer nas outras regras), a cor aparece no card da turma e nas listas, o ciclo da turma vem pré-selecionado na matrícula e os dados fictícios passaram a ter uma cor por turma. Testes: 66.
