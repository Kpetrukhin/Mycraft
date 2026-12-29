# MyCraft v1.2

**3D-песочница в стиле Minecraft для кнопочных телефонов Nokia (Java ME / CLDC 1.1 / MIDP 2.0)**  
**A Minecraft-inspired 3D voxel sandbox for Nokia feature phones (Java ME / CLDC 1.1 / MIDP 2.0)**

[🇷🇺 Русский](#русский) · [🇬🇧 English](#english)

---

<a name="русский"></a>
## 🇷🇺 Русский

### О проекте

**MyCraft** — это нативная 3D-игра-песочница на платформе **Java ME (J2ME)**, созданная специально для классических кнопочных телефонов Nokia (Series 40 и Symbian). Проект написан на чистом **Java 1.3 (CLDC 1.1 / MIDP 2.0)** без сторонних библиотек и оснащён собственным программным 3D-движком (`Renderer3D`), процедурной генерацией трёх измерений, физикой жидкостей, крафтом, печкой, сундуками, мобами, битвой с Эндер Драконом и сжатым хранением миров в **RMS (RecordStore)**.

- **Название MIDlet:** `MyCraft`
- **Версия:** `1.2`
- **Автор:** `Kpetrukhin`
- **Точка входа:** `MainMidlet`
- **Платформа:** `CLDC-1.1` / `MIDP-2.0`

---

### Основные возможности

- **Три полноценных измерения:**
  - **Обычный мир (Overworld):** плавные холмы, извилистая река с песчаными берегами и глиняным дном, подземные пещеры (часть с выходом на поверхность), жилы руд (уголь, железо, алмазы), гравий, лава, высокая трава, дубы и берёзы (гарантированно минимум 2 дуба на карту), а также подземная комната портала в Энд.
  - **Ад (Nether):** потолок и дно из бедрока, ландшафт из незерака, море лавы, залежи незер-золота и незер-кварца, гравий, колонны (в мирах от `20×20`), а также **Адская крепость** (генерируется всегда независимо от размера мира) с арками, мостом, спавнером ифритов и сундуком крепости (16 Жемчугов Края).
  - **Энд (The End):** парящий остров из эндерняка (минимум `40×40`), 8 обсидиановых башен `3×3` разной высоты (`4–8` блоков) с бедроком и **Кристаллами Края** на вершине, центральный обратный портал и босс — **Эндер Дракон**.
- **Два игровых режима:**
  - **Выживание (Survival):** здоровье (20 HP), голод (20 ед.), защита от брони, урон от падения, огня/лавы, кактусов и враждебных мобов, добыча блоков, крафт, фермерство, сохранение или выпадение инвентаря при смерти (`keepinventory`).
  - **Творческий (Creative):** бесконечные блоки и предметы (отдельные вкладки «Блоки» и «Вещи»), мгновенная ловля предметов в корзину `[X]`, полёт по двойному нажатию `8`.
- **Программный 3D-рендерер с оптимизациями:**
  - Кэшированный **Flood-Fill (occlusion culling)** от позиции камеры — скрытые пещеры и подземные толщи отсекаются до отрисовки.
  - **Greedy Meshing** со штампами кадра для ближних граней и дальних **LOD**-блоков.
  - Масштабирование разрешения 3D-буфера (`10%`, `15%`, `25%`, `50%`, `100%`) и независимый масштаб HUD (`50%–300%`).
  - Динамический цикл дня и ночи (`0–24000`) с «ленивым» пересчётом освещения и палитры неба.
  - Отдельные настройки дальности текстурирования и дальности ЛОДов (`2–256`).
  - Предварительно выделенные буферы без лишних аллокаций в игровом цикле (минимизация пауз сборщика мусора на Nokia).
- **Динамическая физика жидкостей и блоков:**
  - Вода (растекание на 7 блоков) и лава (растекание на 4 блока) с поиском ближайшего спуска.
  - Реакции воды и лавы: **обсидиан** (источник лавы + вода), **камень** (источник воды + текучая лава), **булыжник** (текучая вода + текучая лава).
  - Бесконечные источники воды (2+ стоячих соседа на одном уровне над твёрдым блоком).
  - Осыпание песка и гравия, рост пшеницы (4 стадии) на сухой и влажной пашне, двери (открытие/закрытие), лестницы, факелы, стекло, кактусы, паутина, саженцы дуба, огонь от огнива.
- **Инвентарь, крафт, печка и сундуки:**
  - Сумка на **30 слотов** (включая 10 слотов двойного бара и 5 активных слотов хотбара) + 4 слота брони.
  - Встроенный крафт **2×2** в инвентаре и расширенный **3×3** на верстаке.
  - **Печка** с индикаторами горения топлива и прогресса переплавки; горящая печка меняет лицевую текстуру на анимированный огонь и ориентируется по направлению игрока.
  - **Сундуки (5×7 = 35 слотов)** с сохранением содержимого и ориентацией по направлению установки.
- **Спавнеры мобов:**
  - Прозрачная решётка с вращающейся мини-моделью моба внутри.
  - Нажатие яйцом призыва по спавнеру меняет тип призываемого моба.
- **Чат, команды и автодополнение:**
  - Ввод сообщений и чит-команд с подсказками и автодополнением.

---

### Шаблоны генерации мира

При создании мира доступны три шаблона и настраиваемый размер от `8×8` до `256×256` (высота всегда `H = 56`):

| Шаблон | Описание |
| --- | --- |
| **Обычный (Normal)** | Холмы, река с песком и глиной, пещеры, руды, деревья, высокая трава и комната портала в Энд. |
| **Плоский (Flat)** | Слои `bedrock:1,stone:10,dirt:3,grass:1`. |
| **Кастом (Custom)** | Произвольная строка слоёв формата `имя_блока:высота,...` (например: `bedrock:1,stone:8,sandstone:4,sand:2`). |

---

### Управление

#### В игре
| Клавиша | Действие |
| --- | --- |
| **Стрелки / крестовина** | Поворот камеры (в режиме «Зажатие» — плавный, в режиме «Тыканье» — шагом) |
| **`2` / `5` / `4` / `6`** | Движение: вперёд / назад / влево / вправо |
| **`8`** | Прыжок (подъём в воде, на лестнице и в паутине) · **Двойное нажатие в Creative** — включить/выключить полёт |
| **`0`** | Приседание (защищает от падения с края блока) · В полёте — спуск вниз |
| **`1` (удержание)** | Ломать блок / атаковать моба / разрушать кристалл Края |
| **`3`** | Использовать / поставить блок / открыть дверь, верстак, печку, сундук / выстрелить из лука / съесть еду / бросить или вставить Око Края / зажечь огнивом / вылить или зачерпнуть жидкость ведром |
| **`7` / `9`** | Предыдущий / следующий слот хотбара |
| **`*`** | Открыть инвентарь |
| **`#`** | Меню паузы (с автосохранением данных игрока) |
| **Правая софт-клавиша** | Открыть чат и команды |

#### В инвентаре, верстаке, печке, сундуке и меню
| Клавиша | Действие |
| --- | --- |
| **Стрелки** | Навигация по слотам и пунктам меню |
| **`1` / `3`** | Переключение вкладок инвентаря (Сумка / Блоки / Вещи / Крафт / Броня) |
| **`7` / `9`** | Выбор активного слота нижней панели (10 слотов) |
| **`OK` / `5`** | Взять/положить/обменять предмет, выбрать пункт меню |
| **`OK` / `5` (удержание в сумке)** | Выбросить предмет из слота (с индикатором заполнения) |
| **`*`** | В списке миров — удалить выбранный мир · В окнах игры — закрыть |
| **`#`** | Назад / закрыть окно |
| **Правая софт-клавиша (в чате)** | Вставить подсказку автодополнения |
| **`5` (в чате)** | Отправить сообщение / команду |

---

### Мобы и сущности

| Сущность | Тип | HP | Дроп при убийстве | Особенности |
| --- | --- | --- | --- | --- |
| **Курица** (`chicken`) | Мирный | 4 | Сырая курятина, перо (50%) | Бродит по миру, спавнится в обычном мире |
| **Свинья** (`pig`) | Мирный | 10 | Сырая свинина | Бродит по миру, спавнится в обычном мире |
| **Зомби** (`zombie`) | Враждебный | 20 | Гнилая плоть | Преследует и атакует в ближнем бою |
| **Скелет** (`skeleton`) | Враждебный | 20 | Кость, стрела (50%) | Стреляет стрелами с дистанции |
| **Ифрит / Блейз** (`blaze`) | Враждебный | 20 | — | Летает, обитает в спавнерах Адской крепости |
| **Магма-куб** (`magma`) | Враждебный | 16 | Сгусток магмы | Прыгающий враждебный моб |
| **Эндермен** (`enderman`) | Нейтральный | 40 | Жемчуг Края | Высота 2.4 блока, умеет телепортироваться |
| **Паук** (`spider`) | Враждебный | 16 | Нить | Широкий хитбокс, перезарядка паутины |
| **Кристалл Края** (`crystal`) | Особый | 1 | — | Ставится только на обсидиан или бедрок; лечит Эндер Дракона (`+2 HP`) |
| **Эндер Дракон** (`dragon`) | Босс | 100 | Открывает портал Энда | Летает над островом, садится в центр, отображается босс-бар |

---

### Крафт и переплавка

#### Сетка 2×2 (инвентарь) и 3×3 (верстак)
- **Переработка:** Дуб → 4 дуб. доски · Берёза → 4 берёз. доски · Железный блок → 9 слитков · Алмазный блок → 9 алмазов · Слиток железа/золота → 9 самородков · Огненный стержень → 2 огненных порошка.
- **Базовые рецепты 2×2:** 2 доски (вертикально) → 4 палки · 4 доски → Верстак · Уголь/древ. уголь + палка → 4 факела · 4 песка → Песчаник · 4 песчаника → 4 гладкого песчаника · 4 кирпича → Кирпичный блок · 4 комка глины → Глина · 4 незер-кварца → Кварцевый блок · Слиток железа + кремень → Огниво · Жемчуг Края + огненный порошок → Око Края.

#### Только на верстаке 3×3
- **Блоки и утилиты:** 9 железных слитков → Железный блок · 9 алмазов → Алмазный блок · 9 самородков → Слиток (железо/золото) · 8 булыжника (кольцо) → Печка · 8 досок (кольцо) → Сундук · 3 пшеницы (ряд) → Хлеб · 6 досок (2×3) → Дверь · 7 палок (буква H) → 3 лестницы · 3 железа (V) → Ведро · Лук (палки + нити) · Кремень + палка + перо → 4 стрелы · 8 золотых самородков вокруг яблока → Золотое яблоко.
- **Инструменты и оружие** (дерево, булыжник, железо, золото, алмаз): кирка, топор, лопата, мотыга, меч.
  - Урон мечей: рука `2`, дерево/золото `5`, камень `6`, железо `7`, алмаз `8`.
- **Броня** (железо, золото, алмаз): шлем, нагрудник, поножи, ботинки.
  - Суммарная защита снижает входящий урон по формуле `max(1, урон - (урон * защита) / 25)`.

#### Печка
- **Переплавка:**
  - Булыжник → Камень (`100` тиков)
  - Песок → Стекло (`100` тиков)
  - Бревно (дуб/берёза) → Древесный уголь (`100` тиков)
  - Железная руда / рудное железо → Железный слиток (`100` тиков)
  - Комок глины → Кирпич (`100` тиков)
  - Сырая свинина → Жареная свинина (`100` тиков)
  - Сырая курятина → Жареная курятина (`80` тиков)
- **Топливо:** уголь / древесный уголь (`800` тиков), бревно (`200`), доски (`100`), палка (`50`).

---

### Команды чата и игровые правила

Для выполнения команд необходимо включить **«Читы»** в настройках.

| Команда | Описание |
| --- | --- |
| `/gm <0\|1\|s\|c\|survival\|creative>` | Переключение режима игры (Выживание / Творческий) |
| `/time set <0-24000>` | Установка времени суток (`0` — утро, `6000` — день, `13000` — вечер, `18000` — ночь) |
| `/give <имя_или_ID> [кол-во]` | Выдача блока или предмета (1–64), поддерживаются алиасы (напр. `cobble`, `wood`, `crystal`) |
| `/summon <моб> [кол-во]` | Призыв моба (1–64) на латинице или кириллице (`chicken`/`курица`, `dragon`/`дракон` и др.) |
| `/gamerule entitycount <2-256>` | Лимит одновременно активных сущностей |
| `/gamerule keepinventory <true\|false>` | Сохранение инвентаря и брони после смерти |

---

### Настройки

- **Звук:** ВКЛ / ВЫКЛ
- **Показ FPS:** ВКЛ / ВЫКЛ
- **Разрешение 3D:** `10%` / `15%` / `25%` / `50%` / `100%`
- **Размер HUD:** `50%–300%`
- **Дальность текстур:** `2–256` блоков
- **Дальность ЛОДов:** `2–256` блоков
- **Камера:** Зажатие / Тыканье
- **Читы:** ВКЛ / ВЫКЛ (при активной сессии открывает **Меню читов**: время, режим игры, `gamerule`)

---

### Структура проекта и ресурсы

```text
├── META-INF/
│   └── MANIFEST.MF        # Манифест MIDlet (CLDC 1.1 / MIDP 2.0)
├── src/
│   ├── MainMidlet.java    # Точка входа MIDlet, нативный TextBox для ввода текста/чисел
│   ├── GameCanvas.java    # Игровой цикл, физика, ИИ мобов, крафт, печка, сундуки, порталы, ввод
│   ├── Renderer3D.java    # Программный 3D-рендерер, Flood-Fill, Greedy Meshing, LOD, текстуры
│   ├── WorldGen.java      # Генерация миров (Обычный, Ад, Энд), жидкости, RLE/RMS-сохранения
│   ├── Mob.java           # Модель сущностей (10 мобов, дроп предметов, стрелы)
│   └── MenuUI.java        # HUD, босс-бар, меню, инвентарь, чат, команды и автодополнение
├── blocks.png             # Атлас основных блоков (88×96, ячейки 8×8)
├── blocksa.png            # Атлас спецблоков и прозрачных блоков (40×40)
├── items.png              # Атлас иконок предметов (72×72)
├── mobs.png               # Атлас текстур 10 мобов (80×32)
├── player.png             # Спрайт игрока для экрана брони (16×32)
└── wall.png               # Фоновый тайл меню (32×48)
```

---

### Формат сохранений (RMS)

Все данные миров хранятся в едином хранилище `mc_data` (`RecordStore`) с разбиением на записи не более **2048 байт** для совместимости с ограничениями Nokia Series 40:

- `0x10` — заголовок мира (хэш имени FNV-1a, размер карты, имя в UTF-8)
- `0x11` — чанки обычного мира (RLE + 7-битная упаковка)
- `0x12` — данные игрока (104 байта: 30 слотов инвентаря, 4 слота брони, выбранный слот, `keepInventory`, `maxEntities`)
- `0x13` — чанки Ада
- `0x14` — содержимое сундука Адской крепости (77 байт)
- `0x15` — чанки Энда

---

### Сборка и запуск

Для сборки нативного `.jar` MIDlet требуется JDK с поддержкой `-source 1.3 -target 1.3` и библиотеки **CLDC 1.1 / MIDP 2.0** (например, Sun Java Wireless Toolkit 2.5.2, Nokia SDK или MicroEmulator):

1. Скомпилируйте исходники из `src/*.java` с bootclasspath `cldcapi11.jar` и `midpapi20.jar`.
2. Выполните `preverify` для скомпилированных `.class`-файлов.
3. Упакуйте проверенные классы, `META-INF/MANIFEST.MF` и все 6 корневых атласов (`blocks.png`, `blocksa.png`, `items.png`, `mobs.png`, `player.png`, `wall.png`) в архив `MyCraft.jar`.
4. Запустите `MyCraft.jar` на телефоне Nokia или в J2ME-эмуляторе (**KEmulator**, **J2ME Loader** на Android и др.).

---

<a name="english"></a>
## 🇬🇧 English

### About

**MyCraft** is a native 3D voxel sandbox game for **Java ME (J2ME)**, built specifically for classic Nokia feature phones (Series 40 and Symbian). Written in pure **Java 1.3 (CLDC 1.1 / MIDP 2.0)** with zero external dependencies, it features a custom software 3D renderer (`Renderer3D`), procedural generation across three dimensions, fluid physics, crafting, smelting, chests, mobs, an Ender Dragon boss fight, and compressed **RMS (RecordStore)** world persistence.

- **MIDlet Name:** `MyCraft`
- **Version:** `1.2`
- **Vendor:** `Kpetrukhin`
- **Entry Point:** `MainMidlet`
- **Platform:** `CLDC-1.1` / `MIDP-2.0`

---

### Key Features

- **Three Full Dimensions:**
  - **Overworld:** smooth rolling hills, a winding river with sandy banks and clay riverbed, underground caves (some with surface entrances), ore veins (coal, iron, diamond), gravel, lava, tall grass, oak and birch trees (guaranteed at least 2 oaks per world), and an underground End portal room.
  - **Nether:** bedrock floor and ceiling, netherrack terrain, lava sea, nether gold and nether quartz ores, gravel, pillars (in worlds `20×20`+), and a **Nether Fortress** (always generated regardless of world size) complete with arches, bridge, Blaze spawner, and a fortress chest containing 16 Ender Pearls.
  - **The End:** floating end-stone island (minimum `40×40`), 8 obsidian towers (`3×3`, heights `4–8`) topped with bedrock and **End Crystals**, central return portal, and the **Ender Dragon** boss fight.
- **Two Game Modes:**
  - **Survival:** health (20 HP), hunger (20), armor defense, fall/fire/lava/cactus/mob damage, mining, crafting, farming, and configurable death drop (`keepinventory`).
  - **Creative:** unlimited blocks and items (dedicated Blocks & Items tabs), trash slot `[X]`, and flying toggled by double-tapping `8`.
- **Optimized Software 3D Renderer:**
  - Cached **Flood-Fill occlusion culling** from the camera position to skip hidden caves and buried solid blocks.
  - **Greedy Meshing** with per-frame stamps for near faces and distant **LOD** blocks.
  - Adjustable 3D buffer resolution scale (`10%`, `15%`, `25%`, `50%`, `100%`) and independent HUD scaling (`50%–300%`).
  - Dynamic day/night cycle (`0–24000`) with lazy lighting and sky color recalculation.
  - Separate texture render distance and LOD distance settings (`2–256`).
  - Pre-allocated scratch buffers with zero per-frame garbage allocations to keep frame pacing smooth on Nokia hardware.
- **Dynamic Fluid & Block Physics:**
  - Flowing water (7-block spread) and lava (4-block spread) with slope pathfinding toward the nearest drop.
  - Water/lava reactions: **obsidian** (water + lava source), **stone** (water source + flowing lava), **cobblestone** (flowing water + flowing lava).
  - Infinite water sources (2+ adjacent water source blocks at the same height over a solid block).
  - Falling sand and gravel, 4-stage wheat farming on dry/wet farmland, openable doors, ladders, torches, glass, cacti, cobwebs, oak saplings, and flint-and-steel fire.
- **Inventory, Crafting, Furnace & Chests:**
  - **30-slot bag** (including a 10-slot dual bar and 5-slot active hotbar) plus 4 armor slots.
  - Built-in **2×2** crafting grid and **3×3** crafting table.
  - **Furnace** with burn and smelting progress bars; active furnaces switch to a lit front texture and face the player when placed.
  - **Chests (5×7 = 35 slots)** with directional placement and persistent fortress chest storage.
- **Mob Spawners:**
  - Transparent cage block with a spinning miniature mob rendered inside.
  - Using any spawn egg on a spawner changes the mob type it spawns.
- **Chat, Commands & Autocomplete:**
  - In-game chat with command suggestions and tab-like insertion.

---

### World Generation Templates

Worlds can be generated from `8×8` up to `256×256` (fixed height `H = 56`):

| Template | Description |
| --- | --- |
| **Normal** | Hills, river with sand and clay, caves, ores, trees, tall grass, and End portal room. |
| **Flat** | Layered preset: `bedrock:1,stone:10,dirt:3,grass:1`. |
| **Custom** | User-defined layer string using `block_name:height,...` syntax (e.g. `bedrock:1,stone:8,sandstone:4,sand:2`). |

---

### Controls

#### In-Game
| Key | Action |
| --- | --- |
| **D-Pad / Arrows** | Turn camera (smooth in Hold mode, stepped in Tap mode) |
| **`2` / `5` / `4` / `6`** | Move forward / backward / strafe left / strafe right |
| **`8`** | Jump (swim up, climb ladders, rise in cobwebs) · **Double-tap in Creative** to toggle flight |
| **`0`** | Crouch / sneak (prevents falling off block ledges) · Descend while flying |
| **`1` (hold)** | Break block / attack mob / destroy End Crystal |
| **`3`** | Use / place block / toggle door / open workbench, furnace, or chest / shoot bow / eat food / place or throw Eye of Ender / ignite with flint & steel / use bucket |
| **`7` / `9`** | Previous / next hotbar slot |
| **`*`** | Open inventory |
| **`#`** | Pause menu (auto-saves player data) |
| **Right Soft Key** | Open chat and commands |

#### Inventory, Workbench, Furnace, Chest & Menus
| Key | Action |
| --- | --- |
| **D-Pad / Arrows** | Move cursor / navigate options |
| **`1` / `3`** | Switch inventory tabs (Bag / Blocks / Items / Craft / Armor) |
| **`7` / `9`** | Select slot on the bottom dual bar (10 slots) |
| **`OK` / `5`** | Pick up, place, swap item, or confirm selection |
| **`OK` / `5` (hold in Bag)** | Drop item from the selected slot (progress bar indicator) |
| **`*`** | Delete selected world (in Worlds list) · Close overlay |
| **`#`** | Back / close screen |
| **Right Soft Key (Chat)** | Insert highlighted autocomplete suggestion |
| **`5` (Chat)** | Send message / execute command |

---

### Mobs & Entities

| Entity | Alignment | HP | Drops | Notes |
| --- | --- | --- | --- | --- |
| **Chicken** (`chicken`) | Passive | 4 | Raw chicken, feather (50%) | Wanders in the Overworld |
| **Pig** (`pig`) | Passive | 10 | Raw porkchop | Wanders in the Overworld |
| **Zombie** (`zombie`) | Hostile | 20 | Rotten flesh | Chases and melee-attacks the player |
| **Skeleton** (`skeleton`) | Hostile | 20 | Bone, arrow (50%) | Fires arrows from range |
| **Blaze** (`blaze`) | Hostile | 20 | — | Flying mob spawned by Nether Fortress spawners |
| **Magma Cube** (`magma`) | Hostile | 16 | Magma cream | Jumping hostile mob |
| **Enderman** (`enderman`) | Neutral | 40 | Ender pearl | 2.4 blocks tall, teleports around |
| **Spider** (`spider`) | Hostile | 16 | String | Wide hitbox, cobweb cooldown |
| **End Crystal** (`crystal`) | Special | 1 | — | Placed on obsidian or bedrock; heals the Ender Dragon (`+2 HP`) |
| **Ender Dragon** (`dragon`) | Boss | 100 | Activates End return portal | Flies above the island, perches at center, displays boss bar |

---

### Crafting & Smelting

#### 2×2 (Inventory) & 3×3 (Workbench)
- **Conversions:** Oak log → 4 oak planks · Birch log → 4 birch planks · Iron block → 9 ingots · Diamond block → 9 diamonds · Iron/gold ingot → 9 nuggets · Blaze rod → 2 blaze powder.
- **2×2 Recipes:** 2 vertical planks → 4 sticks · 4 planks → Crafting table · Coal/charcoal + stick → 4 torches · 4 sand → Sandstone · 4 sandstone → 4 smooth sandstone · 4 bricks → Brick block · 4 clay balls → Clay · 4 nether quartz → Quartz block · Iron ingot + flint → Flint & Steel · Ender pearl + blaze powder → Eye of Ender.

#### 3×3 Workbench Only
- **Blocks & Utility:** 9 iron ingots → Iron block · 9 diamonds → Diamond block · 9 nuggets → Ingot (iron/gold) · 8 cobblestone ring → Furnace · 8 planks ring → Chest · 3 wheat row → Bread · 6 planks (2×3) → Door · 7 sticks (H shape) → 3 ladders · 3 iron (V shape) → Bucket · Bow (sticks + string) · Flint + stick + feather → 4 arrows · 8 gold nuggets around apple → Golden apple.
- **Tools & Weapons** (wood, cobblestone, iron, gold, diamond): pickaxe, axe, shovel, hoe, sword.
  - Sword damage: hand `2`, wood/gold `5`, stone `6`, iron `7`, diamond `8`.
- **Armor** (iron, gold, diamond): helmet, chestplate, leggings, boots.
  - Damage reduction formula: `max(1, rawDmg - (rawDmg * defense) / 25)`.

#### Furnace
- **Smelting:**
  - Cobblestone → Stone (`100` ticks)
  - Sand → Glass (`100` ticks)
  - Oak / birch log → Charcoal (`100` ticks)
  - Iron ore / raw iron → Iron ingot (`100` ticks)
  - Clay ball → Brick (`100` ticks)
  - Raw porkchop → Cooked porkchop (`100` ticks)
  - Raw chicken → Cooked chicken (`80` ticks)
- **Fuel:** coal / charcoal (`800` ticks), logs (`200`), planks (`100`), stick (`50`).

---

### Chat Commands & Game Rules

Enable **Cheats** in Settings to run slash commands.

| Command | Description |
| --- | --- |
| `/gm <0\|1\|s\|c\|survival\|creative>` | Switch game mode (Survival / Creative) |
| `/time set <0-24000>` | Set world time (`0` morning, `6000` noon, `13000` dusk, `18000` night) |
| `/give <name_or_ID> [count]` | Give a block or item (1–64); supports aliases (e.g. `cobble`, `wood`, `crystal`) |
| `/summon <mob> [count]` | Summon mobs (1–64) using English or Russian names |
| `/gamerule entitycount <2-256>` | Set maximum active entity count |
| `/gamerule keepinventory <true\|false>` | Toggle keeping inventory and armor on death |

---

### Settings

- **Sound:** ON / OFF
- **Show FPS:** ON / OFF
- **3D Resolution:** `10%` / `15%` / `25%` / `50%` / `100%`
- **HUD Size:** `50%–300%`
- **Texture Distance:** `2–256` blocks
- **LOD Distance:** `2–256` blocks
- **Camera Mode:** Hold / Tap
- **Cheats:** ON / OFF (unlocks the in-game **Cheats Menu**: time, game mode, `gamerule`)

---

### Project Structure & Assets

```text
├── META-INF/
│   └── MANIFEST.MF        # MIDlet manifest (CLDC 1.1 / MIDP 2.0)
├── src/
│   ├── MainMidlet.java    # MIDlet entry point & native TextBox input handling
│   ├── GameCanvas.java    # Main loop, physics, mob AI, crafting, furnace, chests, portals, input
│   ├── Renderer3D.java    # Software 3D renderer, Flood-Fill, Greedy Meshing, LODs, atlases
│   ├── WorldGen.java      # World generators (Overworld, Nether, End), fluids, RLE/RMS storage
│   ├── Mob.java           # Entity model (10 mobs, dropped items, arrows)
│   └── MenuUI.java        # HUD, boss bar, menus, inventory screens, chat, commands & autocomplete
├── blocks.png             # Core block texture atlas (88×96, 8×8 tiles)
├── blocksa.png            # Special & alpha block atlas (40×40)
├── items.png              # Item sprite atlas (72×72)
├── mobs.png               # 10-mob texture atlas (80×32)
├── player.png             # Player sprite for the armor screen (16×32)
└── wall.png               # Tiled menu background (32×48)
```

---

### Save Format (RMS)

All worlds are stored in a single `RecordStore` named `mc_data` using records strictly capped at **2048 bytes** for Nokia Series 40 compatibility:

- `0x10` — world header (FNV-1a name hash, world size, UTF-8 display name)
- `0x11` — Overworld chunks (RLE + 7-bit packed)
- `0x12` — player data (104 bytes: 30 inventory slots, 4 armor slots, selected slot, `keepInventory`, `maxEntities`)
- `0x13` — Nether chunks
- `0x14` — Nether Fortress chest contents (77 bytes)
- `0x15` — End chunks

---

### Building & Running

Building the native `.jar` MIDlet requires a JDK supporting `-source 1.3 -target 1.3` along with **CLDC 1.1 / MIDP 2.0** stub APIs (e.g. Sun Java Wireless Toolkit 2.5.2, Nokia SDK, or MicroEmulator):

1. Compile `src/*.java` with `cldcapi11.jar` and `midpapi20.jar` on the bootclasspath.
2. Run `preverify` on the compiled `.class` files.
3. Package the preverified classes, `META-INF/MANIFEST.MF`, and all 6 root atlases (`blocks.png`, `blocksa.png`, `items.png`, `mobs.png`, `player.png`, `wall.png`) into `MyCraft.jar`.
4. Launch `MyCraft.jar` on a compatible Nokia handset or in a J2ME emulator (**KEmulator**, **J2ME Loader** on Android, etc.).
