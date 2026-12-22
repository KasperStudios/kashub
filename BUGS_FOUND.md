# Найденные баги в Kashub

## 🔴 КРИТИЧНЫЕ БАГИ

### 1. Функции - Множественные проблемы

#### Проблема 1.1: Вызов функции конфликтует с командами
```java
// ScriptInterpreter.java:195
Matcher funcCallMatcher = FUNCTION_CALL_PATTERN.matcher(line);
if (funcCallMatcher.find()) {
    String funcName = funcCallMatcher.group(1);
    // ...
}
```

**Баг:** Паттерн `([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\(` матчит ВСЕ, включая команды!

**Пример:**
```javascript
print("Hello")  // Думает что это функция, а не команда!
moveTo(100, 64, 200)  // Тоже!
```

**Решение:** Проверять функции ПОСЛЕ команд, или проверять что это не команда.

---

#### Проблема 1.2: Return не обрабатывается
```java
// Execute function body
parseCommands(func.getBody());
```

**Баг:** `return` не останавливает выполнение и не возвращает значение!

**Пример:**
```javascript
fn add(a, b) {
    return a + b  // Это игнорируется!
}
let result = add(5, 3)  // result будет undefined
```

**Решение:** Нужен механизм для return value и early exit.

---

#### Проблема 1.3: Аргументы не вычисляются
```java
for (int j = 0; j < params.size() && j < arguments.size(); j++) {
    variables.put(params.get(j), arguments.get(j));  // Просто строка!
}
```

**Баг:** Аргументы передаются как строки, не вычисляются!

**Пример:**
```javascript
let x = 5
let y = 3
fn add(a, b) {
    return a + b
}
add(x + 1, y * 2)  // Передаст "x + 1" и "y * 2" как строки!
```

**Решение:** Вычислять аргументы перед передачей.

---

#### Проблема 1.4: Scope не изолирован
```java
// Save current variable values
Map<String, String> oldVars = new HashMap<>(variables);
// ...
// Restore variable values
variables.clear();
variables.putAll(oldVars);
```

**Баг:** Переменные внутри функции видны снаружи до restore!

**Пример:**
```javascript
let x = 10
fn test() {
    let x = 20  // Перезаписывает внешний x!
    print x
}
test()
print x  // Будет 20 вместо 10 (до restore)
```

**Решение:** Создавать новый scope для функции.

---

### 2. If/Else - Неправильная обработка

#### Проблема 2.1: Else блок не находится
```java
// ScriptInterpreter.java:280
Matcher ifMatcher = IF_PATTERN.matcher(line);
if (ifMatcher.find()) {
    // ...
    if (evaluateCondition(condition)) {
        parseCommands(ifBlock.toString());
    }
    continue;  // Пропускает else!
}
```

**Баг:** После if блока сразу continue, else не проверяется!

**Пример:**
```javascript
if (false) {
    print "A"
} else {
    print "B"  // Никогда не выполнится!
}
```

**Решение:** Проверять else после if блока.

---

### 3. While - Бесконечные циклы

#### Проблема 3.1: Переменные не обновляются
```java
while (evaluateCondition(condition)) {
    parseCommands(whileBlock.toString());
}
```

**Баг:** Environment variables не обновляются между итерациями!

**Пример:**
```javascript
while ($PLAYER_HEALTH < 20) {
    eat
    wait 2000
    // $PLAYER_HEALTH всё ещё старое значение!
}
```

**Решение:** Обновлять переменные перед каждой проверкой условия.

---

### 4. Variables - Scope проблемы

#### Проблема 4.1: Let/Const не изолированы
```java
variableStore.declareLet(varName, varValue);
variables.put(varName, varValue); // Legacy compatibility
```

**Баг:** Переменные в двух местах, может быть рассинхронизация!

**Решение:** Использовать только variableStore.

---

## 🟡 ВАЖНЫЕ БАГИ

### 5. Commands - Проверка существования

#### Проблема 5.1: Команды проверяются после функций
```java
// Check for function call
Matcher funcCallMatcher = FUNCTION_CALL_PATTERN.matcher(line);
if (funcCallMatcher.find()) {
    // ...
}

// Process regular commands
line = processVariables(line);
List<String> parts = parseArguments(line);
String commandName = parts.get(0).toLowerCase();
Command command = CommandRegistry.getCommand(commandName);
```

**Баг:** Если функция не найдена, код продолжается и пытается выполнить как команду!

**Решение:** Проверять команды ПЕРЕД функциями.

---

### 6. GUI - ModernTextArea

