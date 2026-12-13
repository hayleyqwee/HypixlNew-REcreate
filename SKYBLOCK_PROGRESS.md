# SkyBlock — главный файл прогресса

Обновлено: 14 декабря 2026. Ветка: codex/skyblock-plan-20261212. Сохранены все 111 исходных задач и критерии docs/SKYBLOCK_MISSING_GAMEPLAY_RU.md. История проверок и установки: docs/SKYBLOCK_PROGRESS_2026-12-12_RU.md. Наличие кода, модели или карты не означает завершённое прохождение. Ускорения XP / Slayer / редкого дропа ×10 сохраняются.

Статусы: [ ] TODO, [~] IN_PROGRESS, [x] DONE, [!] BLOCKED. TODO означает отсутствие полного подтверждения, даже если реализация частично существует.

## Текущая очередь

- [x] DONE PLAN-00 — создать этот файл до новых правок реализации. Файлы: SKYBLOCK_PROGRESS.md. Проверка: 111 исходных задач перенесены, крупные модули разбиты ниже. Commits: 2df9c2f2a, 7c7e00ff5.
- [x] DONE BASE-02.01.01 — сериализация и типизированное чтение метаданных, включая Polar bytes и world timestamps. Commit: ae23a0d65. Проверка: полный type.skyblockgeneric test — BUILD SUCCESSFUL; всего 131 тест, 130 passed, 1 skipped. Minestom lifecycle 7/7, IslandDatabase 4/4. Файлы указаны в строке задачи ниже.
- [x] DONE BASE-02.01.02 — чтение старых Map/List через Java-формат; `getDocument()` не принимает произвольный текст в фигурных скобках за JSON. Файлы: `IslandDatabase.java`, `IslandDatabaseTest.java`, `IslandLifecycleTest.java`. Проверка: красный тест показывал, что `{literal= text, with commas}` ломает чтение общего документа; полный `:type.skyblockgeneric:test --offline` — BUILD SUCCESSFUL, 135 тестов, 0 failures, 0 errors, 1 skipped. Добавлен Minestom цикл старого minion Map → сохранение → перезагрузка с infusion и накоплениями. Commit `8f65b21a1`.
- [x] DONE BASE-02.02 — загрузка/прибытие/выгрузка согласованы. Файлы: SkyBlockIsland.java, IslandLifecycleTest.java. Lifecycle 10/10, сборка и отдельный запуск JAR с регистрацией у прокси подтверждены. Commit: 2f1d4564a. Проверка в клиенте остаётся в BASE-02.
- [x] DONE BASE-02.03 — создание профиля в клиенте 26.3. Подробности в журнале.
- [~] IN_PROGRESS BASE-02.04–06 — Серверный цикл создания/переключения подтверждён настоящим SkyBlockDomain (c2c779d82); исправлено пустое меню рецептов (4065b19e1). Питомцы/миссии: 8581bbd33. Настоящий Redis между JVM: cbed4e15a, 05146305f. Garden: обработка ошибок, общая загрузка, защита прибытия, изоляция блоков (d70dd3be4, e1baa15e5, 60df9cdcd, a3514a8b5). 14.12 принудительно повторены :type.skyblockgeneric:profileCreationTest, :type.skyblockgeneric:test и :loader:shadowJar: BUILD SUCCESSFUL; SkyBlock — 144 теста, 0 ошибок/падений, 1 пропуск, создание профиля — 7/7. Все 15 постоянных игровых серверов и прокси, Redis и MongoDB восстановлены; все 15 серверов стартовали и зарегистрировались у прокси. Ограничение памяти Prism возвращено к штатному режиму, клиент запущен с -Xmx4096m. Вход через qwe (localhost) на остров исправлен и проверен в клиенте, коммит 25cf660a6. Создание Classic в клиенте подтверждено. Далее BASE-02.04 — переключение с проверкой активного питомца, вещей и заданий.
- Тестовые контейнеры после старта подтвердили регистрацию Redis в логах `hypixelcore_island`; для этого создана резервная копия сгенерированного конфигурационного файла перед согласованием docker endpoints. Клиентская проверка не заменена интеграционным тестом.

