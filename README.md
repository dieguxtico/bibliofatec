# BiblioFATEC - sistema-alvo do Plano de Teste

Sistema de biblioteca universitaria (Java 17) usado como objeto de estudo da
Avaliacao 2 da disciplina de Teste de Software.

## Como executar

```bash
# testes + cobertura + quality gate
mvn verify

# abrir a API localmente (porta 8080)
mvn -q compile exec:java -Dexec.mainClass=br.edu.fatec.bibliofatec.api.ApiServer
```

- Relatorio de testes: `target/surefire-reports/`
- Cobertura: `target/site/jacoco/index.html`
- Falha no build se a cobertura de linhas for menor que 75% (quality gate).
- Analise estatica: `sonar-project.properties` + `mvn sonar:sonar` (SonarCloud).
  O token e a organizacao sao informados por variavel de ambiente.

## Pipeline

`.github/workflows/ci.yml` roda `mvn verify` a cada push. Se o secret `SONAR_TOKEN`
estiver configurado, roda tambem a analise do SonarCloud. O print do workflow verde
deve ser salvo em `../evidencias/github_actions_verde.png`.

## Estrutura

```
src/main/java/br/edu/fatec/bibliofatec/       regras de negocio
src/main/java/br/edu/fatec/bibliofatec/api/   API HTTP (HttpServer + Jackson)
src/test/java/br/edu/fatec/bibliofatec/       testes JUnit 5
src/test/java/br/edu/fatec/bibliofatec/api/   testes de integracao e DAST
.github/workflows/ci.yml                      pipeline GitHub Actions
```

## Perfis e regras

| Perfil | Limite | Prazo |
|---|---|---|
| Aluno | 3 livros | 7 dias |
| Servidor | 4 livros | 14 dias |
| Professor | 5 livros | 21 dias |

- Multa: R$ 2,00 por dia de atraso, sem tolerancia.
- Bloqueio: emprestimo atrasado ou multa pendente >= R$ 20,00.
- Renovacao: no maximo 2, proibida se houver reserva ou atraso.
- Reserva: exemplar reservado so e liberado para quem reservou.
