#!/usr/bin/env python3
"""Render release notes using the project's established release-page layout."""

from __future__ import annotations

import argparse
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TEMPLATE = ROOT / ".github/release-notes-template.md"

# Keep the summaries of this release series readable in the Russian changelog.
RUSSIAN_SUMMARIES_BY_SHA = {
    "7589282": "Добавлены закреплённые runtime- и dev-JAR EventHelper 1.7.10-1.13.8.",
    "888106c": "Добавлены официальный universal JAR и dev/source JAR OpenComputers 1.8.10+667626d.",
    "8187ad2": [
        "Matter Tube при установке на грань оси X выбирает повёрнутый вариант.",
        "Beams при установке на грань оси X выбирает повёрнутый вариант.",
        "Separator при установке на грань оси X выбирает повёрнутый вариант.",
        "Wrench переключает обычный и повёрнутый варианты этих блоков, сохраняя legacy metadata 0/1.",
    ],
}

RUSSIAN_SUMMARIES = {
    "Add files via upload": "Добавлены исходные файлы проекта.",
    "Update base mod and GTNH compile dependencies": "Обновлены базовая сборка Matter Overdrive и compile-зависимости GTNH.",
    "Adapt quest packet to Matter Overdrive 1.2 API": "Пакет квестов адаптирован к API Matter Overdrive 1.2.",
    "Add workflow to vendor pinned GTNH libraries": "Добавлен workflow для скачивания и проверки закреплённых библиотек GTNH.",
    "Vendor pinned GTNH dependency jars": "Добавлены закреплённые JAR-зависимости GTNH.",
    "Update EventHelper dependency to 1.13.8": "Обновлена серверная зависимость EventHelper до 1.7.10-1.13.8.",
    "Vendor pinned dependency jars": "Добавлены и проверены закреплённые JAR-зависимости.",
    "Use upstream OpenComputers 1.8.10 release": "Подключён официальный OpenComputers 1.8.10+667626d для Minecraft 1.7.10.",
    "Add Russian localization and versioned release publishing": "Добавлена русская локализация; автоматизированы увеличение версии и публикация GitHub Release.",
    "Port compatible CE presentation and safety improvements": [
        "Для Tritanium Lamp добавлена CE-ориентация по оси X; сохранены legacy-текстуры, metadata 0 и registry/API-контракты.",
        "Для списка назначений Transporter добавлена CE-подсветка выбранной строки и подсказки с координатами либо локализованной ошибкой.",
        "Android Pill больше не обращается к отсутствующему legacy player extension; штатный right-click API сохранён.",
    ],
    "fix(build): resolve missing optional ComputerCraft API": "Добавлена compile-only метка `IPeripheral` для legacy dev JAR; runtime ComputerCraft API не включается в client/server JAR.",
    "Port CE food base with a legacy ItemFood adapter": "Emergency Ration использует CE-совместимую базу на legacy `ItemFood`; сохранены поле, registry ID, пищевая ценность и texture atlas.",
    "Guard Security Protocol metadata on the legacy API": "Security Protocol сохраняет legacy API/owner flow; metadata имён и иконок ограничена диапазоном 0–3.",
    "fix(ci): check Security Protocol class after remapping": "Проверка client/server JAR учитывает переименование Minecraft-методов при Forge reobfuscation.",
    "Guard Android part modifiers against invalid metadata": "Модификатор здоровья Rogue Android Parts безопасно ограничивает повреждённую metadata, сохраняя UUID для частей 0–3.",
    "Guard weapon barrel metadata in legacy renderers": "Имена и иконки стволов используют безопасные metadata bounds и legacy icon fallback до регистрации subtype textures; варианты 0–5 и registry/API остаются прежними.",
    "Guard icon fallback for metadata items": "Security Protocol и Rogue Android Parts ограничивают metadata, возвращают legacy itemIcon до готовности subtype-иконок; цикл Security Protocol также нормализует повреждённые значения, сохраняя валидные варианты/API.",
    "Guard legacy microwave icon side bounds": "Microwave ограничивает side перед обращением к ForgeDirection.OPPOSITES; шесть штатных граней и их текстуры сохранены.",
    "Bound legacy inventory slots and microwave faces": "Planet безопасно отказывает для некорректных IInventory slots; Microwave ограничивает side перед чтением ForgeDirection.OPPOSITES, не меняя валидные slots/грани.",
    "Guard invalid indices in Planet and machine component lists": "Planet безопасно отклоняет некорректные get/remove fleet индексы; MOTileEntityMachine возвращает null для отрицательных/out-of-range component indices, не меняя валидные доступы.",
    "Guard client quest and Star Map indices": "Клиентская синхронизация quest игнорирует некорректные active-quest индексы; оба WAILA пути Star Map безопасно показывают Unknown/Неизвестно для повреждённого zoom.",
    "Localize invalid Star Map zoom fallback": "Fallback для некорректного zoom Star Map локализован на английский и русский в новом и legacy WAILA providers.",
    "Port CE biostat prerequisite levels": "CE-предпосылки Android-способностей требуют первый уровень родительского навыка; локализованные подсказки показывают параметры следующего уровня без выхода за максимум.",
    "Port CE tooltip presentation and restore Android spawner localization": "В tooltip биостатов добавлено CE-оформление; восстановлены EN/RU-подписи четырёх существующих параметров Rogue Android Spawner без изменения gameplay и значений конфигурации.",
    "Port configurable Android entity HUD visibility": "Добавлено переключение entity-информации в Android HUD с сохранением включённого значения по умолчанию; переведены новые и ранее отсутствовавшие EN/RU подписи настроек.",
    "Port CE named dialog registry API with legacy compatibility": "Добавлена named-регистрация четырёх общих диалогов по ResourceLocation с сохранением числовых ID и совместимости реализаций IDialogRegistry.",
    "Add CE runtime exception for dialog registry errors": "Добавлен CE-совместимый MORuntimeException; повторные named-dialog IDs отклоняются до изменения числового реестра.",
    "Port additive CE quest and energy APIs": "Добавлены legacy-safe Quest name/JSON/registry/reward helpers и long-форматирование энергии; сохранены старые 1.7.10 event/constructor contracts и обозначение RF.",
}


