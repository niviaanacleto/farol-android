# Privacidade e segurança

Esta é uma versão experimental para avaliação técnica, sem auditoria independente. Use inicialmente dispositivos e perfis de teste de adultos. Não dependa do aplicativo como único meio de supervisão.

## Permissões

- A acessibilidade é uma permissão ampla. O Farol limita os eventos a pacotes especificados no projeto. Nas conversas, a decisão usa o pacote e o evento de abertura. Em mídia e jogos com filtro, o texto disponível na tela é comparado com regras no próprio aparelho. Campos de senha, campos editáveis e algumas áreas identificáveis de comentários são ignorados. A identificação pode falhar.
- O serviço não mantém histórico de reprodução, mensagens, imagens, localização ou gravações. Em uma pausa, verifica o pacote ativo para interromper apps cobertos pelas regras.
- A permissão de internet e a consulta ao estado de rede permitem vincular outro aparelho. A interface incorporada não faz carregamentos de rede. O Farol não utiliza um servidor próprio de contas ou de histórico.

## Sessão SOS

O compartilhamento é opcional, exige início local, PIN, acesso à localização precisa durante o uso e notificações habilitadas. A sessão usa serviço em primeiro plano e um segredo temporário separado para a porta TCP 41918. Não exponha essa porta. Qualquer pessoa que tenha o segredo e acesso à rede pode consultar a sessão e solicitar uma resposta. Para invalidá-lo, encerre no celular de origem. Não publique códigos, IPs, fotos ou posições em relatos.

A localização mais recente, centro, precisão, carga da bateria e indicadores da sessão ficam em memória. Não há histórico de trajetos. O sistema pode reter notificações. O app de mapas recebe coordenadas apenas por escolha local. Câmera, galeria e eventuais backups do dispositivo têm políticas próprias. O Farol não solicita acesso à câmera ou microfone, não envia mídia e não aceita comandos remotos para abrir a câmera. Qualquer pessoa com o aparelho desbloqueado pode encerrar o compartilhamento ou acionar e responder ao SOS. Não há garantia de identidade de quem respondeu.

## Vínculo das regras

A geração de um código é opcional. As regras, a faixa etária, os títulos digitados, os horários e o estado da configuração são dados privados da família. O aparelho armazena as configurações, o verificador do PIN e os dados de vínculo no armazenamento privado do app. O segredo do vínculo permanece no aparelho até a revogação ou limpeza. O PIN não é transmitido.

O modo Internet usa a rede privada do Tailscale. O Farol verifica uma VPN ativa e uma faixa IPv4 compatível. Isso não autentica o fornecedor da VPN por si só. As regras são protegidas adicionalmente com AES-GCM e um segredo aleatório compartilhado. O Tailscale tem seus próprios termos e política de privacidade. Não use redes compartilhadas com desconhecidos, não encaminhe a porta TCP 41917 na internet e não publique o endereço ou o código.

Quem possuir o código e acesso à rede poderá ler e alterar as regras. Em caso de perda, use **Revogar vínculo** no aparelho supervisionado. Remover os dados do aparelho do responsável não invalida a autorização no outro dispositivo. A pausa e o PIN não impedem a desinstalação nem a desativação do serviço.

## Comunicação de falhas

Não divulgue dados de terceiros, credenciais ou detalhes de exploração em issues, comentários ou pull requests. Se a aba Security oferecer um canal de relatório privado, use-o. Se não estiver disponível, abra uma solicitação genérica pedindo um canal reservado, sem descrever o problema em público.
