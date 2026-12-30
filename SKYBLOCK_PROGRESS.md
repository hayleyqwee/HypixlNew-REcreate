# SkyBlock — главный файл прогресса

Обновлено: 30 декабря 2026. Ветка: codex/skyblock-plan-20261212. Сохранены все 111 исходных задач и критерии docs/SKYBLOCK_MISSING_GAMEPLAY_RU.md. История проверок и установки: docs/SKYBLOCK_PROGRESS_2026-12-12_RU.md. Наличие кода, модели или карты не означает завершённое прохождение. Ускорения XP / Slayer / редкого дропа ×10 сохраняются.

Проверка a4ab11ada: `:type.skyblockgeneric:test --offline --continue` с зависимыми наборами, 1 098 passed, 0 failed, 1 skipped (`SoloMarketCatalogTest.liveApiItemsDecodeAndRenderAgainstTheLocalCatalog`, нет live fixture). [Доска задач](https://github.com/users/hayleyqwee/projects/2/views/1).

Статусы: [ ] TODO, [~] IN_PROGRESS, [x] DONE, [!] BLOCKED. TODO означает отсутствие полного подтверждения, даже если реализация частично существует.

## Текущая очередь

- [x] DONE PLAN-00 — создать этот файл до новых правок реализации. Файлы: SKYBLOCK_PROGRESS.md. Проверка: 111 исходных задач перенесены, крупные модули разбиты ниже. Commits: 2df9c2f2a, 7c7e00ff5.
- [x] DONE BASE-02.01.01 — сериализация и типизированное чтение метаданных, включая Polar bytes и world timestamps. Commit: ae23a0d65. Проверка: полный type.skyblockgeneric test — BUILD SUCCESSFUL; всего 131 тест, 130 passed, 1 skipped. Minestom lifecycle 7/7, IslandDatabase 4/4. Файлы указаны в строке задачи ниже.
- [x] DONE BASE-02.01.02 — чтение старых Map/List через Java-формат; `getDocument()` не принимает произвольный текст в фигурных скобках за JSON. Файлы: `IslandDatabase.java`, `IslandDatabaseTest.java`, `IslandLifecycleTest.java`. Проверка: красный тест показывал, что `{literal= text, with commas}` ломает чтение общего документа; полный `:type.skyblockgeneric:test --offline` — BUILD SUCCESSFUL, 135 тестов, 0 failures, 0 errors, 1 skipped. Добавлен Minestom цикл старого minion Map → сохранение → перезагрузка с infusion и накоплениями. Commit `8f65b21a1`.
- [x] DONE BASE-02.02 — загрузка/прибытие/выгрузка согласованы. Файлы: SkyBlockIsland.java, IslandLifecycleTest.java. Lifecycle 10/10, сборка и отдельный запуск JAR с регистрацией у прокси подтверждены. Commit: 2f1d4564a. Проверка в клиенте остаётся в BASE-02.
- [x] DONE BASE-02.03 — создание профиля в клиенте 26.3. Подробности в журнале.
- [x] DONE BASE-02.04–05 — Смена профиля и перезапуск проверены в клиенте. Подробности в журнале.
- [~] IN_PROGRESS BASE-02.06 — Серверный цикл создания/переключения подтверждён настоящим SkyBlockDomain (c2c779d82); исправлено пустое меню рецептов (4065b19e1). Питомцы/миссии: 8581bbd33. Настоящий Redis между JVM: cbed4e15a, 05146305f. Garden: обработка ошибок, общая загрузка, защита прибытия, изоляция блоков (d70dd3be4, e1baa15e5, 60df9cdcd, a3514a8b5). 14.12 принудительно повторены :type.skyblockgeneric:profileCreationTest, :type.skyblockgeneric:test и :loader:shadowJar: BUILD SUCCESSFUL; SkyBlock — 144 теста, 0 ошибок/падений, 1 пропуск, создание профиля — 7/7. Все 15 постоянных игровых серверов и прокси, Redis и MongoDB восстановлены; все 15 серверов стартовали и зарегистрировались у прокси. Ограничение памяти Prism возвращено к штатному режиму, клиент запущен с -Xmx4096m. Вход через qwe (localhost) на остров исправлен и проверен в клиенте, коммит 25cf660a6. Создание Classic в клиенте подтверждено. 15.12 на левом профиле Celery пройдены два маршрута остров → Garden → остров. Изоляция второго профиля проверяется на тестовых данных.
- 14.12 · Проверены BASE-06, PET-03, требования предметов, 18 циклов MIN-01 и повторные действия QA-02. Подробности и оставшиеся проверки указаны у каждого пункта. Локальные контрольные коммиты находятся в refs/checkpoints/skyblock-20261214/ и сохраняют исходные правки рабочей копии отдельно от изменений этого цикла.
- Тестовые контейнеры после старта подтвердили регистрацию Redis в логах `hypixelcore_island`; для этого создана резервная копия сгенерированного конфигурационного файла перед согласованием docker endpoints. Клиентская проверка не заменена интеграционным тестом.

## Обязательный цикл

- [ ] TODO **После основного списка: оптимизация ОЗУ.** Снять исходные замеры использования памяти контейнерами и JVM в простое и под одинаковой нагрузкой. Исправить подтверждённые источники расхода и сравнить память, сборку мусора и время тика до и после. Не менять рабочие лимиты без проверки на отдельном стенде.

13.12 · BASE-02.03–06 · DONE (установка): все 15 постоянных hypixelcore_* серверов последовательно остановлены, получили проверенный JAR и зарегистрировались у прокси. SHA256 каждого: 34f1056120b1a53ab8f155ed56ee24dc8127be219074045a39025e3bf5525295. Также обновлены DockerFiles/jars/HypixelCore.jar и game_server_prepared; старый image сохранён как before-garden-profile-20261213. Бэкапы JAR/Redis/Mongo, per-server startup logs и verification.json: .gradle/deployment-garden-profile-20261213/. Временные контейнеры остановлены. Далее: проверка профилей в Prism; первая попытка запуска отменена при 1873 MiB free/4096 MiB client allocation, Gradle daemon остановлен для освобождения памяти.

13.12 · BASE-02.06 · DONE (настоящий shutdown hook): GardenMongoPersistenceTest.java и type.garden/build.gradle.kts — gardenMongoShutdownWriteTest оставляет два мира загруженными, без документов и без явного flush/unload; процесс завершается через JVM shutdown. После выхода Mongo содержит ровно два документа. База перезапущена; gardenMongoReadTest в новой JVM восстановил разные блоки без seed. Обе фазы 1/1; Garden/SkyBlock test + loader:shadowJar BUILD SUCCESSFUL. Временная Mongo остановлена; production без изменений после startup mini17I. Следующий шаг: установка проверенного JAR в постоянные серверы.

13.12 · BASE-02.06 · DONE (освобождение instances): SkyBlockGarden.java unregister SharedInstance и backing InstanceContainer после успешного сохранения/при отказе загрузки. GardenLifecycleTest.java: оба старых сценария сначала падали на оставшихся зарегистрированных мирах; теперь после unload и failed load экземпляры отсутствуют в InstanceManager, повторное чтение блоков проходит. Garden 8/8, полный Garden/SkyBlock test + loader:shadowJar BUILD SUCCESSFUL. Новый JAR mini17I стартовал за 8.7 s, контейнер остановлен. Далее: проверить реальный JVM shutdown hook с загруженными мирами и Mongo.

13.12 · BASE-02.06 · DONE (shutdown flush): SkyBlockGarden.java регистрирует однократный JVM shutdown hook по существующему образцу островов; сохраняет созданные миры синхронно под монитором Garden. GardenLifecycleTest.java проверяет запись двух загруженных миров до выгрузки. Garden 8/8, полный Garden/SkyBlock test + loader:shadowJar BUILD SUCCESSFUL. Новый JAR стартовал за 8.6 s, mini17T; остановка завершилась. В shutdown-логе есть JedisConnectionException (Socket is closed) подписчика Redis, отдельная общая проблема, без ошибки Garden save. Фактический hook с загруженным миром в отдельной JVM ещё требует проверки. Далее: утечка зарегистрированных Minestom instances при выгрузке Garden.

13.12 · BASE-02.06 · DONE (пустой Garden): SkyBlockGarden.java обходит реестр Garden при vacant-check, вместо списка online players. GardenLifecycleTest.java воспроизводил загруженный пустой мир без игроков: red до правки, green после processTickEnd scheduler. Garden 8/8, полный Garden/SkyBlock test + loader:shadowJar BUILD SUCCESSFUL. Новый JAR Garden mini17N стартовал за 10.6 s; контейнер остановлен. Далее: сохранение загруженных миров Garden при штатном завершении сервера.

13.12 · BASE-02.06 · DONE (Mongo restart): GardenMongoPersistenceTest.java и type.garden/build.gradle.kts — opt-in gardenMongoWriteTest/gardenMongoReadTest, настоящая MongoDB на отдельном localhost-порту. Записаны разные блоки двух профилей, процесс Java завершён, Mongo перезапущена; в новой JVM оба Polar мира восстановлены без seed. Write/read по 1/1, Garden 7/7, полный Garden/SkyBlock test + loader:shadowJar BUILD SUCCESSFUL. Временная база остановлена. Production без изменений после startup mini17B; клиентский вход и постоянная установка остаются открытыми. Далее: сохранение Garden после выхода последнего игрока.

13.12 · BASE-02.06 · DONE (обычный вход Garden): ActionPlayerTeleport.java использует общий teleport с pendingArrivals и последовательностью setInstance → teleport, без блокирующего join в событии. SkyBlockGarden.java: метод прибытия открыт для входа. GardenLifecycleTest.java: повторный spawn игнорируется, позиция ждёт transfer, мир защищён до завершения. Red: преждевременный teleport; green: Garden 7/7, полный Garden/SkyBlock test + loader:shadowJar BUILD SUCCESSFUL. Новый JAR стартовал за 10.5 s, mini17B; контейнер остановлен. Далее: реальное Mongo-сохранение мира Garden между JVM.

13.12 · BASE-02.06 · DONE (реестр Garden): SkyBlockGarden.java, ActionPlayerTeleport.java, GardenLifecycleTest.java. ConcurrentHashMap + putIfAbsent сохраняют зарегистрированный объект, getOrCreate возвращает единый экземпляр для параллельного входа/смены профиля. Тест синхронизирует конструкторы на coop lookup и подтверждает один результат/реестр. Garden 6/6; полный Garden/SkyBlock test + loader:shadowJar BUILD SUCCESSFUL. Новый JAR Garden стартовал за 10.2 s, mini17W; контейнер остановлен. Далее: обычный spawn-путь ещё использует отдельный перенос без pendingArrivals.

13.12 · BASE-02.06 · DONE (миры Garden): GardenLifecycleTest.java — два настоящих Minestom/Polar мира получают diamond/emerald block в одинаковых координатах; сохранение через GardenDatabase создаёт отдельные документы по profile UUID. После выгрузки и повторного чтения каждый мир восстанавливает свой блок. MongoCollection заменена in-memory fixture, Polar serialization настоящая. Garden tests 5/5; Garden/SkyBlock test + loader:shadowJar BUILD SUCCESSFUL. Production не менялась, startup mini17J ранее подтверждён. Полный клиентский обход и реальный Mongo restart ещё не подтверждены.

13.12 · BASE-02.06 · DONE (данные Garden): ProfileRedisPersistenceTest.java — реальный DataAPI/Redis, отдельные JVM записи/чтения. Первый профиль: copper 250, compost 12, tickets 9, участок 1 открыт; второй: copper 70, compost 2, tickets 3, участок закрыт. До изменений второй имел нулевые значения. Обе фазы 1/1, полный Garden/SkyBlock test + loader:shadowJar BUILD SUCCESSFUL. Временный Redis остановлен. Код игры не менялся, startup mini17J ранее подтверждён. Следующий шаг: независимые блоки миров Garden.

13.12 · BASE-02.06 · DONE (отказ прибытия): GardenLifecycleTest.java параметризован успешным и отклонённым setInstance. В обоих случаях target сохраняется до окончания transfer, затем pendingArrivals освобождается и пустой мир выгружается; ошибка передаётся вызывающему switch. Garden 4/4, полный Garden/SkyBlock test + loader:shadowJar BUILD SUCCESSFUL. Production не менялась, startup той же реализации mini17J подтверждён. Следующий шаг: раздельное сохранение Garden core/компостера/персональных данных через два профиля.

13.12 · BASE-02.06 · DONE (прибытие Garden): SkyBlockGarden.java, GardenLifecycleTest.java — pendingArrivals защищает загруженный мир до завершения setInstance/teleport; switchProfile ждёт полный перенос. Тест сначала показал преждевременную выгрузку, после исправления проходит. Garden 3/3; полный Garden/SkyBlock test + loader:shadowJar BUILD SUCCESSFUL. Новый JAR Garden стартовал за 8.6 s, mini17J; контейнер остановлен. Исходные правки построения стартового Garden и сохранения мира оставлены отдельно в рабочем дереве. Следующий шаг: освобождение защиты при неудачном прибытии и изоляция данных Garden между профилями.

13.12 · BASE-02.06 · DONE (общая загрузка Garden): SkyBlockGarden.java, GardenLifecycleTest.java. Одновременные getSharedInstance возвращают один future; runVacantCheck не выгружает незавершённую загрузку; после выгрузки future сбрасывается. Тест сначала падал на разных futures, затем прошёл загрузку/ожидание/выгрузку/новую загрузку. Garden tests 2/2; :type.garden:test + :type.skyblockgeneric:test + :loader:shadowJar BUILD SUCCESSFUL. JAR Garden стартовал за 8.7 s и получил mini17Z; тестовый контейнер остановлен. Checkpoint предыдущего исправления ошибок загрузки: d70dd3be4; Redis restart: cbed4e15a; питомцы/миссии: 8581bbd33. Следующий шаг: защита прибытия в Garden до завершения setInstance.

13.12 · BASE-02.03 · DONE (серверная интеграция): ProfileCreationPersistenceTest.java теперь проверяет настоящий ProfileSwitcher + SkyBlockDomain load/attach/save/cleanup/unload/apply, включая два перехода и создание третьего Ironman через ActionInventoryPreClick. Проверены ID handler/острова/account index, сохранение пяти изумрудов и 456 монет второго профиля, восстановление трёх алмазов, 4800 bits и эффектов первого; новый профиль пуст и без чужих buffs. Изолированы только DataAPI storage, Redis lookup coop roster (solo, возвращает null), подключение клиента и loader. Полный :type.skyblockgeneric:test + :loader:shadowJar BUILD SUCCESSFUL; profileCreationTest 7/7. Production Java не менялась; тот же JAR ранее стартовал mini17V, контейнер exited. Клиентский сценарий BASE-02 остаётся TODO; серверное создание теперь подтверждено. Следующая атомарная задача BASE-02.04: питомцы и задания через полный переход.

13.12 · BASE-02.03 · DONE (часть): GUIRecipeCategory возвращал пустой список вместо вычисленных доступных рецептов; исправлен возврат recipes. Файлы: GUIRecipeCategory.java, ProfileCreationPersistenceTest.java. Новый тест сначала красный на пустом списке, после исправления проверяет настоящий Minestom inventory, предмет и стрелку следующей страницы, меньший набор нового профиля и возврат к исходному набору. profileCreationTest 7/7; полный test + loader:shadowJar BUILD SUCCESSFUL (144 tests, 0 failures/errors, 1 skipped). Новый JAR стартовал за 11.5 s и получил mini17V; контейнер остановлен, состояние exited. Клиентский end-to-end не проверен. Следующий шаг: полный ProfileSwitcher с настоящим SkyBlockDomain. BASE-02.03 остаётся IN_PROGRESS.

13.12 · BASE-02.03 · checkpoint 7629eae8b: ProfileCreationPersistenceTest.java — настоящий SkyBlockDomain.applyToPlayer применяет три алмаза первого профиля, cookie/God Potion и 4800 bits; после очистки инвентаря (как в ProfileSwitcher) и выбора второго профиля слот пуст, эффекты/статистические усиления отсутствуют, bits 0, cookie неактивен, полёт отключён. Конфигурации предметов загружаются настоящим парсером. build.gradle.kts: выделен profileCreationTest с корнем проекта как workingDir и зависимостью обычного test; остальные тесты сохранили рабочую директорию (общая смена ломала ExperimentationItemConfigTest). Полный test + loader:shadowJar BUILD SUCCESSFUL, профильные тесты 6/6. Production Java не менялась; startup той же реализации ранее подтверждён mini17F. Проверка GUI рецептов и целого переключения в клиенте остаётся открытой; BASE-02.03 IN_PROGRESS.

13.12 · BASE-02.03 · checkpoint 7848d0060: ProfileCreationPersistenceTest.java — проверен настоящий ProfileSwitcher.switchTo: успешный выбор второго профиля и восстановление после искусственного отказа load первого. Проверены result, выбранный ID в account index, ID загруженного handler, монеты и снятие dataTransitioning. Доменные операции load/save/apply подменены тестовым хранилищем; это не доказательство работы настоящего SkyBlockDomain.applyToPlayer или клиентского инвентаря. Пять профильных тестов проходят; полный :type.skyblockgeneric:test + :loader:shadowJar — BUILD SUCCESSFUL. Production-код не менялся; startup текущего JAR ранее проверен на mini17F. Далее: реальное применение профиля (инвентарь, рецепты, эффекты) и клиентская проверка; BASE-02.03 остаётся IN_PROGRESS.

13.12 · BASE-02.03 · checkpoint ab8563a22: ProfileCreationPersistenceTest.java — добавлена проверка успешного подтверждения Ironman через обработчик кнопки. Документ нового профиля, режим, отдельный island UUID, нулевые монеты и сохранность исходных 123 монет проверены; временный link освобождён до запроса switch. Переход намеренно прекращён состоянием offline в тестовом игроке после создания: это не доказательство полного входа в профиль. Четыре теста создания проходят; полный :type.skyblockgeneric:test + :loader:shadowJar — BUILD SUCCESSFUL, 141 tests, 0 failures/errors, 1 skipped. Production-код этим checkpoint не менялся; серверный запуск той же реализации подтверждён предыдущим mini17F. Следующая проверка: полный switch с применением данных и корректный выбор созданного профиля. BASE-02.03 остаётся IN_PROGRESS.

Одна подзадача за раз: нужные файлы → минимальная реализация → сборка и автотесты → серверная проверка с deadline → git checkpoint → обновление этого файла. Ревью текущей задачи можно делегировать; другие механики параллельно не изменять. Долгие команды ограничивать таймаутом, тестовые серверы останавливать. В выводе ошибки, предупреждения и последние 40–60 строк. Максимум три осмысленные попытки одной ошибки; затем BLOCKED с точной ошибкой и гипотезой и короткий отчёт. Перед изменениями живых данных — бэкап. Не откатывать существующие незакоммиченные изменения.

Для каждой подзадачи записывать конкретные изменённые файлы, результат сборки/тестов, проверку поведения и commit. Каждая строка «каждый ... отдельно» — очередь отдельных экземпляров, которую необходимо раскрыть перед работой над каталогом; запрещено отмечать весь каталог DONE по одному примеру.

## 1. Непрерывная прогрессия, сохранения и ограничения

- [~] IN_PROGRESS **BASE-01 · P0 · СВЕРКА.** Пройти новый Classic-профиль без команд администратора: остров → Hub → первые коллекции, крафт и броня → доступ к следующим островам. Автотест серверного маршрута прошёл; `sendTo` подменён, полное прохождение в Minecraft-клиенте с выходом и повторным входом остаётся открытым. **Готово:** весь стартовый маршрут воспроизводится на новом профиле и сохраняется после выхода.

- [x] DONE **BASE-01.01** — Стартовый сундук и первый миньон. Файлы: `type.island/src/main/java/net/swofty/type/island/lifecycle/StarterChestStep.java`, `type.island/src/main/java/net/swofty/type/island/lifecycle/FirstMinionStep.java`, `type.skyblockgeneric/src/test/java/net/swofty/type/skyblockgeneric/user/island/IslandLifecycleTest.java`. Проверка: `:type.skyblockgeneric:islandLifecycleTest --offline` — 11/11, 0 failures/errors/skips; проверены содержимое сундука, первый Cobblestone Minion I, наличие до прибытия, сохранение сундука и отсутствие повторного создания миньона после reload. Commit: — (изменения не закоммичены).
- [x] DONE **BASE-01.02** — Jerry и первый переход в Hub. Файлы: `type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/mission/missions/MissionTalkJerry.java`, `MissionUseTeleporter.java`, `type.skyblockgeneric/src/test/java/net/swofty/type/skyblockgeneric/mission/StartingProgressionTest.java`. Проверка: `StartingProgressionTest` 9/9 в полном `:type.skyblockgeneric:test`; проверены диалог Jerry, продолжение миссии, первое пересечение портала и однократный transfer в SKYBLOCK_HUB. Commit: — (изменения не закоммичены).
- [x] DONE **BASE-01.03** — Первые коллекции и крафт. Файлы: `ActionCollectionAdd.java`, `ProfileCreationPersistenceTest.java`, `ProfileRecipeTest.java`. Проверка: `profileCreationTest` 11/11 и `ProfileRecipeTest` 26/26; добыча Oak Log через обработчик, коллекции Oak Log/Wheat, крафт досок, верстака, палок и деревянной кирки, изоляция по профилям и восстановление после reload. Commit: — (рабочая копия).
- [x] DONE **BASE-01.04** — Стартовая броня и следующий остров. Файлы: `ProfileCreationPersistenceTest.java`, `LaunchPads.java`, `warps/TravelScrollIslands.java`. Проверка: `profileCreationTest` 11/11; порог Wheat 249/250, крафт и экипировка всех четырёх частей Farm Suit, Farming XP, открытие места, запросы переноса Hub → Farming Islands → Hub и восстановление Farm Suit/Farming XP после reload. Сетевой перенос проверяется отдельно в BASE-01. Commit: — (рабочая копия).

- [~] IN_PROGRESS **BASE-02 · P0 · СВЕРКА.** Повторить создание, переключение двух профилей, смену островов, выход и рестарт в настоящем клиенте. Автотесты исправленных профилей уже есть. **Готово:** монеты, вещи, питомцы, задания, остров и Garden не смешиваются и не откатываются. Остались пункты с отметкой IN_PROGRESS ниже.

- [~] IN_PROGRESS **BASE-02.01** — Сохранение структурированных метаданных и обратное чтение острова.
- [x] DONE **BASE-02.01.01** — Версионированные JSON Map/List, Polar bytes отдельно, числа version / lastSaved / позиции читаются типами. Файлы: type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/data/monogdb/IslandDatabase.java; тесты IslandDatabaseTest.java, IslandLifecycleTest.java (type.skyblockgeneric/src/test). Проверка: type.skyblockgeneric:test — 131 тест, 0 failures, 0 errors, 1 skipped; выделенные IslandDatabase 4/4 и Minestom lifecycle 7/7; BUILD SUCCESSFUL за 1 минуту. Checkpoint: ae23a0d65.
- [x] DONE **BASE-02.01.02** — Безопасное чтение старых Map/List. Файлы: IslandDatabase.java, IslandDatabaseTest.java, IslandLifecycleTest.java. Полный test: 135 tests, 0 failures/errors, 1 skipped. Commit: 8f65b21a1.
- [x] DONE **BASE-02.02** — Общая загрузка и защита прибытия/выгрузки. Файлы: SkyBlockIsland.java, IslandLifecycleTest.java. Проверка: lifecycle 10/10; loader:shadowJar BUILD SUCCESSFUL 13.12; свежий JAR в отдельном Docker: Started server, Received server name mini15A; остановлен docker stop. Shutdown: Redis Socket is closed. Клиентское прохождение ещё не подтверждено. Commit: 2f1d4564a.
- [x] DONE **BASE-02.03** — Создание двух независимых профилей. Исправлены общая ссылка shopping_data и утечка временного coop link при отказе записи. Файлы: PlayerShopDataSerializer.java, GUIProfileCreate.java, ProfileCreationPersistenceTest.java. Commits: 86bf0754b, 613076d87. Три теста создания, включая реальный обработчик кнопки при отказе flush; принудительный повтор profileCreationTest и SkyBlock test завершился успешно: 144 теста, 0 failures/errors, 1 skipped; профиль — 7/7. loader:shadowJar собран успешно. 14.12 проверено создание дополнительного Classic на mini3E через Profile Management и вход на его отдельный остров. Исправление входа 25cf660a6, проверка 07d8d3e2e.
- [x] DONE **BASE-02.04** — Серверный полный switch: вещи (c2c779d82), выбранный экземпляр питомца, активные/завершённые задания, customData и прогресс A → B → A проверены. Файлы: ProfileCreationPersistenceTest.java. profileCreationTest 7/7; полный test + loader:shadowJar BUILD SUCCESSFUL; production та же, startup mini17V ранее подтверждён. Проверено в клиенте 26.3 на mini3O и mini3F. Исправлены сохранение первой миссии, сброс её полосы и конкурентное чтение способностей. Файлы SkyBlockDomain.java, SkyBlockDataHandler.java, MissionBreakLog.java, DatapointPetData.java, ProfileCreationPersistenceTest.java. Коммиты 99c6fbf18, 917366d2e, 7ae507581. Проверка профилей 8/8, весь SkyBlock 146 тестов, один пропуск, ошибок нет.
- [x] DONE **BASE-02.05** — Две отдельные JVM через временный настоящий Redis: запись и восстановление account index/выбранного профиля, двух island UUID, имён, монет 123/456, bits 4800/0 и трёх алмазов прошли (write 1/1, read 1/1). Файлы: ProfileRedisPersistenceTest.java, build.gradle.kts; отдельные opt-in задачи profileRedisWriteTest/profileRedisReadTest. Полный SkyBlock test + loader:shadowJar BUILD SUCCESSFUL. Redis остановлен; production та же (startup mini17V). Проверен выход с mini3O и вход через qwe на новую JVM mini3F. Снимки всех трёх профилей сверены. Установленная сборка 7ae507581, проверка 761a02717.
- [~] IN_PROGRESS **BASE-02.06** — Изоляция острова и Garden. Исправлен незавершающийся future при ошибке загрузки Garden: ошибка передаётся ожидающему switch, незавершённые поля очищаются. Файлы: SkyBlockGarden.java, GardenLifecycleTest.java, type.garden/build.gradle.kts. Тест сначала падал с TimeoutException; затем проверены два отказа, восстановление шаблона, успешная повторная загрузка и выгрузка. Полный :type.garden:test + :type.skyblockgeneric:test + :loader:shadowJar BUILD SUCCESSFUL. Свежий Garden JAR стартовал за 8.4 s, имя mini17A; контейнер остановлен. 14.12 в Minecraft 26.3 команда /garden вернула Unknown command. Исправлены имена garden и gar в GardenCommand.java. ProfileCreationPersistenceTest.java проверяет регистрацию обоих имён. Сборка прошла, Garden mini17S зарегистрирован и остановлен. Клиентская проверка ограничена выбранным профилем Celery. Commit: 73109788a. На Celery команда /garden открыла пустой мир из-за отсутствия garden_default.polar. После /is совпали контрольные суммы десяти полей. В SkyBlockGarden.java при отсутствии шаблона новый мир создаётся штатным генератором. ActionPlayerTeleport.java возвращает игрока на остров при ошибке прибытия. GardenLifecycleTest.java проверяет пол, пшеницу, ошибку чтения и возврат. Прошли 10/10 тестов Garden и сборка JAR. Сервер mini4J зарегистрировался за 6,641 с. Прокси не подтвердил первый перенос после перезапуска. Коммит a66b65e00. 15.12 после старта серверов обе пары команд /garden → /is и /gar → /island сработали в Minecraft 26.3. Появление на дорожке с посевами, сохранение Polar в Mongo после обоих выходов и совпадение десяти контрольных сумм Redis подтверждены. Другие живые профили не переключались.

- [x] **BASE-03 · P0 · ИСПРАВЛЕНО.** Сбой очереди сохранения блокирует переход до подтверждённой записи. Неуспешные значения не теряются при выгрузке, повторная запись восстанавливается после возвращения хранилища. `DataWriteQueueTest` проверяет отказ, восстановление, последовательность записей и прерванное ожидание; `DataHandlerPersistenceTest` проверяет передачу ошибки вызывающему коду. Исправления установлены на игровые серверы.

Исторический DONE: DataWriteQueueTest и DataHandlerPersistenceTest; установленная сборка описана в прежнем отчёте. Повторная проверка ещё не выполнялась.

- [~] IN_PROGRESS **BASE-04 · P1 · ЧАСТЬ.** `SKILL`, `SLAYER`, `DUNGEON_SKILL`, `DUNGEON_TIER` и `PENDING` реализованы и покрыты проверками требований; `ProfileRecipeTest` прошёл 63/63. Catacombs profile bridge сохраняет завершённый результат, но production dungeon-run lifecycle ещё не подключён. Остаётся проверить все пути применения требований и полный Catacombs run flow.

- [x] DONE **BASE-04.01** — Skill requirements. Файлы: ItemRequirementsComponent.java, ItemConfigParser.java, ItemLore.java, ProfileRecipeTest.java. Проверка: 12 тестов требований прошли, уровень навыка на границе допуска совпадает с подсказкой. Commit: 00b41fc2f, 73109788a.
- [x] DONE **BASE-04.02** — Slayer requirements. Файлы: ItemRequirementsComponent.java, ItemConfigParser.java, ItemLore.java, ProfileRecipeTest.java. Проверка: 12 тестов требований прошли, тип Slayer и порог XP зависят от активного профиля. Commit: 00b41fc2f, 73109788a.
- [~] IN_PROGRESS **BASE-04.03** — Catacombs level requirements. Сохранение и чтение уровня остаются рабочими; добавлен `CatacombsProgressionService.recordCompletedRun`, который принимает completed `CatacombsRunState`, проверяет участие игрока, повышает level до рассчитанного runtime результата и сохраняет его через `DatapointCatacombs`. `CatacombsRunState` теперь публикует floor/mode/party и completed state. Тест `CatacombsProfileTest.completedRunRecordsFloorAndLevelForItsPartyMember` проверяет запись и reload. Полный `:type.dungeonhub:test --offline` прошёл. Остаётся подключить bridge к production dungeon-run lifecycle, который сейчас не запускается из `CatacombsGateView`.
- [~] IN_PROGRESS **BASE-04.04** — Completion requirements теперь получают completed floor через тот же bridge: только completed run и участник party могут добавить `floor.ordinal()` в `completedFloors`; failed/non-party run не меняет профиль. Тест `failedRunOrNonPartyPlayerCannotGainCatacombsProgress` и persistence часть `completedRunRecordsFloorAndLevelForItsPartyMember` прошли. Production dungeon-run lifecycle пока отсутствует, поэтому пункт не отмечен DONE.
- [x] DONE **BASE-04.05** — PENDING requirements. Файлы: ItemRequirementsComponent.java, ItemConfigParser.java, ItemLore.java, ProfileRecipeTest.java. Проверка: 12 тестов требований прошли, незавершённое условие видно в описании и блокирует применение, некорректные условия не пропускаются. Commit: 00b41fc2f, 73109788a.

- [~] IN_PROGRESS **BASE-05 · P1 · СВЕРКА.** `/warp`, travel scroll, Fast Travel, launch pad и повторный вход используют проверяемые progression gates. Rhys теперь требует Mining XII и 10 каждого из любых трёх разных enchanted minerals; граница XP и атомарность проверены. Открыта ручная проверка NPC interaction/live-client route.

- [x] DONE **BASE-05.01** — Доступ через `/warp`, NPC и launch pad проверяется едиными island skill gates; `/warp` и Fast Travel требуют unlock + `ensureCanAccess`, NPC Rhys проверяет Mining XII, launch pad проверяет `shouldAllow` до transfer. Тесты: `ProfileRecipeTest.warpCannotDiscoverAnUnvisitedIsland`, `visitingAnIslandDoesNotBypassItsSkillRequirement`, стартовый launch-pad маршрут в `ProfileCreationPersistenceTest`, `GUIFastTravelTest.everyIslandWithAProgressionGateUsesTheSameGateForWarpAndFastTravel`. Файлы: `TravelScrollIslands.java`, `WarpCommand.java`, `GUIFastTravel.java`, `ActionPlayerLaunchPads.java`, `NPCHandlerRegistry.java`.
- [x] DONE **BASE-05.02** — Все `TravelScrollIslands`, включая Jerry, представлены в Fast Travel slots; каждый progression destination имеет typed requirement, Jerry доступен без profile unlock. Тесты: `GUIFastTravelTest.everyIslandHasAFastTravelSlot`, `everyIslandWithAProgressionGateUsesTheSameGateForWarpAndFastTravel`, `jerrysWorkshopIsAvailableAsAFastTravelDestination`.
- [x] DONE **BASE-05.03** — Все `TravelScrollType` разрешаются в destination island; scroll unlock и island access проверяются перед transfer, а scroll locations/server types используются единым warp path. Тест: `GUIFastTravelTest.everyTravelScrollResolvesToItsFastTravelIsland`; проверка `/warp <scroll>` находится в `WarpCommand`.
- [~] IN_PROGRESS **BASE-05.04** — Rhys сначала проверяет Mining XII и только затем атомарно принимает 10 каждого из любых трёх разных типов: `ENCHANTED_COAL`, `ENCHANTED_IRON_INGOT`, `ENCHANTED_GOLD_INGOT`, `ENCHANTED_LAPIS_LAZULI`, `ENCHANTED_REDSTONE`. Тесты `rhysAcceptsAnyThreeDifferentDwarvenMinesMaterialsAtomically` и `rhysChecksMiningXiiBeforeChargingMaterials` прошли: проверены материал-комбинации, отсутствие списания при нехватке и boundary на XP ровно до/на Mining XII. Остаётся проверить весь вход через реальный `NPCRhys` interaction и live-client route.
- [x] DONE **BASE-05.05** — Повторный `/warp` на visited island не обходит skill gate, а unvisited island отклоняется; профильное visited state хранится и добавляется при загрузке целевого island. Тесты: `warpCannotDiscoverAnUnvisitedIsland`, `visitingAnIslandDoesNotBypassItsSkillRequirement`, `SkyBlockDomain` visited-island persistence path.

- [x] DONE **BASE-06 · P1 · РИСК.** Разделение Cookie / God Potion между профилями. `InteractableRegistry.reapplyPersistentBuffs()` читает Redis-ключи по UUID аккаунта без UUID профиля. **Готово:** проверены нужная область действия, срок, повторное применение и истечение при переключении профилей; чужой профиль не получает неподтверждённый баф. 14.12 сроки берутся из текущего профиля. Повторное применение, переключение и истечение проверены на Minestom. Commit: 73109788a.

- [x] DONE **BASE-06.01** — God Potion по профилям. Файлы: InteractableRegistry.java, PlayerStatistics.java, SkyBlockPlayer.java, ProfileCreationPersistenceTest.java. Проверка: 10/10 тестов профилей, God Potion не переносится между профилями и повторная загрузка не удваивает характеристики. Commit: 73109788a.
- [x] DONE **BASE-06.02** — Cookie по профилям. Файлы: InteractableRegistry.java, PlayerStatistics.java, SkyBlockPlayer.java, ProfileCreationPersistenceTest.java. Проверка: 10/10 тестов профилей, продление на четыре дня даёт 4800 Bits один раз и не сбрасывает чужой эффект скорости. Commit: 73109788a.
- [x] DONE **BASE-06.03** — Bits и рецепты по профилям. Файлы: ProfileCreationPersistenceTest.java, ProfileRecipeTest.java. Проверка: 10/10 тестов профилей, A → B → A сохраняет раздельные Bits и список доступных рецептов. Commit: 73109788a.
- [x] DONE **BASE-06.04** — Истечение и восстановление эффектов. Файлы: InteractableRegistry.java, PlayerStatistics.java, SkyBlockPlayer.java, ProfileCreationPersistenceTest.java. Проверка: 10/10 тестов профилей, истечение снимает только собственные бонусы и выданный Cookie полёт. Независимый полёт сохраняется. Commit: 73109788a.

- [~] IN_PROGRESS **BASE-07 · P1 · СВЕРКА.** Ironman: проверить реальные ограничения добычи, доступа, торговли, подарков и получения вещей. Сейчас `ProfileMode` содержит Classic и Ironman. Само наличие пункта создания не доказывает реализацию всех правил режима. **Готово:** выбранный режим последовательно применяется во всех связанных системах. 14.12 проверены рынок, аукцион, запрос торговли и подбор выброшенных предметов. Передача между игроками и подарки остаются открытыми.

- [x] DONE **BASE-07.01** — Bazaar Ironman. Файлы: BazaarConnector.java, BazaarAwarder.java, GUIBazaar.java, GUIBazaarItem.java, SoloMarket.java, SoloMarketView.java, SoloMarketTransactionsTest.java. Проверка: 40 тестов рынка прошли, 1 пропущен. разрешена мгновенная покупка Booster Cookie, продажи и заявки отклонены. Commit: 414fc6044, dc4a657dc.
- [x] DONE **BASE-07.02** — Auction House Ironman. Файлы: GUIAuctionHouse.java, GUIAuctionViewItem.java, GUIAuctionBrowser.java, GUIAuctionCreateItem.java, SoloMarket.java, SoloMarketTransactionsTest.java. Проверка: 40 тестов рынка прошли, 1 пропущен. покупка, создание лота, ставка и получение через старое меню отклонены. Commit: 414fc6044, dc4a657dc.
- [~] IN_PROGRESS **BASE-07.03** — Торговля и подарки Ironman. Файлы: GUIViewPlayerProfile.java, SoloMarketTransactionsTest.java. Проверка: 40 тестов рынка прошли, 1 пропущен. кнопка запроса доступна только для общего острова кооператива. Обмен и отправка подарков не реализованы. Commit: 414fc6044, dc4a657dc.
- [x] DONE **BASE-07.04** — Допустимое получение предметов Ironman. 22.12 исправлено чрезмерное owner-only ограничение. Дроп доступен владельцу исходного профиля и участникам его кооператива с текущими IS_COOP/ISLAND_UUID; при смене профиля или выходе из кооператива доступ теряется. Видимость использует ту же проверку, а общий ItemPickup больше не обходит её. Между владельцами, профилями и разными группами доступа стаки не объединяются. Файлы: DroppedItemEntityImpl.java, ActionPlayerItemPickup.java, ActionItemDrop.java, ItemPickup.java, VanillaItemEntity.java, SoloMarketTransactionsTest.java. Minestom-тесты проверяют два разных профиля кооператива, постороннего, видимость, оба обработчика подбора, повторную выдачу и перезагрузку профиля; giveLoot продолжает выдавать обычную награду Ironman. :type.skyblockgeneric:soloMarketTest -x :type.skyblockgeneric:profileCreationTest -x :type.skyblockgeneric:itemPresentationTest --offline — SoloMarketTransactionsTest 38/38, SoloMarketTest 15/15, SoloMarketCatalogTest 1 пропуск. Клиентская проверка и установка нового JAR этим прогоном не подтверждались.

- [~] **BASE-08 · P2 · IN_PROGRESS.** Stranded: режим `ProfileMode` и создание отдельного профиля реализованы в BASE-08.01. Проверены загрузка острова и локальные переходы. NPC, ресурсы, награды коллекций и межсерверная проверка ещё открыты. **Готово:** реализован и проверен весь самостоятельный игровой цикл Stranded.

- [x] DONE **BASE-08.01** — Выбор Stranded и Ironman через GUIProfileSelectSpecialMode и подтверждение в GUIProfileCreate создают независимый профиль. ProfileCreationPersistenceTest проверяет UUID, режим и раздельный баланс после загрузки. Commit: a4ab11ada.
- [ ] TODO **BASE-08.02** — NPC Stranded. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [~] IN_PROGRESS **BASE-08.03** — SkyBlockDomain передаёт загруженный режим в SkyBlockIsland. IslandLifecycleTest проверяет все три режима, сундук и повторную загрузку. Лишние предметы убраны. Специальные источники ресурсов ещё открыты. Commit: a4ab11ada.
- [~] IN_PROGRESS **BASE-08.04** — CollectionCategories, GUICollections и DatapointCollection разделяют режимы. CollectionCategoriesTest проверяет загрузку stranded.yml из корня, отсутствие дублей и расчёт прогресса. Список специальных коллекций пуст, награды не реализованы. Commit: a4ab11ada.
- [~] IN_PROGRESS **BASE-08.05** — ProfileTravelPolicy подключена к TravelScrollIslands и ActionPlayerTravel. ProfileCreationPersistenceTest проверяет запрет Hub, портал и возврат домой в Minestom. Проверка переходов между запущенными серверами остаётся открытой. Commit: a4ab11ada.

## 2. Аксессуары, Magical Power, экипировка и сборки

- [x] DONE **BUILD-01 · P1.** Сохранение Thaumaturgist Power, масштабирование по MP, замена бонусов и полный NPC Maxwell → меню выбора → подтверждение проверены.

- [x] DONE **BUILD-01.01** — Выбор и сохранение силы Maxwell. Файлы: `type.hub/src/main/java/net/swofty/type/hub/npcs/NPCMaxwell.java`, `GUIMaxwell.java`, `GUIPowerSelection.java`, `LoadoutManager.java`, `type.hub/src/test/java/net/swofty/type/hub/gui/MaxwellPowerSelectionTest.java`. Адресный класс `MaxwellPowerSelectionTest`: 11/11; проверены NPC interaction, переходы GUI, Combat gate, выбор No Power/Thaumaturgist Power и восстановление профиля. Commit: — (рабочая копия).
- [x] DONE **BUILD-01.02** — Масштабирование силы от MP. Файлы: `AccessoryPower.java`, `LoadoutManager.java`, `ProfileRecipeTest.java`. Проверка: `ProfileRecipeTest` 26/26; у Commando при 250 MP бонус Strength равен 81, при 425 MP выше, `powerStatistics` берёт MP текущего игрока. Commit: — (рабочая копия).
- [x] DONE **BUILD-01.03** — Применение и снятие силы. Файлы: `LoadoutManager.java`, `PlayerStatistics.java`, `ProfileRecipeTest.java`. Проверка: `ProfileRecipeTest` 29/29; при 250 MP итоговый Strength показывает +81 у Warrior, после смены +46 у Fortuitous без сложения эффектов, при снятии возвращается к базовому значению. Commit: — (рабочая копия).

- [x] DONE **BUILD-02 · P1.** GUI изучения расходует девять подходящих Power Stones и разблокирует силу для выбора. Проверены требования, сохранение и отсутствие повторной оплаты.

- [x] DONE **BUILD-02.01** — Расход Power Stones при изучении. Файлы: `GUIPowerStoneLearning.java`, `LoadoutManager.java`, `ProfileRecipeTest.java`. Проверка: `ProfileRecipeTest` 29/29; подтверждение в GUI снимает один Luxurious Spool с каждого из девяти слотов, Silky становится доступной для выбора. Commit: — (рабочая копия).
- [x] DONE **BUILD-02.02** — Требования и повторное изучение. Файлы: `GUIPowerStoneLearning.java`, `LoadoutManager.java`, `DatapointLoadouts.java`, `ProfileRecipeTest.java`. Проверка: `ProfileRecipeTest` 29/29; неполный набор и низкий Combat не расходуют камни, повторное подтверждение не списывает второй набор, изученная сила переживает сериализацию. Commit: — (рабочая копия).

- [x] DONE **BUILD-03 · P1.** Лимит Tuning Points зависит от текущего MP; распределение, сброс бонусов и сохранение шаблонов подтверждены автотестами.

- [x] DONE **BUILD-03.01** — Количество Tuning Points от MP. Файлы: `LoadoutManager.java`, `GUITuning.java`, `ProfileRecipeTest.java`. Проверка: `ProfileRecipeTest` 29/29; на 9/19/20 MP доступно 0/1/2 очка, при снижении MP бонус ограничен текущим бюджетом. Commit: — (рабочая копия).
- [x] DONE **BUILD-03.02** — Распределение и сброс tuning. Файлы: `LoadoutManager.java`, `PlayerStatistics.java`, `ProfileRecipeTest.java`. Проверка: `ProfileRecipeTest` 29/29; две настройки дают +2 Strength в итоговых характеристиках, превышение лимита и недопустимое снятие отклоняются, сброс очищает активное и сохранённое распределение. Commit: — (рабочая копия).
- [x] DONE **BUILD-03.03** — Сохранение tuning presets. Файлы: `DatapointLoadouts.java`, `LoadoutManager.java`, `ProfileRecipeTest.java`. Проверка: `ProfileRecipeTest` 26/26; шаблон сохраняет несколько характеристик, заменяет активное распределение целиком и сохраняется после сериализации профиля. Commit: — (рабочая копия).

- [x] DONE **BUILD-04 · P1.** Смена сборки применяет сохранённые Power и Tuning; очистка снимает старое распределение и возвращает Fortuitous. Проверки указаны ниже.

- [x] DONE **BUILD-04.01** — Сохранение power в loadout. Файлы: `LoadoutManager.java`, `DatapointLoadouts.java`, `ProfileRecipeTest.java`. Проверка: `ProfileRecipeTest` 26/26; выбор обновляет активную сборку, сохраняется после сериализации и применяется при переключении слотов. Commit: — (рабочая копия).
- [x] DONE **BUILD-04.02** — Применение tuning из loadout. Файлы: `LoadoutManager.java`, `GUILoadoutEdit.java`, `ProfileRecipeTest.java`. Проверка: `ProfileRecipeTest` 26/26; Strength первой сборки заменяется на Speed второй, бонус Strength исчезает из характеристик, очистка снимает настройку, данные первой сборки не затрагиваются. Commit: — (рабочая копия).

- [x] DONE **BUILD-05 · P1.** Jacobus открывает GUI покупки слотов; проверены цены, расход монет, сохранение и награда за пятую покупку. Проверки указаны ниже.

- [x] DONE **BUILD-05.01** — Покупка слотов Jacobus. Файлы: `NPCJacobus.java`, `NPCHandlerRegistry.java`, `GUIJacobus.java`, `DatapointAccessoryBag.java`, `JacobusPurchaseTest.java`. Проверка: `JacobusPurchaseTest` 10/10; путь от взаимодействия с NPC до покупки, все ступени цены, максимум 198 слотов, запрет покупки без монет и из устаревшего меню, сохранение купленных слотов. Commit: — (рабочая копия).
- [x] DONE **BUILD-05.02** — Однократные награды Jacobus. Файлы: `GUIJacobus.java`, `DatapointAccessoryBag.java`, `JacobusPurchaseTest.java`. Проверка: `JacobusPurchaseTest` 10/10; пятая покупка выдаёт один Jacobus Register даже при гонке, отметка переживает reload, при заполнении инвентаря используется stash. Commit: — (рабочая копия).

- [x] DONE **BUILD-06 · P1.** На контрольных наборах подтверждены семейства аксессуаров, Magical Power и применение уникальных пассивов. Проверки указаны ниже.

- [x] DONE **BUILD-06.01** — Семейства аксессуаров без дублей. Файлы: `DatapointAccessoryBag.java`, `AccessorySelectionTest.java`. Проверка: `AccessorySelectionTest` 17/17; все зарегистрированные ступенчатые семейства выбирают одну старшую ступень, у дублей той же ступени побеждает повышенная редкость независимо от порядка слотов. Commit: — (рабочая копия).
- [x] DONE **BUILD-06.02** — MP и recombobulation. Файлы: `DatapointAccessoryBag.java`, `SkyBlockPlayer.java`, `AccessorySelectionTest.java`. Проверка: `AccessorySelectionTest` 17/17; MP берёт редкость уникальных предметов в сумке, не учитывает инвентарь, сохраняет бонусы recombobulation и Hegemony после сериализации. Commit: — (рабочая копия).
- [x] DONE **BUILD-06.03** — Пассивы уникальных аксессуаров. Файлы: `PlayerStatistics.java`, `AccessorySelectionTest.java`. Проверка: `AccessorySelectionTest` 17/17; итоговые характеристики и breakdown используют одну ступень семейства, пассивы Farming и Affinity работают в нужных условиях, дубли не складываются. Commit: — (рабочая копия).

- [~] IN_PROGRESS **BUILD-07 · P1 · СВЕРКА.** Четыре equipment-слота, armor sets, Wardrobe и Loadouts: реальные пассивы, порядок пересчёта, требования и снятие эффектов. **Готово:** смена меню/сборки/профиля не оставляет старые бонусы и не создаёт предметы.

- [x] DONE **BUILD-07.01** — Четыре equipment-слота. Файлы: `PlayerStatistics.java`, `ProfileRecipeTest.java`. Серверный тест меню проверяет типы предметов, сохранение слотов, единственный возврат предмета в инвентарь и снятие его Defense, даже когда предмет попал в активную ячейку. Commit: — (рабочая копия).
- [~] IN_PROGRESS **BUILD-07.02** — Armor set bonuses. Файлы: `ArmorSetContext.java`, `ArmorSet.java`, `ItemLore.java`, `SkyBlockPlayer.java`, `ProfileRecipeTest.java`. Серверные тесты: недоступный по требованию предмет не учитывается в Wise Blood и счётчике лора; выполнение требования активирует эффект, снятие предмета его отменяет. Ступени Snorkeling прибавляют 0/2/5/10 Respiration и уменьшаются при снятии предметов. Клиентский прогон комплектов не выполнен. Commit: — (рабочая копия).
- [x] DONE **BUILD-07.03** — Wardrobe. Файлы: `GUIWardrobe.java`, `WardrobeService.java`, `ProfileRecipeTest.java`. Серверные тесты меню проверяют переключение A → B → A, снятие набора и сериализацию без потери или копий предметов, возврат вручную надетой брони, отказ для Ender Necklace в слоте шлема и закрытие меню без восстановления устаревшей брони. Commit: — (рабочая копия).
- [~] IN_PROGRESS **BUILD-07.04** — Loadout и снятие старых эффектов. Файлы: `LoadoutManager.java`, `WardrobeService.java`, `GUIWardrobe.java`, `DatapointLoadouts.java`, `GUIEquipmentSets.java`, `GUISkyBlockProfile.java`, `GUILoadoutEdit.java`, `GUILoadouts.java`, `ProfileRecipeTest.java`, `ProfileCreationPersistenceTest.java`. Серверные тесты меню: оригиналы брони и equipment перемещаются A → B → A без копий, ссылки сохраняются, старый Defense снимается, вручную надетые предметы возвращаются в инвентарь при замене, невыбранные слоты не меняются. Интеграционный тест смены профилей: экипировка и Wise Blood не переносятся в B; при возврате в A восстанавливаются ссылки, оригиналы и бонус. Новая сборка в Minecraft-клиенте не проверена. Commit: — (рабочая копия).

## 3. Оружие, луки, броня и улучшения

- [ ] **ITEM-01 · P1 · ЧАСТЬ.** Для каждого игрового оружия связать описание с работающей способностью. В `AbilityRegistry` небольшое число обработчиков относительно каталога; у 209 записей `weapons.yml` нет явного ability/lore/update. **Готово:** для каждого настоящего оружия указаны получение, требования, урон, пассив/активная способность, mana и cooldown. Обычные и служебные предметы не получают выдуманные способности. Список кандидатов: [WEAPONS_WITHOUT_ABILITY_LORE.txt](WEAPONS_WITHOUT_ABILITY_LORE.txt).

- [ ] TODO **ITEM-01.01** — Каждый предмет WEAPONS_WITHOUT_ABILITY_LORE: отдельная способность и источник. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **ITEM-02 · P1 · ЧАСТЬ.** Wither Impact. Серверные тесты покрывают телепорт, попадания, щит, применение свитков и активацию по их набору. Масштабирование урона и клиентская проверка ещё открыты. **Готово:** отдельно проверены scroll-механики, щит, отсутствие лечения, стоимость и масштабирование, а не только взрыв.

- [~] IN_PROGRESS **ITEM-02.01** — Wither Impact teleport и damage. Серверные тесты подтверждают 10 блоков в свободном проходе, остановку перед препятствием на уровне головы, магический урон от точки назначения и исключение отклонённого урона из счётчика попаданий. Wither Impact, Implosion и второй взрыв Shadow Warp используют общую формулу до защиты цели: `10000 × (1 + 0.3 × Intelligence / 100) × (1 + Ability Damage / 100)` при неотрицательном Intelligence. Базовый урон и коэффициент Intelligence для свитков сверены с [каталогом Hypixel](https://api.hypixel.net/v2/resources/skyblock/items); шесть тестов проверяют отдельные множители и все три способности. Клиентская сверка итогового урона открыта. Файлы: `AbilityRegistry.java`, `ProfileRecipeTest.java`, `item/ability/ItemPresentationTest.java`. Commit: — (рабочая копия).
- [~] IN_PROGRESS **ITEM-02.02** — Wither Shield absorption. Серверный прогон подтверждает списание 50 Vitality, `600 + 16 × уровень Catacombs` поглощения, независимость от щита Голема и сохранение телепорта с уроном при нехватке Vitality. Отдельный свиток накладывает тот же щит за 150 маны и 50 Vitality, без телепорта. Клиентское отображение и перенос ресурса между серверами открыты. Файлы: `SkyBlockPlayer.java`, `PlayerStatistics.java`, `SkyBlockDomain.java`, `LastStandAbility.java`, `AbilityRegistry.java`, `ProfileRecipeTest.java`. Commit: — (рабочая копия).
- [~] IN_PROGRESS **ITEM-02.03** — Wither Shield: серверные тесты подтверждают снижение принятого урона на 10%, возврат Vitality пропорционально неистраченному поглощению на 100-м тике и отсутствие лечения по [Hypixel SkyBlock 0.26.1 от 22.07.2026](https://hypixel.net/threads/hypixel-skyblock-0-26-1-new-player-improvements-harvest-feast-changes-healing-revamp-and-more.6127383/). Клиентский прогон не выполнен. Файлы: `SkyBlockPlayer.java`, `ProfileRecipeTest.java`. Commit: — (рабочая копия).
- [~] IN_PROGRESS **ITEM-02.04** — Scrolls и mana. Все пять клинков читают набор свитков для лора и правого клика: без свитков нет каста, частичный набор даёт отдельные способности, три свитка включают Wither Impact за 300 маны ([патч Hypixel](https://hypixel.net/threads/april-30-farming-island-follow-up-patch.4150652/)) с кулдауном 3 тика. С Ultimate Wise V и нужным уровнем Enchanting тест правого клика подтверждает 150 маны в лоре и однократное списание 150 (см. ITEM-07.01). Тесты также проверяют независимые кулдауны Implosion и Shield, притяжение и второй клик Shadow Warp без повторного списания маны, а также GUIAnvil: предпросмотр без расхода, применение одного свитка, сохранение через профиль и возврат дубликата. Клиентский прогон, точные параметры притяжения и порядок каста пары при нехватке маны не подтверждены. Файлы: `weapons.yml`, `AbilityComponent.java`, `AbilityRegistry.java`, `RegisteredAbility.java`, `ActionItemAbilityRightUse.java`, `PlayerAbilityHandler.java`, `ProfileRecipeTest.java`, `gui/inventories/anvil/ItemPresentationTest.java`. Commit: — (рабочая копия).

- [ ] **ITEM-03 · P1 · СВЕРКА.** Специальные луки: Juju, Terminator, Runaan, Hurricane, Bonemerang и прочие. Сейчас общий обработчик задаёт несколько стрел по ID, а shortbow использует фиксированный cooldown. **Готово:** проверены Attack Speed, специальные выстрелы, наведение, штрафы, расход стрел, урон и требования каждого лука. Обычная стрельба уже существует.

- [~] IN_PROGRESS **ITEM-03.01** — Juju стреляет без натяжения с базовым интервалом 10 тиков; Bonus Attack Speed меняет интервал по тикам. Требование Enderman Slayer V проверяется до расхода стрелы. Выстрел поражает до трёх целей, включая эндерменов, а смена оружия после выстрела не меняет его тип. 12 серверных проверок: пороги скорости, требование Slayer, расход и попадания. Радиус и выбор дополнительных целей требуют сверки в Minecraft-клиенте. Файлы: `ActionUseShortBow.java`, `ShortBowComponent.java`, `ActionUseBow.java`, `ArrowEntityImpl.java`, `PlayerActionArrowDamageMob.java`, `item/bow/juju/ItemPresentationTest.java`. Commit: — (рабочая копия).
- [~] IN_PROGRESS **ITEM-03.02** — Terminator: залп из трёх стрел расходует одну стрелу, работает против эндерменов и проверяет Enderman Slayer VII. Базовый кулдаун 0,5 с сокращается с Attack Speed; к обычным попаданиям применяется четверть Crit Chance. Три принятых попадания заряжают Salvation: левый клик тратит 1 Soulflow, луч останавливается на стене и критует по пяти ближайшим целям на линии в пределах 32 блоков. У способности отдельный кулдаун 5 тиков ([SkyBlock 0.19.4](https://hypixel.net/threads/skyblock-patch-notes-0-19-4-dungeons-qol-bug-fixes.5490381/)). Шесть серверных тестов прошли, в том числе смена профиля с летящими стрелами. Открыты клиентская сверка, лор и индикация заряда, точный расчёт урона луча и требование Catacombs для улучшенного лука. Файлы: `ActionUseBow.java`, `ActionUseShortBow.java`, `ArrowEntityImpl.java`, `PlayerActionArrowDamageMob.java`, `PlayerStatistics.java`, `item/bow/terminator/ItemPresentationTest.java`. Commit: — (рабочая копия).
- [~] IN_PROGRESS **ITEM-03.03** — Runaan: залп из трёх стрел расходует одну стрелу; две боковые наносят 40% итогового урона, центральная сохраняет полный урон. Признак боковой стрелы установлен при выстреле и не меняется при смене предмета. Два серверных сценария проверяют расход, попадания Runaan и отсутствие штрафа у Hurricane. Источник множителя: [Minikloon, Runaan's Bow Damage](https://hypixel.net/threads/runaans-bow-damage.2317039/#post-16556833). Наведение, радиус и выбор цели, сверка в Minecraft-клиенте открыты. Файлы: `ActionUseBow.java`, `ArrowEntityImpl.java`, `PlayerActionArrowDamageMob.java`, `item/bow/ItemPresentationTest.java`. Commit: — (рабочая копия).
- [~] IN_PROGRESS **ITEM-03.04** — Hurricane: Tempest повышает число стрел с одной до пяти на 20/50/100/250 убийствах; залп тратит одну стрелу. Прямое убийство зачтено конкретному луку, если он ещё в инвентаре, даже после смены слота. `bow_kills` и пороги 20/100/250 найдены в [Hypixel Auctions API](https://api.hypixel.net/#tag/SkyBlock/paths/~1v2~1skyblock~1auctions/get), 50 — в [историческом обсуждении](https://hypixel.net/threads/suggestion-expand-the-tempest-ability.2181910/page-2#post-15948259). 13 адресных тестов проверяют границы, расход стрел, веер пяти стрел и смертельное попадание после смены лука. Клиентская сверка, точный веер двух и четырёх стрел и правила зачёта непрямых убийств открыты. Файлы: `ItemAttributeBowKills.java`, `ActionUseBow.java`, `ArrowEntityImpl.java`, `PlayerActionArrowDamageMob.java`, `item/bow/ItemPresentationTest.java`. Commit: — (рабочая копия).
- [~] IN_PROGRESS **ITEM-03.05** — Bonemerang и Fragged Bonemerang запускают Swing по правому клику после Floor IV: кость поражает до 10 целей, возвращается с двойным уроном и разбивается о стену или при встрече с одиннадцатой целью. Пока летит или восстанавливается, недоступен только брошенный экземпляр. Пять серверных тестов проверяют обе версии, оба направления полёта, смену оружия, коллизии и требование этажа. Проверка в клиенте и выдача из сундуков реального забега открыты. Файлы: `weapons.yml`, `AbilityRegistry.java`, `BonemerangAbility.java`, `ActionItemAbilityRightUse.java`, `item/ability/bonemerang/ItemPresentationTest.java`. Commit: — (рабочая копия).
- [~] IN_PROGRESS **ITEM-03.06** — Луки и shortbow расходуют одну стрелу из выбранного стака, удаляют пустой стак и сохраняют приоритет стрел из инвентаря. В колчане выбирается самая сильная доступная стрела; индикатор отправляется клиенту без замены серверного предмета меню. Интерфейс отклоняет предметы, не являющиеся стрелами, до изменения слота, сохраняет ванильные стрелы как Flint Arrow и оставляет обычные действия в нижнем инвентаре доступными. Четыре серверных теста колчана прошли. Диалог Jax больше не засчитывает Target Practice I; разговор после испытания открывает доступ к магазину. Попадания до старта и во время чужого timed activity не засчитываются, попытка отменяется при выходе. Четыре теста Hub прошли. Ассортимент и покупки у Jax, Arrow Swapper, расширение GUI и проверка в Minecraft-клиенте открыты. Источник: [SkyBlock 0.19.2](https://hypixel.net/threads/skyblock-patch-0-19-2-garden-and-misc-qa-fixes.5448928/). Файлы: `DatapointQuiver.java`, `SkyBlockPlayer.java`, `ActionUseShortBow.java`, `ActionPlayerChangeHypixelMenuDisplay.java`, `ActionPlayerClickItem.java`, `GUIQuiver.java`, `item/quiver/ItemPresentationTest.java`, `NPCJax.java`, `ActionPlayerHandleTargetArchery.java`, `NPCJaxTest.java`. Commit: — (рабочая копия).

- [ ] **ITEM-04 · P1 · СВЕРКА.** Магическое оружие, healing wands, orbs, summons и специальные пассивы: отдельно проверять настоящий эффект каждого доступного предмета. **Готово:** предмет действует по своему назначению, учитывает стоимость/ограничения и не остаётся только набором характеристик.

- [ ] TODO **ITEM-04.01** — Каждое магическое оружие: отдельная способность. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [~] IN_PROGRESS **ITEM-04.02** — Четыре Zombie Slayer healing wand подключены к отдельным способностям Small/Medium/Big/Huge Heal. Тесты проверяют порог Slayer непосредственно ниже и на уровне предмета, расход 25 Vitality вместо маны, импульс сразу при применении, дальнейшее лечение раз в секунду с индивидуальными силой и длительностью, кулдаун 1 сек., предел максимального здоровья, замену предыдущего незавершённого лечения и очистку при сбросе профиля. Проверка `:type.skyblockgeneric:test --offline`: 1 062 теста, 0 ошибок и падений, 1 пропуск в `soloMarketTest` (`SOLO_MARKET_LIVE_FIXTURE`). Проверка выполнена в Minestom, клиентская проверка каста и полосы Vitality остаётся открытой. Файлы: `configuration/skyblock/items/weapons.yml`, `type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/ability/AbilityRegistry.java`, `RegisteredAbility.java`, `type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/ItemLore.java`, `type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/user/SkyBlockPlayer.java`, `PlayerStatistics.java`, `type.skyblockgeneric/src/test/java/net/swofty/type/skyblockgeneric/item/ProfileRecipeTest.java`. Источник параметров и уровней Slayer: [Hypixel SkyBlock 0.26.1](https://hypixel.net/threads/hypixel-skyblock-0-26-1-new-player-improvements-harvest-feast-changes-healing-revamp-and-more.6127383/) и официальные item tooltips в `.gradle/solo-market/auctions-live.json`. Commit: — (рабочая копия).
- [~] IN_PROGRESS **ITEM-04.03** — Добавлены четыре deployable Power Orb с официальными item IDs, rarity, skull textures и Sven Slayer II/IV/VI/VII requirements. Способности списывают 50% максимальной маны и 50 Vitality; tooltip и runtime синхронизированы по лечению, статам, радиусу и длительности. Аура действует 60 секунд вокруг зафиксированной точки, ограничивает до пяти ближайших игроков, а при пересечении применяет только наиболее высокий tier, если игрок входит в его фактическую пятёрку. В точке cast появляется armor-stand с PLAYER_HEAD, содержащим профиль из configured skull texture; reset профиля, смерть или удаление владельца отменяют задачу и удаляют entity. Адресные тесты проверяют регистрации, Slayer gates, combined cost, healing, лимит целей, pinned center, динамический вход/выход цели, expiry, overlap и наличие server entity. Последний полный `:type.skyblockgeneric:test --offline` прошёл после изменения tooltip description. Не подтверждена только фактическая клиентская отрисовка головы на активном ресурс-паке. Файлы: `configuration/skyblock/items/weapons.yml`, `type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/ability/AbilityRegistry.java`, `RegisteredAbility.java`, `abilities/PowerOrbAbility.java`, `SkyBlockPlayer.java`, `SkyBlockDomain.java`, `type.skyblockgeneric/src/test/java/net/swofty/type/skyblockgeneric/item/ProfileRecipeTest.java`. Источники: [Hypixel SkyBlock 0.26.1](https://hypixel.net/threads/hypixel-skyblock-0-26-1-new-player-improvements-harvest-feast-changes-healing-revamp-and-more.6127383/), [Hypixel SkyBlock Items API](https://api.hypixel.net/v2/resources/skyblock/items), local Hypixel auction tooltip snapshot `.gradle/solo-market/auctions-live.json`. Commit: — (рабочая копия).
- [ ] TODO **ITEM-04.04** — Каждый summon: отдельный призыв. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-04.05** — Каждый item passive: отдельный эффект. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **ITEM-05 · P1 · ЧАСТЬ.** Necromancy. Способности Ghoul прямо ждут soul storage/capture; полный цикл захвата, хранения и призыва душ не найден. **Готово:** соответствующие предметы получают и вызывают допустимые души, расходуют ресурс и корректно убирают призванных существ.

- [ ] TODO **ITEM-05.01** — Захват души. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-05.02** — Хранение души. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-05.03** — Призыв и стоимость. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-05.04** — Очистка summon при переходе. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [~] **ITEM-06 · P1 · IN_PROGRESS.** Звёзды и essence-upgrades. `UpgradesComponent` хранит требования, парсер их читает; найденных потребителей для настоящего улучшения нет, Malik открывает обычный reforge. **Готово:** улучшение расходует essence/предметы, меняет звёзды и характеристики, сохраняется; отдельно учитываются применимые ограничения и Master Stars.

- [~] IN_PROGRESS **ITEM-06.01** — Dungeonization и essence. UpgradesComponent суммирует повторные требования одного ресурса до проверки доступности. UpgradesComponentTest: 4 теста прошли, включая недостаточный баланс и переполнение суммы. Преобразование предмета и списание ресурсов у NPC ещё не реализованы. Commit: d4fd7b954.
- [ ] TODO **ITEM-06.02** — Обычные stars. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [~] IN_PROGRESS **ITEM-06.03** — UpgradesComponentTest проверяет следующий уровень и корректность требований. MasterStarsAttributeTest проверяет сохранение, сброс и отображение master_stars. Реальное применение, списание ресурсов и изменение характеристик остаются открыты. Commit: a4ab11ada.
- [~] IN_PROGRESS **ITEM-06.04** — Сохранение улучшений. Обычные звёзды (upgrade_level) и Master Stars (master_stars) сохраняются независимо. MasterStarsAttributeTest: клон, теги, JSON; ProfileCreationPersistenceTest: один слот двух профилей; ProfileRedisPersistenceTest: запись и чтение в разных JVM через Redis. Проверки прошли. Осталось проверить dungeonization и перезаход после реального улучшения у NPC. Commit: 29f4003be.

**Оптимизация клонирования предметов.** SkyBlockItem.clone использует уже созданные экземпляры атрибутов копии, поиск по ключу не создаёт поток. Локальный замер ThreadMXBean для HYPERION с уровнем 5: 500 прогревочных и 2 000 измеренных клонирований с чтением уровня, Java 25, SerialGC, TieredStopAtLevel=1, ActiveProcessorCount=2. Выделения на операцию: 29 072 → 13 736 байт (−52,8%). Это не замер общей памяти сервера. MasterStarsAttributeTest проверяет значения и раздельные экземпляры атрибутов. Полный :type.skyblockgeneric:test: 1 101 прошёл, 1 пропущен.

- [ ] **ITEM-07 · P1 · ЧАСТЬ.** Полнота зачарований. Ultimate Wise и Drain (бывший Syphon) частично реализованы; остаются, например, Soul Eater, One For All, Overload и Rejuvenate. **Готово:** необходимые для доступного контента чары имеют реальные эффекты, совместимость, уровни и способы получения. Это не просьба просто дописать имена в enum.

- [~] IN_PROGRESS **ITEM-07.01** — Ultimate Wise I–V снижает расход маны на 10% за уровень, не меняя Soulflow. Enchanting 20, применение на совместимые предметы за 50–250 уровней опыта, бесплатное объединение книг одинакового уровня до V и отсутствие в Enchantment Table сверены с [архивом официальной Wiki](https://web.archive.org/web/20250722165112id_/https://wiki.hypixel.net/Ultimate_Wise_Enchantment) и [правилами зачарований](https://web.archive.org/web/20250609004442id_/https://wiki.hypixel.net/Enchantments). Тесты проверяют 5 уровней скидки, Soulflow, расход Wither Impact, несовместимость, наковальню и лор. Источники: книги I–II в сундуках Catacombs (DUNG-06.03/04), I–V есть в [Bazaar API Hypixel](https://api.hypixel.net/v2/skyblock/bazaar). Получение книг на локальном сервере, отсутствующий Precursor Eye и клиентская сверка округления открыты. Файлы: `EnchantmentUltimateWise.java`, `EnchantmentType.java`, `RegisteredAbility.java`, `ActionItemAbilityRightUse.java`, `ItemAttributeHandler.java`, `AnvilCombineRegistry.java`, `ItemLore.java`, `LoreRegistry.java`, `ProfileRecipeTest.java`. Commit: — (рабочая копия).
- [!] BLOCKED **ITEM-07.02** — Soul Eater. `PlayerKilledSkyBlockMobEvent` предоставляет mob, но у `SkyBlockMob` нет Strength/источника для Soul Eater; formula в проекте тоже отсутствует (кроме регистрации книги в Dark Auction). Carry-over и scaling нельзя реализовать без подтверждённых значений и правил; запросить авторитетную механику перед кодом.
- [ ] TODO **ITEM-07.03** — One For All. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-07.04** — Overload. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [~] IN_PROGRESS **ITEM-07.05** — Rejuvenate I–V даёт +1–5 Health Regen на надетой части брони с Enchanting X и не предлагается на столе зачарования. Наковальня применяет книгу к броне при Enchanting X, бесплатно объединяет одинаковые книги до V и заменяет Rejuvenate и Respite друг на друга. Проверка: три теста на регенерацию и метаданные, пять на наковальню, включая запрет переноса неподходящих чар из смешанной книги. Источники книг, предупреждение о замене и сверка интерфейса и смешанных книг в клиенте открыты. Источник: [Rejuvenate](https://wiki.hypixel.net/Rejuvenate_Enchantment). Файлы: `EnchantmentRejuvenate.java`, `EnchantmentType.java`, `PlayerStatistics.java`, `AnvilCombineRegistry.java`, `user/statistics/ItemPresentationTest.java`, `anvilcombine/rejuvenate/ItemPresentationTest.java`. Commit: — (рабочая копия).
- [~] IN_PROGRESS **ITEM-07.06** — Syphon переименован в Drain: старый ID при загрузке читается как `DRAIN`. Drain I–V восполняет 0,5–2,5 Vitality за попадание по мобу не чаще раза в секунду, не восстанавливает HP и не требует крита. Требуется Enchanting XV; совместим с Life Steal, несовместим с Mana Steal. Стол предлагает I–III, Superpairs — IV–V. Десять тестов проверяют уровни, восстановление и лимит Vitality, кулдаун, требования, совместимость и старый ID. Источник: [актуальные правила Drain](https://hypixelskyblock.minecraft.wiki/w/Drain). Выдача V у Vargul, VI с Blood-Soaked и клиентская сверка остаются открытыми. Файлы: `EnchantmentDrain.java`, `EnchantmentLifeSteal.java`, `EnchantmentType.java`, `SkyBlockEnchantment.java`, `ItemAttributeHandler.java`, `AnvilCombineRegistry.java`, `GUIEnchantmentTable.java`, `enchantment/impl/ItemPresentationTest.java`. Commit: — (рабочая копия).
- [ ] TODO **ITEM-07.07** — Каждый оставшийся необходимый enchant: отдельный эффект и получение. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **ITEM-08 · P1 · СВЕРКА.** Enchanting Table, Anvil, Experimentation, reforge stones, gemstone slots, potato books и recombobulation: проверить расход, конфликты, уровни, снятие/замену, полные слоты и повторный клик. Эти системы частично или полностью уже существуют. **Готово:** характеристики и сохранённые атрибуты совпадают после каждой операции и перезахода.

- [ ] TODO **ITEM-08.01** — Enchanting Table. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-08.02** — Anvil. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-08.03** — Experimentation. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-08.04** — Reforge Stones. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-08.05** — Gemstone slots. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-08.06** — Potato Books. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-08.07** — Recombobulation. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **ITEM-09 · P2 · ЧАСТЬ.** The Hex. Erihann в реестре лишь говорит о Hexatorum. **Готово:** доступно настоящее меню с действующими применимыми операциями, требованиями и расходом; одной реплики недостаточно.

- [ ] TODO **ITEM-09.01** — Hex access. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-09.02** — Каждая доступная Hex operation отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **ITEM-10 · P2 · СВЕРКА.** Полнота предметного каталога. Локально 2 839 уникальных YAML-ID, в полученном официальном справочнике 5 960 записей. Прямую разницу чисел нельзя выдавать за число отсутствующих игровых вещей: есть другие ID, общие PET/RUNE, служебные записи и варианты. Приложение JSON содержит точные несовпадения после известных преобразований. **Готово:** каждый нужный предмет имеет не только название, но получение, характеристики и механику.

- [ ] TODO **ITEM-10.01** — Каждый необходимый ID каталога: отдельная классификация, получение и механика. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **ITEM-11 · P2 · СВЕРКА.** Описания всех предметов и питомцев. Тесты уже проверили построение текста, но не смысл каждого числа. **Готово:** lore, реальное действие, условия и цена согласованы с выбранной версией оригинала; переименование после переработки не маскирует старую механику.

- [ ] TODO **ITEM-11.01** — Weapon lore. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-11.02** — Armor и equipment lore. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-11.03** — Bow и rod lore. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-11.04** — Pet lore. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-11.05** — Сверка чисел lore с действием. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

## 4. Питомцы

- [~] **PET-01 · P1 · ЧАСТЬ.** Завершить оставшиеся помеченные незавершёнными способности; точные классы и причины — в приложении A этого файла. **Готово:** эффект работает, ограничения проверены, метка снимается только после теста поведения. Комментарии причин могут быть устаревшими: Garden/Pests и ряд событий уже существуют.

- [!] BLOCKED **PET-01.01** — ANKYLOSAURUS: [Clubbed Tail — ClubbedTailAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/ankylosaurus/ClubbedTailAbility.java). Для AoE и 10-секундного дебаффа нет боевого API.
- [!] BLOCKED **PET-01.02** — ANKYLOSAURUS: [Unyielding — UnyieldingAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/ankylosaurus/UnyieldingAbility.java). Нет Last Stand/Lifeline и события срабатывания чар.
- [!] BLOCKED **PET-01.03** — ARMADILLO: [Long Claws — LongClawsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/armadillo/LongClawsAbility.java). Нет mining dispatch и применения Mining Spread.
- [!] BLOCKED **PET-01.04** — ARMADILLO: [Ridable — RidableAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/armadillo/RidableAbility.java). Вызов питомца не поддерживает rideable mount.
- [x] DONE **PET-01.05** — ARMADILLO: [Rolling Miner — RollingMinerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/armadillo/RollingMinerAbility.java). Enabled via the live mining `PetEvent.BlockMined` hook; addressable test confirms gemstone drops double on a ready proc while non-gemstone drops remain unchanged. `RollingMinerAbilityTest` passes.
- [!] BLOCKED **PET-01.06** — ARMADILLO: [Tunneller — TunnellerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/armadillo/TunnellerAbility.java). Нет системы туннелирования и региональной логики.
- [!] BLOCKED **PET-01.07** — ARMADILLO: [Well-Worked — WellWorkedAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/armadillo/WellWorkedAbility.java). Не реализована энергия туннелирования.
- [!] BLOCKED **PET-01.08** — BABY_YETI: [Frosty Familiarity — FrostyFamiliarityAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/baby_yeti/FrostyFamiliarityAbility.java). Нет подтверждённой таблицы Winter sea creatures.
- [!] BLOCKED **PET-01.09** — BAL: [Cannibal — CannibalAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/bal/CannibalAbility.java). В проекте отсутствует Bal boss.
- [!] BLOCKED **PET-01.10** — BAL: [Dispersion — DispersionAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/bal/DispersionAbility.java). Нет системы значения и изменения Heat.
- [!] BLOCKED **PET-01.11** — BAT: [Candy Lover — CandyLoverAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/bat/CandyLoverAbility.java). Нет системы выпадения конфет.
- [!] BLOCKED **PET-01.12** — BAT: [Nightmare — NightmareAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/bat/NightmareAbility.java). Нет подтверждённого ночного сигнала и безопасного управления Night Vision.
- [!] BLOCKED **PET-01.13** — BAT: [Sonar — SonarAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/bat/SonarAbility.java). Нет Spooky sea creatures и работающей Spooky Festival системы.
- [!] BLOCKED **PET-01.14** — BAT: [Wings of Steel — WingsOfSteelAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/bat/WingsOfSteelAbility.java). Нет системы Spooky Festival и подтверждённой проверки типа врага.
- [!] BLOCKED **PET-01.15** — BEE: [Honey Harvester — HoneyHarvesterAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/bee/HoneyHarvesterAbility.java). Farming pipeline не dispatch-ит `CropHarvested`.
- [!] BLOCKED **PET-01.16** — BLACK_CAT: [Hunter — HunterAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/black_cat/HunterAbility.java). Нет изменяемого Speed cap.
- [!] BLOCKED **PET-01.17** — BLAZE: [Bling Armor — BlingArmorAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/blaze/BlingArmorAbility.java). Нет armor stat upgrade pipeline.
- [!] BLOCKED **PET-01.18** — BLAZE: [Fusion-Style Potato — FusionStylePotatoAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/blaze/FusionStylePotatoAbility.java). Hot Potato Book не имеет hook-а для усиления питомцем.
- [!] BLOCKED **PET-01.19** — BLUE_WHALE: [Ingest — IngestAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/blue_whale/IngestAbility.java). Нет общего dispatch события полученного урона.
- [!] BLOCKED **PET-01.20** — DOLPHIN: [Splash Surprise — SplashSurpriseAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/dolphin/SplashSurpriseAbility.java). `SeaCreature` payload не содержит сущность для оглушения.
- [!] BLOCKED **PET-01.21** — EERIE: [Fearama — FearamaAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/eerie/FearamaAbility.java). Нет Fear системы.
- [!] BLOCKED **PET-01.22** — EERIE: [Fearcreasing — FearcreasingAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/eerie/FearcreasingAbility.java). Нет Fear системы и Primal Fears.
- [!] BLOCKED **PET-01.23** — EERIE: [Fearnesy — FearnesyAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/eerie/FearnesyAbility.java). Нет Fear системы.
- [!] BLOCKED **PET-01.24** — ELEPHANT: [Abundant Harvest — AbundantHarvestAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/elephant/AbundantHarvestAbility.java). Farming pipeline не dispatch-ит `CropHarvested`.
- [!] BLOCKED **PET-01.25** — ENDER_DRAGON: [End Strike — EndStrikeAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/ender_dragon/EndStrikeAbility.java). Нет Ender mob типа в боевой модели.
- [!] BLOCKED **PET-01.26** — ENDER_DRAGON: [One with the Dragons — OneWithTheDragonsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/ender_dragon/OneWithTheDragonsAbility.java). Нет held-item stat hook.
- [!] BLOCKED **PET-01.27** — ENDERMAN: [Enderian — EnderianAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/enderman/EnderianAbility.java). Нет Ender mob типа в боевой модели.
- [!] BLOCKED **PET-01.28** — ENDERMAN: [Enderman Slayer — EndermanSlayerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/enderman/EndermanSlayerAbility.java). Нет Ender mob типа для Combat XP условия.
- [!] BLOCKED **PET-01.29** — ENDERMAN: [Teleport Savvy — TeleportSavvyAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/enderman/TeleportSavvyAbility.java). Нет общего типа/хука Transmission ability для бонуса.
- [!] BLOCKED **PET-01.30** — ENDERMAN: [Zealot Madness — ZealotMadnessAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/enderman/ZealotMadnessAbility.java). Нет special Zealot и loot pipeline.
- [x] DONE **PET-01.31** — ENDERMITE: [Daily Commuter — DailyCommuterAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/endermite/DailyCommuterAbility.java). Снижает mana cost только у `RegisteredAbility` с `TRANSMISSION` в id, пропорционально rarity и pet level. `DailyCommuterAbilityTest` проверяет Epic 50 (100 → 80) и отсутствие скидки у `WITHER_IMPACT`; полный `:type.skyblockgeneric:test --offline` прошёл. В текущем реестре transmission abilities: `INSTANT_TRANSMISSION` и `ETHER_TRANSMISSION`.
- [x] DONE **PET-01.32** — ENDERMITE: [Mite Bait — MiteBaitAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/endermite/MiteBaitAbility.java). Each mined block rolls the ability's `0.03% * level * Pet Luck` chance; chances above 100% spawn guaranteed additional Nest Endermites plus a fractional roll. `MiteBaitAbilityTest` verifies Pet Luck/level scaling and unclamped overflow; full `:type.skyblockgeneric:test` passes.
- [~] IN_PROGRESS **PET-01.33** — ENDERMITE: [More Stonks — MoreStonksAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/endermite/MoreStonksAbility.java). Chance extra End Stone drop (`PER_LEVEL * pet level`) реализован через отдельный drop entry до fortune processing; tests cover chance scaling and roll boundaries. XP-orb API существует (`SkyBlockPlayer.addExperience`), но mining event не задаёт базовое XP количество за End Stone, поэтому дополнительный XP bonus ожидает подтверждённую базовую формулу.
- [ ] TODO **PET-01.34** — ENDERMITE: [Sacrificer — SacrificerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/endermite/SacrificerAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.35** — FLYING_FISH: [Deep Sea Diver — DeepSeaDiverAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/flying_fish/DeepSeaDiverAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.36** — FLYING_FISH: [Magmatic Diver — MagmaticDiverAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/flying_fish/MagmaticDiverAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [!] BLOCKED **PET-01.37** — FLYING_FISH: [Rapid Decay — RapidDecayAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/flying_fish/RapidDecayAbility.java). `EnchantmentFlash` только даёт статический `FISHING_SPEED`; вероятность активации/`EnchantmentProc` в проекте не определены. Нужны подтверждённые proc условия и точка события, прежде чем применять процент из ability.
- [!] BLOCKED **PET-01.38** — FROG: [Home Sweet Home — HomeSweetHomeAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/frog/HomeSweetHomeAbility.java). `FishCaught` dispatch уже подключён в `FishingService`, но отсутствует Trophy Frog `TrophyFishDefinition`/catch payload, поэтому уровень Gold/Diamond не может быть изменён через существующий resolver. Сначала необходима подтверждённая сущность и catch implementation; текущая ability не включена.
- [!] BLOCKED **PET-01.39** — FROG: [Hunting Enjoyer — HuntingEnjoyerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/frog/HuntingEnjoyerAbility.java). `FishCaught` уже dispatch-ится, но fishing resolver не имеет Forest/Water/Combat Shard payloads; `configuration/skyblock/shards.yml` описывает shard bonuses, не catch definitions. Ability нельзя подключить без подтверждённой модели shard catches.
- [ ] TODO **PET-01.40** — GHOUL: [Army of the Dead — ArmyOfTheDeadAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/ghoul/ArmyOfTheDeadAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.41** — GHOUL: [Reaper Soul — ReaperSoulAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/ghoul/ReaperSoulAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.42** — GHOUL: [Undead Slayer — UndeadSlayerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/ghoul/UndeadSlayerAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.43** — GIRAFFE: [Long Neck — LongNeckAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/giraffe/LongNeckAbility.java) (стр. 20). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.44** — GLACITE_GOLEM: [Frozen Perfection — FrozenPerfectionAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/glacite_golem/FrozenPerfectionAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.45** — GLACITE_GOLEM: [Iceborn — IcebornAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/glacite_golem/IcebornAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.46** — GLACITE_GOLEM: [Powder-powered — PowderPoweredAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/glacite_golem/PowderPoweredAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.47** — GOBLIN: [Free-range Eggs — FreeRangeEggsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/goblin/FreeRangeEggsAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [x] DONE **PET-01.48** — GOBLIN: [Grunt Work — GruntWorkAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/goblin/GruntWorkAbility.java). STARTED_DIGGING dispatch-ит `BlockMining` после проверки инструмента; conditional Mining Speed применяется только к `ORE_FORTUNE` блокам и масштабируется по уровню pet. `GruntWorkAbilityTest` проверяет ore scaling и non-ore/null guards; адресный и полный `:type.skyblockgeneric:test` прошли.
- [ ] TODO **PET-01.49** — GOLDEN_DRAGON: [Gold's Power — GoldPowerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/golden_dragon/GoldPowerAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.50** — GOLDEN_DRAGON: [Symbiosis — SymbiosisAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/golden_dragon/SymbiosisAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.51** — GOLEM: [Toss — TossAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/golem/TossAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.52** — GRIFFIN: [Ancient Earth — AncientEarthAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/griffin/AncientEarthAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.53** — GRIFFIN: [King of Kings — KingOfKingsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/griffin/KingOfKingsAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.54** — GRIFFIN: [Odyssey — OdysseyAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/griffin/OdysseyAbility.java) (стр. 12). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.55** — GUARDIAN: [Lazerbeam — LazerbeamAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/guardian/LazerbeamAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.56** — HEDGEHOG: [Fearsome Farmer — FearsomeFarmerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/hedgehog/FearsomeFarmerAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.57** — HEDGEHOG: [Hunter's Insight — HuntersInsightAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/hedgehog/HuntersInsightAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.58** — HEDGEHOG: [Spiky Quills — SpikyQuillsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/hedgehog/SpikyQuillsAbility.java) (стр. 15). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.59** — HERMIT_CRAB: [Comfort Zone — ComfortZoneAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/hermit_crab/ComfortZoneAbility.java) (стр. 20). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.60** — HERMIT_CRAB: [Hotspot Hazard — HotspotHazardAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/hermit_crab/HotspotHazardAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.61** — HERMIT_CRAB: [Seafloor Scalper — SeafloorScalperAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/hermit_crab/SeafloorScalperAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.62** — HORSE: [High Stride — HighStrideAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/horse/HighStrideAbility.java) (стр. 12). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.63** — HOUND: [Finder — FinderAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/hound/FinderAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.64** — HOUND: [Pack Slayer — PackSlayerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/hound/PackSlayerAbility.java) (стр. 15). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [x] DONE **PET-01.65** — JADE_DRAGON: Apex Predator. Файлы: `ApexPredatorAbility.java`, `ApexPredatorAbilityTest.java`, `ProfileRecipeTest.java`, `type.skyblockgeneric/build.gradle.kts`. Проверка: `itemPresentationTest`, три теста; способность отсутствует на Epic, доступна на Legendary и даёт +0,1% Sweep за каждый атрибут уровня 10 только при активном питомце. Атрибут уровня 9 не считается, после отключения питомца бонус снимается. Commit: — (рабочая копия).
- [ ] TODO **PET-01.66** — JADE_DRAGON: [Forest Power — ForestPowerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/jade_dragon/ForestPowerAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.67** — JADE_DRAGON: [Symbiosis — SymbiosisAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/jade_dragon/SymbiosisAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.68** — JELLYFISH: [Powerful Potions — PowerfulPotionsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/jellyfish/PowerfulPotionsAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.69** — JELLYFISH: [Radiant Scyphozoa — RadiantScyphozoaAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/jellyfish/RadiantScyphozoaAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.70** — JELLYFISH: [Stored Energy — StoredEnergyAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/jellyfish/StoredEnergyAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.71** — JERRY: [Jerry — JerryAspectAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/jerry/JerryAspectAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.72** — JERRY: [Jerry — JerryCandyAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/jerry/JerryCandyAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.73** — KUUDRA: [Crimson — CrimsonAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/kuudra/CrimsonAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.74** — KUUDRA: [Kuudra Specialist — KuudraSpecialistAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/kuudra/KuudraSpecialistAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.75** — KUUDRA: [Wither Bait — WitherBaitAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/kuudra/WitherBaitAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.76** — LION: [First Pounce — FirstPounceAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/lion/FirstPounceAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.77** — LION: [King of the Jungle — KingOfTheJungleAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/lion/KingOfTheJungleAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.78** — LION: [Primal Force — PrimalForceAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/lion/PrimalForceAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.79** — MAGMA_CUBE: [Hot Ember — HotEmberAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/magma_cube/HotEmberAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.80** — MAGMA_CUBE: [Slimy Minions — SlimyMinionsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/magma_cube/SlimyMinionsAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.81** — MAMMOTH: [Corpse Crusher — CorpseCrusherAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/mammoth/CorpseCrusherAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.82** — MAMMOTH: [Wooly Coat — WoolyCoatAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/mammoth/WoolyCoatAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.83** — MEGALODON: [Enhanced Scales — EnhancedScalesAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/megalodon/EnhancedScalesAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.84** — MEGALODON: [Feeding Frenzy — FeedingFrenzyAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/megalodon/FeedingFrenzyAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [x] DONE **PET-01.85** — MITHRIL_GOLEM: [Mithril Affinity — MithrilAffinityAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/mithril_golem/MithrilAffinityAbility.java). Mining-start event grants a one-second conditional Mining Speed bonus scaled by pet rarity/level only for `MITHRIL_*` blocks; Titanium, other Dwarven blocks, and unknown materials are excluded. `MithrilAffinityAbilityTest` covers scaling and guards; focused test passed.
- [ ] TODO **PET-01.86** — MITHRIL_GOLEM: [The Smell Of Powder — SmellOfPowderAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/mithril_golem/SmellOfPowderAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.87** — MOLE: [Archaeologist — ArchaeologistAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/mole/ArchaeologistAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.88** — MOLE: [Magnetic Nose — MagneticNoseAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/mole/MagneticNoseAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.89** — MOLE: [Nucleic Explorer — NucleicExplorerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/mole/NucleicExplorerAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.90** — MOOSHROOM_COW: [Bovine Blessing — BovineBlessingAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/mooshroom_cow/BovineBlessingAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.91** — MOOSHROOM_COW: [Mushroom Eater — MushroomEaterAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/mooshroom_cow/MushroomEaterAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.92** — MOSQUITO: [Bloodsucker's Betrayal — BloodsuckersBetrayalAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/mosquito/BloodsuckersBetrayalAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.93** — MOSQUITO: [Buzzin' Barterer — BuzzinBartererAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/mosquito/BuzzinBartererAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.94** — MOSQUITO: [Smooth Jazz — SmoothJazzAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/mosquito/SmoothJazzAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.95** — OCELOT: [Tree Essence — TreeEssenceAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/ocelot/TreeEssenceAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.96** — OCELOT: [Tree Hugger — TreeHuggerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/ocelot/TreeHuggerAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.97** — ORCHID_MANTIS: [Intelligent Specimen — IntelligentSpecimenAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/orchid_mantis/IntelligentSpecimenAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.98** — ORCHID_MANTIS: [Orchid Nectar — OrchidNectarAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/orchid_mantis/OrchidNectarAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.99** — OWL: [Efficient Trainer — EfficientTrainerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/owl/EfficientTrainerAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.100** — OWL: [Training Refunds — TrainingRefundsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/owl/TrainingRefundsAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.101** — PARROT: [Bird Discourse — BirdDiscourseAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/parrot/BirdDiscourseAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.102** — PARROT: [Flamboyant — FlamboyantAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/parrot/FlamboyantAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.103** — PARROT: [Parrot Feather Infusion — ParrotFeatherInfusionAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/parrot/ParrotFeatherInfusionAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.104** — PARROT: [Repeat — RepeatAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/parrot/RepeatAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.105** — PENGUIN: [Thick Blubber — ThickBlubberAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/penguin/ThickBlubberAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.106** — PHOENIX: [Eternal Coins — EternalCoinsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/phoenix/EternalCoinsAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.107** — PHOENIX: [Fourth Flare — FourthFlareAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/phoenix/FourthFlareAbility.java) (стр. 17). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.108** — PHOENIX: [Magic Bird — MagicBirdAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/phoenix/MagicBirdAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.109** — PHOENIX: [Rekindle — RekindleAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/phoenix/RekindleAbility.java) (стр. 17). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.110** — PIG: [Hamfisted — HamfistedAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/pig/HamfistedAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.111** — PIG: [Pig Parade — PigParadeAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/pig/PigParadeAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.112** — PIG: [Shining Stampede — ShiningStampedeAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/pig/ShiningStampedeAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.113** — PIGMAN: [Bacon Farmer — BaconFarmerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/pigman/BaconFarmerAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.114** — PRECURSOR_DRONE: [Contraband — ContrabandAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/precursor_drone/ContrabandAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.115** — PRECURSOR_DRONE: [Grungle — GrungleAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/precursor_drone/GrungleAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.116** — PRECURSOR_DRONE: [Mining Off Camera — MiningOffCameraAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/precursor_drone/MiningOffCameraAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.117** — RABBIT: [Chocolate Injections — ChocolateInjectionsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/rabbit/ChocolateInjectionsAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.118** — RABBIT: [Efficient Farming — EfficientFarmingAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/rabbit/EfficientFarmingAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.119** — RABBIT: [Happy Feet — HappyFeetAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/rabbit/HappyFeetAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.120** — RAT: [CHEESE! — CHEESEAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/rat/CHEESEAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.121** — RAT: [Extreme Speed — ExtremeSpeedAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/rat/ExtremeSpeedAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.122** — RAT: [Morph — MorphAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/rat/MorphAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.123** — RAT: [Rat's Blessing — RatsBlessingAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/rat/RatsBlessingAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.124** — REINDEER: [Icy Wind — IcyWindAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/reindeer/IcyWindAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.125** — REINDEER: [Snow Power — SnowPowerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/reindeer/SnowPowerAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.126** — REINDEER: [Winter Spirit — WinterSpiritAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/reindeer/WinterSpiritAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.127** — ROCK: [Fortify — FortifyAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/rock/FortifyAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.128** — ROCK: [Rideable — RideableAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/rock/RideableAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.129** — ROCK: [Sailing Stone — SailingStoneAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/rock/SailingStoneAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.130** — ROCK: [Steady Ground — SteadyGroundAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/rock/SteadyGroundAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.131** — ROSE_DRAGON: [Rosy Scales — RosyScalesAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/rose_dragon/RosyScalesAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.132** — ROSE_DRAGON: [Spiritual Perfection — SpiritualPerfectionAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/rose_dragon/SpiritualPerfectionAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.133** — ROSE_DRAGON: [Symbiosis — SymbiosisAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/rose_dragon/SymbiosisAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.134** — SCATHA: [Bejeweled Eyes — BejeweledEyesAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/scatha/BejeweledEyesAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.135** — SCATHA: [Burrowing — BurrowingAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/scatha/BurrowingAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.136** — SCATHA: [Drill Infusion — DrillInfusionAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/scatha/DrillInfusionAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.137** — SEAL: [Amphibious — AmphibiousAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/seal/AmphibiousAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.138** — SEAL: [Peak Performance — PeakPerformanceAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/seal/PeakPerformanceAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.139** — SEAL: [Showboater — ShowboaterAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/seal/ShowboaterAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.140** — SHEEP: [Dungeon Wizard — DungeonWizardAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/sheep/DungeonWizardAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.141** — SHEEP: [Overheal — OverhealAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/sheep/OverhealAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.142** — SILVERFISH: [Dexterity — DexterityAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/silverfish/DexterityAbility.java) (стр. 17). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.143** — SILVERFISH: [Magnetic — MagneticAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/silverfish/MagneticAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.144** — SKELETON: [Bone Arrows — BoneArrowsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/skeleton/BoneArrowsAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.145** — SKELETON: [Skeletal Defense — SkeletalDefenseAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/skeleton/SkeletalDefenseAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.146** — SKELETON_HORSE: [High Stride — HighStrideAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/skeleton_horse/HighStrideAbility.java) (стр. 12). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.147** — SLOTH: [Slow Start — SlowStartAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/sloth/SlowStartAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.148** — SLOTH: [Starlyn's Favorite — StarlynsFavoriteAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/sloth/StarlynsFavoriteAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.149** — SLOTH: [Stronk Arm — StronkArmAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/sloth/StronkArmAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.150** — SLUG: [Repugnant Aroma — RepugnantAromaAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/slug/RepugnantAromaAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.151** — SLUG: [Slow and Steady — SlowAndSteadyAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/slug/SlowAndSteadyAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.152** — SNAIL: [Red Sand Enjoyer — RedSandEnjoyerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/snail/RedSandEnjoyerAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.153** — SNAIL: [Slimy Reach — SlimyReachAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/snail/SlimyReachAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.154** — SNOWMAN: [Blizzard — BlizzardAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/snowman/BlizzardAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.155** — SNOWMAN: [Ouch! — OuchAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/snowman/OuchAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.156** — SNOWMAN: [Snow Cannon — SnowCannonAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/snowman/SnowCannonAbility.java) (стр. 15). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.157** — SPIDER: [One with the Spider — OneWithTheSpiderAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/spider/OneWithTheSpiderAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.158** — SPIDER: [Spider Whisperer — SpiderWhispererAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/spider/SpiderWhispererAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.159** — SPIDER: [Web Battlefield — WebBattlefieldAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/spider/WebBattlefieldAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.160** — SPIDER: [Web-Weaver — WebWeaverAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/spider/WebWeaverAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.161** — SPINOSAURUS: [Primordial Fisher — PrimordialFisherAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/spinosaurus/PrimordialFisherAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.162** — SPINOSAURUS: [Pursuit — PursuitAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/spinosaurus/PursuitAbility.java) (стр. 15). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.163** — SPINOSAURUS: [Sharp Attitude — SharpAttitudeAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/spinosaurus/SharpAttitudeAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.164** — SPIRIT: [Half Life — HalfLifeAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/spirit/HalfLifeAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.165** — SPIRIT: [Spirit Assistance — SpiritAssistanceAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/spirit/SpiritAssistanceAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.166** — SPIRIT: [Spirit Cooldowns — SpiritCooldownsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/spirit/SpiritCooldownsAbility.java) (стр. 15). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.167** — SQUID: [More Ink — MoreInkAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/squid/MoreInkAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.168** — TARANTULA: [Arachnid Slayer — ArachnidSlayerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/tarantula/ArachnidSlayerAbility.java) (стр. 15). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.169** — TARANTULA: [Eight Legs — EightLegsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/tarantula/EightLegsAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.170** — TARANTULA: [Web Battlefield — WebBattlefieldAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/tarantula/WebBattlefieldAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.171** — TARANTULA: [Webbed Cells — WebbedCellsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/tarantula/WebbedCellsAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.172** — TIGER: [Hemorrhage — HemorrhageAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/tiger/HemorrhageAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.173** — TURTLE: [Genius Amniote — GeniusAmnioteAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/turtle/GeniusAmnioteAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.174** — TURTLE: [Unflippable — UnflippableAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/turtle/UnflippableAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.175** — TYRANNOSAURUS: [Ferocious Roar — FerociousRoarAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/tyrannosaurus/FerociousRoarAbility.java) (стр. 15). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.176** — TYRANNOSAURUS: [Tyrant — TyrantAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/tyrannosaurus/TyrantAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.177** — WITCH: [Alchemism — AlchemismAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/witch/AlchemismAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.178** — WITCH: [Toil and Trouble — ToilAndTroubleAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/witch/ToilAndTroubleAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.179** — WITCH: [Witching Hour — WitchingHourAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/witch/WitchingHourAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.180** — WITHER_SKELETON: [Death's Touch — DeathsTouchAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/wither_skeleton/DeathsTouchAbility.java) (стр. 15). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.181** — ZOMBIE: [Living Dead — LivingDeadAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/zombie/LivingDeadAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **PET-02 · P1 · НЕТ.** Полный цикл held pet items: надеть, заменить, сохранить и применить бонус. `PetItemComponent` пока содержит оформление, а Tyrant прямо ждёт pet-item system. **Готово:** Exp Share, stat boosters и другие поддерживаемые pet items действуют на нужного питомца и корректно заменяются.

- [ ] TODO **PET-02.01** — Установка held item. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-02.02** — Замена held item. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-02.03** — Pet stat booster. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-02.04** — Exp Share. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [x] DONE **PET-03 · P1 · ЧАСТЬ.** Нормальный выбор конкретного экземпляра питомца. `DatapointPetData.setEnabled()` находит питомца по ItemType, `removePet()` удаляет все совпадения типа; GUI тоже передаёт тип. **Готово:** два питомца одного вида с разной редкостью/XP выбираются и забираются независимо, без удаления второго. 14.12 выбор, сохранение и выдача выполняются по UUID. Проверены две особи одного вида в меню и после загрузки. Commit: ae54461ea.

- [x] DONE **PET-03.01** — UUID экземпляра питомца. Файлы: DatapointPetData.java, GUIPets.java, PetComponent.java, PetSelectionTest.java. Проверка: 15/15, при чтении старых записей восстановлены пропущенные и повторные UUID. Commit: ae54461ea.
- [x] DONE **PET-03.02** — Выбор одинаковых видов. Файлы: DatapointPetData.java, GUIPets.java, GUILoadouts.java, LoadoutManager.java, PetSelectionTest.java. Проверка: 15/15, выбор, смена сущности и восстановление набора экипировки выбирают конкретную особь. Commit: ae54461ea.
- [x] DONE **PET-03.03** — Pickup одного экземпляра. Файлы: DatapointPetData.java, GUIPets.java, PetComponent.java, PetSelectionTest.java. Проверка: 15/15, изъятие одной особи оставляет вторую в меню, при полном инвентаре выдача отменяется. Commit: ae54461ea.

- [ ] **PET-04 · P1 · СВЕРКА.** Прокачка: профильные и непрофильные навыки, Taming, Wisdom, Exp Share, passive pets, XP boosts. **Готово:** проверены реальные начисления и комбинации бонусов; разрешённое ×10 остаётся. Исправление полоски XP само по себе не доказывает корректность начисления.

- [ ] TODO **PET-04.01** — Skill pet XP. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-04.02** — Taming и Wisdom. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-04.03** — Pet XP boost. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-04.04** — Exp Share XP. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **PET-05 · P2 · ЧАСТЬ.** Fann / Pet Sitter. В реестре сейчас только совет держать питомца активным. **Готово:** настоящий цикл обучения с условиями, временем, расходом, получением и сохранением, если этот контент включён в целевую версию.

- [ ] TODO **PET-05.01** — Начало обучения Fann. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-05.02** — Сохранение таймера. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-05.03** — Получение питомца Fann. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **PET-06 · P2 · НЕТ.** Autopet Rules: полноценная настройка правил и переключение по игровым событиям не найдены. **Готово:** правила реально выбирают нужный экземпляр и сохраняются; ручные Loadouts не считаются заменой Autopet.

- [ ] TODO **PET-06.01** — Сохранение Autopet Rules. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-06.02** — Выбор экземпляра по событию. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-06.03** — Приоритет правил. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **PET-07 · P2 · СВЕРКА.** Kat, candy, skins, особые ограничения/уровни отдельных питомцев и ездовые питомцы. Kat уже имеет GUI и данные; нельзя записывать её целиком в отсутствующие. **Готово:** каждый поддерживаемый вариант проходит цикл использования и сохранения, включая смену мира и выход верхом.

- [ ] TODO **PET-07.01** — Kat оплата. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-07.02** — Kat получение. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-07.03** — Candy. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-07.04** — Skins. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-07.05** — Особые уровни. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-07.06** — Rideable pets. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

## 5. Миньоны и личный остров

- [~] IN_PROGRESS **MIN-01 · P1 · НЕТ.** Обязательные действия 18 типов миньонов из приложения B. `MinionHandler` вызывает `getAction()` до проверки рабочего места; исключение из этих методов попадает прямо в рабочий цикл. **Готово:** каждый тип ставится, проверяет окружение, производит правильный дроп и забирается без ошибок. 14.12 все 18 типов прошли отдельные циклы на II уровне. Количество и дополнительные ресурсы боевого дропа требуют сверки. У грибов проверен красный гриб. Commit: 60da293dd.

- [~] IN_PROGRESS **MIN-01.01** — Blaze: getAction. Файлы: MinionBlaze.java, MinionKillMobAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, создание и убийство моба, BLAZE_ROD, возврат миньона. В конфигурации нет точной таблицы дропа, проверена единица основного ресурса по рецепту. Commit: 60da293dd.
- [~] IN_PROGRESS **MIN-01.02** — CaveSpider: getAction. Файлы: MinionCaveSpider.java, MinionKillMobAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, создание и убийство моба, SPIDER_EYE, возврат миньона. В конфигурации нет точной таблицы дропа, проверена единица основного ресурса по рецепту. Commit: 60da293dd.
- [~] IN_PROGRESS **MIN-01.03** — Creeper: getAction. Файлы: MinionCreeper.java, MinionKillMobAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, создание и убийство моба, GUNPOWDER, возврат миньона. В конфигурации нет точной таблицы дропа, проверена единица основного ресурса по рецепту. Commit: 60da293dd.
- [~] IN_PROGRESS **MIN-01.04** — Enderman: getAction. Файлы: MinionEnderman.java, MinionKillMobAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, создание и убийство моба, ENDER_PEARL, возврат миньона. В конфигурации нет точной таблицы дропа, проверена единица основного ресурса по рецепту. Commit: 60da293dd.
- [~] IN_PROGRESS **MIN-01.05** — Ghast: getAction. Файлы: MinionGhast.java, MinionKillMobAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, создание и убийство моба, GHAST_TEAR, возврат миньона. В конфигурации нет точной таблицы дропа, проверена единица основного ресурса по рецепту. Commit: 60da293dd.
- [~] IN_PROGRESS **MIN-01.06** — MagmaCube: getAction. Файлы: MinionMagmaCube.java, MinionKillMobAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, создание и убийство моба, MAGMA_CREAM, возврат миньона. В конфигурации нет точной таблицы дропа, проверена единица основного ресурса по рецепту. Commit: 60da293dd.
- [~] IN_PROGRESS **MIN-01.07** — Skeleton: getAction. Файлы: MinionSkeleton.java, MinionKillMobAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, создание и убийство моба, BONE, возврат миньона. В конфигурации нет точной таблицы дропа, проверена единица основного ресурса по рецепту. Commit: 60da293dd.
- [~] IN_PROGRESS **MIN-01.08** — Slime: getAction. Файлы: MinionSlime.java, MinionKillMobAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, создание и убийство моба, SLIME_BALL, возврат миньона. В конфигурации нет точной таблицы дропа, проверена единица основного ресурса по рецепту. Commit: 60da293dd.
- [~] IN_PROGRESS **MIN-01.09** — Spider: getAction. Файлы: MinionSpider.java, MinionKillMobAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, создание и убийство моба, STRING, возврат миньона. В конфигурации нет точной таблицы дропа, проверена единица основного ресурса по рецепту. Commit: 60da293dd.
- [x] DONE **MIN-01.10** — Cactus: getExpectations. Файлы: MinionCactus.java, MinionHarvestAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, посадка и сбор, CACTUS, возврат миньона. Commit: 60da293dd.
- [x] DONE **MIN-01.11** — Carrot: getExpectations. Файлы: MinionCarrot.java, MinionHarvestAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, посадка и сбор, CARROT ×2–5, возврат миньона. Commit: 60da293dd.
- [x] DONE **MIN-01.12** — Melon: getExpectations, getAction. Файлы: MinionMelon.java, MinionMinePumpkinOrMelonAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, посадка и сбор, MELON_SLICE ×3–7, возврат миньона. Commit: 60da293dd.
- [~] IN_PROGRESS **MIN-01.13** — Mushroom: getExpectations, getAction. Файлы: MinionMushroom.java, MinionHarvestAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, посадка и сбор, RED_MUSHROOM, возврат миньона. Другие варианты грибов не проверены. Commit: 60da293dd.
- [x] DONE **MIN-01.14** — NetherWart: getExpectations, getAction. Файлы: MinionNetherWart.java, MinionHarvestAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, посадка и сбор, NETHER_WART ×2–4, возврат миньона. Commit: 60da293dd.
- [x] DONE **MIN-01.15** — Potato: getExpectations, getAction. Файлы: MinionPotato.java, MinionHarvestAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, посадка и сбор, POTATO ×2–5, возврат миньона. Commit: 60da293dd.
- [x] DONE **MIN-01.16** — Pumpkin: getExpectations, getAction. Файлы: MinionPumpkin.java, MinionMinePumpkinOrMelonAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, посадка и сбор, PUMPKIN, возврат миньона. Commit: 60da293dd.
- [x] DONE **MIN-01.17** — SugarCane: getExpectations, getAction. Файлы: MinionSugarCane.java, MinionHarvestAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, посадка и сбор, SUGAR_CANE, возврат миньона. Commit: 60da293dd.
- [x] DONE **MIN-01.18** — Wheat: getExpectations, getAction. Файлы: MinionWheat.java, MinionHarvestAction.java, SkyBlockMinion.java, MinionWorkCycleTest.java. Проверка: II уровень, окружение, посадка и сбор, WHEAT, возврат миньона. Commit: 60da293dd.

- [~] IN_PROGRESS **MIN-02 · P1 · ЧАСТЬ.** Полное офлайн-производство. **Готово:** контрольный офлайн-интервал учитывает посадку/сбор, топливо, upgrades, вместимость, compaction и shipping; повторный вход не начисляет его снова. Контрольные интервалы проверены. До полной проверки типов остаются Fishing и таблицы добычи Cow, Chicken, Pig, Rabbit и Zombie в MIN-03.

- [x] DONE **MIN-02.01** — Офлайн-циклы без upgrades. Изменены MinionOfflineProduction.java, MinionHandler.java, MinionHarvestAction.java, MinionMineCocoaBeansAction.java и MinionKillMobAction.java, MinionOfflineTest.java. Учтены установка, сбор, остаток интервала, неподходящее место и отсутствие сохранённой даты. Прошли 17/17 тестов офлайн-цикла и сборка JAR. Тестовый остров mini17E зарегистрирован и остановлен. Коммит 2b01a5d23.
- [x] DONE **MIN-02.02** — Истечение топлива. Изменены MinionFuelExtension.java и MinionOfflineProduction.java, MinionOfflineTest.java. Проверены истечение на границе действия, пополнение, постоянное топливо, Catalyst, Solar Panel по времени загруженного мира и остаток интервала. Прошли 17/17 тестов офлайн-цикла и сборка JAR. Тестовый остров mini17E зарегистрирован и остановлен. Коммит 2b01a5d23.
- [x] DONE **MIN-02.03** — Офлайн-compactor. Изменены MinionAction.java и MinionOfflineProduction.java, MinionOfflineTest.java. Переплавка и уплотнение учитывают старые слитки, ёмкость последнего слота и порог зачарованного рецепта. Прошли 17/17 тестов офлайн-цикла и сборка JAR. Тестовый остров mini17E зарегистрирован и остановлен. Коммит 2b01a5d23.
- [x] DONE **MIN-02.04** — Офлайн-shipping. Изменены MinionAction.java и MinionShippingExtension.java, MinionOfflineTest.java. Обе воронки продают только избыток. Контрольный интервал в десять миллионов сборов укладывается в лимит двух секунд. Прошли 17/17 тестов офлайн-цикла и сборка JAR. Тестовый остров mini17E зарегистрирован и остановлен. Коммит 2b01a5d23.
- [x] DONE **MIN-02.05** — Однократное начисление. Изменены MinionLoadStep.java, IslandMinionData.java и MinionOfflineProduction.java, MinionOfflineTest.java. Потеря ответа после записи в тестовом Jedis и повторная загрузка на границе четырёх чанков сохраняют однократную выдачу и прежний lastSaved мира. Прошли 17/17 тестов офлайн-цикла и сборка JAR. Тестовый остров mini17E зарегистрирован и остановлен. Коммит 2b01a5d23.

- [~] IN_PROGRESS **MIN-03 · P1 · СВЕРКА.** Все 52 типа и допустимые tiers: рецепты, скорость, слоты, размещение, генерация/убийство мобов, дроп и skill/collection XP при сборе. **Готово:** матрица типов/tier проходит без административной выдачи ресурсов. В очереди 52 цикла и 606 сочетаний типа и уровня.

- [ ] TODO **MIN-03.01** — Каждый из 52 типов: отдельное размещение, производство и сбор. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-03.02** — Каждый tier отдельно: recipe, speed и capacity. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-03.03** — Collection и skill XP. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

#### MIN-03. Проверки по типам и уровням

В столбце «Цикл» отдельно проверяются размещение, производство и получение ресурсов. В каждом столбце уровня проверяются рецепт или его отсутствие, время действия и ёмкость. Знак «–» означает отсутствие уровня в реестре. Проверки опыта перечислены в MIN-03.03.

| Тип | Цикл | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| COBBLESTONE | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| COAL | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| SNOW | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| DIAMOND | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| GOLD | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| LAPIS | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| IRON | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| ENDSTONE | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| REDSTONE | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| EMERALD | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| ICE | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| QUARTZ | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| OBSIDIAN | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| GRAVEL | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| SAND | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| GLOWSTONE | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| HARD_STONE | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| MITHRIL | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| ACACIA | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| BIRCH | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| DARK_OAK | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| JUNGLE | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| OAK | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| SPRUCE | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| FLOWER | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| FISHING | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| CLAY | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| WHEAT | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| POTATO | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| CACTUS | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| CARROT | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| COCOA_BEANS | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| MELON | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| MUSHROOM | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| NETHER_WART | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| PUMPKIN | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| SUGAR_CANE | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| CHICKEN | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| COW | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| PIG | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| RABBIT | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| SHEEP | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| BLAZE | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| CAVE_SPIDER | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| CREEPER | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| ENDERMAN | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| GHAST | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| MAGMA_CUBE | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| SKELETON | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| SLIME | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| SPIDER | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |
| ZOMBIE | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] | – |

- [ ] **MIN-04 · P1 · СВЕРКА.** Fuel, storage chests, compactors, Super Compactor, smelting, expanders, infusion и shipping: проверить каждую поддерживаемую комбинацию на полном и смешанном хранилище. **Готово:** нет потерь, переполнения и повторной продажи; улучшения дают ровно заявленный результат.

- [ ] TODO **MIN-04.01** — Fuel. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-04.02** — Storage chest. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-04.03** — Compactor. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-04.04** — Super Compactor. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-04.05** — Smelting. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-04.06** — Expander. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-04.07** — Infusion. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-04.08** — Shipping. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-04.09** — Полное смешанное хранилище. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **MIN-05 · P0 · СВЕРКА.** Сохранение острова и Garden на больших постройках и при аварии; задержка тика при выгрузке мира. Запись мира уже исправлялась на атомарную, но нагрузочный игровой сценарий не пройден. **Готово:** постройки, контейнеры и сущности восстанавливаются, сохранение не подвешивает игровой процесс.

- [ ] TODO **MIN-05.01** — Метаданные острова. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-05.02** — Блоки и контейнеры. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-05.03** — Сущности и furniture. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-05.04** — Garden save. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-05.05** — Аварийное восстановление. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-05.06** — Tick latency при сохранении. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [~] IN_PROGRESS **MIN-06 · P2 · СВЕРКА.** Строительство и обычные island-блоки: жидкости, hopper/furnace, двери, стены, фермы, контейнеры и изменение состояния. `block/placement/states/WallState` явно незавершён. **Готово:** проверены нужные для реальных островных построек блоки; полная ванильная механика не предполагается автоматически из-за Minestom. Проверены двери, стены и калитки. Оставшиеся сценарии перечислены ниже.

- [!] BLOCKED **MIN-06.01** — Жидкости. Текущие placement/state обработчики сохраняют `waterlogged`, но Minestom-зависимость не предоставляет используемую проектом симуляцию течения. Пункт не задаёт конкретный сценарий и ожидаемое поведение; самодельные правила воды/лавы были бы выдуманной механикой. Тесты не добавлялись без спецификации. Нужны подтверждённый сценарий и поддерживаемый API.
- [ ] TODO **MIN-06.02** — Hopper и furnace. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [x] DONE **MIN-06.03** — Двери и stateful blocks. Изменены BlockPlacementManager.java, MultiplePlacementRules.java, DoorPlacement.java, FenceGatePlacement.java, WallPlacement.java, BlockStateManager.java, WallState.java, ActionBlockPlaceable.java, ActionBlockInteract.java и IslandBlockPlacementTest.java. В Minestom прошли 15/15 проверок установки и снятия обеих половин двери, соседних блоков, деревянных и железных дверей, соединений стен, поворота калитки и in_wall после тика. Схемы красной пыли не проверялись. Сборка прошла. Коммит 7b3417576.
- [ ] TODO **MIN-06.04** — Рост ферм. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-06.05** — Контейнеры после рестарта. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

## 6. Добыча, HOTM и продолжение Mining

- [ ] **MINE-01 · P1 · ЧАСТЬ.** Подключить реальные эффекты HOTM. В найденных местах `HotmService` используется меню; обработчики mining/statistics не читают основные узлы. **Готово:** каждый доступный узел меняет соответствующую механику, выбранная pickaxe ability активируется и имеет правильный cooldown.

- [ ] TODO **MINE-01.01** — Каждый HOTM-узел: отдельный эффект и снятие. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-01.02** — HOTM active ability и cooldown. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **MINE-02 · P1 · ЧАСТЬ.** Titanium Insanium и базовые эффекты добычи. `DwarvenMinesConfiguration` использует фиксированный шанс 10% превращения и TODO про HOTM. **Готово:** добыча учитывает реальные прокачанные узлы, fortune/spread и региональные правила.

- [ ] TODO **MINE-02.01** — Titanium Insanium. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-02.02** — Mining modifiers. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **MINE-03 · P1 · ЧАСТЬ.** Forge: рецепты, слоты, требования HOTM, таймеры, сбор и сохранение производства. Упоминания Forge и числа слотов уже есть, найденного производственного цикла нет. **Готово:** нужное mining-снаряжение можно изготовить обычным игровым путём.

- [ ] TODO **MINE-03.01** — Forge расход рецепта. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-03.02** — Forge slots и HOTM. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-03.03** — Forge timer. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-03.04** — Forge claim. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **MINE-04 · P1 · ЧАСТЬ.** Drills: fuel, parts, установка и замена деталей, соответствующие NPC и бонусы. `DrillComponent` пока добавляет enchant/reforge/type/tracking; полноценного drill-fuel пути не найдено. **Готово:** бур работает и расходует ресурс по установленным деталям, данные сохраняются.

- [ ] TODO **MINE-04.01** — Drill fuel. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-04.02** — Drill parts installation. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-04.03** — Drill stats. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-04.04** — Refuel NPC. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **MINE-05 · P1 · ЧАСТЬ.** Commission Milestones: обещанные Dwarven Mines / Crystal Nucleus scrolls ещё имеют TODO, claimed записывается до этих веток. **Готово:** награда действительно выдаётся один раз либо получение отклоняется без потери права. Дополнительные commission slots уже вычисляются по milestone — их отсутствие не доказано.

- [ ] TODO **MINE-05.01** — Dwarven scroll milestone. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-05.02** — Nucleus scroll milestone. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-05.03** — Однократный milestone claim. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **MINE-06 · P1 · СВЕРКА.** Все категории комиссий, включая kill/damage/event. Проверенный `ActionPlayerCommissions` напрямую обрабатывает только MINE mithril/titanium; нужны проверки остальных точек обновления. **Готово:** каждую выдаваемую комиссию реально завершить, получить награду и сохранить.

- [ ] TODO **MINE-06.01** — Mining commission. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-06.02** — Kill commission. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-06.03** — Damage commission. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-06.04** — Event commission. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-06.05** — Commission reward. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **MINE-07 · P2 · ЧАСТЬ.** Crystal Hollows: вход, карты/области, mining и gemstone/powder loop, chests, структуры, специальные мобы и heat. Названия есть в `RegionType`, но полноценного игрового подключения не найдено. **Готово:** доступен самостоятельный игровой маршрут с добычей и возвратом.

- [ ] TODO **MINE-07.01** — Hollows admission. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-07.02** — Hollows regions. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-07.03** — Gemstone mining. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-07.04** — Powder mining. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-07.05** — Treasure chests. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-07.06** — Structures и mobs. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-07.07** — Heat. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **MINE-08 · P2 · НЕТ.** Crystal Nucleus run: пять кристаллов и их реальные задания, размещение, сброс и награды. Наличие названий в enum/scroll lore не реализует цикл. **Готово:** полный run выполняется обычным игроком с корректными наградами и повторением.

- [ ] TODO **MINE-08.01** — Amber Crystal. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-08.02** — Amethyst Crystal. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-08.03** — Jade Crystal. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-08.04** — Sapphire Crystal. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-08.05** — Topaz Crystal. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-08.06** — Crystal placement. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-08.07** — Nucleus reward и reset. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **MINE-09 · P2 · НЕТ.** Продолжение Glacite: Tunnels / Mineshafts, cold, прогресс и связанная добыча. Glacite Walkers в Dwarven Mines уже есть и не считаются заменой этих систем. **Готово:** соответствующая ветка развития доступна с её требованиями, ресурсами и наградами.

- [ ] TODO **MINE-09.01** — Glacite access. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-09.02** — Cold. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-09.03** — Glacite mining. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-09.04** — Mineshaft discovery. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-09.05** — Mineshaft transfer. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-09.06** — Mineshaft rewards. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **MINE-10 · P2 · ЧАСТЬ.** Puzzler. Сейчас реестр выдаёт 500 Bits за ежедневный клик вместо самой головоломки. **Готово:** реализован оригинальный цикл решения и положенная награда; текущее упрощение нельзя считать полноценной механикой.

- [ ] TODO **MINE-10.01** — Puzzler task generation. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-10.02** — Проверка решения Puzzler. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-10.03** — Однократная награда Puzzler. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **MINE-11 · P1 · СВЕРКА.** Mining Speed / Breaking Power / Fortune, block hardness, регенерация и отличие поставленных игроком блоков. **Готово:** реальные контрольные добычи соответствуют характеристикам и не позволяют фармить XP/коллекции повторной установкой сырья там, где это запрещено.

- [ ] TODO **MINE-11.01** — Breaking Power. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-11.02** — Mining Speed и hardness. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-11.03** — Mining Fortune. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-11.04** — Regeneration. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MINE-11.05** — Placed block exclusion. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

## 7. Slayer и боевые боссы

- [ ] **SLAY-01 · P1 · ЧАСТЬ.** Полные таблицы Slayer-дропа. `SlayerBossProfile.asLootTable()` возвращает единственную запись tokenItem со 100% шансом. **Готово:** все доступные tiers имеют правильные редкие/обычные награды, требования и шанс с сохранённым локальным ×10 для согласованных категорий.

- [ ] TODO **SLAY-01.01** — Revenant loot. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-01.02** — Tarantula loot. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-01.03** — Sven loot. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-01.04** — Voidgloom loot. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-01.05** — Inferno loot. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **SLAY-02 · P1 · НЕТ.** Подключение Slayer RNG Meter к накоплению и фактическому loot. Общий `RNGMeterService` уже существует; его игровые вызовы найдены у Experimentation, но не у Slayer. **Готово:** выбор дропа, прогресс, гарантированный дроп и сброс работают после перезахода.

- [ ] TODO **SLAY-02.01** — RNG Meter accumulation. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-02.02** — RNG Meter selection. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-02.03** — RNG Meter loot и reset. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **SLAY-03 · P1 · ЧАСТЬ.** Уровневые награды Slayer и unlocks. `SlayerLevelReward` хранит level / requiredXp / title, завершение увеличивает XP/completions и пишет сообщение. **Готово:** выдаются положенные постоянные бонусы, открываются рецепты/предметы, выполненные награды сохраняются и не повторяются.

- [ ] TODO **SLAY-03.01** — Каждый Slayer: отдельные level rewards. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-03.02** — Slayer recipe и item unlocks. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **SLAY-04 · P1 · СВЕРКА.** Revenant, Tarantula, Sven, Voidgloom и Inferno: пройти каждый поддерживаемый tier с реальным снаряжением. Классы способностей уже существуют. **Готово:** фазы, иммунитеты, специальные атаки, помощь другого игрока и завершение работают по ожидаемым правилам.

- [ ] TODO **SLAY-04.01** — Revenant: каждый tier отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-04.02** — Tarantula: каждый tier отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-04.03** — Sven: каждый tier отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-04.04** — Voidgloom: каждый tier отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-04.05** — Inferno: каждый tier отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **SLAY-05 · P1 · ЧАСТЬ.** Voidgloom: fixation heads сейчас накапливаются счётчиком с сообщением и уроном; glyph проверяется по расстоянию до случайной позиции. **Готово:** есть реальные видимые/интерактивные объекты и способы противодействия соответствующим атакам, а не только таймер урона.

- [ ] TODO **SLAY-05.01** — Fixation Heads. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-05.02** — Yang Glyph. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-05.03** — Voidgloom hitshield. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **SLAY-06 · P1 · ЧАСТЬ.** Inferno: Hellion Shield переключает название attunement по числу ударов; Fire Pillar — отложенная проверка расстояния; DDR — повторный массовый урон. **Готово:** проверены требуемое оружие/attunements, уничтожение pillar, фазы minions и настоящая механика уклонения DDR. Текущие эффекты не считаются точной реализацией.

- [ ] TODO **SLAY-06.01** — Hellion Shield. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-06.02** — Fire Pillar. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-06.03** — DDR. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-06.04** — Inferno demons. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **SLAY-07 · P2 · НЕТ.** Vampire / Riftstalker Bloodfiend: фабрика возвращает `SlayerBossAbility.none()`, полноценный Rift отсутствует. **Готово:** сначала существует Rift-прогрессия, затем босс с его настоящим боевым циклом и наградами.

- [ ] TODO **SLAY-07.01** — Vampire quest start. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-07.02** — Riftstalker: каждый tier отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-07.03** — Vampire loot и XP. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **SLAY-08 · P1 · РИСК.** Завершение чужим/старым Slayer-боссом, отмена, смерть владельца, уход с острова и рестарт. `completeBoss()` проверяет владельца, но не сопоставляет UUID убитого босса с UUID активного quest. **Готово:** зачёт получает только соответствующий квест; отменённый или старый босс не завершает новый.

- [ ] TODO **SLAY-08.01** — Quest UUID boss ownership. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-08.02** — Чужое убийство. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-08.03** — Отмена и смерть. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **SLAY-08.04** — Transfer и restart. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **BOSS-01 · P1 · ЧАСТЬ.** Arachne и Broodmother должны быть самостоятельными механиками. Сейчас Arachne Fragment в `WorldBossSummoner` вызывает Broodmother; та же Broodmother вызывается после 15 убийств на острове. **Готово:** доступны нужные боссы с собственными условиями, ареной, фазами и наградами.

- [ ] TODO **BOSS-01.01** — Arachne altar. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-01.02** — Arachne phases. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-01.03** — Arachne loot. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-01.04** — Broodmother fight. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **BOSS-02 · P2 · ЧАСТЬ.** Endstone Protector / Magma Boss: сейчас есть локальные убийства-счётчики и ручной призыв Magma за 16 cream. **Готово:** восстановлены согласованные с оригиналом условия и loot; исключены непредусмотренные дубли активного босса. Разрешённое ×10 само по себе не одобряет эти новые условия призыва.

- [ ] TODO **BOSS-02.01** — Protector spawn. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-02.02** — Protector fight. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-02.03** — Magma spawn. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-02.04** — Magma fight. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **BOSS-03 · P1 · СВЕРКА.** Ender Dragons: глаза, алтарь, типы, стадии, кристаллы, распределение наград и повторный бой. `type.theend/dragon/` уже существует. **Готово:** весь цикл выполняется в одиночной локальной игре без отладки и соответствует принятой модели наград.

- [ ] TODO **BOSS-03.01** — Dragon altar. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-03.02** — Dragon types. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-03.03** — Dragon phases. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-03.04** — Crystal healing. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-03.05** — Dragon loot. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-03.06** — Повторный dragon fight. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **BOSS-04 · P1 · СВЕРКА.** Общий бой: melee/ranged/magic, defense/true defense, healing, ferocity, attack speed, knockback, fire/venom и источники урона. **Готово:** контрольные сборки и цели дают проверяемые числа, эффекты не срабатывают повторно на отклонённом ударе. Ранее найденный порядок cooldown в melee уже исправлен — не считать старую находку актуальной без повторной проверки.

- [ ] TODO **BOSS-04.01** — Melee. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-04.02** — Ranged. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-04.03** — Magic. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-04.04** — Defense. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-04.05** — Healing. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-04.06** — Ferocity. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-04.07** — Attack Speed. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-04.08** — Knockback. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-04.09** — Fire. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BOSS-04.10** — Venom. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

## 8. Catacombs и Dungeon Hub

- [ ] **DUNG-01 · P1 · ЧАСТЬ.** Игровой запуск dungeon. Модуль `dungeons` содержит генератор, floors, Party Finder и flow-модели; Mort в Dungeon Hub показывает вход и выбор класса, но не запускает забег. **Готово:** выбор этажа/класса запускает настоящий instance и возвращает игрока после завершения. Правила соло требуют отдельной проверки: [Mort](https://web.archive.org/web/20251226033733id_/https://wiki.hypixel.net/Mort) указывает Saul's Recommendation после Floor III; не подменять забег ботами или выдуманными наградами.

- [~] IN_PROGRESS **DUNG-01.01** — Mort в Dungeon Hub открывает Catacombs Gate со списком этажей и переключением Normal/Master. Combat XV, уровни Catacombs и обычное завершение Floor VII для Master проверены 15 тестами модели и тестом меню Minestom. Источники: [Mort](https://web.archive.org/web/20251226033733id_/https://wiki.hypixel.net/Mort), [Catacombs](https://web.archive.org/web/20250908090540id_/https://wiki.hypixel.net/Catacombs). Присоединение к игровому инстансу и клиентская сверка открыты. Файлы: `NPCMort.java`, `CatacombsGateView.java`, `CatacombsFloor.java`, `CatacombsFloorTest.java`, `CatacombsProfileTest.java`. Commit: — (рабочая копия).
- [~] IN_PROGRESS **DUNG-01.02** — В меню Mort доступны пять классов; выбор сохраняется в активном профиле и переживает его сериализацию, старые профили читаются без выбора. Два теста подтверждают выбор Archer через меню Minestom, загрузку и изоляцию профилей. Применение класса в забеге и клиентская сверка открыты. Файлы: `CatacombsGateView.java`, `DatapointCatacombs.java`, `CatacombsProfileTest.java`. Commit: — (рабочая копия).
- [~] IN_PROGRESS **DUNG-01.03** — Генератор раскладки завершается результатом или ошибкой, не меняет граф из нескольких потоков и корректно заполняет прямоугольный Floor V. Модель `CatacombsInstance` привязывает encounters и состояния комнат к одним номерам клеток. Проверка: 150 раскладок на 15 этажах Normal/Master, точные количества особых комнат, достижимость через Fairy Room, уникальные двери и модель забега для двух игроков. Физическая карта и игровой Minestom instance не готовы: в локальных ресурсах найден только Dungeon Hub, не шаблоны комнат Catacombs. Файлы: `GeneratorService.java`, `DungeonUtilities.java`, `CatacombsDungeon.java`, `CatacombsInstanceService.java`, `GeneratorServiceTest.java`, `CatacombsInstanceServiceTest.java`. Commit: — (рабочая копия).
- [ ] TODO **DUNG-01.04** — Player transfer и start. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-01.05** — Exit и instance cleanup. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **DUNG-02 · P1 · ЧАСТЬ.** Материализация rooms: блоки, двери, ключи, реальные мобы, starred clears, blood room и Watcher. `CatacombsInstanceService` пока строит модель encounters и оценивает secrets по числу комнат. **Готово:** существует проходная карта, действия игроков меняют реальное состояние run.

- [ ] TODO **DUNG-02.01** — Одна обычная room. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-02.02** — Room doors. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-02.03** — Wither keys. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-02.04** — Room mob spawns. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-02.05** — Starred clear. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-02.06** — Blood door. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-02.07** — Watcher waves. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-02.08** — Boss portal. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **DUNG-03 · P1 · ЧАСТЬ.** Secrets, puzzles, traps, blessings и minimap. Модели и контроллеры уже есть, полнота подключения к миру не подтверждена. **Готово:** все элементы на карте взаимодействуют с игроком и учитываются в результате.

- [ ] TODO **DUNG-03.01** — Chest secrets. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-03.02** — Item secrets. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-03.03** — Bat secrets. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-03.04** — Lever secrets. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-03.05** — Каждый puzzle каталога отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-03.06** — Traps. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-03.07** — Blessings. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-03.08** — Minimap. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **DUNG-04 · P1 · ЧАСТЬ.** Пять dungeon-классов, milestones, passive/ultimate abilities, ghosts, revive. Реестры классов и kits существуют. **Готово:** эффекты действуют в реальном instance, расход/таймеры/смерти обрабатываются, питомцы получают нужные dungeon events.

- [ ] TODO **DUNG-04.01** — Healer passive. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-04.02** — Healer ultimate. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-04.03** — Mage passive. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-04.04** — Mage ultimate. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-04.05** — Berserk passive. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-04.06** — Berserk ultimate. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-04.07** — Archer passive. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-04.08** — Archer ultimate. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-04.09** — Tank passive. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-04.10** — Tank ultimate. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-04.11** — Milestones. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-04.12** — Ghost state. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-04.13** — Revive. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-04.14** — Ghost abilities. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **DUNG-05 · P1 · ЧАСТЬ.** Реальные боссы Entrance / F1–F7 и Master Mode. `BossFightController` переводит состояния по событиям; это ещё не спавн и поведение босса в мире. **Готово:** каждый доступный этаж проходится с настоящими фазами, ареной и условиями победы.

- [ ] TODO **DUNG-05.01** — Entrance completion. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.02** — F1 Bonzo first phase. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.03** — F1 Bonzo second phase. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.04** — F2 undead wave. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.05** — F2 Scarf phase. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.06** — F3 Guardians. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.07** — F3 Professor. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.08** — F4 arena. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.09** — F4 Spirit Bow. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.10** — F5 Livid clones. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.11** — F6 Terracotta. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.12** — F6 Giants. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.13** — F6 Sadan. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.14** — F7 Maxor. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.15** — F7 Storm. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.16** — F7 Goldor terminals. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.17** — F7 Goldor chase. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.18** — F7 Necron. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.19** — M1 Bonzo. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.20** — M2 Scarf. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.21** — M3 Professor. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.22** — M4 Thorn. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.23** — M5 Livid. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.24** — M6 Sadan. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.25** — M7 Wither phases. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-05.26** — M7 Wither King dragons. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **DUNG-06 · P1 · ЧАСТЬ.** Score, reward chests, стоимость, loot, reroll, RNG Meter, Catacombs/class XP, collection/completions. Модели score/chests уже есть. **Готово:** награда рассчитывается по реальному run, оплачивается/выдаётся ровно один раз и сохраняется.

- [~] IN_PROGRESS **DUNG-06.01** — Score. Модель считает Skill от зачистки, проваленных загадок и смертей (Spirit влияет только на первую), Exploration с раздельным округлением и порогами секретов по этажам, Speed с лимитами Normal/Master и целочисленными штрафами на границах. В Bonus убийства Crypt Undead ограничены пятью очками; сбор всех секретов больше не даёт лишние пять. Сверено с [патчем Hypixel](https://hypixel.net/threads/december-17-some-dungeon-qol.4715260/) и [архивом официальной Wiki](https://web.archive.org/web/20250913000000id_/https://wiki.hypixel.net/Dungeon_Score); `:dungeons:test`: 28/28. Осталось подключить события реального забега, убрать оценочное число секретов, учесть Mimic и Paul и сверить финальный результат в игре. Файлы: `CatacombsFloor.java`, `CatacombsRegistry.java`, `CatacombsRunState.java`, `CatacombsRunStateTest.java`. Commit: — (рабочая копия).
- [~] IN_PROGRESS **DUNG-06.02** — Rank и chests. Модель учитывает ранги D–S+ (D с 0), завершение этажа, минимальные Class Milestone 2 и Floor V для Bedrock, отсутствие сундуков на Entrance. На Master VII достижение Wither King при проигрыше даёт пять обычных сундуков, завершение — все шесть. Обычная цена зависит от этажа. Источники: [официальная Wiki, архив](https://web.archive.org/web/20250913000000id_/https://wiki.hypixel.net/Dungeon_Reward_Chest), [ранги](https://hypixelskyblock.minecraft.wiki/w/Catacombs#Dungeon_Score), [сундуки](https://hypixelskyblock.minecraft.wiki/w/Dungeon_Reward_Chest#Chest_Types). `:dungeons:test`: 38/38 новых проверок. Не подключены фазы босса и выдача в игровом забеге; непроверенные частичные награды ранних фаз VII не добавлены. Файлы: `DungeonScoreRank.java`, `CatacombsRewardChest.java`, `CatacombsRewardChestTest.java`. Commit: — (рабочая копия).
- [ ] TODO **DUNG-06.03** — Chest payment и claim. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-06.04** — Каждый floor loot отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-06.05** — Reroll. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-06.06** — Dungeon RNG Meter. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-06.07** — Catacombs XP. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-06.08** — Class XP. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-06.09** — Completion и collections. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-06.10** — Results persistence. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **DUNG-07 · P1 · ЧАСТЬ.** Dungeonized gear / stars и ограничения Catacombs. **Готово:** боевые формулы используют корректное усиление в dungeon; предметы и этажи открываются по сохранённому прогрессу. Связано с ITEM-06 и BASE-04.

- [ ] TODO **DUNG-07.01** — Dungeonized stats. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-07.02** — Dungeon stars. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-07.03** — Master Stars. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-07.04** — Catacombs requirements. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-07.05** — Completion requirements. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

## 9. Garden, Farming, Foraging и Hunting

- [ ] **FARM-01 · P1 · СВЕРКА.** Garden нельзя записывать в отсутствующие: есть plots, visitors, pests, composter, milestones, greenhouse/chips и сохранение. Проверить последовательный цикл от Sam до развитой фермы. **Готово:** каждое открытие достижимо, постройки сохраняются, награды соответствуют сделанному действию.

- [ ] TODO **FARM-01.01** — Plots. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-01.02** — Visitor progression. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-01.03** — Pest progression. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-01.04** — Composter progression. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-01.05** — Milestones. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-01.06** — Greenhouse chips. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **FARM-02 · P1 · СВЕРКА.** Farming Fortune и crop-specific bonuses, hoe/axe progression, counters, replant, crop upgrades и XP. **Готово:** ручной сбор контрольных культур даёт ожидаемый урожай/прогресс; простое наличие инструмента в YAML не считается реализацией.

- [ ] TODO **FARM-02.01** — Farming Fortune. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-02.02** — Crop Fortune. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-02.03** — Tool counters. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-02.04** — Replant. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-02.05** — Crop upgrades. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-02.06** — Farming XP. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **FARM-03 · P1 · СВЕРКА.** Jacob / Anita: настоящее участие, результаты, medals/tickets, ограничения и награды. В Hub Jacob отправляет в Garden, Anita использует отдельный упрощённый coin-shop; в Garden есть собственные GUI. **Готово:** маршруты согласованы, награды достижимы и не покупаются через обходной магазин вместо конкурса.

- [ ] TODO **FARM-03.01** — Contest admission. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-03.02** — Contest results. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-03.03** — Medals tickets. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-03.04** — Anita purchases. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-03.05** — Contest claim. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **FARM-04 · P1 · СВЕРКА.** Visitors: очередь, требования, принятие/отказ, расход вещей из разных хранилищ, rare rewards, milestones и полный инвентарь. **Готово:** нельзя получить награду без нужной поставки или повторить уже завершённый визит.

- [ ] TODO **FARM-04.01** — Visitor queue. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-04.02** — Visitor request. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-04.03** — Resource payment. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-04.04** — Visitor refusal. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-04.05** — Rare rewards. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-04.06** — Milestones. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-04.07** — Full inventory. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **FARM-05 · P1 · СВЕРКА.** Pests / vacuum / exchange и composter: реальное появление, поиск, сбор, штрафы, бонусы, топливо и таймеры. **Готово:** проверены реальные mobs/блоки и офлайн-интервалы, а не только значения в меню.

- [ ] TODO **FARM-05.01** — Pest spawning. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-05.02** — Vacuum. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-05.03** — Pest exchange. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-05.04** — Penalty и bonus. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-05.05** — Composter fuel. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FARM-05.06** — Composter timer. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **FOR-01 · P1 · СВЕРКА.** Park / Galatea: породы, правильные инструменты, breaking power, sweep, fortune, регенерация и Heart of the Forest. Код деревьев и HOTF уже есть. **Готово:** основная прогрессия работает на существующей карте, бонусы узлов влияют на результат.

- [ ] TODO **FOR-01.01** — Park trees. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FOR-01.02** — Galatea Breaking Power. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FOR-01.03** — Tree sweep. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FOR-01.04** — Foraging Fortune. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FOR-01.05** — Regeneration. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FOR-01.06** — Heart of Forest. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **FOR-02 · P2 · ЧАСТЬ.** Разметка Galatea. В YAML одна область, в runtime дополнительно создаётся крупный общий Evergreen Plateau; многочисленные имена областей в `RegionType` не равны полноценной разметке. **Готово:** нужные зоны, их условия, mobs, NPC и задания работают в правильных координатах.

- [ ] TODO **FOR-02.01** — Каждая область Galatea отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FOR-02.02** — Digested Mushrooms. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **HUNT-01 · P2 · СВЕРКА.** Hunting / shards / ловушки / attributes / fusion. Сервисы и применение ряда эффектов уже есть. **Готово:** можно найти и поймать допустимых существ, открыть и улучшить атрибуты, получить реальный заявленный эффект и сохранить его.

- [ ] TODO **HUNT-01.01** — Traps. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **HUNT-01.02** — Capture shard. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **HUNT-01.03** — Shard storage. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **HUNT-01.04** — Attributes. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **HUNT-01.05** — Fusion. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **HUNT-01.06** — Hunting progression. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **HUNT-02 · P2 · ЧАСТЬ.** Trevor / pelts / Tony и desert side quests. Trevor в реестре даёт стартовый нож и реплику; Tony продаёт вещи за coins. **Готово:** настоящие tracking-задания выдают pelts, используются соответствующие цены/награды; наличие диалога не заменяет охоту.

- [ ] TODO **HUNT-02.01** — Trevor assignment. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **HUNT-02.02** — Tracking и hunt. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **HUNT-02.03** — Pelts. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **HUNT-02.04** — Tony. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **HUNT-02.05** — Каждый desert quest отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

## 10. Fishing и морские существа

- [ ] **FISH-01 · P1 · СВЕРКА.** Вода/лава, требования rod/level, bait, fishing speed, double hook, sea creature chance, trophy catch и loot. Таблицы и сервисы уже есть. **Готово:** контрольные забросы проверяют начисление и ограничения, смена удочки не обходит требования.

- [ ] TODO **FISH-01.01** — Water cast и bite. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-01.02** — Lava cast и bite. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-01.03** — Rod requirements. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-01.04** — Bait. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-01.05** — Fishing Speed. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-01.06** — Double Hook. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-01.07** — Sea Creature Chance. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-01.08** — Fishing loot. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-01.09** — Trophy selection. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **FISH-02 · P1 · СВЕРКА.** Каждое sea creature: условия появления, здоровье/атаки, loot, bestiary и XP. **Готово:** пойманное существо действительно появляется, ведёт бой и выдаёт ожидаемую награду.

- [ ] TODO **FISH-02.01** — Каждое sea creature каталога: отдельные условия, бой, loot и XP. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **FISH-03 · P2 · ЧАСТЬ.** Trophy Fishing / Odger. Учёт trophy fish и таблица существуют, но полноценный маршрут Odger/rewards на Crimson Isle не найден. **Готово:** коллекция сдаётся, ранги и соответствующие награды/доступ открываются обычным путём.

- [ ] TODO **FISH-03.01** — Trophy eligibility. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-03.02** — Trophy rarity. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-03.03** — Odger tiers. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-03.04** — Odger rewards. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-03.05** — Filleting. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **FISH-04 · P2 · СВЕРКА.** Bayou / ship / hotspots / rod parts: установку деталей и unlock destinations код уже хранит. **Готово:** выполняется полный игровой маршрут получения и установки, бонусы действуют, переходы и события работают на карте.

- [ ] TODO **FISH-04.01** — Rod part install. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-04.02** — Rod part replace. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-04.03** — Destination unlock. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-04.04** — Ship travel. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-04.05** — Hotspots. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **FISH-05 · P1 · ЧАСТЬ.** Подключение зависимых pet hooks и fishing-эффектов. Причины `implemented=false` часто говорят об отсутствующих FishCaught/loot hooks, хотя часть системы позднее добавлялась. **Готово:** каждый нужный event вызывается ровно один раз в правильный момент и меняет фактический улов.

- [ ] TODO **FISH-05.01** — FishCaught hook. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-05.02** — SeaCreatureSpawn hook. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-05.03** — Pet loot modifiers. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **FISH-05.04** — Pet XP modifiers. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

## 11. Crimson Isle, Kuudra и Rift

- [ ] **ISLE-01 · P2 · ЧАСТЬ.** Основная кампания Crimson Isle: factions, репутация, задания и доступ. В отдельном модуле только loader/join; в generic есть базовые mobs/mining, но полного цикла фракций не найдено. **Готово:** игрок проходит вступление и развивает репутацию через реальные задания.

- [ ] TODO **ISLE-01.01** — Faction choice. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-01.02** — Reputation. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-01.03** — Каждый campaign quest отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-01.04** — Faction unlocks. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-01.05** — Daily quests. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **ISLE-02 · P2 · НЕТ.** Kuudra: вход, tiers, supplies, строительство/баллиста, фазы, ключи и награды. Есть имя региона и ссылки предметных источников; найденной игровой реализации нет. **Готово:** полный run и выдача доступны обычным способом с явной локальной моделью прохождения одним игроком, если она понадобится.

- [ ] TODO **ISLE-02.01** — Kuudra access. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-02.02** — Kuudra keys. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-02.03** — Kuudra instance. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-02.04** — Supplies. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-02.05** — Ballista construction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-02.06** — Stun. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-02.07** — Fuel и launch. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-02.08** — Final damage phase. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-02.09** — Run perks. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-02.10** — Basic tier. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-02.11** — Hot tier. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-02.12** — Burning tier. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-02.13** — Fiery tier. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-02.14** — Infernal tier. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-02.15** — Rewards. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-02.16** — Exit и cleanup. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **ISLE-03 · P2 · НЕТ.** Dojo: доступные испытания, score, belt rewards и сохранение. **Готово:** игрок выполняет реальные испытания, а не получает готовый пояс из магазина.

- [ ] TODO **ISLE-03.01** — Force. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-03.02** — Stamina. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-03.03** — Mastery. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-03.04** — Discipline. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-03.05** — Swiftness. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-03.06** — Control. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-03.07** — Tenacity. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-03.08** — Dojo score. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-03.09** — Belt rewards. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **ISLE-04 · P2 · СВЕРКА.** Именные боссы и локальные цепочки Crimson: проверить необходимый набор, включая Ashfang и других боссов целевой версии. **Готово:** у каждого найден путь появления, уникальная механика и награды; обычный mob с похожим именем не считается готовым боссом.

- [ ] TODO **ISLE-04.01** — Ashfang followers. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-04.02** — Ashfang phases. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-04.03** — Ashfang rewards. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-04.04** — Bladesoul. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-04.05** — Barbarian Duke X. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-04.06** — Mage Outlaw. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-04.07** — Каждый другой подтверждённый boss отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **ISLE-05 · P2 · ЧАСТЬ.** Разметка и NPC Crimson. Runtime задаёт три крупные области; enum содержит гораздо больше мест. **Готово:** нужные поселения, арены, fishing-зоны и торговцы существуют как действующие игровые области, а не только подписи.

- [ ] TODO **ISLE-05.01** — Каждая область Crimson отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ISLE-05.02** — Каждый обязательный NPC Crimson отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **RIFT-01 · P2 · НЕТ.** Вход в Rift и независимое состояние: время, инвентарь/статистики, возврат и перенос разрешённых предметов. Wizard пока отвечает репликой. **Готово:** вход/выход не смешивает инвентари и сохраняет собственный прогресс режима.

- [ ] TODO **RIFT-01.01** — Wizard admission. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-01.02** — Rift inventory. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-01.03** — Rift stats. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-01.04** — Rift Time. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-01.05** — Обычный inventory при возврате. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-01.06** — Allowed transfer. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-01.07** — Rift persistence. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **RIFT-02 · P2 · НЕТ.** Последовательные Rift-зоны, квесты, bosses, collectibles, currencies, Timecharms и применимые награды. **Готово:** есть полный выбранный маршрут, ведущий к Vampire Slayer и дальнейшему контенту целевой версии. Rift-предметы из YAML без режима этого не обеспечивают.

- [ ] TODO **RIFT-02.01** — Wyld Woods quest. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-02.02** — Black Lagoon quest. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-02.03** — West Village quest. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-02.04** — Dreadfarm quest. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-02.05** — Mirrorverse admission. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-02.06** — Каждый Mirrorverse puzzle отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-02.07** — Living Cave quest. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-02.08** — Living Stillness quest. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-02.09** — Bacte fight. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-02.10** — Village Plaza quest. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-02.11** — Stillgore Chateau quest. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-02.12** — Vampire progression. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-02.13** — Каждый Timecharm отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-02.14** — Каждый collectible отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-02.15** — Motes. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-02.16** — Каждый подтверждённый Mountaintop quest отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **RIFT-02.17** — Rift rewards transfer. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

## 12. NPC, задания, события и прочая прогрессия

- [ ] **WORLD-01 · P1 · ЧАСТЬ.** Заменить упрощённые NPC-магазины настоящими путями получения. Например, реестр продаёт Bonzo's Staff у Ophelia, Midas Sword/Staff у Lucius, Rod of the Sea у Angler Angus; Scoop предлагает Aspect of the Void. **Готово:** ассортимент, валюта, требования и цены сверены с оригиналом, предметы не обходят dungeon/slayer/crafting-прогрессию. Это отдельная задача от уже исправленных названий.

- [ ] TODO **WORLD-01.01** — Каждый упрощённый NPC: отдельный настоящий путь получения. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **WORLD-02 · P1 · СВЕРКА.** Все доступные quest chains: Hub, Park, Farming Islands, Galatea, End, Slayer; quest flags, одноразовые награды, prerequisites, полный инвентарь. **Готово:** для каждого NPC есть проверенный путь начала, выполнения и сохранённого завершения.

- [ ] TODO **WORLD-02.01** — Каждая quest chain: отдельный законченный этап. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-02.02** — Quest reward и полный инвентарь. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **WORLD-03 · P2 · ЧАСТЬ.** Spider Relics и связанные квесты. Archaeologist сейчас сообщает о реликвиях; найденного полного collect/reward пути нет. **Готово:** предметы мира обнаруживаются/учитываются, награды доступны один раз.

- [ ] TODO **WORLD-03.01** — Relic discovery. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-03.02** — Relic persistence. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-03.03** — Relic quest reward. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **WORLD-04 · P2 · ЧАСТЬ.** Сезонные события: Spooky Festival, Season of Jerry, Fishing Festival, Mining Fiesta, Mythological Ritual, Traveling Zoo — для каждого найти/реализовать расписание и сам игровой цикл. В `CalendarEvent` этих регистраций нет; часть отдельных предметов/сущностей может уже существовать. **Готово:** событие запускается, даёт свой контент и завершается с наградами.

- [ ] TODO **WORLD-04.01** — Spooky schedule. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-04.02** — Spooky gameplay. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-04.03** — Jerry schedule. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-04.04** — Jerry gifts и attacks. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-04.05** — Fishing Festival schedule. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-04.06** — Shark fishing. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-04.07** — Mining Fiesta schedule. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-04.08** — Mining Fiesta bonuses. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-04.09** — Mythological schedule. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-04.10** — Diana burrows. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-04.11** — Zoo schedule. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-04.12** — Oringo purchases. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **WORLD-05 · P2 · ЧАСТЬ.** Все реально объявленные mayor/minister perks. Выборы и данные существуют; прямые `isPerkActive`-вызовы в игре найдены для двух Slayer-перков. **Готово:** каждый активный перк имеет подтверждённый эффект в нужной системе; неработающий перк не обещается игроку. Наличие другого пути применения нужно проверять отдельно.

- [ ] TODO **WORLD-05.01** — Каждый mayor perk отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-05.02** — Каждый minister perk отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [~] **WORLD-06 · P2 · IN_PROGRESS.** Fairy Souls, Museum, Bestiary, skill/collection rewards, SkyBlock Levels и sacks/bags unlocks. Реализации существуют. **Готово:** очки, коллекционные milestone, статистики и доступы отражают реально выполненные действия; невозможные из-за отсутствующего контента цели отмечены зависимостями.

- [ ] TODO **WORLD-06.01** — Fairy Souls. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-06.02** — Museum. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-06.03** — Bestiary. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-06.04** — Skill rewards. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-06.05** — Collection unlocks. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-06.06** — SkyBlock Levels. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [x] DONE **WORLD-06.07** — Sacks. SkyBlockGenericLoader и CustomCollectionAward загружают требования до игры без параллельной записи в HashMap. CollectionCategoriesTest сверяет шесть порогов TROPICAL_FISH с fishing.yml. FullStorageTest проверяет доступ до и после каждого порога (3–18 слотов), закрытие меню при изменении прогресса, остаток в мешке и смешанную оплату. SkyBlockPlayer списывает только недостающее количество и отклоняет отрицательную цену. :type.skyblockgeneric:test: 1 105 прошли, 1 пропущен. Commit: c2a381ed6.
- [ ] TODO **WORLD-06.08** — Bags. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **WORLD-07 · P2 · СВЕРКА.** Cookie / Bits / Fame и обычный банк: начисление, трата, проценты, смерть, лимиты, personal bank и persistent buffs. **Готово:** экономика работает на настоящем профиле без лишних наград и потери состояния. Сами меню и бафы уже существуют.

- [ ] TODO **WORLD-07.01** — Cookie buffs. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-07.02** — Bits accrual. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-07.03** — Bits spending. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-07.04** — Fame. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-07.05** — Bank transactions. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-07.06** — Interest. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-07.07** — Death coins. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-07.08** — Personal Bank. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-07.09** — Bank limits. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **WORLD-08 · P2 · СВЕРКА.** Dark Auction: расписание, вход, ставки, единственная оплата/выдача, уход и полный инвентарь. Сервис и обработчик уже реализованы. **Готово:** предмет получается именно через рабочее событие, согласованное с одиночной игрой.

- [ ] TODO **WORLD-08.01** — Dark Auction admission. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-08.02** — Bidding. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-08.03** — Single charge и reward. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-08.04** — Player exit. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **WORLD-09 · P3 · ЧАСТЬ.** Abiphone: сортировка и contacts directory в `AbiphoneView` содержат пустые TODO; Walter имеет непроверенные требования. **Готово:** кнопки действуют, контакты открываются по настоящим условиям, звонки ведут в рабочие функции.

- [ ] TODO **WORLD-09.01** — Contact sorting. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-09.02** — Contacts directory. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-09.03** — Walter requirements. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-09.04** — Каждый contact call отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **WORLD-10 · P3 · ЧАСТЬ.** Chocolate Factory / Hoppity: Rabbit Hitman и фильтр Rabbit Locations пока отвечают Coming Soon. **Готово:** реализованы заявленные кнопки и их сохранение. Основной factory-код уже существует; приоритет ниже боевой/ресурсной прогрессии.

- [ ] TODO **WORLD-10.01** — Rabbit Hitman. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-10.02** — Rabbit Locations filter. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-10.03** — Factory settings save. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **WORLD-11 · P2 · СВЕРКА.** Park/Jerry/Hub races и мини-задания: Gustave, fire trial, Viking, музыкальные/стрелковые испытания, chicken race и gifts. **Готово:** реальные условия и награды каждой доступной активности проверены; автоматическая выдача за клик не заменяет выполнение.

- [ ] TODO **WORLD-11.01** — Gustave race. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-11.02** — Fire Trial. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-11.03** — Viking. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-11.04** — Melody. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-11.05** — Target practice. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-11.06** — Chicken race. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-11.07** — Gifts. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **WORLD-12 · P2 · ЧАСТЬ.** Поведение отдельных mobs. Например, `MobSneakyCreeper` прямо содержит TODO про explosion goal. **Готово:** конкретные специальные атаки работают, а не ограничиваются стандартным преследованием.

- [ ] TODO **WORLD-12.01** — Sneaky Creeper explosion. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-12.02** — Каждая другая специальная mob attack отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

## 13. Базар и аукцион как часть основной игры

- [ ] **MARKET-01 · P1 · ЧАСТЬ.** Расширить совместимость импортируемых предметов. Сейчас неизвестные ExtraAttributes, звёзды, часть gems, skins, held items/candy питомцев и неизвестные чары приводят к пропуску целого лота. **Готово:** поддерживаемое улучшение сначала существует в игре и точно переносится, затем соответствующий лот разрешается к покупке; свойства не теряются.

- [ ] TODO **MARKET-01.01** — Stars import. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-01.02** — Gems import. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-01.03** — Skins import. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-01.04** — Held item import. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-01.05** — Candy import. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-01.06** — Каждый enchant import отдельно. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-01.07** — Unknown attributes без потери данных. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **MARKET-02 · P1 · СВЕРКА.** Проверить в клиенте instant buy/sell, частичные orders, cancel/claim, BIN, bids и продажу своего BIN: монеты, место, выход, другой остров и профиль. Изолированные транзакционные тесты уже есть. **Готово:** результаты совпадают с UI и сохраняются после рестарта.

- [ ] TODO **MARKET-02.01** — Instant buy. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-02.02** — Instant sell. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-02.03** — Partial buy order. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-02.04** — Partial sell order. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-02.05** — Cancel. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-02.06** — Claim. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-02.07** — BIN buy. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-02.08** — Bids. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-02.09** — Own BIN sale. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-02.10** — Profile isolation. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-02.11** — Restart persistence. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **MARKET-03 · P2 · ЧАСТЬ.** Приблизить меню, фильтры и применимые лимиты/fees к оригиналу. Существующий solo UI обеспечивает операции, но не является полной копией всех экранов Hypixel. **Готово:** доступные операции, условия и подсказки понятны и соответствуют выбранным правилам.

- [ ] TODO **MARKET-03.01** — Bazaar categories filters. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-03.02** — Auction sorting filters. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-03.03** — Bazaar fees. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-03.04** — Auction fees limits. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MARKET-03.05** — Confirmation price. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

## 14. Сквозные игровые проверки перед отметкой «готово»

- [x] DONE **QA-01 · P0.** Инвентарь: shift/drag/double/hotbar/offhand/cursor, закрытие GUI, teleport/disconnect, заполненные backpacks/sacks/storage. Проверять сохранность конкретных экземпляров и улучшений. Все QA-01.01–11 подтверждены тестами Minestom. 17.12 повторно выполнены FullStorageTest (30/30) и GuiItemLifecycleTest (9/9). Клиент Minecraft отдельно проверяется в QA-05.

- [x] DONE **QA-01.01** — Shift click. FullStorageTest: обмен уникального улучшенного предмета между инвентарём и хранилищем, обе кнопки, сериализация и сохранность меню. 30/30 тестов класса прошли 17.12.
- [x] DONE **QA-01.02** — Drag. FullStorageTest: распределение между редактируемыми слотами GUI и инвентарём, левое/правое распределение, остаток на курсоре и защита неподдерживаемых предметов. 30/30 тестов класса прошли 17.12.
- [x] DONE **QA-01.03** — Double click. FullStorageTest: сбор одинаковых предметов с сохранением уникальных и улучшенных экземпляров; декорация меню не собирается. 30/30 тестов класса прошли 17.12.
- [x] DONE **QA-01.04** — Hotbar. FullStorageTest: быстрый обмен сохраняет экземпляры, меню и курсор; кнопки GUI не запускаются от swap. 30/30 тестов класса прошли 17.12.
- [x] DONE **QA-01.05** — Offhand. FullStorageTest: обмен с offhand и drag в offhand не переносят предметы и сохраняют исходные слоты. 30/30 тестов класса прошли 17.12.
- [x] DONE **QA-01.06** — Cursor GUI close. GuiItemLifecycleTest: закрытие/замена GUI и vanilla crafting возвращает курсор и входные предметы ровно один раз, сохраняя улучшения; 9/9 тестов прошли 17.12.
- [x] DONE **QA-01.07** — Teleport GUI. GuiItemLifecycleTest: перенос закрывает меню и сохраняет предметы курсора, сетки и vanilla crafting; 9/9 тестов прошли 17.12.
- [x] DONE **QA-01.08** — Disconnect GUI. GuiItemLifecycleTest: выход сохраняет предметы курсора/GUI до снимка профиля; 9/9 тестов прошли 17.12.
- [x] DONE **QA-01.09** — Full backpacks. Изменены GUIStorage.java, GUISack.java, GUISackOfSacks.java, FullStorageTest.java и ProfileWipeCoverageTest.java. Small Backpack 9/9 сохраняет исходные предметы после переполнения и сериализации. Предмет на курсоре не перезаписывается. В Minestom прошли 10/10 тестов FullStorageTest, общая сборка прошла. Коммит fb065c1d4.
- [x] DONE **QA-01.10** — Full sacks. Изменены GUIStorage.java, GUISack.java, GUISackOfSacks.java, FullStorageTest.java и ProfileWipeCoverageTest.java. Small Mining Sack при 3/3 и предельном количестве угля сохраняет остаток. Проверены частично заполненный инвентарь, правая кнопка и уникальный предмет. В Minestom прошли 10/10 тестов FullStorageTest, общая сборка прошла. Коммит fb065c1d4.
- [x] DONE **QA-01.11** — Full storage. Изменены GUIStorage.java, GUISack.java, GUISackOfSacks.java, FullStorageTest.java и ProfileWipeCoverageTest.java. Полная страница 45/45 сохраняет UUID предмета и recombobulated после переключения страниц и сериализации. В Minestom прошли 10/10 тестов FullStorageTest, общая сборка прошла. Коммит fb065c1d4.

- [x] DONE **QA-02 · P0.** Одновременные и повторные подтверждения проверены для покупок, crafting, наград, миньонов, питомцев и переключения профилей. Проверки включают повторное действие, гонки параллельных действий и закрытие меню.

- [x] DONE **QA-02.01** — Repeated purchase. Файлы: SoloMarket.java, SoloMarketTransactionsTest.java. Проверка: повтор покупки одного BIN отклонён, улучшения сохранены. Дополнительно изменены SoloMarketView.java и SoloMarketTransactionsTest.java. Одновременные подтверждения, закрытие, отмена и возврат из истории не дублируют покупку. Отдельное подтверждение новой покупки с той же ценой работает. Сборка прошла, 48 проверок прошли, одна пропущена без SOLO_MARKET_LIVE_FIXTURE. Коммит 355bf2ce3. Commit: 414fc6044.
- [x] DONE **QA-02.02** — Repeated crafting. Файлы: CraftingGridModel.java, GUICrafting.java, ActionPlayerInteractWithCrafting.java, ActionPlayerCloseVanillaCrafting.java, CraftAndClaimConfirmationTest.java. Проверка: 9/9 и CraftingFailureTest 3/3, повторные и одновременные действия в двух сетках, включая закрытие, списывают ингредиенты один раз. Commit: f1ed0954f.
- [x] DONE **QA-02.03** — Repeated claim. Файлы: ClaimRewardView.java, CraftAndClaimConfirmationTest.java, GUIExperimentOver.java, ExperimentClaimConfirmationTest.java, GUIBazaarOrderCompletedOptions.java, SoloMarketTransactionsTest.java. Проверка: `:type.skyblockgeneric:test --tests 'net.swofty.type.skyblockgeneric.gui.inventories.experiments.ExperimentClaimConfirmationTest' --tests 'net.swofty.type.skyblockgeneric.gui.inventories.CraftAndClaimConfirmationTest' -x :type.skyblockgeneric:profileCreationTest -x :type.skyblockgeneric:itemPresentationTest --offline` — 2/2 и 9/9. `:type.skyblockgeneric:soloMarketTest -x :type.skyblockgeneric:profileCreationTest -x :type.skyblockgeneric:itemPresentationTest --offline` — 34/34 SoloMarketTransactionsTest и 15/15 SoloMarketTest. Повторный/одновременный клик в Bazaar выдаёт предмет один раз; результат Experimentation сохраняется при закрытии и XP начисляется один раз при повторном или конкурентном claim.
- [x] DONE **QA-02.04** — Repeated minion pickup. Файлы: GUIMinion.java, IslandMinionData.java, MinionWorkCycleTest.java. Проверка: повторное и одновременное снятие через GUI возвращает миньона, ресурс и расширитель один раз. Commit: 60da293dd.
- [x] DONE **QA-02.05** — Repeated pet pickup. Файлы: GUIPets.java, DatapointPetData.java, PetSelectionTest.java. Проверка: двойной клик по слоту и две одновременные выдачи не дублируют питомца и не забирают соседа. Commit: ae54461ea.
- [x] DONE **QA-02.06** — Repeated profile switch. Файлы: ProfileSwitcher.java, ProfileCreationPersistenceTest.java. Проверка: во время сохранения повтор отклонён, сразу после завершения следующий переход разрешён, при ошибке загрузки восстановлен исходный профиль. Commit: 73109788a.

- [ ] **QA-03 · P1.** Каждая локация: вход, требования, spawn, launch pads, смерть/void, рабочие регионы, добыча/мобы/NPC, выход и сохранение. Имя региона в enum без области и событий не является готовой локацией.

- [ ] TODO **QA-03.01** — Каждая локация отдельно: вход, смерть, NPC, добыча и выход. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **QA-04 · P1.** Полный маршрут без `/give`, `/spawnboss`, Centauri и административных coins: добыча → crafting → улучшение → бой → unlock следующего этапа. Для недоступного источника предмета явно указать зависимость; Bazaar/AH не должны маскировать отсутствие основного контента.

- [ ] TODO **QA-04.01** — Early progression. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-04.02** — Mining progression. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-04.03** — Combat Slayer progression. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-04.04** — Dungeon progression. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-04.05** — Required item sources. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **QA-05 · P1.** Minecraft 26.3 с текущим набором модов: GUI, удочка, shortbows, equipment, взаимодействия, переносы и отказ от ресурс-пака. Проходящие Java-тесты совместимость конкретного клиента не доказывают.

- [ ] TODO **QA-05.01** — 26.3 GUI. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-05.02** — 26.3 fishing. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-05.03** — 26.3 shortbows. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-05.04** — 26.3 equipment. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-05.05** — 26.3 transfer. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-05.06** — No resource pack login. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **QA-06 · P1.** Живые логи и производительность во время боя, больших деревьев, minions, загрузки миров и обновления рынка. В прошлой проверке запуска были временные service/ping warnings; отсутствие проблем под нагрузкой ещё не доказано.

- [ ] TODO **QA-06.01** — Combat TPS. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-06.02** — Large tree TPS. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-06.03** — Minion TPS. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-06.04** — World IO TPS. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-06.05** — Market refresh TPS. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-06.06** — Service ping warnings. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

## Журнал выполнения

- PLAN-00: файл создан до новых изменений кода; 111 родительских задач и 776 подзадач внесены, включая отдельные списки 181 pet ability и 18 незавершённых minion types. Проверка: число пунктов подтверждено чтением файла. Checkpoints: 2df9c2f2a, 7c7e00ff5.
- BASE-02.01.01: запись/чтение структурированных Redis-значений и числовых world metadata. Red: document.getInteger(version) падал на строке; после исправления полный модульный прогон зелёный (131 тест, 1 skip). В fake Redis lifecycle-теста добавлены HKEYS/HMGET; Minestom тест перестал обращаться к реальному Redis. Checkpoint: ae23a0d65.
- Следующий пункт: BASE-02.01.02. Ревью выявило старые неверсированные Map/List; без миграционного теста эти данные нельзя считать совместимыми.
- BASE-02.01.02: до исправления добавлены тесты старого minion/furniture Map/List и литерального brace-текста из `getDocument()`; один регрессионный сценарий падал при разборе документа. Текст разбирается как legacy только для известных structured-полей; вложенные строки и числа восстановлены, повреждённый mithril boolean отклоняется вместо тихого `false`. Серверный lifecycle проверяет round trip minion через Redis/Polar. Общий прогон: 135 tests, 0 failures, 0 errors, 1 skipped. Commit `8f65b21a1`.

- 14.12 · BASE-02.03 · Контрольная точка: после --rerun-tasks --offline задачи :type.skyblockgeneric:profileCreationTest, :type.skyblockgeneric:test и :loader:shadowJar завершились BUILD SUCCESSFUL. Свежие XML-отчёты: 144 SkyBlock-теста, 0 failures/errors, 1 skipped; профиль — 7/7. После перезапуска Docker Desktop все 15 hypixelcore_* серверов, прокси, Redis и MongoDB были Up/healthy; 15/15 игровых серверов сообщили о старте и регистрации у прокси. В Prism отключён временный override памяти; клиент подтвердил штатный -Xmx4096m (параметр 2048 MiB оставлен только как неактивное значение). Новая сборка не развёртывалась: в рабочем дереве 369 ранее существовавших изменённых файлов, SHA256 собранного loader/build/libs/HypixelCore.jar — a52b150d377f7ac055d4456c01cb0570cf749bff99cee97a4a0b2bff70f2f763, установленного DockerFiles/jars/HypixelCore.jar — 34f1056120b1a53ab8f155ed56ee24dc8127be219074045a39025e3bf5525295. Подтверждение создания профиля и последующие клиентские сценарии остаются открытыми; BASE-02.03 не отмечен выполненным.

- 14.12 · BASE-02.03 · [x] DONE — вход на остров. Два снимка JVM показали остановку Ms-TickScheduler в ActionPlayerTeleport.java на join() из PlayerSpawnEvent. После загрузки острова клиент ждал чанки 30 секунд, команды не обрабатывались. В type.island/.../events/traditional/ActionPlayerTeleport.java убрано блокирующее ожидание. В type.skyblockgeneric/.../user/island/IslandLifecycleTest.java новый тест сначала воспроизвёл TimeoutException, затем проверил возврат из обработчика до загрузки, защиту мира и перенос после setInstance. Коммит 25cf660a6. Gradle islandLifecycleTest 11/11, profileCreationTest 7/7, весь SkyBlock 145 тестов, 0 ошибок, 1 пропуск, loader:shadowJar собран. В установленном JAR заменён только этот обработчик, проверено сравнение всех 38 165 записей. Обновлены hypixelcore_island, DockerFiles/jars/HypixelCore.jar и game_server_prepared. SHA256 7fe9a8e688d5cb18d2c29d796084ec7588c2d664bf10c0d442ea98c1c6d5cf21. Копии Redis, Mongo, JAR и снимки потока в .gradle/island-spawn-20261214/. На Minecraft 26.3 после перехода из лобби на mini3E загрузились блоки и задание Break a log, /calendar открыл Calendar and Events. Основная проверка второго профиля продолжается.

- 14.12 · BASE-02.03 · [x] DONE — Minecraft 26.3, -Xmx4096m, qwe (localhost). В Profile Management уже были два Classic с именем Celery. Через свободный третий слот создан Raspberry в режиме Classic. В 03:28:43 по Саратову клиент подтвердил выбор нового UUID и успешное переключение. Сервер выполнил CREATE, LOAD, INITIALIZE со стартовым сундуком и миньоном. В Redis добавился ровно один профиль с отдельным island_uuid, без монет, Bits и питомцев. Снимки before-classic.json и after-classic.json в .gradle/island-spawn-20261214/ подтвердили сохранность балансов, инвентарей, питомцев и выполненных заданий двух прежних профилей. Проверена установленная версия 25cf660a6 с успешной сборкой и 7/7 profileCreationTest, 11/11 islandLifecycleTest. В этом шаге изменён только SKYBLOCK_PROGRESS.md.

- 14.12 · BASE-02.04 · 99c6fbf18 — при переходе Raspberry → Celery у клиента оставалось уже завершённое задание Break a log. В SkyBlockDomain.java удаление полосы теперь передаётся подключённому игроку. ProfileCreationPersistenceTest.java проверяет пары AddAction и RemoveAction с одинаковым UUID. До исправления тест падал, затем profileCreationTest 7/7, islandLifecycleTest 11/11, весь SkyBlock 145 тестов, 0 ошибок, 1 пропуск, loader:shadowJar собран. На острове заменён только SkyBlockDomain.class, mini3N стартовал за 7 секунд. Проверенные копии JAR, Mongo и Redis в .gradle/profile-objective-20261214/. Отдельно проверяется выдача первой миссии после смены активного профиля.

- 14.12 · BASE-02.04 · 917366d2e — первый PlayerSpawnEvent не происходил при смене профиля в том же процессе. SkyBlockDataHandler.java выдаёт отсутствующее задание после привязки данных игрока. MissionBreakLog.java сохраняет обработку добычи и больше не запускает задание вторично. ProfileCreationPersistenceTest.java воспроизвёл отсутствие break_log, затем подтвердил выдачу при входе, смене и создании, сохранение завершения и переход к craft_workbench. Профили 7/7, острова 11/11, общий результат 145 тестов, 0 ошибок, один пропуск, loader:shadowJar собран. Три скомпилированных класса установлены на остров, mini3O стартовал за 7,1 с. Логи в .gradle/profile-load-20261214/.

- 14.12 · BASE-02.04 · 7ae507581 — при входе с Flying Fish расчёт скорости в PlayerStatistics прерывался с ConcurrentModificationException. В ProfileCreationPersistenceTest.java это воспроизвели восемь одновременных запросов одного питомца. DatapointPetData.java теперь хранит общий кэш способностей в ConcurrentHashMap. Все восемь запросов получили один список. Gradle выполнил 146 тестов, 0 ошибок, 1 пропуск, профиль 8/8, остров 11/11, loader:shadowJar собран. mini3F запущен за 7 с, повторный вход с тем же питомцем в 03:52 прошёл без исключения. Копии данных и журнал в .gradle/profile-pet-20261214/.

- 14.12 · BASE-02.04–05 · [x] DONE — в Minecraft 26.3 выполнено Celery → Raspberry → Celery. На Raspberry остались дерево, нулевой кошелёк и Break a log, слоты пусты, Flying Fish исчез. При возврате видны прежний верстак, вещи и Flying Fish, завершённое задание исчезло. В 03:48 выполнен штатный выход, в 03:51 сервер зарегистрировался как mini3F после перезапуска. Вход через qwe в 03:52 восстановил Celery. Снимки after-log-reload.json и after-jvm-celery.json в .gradle/island-spawn-20261214/ совпали по выбранному профилю, UUID островов, деньгам, Bits, хешам инвентаря, питомцам и миссиям. При повторной смене на Raspberry интерфейс Booster Cookie показал Bits Purse 0, что совпадает с Redis. При отсутствии строки Bits в табло нижняя панель модифицированного клиента сохраняет старое число 3 707 125. Файлы клиента не менялись. В этом шаге обновлён SKYBLOCK_PROGRESS.md.

- 14.12 · BASE-02.06, BASE-04, BASE-06, PET-03, MIN-01, QA-02.04–06. Сохранены копии MongoDB и Redis. До исправления повтор God Potion давал 61 запись вместо 31, callback смены профиля возвращал REFUSED. После исправления profileCreationTest прошёл 10/10. В отдельных наборах прошли 12 проверок требований, 15 проверок питомцев и 26 проверок миньонов. Сборка :loader:shadowJar прошла, временный Garden mini17S запустился за 14,892 с, зарегистрирован у прокси и остановлен. Полная проверка в клиенте остаётся открытой.
- 14.12 · Общие файлы BASE-04 — ActionItemAbilityBlockLeftUse.java, ActionItemAbilityBlockRightUse.java, ActionItemAbilityLeftUse.java, ActionItemAbilityRightUse.java, ActionUseShortBow.java, RegisteredPassiveAbility.java, LoreText.java и PlayerStatistics.java. Общие файлы MIN-01 — MinionAction.java, MinionHandler.java и IslandMinionData.java. Боевая модель использует параметры местного MobMinionZombie. Баланс дополнительных ресурсов пока не подтверждён.
- 14.12 · BASE-07. Проверены также GUIBazaarItemSet.java, GUIBazaarOrderCompletedOptions.java, GUIBazaarOrderOptions.java, GUIBazaarOrders.java, GUISpecialBazaar.java, AuctionViewSelfBIN.java, AuctionViewSelfNormal.java, AuctionViewThirdBin.java и AuctionViewThirdNormal.java. Общие ограничения действуют при возврате к старому меню и обработке отложенного ответа.
- 15.12 · MIN-06.03, QA-01.09–11 и QA-02.01. Общий запуск SkyBlock, Garden, Island, Hub и :loader:shadowJar завершён успешно. Прошли 258 тестов, один пропущен. Отдельный запуск Garden после исправления отсутствующего шаблона прошёл, 10/10. Логи сохранены в .gradle/skyblock-checks-1214/combined2.log и seed-green.log.
- 15.12 · BASE-02.06 и MIN-02. На Celery проверены две загрузки Garden mini2F и два возврата на остров. Резервные копии до проверки, контрольные суммы, combined3.log и лог mini17E лежат в .gradle/skyblock-checks-1214. В общем прогоне 277 тестов прошли, один SoloMarketCatalogTest пропущен. Сборка :loader:shadowJar прошла. Временный остров запустился за 10,954 с и остановлен. Рабочий остров во время этой проверки не обновлялся.
- 17.12 · QA-01.01–08 — подтверждены тестами FullStorageTest 30/30 и GuiItemLifecycleTest 9/9. Первая команда полного test task обнаружила недоступный Redis в profileCreationTest; целевые тесты повторены с исключением только Redis-зависимого profileCreationTest и завершились BUILD SUCCESSFUL. Проверка клиентской совместимости остаётся в QA-05.
- 27.12 · BASE-01, BUILD-01–06, PET-01.65. Тестовые заглушки в `ProfileCreationPersistenceTest.java`, `MinionOfflineTest.java`, `MinionWorkCycleTest.java` теперь перехватывают бинарный `hget`; исправлены пять падений без Redis. `:type.skyblockgeneric:test :loader:shadowJar --offline` прошли: 967 тестов успешно, один `SoloMarketCatalogTest` пропущен (нужен `SOLO_MARKET_LIVE_FIXTURE`). Клиентский маршрут Classic и вход через Maxwell не проверялись. Правки остались в рабочей копии отдельно от предыдущих коммитов.
- 27.12 · BUILD-07.01. При снятии Ender Necklace меню возвращало его в активную ячейку, но Defense не снимался (40 вместо 30). Носимые предметы теперь не дают бонусы из активной ячейки. `:type.skyblockgeneric:test :loader:shadowJar --offline`: 968 успешно, один пропуск. Клиентский прогон BUILD-07 остаётся открытым.
- 27.12 · BUILD-07.03. Тесты до исправления показали потерю шлема из первого набора при переключении и ошибочный перенос Ender Necklace в слот шлема. После исправления `:type.skyblockgeneric:test :loader:shadowJar --offline`: 971 успешно, один пропуск (`SOLO_MARKET_LIVE_FIXTURE`). Loadouts и клиентский прогон не проверялись.
- 27.12 · BUILD-07.04. Тест до исправления показал, что Loadout надевал предмет без переключения активного слота Wardrobe. Теперь переключение переносит оригиналы, а Loadout хранит ссылку на набор, не копии. `:type.skyblockgeneric:test :loader:shadowJar --offline`: 972 успешно, один пропуск (`SOLO_MARKET_LIVE_FIXTURE`). Docker: Velocity ответил на статус Minecraft на `localhost:25565`, Hub запустился и зарегистрировался. Новая сборка в работающий Docker-стенд не развёртывалась.
- 27.12 · BUILD-07.04. Тест Equipment Sets до исправления подтвердил, что надетое ожерелье осталось и в исходном наборе. Теперь оригинал переносится, а при смене возвращается в исходный набор; снятие через профиль разрывает активную связь и не восстанавливает предмет из сохранённого снимка. Снимки без ссылки не надеваются, такой выбор нужно задать заново. `:type.skyblockgeneric:test :loader:shadowJar --offline`: 974 успешно, один пропуск (`SOLO_MARKET_LIVE_FIXTURE`). Docker-стенд не менялся.
- 27.12 · BUILD-07.02. Тест с требованием на тестовых Wise Dragon Boots до исправления показал 60 маны вместо 90. После исправления Wise Blood не срабатывает на 3/4, даёт 60 маны на 4/4 и исчезает при снятии предмета. Проверены аргументы лора и ступени Snorkeling в расчёте характеристик. `:type.skyblockgeneric:test :loader:shadowJar --offline`: 976 успешно, один пропуск (`SOLO_MARKET_LIVE_FIXTURE`). Docker Compose работает; свежий JAR на стенд не устанавливался, проверка в клиенте открыта.
- 27.12 · BUILD-07.02/04 · Запуск свежего JAR подтверждён в отдельном Docker-стенде с новыми MongoDB и Redis, без опубликованных портов и доступа к данным рабочего Compose. SHA256 внутри Hub совпал с локальной сборкой: `0df45d52d0f7f71da905e196b0b7601066ca5e1d2d13813942ea8feeb9b2491d`. Hub запустился за 10,992 с, получил `mini1N`, порт 20000 доступен из прокси; Velocity вернул Minecraft status. Election, Auction House, Bazaar и Item Tracker в этом стенде не запускались; их отсутствие записано в логе Hub. Логи: `.gradle/build07-runtime-20261227/`. Тестовые контейнеры и сеть удалены; 28 контейнеров рабочего Compose продолжили работу. Вход в Minecraft и переключение комплектов не проверялись, статусы оставлены `IN_PROGRESS`.
- 27.12 · BUILD-07.04 · `ProfileCreationPersistenceTest.realDomainSwitchesInventoryAndEffectsAndPersistsBothProfiles`: проверен переход A → B → A через `ProfileSwitcher` и `SkyBlockDomain`. В B нет шлема, ожерелья, активных ссылок и скидки Wise Blood. В A после загрузки вернулись те же уникальные ID, ссылки и расход 60 вместо 90 маны; копий в исходных наборах нет. Снятие Wardrobe возвращает оригинальный шлем и поднимает расход до 90. `:type.skyblockgeneric:test :loader:shadowJar --offline`: 976 успешно, один пропуск (`SOLO_MARKET_LIVE_FIXTURE`). Производственный код и данные Docker-стенда не менялись; клиентский прогон открыт.
- 27.12 · ITEM-02.01 · До исправления тест показал два попадания Implosion вместо одного при отклонении урона второй целью. После исправления оба сценария Wither Impact прошли; `:type.skyblockgeneric:test :loader:shadowJar --offline`: 978 успешно, один пропуск (`SOLO_MARKET_LIVE_FIXTURE`). Формула урона и стоимость не менялись; JAR на рабочий стенд не устанавливался.
- 27.12 · ITEM-02.02 · Добавлен запас Vitality с восстановлением 5% максимума в секунду и сбросом при применении профиля; тесты проверяют нехватку ресурса, предел восстановления и смену профиля. `:type.skyblockgeneric:test :loader:shadowJar --offline`: 980 успешно, один пропуск (`SOLO_MARKET_LIVE_FIXTURE`). Щит, возврат, клиентское отображение Vitality и перенос ресурса между серверами не подтверждены. JAR на рабочий стенд не устанавливался.
- 27.12 · ITEM-02.02–03 · Wither Shield подключён к Wither Impact. Проверены отменённый и принятый урон, частичное и полное исчерпание поглощения, возврат Vitality без лечения, сосуществование с поглощением Голема и отмена старого таймера при смене профиля. `:type.skyblockgeneric:test :loader:shadowJar --offline`: 983 успешно, один пропуск (`SOLO_MARKET_LIVE_FIXTURE`). JAR на рабочий стенд не устанавливался.
- 27.12 · ITEM-02.04 · До исправления правый клик при 299 маны активировал Wither Impact и оставлял 274. После исправления такой клик не тратит ману или Vitality и не телепортирует; успешный каст при 600 маны оставляет 300. `:type.skyblockgeneric:test :loader:shadowJar --offline`: 984 успешно, один пропуск (`SOLO_MARKET_LIVE_FIXTURE`). Рабочий Docker-стенд не менялся.
- 27.12 · ITEM-02.04 · Добавлены три свитка и их хранение на Wither Blade. Серверные тесты проверили применение на копии оружия, запрет дубликатов и неподходящих предметов, сохранение через ItemStack и профильную сериализацию, лимит стопки 1 в обоих путях отображения и проверку полного инвентаря. Подсказка предмета Hypixel подтверждает наковальню; текущая стоимость в уровнях не подтверждена. Историческая проверка Valkyrie с Shadow Warp и Wither Shield сообщала о двух эффектах от одного клика с независимыми кулдаунами; актуальный порядок и списание маны не проверены. `:type.skyblockgeneric:test :loader:shadowJar --offline`: 986 успешно, один пропуск (`SOLO_MARKET_LIVE_FIXTURE`). Рабочий Docker-стенд не менялся.
- 27.12 · ITEM-02.02/04 · До исправления Hyperion без свитков тратил 300 маны, Implosion и Shadow Warp отдельно не срабатывали, а кулдаун Wither Impact составлял 50 тиков. После правки прошли тесты активации, лора и наковальни. `:type.skyblockgeneric:test :loader:shadowJar --offline`: 990 успешно, один пропуск (`SOLO_MARKET_LIVE_FIXTURE`). Тест GUIAnvil проходил с фоновой диагностикой Item Tracker об отсутствии Redis в тестовом окружении; сетевой Item Tracker и клиент не проверялись. Формула урона не менялась, JAR на рабочий Docker-стенд не устанавливался.
- 27.12 · ITEM-02.01/04, ITEM-07.01 · Масштабирование магических взрывов Wither Blade, скидка Ultimate Wise I–V, применение и объединение книг покрыты девятью новыми сценариями. `:type.skyblockgeneric:test :loader:shadowJar --offline`: 999 успешно, один пропуск (`SOLO_MARKET_LIVE_FIXTURE`). Клиентская сверка и источники выдачи книг на локальном сервере не закрыты. JAR на рабочий Docker-стенд не устанавливался.
- 27.12 · DUNG-06.01 · До исправления модель начинала с 100 Skill, требовала 100% секретов даже на Floor I и начисляла пять лишних Bonus за все секреты. `:dungeons:test`: 28/28 после исправления Skill, Exploration, Speed и Bonus. Отдельно пройден ранее пропущенный `SoloMarketCatalogTest` со снимком из `.gradle/solo-market`: 676 продуктов, 46 104 лота, 13 226 поддерживаемых BIN из 43 387. Проверка импорта и отрисовки не подтверждает продажу Ultimate Wise; рабочий Docker-стенд не менялся.
- 27.12 · DUNG-06.02, ITEM-03.04 · Проверены модель рангов и сундуков Catacombs (66/66 тестов модуля, включая 38 новых) и Tempest Hurricane (13 адресных тестов). Вознаграждение Catacombs в игровом забеге и пограничные правила Hurricane на сервере Hypixel не подтверждены.
- 27.12 · ITEM-07.06 · Обновлён Drain, десять тестов прошли. Совместный `:dungeons:test :type.skyblockgeneric:test :loader:shadowJar --offline` с локальным `SOLO_MARKET_LIVE_FIXTURE`: 1 089 успешных тестов, 0 падений и пропусков; JAR собран. Рабочий Docker-стенд не менялся, клиентские проверки открыты.
- 27.12 · DUNG-01.01–02, ITEM-03.05, ITEM-07.05 · `:dungeons:test :type.dungeonhub:test :type.skyblockgeneric:test :loader:shadowJar --offline` с `SOLO_MARKET_LIVE_FIXTURE`: 1 115 тестов прошли, 0 падений и пропусков; `HypixelCore.jar` собран. В рабочем Docker только просмотрен разовый снимок потребления памяти; это не замер под нагрузкой и не подтверждение экономии. JAR и настройки контейнеров не менялись на стенде.
- 27.12 · DUNG-01.03, ITEM-07.05 · До исправления воспроизведены зависание генератора и ошибка привязки encounters к клеткам. 84 теста Dungeons и три Dungeon Hub прошли. Наковальня Rejuvenate прошла пять адресных тестов после исправления смешанных книг. В Docker-вольюме и образе не найдены шаблоны комнат Catacombs; рабочий стенд не менялся.
- 27.12 · DUNG-01.03, ITEM-03.06, ITEM-07.05 · Финальный `:dungeons:test :type.dungeonhub:test :type.skyblockgeneric:test :loader:shadowJar --offline` с `SOLO_MARKET_LIVE_FIXTURE`: 1 126 тестов прошли, 0 падений и пропусков. В том числе три новых теста колчана и пять тестов наковальни Rejuvenate. `HypixelCore.jar` собран, в рабочем Docker не развёрнут; проверки игрового клиента остаются открытыми.
- 27.12 · ITEM-03.06 · Проверены диалоги Jax и ограничения Target Practice. Совместный `:dungeons:test :type.hub:test :type.dungeonhub:test :type.skyblockgeneric:test :loader:shadowJar --offline` с `SOLO_MARKET_LIVE_FIXTURE`: 1 144 теста, 0 падений и пропусков, включая 18 тестов Hub. `HypixelCore.jar` собран, рабочий Docker-стенд не менялся.
- 27.12 · ITEM-03.01, ITEM-03.06 · Проверены Juju и фильтр колчана. Совместный `:dungeons:test :type.hub:test :type.dungeonhub:test :type.skyblockgeneric:test :loader:shadowJar --offline` с `SOLO_MARKET_LIVE_FIXTURE`: 1 157 тестов, 0 падений и пропусков, включая 161 тест предметов. `HypixelCore.jar` собран; в рабочий Docker не установлен.
- 27.12 · ITEM-03.03 · До исправления боковая стрела Runaan наносила 157,5 вместо 63. После исправления оба сценария залпа прошли. Совместный `:dungeons:test :type.hub:test :type.dungeonhub:test :type.skyblockgeneric:test :loader:shadowJar --offline` с `SOLO_MARKET_LIVE_FIXTURE`: 1 159 тестов, 0 падений и пропусков, включая 163 теста предметов. `HypixelCore.jar` собран, рабочий Docker-стенд не менялся.
- 27.12 · ITEM-03.02 · Terminator: до исправления новый залп проходил на 7-м тике при 40 Attack Speed и три попадания не включали Salvation. После исправления проверены залп на 8-м тике, условия Slayer и Soulflow, гарантированный крит луча по пяти целям, стена, независимый кулдаун и изоляция заряда между профилями. Совместный `:dungeons:test :type.hub:test :type.dungeonhub:test :type.skyblockgeneric:test :loader:shadowJar --offline` с `SOLO_MARKET_LIVE_FIXTURE`: 1 165 тестов, 0 падений и пропусков, включая 169 тестов предметов. `HypixelCore.jar` собран, рабочий Docker-стенд не менялся.
