# VPR – Fabricação Inteligente 2.0.0-beta.1

Atualização do projeto Fabric 26.3 / Java 25. Mantém o botão azul da Beta 2 e seu filtro nativo. O botão + abre o assistente quando a grade de criação e o cursor estão vazios.

- Agora: receitas regulares conhecidas que cabem na grade atual, com máximo teórico de produção por receita.
- Em cadeia: busca progressiva por sequências viáveis (limitada a 6 níveis e 350 tentativas por receita).
- Planejador: pesquisa, materiais presentes e faltantes, quantidades 1/4/16/64, kit de armadura se as quatro receitas estiverem conhecidas.
- Quase: até três ingredientes faltando para uma fabricação direta.
- Favoritos: gravados localmente em config/vpr_fabricacao_favoritos.txt por ID de item.

O assistente não fabrica nem move itens. Use o livro azul original para preencher a grade. O catálogo usa receitas sincronizadas pelo servidor; não inclui receitas bloqueadas que não foram enviadas ao cliente. Não inclui fornalha, ferraria, receitas especiais sem requisitos de colocação ou resultados ambíguos. Quantidades são estimativas por tipo de item: componentes especiais, sobras de recipientes e restrições personalizadas podem alterar o resultado. A busca em cadeia não é exaustiva. O kit usa cálculo direto agregado, não busca de cadeia conjunta. Os materiais são contabilizados apenas no inventário principal e barra rápida. Não altera settings.gradle nem workflows existentes.

Testes: `javac -d /tmp/vpr-test src/main/java/br/vpr/fabricacao/assist/Planner.java tests/PlannerCheck.java && java -ea -cp /tmp/vpr-test PlannerCheck`. Motor puro testado em Java 21. Integração Fabric/GUI ainda necessita compilação com Java 25 e teste no jogo.