## Обязательный цикл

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

- [ ] **BASE-01 · P0 · СВЕРКА.** Пройти новый Classic-профиль без команд администратора: остров → Hub → первые коллекции, крафт и броня → доступ к следующим островам. Проверить каждый обязательный NPC и отсутствие тупиков. Основа: `mission/`, `collection/`, `warps/`, модули островов. **Готово:** весь стартовый маршрут воспроизводится на новом профиле и сохраняется после выхода.

- [ ] TODO **BASE-01.01** — Стартовый сундук и первый миньон. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-01.02** — Jerry и первый переход в Hub. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-01.03** — Первые коллекции и крафт. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-01.04** — Стартовая броня и следующий остров. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **BASE-02 · P0 · СВЕРКА.** Повторить создание, переключение двух профилей, смену островов, выход и рестарт в настоящем клиенте. Автотесты исправленных профилей уже есть. **Готово:** монеты, вещи, питомцы, задания, остров и Garden не смешиваются и не откатываются.

- [~] IN_PROGRESS **BASE-02.01** — Сохранение структурированных метаданных и обратное чтение острова.
- [x] DONE **BASE-02.01.01** — Версионированные JSON Map/List, Polar bytes отдельно, числа version / lastSaved / позиции читаются типами. Файлы: type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/data/monogdb/IslandDatabase.java; тесты IslandDatabaseTest.java, IslandLifecycleTest.java (type.skyblockgeneric/src/test). Проверка: type.skyblockgeneric:test — 131 тест, 0 failures, 0 errors, 1 skipped; выделенные IslandDatabase 4/4 и Minestom lifecycle 7/7; BUILD SUCCESSFUL за 1 минуту. Checkpoint: ae23a0d65.
- [x] DONE **BASE-02.01.02** — Безопасное чтение старых Map/List. Файлы: IslandDatabase.java, IslandDatabaseTest.java, IslandLifecycleTest.java. Полный test: 135 tests, 0 failures/errors, 1 skipped. Commit: 8f65b21a1.
- [x] DONE **BASE-02.02** — Общая загрузка и защита прибытия/выгрузки. Файлы: SkyBlockIsland.java, IslandLifecycleTest.java. Проверка: lifecycle 10/10; loader:shadowJar BUILD SUCCESSFUL 13.12; свежий JAR в отдельном Docker: Started server, Received server name mini15A; остановлен docker stop. Shutdown: Redis Socket is closed. Клиентское прохождение ещё не подтверждено. Commit: 2f1d4564a.
- [x] DONE **BASE-02.03** — Создание двух независимых профилей. Исправлены общая ссылка shopping_data и утечка временного coop link при отказе записи. Файлы: PlayerShopDataSerializer.java, GUIProfileCreate.java, ProfileCreationPersistenceTest.java. Commits: 86bf0754b, 613076d87. Три теста создания, включая реальный обработчик кнопки при отказе flush; принудительный повтор profileCreationTest и SkyBlock test завершился успешно: 144 теста, 0 failures/errors, 1 skipped; профиль — 7/7. loader:shadowJar собран успешно. 14.12 проверено создание дополнительного Classic на mini3E через Profile Management и вход на его отдельный остров. Исправление входа 25cf660a6, проверка 07d8d3e2e.
- [~] IN_PROGRESS **BASE-02.04** — Серверный полный switch: вещи (c2c779d82), выбранный экземпляр питомца, активные/завершённые задания, customData и прогресс A → B → A проверены. Файлы: ProfileCreationPersistenceTest.java. profileCreationTest 7/7; полный test + loader:shadowJar BUILD SUCCESSFUL; production та же, startup mini17V ранее подтверждён. Клиентская проверка сущности питомца остаётся открытой.
- [~] IN_PROGRESS **BASE-02.05** — Две отдельные JVM через временный настоящий Redis: запись и восстановление account index/выбранного профиля, двух island UUID, имён, монет 123/456, bits 4800/0 и трёх алмазов прошли (write 1/1, read 1/1). Файлы: ProfileRedisPersistenceTest.java, build.gradle.kts; отдельные opt-in задачи profileRedisWriteTest/profileRedisReadTest. Полный SkyBlock test + loader:shadowJar BUILD SUCCESSFUL. Redis остановлен; production та же (startup mini17V). Перезапуск игрового сервера с клиентским перезаходом остаётся открытым.
- [~] IN_PROGRESS **BASE-02.06** — Изоляция острова и Garden. Исправлен незавершающийся future при ошибке загрузки Garden: ошибка передаётся ожидающему switch, незавершённые поля очищаются. Файлы: SkyBlockGarden.java, GardenLifecycleTest.java, type.garden/build.gradle.kts. Тест сначала падал с TimeoutException; затем проверены два отказа, восстановление шаблона, успешная повторная загрузка и выгрузка. Полный :type.garden:test + :type.skyblockgeneric:test + :loader:shadowJar BUILD SUCCESSFUL. Свежий Garden JAR стартовал за 8.4 s, имя mini17A; контейнер остановлен. Следующий шаг: общая загрузка Garden для одновременных запросов и защита прибытия.

