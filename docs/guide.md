# AdrenalinGUI

Программные меню для Paper и Leaf 26.3. Фреймворк устанавливается отдельным плагином. Для каждого игрока создавайте свой экземпляр меню. JSON задаёт оформление, обработчики и условия остаются в коде.

## Установка

Используйте JDK 25, Kotlin 2.5.0 и Maven. Установите соседний проект FunLibrary в локальный Maven-репозиторий командой `mvn clean install`, затем выполните в этом проекте

```shell
mvn clean install
mvn -f examples/pom.xml clean package
```

Скопируйте FunLibrary и `target/AdrenalinGUI-1.0.0.jar` в папку plugins. Подключайте `examples/target/AdrenalinGUITest-1.0.0.jar` только на тестовом сервере. Kotlin поставляется с FunLibrary. PlaceholderAPI опционален.

В plugin.yml своего плагина укажите `depend: [FunLibrary, AdrenalinGUI]`. В pom.xml добавьте обе зависимости с областью provided. Полный пример есть в [examples/pom.xml](../examples/pom.xml).

```xml
<dependency>
    <groupId>su.funtime</groupId>
    <artifactId>AdrenalinGUI</artifactId>
    <version>1.0.0</version>
    <scope>provided</scope>
</dependency>
```

## Первое меню

```kotlin
import org.bukkit.Material
import su.funtime.agui.*
import kotlin.time.Duration.Companion.milliseconds

val gui = menu(plugin, 3) {
    title { !"Магазин" }
    iconAt(13, Material.DIAMOND) {
        name("FF6600".hex + "Алмаз")
        lore { line("<white>Открыть каталог"); empty(); line("<yellow>ЛКМ") }
        cooldown(500.milliseconds)
        onLeftClick { command("shop") }
    }
}
gui.open(player)
```

Для отдельного класса наследуйте `SingleGUISurface(3, plugin)` и описывайте содержимое в `override fun onUpdateNodes()`. Вариант `SingleGUISurface(InventoryType.HOPPER, plugin)` принимает тип окна Paper. Доступны типы, создаваемые через Bukkit или имеющие MenuType. Клиентские экраны без серверного окна создать нельзя. Специальные контейнеры сохраняют ванильные правила слотов.

## Предметы и шаблоны

Типизированный шаблон принимает любой тип, включая собственный data class. Внутри доступны все функции ноды. Обработчики привязываются к экземпляру при отрисовке.

```kotlin
val warp = nodeTemplate<String> { warpName ->
    type(Material.MINECART)
    name("FFFF00".hex + warpName)
    loreLine("Нажмите, чтобы телепортироваться.")
}

iconAt(11, warp("Зачаровалка"))
iconAt(12, warp("Шахта")) {
    glow()
    onClick { command("warp mine") }
}
```

Шаблон без аргументов создаётся через `iconNode { ... }`. Используйте `iconsAt(0..8, decoration)`, чтобы применить его ко всему ряду. Не храните Player в глобальных объектах. Для своих реализаций используйте `GUINode.configure(builder)`.

### JSON

[Рабочий пример](../src/main/resources/menus/example.json) копируется в `plugins/AdrenalinGUI/menus/example.json` при первом запуске. Заменять существующий файл автоматически плагин не будет. Минимальный пример с двумя разными нодами

```json
{
  "title": "<gold>Варпы",
  "rows": 1,
  "pattern": ["...A.B..."],
  "nodes": {
    "A": { "template": "warp", "arguments": { "warpName": "Зачаровалка" } },
    "B": { "template": "warp", "arguments": { "warpName": "Шахта" }, "glow": true }
  },
  "metadata": { "menuId": "warps" },
  "templates": {
    "warp": {
      "material": "MINECART",
      "name": "<#FFFF00>$warpName",
      "lore": ["Нажмите, чтобы телепортироваться."]
    }
  }
}
```

Поля самой ноды заменяют одноимённые поля шаблона, включая весь список lore. Аргументы обозначаются знаком доллара и именем из латинских букв, цифр и подчёркиваний. Первый символ имени не может быть цифрой. Строковые аргументы в названии и описании вставляются как текст. Разметку задавайте в шаблоне. Неизвестный шаблон, пропущенный аргумент и поля действий вызывают ошибку загрузки.

