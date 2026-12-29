# Como participar dos testes

Teste com contas fictícias e aparelhos de adultos. Não inclua imagens de crianças, conversas, nomes, endereço de rede, códigos de vínculo, credenciais ou outros dados pessoais em publicações.

## Roteiro de teste

1. **Instalação e PIN.** Informe se o Android abriu o APK e se o painel volta a pedir o PIN depois de sair. Se o sistema impedir a instalação, não desative suas proteções.
2. **Idade.** Mude o limite de 12 para 10 e para 14. Verifique os exemplos. Com conteúdo apropriado para testes, confira se uma indicação numérica se comporta conforme a faixa escolhida. Um número de episódio isolado não deveria ser interpretado como classificação.
3. **Títulos.** Cadastre um nome adequado e conhecido em uma única plataforma. Confira a página do conteúdo, as recomendações e a reprodução. Remova o nome e repita. Compare com outra plataforma.
4. **Conversas.** Verifique a abertura dos aplicativos de teste e do discador normal. Não faça chamadas a serviços de emergência durante testes.
5. **Pausa.** Defina um intervalo curto. Verifique o início, o fim, a passagem pela meia-noite e a opção Liberar.
6. **Internet.** Com duas instalações 0.4 e o modo Internet selecionado, sem VPN, deixe um aparelho em Wi-Fi e outro em dados móveis. Altere o limite pelo painel vinculado. Confira a confirmação e o valor no aparelho de destino.
7. **Conflitos e revogação.** Edite localmente e tente salvar uma alteração remota sem recarregar. Confira o aviso de regras desatualizadas. Revogue o código na origem e confirme que o painel antigo deixa de se conectar.
8. **Sem rede.** Verifique a permanência das regras já recebidas. Anote o que acontece depois de reconectar, reiniciar ou deixar o aparelho em repouso.

## Relato público

Abra uma [issue](https://github.com/niviaanacleto/farol-android/issues/new) para relatar um erro comum ou sugerir uma melhoria. Inclua apenas informações que possam ficar públicas.

- Versão do Farol e versão do Android
- Marca e modelo, sem número de série
- Plataforma testada e modo de conexão
- Passos com dados fictícios
- Resultado esperado e resultado observado

Se houver risco de exposição de dados ou controle indevido, consulte [SECURITY.md](SECURITY.md).

## Código

Use uma ramificação separada para cada ajuste. Inclua os testes relacionados e descreva quais dispositivos foram usados. Abra uma pull request com uma explicação curta. Evite incluir APK, dados de contas, chaves ou diretórios gerados. Mudanças de permissão devem explicar a necessidade, o aviso ao responsável e a forma de desativação.