- [x] **BASE-03 · P0 · ИСПРАВЛЕНО.** Сбой очереди сохранения блокирует переход до подтверждённой записи. Неуспешные значения не теряются при выгрузке, повторная запись восстанавливается после возвращения хранилища. `DataWriteQueueTest` проверяет отказ, восстановление, последовательность записей и прерванное ожидание; `DataHandlerPersistenceTest` проверяет передачу ошибки вызывающему коду. Исправления установлены на игровые серверы.

Исторический DONE: DataWriteQueueTest и DataHandlerPersistenceTest; установленная сборка описана в прежнем отчёте. Повторная проверка ещё не выполнялась.

- [ ] **BASE-04 · P1 · ЧАСТЬ.** Требования предметов. В `ItemRequirementsComponent.Requirement.isMet()` проверяется только `SKILL`; остальные типы, включая уровень Catacombs, прохождение этажа и `PENDING`, возвращают `true`. **Готово:** реальные требования проверяются во всех путях использования, а описание соответствует проверке.

- [ ] TODO **BASE-04.01** — Skill requirements. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-04.02** — Slayer requirements. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-04.03** — Catacombs level requirements. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-04.04** — Dungeon completion requirements. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-04.05** — PENDING requirements. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **BASE-05 · P1 · СВЕРКА.** Доступ к островам и заданиям. Сопоставить skill-level, prerequisite-квесты, стоимость и предметы допуска; например, Rhys в текущем реестре проверяет Mining XII и сразу отправляет вниз. **Готово:** нет обходов через NPC, `/warp`, scroll, launch pad и повторный вход.

- [ ] TODO **BASE-05.01** — Доступ через warp, NPC и launch pad. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-05.02** — Все пункты Fast Travel, включая Jerry. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-05.03** — Travel scrolls. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-05.04** — Rhys: prerequisites и ресурсы. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-05.05** — Повторный вход на закрытый остров. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **BASE-06 · P1 · РИСК.** Разделение Cookie / God Potion между профилями. `InteractableRegistry.reapplyPersistentBuffs()` читает Redis-ключи по UUID аккаунта без UUID профиля. **Готово:** проверены нужная область действия, срок, повторное применение и истечение при переключении профилей; чужой профиль не получает неподтверждённый баф.

- [ ] TODO **BASE-06.01** — God Potion по профилям. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-06.02** — Cookie по профилям. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-06.03** — Bits и рецепты по профилям. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-06.04** — Истечение и восстановление эффектов. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **BASE-07 · P1 · СВЕРКА.** Ironman: проверить реальные ограничения добычи, доступа, торговли, подарков и получения вещей. Сейчас `ProfileMode` содержит Classic и Ironman. Само наличие пункта создания не доказывает реализацию всех правил режима. **Готово:** выбранный режим последовательно применяется во всех связанных системах.

- [ ] TODO **BASE-07.01** — Bazaar Ironman. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-07.02** — Auction House Ironman. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-07.03** — Торговля и подарки Ironman. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-07.04** — Допустимое получение предметов Ironman. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **BASE-08 · P2 · НЕТ.** Stranded: отдельного режима в `ProfileMode` и меню создания нет. **Готово:** если включать эту ветку оригинального SkyBlock, реализован её самостоятельный цикл острова, NPC, получения ресурсов и ограничений; до этого основной приоритет остаётся у Classic.