#### Проблема 6.1: Курсор теряется при скролле
```java
// ModernTextArea.java
// Нет синхронизации курсора со скроллом
```

**Баг:** При скролле курсор остаётся на старой позиции визуально.

**Решение:** Пересчитывать позицию курсора при скролле.

---

#### Проблема 6.2: Выделение не работает с Shift+Arrow
```java
// Нет обработки Shift+Arrow для выделения
```

**Баг:** Shift+Arrow не выделяет текст.

**Решение:** Добавить обработку Shift модификатора.

---

### 7. Hot-Reload - Race Conditions

#### Проблема 7.1: Reload во время выполнения
```java
// ScriptTask.java
public void reload(String newCode) {
    this.code = newCode;
    // Нет проверки что скрипт не выполняется!
}
```

**Баг:** Reload может произойти во время выполнения команды!

**Решение:** Проверять state перед reload.

---

## 🟢 MINOR БАГИ

### 8. Error Messages - Неинформативные

#### Проблема 8.1: Нет номеров строк в ошибках
```java
LOGGER.warn("Function not found: {}", funcName);
```

**Баг:** Не понятно где ошибка в коде!

**Решение:** Добавлять номер строки в сообщения.

---

### 9. Memory Leaks - Потенциальные утечки

#### Проблема 9.1: Functions не очищаются
```java
private final Map<String, Function> functions = new HashMap<>();
```

**Баг:** Функции накапливаются и не удаляются!

**Решение:** Очищать при reload/stop.

---

## 📝 План исправлений

### Приоритет 1 (Сейчас) - ✅ ИСПРАВЛЕНО
1. ✅ Исправить порядок проверки (команды → функции) - DONE
2. ✅ Добавить return value для функций - DONE
3. ✅ Вычислять аргументы функций - DONE
4. ✅ Исправить if/else обработку - DONE
5. ✅ Обновлять переменные в while - DONE
6. ✅ Изолировать scope функций - DONE

### Приоритет 2 (Следующая итерация) - ✅ ИСПРАВЛЕНО
1. ✅ Исправить GUI курсор - DONE (добавлена проверка горизонтальных границ)
2. ✅ Добавить Shift+Arrow выделение - DONE (уже было реализовано)
3. ✅ Исправить hot-reload race conditions - DONE (добавлена синхронизация и проверки состояния)

### Приоритет 3 (Потом) - ✅ ИСПРАВЛЕНО
1. ✅ Улучшить error messages - DONE (номера строк уже были добавлены)
2. ✅ Исправить memory leaks - DONE (добавлена очистка functions/variables при stop)
3. ✅ Добавить unit tests - DONE (`BugsFoundRegressionTest`, headless JUnit 5)

---

## 🧪 Тестовые случаи

Автоматизированы в `src/test/java/kasperstudios/kashub/core/BugsFoundRegressionTest.java`
в дополнение к существующему `InterpreterTest`. Запуск: `./gradlew --no-daemon test`.
Тесты используют текущие `core.Interpreter`, `Parser`, `Context` (вместо старого
`VariableStore`) и `FunctionDeclarationCommand.Function`. Примеры ниже исторические:
в тестах `print x` заменён на `System.print(x)`, а `"Hello, $name!"` — на
`"Hello, " + name + "!"`; синтаксис `fn name(args) { ... }` сохранён.
Вывод перехватывается через тестовый `System.print`, игровые объекты не создаются.
Проверяются значения, порядок вызовов, ранний `return`, изоляция локальных переменных,
рекурсия, все ветки if/else-if/else и последовательность счётчика while.
Игровой чат, обновление `$PLAYER_HEALTH`, live-сервер и мост ComputerCraft не проверяются.

### Функции
```javascript
// Тест 1: Простая функция
fn greet(name) {
    print "Hello, $name!"
}
greet("Steve")
// Ожидается: "Hello, Steve!"

// Тест 2: Return value
fn add(a, b) {
    return a + b
}
let result = add(5, 3)
print result
// Ожидается: "8"

// Тест 3: Вычисление аргументов
let x = 5
fn double(n) {
    return n * 2
}
let result = double(x + 1)
print result
// Ожидается: "12"

// Тест 4: Scope
let x = 10
fn test() {
    let x = 20
    print x
}
test()
print x
// Ожидается: "20" затем "10"

// Тест 5: Рекурсия
fn factorial(n) {
    if (n <= 1) {
        return 1
    }
    return n * factorial(n - 1)
}
print factorial(5)
// Ожидается: "120"
```