def git_output(*args: str) -> str:
    result = subprocess.run(
        ["git", *args],
        cwd=ROOT,
        check=True,
        stdout=subprocess.PIPE,
        text=True,
        encoding="utf-8",
    )
    return result.stdout.strip()


def changelog_table(previous_tag: str, commit: str, repository: str) -> str:
    revision_range = f"{previous_tag}..{commit}" if previous_tag else commit
    log = git_output(
        "log",
        "--reverse",
        "--no-merges",
        "--format=%H%x09%s",
        revision_range,
    )
    lines = [
        "| # | Описание изменения | Коммит |",
        "|---:|---|---|",
    ]

    entries = [line.split("\t", 1) for line in log.splitlines() if "\t" in line]
    if not entries:
        return "\n".join(
            [*lines, "| 1 | Релиз пересобран без новых коммитов. | — |"]
        )

    row_number = 1
    for sha, subject in entries:
        descriptions = RUSSIAN_SUMMARIES_BY_SHA.get(
            sha[:7], RUSSIAN_SUMMARIES.get(subject, subject)
        )
        if isinstance(descriptions, str):
            descriptions = [descriptions]
        short_sha = sha[:7]
        commit_url = f"https://github.com/{repository}/commit/{sha}"
        for description in descriptions:
            description = description.replace("|", "\\|").replace("`", "\\`")
            lines.append(f"| {row_number} | {description} | [`{short_sha}`]({commit_url}) |")
            row_number += 1
    return "\n".join(lines)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--version", required=True, help="Gradle project version used in the JAR filenames")
    parser.add_argument("--mod-version", required=True, help="human-facing release number shown in title and link labels")
    parser.add_argument("--tag", required=True)
    parser.add_argument("--repository", required=True, help="GitHub owner/repository")
    parser.add_argument("--commit", required=True, help="source commit included in this release")
    parser.add_argument("--previous-tag", default="", help="tag of the previous published stable release")
    parser.add_argument("--template", type=Path, default=TEMPLATE)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()

    asset_base = f"https://github.com/{args.repository}/releases/download/{args.tag}"
    client_jar = f"Matter.Overdrive.Megadrive-v{args.mod_version}-client.jar"
    server_jar = f"Matter.Overdrive.Megadrive-v{args.mod_version}-server.jar"
    replacements = {
        "{{VERSION}}": args.version,
        "{{MOD_VERSION}}": args.mod_version,
        "{{CLIENT_ASSET_URL}}": f"{asset_base}/{client_jar}",
        "{{SERVER_ASSET_URL}}": f"{asset_base}/{server_jar}",
        "{{CHANGELOG_TABLE}}": changelog_table(
            args.previous_tag, args.commit, args.repository
        ),
    }

    notes = args.template.read_text(encoding="utf-8")
    for placeholder, value in replacements.items():
        notes = notes.replace(placeholder, value)
    if "{{" in notes or "}}" in notes:
        raise ValueError("Release notes still contain an unresolved template placeholder")

    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(notes, encoding="utf-8")


if __name__ == "__main__":
    main()
