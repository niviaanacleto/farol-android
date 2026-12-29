# Privacidade e segurança

Esta é uma versão experimental para avaliação técnica, sem auditoria independente. Use inicialmente dispositivos e perfis de teste de adultos. Não dependa do aplicativo como único meio de supervisão.

## Permissões

- A acessibilidade é uma permissão ampla. O Farol limita os eventos a pacotes especificados no projeto. Nas conversas, a decisão usa o pacote e o evento de abertura. Em mídia e jogos com filtro, o texto disponível na tela é comparado com regras no próprio aparelho. Campos de senha, campos editáveis e algumas áreas identificáveis de comentários são ignorados. A identificação pode falhar.
- O serviço não mantém histórico de reprodução, mensagens, imagens, localização ou gravações. Em uma pausa, verifica o pacote ativo para interromper apps cobertos pelas regras.
- A permissão de internet e a consulta ao estado de rede permitem vincular outro aparelho. A interface incorporada não faz carregamentos de rede. O Farol não utiliza um servidor próprio de contas ou de histórico.

## Sessão SOS

O compartilhamento é opcional, exige início local, PIN, acesso à localização precisa durante o uso e notificações habilitadas. A sessão usa serviço em primeiro plano e um segredo temporário separado para a sessão de localização. Qualquer pessoa que tenha o segredo e acesso à internet ou à rede local correspondente pode consultar a sessão e solicitar uma resposta. Para invalidá-lo, encerre no celular de origem. Não publique códigos, IPs, fotos ou posições em relatos.

Os locais escolhidos manualmente ficam no armazenamento privado do aparelho de origem até serem apagados. A localização mais recente, centro, precisão, carga da bateria e indicadores da sessão ficam em memória. Não há histórico de trajetos. O sistema pode reter notificações. O app de mapas recebe coordenadas apenas por escolha local. Câmera, galeria e eventuais backups do dispositivo têm políticas próprias. O Farol não solicita acesso à câmera ou microfone, não envia mídia e não aceita comandos remotos para abrir a câmera. Qualquer pessoa com o aparelho desbloqueado pode encerrar o compartilhamento ou acionar e responder ao SOS. Não há garantia de identidade de quem respondeu.

## Proteção local na 0.5

Regras, lugares, verificador do PIN, tentativas e vínculos ficam em arquivo privado cifrado com AES-GCM, chave do Android Keystore, escrita atômica e conferência de leitura. A pasta fica fora do backup do app. A migração descarta credenciais antigas e só limpa as preferências após conferir o arquivo novo. Não há garantia de eliminação física de cópias anteriores. Se a chave ou o arquivo ficarem indisponíveis, o painel recusa o acesso. Confira o espaço, feche e reabra o app e confirme o estado da proteção. Não apague o armazenamento se quiser preservar os dados. Não há recuperação da chave em nuvem.

A biometria é opcional e restrita ao aparelho não supervisionado com Android 11 ou superior. Qualquer biometria forte cadastrada pode autorizar. Troque o PIN para desativar o recurso e revise os cadastros no sistema. A autenticação do painel não impede desinstalação nem protege contra comprometimento do Android.

## Leitura de convites na 0.5.0-alpha.2

O botão Ler QR Code usa o [Google Code Scanner](https://developers.google.com/ml-kit/vision/barcode-scanning/code-scanner). A leitura é iniciada pelo responsável e o Farol não pede permissão direta de câmera. O serviço pode precisar baixar o módulo na primeira leitura. Sem o leitor, use a digitação manual. O app aceita apenas o formato de convite do Farol e não abre links do QR. Se o Android tirar o painel do primeiro plano, desbloqueie-o para recuperar o resultado temporário. A leitura não autoriza o vínculo sozinha.

## Vínculo das regras

O convite de dois minutos permite uma solicitação. O responsável deve conferir o apelido e o acesso nos dois painéis, digitar o código de confirmação no aparelho supervisionado e finalizar no outro celular. Três erros cancelam o pedido. Cada autorização usa credencial distinta. A consulta não permite gravar. O aparelho supervisionado registra localmente a origem e a hora da última mudança, sem histórico. Uma versão de regras desatualizada é recusada em edições remotas.

### Conexão pela internet

A entrega usa HTTPS e mensagens cifradas com AES-GCM. O vínculo usa um par temporário RSA-OAEP para entregar a credencial individual. O PIN não circula. O QR de regras contém o convite e o QR do SOS contém o segredo da sessão. Fotos, leitores externos e a área de transferência podem expô-los. Prefira digitar os códigos.

O Worker na Cloudflare processa endereços de rede, horários, volume e identificadores opacos. O D1 recebe texto cifrado com validade para leitura de 40 segundos. Cada retirada consome a mensagem. A limpeza remove registros vencidos nas próximas gravações ou quando houver disparo agendado. Metadados e cópias de recuperação da infraestrutura podem durar mais. O serviço depende de cota compartilhada e pode sofrer indisponibilidade. Não há garantia de entrega, exclusividade do leitor ou disponibilidade contínua.

No Wi-Fi local as mensagens usam conexão direta. Não exponha as portas 41917 e 41918 na internet.

Em caso de perda, revogue o acesso no aparelho supervisionado, encerre também qualquer SOS compartilhado e confira os demais vínculos. A revogação cancela convites pendentes e impede novos pedidos com a credencial antiga. Não desfaz consultas ou alterações já processadas. Para excluir tudo, primeiro encerre as sessões e revogue os vínculos. Limpar o armazenamento no Android também remove o PIN e as regras.

## Verificação de versões

Após o desbloqueio local do painel, o Farol pode consultar por HTTPS as versões públicas do repositório em api.github.com. O GitHub recebe dados técnicos da conexão, como o endereço IP e o identificador genérico Farol-Android. A consulta não inclui PIN, localização, regras, códigos de vínculo, conta, identificador do aparelho nem versão instalada. O resultado, os horários e a preferência ficam no próprio aparelho. Desative a verificação automática em **Família → Atualizações**.

A consulta não segue redirecionamentos e só reconhece anúncios com o endereço esperado do APK no repositório oficial. Abrir a página da versão depende da ação do responsável. A instalação é confirmada no Android. Se houver alerta de segurança, interrompa a instalação e mantenha o Play Protect ativo.

## Comunicação de falhas

Não divulgue dados de terceiros, credenciais ou detalhes de exploração em issues, comentários ou pull requests. Se a aba Security oferecer um canal de relatório privado, use-o. Se não estiver disponível, abra uma solicitação genérica pedindo um canal reservado, sem descrever o problema em público.