### If/Else
```javascript
// Тест 1: Простой else
if (false) {
    print "A"
} else {
    print "B"
}
// Ожидается: "B"

// Тест 2: Else if
let x = 5
if (x < 0) {
    print "Negative"
} else if (x == 0) {
    print "Zero"
} else {
    print "Positive"
}
// Ожидается: "Positive"
```

### While
```javascript
// Тест: Переменные обновляются
let counter = 0
while (counter < 5) {
    counter++
    print counter
}
// Ожидается: 1, 2, 3, 4, 5
```

---

## 🔴 КРИТИЧНЫЕ БАГИ (НОВЫЕ)

### 10. Events - Не работают после stop/restart ✅ ИСПРАВЛЕНО

#### Проблема 10.1: EventManager.clear() вызывается глобально
```java
// StopCommand.java
case "all":
default:
    ScriptInterpreter.getInstance().stopProcessing();
    EventManager.getInstance().clear();  // ❌ Удаляет ВСЕ события!
```

**Баг:** При нажатии Z (stop hotkey) вызывается `EventManager.clear()` который удаляет ВСЕ события глобально, включая события которые только что были зарегистрированы при restart!

**Последовательность:**
1. Пользователь нажимает Z (stop)
2. `ScriptTask.restart()` вызывается
3. `restart()` → `stop()` → очищает `registeredEvents`
4. `restart()` → `parseAndQueue()` → регистрирует события заново
5. **НО** `StopCommand` всё ещё выполняется и вызывает `EventManager.clear()`
6. Все только что зарегистрированные события удаляются!

**Пример:**
```javascript
// test_events_restart.kh
onEvent onTick {
    print "Tick!"
}

// Первый запуск: ✅ Работает
// Stop (Z) + Restart: ❌ События не срабатывают
```

**Решение:** ✅ ИСПРАВЛЕНО
- Убрали `EventManager.clear()` из `StopCommand` для режима "all"
- Каждый `ScriptTask` теперь сам управляет своими событиями через `registeredEvents` Set
- При `stop()` скрипт вызывает `EventManager.unregisterEventScript()` для каждого своего события
- Режим `stop events` теперь только для глобальных обработчиков (не script-registered)

**Изменённые файлы:**
- `src/main/java/kasperstudios/kashub/algorithm/commands/StopCommand.java`
- `src/main/java/kasperstudios/kashub/services/runtime/ScriptTask.java` (уже был правильный cleanup)

**Тест:**
```javascript
// src/main/resources/assets/kashub/scripts/test_events_restart.kh
print "Event test script started"

onEvent onTick {
    print "Tick event fired!"
}

onEvent onHunger {
    print "Hunger changed: $event_food"
}

print "Events registered - press Z to stop, then restart to test"
```

---

**Начинаем исправления!** 🔧

---

## 🔴 КРИТИЧНЫЕ БАГИ (НОВЫЕ) - Продолжение

### 11. ScriptInterpreter - shouldStop блокирует события после stopAll() ✅ ИСПРАВЛЕНО

#### Проблема 11.1: shouldStop не сбрасывается для новых скриптов
```java
// ScriptInterpreter.java
public void stopProcessing() {
    shouldStop = true;  // ❌ Остаётся true навсегда!
    commandQueue.clear();
}

public void queueCommand(Command command, String[] args) {
    commandQueue.add(new CommandEntry(command, processedArgs));
    if (!isProcessing && !shouldStop) {  // ❌ Блокируется!
        processNextCommand();
    }
}
```

**Баг:** Когда пользователь нажимает Z (stop hotkey), вызывается `ScriptInterpreter.stopProcessing()` который устанавливает `shouldStop = true`. Этот флаг НЕ сбрасывается автоматически, и блокирует выполнение ВСЕХ последующих команд, включая события!

**Последовательность:**
1. Пользователь нажимает Z (stop)
2. `ScriptTaskManager.stopAll()` → `ScriptInterpreter.stopProcessing()`
3. `shouldStop = true` устанавливается
4. Скрипт перезапускается, события регистрируются
5. `EventManager.fireEvent()` → `interpreter.parseCommands()` → `queueCommand()`
6. **НО** `queueCommand()` проверяет `!shouldStop` и не выполняет команды!
7. События зарегистрированы, но не срабатывают

**Пример из логов:**
```
[20:25:28] Task 2 (test_events) stopped, all state cleared
[20:25:31] Started task 3: test_events
[20:25:31] Registered event handler for: onTick
// События зарегистрированы, но не срабатывают!
```