Доступные поля оформления — `material`, `name`, `lore`, `amount`, `glow`, `allFlags`, `unbreakable`, `hideTooltip`, `customModelData`, `itemModel`, `tooltipStyle`, `rarity`, `skullTexture`. Идентификатор берётся из metadata.menuId или имени файла. Символы без определения оставляют слот свободным.

```kotlin
val config = AdrenalinGUI.configMenu("testers")
config.create(plugin) {
    iconAt(11, config.node('A')) { onClick { command("warp enchant") } }
    iconAt(12, config.template("warp", "warpName" to "Шахта"))
    iconAt(13) {
        template(config, "warp", "warpName" to "Арена")
        glow()
    }
}.open(player)
```

В существующем меню вызовите `fromConfig("testers")` внутри onUpdateNodes или `fromConfig("testers", 'A')` внутри iconAt. Отдельный файл своего плагина можно один раз разобрать через `GUIConfigLoader.load(file)` или `GUIConfigLoader.parse(json)`. Не читайте диск при каждом открытии. Вызов /agui reload перечитывает файлы для следующих загрузок и сохраняет старый набор при ошибке. Для открытых меню вызовите update() и запрашивайте конфигурацию заново в onUpdateNodes.

### Один обработчик на шаблон

```kotlin
fromConfig("testers") {
    template("warp") {
        onClick {
            val warpName = arg("warpName")
            command("warp $warpName")
        }
    }
    node('A') { glow() }
}
```

Блок применяется ко всем нодам текущего конфига с шаблоном `warp`, включая повторяющиеся символы. Внутри ноды и её обработчика доступны `templateName` и неизменяемая карта `arguments`. Значения аргументов представлены строками. Для обязательного значения используйте `arg("warpName")`, для необязательного — `arguments["warpName"]`. Код для символа применяется после общего блока и может заменить его обработчик. Из Java вызовите `onTemplateClick("warp", ctx -> ctx.command("warp " + ctx.arg("warpName")))` после загрузки конфигурации.

### Обработчик по символу

```kotlin
fromConfig("testers") {
    node('A') {
        name("<gold>Зачаровалка")
        glow()
        onClick { command("warp enchant") }
    }
}
```

Блок применяется ко всем вхождениям `A` с учётом регистра. Сначала загружается оформление ноды вместе с её шаблоном, затем выполняется код. Неуказанные свойства сохраняются. Для замены описания используйте `lore(...)`, для дополнения — `loreLine(...)`, для удаления — `clearLore()`. Внутри блока доступен фактический `slot`.

Можно вызвать `node('A') { ... }` или `iconAt('A') { ... }` сразу после `fromConfig(config)` либо внутри `config.create(plugin) { ... }`. В Java используйте `icon('A', node -> node.click(ctx -> ctx.close()))`. Последнее определение слота имеет приоритет.

## Управление меню

| Задача | API |
| --- | --- |
| Открытие и завершение | `open(player)`, `close()`, `reopen()`, `dispose()` |
| Обновление | `update()`, `updateNode(13)`, `updateNodes(10, 11)`, `updateTitle()` |
| Жизненный цикл | `onOpen()`, `onUpdateNodes()`, `onClose()`, `onDispose()` |
| Поиск | `AdrenalinGUI.getSurface(player)`, `hasSurface(player)`, `getSurfaces(plugin)` |
| Закрытие | `AdrenalinGUI.close(player)`, `closeAll(plugin)`, `closeAll()` |
| События | `AdrenalinGUI.observe(plugin, observer)` возвращает AutoCloseable. Реализуйте `surface.MenuObserver` с opened, closed и clicked |
| Команды | `AdrenalinGUI.registerCommand(plugin, "shop", "shop.open") { MainMenu(plugin) }` в onEnable |

Все операции меню выполняйте в основном потоке. Вызовы открытия, закрытия и обновления из обработчиков клика переносятся на следующий тик. После close() объект можно открыть снова тому же игроку. dispose() завершает использование. При отключении владельца освобождаются активные меню, история и ввод. Не сохраняйте Player в полях меню.

### Разметка и состояние

Слоты, строки и колонки нумеруются с нуля. В сундуке 1–6 рядов строго по 9 символов. Используйте `with(newPattern(layout)) { ... }`, `pos('A')` для первого совпадения и `positions('A', 'B')` для всех. Регистр важен. Последнее определение слота заменяет предыдущее. Доступны fill, fillEmpty, border, row, column и iconsAt с диапазоном, коллекцией или несколькими номерами.

