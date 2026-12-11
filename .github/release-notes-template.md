### Внесённые изменения

| # | Описание изменения | Коммит / источник |
|---:|---|---|
| 1 | Разделены клиентская и серверная сборки: клиентский JAR не имеет жёсткой зависимости от EventHelper, а серверный содержит `mo_eventhelper_compat` и требует EventHelper. | [`261f1f2`](https://github.com/Max-Haswell/Matter-Overdrive/commit/261f1f2) |
| 2 | Усилена серверная проверка сетевых запросов; исправлены обработка NBT и владельца машины, DataPad и расчёт энергии. | [`261f1f2`](https://github.com/Max-Haswell/Matter-Overdrive/commit/261f1f2), [`259c4c8`](https://github.com/Max-Haswell/Matter-Overdrive/commit/259c4c8) |
| 3 | Проверяется содержимое обоих JAR; исправлена загрузка Minecraft 1.7.10 и заданы брендированные имена файлов и релиза. | [`261f1f2`](https://github.com/Max-Haswell/Matter-Overdrive/commit/261f1f2), [`789fa6a`](https://github.com/Max-Haswell/Matter-Overdrive/commit/789fa6a), [`e2021c8`](https://github.com/Max-Haswell/Matter-Overdrive/commit/e2021c8), [`9a62c1f`](https://github.com/Max-Haswell/Matter-Overdrive/commit/9a62c1f) |
| 4 | Обновлена compile/runtime-зависимость EventHelper до `1.7.10-1.13.8`; API, используемые серверным адаптером, сохранены в upstream-релизе. | [Релиз EventHelper `1.7.10-1.13.8`](https://github.com/Max-Haswell/EventHelper/releases/tag/1.7.10-1.13.8) |
| 5 | OpenComputers обновлён с GTNH-сборки до upstream-релиза `1.8.10+667626d` для Minecraft 1.7.10; его universal JAR хранится в `lib/`. | [MightyPirates/OpenComputers releases](https://github.com/MightyPirates/OpenComputers/releases) |

---

### Установка

1. Установите Minecraft 1.7.10 и совместимый Forge 10.13.4.1614.
2. Установите совместимые с Minecraft 1.7.10 зависимости Matter Overdrive, включая CoFHLib/CoFHCore.
3. Выберите один подходящий архив и поместите его в папку `mods`:
   - клиент: [Matter.Overdrive.Megadrive-v1.3-client.jar]({{ASSET_BASE}}/Matter.Overdrive.Megadrive-v1.3-client.jar);
   - выделенный сервер: [Matter.Overdrive.Megadrive-v1.3-server.jar]({{ASSET_BASE}}/Matter.Overdrive.Megadrive-v1.3-server.jar).
4. Для серверного JAR установите EventHelper `1.7.10-1.13.8` на сервер. Клиентский JAR не требует EventHelper.
5. Не кладите оба варианта JAR в одну папку `mods`.