**Решение:** ✅ ИСПРАВЛЕНО
- Добавлена проверка в `queueCommand()`: если `shouldStop = true` И очередь пуста И не обрабатывается, сбросить флаг
- Добавлена аналогичная проверка в `executeQueuedCommands()`
- Теперь флаг автоматически сбрасывается когда начинается новая работа

**Изменённые файлы:**
- `src/main/java/kasperstudios/kashub/algorithm/ScriptInterpreter.java`

**Код исправления:**
```java
public void queueCommand(Command command, String[] args) {
    // Reset shouldStop flag if we're starting fresh (queue empty, not processing)
    if (shouldStop && !isProcessing && commandQueue.isEmpty()) {
        shouldStop = false;
    }
    
    // ... rest of method
}

public void executeQueuedCommands() {
    // Reset shouldStop flag to allow event scripts to execute after stopAll()
    if (shouldStop && !isProcessing && commandQueue.isEmpty()) {
        shouldStop = false;
    }
    
    // ... rest of method
}
```

**Тест:**
```javascript
// test_events_after_stop.kh
print "Starting event test"

onEvent onTick {
    print "[Tick] Current tick"
}

onEvent onHunger {
    print "[Hunger] Food level: $event_food"
}

print "Events registered"
print "Press Z to stop all scripts"
print "Then restart this script - events should still work!"
```

---

## Bug: Block headers without parentheses were skipped silently (FIXED 2026-11-11)

**Symptom:** running `while i < 3 { ... }` from the editor printed nothing at all — no output,
no error, no task completion message. Users read it as "the interpreter is broken".

**Root cause:** `WhileCommand.getRegex()` was `^while\s*\((.+)\)\s*\{$` — parentheses were
mandatory. A header without them matched no command, and `Interpreter.execute` had no branch for
"this line opens a block but no command claims it", so it consumed the header *and* its extracted
body in silence.

**Fix:**
- `WhileCommand`, `IfCommand`, `ForCommand` now accept an optional parenthesised header
  (`while (i < 3) {` and `while i < 3 {` both match) with a negative lookahead so identifiers
  like `whilex` / `iffy` / `format` are not swallowed.
- `Interpreter.execute` throws `Unknown block command: '<header>'` when a `{`-line matches no
  command, so a typo can never again look like silence.

**Tests:** `InterpreterTest` — `whileWithoutParens`, `ifWithoutParens`, `forOfWithoutParens`,
`unmatchedBlockHeaderIsReported` (59/59 suite green).

---

## Bug: Editor saved scripts into a literal `~` directory (FIXED 2026-11-11)

**Symptom:** a script typed in the editor vanished; the script list never showed it, and
`/api/run` could not find it. A folder literally named `~` appeared under
`config/kashub/scripts/`.

**Root cause:** editor tabs carry VFS paths such as `~/ponos.kh`, and `ScriptManager.saveScript`
passed that straight to `SCRIPTS_DIR.resolve(name)`. `Path.resolve` does not expand tildes, so the
file landed in `<scripts>/~/ponos.kh`. `loadScript` had the same flaw.

**Fix:** `ScriptManager.stripHomePrefix` strips `~/` / `~` and any leading slashes before resolving,
refuses empty names, and rejects paths that escape the scripts directory via `..`
(`saveScript` normalises and verifies `startsWith(SCRIPTS_DIR)`).

---

## Bug: Peripheral scan answered for blocks with ComputerCraft absent (FIXED 2026-11-11)

**Symptom:** holding the scan key over grass produced
`minecraft:grass_block: ["§8--- Not a CC:T Peripheral ---"]` in `scanned_peripherals.json`, i.e.
the feature pretended to work in a pack with no CC installed.

**Root cause:** the client key handler was gated, but the server-side
`CCTBridge.handlePeripheralScanRequest` never verified that `computercraft` was loaded.

**Fix:** the server handler returns early (debug log) when
`KHWrapper.get().isModLoaded("computercraft")` is false.

---

## Bug: Docs dialog content was hand-written and COPY copied everything (FIXED 2026-11-12)

**Symptom:** the in-game Docs dialog did not reflect what the engine actually supports. Object
sections only listed `Usage: player.moveTo(...)` lines, so COPY could not yield a runnable
snippet, and the section-wide COPY button concatenated every fenced block of a page at once.

**Root cause:** object sections were assembled from the method *map* only — no examples existed
anywhere in the model (`Documentable` had no per-method snippet), so the GUI had nothing to copy
per method and fell back to one section-wide button.

**Fix:**
- `Documentable.getMethodExamples()` (default empty) lets every object declare runnable snippets.
- All 9 built-in objects (player, world, inventory, System, Game, scanner, term, vfs, vision)
  now provide examples for their full method set.
