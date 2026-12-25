Quero que analises e testes completamente os ficheiros mais recentes dos três componentes do LACOSTE AUTO: BOT (SRC), API e aplicação Android (LacosteAutoTransfer).

Não quero apenas uma análise visual do código. Quero que executes testes reais no teu terminal, cries ficheiros auxiliares de teste quando necessário e verifiques se todo o sistema consegue funcionar em conjunto.

1. BOT (SRC)

Testa o comando ".enviar":

- Receção e processamento do comando.
- Validação dos dados.
- Criação do pedido.
- Comunicação com a API.
- Autenticação.
- Tratamento das respostas e erros.
- Consulta e acompanhamento do pedido.

2. API

Verifica:

- Inicialização do servidor.
- Ligação à base de dados.
- Autenticação do bot e dispositivos.
- Rotas utilizadas pelo bot e pela aplicação.
- Criação e armazenamento dos pedidos.
- Fila de pedidos.
- Entrega dos pedidos aos dispositivos.
- Receção dos resultados.
- Atualização dos estados.

3. APLICAÇÃO ANDROID

Faz uma análise profunda dos ficheiros mais recentes.

Verifica se:

- A aplicação inicia corretamente.
- Os ecrãs e botões funcionam.
- A comunicação com a API está correta.
- O dispositivo consegue autenticar-se.
- A aplicação consegue consultar a fila.
- Consegue receber e interpretar pedidos.
- Identifica corretamente o SIM selecionado.
- Consegue preparar e iniciar o executor USSD.
- Os serviços de acessibilidade e monitorização funcionam.
- Consegue processar os resultados.
- Consegue enviar os resultados à API.

Verifica a integração entre todos os módulos Android, não apenas a existência dos ficheiros.

4. TESTE COMPLETO DE INTEGRAÇÃO

Simula um pedido completo:

BOT → API → FILA → APP ANDROID → PROCESSAMENTO → EXECUTOR USSD → RESULTADO → API → BOT.

Quero confirmar que os dados passam corretamente por todas essas etapas, sem incompatibilidades de nomes, campos, estados ou autenticação.

5. SIMULAÇÃO USSD

Não quero transferir MB reais.

Cria um ambiente de simulação seguro para testar a execução dentro da aplicação.

Simula:

- Receção do pedido.
- Identificação do SIM.
- Preparação do código USSD.
- Inicialização do executor.
- Abertura de uma sessão simulada.
- Processamento de respostas simuladas.
- Resultado de sucesso ou falha.
- Envio do resultado à API.

Não executes códigos USSD reais que possam transferir MB, gastar saldo ou realizar operações na operadora.

Mantém o motor USSD de produção intacto. A simulação deve ficar separada.

6. TESTES DE FALHAS

Testa também:

- API offline.
- Token inválido.
- Dispositivo não autorizado.
- Dispositivo offline.
- SIM indisponível.
- Permissões desativadas.
- Pedido duplicado.
- Pedido cancelado.
- Erro do executor.
- Timeout.
- Falha no envio do resultado.

7. CORREÇÕES

Corrige os problemas encontrados nos ficheiros mais recentes.

Preserva as funções, nomes, rotas, mensagens, configurações e funcionalidades existentes sempre que possível.

Não substituas funções completas quando uma correção pontual for suficiente.

Não alteres o FCM sem necessidade.

Não introduzas placeholders nem apagues credenciais existentes.

8. COMPILAÇÃO E VALIDAÇÃO

Executa todos os testes possíveis:

- Sintaxe.
- Testes unitários.
- Testes HTTP.
- Testes de integração.
- Testes de processamento dos pedidos.
- Testes da aplicação.
- Compilação Android, se o ambiente permitir.

Não consideres um teste aprovado apenas porque o código existe. Executa-o e apresenta o resultado.

9. RELATÓRIO FINAL

Apresenta:

- O que funcionou.
- O que falhou.
- O que foi corrigido.
- Quais ficheiros foram alterados.
- Quais testes foram executados.
- Resultado de cada teste.
- Se a aplicação conseguiu receber e processar um pedido.
- Se o executor conseguiu completar a simulação.
- Se a API recebeu corretamente o resultado.

Entrega um ZIP apenas com os ficheiros efetivamente modificados e criados, mantendo as respetivas pastas.

OBJETIVO

Quero confirmar que o LACOSTE AUTO está tecnicamente preparado para funcionar de ponta a ponta.

O teste deve chegar até à execução do processo dentro da aplicação Android e ao envio do resultado de volta à API.

Não é necessário transferir MB reais. Quero validar o funcionamento do software através de uma simulação segura e completa.
com esses textes teras como saber o que não está bom e corigir caso tenha!