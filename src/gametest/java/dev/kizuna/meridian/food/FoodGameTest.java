package dev.kizuna.meridian.food;

import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import dev.kizuna.meridian.technique.fabric.testing.RecordingConnection;
import dev.kizuna.meridian.technique.fabric.testing.TestPlayers;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 每样都真的吃一遍：动作对、涨的饱食度对、扣一份、碗装的还碗。 */
public final class FoodGameTest {
    private static final int HUNGRY = 4;
    private static final int FULL = 20;
    private static final float TOLERANCE = 1e-4F;

    @GameTest(maxTicks = 100)
    public void everyDishFillsTheExpectedHungerAndIsUsedUp(GameTestHelper test) {
        ServerPlayer player = diner(test);
        for (FoodKind kind : FoodKind.values()) {
            player.getInventory().clearContent();
            player.getFoodData().setFoodLevel(HUNGRY);
            player.getFoodData().setSaturation(0);
            var stack = new ItemStack(FoodMod.item(kind), 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var animation = kind.drink() ? ItemUseAnimation.DRINK : ItemUseAnimation.EAT;
            test.assertTrue(stack.getUseAnimation() == animation, kind + " 的动作不对");
            test.assertTrue(stack.use(player.level(), player, InteractionHand.MAIN_HAND)
                    instanceof InteractionResult.Success && player.isUsingItem(), kind + " 饿着也吃不了");
            player.setItemInHand(InteractionHand.MAIN_HAND, stack.finishUsingItem(player.level(), player));
            player.stopUsingItem();
            test.assertTrue(player.getFoodData().getFoodLevel() == HUNGRY + kind.nutrition(),
                    kind + " 饱食度不对：" + player.getFoodData().getFoodLevel());
            // 脾好的身体会多给饱和度，这里只核不少于物品自己的那份（封顶为当时的饱食度）。
            float expected = Math.min(HUNGRY + kind.nutrition(), kind.nutrition() * kind.saturation() * 2);
            test.assertTrue(player.getFoodData().getSaturationLevel() >= expected - TOLERANCE,
                    kind + " 饱和度不对：" + player.getFoodData().getSaturationLevel());
            test.assertTrue(player.getMainHandItem().is(FoodMod.item(kind))
                    && player.getMainHandItem().getCount() == 1, kind + " 没有只扣一份");
            test.assertTrue(player.getInventory().contains(new ItemStack(Items.BOWL)) == kind.bowl(),
                    kind + " 还碗不对");
            test.assertTrue(player.getActiveEffects().isEmpty(), kind + " 带了状态效果");
        }
        leave(player);
        test.succeed();
    }

    @GameTest(maxTicks = 100)
    public void onlyTeaAndWineGoDownWhenFull(GameTestHelper test) {
        ServerPlayer player = diner(test);
        player.getFoodData().setFoodLevel(FULL);
        for (FoodKind kind : FoodKind.values()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FoodMod.item(kind)));
            player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
            test.assertTrue(player.isUsingItem() == kind.drink(), kind + " 吃饱时能不能用不对");
            player.stopUsingItem();
        }
        leave(player);
        test.succeed();
    }

    @GameTest(maxTicks = 100)
    public void everyItemHasOneTagAndAGuideEntry(GameTestHelper test) {
        // 标签是留给以后合成、烹饪和铺子货单用的口子；图鉴按顺序一样一条，末尾一条用法。
        for (FoodKind kind : FoodKind.values()) {
            var stack = new ItemStack(FoodMod.item(kind));
            long tags = Stream.of("teas", "wines", "dishes").filter(name -> stack.is(tag(name))).count();
            test.assertTrue(tags == 1 && stack.is(tag("dishes")) != kind.drink(), kind + " 的标签不对");
            test.assertTrue(stack.has(DataComponents.LORE), kind + " 没有说明");
        }
        var file = Identifier.parse("meridian_food:dialog/food_guide.json");
        try (var reader = new InputStreamReader(test.getLevel().getServer().getResourceManager().open(file),
                StandardCharsets.UTF_8)) {
            var body = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("body");
            var tableware = Stream.of(Tableware.values()).filter(kind -> kind.served == null).toList();
            test.assertTrue(body.size() == FoodKind.values().length + tableware.size() + 1, "图鉴条数不对：" + body.size());
            for (FoodKind kind : FoodKind.values()) {
                String id = body.get(kind.ordinal()).getAsJsonObject().getAsJsonObject("item").get("id").getAsString();
                test.assertTrue(id.equals("meridian_food:" + kind.path()), "图鉴第 " + kind.ordinal() + " 条不对：" + id);
            }
            for (Tableware kind : tableware) {
                int at = FoodKind.values().length + kind.ordinal();
                String id = body.get(at).getAsJsonObject().getAsJsonObject("item").get("id").getAsString();
                test.assertTrue(id.equals("meridian_food:" + kind.path()), "图鉴第 " + at + " 条不对：" + id);
            }
        } catch (IOException broken) {
            throw new UncheckedIOException(broken);
        }
        var registry = test.getLevel().registryAccess().lookupOrThrow(Registries.DIALOG);
        test.assertTrue(registry.get(Identifier.parse("meridian_food:food_guide")).isPresent(), "图鉴没有登记");
        test.succeed();
    }

    @GameTest(maxTicks = 100)
    public void tablewareStandsOnATableAndFallsWithIt(GameTestHelper test) {
        var table = new BlockPos(3, 1, 3);
        var spot = table.above();
        ServerPlayer player = diner(test);
        for (Tableware kind : Tableware.values()) {
            test.setBlock(table, Blocks.OAK_PLANKS);
            var stack = new ItemStack(FoodMod.block(kind));
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var hit = new BlockHitResult(Vec3.atBottomCenterOf(test.absolutePos(spot)), Direction.UP,
                    test.absolutePos(table), false);
            test.assertTrue(stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(),
                    kind + " 摆不上桌");
            test.assertBlockPresent(FoodMod.block(kind), spot);
            test.assertTrue(player.getMainHandItem().isEmpty(), kind + " 摆下后手里还有");
            test.setBlock(table, Blocks.AIR);
            test.assertBlockPresent(Blocks.AIR, spot);
            test.assertItemEntityPresent(FoodMod.block(kind).asItem(), spot, 2);
            test.assertFalse(FoodMod.block(kind).defaultBlockState()
                    .canSurvive(test.getLevel(), test.absolutePos(spot)), kind + " 能悬空摆");
        }
        leave(player);
        test.succeed();
    }

    @GameTest(maxTicks = 100)
    public void gingerTeaIsDrunkWhereItCannotStand(GameTestHelper test) {
        var wall = new BlockPos(3, 3, 3);
        test.setBlock(wall, Blocks.OAK_PLANKS);
        ServerPlayer player = diner(test);
        var stack = new ItemStack(FoodMod.item(FoodKind.GINGER_TEA));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3.atCenterOf(test.absolutePos(wall)), Direction.NORTH, test.absolutePos(wall), false);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        test.assertTrue(player.isUsingItem() && player.getUseItem().is(FoodMod.item(FoodKind.GINGER_TEA)), "对着墙没喝起来");
        test.assertBlockPresent(Blocks.AIR, wall.north());
        leave(player);
        test.succeed();
    }

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(FoodMod.MOD_ID, name));
    }

    private static ServerPlayer diner(GameTestHelper test) {
        // 走正式登录：原版的假玩家永远算创造模式，核不出扣一份。
        var level = test.getLevel();
        var id = UUID.randomUUID();
        var player = new ServerPlayer(level.getServer(), level, new GameProfile(id, "food_" + id.toString().substring(0, 8)),
                ClientInformation.createDefault());
        TestPlayers.logIn(player, new RecordingConnection(List.of(
                Identifier.parse("kizuna_players_animation:play"), Identifier.parse("kizuna_players_animation:stop"))));
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    private static void leave(ServerPlayer player) {
        player.level().getServer().getPlayerList().remove(player);
    }
}
