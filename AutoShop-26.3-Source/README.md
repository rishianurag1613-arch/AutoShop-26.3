# AutoShop for Minecraft 26.3 (Fabric)

A fresh source rebuild of the workflow found in the supplied AutoShop 1.0.2 JAR.

## Features
- F6: start / toggle the automation.
- F8: stop immediately.
- Sends `/shop`, then uses the original menu slot assumptions:
  - Mob Drops: slot 20
  - Bones: slot 10
  - Buy More: slot 25
  - Full Stack: slot 26
- Closes the shop and quick-moves items from player inventory slots 9 through 44.
- Repeats until stopped.

## Requirements
- Minecraft Java 26.3
- Fabric Loader 0.19.5+
- Fabric API 0.167.0+26.3
- Java 25

## Build
Run `gradle build` with Gradle 9.7.1 and Java 25. The JAR is created in `build/libs/`.

## GitHub Actions build
Upload this project to a GitHub repository. The workflow at `.github/workflows/build.yml` builds the JAR on each push to `main` or when manually started. Download the `AutoShop-Minecraft-26.3` artifact from the workflow run.

## Important server-specific note
This reproduces the original mod's fixed `/shop` command and fixed slot numbers. Servers with a different shop GUI need those four slot constants changed. Test on a server where you are allowed to use client automation and check the menu layout before leaving it running.
