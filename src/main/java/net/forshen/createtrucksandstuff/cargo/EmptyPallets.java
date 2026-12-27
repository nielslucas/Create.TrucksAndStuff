package net.forshen.createtrucksandstuff.cargo;

import com.simibubi.create.content.contraptions.Contraption;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.jetbrains.annotations.Nullable;

/**
 * Hides the Cargo Pallets on a truck or train as long as nothing is loaded on their group. Only the client's copy of the
 * truck changes, so disassembled the pallets are always there.
 */
public final class EmptyPallets {
    private EmptyPallets() {
    }

    /** Shows or hides every pallet by the counts the client last got, and redraws the truck when one changed. */
    public static void update(Contraption contraption) {
        Map<BlockPos, StructureBlockInfo> blocks = contraption.getBlocks();
        ContraptionBlocks level = new ContraptionBlocks(blocks);
        PalletTower.Loads loads = syncedLoads(blocks);
        boolean changed = false;

        for (StructureBlockInfo info : List.copyOf(blocks.values())) {
            BlockState state = info.state();

            if (!(state.getBlock() instanceof CargoPalletHolder)) {
                continue;
            }

            boolean hidden = !PalletTower.loaded(level, loads, info.pos());

            if (state.getValue(CargoPalletLogic.PALLET_HIDDEN) == hidden) {
                continue;
            }

            blocks.put(info.pos(),
                new StructureBlockInfo(info.pos(), state.setValue(CargoPalletLogic.PALLET_HIDDEN, hidden), info.nbt()));
            changed = true;
        }

        if (!changed) {
            return;
        }

        contraption.resetClientContraption();
    }

    // CargoPalletMountedStorage keeps the count in the block data up to date
    private static PalletTower.Loads syncedLoads(Map<BlockPos, StructureBlockInfo> blocks) {
        return new PalletTower.Loads() {
            @Override
            public int count(BlockPos position) {
                StructureBlockInfo info = blocks.get(position);

                return info == null || info.nbt() == null ? 0 : info.nbt().getInt(CargoPalletBlockEntity.COUNT);
            }

            @Override
            @Nullable
            public Direction assemblyDirection(BlockPos position) {
                StructureBlockInfo info = blocks.get(position);

                return info == null || info.nbt() == null ? null
                    : Direction.byName(info.nbt().getString(CargoPalletBlockEntity.ASSEMBLY_DIRECTION));
            }
        };
    }
}
