package dev.kizuna.meridian.food.clienttest;

import dev.kizuna.meridian.food.FoodMod;
import dev.kizuna.meridian.food.Tableware;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 每件食具拍一遍：第一人称拿着、第三人称前后看、右键摆上桌、绕桌一圈、敲一下收走。每刻一帧。 */
final class TablewareScenes {
    private static final Path FRAMES = Path.of("..", "tableware-frames");
    private static final int WIDTH = 1280;
    private static final int HEIGHT = 720;
    private static final int SETTLE = 40;
    private static final int HOLD = 40;
    private static final int ORBIT = 100;
    private static final double EYE = 1.62;

    private TablewareScenes() { }

    static void film(ClientGameTestContext context, TestServerContext host) throws IOException {
        Files.createDirectories(FRAMES);
        for (var command : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false",
                "gamerule advance_weather false", "time set 3000", "weather clear"}) {
            host.runCommand(command);
        }
        var table = host.computeOnServer(server -> server.overworld()
                .getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(8, 0, 8)));
        host.runOnServer(server -> {
            for (var pos : BlockPos.betweenClosed(table.offset(-6, 0, -6), table.offset(6, 5, 6))) {
                server.overworld().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
            for (var pos : BlockPos.betweenClosed(table.offset(-6, -1, -6), table.offset(6, -1, 6))) {
                server.overworld().setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
            }
            server.overworld().setBlockAndUpdate(table, Blocks.SPRUCE_PLANKS.defaultBlockState());
        });
        context.runOnClient(client -> client.gui.hud.toggle());
        for (Tableware kind : Tableware.values()) {
            film(context, host, table, kind);
        }
        context.runOnClient(client -> client.gui.hud.toggle());
    }

    private static void film(ClientGameTestContext context, TestServerContext host, BlockPos table, Tableware kind) {
        var spot = table.above();
        var surface = Vec3.atBottomCenterOf(spot);
        host.runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            player.setGameMode(GameType.SURVIVAL);
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FoodMod.block(kind)));
        });
        look(host, surface.add(0, -1, 2.4), surface.add(0, .1, 0));
        context.waitTicks(SETTLE);
        for (var camera : CameraType.values()) {
            context.runOnClient(client -> client.options.setCameraType(camera));
            context.waitTicks(4);
            for (int i = 0; i < HOLD; i++) {
                shoot(context, kind, "1-hold-" + camera.ordinal(), i);
            }
        }
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
        context.waitTicks(4);
        for (int i = 0; i < HOLD; i++) {
            if (i == 10) {
                context.runOnClient(client -> client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(surface, Direction.UP, table, false)));
            }
            shoot(context, kind, "2-place", i);
        }
        check(host.computeOnServer(server -> server.overworld().getBlockState(spot).is(FoodMod.block(kind))
                && server.getPlayerList().getPlayers().getFirst().getMainHandItem().isEmpty()), kind + " 没摆上桌");

        host.runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setGameMode(GameType.SPECTATOR));
        for (int i = 0; i < ORBIT; i++) {
            double angle = 2 * Math.PI * i / ORBIT;
            look(host, surface.add(1.3 * Math.sin(angle), .8 - EYE, 1.3 * Math.cos(angle)), surface.add(0, .1, 0));
            if (i == 0) {
                context.waitTicks(SETTLE);
            }
            shoot(context, kind, "3-table", i);
        }

        host.runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setGameMode(GameType.SURVIVAL));
        look(host, surface.add(0, -1, 2.4), surface.add(0, .1, 0));
        context.waitTicks(SETTLE);
        for (int i = 0; i < 2 * HOLD; i++) {
            if (i == 10) {
                context.runOnClient(client -> client.gameMode.startDestroyBlock(spot, Direction.UP));
            }
            if (i == 20) {
                look(host, surface.add(0, 0, .2), surface.add(0, .5, -4));
            }
            shoot(context, kind, "4-take", i);
        }
        check(host.computeOnServer(server -> server.overworld().getBlockState(spot).isAir()
                && server.getPlayerList().getPlayers().getFirst().getInventory()
                        .contains(new ItemStack(FoodMod.block(kind)))), kind + " 敲一下没收回来");
    }

    private static void shoot(ClientGameTestContext context, Tableware kind, String take, int frame) {
        context.waitTick();
        var path = FRAMES.resolve(String.format("%s-%s-%03d.png", kind.path(), take, frame));
        context.runOnClient(client -> ClientFrames.capture(client, path, WIDTH, HEIGHT));
    }

    private static void look(TestServerContext host, Vec3 feet, Vec3 target) {
        var to = target.subtract(feet.add(0, EYE, 0));
        host.runOnServer(server -> server.getPlayerList().getPlayers().getFirst().connection.teleport(
                feet.x, feet.y, feet.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)),
                (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()))));
    }

    private static void check(boolean condition, String failure) {
        if (!condition) {
            throw new AssertionError(failure);
        }
    }
}