- [ ] TODO **BASE-08.01** — Создание Stranded. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-08.02** — NPC Stranded. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-08.03** — Стартовые ресурсы Stranded. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-08.04** — Коллекции Stranded. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BASE-08.05** — Ограничения перемещений Stranded. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

## 2. Аксессуары, Magical Power, экипировка и сборки

- [ ] **BUILD-01 · P1 · НЕТ.** Выбор и смена Thaumaturgist Power у Maxwell. `type.hub/.../gui/GUIMaxwell.java` содержит только shortcut сумки, breakdown и закрытие. **Готово:** выбранная сила сохраняется на профиле и меняет реальные характеристики по MP.

- [ ] TODO **BUILD-01.01** — Выбор и сохранение силы Maxwell. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BUILD-01.02** — Масштабирование силы от MP. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BUILD-01.03** — Применение и снятие силы. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **BUILD-02 · P1 · НЕТ.** Изучение сил через Power Stones. `PowerStoneComponent` добавляет тип и tracking, но не реализует изучение. **Готово:** расходуются нужные камни, проверяются требования, сила появляется в выборе и не изучается повторно с повторной оплатой.

- [ ] TODO **BUILD-02.01** — Расход Power Stones при изучении. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BUILD-02.02** — Требования и повторное изучение. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **BUILD-03 · P1 · НЕТ.** Tuning points и шаблоны распределения. В `GUILoadouts` есть статические MP 425, 42 points и готовые цифры бонусов; соответствующее действие не подключено. **Готово:** реальные очки зависят от MP, распределение влияет на бой и сохраняется.

- [ ] TODO **BUILD-03.01** — Количество Tuning Points от MP. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BUILD-03.02** — Распределение и сброс tuning. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BUILD-03.03** — Сохранение tuning presets. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **BUILD-04 · P1 · ЧАСТЬ.** Применение Power / Tuning в Loadouts. Деревья, одежда, питомец и equipment sets уже имеют код, а строки Power Stone / Tuning отображаются как `None` или демонстрационные значения. **Готово:** смена сборки применяет именно сохранённые силу и настройку.

- [ ] TODO **BUILD-04.01** — Сохранение power в loadout. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BUILD-04.02** — Применение tuning из loadout. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **BUILD-05 · P1 · ЧАСТЬ.** Расширение сумки у Jacobus. `NPCHandlerRegistry` для него отправляет только реплику. **Готово:** существует настоящий путь покупки слотов с расходом монет, правильной ценой, сохранением и наградами соответствующего этапа.

- [ ] TODO **BUILD-05.01** — Покупка слотов Jacobus. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BUILD-05.02** — Однократные награды Jacobus. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **BUILD-06 · P1 · СВЕРКА.** Семейства аксессуаров: засчитывать правильную ступень, исключать несовместимые дубли, верно учитывать редкость и рекомбобуляцию. В `DatapointAccessoryBag` есть выбор уникальных талисманов; нельзя объявлять всю систему отсутствующей. **Готово:** MP и пассивы совпадают с ожидаемыми для контрольных наборов.

- [ ] TODO **BUILD-06.01** — Семейства аксессуаров без дублей. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BUILD-06.02** — MP и recombobulation. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BUILD-06.03** — Пассивы уникальных аксессуаров. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **BUILD-07 · P1 · СВЕРКА.** Четыре equipment-слота, armor sets, Wardrobe и Loadouts: реальные пассивы, порядок пересчёта, требования и снятие эффектов. **Готово:** смена меню/сборки/профиля не оставляет старые бонусы и не создаёт предметы.

- [ ] TODO **BUILD-07.01** — Четыре equipment-слота. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BUILD-07.02** — Armor set bonuses. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BUILD-07.03** — Wardrobe. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **BUILD-07.04** — Loadout и снятие старых эффектов. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

## 3. Оружие, луки, броня и улучшения

