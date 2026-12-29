# Farol para Android

Controle familiar para vídeos, séries, animes, jogos e conversas. O responsável pode ajustar as regras no próprio celular da criança ou em outro Android pelo Wi-Fi local ou pela internet usando apenas o Farol.

**0.5.0-alpha.1 · branch de validação. Sem lançamento.** Ainda não validada em celulares reais. Para os primeiros testes, use aparelhos de adultos, perfis de teste e conteúdo adequado. Mantenha os controles parentais das plataformas.

[Site do Farol](https://farol.amevuri.com.br/) · [Versão publicada 0.4.0-alpha.3](https://github.com/niviaanacleto/farol-android/releases/tag/v0.4.0-alpha.3) · [Como contribuir](CONTRIBUTING.md) · [Enviar uma sugestão](https://github.com/niviaanacleto/farol-android/issues/new) · [Privacidade e segurança](SECURITY.md)

## O que o Farol faz

| Controle | Funcionamento |
| --- | --- |
| Filtro etário | Ajustável de 1 a 18 anos. Começa em 12+. A idade escolhida já entra no bloqueio. |
| Títulos | Bloqueio pelo nome em uma plataforma ou em todas as que estiverem em modo Filtrar. |
| Vídeos, séries e animes | YouTube, Play Animes TV, Netflix, Prime Video, Disney+, HBO Max, Crunchyroll e Globoplay. |
| Jogos | Filtro experimental para nomes e indicações numéricas visíveis no Roblox. |
| Conversas | Bloqueio ao abrir WhatsApp, Telegram, Discord e variantes comuns do Mensagens. |
| Pausa | Horário diário para mídia e jogos em modo Filtrar, inclusive durante a madrugada. |
| Dois aparelhos | PIN de seis dígitos em cada Android. Vínculo opcional para consultar e atualizar apenas as regras. |

O modo **Filtrar** procura títulos e classificações numéricas no texto que cada aplicativo disponibiliza à acessibilidade do Android. Ao identificar uma restrição, o serviço tenta voltar à tela inicial. Imagens, títulos abreviados e telas sem classificação podem passar. Recomendações e outros textos visíveis podem disparar uma saída indevida. A interface de cada plataforma muda com o tempo.

**Bloquear** tenta impedir a abertura do aplicativo inteiro. **Liberar** suspende as regras dele, inclusive a pausa. O Farol não altera perfis nas plataformas, não remove títulos do catálogo e não impede desinstalação, uso pelo navegador, respostas por notificações ou reprodução em segundo plano. O bloqueio de SMS pode afetar mensagens importantes. Combine um meio de contato alternativo.

## Atualizar o Farol

Esta prévia é dedicada à validação técnica. Mantenha a versão lançada nos dispositivos da família. Na atualização de teste, a 0.5 migra o verificador do PIN, regras e lugares para armazenamento cifrado. Os vínculos antigos são descartados. Não desinstale para atualizar. O retorno à 0.4 não recupera esses dados. Se houver alerta de segurança, pare e mantenha o Play Protect ligado.

A partir da 0.4.0-alpha.3, ao abrir o painel com o PIN, o Farol consulta o GitHub se tiverem passado 24 horas desde a última verificação bem-sucedida. Em caso de falha, pode tentar novamente na próxima abertura após uma hora. O aviso aparece no Início quando há uma nova versão. Em **Família → Atualizações**, veja a versão instalada, a data da consulta e o botão **Verificar agora**. É possível desligar a consulta automática em cada aparelho.

O canal de testes inclui prévias. A consulta procura o APK oficial nas 30 publicações mais recentes. O responsável decide quando abrir a página da versão, baixar o APK e confirmar a instalação no Android.

## Primeira configuração

1. Para conhecer os controles sem instalar nada, abra [a interface de demonstração](app/src/main/assets/index.html) no navegador após baixar o arquivo. A simulação não altera o dispositivo.
2. Use um emulador descartável com Android 8 ou superior e dados fictícios. O APK desta branch destina-se à validação. Se o sistema ou a supervisão familiar impedir a instalação ou a acessibilidade, mantenha as proteções do aparelho.
3. O responsável cria um PIN de seis números. Guarde-o em segurança. Não há recuperação pela internet.
4. Revise as abas **Início**, **Mídia**, **Títulos** e **Conversas** antes de ativar as regras. O valor 14+ permite uma indicação 12+ por idade, mas um título bloqueado manualmente continua restrito.
5. Explique o funcionamento à criança. Em **Família → Este é o celular da criança**, leia a divulgação de uso de dados. Se concordar, autorize o serviço e abra a acessibilidade do Android. Conceda essa permissão apenas no aparelho que receberá os limites. Confira o estado ao voltar.
6. Faça os [testes funcionais](CONTRIBUTING.md) antes de usar. Para desativar, suspenda as regras, revogue o vínculo e desligue o serviço no Android.

## Vincular os dois celulares

A versão 0.5 precisa estar nos dois aparelhos de teste. Internet e Wi-Fi local são modos separados. No Wi-Fi, informe também o endereço exibido. Não exponha portas na internet.

1. No aparelho supervisionado, abra **Família → Este é o celular da criança**. Ative as duas etapas e escolha como o responsável poderá acessar as regras. Prefira **Convidar só para consulta** quando não precisar de edição.
2. No outro aparelho, abra **Família → Este é meu celular**. Escolha o mesmo modo, informe um apelido sem dados pessoais, digite o convite e solicite acesso. Mantenha ambos os painéis abertos.
3. Confira o nome e o tipo de acesso nos dois aparelhos. Digite os seis números mostrados ao responsável no aparelho supervisionado e aprove. No outro aparelho, toque em **Concluir vínculo**. O convite aceita uma solicitação e expira em dois minutos. Se não concluir, confira os autorizados antes de repetir.
4. Em **Família → Privacidade e segurança**, consulte a última alteração, revogue cada aparelho separadamente ou remova lugares após encerrar o SOS. O limite é de três responsáveis no mesmo modo de rede. Cada responsável guarda um vínculo por vez. Esquecer localmente não revoga o acesso na origem.
5. A biometria opcional exige Android 11 ou posterior e biometria forte cadastrada. Use somente no aparelho pessoal do adulto. No supervisionado, use o PIN exclusivo do Farol. Confira os [limites e cuidados](SECURITY.md).

## Farol SOS

O controle das regras não inicia a localização. Cada sessão tem outro código.

1. No telefone que compartilhará a posição, abra **Farol SOS → Criança** e autorize a localização precisa e os avisos do Android. Depois das permissões, entre novamente com o PIN. Escolha a conexão e a duração de 1, 4, 8, 12 ou 24 horas, um horário de término no mesmo dia ou até encerrar. Confirme o compartilhamento e toque em **Iniciar compartilhamento**.
2. No outro Android, abra **Farol SOS → Responsável**. Escolha a mesma conexão e use o código SOS. Confira se há contato confirmado e se a posição é recente. Quem souber o código poderá acompanhar a sessão.
3. Com um raio escolhido, salve os pontos de Casa, Escola ou Outro local enquanto estiver lá. O centro inicial da sessão também gera aviso de saída. Para apagar pontos, use os controles em **Meus lugares**. O aviso de bateria ocorre em 20% ou menos e volta a ser ativado quando a carga chega a 25%.
4. Para parar de compartilhar, toque em **Encerrar** no aviso ou no aparelho de origem, mesmo sem PIN. Somente fechar o acompanhamento no aparelho do responsável não encerra a origem.

O Android pode interromper o serviço, especialmente o acompanhamento em segundo plano no Android 15 e posteriores. Após três minutos sem contato, o painel do responsável encerra o acompanhamento. Perda de sinal, imprecisão do GPS e limitações da cota gratuita podem atrasar ou impedir avisos. A detecção de queda é experimental. O Farol não chama o serviço de emergência, não liga câmera ou microfone a distância e não envia vídeos. Mantenha um meio alternativo de contato.

## Compilar e testar

Use Android Studio com JDK 17 e SDK 35 para compilar a pasta raiz. Pelo terminal, use Gradle compatível com o plugin da raiz e execute `gradle :app:assembleDebug`. Uma compilação própria exige uma chave própria. Use um emulador descartável.

- O fluxo de verificação usa o SDK do Android, a assinatura, os testes Java e um emulador.
- Com Node 20 ou posterior, rode `node relay/test.mjs` e `node test/interface.cjs`.
- Para testar a conexão, compile o projeto e os testes com android.jar. Rode `br.familia.farol.RelayTest` com o parâmetro `--cloudflare` somente no ambiente autorizado. São enviadas mensagens fictícias.
- Para hospedar o próprio serviço, aplique `relay/schema.sql` em um D1 dedicado, associe a variável `DB` ao Worker de `relay/worker.mjs`, configure a limpeza agendada e ajuste o endereço HTTPS fixo em `Relay.java` nos dois aparelhos. O limite de requisições é local a cada instância e pode falhar sob carga. Antes de ampliar a distribuição, faça uma auditoria e reavalie as cotas.

## Controles complementares
 O teste de armazenamento e autorizações está em `test/SecurityTest.java`. Execute `br.familia.farol.SecurityTest` com as classes compiladas e android.jar no classpath.
- [Family Link](https://support.google.com/families/answer/7103028?hl=pt-BR) para restringir aplicativos inteiros.
- [YouTube Kids](https://support.google.com/youtubekids/answer/6172308?hl=pt-BR) para aprovar conteúdos individualmente.
- [Roblox](https://en.help.roblox.com/hc/pt-br/articles/30428310121620) para restringir jogos na conta vinculada.
- [Netflix](https://help.netflix.com/pt/node/114276) e [Prime Video](https://www.primevideo.com/-/pt/help/?nodeId=G26NRYUT8ATMMZRB) para aplicar os controles das próprias contas.
