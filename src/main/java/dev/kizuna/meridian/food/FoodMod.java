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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** 登记吃食、茶、酒、食具和它们的创造标签页。吃喝全是原版式的食物，不带额外效果。 */
public final class FoodMod implements ModInitializer {
    public static final String MOD_ID = "meridian_food";
    public static final Identifier TAB = id("food");
    private static final int STACK = 16;
    private static final Map<FoodKind, Item> ITEMS = new EnumMap<>(FoodKind.class);
    private static final Map<Tableware, Block> TABLEWARE = new EnumMap<>(Tableware.class);

    @Override
    public void onInitialize() {
        var served = new EnumMap<FoodKind, Block>(FoodKind.class);
        for (Tableware kind : Tableware.values()) {
            Identifier id = id(kind.path());
            var block = Registry.register(BuiltInRegistries.BLOCK, id, new TablewareBlock(kind,
                    BlockBehaviour.Properties.of().instabreak().noCollision().noOcclusion().sound(kind.sound)
                            .pushReaction(PushReaction.DESTROY).setId(ResourceKey.create(Registries.BLOCK, id))));
            TABLEWARE.put(kind, block);
            if (kind.served != null) {
                served.put(kind.served, block);
                continue;
            }
            Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block, new Item.Properties()
                    .useBlockDescriptionPrefix().setId(ResourceKey.create(Registries.ITEM, id))
                    .component(DataComponents.LORE, lore("block", kind.path()))));
        }
        for (FoodKind kind : FoodKind.values()) {
            Identifier id = id(kind.path());
            var properties = properties(kind).setId(ResourceKey.create(Registries.ITEM, id));
            var block = served.get(kind);
            ITEMS.put(kind, Registry.register(BuiltInRegistries.ITEM, id,
                    block == null ? new Item(properties) : new BlockItem(block, properties)));
        }
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB, FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.meridian_food"))
                .icon(() -> new ItemStack(item(FoodKind.BAOZI)))
                .displayItems((context, output) -> {
                    ITEMS.values().forEach(output::accept);
                    TABLEWARE.forEach((kind, block) -> {
                        if (kind.served == null) {
                            output.accept(block);
                        }
                    });
                })
                .build());
    }

    public static Item item(FoodKind kind) {
        return ITEMS.get(kind);
    }

    public static Block block(Tableware kind) {
        return TABLEWARE.get(kind);
    }

    private static ItemLore lore(String type, String path) {
        return new ItemLore(List.of(Component.translatable(type + "." + MOD_ID + "." + path + ".description")
                .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))));
    }

    private static Item.Properties properties(FoodKind kind) {
        var food = new FoodProperties.Builder().nutrition(kind.nutrition()).saturationModifier(kind.saturation());
        var properties = new Item.Properties().stacksTo(STACK)
                .component(DataComponents.LORE, lore("item", kind.path()));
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
