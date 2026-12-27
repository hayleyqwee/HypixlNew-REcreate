# Повторная проверка и тесты — 10 декабря 2026

Java теперь доступна: Oracle JDK 25.0.5.1, java.home = C:/Program Files/Java/jdk-25.0.5.1. Установку выполнял не агент. Предыдущая блокировка отсутствующим toolchain устранена.

## Выполненные проверки

1. `gradlew.bat test --continue --console=plain`: ожидание HTTPS при разрешении зависимостей. После диагностики и успешного перехода на кеш ожидающий запуск остановлен.
2. `gradlew.bat test --continue --offline --console=plain --no-configuration-cache`: завершён, BUILD FAILED, 241 задача (134 executed, 107 from cache). Основные зависимости доступны в локальном кеше. Clientmod не включается этой командой согласно settings.gradle.kts.
3. `docker compose config --quiet`: код завершения 0.
4. `docker ps`: Docker Engine недоступен, отсутствует pipe dockerDesktopLinuxEngine. Контейнерные интеграционные и игровые тесты не выполнялись.
5. Повторно проверены исходники ранее найденных дефектов аукциона, отмены Bazaar и дублирования переключения профиля: они сохраняются.

## Результаты JUnit XML

| Модуль | Тесты | Ошибки/падения |
|---|---:|---:|
| commons | 51 | 0 |
| service.replay | 2 | 0 |
| type.game | 7 | 0 |
| type.generic | 24 | 0 |
| type.ravengardgeneric | 29 | 0 |
| type.replayviewer | 2 | 0 |
| type.skyblockgeneric | 28 | 1 |
| velocity.extension | 7 | 0 |
| Всего | 150 | 1 |

149 успешных, 1 падение, 0 skipped в доступных XML. Это не все потенциальные тесты проекта: часть задач заблокирована ошибками компиляции зависимых модулей; задачи NO-SOURCE не содержат тестов.

## Три причины неуспеха сборки

### pvp:compileJava — две ошибки API

- `pvp/src/main/java/io/github/term4/polyp/vri/BlockDrops.java:83`: Tool.isCorrectForDrops теперь требует RegistryKey<Block> и Registry<Block>, передан один аргумент.
- `pvp/src/main/java/io/github/term4/polyp/mechanics/itemdamage/ItemDamageSystem.java:185`: resistant.types() возвращает HolderSet<DamageType>, который нельзя напрямую обойти foreach как Iterable.

### type.hub:compileJava — ошибка API

- `type.hub/src/main/java/net/swofty/type/hub/TypeHubLoader.java:233`: timelines ожидает HolderSet<Timeline>, передан RegistryTag<Timeline>.

Эти ошибки подтверждают незавершённую адаптацию вызовов к текущему API Minestom. Изменять версии зависимостей или сигнатуры без проверки поведения в рамках тестового запуска не стали.

### type.skyblockgeneric:test — рассогласование каталога и теста

- `StaticCatalogTest.loadsRegionsFromYaml`, строка 15: expected 79, actual 80.
- Жёстко зафиксированное количество не совпадает с текущим YAML. Это само по себе не доказывает дефект региона: необходимо определить, является ли восьмидесятая запись намеренным дополнением или дублем, прежде чем менять assertion.

## Артефакты и ограничения

Полный результат offline-запуска: gradle-test-offline.log. Структурированная сводка: test-summary.json. HTML SkyBlock: ../type.skyblockgeneric/build/reports/tests/test/index.html.

В DockerFiles/jars обнаружены только HypixelCore.jar (2 декабря) и SkyBlockProxy.jar (28 ноября); остальные JAR Dockerfile при сборке получает через upstream fallback. Само наличие файлов не подтверждает соответствие текущим исходникам.

Исходники вручную не исправлялись. Gradle выполнял стандартные задачи компиляции, генерации и тестирования. Этот прогон проверяет существующие автоматические тесты, а не все механики Hypixel. Тесты установщика Go, клиентского Fabric-мода, магазина и живого клиента в этот результат не входят.
