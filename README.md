# Guess The Color — Mobile (Frontend)

Aplicativo mobile do jogo **Guess The Color** (Android em Kotlin + Jetpack Compose, estruturado para futura expansão multiplataforma e integração com backend multiplayer).

## Arquitetura Atual (MVP)
- `:core:domain` — Modelos imutáveis e contratos (interfaces) em Kotlin puro.
- `:core:engine` — Motor de mistura subtrativa (RYB + Branco/Preto), cálculo perceptual CIELAB (ΔE), pontuação com piso de 20% e catálogo das 15 fases.
- `:app` — Interface em Jetpack Compose (Material 3) seguindo padrão MVI.