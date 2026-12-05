# Entrega 2 — guia do grupo (COS482)

Guia interno da Entrega 2 (30% da nota, prazo 06/12/2026). As tarefas estão no milestone [Entrega 2](https://github.com/drbarros2004/pdv-QoS/milestone/2).

O ambiente continua o mesmo da Entrega 1: pré-requisitos, clone e comandos do dia a dia estão nas seções 1 a 3 de [ENTREGA1.md](ENTREGA1.md).

## 1. O que entregar

| Item | Issues | Ferramenta |
|---|---|---|
| Melhorar e ampliar os testes unitários, isolando dependências | #67 | JUnit 4 + Mockito |
| Testes de integração | #69 | JUnit 4 + MySQL do Docker |
| Medidas da ISO/IEC 25010 com GQM | #72 | Google Docs |
| Testes de sistema, pelo menos 1 E2E por integrante | #73 | Selenium configurado para `VendaService` (ver a seção 7) |
| Técnicas funcional, estrutural (≥ 80% de arestas) e baseada em defeitos (≥ 80% de mutação) | #74 | JaCoCo (ver a seção 4) e PIT (ver a seção 6) |
| Relatório de inspeção, com print antes e depois das correções | #75 | SonarQube, ver a seção 5 |
| Plano de Teste, README e slides | #71, #76, #77 | — |

## 2. Divisão das classes

Cada um continua com a classe da Entrega 1. As metas de cobertura de arestas e de escore de mutação valem para ela. Para o E2E, a sugestão é usar a funcionalidade dos testes manuais.

| Integrante | Classe | CC da classe / maior método (PMD) | Funcionalidade (manual e E2E) |
|---|---|---|---|
| Daniel Barros | `service/CaixaService.java` | 43 / 21 | Abertura e fechamento de caixa |
| Bernardo Pozzato | `service/RecebimentoService.java` | 41 / 24 | Cadastro de pessoas |
| Guilherme Hu | `service/CaixaLancamentoService.java` | 19 / 17 | Suprimento e retirada de caixa |
| Gabriel Schmitz | `service/notafiscal/NotaFiscalItemService.java` | 36 / 21 | Cadastro e edição de produtos |
| Pedro Cintra | `service/VendaService.java` | 48 / 19 | Fechamento de venda |

## 3. Convenções

- Os testes conferem o que a classe **deveria** fazer (regra do domínio), não o que ela faz hoje. Se o teste falha, achamos um defeito: abre issue e a correção entra junto com as do Sonar.
- **Tire o print do Sonar "antes" antes de mexer na sua classe**, inclusive para corrigir bug. Senão o print não mostra os problemas.
- Cada um cria a própria sub-issue de cada item, se atribui e coloca no milestone "Entrega 2".
- Branch, PR e issues de bug seguem a seção 7 de [ENTREGA1.md](ENTREGA1.md).
- O que não estiver linkado no `README.md` não é avaliado.

Onde fica cada coisa:

| O quê | Onde |
|---|---|
| Testes unitários | `src/test/java/...`, no mesmo pacote da classe: `<Classe>Test.java` |
| Testes de integração | no mesmo pacote da classe: `<Classe>IntegrationTest.java` |
| Testes E2E (Selenium) | `src/test/java/net/originmobi/pdv/e2e/<Funcionalidade>E2EIT.java` |
| Prints e tabela do SonarQube | `metricas/sonar/<Classe>/` |
| Prints do PIT (um só para o grupo, cada um inclui a sua classe) | `metricas/pit/escore-de-mutacao.png` e `escore-de-mutacao-antes.png` |
| Relatório individual | `docs/ROADMAP_ENTREGA2_<NOME>.md` |

## 4. JaCoCo

O relatório é reproduzível a partir do commit. Para gerar o relatório do estado da Entrega 1 (útil para prints de "antes" nos slides), usar esses comandos com worktree vazia:

```sh
git switch --detach fc0c852 # último commit da Entrega 1
docker compose run --rm pdv-app mvn clean test "-Dmaven.clean.failOnError=false" "-Dmaven.test.failure.ignore=true"
docker compose run --rm --no-deps -v "${PWD}/target:/host-target" pdv-app cp -r target/site/jacoco /host-target/
start target/jacoco/index.html
git switch master
```

Para o relatório do estado atual, rode só o 2º e o 3º comando, sem trocar de commit. No relatório, a coluna **Branches** da sua classe é o critério todas-arestas (meta ≥ 80%).

## 5. SonarQube

O SonarQube roda em Docker separado do pdv, na porta 9000. A análise roda em outro container com Java 17, porque o SonarQube não aceita mais o Java 8 do `pdv-app`.

Comandos para subir e derrubar docker do sonarqube:

```sh
# sobe o SonarQube
docker compose -p sonarqube -f docker-compose.sonarqube.yml up -d

# derruba (os dados ficam salvos, -v apaga tudo)
docker compose -p sonarqube -f docker-compose.sonarqube.yml down
```

Abra http://localhost:9000 e entre com `admin` / `admin`. Na primeira vez ele vai pedir para trocar a senha.

Gerar o token (só uma vez):

1) Clique no seu avatar (canto superior direito) → My Account → Security
2) Em "Generate Tokens", dê um nome (tipo `pdv`), escolha o tipo **Global Analysis Token** e clique em Generate
3) Copie o token. Ele só aparece uma vez. **Não coloque o token em nenhum arquivo do repositório**