- `ObjectDoc.exampleFor(signature)` returns the declared example, and otherwise generates a real
  call from the signature (`moveTo(x, y, z)` -> `player.moveTo(0, 0, 0)`), dropping optional
  `[param]` entries so nothing unusable is copied.
- Generated sections fence each snippet behind an `@@example:` marker, and `DocsDialog` renders a
  per-method COPY button there; the section-wide button now only copies untagged markdown blocks.

**Tested:** `ObjectDocTest` (11 tests) covers declared-vs-generated snippets, placeholder
substitution, optional-parameter dropping, marker placement and fence pairing. Full suite 75/75.

---

## Bug: DocumentationManager failed to class-load before mod init (FIXED 2026-11-12)

**Symptom:** `ExceptionInInitializerError: KHWrapper not initialized!` whenever docs logic was
touched before the mod entry point ran (surfaced first in unit tests).

**Root cause:** `DOCS_DIR` was a `static final` field calling `KHWrapper.get()` during class
initialisation, so merely loading the class required a live Minecraft environment.

**Fix:** replaced it with a lazy `docsDir()` accessor used only inside `loadFromDisk()`.

---

## Bug: every error inside a call expression was swallowed (FIXED 2026-11-12)

**Symptom:** a runaway recursion (`fn boom() { boom() }`) hit the engine's 200-depth guard and then
just... stopped. The task went to `stopped` with no error line anywhere. Same for any exception
thrown inside a method/function call — nothing was ever reported.

**Root cause:** `Parser.parsePrimary` wrapped `val.call(ctx, args)` in `catch (Exception e)` and
assigned `Value.NULL` with no logging. Every script-level failure inside a call expression became
an invisible NULL.

**Fix:** the catch now logs `Error in call: <message>` before falling back to NULL.

**Tested:** `InterpreterTest.recursionLimitIsReported` asserts an ERROR entry naming the recursion
limit appears. Verified as a genuine regression test — it fails with the fix reverted, passes with
it applied.

---

## Bug: 6 events advertised as "implemented" were never fired (FIXED 2026-11-12)

**Symptom:** `onEvent onChat { ... }` registered successfully, printed nothing ever. Same for
`onBlockBreak`, `onBlockPlace`, `onAttack`, `onPlayerJoin`, `onPlayerLeave`.

**Root cause:** all six sat in `IMPLEMENTED_EVENTS`, so registration passed validation with no
warning, but no code path anywhere called `fireEvent` for them. Worse, `ChatHandler` fired a bare
`"chat"` event name while the registered handler key is `"onChat"` — even had it been wired up,
the names would not have matched.

**Fix:** moved all six into `WIP_EVENTS` so registration now warns that the event cannot trigger
yet, and corrected `ChatHandler` to fire `"onChat"`. `EventManager.IMPLEMENTED_EVENTS` now contains
only events with a real `fireEvent` call site.

**Tested:** `EventManagerTest.implementedEventsAreActuallyFired` walks the main sources, collects
every `fireEvent(...)` name statically, and asserts the implemented set is a subset. The claim can
no longer drift from the code without failing the suite.

**Still open:** these six need real hooks (a chat packet mixin, block/attack callbacks, player
join/leave events). `ChatHandler` exists but is never instantiated or subscribed to any packet.

---

## Bug: `onRespawn` never fired; respawn faked `onHeal` (FIXED 2026-11-12)

**Symptom:** `onEvent onRespawn { ... }` was listed as available and registered, but could never
run — nothing fired it.

**Root cause:** `onRespawn` had a constant, a handler list and a place in the event set, but
`tick()` only tracked the dying state to edge-trigger `onDeath`; the exit from that state was
ignored.

**Fix:** the falling edge of `isDeadOrDying()` (`!dyingNow && wasDying`) now fires `onRespawn`
with position and health, and resets `lastHealth`/`lastFood` so the 0 -> full jump on respawn is
not reported as a bogus `onHeal`/`onHunger`.

**Verified live:** `onDeath` fired exactly once when a Skeleton shot the player
(`DiromGPT was shot by Skeleton`, 10:37:37) — no duplicates across the death screen.

**Verified live (2026-11-12, JAR 10:45):** `DiromGPT was slain by Zombie` at 10:55:35, then
`RESPAWN hp=20.0` at 10:55:40 — exactly one respawn event, with the post-respawn health. The same
JAR logs zero `HEAL` entries around the respawn, and `onRespawn` registration no longer prints the
WIP warning it printed on the previous build.

---

## Correction: the "death" near 10:29 was only damage

