package net.forshen.createtrucksandstuff.part;

import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/** One truck part in both looks, light and Industrial, each with its item. Made by a {@link TruckPartRegister}. */
public record TruckPart<B extends Block>(DeferredBlock<B> light, DeferredBlock<B> industrial,
    DeferredItem<BlockItem> lightItem, DeferredItem<BlockItem> industrialItem) {

    public List<DeferredBlock<B>> blocks() {
        return List.of(light, industrial);
    }

    public DeferredBlock<B> look(boolean pickIndustrial) {
        return pickIndustrial ? industrial : light;
    }

    /** Whether the state is this part, in either look. */
    public boolean is(BlockState state) {
        return state.is(light) || state.is(industrial);
    }

    public boolean isIndustrial(BlockState state) {
        return state.is(industrial);
    }

    /** Whether the stack is this part, in either look. */
    public boolean is(ItemStack stack) {
        return stack.is(lightItem) || stack.is(industrialItem);
    }
}
