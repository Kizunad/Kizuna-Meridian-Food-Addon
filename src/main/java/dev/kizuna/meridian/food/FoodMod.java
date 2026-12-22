package dev.kizuna.meridian.food;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemLore;

/** 登记吃食、茶、酒和它们的创造标签页。全部是原版式的食物，不带额外效果。 */
public final class FoodMod implements ModInitializer {
    public static final String MOD_ID = "meridian_food";
    public static final Identifier TAB = id("food");
    private static final int STACK = 16;
    private static final Map<FoodKind, Item> ITEMS = new EnumMap<>(FoodKind.class);

    @Override
    public void onInitialize() {
        for (FoodKind kind : FoodKind.values()) {
            Identifier id = id(kind.path());
            ITEMS.put(kind, Registry.register(BuiltInRegistries.ITEM, id,
                    new Item(properties(kind).setId(ResourceKey.create(Registries.ITEM, id)))));
        }
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB, FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.meridian_food"))
                .icon(() -> new ItemStack(item(FoodKind.BAOZI)))
                .displayItems((context, output) -> ITEMS.values().forEach(output::accept))
                .build());
    }

    public static Item item(FoodKind kind) {
        return ITEMS.get(kind);
    }

    private static Item.Properties properties(FoodKind kind) {
        var food = new FoodProperties.Builder().nutrition(kind.nutrition()).saturationModifier(kind.saturation());
        var properties = new Item.Properties().stacksTo(STACK)
                .component(DataComponents.LORE, new ItemLore(List.of(
                        Component.translatable("item." + MOD_ID + "." + kind.path() + ".description")
                                .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false)))));
        if (kind.drink()) {
            // 喝用原版的喝：动作、声音、时长都是公共饮食那一套，不饿也能喝。
            return properties.food(food.alwaysEdible().build(), Consumables.DEFAULT_DRINK);
        }
        if (kind.bowl()) {
            properties.usingConvertsTo(Items.BOWL);
        }
        return properties.food(food.build());
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