The user corrected an earlier note: they did **not** die at 10:29, they only took damage. The log
agrees — damage/heal pairs fire repeatedly while health oscillates, and there is no death entry at
that time. The first real death was `DiromGPT was shot by Skeleton` at 10:37:37. Coordinates
printing as `null,null,null` in a script was my own variable-naming mistake (`position_x` instead
of `event_position_x`), not a mod defect.

---

**Not all bugs are fixed.** Working now: tick/damage/heal/hunger/death/respawn. Declared but
inert and warned about at registration: onChat, onBlockBreak, onBlockPlace, onAttack,
onPlayerJoin, onPlayerLeave, onJump, onSneak, onSprint, onItemUse, onInventoryChange.

## 2026-11-12 (later) — event handlers leaked and duplicated

### Stopping a script did not stop its events
`Task.stop()` interrupted the thread and cleared player input but left every `EventManager`
registration in place. A `onTick` handler belonging to a stopped script kept printing on every
tick, and starting the script again added a second live copy of the same handler. Registrations are
now dropped by owner in `Task.stop()`; a script that simply finishes goes through `markFinished()`
and keeps its handlers, which is what an `onEvent` subscription depends on.

### Every run of an event script leaked a handler
`OnEventCommand.ownerOf()` fell back to `"script:" + System.identityHashCode(ctx)`. A fresh context
is created per task, so the owner was different on every run, the "replace my own registration"
logic never matched, and handlers accumulated. `Task` now seeds `EVENT_OWNER = "task:<id>"`, which is
stable for the life of the task.

### onPlayerJoin fired twice for the local player
`handleLogin` fired it explicitly for self, and the `ADD_PLAYER` branch of `handlePlayerInfoUpdate`
fired it again for the same uuid (`is_self: true`). Two subscriptions timed two fires produced four
`JOIN` lines per join. Self entries are now skipped in the tab-list branch.

### Live evidence
- `JOIN DiromGPT self=true` printed 4× in 200ms on a single join — 2 subscriptions × 2 fire sites.
- `BREAK Air @ -62,75,-50` — block state was read at `RETURN`, after the break.

### A finishing onEvent task was evicted, orphaning its handler
`TaskManager.tick()` drops finished tasks after 20s. An `onEvent` script finishes the instant it has
registered, so the task disappeared from the list while its handler stayed live. The event kept
firing and the task list showed `total: 0`, leaving the user no way to stop it. Finished tasks that
still own a registration are now retained; `EventManager.hasRegistrationsForOwner` drives the check.

### Live confirmation of all six events (JAR 11:40, client 11:40)
| Event | Evidence |
|---|---|
| `onChat` | `CHAT[player] kashub chat test`, `CHAT[system] ...` |
| `onBlockBreak` | `BREAK Grass Block @-29,85,-9`, `BREAK Short Grass @-30,80,-19` — real names, not `Air` |
| `onBlockPlace` | `PLACE White Wool` |
| `onAttack` | `ATTACK Sheep player=false`, `ATTACK Zombie player=false` |
| `onPlayerJoin` | `JOIN DiromGPT self=true` — exactly one line per join |
| `onPlayerLeave` | `LEAVE DiromGPT self=true` at 11:36:41 |

Two independent `onChat` subscriptions both fired on the same message (`CHAT2[...]` + `T9 ...`),
confirming handlers do not overwrite each other.

### The last five WIP events are now real
`onJump`, `onSneak`, `onSprint`, `onItemUse`, `onInventoryChange` were declared and registerable but
had no fire site — same lie as the six before them, only quieter because registration warned.

- `onJump` / `onSneak` / `onSprint` are read from `player.input` in `EventManager.tick()`. Jump is
  edge-triggered on the input bit so holding space reports one jump; sneak and sprint report both
  transitions with an `is_*` flag.
- `onItemUse` hooks `MultiPlayerGameMode.useItem` at RETURN, filtered by `consumesAction()` so a
  whiffed right-click does not report. It covers eating, pearls, bows — uses that never hit a block
  face and therefore never reach `useItemOn`.
- `onInventoryChange` hooks `handleContainerSetSlot` and `handleContainerSetContent` and reports
  `container_id` plus `own_inventory` (id 0), so a script can ignore chests and crafters.

`WIP_EVENTS` is now empty. The static test `implementedEventsAreActuallyFired` derives names from
`EVENT_ON_*` constants, which turned `EVENT_ON_ITEMUSE` into `onItemuse`; it now resolves the name
against the registry so a constant cannot hide a missing hook.

### Three more bugs found by actually running the new events

