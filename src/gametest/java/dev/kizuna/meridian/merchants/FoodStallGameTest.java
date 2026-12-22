package dev.kizuna.meridian.merchants;

import com.mojang.authlib.GameProfile;
import dev.kizuna.meridian.food.FoodKind;
import dev.kizuna.meridian.food.FoodMod;
import dev.kizuna.meridian.technique.fabric.testing.RecordingConnection;
import dev.kizuna.meridian.technique.fabric.testing.TestPlayers;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** 铺子能卖：测试掌柜的货单里摆粗茶和馒头，真付铜钱、真拿到货。放在商人的包里才够得着柜台入口。 */
public final class FoodStallGameTest {
    private static final Identifier STALL = Identifier.parse("meridian_food_gametest:stall");
    private static final int PURSE = 20;
    private static final int TEA = 2;
    private static final int MANTOU = 3;

    @GameTest(maxTicks = 100)
    public void aStallSellsTeaAndMantou(GameTestHelper test) {
        var level = test.getLevel();
        var kind = MerchantKinds.get(STALL).orElseThrow(() -> new IllegalStateException("测试茶摊没登记"));
        var post = floor(test, 1);
        var keeper = TownShops.get(level).seat(level, "food@" + UUID.randomUUID(), post, 0, kind).orElseThrow();
        var id = UUID.randomUUID();
        var player = new ServerPlayer(level.getServer(), level, new GameProfile(id, "food_" + id.toString().substring(0, 8)),
                ClientInformation.createDefault());
        TestPlayers.logIn(player, new RecordingConnection(List.of(
                Identifier.parse("kizuna_players_animation:play"), Identifier.parse("kizuna_players_animation:stop"))));
        var spot = floor(test, 2);
        player.setPos(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        player.getInventory().clearContent();
        Item cash = BuiltInRegistries.ITEM.getOptional(Identifier.parse("meridian_currency:copper_cash")).orElseThrow();
        player.getInventory().setItem(0, new ItemStack(cash, PURSE));

        var counter = MerchantsMod.COUNTER;
        counter.greet(player, keeper);
        for (int lot = 0; lot < 2; lot++) {
            press(test, player, ShopCounter.LOOK);
            for (int skip = 0; skip < lot; skip++) {
                press(test, player, ShopCounter.NEXT);
            }
            press(test, player, ShopCounter.ASK);
            press(test, player, ShopCounter.PAY);
            if (lot == 0) {
                counter.greet(player, keeper);
            }
        }
        test.assertTrue(count(player, FoodMod.item(FoodKind.COARSE_TEA)) == 1
                && count(player, FoodMod.item(FoodKind.MANTOU)) == 1, "没买到粗茶和馒头各一份");
        test.assertTrue(count(player, cash) == PURSE - TEA - MANTOU, "付的钱不对，还剩 " + count(player, cash));
        level.getServer().getPlayerList().remove(player);
        keeper.discard();
        test.succeed();
    }

    private static void press(GameTestHelper test, ServerPlayer player, int action) {
        var reply = MerchantsMod.COUNTER.press(player, action);
        test.assertTrue(reply.isEmpty(), "点选没办成：" + reply.map(text -> text.getString()).orElse(""));
    }

    private static BlockPos floor(GameTestHelper test, int x) {
        var pos = test.absolutePos(new BlockPos(x, 1, 1));
        test.getLevel().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        return pos;
    }

    private static int count(ServerPlayer player, Item item) {
        return player.getInventory().countItem(item);
    }
}
