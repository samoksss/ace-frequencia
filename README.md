# Sistema Web de Controle de Frequência — New Center Informática

Atividade Curricular de Extensão (ACE 8) · Análise e Projeto de Sistemas II · Sistemas de Informação · UniCatólica · 2026.2

**Equipe:** Marcos Felipe Arruda Lima · Samuel Brito da Silva · Maria Leticia Pimentel Carlos
**Orientador:** Prof. Wagner Luiz Braga Bezerra

> **Status:** pronto para demonstração (01/12/2026). Histórico das sprints em [`DIARIO.md`](DIARIO.md).
>
> **Vídeo de pitch:** https://youtu.be/_sj5sV2d3Nc · **Repositório:** https://github.com/samoksss/ace-frequencia

## O problema

Na New Center, a chamada é uma planilha impressa e marcada à mão. A cada dois meses a planilha é refeita do zero e o histórico digital se perde. Para achar quem está faltando, a recepção olha o papel, procura o telefone na planilha e manda mensagem aluno por aluno. Cada turma tem no máximo 20 alunos, e só 5 deles podem ser de cursos avançados, porque só há 5 computadores para esses cursos em cada horário.

## A solução

API REST em Java 21 + Spring Boot 3 e um front-end web leve (HTML + JS + Bootstrap) servido pela própria aplicação:

- **Painel de Faltosos** (tela inicial): 2 faltas seguidas = ATENÇÃO, 3 ou mais = CRÍTICO, com o telefone em destaque e um botão para abrir o WhatsApp
- **Chamada digital** por turma e data (1ª e 2ª hora), com histórico permanente
- **Matrícula com regras de negócio**: capacidade, cota de avançados, limite por aluno e ciclo encerrado

## Como rodar

Pré-requisitos: Java 17 ou mais novo (desenvolvido com Java 21) e Maven.

```bash
mvn test              # roda os testes
mvn spring-boot:run   # sobe em http://localhost:8080
```

