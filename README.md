# Calc Caixas — calculadora com contagem de caixas

App Android (Kotlin + Jetpack Compose, Material 3), com tema claro/escuro automático e layout para retrato e paisagem.

## Funcionalidades
- Operações: + − × ÷, %, √, x², xʸ, parênteses, 00, vírgula, C, ⌫ (segure ⌫ para limpar tudo) e =.
- Resultado em tempo real abaixo da expressão; números no formato brasileiro (1.234,5).
- Porcentagem como nas calculadoras comuns: 200 + 10% = 220; 200 × 10% = 20.
- **Caixa A / Caixa B**: toque no cartão (ou no interruptor) para ativar ou desativar.
  Só uma fica ativa por vez. Toque na pílula "30 un/cx ✎" para editar as unidades por caixa
  (com atalhos 6, 10, 12, 20, 24, 30, 50, 100, a opção "usar resultado atual" e um nome personalizado).
- Com uma caixa ativa, aparece um painel com **caixas completas** e **unidades que sobram**,
  atualizado a cada tecla. Ex.: 275 com 30 un/cx → 9 caixas, 5 unidades.
- As configurações das caixas ficam salvas no aparelho.

## Baixar o APK

A versão mais recente fica sempre em **Releases**:
https://github.com/AthirsonTCH/Calculadora-/releases/latest — abra pelo celular, toque em
`CalcCaixas-vX.Y.Z.apk` e instale. Cada alteração enviada para `main` gera uma nova versão automaticamente,
que instala por cima da anterior. Todas as versões antigas continuam em
https://github.com/AthirsonTCH/Calculadora-/releases

**Versionamento:** a versão principal fica em `gradle.properties` (`appVersion=1.0`). Para uma melhoria
grande, mude para `1.1` ou `2.0`; o último número é a contagem de compilações e sobe sozinho.

## Como gerar o APK manualmente

**Opção 1 — Android Studio:** abra a pasta `CalculadoraCaixas`, aguarde o Gradle sincronizar e use
*Run ▶* com o celular conectado, ou *Build → Build APK(s)*.

**Opção 2 — GitHub (sem instalar nada):** envie esta pasta para um repositório no GitHub.
O workflow em `.github/workflows/build.yml` compila e roda os testes automaticamente; o APK fica em
*Actions → (última execução) → Artifacts → CalcCaixas-apk*.

**Opção 3 — linha de comando** (com Android SDK instalado): `./gradlew assembleDebug`
→ `app/build/outputs/apk/debug/app-debug.apk`.

Requisitos: Android 8.0 (API 26) ou superior.

## Estrutura
- `ExpressionEvaluator.kt` — interpretador das expressões (com testes em `app/src/test`).
- `CalculatorViewModel.kt` — lógica de entrada, resultado em tempo real e caixas.
- `ui/CalculatorScreen.kt` — display, painel de caixas, botões A/B, teclado e diálogo de edição.
- `ui/theme/Theme.kt` — cores claro/escuro.
