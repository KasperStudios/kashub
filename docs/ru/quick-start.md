# 🚀 Быстрый старт

Освоить Kashub можно за 5 минут. Это руководство научит подготовить «железо» и написать первый скрипт.

## 🛠️ Шаг 0: Доступ

В **творческом режиме**, у **оператора (уровень прав 2+)**, а также при `"accessPolicy": "CASUAL"` в `config/kashub/config.json` доступ к скриптам открыт сразу.

В **выживании** с политикой по умолчанию `SURVIVAL` нужен **нейроимплант**: скрафтите **Neuro-Implant (Tier 1)** и положите его в **Neural Slot** в инвентаре (иконка чипа рядом со слотом левой руки). Имплант и его уровень сохраняются в данных игрока. Подробнее — [Нейроимплант и сканирование](../neural-implant.md).

## 📝 Первый скрипт

Напишем простой скрипт, который показывает информацию об игроке.

### Шаг 1: Откройте редактор
Нажмите `K`, чтобы открыть IDE Kashub.

### Шаг 2: Создайте скрипт
1. Нажмите кнопку **New Script** (или `Ctrl+N`).
2. Назовите файл `hello_world.kh`.

### Шаг 3: Напишите код
Скопируйте этот код в редактор:

```javascript
// Мой первый скрипт Kashub
System.print("Initializing Neural Link...");

// Получаем информацию об игроке
let name = player.getName();
let pos = player.getPos();
let health = player.getHealth();

// Выводим информацию
System.print("Player: " + name);
System.print("Position: " + pos.x + ", " + pos.y + ", " + pos.z);
System.print("Health: " + health);

System.print("Neural Link Stable!");
```

### Шаг 4: Запустите скрипт
Нажмите **F5** или кнопку **Run**. Вывод появится в панели консоли внизу.

## 🤖 Пример: авто-защита

Более сложный скрипт, который автоматически атакует враждебных мобов рядом.

```javascript
System.print("Defense Matrix: ONLINE");

while (true) {
    // Ищем ближайшего враждебного моба в радиусе 10 блоков
    let enemy = vision.nearest("hostile", 10);

    if (enemy != null) {
        System.print("Targeting: " + enemy.id);
        player.lookAt(enemy.pos.x, enemy.pos.y, enemy.pos.z);
        player.attack(enemy);
    }

    // В любом цикле обязательно нужна задержка!
    System.wait(200);
}
```

## 🧠 Ключевые понятия

1. **Объекты**: доступ к системам через `player`, `inventory`, `scanner` и `Terminal`.
2. **Методы**: действия выполняются со скобками, например `player.jump()`.
3. **Циклы**: `while(true)` — для непрерывной автоматизации.
4. **Безопасность**: в каждом цикле используйте `System.wait(ms)`, чтобы не лагало игру.

---

## Что дальше
- **Полный синтаксис**: [справочник по KHScript](khscript-syntax.md).
- **Глубокое сканирование**: [нейроимплант и сканирование](../neural-implant.md).
- **Мост CC:T**: [интеграция с ComputerCraft](../cct-integration.md).
