package net.forshen.createtrucksandstuff.exhaust;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;

/** The bend out of the cab in a heat shield, which joins only the shield above it. */
public class ShieldedExhaustElbowBlock extends TruckHeatShieldBlock {
    public static final MapCodec<ShieldedExhaustElbowBlock> CODEC = simpleCodec(ShieldedExhaustElbowBlock::new);

    public ShieldedExhaustElbowBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<ShieldedExhaustElbowBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean shieldReaches(Direction side) {
        return side == Direction.UP;
    }
}
