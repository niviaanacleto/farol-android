# Farol para Android

Controle familiar para vídeos, séries, animes, jogos e conversas. O responsável pode ajustar as regras no próprio celular da criança ou em outro Android pelo Wi-Fi local ou pela internet com Tailscale.

**0.3.1-play.1 · preparação para a Google Play, sem envio à loja.** Ainda não validada em celulares reais. Para os primeiros testes, use aparelhos de adultos, perfis de teste e conteúdo adequado. Mantenha os controles parentais das plataformas.

[Baixar a versão anterior 0.3 no GitHub](https://github.com/niviaanacleto/farol-android/releases/tag/v0.3.0-alpha.1) · [Como contribuir](CONTRIBUTING.md) · [Enviar uma sugestão](https://github.com/niviaanacleto/farol-android/issues/new) · [Privacidade e segurança](SECURITY.md)

## Antes de enviar à Google Play

Esta branch prepara o código 4 para Android 16. O AAB de verificação não é assinado. Não publique o artefato de CI na loja. Escolha a identidade de assinatura, revise a [minuta de privacidade](privacidade.html), substitua as pendências de contato também no HTML do app e disponibilize uma página pública estável. Os filtros exigem autorização local, o aviso contínuo e a permissão de acessibilidade. O SOS requer notificações e, no aparelho de origem, localização precisa. Confira o app em dois aparelhos físicos, valide o público-alvo e as declarações antes de solicitar a revisão.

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

## Farol SOS · teste com dois adultos

O SOS é opcional e independente dos filtros. Comece com dois adultos em local seguro. Não provoque quedas para testar. Experimente primeiro os avisos na prévia HTML. O aplicativo não faz chamadas de emergência e não foi validado para uso como dispositivo de segurança.

1. Configure um PIN em cada celular. Em **Família → Farol SOS → Criança**, combine o compartilhamento com a pessoa que vai levar o celular. Autorize a localização precisa durante o uso e as notificações. Por segurança, o PIN pode ser solicitado ao voltar. Não é necessário conceder acessibilidade para o SOS.
2. Selecione a mesma rede Wi-Fi de confiança ou use o Tailscale nos dois celulares. Escolha um raio de 150, 300, 500 ou 1.000 metros, ou desligue o aviso de saída. Toque em **Compartilhar por 1 hora**. A primeira posição válida vira o centro. Espere a confirmação da posição antes de sair.
3. No segundo aparelho, abra **Família → Farol SOS → Responsável**. Autorize notificações e digite o endereço e o código de 22 caracteres exibidos no fim do painel do primeiro. Confirme **Conectado** nos dois. Os dados são consultados aproximadamente a cada seis segundos enquanto a conexão está disponível.
4. No primeiro celular, use **Fechar painel**. Os botões **SOS · Pedir ajuda**, **Estou bem** e **Encerrar compartilhamento** ficam disponíveis sem o PIN do responsável, após abrir o app e desbloquear o Android. O pedido também pode abrir a câmera do sistema. O usuário inicia e salva o vídeo no app de câmera. O Farol não grava, amplifica nem transmite som ou vídeo.
5. No segundo celular, use **Perguntar se está tudo bem** para solicitar uma resposta. Confira a hora do último contato e os contadores. A confirmação do SOS indica recepção pelo outro celular, sem garantir leitura humana. O mapa só é aberto por toque e entrega as coordenadas ao aplicativo de mapas.
6. Encerre nos dois aparelhos. Cada sessão termina em até uma hora e o código só vale durante a sessão de origem. Encerrar no responsável para a consulta naquele aparelho. Para revogar o código, encerre no aparelho que compartilha.

### Como interpretar os avisos

- **Possível queda do celular** exige baixa aceleração, impacto e cerca de três segundos de repouso. Há 30 segundos para tocar em **Estou bem** antes do aviso remoto. É uma heurística experimental sobre o aparelho. Pode falhar ou gerar falsos alarmes.
- **Saída da área** exige leituras externas com pelo menos dez segundos de intervalo, descontando a incerteza do centro e da posição. Leituras com erro acima de 50 metros são descartadas.
- **Sem posição** indica dois minutos sem localização confiável, inclusive se a sessão ainda não obteve a primeira posição. **Sem conexão** indica 45 segundos sem contato autenticado, inclusive por troca de rede, fim da sessão ou mudança de IP. Não prova que houve perigo.
- Suspensão do Android, economia de bateria, ausência de sensores, GPS ruim ou notificações bloqueadas podem atrasar ou impedir avisos. Se os dispositivos se reconectarem na mesma sessão, contadores permitem recuperar avisos. Sem sessão ou sem conexão, não conte com entrega. Use sempre um meio de contato alternativo.

## Primeira configuração

1. Para conhecer os controles sem instalar nada, abra [a interface de demonstração](app/src/main/assets/index.html) no navegador após baixar o arquivo. A simulação não altera o dispositivo.
2. Use o APK da seção Releases em um Android de teste, versão 8 ou posterior. Se o sistema ou a supervisão familiar impedir a instalação ou a acessibilidade, mantenha as proteções do aparelho.
3. O responsável cria um PIN de seis números. Guarde-o em segurança. Não há recuperação pela internet.
4. Revise as abas **Início**, **Mídia**, **Títulos** e **Conversas** antes de ativar as regras. O valor 14+ permite uma indicação 12+ por idade, mas um título bloqueado manualmente continua restrito.
5. Explique o funcionamento à criança. Em **Família → Este é o celular da criança**, leia a divulgação de uso de dados. Se concordar, autorize o serviço e abra a acessibilidade do Android. Conceda essa permissão apenas no aparelho que receberá os limites. Confira o estado ao voltar.
6. Faça os [testes funcionais](CONTRIBUTING.md) antes de usar. Para desativar, suspenda as regras, revogue o vínculo e desligue o serviço no Android.

## Administrar pela internet

Use o Farol 0.3 nos dois celulares. Nesta versão o acesso entre redes diferentes depende do [Tailscale para Android](https://tailscale.com/docs/install/android), um serviço externo de VPN. Ele requer uma conta e conexão ativa. O Android normalmente mantém apenas uma VPN por perfil. Antes de usar, confira se outro recurso de proteção já depende de VPN.

1. Conecte os aparelhos à mesma rede privada de teste do Tailscale. Prefira uma rede reservada à família. Restrinja o acesso entre aparelhos ao necessário. Não divulgue convites ou credenciais.
2. Mantenha o Tailscale conectado e o Farol incluído na VPN em ambos. No celular da criança, em **Família → Este é o celular da criança**, selecione **Internet** e toque em **Gerar código de vínculo**.
3. No seu celular, crie o seu PIN e abra **Família → Este é meu celular → Internet**. Digite o endereço IPv4 exibido no outro aparelho e o código de 22 caracteres. Toque em **Carregar regras da criança**.
4. Confira a faixa de edição remota. Atualize uma regra e aguarde a confirmação. Se as regras tiverem mudado no outro aparelho, abra **Família → Atualizar regras** antes de tentar de novo.
5. Sem conexão, as últimas regras recebidas continuam no aparelho enquanto o serviço estiver ativo. Mudanças sem confirmação devem ser conferidas após reconectar. Não há fila de comandos em nuvem.

No modo **Wi-Fi local**, os dois aparelhos devem estar na mesma rede doméstica de confiança, sem VPN ativa. Se outra proteção exigir VPN, mantenha-a e use a edição local com PIN. Para mudar o tipo de conexão, revogue o vínculo e gere outro. O código e o endereço são privados. Não abra portas no roteador.

## Compilar e testar

O projeto usa Android Gradle Plugin 8.10.1, JDK 17, Gradle 8.11.1 e Android SDK 36. Abra a raiz no Android Studio ou use o Gradle instalado localmente. A distribuição do Gradle e sua chave de assinatura são externas ao projeto.

```sh
gradle :app:assembleDebug :app:bundleRelease
javac -encoding UTF-8 --release 8 -d testes app/src/main/java/br/familia/farol/Policy.java test/PolicyTest.java
java -cp testes br.familia.farol.PolicyTest
javac -encoding UTF-8 --release 8 -d testes app/src/main/java/br/familia/farol/SafetyLogic.java test/SafetyTest.java
java -cp testes br.familia.farol.SafetyTest
```

O APK experimental foi montado localmente com Java e ferramentas auxiliares, sem o SDK oficial disponível no ambiente da primeira compilação. A estrutura e a assinatura foram verificadas localmente. Consulte Actions para o resultado do emulador. O teste em aparelhos físicos, os bloqueios reais e a comunicação entre duas redes ainda precisam de validação. Uma compilação local terá outra assinatura.

## Controles complementares

- [Family Link](https://support.google.com/families/answer/7103028?hl=pt-BR) para restringir aplicativos inteiros.
- [YouTube Kids](https://support.google.com/youtubekids/answer/6172308?hl=pt-BR) para aprovar conteúdos individualmente.
- [Roblox](https://en.help.roblox.com/hc/pt-br/articles/30428310121620) para restringir jogos na conta vinculada.
- [Netflix](https://help.netflix.com/pt/node/114276) e [Prime Video](https://www.primevideo.com/-/pt/help/?nodeId=G26NRYUT8ATMMZRB) para aplicar os controles das próprias contas.
