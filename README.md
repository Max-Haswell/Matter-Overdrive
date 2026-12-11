# Matter Overdrive — сборки клиента и сервера

Это overlay-проект для Matter Overdrive 1.7.10: исходники из `src/main/java` накладываются на основную сборку `lib/mo-1.2.jar`, а для компиляции используется `lib/mo-1.2-dev.jar`. В `lib/` хранятся compile-зависимости GTNH (dev/source JAR), официальный OpenComputers `1.8.10+667626d` для Minecraft 1.7.10 (dev/source JAR и `OpenComputers-MC1.7.10-1.8.10+667626d-universal.jar`), а также EventHelper [`1.7.10-1.13.8`](https://github.com/Max-Haswell/EventHelper/releases/tag/1.7.10-1.13.8) (dev-JAR для компиляции серверного адаптера и обычный JAR для установки на сервер). Точные релизы и SHA-256 закреплены в `build.gradle`; задача Gradle проверяет и при необходимости восстанавливает эти файлы.

## Два варианта релиза

Сборка создаёт оба файла в `build/releases/`:

- `Matter.Overdrive.Megadrive-v1.3-client.jar` — клиентский вариант. Он не содержит EventHelper-адаптер и не имеет жёстких ссылок на классы EventHelper.
- `Matter.Overdrive.Megadrive-v1.3-server.jar` — серверный вариант. В него включён server-only мод `mo_eventhelper_compat`, который требует EventHelper `1.7.10-1.13.8` и Matter Overdrive. Forge отклонит серверный вариант, если обязательный EventHelper не установлен.

Оба JAR по-прежнему используют остальные зависимости Matter Overdrive; варианты отличаются только интеграцией EventHelper.

## Собрать вручную

Нужна Java 8; первая сборка также требует доступа к GitHub Releases: Gradle скачает закреплённые GTNH JAR, OpenComputers `1.8.10+667626d` dev/source/universal JAR и EventHelper dev/runtime JAR, затем проверит их SHA-256. Запустите из корня репозитория:

```sh
./gradlew buildReleases
```

Обычные задачи `./gradlew assemble` и `./gradlew build` также собирают обе разновидности. Задача проверяет, что клиентский архив не содержит классов и прямых bytecode-ссылок на EventHelper, а серверный содержит server-only интеграцию.

Чтобы добавить или обновить закреплённые JAR-файлы прямо в `lib/`, запустите workflow **Vendor pinned dependencies** на текущей ветке. Он скачает GTNH compile-зависимости, OpenComputers и EventHelper JAR, проверит SHA-256 и закоммитит JAR-файлы в выбранную ветку.

## Автоматическая сборка при изменениях в рабочей папке

Для автоматической локальной пересборки запускайте watcher и оставляйте его работающим:

```sh
python3 scripts/watch-releases.py
```

Он сначала соберёт оба релиза, затем пересоберёт их после изменений файлов в репозитории (после паузы 1,5 секунды). Выходные файлы из `build/` и содержимое `.git/` не отслеживаются, поэтому watcher не запускает себя повторно из-за собственных артефактов. Остановить его можно через `Ctrl+C`.

GitHub Actions также собирает и публикует пару JAR-артефактов при каждом push и pull request.

## Автоматический GitHub Release

Публикация GitHub Release запускается при push тега, основанного на версии из `build.gradle`:

- `v<version>` — обычный релиз;
- `v<version>-test<N>` — тестовый prerelease.

Название обычного релиза: `Matter Overdrive Megadrive - v1.3`; тестовый prerelease получает суффикс `(test N)`.

Для каждого тестового прогона используйте новый номер `N` — уже опубликованные теги нельзя переиспользовать. Например, следующий тег для текущей версии:

```sh
VERSION=1.7.10-0.4.2-hotfix1
TEST_NUMBER=6 # увеличивайте номер для каждого следующего тестового прогона
TAG="v${VERSION}-test${TEST_NUMBER}"
git tag -a "$TAG" -m "Test release"
git push origin "$TAG"
```

Workflow сначала собирает и проверяет оба JAR, затем создаёт GitHub Release с таблицей изменений, ссылками на коммиты и инструкцией по установке из `.github/release-notes-template.md`. Для `-test<N>` релиз помечается как prerelease. Несовпадающий тег или ошибка сборки публикацию блокируют.

Чтобы пересобрать вложения уже существующего релиза, например после изменения имён файлов, запустите workflow с тегом релиза:

```sh
gh workflow run build-releases.yml --ref "$(git branch --show-current)" --field release_tag=v1.7.10-0.4.2-hotfix1
```

Режим обновления добавляет новые JAR и удаляет вложения старого шаблона `MatterOverdrive-*.jar`, обновляет заголовок и описание; тег и тип релиза остаются без изменений.
