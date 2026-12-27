# Política de Privacidade — SlabYard

**Data de Vigência:** 01/04/2026  
**Desenvolvedor:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Endereço Registrado:** 89 Queens Head Road, Birmingham, Reino Unido

O SlabYard (`com.northfield.slabyard`) foi desenvolvido como uma ferramenta offline-first para cálculo de volumes de concreto, armações e propostas de concretagem. Minimizamos a coleta de dados e não incluímos SDKs de publicidade de terceiros ou rastreadores analíticos.

## 1. Armazenamento Local no Dispositivo
- Canteiros de obras, cálculos de lajes/fundações, predefinições de usinas e timbres de propostas da empresa são armazenados localmente em seu dispositivo usando o Android Room e o Jetpack DataStore.
- As calculadoras principais, malhas de armadura, exportações CSV/JSON/PDF, widget de tela inicial e notificações do Temporizador funcionam com zero conexão de internet e sem criação obrigatória de conta.

## 2. Sincronização em Nuvem e Autenticação Opcionais
- Se você escolher explicitamente **Entrar com o Google** em *Sync & Pro*, o SlabYard utiliza o Android Credential Manager e a Autenticação do Firebase (`fleet-02-maani`, inquilino `slab-yard-te4h5`) exclusivamente para autenticar sua conta de empreiteiro.
- Ao tocar em **Enviar Backup** ou **Baixar Backup**, os livros de projetos e predefinições são sincronizados com o banco de dados Cloud Firestore isolado (`slab-yard`) vinculado ao seu ID de usuário autenticado (`users/{uid}/projects`).

## 3. Levantamento Opcional por IA (Foto para Lançamento)
- Quando usuários Pro acionam **Escanear Foto do Croquis** via Seletor de Fotos do Android, a imagem selecionada é enviada via Firebase AI Logic (`gemini-2.5-flash`) exclusivamente para extrair dimensões de concreto, espaçamento de vergalhões e preços no seu clipboard de campo.
- O SlabYard não solicita permissões de fotos em segundo plano (`READ_MEDIA_IMAGES` não é solicitado; apenas acesso URI do Seletor de Fotos para a foto escolhida).

## 4. Faturamento do Google Play
- Atualizações opcionale Pro (`slabyard_pro_monthly`, `slabyard_pro_yearly`, `slabyard_pro_lifetime`) são processadas exclusivamente pela Biblioteca de Faturamento do Google Play. A Northfield Software LTD nunca recebe ou armazena os dados do seu cartão de pagamento.

## 5. Notificações
- A permissão de notificação (`POST_NOTIFICATIONS`) é solicitada apenas ao iniciar o Temporizador de Lançamento opcional para alertá-lo durante a entrega de concreto e janelas de pega.

## 6. Exclusão de Dados e Contato
- Você pode sair da conta ou excluir entradas de obra no aplicativo a qualquer momento. Para solicitar a exclusão de registros em nuvem opcionais, envie um e-mail para `maanindersinghsidhu@gmail.com`.