В [MultiGUISurface](../examples/HelpMenu.kt) объявляйте экраны через `page("main") { ... }` и `page("details", 4) { ... }`. Доступны currentPage, hasPage, openPage, updatePage, back и backButton. Отрисовывается текущая страница. Неактивная страница строится заново при возвращении. Используйте поле `var selected by state(false)` для всего экземпляра или `var selected by pageState("selected", false)` внутри страницы. Храните один тип значения на ключ. После исчерпания истории экранов back возвращает предыдущее меню либо закрывает окно.

### Предмет и текст

Поддерживаются type, item, amount, name, lore, loreLine, clearLore, glow, allFlags, flag, unbreakable, enchantment, customModelData, skullOwner, skullTexture, itemModel, tooltipStyle, hideTooltip, rarity, pdc. Готовый ItemStack копируется через FunLibrary. В `edit { ... }` доступны методы ItemBuilder. Для голов задайте PLAYER_HEAD и UUID владельца, Base64 или URL textures.minecraft.net.

Строки понимают MiniMessage, legacy-цвета & и § и HEX. Используйте один синтаксис в строке. `!"Текст"` создаёт Component, `"FF6600".hex + "Заголовок"` задаёт цвет. PlaceholderAPI подключается через FunLibrary. Значения из базы заранее загружайте в собственный кеш.

### Взаимодействия

onClick служит запасным обработчиком ЛКМ, ПКМ и Shift. Точный обработчик имеет приоритет. Для специальных действий доступны onMiddleClick, onNumberKey, onDrop, onControlDrop, onSwapOffhand и onDoubleClick. `cooldown(500.milliseconds)` относится к слоту текущей страницы. Контекст содержит player, event, slot, node, surface, clickType, cursor и действия open, openPage, close, reopen, back, update, updateNode, cancel, sound, command и consoleCommand. Не передавайте непроверенный пользовательский ввод в команды консоли.

Оба инвентаря заблокированы по умолчанию. В обычных хранилищах `editable(10, 11)` открывает слоты для вещей и разрешает обычные ЛКМ/ПКМ внизу. Забрать положенный предмет можно через `inventory.getItem(10)` и `inventory.setItem(10, null)`. При закрытии оставшиеся вещи возвращаются, избыток выпадает у игрока.

### Обновления и анимации

`updateEvery(20)` повторно вычисляет блок ноды раз в 20 тиков. visibleIf скрывает предмет, enabledIf отключает действие. Для проверки изменившихся условий вызовите updateNode или назначьте интервал. Полное обновление перезапускает анимацию. [Пример анимации](../examples/AnimatedMenu.kt) показывает interval, frame, frame(duration), pingPong и repeatForever. Также доступны delay, reverse, repeat(count), onComplete и titleAnimation. Управляйте через `animation(13)?.pause()`, resume(), stop(), restart(). Для заголовка используйте titleAnimation(). Paper 26.3 при смене заголовка на месте принимает legacy-строку, поэтому специфическое форматирование Adventure может потеряться.

### Чат

[InputMenu](../examples/InputMenu.kt) показывает requestInt. Есть requestInput, requestString и requestDouble. Настройки — message, cancelWords, timeout, validate, onSubmit, onCancel и onTimeout. Неверный ввод завершает сессию через onCancel. Для возврата явно вызовите reopen(). По умолчанию отмена срабатывает на «отмена» и «cancel», таймаут равен 30 секундам.

## Java и проверка

[JavaMenu.java](../examples/src/main/java/su/funtime/menu/JavaMenu.java) демонстрирует наследование, шаблон с Map, анимацию и обработчик. Для создания без наследования используйте Menus.create, Menus.node и Menus.templateBuilder.

Администраторам с правом `agui.admin` доступны `/agui list`, `/agui open testers [игрок]`, `/agui inspect [игрок]`, `/agui close [игрок]`, `/agui stats`, `/agui reload`. В config.yml параметр history-limit ограничивает историю, diagnostics включает замер времени последнего тика планировщика.

Тестовый плагин регистрирует /guitest, /guitemplates, /guihelp, /guianim, /guisettings, /guiinput, /guidynamic, /guijava с правом agui.test. На отдельном тестовом сервере выполните из консоли `aguiselftest`. Проверка использует тестовый объект игрока, реальные Bukkit-инвентари и события. Нужен исходный example.json из этой версии.