- [ ] **ITEM-01 · P1 · ЧАСТЬ.** Для каждого игрового оружия связать описание с работающей способностью. В `AbilityRegistry` небольшое число обработчиков относительно каталога; у 209 записей `weapons.yml` нет явного ability/lore/update. **Готово:** для каждого настоящего оружия указаны получение, требования, урон, пассив/активная способность, mana и cooldown. Обычные и служебные предметы не получают выдуманные способности. Список кандидатов: [WEAPONS_WITHOUT_ABILITY_LORE.txt](WEAPONS_WITHOUT_ABILITY_LORE.txt).

- [ ] TODO **ITEM-01.01** — Каждый предмет WEAPONS_WITHOUT_ABILITY_LORE: отдельная способность и источник. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **ITEM-02 · P1 · ЧАСТЬ.** Wither Impact. В зарегистрированном обработчике есть телепорт и урон; заявленные там же shield/absorption и снижение урона в этом пути не применяются. **Готово:** отдельно проверены scroll-механики, щит, лечение, стоимость и масштабирование, а не только взрыв.

- [ ] TODO **ITEM-02.01** — Wither Impact teleport и damage. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-02.02** — Wither Shield absorption. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-02.03** — Wither Shield healing и reduction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-02.04** — Scrolls и mana. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **ITEM-03 · P1 · СВЕРКА.** Специальные луки: Juju, Terminator, Runaan, Hurricane, Bonemerang и прочие. Сейчас общий обработчик задаёт несколько стрел по ID, а shortbow использует фиксированный cooldown. **Готово:** проверены Attack Speed, специальные выстрелы, наведение, штрафы, расход стрел, урон и требования каждого лука. Обычная стрельба уже существует.

- [ ] TODO **ITEM-03.01** — Juju и Attack Speed. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-03.02** — Terminator Salvation. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-03.03** — Runaan homing. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-03.04** — Hurricane multishot. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-03.05** — Bonemerang return. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-03.06** — Quiver и расход стрел. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **ITEM-04 · P1 · СВЕРКА.** Магическое оружие, healing wands, orbs, summons и специальные пассивы: отдельно проверять настоящий эффект каждого доступного предмета. **Готово:** предмет действует по своему назначению, учитывает стоимость/ограничения и не остаётся только набором характеристик.

- [ ] TODO **ITEM-04.01** — Каждое магическое оружие: отдельная способность. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-04.02** — Каждая healing wand: отдельное лечение. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-04.03** — Каждый orb: отдельная зона усиления. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-04.04** — Каждый summon: отдельный призыв. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-04.05** — Каждый item passive: отдельный эффект. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **ITEM-05 · P1 · ЧАСТЬ.** Necromancy. Способности Ghoul прямо ждут soul storage/capture; полный цикл захвата, хранения и призыва душ не найден. **Готово:** соответствующие предметы получают и вызывают допустимые души, расходуют ресурс и корректно убирают призванных существ.

- [ ] TODO **ITEM-05.01** — Захват души. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-05.02** — Хранение души. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-05.03** — Призыв и стоимость. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-05.04** — Очистка summon при переходе. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **ITEM-06 · P1 · ЧАСТЬ.** Звёзды и essence-upgrades. `UpgradesComponent` хранит требования, парсер их читает; найденных потребителей для настоящего улучшения нет, Malik открывает обычный reforge. **Готово:** улучшение расходует essence/предметы, меняет звёзды и характеристики, сохраняется; отдельно учитываются применимые ограничения и Master Stars.

- [ ] TODO **ITEM-06.01** — Dungeonization и essence. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-06.02** — Обычные stars. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-06.03** — Master Stars. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-06.04** — Сохранение улучшений. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **ITEM-07 · P1 · ЧАСТЬ.** Полнота зачарований. В текущем реестре 63 типа; отсутствуют, например, Ultimate Wise, Soul Eater, One For All, Overload, Rejuvenate и Syphon. **Готово:** необходимые для доступного контента чары имеют реальные эффекты, совместимость, уровни и способы получения. Это не просьба просто дописать имена в enum.

- [ ] TODO **ITEM-07.01** — Ultimate Wise. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-07.02** — Soul Eater. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-07.03** — One For All. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-07.04** — Overload. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-07.05** — Rejuvenate. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **ITEM-07.06** — Syphon. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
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

