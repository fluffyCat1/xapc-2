package com.xapc.match;

import com.xapc.registry.ItemRegistry;
import net.minecraft.world.item.Item;

import java.util.List;
import java.util.function.Supplier;

/** Классы игроков. Новый класс = новая строчка здесь. */
public enum PlayerClass {
    ASSAULT("assault", "Штурмовик", () -> List.of(ItemRegistry.SHOOTGUN4, ItemRegistry.GRANADE)),
    BATTER("batter", "Бейсболист", () -> List.of(ItemRegistry.BITA, ItemRegistry.GRANADE));

    public final String id;
    public final String title;
    private final Supplier<List<Item>> kit;

    PlayerClass(String id, String title, Supplier<List<Item>> kit) {
        this.id = id;
        this.title = title;
        this.kit = kit;
    }

    public List<Item> kit() {
        return kit.get();
    }

    public static PlayerClass byId(String id) {
        for (PlayerClass c : values()) {
            if (c.id.equals(id)) return c;
        }
        return null;
    }
}