- Swagger UI: http://localhost:8080/swagger-ui.html
- Console H2: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:file:./data/frequencia`, usuário `sa`)

## Telas

Abra http://localhost:8080 depois de `mvn spring-boot:run`. No perfil `dev` (padrão), o sistema carrega **dados fictícios** na primeira execução: 8 turmas, 85 alunos e 6 semanas de chamadas.

| Tela | O que faz |
|---|---|
| **Painel de Faltosos** (inicial) | Cards de resumo, filtros (turno, dia, turma, ciclo, período, mínimo de faltas, nível), telefone em destaque, botões **Copiar telefone**, **WhatsApp** (mensagem pronta), **Registrar contato** e **Cancelar matrícula** |
| **Chamada** | Turma + data; todos começam presentes; marca 1ª e 2ª hora; "todos presentes"; salvar e corrigir |
| **Histórico** | Grade por turma e mês/bimestre, como a planilha, navegável para meses anteriores |
| **Turmas e Matrículas** | Ocupação `x/20` e avançados `x/5`; alunos ativos; matricular (mostra a regra violada) e cancelar com motivo |
| **Alunos** | Cadastro, edição e busca por nome ou nº de matrícula |

### Roteiro rápido de demonstração (dados fictícios)

- **Painel:** 5 alunos em CRÍTICO e 6 em ATENÇÃO; clique em **WhatsApp** para abrir a conversa com a mensagem pronta.
- **RN01:** em *Turmas*, abra **Segunda 09–11** (20/20) e tente matricular o aluno **9082**. O sistema bloqueia.
- **RN02:** abra **Segunda 19–21** (avançados 5/5) e tente matricular o aluno **9083** num curso *Avançado*. Bloqueado.
- **RN06:** tente matricular qualquer aluno sem matrícula (**7181J, 9082 a 9085**) no ciclo **Laranja**. Bloqueado.
- **RN12:** cada turma tem uma cor só (ex.: **Segunda 09–11** é Amarela). Tente matricular nela um aluno de outro ciclo: bloqueado.
- **RN10:** em *Histórico*, **Quarta 09–11** mostra uma matrícula cancelada com todas as faltas guardadas.
- Para recomeçar do zero, pare o sistema e apague a pasta `data/`.

**Versão online (demonstração):** https://ace-frequencia.vercel.app (dados fictícios; o servidor desliga após alguns minutos sem uso e volta com os dados do zero no próximo acesso).

## API REST (base `/api`)

Documentação interativa no Swagger UI (`/swagger-ui.html`).

| Método | Rota | Função |
|---|---|---|
| GET/POST | `/cursos` | Listar / cadastrar curso |
| GET/POST | `/ciclos` · GET/PUT `/ciclos/{id}` | Ciclos por cor (Laranja pode ser marcado como "não aceita matrículas") |
| GET/POST | `/turmas` (`?turno=&diaSemana=`) · GET/PUT `/turmas/{id}` | Turmas com ocupação (`14/20 · avançados 3/5`) |
| GET | `/turmas/{id}/matriculas` | Alunos ativos da turma |
| GET/POST | `/alunos` (`?busca=`) · GET/PUT `/alunos/{numeroMatricula}` | Alunos (409 se o número já existir) |
| POST | `/matriculas` | Matricular (422 se violar RN01, RN02, RN04, RN06 ou RN12) |
| PATCH | `/matriculas/{id}/cancelamento` | Cancelar com motivo (libera a vaga) |
| GET/PUT | `/turmas/{id}/chamadas/{data}` | Chamada do dia (todos começam PRESENTE) / salvar ou corrigir |
| GET | `/turmas/{id}/chamadas?de=&ate=` | Histórico em grade |
| GET | `/faltosos?turno=&turmaId=&diaSemana=&cicloId=&de=&ate=&minConsecutivas=&nivel=` | Painel de Faltosos (padrão: últimas 8 semanas) |
| GET | `/painel/resumo` | Números dos cards |
| POST/GET | `/matriculas/{id}/contatos` | Registrar / listar contatos com o aluno |

Erros sempre no formato `{timestamp, status, erro, mensagem, campos}`: **400** validação, **404** não encontrado, **409** duplicado, **422** regra de negócio (o código da regra vem em `campos.regra`).

## Regras de negócio

| Código | Regra |
|---|---|
| RN01 | Máximo de 20 matrículas ATIVAS por turma |
| RN02 | Dessas 20, no máximo 5 em cursos AVANÇADOS (qualquer tipo) |
| RN03 | Faltoso continua ocupando a vaga; só o cancelamento libera |
| RN04 | 1 matrícula ativa por aluno; curso rápido permite 2, em dias diferentes |
| RN05 | Número de matrícula único |
| RN06 | Ciclo que não aceita matrículas (ex.: Laranja) bloqueia novas matrículas |
| RN07 | Chamada vinculada a turma + data (dia da semana certo, sem data futura); nunca apagada |
| RN08 | Aula = 2 marcações; falta = ausente nas duas horas |
| RN09 | Alerta por faltas consecutivas: 2 = ATENÇÃO, 3+ = CRÍTICO (configurável) |
| RN10 | Cancelamento exige motivo e mantém o histórico |
| RN11 | Duração prevista: regular 12 meses, rápido 6 meses |
| RN12 | Todos os alunos ativos de uma turma são do mesmo ciclo (cor); turma vazia aceita um ciclo novo |

## Arquitetura

Clean Architecture simplificada. As dependências apontam para dentro: `web → application → domain`, e a `infrastructure` implementa as portas da `application`.

```
br.unicatolica.ace.frequencia
├── domain            regras puras, sem Spring e sem JPA
│   ├── model         Aluno, Curso, Ciclo, Turma, Matricula, Aula, RegistroFrequencia, Contato
│   ├── vo            NumeroMatricula, Telefone, Horario
│   ├── regra         RegraMatricula + implementações, ValidadorMatricula
│   ├── service       CalculadoraFaltas, CriterioAlerta
│   └── exception     RegraNegocioException (422), DadoInvalidoException (400)
├── application       casos de uso (Java puro) + portas (interfaces de repositório)
├── infrastructure    entidades JPA, adaptadores das portas, montagem dos casos de uso (CasosDeUsoConfig)
└── web               controllers REST, DTOs (records), ErroHandler, OpenAPI
```

### Diagramas (UML)

Fontes PlantUML em `docs/uml/*.puml`; imagens geradas com `plantuml -tpng docs/uml/*.puml`.

| Diagrama | Arquivo |
|---|---|
| Casos de uso (Recepção, Professor, Proprietário) | [`casos-de-uso.png`](docs/uml/casos-de-uso.png) |
| Classes do domínio | [`classes.png`](docs/uml/classes.png) |
| Sequência: matricular aluno (regras e 422) | [`sequencia-matricular.png`](docs/uml/sequencia-matricular.png) |
| Sequência: registrar chamada | [`sequencia-chamada.png`](docs/uml/sequencia-chamada.png) |
| Sequência: Painel de Faltosos | [`sequencia-faltosos.png`](docs/uml/sequencia-faltosos.png) |
| Visão da arquitetura em camadas | [`arquitetura.png`](docs/uml/arquitetura.png) |

![Arquitetura](docs/uml/arquitetura.png)

### Padrões de projeto

| Padrão | Onde | Por quê |
|---|---|---|
| **Strategy** (GoF) | `RegraMatricula`: `CapacidadeMaximaRegra`, `CotaAvancadoRegra`, `LimiteMatriculasPorAlunoRegra`, `CicloAceitaMatriculaRegra` | Cada regra fica isolada; uma regra nova é uma classe nova (OCP) |
| **Composite** (GoF) | `ValidadorMatricula` agrega as regras e também é uma `RegraMatricula` | O caso de uso chama um único validador |
| **Strategy** (GoF) | `CriterioAlerta`: `FaltasConsecutivasCriterio`, `TotalFaltasCriterio` | O critério de faltoso pode mudar sem mexer no painel |
| **Pure Fabrication** (GRASP) | `MensagemContato` monta a mensagem do WhatsApp conforme o nível | Texto da recepção fica num lugar só, fora das entidades |
| **Factory Method** (GoF) | `Aula.abrir(turma, data, hoje)` | Centraliza a criação dos registros e a validação da data (RN07) |
| **Adapter** (GoF) | Repositórios JPA implementando as portas | Domínio independente do banco |
| **Information Expert** (GRASP) | `Turma` conta vagas e avançados; `Matricula` sabe se está ativa | O comportamento fica junto dos dados |
| **Creator** (GRASP) | `Turma` cria `Matricula`; `Aula` cria `RegistroFrequencia` | Quem agrega, cria |
| **Controller** (GRASP) | Um caso de uso por operação do sistema | Sem regra de negócio no controller REST |
| **Pure Fabrication / Indirection** (GRASP) | `CalculadoraFaltas`, portas de repositório | Coesão alta e acoplamento baixo |
| **Polymorphism** (GRASP) | Implementações de `RegraMatricula` | Elimina cadeias de `if/else` |

### SOLID e DDD

- **S**: cada caso de uso é uma classe com uma responsabilidade (ex.: `MatricularAluno`, `ListarFaltosos`).
- **O**: uma regra de matrícula nova é uma classe nova que implementa `RegraMatricula`, sem alterar as existentes.
- **L**: qualquer `RegraMatricula` (inclusive o próprio `ValidadorMatricula`) pode substituir outra.
- **I**: portas pequenas, uma por agregado (`TurmaRepository`, `AulaRepository`...).
- **D**: casos de uso dependem de interfaces; as implementações são escolhidas em `CasosDeUsoConfig`.
- **DDD**: agregados `Turma` (com matrículas), `Aula` (com registros) e `Aluno`; value objects (`NumeroMatricula`, `Telefone`, `Horario`); nomes do código iguais aos da escola (linguagem ubíqua).

## Testes

`mvn test` roda **66 testes** (JUnit 5):

| Tipo | Classes | O que cobrem |
|---|---|---|
| Unitários do domínio | `RegrasMatriculaTest`, `MatriculaEAulaTest`, `CalculadoraFaltasTest`, `ValueObjectsTest`, `MensagemContatoTest` | 21º aluno, 6º avançado (inclusive Kids), curso rápido em 2 turmas, ciclo Laranja, faltas consecutivas, presença parcial, dia errado da chamada, textos do WhatsApp |
| Casos de uso com Mockito | `MatricularAlunoTest`, `CancelarMatriculaTest`, `RegistrarChamadaTest` | Coordenação sem banco: salva só quando as regras passam |
| Caso de uso com repositórios em memória | `ListarFaltososTest` | Ordenação, filtros, período, cancelados, resumo dos cards |
| Web (`@WebMvcTest`) | `MatriculaControllerTest` | 422 e 400 com o corpo padrão de erro |
| Integração (`@SpringBootTest`) | `FluxoApiIntegracaoTest`, `CargaDadosFicticiosTest` | Fluxo completo da API com H2 e a carga de dados fictícios |

### Coleção Postman

[`docs/postman/colecao.json`](docs/postman/colecao.json): 26 requisições com testes automáticos, no fluxo da demonstração (consultas, 201, 409, 422 de RN01/RN02/RN04/RN06/RN07, chamada, correção, histórico, faltosos, contato e cancelamento). No Postman: **Import** → arquivo → **Run collection** (com o sistema rodando). Pode ser executada várias vezes.

## Evidências

Prints em [`docs/evidencias/`](docs/evidencias/). O passo a passo para gerar cada print e para gravar o vídeo está em [`docs/GUIA-EVIDENCIAS-E-VIDEO.md`](docs/GUIA-EVIDENCIAS-E-VIDEO.md).

## Dados

Este repositório usa **somente dados fictícios** (LGPD). A planilha real da escola nunca é versionada (`*.xls`/`*.xlsx` estão no `.gitignore`).
