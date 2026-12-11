# Matter Overdrive Megadrive v{{VERSION}}

Автоматическая сборка для Minecraft 1.7.10. Клиентский и серверный JAR собраны и проверены GitHub Actions.

## Скачать

- Клиент: [Matter.Overdrive.Megadrive-v{{VERSION}}-client.jar]({{CLIENT_ASSET_URL}}).
- Выделенный сервер: [Matter.Overdrive.Megadrive-v{{VERSION}}-server.jar]({{SERVER_ASSET_URL}}).

## Установка

1. Установите Minecraft 1.7.10 и совместимый Forge 10.13.4.1614.
2. Установите совместимые с Minecraft 1.7.10 зависимости Matter Overdrive, включая CoFHLib/CoFHCore.
3. Скачайте **один** подходящий JAR и поместите его в папку `mods`:
   - клиентский вариант не содержит EventHelper-адаптер и не требует EventHelper;
   - серверный вариант включает `mo_eventhelper_compat` и требует EventHelper `1.7.10-1.13.8` на сервере.
4. Не кладите оба варианта JAR в одну папку `mods`.

## Сборка и версия

При успешной публикационной сборке версия проекта увеличивается на единицу в последнем числовом компоненте. Версия проекта, имена JAR, заголовок релиза и тег имеют один номер: `{{VERSION}}` / `v{{VERSION}}`.
