# Matter Overdrive — сборки клиента и сервера

Это overlay-проект для Matter Overdrive 1.7.10: исходники из `src/main/java` накладываются на основную сборку `lib/mo-1.2.jar`, а для компиляции используется `lib/mo-1.2-dev.jar`. В `lib/` хранятся compile-зависимости GTNH (dev/source JAR), официальный OpenComputers `1.8.10+667626d` для Minecraft 1.7.10 (dev/source JAR и `OpenComputers-MC1.7.10-1.8.10+667626d-universal.jar`), а также EventHelper [`1.7.10-1.13.8`](https://github.com/Max-Haswell/EventHelper/releases/tag/1.7.10-1.13.8) (dev-JAR для компиляции серверного адаптера и обычный JAR для установки на сервер). Точные релизы и SHA-256 закреплены в `build.gradle`; задача Gradle проверяет и при необходимости восстанавливает эти файлы.

## Два варианта JAR

Сборка создаёт оба файла в `build/releases/`. Вместо `<version>` подставляется публичная версия мода `ext.modReleaseVersion` из `build.gradle`:

- `Matter.Overdrive.Megadrive-v<version>-client.jar` — клиентский вариант. Он не содержит EventHelper-адаптер и не имеет жёстких ссылок на классы EventHelper.
- `Matter.Overdrive.Megadrive-v<version>-server.jar` — серверный вариант. В него включён server-only мод `mo_eventhelper_compat`, который требует EventHelper `1.7.10-1.13.8` и Matter Overdrive. Forge отклонит запуск сервера, если EventHelper не установлен. Совместимый клиентский JAR не содержит этот companion-мод и может подключаться без EventHelper: в FML указан wildcard допустимой удалённой версии, поэтому отсутствие companion-мода на клиенте не блокирует подключение.

Оба JAR по-прежнему используют остальные зависимости Matter Overdrive; варианты отличаются только интеграцией EventHelper.

## Собрать вручную

Нужна Java 8; первая сборка также требует доступа к GitHub Releases: Gradle скачает закреплённые GTNH JAR, OpenComputers `1.8.10+667626d` dev/source/universal JAR и EventHelper dev/runtime JAR, затем проверит их SHA-256. Запустите из корня репозитория:

```sh
./gradlew buildReleases
```

Перед сборкой локализации можно отдельно проверить на полноту ключей, дубликаты и форматные параметры:

```sh
python3 scripts/verify-locales.py
```

Обычные задачи `./gradlew assemble` и `./gradlew build` также собирают обе разновидности. Задача проверяет, что клиентский архив не содержит классов и прямых bytecode-ссылок на EventHelper, а серверный содержит server-only интеграцию; проверка релизных JAR также подтверждает, что оба языка включены без изменений из исходников.

Локальная сборка только создаёт JAR и не меняет версию проекта. Автоматическое увеличение версии и публикация GitHub Release выполняются успешной публикационной сборкой в Actions.

Чтобы добавить или обновить закреплённые JAR-файлы прямо в `lib/`, запустите workflow **Vendor pinned dependencies** на текущей ветке. Он скачает GTNH compile-зависимости, OpenComputers и EventHelper JAR, проверит SHA-256 и закоммитит JAR-файлы в выбранную ветку.

## Автоматическая пересборка при изменениях в рабочей папке

Для автоматической локальной пересборки запускайте watcher и оставляйте его работающим:

```sh
python3 scripts/watch-releases.py
```

Он сначала соберёт оба JAR, затем пересоберёт их после изменений файлов в репозитории (после паузы 1,5 секунды). Выходные файлы из `build/` и содержимое `.git/` не отслеживаются, поэтому watcher не запускает себя повторно из-за собственных артефактов. Остановить его можно через `Ctrl+C`. Watcher, как и локальная Gradle-сборка, не увеличивает версию и не публикует Release.

## Автоматические проверки и GitHub Releases

Workflow `.github/workflows/build-releases.yml` собирает и проверяет клиентский и серверный JAR при push, pull request и ручном запуске. Он загружает результаты в артефакты Actions. Каждый успешный push в default branch или ветку `arena/*` автоматически увеличивает версии, создаёт новый тег и публикует GitHub Release с обоими JAR; pull request и push в остальные ветки служат только для проверки и не выпускают релиз.

Перед публикационной сборкой скрипт `scripts/bump-release-version.py` увеличивает на `1` последние числовые компоненты обеих версий: внутренней проектной `version` и публичной `ext.modReleaseVersion`. Например, после проектной `1.7.10-0.4.2-hotfix2` и версии мода `1.4` следующий успешный релиз получит внутреннюю проектную версию `1.7.10-0.4.2-hotfix3` и публичную версию `1.5`. Если сборка не проходит, значения не коммитятся, тег и Release не публикуются.

Публичная версия мода задаёт заголовок Release (`Matter Overdrive Megadrive - v<mod-version>`), тег `v<mod-version>` и реальные имена JAR-файлов:

- `Matter.Overdrive.Megadrive-v<mod-version>-client.jar`
- `Matter.Overdrive.Megadrive-v<mod-version>-server.jar`

Например, текущему релизу соответствуют заголовок и тег `v1.4`, а следующий релиз получит заголовок/тег `v1.5` и файлы `Matter.Overdrive.Megadrive-v1.5-client.jar` и `Matter.Overdrive.Megadrive-v1.5-server.jar`.

Ручной запуск публикации доступен только на default branch; вход `publish_release` включён по умолчанию. Например:

```sh
gh workflow run build-releases.yml \
  --ref "$(gh repo view --json defaultBranchRef --jq .defaultBranchRef.name)" \
  --field publish_release=true
```

Чтобы пересобрать и заменить JAR-файлы существующего Release без создания нового релиза и без увеличения счётчиков, запустите workflow с `publish_release=false` и `refresh_release_tag=<тег>`.

Релизные заметки сохраняют формат предыдущего production-релиза: таблица «Внесённые изменения» со ссылками на коммиты, разделитель и раздел «Установка» с актуальными ссылками на JAR. Таблица автоматически строится по коммитам после предыдущего стабильного тега. Шаблон находится в `.github/release-notes-template.md`; новый релиз и его тег создаются только после успешной сборки и проверки обоих JAR.
