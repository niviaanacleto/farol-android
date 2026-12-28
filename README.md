# Farol para Android

Controle familiar para vídeos, séries, animes, jogos e conversas. O responsável pode ajustar as regras no próprio celular da criança ou em outro Android pelo Wi-Fi local ou pela internet com Tailscale.

**0.2.0-alpha.1 · versão experimental.** Ainda não validada em celulares reais. Para os primeiros testes, use aparelhos de adultos, perfis de teste e conteúdo adequado. Mantenha os controles parentais das plataformas.

[Baixar a versão de teste](https://github.com/niviaanacleto/farol-android/releases/tag/v0.2.0-alpha.1) · [Como contribuir](CONTRIBUTING.md) · [Enviar uma sugestão](https://github.com/niviaanacleto/farol-android/issues/new) · [Privacidade e segurança](SECURITY.md)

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

## Primeira configuração

1. Para conhecer os controles sem instalar nada, abra [a interface de demonstração](app/src/main/assets/index.html) no navegador após baixar o arquivo. A simulação não altera o dispositivo.
2. Use o APK da seção Releases em um Android de teste, versão 8 ou posterior. Se o sistema ou a supervisão familiar impedir a instalação ou a acessibilidade, mantenha as proteções do aparelho.
3. O responsável cria um PIN de seis números. Guarde-o em segurança. Não há recuperação pela internet.
4. Revise as abas **Início**, **Mídia**, **Títulos** e **Conversas** antes de ativar as regras. O valor 14+ permite uma indicação 12+ por idade, mas um título bloqueado manualmente continua restrito.
5. Explique o funcionamento à criança. Em **Família → Este é o celular da criança**, leia a divulgação de uso de dados. Se concordar, autorize o serviço e abra a acessibilidade do Android. Conceda essa permissão apenas no aparelho que receberá os limites. Confira o estado ao voltar.
6. Faça os [testes funcionais](CONTRIBUTING.md) antes de usar. Para desativar, suspenda as regras, revogue o vínculo e desligue o serviço no Android.

## Administrar pela internet

Use o Farol 0.2 nos dois celulares. Nesta versão o acesso entre redes diferentes depende do [Tailscale para Android](https://tailscale.com/docs/install/android), um serviço externo de VPN. Ele requer uma conta e conexão ativa. O Android normalmente mantém apenas uma VPN por perfil. Antes de usar, confira se outro recurso de proteção já depende de VPN.

1. Conecte os aparelhos à mesma rede privada de teste do Tailscale. Prefira uma rede reservada à família. Restrinja o acesso entre aparelhos ao necessário. Não divulgue convites ou credenciais.
2. Mantenha o Tailscale conectado e o Farol incluído na VPN em ambos. No celular da criança, em **Família → Este é o celular da criança**, selecione **Internet** e toque em **Gerar código de vínculo**.
3. No seu celular, crie o seu PIN e abra **Família → Este é meu celular → Internet**. Digite o endereço IPv4 exibido no outro aparelho e o código de 22 caracteres. Toque em **Carregar regras da criança**.
4. Confira a faixa de edição remota. Atualize uma regra e aguarde a confirmação. Se as regras tiverem mudado no outro aparelho, abra **Família → Atualizar regras** antes de tentar de novo.
5. Sem conexão, as últimas regras recebidas continuam no aparelho enquanto o serviço estiver ativo. Mudanças sem confirmação devem ser conferidas após reconectar. Não há fila de comandos em nuvem.

No modo **Wi-Fi local**, os dois aparelhos devem estar na mesma rede doméstica de confiança, sem VPN ativa. Se outra proteção exigir VPN, mantenha-a e use a edição local com PIN. Para mudar o tipo de conexão, revogue o vínculo e gere outro. O código e o endereço são privados. Não abra portas no roteador.

## Compilar e testar

O projeto usa Android Gradle Plugin 8.7.3, JDK 17, Gradle 8.9 e Android SDK 35. Abra a raiz no Android Studio ou use o Gradle instalado localmente. A distribuição do Gradle e sua chave de assinatura são externas ao projeto.

```sh
gradle :app:assembleDebug
javac -encoding UTF-8 --release 8 -d testes app/src/main/java/br/familia/farol/Policy.java test/PolicyTest.java
java -cp testes br.familia.farol.PolicyTest
```

O APK experimental foi montado localmente com Java e ferramentas auxiliares, sem o SDK oficial disponível no ambiente da primeira compilação. A estrutura e a assinatura foram verificadas localmente. O fluxo oficial do Android Studio, a instalação em aparelho, os bloqueios reais e a comunicação entre duas redes ainda precisam de validação. Uma compilação local terá outra assinatura.

## Controles complementares

- [Family Link](https://support.google.com/families/answer/7103028?hl=pt-BR) para restringir aplicativos inteiros.
- [YouTube Kids](https://support.google.com/youtubekids/answer/6172308?hl=pt-BR) para aprovar conteúdos individualmente.
- [Roblox](https://en.help.roblox.com/hc/pt-br/articles/30428310121620) para restringir jogos na conta vinculada.
- [Netflix](https://help.netflix.com/pt/node/114276) e [Prime Video](https://www.primevideo.com/-/pt/help/?nodeId=G26NRYUT8ATMMZRB) para aplicar os controles das próprias contas.
