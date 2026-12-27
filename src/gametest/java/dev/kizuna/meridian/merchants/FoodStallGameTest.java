package dev.kizuna.meridian.merchants;

import com.mojang.authlib.GameProfile;
import dev.kizuna.meridian.currency.MerchantOffers;
import dev.kizuna.meridian.currency.MerchantService;
import dev.kizuna.meridian.currency.TradeWire;
import dev.kizuna.meridian.food.FoodKind;
import dev.kizuna.meridian.food.FoodMod;
import dev.kizuna.meridian.technique.fabric.testing.RecordingConnection;
import dev.kizuna.meridian.technique.fabric.testing.TestPlayers;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** 铺子能卖：测试掌柜的货单里摆粗茶和馒头，右键掌柜开交易窗，点货、成交都走真实的包，真付铜钱、真拿到货。放在商人的包里才坐得下掌柜。 */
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
        var connection = new RecordingConnection(List.of(
                Identifier.parse("kizuna_players_animation:play"), Identifier.parse("kizuna_players_animation:stop"),
                TradeWire.Open.TYPE.id(), TradeWire.Reply.TYPE.id(), TradeWire.Close.TYPE.id()));
        TestPlayers.logIn(player, connection);
        var spot = floor(test, 2);
        player.setPos(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        player.getInventory().clearContent();
        Item cash = BuiltInRegistries.ITEM.getOptional(Identifier.parse("meridian_currency:copper_cash")).orElseThrow();
        player.getInventory().setItem(0, new ItemStack(cash, PURSE));

        UseEntityCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, keeper, null);
        var opened = last(connection, TradeWire.Open.class);
        test.assertTrue(opened != null, "右键掌柜没开交易窗");
        var stock = buy(test, player, connection, opened.session(), opened.stock(), FoodKind.COARSE_TEA, 1);
        buy(test, player, connection, opened.session(), stock, FoodKind.MANTOU, 2);
        test.assertTrue(count(player, FoodMod.item(FoodKind.COARSE_TEA)) == 1
                && count(player, FoodMod.item(FoodKind.MANTOU)) == 1, "没买到粗茶和馒头各一份");
        test.assertTrue(count(player, cash) == PURSE - TEA - MANTOU, "付的钱不对，还剩 " + count(player, cash));
        connection.disconnectFromClient();
        keeper.discard();
        test.succeed();
    }

    /** 在窗里点这样吃食、要一份、按成交；返回成交后窗里的货单。 */
    private static TradeWire.Stock buy(GameTestHelper test, ServerPlayer player, RecordingConnection connection,
                                       UUID session, TradeWire.Stock stock, FoodKind food, int sequence) {
        var goods = FoodMod.item(food);
        int index = 0;
        while (index < stock.buy().size() && !stock.buy().get(index).goods().is(goods)) {
            index++;
        }
        test.assertTrue(index < stock.buy().size(), "货单里没有 " + goods);
        send(player, new TradeWire.Pick(session, new MerchantService.Selection(
                stock.version(), MerchantOffers.Page.BUY, index, 1, sequence)));
        var quoted = last(connection, TradeWire.Reply.class);
        test.assertTrue(quoted != null && quoted.sequence() == sequence && quoted.bill().isPresent(), "没报出价：" + goods);
        send(player, new TradeWire.Accept(session, quoted.bill().orElseThrow().branch(), sequence));
        return last(connection, TradeWire.Reply.class).stock();
    }

    private static void send(ServerPlayer player, CustomPacketPayload payload) {
        new ServerboundCustomPayloadPacket(payload).handle(player.connection);
    }

    /** 客人收到的最后一个这种包；没收到为空。 */
    private static <T extends CustomPacketPayload> T last(RecordingConnection connection, Class<T> type) {
        return connection.packets().stream().filter(ClientboundCustomPayloadPacket.class::isInstance)
                .map(packet -> ((ClientboundCustomPayloadPacket) packet).payload())
                .filter(type::isInstance).map(type::cast).reduce((first, second) -> second).orElse(null);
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