1. **`onJump` never fired.** It read `player.input.jumping`, but `player.jump()` calls
   `jumpFromGround()` and never touches that bit — so the exact API a script would use produced no
   event. Now detected from leaving the ground with upward velocity above 0.3 and below a real
   jump's 0.42, which also ignores step-ups and swimming.
2. **`onSneak` ignored scripted sneaking.** `isShiftKeyDown()` reads the physical key while
   `player.input("sneak", "press")` sets `input.shiftKeyDown`. Both are checked now.
3. **The validator accepted unknown events.** `POST /api/validate` reported `onEvent onNonsense` as
   `valid: true` because it only matched the *shape* of the line. That is the same silent lie the
   event registry was fixed to stop telling, just one layer up. It now resolves the name against
   `EventManager.getAvailableEvents()` and errors on anything unknown.

`ValidateEndpointTest` pins all three: unknown name errors, every advertised event validates clean,
and an unclosed brace still errors. Full suite is 90/90.

### All five new events confirmed live (JAR 12:09)
| Event | Evidence |
|---|---|
| `onJump` | 6x `JUMP 78.42` rising to `79.42` — takeoff captured, not the input bit |
| `onSneak` | 6x `SNEAK true` / `SNEAK false` — both edges |
| `onSprint` | `SPRINT true` 12:12:44 -> `SPRINT false` 12:12:49 |
| `onItemUse` | 3x `ITEMUSE Raw Chicken` while eating |
| `onInventoryChange` | `INV slot=14 own=true Steak`, `INV slot=36 own=true Steak`, `Air` on empty |

`onInventoryChange` reports both directions (an item appearing and the slot emptying), and every
sample has `own=true`, so chest traffic is distinguishable.

### Pause was a label, not a pause
`POST /api/tasks/{id}/pause` set `state = PAUSED` and answered "Task 6 paused" while the loop kept
printing 7 lines per 3 seconds - full speed. Nothing on the execution path ever read the flag:
`wait()` was a bare `Thread.sleep`, and neither `while` nor `for` checked state.

Fixed with `Task.awaitIfPaused()`, a ThreadLocal lookup of the running task that `wait()`,
`while` and `for` call each iteration. The task registers itself in `execute()` and clears the
ThreadLocal in a `finally`. It polls every 50ms rather than using a monitor so that Stop, which
arrives on the API thread, still kills a paused script.

`TaskPauseTest` holds all three properties: a paused loop stops advancing, resume continues it, and
a paused task can still be stopped. Full suite 93/93.
Confirmed live (JAR 12:18, client 12:19): a `while (true)` loop printing every 400ms produced
+8 lines per 3s while running, **+0 lines over 4s while paused**, +8 again after resume, and +0
after stop. Pause now blocks execution instead of relabelling it.

## Launcher bridge bugs (found while driving the client through its API)

1. **`disconnect` reports success and does nothing.** `POST /api/bot/disconnect` answers
   `{"ok": true, "status": "disconnected"}` while `status` still says `in_game: true` at the same
   coordinates. `doDisconnect` wraps the reflective `Minecraft.disconnect(...)` call in
   `catch (Throwable ignored)`, so an unresolvable method or an exception is indistinguishable from
   success. It should resolve the method once, log when it cannot, and fail the RPC.
2. **`connect_server` blocks the render thread and freezes the game.** The RPC runs
   `ConnectScreen.startConnecting(...)` on whatever thread handles the message, and the connect
   screen spins its own loop on the render thread; the log stops at
   `Connecting to server 'localhost:14885'...` and the client stops responding entirely — even
   `/api/bot/status` times out. The call has to be marshalled onto the client thread and return
   immediately, with progress reported by polling `status`.

Note: `connect_server` is a multiplayer connect, so it is not a way into a single-player world —
the instance boots straight into the world anyway.

## Pathfinding: stuck detection was declared but never armed

`PathfindingService` had `stuckTicks` and `STUCK_THRESHOLD = 40`, but nothing incremented or read
them. A player wedged on terrain therefore stopped moving while the navigation kept reporting
itself active — live test: `moveTo` went to `(-51.8, 72.0, -55.4)` and sat there for 45+ seconds
with no log line at all.

First attempt at a fix measured per-tick displacement and did not work either: a player pressed
against a block keeps jumping, and a jump moves far more than the 0.05-block threshold every tick,
so the counter reset constantly. The working rule measures **progress towards the target**: track the
closest approach and re-plan once when it stops improving for 2 s.