- [ ] **PET-01 · P1 · ЧАСТЬ.** Завершить 181 помеченную незавершённой способность; точные классы и причины — в приложении A этого файла. **Готово:** эффект работает, ограничения проверены, метка снимается только после теста поведения. Комментарии причин могут быть устаревшими: Garden/Pests и ряд событий уже существуют.

- [ ] TODO **PET-01.01** — ANKYLOSAURUS: [Clubbed Tail — ClubbedTailAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/ankylosaurus/ClubbedTailAbility.java) (стр. 21). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.02** — ANKYLOSAURUS: [Unyielding — UnyieldingAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/ankylosaurus/UnyieldingAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.03** — ARMADILLO: [Long Claws — LongClawsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/armadillo/LongClawsAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.04** — ARMADILLO: [Ridable — RidableAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/armadillo/RidableAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.05** — ARMADILLO: [Rolling Miner — RollingMinerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/armadillo/RollingMinerAbility.java) (стр. 19). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.06** — ARMADILLO: [Tunneller — TunnellerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/armadillo/TunnellerAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.07** — ARMADILLO: [Well-Worked — WellWorkedAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/armadillo/WellWorkedAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.08** — BABY_YETI: [Frosty Familiarity — FrostyFamiliarityAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/baby_yeti/FrostyFamiliarityAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.09** — BAL: [Cannibal — CannibalAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/bal/CannibalAbility.java) (стр. 15). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.10** — BAL: [Dispersion — DispersionAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/bal/DispersionAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.11** — BAT: [Candy Lover — CandyLoverAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/bat/CandyLoverAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.12** — BAT: [Nightmare — NightmareAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/bat/NightmareAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.13** — BAT: [Sonar — SonarAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/bat/SonarAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.14** — BAT: [Wings of Steel — WingsOfSteelAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/bat/WingsOfSteelAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.15** — BEE: [Honey Harvester — HoneyHarvesterAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/bee/HoneyHarvesterAbility.java) (стр. 20). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.16** — BLACK_CAT: [Hunter — HunterAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/black_cat/HunterAbility.java) (стр. 17). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.17** — BLAZE: [Bling Armor — BlingArmorAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/blaze/BlingArmorAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.18** — BLAZE: [Fusion-Style Potato — FusionStylePotatoAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/blaze/FusionStylePotatoAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.19** — BLUE_WHALE: [Ingest — IngestAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/blue_whale/IngestAbility.java) (стр. 17). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.20** — DOLPHIN: [Splash Surprise — SplashSurpriseAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/dolphin/SplashSurpriseAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.21** — EERIE: [Fearama — FearamaAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/eerie/FearamaAbility.java) (стр. 12). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.22** — EERIE: [Fearcreasing — FearcreasingAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/eerie/FearcreasingAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.23** — EERIE: [Fearnesy — FearnesyAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/eerie/FearnesyAbility.java) (стр. 12). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.24** — ELEPHANT: [Abundant Harvest — AbundantHarvestAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/elephant/AbundantHarvestAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.25** — ENDER_DRAGON: [End Strike — EndStrikeAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/ender_dragon/EndStrikeAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.26** — ENDER_DRAGON: [One with the Dragons — OneWithTheDragonsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/ender_dragon/OneWithTheDragonsAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.27** — ENDERMAN: [Enderian — EnderianAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/enderman/EnderianAbility.java) (стр. 15). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.28** — ENDERMAN: [Enderman Slayer — EndermanSlayerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/enderman/EndermanSlayerAbility.java) (стр. 13). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.29** — ENDERMAN: [Teleport Savvy — TeleportSavvyAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/enderman/TeleportSavvyAbility.java) (стр. 15). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.30** — ENDERMAN: [Zealot Madness — ZealotMadnessAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/enderman/ZealotMadnessAbility.java) (стр. 15). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.31** — ENDERMITE: [Daily Commuter — DailyCommuterAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/endermite/DailyCommuterAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.32** — ENDERMITE: [Mite Bait — MiteBaitAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/endermite/MiteBaitAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.33** — ENDERMITE: [More Stonks — MoreStonksAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/endermite/MoreStonksAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.34** — ENDERMITE: [Sacrificer — SacrificerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/endermite/SacrificerAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.35** — FLYING_FISH: [Deep Sea Diver — DeepSeaDiverAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/flying_fish/DeepSeaDiverAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.36** — FLYING_FISH: [Magmatic Diver — MagmaticDiverAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/flying_fish/MagmaticDiverAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.37** — FLYING_FISH: [Rapid Decay — RapidDecayAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/flying_fish/RapidDecayAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.38** — FROG: [Home Sweet Home — HomeSweetHomeAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/frog/HomeSweetHomeAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.39** — FROG: [Hunting Enjoyer — HuntingEnjoyerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/frog/HuntingEnjoyerAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.40** — GHOUL: [Army of the Dead — ArmyOfTheDeadAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/ghoul/ArmyOfTheDeadAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.41** — GHOUL: [Reaper Soul — ReaperSoulAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/ghoul/ReaperSoulAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.42** — GHOUL: [Undead Slayer — UndeadSlayerAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/ghoul/UndeadSlayerAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.43** — GIRAFFE: [Long Neck — LongNeckAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/giraffe/LongNeckAbility.java) (стр. 20). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.44** — GLACITE_GOLEM: [Frozen Perfection — FrozenPerfectionAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/glacite_golem/FrozenPerfectionAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.45** — GLACITE_GOLEM: [Iceborn — IcebornAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/glacite_golem/IcebornAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.46** — GLACITE_GOLEM: [Powder-powered — PowderPoweredAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/glacite_golem/PowderPoweredAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.47** — GOBLIN: [Free-range Eggs — FreeRangeEggsAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/goblin/FreeRangeEggsAbility.java) (стр. 14). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-01.48** — GOBLIN: [Grunt Work — GruntWorkAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/goblin/GruntWorkAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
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
- [ ] TODO **PET-01.65** — JADE_DRAGON: [Apex Predator — ApexPredatorAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/jade_dragon/ApexPredatorAbility.java) (стр. 11). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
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
- [ ] TODO **PET-01.85** — MITHRIL_GOLEM: [Mithril Affinity — MithrilAffinityAbility](../type.skyblockgeneric/src/main/java/net/swofty/type/skyblockgeneric/item/handlers/pet/abilities/mithril_golem/MithrilAffinityAbility.java) (стр. 16). Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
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

- [ ] **PET-03 · P1 · ЧАСТЬ.** Нормальный выбор конкретного экземпляра питомца. `DatapointPetData.setEnabled()` находит питомца по ItemType, `removePet()` удаляет все совпадения типа; GUI тоже передаёт тип. **Готово:** два питомца одного вида с разной редкостью/XP выбираются и забираются независимо, без удаления второго.

- [ ] TODO **PET-03.01** — UUID экземпляра питомца. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-03.02** — Выбор одинаковых видов. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **PET-03.03** — Pickup одного экземпляра. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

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

- [ ] **MIN-01 · P1 · НЕТ.** Обязательные действия 18 типов миньонов из приложения B. `MinionHandler` вызывает `getAction()` до проверки рабочего места; исключение из этих методов попадает прямо в рабочий цикл. **Готово:** каждый тип ставится, проверяет окружение, производит правильный дроп и забирается без ошибок.

- [ ] TODO **MIN-01.01** — Blaze: getAction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.02** — CaveSpider: getAction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.03** — Creeper: getAction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.04** — Enderman: getAction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.05** — Ghast: getAction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.06** — MagmaCube: getAction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.07** — Skeleton: getAction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.08** — Slime: getAction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.09** — Spider: getAction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.10** — Cactus: getExpectations. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.11** — Carrot: getExpectations. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.12** — Melon: getExpectations, getAction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.13** — Mushroom: getExpectations, getAction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.14** — NetherWart: getExpectations, getAction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.15** — Potato: getExpectations, getAction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.16** — Pumpkin: getExpectations, getAction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.17** — SugarCane: getExpectations, getAction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-01.18** — Wheat: getExpectations, getAction. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **MIN-02 · P1 · НЕТ.** Полное офлайн-производство. Сохранённый `lastAction` и истечение fuel не рассчитывают все пропущенные циклы. **Готово:** контрольный офлайн-интервал учитывает посадку/сбор, топливо, upgrades, вместимость, compaction и shipping; повторный вход не начисляет его снова.

- [ ] TODO **MIN-02.01** — Офлайн-циклы без upgrades. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-02.02** — Истечение топлива. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-02.03** — Офлайн-compactor. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-02.04** — Офлайн-shipping. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-02.05** — Однократное начисление. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **MIN-03 · P1 · СВЕРКА.** Все 52 типа и допустимые tiers: рецепты, скорость, слоты, размещение, генерация/убийство мобов, дроп и skill/collection XP при сборе. **Готово:** матрица типов/tier проходит без административной выдачи ресурсов.

- [ ] TODO **MIN-03.01** — Каждый из 52 типов: отдельное размещение, производство и сбор. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-03.02** — Каждый tier отдельно: recipe, speed и capacity. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-03.03** — Collection и skill XP. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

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

- [ ] **MIN-06 · P2 · СВЕРКА.** Строительство и обычные island-блоки: жидкости, hopper/furnace, двери, стены, фермы, контейнеры и изменение состояния. `block/placement/states/WallState` явно незавершён. **Готово:** проверены нужные для реальных островных построек блоки; полная ванильная механика не предполагается автоматически из-за Minestom.

- [ ] TODO **MIN-06.01** — Жидкости. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-06.02** — Hopper и furnace. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **MIN-06.03** — Двери и stateful blocks. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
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

- [ ] **DUNG-01 · P1 · ЧАСТЬ.** Игровой запуск dungeon. Модуль `dungeons` содержит генератор, floors, Party Finder и flow-модели; `NPCMort` через реестр отправляет только в Dungeon Hub. **Готово:** выбор этажа/класса запускает настоящий instance и возвращает игрока после завершения. Возможность запуска одному должна быть явно согласованной локальной адаптацией, без выдуманных ботов или наград.

- [ ] TODO **DUNG-01.01** — Mort floor selection. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-01.02** — Class selection. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-01.03** — Dungeon instance creation. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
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

- [ ] TODO **DUNG-06.01** — Score. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **DUNG-06.02** — Rank и chests. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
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

- [ ] **WORLD-06 · P2 · СВЕРКА.** Fairy Souls, Museum, Bestiary, skill/collection rewards, SkyBlock Levels и sacks/bags unlocks. Реализации существуют. **Готово:** очки, коллекционные milestone, статистики и доступы отражают реально выполненные действия; невозможные из-за отсутствующего контента цели отмечены зависимостями.

- [ ] TODO **WORLD-06.01** — Fairy Souls. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-06.02** — Museum. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-06.03** — Bestiary. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-06.04** — Skill rewards. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-06.05** — Collection unlocks. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-06.06** — SkyBlock Levels. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **WORLD-06.07** — Sacks. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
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

- [ ] **QA-01 · P0.** Инвентарь: shift/drag/double/hotbar/offhand/cursor, закрытие GUI, teleport/disconnect, заполненные backpacks/sacks/storage. Проверять сохранность конкретных экземпляров и улучшений.

- [ ] TODO **QA-01.01** — Shift click. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-01.02** — Drag. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-01.03** — Double click. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-01.04** — Hotbar. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-01.05** — Offhand. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-01.06** — Cursor GUI close. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-01.07** — Teleport GUI. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-01.08** — Disconnect GUI. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-01.09** — Full backpacks. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-01.10** — Full sacks. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-01.11** — Full storage. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

- [ ] **QA-02 · P0.** Одновременные и повторные подтверждения: покупка, crafting, claimed rewards, minion pickup, pet pickup, профили. Одна операция должна давать одну выдачу и один расход.

- [ ] TODO **QA-02.01** — Repeated purchase. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-02.02** — Repeated crafting. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-02.03** — Repeated claim. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-02.04** — Repeated minion pickup. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-02.05** — Repeated pet pickup. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.
- [ ] TODO **QA-02.06** — Repeated profile switch. Файлы: —. Проверка: не выполнена в текущем цикле. Commit: —.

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
