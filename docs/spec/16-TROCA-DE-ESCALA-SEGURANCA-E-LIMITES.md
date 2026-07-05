# Troca de Escala - Segurança e Limites

## Riscos conhecidos

### Nome Microsoft diferente da planilha

O `displayName` da conta Microsoft pode não bater com o nome da planilha. Pode haver acentos, abreviações, sobrenomes em ordem diferente ou nomes compostos.

Mitigação:

- usar e-mail como identidade principal;
- usar `displayName` apenas como apoio;
- manter fallback manual para associação com a escala.

### Troca de aparelho

O usuário pode trocar de aparelho, reinstalar o app ou entrar em outro celular.

Mitigação:

- manter solicitações no backend;
- vincular device token ao e-mail logado;
- não depender de armazenamento local para histórico compartilhado.

### FCM pode falhar

Push notification não é garantia de entrega imediata.

Mitigação:

- tratar push como aviso;
- sempre consultar Firestore ao abrir Solicitações/Aprovações;
- exibir estados atualizados mesmo sem push.

### Offline

App offline pode não ver alterações imediatamente.

Mitigação:

- mostrar estados de carregamento e erro;
- não prometer envio quando a gravação no backend falhar;
- sincronizar ao voltar a conexão.

### Planilha oficial não muda automaticamente

A aprovação no app não altera a escala oficial `.xls`.

Mitigação:

- deixar isso claro na spec e na implementação;
- coordenador continua responsável por efetivar a alteração no processo oficial;
- automação da planilha fica para fase futura.

## Regras de segurança

- identidade principal é o e-mail/UPN Microsoft;
- não confiar apenas no nome escolhido manualmente;
- não salvar senha;
- não expor token;
- não logar token, authorization code, refresh token ou access token;
- não colocar segredo Firebase Admin no app;
- não colocar App Secret no Android;
- não confiar em lista de coordenadores apenas no app para autorizar mudança sensível;
- Cloud Functions devem executar ações sensíveis quando possível;
- Firestore rules devem impedir alteração indevida;
- usuário comum não pode aprovar como coordenador;
- ADM não deve virar coordenador automaticamente só por ser ADM.

Se a primeira versão usar Firebase Auth anônimo, ela deve ser tratada como etapa inicial e não como segurança final para aprovações. A evolução segura deve validar a identidade Microsoft e o papel de coordenador no backend.

## Limites da primeira versão

Na primeira versão:

- troca aprovada não edita a planilha automaticamente;
- coordenador ainda precisa efetivar no processo oficial;
- se nome não casar automaticamente, usuário escolhe nome manualmente;
- não há chat interno;
- não há anexos;
- não há assinatura digital;
- não há integração com sistema de RH;
- não há garantia de push em tempo real;
- não há migração da escala inteira para banco;
- não há alteração automática da escala oficial após aprovação.

## Backend é obrigatório para comunicação confiável

Sem backend seguro, um app não consegue avisar outro app de forma confiável. O estado compartilhado precisa estar fora do aparelho, em um serviço centralizado.

Por isso, a troca de escala não deve ser implementada apenas com armazenamento local.
