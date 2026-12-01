# Guia de evidências e do vídeo de pitch

Passo a passo para gerar os prints de `docs/evidencias/` e gravar o vídeo. Tudo com **dados fictícios**; a planilha real nunca aparece.

## 0. Preparar (uma vez)

```bash
cd ~/Projetos/ace-frequencia
rm -rf data                       # banco zerado: os dados fictícios carregam de novo
plantuml -tpng docs/uml/*.puml    # gera os PNGs dos diagramas
mvn test                          # print 01
mvn spring-boot:run               # deixa rodando; abra http://localhost:8080
```

Prints no Mac: **Cmd + Shift + 4** e selecione a área (o arquivo vai para a Mesa). Depois renomeie e mova para `docs/evidencias/`.

Ids dos dados fictícios (confira em `GET /api/turmas`, `/api/cursos` e `/api/ciclos` se algo não bater):

| Turmas | Cursos | Ciclos |
|---|---|---|
| 1 Segunda 09–11 (20/20, lotada) | 1 Básico | 1 Laranja (não aceita matrículas) |
| 2 Segunda 19–21 (avançados 5/5) | 3 Avançado I – Empresarial | 5 Azul |
| 5 Quarta 17–19 | 5 Avançado Kids | |

Alunos **sem matrícula** (para os testes ao vivo): `9082`, `9083`, `9084`, `9085`, `7181J`.

## 1. Prints (salvar em `docs/evidencias/`)

| Arquivo | Onde | O que fazer |
|---|---|---|
| `01-mvn-test.png` | Terminal | Final do `mvn test` com `Tests run: ...` e **BUILD SUCCESS** |
| `02-swagger-visao-geral.png` | http://localhost:8080/swagger-ui.html | Página inicial com os grupos (Turmas, Matrículas, Chamada, Painel...) |
| `03-swagger-matricula-201.png` | Swagger → Matrículas → `POST /api/matriculas` → *Try it out* | Corpo `{"alunoNumero":"9084","turmaId":5,"cursoId":1,"cicloId":5}` → *Execute* → print da resposta **201**. **Anote o `id`** da resposta |
| `04-swagger-21o-aluno-422.png` | mesmo endpoint | `{"alunoNumero":"9082","turmaId":1,"cursoId":1,"cicloId":5}` → **422** "Turma Segunda 09–11 já está lotada..." (RN01) |
| `05-swagger-6o-avancado-422.png` | mesmo endpoint | `{"alunoNumero":"9083","turmaId":2,"cursoId":5,"cicloId":5}` → **422** "...já tem 5 alunos de cursos avançados (limite de computadores)" (RN02) |
| `06-swagger-chamada-salva.png` | Chamada → `PUT /api/turmas/{turmaId}/chamadas/{data}` | `turmaId` = 5, `data` = última quarta-feira (ex.: `2026-11-25`), corpo `{"registros":[{"matriculaId":ID_DO_PRINT_03,"primeiraHora":"FALTA","segundaHora":"FALTA"}]}` → **200** com `"salva": true` |
| `07-swagger-faltosos.png` | Painel de Faltosos → `GET /api/faltosos` | *Execute* sem filtros → **200** com a lista (CRÍTICO primeiro) |
| `08-tela-painel-faltosos.png` | http://localhost:8080 | Tela inteira: cards + lista |
| `09-tela-chamada.png` | Chamada | Escolha uma turma, marque 2 faltas e clique em **Salvar** (aparece "Salva") |
| `10-tela-historico.png` | Histórico | Turma **Quarta 09–11**, bimestre: mostra a matrícula cancelada com o histórico guardado |
| `11-tela-turmas-ocupacao.png` | Turmas e Matrículas | Os cards com `20/20` (lotada) e `avançados 5/5` |
| `12-tela-matricula-bloqueada.png` | Turmas → **Segunda 19–21** → Ver alunos → Matricular | Aluno `9085`, curso **Avançado Kids**, ciclo **Azul** → a janela mostra o bloqueio **RN02** |
| `13-postman-execucao.png` *(opcional)* | Postman → Import `docs/postman/colecao.json` → Run | Resultado da execução com os testes passando |
| `14-github-aba-anonima.png` | Navegador em aba anônima (Cmd + Shift + N) | https://github.com/samoksss/ace-frequencia aberto **sem login** |

Depois:

```bash
git add docs && git commit -m "docs: evidencias e PNGs dos diagramas" && git push
```

## 2. Vídeo de pitch (até 3 minutos, confirmado com o Prof. Wagner em 30/11)

**Deixe abertos antes de gravar** (uma aba ou janela para cada):

1. `docs/video/slide-problema.png` (abra no Visualizador, em tela cheia)
2. `docs/uml/casos-de-uso.png`, `classes.png` e `arquitetura.png` (no Visualizador)
3. Navegador no **Painel de Faltosos** (http://localhost:8080)
4. Outra aba no **Swagger**, já em `POST /api/matriculas` → *Try it out*, com o corpo do 21º aluno colado: `{"alunoNumero":"9082","turmaId":1,"cursoId":1,"cicloId":5}`

**Gravar:** Cmd + Shift + 5 → *Gravar a tela inteira* → em **Opções**, escolha o microfone → *Gravar*. Para parar, use o botão ⏹ na barra superior.

| Tempo | Tela | O que fazer enquanto fala (texto completo no documento de passagem, seção 14) |
|---|---|---|
| 0:00–0:20 | Painel de Faltosos | Apresentação: nome, equipe, New Center, ACE 8 |
| 0:20–0:50 | `slide-problema.png` | "Hoje a chamada é impressa... refeita a cada dois meses... 20 alunos e só 5 avançados" |
| 0:50–1:20 | casos de uso → classes → arquitetura | Passe pelas 3 imagens: UML, camadas, regras com **Strategy** |
| 1:20–1:50 | Painel de Faltosos | Mostre os cards e a lista; passe o mouse no **WhatsApp** de um aluno CRÍTICO e clique |
| 1:50–2:15 | Chamada → Histórico | Marque 2–3 faltas, **Salvar**, depois clique em **Ver histórico** |
| 2:15–2:40 | Swagger | *Execute* no corpo do 21º aluno → mostre o **422** e a mensagem; troque para `{"alunoNumero":"9083","turmaId":2,"cursoId":5,"cicloId":5}` → 422 do 6º avançado |
| 2:40–3:00 | Painel de Faltosos | Fechamento: histórico guardado, faltosos em segundos, limite protegido, ~312 alunos beneficiados |

**Atenção no WhatsApp:** os telefones são fictícios (`(88) 9 0000-00xx`). Mostre só a conversa abrindo com a mensagem pronta e **não envie**: um número inventado pode existir de verdade.

**Publicar:** YouTube → Criar → Enviar vídeo → visibilidade **Não listado**. Copie o link, teste numa **aba anônima** e coloque no README (linha "Vídeo de pitch") e no relatório.

## 3. Para o chat do relatório

Leve: link do GitHub, link do vídeo, as imagens de `docs/evidencias/` e `docs/uml/`, e o `DIARIO.md`.