Rodar a análise:

```sh
# compila o projeto e manda a análise para o servidor
docker compose -p sonarqube -f docker-compose.sonarqube.yml run --rm -e SONAR_TOKEN=<seu token> scanner
```

Quando terminar, aparece `BUILD SUCCESS` e o projeto fica em http://localhost:9000/dashboard?id=net.originmobi%3Apdv.

Ver os problemas da sua classe:

1) Apertando o link acima, no menu da esquerda, aperte a seção de **Issues** dentro de "Analysis"
2) No filtro da esquerda, em **File**, procure a sua classe
3) Tire o print da lista e salve em `metricas/sonar/<SuaClasse>/<SuaClasse>-antes.png` e no relatório de inspeção: https://docs.google.com/document/d/1g6ThHrFp_ZEq-zdRC6SmPyf9lSO61XXI3qR9TqQM0Ts/edit?tab=t.1yxrv4kn09x2

Para o print do "depois": corrija a classe, rode a análise de novo e tire o print do mesmo filtro, salvando-o em `metricas/sonar/<SuaClasse>/<SuaClasse>-depois.png`. Na mesma pasta, monte o `<SuaClasse>-issues.md` com uma linha por problema: linha, regra e o que foi feito. Modelo: [CaixaService-issues.md](../metricas/sonar/CaixaService/CaixaService-issues.md). Em seguida, coloque os prints e a explicação do que mudou no relatório de inspeção.

## 6. PIT

Inclua a sua classe em `<targetClasses>` e o teste dela em `<targetTests>`, no `pom.xml`.

```sh
docker compose run --rm --no-deps pdv-app mvn test-compile pitest:mutationCoverage "-DtimestampedReports=false"
docker compose run --rm --no-deps -v "${PWD}/target:/host-target" pdv-app cp -r target/pit-reports /host-target/
start target/pit-reports/net.originmobi.pdv.service/index.html
```

O escore é a coluna **Mutation Coverage** da sua classe (meta ≥ 80%). Depois de incluir a sua, atualize o print [metricas/pit/escore-de-mutacao.png](../metricas/pit/escore-de-mutacao.png).

O print do "antes" das 5 classes está em [metricas/pit/escore-de-mutacao-antes.png](../metricas/pit/escore-de-mutacao-antes.png). Foi tirado no último commit da Entrega 1 (`fc0c852`), com os testes daquela época.

## 7. Resultado individual — Pedro / VendaService

O roadmap executado, técnica funcional, métricas JaCoCo/PIT, integração, E2E e pendências do SonarQube estão consolidados em [ROADMAP_ENTREGA2_PEDRO.md](ROADMAP_ENTREGA2_PEDRO.md).

Resultado atual de `VendaService`: 28 testes unitários verdes, 38/38 branches (100%), teste de integração real verde, E2E Selenium verde e 80% de mutation score no PIT.

## 8. Resultado individual — Guilherme / CaixaLancamentoService

