# kaleidoscope_cuisine

Аддон к **Kaleidoscope Cookery** (Minecraft 1.21.1, NeoForge, Java 21). Превращает готовку в систему «свободных» блюд: игрок сам
выбирает, режет и готовит ингредиенты, а мод считает готовность каждого слота отдельно (сырое, готово, пережарено, сгорело),
штрафы, питательность, эффекты и название блюда. Есть бренды игроков, консервация, соки и жир, напитки и десерты «Бриза»,
специи, достижения. Ассеты и рецепты самого Kaleidoscope Cookery не копируются: на них только ссылки по namespace.

## Принципы
- Вся готовность считается в `cook/` (шкала 0..140: готово с 90, идеал 90..110, сгорело с 140); станции только вызывают её.
- Вок и горшок Kaleidoscope расширяются миксинами, котёл, Таз, «Бриз», Порт-Гриль, Спецмол это отдельные блоки мода.
- Комментарии и сообщения на русском, lang в `ru_ru.json` и `en_us.json` обновляются парой.
- В архивах отдаётся только `src/`, никаких gradle-файлов и `neoforge.mods.toml`.

## Код `src/main/java/com/example/kaleidoscopecuisine`
- `init/`: регистрации (блоки, предметы, BlockEntity, меню, звуки, компоненты, теги, вкладка) и конфиг `CuisineConfig`.
- `cook/`: ядро готовки: `CookingModel` (пороги и время), `SlotCooking` (прогресс слотов, штрафы), `CustomDish` (сборка блюда),
  жидкости (`Liquid*`), `FoodEffects`, справочник описаний `CookingLore`, эффект «Тепло» `QualityWarmth`.
- `mixin/`: правки вока (`PotBlockEntityMixin`, `PotBlockMixin`), горшка, доски, поршня, котла; `mixin/client/` их отрисовка.
- `block/`: блоки и их BlockEntity: котёл и покрытый котёл/вок, Таз, «Бриз» (`Juicer*`), Порт-Гриль, Спецмол, стол комиссара.
- `item/`: Блюдо, банка с консервами, соусы, специи и Спецмол, продукты «Бриза», вафля, нарезка.
- `juice/`: сок и жир (`JuiceHelper`) и рецепты «Бриза» (`BreezeRecipes`).
- `modifier/`: свойства ингредиентов из датапаков (`ingredient_modifiers`): предметы, теги, ключевые слова.
- `data/`: данные компонентов (DishInfo, BreezeInfo, LiquidFlavor, SpiceType, ...), `effect/`: три эффекта еды.
- `branding/`: бренды игроков, сохранение, команда `/brand delete|remove`; `naming/`: названия блюд.
- `advancement/`: выдача достижений кодом; `event/`: события игры; `network/`: пакеты; `recipe/`: рецепт консервации.
- `client/`: HUD готовности (`PotHud`, `RadialProgress`, `CookingDial`), экраны, рендеры, цвета; `compat/jei/`: категории JEI;
  `util/`: фильтры ингредиентов, перенос данных котла.

## Ресурсы `src/main/resources`
- `assets/kaleidoscope_cuisine/`: `blockstates`, `models`, `textures`, `lang`, `sounds` и `sounds.json`.
- `data/kaleidoscope_cuisine/`: `recipe`, `tags/item` (в том числе чёрный список ингредиентов и начинки), `loot_table`,
  `advancement` (9 достижений), `ingredient_modifiers` (в том числе `default_keywords.json`), `data_maps`.
- `kaleidoscope_cuisine.mixins.json`: список миксинов.

## Сборка выдачи
Сравнить дерево с прошлым архивом, упаковать только изменённые файлы как `src/...`, отдельно перечислить файлы на удаление.
 Note for Kaleidoscope Cookery 1.8.0+: QualityUtils no longer has hasQuality/getQuality/setQuality/modifyFoodProperties; always use our com.example.kaleidoscopecuisine.util.CookeryQualityHelper instead.