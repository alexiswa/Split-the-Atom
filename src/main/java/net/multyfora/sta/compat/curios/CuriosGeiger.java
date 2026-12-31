package net.multyfora.sta.compat.curios;

import net.multyfora.sta.radiation.GeigerCounterItem;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import org.jetbrains.annotations.Nullable;

import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

public final class CuriosGeiger {

    private static final boolean LOADED = ModList.get().isLoaded("curios");

    private CuriosGeiger() {
    }

    public static ItemStack worn(Player player) {
        return LOADED ? Bridge.worn(player) : ItemStack.EMPTY;
    }

    @Nullable
    public static IItemHandlerModifiable equipped(Player player) {
        return LOADED ? Bridge.equipped(player) : null;
    }

    private static final class Bridge {

        @Nullable
        static IItemHandlerModifiable equipped(Player player) {
            return CuriosApi.getCuriosInventory(player)
                    .map(inventory -> inventory.getEquippedCurios()).orElse(null);
        }


        static ItemStack worn(Player player) {
            return CuriosApi.getCuriosInventory(player)
                    .flatMap(inventory -> inventory.findFirstCurio(
                            stack -> stack.getItem() instanceof GeigerCounterItem))
                    .map(SlotResult::stack)
                    .orElse(ItemStack.EMPTY);
        }
    }
}
