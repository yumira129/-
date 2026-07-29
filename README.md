# DontBots

Фейковые игроки для Spigot/Paper: висят в табе с пингом и скином, живут своей
жизнью и переписываются друг с другом в чате. Работают полностью офлайн
(встроенный «мозг» на шаблонах) или через настоящий ИИ (любой OpenAI-совместимый
API: OpenAI, OpenRouter, Groq, Ollama, LM Studio).

## Что умеет

* Фейковые ники в таб-листе (пакеты PLAYER_INFO / PLAYER_INFO_UPDATE)
* Живой пинг, который меняется сам
* Скины настоящих игроков (Mojang API, поле `skin` в конфиге)
* Диалоги между ботами: тема, 2-6 реплик, обращения по нику, задержка «печати»
* Реакция на реальных игроков: отвечают, если их упомянули, и иногда влезают сами
* Приветствие при заходе игрока
* Накрутка счётчика игроков в списке серверов
* Команды: `/dontbots add|remove|list|say|topic|reload`

## Сборка (1 команда)

Нужны JDK 17+ и Maven.

```bash
cd DontBots
mvn package
```

Готовый плагин: `target/DontBots.jar`

Если Maven нет: открой папку в IntelliJ IDEA (File → Open → pom.xml),
справа Maven → Lifecycle → package.

## Установка

1. Кинь `ProtocolLib.jar` в `plugins/` (обязательно, без него таб не работает,
   чат работать будет).
2. Кинь `DontBots.jar` в `plugins/`.
3. Перезапусти сервер, правь `plugins/DontBots/config.yml`, затем `/dontbots reload`.

Протестировано на Spigot/Paper 1.19.3 - 1.21 (старые версии тоже
поддерживаются, код сам определяет формат пакета).

## Включить настоящий ИИ

```yaml
ai:
  enabled: true
  base-url: "https://api.openai.com/v1/chat/completions"
  api-key: "sk-..."
  model: "gpt-4o-mini"
```

Локально через Ollama:

```yaml
ai:
  enabled: true
  base-url: "http://localhost:11434/v1/chat/completions"
  api-key: ""
  model: "llama3.1"
```

Запросы идут в отдельном потоке, при любой ошибке бот молча падает обратно на
офлайн-мозг: сервер не лагает и не падает.

## Важно

Боты существуют только в пакетах: у них нет тела в мире, они не занимают слоты и
не трогают TPS. Если нужны ещё и видимые тела (NPC, которые ходят), это делается
через fake entity — скажи, добавлю.

На лицензионных серверах в онлайн-режиме такие боты видны только в табе, античиты
и плагины статистики их не считают за игроков.

## Сборка через GitHub Actions (без Java на своём ПК)

В репозитории лежит `.github/workflows/build.yml` — он собирает `.jar` на
серверах GitHub при каждом пуше.

1. Создай репозиторий на GitHub (можно приватный).
2. Залей папку проекта:

```bash
cd DontBots
git init
git add .
git commit -m "DontBots"
git branch -M main
git remote add origin https://github.com/<логин>/DontBots.git
git push -u origin main
```

3. Вкладка **Actions** → workflow «Build DontBots» → последний запуск →
   раздел **Artifacts** → скачай `DontBots.zip`, внутри `DontBots.jar`.

Если Java нет вообще: жми **Add file → Upload files** на сайте GitHub и
перетащи туда файлы проекта, сборка стартует сама.

Чтобы получить постоянную ссылку на скачивание (Releases):

```bash
git tag v1.0.0
git push origin v1.0.0
```

Workflow сам создаст релиз с прикреплённым `DontBots.jar`.
Артефакты обычных сборок хранятся 90 дней, релизы — бесконечно.
Для публичных репозиториев Actions бесплатны без лимитов.