### 8.1. Melhora e ampliação dos testes unitários

De modo a melhorar os testes unitários da classe CaixaLancamentoService (e facilitar na próxima etapa do trabalho de aplicar a técnica funcional), decidi escrever e formalizar os requisitos dessa classe. Como o pdv não tem documento de requisitos, a tabela abaixo foi escrita com base no que eu analisei do código-fonte e do funcionamento testado na tela de suprimento e retirada. Ela formaliza os resultados esperados que já guiaram os casos manuais LC01 a LC17 da [planilha](https://docs.google.com/spreadsheets/d/1Cty37931EZiXMWSM4s3-YRMZzpC-lXd195lgLeqfwbk) e as issues da Entrega 1. Os testes de [CaixaLancamentoServiceTest](../src/test/java/net/originmobi/pdv/service/CaixaLancamentoServiceTest.java) são numerados pelo requisito que conferem (`testR1_...` a `testR9_...`).

| Req. | O que a classe deve fazer | De onde veio | O que gerou |
|---|---|---|---|
| R1 | Só lançar em caixa aberto. Sem caixa: recusar com "Nenhum caixa aberto". Caixa fechado: recusar com "Caixa fechado, não é possível realizar lançamento" | Código: o `if` que deveria barrar o caixa fechado e a mensagem "Nenhum caixa aberto" já existiam | LC14, #56 |
| R2 | O valor é obrigatório e maior que zero. Caso contrário, recusar com "Valor do lançamento inválido" | Código, que só inverte o sinal de valor maior que zero, e a `RecebimentoService`, que já recusa valor inválido do mesmo jeito | LC08, LC15, #57, #59 |
| R3 | A observação tem no máximo 250 caracteres. Acima disso recusar com "Quantidade máxima de caracteres para observação é de 250" | `@Size(max = 250)` da entidade e `VARCHAR(250)` no banco | LC17, #62 |
| R4 | Saída não pode ser maior que o saldo do caixa (igual pode). Se for maior, recusar com "Saldo insuficiente para realizar esta operação". Saldo nulo conta como zero | Código, que já conferia o saldo com essa mensagem, e trigger, que trata saldo nulo como zero | LC05 a LC07 |
| R5 | Saída é gravada com valor negativo e entrada com valor positivo | Código, que inverte o sinal da saída, e trigger, que soma o valor no saldo | LC03 |
| R6 | Observação vazia ou nula recebe o texto padrão: "Sangria de caixa" na sangria e "Suprimento de caixa" no suprimento. Nos outros tipos fica vazia. Observação preenchida é mantida | Código | LC02, LC04 |
| R7 | A data de cadastro é a do momento do lançamento | Código | — |
| R8 | Erro ao gravar é avisado com "Erro ao realizar lançamento, chame o suporte", guardando o erro original como causa | Código, que já tinha essa mensagem, e a `CaixaService`, que guarda a causa do mesmo jeito | #62 |
| R9 | `lancamentosDoCaixa` devolve os lançamentos do caixa | Código | — |

Toda recusa é uma exceção com mensagem, e nada é salvo.

### 8.2. Técnica funcional

Os testes da `CaixaLancamentoService` foram aprimorados com as técnicas funcionais de classes de equivalência, valores-limite e tabela de decisão. Os números das classes (CE1, CE2...) são os mesmos da legenda e dos comentários de cada teste. Um teste válido cobre o máximo de classes válidas, e cada classe inválida tem um teste só para ela, para um erro não esconder o outro.

Classes de equivalência do método `lancamento`. Estilo e tipo não têm classe inválida, porque o `CaixaController` e os outros services sempre passam um valor do enum.

| Condição | Classes válidas | Classes inválidas |
|---|---|---|
| Caixa | aberto (CE1) | ausente (CE2); fechado (CE3) |
| Valor | maior que zero (CE4) | nulo (CE5); zero (CE6); negativo (CE7) |
| Observação | vazia (CE8); nula, que vale como vazia (CE9); preenchida com até 250 caracteres (CE10) | mais de 250 caracteres (CE11) |
| Estilo e saldo | entrada, com qualquer saldo (CE12); saída até o saldo (CE13) | saída acima do saldo (CE14); saída com saldo nulo, que conta como zero (CE15) |
| Tipo | sangria (CE16); suprimento (CE17); outro tipo (CE18) | — |
| Gravação | sem falha (CE19) | falha ao salvar (CE20) |

O método `lancamentosDoCaixa` só repassa a chamada para o repository e não tem condição, por isso tem um teste só (`testR9_LancamentosDoCaixa`).

Valores-limite, com o caixa de saldo R$ 100 do `@Before`:

| Valor | Classe | Por que | Teste |
|---|---|---|---|
| valor -0,01 | inválida (CE7) | logo abaixo do zero | `testR2_SangriaNegativa` |
| valor 0,00 | inválida (CE6) | o limite | `testR2_ValorZero` |
| valor 0,01 | válida (CE4) | logo acima do zero | `testR2_ValorUmCentavo` |
| observação com 250 caracteres | válida (CE10) | o limite | `testR3_Observacao250Caracteres` |
| observação com 251 caracteres | inválida (CE11) | logo acima do limite | `testR3_Observacao251Caracteres` |
| saída de 100,00 | válida (CE13) | igual ao saldo | `testR4_SangriaIgualAoSaldo` |
| saída de 100,01 | inválida (CE14) | logo acima do saldo | `testR4_SangriaUmCentavoAcimaDoSaldo` |

Tabela de decisão 1, saída e saldo. Na entrada o saldo não importa (–).

| | Regra 1 | Regra 2 | Regra 3 |
|---|---|---|---|
| C1 estilo é saída | N | S | S |
| C2 valor maior que o saldo | – | N | S |
| A1 grava com valor positivo | X | | |
| A2 grava com valor negativo | | X | |
| A3 recusa com "Saldo insuficiente para realizar esta operação" | | | X |
| Testes | `testR5_SuprimentoFicaPositivo` | `testR5_SangriaViraNegativa` | `testR4_SangriaUmCentavoAcimaDoSaldo`, `testR4_SangriaEmCaixaSemSaldo` |

Tabela de decisão 2, observação gravada. C2 e C3 não valem juntas, e com a observação preenchida o tipo não importa.

| | Regra 1 | Regra 2 | Regra 3 | Regra 4 |
|---|---|---|---|---|
| C1 observação vazia ou nula | S | S | S | N |
| C2 tipo é sangria | S | N | N | – |
| C3 tipo é suprimento | N | S | N | – |
| A1 grava "Sangria de caixa" | X | | | |
| A2 grava "Suprimento de caixa" | | X | | |
| A3 grava vazia | | | X | |
| A4 mantém a observação digitada | | | | X |
| Testes | `testR6_SangriaSemObservacao`, `testR6_ObservacaoNula` | `testR6_SuprimentoSemObservacao` | `testR6_OutroTipoSemObservacao` | `testR6_ComObservacao` |

### 8.3. Técnica estrutural

O critério é todas-arestas, medido pelo contador Branches do JaCoCo na `CaixaLancamentoService` (comandos na seção 4).

| Momento | Branches | Linhas |
|---|---|---|
| Linha de base (A5) | 0/22 (0%) | 2/33 (6,1%) |
| Fim da Entrega 1 (`fc0c852`) | 22/22 (100%) | 33/33 (100%) |
| Testes por requisito (#116) | 26/28 (92,9%) | 34/34 (100%) |

Os 2 branches que faltam são o lado falso dos dois ternários da observação padrão. Eles repetem o teste do `if` de fora, então nunca executam.

### 8.4. Técnica baseada em defeitos

Escore de mutação do PIT, com os mutadores padrão e sem tirar nenhum mutante da conta (comandos na seção 6).

| Momento | Mutantes mortos |
|---|---|
| Fim da Entrega 1 (`fc0c852`) | 19/19 (100%) |
| Testes por requisito (#116) | 23/23 (100%) |

Os mutantes que mudam o limite de uma comparação (`<=` vira `<`, `>` vira `>=`) morrem nos testes de valor-limite: o de `valor <= 0` no `testR2_ValorZero`, o de `observação > 250` no `testR3_Observacao250Caracteres` e o de `valor > saldo` no `testR4_SangriaIgualAoSaldo`.