Live result after the fix, same target that used to hang:
```
[12:53:45.733] [Pathfinding] No progress for 2s at class_2338{x=-52, y=72, z=-56} - re-planning
[12:53:46.005] [Pathfinding] No alternative path - stopping
```
The player still could not reach that target — it was at the bottom of a pit — but it now fails
loudly and quickly instead of hanging forever. Pathfinding itself is confirmed working on walkable
ground: a 5-block `moveTo` reached in 1 s with
`[Pathfinding] Reached! DistSq: 0.9505 <= 1.0000`.

`StuckDetectionTest` pins the rule: bouncing in place trips it, steady progress never does, drifting
away trips it, and sub-0.01 jitter does not count as progress.

## A second client silently loses its API (BindException is swallowed)

Launching while an old game process still holds port 25566 makes the new client fail to bind:
```
[12:39:53] [Render thread/ERROR]: Failed to start Kashub API Server
java.net.BindException: Address already in use
    at kasperstudios.kashub.api.server.KashubAPIServer.start(KashubAPIServer.java:68)
```
Meanwhile the same log prints `Kashub 1.0.0-FSR initialized successfully!`, and the mod runs on with
no API at all — `curl` to 25566 gets nothing, which reads exactly like "the mod is not loaded". Two
launches in a row while testing produced this and cost a full restart cycle to diagnose. The
launcher should refuse to start a second instance on the same port; the mod at minimum should make
the failure impossible to miss rather than logging one ERROR line next to a success message.

## KasHub MCP server: three tools that returned nothing useful

Live protocol test (JSON-RPC over stdio against a running client) found the MCP server working at
the transport level — `initialize` and `tools/list` answered, and `execute_kashub_code` really ran
code in-game: `MCP-HELLO -48.09582847891516` in the script log — but three of the four tools were
broken:

1. **`list_scripts` returned an empty string.** It read `PROJECT_ROOT` non-recursively, but KasHub
   keeps user scripts in `run/config/kashub/scripts/`, so a checkout with 18 scripts reported none.
   Now walks the script dirs recursively (depth ≤ 4), skipping `node_modules`/`build`.
2. **`get_logs` read a stale file.** It defaulted to `run/logs/latest.log` — a log left behind by an
   in-repo dev client on 11 Nov — while the running instance writes to its own instance directory.
   It now picks the newest existing candidate (instance log first), and prints which file it read.
3. **`scan_target_peripheral` returned the string `"Command sent"`.** `sendWsCommand` resolved
   immediately for every command type except `launch`/`stop_all`, throwing away the server's reply.
   The server does answer (`debug_peripheral_response`), so the wait is now uniform and a
   non-JSON frame is returned as `{raw: ...}` instead of crashing.

After the fixes, same live client: `list_scripts` lists 18 scripts, `get_logs` reports
`# ~/.unai/minecraft/instances/kvr-test-1.21.1/logs/latest.log`, and `scan_target_peripheral`
returns real data (`grass_block` at `-57, 74, -50` plus a proper error for the empty block).

## VS Code debugger: breakpoints were stored and never consulted

The DAP adapter sent `set_breakpoints`, the WebSocket server called
`DebugManager.setBreakpoints(...)`, `DebugManager.shouldPause(...)` implemented the whole rule set
(enabled flag, hit conditions, conditionals, logpoints, step modes) — and **nothing ever called
`shouldPause`**. `Interpreter.execute()` advanced `ctx.setCurrentLine(i)` and ran the line
unconditionally, so every "debug session" ran to completion and looked like a debugger that simply
ignored you.

Wired the check into the interpreter loop, before the line runs:

```
if (ctx.shouldDebugPause()) {
    ctx.awaitDebugResume();
}
```

`Context.shouldDebugPause()` resolves the running task from the thread-local already set by
`Task.execute()` (a new `Task.getCurrent()`), so the check costs nothing when nothing is debugged.
`Context.awaitDebugResume()` polls every 50 ms, so Stop still wins over a pause.

Live proof — breakpoint on line 3, resume sent 6 s later:

```
[17:58:50.145] Debug: shouldPause? id=1 script='bp4.kh' line=3 bpFiles=[bp4.kh]
[17:58:56.145] [Script] L3BP          <- exactly at resume, 6s later
[17:58:56.146] Debug: shouldPause? id=1 script='bp4.kh' line=4 bpFiles=[bp4.kh]
[17:58:56.147] [Script] L4
```

`BreakpointTest` covers it: a breakpoint stops execution before its line runs, an empty breakpoint
list runs the whole script, a breakpoint filed under another script name does not fire, Stop breaks
out of a pause immediately, and outside a task nothing pauses.
