# Saldo RU

App Android para controlar o saldo de tickets do Restaurante Universitário: registra almoços, jantares e recargas, mostra o histórico num calendário e lembra de registrar a refeição.

> Projeto independente, feito por um estudante. Não tem vínculo oficial com a universidade nem com a administração do RU. O saldo mostrado é o que você registra no app, não o do sistema da universidade.

![Telas do Saldo RU: início, histórico e estatísticas no tema claro; início e histórico no tema escuro; ajustes](docs/telas.png)

*Telas com dados de exemplo.*

## Baixar e instalar

1. No celular, abra a página da [versão mais recente](https://github.com/rescarneiro/saldo_ru/releases/latest) e toque em **Saldo-RU.apk** (em *Assets*).
2. Abra o arquivo baixado. Na primeira vez, o Android pede para permitir a instalação de apps pelo navegador ou pelo gerenciador de arquivos: autorize.
3. O Play Protect pode avisar que o app é desconhecido, porque não vem da Google Play. Toque em **Instalar mesmo assim** (ou em *Mais detalhes* e depois nessa opção).
4. Ao abrir o app, toque em **Corrigir** e informe o seu saldo atual de tickets.

Requisito: Android 7.0 ou mais recente.

**Atualizações:** quando sai uma versão nova, o app mostra um aviso na tela inicial. Toque em **Baixar**, abra o arquivo e instale por cima: os registros são mantidos. Também dá para verificar em Ajustes → Sobre → Verificar atualizações.

**Privacidade:** os registros ficam no seu celular (e no backup automático do Android na sua conta Google, se ele estiver ativado). O app não tem conta, não envia dados e só acessa a internet para verificar se há versão nova no GitHub. O QR code da carteirinha é guardado da mesma forma; a leitura pela câmera usa o leitor do Google Play Services, que entrega ao app apenas o conteúdo do código (o app não pede permissão de câmera).

## Funções

O botão **?** no topo abre "Como funciona", com explicações sobre o app e a origem do calendário. Na primeira abertura, três passos de boas-vindas pedem o saldo atual, o QR code e os lembretes. Tudo pode ser mudado depois em Ajustes. Em Ajustes → Sobre há um botão para enviar sugestões ou relatar erros.


- **QR code da carteirinha:** leia o QR code da carteirinha com a câmera ou de uma foto (vale print da Google Carteira). O app guarda o conteúdo e redesenha o código nítido, em tela cheia, com o brilho no máximo enquanto ele está aberto. Na mesma tela, "Almoço" ou "Jantar" registra a refeição e fecha. Também abre pressionando e segurando o ícone do app → *QR code*. Opcionalmente, o app abre direto no QR code no horário do almoço (11h–14h) ou do jantar (17h30–20h), se essa refeição ainda não foi registrada.
- **Início:** cartão com o saldo e uma estimativa de quantos dias úteis ele cobre, calculada pelo seu ritmo das últimas 4 semanas. Botões de almoço e jantar mostram se a refeição do dia já foi registrada. Atalhos para recarregar, lançar uma refeição esquecida (com data) e corrigir o saldo.
- **Histórico:** calendário mensal. A metade esquerda do anel marca o almoço (âmbar), a direita marca o jantar (anil); o anel completo significa as duas refeições e o ponto verde, uma recarga. Abaixo, a lista do mês ou do dia escolhido. Tocar num registro abre os detalhes e a opção de excluí-lo.
- **Estatísticas:** gráfico dos últimos 6 meses e um cartão por mês com almoços, jantares, recargas e média semanal. Correções de saldo aparecem à parte e não entram nos totais.
- **Widget:** saldo na tela inicial do celular, com botão para o QR code.
- **Aviso de saldo baixo:** notificação quando restam 2 tickets ou menos; tocar nela abre a recarga.
- **Ajustes:** lembretes com horário próprio para cada refeição (padrão: 14h e 20h) ou "sem lembrete" para uma delas; escolha dos dias da semana em que você vai ao RU; calendário oficial de pausas do RU, que pode ser desligado; pausa própria por período (viagem, greve); tema claro, escuro ou do sistema; cores do sistema (Material You); backup e restauração (.json); exportação de planilha (.csv); apagar dados.

## Regras do saldo

- Todo lançamento pode ser desfeito na mensagem que aparece logo depois dele, ou excluído depois pelo histórico. O saldo é recalculado em ordem cronológica.
- **Corrigir saldo** grava o saldo real naquele momento e funciona como âncora: refeições esquecidas *anteriores* à correção não alteram o saldo depois dela, porque já estavam refletidas no valor conferido.
- O app avisa antes de registrar uma segunda refeição do mesmo tipo no mesmo dia e antes de deixar o saldo negativo. O saldo negativo continua visível.
- A notificação não pergunta sobre uma refeição já registrada no dia, e o "Sim" da notificação não conta em dobro.

## Compilar

Requisitos: JDK 17 ou mais recente e Android SDK com a plataforma 37 (o Android Studio instala o que faltar).

```bash
./gradlew assembleDebug        # APK de teste
./gradlew assembleRelease      # APK assinado (precisa de keystore.properties e saldo-ru-release.jks)
./gradlew testDebugUnitTest    # testes (inclui capturas de tela em app/src/test/screenshots)
```

### Assinatura

`keystore.properties` (na raiz do projeto) indica a chave usada no release:

```
storeFile=saldo-ru-release.jks
storePassword=...
keyAlias=saldo-ru
keyPassword=...
```

**Guarde a chave e este arquivo em local seguro e fora de repositórios públicos.** O Android só instala uma atualização por cima do app existente se ela estiver assinada com a mesma chave. Sem ela, seria preciso desinstalar o app e os dados seriam perdidos (faça um backup antes).

### Identificador do app

O identificador é `com.saldoru.app`. Não o altere: para o Android, outro identificador é outro app, sem acesso aos dados do anterior.

### Publicar uma versão nova

A publicação é automática (GitHub Actions, arquivo `.github/workflows/publicar-versao.yml`):

1. Em `app/build.gradle.kts`, aumente `versionCode` (inteiro, +1) e `versionName` (por exemplo, `1.2` → `1.3`).
2. Escreva as notas em `notas/v1.3.md` (mesmo nome da versão). Para imagens, use as capturas de `app/src/test/screenshots` com o endereço `https://raw.githubusercontent.com/rescarneiro/saldo_ru/{{TAG}}/app/src/test/screenshots/NOME.png`; `{{TAG}}` vira a versão na hora de publicar.
3. No GitHub, aba **Actions → Publicar versão → Run workflow**.

Para conferir sem publicar, marque **Só testar** no Run workflow: o APK fica disponível em *Artifacts*, na página da execução. O fluxo roda os testes, gera o APK assinado, confere se a chave é a do app, anexa `Saldo-RU.apk` e cria a página da versão. Ele recusa publicar a mesma versão duas vezes.

A chave fica nos segredos do repositório (*Settings → Secrets and variables → Actions*): `KEYSTORE_BASE64` (o arquivo `.jks` em base64), `STORE_PASSWORD` e `KEY_ALIAS`. `KEY_PASSWORD` é opcional: sem ele, o fluxo usa a `STORE_PASSWORD`, que na chave do app é a mesma. O fluxo confere a chave antes de compilar e diz qual segredo está errado. Para gerar o APK no próprio computador, use `./gradlew assembleRelease` com `keystore.properties`.

O APK precisa ser assinado sempre com a mesma chave (`saldo-ru-release.jks`); com outra chave, o Android recusa a atualização.

### Calendário oficial de pausas

Recessos e feriados do RU ficam em [`calendario/calendario-ru.json`](calendario/calendario-ru.json). Para mudar, edite o arquivo pelo próprio GitHub (ícone de lápis) e salve com *Commit changes*:

```json
{
  "atualizado": "2026-12-14",
  "pausas": [
    { "inicio": "2026-12-17", "fim": "2027-01-06", "motivo": "Recesso de fim de ano" }
  ]
}
```

- Datas no formato `AAAA-MM-DD`; o primeiro e o último dia estão incluídos na pausa. Para um feriado, repita a data em `inicio` e `fim`.
- Atualize `atualizado` a cada mudança: entre a cópia embutida no APK e a baixada, o app usa a de data mais recente.
- Os apps baixam o arquivo ao abrir (no máximo a cada 12 horas) ou em Ajustes → Verificar atualizações. Não é preciso publicar versão nova.
- Um arquivo mal formado é ignorado e o app continua com o calendário anterior. Confira as vírgulas e as aspas antes de salvar.
- Pausas antigas podem ficar no arquivo; só as que ainda não terminaram aparecem.
- Os feriados de 2027 vêm do Calendário Acadêmico da Graduação 2027 da UENF (só os que caem em dia útil). Férias e recessos do RU que não constam nesse calendário precisam ser acrescentados à mão.
- No Histórico, os dias úteis sem RU aparecem riscados em vermelho; tocar no dia mostra o motivo. O calendário avança até 12 meses à frente para ver as pausas.

### Banco de dados

O esquema está registrado em `app/schemas`. Se a tabela `ticket_logs` mudar, aumente `version` em `TicketDatabase` e escreva uma `Migration`. O app não apaga o banco em caso de mudança de estrutura.

## Observações

- No Android 13 ou mais recente, os lembretes usam a permissão `USE_EXACT_ALARM` para tocar no horário exato. A Google Play só aceita essa permissão em apps de alarme ou agenda. Para publicar na loja, remova a permissão; os lembretes passam a ser inexatos, com atraso de alguns minutos.
- Os ícones em `ui/icons` foram copiados da biblioteca Material Icons (Apache 2.0) para não incluir a biblioteca inteira no APK.

Desenvolvido por Renan Carneiro.
