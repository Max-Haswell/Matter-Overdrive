# Matter Overdrive CE 0.9.0 → Minecraft 1.7.10

## Цель

Полный перенос возможностей **Matter Overdrive Community Edition 0.9.0 для Minecraft 1.12.2** в текущую 1.7.10-сборку. Сравнивать нужно не только исходники, но и уже существующий функционал: повторно не добавлять то, что есть в базовом моде или overlay.

## Исходники и достоверность

- Целевой опубликованный релиз: [CE 0.9.0 на Modrinth](https://modrinth.com/mod/moce/version/0.9.0), файл `MatterOverdrive-1.12.2-0.9.0-universal.jar` (релиз также опубликован на CurseForge под file ID `6439254`).
- Официальная ссылка на исходники, найденная в README CE, сейчас отвечает GitHub API `404`: `Matter-Overdrive-Community-Edition/MatterOverdrive-Community-Edition-1.12.2`.
- Доступный [кандидат исходников](https://github.com/sL7189/MatterOverdrive-Community-Edition-1.12.22026), commit `77f5e7507bcdd1e2c29cf91b7d49f5c5be89c039`, указывает `mod_version=0.9.0`, Minecraft `1.12.2` и Forge `14.23.5.2847`. Но у него один корневой commit от 2026-01-26, нет тегов/релизов/родительского репозитория. Совпадение версии в `gradle.properties` не доказывает, что это исходники опубликованного JAR. Пока использовать этот snapshot только для инвентаризации и сверять поведение с релизными заметками; авторитетность исходников не подтверждена.
- Текущая база — не vanilla upstream: `lib/mo-1.2.jar` содержит `mcmod.info` MatterMegadrive `1.2` для 1.7.10 и указывает на [MatterMegadriveFork](https://github.com/kotmatross28729/MatterMegadriveFork). Для сравнения кода закреплён source tag `1.2`, commit `092c84254a60b68729fc5d60d99a8192799f68b0`. Исходный проект в этом репозитории остаётся overlay поверх JAR; до начала этого порта в overlay было 21 Java-файл, теперь для портов добавлены 13 overlay-классов.

## Инвентаризация snapshot CE 0.9.0

Это инвентарь различий по путям, не оценка объёма портирования: изменения API Minecraft 1.12.2 и перемещения классов тоже создают разницу.

| Дерево | Java-файлов | Файлов ресурсов |
|---|---:|---:|
| MatterMegadrive base tag `1.2` | 817 | 551 |
| CE source candidate | 920 | 1 237 |
| Совпадающие Java-пути | 665 | — |
| Только в base | 152 | — |
| Только в CE candidate | 255 | — |

Подтверждённые по реестрам/исходникам CE-направления, подлежащие пофайловой проверке и переносу:

- **Android abilities:** восемь дополнительных биостатов — Air Dash, Auto Shield, Inertial Dampers, Item Magnet, Oxygen, Step Assist, Wireless Charger и Zero Calories; новые требования к предметам, зависимости/конкуренция способностей, состояния и клиентская визуализация.
- **Предметы и экипировка:** Unknown Artifact, Holo Sights, Quantum Fold Manipulator, Record of Transformation, Trilithium Crystal, Tritanium Shovel, новые weapon modules и изменённая модель хранения Matter. Учитывать переименования полей и изменения регистрации, а не переносить список механически.
- **Блоки и машины:** Dimensional Pylon, Spacetime Accelerator, Industrial Glass, новые Tritanium Crates, состояния работающих Recycler/Decomposer/Analyzer; проверить их GUI, рецепты, модели, блок-сущности и сетевую синхронизацию.
- **Мир, сущности и прогресс:** Drone, диалоги/обмены и связанные quest-логики, лут Unknown Artifact, изменения Rogue Android, Android Station и Replicator.
- **Системы и интеграции:** рефакторинг Matter Network/Pattern Monitor/Pattern Storage, новые API, синхронизация задач репликации, фильтр и поддержка ComputerCraft в целевой версии. Портировать смысл поведения на API 1.7.10, не копировать классы 1.12.2 напрямую.
- **Ресурсы:** почти вдвое больше ресурсов в CE snapshot; отдельно учесть модели/текстуры/звуки/локализации и миграцию имён ресурсов.

В заметках релиза 0.9.0 также перечислены исправления синхронизации Pattern Monitor и анимаций Recycler/Decomposer/Analyzer, возможного краша Open Computers, имён задач репликации, подсказки/очистки Transport Flash Drive и скорости передачи энергии Pattern Storage. Накопительная история 0.8.9 включает расход энергии Pattern Storage, стоимость открытия Android abilities, лут Unknown Artifact, защиту реактора/изменения Gravitational Anomaly, а также обновления Android Station, Rogue Android, Replicator, Pattern Monitor и сетевых фильтров. Каждую позицию нужно проверить против поведения base tag `1.2` перед изменением.

## Выполнено в overlay

- `TransportFlashDrive`: координаты показываются вместе с подробной подсказкой по Shift; Shift + ПКМ в air очищает назначение на клиенте и сервере. Оставлен корректный `getTarget(ItemStack)` для бинарных вызывающих классов базы (`TileEntityAndroidSpawner`); старое ошибочное имя `getTraget` сохранено как deprecated alias.
- `PatternStorage`: увеличены ёмкость и предел передачи энергии до `512000`, добавлен drain `1000` RF/tick плюс `100` за каждые две ёмкости хранения паттернов (значения из source candidate CE; релизные заметки подтверждают ускоренную передачу, но exact source пока не подтверждён).
- `Unknown Artifact`: добавлены регистрация предмета, текстура и EN/RU-имена; артефакт добавлен в сундуки обычных подземелий с весом 10 — адаптация loot-table CE на Forge 1.7.10.
- Android unlock costs: обновлены стоимости существующих способностей (Nanobots, Nano Armor, Flotation, Night Vision, Speed, High Jump, Shield, Attack, Cloak, Flash Cooling и Shockwave). Исправлено потребление всех требуемых предметов за один unlock — прежний ранний `return` прекращал обработку после первого ингредиента.
- Портированы ещё шесть CE-способностей: Auto Shield, Step Assist, Wireless Charger, Inertial Dampers, Item Magnet и Air Dash. Для них добавлены регистрация/требования/EN-RU описания и Holo-иконки. Vanilla `Items.slime_ball` заменяет отсутствующий в 1.7.10 `Blocks.slime_block` для Inertial Dampers; передача энергии предметам адаптирована к CoFH `IEnergyContainerItem`.
- Добавлен Tritanium Shovel: регистрация в Forge 1.7.10, рецепт, текстура и локализации EN/RU.
- `Zero Calories` и `Oxygen` как отдельные новые биостаты пока не добавлены: целевой AndroidPlayer уже автоматически восстанавливает голод за энергию и предотвращает падение запаса воздуха ниже нуля; добавление дублировало бы базовое поведение.

## Проверка и следующие этапы

- [ ] Подтвердить CE 0.9.0 source snapshot по официальному архиву/релизному JAR или получить официальный архив репозитория; до этого помечать source-derived выводы как provisional.
- [ ] Составить матрицу возможностей CE → наличие в base `1.2` → overlay/отсутствует → план порта, включая рецепты, локализации, интеграции и client/server поведение.
- [ ] Портировать по вертикальным группам: Android abilities/items; блоки/машины и их ресурсы; сети/GUI/синхронизация; сущности/диалоги/квесты; баланс/loot/compat.
- [ ] После каждой группы собирать client и server JAR, проверять регистрацию и отсутствие client-only ссылок на сервере; затем выполнять игровые проверки в 1.7.10.

Локальный `./gradlew buildReleases --stacktrace` не доходит до Gradle: wrapper не может скачать `gradle-2.0-bin.zip` с `services.gradle.org` из-за SSL handshake failure; Java 11 runtime не включает `javac`. В репозитории настроен GitHub Actions release workflow: он запускается при push в текущую default branch, использует Java 8, повышает версии и публикует GitHub Release только после успешной client/server сборки и верификации. Локальная компиляция и игровая проверка не выполнялись.
