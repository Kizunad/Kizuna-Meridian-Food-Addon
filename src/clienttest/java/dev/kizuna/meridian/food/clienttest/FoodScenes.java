package dev.kizuna.meridian.food.clienttest;

import dev.kizuna.meridian.food.FoodKind;
import dev.kizuna.meridian.food.FoodMod;
import dev.kizuna.meridian.food.Tableware;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import org.lwjgl.glfw.GLFW;

/** 截给人看：创造模式的「吃食茶酒」页，暂停菜单里的图鉴（从头翻到尾），食具拿着和摆着的样子。 */
public final class FoodScenes implements FabricClientGameTest {
    private static final int GUIDE_PAGES = 6;
    private static final double SCROLL = -6;
    /** 远大于图鉴长度，滚动条会停在底。 */
    private static final double SCROLL_TO_END = -200;

    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server ->
                    server.getPlayerList().getPlayers().getFirst().setGameMode(GameType.CREATIVE));
            context.waitFor(client -> client.player.getAbilities().instabuild);
            context.runOnClient(client -> client.gui.setScreen(null));
            context.runOnClient(FoodScenes::showTab);
            context.waitTicks(2);
            shoot(context, "food-creative");
            context.runOnClient(client -> client.gui.setScreen(null));

            openGuide(context);
            context.waitFor(client -> client.gui.screen() != null
                    && client.gui.screen().getTitle().getString().equals(text("guide.meridian_food.title")));
            for (int page = 0; page < GUIDE_PAGES; page++) {
                context.waitTicks(2);
                shoot(context, "food-guide-" + page);
                context.getInput().scroll(SCROLL);
            }
            context.getInput().scroll(SCROLL_TO_END);
            context.waitTicks(2);
            shoot(context, "food-guide-end");
            context.runOnClient(client -> client.gui.setScreen(null));
            TablewareScenes.film(context, world.getServer());
            Files.writeString(Path.of("..", "food-client-results.txt"), "success=true\n");
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    private static void shoot(ClientGameTestContext context, String name) {
        context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix());
    }

    private static void showTab(Minecraft client) {
        var screen = new CreativeModeInventoryScreen(client.player, client.level.enabledFeatures(),
                false /* displayOperatorCreativeTab */);
        client.gui.setScreen(screen);
        var tab = BuiltInRegistries.CREATIVE_MODE_TAB.getOptional(FoodMod.TAB).orElseThrow();
        var pages = (FabricCreativeModeInventoryScreen) screen;
        pages.switchToPage(pages.getPage(tab));
        pages.setSelectedTab(tab);
        var shown = screen.getMenu().slots.stream().map(slot -> slot.getItem().getItem()).toList();
        for (FoodKind kind : FoodKind.values()) {
            if (!shown.contains(FoodMod.item(kind))) {
                throw new AssertionError("创造页缺 " + kind);
            }
        }
        if (!tab.getDisplayItems().stream().map(ItemStack::getItem).toList()
                .containsAll(Stream.of(Tableware.values()).map(kind -> FoodMod.block(kind).asItem()).toList())) {
            throw new AssertionError("创造页缺食具");
        }
    }

    /** 别的附属也往暂停菜单加对话框时，原版把它们并进「自定义选项」，要先点进去。 */
    private static void openGuide(ClientGameTestContext context) {
        String title = text("guide.meridian_food.title");
        context.runOnClient(client -> client.pauseGame(false /* pauseOnly */));
        context.waitFor(client -> client.gui.screen() instanceof PauseScreen);
        if (!context.computeOnClient(client -> button(client, title).isPresent())) {
            context.runOnClient(client -> press(button(client, text("menu.custom_options")).orElseThrow()));
            context.waitFor(client -> button(client, title).isPresent());
        }
        context.runOnClient(client -> press(button(client, title).orElseThrow()));
    }

    private static String text(String key) {
        return Component.translatable(key).getString();
    }

    private static Optional<AbstractButton> button(Minecraft client, String label) {
        if (client.gui.screen() == null) {
            return Optional.empty();
        }
        return widgets(client.gui.screen().children())
                .filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast)
                .filter(candidate -> candidate.getMessage().getString().equals(label)).findFirst();
    }

    /** 对话框的按钮装在滚动容器里，要一层层往里找。 */
    private static Stream<GuiEventListener> widgets(List<? extends GuiEventListener> listeners) {
        return listeners.stream().flatMap(listener -> {
            if (listener instanceof ContainerEventHandler container) {
                return Stream.concat(Stream.of(listener), widgets(container.children()));
            }
            return Stream.of(listener);
        });
    }

    private static void press(AbstractButton target) {
        target.onPress(new KeyEvent(GLFW.GLFW_KEY_ENTER, 0, 0));
    }
}
