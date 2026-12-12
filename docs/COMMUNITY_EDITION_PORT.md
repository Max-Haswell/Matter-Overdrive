# Matter Overdrive CE 0.9.0 → Minecraft 1.7.10

## Цель

Полный перенос возможностей **Matter Overdrive Community Edition 0.9.0 для Minecraft 1.12.2** в текущую 1.7.10-сборку. Сравнивать нужно не только исходники, но и уже существующий функционал: повторно не добавлять то, что есть в базовом моде или overlay.

## Исходники и достоверность

- Целевой опубликованный релиз: [CE 0.9.0 на Modrinth](https://modrinth.com/mod/moce/version/0.9.0), файл `MatterOverdrive-1.12.2-0.9.0-universal.jar` (релиз также опубликован на CurseForge под file ID `6439254`).
- Официальная ссылка на исходники, найденная в README CE, сейчас отвечает GitHub API `404`: `Matter-Overdrive-Community-Edition/MatterOverdrive-Community-Edition-1.12.2`.
- Доступный [кандидат исходников](https://github.com/sL7189/MatterOverdrive-Community-Edition-1.12.22026), commit `77f5e7507bcdd1e2c29cf91b7d49f5c5be89c039`, указывает `mod_version=0.9.0`, Minecraft `1.12.2` и Forge `14.23.5.2847`. Но у него один корневой commit от 2026-01-26, нет тегов/релизов/родительского репозитория. Совпадение версии в `gradle.properties` не доказывает, что это исходники опубликованного JAR. Пока использовать этот snapshot только для инвентаризации и сверять поведение с релизными заметками; авторитетность исходников не подтверждена.
- Текущая база — не vanilla upstream: `lib/mo-1.2.jar` содержит `mcmod.info` MatterMegadrive `1.2` для 1.7.10 и указывает на [MatterMegadriveFork](https://github.com/kotmatross28729/MatterMegadriveFork). Для сравнения кода закреплён source tag `1.2`, commit `092c84254a60b68729fc5d60d99a8192799f68b0`. Исходный проект в этом репозитории остаётся overlay поверх JAR; до начала порта в overlay было 21 Java-файл, предыдущие группы добавили 13 overlay-классов, текущий этап добавляет ещё три.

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
- Портированы все восемь новых CE-способностей: Auto Shield, Step Assist, Wireless Charger, Inertial Dampers, Item Magnet, Air Dash, Zero Calories и Oxygen. Для них добавлены регистрация, связи/предметные требования, EN/RU-описания и Holo-иконки. `Zero Calories` расходует энергию на восстановление голода и требует 64 Emergency Rations; `Oxygen` открывается после Zero Calories и требует Artifact. Прежние безусловные обработчики голода и воздуха в `AndroidPlayer` перенесены в соответствующие биостаты, чтобы эффекты включались только после unlock. Vanilla `Items.slime_ball` заменяет отсутствующий в 1.7.10 `Blocks.slime_block` для Inertial Dampers; передача энергии предметам адаптирована к CoFH `IEnergyContainerItem`.
- Добавлен Tritanium Shovel: регистрация в Forge 1.7.10, рецепт, текстура и локализации EN/RU. Tritanium Axe, Pickaxe, Sword и Hoe уже имеются в базе 1.2 и повторно не добавлялись.
- Добавлены простые CE-предметы `Holo Sights Base` и `Pure Trilithium Crystal` с регистрацией и EN/RU-текстурами; для основы голографического прицела теперь также портирован рецепт CE.
- Портирован `Holo Sight` как четыре metadata-варианта с отдельными иконками/ретикулами, рецептами и CE-поведением `IWeaponScope` (зум `0.3`, точность `×0.8` без зума и `×0.6` при зуме). Для старого OBJ-renderer добавлен OBJ-модельный ресурс и её регистрация; прицел поддерживается базовыми правилами слотов для Phaser Rifle и Ion Sniper. Внутриигровое отображение/баланс пока не тестировались.
- Добавлен `Record of Transformation` для jukebox API Forge 1.7.10; sound hook связывает пластинку с уже существующей `mo:transformation_music`, добавлены EN/RU-название и автор/титул трека. Игровое воспроизведение проверкой вручную не подтверждено.
- Зарегистрирован простой `Quantum Fold Manipulator` из CE-кандидата с EN/RU-именами и указанной там fallback-текстурой `unknown_replacement`; в кандидате для предмета не найдено рецепта или кода поведения, поэтому они не выдумывались.
- Добавлен `Industrial Glass`: блок адаптирован через 1.7.10 `BlockGlass`, с CE-прочностью, уровнем добычи и светом; портирован рецепт на четыре блока и текстура CE. Прозрачность/освещение проверены только структурно, не в запущенной игре.
- Портирован `Spacetime Accelerator`: добавлены блок/TileEntity, автоматическая регистрация TileEntity через `MOBlockContainer`, отдельный GUI с индикаторами материи/энергии, CE-рецепт на 1.7.10 OreDictionary, EN/RU-локализация и CE-текстуры. Машина тратит 64 RF за тик и 0,2 материи за цикл, ускоряет случайные тики блоков в горизонтальном радиусе 2 и поддерживает доступные в 1.7.10 улучшения скорости/радиуса/хранилищ. Вместо 1.12 custom model используется legacy-рендер и простая кубическая форма; частицы волны не перенесены. Намеренно не вызывается `update()` произвольных TileEntity повторно: это может удваивать обработку инвентаря/энергии и ломать другие машины.
- Для уже зарегистрированных 16 вариантов Tritanium Crate добавлено окрашивание правым кликом красителем: выбирается соответствующий существующий блок-вариант, сохраняются ориентация и 54-слотовый инвентарь TileEntity, краситель расходуется только при успешной смене и вне creative. Новую экспериментальную сущность `BlockNewTritaniumCrate` из непроверенного CE snapshot не копировал — перенос ограничен поведением, которое можно безопасно наложить на существующую систему блоков.
- Передняя сторона Decomposer теперь показывает CE-состояние заполненного бака во время активной обработки; вне работы остаётся штатный индикатор фактического запаса материи. Recycler и Analyzer уже имели проверку `isActive()` в клиентском рендере базовой версии.
- Имена задач репликации теперь используют количество и `ItemStack.getDisplayName()` вместо ручного перевода базового имени Item, поэтому учитываются имена, зависящие от metadata. Это перенос только отображения; формат хранения и сетевой протокол 1.7.10 не менялись.
- Исправлены два подтверждённых дефекта overlay: сканер теперь вызывает `IScannable.onScan` на TileEntity, если интерфейс реализован TileEntity; извлечение энергии оружием уважает `maxExtract` и для батарей, и для встроенного хранилища.

## Матрица покрытия и следующие этапы

| Направление | Наличие в базе 1.2 / overlay | Статус и следующий шаг |
|---|---|---|
| Android abilities | База содержала безусловные hunger/air handlers; overlay теперь содержит все восемь CE-биостатов и EN/RU-ресурсы | Перенесено; Zero Calories и Oxygen теперь управляются unlock, а не безусловным поведением андроида |
| Предметы/экипировка | Artifact, Transport Flash Drive, Tritanium Shovel, Holo Sights Base, четыре варианта Holo Sight, Record of Transformation, Quantum Fold Manipulator и Trilithium Crystal добавлены; Axe, Pickaxe, Sword и Hoe уже есть в базе | Перенесено по доступному source candidate; рецепт/поведение Quantum Fold не найдено в кандидате, модель прицела и jukebox-запись требуют ручной проверки |
| Блоки/машины | Pattern Storage получил overlay для ёмкости, transfer limit и энергорасхода; добавлены Industrial Glass и Spacetime Accelerator с рецептами; существующие 16 вариантов Tritanium Crate получили перекрашивание с сохранением инвентаря; Decomposer показывает активное состояние | Частично: Dimensional Pylon и отдельный новый тип Tritanium Crate не портированы; визуальное поведение всех машин всё ещё требует проверки в игре. Ускоритель использует legacy-модель, random ticks без повторного вызова update() TileEntity |
| Matter Network / GUI / compat | Transport Flash Drive и часть Pattern Storage поведения обновлены; отображение replication-task теперь metadata-aware; базовый код уже содержит ComputerCraft- и OpenComputers-интеграции | Остаются Pattern Monitor sync, репликационные фильтры и аудит конкретных CE-исправлений OC; переносить поведение с учётом различий API |
| Мир/сущности/прогресс | В текущей группе изменений новых сущностей, диалогов или квестов нет | Drone, dialogs/quests и CE-изменения Android Station, Rogue Android и Replicator ещё требуют аудита |
| Ресурсы/локализация | Для портированных предметов/способностей добавлены текстуры и EN/RU ключи | Остальные CE-модели, текстуры и звуки не инвентаризированы по отдельности |

- [x] Сверить текущую базу с source tag `1.2` и начать матрицу покрытия выше.
- [ ] Подтвердить source snapshot CE 0.9.0 официальным архивом/релизным JAR или получить официальный исходный репозиторий; до подтверждения source-derived детали provisional.
- [ ] Продолжить вертикальными группами от наиболее независимых изменений: предметы/рецепты и machine visuals; затем Matter Network/GUI; затем сущности/диалоги/квесты и compat.
- [ ] Для каждой группы проверять регистрации, client/server разделение и ресурсы; запускать GitHub Actions client/server release workflow и по возможности выполнять внутриигровые проверки.

Локальный wrapper не может скачать Gradle 2.0 из `services.gradle.org` из-за SSL handshake failure, поэтому локальная Java-компиляция не выполняется. GitHub Actions workflow использует Java 8 и собирает/проверяет оба JAR; versioned GitHub Release публикуется только при включённом release-условии на production default branch. Ветки Arena `arena/*` всегда validation-only — даже если GitHub временно указывает такую ветку как default — и не увеличивают версию. Автоматическая CI-сборка проверяет компиляцию и состав JAR, но не заменяет внутриигровые тесты.
