package hotbar;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.ArrayList;

public class HotbarSaver implements ClientModInitializer {
    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("hotbar-saver", "main"));
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("hotbar-saver.txt");

    @Override
    public void onInitializeClient() {
        KeyBinding save = key("Zapisz pasek", GLFW.GLFW_KEY_H);
        KeyBinding load = key("Uloz pasek", GLFW.GLFW_KEY_G);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (save.wasPressed()) save(mc);
            while (load.wasPressed()) load(mc);
        });
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyBinding(name, InputUtil.Type.KEYSYM, code, CATEGORY));
    }

    /** rodzaj przedmiotu + nazwa, np. rozne mikstury maja rozne nazwy */
    private static String id(ItemStack stack) {
        if (stack.isEmpty()) return "";
        return Registries.ITEM.getId(stack.getItem()) + "|" + stack.getName().getString().replace('\n', ' ');
    }

    /** sloty ekwipunku: 9-35 plecak, 36-44 pasek */
    private static String at(MinecraftClient mc, int slot) {
        return id(mc.player.playerScreenHandler.getSlot(slot).getStack());
    }

    private void save(MinecraftClient mc) {
        if (mc.player == null) return;
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < 9; i++) lines.add(at(mc, 36 + i));
        try {
            Files.write(file, lines);
            msg(mc, "Pasek zapisany");
        } catch (IOException e) {
            msg(mc, "Nie udalo sie zapisac");
        }
    }

    private void load(MinecraftClient mc) {
        if (mc.player == null || mc.interactionManager == null) return;
        if (!mc.player.playerScreenHandler.getCursorStack().isEmpty()) return;
        List<String> want;
        try {
            want = Files.readAllLines(file);
        } catch (IOException e) {
            msg(mc, "Najpierw zapisz pasek");
            return;
        }
        int missing = 0;
        for (int i = 0; i < 9 && i < want.size(); i++) {
            String item = want.get(i);
            if (item.isEmpty() || item.equals(at(mc, 36 + i))) continue;
            int from = find(mc, item, i);
            if (from < 0) {
                missing++;
                continue;
            }
            mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId,
                    from, i, SlotActionType.SWAP, mc.player);
        }
        msg(mc, missing == 0 ? "Pasek ulozony" : "Ulozone, brakuje: " + missing);
    }

    /** szuka w plecaku i na dalszych slotach paska */
    private static int find(MinecraftClient mc, String item, int hotbar) {
        for (int slot = 9; slot < 36; slot++) {
            if (item.equals(at(mc, slot))) return slot;
        }
        for (int slot = 37 + hotbar; slot < 45; slot++) {
            if (item.equals(at(mc, slot))) return slot;
        }
        return -1;
    }

    private static void msg(MinecraftClient mc, String text) {
        mc.player.sendMessage(Text.literal(text), true);
    }
}
