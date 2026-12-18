package com.example.kaleidoscopecuisine.init;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/**
 * Common config. Modules are switched off with flags only: registration of game objects never depends on the config
 * (otherwise the client and server registries would diverge).
 */
public final class CuisineConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    // ---- Naming ----
    public static final ModConfigSpec.BooleanValue NAMING_ENABLED = B
            .comment("Allow players to name dishes and juices")
            .define("naming.enabled", true);
    public static final ModConfigSpec.BooleanValue ENABLE_JUICE_AND_FAT_NAMING = B
            .comment("Offer the naming screen for juice bottles and liquid fat (false = they skip it)")
            .define("naming.enableJuiceAndFatNaming", false);
    public static final ModConfigSpec.BooleanValue ENABLE_SAUCE_NAMING = B
            .comment("Offer the naming screen for crafted sauces (vegetable sauce, beurre monte, demi-glace)")
            .define("naming.enableSauceNaming", true);
    public static final ModConfigSpec.BooleanValue NAME_RECIPE_DISHES = B
            .comment("Also offer naming for dishes made from Kaleidoscope recipes (false = only for our own custom combinations)")
            .define("naming.nameRecipeDishes", true);
    public static final ModConfigSpec.IntValue MAX_NAME_LENGTH = B
            .comment("Maximum length of a dish or juice name")
            .defineInRange("naming.maxLength", 32, 8, 64);

    // ---- Chopping ----
    public static final ModConfigSpec.BooleanValue CHOPPING_ENABLED = B
            .comment("Cut forms (chunks -> strips -> slices -> julienne -> diced -> minced). Any item the wok accepts can be cut.",
                    "The result stays a regular item but gets the cut_type component (shown in the tooltip).")
            .define("chopping.enabled", true);

    // ---- Dish effects ----
    public static final ModConfigSpec.IntValue MAX_INGREDIENT_EFFECTS = B
            .comment("Maximum number of status effects a dish takes from its solid ingredients.",
                    "Liquids, spices and sauces have their own separate effect slots (one effect each, limited by a hidden 4-point budget).")
            .defineInRange("effects.maxIngredientEffects", 3, 1, 10);

    // ---- Stuffy'n'Funs ----
    public static final ModConfigSpec.BooleanValue ENABLE_STUFFY_AND_FUNS = B
            .comment("Stuffy'n'Funs: prank ingredients (TNT, gunpowder, ender pearl, chorus fruit, shulker shell, turtle scute/helmet)",
                    "trigger hidden effects when a dish with them is eaten (they cannot be cut or juiced, only thrown whole into a vessel; chorus fruit is exempt). Every trigger is attributed to the eating player and logged.",
                    "When false these items cannot be used as cooking ingredients at all.")
            .define("stuffyAndFuns.enableStuffyAndFuns", true);

    // ---- Cooking start ----
    public static final ModConfigSpec.BooleanValue INSTANT_COOK_START = B
            .comment("When true, the wok, the boiling pot and the field cauldron start cooking the moment ingredients are placed over a heat source,",
                    "without a spatula hit or a lid. When false, cooking starts manually (spatula) or automatically when a lid is placed on a wok with water.")
            .define("cooking.instantCookStart", false);

    // ---- Wok (Kaleidoscope Cookery) ----
    public static final ModConfigSpec.BooleanValue FIELD_CAULDRON_ENABLED = B
            .comment("Vanilla cauldron cooks field meals for 6 portions (stir-fry, boiling, simmering under a lid).",
                    "false = vanilla cauldron behaviour.")
            .define("cauldron.enabled", true);
    public static final ModConfigSpec.BooleanValue WOK_ENABLED = B
            .comment("Replace the cooking logic of the Kaleidoscope Cookery wok (cooking percentage, oil, custom dishes).",
                    "false = vanilla Kaleidoscope wok behaviour.")
            .define("wok.enabled", true);
    public static final ModConfigSpec.IntValue OIL_BONUS_SECONDS = B
            .comment("Extra seconds added to the base cooking time when cooking with oil")
            .defineInRange("wok.oilBonusSeconds", 5, 0, 60);
    public static final ModConfigSpec.IntValue NO_OIL_BONUS_SECONDS = B
            .comment("Extra seconds added to the base cooking time when cooking without oil")
            .defineInRange("wok.noOilBonusSeconds", 8, 0, 60);
    public static final ModConfigSpec.IntValue LIQUID_BONUS_SECONDS = B
            .comment("Extra seconds added to the cooking time when a liquid has been poured into the wok")
            .defineInRange("wok.liquidBonusSeconds", 12, 0, 60);
    public static final ModConfigSpec.IntValue MAX_FAT_LAYERS = B
            .comment("How many fat layers fit into the wok (1-3 replace oil, 4 and more turn cooking into deep-frying)")
            .defineInRange("wok.maxFatLayers", 5, 1, 8);
    public static final ModConfigSpec.IntValue TIME_ADJUST_SECONDS = B
            .comment("Adjustment applied to every wok cooking time, in seconds (negative = faster). Does not affect the boiling pot")
            .defineInRange("wok.timeAdjustSeconds", -3, -30, 30);
    public static final ModConfigSpec.IntValue LIQUID_TIME_ADJUST_SECONDS = B
            .comment("Adjustment applied to the extra time for liquids in the wok, in seconds (negative = faster)")
            .defineInRange("wok.liquidTimeAdjustSeconds", -4, -30, 30);
    public static final ModConfigSpec.ConfigValue<List<? extends String>> OILUSE_FLUID_BLACKLIST = B
            .comment("Liquids that cannot be poured into a wok that already holds frying oil (oil acts as a frying catalyst).",
                    "When water is already in the wok, oil is poured in as a liquid ingredient instead (see the beurre monte sauce).")
            .defineListAllowEmpty("wok.oiluse_fluid_blacklist", List.of("minecraft:water"), () -> "minecraft:water", o -> o instanceof String);
    public static final ModConfigSpec.IntValue MIN_STIRS = B
            .comment("Minimum number of stirs per dish. With fewer stirs and no oil the food scorches rapidly toward half-burned once it is cooked,",
                    "and with oil its nutrition is capped (see wok.understirredNutritionCap).")
            .defineInRange("wok.minStirs", 2, 0, 10);
    public static final ModConfigSpec.IntValue UNDERSTIRRED_NUTRITION_CAP = B
            .comment("Nutrition cap (food points) for a dish cooked with oil but stirred fewer times than the minimum")
            .defineInRange("wok.understirredNutritionCap", 3, 0, 20);
    public static final ModConfigSpec.IntValue COOK_SECONDS = B
            .comment("Seconds it takes a dish to reach 100% with regular cuts and without overheating")
            .defineInRange("wok.cookSeconds", 24, 8, 120);
    public static final ModConfigSpec.IntValue FLIP_WINDOW_SECONDS = B
            .comment("Seconds without flipping with the spatula after which the food starts to scorch")
            .defineInRange("wok.flipWindowSeconds", 6, 2, 30);
    public static final ModConfigSpec.DoubleValue OIL_HEAT = B
            .comment("Cooking/burning speed multiplier WITH oil (below 1 = burns slower)")
            .defineInRange("wok.oilHeatMultiplier", 0.8D, 0.2D, 3.0D);
    public static final ModConfigSpec.DoubleValue NO_OIL_HEAT = B
            .comment("Cooking/burning speed multiplier WITHOUT oil (above 1 = burns faster)")
            .defineInRange("wok.noOilHeatMultiplier", 1.8D, 0.5D, 5.0D);
    public static final ModConfigSpec.IntValue MAX_LIQUIDS = B
            .comment("How many liquid layers fit into the wok (the boiling pot always takes any liquids up to its full layer count, see stockpot.waterLayers)")
            .defineInRange("wok.maxLiquids", 4, 1, 8);

    // ---- Boiling pot (Stockpot) ----
    public static final ModConfigSpec.BooleanValue STOCKPOT_ENABLED = B
            .comment("Replace the boiling logic of the Kaleidoscope Cookery stockpot (cooking percentage, evaporation, custom dishes).",
                    "false = vanilla Kaleidoscope stockpot behaviour.")
            .define("stockpot.enabled", true);
    public static final ModConfigSpec.IntValue STOCKPOT_COOK_SECONDS = B
            .comment("Seconds it takes a dish to reach 100% for a 15-second recipe time and regular cuts (the recipe time scales this value)")
            .defineInRange("stockpot.cookSeconds", 40, 10, 300);
    public static final ModConfigSpec.IntValue STOCKPOT_WATER_LAYERS = B
            .comment("Number of water layers in a full pot. Layers evaporate one by one; a dry pot burns the dish")
            .defineInRange("stockpot.waterLayers", 5, 2, 8);
    public static final ModConfigSpec.DoubleValue STOCKPOT_CLOSED_EVAPORATION = B
            .comment("Water evaporation speed with the lid closed (1 = a full pot dries out at about 110% cooked)")
            .defineInRange("stockpot.closedLidEvaporation", 0.6D, 0.1D, 3.0D);
    public static final ModConfigSpec.DoubleValue STOCKPOT_OPEN_EVAPORATION = B
            .comment("Water evaporation speed with the lid open")
            .defineInRange("stockpot.openLidEvaporation", 1.5D, 0.1D, 5.0D);
    public static final ModConfigSpec.IntValue STOCKPOT_EVAPORATION_EXTRA_SECONDS = B
            .comment("Extra seconds each water layer takes to evaporate (added to the calculated interval)")
            .defineInRange("stockpot.evaporationExtraSecondsPerLayer", 3, 0, 120);
    public static final ModConfigSpec.IntValue STOCKPOT_JAM_HONEY_TIME_PERCENT = B
            .comment("How many percent longer jam takes to cook for every honey bottle beyond the first")
            .defineInRange("stockpot.jamExtraHoneyTimePercent", 25, 0, 300);
    public static final ModConfigSpec.IntValue STOCKPOT_MAX_JAM_JARS = B
            .comment("Maximum number of jars that can be scooped from one pot of jam.",
                    "As soon as the last jar is scooped, the pot empties itself and any leftover jam is discarded.")
            .defineInRange("stockpot.maxJamJarsPerPot", 2, 1, 5);

    // ---- Jars ----
    public static final ModConfigSpec.IntValue JAR_MATURE_TICKS = B
            .comment("Base maturing time of a sealed jar in ticks (72000 = 3 Minecraft days, about 25 real minutes).",
                    "A random variance of +-15% is applied so jars mature at slightly different times, like crops.")
            .defineInRange("jar.matureTicks", 72000, 1200, 24000000);

    // ---- Chef skill ----
    public static final ModConfigSpec.BooleanValue ENABLE_CHEF_SKILL = B
            .comment("Hidden chef skill (3 levels, experience from cutting and cooking).",
                    "false = everyone cuts 1 item per hit and can make all sauces; true = levels unlock multi-cut, sauces and dish bonuses.")
            .define("chef.enableChefSkill", false);

    // ---- Juicer ----
    public static final ModConfigSpec.BooleanValue MORE_DIFFICULT_COOK_PROGRESS_BAR = B
            .comment("false: simple radial circle on each cooking slot (gray fills up, turns red when overcooked, black when burned); "
                    + "true: dial with a needle and no zone markers, doneness is judged by eye")
            .translation("kaleidoscope_cuisine.configuration.moreDifficultCookProgressBar")
            .define("moreDifficultCookProgressBar", false);
    public static final ModConfigSpec.BooleanValue ENABLE_INGREDIENT_MODIFIERS = B
            .comment("Datapack ingredient effects (data/<namespace>/ingredient_modifiers): when false, ingredients give no extra effects")
            .translation("kaleidoscope_cuisine.configuration.enableIngredientModifiers")
            .define("enableIngredientModifiers", true);
    public static final ModConfigSpec.BooleanValue JUICER_ENABLED = B
            .comment("Enable the juicer (when false the block stays in the game but does nothing)")
            .define("juicer.enabled", true);

    // ---- Branding (Commissioner's Table) ----
    public static final ModConfigSpec.IntValue BRAND_CREATE_COST = B
            .comment("Emeralds charged for registering a new brand")
            .defineInRange("branding.createCostEmeralds", 30, 0, 2304);
    public static final ModConfigSpec.IntValue BRAND_RENAME_COST = B
            .comment("Emeralds charged for renaming an existing brand (changing the emblem or the text style is free)")
            .defineInRange("branding.renameCostEmeralds", 12, 0, 2304);
    public static final ModConfigSpec.IntValue BRAND_MAX_NAME_LENGTH = B
            .comment("Maximum length of a brand name")
            .defineInRange("branding.maxNameLength", 24, 4, 32);

    public static final ModConfigSpec SPEC = B.build();

    private CuisineConfig() {}
}
