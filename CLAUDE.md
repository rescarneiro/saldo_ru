# Saldo RU: instruções para o Claude

App Android (Kotlin, Jetpack Compose, Material 3 Expressive) para controlar tickets do Restaurante Universitário. Projeto independente de um estudante, sem vínculo oficial com a universidade: não usar nome, marca ou cores institucionais da UENF no app.

Responda em português. O dono do projeto não é programador: explique o que muda para quem usa o app, não detalhes de código, e diga com clareza o que foi testado e o que não foi.

## Comandos

```bash
./gradlew testDebugUnitTest            # todos os testes (Robolectric + capturas)
./gradlew recordRoborazziDebug         # regrava as capturas em app/src/test/screenshots
./gradlew lintDebug                    # não pode haver severity="Error"
./gradlew assembleRelease              # APK compactado (R8) e assinado; precisa de keystore.properties
```

Depois de mudar a interface, regrave as capturas e olhe as imagens antes de concluir. Os testes de captura usam a data real: evite depender do dia da semana.

## Regras que não podem quebrar

- `applicationId` é `com.saldoru.app` e não muda nunca (outro id = outro app, sem os dados).
- A chave de assinatura (`saldo-ru-release.jks`, `keystore.properties`) nunca vai para o Git. O certificado esperado tem SHA-256 `6144df44243f30feda64e4b1627e08f52916e556c0d960c0deb3c0b288271f2b`; um APK com outra chave não atualiza os celulares.
- O banco (Room, `app/schemas`) está na versão 1. Mudou a tabela: aumente a versão e escreva uma `Migration`; nunca use migração destrutiva.
- Cada versão nova: `versionCode` +1 e `versionName` maior (1.3 → 1.4; nunca "1.12" depois de "1.2", o aviso de atualização compara número a número).
- O app não envia dados de ninguém. Internet só para o aviso de versão (redirecionamento de `github.com/.../releases/latest`, não a API) e para o calendário.

## Onde fica cada coisa

- `calendario/calendario-ru.json`: feriados e recessos do RU (datas incluídas, só dias úteis). Vai embutido no APK e os apps baixam a versão do GitHub a cada 12 h; mudar datas não exige versão nova. Atualize `atualizado` a cada mudança.
- `notas/vX.Y.md`: texto da página da versão. Imagens com `https://raw.githubusercontent.com/rescarneiro/saldo_ru/{{TAG}}/app/src/test/screenshots/NOME.png`.
- `.github/workflows/publicar-versao.yml`: publica a versão (testes, APK assinado, conferência da chave, página com `Saldo-RU.apk`).
- Horários do RU: `LUNCH_START`… em `domain/TicketMath.kt` (almoço 11h–14h, jantar 17h30–20h).

## Publicar

Só publique quando o dono pedir. Prepare `versionName`, `versionCode` e `notas/vX.Y.md`, envie para `main` e depois envie o mesmo commit para o ramo `publicar` (`git push origin main:refs/heads/publicar`): o GitHub Actions publica. Esta sessão não consegue enviar tags nem criar releases pela API. Depois, confira a release pela API pública (asset `Saldo-RU.apk`, certificado, `releases/latest`).

## Ambiente

- Android SDK em `/opt/android-sdk` (plataforma `android-37.0`, build-tools `36.1.0`); `local.properties` aponta para ele.
- O Maven Central limita downloads deste ambiente: o script `~/.gradle/init.d/central-mirror.gradle` usa o espelho do Google. Isso é do ambiente, não do projeto; não leve para o repositório.
- Sem emulador: nada roda num aparelho aqui. Diga isso ao relatar testes.
